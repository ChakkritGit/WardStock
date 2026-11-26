package com.thanes.wardstock.screens.manage.user

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.screens.fvverify.FingerScannerCard
import com.thanes.wardstock.screens.fvverify.rememberRecentLogs
import com.thanes.wardstock.ui.components.loading.LoadingDialog
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch

data class BiometricData(
  val featureData: String,
  val description: String? = "Fingerprint"
)

@Composable
fun AddFingerprint(
  navController: NavHostController,
  context: Context,
  userSharedViewModel: UserViewModel,
  fingerVeinViewModel: FingerVeinViewModel
) {
  var description by remember { mutableStateOf("") }
  var featureData by remember { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  val messenger = rememberWsMessenger()

  val isEnrolling by fingerVeinViewModel.isEnrolling
  val logs = fingerVeinViewModel.logMessages
  val latestLog by remember(logs) { derivedStateOf { logs.firstOrNull().orEmpty() } }
  val recentLogs = rememberRecentLogs(logs)

  val needScanMessage = stringResource(R.string.ui3_fp_need_scan)
  val addedMessage = stringResource(R.string.ui3_fp_added)
  val userMissingMessage = stringResource(R.string.ui3_fp_user_missing)

  fun handleAddFingerprint() {
    if (isLoading) return
    val feature = featureData
    if (description.isBlank() || feature.isNullOrBlank()) {
      messenger.warning(needScanMessage)
      return
    }

    isLoading = true
    scope.launch {
      try {
        val response = ApiRepository.addFingerprint(
          userId = userSharedViewModel.selectedUser?.id ?: "",
          featureData = feature,
          description = description
        )

        if (response.isSuccessful) {
          ManageFlash.post(addedMessage)
          fingerVeinViewModel.reloadAllBiometrics()
          userSharedViewModel.fetchUserFingerprint(userSharedViewModel.selectedUser?.id ?: "")
          navController.popBackStack()
        } else {
          messenger.error(response.errorMessage())
        }
      } catch (e: Exception) {
        messenger.error(parseExceptionMessage(e))
      } finally {
        isLoading = false
      }
    }
  }

  LaunchedEffect(Unit) {
    val user = userSharedViewModel.selectedUser
    if (user != null) {
      fingerVeinViewModel.enroll(user.id, user.display)
    } else {
      ManageFlash.post(userMissingMessage, WsTone.Danger)
      navController.popBackStack()
    }
  }

//  DisposableEffect(Unit) {
//    onDispose {
//      fingerVeinViewModel.cancelEnrollment()
//    }
//  }

  LaunchedEffect(fingerVeinViewModel.lastEnrolledTemplate.value) {
    fingerVeinViewModel.lastEnrolledTemplate.value?.let { templateData ->
      featureData = templateData
      fingerVeinViewModel.clearLastEnrolledTemplate()
    }
  }

  LoadingDialog(isRemoving = isLoading)

  val canSubmit = description.isNotBlank() && !featureData.isNullOrBlank() && !isLoading

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.add_finger_vein),
        onBack = { navController.popBackStack() }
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
            onClick = { handleAddFingerprint() },
            size = WsButtonSize.Large,
            leadingIcon = Icons.Default.Check,
            enabled = canSubmit,
            loading = isLoading,
            fullWidth = true
          )
        }
      }
    },
    messenger = messenger
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
    ) {
      val wide = maxWidth >= 840.dp && maxWidth > maxHeight

      val scanner: @Composable (Modifier) -> Unit = { modifier ->
        FingerScannerCard(
          bitmap = fingerVeinViewModel.imageBitmap.value,
          isActive = isEnrolling,
          lastLogMessage = latestLog,
          isLockedOut = false,
          lockoutCountdown = 0,
          modifier = modifier,
          completed = !featureData.isNullOrBlank(),
          showGuidance = true,
          recentLogs = recentLogs
        )
      }
      val details: @Composable (Modifier) -> Unit = { modifier ->
        WsCard(modifier = modifier.fillMaxWidth()) {
          Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
            Text(
              text = stringResource(R.string.ui3_fp_section_details),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface
            )
            WsTextField(
              value = description,
              onValueChange = { description = it },
              modifier = Modifier.fillMaxWidth(),
              label = stringResource(R.string.ui3_fp_description_label),
              supportingText = if (!featureData.isNullOrBlank()) {
                stringResource(R.string.ui3_fp_scanned)
              } else null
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
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg),
            verticalAlignment = Alignment.CenterVertically
          ) {
            scanner(Modifier.weight(1f))
            details(Modifier.weight(1f))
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
            verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg)
          ) {
            scanner(Modifier)
            details(Modifier)
          }
        }
      }
    }
  }
}
