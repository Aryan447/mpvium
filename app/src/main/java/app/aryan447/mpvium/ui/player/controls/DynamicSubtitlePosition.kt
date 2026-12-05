package app.aryan447.mpvium.ui.player.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.ui.player.MpvPlayer
import app.aryan447.mpvium.ui.player.VideoAspect
import `is`.xyz.mpv.propFlow
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Computes the vertical reference range `(topPx, heightPx)` that mpv uses to
 * interpret `sub-pos` (0..100).
 *
 * When `sub-use-margins` is enabled (the default), mpv positions subtitles
 * across the entire window container. When disabled, mpv constrains subtitles
 * to the rendered video frame (accounting for aspect-fit letterboxing and
 * zoom).
 */
internal fun subtitleReferenceRect(
  containerWidth: Float,
  containerHeight: Float,
  useMargins: Boolean,
  aspect: VideoAspect,
  videoZoom: Float,
  videoAspectRatio: Double?,
): Pair<Float, Float> {
  if (containerWidth <= 0f || containerHeight <= 0f) {
    return 0f to containerHeight
  }
  if (useMargins || aspect == VideoAspect.Stretch || aspect == VideoAspect.Crop) {
    return 0f to containerHeight
  }
  if (videoAspectRatio == null || videoAspectRatio <= 0.0) {
    return 0f to containerHeight
  }
  val containerAspect = (containerWidth / containerHeight).toDouble()
  val baseHeight = if (containerAspect > videoAspectRatio) {
    containerHeight
  } else {
    (containerWidth / videoAspectRatio).toFloat()
  }
  val zoomScale = 2f.pow(videoZoom)
  val scaledHeight = (baseHeight * zoomScale).coerceAtMost(containerHeight)
  val top = (containerHeight - scaledHeight) / 2f
  return top to scaledHeight
}

/**
 * Calculates the maximum `sub-pos` (0..100) that keeps the bottom of subtitles
 * at least [gapPx] above [controlsTopY] in container coordinates.
 */
internal fun calculateMaxSubPosAboveControls(
  controlsTopY: Float,
  gapPx: Float,
  containerWidth: Float,
  containerHeight: Float,
  useMargins: Boolean,
  aspect: VideoAspect,
  videoZoom: Float,
  videoAspectRatio: Double?,
): Int {
  if (containerHeight <= 0f || controlsTopY <= 0f || controlsTopY >= containerHeight) {
    return 100
  }
  val (refTop, refHeight) = subtitleReferenceRect(
    containerWidth = containerWidth,
    containerHeight = containerHeight,
    useMargins = useMargins,
    aspect = aspect,
    videoZoom = videoZoom,
    videoAspectRatio = videoAspectRatio,
  )
  if (refHeight <= 0f) return 100
  val desiredBottomY = controlsTopY - gapPx
  val fraction = ((desiredBottomY - refTop) / refHeight).coerceIn(0f, 1f)
  return (fraction * 100f).toInt().coerceIn(0, 100)
}

private fun readCurrentVideoAspect(): Double? {
  if (!MpvPlayer.isReady) return null
  val aspect = MpvPlayer.mpv.getPropertyDouble("video-params/aspect") ?: return null
  if (aspect <= 0.0) return null
  val rotate = MpvPlayer.mpv.getPropertyInt("video-params/rotate") ?: 0
  return if (rotate % 180 == 90) 1.0 / aspect else aspect
}

private fun applyMpvSubPos(pos: Int) {
  if (!MpvPlayer.isReady) return
  val clamped = pos.coerceIn(0, 150)
  MpvPlayer.mpv.setPropertyInt("sub-pos", clamped)
  MpvPlayer.mpv.setPropertyInt("secondary-sub-pos", (clamped - 10).coerceIn(0, 110))
}

/**
 * Returns true only when [baseSubPos] places subtitles below the seekbar's top
 * edge ([seekbarTopY]) in the active subtitle reference rect.
 */
internal fun isSubtitleBelowSeekbar(
  baseSubPos: Int,
  seekbarTopY: Float,
  containerWidth: Float,
  containerHeight: Float,
  useMargins: Boolean,
  aspect: VideoAspect,
  videoZoom: Float,
  videoAspectRatio: Double?,
): Boolean {
  if (containerHeight <= 0f || seekbarTopY <= 0f || seekbarTopY >= containerHeight) {
    return false
  }
  val seekbarMaxSubPos = calculateMaxSubPosAboveControls(
    controlsTopY = seekbarTopY,
    gapPx = 0f,
    containerWidth = containerWidth,
    containerHeight = containerHeight,
    useMargins = useMargins,
    aspect = aspect,
    videoZoom = videoZoom,
    videoAspectRatio = videoAspectRatio,
  )
  return baseSubPos > seekbarMaxSubPos
}

/**
 * Dynamically shifts mpv's `sub-pos` (and `secondary-sub-pos`) upward when
 * player controls are visible and subtitles would otherwise fall below the
 * seekbar, then smoothly restores the user's configured position when controls
 * hide.
 *
 * Never persists the temporary offset to preferences or subtitle profiles.
 */
@Composable
internal fun DynamicSubtitlePositionEffect(
  enabled: Boolean,
  controlsShown: Boolean,
  hasSeekbar: Boolean,
  seekbarTopY: Float,
  controlsTopY: Float,
  gapPx: Float,
  containerWidth: Float,
  containerHeight: Float,
  aspect: VideoAspect,
  videoZoom: Float,
  reduceMotion: Boolean,
  subtitlesPreferences: SubtitlesPreferences,
) {
  if (!MpvPlayer.isReady) return

  val defaultSubPos = subtitlesPreferences.subPos.get()
  var baseSubPos by remember {
    mutableIntStateOf(MpvPlayer.mpv.getPropertyInt("sub-pos") ?: defaultSubPos)
  }
  var isShiftedOrReturning by remember { mutableStateOf(false) }
  val animatable = remember { Animatable(baseSubPos.toFloat()) }
  val pendingWrites = remember { mutableSetOf<Int>() }
  var lastWrittenPos by remember { mutableStateOf<Int?>(null) }

  val mpvSubPos by MpvPlayer.mpv.propFlow<Int>("sub-pos").collectAsState()
  LaunchedEffect(mpvSubPos) {
    val current = mpvSubPos ?: return@LaunchedEffect
    if (pendingWrites.remove(current) || current == lastWrittenPos) {
      return@LaunchedEffect
    }
    baseSubPos = current
  }

  val useMargins = MpvPlayer.mpv.getPropertyString("sub-use-margins") != "no"
  val videoAspectRatio = remember(controlsShown, containerWidth, containerHeight, aspect) {
    readCurrentVideoAspect()
  }
  val targetMaxSubPos = remember(
    controlsTopY,
    gapPx,
    containerWidth,
    containerHeight,
    useMargins,
    aspect,
    videoZoom,
    videoAspectRatio,
  ) {
    calculateMaxSubPosAboveControls(
      controlsTopY = controlsTopY,
      gapPx = gapPx,
      containerWidth = containerWidth,
      containerHeight = containerHeight,
      useMargins = useMargins,
      aspect = aspect,
      videoZoom = videoZoom,
      videoAspectRatio = videoAspectRatio,
    )
  }

  val shouldShiftForSeekbar = remember(
    enabled,
    controlsShown,
    hasSeekbar,
    seekbarTopY,
    baseSubPos,
    containerWidth,
    containerHeight,
    useMargins,
    aspect,
    videoZoom,
    videoAspectRatio,
  ) {
    enabled &&
      controlsShown &&
      hasSeekbar &&
      isSubtitleBelowSeekbar(
        baseSubPos = baseSubPos,
        seekbarTopY = seekbarTopY,
        containerWidth = containerWidth,
        containerHeight = containerHeight,
        useMargins = useMargins,
        aspect = aspect,
        videoZoom = videoZoom,
        videoAspectRatio = videoAspectRatio,
      )
  }

  fun writeAnimatedPos(pos: Int) {
    val clamped = pos.coerceIn(0, 150)
    if (clamped == lastWrittenPos) return
    lastWrittenPos = clamped
    pendingWrites.add(clamped)
    applyMpvSubPos(clamped)
  }

  LaunchedEffect(shouldShiftForSeekbar, targetMaxSubPos, reduceMotion) {
    if (shouldShiftForSeekbar) {
      if (!isShiftedOrReturning) {
        val current = MpvPlayer.mpv.getPropertyInt("sub-pos") ?: defaultSubPos
        baseSubPos = current
        animatable.snapTo(current.toFloat())
      }
      val target = minOf(baseSubPos, targetMaxSubPos)
      if (target != animatable.value.roundToInt() || isShiftedOrReturning) {
        isShiftedOrReturning = true
        val spec = if (reduceMotion) snap<Float>() else playerControlsEnterAnimationSpec()
        animatable.animateTo(target.toFloat(), animationSpec = spec) {
          writeAnimatedPos(value.roundToInt())
        }
        writeAnimatedPos(target)
      }
    } else if (isShiftedOrReturning) {
      val currentMpv = MpvPlayer.mpv.getPropertyInt("sub-pos")
      if (currentMpv != null && lastWrittenPos != null && currentMpv != lastWrittenPos) {
        // User externally repositioned subtitles (e.g. via gesture) while controls were visible.
        baseSubPos = currentMpv
        animatable.snapTo(currentMpv.toFloat())
      } else {
        val spec = if (reduceMotion) snap<Float>() else playerControlsExitAnimationSpec()
        animatable.animateTo(baseSubPos.toFloat(), animationSpec = spec) {
          writeAnimatedPos(value.roundToInt())
        }
        writeAnimatedPos(baseSubPos)
      }
      isShiftedOrReturning = false
      pendingWrites.clear()
      lastWrittenPos = null
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      if (isShiftedOrReturning && MpvPlayer.isReady) {
        applyMpvSubPos(baseSubPos)
      }
    }
  }
}
