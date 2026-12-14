package app.aryan447.mpvium.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface ChangelogBlock {
  data class Title(val text: String) : ChangelogBlock
  data class Section(val text: String) : ChangelogBlock
  data class Bullet(val text: String) : ChangelogBlock
  data class Paragraph(val text: String) : ChangelogBlock
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogSheet(
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val rawMarkdown = produceState(initialValue = "") {
    value = withContext(Dispatchers.IO) {
      runCatching {
        context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() }
      }.getOrDefault("")
    }
  }.value
  val blocks = remember(rawMarkdown) { parseChangelogBlocks(rawMarkdown) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    dragHandle = { BottomSheetDefaults.DragHandle() },
    containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = MaterialTheme.spacing.medium),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .weight(1f, fill = false),
        contentPadding = PaddingValues(bottom = MaterialTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
      ) {
        items(blocks) { block ->
          when (block) {
            is ChangelogBlock.Title -> {
              Text(
                text = block.text,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            is ChangelogBlock.Section -> {
              Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))
              Text(
                text = block.text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            is ChangelogBlock.Bullet -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
              ) {
                Text(
                  text = "•",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(top = 1.dp),
                )
                Spacer(modifier = Modifier.width(MaterialTheme.spacing.smaller))
                Text(
                  text = parseBoldMarkdown(block.text),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            is ChangelogBlock.Paragraph -> {
              Text(
                text = parseBoldMarkdown(block.text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(MaterialTheme.spacing.smaller))
      Button(
        onClick = onDismiss,
        shape = CircleShape,
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxWidth()
          .padding(bottom = MaterialTheme.spacing.medium),
      ) {
        Text(text = stringResource(R.string.changelog_close))
      }
    }
  }
}

private fun parseChangelogBlocks(markdown: String): List<ChangelogBlock> {
  if (markdown.isBlank()) return emptyList()
  val result = mutableListOf<ChangelogBlock>()
  val paragraphBuffer = StringBuilder()

  fun flushParagraph() {
    if (paragraphBuffer.isNotEmpty()) {
      result.add(ChangelogBlock.Paragraph(paragraphBuffer.toString().trim()))
      paragraphBuffer.clear()
    }
  }

  markdown.lineSequence().forEach { rawLine ->
    val line = rawLine.trim()
    when {
      line.isEmpty() -> flushParagraph()
      line.startsWith("<img ") || line.startsWith("<") -> { /* skip HTML image tags */ }
      line.startsWith("# ") -> {
        flushParagraph()
        result.add(ChangelogBlock.Title(line.removePrefix("# ").trim()))
      }
      line.startsWith("## ") -> {
        flushParagraph()
        result.add(ChangelogBlock.Section(line.removePrefix("## ").trim()))
      }
      line.startsWith("- ") || line.startsWith("* ") -> {
        flushParagraph()
        result.add(ChangelogBlock.Bullet(line.drop(2).trim()))
      }
      else -> {
        if (paragraphBuffer.isNotEmpty()) paragraphBuffer.append(' ')
        paragraphBuffer.append(line)
      }
    }
  }
  flushParagraph()
  return result
}

private fun parseBoldMarkdown(text: String): AnnotatedString = buildAnnotatedString {
  var cursor = 0
  while (cursor < text.length) {
    val start = text.indexOf("**", cursor)
    if (start < 0) {
      append(text.substring(cursor))
      break
    }
    val end = text.indexOf("**", start + 2)
    if (end < 0) {
      append(text.substring(cursor))
      break
    }
    append(text.substring(cursor, start))
    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
      append(text.substring(start + 2, end))
    }
    cursor = end + 2
  }
}
