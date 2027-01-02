package app.aryan447.mpvium.ui.preferences

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vignette
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.player.FullSwipeSeekMode
import app.aryan447.mpvium.ui.player.HoldGestureMode
import app.aryan447.mpvium.ui.player.PlayerOrientation
import app.aryan447.mpvium.ui.player.PlayerTitleMode
import app.aryan447.mpvium.ui.player.SavePositionInterval
import app.aryan447.mpvium.ui.player.controls.components.sheets.toFixed
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.theme.LocalGlass
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.FooterPreference
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import me.zhanghai.compose.preference.SliderPreference
import org.koin.compose.koinInject

@Serializable
object PlayerPreferencesScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val preferences = koinInject<PlayerPreferences>()
    val listState = rememberLazyListState()
    val highlightState = rememberSettingsHighlightState(
      screen = PlayerPreferencesScreen,
      listState = listState,
      keyToIndex = mapOf(
        "player.general" to 1,
        "player.orientation" to 1,
        "player.save_position_on_quit" to 1,
        "player.save_position_interval" to 1,
        "player.time_aware_resume_rewind" to 1,
        "player.close_after_eof" to 1,
        "player.autoplay" to 3,
        "player.autoplay_next" to 1,
        "player.episode_header" to 3,
        "player.remember_brightness" to 5,
        "player.auto_pip" to 5,
        "player.seek_splash_ovals" to 7,
        "player.seek_show_time" to 7,
        "player.use_precise_seeking" to 7,
        "player.seek_undo" to 7,
        "player.skip_intro_enabled" to 7,
        "player.next_episode_enabled" to 7,
        "player.gestures.brightness" to 9,
        "player.gestures.volume" to 9,
        "player.gestures.precise_volume" to 9,
        "player.gestures.pinch_to_zoom" to 9,
        "player.gestures.pinch_to_resize_subtitles" to 9,
        "player.gestures.horizontal_swipe_to_seek" to 9,
        "player.gestures.trackpad" to 9,
        "player.gestures.horizontal_swipe_speed" to 9,
        "player.gestures.full_swipe" to 9,
        "player.gestures.swipe_sensitivity" to 9,
        "player.gestures.hold_action" to 9,
        "player.gestures.hold_speed" to 9,
        "player.gestures.dynamic_speed_overlay" to 9,
        "player.gestures.allow_in_panels" to 11,
        "player.gestures.swap_volume_brightness" to 11,
        "player.controls.loading_circle" to 11,
        "player.controls.vignette" to 11,
        "player.display.status_bar" to 13,
        "player.display.navigation_bar" to 13,
        "player.display.reduce_animation" to 13,
        "player.display.dark_room_comfort" to 13,
      ),
    )

    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(id = R.string.pref_player))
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
          // Playback Section
          item {
            PreferenceSectionHeader(title = "Playback", count = 4)
          }

          item {
            PreferenceCard(
              modifier = Modifier.settingsHighlightTarget(
                state = highlightState,
                key = "player.general",
                isCard = true,
              ),
            ) {
              if (!isTv) {
                val orientation by preferences.orientation.collectAsState()
                ExpressiveListPreference(
                  value = orientation,
                  onValueChange = preferences.orientation::set,
                  values = PlayerOrientation.entries,
                  valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.AspectRatio) },
                  title = { Text(text = stringResource(id = R.string.pref_player_orientation)) },
                  summary = {
                    Text(
                      text = stringResource(id = orientation.titleRes),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.orientation"),
                )

                PreferenceDivider()
              }

              val savePositionOnQuit by preferences.savePositionOnQuit.collectAsState()
              HapticSwitchPreference(
                value = savePositionOnQuit,
                onValueChange = preferences.savePositionOnQuit::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.History) },
                title = { Text(stringResource(R.string.pref_player_save_position_on_quit)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.save_position_on_quit"),
              )

              PreferenceDivider()

              val savePositionInterval by preferences.savePositionInterval.collectAsState()
              ExpressiveListPreference(
                value = savePositionInterval,
                onValueChange = preferences.savePositionInterval::set,
                values = SavePositionInterval.entries,
                valueToText = { AnnotatedString(stringResource(it.titleRes)) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Timer) },
                title = { Text(stringResource(R.string.pref_player_save_position_interval)) },
                summary = {
                  Text(
                    text = stringResource(savePositionInterval.titleRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                enabled = savePositionOnQuit,
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.save_position_interval"),
              )

              PreferenceDivider()

              val timeAwareResumeRewind by preferences.timeAwareResumeRewind.collectAsState()
              HapticSwitchPreference(
                value = timeAwareResumeRewind,
                onValueChange = preferences.timeAwareResumeRewind::set,
                enabled = savePositionOnQuit,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Replay) },
                title = { Text(stringResource(R.string.pref_player_time_aware_resume_rewind)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_time_aware_resume_rewind_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.time_aware_resume_rewind"),
              )

              PreferenceDivider()

              val closeAfterEndOfVideo by preferences.closeAfterReachingEndOfVideo.collectAsState()
              HapticSwitchPreference(
                value = closeAfterEndOfVideo,
                onValueChange = preferences.closeAfterReachingEndOfVideo::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Close) },
                title = { Text(stringResource(id = R.string.pref_player_close_after_eof)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.close_after_eof"),
              )

              PreferenceDivider()

              val autoplayNextVideo by preferences.autoplayNextVideo.collectAsState()
              HapticSwitchPreference(
                value = autoplayNextVideo,
                onValueChange = preferences.autoplayNextVideo::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.SkipNext) },
                title = { Text(text = "Autoplay next video") },
                summary = {
                  Text(
                    text = if (autoplayNextVideo)
                      "Automatically play next video when current ends"
                    else
                      "Stay on current video when it ends",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.autoplay_next"),
              )
            }
          }
          // Titles & continuity Section
          item {
            PreferenceSectionHeader(title = "Titles & continuity", count = 3)
          }

          item {
            PreferenceCard {
              val showEpisodeHeader by preferences.showEpisodeHeader.collectAsState()
              HapticSwitchPreference(
                value = showEpisodeHeader,
                onValueChange = preferences.showEpisodeHeader::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.TextFields) },
                title = { Text(text = stringResource(R.string.pref_player_episode_header)) },
                summary = {
                  Text(
                    text = stringResource(
                      if (showEpisodeHeader) {
                        R.string.pref_player_episode_header_summary_on
                      } else {
                        R.string.pref_player_episode_header_summary_off
                      },
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.episode_header"),
              )

              if (showEpisodeHeader) {
                PreferenceDivider()

                val titleMode by preferences.titleMode.collectAsState()
                ExpressiveListPreference(
                  value = titleMode,
                  onValueChange = preferences.titleMode::set,
                  values = PlayerTitleMode.entries,
                  valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Tune) },
                  title = { Text(text = stringResource(R.string.pref_player_title_style)) },
                  summary = {
                    Text(
                      text = stringResource(id = titleMode.titleRes),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                )

                PreferenceDivider()

                val showPlayerTitleLogo by preferences.showPlayerTitleLogo.collectAsState()
                HapticSwitchPreference(
                  value = showPlayerTitleLogo,
                  onValueChange = preferences.showPlayerTitleLogo::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.TextFields) },
                  title = { Text(text = stringResource(R.string.pref_player_title_logo_title)) },
                  summary = {
                    Text(
                      text = stringResource(R.string.pref_player_title_logo_summary),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.title_logo"),
                )

                PreferenceDivider()

                val showContentRatingOnStart by preferences.showContentRatingOnStart.collectAsState()
                HapticSwitchPreference(
                  value = showContentRatingOnStart,
                  onValueChange = preferences.showContentRatingOnStart::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Info) },
                  title = { Text(text = stringResource(R.string.pref_player_content_rating_title)) },
                  summary = {
                    Text(
                      text = stringResource(R.string.pref_player_content_rating_summary),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.content_rating"),
                )
              }

              PreferenceDivider()

              val playlistMode by preferences.playlistMode.collectAsState()
              HapticSwitchPreference(
                value = playlistMode,
                onValueChange = preferences.playlistMode::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.PlaylistPlay) },
                title = { Text(text = "Enable next/previous navigation") },
                summary = {
                  Text(
                    text = if (playlistMode)
                      "Show next/previous buttons for all videos in folder"
                    else
                      "Play videos individually (select multiple for playlist)",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.autoplay"),
              )
            }
          }
          // Screen Section
          item {
            PreferenceSectionHeader(title = "Screen", count = 3)
          }

          item {
            PreferenceCard {
              val rememberBrightness by preferences.rememberBrightness.collectAsState()
              HapticSwitchPreference(
                value = rememberBrightness,
                onValueChange = preferences.rememberBrightness::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.BrightnessMedium) },
                title = { Text(text = stringResource(R.string.pref_player_remember_brightness)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.remember_brightness"),
              )

              PreferenceDivider()

              if (!isTv) {
                val autoPiPOnNavigation by preferences.autoPiPOnNavigation.collectAsState()
                HapticSwitchPreference(
                  value = autoPiPOnNavigation,
                  onValueChange = preferences.autoPiPOnNavigation::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.PictureInPicture) },
                  title = { Text("Auto Picture-in-Picture") },
                  summary = {
                    Text(
                      text = "Automatically enter PIP mode when pressing home or back",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.auto_pip"),
                )

                PreferenceDivider()
              }

              val keepScreenOnWhenPaused by preferences.keepScreenOnWhenPaused.collectAsState()
              HapticSwitchPreference(
                value = keepScreenOnWhenPaused,
                onValueChange = preferences.keepScreenOnWhenPaused::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Visibility) },
                title = { Text("Keep screen on when paused") },
                summary = {
                  Text(
                    text = if (keepScreenOnWhenPaused)
                      "Screen stays awake while video is paused"
                    else
                      "Screen can turn off while video is paused",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
              )
            }
          }
          // Seeking Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_seeking_title), count = if (isTv) 4 else 6)
          }

          item {
            PreferenceCard {
              if (!isTv) {
                val showDoubleTapOvals by preferences.showDoubleTapOvals.collectAsState()
                HapticSwitchPreference(
                  value = showDoubleTapOvals,
                  onValueChange = preferences.showDoubleTapOvals::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Gesture) },
                  title = { Text(stringResource(R.string.show_splash_ovals_on_double_tap_to_seek)) },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.seek_splash_ovals"),
                )

                PreferenceDivider()

                val showSeekTimeWhileSeeking by preferences.showSeekTimeWhileSeeking.collectAsState()
                HapticSwitchPreference(
                  value = showSeekTimeWhileSeeking,
                  onValueChange = preferences.showSeekTimeWhileSeeking::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Schedule) },
                  title = { Text(stringResource(R.string.show_time_on_double_tap_to_seek)) },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.seek_show_time"),
                )

                PreferenceDivider()
              }

              val usePreciseSeeking by preferences.usePreciseSeeking.collectAsState()
              HapticSwitchPreference(
                value = usePreciseSeeking,
                onValueChange = preferences.usePreciseSeeking::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.GpsFixed) },
                title = { Text(stringResource(R.string.pref_player_use_precise_seeking)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.use_precise_seeking"),
              )

              PreferenceDivider()

              val accidentalSeekUndo by preferences.accidentalSeekUndo.collectAsState()
              HapticSwitchPreference(
                value = accidentalSeekUndo,
                onValueChange = preferences.accidentalSeekUndo::set,
                icon = { PreferenceRowIcon(icon = Icons.AutoMirrored.Outlined.Undo) },
                title = { Text(stringResource(R.string.pref_player_accidental_seek_undo)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_accidental_seek_undo_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.seek_undo"),
              )

              PreferenceDivider()

              val customSkipDuration by preferences.customSkipDuration.collectAsState()
              SliderPreference(
                value = customSkipDuration.toFloat(),
                onValueChange = { preferences.customSkipDuration.set(it.roundToInt()) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.FastForward) },
                title = { Text(stringResource(R.string.pref_player_custom_skip_duration_title)) },
                valueRange = 5f..180f,
                summary = {
                   val summaryText = stringResource(R.string.pref_player_custom_skip_duration_summary)
                    Text(
                      "$summaryText ($customSkipDuration s)",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onSliderValueChange = { preferences.customSkipDuration.set(it.roundToInt()) },
                sliderValue = customSkipDuration.toFloat(),
              )

              PreferenceDivider()

              val skipIntroEnabled by preferences.skipIntroEnabled.collectAsState()
              HapticSwitchPreference(
                value = skipIntroEnabled,
                onValueChange = preferences.skipIntroEnabled::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.FastForward) },
                title = { Text(stringResource(R.string.pref_player_skip_intro_enabled_title)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_skip_intro_enabled_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.skip_intro_enabled"),
              )

              PreferenceDivider()

              val skipIntroDuration by preferences.skipIntroDuration.collectAsState()
              SliderPreference(
                value = skipIntroDuration.toFloat(),
                onValueChange = { preferences.skipIntroDuration.set(it.roundToInt()) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.SkipNext) },
                title = { Text("Skip intro duration") },
                valueRange = 5f..300f,
                summary = { Text("Skip forward $skipIntroDuration s", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                onSliderValueChange = { preferences.skipIntroDuration.set(it.roundToInt()) },
                sliderValue = skipIntroDuration.toFloat(),
              )

              PreferenceDivider()

              val skipRecapDuration by preferences.skipRecapDuration.collectAsState()
              SliderPreference(
                value = skipRecapDuration.toFloat(),
                onValueChange = { preferences.skipRecapDuration.set(it.roundToInt()) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Replay) },
                title = { Text("Skip recap duration") },
                valueRange = 5f..300f,
                summary = { Text("Skip forward $skipRecapDuration s", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                onSliderValueChange = { preferences.skipRecapDuration.set(it.roundToInt()) },
                sliderValue = skipRecapDuration.toFloat(),
              )

              PreferenceDivider()

              val nextEpisodeEnabled by preferences.nextEpisodeEnabled.collectAsState()
              HapticSwitchPreference(
                value = nextEpisodeEnabled,
                onValueChange = preferences.nextEpisodeEnabled::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.SkipNext) },
                title = { Text(stringResource(R.string.pref_player_next_episode_enabled_title)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_next_episode_enabled_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.next_episode_enabled"),
              )
            }
          }
          if (!isTv) {
            // Gestures Section
            item {
              PreferenceSectionHeader(title = stringResource(R.string.pref_player_gestures), count = 7)
            }

            item {
              PreferenceCard {
              val brightnessGesture by preferences.brightnessGesture.collectAsState()
              HapticSwitchPreference(
                value = brightnessGesture,
                onValueChange = preferences.brightnessGesture::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.BrightnessMedium) },
                title = { Text(stringResource(R.string.pref_player_gestures_brightness)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.brightness"),
              )

              PreferenceDivider()

              val volumeGesture by preferences.volumeGesture.collectAsState()
              HapticSwitchPreference(
                value = volumeGesture,
                onValueChange = preferences.volumeGesture::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.VolumeUp) },
                title = { Text(stringResource(R.string.pref_player_gestures_volume)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.volume"),
              )

              PreferenceDivider()

              val usePreciseVolume by preferences.usePreciseVolume.collectAsState()
              HapticSwitchPreference(
                value = usePreciseVolume,
                onValueChange = preferences.usePreciseVolume::set,
                enabled = volumeGesture,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Tune) },
                title = { Text(stringResource(R.string.pref_player_use_precise_volume)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_player_use_precise_volume_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.precise_volume"),
              )

              PreferenceDivider()

              val pinchToZoomGesture by preferences.pinchToZoomGesture.collectAsState()
              HapticSwitchPreference(
                value = pinchToZoomGesture,
                onValueChange = preferences.pinchToZoomGesture::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.ZoomIn) },
                title = { Text(stringResource(R.string.pref_player_gestures_pinch_to_zoom)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.pinch_to_zoom"),
              )

              PreferenceDivider()

              val pinchToResizeSubtitles by preferences.pinchToResizeSubtitles.collectAsState()
              HapticSwitchPreference(
                value = pinchToResizeSubtitles,
                onValueChange = preferences.pinchToResizeSubtitles::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.FormatSize) },
                title = { Text(stringResource(R.string.pref_player_gestures_pinch_to_resize_subtitles)) },
                summary = {
                  Text(
                    stringResource(R.string.pref_player_gestures_pinch_to_resize_subtitles_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.pinch_to_resize_subtitles"),
              )

              PreferenceDivider()

              val horizontalSwipeToSeek by preferences.horizontalSwipeToSeek.collectAsState()
              HapticSwitchPreference(
                value = horizontalSwipeToSeek,
                onValueChange = preferences.horizontalSwipeToSeek::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Swipe) },
                title = { Text(stringResource(R.string.pref_player_gestures_horizontal_swipe_to_seek)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.horizontal_swipe_to_seek"),
              )

              PreferenceDivider()

              val trackpadGestures by preferences.trackpadGestures.collectAsState()
              HapticSwitchPreference(
                value = trackpadGestures,
                onValueChange = preferences.trackpadGestures::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.TouchApp) },
                title = { Text(stringResource(R.string.pref_player_gestures_trackpad_title)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_gestures_trackpad_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.trackpad"),
              )

              PreferenceDivider()

              val horizontalSwipeSecondsPerCm by preferences.horizontalSwipeSecondsPerCm.collectAsState()
              SliderPreference(
                value = horizontalSwipeSecondsPerCm,
                onValueChange = { preferences.horizontalSwipeSecondsPerCm.set(it.roundToInt().toFloat()) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Speed) },
                title = { Text(stringResource(R.string.pref_player_gestures_horizontal_swipe_speed)) },
                valueRange = 1f..10f,
                valueSteps = 8,
                summary = {
                  val secondsPerCm = horizontalSwipeSecondsPerCm.roundToInt()
                  Text(
                    text = stringResource(
                      R.string.pref_player_gestures_horizontal_swipe_speed_value,
                      secondsPerCm,
                      formatSwipeSeekDuration(secondsPerCm * 5),
                      formatSwipeSeekDuration(secondsPerCm * 10),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onSliderValueChange = { preferences.horizontalSwipeSecondsPerCm.set(it.roundToInt().toFloat()) },
                sliderValue = horizontalSwipeSecondsPerCm,
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.horizontal_swipe_speed"),
              )

              PreferenceDivider()

              val fullSwipeSeekMode by preferences.fullSwipeSeekMode.collectAsState()
              ExpressiveListPreference(
                value = fullSwipeSeekMode,
                onValueChange = preferences.fullSwipeSeekMode::set,
                values = FullSwipeSeekMode.entries,
                valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.FastForward) },
                title = { Text(stringResource(R.string.pref_player_gestures_full_swipe)) },
                summary = {
                  Text(
                    text = stringResource(fullSwipeSeekMode.summaryRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.full_swipe"),
              )

              PreferenceDivider()

              val verticalSwipeSensitivity by preferences.verticalSwipeSensitivity.collectAsState()
              SliderPreference(
                value = verticalSwipeSensitivity,
                onValueChange = { preferences.verticalSwipeSensitivity.set(it.toFixed(2)) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Speed) },
                title = { Text(stringResource(R.string.pref_player_gestures_vertical_swipe_sensitivity)) },
                valueRange = 0.25f..3f,
                summary = {
                  val sensitivityPercent = (verticalSwipeSensitivity * 100).toInt()
                  Text(
                    "Current: ${sensitivityPercent}% (${if (sensitivityPercent < 75) "Low" else if (sensitivityPercent < 150) "Medium" else "High"})",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onSliderValueChange = { preferences.verticalSwipeSensitivity.set(it.toFixed(2)) },
                sliderValue = verticalSwipeSensitivity,
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.swipe_sensitivity"),
              )

              PreferenceDivider()

              val holdGestureMode by preferences.holdGestureMode.collectAsState()
              ExpressiveListPreference(
                value = holdGestureMode,
                onValueChange = preferences.holdGestureMode::set,
                values = HoldGestureMode.entries,
                valueToText = { AnnotatedString(context.getString(it.titleRes)) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.TouchApp) },
                title = { Text(stringResource(R.string.pref_player_gestures_hold_action)) },
                summary = {
                  Text(
                    text = stringResource(id = holdGestureMode.titleRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.hold_action"),
              )

              if (holdGestureMode == HoldGestureMode.SpeedBoost) {
                PreferenceDivider()

                val holdForMultipleSpeed by preferences.holdForMultipleSpeed.collectAsState()
                SliderPreference(
                  value = holdForMultipleSpeed,
                  onValueChange = { preferences.holdForMultipleSpeed.set(it.toFixed(2)) },
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Timer) },
                  title = { Text(stringResource(R.string.pref_player_gestures_hold_for_multiple_speed)) },
                  valueRange = 0f..6f,
                  summary = {
                    Text(
                      if (holdForMultipleSpeed == 0F) {
                        stringResource(R.string.generic_disabled)
                      } else {
                        "%.2fx".format(holdForMultipleSpeed)
                      },
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  onSliderValueChange = { preferences.holdForMultipleSpeed.set(it.toFixed(2)) },
                  sliderValue = holdForMultipleSpeed,
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.hold_speed"),
                )

                PreferenceDivider()

                val showDynamicSpeedOverlay by preferences.showDynamicSpeedOverlay.collectAsState()
                HapticSwitchPreference(
                  value = showDynamicSpeedOverlay,
                  onValueChange = preferences.showDynamicSpeedOverlay::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Bolt) },
                  title = { Text("Dynamic Speed Overlay") },
                  summary = {
                    Text(
                      "Show advance overlay for speed control during long press and swipe",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.dynamic_speed_overlay"),
                )

                PreferenceDivider()

                val holdSpeedWhenLocked by preferences.holdSpeedWhenLocked.collectAsState()
                HapticSwitchPreference(
                  value = holdSpeedWhenLocked,
                  onValueChange = preferences.holdSpeedWhenLocked::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Lock) },
                  title = { Text("Hold-to-Speed While Locked") },
                  summary = {
                    Text(
                      "Allow long-pressing to speed up playback even when player controls are locked",
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.hold_speed_when_locked"),
                )
              } else {
                PreferenceDivider()

                FooterPreference(
                  summary = {
                    Text(
                      text = stringResource(R.string.pref_player_gestures_hold_controls_hint),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  },
                )
              }
            }
          }
        }
          // Controls Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_controls), count = if (isTv) 2 else 4)
          }

          item {
            PreferenceCard {
              if (!isTv) {
                val allowGesturesInPanels by preferences.allowGesturesInPanels.collectAsState()
                HapticSwitchPreference(
                  value = allowGesturesInPanels,
                  onValueChange = preferences.allowGesturesInPanels::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Layers) },
                  title = {
                    Text(
                      text = stringResource(id = R.string.pref_player_controls_allow_gestures_in_panels),
                    )
                  },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.allow_in_panels"),
                )

                PreferenceDivider()

                val swapVolumeAndBrightness by preferences.swapVolumeAndBrightness.collectAsState()
                HapticSwitchPreference(
                  value = swapVolumeAndBrightness,
                  onValueChange = preferences.swapVolumeAndBrightness::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.SwapHoriz) },
                  title = { Text(stringResource(R.string.swap_the_volume_and_brightness_slider)) },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.gestures.swap_volume_brightness"),
                )

                PreferenceDivider()
              }

              val showLoadingCircle by preferences.showLoadingCircle.collectAsState()
              HapticSwitchPreference(
                value = showLoadingCircle,
                onValueChange = preferences.showLoadingCircle::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Refresh) },
                title = { Text(stringResource(R.string.pref_player_controls_show_loading_circle)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.loading_circle"),
              )

              PreferenceDivider()

              val showVignette by preferences.showVignette.collectAsState()
              HapticSwitchPreference(
                value = showVignette,
                onValueChange = preferences.showVignette::set,
                // The Glass theme never draws a vignette.
                enabled = !LocalGlass.current,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Vignette) },
                title = { Text(stringResource(R.string.pref_player_show_vignette)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_show_vignette_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.controls.vignette"),
              )
            }
          }
          // Display Section
          item {
            PreferenceSectionHeader(title = stringResource(R.string.pref_player_display), count = if (isTv) 1 else 3)
          }

          item {
            PreferenceCard {
              if (!isTv) {
                val showSystemStatusBar by preferences.showSystemStatusBar.collectAsState()
                HapticSwitchPreference(
                  value = showSystemStatusBar,
                  onValueChange = preferences.showSystemStatusBar::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.Smartphone) },
                  title = { Text(stringResource(R.string.pref_player_display_show_status_bar)) },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.display.status_bar"),
                )

                PreferenceDivider()

                val showSystemNavigationBar by preferences.showSystemNavigationBar.collectAsState()
                HapticSwitchPreference(
                  value = showSystemNavigationBar,
                  onValueChange = preferences.showSystemNavigationBar::set,
                  icon = { PreferenceRowIcon(icon = Icons.Outlined.PhoneAndroid) },
                  title = { Text("Show navigation bar with controls") },
                  modifier = Modifier.settingsHighlightTarget(highlightState, "player.display.navigation_bar"),
                )

                PreferenceDivider()
              }

              val reduceMotion by preferences.reduceMotion.collectAsState()
              HapticSwitchPreference(
                value = reduceMotion,
                onValueChange = preferences.reduceMotion::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Animation) },
                title = { Text(stringResource(R.string.pref_player_display_reduce_player_animation)) },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.display.reduce_animation"),
              )

              PreferenceDivider()

              val darkRoomComfort by preferences.darkRoomComfort.collectAsState()
              HapticSwitchPreference(
                value = darkRoomComfort,
                onValueChange = preferences.darkRoomComfort::set,
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Bedtime) },
                title = { Text(stringResource(R.string.pref_player_dark_room_comfort)) },
                summary = {
                  Text(
                    text = stringResource(R.string.pref_player_dark_room_comfort_summary),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                modifier = Modifier.settingsHighlightTarget(highlightState, "player.display.dark_room_comfort"),
              )
            }
          }
        }
      }
    }
  }
}

private fun formatSwipeSeekDuration(seconds: Int): String =
  if (seconds >= 60) {
    "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
  } else {
    "$seconds s"
  }
