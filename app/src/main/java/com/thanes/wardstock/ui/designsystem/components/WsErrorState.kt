package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTone

/**
 * Full-area error state with an optional retry button (shown when [onRetry] is given).
 * Fills its parent and centers itself.
 */
@Composable
fun WsErrorState(
  modifier: Modifier = Modifier,
  title: String = stringResource(R.string.ws_error_title),
  message: String? = null,
  onRetry: (() -> Unit)? = null,
  retryLabel: String = stringResource(R.string.ws_retry),
) {
  WsStateView(
    icon = Icons.Default.Warning,
    tone = WsTone.Danger,
    title = title,
    message = message,
    modifier = modifier,
    action = if (onRetry != null) {
      {
        WsButton(
          text = retryLabel,
          onClick = onRetry,
          size = WsButtonSize.Large,
          variant = WsButtonVariant.Tonal,
          leadingIcon = Icons.Default.Refresh
        )
      }
    } else null
  )
}

@Preview(showBackground = true, widthDp = 420, heightDp = 480)
@Composable
private fun WsErrorStatePreview() {
  WsPreviewSurface {
    WsErrorState(
      title = "โหลดข้อมูลไม่สำเร็จ",
      message = "ตรวจสอบการเชื่อมต่อเครือข่ายแล้วลองอีกครั้ง",
      onRetry = {},
      retryLabel = "ลองอีกครั้ง"
    )
  }
}

