package com.thanes.wardstock.screens.manage.drug

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.DrugViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.manage.shared.ManageFeedbackEffect
import com.thanes.wardstock.screens.manage.shared.ManageListScreen
import com.thanes.wardstock.ui.components.manage.DrugListItem
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger

@Composable
fun ManageDrugScreen(navController: NavHostController, drugSharedViewModel: DrugViewModel) {
  var canClick by remember { mutableStateOf(true) }
  var loadError by remember { mutableStateOf<String?>(null) }
  val messenger = rememberWsMessenger()

  ManageFeedbackEffect(messenger)

  LaunchedEffect(drugSharedViewModel.drugState) {
    if (drugSharedViewModel.drugState.isEmpty()) {
      drugSharedViewModel.fetchDrug()
    }
  }

  LaunchedEffect(drugSharedViewModel.errorMessage) {
    if (drugSharedViewModel.errorMessage.isNotEmpty()) {
      val message = drugSharedViewModel.errorMessage
      messenger.error(message)
      loadError = message
      drugSharedViewModel.errorMessage = ""
    }
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.drug_management),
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
    ManageListScreen(
      modifier = Modifier.padding(innerPadding),
      items = drugSharedViewModel.drugState,
      isLoading = drugSharedViewModel.isLoading,
      loadError = loadError,
      onFetch = { drugSharedViewModel.fetchDrug() },
      onRetry = {
        loadError = null
        drugSharedViewModel.fetchDrug()
      },
      searchPlaceholder = stringResource(R.string.search_drug_two),
      matches = { item, query ->
        item.drugName.contains(query, ignoreCase = true) ||
            item.drugCode.contains(query, ignoreCase = true) ||
            item.unit.contains(query, ignoreCase = true)
      },
      itemKey = { it.id },
      addLabel = stringResource(R.string.add_drug),
      addIcon = Icons.Default.Add,
      onAdd = { navController.navigate(Routes.AddDrug.route) }
    ) { item ->
      DrugListItem(
        item = item,
        onClick = {
          drugSharedViewModel.setDrug(item)
          navController.navigate(Routes.EditDrug.route)
        }
      )
    }
  }
}
