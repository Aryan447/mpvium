package app.aryan447.mpvium.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class M3UParserTest {
  @Test
  fun parseContent_parsesLocalRadioM3uPlaylist() {
    val sampleM3u = """
      #EXTM3U
      #EXTINF:0,Station One 128
      http://stream.example.com/aac-128
      #EXTINF:0,Station One 320
      http://stream.example.com/aac-320
      #EXTINF:0,Station Two MP3
      https://media.example.org/lounge128.mp3
      #EXTINF:0,Station Three HLS
      https://cdn.example.net/station3/playlist.m3u8
      #EXTINF:0,Station Four Port Root
      https://stream.example.org:4545/
      #EXTINF:0,Station Five Shoutcast
      http://shoutcast.example.net:1010/;stream/1
    """.trimIndent()

    val result = M3UParser.parseContent(sampleM3u, "local_radio.m3u")
    assertTrue(result is M3UParseResult.Success)
    val success = result as M3UParseResult.Success

    assertEquals("local radio", success.playlistName)
    assertEquals(6, success.items.size)
    assertEquals("Station One 128", success.items[0].title)
    assertEquals("http://stream.example.com/aac-128", success.items[0].url)
    assertEquals(0, success.items[0].duration)
    assertEquals("Station Three HLS", success.items[3].title)
    assertEquals("https://cdn.example.net/station3/playlist.m3u8", success.items[3].url)
    assertEquals("Station Four Port Root", success.items[4].title)
    assertEquals("https://stream.example.org:4545/", success.items[4].url)
    assertEquals("Station Five Shoutcast", success.items[5].title)
    assertEquals("http://shoutcast.example.net:1010/;stream/1", success.items[5].url)
  }

  @Test
  fun parseContent_stripsUtf8BomAndHandlesLocalFilenameSource() {
    val withBom = "\uFEFF#EXTM3U\n#EXTINF:-1 tvg-name=\"News, Live\",Live Channel\nhttp://example.com/live.m3u8\n"
    val result = M3UParser.parseContent(withBom, "my_channels.m3u")
    assertTrue(result is M3UParseResult.Success)
    val success = result as M3UParseResult.Success

    assertEquals(1, success.items.size)
    assertEquals("Live Channel", success.items[0].title)
    assertEquals("http://example.com/live.m3u8", success.items[0].url)
  }

  @Test
  fun parseContent_preservesPipeParametersAndNonHttpSchemes() {
    val content = """
      #EXTM3U
      #EXTINF:-1,Stream With Headers
      https://example.com/live/master.m3u8?|cookie=abc=123&referer=https://example.com/
      #EXTINF:-1,Local File
      file:///storage/emulated/0/Music/track.mp3
    """.trimIndent()

    val result = M3UParser.parseContent(content, "streams.m3u")
    assertTrue(result is M3UParseResult.Success)
    val success = result as M3UParseResult.Success

    assertEquals(2, success.items.size)
    assertEquals(
      "https://example.com/live/master.m3u8?|cookie=abc=123&referer=https://example.com/",
      success.items[0].url,
    )
    assertEquals("file:///storage/emulated/0/Music/track.mp3", success.items[1].url)
  }

  @Test
  fun isHlsManifest_distinguishesHlsStreamsFromChannelPlaylists() {
    val hls = """
      #EXTM3U
      #EXT-X-VERSION:3
      #EXT-X-TARGETDURATION:6
      #EXTINF:6.0,
      segment0.ts
    """.trimIndent()
    val playlist = """
      #EXTM3U
      #EXTINF:0,Station One 128
      http://stream.example.com/aac-128
    """.trimIndent()

    assertTrue(M3UParser.isHlsManifest(hls))
    assertFalse(M3UParser.isHlsManifest(playlist))
  }
}
