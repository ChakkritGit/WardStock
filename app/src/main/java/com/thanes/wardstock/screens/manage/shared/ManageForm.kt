package com.thanes.wardstock.screens.manage.shared

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thanes.wardstock.R
import com.thanes.wardstock.ui.designsystem.components.WsButton
import com.thanes.wardstock.ui.designsystem.components.WsButtonSize
import com.thanes.wardstock.ui.designsystem.components.WsButtonVariant
import com.thanes.wardstock.ui.designsystem.components.WsCard
import com.thanes.wardstock.ui.designsystem.components.WsDialog
import com.thanes.wardstock.ui.designsystem.components.WsDialogAction
import com.thanes.wardstock.ui.designsystem.components.WsDropdownField
import com.thanes.wardstock.ui.designsystem.components.WsTextField
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Readable form column width on wide kiosk screens. */
private val FormMaxWidth = 960.dp

/**
 * Scrollable form body with a sticky bottom bar that holds the single primary save action.
 * [padding] is the inset the surrounding scaffold gives.
 */
@Composable
fun ManageFormLayout(
  padding: PaddingValues,
  saveLabel: String,
  saving: Boolean,
  onSave: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Column(
    modifier = modifier
      .padding(padding)
      .fillMaxSize()
  ) {
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = FormMaxWidth)
          .fillMaxWidth()
          .padding(
            horizontal = WsTheme.spacing.screenHorizontal,
            vertical = WsTheme.spacing.md
          ),
        verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.md),
        content = content
      )
    }

    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = WsTheme.elevation.raised,
      modifier = Modifier.fillMaxWidth()
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = WsTheme.spacing.screenHorizontal,
            vertical = WsTheme.spacing.sm
          ),
        contentAlignment = Alignment.Center
      ) {
        WsButton(
          text = saveLabel,
          onClick = onSave,
          size = WsButtonSize.Large,
          leadingIcon = Icons.Default.Check,
          loading = saving,
          modifier = Modifier
            .widthIn(max = FormMaxWidth - WsTheme.spacing.screenHorizontal * 2)
            .fillMaxWidth()
        )
      }
    }
  }
}

/** Titled card grouping related fields. */
@Composable
fun ManageFormSection(
  title: String,
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  WsCard(modifier = modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      color = WsTheme.colors.brand,
      modifier = Modifier.padding(bottom = WsTheme.spacing.sm)
    )
    Column(
      verticalArrangement = Arrangement.spacedBy(WsTheme.spacing.sm),
      content = content
    )
  }
}

/** Integer input clamped to 0..[maxValue]; anything non numeric becomes 0. */
@Composable
fun ManageNumberField(
  value: Int,
  onValueChange: (Int) -> Unit,
  label: String,
  icon: ImageVector,
  maxValue: Int,
  modifier: Modifier = Modifier,
  errorText: String? = null,
) {
  WsTextField(
    value = value.toString(),
    onValueChange = {
      val parsed = it.toIntOrNull()
      onValueChange(
        when {
          parsed == null -> 0
          parsed <= 0 -> 0
          parsed > maxValue -> maxValue
          else -> parsed
        }
      )
    },
    label = label,
    leadingIcon = icon,
    errorText = errorText,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    modifier = modifier.fillMaxWidth()
  )
}

/** Read-only date field that opens the platform date picker when tapped. */
@Composable
fun ManageDateField(
  label: String,
  date: LocalDate,
  onDateSelected: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val formatter = remember { DateTimeFormatter.ofPattern("dd-MM-yyyy") }
  val text = remember(date) { date.format(formatter) }
  val calendarIcon = ImageVector.vectorResource(R.drawable.calendar_month_24px)

  Box(modifier = modifier.fillMaxWidth()) {
    WsTextField(
      value = text,
      onValueChange = {},
      label = label,
      leadingIcon = calendarIcon,
      readOnly = true,
      modifier = Modifier.fillMaxWidth()
    )
    Box(
      modifier = Modifier
        .matchParentSize()
        .clip(WsTheme.shapes.field)
        .clickable(role = Role.Button) {
          DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
              onDateSelected(LocalDate.of(year, month + 1, dayOfMonth))
            },
            date.year,
            date.monthValue - 1,
            date.dayOfMonth
          ).show()
        }
    )
  }
}

/** Active / inactive selector shared by the drug and inventory forms. */
@Composable
fun ManageActiveField(
  active: Boolean,
  onChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeLabel = stringResource(R.string.active_true)
  val inactiveLabel = stringResource(R.string.active_false)
  WsDropdownField(
    selected = active,
    options = listOf(true, false),
    onSelected = onChange,
    optionLabel = { if (it) activeLabel else inactiveLabel },
    label = stringResource(R.string.active_status),
    leadingIcon = ImageVector.vectorResource(R.drawable.mode_standby_24px),
    modifier = modifier.fillMaxWidth()
  )
}

/** Irreversible-action card with the delete button, placed at the end of an edit form. */
@Composable
fun ManageDangerZone(
  deleteLabel: String,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  WsCard(
    modifier = modifier.fillMaxWidth(),
    containerColor = WsTheme.colors.dangerContainer
  ) {
    Text(
      text = stringResource(R.string.ui2_danger_zone),
      style = MaterialTheme.typography.bodyMedium,
      color = WsTheme.colors.onDangerContainer,
      modifier = Modifier.padding(bottom = WsTheme.spacing.sm)
    )
    WsButton(
      text = deleteLabel,
      onClick = onDelete,
      variant = WsButtonVariant.Danger,
      leadingIcon = Icons.Default.Delete,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

/** Confirmation dialog for deleting the record being edited. */
@Composable
fun ManageDeleteDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  WsDialog(
    onDismissRequest = onDismiss,
    title = stringResource(R.string.delete_user),
    body = stringResource(R.string.confirm_delete_desc_drug),
    tone = WsTone.Danger,
    primaryAction = WsDialogAction(
      label = stringResource(R.string.delete),
      onClick = onConfirm
    ),
    secondaryAction = WsDialogAction(
      label = stringResource(R.string.cancel),
      onClick = onDismiss
    )
  )
}
