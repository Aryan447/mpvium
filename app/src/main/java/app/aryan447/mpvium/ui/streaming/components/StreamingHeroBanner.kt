package app.aryan447.mpvium.ui.streaming.components

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.isActive
import kotlin.math.abs
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.ui.components.IconTooltipBox
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import org.koin.compose.koinInject
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.AuraThemeManager
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFrostColor
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.glassSheen
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.SharedHeroKeys
import app.aryan447.mpvium.ui.utils.isHeroScreenExiting
import app.aryan447.mpvium.ui.utils.renderInHeroOverlay
import app.aryan447.mpvium.ui.utils.sharedHeroBounds

@Composable
fun StreamingHeroBanner(
  series: LocalSeries,
  onPlayClick: () -> Unit,
  onDetailsClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val fallbackVideo = series.nextEpisodeToWatch?.video ?: series.seasons.values.firstOrNull()?.firstOrNull()?.video
  val backdropUrl = series.backdropUrl ?: series.posterUrl
  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val metadataRepository = if (isInspection) null else koinInject<StreamingMetadataRepository>()
  val haptic = LocalHapticFeedback.current
  val isCinema = LocalAppTheme.current == AppTheme.Cinema
  val isGlass = LocalGlass.current
  val dark = isSystemInDarkTheme()
  val chipFrost = glassFrostColor(isDark = dark, kind = GlassKind.Chip)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(360.dp)
      .then(if (isCinema) Modifier.cinemaFilmStrip(enabled = true) else Modifier)
  ) {
    // Backdrop Image
    StreamingImage(
      url = backdropUrl,
      fallbackVideo = fallbackVideo,
      isSeries = true,
      contentScale = ContentScale.Crop,
      maxDimensionPx = maxOf(context.resources.displayMetrics.widthPixels, context.resources.displayMetrics.heightPixels),
      modifier = Modifier.fillMaxSize(),
    )

    // Gradient Scrim overlays: in Glass theme, vignettes are replaced with clear glass
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          if (isGlass) {
            Brush.verticalGradient(
              0.0f to Color.Transparent,
              0.65f to Color.Transparent,
              0.90f to MaterialTheme.colorScheme.background.copy(alpha = 0.50f),
              1.0f to MaterialTheme.colorScheme.background,
            )
          } else {
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.25f),
              0.4f to Color.Black.copy(alpha = 0.40f),
              0.8f to MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
              1.0f to MaterialTheme.colorScheme.background,
            )
          }
        )
    )
    if (!isGlass) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              0.0f to Color.Black.copy(alpha = 0.35f),
              0.15f to Color.Transparent,
              0.85f to Color.Transparent,
              1.0f to Color.Black.copy(alpha = 0.35f),
            )
          )
      )
    }

    // Content Overlay
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
      // Featured kicker
      Text(
        text = "FEATURED TV SHOWS",
        style = MaterialTheme.typography.labelSmall.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = 3.sp,
        ),
        color = MaterialTheme.colorScheme.primary,
      )

      Spacer(modifier = Modifier.height(6.dp))

      // Badges Row
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Season count pill
        Surface(
          color = if (isGlass) chipFrost else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
          shape = RoundedCornerShape(6.dp),
          border = if (isGlass) BorderStroke(1.dp, glassRimColor(dark)) else null,
        ) {
          Text(
            text = "${series.seasonCount} ${if (series.seasonCount == 1) "Season" else "Seasons"}",
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 11.sp,
            ),
            color = glassButtonContentColor(MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }

        // Content rating badge (e.g. TV-MA, PG-13)
        if (!series.contentRating.isNullOrBlank()) {
          ContentRatingBadge(
            rating = series.contentRating,
            contentColor = glassButtonContentColor(MaterialTheme.colorScheme.onSurface),
            containerColor = if (isGlass) chipFrost else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            borderColor = if (isGlass) glassRimColor(dark) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          )
        }

        // Year pill
        if (!series.year.isNullOrBlank()) {
          Surface(
            color = if (isGlass) chipFrost else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            border = if (isGlass) BorderStroke(1.dp, glassRimColor(dark)) else null,
          ) {
            Text(
              text = series.year,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
              ),
              color = glassButtonContentColor(MaterialTheme.colorScheme.onSurface),
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }

        // Resolution / Quality chip
        fallbackVideo?.resolution?.takeIf { it != "--" }?.let { resolution ->
          val displayRes = resolution.substringBefore("@")
          Surface(
            color = if (isGlass) chipFrost else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            shape = RoundedCornerShape(6.dp),
            border = if (isGlass) BorderStroke(1.dp, glassRimColor(dark)) else null,
          ) {
            Text(
              text = displayRes,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
              ),
              color = glassButtonContentColor(MaterialTheme.colorScheme.onPrimaryContainer),
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Series Title
      Text(
        text = series.title,
        style = MaterialTheme.typography.headlineMedium.copy(
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = (-0.5).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      // Overview / Synopsis
      val overviewText = series.overview ?: series.nextEpisodeToWatch?.let {
        "Next: ${it.formattedEpisodeTag} • ${it.displayTitle}"
      } ?: "${series.totalEpisodes} episodes available"

      Text(
        text = overviewText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
      )

      // Series progress (streaming-style resume bar)
      val seriesProgress = series.progressPercentage
      if (seriesProgress > 0f && seriesProgress < 1f) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(4.dp)
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(seriesProgress)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary),
            )
          }
          Text(
            text = "${series.watchedEpisodesCount}/${series.totalEpisodes}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Action Buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val playActionLabel = when {
          series.lastWatchedEpisode != null && !series.lastWatchedEpisode.isWatched -> {
            "Resume ${series.lastWatchedEpisode.formattedEpisodeTag}"
          }
          series.nextEpisodeToWatch != null -> {
            "Play ${series.nextEpisodeToWatch.formattedEpisodeTag}"
          }
          else -> "Play Show"
        }

        Button(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onPlayClick()
          },
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .glassSheen(RoundedCornerShape(12.dp), isGlass),
          colors = ButtonDefaults.buttonColors(
            containerColor = glassButtonContainerColor(MaterialTheme.colorScheme.primary),
            contentColor = glassButtonContentColor(MaterialTheme.colorScheme.onPrimary),
          ),
          shape = RoundedCornerShape(12.dp),
          border = if (isGlass) BorderStroke(1.dp, glassRimColor(dark)) else null,
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = playActionLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        FilledTonalButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onDetailsClick()
          },
          modifier = Modifier
            .height(44.dp)
            .glassSheen(RoundedCornerShape(12.dp), isGlass),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = glassButtonContainerColor(MaterialTheme.colorScheme.secondaryContainer),
            contentColor = glassButtonContentColor(MaterialTheme.colorScheme.onSecondaryContainer),
          ),
          border = if (isGlass) BorderStroke(1.dp, glassRimColor(dark)) else null,
        ) {
          Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Details",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          )
        }
      }
    }
  }
}

sealed interface FeaturedHeroItem {
  val key: String
  val seriesId: String?
  val title: String
  val originalTitle: String?
  val year: String?
  val originalYear: String?
  val rating: Float?
  val contentRating: String?
  val tmdbId: Int?
  val logoUrl: String?
  val imageUrl: String?
  val fallbackVideo: app.aryan447.mpvium.domain.media.model.Video?
  val isSeries: Boolean
  val typeLabel: String
  val playActionLabel: String

  data class Series(val series: LocalSeries) : FeaturedHeroItem {
    override val key: String get() = "series_${series.id}"
    override val seriesId: String get() = series.id
    override val title: String get() = series.title
    override val originalTitle: String? get() = series.originalTitle
    override val year: String? get() = series.year
    override val originalYear: String? get() = series.originalYear
    override val rating: Float? get() = series.rating
    override val contentRating: String? get() = series.contentRating
    override val tmdbId: Int? get() = series.tmdbId
    override val logoUrl: String? get() = series.logoUrl
    override val imageUrl: String? get() = series.backdropUrl ?: series.posterUrl
    override val fallbackVideo: app.aryan447.mpvium.domain.media.model.Video?
      get() = series.nextEpisodeToWatch?.video ?: series.seasons.values.firstOrNull()?.firstOrNull()?.video
    override val isSeries: Boolean get() = true
    override val typeLabel: String get() = "TV Show"
    override val playActionLabel: String
      get() = when {
        series.lastWatchedEpisode != null && !series.lastWatchedEpisode.isWatched ->
          "Resume ${series.lastWatchedEpisode.formattedEpisodeTag}"
        series.nextEpisodeToWatch != null ->
          "Play ${series.nextEpisodeToWatch.formattedEpisodeTag}"
        else -> "Play Show"
      }
  }

  data class Movie(val movie: LocalMovie) : FeaturedHeroItem {
    override val key: String get() = "movie_${movie.video.id}"
    override val seriesId: String? get() = null
    override val title: String get() = movie.title
    override val originalTitle: String? get() = movie.originalTitle
    override val year: String? get() = movie.year
    override val originalYear: String? get() = movie.originalYear
    override val rating: Float? get() = movie.rating
    override val contentRating: String? get() = movie.contentRating
    override val tmdbId: Int? get() = movie.tmdbId
    override val logoUrl: String? get() = movie.logoUrl
    override val imageUrl: String? get() = movie.backdropUrl ?: movie.posterUrl
    override val fallbackVideo: app.aryan447.mpvium.domain.media.model.Video get() = movie.video
    override val isSeries: Boolean get() = false
    override val typeLabel: String get() = "Movie"
    override val playActionLabel: String
      get() {
        val isResumable = !movie.isWatched && movie.progressPercentage > 0f && movie.video.duration > 0L
        return if (isResumable) {
          val watchedMs = (movie.video.duration * (movie.progressPercentage / 100f)).toLong()
          val remainingMin = ((movie.video.duration - watchedMs) / 60_000L).coerceAtLeast(1L)
          "Resume · ${formatRemainingDuration(remainingMin)} left"
        } else {
          "Play Movie"
        }
      }
  }
}

private var heroAutoAdvanceStoppedByUser = false

/**
 * Full-bleed immersive swipeable hero carousel for the Home screen.
 * Uses a HorizontalPager with subtle image & content parallax, dynamic
 * artwork-matched bottom gradient, centered title/actions, and capsule dots.
 */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StreamingHeroCarousel(
  items: List<FeaturedHeroItem>,
  onPlayClick: (FeaturedHeroItem) -> Unit,
  onDetailsClick: (FeaturedHeroItem) -> Unit,
  modifier: Modifier = Modifier,
  heroHeight: Dp = Dp.Unspecified,
  previewArtwork: ImageBitmap? = null,
  previewArtworkAlignment: Alignment = Alignment.Center,
  previewLogo: ImageBitmap? = null,
  previewArtworkBrush: Brush? = null,
  showRating: Boolean = false,
) {
  if (items.isEmpty()) return

  val context = LocalContext.current
  val isInspection = LocalInspectionMode.current
  val metadataRepository = if (isInspection) null else koinInject<StreamingMetadataRepository>()
  val configuration = LocalConfiguration.current
  val resolvedHeroHeight = if (heroHeight != Dp.Unspecified) {
    heroHeight
  } else {
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    if (configuration.screenWidthDp >= 600 && isLandscape) {
      (configuration.screenHeightDp * 0.62f).dp.coerceIn(320.dp, 460.dp)
    } else {
      540.dp
    }
  }
  val isExiting = isHeroScreenExiting()
  val haptic = LocalHapticFeedback.current
  val pagerState = rememberPagerState(pageCount = { items.size })
  // Remember which item is showing, not just its page index, so coming back from a
  // detail screen lands on the same banner. Effects restart whenever Home re-enters
  // composition, so an unconditional reset here would always jump to the first one.
  var shownItemKey by rememberSaveable { mutableStateOf<String?>(null) }
  val currentItems by rememberUpdatedState(items)
  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.settledPage }.collect { page ->
      currentItems.getOrNull(page)?.key?.let { shownItemKey = it }
    }
  }
  val itemKeys = remember(items) { items.map { it.key } }
  LaunchedEffect(itemKeys) {
    // Follow the shown item if the list was rebuilt (e.g. a newly played title moved
    // to the front); fall back to the first banner only when it is gone.
    val target = shownItemKey?.let(itemKeys::indexOf)?.takeIf { it >= 0 } ?: 0
    if (pagerState.currentPage != target) {
      pagerState.scrollToPage(target)
    }
  }
  var autoAdvanceEnabled by remember { mutableStateOf(!heroAutoAdvanceStoppedByUser) }
  val autoAdvanceProgress = remember { Animatable(0f) }
  LaunchedEffect(pagerState) {
    pagerState.interactionSource.interactions.collect { interaction ->
      if (interaction is DragInteraction.Start) {
        heroAutoAdvanceStoppedByUser = true
        autoAdvanceEnabled = false
      }
    }
  }
  LaunchedEffect(autoAdvanceEnabled, items.size, isInspection) {
    if (isInspection || items.size <= 1 || !autoAdvanceEnabled) {
      autoAdvanceProgress.snapTo(0f)
      return@LaunchedEffect
    }
    while (isActive && autoAdvanceEnabled) {
      autoAdvanceProgress.snapTo(0f)
      autoAdvanceProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 5_000, easing = LinearEasing),
      )
      if (!autoAdvanceEnabled) break
      val nextPage = (pagerState.currentPage + 1) % items.size
      pagerState.animateScrollToPage(nextPage)
    }
  }
  val isAuraTheme = LocalAppTheme.current == AppTheme.Aura
  val activeFeaturedArtwork = items.getOrNull(pagerState.currentPage)?.imageUrl
  DisposableEffect(activeFeaturedArtwork, isAuraTheme, isInspection) {
    if (isAuraTheme && !isInspection && !activeFeaturedArtwork.isNullOrBlank()) {
      AuraThemeManager.setFeaturedArtwork(activeFeaturedArtwork)
    }
    onDispose {
      if (!activeFeaturedArtwork.isNullOrBlank()) {
        AuraThemeManager.clearFeaturedArtwork(activeFeaturedArtwork)
      }
    }
  }
  val backgroundColor = MaterialTheme.colorScheme.background
  val isDark = backgroundColor.luminance() < 0.5f
  val isGlass = LocalGlass.current
  val chipGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
  val heroTextColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContainerColor = glassButtonContainerColor(MaterialTheme.colorScheme.primary)
  val pillContentColor = glassButtonContentColor(MaterialTheme.colorScheme.onPrimary)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(resolvedHeroHeight),
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val item = items[page]
      val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
      val fallbackVideo = item.fallbackVideo
      val imageUrl = item.imageUrl

      var loadedBitmap by remember(imageUrl, item.key) { mutableStateOf<Bitmap?>(null) }
      var resolvedAmbient by remember(imageUrl, item.key, isDark) { mutableStateOf(backgroundColor) }

      LaunchedEffect(loadedBitmap, isDark, backgroundColor) {
        val bmp = loadedBitmap ?: return@LaunchedEffect
        resolvedAmbient = extractHeroAmbientColor(bmp, isDark, backgroundColor)
      }

      val ambientColor by animateColorAsState(
        targetValue = resolvedAmbient,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "HomeHeroAmbientColor",
      )

      val heroBackdrop = rememberGlassBackdrop()

      Box(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds()
          .clickable {
            if (!isExiting) onDetailsClick(item)
          },
      ) {
        Box(
          modifier = Modifier
            .sharedHeroBounds(
              key = SharedHeroKeys.artwork(item.key),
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
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  translationX = pageOffset * size.width * 0.25f
                },
            )
          } else if (previewArtworkBrush != null) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  translationX = pageOffset * size.width * 0.25f
                }
                .background(previewArtworkBrush),
            )
          } else {
            StreamingImage(
              url = imageUrl,
              fallbackVideo = fallbackVideo,
              isSeries = item.isSeries,
              contentScale = ContentScale.Crop,
              maxDimensionPx = maxOf(
                context.resources.displayMetrics.widthPixels,
                context.resources.displayMetrics.heightPixels,
              ),
              onBitmapLoaded = { loadedBitmap = it },
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  translationX = pageOffset * size.width * 0.25f
                },
            )
          }

          // Compact bottom gradient into background
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.0f to Color.Black.copy(alpha = 0.22f),
                  0.18f to Color.Transparent,
                  0.60f to Color.Transparent,
                  0.78f to ambientColor.copy(alpha = 0.62f),
                  0.92f to ambientColor.copy(alpha = 0.92f),
                  1.0f to backgroundColor,
                ),
              ),
          )
        }

        // Centered title/logo, pill badge, metadata, and Play/Details buttons
        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = if (items.size > 1) 42.dp else 20.dp)
            .graphicsLayer {
              translationX = -pageOffset * 48.dp.toPx()
              alpha = (1f - abs(pageOffset) * 1.15f).coerceIn(0f, 1f)
            },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          val titleLogoUrl = remember(item.key, item.logoUrl) {
            mutableStateOf(
              item.logoUrl ?: metadataRepository?.getCachedTitleLogo(
                title = item.originalTitle ?: item.title,
                year = item.originalYear ?: item.year,
                isTv = item.isSeries,
                tmdbId = item.tmdbId,
                seriesId = item.seriesId,
              ),
            )
          }
          LaunchedEffect(item.key, item.tmdbId, item.logoUrl) {
            if (titleLogoUrl.value.isNullOrBlank() && !isInspection && metadataRepository != null) {
              titleLogoUrl.value = metadataRepository.fetchTitleLogo(
                title = item.originalTitle ?: item.title,
                year = item.originalYear ?: item.year,
                isTv = item.isSeries,
                tmdbId = item.tmdbId,
                seriesId = item.seriesId,
              )
            }
          }

          HeroTitleOrLogo(
            title = item.title,
            logoUrl = titleLogoUrl.value,
            previewLogo = previewLogo,
            textStyle = MaterialTheme.typography.headlineLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.5).sp,
            ),
            textColor = heroTextColor,
            modifier = Modifier.sharedHeroBounds(
              key = SharedHeroKeys.title(item.key),
              zIndexInOverlay = 1f,
            ),
          )

          val metadataParts = buildList {
            add(item.typeLabel)
            item.year?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (showRating) {
              item.rating?.takeIf { it > 0f }?.let { add("★ ${String.format(java.util.Locale.US, "%.1f", it)}") }
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .sharedHeroBounds(
                key = SharedHeroKeys.metadata(item.key),
                zIndexInOverlay = 1f,
              )
              .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          ) {
            item.contentRating?.takeIf { it.isNotBlank() }?.let { cert ->
              ContentRatingBadge(
                rating = cert,
                contentColor = heroTextColor,
              )
            }
            Text(
              text = metadataParts.joinToString(" · "),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
              color = heroTextColor.copy(alpha = 0.85f),
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          val playActionLabel = item.playActionLabel

          Row(
            modifier = Modifier
              .sharedHeroBounds(
                key = SharedHeroKeys.actions(item.key),
                zIndexInOverlay = 1f,
              )
              .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
          ) {
            Button(
              onClick = {
                if (isExiting) return@Button
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onPlayClick(item)
              },
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = if (isGlass) Color.Transparent else pillContainerColor,
                contentColor = pillContentColor,
              ),
              contentPadding = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
              modifier = Modifier
                .sharedHeroBounds(
                  key = SharedHeroKeys.playButton(item.key),
                  resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                  ),
                  zIndexInOverlay = 2f,
                )
                .height(48.dp)
                .widthIn(min = 180.dp, max = 250.dp)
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
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = playActionLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            IconTooltipBox(tooltipText = "Details") {
              Surface(
                onClick = {
                  if (isExiting) return@Surface
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  onDetailsClick(item)
                },
                shape = CircleShape,
                color = if (isGlass) Color.Transparent else heroTextColor.copy(alpha = 0.16f),
                contentColor = heroTextColor,
                border = if (isGlass) null else BorderStroke(1.dp, heroTextColor.copy(alpha = 0.18f)),
                modifier = Modifier
                  .size(48.dp)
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
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Details",
                    modifier = Modifier.size(22.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Anchored capsule + dot page indicator
    if (items.size > 1) {
      val indicatorBackdrop = rememberGlassBackdrop()
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .renderInHeroOverlay(zIndexInOverlay = 1f)
          .padding(bottom = 14.dp)
          .glassChrome(
            state = indicatorBackdrop,
            style = chipGlassStyle,
            shape = CircleShape,
            enabled = isGlass,
            rim = true,
          )
          .then(
            if (isGlass) Modifier.padding(horizontal = 10.dp, vertical = 5.dp) else Modifier,
          ),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(items.size) { index ->
          val isSelected = index == pagerState.currentPage
          val dotWidth by animateDpAsState(
            targetValue = if (isSelected) 22.dp else 6.dp,
            label = "HeroDotWidth",
          )
          Box(
            modifier = Modifier
              .width(dotWidth)
              .height(6.dp)
              .clip(CircleShape)
              .background(
                when {
                  isSelected && !autoAdvanceEnabled -> heroTextColor
                  isSelected -> heroTextColor.copy(alpha = 0.32f)
                  else -> heroTextColor.copy(alpha = 0.38f)
                },
              ),
          ) {
            if (isSelected && autoAdvanceEnabled) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(fraction = autoAdvanceProgress.value.coerceIn(0f, 1f))
                  .clip(CircleShape)
                  .background(heroTextColor),
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Phone", showBackground = true, backgroundColor = 0xFF000000, widthDp = 412, heightDp = 820)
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
private fun StreamingHeroCarouselPreview() {
  val sampleSeries = listOf(
    LocalSeries(
      id = "the-studio",
      title = "The Studio",
      year = "2025",
      rating = 8.4f,
      totalEpisodes = 10,
      watchedEpisodesCount = 2,
      seasons = mapOf(1 to emptyList()),
    ),
    LocalSeries(
      id = "severance",
      title = "Severance",
      year = "2022",
      rating = 8.7f,
      totalEpisodes = 19,
      watchedEpisodesCount = 9,
      seasons = mapOf(1 to emptyList(), 2 to emptyList()),
    ),
    LocalSeries(
      id = "slow-horses",
      title = "Slow Horses",
      year = "2022",
      rating = 8.2f,
      totalEpisodes = 24,
      watchedEpisodesCount = 0,
      seasons = mapOf(1 to emptyList(), 2 to emptyList(), 3 to emptyList(), 4 to emptyList()),
    ),
    LocalSeries(
      id = "silo",
      title = "Silo",
      year = "2023",
      rating = 8.1f,
      totalEpisodes = 20,
      watchedEpisodesCount = 5,
      seasons = mapOf(1 to emptyList(), 2 to emptyList()),
    ),
  )
  MaterialTheme(colorScheme = darkColorScheme(background = Color.Black)) {
    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
      StreamingHeroCarousel(
        items = sampleSeries.map { FeaturedHeroItem.Series(it) },
        onPlayClick = {},
        onDetailsClick = {},
        previewArtworkBrush = Brush.verticalGradient(
          colors = listOf(Color(0xFF6B532B), Color(0xFF3E2E14), Color(0xFF140F07)),
        ),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = "Shows  ›",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        modifier = Modifier.padding(horizontal = 20.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        sampleSeries.forEach { series ->
          SeriesPosterCard(
            series = series,
            onClick = {},
          )
        }
      }
    }
  }
}
