package com.thanes.wardstock.screens.manage.drug

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.DrugViewModel
import com.thanes.wardstock.screens.manage.shared.ManageActiveField
import com.thanes.wardstock.screens.manage.shared.ManageDangerZone
import com.thanes.wardstock.screens.manage.shared.ManageDateField
import com.thanes.wardstock.screens.manage.shared.ManageDeleteDialog
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.screens.manage.shared.ManageFormLayout
import com.thanes.wardstock.screens.manage.shared.ManageFormSection
import com.thanes.wardstock.screens.manage.shared.ManageNumberField
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.designsystem.components.WsDropdownField
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DrugFormState(
  val id: String = "",
  val drugCode: String = "",
  val drugName: String = "",
  val unit: String = "",
  val drugLot: LocalDate = LocalDate.now(),
  val drugExpire: LocalDate = LocalDate.now(),
  val drugPriority: Int = 1,
  val weight: Int = 0,
  val status: Boolean = true,
  val picture: Uri? = null,
  val comment: String = ""
)

@Composable
fun DrugFormScreen(
  padding: PaddingValues,
  isLoading: Boolean,
  navController: NavHostController?,
  drugSharedViewModel: DrugViewModel?,
  messenger: WsMessenger,
  initialData: DrugFormState? = null,
  onSubmit: suspend (DrugFormState, Uri?) -> Boolean
) {
  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var isRemoving by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var showErrors by remember { mutableStateOf(false) }
  val deleteMessage = stringResource(R.string.delete)
  val successMessage = stringResource(R.string.successfully)
  val requiredText = stringResource(R.string.ui2_required)

  var drugCode by remember { mutableStateOf(initialData?.drugCode ?: "") }
  var drugName by remember { mutableStateOf(initialData?.drugName ?: "") }
  var unit by remember { mutableStateOf(initialData?.unit ?: "") }
  var drugLot by remember { mutableStateOf(initialData?.drugLot ?: LocalDate.now()) }
  var drugExpire by remember { mutableStateOf(initialData?.drugExpire ?: LocalDate.now()) }
  var drugPriority by remember { mutableIntStateOf(initialData?.drugPriority ?: 1) }
  var weight by remember { mutableIntStateOf(initialData?.weight ?: 0) }
  var drugStatus by remember { mutableStateOf(initialData?.status != false) }
  var comment by remember { mutableStateOf(initialData?.comment ?: "") }
  val scope = rememberCoroutineScope()

  // Only the add flow validates fields on submit (see AddDrug).
  val requireAll = initialData == null

  val pickMedia =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
      if (uri != null) selectedImageUri = uri
    }

  fun removeDrug() {
    if (isRemoving) return

    scope.launch {
      try {
        isRemoving = true
        val response = ApiRepository.removeDrug(drugId = initialData?.id ?: "")

        if (response.isSuccessful) {
          ManageFeedback.pending = deleteMessage + successMessage
          drugSharedViewModel?.fetchDrug()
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

  val priorityOptions = listOf(1, 2, 3)
  val priorityLabels = listOf(
    stringResource(R.string.normal_drug),
    stringResource(R.string.Had_drug),
    stringResource(R.string.Narcotic_drug)
  )
  val imageModel = selectedImageUri ?: initialData?.picture
  val imageMissing = showErrors && requireAll && selectedImageUri == null

  ManageFormLayout(
    padding = padding,
    saveLabel = stringResource(if (initialData == null) R.string.submit else R.string.update),
    saving = isLoading,
    onSave = {
      showErrors = true
      scope.launch {
        onSubmit(
          DrugFormState(
            picture = selectedImageUri,
            drugCode = drugCode,
            drugName = drugName,
            unit = unit,
            weight = weight,
            drugLot = drugLot,
            drugExpire = drugExpire,
            drugPriority = drugPriority,
            status = drugStatus,
            comment = comment
          ), selectedImageUri
        )
      }
    }
  ) {
    ManageFormSection(title = stringResource(R.string.ui2_section_image)) {
      ImageDropZone(
        model = imageModel,
        hasError = imageMissing,
        onClick = { pickMedia.launch("image/*") }
      )
      if (imageMissing) {
        Text(
          text = requiredText,
          style = MaterialTheme.typography.bodySmall,
          color = WsTheme.colors.dangerText
        )
      }
    }

    ManageFormSection(title = stringResource(R.string.ui2_section_basic)) {
      WsTextField(
        value = drugCode,
        onValueChange = { drugCode = it },
        label = stringResource(R.string.drug_code),
        leadingIcon = ImageVector.vectorResource(R.drawable.barcode_24px),
        errorText = if (showErrors && requireAll && drugCode.isBlank()) requiredText else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
      )
      WsTextField(
        value = drugName,
        onValueChange = { drugName = it },
        label = stringResource(R.string.drug_name),
        leadingIcon = ImageVector.vectorResource(R.drawable.pill_24px),
        errorText = if (showErrors && requireAll && drugName.isBlank()) requiredText else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
      )
      WsTextField(
        value = unit,
        onValueChange = { unit = it },
        label = stringResource(R.string.drug_unit),
        leadingIcon = ImageVector.vectorResource(R.drawable.mixture_med_24px),
        errorText = if (showErrors && requireAll && unit.isBlank()) requiredText else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
      )
      ManageNumberField(
        value = weight,
        onValueChange = { weight = it },
        label = stringResource(R.string.drug_weight),
        icon = ImageVector.vectorResource(R.drawable.weight_24px),
        maxValue = 1000
      )
    }

    ManageFormSection(title = stringResource(R.string.ui2_section_dates)) {
      ManageDateField(
        label = stringResource(R.string.drug_lot),
        date = drugLot,
        onDateSelected = { drugLot = it }
      )
      ManageDateField(
        label = stringResource(R.string.drug_expire),
        date = drugExpire,
        onDateSelected = { drugExpire = it }
      )
    }

    ManageFormSection(title = stringResource(R.string.ui2_section_settings)) {
      WsDropdownField(
        selected = drugPriority,
        options = priorityOptions,
        onSelected = { drugPriority = it },
        optionLabel = { priorityLabels.getOrElse(it - 1) { "" } },
        label = stringResource(R.string.drug_priority),
        leadingIcon = ImageVector.vectorResource(R.drawable.emergency_24px),
        modifier = Modifier.fillMaxWidth()
      )
      ManageActiveField(active = drugStatus, onChange = { drugStatus = it })
      WsTextField(
        value = comment,
        onValueChange = { comment = it },
        label = stringResource(R.string.comment),
        leadingIcon = ImageVector.vectorResource(R.drawable.edit_note_24px),
        singleLine = false,
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth()
      )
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
        removeDrug()
        showDeleteDialog = false
      },
      onDismiss = { showDeleteDialog = false }
    )
  }
}

/** Large tappable area to pick a picture; shows the chosen image with a change hint. */
@Composable
private fun ImageDropZone(
  model: Any?,
  hasError: Boolean,
  onClick: () -> Unit,
) {
  val scheme = MaterialTheme.colorScheme
  val borderColor = if (hasError) WsTheme.colors.danger else scheme.outline

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(220.dp)
      .clip(WsTheme.shapes.card)
      .background(scheme.surfaceVariant)
      .border(WsTheme.elevation.outlineWidthSelected, borderColor, WsTheme.shapes.card)
      .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    if (model != null) {
      AsyncImage(
        model = model,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      WsStatusBadge(
        text = stringResource(R.string.ui2_change_image),
        tone = WsTone.Info,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(WsTheme.spacing.sm)
      )
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs),
        modifier = Modifier.padding(WsTheme.spacing.md)
      ) {
        Icon(
          imageVector = ImageVector.vectorResource(R.drawable.medication_24px),
          contentDescription = null,
          tint = WsTheme.colors.action,
          modifier = Modifier.size(WsTheme.spacing.iconXl)
        )
        Text(
          text = stringResource(R.string.add_image),
          style = MaterialTheme.typography.titleSmall,
          color = scheme.onSurface,
          textAlign = TextAlign.Center
        )
        Text(
          text = stringResource(R.string.ui2_pick_image_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = scheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}
