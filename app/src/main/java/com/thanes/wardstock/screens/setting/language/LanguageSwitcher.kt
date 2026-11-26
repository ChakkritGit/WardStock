package com.thanes.wardstock.screens.setting.language

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thanes.wardstock.R
import com.thanes.wardstock.data.language.LanguageManager
import com.thanes.wardstock.data.models.LanguageModel
import com.thanes.wardstock.data.store.languageDataStore
import com.thanes.wardstock.ui.components.LanguageSwitcher
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun LanguageSwitcher(context: Context) {
  val scope = rememberCoroutineScope()
  val availableLangs = remember { listOf(LanguageModel("en"), LanguageModel("th")) }

  val langFlow = remember(context) {
    context.languageDataStore.data.map { prefs ->
      prefs[stringPreferencesKey("selected_language")] ?: "en"
    }
  }

  val currentLang by langFlow.collectAsState(initial = "en")

  WsCard(
    modifier = Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(WsTheme.spacing.md)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.md)
      ) {
        WsAvatar(
          icon = ImageVector.vectorResource(R.drawable.language_24px),
          tone = WsTone.Info
        )
        Column {
          Text(
            text = stringResource(R.string.change_language),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = stringResource(R.string.ui4_settings_language_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      LanguageSwitcher(
        currentLanguage = currentLang,
        availableLanguages = availableLangs,
        onLanguageSelected = { newLang ->
          scope.launch {
            LanguageManager.getInstance().changeLanguage(context, newLang)
          }
        }
      )
    }
  }
}
