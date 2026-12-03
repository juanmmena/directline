package com.directline.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.directline.R
import com.directline.core.whatsapp.CountryInfo

@Composable
fun DirectlineLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 32.dp,
) {
  Surface(
    modifier = modifier.size(size),
    shape = RoundedCornerShape(size * 0.28f),
    color = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        painter = painterResource(id = R.drawable.ic_directline_logo),
        contentDescription = null,
        modifier = Modifier.size(size * 0.68f),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectlineTopBar(
  subtitle: String,
  modifier: Modifier = Modifier,
  actions: @Composable () -> Unit = {},
) {
  TopAppBar(
    modifier = modifier,
    colors = TopAppBarDefaults.topAppBarColors(
      containerColor = MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
    ),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DirectlineLogoMark(size = 34.dp)
        Column {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Directline",
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
            )
            Icon(
              imageVector = Icons.Default.VerifiedUser,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = subtitle,
            style = DirectlineMonoText.labelCodeSm,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
    },
    actions = { actions() },
  )
}

@Composable
fun ReadableWidthContainer(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = DirectlineSpacing.maxReadableWidth),
    ) {
      content()
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.semantics { heading() },
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(text = actionLabel)
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  description: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(DirectlineSpacing.lg),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(DirectlineSpacing.sm))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
      )
      Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun StatusBanner(
  message: String,
  isError: Boolean,
  modifier: Modifier = Modifier,
  onDismiss: (() -> Unit)? = null,
) {
  val container = if (isError) {
    MaterialTheme.colorScheme.errorContainer
  } else {
    MaterialTheme.colorScheme.primaryContainer
  }
  val content = if (isError) {
    MaterialTheme.colorScheme.onErrorContainer
  } else {
    MaterialTheme.colorScheme.onPrimaryContainer
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .semantics { liveRegion = LiveRegionMode.Polite },
    colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = if (isError) Icons.Default.Warning else Icons.Default.Info,
        contentDescription = null,
      )
      Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.weight(1f),
      )
      if (onDismiss != null) {
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss notice",
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryPickerBottomSheet(
  countries: List<CountryInfo>,
  selectedIso: String?,
  allowClear: Boolean = false,
  onSelect: (CountryInfo?) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by rememberSaveable { mutableStateOf("") }
  val filtered = remember(query, countries) {
    val q = query.trim()
    if (q.isEmpty()) {
      countries
    } else {
      val digits = q.removePrefix("+")
      countries.filter {
        it.name.contains(q, ignoreCase = true) ||
          it.isoCode.equals(q, ignoreCase = true) ||
          it.callingCode.toString().startsWith(digits)
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .padding(horizontal = DirectlineSpacing.md)
        .padding(bottom = DirectlineSpacing.md),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.home_select_country),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.action_close),
          )
        }
      }

      Spacer(modifier = Modifier.height(DirectlineSpacing.sm))

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(stringResource(R.string.action_search)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_clear))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(999.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          unfocusedBorderColor = Color.Transparent,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(DirectlineSpacing.sm))

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 440.dp),
      ) {
        if (allowClear) {
          item(key = "clear_country") {
            val isNoneSelected = selectedIso.isNullOrBlank()
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .selectable(
                  selected = isNoneSelected,
                  role = Role.RadioButton,
                  onClick = {
                    onSelect(null)
                    onDismiss()
                  },
                )
                .padding(vertical = 12.dp, horizontal = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.label_none),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isNoneSelected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
              )
              if (isNoneSelected) {
                Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            HorizontalDivider()
          }
        }
        items(filtered, key = { it.isoCode }) { country ->
          val isSelected = country.isoCode.equals(selectedIso, ignoreCase = true)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = {
                  onSelect(country)
                  onDismiss()
                },
              )
              .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val flagPrefix = country.flagEmoji.takeIf { it.isNotEmpty() }?.let { "$it  " }.orEmpty()
            Text(
              text = "$flagPrefix${country.name} (${country.isoCode})",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = country.formattedCallingCode,
              style = DirectlineMonoText.labelCode,
              color = MaterialTheme.colorScheme.primary,
            )
            if (isSelected) {
              Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
          HorizontalDivider()
        }
      }
    }
  }
}
