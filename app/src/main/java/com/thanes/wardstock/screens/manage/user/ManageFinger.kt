package com.thanes.wardstock.screens.manage.user

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsListItem
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme

private const val MaxFingerprints = 5

@Composable
fun ManageFinger(
  navController: NavHostController,
  userSharedViewModel: UserViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  val messenger = rememberWsMessenger()
  val motion = WsTheme.motion
  val fingerprints = userSharedViewModel.fingerprintList ?: emptyList()
  val canAdd = fingerprints.size < MaxFingerprints

  ShowManageFlash(messenger)

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.add_finger_vein),
        onBack = {
          if (canClick) {
            canClick = false
            userSharedViewModel.clearFingerObject()
            userSharedViewModel.clearFingerprintList()
            userSharedViewModel.clearUserId()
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
            text = stringResource(R.string.add_finger_vein_button),
            onClick = {
              userSharedViewModel.selectedUser.let {
                navController.navigate(Routes.AddFingerprint.route)
              }
            },
            size = WsButtonSize.Large,
            leadingIcon = Icons.Default.Add,
            enabled = canAdd,
            fullWidth = true
          )
        }
      }
    },
    messenger = messenger
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
        .padding(horizontal = WsTheme.spacing.screenHorizontal, vertical = WsTheme.spacing.md),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      WsCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          Row(verticalAlignment = Alignment.Bottom) {
            WsAnimatedCounter(
              count = fingerprints.size,
              style = WsTheme.typography.numeralMedium,
              color = WsTheme.colors.brand
            )
            Text(
              text = " / $MaxFingerprints",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Text(
            text = stringResource(
              if (canAdd) R.string.add_finger_vein_description else R.string.ui3_fp_limit_reached
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
          )
        }
      }

      AnimatedContent(
        targetState = fingerprints.isEmpty(),
        modifier = Modifier.weight(1f),
        transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
        label = "fingerprintList"
      ) { empty ->
        if (empty) {
          WsEmptyState(
            title = stringResource(R.string.ui3_fp_empty),
            icon = ImageVector.vectorResource(R.drawable.fingerprint_24px)
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = WsTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
          ) {
            items(fingerprints, key = { it.id }) { fingerprint ->
              WsListItem(
                modifier = Modifier.animateItem(),
                title = fingerprint.description,
                subtitle = stringResource(R.string.ui3_fp_registered),
                leading = {
                  WsAvatar(icon = ImageVector.vectorResource(R.drawable.fingerprint_24px))
                },
                trailing = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(WsTheme.spacing.iconLg)
                  )
                },
                onClick = {
                  userSharedViewModel.setFingerObject(fingerprint)
                  navController.navigate(Routes.EditFingerprint.route)
                }
              )
            }
          }
        }
      }
    }
  }
}
