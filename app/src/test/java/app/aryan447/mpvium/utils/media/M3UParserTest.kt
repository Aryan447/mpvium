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
      #EXTINF:0,RP main 128
      http://stream.radioparadise.com/aac-128
      #EXTINF:0,RP main 320
      http://stream.radioparadise.com/aac-320
      #EXTINF:0,RP mellow 128
      http://stream.radioparadise.com/mellow-128
      #EXTINF:0,RP mellow 320
      http://stream.radioparadise.com/mellow-320
      #EXTINF:0,Lounge Radio
      https://player.streamhosting.ch/lounge128.mp3
      #EXTINF:0,radyo B
      https://radyob.ozelip.com.tr/8042/stream
      #EXTINF:0,Kafa Radyo
      https://moondigitaledge2.radyotvonline.net/kafaradyo/playlist.m3u8
      #EXTINF:0,Radyo 45lik
      https://stream.radyo45lik.com:4545/
      #EXTINF:0,radyo DEJAVU
      http://radyodejavu.canliyayinda.com:8054/stream
      #EXTINF:0,PAL Nostalji
      http://shoutcast.radyogrup.com:1010/;stream/1
      #EXTINF:0,Radyo Alaturka 128
      https://yayin.jumboserver.net:9100/stream
      #EXTINF:0,Radyo Alaturka 144
      https://yayin.jumboserver.net/stream/alaturkash
      #EXTINF:0,UludagFM
      https://stream.radyosfer.com/listen/uludag_fm/stream
    """.trimIndent()

    val result = M3UParser.parseContent(sampleM3u, "local_radio.m3u")
    assertTrue(result is M3UParseResult.Success)
    val success = result as M3UParseResult.Success

    assertEquals("local radio", success.playlistName)
    assertEquals(13, success.items.size)
    assertEquals("RP main 128", success.items[0].title)
    assertEquals("http://stream.radioparadise.com/aac-128", success.items[0].url)
    assertEquals(0, success.items[0].duration)
    assertEquals("Kafa Radyo", success.items[6].title)
    assertEquals("https://moondigitaledge2.radyotvonline.net/kafaradyo/playlist.m3u8", success.items[6].url)
    assertEquals("Radyo 45lik", success.items[7].title)
    assertEquals("https://stream.radyo45lik.com:4545/", success.items[7].url)
    assertEquals("PAL Nostalji", success.items[9].title)
    assertEquals("http://shoutcast.radyogrup.com:1010/;stream/1", success.items[9].url)
    assertEquals("UludagFM", success.items[12].title)
    assertEquals("https://stream.radyosfer.com/listen/uludag_fm/stream", success.items[12].url)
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
      #EXTINF:0,RP main 128
      http://stream.radioparadise.com/aac-128
    """.trimIndent()

    assertTrue(M3UParser.isHlsManifest(hls))
    assertFalse(M3UParser.isHlsManifest(playlist))
  }
}
