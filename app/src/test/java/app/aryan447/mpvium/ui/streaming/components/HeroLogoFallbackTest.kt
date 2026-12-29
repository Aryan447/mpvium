package app.aryan447.mpvium.ui.streaming.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroLogoFallbackTest {

  @Test
  fun whenLogoAvailable_keepsDefaultBackdropAndShowsTitleOrLogo() {
    val result = resolveHeroLogoFallback(
      hasNoLogo = false,
      posterUrl = "https://image.tmdb.org/t/p/w780/poster.jpg",
      defaultHeroImageUrl = "https://image.tmdb.org/t/p/w1280/backdrop.jpg",
    )

    assertEquals("https://image.tmdb.org/t/p/w1280/backdrop.jpg", result.imageUrl)
    assertFalse(result.usePosterWithInbuiltLogo)
    assertFalse(result.hideTitleOverlay)
  }

  @Test
  fun whenNoLogoAndPosterPresent_showsPosterWithInbuiltLogoAndHidesTextOverlay() {
    val result = resolveHeroLogoFallback(
      hasNoLogo = true,
      posterUrl = "https://image.tmdb.org/t/p/w780/poster.jpg",
      defaultHeroImageUrl = "https://image.tmdb.org/t/p/w1280/backdrop.jpg",
    )

    assertEquals("https://image.tmdb.org/t/p/w780/poster.jpg", result.imageUrl)
    assertTrue(result.usePosterWithInbuiltLogo)
    assertTrue(result.hideTitleOverlay)
  }

  @Test
  fun whenNoLogoAndPosterMissing_fallsBackToDefaultHeroAndKeepsTextTitle() {
    val result = resolveHeroLogoFallback(
      hasNoLogo = true,
      posterUrl = null,
      defaultHeroImageUrl = "https://image.tmdb.org/t/p/w1280/backdrop.jpg",
    )

    assertEquals("https://image.tmdb.org/t/p/w1280/backdrop.jpg", result.imageUrl)
    assertFalse(result.usePosterWithInbuiltLogo)
    assertFalse(result.hideTitleOverlay)
  }

  @Test
  fun whenNoLogoAndPosterBlank_fallsBackToDefaultHeroAndKeepsTextTitle() {
    val result = resolveHeroLogoFallback(
      hasNoLogo = true,
      posterUrl = "   ",
      defaultHeroImageUrl = null,
    )

    assertNull(result.imageUrl)
    assertFalse(result.usePosterWithInbuiltLogo)
    assertFalse(result.hideTitleOverlay)
  }
}
