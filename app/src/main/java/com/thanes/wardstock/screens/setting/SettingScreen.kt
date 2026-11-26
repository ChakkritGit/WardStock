package com.thanes.wardstock.screens.setting

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.UserData
import com.thanes.wardstock.data.models.UserRole
import com.thanes.wardstock.data.store.DataManager
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.setting.dispense.DispenseTestToolList
import com.thanes.wardstock.screens.setting.language.LanguageSwitcher
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.theme.WsTheme
import kotlinx.coroutines.flow.first

@Composable
fun SettingScreen(navController: NavHostController, context: Context) {
  var userData by remember { mutableStateOf<UserData?>(null) }
  var canClick by remember { mutableStateOf(true) }

  LaunchedEffect(Unit) {
    userData = DataManager.getUserData(context).first()
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.settings),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = WsTheme.spacing.contentMaxWidth)
        .fillMaxWidth()
        .padding(
          horizontal = WsTheme.spacing.screenHorizontal,
          vertical = WsTheme.spacing.screenVertical
        ),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
    ) {
      SectionTitle(stringResource(R.string.ui4_settings_general))
      LanguageSwitcher(context)

      SectionTitle(stringResource(R.string.ui4_settings_devices))
      AnimatedVisibility(
        visible = userData != null && userData?.role == UserRole.SUPER,
        enter = fadeIn(WsTheme.motion.medium()) + expandVertically(WsTheme.motion.medium()),
        exit = fadeOut(WsTheme.motion.short()) + shrinkVertically(WsTheme.motion.short())
      ) {
        DispenseTestToolList(navController)
      }
      SettingsNavRow(
        title = stringResource(R.string.finger_print),
        iconRes = R.drawable.fingerprint_24px,
        onClick = { navController.navigate(Routes.FingerPrintVein.route) }
      )
    }
  }
}

@Composable
private fun SectionTitle(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(top = WsTheme.spacing.xs)
  )
}
