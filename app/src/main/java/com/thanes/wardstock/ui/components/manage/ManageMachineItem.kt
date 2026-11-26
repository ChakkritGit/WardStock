package com.thanes.wardstock.ui.components.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.MachineModel
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsListItem
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/** Machine row: icon avatar, name, location and capacity, active/inactive badge. */
@Composable
fun ManageMachineItem(
  item: MachineModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val capacity = stringResource(R.string.machine_capacity)
  WsListItem(
    modifier = modifier,
    title = item.machineName,
    subtitle = "${item.location} · $capacity ${item.capacity}",
    leading = {
      WsAvatar(
        icon = ImageVector.vectorResource(R.drawable.precision_manufacturing_24px),
        tone = if (item.status) WsTone.Info else WsTone.Neutral,
        size = WsTheme.spacing.touchMin
      )
    },
    trailing = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        WsStatusBadge(
          text = stringResource(if (item.status) R.string.active_true else R.string.active_false),
          tone = if (item.status) WsTone.Success else WsTone.Neutral,
          dot = true
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = stringResource(R.string.ui3_user_open_details),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(WsTheme.spacing.iconLg)
        )
      }
    },
    onClick = onClick
  )
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun ManageMachineItemPreview() {
  WsPreviewSurface {
    ManageMachineItem(
      item = MachineModel(
        id = "1", machineName = "ตู้ยาหอผู้ป่วยใน 3", location = "ชั้น 3", capacity = 60,
        status = true, comment = null, createdAt = "", updatedAt = ""
      ),
      onClick = {}
    )
  }
}
