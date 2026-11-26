package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Modal bottom sheet with design-system shape (28dp top corners), surface color and gutters.
 *
 * Material3 1.5 still marks ModalBottomSheet as experimental; this wrapper contains the opt-in
 * so screens never need `@OptIn`. Create the state with [rememberWsBottomSheetState] if you
 * need to hide it programmatically.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WsBottomSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  title: String? = null,
  sheetState: SheetState = rememberWsBottomSheetState(),
  content: @Composable ColumnScope.() -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    sheetState = sheetState,
    shape = WsTheme.shapes.sheet,
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = WsTheme.elevation.none,
    dragHandle = { BottomSheetDefaults.DragHandle() },
  ) {
    Column(
      modifier = Modifier.padding(
        start = WsTheme.spacing.lg,
        end = WsTheme.spacing.lg,
        bottom = WsTheme.spacing.lg
      )
    ) {
      if (title != null) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .padding(bottom = WsTheme.spacing.md)
            .semantics { heading() }
        )
      }
      content()
    }
  }
}

/** Sheet state that opens fully expanded (skips the half-open stop). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberWsBottomSheetState(skipPartiallyExpanded: Boolean = true): SheetState =
  rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = if (skipPartiallyExpanded) {
      setOf(SheetValue.Hidden, SheetValue.Expanded)
    } else {
      setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
    }
  )

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsBottomSheetPreview() {
  WsPreviewSurface {
    // Sheets render in their own window, so only the content layout is previewed here.
    Text("เลือกช่องเก็บยา", style = MaterialTheme.typography.titleLarge)
    WsButton("ตกลง", onClick = {}, fullWidth = true, size = WsButtonSize.Large)
  }
}
