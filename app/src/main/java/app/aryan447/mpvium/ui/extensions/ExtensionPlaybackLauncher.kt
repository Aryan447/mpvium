package app.aryan447.mpvium.ui.extensions

import android.content.Context
import android.content.Intent
import android.net.Uri
import app.aryan447.mpvium.domain.extensions.StreamResolutionResult
import app.aryan447.mpvium.ui.player.PlayerActivity

/**
 * Launches [PlayerActivity] for a resolved extension stream without altering local file playback.
 */
object ExtensionPlaybackLauncher {

  private const val DEFAULT_USER_AGENT = "mpvium"

  fun buildPlayerIntent(
    context: Context,
    resolved: StreamResolutionResult.Playable,
  ): Intent {
    val uri = Uri.parse(resolved.url)
    return Intent(Intent.ACTION_VIEW, uri).apply {
      setClass(context, PlayerActivity::class.java)
      setDataAndType(uri, "video/*")
      putExtra("internal_launch", true)
      putExtra("launch_source", "extension_stream")
      putExtra("title", resolved.title)
      putExtra("filename", resolved.filename)

      if (resolved.headers.isNotEmpty()) {
        putExtra("headers", formatHeadersExtra(resolved.headers))
      }

      if (resolved.subtitles.isNotEmpty()) {
        val subUris = ArrayList(resolved.subtitles.map { Uri.parse(it.url) })
        putParcelableArrayListExtra("subs", subUris)
      }
    }
  }

  /**
   * Formats headers to match [PlayerActivity.setHttpHeadersFromExtras], which reads
   * `headers[0..1]` as User-Agent and pairs remaining entries.
   */
  internal fun formatHeadersExtra(headers: Map<String, String>): Array<String> {
    val uaEntry = headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
    val result = mutableListOf(
      "User-Agent",
      uaEntry?.value ?: DEFAULT_USER_AGENT,
    )
    headers.forEach { (key, value) ->
      if (!key.equals("User-Agent", ignoreCase = true)) {
        result.add(key)
        result.add(value)
      }
    }
    return result.toTypedArray()
  }

  fun launch(
    context: Context,
    resolved: StreamResolutionResult.Playable,
  ) {
    val intent = buildPlayerIntent(context, resolved)
    if (context !is android.app.Activity) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }
}
