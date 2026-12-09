package app.aryan447.mpvium.ui.streaming.components

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.math.abs
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import org.koin.compose.koinInject
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassFrostColor
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.glassSheen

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

    // Gradient Scrim overlays: in Glass theme, vignettes are replaced with clear liquid glass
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

/**
 * Full-bleed immersive swipeable hero carousel for the Home screen.
 * Uses a HorizontalPager with subtle image & content parallax, dynamic
 * artwork-matched bottom gradient, centered title/actions, and capsule dots.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StreamingHeroCarousel(
  seriesList: List<LocalSeries>,
  onPlayClick: (LocalSeries) -> Unit,
  onDetailsClick: (LocalSeries) -> Unit,
  modifier: Modifier = Modifier,
  heroHeight: Dp = Dp.Unspecified,
  previewArtworkBrush: Brush? = null,
) {
  if (seriesList.isEmpty()) return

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
      500.dp
    }
  }
  val haptic = LocalHapticFeedback.current
  val pagerState = rememberPagerState(pageCount = { seriesList.size })
  val backgroundColor = MaterialTheme.colorScheme.background
  val isDark = backgroundColor.luminance() < 0.5f
  val heroTextColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContainerColor = if (isDark) Color.White else Color(0xFF111114)
  val pillContentColor = if (isDark) Color(0xFF111114) else Color.White

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(resolvedHeroHeight),
  ) {
    HorizontalPager(
      state = pagerState,
      modifier = Modifier.fillMaxSize(),
    ) { page ->
      val series = seriesList[page]
      val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
      val fallbackVideo = series.nextEpisodeToWatch?.video ?: series.seasons.values.firstOrNull()?.firstOrNull()?.video
      val imageUrl = series.posterUrl ?: series.backdropUrl

      var loadedBitmap by remember(imageUrl, series.id) { mutableStateOf<Bitmap?>(null) }
      var resolvedAmbient by remember(imageUrl, series.id, isDark) { mutableStateOf(backgroundColor) }

      LaunchedEffect(loadedBitmap, isDark, backgroundColor) {
        val bmp = loadedBitmap ?: return@LaunchedEffect
        resolvedAmbient = extractHeroAmbientColor(bmp, isDark, backgroundColor)
      }

      val ambientColor by animateColorAsState(
        targetValue = resolvedAmbient,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "HomeHeroAmbientColor",
      )

      Box(
        modifier = Modifier
          .fillMaxSize()
          .clipToBounds()
          .clickable { onDetailsClick(series) },
      ) {
        if (previewArtworkBrush != null) {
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
            isSeries = true,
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

        // Centered title/logo, pill badge, metadata, and Play/Details buttons
        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = if (seriesList.size > 1) 42.dp else 20.dp)
            .graphicsLayer {
              translationX = -pageOffset * 48.dp.toPx()
              alpha = (1f - abs(pageOffset) * 1.15f).coerceIn(0f, 1f)
            },
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          val badgeLabel = when {
            series.lastWatchedEpisode != null && !series.lastWatchedEpisode.isWatched ->
              "Continue ${series.lastWatchedEpisode.formattedEpisodeTag}"
            series.seasonCount > 0 ->
              "${series.seasonCount} ${if (series.seasonCount == 1) "Season" else "Seasons"}"
            else -> null
          }
          if (badgeLabel != null) {
            Surface(
              shape = CircleShape,
              color = Color.Black.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            ) {
              Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
          }

          val titleLogoUrl = remember(series.id, series.logoUrl) { mutableStateOf(series.logoUrl) }
          LaunchedEffect(series.id, series.tmdbId, series.logoUrl) {
            if (titleLogoUrl.value == null && !isInspection && metadataRepository != null) {
              titleLogoUrl.value = metadataRepository.fetchTitleLogo(
                title = series.originalTitle ?: series.title,
                year = series.originalYear ?: series.year,
                isTv = true,
                tmdbId = series.tmdbId,
              )
            }
          }

          HeroTitleOrLogo(
            title = series.title,
            logoUrl = titleLogoUrl.value,
            textStyle = MaterialTheme.typography.headlineLarge.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = (-0.5).sp,
            ),
            textColor = heroTextColor,
          )

          val metadataParts = buildList {
            add("TV Show")
            series.year?.takeIf { it.isNotBlank() }?.let { add(it) }
            series.rating?.let { add("★ ${String.format("%.1f", it)}") }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = metadataParts.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = heroTextColor.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Spacer(modifier = Modifier.height(16.dp))

          val playActionLabel = when {
            series.lastWatchedEpisode != null && !series.lastWatchedEpisode.isWatched ->
              "Resume ${series.lastWatchedEpisode.formattedEpisodeTag}"
            series.nextEpisodeToWatch != null ->
              "Play ${series.nextEpisodeToWatch.formattedEpisodeTag}"
            else -> "Play Show"
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
          ) {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onPlayClick(series)
              },
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = pillContainerColor,
                contentColor = pillContentColor,
              ),
              contentPadding = PaddingValues(horizontal = 28.dp, vertical = 0.dp),
              modifier = Modifier
                .height(48.dp)
                .widthIn(min = 180.dp, max = 250.dp),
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

            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDetailsClick(series)
              },
              shape = CircleShape,
              color = heroTextColor.copy(alpha = 0.16f),
              contentColor = heroTextColor,
              border = BorderStroke(1.dp, heroTextColor.copy(alpha = 0.18f)),
              modifier = Modifier.size(48.dp),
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

    // Anchored capsule + dot page indicator
    if (seriesList.size > 1) {
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(seriesList.size) { index ->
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
                if (isSelected) heroTextColor else heroTextColor.copy(alpha = 0.38f),
              ),
          )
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
        seriesList = sampleSeries,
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
