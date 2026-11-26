package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/**
 * Shared layout for empty / error / informational full-area states: tinted icon disc, title,
 * message and an optional single action. Used by [WsEmptyState] and [WsErrorState].
 */
@Composable
internal fun WsStateView(
  icon: ImageVector,
  tone: WsTone,
  title: String,
  message: String?,
  modifier: Modifier = Modifier,
  action: @Composable (() -> Unit)? = null,
) {
  val colors = WsTheme.colors
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(
      modifier = Modifier
        .widthIn(max = 480.dp)
        .padding(WsTheme.spacing.lg),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
    ) {
      Box(
        modifier = Modifier
          .size(104.dp)
          .background(colors.container(tone), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = colors.onContainer(tone),
          modifier = Modifier.size(WsTheme.spacing.iconXl)
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = WsTheme.spacing.xs)
      )
      if (message != null) {
        Text(
          text = message,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
      if (action != null) {
        Box(modifier = Modifier.padding(top = WsTheme.spacing.sm)) { action() }
      }
    }
  }
}

/**
 * "Nothing to show" state for empty lists and searches. Fills its parent and centers itself.
 * Provide [actionLabel] + [onAction] for a single call-to-action (e.g. "Add drug").
 */
@Composable
fun WsEmptyState(
  modifier: Modifier = Modifier,
  title: String = stringResource(R.string.ws_empty_title),
  message: String? = null,
  icon: ImageVector = Icons.Default.Search,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  WsStateView(
    icon = icon,
    tone = WsTone.Info,
    title = title,
    message = message,
    modifier = modifier,
    action = if (actionLabel != null && onAction != null) {
      { WsButton(text = actionLabel, onClick = onAction, size = WsButtonSize.Large) }
    } else null
  )
}

@Preview(showBackground = true, widthDp = 420, heightDp = 480)
@Composable
private fun WsEmptyStatePreview() {
  WsPreviewSurface {
    WsEmptyState(
      title = "ยังไม่มีรายการยา",
      message = "เพิ่มรายการยาแรกเพื่อเริ่มใช้งานตู้",
      icon = Icons.Default.Search,
      actionLabel = "เพิ่มยา",
      onAction = {}
    )
  }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 360)
@Composable
private fun WsEmptyStateWithIconPreview() {
  WsPreviewSurface {
    WsEmptyState(
      title = "ไม่พบผลลัพธ์",
      message = "ลองค้นหาด้วยคำอื่น",
      icon = Icons.Default.Add
    )
  }
}
