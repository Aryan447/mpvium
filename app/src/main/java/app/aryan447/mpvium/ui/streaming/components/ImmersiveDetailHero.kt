package app.aryan447.mpvium.ui.streaming.components

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.domain.streaming.StreamingArtworkStore
import app.aryan447.mpvium.ui.components.IconTooltipBox
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.LocalGlassBackdrop
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.SharedHeroKeys
import app.aryan447.mpvium.ui.utils.isHeroScreenExiting
import app.aryan447.mpvium.ui.utils.renderInHeroOverlay
import app.aryan447.mpvium.ui.utils.sharedHeroBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * Full-bleed color-matched detail hero for Movies and TV Shows.
 * Extracts the poster's dominant color to tint the lower gradient fade and
 * overlays the centered title, metadata, and pill Play button cleanly over it.
 */
@OptIn(
  ExperimentalSharedTransitionApi::class,
  ExperimentalMaterial3ExpressiveApi::class,
  ExperimentalLayoutApi::class,
)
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
  sharedHeroKey: String? = null,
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
  logoUrl: String? = null,
  previewArtwork: ImageBitmap? = null,
  previewArtworkAlignment: Alignment = Alignment.Center,
  previewLogo: ImageBitmap? = null,
  previewAmbientColor: Color? = null,
  previewArtworkBrush: Brush? = null,
  initialOverviewExpanded: Boolean = false,
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val isExiting = isHeroScreenExiting()
  val backgroundColor = MaterialTheme.colorScheme.background
  val isDark = backgroundColor.luminance() < 0.5f

  var loadedBitmap by remember(imageUrl, fallbackVideo) { mutableStateOf<Bitmap?>(null) }
  var resolvedAmbient by remember(imageUrl, fallbackVideo, isDark) {
    mutableStateOf(previewAmbientColor ?: backgroundColor)
  }

  LaunchedEffect(loadedBitmap, isDark, backgroundColor, previewAmbientColor) {
    if (previewAmbientColor != null) {
      resolvedAmbient = previewAmbientColor
      return@LaunchedEffect
    }
    val bmp = loadedBitmap ?: return@LaunchedEffect
    resolvedAmbient = extractHeroAmbientColor(bmp, isDark, backgroundColor)
  }

  val ambientColor by animateColorAsState(
    targetValue = resolvedAmbient,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "DetailHeroAmbientColor",
  )
  onAmbientColorResolved?.invoke(ambientColor)

  val isGlass = LocalGlass.current
  val heroBackdrop = rememberGlassBackdrop()
  val chipGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
  val heroTextColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContainerColor = glassButtonContainerColor(MaterialTheme.colorScheme.primary)
  val pillContentColor = glassButtonContentColor(MaterialTheme.colorScheme.onPrimary)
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
      Box(
        modifier = Modifier
          .sharedHeroBounds(
            key = sharedHeroKey?.let(SharedHeroKeys::artwork),
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            zIndexInOverlay = 0f,
          )
          .fillMaxSize()
          .clipToBounds()
          .glassBackdropSource(heroBackdrop, enabled = isGlass),
      ) {
        if (previewArtwork != null) {
          Image(
            bitmap = previewArtwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = previewArtworkAlignment,
            modifier = Modifier.fillMaxSize(),
          )
        } else if (previewArtworkBrush != null) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(previewArtworkBrush),
          )
        } else {
          StreamingImage(
            url = imageUrl,
            fallbackVideo = fallbackVideo,
            isSeries = isSeries,
            contentScale = ContentScale.Crop,
            maxDimensionPx = maxOf(
              context.resources.displayMetrics.widthPixels,
              context.resources.displayMetrics.heightPixels,
            ),
            onBitmapLoaded = { loadedBitmap = it },
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Compact bottom gradient into ambient color (keeps artwork crisp)
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.18f),
                0.18f to Color.Transparent,
                0.62f to Color.Transparent,
                0.78f to ambientColor.copy(alpha = 0.58f),
                0.92f to ambientColor.copy(alpha = 0.92f),
                1.0f to ambientColor,
              ),
            ),
        )
      }

      CompositionLocalProvider(LocalGlassBackdrop provides heroBackdrop) {
        topBar(
          Modifier
            .align(Alignment.TopCenter)
            .renderInHeroOverlay(enabled = sharedHeroKey != null, zIndexInOverlay = 1f),
        )
      }
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        HeroTitleOrLogo(
          title = title,
          logoUrl = logoUrl,
          previewLogo = previewLogo,
          textStyle = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
          ),
          textColor = heroTextColor,
          modifier = Modifier.sharedHeroBounds(
            key = sharedHeroKey?.let(SharedHeroKeys::title),
            zIndexInOverlay = 1f,
          ),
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
            modifier = Modifier
              .sharedHeroBounds(
                key = sharedHeroKey?.let(SharedHeroKeys::metadata),
                zIndexInOverlay = 1f,
              )
              .fillMaxWidth(),
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier
            .sharedHeroBounds(
              key = sharedHeroKey?.let(SharedHeroKeys::actions),
              zIndexInOverlay = 1f,
            )
            .fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
          Button(
            onClick = {
              if (isExiting) return@Button
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onPlayClick()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isGlass) Color.Transparent else pillContainerColor,
              contentColor = pillContentColor,
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
              .weight(1f, fill = false)
              .sharedHeroBounds(
                key = sharedHeroKey?.let(SharedHeroKeys::playButton),
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                  contentScale = ContentScale.Fit,
                  alignment = Alignment.Center,
                ),
                zIndexInOverlay = 2f,
              )
              .height(48.dp)
              .widthIn(min = 140.dp, max = 260.dp)
              .glassChrome(
                state = heroBackdrop,
                style = chipGlassStyle,
                shape = CircleShape,
                enabled = isGlass,
                rim = true,
              ),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = playLabel,
              style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
              ),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (leadingActionIcon != null && onLeadingActionClick != null) {
            IconTooltipBox(tooltipText = leadingActionContentDescription) {
              Surface(
                onClick = {
                  if (isExiting) return@Surface
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onLeadingActionClick()
                },
                shape = CircleShape,
                color = if (isGlass) Color.Transparent else sideButtonColor,
                contentColor = heroTextColor,
                border = if (isGlass) null else BorderStroke(1.dp, heroTextColor.copy(alpha = 0.16f)),
                modifier = Modifier
                  .requiredSize(48.dp)
                  .glassChrome(
                    state = heroBackdrop,
                    style = chipGlassStyle,
                    shape = CircleShape,
                    enabled = isGlass,
                    rim = true,
                  ),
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
          }

          if (trailingActionIcon != null && onTrailingActionClick != null) {
            IconTooltipBox(tooltipText = trailingActionContentDescription) {
              Surface(
                onClick = {
                  if (isExiting) return@Surface
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onTrailingActionClick()
                },
                shape = CircleShape,
                color = if (isGlass) Color.Transparent else sideButtonColor,
                contentColor = heroTextColor,
                border = if (isGlass) null else BorderStroke(1.dp, heroTextColor.copy(alpha = 0.16f)),
                modifier = Modifier
                  .requiredSize(48.dp)
                  .glassChrome(
                    state = heroBackdrop,
                    style = chipGlassStyle,
                    shape = CircleShape,
                    enabled = isGlass,
                    rim = true,
                  ),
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

    // Overview with non-colliding MORE/LESS pill + Compact Tech Badges row, fading into background
    val hasOverview = !overview.isNullOrBlank()
    val hasTechRow = !techSummaryLine.isNullOrBlank() || techBadges.isNotEmpty()
    if (hasOverview || hasTechRow) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              0.0f to ambientColor,
              0.45f to ambientColor.copy(alpha = 0.68f),
              1.0f to backgroundColor,
            ),
          )
          .padding(horizontal = 20.dp)
          .padding(top = 4.dp, bottom = 16.dp),
      ) {
        if (hasOverview) {
          var isExpanded by remember { mutableStateOf(initialOverviewExpanded) }
          var isTruncated by remember { mutableStateOf(false) }
          var morePillWidthPx by remember { mutableIntStateOf(0) }
          val morePillEndPadding = with(density) {
            if (morePillWidthPx > 0) morePillWidthPx.toDp() + 8.dp else 56.dp
          }

          if (isExpanded) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable { isExpanded = false },
            ) {
              Text(
                text = overview!!,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 14.sp,
                  lineHeight = 20.sp,
                ),
                color = heroTextColor.copy(alpha = 0.86f),
              )
              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                onClick = { isExpanded = false },
                shape = CircleShape,
                color = if (isGlass) Color.Transparent else heroTextColor.copy(alpha = 0.18f),
                contentColor = heroTextColor,
                modifier = Modifier
                  .align(Alignment.End)
                  .glassChrome(
                    state = heroBackdrop,
                    style = chipGlassStyle,
                    shape = CircleShape,
                    enabled = isGlass,
                    rim = true,
                  ),
              ) {
                Text(
                  text = "LESS",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                  ),
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            }
          } else {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
                .clickable(enabled = isTruncated) { isExpanded = true },
            ) {
              Text(
                text = overview!!,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 14.sp,
                  lineHeight = 20.sp,
                ),
                color = heroTextColor.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                  isTruncated = result.hasVisualOverflow
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(end = if (isTruncated) morePillEndPadding else 0.dp),
              )
              if (isTruncated) {
                Surface(
                  onClick = { isExpanded = true },
                  shape = CircleShape,
                  color = if (isGlass) Color.Transparent else heroTextColor.copy(alpha = 0.18f),
                  contentColor = heroTextColor,
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .onSizeChanged { morePillWidthPx = it.width }
                    .glassChrome(
                      state = heroBackdrop,
                      style = chipGlassStyle,
                      shape = CircleShape,
                      enabled = isGlass,
                      rim = true,
                    ),
                ) {
                  Text(
                    text = "MORE",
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

/**
 * Renders the official transparent title-logo image when available and decoded,
 * falling back seamlessly to styled text while loading or when unavailable.
 */
internal fun formatRemainingDuration(remainingMin: Long): String {
  val clamped = remainingMin.coerceAtLeast(1L)
  val hours = clamped / 60L
  val mins = clamped % 60L
  return when {
    hours > 0L && mins > 0L -> "${hours}h ${mins}m"
    hours > 0L -> "${hours}h"
    else -> "${mins}m"
  }
}

@Composable
internal fun HeroTitleOrLogo(
  title: String,
  logoUrl: String?,
  textStyle: TextStyle,
  textColor: Color,
  modifier: Modifier = Modifier,
  previewLogo: ImageBitmap? = null,
) {
  val artworkStore = if (LocalInspectionMode.current) null else koinInject<StreamingArtworkStore>()
  var logoLoaded by remember(logoUrl) {
    mutableStateOf(
      !logoUrl.isNullOrBlank() && artworkStore?.getFromMemory(logoUrl, 600) != null,
    )
  }

  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    if (previewLogo != null) {
      Image(
        bitmap = previewLogo,
        contentDescription = title,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .widthIn(max = 280.dp)
          .heightIn(max = 84.dp)
          .fillMaxWidth(),
      )
      return@Box
    }
    Text(
      text = title,
      style = textStyle,
      color = textColor,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.alpha(if (logoLoaded && !logoUrl.isNullOrBlank()) 0f else 1f),
    )
    if (!logoUrl.isNullOrBlank()) {
      StreamingImage(
        url = logoUrl,
        contentScale = ContentScale.Fit,
        contentDescription = title,
        maxDimensionPx = 600,
        showPlaceholder = false,
        onBitmapLoaded = { logoLoaded = true },
        modifier = Modifier
          .widthIn(max = 280.dp)
          .heightIn(max = 84.dp)
          .fillMaxWidth(),
      )
    }
  }
}

/**
 * Extracts a deep, artwork-matched ambient background color from the bottom
 * region of the hero bitmap so the gradient blends seamlessly without turning
 * into a washed-out light-grey fog.
 */
internal suspend fun extractHeroAmbientColor(
  bitmap: Bitmap,
  isDark: Boolean,
  fallback: Color,
): Color = withContext(Dispatchers.Default) {
  runCatching {
    val startY = (bitmap.height * 0.55f).toInt().coerceIn(0, (bitmap.height - 1).coerceAtLeast(0))
    val regionHeight = (bitmap.height - startY).coerceAtLeast(1)
    val palette = if (bitmap.width > 0 && regionHeight >= 4) {
      Palette.from(bitmap)
        .setRegion(0, startY, bitmap.width, bitmap.height)
        .maximumColorCount(12)
        .generate()
    } else {
      Palette.from(bitmap).maximumColorCount(12).generate()
    }

    val swatch = if (isDark) {
      palette.darkVibrantSwatch
        ?: palette.darkMutedSwatch
        ?: palette.dominantSwatch
        ?: palette.mutedSwatch
        ?: palette.vibrantSwatch
    } else {
      palette.lightMutedSwatch
        ?: palette.lightVibrantSwatch
        ?: palette.dominantSwatch
        ?: palette.mutedSwatch
    } ?: return@withContext fallback

    val raw = Color(swatch.rgb)
    if (isDark) {
      val lum = raw.luminance()
      when {
        lum > 0.25f -> lerp(raw, Color(0xFF0A0A0D), 0.72f)
        lum > 0.10f -> lerp(raw, Color(0xFF0A0A0D), 0.45f)
        else -> lerp(raw, Color(0xFF0A0A0D), 0.20f)
      }
    } else {
      lerp(raw, Color(0xFFF4F4F7), 0.70f)
    }
  }.getOrDefault(fallback)
}

@Composable
private fun previewDetailHeroHeight(): Dp {
  val config = LocalConfiguration.current
  val isTv = (config.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
  val isTablet = config.screenWidthDp >= 600
  val isLandscape = config.screenWidthDp > config.screenHeightDp
  return when {
    isTv -> 310.dp
    isTablet && isLandscape -> 360.dp
    else -> 420.dp
  }
}

@Preview(name = "Phone", showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 640)
@Preview(name = "10\" Tablet", showBackground = true, backgroundColor = 0xFF000000, widthDp = 1280, heightDp = 800)
@Preview(
  name = "TV",
  showBackground = true,
  backgroundColor = 0xFF000000,
  widthDp = 960,
  heightDp = 540,
  uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
)
@Composable
private fun ImmersiveDetailHeroCollapsedPreview() {
  MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = true,
        title = "Severance",
        metadataLine = "TV Show · Thriller · Mystery",
        playLabel = "Play S01E01",
        onPlayClick = {},
        heroHeight = previewDetailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "Mark leads a team of office workers whose memories have been surgically divided between their work and personal lives.",
        techSummaryLine = "2022 · 57 min · 2 Seasons · ★ 8.7",
        techBadges = listOf("4K", "HDR", "EAC3"),
        topBar = {},
        previewAmbientColor = Color(0xFF0A1927),
        previewArtworkBrush = Brush.verticalGradient(
          colors = listOf(Color(0xFF1D4463), Color(0xFF102A40), Color(0xFF0A1927)),
        ),
      )
    }
  }
}

@Preview(name = "Phone", showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 680)
@Preview(name = "10\" Tablet", showBackground = true, backgroundColor = 0xFF000000, widthDp = 1280, heightDp = 800)
@Preview(
  name = "TV",
  showBackground = true,
  backgroundColor = 0xFF000000,
  widthDp = 960,
  heightDp = 540,
  uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
)
@Composable
private fun ImmersiveDetailHeroExpandedPreview() {
  MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = true,
        title = "The Walking Dead",
        metadataLine = "TV Show · Drama · Horror",
        playLabel = "Play S01E03",
        onPlayClick = {},
        heroHeight = previewDetailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "Sheriff's deputy Rick Grimes awakens from a coma to find a post-apocalyptic world dominated by flesh-eating zombies. He sets out to find his family and encounters many other survivors along the way.",
        techSummaryLine = "2010 · 45:11 · 1 Season · ★ 8.1",
        techBadges = listOf("HD"),
        topBar = {},
        previewAmbientColor = Color(0xFF19221A),
        previewArtworkBrush = Brush.verticalGradient(
          colors = listOf(Color(0xFF5D6249), Color(0xFF393E2F), Color(0xFF19221A)),
        ),
        initialOverviewExpanded = true,
      )
    }
  }
}

@Preview(name = "Phone", showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 640)
@Preview(name = "10\" Tablet", showBackground = true, backgroundColor = 0xFF000000, widthDp = 1280, heightDp = 800)
@Preview(
  name = "TV",
  showBackground = true,
  backgroundColor = 0xFF000000,
  widthDp = 960,
  heightDp = 540,
  uiMode = Configuration.UI_MODE_TYPE_TELEVISION,
)
@Composable
private fun ImmersiveDetailHeroWarmPreview() {
  MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = true,
        title = "PLUR1BUS",
        metadataLine = "TV Show · Drama · Sci-Fi",
        playLabel = "Play S01E01",
        onPlayClick = {},
        heroHeight = previewDetailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "The most miserable person on Earth must save the world from happiness.",
        techSummaryLine = "2025 · 56 min",
        techBadges = listOf("4K", "DV"),
        topBar = {},
        previewAmbientColor = Color(0xFF5E4E14),
        previewArtworkBrush = Brush.verticalGradient(
          colors = listOf(Color(0xFFE7CE1A), Color(0xFFB59B1B), Color(0xFF5E4E14)),
        ),
      )
    }
  }
}
