package com.thanes.wardstock.screens.fvverify

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsAnimatedCounter
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock

/** What the scanner is doing right now, derived from the view-model state and its last log line. */
enum class ScanStatus { Idle, Waiting, FingerDown, Success, Failed, Locked }

/**
 * The view-model only exposes flags and Thai log lines, so the status chip is derived from them.
 * Order matters: a failure line wins over the generic "success" substring ("ไม่สำเร็จ").
 */
fun deriveScanStatus(
  isActive: Boolean,
  lastLog: String,
  isLockedOut: Boolean,
  completed: Boolean = false,
): ScanStatus {
  if (isLockedOut) return ScanStatus.Locked
  if (completed) return ScanStatus.Success
  val failed = lastLog.contains("ไม่สำเร็จ") || lastLog.contains("ล้มเหลว")
  return when {
    failed -> ScanStatus.Failed
    !isActive ->
      if (lastLog.contains("สำเร็จ") && !lastLog.contains("โหลดข้อมูล")) ScanStatus.Success
      else ScanStatus.Idle

    lastLog.contains("กำลังประมวลผล") -> ScanStatus.FingerDown
    else -> ScanStatus.Waiting
  }
}

private fun ScanStatus.tone(): WsTone = when (this) {
  ScanStatus.Idle -> WsTone.Neutral
  ScanStatus.Waiting, ScanStatus.FingerDown -> WsTone.Info
  ScanStatus.Success -> WsTone.Success
  ScanStatus.Failed, ScanStatus.Locked -> WsTone.Danger
}

private fun ScanStatus.pulsing(): Boolean =
  this == ScanStatus.Waiting || this == ScanStatus.FingerDown

@Composable
private fun ScanStatus.label(): String = stringResource(
  when (this) {
    ScanStatus.Idle -> R.string.ui3_fv_status_idle
    ScanStatus.Waiting -> R.string.ui3_fv_status_waiting
    ScanStatus.FingerDown -> R.string.ui3_fv_status_finger_down
    ScanStatus.Success -> R.string.ui3_fv_status_success
    ScanStatus.Failed -> R.string.ui3_fv_status_failed
    ScanStatus.Locked -> R.string.ui3_fv_status_locked
  }
)

/**
 * Central finger-vein scanner: live image frame with an animated ring while waiting for a finger
 * (static with reduced motion), a status chip, the latest log lines and optional step guidance.
 */
@Composable
fun FingerScannerCard(
  bitmap: Bitmap?,
  isActive: Boolean,
  lastLogMessage: String,
  isLockedOut: Boolean,
  lockoutCountdown: Int,
  modifier: Modifier = Modifier,
  completed: Boolean = false,
  title: String? = null,
  showGuidance: Boolean = false,
  recentLogs: List<String> = emptyList(),
) {
  val motion = WsTheme.motion
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val status = remember(isActive, lastLogMessage, isLockedOut, completed) {
    deriveScanStatus(isActive, lastLogMessage, isLockedOut, completed)
  }
  val accent by animateColorAsState(
    targetValue = if (status == ScanStatus.Idle) scheme.outline else colors.accent(status.tone()),
    animationSpec = motion.medium(),
    label = "scanAccent"
  )
  val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
  val scanDescription = stringResource(R.string.ui3_fv_scan_image)

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm)
  ) {
    if (title != null) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = scheme.onSurface,
        textAlign = TextAlign.Center
      )
    }

    // The outer box leaves room for the rings to expand outside the frame.
    Box(
      modifier = Modifier
        .widthIn(max = 340.dp)
        .fillMaxWidth()
        .aspectRatio(1f),
      contentAlignment = Alignment.Center
    ) {
      if (status.pulsing() && !motion.reduceMotion) {
        PulseRings(color = accent, modifier = Modifier.fillMaxSize())
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(WsTheme.spacing.lg)
          .clip(WsTheme.shapes.card)
          .background(scheme.inverseSurface)
          .border(WsTheme.elevation.outlineWidthSelected, accent, WsTheme.shapes.card)
          .semantics { contentDescription = scanDescription },
        contentAlignment = Alignment.Center
      ) {
        if (imageBitmap != null) {
          Image(
            bitmap = imageBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          Icon(
            imageVector = ImageVector.vectorResource(R.drawable.fingerprint_24px),
            contentDescription = null,
            tint = scheme.inverseOnSurface.copy(alpha = 0.5f),
            modifier = Modifier.size(WsTheme.spacing.xxl + WsTheme.spacing.lg)
          )
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = status == ScanStatus.Success,
          enter = fadeIn(motion.medium()) + scaleIn(motion.spring(), initialScale = 0.6f),
          exit = fadeOut(motion.short())
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(colors.successContainer.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = null,
              tint = colors.onSuccessContainer,
              modifier = Modifier.size(WsTheme.spacing.xxl + WsTheme.spacing.lg)
            )
          }
        }

        androidx.compose.animation.AnimatedVisibility(
          visible = isLockedOut,
          enter = fadeIn(motion.medium()),
          exit = fadeOut(motion.short())
        ) {
          LockedOverlay(countdown = lockoutCountdown)
        }
      }
    }

    AnimatedContent(
      targetState = status,
      transitionSpec = {
        (fadeIn(motion.medium()) + scaleIn(motion.medium(), initialScale = 0.9f))
          .togetherWith(fadeOut(motion.short()))
      },
      label = "scanStatus"
    ) { current ->
      WsStatusBadge(
        text = current.label(),
        tone = current.tone(),
        dot = current.pulsing(),
        icon = when (current) {
          ScanStatus.Success -> Icons.Default.Check
          ScanStatus.Failed -> Icons.Default.Close
          ScanStatus.Locked -> Icons.Default.Lock
          else -> null
        }
      )
    }

    FingerLogLines(
      latest = lastLogMessage,
      previous = recentLogs,
      modifier = Modifier.padding(horizontal = WsTheme.spacing.md)
    )

    if (showGuidance) {
      FingerGuidanceSteps(status = status)
    }
  }
}

@Composable
private fun PulseRings(color: Color, modifier: Modifier = Modifier) {
  val motion = WsTheme.motion
  val shape = WsTheme.shapes.card
  val inset = WsTheme.spacing.lg
  val transition = rememberInfiniteTransition(label = "scanPulse")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = motion.durationLong * 4, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "scanPulsePhase"
  )

  // The rings are drawn around the frame (which is inset by the same amount they grow).
  Box(
    modifier = modifier.drawBehind {
      val insetPx = inset.toPx()
      val frame = Size(size.width - insetPx * 2, size.height - insetPx * 2)
      val outline = shape.createOutline(frame, layoutDirection, this)
      val pivot = Offset(frame.width / 2f, frame.height / 2f)
      listOf(phase, (phase + 0.5f) % 1f).forEach { p ->
        translate(insetPx, insetPx) {
          scale(scale = 1f + (insetPx * 2f / frame.width) * p, pivot = pivot) {
            drawOutline(
              outline = outline,
              color = color.copy(alpha = (1f - p) * 0.45f),
              style = Stroke(width = 3.dp.toPx())
            )
          }
        }
      }
    }
  )
}

@Composable
private fun LockedOverlay(countdown: Int) {
  val colors = WsTheme.colors
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.8f)),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Icon(
      imageVector = Icons.Default.Lock,
      contentDescription = null,
      tint = colors.dangerContainer,
      modifier = Modifier.size(WsTheme.spacing.iconXl)
    )
    Text(
      text = stringResource(R.string.ui3_fv_locked),
      style = MaterialTheme.typography.titleLarge,
      color = colors.dangerContainer
    )
    WsAnimatedCounter(
      count = countdown,
      style = WsTheme.typography.numeralLarge,
      color = colors.dangerContainer
    )
  }
}

/** Latest message (animated) plus up to two older lines, fading out. */
@Composable
fun FingerLogLines(
  latest: String,
  previous: List<String>,
  modifier: Modifier = Modifier,
) {
  val motion = WsTheme.motion
  val scheme = MaterialTheme.colorScheme
  Column(
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize(motion.medium()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xxs)
  ) {
    AnimatedContent(
      targetState = latest,
      transitionSpec = {
        (fadeIn(motion.medium()) + slideInVertically(motion.medium()) { it / 3 })
          .togetherWith(fadeOut(motion.short()))
      },
      label = "scanLatestLog"
    ) { message ->
      Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = scheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
      )
    }
    previous.forEachIndexed { index, message ->
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.alpha(if (index == 0) 0.7f else 0.45f)
      )
    }
  }
}

/** Place finger, lift, place again: the enrollment gesture, highlighted from the live status. */
@Composable
fun FingerGuidanceSteps(status: ScanStatus, modifier: Modifier = Modifier) {
  val labels = listOf(
    stringResource(R.string.ui3_fv_step_place),
    stringResource(R.string.ui3_fv_step_lift),
    stringResource(R.string.ui3_fv_step_again),
  )
  val current = when (status) {
    ScanStatus.Waiting -> 0
    ScanStatus.FingerDown -> 1
    else -> -1
  }
  val allDone = status == ScanStatus.Success
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
  ) {
    labels.forEachIndexed { index, label ->
      GuidanceStep(
        number = index + 1,
        label = label,
        highlighted = index == current,
        done = allDone,
        modifier = Modifier.weight(1f)
      )
    }
  }
}

@Composable
private fun GuidanceStep(
  number: Int,
  label: String,
  highlighted: Boolean,
  done: Boolean,
  modifier: Modifier = Modifier,
) {
  val motion = WsTheme.motion
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val container by animateColorAsState(
    targetValue = when {
      done -> colors.successContainer
      highlighted -> colors.infoContainer
      else -> scheme.surfaceVariant
    },
    animationSpec = motion.medium(),
    label = "stepContainer"
  )
  val content = when {
    done -> colors.onSuccessContainer
    highlighted -> colors.onInfoContainer
    else -> scheme.onSurfaceVariant
  }
  Row(
    modifier = modifier
      .background(container, WsTheme.shapes.small)
      .padding(horizontal = WsTheme.spacing.sm, vertical = WsTheme.spacing.xs),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
  ) {
    Box(
      modifier = Modifier
        .size(WsTheme.spacing.iconMd)
        .background(content.copy(alpha = 0.15f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      if (done) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = null,
          tint = content,
          modifier = Modifier.size(WsTheme.spacing.iconSm - WsTheme.spacing.xxs)
        )
      } else {
        Text(text = number.toString(), style = MaterialTheme.typography.labelMedium, color = content)
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = content,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis
    )
  }
}

/** Scrolling list of every log line (newest first), used by the diagnostic panel. */
@Composable
fun FingerLogList(logs: List<String>, modifier: Modifier = Modifier) {
  val listState = rememberLazyListState()
  val scheme = MaterialTheme.colorScheme

  LaunchedEffect(logs.size) {
    if (logs.isNotEmpty()) listState.animateScrollToItem(0)
  }

  LazyColumn(
    state = listState,
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
  ) {
    // Newest entries are inserted at index 0, so position from the end is the stable identity.
    itemsIndexed(logs, key = { index, _ -> logs.size - index }) { index, log ->
      Row(
        modifier = Modifier.animateItem(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        Box(
          modifier = Modifier
            .padding(top = WsTheme.spacing.xs)
            .size(WsTheme.spacing.xs)
            .background(if (index == 0) WsTheme.colors.action else scheme.outline, CircleShape)
        )
        Text(
          text = log,
          style = MaterialTheme.typography.bodyMedium,
          color = if (index == 0) scheme.onSurface else scheme.onSurfaceVariant
        )
      }
    }
  }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 640)
@Composable
private fun FingerScannerCardPreview() {
  WsPreviewSurface {
    FingerScannerCard(
      bitmap = null,
      isActive = true,
      lastLogMessage = "กรุณาวางนิ้วเพื่อยืนยันตัวตน",
      isLockedOut = false,
      lockoutCountdown = 0,
      title = "ยืนยันตัวตนด้วยลายนิ้วมือ",
      showGuidance = true,
      recentLogs = listOf("ระบบพร้อมใช้งาน")
    )
  }
}

/** Older log lines shown under the latest one (cheap: only recomputed when the log changes). */
@Composable
fun rememberRecentLogs(logs: List<String>, count: Int = 2): List<String> {
  val recent by remember(logs, count) { derivedStateOf { logs.drop(1).take(count) } }
  return recent
}
