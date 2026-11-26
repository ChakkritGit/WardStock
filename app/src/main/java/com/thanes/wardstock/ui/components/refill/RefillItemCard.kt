package com.thanes.wardstock.ui.components.refill

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.RefillModel
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.ImageUrl
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Slot card of the refill list: photo, name, stock bar (current vs min/max) and expiry. */
@Composable
fun RefillItemCard(
  item: RefillModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val tone = stockToneOf(item)
  val stateLabel = when (tone) {
    WsTone.Danger -> stringResource(R.string.ui4_stock_empty)
    WsTone.Warning -> stringResource(R.string.ui4_stock_low)
    else -> stringResource(R.string.ui4_stock_ok)
  }
  val priorityTone = when (item.drugPriority) {
    1 -> WsTone.Neutral
    2 -> WsTone.Warning
    else -> WsTone.Danger
  }
  val priorityLabel = when (item.drugPriority) {
    1 -> stringResource(R.string.normal_drug)
    2 -> stringResource(R.string.Had_drug)
    else -> stringResource(R.string.Narcotic_drug)
  }

  WsCard(
    modifier = modifier.fillMaxWidth(),
    onClick = onClick,
    contentPadding = PaddingValues(WsTheme.spacing.md)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      SlotImage(item)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        Text(
          text = item.drugName ?: stringResource(R.string.no_drug_name),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
          WsStatusBadge(text = stateLabel, tone = tone, dot = true)
          WsStatusBadge(text = priorityLabel, tone = priorityTone)
        }

        StockBar(item = item, tone = tone)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = stringResource(R.string.ui4_min_max_label, item.inventoryMin, item.inventoryMAX),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          ExpiryText(item.drugExpire)
        }
      }

      Icon(
        imageVector = ImageVector.vectorResource(R.drawable.chevron_right_24px),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(WsTheme.spacing.iconLg)
      )
    }
  }
}

private fun stockToneOf(item: RefillModel): WsTone = when {
  item.inventoryQty == 0 -> WsTone.Danger
  item.inventoryQty <= item.inventoryMin -> WsTone.Warning
  else -> WsTone.Success
}

@Composable
private fun SlotImage(item: RefillModel) {
  Box(
    modifier = Modifier
      .size(96.dp)
      .clip(WsTheme.shapes.small)
  ) {
    if (!item.drugImage.isNullOrBlank()) {
      AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
          .data(ImageUrl + item.drugImage)
          .crossfade(true)
          .build(),
        contentDescription = item.drugName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize()
      )
    } else {
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(WsTheme.colors.neutralContainer),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = ImageVector.vectorResource(R.drawable.medication_24px),
          contentDescription = null,
          tint = WsTheme.colors.onNeutralContainer,
          modifier = Modifier.size(WsTheme.spacing.iconXl)
        )
      }
    }

    Text(
      text = item.inventoryPosition.toString(),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.inverseOnSurface,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.75f))
    )
  }
}

/** Fill = current/max, tinted by level; the tick marks the minimum. */
@Composable
private fun StockBar(item: RefillModel, tone: WsTone) {
  val max = item.inventoryMAX.coerceAtLeast(1)
  val target = (item.inventoryQty.toFloat() / max).coerceIn(0f, 1f)
  val minFraction = (item.inventoryMin.toFloat() / max).coerceIn(0f, 1f)
  val fraction by animateFloatAsState(
    targetValue = target,
    animationSpec = WsTheme.motion.medium(),
    label = "refillStockFill"
  )

  Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)) {
    Row(verticalAlignment = Alignment.Bottom) {
      Text(
        text = item.inventoryQty.toString(),
        style = WsTheme.typography.numeralSmall,
        color = WsTheme.colors.text(tone)
      )
      Text(
        text = " " + stringResource(R.string.ui4_stock_of, item.inventoryMAX),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = WsTheme.spacing.xxs)
      )
    }
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(WsTheme.spacing.xs)
        .clip(WsTheme.shapes.pill)
        .background(MaterialTheme.colorScheme.outlineVariant)
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(maxWidth * fraction)
          .background(WsTheme.colors.accent(tone))
      )
      Box(
        modifier = Modifier
          .offset(x = maxWidth * minFraction)
          .fillMaxHeight()
          .width(WsTheme.spacing.xxs / 2)
          .background(MaterialTheme.colorScheme.onSurfaceVariant)
      )
    }
  }
}

@Composable
private fun ExpiryText(drugExpire: String) {
  val remainingDays = remember(drugExpire) {
    try {
      val expireDate = Instant.parse(drugExpire).atZone(ZoneId.systemDefault()).toLocalDate()
      ChronoUnit.DAYS.between(LocalDate.now(), expireDate)
    } catch (_: Exception) {
      null
    }
  }
  val expired = remainingDays != null && remainingDays < 0
  val text = when {
    remainingDays == null -> "Invalid date"
    remainingDays >= 0 ->
      "${stringResource(R.string.expired_in)} $remainingDays ${stringResource(R.string.days)}"
    else -> stringResource(R.string.expire_date)
  }
  Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = if (expired) WsTheme.colors.dangerText else MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis
  )
}
