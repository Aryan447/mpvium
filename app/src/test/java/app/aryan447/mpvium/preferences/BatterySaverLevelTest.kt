package app.aryan447.mpvium.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySaverLevelTest {
  private fun disabledEffects(level: BatterySaverLevel): Int =
    listOf(
      level.allowsLoopingMotion,
      level.allowsDecoration,
      level.allowsTransitions,
      level.allowsVideoEnhancement,
    ).count { !it }

  @Test
  fun `off keeps every effect and maximum removes them all`() {
    assertEquals(0, disabledEffects(BatterySaverLevel.Off))
    assertEquals(4, disabledEffects(BatterySaverLevel.Maximum))
  }

  @Test
  fun `each level saves more than the one before it`() {
    BatterySaverLevel.entries.zipWithNext { lower, higher ->
      assertTrue(disabledEffects(higher) > disabledEffects(lower))
    }
  }

  @Test
  fun `light only stops looping motion`() {
    assertFalse(BatterySaverLevel.Light.allowsLoopingMotion)
    assertTrue(BatterySaverLevel.Light.allowsDecoration)
  }

  @Test
  fun `animated seekbar styles fall back to standard from balanced up`() {
    assertEquals(SeekbarStyle.Wavy, BatterySaverLevel.Light.effectiveSeekbarStyle(SeekbarStyle.Wavy))
    assertEquals(SeekbarStyle.Standard, BatterySaverLevel.Balanced.effectiveSeekbarStyle(SeekbarStyle.Wavy))
    assertEquals(SeekbarStyle.Standard, BatterySaverLevel.Maximum.effectiveSeekbarStyle(SeekbarStyle.Glow))
    assertEquals(SeekbarStyle.Thick, BatterySaverLevel.Maximum.effectiveSeekbarStyle(SeekbarStyle.Thick))
  }
}
