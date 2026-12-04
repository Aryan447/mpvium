package app.aryan447.mpvium.ui.player.controls.components.sheets

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.anime4k.Anime4KManager
import app.aryan447.mpvium.preferences.AdvancedPreferences
import app.aryan447.mpvium.preferences.DecoderPreferences
import app.aryan447.mpvium.preferences.PlayerButton
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.getPlayerButtonLabel
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.components.PlayerSheet
import app.aryan447.mpvium.ui.player.Sheets
import app.aryan447.mpvium.ui.preferences.SettingsCardShape
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import app.aryan447.mpvium.ui.player.MpvPlayer

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MoreSheet(
  remainingTime: Int,
  onStartTimer: (Int) -> Unit,
  onDismissRequest: () -> Unit,
  onEnterFiltersPanel: () -> Unit,
  onAnime4KChanged: () -> Unit = {},
  onOpenSheet: (Sheets) -> Unit = {},
  showStreamQuality: Boolean = false,
  currentQualityLabel: String? = null,
  modifier: Modifier = Modifier,
) {
  val advancedPreferences = koinInject<AdvancedPreferences>()
  val decoderPreferences = koinInject<DecoderPreferences>()
  val anime4kManager = koinInject<Anime4KManager>()
  koinInject<PlayerPreferences>()
  val statisticsPage by advancedPreferences.enabledStatisticsPage.collectAsState()

  val enableAnime4K by decoderPreferences.enableAnime4K.collectAsState()
  val anime4kMode by decoderPreferences.anime4kMode.collectAsState()
  val anime4kQuality by decoderPreferences.anime4kQuality.collectAsState()
  val gpuNext by decoderPreferences.gpuNext.collectAsState()
  val useVulkan by decoderPreferences.useVulkan.collectAsState()

  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  val scope = rememberCoroutineScope()

  PlayerSheet(
    onDismissRequest,
    modifier,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(bottom = MaterialTheme.spacing.medium),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(
            horizontal = MaterialTheme.spacing.medium,
            vertical = MaterialTheme.spacing.extraSmall,
          ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(id = R.string.player_sheets_more_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.SemiBold,
          color = scheme.onSurface,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          var isSleepTimerDialogShown by remember { mutableStateOf(false) }
          val timerInteraction = remember { MutableInteractionSource() }
          FilledTonalButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              isSleepTimerDialogShown = true
            },
            interactionSource = timerInteraction,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = if (remainingTime > 0) {
              ButtonDefaults.filledTonalButtonColors(
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
              )
            } else {
              ButtonDefaults.filledTonalButtonColors(
                containerColor = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurfaceVariant,
              )
            },
            modifier = Modifier.tvFocusHighlight(
              shape = CircleShape,
              interactionSource = timerInteraction,
              scale = 1.04f,
            ),
          ) {
            Icon(
              imageVector = Icons.Outlined.Timer,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text =
                if (remainingTime == 0) {
                  stringResource(R.string.timer_title)
                } else {
                  stringResource(
                    R.string.timer_remaining,
                    DateUtils.formatElapsedTime(remainingTime.toLong()),
                  )
                },
              style = MaterialTheme.typography.labelLarge,
            )
            if (isSleepTimerDialogShown) {
              TimePickerDialog(
                remainingTime = remainingTime,
                onDismissRequest = { isSleepTimerDialogShown = false },
                onTimeSelect = onStartTimer,
              )
            }
          }
          val filtersInteraction = remember { MutableInteractionSource() }
          FilledTonalButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onEnterFiltersPanel()
            },
            interactionSource = filtersInteraction,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = scheme.surfaceContainerHigh,
              contentColor = scheme.onSurfaceVariant,
            ),
            modifier = Modifier.tvFocusHighlight(
              shape = CircleShape,
              interactionSource = filtersInteraction,
              scale = 1.04f,
            ),
          ) {
            Icon(
              imageVector = Icons.Default.Tune,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(id = R.string.player_sheets_filters_title),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
        PlayerSheetSectionHeader(title = stringResource(R.string.player_sheets_stats_page_title))
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MaterialTheme.spacing.medium),
          shape = SettingsCardShape,
          color = scheme.surfaceContainerHigh,
        ) {
          LazyRow(
            contentPadding = PaddingValues(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.small,
            ),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            items(6) { page ->
              FilterChip(
                label = {
                  Text(
                    stringResource(
                      if (page == 0) {
                        R.string.player_sheets_tracks_off
                      } else {
                        R.string.player_sheets_stats_page_chip
                      },
                      page,
                    ),
                  )
                },
                onClick = {
                  if (statisticsPage != page) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  }
                  if ((page == 0) xor (statisticsPage == 0)) MpvPlayer.mpv.command("script-binding", "stats/display-stats-toggle")
                  if (page != 0) MpvPlayer.mpv.command("script-binding", "stats/display-page-$page")
                  advancedPreferences.enabledStatisticsPage.set(page)
                },
                selected = statisticsPage == page,
                leadingIcon = null,
                colors = glassFilterChipColors(),
              )
            }
          }
        }
      }

      // Shaders Controls
      if (enableAnime4K && (!gpuNext || useVulkan)) {
        val width = MpvPlayer.mpv.getPropertyInt("video-params/w") ?: 0
        val height = MpvPlayer.mpv.getPropertyInt("video-params/h") ?: 0
        val isHighRes = width >= 3840 || height >= 2160

        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
          PlayerSheetSectionHeader(title = stringResource(R.string.anime4k_mode_title))
          if (isHighRes) {
            Text(
              text = "Not available for 4K/8K video",
              style = MaterialTheme.typography.bodySmall,
              color = scheme.error,
              modifier = Modifier.padding(horizontal = MaterialTheme.spacing.large),
            )
          }
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = MaterialTheme.spacing.medium),
            shape = SettingsCardShape,
            color = scheme.surfaceContainerHigh,
          ) {
            Column(
              modifier = Modifier.padding(vertical = MaterialTheme.spacing.small),
              verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
            ) {
              LazyRow(
                contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
              ) {
                items(Anime4KManager.Mode.entries) { mode ->
                  FilterChip(
                    label = { Text(stringResource(mode.titleRes)) },
                    selected = anime4kMode == mode.name,
                    enabled = !isHighRes,
                    leadingIcon = null,
                    colors = glassFilterChipColors(),
                    onClick = {
                      if (anime4kMode != mode.name) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                      }
                      decoderPreferences.anime4kMode.set(mode.name)

                      scope.launch(Dispatchers.IO) {
                        runCatching {
                          val qualityStr = decoderPreferences.anime4kQuality.get()
                          val quality = try {
                            Anime4KManager.Quality.valueOf(qualityStr)
                          } catch (e: IllegalArgumentException) {
                            Anime4KManager.Quality.BALANCED
                          }
                          val currentMode = try {
                            Anime4KManager.Mode.valueOf(mode.name)
                          } catch (e: IllegalArgumentException) {
                            Anime4KManager.Mode.OFF
                          }

                          val shaderChain = anime4kManager.getShaderChain(currentMode, quality)
                          MpvPlayer.mpv.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                          onAnime4KChanged()
                        }
                      }
                    },
                  )
                }
              }

              PlayerSheetSectionHeader(title = stringResource(R.string.anime4k_quality_title))

              LazyRow(
                contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
              ) {
                items(Anime4KManager.Quality.entries) { quality ->
                  FilterChip(
                    label = { Text(stringResource(quality.titleRes)) },
                    selected = anime4kQuality == quality.name,
                    enabled = anime4kMode != "OFF" && !isHighRes,
                    leadingIcon = null,
                    colors = glassFilterChipColors(),
                    onClick = {
                      if (anime4kQuality != quality.name) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                      }
                      decoderPreferences.anime4kQuality.set(quality.name)

                      scope.launch(Dispatchers.IO) {
                        runCatching {
                          val modeStr = decoderPreferences.anime4kMode.get()
                          val modeEnum = try {
                            Anime4KManager.Mode.valueOf(modeStr)
                          } catch (e: IllegalArgumentException) {
                            Anime4KManager.Mode.OFF
                          }
                          val currentQuality = try {
                            Anime4KManager.Quality.valueOf(quality.name)
                          } catch (e: IllegalArgumentException) {
                            Anime4KManager.Quality.BALANCED
                          }

                          val shaderChain = anime4kManager.getShaderChain(modeEnum, currentQuality)
                          MpvPlayer.mpv.setPropertyString("glsl-shaders", if (shaderChain.isNotEmpty()) shaderChain else "")
                          onAnime4KChanged()
                        }
                      }
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Pro controls: every sheet reachable from one menu, so the
      // trimmed default bars stay complete for power users.
      Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall)) {
        PlayerSheetSectionHeader(title = stringResource(R.string.player_sheets_pro_controls))
        PlayerSheetGroupCard {
          if (showStreamQuality) {
            MoreSheetControlRow(
              icon = PlayerButton.STREAM_QUALITY.icon,
              label = stringResource(R.string.player_quality_title),
              badgeText = currentQualityLabel?.takeIf { it.isNotBlank() },
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenSheet(Sheets.StreamQuality)
              },
            )
            if (proControlRows.isNotEmpty()) {
              PlayerSheetDivider(startInset = 68.dp)
            }
          }
          proControlRows.forEachIndexed { index, (button, sheet) ->
            MoreSheetControlRow(
              icon = button.icon,
              label = getPlayerButtonLabel(button),
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenSheet(sheet)
              },
            )
            if (index < proControlRows.lastIndex) {
              PlayerSheetDivider(startInset = 68.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MoreSheetControlRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
  badgeText: String? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val rowInteraction = remember(label) { MutableInteractionSource() }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .tvFocusHighlight(
        shape = RoundedCornerShape(14.dp),
        interactionSource = rowInteraction,
        scale = 1.01f,
      )
      .clickable(
        interactionSource = rowInteraction,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(scheme.secondaryContainer.copy(alpha = 0.7f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = scheme.onSecondaryContainer,
        modifier = Modifier.size(20.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.Medium,
      color = scheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    if (!badgeText.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = scheme.secondaryContainer,
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = scheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }
    Box(
      modifier = Modifier
        .size(26.dp)
        .clip(CircleShape)
        .background(scheme.surfaceContainerHighest),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
        contentDescription = null,
        tint = scheme.onSurfaceVariant,
        modifier = Modifier.size(12.dp),
      )
    }
  }
}

private val proControlRows = listOf(
  PlayerButton.BOOKMARKS_CHAPTERS to Sheets.Chapters,
  PlayerButton.AUDIO_TRACK to Sheets.AudioTracks,
  PlayerButton.SUBTITLES to Sheets.SubtitleTracks,
  PlayerButton.PLAYBACK_SPEED to Sheets.PlaybackSpeed,
  PlayerButton.VIDEO_ZOOM to Sheets.VideoZoom,
  PlayerButton.ASPECT_RATIO to Sheets.AspectRatios,
  PlayerButton.FRAME_NAVIGATION to Sheets.FrameNavigation,
  PlayerButton.DECODER to Sheets.Decoders,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimePickerDialog(
  onDismissRequest: () -> Unit,
  onTimeSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  remainingTime: Int = 0,
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
      tonalElevation = 6.dp,
      modifier = modifier
          .width(360.dp) // Fixed wide width to fit presets
          .padding(MaterialTheme.spacing.medium),
    ) {
      Column(
        modifier =
          Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
              text = stringResource(R.string.timer_title), // "Sleep Timer"
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.timer_picker_enter_timer),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface
            )
        }

        val state =
          rememberTimePickerState(
            remainingTime / 3600,
            (remainingTime % 3600) / 60,
            is24Hour = true,
          )

        TimeInput(state = state)

        // Quick Presets
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Quick Presets",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val presets = listOf(15, 30, 45, 60)
                presets.forEach { minutes ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            onTimeSelect(minutes * 60)
                            onDismissRequest()
                        },
                        label = { Text("${minutes}m") },
                        leadingIcon = null,
                        colors = glassFilterChipColors(),
                    )
                }
            }
        }

        // Actions
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          TextButton(onClick = {
             onTimeSelect(0)
             onDismissRequest()
          }) {
              Text(stringResource(id = R.string.generic_reset))
          }
          Spacer(Modifier.weight(1f))
          Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TextButton(onClick = onDismissRequest) {
              Text(stringResource(id = R.string.generic_cancel))
            }
            Button(
              onClick = {
                onTimeSelect(state.hour * 3600 + state.minute * 60)
                onDismissRequest()
              },
            ) {
              Text(stringResource(id = R.string.generic_ok))
            }
          }
        }
      }
    }
  }
  }




