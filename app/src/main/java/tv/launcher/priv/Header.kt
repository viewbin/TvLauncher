package tv.launcher.priv

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.drawable.StateListDrawable
import android.graphics.PorterDuff
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Date

/** 100% в настройках = прежние 120% для кнопок и 150% для времени. */
const val BTN_BASE = 1.2f
const val CLOCK_BASE = 1.5f

/** Диаметр круглой кнопки сверху при 100%, dp. Вкладки «Главная»/«Приложения» используют ту же шкалу: высота = этому числу. */
const val BTN_DP = 36f * BTN_BASE

/** Вкладка «Главная» / «Приложения». Размер задаётся в тех же процентах, что и кнопки сверху. */
class TabView(ctx: Context, title: String) : TextView(ctx) {
    var sel = false
        set(v) { field = v; isSelected = v; refresh() }
    private var textAnim: ValueAnimator? = null

    init {
        text = tr(title)
        gravity = Gravity.CENTER
        isFocusable = true
        isClickable = true
        setSizePct(72)
    }

    /** Высота вкладки = BTN_DP * pct / 100 (одинаковое число — одинаковый размер с кнопкой). */
    fun setSizePct(pct: Int) {
        val h = BTN_DP * pct / 100f
        val k = pct / 72f
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f * k)
        setPadding(Ui.dp(14f * k), 0, Ui.dp(14f * k), 0)
        val r = h / 2f
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_focused), Ui.rounded(0xFFF1F3F4.toInt(), r))
        s.addState(intArrayOf(android.R.attr.state_selected), Ui.rounded(0xFF3D3D3D.toInt(), r))
        s.addState(intArrayOf(), Ui.rounded(0x00000000, r))
        s.setEnterFadeDuration(Anim.d(120).toInt())
        s.setExitFadeDuration(Anim.d(160).toInt())
        background = s
        refresh(false)
    }

    private fun targetColor(): Int =
        if (isFocused) 0xFF202124.toInt() else if (sel) 0xFFE8EAED.toInt() else 0xFFA8ABAF.toInt()

    fun refresh(animate: Boolean = true) {
        val to = targetColor()
        textAnim?.cancel()
        val d = Anim.d(120)
        if (!animate || d <= 0L || !isAttachedToWindow) {
            setTextColor(to)
            return
        }
        val a = ValueAnimator.ofObject(ArgbEvaluator(), currentTextColor, to)
        a.duration = d
        a.addUpdateListener { setTextColor(it.animatedValue as Int) }
        a.start()
        textAnim = a
    }

    override fun onFocusChanged(gained: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(gained, direction, previouslyFocusedRect)
        refresh()
    }
}

/** Круглая кнопка в шапке (шестерёнка / профиль): при фокусе плавно появляется белый круг, значок темнеет. */
class HeaderButton(ctx: Context, val labelText: String) : FrameLayout(ctx) {
    val gearIcon = ImageView(ctx)
    val avatar = AvatarView(ctx)
    var onFocusLabel: ((Boolean) -> Unit)? = null
    private var sizeDp = BTN_DP
    private var fx = 0f
    private var fxAnim: ValueAnimator? = null

    init {
        clipChildren = false
        clipToPadding = false
        isFocusable = true
        isClickable = true
        gearIcon.visibility = View.GONE
        avatar.visibility = View.GONE
        addView(gearIcon, LayoutParams(Ui.dp(20), Ui.dp(20), Gravity.CENTER))
        addView(avatar, LayoutParams(Ui.dp(20), Ui.dp(20), Gravity.CENTER))
        rebuildBg()
        applyFx(0f)
    }

    private fun rebuildBg() {
        val s = StateListDrawable()
        s.addState(intArrayOf(android.R.attr.state_focused), Ui.rounded(0xFFF1F3F4.toInt(), sizeDp / 2f))
        s.addState(intArrayOf(), Ui.rounded(0x00000000, sizeDp / 2f))
        s.setEnterFadeDuration(Anim.d(120).toInt())
        s.setExitFadeDuration(Anim.d(160).toInt())
        background = s
    }

    /** Размер кнопки в dp (по умолчанию 43,2); значок внутри — 20/36 от размера. */
    fun setSize(size: Float) {
        sizeDp = size
        val icon = Ui.dp(size * 20f / 36f)
        val g = gearIcon.layoutParams as LayoutParams
        g.width = icon; g.height = icon
        gearIcon.layoutParams = g
        val a = avatar.layoutParams as LayoutParams
        a.width = icon; a.height = icon
        avatar.layoutParams = a
        rebuildBg()
    }

    fun useGear() {
        gearIcon.setImageResource(R.drawable.ic_gear)
        gearIcon.visibility = View.VISIBLE
        applyFx(fx)
    }

    fun useAvatar() {
        avatar.visibility = View.VISIBLE
        applyFx(fx)
    }

    private fun applyFx(v: Float) {
        fx = v
        gearIcon.setColorFilter(Ui.blend(0xFFB8BBBF.toInt(), 0xFF202124.toInt(), v), PorterDuff.Mode.SRC_IN)
        avatar.darkness = v
    }

    private fun animateFx(focused: Boolean) {
        val target = if (focused) 1f else 0f
        fxAnim?.cancel()
        val d = Anim.d(120)
        if (d <= 0L || !isAttachedToWindow) { applyFx(target); return }
        val a = ValueAnimator.ofFloat(fx, target)
        a.duration = d
        a.addUpdateListener { applyFx(it.animatedValue as Float) }
        a.start()
        fxAnim = a
    }

    override fun onFocusChanged(gained: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(gained, direction, previouslyFocusedRect)
        animateFx(gained)
        onFocusLabel?.invoke(gained)
    }
}

class Header(ctx: Context) : FrameLayout(ctx) {
    val tabs = ArrayList<TabView>()
    val gear = HeaderButton(ctx, "Настройки")
    val profileBtn = HeaderButton(ctx, "TV Launcher")
    private val clock = Ui.text(ctx, "", 14f, 0xFFD0D3D6.toInt())
    private val hoverLabel = Ui.text(ctx, "", 12f, 0xFFE8EAED.toInt())
    var onTabFocus: ((Int) -> Unit)? = null
    var labelsOn = true
        set(v) {
            field = v
            if (!v) { hoverLabel.animate().cancel(); hoverLabel.alpha = 0f }
        }
    private val tabRow = LinearLayout(ctx)
    private val right = LinearLayout(ctx)

    init {
        clipChildren = false
        clipToPadding = false
        tabRow.orientation = LinearLayout.HORIZONTAL
        tabRow.clipChildren = false
        for ((i, t) in listOf("Главная", "Приложения").withIndex()) {
            val tv = TabView(ctx, t)
            tv.id = View.generateViewId()
            tv.setOnFocusChangeListener { _, has -> if (has) onTabFocus?.invoke(i) }
            tabs.add(tv)
            val lp = LinearLayout.LayoutParams(-2, Ui.dp(31))
            lp.rightMargin = Ui.dp(8)
            tabRow.addView(tv, lp)
        }
        val tlp = LayoutParams(-2, -2)
        tlp.leftMargin = Ui.dp(54)
        tlp.topMargin = Ui.dp(26)
        addView(tabRow, tlp)

        gear.useGear()
        profileBtn.useAvatar()
        right.orientation = LinearLayout.HORIZONTAL
        right.gravity = Gravity.CENTER_VERTICAL
        right.clipChildren = false
        right.addView(gear, LinearLayout.LayoutParams(Ui.dp(BTN_DP), Ui.dp(BTN_DP)))
        right.addView(profileBtn, LinearLayout.LayoutParams(Ui.dp(BTN_DP), Ui.dp(BTN_DP)))
        right.addView(clock, LinearLayout.LayoutParams(-2, -2))
        val rlp = LayoutParams(-2, Ui.dp(84))
        rlp.gravity = Gravity.END or Gravity.TOP
        rlp.rightMargin = Ui.dp(54)
        addView(right, rlp)

        // подпись при наведении рисуется самой шапкой, поверх всего
        hoverLabel.alpha = 0f
        hoverLabel.setPadding(Ui.dp(8), Ui.dp(2), Ui.dp(8), Ui.dp(2))
        addView(hoverLabel, LayoutParams(-2, -2))
        gear.onFocusLabel = { f -> showLabel(gear, f) }
        profileBtn.onFocusLabel = { f -> showLabel(profileBtn, f) }

        applySizes(100, 100, 72)
        updateClock()
    }

    private fun showLabel(btn: HeaderButton, show: Boolean) {
        hoverLabel.animate().cancel()
        if (!show || !labelsOn) {
            if (hoverLabel.alpha > 0f) hoverLabel.animate().alpha(0f).setDuration(Anim.d(100)).start()
            return
        }
        hoverLabel.text = tr(btn.labelText)
        hoverLabel.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val w = hoverLabel.measuredWidth
        val cx = right.left + btn.left + btn.width / 2f
        hoverLabel.translationX = cx - w / 2f
        hoverLabel.translationY = right.top + btn.bottom + Ui.dpf(2f)
        hoverLabel.animate().alpha(1f).setDuration(Anim.d(120)).start()
    }

    /** Размеры: время и кнопки сверху (настройки, профиль) в процентах; вкладки — в тех же единицах, что и кнопки. */
    fun applySizes(clockPct: Int, btnPct: Int, tabPct: Int) {
        val b = BTN_DP * btnPct / 100f
        gear.setSize(b)
        profileBtn.setSize(b)
        val gl = gear.layoutParams as LinearLayout.LayoutParams
        gl.width = Ui.dp(b); gl.height = Ui.dp(b)
        gear.layoutParams = gl
        val pl = profileBtn.layoutParams as LinearLayout.LayoutParams
        pl.width = Ui.dp(b); pl.height = Ui.dp(b)
        pl.leftMargin = Ui.dp(13f * btnPct / 100f * BTN_BASE)
        profileBtn.layoutParams = pl
        clock.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f * clockPct / 100f * CLOCK_BASE)
        val cl = clock.layoutParams as LinearLayout.LayoutParams
        cl.leftMargin = Ui.dp(22f * CLOCK_BASE)
        clock.layoutParams = cl

        val th = BTN_DP * tabPct / 100f
        for (t in tabs) {
            t.setSizePct(tabPct)
            val lp = t.layoutParams as LinearLayout.LayoutParams
            lp.height = Ui.dp(th)
            lp.rightMargin = Ui.dp(8f * tabPct / 72f)
            t.layoutParams = lp
        }
        val tlp = tabRow.layoutParams as LayoutParams
        tlp.topMargin = Ui.dp(42f - th / 2f)
        tabRow.layoutParams = tlp
    }

    fun selectTab(i: Int) {
        for ((k, t) in tabs.withIndex()) t.sel = (k == i)
    }

    fun updateClock() {
        clock.text = DateFormat.getTimeFormat(context).format(Date())
    }

    fun bindProfile(p: Profile) {
        profileBtn.avatar.bind(p)
    }

    fun setEdge(edgeDp: Int) {
        val tlp = tabRow.layoutParams as LayoutParams
        tlp.leftMargin = Ui.dp(edgeDp)
        tabRow.layoutParams = tlp
        val rlp = right.layoutParams as LayoutParams
        rlp.rightMargin = Ui.dp(edgeDp)
        right.layoutParams = rlp
    }
}
