package com.thanes.wardstock.screens.manage.manage

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.screens.manage.group.GroupTab
import com.thanes.wardstock.screens.manage.inventory.InventoryTab
import com.thanes.wardstock.screens.manage.shared.ManageFeedbackEffect
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsSegmentedTabs
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme

@Composable
fun ManageStockScreen(
  navController: NavHostController,
  inventorySharedViewModel: InventoryViewModel,
  groupSharedViewModel: GroupViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  val tabNavController = rememberNavController()
  var selectedTabIndex by rememberSaveable { mutableIntStateOf(Tabs.Inventory.ordinal) }
  val messenger = rememberWsMessenger()
  val motion = WsTheme.motion

  ManageFeedbackEffect(messenger)

  val tabLabels = Tabs.entries.map { stringResource(it.labelRes) }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.stock_management),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    },
    messenger = messenger
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
    ) {
      WsSegmentedTabs(
        options = tabLabels,
        selectedIndex = selectedTabIndex,
        onSelectedChange = { index ->
          selectedTabIndex = index
          tabNavController.navigate(Tabs.entries[index].route) {
            popUpTo(tabNavController.graph.startDestinationId) {
              saveState = true
            }
            launchSingleTop = true
            restoreState = true
          }
        },
        modifier = Modifier.padding(
          horizontal = WsTheme.spacing.screenHorizontal,
          vertical = WsTheme.spacing.sm
        )
      )

      NavHost(
        navController = tabNavController,
        startDestination = Tabs.Inventory.route,
        enterTransition = { fadeIn(motion.medium()) },
        exitTransition = { fadeOut(motion.short()) },
        popEnterTransition = { fadeIn(motion.medium()) },
        popExitTransition = { fadeOut(motion.short()) },
        modifier = Modifier.weight(1f)
      ) {
        composable(Tabs.Inventory.route) {
          InventoryTab(
            navController,
            inventorySharedViewModel,
            messenger
          )
        }
        composable(Tabs.Group.route) {
          GroupTab(
            navController,
            groupSharedViewModel,
            messenger
          )
        }
      }
    }
  }
}
