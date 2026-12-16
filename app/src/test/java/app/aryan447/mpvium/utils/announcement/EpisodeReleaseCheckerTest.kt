package app.aryan447.mpvium.utils.announcement

import app.aryan447.mpvium.repository.wyzie.WyzieEpisode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EpisodeReleaseCheckerTest {

  @Test
  fun `filterNewlyAired returns only episodes after last notified that aired on or before today`() {
    val today = LocalDate.parse("2026-12-16")
    val episodes = listOf(
      WyzieEpisode(episode_number = 1, season_number = 1, name = "Ep 1", air_date = "2026-12-01"),
      WyzieEpisode(episode_number = 3, season_number = 1, name = "Ep 3", air_date = "2026-12-10"),
      WyzieEpisode(episode_number = 4, season_number = 1, name = "Ep 4", air_date = "2026-12-16"),
      WyzieEpisode(episode_number = 5, season_number = 1, name = "Ep 5", air_date = "2026-12-18"),
      WyzieEpisode(episode_number = 1, season_number = 2, name = "S2 Ep 1", air_date = "2026-12-15"),
      WyzieEpisode(episode_number = 2, season_number = 2, name = "S2 Ep 2", air_date = null),
    )

    val result = EpisodeReleaseChecker.filterNewlyAired(
      episodes = episodes,
      lastSeason = 1,
      lastEpisode = 3,
      today = today,
    )

    assertEquals(
      listOf("S1E4", "S2E1"),
      result.map { "S${it.season_number}E${it.episode_number}" },
    )
  }

  @Test
  fun `selectNextUpcomingEpisode picks earliest episode airing today or in future`() {
    val today = LocalDate.parse("2026-12-16")
    val episodes = listOf(
      WyzieEpisode(episode_number = 3, season_number = 1, name = "Ep 3", air_date = "2026-12-10"),
      WyzieEpisode(episode_number = 4, season_number = 1, name = "Ep 4", air_date = "2026-12-18"),
      WyzieEpisode(episode_number = 5, season_number = 1, name = "Ep 5", air_date = "2026-12-25"),
    )

    val next = EpisodeReleaseChecker.selectNextUpcomingEpisode(
      episodes = episodes,
      lastSeason = 1,
      lastEpisode = 3,
      today = today,
    )

    assertEquals(4, next?.episode_number)
    assertEquals("2026-12-18", next?.air_date)
  }
}
