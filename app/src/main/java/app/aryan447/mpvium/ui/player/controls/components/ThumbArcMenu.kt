package app.aryan447.mpvium.ui.player.controls.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.player.ThumbArcAction
import app.aryan447.mpvium.ui.player.ThumbArcCorner
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalIsTv
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Touch-only one-handed radial/arc quick menu positioned strictly inside
 * [WindowInsets.systemGestures] so it never conflicts with Android Back or Home gestures.
 * Automatically hidden on Android TV.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThumbArcMenu(
  corner: ThumbArcCorner,
  actions: List<ThumbArcAction>,
  onAction: (ThumbArcAction) -> Unit,
  modifier: Modifier = Modifier,
  controlsVisible: Boolean = true,
  bottomClearance: Dp = 0.dp,
  initialExpanded: Boolean = false,
  onInteraction: () -> Unit = {},
) {
  if (LocalIsTv.current || actions.isEmpty()) return

  var expanded by remember { mutableStateOf(initialExpanded) }
  val haptic = LocalHapticFeedback.current
  val colors = LocalPlayerColors.current
  val isGlass = LocalGlass.current
  val glassTint = playerGlassTint()
  val density = LocalDensity.current

  LaunchedEffect(controlsVisible) {
    if (!controlsVisible) {
      expanded = false
    }
  }

  BackHandler(enabled = expanded) {
    expanded = false
  }

  val progress by animateFloatAsState(
    targetValue = if (expanded) 1f else 0f,
    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    label = "thumbArcProgress",
  )
  val triggerRotation by animateFloatAsState(
    targetValue = if (expanded) 90f else 0f,
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "thumbArcTriggerRotation",
  )

  val safeInsets = WindowInsets.systemGestures
    .union(WindowInsets.navigationBars)
    .union(WindowInsets.displayCutout)

  val alignment = when (corner) {
    ThumbArcCorner.BottomEnd -> AbsoluteAlignment.BottomRight
    ThumbArcCorner.BottomStart -> AbsoluteAlignment.BottomLeft
  }
  val horizontalSign = when (corner) {
    ThumbArcCorner.BottomEnd -> -1f
    ThumbArcCorner.BottomStart -> 1f
  }

  AnimatedVisibility(
    visible = controlsVisible || expanded,
    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
      scaleIn(initialScale = 0.85f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
      scaleOut(targetScale = 0.85f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
    modifier = modifier.fillMaxSize(),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Outside-tap dismissal overlay when expanded
      AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {
                onInteraction()
                expanded = false
              },
            ),
        )
      }

      // Anchor box strictly inside systemGestures + safe margin above bottom controls
      Box(
        modifier = Modifier
          .align(alignment)
          .windowInsetsPadding(safeInsets)
          .padding(
            start = MaterialTheme.spacing.large,
            end = MaterialTheme.spacing.large,
            top = MaterialTheme.spacing.large,
            bottom = MaterialTheme.spacing.large + bottomClearance,
          ),
        contentAlignment = Alignment.Center,
      ) {
        val visibleActions = actions.take(5)
        val radiusDp = if (visibleActions.size >= 4) 124.dp else 108.dp
        val radiusPx = with(density) { radiusDp.toPx() }

        if (progress > 0.02f) {
          visibleActions.forEachIndexed { index, action ->
            val count = visibleActions.size
            // Fan evenly across 0..90 degrees (from horizontal inward to vertical upward)
            val fraction = if (count == 1) 0.5f else index.toFloat() / (count - 1).toFloat()
            val angleRad = (fraction * (PI / 2.0))
            val dx = (cos(angleRad) * radiusPx * progress * horizontalSign).roundToInt()
            val dy = (-sin(angleRad) * radiusPx * progress).roundToInt()

            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onInteraction()
                expanded = false
                onAction(action)
              },
              shape = CircleShape,
              color = if (isGlass) Color.Transparent else colors.chipFill,
              contentColor = if (isGlass) Color.White else colors.chipIconContent,
              tonalElevation = if (isGlass) 0.dp else 6.dp,
              shadowElevation = if (isGlass) 0.dp else 4.dp,
              border = if (isGlass) null else BorderStroke(1.dp, colors.controlBorder),
              modifier = Modifier
                .absoluteOffset { IntOffset(dx, dy) }
                .scale(0.5f + 0.5f * progress)
                .alpha(progress.coerceIn(0f, 1f))
                .size(44.dp)
                .playerGlass(CircleShape, enabled = isGlass, tint = glassTint)
                .clip(CircleShape),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                  imageVector = action.icon(),
                  contentDescription = stringResource(action.titleRes),
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }

        // Trigger button
        val useGlassTrigger = isGlass && !expanded
        Surface(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onInteraction()
            expanded = !expanded
          },
          shape = CircleShape,
          color = when {
            expanded -> colors.activeFill
            useGlassTrigger -> Color.Transparent
            else -> colors.controlFill
          },
          contentColor = when {
            expanded -> colors.activeContent
            useGlassTrigger -> Color.White
            else -> colors.controlIconContent
          },
          tonalElevation = if (useGlassTrigger) 0.dp else 4.dp,
          shadowElevation = if (useGlassTrigger) 0.dp else 3.dp,
          border = if (useGlassTrigger) null else BorderStroke(1.dp, colors.controlBorder),
          modifier = Modifier
            .size(42.dp)
            .playerGlass(CircleShape, enabled = useGlassTrigger, tint = glassTint)
            .clip(CircleShape),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
              imageVector = if (expanded) Icons.Outlined.Close else Icons.Outlined.TouchApp,
              contentDescription = stringResource(app.aryan447.mpvium.R.string.player_thumb_arc_cd),
              modifier = Modifier
                .size(20.dp)
                .rotate(triggerRotation),
            )
          }
        }
      }
    }
  }
}

private fun ThumbArcAction.icon(): ImageVector =
  when (this) {
    ThumbArcAction.Speed -> Icons.Outlined.Speed
    ThumbArcAction.Subtitles -> Icons.Outlined.Subtitles
    ThumbArcAction.Audio -> Icons.Outlined.Audiotrack
    ThumbArcAction.Aspect -> Icons.Outlined.AspectRatio
    ThumbArcAction.Lock -> Icons.Outlined.Lock
    ThumbArcAction.ClarifyRewind -> Icons.Outlined.Hearing
    ThumbArcAction.Chapters -> Icons.Outlined.Bookmarks
    ThumbArcAction.DarkRoomComfort -> Icons.Outlined.Bedtime
  }
