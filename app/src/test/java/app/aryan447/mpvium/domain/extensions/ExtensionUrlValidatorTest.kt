package app.aryan447.mpvium.domain.extensions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionUrlValidatorTest {

  @Test
  fun normalizeManifestUrl_convertsStremioSchemeToHttps() {
    val result = ExtensionUrlValidator.normalizeAndValidateManifestUrl(
      "stremio://torrentio.example.com/config123/manifest.json"
    )
    assertTrue(result.isSuccess)
    assertEquals(
      "https://torrentio.example.com/config123/manifest.json",
      result.getOrNull().toString(),
    )
  }

  @Test
  fun normalizeManifestUrl_rejectsLocalhostAndPrivateIpAddresses() {
    val blockedUrls = listOf(
      "http://localhost:7000/manifest.json",
      "https://127.0.0.1/manifest.json",
      "http://10.0.0.5:8080/manifest.json",
      "http://172.16.10.2/manifest.json",
      "http://192.168.1.1/manifest.json",
      "http://169.254.169.254/latest/meta-data",
      "http://[::1]:8080/manifest.json",
      "http://[fc00::1]/manifest.json",
      "http://myserver.local/manifest.json",
    )

    for (url in blockedUrls) {
      val result = ExtensionUrlValidator.normalizeAndValidateManifestUrl(url)
      assertTrue("Expected $url to be rejected", result.isFailure)
    }
  }

  @Test
  fun normalizeManifestUrl_rejectsEmbeddedCredentialsAndUnsupportedSchemes() {
    assertTrue(
      ExtensionUrlValidator.normalizeAndValidateManifestUrl("https://user:secret@example.com/manifest.json").isFailure
    )
    assertTrue(
      ExtensionUrlValidator.normalizeAndValidateManifestUrl("ftp://example.com/manifest.json").isFailure
    )
    assertTrue(
      ExtensionUrlValidator.normalizeAndValidateManifestUrl("javascript:alert(1)").isFailure
    )
    assertTrue(
      ExtensionUrlValidator.normalizeAndValidateManifestUrl("   ").isFailure
    )
  }

  @Test
  fun validateExternalHttpUrl_blocksPrivateTargets() {
    assertNull(ExtensionUrlValidator.validateExternalHttpUrl("http://127.0.0.1/stream.mp4"))
    assertNull(ExtensionUrlValidator.validateExternalHttpUrl("magnet:?xt=urn:btih:123456"))
    assertEquals(
      "https://cdn.example.com/video.mp4",
      ExtensionUrlValidator.validateExternalHttpUrl("https://cdn.example.com/video.mp4")?.toString(),
    )
  }

  @Test
  fun redactForLog_masksSensitiveConfigSegmentsAndQueryParams() {
    val redacted = ExtensionUrlValidator.redactForLog(
      "https://addon.example.com/debridKey=superSecretApiKey12345/manifest.json?token=abc"
    )
    assertFalse(redacted.contains("superSecretApiKey12345"))
    assertFalse(redacted.contains("token=abc"))
    assertTrue(redacted.contains("<redacted>"))
    assertTrue(redacted.endsWith("/manifest.json"))
  }
}
