package app.aryan447.mpvium.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class DynamicCropEngineTest {

  // Mirrors what mpv forwards from FFmpeg: `pts` in microseconds, `t` in seconds, `limit` as a fraction.
  private fun cropLine(w: Int, h: Int, x: Int, y: Int, timeSec: Double, limit: Int = 26): String =
    String.format(
      Locale.ROOT,
      "cropdetect@dyn_cd: x1:%d x2:%d y1:%d y2:%d w:%d h:%d x:%d y:%d pts:%d t:%f limit:%f crop=%d:%d:%d:%d\n",
      x, x + w - 1, y, y + h - 1, w, h, x, y, (timeSec * 1_000_000).toLong(), timeSec, limit / 255.0, w, h, x, y,
    )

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
  fun doesNotCropBeforeRatioTimerElapses() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)
    for (i in 0..45) {
      assertTrue(engine.onLogLine(cropLine(1920, 804, 0, 138, i / 24.0)).isEmpty())
    }
  }

  @Test
  fun keepsDetectingAfterLimitChanges() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)
    var filterLimit = engine.currentLimit
    var sawLimitUpdate = false
    val applied = mutableListOf<DynamicCropEngine.Action.ApplyCrop>()

    // Unstable, off-center detections lower the limit; the letterbox that follows must still be cropped.
    for (i in 0 until 96) {
      val t = i / 24.0
      val line = if (i < 12) {
        cropLine(1200 - i * 8, 500 - i * 4, 100, 300, t, filterLimit)
      } else {
        cropLine(1920, 804, 0, 138, t, filterLimit)
      }
      for (action in engine.onLogLine(line)) {
        when (action) {
          is DynamicCropEngine.Action.UpdateLimit -> {
            sawLimitUpdate = true
            filterLimit = action.limit
          }
          is DynamicCropEngine.Action.ApplyCrop -> applied.add(action)
        }
      }
    }

    assertTrue("Expected the detection limit to adapt", sawLimitUpdate)
    assertEquals("1920x804+0+138", applied.last().rect.mpvVideoCrop)
  }

  @Test
  fun recoversWhenLimitChangeNeverReachesFilter() {
    val engine = DynamicCropEngine(sourceWidth = 1920, sourceHeight = 1080)
    val applied = mutableListOf<DynamicCropEngine.Action.ApplyCrop>()
    for (i in 0 until 120) {
      val t = i / 24.0
      val line = if (i < 12) {
        cropLine(1200 - i * 8, 500 - i * 4, 100, 300, t)
      } else {
        cropLine(1920, 804, 0, 138, t)
      }
      applied.addAll(engine.onLogLine(line).filterIsInstance<DynamicCropEngine.Action.ApplyCrop>())
    }
    assertEquals("1920x804+0+138", applied.last().rect.mpvVideoCrop)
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
