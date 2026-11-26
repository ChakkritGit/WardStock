package com.thanes.wardstock.ui.components.home

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.OrderViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Row of large menu cards under the Home header. While an order is being prepared the cards
 * that leave the screen are dimmed and answer with a message instead of navigating.
 */
@Composable
fun HomeMenu(
  navController: NavHostController,
  orderSharedViewModel: OrderViewModel,
  toggleDispense: MutableState<Boolean>,
  messenger: WsMessenger
) {
  val isOrderActive = orderSharedViewModel.orderState != null
  val waitForDispenseMessage = stringResource(R.string.wait_for_dispensing)
  val lockedAlpha by animateFloatAsState(
    targetValue = if (isOrderActive) 0.5f else 1f,
    animationSpec = WsTheme.motion.short(),
    label = "homeMenuLocked"
  )

  fun guarded(action: () -> Unit): () -> Unit = {
    if (!isOrderActive) action() else messenger.info(waitForDispenseMessage)
  }

  Row(
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .padding(
        horizontal = WsTheme.spacing.screenHorizontal,
        vertical = WsTheme.spacing.md
      )
  ) {
    val showingSelect = !toggleDispense.value
    StaggerIn(index = 0, modifier = Modifier.weight(1f)) {
      Crossfade(
        targetState = showingSelect,
        animationSpec = WsTheme.motion.short(),
        label = "homeMenuMode"
      ) { toPrescription ->
        MenuCard(
          icon = if (toPrescription) R.drawable.prescriptions_24px else R.drawable.grid_view_24px,
          label = stringResource(
            if (toPrescription) R.string.prescription_dispense else R.string.select_dispense
          ),
          emphasized = true,
          onClick = { toggleDispense.value = !toggleDispense.value },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
    StaggerIn(index = 1, modifier = Modifier.weight(1f)) {
      MenuCard(
        icon = R.drawable.medical_services_24px,
        label = stringResource(R.string.refill_medicine),
        onClick = guarded { navController.navigate(Routes.Refill.route) },
        modifier = Modifier
          .fillMaxWidth()
          .alpha(lockedAlpha)
      )
    }
    StaggerIn(index = 2, modifier = Modifier.weight(1f)) {
      MenuCard(
        icon = R.drawable.assignment_24px,
        label = stringResource(R.string.drug_report),
        onClick = guarded { navController.navigate(Routes.ManageReport.route) },
        modifier = Modifier
          .fillMaxWidth()
          .alpha(lockedAlpha)
      )
    }
    StaggerIn(index = 3, modifier = Modifier.weight(1f)) {
      MenuCard(
        icon = R.drawable.inventory_2_24px,
        label = stringResource(R.string.all_manage),
        onClick = guarded { navController.navigate(Routes.Manage.route) },
        modifier = Modifier
          .fillMaxWidth()
          .alpha(lockedAlpha)
      )
    }
    StaggerIn(index = 4, modifier = Modifier.weight(1f)) {
      MenuCard(
        icon = R.drawable.settings_24px,
        label = stringResource(R.string.settings),
        onClick = guarded { navController.navigate(Routes.Setting.route) },
        modifier = Modifier
          .fillMaxWidth()
          .alpha(lockedAlpha)
      )
    }
  }
}

@Composable
private fun MenuCard(
  @DrawableRes icon: Int,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  emphasized: Boolean = false
) {
  val colors = WsTheme.colors
  WsCard(
    onClick = onClick,
    modifier = modifier,
    raised = true,
    containerColor = if (emphasized) colors.infoContainer else MaterialTheme.colorScheme.surface,
    contentPadding = PaddingValues(
      horizontal = WsTheme.spacing.sm,
      vertical = WsTheme.spacing.md
    )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 104.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs, Alignment.CenterVertically)
    ) {
      Box(
        modifier = Modifier
          .size(WsTheme.spacing.touchMin)
          .background(
            if (emphasized) colors.action else colors.infoContainer,
            CircleShape
          ),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          painter = painterResource(icon),
          contentDescription = null,
          tint = if (emphasized) colors.onAction else colors.onInfoContainer,
          modifier = Modifier.size(WsTheme.spacing.iconLg)
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Preview(showBackground = true, widthDp = 220)
@Composable
private fun MenuCardPreview() {
  WsPreviewSurface {
    MenuCard(icon = R.drawable.settings_24px, label = "ตั้งค่า", onClick = {})
  }
}
