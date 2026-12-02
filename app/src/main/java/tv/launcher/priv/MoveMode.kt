package tv.launcher.priv

import android.view.KeyEvent
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView

/**
 * Режим «Переместить» работает прямо на месте — в обычном списке («Главная» или «Приложения»),
 * ничего не переключая и не сдвигая. Карточка под курсором обведена белой рамкой.
 * OK берёт карточку (она чуть приподнимается) или кладёт её на место; стрелки двигают взятую карточку,
 * а если она не взята — просто переводят рамку на соседнее приложение. «Назад» завершает режим и сохраняет порядок.
 */
class MoveMode(private val host: HomeActivity) {
    var active = false
        private set

    private var rv: RecyclerView? = null
    private var adapter: CardAdapter? = null
    private val list = ArrayList<AppEntry>()
    private var pos = 0
    private var span = 0
    private var grabbed = true
    private var oldAnimator: RecyclerView.ItemAnimator? = null
    private var done: ((List<AppEntry>, String?) -> Unit)? = null

    /** span — число колонок для стрелок вверх/вниз (0 — для горизонтального ряда избранного). */
    fun start(list0: RecyclerView, ad: CardAdapter, grabbedKey: String, span0: Int, onDone: (List<AppEntry>, String?) -> Unit) {
        rv = list0
        adapter = ad
        list.clear()
        list.addAll(ad.items)
        ad.items = list
        pos = list.indexOfFirst { it.key == grabbedKey }.let { if (it < 0) 0 else it }
        span = span0
        grabbed = true
        done = onDone
        oldAnimator = list0.itemAnimator
        val ia = DefaultItemAnimator()
        ia.supportsChangeAnimations = false
        ia.addDuration = 0
        ia.removeDuration = 0
        ia.moveDuration = Anim.d(150)
        list0.itemAnimator = ia
        // обычный фокус не нужен: рамку ведёт сам режим
        host.currentFocus?.clearFocus()
        ad.lifted = true
        ad.grabbedKey = grabbedKey
        active = true
        ad.notifyItemChanged(pos)
    }

    private fun ensureVisible(i: Int) {
        rv?.smoothScrollToPosition(i)
    }

    private fun moveTo(np: Int) {
        if (np < 0 || np >= list.size || np == pos) return
        val ad = adapter ?: return
        if (grabbed) {
            val item = list.removeAt(pos)
            list.add(np, item)
            ad.notifyItemMoved(pos, np)
            pos = np
        } else {
            val old = pos
            pos = np
            ad.grabbedKey = list[pos].key
            ad.notifyItemChanged(old)
            ad.notifyItemChanged(pos)
        }
        ensureVisible(np)
    }

    private fun toggleGrab() {
        val ad = adapter ?: return
        grabbed = !grabbed
        ad.lifted = grabbed
        ad.grabbedKey = list.getOrNull(pos)?.key
        ad.notifyItemChanged(pos)
    }

    private fun finish() {
        if (!active) return
        active = false
        val ad = adapter
        ad?.grabbedKey = null
        ad?.lifted = true
        rv?.itemAnimator = oldAnimator
        val key = list.getOrNull(pos)?.key
        done?.invoke(ArrayList(list), key)
        rv = null
        adapter = null
    }

    /** Возвращает true, если клавиша обработана (в режиме перемещения обрабатываются все клавиши). */
    fun handleKey(e: KeyEvent): Boolean {
        if (!active) return false
        val k = e.keyCode
        if (e.action == KeyEvent.ACTION_DOWN) {
            when (k) {
                KeyEvent.KEYCODE_DPAD_LEFT -> moveTo(pos - 1)
                KeyEvent.KEYCODE_DPAD_RIGHT -> moveTo(pos + 1)
                KeyEvent.KEYCODE_DPAD_UP -> if (span > 0) moveTo(pos - span)
                KeyEvent.KEYCODE_DPAD_DOWN -> if (span > 0) moveTo(pos + span)
            }
        } else if (e.action == KeyEvent.ACTION_UP) {
            if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                toggleGrab()
            } else if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE) {
                finish()
            }
        }
        return true
    }
}
