package com.thanes.wardstock.ui.components.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.theme.WsTheme

private const val MAX_STAGGER_MS = 360

/**
 * Fades and lifts [content] into place once, delayed by [index] so siblings enter one after the
 * other. The delay is capped so long lists do not feel slow. Instant when animations are off.
 */
@Composable
fun StaggerIn(
  index: Int,
  modifier: Modifier = Modifier,
  stepMillis: Int = 60,
  content: @Composable () -> Unit
) {
  val motion = WsTheme.motion
  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val progress by animateFloatAsState(
    targetValue = if (entered) 1f else 0f,
    animationSpec = motion.tween(
      durationMillis = motion.durationLong,
      delayMillis = (index * stepMillis).coerceAtMost(MAX_STAGGER_MS),
      easing = motion.emphasizedDecelerate
    ),
    label = "staggerIn"
  )

  Box(
    modifier = modifier.graphicsLayer {
      alpha = progress
      translationY = (1f - progress) * 24.dp.toPx()
    }
  ) {
    content()
  }
}
