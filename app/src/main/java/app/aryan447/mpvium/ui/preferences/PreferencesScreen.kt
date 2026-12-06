package app.aryan447.mpvium.ui.preferences

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.outlined.ViewQuilt
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.rememberTvTextFieldState
import app.aryan447.mpvium.ui.utils.tvTextFieldControl
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import app.aryan447.mpvium.R
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassCardColors
import app.aryan447.mpvium.ui.theme.glassRimStroke
import app.aryan447.mpvium.ui.theme.glassSheen
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.utils.LocalBackStack
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import java.util.Locale

private data class AppLanguageOption(
  val tag: String,
  val nativeName: String,
)

private val APP_LANGUAGE_OPTIONS = listOf(
  AppLanguageOption("", ""),
  AppLanguageOption("en", "English"),
  AppLanguageOption("es", "Español"),
  AppLanguageOption("fr", "Français"),
  AppLanguageOption("de", "Deutsch"),
  AppLanguageOption("pt-BR", "Português (Brasil)"),
  AppLanguageOption("it", "Italiano"),
  AppLanguageOption("ru", "Русский"),
  AppLanguageOption("uk", "Українська"),
  AppLanguageOption("pl", "Polski"),
  AppLanguageOption("tr", "Türkçe"),
  AppLanguageOption("ar", "العربية"),
  AppLanguageOption("hi", "हिन्दी"),
  AppLanguageOption("id", "Bahasa Indonesia"),
  AppLanguageOption("vi", "Tiếng Việt"),
  AppLanguageOption("zh-CN", "简体中文"),
  AppLanguageOption("zh-TW", "繁體中文"),
  AppLanguageOption("ja", "日本語"),
  AppLanguageOption("ko", "한국어"),
)

private fun currentAppLanguageTag(): String {
  val locales = AppCompatDelegate.getApplicationLocales()
  if (locales.isEmpty) return ""
  val locale = locales[0] ?: return ""
  val lang = when (locale.language) {
    "in" -> "id"
    else -> locale.language
  }
  val full = if (locale.country.isNotBlank()) "$lang-${locale.country}" else lang
  return APP_LANGUAGE_OPTIONS.firstOrNull { it.tag.equals(full, ignoreCase = true) }?.tag
    ?: APP_LANGUAGE_OPTIONS.firstOrNull { it.tag.equals(lang, ignoreCase = true) }?.tag
    ?: APP_LANGUAGE_OPTIONS.firstOrNull { it.tag.startsWith("$lang-", ignoreCase = true) }?.tag
    ?: ""
}

private data class DashboardEntry(
  val icon: ImageVector,
  @StringRes val titleRes: Int,
  @StringRes val summaryRes: Int,
  val screen: Screen,
  val container: @Composable () -> Color,
  val content: @Composable () -> Color,
)

private data class DashboardSection(
  @StringRes val titleRes: Int,
  val entries: List<DashboardEntry>,
  val isSystemSection: Boolean = false,
)

@Serializable
object PreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var showLanguageSheet by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
      if (SettingsHighlight.consume(PreferencesScreen) == "app.language") {
        query = ""
        showLanguageSheet = true
      }
    }

    val results by remember(query) {
      derivedStateOf {
        SearchablePreferences.search(query) { resId -> context.getString(resId) }
      }
    }
    val isSearching = query.isNotBlank()

    val sections = rememberDashboardSections()
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior =
      TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = topAppBarState)
    val searchEnterEffects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val searchExitEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val searchEnterSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()

    Scaffold(
      topBar = {
        SettingsFlexibleTopBar(
          title = stringResource(R.string.pref_preferences),
          subtitle = stringResource(R.string.pref_preferences_subtitle),
          scrollBehavior = scrollBehavior,
        )
      },
    ) { padding ->
      ProvidePreferenceLocals {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier = Modifier
              .fillMaxHeight()
              .widthIn(max = 1100.dp)
              .fillMaxWidth(),
          ) {
            DashboardSearchField(
              query = query,
              onQueryChange = { query = it },
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

          AnimatedContent(
            targetState = isSearching,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
              (
                fadeIn(animationSpec = searchEnterEffects) +
                  slideInVertically(
                    animationSpec = searchEnterSpatial,
                    initialOffsetY = { it / 16 },
                  )
              ).togetherWith(
                fadeOut(animationSpec = searchExitEffects),
              )
            },
            label = "settingsSearchMode",
          ) { searching ->
            if (searching) {
              DashboardSearchResults(
                query = query,
                results = results,
                onOpen = { openSearchResult(backstack, it) },
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              val activeLanguageTag = currentAppLanguageTag()
              val activeLanguageLabel = if (activeLanguageTag.isEmpty()) {
                stringResource(R.string.pref_language_system)
              } else {
                APP_LANGUAGE_OPTIONS.firstOrNull { it.tag == activeLanguageTag }?.nativeName
                  ?: stringResource(R.string.pref_language_system)
              }

              LazyColumn(
                modifier = Modifier.fillMaxSize(),
              ) {
                sections.forEach { section ->
                  item {
                    PreferenceSectionHeader(
                      title = stringResource(section.titleRes),
                      count = section.entries.size,
                    )
                  }
                  item {
                    DashboardGrid(
                      entries = section.entries,
                      onOpen = { backstack.add(it.screen) },
                      modifier = Modifier.padding(horizontal = 16.dp),
                    )
                  }
                  if (section.isSystemSection) {
                    item {
                      Spacer(modifier = Modifier.height(6.dp))
                      PreferenceCard {
                        SettingsPreferenceRow(
                          title = stringResource(R.string.pref_language_title),
                          summary = activeLanguageLabel,
                          icon = Icons.Outlined.Language,
                          container = MaterialTheme.colorScheme.primaryContainer,
                          content = MaterialTheme.colorScheme.onPrimaryContainer,
                          onClick = { showLanguageSheet = true },
                        )
                      }
                    }
                  }
                }

                item {
                  Spacer(modifier = Modifier.height(20.dp))
                }
              }
            }
          }
          }
        }
      }
    }

    if (showLanguageSheet) {
      LanguagePickerSheet(
        selectedTag = currentAppLanguageTag(),
        onSelect = { tag ->
          val locales = if (tag.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
          } else {
            LocaleListCompat.forLanguageTags(tag)
          }
          AppCompatDelegate.setApplicationLocales(locales)
        },
        onDismiss = { showLanguageSheet = false },
      )
    }
  }
}

@Composable
private fun rememberDashboardSections(isTv: Boolean = LocalIsTv.current): List<DashboardSection> {
  val scheme = MaterialTheme.colorScheme
  return remember(scheme, isTv) {
    listOf(
      DashboardSection(
        titleRes = R.string.pref_section_personalize,
        entries = listOf(
          DashboardEntry(
            icon = Icons.Outlined.Palette,
            titleRes = R.string.pref_appearance_title,
            summaryRes = R.string.pref_appearance_summary,
            screen = AppearancePreferencesScreen,
            container = { scheme.primaryContainer },
            content = { scheme.onPrimaryContainer },
          ),
          DashboardEntry(
            icon = Icons.AutoMirrored.Outlined.ViewQuilt,
            titleRes = R.string.pref_layout_title,
            summaryRes = R.string.pref_layout_summary,
            screen = PlayerControlsPreferencesScreen,
            container = { scheme.secondaryContainer },
            content = { scheme.onSecondaryContainer },
          ),
        ),
      ),
      DashboardSection(
        titleRes = R.string.pref_section_playback,
        entries = buildList {
          add(
            DashboardEntry(
              icon = Icons.Outlined.PlayCircle,
              titleRes = R.string.pref_player,
              summaryRes = R.string.pref_player_summary,
              screen = PlayerPreferencesScreen,
              container = { scheme.tertiaryContainer },
              content = { scheme.onTertiaryContainer },
            ),
          )
          if (!isTv) {
            add(
              DashboardEntry(
                icon = Icons.Outlined.Gesture,
                titleRes = R.string.pref_gesture,
                summaryRes = R.string.pref_gesture_summary,
                screen = GesturePreferencesScreen,
                container = { scheme.primaryContainer },
                content = { scheme.onPrimaryContainer },
              ),
            )
          }
        },
      ),
      DashboardSection(
        titleRes = R.string.pref_section_library_media,
        entries = listOf(
          DashboardEntry(
            icon = Icons.Outlined.Folder,
            titleRes = R.string.pref_folders_title,
            summaryRes = R.string.pref_folders_summary,
            screen = FoldersPreferencesScreen,
            container = { scheme.secondaryContainer },
            content = { scheme.onSecondaryContainer },
          ),
          DashboardEntry(
            icon = Icons.Outlined.Memory,
            titleRes = R.string.pref_decoder,
            summaryRes = R.string.pref_decoder_summary,
            screen = DecoderPreferencesScreen,
            container = { scheme.tertiaryContainer },
            content = { scheme.onTertiaryContainer },
          ),
          DashboardEntry(
            icon = Icons.Outlined.Subtitles,
            titleRes = R.string.pref_subtitles,
            summaryRes = R.string.pref_subtitles_summary,
            screen = SubtitlesPreferencesScreen,
            container = { scheme.primaryContainer },
            content = { scheme.onPrimaryContainer },
          ),
          DashboardEntry(
            icon = Icons.Outlined.Audiotrack,
            titleRes = R.string.pref_audio,
            summaryRes = R.string.pref_audio_summary,
            screen = AudioPreferencesScreen,
            container = { scheme.secondaryContainer },
            content = { scheme.onSecondaryContainer },
          ),
          DashboardEntry(
            icon = Icons.Outlined.CastConnected,
            titleRes = R.string.pref_companion_title,
            summaryRes = R.string.pref_companion_summary,
            screen = CompanionPreferencesScreen,
            container = { scheme.tertiaryContainer },
            content = { scheme.onTertiaryContainer },
          ),
        ),
      ),
      DashboardSection(
        titleRes = R.string.pref_section_system,
        isSystemSection = true,
        entries = listOf(
          DashboardEntry(
            icon = Icons.Outlined.Code,
            titleRes = R.string.pref_advanced,
            summaryRes = R.string.pref_advanced_summary,
            screen = AdvancedPreferencesScreen,
            container = { scheme.tertiaryContainer },
            content = { scheme.onTertiaryContainer },
          ),
          DashboardEntry(
            icon = Icons.Outlined.Info,
            titleRes = R.string.pref_about_title,
            summaryRes = R.string.pref_about_summary,
            screen = AboutScreen,
            container = { scheme.surfaceContainerHighest },
            content = { scheme.onSurface },
          ),
        ),
      ),
    )
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DashboardSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var focused by remember { mutableStateOf(false) }
  val scheme = MaterialTheme.colorScheme
  val active = focused || query.isNotEmpty()
  val borderColor by animateColorAsState(
    targetValue = if (active) scheme.primary else scheme.outlineVariant.copy(alpha = 0.5f),
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "searchBorder",
  )
  val leadingIconColor by animateColorAsState(
    targetValue = if (active) scheme.primary else scheme.onSurfaceVariant,
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "searchLeadingIcon",
  )
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  TextField(
    value = query,
    onValueChange = onQueryChange,
    readOnly = tvState.readOnly,
    modifier = modifier
      .fillMaxWidth()
      .onFocusChanged { focused = it.isFocused }
      .tvTextFieldControl(tvState)
      .border(
        width = 1.5.dp,
        color = borderColor,
        shape = RoundedCornerShape(28.dp),
      ),
    placeholder = {
      Text(
        text = stringResource(R.string.settings_search_hint),
        color = scheme.onSurfaceVariant,
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = null,
        tint = leadingIconColor,
      )
    },
    trailingIcon = {
      AnimatedVisibility(
        visible = query.isNotEmpty(),
        enter = fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
          scaleIn(
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            initialScale = 0.7f,
          ),
        exit = fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) +
          scaleOut(
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            targetScale = 0.7f,
          ),
      ) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(
            imageVector = Icons.Outlined.Clear,
            contentDescription = "Clear search",
            tint = scheme.onSurfaceVariant,
          )
        }
      }
    },
    singleLine = true,
    shape = RoundedCornerShape(28.dp),
    colors = TextFieldDefaults.colors(
      focusedContainerColor = scheme.surfaceContainerHighest,
      unfocusedContainerColor = scheme.surfaceContainerHigh,
      disabledContainerColor = scheme.surfaceContainerHigh,
      focusedIndicatorColor = Color.Transparent,
      unfocusedIndicatorColor = Color.Transparent,
      disabledIndicatorColor = Color.Transparent,
    ),
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
  )
}

@Composable
private fun DashboardGrid(
  entries: List<DashboardEntry>,
  onOpen: (DashboardEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val columns = if (maxWidth > 600.dp) 3 else 2
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      entries.chunked(columns).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          row.forEach { entry ->
            DashboardTile(
              entry = entry,
              onClick = { onOpen(entry) },
              modifier = Modifier.weight(1f),
            )
          }
          // Balance an incomplete last row so tiles keep equal width.
          repeat(columns - row.size) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

/**
 * Premium tile: hairline border, gradient icon medallion, chevron
 * affordance, and expressive press feedback: the tile and its medallion
 * morph their corner shapes while the surface springs inward.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DashboardTile(
  entry: DashboardEntry,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  val isGlass = LocalGlass.current
  val dark = androidx.compose.foundation.isSystemInDarkTheme()
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val isFocused by interaction.collectIsFocusedAsState()
  val scale by animateFloatAsState(
    targetValue = when {
      pressed -> 0.965f
      isFocused -> 1.05f
      else -> 1f
    },
    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    label = "tilePress",
  )
  val tileCorner by animateDpAsState(
    targetValue = if (pressed || isFocused) SettingsTilePressedCorner else SettingsTileCorner,
    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    label = "tileCorner",
  )
  val iconCorner by animateDpAsState(
    targetValue = if (pressed || isFocused) 52.dp / 2 else SettingsIconBoxCorner,
    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    label = "tileIconCorner",
  )
  val tileShape = RoundedCornerShape(tileCorner)
  Card(
    modifier = modifier
      .heightIn(min = 168.dp)
      .graphicsLayer(scaleX = scale, scaleY = scale)
      .glassSheen(tileShape, isGlass)
      .clip(tileShape)
      .clickable(
        interactionSource = interaction,
        indication = null,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        },
      ),
    shape = tileShape,
    colors = if (isGlass) {
      glassCardColors()
    } else {
      CardDefaults.cardColors(
        containerColor = if (isFocused) scheme.surfaceContainerHighest else scheme.surfaceContainer,
      )
    },
    border = when {
      isFocused -> BorderStroke(2.5.dp, scheme.primary)
      isGlass -> glassRimStroke(dark)
      else -> BorderStroke(
        1.dp,
        scheme.outlineVariant.copy(alpha = 0.45f),
      )
    },
    elevation = CardDefaults.cardElevation(defaultElevation = if (isFocused) 8.dp else 0.dp),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
    ) {
      Row(verticalAlignment = Alignment.Top) {
        PreferenceIconBox(
          icon = entry.icon,
          container = entry.container(),
          content = entry.content(),
          boxSize = 52.dp,
          iconSize = 28.dp,
          shape = RoundedCornerShape(iconCorner),
        )
        Spacer(modifier = Modifier.weight(1f))
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (isFocused) scheme.primary else scheme.surfaceContainerHighest),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = if (isFocused) scheme.onPrimary else scheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(entry.titleRes),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = stringResource(entry.summaryRes),
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        maxLines = 2,
        minLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DashboardSearchResults(
  query: String,
  results: List<SearchablePreference>,
  onOpen: (SearchablePreference) -> Unit,
  modifier: Modifier = Modifier,
) {
  val enterEffects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
  val exitEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
  val enterSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
  val exitSpatial = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()

  Crossfade(
    targetState = results.isEmpty(),
    modifier = modifier,
    animationSpec = enterEffects,
    label = "searchResultsState",
  ) { isEmpty ->
    if (isEmpty) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier
              .size(88.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              modifier = Modifier.size(36.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = stringResource(R.string.settings_search_no_results),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "“$query”",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    } else {
      LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
          AnimatedContent(
            targetState = results.size,
            transitionSpec = {
              (
                fadeIn(animationSpec = enterEffects) +
                  slideInVertically(
                    animationSpec = enterSpatial,
                    initialOffsetY = { it / 2 },
                  )
              ).togetherWith(
                fadeOut(animationSpec = exitEffects) +
                  slideOutVertically(
                    animationSpec = exitSpatial,
                    targetOffsetY = { -it / 2 },
                  ),
              )
            },
            label = "searchResultCount",
          ) { count ->
            Text(
              text = "$count result${if (count == 1) "" else "s"}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
          }
        }
        items(
          items = results,
          key = { it.key },
        ) { preference ->
          SettingsSearchResultRow(
            preference = preference,
            onClick = { onOpen(preference) },
            modifier = Modifier.animateItem(
              fadeInSpec = enterEffects,
              placementSpec = enterSpatial,
              fadeOutSpec = exitEffects,
            ),
          )
        }
        item {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LanguagePickerSheet(
  selectedTag: String,
  onSelect: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  val systemDefaultLabel = stringResource(R.string.pref_language_system)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = { BottomSheetDefaults.DragHandle() },
    containerColor = glassSheetContainerColor(scheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
        .verticalScroll(rememberScrollState()),
    ) {
      ProvideTextStyle(
        value = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
      ) {
        Text(
          text = stringResource(R.string.pref_language_title),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        )
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(SettingsCardShape)
          .background(scheme.surfaceContainerHigh)
          .selectableGroup(),
      ) {
        APP_LANGUAGE_OPTIONS.forEachIndexed { index, option ->
          val selected = option.tag == selectedTag
          val containerColor by animateColorAsState(
            targetValue = if (selected) scheme.secondaryContainer else Color.Transparent,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "languageRowContainer",
          )
          val contentColor by animateColorAsState(
            targetValue = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "languageRowContent",
          )
          val label = if (option.tag.isEmpty()) systemDefaultLabel else option.nativeName

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(containerColor)
              .selectable(
                selected = selected,
                onClick = {
                  if (!selected) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(option.tag)
                  }
                  scope.launch {
                    sheetState.hide()
                    onDismiss()
                  }
                },
                role = Role.RadioButton,
              )
              .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
              color = contentColor,
              modifier = Modifier.weight(1f),
            )
            if (selected) {
              Spacer(modifier = Modifier.width(12.dp))
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
              )
            }
          }

          if (index < APP_LANGUAGE_OPTIONS.lastIndex) {
            HorizontalDivider(
              modifier = Modifier.padding(start = 20.dp),
              thickness = 0.75.dp,
              color = scheme.outlineVariant.copy(alpha = 0.45f),
            )
          }
        }
      }
    }
  }
}
