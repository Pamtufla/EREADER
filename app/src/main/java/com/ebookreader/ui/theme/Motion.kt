package com.ebookreader.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

val EaseOutSoft = CubicBezierEasing(0.2f, 0f, 0f, 1f)
val EaseInSoft = CubicBezierEasing(0.4f, 0f, 1f, 1f)
val EaseInOutSoft = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/**
 * Duraciones y curvas del sistema de animación.
 * Con reduced = true (animaciones desactivadas en Android) todo dura 0 ms.
 */
@Immutable
class Motion(val reduced: Boolean) {
    val microMs: Int = if (reduced) 0 else 140      // 100–180 ms
    val interfaceMs: Int = if (reduced) 0 else 220  // 180–280 ms
    val bookOpenMs: Int = if (reduced) 0 else 300   // 250–350 ms

    fun <T> micro(): FiniteAnimationSpec<T> = tween(microMs, easing = EaseOutSoft)
    fun <T> interfaceIn(): FiniteAnimationSpec<T> = tween(interfaceMs, easing = EaseOutSoft)
    fun <T> interfaceOut(): FiniteAnimationSpec<T> = tween(interfaceMs, easing = EaseInSoft)
    fun <T> interfaceSpec(): FiniteAnimationSpec<T> = tween(interfaceMs, easing = EaseInOutSoft)
    fun <T> bookOpen(): FiniteAnimationSpec<T> = tween(bookOpenMs, easing = EaseInOutSoft)
}

val LocalMotion = staticCompositionLocalOf { Motion(reduced = false) }
