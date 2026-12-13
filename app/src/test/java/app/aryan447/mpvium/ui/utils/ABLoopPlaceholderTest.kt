package app.aryan447.mpvium.ui.utils

import app.aryan447.mpvium.ui.player.controls.formatTimestamp
import app.aryan447.mpvium.ui.player.controls.maxTimestampPlaceholder
import org.junit.Assert.assertEquals
import org.junit.Test

class ABLoopPlaceholderTest {

  private fun hms(h: Int, m: Int, s: Int): Int = h * 3600 + m * 60 + s

  @Test
  fun `placeholder matches prettyTime length across duration boundaries`() {
    val testCases = mapOf(
      hms(0, 0, 0) to "00:00",
      hms(0, 0, 1) to "00:00",
      hms(0, 0, 59) to "00:00",
      hms(0, 59, 59) to "00:00",     // Max duration without hours
      hms(1, 0, 0) to "0:00:00",     // Transition to 1-digit hours
      hms(9, 59, 59) to "0:00:00",
      hms(10, 0, 0) to "00:00:00",   // Transition to 2-digit hours
      hms(100, 0, 0) to "000:00:00", // Transition to 3-digit hours
      hms(1000, 0, 0) to "0000:00:00", // Transition to 4-digit hours
    )

    testCases.forEach { [durationSeconds, expectedPlaceholder] ->
      val actualPlaceholder = maxTimestampPlaceholder(durationSeconds)
      val formattedTime = formatTimestamp(durationSeconds.toDouble())

      assertEquals(
        "Unexpected placeholder for $durationSeconds s",
        expectedPlaceholder,
        actualPlaceholder,
      )
      assertEquals(
        "Placeholder length must match prettyTime length for $durationSeconds s",
        formattedTime.length,
        actualPlaceholder.length,
      )
    }
  }
}
