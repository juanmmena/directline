package com.directline.core.rating

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.directline.R

@Composable
fun RateAppDialog(
  onRateNow: () -> Unit,
  onRemindLater: () -> Unit,
  onNeverAskAgain: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onRemindLater,
    icon = {
      Icon(
        imageVector = Icons.Default.StarRate,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(text = stringResource(R.string.rate_dialog_title))
    },
    text = {
      Text(text = stringResource(R.string.rate_dialog_body))
    },
    confirmButton = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Button(
          onClick = onRateNow,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        ) {
          Text(text = stringResource(R.string.rate_dialog_rate_now))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          TextButton(onClick = onNeverAskAgain) {
            Text(text = stringResource(R.string.rate_dialog_no_thanks))
          }
          TextButton(onClick = onRemindLater) {
            Text(text = stringResource(R.string.rate_dialog_later))
          }
        }
      }
    },
  )
}
