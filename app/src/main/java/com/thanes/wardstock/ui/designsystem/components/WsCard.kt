package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Card surface: white, 20dp corners, 1dp outline, no shadow unless [raised].
 *
 * Static when [onClick] is null. Clickable cards scale to 0.97 while pressed. [selected] swaps
 * the outline for a 2dp action-blue border and tints the container.
 */
@Composable
fun WsCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  selected: Boolean = false,
  enabled: Boolean = true,
  raised: Boolean = false,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  contentPadding: PaddingValues = PaddingValues(WsTheme.spacing.md),
  shape: Shape = WsTheme.shapes.card,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = WsTheme.colors
  val elevation = WsTheme.elevation
  val motion = WsTheme.motion
  val scheme = MaterialTheme.colorScheme

  val container by animateColorAsState(
    targetValue = if (selected) {
      scheme.secondaryContainer.copy(alpha = 0.45f).compositeOver(containerColor)
    } else containerColor,
    animationSpec = motion.short(),
    label = "wsCardContainer"
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) colors.action else scheme.outlineVariant,
    animationSpec = motion.short(),
    label = "wsCardBorder"
  )
  val border = BorderStroke(
    width = if (selected) elevation.outlineWidthSelected else elevation.outlineWidth,
    color = borderColor
  )

  val interactionSource = remember { MutableInteractionSource() }
  val base = modifier
    .then(if (onClick != null) Modifier.pressScale(interactionSource) else Modifier)
    .then(
      if (raised) {
        Modifier.shadow(
          elevation = elevation.raised,
          shape = shape,
          clip = false,
          ambientColor = elevation.shadowAmbient,
          spotColor = elevation.shadowSpot
        )
      } else Modifier
    )
    .then(if (enabled) Modifier else Modifier.alpha(0.6f))

  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = base,
      enabled = enabled,
      shape = shape,
      color = container,
      border = border,
      interactionSource = interactionSource,
    ) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  } else {
    Surface(modifier = base, shape = shape, color = container, border = border) {
      Column(modifier = Modifier.padding(contentPadding), content = content)
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsCardPreview() {
  WsPreviewSurface {
    WsCard {
      Text("พาราเซตามอล 500 มก.", style = MaterialTheme.typography.titleMedium)
      Text("คงเหลือ 120 เม็ด", style = MaterialTheme.typography.bodyMedium)
    }
    WsCard(onClick = {}, raised = true) {
      Text("การ์ดที่กดได้", style = MaterialTheme.typography.titleMedium)
    }
    WsCard(onClick = {}, selected = true) {
      Text("รายการที่เลือกอยู่", style = MaterialTheme.typography.titleMedium)
    }
  }
}
