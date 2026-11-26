package com.thanes.wardstock.screens.manage.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.manage.shared.ManageListScreen
import com.thanes.wardstock.ui.components.manage.InventoryListItem
import com.thanes.wardstock.ui.designsystem.components.WsMessenger

@Composable
fun InventoryTab(
  navController: NavHostController,
  inventorySharedViewModel: InventoryViewModel,
  messenger: WsMessenger,
) {
  var loadError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(inventorySharedViewModel.inventoryState) {
    if (inventorySharedViewModel.inventoryState.isEmpty()) {
      inventorySharedViewModel.fetchInventory()
    }
  }

  LaunchedEffect(inventorySharedViewModel.errorMessage) {
    if (inventorySharedViewModel.errorMessage.isNotEmpty()) {
      val message = inventorySharedViewModel.errorMessage
      messenger.error(message)
      loadError = message
      inventorySharedViewModel.errorMessage = ""
    }
  }

  ManageListScreen(
    items = inventorySharedViewModel.inventoryState,
    isLoading = inventorySharedViewModel.isLoading,
    loadError = loadError,
    onFetch = { inventorySharedViewModel.fetchInventory() },
    onRetry = {
      loadError = null
      inventorySharedViewModel.fetchInventory()
    },
    searchPlaceholder = stringResource(R.string.search_position),
    matches = { item, query -> item.position.toString().contains(query, ignoreCase = true) },
    itemKey = { it.id },
    addLabel = stringResource(R.string.add_inventory),
    addIcon = ImageVector.vectorResource(R.drawable.box_24px),
    onAdd = { navController.navigate(Routes.AddInventory.route) }
  ) { item ->
    InventoryListItem(
      item = item,
      onClick = {
        inventorySharedViewModel.setInventory(item)
        navController.navigate(Routes.EditInventory.route)
      }
    )
  }
}
