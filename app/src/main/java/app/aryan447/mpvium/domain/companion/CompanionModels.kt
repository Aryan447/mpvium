package app.aryan447.mpvium.domain.companion

import kotlinx.serialization.Serializable

@Serializable
enum class CompanionDeviceType {
  PHONE,
  TABLET,
  TV,
}

@Serializable
data class CompanionDeviceInfo(
  val deviceId: String,
  val name: String,
  val deviceType: CompanionDeviceType,
  val host: String,
  val port: Int,
  val requiresPin: Boolean = true,
  val shareLibrary: Boolean = true,
  val allowRemoteControl: Boolean = true,
  val isPaired: Boolean = false,
)

@Serializable
data class CompanionPairRequest(
  val deviceId: String,
  val deviceName: String,
  val deviceType: CompanionDeviceType,
  val pin: String,
)

@Serializable
data class CompanionPairResponse(
  val success: Boolean,
  val token: String? = null,
  val error: String? = null,
  val deviceInfo: CompanionDeviceInfo? = null,
)

@Serializable
data class CompanionTrackInfo(
  val id: Int,
  val title: String,
  val lang: String = "",
  val codec: String = "",
  val isSelected: Boolean = false,
  val isDefault: Boolean = false,
  val isExternal: Boolean = false,
)

@Serializable
data class CompanionMediaInfoSummary(
  val resolution: String = "",
  val videoCodec: String = "",
  val audioCodec: String = "",
  val audioChannels: String = "",
  val hdrFormat: String = "",
  val container: String = "",
  val bitrate: String = "",
  val fps: String = "",
)

@Serializable
data class CompanionQueueItem(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val streamUrl: String = "",
  val durationMs: Long = 0L,
  val isFromPeer: Boolean = false,
)

@Serializable
data class CompanionChapterInfo(
  val index: Int,
  val title: String,
  val timeSec: Double,
)

@Serializable
data class CompanionBookmark(
  val id: String,
  val title: String,
  val mediaId: String = "",
  val positionSec: Double,
  val note: String = "",
  val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class CompanionPlaybackState(
  val isPlaying: Boolean = false,
  val isPaused: Boolean = true,
  val hasActiveMedia: Boolean = false,
  val mediaId: String = "",
  val title: String = "",
  val subtitle: String = "",
  val positionSec: Double = 0.0,
  val durationSec: Double = 0.0,
  val volume: Int = 100,
  val maxVolume: Int = 100,
  val isMuted: Boolean = false,
  val speed: Float = 1.0f,
  val subDelaySec: Double = 0.0,
  val anime4kMode: String = "OFF",
  val anime4kQuality: String = "BALANCED",
  val aspectMode: String = "Fit",
  val audioTracks: List<CompanionTrackInfo> = emptyList(),
  val subtitleTracks: List<CompanionTrackInfo> = emptyList(),
  val mediaInfo: CompanionMediaInfoSummary? = null,
  val queue: List<CompanionQueueItem> = emptyList(),
  val chapters: List<CompanionChapterInfo> = emptyList(),
  val sleepTimerRemainingSec: Int = 0,
  val privateAudioActive: Boolean = false,
  val activeStreamUrl: String = "",
  val updatedAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class CompanionLibraryItem(
  val id: String,
  val title: String,
  val subtitle: String = "",
  val kind: String = "movie", // "movie", "series", "episode", "video"
  val year: String? = null,
  val durationMs: Long = 0L,
  val resolution: String = "",
  val seriesId: String? = null,
  val seriesTitle: String? = null,
  val seasonNumber: Int? = null,
  val episodeNumber: Int? = null,
  val playbackPositionMs: Long = 0L,
  val hasPoster: Boolean = false,
)

@Serializable
data class CompanionLibrarySnapshot(
  val deviceId: String,
  val deviceName: String,
  val totalCount: Int,
  val items: List<CompanionLibraryItem>,
  val generatedAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class CompanionCommand(
  val action: String,
  val intValue: Int? = null,
  val floatValue: Float? = null,
  val doubleValue: Double? = null,
  val stringValue: String? = null,
  val extraValue: String? = null,
  val boolValue: Boolean? = null,
) {
  companion object {
    const val ACTION_PLAY_PAUSE = "play_pause"
    const val ACTION_PLAY = "play"
    const val ACTION_PAUSE = "pause"
    const val ACTION_SEEK_TO = "seek_to"
    const val ACTION_SEEK_BY = "seek_by"
    const val ACTION_NEXT = "next"
    const val ACTION_PREVIOUS = "previous"
    const val ACTION_SET_VOLUME = "set_volume"
    const val ACTION_TOGGLE_MUTE = "toggle_mute"
    const val ACTION_SET_SPEED = "set_speed"
    const val ACTION_SET_AUDIO_TRACK = "set_audio_track"
    const val ACTION_SET_SUB_TRACK = "set_sub_track"
    const val ACTION_SET_SUB_DELAY = "set_sub_delay"
    const val ACTION_LOAD_SUBTITLE_URL = "load_subtitle_url"
    const val ACTION_SET_ANIME4K = "set_anime4k"
    const val ACTION_SET_ASPECT = "set_aspect"
    const val ACTION_SKIP_INTRO = "skip_intro"
    const val ACTION_PLAY_LOCAL_ID = "play_local_id"
    const val ACTION_PLAY_URL = "play_url"
    const val ACTION_QUEUE_ADD = "queue_add"
    const val ACTION_QUEUE_CLEAR = "queue_clear"
    const val ACTION_PRIVATE_AUDIO_START = "private_audio_start"
    const val ACTION_PRIVATE_AUDIO_STOP = "private_audio_stop"
    const val ACTION_STOP_PLAYBACK = "stop_playback"
    const val ACTION_JUMP_CHAPTER = "jump_chapter"
    const val ACTION_SET_SLEEP_TIMER = "set_sleep_timer"
  }
}

@Serializable
data class CompanionCommandResult(
  val success: Boolean,
  val message: String? = null,
)
