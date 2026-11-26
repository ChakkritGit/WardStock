package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsIcons
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

/** Colors shared by every Ws text input (also used by [WsSearchField], [WsDropdownField]). */
@Composable
internal fun wsTextFieldColors(): TextFieldColors {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  return OutlinedTextFieldDefaults.colors(
    focusedTextColor = scheme.onSurface,
    unfocusedTextColor = scheme.onSurface,
    disabledTextColor = colors.onDisabled,
    errorTextColor = scheme.onSurface,
    focusedContainerColor = scheme.surface,
    unfocusedContainerColor = scheme.surface,
    errorContainerColor = scheme.surface,
    disabledContainerColor = colors.disabledContainer,
    cursorColor = colors.action,
    errorCursorColor = colors.danger,
    focusedBorderColor = colors.action,
    unfocusedBorderColor = scheme.outline,
    errorBorderColor = colors.danger,
    disabledBorderColor = scheme.outlineVariant,
    focusedLeadingIconColor = colors.action,
    unfocusedLeadingIconColor = scheme.onSurfaceVariant,
    errorLeadingIconColor = colors.dangerText,
    disabledLeadingIconColor = colors.onDisabled,
    focusedTrailingIconColor = scheme.onSurfaceVariant,
    unfocusedTrailingIconColor = scheme.onSurfaceVariant,
    errorTrailingIconColor = colors.dangerText,
    disabledTrailingIconColor = colors.onDisabled,
    focusedLabelColor = colors.action,
    unfocusedLabelColor = scheme.onSurfaceVariant,
    errorLabelColor = colors.dangerText,
    disabledLabelColor = colors.onDisabled,
    focusedPlaceholderColor = scheme.onSurfaceVariant,
    unfocusedPlaceholderColor = scheme.onSurfaceVariant,
    disabledPlaceholderColor = colors.onDisabled,
    focusedSupportingTextColor = scheme.onSurfaceVariant,
    unfocusedSupportingTextColor = scheme.onSurfaceVariant,
    errorSupportingTextColor = colors.dangerText,
    disabledSupportingTextColor = colors.onDisabled,
  )
}

/**
 * Outlined text input, 56dp+ tall, 18sp text.
 *
 * Pass [errorText] to show an error (the field turns red and the text replaces
 * [supportingText]). With [isPassword] the text is masked and a show/hide toggle is added.
 */
@Composable
fun WsTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
  placeholder: String? = null,
  supportingText: String? = null,
  errorText: String? = null,
  leadingIcon: ImageVector? = null,
  trailingContent: (@Composable () -> Unit)? = null,
  isPassword: Boolean = false,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  interactionSource: MutableInteractionSource? = null,
) {
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  val masked = isPassword && !passwordVisible
  val effectiveOptions =
    if (isPassword && (keyboardOptions.keyboardType == KeyboardType.Text ||
        keyboardOptions.keyboardType == KeyboardType.Unspecified)
    ) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.defaultMinSize(minHeight = WsTheme.spacing.touchMin),
    enabled = enabled,
    readOnly = readOnly,
    textStyle = MaterialTheme.typography.bodyLarge,
    label = label?.let { { Text(it) } },
    placeholder = placeholder?.let { { Text(it) } },
    leadingIcon = leadingIcon?.let { icon ->
      { Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp)) }
    },
    trailingIcon = when {
      isPassword -> {
        {
          WsIconButton(
            icon = if (passwordVisible) WsIcons.VisibilityOff else WsIcons.Visibility,
            contentDescription = stringResource(
              if (passwordVisible) R.string.ws_hide_password else R.string.ws_show_password
            ),
            onClick = { passwordVisible = !passwordVisible },
            size = 48.dp
          )
        }
      }

      trailingContent != null -> trailingContent
      else -> null
    },
    supportingText = (errorText ?: supportingText)?.let { { Text(it) } },
    isError = errorText != null,
    visualTransformation = if (masked) PasswordVisualTransformation() else visualTransformation,
    keyboardOptions = effectiveOptions,
    keyboardActions = keyboardActions,
    singleLine = singleLine,
    maxLines = maxLines,
    minLines = minLines,
    interactionSource = interactionSource,
    shape = WsTheme.shapes.field,
    colors = wsTextFieldColors(),
  )
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsTextFieldPreview() {
  WsPreviewSurface {
    WsTextField(
      value = "สมชาย",
      onValueChange = {},
      label = "ชื่อผู้ใช้",
      leadingIcon = Icons.Default.Person,
      supportingText = "ใช้ชื่อตามบัตรพนักงาน",
      modifier = Modifier.defaultMinSize(minWidth = 360.dp)
    )
    WsTextField(
      value = "1234",
      onValueChange = {},
      label = "รหัสผ่าน",
      leadingIcon = Icons.Default.Lock,
      isPassword = true,
      errorText = "รหัสผ่านไม่ถูกต้อง",
      modifier = Modifier.defaultMinSize(minWidth = 360.dp)
    )
  }
}
