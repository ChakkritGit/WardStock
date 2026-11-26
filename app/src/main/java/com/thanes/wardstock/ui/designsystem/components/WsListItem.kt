package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/**
 * List row inside a [WsCard] (so rows get the outline, selected state and press feedback).
 * At least 72dp tall. Put a [WsAvatar] in [leading] and a [WsStatusBadge], icon or text in
 * [trailing].
 */
@Composable
fun WsListItem(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  overline: String? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  selected: Boolean = false,
  enabled: Boolean = true,
) {
  WsCard(
    modifier = modifier,
    onClick = onClick,
    selected = selected,
    enabled = enabled,
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.md,
      vertical = WsTheme.spacing.sm
    )
  ) {
    Row(
      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      if (leading != null) leading()
      Column(modifier = Modifier.weight(1f)) {
        if (overline != null) {
          Text(
            text = overline,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
          )
        }
      }
      if (trailing != null) trailing()
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsListItemPreview() {
  WsPreviewSurface {
    WsListItem(
      title = "สมชาย ใจดี",
      subtitle = "พยาบาลวิชาชีพ · หอผู้ป่วยใน 3",
      leading = { WsAvatar(icon = Icons.Default.Person) },
      trailing = { WsStatusBadge("ใช้งาน", tone = WsTone.Success) },
      onClick = {}
    )
    WsListItem(
      title = "พาราเซตามอล 500 มก.",
      subtitle = "คงเหลือ 12 เม็ด",
      overline = "ช่อง A-03",
      leading = { WsAvatar(text = "พา", tone = WsTone.Warning) },
      trailing = { WsStatusBadge("ใกล้หมด", tone = WsTone.Warning) },
      selected = true,
      onClick = {}
    )
  }
}
