package com.thanes.wardstock.screens.manage.inventory

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.data.viewModel.MachineViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage

data class Position(val label: String, val value: Int)

@Composable
fun AddInventory(
  navController: NavHostController,
  inventorySharedViewModel: InventoryViewModel,
  machineSharedViewModel: MachineViewModel,
  refillSharedViewModel: RefillViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val successMessage = stringResource(R.string.successfully)
  val completeFieldMessage = stringResource(R.string.complete_field)

  LaunchedEffect(machineSharedViewModel.machineState) {
    if (machineSharedViewModel.machineState.isEmpty()) {
      machineSharedViewModel.fetchMachine()
    }
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.add_inventory),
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
    InventoryFormScreen(
      padding = innerPadding,
      isLoading = isLoading,
      navController = navController,
      inventorySharedViewModel = inventorySharedViewModel,
      machineSharedViewModel = machineSharedViewModel,
      refillSharedViewModel = refillSharedViewModel,
      messenger = messenger,
      onSubmit = { formState ->
        if (isLoading) return@InventoryFormScreen true

        val isValid = formState.position != null
                && formState.min != 0
                && formState.max != 0
                && formState.machineId.isNotBlank()

        if (!isValid) {
          messenger.error(completeFieldMessage)
          isLoading = false
          return@InventoryFormScreen false
        }

        try {
          isLoading = true

          val response = ApiRepository.createInventory(
            position = formState.position,
            min = formState.min,
            max = formState.max,
            machineId = formState.machineId,
            status = formState.status,
            comment = formState.comment
          )

          return@InventoryFormScreen if (response.isSuccessful) {
            ManageFeedback.pending = successMessage
            inventorySharedViewModel.fetchInventory()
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
