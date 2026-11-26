package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

enum class WsIconButtonVariant {
  /** No container; tint follows the surrounding content color (white inside a brand top bar). */
  Standard,

  /** Solid vivid-blue circle. */
  Filled,

  /** Soft tinted circle. */
  Tonal,

  /** Circle with an outline. */
  Outlined,

  /** Solid red circle for destructive actions. */
  Danger,
}

/**
 * Round icon-only button, 56dp by default (use 64dp for primary actions).
 * [contentDescription] is mandatory for accessibility; pass a string resource.
 */
@Composable
fun WsIconButton(
  icon: ImageVector,
  contentDescription: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: WsIconButtonVariant = WsIconButtonVariant.Standard,
  size: Dp = WsTheme.spacing.touchMin,
  enabled: Boolean = true,
  tint: Color = Color.Unspecified,
) {
  val colors = WsTheme.colors
  val interactionSource = remember { MutableInteractionSource() }
  var border: BorderStroke? = null
  val container: Color
  var content: Color
  when (variant) {
    WsIconButtonVariant.Standard -> {
      container = Color.Transparent
      content = LocalContentColor.current
    }

    WsIconButtonVariant.Filled -> {
      container = colors.action
      content = colors.onAction
    }

    WsIconButtonVariant.Tonal -> {
      container = colors.infoContainer
      content = colors.onInfoContainer
    }

    WsIconButtonVariant.Outlined -> {
      container = MaterialTheme.colorScheme.surface
      content = colors.brand
      border = BorderStroke(WsTheme.elevation.outlineWidthSelected, colors.brand)
    }

    WsIconButtonVariant.Danger -> {
      container = colors.danger
      content = colors.onDanger
    }
  }
  if (tint != Color.Unspecified) content = tint

  Surface(
    onClick = onClick,
    modifier = modifier.pressScale(interactionSource),
    enabled = enabled,
    shape = CircleShape,
    color = if (enabled) container else if (variant == WsIconButtonVariant.Standard) {
      Color.Transparent
    } else colors.disabledContainer,
    contentColor = if (enabled) content else colors.onDisabled,
    border = if (enabled) border else null,
    interactionSource = interactionSource,
  ) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(24.dp))
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsIconButtonPreview() {
  WsPreviewSurface {
    WsIconButton(Icons.Default.Settings, "ตั้งค่า", onClick = {})
    WsIconButton(Icons.Default.Add, "เพิ่ม", onClick = {}, variant = WsIconButtonVariant.Filled,
      size = 64.dp)
    WsIconButton(Icons.Default.Add, "เพิ่ม", onClick = {}, variant = WsIconButtonVariant.Tonal)
    WsIconButton(Icons.Default.Close, "ปิด", onClick = {}, variant = WsIconButtonVariant.Outlined)
    WsIconButton(Icons.Default.Close, "ลบ", onClick = {}, variant = WsIconButtonVariant.Danger)
    WsIconButton(Icons.Default.Close, "ปิด", onClick = {}, enabled = false,
      variant = WsIconButtonVariant.Tonal)
  }
}
