package app.aryan447.mpvium.ui.player.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.ui.player.MpvPlayer
import app.aryan447.mpvium.ui.player.Panels
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.player.controls.components.panels.AudioDelayPanel
import app.aryan447.mpvium.ui.player.controls.components.panels.SubtitleDelayPanel
import app.aryan447.mpvium.ui.player.controls.components.panels.SubtitleSettingsPanel
import app.aryan447.mpvium.ui.player.controls.components.panels.VideoSettingsPanel

@Composable
fun PlayerPanels(
  panelShown: Panels,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  onSubtitleDelayAdjusted: () -> Unit = {},
) {
  AnimatedContent(
    targetState = panelShown,
    label = "panels",
    contentAlignment = Alignment.CenterEnd,
    contentKey = { it.name },
    transitionSpec = {
      fadeIn() + slideInHorizontally { it / 3 } togetherWith fadeOut() + slideOutHorizontally { it / 2 }
    },
    modifier = modifier,
  ) { currentPanel ->
    when (currentPanel) {
      Panels.None -> {
        Box(Modifier.fillMaxHeight())
      }
      Panels.SubtitleSettings -> {
        if (MpvPlayer.isReady) SubtitleSettingsPanel(onDismissRequest) else Box(Modifier.fillMaxHeight())
      }
      Panels.SubtitleDelay -> {
        if (MpvPlayer.isReady) {
          SubtitleDelayPanel(
            onDismissRequest = onDismissRequest,
            onDelayAdjusted = onSubtitleDelayAdjusted,
          )
        } else {
          Box(Modifier.fillMaxHeight())
        }
      }
      Panels.AudioDelay -> {
        if (MpvPlayer.isReady) AudioDelayPanel(onDismissRequest) else Box(Modifier.fillMaxHeight())
      }
      Panels.VideoFilters -> {
        if (MpvPlayer.isReady) VideoSettingsPanel(onDismissRequest) else Box(Modifier.fillMaxHeight())
      }
    }
  }
}

val CARDS_MAX_WIDTH = 420.dp
val panelCardsColors: @Composable () -> CardColors = {
  // Clearer fill for readability over video (was 0.55 frosted).
  val isGlass = LocalGlass.current
  val alpha = if (isGlass) 0.32f else 0.85f

  CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha),
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha),
    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
  )
}
