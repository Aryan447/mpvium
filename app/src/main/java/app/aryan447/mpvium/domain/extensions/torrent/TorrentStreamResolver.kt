package app.aryan447.mpvium.domain.extensions.torrent

import app.aryan447.mpvium.domain.extensions.ExtensionStream
import app.aryan447.mpvium.domain.extensions.StreamPlayability
import app.aryan447.mpvium.domain.extensions.StreamResolutionResult
import app.aryan447.mpvium.domain.extensions.StreamResolver

/**
 * Resolves [StreamPlayability.TORRENT] streams into local HTTP range URLs backed by
 * [TorrentStreamEngine].
 */
class TorrentStreamResolver(
  private val engine: TorrentStreamEngine,
) : StreamResolver {

  override fun canResolve(stream: ExtensionStream): Boolean =
    stream.playability == StreamPlayability.TORRENT

  override suspend fun resolve(
    stream: ExtensionStream,
    fallbackTitle: String,
  ): StreamResolutionResult {
    if (!canResolve(stream)) {
      return StreamResolutionResult.Unsupported(
        playability = stream.playability,
        reason = "Not a torrent stream",
      )
    }

    return engine.prepareStream(
      infoHash = stream.infoHash,
      magnetUrl = stream.url,
      fileIdx = stream.fileIdx,
      sources = stream.sources,
    ).fold(
      onSuccess = { prepared ->
        val title = fallbackTitle.ifBlank { stream.name }
        StreamResolutionResult.Playable(
          url = prepared.streamUrl,
          title = title,
          filename = stream.filename?.takeIf { it.isNotBlank() } ?: prepared.filename,
          headers = emptyMap(),
          subtitles = stream.subtitles,
        )
      },
      onFailure = { err ->
        StreamResolutionResult.Unsupported(
          playability = StreamPlayability.TORRENT,
          reason = err.message ?: "Failed to resolve torrent stream",
        )
      },
    )
  }
}
