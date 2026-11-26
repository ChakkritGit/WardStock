package com.thanes.wardstock.ui.components.appbar

import androidx.compose.runtime.Composable
import com.thanes.wardstock.ui.designsystem.components.WsTopBar

/** Standard inner-screen header with a back button. Delegates to the design-system top bar. */
@Composable
fun AppBar(
  title: String,
  onBack: () -> Unit
) {
  WsTopBar(title = title, onBack = onBack)
}
