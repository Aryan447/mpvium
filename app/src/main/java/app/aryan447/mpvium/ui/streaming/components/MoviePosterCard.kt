package app.aryan447.mpvium.ui.streaming.components

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.remember
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassRimBrush
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.tvFocusHighlight

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MoviePosterCard(
  movie: LocalMovie,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  cardWidth: Dp = 140.dp,
  showRating: Boolean = false,
  enableSharedTransition: Boolean = false,
  previewArtwork: ImageBitmap? = null,
  isSelected: Boolean = false,
) {
  val isCinema = LocalAppTheme.current == AppTheme.Cinema
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }

  Column(
    modifier = modifier
      .width(cardWidth)
      .tvFocusHighlight(
        shape = RoundedCornerShape(14.dp),
        interactionSource = interactionSource,
        scale = 1.06f,
      )
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = null,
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
      ),
  ) {
    // Poster (2:3 Aspect Ratio)
    val isGlass = LocalGlass.current
    val dark = isSystemInDarkTheme()
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(2f / 3f)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        .then(if (isCinema) Modifier.cinemaFilmStrip(enabled = true) else Modifier)
        .then(
          if (isSelected) {
            Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
          } else if (isGlass) {
            Modifier.border(1.dp, glassRimBrush(dark), RoundedCornerShape(14.dp))
          } else {
            Modifier
          }
        ),
    ) {
      val posterBackdrop = rememberGlassBackdrop()
      val badgeGlassStyle = glassSurfaceStyle(isDark = true, kind = GlassKind.Chip)
      val badgeShape = RoundedCornerShape(6.dp)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .glassBackdropSource(posterBackdrop, enabled = isGlass),
      ) {
        if (previewArtwork != null) {
          Image(
            bitmap = previewArtwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          StreamingImage(
            url = movie.posterUrl,
            fallbackVideo = movie.video,
            isSeries = false,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Gradient overlay at the bottom: removed in Glass theme
        if (!isGlass) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.65f to Color.Transparent,
                  1.0f to Color.Black.copy(alpha = 0.75f),
                )
              )
          )
        }
      }

      // Rating Badge (Top-End)
      if (showRating && movie.rating != null && movie.rating > 0f) {
        Surface(
          color = if (isGlass) Color.Transparent else Color.Black.copy(alpha = 0.65f),
          shape = if (isGlass) badgeShape else RoundedCornerShape(4.dp),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .glassChrome(
              state = posterBackdrop,
              style = badgeGlassStyle,
              shape = badgeShape,
              enabled = isGlass,
              rim = true,
            ),
        ) {
          Text(
            text = String.format(java.util.Locale.US, "%.1f", movie.rating),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 10.sp,
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }

      // Duration Badge (Bottom-Start)
      if (movie.video.durationFormatted.isNotBlank() && movie.video.durationFormatted != "0s") {
        Surface(
          color = if (isGlass) Color.Transparent else Color.Black.copy(alpha = 0.65f),
          shape = if (isGlass) badgeShape else RoundedCornerShape(4.dp),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp)
            .glassChrome(
              state = posterBackdrop,
              style = badgeGlassStyle,
              shape = badgeShape,
              enabled = isGlass,
              rim = true,
            ),
        ) {
          Text(
            text = movie.video.durationFormatted,
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 10.sp,
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }

      // Progress bar if in progress
      if (movie.progressPercentage > 0f && !movie.isWatched) {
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
              .fillMaxWidth(movie.progressPercentage)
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
            .padding(6.dp)
            .size(24.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Title
    Text(
      text = movie.title,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 4.dp),
    )

    // Year
    if (!movie.year.isNullOrBlank()) {
      Text(
        text = movie.year,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .padding(horizontal = 4.dp)
          .padding(bottom = 4.dp),
      )
    }
  }
}
