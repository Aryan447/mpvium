package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing
import kotlin.math.abs
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IntroSkipChip(
  label: String,
  modifier: Modifier = Modifier,
  detail: String? = null,
  icon: ImageVector = Icons.Default.FastForward,
  countdownSeconds: Int? = null,
  onCancelCountdown: (() -> Unit)? = null,
  reduceMotion: Boolean = false,
  onDismiss: (() -> Unit)? = null,
  onClick: () -> Unit = {},
) {
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val isGlass = LocalGlass.current
  val chipShape = RoundedCornerShape(50)
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()

  val offsetX = remember { Animatable(0f) }
  val alpha = remember { Animatable(1f) }
  var chipWidthPx by remember { mutableFloatStateOf(0f) }
  var isDismissing by remember { mutableStateOf(false) }

  LaunchedEffect(label, onDismiss) {
    isDismissing = false
    offsetX.snapTo(0f)
    alpha.snapTo(1f)
  }

  val springOffSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
  val fadeOffSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
  val springBackSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
  val fadeBackSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

  val dismissThresholdPx = with(density) {
    val minDpPx = 96.dp.toPx()
    val pctPx = chipWidthPx * 0.4f
    if (chipWidthPx > 0f) minOf(minDpPx, pctPx) else minDpPx
  }

  Surface(
    onClick = {
      if (!isDismissing) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
      }
    },
    modifier = modifier
      .onSizeChanged { chipWidthPx = it.width.toFloat() }
      .graphicsLayer {
        translationX = offsetX.value
        this.alpha = alpha.value
      }
      .then(
        if (onDismiss != null) {
          Modifier.pointerInput(onDismiss, reduceMotion, dismissThresholdPx) {
            detectHorizontalDragGestures(
              onDragEnd = {
                if (isDismissing) return@detectHorizontalDragGestures
                val currentOffset = offsetX.value
                if (abs(currentOffset) >= dismissThresholdPx) {
                  isDismissing = true
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  val direction = if (currentOffset >= 0f) 1f else -1f
                  val targetOffset = direction * maxOf(
                    chipWidthPx * 1.35f,
                    with(density) { 160.dp.toPx() },
                  )
                  scope.launch {
                    if (reduceMotion) {
                      offsetX.snapTo(targetOffset)
                      alpha.snapTo(0f)
                    } else {
                      launch { offsetX.animateTo(targetOffset, animationSpec = springOffSpec) }
                      alpha.animateTo(0f, animationSpec = fadeOffSpec)
                    }
                    onDismiss()
                  }
                } else {
                  scope.launch {
                    if (reduceMotion) {
                      offsetX.snapTo(0f)
                      alpha.snapTo(1f)
                    } else {
                      launch { offsetX.animateTo(0f, animationSpec = springBackSpec) }
                      alpha.animateTo(1f, animationSpec = fadeBackSpec)
                    }
                  }
                }
              },
              onDragCancel = {
                if (isDismissing) return@detectHorizontalDragGestures
                scope.launch {
                  if (reduceMotion) {
                    offsetX.snapTo(0f)
                    alpha.snapTo(1f)
                  } else {
                    launch { offsetX.animateTo(0f, animationSpec = springBackSpec) }
                    alpha.animateTo(1f, animationSpec = fadeBackSpec)
                  }
                }
              },
              onHorizontalDrag = { change, dragAmount ->
                if (isDismissing) return@detectHorizontalDragGestures
                change.consume()
                scope.launch {
                  val nextOffset = offsetX.value + dragAmount
                  offsetX.snapTo(nextOffset)
                  val progress = (abs(nextOffset) / dismissThresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                  alpha.snapTo(1f - 0.65f * progress)
                }
              },
            )
          }
        } else {
          Modifier
        },
      )
      .playerGlass(chipShape, enabled = isGlass, tint = playerGlassTint())
      .clip(chipShape),
    shape = chipShape,
    color = if (isGlass) Color.Transparent else colors.chipFill,
    contentColor = if (isGlass) Color.White else colors.chipContent,
    tonalElevation = if (isGlass) 0.dp else 4.dp,
    shadowElevation = if (isGlass) 0.dp else 2.dp,
    border = if (isGlass) null else BorderStroke(1.dp, colors.controlBorder),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.smaller),
    ) {
      if (countdownSeconds != null) {
        CircularProgressIndicator(
          progress = { (countdownSeconds / 3f).coerceIn(0f, 1f) },
          color = colors.accent,
          trackColor = if (isGlass) Color.White.copy(alpha = 0.25f) else colors.controlBorder,
          strokeWidth = 2.dp,
          modifier = Modifier
            .padding(end = MaterialTheme.spacing.smaller)
            .size(16.dp),
        )
      } else {
        Icon(
          icon,
          contentDescription = null,
          tint = if (isGlass) Color.White else colors.chipIconContent,
          modifier = Modifier.padding(end = MaterialTheme.spacing.extraSmall),
        )
      }
      Text(
        text = when {
          countdownSeconds != null -> "$label in ${countdownSeconds}s"
          detail != null -> "$label • $detail"
          else -> label
        },
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (countdownSeconds != null && onCancelCountdown != null) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "Cancel auto-skip",
          tint = (if (isGlass) Color.White else colors.chipContent).copy(alpha = 0.78f),
          modifier = Modifier
            .padding(start = MaterialTheme.spacing.smaller)
            .clip(CircleShape)
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onCancelCountdown()
            }
            .size(16.dp),
        )
      }
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun IntroSkipChipPreview() {
  MaterialTheme(colorScheme = darkColorScheme()) {
    IntroSkipChip(
      label = "Skip Intro",
    )
  }
}
