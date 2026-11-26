package com.thanes.wardstock.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.theme.WardStockTheme

/** Shared wrapper for design-system `@Preview`s: theme + calm background + padding. */
@Composable
internal fun WsPreviewSurface(content: @Composable () -> Unit) {
  WardStockTheme {
    Column(
      modifier = Modifier
        .background(MaterialTheme.colorScheme.background)
        .padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      content()
    }
  }
}
