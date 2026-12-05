package app.aryan447.mpvium.ui.player.controls

import app.aryan447.mpvium.ui.player.VideoAspect
import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicSubtitlePositionTest {
  @Test
  fun `useMargins uses full container height regardless of letterboxing`() {
    val (top, height) = subtitleReferenceRect(
      containerWidth = 1080f,
      containerHeight = 2400f,
      useMargins = true,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    assertEquals(0f, top, 0.01f)
    assertEquals(2400f, height, 0.01f)
  }

  @Test
  fun `without margins letterboxed video constrains subtitle reference rect`() {
    val (top, height) = subtitleReferenceRect(
      containerWidth = 1080f,
      containerHeight = 2400f,
      useMargins = false,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    val expectedHeight = 1080f / (16f / 9f)
    val expectedTop = (2400f - expectedHeight) / 2f
    assertEquals(expectedTop, top, 0.5f)
    assertEquals(expectedHeight, height, 0.5f)
  }

  @Test
  fun `max sub-pos places subtitles cleanly above controls in landscape`() {
    val maxPos = calculateMaxSubPosAboveControls(
      controlsTopY = 720f,
      gapPx = 48f,
      containerWidth = 1920f,
      containerHeight = 1080f,
      useMargins = true,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    // (720 - 48) / 1080 * 100 = 62.22 -> 62
    assertEquals(62, maxPos)
  }

  @Test
  fun `max sub-pos returns 100 when letterboxed video is already above controls`() {
    val maxPos = calculateMaxSubPosAboveControls(
      controlsTopY = 1900f,
      gapPx = 48f,
      containerWidth = 1080f,
      containerHeight = 2400f,
      useMargins = false,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    assertEquals(100, maxPos)
  }

  @Test
  fun `isSubtitleBelowSeekbar is false when subtitles are already above seekbar`() {
    val below = isSubtitleBelowSeekbar(
      baseSubPos = 70,
      seekbarTopY = 900f,
      containerWidth = 1920f,
      containerHeight = 1080f,
      useMargins = true,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    assertEquals(false, below)
  }

  @Test
  fun `isSubtitleBelowSeekbar is true when subtitles fall below seekbar`() {
    val below = isSubtitleBelowSeekbar(
      baseSubPos = 100,
      seekbarTopY = 900f,
      containerWidth = 1920f,
      containerHeight = 1080f,
      useMargins = true,
      aspect = VideoAspect.Fit,
      videoZoom = 0f,
      videoAspectRatio = 16.0 / 9.0,
    )
    assertEquals(true, below)
  }
}
