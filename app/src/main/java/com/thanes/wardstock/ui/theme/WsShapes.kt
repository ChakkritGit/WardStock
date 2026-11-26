package com.thanes.wardstock.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Component-level shapes. Material's own [Shapes] are mapped to the same scale below. */
@Immutable
class WsShapes(
  val card: Shape = RoundedCornerShape(20.dp),
  val button: Shape = RoundedCornerShape(16.dp),
  val field: Shape = RoundedCornerShape(16.dp),
  val small: Shape = RoundedCornerShape(12.dp),
  /** Chips, badges, search field, tabs. */
  val pill: Shape = CircleShape,
  val dialog: Shape = RoundedCornerShape(28.dp),
  val sheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
)

val LocalWsShapes = staticCompositionLocalOf { WsShapes() }

internal val WsMaterialShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)
