package com.thanes.wardstock.ui.components.loading

import com.thanes.wardstock.ui.designsystem.LocalizedDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.theme.WsTheme

/** Blocking spinner dialog shown while [isRemoving] (any busy operation). */
@Composable
fun LoadingDialog(isRemoving: Boolean) {
  if (isRemoving) {
    LocalizedDialog(
      onDismissRequest = {},
      properties = DialogProperties(
        dismissOnBackPress = false,
        dismissOnClickOutside = false
      )
    ) {
      Surface(
        shape = WsTheme.shapes.dialog,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = WsTheme.elevation.overlay
      ) {
        Column(
          modifier = Modifier.padding(
            horizontal = WsTheme.spacing.xl,
            vertical = WsTheme.spacing.lg
          ),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          CircularProgressIndicator(
            color = WsTheme.colors.action,
            strokeWidth = 4.dp,
            modifier = Modifier.size(WsTheme.spacing.iconXl)
          )
          Text(
            text = stringResource(R.string.is_Loading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
      }
    }
  }
}
