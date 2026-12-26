package app.aryan447.mpvium.screenshots

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.preferences.BottomNavLabels
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.ui.browser.MainBottomBarPreviewLayout
import app.aryan447.mpvium.ui.browser.MainTab
import app.aryan447.mpvium.ui.browser.components.MediaLayoutToggle
import app.aryan447.mpvium.ui.player.controls.ModernPlayerControlsPreviewLayout
import app.aryan447.mpvium.ui.streaming.components.ImmersiveDetailHero
import app.aryan447.mpvium.ui.streaming.components.MoviePosterCard
import app.aryan447.mpvium.ui.streaming.components.StreamingHeroCarousel
import app.aryan447.mpvium.ui.streaming.series.ImmersiveEpisodeCard
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Headless JVM Roborazzi showcase suite rendering REAL mpvium production composables:
 * - [StreamingHeroCarousel] (with FeaturedHeroItem.Movie + official transparent Metahub logos)
 * - [MoviePosterCard] inside [LazyRow]
 * - [MainBottomBarPreviewLayout] (exact MainScreen bottom navigation pill)
 * - [NavigationRail] / [NavigationRailItem] (exact MainScreen TV navigation rail)
 * - [ImmersiveDetailHero] + MovieDetail MediaInfo card & SeriesDetail Season/ImmersiveEpisodeCard
 * - [ModernPlayerControlsPreviewLayout] (exact Modern player HUD: Close/PiP pill, SeekUndoPill,
 *   Volume capsule + Brightness icon, Center transport, PlayerTitleTextOrLogo, Actions pill,
 *   IntroSkipChip, Glow seekbar & timers)
 *
 * Run via GitHub Actions (`.github/workflows/screenshots.yml`) or:
 * `./gradlew recordRoborazziStandardDebug --tests "app.aryan447.mpvium.screenshots.*"`
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShowcaseScreenshotsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_homeHero() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealPhoneHomeShowcase()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-dark-default-home.png")
  }

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_movieDetail() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealBigBuckBunnyDetail(portraitCrop = true)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-movie-showcase.png")
  }

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_seriesDetail() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealCosmosLaundromatSeriesDetail(spoilerFree = false)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-series-detail.png")
  }

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_seriesDetailSpoilerFree() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealCosmosLaundromatSeriesDetail(spoilerFree = true)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-series-spoiler-free.png")
  }

  @Test
  @Config(qualifiers = "w840dp-h390dp-land-xhdpi")
  fun phone_playerHud() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealFullPlayerShowcase(
          frame = ShowcaseFixtures.bigBuckBunnyPlayer ?: ShowcaseFixtures.bigBuckBunnyBackdrop,
          fallbackBrush = ShowcaseFixtures.bigBuckBunnyBrush,
          title = "Big Buck Bunny",
          logoUrl = ShowcaseFixtures.bigBuckBunnyLogoUrl,
          previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
          seekUndoDeltaSeconds = 30,
          skipChipLabel = null,
          skipChipCountdownSeconds = null,
          showBottomActionsPill = true,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-player.png")
  }

  @Test
  @Config(qualifiers = "w840dp-h390dp-land-xhdpi")
  fun phone_playerSkipNext() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealFullPlayerShowcase(
          frame = ShowcaseFixtures.cosmosLaundromatBackdrop,
          fallbackBrush = ShowcaseFixtures.cosmosLaundromatBrush,
          title = "Cosmos Laundromat",
          subtitle = "S01E01 · First Cycle",
          logoUrl = ShowcaseFixtures.cosmosLaundromatLogoUrl,
          previewLogo = ShowcaseFixtures.cosmosLaundromatLogo,
          positionSeconds = 698f,
          durationSeconds = 730f,
          seekUndoDeltaSeconds = 30,
          skipChipLabel = "Next episode",
          skipChipCountdownSeconds = 3,
          showBottomActionsPill = false,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-player-skip-intro.png")
  }

  @Test
  @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
  fun tablet_homeHero() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealWideHomeShowcase(showTvRail = false, cardCount = 6, cardWidthDp = 180)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tablet-home.png")
  }

  @Test
  @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
  fun tablet_movieDetail() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealBigBuckBunnyDetail(portraitCrop = false)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tablet-detail.png")
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch")
  fun tv_homeHero() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = true) {
        RealWideHomeShowcase(showTvRail = true, cardCount = 6, cardWidthDp = 128)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-home.png")
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch")
  fun tv_movieDetail() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = true) {
        RealBigBuckBunnyDetail(portraitCrop = false)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-movie-showcase.png")
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch")
  fun tv_playerHud() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = true) {
        RealFullPlayerShowcase(
          frame = ShowcaseFixtures.sintelBackdrop,
          fallbackBrush = ShowcaseFixtures.sintelBrush,
          title = "Sintel",
          subtitle = "S01E03 · The Dragon's Call",
          logoUrl = ShowcaseFixtures.sintelLogoUrl,
          previewLogo = ShowcaseFixtures.sintelLogo,
          positionSeconds = 782f,
          durationSeconds = 888f,
          seekUndoDeltaSeconds = 30,
          skipChipLabel = "Next episode",
          skipChipCountdownSeconds = 3,
          showBottomActionsPill = true,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-player.png")
  }

  @Composable
  private fun HomeTopOverlayBar() {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "mpvium",
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 8f),
          ),
        )
        Box(
          modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(ShowcaseFixtures.auraDarkColorScheme.primary),
        )
      }
      FilledTonalIconButton(
        onClick = {},
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
          contentColor = Color.White,
        ),
        modifier = Modifier.size(40.dp),
      ) {
        Icon(Icons.Filled.MoreVert, contentDescription = "More")
      }
    }
  }

  @Composable
  private fun RealDetailTopBar(modifier: Modifier = Modifier) {
    Row(
      modifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      FilledTonalIconButton(
        onClick = {},
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(42.dp),
      ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
      }
      FilledTonalIconButton(
        onClick = {},
        colors = IconButtonDefaults.filledTonalIconButtonColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f),
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(42.dp),
      ) {
        Icon(Icons.Filled.MoreVert, contentDescription = "More")
      }
    }
  }

  @Composable
  private fun RealPhoneHomeShowcase() {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Box {
          StreamingHeroCarousel(
            items = ShowcaseFixtures.heroItems,
            onPlayClick = {},
            onDetailsClick = {},
            previewArtwork = ShowcaseFixtures.bigBuckBunnyBackdrop,
            previewArtworkAlignment = BiasAlignment(-0.35f, 0f),
            previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
            previewArtworkBrush = ShowcaseFixtures.bigBuckBunnyBrush,
          )
          HomeTopOverlayBar()
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Open Movies  ›",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
          modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(ShowcaseFixtures.libraryFilms.take(4)) { film ->
            MoviePosterCard(
              movie = film.movie,
              onClick = {},
              cardWidth = 122.dp,
              previewArtwork = film.poster,
            )
          }
        }
      }

      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 12.dp),
      ) {
        MainBottomBarPreviewLayout(
          navItems = MainTab.visibleTabs(MainTab.defaultKeys),
          selectedCanonicalIndex = MainTab.HOME.canonicalIndex,
          labelMode = BottomNavLabels.Selected,
          pillNavigationBar = true,
          compactNavigationBar = true,
          isDark = true,
        )
      }
    }
  }

  @Composable
  private fun RealWideHomeShowcase(
    showTvRail: Boolean,
    cardCount: Int,
    cardWidthDp: Int,
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      if (showTvRail) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxHeight(),
        ) {
          MainTab.visibleTabs(MainTab.defaultKeys).forEach { tab ->
            NavigationRailItem(
              icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
              label = {
                Text(
                  text = stringResource(tab.labelRes),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              alwaysShowLabel = true,
              selected = tab == MainTab.HOME,
              onClick = {},
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      ) {
        Box {
          StreamingHeroCarousel(
            items = ShowcaseFixtures.heroItems,
            onPlayClick = {},
            onDetailsClick = {},
            previewArtwork = ShowcaseFixtures.bigBuckBunnyBackdrop,
            previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
            previewArtworkBrush = ShowcaseFixtures.bigBuckBunnyBrush,
          )
          HomeTopOverlayBar()
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Open Movies  ›",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White,
          modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(ShowcaseFixtures.libraryFilms.take(cardCount)) { film ->
            MoviePosterCard(
              movie = film.movie,
              onClick = {},
              cardWidth = cardWidthDp.dp,
              previewArtwork = film.poster,
            )
          }
        }
      }
    }
  }

  @Composable
  private fun RealBigBuckBunnyDetail(portraitCrop: Boolean) {
    val film = ShowcaseFixtures.libraryFilms.first()
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = false,
        title = "Big Buck Bunny",
        metadataLine = "Movie · Animation · Short · Comedy",
        playLabel = "Play Movie",
        onPlayClick = {},
        heroHeight = ShowcaseFixtures.detailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "'Big' Buck wakes up in his rabbit hole, only to be pestered by three critters, Gimera, Frank and Rinky. When Gimera kills a butterfly, Buck decides on a payback Predator-style.",
        techSummaryLine = "2008 · 10 min · ★ 6.8",
        techBadges = listOf("4K", "HDR", "EAC3"),
        logoUrl = ShowcaseFixtures.bigBuckBunnyLogoUrl,
        topBar = { RealDetailTopBar(it) },
        previewArtwork = ShowcaseFixtures.bigBuckBunnyBackdrop,
        previewArtworkAlignment = if (portraitCrop) BiasAlignment(-0.35f, 0f) else Alignment.Center,
        previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
        previewAmbientColor = Color(0xFF0A140E),
        previewArtworkBrush = ShowcaseFixtures.bigBuckBunnyBrush,
      )

      // Exact lower Media Info section from MovieDetailScreen
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
      ) {
        Text(
          text = "Media Info",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(bottom = 10.dp),
        )
        Surface(
          onClick = {},
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = film.movie.video.displayName,
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${film.movie.video.resolution} · ${film.movie.video.durationFormatted} · ${film.movie.video.sizeFormatted}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  @Composable
  private fun RealCosmosLaundromatSeriesDetail(spoilerFree: Boolean) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = true,
        title = "Cosmos Laundromat",
        metadataLine = "TV Show · Animation · Sci-Fi · Comedy",
        playLabel = "Play S01E02",
        onPlayClick = {},
        heroHeight = 360.dp,
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "On a desolate island, a sheep named Franck meets a quirky salesman who offers him the gift of a lifetime across surreal worlds.",
        techSummaryLine = "2015 · 12 min · 1 Season · ★ 6.8",
        techBadges = listOf("4K", "HDR"),
        logoUrl = ShowcaseFixtures.cosmosLaundromatLogoUrl,
        topBar = { RealDetailTopBar(it) },
        previewArtwork = ShowcaseFixtures.cosmosLaundromatBackdrop,
        previewLogo = ShowcaseFixtures.cosmosLaundromatLogo,
        previewAmbientColor = Color(0xFF0A1216),
        previewArtworkBrush = ShowcaseFixtures.cosmosLaundromatBrush,
      )

      // Exact Season Selector Dropdown & Layout Toggle from SeriesDetailScreen
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
        ) {
          Text(
            text = "Season 1",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.UnfoldMore,
            contentDescription = "Select season",
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(20.dp),
          )
        }

        MediaLayoutToggle(
          mode = MediaLayoutMode.GRID,
          onToggle = {},
        )
      }

      // Exact Episodes Horizontal Carousel from SeriesDetailScreen
      LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
      ) {
        items(ShowcaseFixtures.cosmosSeriesEpisodes) { entry ->
          ImmersiveEpisodeCard(
            episode = entry.episode,
            onClick = {},
            onMoreClick = {},
            spoilerFree = spoilerFree,
            previewArtwork = entry.still,
          )
        }
      }
    }
  }

  @Composable
  private fun RealFullPlayerShowcase(
    frame: ImageBitmap?,
    fallbackBrush: Brush,
    title: String,
    subtitle: String? = null,
    logoUrl: String?,
    previewLogo: ImageBitmap? = null,
    positionSeconds: Float = 252f,
    durationSeconds: Float = 596f,
    seekUndoDeltaSeconds: Int? = 30,
    skipChipLabel: String? = null,
    skipChipCountdownSeconds: Int? = null,
    showBottomActionsPill: Boolean = true,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (frame != null) {
        Image(
          bitmap = frame,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(modifier = Modifier.fillMaxSize().background(fallbackBrush))
      }

      ModernPlayerControlsPreviewLayout(
        title = title,
        subtitle = subtitle,
        logoUrl = logoUrl,
        previewLogo = previewLogo,
        paused = false,
        positionSeconds = positionSeconds,
        durationSeconds = durationSeconds,
        seekUndoDeltaSeconds = seekUndoDeltaSeconds,
        skipChipLabel = skipChipLabel,
        skipChipCountdownSeconds = skipChipCountdownSeconds,
        showBottomActionsPill = showBottomActionsPill,
      )
    }
  }
}
