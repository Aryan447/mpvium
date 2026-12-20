package app.aryan447.mpvium.ui.preferences

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.player.ControlsHideDelay
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.GesturePreferences
import app.aryan447.mpvium.preferences.PlayerButton
import app.aryan447.mpvium.preferences.PlayerLayout
import app.aryan447.mpvium.presentation.components.ExpressiveChoiceRow
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.SeekbarStyle
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.player.ThumbArcAction
import app.aryan447.mpvium.ui.player.ThumbArcCorner
import app.aryan447.mpvium.ui.preferences.components.PlayerButtonChip
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SliderPreference
import org.koin.compose.koinInject
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalLocale

// Enum to identify which region we are editing
@Serializable
enum class ControlRegion {
  TOP_RIGHT,
  BOTTOM_RIGHT,
  BOTTOM_LEFT,
  PORTRAIT_BOTTOM,
  MODERN_ACTIONS,
  ZEN_ACTIONS,
  MODERN_TOP_LEFT,
}

@Serializable
object PlayerControlsPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val isTv = LocalIsTv.current
    val appearancePrefs = koinInject<AppearancePreferences>()
    val playerPrefs = koinInject<PlayerPreferences>()

    val playerLayout by appearancePrefs.playerLayout.collectAsState()

    // Get the current state for all four regions
    val topRState by appearancePrefs.topRightControls.collectAsState()
    val bottomRState by appearancePrefs.bottomRightControls.collectAsState()
    val bottomLState by appearancePrefs.bottomLeftControls.collectAsState()
    val portraitBottomState by appearancePrefs.portraitBottomControls.collectAsState()

    val topRightButtons = remember(topRState) {
      appearancePrefs.parseButtons(topRState, mutableSetOf())
    }

    val bottomRightButtons = remember(bottomRState) {
      appearancePrefs.parseButtons(bottomRState, mutableSetOf())
    }

    val bottomLeftButtons = remember(bottomLState) {
      appearancePrefs.parseButtons(bottomLState, mutableSetOf())
    }

    val portraitBottomButtons = remember(portraitBottomState) {
      appearancePrefs.parseButtons(portraitBottomState, mutableSetOf())
    }

    val modernActionState by appearancePrefs.modernActionControls.collectAsState()
    val modernActionButtons = remember(modernActionState) {
      appearancePrefs.parseButtons(modernActionState, mutableSetOf())
    }

    val zenActionState by appearancePrefs.zenActionControls.collectAsState()
    val zenActionButtons = remember(zenActionState) {
      appearancePrefs.parseButtons(zenActionState, mutableSetOf())
    }

    val zenSecondaryState by appearancePrefs.zenSecondaryActionControls.collectAsState()
    val zenSecondaryMap = remember(zenSecondaryState) {
      appearancePrefs.parseSecondaryButtons(zenSecondaryState)
    }
    val zenAlternateTrigger by appearancePrefs.zenAlternateActionTrigger.collectAsState()
    var editingZenSecondaryFor by remember { mutableStateOf<app.aryan447.mpvium.preferences.PlayerButton?>(null) }

    val modernTopLeftState by appearancePrefs.modernTopLeftControls.collectAsState()
    val modernTopLeftButtons = remember(modernTopLeftState) {
      appearancePrefs.parseButtons(modernTopLeftState, mutableSetOf())
    }
    val listState = rememberLazyListState()
    val highlightState = rememberSettingsHighlightState(
      screen = PlayerControlsPreferencesScreen,
      listState = listState,
      keyToIndex = mapOf(
        "player.controls.player_layout" to 1,
        "player.controls.layout" to 3,
        "player.controls.top_right" to 3,
        "player.controls.bottom_right" to 3,
        "player.controls.bottom_left" to 3,
        "player.controls.portrait_bottom" to 5,
        "player.controls.colors" to if (isTv) 9 else 13,
        "player.controls.buttons_background" to if (isTv) 9 else 13,
        "player.controls.hide_buttons_background" to if (isTv) 9 else 13,
        "player.controls.hide_control_time" to if (isTv) 9 else 13,
        "player.behavior.hide_controls" to if (isTv) 11 else 15,
        "player.controls.thumb_arc" to 15,
      ),
    )

    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(id = R.string.pref_layout_title))
      },
    ) { padding ->
      ProvidePreferenceLocals {
        LazyColumn(
          state = listState,
          modifier =
            Modifier
              .fillMaxSize()
              .padding(padding),
        ) {
          // Player Layout Style Section
          item {
            PreferenceSectionHeader(
              title = stringResource(id = R.string.pref_player_layout_style_title),
              count = PlayerLayout.entries.size,
            )
          }

          item {
            val layoutLabels = mapOf(
              PlayerLayout.MODERN to stringResource(R.string.pref_player_layout_modern),
              PlayerLayout.ZEN to stringResource(R.string.pref_player_layout_zen),
              PlayerLayout.CLASSIC to stringResource(R.string.pref_player_layout_classic),
            )
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "player.controls.player_layout",
                isCard = true,
              ),
            ) {
              ExpressiveChoiceRow(
                options = PlayerLayout.entries,
                selected = playerLayout,
                labelOf = { layoutLabels.getValue(it) },
                onSelect = { selectedLayout ->
                  appearancePrefs.playerLayout.set(selectedLayout)
                },
                equalWidth = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(MaterialTheme.spacing.medium),
              )
            }
          }

          // Landscape Controls Section
          val isModernLayout = playerLayout == PlayerLayout.MODERN
          val isZenLayout = playerLayout == PlayerLayout.ZEN
          item {
            PreferenceSectionHeader(
              title = when {
                isModernLayout -> "Landscape Controls (Modern)"
                isZenLayout -> "Landscape Controls (Zen)"
                else -> "Landscape Controls"
              },
              count = when {
                isModernLayout -> 2
                isZenLayout -> 2
                else -> 3
              },
            )
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "player.controls.layout",
                isCard = true,
              ),
            ) {
              if (isModernLayout || isZenLayout) {
                if (isModernLayout) {
                  PreferenceCategoryWithEditButton(
                    title = "Top Left Shortcuts",
                    onClick = {
                      backstack.add(ControlLayoutEditorScreen(ControlRegion.MODERN_TOP_LEFT))
                    },
                  )
                  PreferenceIconSummary(buttons = modernTopLeftButtons)

                  PreferenceDivider()
                }

                PreferenceCategoryWithEditButton(
                  title = "Action Shortcuts (Bottom Right)",
                  onClick = {
                    backstack.add(
                      ControlLayoutEditorScreen(
                        if (isZenLayout) ControlRegion.ZEN_ACTIONS else ControlRegion.MODERN_ACTIONS,
                      ),
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.bottom_right"),
                )
                PreferenceIconSummary(buttons = if (isZenLayout) zenActionButtons else modernActionButtons)

                if (isZenLayout && zenActionButtons.isNotEmpty()) {
                  PreferenceDivider()
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "Alternate Actions",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = "Switch a button in the bottom-right pill between its primary and alternate action",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val triggerLabels = mapOf(
                      app.aryan447.mpvium.preferences.ZenAlternateActionTrigger.SWIPE to "Swipe",
                      app.aryan447.mpvium.preferences.ZenAlternateActionTrigger.LONG_PRESS to "Long Press",
                      app.aryan447.mpvium.preferences.ZenAlternateActionTrigger.BOTH to "Both",
                    )
                    ExpressiveChoiceRow(
                      options = app.aryan447.mpvium.preferences.ZenAlternateActionTrigger.entries,
                      selected = zenAlternateTrigger,
                      labelOf = { triggerLabels.getValue(it) },
                      onSelect = { appearancePrefs.zenAlternateActionTrigger.set(it) },
                      equalWidth = true,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    zenActionButtons.forEach { primary ->
                      val alternate = zenSecondaryMap[primary]
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .clip(SettingsTileShape)
                          .clickable { editingZenSecondaryFor = primary }
                          .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                          Icon(
                            imageVector = primary.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary,
                          )
                          Text(
                            text = app.aryan447.mpvium.preferences.getPlayerButtonLabel(primary),
                            style = MaterialTheme.typography.bodyMedium,
                          )
                        }
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          if (alternate != null) {
                            Icon(
                              imageVector = alternate.icon,
                              contentDescription = null,
                              modifier = Modifier.size(18.dp),
                              tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                          }
                          Text(
                            text = alternate?.let { app.aryan447.mpvium.preferences.getPlayerButtonLabel(it) } ?: "None",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }
                  }
                }
              } else {
                PreferenceCategoryWithEditButton(
                  title = stringResource(id = R.string.pref_layout_top_right_controls),
                  onClick = {
                    backstack.add(ControlLayoutEditorScreen(ControlRegion.TOP_RIGHT))
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.top_right"),
                )
                PreferenceIconSummary(buttons = topRightButtons)

                PreferenceDivider()

                PreferenceCategoryWithEditButton(
                  title = stringResource(id = R.string.pref_layout_bottom_right_controls),
                  onClick = {
                    backstack.add(ControlLayoutEditorScreen(ControlRegion.BOTTOM_RIGHT))
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.bottom_right"),
                )
                PreferenceIconSummary(buttons = bottomRightButtons)

                PreferenceDivider()

                PreferenceCategoryWithEditButton(
                  title = stringResource(id = R.string.pref_layout_bottom_left_controls),
                  onClick = {
                    backstack.add(ControlLayoutEditorScreen(ControlRegion.BOTTOM_LEFT))
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.bottom_left"),
                )
                PreferenceIconSummary(buttons = bottomLeftButtons)
              }
            }
          }

          if (!isTv) {
            // Portrait Controls Section
            item {
              PreferenceSectionHeader(title = "Portrait Controls", count = 1)
            }

            item {
              PreferenceCard {
                PreferenceCategoryWithEditButton(
                  title = stringResource(id = R.string.pref_layout_portrait_bottom_controls),
                  onClick = {
                    backstack.add(ControlLayoutEditorScreen(ControlRegion.PORTRAIT_BOTTOM))
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.portrait_bottom"),
                )
                PreferenceIconSummary(buttons = portraitBottomButtons)
              }
            }
          }

          // Seekbar Section
          item {
            PreferenceSectionHeader(
              title = when {
                isModernLayout -> "Seekbar Style (Modern)"
                isZenLayout -> "Seekbar Style (Zen)"
                else -> "Seekbar Style"
              },
              count = SeekbarStyle.entries.size,
            )
          }

          item {
            val seekbarStyle by when {
              isModernLayout -> appearancePrefs.modernSeekbarStyle.collectAsState()
              isZenLayout -> appearancePrefs.zenSeekbarStyle.collectAsState()
              else -> appearancePrefs.seekbarStyle.collectAsState()
            }
            SliderStylePicker(
              selected = seekbarStyle,
              onSelect = {
                when {
                  isModernLayout -> appearancePrefs.modernSeekbarStyle.set(it)
                  isZenLayout -> appearancePrefs.zenSeekbarStyle.set(it)
                  else -> appearancePrefs.seekbarStyle.set(it)
                }
              },
            )
          }

          // Volume Slider Style Section
          item {
            PreferenceSectionHeader(title = "Volume Slider Style", count = SeekbarStyle.entries.size)
          }

          item {
            val volumeSliderStyle by appearancePrefs.volumeSliderStyle.collectAsState()
            SliderStylePicker(
              selected = volumeSliderStyle,
              onSelect = { appearancePrefs.volumeSliderStyle.set(it) },
              isVertical = true,
            )
          }

          if (!isTv) {
            // Brightness Slider Style Section
            item {
              PreferenceSectionHeader(title = "Brightness Slider Style", count = SeekbarStyle.entries.size)
            }

            item {
              val brightnessSliderStyle by appearancePrefs.brightnessSliderStyle.collectAsState()
              SliderStylePicker(
                selected = brightnessSliderStyle,
                onSelect = { appearancePrefs.brightnessSliderStyle.set(it) },
                isVertical = true,
              )
            }
          }

          // Appearance Section
          item {
            PreferenceSectionHeader(title = "Appearance", count = 3)
          }

          item {
            val playerFullColors by appearancePrefs.playerFullColors.collectAsState()
            val playerButtonsBackground by appearancePrefs.playerButtonsBackground.collectAsState()
            val playerUiBackgroundStyle by appearancePrefs.playerUiBackgroundStyle.collectAsState()

            PreferenceCard {
              HapticSwitchPreference(
                value = playerFullColors,
                onValueChange = { appearancePrefs.playerFullColors.set(it) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Palette) },
                title = {
                  Text(
                    text = stringResource(id = R.string.pref_player_colors_title),
                  )
                },
                summary = {
                  Text(
                    text = stringResource(
                      id = if (playerFullColors) {
                        R.string.pref_player_colors_summary_on
                      } else {
                        R.string.pref_player_colors_summary_off
                      },
                    ),
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.colors"),
              )

              PreferenceDivider()

              HapticSwitchPreference(
                value = playerButtonsBackground,
                onValueChange = { appearancePrefs.playerButtonsBackground.set(it) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Layers) },
                title = {
                  Text(
                    text = stringResource(id = R.string.pref_appearance_player_buttons_background_title),
                  )
                },
                summary = {
                  Text(
                    text = stringResource(id = R.string.pref_appearance_player_buttons_background_summary),
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.buttons_background"),
              )
              PreferenceDivider()

              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 12.dp)
                  .settingsHighlightTarget(highlightState, "player.controls.ui_background"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  PreferenceRowIcon(icon = Icons.Outlined.Layers)
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = stringResource(id = R.string.pref_appearance_player_ui_background_title),
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                      text = stringResource(id = R.string.pref_appearance_player_ui_background_summary),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                val bgLabels = mapOf(
                  app.aryan447.mpvium.preferences.PlayerUiBackgroundStyle.SOLID to
                    stringResource(id = R.string.pref_appearance_player_ui_background_solid),
                  app.aryan447.mpvium.preferences.PlayerUiBackgroundStyle.PROGRESSIVE_BLUR to
                    stringResource(id = R.string.pref_appearance_player_ui_background_blur),
                  app.aryan447.mpvium.preferences.PlayerUiBackgroundStyle.NONE to
                    stringResource(id = R.string.pref_appearance_player_ui_background_none),
                )
                ExpressiveChoiceRow(
                  options = app.aryan447.mpvium.preferences.PlayerUiBackgroundStyle.entries,
                  selected = playerUiBackgroundStyle,
                  labelOf = { bgLabels.getValue(it) },
                  onSelect = { selected ->
                    appearancePrefs.playerUiBackgroundStyle.set(selected)
                    appearancePrefs.playerUiBackground.set(
                      selected != app.aryan447.mpvium.preferences.PlayerUiBackgroundStyle.NONE,
                    )
                  },
                  equalWidth = true,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }

            if (editingZenSecondaryFor != null) {
              val primaryButton = editingZenSecondaryFor!!
              val currentAlternate = zenSecondaryMap[primaryButton]
              AlertDialog(
                onDismissRequest = { editingZenSecondaryFor = null },
                containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
                title = {
                  Text(
                    text = "Alternate for ${app.aryan447.mpvium.preferences.getPlayerButtonLabel(primaryButton)}",
                  )
                },
                text = {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(340.dp)
                      .verticalScroll(rememberScrollState()),
                  ) {
                    val options = listOf<app.aryan447.mpvium.preferences.PlayerButton?>(null) +
                      app.aryan447.mpvium.preferences.allPlayerButtons.filter { it != primaryButton }
                    options.forEach { candidate ->
                      val isSelected = currentAlternate == candidate
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .clip(SettingsTileShape)
                          .clickable {
                            val nextMap = zenSecondaryMap.toMutableMap()
                            if (candidate == null) {
                              nextMap.remove(primaryButton)
                            } else {
                              nextMap[primaryButton] = candidate
                            }
                            appearancePrefs.zenSecondaryActionControls.set(
                              appearancePrefs.encodeSecondaryButtons(nextMap),
                            )
                            editingZenSecondaryFor = null
                          }
                          .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        RadioButton(
                          selected = isSelected,
                          onClick = null,
                        )
                        if (candidate != null) {
                          Icon(
                            imageVector = candidate.icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                          )
                        }
                        Text(
                          text = candidate?.let { app.aryan447.mpvium.preferences.getPlayerButtonLabel(it) } ?: "None",
                          style = MaterialTheme.typography.bodyMedium,
                        )
                      }
                    }
                  }
                },
                confirmButton = {
                  TextButton(onClick = { editingZenSecondaryFor = null }) {
                    Text(text = stringResource(R.string.generic_cancel))
                  }
                },
              )
            }
          }

          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_behavior_title), count = 1)
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                highlightState,
                "player.behavior.hide_controls",
                isCard = true,
              ),
            ) {
              val playerTimeToDisappear by playerPrefs.playerTimeToDisappear.collectAsState()

              fun Int.toSliderValue(defaultValue: Int): Int =
                if (this == ControlsHideDelay.DEFAULT) defaultValue
                else coerceIn(ControlsHideDelay.Constraints.RANGE)

              fun Int.fromSliderValue(defaultValue: Int): Int =
                if (this == defaultValue) ControlsHideDelay.DEFAULT else this

              val currentDefaultHideDelay = when {
                isTv -> ControlsHideDelay.Defaults.TV
                isModernLayout -> ControlsHideDelay.Defaults.MODERN
                else -> ControlsHideDelay.Defaults.CLASSIC
              }

              val currentHideDelay = playerTimeToDisappear.toSliderValue(currentDefaultHideDelay)
              var sliderValue by remember(currentHideDelay) {
                mutableFloatStateOf(currentHideDelay.toFloat())
              }

              val neverHideText = stringResource(id = R.string.pref_behavior_never_hide)
              val hideAfterFormat = stringResource(id = R.string.pref_behavior_hide_after)
              val hideAfterDefaultFormat = stringResource(id = R.string.pref_behavior_hide_after_default)

              SliderPreference(
                value = currentHideDelay.toFloat(),
                onValueChange = {
                  val value = it.roundToInt()
                  playerPrefs.playerTimeToDisappear.set(value.fromSliderValue(currentDefaultHideDelay))
                },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Timer) },
                title = { Text(text = stringResource(R.string.pref_player_display_hide_player_control_time)) },
                valueRange = ControlsHideDelay.Constraints.RANGE_F,
                valueSteps = (ControlsHideDelay.Constraints.MAX - ControlsHideDelay.Constraints.MIN) / 500 - 1,
                summary = {
                  val text = when (val currentMs = sliderValue.roundToInt()) {
                    ControlsHideDelay.NEVER -> neverHideText
                    currentDefaultHideDelay -> String.format(LocalLocale.current.platformLocale, hideAfterDefaultFormat, currentMs / 1000f)
                    else -> String.format(LocalLocale.current.platformLocale, hideAfterFormat, currentMs / 1000f)
                  }
                  Text(text)
                },
                onSliderValueChange = { draggingValue ->
                  sliderValue = draggingValue
                },
                sliderValue = sliderValue,
              )

              TextButton(
                enabled = sliderValue.roundToInt() != currentDefaultHideDelay,
                onClick = {
                  sliderValue = currentDefaultHideDelay.toFloat()
                  playerPrefs.playerTimeToDisappear.set(ControlsHideDelay.DEFAULT)
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 0.dp),
              ) {
                Text(text = stringResource(id = R.string.pref_layout_reset_default))
              }
            }
          }

          if (!isTv) {
            item {
              PreferenceSectionHeader(title = stringResource(R.string.pref_thumb_arc_section_title), count = 3)
            }

            item {
              val gesturePrefs = koinInject<GesturePreferences>()
              val thumbArcEnabled by gesturePrefs.thumbArcEnabled.collectAsState()
              val thumbArcCorner by gesturePrefs.thumbArcCorner.collectAsState()
              val thumbArcActionsRaw by gesturePrefs.thumbArcActions.collectAsState()
              val selectedActions = remember(thumbArcActionsRaw) { gesturePrefs.parsedThumbArcActions() }

              PreferenceCard(
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.thumb_arc", isCard = true),
              ) {
                HapticSwitchPreference(
                  value = thumbArcEnabled,
                  onValueChange = gesturePrefs.thumbArcEnabled::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.TouchApp) },
                  title = { Text(text = stringResource(R.string.pref_thumb_arc_title)) },
                  summary = {
                    Text(
                      text = stringResource(R.string.pref_thumb_arc_summary),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                )

                if (thumbArcEnabled) {
                  PreferenceDivider()

                  ExpressiveListPreference(
                    value = thumbArcCorner,
                    onValueChange = gesturePrefs.thumbArcCorner::set,
                    values = ThumbArcCorner.entries,
                    valueToText = { AnnotatedString(stringResource(it.titleRes)) },
                    icon = { PreferenceRowIcon(icon = Icons.Outlined.Edit) },
                    title = { Text(text = stringResource(R.string.pref_thumb_arc_corner_title)) },
                    summary = {
                      Text(
                        text = stringResource(thumbArcCorner.titleRes),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    },
                  )

                  PreferenceDivider()
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.small),
                  ) {
                    Text(
                      text = stringResource(R.string.pref_thumb_arc_actions_title),
                      style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                      text = stringResource(R.string.pref_thumb_arc_actions_summary),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
                      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
                    ) {
                      ThumbArcAction.entries.forEach { action ->
                        val isSelected = action in selectedActions
                        FilterChip(
                          selected = isSelected,
                          onClick = {
                            val updated = if (isSelected) {
                              if (selectedActions.size > 1) selectedActions - action else selectedActions
                            } else {
                              if (selectedActions.size < 5) selectedActions + action else selectedActions.drop(1) + action
                            }
                            gesturePrefs.thumbArcActions.set(updated.joinToString(",") { it.name })
                          },
                          label = { Text(stringResource(action.titleRes)) },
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
    }
  }

  /**
   * Custom composable for the category header with an Edit button.
   */
  @Composable
  private fun PreferenceCategoryWithEditButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
  ) {
    Row(
      modifier =
        modifier
          .fillMaxWidth()
          .clickable(onClick = onClick)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Box(
        modifier = Modifier
          .size(28.dp)
          .background(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            CircleShape,
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.Edit,
          contentDescription = "Edit $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }

  private fun sliderStyleHint(style: SeekbarStyle): String =
    when (style) {
      SeekbarStyle.Standard -> "Classic thin track"
      SeekbarStyle.Wavy -> "Playful squiggle"
      SeekbarStyle.Thick -> "Bold full-height bar"
      SeekbarStyle.Glow -> "Luminous gradient & bloom"
    }

  /**
   * Static miniature of the real player renderers at a fixed 60% progress.
   * Mirrors Seekbar.kt (StandardSeekbar/SquigglySeekbar) and
   * VerticalSliders.kt (Standard/Thick/WavyVerticalBar): same track widths,
   * thumb shapes, wave parameters and primary colors, frozen with no
   * animation or gesture handling. Horizontal for the seekbar, vertical
   * for volume/brightness which are vertical in the player.
   */
  @Composable
  private fun SliderStylePreview(style: SeekbarStyle, isVertical: Boolean = false) {
    if (isVertical) {
      Box(
        modifier = Modifier.size(width = 64.dp, height = 64.dp),
        contentAlignment = Alignment.Center,
      ) {
        VerticalMiniPreview(style = style)
      }
    } else {
      Box(
        modifier = Modifier.size(width = 64.dp, height = 28.dp),
        contentAlignment = Alignment.Center,
      ) {
        HorizontalMiniPreview(style = style)
      }
    }
  }

  @Composable
  private fun HorizontalMiniPreview(style: SeekbarStyle) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier = Modifier.size(width = 64.dp, height = 28.dp)) {
      val progress = 0.6f
      val totalWidth = size.width
      val progressPx = totalWidth * progress
      val centerY = size.height / 2f
      val played = scheme.primary
      val unplayed = scheme.primary.copy(alpha = 0.3f)
      // Wavy unplayed uses 77/255 like SquigglySeekbar.
      val wavyUnplayed = scheme.primary.copy(alpha = 77f / 255f)

      when (style) {
        SeekbarStyle.Standard -> {
          val trackHeight = 4.dp.toPx()
          val outerRadius = trackHeight / 2f
          val top = centerY - trackHeight / 2f
          fun hSegment(startX: Float, endX: Float, leftRound: Float, rightRound: Float, color: androidx.compose.ui.graphics.Color) {
            if (endX - startX < 0.5f) return
            val path = Path()
            path.addRoundRect(
              RoundRect(
                left = startX,
                top = top,
                right = endX,
                bottom = top + trackHeight,
                topLeftCornerRadius = CornerRadius(leftRound),
                bottomLeftCornerRadius = CornerRadius(leftRound),
                topRightCornerRadius = CornerRadius(rightRound),
                bottomRightCornerRadius = CornerRadius(rightRound),
              ),
            )
            drawPath(path, color)
          }
          // Standard: square inner corners, rounded outer ends.
          hSegment(0f, progressPx, outerRadius, 0f, played)
          hSegment(progressPx, totalWidth, 0f, outerRadius, unplayed)
          drawCircle(
            color = played,
            radius = 7.dp.toPx(),
            center = Offset(progressPx.coerceIn(0f, totalWidth), centerY),
          )
        }
        SeekbarStyle.Thick -> {
          val trackHeight = 16.dp.toPx()
          val outerRadius = trackHeight / 2f
          val gapHalf = 7.dp.toPx()
          val top = centerY - trackHeight / 2f
          fun hSegment(startX: Float, endX: Float, color: androidx.compose.ui.graphics.Color) {
            if (endX - startX < 0.5f) return
            val path = Path()
            path.addRoundRect(
              RoundRect(
                left = startX,
                top = top,
                right = endX,
                bottom = top + trackHeight,
                topLeftCornerRadius = CornerRadius(outerRadius),
                bottomLeftCornerRadius = CornerRadius(outerRadius),
                topRightCornerRadius = CornerRadius(outerRadius),
                bottomRightCornerRadius = CornerRadius(outerRadius),
              ),
            )
            drawPath(path, color)
          }
          // Thick: split track with a 14dp thumb gap, inner corners fully rounded.
          hSegment(0f, progressPx - gapHalf, played)
          hSegment(progressPx + gapHalf, totalWidth, unplayed)
          val thumbWidth = 6.dp.toPx()
          val thumbHeight = 16.dp.toPx()
          val thumbRadius = 3.dp.toPx()
          drawRoundRect(
            color = played,
            topLeft = Offset(progressPx - thumbWidth / 2f, centerY - thumbHeight / 2f),
            size = Size(thumbWidth, thumbHeight),
            cornerRadius = CornerRadius(thumbRadius),
          )
        }
        SeekbarStyle.Wavy -> {
          val strokeWidth = 5.dp.toPx()
          val waveLength = 80f
          val lineAmplitude = 6f
          val transitionPeriods = 1.5f
          val waveProgressPx = totalWidth * progress
          fun amplitudeAt(x: Float, sign: Float): Float {
            val length = transitionPeriods * waveLength
            val coeff = ((waveProgressPx + length / 2f - x) / length).coerceIn(0f, 1f)
            return sign * lineAmplitude * coeff
          }
          val path = Path()
          val waveStart = -waveLength / 2f
          path.moveTo(waveStart, centerY)
          var currentX = waveStart
          var waveSign = 1f
          var currentAmp = amplitudeAt(currentX, waveSign)
          val dist = waveLength / 2f
          while (currentX < totalWidth) {
            waveSign = -waveSign
            val nextX = currentX + dist
            val midX = currentX + dist / 2f
            val nextAmp = amplitudeAt(nextX, waveSign)
            path.cubicTo(midX, centerY + currentAmp, midX, centerY + nextAmp, nextX, centerY + nextAmp)
            currentAmp = nextAmp
            currentX = nextX
          }
          val waveStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round)
          val clipTop = lineAmplitude + strokeWidth
          clipRect(left = 0f, top = centerY - clipTop, right = progressPx, bottom = centerY + clipTop) {
            drawPath(path, played, style = waveStyle)
          }
          clipRect(left = progressPx, top = centerY - clipTop, right = totalWidth, bottom = centerY + clipTop) {
            drawPath(path, wavyUnplayed, style = waveStyle)
          }
          // Vertical bar thumb like SquigglySeekbar.
          val barHalfHeight = lineAmplitude + strokeWidth
          drawLine(
            color = played,
            start = Offset(progressPx, centerY - barHalfHeight),
            end = Offset(progressPx, centerY + barHalfHeight),
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
        SeekbarStyle.Glow -> {
          val trackHeight = 4.5.dp.toPx()
          val radius = CornerRadius(trackHeight / 2f)
          val top = centerY - trackHeight / 2f
          drawRoundRect(
            color = unplayed,
            topLeft = Offset(0f, top),
            size = Size(totalWidth, trackHeight),
            cornerRadius = radius,
          )
          // Subtle soft edge
          drawRoundRect(
            color = played.copy(alpha = 0.16f),
            topLeft = Offset(0f, centerY - (trackHeight + 4.dp.toPx()) / 2f),
            size = Size(progressPx, trackHeight + 4.dp.toPx()),
            cornerRadius = CornerRadius((trackHeight + 4.dp.toPx()) / 2f),
          )
          // Crisp gradient fill to luminous white tip
          val glowBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(
            0.0f to played,
            0.72f to androidx.compose.ui.graphics.lerp(played, androidx.compose.ui.graphics.Color.White, 0.12f),
            0.92f to androidx.compose.ui.graphics.lerp(played, androidx.compose.ui.graphics.Color.White, 0.72f),
            1.0f to androidx.compose.ui.graphics.Color.White,
            startX = 0f,
            endX = progressPx,
          )
          drawRoundRect(
            brush = glowBrush,
            topLeft = Offset(0f, top),
            size = Size(progressPx, trackHeight),
            cornerRadius = radius,
          )
        }
      }
    }
  }

  @Composable
  private fun VerticalMiniPreview(style: SeekbarStyle) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier = Modifier.size(width = 24.dp, height = 56.dp)) {
      val fraction = 0.6f
      val played = scheme.primary
      val unplayed = scheme.primary.copy(alpha = 0.3f)
      val wavyUnplayed = scheme.primary.copy(alpha = 77f / 255f)
      val centerX = size.width / 2f
      val levelY = (size.height * (1f - fraction)).coerceIn(0f, size.height)

      when (style) {
        SeekbarStyle.Standard -> {
          val trackWidth = 4.dp.toPx()
          drawRoundRect(
            color = unplayed,
            topLeft = Offset(centerX - trackWidth / 2f, 0f),
            size = Size(trackWidth, size.height),
            cornerRadius = CornerRadius(trackWidth / 2f),
          )
          val playedHeight = size.height - levelY
          if (playedHeight > 0.5f) {
            drawRoundRect(
              color = played,
              topLeft = Offset(centerX - trackWidth / 2f, levelY),
              size = Size(trackWidth, playedHeight),
              cornerRadius = CornerRadius(trackWidth / 2f),
            )
          }
          drawCircle(
            color = played,
            radius = 7.dp.toPx(),
            center = Offset(centerX, levelY.coerceIn(0f, size.height)),
          )
        }
        SeekbarStyle.Thick -> {
          val trackWidth = 16.dp.toPx()
          val thumbHeight = 6.dp.toPx()
          val gapHalf = 7.dp.toPx()
          val outerRadius = trackWidth / 2f
          val innerRadius = 3.dp.toPx()
          fun vSegment(topY: Float, bottomY: Float, color: androidx.compose.ui.graphics.Color, topRadius: Float, bottomRadius: Float) {
            if (bottomY - topY < 0.5f) return
            val path = Path()
            path.addRoundRect(
              RoundRect(
                left = centerX - trackWidth / 2f,
                top = topY,
                right = centerX + trackWidth / 2f,
                bottom = bottomY,
                topLeftCornerRadius = CornerRadius(topRadius),
                bottomLeftCornerRadius = CornerRadius(bottomRadius),
                topRightCornerRadius = CornerRadius(topRadius),
                bottomRightCornerRadius = CornerRadius(bottomRadius),
              ),
            )
            drawPath(path, color)
          }
          vSegment(0f, levelY - gapHalf, unplayed, outerRadius, innerRadius)
          vSegment(levelY + gapHalf, size.height, played, innerRadius, outerRadius)
          vSegment(levelY - thumbHeight / 2f, levelY + thumbHeight / 2f, played, innerRadius, innerRadius)
        }
        SeekbarStyle.Wavy -> {
          val strokeWidth = 5.dp.toPx()
          val waveLength = 80f
          val amplitude = 6f
          val path = Path()
          val yStart = size.height + waveLength / 2f
          val yEnd = -waveLength / 2f
          path.moveTo(centerX, yStart)
          var currentY = yStart
          var waveSign = 1f
          var currentAmp = waveSign * amplitude
          val dist = waveLength / 2f
          while (currentY > yEnd) {
            waveSign = -waveSign
            val nextY = currentY - dist
            val midY = currentY - dist / 2f
            val nextAmp = waveSign * amplitude
            path.cubicTo(centerX + currentAmp, midY, centerX + nextAmp, midY, centerX + nextAmp, nextY)
            currentAmp = nextAmp
            currentY = nextY
          }
          val waveStyle = Stroke(width = strokeWidth, cap = StrokeCap.Round)
          clipRect(left = 0f, top = -strokeWidth, right = size.width, bottom = levelY) {
            drawPath(path, wavyUnplayed, style = waveStyle)
          }
          clipRect(left = 0f, top = levelY, right = size.width, bottom = size.height + strokeWidth) {
            drawPath(path, played, style = waveStyle)
          }
          val barHalf = amplitude + strokeWidth
          drawLine(
            color = played,
            start = Offset(centerX - barHalf, levelY),
            end = Offset(centerX + barHalf, levelY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
          )
        }
        SeekbarStyle.Glow -> {
          val trackWidth = 4.5.dp.toPx()
          val radius = CornerRadius(trackWidth / 2f)
          drawRoundRect(
            color = unplayed,
            topLeft = Offset(centerX - trackWidth / 2f, 0f),
            size = Size(trackWidth, size.height),
            cornerRadius = radius,
          )
          val playedHeight = size.height - levelY
          if (playedHeight > 0.5f) {
            drawRoundRect(
              color = played.copy(alpha = 0.16f),
              topLeft = Offset(centerX - (trackWidth + 4.dp.toPx()) / 2f, levelY),
              size = Size(trackWidth + 4.dp.toPx(), playedHeight),
              cornerRadius = CornerRadius((trackWidth + 4.dp.toPx()) / 2f),
            )
            val glowBrush = androidx.compose.ui.graphics.Brush.verticalGradient(
              0.0f to androidx.compose.ui.graphics.Color.White,
              0.08f to androidx.compose.ui.graphics.lerp(played, androidx.compose.ui.graphics.Color.White, 0.72f),
              0.28f to androidx.compose.ui.graphics.lerp(played, androidx.compose.ui.graphics.Color.White, 0.12f),
              1.0f to played,
              startY = levelY,
              endY = size.height,
            )
            drawRoundRect(
              brush = glowBrush,
              topLeft = Offset(centerX - trackWidth / 2f, levelY),
              size = Size(trackWidth, playedHeight),
              cornerRadius = radius,
            )
          }
        }
      }
    }
  }

  /**
   * Radio group for picking a [SeekbarStyle], shared by the seekbar,
   * volume slider and brightness slider sections.
   */
  @Composable
  private fun SliderStylePicker(
    selected: SeekbarStyle,
    onSelect: (SeekbarStyle) -> Unit,
    isVertical: Boolean = false,
  ) {
    PreferenceCard {
      SeekbarStyle.entries.forEachIndexed { index, style ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(style) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          SliderStylePreview(style = style, isVertical = isVertical)
          Spacer(modifier = Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = style.name,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = sliderStyleHint(style),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          RadioButton(
            selected = selected == style,
            onClick = null,
          )
        }
        if (index < SeekbarStyle.entries.size - 1) {
          PreferenceDivider()
        }
      }
    }
  }

  /**
   * Custom composable to show a row of icons for the summary.
   */
  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  private fun PreferenceIconSummary(buttons: List<PlayerButton>) {
    FlowRow(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp), // Increased spacing
      verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
      if (buttons.isEmpty()) {
        Text(
          "None", // TODO: strings
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        buttons.forEach { button ->
          // Use the chip in "preview mode" (no badge, enabled=true but no onClick)
          PlayerButtonChip(
            button = button,
            enabled = true,
            onClick = null,
            badgeIcon = null,
            badgeColor = null
          )
        }
      }
    }
  }
}
