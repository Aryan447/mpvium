package app.aryan447.mpvium.screenshots

import android.content.res.Configuration
import android.graphics.BitmapFactory
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.player.controls.playerColorsFor
import app.aryan447.mpvium.ui.streaming.components.FeaturedHeroItem
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.utils.LocalIsTv
import java.io.File

/**
 * Sample fixtures using Blender Foundation open movies (CC BY):
 * Big Buck Bunny, Wing It!, Sprite Fright, Cosmos Laundromat,
 * Tears of Steel, Glass Half, Sintel, and Elephants Dream.
 */
object ShowcaseFixtures {
  private const val RESOURCE_DIR = "src/test/resources/screenshots"

  private fun loadImageBitmap(fileName: String): ImageBitmap? {
    val file = File(RESOURCE_DIR, fileName)
    if (!file.exists()) return null
    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    return bmp.asImageBitmap()
  }

  private fun optionalAssetUrl(fileName: String): String? {
    val file = File(RESOURCE_DIR, fileName)
    return if (file.exists()) file.toURI().toString() else null
  }

  private fun sampleVideo(id: Long, title: String, fileName: String): Video =
    Video(
      id = id,
      title = title,
      path = "/sdcard/Movies/BlenderOpenMovies/$fileName",
      resolution = "1920x1080",
      width = 1920,
      height = 1080,
    )

  val bigBuckBunnyBackdrop: ImageBitmap? by lazy { loadImageBitmap("big-buck-bunny-backdrop.jpg") }
  val bigBuckBunnyPlayer: ImageBitmap? by lazy { loadImageBitmap("big-buck-bunny-player.jpg") }
  val bigBuckBunnyPoster: ImageBitmap? by lazy { loadImageBitmap("big-buck-bunny-poster.jpg") }
  val bigBuckBunnyLogo: ImageBitmap? by lazy { loadImageBitmap("big-buck-bunny-logo.png") }
  val bigBuckBunnyLogoUrl: String? get() = optionalAssetUrl("big-buck-bunny-logo.png")

  val wingItBackdrop: ImageBitmap? by lazy { loadImageBitmap("wing-it-backdrop.jpg") }
  val wingItPoster: ImageBitmap? by lazy { loadImageBitmap("wing-it-poster.jpg") }
  val wingItLogo: ImageBitmap? = null
  val wingItLogoUrl: String? = null

  val spriteFrightBackdrop: ImageBitmap? by lazy { loadImageBitmap("sprite-fright-backdrop.jpg") }
  val spriteFrightPoster: ImageBitmap? by lazy { loadImageBitmap("sprite-fright-poster.jpg") }
  val spriteFrightLogo: ImageBitmap? by lazy { loadImageBitmap("sprite-fright-logo.png") }
  val spriteFrightLogoUrl: String? get() = optionalAssetUrl("sprite-fright-logo.png")

  val cosmosLaundromatBackdrop: ImageBitmap? by lazy { loadImageBitmap("cosmos-laundromat-backdrop.jpg") }
  val cosmosLaundromatPoster: ImageBitmap? by lazy { loadImageBitmap("cosmos-laundromat-poster.jpg") }

  val tearsOfSteelBackdrop: ImageBitmap? by lazy { loadImageBitmap("tears-of-steel-backdrop.jpg") }
  val tearsOfSteelPoster: ImageBitmap? by lazy { loadImageBitmap("tears-of-steel-poster.jpg") }

  val glassHalfBackdrop: ImageBitmap? by lazy { loadImageBitmap("glass-half-backdrop.jpg") }
  val glassHalfPoster: ImageBitmap? by lazy { loadImageBitmap("glass-half-poster.jpg") }

  val sintelBackdrop: ImageBitmap? by lazy { loadImageBitmap("sintel-backdrop.jpg") }
  val sintelPoster: ImageBitmap? by lazy { loadImageBitmap("sintel-poster.jpg") }
  val sintelLogo: ImageBitmap? by lazy { loadImageBitmap("sintel-logo.png") }
  val sintelLogoUrl: String? get() = optionalAssetUrl("sintel-logo.png")

  val elephantsDreamBackdrop: ImageBitmap? by lazy { loadImageBitmap("elephants-dream-backdrop.jpg") }
  val elephantsDreamPoster: ImageBitmap? by lazy { loadImageBitmap("elephants-dream-poster.jpg") }
  val elephantsDreamLogo: ImageBitmap? by lazy { loadImageBitmap("elephants-dream-logo.png") }
  val elephantsDreamLogoUrl: String? get() = optionalAssetUrl("elephants-dream-logo.png")

  data class FilmEntry(
    val movie: LocalMovie,
    val poster: ImageBitmap?,
    val backdrop: ImageBitmap?,
  )

  val libraryFilms: List<FilmEntry> by lazy {
    listOf(
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(1L, "Big Buck Bunny", "Big.Buck.Bunny.2008.mp4"),
          title = "Big Buck Bunny",
          year = "2008",
          rating = 6.8f,
        ),
        poster = bigBuckBunnyPoster,
        backdrop = bigBuckBunnyBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(2L, "Wing It!", "Wing.It.2023.mp4"),
          title = "Wing It!",
          year = "2023",
        ),
        poster = wingItPoster,
        backdrop = wingItBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(3L, "Sprite Fright", "Sprite.Fright.2021.mp4"),
          title = "Sprite Fright",
          year = "2021",
          rating = 7.5f,
        ),
        poster = spriteFrightPoster,
        backdrop = spriteFrightBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(4L, "Cosmos Laundromat", "Cosmos.Laundromat.2015.mp4"),
          title = "Cosmos Laundromat",
          year = "2015",
          rating = 6.8f,
        ),
        poster = cosmosLaundromatPoster,
        backdrop = cosmosLaundromatBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(5L, "Tears of Steel", "Tears.of.Steel.2012.mp4"),
          title = "Tears of Steel",
          year = "2012",
          rating = 5.6f,
        ),
        poster = tearsOfSteelPoster,
        backdrop = tearsOfSteelBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(6L, "Sintel", "Sintel.2010.mp4"),
          title = "Sintel",
          year = "2010",
          rating = 7.6f,
          isWatched = true,
        ),
        poster = sintelPoster,
        backdrop = sintelBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(7L, "Glass Half", "Glass.Half.2015.mp4"),
          title = "Glass Half",
          year = "2015",
        ),
        poster = glassHalfPoster,
        backdrop = glassHalfBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(8L, "Elephants Dream", "Elephants.Dream.2006.mp4"),
          title = "Elephants Dream",
          year = "2006",
          rating = 5.6f,
        ),
        poster = elephantsDreamPoster,
        backdrop = elephantsDreamBackdrop,
      ),
    )
  }

  val heroItems: List<FeaturedHeroItem>
    get() = libraryFilms.take(4).map { FeaturedHeroItem.Movie(it.movie) }

  val bigBuckBunnyBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF4A7C59), Color(0xFF233D2C), Color(0xFF0A140E)),
  )

  val spriteFrightBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF3A5A40), Color(0xFF1F3323), Color(0xFF0D140E)),
  )

  val wingItBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF5D4632), Color(0xFF33251A), Color(0xFF140E0A)),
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
    surfaceContainerHigh = Color(0xFF1C2024),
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
}
