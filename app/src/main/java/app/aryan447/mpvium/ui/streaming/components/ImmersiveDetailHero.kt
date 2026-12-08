package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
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
  overview: String? = null,
  techSummaryLine: String? = null,
  techBadges: List<String> = emptyList(),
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
    lerp(palette.primaryDark, Color(0xFF0A0A0D), 0.35f)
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

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(ambientColor),
  ) {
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

      // Apple TV-style smooth bottom gradient into ambient color
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.22f),
              0.24f to Color.Transparent,
              0.46f to Color.Transparent,
              0.70f to ambientColor.copy(alpha = 0.72f),
              0.88f to ambientColor.copy(alpha = 0.96f),
              1.0f to ambientColor,
            ),
          ),
      )

      topBar(Modifier.align(Alignment.TopCenter))

      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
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
            color = heroTextColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
          Button(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onPlayClick()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = pillContainerColor,
              contentColor = pillContentColor,
            ),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 0.dp),
            modifier = Modifier
              .height(48.dp)
              .widthIn(min = 180.dp, max = 260.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = playLabel,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (leadingActionIcon != null && onLeadingActionClick != null) {
            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLeadingActionClick()
              },
              shape = CircleShape,
              color = sideButtonColor,
              contentColor = heroTextColor,
              border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.16f)),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                  imageVector = leadingActionIcon,
                  contentDescription = leadingActionContentDescription,
                  modifier = Modifier.size(21.dp),
                )
              }
            }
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
              border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.16f)),
              modifier = Modifier.size(48.dp),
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

    // Overview with inline MORE pill + Compact Tech Badges row, fading into background
    val hasOverview = !overview.isNullOrBlank()
    val hasTechRow = !techSummaryLine.isNullOrBlank() || techBadges.isNotEmpty()
    if (hasOverview || hasTechRow) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              0.0f to ambientColor,
              0.72f to ambientColor.copy(alpha = 0.88f),
              1.0f to MaterialTheme.colorScheme.background,
            ),
          )
          .padding(horizontal = 20.dp)
          .padding(top = 4.dp, bottom = 18.dp),
      ) {
        if (hasOverview) {
          var isExpanded by remember { mutableStateOf(false) }
          var isTruncated by remember { mutableStateOf(false) }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .animateContentSize()
              .clickable(enabled = isTruncated || isExpanded) { isExpanded = !isExpanded },
          ) {
            Text(
              text = overview!!,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
              ),
              color = heroTextColor.copy(alpha = 0.86f),
              maxLines = if (isExpanded) Int.MAX_VALUE else 2,
              overflow = TextOverflow.Ellipsis,
              onTextLayout = { result ->
                if (!isExpanded) {
                  isTruncated = result.hasVisualOverflow
                }
              },
              modifier = Modifier.padding(end = if (!isExpanded && isTruncated) 54.dp else 0.dp),
            )
            if (isTruncated || isExpanded) {
              Surface(
                onClick = { isExpanded = !isExpanded },
                shape = CircleShape,
                color = heroTextColor.copy(alpha = 0.18f),
                contentColor = heroTextColor,
                modifier = Modifier.align(Alignment.BottomEnd),
              ) {
                Text(
                  text = if (isExpanded) "LESS" else "MORE",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                  ),
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            }
          }
        }

        if (hasTechRow) {
          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            modifier = Modifier
              .fillMaxWidth()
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
              .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
          ) {
            if (!techSummaryLine.isNullOrBlank()) {
              Text(
                text = techSummaryLine,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                ),
                color = heroTextColor.copy(alpha = 0.78f),
              )
            }
            techBadges.forEach { badge ->
              Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.45f)),
              ) {
                Text(
                  text = badge,
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                  ),
                  color = heroTextColor.copy(alpha = 0.85f),
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
              }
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
