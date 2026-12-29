package app.aryan447.mpvium.preferences

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum
import app.aryan447.mpvium.ui.player.controls.components.panels.SubtitlesBorderStyle

class SubtitlesPreferences(
  preferenceStore: PreferenceStore,
) {
  val preferredLanguages = preferenceStore.getString("sub_preferred_languages")
  val autoloadMatchingSubtitles = preferenceStore.getBoolean("sub_autoload_enabled", true)

  val fontsFolder = preferenceStore.getString("sub_fonts_folder")
  val font = preferenceStore.getString("sub_font", "")
  val fontSize = preferenceStore.getInt("sub_font_size", 55)
  val subScale = preferenceStore.getFloat("sub_scale", 1f)
  val borderSize = preferenceStore.getInt("sub_border_size", 3)
  val bold = preferenceStore.getBoolean("sub_bold", false)
  val italic = preferenceStore.getBoolean("sub_italic", false)

  val textColor = preferenceStore.getInt("sub_color_text", Color.White.toArgb())

  val borderColor = preferenceStore.getInt("sub_color_border", Color.Black.toArgb())
  val borderStyle = preferenceStore.getEnum("sub_border_style", SubtitlesBorderStyle.OutlineAndShadow)
  val shadowOffset = preferenceStore.getInt("sub_shadow_offset", 0)
  val backgroundColor = preferenceStore.getInt("sub_color_bg", Color.Transparent.toArgb())
  val contrastBoost = preferenceStore.getBoolean("sub_contrast_boost", false)

  val justification = preferenceStore.getEnum("sub_justify", SubtitleJustification.Auto)
  val subPos = preferenceStore.getInt("sub_pos", 100)
  val persistSubPos = preferenceStore.getBoolean("sub_persist_pos", false)
  val autoPositionAboveSeekbar = preferenceStore.getBoolean("sub_auto_position_above_seekbar", true)
  val muteAwareCaptions = preferenceStore.getBoolean("sub_mute_aware_captions", false)
  val subtitleScope = preferenceStore.getEnum("sub_scope", SubtitleScope.PER_TITLE)

  val overrideAssSubs = preferenceStore.getBoolean("sub_override_ass")
  val scaleByWindow = preferenceStore.getBoolean("sub_scale_by_window", true)

  val defaultSubDelay = preferenceStore.getInt("sub_default_delay")
  val defaultSubSpeed = preferenceStore.getFloat("sub_default_speed", 1f)

  val pickerPath = preferenceStore.getString("sub_picker_path")

  val subdlApiKey = preferenceStore.getString("subdl_api_key", "")
  val wyzieApiKey = preferenceStore.getString("wyzie_api_key", "")
  val subsourceApiKey = preferenceStore.getString("subsource_api_key", "")
  val subtitleSaveFolder = preferenceStore.getString("sub_save_folder", "")
  val subdlLanguages = preferenceStore.getStringSet("subdl_languages", setOf("en"))

  val wyzieSources = preferenceStore.getStringSet("wyzie_sources", setOf("all"))
  val keylessSources = preferenceStore.getStringSet("keyless_sources", setOf("all"))
  val wyzieFormats = preferenceStore.getStringSet("wyzie_formats", setOf("srt", "ass"))
  val wyzieEncodings = preferenceStore.getStringSet("wyzie_encodings", setOf("utf-8"))
  val wyzieHearingImpaired = preferenceStore.getBoolean("wyzie_hi", false)

  // Explain feature: also translate looked-up words. Empty = system language.
  val explainTranslationLang = preferenceStore.getString("explain_translation_lang", "")
}

enum class SubtitleJustification(
  val value: String,
  val icon: ImageVector,
) {
  Left("left", Icons.AutoMirrored.Default.FormatAlignLeft),
  Center("center", Icons.Default.FormatAlignCenter),
  Right("right", Icons.AutoMirrored.Default.FormatAlignRight),
  Auto("auto", Icons.Default.FormatAlignJustify),
}

enum class SubtitleScope {
  GLOBAL,
  PER_TITLE,
}
