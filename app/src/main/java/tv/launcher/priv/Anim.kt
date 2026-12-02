package tv.launcher.priv

/** Общие настройки анимации профиля: вкл/выкл и скорость. */
object Anim {
    var on = true
    var speed = 100   // % (100 = обычная скорость, больше — быстрее)

    fun apply(p: Profile) {
        on = p.animOn
        speed = p.animSpeed.coerceIn(50, 200)
    }

    fun d(base: Long): Long = if (!on) 0L else (base * 100L / speed)
}
