package tv.launcher.priv

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/** Сетка: при выключенной анимации прокрутка за фокусом мгновенная. */
class SmoothGrid(ctx: Context, span: Int) : GridLayoutManager(ctx, span) {
    override fun requestChildRectangleOnScreen(
        parent: RecyclerView, child: View, rect: Rect, immediate: Boolean, focusedChildVisible: Boolean
    ): Boolean = super.requestChildRectangleOnScreen(parent, child, rect, immediate || !Anim.on, focusedChildVisible)
}

/** Горизонтальный ряд избранного: то же правило для прокрутки. */
class SmoothRow(ctx: Context) : LinearLayoutManager(ctx, HORIZONTAL, false) {
    override fun requestChildRectangleOnScreen(
        parent: RecyclerView, child: View, rect: Rect, immediate: Boolean, focusedChildVisible: Boolean
    ): Boolean = super.requestChildRectangleOnScreen(parent, child, rect, immediate || !Anim.on, focusedChildVisible)
}
