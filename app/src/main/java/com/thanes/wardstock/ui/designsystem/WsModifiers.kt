package com.thanes.wardstock.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import com.thanes.wardstock.ui.theme.LocalWsColors
import com.thanes.wardstock.ui.theme.WsMotion
import com.thanes.wardstock.ui.theme.WsMotionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Press feedback: scales the element to [pressedScale] (default 0.97) with a spring while a
 * press is active on [interactionSource]. Does nothing visible when system animations are off.
 *
 * ```
 * val source = remember { MutableInteractionSource() }
 * Box(Modifier.pressScale(source).clickable(interactionSource = source, indication = null) { })
 * ```
 * Apply it BEFORE `clickable` so the ripple scales with the content. Components such as
 * WsCard, WsButton and WsListItem already do this; use this modifier only for custom tiles.
 */
fun Modifier.pressScale(
  interactionSource: InteractionSource,
  pressedScale: Float = WsMotion.PressedScale,
): Modifier = this.then(PressScaleElement(interactionSource, pressedScale))

private data class PressScaleElement(
  val interactionSource: InteractionSource,
  val pressedScale: Float,
) : ModifierNodeElement<PressScaleNode>() {
  override fun create() = PressScaleNode(interactionSource, pressedScale)

  override fun update(node: PressScaleNode) {
    node.update(interactionSource, pressedScale)
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "pressScale"
    properties["pressedScale"] = pressedScale
  }
}

private class PressScaleNode(
  private var interactionSource: InteractionSource,
  private var pressedScale: Float,
) : Modifier.Node(), LayoutModifierNode {
  private val scale = Animatable(1f)
  private var observeJob: Job? = null

  override fun onAttach() {
    observe()
  }

  fun update(newSource: InteractionSource, newPressedScale: Float) {
    pressedScale = newPressedScale
    if (newSource != interactionSource) {
      interactionSource = newSource
      observeJob?.cancel()
      observe()
    }
  }

  private fun observe() {
    observeJob = coroutineScope.launch {
      val presses = mutableListOf<PressInteraction.Press>()
      interactionSource.interactions.collect { interaction ->
        when (interaction) {
          is PressInteraction.Press -> presses.add(interaction)
          is PressInteraction.Release -> presses.remove(interaction.press)
          is PressInteraction.Cancel -> presses.remove(interaction.press)
          else -> return@collect
        }
        val target = if (presses.isEmpty()) 1f else pressedScale
        launch {
          if (WsMotionState.reduceMotion) {
            scale.snapTo(target)
          } else {
            scale.animateTo(
              target,
              spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMedium)
            )
          }
        }
      }
    }
  }

  override fun MeasureScope.measure(
    measurable: Measurable,
    constraints: Constraints,
  ): MeasureResult {
    val placeable = measurable.measure(constraints)
    return layout(placeable.width, placeable.height) {
      placeable.placeWithLayer(0, 0) {
        val s = scale.value
        scaleX = s
        scaleY = s
      }
    }
  }
}

/**
 * Skeleton placeholder: fills the bounds with the skeleton color and sweeps a highlight over
 * it. Static (no sweep) when system animations are disabled. Use through WsSkeletonBox /
 * WsLoadingSkeleton rather than on content.
 */
fun Modifier.shimmer(shape: Shape = RectangleShape): Modifier = this.then(ShimmerElement(shape))

private data class ShimmerElement(val shape: Shape) : ModifierNodeElement<ShimmerNode>() {
  override fun create() = ShimmerNode(shape)

  override fun update(node: ShimmerNode) {
    node.shape = shape
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "shimmer"
  }
}

private class ShimmerNode(var shape: Shape) :
  Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
  private val progress = Animatable(0f)

  override fun onAttach() {
    if (WsMotionState.reduceMotion) return
    coroutineScope.launch {
      progress.animateTo(
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 1400, easing = LinearEasing),
          repeatMode = RepeatMode.Restart
        )
      )
    }
  }

  override fun ContentDrawScope.draw() {
    val colors = currentValueOf(LocalWsColors)
    val outline = shape.createOutline(size, layoutDirection, this)
    fillOutline(outline, SolidColor(colors.skeletonBase))
    if (!WsMotionState.reduceMotion) {
      val width = size.width
      val start = -width + progress.value * 2f * width
      fillOutline(
        outline,
        Brush.linearGradient(
          colors = listOf(Color.Transparent, colors.skeletonHighlight, Color.Transparent),
          start = Offset(start, 0f),
          end = Offset(start + width, 0f)
        )
      )
    }
    drawContent()
  }
}

private fun DrawScope.fillOutline(outline: Outline, brush: Brush) {
  when (outline) {
    is Outline.Rectangle -> drawRect(brush, outline.rect.topLeft, outline.rect.size)
    is Outline.Rounded -> drawPath(Path().apply { addRoundRect(outline.roundRect) }, brush)
    is Outline.Generic -> drawPath(outline.path, brush)
  }
}
