package com.thanes.wardstock.screens.setting.dispense

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.thanes.wardstock.App
import com.thanes.wardstock.R
import com.thanes.wardstock.navigation.LiftTabs
import com.thanes.wardstock.navigation.Routes
import com.thanes.wardstock.screens.setting.SettingsNavRow
import com.thanes.wardstock.services.machine.Dispense
import com.thanes.wardstock.services.machine.DispenseStep
import com.thanes.wardstock.services.machine.MachineProtocol
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsErrorState
import com.thanes.wardstock.ui.designsystem.components.WsQuantityStepper
import com.thanes.wardstock.ui.designsystem.components.WsScaffold
import com.thanes.wardstock.ui.designsystem.components.WsSegmentedTabs
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.designsystem.components.WsTopBar
import com.thanes.wardstock.ui.designsystem.pressScale
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Settings entry that opens the dispense test tool (SUPER users only, see SettingScreen). */
@Composable
fun DispenseTestToolList(navController: NavHostController) {
  SettingsNavRow(
    title = stringResource(R.string.dispense_test_tool),
    iconRes = R.drawable.handyman_24px,
    onClick = { navController.navigate(Routes.DispenseTestTool.route) }
  )
}

// ---------------------------------------------------------------------------------------------
// Command log
// ---------------------------------------------------------------------------------------------

private enum class EntryKind { Sent, Ok, Error }

@Stable
private class ConsoleEntry(
  val id: Long,
  val time: String,
  val channel: String,
  val text: String,
  val kind: EntryKind
)

/** UI-only record of what the technician sent and what came back. Mutated on the main thread. */
@Stable
private class ConsoleLog {
  val entries = mutableStateListOf<ConsoleEntry>()
  private var nextId = 0L
  private val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)

  fun add(channel: String, text: String, kind: EntryKind) {
    entries.add(ConsoleEntry(nextId++, formatter.format(Date()), channel, text, kind))
    if (entries.size > MAX_ENTRIES) entries.removeAt(0)
  }

  fun clear() = entries.clear()

  private companion object {
    const val MAX_ENTRIES = 200
  }
}

private fun describeResult(result: Any?): Pair<String, EntryKind> = when (result) {
  null -> "no reply" to EntryKind.Error
  is Boolean -> if (result) "ok" to EntryKind.Ok else "failed" to EntryKind.Error
  is ByteArray -> {
    val hex = result.take(24).joinToString(" ") { "%02X".format(it) }
    val suffix = if (result.size > 24) " ..." else ""
    "reply ${result.size} bytes: $hex$suffix" to EntryKind.Ok
  }

  is Map<*, *> -> result.entries.joinToString(", ") { "${it.key}=${it.value}" } to EntryKind.Ok
  else -> result.toString() to EntryKind.Ok
}

private suspend fun sendStty2(app: App, log: ConsoleLog, command: String) {
  if (command.isEmpty()) return
  log.add(CHANNEL_S2, command, EntryKind.Sent)

  app.dispenseService?.let { dispenseService ->
    val continueReturn = withContext(Dispatchers.IO) {
      try {
        dispenseService.sendTestModuleStty2(command)
      } catch (e: Exception) {
        Log.e("Dispense", "Error during dispensing: ${e.message}")
        false
      }
    }
    Log.d("Dispense", "continue: $continueReturn")
    val (text, kind) = describeResult(continueReturn)
    log.add(CHANNEL_S2, text, kind)
  } ?: run {
    Log.e("Dispense", "Dispense service is not available")
    log.add(CHANNEL_S2, "service unavailable", EntryKind.Error)
  }
}

private suspend fun sendStty1(app: App, log: ConsoleLog, position: Int) {
  log.add(CHANNEL_S1, "spring test slot $position", EntryKind.Sent)

  app.dispenseService?.let { dispenseService ->
    val continueReturn = withContext(Dispatchers.IO) {
      try {
        dispenseService.sendTestModuleStty1(position)
      } catch (e: Exception) {
        Log.e("Dispense", "Error during dispensing: ${e.message}")
        false
      }
    }
    Log.d("Dispense", "continue: $continueReturn")
    val (text, kind) = describeResult(continueReturn)
    log.add(CHANNEL_S1, text, kind)
  } ?: run {
    Log.e("Dispense", "Dispense service is not available")
    log.add(CHANNEL_S1, "service unavailable", EntryKind.Error)
  }
}

private const val CHANNEL_S1 = "S1"
private const val CHANNEL_S2 = "S2"

// ---------------------------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------------------------

/** Shown only when the dispense service runs against the debug simulator, not a real machine. */
@Composable
private fun SimulatorBanner() {
  Text(
    text = "SIMULATOR — ไม่ได้ต่อเครื่องจริง",
    color = WsTheme.colors.onDanger,
    style = MaterialTheme.typography.titleSmall,
    textAlign = TextAlign.Center,
    modifier = Modifier
      .fillMaxWidth()
      .background(WsTheme.colors.danger)
      .padding(vertical = WsTheme.spacing.xs)
  )
}

@Composable
fun DispenseTestTool(navController: NavHostController, context: Context) {
  val app = context.applicationContext as App
  var canClick by remember { mutableStateOf(true) }
  val log = remember { ConsoleLog() }

  WsScaffold(
    topBar = {
      Column {
        WsTopBar(
          title = stringResource(R.string.dispense_test_tool),
          onBack = {
            if (canClick) {
              canClick = false
              navController.popBackStack()
            }
          }
        )
        if (app.isSimulatedMachine) SimulatorBanner()
      }
    }
  ) { innerPadding ->
    Box(modifier = Modifier.padding(innerPadding)) {
      val dispenseService = app.dispenseService
      if (dispenseService != null) {
        if (dispenseService.getConnectPort()) {
          Console(app, dispenseService, context, log)
        } else {
          WsErrorState(title = "Serial port not ready!")
        }
      } else {
        WsErrorState(title = "Serial port not ready!", message = "(Service unavailable)")
        Log.e("Dispense", "Dispense service is not available")
      }
    }
  }
}

@Composable
private fun Console(app: App, service: Dispense, context: Context, log: ConsoleLog) {
  val spacing = WsTheme.spacing

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    if (maxWidth >= 900.dp && maxWidth > maxHeight) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = spacing.md, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md)
      ) {
        Column(
          modifier = Modifier
            .weight(1.5f)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
          StatusStrip(service)
          VmcCard(app, context, log)
          RackCard(app, log)
        }
        LogPanel(log, Modifier.weight(1f).fillMaxHeight())
      }
    } else {
      // Portrait kiosk: controls scroll, the log stays docked at the bottom so replies stay visible.
      val logHeight = (maxHeight * 0.3f).coerceIn(240.dp, 480.dp)
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = spacing.md, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
      ) {
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
          StatusStrip(service)
          VmcCard(app, context, log)
          RackCard(app, log)
        }
        LogPanel(log, Modifier.fillMaxWidth().height(logHeight))
      }
    }
  }
}

@Composable
private fun StatusStrip(service: Dispense) {
  val step by service.step.collectAsState()
  val motion = WsTheme.motion

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    WsStatusBadge(
      text = stringResource(R.string.ui4_console_connected),
      tone = WsTone.Success,
      dot = true
    )
    Text(
      text = stringResource(R.string.ui4_console_step),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    AnimatedContent(
      targetState = step,
      transitionSpec = {
        fadeIn(motion.short()) togetherWith fadeOut(motion.short())
      },
      label = "dispenseStep"
    ) { current ->
      WsStatusBadge(
        text = current.name,
        tone = when (current) {
          DispenseStep.READY -> WsTone.Neutral
          DispenseStep.DONE -> WsTone.Success
          else -> WsTone.Info
        }
      )
    }
  }
}

@Composable
private fun CardTitle(title: String, overline: String? = null) {
  Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = WsTheme.colors.brand
    )
    if (overline != null) {
      Text(
        text = overline,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
private fun GroupLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant
  )
}

// ---------------------------------------------------------------------------------------------
// VMC (ttyS1)
// ---------------------------------------------------------------------------------------------

@Composable
private fun VmcCard(app: App, context: Context, log: ConsoleLog) {
  val scope = rememberCoroutineScope()
  var selectedSlot by remember { mutableIntStateOf(1) }
  var qty by remember { mutableIntStateOf(1) }
  var springBusy by remember { mutableStateOf(false) }
  var openAlertDialog by remember { mutableStateOf(false) }
  var isDispenseServiceReady by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    while (!app.isInitialized) {
      delay(100)
    }
    isDispenseServiceReady = true
  }

  LaunchedEffect(openAlertDialog) {
    if (openAlertDialog) {
      delay(20)
      (context as? Activity)?.let { activity ->
        HideSystemControll.manageSystemBars(activity, true)
      }
    }
  }

  fun runSpringTest(position: Int) {
    if (springBusy) return

    scope.launch {
      springBusy = true
      try {
        sendStty1(app, log, position)
      } finally {
        springBusy = false
      }
    }
  }

  fun runDispenseTest(position: Int, quantity: Int) {
    scope.launch {
      app.dispenseService?.let { dispenseService ->
        openAlertDialog = true
        log.add(CHANNEL_S1, "dispense slot $position x$quantity", EntryKind.Sent)

        val continueReturn = withContext(Dispatchers.IO) {
          try {
            dispenseService.sendToMachine(
              dispenseQty = quantity,
              position = position
            )
          } catch (e: Exception) {
            Log.e("Dispense", "Error during dispensing: ${e.message}")
            false
          }
        }

        Log.d("Dispense", "continue: $continueReturn")
        val (text, kind) = describeResult(continueReturn)
        log.add(CHANNEL_S1, text, kind)
        openAlertDialog = false
      } ?: run {
        Log.e("Dispense", "Dispense service is not available")
      }
    }
  }

  WsCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
      CardTitle(
        title = stringResource(R.string.ui4_console_vmc),
        overline = stringResource(R.string.dispense_test_tool_position)
      )

      GroupLabel("${stringResource(R.string.selected_position)} $selectedSlot")
      SlotPicker(
        selected = selectedSlot,
        onSelect = {
          qty = 1
          selectedSlot = it
        }
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
      ) {
        WsButton(
          text = stringResource(R.string.test_spring),
          onClick = { runSpringTest(selectedSlot) },
          modifier = Modifier.weight(1f),
          variant = WsButtonVariant.Secondary,
          loading = springBusy,
          fullWidth = true
        )
      }

      GroupLabel(stringResource(R.string.quantity))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
      ) {
        WsQuantityStepper(
          value = qty,
          onValueChange = { qty = it },
          min = 1,
          max = 10
        )
        WsButton(
          text = if (isDispenseServiceReady) stringResource(R.string.ui4_console_dispense_test)
          else stringResource(R.string.connecting_system_dispense),
          onClick = { runDispenseTest(selectedSlot, qty) },
          modifier = Modifier.weight(1f),
          enabled = isDispenseServiceReady && !openAlertDialog,
          fullWidth = true
        )
      }
      if (!isDispenseServiceReady) {
        Text(
          text = stringResource(R.string.please_wait),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }

  if (openAlertDialog) {
    WsDialog(
      onDismissRequest = {},
      title = stringResource(R.string.dispensing),
      body = stringResource(R.string.dispensing_please_wait),
      tone = WsTone.Info,
      primaryAction = WsDialogAction(
        label = stringResource(R.string.dispensing),
        onClick = {},
        enabled = false,
        loading = true
      ),
      dismissOnOutsideClick = false
    )
  }
}

/** 1..60 slot grid; 10 columns when there is room. */
@Composable
private fun SlotPicker(selected: Int, onSelect: (Int) -> Unit) {
  BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
    val columns = when {
      maxWidth >= 560.dp -> 10
      maxWidth >= 420.dp -> 6
      else -> 5
    }
    val rows = remember(columns) { (1..60).chunked(columns) }

    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
      rows.forEach { rowNumbers ->
        Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
          rowNumbers.forEach { number ->
            SlotCell(
              number = number,
              selected = number == selected,
              onClick = { onSelect(number) },
              modifier = Modifier.weight(1f)
            )
          }
          repeat(columns - rowNumbers.size) { Spacer(Modifier.weight(1f)) }
        }
      }
    }
  }
}

@Composable
private fun SlotCell(
  number: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = WsTheme.colors
  val interactionSource = remember { MutableInteractionSource() }
  val container by animateColorAsState(
    targetValue = if (selected) colors.action else MaterialTheme.colorScheme.surfaceVariant,
    animationSpec = WsTheme.motion.short(),
    label = "slotCell"
  )

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .pressScale(interactionSource)
      .clip(WsTheme.shapes.small)
      .background(container)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = null,
        role = Role.RadioButton,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = number.toString(),
      style = MaterialTheme.typography.titleSmall,
      color = if (selected) colors.onAction else MaterialTheme.colorScheme.onSurface
    )
  }
}

// ---------------------------------------------------------------------------------------------
// Rack board (ttyS2)
// ---------------------------------------------------------------------------------------------

private val Floors = listOf(
  6 to "# 1 1 1 1400 1403",
  5 to "# 1 1 1 1210 1213",
  4 to "# 1 1 1 1010 1013",
  3 to "# 1 1 1 790 793",
  2 to "# 1 1 1 580 583",
  1 to "# 1 1 1 360 363"
)

private const val CMD_RETURN_HOME = "# 1 1 1 -1 2"

@Composable
private fun RackCard(app: App, log: ConsoleLog) {
  val scope = rememberCoroutineScope()
  val send: (String) -> Unit = { command -> scope.launch { sendStty2(app, log, command) } }

  var selectedTab by rememberSaveable { mutableIntStateOf(LiftTabs.Static.ordinal) }
  val tabLabels = LiftTabs.entries.map { stringResource(it.labelRes) }
  val motion = WsTheme.motion

  WsCard(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
      CardTitle(
        title = stringResource(R.string.ui4_console_rack),
        overline = stringResource(R.string.ui4_console_rack_door)
      )

      Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
        ) {
          GroupLabel(stringResource(R.string.test_rack))
          WsButton(
            text = stringResource(R.string.Lock_rack),
            onClick = { send("# 1 1 3 1 6") },
            variant = WsButtonVariant.Tonal,
            fullWidth = true
          )
          WsButton(
            text = stringResource(R.string.unlock_rack),
            onClick = { send("# 1 1 3 0 5") },
            variant = WsButtonVariant.Secondary,
            fullWidth = true
          )
        }
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
        ) {
          GroupLabel(stringResource(R.string.test_door))
          WsButton(
            text = stringResource(R.string.door_open),
            onClick = { send("# 1 1 5 10 17") },
            variant = WsButtonVariant.Tonal,
            fullWidth = true
          )
          WsButton(
            text = stringResource(R.string.door_close),
            onClick = { send("# 1 1 6 10 18") },
            variant = WsButtonVariant.Secondary,
            fullWidth = true
          )
        }
      }

      GroupLabel(stringResource(R.string.test_lift))
      WsSegmentedTabs(
        options = tabLabels,
        selectedIndex = selectedTab,
        onSelectedChange = { selectedTab = it }
      )

      AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
          fadeIn(motion.medium()) togetherWith fadeOut(motion.short())
        },
        label = "liftTab"
      ) { tab ->
        if (tab == LiftTabs.Static.ordinal) {
          LiftStatic(send)
        } else {
          LiftPosition(send)
        }
      }
    }
  }
}

@Composable
private fun LiftStatic(send: (String) -> Unit) {
  val floorLabel = stringResource(R.string.floor)

  Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
    Floors.chunked(3).forEach { rowFloors ->
      Row(horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)) {
        rowFloors.forEach { (floor, command) ->
          WsButton(
            text = "$floorLabel $floor",
            onClick = { send(command) },
            modifier = Modifier.weight(1f),
            variant = WsButtonVariant.Tonal,
            fullWidth = true
          )
        }
      }
    }
    WsButton(
      text = stringResource(R.string.return_home),
      onClick = { send(CMD_RETURN_HOME) },
      variant = WsButtonVariant.Secondary,
      fullWidth = true
    )
  }
}

@Composable
private fun LiftPosition(send: (String) -> Unit) {
  var liftPosition by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm),
      verticalAlignment = Alignment.Top
    ) {
      WsTextField(
        value = liftPosition,
        onValueChange = { newValue ->
          if (newValue.isEmpty()) {
            liftPosition = ""
          } else if (newValue == "-") {
            liftPosition = "-"
          } else {
            val filteredText = newValue.filterIndexed { index, char ->
              char.isDigit() || (index == 0 && char == '-')
            }

            val number = filteredText.toIntOrNull()

            liftPosition = number?.coerceIn(-1, 1400)?.toString() ?: ""
          }
        },
        modifier = Modifier.weight(1f),
        label = stringResource(R.string.location_value),
        keyboardOptions = KeyboardOptions.Default.copy(
          imeAction = ImeAction.Next,
          keyboardType = KeyboardType.Number
        ),
        keyboardActions = KeyboardActions(
          onDone = {
            // Checksum is numeric (1+1+1+floor); the old "${liftPosition + 3}" concatenated strings.
            liftPosition.toIntOrNull()?.let { floor ->
              send(MachineProtocol.liftToFloorCommand(floor))
            }
          })
      )
      WsButton(
        text = stringResource(R.string.sent),
        onClick = {
          liftPosition.toIntOrNull()?.let { floor ->
            send(MachineProtocol.liftToFloorCommand(floor))
          }
        },
        modifier = Modifier.padding(top = WsTheme.spacing.xxs)
      )
    }
    WsButton(
      text = stringResource(R.string.return_home),
      onClick = { send(CMD_RETURN_HOME) },
      variant = WsButtonVariant.Secondary,
      fullWidth = true
    )
  }
}

// ---------------------------------------------------------------------------------------------
// Log panel
// ---------------------------------------------------------------------------------------------

@Composable
private fun LogPanel(log: ConsoleLog, modifier: Modifier = Modifier) {
  val entries = log.entries
  val listState = rememberLazyListState()
  val reduceMotion = WsTheme.motion.reduceMotion
  val lastId = entries.lastOrNull()?.id

  LaunchedEffect(entries.size) {
    if (entries.isNotEmpty()) {
      if (reduceMotion) listState.scrollToItem(entries.lastIndex)
      else listState.animateScrollToItem(entries.lastIndex)
    }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface, WsTheme.shapes.card)
      .border(
        WsTheme.elevation.outlineWidth,
        MaterialTheme.colorScheme.outlineVariant,
        WsTheme.shapes.card
      )
      .padding(WsTheme.spacing.md),
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        CardTitle(stringResource(R.string.ui4_console_log))
        WsButton(
          text = stringResource(R.string.ui4_console_clear),
          onClick = { log.clear() },
          variant = WsButtonVariant.Tonal,
          size = WsButtonSize.Medium,
          enabled = entries.isNotEmpty()
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f, fill = true)
          .clip(WsTheme.shapes.small)
          .background(MaterialTheme.colorScheme.inverseSurface)
      ) {
        if (entries.isEmpty()) {
          Text(
            text = stringResource(R.string.ui4_console_log_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier
              .align(Alignment.Center)
              .padding(WsTheme.spacing.md)
          )
        } else {
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(WsTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
          ) {
            items(items = entries, key = { it.id }) { entry ->
              LogLine(entry, isNewest = entry.id == lastId, modifier = Modifier.animateItem())
            }
          }
        }
      }
  }
}

@Composable
private fun LogLine(entry: ConsoleEntry, isNewest: Boolean, modifier: Modifier = Modifier) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val (background, content) = when (entry.kind) {
    EntryKind.Ok -> colors.successContainer to colors.onSuccessContainer
    EntryKind.Error -> colors.dangerContainer to colors.onDangerContainer
    EntryKind.Sent ->
      (if (isNewest) scheme.inverseOnSurface.copy(alpha = 0.16f) else Color.Transparent) to
        scheme.inverseOnSurface
  }
  val marker = when (entry.kind) {
    EntryKind.Sent -> ">"
    EntryKind.Ok -> "<"
    EntryKind.Error -> "!"
  }

  Text(
    text = "${entry.time} ${entry.channel} $marker ${entry.text}",
    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
    color = content,
    modifier = modifier
      .fillMaxWidth()
      .clip(WsTheme.shapes.small)
      .background(background)
      .padding(horizontal = WsTheme.spacing.xs, vertical = WsTheme.spacing.xxs)
  )
}
