package com.thanes.wardstock.ui.components.dispense

import com.thanes.wardstock.ui.designsystem.LocalizedDialog
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.thanes.wardstock.R
import com.thanes.wardstock.services.machine.Dispense
import com.thanes.wardstock.services.machine.DispenseProgress
import com.thanes.wardstock.services.machine.DispenseStep
import com.thanes.wardstock.ui.components.system.HideSystemControll
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.designsystem.components.WsStep
import com.thanes.wardstock.ui.designsystem.components.WsStepOrientation
import com.thanes.wardstock.ui.designsystem.components.WsStepProgress
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

private val IdleStep = MutableStateFlow(DispenseStep.READY)
private val IdleProgress = MutableStateFlow(DispenseProgress.IDLE)

/**
 * Blocking overlay shown while the machine dispenses. It follows the real machine: the grouped
 * [DispenseStage]s advance with [Dispense.step] and the counter with [Dispense.itemProgress].
 *
 * Add it to the composition while a dispense runs and remove it afterwards. To report a failure
 * keep it composed and pass [failed] = true: the stage that was running turns red, [failureMessage]
 * is shown and [onAcknowledge] is called from the single close button.
 */
@Composable
fun DispensingOverlay(
  service: Dispense?,
  simulated: Boolean,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  expectedQuantity: Int = 0,
  failed: Boolean = false,
  failureMessage: String? = null,
  onAcknowledge: () -> Unit = {},
) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val activity = LocalActivity.current

  // A new dialog window can bring the system bars back on a kiosk.
  LaunchedEffect(Unit) {
    delay(20)
    activity?.let { HideSystemControll.manageSystemBars(it, true) }
  }

  val step by (service?.step ?: IdleStep).collectAsState()
  val progress by (service?.itemProgress ?: IdleProgress).collectAsState()
  val stage = step.toStage()

  var peak by remember { mutableStateOf<DispenseStage?>(null) }
  LaunchedEffect(stage) {
    val seen = stage
    if (seen != null && seen.ordinal > (peak?.ordinal ?: -1)) peak = seen
  }
  var lastProgress by remember { mutableStateOf(DispenseProgress.IDLE) }
  LaunchedEffect(progress) {
    if (progress.quantity > 0) lastProgress = progress
  }

  val shownStage = if (failed) peak else stage
  val quantity = maxOf(progress.quantity, lastProgress.quantity, expectedQuantity)
  val itemsDone = if (progress.quantity > 0) progress.itemsDone else lastProgress.itemsDone
  val fraction by animateFloatAsState(
    targetValue = if (quantity > 0) (itemsDone.toFloat() / quantity).coerceIn(0f, 1f) else 0f,
    animationSpec = motion.medium(),
    label = "dispenseFraction"
  )

  val labels = DispenseStage.entries.map { stringResource(it.labelRes) }
  val detail = if (quantity > 0) "$itemsDone/$quantity" else null
  val states = remember(shownStage, failed) { dispenseStageStates(shownStage, failed) }
  val steps = labels.mapIndexed { index, label ->
    WsStep(
      label = label,
      state = states[index],
      detail = if (index == DispenseStage.Dispensing.ordinal) detail else null
    )
  }

  val tone = when {
    failed -> WsTone.Danger
    stage == DispenseStage.Done -> WsTone.Success
    else -> WsTone.Info
  }
  val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

  LocalizedDialog(
    onDismissRequest = {},
    properties = DialogProperties(
      dismissOnBackPress = false,
      dismissOnClickOutside = false,
      usePlatformDefaultWidth = false
    )
  ) {
    AnimatedVisibility(
      visibleState = visibleState,
      enter = fadeIn(motion.short()) + scaleIn(
        animationSpec = motion.medium(),
        initialScale = 0.94f,
        transformOrigin = TransformOrigin.Center
      ),
    ) {
      Surface(
        modifier = modifier
          .padding(WsTheme.spacing.lg)
          .widthIn(max = 800.dp)
          .fillMaxWidth(),
        shape = WsTheme.shapes.dialog,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = WsTheme.elevation.overlay,
      ) {
        Column(
          modifier = Modifier.padding(WsTheme.spacing.lg),
          verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
          ) {
            Box(
              modifier = Modifier
                .size(64.dp)
                .background(colors.container(tone), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              AnimatedContent(
                targetState = tone,
                transitionSpec = { fadeIn(motion.short()) togetherWith fadeOut(motion.short()) },
                label = "dispenseHeaderIcon"
              ) { target ->
                when (target) {
                  WsTone.Danger -> Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = colors.onContainer(target),
                    modifier = Modifier.size(WsTheme.spacing.iconLg)
                  )

                  WsTone.Success -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.onContainer(target),
                    modifier = Modifier.size(WsTheme.spacing.iconLg)
                  )

                  else -> CircularProgressIndicator(
                    color = colors.action,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(WsTheme.spacing.iconLg)
                  )
                }
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(
                  if (failed) R.string.ui1_dispense_failed_title else R.string.dispensing
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = if (failed) colors.dangerText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (subtitle != null) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            if (simulated) {
              WsStatusBadge(
                text = stringResource(R.string.ui1_simulator),
                tone = WsTone.Warning,
                dot = true
              )
            }
          }

          if (quantity > 0) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
            ) {
              Row(verticalAlignment = Alignment.Bottom) {
                WsAnimatedCounter(
                  count = itemsDone,
                  style = WsTheme.typography.numeralXL,
                  color = if (failed) colors.dangerText else colors.brand
                )
                Text(
                  text = " / $quantity",
                  style = WsTheme.typography.numeralLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
              LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(10.dp)
                  .clip(CircleShape),
                color = if (failed) colors.danger else colors.action,
                trackColor = if (failed) colors.dangerContainer else colors.infoContainer,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
              )
            }
          }

          WsStepProgress(
            steps = steps,
            orientation = WsStepOrientation.Horizontal,
            modifier = Modifier.padding(vertical = WsTheme.spacing.xs)
          )

          AnimatedContent(
            targetState = failed,
            transitionSpec = { fadeIn(motion.short()) togetherWith fadeOut(motion.short()) },
            label = "dispenseMessage"
          ) { isFailed ->
            Text(
              text = if (isFailed) failureMessage.orEmpty()
              else stringResource(R.string.dispensing_please_wait),
              style = MaterialTheme.typography.bodyLarge,
              color = if (isFailed) colors.dangerText else MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center
            )
          }

          if (failed) {
            WsButton(
              text = stringResource(R.string.close),
              onClick = onAcknowledge,
              size = WsButtonSize.Large,
              fullWidth = true
            )
          }
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 800)
@Composable
private fun DispensingOverlayContentPreview() {
  WsPreviewSurface {
    // Dialog windows are not rendered by the preview renderer; show the step list only.
    val states = dispenseStageStates(DispenseStage.Dispensing)
    WsStepProgress(
      steps = DispenseStage.entries.mapIndexed { index, stage ->
        WsStep(
          label = stage.name,
          state = states[index],
          detail = if (stage == DispenseStage.Dispensing) "2/5" else null
        )
      },
      orientation = WsStepOrientation.Horizontal
    )
    Text("กำลังจ่ายยา", style = MaterialTheme.typography.titleLarge)
  }
}
