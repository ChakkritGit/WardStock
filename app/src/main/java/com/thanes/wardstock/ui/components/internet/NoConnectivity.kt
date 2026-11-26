package com.thanes.wardstock.ui.components.internet

import android.app.Activity
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.screens.setting.dispense.DispenseTestTool
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.theme.WsTheme
import kotlin.system.exitProcess

@Composable
fun NoInternetComposable(navController: NavHostController, context: Context) {
  var showDispenseTestTool by remember { mutableStateOf(false) }
  var mode by remember { mutableStateOf(false) }

  if (!showDispenseTestTool) {
    val colors = WsTheme.colors
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.Center
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 520.dp)
          .padding(WsTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
      ) {
        // Tapping the icon reveals the maintenance tool (kept from the original behaviour).
        Box(
          modifier = Modifier
            .size(112.dp)
            .clip(CircleShape)
            .background(colors.dangerContainer)
            .clickable(role = Role.Button) { mode = !mode },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            painter = painterResource(R.drawable.signal_disconnected_24px),
            contentDescription = stringResource(R.string.no_connection),
            tint = colors.onDangerContainer,
            modifier = Modifier.size(WsTheme.spacing.iconXl)
          )
        }

        Text(
          text = stringResource(R.string.no_connection),
          style = MaterialTheme.typography.headlineSmall,
          color = colors.dangerText,
          textAlign = TextAlign.Center
        )
        Text(
          text = stringResource(R.string.ui1_no_connection_hint),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )

        WsButton(
          text = stringResource(R.string.re_launch),
          onClick = {
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (context is Activity) {
              context.finishAffinity()
            }
            context.startActivity(intent)
            exitProcess(0)
          },
          size = WsButtonSize.Large
        )

        AnimatedVisibility(visible = mode) {
          WsButton(
            text = stringResource(R.string.dispense_test_tool),
            onClick = { showDispenseTestTool = true },
            variant = WsButtonVariant.Text
          )
        }
      }
    }
  } else {
    DispenseTestTool(navController, context)
  }
}
