package com.thanes.wardstock.screens.home

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.AuthViewModel
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.OrderViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.ui.components.appbar.HomeAppBar
import com.thanes.wardstock.ui.components.home.HomeMenu
import com.thanes.wardstock.ui.components.home.HomeSelectDispense
import com.thanes.wardstock.ui.components.home.HomeWrapperContent
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
  navController: NavHostController,
  context: Context,
  authViewModel: AuthViewModel,
  orderSharedViewModel: OrderViewModel,
  groupSharedViewModel: GroupViewModel,
//  machineStatusViewModel: MachineStatusViewModel
  refillSharedViewModel: RefillViewModel
) {
  val authState by authViewModel.authState.collectAsState()
  var isLoading by remember { mutableStateOf(false) }
  val toggleDispense = remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  val messenger = rememberWsMessenger()
  val successLabel = stringResource(R.string.successfully)
  val motion = WsTheme.motion

  WsScaffold(
    topBar = {
      HomeAppBar(
        navController,
        context,
        authState,
        authViewModel,
        orderSharedViewModel,
        messenger
      )
    },
    messenger = messenger
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        HomeMenu(navController, orderSharedViewModel, toggleDispense, messenger)
        AnimatedContent(
          targetState = toggleDispense.value,
          modifier = Modifier
            .weight(1f)
            .fillMaxSize(),
          transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
          label = "homeMode"
        ) { showOrders ->
          if (!showOrders) {
            HomeSelectDispense(
              context, groupSharedViewModel, refillSharedViewModel, authState, messenger
            )
          } else {
            HomeWrapperContent(context, orderSharedViewModel, authState, messenger)
          }
        }
      }

      AnimatedVisibility(
        visible = toggleDispense.value,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(WsTheme.spacing.lg),
        enter = fadeIn(motion.medium()) + slideInVertically(motion.medium()) { it },
        exit = fadeOut(motion.short()) + slideOutVertically(motion.short()) { it }
      ) {
        WsButton(
          text = stringResource(R.string.reset_prescription),
          leadingIcon = Icons.Default.Refresh,
          size = WsButtonSize.Large,
          loading = isLoading,
          onClick = {
            if (isLoading) return@WsButton

            scope.launch {
              isLoading = true
              try {
                val response = ApiRepository.clearPrescription()
                if (response.isSuccessful) {
                  messenger.success(response.body()?.data ?: successLabel)
                } else {
                  val errorJson = response.errorBody()?.string()
                  messenger.error(parseErrorMessage(response.code(), errorJson))
                }
              } catch (e: Exception) {
                messenger.error(parseExceptionMessage(e))
              } finally {
                orderSharedViewModel.fetchOrderInitial()
                isLoading = false
              }
            }
          }
        )
      }
    }
  }
}
