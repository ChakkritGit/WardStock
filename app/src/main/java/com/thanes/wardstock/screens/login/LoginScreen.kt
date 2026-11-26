package com.thanes.wardstock.screens.login

import android.app.Activity
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import com.thanes.wardstock.data.language.LocalAppLocale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.R
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.data.viewModel.AuthViewModel
import com.thanes.wardstock.data.viewModel.FingerVeinViewModel
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.fvverify.FingerScannerCard
import com.thanes.wardstock.screens.fvverify.rememberRecentLogs
import com.thanes.wardstock.ui.components.keyboard.Keyboard
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.designsystem.components.rememberWsMessenger
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun LoginScreen(
  navController: NavHostController,
  authViewModel: AuthViewModel,
  fingerVeinViewModel: FingerVeinViewModel,
  context: Context
) {
  val scope = rememberCoroutineScope()
  var userName by remember { mutableStateOf("") }
  var userPassword by remember { mutableStateOf("") }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf("") }
  var isLoadingFinger by remember { mutableStateOf(false) }
  var showDialog by remember { mutableStateOf(false) }
  var entered by remember { mutableStateOf(false) }

  val isLockedOut by fingerVeinViewModel.isLockedOut
  val lockoutCountdown by fingerVeinViewModel.lockoutCountdown
  val isVerifying by fingerVeinViewModel.isVerifying
  val verifiedUid by fingerVeinViewModel.verifiedUid

  val focusRequesterPassword = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  val hideKeyboard = Keyboard.hideKeyboard()
  val messenger = rememberWsMessenger()

  val completeFieldMessage = stringResource(R.string.complete_field)
  val userDataInCompleteMessage = stringResource(R.string.userData_InComplete)

  fun handleLogin() {
    errorMessage = ""
    isLoading = true

    scope.launch {
      if (userName.isEmpty() || userPassword.isEmpty()) {
        errorMessage = completeFieldMessage
        isLoading = false
        return@launch
      }

      try {
        hideKeyboard()
        val response = ApiRepository.login(userName, userPassword)

        if (response.isSuccessful) {
          val userData = response.body()?.data

          if (userData != null) {
            val token = userData.token
            authViewModel.login(context, token, userData)
            navController.navigate(Routes.Home.route) {
              popUpTo(Routes.Login.route) { inclusive = true }
            }
          } else {
            errorMessage = userDataInCompleteMessage
          }
        } else {
          val errorJson = response.errorBody()?.string()
          val message = parseErrorMessage(response.code(), errorJson)
          errorMessage = message
        }
      } catch (e: Exception) {
        errorMessage = parseExceptionMessage(e)
      } finally {
        isLoading = false
      }
    }
  }

  fun handleLoginWithFinger(uid: String) {
    errorMessage = ""
    showDialog = false
    isLoadingFinger = true

    scope.launch {
      try {
        val response = ApiRepository.loginWithVein(uid)

        if (response.isSuccessful) {
          val userData = response.body()?.data

          if (userData != null) {
            val token = userData.token
            authViewModel.login(context, token, userData)
            navController.navigate(Routes.Home.route) {
              popUpTo(Routes.Login.route) { inclusive = true }
            }
          } else {
            errorMessage = userDataInCompleteMessage
          }
        } else {
          val errorJson = response.errorBody()?.string()
          val message = parseErrorMessage(response.code(), errorJson)
          errorMessage = message
        }
      } catch (e: Exception) {
        errorMessage = parseExceptionMessage(e)
      } finally {
        isLoadingFinger = false
//        fingerVienViewModel.clearVerifyUserId()
        fingerVeinViewModel.verifiedUid.value = ""
      }
    }
  }

  LaunchedEffect(Unit) { entered = true }

  LaunchedEffect(verifiedUid) {
    if (verifiedUid.isNotEmpty()) {
      handleLoginWithFinger(verifiedUid)
    }
  }

  LaunchedEffect(errorMessage) {
    if (errorMessage.isNotEmpty()) {
      messenger.error(errorMessage)
      errorMessage = ""
    }
  }

  WsScaffold(messenger = messenger) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .padding(innerPadding)
        .fillMaxSize()
    ) {
      val wide = maxWidth >= 840.dp && maxWidth > maxHeight

      val form: @Composable (Modifier) -> Unit = { modifier ->
        LoginFormCard(
          modifier = modifier,
          userName = userName,
          onUserNameChange = { userName = it },
          userPassword = userPassword,
          onPasswordChange = { userPassword = it },
          focusRequesterPassword = focusRequesterPassword,
          isLoading = isLoading,
          isLoadingFinger = isLoadingFinger,
          isLockedOut = isLockedOut,
          lockoutCountdown = lockoutCountdown,
          onLogin = { if (!isLoading) handleLogin() },
          onPasswordDone = {
            keyboardController?.hide()
            handleLogin()
          },
          onFingerLogin = {
            if (isLockedOut) {
//              fingerVeinViewModel.resetLockout()
              messenger.info(R.string.ui3_login_unlocked)
            } else {
              fingerVeinViewModel.toggleVerify()
              showDialog = true
            }
          }
        )
      }

      if (wide) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          LoginHero(
            entered = entered,
            compact = false,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .padding(WsTheme.spacing.md)
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState())
              .padding(WsTheme.spacing.lg),
            contentAlignment = Alignment.Center
          ) {
            androidx.compose.animation.AnimatedVisibility(
              visible = entered,
              enter = fadeIn(WsTheme.motion.long()) +
                  slideInVertically(WsTheme.motion.long()) { it / 8 }
            ) {
              form(Modifier.widthIn(max = 520.dp))
            }
          }
        }
      } else {
        // Portrait: the hero takes ~38% of the height, the form is centred in the rest.
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(
              horizontal = WsTheme.spacing.screenHorizontal,
              vertical = WsTheme.spacing.screenVertical
            ),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg)
        ) {
          LoginHero(
            entered = entered,
            compact = true,
            modifier = Modifier
              .fillMaxWidth()
              .weight(0.38f)
          )
          BoxWithConstraints(
            modifier = Modifier
              .fillMaxWidth()
              .weight(0.62f)
          ) {
            val areaHeight = maxHeight
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = areaHeight),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              AnimatedVisibility(
                visible = entered,
                enter = fadeIn(WsTheme.motion.long()) +
                    slideInVertically(WsTheme.motion.long()) { it / 8 }
              ) {
                form(Modifier.widthIn(max = 640.dp))
              }
            }
          }
        }
      }
    }
  }

  LaunchedEffect(showDialog) {
    if (showDialog) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  if (showDialog) {
    val logs = fingerVeinViewModel.logMessages
    val recentLogs = rememberRecentLogs(logs)
    WsDialog(
      onDismissRequest = { },
      title = stringResource(R.string.ui3_fv_title),
      tone = WsTone.Info,
      icon = ImageVector.vectorResource(R.drawable.fingerprint_24px),
      dismissOnOutsideClick = false,
      primaryAction = WsDialogAction(
        label = if (isLockedOut) stringResource(R.string.close) else stringResource(R.string.cancel),
        onClick = {
          fingerVeinViewModel.toggleVerify()
          showDialog = false
        }
      )
    ) {
      FingerScannerCard(
        bitmap = fingerVeinViewModel.imageBitmap.value,
        isActive = isVerifying,
        lastLogMessage = logs.firstOrNull().orEmpty(),
        isLockedOut = isLockedOut,
        lockoutCountdown = lockoutCountdown,
        recentLogs = recentLogs
      )
    }
  }
}

@Composable
private fun LoginHero(entered: Boolean, compact: Boolean, modifier: Modifier = Modifier) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val locale = LocalAppLocale.current
  val timeFormat = remember(locale) { SimpleDateFormat("HH:mm", locale) }
  val dateFormat = remember(locale) { SimpleDateFormat("EEEE d MMMM yyyy", locale) }
  // Wake up once per minute, aligned to the minute boundary.
  val now by produceState(initialValue = System.currentTimeMillis()) {
    while (true) {
      val current = System.currentTimeMillis()
      value = current
      delay(60_000L - current % 60_000L)
    }
  }
  val timeText by remember(timeFormat) { derivedStateOf { timeFormat.format(Date(now)) } }
  val dateText by remember(dateFormat) { derivedStateOf { dateFormat.format(Date(now)) } }

  Box(
    modifier = modifier
      .clip(WsTheme.shapes.dialog)
      .background(colors.heroGradient)
  ) {
    Box(
      modifier = Modifier
        .size(240.dp)
        .offset(x = (-60).dp, y = (-60).dp)
        .background(colors.onBrand.copy(alpha = 0.08f), CircleShape)
    )
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .size(180.dp)
        .offset(x = 50.dp, y = 50.dp)
        .background(colors.onBrand.copy(alpha = 0.1f), CircleShape)
    )

    AnimatedVisibility(
      visible = entered,
      enter = fadeIn(motion.long()) + slideInVertically(motion.long()) { it / 10 },
      modifier = Modifier.align(Alignment.Center)
    ) {
      Column(
        modifier = Modifier.padding(WsTheme.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        Image(
          painter = painterResource(R.drawable.login_banner),
          contentDescription = stringResource(R.string.ui3_login_logo),
          // Portrait: the illustration takes whatever height the text leaves in the hero.
          modifier = if (compact) {
            Modifier
              .weight(1f, fill = false)
              .heightIn(max = 360.dp)
          } else {
            Modifier.size(280.dp)
          },
          contentScale = ContentScale.Fit
        )
        Text(
          text = stringResource(R.string.app_title_login),
          style = if (compact) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
          color = colors.onBrand,
          textAlign = TextAlign.Center
        )
        Text(
          text = stringResource(R.string.app_description_login),
          style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
          color = colors.onBrand.copy(alpha = 0.85f),
          textAlign = TextAlign.Center
        )
        Column(
          modifier = Modifier.padding(top = WsTheme.spacing.sm),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = timeText,
            style = if (compact) WsTheme.typography.numeralLarge else WsTheme.typography.numeralMedium,
            color = colors.onBrand
          )
          Text(
            text = dateText,
            style = if (compact) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = colors.onBrand.copy(alpha = 0.85f)
          )
        }
      }
    }
  }
}

@Composable
private fun LoginFormCard(
  userName: String,
  onUserNameChange: (String) -> Unit,
  userPassword: String,
  onPasswordChange: (String) -> Unit,
  focusRequesterPassword: FocusRequester,
  isLoading: Boolean,
  isLoadingFinger: Boolean,
  isLockedOut: Boolean,
  lockoutCountdown: Int,
  onLogin: () -> Unit,
  onPasswordDone: () -> Unit,
  onFingerLogin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme

  WsCard(
    modifier = modifier.fillMaxWidth(),
    raised = true,
    contentPadding = PaddingValues(WsTheme.spacing.xl)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.lg)) {
      Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)) {
        Text(
          text = stringResource(R.string.sign_in),
          style = MaterialTheme.typography.headlineSmall,
          color = scheme.onSurface
        )
        Text(
          text = stringResource(R.string.ui3_login_welcome),
          style = MaterialTheme.typography.bodyLarge,
          color = scheme.onSurfaceVariant
        )
      }

      WsTextField(
        value = userName,
        onValueChange = onUserNameChange,
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.username_field),
        leadingIcon = ImageVector.vectorResource(R.drawable.person_24px),
        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { focusRequesterPassword.requestFocus() })
      )

      WsTextField(
        value = userPassword,
        onValueChange = onPasswordChange,
        modifier = Modifier
          .fillMaxWidth()
          .focusRequester(focusRequesterPassword),
        label = stringResource(R.string.password_field),
        leadingIcon = ImageVector.vectorResource(R.drawable.lock_24px),
        isPassword = true,
        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onPasswordDone() })
      )

      WsButton(
        text = stringResource(R.string.sign_in),
        onClick = onLogin,
        size = WsButtonSize.Large,
        fullWidth = true,
        loading = isLoading
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        WsButton(
          text = stringResource(R.string.forget_password),
          onClick = { /* TODO: Forgot password */ },
          variant = WsButtonVariant.Text
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = scheme.outlineVariant)
        Text(
          text = stringResource(R.string.or),
          style = MaterialTheme.typography.labelMedium,
          color = scheme.onSurfaceVariant
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = scheme.outlineVariant)
      }

      WsButton(
        text = stringResource(R.string.sign_in_with_finger),
        onClick = onFingerLogin,
        variant = if (isLockedOut) WsButtonVariant.Tonal else WsButtonVariant.Secondary,
        size = WsButtonSize.Large,
        leadingIcon = ImageVector.vectorResource(R.drawable.fingerprint_24px),
        fullWidth = true,
        loading = isLoadingFinger,
        enabled = !isLoadingFinger
      )

      AnimatedVisibility(visible = isLockedOut) {
        WsStatusBadge(
          text = stringResource(R.string.ui3_login_locked_badge, lockoutCountdown),
          tone = WsTone.Danger,
          dot = true
        )
      }
    }
  }
}
