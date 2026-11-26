package com.thanes.wardstock.ui.components.home

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.thanes.wardstock.App
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.GroupInventoryModel
import com.thanes.wardstock.data.models.UserRole
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.AuthState
import com.thanes.wardstock.data.viewModel.GroupViewModel
import com.thanes.wardstock.data.viewModel.RefillViewModel
import com.thanes.wardstock.ui.components.dispense.AuthDialogController
import com.thanes.wardstock.ui.components.dispense.DispensingOverlay
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsBottomSheet
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsEmptyState
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsQuantityStepper
import com.thanes.wardstock.ui.designsystem.components.WsSkeletonVariant
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.rememberWsBottomSheetState
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.ImageUrl
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class SelectPane { Loading, Empty, Grid }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun HomeSelectDispense(
  context: Context,
  groupSharedViewModel: GroupViewModel,
  refillSharedViewModel: RefillViewModel,
  authState: AuthState,
  messenger: WsMessenger
) {
  val app = context.applicationContext as App
  val viewModel = groupSharedViewModel
  var pullState by remember { mutableStateOf(false) }
  val pullRefreshState = rememberPullRefreshState(
    refreshing = viewModel.isLoading,
    onRefresh = {
      viewModel.fetchGroup()
      pullState = true
    }
  )

  // One dispense flow for the whole grid: a card only selects an item.
  var isDispenseServiceReady by remember { mutableStateOf(false) }
  var showBottomSheet by remember { mutableStateOf(false) }
  var openAlertDialog by remember { mutableStateOf(false) }
  var failedSlot by remember { mutableStateOf<Int?>(null) }
  val qty = remember { mutableIntStateOf(1) }
  var orderItem by remember { mutableStateOf<GroupInventoryModel?>(null) }
  val sheetState = rememberWsBottomSheetState()
  val scope = rememberCoroutineScope()

  var showConfirmationDialog by remember { mutableStateOf(false) }
  var confirmationDeferred by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }

  LaunchedEffect(viewModel.groupInventoryState) {
    if (viewModel.groupInventoryState.isEmpty()) {
      viewModel.fetchGroup()
    }
  }

  LaunchedEffect(viewModel.errorMessage) {
    if (viewModel.errorMessage.isNotEmpty()) {
      messenger.error(viewModel.errorMessage)
      viewModel.errorMessage = ""
    }
  }

  LaunchedEffect(Unit) {
    while (!app.isInitialized) {
      delay(100)
    }
    isDispenseServiceReady = true
  }

  LaunchedEffect(showBottomSheet) {
    if (showBottomSheet) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  LaunchedEffect(showConfirmationDialog) {
    if (showConfirmationDialog) {
      delay(40)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  fun dispenseOrder() {
    scope.launch {
      app.dispenseService?.let { dispenseService ->
        orderItem?.let { currentItem ->
          val availableInventories = currentItem.inventoryList
            .filter { it.inventoryQty > 0 }
            .sortedBy { it.inventoryQty }
          var remainingQtyToDispense = qty.intValue
          val userData = authState.userData

          Log.d("DispenseDebug", "--- เริ่มกระบวนการ ---")
          Log.d("DispenseDebug", "ต้องการจ่ายทั้งหมด: $remainingQtyToDispense ชิ้น")
          Log.d(
            "DispenseDebug",
            "ช่องที่พร้อมจ่าย: ${availableInventories.map { "ช่อง ${it.inventoryPosition} (มี ${it.inventoryQty})" }}"
          )

          if ((currentItem.drugpriority == 2 || currentItem.drugpriority == 3) && userData?.role == UserRole.NURSE) {
            val verified = AuthDialogController.requestVerification()

            if (!verified) {
              qty.intValue = 1
              orderItem = null
              return@launch
            }
          }

          withContext(Dispatchers.IO) {
            var isFirstRound = true

            for ((index, inventory) in availableInventories.withIndex()) {
              Log.d("DispenseDebug", "เข้า Loop รอบที่ ${index + 1} / ${availableInventories.size}")

              if (remainingQtyToDispense <= 0) {
                Log.d("DispenseDebug", "จ่ายครบแล้ว, ออกจาก Loop")
                break
              }

              if (!isFirstRound) {
                val deferred = CompletableDeferred<Unit>()
                withContext(Dispatchers.Main) {
                  confirmationDeferred = deferred
                  showConfirmationDialog = true
                  Log.d("DispenseDebug", "กำลังแสดง Popup และรอการยืนยัน...")
                }
                deferred.await()
                Log.d("DispenseDebug", "ผู้ใช้กดยืนยัน, ทำงานต่อ")
              }

              val qtyToDispenseFromThisSlot = minOf(remainingQtyToDispense, inventory.inventoryQty)

              withContext(Dispatchers.Main) { openAlertDialog = true }
              Log.d(
                "DispenseDebug",
                "กำลังจ่าย $qtyToDispenseFromThisSlot ชิ้น จากช่อง ${inventory.inventoryPosition}"
              )

              val success = try {
                dispenseService.sendToMachine(
                  dispenseQty = qtyToDispenseFromThisSlot,
                  position = inventory.inventoryPosition
                )
              } catch (e: Exception) {
                Log.e("DispenseDebug", "เกิด Exception ตอนจ่ายยา: ${e.message}")
                false
              }

              // Closing the overlay and opening the error state in one step keeps it on screen.
              withContext(Dispatchers.Main) {
                openAlertDialog = false
                if (!success) failedSlot = inventory.inventoryPosition
              }

              if (success) {
                Log.d("DispenseDebug", "จ่ายสำเร็จ!")
                remainingQtyToDispense -= qtyToDispenseFromThisSlot
                isFirstRound = false
                Log.d("DispenseDebug", "เหลือต้องจ่ายอีก: $remainingQtyToDispense")
                try {
                  val response =
                    ApiRepository.refillDrug(inventory.inventoryId, inventory.inventoryQty - qtyToDispenseFromThisSlot)
                  if (response.isSuccessful) {
                    viewModel.fetchGroup()
                    refillSharedViewModel.fetchRefill()
                  } else {
                    val errorJson = response.errorBody()?.string()
                    val message = try {
                      JSONObject(errorJson ?: "").getString("message")
                    } catch (_: Exception) {
                      parseErrorMessage(response.code(), errorJson)
                    }
                    Log.e("DispenseDebug", "เกิดข้อผิดพลาด: $message")
                  }
                } catch (e: Exception) {
                  val errorMessage = parseExceptionMessage(e)
                  Log.e("DispenseDebug", "เกิดข้อผิดพลาด: $errorMessage")
                }
              } else {
                Log.e("DispenseDebug", "จ่ายไม่สำเร็จ, หยุด Loop")
                break
              }
            }

            withContext(Dispatchers.Main) {
              Log.d("DispenseDebug", "--- จบกระบวนการ ---")
              if (remainingQtyToDispense > 0) {
                Log.d("DispenseDebug", "ผลลัพธ์: จ่ายไม่ครบ")
                messenger.warning(R.string.ui1_dispense_incomplete)
              } else {
                Log.d("DispenseDebug", "ผลลัพธ์: จ่ายครบแล้ว")
                messenger.success(R.string.ui1_dispense_complete)
              }
              Log.d("DispenseDebug", "กำลังดึงข้อมูลใหม่...")
            }
          }

        } ?: run { Log.e("DispenseDebug", "orderItem is null") }
      } ?: run { Log.e("DispenseDebug", "dispenseService is null") }
    }
  }

  val motion = WsTheme.motion
  val items = viewModel.groupInventoryState
  val pane = when {
    viewModel.isLoading && items.isEmpty() && !pullState -> SelectPane.Loading
    items.isEmpty() -> SelectPane.Empty
    else -> SelectPane.Grid
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = pane,
      modifier = Modifier.fillMaxSize(),
      transitionSpec = {
        fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
      },
      label = "selectPane"
    ) { target ->
      when (target) {
        SelectPane.Loading -> WsLoadingSkeleton(
          variant = WsSkeletonVariant.Grid,
          count = 8,
          columns = 4,
          modifier = Modifier
            .fillMaxSize()
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.md
            )
        )

        SelectPane.Empty -> WsEmptyState(title = stringResource(R.string.empty_data))

        SelectPane.Grid -> Box(
          modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
        ) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 200.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.md
            ),
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
          ) {
            items(
              items = viewModel.groupInventoryState,
              key = { "${it.groupid}:${it.drugid}" }
            ) { item ->
              StaggerIn(
                index = viewModel.groupInventoryState.indexOf(item),
                stepMillis = 40,
                modifier = Modifier.animateItem()
              ) {
                DrugCard(
                  item = item,
                  onClick = {
                    qty.intValue = 1
                    orderItem = item
                    showBottomSheet = true
                  }
                )
              }
            }
          }
          PullRefreshIndicator(
            refreshing = viewModel.isLoading,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = MaterialTheme.colorScheme.surface,
            contentColor = WsTheme.colors.brand,
            scale = true,
          )
        }
      }
    }
  }

  if (showBottomSheet) {
    // Resolve strings here: the sheet is its own window whose LocalContext is not the localized one.
    val remainingStockLabel = stringResource(R.string.remaining_stock)
    val dispenseLabel = stringResource(R.string.ui1_dispense_action)
    val connectingLabel = stringResource(R.string.connecting_system_dispense)
    val selected = orderItem
    val selectedTotal = remember(selected) { selected?.inventoryList?.sumOf { it.inventoryQty } ?: 0 }
    WsBottomSheet(
      onDismissRequest = { showBottomSheet = false },
      sheetState = sheetState,
      title = selected?.drugname ?: stringResource(R.string.unknown)
    ) {
      Text(
        text = "$remainingStockLabel: $selectedTotal",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = WsTheme.spacing.lg),
        contentAlignment = Alignment.Center
      ) {
        WsQuantityStepper(
          value = qty.intValue,
          onValueChange = { qty.intValue = it },
          min = 1,
          max = maxOf(selectedTotal, 1)
        )
      }
      WsButton(
        text = if (isDispenseServiceReady) dispenseLabel
        else connectingLabel,
        onClick = {
          dispenseOrder()

          scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) {
              showBottomSheet = false
            }
          }
        },
        enabled = isDispenseServiceReady,
        size = WsButtonSize.Large,
        leadingIcon = Icons.Default.Check,
        fullWidth = true
      )
    }
  }

  if (showConfirmationDialog) {
    WsDialog(
      onDismissRequest = {},
      title = stringResource(R.string.ui1_continue_title),
      body = stringResource(R.string.ui1_continue_body),
      dismissOnOutsideClick = false,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.ui1_continue_confirm),
        onClick = {
          confirmationDeferred?.complete(Unit)
          showConfirmationDialog = false
        }
      ),
      secondaryAction = WsDialogAction(
        label = stringResource(R.string.ui1_continue_cancel),
        onClick = {
          confirmationDeferred?.cancel()
          showConfirmationDialog = false
          messenger.info(R.string.ui1_dispense_cancelled)
        }
      )
    )
  }

  val failed = failedSlot
  if (openAlertDialog || failed != null) {
    DispensingOverlay(
      service = app.dispenseService,
      simulated = app.isSimulatedMachine,
      subtitle = orderItem?.drugname,
      failed = failed != null,
      failureMessage = failed?.let { stringResource(R.string.ui1_dispense_failed_slot, it) },
      onAcknowledge = { failedSlot = null }
    )
  }
}

private fun priorityTone(priority: Int): WsTone = when (priority) {
  1 -> WsTone.Neutral
  2 -> WsTone.Warning
  else -> WsTone.Danger
}

@Composable
private fun DrugCard(
  item: GroupInventoryModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = WsTheme.colors
  val totalQty = remember(item) { item.inventoryList.sumOf { it.inventoryQty } }
  val slots = remember(item) { item.inventoryList.joinToString(", ") { it.inventoryPosition.toString() } }
  val stockTone = when {
    totalQty == 0 -> WsTone.Danger
    totalQty <= item.groupmin -> WsTone.Warning
    else -> WsTone.Success
  }

  WsCard(
    onClick = onClick,
    enabled = totalQty > 0,
    modifier = modifier
      .fillMaxWidth()
      .height(256.dp),
    contentPadding = PaddingValues(WsTheme.spacing.sm)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(96.dp)
        .clip(WsTheme.shapes.small)
    ) {
      if (item.drugimage.isNotBlank()) {
        AsyncImage(
          model = ImageRequest.Builder(LocalContext.current)
            .data(ImageUrl + item.drugimage)
            .crossfade(true)
            .build(),
          contentDescription = item.drugname,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(colors.neutralContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            painter = painterResource(R.drawable.medication_24px),
            contentDescription = null,
            tint = colors.onNeutralContainer,
            modifier = Modifier.size(WsTheme.spacing.iconXl)
          )
        }
      }
      if (item.drugpriority > 0) {
        WsStatusBadge(
          text = stringResource(
            when (item.drugpriority) {
              1 -> R.string.normal_drug
              2 -> R.string.Had_drug
              else -> R.string.Narcotic_drug
            }
          ),
          tone = priorityTone(item.drugpriority),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(WsTheme.spacing.xxs)
        )
      }
      if (totalQty == 0) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = stringResource(R.string.drug_empty),
            style = MaterialTheme.typography.titleSmall,
            color = colors.dangerText,
            textAlign = TextAlign.Center
          )
        }
      }
    }
    Text(
      text = item.drugname,
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 2,
      minLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = WsTheme.spacing.xs)
    )
    WsStatusBadge(
      text = "${stringResource(R.string.remaining_stock)} $totalQty",
      tone = stockTone,
      modifier = Modifier.padding(top = WsTheme.spacing.xxs)
    )
    Text(
      text = stringResource(R.string.ui1_min_max, item.groupmin, item.groupmax, slots),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(top = WsTheme.spacing.xxs)
    )
  }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, widthDp = 240)
@Composable
private fun DrugCardPreview() {
  WsPreviewSurface {
    DrugCard(
      item = GroupInventoryModel(
        groupid = "g1", drugid = "d1", drugname = "พาราเซตามอล 500 มก.", drugimage = "",
        drugpriority = 2, drugunit = "เม็ด", groupmin = 10, groupmax = 100,
        inventoryList = listOf(
          com.thanes.wardstock.data.models.InventoryItem("i1", 3, 8)
        )
      ),
      onClick = {}
    )
  }
}
