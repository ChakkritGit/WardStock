package com.thanes.wardstock.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.thanes.wardstock.R

val anuphanFamily = FontFamily(
  Font(R.font.anuphan_light, FontWeight.Light),
  Font(R.font.anuphan_regular, FontWeight.Normal),
  Font(R.font.anuphan_medium, FontWeight.Medium),
  Font(R.font.anuphan_bold, FontWeight.Bold)
)

val ibmpiexsansthailooped = FontFamily(
  Font(R.font.ibmpiexsansthailooped_light, FontWeight.Light),
  Font(R.font.ibmpiexsansthailooped_regular, FontWeight.Normal),
  Font(R.font.ibmpiexsansthailooped_medium, FontWeight.Medium),
  Font(R.font.ibmpiexsansthailooped_bold, FontWeight.Bold)
)

/** Anuphan (with SemiBold): display, headline, title and numerals. */
val WsDisplayFamily = FontFamily(
  Font(R.font.anuphan_light, FontWeight.Light),
  Font(R.font.anuphan_regular, FontWeight.Normal),
  Font(R.font.anuphan_medium, FontWeight.Medium),
  Font(R.font.anuphan_semi_bold, FontWeight.SemiBold),
  Font(R.font.anuphan_bold, FontWeight.Bold)
)

/** IBM Plex Sans Thai Looped (with SemiBold): body and label. */
val WsTextFamily = FontFamily(
  Font(R.font.ibmpiexsansthailooped_light, FontWeight.Light),
  Font(R.font.ibmpiexsansthailooped_regular, FontWeight.Normal),
  Font(R.font.ibmpiexsansthailooped_medium, FontWeight.Medium),
  Font(R.font.ibmpiexsansthailooped_semibold, FontWeight.SemiBold),
  Font(R.font.ibmpiexsansthailooped_bold, FontWeight.Bold)
)

/**
 * Thai stacks vowels and tone marks above and below the baseline, so lines must be taller than
 * Latin ones (>= 1.45x for body) and glyphs must not be trimmed. Letter spacing stays 0 because
 * positive tracking detaches Thai combining marks.
 */
private val ThaiLineHeight = LineHeightStyle(
  alignment = LineHeightStyle.Alignment.Center,
  trim = LineHeightStyle.Trim.None
)

private fun wsStyle(
  family: FontFamily,
  weight: FontWeight,
  size: Int,
  lineHeight: Int,
): TextStyle = TextStyle(
  fontFamily = family,
  fontWeight = weight,
  fontSize = size.sp,
  lineHeight = lineHeight.sp,
  letterSpacing = 0.sp,
  lineHeightStyle = ThaiLineHeight,
  platformStyle = PlatformTextStyle(includeFontPadding = false)
)

/** Material typography, all 15 styles. */
val Typography = Typography(
  displayLarge = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 56, 76),
  displayMedium = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 44, 62),
  displaySmall = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 36, 52),

  headlineLarge = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 32, 46),
  headlineMedium = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 28, 40),
  headlineSmall = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 24, 34),

  titleLarge = wsStyle(WsDisplayFamily, FontWeight.SemiBold, 22, 32),
  titleMedium = wsStyle(WsDisplayFamily, FontWeight.Medium, 20, 30),
  titleSmall = wsStyle(WsDisplayFamily, FontWeight.Medium, 18, 27),

  bodyLarge = wsStyle(WsTextFamily, FontWeight.Normal, 18, 28),
  bodyMedium = wsStyle(WsTextFamily, FontWeight.Normal, 16, 25),
  bodySmall = wsStyle(WsTextFamily, FontWeight.Normal, 14, 22),

  labelLarge = wsStyle(WsTextFamily, FontWeight.Medium, 18, 27),
  labelMedium = wsStyle(WsTextFamily, FontWeight.Medium, 14, 22),
  labelSmall = wsStyle(WsTextFamily, FontWeight.Medium, 12, 19),
)

/**
 * Large numerals (quantities, counters, clocks). Anuphan Bold with tabular figures so digits do
 * not jitter while they animate.
 */
@Immutable
class WsTypography(
  val numeralXL: TextStyle = numeral(64, 80),
  val numeralLarge: TextStyle = numeral(44, 56),
  val numeralMedium: TextStyle = numeral(32, 44),
  val numeralSmall: TextStyle = numeral(22, 32),
) {
  companion object {
    private fun numeral(size: Int, lineHeight: Int): TextStyle =
      wsStyle(WsDisplayFamily, FontWeight.Bold, size, lineHeight)
        .copy(fontFeatureSettings = "tnum")
  }
}

val LocalWsTypography = staticCompositionLocalOf { WsTypography() }

