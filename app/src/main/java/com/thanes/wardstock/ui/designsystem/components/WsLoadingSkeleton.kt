package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.shimmer
import com.thanes.wardstock.ui.theme.WsTheme

enum class WsSkeletonVariant {
  /** Rows with an avatar and two text lines (matches [WsListItem]). */
  List,

  /** Equal-width tiles in [WsLoadingSkeleton]'s `columns` columns (matches card grids). */
  Grid,
}

/** One shimmering placeholder block. Compose your own skeleton layouts from these. */
@Composable
fun WsSkeletonBox(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(8.dp),
) {
  Box(modifier = modifier.shimmer(shape))
}

/**
 * Placeholder shown INSTEAD OF a bare spinner while list/grid content loads. Shimmers (static
 * when system animations are off) and is announced as "Loading" to accessibility services.
 */
@Composable
fun WsLoadingSkeleton(
  modifier: Modifier = Modifier,
  variant: WsSkeletonVariant = WsSkeletonVariant.List,
  count: Int = 6,
  columns: Int = 3,
) {
  val description = stringResource(R.string.ws_loading)
  Column(
    modifier = modifier.semantics { contentDescription = description },
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    when (variant) {
      WsSkeletonVariant.List -> repeat(count) { SkeletonRow() }
      WsSkeletonVariant.Grid -> {
        val safeColumns = columns.coerceAtLeast(1)
        repeat((count + safeColumns - 1) / safeColumns) { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)) {
            repeat(safeColumns) { column ->
              if (row * safeColumns + column < count) {
                SkeletonTile(Modifier.weight(1f))
              } else {
                Box(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SkeletonRow() {
  WsCard(
    modifier = Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.md,
      vertical = WsTheme.spacing.sm
    )
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      WsSkeletonBox(Modifier.size(48.dp), CircleShape)
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        WsSkeletonBox(Modifier.fillMaxWidth(0.55f).height(18.dp))
        WsSkeletonBox(Modifier.fillMaxWidth(0.8f).height(14.dp))
      }
      WsSkeletonBox(Modifier.size(width = 72.dp, height = 28.dp), WsTheme.shapes.pill)
    }
  }
}

@Composable
private fun SkeletonTile(modifier: Modifier) {
  WsCard(modifier = modifier) {
    WsSkeletonBox(Modifier.size(48.dp), CircleShape)
    Column(
      modifier = Modifier.padding(top = WsTheme.spacing.sm),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
    ) {
      WsSkeletonBox(Modifier.fillMaxWidth(0.7f).height(18.dp))
      WsSkeletonBox(Modifier.fillMaxWidth(0.5f).height(14.dp))
    }
  }
}

@Preview(showBackground = true, widthDp = 600)
@Composable
private fun WsLoadingSkeletonPreview() {
  WsPreviewSurface {
    WsLoadingSkeleton(count = 3)
    WsLoadingSkeleton(variant = WsSkeletonVariant.Grid, count = 3, columns = 3)
  }
}
