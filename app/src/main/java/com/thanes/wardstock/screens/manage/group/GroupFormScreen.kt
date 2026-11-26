package com.thanes.wardstock.screens.manage.group

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.thanes.wardstock.data.models.DrugModel
import com.thanes.wardstock.data.models.InventoryItem
import com.thanes.wardstock.data.models.InventoryModel
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.DrugViewModel
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.InventoryViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.screens.manage.shared.ManageDangerZone
import com.thanes.wardstock.screens.manage.shared.ManageDeleteDialog
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.screens.manage.shared.ManageFormLayout
import com.thanes.wardstock.screens.manage.shared.ManageFormSection
import com.thanes.wardstock.screens.manage.shared.ManageNumberField
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.designsystem.components.WsChip
import com.thanes.wardstock.ui.designsystem.components.WsDropdownField
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch

data class GroupFormState(
  val groupId: String = "",
  val drugId: String? = null,
  val groupMin: Int = 0,
  val groupMax: Int = 0,
  val inventories: List<InventoryItem> = emptyList()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupFormScreen(
  padding: PaddingValues,
  isLoading: Boolean,
  navController: NavHostController?,
  inventorySharedViewModel: InventoryViewModel,
  groupSharedViewModel: GroupViewModel,
  refillSharedViewModel: RefillViewModel,
  drugSharedViewModel: DrugViewModel,
  messenger: WsMessenger,
  initialData: GroupFormState? = null,
  onSubmit: suspend (GroupFormState) -> Boolean
) {
  var isRemoving by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showErrors by remember { mutableStateOf(false) }
  val deleteMessage = stringResource(R.string.delete)
  val successMessage = stringResource(R.string.successfully)
  val requiredText = stringResource(R.string.ui2_required)

  var drugId by remember { mutableStateOf(initialData?.drugId ?: "") }
  var drugIdFromEdit by remember { mutableStateOf(initialData?.drugId) }
  val inventories = remember { mutableStateListOf<InventoryItem>() }
  val inventoriesEdit = remember { mutableStateListOf<InventoryItem>() }
  var groupMin by remember { mutableIntStateOf(initialData?.groupMin ?: 0) }
  var groupMax by remember { mutableIntStateOf(initialData?.groupMax ?: 0) }
  val scope = rememberCoroutineScope()

  fun removeGroup() {
    if (isRemoving) return

    scope.launch {
      try {
        isRemoving = true
        val response = ApiRepository.removeGroup(groupId = initialData?.groupId ?: "")

        if (response.isSuccessful) {
          ManageFeedback.pending = deleteMessage + successMessage
          groupSharedViewModel.fetchGroup()
          drugSharedViewModel.fetchDrugExits()
          inventorySharedViewModel.fetchInventoryExits()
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

  val availableDrugs: List<DrugModel> by remember {
    derivedStateOf {
      val exitsDrug = drugSharedViewModel.drugExitsState.map { it.drugId }
      val allDrug = drugSharedViewModel.drugState
      val editId = drugIdFromEdit
      if (editId == null) {
        allDrug.filter { it.id !in exitsDrug }
      } else {
        val blocked = exitsDrug.filter { it != editId }
        allDrug.filter { it.id !in blocked }
      }
    }
  }

  val availableInventory: List<InventoryModel> by remember {
    derivedStateOf {
      val exitsInventory = inventorySharedViewModel.inventoryExitsState.map { it.inventoryId }
      val allInventory = inventorySharedViewModel.inventoryState
      if (inventoriesEdit.isEmpty()) {
        allInventory.filter { it.id !in exitsInventory }
      } else {
        val editIds = inventoriesEdit.map { it.inventoryId }
        val blocked = exitsInventory.filter { it !in editIds }
        allInventory.filter { it.id !in blocked }
      }
    }
  }

  LaunchedEffect(initialData) {
    drugIdFromEdit = if (initialData != null) {
      initialData.drugId ?: ""
    } else {
      null
    }
  }

  LaunchedEffect(initialData) {
    inventories.clear()
    inventoriesEdit.clear()
    inventories.addAll(initialData?.inventories ?: emptyList())
    inventoriesEdit.addAll(initialData?.inventories ?: emptyList())
  }

  val hasDrugOptions =
    drugSharedViewModel.drugState.isNotEmpty() && drugSharedViewModel.drugExitsState.isNotEmpty()
  val hasInventoryOptions = inventorySharedViewModel.inventoryState.isNotEmpty() &&
      inventorySharedViewModel.inventoryExitsState.isNotEmpty()

  ManageFormLayout(
    padding = padding,
    saveLabel = stringResource(if (initialData == null) R.string.submit else R.string.update),
    saving = isLoading,
    onSave = {
      showErrors = true
      scope.launch {
        onSubmit(
          GroupFormState(
            drugId = drugId,
            inventories = inventories,
            groupMin = groupMin,
            groupMax = groupMax
          )
        )
      }
    }
  ) {
    ManageFormSection(title = stringResource(R.string.ui2_section_group_drug)) {
      if (hasDrugOptions) {
        WsDropdownField(
          selected = availableDrugs.find { it.id == drugId },
          options = availableDrugs,
          onSelected = { drugId = it.id },
          optionLabel = { it.drugName },
          label = stringResource(R.string.medicines),
          leadingIcon = ImageVector.vectorResource(R.drawable.medication_24px),
          supportingText = if (availableDrugs.isEmpty()) stringResource(R.string.no_item) else null,
          errorText = if (showErrors && drugId.isBlank()) requiredText else null,
          modifier = Modifier.fillMaxWidth()
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        ManageNumberField(
          value = groupMin,
          onValueChange = { groupMin = it },
          label = stringResource(R.string.ui2_min),
          icon = ImageVector.vectorResource(R.drawable.arrow_drop_down_24px),
          maxValue = 60,
          errorText = if (showErrors && groupMin == 0) requiredText else null,
          modifier = Modifier.weight(1f)
        )
        ManageNumberField(
          value = groupMax,
          onValueChange = { groupMax = it },
          label = stringResource(R.string.ui2_max),
          icon = ImageVector.vectorResource(R.drawable.arrow_drop_up_24px),
          maxValue = 60,
          errorText = if (showErrors && groupMax == 0) requiredText else null,
          modifier = Modifier.weight(1f)
        )
      }
    }

    if (hasInventoryOptions) {
      ManageFormSection(title = stringResource(R.string.ui2_section_group_inventory)) {
        Text(
          text = stringResource(R.string.ui2_inventory_select_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (availableInventory.isEmpty()) {
          Text(
            text = stringResource(R.string.no_item),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
          ) {
            availableInventory.forEach { item ->
              val isSelected = inventories.any { it.inventoryId == item.id }
              WsChip(
                label = item.position.toString(),
                selected = isSelected,
                onClick = {
                  if (isSelected) {
                    inventories.removeIf { it.inventoryId == item.id }
                  } else {
                    inventories.add(InventoryItem(inventoryId = item.id))
                  }
                }
              )
            }
          }
        }

        AnimatedVisibility(
          visible = inventories.isNotEmpty(),
          enter = fadeIn(WsTheme.motion.medium()),
          exit = fadeOut(WsTheme.motion.short())
        ) {
          Text(
            text = stringResource(R.string.ui2_selected_count, inventories.size),
            style = MaterialTheme.typography.labelLarge,
            color = WsTheme.colors.infoText
          )
        }
        if (showErrors && inventories.isEmpty()) {
          Text(
            text = requiredText,
            style = MaterialTheme.typography.bodySmall,
            color = WsTheme.colors.dangerText
          )
        }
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
        removeGroup()
        showDeleteDialog = false
      },
      onDismiss = { showDeleteDialog = false }
    )
  }
}
