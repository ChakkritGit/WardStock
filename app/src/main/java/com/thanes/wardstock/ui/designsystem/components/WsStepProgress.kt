package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

enum class WsStepState { Pending, Current, Done, Error }

/**
 * One step of a [WsStepProgress].
 *
 * @param detail small text under the label, e.g. "2/5" while dispensing.
 * @param progress 0f..1f; when set on a Current step a bar shows below the label.
 */
data class WsStep(
  val label: String,
  val state: WsStepState,
  val detail: String? = null,
  val progress: Float? = null,
)

enum class WsStepOrientation { Vertical, Horizontal }

private val IndicatorSize = 40.dp
private val ConnectorWidth = 4.dp

/**
 * Stepper that shows labelled steps with Pending / Current / Done / Error states. States
 * animate (indicator color, connector fill, progress bar). Drive it from a list you rebuild on
 * every state change, e.g. for the dispensing sequence: lock, door, lift, dispensing n/qty,
 * lift down, door close, done.
 *
 * Connector between step i and i+1 fills when step i is Done. Each step is announced to
 * accessibility services as "label, state".
 */
@Composable
fun WsStepProgress(
  steps: List<WsStep>,
  modifier: Modifier = Modifier,
  orientation: WsStepOrientation = WsStepOrientation.Vertical,
) {
  when (orientation) {
    WsStepOrientation.Vertical -> Column(modifier = modifier) {
      steps.forEachIndexed { index, step ->
        VerticalStepRow(step, index, isLast = index == steps.lastIndex)
      }
    }

    WsStepOrientation.Horizontal -> Row(modifier = modifier.fillMaxWidth()) {
      steps.forEachIndexed { index, step ->
        HorizontalStep(
          step = step,
          index = index,
          previousDone = steps.getOrNull(index - 1)?.state == WsStepState.Done,
          hasPrevious = index > 0,
          hasNext = index < steps.lastIndex,
          modifier = Modifier.weight(1f)
        )
      }
    }
  }
}

@Composable
private fun stateDescription(step: WsStep): String {
  val state = stringResource(
    when (step.state) {
      WsStepState.Pending -> R.string.ws_step_pending
      WsStepState.Current -> R.string.ws_step_current
      WsStepState.Done -> R.string.ws_step_done
      WsStepState.Error -> R.string.ws_step_error
    }
  )
  return buildString {
    append(step.label)
    if (step.detail != null) append(", ").append(step.detail)
    append(", ").append(state)
  }
}

@Composable
private fun VerticalStepRow(step: WsStep, index: Int, isLast: Boolean) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val description = stateDescription(step)
  val connectorFill by animateFloatAsState(
    targetValue = if (step.state == WsStepState.Done) 1f else 0f,
    animationSpec = motion.long(),
    label = "wsStepConnector"
  )
  val labelColor by animateColorAsState(
    targetValue = when (step.state) {
      WsStepState.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
      WsStepState.Current -> MaterialTheme.colorScheme.onSurface
      WsStepState.Done -> MaterialTheme.colorScheme.onSurface
      WsStepState.Error -> colors.dangerText
    },
    animationSpec = motion.short(),
    label = "wsStepLabel"
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min)
      .semantics(mergeDescendants = true) { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      StepIndicator(step.state, index)
      if (!isLast) {
        Box(
          modifier = Modifier
            .weight(1f)
            .width(ConnectorWidth)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant)
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .fillMaxHeight(connectorFill)
              .background(colors.success)
          )
        }
      }
    }
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(bottom = if (isLast) 0.dp else WsTheme.spacing.md),
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
    ) {
      Box(modifier = Modifier.height(IndicatorSize), contentAlignment = Alignment.CenterStart) {
        Text(
          text = step.label,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = if (step.state == WsStepState.Current) FontWeight.SemiBold
            else FontWeight.Medium
          ),
          color = labelColor
        )
      }
      if (step.detail != null) {
        Text(
          text = step.detail,
          style = MaterialTheme.typography.bodyMedium,
          color = if (step.state == WsStepState.Error) colors.dangerText
          else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      if (step.state == WsStepState.Current && step.progress != null) {
        val animated by animateFloatAsState(
          targetValue = step.progress.coerceIn(0f, 1f),
          animationSpec = motion.medium(),
          label = "wsStepBar"
        )
        LinearProgressIndicator(
          progress = { animated },
          modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .padding(top = WsTheme.spacing.xxs)
            .clip(CircleShape),
          color = colors.action,
          trackColor = colors.infoContainer,
          strokeCap = StrokeCap.Round,
          gapSize = 0.dp,
          drawStopIndicator = {}
        )
      }
    }
  }
}

@Composable
private fun HorizontalStep(
  step: WsStep,
  index: Int,
  previousDone: Boolean,
  hasPrevious: Boolean,
  hasNext: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val description = stateDescription(step)
  val leftColor by animateColorAsState(
    targetValue = if (previousDone) colors.success else MaterialTheme.colorScheme.outlineVariant,
    animationSpec = motion.long(),
    label = "wsStepLeft"
  )
  val rightColor = MaterialTheme.colorScheme.outlineVariant
  val labelColor by animateColorAsState(
    targetValue = when (step.state) {
      WsStepState.Pending -> MaterialTheme.colorScheme.onSurfaceVariant
      WsStepState.Error -> colors.dangerText
      else -> MaterialTheme.colorScheme.onSurface
    },
    animationSpec = motion.short(),
    label = "wsStepLabelH"
  )
  val rightFilled = step.state == WsStepState.Done

  Column(
    modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .weight(1f)
          .height(ConnectorWidth)
          .background(if (hasPrevious) leftColor else Color.Transparent)
      )
      StepIndicator(step.state, index)
      Box(
        modifier = Modifier
          .weight(1f)
          .height(ConnectorWidth)
          .background(
            if (!hasNext) Color.Transparent
            else if (rightFilled) colors.success else rightColor
          )
      )
    }
    Text(
      text = step.label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = if (step.state == WsStepState.Current) FontWeight.SemiBold
        else FontWeight.Medium
      ),
      color = labelColor,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = WsTheme.spacing.xxs)
    )
    if (step.detail != null) {
      Text(
        text = step.detail,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
    }
  }
}

/** Circle that shows step number, spinner, check or cross; fill color animates between states. */
@Composable
private fun StepIndicator(state: WsStepState, index: Int) {
  val colors = WsTheme.colors
  val motion = WsTheme.motion
  val scheme = MaterialTheme.colorScheme
  val fill by animateColorAsState(
    targetValue = when (state) {
      WsStepState.Pending -> scheme.surface
      WsStepState.Current -> colors.infoContainer
      WsStepState.Done -> colors.success
      WsStepState.Error -> colors.danger
    },
    animationSpec = motion.medium(),
    label = "wsStepFill"
  )
  val borderColor by animateColorAsState(
    targetValue = when (state) {
      WsStepState.Pending -> scheme.outline
      WsStepState.Current -> colors.action
      WsStepState.Done -> colors.success
      WsStepState.Error -> colors.danger
    },
    animationSpec = motion.medium(),
    label = "wsStepBorder"
  )

  Surface(
    shape = CircleShape,
    color = fill,
    border = BorderStroke(2.dp, borderColor),
    modifier = Modifier.size(IndicatorSize)
  ) {
    Box(contentAlignment = Alignment.Center) {
      Crossfade(
        targetState = state,
        animationSpec = motion.short(),
        label = "wsStepIcon"
      ) { target ->
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(IndicatorSize)) {
          when (target) {
            WsStepState.Pending -> Text(
              text = (index + 1).toString(),
              style = MaterialTheme.typography.labelLarge,
              color = scheme.onSurfaceVariant
            )

            WsStepState.Current -> {
              if (motion.reduceMotion) {
                CircularProgressIndicator(
                  progress = { 0.3f },
                  modifier = Modifier.size(24.dp),
                  color = colors.action,
                  trackColor = Color.Transparent,
                  strokeWidth = 3.dp
                )
              } else {
                CircularProgressIndicator(
                  modifier = Modifier.size(24.dp),
                  color = colors.action,
                  strokeWidth = 3.dp
                )
              }
            }

            WsStepState.Done -> Icon(
              Icons.Default.Check, null, tint = colors.onSuccess, modifier = Modifier.size(24.dp)
            )

            WsStepState.Error -> Icon(
              Icons.Default.Close, null, tint = colors.onDanger, modifier = Modifier.size(24.dp)
            )
          }
        }
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420)
@Composable
private fun WsStepProgressVerticalPreview() {
  WsPreviewSurface {
    WsStepProgress(
      steps = listOf(
        WsStep("ปลดล็อกตู้", WsStepState.Done),
        WsStep("เปิดประตู", WsStepState.Done),
        WsStep("ยกถาดขึ้น", WsStepState.Done),
        WsStep("กำลังจ่ายยา", WsStepState.Current, detail = "2/5", progress = 0.4f),
        WsStep("ลดถาดลง", WsStepState.Pending),
        WsStep("ปิดประตู", WsStepState.Pending),
        WsStep("เสร็จสิ้น", WsStepState.Pending),
      )
    )
  }
}

@Preview(showBackground = true, widthDp = 700)
@Composable
private fun WsStepProgressHorizontalPreview() {
  WsPreviewSurface {
    WsStepProgress(
      orientation = WsStepOrientation.Horizontal,
      steps = listOf(
        WsStep("ปลดล็อก", WsStepState.Done),
        WsStep("เปิดประตู", WsStepState.Done),
        WsStep("จ่ายยา", WsStepState.Error, detail = "ติดขัด"),
        WsStep("ปิดประตู", WsStepState.Pending),
        WsStep("เสร็จสิ้น", WsStepState.Pending),
      )
    )
  }
}
