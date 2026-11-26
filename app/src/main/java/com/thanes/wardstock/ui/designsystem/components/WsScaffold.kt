package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface

/**
 * Standard screen frame: calm background, optional [topBar] ([WsTopBar]), [bottomBar] for the
 * screen's primary action, and a [WsMessageHost] when a [messenger] is given.
 *
 * Window insets are not applied (the kiosk hides system bars and the NavHost already pads);
 * the content lambda receives the bar paddings, so always apply them.
 */
@Composable
fun WsScaffold(
  modifier: Modifier = Modifier,
  topBar: @Composable () -> Unit = {},
  bottomBar: @Composable () -> Unit = {},
  messenger: WsMessenger? = null,
  containerColor: Color = MaterialTheme.colorScheme.background,
  content: @Composable (PaddingValues) -> Unit,
) {
  Scaffold(
    modifier = modifier,
    topBar = topBar,
    bottomBar = bottomBar,
    snackbarHost = {
      if (messenger != null) {
        WsMessageHost(messenger = messenger)
      }
    },
    containerColor = containerColor,
    contentWindowInsets = WindowInsets(0.dp),
    content = content
  )
}

@Preview(showBackground = true, widthDp = 600, heightDp = 320)
@Composable
private fun WsScaffoldPreview() {
  WsPreviewSurface {
    WsScaffold(topBar = { WsTopBar(title = "ตั้งค่า", onBack = {}) }) { padding ->
      WsEmptyState(
        modifier = Modifier.padding(padding),
        title = "ยังไม่มีข้อมูล"
      )
    }
  }
}

