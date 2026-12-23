package app.aryan447.mpvium.screenshots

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
 * Automated Roborazzi showcase screenshot generator for Phone, 10" Tablet, and Android TV.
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
        HomeShowcaseContent()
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
        BigBuckBunnyDetailContent()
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
        BlenderSeriesDetailContent()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-series-detail.png")
  }

  @Test
  @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
  fun phone_playerChipsAndLogo() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = false) {
        PlayerHudShowcaseContent(isTv = false)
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
        HomeShowcaseContent()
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
        BigBuckBunnyDetailContent()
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
        HomeShowcaseContent()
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
        BigBuckBunnyDetailContent()
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-movie-showcase.png")
  }

  @Test
  @Config(qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch")
  fun tv_playerHudWithLogoAndNextEpisode() {
    composeTestRule.setContent {
      ShowcaseFixtures.ShowcaseTheme(isTv = true) {
        PlayerHudShowcaseContent(isTv = true)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onRoot().captureRoboImage("build/outputs/roborazzi/mpvium-tv-player.png")
  }

  @Composable
  private fun HomeShowcaseContent() {
    val library = ShowcaseFixtures.sampleLibrary
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      StreamingHeroCarousel(
        items = ShowcaseFixtures.heroItems,
        onPlayClick = {},
        onDetailsClick = {},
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
        library.forEach { series ->
          SeriesPosterCard(
            series = series,
            onClick = {},
          )
        }
      }
    }
  }

  @Composable
  private fun BigBuckBunnyDetailContent() {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      ImmersiveDetailHero(
        imageUrl = ShowcaseFixtures.bigBuckBunnyBackdrop,
        fallbackVideo = null,
        isSeries = false,
        title = "Big Buck Bunny",
        metadataLine = "Movie · Animation · Comedy",
        playLabel = "Play Movie",
        onPlayClick = {},
        heroHeight = ShowcaseFixtures.detailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "A giant rabbit's peaceful day is interrupted by three bullying rodents. After they destroy his favorite butterflies, he plots an elaborate revenge.",
        techSummaryLine = "2008 · 10:34 · ★ 6.5",
        techBadges = listOf("4K", "HDR", "EAC3"),
        logoUrl = ShowcaseFixtures.bigBuckBunnyLogo,
        topBar = {},
        previewAmbientColor = Color(0xFF0A140E),
        previewArtworkBrush = if (ShowcaseFixtures.bigBuckBunnyBackdrop == null) {
          ShowcaseFixtures.bigBuckBunnyBrush
        } else {
          null
        },
      )
    }
  }

  @Composable
  private fun BlenderSeriesDetailContent() {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black),
    ) {
      ImmersiveDetailHero(
        imageUrl = ShowcaseFixtures.sintelBackdrop,
        fallbackVideo = null,
        isSeries = true,
        title = "Blender Open Movies",
        metadataLine = "TV Show · Anthology · Animation",
        playLabel = "Play S01E02",
        onPlayClick = {},
        heroHeight = ShowcaseFixtures.detailHeroHeight(),
        leadingActionIcon = Icons.Outlined.CheckCircle,
        onLeadingActionClick = {},
        trailingActionIcon = Icons.Outlined.AutoAwesome,
        onTrailingActionClick = {},
        overview = "A curated anthology of Creative Commons open movies produced by the Blender Foundation, including Big Buck Bunny, Wing It!, Sintel, and Elephants Dream.",
        techSummaryLine = "2006–2023 · 4 Episodes · ★ 7.4",
        techBadges = listOf("4K", "10-BIT", "AAC"),
        logoUrl = ShowcaseFixtures.sintelLogo,
        topBar = {},
        previewAmbientColor = Color(0xFF140A05),
        previewArtworkBrush = if (ShowcaseFixtures.sintelBackdrop == null) {
          ShowcaseFixtures.sintelBrush
        } else {
          null
        },
      )
    }
  }

  @Composable
  private fun PlayerHudShowcaseContent(isTv: Boolean) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          if (isTv) ShowcaseFixtures.wingItBrush else ShowcaseFixtures.bigBuckBunnyBrush,
        ),
    ) {
      // Subtle top & bottom gradient scrims matching Modern player chrome
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.55f),
              0.25f to Color.Transparent,
              0.68f to Color.Transparent,
              1.0f to Color.Black.copy(alpha = 0.78f),
            ),
          ),
      )

      // Top bar preview
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = if (isTv) 36.dp else 20.dp, vertical = if (isTv) 24.dp else 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.Black.copy(alpha = 0.45f),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier
              .padding(10.dp)
              .size(22.dp),
          )
        }
        SeekUndoPill(
          deltaSeconds = 30,
          onUndo = {},
        )
      }

      // Center play indicator
      Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.45f),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Icon(
          imageVector = Icons.Filled.PlayArrow,
          contentDescription = "Play",
          tint = Color.White,
          modifier = Modifier
            .padding(16.dp)
            .size(if (isTv) 44.dp else 36.dp),
        )
      }

      // Bottom HUD: In-player title logo + Next episode / Skip Intro chips
      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(horizontal = if (isTv) 36.dp else 20.dp, vertical = if (isTv) 26.dp else 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = if (isTv) "S01E02 · Wing It!" else "S01E01 · Big Buck Bunny",
              style = MaterialTheme.typography.labelLarge.copy(
                color = Color.White.copy(alpha = 0.85f),
                shadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 6f),
              ),
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              PlayerTitleTextOrLogo(
                title = if (isTv) "Wing It!" else "Big Buck Bunny",
                logoUrl = if (isTv) ShowcaseFixtures.wingItLogo else ShowcaseFixtures.bigBuckBunnyLogo,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = if (isTv) 24.sp else 20.sp,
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
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isTv) {
              IntroSkipChip(
                label = "Skip Intro",
                icon = Icons.Default.FastForward,
                onClick = {},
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

        // Minimal Aura progress bar + end-time clock timer row
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(0.38f)
              .height(5.dp)
              .background(ShowcaseFixtures.auraDarkColorScheme.primary, RoundedCornerShape(50)),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "02:51",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.9f),
          )
          Text(
            text = "Ends 20:14",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.9f),
          )
        }
      }
    }
  }
}
