package com.thanes.wardstock.screens.manage.user

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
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
import com.thanes.wardstock.utils.ImageUrl
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage

@Composable
fun EditUser(
  navController: NavHostController,
  userSharedViewModel: UserViewModel,
  fingerVeinViewModel: FingerVeinViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  val context = LocalContext.current
  var isLoading by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val successMessage = stringResource(R.string.successfully)

  val user = userSharedViewModel.selectedUser

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.edit),
        subtitle = user?.display,
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
            userSharedViewModel.clearFingerprintList()
            userSharedViewModel.clearFingerObject()
          }
        }
      )
    },
    messenger = messenger
  ) { innerPadding ->
    if (user != null) {
      UserFormScreen(
        context = context,
        navController = navController,
        userSharedViewModel = userSharedViewModel,
        fingerVeinViewModel = fingerVeinViewModel,
        messenger = messenger,
        innerPadding = innerPadding,
        isLoading = isLoading,
        initialData = UserFormState(
          userId = user.id,
          username = user.username,
          display = user.display,
          imageUri = user.picture.let { "${ImageUrl}${it}".toUri() },
          role = user.role.toString(),
          biometrics = user.biometrics
        ),
        showPasswordField = false,
        onSubmit = { formState, uri ->
          if (isLoading) return@UserFormScreen true

          try {
            isLoading = true

            val imagePart = uri?.let { uriToMultipartBodyPart(context, it) }

            val response = if (imagePart != null) {
              ApiRepository.updateUserWithImage(
                userId = user.id,
                imagePart = imagePart,
                username = formState.username,
                display = formState.display,
                role = UserRole.valueOf(formState.role)
              )
            } else {
              ApiRepository.updateUserWithImage(
                userId = user.id,
                imagePart = null,
                username = formState.username,
                display = formState.display,
                role = UserRole.valueOf(formState.role)
              )
            }

            return@UserFormScreen if (response.isSuccessful) {
              ManageFlash.post(successMessage)
              userSharedViewModel.fetchUser()
              fingerVeinViewModel.reloadAllBiometrics()
              navController.popBackStack()
              true
            } else {
              val errorJson = response.errorBody()?.string()
              val message = parseErrorMessage(response.code(), errorJson)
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
}
