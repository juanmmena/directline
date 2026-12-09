package com.directline.feature.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.directline.BuildConfig
import com.directline.R
import com.directline.core.designsystem.DirectlineLogoMark
import com.directline.core.designsystem.DirectlineSpacing

internal enum class LegalSheet {
  ABOUT,
  PRIVACY,
  TERMS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LegalInfoBottomSheet(
  sheet: LegalSheet,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = DirectlineSpacing.md)
        .padding(bottom = DirectlineSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
    ) {
      when (sheet) {
        LegalSheet.ABOUT -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DirectlineLogoMark(size = 44.dp)
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = stringResource(
                  R.string.settings_version_format,
                  BuildConfig.VERSION_NAME,
                  BuildConfig.VERSION_CODE,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          LegalSection(
            title = stringResource(R.string.legal_about_what_title),
            body = stringResource(R.string.legal_about_what_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_features_title),
            body = stringResource(R.string.legal_about_features_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_independence_title),
            body = stringResource(R.string.legal_about_independence_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_contact_title),
            body = stringResource(R.string.legal_about_contact_body),
          )
        }

        LegalSheet.PRIVACY -> {
          Text(
            text = stringResource(R.string.settings_privacy_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_storage_title),
            body = stringResource(R.string.legal_privacy_storage_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_permissions_title),
            body = stringResource(R.string.legal_privacy_permissions_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_ads_title),
            body = stringResource(R.string.legal_privacy_ads_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_controls_title),
            body = stringResource(R.string.legal_privacy_controls_body),
          )
        }

        LegalSheet.TERMS -> {
          Text(
            text = stringResource(R.string.settings_terms_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_use_title),
            body = stringResource(R.string.legal_terms_use_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_action_title),
            body = stringResource(R.string.legal_terms_action_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_guarantee_title),
            body = stringResource(R.string.legal_terms_guarantee_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_liability_title),
            body = stringResource(R.string.legal_terms_liability_body),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_close))
        }
      }
    }
  }
}

@Composable
private fun LegalSection(
  title: String,
  body: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      modifier = Modifier.semantics { heading() },
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
