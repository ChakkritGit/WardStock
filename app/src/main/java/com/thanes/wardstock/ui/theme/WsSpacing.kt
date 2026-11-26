package com.thanes.wardstock.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 4dp grid spacing plus kiosk touch-target sizes. */
@Immutable
class WsSpacing(
  val xxs: Dp = 4.dp,
  val xs: Dp = 8.dp,
  val sm: Dp = 12.dp,
  val md: Dp = 16.dp,
  val lg: Dp = 24.dp,
  val xl: Dp = 32.dp,
  val xxl: Dp = 48.dp,

  /** Minimum size of any interactive element (gloves, standing use). */
  val touchMin: Dp = 56.dp,
  /** Size of the single primary action of an area. */
  val touchLarge: Dp = 64.dp,

  /** Horizontal gutter of a screen. */
  val screenHorizontal: Dp = 24.dp,
  /** Vertical gutter of a screen. */
  val screenVertical: Dp = 16.dp,

  /** Widest readable content column (forms, menus, lists) on large portrait kiosk screens. */
  val contentMaxWidth: Dp = 960.dp,

  val iconSm: Dp = 20.dp,
  val iconMd: Dp = 24.dp,
  val iconLg: Dp = 32.dp,
  val iconXl: Dp = 48.dp,
)

val LocalWsSpacing = staticCompositionLocalOf { WsSpacing() }
