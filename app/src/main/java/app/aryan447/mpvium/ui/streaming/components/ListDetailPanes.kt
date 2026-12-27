package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DividerDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Width shares of the list and detail panes in the wide-screen library layout. */
const val LIST_PANE_WEIGHT = 0.42f
const val DETAIL_PANE_WEIGHT = 0.58f

/**
 * Keeps a library grid's top bar above its own pane when [twoPane] is on.
 *
 * A full-width bar would cover the detail pane's Back and 3-dot buttons and
 * take their taps. The list pane doesn't reach the end edge of the screen, so
 * the bar also skips the system bar and cutout insets on that side.
 */
@Composable
fun ListPaneTopBar(
  twoPane: Boolean,
  content: @Composable () -> Unit,
) {
  if (!twoPane) {
    content()
    return
  }
  Row(modifier = Modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .weight(LIST_PANE_WEIGHT)
        .consumeWindowInsets(
          WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.End),
        ),
    ) {
      content()
    }
    Spacer(modifier = Modifier.width(DividerDefaults.Thickness))
    Spacer(modifier = Modifier.weight(DETAIL_PANE_WEIGHT))
  }
}
