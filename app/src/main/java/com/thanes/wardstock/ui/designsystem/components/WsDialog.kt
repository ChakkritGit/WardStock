package com.thanes.wardstock.ui.designsystem.components

import com.thanes.wardstock.ui.designsystem.LocalizedDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/** A dialog button. [loading] shows a spinner and blocks clicks (e.g. while saving). */
data class WsDialogAction(
  val label: String,
  val onClick: () -> Unit,
  val enabled: Boolean = true,
  val loading: Boolean = false,
)

internal fun WsTone.defaultIcon(): ImageVector? = when (this) {
  WsTone.Neutral -> null
  WsTone.Info -> Icons.Default.Info
  WsTone.Success -> Icons.Default.CheckCircle
  WsTone.Warning, WsTone.Danger -> Icons.Default.Warning
}

/**
 * Modal dialog, 28dp corners, tone-tinted icon. [primaryAction] is the single emphasized action
 * (red when [tone] is Danger); [secondaryAction] is the outlined alternative (cancel/close).
 * Both buttons are 64dp tall and share the width.
 *
 * Use [content] for extra widgets (fields, lists) below the [body].
 * Pass `icon = null` and [tone] = Neutral for a plain dialog.
 */
@Composable
fun WsDialog(
  onDismissRequest: () -> Unit,
  title: String,
  primaryAction: WsDialogAction,
  modifier: Modifier = Modifier,
  body: String? = null,
  tone: WsTone = WsTone.Neutral,
  icon: ImageVector? = tone.defaultIcon(),
  secondaryAction: WsDialogAction? = null,
  dismissOnOutsideClick: Boolean = true,
  content: (@Composable ColumnScope.() -> Unit)? = null,
) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

  LocalizedDialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(
      dismissOnBackPress = dismissOnOutsideClick,
      dismissOnClickOutside = dismissOnOutsideClick,
      usePlatformDefaultWidth = false
    )
  ) {
    AnimatedVisibility(
      visibleState = visibleState,
      enter = fadeIn(motion.short()) + scaleIn(
        animationSpec = motion.medium(),
        initialScale = 0.92f,
        transformOrigin = TransformOrigin.Center
      ),
    ) {
      Surface(
        modifier = modifier
          .padding(WsTheme.spacing.lg)
          .widthIn(max = 560.dp)
          .fillMaxWidth(),
        shape = WsTheme.shapes.dialog,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = WsTheme.elevation.overlay,
      ) {
        Column(
          modifier = Modifier.padding(WsTheme.spacing.lg),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
        ) {
          if (icon != null) {
            Box(
              modifier = Modifier
                .size(72.dp)
                .background(colors.container(tone), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onContainer(tone),
                modifier = Modifier.size(WsTheme.spacing.iconLg)
              )
            }
          }
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
          )
          if (body != null) {
            Text(
              text = body,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center
            )
          }
          if (content != null) content()
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = WsTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
          ) {
            if (secondaryAction != null) {
              WsButton(
                text = secondaryAction.label,
                onClick = secondaryAction.onClick,
                modifier = Modifier.weight(1f),
                variant = WsButtonVariant.Secondary,
                size = WsButtonSize.Large,
                enabled = secondaryAction.enabled,
                loading = secondaryAction.loading,
                fullWidth = true
              )
            }
            WsButton(
              text = primaryAction.label,
              onClick = primaryAction.onClick,
              modifier = Modifier.weight(1f),
              variant = if (tone == WsTone.Danger) WsButtonVariant.Danger
              else WsButtonVariant.Primary,
              size = WsButtonSize.Large,
              enabled = primaryAction.enabled,
              loading = primaryAction.loading,
              fullWidth = true
            )
          }
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 600, heightDp = 480)
@Composable
private fun WsDialogPreview() {
  WsPreviewSurface {
    // Dialog windows are not rendered by the preview renderer; show the same content in a card.
    Text("WsDialog: ยืนยันการลบ", style = MaterialTheme.typography.titleMedium)
    WsDialogContentPreview()
  }
}

@Composable
private fun WsDialogContentPreview() {
  val colors = WsTheme.colors
  Surface(
    shape = WsTheme.shapes.dialog,
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = WsTheme.elevation.overlay
  ) {
    Column(
      modifier = Modifier.padding(WsTheme.spacing.lg),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
    ) {
      Box(
        Modifier
          .size(72.dp)
          .background(colors.dangerContainer, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(Icons.Default.Warning, null, tint = colors.onDangerContainer)
      }
      Text("ลบรายการยานี้?", style = MaterialTheme.typography.headlineSmall)
      Text(
        "การลบไม่สามารถย้อนกลับได้ ข้อมูลสต็อกของยานี้จะถูกลบออกจากตู้",
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center
      )
      Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)) {
        WsButton("ยกเลิก", {}, Modifier.weight(1f), WsButtonVariant.Secondary, WsButtonSize.Large)
        WsButton("ลบ", {}, Modifier.weight(1f), WsButtonVariant.Danger, WsButtonSize.Large)
      }
    }
  }
}
