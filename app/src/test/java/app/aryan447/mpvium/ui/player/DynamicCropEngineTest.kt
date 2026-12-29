package app.aryan447.mpvium.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicCropEngineTest {

  private fun cropLine(w: Int, h: Int, x: Int, y: Int, ptsSec: Double): String =
    "[Parsed_cropdetect_1 @ 0x1] dyn_cd: x1:$x x2:${x + w - 1} y1:$y y2:${y + h - 1} w:$w h:$h x:$x y:$y pts:$ptsSec t:$ptsSec"

  @Test
  fun appliesKnownLetterboxCropAfterRatioTimer() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)
    val applied = mutableListOf<DynamicCropEngine.Action.ApplyCrop>()

    // Feed 2.39:1 letterbox frames (1920x804+0+138) every 0.5s up to 2.5s
    for (i in 0..5) {
      val actions = engine.onLogLine(cropLine(1920, 804, 0, 138, i * 0.5))
      applied.addAll(actions.filterIsInstance<DynamicCropEngine.Action.ApplyCrop>())
    }

    assertTrue("Expected ApplyCrop to be emitted once ratioTimer (2.0s) elapsed", applied.isNotEmpty())
    val last = applied.last()
    assertEquals(DynamicCropEngine.CropRect(1920, 804, 0, 138), last.rect)
    assertEquals("1920x804+0+138", last.rect.mpvVideoCrop)
    assertEquals(false, last.isSource)
  }

  @Test
  fun ignoresFramesWhilePausedOrSeeking() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)

    engine.isPaused = true
    for (i in 0..6) {
      assertTrue(engine.onLogLine(cropLine(1920, 804, 0, 138, i * 0.5)).isEmpty())
    }

    engine.isPaused = false
    engine.onSeek()
    for (i in 7..12) {
      assertTrue(engine.onLogLine(cropLine(1920, 804, 0, 138, i * 0.5)).isEmpty())
    }

    engine.onPlaybackRestart()
    val applied = mutableListOf<DynamicCropEngine.Action.ApplyCrop>()
    for (i in 13..18) {
      val actions = engine.onLogLine(cropLine(1920, 804, 0, 138, i * 0.5))
      applied.addAll(actions.filterIsInstance<DynamicCropEngine.Action.ApplyCrop>())
    }
    assertTrue("Expected crop after playback restart", applied.isNotEmpty())
  }

  @Test
  fun revertsToSourceWhenFullFrameReturns() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)
    for (i in 0..5) {
      engine.onLogLine(cropLine(1920, 804, 0, 138, i * 0.5))
    }

    val applied = mutableListOf<DynamicCropEngine.Action.ApplyCrop>()
    for (i in 6..8) {
      val actions = engine.onLogLine(cropLine(1920, 1080, 0, 0, i * 0.5))
      applied.addAll(actions.filterIsInstance<DynamicCropEngine.Action.ApplyCrop>())
    }

    assertTrue("Expected revert to full source", applied.any { it.isSource })
  }
}
