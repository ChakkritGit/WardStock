package com.thanes.wardstock.screens.manage.group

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
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.manage.shared.ManageListScreen
import com.thanes.wardstock.ui.components.manage.GroupListItem
import com.thanes.wardstock.ui.designsystem.components.WsMessenger

@Composable
fun GroupTab(
  navController: NavHostController,
  groupSharedViewModel: GroupViewModel,
  messenger: WsMessenger,
) {
  var loadError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(groupSharedViewModel.groupInventoryState) {
    if (groupSharedViewModel.groupInventoryState.isEmpty()) {
      groupSharedViewModel.fetchGroup()
    }
  }

  LaunchedEffect(groupSharedViewModel.errorMessage) {
    if (groupSharedViewModel.errorMessage.isNotEmpty()) {
      val message = groupSharedViewModel.errorMessage
      messenger.error(message)
      loadError = message
      groupSharedViewModel.errorMessage = ""
    }
  }

  ManageListScreen(
    items = groupSharedViewModel.groupInventoryState,
    isLoading = groupSharedViewModel.isLoading,
    loadError = loadError,
    onFetch = { groupSharedViewModel.fetchGroup() },
    onRetry = {
      loadError = null
      groupSharedViewModel.fetchGroup()
    },
    searchPlaceholder = stringResource(R.string.search_group_drug),
    matches = { item, query -> item.drugname.contains(query, ignoreCase = true) },
    itemKey = { it.groupid },
    addLabel = stringResource(R.string.add_group),
    addIcon = ImageVector.vectorResource(R.drawable.stack_group_24px),
    onAdd = { navController.navigate(Routes.AddGroup.route) }
  ) { item ->
    GroupListItem(
      item = item,
      onClick = {
        groupSharedViewModel.setGroup(item)
        navController.navigate(Routes.EditGroup.route)
      }
    )
  }
}
