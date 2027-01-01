package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFrostColor
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor
import app.aryan447.mpvium.ui.theme.glassRimBrush
import app.aryan447.mpvium.ui.theme.glassSheen
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.streaming.model.ContinueWatchingItem

@Composable
fun ContinueWatchingRow(
  items: List<ContinueWatchingItem>,
  onItemClick: (ContinueWatchingItem) -> Unit,
  modifier: Modifier = Modifier,
  title: String = stringResource(R.string.home_continue_watching),
  onSeeAllClick: (() -> Unit)? = null,
  onItemRemove: ((ContinueWatchingItem) -> Unit)? = null,
  onMarkAsClick: ((ContinueWatchingItem) -> Unit)? = null,
) {
  if (items.isEmpty()) return

  Column(modifier = modifier.fillMaxWidth()) {
    // Section Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.3).sp,
        ),
        color = MaterialTheme.colorScheme.onBackground,
      )
      if (onSeeAllClick != null) {
        TextButton(onClick = onSeeAllClick) {
          Text("See all", style = MaterialTheme.typography.labelLarge)
          Spacer(modifier = Modifier.width(2.dp))
          Icon(Icons.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
        }
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Stable keys so progress/position refreshes update cards in place
      // instead of recreating them (which would flicker artwork).
      items(items, key = { "cw_${it.seriesId ?: "movie"}_${it.video.id}" }) { item ->
        ContinueWatchingCard(
          item = item,
          onClick = { onItemClick(item) },
          onRemove = onItemRemove?.let { remove -> { remove(item) } },
          onMarkAs = onMarkAsClick?.let { markAs -> { markAs(item) } },
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContinueWatchingCard(
  item: ContinueWatchingItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onRemove: (() -> Unit)? = null,
  onMarkAs: (() -> Unit)? = null,
) {
  val cardWidth = 220.dp
  val haptic = LocalHapticFeedback.current
  var showMenu by remember { mutableStateOf(false) }
  val hasMenu = onRemove != null || onMarkAs != null
  val interactionSource = remember { MutableInteractionSource() }

  Box(modifier = modifier.width(cardWidth)) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .tvFocusHighlight(
          shape = RoundedCornerShape(14.dp),
          interactionSource = interactionSource,
          scale = 1.05f,
        )
        .clip(RoundedCornerShape(14.dp))
        .combinedClickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
          },
          onLongClick = if (hasMenu) {
            {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              showMenu = true
            }
          } else {
            null
          },
        ),
    ) {
    // Thumbnail with Progress Bar
    val isGlass = LocalGlass.current
    val dark = glassIsDark()
    val thumbBackdrop = rememberGlassBackdrop()
    val playGlassStyle = glassSurfaceStyle(isDark = dark, kind = GlassKind.Chip)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(16f / 9f)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .glassBackdropSource(thumbBackdrop, enabled = isGlass),
      ) {
        StreamingImage(
          url = item.backdropUrl ?: item.posterUrl,
          fallbackVideo = item.video,
          isSeries = item.isSeries,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // Dark gradient overlay: removed in Glass theme so artwork stays clear
        if (!isGlass) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  0.5f to Color.Transparent,
                  1.0f to Color.Black.copy(alpha = 0.7f),
                )
              )
          )
        }
      }

      // Center Play Icon Button (live-refracting glass over thumbnail in Glass theme)
      Box(
        modifier = Modifier
          .align(Alignment.Center)
          .size(36.dp)
          .glassChrome(
            state = thumbBackdrop,
            style = playGlassStyle,
            shape = CircleShape,
            enabled = isGlass,
            rim = true,
          )
          .clip(CircleShape)
          .then(
            if (isGlass) {
              Modifier
            } else {
              Modifier.background(Color.Black.copy(alpha = 0.55f))
            }
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          Icons.Filled.PlayArrow,
          contentDescription = "Play",
          tint = Color.White,
          modifier = Modifier.size(22.dp),
        )
      }

      // Progress Bar along bottom edge
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(3.5.dp)
          .background(Color.White.copy(alpha = 0.3f)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(item.progressPercentage.coerceIn(0.02f, 1.0f))
            .background(MaterialTheme.colorScheme.primary),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Title
    Text(
      text = item.title,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 6.dp),
    )

    // Subtitle / Episode & Duration remaining
    Text(
      text = item.subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier
        .padding(horizontal = 6.dp)
        .padding(bottom = 6.dp),
    )
    }

    DropdownMenu(
      expanded = showMenu,
      onDismissRequest = { showMenu = false },
      shape = RoundedCornerShape(20.dp),
      containerColor = glassMenuContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
      tonalElevation = 3.dp,
      shadowElevation = 6.dp,
    ) {
      if (onMarkAs != null) {
        DropdownMenuItem(
          text = { Text("Mark as…") },
          leadingIcon = {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = null,
            )
          },
          onClick = {
            showMenu = false
            onMarkAs()
          },
        )
      }
      if (onRemove != null) {
        DropdownMenuItem(
          text = { Text("Remove from Continue Watching") },
          leadingIcon = {
            Icon(
              Icons.Filled.Close,
              contentDescription = null,
            )
          },
          onClick = {
            showMenu = false
            onRemove()
          },
        )
      }
    }
  }
}
