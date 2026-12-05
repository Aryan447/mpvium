package app.aryan447.mpvium.ui.companion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.spacing
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile rotary jog wheel for precision seeking with haptic detents,
 * paired with a gesture touchpad for swipe scrubbing and volume control.
 */
@Composable
fun CompanionJogAndTouchpad(
  onSeekBy: (Int) -> Unit,
  onVolumeDelta: (Int) -> Unit,
  onTogglePlayPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val spacing = MaterialTheme.spacing
  val primary = MaterialTheme.colorScheme.primary
  val outline = MaterialTheme.colorScheme.outlineVariant
  val surfaceVariant = MaterialTheme.colorScheme.surfaceContainerHigh

  var dialAngle by remember { mutableFloatStateOf(0f) }
  var accumDegrees by remember { mutableFloatStateOf(0f) }
  var accumScrubPx by remember { mutableFloatStateOf(0f) }
  var accumVolPx by remember { mutableFloatStateOf(0f) }

  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(spacing.small),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Haptic Rotary Jog Wheel
    Surface(
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(24.dp),
      color = surfaceVariant,
    ) {
      Column(
        modifier = Modifier.padding(spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
      ) {
        Box(
          modifier = Modifier
            .size(132.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.5.dp, outline, CircleShape)
            .pointerInput(Unit) {
              var prevAngle: Float? = null
              detectDragGestures(
                onDragStart = { offset ->
                  val cx = size.width / 2f
                  val cy = size.height / 2f
                  prevAngle = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
                },
                onDragEnd = { prevAngle = null },
                onDragCancel = { prevAngle = null },
                onDrag = { change, _ ->
                  change.consume()
                  val cx = size.width / 2f
                  val cy = size.height / 2f
                  val current = Math.toDegrees(
                    atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble()),
                  ).toFloat()
                  val last = prevAngle ?: current
                  var delta = current - last
                  if (delta > 180f) delta -= 360f
                  if (delta < -180f) delta += 360f
                  prevAngle = current
                  dialAngle += delta
                  accumDegrees += delta
                  // Fire 2-second precision seek + haptic tick per 18 degrees
                  while (accumDegrees >= 18f) {
                    accumDegrees -= 18f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekBy(2)
                  }
                  while (accumDegrees <= -18f) {
                    accumDegrees += 18f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekBy(-2)
                  }
                },
              )
            },
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(120.dp)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            for (i in 0 until 24) {
              val angleRad = Math.toRadians((i * 15.0) + dialAngle.toDouble())
              val inner = radius - if (i % 6 == 0) 14.dp.toPx() else 8.dp.toPx()
              val outer = radius - 3.dp.toPx()
              drawLine(
                color = if (i % 6 == 0) primary else outline,
                start = Offset(
                  center.x + (inner * cos(angleRad)).toFloat(),
                  center.y + (inner * sin(angleRad)).toFloat(),
                ),
                end = Offset(
                  center.x + (outer * cos(angleRad)).toFloat(),
                  center.y + (outer * sin(angleRad)).toFloat(),
                ),
                strokeWidth = if (i % 6 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round,
              )
            }
            val indicatorRad = Math.toRadians(dialAngle.toDouble() - 90.0)
            drawCircle(
              color = primary,
              radius = 6.dp.toPx(),
              center = Offset(
                center.x + ((radius - 26.dp.toPx()) * cos(indicatorRad)).toFloat(),
                center.y + ((radius - 26.dp.toPx()) * sin(indicatorRad)).toFloat(),
              ),
            )
          }
          Text(
            text = "JOG",
            style = MaterialTheme.typography.labelSmall.copy(
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = stringResource(R.string.companion_jog_hint),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Gesture Touchpad
    Surface(
      modifier = Modifier
        .weight(1f)
        .height(172.dp),
      shape = RoundedCornerShape(24.dp),
      color = surfaceVariant,
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(24.dp))
          .pointerInput(Unit) {
            detectTapGestures(
              onDoubleTap = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onTogglePlayPause()
              },
            )
          }
          .pointerInput(Unit) {
            detectDragGestures(
              onDrag = { change, dragAmount ->
                change.consume()
                if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y)) {
                  accumScrubPx += dragAmount.x
                  while (accumScrubPx >= 36f) {
                    accumScrubPx -= 36f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekBy(5)
                  }
                  while (accumScrubPx <= -36f) {
                    accumScrubPx += 36f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSeekBy(-5)
                  }
                } else {
                  accumVolPx -= dragAmount.y
                  while (accumVolPx >= 40f) {
                    accumVolPx -= 40f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onVolumeDelta(1)
                  }
                  while (accumVolPx <= -40f) {
                    accumVolPx += 40f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onVolumeDelta(-1)
                  }
                }
              },
            )
          }
          .padding(spacing.medium),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(spacing.smaller),
        ) {
          Icon(
            imageVector = Icons.Filled.TouchApp,
            contentDescription = null,
            tint = primary,
            modifier = Modifier.size(32.dp),
          )
          Text(
            text = stringResource(R.string.companion_touchpad_title),
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = stringResource(R.string.companion_touchpad_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
