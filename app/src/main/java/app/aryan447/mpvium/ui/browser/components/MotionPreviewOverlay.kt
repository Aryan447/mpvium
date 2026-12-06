package app.aryan447.mpvium.ui.browser.components

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.ui.utils.LocalIsTv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

// Throttle frame extraction globally so at most one card decodes preview frames at a time.
private val motionPreviewSemaphore = Semaphore(1)

@Composable
fun rememberMotionPreviewActive(
  interactionSource: InteractionSource,
  enabled: Boolean,
  spoilerSuppressed: Boolean = false,
): Boolean {
  val isTv = LocalIsTv.current
  val isFocused by interactionSource.collectIsFocusedAsState()
  val isPressed by interactionSource.collectIsPressedAsState()
  var active by remember { mutableStateOf(false) }

  LaunchedEffect(isTv, isFocused, isPressed, enabled, spoilerSuppressed) {
    if (!enabled || spoilerSuppressed) {
      active = false
      return@LaunchedEffect
    }
    if (isTv) {
      if (isFocused) {
        delay(1500L)
        active = true
      } else {
        active = false
      }
    } else {
      if (isPressed) {
        delay(550L)
        active = true
      } else {
        active = false
      }
    }
  }
  return active
}

/**
 * Lightweight, muted keyframe-based Motion Preview overlay for media cards.
 * Uses [MediaMetadataRetriever] with sync-frame seeking and a global semaphore
 * so scrolling smoothness and battery are protected.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MotionPreviewOverlay(
  video: Video,
  active: Boolean,
  spoilerSuppressed: Boolean = false,
  modifier: Modifier = Modifier,
) {
  if (!active || spoilerSuppressed) return

  val context = LocalContext.current
  var frames by remember(video.path) { mutableStateOf<List<Bitmap>>(emptyList()) }
  var frameIndex by remember(video.path) { mutableIntStateOf(0) }

  LaunchedEffect(video.path, active, spoilerSuppressed) {
    if (!active || spoilerSuppressed) return@LaunchedEffect
    val extracted = withContext(Dispatchers.IO) {
      motionPreviewSemaphore.withPermit {
        extractPreviewKeyframes(context = context, video = video)
      }
    }
    if (isActive && extracted.isNotEmpty()) {
      frames = extracted
      frameIndex = 0
      while (isActive) {
        delay(1100L)
        frameIndex = (frameIndex + 1) % extracted.size
      }
    }
  }

  if (frames.isEmpty()) return

  Box(modifier = modifier.fillMaxSize()) {
    Crossfade(
      targetState = frames[frameIndex % frames.size],
      animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
      label = "motionPreviewFrame",
    ) { bitmap ->
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Surface(
      color = Color.Black.copy(alpha = 0.65f),
      shape = RoundedCornerShape(4.dp),
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.VolumeOff,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(11.dp),
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
          text = stringResource(R.string.library_motion_preview_badge),
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = Color.White,
        )
      }
    }
  }
}

private fun extractPreviewKeyframes(
  context: android.content.Context,
  video: Video,
): List<Bitmap> {
  val retriever = MediaMetadataRetriever()
  return try {
    if (video.uri != Uri.EMPTY && video.uri.scheme == "content") {
      retriever.setDataSource(context, video.uri)
    } else if (video.path.isNotBlank()) {
      retriever.setDataSource(video.path)
    } else {
      return emptyList()
    }

    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
      ?.toLongOrNull()
      ?.takeIf { it > 0L }
      ?: (video.duration * 1000L).coerceAtLeast(10_000L)

    val fractions = listOf(0.15, 0.35, 0.55, 0.75)
    fractions.mapNotNull { fraction ->
      val timeUs = (durationMs * fraction * 1000.0).toLong().coerceAtLeast(0L)
      val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      raw?.let { downscaleForPreview(it, maxWidth = 320) }
    }
  } catch (_: Throwable) {
    emptyList()
  } finally {
    runCatching { retriever.release() }
  }
}

private fun downscaleForPreview(
  source: Bitmap,
  maxWidth: Int,
): Bitmap {
  if (source.width <= maxWidth || source.width <= 0 || source.height <= 0) return source
  val ratio = maxWidth.toFloat() / source.width.toFloat()
  val targetHeight = (source.height * ratio).toInt().coerceAtLeast(1)
  return Bitmap.createScaledBitmap(source, maxWidth, targetHeight, true).also {
    if (it !== source) source.recycle()
  }
}
