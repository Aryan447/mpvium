package app.aryan447.mpvium.ui.browser.filesystem

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.domain.browser.PathComponent
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop

@Composable
fun BreadcrumbNavigation(
  breadcrumbs: List<PathComponent>,
  onBreadcrumbClick: (PathComponent) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val isGlass = LocalGlass.current
  val backdrop = rememberGlassBackdrop()
  val chipStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
  val chipShape = RoundedCornerShape(50)

  // Auto-scroll to end when breadcrumbs change
  LaunchedEffect(breadcrumbs) {
    scrollState.animateScrollTo(scrollState.maxValue)
  }

  Row(
    modifier =
      modifier
        .horizontalScroll(scrollState)
        .padding(horizontal = 8.dp, vertical = 4.dp),
    horizontalArrangement = Arrangement.Start,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    breadcrumbs.forEachIndexed { index, component ->
      if (index > 0) {
        Icon(
          imageVector = Icons.Filled.ChevronRight,
          contentDescription = "Separator",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      TextButton(
        onClick = { onBreadcrumbClick(component) },
        shape = chipShape,
        modifier = Modifier
          .padding(horizontal = 2.dp)
          .glassChrome(
            state = backdrop,
            style = chipStyle,
            shape = chipShape,
            enabled = isGlass,
            rim = true,
          ),
      ) {
        Text(
          text = component.name,
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (index == breadcrumbs.lastIndex) {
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
