package app.aryan447.mpvium.ui.utils

import app.aryan447.mpvium.ui.player.controls.formatTimestamp
import app.aryan447.mpvium.ui.player.controls.maxTimestampPlaceholder
import org.junit.Assert.assertEquals
import org.junit.Test

class ABLoopPlaceholderTest {

  private fun hms(h: Int, m: Int, s: Int): Int = h * 3600 + m * 60 + s

  @Test
  fun `placeholder matches formatTimestamp length across duration boundaries`() {
    val boundaryDurations = listOf(
      hms(0, 0, 0),
      hms(0, 0, 1),
      hms(0, 0, 59),
      hms(0, 1, 1),
      hms(0, 1, 59),
      hms(0, 59, 59),   // Max duration without hours
      hms(1, 0, 0),     // Transition to 1-digit hours
      hms(1, 1, 1),
      hms(9, 59, 59),
      hms(10, 0, 0),    // Transition to 2-digit hours (10 hours of Nyan Cat)
      hms(100, 0, 0),   // Transition to 3-digit hours (extended Lord of the Rings marathon)
      hms(1000, 0, 0),  // Transition to 4-digit hours (a 41-day livestream)
    )

    boundaryDurations.forEach { durationSeconds ->
      val timestamp = formatTimestamp(durationSeconds.toDouble())
      val placeholder = maxTimestampPlaceholder(durationSeconds)

      assertEquals(
        "Placeholder length must match formatTimestamp length for $durationSeconds s",
        timestamp.length,
        placeholder.length,
      )
    }
  }
}
