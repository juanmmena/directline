package com.directline.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.directline.R
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.security.AppLockAuthenticator
import com.directline.core.security.findFragmentActivity
import com.directline.core.ui.UiText

@Composable
internal fun SettingsSecurityCard(
  appLockEnabled: Boolean,
  onSetAppLockEnabled: (Boolean) -> Unit,
  onShowFeedback: (UiText, Boolean) -> Unit,
) {
  val context = LocalContext.current
  val lockPromptTitle = stringResource(R.string.app_lock_prompt_title)
  val enableSubtitle = stringResource(R.string.app_lock_verify_enable_subtitle)
  val disableSubtitle = stringResource(R.string.app_lock_verify_disable_subtitle)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(DirectlineSpacing.md),
      verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.settings_security),
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.semantics { heading() },
        )
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.settings_app_lock_title),
            style = MaterialTheme.typography.bodyLarge,
          )
          Text(
            text = stringResource(R.string.settings_app_lock_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
        Switch(
          checked = appLockEnabled,
          onCheckedChange = { targetEnabled ->
            val activity = context.findFragmentActivity()
            if (activity == null || !AppLockAuthenticator.canAuthenticate(activity)) {
              onShowFeedback(UiText.Resource(R.string.settings_app_lock_unavailable), true)
              return@Switch
            }
            AppLockAuthenticator.authenticate(
              activity = activity,
              title = lockPromptTitle,
              subtitle = if (targetEnabled) enableSubtitle else disableSubtitle,
              onSuccess = { onSetAppLockEnabled(targetEnabled) },
              onError = { errorMsg ->
                if (!errorMsg.isNullOrBlank()) {
                  onShowFeedback(UiText.Dynamic(errorMsg), true)
                }
              },
            )
          },
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
          ),
        )
      }
    }
  }
}
