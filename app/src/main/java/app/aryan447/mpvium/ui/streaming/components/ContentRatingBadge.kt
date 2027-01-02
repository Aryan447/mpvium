package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ContentRatingAccent = Color(0xFFE50914)

/**
 * Compact bordered maturity/content rating badge (e.g. `TV-MA`, `PG-13`, `R`, `16+`)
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
  val trimmed = rating.trim()
  if (trimmed.isEmpty()) return
  Surface(
    shape = RoundedCornerShape(4.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier,
  ) {
    Text(
      text = trimmed.uppercase(),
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
 * Start-of-playback content rating overlay.
 * Renders a crisp vertical accent bar beside the maturity rating on a soft dark scrim.
 */
@Composable
fun PlayerContentRatingOverlay(
  rating: String,
  visible: Boolean,
  reduceMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val trimmed = rating.trim()
  AnimatedVisibility(
    visible = visible && trimmed.isNotEmpty(),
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
        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
        .background(Color.Black.copy(alpha = 0.62f))
        .padding(end = 14.dp, top = 6.dp, bottom = 6.dp),
    ) {
      Box(
        modifier = Modifier
          .width(3.dp)
          .height(22.dp)
          .background(ContentRatingAccent),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = trimmed.uppercase(),
        style = MaterialTheme.typography.titleMedium.copy(
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
        ),
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}
