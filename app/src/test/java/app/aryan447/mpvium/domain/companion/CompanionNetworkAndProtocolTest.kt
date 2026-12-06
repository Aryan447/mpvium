package app.aryan447.mpvium.domain.companion

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class CompanionNetworkAndProtocolTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  @Test
  fun privateLanAddressesAreAcceptedAndPublicAddressesRejected() {
    assertTrue(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("192.168.1.42")))
    assertTrue(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("10.0.0.15")))
    assertTrue(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("172.16.5.20")))
    assertTrue(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("169.254.10.2")))

    assertFalse(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("8.8.8.8")))
    assertFalse(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("1.1.1.1")))
    assertFalse(CompanionNetworkUtils.isPrivateLanAddress(InetAddress.getByName("127.0.0.1")))
  }

  @Test
  fun playbackStateAndCommandRoundTripJson() {
    val state = CompanionPlaybackState(
      isPlaying = true,
      isPaused = false,
      hasActiveMedia = true,
      mediaId = "42",
      title = "Sample Movie",
      positionSec = 123.4,
      durationSec = 3600.0,
      volume = 75,
      maxVolume = 100,
      anime4kMode = "A_PLUS",
      privateAudioActive = true,
      sleepTimerRemainingSec = 900,
      chapters = listOf(CompanionChapterInfo(index = 0, title = "Intro", timeSec = 0.0)),
      audioTracks = listOf(CompanionTrackInfo(id = 1, title = "Japanese", lang = "jpn", isSelected = true)),
      subtitleTracks = listOf(CompanionTrackInfo(id = 2, title = "English", lang = "eng", isSelected = true)),
      mediaInfo = CompanionMediaInfoSummary(resolution = "1920x1080", videoCodec = "HEVC", hdrFormat = "HDR10 / PQ"),
    )

    val encoded = json.encodeToString(state)
    val decoded = json.decodeFromString<CompanionPlaybackState>(encoded)
    assertEquals(state, decoded)

    val cmd = CompanionCommand(
      action = CompanionCommand.ACTION_SET_ANIME4K,
      stringValue = "A_PLUS",
      extraValue = "BALANCED",
    )
    val decodedCmd = json.decodeFromString<CompanionCommand>(json.encodeToString(cmd))
    assertEquals(cmd, decodedCmd)

    val bookmark = CompanionBookmark(
      id = "bm1",
      title = "Sample Movie",
      mediaId = "42",
      positionSec = 254.0,
      note = "Opening scene",
    )
    val decodedBm = json.decodeFromString<CompanionBookmark>(json.encodeToString(bookmark))
    assertEquals(bookmark, decodedBm)
  }
}
