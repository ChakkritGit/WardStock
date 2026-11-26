package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/**
 * Round tinted badge for list rows: shows an [icon], or the first character(s) of [text].
 * Decorative (no content description); the row's title carries the meaning.
 */
@Composable
fun WsAvatar(
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  text: String? = null,
  tone: WsTone = WsTone.Info,
  size: Dp = 48.dp,
) {
  val colors = WsTheme.colors
  Box(
    modifier = modifier
      .size(size)
      .background(colors.container(tone), CircleShape),
    contentAlignment = Alignment.Center
  ) {
    when {
      icon != null -> Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.onContainer(tone),
        modifier = Modifier.size(size / 2)
      )

      !text.isNullOrBlank() -> Text(
        text = text.trim().take(2),
        style = MaterialTheme.typography.titleSmall,
        color = colors.onContainer(tone),
        textAlign = TextAlign.Center,
        maxLines = 1
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsAvatarPreview() {
  WsPreviewSurface {
    WsAvatar(icon = Icons.Default.Person)
    WsAvatar(text = "สม", tone = WsTone.Success)
    WsAvatar(text = "ภก", tone = WsTone.Warning, size = 64.dp)
  }
}
