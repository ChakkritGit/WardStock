package com.thanes.wardstock.ui.components.dialog

import com.thanes.wardstock.ui.designsystem.LocalizedDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.GifDecoder
import com.thanes.wardstock.ui.theme.WsTheme

/** Blocking "please wait" dialog with an animated image. Cannot be dismissed by the user. */
@Composable
fun AlertDialogCustom(
  dialogTitle: String,
  dialogText: String,
  icon: Int,
) {
  val context = LocalContext.current
  val imageLoader = remember(context) {
    ImageLoader.Builder(context)
      .components { add(GifDecoder.Factory()) }
      .build()
  }

  LocalizedDialog(
    onDismissRequest = {},
    properties = DialogProperties(
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
      usePlatformDefaultWidth = false
    )
  ) {
    Surface(
      modifier = Modifier
        .padding(WsTheme.spacing.lg)
        .widthIn(max = 520.dp)
        .fillMaxWidth(),
      shape = WsTheme.shapes.dialog,
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = WsTheme.elevation.overlay
    ) {
      Column(
        modifier = Modifier.padding(WsTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        AsyncImage(
          model = icon,
          contentDescription = null,
          imageLoader = imageLoader,
          modifier = Modifier.size(200.dp)
        )
        Text(
          text = dialogTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center
        )
        Text(
          text = dialogText,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}
