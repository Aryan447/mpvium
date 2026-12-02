package app.aryan447.mpvium.ui.extensions

import android.content.Intent
import android.net.Uri
import app.aryan447.mpvium.domain.extensions.ExtensionSubtitle
import app.aryan447.mpvium.domain.extensions.StreamResolutionResult
import app.aryan447.mpvium.ui.player.PlayerActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ExtensionPlaybackLauncherTest {

  @Test
  fun buildPlayerIntent_setsUriHeadersSubtitlesAndPlayerTarget() {
    val context = RuntimeEnvironment.getApplication()
    val resolved = StreamResolutionResult.Playable(
      url = "https://cdn.example.com/stream.m3u8",
      title = "Big Buck Bunny",
      filename = "big_buck_bunny.m3u8",
      headers = mapOf("Referer" to "https://cdn.example.com"),
      subtitles = listOf(ExtensionSubtitle(url = "https://subs.example.com/en.vtt", lang = "eng")),
    )

    val intent = ExtensionPlaybackLauncher.buildPlayerIntent(context, resolved)
    assertEquals(Intent.ACTION_VIEW, intent.action)
    assertEquals("https://cdn.example.com/stream.m3u8", intent.dataString)
    assertEquals(PlayerActivity::class.java.name, intent.component?.className)
    assertTrue(intent.getBooleanExtra("internal_launch", false))
    assertEquals("extension_stream", intent.getStringExtra("launch_source"))
    assertEquals("Big Buck Bunny", intent.getStringExtra("title"))
    assertEquals("big_buck_bunny.m3u8", intent.getStringExtra("filename"))

    val headers = intent.getStringArrayExtra("headers")!!
    assertEquals("User-Agent", headers[0])
    assertEquals("mpvium", headers[1])
    assertEquals("Referer", headers[2])
    assertEquals("https://cdn.example.com", headers[3])

    @Suppress("DEPRECATION")
    val subs = intent.getParcelableArrayListExtra<Uri>("subs")!!
    assertEquals(1, subs.size)
    assertEquals("https://subs.example.com/en.vtt", subs[0].toString())
  }
}
