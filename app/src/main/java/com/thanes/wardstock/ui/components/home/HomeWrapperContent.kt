package com.thanes.wardstock.ui.components.home

import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rabbitmq.client.Channel
import com.thanes.wardstock.App
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.OrderModel
import com.thanes.wardstock.data.models.RabbitOrderMessage
import com.thanes.wardstock.data.models.UserRole
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.AuthState
import com.thanes.wardstock.data.viewModel.OrderViewModel
import com.thanes.wardstock.data.viewModel.TokenHolder
import com.thanes.wardstock.services.rabbit.RabbitMQPendingAck
import com.thanes.wardstock.services.rabbit.RabbitMQService
import com.thanes.wardstock.ui.components.BarcodeInputField
import com.thanes.wardstock.ui.components.dispense.AuthDialogController
import com.thanes.wardstock.ui.components.dispense.DispensingOverlay
import com.thanes.wardstock.ui.designsystem.components.WsLoadingSkeleton
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.utils.objectStringToGson
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ORDER_QUEUE = "vdOrder"
private const val RABBIT_RETRY_DELAY_MS = 5_000L

/**
 * What the dispensing overlay shows for an order delivered by RabbitMQ. The order runs in the
 * app-lifetime scope (not tied to a screen), so the overlay observes this holder.
 */
private sealed interface OrderDispenseUi {
  data object Idle : OrderDispenseUi
  data class Running(val quantity: Int) : OrderDispenseUi
  data class Failed(val quantity: Int, val message: String?) : OrderDispenseUi
}

private val orderDispenseUi = MutableStateFlow<OrderDispenseUi>(OrderDispenseUi.Idle)

/**
 * Handles one order delivered by RabbitMQ. Runs in the app-lifetime scope (not tied to this
 * screen) and publishes progress and errors to [orderDispenseUi].
 */
private suspend fun processRabbitOrder(
  app: App,
  viewModel: OrderViewModel,
  order: RabbitOrderMessage,
  channel: Channel?,
  deliveryTag: Long
) {
  // Read the user at message time so a re-login as another user is honored.
  val userData = TokenHolder.userData

  if ((order.priority == 2 || order.priority == 3) && userData?.role == UserRole.NURSE) {
    val verified = AuthDialogController.requestVerification()

    if (!verified) {
      withContext(Dispatchers.IO) {
        try {
          channel?.basicReject(deliveryTag, true)
          Log.d("RabbitMQ", "Rejected and re-queued message: ${order.id}")
        } catch (e: Exception) {
          Log.e("RabbitMQ", "Failed to reject message: ${e.message}")
        }
      }
      RabbitMQPendingAck.reset()
      return
    }
  }

  try {
    ApiRepository.updateOrderToPending(order.id, order.presId)
    viewModel.fetchOrderInitial()

    app.dispenseService?.let { dispenseService ->
      orderDispenseUi.value = OrderDispenseUi.Running(order.qty)
      val continueReturn = withContext(Dispatchers.IO) {
        try {
          dispenseService.sendToMachine(
            dispenseQty = order.qty,
            position = order.position
          )
        } catch (e: Exception) {
          Log.e("Dispense", "Error during dispensing: ${e.message}")
          false
        }
      }
      orderDispenseUi.value =
        if (continueReturn) OrderDispenseUi.Idle else OrderDispenseUi.Failed(order.qty, null)

      if (continueReturn) {
        ApiRepository.updateOrderToReceive(order.id, order.presId)
      } else {
        ApiRepository.updateOrderToError(order.id, order.presId)
      }
      viewModel.fetchOrderInitial()
    } ?: run {
      Log.e("Dispense", "Dispense service is not available")
    }
  } catch (e: Exception) {
    orderDispenseUi.value = OrderDispenseUi.Failed(order.qty, parseExceptionMessage(e))
  }
}

private enum class OrderPane { Loading, Order, Scan }

private class LastOrder {
  var value: OrderModel? = null
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HomeWrapperContent(
  context: Context,
  orderSharedViewModel: OrderViewModel,
  authState: AuthState,
  messenger: WsMessenger
) {
  val app = context.applicationContext as App
  val scope = rememberCoroutineScope()
  val viewModel = orderSharedViewModel
  var pullState by remember { mutableStateOf(false) }
  val pullRefreshState = rememberPullRefreshState(
    refreshing = viewModel.isLoading,
    onRefresh = {
      viewModel.fetchOrderInitial()
      pullState = true
    }
  )

  // Register the queue consumer, retrying until it is registered. The loop stops when this
  // composable leaves; an already registered consumer stays registered (it is app-wide).
  LaunchedEffect(Unit) {
    val rabbitMQ = RabbitMQService.getInstance()

    withContext(Dispatchers.IO) {
      while (isActive && !rabbitMQ.isListening()) {
        if (!rabbitMQ.isConnected()) {
          rabbitMQ.connect()
        }

        if (rabbitMQ.isConnected()) {
          rabbitMQ.listenToQueue(ORDER_QUEUE) { _, envelope, _, body, channel ->
            val message = String(body, charset("UTF-8"))
            Log.d("RabbitMQ", "Received message: $message")

            val parsedMessage: RabbitOrderMessage? = try {
              objectStringToGson<RabbitOrderMessage>(message)
            } catch (e: Exception) {
              Log.e("RabbitMQ", "Failed to parse message: ${e.message}")
              null
            }

            if (parsedMessage == null) {
              // An unparsable message would block the queue forever (qos 1): drop it.
              Log.e("RabbitMQ", "Dropping unparsable message: $message")
              try {
                channel?.basicReject(envelope.deliveryTag, false)
              } catch (e: Exception) {
                Log.e("RabbitMQ", "Failed to reject unparsable message: ${e.message}")
              }
            } else {
              RabbitMQPendingAck.channel = channel
              RabbitMQPendingAck.envelope = envelope

              app.appScope.launch {
                processRabbitOrder(app, viewModel, parsedMessage, channel, envelope.deliveryTag)
              }
            }
          }
        }

        if (!rabbitMQ.isListening()) {
          Log.d("RabbitMQ", "Consumer not registered yet, retrying in ${RABBIT_RETRY_DELAY_MS}ms")
          delay(RABBIT_RETRY_DELAY_MS)
        }
      }
    }
  }

  LaunchedEffect(viewModel.orderState) {
    if (viewModel.orderState == null) {
      viewModel.fetchOrderInitial()
    }
  }

  LaunchedEffect(viewModel.errorMessage) {
    if (viewModel.errorMessage.isNotEmpty()) {
      messenger.error(viewModel.errorMessage)
      viewModel.errorMessage = ""
    }
  }

  BarcodeInputField { scanned ->
    if (scanned.length == 1 && viewModel.orderState == null) {
      viewModel.fetchOrder(scanned)
    } else if (scanned.length > 1 && viewModel.orderState != null) {
      val channel = RabbitMQPendingAck.channel
      val envelope = RabbitMQPendingAck.envelope

      if (channel != null && envelope != null) {
        scope.launch {
          try {
            val response = ApiRepository.updateOrderToComplete(scanned, viewModel.orderState!!.id)
            if (response.isSuccessful) {
              viewModel.fetchOrderInitial()
              withContext(Dispatchers.IO) {
                channel.basicAck(envelope.deliveryTag, false)
              }
              RabbitMQPendingAck.reset()
              Log.d("RabbitMQ", "Acked from BarcodeInputField")
            } else {
              val errorJson = response.errorBody()?.string()
              val message = parseErrorMessage(response.code(), errorJson)
              messenger.error(message)
            }
          } catch (e: Exception) {
            messenger.error(parseExceptionMessage(e))
          }
        }
      }
    }
  }

  val motion = WsTheme.motion
  val lastOrder = remember { LastOrder() }
  viewModel.orderState?.let { lastOrder.value = it }
  val pane = when {
    viewModel.isLoading && viewModel.orderState == null && !pullState -> OrderPane.Loading
    viewModel.orderState != null -> OrderPane.Order
    else -> OrderPane.Scan
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = pane,
      modifier = Modifier.fillMaxSize(),
      transitionSpec = {
        fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
      },
      label = "orderPane"
    ) { target ->
      when (target) {
        OrderPane.Loading -> WsLoadingSkeleton(
          count = 4,
          modifier = Modifier
            .fillMaxSize()
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.md
            )
        )

        OrderPane.Order -> {
          val order = viewModel.orderState ?: lastOrder.value
          if (order != null) {
            val pending = remember(order) { order.order.filter { it.status != "complete" } }
            Box(
              modifier = Modifier
                .fillMaxSize()
                .pullRefresh(pullRefreshState)
            ) {
              LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                  horizontal = WsTheme.spacing.screenHorizontal,
                  vertical = WsTheme.spacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
              ) {
                item(key = "header") {
                  PrescriptionHeader(order, Modifier.animateItem())
                }
                items(items = pending, key = { it.id }) { item ->
                  AnimatedCardItem(
                    index = pending.indexOf(item),
                    item = item,
                    modifier = Modifier.animateItem()
                  )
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

        OrderPane.Scan -> ScanPrompt()
      }
    }
  }

  val dispenseUi by orderDispenseUi.collectAsState()
  val ui = dispenseUi
  if (ui !is OrderDispenseUi.Idle) {
    val quantity = when (ui) {
      is OrderDispenseUi.Running -> ui.quantity
      is OrderDispenseUi.Failed -> ui.quantity
      OrderDispenseUi.Idle -> 0
    }
    DispensingOverlay(
      service = app.dispenseService,
      simulated = app.isSimulatedMachine,
      subtitle = lastOrder.value?.patientName,
      expectedQuantity = quantity,
      failed = ui is OrderDispenseUi.Failed,
      failureMessage = (ui as? OrderDispenseUi.Failed)?.message
        ?: stringResource(R.string.ui1_dispense_failed_order),
      onAcknowledge = { orderDispenseUi.value = OrderDispenseUi.Idle }
    )
  }
}

@Composable
private fun ScanPrompt() {
  val motion = WsTheme.motion
  val floatY = if (motion.reduceMotion) {
    0f
  } else {
    val transition = rememberInfiniteTransition(label = "scanBannerFloat")
    val offset by transition.animateFloat(
      initialValue = -6f,
      targetValue = 6f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = motion.durationLong * 5, easing = motion.standard),
        repeatMode = RepeatMode.Reverse
      ),
      label = "scanBannerOffset"
    )
    offset
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Image(
        painter = painterResource(R.drawable.barcode_banner),
        contentDescription = null,
        modifier = Modifier
          .size(280.dp)
          .graphicsLayer { translationY = floatY.dp.toPx() },
        contentScale = ContentScale.Fit,
      )
      Text(
        text = stringResource(R.string.scan_to_dispense),
        style = MaterialTheme.typography.titleLarge,
        color = WsTheme.colors.brand,
        textAlign = TextAlign.Center
      )
      Text(
        text = stringResource(R.string.ui1_scan_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
    }
  }
}
