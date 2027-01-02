package app.aryan447.mpvium.ui.browser.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.media.model.VideoFolder
import app.aryan447.mpvium.preferences.FolderColorOverrides
import app.aryan447.mpvium.ui.components.ExpressiveColorPicker
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun FolderColorPickerDialog(
  folder: VideoFolder?,
  currentOverrideArgb: Int?,
  onDismiss: () -> Unit,
  onApplyColor: (Int) -> Unit,
  onResetColor: () -> Unit,
) {
  if (folder == null) return

  val themeSecondary = MaterialTheme.colorScheme.secondary
  val haptic = LocalHapticFeedback.current
  val spacing = MaterialTheme.spacing

  var draftColor by remember(folder.bucketId, folder.path, currentOverrideArgb) {
    mutableStateOf(currentOverrideArgb?.let { Color(it) } ?: themeSecondary)
  }
  var isCustomSelected by remember(folder.bucketId, folder.path, currentOverrideArgb) {
    mutableStateOf(currentOverrideArgb != null)
  }

  val previewColor = if (isCustomSelected) draftColor else themeSecondary
  val parentPath = remember(folder.path) {
    FolderColorOverrides.normalizePath(folder.path).substringBeforeLast('/', "")
  }

  val resetInteraction = remember { MutableInteractionSource() }
  val cancelInteraction = remember { MutableInteractionSource() }
  val applyInteraction = remember { MutableInteractionSource() }

  val resetDesc = stringResource(R.string.folder_color_reset_to_theme)
  val dialogCancelDesc = stringResource(R.string.generic_cancel)
  val dialogApplyDesc = stringResource(R.string.folder_color_apply)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .systemBarsPadding()
        .imePadding()
        .padding(vertical = spacing.medium)
        .fillMaxWidth(0.92f)
        .widthIn(max = 520.dp),
      shape = RoundedCornerShape(28.dp),
      color = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(spacing.large),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
      ) {
        // Title
        Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
          Text(
            text = stringResource(R.string.folder_color_dialog_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (parentPath.isNotEmpty()) {
            Text(
              text = parentPath,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
          // Live folder preview
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
              width = 1.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            ),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.small),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
              Box(
                modifier = Modifier
                  .size(56.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Folder,
                  contentDescription = stringResource(R.string.folder_color_preview_desc, folder.name),
                  modifier = Modifier.size(40.dp),
                  tint = previewColor,
                )
              }

              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = folder.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (isCustomSelected) {
                    String.format(Locale.US, "#%06X", 0xFFFFFF and previewColor.toArgb())
                  } else {
                    stringResource(R.string.folder_color_theme_default)
                  },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          // Expressive color picker (Hex + HSV + Curated presets)
          ExpressiveColorPicker(
            color = previewColor,
            onColorChange = { newColor ->
              draftColor = newColor
              isCustomSelected = true
            },
          )
        }

        // Actions: Reset to theme / Cancel / Apply
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(spacing.smaller, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(spacing.smaller),
          itemVerticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onResetColor()
              onDismiss()
            },
            enabled = currentOverrideArgb != null || isCustomSelected,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            interactionSource = resetInteraction,
            modifier = Modifier
              .tvFocusHighlight(
                shape = RoundedCornerShape(percent = 50),
                interactionSource = resetInteraction,
              )
              .semantics { contentDescription = resetDesc },
          ) {
            Icon(
              imageVector = Icons.Outlined.RestartAlt,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              text = stringResource(R.string.folder_color_reset_short),
              maxLines = 1,
              softWrap = false,
            )
          }

          TextButton(
            onClick = onDismiss,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            interactionSource = cancelInteraction,
            modifier = Modifier
              .tvFocusHighlight(
                shape = RoundedCornerShape(percent = 50),
                interactionSource = cancelInteraction,
              )
              .semantics { contentDescription = dialogCancelDesc },
          ) {
            Text(
              text = stringResource(R.string.generic_cancel),
              maxLines = 1,
              softWrap = false,
            )
          }

          Button(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              if (isCustomSelected) {
                onApplyColor(draftColor.toArgb())
              } else {
                onResetColor()
              }
              onDismiss()
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            interactionSource = applyInteraction,
            modifier = Modifier
              .tvFocusHighlight(
                shape = RoundedCornerShape(percent = 50),
                interactionSource = applyInteraction,
              )
              .semantics { contentDescription = dialogApplyDesc },
          ) {
            Text(
              text = stringResource(R.string.folder_color_apply),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    }
  }
}
