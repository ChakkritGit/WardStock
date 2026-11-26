package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsIcons
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Quantity control: large (64dp) minus / plus buttons around an animated number.
 * Buttons disable at [min] / [max]. The value is clamped, so callers can pass any step size.
 * Stateless: keep the value in your own state and update it in [onValueChange].
 */
@Composable
fun WsQuantityStepper(
  value: Int,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
  min: Int = 0,
  max: Int = Int.MAX_VALUE,
  step: Int = 1,
  enabled: Boolean = true,
  decreaseDescription: String = stringResource(R.string.ws_decrease),
  increaseDescription: String = stringResource(R.string.ws_increase),
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
  ) {
    WsIconButton(
      icon = WsIcons.Remove,
      contentDescription = decreaseDescription,
      onClick = { onValueChange((value - step).coerceAtLeast(min)) },
      variant = WsIconButtonVariant.Tonal,
      size = WsTheme.spacing.touchLarge,
      enabled = enabled && value > min
    )
    Box(
      modifier = Modifier.defaultMinSize(minWidth = 72.dp),
      contentAlignment = Alignment.Center
    ) {
      WsAnimatedCounter(
        count = value,
        color = MaterialTheme.colorScheme.onSurface
      )
    }
    WsIconButton(
      icon = Icons.Default.Add,
      contentDescription = increaseDescription,
      onClick = { onValueChange((value + step).coerceAtMost(max)) },
      variant = WsIconButtonVariant.Filled,
      size = WsTheme.spacing.touchLarge,
      enabled = enabled && value < max
    )
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsQuantityStepperPreview() {
  WsPreviewSurface {
    WsQuantityStepper(value = 5, onValueChange = {}, min = 1, max = 20)
    WsQuantityStepper(value = 1, onValueChange = {}, min = 1, max = 20)
  }
}
