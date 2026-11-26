package com.thanes.wardstock.ui.components.appbar

import android.app.Activity
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import com.thanes.wardstock.data.language.LocalAppLocale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.thanes.wardstock.App
import com.thanes.wardstock.R
import com.thanes.wardstock.data.viewModel.AuthState
import com.thanes.wardstock.data.viewModel.AuthViewModel
import com.thanes.wardstock.data.viewModel.OrderViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.home.LiveClock
import com.thanes.wardstock.screens.home.rememberMinuteClock
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsIconButton
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.ImageUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun getGreetingMessage(): Int {
  val hour = LocalDateTime.now().hour
  return when (hour) {
    in 5..11 -> R.string.good_morning
    in 12..16 -> R.string.good_afternoon
    in 17..19 -> R.string.good_evening
    else -> R.string.good_night
  }
}

/** Hero header of the Home screen: user, greeting, live clock and logout. */
@Composable
fun HomeAppBar(
  navController: NavHostController,
  context: Context,
  authState: AuthState,
  authViewModel: AuthViewModel,
  orderSharedViewModel: OrderViewModel,
  messenger: WsMessenger
) {
  val colors = WsTheme.colors
  val scope = rememberCoroutineScope()
  var greetingMessage by remember { mutableIntStateOf(getGreetingMessage()) }
  var openAlertDialog by remember { mutableStateOf(false) }
  val isOrderActive = orderSharedViewModel.orderState != null
  val waitForDispenseMessage = stringResource(R.string.wait_for_dispensing)
  val userData = authState.userData
  val app = context.applicationContext as App
  val now by rememberMinuteClock()
  val locale = LocalAppLocale.current
  // The date block may use at most this much of the bar so the display name keeps priority.
  val dateMaxWidth = with(LocalDensity.current) { (LocalWindowInfo.current.containerSize.width * 0.36f).toDp() }
  val dateText = remember(now.toLocalDate(), locale) {
    now.toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
  }
  val logoutAlpha by animateFloatAsState(
    targetValue = if (isOrderActive) 0.5f else 1f,
    animationSpec = WsTheme.motion.short(),
    label = "logoutAlpha"
  )

  LaunchedEffect(Unit) {
    while (true) {
      delay(60 * 60 * 1000L)
      greetingMessage = getGreetingMessage()
    }
  }

  LaunchedEffect(openAlertDialog) {
    if (openAlertDialog) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        colors.heroGradient,
        RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
      )
      .padding(
        horizontal = WsTheme.spacing.screenHorizontal,
        vertical = WsTheme.spacing.md
      ),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(68.dp)
        .background(colors.onBrand.copy(alpha = 0.16f), CircleShape)
        .border(width = 2.dp, color = colors.onBrand.copy(alpha = 0.7f), shape = CircleShape)
    ) {
      if (userData?.picture.isNullOrBlank()) {
        Icon(
          Icons.Default.Person,
          contentDescription = null,
          tint = colors.onBrand,
          modifier = Modifier.size(WsTheme.spacing.iconLg)
        )
      } else {
        AsyncImage(
          model = ImageUrl + userData.picture,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
        )
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = stringResource(id = greetingMessage),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onBrand.copy(alpha = 0.85f)
      )
      Text(
        text = userData?.display ?: "-",
        style = MaterialTheme.typography.headlineSmall,
        color = colors.onBrand,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    // Date block sits right of the name; it wraps/shrinks first so the display name keeps priority.
    Column(
      modifier = Modifier.widthIn(max = dateMaxWidth),
      horizontalAlignment = Alignment.End
    ) {
      LiveClock(time = now, color = colors.onBrand)
      Text(
        text = dateText,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onBrand.copy(alpha = 0.85f),
        textAlign = TextAlign.End,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      if (app.isSimulatedMachine) {
        WsStatusBadge(
          text = stringResource(R.string.ui1_simulator),
          tone = WsTone.Warning,
          dot = true,
          modifier = Modifier.padding(top = WsTheme.spacing.xxs)
        )
      }
    }

    WsIconButton(
      icon = ImageVector.vectorResource(R.drawable.logout_24px),
      contentDescription = stringResource(R.string.logout),
      onClick = {
        if (!isOrderActive) {
          openAlertDialog = true
        } else {
          messenger.info(waitForDispenseMessage)
        }
      },
      tint = colors.onBrand,
      modifier = Modifier
        .alpha(logoutAlpha)
        .background(colors.onBrand.copy(alpha = 0.16f), CircleShape)
    )
  }

  if (openAlertDialog) {
    WsDialog(
      onDismissRequest = { openAlertDialog = false },
      title = stringResource(R.string.logout),
      body = stringResource(R.string.logout_description),
      icon = Icons.Default.Lock,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.logout),
        onClick = {
          scope.launch {
            authViewModel.logout(context)
            navController.navigate(Routes.Login.route) {
              popUpTo(Routes.Home.route) { inclusive = true }
            }
          }
          openAlertDialog = false
        }
      ),
      secondaryAction = WsDialogAction(
        label = stringResource(R.string.cancel),
        onClick = { openAlertDialog = false }
      )
    )
  }
}
