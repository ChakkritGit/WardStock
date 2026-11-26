package com.thanes.wardstock.ui.components.splashscreen

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.theme.WsTheme
import kotlinx.coroutines.delay

private enum class SplashPhase { Initial, Expanding, Fading }

@Composable
fun SplashScreen(
  onAnimationComplete: () -> Unit
) {
  val motion = WsTheme.motion
  var phase by remember { mutableStateOf(SplashPhase.Initial) }

  val slowToFast = CubicBezierEasing(0.4f, 0f, 1f, 1f)

  val logoScale by animateFloatAsState(
    targetValue = if (phase == SplashPhase.Initial) 1f else 500f,
    animationSpec = motion.tween(
      durationMillis = 500,
      easing = if (phase == SplashPhase.Expanding) slowToFast else motion.emphasized
    ),
    label = "logoScale"
  )

  val logoAlpha by animateFloatAsState(
    targetValue = if (phase == SplashPhase.Fading) 0f else 1f,
    animationSpec = motion.tween(durationMillis = 50, easing = slowToFast),
    label = "logoAlpha"
  )

  val textAlpha by animateFloatAsState(
    targetValue = if (phase == SplashPhase.Initial) 1f else 0f,
    animationSpec = motion.tween(durationMillis = 500, easing = slowToFast),
    label = "textAlpha"
  )

  LaunchedEffect(Unit) {
    delay(300)
    phase = SplashPhase.Expanding

    delay(400)
    phase = SplashPhase.Fading

    delay(80)
    onAnimationComplete()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .scale(logoScale)
        .alpha(logoAlpha),
      contentAlignment = Alignment.Center
    ) {
      Surface(
        modifier = Modifier.size(72.dp),
        shape = WsTheme.shapes.card,
        color = WsTheme.colors.brand,
        shadowElevation = WsTheme.elevation.raised
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "W",
            color = WsTheme.colors.onBrand,
            style = MaterialTheme.typography.displaySmall
          )
        }
      }
    }

    Column(
      modifier = Modifier
        .alpha(textAlpha)
        .offset(y = 112.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineSmall,
        color = WsTheme.colors.brand
      )
      Text(
        text = stringResource(R.string.app_description_login),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = WsTheme.spacing.xs)
      )
    }

    if (phase == SplashPhase.Initial) {
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(WsTheme.spacing.iconLg),
          color = WsTheme.colors.action,
          strokeWidth = 3.dp
        )
        Text(
          text = "${stringResource(R.string.is_Loading)}...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = WsTheme.spacing.md)
        )
      }
    }
  }
}
