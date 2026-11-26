package com.thanes.wardstock.ui.components.refill

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsQuantityStepper
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.errorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Time the result message stays visible before returning to the list. */
private const val ResultVisibleMillis = 900L

@Composable
fun RefillDrug(
  navController: NavHostController,
  context: Context,
  refillSharedViewModel: RefillViewModel,
  groupSharedViewModel: GroupViewModel

) {
  val scope = rememberCoroutineScope()
  val messenger = rememberWsMessenger()
  var canClick by remember { mutableStateOf(true) }
  var isLoading by remember { mutableStateOf(false) }
  var submitted by remember { mutableStateOf(false) }
  var quality by remember { mutableIntStateOf(1) }
  val item = refillSharedViewModel.selectedDrug
  var errorMessage by remember { mutableStateOf("") }
  var messageIsSuccess by remember { mutableStateOf(false) }
  val somethingWrongMessage = stringResource(R.string.something_wrong)
  val successSubmit = stringResource(R.string.successfully)

  fun handleSubmit() {
    isLoading = true

    scope.launch {
      if (item?.inventoryId == null) {
        messageIsSuccess = false
        errorMessage = somethingWrongMessage
        isLoading = false
        return@launch
      }

      try {
        val response = ApiRepository.refillDrug(item.inventoryId, quality)

        if (response.isSuccessful) {
          messageIsSuccess = true
          errorMessage = successSubmit
        } else {
          messageIsSuccess = false
          errorMessage = response.errorMessage()
        }
      } catch (e: Exception) {
        messageIsSuccess = false
        errorMessage = parseExceptionMessage(e)
      } finally {
        submitted = true
        isLoading = false
        refillSharedViewModel.fetchRefill()
        groupSharedViewModel.fetchGroup()
        // The message belongs to this screen, so give it a moment before leaving.
        delay(ResultVisibleMillis)
        navController.popBackStack()
      }
    }
  }

  LaunchedEffect(item?.inventoryQty ?: 1) {
    quality = item?.inventoryQty ?: 1
  }

  LaunchedEffect(errorMessage) {
    if (errorMessage.isNotEmpty()) {
      if (messageIsSuccess) messenger.success(errorMessage) else messenger.error(errorMessage)
      errorMessage = ""
    }
  }

  val minQty = item?.inventoryMin ?: 0
  val maxQty = item?.inventoryMAX ?: 15

  WsScaffold(
    messenger = messenger,
    topBar = {
      WsTopBar(
        title = "${item?.drugName ?: stringResource(R.string.no_drug_name)} | ${stringResource(R.string.drug_inventory_no)}: ${item?.inventoryPosition ?: "—"}",
        onBack = {
          if (canClick && !isLoading && !submitted) {
            canClick = false
            navController.popBackStack()
          }
        }
      )
    },
    bottomBar = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(MaterialTheme.colorScheme.surface)
          .padding(
            horizontal = WsTheme.spacing.screenHorizontal,
            vertical = WsTheme.spacing.sm
          )
      ) {
        WsButton(
          text = stringResource(R.string.add),
          onClick = {
            if (isLoading) return@WsButton
            handleSubmit()
          },
          size = WsButtonSize.Large,
          fullWidth = true,
          loading = isLoading,
          enabled = !submitted
        )
      }
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(
          horizontal = WsTheme.spacing.screenHorizontal,
          vertical = WsTheme.spacing.screenVertical
        ),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
    ) {
      WsCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          WsAvatar(text = item?.inventoryPosition?.toString(), tone = WsTone.Info, size = WsTheme.spacing.xxl)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.ui4_refill_current),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = stringResource(R.string.ui4_refill_range, minQty, maxQty),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          WsAnimatedCounter(
            count = item?.inventoryQty ?: 0,
            style = WsTheme.typography.numeralMedium,
            color = WsTheme.colors.brand
          )
        }
      }

      WsCard(
        modifier = Modifier.fillMaxWidth(),
        raised = true,
        contentPadding = PaddingValues(WsTheme.spacing.lg)
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
        ) {
          Text(
            text = stringResource(R.string.quantity),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
          )
          WsQuantityStepper(
            value = quality,
            onValueChange = { quality = it },
            min = minQty,
            max = maxQty,
            enabled = !isLoading && !submitted
          )
        }
      }
    }
  }
}
