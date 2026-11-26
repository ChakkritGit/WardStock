package com.thanes.wardstock.ui.components.home

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabbitmq.client.Channel
import com.thanes.wardstock.App
import com.thanes.wardstock.R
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
import com.thanes.wardstock.ui.theme.Colors
import com.thanes.wardstock.ui.theme.RoundRadius
import com.thanes.wardstock.ui.theme.ibmpiexsansthailooped
import com.thanes.wardstock.utils.objectStringToGson
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ORDER_QUEUE = "vdOrder"
private const val RABBIT_RETRY_DELAY_MS = 5_000L

/**
 * Handles one order delivered by RabbitMQ. Runs in the app-lifetime scope (not tied to this
 * screen) and reports errors with a Toast on the application context.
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
    Toast.makeText(app, parseExceptionMessage(e), Toast.LENGTH_SHORT).show()
  }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HomeWrapperContent(
  context: Context,
  orderSharedViewModel: OrderViewModel,
  authState: AuthState
) {
  val app = context.applicationContext as App
  val scope = rememberCoroutineScope()
  val viewModel = orderSharedViewModel
  var pullState by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  val pullRefreshState = rememberPullRefreshState(
    refreshing = viewModel.isLoading,
    onRefresh = {
      viewModel.fetchOrderInitial()
      pullState = true
    }
  )

//  var hour by remember { mutableIntStateOf(0) }
//  var minute by remember { mutableIntStateOf(0) }
//  var second by remember { mutableIntStateOf(0) }
//
//  LaunchedEffect(true) {
//    while (true) {
//      val now = LocalTime.now()
//      hour = now.hour
//      minute = now.minute
//      second = now.second
//      delay(1000L)
//    }
//  }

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
      Toast.makeText(context, viewModel.errorMessage, Toast.LENGTH_SHORT).show()
      viewModel.errorMessage = ""
    }
  }

  LaunchedEffect(errorMessage) {
    if (errorMessage.isNotEmpty()) {
      Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
      errorMessage = ""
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
              errorMessage = message
            }
          } catch (e: Exception) {
            errorMessage = parseExceptionMessage(e)
          }
        }
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clip(
        RoundedCornerShape(
          topStart = RoundRadius.BorderRadius,
          topEnd = RoundRadius.BorderRadius
        )
      )
      .background(color = Colors.BlueGrey100)
      .border(
        width = 1.dp,
        color = Color.Transparent,
        shape = RoundedCornerShape(
          topStart = RoundRadius.BorderRadius,
          topEnd = RoundRadius.BorderRadius
        )
      )
  ) {
    if (viewModel.isLoading && viewModel.orderState == null && !pullState) {
      Box(
        modifier = Modifier
          .fillMaxSize(),
        contentAlignment = Alignment.Center
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          CircularProgressIndicator(
            color = Colors.BluePrimary, strokeWidth = 3.dp, modifier = Modifier.size(36.dp)
          )
          Text(
            stringResource(R.string.is_dispensing),
            fontSize = 20.sp,
            color = Colors.BluePrimary,
            fontWeight = FontWeight.Medium,
            fontFamily = ibmpiexsansthailooped
          )
        }
      }
    } else {
      if (viewModel.orderState != null) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
        ) {
          viewModel.orderState?.let { state ->
            PrescriptionHeader(state)
            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .clip(
                  RoundedCornerShape(
                    topStart = RoundRadius.BorderRadius,
                    topEnd = RoundRadius.BorderRadius
                  )
                ),
              contentPadding = PaddingValues(6.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              itemsIndexed(
                items = state.order.filter { it.status != "complete" }
              ) { index, item ->
                AnimatedCardItem(index, item)
              }
            }
          }
        }

        PullRefreshIndicator(
          refreshing = viewModel.isLoading,
          state = pullRefreshState,
          modifier = Modifier.align(Alignment.TopCenter),
          backgroundColor = Colors.BlueGrey120,
          contentColor = Colors.BluePrimary,
          scale = true,
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize(),
          contentAlignment = Alignment.Center
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Image(
              painter = painterResource(R.drawable.barcode_banner),
              contentDescription = "ScanBanner",
              modifier = Modifier
                .width(320.dp)
                .height(320.dp),
              contentScale = ContentScale.Fit,
            )
            Text(
              stringResource(R.string.scan_to_dispense),
              fontSize = 24.sp,
              color = Colors.BluePrimary,
              fontWeight = FontWeight.Medium,
              fontFamily = ibmpiexsansthailooped
            )

//            Row(
//              modifier = Modifier,
//              horizontalArrangement = Arrangement.Center,
//              verticalAlignment = Alignment.CenterVertically
//            ) {
//              AnimatedCounter(count = hour / 10, style = MaterialTheme.typography.headlineLarge)
//              AnimatedCounter(count = hour % 10, style = MaterialTheme.typography.headlineLarge)
//
//              Text(":", style = MaterialTheme.typography.headlineLarge)
//
//              AnimatedCounter(count = minute / 10, style = MaterialTheme.typography.headlineLarge)
//              AnimatedCounter(count = minute % 10, style = MaterialTheme.typography.headlineLarge)
//
//              Text(":", style = MaterialTheme.typography.headlineLarge)
//
//              AnimatedCounter(count = second / 10, style = MaterialTheme.typography.headlineLarge)
//              AnimatedCounter(count = second % 10, style = MaterialTheme.typography.headlineLarge)
//            }
          }
        }
      }
    }
  }
}
