package app.aryan447.mpvium.ui.preferences.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.BatterySaverLevel
import app.aryan447.mpvium.ui.preferences.PreferenceRowIcon
import app.aryan447.mpvium.ui.theme.spacing
import me.zhanghai.compose.preference.Preference
import kotlin.math.roundToInt

/** Stepped slider from performance to savings, applied as it moves. */
@Composable
fun BatterySaverPreference(
  level: BatterySaverLevel,
  onLevelChange: (BatterySaverLevel) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val levels = BatterySaverLevel.entries
  val title = stringResource(R.string.pref_battery_saver_title)
  val levelTitle = stringResource(level.titleRes)

  Preference(
    title = { Text(text = levelTitle) },
    modifier = modifier,
    icon = { PreferenceRowIcon(icon = Icons.Outlined.BatterySaver) },
    summary = {
      Column {
        Text(
          text = stringResource(level.summaryRes),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = level.ordinal.toFloat(),
          onValueChange = { value ->
            val selected = levels[value.roundToInt().coerceIn(levels.indices)]
            if (selected != level) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onLevelChange(selected)
            }
          },
          valueRange = 0f..levels.lastIndex.toFloat(),
          steps = levels.size - 2,
          modifier = Modifier.semantics {
            contentDescription = title
            stateDescription = levelTitle
          },
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
          Text(
            text = stringResource(BatterySaverLevel.Off.titleRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = stringResource(R.string.pref_battery_saver_savings_end),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
  )
}
