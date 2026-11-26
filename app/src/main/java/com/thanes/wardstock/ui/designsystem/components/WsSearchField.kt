package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Pill-shaped search input with a leading magnifier and a clear button when [query] is not
 * empty. [onSearch] is invoked from the keyboard's Search action.
 */
@Composable
fun WsSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = stringResource(R.string.ws_search),
  onSearch: (() -> Unit)? = null,
  enabled: Boolean = true,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier.defaultMinSize(minHeight = WsTheme.spacing.touchMin),
    enabled = enabled,
    textStyle = MaterialTheme.typography.bodyLarge,
    placeholder = { Text(placeholder) },
    leadingIcon = {
      Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(24.dp))
    },
    trailingIcon = if (query.isNotEmpty()) {
      {
        WsIconButton(
          icon = Icons.Default.Clear,
          contentDescription = stringResource(R.string.ws_clear),
          onClick = { onQueryChange("") },
          size = 48.dp
        )
      }
    } else null,
    singleLine = true,
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
    shape = WsTheme.shapes.pill,
    colors = wsTextFieldColors(),
  )
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsSearchFieldPreview() {
  WsPreviewSurface {
    WsSearchField(query = "", onQueryChange = {}, placeholder = "ค้นหาชื่อยา")
    WsSearchField(query = "พาราเซตามอล", onQueryChange = {}, placeholder = "ค้นหาชื่อยา")
  }
}
