package app.aryan447.mpvium.ui.player.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `is`.xyz.mpv.MPV
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.GesturePreferences
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.preferences.SubtitleScope
import app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.components.LeftSideOvalShape
import app.aryan447.mpvium.presentation.components.RightSideOvalShape
import app.aryan447.mpvium.ui.player.FullSwipeSeekMode
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.player.PlayerUpdates
import app.aryan447.mpvium.ui.player.HoldControlTarget
import app.aryan447.mpvium.ui.player.HoldGestureMode
import app.aryan447.mpvium.ui.player.PlayerViewModel
import app.aryan447.mpvium.ui.player.SingleActionGesture
import app.aryan447.mpvium.ui.theme.playerRippleConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt
import app.aryan447.mpvium.ui.player.MpvPlayer
import `is`.xyz.mpv.propFlow

/**
 * Touches starting within this vertical distance of the current subtitle
 * position are treated as subtitle touches: hold to drag subtitles up/down,
 * double-tap to reset them. Kept deliberately tight so holds and double-taps
 * elsewhere don't get hijacked.
 */
private const val SubtitleTouchToleranceFraction = 0.075f

/** Minimum touch slop for the subtitle band so small videos stay usable. */
private const val SubtitleTouchMinSlopPx = 48f

/**
 * Seek distance for a swipe across the full width of the touch area when
 * "3 minutes" is selected as the full-swipe behaviour.
 */
private const val SWIPE_SEEK_FULL_SWIPE_SECONDS = 180f

/**
 * A full-width swipe covers [SWIPE_SEEK_FULL_SWIPE_SECONDS] (or the whole
 * video), while ordinary drags follow the preference's seconds per
 * centimetre. The extra distance needed to reach the full-swipe target is
 * blended in near the end of the drag, so short, precise swipes keep their
 * exact distance mapping and a full swipe still reaches the target.
 */
private const val SWIPE_SEEK_FULL_SWIPE_CURVE_POWER = 8f

/** Centimetres per dp (1 dp = 1/160 inch, i.e. 2.54 / 160 cm). */
private const val CM_PER_DP = 2.54f / 160f

/**
 * Never let a swipe land exactly on the video's end: mpv reports EOF there and
 * "close after the end of playback" (on by default) would tear the player down
 * instead of leaving the last second on screen. With swipes that can cover
 * minutes (or the whole video), overshooting into the end while dragging is
 * a normal thing to do. The seekbar and double-tap seeks keep their existing
 * exact-end behaviour.
 */
private const val SWIPE_SEEK_EOF_GUARD_SECONDS = 1f

/**
 * Maps a signed drag to a seek offset in seconds.
 *
 * Ordinary finger travel is converted from dp to physical centimetres and
 * mapped at [secondsPerCm]. The extra distance needed for [fullSwipeSeconds]
 * (three minutes by default, or the video duration) is blended in towards
 * the end of a full-width drag, so short swipes keep their exact 1 cm
 * mapping while a swipe across the whole screen reaches the full-swipe
 * target. The mapping is a function of finger position, so dragging back to
 * where the gesture started always returns to the starting position and the
 * same distance always maps to the same offset.
 *
 * At the default 7 s/cm: 5 cm ≈ 35 s, 10 cm ≈ 1:10, and a full swipe covers
 * the configured target (3:00 by default).
 */
private fun swipeSeekSeconds(
  fraction: Float,
  travelDp: Float,
  widthDp: Float,
  secondsPerCm: Float,
  fullSwipeSeconds: Float,
): Float {
  if (widthDp <= 0f) return 0f

  val widthCm = widthDp * CM_PER_DP
  val travelCm = abs(travelDp) * CM_PER_DP
  val fullSwipeTarget = fullSwipeSeconds.coerceAtLeast(0f)
  val linearFullWidth = secondsPerCm * widthCm
  val fullSwipeExtra = (fullSwipeTarget - linearFullWidth).coerceAtLeast(0f)
  val progress = (travelCm / widthCm).coerceIn(0f, 1f)
  val linearSeconds = secondsPerCm * travelCm
  val seconds = (linearSeconds + fullSwipeExtra * progress.pow(SWIPE_SEEK_FULL_SWIPE_CURVE_POWER))
    .coerceAtMost(fullSwipeTarget)
  return sign(fraction) * seconds
}

/**
 * Vertical video rect (top offset, height in px) inside the touch
 * container, assuming aspect-fit scaling (mpv default). mpv positions
 * subtitles relative to the *video* frame, not the full screen, so on
 * letterboxed/pillarboxed content the old full-height mapping put the
 * touch zone way below (or above) the actual subtitles. Falls back to
 * the full container while the video aspect is still unknown.
 */
private fun videoRectTopAndHeight(
  containerWidth: Float,
  containerHeight: Float,
  videoAspect: Double?,
): Pair<Float, Float> {
  if (containerWidth <= 0f || containerHeight <= 0f || videoAspect == null || videoAspect <= 0.0) {
    return 0f to containerHeight
  }
  val containerAspect = (containerWidth / containerHeight).toDouble()
  return if (containerAspect > videoAspect) {
    // Pillarboxed: video fills the container height.
    0f to containerHeight
  } else {
    // Letterboxed: video height derived from the container width.
    val videoHeight = (containerWidth / videoAspect).toFloat()
    ((containerHeight - videoHeight) / 2f) to videoHeight
  }
}

/** Current rotation-corrected video aspect (w/h), or null if unknown. */
private fun currentVideoAspect(): Double? {
  val aspect = MpvPlayer.mpvOrNull?.getPropertyDouble("video-params/aspect") ?: return null
  if (aspect <= 0.0) return null
  val rotate = MpvPlayer.mpvOrNull?.getPropertyInt("video-params/rotate") ?: 0
  return if (rotate % 180 == 90) 1.0 / aspect else aspect
}

private fun subtitleYInContainer(
  containerWidth: Float,
  containerHeight: Float,
  videoAspect: Double?,
  currentSubPos: Int,
): Float {
  val (top, videoHeight) = videoRectTopAndHeight(containerWidth, containerHeight, videoAspect)
  return top + (currentSubPos.coerceIn(0, 110) / 100f) * videoHeight
}

private fun isSubtitleTouch(
  y: Float,
  containerWidth: Float,
  containerHeight: Float,
  videoAspect: Double?,
  currentSubPos: Int,
): Boolean {
  if (containerHeight <= 0f) return false
  val (_, videoHeight) = videoRectTopAndHeight(containerWidth, containerHeight, videoAspect)
  val tolerance = (videoHeight * SubtitleTouchToleranceFraction).coerceAtLeast(SubtitleTouchMinSlopPx)
  return kotlin.math.abs(
    y - subtitleYInContainer(containerWidth, containerHeight, videoAspect, currentSubPos),
  ) <= tolerance
}

/**
 * Wider subtitle band used by the two-finger resize gesture. The single-finger
 * band stays deliberately tight for hold-to-drag and position reset; two
 * fingers need a little more room to land comfortably around the text.
 */
private const val SubtitleScaleTouchToleranceFraction = 0.12f
private const val SubtitleScaleTouchMinSlopPx = 64f

/** Limits for the pinch-driven subtitle scale factor. */
private const val SubtitleScaleMin = 0.25f
private const val SubtitleScaleMax = 5f

/** Two-finger double-tap tuning. */
private const val SubtitleTwoFingerTapMaxDurationMs = 300L
private const val SubtitleTwoFingerTapMaxStartGapMs = 200L
private const val SubtitleDoubleTapWindowMs = 350L

/** Persists two-finger tap bookkeeping across separate gestures. */
private class SubtitleTwoFingerTapTracker {
  var lastTapTimeMs = 0L
  var lastTapX = 0f
  var lastTapY = 0f

  fun clear() {
    lastTapTimeMs = 0L
  }
}

private fun isSubtitleScaleTouch(
  y: Float,
  containerWidth: Float,
  containerHeight: Float,
  videoAspect: Double?,
  currentSubPos: Int,
): Boolean {
  if (containerHeight <= 0f) return false
  val (_, videoHeight) = videoRectTopAndHeight(containerWidth, containerHeight, videoAspect)
  val tolerance = (videoHeight * SubtitleScaleTouchToleranceFraction).coerceAtLeast(SubtitleScaleTouchMinSlopPx)
  return kotlin.math.abs(
    y - subtitleYInContainer(containerWidth, containerHeight, videoAspect, currentSubPos),
  ) <= tolerance
}

/** True when mpv is currently showing a primary or secondary subtitle track. */
private fun hasVisibleSubtitleTrack(): Boolean {
  val primarySid = MpvPlayer.mpvOrNull?.getPropertyInt("sid") ?: 0
  val secondarySid = MpvPlayer.mpvOrNull?.getPropertyInt("secondary-sid") ?: 0
  val primaryVisible = MpvPlayer.mpvOrNull?.getPropertyBoolean("sub-visibility") ?: true
  val secondaryVisible = MpvPlayer.mpvOrNull?.getPropertyBoolean("secondary-sub-visibility") ?: true
  return (primarySid > 0 && primaryVisible) || (secondarySid > 0 && secondaryVisible)
}

@Suppress("CyclomaticComplexMethod", "MultipleEmitters")
@Composable
fun GestureHandler(
  viewModel: PlayerViewModel,
  interactionSource: MutableInteractionSource,
  modifier: Modifier = Modifier,
) {
  val playerPreferences = koinInject<PlayerPreferences>()
  val audioPreferences = koinInject<AudioPreferences>()
  val gesturePreferences = koinInject<GesturePreferences>()
  val subtitlesPreferences = koinInject<SubtitlesPreferences>()
  val subtitleProfileRepository = koinInject<SubtitleProfileRepository>()
  val panelShown by viewModel.panelShown.collectAsState()
  val allowGesturesInPanels by playerPreferences.allowGesturesInPanels.collectAsState()
  val paused by viewModel.pausedFlow.collectAsState()
  val duration by viewModel.durationFlow.collectAsState()
  val playbackSpeed by viewModel.playbackSpeedFlow.collectAsState()
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val isSeekingForwards by viewModel.isSeekingForwards.collectAsState()
  val useSingleTapForCenter by gesturePreferences.useSingleTapForCenter.collectAsState()
  val doubleTapSeekAreaWidth by gesturePreferences.doubleTapSeekAreaWidth.collectAsState()
  var isDoubleTapSeeking by remember { mutableStateOf(false) }
  LaunchedEffect(seekAmount) {
    delay(800)
    isDoubleTapSeeking = false
    viewModel.updateSeekAmount(0)
    viewModel.updateSeekText(null)
    delay(100)
    viewModel.hideSeekBar()
  }
  val multipleSpeedGesture by playerPreferences.holdForMultipleSpeed.collectAsState()
  val holdGestureMode by playerPreferences.holdGestureMode.collectAsState()
  val showDynamicSpeedOverlay by playerPreferences.showDynamicSpeedOverlay.collectAsState()
  val holdSpeedWhenLocked by playerPreferences.holdSpeedWhenLocked.collectAsState()
  val brightnessGesture by playerPreferences.brightnessGesture.collectAsState()
  val volumeGesture by playerPreferences.volumeGesture.collectAsState()
  val usePreciseVolume by playerPreferences.usePreciseVolume.collectAsState()
  val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()
  val pinchToZoomGesture by playerPreferences.pinchToZoomGesture.collectAsState()
  val pinchToResizeSubtitles by playerPreferences.pinchToResizeSubtitles.collectAsState()
  val panAndZoomEnabled by playerPreferences.panAndZoomEnabled.collectAsState()
  val horizontalSwipeToSeek by playerPreferences.horizontalSwipeToSeek.collectAsState()
  val trackpadGestures by playerPreferences.trackpadGestures.collectAsState()
  val horizontalSwipeSecondsPerCm by playerPreferences.horizontalSwipeSecondsPerCm.collectAsState()
  val fullSwipeSeekMode by playerPreferences.fullSwipeSeekMode.collectAsState()
  val verticalSwipeSensitivity by playerPreferences.verticalSwipeSensitivity.collectAsState()
  var isLongPressing by remember { mutableStateOf(false) }
  var isDynamicSpeedControlActive by remember { mutableStateOf(false) }
  var dynamicSpeedStartX by remember { mutableStateOf(0f) }
  var dynamicSpeedStartValue by remember { mutableStateOf(2f) }
  var lastAppliedSpeed by remember { mutableStateOf(2f) }
  var hasSwipedEnough by remember { mutableStateOf(false) }
  var longPressTriggeredDuringTouch by remember { mutableStateOf(false) }
  var isVerticalGestureActive by remember { mutableStateOf(false) }
  val volumeBoostingCap by audioPreferences.volumeBoostCap.collectAsState()
  val haptics = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  // Swipes starting in the status-bar zone belong to the system
  // (notification shade, clock/battery check) — never hijack them for
  // volume/brightness gestures.
  val topSystemGuardPx = with(LocalDensity.current) {
    (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp)
      .toPx()
      .coerceAtLeast(48.dp.toPx())
  }
  // Swipes starting in the navigation-bar zone belong to the system
  // (back/home/recents, gesture handle) — never hijack them for
  // volume/brightness gestures.
  val bottomSystemGuardPx = with(LocalDensity.current) {
    (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp)
      .toPx()
      .coerceAtLeast(48.dp.toPx())
  }
  val configuration = LocalConfiguration.current
  val density = LocalDensity.current
  val isTablet = remember(configuration) { configuration.smallestScreenWidthDp >= 600 }

  // Isolated double-tap state tracking
  var tapCount by remember { mutableStateOf(0) }
  var lastTapTime by remember { mutableStateOf(0L) }
  var lastTapPosition by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
  var lastTapRegion by remember { mutableStateOf<String?>(null) }
  var pendingSingleTapRegion by remember { mutableStateOf<String?>(null) }
  var pendingSingleTapPosition by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
  val doubleTapTimeout = 300L
  val multiTapContinueWindow = 650L

  // Two-finger tap bookkeeping for the subtitle resize reset gesture.
  val subtitleTwoFingerTapTracker = remember { SubtitleTwoFingerTapTracker() }

  // Trackpad two-finger scroll-to-seek state
  var trackpadSeekActive by remember { mutableStateOf(false) }
  var trackpadSeekBasePos by remember { mutableFloatStateOf(0f) }
  var trackpadSeekDeltaSeconds by remember { mutableFloatStateOf(0f) }
  var trackpadLastClampedPos by remember { mutableFloatStateOf(0f) }
  var trackpadWasPaused by remember { mutableStateOf(false) }
  var trackpadScrollSeq by remember { mutableIntStateOf(0) }
  var trackpadVerticalVolumeAccum by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(trackpadScrollSeq) {
    if (trackpadScrollSeq == 0 || !trackpadSeekActive) return@LaunchedEffect
    delay(280L)
    val target = trackpadLastClampedPos.roundToInt()
    if (!trackpadWasPaused) {
      viewModel.seekToAndResume(target, exact = true)
    } else {
      viewModel.seekTo(target, isScrubbing = false, exact = true)
    }
    trackpadSeekActive = false
    trackpadSeekDeltaSeconds = 0f
    viewModel.playerUpdate.update { PlayerUpdates.None }
    viewModel.hideSeekBar()
  }

  // Multi-tap seeking state
  var lastSeekRegion by remember { mutableStateOf<String?>(null) }
  var lastSeekTime by remember { mutableStateOf<Long?>(null) }

  // Auto-reset tap count on timeout and execute single tap if no double tap detected
  LaunchedEffect(tapCount, longPressTriggeredDuringTouch) {
    if (tapCount == 1 && pendingSingleTapRegion != null) {
      delay(doubleTapTimeout)
      // Timeout occurred, execute single tap action only if not double-tap seeking and not triggered by long press
      if (tapCount == 1 && pendingSingleTapRegion != null && !isDoubleTapSeeking && !longPressTriggeredDuringTouch) {
        val region = pendingSingleTapRegion!!
        val isCenterTap = region == "center"
        if (useSingleTapForCenter && isCenterTap) {
          viewModel.handleCenterSingleTap()
        } else {
          if (panelShown != Panels.None && !allowGesturesInPanels) {
            viewModel.panelShown.update { Panels.None }
          }
          if (controlsShown) {
            viewModel.hideControls()
          } else {
            viewModel.showControls()
          }
        }
        pendingSingleTapRegion = null
        pendingSingleTapPosition = null
      }
      tapCount = 0
      lastTapRegion = null
      if (!isDoubleTapSeeking) {
        isDoubleTapSeeking = false
        viewModel.updateSeekAmount(0)
      }
    }
  }

  // Reset double-tap seek state when seeking stops
  LaunchedEffect(seekAmount) {
    if (seekAmount == 0) {
      delay(100)
      isDoubleTapSeeking = false
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      // Taps use the full width so the screen edges still toggle the controls.
      .pointerInput(areControlsLocked, doubleTapSeekAreaWidth, gesturePreferences, isVerticalGestureActive) {
        // Isolated double-tap detection that doesn't interfere with other gestures
        if (isVerticalGestureActive) return@pointerInput
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val downPosition = down.position
          val downTime = System.currentTimeMillis()

          // The hold detector is inset and never sees edge touches, so clear
          // a previous hold here too or it would swallow this tap.
          longPressTriggeredDuringTouch = false

          // Calculate regions
          val seekAreaFraction = doubleTapSeekAreaWidth / 100f
          val leftBoundary = size.width * seekAreaFraction
          val rightBoundary = size.width * (1f - seekAreaFraction)
          val region = when {
            downPosition.x > rightBoundary -> "right"
            downPosition.x < leftBoundary -> "left"
            else -> "center"
          }

          // Track for potential drag
          var isDrag = false
          var wasConsumedByTapGesture = false
          var hadMultiplePointers = false

          do {
            val event = awaitPointerEvent()
            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break

            // Any two-finger gesture belongs to pinch-to-zoom or subtitle
            // resize. Never let one of its fingers register as a single tap
            // (which would toggle controls or reset subtitle position).
            if (event.changes.size > 1) {
              hadMultiplePointers = true
              pendingSingleTapRegion = null
              pendingSingleTapPosition = null
              if (tapCount == 1) {
                tapCount = 0
                lastTapRegion = null
              }
            }

            // Check if this is a drag (not a tap)
            val distance = sqrt(
              (pointer.position.x - downPosition.x) * (pointer.position.x - downPosition.x) +
              (pointer.position.y - downPosition.y) * (pointer.position.y - downPosition.y)
            )

            if (distance > 10f) {
              isDrag = true
              // Don't consume - let other pointer inputs handle drag gestures
            }

            if (!pointer.pressed) {
              // Pointer lifted - this is a tap if it wasn't a drag
              if (!isDrag && !hadMultiplePointers && !wasConsumedByTapGesture && !pointer.isConsumed) {
                val timeSinceLastTap = downTime - lastTapTime
                val positionChange = sqrt(
                  (downPosition.x - lastTapPosition.x) * (downPosition.x - lastTapPosition.x) +
                  (downPosition.y - lastTapPosition.y) * (downPosition.y - lastTapPosition.y)
                )

                // Check if this is a continuation of multi-tap sequence
                val isMultiTapContinuation =
                  lastTapRegion == region &&
                  timeSinceLastTap < multiTapContinueWindow &&
                  positionChange < 100f &&
                  tapCount >= 2 &&
                  isDoubleTapSeeking

                val currentSubPos = MpvPlayer.mpvOrNull?.getPropertyInt("sub-pos") ?: 100
                val videoAspect = currentVideoAspect()
                val isSubTap = isSubtitleTouch(downPosition.y, size.width.toFloat(), size.height.toFloat(), videoAspect, currentSubPos)
                val isPrevSubTap = isSubtitleTouch(lastTapPosition.y, size.width.toFloat(), size.height.toFloat(), videoAspect, currentSubPos)
                val isDoubleTapOnSubtitle = isSubTap && isPrevSubTap && positionChange < 150f

                // Check if this is a valid double-tap
                val isDoubleTap =
                  timeSinceLastTap < doubleTapTimeout &&
                  (lastTapRegion == region || isDoubleTapOnSubtitle) &&
                  (positionChange < 100f || isDoubleTapOnSubtitle) &&
                  tapCount == 1

                if (isDoubleTap && !areControlsLocked) {
                  // Valid double-tap detected
                  tapCount = 2
                  lastTapTime = downTime
                  lastTapPosition = downPosition
                  pendingSingleTapRegion = null // Cancel pending single tap
                  pendingSingleTapPosition = null
                  wasConsumedByTapGesture = true
                  pointer.consume()

                  if (isSubTap) {
                    val actualSubPos = 100
                    MpvPlayer.mpvOrNull?.setPropertyInt("sub-pos", actualSubPos)
                    MpvPlayer.mpvOrNull?.setPropertyInt("secondary-sub-pos", (actualSubPos - 10).coerceIn(0, 110))
                    if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
                      val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
                      val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
                      val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
                      val currentScale = MpvPlayer.mpvOrNull?.getPropertyFloat("sub-scale") ?: subtitlesPreferences.subScale.get()
                      coroutineScope.launch(Dispatchers.IO) {
                        subtitleProfileRepository.saveProfile(key, subPos = actualSubPos, subScale = currentScale)
                      }
                    } else if (subtitlesPreferences.persistSubPos.get()) {
                      subtitlesPreferences.subPos.set(actualSubPos)
                    }
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.playerUpdate.update {
                      PlayerUpdates.SubtitlePosition(actualSubPos, isReset = true)
                    }
                  } else {
                    when (region) {
                      "right" -> {
                        val rightGesture = gesturePreferences.rightSingleActionGesture.get()
                        if (rightGesture == SingleActionGesture.Seek) {
                          isDoubleTapSeeking = true
                          lastSeekRegion = "right"
                          lastSeekTime = System.currentTimeMillis()
                          if (!isSeekingForwards) viewModel.updateSeekAmount(0)
                        }
                        viewModel.handleRightDoubleTap()
                      }
                      "left" -> {
                        val leftGesture = gesturePreferences.leftSingleActionGesture.get()
                        if (leftGesture == SingleActionGesture.Seek) {
                          isDoubleTapSeeking = true
                          lastSeekRegion = "left"
                          lastSeekTime = System.currentTimeMillis()
                          if (isSeekingForwards) viewModel.updateSeekAmount(0)
                        }
                        viewModel.handleLeftDoubleTap()
                      }
                      "center" -> {
                        viewModel.handleCenterDoubleTap()
                      }
                    }
                  }
                } else if (isMultiTapContinuation && isDoubleTapSeeking) {
                  // Continue multi-tap seeking
                  tapCount++
                  wasConsumedByTapGesture = true
                  pointer.consume()
                  lastSeekTime = System.currentTimeMillis()
                  lastTapTime = downTime
                  lastTapPosition = downPosition

                  when (region) {
                    "right" -> {
                      val rightGesture = gesturePreferences.rightSingleActionGesture.get()
                      if (rightGesture == SingleActionGesture.Seek) {
                        if (!isSeekingForwards) viewModel.updateSeekAmount(0)
                      }
                      viewModel.handleRightDoubleTap()
                    }
                    "left" -> {
                      val leftGesture = gesturePreferences.leftSingleActionGesture.get()
                      if (leftGesture == SingleActionGesture.Seek) {
                        if (isSeekingForwards) viewModel.updateSeekAmount(0)
                      }
                      viewModel.handleLeftDoubleTap()
                    }
                    "center" -> {
                      viewModel.handleCenterDoubleTap()
                    }
                  }
                } else if (tapCount == 0 || timeSinceLastTap >= doubleTapTimeout) {
                  // Single tap or timed out - start new tap sequence
                  tapCount = 1
                  lastTapTime = downTime
                  lastTapPosition = downPosition
                  lastTapRegion = region
                  pendingSingleTapRegion = region
                  pendingSingleTapPosition = downPosition
                  wasConsumedByTapGesture = true
                  pointer.consume()
                  // Don't execute single tap action yet - wait to see if second tap comes
                }
              }
              break
            }
          } while (event.changes.any { it.pressed })
        }
      }
      // Holds, swipes, and pinches stay clear of the system Back gesture.
      .padding(horizontal = 48.dp)
      .pointerInput(areControlsLocked, holdSpeedWhenLocked, multipleSpeedGesture, holdGestureMode, brightnessGesture, volumeGesture, usePreciseVolume, swapVolumeAndBrightness, verticalSwipeSensitivity, volumeBoostingCap) {
        val speedHoldAllowedWhileLocked = holdSpeedWhenLocked && holdGestureMode == HoldGestureMode.SpeedBoost && multipleSpeedGesture > 0f
        if (areControlsLocked && !speedHoldAllowedWhileLocked) return@pointerInput

        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val startPosition = down.position

          // Reset long press tracking at the start of each gesture
          longPressTriggeredDuringTouch = false

          // State for vertical gestures (volume/brightness).
          // Read volume/brightness fresh from the sources of truth here:
          // the outer collected states are stale inside pointerInput because
          // the detector does not restart on every volume change, so reusing
          // them made consecutive/quick swipes jump back to an old base
          // (issue #86: many swipes needed, fast swipes felt stuck).
          var startingY = 0f
          var mpvVolumeStartingY = 0f
          var originalVolume = viewModel.currentVolume.value
          var originalPreciseVolume = viewModel.currentVolumePercent()
          var originalMPVVolume: Int? = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
          var originalBrightness = viewModel.currentBrightness.value
          var lastVolumeValue = originalVolume
          var lastPreciseVolume = originalPreciseVolume
          var lastMPVVolumeValue = originalMPVVolume ?: 100
          var lastBrightnessValue = originalBrightness
          val sensitivity = verticalSwipeSensitivity.coerceIn(0.25f, 3f)
          val brightnessGestureSens = 0.001f * sensitivity
          val volumeGestureSens = 0.017f * sensitivity
          val preciseVolumeSens = (0.017f * 100f / viewModel.maxVolume.coerceAtLeast(1)) * sensitivity
          val mpvVolumeGestureSens = 0.017f * sensitivity

          // Original speed for long press
          var originalSpeed = playbackSpeed ?: 1f

          // Track long press separately
          var longPressTriggered = false
          // Subtitle drag: press-and-hold in the subtitle band, then move up/down.
          // Tracks whether the hold started the speed boost (vs subtitle drag),
          // so gesture-end cleanup only undoes what was actually started.
          var subtitleDragActive = false
          var speedHoldActive = false
          // Hold-for-controls mode: press-and-hold shows a
          // brightness/volume picker, horizontal swipe switches the target,
          // vertical swipe adjusts the selected target.
          var holdControlsActive = false
          var holdSelection = HoldControlTarget.Volume
          var holdPrevY = 0f
          var holdStartingY = 0f
          var holdMpvStartingY = 0f
          var holdBaseVolume = viewModel.currentVolume.value
          var holdBasePreciseVolume = viewModel.currentVolumePercent()
          var holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
          var holdBaseBrightness = viewModel.currentBrightness.value
          var holdLastVolume = holdBaseVolume
          var holdLastPreciseVolume = holdBasePreciseVolume
          var holdLastMPVVolume = holdBaseMPVVolume
          var holdLastBrightness = holdBaseBrightness
          var subtitleDragStartSubPos = subtitlesPreferences.subPos.get()
          var lastSubtitlePos = subtitleDragStartSubPos
          val gestureAreaHeight = size.height.toFloat()
          val gestureAreaWidth = size.width.toFloat()
          val gestureVideoAspect = currentVideoAspect()
          val longPressDelay = 500L
          var longPressJob = coroutineScope.launch {
            delay(longPressDelay)
            if (longPressTriggered) return@launch
            val distance = sqrt(
              (down.position.x - startPosition.x) * (down.position.x - startPosition.x) +
              (down.position.y - startPosition.y) * (down.position.y - startPosition.y)
            )
            val currentSubPos = MpvPlayer.mpvOrNull?.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()
            // Hold without moving in the subtitle band starts subtitle drag mode
            if (!areControlsLocked && distance < 10f && isSubtitleTouch(startPosition.y, gestureAreaWidth, gestureAreaHeight, gestureVideoAspect, currentSubPos)) {
              longPressTriggered = true
              isLongPressing = true
              longPressTriggeredDuringTouch = true
              subtitleDragActive = true
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              subtitleDragStartSubPos = currentSubPos
              lastSubtitlePos = subtitleDragStartSubPos
              viewModel.playerUpdate.update { PlayerUpdates.SubtitlePosition(lastSubtitlePos) }
            } else if (distance < 10f && paused == false && multipleSpeedGesture > 0f && holdGestureMode == HoldGestureMode.SpeedBoost) {
                longPressTriggered = true
                speedHoldActive = true
                isLongPressing = true
                longPressTriggeredDuringTouch = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                originalSpeed = playbackSpeed ?: 1f
                // Ramp speed up incrementally to avoid audio filter stutter
                val startSpeed = originalSpeed
                val targetSpeed = multipleSpeedGesture
                val steps = 5
                val stepDelay = 16L // ~one frame per step
                for (i in 1..steps) {
                  val t = i.toFloat() / steps
                  val intermediateSpeed = startSpeed + (targetSpeed - startSpeed) * t
                  MpvPlayer.mpvOrNull?.setPropertyFloat("speed", intermediateSpeed)
                  if (i < steps) delay(stepDelay)
                }

                if (showDynamicSpeedOverlay) {
                  isDynamicSpeedControlActive = true
                  hasSwipedEnough = false
                  dynamicSpeedStartX = startPosition.x
                  dynamicSpeedStartValue = multipleSpeedGesture
                  lastAppliedSpeed = multipleSpeedGesture
                  viewModel.playerUpdate.update { PlayerUpdates.DynamicSpeedControl(multipleSpeedGesture, false) }
                } else {
                  viewModel.playerUpdate.update { PlayerUpdates.MultipleSpeed }
                }
            } else if (!areControlsLocked && distance < 10f && (brightnessGesture || volumeGesture) && holdGestureMode == HoldGestureMode.BrightnessVolume) {
                longPressTriggered = true
                holdControlsActive = true
                isLongPressing = true
                longPressTriggeredDuringTouch = true
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                // Default target mirrors the swipe-side convention so an
                // immediate vertical swipe behaves like the classic gesture
                // for the side being held. A horizontal swipe overrides it.
                holdSelection = when {
                  brightnessGesture && !volumeGesture -> HoldControlTarget.Brightness
                  volumeGesture && !brightnessGesture -> HoldControlTarget.Volume
                  swapVolumeAndBrightness -> {
                    if (startPosition.x > gestureAreaWidth / 2) HoldControlTarget.Brightness else HoldControlTarget.Volume
                  }
                  else -> {
                    if (startPosition.x < gestureAreaWidth / 2) HoldControlTarget.Brightness else HoldControlTarget.Volume
                  }
                }
                holdPrevY = startPosition.y
                holdStartingY = 0f
                holdMpvStartingY = 0f
                holdBaseVolume = viewModel.currentVolume.value
                holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
                holdBaseBrightness = viewModel.currentBrightness.value
                holdLastVolume = holdBaseVolume
                holdLastMPVVolume = holdBaseMPVVolume
                holdLastBrightness = holdBaseBrightness
                viewModel.playerUpdate.update { PlayerUpdates.HoldControls(holdSelection) }
                if (holdSelection == HoldControlTarget.Brightness) {
                  viewModel.displayBrightnessSlider()
                } else {
                  viewModel.displayVolumeSlider()
                }
            }
          }

          var gestureType: String? = null

          do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }

            if (pointerCount == 1) {
              event.changes.forEach { change ->
                if (change.pressed) {
                  // Subtitle drag: the hold started in the subtitle band, so
                  // vertical movement repositions subtitles (drag up moves
                  // them up). Horizontal drift is ignored.
                  if (subtitleDragActive) {
                    // Scale the drag against the video height (not the full
                    // container) so subtitles track the finger 1:1.
                    val (_, gestureVideoHeight) = videoRectTopAndHeight(
                      gestureAreaWidth,
                      gestureAreaHeight,
                      gestureVideoAspect,
                    )
                    val dragOffset = (change.position.y - startPosition.y) / gestureVideoHeight * 100f
                    val newPos = (subtitleDragStartSubPos + dragOffset).roundToInt().coerceIn(0, 110)
                    if (newPos != lastSubtitlePos) {
                      lastSubtitlePos = newPos
                      MpvPlayer.mpvOrNull?.setPropertyInt("sub-pos", newPos)
                      MpvPlayer.mpvOrNull?.setPropertyInt("secondary-sub-pos", (newPos - 10).coerceIn(0, 110))
                      viewModel.playerUpdate.update { PlayerUpdates.SubtitlePosition(newPos) }
                    }
                    change.consume()
                    return@forEach
                  }

                  // Hold-for-controls: horizontal swipe switches the target
                  // (left = brightness, right = volume), vertical swipe
                  // adjusts the selected target.
                  if (holdControlsActive) {
                    val currentPosition = change.position
                    val selectThreshold = (gestureAreaWidth * 0.06f).coerceAtLeast(40f)
                    val horizontalDelta = currentPosition.x - startPosition.x
                    val switchedTarget = when {
                      horizontalDelta <= -selectThreshold && brightnessGesture -> HoldControlTarget.Brightness
                      horizontalDelta >= selectThreshold && volumeGesture -> HoldControlTarget.Volume
                      else -> null
                    }
                    if (switchedTarget != null && switchedTarget != holdSelection) {
                      holdSelection = switchedTarget
                      // Re-anchor the vertical baselines so switching targets
                      // never jumps the newly selected value.
                      holdPrevY = currentPosition.y
                      holdStartingY = 0f
                      holdMpvStartingY = 0f
                      holdBaseVolume = viewModel.currentVolume.value
                      holdBasePreciseVolume = viewModel.currentVolumePercent()
                      holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: holdLastMPVVolume
                      holdBaseBrightness = viewModel.currentBrightness.value
                      holdLastVolume = holdBaseVolume
                      holdLastPreciseVolume = holdBasePreciseVolume
                      holdLastMPVVolume = holdBaseMPVVolume
                      holdLastBrightness = holdBaseBrightness
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      viewModel.playerUpdate.update { PlayerUpdates.HoldControls(holdSelection) }
                      if (holdSelection == HoldControlTarget.Brightness) {
                        viewModel.displayBrightnessSlider()
                      } else {
                        viewModel.displayVolumeSlider()
                      }
                    }
                    val movingUp = currentPosition.y < holdPrevY
                    val movingDown = currentPosition.y > holdPrevY
                    when (holdSelection) {
                      HoldControlTarget.Volume -> {
                        // Mirror the classic vertical volume gesture,
                        // including the MPV volume-boost range above max
                        // system volume. Separate anchors per range avoid
                        // jumps when crossing between them.
                        val boostingUp = volumeBoostingCap > 0 &&
                          holdLastVolume == viewModel.maxVolume &&
                          (!usePreciseVolume || holdLastMPVVolume >= 100) &&
                          holdLastMPVVolume - 100 < volumeBoostingCap && movingUp
                        val boostingDown = volumeBoostingCap > 0 &&
                          holdLastVolume == viewModel.maxVolume &&
                          holdLastMPVVolume - 100 in 1..volumeBoostingCap && movingDown
                        if (boostingUp || boostingDown) {
                          if (holdMpvStartingY == 0f) {
                            holdStartingY = 0f
                            holdBaseVolume = holdLastVolume
                            holdMpvStartingY = currentPosition.y
                            holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: holdLastMPVVolume
                          }
                          val newMPVVolume = calculateNewVerticalGestureValue(
                            holdBaseMPVVolume,
                            holdMpvStartingY,
                            currentPosition.y,
                            mpvVolumeGestureSens,
                          ).coerceIn(100..volumeBoostingCap + 100)
                          if (newMPVVolume != holdLastMPVVolume) {
                            viewModel.changeMPVVolumeTo(newMPVVolume)
                            holdLastMPVVolume = newMPVVolume
                          }
                        } else if (usePreciseVolume) {
                          if (holdStartingY == 0f) {
                            holdMpvStartingY = 0f
                            holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: holdLastMPVVolume
                            holdBasePreciseVolume = viewModel.currentVolumePercent()
                            holdStartingY = currentPosition.y
                          }
                          val newPreciseVolume = calculateNewVerticalGestureValue(
                            holdBasePreciseVolume,
                            holdStartingY,
                            currentPosition.y,
                            preciseVolumeSens,
                          ).coerceIn(viewModel.volumePercentRange())
                          if (newPreciseVolume != holdLastPreciseVolume) {
                            viewModel.changePreciseVolumeTo(newPreciseVolume)
                            holdLastPreciseVolume = newPreciseVolume
                            holdLastVolume = viewModel.currentVolume.value
                            holdLastMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: holdLastMPVVolume
                          }
                        } else {
                          if (holdStartingY == 0f) {
                            holdMpvStartingY = 0f
                            holdBaseMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: holdLastMPVVolume
                            holdBaseVolume = holdLastVolume
                            holdStartingY = currentPosition.y
                          }
                          val newVolume = calculateNewVerticalGestureValue(
                            holdBaseVolume,
                            holdStartingY,
                            currentPosition.y,
                            volumeGestureSens,
                          )
                          if (newVolume != holdLastVolume) {
                            viewModel.changeVolumeTo(newVolume)
                            holdLastVolume = newVolume
                          }
                        }
                        viewModel.displayVolumeSlider()
                      }
                      HoldControlTarget.Brightness -> {
                        if (holdStartingY == 0f) {
                          holdStartingY = currentPosition.y
                          holdBaseBrightness = holdLastBrightness
                        }
                        val newBrightness = calculateNewVerticalGestureValue(
                          holdBaseBrightness,
                          holdStartingY,
                          currentPosition.y,
                          brightnessGestureSens,
                        )
                        if (abs(newBrightness - holdLastBrightness) > 0.001f) {
                          viewModel.changeBrightnessTo(newBrightness)
                          holdLastBrightness = newBrightness
                        }
                        viewModel.displayBrightnessSlider()
                      }
                    }
                    holdPrevY = currentPosition.y
                    change.consume()
                    return@forEach
                  }

                  val currentPosition = change.position
                  val deltaX = currentPosition.x - startPosition.x
                  val deltaY = currentPosition.y - startPosition.y

                  // Determine gesture type based on initial drag direction
                  if (gestureType == null && (abs(deltaX) > 20f || abs(deltaY) > 20f)) {
                    // Cancel long press if drag started
                    longPressJob.cancel()

                    // Check if we're in long press mode with dynamic speed control
                    if (isLongPressing && isDynamicSpeedControlActive && showDynamicSpeedOverlay && abs(deltaX) > 10f) {
                      gestureType = "speed_control"
                    } else if (!areControlsLocked) {
                      gestureType = if (abs(deltaX) > abs(deltaY) * 1.5f) {
                        "horizontal"
                      } else if (abs(deltaY) > abs(deltaX) * 1.5f) {
                        "vertical"
                      } else {
                        null
                      }
                    }

                    // Initialize gesture-specific state
                    when (gestureType) {
                      "speed_control" -> {
                        dynamicSpeedStartX = currentPosition.x
                        dynamicSpeedStartValue = MpvPlayer.mpvOrNull?.getPropertyFloat("speed") ?: multipleSpeedGesture
                      }
                      "vertical" -> {
                        if ((brightnessGesture || volumeGesture) && !isLongPressing) {
                          isVerticalGestureActive = true
                          startingY = 0f
                          mpvVolumeStartingY = 0f
                          originalVolume = viewModel.currentVolume.value
                          originalPreciseVolume = viewModel.currentVolumePercent()
                          originalMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
                          originalBrightness = viewModel.currentBrightness.value
                          lastVolumeValue = originalVolume
                          lastPreciseVolume = originalPreciseVolume
                          lastMPVVolumeValue = originalMPVVolume ?: 100
                          lastBrightnessValue = originalBrightness
                        }
                      }
                    }
                  }

                  // Handle the appropriate gesture
                  when (gestureType) {
                    "speed_control" -> {
                      if (!showDynamicSpeedOverlay) return@forEach
                      if (isLongPressing && isDynamicSpeedControlActive && paused == false) {
                        change.consume()

                        val speedPresets = listOf(0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f)
                        val screenWidth = size.width.toFloat()

                        val deltaX = currentPosition.x - dynamicSpeedStartX
                        val swipeDetectionThreshold = 10.dp.toPx()

                        if (!hasSwipedEnough && abs(deltaX) >= swipeDetectionThreshold) {
                          hasSwipedEnough = true
                          viewModel.playerUpdate.update { PlayerUpdates.DynamicSpeedControl(lastAppliedSpeed, true) }
                        }

                        if (hasSwipedEnough) {
                          val presetsRange = speedPresets.size - 1
                          val indexDelta = (deltaX / screenWidth) * presetsRange * 3.5f

                          val startIndex = speedPresets.indexOfFirst {
                            abs(it - dynamicSpeedStartValue) < 0.01f
                          }.takeIf { it >= 0 } ?: 4

                          val newIndex = (startIndex + indexDelta.toInt()).coerceIn(0, speedPresets.size - 1)
                          val newSpeed = speedPresets[newIndex]

                          if (abs(lastAppliedSpeed - newSpeed) > 0.01f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastAppliedSpeed = newSpeed
                            MpvPlayer.mpvOrNull?.setPropertyFloat("speed", newSpeed)
                            viewModel.playerUpdate.update { PlayerUpdates.DynamicSpeedControl(newSpeed, true) }
                          }
                        }
                      }
                    }
                    "vertical" -> {
                      if ((brightnessGesture || volumeGesture) && !isLongPressing &&
                        startPosition.y > topSystemGuardPx &&
                        startPosition.y < size.height - bottomSystemGuardPx
                      ) {
                        val amount = currentPosition.y - startPosition.y

                        val changeVolume: () -> Unit = {
                          val liveSystemVolume = viewModel.currentVolume.value
                          val liveMpvVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
                          val isIncreasingVolumeBoost: (Float) -> Boolean = {
                            volumeBoostingCap > 0 && liveSystemVolume == viewModel.maxVolume &&
                              (!usePreciseVolume || liveMpvVolume >= 100) &&
                              liveMpvVolume - 100 < volumeBoostingCap && amount < 0
                          }
                          val isDecreasingVolumeBoost: (Float) -> Boolean = {
                            volumeBoostingCap > 0 && liveSystemVolume == viewModel.maxVolume &&
                              liveMpvVolume - 100 in 1..volumeBoostingCap && amount > 0
                          }

                          if (isIncreasingVolumeBoost(amount) || isDecreasingVolumeBoost(amount)) {
                            if (mpvVolumeStartingY == 0f) {
                              startingY = 0f
                              originalVolume = liveSystemVolume
                              originalMPVVolume = liveMpvVolume
                              mpvVolumeStartingY = currentPosition.y
                            }
                            val newMPVVolume = calculateNewVerticalGestureValue(
                              originalMPVVolume ?: 100,
                              mpvVolumeStartingY,
                              currentPosition.y,
                              mpvVolumeGestureSens,
                            ).coerceIn(100..volumeBoostingCap + 100)

                            if (newMPVVolume != lastMPVVolumeValue) {
                              viewModel.changeMPVVolumeTo(newMPVVolume)
                              lastMPVVolumeValue = newMPVVolume
                            }
                          } else if (usePreciseVolume) {
                            if (startingY == 0f) {
                              mpvVolumeStartingY = 0f
                              originalMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: liveMpvVolume
                              originalPreciseVolume = viewModel.currentVolumePercent()
                              startingY = currentPosition.y
                            }
                            val newPreciseVolume = calculateNewVerticalGestureValue(
                              originalPreciseVolume,
                              startingY,
                              currentPosition.y,
                              preciseVolumeSens,
                            ).coerceIn(viewModel.volumePercentRange())

                            if (newPreciseVolume != lastPreciseVolume) {
                              viewModel.changePreciseVolumeTo(newPreciseVolume)
                              lastPreciseVolume = newPreciseVolume
                              lastVolumeValue = viewModel.currentVolume.value
                              lastMPVVolumeValue = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: liveMpvVolume
                            }
                            val pctRange = viewModel.volumePercentRange()
                            val unclampedPct = calculateNewVerticalGestureValue(
                              originalPreciseVolume,
                              startingY,
                              currentPosition.y,
                              preciseVolumeSens,
                            )
                            val prevOver = viewModel.volumeOverscroll.value
                            val nextOver = when {
                              unclampedPct < pctRange.first -> -((pctRange.first - unclampedPct) / 25f).let { it / (1f + it) }
                              unclampedPct > pctRange.last && volumeBoostingCap == 0 -> ((unclampedPct - pctRange.last) / 25f).let { it / (1f + it) }
                              else -> 0f
                            }
                            if (prevOver == 0f && nextOver != 0f) {
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.updateVolumeOverscroll(nextOver)
                          } else {
                            if (startingY == 0f) {
                              mpvVolumeStartingY = 0f
                              originalMPVVolume = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: liveMpvVolume
                              originalVolume = liveSystemVolume
                              startingY = currentPosition.y
                            }
                            val newVolume = calculateNewVerticalGestureValue(
                              originalVolume,
                              startingY,
                              currentPosition.y,
                              volumeGestureSens,
                            )

                            if (newVolume != lastVolumeValue) {
                              viewModel.changeVolumeTo(newVolume)
                              lastVolumeValue = newVolume
                            }
                            val stepRange = viewModel.volumeRangeSteps()
                            val prevOver = viewModel.volumeOverscroll.value
                            val nextOver = when {
                              newVolume < stepRange.first -> -((stepRange.first - newVolume) / 4f).let { it / (1f + it) }
                              newVolume > stepRange.last && volumeBoostingCap == 0 -> ((newVolume - stepRange.last) / 4f).let { it / (1f + it) }
                              else -> 0f
                            }
                            if (prevOver == 0f && nextOver != 0f) {
                              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.updateVolumeOverscroll(nextOver)
                          }

                          viewModel.displayVolumeSlider()
                        }
                        val changeBrightness: () -> Unit = {
                          if (startingY == 0f) startingY = currentPosition.y
                          val newBrightness = calculateNewVerticalGestureValue(
                            originalBrightness,
                            startingY,
                            currentPosition.y,
                            brightnessGestureSens,
                          )

                          if (abs(newBrightness - lastBrightnessValue) > 0.001f) {
                            viewModel.changeBrightnessTo(newBrightness)
                            lastBrightnessValue = newBrightness
                          }
                          val prevOver = viewModel.brightnessOverscroll.value
                          val nextOver = when {
                            newBrightness > 1f -> ((newBrightness - 1f) * 2.5f).let { it / (1f + it) }
                            newBrightness < 0f -> -((-newBrightness) * 2.5f).let { it / (1f + it) }
                            else -> 0f
                          }
                          if (prevOver == 0f && nextOver != 0f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          }
                          viewModel.updateBrightnessOverscroll(nextOver)

                          viewModel.displayBrightnessSlider()
                        }

                        when {
                          volumeGesture && brightnessGesture -> {
                            if (swapVolumeAndBrightness) {
                              if (currentPosition.x > size.width / 2) changeBrightness() else changeVolume()
                            } else {
                              if (currentPosition.x < size.width / 2) changeBrightness() else changeVolume()
                            }
                          }
                          brightnessGesture -> changeBrightness()
                          volumeGesture -> changeVolume()
                          else -> {}
                        }

                        change.consume()
                      }
                    }
                  }
                }
              }
            } else if (pointerCount > 1) {
              // Multi-finger gesture detected
              longPressJob.cancel()
              if (subtitleDragActive) {
                if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
                  val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
                  val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
                  val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
                  val currentScale = MpvPlayer.mpvOrNull?.getPropertyFloat("sub-scale") ?: subtitlesPreferences.subScale.get()
                  coroutineScope.launch(Dispatchers.IO) {
                    subtitleProfileRepository.saveProfile(key, subPos = lastSubtitlePos, subScale = currentScale)
                  }
                } else if (subtitlesPreferences.persistSubPos.get()) {
                  subtitlesPreferences.subPos.set(lastSubtitlePos)
                }
              }
              subtitleDragActive = false
              if (holdControlsActive) {
                holdControlsActive = false
                holdPrevY = 0f
                holdStartingY = 0f
                holdMpvStartingY = 0f
                viewModel.updateBrightnessOverscroll(0f)
                viewModel.updateVolumeOverscroll(0f)
                if (isLongPressing) {
                  isLongPressing = false
                  viewModel.playerUpdate.update { PlayerUpdates.None }
                }
              }
              if (gestureType != null) {
                when (gestureType) {
                  "vertical" -> {
                    if (brightnessGesture || volumeGesture) {
                      isVerticalGestureActive = false
                      startingY = 0f
                      viewModel.updateBrightnessOverscroll(0f)
                      viewModel.updateVolumeOverscroll(0f)
                      lastVolumeValue = viewModel.currentVolume.value
                      lastPreciseVolume = viewModel.currentVolumePercent()
                      lastMPVVolumeValue = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
                      lastBrightnessValue = viewModel.currentBrightness.value
                    }
                  }
                }
                gestureType = null
              }
              break
            }
          } while (event.changes.any { it.pressed })

          // Handle gesture end
          longPressJob.cancel()

          // Subtitle drag ended: the new position sticks, the pill auto-clears
          if (subtitleDragActive) {
            if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
              val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
              val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
              val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
              val currentScale = MpvPlayer.mpvOrNull?.getPropertyFloat("sub-scale") ?: subtitlesPreferences.subScale.get()
              coroutineScope.launch(Dispatchers.IO) {
                subtitleProfileRepository.saveProfile(key, subPos = lastSubtitlePos, subScale = currentScale)
              }
            } else if (subtitlesPreferences.persistSubPos.get()) {
              subtitlesPreferences.subPos.set(lastSubtitlePos)
            }
          }
          subtitleDragActive = false

          if (isLongPressing) {
            isLongPressing = false
            isDynamicSpeedControlActive = false
            hasSwipedEnough = false
            if (holdControlsActive) {
              holdControlsActive = false
              holdPrevY = 0f
              holdStartingY = 0f
              holdMpvStartingY = 0f
              viewModel.playerUpdate.update { PlayerUpdates.None }
              return@awaitEachGesture
            }
            if (!speedHoldActive) return@awaitEachGesture
            speedHoldActive = false
            // Ramp speed back down incrementally to avoid audio filter stutter
            val currentSpeed = MpvPlayer.mpvOrNull?.getPropertyFloat("speed") ?: multipleSpeedGesture
            val targetSpeed = originalSpeed
            val steps = 5
            val stepDelay = 16L
            coroutineScope.launch {
              for (i in 1..steps) {
                val t = i.toFloat() / steps
                val intermediateSpeed = currentSpeed + (targetSpeed - currentSpeed) * t
                MpvPlayer.mpvOrNull?.setPropertyFloat("speed", intermediateSpeed)
                if (i < steps) delay(stepDelay)
              }
            }
            viewModel.playerUpdate.update { PlayerUpdates.None }
          }

          when (gestureType) {
            "vertical" -> {
              if (brightnessGesture || volumeGesture) {
                isVerticalGestureActive = false
                startingY = 0f
                lastVolumeValue = viewModel.currentVolume.value
                lastPreciseVolume = viewModel.currentVolumePercent()
                lastMPVVolumeValue = MpvPlayer.mpvOrNull?.getPropertyInt("volume") ?: 100
                lastBrightnessValue = viewModel.currentBrightness.value
              }
            }
          }
        }
      }
      .pointerInput(pinchToZoomGesture, pinchToResizeSubtitles, panAndZoomEnabled, areControlsLocked, isVerticalGestureActive) {
        if ((!pinchToZoomGesture && !pinchToResizeSubtitles) || areControlsLocked || isVerticalGestureActive) return@pointerInput

        // Helper: get video display dimensions at 1x (how mpv fits the video to screen)
        fun videoDisplaySize(): Pair<Float, Float> {
          val sw = size.width.toFloat()
          val sh = size.height.toFloat()
          val va = MpvPlayer.mpvOrNull?.getPropertyDouble("video-params/aspect")?.toFloat() ?: (sw / sh)
          val sa = sw / sh
          return if (va >= sa) Pair(sw, sw / va) else Pair(sh * va, sh)
        }

        // Helper: apply pan with EMA smoothing and bounds clamping
        fun applyPan(
          dx: Float, dy: Float, scale: Float,
          smoothState: FloatArray, // [smoothX, smoothY, initialized]
          smoothFactor: Float = 0.5f,
        ) {
          val sw = size.width.toFloat()
          val sh = size.height.toFloat()
          if (sw <= 0 || sh <= 0) return
          val (bw, bh) = videoDisplaySize()
          // 1 finger pixel = 1 video pixel
          val curX = MpvPlayer.mpvOrNull?.getPropertyDouble("video-pan-x")?.toFloat() ?: 0f
          val curY = MpvPlayer.mpvOrNull?.getPropertyDouble("video-pan-y")?.toFloat() ?: 0f
          val targetX = curX + dx / (bw * scale)
          val targetY = curY + dy / (bh * scale)
          // Initialize smoothing on first call
          if (smoothState[2] == 0f) { smoothState[0] = targetX; smoothState[1] = targetY; smoothState[2] = 1f }
          smoothState[0] += (targetX - smoothState[0]) * smoothFactor
          smoothState[1] += (targetY - smoothState[1]) * smoothFactor
          // Bounds: video edge can't go past screen edge
          val maxPan = ((scale - 1f) / (2f * scale)).coerceAtLeast(0f)
          viewModel.setVideoPan(
            smoothState[0].coerceIn(-maxPan, maxPan),
            smoothState[1].coerceIn(-maxPan, maxPan),
          )
        }

        val subtitleTapSlopPx = 24.dp.toPx()
        val subtitleScaleActivationPx = 12.dp.toPx()
        val subtitleDoubleTapMaxDistancePx = 64.dp.toPx()

        awaitEachGesture {
          val firstDown = awaitFirstDown(requireUnconsumed = false)
          val firstPointerId = firstDown.id
          val firstStart = firstDown.position
          val gestureStartTime = System.currentTimeMillis()

          // null until both fingers are down, then true for subtitle resize
          // and false for the existing video pinch-to-zoom path.
          var subtitleMode: Boolean? = null
          var subtitleStartScale = 1f
          var subtitleScale = 1f
          var subtitleStartDist = 0f
          var subtitleScaleStarted = false
          var subtitleLastPercent = -1
          var subtitleHapticBucket = -1
          var secondPointerId: PointerId? = null
          var secondStart = Offset.Zero
          var secondDownTime = 0L
          var tapMidX = 0f
          var tapMidY = 0f
          var tapCandidate = true
          var maxConcurrentPointers = 0
          var maxPointerMovement = 0f

          var zoom = 0f
          var gestureStarted = false
          var prevDist = 0f
          var prevMidX = 0f
          var prevMidY = 0f
          val panSmooth = floatArrayOf(0f, 0f, 0f) // smoothX, smoothY, initialized

          do {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            if (pressed.isEmpty()) break

            maxConcurrentPointers = maxOf(maxConcurrentPointers, pressed.size)
            if (pressed.size > 2) tapCandidate = false

            // Capture the second finger as soon as it lands so movement
            // tracking can resolve both pointers' start positions.
            if (secondPointerId == null && pressed.size == 2) {
              val second = pressed.firstOrNull { it.id != firstPointerId }
              if (second != null) {
                secondPointerId = second.id
                secondStart = second.position
                secondDownTime = System.currentTimeMillis()
                tapMidX = (pressed[0].position.x + pressed[1].position.x) / 2f
                tapMidY = (pressed[0].position.y + pressed[1].position.y) / 2f
              }
            }

            // Track movement from each finger's landing point. A small,
            // short-lived two-finger touch is a tap, not a pinch.
            if (tapCandidate) {
              pressed.forEach { change ->
                val start = when (change.id) {
                  firstPointerId -> firstStart
                  secondPointerId -> secondStart
                  else -> null
                }
                if (start == null) {
                  tapCandidate = false
                } else {
                  maxPointerMovement = maxOf(maxPointerMovement, (change.position - start).getDistance())
                  if (maxPointerMovement > subtitleTapSlopPx) tapCandidate = false
                }
              }
            }

            if (pressed.size == 2) {
              val p1 = pressed[0].position
              val p2 = pressed[1].position
              val dx = p2.x - p1.x
              val dy = p2.y - p1.y
              val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
              val midX = (p1.x + p2.x) / 2f
              val midY = (p1.y + p2.y) / 2f

              if (subtitleMode == null) {
                // First frame with both fingers down: decide once whether
                // this gesture targets subtitles or the video.
                val currentSubPos = MpvPlayer.mpvOrNull?.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()
                val subtitleTouch = pinchToResizeSubtitles &&
                  hasVisibleSubtitleTrack() &&
                  isSubtitleScaleTouch(
                    midY,
                    size.width.toFloat(),
                    size.height.toFloat(),
                    currentVideoAspect(),
                    currentSubPos,
                  )
                subtitleMode = subtitleTouch

                if (subtitleTouch) {
                  subtitleStartScale = MpvPlayer.mpvOrNull?.getPropertyDouble("sub-scale")?.toFloat()
                    ?: subtitlesPreferences.subScale.get()
                  subtitleScale = subtitleStartScale
                  subtitleStartDist = dist.coerceAtLeast(1f)
                  subtitleLastPercent = (subtitleScale * 100).roundToInt()
                  subtitleHapticBucket = subtitleLastPercent / 10
                } else {
                  prevDist = dist
                  zoom = MpvPlayer.mpvOrNull?.getPropertyDouble("video-zoom")?.toFloat() ?: 0f
                  prevMidX = midX
                  prevMidY = midY
                }
              }

              if (subtitleMode == true) {
                if (!subtitleScaleStarted &&
                  abs(dist - subtitleStartDist) > subtitleScaleActivationPx
                ) {
                  subtitleScaleStarted = true
                }

                if (subtitleScaleStarted) {
                  val newScale = (subtitleStartScale.coerceAtLeast(0.01f) * (dist / subtitleStartDist))
                    .coerceIn(SubtitleScaleMin, SubtitleScaleMax)
                  if (abs(newScale - subtitleScale) > 0.001f) {
                    subtitleScale = newScale
                    MpvPlayer.mpvOrNull?.setPropertyFloat("sub-scale", newScale)
                    val percent = (newScale * 100).roundToInt()
                    if (percent != subtitleLastPercent) {
                      subtitleLastPercent = percent
                      viewModel.playerUpdate.update { PlayerUpdates.SubtitleScale(percent) }
                    }
                    val bucket = percent / 10
                    if (bucket != subtitleHapticBucket) {
                      subtitleHapticBucket = bucket
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                  }
                }
                pressed.forEach { it.consume() }
              } else if (pinchToZoomGesture) {
                if (prevDist == 0f) {
                  // First frame — capture baseline
                  prevDist = dist
                  zoom = MpvPlayer.mpvOrNull?.getPropertyDouble("video-zoom")?.toFloat() ?: 0f
                  prevMidX = midX
                  prevMidY = midY
                } else {
                  // Activate on significant pinch movement
                  if (!gestureStarted && abs(dist - prevDist) > 5f) {
                    gestureStarted = true
                    viewModel.playerUpdate.update { PlayerUpdates.VideoZoom }
                  }

                  if (gestureStarted) {
                    // Per-frame zoom: small delta from previous distance → naturally smooth
                    val zoomDelta = ln((dist / prevDist).toDouble()).toFloat() * 1.2f
                    zoom = (zoom + zoomDelta).coerceIn(-1f, 3f)
                    viewModel.setVideoZoom(zoom)

                    // Simultaneous pan while pinching
                    if (panAndZoomEnabled) {
                      applyPan(midX - prevMidX, midY - prevMidY, 2f.pow(zoom), panSmooth)
                    }
                  }

                  prevDist = dist
                  prevMidX = midX
                  prevMidY = midY
                }

                pressed.forEach { it.consume() }
              }
            } else if (pressed.size < 2 && subtitleMode != null) {
              break
            } else if (pressed.size < 2 && prevDist != 0f) {
              break
            }
          } while (event.changes.any { it.pressed })

          if (subtitleMode == true) {
            val tracker = subtitleTwoFingerTapTracker
            if (subtitleScaleStarted) {
              // Persist once when the pinch ends, not on every frame.
              if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
                val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
                val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
                val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
                val currentPos = MpvPlayer.mpvOrNull?.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()
                coroutineScope.launch(Dispatchers.IO) {
                  subtitleProfileRepository.saveProfile(key, subPos = currentPos, subScale = subtitleScale)
                }
              } else if (abs(subtitleScale - subtitlesPreferences.subScale.get()) > 0.001f) {
                subtitlesPreferences.subScale.set(subtitleScale)
              }
              tracker.clear()
            } else {
              val now = System.currentTimeMillis()
              val duration = now - gestureStartTime
              val startGap = secondDownTime - gestureStartTime
              val isValidTap = tapCandidate &&
                maxConcurrentPointers == 2 &&
                secondPointerId != null &&
                duration <= SubtitleTwoFingerTapMaxDurationMs &&
                startGap in 0..SubtitleTwoFingerTapMaxStartGapMs &&
                maxPointerMovement <= subtitleTapSlopPx

              if (isValidTap) {
                val distanceFromLastTap = if (tracker.lastTapTimeMs > 0L) {
                  sqrt(
                    (tapMidX - tracker.lastTapX) * (tapMidX - tracker.lastTapX) +
                    (tapMidY - tracker.lastTapY) * (tapMidY - tracker.lastTapY),
                  )
                } else {
                  Float.MAX_VALUE
                }
                val elapsedSinceLastTap = now - tracker.lastTapTimeMs
                val isDoubleTap = tracker.lastTapTimeMs > 0L &&
                  elapsedSinceLastTap in 0..SubtitleDoubleTapWindowMs &&
                  distanceFromLastTap <= subtitleDoubleTapMaxDistancePx

                if (isDoubleTap) {
                  tracker.clear()
                  MpvPlayer.mpvOrNull?.setPropertyFloat("sub-scale", 1f)
                  if (subtitlesPreferences.subtitleScope.get() == SubtitleScope.PER_TITLE) {
                    val mediaTitle = viewModel.currentMediaTitle.ifBlank { MpvPlayer.mpvOrNull?.getPropertyString("media-title") ?: "" }
                    val filePath = viewModel.currentFilePath ?: MpvPlayer.mpvOrNull?.getPropertyString("path")
                    val key = subtitleProfileRepository.resolveKey(mediaTitle, filePath)
                    val currentPos = MpvPlayer.mpvOrNull?.getPropertyInt("sub-pos") ?: subtitlesPreferences.subPos.get()
                    coroutineScope.launch(Dispatchers.IO) {
                      subtitleProfileRepository.saveProfile(key, subPos = currentPos, subScale = 1f)
                    }
                  } else {
                    subtitlesPreferences.subScale.set(1f)
                  }
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  viewModel.playerUpdate.update {
                    PlayerUpdates.SubtitleScale(100, isReset = true)
                  }
                } else {
                  tracker.lastTapTimeMs = now
                  tracker.lastTapX = tapMidX
                  tracker.lastTapY = tapMidY
                }
              } else {
                tracker.clear()
              }
            }
          }
        }
      }
      // Single-finger pan (only when Pan & Zoom enabled and zoomed in)
      .pointerInput(panAndZoomEnabled, pinchToZoomGesture, areControlsLocked, isVerticalGestureActive) {
        if (!panAndZoomEnabled || !pinchToZoomGesture || areControlsLocked || isVerticalGestureActive) return@pointerInput

        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          var panning = false
          var prevX = down.position.x
          var prevY = down.position.y
          val startX = prevX
          val startY = prevY
          val panSmooth = floatArrayOf(0f, 0f, 0f)

          // Helper: get video display dimensions at 1x
          fun videoDisplaySize(): Pair<Float, Float> {
            val sw = size.width.toFloat()
            val sh = size.height.toFloat()
            val va = MpvPlayer.mpvOrNull?.getPropertyDouble("video-params/aspect")?.toFloat() ?: (sw / sh)
            val sa = sw / sh
            return if (va >= sa) Pair(sw, sw / va) else Pair(sh * va, sh)
          }

          do {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }

            if (pressed.size == 1) {
              val change = pressed[0]
              val zoom = MpvPlayer.mpvOrNull?.getPropertyDouble("video-zoom")?.toFloat() ?: 0f
              if (zoom <= 0f) { continue }

              val pos = change.position

              // Activate after 20px drag threshold
              if (!panning) {
                val d = sqrt((pos.x - startX).let { it * it } + (pos.y - startY).let { it * it })
                if (d > 20f) { panning = true; prevX = pos.x; prevY = pos.y }
              }

              if (panning) {
                val sw = size.width.toFloat()
                val sh = size.height.toFloat()
                if (sw > 0 && sh > 0) {
                  val scale = 2f.pow(zoom)
                  val (bw, bh) = videoDisplaySize()
                  val curX = MpvPlayer.mpvOrNull?.getPropertyDouble("video-pan-x")?.toFloat() ?: 0f
                  val curY = MpvPlayer.mpvOrNull?.getPropertyDouble("video-pan-y")?.toFloat() ?: 0f
                  val targetX = curX + (pos.x - prevX) / (bw * scale)
                  val targetY = curY + (pos.y - prevY) / (bh * scale)
                  // Initialize smoothing on first pan frame
                  if (panSmooth[2] == 0f) { panSmooth[0] = targetX; panSmooth[1] = targetY; panSmooth[2] = 1f }
                  panSmooth[0] += (targetX - panSmooth[0]) * 0.5f
                  panSmooth[1] += (targetY - panSmooth[1]) * 0.5f
                  val maxPan = ((scale - 1f) / (2f * scale)).coerceAtLeast(0f)
                  viewModel.setVideoPan(
                    panSmooth[0].coerceIn(-maxPan, maxPan),
                    panSmooth[1].coerceIn(-maxPan, maxPan),
                  )
                  prevX = pos.x
                  prevY = pos.y
                }
                change.consume()
              }
            } else if (pressed.size > 1) {
              break
            }
          } while (event.changes.any { it.pressed })
        }
      }
      .pointerInput(
        horizontalSwipeToSeek,
        areControlsLocked,
        gesturePreferences,
        isVerticalGestureActive,
        horizontalSwipeSecondsPerCm,
        fullSwipeSeekMode,
        density,
      ) {
        if (!horizontalSwipeToSeek || areControlsLocked || isVerticalGestureActive) return@pointerInput

        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          val startPosition = down.position
          val startTime = System.currentTimeMillis()

          var gestureType: String? = null
          var hasStartedSeeking = false
          var initialVideoPosition = 0f
          var lastClampedPosition = 0f
          var wasPlayerAlreadyPaused = false
          val secondsPerCm = horizontalSwipeSecondsPerCm.coerceIn(1f, 10f)
          val fullSwipeSeconds = when (fullSwipeSeekMode) {
            FullSwipeSeekMode.ThreeMinutes -> SWIPE_SEEK_FULL_SWIPE_SECONDS
            FullSwipeSeekMode.WholeVideo ->
              (duration?.toFloat() ?: 0f)
                .takeIf { it > 0f }
                ?: SWIPE_SEEK_FULL_SWIPE_SECONDS
          }

          do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }

            if (pointerCount == 1) {
              event.changes.forEach { change ->
                if (change.pressed) {
                  val currentPosition = change.position
                  val deltaX = currentPosition.x - startPosition.x
                  val deltaY = currentPosition.y - startPosition.y
                  val timeSinceStart = System.currentTimeMillis() - startTime

                  // Tablet-specific responsive swipe gesture vs standard phone gesture.
                  // Seek distance is normalized by physical finger travel, so the
                  // pixel gate must not be absurdly low: an ordinary tap (touch slop
                  // ~8dp, often >18px on high-density tablets) could previously fire
                  // the swipe-seek, which transiently pauses, exact-seeks and resumes
                  // — the reported "video pauses/freezes ~0.5-1s after a seek lands"
                  // on tablets. Require a real swipe: past slop, clear horizontal
                  // dominance, and a short time gate.
                  val horizontalSlopPx = with(density) { 24.dp.toPx() }
                  val isGestureTriggered = if (isTablet) {
                    abs(deltaX) > horizontalSlopPx && abs(deltaX) > abs(deltaY) * 1.6f && timeSinceStart > 80L
                  } else {
                    abs(deltaX) > 30f && abs(deltaX) > abs(deltaY) * 2f && timeSinceStart > 100L
                  }

                  if (gestureType == null &&
                      isGestureTriggered &&
                      !isLongPressing && // Don't conflict with long press
                      !isDynamicSpeedControlActive && // Don't conflict with speed control
                      panelShown == Panels.None) { // Only when no panels are shown

                    gestureType = "horizontal_seek"
                    hasStartedSeeking = true
                    initialVideoPosition = if (viewModel.isMedia3Active.value) {
                      viewModel.precisePosition.value
                    } else {
                      (MpvPlayer.mpvOrNull?.getPropertyDouble("time-pos")
                        ?: MpvPlayer.mpvOrNull?.propFlow<Int>("time-pos")?.value?.toDouble()
                        ?: 0.0).toFloat()
                    }

                    // Pause before seeking to prevent decoder stalls.
                    // Transient: keeps audio focus for an instant resume.
                    wasPlayerAlreadyPaused = paused ?: false
                    if (!wasPlayerAlreadyPaused) {
                      viewModel.pause(transientPause = true)
                    }

                    // Show seekbar and start seeking mode (same as seekbar scrubbing)
                    viewModel.showSeekBar()
                    change.consume()
                  }

                  if (gestureType == "horizontal_seek" && hasStartedSeeking) {
                    // Physical finger travel maps to playback time at the
                    // configured seconds per centimetre (7 s/cm by default),
                    // with a full-width swipe reaching the configured
                    // full-swipe target (3 minutes or the whole video).
                    val seekAmount = swipeSeekSeconds(
                      fraction = deltaX / size.width.toFloat().coerceAtLeast(1f),
                      travelDp = abs(deltaX) / density.density,
                      widthDp = size.width / density.density,
                      secondsPerCm = secondsPerCm,
                      fullSwipeSeconds = fullSwipeSeconds,
                    )
                    val targetPosition = (initialVideoPosition + seekAmount).coerceAtLeast(0f)
                    // Prefer the live mpv duration if the Compose state has not
                    // received it yet. A missing duration must NOT clamp every
                    // forward seek to zero.
                    val maxDuration = (duration?.toFloat()?.takeIf { it > 0f }
                      ?: if (viewModel.isMedia3Active.value) {
                        viewModel.preciseDuration.value.takeIf { it > 0f }
                      } else {
                        MpvPlayer.mpvOrNull?.getPropertyDouble("duration")?.toFloat()?.takeIf { it > 0f }
                      })
                      ?: 0f

                    // Stop just short of EOF when duration is known. If duration
                    // is temporarily unavailable, keep the calculated target.
                    val clampedPosition = if (maxDuration > 0f) {
                      targetPosition.coerceAtMost(
                        (maxDuration - SWIPE_SEEK_EOF_GUARD_SECONDS)
                          .coerceAtLeast(initialVideoPosition)
                          .coerceAtMost(maxDuration),
                      )
                    } else {
                      targetPosition
                    }
                    lastClampedPosition = clampedPosition

                    // Quantize to whole seconds with rounding (not truncation) so tiny
                    // finger jitter around a second boundary doesn't flip the display
                    // back and forth. This single value drives the mpv seek, the
                    // center pill and the seekbar preview so they can't disagree.
                    val previewSecond = clampedPosition.roundToInt()
                    val currentPos = previewSecond
                    val seekDelta = previewSecond - initialVideoPosition.roundToInt()

                    // Do not issue a new mpv seek on every pointer event.
                    // Rapid queued seeks can complete out of order: a later
                    // forward seek may briefly land, then an older seek can
                    // pull playback back. Keep the preview responsive while
                    // dragging and apply ONE exact seek when the gesture ends.

                    // Format and display time position updates
                    val currentTimeStr = formatSeekTime(currentPos)

                    // Format seek delta with +/- prefix
                    val deltaStr = if (seekDelta >= 0) {
                      "+${formatSeekTime(seekDelta)}"
                    } else {
                      "-${formatSeekTime(-seekDelta)}"
                    }

                    viewModel.playerUpdate.update {
                      PlayerUpdates.HorizontalSeek(currentTimeStr, deltaStr, previewSecond.toFloat())
                    }

                    change.consume()
                  }
                }
              }
            } else if (pointerCount > 1) {
              // Multi-finger detected, cancel horizontal seek
              if (hasStartedSeeking) {
                hasStartedSeeking = false
                // Clean up seeking state without showing controls
                viewModel.playerUpdate.update { PlayerUpdates.None }
                viewModel.hideSeekBar()
              }
              break
            }
          } while (event.changes.any { it.pressed })

          // Apply the final exact seek when gesture ends, ordered
          // seek-then-resume so playback can't resume at the pre-seek
          // position before the seek lands (post-seek stall on slow devices).
          if (hasStartedSeeking) {
            val target = lastClampedPosition.roundToInt()
            if (!wasPlayerAlreadyPaused) {
              viewModel.seekToAndResume(target, exact = true)
            } else {
              viewModel.seekTo(target, isScrubbing = false, exact = true)
            }
            viewModel.playerUpdate.update { PlayerUpdates.None }
            viewModel.hideSeekBar()
          }
        }
      }
      .pointerInput(
        trackpadGestures,
        areControlsLocked,
        panelShown,
        allowGesturesInPanels,
        horizontalSwipeToSeek,
        brightnessGesture,
        volumeGesture,
        swapVolumeAndBrightness,
      ) {
        if (!trackpadGestures) return@pointerInput
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            if (event.type != PointerEventType.Scroll) continue
            if (areControlsLocked || (panelShown != Panels.None && !allowGesturesInPanels)) continue
            val change = event.changes.firstOrNull() ?: continue
            val delta = change.scrollDelta
            if (abs(delta.x) >= abs(delta.y) && abs(delta.x) > 0f && horizontalSwipeToSeek) {
              if (!trackpadSeekActive) {
                trackpadSeekActive = true
                trackpadWasPaused = paused == true
                trackpadSeekDeltaSeconds = 0f
                trackpadSeekBasePos = if (viewModel.isMedia3Active.value) {
                  viewModel.precisePosition.value.takeIf { it > 0f } ?: (viewModel.pos?.toFloat() ?: 0f)
                } else {
                  MpvPlayer.mpvOrNull?.getPropertyDouble("time-pos")?.toFloat()
                    ?: (viewModel.pos?.toFloat() ?: 0f)
                }
                viewModel.showSeekBar()
              }
              val maxDuration = (duration?.toFloat()?.takeIf { it > 0f }
                ?: if (viewModel.isMedia3Active.value) {
                  viewModel.preciseDuration.value.takeIf { it > 0f }
                } else {
                  MpvPlayer.mpvOrNull?.getPropertyDouble("duration")?.toFloat()?.takeIf { it > 0f }
                }) ?: 0f
              trackpadSeekDeltaSeconds += delta.x * 5f
              val rawTarget = (trackpadSeekBasePos + trackpadSeekDeltaSeconds).coerceAtLeast(0f)
              val clamped = if (maxDuration > 0f) {
                rawTarget.coerceAtMost(
                  (maxDuration - SWIPE_SEEK_EOF_GUARD_SECONDS)
                    .coerceAtLeast(trackpadSeekBasePos)
                    .coerceAtMost(maxDuration),
                )
              } else {
                rawTarget
              }
              trackpadLastClampedPos = clamped
              val previewSecond = clamped.roundToInt()
              val seekDelta = previewSecond - trackpadSeekBasePos.roundToInt()
              val currentTimeStr = formatSeekTime(previewSecond)
              val deltaStr = if (seekDelta >= 0) {
                "+${formatSeekTime(seekDelta)}"
              } else {
                "-${formatSeekTime(-seekDelta)}"
              }
              viewModel.playerUpdate.update {
                PlayerUpdates.HorizontalSeek(currentTimeStr, deltaStr, previewSecond.toFloat())
              }
              trackpadScrollSeq++
              change.consume()
            } else if (abs(delta.y) > abs(delta.x) && abs(delta.y) > 0f) {
              val isLeftSide = change.position.x < size.width / 2f
              val adjustBrightness = when {
                brightnessGesture && volumeGesture -> if (swapVolumeAndBrightness) !isLeftSide else isLeftSide
                brightnessGesture -> true
                volumeGesture -> false
                else -> continue
              }
              if (adjustBrightness) {
                val nextBrightness = (viewModel.currentBrightness.value - delta.y * 0.04f).coerceIn(0f, 1f)
                viewModel.changeBrightnessTo(nextBrightness)
                viewModel.displayBrightnessSlider()
              } else {
                trackpadVerticalVolumeAccum += -delta.y
                val steps = trackpadVerticalVolumeAccum.toInt()
                if (steps != 0) {
                  trackpadVerticalVolumeAccum -= steps
                  val stepRange = viewModel.volumeRangeSteps()
                  val nextVol = (viewModel.currentVolume.value + steps).coerceIn(stepRange.first, stepRange.last)
                  viewModel.changeVolumeTo(nextVol)
                }
                viewModel.displayVolumeSlider()
              }
              change.consume()
            }
          }
        }
      },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoubleTapToSeekOvals(
  amount: Int,
  text: String?,
  showOvals: Boolean,
  showSeekIcon: Boolean,
  showSeekTime: Boolean,
  interactionSource: MutableInteractionSource,
  modifier: Modifier = Modifier,
) {
  val gesturePreferences = koinInject<GesturePreferences>()
  val doubleTapSeekAreaWidth by gesturePreferences.doubleTapSeekAreaWidth.collectAsState()
  val seekAreaFraction = doubleTapSeekAreaWidth / 100f

  var lastNonZeroAmount by remember { mutableIntStateOf(0) }
  LaunchedEffect(amount) {
    if (amount != 0) {
      lastNonZeroAmount = amount
    }
  }
  val displayAmount = if (amount != 0) amount else lastNonZeroAmount

  val alpha by animateFloatAsState(
    targetValue = if (amount == 0) 0f else 1f,
    animationSpec = tween(durationMillis = if (amount == 0) 260 else 120),
    label = "double_tap_animation_alpha",
  )

  // Scale animation for text
  var scaleTarget by remember { mutableStateOf(1f) }
  val scale by animateFloatAsState(
      targetValue = scaleTarget,
      animationSpec = tween(durationMillis = 150),
      label = "text_scale"
  )

  LaunchedEffect(amount) {
      if (amount != 0) {
          scaleTarget = 1.2f
          delay(100)
          scaleTarget = 1f
      } else {
        scaleTarget = 1f
      }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = if (displayAmount > 0) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    CompositionLocalProvider(
      LocalRippleConfiguration provides playerRippleConfiguration,
    ) {
      if (amount != 0 || alpha > 0.01f) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(seekAreaFraction)
            .alpha(alpha),
          contentAlignment = Alignment.Center,
        ) {
          if (showOvals) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(if (displayAmount > 0) RightSideOvalShape else LeftSideOvalShape)
                .background(Color.White.copy(alpha = 0.2f * alpha))
                .indication(interactionSource, ripple()),
            )
          }
          if (showSeekIcon || showSeekTime) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (displayAmount < 0) {
                    CombiningChevronsAnimation(isRight = false, trigger = displayAmount)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "-${abs(displayAmount)}s",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        modifier = Modifier.scale(scale)
                    )
                } else {
                    Text(
                        text = "+${abs(displayAmount)}s",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        modifier = Modifier.scale(scale)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CombiningChevronsAnimation(isRight = true, trigger = displayAmount)
                }
            }
          }
        }
      }
    }
  }
}

fun calculateNewVerticalGestureValue(originalValue: Int, startingY: Float, newY: Float, sensitivity: Float): Int {
  // roundToInt, not toInt: truncation biases toward zero, so upward swipes
  // needed ~1 full extra step of travel per notch while downward swipes fired
  // early — skipping percentage values asymmetrically. Rounding makes every
  // step symmetric around whole numbers.
  return originalValue + ((startingY - newY) * sensitivity).roundToInt()
}

fun calculateNewVerticalGestureValue(originalValue: Float, startingY: Float, newY: Float, sensitivity: Float): Float {
  return originalValue + ((startingY - newY) * sensitivity)
}

private fun formatSeekTime(seconds: Int): String {
  val absSeconds = kotlin.math.abs(seconds)
  val hours = absSeconds / 3600
  val minutes = (absSeconds % 3600) / 60
  val secs = absSeconds % 60
  return if (hours > 0) {
    String.format("%d:%02d:%02d", hours, minutes, secs)
  } else {
    String.format("%02d:%02d", minutes, secs)
  }
}

@Composable
fun CombiningChevronsAnimation(
    isRight: Boolean,
    trigger: Int,
    modifier: Modifier = Modifier
) {
    // List of active animations (unique IDs)
    val animations = remember { mutableStateListOf<Long>() }

    // Fire a new animation whenever trigger changes
    LaunchedEffect(trigger) {
        animations.add(System.nanoTime())
    }

    Row(modifier = modifier) {
        Box {
             // Static Chevron
             Icon(
                imageVector = if (isRight) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )

            // Render active moving chevrons
            animations.forEach { animId ->
                key(animId) {
                    MovingChevron(
                        isRight = isRight,
                        onFinished = { animations.remove(animId) }
                    )
                }
            }
        }
    }
}

@Composable
fun MovingChevron(
    isRight: Boolean,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(250, easing = LinearEasing)
        )
        onFinished()
    }

    val startOffset = if (isRight) -15f else 15f
    val currentOffset = startOffset * (1f - progress.value)
    val alpha = 1f - progress.value

    Icon(
        imageVector = if (isRight) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowLeft,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier
            .size(48.dp)
            .alpha(alpha)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(x = currentOffset.dp.roundToPx(), y = 0)
                }
            }
    )
}

