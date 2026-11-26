package com.thanes.wardstock.ui.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A dialog window builds its own composition and resets [LocalContext] to the activity, which
 * drops the language chosen in `LocalizedAppWrapper` (strings in dialogs showed English while the
 * app was in Thai). Use this instead of [Dialog] so the content keeps the app-localized context.
 */
@Composable
fun LocalizedDialog(
  onDismissRequest: () -> Unit,
  properties: DialogProperties = DialogProperties(),
  content: @Composable () -> Unit
) {
  val localizedContext = LocalContext.current
  Dialog(onDismissRequest = onDismissRequest, properties = properties) {
    CompositionLocalProvider(LocalContext provides localizedContext, content = content)
  }
}
