package app.aryan447.mpvium.screenshots

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.player.controls.playerColorsFor
import app.aryan447.mpvium.ui.streaming.components.FeaturedHeroItem
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.utils.LocalIsTv
import java.io.File

/**
 * Sample fixtures using Blender Foundation open movies (CC BY):
 * Big Buck Bunny, Wing It!, Sintel, and Elephants Dream.
 *
 * Optional artwork files can be placed in `app/src/test/resources/screenshots/`
 * (see the README there) to swap gradient fallbacks for real film stills and
 * transparent title logos without changing any test code.
 */
object ShowcaseFixtures {
  private const val RESOURCE_DIR = "src/test/resources/screenshots"

  private fun optionalAssetUrl(fileName: String): String? {
    val file = File(RESOURCE_DIR, fileName)
    return if (file.exists()) file.toURI().toString() else null
  }

  val bigBuckBunnyBackdrop: String? get() = optionalAssetUrl("big-buck-bunny-backdrop.jpg")
  val bigBuckBunnyPoster: String? get() = optionalAssetUrl("big-buck-bunny-poster.jpg")
  val bigBuckBunnyLogo: String? get() = optionalAssetUrl("big-buck-bunny-logo.png")

  val wingItBackdrop: String? get() = optionalAssetUrl("wing-it-backdrop.jpg")
  val wingItPoster: String? get() = optionalAssetUrl("wing-it-poster.jpg")
  val wingItLogo: String? get() = optionalAssetUrl("wing-it-logo.png")

  val sintelBackdrop: String? get() = optionalAssetUrl("sintel-backdrop.jpg")
  val sintelPoster: String? get() = optionalAssetUrl("sintel-poster.jpg")
  val sintelLogo: String? get() = optionalAssetUrl("sintel-logo.png")

  val elephantsDreamBackdrop: String? get() = optionalAssetUrl("elephants-dream-backdrop.jpg")
  val elephantsDreamPoster: String? get() = optionalAssetUrl("elephants-dream-poster.jpg")
  val elephantsDreamLogo: String? get() = optionalAssetUrl("elephants-dream-logo.png")

  val sampleLibrary: List<LocalSeries>
    get() = listOf(
      LocalSeries(
        id = "big-buck-bunny",
        title = "Big Buck Bunny",
        year = "2008",
        rating = 6.5f,
        posterUrl = bigBuckBunnyPoster,
        backdropUrl = bigBuckBunnyBackdrop,
        logoUrl = bigBuckBunnyLogo,
        totalEpisodes = 1,
        watchedEpisodesCount = 0,
        seasons = mapOf(1 to emptyList()),
      ),
      LocalSeries(
        id = "wing-it",
        title = "Wing It!",
        year = "2023",
        rating = 7.4f,
        posterUrl = wingItPoster,
        backdropUrl = wingItBackdrop,
        logoUrl = wingItLogo,
        totalEpisodes = 1,
        watchedEpisodesCount = 0,
        seasons = mapOf(1 to emptyList()),
      ),
      LocalSeries(
        id = "sintel",
        title = "Sintel",
        year = "2010",
        rating = 7.4f,
        posterUrl = sintelPoster,
        backdropUrl = sintelBackdrop,
        logoUrl = sintelLogo,
        totalEpisodes = 1,
        watchedEpisodesCount = 1,
        seasons = mapOf(1 to emptyList()),
      ),
      LocalSeries(
        id = "elephants-dream",
        title = "Elephants Dream",
        year = "2006",
        rating = 6.0f,
        posterUrl = elephantsDreamPoster,
        backdropUrl = elephantsDreamBackdrop,
        logoUrl = elephantsDreamLogo,
        totalEpisodes = 1,
        watchedEpisodesCount = 0,
        seasons = mapOf(1 to emptyList()),
      ),
    )

  val heroItems: List<FeaturedHeroItem>
    get() = sampleLibrary.map { FeaturedHeroItem.Series(it) }

  val bigBuckBunnyBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF4A7C59), Color(0xFF233D2C), Color(0xFF0A140E)),
  )

  val sintelBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF7B4B2A), Color(0xFF3E2212), Color(0xFF140A05)),
  )

  val wingItBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF2C5364), Color(0xFF1B303B), Color(0xFF0B1318)),
  )

  val auraDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8BD3FF),
    onPrimary = Color(0xFF00344A),
    secondary = Color(0xFFB7C9D8),
    onSecondary = Color(0xFF22323E),
    tertiary = Color(0xFFD6BEE6),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainer = Color(0xFF14171A),
    onBackground = Color(0xFFF2F4F7),
    onSurface = Color(0xFFF2F4F7),
  )

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun ShowcaseTheme(
    isTv: Boolean = false,
    content: @Composable () -> Unit,
  ) {
    MaterialExpressiveTheme(colorScheme = auraDarkColorScheme) {
      val colors = playerColorsFor(
        fullColors = false,
        modern = true,
        cinema = true,
        darkRoomComfort = false,
      )
      CompositionLocalProvider(
        LocalInspectionMode provides true,
        LocalIsTv provides isTv,
        LocalAppTheme provides AppTheme.Aura,
        LocalPlayerColors provides colors,
      ) {
        content()
      }
    }
  }

  @Composable
  fun detailHeroHeight(): Dp {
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

  fun Modifier.fillShowcaseRoot(): Modifier = this.fillMaxSize()
}
