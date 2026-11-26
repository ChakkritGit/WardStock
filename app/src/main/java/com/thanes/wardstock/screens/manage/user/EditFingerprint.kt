package com.thanes.wardstock.screens.manage.user

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsIconButton
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditFingerprint(
  navController: NavHostController,
  context: Context,
  userSharedViewModel: UserViewModel,
  fingerVeinViewModel: FingerVeinViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  val isFocus = remember { FocusRequester() }
  val scope = rememberCoroutineScope()
  val messenger = rememberWsMessenger()
  var description by remember {
    mutableStateOf(
      userSharedViewModel.fingerprintObject?.description ?: ""
    )
  }
  val completeFieldMessage = stringResource(R.string.complete_field)
  val somethingWrong = stringResource(R.string.something_wrong)
  val successMessage = stringResource(R.string.successfully)
  val hideKeyboard = Keyboard.hideKeyboard()

  fun handleUpdate() {
    isLoading = true

    scope.launch {
      if (description.isEmpty()) {
        messenger.error(completeFieldMessage)
        isLoading = false
        return@launch
      }

      if (userSharedViewModel.fingerprintObject == null) {
        messenger.error(somethingWrong)
        isLoading = false
        return@launch
      }

      userSharedViewModel.fingerprintObject.let {
        try {
          hideKeyboard()
          val response = ApiRepository.updateFingerprint(it?.id ?: "", description)

          if (response.isSuccessful) {
            val message = response.body()?.data
            messenger.success(message ?: successMessage)
            userSharedViewModel.fetchUserFingerprint(it?.userId ?: "")
          } else {
            messenger.error(response.errorMessage())
          }
        } catch (e: Exception) {
          messenger.error(parseExceptionMessage(e))
        } finally {
          isLoading = false
          delay(650)
          navController.popBackStack()
          userSharedViewModel.clearFingerObject()
        }
      }
    }
  }

  fun removeFinger() {
    if (isLoading) return

    scope.launch {
      userSharedViewModel.fingerprintObject.let {
        try {
          isLoading = true

          val response = ApiRepository.deleteFingerprint(bioId = it?.id ?: "")

          if (response.isSuccessful) {
            val message = response.body()?.data
            messenger.success(message ?: successMessage)
            userSharedViewModel.fetchUserFingerprint(it?.userId ?: "")
            fingerVeinViewModel.reloadAllBiometrics()
            userSharedViewModel.fetchUser()
          } else {
            messenger.error(response.errorMessage())
          }
        } catch (e: Exception) {
          messenger.error(parseExceptionMessage(e))
        } finally {
          isLoading = false
          delay(650)
          navController.popBackStack()
          userSharedViewModel.clearFingerObject()
        }
      }
    }
  }

  LaunchedEffect(showDeleteDialog) {
    if (showDeleteDialog) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  LoadingDialog(isRemoving = isLoading)

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.edit),
        subtitle = stringResource(R.string.add_finger_vein),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    },
    bottomBar = {
      Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = WsTheme.elevation.raised) {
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
            text = stringResource(R.string.done_button),
            onClick = { handleUpdate() },
            modifier = Modifier.widthIn(max = WsTheme.spacing.contentMaxWidth - WsTheme.spacing.screenHorizontal * 2),
            size = WsButtonSize.Large,
            leadingIcon = Icons.Default.Check,
            enabled = description.isNotEmpty(),
            loading = isLoading,
            fullWidth = true
          )
        }
      }
    },
    messenger = messenger
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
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
              text = stringResource(R.string.ui3_fp_section_details),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            WsTextField(
              value = description,
              onValueChange = { description = it },
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(isFocus),
              label = stringResource(R.string.ui3_fp_description_label),
              errorText = if (description.isEmpty()) completeFieldMessage else null,
              trailingContent = if (description.isNotEmpty()) {
                {
                  WsIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.ws_clear),
                    onClick = {
                      description = ""
                      isFocus.requestFocus()
                    },
                    size = 48.dp
                  )
                }
              } else null
            )
          }
        }

        WsButton(
          text = stringResource(R.string.delete_user),
          onClick = { showDeleteDialog = true },
          variant = WsButtonVariant.Danger,
          fullWidth = true
        )
      }
    }
  }

  if (showDeleteDialog) {
    WsDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = stringResource(R.string.delete_finger_title),
      body = stringResource(R.string.cannot_undo),
      tone = WsTone.Danger,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.delete),
        onClick = {
          removeFinger()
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
