package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

enum class WsButtonVariant {
  /** The one main action of an area (vivid blue). */
  Primary,

  /** Outlined, for the alternative action next to a Primary. */
  Secondary,

  /** Soft tinted fill, for medium-emphasis actions. */
  Tonal,

  /** Destructive or irreversible action (red). */
  Danger,

  /** Lowest emphasis, no container. */
  Text,
}

enum class WsButtonSize {
  /** 56dp tall. */
  Medium,

  /** 64dp tall. Use for the primary action of a screen. */
  Large,
}

/**
 * Standard button. One [WsButtonVariant.Primary] per area.
 *
 * While [loading] the label is hidden behind a spinner but keeps its space, so the button width
 * does not change, and clicks are ignored.
 */
@Composable
fun WsButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: WsButtonVariant = WsButtonVariant.Primary,
  size: WsButtonSize = WsButtonSize.Medium,
  leadingIcon: ImageVector? = null,
  loading: Boolean = false,
  enabled: Boolean = true,
  fullWidth: Boolean = false,
) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val motion = WsTheme.motion
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()

  val targetContainer: Color
  val targetContent: Color
  var border: BorderStroke? = null
  when {
    !enabled -> {
      targetContainer = if (variant == WsButtonVariant.Text) Color.Transparent
      else colors.disabledContainer
      targetContent = colors.onDisabled
    }

    else -> when (variant) {
      WsButtonVariant.Primary -> {
        targetContainer = if (pressed) colors.actionPressed else colors.action
        targetContent = colors.onAction
      }

      WsButtonVariant.Secondary -> {
        targetContainer = if (pressed) scheme.primaryContainer else scheme.surface
        targetContent = colors.brand
        border = BorderStroke(WsTheme.elevation.outlineWidthSelected, colors.brand)
      }

      WsButtonVariant.Tonal -> {
        targetContainer = if (pressed) scheme.primaryContainer else colors.infoContainer
        targetContent = colors.onInfoContainer
      }

      WsButtonVariant.Danger -> {
        targetContainer = colors.danger
        targetContent = colors.onDanger
      }

      WsButtonVariant.Text -> {
        targetContainer = if (pressed) colors.infoContainer else Color.Transparent
        targetContent = colors.action
      }
    }
  }
  val container by animateColorAsState(targetContainer, motion.short(), label = "wsButtonContainer")
  val content by animateColorAsState(targetContent, motion.short(), label = "wsButtonContent")

  val height = if (size == WsButtonSize.Large) WsTheme.spacing.touchLarge
  else WsTheme.spacing.touchMin
  val horizontalPadding = if (size == WsButtonSize.Large) WsTheme.spacing.xl
  else WsTheme.spacing.lg
  val textStyle = if (size == WsButtonSize.Large) MaterialTheme.typography.titleMedium
  else MaterialTheme.typography.labelLarge
  val loadingDescription = stringResource(R.string.ws_loading)

  Surface(
    onClick = onClick,
    modifier = modifier
      .pressScale(interactionSource)
      .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.defaultMinSize(minWidth = 96.dp))
      .semantics { if (loading) stateDescription = loadingDescription },
    enabled = enabled && !loading,
    shape = WsTheme.shapes.button,
    color = container,
    contentColor = content,
    border = border,
    interactionSource = interactionSource,
  ) {
    Box(
      modifier = Modifier
        .defaultMinSize(minHeight = height)
        .padding(horizontal = horizontalPadding),
      contentAlignment = Alignment.Center
    ) {
      Row(
        modifier = Modifier.alpha(if (loading) 0f else 1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        if (leadingIcon != null) {
          Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(24.dp))
        }
        Text(text = text, style = textStyle, textAlign = TextAlign.Center)
      }
      if (loading) {
        CircularProgressIndicator(
          modifier = Modifier.size(24.dp),
          color = content,
          strokeWidth = 3.dp
        )
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsButtonPreview() {
  WsPreviewSurface {
    WsButton("ยืนยันการจ่ายยา", onClick = {}, size = WsButtonSize.Large, fullWidth = true,
      leadingIcon = Icons.Default.Check)
    WsButton("เพิ่มรายการ", onClick = {}, variant = WsButtonVariant.Secondary,
      leadingIcon = Icons.Default.Add)
    WsButton("แก้ไข", onClick = {}, variant = WsButtonVariant.Tonal)
    WsButton("ลบรายการ", onClick = {}, variant = WsButtonVariant.Danger)
    WsButton("ยกเลิก", onClick = {}, variant = WsButtonVariant.Text)
    WsButton("กำลังบันทึก", onClick = {}, loading = true)
    WsButton("ไม่พร้อมใช้งาน", onClick = {}, enabled = false)
  }
}
