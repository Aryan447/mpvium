package app.aryan447.mpvium.utils.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

class DefaultSubtitleFontTest {
  private val libraryConfig =
    """
    <fontconfig>
    <dir>/system/fonts/</dir>
    <alias><family>sans-serif</family>
    <prefer>
    <family>Roboto</family>
    </prefer>
    </alias>
    </fontconfig>
    """.trimIndent()

  private fun texts(
    config: String,
    tag: String,
  ): List<String> {
    val root =
      DocumentBuilderFactory
        .newInstance()
        .newDocumentBuilder()
        .parse(config.byteInputStream())
        .documentElement
    val nodes = root.getElementsByTagName(tag)
    return (0 until nodes.length).map { (nodes.item(it) as Element).textContent.trim() }
  }

  @Test
  fun `bundled font comes before system fonts`() {
    val config = DefaultSubtitleFont.preferBundledFont(libraryConfig, "/data/app/default-fonts")

    assertEquals(listOf("/data/app/default-fonts", "/system/fonts/"), texts(config, "dir"))
    assertEquals(listOf("Droid Sans Fallback", "Roboto"), texts(config, "prefer"))
  }

  @Test
  fun `system font sharing the bundled family name is ignored`() {
    val config = DefaultSubtitleFont.preferBundledFont(libraryConfig, "/data/app/default-fonts")

    assertTrue("/system/fonts/DroidSansFallback*" in texts(config, "glob"))
  }
}
