package com.directline.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.directline.BuildConfig
import com.directline.R
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.ui.PlatformActions
import com.directline.core.ui.UiText
import com.directline.feature.settings.SettingsNavigationRow

private const val SUPPORT_EMAIL = "juanmamena2005@gmail.com"
private val KofiContainerColor = Color(0xFFD9383A)
private val KofiContentColor = Color.White

@Composable
internal fun SettingsFeedbackCard(
  onRateAppOpened: () -> Unit,
  onShowFeedback: (UiText) -> Unit,
) {
  val context = LocalContext.current
  val kofiUrl = stringResource(R.string.kofi_url)
  val feedbackSubject = stringResource(
    R.string.settings_feedback_email_subject,
    BuildConfig.VERSION_NAME,
  )
  val feedbackBody = stringResource(R.string.settings_feedback_email_body)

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
      verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
    ) {
      Text(
        text = stringResource(R.string.settings_feedback_section),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
      )
      if (kofiUrl.isNotBlank()) {
        Text(
          text = stringResource(R.string.settings_kofi_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
        Button(
          onClick = {
            val opened = PlatformActions.openExternalUrl(context, kofiUrl)
            if (!opened) {
              onShowFeedback(UiText.Resource(R.string.settings_no_browser_app))
            }
          },
          shape = RoundedCornerShape(999.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = KofiContainerColor,
            contentColor = KofiContentColor,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        ) {
          Icon(Icons.Default.LocalCafe, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.settings_kofi_button))
        }
        Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
        HorizontalDivider()
      } else {
        Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
      }
      SettingsNavigationRow(
        icon = Icons.Default.StarRate,
        title = stringResource(R.string.settings_rate_app_title),
        subtitle = stringResource(R.string.settings_rate_app_subtitle),
        onClick = {
          val opened = PlatformActions.openPlayStoreListing(context)
          if (opened) {
            onRateAppOpened()
          } else {
            onShowFeedback(UiText.Resource(R.string.settings_no_browser_app))
          }
        },
      )
      HorizontalDivider()
      SettingsNavigationRow(
        icon = Icons.Default.Email,
        title = stringResource(R.string.settings_feedback_title),
        subtitle = stringResource(R.string.settings_feedback_subtitle),
        onClick = {
          val opened = PlatformActions.openFeedbackEmail(
            context = context,
            recipient = SUPPORT_EMAIL,
            subject = feedbackSubject,
            body = feedbackBody,
          )
          if (!opened) {
            onShowFeedback(UiText.Resource(R.string.settings_feedback_no_email_app))
          }
        },
      )
    }
  }
}
