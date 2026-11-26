package com.thanes.wardstock.screens.manage.user

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thanes.wardstock.ui.designsystem.components.WsMessenger
import com.thanes.wardstock.ui.theme.WsTone

/**
 * One-shot message handed from a form screen to the list screen it returns to.
 *
 * A form pops itself right after a successful save, so a message shown there would vanish
 * with the screen. The form posts it here and the list screen shows it with [ShowManageFlash].
 */
object ManageFlash {
  internal var pending by mutableStateOf<Pair<String, WsTone>?>(null)
    private set

  fun post(text: String, tone: WsTone = WsTone.Success) {
    pending = text to tone
  }

  internal fun consume() {
    pending = null
  }
}

/** Shows (once) the message posted with [ManageFlash.post], using the screen's [messenger]. */
@Composable
fun ShowManageFlash(messenger: WsMessenger) {
  val flash = ManageFlash.pending
  LaunchedEffect(flash) {
    if (flash != null) {
      messenger.show(flash.first, flash.second)
      ManageFlash.consume()
    }
  }
}
