package app.aryan447.mpvium.ui.preferences

import androidx.annotation.StringRes
import app.aryan447.mpvium.R
import app.aryan447.mpvium.presentation.Screen

/**
 * Represents a searchable preference item.
 * Used to index all preferences for the settings search feature.
 */
data class SearchablePreference(
    val key: String,
    @StringRes val titleRes: Int? = null,
    val title: String? = null,
    @StringRes val summaryRes: Int? = null,
    val summary: String? = null,
    val keywords: List<String> = emptyList(),
    val category: String,
    val screen: Screen,
)

/**
 * All searchable preferences indexed for settings search.
 */
object SearchablePreferences {
    val allPreferences: List<SearchablePreference> by lazy {
        buildList {
            // Top-level preferences
            add(SearchablePreference(
                key = "app.language",
                titleRes = R.string.pref_language_title,
                summaryRes = R.string.pref_language_summary,
                keywords = listOf("language", "locale", "translation", "region", "system language", "english", "spanish", "french", "german", "portuguese", "italian", "russian", "ukrainian", "polish", "turkish", "arabic", "hindi", "indonesian", "vietnamese", "chinese", "japanese", "korean"),
                category = "General",
                screen = PreferencesScreen,
            ))
            // Appearance preferences
            add(SearchablePreference(
                key = "appearance.theme",
                titleRes = R.string.pref_appearance_title,
                summaryRes = R.string.pref_appearance_summary,
                keywords = listOf("theme", "dark", "light", "amoled", "material you", "color", "appearance", "glass", "transparent", "blur", "cinema", "noir"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.app_icon",
                titleRes = R.string.pref_app_icon_title,
                summaryRes = R.string.pref_app_icon_summary,
                keywords = listOf("app icon", "icon", "logo", "portal", "prism", "classic", "launcher", "splash"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.amoled",
                titleRes = R.string.pref_appearance_amoled_mode_title,
                summaryRes = R.string.pref_appearance_amoled_mode_summary,
                keywords = listOf("amoled", "black", "dark", "oled", "pure black"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.pill_nav",
                titleRes = R.string.pref_appearance_pill_nav_title,
                summaryRes = R.string.pref_appearance_pill_nav_summary,
                keywords = listOf("pill", "floating", "navigation bar", "one ui", "rounded", "bottom bar"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.compact_nav",
                titleRes = R.string.pref_appearance_compact_nav_title,
                summaryRes = R.string.pref_appearance_compact_nav_summary,
                keywords = listOf("compact", "navigation bar", "pill", "short", "bottom bar", "hug"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.bottom_nav_labels",
                titleRes = R.string.pref_appearance_bottom_nav_labels_title,
                summaryRes = R.string.pref_appearance_bottom_nav_labels_summary,
                keywords = listOf("bottom", "navigation", "labels", "tabs", "text", "icons", "pill", "always", "selected", "never", "hide"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.bottom_nav_tabs",
                titleRes = R.string.pref_appearance_category_bottom_nav,
                summaryRes = R.string.pref_appearance_bottom_nav_tabs_summary,
                keywords = listOf("bottom", "navigation", "bar", "rail", "tabs", "home", "titles", "shows", "movies", "folders", "library", "hide", "remove", "customize"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.unified_titles_tab",
                titleRes = R.string.pref_appearance_unified_titles_tab_title,
                summaryRes = R.string.pref_appearance_unified_titles_tab_summary,
                keywords = listOf("titles", "shows", "movies", "unified", "tabs", "bottom", "navigation"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.unlimited_name_lines",
                titleRes = R.string.pref_appearance_unlimited_name_lines_title,
                summaryRes = R.string.pref_appearance_unlimited_name_lines_summary,
                keywords = listOf("name", "full", "truncate", "lines", "display"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.compact_folders",
                titleRes = R.string.pref_appearance_compact_folders_title,
                summaryRes = R.string.pref_appearance_compact_folders_summary,
                keywords = listOf("compact", "folders", "borderless", "list", "dense", "layout"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.show_unplayed_old_video_label",
                titleRes = R.string.pref_appearance_show_unplayed_old_video_label_title,
                summaryRes = R.string.pref_appearance_show_unplayed_old_video_label_summary,
                keywords = listOf("unplayed", "old", "label", "video", "new", "indicator"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.unplayed_old_video_days",
                titleRes = R.string.pref_appearance_unplayed_old_video_days_title,
                keywords = listOf("days", "old", "video", "threshold", "time"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.auto_scroll",
                titleRes = R.string.pref_appearance_auto_scroll_title,
                summaryRes = R.string.pref_appearance_auto_scroll_summary,
                keywords = listOf("scroll", "auto", "last played", "resume", "position"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.show_network_thumbnails",
                titleRes = R.string.pref_appearance_show_network_thumbnails_title,
                summaryRes = R.string.pref_appearance_show_network_thumbnails_summary,
                keywords = listOf("network", "thumbnail", "stream", "preview", "images"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.show_poster_ratings",
                titleRes = R.string.pref_appearance_show_poster_ratings_title,
                summaryRes = R.string.pref_appearance_show_poster_ratings_summary,
                keywords = listOf("rating", "ratings", "poster", "tmdb", "star", "score", "shows", "movies", "titles"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.spoiler_free_show_mode",
                titleRes = R.string.pref_appearance_spoiler_free_title,
                summaryRes = R.string.pref_appearance_spoiler_free_summary,
                keywords = listOf("spoiler", "blur", "hide", "unwatched", "episode", "synopsis", "shows"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.motion_preview",
                titleRes = R.string.pref_appearance_motion_preview_title,
                summaryRes = R.string.pref_appearance_motion_preview_summary,
                keywords = listOf("motion", "preview", "focus", "long press", "tv", "hover", "thumbnail"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.show_speed_binge",
                titleRes = R.string.pref_appearance_show_speed_binge_title,
                summaryRes = R.string.pref_appearance_show_speed_binge_summary,
                keywords = listOf("speed", "binge", "dial", "grid", "home", "last played", "resume", "shows", "movies"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.show_featured_hero",
                titleRes = R.string.pref_appearance_show_featured_hero_title,
                summaryRes = R.string.pref_appearance_show_featured_hero_summary,
                keywords = listOf("featured", "hero", "banner", "home", "spotlight", "hide", "remove"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.home_sections",
                titleRes = R.string.pref_appearance_category_home,
                summaryRes = R.string.pref_appearance_home_sections_summary,
                keywords = listOf("home", "sections", "reorder", "order", "continue watching", "up next", "recently added", "hide", "show", "customize"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))

            // Layout preferences
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.PLAYER_LAYOUT,
                titleRes = R.string.pref_player_layout_style_title,
                summaryRes = R.string.pref_player_layout_style_summary,
                keywords = listOf("layout", "classic", "modern", "minimal", "cinema", "glass", "pill", "style", "flat", "controls"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.LAYOUT,
                titleRes = R.string.pref_layout_title,
                summaryRes = R.string.pref_layout_summary,
                keywords = listOf("layout", "controls", "buttons", "player", "customize", "arrange"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.TOP_RIGHT,
                titleRes = R.string.pref_layout_top_right_controls,
                keywords = listOf("controls", "top", "right", "landscape", "buttons"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.BOTTOM_RIGHT,
                titleRes = R.string.pref_layout_bottom_right_controls,
                keywords = listOf("controls", "bottom", "right", "landscape", "buttons"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.BOTTOM_LEFT,
                titleRes = R.string.pref_layout_bottom_left_controls,
                keywords = listOf("controls", "bottom", "left", "landscape", "buttons"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.PORTRAIT_BOTTOM,
                titleRes = R.string.pref_layout_portrait_bottom_controls,
                keywords = listOf("controls", "portrait", "bottom", "buttons"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.COLORS,
                titleRes = R.string.pref_player_colors_title,
                summaryRes = R.string.pref_player_colors_summary_off,
                keywords = listOf("player", "colors", "theme", "buttons", "seekbar", "sliders", "full"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.BUTTONS_BACKGROUND,
                titleRes = R.string.pref_appearance_player_buttons_background_title,
                summaryRes = R.string.pref_appearance_player_buttons_background_summary,
                keywords = listOf("background", "buttons", "circle", "controls", "transparent", "player"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(
              SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.REDUCE_BOTTOM_PADDING,
                titleRes = R.string.pref_appearance_reduce_bottom_padding_title,
                summaryRes = R.string.pref_appearance_reduce_bottom_padding_summary_off,
                keywords = listOf("bottom", "padding", "spacing", "margin", "seekbar", "controls", "compact", "tv", "player"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
              ),
            )
            add(
              SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.SKIP_BUTTONS,
                titleRes = R.string.pref_appearance_skip_buttons_title,
                summaryRes = R.string.pref_appearance_skip_buttons_summary_off,
                keywords = listOf("previous", "next", "skip", "seek", "10", "seconds", "rewind", "forward", "buttons", "modern", "player"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
              ),
            )
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.HIDE_DELAY,
                titleRes = R.string.pref_player_display_hide_player_control_time,
                keywords = listOf("time", "hide", "controls", "disappear", "timeout", "delay", "ms", "automatic", "never"),
                category = "Behavior",
                screen = PlayerControlsPreferencesScreen,
            ))
            add(SearchablePreference(
                key = SettingsEntryKeys.PlayerControls.THUMB_ARC,
                titleRes = R.string.pref_thumb_arc_title,
                keywords = listOf("thumb", "arc", "radial", "one-handed", "quick", "menu", "corner"),
                category = "Appearance",
                screen = PlayerControlsPreferencesScreen,
            ))

            // Player preferences
            add(SearchablePreference(
                key = "player.general",
                titleRes = R.string.pref_player,
                summaryRes = R.string.pref_player_summary,
                keywords = listOf("player", "orientation", "gestures", "controls", "playback"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.orientation",
                titleRes = R.string.pref_player_orientation,
                keywords = listOf("orientation", "landscape", "portrait", "rotate", "screen"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.save_position_on_quit",
                titleRes = R.string.pref_player_save_position_on_quit,
                keywords = listOf("save", "position", "resume", "remember", "progress"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.save_position_interval",
                titleRes = R.string.pref_player_save_position_interval,
                keywords = listOf("save", "position", "interval", "checkpoint", "timer", "frequency"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.time_aware_resume_rewind",
                titleRes = R.string.pref_player_time_aware_resume_rewind,
                keywords = listOf("resume", "rewind", "context", "last", "watched", "step back"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.close_after_eof",
                titleRes = R.string.pref_player_close_after_eof,
                keywords = listOf("close", "end", "playback", "quit", "finish"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.remember_brightness",
                titleRes = R.string.pref_player_remember_brightness,
                keywords = listOf("brightness", "remember", "display", "screen"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.autoplay",
                titleRes = R.string.pref_autoplay_title,
                summaryRes = R.string.pref_autoplay_summary,
                keywords = listOf("autoplay", "playlist", "next", "previous", "folder", "navigation"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.autoplay_next",
                titleRes = R.string.pref_autoplay_next_video_title,
                summaryRes = R.string.pref_autoplay_next_video_summary,
                keywords = listOf("autoplay", "next", "video", "auto", "advance", "continuous"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.episode_header",
                titleRes = R.string.pref_player_episode_header,
                summaryRes = R.string.pref_player_episode_header_summary_on,
                keywords = listOf("episode", "clean", "title", "season", "filename", "header", "movie", "year"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.title_logo",
                titleRes = R.string.pref_player_title_logo_title,
                summaryRes = R.string.pref_player_title_logo_summary,
                keywords = listOf("logo", "title", "player", "artwork", "font", "clearlogo"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.content_rating",
                titleRes = R.string.pref_player_content_rating_title,
                summaryRes = R.string.pref_player_content_rating_summary,
                keywords = listOf("content", "rating", "maturity", "age", "certification", "parental", "player"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.auto_pip",
                titleRes = R.string.pref_auto_pip_title,
                summaryRes = R.string.pref_auto_pip_summary,
                keywords = listOf("pip", "picture", "auto", "navigation", "home", "back"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.seek_splash_ovals",
                titleRes = R.string.show_splash_ovals_on_double_tap_to_seek,
                keywords = listOf("oval", "circle", "double tap", "seek", "visual", "feedback"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.seek_show_time",
                titleRes = R.string.show_time_on_double_tap_to_seek,
                keywords = listOf("time", "double tap", "seek", "overlay", "timestamp"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.use_precise_seeking",
                titleRes = R.string.pref_player_use_precise_seeking,
                keywords = listOf("precise", "seek", "keyframes", "accurate", "navigation"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.seek_undo",
                titleRes = R.string.pref_player_accidental_seek_undo,
                keywords = listOf("undo", "accidental", "seek", "jump", "pill", "revert"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.skip_intro_enabled",
                titleRes = R.string.pref_player_skip_intro_enabled_title,
                summaryRes = R.string.pref_player_skip_intro_enabled_summary,
                keywords = listOf("skip", "intro", "recap", "opening", "chapter", "prompt"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.next_episode_enabled",
                titleRes = R.string.pref_player_next_episode_enabled_title,
                summaryRes = R.string.pref_player_next_episode_enabled_summary,
                keywords = listOf("next", "episode", "ending", "outro", "credits", "skip", "prompt"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.brightness",
                titleRes = R.string.pref_player_gestures_brightness,
                keywords = listOf("brightness", "gesture", "swipe", "display", "control"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.volume",
                titleRes = R.string.pref_player_gestures_volume,
                keywords = listOf("volume", "gesture", "swipe", "audio", "sound"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.precise_volume",
                titleRes = R.string.pref_player_use_precise_volume,
                summaryRes = R.string.pref_player_use_precise_volume_summary,
                keywords = listOf("precise", "volume", "gesture", "percent", "fine", "step", "audio"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.pinch_to_zoom",
                titleRes = R.string.pref_player_gestures_pinch_to_zoom,
                keywords = listOf("zoom", "pinch", "gesture", "scale", "crop", "video"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.pinch_to_resize_subtitles",
                titleRes = R.string.pref_player_gestures_pinch_to_resize_subtitles,
                summaryRes = R.string.pref_player_gestures_pinch_to_resize_subtitles_summary,
                keywords = listOf("subtitle", "pinch", "resize", "scale", "font", "gesture", "reset"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.horizontal_swipe_to_seek",
                titleRes = R.string.pref_player_gestures_horizontal_swipe_to_seek,
                keywords = listOf("horizontal", "swipe", "seek", "gesture", "left", "right"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.trackpad",
                titleRes = R.string.pref_player_gestures_trackpad_title,
                summaryRes = R.string.pref_player_gestures_trackpad_summary,
                keywords = listOf("trackpad", "touchpad", "two-finger", "swipe", "scroll", "mouse", "gesture"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.horizontal_swipe_speed",
                titleRes = R.string.pref_player_gestures_horizontal_swipe_speed,
                summaryRes = R.string.pref_player_gestures_horizontal_swipe_speed_summary,
                keywords = listOf("horizontal", "swipe", "seek", "speed", "seconds", "centimetre", "centimeter", "distance", "sensitivity", "precise"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.full_swipe",
                titleRes = R.string.pref_player_gestures_full_swipe,
                summaryRes = R.string.pref_player_gestures_full_swipe_summary,
                keywords = listOf("full", "swipe", "seek", "three", "minutes", "whole", "video", "end", "distance", "tablet"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.swipe_sensitivity",
                titleRes = R.string.pref_player_gestures_vertical_swipe_sensitivity,
                summaryRes = R.string.pref_player_gestures_vertical_swipe_sensitivity_summary,
                keywords = listOf("vertical", "swipe", "sensitivity", "volume", "brightness", "gesture"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.hold_action",
                titleRes = R.string.pref_player_gestures_hold_action,
                summaryRes = R.string.pref_player_gestures_hold_action_summary,
                keywords = listOf("hold", "gesture", "action", "speed", "brightness", "volume", "long press"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.hold_speed",
                titleRes = R.string.pref_player_gestures_hold_for_multiple_speed,
                keywords = listOf("hold", "speed", "multiple", "playback", "tempo", "rate"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.dynamic_speed_overlay",
                titleRes = R.string.pref_dynamic_speed_overlay_title,
                summaryRes = R.string.pref_dynamic_speed_overlay_summary,
                keywords = listOf("dynamic", "speed", "overlay", "control", "hold", "swipe"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.allow_in_panels",
                titleRes = R.string.pref_player_controls_allow_gestures_in_panels,
                keywords = listOf("gestures", "panels", "controls", "overlay", "enable"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.gestures.swap_volume_brightness",
                titleRes = R.string.swap_the_volume_and_brightness_slider,
                keywords = listOf("swap", "volume", "brightness", "slider", "left", "right"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.controls.loading_circle",
                titleRes = R.string.pref_player_controls_show_loading_circle,
                keywords = listOf("loading", "circle", "indicator", "buffer", "progress"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.controls.vignette",
                titleRes = R.string.pref_player_show_vignette,
                summaryRes = R.string.pref_player_show_vignette_summary,
                keywords = listOf("vignette", "gradient", "scrim", "dim", "background", "controls"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.display.status_bar",
                titleRes = R.string.pref_player_display_show_status_bar,
                keywords = listOf("status bar", "navigation", "system", "show", "hide", "immersive"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.display.navigation_bar",
                titleRes = R.string.pref_show_navigation_bar_title,
                keywords = listOf("navigation bar", "controls", "system", "show", "hide"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.display.reduce_animation",
                titleRes = R.string.pref_player_display_reduce_player_animation,
                keywords = listOf("reduce", "animation", "motion", "performance", "smooth"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "player.display.dark_room_comfort",
                titleRes = R.string.pref_player_dark_room_comfort,
                keywords = listOf("dark", "room", "comfort", "night", "dim", "luminance", "subtitles", "hud"),
                category = "Player",
                screen = PlayerPreferencesScreen,
            ))

            // Gesture preferences
            add(SearchablePreference(
                key = "gestures.general",
                titleRes = R.string.pref_gesture,
                summaryRes = R.string.pref_gesture_summary,
                keywords = listOf("gesture", "double tap", "swipe", "media controls", "touch"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.double_tap_seek_duration",
                titleRes = R.string.pref_player_double_tap_seek_duration,
                keywords = listOf("seek", "duration", "double tap", "time", "seconds"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.double_tap_seek_area_width",
                titleRes = R.string.pref_double_tap_seek_area_width_title,
                summaryRes = R.string.pref_double_tap_seek_area_width_summary,
                keywords = listOf("area", "width", "double tap", "seek", "region", "percent"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.double_tap_left",
                titleRes = R.string.pref_gesture_double_tap_left_title,
                keywords = listOf("double tap", "left", "seek", "backward", "rewind"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.double_tap_center",
                titleRes = R.string.pref_gesture_double_tap_center_title,
                keywords = listOf("double tap", "center", "play", "pause", "action"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.double_tap_right",
                titleRes = R.string.pref_gesture_double_tap_right_title,
                keywords = listOf("double tap", "right", "seek", "forward", "advance"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.single_tap_center",
                titleRes = R.string.pref_gesture_use_single_tap_for_center_title,
                summaryRes = R.string.pref_gesture_use_single_tap_for_center_summary,
                keywords = listOf("single", "tap", "center", "play", "pause"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.media_previous",
                titleRes = R.string.pref_gesture_media_previous,
                keywords = listOf("media", "previous", "gesture", "control", "backward"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.media_play",
                titleRes = R.string.pref_gesture_media_play,
                keywords = listOf("media", "play", "pause", "gesture", "control"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.media_next",
                titleRes = R.string.pref_gesture_media_next,
                keywords = listOf("media", "next", "gesture", "control", "forward"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "gestures.tv_clarify_key",
                titleRes = R.string.pref_gesture_tv_clarify_title,
                keywords = listOf("clarify", "rewind", "subtitles", "what did they say", "remote", "tv"),
                category = "Gestures",
                screen = GesturePreferencesScreen,
            ))
            add(SearchablePreference(
                key = "appearance.tap_thumbnail_to_select",
                titleRes = R.string.pref_gesture_tap_thumbnail_to_select_title,
                summaryRes = R.string.pref_gesture_tap_thumbnail_to_select_summary,
                keywords = listOf("thumbnail", "tap", "select", "play", "preview"),
                category = "Appearance",
                screen = AppearancePreferencesScreen,
            ))

            // Folder preferences
            add(SearchablePreference(
                key = "folders.general",
                titleRes = R.string.pref_folders_title,
                summaryRes = R.string.pref_folders_summary,
                keywords = listOf("folders", "blacklist", "whitelist", "allow", "only", "hide", "exclude", "manage"),
                category = "Folders",
                screen = FoldersPreferencesScreen,
            ))

            // Decoder preferences
            add(SearchablePreference(
                key = "decoder.general",
                titleRes = R.string.pref_decoder,
                summaryRes = R.string.pref_decoder_summary,
                keywords = listOf("decoder", "hardware", "gpu", "debanding", "video"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.engine",
                titleRes = R.string.pref_playback_engine,
                summaryRes = R.string.pref_playback_engine_summary,
                keywords = listOf("media3", "exoplayer", "dolby", "vision", "native", "engine", "mpv"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.default",
                titleRes = R.string.pref_decoder_default_title,
                summaryRes = R.string.pref_decoder_default_summary,
                keywords = listOf(
                    "default", "decoder", "hardware", "software", "hw", "hw+", "auto",
                    "acceleration", "gpu",
                ),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.gpu_next",
                titleRes = R.string.pref_decoder_gpu_next_title,
                summaryRes = R.string.pref_decoder_gpu_next_summary,
                keywords = listOf("gpu", "next", "rendering", "backend", "vulkan", "opengl"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.vulkan",
                titleRes = R.string.pref_decoder_vulkan_title,
                summaryRes = R.string.pref_decoder_vulkan_summary,
                keywords = listOf("vulkan", "gpu", "rendering", "graphics", "api", "performance"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.debanding",
                titleRes = R.string.pref_decoder_debanding_title,
                keywords = listOf("deband", "banding", "gradient", "visual", "quality"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.yuv420p",
                titleRes = R.string.pref_decoder_yuv420p_title,
                summaryRes = R.string.pref_decoder_yuv420p_summary,
                keywords = listOf("yuv420p", "chroma", "subsampling", "format", "compatibility"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.anime4k",
                titleRes = R.string.pref_anime4k_title,
                summaryRes = R.string.pref_anime4k_summary,
                keywords = listOf("anime4k", "upscale", "shader", "anime", "upscale"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "decoder.shader_peek",
                titleRes = R.string.pref_decoder_shader_peek_title,
                summaryRes = R.string.pref_decoder_shader_peek_summary,
                keywords = listOf("upscale", "suggest", "shader", "anime4k", "peek", "button"),
                category = "Decoder",
                screen = DecoderPreferencesScreen,
            ))

            // Subtitle preferences
            add(SearchablePreference(
                key = "subtitles.general",
                titleRes = R.string.pref_subtitles,
                summaryRes = R.string.pref_subtitles_summary,
                keywords = listOf("subtitles", "subs", "language", "fonts", "text", "wyzie", "subdl", "subsource"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.search",
                titleRes = R.string.pref_subtitle_search_title,
                summaryRes = R.string.pref_subtitle_search_summary,
                keywords = listOf("subtitle", "search", "online", "download", "wyzie", "subdl", "subs", "subsource"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.preferred_languages",
                titleRes = R.string.pref_preferred_languages,
                keywords = listOf("language", "preferred", "subtitle", "audio", "locale", "code"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.autoload",
                titleRes = R.string.pref_subtitles_autoload_title,
                summaryRes = R.string.pref_subtitles_autoload_summary,
                keywords = listOf("autoload", "automatic", "subtitles", "external", "load"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.scope",
                titleRes = R.string.pref_subtitles_scope_title,
                summaryRes = R.string.pref_subtitles_scope_global_summary,
                keywords = listOf("subtitle", "scope", "profile", "per-title", "show", "movie", "position", "scale"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.override_ass",
                titleRes = R.string.player_sheets_sub_override_ass,
                summaryRes = R.string.player_sheets_sub_override_ass_subtitle,
                keywords = listOf("ass", "override", "subtitle", "ssa", "format", "style"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.scale_by_window",
                titleRes = R.string.player_sheets_sub_scale_by_window,
                summaryRes = R.string.player_sheets_sub_scale_by_window_summary,
                keywords = listOf("scale", "window", "subtitle", "size", "resize", "fit"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.auto_position",
                titleRes = R.string.pref_subtitles_auto_position_title,
                summaryRes = R.string.pref_subtitles_auto_position_summary,
                keywords = listOf("subtitle", "position", "seekbar", "overlap", "controls", "auto", "move"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.mute_aware_captions",
                titleRes = R.string.pref_subtitles_mute_aware_title,
                summaryRes = R.string.pref_subtitles_mute_aware_summary,
                keywords = listOf("subtitle", "mute", "volume", "zero", "auto", "captions"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.fonts_dir",
                titleRes = R.string.pref_subtitles_fonts_dir,
                keywords = listOf("fonts", "directory", "subtitle", "custom", "folder"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "subtitles.explain_translation_lang",
                titleRes = R.string.pref_explain_translation_lang_title,
                summaryRes = R.string.pref_explain_translation_lang_summary,
                keywords = listOf("explain", "translation", "language", "dictionary", "word", "meaning"),
                category = "Subtitles",
                screen = SubtitlesPreferencesScreen,
            ))

            // Audio preferences
            add(SearchablePreference(
                key = "audio.general",
                titleRes = R.string.pref_audio,
                summaryRes = R.string.pref_audio_summary,
                keywords = listOf("audio", "language", "channels", "pitch", "sound"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.preferred_languages",
                titleRes = R.string.pref_preferred_languages,
                keywords = listOf("language", "preferred", "subtitle", "audio", "locale", "code"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.pitch_correction",
                titleRes = R.string.pref_audio_pitch_correction_title,
                summaryRes = R.string.pref_audio_pitch_correction_summary,
                keywords = listOf("pitch", "correction", "speed", "audio", "sound"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.volume_normalization",
                titleRes = R.string.pref_audio_volume_normalization_title,
                summaryRes = R.string.pref_audio_volume_normalization_summary,
                keywords = listOf("volume", "normalization", "loudness", "audio", "sound"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.night_dialogue_boost",
                titleRes = R.string.pref_audio_night_dialogue_title,
                summaryRes = R.string.pref_audio_night_dialogue_summary,
                keywords = listOf("night", "dialogue", "boost", "drc", "compression", "clear", "voice"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.background_playback",
                titleRes = R.string.background_playback_title,
                keywords = listOf("background", "playback", "audio", "service", "music"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.channels",
                titleRes = R.string.pref_audio_channels,
                keywords = listOf("channels", "audio", "stereo", "surround", "output", "sound"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.volume_boost_cap",
                titleRes = R.string.pref_audio_volume_boost_cap,
                keywords = listOf("volume", "boost", "cap", "maximum", "amplify"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.volume_step",
                titleRes = R.string.pref_audio_volume_step_title,
                summaryRes = R.string.pref_audio_volume_step_summary,
                keywords = listOf("volume", "step", "button", "keys", "increment"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.volume_min_limit",
                titleRes = R.string.pref_audio_volume_min_limit_title,
                summaryRes = R.string.pref_audio_volume_min_limit_summary,
                keywords = listOf("volume", "minimum", "limit", "floor", "quiet"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "audio.volume_max_limit",
                titleRes = R.string.pref_audio_volume_max_limit_title,
                summaryRes = R.string.pref_audio_volume_max_limit_summary,
                keywords = listOf("volume", "maximum", "limit", "ceiling", "loud", "cap"),
                category = "Audio",
                screen = AudioPreferencesScreen,
            ))

            // Advanced preferences
            add(SearchablePreference(
                key = "advanced.general",
                titleRes = R.string.pref_advanced,
                summaryRes = R.string.pref_advanced_summary,
                keywords = listOf("advanced", "mpv", "config", "logs", "debug"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.export_settings",
                titleRes = R.string.pref_export_settings_title,
                summaryRes = R.string.pref_export_settings_summary,
                keywords = listOf("export", "backup", "settings", "xml", "save"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.import_settings",
                titleRes = R.string.pref_import_settings_title,
                summaryRes = R.string.pref_import_settings_summary,
                keywords = listOf("import", "restore", "settings", "xml", "load"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.mpv_conf_storage_location",
                titleRes = R.string.pref_advanced_mpv_conf_storage_location,
                keywords = listOf("storage", "location", "directory", "folder", "config"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.mpv_conf",
                titleRes = R.string.pref_advanced_mpv_conf,
                keywords = listOf("mpv", "conf", "config", "configuration", "settings"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.input_conf",
                titleRes = R.string.pref_advanced_input_conf,
                keywords = listOf("input", "conf", "keybindings", "shortcuts", "keys", "controls"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.mpv_conf_ownership",
                titleRes = R.string.pref_advanced_mpv_conf_ownership,
                keywords = listOf("mpv", "conf", "ownership", "override", "own", "options", "renderer", "decoder", "shaders", "filters", "subtitles", "audio"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.enable_recently_played",
                titleRes = R.string.pref_advanced_enable_recently_played_title,
                summaryRes = R.string.pref_advanced_enable_recently_played_summary,
                keywords = listOf("recently", "played", "history", "enable", "track"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.clear_playback_history",
                titleRes = R.string.pref_advanced_clear_playback_history,
                keywords = listOf("clear", "history", "playback", "reset", "delete"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.clear_config_cache",
                titleRes = R.string.pref_clear_config_cache_title,
                summaryRes = R.string.pref_clear_config_cache_summary,
                keywords = listOf("clear", "config", "cache", "mpv", "settings"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.clear_thumbnail_cache",
                titleRes = R.string.pref_clear_thumbnail_cache_title,
                summaryRes = R.string.pref_clear_thumbnail_cache_summary,
                keywords = listOf("clear", "thumbnail", "cache", "preview", "images"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.clear_fonts_cache",
                titleRes = R.string.pref_advanced_clear_fonts_cache,
                keywords = listOf("clear", "fonts", "cache", "reset"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.verbose_logging",
                titleRes = R.string.pref_advanced_verbose_logging_title,
                summaryRes = R.string.pref_advanced_verbose_logging_summary,
                keywords = listOf("verbose", "logging", "debug", "output"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.dump_logs",
                titleRes = R.string.pref_advanced_dump_logs_title,
                summaryRes = R.string.pref_advanced_dump_logs_summary,
                keywords = listOf("logs", "debug", "dump", "share", "export"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.lean_seek_cache",
                titleRes = R.string.pref_advanced_lean_seek_cache_title,
                summaryRes = R.string.pref_advanced_lean_seek_cache_summary_off,
                keywords = listOf("lean", "seek", "cache", "demuxer", "ram", "buffer", "fast", "scrub"),
                category = "Advanced",
                screen = AdvancedPreferencesScreen,
            ))
            add(SearchablePreference(
                key = "advanced.custom_buttons",
                titleRes = R.string.pref_custom_buttons_title,
                summaryRes = R.string.pref_custom_buttons_summary,
                keywords = listOf("custom", "lua", "buttons", "scripts", "commands", "mpv", "script-binding", "overlay"),
                category = "Advanced",
                screen = CustomButtonsScreen,
            ))

            // About
            add(SearchablePreference(
                key = "about.general",
                titleRes = R.string.pref_about_title,
                summaryRes = R.string.pref_about_summary,
                keywords = listOf("about", "version", "licenses", "acknowledgments", "info", "app"),
                category = "About",
                screen = AboutScreen,
            ))
            add(SearchablePreference(
                key = "about.support",
                titleRes = R.string.pref_about_support_title,
                summaryRes = R.string.pref_about_support_summary,
                keywords = listOf("support", "donate", "coffee", "star", "github"),
                category = "About",
                screen = AboutScreen,
            ))
            add(SearchablePreference(
                key = "about.announcements",
                titleRes = R.string.pref_announcements_title,
                summaryRes = R.string.pref_announcements_summary_enabled,
                keywords = listOf("announcements", "notifications", "updates", "news", "gist", "episodes"),
                category = "About",
                screen = AboutScreen,
            ))
            add(SearchablePreference(
                key = "about.notification_interval",
                titleRes = R.string.pref_notifications_interval_title,
                summaryRes = R.string.pref_notifications_interval_6h,
                keywords = listOf("notifications", "frequency", "interval", "6 hours", "12 hours", "24 hours", "never", "schedule"),
                category = "About",
                screen = AboutScreen,
            ))
        }
    }

    /**
     * Search preferences by query.
     * Simple case-insensitive search against title, summary, keywords, and category.
     */
    fun search(query: String, getStringRes: (Int) -> String): List<SearchablePreference> {
        if (query.isBlank()) return emptyList()

        val normalizedQuery = query.lowercase().trim()

        return allPreferences.filter { pref ->
            val title = (if (pref.titleRes != null) getStringRes(pref.titleRes) else pref.title ?: "").lowercase()
            val summary = (if (pref.summaryRes != null) getStringRes(pref.summaryRes) else pref.summary ?: "").lowercase()
            val keywords = pref.keywords.joinToString(" ").lowercase()
            val category = pref.category.lowercase()

            title.contains(normalizedQuery) ||
                    summary.contains(normalizedQuery) ||
                    keywords.contains(normalizedQuery) ||
                    category.contains(normalizedQuery)
        }
    }
}
