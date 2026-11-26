package com.thanes.wardstock.ui.components.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.OrderItem
import com.thanes.wardstock.data.models.OrderModel
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

private fun priorityTone(priority: Int): WsTone = when (priority) {
  1 -> WsTone.Neutral
  2 -> WsTone.Warning
  else -> WsTone.Danger
}

private fun statusTone(status: String): WsTone = when (status) {
  "pending" -> WsTone.Info
  "receive" -> WsTone.Success
  "error" -> WsTone.Danger
  else -> WsTone.Neutral
}

/** One drug of the current prescription with its live dispensing status. */
@Composable
fun CardItem(
  index: Int,
  item: OrderItem,
  showShadow: Boolean = false,
  modifier: Modifier = Modifier
) {
  val motion = WsTheme.motion
  WsCard(
    modifier = modifier.fillMaxWidth(),
    raised = showShadow,
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.lg,
      vertical = WsTheme.spacing.md
    )
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        Text(
          text = item.drugName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${stringResource(R.string.quantity)}: ${item.qty} ${item.unit}",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
          verticalAlignment = Alignment.CenterVertically
        ) {
          WsStatusBadge(
            text = "${stringResource(R.string.position)}: ${item.position}",
            tone = WsTone.Info
          )
          WsStatusBadge(
            text = stringResource(
              when (item.drugPriority) {
                1 -> R.string.normal_drug
                2 -> R.string.Had_drug
                else -> R.string.Narcotic_drug
              }
            ),
            tone = priorityTone(item.drugPriority)
          )
        }
      }

      AnimatedContent(
        targetState = item.status,
        transitionSpec = { fadeIn(motion.short()) togetherWith fadeOut(motion.short()) },
        modifier = Modifier.width(132.dp),
        contentAlignment = Alignment.Center,
        label = "orderItemStatus"
      ) { status ->
        val tone = statusTone(status)
        val tint = WsTheme.colors.text(tone)
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
        ) {
          when (status) {
            "pending" -> CircularProgressIndicator(
              color = WsTheme.colors.action,
              strokeWidth = 3.dp,
              modifier = Modifier.size(WsTheme.spacing.iconLg)
            )

            "receive" -> Icon(
              Icons.Default.CheckCircle,
              contentDescription = null,
              tint = tint,
              modifier = Modifier.size(WsTheme.spacing.iconLg)
            )

            "error" -> Icon(
              Icons.Default.Warning,
              contentDescription = null,
              tint = tint,
              modifier = Modifier.size(WsTheme.spacing.iconLg)
            )
          }
          Text(
            text = stringResource(
              when (status) {
                "pending" -> R.string.ui1_status_dispensing
                "receive" -> R.string.ui1_status_done
                "error" -> R.string.ui1_status_error
                else -> R.string.ui1_status_waiting
              }
            ),
            style = MaterialTheme.typography.titleSmall,
            color = tint,
            textAlign = TextAlign.Center
          )
        }
      }
    }
  }
}

/** [CardItem] that slides in after the cards above it. [modifier] is applied to the wrapper. */
@Composable
fun AnimatedCardItem(index: Int, item: OrderItem, modifier: Modifier = Modifier) {
  StaggerIn(index = index, modifier = modifier, stepMillis = 80) {
    CardItem(index, item, showShadow = false)
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrescriptionHeader(orderState: OrderModel, modifier: Modifier = Modifier) {
  WsCard(
    modifier = modifier.fillMaxWidth(),
    raised = true,
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.lg,
      vertical = WsTheme.spacing.md
    )
  ) {
    Text(
      text = orderState.patientName,
      style = MaterialTheme.typography.titleLarge,
      color = WsTheme.colors.brand,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
    Text(
      text = "${stringResource(R.string.ui1_label_order_no)}: ${orderState.id}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(top = WsTheme.spacing.xxs)
    )
    FlowRow(
      modifier = Modifier.padding(top = WsTheme.spacing.sm),
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
    ) {
      WsStatusBadge(
        text = "${stringResource(R.string.ui1_label_hn)}: ${orderState.hn}",
        tone = WsTone.Info
      )
      orderState.wardDesc?.let { ward ->
        WsStatusBadge(
          text = "${stringResource(R.string.ui1_label_ward)}: $ward",
          tone = WsTone.Neutral
        )
      }
      orderState.priorityDesc?.let { priority ->
        WsStatusBadge(
          text = "${stringResource(R.string.ui1_label_priority)}: $priority",
          tone = WsTone.Warning
        )
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun CardItemPreview() {
  WsPreviewSurface {
    val item = OrderItem(
      id = "1", prescriptionId = "p1", drugId = "d1", drugName = "พาราเซตามอล 500 มก.",
      qty = 2, unit = "เม็ด", drugLot = "L1", drugExpire = "2027-01-01", drugPriority = 2,
      position = 12, machineId = "m1", status = "pending", comment = null,
      createdAt = "", updatedAt = ""
    )
    CardItem(0, item)
    CardItem(1, item.copy(status = "receive"))
  }
}
