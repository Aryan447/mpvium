package app.aryan447.mpvium.ui.player.controls

import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.aryan447.mpvium.ui.player.MPVView
import app.aryan447.mpvium.ui.player.PlayerViewModel
import app.aryan447.mpvium.ui.theme.LocalGlass

/**
 * Hosts a [TextureView] for mpv video output and applies Compose's progressive
 * [BlurRadiusSpec] behind the top and bottom player controls when visible.
 */
@Composable
fun ProgressiveBlurVideoSurface(
  mpvView: MPVView,
  viewModel: PlayerViewModel,
  modifier: Modifier = Modifier,
) {
  val controlsShown by viewModel.controlsShown.collectAsState()
  val areControlsLocked by viewModel.areControlsLocked.collectAsState()
  val isAudioMode by viewModel.isAudioMode.collectAsState()
  val isGlass = LocalGlass.current

  val blurProgress by animateFloatAsState(
    targetValue = if (controlsShown && !areControlsLocked && !isAudioMode && !isGlass) 1f else 0f,
    animationSpec = playerControlsExitAnimationSpec(),
    label = "controls_progressive_blur",
  )

  val topRadius = 24.dp * blurProgress
  val bottomRadius = 28.dp * blurProgress

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .then(
          if (blurProgress > 0.001f) {
            Modifier.blur(
              blurRadiusSpec =
                BlurRadiusSpec.verticalGradient(
                  stops =
                    listOf(
                      BlurStop(fraction = 0.00f, radius = topRadius),
                      BlurStop(fraction = 0.14f, radius = topRadius * 0.65f),
                      BlurStop(fraction = 0.28f, radius = 0.dp),
                      BlurStop(fraction = 0.70f, radius = 0.dp),
                      BlurStop(fraction = 0.86f, radius = bottomRadius * 0.65f),
                      BlurStop(fraction = 1.00f, radius = bottomRadius),
                    ),
                ),
              edgeTreatment = BlurredEdgeTreatment.Rectangle,
            )
          } else {
            Modifier
          },
        ),
  ) {
    AndroidView(
      factory = { context ->
        TextureView(context).apply {
          isOpaque = true
          surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
              private var attachedSurface: Surface? = null

              override fun onSurfaceTextureAvailable(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
              ) {
                val surface = Surface(surfaceTexture)
                attachedSurface = surface
                mpvView.onExternalSurfaceCreated(surface, width, height)
              }

              override fun onSurfaceTextureSizeChanged(
                surfaceTexture: SurfaceTexture,
                width: Int,
                height: Int,
              ) {
                mpvView.onExternalSurfaceSizeChanged(width, height)
              }

              override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                mpvView.onExternalSurfaceDestroyed()
                attachedSurface?.release()
                attachedSurface = null
                return true
              }

              override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
            }
        }
      },
      modifier = Modifier.fillMaxSize(),
    )
  }
}
