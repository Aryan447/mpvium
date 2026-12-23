package app.aryan447.mpvium.screenshots

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.ui.player.controls.PlayerTitleTextOrLogo
import app.aryan447.mpvium.ui.player.controls.components.IntroSkipChip
import app.aryan447.mpvium.ui.player.controls.components.SeekUndoPill
import app.aryan447.mpvium.ui.streaming.components.ImmersiveDetailHero
import app.aryan447.mpvium.ui.streaming.components.SeriesPosterCard
import app.aryan447.mpvium.ui.streaming.components.StreamingHeroCarousel
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Headless Roborazzi screenshot suite rendering REAL mpvium production composables:
 * - [StreamingHeroCarousel]
 * - [SeriesPosterCard]
 * - [ImmersiveDetailHero]
 * - [PlayerTitleTextOrLogo]
 * - [IntroSkipChip]
 * - [SeekUndoPill]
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
        RealHomeShowcase(cardCount = 3, cardWidthDp = 122)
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
        RealBigBuckBunnyDetail()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-movie-showcase.png")
  }

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_spriteFrightDetail() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealSpriteFrightDetail()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-series-detail.png")
  }

  @Test
  @Config(qualifiers = "w840dp-h390dp-land-xhdpi")
  fun phone_playerChips() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealPlayerChipsOverlay(
          frame = ShowcaseFixtures.bigBuckBunnyPlayer ?: ShowcaseFixtures.bigBuckBunnyBackdrop,
          fallbackBrush = ShowcaseFixtures.bigBuckBunnyBrush,
          title = "Big Buck Bunny",
          logoUrl = ShowcaseFixtures.bigBuckBunnyLogoUrl,
          previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-player-chips.png")
  }

  @Test
  @Config(qualifiers = "w1280dp-h800dp-land-mdpi")
  fun tablet_homeHero() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        RealHomeShowcase(cardCount = 6, cardWidthDp = 180)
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
        RealBigBuckBunnyDetail()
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
        RealHomeShowcase(cardCount = 6, cardWidthDp = 138)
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
        RealBigBuckBunnyDetail()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-movie-showcase.png")
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch")
  fun tv_playerChips() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = true) {
        RealPlayerChipsOverlay(
          frame = ShowcaseFixtures.wingItBackdrop,
          fallbackBrush = ShowcaseFixtures.wingItBrush,
          title = "Wing It!",
          logoUrl = ShowcaseFixtures.wingItLogoUrl,
          previewLogo = ShowcaseFixtures.wingItLogo,
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-player.png")
  }

  @Composable
  private fun RealHomeShowcase(
    cardCount: Int,
    cardWidthDp: Int,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      StreamingHeroCarousel(
        items = ShowcaseFixtures.heroItems,
        onPlayClick = {},
        onDetailsClick = {},
        previewArtwork = ShowcaseFixtures.bigBuckBunnyBackdrop,
        previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
        previewArtworkBrush = ShowcaseFixtures.bigBuckBunnyBrush,
      )
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "Open Movies  ›",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
        modifier = Modifier.padding(horizontal = 20.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        ShowcaseFixtures.libraryFilms.take(cardCount).forEach { film ->
          SeriesPosterCard(
            series = film.series,
            onClick = {},
            cardWidth = cardWidthDp.dp,
            previewArtwork = film.poster,
          )
        }
      }
    }
  }

  @Composable
  private fun RealBigBuckBunnyDetail() {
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
        topBar = {},
        previewArtwork = ShowcaseFixtures.bigBuckBunnyBackdrop,
        previewLogo = ShowcaseFixtures.bigBuckBunnyLogo,
        previewAmbientColor = Color(0xFF0A140E),
        previewArtworkBrush = ShowcaseFixtures.bigBuckBunnyBrush,
      )
    }
  }

  @Composable
  private fun RealSpriteFrightDetail() {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      ImmersiveDetailHero(
        imageUrl = null,
        fallbackVideo = null,
        isSeries = false,
        title = "Sprite Fright",
        metadataLine = "Movie · Animation · Horror · Comedy · Fantasy",
        playLabel = "Play Movie",
        onPlayClick = {},
        heroHeight = ShowcaseFixtures.detailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "Set in 80’s-Britain, when a group of rowdy teenagers trek into an isolated forest, they discover peaceful mushroom creatures that turn out to be an unexpected force of nature.",
        techSummaryLine = "2021 · 11 min · ★ 7.5",
        techBadges = listOf("4K", "HDR", "AAC"),
        logoUrl = ShowcaseFixtures.spriteFrightLogoUrl,
        topBar = {},
        previewArtwork = ShowcaseFixtures.spriteFrightBackdrop,
        previewLogo = ShowcaseFixtures.spriteFrightLogo,
        previewAmbientColor = Color(0xFF0D140E),
        previewArtworkBrush = ShowcaseFixtures.spriteFrightBrush,
      )
    }
  }

  @Composable
  private fun RealPlayerChipsOverlay(
    frame: ImageBitmap?,
    fallbackBrush: Brush,
    title: String,
    logoUrl: String?,
    previewLogo: ImageBitmap? = null,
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
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.45f),
              0.3f to Color.Transparent,
              0.7f to Color.Transparent,
              1.0f to Color.Black.copy(alpha = 0.72f),
            ),
          ),
      )

      SeekUndoPill(
        deltaSeconds = 30,
        onUndo = {},
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(horizontal = 24.dp, vertical = 20.dp),
      )

      Row(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          PlayerTitleTextOrLogo(
            title = title,
            logoUrl = logoUrl,
            previewLogo = previewLogo,
            textStyle = MaterialTheme.typography.titleLarge.copy(
              color = Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp,
              shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 6f),
            ),
          )
          Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.80f),
            modifier = Modifier.size(22.dp),
          )
        }

        IntroSkipChip(
          label = "Next episode",
          icon = Icons.Default.SkipNext,
          countdownSeconds = 3,
          onCancelCountdown = {},
          onClick = {},
        )
      }
    }
  }
}
