package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Pill-shaped segmented control with an indicator that slides between segments.
 * All segments have equal width; keep labels short (2-3 segments recommended).
 */
@Composable
fun WsSegmentedTabs(
  options: List<String>,
  selectedIndex: Int,
  onSelectedChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val trackPadding = 4.dp

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(WsTheme.spacing.touchMin + trackPadding * 2)
      .background(scheme.surfaceVariant, WsTheme.shapes.pill)
      .padding(trackPadding)
  ) {
    val count = options.size.coerceAtLeast(1)
    val tabWidth = maxWidth / count
    val indicatorOffset by animateDpAsState(
      targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
      animationSpec = motion.medium(),
      label = "wsTabsIndicator"
    )

    Box(
      modifier = Modifier
        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
        .width(tabWidth)
        .height(WsTheme.spacing.touchMin)
        .shadow(
          elevation = WsTheme.elevation.raised / 2,
          shape = WsTheme.shapes.pill,
          clip = false,
          ambientColor = WsTheme.elevation.shadowAmbient,
          spotColor = WsTheme.elevation.shadowSpot
        )
        .background(scheme.surface, WsTheme.shapes.pill)
    )

    Row(modifier = Modifier.selectableGroup()) {
      options.forEachIndexed { index, label ->
        val selected = index == selectedIndex
        val textColor by animateColorAsState(
          targetValue = if (selected) colors.brand else scheme.onSurfaceVariant,
          animationSpec = motion.short(),
          label = "wsTabText"
        )
        val interactionSource = remember { MutableInteractionSource() }
        Box(
          modifier = Modifier
            .width(tabWidth)
            .height(WsTheme.spacing.touchMin)
            .pressScale(interactionSource)
            .selectable(
              selected = selected,
              interactionSource = interactionSource,
              indication = null,
              role = Role.Tab,
              onClick = { onSelectedChange(index) }
            ),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label,
            style = if (selected) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.labelLarge,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = WsTheme.spacing.xs)
          )
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsSegmentedTabsPreview() {
  WsPreviewSurface {
    WsSegmentedTabs(
      options = listOf("ทั้งหมด", "ใกล้หมด", "หมดแล้ว"),
      selectedIndex = 1,
      onSelectedChange = {}
    )
  }
}
