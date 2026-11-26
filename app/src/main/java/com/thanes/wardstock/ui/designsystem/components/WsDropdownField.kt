package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Read-only dropdown (select) built on ExposedDropdownMenuBox.
 *
 * ```
 * WsDropdownField(selected = group, options = groups, onSelected = { vm.select(it) },
 *   optionLabel = { it.name }, label = stringResource(R.string.group))
 * ```
 * Menu rows are at least 56dp tall. [selected] may be null (shows [placeholder]).
 */
@Composable
fun <T> WsDropdownField(
  selected: T?,
  options: List<T>,
  onSelected: (T) -> Unit,
  optionLabel: (T) -> String,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String? = null,
  supportingText: String? = null,
  errorText: String? = null,
  leadingIcon: ImageVector? = null,
  enabled: Boolean = true,
) {
  var expanded by remember { mutableStateOf(false) }
  val scheme = MaterialTheme.colorScheme

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { if (enabled) expanded = it },
    modifier = modifier
  ) {
    OutlinedTextField(
      value = selected?.let(optionLabel).orEmpty(),
      onValueChange = {},
      modifier = Modifier
        .fillMaxWidth()
        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
        .defaultMinSize(minHeight = WsTheme.spacing.touchMin),
      enabled = enabled,
      readOnly = true,
      textStyle = MaterialTheme.typography.bodyLarge,
      label = label?.let { { Text(it) } },
      placeholder = placeholder?.let { { Text(it) } },
      leadingIcon = leadingIcon?.let { icon ->
        { Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) }
      },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      supportingText = (errorText ?: supportingText)?.let { { Text(it) } },
      isError = errorText != null,
      singleLine = true,
      shape = WsTheme.shapes.field,
      colors = wsTextFieldColors(),
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      shape = WsTheme.shapes.field,
      containerColor = scheme.surface,
      tonalElevation = 0.dp,
      shadowElevation = WsTheme.elevation.floating,
      border = BorderStroke(WsTheme.elevation.outlineWidth, scheme.outlineVariant),
    ) {
      options.forEach { option ->
        val isSelected = option == selected
        DropdownMenuItem(
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
            ) {
              Text(
                text = optionLabel(option),
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) WsTheme.colors.brand else scheme.onSurface
              )
            }
          },
          trailingIcon = if (isSelected) {
            {
              Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = WsTheme.colors.action,
                modifier = Modifier.size(24.dp)
              )
            }
          } else null,
          onClick = {
            onSelected(option)
            expanded = false
          },
          modifier = Modifier.defaultMinSize(minHeight = WsTheme.spacing.touchMin)
        )
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsDropdownFieldPreview() {
  WsPreviewSurface {
    WsDropdownField(
      selected = "หอผู้ป่วยใน 3",
      options = listOf("หอผู้ป่วยใน 3", "หอผู้ป่วยวิกฤต", "ห้องฉุกเฉิน"),
      onSelected = {},
      optionLabel = { it },
      label = "หอผู้ป่วย",
      modifier = Modifier.defaultMinSize(minWidth = 360.dp)
    )
  }
}
