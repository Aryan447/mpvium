package app.aryan447.mpvium.ui.player.controls.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.spacing
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import kotlinx.collections.immutable.ImmutableList

/**
 * Translucent bottom chapter strip for Android TV, opened by pressing DPAD_UP
 * while controls are hidden, scrubbed with DPAD_LEFT/RIGHT, and confirmed with Select.
 */
@Composable
fun TvChapterPreviewStrip(
  chapters: ImmutableList<Segment>,
  selectedIndex: Int,
  currentChapterIndex: Int?,
  onSelectChapter: (Int) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (chapters.isEmpty()) return

  val listState = rememberLazyListState()
  val haptic = LocalHapticFeedback.current
  val safeInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)

  BackHandler(enabled = true) {
    onDismiss()
  }

  LaunchedEffect(selectedIndex) {
    val target = selectedIndex.coerceIn(0, chapters.lastIndex)
    listState.animateScrollToItem(target)
  }

  val stripShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
  val isGlass = LocalGlass.current
  val isDark = glassIsDark()
  val stripGlassStyle = glassSurfaceStyle(isDark = isDark, kind = GlassKind.Sheet)
  val cardGlassStyle = glassSurfaceStyle(isDark = isDark, kind = GlassKind.Card)

  Surface(
    shape = stripShape,
    color = if (isGlass) Color.Transparent else glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)),
    contentColor = MaterialTheme.colorScheme.onSurface,
    border = if (isGlass) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    tonalElevation = if (isGlass) 0.dp else 6.dp,
    shadowElevation = if (isGlass) 0.dp else 10.dp,
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(safeInsets)
      .padding(horizontal = MaterialTheme.spacing.large, vertical = MaterialTheme.spacing.smaller)
      .glassChrome(
        state = null,
        style = stripGlassStyle,
        shape = stripShape,
        enabled = isGlass,
        rim = true,
      ),
  ) {
    Column(
      modifier = Modifier.padding(vertical = MaterialTheme.spacing.small),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.medium),
      ) {
        Icon(
          imageVector = Icons.Outlined.Bookmarks,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = stringResource(R.string.player_tv_chapter_strip_title),
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        )
        Text(
          text = stringResource(R.string.player_tv_chapter_strip_hint),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))

      LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        itemsIndexed(chapters) { index, chapter ->
          val isSelected = index == selectedIndex
          val isCurrent = index == currentChapterIndex
          val scheme = MaterialTheme.colorScheme
          val cardShape = RoundedCornerShape(12.dp)
          val useGlassCard = isGlass && !isSelected

          Surface(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onSelectChapter(index)
            },
            shape = cardShape,
            color = when {
              isSelected -> scheme.primaryContainer
              useGlassCard -> Color.Transparent
              isCurrent -> scheme.surfaceContainerHighest
              else -> scheme.surfaceContainer.copy(alpha = 0.7f)
            },
            contentColor = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
            border = if (isSelected) BorderStroke(2.dp, scheme.primary) else null,
            modifier = Modifier
              .width(196.dp)
              .glassChrome(
                state = null,
                style = cardGlassStyle,
                shape = cardShape,
                enabled = useGlassCard,
                rim = true,
              )
              .clip(cardShape),
          ) {
            Column(
              modifier = Modifier.padding(MaterialTheme.spacing.small),
            ) {
              Text(
                text = Utils.prettyTime(chapter.start.toInt()),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = chapter.name.ifBlank { stringResource(R.string.player_sheets_unnamed_chapter, index + 1) },
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = if (isSelected || isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
