package com.thanes.wardstock.ui.components.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.NavigationItem
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.theme.WsTheme

@Composable
fun ReportListItem(navController: NavHostController) {
  val reportItems = remember { ReportItems.getReportItems() }

  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 360.dp),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.screenHorizontal,
      vertical = WsTheme.spacing.screenVertical
    ),
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
  ) {
    items(items = reportItems, key = { it.route }) { item ->
      ReportItemCard(
        item = item,
        onClick = { navController.navigate(item.route) },
        modifier = Modifier.animateItem()
      )
    }
  }
}

@Composable
fun ReportItemCard(
  item: NavigationItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  WsCard(
    modifier = modifier.fillMaxWidth(),
    onClick = onClick,
    raised = true,
    contentPadding = PaddingValues(WsTheme.spacing.lg)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .background(WsTheme.colors.infoContainer, WsTheme.shapes.card),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          painter = painterResource(item.iconRes),
          contentDescription = null,
          tint = WsTheme.colors.onInfoContainer,
          modifier = Modifier.size(WsTheme.spacing.iconXl)
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
      ) {
        Text(
          text = stringResource(item.titleRes),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = stringResource(R.string.ui4_report_min_max_desc),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      Icon(
        painter = painterResource(R.drawable.chevron_right_24px),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(WsTheme.spacing.iconLg)
      )
    }
  }
}
