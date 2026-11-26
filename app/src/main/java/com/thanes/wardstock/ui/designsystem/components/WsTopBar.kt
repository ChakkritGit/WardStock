package com.thanes.wardstock.ui.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.theme.WsTheme

enum class WsTopBarVariant {
  /** White bar with a hairline bottom border. Default for inner screens. */
  Surface,

  /** Navy gradient bar with white content and rounded bottom corners. */
  Brand,

  /** Taller navy-to-blue gradient bar for the Home screen. */
  Hero,
}

/**
 * Screen header: optional back button, title, optional subtitle and trailing [actions].
 * Place [WsIconButton]s (Standard variant) in [actions]; they inherit the bar's content color.
 * Set [onBack] only on screens that can go back.
 */
@Composable
fun WsTopBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  variant: WsTopBarVariant = WsTopBarVariant.Surface,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val colors = WsTheme.colors
  val scheme = MaterialTheme.colorScheme
  val onGradient = variant != WsTopBarVariant.Surface
  val contentColor = if (onGradient) colors.onBrand else scheme.onSurface
  val subtitleColor = if (onGradient) colors.onBrand.copy(alpha = 0.85f)
  else scheme.onSurfaceVariant
  val outlineColor = scheme.outlineVariant
  val bottomShape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)

  val background = when (variant) {
    WsTopBarVariant.Surface -> modifier
      .background(scheme.surface)
      .drawBehind {
        drawLine(
          color = outlineColor,
          start = Offset(0f, size.height - 0.5f),
          end = Offset(size.width, size.height - 0.5f),
          strokeWidth = 1.dp.toPx()
        )
      }

    WsTopBarVariant.Brand -> modifier.background(colors.headerGradient, bottomShape)
    WsTopBarVariant.Hero -> modifier.background(colors.heroGradient, bottomShape)
  }

  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Row(
      modifier = background
        .fillMaxWidth()
        .defaultMinSize(minHeight = if (variant == WsTopBarVariant.Hero) 104.dp else 72.dp)
        .padding(horizontal = WsTheme.spacing.sm, vertical = WsTheme.spacing.xs),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
    ) {
      if (onBack != null) {
        WsIconButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = stringResource(R.string.ws_back),
          onClick = onBack
        )
      } else {
        // Keep the title aligned with the content gutter when there is no back button.
        Spacer(modifier = Modifier.width(WsTheme.spacing.xs))
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = if (variant == WsTopBarVariant.Hero) MaterialTheme.typography.headlineMedium
          else MaterialTheme.typography.titleLarge,
          color = contentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.semantics { heading() }
        )
        if (subtitle != null) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
      actions()
    }
  }
}

@Preview(showBackground = true, widthDp = 600)
@Composable
private fun WsTopBarPreview() {
  WsPreviewSurface {
    WsTopBar(
      title = "จัดการยา",
      subtitle = "ค้นหาและแก้ไขรายการยา",
      onBack = {},
      actions = { WsIconButton(Icons.Default.Settings, "ตั้งค่า", onClick = {}) }
    )
    WsTopBar(
      title = "ตู้ยาหอผู้ป่วยใน 3",
      subtitle = "สวัสดี คุณสมชาย",
      variant = WsTopBarVariant.Brand,
      onBack = {},
      actions = { WsIconButton(Icons.Default.Settings, "ตั้งค่า", onClick = {}) }
    )
    WsTopBar(
      title = "ตู้จ่ายยาอัตโนมัติ",
      variant = WsTopBarVariant.Hero,
      actions = { WsIconButton(Icons.Default.Settings, "ตั้งค่า", onClick = {}) }
    )
  }
}
