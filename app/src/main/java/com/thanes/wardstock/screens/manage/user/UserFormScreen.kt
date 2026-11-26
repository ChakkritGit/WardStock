package com.thanes.wardstock.screens.manage.user

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.UserFingerprint
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsDropdownField
import com.thanes.wardstock.ui.designsystem.components.WsIconButton
import com.thanes.wardstock.ui.designsystem.components.WsIconButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class UserFormState(
  val userId: String = "",
  val imageUri: Uri? = null,
  val username: String = "",
  val password: String = "",
  val display: String = "",
  val role: String = "",

  val biometrics: List<UserFingerprint>? = emptyList()
)

private val UserRoles =
  listOf("SUPER", "SERVICE", "PHARMACIST", "PHARMACIST_ASSISTANCE", "HEAD_NURSE", "NURSE")

@Composable
fun UserFormScreen(
  context: Context,
  navController: NavHostController?,
  userSharedViewModel: UserViewModel?,
  fingerVeinViewModel: FingerVeinViewModel,
  messenger: WsMessenger,
  initialData: UserFormState? = null,
  innerPadding: PaddingValues,
  isLoading: Boolean,
  showPasswordField: Boolean = true,
  onSubmit: suspend (UserFormState, Uri?) -> Boolean
) {
  var username by remember { mutableStateOf(initialData?.username ?: "") }
  var password by remember { mutableStateOf(initialData?.password ?: "") }
  var display by remember { mutableStateOf(initialData?.display ?: "") }
  var role by remember { mutableStateOf(initialData?.role ?: "") }
  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  val focusRequesterUsername = remember { FocusRequester() }
  val focusRequesterPassword = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  var showDeleteDialog by remember { mutableStateOf(false) }
  var isRemoving by remember { mutableStateOf(false) }
  var submitted by remember { mutableStateOf(false) }
  val deleteMessage = stringResource(R.string.delete)
  val successMessage = stringResource(R.string.successfully)
  val completeField = stringResource(R.string.complete_field)
  val isCreate = initialData == null

  val scope = rememberCoroutineScope()

  val pickMedia =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri ->
      if (uri != null) {
        selectedImageUri = uri
        Log.d("PhotoPicker", "Selected URI: $uri")
      } else {
        Log.d("PhotoPicker", "No media selected")
      }
    }

  fun removeUser() {
    if (isRemoving) return

    val userId = initialData?.userId ?: return

    scope.launch {
      try {
        isRemoving = true

        val response = ApiRepository.removeUser(userId = userId)

        if (response.isSuccessful) {
          if (userId.isNotBlank()) {
            fingerVeinViewModel.deleteUser(userId)
            fingerVeinViewModel.reloadAllBiometrics()
          }
          ManageFlash.post(deleteMessage + successMessage)
          userSharedViewModel?.fetchUser()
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

  fun missing(value: String): String? =
    if (submitted && isCreate && value.isBlank()) completeField else null

  Column(
    modifier = Modifier
      .padding(innerPadding)
      .fillMaxSize()
  ) {
    BoxWithConstraints(modifier = Modifier.weight(1f)) {
      val wide = maxWidth >= 840.dp && maxWidth > maxHeight

      val photoSection: @Composable (Modifier) -> Unit = { modifier ->
        UserPhotoCard(
          modifier = modifier,
          imageModel = selectedImageUri ?: initialData?.imageUri,
          error = submitted && isCreate && selectedImageUri == null,
          errorText = completeField,
          onPick = { pickMedia.launch("image/*") }
        )
      }

      val fieldsSection: @Composable (Modifier) -> Unit = { modifier ->
        Column(
          modifier = modifier,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          FormSection(title = stringResource(R.string.ui3_user_section_account)) {
            WsTextField(
              value = display,
              onValueChange = { display = it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.display_name),
              leadingIcon = ImageVector.vectorResource(R.drawable.badge_24px),
              errorText = missing(display),
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
              keyboardActions = KeyboardActions(onNext = { focusRequesterUsername.requestFocus() })
            )

            WsTextField(
              value = username,
              onValueChange = { username = it },
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequesterUsername),
              label = stringResource(R.string.username_field),
              leadingIcon = ImageVector.vectorResource(R.drawable.person_24px),
              errorText = missing(username),
              keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
              keyboardActions = KeyboardActions(onNext = {
                // The password field only exists when creating a user.
                if (showPasswordField) focusRequesterPassword.requestFocus()
                else keyboardController?.hide()
              })
            )

            if (showPasswordField) {
              WsTextField(
                value = password,
                onValueChange = { password = it },
                modifier = Modifier
                  .fillMaxWidth()
                  .focusRequester(focusRequesterPassword),
                label = stringResource(R.string.password_field),
                leadingIcon = ImageVector.vectorResource(R.drawable.lock_24px),
                isPassword = true,
                errorText = missing(password),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { keyboardController?.hide() })
              )
            }
          }

          FormSection(title = stringResource(R.string.ui3_user_section_role)) {
            WsDropdownField(
              selected = role.ifBlank { null },
              options = UserRoles,
              onSelected = { role = it },
              optionLabel = { it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.user_role),
              leadingIcon = ImageVector.vectorResource(R.drawable.shield_toggle_24px),
              errorText = missing(role)
            )
          }

          if (initialData != null) {
            FormSection(title = stringResource(R.string.ui3_user_section_biometrics)) {
              WsButton(
                text = stringResource(R.string.add_finger_vein),
                onClick = {
                  userSharedViewModel?.setUserFingerprintList(initialData.biometrics)
                  userSharedViewModel?.setUserId(initialData.userId)
                  navController?.navigate(Routes.ManageFingerprint.route)
                },
                variant = WsButtonVariant.Secondary,
                leadingIcon = ImageVector.vectorResource(R.drawable.fingerprint_24px),
                enabled = username.isNotBlank(),
                fullWidth = true
              )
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

      Box(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
      ) {
        if (wide) {
          Row(
            modifier = Modifier
              .widthIn(max = 1040.dp)
              .fillMaxWidth()
              .padding(
                horizontal = WsTheme.spacing.screenHorizontal,
                vertical = WsTheme.spacing.md
              ),
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
          ) {
            photoSection(Modifier.weight(0.8f))
            fieldsSection(Modifier.weight(1.2f))
          }
        } else {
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
            photoSection(Modifier.fillMaxWidth())
            fieldsSection(Modifier.fillMaxWidth())
          }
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
          text = stringResource(if (isCreate) R.string.submit else R.string.update),
          onClick = {
            submitted = true
            scope.launch {
              onSubmit(
                UserFormState(
                  imageUri = selectedImageUri,
                  username = username,
                  password = password,
                  display = display,
                  role = role
                ), selectedImageUri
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

  LaunchedEffect(showDeleteDialog) {
    if (showDeleteDialog) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  LoadingDialog(isRemoving = isRemoving)

  if (showDeleteDialog) {
    WsDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = stringResource(R.string.delete_user),
      body = stringResource(R.string.confirm_delete_desc),
      tone = WsTone.Danger,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.delete),
        onClick = {
          removeUser()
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

@Composable
private fun FormSection(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  WsCard(modifier = modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      content()
    }
  }
}

@Composable
private fun UserPhotoCard(
  imageModel: Any?,
  error: Boolean,
  errorText: String,
  onPick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  FormSection(title = stringResource(R.string.ui3_user_section_photo), modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
    ) {
      Box(
        modifier = Modifier
          .size(220.dp)
          .clip(WsTheme.shapes.card)
          .background(scheme.surfaceVariant)
          .clickable(onClick = onPick)
      ) {
        Column(
          modifier = Modifier.align(Alignment.Center),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
        ) {
          Icon(
            imageVector = ImageVector.vectorResource(R.drawable.account_circle_24px),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(WsTheme.spacing.iconXl)
          )
          Text(
            text = stringResource(R.string.add_image),
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center
          )
        }
        if (imageModel != null) {
          AsyncImage(
            model = imageModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        }
        WsIconButton(
          icon = Icons.Default.Edit,
          contentDescription = stringResource(R.string.ui3_user_change_photo),
          onClick = onPick,
          variant = WsIconButtonVariant.Filled,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(WsTheme.spacing.xs)
        )
      }
      if (error) {
        Text(
          text = errorText,
          style = MaterialTheme.typography.bodyMedium,
          color = WsTheme.colors.dangerText
        )
      }
    }
  }
}
