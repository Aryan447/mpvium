package app.aryan447.mpvium.ui.player.controls.components.sheets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.spacing
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList

@Composable
fun ChaptersSheet(
  chapters: ImmutableList<Segment>,
  currentChapter: Segment,
  onClick: (Segment) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val listState = rememberLazyListState()

  LaunchedEffect(currentChapter, chapters) {
    val index = chapters.indexOf(currentChapter)
    if (index >= 0) {
      listState.scrollToItem(index)
    }
  }

  GenericTracksSheet(
    tracks = chapters,
    lazyListState = listState,
    header = {
      PlayerSheetHeader(title = stringResource(R.string.audiobook_chapters_header))
    },
    track = {
      val index = chapters.indexOf(it)
      ChapterTrack(
        chapter = it,
        index = index,
        selected = currentChapter == it,
        isFirst = index == 0,
        isLast = index == chapters.lastIndex,
        onClick = { onClick(it) },
      )
    },
    onDismissRequest = onDismissRequest,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChapterTrack(
  chapter: Segment,
  index: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isFirst: Boolean = false,
  isLast: Boolean = false,
) {
  val haptic = LocalHapticFeedback.current
  val scheme = MaterialTheme.colorScheme
  var isFocused by remember { mutableStateOf(false) }

  val shape = RoundedCornerShape(
    topStart = if (isFirst) 24.dp else 8.dp,
    topEnd = if (isFirst) 24.dp else 8.dp,
    bottomStart = if (isLast) 24.dp else 8.dp,
    bottomEnd = if (isLast) 24.dp else 8.dp,
  )

  val containerColor by animateColorAsState(
    targetValue = when {
      isFocused -> scheme.primaryContainer
      selected -> scheme.secondaryContainer
      else -> scheme.surfaceContainerHigh
    },
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "chapterRowContainer",
  )
  val contentColor by animateColorAsState(
    targetValue = when {
      isFocused -> scheme.onPrimaryContainer
      selected -> scheme.onSecondaryContainer
      else -> scheme.onSurface
    },
    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    label = "chapterRowContent",
  )

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = MaterialTheme.spacing.medium, vertical = 1.dp)
      .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
      .clip(shape)
      .background(containerColor)
      .then(
        if (isFocused) {
          Modifier.border(BorderStroke(2.dp, scheme.primary), shape)
        } else {
          Modifier
        },
      )
      .clickable(onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
      })
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    Text(
      text = stringResource(R.string.player_sheets_track_title_wo_lang, index + 1, chapter.name),
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = if (selected || isFocused) {
        contentColor.copy(alpha = 0.14f)
      } else {
        scheme.surfaceContainerHighest
      },
    ) {
      Text(
        text = Utils.prettyTime(chapter.start.toInt()),
        style = MaterialTheme.typography.labelMedium,
        fontFamily = FontFamily.Monospace,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected || isFocused) contentColor else scheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}
