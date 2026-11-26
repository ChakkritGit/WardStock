package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

private class CounterDirection(var last: Int, var increasing: Boolean = true)

/**
 * Number whose digits roll vertically when [count] changes: upward when it grows, downward
 * when it shrinks. Only the digits that actually change animate. Snaps when system animations
 * are off. Default style is the tabular "numeral" style so digits do not jitter.
 */
@Composable
fun WsAnimatedCounter(
  count: Int,
  modifier: Modifier = Modifier,
  style: TextStyle = WsTheme.typography.numeralLarge,
  color: Color = Color.Unspecified,
) {
  val motion = WsTheme.motion
  val direction = remember { CounterDirection(count) }
  if (direction.last != count) {
    direction.increasing = count > direction.last
    direction.last = count
  }
  val text = count.toString()
  val increasing = direction.increasing

  Row(modifier = modifier.clearAndSetSemantics { contentDescription = text }) {
    text.forEachIndexed { index, char ->
      // Key by position from the right so units stay the same slot when digits are added.
      key(text.length - index) {
        if (motion.reduceMotion) {
          Text(text = char.toString(), style = style, color = color)
        } else {
          AnimatedContent(
            targetState = char,
            transitionSpec = {
              val sign = if (increasing) 1 else -1
              (slideInVertically(motion.medium()) { it * sign } + fadeIn(motion.short()))
                .togetherWith(
                  slideOutVertically(motion.medium()) { -it * sign } + fadeOut(motion.short())
                )
            },
            label = "wsCounterDigit"
          ) { digit ->
            Text(text = digit.toString(), style = style, color = color)
          }
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsAnimatedCounterPreview() {
  WsPreviewSurface {
    WsAnimatedCounter(count = 128)
    WsAnimatedCounter(count = 7, style = WsTheme.typography.numeralXL)
  }
}
