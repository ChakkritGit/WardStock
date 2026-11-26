package com.thanes.wardstock.screens.manage.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsErrorState
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsSearchField
import com.thanes.wardstock.ui.theme.WsTheme

/**
 * Message handed over from a form screen to the list screen underneath it, so a success
 * message survives the pop back (the form's own message host leaves composition with it).
 */
object ManageFeedback {
  var pending by mutableStateOf<String?>(null)
}

/** Shows (once) a success message posted through [ManageFeedback]. */
@Composable
fun ManageFeedbackEffect(messenger: WsMessenger) {
  val message = ManageFeedback.pending
  LaunchedEffect(message) {
    if (message != null) {
      messenger.success(message)
      ManageFeedback.pending = null
    }
  }
}

private enum class ListPhase { Loading, Error, Empty, Content }

/**
 * Searchable card list with skeleton / error / empty / content switching, pull-to-refresh and a
 * single primary "add" action. Search is local filtering only.
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun <T> ManageListScreen(
  items: List<T>,
  isLoading: Boolean,
  loadError: String?,
  onFetch: () -> Unit,
  onRetry: () -> Unit,
  searchPlaceholder: String,
  matches: (T, String) -> Boolean,
  itemKey: (T) -> Any,
  addLabel: String,
  addIcon: ImageVector,
  onAdd: () -> Unit,
  modifier: Modifier = Modifier,
  itemContent: @Composable (T) -> Unit,
) {
  val motion = WsTheme.motion
  val hideKeyboard = Keyboard.hideKeyboard()
  var pullState by remember { mutableStateOf(false) }
  var query by rememberSaveable { mutableStateOf("") }

  val pullRefreshState = rememberPullRefreshState(
    refreshing = isLoading,
    onRefresh = {
      onFetch()
      pullState = true
    }
  )

  val phase = when {
    isLoading && items.isEmpty() && !pullState -> ListPhase.Loading
    items.isEmpty() -> if (loadError != null) ListPhase.Error else ListPhase.Empty
    else -> ListPhase.Content
  }

  Box(modifier = modifier.fillMaxSize()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pullRefresh(pullRefreshState)
    ) {
      AnimatedContent(
        targetState = phase,
        transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
        label = "manageListPhase",
        modifier = Modifier.fillMaxSize()
      ) { current ->
        when (current) {
          ListPhase.Loading -> WsLoadingSkeleton(
            modifier = Modifier
              .fillMaxSize()
              .padding(
                horizontal = WsTheme.spacing.screenHorizontal,
                vertical = WsTheme.spacing.md
              ),
            count = 7
          )

          ListPhase.Error -> WsErrorState(
            title = stringResource(R.string.ui2_load_failed),
            message = loadError,
            onRetry = onRetry
          )

          ListPhase.Empty -> WsEmptyState(
            title = stringResource(R.string.empty_data),
            actionLabel = addLabel,
            onAction = onAdd
          )

          ListPhase.Content -> Column(modifier = Modifier.fillMaxSize()) {
            WsSearchField(
              query = query,
              onQueryChange = { query = it },
              placeholder = searchPlaceholder,
              onSearch = hideKeyboard,
              modifier = Modifier
                .fillMaxWidth()
                .padding(
                  horizontal = WsTheme.spacing.screenHorizontal,
                  vertical = WsTheme.spacing.sm
                )
            )
            val filtered = remember(items, query) {
              if (query.isEmpty()) items else items.filter { matches(it, query) }
            }
            AnimatedContent(
              targetState = filtered.isEmpty(),
              transitionSpec = { fadeIn(motion.medium()) togetherWith fadeOut(motion.short()) },
              label = "manageListFiltered",
              modifier = Modifier.fillMaxSize()
            ) { noMatch ->
              if (noMatch) {
                WsEmptyState(title = stringResource(R.string.ui2_no_results))
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(
                    start = WsTheme.spacing.screenHorizontal,
                    end = WsTheme.spacing.screenHorizontal,
                    top = WsTheme.spacing.xs,
                    bottom = WsTheme.spacing.touchLarge + WsTheme.spacing.xl
                  ),
                  verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
                ) {
                  items(filtered, key = itemKey) { item ->
                    Box(modifier = Modifier.animateItem()) { itemContent(item) }
                  }
                }
              }
            }
          }
        }
      }

      PullRefreshIndicator(
        refreshing = isLoading,
        state = pullRefreshState,
        modifier = Modifier.align(Alignment.TopCenter),
        backgroundColor = MaterialTheme.colorScheme.surface,
        contentColor = WsTheme.colors.action,
        scale = true,
      )
    }

    if (phase != ListPhase.Empty) {
      WsButton(
        text = addLabel,
        onClick = onAdd,
        size = WsButtonSize.Large,
        leadingIcon = addIcon,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(
            end = WsTheme.spacing.screenHorizontal,
            bottom = WsTheme.spacing.lg
          )
      )
    }
  }
}
