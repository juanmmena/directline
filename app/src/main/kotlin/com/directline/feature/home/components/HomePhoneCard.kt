package com.directline.feature.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.directline.R
import com.directline.core.designsystem.DirectlineMonoText
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.whatsapp.CountryInfo
import com.directline.core.whatsapp.PhoneNumberValidationResult

@Composable
internal fun HomePhoneCard(
  phoneInput: String,
  selectedCountry: CountryInfo?,
  validationResult: PhoneNumberValidationResult,
  validationMessage: String,
  onOpenCountryPicker: () -> Unit,
  onPastePhone: () -> Unit,
  onPhoneChanged: (String) -> Unit,
) {
  val isValid = validationResult is PhoneNumberValidationResult.Valid

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(DirectlineSpacing.md),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Dialpad,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.home_phone_number),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
          )
        }
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onPastePhone),
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
          Row(
            modifier = Modifier
              .heightIn(min = 36.dp)
              .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.ContentPaste,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = stringResource(R.string.action_paste),
              style = DirectlineMonoText.labelCodeSm,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      val selectCountryLabel = stringResource(R.string.home_select_country)
      val countryLabel = stringResource(R.string.home_country)
      val countrySemantics = selectedCountry?.let {
        "$countryLabel ${it.name}, ${it.formattedCallingCode}. $selectCountryLabel"
      } ?: selectCountryLabel
      val isPhoneError = phoneInput.isNotBlank() && !isValid
      val fontScale = LocalDensity.current.fontScale

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackPhoneInputs = maxWidth < 320.dp || fontScale >= 1.3f
        if (stackPhoneInputs) {
          Column(verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm)) {
            CountryPickerPill(
              selectedCountry = selectedCountry,
              countrySemantics = countrySemantics,
              showFullName = true,
              fallbackFullLabel = selectCountryLabel,
              fallbackShortLabel = countryLabel,
              onClick = onOpenCountryPicker,
              modifier = Modifier.fillMaxWidth(),
            )
            PhoneNumberField(
              value = phoneInput,
              isError = isPhoneError,
              isValid = isValid,
              onValueChange = onPhoneChanged,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CountryPickerPill(
              selectedCountry = selectedCountry,
              countrySemantics = countrySemantics,
              showFullName = false,
              fallbackFullLabel = selectCountryLabel,
              fallbackShortLabel = countryLabel,
              onClick = onOpenCountryPicker,
            )
            PhoneNumberField(
              value = phoneInput,
              isError = isPhoneError,
              isValid = isValid,
              onValueChange = onPhoneChanged,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      if (phoneInput.isNotBlank()) {
        val validResult = validationResult as? PhoneNumberValidationResult.Valid
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          if (validResult != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = validResult.normalizedE164,
                style = DirectlineMonoText.labelCodeSm,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = stringResource(R.string.home_valid),
              style = DirectlineMonoText.labelCodeSm,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.secondary,
            )
          } else {
            Text(
              text = validationMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CountryPickerPill(
  selectedCountry: CountryInfo?,
  countrySemantics: String,
  showFullName: Boolean,
  fallbackFullLabel: String,
  fallbackShortLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 56.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .semantics { contentDescription = countrySemantics },
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      val label = selectedCountry?.let {
        val flag = it.flagEmoji.takeIf { f -> f.isNotEmpty() }?.let { f -> "$f " }.orEmpty()
        if (showFullName) "$flag${it.name} (${it.formattedCallingCode})" else "$flag${it.formattedCallingCode}"
      } ?: if (showFullName) fallbackFullLabel else fallbackShortLabel

      Text(
        text = label,
        style = DirectlineMonoText.labelCode,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.Default.ArrowDropDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PhoneNumberField(
  value: String,
  isError: Boolean,
  isValid: Boolean,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = { Text("+57 300 123 4567", style = DirectlineMonoText.labelCode) },
    textStyle = DirectlineMonoText.labelCode,
    singleLine = true,
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedBorderColor = Color.Transparent,
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      errorBorderColor = MaterialTheme.colorScheme.error,
    ),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    trailingIcon = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (isValid) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = stringResource(R.string.home_valid),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp),
          )
        }
        if (value.isNotEmpty()) {
          IconButton(onClick = { onValueChange("") }) {
            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
          }
        }
      }
    },
    isError = isError,
    modifier = modifier,
  )
}
