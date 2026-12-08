package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.ui.theme.AuraFallbackPalette
import app.aryan447.mpvium.ui.theme.AuraThemeManager
import kotlinx.coroutines.launch

/**
 * Full-bleed color-matched detail hero for Movies and TV Shows.
 * Extracts the poster's dominant color to tint the lower gradient fade and
 * overlays the centered title, metadata, and pill Play button cleanly over it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImmersiveDetailHero(
  imageUrl: String?,
  fallbackVideo: Video?,
  isSeries: Boolean,
  title: String,
  metadataLine: String,
  playLabel: String,
  onPlayClick: () -> Unit,
  heroHeight: Dp,
  sharedPosterModifier: Modifier = Modifier,
  leadingActionIcon: ImageVector? = null,
  leadingActionContentDescription: String? = null,
  onLeadingActionClick: (() -> Unit)? = null,
  trailingActionIcon: ImageVector? = null,
  trailingActionContentDescription: String? = null,
  onTrailingActionClick: (() -> Unit)? = null,
  onMetadataClick: (() -> Unit)? = null,
  topBar: @Composable (Modifier) -> Unit,
  onAmbientColorResolved: ((Color) -> Unit)? = null,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

  val palette by produceState(initialValue = AuraFallbackPalette, key1 = imageUrl) {
    if (!imageUrl.isNullOrBlank()) {
      value = AuraThemeManager.extractPalette(imageUrl)
    }
  }

  val targetAmbient = if (isDark) {
    lerp(palette.primaryDark, Color(0xFF0A0A0D), 0.32f)
  } else {
    lerp(palette.primaryLight, Color(0xFFF4F4F7), 0.30f)
  }
  val ambientColor by animateColorAsState(
    targetValue = targetAmbient,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "DetailHeroAmbientColor",
  )
  onAmbientColorResolved?.invoke(ambientColor)

  val heroTextColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContainerColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContentColor = if (isDark) Color(0xFF111114) else Color.White
  val sideButtonColor = heroTextColor.copy(alpha = 0.16f)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(heroHeight),
  ) {
    StreamingImage(
      url = imageUrl,
      fallbackVideo = fallbackVideo,
      isSeries = isSeries,
      contentScale = ContentScale.Crop,
      maxDimensionPx = maxOf(
        context.resources.displayMetrics.widthPixels,
        context.resources.displayMetrics.heightPixels,
      ),
      modifier = Modifier
        .then(sharedPosterModifier)
        .fillMaxSize(),
    )

    // Smooth iOS 26.4-style ambient fade over the lower half of the artwork
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            0.0f to Color.Transparent,
            0.38f to Color.Transparent,
            0.66f to ambientColor.copy(alpha = 0.68f),
            0.86f to ambientColor.copy(alpha = 0.94f),
            1.0f to ambientColor,
          ),
        ),
    )

    topBar(Modifier.align(Alignment.TopCenter))

    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.4).sp,
        ),
        color = heroTextColor,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (metadataLine.isNotBlank()) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = metadataLine,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = heroTextColor.copy(alpha = 0.80f),
          textAlign = TextAlign.Center,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(
              if (onMetadataClick != null) {
                Modifier.clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onMetadataClick()
                }
              } else {
                Modifier
              },
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
      ) {
        if (leadingActionIcon != null && onLeadingActionClick != null) {
          Surface(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onLeadingActionClick()
            },
            shape = CircleShape,
            color = sideButtonColor,
            contentColor = heroTextColor,
            border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.14f)),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = leadingActionIcon,
                contentDescription = leadingActionContentDescription,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onPlayClick()
          },
          shape = RoundedCornerShape(32.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = pillContainerColor,
            contentColor = pillContentColor,
          ),
          contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
          modifier = Modifier
            .height(48.dp)
            .widthIn(min = 164.dp, max = 260.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = playLabel,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (trailingActionIcon != null && onTrailingActionClick != null) {
          Surface(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onTrailingActionClick()
            },
            shape = CircleShape,
            color = sideButtonColor,
            contentColor = heroTextColor,
            border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.14f)),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Icon(
                imageVector = trailingActionIcon,
                contentDescription = trailingActionContentDescription,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Allows gentle downward overscroll at the top of a detail screen on phones
 * to pop back smoothly to the grid.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.swipeDownToDismiss(
  enabled: Boolean,
  listState: LazyListState,
  onDismiss: () -> Unit,
): Modifier = composed {
  if (!enabled) return@composed this
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val offsetY = remember { Animatable(0f) }
  val thresholdPx = with(density) { 120.dp.toPx() }
  val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

  val connection = remember(listState, thresholdPx) {
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (offsetY.value > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
          val next = (offsetY.value + available.y).coerceAtLeast(0f)
          val consumed = next - offsetY.value
          scope.launch { offsetY.snapTo(next) }
          return Offset(0f, consumed)
        }
        return Offset.Zero
      }

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (
          source == NestedScrollSource.UserInput &&
          available.y > 0f &&
          listState.firstVisibleItemIndex == 0 &&
          listState.firstVisibleItemScrollOffset == 0
        ) {
          val damped = available.y * 0.55f
          scope.launch { offsetY.snapTo((offsetY.value + damped).coerceAtMost(thresholdPx * 1.6f)) }
          return Offset(0f, available.y)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        if (offsetY.value >= thresholdPx) {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onDismiss()
        } else if (offsetY.value > 0f) {
          offsetY.animateTo(0f, spatialSpec)
        }
        return Velocity.Zero
      }
    }
  }

  this
    .nestedScroll(connection)
    .graphicsLayer {
      translationY = offsetY.value
      val progress = (offsetY.value / thresholdPx).coerceIn(0f, 1f)
      alpha = 1f - progress * 0.15f
    }
}
