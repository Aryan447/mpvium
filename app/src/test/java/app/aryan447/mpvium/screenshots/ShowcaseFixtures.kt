package app.aryan447.mpvium.screenshots

import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.net.Uri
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
import app.aryan447.mpvium.domain.streaming.model.LocalEpisode
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.ui.player.TrackNode
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.player.controls.components.sheets.PlaylistItem
import app.aryan447.mpvium.ui.player.controls.playerColorsFor
import app.aryan447.mpvium.ui.streaming.components.FeaturedHeroItem
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.utils.LocalIsTv
import dev.vivvvek.seeker.Segment
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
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

  private fun sampleVideo(
    id: Long,
    title: String,
    fileName: String,
    durationMs: Long = 596_000L,
    durationFormatted: String = "9m 56s",
    sizeFormatted: String = "724 MB",
    resolution: String = "3840x2160",
    width: Int = 3840,
    height: Int = 2160,
  ): Video =
    Video(
      id = id,
      title = title,
      displayName = fileName,
      path = "/sdcard/Movies/BlenderOpenMovies/$fileName",
      duration = durationMs,
      durationFormatted = durationFormatted,
      sizeFormatted = sizeFormatted,
      resolution = resolution,
      width = width,
      height = height,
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
  val cosmosLaundromatLogo: ImageBitmap? by lazy { loadImageBitmap("cosmos-laundromat-logo.png") }
  val cosmosLaundromatLogoUrl: String? get() = optionalAssetUrl("cosmos-laundromat-logo.png")

  val tearsOfSteelBackdrop: ImageBitmap? by lazy { loadImageBitmap("tears-of-steel-backdrop.jpg") }
  val tearsOfSteelPoster: ImageBitmap? by lazy { loadImageBitmap("tears-of-steel-poster.jpg") }
  val tearsOfSteelLogo: ImageBitmap? by lazy { loadImageBitmap("tears-of-steel-logo.png") }
  val tearsOfSteelLogoUrl: String? get() = optionalAssetUrl("tears-of-steel-logo.png")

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

  data class EpisodeEntry(
    val episode: LocalEpisode,
    val still: ImageBitmap?,
  )

  val libraryFilms: List<FilmEntry> by lazy {
    listOf(
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 1L,
            title = "Big Buck Bunny",
            fileName = "Big.Buck.Bunny.2008.4K.HDR.mp4",
            durationMs = 596_000L,
            durationFormatted = "9m 56s",
            sizeFormatted = "724 MB",
          ),
          title = "Big Buck Bunny",
          year = "2008",
          rating = 6.8f,
        ),
        poster = bigBuckBunnyPoster,
        backdrop = bigBuckBunnyBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 2L,
            title = "Wing It!",
            fileName = "Wing.It.2023.4K.mp4",
            durationMs = 285_000L,
            durationFormatted = "4m 45s",
            sizeFormatted = "312 MB",
          ),
          title = "Wing It!",
          year = "2023",
        ),
        poster = wingItPoster,
        backdrop = wingItBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 3L,
            title = "Sprite Fright",
            fileName = "Sprite.Fright.2021.4K.HDR.mp4",
            durationMs = 629_000L,
            durationFormatted = "10m 29s",
            sizeFormatted = "688 MB",
          ),
          title = "Sprite Fright",
          year = "2021",
          rating = 7.5f,
        ),
        poster = spriteFrightPoster,
        backdrop = spriteFrightBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 4L,
            title = "Cosmos Laundromat",
            fileName = "Cosmos.Laundromat.2015.4K.mp4",
            durationMs = 730_000L,
            durationFormatted = "12m 10s",
            sizeFormatted = "815 MB",
          ),
          title = "Cosmos Laundromat",
          year = "2015",
          rating = 6.8f,
        ),
        poster = cosmosLaundromatPoster,
        backdrop = cosmosLaundromatBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 5L,
            title = "Tears of Steel",
            fileName = "Tears.of.Steel.2012.4K.mp4",
            durationMs = 734_000L,
            durationFormatted = "12m 14s",
            sizeFormatted = "790 MB",
          ),
          title = "Tears of Steel",
          year = "2012",
          rating = 5.6f,
        ),
        poster = tearsOfSteelPoster,
        backdrop = tearsOfSteelBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 6L,
            title = "Sintel",
            fileName = "Sintel.2010.4K.mp4",
            durationMs = 888_000L,
            durationFormatted = "14m 48s",
            sizeFormatted = "942 MB",
          ),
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
          video = sampleVideo(
            id = 7L,
            title = "Glass Half",
            fileName = "Glass.Half.2015.4K.mp4",
            durationMs = 190_000L,
            durationFormatted = "3m 10s",
            sizeFormatted = "245 MB",
          ),
          title = "Glass Half",
          year = "2015",
        ),
        poster = glassHalfPoster,
        backdrop = glassHalfBackdrop,
      ),
      FilmEntry(
        movie = LocalMovie(
          video = sampleVideo(
            id = 8L,
            title = "Elephants Dream",
            fileName = "Elephants.Dream.2006.1080p.mp4",
            durationMs = 654_000L,
            durationFormatted = "10m 54s",
            sizeFormatted = "518 MB",
            resolution = "1920x1080",
            width = 1920,
            height = 1080,
          ),
          title = "Elephants Dream",
          year = "2006",
          rating = 5.6f,
        ),
        poster = elephantsDreamPoster,
        backdrop = elephantsDreamBackdrop,
      ),
    )
  }

  val sintelSeriesEpisodes: List<EpisodeEntry> by lazy {
    listOf(
      EpisodeEntry(
        episode = LocalEpisode(
          video = sampleVideo(
            id = 101L,
            title = "The Outlands",
            fileName = "Sintel.S01E01.The.Outlands.4K.mp4",
            durationMs = 888_000L,
            durationFormatted = "14m 48s",
            sizeFormatted = "942 MB",
          ),
          seasonNumber = 1,
          episodeNumber = 1,
          episodeTitle = "The Outlands",
          overview = "A lonely young woman travels across frozen mountain peaks searching for a dragon she once befriended.",
          rating = 7.6f,
          isWatched = true,
          progressPercentage = 1f,
        ),
        still = sintelBackdrop,
      ),
      EpisodeEntry(
        episode = LocalEpisode(
          video = sampleVideo(
            id = 102L,
            title = "The Forest Beyond",
            fileName = "Sintel.S01E02.The.Forest.Beyond.4K.mp4",
            durationMs = 629_000L,
            durationFormatted = "10m 29s",
            sizeFormatted = "688 MB",
          ),
          seasonNumber = 1,
          episodeNumber = 2,
          episodeTitle = "The Forest Beyond",
          overview = "Deep in the twilight woodland, unexpected forest creatures reveal a hidden trail leading south.",
          rating = 7.8f,
          isWatched = false,
          progressPercentage = 0.42f,
        ),
        still = spriteFrightBackdrop,
      ),
      EpisodeEntry(
        episode = LocalEpisode(
          video = sampleVideo(
            id = 103L,
            title = "The Spire",
            fileName = "Sintel.S01E03.The.Spire.4K.mp4",
            durationMs = 734_000L,
            durationFormatted = "12m 14s",
            sizeFormatted = "790 MB",
          ),
          seasonNumber = 1,
          episodeNumber = 3,
          episodeTitle = "The Spire",
          overview = "At the edge of the ruined city, old allies regroup before the final ascent.",
          rating = 8.1f,
          isWatched = false,
          progressPercentage = 0f,
        ),
        still = tearsOfSteelBackdrop,
      ),
    )
  }

  val sampleChapters: ImmutableList<Segment> = persistentListOf(
    Segment(name = "Opening", start = 0f),
    Segment(name = "The Outlands", start = 148f),
    Segment(name = "Meeting Scales", start = 362f),
    Segment(name = "The Dragon's Lair", start = 615f),
    Segment(name = "Credits", start = 810f),
  )

  val samplePlaylist: ImmutableList<PlaylistItem> = persistentListOf(
    PlaylistItem(
      uri = Uri.EMPTY,
      title = "S01E01 · The Outlands",
      index = 0,
      isPlaying = true,
      progressPercent = 45f,
      duration = "14:48",
      resolution = "4K",
    ),
    PlaylistItem(
      uri = Uri.EMPTY,
      title = "S01E02 · The Forest Beyond",
      index = 1,
      isPlaying = false,
      duration = "10:29",
      resolution = "4K",
    ),
    PlaylistItem(
      uri = Uri.EMPTY,
      title = "S01E03 · The Spire",
      index = 2,
      isPlaying = false,
      duration = "12:14",
      resolution = "4K",
    ),
  )

  val sampleMedia3VideoTracks: List<TrackNode> = listOf(
    TrackNode(
      id = 1,
      type = "video",
      title = "2160p",
      selected = true,
      demuxW = 3840L,
      demuxH = 2160L,
      demuxFps = 24.0,
      demuxBitrate = 18_400_000L,
    ),
    TrackNode(
      id = 2,
      type = "video",
      title = "1080p60",
      selected = false,
      demuxW = 1920L,
      demuxH = 1080L,
      demuxFps = 60.0,
      demuxBitrate = 8_200_000L,
    ),
    TrackNode(
      id = 3,
      type = "video",
      title = "720p",
      selected = false,
      demuxW = 1280L,
      demuxH = 720L,
      demuxFps = 30.0,
      demuxBitrate = 3_500_000L,
    ),
    TrackNode(
      id = 4,
      type = "video",
      title = "480p",
      selected = false,
      demuxW = 854L,
      demuxH = 480L,
      demuxFps = 30.0,
      demuxBitrate = 1_400_000L,
    ),
  )

  val heroItems: List<FeaturedHeroItem>
    get() = libraryFilms.take(4).map { FeaturedHeroItem.Movie(it.movie) }

  val bigBuckBunnyBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF4A7C59), Color(0xFF233D2C), Color(0xFF0A140E)),
  )

  val spriteFrightBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF3A5A40), Color(0xFF1F3323), Color(0xFF0D140E)),
  )

  val tearsOfSteelBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF2C3E50), Color(0xFF1A252F), Color(0xFF0A0F14)),
  )

  val sintelBrush: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF5A3E36), Color(0xFF2E1E1A), Color(0xFF140C0A)),
  )

  val auraDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8BD3FF),
    onPrimary = Color(0xFF00344A),
    primaryContainer = Color(0xFF0D4B66),
    onPrimaryContainer = Color(0xFFCBEBFF),
    secondary = Color(0xFFB7C9D8),
    onSecondary = Color(0xFF22323E),
    secondaryContainer = Color(0xFF263846),
    onSecondaryContainer = Color(0xFFD3E5F4),
    tertiary = Color(0xFFD6BEE6),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101316),
    surfaceContainer = Color(0xFF14171A),
    surfaceContainerHigh = Color(0xFF1C2024),
    surfaceContainerHighest = Color(0xFF252A30),
    outlineVariant = Color(0xFF2B3138),
    onBackground = Color(0xFFF2F4F7),
    onSurface = Color(0xFFF2F4F7),
    onSurfaceVariant = Color(0xFFB0B8C2),
  )

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  fun ShowcaseTheme(
    isTv: Boolean = false,
    darkRoomComfort: Boolean = false,
    content: @Composable () -> Unit,
  ) {
    MaterialExpressiveTheme(colorScheme = auraDarkColorScheme) {
      val colors = playerColorsFor(
        fullColors = false,
        modern = true,
        cinema = true,
        darkRoomComfort = darkRoomComfort,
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
