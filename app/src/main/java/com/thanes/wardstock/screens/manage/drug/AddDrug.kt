package com.thanes.wardstock.screens.manage.drug

import android.content.Context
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
import com.thanes.wardstock.screens.manage.shared.ManageFeedback
import com.thanes.wardstock.services.upload.uriToMultipartBodyPart
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import java.time.format.DateTimeFormatter

@Composable
fun AddDrug(
  navController: NavHostController,
  drugSharedViewModel: DrugViewModel,
  context: Context
) {
  var canClick by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val successMessage = stringResource(R.string.successfully)
  val completeFieldMessage = stringResource(R.string.complete_field)

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.add_drug),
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
    DrugFormScreen(
      padding = innerPadding,
      isLoading = isLoading,
      navController = null,
      drugSharedViewModel = null,
      messenger = messenger,
      onSubmit = { formState, uri ->
        if (isLoading) return@DrugFormScreen true

        val isValid = formState.drugCode.isNotBlank()
                && formState.drugName.isNotBlank()
                && formState.unit.isNotBlank()
                && uri != null

        if (!isValid) {
          messenger.error(completeFieldMessage)
          isLoading = false
          return@DrugFormScreen false
        }

        try {
          isLoading = true

          val imagePart = uriToMultipartBodyPart(context, uri)
          if (imagePart == null) {
            messenger.error(completeFieldMessage)
            return@DrugFormScreen false
          }

          val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
          val formattedDrugLot = formState.drugLot.format(formatter)
          val formattedDrugExpire = formState.drugExpire.format(formatter)

          val response = ApiRepository.createDrugWithImage(
            imagePart = imagePart,
            drugCode = formState.drugCode,
            drugName = formState.drugName,
            unit = formState.unit,
            weight = formState.weight,
            drugLot = formattedDrugLot,
            drugExpire = formattedDrugExpire,
            drugPriority = formState.drugPriority,
            drugStatus = formState.status,
            comment = formState.comment
          )

          return@DrugFormScreen if (response.isSuccessful) {
            ManageFeedback.pending = successMessage
            drugSharedViewModel.fetchDrug()
            navController.popBackStack()
            true
          } else {
            messenger.error(response.errorMessage())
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
