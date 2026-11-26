package com.thanes.wardstock.ui.designsystem.components

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Visuals of a message: Material's [SnackbarVisuals] plus a [tone]. */
@Stable
class WsMessageVisuals(
  override val message: String,
  val tone: WsTone,
  override val actionLabel: String? = null,
  override val duration: SnackbarDuration = SnackbarDuration.Short,
) : SnackbarVisuals {
  override val withDismissAction: Boolean = false
}

/**
 * Entry point for showing short messages (replacement for `Toast`). Create it once per screen
 * with [rememberWsMessenger], pass it to [WsMessageHost] (or WsScaffold) and call [show] /
 * [success] / [error] / [warning] / [info] from anywhere: click handlers, ViewModel callbacks,
 * coroutines. Calls are non-suspending; messages queue and show one at a time.
 */
@Stable
class WsMessenger internal constructor(
  internal val hostState: SnackbarHostState,
  private val scope: CoroutineScope,
  private val contextProvider: () -> Context,
) {
  fun show(
    message: String,
    tone: WsTone = WsTone.Neutral,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
    onAction: (() -> Unit)? = null,
  ) {
    scope.launch {
      val result = hostState.showSnackbar(
        WsMessageVisuals(message, tone, actionLabel, duration)
      )
      if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
    }
  }

  /** Shows a string resource (resolved with the current, language-switched context). */
  fun show(
    @StringRes messageRes: Int,
    tone: WsTone = WsTone.Neutral,
    actionLabel: String? = null,
    duration: SnackbarDuration = SnackbarDuration.Short,
    onAction: (() -> Unit)? = null,
  ) = show(contextProvider().getString(messageRes), tone, actionLabel, duration, onAction)

  fun success(message: String) = show(message, WsTone.Success)
  fun error(message: String) = show(message, WsTone.Danger, duration = SnackbarDuration.Long)
  fun warning(message: String) = show(message, WsTone.Warning)
  fun info(message: String) = show(message, WsTone.Info)

  fun success(@StringRes messageRes: Int) = show(messageRes, WsTone.Success)
  fun error(@StringRes messageRes: Int) =
    show(messageRes, WsTone.Danger, duration = SnackbarDuration.Long)

  fun warning(@StringRes messageRes: Int) = show(messageRes, WsTone.Warning)
  fun info(@StringRes messageRes: Int) = show(messageRes, WsTone.Info)

  /** Removes the visible message, if any. */
  fun dismiss() = hostState.currentSnackbarData?.dismiss()
}

@Composable
fun rememberWsMessenger(): WsMessenger {
  val scope = rememberCoroutineScope()
  val context = rememberUpdatedState(LocalContext.current)
  val hostState = remember { SnackbarHostState() }
  return remember(scope, hostState) { WsMessenger(hostState, scope) { context.value } }
}

/**
 * Renders the messages of [messenger]. Put it as the LAST child of the screen's root Box,
 * aligned to the bottom center (WsScaffold does this for you):
 *
 * ```
 * Box(Modifier.fillMaxSize()) {
 *   Content()
 *   WsMessageHost(messenger, Modifier.align(Alignment.BottomCenter))
 * }
 * ```
 */
@Composable
fun WsMessageHost(
  messenger: WsMessenger,
  modifier: Modifier = Modifier,
) {
  SnackbarHost(
    hostState = messenger.hostState,
    modifier = modifier.padding(WsTheme.spacing.md)
  ) { data -> WsMessageContent(data) }
}

@Composable
private fun WsMessageContent(data: SnackbarData) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val tone = (data.visuals as? WsMessageVisuals)?.tone ?: WsTone.Neutral
  val neutral = tone == WsTone.Neutral
  val container = if (neutral) scheme.inverseSurface else colors.container(tone)
  val content = if (neutral) scheme.inverseOnSurface else colors.onContainer(tone)
  val actionLabel = data.visuals.actionLabel

  Surface(
    modifier = Modifier
      .widthIn(max = 640.dp)
      .clickable { data.dismiss() },
    shape = WsTheme.shapes.button,
    color = container,
    contentColor = content,
    shadowElevation = WsTheme.elevation.floating,
    border = if (neutral) null else BorderStroke(1.dp, colors.accent(tone).copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier
        .defaultMinSize(minHeight = WsTheme.spacing.touchLarge)
        .padding(horizontal = WsTheme.spacing.md, vertical = WsTheme.spacing.sm),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
    ) {
      Icon(
        imageVector = tone.defaultIcon() ?: Icons.Default.Info,
        contentDescription = null,
        modifier = Modifier.size(WsTheme.spacing.iconMd)
      )
      Text(
        text = data.visuals.message,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.weight(1f)
      )
      if (actionLabel != null) {
        WsButton(
          text = actionLabel,
          onClick = { data.performAction() },
          variant = WsButtonVariant.Text,
        )
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 600)
@Composable
private fun WsMessagePreview() {
  WsPreviewSurface {
    // The host itself needs a live state; preview the visual of each tone.
    listOf(
      WsTone.Success to "บันทึกข้อมูลเรียบร้อย",
      WsTone.Danger to "จ่ายยาไม่สำเร็จ กรุณาลองอีกครั้ง",
      WsTone.Warning to "ยาใกล้หมด เหลือ 3 เม็ด",
      WsTone.Info to "กำลังซิงค์ข้อมูล",
      WsTone.Neutral to "คัดลอกแล้ว",
    ).forEach { (tone, text) ->
      PreviewMessage(tone, text)
    }
  }
}

@Composable
private fun PreviewMessage(tone: WsTone, text: String) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val neutral = tone == WsTone.Neutral
  Surface(
    shape = WsTheme.shapes.button,
    color = if (neutral) scheme.inverseSurface else colors.container(tone),
    contentColor = if (neutral) scheme.inverseOnSurface else colors.onContainer(tone),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.padding(WsTheme.spacing.md)
    )
  }
}
