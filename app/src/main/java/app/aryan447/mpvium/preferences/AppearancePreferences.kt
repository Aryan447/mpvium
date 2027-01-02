package app.aryan447.mpvium.preferences

import androidx.annotation.StringRes
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.CustomTheme
import app.aryan447.mpvium.ui.theme.DarkMode
import app.aryan447.mpvium.ui.theme.decodeCustomThemes
import app.aryan447.mpvium.ui.theme.encodeCustomThemes
import app.aryan447.mpvium.utils.announcement.EpisodeSubscription
import app.aryan447.mpvium.utils.announcement.NotificationCheckInterval
import app.aryan447.mpvium.utils.announcement.NotificationItem
import kotlinx.serialization.json.Json

enum class BottomNavLabels(@param:StringRes val titleRes: Int) {
  Always(R.string.pref_appearance_bottom_nav_labels_always),
  Selected(R.string.pref_appearance_bottom_nav_labels_selected),
  Never(R.string.pref_appearance_bottom_nav_labels_never),
}

class AppearancePreferences(
  preferenceStore: PreferenceStore,
) {
  val darkMode = preferenceStore.getEnum("dark_mode", DarkMode.System)
  val appTheme = preferenceStore.getEnum("app_theme", AppTheme.Aura)
  val appIcon = preferenceStore.getEnum("app_icon", AppIcon.PORTAL)
  val customThemes =
    preferenceStore.getObject(
      "custom_themes",
      emptyList<CustomTheme>(),
      serializer = { encodeCustomThemes(it) },
      deserializer = { decodeCustomThemes(it) },
    )
  val selectedCustomThemeId = preferenceStore.getString("selected_custom_theme_id", "")
  val amoledMode = preferenceStore.getBoolean("amoled_mode", true)
  val playerFullColors = preferenceStore.getBoolean("full_player_colors", false)
  val playerLayout =
    preferenceStore.getObject(
      "player_layout",
      PlayerLayout.MODERN,
      serializer = { it.name },
      deserializer = { PlayerLayout.fromString(it) },
    )
  val pillNavigationBar = preferenceStore.getBoolean("pill_navigation_bar", true)
  val compactNavigationBar = preferenceStore.getBoolean("compact_navigation_bar", true)
  val bottomNavLabels = preferenceStore.getEnum("bottom_nav_labels", BottomNavLabels.Selected)
  val unifiedTitlesTab = preferenceStore.getBoolean("unified_titles_tab", true)

  init {
    val allPrefs = preferenceStore.getAll()
    if (allPrefs.containsKey("show_bottom_nav_labels")) {
      val legacyValue = allPrefs["show_bottom_nav_labels"] as? Boolean ?: true
      if (!bottomNavLabels.isSet()) {
        bottomNavLabels.set(
          if (legacyValue) BottomNavLabels.Always else BottomNavLabels.Never,
        )
      }
      preferenceStore.getBoolean("show_bottom_nav_labels", true).delete()
    }
  }
  val bottomNavTabs =
    preferenceStore.getStringSet(
      "bottom_nav_tabs",
      app.aryan447.mpvium.ui.browser.MainTab.defaultKeys,
    )
  val onboardingCompleted = preferenceStore.getBoolean("onboarding_completed", false)
  val lastSeenChangelogVersion = preferenceStore.getString("last_seen_changelog_version", "")
  val announcementsEnabled = preferenceStore.getBoolean("announcements_enabled", true)
  val notificationPermissionPrompted = preferenceStore.getBoolean("notification_permission_prompted", false)
  val notificationCheckInterval = preferenceStore.getEnum(
    "notification_check_interval",
    NotificationCheckInterval.Every6Hours,
  )
  val seenAnnouncementIds = preferenceStore.getStringSet("seen_announcement_ids", emptySet())

  private val notificationJson = Json { ignoreUnknownKeys = true }

  val notificationInbox = preferenceStore.getObject(
    key = "notification_inbox",
    defaultValue = emptyList<NotificationItem>(),
    serializer = { notificationJson.encodeToString(it) },
    deserializer = { raw ->
      runCatching { notificationJson.decodeFromString<List<NotificationItem>>(raw) }
        .getOrDefault(emptyList())
    },
  )

  val episodeSubscriptions = preferenceStore.getObject(
    key = "episode_subscriptions",
    defaultValue = emptyList<EpisodeSubscription>(),
    serializer = { notificationJson.encodeToString(it) },
    deserializer = { raw ->
      runCatching { notificationJson.decodeFromString<List<EpisodeSubscription>>(raw) }
        .getOrDefault(emptyList())
    },
  )

  fun addNotificationsToInbox(items: List<NotificationItem>) {
    if (items.isEmpty()) return
    val existing = notificationInbox.get()
    val existingIds = existing.mapTo(HashSet()) { it.id }
    val fresh = items.filter { it.id !in existingIds }
    if (fresh.isEmpty()) return
    notificationInbox.set(fresh + existing)
  }

  fun deleteNotificationFromInbox(id: String) {
    val updated = notificationInbox.get().filterNot { it.id == id }
    notificationInbox.set(updated)
  }

  fun clearNotificationInbox() {
    notificationInbox.set(emptyList())
  }

  fun markAllNotificationsRead() {
    val current = notificationInbox.get()
    if (current.any { !it.isRead }) {
      notificationInbox.set(current.map { if (it.isRead) it else it.copy(isRead = true) })
    }
  }

  fun subscribeToSeries(subscription: EpisodeSubscription) {
    val updated = episodeSubscriptions.get()
      .filterNot { it.seriesId == subscription.seriesId }
    episodeSubscriptions.set(listOf(subscription) + updated)
  }

  fun unsubscribeFromSeries(seriesId: String) {
    val updated = episodeSubscriptions.get().filterNot { it.seriesId == seriesId }
    episodeSubscriptions.set(updated)
  }

  fun updateEpisodeSubscriptionProgress(seriesId: String, season: Int, episode: Int) {
    val updated = episodeSubscriptions.get().map { sub ->
      if (sub.seriesId == seriesId) {
        sub.copy(lastNotifiedSeason = season, lastNotifiedEpisode = episode)
      } else {
        sub
      }
    }
    episodeSubscriptions.set(updated)
  }
  val unlimitedNameLines = preferenceStore.getBoolean("unlimited_name_lines", false)
  val playerButtonsBackground = preferenceStore.getBoolean("player_buttons_background", false)
  val reduceBottomPadding = preferenceStore.getString("reduce_bottom_padding", "")

  // Modern layout: previous/next beside play/pause instead of the 10-second seek buttons.
  val modernSkipButtons = preferenceStore.getBoolean("modern_skip_buttons", false)

  @Deprecated("Use playerButtonsBackground instead")
  val hidePlayerButtonsBackground = preferenceStore.getBoolean("hide_player_buttons_background", false)
  val showUnplayedOldVideoLabel = preferenceStore.getBoolean("show_unplayed_old_video_label", true)
  val unplayedOldVideoDays = preferenceStore.getInt("unplayed_old_video_days", 7)
  val showNetworkThumbnails = preferenceStore.getBoolean("show_network_thumbnails", false)
  val showDetailPoster = preferenceStore.getBoolean("show_detail_poster", true)
  val showPosterRatings = preferenceStore.getBoolean("show_poster_ratings", false)
  val spoilerFreeShowMode = preferenceStore.getBoolean("spoiler_free_show_mode", false)
  val spoilerFreeSeriesOverrides = preferenceStore.getStringSet("spoiler_free_series_overrides", emptySet())
  val motionPreviewEnabled = preferenceStore.getBoolean("motion_preview_enabled", true)

  fun isSpoilerFreeForSeries(seriesKey: String): Boolean {
    val overrides = spoilerFreeSeriesOverrides.get()
    return when {
      "$seriesKey:true" in overrides -> true
      "$seriesKey:false" in overrides -> false
      else -> spoilerFreeShowMode.get()
    }
  }

  fun setSpoilerFreeForSeries(seriesKey: String, enabled: Boolean) {
    val updated = spoilerFreeSeriesOverrides.get()
      .filterNot { it == "$seriesKey:true" || it == "$seriesKey:false" }
      .toMutableSet()
    updated.add("$seriesKey:$enabled")
    spoilerFreeSeriesOverrides.set(updated)
  }
  val showSpeedBinge = preferenceStore.getBoolean("show_speed_binge", false)
  val showFeaturedHero = preferenceStore.getBoolean("show_featured_hero", true)
  val homeSectionOrder = preferenceStore.getString("home_section_order", HomeSection.defaultOrderCsv)
  val showContinueWatching = preferenceStore.getBoolean("show_continue_watching", false)
  val showContinueListening = preferenceStore.getBoolean("show_continue_listening", false)
  val showUpNext = preferenceStore.getBoolean("show_up_next", false)
  val showRecentlyAdded = preferenceStore.getBoolean("show_recently_added", false)
  val showShowsSection = preferenceStore.getBoolean("show_shows_section", true)
  val showMoviesSection = preferenceStore.getBoolean("show_movies_section", false)
  val showFoldersSection = preferenceStore.getBoolean("show_folders_section", true)
  val seekbarStyle = preferenceStore.getEnum("seekbar_style", SeekbarStyle.Wavy)
  val modernSeekbarStyle = preferenceStore.getEnum("modern_seekbar_style", SeekbarStyle.Standard)
  val chaptersInSeekbar = preferenceStore.getBoolean("chapters_in_seekbar", false)
  val volumeSliderStyle = preferenceStore.getEnum("volume_slider_style", SeekbarStyle.Standard)
  val brightnessSliderStyle = preferenceStore.getEnum("brightness_slider_style", SeekbarStyle.Standard)

  val topLeftControls =
    preferenceStore.getString(
      "top_left_controls",
      "BACK_ARROW,VIDEO_TITLE",
    )

  // Sane-defaults layout: only everyday controls on the bars. Everything
  // else stays one tap away in More > Pro controls or the layout editor.
  val topRightControls =
    preferenceStore.getString(
      "top_right_controls",
      "AUDIO_TRACK,SUBTITLES,MORE_OPTIONS",
    )

  val bottomRightControls =
    preferenceStore.getString(
      "bottom_right_controls",
      "PICTURE_IN_PICTURE,ASPECT_RATIO,HOLD_GESTURE_TOGGLE",
    )

  val bottomLeftControls =
    preferenceStore.getString(
      "bottom_left_controls",
      "PLAYBACK_SPEED,AB_LOOP,EXPLAIN,BOOKMARKS_CHAPTERS",
    )

  val portraitBottomControls =
    preferenceStore.getString(
      "portrait_bottom_controls",
      "AUDIO_TRACK,SUBTITLES,PLAYBACK_SPEED,BOOKMARKS_CHAPTERS,PICTURE_IN_PICTURE,MORE_OPTIONS,AB_LOOP,EXPLAIN",
    )

  val modernActionControls =
    preferenceStore.getString(
      "modern_action_controls",
      "SUBTITLES,AUDIO_TRACK,EXPLAIN,MORE_OPTIONS",
    )

  val modernTopLeftControls =
    preferenceStore.getString(
      "modern_top_left_controls",
      "BACK_ARROW,PICTURE_IN_PICTURE",
    )

  fun selectTheme(theme: AppTheme) {
    selectedCustomThemeId.set("")
    appTheme.set(theme)
  }

  fun selectCustomTheme(theme: CustomTheme) {
    appTheme.set(AppTheme.Default)
    selectedCustomThemeId.set(theme.id)
  }

  fun saveCustomTheme(theme: CustomTheme) {
    customThemes.set(customThemes.get().filterNot { it.id == theme.id } + theme)
  }

  fun deleteCustomTheme(themeId: String) {
    if (selectedCustomThemeId.get() == themeId) {
      selectedCustomThemeId.set("")
      appTheme.set(AppTheme.Default)
    }
    customThemes.set(customThemes.get().filterNot { it.id == themeId })
  }

  fun setHomeSectionVisible(section: HomeSection, visible: Boolean) {
    when (section) {
      HomeSection.SPEED_BINGE -> showSpeedBinge.set(visible)
      HomeSection.FEATURED -> showFeaturedHero.set(visible)
      HomeSection.CONTINUE_WATCHING -> showContinueWatching.set(visible)
      HomeSection.CONTINUE_LISTENING -> showContinueListening.set(visible)
      HomeSection.UP_NEXT -> showUpNext.set(visible)
      HomeSection.RECENTLY_ADDED -> showRecentlyAdded.set(visible)
      HomeSection.SHOWS -> showShowsSection.set(visible)
      HomeSection.MOVIES -> showMoviesSection.set(visible)
      HomeSection.FOLDERS -> showFoldersSection.set(visible)
    }
  }

  // Move a section by [delta] positions (-1 up, +1 down); no-op at the ends.
  fun moveHomeSection(section: HomeSection, delta: Int) {
    val order = HomeSection.parseOrder(homeSectionOrder.get()).toMutableList()
    val from = order.indexOf(section)
    val to = from + delta
    if (from < 0 || to !in order.indices) return
    order.add(to, order.removeAt(from))
    homeSectionOrder.set(order.joinToString(",") { it.key })
  }

  fun resetHomeSections() {
    homeSectionOrder.delete()
    showSpeedBinge.delete()
    showFeaturedHero.delete()
    showContinueWatching.delete()
    showContinueListening.delete()
    showUpNext.delete()
    showRecentlyAdded.delete()
    showShowsSection.delete()
    showMoviesSection.delete()
    showFoldersSection.delete()
  }

  fun parseButtons(
    csv: String,
    usedButtons: MutableSet<PlayerButton>,
  ): List<PlayerButton> =
    csv
      .splitToSequence(',')
      .map { it.trim().uppercase() }
      .mapNotNull { name ->
        try {
          PlayerButton.valueOf(name)
        } catch (_: IllegalArgumentException) {
          null
        }
      }.filter { it != PlayerButton.NONE }
      .filter { usedButtons.add(it) }
      .toList()
}
