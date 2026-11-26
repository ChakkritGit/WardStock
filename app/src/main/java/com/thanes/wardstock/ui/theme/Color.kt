package com.thanes.wardstock.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Legacy palette used by screens that have not been migrated to the design system yet.
 *
 * New code must read colors from `MaterialTheme.colorScheme` or `WsTheme.colors` instead.
 */
@Deprecated("Use MaterialTheme.colorScheme / WsTheme.colors tokens")
object Colors {
  val BluePrimary = Color(0xFF1A3D7C)     // สีหลัก (จากโลโก้)
  val BlueSecondary = Color(0xFF234B91)   // สีรองเข้มกว่าเล็กน้อย
  val BlueTertiary = Color(0xFF82A5D7)    // สีอ่อนสำหรับพื้นหลังหรือปุ่ม

  val BlueSky = Color(0xFF0069DE)   // สีรองเข้มกว่าเล็กน้อย

  val BlueGrey140 = Color(0xFFF1F8FF)      // สีเทาน้ำเงินอ่อน (สำหรับพื้นหลังหรือ surface)
  val BlueGrey120 = Color(0xFFEDF5FF)      // สีเทาน้ำเงินอ่อน (สำหรับพื้นหลังหรือ surface)
  val BlueGrey100 = Color(0xFFE6F0FF)      // สีเทาน้ำเงินอ่อน (สำหรับพื้นหลังหรือ surface)
  val BlueGrey80 = Color(0xFFC7D5EC)      // สีเทาน้ำเงินอ่อน (สำหรับพื้นหลังหรือ surface)
  val BlueGrey40 = Color(0xFF8E9FB0)      // สีเทาน้ำเงินเข้ม

  val Warning = Color(0xFFFF9011)
  val WarningText = Color(0xFF4F2700)

  val alert = Color(0xFFF44336)
  val alertBackground = Color(0xFFFFBFB9)

  val black = Color(0xFF000000)
  val blackGrey = Color(0xFF2B2D30)
  val grey = Color(0xFF575757)
  val white = Color(0xFFFFFFFF)

  val success = Color(0xFF4FC086)
}

/**
 * Raw "Clinical Calm" palette. Internal on purpose: screens and components must go through
 * [androidx.compose.material3.MaterialTheme.colorScheme] or [WsTheme.colors].
 *
 * Every text/background pair used by the theme was checked for WCAG AA (>= 4.5:1).
 */
internal object WsPalette {
  // Brand
  val Navy = Color(0xFF1A3D7C)            // hospital logo
  val NavyDeep = Color(0xFF12295A)
  val NavyLight = Color(0xFF2556A8)
  val Action = Color(0xFF0069DE)          // primary actions, focus
  val ActionPressed = Color(0xFF0057B8)

  // Surfaces
  val Background = Color(0xFFF3F6FB)
  val Surface = Color(0xFFFFFFFF)
  val SurfaceLow = Color(0xFFF8FAFD)
  val SurfaceContainer = Color(0xFFF1F5FA)
  val SurfaceHigh = Color(0xFFE8EEF7)
  val SurfaceHighest = Color(0xFFDFE7F3)
  val SurfaceDim = Color(0xFFDDE3EC)

  // Text and lines
  val OnSurface = Color(0xFF0F1B2D)        // 15.9:1 on Background
  val OnSurfaceVariant = Color(0xFF4A5A70) // 6.5:1 on Background
  val Outline = Color(0xFF7C8BA1)          // 3.2:1 (non-text, input borders)
  val OutlineVariant = Color(0xFFD5DDEA)   // decorative dividers / card borders

  // Primary container (navy tint)
  val PrimaryContainer = Color(0xFFDCE7FA)
  val OnPrimaryContainer = Color(0xFF0A2E66)
  val InversePrimary = Color(0xFFA9C4F2)

  // Action (vivid blue) container = info container
  val ActionContainer = Color(0xFFDCEBFF)
  val OnActionContainer = Color(0xFF0A3F80)

  // Tertiary
  val Tertiary = Color(0xFF3C6AA8)
  val TertiaryContainer = Color(0xFFE3EBF8)

  // Semantic
  val Success = Color(0xFF148450)          // white on it 4.7:1
  val SuccessContainer = Color(0xFFDDF4E8)
  val OnSuccessContainer = Color(0xFF0B4A2D)

  val Warning = Color(0xFFE8890C)          // amber, use dark text on it (6.5:1)
  val OnWarning = Color(0xFF2B1700)
  val WarningContainer = Color(0xFFFFEBCF)
  val OnWarningContainer = Color(0xFF5C3200)

  val Danger = Color(0xFFD93A2F)           // white on it 4.6:1
  val DangerContainer = Color(0xFFFDE2DF)
  val OnDangerContainer = Color(0xFF7A1510)

  // Text-safe variants (>= 4.5:1 on white and on Background)
  val SuccessText = Color(0xFF16784B)
  val WarningText = Color(0xFF9A5500)
  val DangerText = Color(0xFFC62F25)

  val Neutral = Color(0xFF5B6B82)
  val NeutralContainer = Color(0xFFE8EEF7)
  val OnNeutralContainer = Color(0xFF33435A)

  val DisabledContainer = Color(0xFFE4E9F1)
  val OnDisabled = Color(0xFF7D8AA0)

  val InverseSurface = Color(0xFF1E2A3C)
  val InverseOnSurface = Color(0xFFEEF2F8)

  val White = Color(0xFFFFFFFF)
}
