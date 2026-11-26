package com.thanes.wardstock.ui.components.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.GroupInventoryModel
import com.thanes.wardstock.data.models.InventoryItem
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/** Card for one drug group: drug picture, name, min/max and the positions it draws from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupListItem(
  item: GroupInventoryModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val positionPrefix = stringResource(R.string.drug_inventory_no)

  WsCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      StockThumbnail(picture = item.drugimage, contentDescription = item.drugname)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
      ) {
        Text(
          text = item.drugname,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = stringResource(R.string.ui2_min_max, item.groupmin, item.groupmax),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
        ) {
          item.inventoryList.forEach { entry ->
            WsStatusBadge(
              text = "$positionPrefix ${entry.inventoryPosition}",
              tone = WsTone.Info
            )
          }
        }
      }

      StockRowChevron()
    }
  }
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun GroupListItemPreview() {
  WsPreviewSurface {
    GroupListItem(
      item = GroupInventoryModel(
        groupid = "g1", drugid = "d1", drugname = "พาราเซตามอล 500 มก.", drugimage = "",
        drugpriority = 1, drugunit = "เม็ด", groupmin = 10, groupmax = 60,
        inventoryList = listOf(
          InventoryItem("i1", 3, 20),
          InventoryItem("i2", 4, 15)
        )
      ),
      onClick = {}
    )
  }
}
