package app.aryan447.mpvium.utils.media

import app.aryan447.mpvium.ui.player.StreamQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

internal object YouTubeStreamResolver {
  @Suppress("UNUSED_PARAMETER")
  suspend fun resolve(
    url: String,
    quality: StreamQuality,
    useCache: Boolean,
  ): Result<YouTubeResolvedStream> =
    Result.failure(UnsupportedOperationException("YouTube playback is not available in the Play Store build"))

  @Suppress("UNUSED_PARAMETER")
  fun playlistPages(url: String, maxItems: Int): Flow<YouTubePlaylistPage> = emptyFlow()
}
