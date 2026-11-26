package com.thanes.wardstock.ui.components.manage

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.NavigationItem
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.theme.WsTheme
import kotlinx.coroutines.delay

@Composable
fun ManageListItem(navController: NavHostController) {
  val menuItems = remember { MenuItems.getMainMenuItems() }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(vertical = WsTheme.spacing.md)
    ) {
      itemsIndexed(
        items = menuItems,
        key = { _, item -> item.route }
      ) { index, item ->
        AnimatedCardItem(index, item) { navController.navigate(item.route) }
      }
    }
  }
}

/** Menu card that fades and rises into place, staggered by [index]. */
@Composable
fun AnimatedCardItem(
  index: Int,
  item: NavigationItem,
  onClick: () -> Unit
) {
  val motion = WsTheme.motion
  var visible by remember { mutableStateOf(motion.reduceMotion) }

  val progress by animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = motion.medium(),
    label = "menuCardEnter"
  )

  LaunchedEffect(Unit) {
    if (!motion.reduceMotion) delay(index.coerceAtMost(8) * 60L)
    visible = true
  }

  Box(
    modifier = Modifier
      .padding(
        horizontal = WsTheme.spacing.screenHorizontal,
        vertical = WsTheme.spacing.xs
      )
      .graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 24.dp.toPx()
      }
  ) {
    MenuItemCard(item, onClick)
  }
}

@Composable
fun MenuItemCard(
  item: NavigationItem,
  onClick: () -> Unit
) {
  val colors = WsTheme.colors

  WsCard(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(WsTheme.spacing.md)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      Box(
        modifier = Modifier
          .size(WsTheme.spacing.touchLarge)
          .clip(WsTheme.shapes.small)
          .background(colors.infoContainer),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          painter = painterResource(item.iconRes),
          contentDescription = null,
          tint = colors.onInfoContainer,
          modifier = Modifier.size(WsTheme.spacing.iconLg)
        )
      }

      Text(
        text = stringResource(item.titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )

      Icon(
        painter = painterResource(R.drawable.chevron_right_24px),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(WsTheme.spacing.iconLg)
      )
    }
  }
}
