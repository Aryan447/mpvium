package app.aryan447.mpvium.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.aryan447.mpvium.platform.Platform
import app.aryan447.mpvium.player.DesktopMpvController
import app.aryan447.mpvium.player.MpvPlaybackState
import app.aryan447.mpvium.preferences.DesktopPreferenceStore
import com.sun.jna.Native
import java.awt.Canvas
import java.awt.FileDialog
import java.awt.Frame
import java.awt.event.HierarchyEvent
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

fun main(args: Array<String>) = application {
  val preferenceStore = remember { DesktopPreferenceStore() }
  val savedVolumePref = remember { preferenceStore.getFloat("desktop_volume", 100f) }
  val savedSpeedPref = remember { preferenceStore.getFloat("desktop_speed", 1.0f) }
  val mpvController = remember { DesktopMpvController() }
  val playbackState by mpvController.state.collectAsState()
  val initialPath = remember { args.firstOrNull() }

  DisposableEffect(mpvController) {
    onDispose { mpvController.release() }
  }

  Window(
    onCloseRequest = {
      mpvController.release()
      exitApplication()
    },
    title = playbackState.mediaTitle?.let { "$it — mpvium" } ?: "mpvium",
    state = rememberWindowState(width = 1120.dp, height = 700.dp),
  ) {
    MaterialTheme(colorScheme = darkColorScheme()) {
      DesktopPlayerScreen(
        state = playbackState,
        initialPath = initialPath,
        initialVolume = savedVolumePref.get(),
        initialSpeed = savedSpeedPref.get(),
        onAttachSurface = { wid ->
          val ok = mpvController.initialize(windowId = wid)
          if (ok) {
            mpvController.setVolume(savedVolumePref.get().toDouble())
            mpvController.setSpeed(savedSpeedPref.get().toDouble())
            if (initialPath != null) {
              mpvController.loadFile(initialPath)
            }
          }
        },
        onOpenPath = { mpvController.loadFile(it) },
        onTogglePause = { mpvController.togglePause() },
        onStop = { mpvController.stop() },
        onSeekTo = { mpvController.seekTo(it) },
        onSeekBy = { mpvController.seekBy(it) },
        onVolumeChange = { vol ->
          savedVolumePref.set(vol)
          mpvController.setVolume(vol.toDouble())
        },
        onCycleSpeed = {
          val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
          val current = playbackState.speed.toFloat()
          val next = speeds.firstOrNull { it > current + 0.05f } ?: speeds.first()
          savedSpeedPref.set(next)
          mpvController.setSpeed(next.toDouble())
        },
      )
    }
  }
}

@Composable
private fun DesktopPlayerScreen(
  state: MpvPlaybackState,
  initialPath: String?,
  initialVolume: Float,
  initialSpeed: Float,
  onAttachSurface: (Long?) -> Unit,
  onOpenPath: (String) -> Unit,
  onTogglePause: () -> Unit,
  onStop: () -> Unit,
  onSeekTo: (Double) -> Unit,
  onSeekBy: (Double) -> Unit,
  onVolumeChange: (Float) -> Unit,
  onCycleSpeed: () -> Unit,
) {
  var pathInput by remember { mutableStateOf(initialPath.orEmpty()) }
  var surfaceAttached by remember { mutableStateOf(false) }

  Surface(
    modifier = Modifier
      .fillMaxSize()
      .onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
          Key.Spacebar -> {
            onTogglePause()
            true
          }
          Key.DirectionLeft -> {
            onSeekBy(-5.0)
            true
          }
          Key.DirectionRight -> {
            onSeekBy(5.0)
            true
          }
          Key.DirectionUp -> {
            onVolumeChange((state.volume.toFloat() + 5f).coerceIn(0f, 150f))
            true
          }
          Key.DirectionDown -> {
            onVolumeChange((state.volume.toFloat() - 5f).coerceIn(0f, 150f))
            true
          }
          else -> false
        }
      },
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = pathInput,
          onValueChange = { pathInput = it },
          modifier = Modifier.weight(1f),
          singleLine = true,
          placeholder = { Text("Enter local file path or stream URL...") },
        )
        Button(
          onClick = {
            if (pathInput.isNotBlank()) {
              onOpenPath(pathInput.trim())
            }
          },
        ) {
          Text("Play")
        }
        IconButton(
          onClick = {
            val selected = pickVideoFile()
            if (selected != null) {
              pathInput = selected
              onOpenPath(selected)
            }
          },
        ) {
          Icon(Icons.Rounded.FolderOpen, contentDescription = "Open file")
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .background(Color.Black),
        contentAlignment = Alignment.Center,
      ) {
        SwingPanel(
          modifier = Modifier.fillMaxSize(),
          background = java.awt.Color.BLACK,
          factory = {
            Canvas().apply {
              background = java.awt.Color.BLACK
              addHierarchyListener { e ->
                if (!surfaceAttached &&
                  (e.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong()) != 0L &&
                  isDisplayable
                ) {
                  surfaceAttached = true
                  val wid = runCatching { Native.getComponentID(this) }.getOrNull()
                  onAttachSurface(wid)
                }
              }
            }
          },
        )

        if (!state.isAvailable && state.errorMessage != null) {
          Column(
            modifier = Modifier
              .padding(24.dp)
              .background(Color(0xCC16161A))
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "mpvium Desktop (${Platform.name})",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = state.errorMessage ?: "",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Install libmpv (Linux: libmpv2 / mpv; Windows: libmpv-2.dll beside executable).",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        val duration = state.durationSeconds.coerceAtLeast(0.0)
        val position = state.positionSeconds.coerceIn(0.0, if (duration > 0.0) duration else Double.MAX_VALUE)

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = formatTimestamp(position),
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = if (duration > 0.0) (position / duration).toFloat().coerceIn(0f, 1f) else 0f,
            onValueChange = { fraction ->
              if (duration > 0.0) {
                onSeekTo(duration * fraction)
              }
            },
            modifier = Modifier.weight(1f),
            enabled = duration > 0.0,
          )
          Text(
            text = formatTimestamp(duration),
            style = MaterialTheme.typography.labelMedium,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { onSeekBy(-10.0) }) {
            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10s")
          }
          IconButton(onClick = onTogglePause) {
            Icon(
              imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
              contentDescription = if (state.isPaused) "Play" else "Pause",
            )
          }
          IconButton(onClick = { onSeekBy(10.0) }) {
            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s")
          }
          IconButton(onClick = onStop) {
            Icon(Icons.Rounded.Stop, contentDescription = "Stop")
          }

          Spacer(Modifier.width(12.dp))
          Text(
            text = state.mediaTitle ?: state.currentPath ?: "Ready",
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
          )

          TextButton(onClick = onCycleSpeed) {
            val shownSpeed = if (state.isAvailable) state.speed else initialSpeed.toDouble()
            Text("${String.format(Locale.US, "%.2g", shownSpeed)}x")
          }

          Spacer(Modifier.width(8.dp))
          val shownVolume = if (state.isAvailable) state.volume.toFloat() else initialVolume
          Text("Vol ${shownVolume.roundToInt()}%", style = MaterialTheme.typography.labelMedium)
          Slider(
            value = shownVolume.coerceIn(0f, 150f),
            onValueChange = onVolumeChange,
            valueRange = 0f..150f,
            modifier = Modifier.width(120.dp),
          )
        }
      }
    }
  }
}

private fun pickVideoFile(): String? {
  val dialog = FileDialog(null as Frame?, "Open Media", FileDialog.LOAD)
  dialog.isVisible = true
  val dir = dialog.directory ?: return null
  val file = dialog.file ?: return null
  return File(dir, file).absolutePath
}

private fun formatTimestamp(seconds: Double): String {
  val total = seconds.toLong().coerceAtLeast(0L)
  val h = total / 3600
  val m = (total % 3600) / 60
  val s = total % 60
  return if (h > 0) {
    String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  } else {
    String.format(Locale.US, "%02d:%02d", m, s)
  }
}
