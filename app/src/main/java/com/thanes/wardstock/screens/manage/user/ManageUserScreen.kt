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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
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
import com.thanes.wardstock.data.viewModel.AuthState
import com.thanes.wardstock.data.viewModel.UserViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.components.manage.ManageUserItem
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

private enum class ListState { Loading, Empty, Error, Content }

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ManageUserScreen(
  navController: NavHostController,
  authState: AuthState,
  userSharedViewModel: UserViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  var pullState by remember { mutableStateOf(false) }
  var loadError by remember { mutableStateOf<String?>(null) }
  var searchText by remember { mutableStateOf("") }
  val hideKeyboard = Keyboard.hideKeyboard()
  val userData = authState.userData
  val messenger = rememberWsMessenger()
  val motion = WsTheme.motion

  val pullRefreshState = rememberPullRefreshState(
    refreshing = userSharedViewModel.isLoading,
    onRefresh = {
      userSharedViewModel.fetchUser()
      pullState = true
    }
  )

  LaunchedEffect(userSharedViewModel.userState) {
    if (userSharedViewModel.userState.isEmpty()) {
      userSharedViewModel.fetchUser()
    } else {
      loadError = null
    }
  }

  LaunchedEffect(userSharedViewModel.errorMessage) {
    if (userSharedViewModel.errorMessage.isNotEmpty()) {
      loadError = userSharedViewModel.errorMessage
      messenger.error(userSharedViewModel.errorMessage)
      userSharedViewModel.errorMessage = ""
    }
  }

  ShowManageFlash(messenger)

  val filteredList = remember(userSharedViewModel.userState, searchText, userData?.username) {
    userSharedViewModel.userState.filter {
      (it.display.contains(searchText, ignoreCase = true) ||
          it.username.contains(searchText, ignoreCase = true)) &&
          it.username != userData?.username
    }
  }

  val listState = when {
    userSharedViewModel.isLoading && userSharedViewModel.userState.isEmpty() && !pullState ->
      ListState.Loading

    userSharedViewModel.userState.isEmpty() ->
      if (loadError != null) ListState.Error else ListState.Empty

    else -> ListState.Content
  }

  WsScaffold(
    topBar = {
      WsTopBar(
        title = stringResource(R.string.user_management),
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
            text = stringResource(R.string.add_user),
            onClick = { navController.navigate(Routes.AddUser.route) },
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
      label = "userListState"
    ) { state ->
      when (state) {
        ListState.Loading -> WsLoadingSkeleton(
          modifier = Modifier.padding(WsTheme.spacing.screenHorizontal)
        )

        ListState.Empty -> WsEmptyState(
          title = stringResource(R.string.empty_data),
          icon = Icons.Default.Person,
          actionLabel = stringResource(R.string.add_user),
          onAction = { navController.navigate(Routes.AddUser.route) }
        )

        ListState.Error -> WsErrorState(
          title = stringResource(R.string.ui3_list_load_error),
          message = loadError,
          onRetry = {
            loadError = null
            userSharedViewModel.fetchUser()
          }
        )

        ListState.Content -> Box(
          modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            WsSearchField(
              query = searchText,
              onQueryChange = { searchText = it },
              placeholder = stringResource(R.string.search_user),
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
              label = "userListMatch"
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
                    ManageUserItem(
                      item = item,
                      modifier = Modifier.animateItem(),
                      onClick = {
                        userSharedViewModel.setUser(item)
                        navController.navigate(Routes.EditUser.route)
                      }
                    )
                  }
                }
              }
            }
          }

          PullRefreshIndicator(
            refreshing = userSharedViewModel.isLoading,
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
