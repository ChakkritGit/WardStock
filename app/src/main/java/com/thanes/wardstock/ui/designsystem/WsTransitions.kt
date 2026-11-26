package com.thanes.wardstock.ui.designsystem

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import com.thanes.wardstock.ui.theme.WsMotionState

/**
 * Shared navigation transitions: fade + a short (1/8 width) horizontal slide, 250 ms emphasized.
 * Going back reverses the direction. Collapses to no motion when system animations are off.
 *
 * Wired into the NavHost in `NavigationHost.kt`; screens do not need to touch these.
 */
object WsTransitions {
  private const val EnterMillis = 250
  private const val ExitMillis = 150
  private const val SlideFraction = 8

  private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
  private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

  private fun enterIn(fromRight: Boolean): EnterTransition {
    if (WsMotionState.reduceMotion) return EnterTransition.None
    return fadeIn(tween(EnterMillis, easing = Emphasized)) +
      slideInHorizontally(tween(EnterMillis, easing = Emphasized)) { width ->
        if (fromRight) width / SlideFraction else -width / SlideFraction
      }
  }

  private fun exitOut(toLeft: Boolean): ExitTransition {
    if (WsMotionState.reduceMotion) return ExitTransition.None
    return fadeOut(tween(ExitMillis, easing = EmphasizedAccelerate)) +
      slideOutHorizontally(tween(EnterMillis, easing = Emphasized)) { width ->
        if (toLeft) -width / SlideFraction else width / SlideFraction
      }
  }

  /** New destination comes in from the right. */
  val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
    { enterIn(fromRight = true) }

  /** Current destination leaves to the left when another one is pushed. */
  val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
    { exitOut(toLeft = true) }

  /** Previous destination comes back from the left on pop. */
  val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition =
    { enterIn(fromRight = false) }

  /** Popped destination leaves to the right. */
  val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition =
    { exitOut(toLeft = false) }
}
