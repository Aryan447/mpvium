package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.getValue
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.player.HoldControlTarget
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing

@Composable
fun PlayerUpdate(
  modifier: Modifier = Modifier,
  shape: Shape = CircleShape,
  content: @Composable () -> Unit = {},
) {
  val colors = LocalPlayerColors.current
  val isGlass = LocalGlass.current
  val glassShape = (shape as? CornerBasedShape)?.takeIf { isGlass }
  Surface(
    shape = shape,
    color = if (glassShape != null) Color.Transparent else colors.controlFill,
    contentColor = if (glassShape != null) Color.White else colors.controlContent,
    tonalElevation = 0.dp,
    shadowElevation = 0.dp,
    border = if (glassShape != null) {
      null
    } else {
      BorderStroke(
        1.dp,
        colors.controlBorder,
      )
    },
    modifier = modifier
      .heightIn(min = 45.dp)
      .then(
        if (glassShape != null) {
          Modifier.playerGlass(glassShape, enabled = true, tint = playerGlassTint())
        } else {
          Modifier
        },
      )
      .animateContentSize(),
  ) {
    Box(
      modifier = Modifier.padding(
        vertical = MaterialTheme.spacing.small,
        horizontal = MaterialTheme.spacing.medium,
      ),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

@Composable
fun SubtitlePositionPlayerUpdate(
  position: Int,
  isReset: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val colors = LocalPlayerColors.current
  PlayerUpdate(
    shape = RoundedCornerShape(20.dp),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          Icons.Default.Subtitles,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = colors.accent,
        )
        Text(
          text = if (isReset) {
            stringResource(R.string.subtitle_position_reset, position)
          } else {
            stringResource(R.string.subtitle_position_format, position)
          },
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = colors.controlContent,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      if (!isReset) {
        Text(
          text = stringResource(R.string.subtitle_double_tap_to_reset),
          color = colors.controlContent.copy(alpha = 0.7f),
          style = MaterialTheme.typography.labelSmall,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
fun SubtitleScalePlayerUpdate(
  scalePercent: Int,
  isReset: Boolean = false,
  onReset: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
  val scaleMultiplier = java.lang.String.format(java.util.Locale.US, "%.2f×", scalePercent / 100f)
  PlayerUpdate(
    shape = RoundedCornerShape(20.dp),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          Icons.Default.FormatSize,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = if (isReset) {
            stringResource(R.string.subtitle_size_reset, scalePercent)
          } else {
            stringResource(R.string.subtitle_size_multiplier_format, scaleMultiplier)
          },
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface,
          style = MaterialTheme.typography.bodyMedium,
        )
        if (!isReset && scalePercent != 100 && onReset != null) {
          androidx.compose.material3.Surface(
            onClick = {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              onReset()
            },
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ) {
            Text(
              text = stringResource(R.string.generic_reset),
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }
      if (!isReset) {
        Text(
          text = stringResource(R.string.subtitle_size_double_tap_to_reset),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.labelSmall,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AspectRatioMorphUpdate(
  label: String,
  aspect: app.aryan447.mpvium.ui.player.VideoAspect,
  customRatio: Double,
  modifier: Modifier = Modifier,
) {
  val targetRatio = when {
    customRatio > 0.0 -> customRatio.toFloat().coerceIn(0.6f, 2.8f)
    aspect == app.aryan447.mpvium.ui.player.VideoAspect.Fit -> 1.33f
    aspect == app.aryan447.mpvium.ui.player.VideoAspect.Crop -> 1.85f
    aspect == app.aryan447.mpvium.ui.player.VideoAspect.Stretch -> 2.15f
    aspect == app.aryan447.mpvium.ui.player.VideoAspect.DynamicCrop -> 2.39f
    else -> 1.6f
  }
  val animatedRatio by animateFloatAsState(
    targetValue = targetRatio,
    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    label = "aspectMorphRatio",
  )
  val colors = LocalPlayerColors.current
  PlayerUpdate(
    shape = RoundedCornerShape(50),
    modifier = modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      modifier = Modifier.padding(horizontal = MaterialTheme.spacing.smaller),
    ) {
      Canvas(modifier = Modifier.size(width = 24.dp, height = 16.dp)) {
        val frameH = size.height * 0.8f
        val frameW = (frameH * animatedRatio).coerceAtMost(size.width)
        val actualH = (frameW / animatedRatio).coerceAtMost(size.height)
        val left = (size.width - frameW) / 2f
        val top = (size.height - actualH) / 2f
        drawRoundRect(
          color = colors.accent,
          topLeft = Offset(left, top),
          size = Size(frameW, actualH),
          cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
          style = Stroke(width = 1.75.dp.toPx()),
        )
      }
      Text(
        text = label,
        fontWeight = FontWeight.SemiBold,
        color = colors.controlContent,
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
fun TextPlayerUpdate(
  text: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalPlayerColors.current
  PlayerUpdate(modifier) {
    Text(
      text = text,
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      color = colors.controlContent,
      style = MaterialTheme.typography.bodyMedium,
    )
  }
}

@Composable
fun MultipleSpeedPlayerUpdate(
  currentSpeed: Float,
  modifier: Modifier = Modifier,
) {
  CompactSpeedIndicator(currentSpeed = currentSpeed, modifier = modifier)
}

@Composable
fun HoldControlsPlayerUpdate(
  selected: HoldControlTarget,
  modifier: Modifier = Modifier,
) {
  PlayerUpdate(
    shape = RoundedCornerShape(20.dp),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        HoldControlChip(
          label = stringResource(R.string.hold_controls_brightness),
          icon = {
            Icon(
              Icons.Default.BrightnessMedium,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          isSelected = selected == HoldControlTarget.Brightness,
        )
        HoldControlChip(
          label = stringResource(R.string.hold_controls_volume),
          icon = {
            Icon(
              Icons.AutoMirrored.Default.VolumeUp,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          isSelected = selected == HoldControlTarget.Volume,
        )
      }
      Text(
        text = stringResource(R.string.pref_player_gestures_hold_controls_hint),
        color = LocalPlayerColors.current.controlContent.copy(alpha = 0.7f),
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun HoldControlChip(
  label: String,
  icon: @Composable () -> Unit,
  isSelected: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = LocalPlayerColors.current
  val containerColor = if (isSelected) {
    colors.accent
  } else {
    colors.controlContent.copy(alpha = 0.12f)
  }
  val contentColor = if (isSelected) {
    colors.accentContent
  } else {
    colors.controlContent.copy(alpha = 0.75f)
  }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    modifier = modifier
      .clip(RoundedCornerShape(100.dp))
      .background(containerColor)
      .padding(horizontal = 12.dp, vertical = 6.dp),
  ) {
    CompositionLocalProvider(
      LocalContentColor provides contentColor,
    ) {
      icon()
      Text(
        text = label,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        style = MaterialTheme.typography.bodyMedium,
        color = contentColor,
      )
    }
  }
}

@Composable
@Preview
private fun PreviewMultipleSpeedPlayerUpdate() {
  MultipleSpeedPlayerUpdate(currentSpeed = 2f)
}
@Composable
fun SeekPlayerUpdate(
  currentTime: String,
  seekDelta: String,
  modifier: Modifier = Modifier,
) {
  val colors = LocalPlayerColors.current
  PlayerUpdate(modifier) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = currentTime,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = colors.controlContent,
      )

      Text(
        text = " $seekDelta",
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.controlContent.copy(alpha = 0.7f),
      )
    }
  }
}
