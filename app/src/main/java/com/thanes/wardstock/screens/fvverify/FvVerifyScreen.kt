package com.thanes.wardstock.screens.fvverify

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsIconButton
import com.thanes.wardstock.ui.designsystem.components.WsIconButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.theme.WardStockTheme
import com.thanes.wardstock.ui.theme.WsTheme

@Composable
fun FvVerifyScreen(navController: NavHostController, fingerVienViewModel: FingerVeinViewModel) {
  var canClick by remember { mutableStateOf(true) }
  var userId by remember { mutableStateOf("") }
  val verifiedUid by fingerVienViewModel.verifiedUid
  val isLockedOut by fingerVienViewModel.isLockedOut
  val lockoutCountdown by fingerVienViewModel.lockoutCountdown
  var showLogPanel by remember { mutableStateOf(false) }
  val logs = fingerVienViewModel.logMessages
  val latestLog by remember(logs) { derivedStateOf { logs.firstOrNull().orEmpty() } }
  val recentLogs = rememberRecentLogs(logs)

  LaunchedEffect(verifiedUid) {
    if (verifiedUid.isNotEmpty()) {
      userId = verifiedUid
    }
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.finger_print),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        },
        actions = {
          WsIconButton(
            icon = Icons.Default.Info,
            contentDescription = stringResource(R.string.ui3_fv_log_toggle),
            onClick = { showLogPanel = !showLogPanel },
            variant = if (showLogPanel) WsIconButtonVariant.Tonal else WsIconButtonVariant.Standard
          )
        }
      )
    }
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
    ) {
      val wide = maxWidth >= 840.dp && maxWidth > maxHeight
      val scanner: @Composable (Modifier) -> Unit = { modifier ->
        FingerScannerCard(
          bitmap = fingerVienViewModel.imageBitmap.value,
          isActive = fingerVienViewModel.isVerifying.value,
          lastLogMessage = latestLog,
          isLockedOut = isLockedOut,
          lockoutCountdown = lockoutCountdown,
          modifier = modifier,
          title = stringResource(R.string.ui3_fv_title),
          recentLogs = recentLogs
        )
      }
      val controls: @Composable (Modifier) -> Unit = { modifier ->
        Column(
          modifier = modifier,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          MinimalControlPanel(
            userId = userId,
            onUserIdChange = { userId = it },
            viewModel = fingerVienViewModel
          )
          AnimatedVisibility(
            visible = showLogPanel,
            enter = fadeIn(WsTheme.motion.medium()) + expandVertically(WsTheme.motion.medium()),
            exit = fadeOut(WsTheme.motion.short()) + shrinkVertically(WsTheme.motion.medium())
          ) {
            LogPanel(logs = logs, modifier = Modifier.height(240.dp))
          }
        }
      }

      if (wide) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.screenVertical
            ),
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg),
          verticalAlignment = Alignment.CenterVertically
        ) {
          scanner(Modifier.weight(1f))
          controls(
            Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState())
          )
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.screenVertical
            ),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg)
        ) {
          scanner(Modifier)
          controls(Modifier.fillMaxWidth())
        }
      }
    }
  }
}

@Composable
fun MinimalControlPanel(
  userId: String, onUserIdChange: (String) -> Unit, viewModel: FingerVeinViewModel
) {
  val isEnrolling by viewModel.isEnrolling
  val isVerifying by viewModel.isVerifying

  WsCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
      Text(
        text = stringResource(R.string.ui3_fv_controls),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
      )

      WsTextField(
        value = userId,
        onValueChange = onUserIdChange,
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.ui3_fv_user_id),
        trailingContent = if (userId.isNotEmpty()) {
          {
            WsIconButton(
              icon = Icons.Default.Delete,
              contentDescription = stringResource(R.string.ui3_fv_delete_user),
              onClick = { viewModel.deleteUser(userId) },
              variant = WsIconButtonVariant.Danger,
              size = 48.dp
            )
          }
        } else null
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
      ) {
        WsButton(
          text = stringResource(if (isEnrolling) R.string.ui3_fv_stop else R.string.ui3_fv_enroll),
          onClick = { viewModel.enroll(userId, "Test User") },
          modifier = Modifier.weight(1f),
          variant = if (isEnrolling) WsButtonVariant.Danger else WsButtonVariant.Secondary,
          size = WsButtonSize.Large,
          fullWidth = true
        )

        WsButton(
          text = stringResource(if (isVerifying) R.string.ui3_fv_stop else R.string.ui3_fv_verify),
          onClick = {
            if (isVerifying) {
              viewModel.toggleVerify()
            }
          },
          modifier = Modifier.weight(1f),
          variant = if (isVerifying) WsButtonVariant.Danger else WsButtonVariant.Primary,
          size = WsButtonSize.Large,
          enabled = !isEnrolling,
          fullWidth = true
        )
      }
    }
  }
}

@Composable
fun LogPanel(logs: List<String>, modifier: Modifier = Modifier) {
  WsCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
    ) {
      Text(
        text = stringResource(R.string.ui3_fv_log_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
      )
      FingerLogList(logs = logs, modifier = Modifier.weight(1f))
    }
  }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 360)
@Composable
private fun LogPanelPreview() {
  WardStockTheme {
    LogPanel(
      logs = listOf("กรุณาวางนิ้วเพื่อยืนยันตัวตน", "ระบบพร้อมใช้งาน"),
      modifier = Modifier.height(200.dp)
    )
  }
}
