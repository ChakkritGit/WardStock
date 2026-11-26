package com.thanes.wardstock.ui.components.dispense

import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.data.repositories.ApiRepository
import com.thanes.wardstock.ui.theme.Colors
import com.thanes.wardstock.utils.parseErrorMessage
import com.thanes.wardstock.utils.parseExceptionMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates the "override" authentication dialog. The dialog itself is rendered by
 * [AuthDialogHost], which must be placed once in the activity's composition so that it
 * overlays every screen.
 */
object AuthDialogController {
  private val mutex = Mutex()
  private val _pending = MutableStateFlow<CompletableDeferred<Boolean>?>(null)

  /** The request currently waiting for the user, or null when no dialog should be shown. */
  val pending: StateFlow<CompletableDeferred<Boolean>?> = _pending.asStateFlow()

  /**
   * Shows the dialog and suspends until a higher-role user is verified (true) or the dialog
   * is dismissed (false). Concurrent requests are served one at a time.
   */
  suspend fun requestVerification(): Boolean = mutex.withLock {
    val request = CompletableDeferred<Boolean>()
    _pending.value = request
    try {
      request.await()
    } finally {
      _pending.value = null
    }
  }
}

@Composable
fun AuthDialogHost() {
  val request by AuthDialogController.pending.collectAsState()

  request?.let { current ->
    key(current) {
      AuthConfirmDialog(
        onConfirm = { username, password ->
          val verified = verifyUser(username, password)
          if (verified) {
            current.complete(true)
          }
          verified
        },
        onDismiss = { current.complete(false) }
      )
    }
  }
}

/** Kept for source compatibility; delegates to [AuthDialogController]. */
@Suppress("UNUSED_PARAMETER")
suspend fun showAuthDialogUntilVerified(context: Context): Boolean {
  return AuthDialogController.requestVerification()
}

@Composable
fun AuthConfirmDialog(
  onConfirm: suspend (String, String) -> Boolean,
  onDismiss: () -> Unit
) {
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isVerifying by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ยืนยันตัวตน") },
    text = {
      Column {
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Username") }
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Password") },
          visualTransformation = PasswordVisualTransformation()
        )
        errorMessage?.let {
          Spacer(Modifier.height(8.dp))
          Text(it, color = Colors.alert)
        }
      }
    },
    confirmButton = {
      TextButton(
        enabled = !isVerifying,
        onClick = {
          if (isVerifying) return@TextButton
          isVerifying = true
          scope.launch {
            try {
              val verified = onConfirm(username, password)
              if (!verified) {
                errorMessage = "ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง"
              }
            } finally {
              isVerifying = false
            }
          }
        }
      ) {
        Text("อนุญาต")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("ปิด")
      }
    }
  )
}

suspend fun verifyUser(username: String, password: String): Boolean {
  return try {
    val response = ApiRepository.veryUser(username, password)
    if (response.isSuccessful) {
      response.body()?.data == "OVERRIDDEN"
    } else {
      val errorJson = response.errorBody()?.string()
      Log.e("VerifyUser", "Error: ${parseErrorMessage(response.code(), errorJson)}")
      false
    }
  } catch (e: Exception) {
    Log.e("VerifyUser", "Error: ${parseExceptionMessage(e)}")
    false
  }
}
