package com.thanes.wardstock.screens.home

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.theme.WsTheme
import kotlinx.coroutines.delay
import java.time.LocalDateTime

/** A number whose digits roll when it changes. Kept for existing callers; see [WsAnimatedCounter]. */
@Composable
fun AnimatedCounter(
  count: Int,
  modifier: Modifier = Modifier,
  style: TextStyle = MaterialTheme.typography.displayLarge
) {
  WsAnimatedCounter(count = count, modifier = modifier, style = style)
}

/** Current local date and time, refreshed once at the start of every minute. */
@Composable
fun rememberMinuteClock(): State<LocalDateTime> {
  val now = remember { mutableStateOf(LocalDateTime.now()) }
  LaunchedEffect(Unit) {
    while (true) {
      val current = LocalDateTime.now()
      now.value = current
      delay((60 - current.second) * 1000L - current.nano / 1_000_000L)
    }
  }
  return now
}

/** HH:mm clock whose digits roll upward as time passes. */
@Composable
fun LiveClock(
  time: LocalDateTime,
  modifier: Modifier = Modifier,
  style: TextStyle = WsTheme.typography.numeralMedium,
  color: Color = Color.Unspecified
) {
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    WsAnimatedCounter(time.hour / 10, style = style, color = color)
    WsAnimatedCounter(time.hour % 10, style = style, color = color)
    Text(":", style = style, color = color)
    WsAnimatedCounter(time.minute / 10, style = style, color = color)
    WsAnimatedCounter(time.minute % 10, style = style, color = color)
  }
}
