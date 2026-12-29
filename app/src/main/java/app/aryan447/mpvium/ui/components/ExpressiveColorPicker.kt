package app.aryan447.mpvium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.rememberTvTextFieldState
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import app.aryan447.mpvium.ui.utils.tvTextFieldControl
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpressiveColorPicker(
  color: Color,
  onColorChange: (Color) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val isTv = LocalIsTv.current
  val tvTextState = rememberTvTextFieldState(isTv)

  val hsv = remember(color) {
    val arr = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), arr)
    arr
  }

  val hue = hsv[0]
  val saturation = hsv[1]
  val value = hsv[2]

  var hexText by remember(color) {
    mutableStateOf(String.format(Locale.US, "#%06X", 0xFFFFFF and color.toArgb()))
  }

  val rainbowBrush = remember {
    Brush.horizontalGradient(
      listOf(
        Color(0xFFFF0000),
        Color(0xFFFFFF00),
        Color(0xFF00FF00),
        Color(0xFF00FFFF),
        Color(0xFF0000FF),
        Color(0xFFFF00FF),
        Color(0xFFFF0000),
      ),
    )
  }

  val saturationBrush = remember(hue, value) {
    Brush.horizontalGradient(
      listOf(
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 0f, value))),
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, value))),
      ),
    )
  }

  val valueBrush = remember(hue, saturation) {
    Brush.horizontalGradient(
      listOf(
        Color.Black,
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 1f))),
      ),
    )
  }

  val selectedSwatchDescription = stringResource(
    R.string.folder_color_selected_swatch_desc,
    String.format(Locale.US, "#%06X", 0xFFFFFF and color.toArgb()),
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(
      width = 1.dp,
      color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Swatch + Hex Input Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .border(
              width = 1.5.dp,
              color = MaterialTheme.colorScheme.outlineVariant,
              shape = RoundedCornerShape(12.dp),
            )
            .semantics { contentDescription = selectedSwatchDescription },
        )

        OutlinedTextField(
          value = hexText,
          onValueChange = { input ->
            hexText = input
            val clean = input.trim().removePrefix("#")
            if (clean.length == 6) {
              runCatching {
                val parsed = android.graphics.Color.parseColor("#$clean")
                onColorChange(Color(parsed))
              }
            }
          },
          readOnly = tvTextState.readOnly,
          label = { Text(stringResource(R.string.my_canvas_hex)) },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .tvTextFieldControl(tvTextState),
        )
      }

      // Sliders: Hue, Saturation, Brightness
      GradientSliderRow(
        label = stringResource(R.string.my_canvas_hue),
        valueText = "${hue.toInt()}°",
        value = hue,
        valueRange = 0f..360f,
        trackBrush = rainbowBrush,
        onValueChange = { newHue ->
          val newColorInt = android.graphics.Color.HSVToColor(floatArrayOf(newHue, saturation, value))
          onColorChange(Color(newColorInt))
        },
      )

      GradientSliderRow(
        label = stringResource(R.string.my_canvas_saturation),
        valueText = "${(saturation * 100).toInt()}%",
        value = saturation,
        valueRange = 0f..1f,
        trackBrush = saturationBrush,
        onValueChange = { newSat ->
          val newColorInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, newSat, value))
          onColorChange(Color(newColorInt))
        },
      )

      GradientSliderRow(
        label = stringResource(R.string.my_canvas_value),
        valueText = "${(value * 100).toInt()}%",
        value = value,
        valueRange = 0f..1f,
        trackBrush = valueBrush,
        onValueChange = { newVal ->
          val newColorInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, newVal))
          onColorChange(Color(newColorInt))
        },
      )

      // Quick Curated Swatches
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.my_canvas_presets),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CuratedColorPresets.forEach { preset ->
            val isSelected = preset.toArgb() == color.toArgb()
            val presetHex = remember(preset) {
              String.format(Locale.US, "#%06X", 0xFFFFFF and preset.toArgb())
            }
            val swatchDesc = stringResource(R.string.folder_color_swatch_desc, presetHex)
            val interactionSource = remember { MutableInteractionSource() }
            Box(
              modifier = Modifier
                .size(34.dp)
                .tvFocusHighlight(
                  shape = CircleShape,
                  interactionSource = interactionSource,
                )
                .clip(CircleShape)
                .background(preset)
                .border(
                  width = if (isSelected) 3.dp else 1.dp,
                  color = if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                  } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                  },
                  shape = CircleShape,
                )
                .semantics {
                  contentDescription = swatchDesc
                  role = Role.RadioButton
                  selected = isSelected
                }
                .clickable(interactionSource = interactionSource, indication = null) {
                  if (!isSelected) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onColorChange(preset)
                  }
                },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GradientSliderRow(
  label: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  trackBrush: Brush,
  onValueChange: (Float) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp)
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(trackBrush)
          .border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            shape = RoundedCornerShape(4.dp),
          ),
      )
      Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        colors = SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.onSurface,
          activeTrackColor = Color.Transparent,
          inactiveTrackColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

val CuratedColorPresets = listOf(
  Color(0xFFB4637A), // Rose
  Color(0xFFE11D48), // Crimson
  Color(0xFFF97316), // Orange
  Color(0xFFF59E0B), // Amber
  Color(0xFFEAB308), // Gold
  Color(0xFF84CC16), // Lime
  Color(0xFF10B981), // Emerald
  Color(0xFF14B8A6), // Teal
  Color(0xFF06B6D4), // Cyan
  Color(0xFF0EA5E9), // Sky Blue
  Color(0xFF3B82F6), // Sapphire
  Color(0xFF6366F1), // Indigo
  Color(0xFF8B5CF6), // Violet
  Color(0xFFA855F7), // Purple
  Color(0xFFD946EF), // Fuchsia
  Color(0xFFEC4899), // Pink
  Color(0xFF9C4A00), // Rust
  Color(0xFF1B6B5A), // Pine
  Color(0xFF64748B), // Slate
  Color(0xFFFFFFFF), // Pure White
)
