package com.thanes.wardstock.screens.setting

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size

import com.thanes.wardstock.R
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsListItem
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone

/** Settings entry that opens another screen: leading icon, title, chevron. */
@Composable
internal fun SettingsNavRow(
  title: String,
  @DrawableRes iconRes: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  WsListItem(
    title = title,
    modifier = modifier,
    leading = {
      WsAvatar(icon = ImageVector.vectorResource(iconRes), tone = WsTone.Info)
    },
    trailing = {
      Icon(
        imageVector = ImageVector.vectorResource(R.drawable.chevron_right_24px),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(WsTheme.spacing.iconLg)
      )
    },
    onClick = onClick
  )
}
