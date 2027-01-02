package app.aryan447.mpvium.ui.splash

import android.os.Build
import app.aryan447.mpvium.BuildConfig
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AppIcon
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Indicates whether the launch splash overlay has finished and unmounted.
 */
val LocalSplashFinished = compositionLocalOf { true }

/**
 * True only while the splash logo is moving (~510ms). Artwork loads start during
 * the static hold and pause here so decodes never compete with the animation.
 */
val LocalSplashAnimating = compositionLocalOf { false }

/** Lets artwork behind the splash hold back the reveal until it has loaded. */
val LocalSplashArtworkTracker = staticCompositionLocalOf<SplashArtworkTracker?> { null }

class SplashArtworkTracker {
  private var pending by mutableIntStateOf(0)
  val isIdle: Boolean get() = pending == 0

  suspend fun <T> track(block: suspend () -> T): T {
    pending++
    try {
      return block()
    } finally {
      pending--
    }
  }
}

/*
 * X-style zoom-through launch, timed from a 120fps recording of the X app:
 * 1. Hold at 1.0x until the launcher's opening animation has settled, plus a beat.
 * 2. Dip to 0.78x over 270ms.
 * 3. Grow exponentially for 240ms while the content fades in through the cutout.
 */
private const val MIN_HOLD_MS = 650L
private const val SETTLED_HOLD_MS = 300L
private const val MAX_HOLD_MS = 1000L
private const val ARTWORK_START_GRACE_MS = 100L
private const val DIP_SCALE = 0.78f
private const val DIP_DURATION_MS = 270f
private const val ZOOM_DURATION_MS = 240f
private const val REVEAL_DELAY_MS = 75f
private const val MOTION_DURATION_MS = DIP_DURATION_MS + ZOOM_DURATION_MS

// Must match the group scale in ic_splash_portal_icon.xml.
internal const val PORTAL_ADAPTIVE_SCALE = 0.56f
private const val CLASSIC_ADAPTIVE_SCALE = 2f / 3f

// Android 12+ draws the splash icon 1.5x larger than its view and masks the overflow.
private const val PLATFORM_ICON_OVERDRAW = 1.5f

/** Size the splash icon is actually drawn at, given the size of its view. */
internal fun drawnSplashIconSize(iconViewSizePx: Int, sdkInt: Int): Int =
  if (sdkInt >= Build.VERSION_CODES.S) (iconViewSizePx * PLATFORM_ICON_OVERDRAW).roundToInt() else iconViewSizePx

/** Logo scale [elapsedMs] after the motion starts. */
internal fun splashScaleAt(elapsedMs: Float, targetScale: Float): Float {
  if (elapsedMs <= DIP_DURATION_MS) {
    val dip = FastOutSlowInEasing.transform((elapsedMs / DIP_DURATION_MS).coerceIn(0f, 1f))
    return 1f + (DIP_SCALE - 1f) * dip
  }
  // Interpolating the exponent keeps the growth rate smooth at every size.
  val zoom = ((elapsedMs - DIP_DURATION_MS) / ZOOM_DURATION_MS).coerceIn(0f, 1f)
  return DIP_SCALE * (targetScale / DIP_SCALE).pow(zoom * zoom)
}

/** Opacity of the content inside the cutout [elapsedMs] after the motion starts. */
internal fun splashRevealAt(elapsedMs: Float): Float {
  val sinceZoom = elapsedMs - DIP_DURATION_MS
  return ((sinceZoom - REVEAL_DELAY_MS) / (ZOOM_DURATION_MS - REVEAL_DELAY_MS)).coerceIn(0f, 1f)
}

@Composable
fun MpviumSplashGate(
  appIcon: AppIcon = AppIcon.PORTAL,
  backgroundColor: Color = colorResource(R.color.splash_background),
  systemIconSizePx: Int? = null,
  hasPendingSystemSplash: Boolean = false,
  onSystemSplashFirstFrame: () -> Unit = {},
  isContentReady: Boolean = true,
  isEnterAnimationComplete: Boolean = true,
  content: @Composable () -> Unit,
) {
  var splashDone by rememberSaveable { mutableStateOf(false) }
  var splashAnimating by remember { mutableStateOf(false) }
  val artworkTracker = remember { SplashArtworkTracker() }

  // Safety guard: if splashDone was restored (e.g. config change) while a system
  // splash view is pending, dismiss it immediately.
  SideEffect {
    if (splashDone && hasPendingSystemSplash) {
      onSystemSplashFirstFrame()
    }
  }

  CompositionLocalProvider(
    LocalSplashFinished provides splashDone,
    LocalSplashAnimating provides (!splashDone && splashAnimating),
    LocalSplashArtworkTracker provides artworkTracker,
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      // Underlying live UI initializes beneath the splash overlay
      content()

      if (!splashDone) {
        MpviumSplashScreen(
          appIcon = appIcon,
          backgroundColor = backgroundColor,
          systemIconSizePx = systemIconSizePx,
          hasPendingSystemSplash = hasPendingSystemSplash,
          onSystemSplashFirstFrame = onSystemSplashFirstFrame,
          isContentReady = isContentReady,
          isEnterAnimationComplete = isEnterAnimationComplete,
          artworkTracker = artworkTracker,
          onAnimatingChanged = { splashAnimating = it },
          onFinished = {
            splashAnimating = false
            splashDone = true
          },
        )
      }
    }
  }
}

@Composable
private fun MpviumSplashScreen(
  appIcon: AppIcon,
  backgroundColor: Color,
  systemIconSizePx: Int?,
  hasPendingSystemSplash: Boolean,
  onSystemSplashFirstFrame: () -> Unit,
  isContentReady: Boolean,
  isEnterAnimationComplete: Boolean,
  artworkTracker: SplashArtworkTracker,
  onAnimatingChanged: (Boolean) -> Unit,
  onFinished: () -> Unit,
) {
  // Remove the system splash view after the first Compose frame with the
  // matched icon size has composed and rendered.
  LaunchedEffect(hasPendingSystemSplash, systemIconSizePx) {
    if (hasPendingSystemSplash) {
      withFrameNanos { }
      onSystemSplashFirstFrame()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
    val density = LocalDensity.current

    // Match the size the system splash draws its icon at (288dp without an icon background)
    val emblemSizeDp = remember(systemIconSizePx, density) {
      if (systemIconSizePx != null && systemIconSizePx > 0) {
        with(density) { systemIconSizePx.toDp() }
      } else {
        288.dp
      }
    }
    val baseEmblemSizePx = with(density) { emblemSizeDp.toPx() }
    val viewportUnit = baseEmblemSizePx / 108f
    val unit = viewportUnit * when (appIcon) {
      AppIcon.PORTAL -> PORTAL_ADAPTIVE_SCALE
      AppIcon.CLASSIC -> CLASSIC_ADAPTIVE_SCALE
    }

    val cx = canvasW / 2f
    val cy = canvasH / 2f

    val (innerCentroid, innerInradiusPx) = remember(cx, cy, unit, appIcon) {
      computeInnerCutoutMetrics(cx = cx, cy = cy, unit = unit, appIcon = appIcon)
    }

    // Dynamic target scale: screen diagonal / inner cutout inradius * 1.35f
    val targetScale = remember(canvasW, canvasH, innerInradiusPx) {
      (hypot(canvasW, canvasH) / innerInradiusPx) * 1.35f
    }

    val currentIsContentReady by rememberUpdatedState(isContentReady)
    val currentIsEnterComplete by rememberUpdatedState(isEnterAnimationComplete)
    val motionMs = remember { Animatable(0f) }
    var holdJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) {
      // Wait for the first Compose frame so system splash handoff is 1:1
      withFrameNanos { }

      val hold = launch {
        withTimeoutOrNull(MAX_HOLD_MS) {
          coroutineScope {
            launch { delay(MIN_HOLD_MS) }
            launch {
              snapshotFlow { currentIsEnterComplete }.first { it }
              delay(SETTLED_HOLD_MS)
            }
            launch {
              snapshotFlow { currentIsContentReady }.first { it }
              // Give the freshly composed screen time to request its artwork.
              delay(ARTWORK_START_GRACE_MS)
              snapshotFlow { artworkTracker.isIdle }.first { it }
            }
          }
        }
      }
      holdJob = hold
      hold.join()

      onAnimatingChanged(true)
      // Let that recomposition land before the first moving frame.
      withFrameNanos { }

      // One clock for the dip and the zoom, so there is no stall between them.
      motionMs.animateTo(
        targetValue = MOTION_DURATION_MS,
        animationSpec = tween(durationMillis = MOTION_DURATION_MS.toInt(), easing = LinearEasing),
      )
      onFinished()
    }

    MpviumSplashCanvas(
      appIcon = appIcon,
      backgroundColor = backgroundColor,
      cx = cx,
      cy = cy,
      unit = unit,
      innerCentroid = innerCentroid,
      targetScale = targetScale,
      motionMs = { motionMs.value },
      onTap = { holdJob?.cancel() },
    )
  }
}

@Composable
private fun MpviumSplashCanvas(
  appIcon: AppIcon,
  backgroundColor: Color,
  cx: Float,
  cy: Float,
  unit: Float,
  innerCentroid: Offset,
  targetScale: Float,
  motionMs: () -> Float,
  onTap: () -> Unit,
) {
  Canvas(
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onTap,
      )
      .graphicsLayer {
        // Essential: offscreen compositing buffer allows BlendMode.DstOut to fade
        // transparent holes revealing the underlying live UI
        compositingStrategy = CompositingStrategy.Offscreen
      },
  ) {
    // Read the clock here so each frame only redraws instead of recomposing.
    val elapsedMs = motionMs()
    val currentScale = splashScaleAt(elapsedMs, targetScale)
    val reveal = splashRevealAt(elapsedMs)

    // 1. Fill entire offscreen canvas with adaptive background
    drawRect(color = backgroundColor)

    // 2. Scale outward pivoted at the inner triangular cutout's centroid
    withTransform({
      scale(
        scaleX = currentScale,
        scaleY = currentScale,
        pivot = innerCentroid,
      )
    }) {
      when (appIcon) {
        AppIcon.PORTAL -> {
          drawPortalSplash(
            cx = cx,
            cy = cy,
            unit = unit,
            isDark = backgroundColor.luminance() < 0.5f,
            strokeAlpha = 1.0f,
            reveal = reveal,
          )
        }
        AppIcon.CLASSIC -> {
          // Classic fades its solid fill early in the zoom
          val normalizedZoom = ((currentScale - 1f) / (targetScale - 1f).coerceAtLeast(1f)).coerceIn(0f, 1f)
          val classicAlpha = (1f - (normalizedZoom / 0.08f)).coerceIn(0f, 1f)
          drawClassicSplash(
            cx = cx,
            cy = cy,
            unit = unit,
            classicAlpha = classicAlpha,
            reveal = reveal,
          )
        }
      }
    }
  }
}

/**
 * Computes the optical centroid (average of the 3 inner vertices) and minimum
 * inradius (Area / Semiperimeter) of the inner triangular cutout.
 */
private fun computeInnerCutoutMetrics(
  cx: Float,
  cy: Float,
  unit: Float,
  appIcon: AppIcon,
): Pair<Offset, Float> {
  val (v1, v2, v3) = when (appIcon) {
    AppIcon.PORTAL -> Triple(
      Offset(cx - 11.4f * unit, cy - 19.3f * unit),
      Offset(cx - 11.4f * unit, cy + 18.5f * unit),
      Offset(cx + 20.5f * unit, cy),
    )
    AppIcon.CLASSIC -> Triple(
      Offset(cx - 13.67f * unit, cy - 21.0f * unit),
      Offset(cx - 13.67f * unit, cy + 21.0f * unit),
      Offset(cx + 24.5f * unit, cy),
    )
  }

  val centroid = Offset(
    x = (v1.x + v2.x + v3.x) / 3f,
    y = (v1.y + v2.y + v3.y) / 3f,
  )

  val a = hypot(v2.x - v3.x, v2.y - v3.y)
  val b = hypot(v1.x - v3.x, v1.y - v3.y)
  val c = hypot(v1.x - v2.x, v1.y - v2.y)
  val s = (a + b + c) / 2f
  val area = 0.5f * abs((v2.x - v1.x) * (v3.y - v1.y) - (v3.x - v1.x) * (v2.y - v1.y))
  val inradius = (area / s).coerceAtLeast(1f)

  return centroid to inradius
}

/**
 * Draws the Portal (Default) open-stroke logo and inner cutout:
 * - Inner triangular cutout faded open with BlendMode.DstOut (bridges top-left gap along outer contour).
 * - Full-color pink-purple-blue glossy open-stroke logo drawn directly over the cutout border.
 * - Keeps 1.0f alpha until the cutout clears all viewport corners.
 */
private fun DrawScope.drawPortalSplash(
  cx: Float,
  cy: Float,
  unit: Float,
  isDark: Boolean,
  strokeAlpha: Float,
  reveal: Float,
) {
  // 1. Inner Triangular Cutout Path (bridges top-left gap cleanly along outer contour).
  // Stays solid through the hold and dip, then fades open during the zoom.
  if (reveal > 0f) {
    val cutoutPath = Path().apply {
      // Inner vertical leg starts just inside left stroke
      moveTo(cx - 11.5f * unit, cy - 9.5f * unit)
      // Bridge top-left gap across to top diagonal leg cap
      lineTo(cx - 15.5f * unit, cy - 26.5f * unit)
      // Down-right along top diagonal to apex
      lineTo(cx + 20.5f * unit, cy)
      // Down-left along bottom diagonal to bottom-left corner
      lineTo(cx - 11.5f * unit, cy + 18.5f * unit)
      close()
    }

    drawPath(
      path = cutoutPath,
      color = Color.Black,
      alpha = reveal,
      blendMode = BlendMode.DstOut,
    )
  }

  // 2. Open-Stroke Foreground Logo Path matching ic_launcher_portal_foreground.xml
  val strokePath = Path().apply {
    // Top diagonal leg starts at top-left, flush with vertical bar line
    moveTo(cx - 15.5f * unit, cy - 26.5f * unit)
    lineTo(cx + 20.5f * unit, cy - 5f * unit)
    // Smoothly rounded right apex
    quadraticTo(
      cx + 29.5f * unit,
      cy,
      cx + 20.5f * unit,
      cy + 5f * unit,
    )
    lineTo(cx - 7.5f * unit, cy + 22.5f * unit)
    // Smoothly rounded bottom-left vertex
    quadraticTo(
      cx - 15.5f * unit,
      cy + 27f * unit,
      cx - 15.5f * unit,
      cy + 18.5f * unit,
    )
    // Vertical left leg up to its rounded top cap (leaving open gap below top diagonal)
    lineTo(cx - 15.5f * unit, cy - 9.5f * unit)
  }

  // Play Store uses Electric Prism; standard & github use Frosted Iridescent Prism.
  val isPlayStore = BuildConfig.FLAVOR == "playstore"
  val prismCenter = Offset(cx - 2.0f * unit, cy)
  val colorStops = if (isPlayStore) {
    if (isDark) {
      arrayOf(
        0.000f to Color(0xFFE8C8F8).copy(alpha = strokeAlpha),
        0.140f to Color(0xFFFF6B9D).copy(alpha = strokeAlpha),
        0.260f to Color(0xFFD96BFF).copy(alpha = strokeAlpha),
        0.350f to Color(0xFF7C8CFF).copy(alpha = strokeAlpha),
        0.450f to Color(0xFF5CE1E6).copy(alpha = strokeAlpha),
        0.560f to Color(0xFFC8D8F8).copy(alpha = strokeAlpha),
        0.630f to Color(0xFFECECF2).copy(alpha = strokeAlpha),
        0.820f to Color(0xFFEAEAF0).copy(alpha = strokeAlpha),
        1.000f to Color(0xFFE8C8F8).copy(alpha = strokeAlpha),
      )
    } else {
      arrayOf(
        0.000f to Color(0xFFFF8EB8).copy(alpha = strokeAlpha),
        0.140f to Color(0xFFFF5C93).copy(alpha = strokeAlpha),
        0.260f to Color(0xFFC85CFF).copy(alpha = strokeAlpha),
        0.350f to Color(0xFF6B7EFF).copy(alpha = strokeAlpha),
        0.450f to Color(0xFF2CD4DE).copy(alpha = strokeAlpha),
        0.560f to Color(0xFFC5D5F8).copy(alpha = strokeAlpha),
        0.610f to Color(0xFFE4E6EE).copy(alpha = strokeAlpha),
        0.680f to Color(0xFF7C8CFF).copy(alpha = strokeAlpha),
        0.820f to Color(0xFFD96BFF).copy(alpha = strokeAlpha),
        1.000f to Color(0xFFFF8EB8).copy(alpha = strokeAlpha),
      )
    }
  } else if (isDark) {
    arrayOf(
      0.000f to Color(0xFFF2D2DC).copy(alpha = strokeAlpha),
      0.150f to Color(0xFFF7BFA6).copy(alpha = strokeAlpha),
      0.260f to Color(0xFFB5E8AE).copy(alpha = strokeAlpha),
      0.340f to Color(0xFF69E2F5).copy(alpha = strokeAlpha),
      0.410f to Color(0xFFA8B7F5).copy(alpha = strokeAlpha),
      0.500f to Color(0xFFD9CCF0).copy(alpha = strokeAlpha),
      0.598f to Color(0xFFEAEAEF).copy(alpha = strokeAlpha),
      0.675f to Color(0xFFECECF0).copy(alpha = strokeAlpha),
      0.820f to Color(0xFFEBEBEF).copy(alpha = strokeAlpha),
      1.000f to Color(0xFFF2D2DC).copy(alpha = strokeAlpha),
    )
  } else {
    arrayOf(
      0.000f to Color(0xFFFAD9B0).copy(alpha = strokeAlpha),
      0.150f to Color(0xFFF8B8B0).copy(alpha = strokeAlpha),
      0.260f to Color(0xFFACE8B5).copy(alpha = strokeAlpha),
      0.340f to Color(0xFF66DCF2).copy(alpha = strokeAlpha),
      0.410f to Color(0xFFACB9F5).copy(alpha = strokeAlpha),
      0.500f to Color(0xFFD9C8EE).copy(alpha = strokeAlpha),
      0.598f to Color(0xFFE5E5EA).copy(alpha = strokeAlpha),
      0.675f to Color(0xFFAC8CFF).copy(alpha = strokeAlpha),
      0.810f to Color(0xFFED6AD3).copy(alpha = strokeAlpha),
      1.000f to Color(0xFFFAD9B0).copy(alpha = strokeAlpha),
    )
  }

  val portalGradient = Brush.sweepGradient(
    colorStops = colorStops,
    center = prismCenter,
  )

  if (isDark && reveal < 1f) {
    // Crisp outer glass edge rim in dark mode; fades out so the zoom has no gray outline
    drawPath(
      path = strokePath,
      color = Color(0x66FFFFFF).copy(alpha = 0.4f * strokeAlpha * (1f - reveal)),
      style = Stroke(
        width = 9.0f * unit,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
  }

  drawPath(
    path = strokePath,
    brush = portalGradient,
    style = Stroke(
      width = if (isDark) 8.2f * unit else 8.6f * unit,
      cap = StrokeCap.Round,
      join = StrokeJoin.Round,
    ),
  )
}

/**
 * Draws the Classic solid rounded-triangle logo and zoom portal:
 * - Solid rounded triangle faded open with BlendMode.DstOut.
 * - Solid vibrant glossy gradient triangle drawn on top at 1.0f alpha initially.
 * - Alpha fades 1.0f -> 0.0f during first 40% of zoom-through, revealing the underlying UI.
 */
private fun DrawScope.drawClassicSplash(
  cx: Float,
  cy: Float,
  unit: Float,
  classicAlpha: Float,
  reveal: Float,
) {
  // Solid rounded play triangle path relative to optical centroid
  val classicTrianglePath = Path().apply {
    moveTo(cx - 13.67f * unit, cy - 18.0f * unit)
    lineTo(cx - 13.67f * unit, cy + 18.0f * unit)
    quadraticTo(
      cx - 13.67f * unit,
      cy + 24.0f * unit,
      cx - 7.67f * unit,
      cy + 20.3f * unit,
    )
    lineTo(cx + 21.83f * unit, cy + 3.2f * unit)
    quadraticTo(
      cx + 27.33f * unit,
      cy,
      cx + 21.83f * unit,
      cy - 3.2f * unit,
    )
    lineTo(cx - 7.67f * unit, cy - 20.3f * unit)
    quadraticTo(
      cx - 13.67f * unit,
      cy - 24.0f * unit,
      cx - 13.67f * unit,
      cy - 18.0f * unit,
    )
    close()
  }

  // Punch the transparent play-shaped cutout in the offscreen layer
  drawPath(
    path = classicTrianglePath,
    color = Color.Black,
    alpha = reveal,
    blendMode = BlendMode.DstOut,
  )

  // Draw solid glossy gradient triangle over the cutout when classicAlpha > 0f
  if (classicAlpha > 0f) {
    val classicGradient = Brush.linearGradient(
      colorStops = arrayOf(
        0.0f to Color(0xFFFF416C).copy(alpha = classicAlpha),
        0.5f to Color(0xFF8A2BE2).copy(alpha = classicAlpha),
        1.0f to Color(0xFF00D2FF).copy(alpha = classicAlpha),
      ),
      start = Offset(cx - 14.0f * unit, cy - 24.0f * unit),
      end = Offset(cx + 28.0f * unit, cy + 24.0f * unit),
    )

    drawPath(
      path = classicTrianglePath,
      brush = classicGradient,
    )

    // Classic polished specular highlight along upper curve
    val specularPath = Path().apply {
      moveTo(cx - 13.67f * unit, cy - 18.0f * unit)
      lineTo(cx - 7.67f * unit, cy - 20.3f * unit)
      lineTo(cx + 21.83f * unit, cy - 3.2f * unit)
      quadraticTo(
        cx + 10.0f * unit,
        cy - 2.0f * unit,
        cx - 13.67f * unit,
        cy + 4.0f * unit,
      )
      close()
    }

    val specularGradient = Brush.linearGradient(
      colorStops = arrayOf(
        0.0f to Color(0x66FFFFFF).copy(alpha = 0.4f * classicAlpha),
        1.0f to Color(0x00FFFFFF),
      ),
      start = Offset(cx - 13.67f * unit, cy - 20.0f * unit),
      end = Offset(cx + 21.83f * unit, cy - 3.2f * unit),
    )

    drawPath(
      path = specularPath,
      brush = specularGradient,
    )
  }
}
