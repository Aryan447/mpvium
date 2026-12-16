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
      "https://jcevents.hotstar.com/bpk-tv/082c75fa2fec61647e9192140d488d30/JioHotstar/082c75fa2fec61647e9192140d488d30.m3u8" +
        "?|cookie=hdntl=exp=1797448492~acl=%2f*~id=5cc4e0abaee8bcead98e2d32b17275eb~data=hdntl~hmac=5621a97a9adc0220de8613211cc626eb6d8710e5a0a127ed6f7cdc1500d4ac39" +
        "&referer=https://www.hotstar.com/&origin=https://www.hotstar.com"

    assertTrue(PipeUrlParser.hasPipeParams(raw))
    val parsed = PipeUrlParser.parse(raw)

    assertTrue(parsed.hasPipeParams)
    assertEquals(
      "https://jcevents.hotstar.com/bpk-tv/082c75fa2fec61647e9192140d488d30/JioHotstar/082c75fa2fec61647e9192140d488d30.m3u8",
      parsed.baseUrl,
    )
    assertEquals(
      "hdntl=exp=1797448492~acl=%2f*~id=5cc4e0abaee8bcead98e2d32b17275eb~data=hdntl~hmac=5621a97a9adc0220de8613211cc626eb6d8710e5a0a127ed6f7cdc1500d4ac39",
      parsed.headers["Cookie"],
    )
    assertEquals("https://www.hotstar.com/", parsed.headers["Referer"])
    assertEquals("https://www.hotstar.com", parsed.headers["Origin"])
    assertNull(parsed.drmScheme)
  }

  @Test
  fun parse_dashWithClearKeyDrm() {
    val raw =
      "https://abfjk4haaaaaaaamkitc5445rybm6.bia-cf.live.pv-cdn.net/iad-nitro/live/clients/dash/enc/j8xib6juxt/out/v1/8995dda87c3a4e4cbd276c8bf3388b12/cenc.mpd" +
        "?|drmScheme=clearkey&drmLicense=9aca61d1dfc0022931f4862a2f9f1447:b46dd995bd7b5e84b39e252ab2282060"

    val parsed = PipeUrlParser.parse(raw)

    assertTrue(parsed.hasPipeParams)
    assertTrue(parsed.isClearKey)
    assertEquals(
      "https://abfjk4haaaaaaaamkitc5445rybm6.bia-cf.live.pv-cdn.net/iad-nitro/live/clients/dash/enc/j8xib6juxt/out/v1/8995dda87c3a4e4cbd276c8bf3388b12/cenc.mpd",
      parsed.baseUrl,
    )
    assertEquals("clearkey", parsed.drmScheme)
    assertEquals("9aca61d1dfc0022931f4862a2f9f1447:b46dd995bd7b5e84b39e252ab2282060", parsed.drmLicense)

    val jwk = parsed.buildClearKeyJwkJson()
    assertNotNull(jwk)
    assertTrue(jwk!!.contains("\"kty\":\"oct\""))
    assertTrue(jwk.contains("\"kid\":\"msph0d_AAikx9IYqL58URw\""))
    assertTrue(jwk.contains("\"k\":\"tG3Zlb17XoSzniUqsiggYA\""))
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
