package app.aryan447.mpvium.ui.player.controls.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.PlayerLayout
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.ui.player.controls.LocalPlayerColors
import app.aryan447.mpvium.ui.player.controls.LocalPlayerLayout
import app.aryan447.mpvium.ui.player.controls.ModernChrome
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.playerGlass
import app.aryan447.mpvium.ui.theme.playerGlassTint
import app.aryan447.mpvium.ui.theme.spacing
import dev.vivvvek.seeker.Segment
import `is`.xyz.mpv.Utils
import org.koin.compose.koinInject

@Composable
fun CurrentChapter(
  chapter: Segment,
  modifier: Modifier = Modifier,
  onClick: () -> Unit = {},
  height: Dp = 45.dp,
  hideBackground: Boolean = false,
) {
  val colors = LocalPlayerColors.current
  val isModern = LocalPlayerLayout.current == PlayerLayout.MODERN
  val transparentChrome = isModern || hideBackground
  val isGlass = LocalGlass.current
  val useGlassPill = !transparentChrome && isGlass
  val pillShape = RoundedCornerShape(50)
  val textColor = when {
    isModern -> ModernChrome.glyph
    useGlassPill -> Color.White
    hideBackground -> colors.onVideoContent
    else -> colors.controlContent
  }
  val textStyle = if (isModern) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium

  Surface(
    modifier =
      modifier
        .height(height)
        .widthIn(max = 220.dp)
        .playerGlass(pillShape, enabled = useGlassPill, tint = playerGlassTint())
        .clip(pillShape)
        .clickable(onClick = onClick),
    shape = pillShape,
    color = if (transparentChrome || useGlassPill) Color.Transparent else colors.controlFill,
    contentColor = textColor,
    tonalElevation = 0.dp,
    border =
      if (transparentChrome || useGlassPill) {
        null
      } else {
        BorderStroke(
          1.dp,
          colors.controlBorder,
        )
      },
  ) {
    AnimatedContent(
      targetState = chapter,
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxHeight()
        .padding(
          horizontal = if (isModern) MaterialTheme.spacing.smaller else MaterialTheme.spacing.medium,
          vertical = if (isModern) 0.dp else MaterialTheme.spacing.small,
        ),
      transitionSpec = {
        if (targetState.start > initialState.start) {
          (slideInVertically { height -> height } + fadeIn())
            .togetherWith(slideOutVertically { height -> -height } + fadeOut())
        } else {
          (slideInVertically { height -> -height } + fadeIn())
            .togetherWith(slideOutVertically { height -> height } + fadeOut())
        }.using(
          SizeTransform(clip = false),
        )
      },
      label = "Chapter",
    ) { currentChapter ->
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
      ) {
        Text(
          text = Utils.prettyTime(currentChapter.start.toInt()),
          fontFamily = FontFamily.Monospace,
          style = textStyle,
          maxLines = 1,
          overflow = TextOverflow.Clip,
          color = colors.accent,
        )
        currentChapter.name.let {
          Text(
            text = Typography.bullet.toString(),
            textAlign = TextAlign.Center,
            style = textStyle,
            maxLines = 1,
            color = textColor,
            overflow = TextOverflow.Clip,
          )
          Text(
            text = it,
            textAlign = TextAlign.Center,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontFamily = FontFamily.Monospace,
            color = textColor,
            modifier = Modifier.basicMarquee(),
          )
        }
      }
    }
  }
}
