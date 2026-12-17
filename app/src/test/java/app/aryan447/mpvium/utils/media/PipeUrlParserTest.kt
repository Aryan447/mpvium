package app.aryan447.mpvium.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PipeUrlParserTest {
  @Test
  fun parse_hlsWithCookieRefererOrigin() {
    val raw =
      "https://cdn.example.com/live/channel01/master.m3u8" +
        "?|cookie=token=exp=1999999999~acl=%2f*~hmac=deadbeef0123456789abcdef" +
        "&referer=https://example.com/&origin=https://example.com" +
        "&user-agent=CustomAgent/1.0"

    assertTrue(PipeUrlParser.hasPipeParams(raw))
    val parsed = PipeUrlParser.parse(raw)

    assertTrue(parsed.hasPipeParams)
    assertEquals("https://cdn.example.com/live/channel01/master.m3u8", parsed.baseUrl)
    assertEquals(
      "token=exp=1999999999~acl=%2f*~hmac=deadbeef0123456789abcdef",
      parsed.headers["Cookie"],
    )
    assertEquals("https://example.com/", parsed.headers["Referer"])
    assertEquals("https://example.com", parsed.headers["Origin"])
    assertEquals("CustomAgent/1.0", parsed.headers["User-Agent"])
    assertNull(parsed.drmScheme)
  }

  @Test
  fun parse_dashWithClearKeyDrm() {
    val raw =
      "https://cdn.example.com/dash/enc/stream/cenc.mpd" +
        "?|drmScheme=clearkey&drmLicense=00112233445566778899aabbccddeeff:ffeeddccbbaa99887766554433221100"

    val parsed = PipeUrlParser.parse(raw)

    assertTrue(parsed.hasPipeParams)
    assertTrue(parsed.isClearKey)
    assertEquals("https://cdn.example.com/dash/enc/stream/cenc.mpd", parsed.baseUrl)
    assertEquals("clearkey", parsed.drmScheme)
    assertEquals("00112233445566778899aabbccddeeff:ffeeddccbbaa99887766554433221100", parsed.drmLicense)

    val jwk = parsed.buildClearKeyJwkJson()
    assertNotNull(jwk)
    assertTrue(jwk!!.contains("\"kty\":\"oct\""))
    assertTrue(jwk.contains("\"kid\":\"ABEiM0RVZneImaq7zN3u_w\""))
    assertTrue(jwk.contains("\"k\":\"_-7dzLuqmYh3ZlVEMyIRAA\""))
    assertTrue(jwk.contains("\"type\":\"temporary\""))
  }

  @Test
  fun parse_plainUrlWithoutPipe() {
    val raw = "https://example.com/video.mp4?token=abc"
    assertFalse(PipeUrlParser.hasPipeParams(raw))
    val parsed = PipeUrlParser.parse(raw)
    assertFalse(parsed.hasPipeParams)
    assertEquals(raw, parsed.baseUrl)
    assertTrue(parsed.headers.isEmpty())
  }
}
