package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassRimBrush
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import org.koin.compose.koinInject

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SeriesListRow(
  series: LocalSeries,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  thumbWidth: Dp = 80.dp,
  showRating: Boolean = false,
  isSelected: Boolean = false,
) {
  val appearancePreferences = koinInject<AppearancePreferences>()
  val unlimitedNameLines by appearancePreferences.unlimitedNameLines.collectAsState()
  val maxLines = if (unlimitedNameLines) Int.MAX_VALUE else 2

  val isCinema = LocalAppTheme.current == AppTheme.Cinema
  val isGlass = LocalGlass.current
  val dark = glassIsDark()
  val rowBackdrop = rememberGlassBackdrop()
  val rowGlassStyle = glassSurfaceStyle(isDark = dark, kind = GlassKind.Card)
  val rowShape = RoundedCornerShape(14.dp)
  val haptic = LocalHapticFeedback.current
  val fallbackVideo = series.seasons.values.firstOrNull()?.firstOrNull()?.video
  val interactionSource = remember { MutableInteractionSource() }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .tvFocusHighlight(
        shape = rowShape,
        interactionSource = interactionSource,
        scale = 1.02f,
      )
      .glassChrome(
        state = rowBackdrop,
        style = rowGlassStyle,
        shape = rowShape,
        enabled = isGlass,
        rim = true,
      )
      .clip(rowShape)
      .background(
        if (isSelected) {
          MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)
        } else {
          Color.Transparent
        },
      )
      .combinedClickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onClick()
        },
        onLongClick = onLongClick?.let { callback ->
          {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            callback()
          }
        },
      )
      .padding(horizontal = if (isGlass) 8.dp else 4.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Poster thumbnail with identical corner radius (14.dp) and aspect ratio (2:3) as SeriesPosterCard
    Box(
      modifier = Modifier
        .width(thumbWidth)
        .aspectRatio(2f / 3f)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .then(if (isCinema) Modifier.cinemaFilmStrip(enabled = true) else Modifier)
        .then(
          if (isSelected) {
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
          } else if (isGlass) {
            Modifier.border(1.dp, glassRimBrush(dark), RoundedCornerShape(14.dp))
          } else {
            Modifier
          }
        ),
    ) {
      StreamingImage(
        url = series.posterUrl,
        fallbackVideo = fallbackVideo,
        isSeries = true,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      if (!isGlass) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.65f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.75f),
              ),
            ),
        )
      }

      // Rating Badge (Top-End)
      if (showRating && series.rating != null && series.rating > 0f) {
        Surface(
          color = Color.Black.copy(alpha = 0.65f),
          shape = RoundedCornerShape(4.dp),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(4.dp),
        ) {
          Text(
            text = String.format(java.util.Locale.US, "%.1f", series.rating),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 9.sp,
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
          )
        }
      }

      // Season Count Pill (Bottom-Start)
      Surface(
        color = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(4.dp),
      ) {
        Text(
          text = "${series.seasonCount}S • ${series.totalEpisodes}Ep",
          style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
          ),
          color = Color.White,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
      }

      // Watched progress bar (if in progress)
      if (series.watchedEpisodesCount > 0 && !series.isCompleted) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.3f)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxHeight()
              .fillMaxWidth(series.progressPercentage)
              .background(MaterialTheme.colorScheme.primary),
          )
        }
      }

      if (isSelected) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        )
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = CircleShape,
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(4.dp)
            .size(20.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Information Column: Title, Year, and Progress/Watch state inline
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(vertical = 4.dp),
    ) {
      Text(
        text = series.title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
      )

      val inlineInfo = remember(
        series.year,
        series.isCompleted,
        series.watchedEpisodesCount,
        series.totalEpisodes,
      ) {
        buildList {
          if (!series.year.isNullOrBlank()) {
            add(series.year)
          }
          if (series.isCompleted) {
            add("Watched")
          } else if (series.watchedEpisodesCount > 0) {
            add("${series.watchedEpisodesCount}/${series.totalEpisodes} watched")
          } else {
            add("Unwatched")
          }
        }.joinToString(" • ")
      }

      if (inlineInfo.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = inlineInfo,
          style = MaterialTheme.typography.bodySmall,
          color = if (series.isCompleted) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
