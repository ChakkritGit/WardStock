package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Selectable filter chip (pill). The tappable area is 56dp tall while the visible pill is 44dp.
 * Selected chips are filled navy and show a check mark when no [leadingIcon] is given.
 */
@Composable
fun WsChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
  enabled: Boolean = true,
) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val motion = WsTheme.motion
  val interactionSource = remember { MutableInteractionSource() }

  val container by animateColorAsState(
    if (selected) colors.brand else scheme.surface, motion.short(), label = "wsChipContainer"
  )
  val content by animateColorAsState(
    if (selected) colors.onBrand else scheme.onSurface, motion.short(), label = "wsChipContent"
  )
  val borderColor by animateColorAsState(
    if (selected) colors.brand else scheme.outline, motion.short(), label = "wsChipBorder"
  )

  Box(
    modifier = modifier
      .defaultMinSize(minHeight = WsTheme.spacing.touchMin)
      .pressScale(interactionSource)
      .selectable(
        selected = selected,
        enabled = enabled,
        role = Role.Checkbox,
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      shape = WsTheme.shapes.pill,
      color = if (enabled) container else colors.disabledContainer,
      contentColor = if (enabled) content else colors.onDisabled,
      border = BorderStroke(1.dp, if (enabled) borderColor else scheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier
          .defaultMinSize(minHeight = 44.dp)
          .padding(horizontal = WsTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        val icon = leadingIcon ?: if (selected) Icons.Default.Check else null
        if (icon != null) {
          Icon(icon, contentDescription = null, modifier = Modifier.size(WsTheme.spacing.iconSm))
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsChipPreview() {
  WsPreviewSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      WsChip("ทั้งหมด", selected = true, onClick = {})
      WsChip("ยาเม็ด", selected = false, onClick = {})
      WsChip("ยาน้ำ", selected = false, onClick = {})
    }
  }
}
