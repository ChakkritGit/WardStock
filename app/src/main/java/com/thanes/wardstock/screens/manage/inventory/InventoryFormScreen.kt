package com.thanes.wardstock.screens.manage.inventory

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.data.viewModel.MachineViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.screens.manage.shared.ManageActiveField
import com.thanes.wardstock.screens.manage.shared.ManageDangerZone
import com.thanes.wardstock.screens.manage.shared.ManageDeleteDialog
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.screens.manage.shared.ManageFormLayout
import com.thanes.wardstock.screens.manage.shared.ManageFormSection
import com.thanes.wardstock.screens.manage.shared.ManageNumberField
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.designsystem.components.WsDropdownField
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch

data class InventoryFormState(
  val id: String = "",
  val position: Int? = null,
  val min: Int = 0,
  val max: Int = 0,
  val status: Boolean = true,
  val machineId: String = "",
  val comment: String = ""
)

@Composable
fun InventoryFormScreen(
  padding: PaddingValues,
  isLoading: Boolean,
  navController: NavHostController?,
  inventorySharedViewModel: InventoryViewModel,
  machineSharedViewModel: MachineViewModel,
  refillSharedViewModel: RefillViewModel,
  messenger: WsMessenger,
  initialData: InventoryFormState? = null,
  onSubmit: suspend (InventoryFormState) -> Boolean
) {
  var isRemoving by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showErrors by remember { mutableStateOf(false) }
  val deleteMessage = stringResource(R.string.delete)
  val successMessage = stringResource(R.string.successfully)
  val requiredText = stringResource(R.string.ui2_required)
  val positionPrefix = stringResource(R.string.drug_inventory_no)

  var position by remember { mutableStateOf(initialData?.position) }
  var positionEdit by remember { mutableStateOf(initialData?.position) }
  var min by remember { mutableIntStateOf(initialData?.min ?: 0) }
  var max by remember { mutableIntStateOf(initialData?.max ?: 0) }
  var status by remember { mutableStateOf(initialData?.status != false) }
  var machineId by remember { mutableStateOf(initialData?.machineId ?: "") }
  val comment = initialData?.comment ?: ""
  val scope = rememberCoroutineScope()

  // Add requires every field; edit only requires a position (same rules as the submit handlers).
  val requireAll = initialData == null

  fun removeInventory() {
    if (isRemoving) return

    scope.launch {
      try {
        isRemoving = true
        val response = ApiRepository.removeInventory(inventoryId = initialData?.id ?: "")

        if (response.isSuccessful) {
          ManageFeedback.pending = deleteMessage + successMessage
          inventorySharedViewModel.fetchInventory()
          refillSharedViewModel.fetchRefill()
          navController?.popBackStack()
        } else {
          val errorJson = response.errorBody()?.string()
          messenger.error(parseErrorMessage(response.code(), errorJson))
        }
      } catch (e: Exception) {
        messenger.error(parseExceptionMessage(e))
      } finally {
        isRemoving = false
      }
    }
  }

  LaunchedEffect(initialData) {
    positionEdit = if (initialData != null) {
      initialData.position ?: 1
    } else {
      null
    }
  }

  val usedPositions = inventorySharedViewModel.inventoryState
  val availablePositions = remember(usedPositions, positionEdit, positionPrefix) {
    val used = usedPositions.map { it.position }
    val blocked = if (positionEdit == null) used else used.filter { it != positionEdit }
    (1..60)
      .filter { it !in blocked }
      .map { Position(label = "$positionPrefix $it", value = it) }
  }
  val machineList = machineSharedViewModel.machineState

  ManageFormLayout(
    padding = padding,
    saveLabel = stringResource(if (initialData == null) R.string.submit else R.string.update),
    saving = isLoading,
    onSave = {
      showErrors = true
      scope.launch {
        onSubmit(
          InventoryFormState(
            position = position,
            min = min,
            max = max,
            status = status,
            machineId = machineId,
            comment = comment
          )
        )
      }
    }
  ) {
    ManageFormSection(title = stringResource(R.string.ui2_section_assignment)) {
      WsDropdownField(
        selected = availablePositions.find { it.value == position },
        options = availablePositions,
        onSelected = { position = it.value },
        optionLabel = { it.label },
        label = stringResource(R.string.tab_inventory),
        leadingIcon = ImageVector.vectorResource(R.drawable.box_24px),
        errorText = if (showErrors && position == null) requiredText else null,
        modifier = Modifier.fillMaxWidth()
      )

      WsDropdownField(
        selected = machineList.find { it.id == machineId },
        options = machineList,
        onSelected = { machineId = it.id },
        optionLabel = { it.machineName },
        label = stringResource(R.string.machine),
        leadingIcon = ImageVector.vectorResource(R.drawable.precision_manufacturing_24px),
        errorText = if (showErrors && requireAll && machineId.isBlank()) requiredText else null,
        modifier = Modifier.fillMaxWidth()
      )

      if (initialData != null) {
        ManageActiveField(active = status, onChange = { status = it })
      }
    }

    ManageFormSection(title = stringResource(R.string.ui2_section_stock_levels)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        ManageNumberField(
          value = min,
          onValueChange = { min = it },
          label = stringResource(R.string.ui2_min),
          icon = ImageVector.vectorResource(R.drawable.arrow_drop_down_24px),
          maxValue = 60,
          errorText = if (showErrors && requireAll && min == 0) requiredText else null,
          modifier = Modifier.weight(1f)
        )
        ManageNumberField(
          value = max,
          onValueChange = { max = it },
          label = stringResource(R.string.ui2_max),
          icon = ImageVector.vectorResource(R.drawable.arrow_drop_up_24px),
          maxValue = 60,
          errorText = if (showErrors && requireAll && max == 0) requiredText else null,
          modifier = Modifier.weight(1f)
        )
      }
    }

    if (initialData != null) {
      ManageDangerZone(
        deleteLabel = stringResource(R.string.delete_user),
        onDelete = { showDeleteDialog = true }
      )
    }
  }

  LoadingDialog(isRemoving = isRemoving)

  if (showDeleteDialog) {
    ManageDeleteDialog(
      onConfirm = {
        removeInventory()
        showDeleteDialog = false
      },
      onDismiss = { showDeleteDialog = false }
    )
  }
}
