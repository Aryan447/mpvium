package app.aryan447.mpvium.utils.announcement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.spacing

/**
 * In-app fallback dialog for announcements when `POST_NOTIFICATIONS` is denied or on Android TV.
 * Fully D-Pad navigable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementDialog(
  announcement: Announcement,
  onDismiss: () -> Unit,
  onOpenUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val primaryFocusRequester = remember { FocusRequester() }
  val validUrl = announcement.url?.takeIf {
    it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
  }

  LaunchedEffect(announcement.id) {
    runCatching { primaryFocusRequester.requestFocus() }
  }

  BasicAlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier.widthIn(max = 480.dp),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = AlertDialogDefaults.containerColor,
      tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
      Column(
        modifier = Modifier.padding(MaterialTheme.spacing.large),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
          Icon(
            imageVector = if (announcement.isUpdate) Icons.Outlined.SystemUpdate else Icons.Outlined.Campaign,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = announcement.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = AlertDialogDefaults.titleContentColor,
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp)
            .verticalScroll(rememberScrollState()),
        ) {
          Text(
            text = announcement.body,
            style = MaterialTheme.typography.bodyLarge,
            color = AlertDialogDefaults.textContentColor,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller, Alignment.End),
        ) {
          if (validUrl != null) {
            TextButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismiss()
              },
              shape = MaterialTheme.shapes.extraLarge,
            ) {
              Text(
                text = stringResource(R.string.announcement_dialog_dismiss),
                fontWeight = FontWeight.Medium,
              )
            }
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenUrl(validUrl)
              },
              modifier = Modifier.focusRequester(primaryFocusRequester),
              shape = MaterialTheme.shapes.extraLarge,
            ) {
              Text(
                text = stringResource(R.string.announcement_dialog_open),
                fontWeight = FontWeight.Bold,
              )
            }
          } else {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismiss()
              },
              modifier = Modifier.focusRequester(primaryFocusRequester),
              shape = MaterialTheme.shapes.extraLarge,
            ) {
              Text(
                text = stringResource(R.string.generic_ok),
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}
