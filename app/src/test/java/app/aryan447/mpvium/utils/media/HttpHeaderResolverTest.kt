package app.aryan447.mpvium.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpHeaderResolverTest {
  private val auto = "http://streaming.example.com"

  private fun mpvFields(
    configured: List<String> = emptyList(),
    intent: Map<String, String> = emptyMap(),
    autoReferer: String? = auto,
  ) = HttpHeaderResolver.resolveMpvFields(configured, intent, autoReferer)

  @Test
  fun mpvConfRefererBeatsAutoDetected() {
    val configured = listOf("Referer: https://correct-referer.example.com/")
    assertEquals(configured, mpvFields(configured))
    assertEquals(listOf("referer:https://a.example/"), mpvFields(listOf("referer:https://a.example/")))
  }

  @Test
  fun autoRefererIsAddedNextToOtherConfiguredHeaders() {
    assertEquals(listOf("Origin: https://a.example", "Referer: $auto"), mpvFields(listOf("Origin: https://a.example")))
    assertEquals(listOf("Referer: $auto"), mpvFields())
  }

  @Test
  fun intentHeadersBeatMpvConfAndKeepTheRest() {
    val fields = mpvFields(
      configured = listOf("Referer: https://conf.example/", "X-Token: abc"),
      intent = mapOf("referer" to "https://intent.example/"),
    )
    assertEquals(listOf("X-Token: abc", "referer: https://intent.example/"), fields)
  }

  @Test
  fun intentUserAgentReplacesConfiguredFieldWithoutBecomingAField() {
    assertTrue(mpvFields(listOf("user-agent: conf"), mapOf("User-Agent" to "intent"), null).isEmpty())
  }

  @Test
  fun nothingConfiguredYieldsEmptyValue() {
    assertEquals("", HttpHeaderResolver.toMpvOptionValue(mpvFields(autoReferer = null)))
  }

  @Test
  fun commasInsideValuesAreEscaped() {
    assertEquals(
      "Accept: a\\,b,X-Token: c",
      HttpHeaderResolver.toMpvOptionValue(listOf("Accept: a,b", "X-Token: c")),
    )
  }

  @Test
  fun parsesIntentPairsAndIgnoresDanglingName() {
    assertTrue(HttpHeaderResolver.parseIntentHeaders(null).isEmpty())
    assertTrue(HttpHeaderResolver.parseIntentHeaders(arrayOf("User-Agent")).isEmpty())
    val parsed = HttpHeaderResolver.parseIntentHeaders(arrayOf("user-agent", "UA", "Referer", "https://a.example/", "X"))
    assertEquals(setOf("User-Agent", "Referer"), parsed.keys.toSet())
    assertEquals("UA", parsed["User-Agent"])
  }

  @Test
  fun resolveAddsAutoRefererOnlyWhenIntentHasNone() {
    assertEquals(mapOf("Referer" to auto), HttpHeaderResolver.resolve(emptyMap(), auto))
    assertEquals(mapOf("referer" to "x"), HttpHeaderResolver.resolve(mapOf("referer" to "x"), auto))
  }
}
