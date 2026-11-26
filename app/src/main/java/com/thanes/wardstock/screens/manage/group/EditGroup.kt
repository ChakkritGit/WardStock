package com.thanes.wardstock.screens.manage.group

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.DrugViewModel
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.ui.components.loadifempty.LoadIfEmpty
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage

@Composable
fun EditGroup(
  navController: NavHostController,
  inventorySharedViewModel: InventoryViewModel,
  groupSharedViewModel: GroupViewModel,
  refillSharedViewModel: RefillViewModel,
  drugSharedViewModel: DrugViewModel,
) {
  var canClick by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val successMessage = stringResource(R.string.successfully)
  val completeFieldMessage = stringResource(R.string.complete_field)

  val group = groupSharedViewModel.selectedGroupInventory

  LoadIfEmpty(inventorySharedViewModel.inventoryState) { inventorySharedViewModel.fetchInventory() }
  LoadIfEmpty(inventorySharedViewModel.inventoryExitsState) { inventorySharedViewModel.fetchInventoryExits() }
  LoadIfEmpty(drugSharedViewModel.drugState) { drugSharedViewModel.fetchDrug() }
  LoadIfEmpty(drugSharedViewModel.drugExitsState) { drugSharedViewModel.fetchDrugExits() }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.edit),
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
    if (group != null) {
      GroupFormScreen(
        padding = innerPadding,
        isLoading = isLoading,
        navController = navController,
        inventorySharedViewModel = inventorySharedViewModel,
        groupSharedViewModel = groupSharedViewModel,
        refillSharedViewModel = refillSharedViewModel,
        drugSharedViewModel = drugSharedViewModel,
        messenger = messenger,
        initialData = GroupFormState(
          groupId = group.groupid,
          drugId = group.drugid,
          groupMin = group.groupmin,
          groupMax = group.groupmax,
          inventories = group.inventoryList
        ),
        onSubmit = { formState ->
          if (isLoading) return@GroupFormScreen true

          try {
            isLoading = true

            val isValid =
              formState.drugId != null && formState.groupMin != 0 && formState.groupMax != 0 && formState.inventories.isNotEmpty()

            if (!isValid) {
              messenger.error(completeFieldMessage)
              isLoading = false
              return@GroupFormScreen false
            }

            val response = ApiRepository.updateGroup(
              groupId = group.groupid,
              drugId = formState.drugId,
              groupMin = formState.groupMin,
              groupMax = formState.groupMax,
              inventories = formState.inventories
            )

            return@GroupFormScreen if (response.isSuccessful) {
              ManageFeedback.pending = successMessage
              groupSharedViewModel.fetchGroup()
              drugSharedViewModel.fetchDrugExits()
              inventorySharedViewModel.fetchInventoryExits()
              refillSharedViewModel.fetchRefill()
              navController.popBackStack()
              true
            } else {
              val errorJson = response.errorBody()?.string()
              messenger.error(parseErrorMessage(response.code(), errorJson))
              false
            }
          } catch (e: Exception) {
            messenger.error(parseExceptionMessage(e))
            false
          } finally {
            isLoading = false
          }
        }
      )
    }
  }
}
