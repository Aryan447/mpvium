package app.aryan447.mpvium.ui.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplashMotionTest {
  private val targetScale = 74f

  @Test
  fun `logo size follows the X app recording`() {
    // Milliseconds after the dip starts to logo size relative to the hold,
    // measured frame by frame from a 120fps recording.
    val measured = listOf(
      0f to 1.00f,
      108f to 0.85f,
      150f to 0.81f,
      227f to 0.78f,
      326f to 1.00f,
      341f to 1.22f,
      383f to 2.49f,
      408f to 3.46f,
      424f to 5.00f,
    )
    measured.forEach { (elapsedMs, expected) ->
      assertEquals("at ${elapsedMs}ms", expected, splashScaleAt(elapsedMs, targetScale), expected * 0.15f)
    }
  }

  @Test
  fun `logo never stalls or jumps during the zoom`() {
    val frameMs = 1000f / 120f
    var elapsedMs = 290f
    while (elapsedMs + frameMs <= 510f) {
      val growth = splashScaleAt(elapsedMs + frameMs, targetScale) / splashScaleAt(elapsedMs, targetScale)
      assertTrue("growth $growth at ${elapsedMs}ms", growth > 1f && growth < 1.4f)
      elapsedMs += frameMs
    }
    assertEquals(targetScale, splashScaleAt(510f, targetScale), 0.01f)
  }

  @Test
  fun `content stays hidden through the dip and is fully visible at the end`() {
    assertEquals(0f, splashRevealAt(270f), 0f)
    assertEquals(0f, splashRevealAt(345f), 0f)
    assertEquals(1f, splashRevealAt(510f), 0f)
  }
}
