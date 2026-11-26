package com.thanes.wardstock.ui.components.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.thanes.wardstock.R
import com.thanes.wardstock.data.models.UserModel
import com.thanes.wardstock.data.models.UserRole
import com.thanes.wardstock.ui.designsystem.WsPreviewSurface
import com.thanes.wardstock.ui.designsystem.components.WsAvatar
import com.thanes.wardstock.ui.designsystem.components.WsListItem
import com.thanes.wardstock.ui.designsystem.components.WsStatusBadge
import com.thanes.wardstock.ui.theme.WsTheme
import com.thanes.wardstock.ui.theme.WsTone
import com.thanes.wardstock.utils.ImageUrl

private fun UserRole?.tone(): WsTone = when (this) {
  UserRole.SUPER -> WsTone.Warning
  UserRole.SERVICE -> WsTone.Neutral
  UserRole.PHARMACIST -> WsTone.Info
  UserRole.PHARMACIST_ASSISTANCE -> WsTone.Success
  UserRole.HEAD_NURSE -> WsTone.Info
  UserRole.NURSE -> WsTone.Success
  null -> WsTone.Neutral
}

/** User row: avatar (photo over initials), name, username, role and status badges. */
@Composable
fun ManageUserItem(
  item: UserModel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val photo = remember(item.picture) {
    if (item.picture.isNotEmpty()) {
      ImageRequest.Builder(context).data(ImageUrl + item.picture).crossfade(true).build()
    } else null
  }

  WsListItem(
    modifier = modifier,
    title = item.display,
    subtitle = item.username,
    leading = {
      Box(modifier = Modifier.size(56.dp).clip(CircleShape)) {
        WsAvatar(
          text = item.display.trim().take(1).ifEmpty { item.username.take(1) },
          tone = item.role.tone(),
          size = 56.dp
        )
        if (photo != null) {
          AsyncImage(
            model = photo,
            contentDescription = item.display,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(56.dp)
          )
        }
      }
    },
    trailing = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WsTheme.spacing.xs)
      ) {
        if (!item.status) {
          WsStatusBadge(text = stringResource(R.string.active_false), tone = WsTone.Neutral)
        }
        WsStatusBadge(
          text = item.role?.toString() ?: stringResource(R.string.unknown),
          tone = item.role.tone()
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = stringResource(R.string.ui3_user_open_details),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(WsTheme.spacing.iconLg)
        )
      }
    },
    onClick = onClick
  )
}

@Preview(showBackground = true, widthDp = 640)
@Composable
private fun ManageUserItemPreview() {
  WsPreviewSurface {
    ManageUserItem(
      item = UserModel(
        id = "1", username = "somchai", display = "สมชาย ใจดี", picture = "",
        role = UserRole.PHARMACIST, status = true, comment = null,
        createdAt = "", updatedAt = "", biometrics = emptyList()
      ),
      onClick = {}
    )
  }
}
