package app.aryan447.mpvium.utils.announcement

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AnnouncementRepositoryTest {

  private val repository = AnnouncementRepository(OkHttpClient())

  @Test
  fun `filterEligible excludes seen, expired, out-of-range, and gated updates`() {
    val now = Instant.parse("2026-12-16T12:00:00Z")
    val items = listOf(
      Announcement(id = "seen-1", title = "Seen", body = "Already seen"),
      Announcement(
        id = "expired-1",
        title = "Expired",
        body = "Too old",
        expiresAt = "2026-12-16T11:59:59Z",
      ),
      Announcement(
        id = "too-new-min",
        title = "MinVer",
        body = "Needs 1.7.0",
        minVersion = "1.7.0",
      ),
      Announcement(
        id = "too-old-max",
        title = "MaxVer",
        body = "Only <= 1.6.1",
        maxVersion = "1.6.1",
      ),
      Announcement(
        id = "update-1",
        title = "Update",
        body = "1.6.3 out",
        type = Announcement.TYPE_UPDATE,
      ),
      Announcement(
        id = "valid-1",
        title = "Valid",
        body = "Hello",
        minVersion = "1.6.0",
        maxVersion = "1.6.2",
        expiresAt = "2026-12-31T23:59:59Z",
      ),
    )

    val forFdroid = repository.filterEligible(
      announcements = items,
      seenIds = setOf("seen-1"),
      currentVersion = "1.6.2",
      now = now,
      updateFeatureEnabled = false,
    )
    assertEquals(listOf("valid-1"), forFdroid.map { it.id })

    val forStandard = repository.filterEligible(
      announcements = items,
      seenIds = setOf("seen-1"),
      currentVersion = "1.6.2",
      now = now,
      updateFeatureEnabled = true,
    )
    assertEquals(listOf("update-1", "valid-1"), forStandard.map { it.id })
  }

  @Test
  fun `compareVersions compares numeric segments properly`() {
    assertTrue(AnnouncementRepository.compareVersions("1.6.10", "1.6.2") > 0)
    assertEquals(0, AnnouncementRepository.compareVersions("v1.6.2-playstore", "1.6.2"))
    assertTrue(AnnouncementRepository.compareVersions("1.6.1", "1.6.2") < 0)
  }

  @Test
  fun `json deserializes announcements array ignoring unknown keys`() {
    val raw = """
      [
        {
          "id": "a1",
          "title": "Title",
          "body": "Body",
          "type": "announcement",
          "url": "https://example.com",
          "unknownField": true
        }
      ]
    """.trimIndent()
    val parsed = Json { ignoreUnknownKeys = true }.decodeFromString<List<Announcement>>(raw)
    assertEquals(1, parsed.size)
    assertEquals("a1", parsed[0].id)
    assertEquals("https://example.com", parsed[0].url)
  }
}
