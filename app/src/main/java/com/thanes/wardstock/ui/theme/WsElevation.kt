package com.thanes.wardstock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Surfaces are flat: a 1dp outline separates them from the background. Only raised cards,
 * menus and dialogs get a soft, navy-tinted shadow.
 */
@Immutable
class WsElevation(
  val none: Dp = 0.dp,
  /** Shadow of a raised card. */
  val raised: Dp = 6.dp,
  /** Menus, snackbars. */
  val floating: Dp = 8.dp,
  /** Dialogs and sheets. */
  val overlay: Dp = 16.dp,
  /** Width of the outline on flat surfaces. */
  val outlineWidth: Dp = 1.dp,
  /** Width of the outline of a selected/focused surface. */
  val outlineWidthSelected: Dp = 2.dp,
  val shadowAmbient: Color = Color(0x261A3D7C),
  val shadowSpot: Color = Color(0x401A3D7C),
)

val LocalWsElevation = staticCompositionLocalOf { WsElevation() }
