package com.thanes.wardstock.ui.components.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.DrugModel
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.ImageUrl

/**
 * Fixed-size rounded picture of a drug. The placeholder icon sits under the image so it shows
 * while loading and when the image is missing or fails.
 */
@Composable
internal fun StockThumbnail(
  picture: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val request = remember(picture) {
    if (picture.isEmpty()) null
    else ImageRequest.Builder(context)
      .data(ImageUrl + picture)
      .crossfade(true)
      .build()
  }

  Box(
    modifier = modifier
      .size(72.dp)
      .clip(WsTheme.shapes.small)
      .background(MaterialTheme.colorScheme.surfaceVariant),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = ImageVector.vectorResource(R.drawable.medication_24px),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(WsTheme.spacing.iconLg)
    )
    if (request != null) {
      AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

/** Card for one drug: picture, name, code and unit, priority and status badges. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrugListItem(
  item: DrugModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val priorityTone = when (item.drugPriority) {
    1 -> WsTone.Neutral
    2 -> WsTone.Warning
    else -> WsTone.Danger
  }
  val priorityLabel = stringResource(
    when (item.drugPriority) {
      1 -> R.string.normal_drug
      2 -> R.string.Had_drug
      else -> R.string.Narcotic_drug
    }
  )

  WsCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      StockThumbnail(picture = item.picture, contentDescription = item.drugName)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
      ) {
        Text(
          text = item.drugName,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${item.drugCode}  |  ${item.unit}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
        ) {
          WsStatusBadge(text = priorityLabel, tone = priorityTone)
          if (!item.status) {
            WsStatusBadge(text = stringResource(R.string.active_false), tone = WsTone.Neutral)
          }
        }
      }

      StockRowChevron()
    }
  }
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun DrugListItemPreview() {
  WsPreviewSurface {
    DrugListItem(
      item = DrugModel(
        id = "1", drugCode = "PCM500", drugName = "พาราเซตามอล 500 มก.", unit = "เม็ด",
        drugLot = "01-01-2026", drugExpire = "", drugPriority = 2, weight = 10, status = true,
        picture = "", comment = null, createdAt = "", updatedAt = ""
      ),
      onClick = {}
    )
  }
}
