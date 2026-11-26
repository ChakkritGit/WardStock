package com.thanes.wardstock.screens.manage.manage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.components.manage.ManageListItem
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar

@Composable
fun ManageScreen(navController: NavHostController) {
  var canClick by remember { mutableStateOf(true) }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.all_manage),
        subtitle = stringResource(R.string.ui2_manage_hint),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    }
  ) { innerPadding ->
    Box(modifier = Modifier.padding(innerPadding)) {
      ManageListItem(navController)
    }
  }
}
