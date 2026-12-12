package app.aryan447.mpvium.ui.preferences

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.preferences.SubtitleScope
import app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.repository.wyzie.WyzieEncodings
import app.aryan447.mpvium.repository.wyzie.WyzieFormats
import app.aryan447.mpvium.repository.wyzie.SubtitleSiteSources
import app.aryan447.mpvium.repository.wyzie.WyzieLanguages
import app.aryan447.mpvium.repository.wyzie.WyzieSources
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.utils.media.CustomFontEntry
import app.aryan447.mpvium.utils.media.OpenDocumentTreeContract
import app.aryan447.mpvium.utils.media.copyFontsFromDirectory
import app.aryan447.mpvium.utils.media.loadCustomFontEntries
import com.github.k1rakishou.fsaf.FileManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.Preference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.TextFieldPreference
import org.koin.compose.koinInject

@Serializable
object SubtitlesPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val preferences = koinInject<SubtitlesPreferences>()
    val subtitleProfileRepository = koinInject<SubtitleProfileRepository>()
    val fileManager = koinInject<FileManager>()

    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(R.string.pref_subtitles))
      },
    ) { padding ->
      ProvidePreferenceLocals {
        val fontsFolder by preferences.fontsFolder.collectAsState()
        var availableFonts by remember { mutableStateOf<List<String>>(emptyList()) }
        var customFontEntries by remember { mutableStateOf<List<CustomFontEntry>>(emptyList()) }
        var fontLoadTrigger by remember { mutableIntStateOf(0) }
        var isLoadingFonts by remember { mutableStateOf(false) }

        val locationPicker =
          rememberLauncherForActivityResult(
            OpenDocumentTreeContract(),
          ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult

            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            preferences.fontsFolder.set(uri.toString())

            // Copy fonts immediately in background
            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
              isLoadingFonts = true
              copyFontsFromDirectory(context, fileManager, uri.toString())
              withContext(Dispatchers.Main) {
                fontLoadTrigger++
                isLoadingFonts = false
              }
            }
          }

        // Load fonts when folder changes or trigger is fired
        LaunchedEffect(fontsFolder, fontLoadTrigger) {
          customFontEntries = loadCustomFontEntries(context)
          availableFonts = listOf("Default") + customFontEntries.map { it.familyName }
        }

        // Auto-refresh fonts on app restart if directory is set
        LaunchedEffect(Unit) {
          if (fontsFolder.isNotBlank()) {
            isLoadingFonts = true
            withContext(Dispatchers.IO) {
              copyFontsFromDirectory(context, fileManager, fontsFolder)
            }
            fontLoadTrigger++
            isLoadingFonts = false
          }
        }

        val subtitleSaveFolder by preferences.subtitleSaveFolder.collectAsState()
        val wyzieHearingImpaired by preferences.wyzieHearingImpaired.collectAsState()
        val wyzieSources by preferences.wyzieSources.collectAsState()
        val keylessSources by preferences.keylessSources.collectAsState()
        val wyzieFormats by preferences.wyzieFormats.collectAsState()
        val wyzieEncodings by preferences.wyzieEncodings.collectAsState()

        val saveLocationPicker =
          rememberLauncherForActivityResult(
            OpenDocumentTreeContract(),
          ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult

            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            preferences.subtitleSaveFolder.set(uri.toString())
          }

        val listState = rememberLazyListState()
        val highlightState = rememberSettingsHighlightState(
          screen = SubtitlesPreferencesScreen,
          listState = listState,
          keyToIndex = mapOf(
            "subtitles.general" to 1,
            "subtitles.preferred_languages" to 1,
            "subtitles.explain_translation_lang" to 1,
            "subtitles.autoload" to 1,
            "subtitles.scope" to 1,
            "subtitles.override_ass" to 1,
            "subtitles.scale_by_window" to 1,
            "subtitles.fonts_dir" to 1,
            "subtitles.search" to 3,
          ),
        )

        LazyColumn(
          state = listState,
          modifier =
            Modifier
              .fillMaxSize()
              .padding(padding),
        ) {
          // === GENERAL SECTION ===
          item {
            PreferenceSectionHeader(title = stringResource(R.string.general), count = 7)
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "subtitles.general",
                isCard = true,
              ),
            ) {

              val preferredLanguages by preferences.preferredLanguages.collectAsState()
              TextFieldPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.preferred_languages",
                ),
                value = preferredLanguages,
                onValueChange = preferences.preferredLanguages::set,
                textToValue = { it },
                title = { Text(stringResource(R.string.pref_preferred_languages)) },
                summary = {
                  if (preferredLanguages.isNotBlank()) {
                    Text(
                      preferredLanguages,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else {
                    Text(
                      stringResource(R.string.not_set_video_default),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Translate)
                },
                textField = { value, onValueChange, _ ->
                  Column {
                    Text(stringResource(R.string.enter_language_codes))
                    TextField(
                      value,
                      onValueChange,
                      modifier = Modifier.fillMaxWidth(),
                      placeholder = { Text(stringResource(R.string.language_codes_placeholder)) },
                    )
                  }
                },
              )

              PreferenceDivider()

              val explainTranslationLang by preferences.explainTranslationLang.collectAsState()
              ExpressiveListPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.explain_translation_lang",
                ),
                value = explainTranslationLang,
                onValueChange = { preferences.explainTranslationLang.set(it) },
                values = explainTranslationLanguages,
                valueToText = { code ->
                  AnnotatedString(explainLanguageDisplayName(code))
                },
                title = { Text(stringResource(R.string.pref_explain_translation_lang_title)) },
                summary = {
                  Text(
                    explainLanguageDisplayName(explainTranslationLang),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Language)
                },
              )

              PreferenceDivider()

              val autoload by preferences.autoloadMatchingSubtitles.collectAsState()
              HapticSwitchPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.autoload",
                ),
                value = autoload,
                onValueChange = { preferences.autoloadMatchingSubtitles.set(it) },
                title = { Text(stringResource(R.string.pref_subtitles_autoload_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_autoload_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Download)
                },
              )

              PreferenceDivider()

              val overrideAss by preferences.overrideAssSubs.collectAsState()
              HapticSwitchPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.override_ass",
                ),
                value = overrideAss,
                onValueChange = { preferences.overrideAssSubs.set(it) },
                title = { Text(stringResource(R.string.player_sheets_sub_override_ass)) },
                summary = {
                  Text(
                    stringResource(R.string.player_sheets_sub_override_ass_subtitle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.TextFields)
                },
              )

              PreferenceDivider()

              val scaleByWindow by preferences.scaleByWindow.collectAsState()
              HapticSwitchPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.scale_by_window",
                ),
                value = scaleByWindow,
                onValueChange = { preferences.scaleByWindow.set(it) },
                title = { Text(stringResource(R.string.player_sheets_sub_scale_by_window)) },
                summary = {
                  Text(
                    stringResource(R.string.player_sheets_sub_scale_by_window_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Fullscreen)
                },
              )

              PreferenceDivider()

              val persistSubPos by preferences.persistSubPos.collectAsState()
              HapticSwitchPreference(
                value = persistSubPos,
                onValueChange = { preferences.persistSubPos.set(it) },
                title = { Text(stringResource(R.string.pref_subtitles_persist_pos_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_persist_pos_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Save)
                },
              )

              PreferenceDivider()

              val autoPositionAboveSeekbar by preferences.autoPositionAboveSeekbar.collectAsState()
              HapticSwitchPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.auto_position",
                ),
                value = autoPositionAboveSeekbar,
                onValueChange = { preferences.autoPositionAboveSeekbar.set(it) },
                title = { Text(stringResource(R.string.pref_subtitles_auto_position_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_auto_position_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.VerticalAlignTop)
                },
              )

              PreferenceDivider()

              val muteAwareCaptions by preferences.muteAwareCaptions.collectAsState()
              HapticSwitchPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.mute_aware_captions",
                ),
                value = muteAwareCaptions,
                onValueChange = { preferences.muteAwareCaptions.set(it) },
                title = { Text(stringResource(R.string.pref_subtitles_mute_aware_title)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_mute_aware_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Subtitles)
                },
              )

              PreferenceDivider()

              val subtitleScope by preferences.subtitleScope.collectAsState()
              ExpressiveListPreference(
                modifier = Modifier.settingsHighlightTarget(
                  state = highlightState,
                  key = "subtitles.scope",
                ),
                value = subtitleScope,
                onValueChange = { preferences.subtitleScope.set(it) },
                values = SubtitleScope.entries,
                valueToText = { scope ->
                  androidx.compose.ui.text.AnnotatedString(
                    when (scope) {
                      SubtitleScope.GLOBAL -> stringResource(R.string.pref_subtitles_scope_global)
                      SubtitleScope.PER_TITLE -> stringResource(R.string.pref_subtitles_scope_per_title)
                    }
                  )
                },
                title = { Text(stringResource(R.string.pref_subtitles_scope_title)) },
                summary = {
                  Text(
                    when (subtitleScope) {
                      SubtitleScope.GLOBAL -> stringResource(R.string.pref_subtitles_scope_global_summary)
                      SubtitleScope.PER_TITLE -> stringResource(R.string.pref_subtitles_scope_per_title_summary)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Layers)
                },
              )

              PreferenceDivider()

              // Directory picker preference with reload and clear icons on the right
              Box(
                modifier =
                  Modifier
                    .settingsHighlightTarget(
                      state = highlightState,
                      key = "subtitles.fonts_dir",
                    )
                    .fillMaxWidth()
                    .clickable { locationPicker.launch(null) }
                    .padding(vertical = 16.dp, horizontal = 16.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  PreferenceIconBox(icon = Icons.Outlined.Folder)
                  Spacer(modifier = Modifier.width(16.dp))
                  // Left side: Title + summary
                  Column(
                    modifier = Modifier.weight(1f),
                  ) {
                    Text(
                      stringResource(R.string.pref_subtitles_fonts_dir),
                      style = MaterialTheme.typography.titleMedium,
                    )
                    if (fontsFolder.isBlank()) {
                      Text(
                        stringResource(R.string.not_set_system_fonts),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    } else {
                      if (availableFonts.isNotEmpty()) {
                        Text(
                          stringResource(R.string.fonts_loaded, availableFonts.size),
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                      }
                    }
                  }

                  // Right side: Action icons
                  if (fontsFolder.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      // Refresh icon or loading spinner
                      if (isLoadingFonts) {
                        Box(
                          modifier = Modifier.size(48.dp),
                          contentAlignment = Alignment.Center,
                        ) {
                          LoadingIndicator(
                            modifier = Modifier.size(28.dp),
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                      } else {
                        IconButton(
                          onClick = {
                            kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                              isLoadingFonts = true
                              copyFontsFromDirectory(context, fileManager, fontsFolder)
                              withContext(Dispatchers.Main) {
                                fontLoadTrigger++
                                isLoadingFonts = false
                              }
                            }
                          },
                        ) {
                          Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.reload_fonts),
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      }

                      // Clear icon (always visible when directory is set)
                      IconButton(
                        onClick = {
                          preferences.fontsFolder.set("")
                          fontLoadTrigger++
                        },
                      ) {
                        Icon(
                          Icons.Default.Clear,
                          contentDescription = stringResource(R.string.clear_font_directory),
                          tint = MaterialTheme.colorScheme.tertiary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // === ONLINE SUBTITLE SECTION ===
          item {
            PreferenceSectionHeader(title = "Subtitle Search", count = 8)
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "subtitles.search",
                isCard = true,
              ),
            ) {
              // Location display
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { saveLocationPicker.launch(null) }
                  .padding(vertical = 16.dp, horizontal = 16.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  PreferenceIconBox(icon = Icons.Outlined.FolderOpen)
                  Spacer(modifier = Modifier.width(16.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      stringResource(R.string.pref_subtitles_save_location),
                      style = MaterialTheme.typography.titleMedium,
                    )
                    val folderPath = if (subtitleSaveFolder.isBlank()) {
                      stringResource(R.string.not_set_video_default)
                    } else {
                      Uri.parse(subtitleSaveFolder).path ?: subtitleSaveFolder
                    }
                    Text(
                      text = folderPath,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              PreferenceDivider()

              var showClearDialog by remember { mutableStateOf(false) }
              val scope = androidx.compose.runtime.rememberCoroutineScope()

              // Wyzie Sources
              MultiChoicePreference(
                title = { Text("Subtitle Sources") },
                summary = {
                  val summaryText = if (wyzieSources.isEmpty() || wyzieSources.contains("all")) {
                    "All"
                  } else {
                    wyzieSources.mapNotNull { WyzieSources.ALL[it] }.joinToString(", ")
                  }
                  Text(summaryText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                values = WyzieSources.ALL,
                selectedValues = wyzieSources,
                onValuesChange = { preferences.wyzieSources.set(it) },
                hasAllOption = true,
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.CloudDownload)
                },
              )

              PreferenceDivider()

              // Keyless subtitle websites (scraped, no API key)
              val allSourcesLabel = stringResource(R.string.subtitle_sources_all)
              MultiChoicePreference(
                title = { Text(stringResource(R.string.pref_subtitles_keyless_sources)) },
                summary = {
                  val summaryText = if (keylessSources.isEmpty() || keylessSources.contains("all")) {
                    allSourcesLabel
                  } else {
                    keylessSources.mapNotNull { SubtitleSiteSources.ALL[it] }.joinToString(", ")
                  }
                  Text(summaryText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                values = mapOf(SubtitleSiteSources.ALL_KEY to allSourcesLabel) + SubtitleSiteSources.ALL,
                selectedValues = keylessSources,
                onValuesChange = { preferences.keylessSources.set(it) },
                hasAllOption = true,
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Language)
                },
              )

              PreferenceDivider()

              // Languages
              val subdlLanguages by preferences.subdlLanguages.collectAsState()
              MultiChoicePreference(
                title = { Text(stringResource(R.string.pref_subtitles_subdl_languages)) },
                summary = {
                  val summaryText = if (subdlLanguages.isEmpty() || subdlLanguages.contains("all")) {
                    stringResource(R.string.all_languages)
                  } else {
                    subdlLanguages.mapNotNull { WyzieLanguages.ALL[it] }.joinToString(", ")
                  }
                  Text(summaryText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                values = WyzieLanguages.SORTED,
                selectedValues = subdlLanguages,
                onValuesChange = { preferences.subdlLanguages.set(it) },
                hasAllOption = true,
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Translate)
                },
              )

              PreferenceDivider()

              // Advanced Filters (Toggleable)
              var showAdvanced by remember { mutableStateOf(false) }
              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = "Advanced Search Filters",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                  )
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = if (showAdvanced) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }

                if (showAdvanced) {
                  Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HapticSwitchPreference(
                      value = wyzieHearingImpaired,
                      onValueChange = { preferences.wyzieHearingImpaired.set(it) },
                      title = { Text("Hearing-impaired friendly") },
                      summary = {
                        Text(
                          "Only show subtitles optimized for hearing impaired",
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      },
                      icon = {
                        PreferenceRowIcon(icon = Icons.Outlined.Accessibility)
                      },
                    )

                    PreferenceDivider()

                    MultiChoicePreference(
                      title = { Text("Preferred Formats") },
                      summary = {
                        val summaryText = if (wyzieFormats.isEmpty() || wyzieFormats.contains("all")) {
                          "All"
                        } else {
                          wyzieFormats.mapNotNull { WyzieFormats.ALL[it] }.joinToString(", ")
                        }
                        Text(summaryText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      },
                      values = WyzieFormats.ALL,
                      selectedValues = wyzieFormats,
                      onValuesChange = { preferences.wyzieFormats.set(it) },
                      hasAllOption = true,
                      icon = {
                        PreferenceRowIcon(icon = Icons.Outlined.Description)
                      },
                    )

                    PreferenceDivider()

                    MultiChoicePreference(
                      title = { Text("Preferred Encodings") },
                      summary = {
                        val summaryText = if (wyzieEncodings.isEmpty() || wyzieEncodings.contains("all")) {
                          "All"
                        } else {
                          wyzieEncodings.mapNotNull { WyzieEncodings.ALL[it] }.joinToString(", ")
                        }
                        Text(summaryText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      },
                      values = WyzieEncodings.ALL,
                      selectedValues = wyzieEncodings,
                      onValuesChange = { preferences.wyzieEncodings.set(it) },
                      hasAllOption = true,
                      icon = {
                        PreferenceRowIcon(icon = Icons.Outlined.Code)
                      },
                    )

                    Spacer(modifier = Modifier.size(16.dp))
                  }
                }
              }

              PreferenceDivider()

              Preference(
                title = { Text(stringResource(R.string.pref_subtitles_clear_downloads), color = MaterialTheme.colorScheme.error) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_clear_downloads_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onClick = { showClearDialog = true },
                enabled = subtitleSaveFolder.isNotBlank(),
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Delete)
                },
              )

              if (showClearDialog) {
                AlertDialog(
                  onDismissRequest = { showClearDialog = false },
                  containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
                  title = { Text(stringResource(R.string.pref_subtitles_clear_downloads)) },
                  text = { Text(stringResource(R.string.pref_subtitles_clear_downloads_confirmation)) },
                  confirmButton = {
                    TextButton(
                      onClick = {
                        showClearDialog = false
                        scope.launch(Dispatchers.IO) {
                          runCatching {
                            val uri = Uri.parse(subtitleSaveFolder)
                            val folder = DocumentFile.fromTreeUri(context, uri)
                            folder?.listFiles()?.forEach { it.delete() }
                            withContext(Dispatchers.Main) {
                              android.widget.Toast.makeText(context, R.string.toast_subtitles_cleared, android.widget.Toast.LENGTH_SHORT).show()
                            }
                          }.onFailure { e ->
                            withContext(Dispatchers.Main) {
                              android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                          }
                        }
                      }
                    ) {
                      Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                  },
                  dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                      Text(stringResource(android.R.string.cancel))
                    }
                  }
                )
              }

              PreferenceDivider()

              var showClearProfilesDialog by remember { mutableStateOf(false) }

              Preference(
                title = { Text(stringResource(R.string.pref_subtitles_clear_all_profiles), color = MaterialTheme.colorScheme.error) },
                summary = {
                  Text(
                    stringResource(R.string.pref_subtitles_clear_all_profiles_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onClick = { showClearProfilesDialog = true },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.Delete)
                },
              )

              if (showClearProfilesDialog) {
                AlertDialog(
                  onDismissRequest = { showClearProfilesDialog = false },
                  containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
                  title = { Text(stringResource(R.string.pref_subtitles_clear_all_profiles_dialog_title)) },
                  text = { Text(stringResource(R.string.pref_subtitles_clear_all_profiles_dialog_message)) },
                  confirmButton = {
                    TextButton(
                      onClick = {
                        showClearProfilesDialog = false
                        scope.launch(Dispatchers.IO) {
                          runCatching {
                            subtitleProfileRepository.clearAllProfiles()
                            withContext(Dispatchers.Main) {
                              android.widget.Toast.makeText(context, R.string.toast_subtitle_profiles_cleared, android.widget.Toast.LENGTH_SHORT).show()
                            }
                          }.onFailure { e ->
                            withContext(Dispatchers.Main) {
                              android.widget.Toast.makeText(context, "Error: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                          }
                        }
                      }
                    ) {
                      Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                    }
                  },
                  dismissButton = {
                    TextButton(onClick = { showClearProfilesDialog = false }) {
                      Text(stringResource(android.R.string.cancel))
                    }
                  }
                )
              }

              PreferenceDivider()

              // Wyzie API Key (optional fallback)
              val wyzieApiKey by preferences.wyzieApiKey.collectAsState()
              TextFieldPreference(
                value = wyzieApiKey,
                onValueChange = { preferences.wyzieApiKey.set(it) },
                title = { Text("Wyzie API Key (optional)") },
                summary = {
                  if (wyzieApiKey.isBlank()) {
                    Text(
                      "Fallback for Wyzie. Primary is Stremio (keyless). Get free key at store.wyzie.io/redeem",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      style = MaterialTheme.typography.bodySmall
                    )
                  } else {
                    Text(
                      "Key set (${wyzieApiKey.take(4)}****)",
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                },
                textToValue = { it },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.VpnKey)
                },
                textField = { value, onValueChange, _ ->
                  TextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter Wyzie API key") },
                    singleLine = true
                  )
                }
              )

              PreferenceDivider()

              // SubSource API Key (optional provider)
              val subsourceApiKey by preferences.subsourceApiKey.collectAsState()
              TextFieldPreference(
                value = subsourceApiKey,
                onValueChange = { preferences.subsourceApiKey.set(it) },
                title = { Text("SubSource API Key (optional)") },
                summary = {
                  if (subsourceApiKey.isBlank()) {
                    Text(
                      "Adds SubSource to online subtitle search. Get a free key at subsource.net (Profile → API)",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      style = MaterialTheme.typography.bodySmall
                    )
                  } else {
                    Text(
                      "Key set (${subsourceApiKey.take(4)}****)",
                      color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                },
                textToValue = { it },
                icon = {
                  PreferenceRowIcon(icon = Icons.Outlined.VpnKey)
                },
                textField = { value, onValueChange, _ ->
                  TextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Enter SubSource API key") },
                    singleLine = true
                  )
                }
              )

              PreferenceDivider()

              // Provider Tag - now keyless
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Subtitle Search provided by",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "opensubtitles-v3.strem.io",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                      val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://opensubtitles-v3.strem.io"))
                      context.startActivity(intent)
                    }
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Metadata via",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "v3-cinemeta.strem.io",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                      val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://v3-cinemeta.strem.io"))
                      context.startActivity(intent)
                    }
                  )
                }
                Text(
                  text = "Keyless • No API key required",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Additional source",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    text = "subsource.net",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                      val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://subsource.net"))
                      context.startActivity(intent)
                    }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun MultiChoicePreference(
  title: @Composable () -> Unit,
  summary: @Composable () -> Unit,
  values: Map<String, String>,
  selectedValues: Set<String>,
  onValuesChange: (Set<String>) -> Unit,
  hasAllOption: Boolean = false,
  icon: @Composable (() -> Unit)? = null,
) {
  var showDialog by remember { mutableStateOf(false) }

  Preference(
    title = title,
    summary = summary,
    onClick = { showDialog = true },
    icon = icon,
  )

  if (showDialog) {
    AlertDialog(
      onDismissRequest = { showDialog = false },
      containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
      title = title,
      text = {
        LazyColumn {
          items(values.toList().size) { index ->
            val entry = values.toList()[index]
            val key = entry.first
            val checked = if (hasAllOption && (selectedValues.isEmpty() || selectedValues.contains("all"))) {
              key == "all"
            } else {
              selectedValues.contains(key)
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  val newSet = selectedValues.toMutableSet()
                  if (hasAllOption) {
                    if (key == "all") {
                      newSet.clear()
                      newSet.add("all")
                    } else {
                      newSet.remove("all")
                      if (checked) newSet.remove(key) else newSet.add(key)
                      if (newSet.isEmpty()) newSet.add("all")
                    }
                  } else {
                    if (checked) newSet.remove(key) else newSet.add(key)
                  }
                  onValuesChange(newSet)
                }
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Checkbox(
                checked = checked,
                onCheckedChange = null
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = entry.second)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showDialog = false }) {
          Text(stringResource(android.R.string.ok))
        }
      }
    )
  }
}

private val explainTranslationLanguages = listOf(
  "",
  "en",
  "hi",
  "es",
  "fr",
  "de",
  "pt",
  "ru",
  "ar",
  "bn",
  "ta",
  "te",
  "mr",
  "id",
  "tr",
  "it",
)

@Composable
private fun explainLanguageDisplayName(code: String): String {
  if (code.isBlank()) return stringResource(R.string.pref_explain_translation_lang_system)
  return java.util.Locale(code).displayLanguage.replaceFirstChar { it.uppercase() }
}
