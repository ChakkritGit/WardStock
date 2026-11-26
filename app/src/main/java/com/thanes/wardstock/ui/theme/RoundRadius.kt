package com.thanes.wardstock.ui.theme

import androidx.compose.ui.unit.dp

/** Legacy radii. New code uses `MaterialTheme.shapes` / `WsTheme.shapes`. */
@Deprecated("Use MaterialTheme.shapes / WsTheme.shapes")
object RoundRadius {
  val Small = 8.0.dp
  val Medium = 16.0.dp
  val Large = 24.0.dp
  val ExtraLarge = 32.0.dp

  val VeryExtraLarge = 48.0.dp

  // Home screen
  val  BorderRadius = ExtraLarge
}
