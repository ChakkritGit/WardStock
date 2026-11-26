package com.thanes.wardstock.screens.manage.user

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.UserRole
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.services.upload.uriToMultipartBodyPart
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage

@Composable
fun AddUser(
  navController: NavHostController,
  userSharedViewModel: UserViewModel,
  fingerVeinViewModel: FingerVeinViewModel
) {
  val context = LocalContext.current
  var canClick by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val successMessage = stringResource(R.string.successfully)
  val completeFieldMessage = stringResource(R.string.complete_field)

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.add_user),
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
    UserFormScreen(
      context = context,
      navController = null,
      userSharedViewModel = null,
      fingerVeinViewModel = fingerVeinViewModel,
      messenger = messenger,
      innerPadding = innerPadding,
      isLoading = isLoading,
      showPasswordField = true,
      onSubmit = { formState, uri ->
        if (isLoading) return@UserFormScreen true

        val isValid = formState.username.isNotBlank()
                && formState.password.isNotBlank()
                && formState.display.isNotBlank()
                && formState.role.isNotBlank()
                && uri != null

        if (!isValid) {
          messenger.error(completeFieldMessage)
          isLoading = false
          return@UserFormScreen false
        }

        try {
          isLoading = true

          val imagePart = uriToMultipartBodyPart(context, uri)
          if (imagePart == null) {
            messenger.error(completeFieldMessage)
            return@UserFormScreen false
          }

          val response = ApiRepository.createUserWithImage(
            imagePart = imagePart,
            username = formState.username,
            password = formState.password,
            display = formState.display,
            role = UserRole.valueOf(formState.role)
          )

          return@UserFormScreen if (response.isSuccessful) {
            ManageFlash.post(successMessage)
            userSharedViewModel.fetchUser()
            fingerVeinViewModel.reloadAllBiometrics()
            navController.popBackStack()
            true
          } else {
            val message = response.errorMessage()
            messenger.error(message)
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
