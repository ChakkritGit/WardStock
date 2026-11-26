package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/**
 * Read-only status pill (32dp tall) tinted by [tone]. Not interactive; use [WsChip] for
 * filters. Set [dot] to show a small leading status dot, or pass an [icon].
 */
@Composable
fun WsStatusBadge(
  text: String,
  modifier: Modifier = Modifier,
  tone: WsTone = WsTone.Neutral,
  icon: ImageVector? = null,
  dot: Boolean = false,
) {
  val colors = WsTheme.colors
  Row(
    modifier = modifier
      .defaultMinSize(minHeight = 32.dp)
      .background(colors.container(tone), WsTheme.shapes.pill)
      .padding(horizontal = WsTheme.spacing.sm, vertical = WsTheme.spacing.xxs),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    when {
      icon != null -> Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.onContainer(tone),
        modifier = Modifier.size(WsTheme.spacing.iconSm)
      )

      dot -> Box(
        Modifier
          .size(8.dp)
          .background(colors.accent(tone), CircleShape)
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = colors.onContainer(tone),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsStatusBadgePreview() {
  WsPreviewSurface {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      WsStatusBadge("ปกติ", tone = WsTone.Success, dot = true)
      WsStatusBadge("ใกล้หมด", tone = WsTone.Warning, dot = true)
      WsStatusBadge("หมดแล้ว", tone = WsTone.Danger, dot = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      WsStatusBadge("ข้อมูล", tone = WsTone.Info)
      WsStatusBadge("ไม่ได้ใช้งาน", tone = WsTone.Neutral)
    }
  }
}
