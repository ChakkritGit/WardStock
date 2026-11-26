package com.thanes.wardstock.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * Complete light ColorScheme ("Clinical Calm").
 *
 * primary = brand navy, secondary = vivid action blue, error = danger red.
 */
val LightColorScheme: ColorScheme = lightColorScheme(
  primary = WsPalette.Navy,
  onPrimary = WsPalette.White,
  primaryContainer = WsPalette.PrimaryContainer,
  onPrimaryContainer = WsPalette.OnPrimaryContainer,
  inversePrimary = WsPalette.InversePrimary,

  secondary = WsPalette.Action,
  onSecondary = WsPalette.White,
  secondaryContainer = WsPalette.ActionContainer,
  onSecondaryContainer = WsPalette.OnActionContainer,

  tertiary = WsPalette.Tertiary,
  onTertiary = WsPalette.White,
  tertiaryContainer = WsPalette.TertiaryContainer,
  onTertiaryContainer = WsPalette.OnActionContainer,

  background = WsPalette.Background,
  onBackground = WsPalette.OnSurface,

  surface = WsPalette.Surface,
  onSurface = WsPalette.OnSurface,
  surfaceVariant = WsPalette.SurfaceHigh,
  onSurfaceVariant = WsPalette.OnSurfaceVariant,
  surfaceTint = WsPalette.Navy,

  inverseSurface = WsPalette.InverseSurface,
  inverseOnSurface = WsPalette.InverseOnSurface,

  error = WsPalette.Danger,
  onError = WsPalette.White,
  errorContainer = WsPalette.DangerContainer,
  onErrorContainer = WsPalette.OnDangerContainer,

  outline = WsPalette.Outline,
  outlineVariant = WsPalette.OutlineVariant,
  scrim = Color(0xFF0B1424),

  surfaceBright = WsPalette.Surface,
  surfaceDim = WsPalette.SurfaceDim,
  surfaceContainerLowest = WsPalette.Surface,
  surfaceContainerLow = WsPalette.SurfaceLow,
  surfaceContainer = WsPalette.SurfaceContainer,
  surfaceContainerHigh = WsPalette.SurfaceHigh,
  surfaceContainerHighest = WsPalette.SurfaceHighest,

  primaryFixed = WsPalette.PrimaryContainer,
  primaryFixedDim = WsPalette.InversePrimary,
  onPrimaryFixed = WsPalette.OnPrimaryContainer,
  onPrimaryFixedVariant = WsPalette.Navy,
  secondaryFixed = WsPalette.ActionContainer,
  secondaryFixedDim = Color(0xFFA8CBF7),
  onSecondaryFixed = WsPalette.OnActionContainer,
  onSecondaryFixedVariant = WsPalette.ActionPressed,
  tertiaryFixed = WsPalette.TertiaryContainer,
  tertiaryFixedDim = Color(0xFFB4C8E6),
  onTertiaryFixed = WsPalette.OnActionContainer,
  onTertiaryFixedVariant = WsPalette.Tertiary,
)

/**
 * App theme. Wrap every screen tree once (App.kt already does):
 * Material3 ColorScheme / Typography / Shapes plus the extended [WsTheme] tokens.
 */
@Composable
fun WardStockTheme(content: @Composable () -> Unit) {
  val reduceMotion = rememberReduceMotion()
  SideEffect { WsMotionState.reduceMotion = reduceMotion }
  val motion = remember(reduceMotion) { WsMotion(reduceMotion) }
  val selectionColors = remember {
    TextSelectionColors(
      handleColor = WsPalette.Action,
      backgroundColor = WsPalette.Action.copy(alpha = 0.3f)
    )
  }

  CompositionLocalProvider(
    LocalWsColors provides WsLightColors,
    LocalWsSpacing provides remember { WsSpacing() },
    LocalWsMotion provides motion,
    LocalWsElevation provides remember { WsElevation() },
    LocalWsShapes provides remember { WsShapes() },
    LocalWsTypography provides remember { WsTypography() },
    LocalTextSelectionColors provides selectionColors,
  ) {
    MaterialTheme(
      colorScheme = LightColorScheme,
      typography = Typography,
      shapes = WsMaterialShapes,
      content = content
    )
  }
}

/**
 * Accessor for the extended tokens. Material tokens stay on [MaterialTheme]
 * (`colorScheme`, `typography`, `shapes`).
 */
object WsTheme {
  val colors: WsColors
    @Composable @ReadOnlyComposable get() = LocalWsColors.current

  val spacing: WsSpacing
    @Composable @ReadOnlyComposable get() = LocalWsSpacing.current

  val motion: WsMotion
    @Composable @ReadOnlyComposable get() = LocalWsMotion.current

  val elevation: WsElevation
    @Composable @ReadOnlyComposable get() = LocalWsElevation.current

  val shapes: WsShapes
    @Composable @ReadOnlyComposable get() = LocalWsShapes.current

  /** Numeral text styles (quantities, counters). Other styles: `MaterialTheme.typography`. */
  val typography: WsTypography
    @Composable @ReadOnlyComposable get() = LocalWsTypography.current
}
