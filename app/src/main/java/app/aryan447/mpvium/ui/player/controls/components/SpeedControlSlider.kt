package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing
import kotlinx.coroutines.delay

/**
 * A compact speed control display that shows available speed options (0.25x to 4x)
 * with an indicator showing the current speed. Styled to match the zoom overlay.
 *
 * @param currentSpeed The current playback speed (0.25f to 4.0f)
 * @param modifier Optional modifier for the container
 */
@Composable
fun SpeedControlSlider(
  currentSpeed: Float,
  modifier: Modifier = Modifier,
) {
  // Speed presets from 0.25x to 4x
  val speedPresets = listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f)

  // Find the index of current speed in presets
  val currentIndex = speedPresets.indexOfFirst {
    kotlin.math.abs(it - currentSpeed) < 0.05f
  }.coerceIn(0, speedPresets.size - 1)

  val primaryColor = MaterialTheme.colorScheme.primary
  val isGlass = LocalGlass.current
  val onSurfaceColor = if (isGlass) Color.White else MaterialTheme.colorScheme.onSurface
  // Less rounded corners instead of CircleShape
  val overlayShape = RoundedCornerShape(12.dp)
  Surface(
    shape = overlayShape,
    color = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
    contentColor = onSurfaceColor,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    border = if (isGlass) {
      null
    } else {
      BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
      )
    },
    modifier = modifier
      .playerGlass(overlayShape, enabled = isGlass, tint = playerGlassTint())
      .animateContentSize(),
  ) {
    Box(
      modifier = Modifier.padding(
        vertical = MaterialTheme.spacing.small,
        horizontal = MaterialTheme.spacing.medium,
      ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
            // Speed labels - compact version
            Row(
              modifier = Modifier.width(280.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              speedPresets.forEach { speed ->
                val isCurrentSpeed = kotlin.math.abs(currentSpeed - speed) < 0.05f
                Text(
                  text = "${speed.format()}x",
                  fontSize = if (isCurrentSpeed) 13.sp else 10.sp,
                  fontWeight = if (isCurrentSpeed) FontWeight.Bold else FontWeight.Normal,
                  color = if (isCurrentSpeed) {
                    primaryColor
                  } else {
                    onSurfaceColor.copy(alpha = 0.7f)
                  },
                )
              }
            }

            // Compact slider track
            Canvas(
              modifier = Modifier
                .width(280.dp)
                .height(3.dp),
            ) {
              val trackWidth = size.width
              val trackHeight = 3.dp.toPx()
              val centerY = size.height / 2
              val segmentWidth = trackWidth / (speedPresets.size - 1)

              // Background track
              drawLine(
                color = onSurfaceColor.copy(alpha = 0.35f),
                start = Offset(0f, centerY),
                end = Offset(trackWidth, centerY),
                strokeWidth = trackHeight,
                cap = StrokeCap.Round,
              )

              // Progress track (filled portion up to current speed)
              val progressX = currentIndex * segmentWidth
              drawLine(
                color = primaryColor,
                start = Offset(0f, centerY),
                end = Offset(progressX, centerY),
                strokeWidth = trackHeight,
                cap = StrokeCap.Round,
              )

              // Draw tick marks for each speed preset
              speedPresets.forEachIndexed { index, _ ->
                val tickX = index * segmentWidth
                drawCircle(
                  color = if (index <= currentIndex) {
                    primaryColor
                  } else {
                    onSurfaceColor.copy(alpha = 0.7f)
                  },
                  radius = 2.5.dp.toPx(),
                  center = Offset(tickX, centerY),
                )
              }
            }

        // Current speed display
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.FastForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${currentSpeed.format()}x Speed Playing",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 4.dp),
          )
        }
      }
    }
  }
}

/**
 * A compact speed indicator that shows just the icon and speed value.
 * Used when dynamic speed overlay is collapsed or disabled.
 *
 * @param currentSpeed The current playback speed
 * @param modifier Optional modifier for the container
 */
@Composable
fun CompactSpeedIndicator(
  currentSpeed: Float,
  modifier: Modifier = Modifier,
) {
  val isGlass = LocalGlass.current
  val contentColor = if (isGlass) Color.White else MaterialTheme.colorScheme.onSurface
  val pillShape = RoundedCornerShape(100.dp)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
    modifier = modifier
      .then(
        if (isGlass) {
          Modifier.playerGlass(pillShape, enabled = true, tint = playerGlassTint())
        } else {
          Modifier
            .background(
              color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f),
              shape = pillShape,
            )
            .border(
              BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
              shape = pillShape,
            )
        },
      )
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small)
  ) {
    Icon(
      imageVector = Icons.Filled.FastForward,
      contentDescription = null,
      modifier = Modifier.size(16.dp),
      tint = contentColor,
    )
    Text(
      text = "${currentSpeed.format()}x",
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.padding(start = 4.dp),
      color = contentColor,
    )
  }
}

/**
 * Format float speed value to display with minimal decimal places
 */
private fun Float.format(): String {
  return when {
    this % 1.0f == 0.0f -> this.toInt().toString()
    else -> String.format("%.2f", this).trimEnd('0').trimEnd('.')
  }
}
