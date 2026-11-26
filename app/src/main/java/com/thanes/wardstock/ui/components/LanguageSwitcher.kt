package com.thanes.wardstock.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.thanes.wardstock.data.models.LanguageModel
import com.thanes.wardstock.ui.designsystem.components.WsSegmentedTabs
import com.thanes.wardstock.utils.getLocalizedLanguageName

/** Language choice as a segmented control; the selected segment moves instantly. */
@Composable
fun LanguageSwitcher(
  currentLanguage: String,
  availableLanguages: List<LanguageModel>,
  onLanguageSelected: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current

  val labels = remember(availableLanguages, context) {
    availableLanguages.map { getLocalizedLanguageName(context, it.code) }
  }
  val selectedIndex = remember(currentLanguage, availableLanguages) {
    availableLanguages.indexOfFirst { it.code == currentLanguage }.coerceAtLeast(0)
  }

  WsSegmentedTabs(
    options = labels,
    selectedIndex = selectedIndex,
    onSelectedChange = { index ->
      val code = availableLanguages[index].code
      if (code != currentLanguage) {
        onLanguageSelected(code)
      }
    },
    modifier = modifier
  )
}
