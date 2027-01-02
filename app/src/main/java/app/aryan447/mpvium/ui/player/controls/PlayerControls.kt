package app.aryan447.mpvium.ui.player.controls

import androidx.activity.compose.LocalActivity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.preferences.AdvancedPreferences
import app.aryan447.mpvium.preferences.DecoderPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import kotlin.math.roundToInt
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.player.ControlsHideDelay
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.AudioPreferences
import app.aryan447.mpvium.preferences.CustomScriptButton
import app.aryan447.mpvium.preferences.GesturePreferences
import app.aryan447.mpvium.preferences.PlayerLayout
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.preferences.SubtitlesPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.preferences.preference.deleteAndGet
import app.aryan447.mpvium.preferences.preference.plusAssign
import app.aryan447.mpvium.preferences.preference.minusAssign
import app.aryan447.mpvium.ui.player.Decoder.Companion.getDecoderFromValue
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.player.PlayerActivity
import app.aryan447.mpvium.ui.player.PlayerUpdates
import app.aryan447.mpvium.ui.player.PlayerViewModel
import app.aryan447.mpvium.ui.player.ShaderPeekState
import app.aryan447.mpvium.ui.player.Sheets
import app.aryan447.mpvium.ui.player.ThumbArcAction
import app.aryan447.mpvium.ui.player.VideoAspect
import app.aryan447.mpvium.ui.player.controls.components.BrightnessSlider
import app.aryan447.mpvium.ui.player.controls.components.CompactSpeedIndicator
import app.aryan447.mpvium.ui.player.controls.components.CustomButtonsRow
import app.aryan447.mpvium.ui.player.controls.components.HoldControlsPlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.IntroSkipChip
import app.aryan447.mpvium.ui.player.controls.components.MultipleSpeedPlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.AspectRatioMorphUpdate
import app.aryan447.mpvium.ui.player.controls.components.AudioDisconnectPill
import app.aryan447.mpvium.ui.player.controls.components.ClarifyRewindPill
import app.aryan447.mpvium.ui.player.controls.components.ResumeContextPill
import app.aryan447.mpvium.ui.player.controls.components.SeekPlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.SeekUndoPill
import app.aryan447.mpvium.ui.player.controls.components.SeekbarWithTimers
import app.aryan447.mpvium.ui.player.controls.components.SlideToUnlock
import app.aryan447.mpvium.ui.player.controls.components.PlayerPlayPauseButton
import app.aryan447.mpvium.ui.player.controls.components.PlayerTransportButton
import app.aryan447.mpvium.ui.player.controls.components.SpeedControlSlider
import app.aryan447.mpvium.ui.player.controls.components.SubtitleDelayNudgePill
import app.aryan447.mpvium.ui.player.controls.components.SubtitlePositionPlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.SubtitleScalePlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.TextPlayerUpdate
import app.aryan447.mpvium.ui.player.controls.components.ThumbArcMenu
import app.aryan447.mpvium.ui.player.controls.components.TvChapterPreviewStrip
import app.aryan447.mpvium.ui.player.controls.components.VolumeSlider
import app.aryan447.mpvium.ui.player.controls.components.sheets.toFixed
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerRippleConfiguration
import app.aryan447.mpvium.ui.theme.spacing
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds
import `is`.xyz.mpv.propFlow

@Suppress("CompositionLocalAllowlist")
val LocalPlayerButtonsClickEvent = staticCompositionLocalOf { {} }

/**
 * The active player layout. Components deep in the control tree (buttons,
 * seekbar, transport) read this instead of injecting preferences again.
 */
@Suppress("CompositionLocalAllowlist")
val LocalPlayerLayout = staticCompositionLocalOf { PlayerLayout.MODERN }

fun <T> playerControlsExitAnimationSpec(): FiniteAnimationSpec<T> =
  tween(
    durationMillis = 300,
    easing = FastOutSlowInEasing,
  )

fun <T> playerControlsEnterAnimationSpec(): FiniteAnimationSpec<T> =
  tween(
    durationMillis = 100,
    easing = LinearOutSlowInEasing,
  )

@OptIn(
  ExperimentalAnimationGraphicsApi::class,
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
  ExperimentalFoundationApi::class,
)
@Composable
@Suppress("CyclomaticComplexMethod", "ViewModelForwarding")
fun PlayerControls(
  viewModel: PlayerViewModel,
  onBackPress: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = MaterialTheme.spacing
  val context = androidx.compose.ui.platform.LocalContext.current
  val appearancePreferences = koinInject<AppearancePreferences>()
  val playerLayout by appearancePreferences.playerLayout.collectAsState()
  val isModern = playerLayout == PlayerLayout.MODERN
  val showButtonsBackground by appearancePreferences.playerButtonsBackground.collectAsState()
  val modernSkipButtons by appearancePreferences.modernSkipButtons.collectAsState()
  val hideBackground = !showButtonsBackground
  val amoledMode by appearancePreferences.amoledMode.collectAsState()
  val playerFullColors by appearancePreferences.playerFullColors.collectAsState()
  val playerPreferences = koinInject<PlayerPreferences>()
  val decoderPreferences = koinInject<DecoderPreferences>()
  val invertDuration by playerPreferences.invertDuration.collectAsState()
  val showEndTime by playerPreferences.showEndTime.collectAsState()
  val audioPreferences = koinInject<AudioPreferences>()
  val showSystemStatusBar by playerPreferences.showSystemStatusBar.collectAsState()
  val showSystemNavigationBar by playerPreferences.showSystemNavigationBar.collectAsState()
  val advancedPreferences = koinInject<AdvancedPreferences>()
  val leanSeekCache by advancedPreferences.leanSeekCache.collectAsState()
  val rawCustomButtons by advancedPreferences.customScriptButtons.collectAsState()
  val customButtons = remember(rawCustomButtons) {
    CustomScriptButton.decode(rawCustomButtons).filter { it.enabled }
  }
  val cacheRanges by viewModel.cacheRanges.collectAsState()
  val forwardCacheDuration by viewModel.forwardCacheDuration.collectAsState()
  val interactionSource = remember { MutableInteractionSource() }
  val controlsShown by viewModel.controlsShown.collectAsState()
  val isAudioMode by viewModel.isAudioMode.collectAsState()
  if (isAudioMode) {
    app.aryan447.mpvium.ui.player.audio.AudioPlayerSurface(
      viewModel = viewModel,
      onBackPress = onBackPress,
      modifier = modifier,
    )
    return
  }

  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val seekBarShown by viewModel.seekBarShown.collectAsState()
  val pausedForCache by viewModel.pausedForCacheFlow.collectAsState()
  val paused by viewModel.pausedFlow.collectAsState()
  val duration by viewModel.durationFlow.collectAsState()
  val preciseDuration by viewModel.preciseDuration.collectAsState()
  val playbackSpeed by viewModel.playbackSpeedFlow.collectAsState()
  val doubleTapSeekAmount by viewModel.doubleTapSeekAmount.collectAsState()
  val showDoubleTapOvals by playerPreferences.showDoubleTapOvals.collectAsState()
  val showVignette by playerPreferences.showVignette.collectAsState()
  val showSeekTime by playerPreferences.showSeekTimeWhileSeeking.collectAsState()
  var isSeeking by remember { mutableStateOf(false) }
  var resetControlsTimestamp by remember { mutableStateOf(0L) }
  val cycleDurationTimerMode: () -> Unit = {
    resetControlsTimestamp = System.currentTimeMillis()
    when {
      showEndTime -> {
        playerPreferences.showEndTime.set(false)
        playerPreferences.invertDuration.set(false)
      }
      invertDuration -> {
        playerPreferences.showEndTime.set(true)
      }
      else -> {
        playerPreferences.invertDuration.set(true)
      }
    }
  }
  val seekText by viewModel.seekText.collectAsState()
  val currentChapterRaw by viewModel.currentChapterFlow.collectAsState()
  val chapters by viewModel.chapters.collectAsState(persistentListOf())
  val currentChapter = remember(currentChapterRaw, chapters, controlsShown) {
    if (currentChapterRaw != null && currentChapterRaw!! >= 0) {
      currentChapterRaw
    } else if (chapters.isNotEmpty()) {
      val pos = viewModel.precisePosition.value
      chapters.indexOfLast { it.start <= pos }.coerceAtLeast(0)
    } else {
      null
    }
  }
  val mpvDecoder by viewModel.activeDecoderLabel.collectAsState()
  val decoder by remember(mpvDecoder) { derivedStateOf { getDecoderFromValue(mpvDecoder ?: "no") } }
  val isSpeedNonOne by remember(playbackSpeed) {
    derivedStateOf { abs((playbackSpeed ?: 1f) - 1f) > 0.001f }
  }
  val playerTimeToDisappear by playerPreferences.playerTimeToDisappear.collectAsState()

  val abLoopA by viewModel.abLoopA.collectAsState()
  val abLoopB by viewModel.abLoopB.collectAsState()

  val onOpenSheet: (Sheets) -> Unit = {
    viewModel.sheetShown.update { _ -> it }
    if (it == Sheets.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.panelShown.update { Panels.None }
    }
  }

  val onOpenPanel: (Panels) -> Unit = {
    viewModel.panelShown.update { _ -> it }
    if (it == Panels.None) {
      viewModel.showControls()
    } else {
      viewModel.hideControls()
      viewModel.sheetShown.update { Sheets.None }
    }
  }

  val topRightControlsPref by appearancePreferences.topRightControls.collectAsState()
  val bottomRightControlsPref by appearancePreferences.bottomRightControls.collectAsState()
  val bottomLeftControlsPref by appearancePreferences.bottomLeftControls.collectAsState()
  val portraitBottomControlsPref by appearancePreferences.portraitBottomControls.collectAsState()

  val (topRightButtons, bottomRightButtons, bottomLeftButtons) =
    remember(
      topRightControlsPref,
      bottomRightControlsPref,
      bottomLeftControlsPref,
    ) {
      val usedButtons = mutableSetOf<app.aryan447.mpvium.preferences.PlayerButton>()
      val topR = appearancePreferences.parseButtons(topRightControlsPref, usedButtons)
      val bottomR = appearancePreferences.parseButtons(bottomRightControlsPref, usedButtons)
      val bottomL = appearancePreferences.parseButtons(bottomLeftControlsPref, usedButtons)
      listOf(topR, bottomR, bottomL)
    }

  val portraitBottomButtons = remember(portraitBottomControlsPref) {
    appearancePreferences.parseButtons(portraitBottomControlsPref, mutableSetOf())
  }

  var isUnlockSliderDragging by remember { mutableStateOf(false) }
  val isTv = LocalIsTv.current
  val controlsInteractionTimestamp by viewModel.controlsInteractionTimestamp.collectAsState()
  val playPauseFocusRequester = remember { FocusRequester() }

  LaunchedEffect(controlsShown, isTv) {
    if (controlsShown && isTv) {
      try {
        playPauseFocusRequester.requestFocus()
      } catch (_: Exception) {}
    }
  }

  val lastManualSeekUptimeMs by viewModel.lastManualSeekUptimeMs.collectAsState()

  LaunchedEffect(
    playerTimeToDisappear,
    controlsShown,
    paused,
    isSeeking,
    resetControlsTimestamp,
    controlsInteractionTimestamp,
    areControlsLocked,
    isUnlockSliderDragging,
    playerLayout,
    isTv,
    lastManualSeekUptimeMs,
  ) {
    if (controlsShown && paused == false && !isSeeking && !isUnlockSliderDragging) {
      val justSeeked = !isTv && !areControlsLocked &&
        (android.os.SystemClock.uptimeMillis() - lastManualSeekUptimeMs) < 500L
      val baseDelay = when {
        areControlsLocked -> ControlsHideDelay.Defaults.LOCKED // Always hide the unlock slider
        playerTimeToDisappear == ControlsHideDelay.NEVER -> 0
        playerTimeToDisappear == ControlsHideDelay.DEFAULT -> when {
          isTv -> ControlsHideDelay.Defaults.TV
          isModern -> ControlsHideDelay.Defaults.MODERN
          else -> ControlsHideDelay.Defaults.CLASSIC
        }
        else -> playerTimeToDisappear
      }
      val delayTime = if (justSeeked && baseDelay > 0) minOf(baseDelay, 1200) else baseDelay

      if (delayTime > 0) {
        delay(delayTime.milliseconds)
        viewModel.hideControls()
      }
    }
  }

  val scrimSpec = if (controlsShown && !areControlsLocked) {
    playerControlsEnterAnimationSpec<Float>()
  } else {
    playerControlsExitAnimationSpec<Float>()
  }
  val transparentOverlay by animateFloatAsState(
    if (controlsShown && !areControlsLocked) .8f else 0f,
    animationSpec = scrimSpec,
    label = "controls_transparent_overlay",
  )

  GestureHandler(
    viewModel = viewModel,
    interactionSource = interactionSource,
  )

  DoubleTapToSeekOvals(doubleTapSeekAmount, seekText, showDoubleTapOvals, showSeekTime, showSeekTime, interactionSource)

  val darkRoomComfort by playerPreferences.darkRoomComfort.collectAsState()

  CompositionLocalProvider(
    LocalPlayerColors provides playerColorsFor(playerFullColors, modern = isModern, darkRoomComfort = darkRoomComfort),
    LocalPlayerLayout provides playerLayout,
    LocalRippleConfiguration provides playerRippleConfiguration,
    LocalPlayerButtonsClickEvent provides { resetControlsTimestamp = System.currentTimeMillis() },
    LocalContentColor provides Color.White,
  ) {
    val layoutDirection = if (isModern) {
      LocalLayoutDirection.current
    } else {
      LayoutDirection.Ltr
    }
    CompositionLocalProvider(
      LocalLayoutDirection provides layoutDirection,
    ) {
      val configuration = LocalConfiguration.current
      val isPortrait by remember(configuration) {
        derivedStateOf { configuration.orientation == ORIENTATION_PORTRAIT }
      }
      val isTablet = remember(configuration) {
        configuration.smallestScreenWidthDp >= 600
      }
      val reduceBottomPaddingRaw by appearancePreferences.reduceBottomPadding.collectAsState()
      // Reduce bottom padding only affects Modern Layout
      val reduceBottomPadding = isModern && (reduceBottomPaddingRaw.toBooleanStrictOrNull() ?: isTv)
      val tabletBottomOffset = remember(configuration, isTablet, isTv, reduceBottomPadding) {
        if (isTablet && !isTv && !reduceBottomPadding) {
          val scale = (configuration.smallestScreenWidthDp / 720f).coerceIn(0.6f, 1.0f)
          // (160 * scale).dp
          (28 * scale).dp // or 32.dp — lowers it by ~130–140 dp (~0.8 to 1 inch)
        } else {
          0.dp
        }
      }

      var containerWidthPx by remember { mutableIntStateOf(0) }
      var containerHeightPx by remember { mutableIntStateOf(0) }
      var modernSeekbarOccupiedPx by remember { mutableFloatStateOf(0f) }
      var classicSeekbarHeightPx by remember { mutableIntStateOf(0) }
      var classicPauseButtonHeightPx by remember { mutableIntStateOf(0) }
      var classicBottomRightHeightPx by remember { mutableIntStateOf(0) }

      Box(modifier = modifier.fillMaxSize()) {
        // No vignette in the Glass theme: panes carry their own legibility.
        if (isModern && !LocalGlass.current) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .graphicsLayer { alpha = (transparentOverlay / 0.8f).coerceIn(0f, 1f) }
              .drawWithCache {
                val topAlpha = if (amoledMode) 0.78f else 0.65f
                val bottomAlpha = if (amoledMode) 0.82f else 0.70f
                val topScrimHeight = (if (isPortrait) 150.dp else 130.dp).toPx()
                val bottomScrimHeight = (if (isPortrait) 300.dp else 160.dp).toPx()
                val topBrush = Brush.verticalGradient(
                  0.00f to Color.Black.copy(alpha = topAlpha),
                  0.20f to Color.Black.copy(alpha = topAlpha * 0.85f),
                  0.40f to Color.Black.copy(alpha = topAlpha * 0.60f),
                  0.65f to Color.Black.copy(alpha = topAlpha * 0.30f),
                  0.85f to Color.Black.copy(alpha = topAlpha * 0.10f),
                  1.00f to Color.Transparent,
                  startY = 0f,
                  endY = topScrimHeight,
                )
                val bottomBrush = Brush.verticalGradient(
                  0.00f to Color.Transparent,
                  0.15f to Color.Black.copy(alpha = bottomAlpha * 0.10f),
                  0.35f to Color.Black.copy(alpha = bottomAlpha * 0.30f),
                  0.60f to Color.Black.copy(alpha = bottomAlpha * 0.60f),
                  0.80f to Color.Black.copy(alpha = bottomAlpha * 0.85f),
                  1.00f to Color.Black.copy(alpha = bottomAlpha),
                  startY = size.height - bottomScrimHeight,
                  endY = size.height,
                )
                onDrawBehind {
                  drawRect(brush = topBrush, size = Size(size.width, topScrimHeight))
                  drawRect(
                    brush = bottomBrush,
                    topLeft = Offset(0f, size.height - bottomScrimHeight),
                    size = Size(size.width, bottomScrimHeight),
                  )
                }
              },
          )
        }

      ConstraintLayout(
        modifier =
          Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
              containerWidthPx = size.width
              containerHeightPx = size.height
            }
            .then(
              if (!isModern) {
                Modifier.background(
                  Brush.verticalGradient(
                    Pair(0f, Color.Black),
                    Pair(.4f, Color.Transparent),
                    Pair(.6f, Color.Transparent),
                    Pair(1f, Color.Black),
                  ),
                  // No vignette in the Glass theme: chrome floats clean over video.
                  alpha = if (LocalGlass.current || !showVignette) 0f else transparentOverlay,
                )
              } else {
                Modifier
              }
            ),
      ) {
        val (topLeftControls, topRightControls) = createRefs()
        val (volumeSlider, brightnessSlider) = createRefs()
        val unlockControlsButton = createRef()
        val (bottomRightControls, bottomLeftControls, customButtonsRef) = createRefs()
        val playerPauseButton = createRef()
        val seekbar = createRef()
        val (playerUpdates) = createRefs()
        val introSkipButton = createRef()
        val shaderPeekButton = createRef()
        val seekUndoPill = createRef()
        val resumeContextPill = createRef()
        val contentRatingBadge = createRef()
        val clarifyRewindPill = createRef()
        val audioDisconnectPill = createRef()
        val subtitleDelayNudgePill = createRef()

        val isBrightnessSliderShown by viewModel.isBrightnessSliderShown.collectAsState()
        val isVolumeSliderShown by viewModel.isVolumeSliderShown.collectAsState()
        val brightness by viewModel.currentBrightness.collectAsState()
        val volume by viewModel.currentVolume.collectAsState()
        val preciseVolume by viewModel.preciseVolume.collectAsState()
        val brightnessOverscroll by viewModel.brightnessOverscroll.collectAsState()
        val volumeOverscroll by viewModel.volumeOverscroll.collectAsState()
        val mpvVolume by viewModel.mpvVolumeFlow.collectAsState()
        val swapVolumeAndBrightness by playerPreferences.swapVolumeAndBrightness.collectAsState()
        val reduceMotion by playerPreferences.reduceMotion.collectAsState()
        val volumeSliderStyle by appearancePreferences.volumeSliderStyle.collectAsState()
        val brightnessSliderStyle by appearancePreferences.brightnessSliderStyle.collectAsState()

        val activity = LocalActivity.current as PlayerActivity
        val aspect by viewModel.videoAspect.collectAsState()
        val currentZoom by viewModel.videoZoom.collectAsState()

        val rawMediaTitle by viewModel.rawMediaTitleFlow.collectAsState()
        val showEpisodeHeader by playerPreferences.showEpisodeHeader.collectAsState()
        val showPlayerTitleLogo by playerPreferences.showPlayerTitleLogo.collectAsState()
        val showContentRatingOnStart by playerPreferences.showContentRatingOnStart.collectAsState()
        val titleMode by playerPreferences.titleMode.collectAsState()
        val metadataRepository = koinInject<app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository>()
        // TMDB episode name from the local metadata cache (no network). Stays null
        // when the filename already carries the name or nothing is cached.
        var tmdbEpisodeTitle by remember { mutableStateOf<String?>(null) }
        var playerTitleLogoUrl by remember { mutableStateOf<String?>(null) }
        var contentRating by remember { mutableStateOf<String?>(null) }
        var contentRatingDescriptors by remember { mutableStateOf<List<String>>(emptyList()) }
        var contentRatingShownForKey by remember { mutableStateOf<String?>(null) }
        var showContentRatingOverlay by remember { mutableStateOf(false) }
        val lookupRaw = rawMediaTitle?.takeIf { it.isNotBlank() }
          ?: activity.getTitleForControls()
        LaunchedEffect(lookupRaw, showContentRatingOnStart) {
          showContentRatingOverlay = false
          contentRating = null
          contentRatingDescriptors = emptyList()
          if (!showContentRatingOnStart || lookupRaw.isBlank()) return@LaunchedEffect
          val info = app.aryan447.mpvium.utils.media.MediaInfoParser.parse(lookupRaw)
          val isTv = info.type == "tv"
          val ratingLookupTitle = info.title.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
          val cached = runCatching {
            metadataRepository.findCachedContentRatingInfo(
              title = ratingLookupTitle,
              year = info.year?.toString(),
              isTv = isTv,
            )
          }.getOrNull()
          val resolved = cached ?: runCatching {
            metadataRepository.fetchContentRatingInfo(
              title = ratingLookupTitle,
              year = info.year?.toString(),
              isTv = isTv,
            )
          }.getOrNull()
          contentRating = resolved?.rating
          contentRatingDescriptors = resolved?.descriptors.orEmpty()
        }
        LaunchedEffect(lookupRaw, contentRating, paused, showContentRatingOnStart) {
          val rating = contentRating
          if (
            !showContentRatingOnStart ||
            rating.isNullOrBlank() ||
            paused == true ||
            contentRatingShownForKey == lookupRaw
          ) {
            return@LaunchedEffect
          }
          contentRatingShownForKey = lookupRaw
          showContentRatingOverlay = true
        }
        LaunchedEffect(showContentRatingOverlay) {
          if (showContentRatingOverlay) {
            kotlinx.coroutines.delay(4500L)
            showContentRatingOverlay = false
          }
        }
        LaunchedEffect(lookupRaw, showPlayerTitleLogo) {
          val raw = lookupRaw
          val info = app.aryan447.mpvium.utils.media.MediaInfoParser.parse(raw)
          if (info.type != "tv") {
            tmdbEpisodeTitle = null
          } else {
            val season = info.season
            val episode = info.episode
            tmdbEpisodeTitle = if (season != null && episode != null && info.title.isNotBlank()) {
              val cached = runCatching {
                metadataRepository.findCachedEpisodeTitle(info.title, season, episode)
              }.getOrNull()
              cached ?: runCatching {
                metadataRepository.fetchEpisodeTitle(info.title, season, episode)
              }.getOrNull()
            } else {
              null
            }
          }
          val resolvedClean = app.aryan447.mpvium.utils.media.EpisodeTitleFormatter.resolve(raw, tmdbEpisodeTitle)
          val logoLookupTitle = resolvedClean?.title?.takeIf { it.isNotBlank() } ?: info.title
          val logoIsTv = info.type == "tv"
          playerTitleLogoUrl = if (showPlayerTitleLogo && logoLookupTitle.isNotBlank()) {
            runCatching {
              metadataRepository.fetchTitleLogo(
                title = logoLookupTitle,
                year = info.year?.toString(),
                isTv = logoIsTv,
                tmdbId = null,
              )
            }.getOrNull()
          } else {
            null
          }
        }
        val topTitle by remember(rawMediaTitle, activity, showEpisodeHeader, titleMode, tmdbEpisodeTitle) {
          derivedStateOf {
            val raw = rawMediaTitle?.takeIf { it.isNotBlank() }
              ?: activity.getTitleForControls()
            if (!showEpisodeHeader) {
              Triple(raw, null, true)
            } else {
              val clean = app.aryan447.mpvium.utils.media.EpisodeTitleFormatter.resolve(raw, tmdbEpisodeTitle)
              when (titleMode) {
                app.aryan447.mpvium.ui.player.PlayerTitleMode.SingleLine ->
                  Triple(clean?.singleLine ?: raw, null, true)
                app.aryan447.mpvium.ui.player.PlayerTitleMode.EpisodeOnly ->
                  Triple(clean?.detailOnly ?: raw, null, true)
                app.aryan447.mpvium.ui.player.PlayerTitleMode.TwoLine ->
                  if (clean != null) {
                    Triple(clean.title, clean.subtitle, clean.subtitleIsPrimary)
                  } else {
                    Triple(raw, null, true)
                  }
              }
            }
          }
        }
        val (mediaTitle, mediaSubtitle, mediaSubtitleIsPrimary) = topTitle
        // Pill buttons (customizable VIDEO_TITLE) stay single-line; two-line falls back
        // to the single-line form so the pill never grows vertically.
        val mediaTitleSingleLine by remember(rawMediaTitle, activity, showEpisodeHeader, titleMode, tmdbEpisodeTitle) {
          derivedStateOf {
            val raw = rawMediaTitle?.takeIf { it.isNotBlank() }
              ?: activity.getTitleForControls()
            if (!showEpisodeHeader) {
              raw
            } else {
              val clean = app.aryan447.mpvium.utils.media.EpisodeTitleFormatter.resolve(raw, tmdbEpisodeTitle)
              when (titleMode) {
                app.aryan447.mpvium.ui.player.PlayerTitleMode.EpisodeOnly ->
                  clean?.detailOnly ?: raw
                app.aryan447.mpvium.ui.player.PlayerTitleMode.SingleLine,
                app.aryan447.mpvium.ui.player.PlayerTitleMode.TwoLine ->
                  clean?.singleLine ?: raw
              }
            }
          }
        }

        // Slider display duration: 1000ms shown + 300ms exit animation = 1300ms total
        val sliderDisplayDuration = 1000L

        val volumeSliderTimestamp by viewModel.volumeSliderTimestamp.collectAsState()
        val brightnessSliderTimestamp by viewModel.brightnessSliderTimestamp.collectAsState()

        // Track timestamp to restart timer on every gesture event
        LaunchedEffect(volumeSliderTimestamp) {
          if (isVolumeSliderShown && volumeSliderTimestamp > 0) {
            delay(sliderDisplayDuration)
            viewModel.isVolumeSliderShown.update { false }
          }
        }

        LaunchedEffect(brightnessSliderTimestamp) {
          if (isBrightnessSliderShown && brightnessSliderTimestamp > 0) {
            delay(sliderDisplayDuration)
            viewModel.isBrightnessSliderShown.update { false }
          }
        }

        val areSlidersShown = isBrightnessSliderShown || isVolumeSliderShown

        AnimatedVisibility(
          isBrightnessSliderShown && (!isModern || !controlsShown),
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) {
                if (swapVolumeAndBrightness) -it else it
              } + fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) {
                if (swapVolumeAndBrightness) -it else it
              } + fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(brightnessSlider) {
              if (swapVolumeAndBrightness) {
                start.linkTo(parent.start, if (isPortrait) spacing.large else spacing.extraLarge)
              } else {
                end.linkTo(parent.end, if (isPortrait) spacing.large else spacing.extraLarge)
              }
              top.linkTo(parent.top, spacing.larger)
              bottom.linkTo(parent.bottom, spacing.extraLarge + tabletBottomOffset)
            },
        ) { BrightnessSlider(brightness, 0f..1f, seekbarStyle = brightnessSliderStyle, overscroll = brightnessOverscroll) }

        AnimatedVisibility(
          isVolumeSliderShown && (!isModern || !controlsShown),
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) {
                if (swapVolumeAndBrightness) it else -it
              } + fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) {
                if (swapVolumeAndBrightness) it else -it
              } + fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier.constrainAs(volumeSlider) {
              if (swapVolumeAndBrightness) {
                end.linkTo(parent.end, if (isPortrait) spacing.large else spacing.extraLarge)
              } else {
                start.linkTo(parent.start, if (isPortrait) spacing.large else spacing.extraLarge)
              }
              top.linkTo(parent.top, spacing.larger)
              bottom.linkTo(parent.bottom, spacing.extraLarge + tabletBottomOffset)
            },
        ) {
          val boostCap by audioPreferences.volumeBoostCap.collectAsState()
          val displayVolumeAsPercentage by playerPreferences.displayVolumeAsPercentage.collectAsState()
          val volumeMinLimit by audioPreferences.volumeMinLimit.collectAsState()
          val volumeMaxLimit by audioPreferences.volumeMaxLimit.collectAsState()

          // Show if boost is allowed (boostCap > 0) OR if we are currently boosted (> 100)
          val currentBoost = (mpvVolume ?: 100) - 100
          val showBoost = boostCap > 0 || currentBoost > 0
          val effBoostCap = maxOf(boostCap, currentBoost)

          VolumeSlider(
            volume,
            mpvVolume = mpvVolume ?: 100,
            range = viewModel.volumeRangeSteps(volumeMinLimit, volumeMaxLimit),
            boostRange = if (showBoost) 0..effBoostCap else null,
            displayAsPercentage = displayVolumeAsPercentage,
            seekbarStyle = volumeSliderStyle,
            preciseVolume = preciseVolume,
            overscroll = volumeOverscroll,
          )
        }

        val holdForMultipleSpeed by playerPreferences.holdForMultipleSpeed.collectAsState()
        val playerUpdate by viewModel.playerUpdate.collectAsState()
        val livePos by viewModel.precisePosition.collectAsState()

        val isSwipeSeeking = playerUpdate is PlayerUpdates.HorizontalSeek
        val seekbarPosition = if (playerUpdate is PlayerUpdates.HorizontalSeek) {
          (playerUpdate as PlayerUpdates.HorizontalSeek).position ?: livePos
        } else {
          livePos
        }
        val aspectRatio by viewModel.videoAspect.collectAsState()
        val currentAspectRatio by viewModel.currentAspectRatio.collectAsState()
        val videoZoom by viewModel.videoZoom.collectAsState()

        LaunchedEffect(playerUpdate, aspectRatio, videoZoom) {
          if (playerUpdate is PlayerUpdates.MultipleSpeed ||
            playerUpdate is PlayerUpdates.DynamicSpeedControl ||
            playerUpdate is PlayerUpdates.HoldControls ||
            // The swipe-seek gesture owns this update: it refreshes on every
            // pointer move and clears it on release/cancel. Auto-clearing it
            // after 2 s would hide the HUD and drop the seekbar back to the
            // lagging live position mid-gesture (thumb jump + timer desync).
            playerUpdate is PlayerUpdates.HorizontalSeek ||
            playerUpdate is PlayerUpdates.None
          ) {
            return@LaunchedEffect
          }
          delay(2000)
          viewModel.playerUpdate.update { PlayerUpdates.None }
        }

        AnimatedVisibility(
          playerUpdate !is PlayerUpdates.None,
          enter = fadeIn(playerControlsEnterAnimationSpec()),
          exit = fadeOut(playerControlsExitAnimationSpec()),
          modifier =
            Modifier
              .then(
                if (showSystemStatusBar) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(playerUpdates) {
                linkTo(parent.start, parent.end)
                top.linkTo(parent.top, if (isPortrait) 104.dp else 64.dp)
              },
        ) {
          when (val update = playerUpdate) {
            is PlayerUpdates.MultipleSpeed -> MultipleSpeedPlayerUpdate(currentSpeed = holdForMultipleSpeed)
            is PlayerUpdates.HoldControls -> {
              HoldControlsPlayerUpdate(selected = update.selected)
            }
            is PlayerUpdates.DynamicSpeedControl -> {
              val speedUpdate = update
              val currentSpeed = speedUpdate.speed
              val showDynamicSpeedOverlay by playerPreferences.showDynamicSpeedOverlay.collectAsState()
              val shouldShowFull = speedUpdate.showFullOverlay
              var isCollapsed by remember { mutableStateOf(false) }

              LaunchedEffect(currentSpeed, shouldShowFull) {
                if (shouldShowFull) {
                  isCollapsed = false
                  delay(1500)
                  isCollapsed = true
                } else {
                  isCollapsed = true
                }
              }

              if (showDynamicSpeedOverlay) {
                if (isCollapsed) {
                  // Simple compact indicator
                  CompactSpeedIndicator(currentSpeed = currentSpeed)
                } else {
                  // Full speed control slider
                  SpeedControlSlider(currentSpeed = currentSpeed)
                }
              } else {
                // fallback, simple indicator
                CompactSpeedIndicator(currentSpeed = currentSpeed)
              }
            }
            is PlayerUpdates.AspectRatio -> {
              val customRatiosSet by playerPreferences.customAspectRatios.collectAsState()
              val displayText = if (currentAspectRatio > 0) {
                // Custom aspect ratio - try to find its label first
                val customLabel = customRatiosSet.firstNotNullOfOrNull { str ->
                  val parts = str.split("|")
                  if (parts.size == 2) {
                    val savedRatio = parts[1].toDoubleOrNull()
                    if (savedRatio != null && kotlin.math.abs(savedRatio - currentAspectRatio) < 0.01) {
                      parts[0] // Return the label
                    } else null
                  } else null
                }

                customLabel ?: run {
                  // No custom label found, use preset names or format as ratio
                  val ratio = currentAspectRatio
                  when {
                    kotlin.math.abs(ratio - 16.0/9.0) < 0.01 -> "16:9"
                    kotlin.math.abs(ratio - 4.0/3.0) < 0.01 -> "4:3"
                    kotlin.math.abs(ratio - 16.0/10.0) < 0.01 -> "16:10"
                    kotlin.math.abs(ratio - 21.0/9.0) < 0.01 -> "21:9"
                    kotlin.math.abs(ratio - 32.0/9.0) < 0.01 -> "32:9"
                    kotlin.math.abs(ratio - 1.0) < 0.01 -> "1:1"
                    kotlin.math.abs(ratio - 2.35) < 0.01 -> "2.35:1"
                    kotlin.math.abs(ratio - 2.39) < 0.01 -> "2.39:1"
                    else -> String.format("%.2f:1", ratio)
                  }
                }
              } else {
                // Standard mode (Fit/Crop/Stretch)
                stringResource(aspectRatio.titleRes)
              }
              AspectRatioMorphUpdate(
                label = displayText,
                aspect = aspectRatio,
                customRatio = currentAspectRatio,
              )
            }
            is PlayerUpdates.ShowText ->
              TextPlayerUpdate(
                update.value,
                modifier = Modifier.widthIn(min = 120.dp),
              )

            is PlayerUpdates.SubtitlePosition -> {
              val subUpdate = update
              SubtitlePositionPlayerUpdate(
                position = subUpdate.position,
                isReset = subUpdate.isReset,
                modifier = Modifier.widthIn(min = 120.dp),
              )
            }

            is PlayerUpdates.SubtitleScale -> {
              SubtitleScalePlayerUpdate(
                scalePercent = update.scalePercent,
                isReset = update.isReset,
                onReset = viewModel::resetSubtitleScale,
                modifier = Modifier.widthIn(min = 120.dp),
              )
            }

            is PlayerUpdates.VideoZoom -> {
              val zoomPercentage = (videoZoom * 100).toInt()
              TextPlayerUpdate(
                text = String.format("Zoom:%3d%%", zoomPercentage),
                modifier = Modifier, // Let content size determine width
              )
            }

            is PlayerUpdates.HorizontalSeek -> {
              val seekUpdate = update
              SeekPlayerUpdate(
                currentTime = seekUpdate.currentTime,
                seekDelta = "[${seekUpdate.seekDelta}]",
                modifier = Modifier, // Let content size determine width
              )
            }

            is PlayerUpdates.RepeatMode -> {
              val mode = update.mode
              val text = when (mode) {
                app.aryan447.mpvium.ui.player.RepeatMode.OFF -> "Repeat: Off"
                app.aryan447.mpvium.ui.player.RepeatMode.ONE -> "Repeat: Current file"
                app.aryan447.mpvium.ui.player.RepeatMode.ALL -> {
                  if (viewModel.hasPlaylistSupport()) {
                    "Repeat: All playlist"
                  } else {
                    "Repeat: Current file"
                  }
                }
              }
              TextPlayerUpdate(text)
            }

            is PlayerUpdates.Shuffle -> {
              val enabled = update.enabled
              val text = if (enabled) {
                if (viewModel.hasPlaylistSupport()) {
                  "Shuffle: On"
                } else {
                  "Shuffle: Not available"
                }
              } else {
                "Shuffle: Off"
              }
              TextPlayerUpdate(text)
            }

            is PlayerUpdates.FrameInfo -> {
              val frameInfo = update
              val text = if (frameInfo.totalFrames > 0) {
                "Frame: ${frameInfo.currentFrame}/${frameInfo.totalFrames}"
              } else {
                "Frame: ${frameInfo.currentFrame}"
              }
              TextPlayerUpdate(text)
            }

            else -> {}
          }
        }

        val areButtonsVisible = controlsShown && !areControlsLocked && !areSlidersShown
        val density = LocalDensity.current
        val subtitlesPreferences = koinInject<SubtitlesPreferences>()
        val autoPositionSubtitles by subtitlesPreferences.autoPositionAboveSeekbar.collectAsState()

        val seekbarTopY = remember(
          containerHeightPx,
          areControlsLocked,
          isModern,
          isPortrait,
          tabletBottomOffset,
          modernSeekbarOccupiedPx,
          classicSeekbarHeightPx,
          classicPauseButtonHeightPx,
          classicBottomRightHeightPx,
        ) {
          val h = containerHeightPx.toFloat()
          if (h <= 0f || areControlsLocked) {
            0f
          } else if (isModern) {
            h - modernSeekbarOccupiedPx
          } else if (isPortrait) {
            var sTopY = h
            sTopY -= with(density) { (spacing.extraLarge + tabletBottomOffset).toPx() } + classicBottomRightHeightPx
            sTopY -= with(density) { spacing.large.toPx() } + classicPauseButtonHeightPx
            sTopY -= with(density) { spacing.small.toPx() } + classicSeekbarHeightPx
            sTopY
          } else {
            h - with(density) { (spacing.small + tabletBottomOffset).toPx() } - classicSeekbarHeightPx
          }
        }

        DynamicSubtitlePositionEffect(
          enabled = autoPositionSubtitles,
          controlsShown = controlsShown,
          hasSeekbar = !areControlsLocked,
          seekbarTopY = seekbarTopY,
          gapPx = with(density) { spacing.extraSmall.toPx() },
          containerWidth = containerWidthPx.toFloat(),
          containerHeight = containerHeightPx.toFloat(),
          aspect = aspect,
          videoZoom = currentZoom,
          reduceMotion = reduceMotion,
          subtitlesPreferences = subtitlesPreferences,
        )

        AnimatedVisibility(
          visible = controlsShown && areControlsLocked,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier =
            Modifier
              .constrainAs(unlockControlsButton) {
                bottom.linkTo(parent.bottom, spacing.extraLarge + tabletBottomOffset)
                start.linkTo(parent.start)
                end.linkTo(parent.end)
              },
        ) {
          SlideToUnlock(
            onUnlock = { viewModel.unlockControls() },
            onDraggingChanged = { isDragging -> isUnlockSliderDragging = isDragging },
          )
        }

        if (isModern) {
          val modernActionControlsState by appearancePreferences.modernActionControls.collectAsState()
          val modernActionButtons = remember(modernActionControlsState) {
            appearancePreferences.parseButtons(modernActionControlsState, mutableSetOf())
          }
          val modernTopLeftControlsState by appearancePreferences.modernTopLeftControls.collectAsState()
          val modernTopLeftButtons = remember(modernTopLeftControlsState) {
            appearancePreferences.parseButtons(modernTopLeftControlsState, mutableSetOf())
          }
          ModernPlayerControls(
            viewModel = viewModel,
            onBackPress = onBackPress,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
            activity = activity,
            controlsShown = if (isModern) controlsShown else (controlsShown && !areSlidersShown),
            areControlsLocked = areControlsLocked,
            isSeeking = isSeeking,
            onSeekingChanged = { isSeeking = it },
            resetControlsTimestamp = { resetControlsTimestamp = System.currentTimeMillis() },
            paused = paused == true,
            position = seekbarPosition,
            duration = if (preciseDuration > 0) preciseDuration else duration?.toFloat() ?: 0f,
            isSwipeSeeking = isSwipeSeeking,
            chapters = chapters.toImmutableList(),
            currentChapter = currentChapter,
            cacheRanges = cacheRanges.toImmutableList(),
            forwardCacheDuration = forwardCacheDuration,
            isLeanSeekCacheEnabled = leanSeekCache,
            invertDuration = invertDuration,
            showEndTime = showEndTime,
            onToggleInvertDuration = cycleDurationTimerMode,
            mediaTitle = lookupRaw,
            tmdbEpisodeTitle = tmdbEpisodeTitle,
            titleLogoUrl = if (showPlayerTitleLogo) playerTitleLogoUrl else null,
            contentRating = contentRating,
            contentRatingDescriptors = contentRatingDescriptors,
            showContentRating = showContentRatingOverlay && !areControlsLocked && !isSeeking,
            showEpisodeHeader = showEpisodeHeader,
            titleMode = titleMode,
            topRightButtons = topRightButtons,
            bottomRightButtons = bottomRightButtons,
            actionButtons = modernActionButtons,
            topLeftButtons = modernTopLeftButtons,
            amoledMode = amoledMode,
            showButtonsBackground = showButtonsBackground,
            showSystemStatusBar = showSystemStatusBar,
            showSystemNavigationBar = showSystemNavigationBar,
            reduceBottomPadding = reduceBottomPadding,
            useSkipButtons = modernSkipButtons,
            tabletBottomOffset = tabletBottomOffset,
            isSpeedNonOne = isSpeedNonOne,
            playbackSpeed = playbackSpeed ?: 1f,
            currentZoom = currentZoom,
            aspect = aspect,
            decoder = decoder,
            playPauseFocusRequester = playPauseFocusRequester,
            customButtons = customButtons,
            reduceMotion = reduceMotion,
            onSeekbarOccupiedHeightChanged = { modernSeekbarOccupiedPx = it },
            modifier = Modifier.fillMaxSize(),
          )
        }

        val showLoadingCircle by playerPreferences.showLoadingCircle.collectAsState()

        AnimatedVisibility(
          visible = (pausedForCache == true && showLoadingCircle) || (controlsShown && !areControlsLocked && !isModern),
          enter = fadeIn(playerControlsEnterAnimationSpec()),
          exit = fadeOut(playerControlsExitAnimationSpec()),
          modifier =
            Modifier
              .onSizeChanged { classicPauseButtonHeightPx = it.height }
              .constrainAs(playerPauseButton) {
              end.linkTo(parent.absoluteRight)
              start.linkTo(parent.absoluteLeft)
              if (isPortrait) {
                bottom.linkTo(bottomRightControls.top, spacing.large)
              } else {
                top.linkTo(parent.top)
                bottom.linkTo(parent.bottom)
              }
            },
        ) {
          when {
            pausedForCache == true && showLoadingCircle -> {
              LoadingIndicator(
                modifier = Modifier.size(96.dp),
              )
            }

            else -> {
              if (viewModel.hasPlaylistSupport()) {
                androidx.compose.foundation.layout.Row(
                  horizontalArrangement = Arrangement.spacedBy(if (isModern) 32.dp else 24.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  PlayerTransportButton(
                    icon = Icons.Default.SkipPrevious,
                    contentDescription = "Previous",
                    enabled = viewModel.hasPrevious(),
                    onClick = {
                      resetControlsTimestamp = System.currentTimeMillis()
                      if (viewModel.hasPrevious()) viewModel.playPrevious()
                    },
                    hideBackground = hideBackground,
                    size = if (isModern) 60.dp else 56.dp,
                  )

                  PlayerPlayPauseButton(
                    paused = paused == true,
                    onClick = {
                      resetControlsTimestamp = System.currentTimeMillis()
                      viewModel.handleMediaPlay()
                    },
                    modifier = Modifier.focusRequester(playPauseFocusRequester),
                    hideBackground = hideBackground,
                    size = if (isModern) 84.dp else 72.dp,
                  )

                  PlayerTransportButton(
                    icon = Icons.Default.SkipNext,
                    contentDescription = "Next",
                    enabled = viewModel.hasNext(),
                    onClick = {
                      resetControlsTimestamp = System.currentTimeMillis()
                      if (viewModel.hasNext()) viewModel.playNext()
                    },
                    hideBackground = hideBackground,
                    size = if (isModern) 60.dp else 56.dp,
                  )
                }
              } else {
                PlayerPlayPauseButton(
                  paused = paused == true,
                  onClick = {
                    resetControlsTimestamp = System.currentTimeMillis()
                    viewModel.handleMediaPlay()
                  },
                  modifier = Modifier.focusRequester(playPauseFocusRequester),
                  hideBackground = hideBackground,
                  size = if (isModern) 84.dp else 72.dp,
                )
              }
            }
          }
        }

        val navBarPadding = WindowInsets.navigationBars.asPaddingValues()

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isModern,
          enter =
            if (!reduceMotion) {
              slideInVertically(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutVertically(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier
              .then(
                if (showSystemNavigationBar) {
                  Modifier.padding(
                    start = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                  )
                } else {
                  Modifier
                }
              )
              .onSizeChanged { classicSeekbarHeightPx = it.height }
              .constrainAs(seekbar) {
                // Both layouts share the classic seekbar position: timers and
                // the track sit in a 48 dp row just inside the bottom edge, so
                // the track clears the system gesture area instead of being
                // pinned to it (the old Cinema edge-to-edge rail).
                if (isPortrait) {
                  bottom.linkTo(playerPauseButton.top, spacing.small)
                } else {
                  bottom.linkTo(parent.bottom, spacing.small + tabletBottomOffset)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          val seekbarStyle by appearancePreferences.seekbarStyle.collectAsState()
          var wasPlayerAlreadyPaused by remember { mutableStateOf(false) }

          SeekbarWithTimers(
              position = seekbarPosition,
              isExternalSeeking = isSwipeSeeking,
              duration = if (preciseDuration > 0) preciseDuration else duration?.toFloat() ?: 0f,
              onValueChange = {
                if (!isSeeking) {
                  // First drag frame - pause playback. Transient: keeps audio
                  // focus so release resumes instantly without a duck flap.
                  wasPlayerAlreadyPaused = paused ?: false
                  if (!wasPlayerAlreadyPaused) {
                    viewModel.pause(transientPause = true)
                  }
                }
                isSeeking = true
                resetControlsTimestamp = System.currentTimeMillis()
                viewModel.seekTo(it.roundToInt(), isScrubbing = true)
              },
              onValueChangeFinished = { finalPosition ->
                // Only the scrub path pauses playback (see onValueChange above);
                // a tap goes straight here. Route a plain tap-while-playing
                // through seekToAndResume so it also holds the clock through the
                // landing (otherwise audio + timer race ahead of a video still
                // decoding from the keyframe). A tap while paused just seeks and
                // stays paused; a scrub that started paused also just seeks.
                val wasScrubbing = isSeeking
                isSeeking = false
                resetControlsTimestamp = System.currentTimeMillis()
                // Seek to the slider's final value, not the polled position:
                // mpv applies scrub seeks asynchronously, so the poll is stale
                // right after a fast drag and would snap playback backwards.
                // roundToInt (not toInt): truncation biases up to ~1s backwards,
                // most visible on wide tracks with a coarse pixel-to-time ratio.
                // Ordered seek-then-resume in one coroutine: separate seekTo +
                // unpause calls raced, letting playback resume at the pre-seek
                // position before the seek landed (~1s hitch on slow devices).
                val shouldHoldAndResume =
                  if (wasScrubbing) !wasPlayerAlreadyPaused
                  else !(paused ?: false)
                if (shouldHoldAndResume) {
                  viewModel.seekToAndResume(finalPosition.roundToInt())
                } else {
                  viewModel.seekTo(finalPosition.roundToInt(), isScrubbing = false)
                }
                viewModel.showControls()
              },
              timersInverted = Pair(false, invertDuration),
              showEndTime = showEndTime,
              playbackSpeed = playbackSpeed ?: 1f,
              durationTimerOnCLick = cycleDurationTimerMode,
              positionTimerOnClick = {},
              chapters = chapters.toImmutableList(),
              paused = paused ?: false,
              seekbarStyle = seekbarStyle,
              loopStart = abLoopA?.toFloat(),
              loopEnd = abLoopB?.toFloat(),
              cacheRanges = cacheRanges,
              forwardCacheDuration = forwardCacheDuration,
              isLeanSeekCacheEnabled = leanSeekCache,
            )
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isModern,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier
              .then(
                if (showSystemStatusBar) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .then(
                if (showSystemNavigationBar) {
                  val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
                  Modifier.padding(
                    start = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                  )
                } else {
                  Modifier
                }
              )
              .constrainAs(topLeftControls) {
                top.linkTo(parent.top, if (isPortrait) spacing.extraLarge else spacing.small)
                start.linkTo(parent.start, spacing.large)
                if (isPortrait) {
                  width = Dimension.fillToConstraints
                  end.linkTo(parent.end, spacing.large)
                } else {
                  width = Dimension.fillToConstraints
                  end.linkTo(topRightControls.start, spacing.extraSmall)
                }
              },
        ) {
          if (isPortrait) {
            TopPlayerControlsPortrait(
              mediaTitle = mediaTitle,
              mediaSubtitle = mediaSubtitle,
              mediaSubtitleIsPrimary = mediaSubtitleIsPrimary,
              hideBackground = hideBackground,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              viewModel = viewModel,
            )
          } else {
            TopLeftPlayerControlsLandscape(
              mediaTitle = mediaTitle,
              mediaSubtitle = mediaSubtitle,
              mediaSubtitleIsPrimary = mediaSubtitleIsPrimary,
              hideBackground = hideBackground,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              viewModel = viewModel,
            )
          }
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isPortrait && !isModern,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier
              .then(
                if (showSystemStatusBar) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .then(
                if (showSystemNavigationBar) {
                  val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
                  Modifier.padding(
                    start = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                  )
                } else {
                  Modifier
                }
              )
              .constrainAs(topRightControls) {
                top.linkTo(parent.top, spacing.small)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          TopRightPlayerControlsLandscape(
            buttons = topRightButtons,
            chapters = chapters,
            currentChapter = currentChapter,
            isSpeedNonOne = isSpeedNonOne,
            currentZoom = currentZoom,
            aspect = aspect,
            mediaTitle = mediaTitleSingleLine,
            hideBackground = hideBackground,
            decoder = decoder,
            playbackSpeed = playbackSpeed ?: 1f,
            onBackPress = onBackPress,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
            viewModel = viewModel,
            activity = activity,
          )
        }

        val smartSkip by viewModel.smartSkip.collectAsState()
        val smartSkipRemaining by viewModel.smartSkipRemaining.collectAsState()
        val nextEpisodePrompt by viewModel.nextEpisodePrompt.collectAsState()
        val nextEpisodeRemaining by viewModel.nextEpisodeRemaining.collectAsState()
        val shaderPeek by viewModel.shaderPeek.collectAsState()
        val accidentalSeekUndo by viewModel.accidentalSeekUndo.collectAsState()
        val resumeContextRewind by viewModel.resumeContextRewind.collectAsState()
        val clarifyRewindActive by viewModel.clarifyRewindActive.collectAsState()
        val audioDisconnectedNotice by viewModel.audioDisconnectedNotice.collectAsState()
        val subtitleDelayNudgeVisible by viewModel.subtitleDelayNudgeVisible.collectAsState()
        val autoSkipIntroCountdown by playerPreferences.autoSkipIntroCountdown.collectAsState()
        val subDelaySec by viewModel.subDelayFlow.collectAsState()

        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = !isModern && accidentalSeekUndo != null && !areControlsLocked,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier =
            Modifier
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(seekUndoPill) {
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(parent.top, 64.dp)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          val undo = accidentalSeekUndo
          if (undo != null) {
            SeekUndoPill(
              deltaSeconds = undo.deltaSeconds,
              onUndo = viewModel::undoAccidentalSeek,
            )
          }
        }

        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = resumeContextRewind != null && accidentalSeekUndo == null && !areControlsLocked,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier =
            Modifier
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(resumeContextPill) {
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(parent.top, 64.dp)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          val resume = resumeContextRewind
          if (resume != null) {
            ResumeContextPill(
              rewoundSeconds = resume.rewoundSeconds,
              onJumpToSavedPosition = viewModel::jumpToSavedResumePosition,
            )
          }
        }

        app.aryan447.mpvium.ui.streaming.components.PlayerContentRatingOverlay(
          rating = contentRating.orEmpty(),
          descriptors = contentRatingDescriptors,
          visible = showContentRatingOverlay && !controlsShown && !areControlsLocked && !isSeeking,
          reduceMotion = reduceMotion,
          modifier = Modifier
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
            .then(
              if (showSystemStatusBar && (isPortrait || isModern)) {
                Modifier.windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
              } else {
                Modifier
              },
            )
            .constrainAs(contentRatingBadge) {
              top.linkTo(parent.top, if (isPortrait) 56.dp else 28.dp)
              start.linkTo(parent.start, 16.dp)
            },
        )

        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = clarifyRewindActive && accidentalSeekUndo == null && resumeContextRewind == null && !areControlsLocked,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier =
            Modifier
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(clarifyRewindPill) {
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(parent.top, 64.dp)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          ClarifyRewindPill(
            onDismiss = { viewModel.cancelClarifyRewind(restoreSubtitles = false) },
          )
        }

        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = audioDisconnectedNotice &&
            accidentalSeekUndo == null &&
            resumeContextRewind == null &&
            !clarifyRewindActive &&
            !areControlsLocked,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier =
            Modifier
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(audioDisconnectPill) {
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(parent.top, 64.dp)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          AudioDisconnectPill(
            onResume = viewModel::resumeFromAudioDisconnect,
          )
        }

        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = subtitleDelayNudgeVisible &&
            !areControlsLocked &&
            accidentalSeekUndo == null &&
            resumeContextRewind == null &&
            !clarifyRewindActive &&
            !audioDisconnectedNotice,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it / 2 } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { -it / 2 } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier =
            Modifier
              .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(subtitleDelayNudgePill) {
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(parent.top, 64.dp)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          SubtitleDelayNudgePill(
            delaySeconds = subDelaySec,
            onNudge = viewModel::nudgeSubtitleDelay,
          )
        }

        var skipCountdownSeconds by remember { mutableStateOf<Int?>(null) }
        var skipCountdownCancelled by remember { mutableStateOf(false) }
        LaunchedEffect(smartSkip, autoSkipIntroCountdown) {
          skipCountdownCancelled = false
          if (smartSkip != null && autoSkipIntroCountdown) {
            for (sec in 3 downTo 1) {
              if (skipCountdownCancelled) break
              skipCountdownSeconds = sec
              delay(1000L)
            }
            if (!skipCountdownCancelled && viewModel.smartSkip.value != null) {
              skipCountdownSeconds = null
              viewModel.skipSmart()
            } else {
              skipCountdownSeconds = null
            }
          } else {
            skipCountdownSeconds = null
          }
        }

        AnimatedVisibility(
          visible = smartSkip != null,
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
          modifier =
            Modifier
              .then(
                if (showSystemStatusBar && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(introSkipButton) {
                // Anchor below the real top bar instead of a fixed offset
                // so the chips never sit on the title pill or buttons.
                if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(topRightControls.bottom, 12.dp)
                }
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          val skip = smartSkip
          if (skip != null) {
            IntroSkipChip(
              label = if (skip.isRecap) {
                stringResource(R.string.player_skip_recap)
              } else {
                stringResource(R.string.player_skip_intro)
              },
              detail = stringResource(R.string.player_smart_skip_seconds, smartSkipRemaining),
              countdownSeconds = if (!skipCountdownCancelled) skipCountdownSeconds else null,
              onCancelCountdown = {
                skipCountdownCancelled = true
                skipCountdownSeconds = null
              },
              reduceMotion = reduceMotion,
              onDismiss = viewModel::dismissSmartSkip,
              onClick = viewModel::skipSmart,
            )
          }
        }

        // The peek chip only lives while controls are shown and hides
        // again 2s after appearing, so it never sits on the top bar.
        var peekAutoHidden by remember { mutableStateOf(true) }
        LaunchedEffect(shaderPeek, controlsShown) {
          if (shaderPeek != ShaderPeekState.Hidden && controlsShown) {
            peekAutoHidden = false
            delay(2000)
            peekAutoHidden = true
          } else {
            peekAutoHidden = true
          }
        }

        AnimatedVisibility(
          visible = shaderPeek != ShaderPeekState.Hidden && controlsShown && !peekAutoHidden,
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
          modifier =
            Modifier
              .then(
                if (showSystemStatusBar && smartSkip == null && (isPortrait || isModern)) {
                  Modifier.windowInsetsPadding(WindowInsets.statusBars)
                } else {
                  Modifier
                }
              )
              .constrainAs(shaderPeekButton) {
                if (smartSkip != null) {
                  top.linkTo(introSkipButton.bottom, 8.dp)
                } else if (isPortrait) {
                  top.linkTo(parent.top, 96.dp)
                } else if (isModern) {
                  top.linkTo(parent.top, if (showSystemStatusBar) 76.dp else 68.dp)
                } else {
                  top.linkTo(topRightControls.bottom, 12.dp)
                }
                end.linkTo(parent.end, spacing.large)
              },
        ) {
          when (val peek = shaderPeek) {
            is ShaderPeekState.Suggest -> {
              IntroSkipChip(
                label = stringResource(R.string.player_shader_peek_upscale),
                icon = Icons.Filled.AutoAwesome,
                onClick = viewModel::enableUpscale,
              )
            }
            is ShaderPeekState.Active -> {
              IntroSkipChip(
                label = stringResource(
                  if (peek.bypassed) {
                    R.string.player_shader_peek_original
                  } else {
                    R.string.player_shader_peek_upscaled
                  },
                ),
                icon = Icons.Filled.AutoAwesome,
                onClick = viewModel::toggleShaderPeek,
              )
            }
            is ShaderPeekState.Hidden -> {}
          }
        }

        AnimatedVisibility(
          visible = !isModern && !areControlsLocked && !areSlidersShown && (controlsShown || nextEpisodePrompt != null),
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier
              .then(
                if (showSystemNavigationBar) {
                  val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
                  Modifier.padding(
                    start = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                  )
                } else {
                  Modifier
                }
              )
              .onSizeChanged { classicBottomRightHeightPx = it.height }
              .constrainAs(bottomRightControls) {
                if (!controlsShown) {
                  bottom.linkTo(parent.bottom, spacing.large + tabletBottomOffset)
                  end.linkTo(parent.end, spacing.large)
                } else if (isPortrait) {
                  bottom.linkTo(parent.bottom, spacing.extraLarge + tabletBottomOffset)
                  start.linkTo(parent.start, spacing.large)
                  end.linkTo(parent.end, spacing.large)
                  width = Dimension.fillToConstraints
                } else {
                  bottom.linkTo(seekbar.top, spacing.small + tabletBottomOffset)
                  end.linkTo(parent.end, spacing.large)
                }
              },
        ) {
          if (nextEpisodePrompt != null) {
            Box(
              modifier = if (isPortrait && controlsShown) Modifier.fillMaxWidth() else Modifier,
              contentAlignment = Alignment.CenterEnd,
            ) {
              IntroSkipChip(
                label = stringResource(R.string.player_next_episode),
                detail = stringResource(R.string.player_smart_skip_seconds, nextEpisodeRemaining),
                icon = Icons.Default.SkipNext,
                reduceMotion = reduceMotion,
                onDismiss = viewModel::dismissNextEpisodePrompt,
                onClick = viewModel::triggerNextEpisode,
              )
            }
          } else if (isPortrait) {
            BottomPlayerControlsPortrait(
              buttons = portraitBottomButtons,
              chapters = chapters,
              currentChapter = currentChapter,
              isSpeedNonOne = isSpeedNonOne,
              currentZoom = currentZoom,
              aspect = aspect,
              mediaTitle = mediaTitleSingleLine,
              hideBackground = hideBackground,
              decoder = decoder,
              playbackSpeed = playbackSpeed ?: 1f,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              onOpenPanel = onOpenPanel,
              viewModel = viewModel,
              activity = activity,
            )
          } else {
            BottomRightPlayerControlsLandscape(
              buttons = bottomRightButtons,
              chapters = chapters,
              currentChapter = currentChapter,
              isSpeedNonOne = isSpeedNonOne,
              currentZoom = currentZoom,
              aspect = aspect,
              mediaTitle = mediaTitleSingleLine,
              hideBackground = hideBackground,
              decoder = decoder,
              playbackSpeed = playbackSpeed ?: 1f,
              onBackPress = onBackPress,
              onOpenSheet = onOpenSheet,
              onOpenPanel = onOpenPanel,
              viewModel = viewModel,
              activity = activity,
            )
          }
        }

        AnimatedVisibility(
          visible = controlsShown && !areControlsLocked && !isPortrait && !areSlidersShown && !isModern,
          enter =
            if (!reduceMotion) {
              slideInHorizontally(playerControlsEnterAnimationSpec()) { -it } +
                fadeIn(playerControlsEnterAnimationSpec())
            } else {
              fadeIn(playerControlsEnterAnimationSpec())
            },
          exit =
            if (!reduceMotion) {
              slideOutHorizontally(playerControlsExitAnimationSpec()) { -it } +
                fadeOut(playerControlsExitAnimationSpec())
            } else {
              fadeOut(playerControlsExitAnimationSpec())
            },
          modifier =
            Modifier
              .then(
                if (showSystemNavigationBar) {
                  val navBarPadding = WindowInsets.navigationBars.asPaddingValues()
                  Modifier.padding(
                    start = navBarPadding.calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                    end = navBarPadding.calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
                  )
                } else {
                  Modifier
                }
              )
              .constrainAs(bottomLeftControls) {
                bottom.linkTo(seekbar.top, spacing.small + tabletBottomOffset)
                start.linkTo(parent.start, spacing.large)
                width = Dimension.fillToConstraints
                end.linkTo(bottomRightControls.start, spacing.small)
              },
        ) {
          BottomLeftPlayerControlsLandscape(
            buttons = bottomLeftButtons,
            chapters = chapters,
            currentChapter = currentChapter,
            isSpeedNonOne = isSpeedNonOne,
            currentZoom = currentZoom,
            aspect = aspect,
            mediaTitle = mediaTitleSingleLine,
            hideBackground = hideBackground,
            decoder = decoder,
            playbackSpeed = playbackSpeed ?: 1f,
            onBackPress = onBackPress,
            onOpenSheet = onOpenSheet,
            onOpenPanel = onOpenPanel,
            viewModel = viewModel,
            activity = activity,
          )
        }

        if (customButtons.isNotEmpty()) {
          AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && !areSlidersShown && !isModern,
            enter = fadeIn(playerControlsEnterAnimationSpec()),
            exit = fadeOut(playerControlsExitAnimationSpec()),
            modifier =
              Modifier.constrainAs(customButtonsRef) {
                if (isPortrait) {
                  bottom.linkTo(seekbar.top, spacing.small)
                } else {
                  bottom.linkTo(bottomLeftControls.top, spacing.small)
                }
                start.linkTo(parent.start, spacing.large)
                end.linkTo(parent.end, spacing.large)
                width = Dimension.fillToConstraints
              },
          ) {
            CustomButtonsRow(
              buttons = customButtons,
              onExecute = { cmd -> viewModel.executeCustomCommand(cmd) },
              resetControlsTimestamp = { resetControlsTimestamp = System.currentTimeMillis() },
              surfaceColor = if (amoledMode) Color(0xCC0A0B0E) else Color(0x9916181D),
              borderStroke = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            )
          }
        }

      }
      }

      val gesturePreferences = koinInject<GesturePreferences>()
      val thumbArcEnabled by gesturePreferences.thumbArcEnabled.collectAsState()
      val thumbArcCorner by gesturePreferences.thumbArcCorner.collectAsState()
      val thumbArcActionsRaw by gesturePreferences.thumbArcActions.collectAsState()
      val currentSheet by viewModel.sheetShown.collectAsState()
      val currentPanel by viewModel.panelShown.collectAsState()
      val tvChapterStripIndex by viewModel.tvChapterStripIndex.collectAsState()

      Box(modifier = Modifier.fillMaxSize()) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
        AnimatedVisibility(
          visible = isTv && tvChapterStripIndex != null && chapters.isNotEmpty() && !areControlsLocked,
          enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } +
            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
          exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } +
            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
          modifier = Modifier.align(Alignment.BottomCenter),
        ) {
          val selectedChapterIdx = tvChapterStripIndex ?: 0
          TvChapterPreviewStrip(
            chapters = chapters.toImmutableList(),
            selectedIndex = selectedChapterIdx,
            currentChapterIndex = currentChapter,
            onSelectChapter = { idx ->
              viewModel.hideTvChapterStrip()
              viewModel.jumpToChapter(idx)
            },
            onDismiss = viewModel::hideTvChapterStrip,
          )
        }
      }

      if (!isTv && thumbArcEnabled && !areControlsLocked && currentSheet == Sheets.None && currentPanel == Panels.None) {
        val thumbArcActions = remember(thumbArcActionsRaw) { gesturePreferences.parsedThumbArcActions() }
        val density = LocalDensity.current
        val arcBottomClearance = remember(isModern, modernSeekbarOccupiedPx, classicSeekbarHeightPx, classicBottomRightHeightPx, tabletBottomOffset) {
          if (isModern) {
            val occupiedDp = with(density) { modernSeekbarOccupiedPx.toDp() }
            (occupiedDp + 52.dp).coerceAtLeast(108.dp)
          } else {
            val occupiedDp = with(density) { (classicSeekbarHeightPx + classicBottomRightHeightPx).toDp() }
            (occupiedDp + 24.dp + tabletBottomOffset).coerceAtLeast(88.dp)
          }
        }
        ThumbArcMenu(
          corner = thumbArcCorner,
          actions = thumbArcActions,
          controlsVisible = controlsShown,
          bottomClearance = arcBottomClearance,
          onInteraction = { resetControlsTimestamp = System.currentTimeMillis() },
          onAction = { action ->
            resetControlsTimestamp = System.currentTimeMillis()
            when (action) {
              ThumbArcAction.Speed -> onOpenSheet(Sheets.PlaybackSpeed)
              ThumbArcAction.Subtitles -> onOpenSheet(Sheets.SubtitleTracks)
              ThumbArcAction.Audio -> onOpenSheet(Sheets.AudioTracks)
              ThumbArcAction.Aspect -> viewModel.changeVideoAspect(
                when (viewModel.videoAspect.value) {
                  VideoAspect.Fit -> VideoAspect.Crop
                  VideoAspect.Crop -> VideoAspect.Stretch
                  VideoAspect.Stretch -> VideoAspect.DynamicCrop
                  VideoAspect.DynamicCrop -> VideoAspect.Fit
                },
              )
              ThumbArcAction.Lock -> viewModel.lockControls()
              ThumbArcAction.ClarifyRewind -> viewModel.triggerClarifyRewind()
              ThumbArcAction.Chapters -> onOpenSheet(Sheets.Chapters)
              ThumbArcAction.DarkRoomComfort -> viewModel.setDarkRoomComfort(!darkRoomComfort)
            }
          },
        )
      }
    }

    val sheetShown by viewModel.sheetShown.collectAsState()
    val subtitles by viewModel.subtitleTracks.collectAsState(persistentListOf())
    val audioTracks by viewModel.audioTracks.collectAsState(persistentListOf())
    val sleepTimerTimeRemaining by viewModel.remainingTime.collectAsState()
    val speedPresets by playerPreferences.speedPresets.collectAsState()

    PlayerSheets(
      viewModel = viewModel,
      sheetShown = sheetShown,
      subtitles = subtitles.toImmutableList(),
      onAddSubtitle = viewModel::addSubtitle,
      onToggleSubtitle = viewModel::toggleSubtitle,
      isSubtitleSelected = viewModel::isSubtitleSelected,
      onRemoveSubtitle = viewModel::removeSubtitle,
      audioTracks = audioTracks.toImmutableList(),
      onAddAudio = viewModel::addAudio,
      onSelectAudio = { viewModel.selectAudioTrack(it.id) },
      chapter = chapters.getOrNull(currentChapter ?: 0),
      chapters = chapters.toImmutableList(),
      onSeekToChapter = {
        viewModel.selectChapter(it)
        viewModel.unpause()
      },
      decoder = decoder,
      onUpdateDecoder = viewModel::updateDecoder,
      speed = playbackSpeed ?: playerPreferences.defaultSpeed.get(),
      onSpeedChange = { viewModel.setPlaybackSpeed(it.toFixed(2)) },
      onMakeDefaultSpeed = { playerPreferences.defaultSpeed.set(it.toFixed(2)) },
      onAddSpeedPreset = { playerPreferences.speedPresets += it.toFixed(2).toString() },
      onRemoveSpeedPreset = { playerPreferences.speedPresets -= it.toFixed(2).toString() },
      onResetSpeedPresets = playerPreferences.speedPresets::delete,
      speedPresets = speedPresets.map { it.toFloat() }.sorted(),
      onResetDefaultSpeed = {
        viewModel.setPlaybackSpeed(playerPreferences.defaultSpeed.deleteAndGet().toFixed(2))
      },
      sleepTimerTimeRemaining = sleepTimerTimeRemaining,
      onStartSleepTimer = viewModel::startTimer,
      onOpenPanel = onOpenPanel,
      onShowSheet = onOpenSheet,
      onDismissRequest = { onOpenSheet(Sheets.None) },
    )

    val panel by viewModel.panelShown.collectAsState()
    PlayerPanels(
      panelShown = panel,
      onDismissRequest = { onOpenPanel(Panels.None) },
      onSubtitleDelayAdjusted = viewModel::showSubtitleDelayNudge,
    )
  }
}
