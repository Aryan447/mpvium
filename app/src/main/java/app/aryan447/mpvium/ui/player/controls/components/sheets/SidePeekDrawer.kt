package app.aryan447.mpvium.ui.player.controls.components.sheets

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalIsTv
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList

enum class SidePeekTab {
  Chapters,
  Queue,
}

@Composable
fun shouldUseSidePeekDrawer(): Boolean {
  val isTv = LocalIsTv.current
  val config = LocalConfiguration.current
  return isTv ||
    config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
    config.screenWidthDp >= 600
}

/**
 * Non-blocking translucent glass side-rail drawer for Chapters and Up-Next Queue
 * on landscape phones, tablets, and Android TV. Slides in from the trailing edge
 * while keeping the video visible and playing on the leading side.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SidePeekDrawer(
  initialTab: SidePeekTab,
  chapters: ImmutableList<Segment>,
  currentChapter: Segment?,
  currentPositionSeconds: Int,
  durationSeconds: Int,
  playlist: ImmutableList<PlaylistItem>,
  onSelectChapter: (Int) -> Unit,
  onSelectPlaylistItem: (PlaylistItem) -> Unit,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
  val haptic = LocalHapticFeedback.current
  val layoutDirection = LocalLayoutDirection.current
  val isRtl = layoutDirection == LayoutDirection.Rtl
  val isTv = LocalIsTv.current
  val drawerWidth = if (isTv) 380.dp else 340.dp

  BackHandler(enabled = true) {
    onDismissRequest()
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp &&
          (event.key == Key.Back || event.key == Key.Escape)
        ) {
          onDismissRequest()
          true
        } else {
          false
        }
      },
  ) {
    // Non-blocking tap-outside scrim (keeps video bright and unobstructed)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismissRequest,
        ),
    )

    AnimatedVisibility(
      visible = true,
      enter = slideInHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()) { width ->
        if (isRtl) -width else width
      } + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
      exit = slideOutHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) { width ->
        if (isRtl) -width else width
      } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
      modifier = Modifier.align(Alignment.CenterEnd),
    ) {
      val drawerShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
      val safeInsets = WindowInsets.statusBars
        .union(WindowInsets.navigationBars)
        .union(WindowInsets.displayCutout)
      val isGlass = LocalGlass.current
      val glassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Sheet)

      Surface(
        shape = drawerShape,
        color = if (isGlass) Color.Transparent else glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = if (isGlass) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = if (isGlass) 0.dp else 6.dp,
        shadowElevation = if (isGlass) 0.dp else 12.dp,
        modifier = Modifier
          .width(drawerWidth)
          .fillMaxHeight()
          .windowInsetsPadding(safeInsets)
          .padding(vertical = MaterialTheme.spacing.smaller, horizontal = MaterialTheme.spacing.smaller)
          .glassChrome(
            state = null,
            style = glassStyle,
            shape = drawerShape,
            enabled = isGlass,
            rim = true,
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}, // Absorb clicks inside drawer
          ),
      ) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(MaterialTheme.spacing.medium),
        ) {
          // Header with segmented tabs + close button
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            SidePeekTabButton(
              label = stringResource(R.string.player_side_peek_chapters),
              icon = Icons.Outlined.Bookmarks,
              selected = selectedTab == SidePeekTab.Chapters,
              onClick = {
                if (selectedTab != SidePeekTab.Chapters) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  selectedTab = SidePeekTab.Chapters
                }
              },
              modifier = Modifier.weight(1f),
            )
            SidePeekTabButton(
              label = stringResource(R.string.player_side_peek_queue),
              icon = Icons.Outlined.QueueMusic,
              selected = selectedTab == SidePeekTab.Queue,
              onClick = {
                if (selectedTab != SidePeekTab.Queue) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  selectedTab = SidePeekTab.Queue
                }
              },
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDismissRequest()
              },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.generic_close),
              )
            }
          }

          Spacer(modifier = Modifier.height(MaterialTheme.spacing.small))

          when (selectedTab) {
            SidePeekTab.Chapters -> {
              SidePeekChaptersList(
                chapters = chapters,
                currentChapter = currentChapter,
                currentPositionSeconds = currentPositionSeconds,
                durationSeconds = durationSeconds,
                onSelectChapter = onSelectChapter,
              )
            }
            SidePeekTab.Queue -> {
              SidePeekQueueList(
                playlist = playlist,
                onSelectItem = onSelectPlaylistItem,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SidePeekTabButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()
  val scheme = MaterialTheme.colorScheme
  val isGlass = LocalGlass.current
  val tabShape = RoundedCornerShape(32.dp)
  val tabGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
  val useGlassTab = isGlass && !selected && !isFocused

  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    shape = tabShape,
    color = when {
      selected -> scheme.primaryContainer
      isFocused -> scheme.surfaceContainerHighest
      useGlassTab -> Color.Transparent
      else -> scheme.surfaceContainer.copy(alpha = 0.6f)
    },
    contentColor = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
    border = if (isFocused) BorderStroke(2.dp, scheme.primary) else null,
    modifier = modifier
      .glassChrome(
        state = null,
        style = tabGlassStyle,
        shape = tabShape,
        enabled = useGlassTab,
        rim = true,
      )
      .clip(tabShape),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = MaterialTheme.spacing.small, vertical = MaterialTheme.spacing.smaller),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SidePeekChaptersList(
  chapters: ImmutableList<Segment>,
  currentChapter: Segment?,
  currentPositionSeconds: Int,
  durationSeconds: Int,
  onSelectChapter: (Int) -> Unit,
) {
  if (chapters.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text(
        text = stringResource(R.string.player_side_peek_no_chapters),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val listState = rememberLazyListState()
  val haptic = LocalHapticFeedback.current
  val currentIndex = remember(chapters, currentChapter) {
    chapters.indexOf(currentChapter)
  }

  LaunchedEffect(currentIndex) {
    if (currentIndex >= 0) {
      listState.scrollToItem(currentIndex)
    }
  }

  LazyColumn(
    state = listState,
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    contentPadding = PaddingValues(bottom = MaterialTheme.spacing.medium),
    modifier = Modifier.fillMaxSize(),
  ) {
    itemsIndexed(chapters) { index, chapter ->
      val isSelected = currentChapter == chapter
      val nextStart = chapters.getOrNull(index + 1)?.start ?: durationSeconds.toFloat().coerceAtLeast(chapter.start)
      val chapterLength = (nextStart - chapter.start).coerceAtLeast(1f)
      val chapterProgress = if (isSelected) {
        ((currentPositionSeconds.toFloat() - chapter.start) / chapterLength).coerceIn(0f, 1f)
      } else {
        0f
      }

      val interactionSource = remember { MutableInteractionSource() }
      val isFocused by interactionSource.collectIsFocusedAsState()
      val scheme = MaterialTheme.colorScheme

      Surface(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onSelectChapter(index)
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = when {
          isSelected -> scheme.primaryContainer.copy(alpha = 0.55f)
          isFocused -> scheme.surfaceContainerHighest
          else -> Color.Transparent
        },
        border = if (isFocused) BorderStroke(2.dp, scheme.primary) else null,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp)),
      ) {
        Column(
          modifier = Modifier.padding(
            horizontal = MaterialTheme.spacing.small,
            vertical = MaterialTheme.spacing.smaller,
          ),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = chapter.name.ifBlank { stringResource(R.string.player_sheets_unnamed_chapter, index + 1) },
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
              ),
              color = if (isSelected) scheme.primary else scheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .weight(1f)
                .padding(end = MaterialTheme.spacing.smaller),
            )
            Text(
              text = Utils.prettyTime(chapter.start.toInt()),
              style = MaterialTheme.typography.labelMedium,
              color = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
            )
          }
          if (isSelected) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { chapterProgress },
              modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(4.dp)),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SidePeekQueueList(
  playlist: ImmutableList<PlaylistItem>,
  onSelectItem: (PlaylistItem) -> Unit,
) {
  if (playlist.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text(
        text = stringResource(R.string.player_side_peek_empty_queue),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    return
  }

  val listState = rememberLazyListState()
  val haptic = LocalHapticFeedback.current
  val currentIndex = remember(playlist) { playlist.indexOfFirst { it.isPlaying } }

  LaunchedEffect(currentIndex) {
    if (currentIndex >= 0) {
      listState.scrollToItem(currentIndex)
    }
  }

  LazyColumn(
    state = listState,
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    contentPadding = PaddingValues(bottom = MaterialTheme.spacing.medium),
    modifier = Modifier.fillMaxSize(),
  ) {
    itemsIndexed(playlist, key = { _, item -> item.index }) { _, item ->
      val isPlaying = item.isPlaying
      val interactionSource = remember { MutableInteractionSource() }
      val isFocused by interactionSource.collectIsFocusedAsState()
      val scheme = MaterialTheme.colorScheme

      Surface(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onSelectItem(item)
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = when {
          isPlaying -> scheme.primaryContainer.copy(alpha = 0.55f)
          isFocused -> scheme.surfaceContainerHighest
          else -> Color.Transparent
        },
        border = if (isFocused) BorderStroke(2.dp, scheme.primary) else null,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp)),
      ) {
        Row(
          modifier = Modifier.padding(
            horizontal = MaterialTheme.spacing.small,
            vertical = MaterialTheme.spacing.smaller,
          ),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(
                if (isPlaying) scheme.primary else scheme.surfaceContainerHighest,
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (isPlaying) {
              Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = null,
                tint = scheme.onPrimary,
                modifier = Modifier.size(16.dp),
              )
            } else {
              Text(
                text = "${item.index + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
              ),
              color = if (isPlaying) scheme.primary else scheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
