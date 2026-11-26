package com.thanes.wardstock.ui.components.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.InventoryModel
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/** Card for one inventory position: slot number tile, min/max, stock status and quantity. */
@Composable
fun InventoryListItem(
  item: InventoryModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = WsTheme.colors
  val tone = when {
    item.qty == 0 -> WsTone.Danger
    item.qty < item.min -> WsTone.Warning
    else -> WsTone.Success
  }
  val statusLabel = stringResource(
    when (tone) {
      WsTone.Danger -> R.string.ui2_stock_out
      WsTone.Warning -> R.string.ui2_stock_low
      else -> R.string.ui2_stock_ok
    }
  )

  WsCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(WsTheme.shapes.small)
          .background(colors.container(tone)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = item.position.toString(),
          style = WsTheme.typography.numeralMedium,
          color = colors.onContainer(tone)
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
      ) {
        Text(
          text = "${stringResource(R.string.drug_inventory_no)} ${item.position}",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = stringResource(R.string.ui2_min_max, item.min, item.max),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
          WsStatusBadge(text = statusLabel, tone = tone, dot = true)
          if (!item.status) {
            WsStatusBadge(text = stringResource(R.string.active_false), tone = WsTone.Neutral)
          }
        }
      }

      Column(horizontalAlignment = Alignment.End) {
        WsAnimatedCounter(
          count = item.qty,
          style = WsTheme.typography.numeralSmall,
          color = colors.text(tone)
        )
        Text(
          text = stringResource(R.string.remaining_stock),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      StockRowChevron()
    }
  }
}

@Composable
internal fun StockRowChevron() {
  Icon(
    imageVector = ImageVector.vectorResource(R.drawable.chevron_right_24px),
    contentDescription = null,
    tint = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.size(WsTheme.spacing.iconMd)
  )
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun InventoryListItemPreview() {
  WsPreviewSurface {
    InventoryListItem(
      item = InventoryModel(
        id = "1", position = 12, qty = 3, min = 5, max = 20, status = true,
        machineId = "m1", comment = null, createdAt = "", updatedAt = ""
      ),
      onClick = {}
    )
  }
}
