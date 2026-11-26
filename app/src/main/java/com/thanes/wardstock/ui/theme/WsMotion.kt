package com.thanes.wardstock.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring as composeSpring
import androidx.compose.animation.core.tween as composeTween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Process-wide mirror of [WsMotion.reduceMotion] for code that runs outside composition
 * (navigation transition lambdas, Modifier nodes). Updated by [WardStockTheme].
 */
object WsMotionState {
  @Volatile
  var reduceMotion: Boolean = false
    internal set
}

/**
 * Motion tokens. All helpers return [snap] when the user turned system animations off
 * (animator duration scale = 0), so a single call site respects the accessibility setting.
 */
@Immutable
class WsMotion(val reduceMotion: Boolean = false) {
  val durationShort: Int = 150
  val durationMedium: Int = 250
  val durationLong: Int = 400

  /** Default for elements entering/moving on screen. */
  val emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
  val emphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
  val emphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

  /** Small, utility transitions (color, alpha). */
  val standard: Easing = FastOutSlowInEasing
  val linear: Easing = LinearEasing

  /** Tween that collapses to an instant change when animations are disabled. */
  fun <T> tween(
    durationMillis: Int = durationMedium,
    delayMillis: Int = 0,
    easing: Easing = emphasized,
  ): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else composeTween(durationMillis, delayMillis, easing)

  fun <T> short(easing: Easing = standard): FiniteAnimationSpec<T> = tween(durationShort, 0, easing)

  fun <T> medium(easing: Easing = emphasized): FiniteAnimationSpec<T> =
    tween(durationMedium, 0, easing)

  fun <T> long(easing: Easing = emphasized): FiniteAnimationSpec<T> =
    tween(durationLong, 0, easing)

  /** Spring that collapses to an instant change when animations are disabled. */
  fun <T> spring(
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMediumLow,
  ): FiniteAnimationSpec<T> =
    if (reduceMotion) snap() else composeSpring(dampingRatio, stiffness)

  /** Spring used for press feedback (scale). */
  fun <T> pressSpring(): FiniteAnimationSpec<T> =
    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)

  companion object {
    /** Scale applied to a pressed card/button. */
    const val PressedScale: Float = 0.97f
  }
}

val LocalWsMotion = staticCompositionLocalOf { WsMotion() }

private fun animationsDisabled(context: Context): Boolean = try {
  Settings.Global.getFloat(
    context.contentResolver,
    Settings.Global.ANIMATOR_DURATION_SCALE,
    1f
  ) == 0f
} catch (_: Exception) {
  false
}

/** True when the system "remove animations" / animator duration scale is 0. Live-updating. */
@Composable
fun rememberReduceMotion(): Boolean {
  if (LocalInspectionMode.current) return false
  val context = LocalContext.current
  var scale by remember(context) {
    mutableFloatStateOf(if (animationsDisabled(context)) 0f else 1f)
  }
  DisposableEffect(context) {
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        scale = if (animationsDisabled(context)) 0f else 1f
      }
    }
    try {
      context.contentResolver.registerContentObserver(
        Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
        false,
        observer
      )
    } catch (_: Exception) {
      // Observing is best effort; the initial value is still correct.
    }
    onDispose { context.contentResolver.unregisterContentObserver(observer) }
  }
  return scale == 0f
}
