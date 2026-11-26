package com.thanes.wardstock.screens.manage.machine

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.MachineViewModel
import com.thanes.wardstock.screens.manage.user.ManageFlash
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsSegmentedTabs
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch

data class MachineFormState(
  val id: String = "",
  val machineName: String = "",
  val location: String = "",
  val capacity: Int = 1,
  val status: Boolean = true,
  val comment: String = ""
)

@Composable
fun MachineFormScreen(
  context: Context,
  innerPadding: PaddingValues,
  isLoading: Boolean,
  navController: NavHostController?,
  machineSharedViewModel: MachineViewModel?,
  messenger: WsMessenger,
  initialData: MachineFormState? = null,
  onSubmit: suspend (MachineFormState) -> Boolean
) {
  var isRemoving by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var submitted by remember { mutableStateOf(false) }
  val deleteMessage = stringResource(R.string.delete)
  val successMessage = stringResource(R.string.successfully)
  val completeField = stringResource(R.string.complete_field)

  var machineName by remember { mutableStateOf(initialData?.machineName ?: "") }
  var location by remember { mutableStateOf(initialData?.location ?: "") }
  var capacity by remember { mutableIntStateOf(initialData?.capacity ?: 60) }
  var machineStatus by remember { mutableStateOf(initialData?.status != false) }
  var comment by remember { mutableStateOf(initialData?.comment ?: "") }
  val scope = rememberCoroutineScope()

  fun removeMachine() {
    if (isRemoving) return

    scope.launch {
      try {
        isRemoving = true
        val response = ApiRepository.removeMachine(machineId = initialData?.id ?: "")

        if (response.isSuccessful) {
          ManageFlash.post(deleteMessage + successMessage)
          machineSharedViewModel?.fetchMachine()
          navController?.popBackStack()
        } else {
          val errorJson = response.errorBody()?.string()
          val message = parseErrorMessage(response.code(), errorJson)
          messenger.error(message)
        }
      } catch (e: Exception) {
        messenger.error(parseExceptionMessage(e))
      } finally {
        isRemoving = false
      }
    }
  }

  Column(
    modifier = Modifier
      .padding(innerPadding)
      .fillMaxSize()
  ) {
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = WsTheme.spacing.contentMaxWidth)
          .fillMaxWidth()
          .padding(
            horizontal = WsTheme.spacing.screenHorizontal,
            vertical = WsTheme.spacing.md
          ),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
      ) {
        WsCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
            Text(
              text = stringResource(R.string.ui3_machine_section_info),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )

            WsTextField(
              value = machineName,
              onValueChange = { machineName = it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.machine_name),
              leadingIcon = ImageVector.vectorResource(R.drawable.precision_manufacturing_24px),
              errorText = if (submitted && machineName.isBlank()) completeField else null,
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next)
            )

            WsTextField(
              value = location,
              onValueChange = { location = it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.machine_location),
              leadingIcon = ImageVector.vectorResource(R.drawable.location_on_24px),
              errorText = if (submitted && location.isBlank()) completeField else null,
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next)
            )

            WsTextField(
              value = capacity.toString(),
              onValueChange = {
                val value = it.toIntOrNull()
                capacity = when {
                  value == null -> 0
                  value <= 0 -> 0
                  value > 180 -> 180
                  else -> value
                }
              },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.machine_capacity),
              supportingText = stringResource(R.string.ui3_machine_capacity_hint),
              leadingIcon = ImageVector.vectorResource(R.drawable.shelf_position_24px),
              errorText = if (submitted && capacity <= 0) completeField else null,
              keyboardOptions = KeyboardOptions.Default.copy(
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Number
              )
            )
          }
        }

        WsCard(modifier = Modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
            Text(
              text = stringResource(R.string.ui3_machine_section_status),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )

            Text(
              text = stringResource(R.string.active_status),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WsSegmentedTabs(
              options = listOf(
                stringResource(R.string.active_true),
                stringResource(R.string.active_false)
              ),
              selectedIndex = if (machineStatus) 0 else 1,
              onSelectedChange = { machineStatus = it == 0 }
            )

            WsTextField(
              value = comment,
              onValueChange = { comment = it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.comment),
              leadingIcon = ImageVector.vectorResource(R.drawable.edit_note_24px),
              singleLine = false,
              minLines = 4,
              maxLines = 8,
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Default)
            )
          }
        }

        if (initialData != null) {
          WsButton(
            text = stringResource(R.string.delete_user),
            onClick = { showDeleteDialog = true },
            variant = WsButtonVariant.Danger,
            fullWidth = true
          )
        }
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = WsTheme.elevation.raised
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = WsTheme.spacing.screenHorizontal,
            vertical = WsTheme.spacing.sm
          ),
        contentAlignment = Alignment.Center
      ) {
        WsButton(
          text = stringResource(if (initialData == null) R.string.submit else R.string.update),
          onClick = {
            submitted = true
            scope.launch {
              onSubmit(
                MachineFormState(
                  machineName = machineName,
                  location = location,
                  capacity = capacity,
                  status = machineStatus,
                  comment = comment
                )
              )
            }
          },
          modifier = Modifier.widthIn(max = WsTheme.spacing.contentMaxWidth - WsTheme.spacing.screenHorizontal * 2),
          size = WsButtonSize.Large,
          fullWidth = true,
          loading = isLoading
        )
      }
    }
  }

  LoadingDialog(isRemoving = isRemoving)

  if (showDeleteDialog) {
    WsDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = stringResource(R.string.delete_user),
      body = stringResource(R.string.ui3_machine_delete_confirm),
      tone = WsTone.Danger,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.delete),
        onClick = {
          removeMachine()
          showDeleteDialog = false
        }
      ),
      secondaryAction = WsDialogAction(
        label = stringResource(R.string.cancel),
        onClick = { showDeleteDialog = false }
      )
    )
  }
}
