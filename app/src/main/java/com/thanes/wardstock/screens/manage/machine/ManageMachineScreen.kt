package com.thanes.wardstock.screens.manage.machine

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.thanes.wardstock.data.viewModel.MachineViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.manage.user.ShowManageFlash
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.components.manage.ManageMachineItem
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsErrorState
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsSearchField
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme

private enum class MachineListState { Loading, Empty, Error, Content }

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ManageMachineScreen(
  navController: NavHostController,
  machineSharedViewModel: MachineViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  var pullState by remember { mutableStateOf(false) }
  var loadError by remember { mutableStateOf<String?>(null) }
  var searchText by remember { mutableStateOf("") }
  val hideKeyboard = Keyboard.hideKeyboard()
  val messenger = rememberWsMessenger()
  val motion = WsTheme.motion

  val pullRefreshState = rememberPullRefreshState(
    refreshing = machineSharedViewModel.isLoading,
    onRefresh = {
      machineSharedViewModel.fetchMachine()
      pullState = true
    }
  )

  LaunchedEffect(machineSharedViewModel.machineState) {
    if (machineSharedViewModel.machineState.isEmpty()) {
      machineSharedViewModel.fetchMachine()
    } else {
      loadError = null
    }
  }

  LaunchedEffect(machineSharedViewModel.errorMessage) {
    if (machineSharedViewModel.errorMessage.isNotEmpty()) {
      loadError = machineSharedViewModel.errorMessage
      messenger.error(machineSharedViewModel.errorMessage)
      machineSharedViewModel.errorMessage = ""
    }
  }

  ShowManageFlash(messenger)

  val filteredList = remember(machineSharedViewModel.machineState, searchText) {
    machineSharedViewModel.machineState.filter {
      it.machineName.contains(searchText, ignoreCase = true) ||
          it.location.contains(searchText, ignoreCase = true) ||
          it.capacity.toString().contains(searchText, ignoreCase = true)
    }
  }

  val listState = when {
    machineSharedViewModel.isLoading && machineSharedViewModel.machineState.isEmpty() && !pullState ->
      MachineListState.Loading

    machineSharedViewModel.machineState.isEmpty() ->
      if (loadError != null) MachineListState.Error else MachineListState.Empty

    else -> MachineListState.Content
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.machine_management),
        onBack = {
          if (canClick) {
            canClick = false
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
            text = stringResource(R.string.add_machine),
            onClick = { navController.navigate(Routes.AddMachine.route) },
            size = WsButtonSize.Large,
            leadingIcon = Icons.Default.Add,
            fullWidth = true
          )
        }
      }
    },
    messenger = messenger
  ) { innerPadding ->
    AnimatedContent(
      targetState = listState,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
      label = "machineListState"
    ) { state ->
      when (state) {
        MachineListState.Loading -> WsLoadingSkeleton(
          modifier = Modifier.padding(WsTheme.spacing.screenHorizontal)
        )

        MachineListState.Empty -> WsEmptyState(
          title = stringResource(R.string.empty_data),
          icon = Icons.Default.Settings,
          actionLabel = stringResource(R.string.add_machine),
          onAction = { navController.navigate(Routes.AddMachine.route) }
        )

        MachineListState.Error -> WsErrorState(
          title = stringResource(R.string.ui3_list_load_error),
          message = loadError,
          onRetry = {
            loadError = null
            machineSharedViewModel.fetchMachine()
          }
        )

        MachineListState.Content -> Box(
          modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            WsSearchField(
              query = searchText,
              onQueryChange = { searchText = it },
              placeholder = stringResource(R.string.search_machine),
              onSearch = hideKeyboard,
              modifier = Modifier
                .fillMaxWidth()
                .padding(
                  horizontal = WsTheme.spacing.screenHorizontal,
                  vertical = WsTheme.spacing.sm
                )
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WsTheme.spacing.screenHorizontal),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
            ) {
              WsAnimatedCounter(
                count = filteredList.size,
                style = WsTheme.typography.numeralSmall,
                color = WsTheme.colors.brand
              )
              Text(
                text = stringResource(R.string.ui3_list_results),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            AnimatedContent(
              targetState = filteredList.isEmpty(),
              modifier = Modifier.weight(1f),
              transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
              label = "machineListMatch"
            ) { noMatch ->
              if (noMatch) {
                WsEmptyState(
                  title = stringResource(R.string.ui3_list_no_match),
                  message = stringResource(R.string.ui3_list_no_match_hint)
                )
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(
                    horizontal = WsTheme.spacing.screenHorizontal,
                    vertical = WsTheme.spacing.sm
                  ),
                  verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
                ) {
                  items(filteredList, key = { it.id }) { item ->
                    ManageMachineItem(
                      item = item,
                      modifier = Modifier.animateItem(),
                      onClick = {
                        machineSharedViewModel.setMachine(item)
                        navController.navigate(Routes.EditMachine.route)
                      }
                    )
                  }
                }
              }
            }
          }

          PullRefreshIndicator(
            refreshing = machineSharedViewModel.isLoading,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = MaterialTheme.colorScheme.surface,
            contentColor = WsTheme.colors.action,
            scale = true,
          )
        }
      }
    }
  }
}
