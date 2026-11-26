package com.thanes.wardstock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Extended color tokens that Material3's ColorScheme has no role for.
 *
 * Usage rules:
 *  - `xxx` / `onXxx` is a solid fill (button, indicator) and the text/icon drawn on it.
 *  - `xxxContainer` / `onXxxContainer` is a tinted surface (badge, banner, dialog icon) and the
 *    text/icon drawn on it. Use `onXxxContainer` for icons and text, never the solid accent.
 *  - Use [accent], [container], [onContainer] to resolve a [WsTone] generically.
 */
@Immutable
class WsColors(
  /** Brand navy (logo). Headers, headings, selected states. */
  val brand: Color,
  val onBrand: Color,
  /** Vivid blue used for primary actions and focus. */
  val action: Color,
  val onAction: Color,
  val actionPressed: Color,

  val success: Color,
  val onSuccess: Color,
  val successContainer: Color,
  val onSuccessContainer: Color,

  val warning: Color,
  val onWarning: Color,
  val warningContainer: Color,
  val onWarningContainer: Color,

  val danger: Color,
  val onDanger: Color,
  val dangerContainer: Color,
  val onDangerContainer: Color,

  val info: Color,
  val onInfo: Color,
  val infoContainer: Color,
  val onInfoContainer: Color,

  val neutral: Color,
  val onNeutral: Color,
  val neutralContainer: Color,
  val onNeutralContainer: Color,

  /**
   * Tone-colored TEXT / icons placed directly on page or card surfaces (AA >= 4.5:1 on white and
   * on the page background). Do not use the solid `success`/`warning`/`danger` for text.
   */
  val successText: Color,
  val warningText: Color,
  val dangerText: Color,
  val infoText: Color,

  val disabledContainer: Color,
  val onDisabled: Color,

  /** Compact header gradient (top bars). Text on it must be [onBrand]. */
  val headerGradient: Brush,
  /** Large hero gradient (Home header). Text on it must be [onBrand]. */
  val heroGradient: Brush,
  /** Very subtle full-screen background gradient. */
  val backgroundGradient: Brush,

  val skeletonBase: Color,
  val skeletonHighlight: Color,
) {
  fun accent(tone: WsTone): Color = when (tone) {
    WsTone.Neutral -> neutral
    WsTone.Info -> info
    WsTone.Success -> success
    WsTone.Warning -> warning
    WsTone.Danger -> danger
  }

  fun onAccent(tone: WsTone): Color = when (tone) {
    WsTone.Neutral -> onNeutral
    WsTone.Info -> onInfo
    WsTone.Success -> onSuccess
    WsTone.Warning -> onWarning
    WsTone.Danger -> onDanger
  }

  fun container(tone: WsTone): Color = when (tone) {
    WsTone.Neutral -> neutralContainer
    WsTone.Info -> infoContainer
    WsTone.Success -> successContainer
    WsTone.Warning -> warningContainer
    WsTone.Danger -> dangerContainer
  }

  /** Text/icon color for [tone] on a plain surface (white card or page background). */
  fun text(tone: WsTone): Color = when (tone) {
    WsTone.Neutral -> onNeutralContainer
    WsTone.Info -> infoText
    WsTone.Success -> successText
    WsTone.Warning -> warningText
    WsTone.Danger -> dangerText
  }

  fun onContainer(tone: WsTone): Color = when (tone) {
    WsTone.Neutral -> onNeutralContainer
    WsTone.Info -> onInfoContainer
    WsTone.Success -> onSuccessContainer
    WsTone.Warning -> onWarningContainer
    WsTone.Danger -> onDangerContainer
  }
}

internal val WsLightColors = WsColors(
  brand = WsPalette.Navy,
  onBrand = WsPalette.White,
  action = WsPalette.Action,
  onAction = WsPalette.White,
  actionPressed = WsPalette.ActionPressed,

  success = WsPalette.Success,
  onSuccess = WsPalette.White,
  successContainer = WsPalette.SuccessContainer,
  onSuccessContainer = WsPalette.OnSuccessContainer,

  warning = WsPalette.Warning,
  onWarning = WsPalette.OnWarning,
  warningContainer = WsPalette.WarningContainer,
  onWarningContainer = WsPalette.OnWarningContainer,

  danger = WsPalette.Danger,
  onDanger = WsPalette.White,
  dangerContainer = WsPalette.DangerContainer,
  onDangerContainer = WsPalette.OnDangerContainer,

  info = WsPalette.Action,
  onInfo = WsPalette.White,
  infoContainer = WsPalette.ActionContainer,
  onInfoContainer = WsPalette.OnActionContainer,

  neutral = WsPalette.Neutral,
  onNeutral = WsPalette.White,
  neutralContainer = WsPalette.NeutralContainer,
  onNeutralContainer = WsPalette.OnNeutralContainer,

  successText = WsPalette.SuccessText,
  warningText = WsPalette.WarningText,
  dangerText = WsPalette.DangerText,
  infoText = WsPalette.Action,

  disabledContainer = WsPalette.DisabledContainer,
  onDisabled = WsPalette.OnDisabled,

  headerGradient = Brush.horizontalGradient(listOf(WsPalette.Navy, WsPalette.NavyLight)),
  heroGradient = Brush.linearGradient(
    colors = listOf(WsPalette.NavyDeep, WsPalette.Navy, WsPalette.Action)
  ),
  backgroundGradient = Brush.verticalGradient(
    listOf(WsPalette.Background, Color(0xFFE9F0FA))
  ),

  skeletonBase = WsPalette.SurfaceHigh,
  skeletonHighlight = Color(0x99FFFFFF),
)

val LocalWsColors = staticCompositionLocalOf { WsLightColors }
