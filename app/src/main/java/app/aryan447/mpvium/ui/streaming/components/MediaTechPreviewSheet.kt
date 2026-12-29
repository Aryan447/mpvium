package app.aryan447.mpvium.ui.streaming.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.ui.mediainfo.MediaCapabilityAnalyzer
import app.aryan447.mpvium.ui.mediainfo.MediaInfoActivity
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.utils.media.MediaInfoOps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Compact MediaInfo preview sheet opened by tapping the technical metadata
 * line on Movie Detail or Series Detail.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaTechPreviewSheet(
  video: Video,
  title: String,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var report by remember(video.uri) { mutableStateOf<MediaInfoOps.MediaInfoReport?>(null) }
  var isLoading by remember(video.uri) { mutableStateOf(true) }

  LaunchedEffect(video.uri) {
    isLoading = true
    report = withContext(Dispatchers.IO) {
      MediaInfoOps.getMediaInfoReport(context, video.uri, video.displayName).getOrNull()
    }
    isLoading = false
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = MaterialTheme.spacing.large)
        .padding(bottom = MaterialTheme.spacing.large),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = video.displayName,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))

      if (isLoading) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      } else {
        val data = report?.data
        val vStream = data?.videoStreams?.firstOrNull()
        val aStream = data?.audioStreams?.firstOrNull()
        val hdrLabel = vStream?.let {
          val hdr = MediaCapabilityAnalyzer.detectHdrType(it)
          if (hdr != MediaCapabilityAnalyzer.HdrType.SDR) hdr.name else null
        }

        val videoSummary = listOfNotNull(
          vStream?.format?.takeIf { it.isNotBlank() },
          video.resolution.takeIf { it != "--" }?.substringBefore("@"),
          vStream?.frameRate?.takeIf { it.isNotBlank() }?.let { "$it fps" },
          hdrLabel,
        ).joinToString(" · ").ifBlank { video.resolution.takeIf { it != "--" } ?: "Unknown" }

        val audioSummary = listOfNotNull(
          aStream?.format?.takeIf { it.isNotBlank() },
          aStream?.channels?.takeIf { it.isNotBlank() }?.let { "${it}ch" },
          aStream?.language?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "Unknown" }

        val fileSummary = listOfNotNull(
          video.sizeFormatted.takeIf { it.isNotBlank() },
          data?.general?.format?.takeIf { it.isNotBlank() },
          data?.general?.overallBitRate?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { video.sizeFormatted }

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Column(modifier = Modifier.padding(MaterialTheme.spacing.medium)) {
            TechInfoRow(icon = Icons.Outlined.Movie, label = "Video", value = videoSummary)
            HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.spacing.smaller))
            TechInfoRow(icon = Icons.Outlined.AudioFile, label = "Audio", value = audioSummary)
            if (!data?.textStreams.isNullOrEmpty()) {
              HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.spacing.smaller))
              TechInfoRow(
                icon = Icons.Outlined.Subtitles,
                label = "Subtitles",
                value = "${data!!.textStreams.size} embedded track${if (data.textStreams.size == 1) "" else "s"}",
              )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = MaterialTheme.spacing.smaller))
            TechInfoRow(icon = Icons.Outlined.Folder, label = "File", value = fileSummary)
          }
        }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))

      FilledTonalButton(
        onClick = {
          onDismiss()
          val intent = Intent(context, MediaInfoActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = video.uri
          }
          context.startActivity(intent)
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
      ) {
        Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Full MediaInfo")
      }
    }
  }
}

@Composable
private fun TechInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
