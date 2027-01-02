package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Converts regional certification codes (MPAA, TV Parental Guidelines, CBFC, BBFC, etc.)
 * into layman-friendly age labels such as `All Ages`, `7+`, `13+`, `16+`, or `18+`.
 */
fun formatLaymanContentRating(raw: String): String {
  val normalized = raw.trim().uppercase(java.util.Locale.ROOT)
  if (normalized.isEmpty()) return ""
  return when {
    normalized in setOf("G", "U", "TV-G", "TV-Y", "AL", "ALL", "E", "0+") -> "All Ages"
    normalized in setOf("TV-Y7", "TV-Y7-FV", "PG", "TV-PG", "U/A 7+", "UA 7+", "6+", "7+", "7", "6") -> "7+"
    normalized in setOf("PG-13", "TV-14", "12", "12A", "12+", "13", "13+", "14", "14+", "U/A 13+", "UA 13+", "U/A", "UA", "M") -> "13+"
    normalized in setOf("15", "15+", "16", "16+", "MA15+", "MA 15+", "U/A 16+", "UA 16+") -> "16+"
    normalized in setOf("R", "TV-MA", "NC-17", "A", "18", "18+", "R18+", "R-18", "X", "AO") -> "18+"
    normalized.contains("18") -> "18+"
    normalized.contains("16") || normalized.contains("15") -> "16+"
    normalized.contains("14") || normalized.contains("13") || normalized.contains("12") -> "13+"
    normalized.contains("7") || normalized.contains("6") -> "7+"
    else -> normalized
  }
}

/**
 * Compact bordered maturity/content rating badge (e.g. `13+`, `16+`, `18+`)
 * matching the existing detail hero tech-badge geometry.
 */
@Composable
fun ContentRatingBadge(
  rating: String,
  contentColor: Color,
  modifier: Modifier = Modifier,
  borderColor: Color = contentColor.copy(alpha = 0.45f),
  containerColor: Color = Color.Transparent,
) {
  val label = formatLaymanContentRating(rating)
  if (label.isEmpty()) return
  Surface(
    shape = RoundedCornerShape(4.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Text(
      text = label.uppercase(java.util.Locale.ROOT),
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
      ),
      color = contentColor.copy(alpha = 0.9f),
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
    )
  }
}

/**
 * Compact theme-matched pill designed to sit beside the player's top-left control pill
 * when controls are visible.
 */
@Composable
fun PlayerContentRatingPill(
  rating: String,
  descriptors: List<String>,
  containerColor: Color,
  contentColor: Color,
  borderStroke: BorderStroke?,
  modifier: Modifier = Modifier,
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  val label = formatLaymanContentRating(rating)
  if (label.isEmpty()) return
  val descriptorsText = descriptors
    .map { it.trim().lowercase(java.util.Locale.ROOT) }
    .filter { it.isNotEmpty() }
    .joinToString(", ")

  Surface(
    shape = RoundedCornerShape(21.dp),
    color = containerColor,
    contentColor = contentColor,
    border = borderStroke,
    modifier = modifier.height(42.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .height(IntrinsicSize.Min)
        .padding(start = 12.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .fillMaxHeight()
          .clip(RoundedCornerShape(2.dp))
          .background(accentColor),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(verticalArrangement = Arrangement.Center) {
        Text(
          text = "RATED $label",
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
          ),
          color = contentColor,
          maxLines = 1,
        )
        if (descriptorsText.isNotEmpty()) {
          Text(
            text = descriptorsText,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.sp,
              fontWeight = FontWeight.Normal,
            ),
            color = contentColor.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/**
 * Start-of-playback content rating overlay using the active theme's primary accent bar.
 * Displays `RATED <age>` and, when provided by the metadata source, a second line of descriptors.
 */
@Composable
fun PlayerContentRatingOverlay(
  rating: String,
  visible: Boolean,
  reduceMotion: Boolean,
  modifier: Modifier = Modifier,
  descriptors: List<String> = emptyList(),
  accentColor: Color = MaterialTheme.colorScheme.primary,
) {
  val label = formatLaymanContentRating(rating)
  val descriptorsText = descriptors
    .map { it.trim().lowercase(java.util.Locale.ROOT) }
    .filter { it.isNotEmpty() }
    .joinToString(", ")

  AnimatedVisibility(
    visible = visible && label.isNotEmpty(),
    enter = if (reduceMotion) {
      fadeIn(tween(220))
    } else {
      fadeIn(tween(300)) + slideInHorizontally(tween(320)) { -it / 3 }
    },
    exit = if (reduceMotion) {
      fadeOut(tween(260))
    } else {
      fadeOut(tween(340)) + slideOutHorizontally(tween(320)) { -it / 4 }
    },
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .height(IntrinsicSize.Min)
        .clip(RoundedCornerShape(8.dp))
        .background(Color.Black.copy(alpha = 0.62f))
        .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .fillMaxHeight()
          .clip(RoundedCornerShape(2.dp))
          .background(accentColor),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "RATED ${label.uppercase(java.util.Locale.ROOT)}",
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
          ),
          color = Color.White,
          maxLines = 1,
        )
        if (descriptorsText.isNotEmpty()) {
          Text(
            text = descriptorsText,
            style = MaterialTheme.typography.bodySmall.copy(
              fontSize = 12.sp,
              fontWeight = FontWeight.Normal,
            ),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
