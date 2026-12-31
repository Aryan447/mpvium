package app.aryan447.mpvium.ui.player.controls.components.panels

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.BorderStyle
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.SubtitleJustification
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.preferences.preference.deleteAndGet
import app.aryan447.mpvium.presentation.components.ExpandableCard
import app.aryan447.mpvium.presentation.components.ExposedTextDropDownMenu
import app.aryan447.mpvium.presentation.components.SliderItem
import app.aryan447.mpvium.ui.player.controls.CARDS_MAX_WIDTH
import app.aryan447.mpvium.ui.player.controls.panelCardsColors
import app.aryan447.mpvium.ui.theme.spacing
import com.github.k1rakishou.fsaf.FileManager
import com.yubyf.truetypeparser.TTFFile
import `is`.xyz.mpv.MPV
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.zhanghai.compose.preference.ListPreference
import me.zhanghai.compose.preference.ListPreferenceType
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.preferenceTheme
import org.koin.compose.koinInject
import app.aryan447.mpvium.ui.player.MpvPlayer
import `is`.xyz.mpv.propFlow

@SuppressLint("MutableCollectionMutableState")
@Composable
fun SubtitleSettingsTypographyCard(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val preferences = koinInject<SubtitlesPreferences>()
  val fileManager = koinInject<FileManager>()
  var isExpanded by remember { mutableStateOf(true) }
  val fonts by remember { mutableStateOf(mutableListOf<String>("Default")) }
  var fontsLoadingIndicator: (@Composable () -> Unit)? by remember {
    val indicator: (@Composable () -> Unit) = {
      CircularProgressIndicator(Modifier.size(32.dp))
    }
    mutableStateOf(indicator)
  }
  LaunchedEffect(Unit) {
    withContext(Dispatchers.IO) {
      val fontsDir = fileManager.fromPath(context.filesDir.path + "/fonts")
      if (fileManager.exists(fontsDir)) {
        fonts.addAll(
          fileManager
            .listFiles(fontsDir)
            .filter { fileManager.isFile(it) && fileManager.getName(it).lowercase().matches(".*\\.[ot]tf$".toRegex()) }
            .mapNotNull {
              runCatching {
                TTFFile.open(fileManager.getInputStream(it) ?: return@mapNotNull null).families.values.first()
              }.getOrNull()
            }.distinct()
        )
      }
      fontsLoadingIndicator = null
    }
  }

  ExpandableCard(
    isExpanded = isExpanded,
    onExpand = { isExpanded = !isExpanded },
    title = {
      Row(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
      ) {
        Icon(Icons.Default.FormatColorText, null)
        Text(stringResource(R.string.player_sheets_sub_typography_card_title))
      }
    },
    modifier = modifier.widthIn(max = CARDS_MAX_WIDTH),
    colors = panelCardsColors(),
  ) {
    Column {
      val isBold by MpvPlayer.mpv.propFlow<Boolean>("sub-bold").collectAsState()
      val isItalic by MpvPlayer.mpv.propFlow<Boolean>("sub-italic").collectAsState()
      val mpvJustify by MpvPlayer.mpv.propFlow<String>("sub-justify").collectAsState()
      val justify by remember {
        derivedStateOf {
          SubtitleJustification.entries.firstOrNull { it.value == mpvJustify }
            ?: preferences.justification.get()
        }
      }
      val font by MpvPlayer.mpv.propFlow<String>("sub-font").collectAsState()
      val fontSize by MpvPlayer.mpv.propFlow<Int>("sub-font-size").collectAsState()
      val mpvBorderStyle by MpvPlayer.mpv.propFlow<String>("sub-border-style").collectAsState()
      val borderStyle by remember {
        derivedStateOf {
          SubtitlesBorderStyle.entries.firstOrNull { it.value == mpvBorderStyle }
            ?: preferences.borderStyle.get()
        }
      }
      val borderSize by MpvPlayer.mpv.propFlow<Int>("sub-outline-size").collectAsState()
      val shadowOffset by MpvPlayer.mpv.propFlow<Int>("sub-shadow-offset").collectAsState()
      Row(
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(start = MaterialTheme.spacing.extraSmall, end = MaterialTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconToggleButton(
          checked = isBold == true,
          onCheckedChange = {
            preferences.bold.set(it)
            MpvPlayer.mpv.setPropertyBoolean("sub-bold", it)
          },
        ) {
          Icon(
            Icons.Default.FormatBold,
            null,
            modifier = Modifier.size(32.dp),
          )
        }
        IconToggleButton(
          checked = isItalic == true,
          onCheckedChange = {
            preferences.italic.set(it)
            MpvPlayer.mpv.setPropertyBoolean("sub-italic", it)
          },
        ) {
          Icon(
            Icons.Default.FormatItalic,
            null,
            modifier = Modifier.size(32.dp),
          )
        }
        SubtitleJustification.entries.minus(SubtitleJustification.Auto).forEach { justification ->
          IconToggleButton(
            checked = justify == justification,
            onCheckedChange = {
              MpvPlayer.mpv.setPropertyBoolean("sub-ass-justify", it)
              if (it) {
                preferences.justification.set(justification)
                MpvPlayer.mpv.setPropertyString("sub-justify", justification.value)
              } else {
                preferences.justification.set(SubtitleJustification.Auto)
                MpvPlayer.mpv.setPropertyString("sub-justify", SubtitleJustification.Auto.value)
              }
            },
          ) {
            Icon(justification.icon, null)
          }
        }
        Spacer(Modifier.weight(1f))
        TextButton(
          onClick = { resetTypography(preferences) },
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.FormatClear, null)
            Text(stringResource(R.string.generic_reset))
          }
        }
      }
      Row(
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          painterResource(R.drawable.outline_brand_family_24),
          null,
          modifier = Modifier.size(32.dp),
        )
        ExposedTextDropDownMenu(
          selectedValue = font.orEmpty().ifEmpty { "Default" },
          options = fonts.toImmutableList(),
          label = stringResource(R.string.player_sheets_sub_typography_font),
          onValueChangedEvent = {
            val actualFont = if (it == "Default") "" else it
            preferences.font.set(actualFont)
            MpvPlayer.mpv.setPropertyString("sub-font", actualFont)
            MpvPlayer.mpv.setPropertyString("secondary-sub-font", actualFont)
          },
          leadingIcon = fontsLoadingIndicator,
        )
      }
      SliderItem(
        label = stringResource(R.string.player_sheets_sub_typography_font_size),
        max = 100,
        min = 1,
        value = fontSize ?: preferences.fontSize.get(),
        valueText = (fontSize ?: preferences.fontSize.get()).toString(),
        onChange = {
          preferences.fontSize.set(it)
          MpvPlayer.mpv.setPropertyInt("sub-font-size", it)
        },
      ) {
        Icon(Icons.Default.FormatSize, null)
      }
      ProvidePreferenceLocals(
        theme = preferenceTheme(iconContainerMinWidth = 64.dp),
      ) {
        ListPreference(
          borderStyle,
          onValueChange = {
            preferences.borderStyle.set(it)
            MpvPlayer.mpv.setPropertyString("sub-border-style", it.value)
          },
          title = { Text(stringResource(R.string.player_sheets_subtitles_border_style)) },
          valueToText = { AnnotatedString(context.getString(it.titleRes)) },
          values = SubtitlesBorderStyle.entries,
          type = ListPreferenceType.DROPDOWN_MENU,
          summary = { Text(stringResource(borderStyle.titleRes)) },
          icon = { Icon(Icons.Default.BorderStyle, null) },
        )
      }
      SliderItem(
        stringResource(R.string.player_sheets_sub_typography_border_size),
        value = borderSize ?: preferences.borderSize.get(),
        valueText = (borderSize ?: preferences.borderSize.get()).toString(),
        onChange = {
          preferences.borderSize.set(it)
          MpvPlayer.mpv.setPropertyInt("sub-outline-size", it)
        },
        max = 20,
        icon = { Icon(Icons.Default.BorderColor, null) },
      )
      SliderItem(
        stringResource(R.string.player_sheets_subtitles_shadow_offset),
        value = shadowOffset ?: preferences.shadowOffset.get(),
        valueText = (shadowOffset ?: preferences.shadowOffset.get()).toString(),
        onChange = {
          preferences.shadowOffset.set(it)
          MpvPlayer.mpv.setPropertyInt("sub-shadow-offset", it)
        },
        max = 100,
        icon = { Icon(painterResource(R.drawable.sharp_shadow_24), null) },
      )
    }
  }
}

fun resetTypography(preferences: SubtitlesPreferences) {
  MpvPlayer.mpv.setPropertyBoolean("sub-bold", preferences.bold.deleteAndGet())
  MpvPlayer.mpv.setPropertyBoolean("sub-italic", preferences.italic.deleteAndGet())
  MpvPlayer.mpv.setPropertyBoolean("sub-ass-justify", false)
  MpvPlayer.mpv.setPropertyString("sub-justify", preferences.justification.deleteAndGet().value)
  MpvPlayer.mpv.setPropertyString("sub-font", preferences.font.deleteAndGet())
  MpvPlayer.mpv.setPropertyString("secondary-sub-font", preferences.font.get())
  MpvPlayer.mpv.setPropertyInt("sub-font-size", preferences.fontSize.deleteAndGet())
  MpvPlayer.mpv.setPropertyInt("sub-outline-size", preferences.borderSize.deleteAndGet())
  MpvPlayer.mpv.setPropertyInt("sub-shadow-offset", preferences.shadowOffset.deleteAndGet())
  MpvPlayer.mpv.setPropertyString("sub-border-style", preferences.borderStyle.deleteAndGet().value)
}

enum class SubtitlesBorderStyle(
  val value: String,
  @StringRes val titleRes: Int,
) {
  OutlineAndShadow("outline-and-shadow", R.string.player_sheets_subtitles_border_style_outline_and_shadow),
  OpaqueBox("opaque-box", R.string.player_sheets_subtitles_border_style_opaque_box),
}
