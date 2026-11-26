package com.thanes.wardstock.screens.refill

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.RefillModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.components.refill.RefillItemCard
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsSearchField
import com.thanes.wardstock.ui.designsystem.components.WsSkeletonVariant
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

private enum class RefillContent { Loading, Empty, Content }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefillScreen(
  navController: NavHostController,
  context: Context,
  sharedViewModel: RefillViewModel
) {
  var canClick by remember { mutableStateOf(true) }
  var pullState by remember { mutableStateOf(false) }
  val messenger = rememberWsMessenger()
  val hideKeyboard = Keyboard.hideKeyboard()
  val motion = WsTheme.motion

  LaunchedEffect(sharedViewModel.refillState) {
    if (sharedViewModel.refillState.isEmpty()) {
      sharedViewModel.fetchRefill()
    }
  }

  LaunchedEffect(sharedViewModel.errorMessage) {
    if (sharedViewModel.errorMessage.isNotEmpty()) {
      messenger.error(sharedViewModel.errorMessage)
      sharedViewModel.errorMessage = ""
    }
  }

  WsScaffold(
    messenger = messenger,
    topBar = {
      WsTopBar(
        title = stringResource(R.string.refill_medicine),
        onBack = {
          if (canClick) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    }
  ) { innerPadding ->
    val contentState = when {
      sharedViewModel.isLoading && sharedViewModel.refillState.isEmpty() && !pullState ->
        RefillContent.Loading

      sharedViewModel.refillState.isEmpty() -> RefillContent.Empty
      else -> RefillContent.Content
    }

    AnimatedContent(
      targetState = contentState,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      transitionSpec = {
        fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
      },
      label = "refillContent"
    ) { state ->
      when (state) {
        RefillContent.Loading -> WsLoadingSkeleton(
          modifier = Modifier.padding(WsTheme.spacing.screenHorizontal),
          variant = WsSkeletonVariant.Grid,
          count = 6,
          columns = 2
        )

        RefillContent.Empty -> WsEmptyState(title = stringResource(R.string.empty_data))

        RefillContent.Content -> {
          var searchText by remember { mutableStateOf("") }
          val refillList = sharedViewModel.refillState

          val filteredList = remember(refillList, searchText) {
            refillList.filter {
              it.drugName?.contains(searchText, ignoreCase = true) == true ||
                it.inventoryPosition.toString().contains(searchText)
            }
          }
          val lowCount = remember(refillList) {
            refillList.count { it.inventoryQty <= it.inventoryMin }
          }

          PullToRefreshBox(
            isRefreshing = sharedViewModel.isLoading,
            onRefresh = {
              sharedViewModel.fetchRefill()
              pullState = true
            },
            modifier = Modifier.fillMaxSize()
          ) {
            Column(modifier = Modifier.fillMaxSize()) {
              Column(
                modifier = Modifier.padding(
                  horizontal = WsTheme.spacing.screenHorizontal,
                  vertical = WsTheme.spacing.sm
                ),
                verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
              ) {
                WsSearchField(
                  query = searchText,
                  onQueryChange = { searchText = it },
                  placeholder = stringResource(R.string.search_drug),
                  onSearch = hideKeyboard,
                  modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)) {
                  CountChip(
                    label = stringResource(R.string.ui4_refill_summary_total),
                    count = refillList.size,
                    tone = WsTone.Info,
                    modifier = Modifier.weight(1f)
                  )
                  CountChip(
                    label = stringResource(R.string.ui4_refill_summary_low),
                    count = lowCount,
                    tone = if (lowCount > 0) WsTone.Warning else WsTone.Success,
                    modifier = Modifier.weight(1f)
                  )
                }
              }

              if (filteredList.isEmpty()) {
                WsEmptyState(title = stringResource(R.string.ui4_refill_no_match))
              } else {
                RefillGrid(filteredList) { item ->
                  sharedViewModel.selectDrug(item)
                  navController.navigate(Routes.RefillDrug.route)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RefillGrid(items: List<RefillModel>, onItemClick: (RefillModel) -> Unit) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 420.dp),
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = WsTheme.spacing.screenHorizontal,
      end = WsTheme.spacing.screenHorizontal,
      bottom = WsTheme.spacing.lg
    ),
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm),
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    items(items = items, key = { it.inventoryId }) { item ->
      RefillItemCard(
        item = item,
        onClick = { onItemClick(item) },
        modifier = Modifier.animateItem()
      )
    }
  }
}

@Composable
private fun CountChip(
  label: String,
  count: Int,
  tone: WsTone,
  modifier: Modifier = Modifier
) {
  val colors = WsTheme.colors
  Row(
    modifier = modifier
      .background(colors.container(tone), WsTheme.shapes.card)
      .padding(horizontal = WsTheme.spacing.md, vertical = WsTheme.spacing.xs),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    WsAnimatedCounter(
      count = count,
      style = WsTheme.typography.numeralSmall,
      color = colors.onContainer(tone)
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = colors.onContainer(tone)
    )
  }
}
