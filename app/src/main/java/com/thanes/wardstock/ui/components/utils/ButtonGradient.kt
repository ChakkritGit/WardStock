package com.thanes.wardstock.ui.components.utils

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Gradient button kept for existing callers. New code should use `WsButton`; this one follows the
 * same tokens (brand gradient, 56dp minimum height, press feedback).
 */
@Composable
fun GradientButton(
  text: String? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  textSize: TextUnit? = null,
  fontWeight: FontWeight? = null,
  textColor: Color = WsTheme.colors.onAction,
  disabledTextColor: Color = WsTheme.colors.onDisabled,
  enabled: Boolean = true,
  gradient: Brush = Brush.verticalGradient(listOf(WsTheme.colors.action, WsTheme.colors.brand)),
  disabledGradient: Brush = Brush.verticalGradient(
    listOf(WsTheme.colors.disabledContainer, WsTheme.colors.disabledContainer)
  ),
  contentPadding: PaddingValues = PaddingValues(
    horizontal = WsTheme.spacing.lg,
    vertical = WsTheme.spacing.xs
  ),
  shape: Shape = WsTheme.shapes.button,
  content: (@Composable () -> Unit)? = null
) {
  val interactionSource = remember { MutableInteractionSource() }
  val alpha by animateFloatAsState(
    targetValue = if (enabled) 1f else 0.6f,
    animationSpec = WsTheme.motion.short(),
    label = "gradientButtonAlpha"
  )

  Box(
    modifier = modifier
      .pressScale(interactionSource)
      .alpha(alpha)
      .clip(shape)
      .background(brush = if (enabled) gradient else disabledGradient, shape = shape)
      .clickable(
        interactionSource = interactionSource,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick
      )
      .defaultMinSize(minHeight = WsTheme.spacing.touchMin)
      .padding(contentPadding),
    contentAlignment = Alignment.Center
  ) {
    when {
      content != null -> content()
      text != null -> {
        val base = MaterialTheme.typography.labelLarge
        Text(
          text = text,
          color = if (enabled) textColor else disabledTextColor,
          style = base.copy(
            fontSize = if (textSize != null && textSize.isSpecified) textSize else base.fontSize,
            fontWeight = fontWeight ?: base.fontWeight
          )
        )
      }
    }
  }
}
