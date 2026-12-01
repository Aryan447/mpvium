package app.aryan447.mpvium.domain.extensions

/**
 * Default stream resolver supporting direct HTTP/HTTPS streams and reporting explicit,
 * user-facing reasons for unsupported stream types (torrents, external links, malformed URLs).
 */
class DirectUrlStreamResolver : StreamResolver {

  override fun canResolve(stream: ExtensionStream): Boolean =
    stream.playability != StreamPlayability.TORRENT

  override suspend fun resolve(
    stream: ExtensionStream,
    fallbackTitle: String,
  ): StreamResolutionResult {
    return when (stream.playability) {
      StreamPlayability.DIRECT_URL -> {
        val safeUrl = stream.url?.let { ExtensionUrlValidator.validateExternalHttpUrl(it)?.toString() }
        if (safeUrl == null) {
          StreamResolutionResult.Unsupported(
            playability = StreamPlayability.INVALID,
            reason = "Stream URL is missing, malformed, or targets a restricted local address.",
          )
        } else {
          val title = fallbackTitle.ifBlank { stream.name }
          val filename = stream.filename?.takeIf { it.isNotBlank() } ?: title
          StreamResolutionResult.Playable(
            url = safeUrl,
            title = title,
            filename = filename,
            headers = stream.headers,
            subtitles = stream.subtitles,
          )
        }
      }

      StreamPlayability.TORRENT -> StreamResolutionResult.Unsupported(
        playability = StreamPlayability.TORRENT,
        reason = "Torrent streams (infoHash / magnet) are not directly playable without a torrent resolver.",
      )

      StreamPlayability.UNSUPPORTED_EXTERNAL -> StreamResolutionResult.Unsupported(
        playability = StreamPlayability.UNSUPPORTED_EXTERNAL,
        reason = "External links and YouTube IDs cannot be played directly in the video player.",
      )

      StreamPlayability.INVALID -> StreamResolutionResult.Unsupported(
        playability = StreamPlayability.INVALID,
        reason = "This stream does not contain a valid playable media URL.",
      )
    }
  }
}
