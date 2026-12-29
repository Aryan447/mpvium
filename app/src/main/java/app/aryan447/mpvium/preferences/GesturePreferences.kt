package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.preferences.preference.PreferenceStore
import app.aryan447.mpvium.preferences.preference.getEnum
import app.aryan447.mpvium.ui.player.SingleActionGesture
import app.aryan447.mpvium.ui.player.ThumbArcAction
import app.aryan447.mpvium.ui.player.ThumbArcCorner
import app.aryan447.mpvium.ui.player.TvClarifyKey

class GesturePreferences(
  preferenceStore: PreferenceStore,
) {
  init {
    val legacyPrev = preferenceStore.getString("meda_previous_gesture", "")
    if (legacyPrev.isSet()) {
      val newPrev = preferenceStore.getString("media_previous_gesture", "")
      if (!newPrev.isSet()) {
        newPrev.set(legacyPrev.get())
      }
      legacyPrev.delete()
    }
  }

  val doubleTapToSeekDuration = preferenceStore.getInt("double_tap_to_seek_duration", 10)
  val doubleTapSeekAreaWidth = preferenceStore.getInt("double_tap_seek_area_width", 35)
  val leftSingleActionGesture = preferenceStore.getEnum("left_double_tap_gesture", SingleActionGesture.Seek)
  val centerSingleActionGesture = preferenceStore.getEnum("center_drag_gesture", SingleActionGesture.PlayPause)
  val rightSingleActionGesture = preferenceStore.getEnum("right_drag_gesture", SingleActionGesture.Seek)
  val useSingleTapForCenter = preferenceStore.getBoolean("use_single_tap_for_center", false)
  val mediaPreviousGesture = preferenceStore.getEnum("media_previous_gesture", SingleActionGesture.Seek)
  val mediaPlayGesture = preferenceStore.getEnum("media_play_gesture", SingleActionGesture.PlayPause)
  val mediaNextGesture = preferenceStore.getEnum("media_next_gesture", SingleActionGesture.Seek)
  val tapThumbnailToSelect = preferenceStore.getBoolean("tap_thumbnail_to_select", false)
  val tvRemoteClarifyKey = preferenceStore.getEnum("tv_remote_clarify_key", TvClarifyKey.LongPressLeft)
  val thumbArcEnabled = preferenceStore.getBoolean("thumb_arc_enabled", false)
  val thumbArcCorner = preferenceStore.getEnum("thumb_arc_corner", ThumbArcCorner.BottomEnd)
  val thumbArcActions = preferenceStore.getString(
    "thumb_arc_actions",
    listOf(
      ThumbArcAction.Speed,
      ThumbArcAction.Subtitles,
      ThumbArcAction.Audio,
      ThumbArcAction.Aspect,
      ThumbArcAction.Lock,
    ).joinToString(",") { it.name },
  )

  fun parsedThumbArcActions(): List<ThumbArcAction> {
    val parsed = thumbArcActions.get()
      .split(",")
      .mapNotNull { raw -> ThumbArcAction.entries.firstOrNull { it.name == raw.trim() } }
      .distinct()
      .take(5)
    return if (parsed.isNotEmpty()) {
      parsed
    } else {
      listOf(
        ThumbArcAction.Speed,
        ThumbArcAction.Subtitles,
        ThumbArcAction.Audio,
        ThumbArcAction.Aspect,
        ThumbArcAction.Lock,
      )
    }
  }
}
