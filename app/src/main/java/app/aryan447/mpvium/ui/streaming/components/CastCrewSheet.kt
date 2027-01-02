package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.repository.wyzie.TmdbCreditPerson
import app.aryan447.mpvium.repository.wyzie.TmdbCredits
import app.aryan447.mpvium.repository.wyzie.WyzieMediaMatcher
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private enum class CreditsTab {
  CAST,
  CREW,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastCrewSheet(
  title: String,
  year: String? = null,
  tmdbId: Int?,
  isTv: Boolean,
  onDismiss: () -> Unit,
) {
  val wyzieRepository = koinInject<WyzieSearchRepository>()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var isLoading by remember { mutableStateOf(true) }
  var credits by remember { mutableStateOf(TmdbCredits()) }
  var selectedTab by remember { mutableStateOf(CreditsTab.CAST) }

  LaunchedEffect(title, year, tmdbId, isTv) {
    isLoading = true
    credits = withContext(Dispatchers.IO) {
      val resolvedId = tmdbId ?: run {
        val expectedType = if (isTv) "tv" else "movie"
        val results = wyzieRepository.searchMedia(title).getOrNull() ?: return@withContext TmdbCredits()
        WyzieMediaMatcher.pickBest(results, expectedType, title, year)?.id
      } ?: return@withContext TmdbCredits()
      wyzieRepository.getTmdbCredits(resolvedId, isTv = isTv)
    }
    if (credits.cast.isEmpty() && credits.crew.isNotEmpty()) {
      selectedTab = CreditsTab.CREW
    }
    isLoading = false
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 560.dp)
        .padding(bottom = 20.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.cast_crew_title),
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      when {
        isLoading -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(180.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }

        credits.cast.isEmpty() && credits.crew.isEmpty() -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Groups,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = stringResource(R.string.cast_crew_empty),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        else -> {
          Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedTab == CreditsTab.CAST,
              onClick = { selectedTab = CreditsTab.CAST },
              label = { Text(stringResource(R.string.cast_crew_cast_count, credits.cast.size)) },
              colors = glassFilterChipColors(),
            )
            FilterChip(
              selected = selectedTab == CreditsTab.CREW,
              onClick = { selectedTab = CreditsTab.CREW },
              label = { Text(stringResource(R.string.cast_crew_crew_count, credits.crew.size)) },
              colors = glassFilterChipColors(),
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          val people = if (selectedTab == CreditsTab.CAST) credits.cast else credits.crew
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(people, key = { "${it.isCast}_${it.id}_${it.role}" }) { person ->
              CreditPersonRow(person = person)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CreditPersonRow(person: TmdbCreditPerson) {
  val initials = remember(person.name) {
    person.name
      .split(" ")
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercase() }
      .ifBlank { "?" }
  }
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.surfaceContainerHighest,
      modifier = Modifier.size(46.dp),
    ) {
      if (!person.profileUrl.isNullOrBlank()) {
        StreamingImage(
          url = person.profileUrl,
          fallbackVideo = null,
          isSeries = false,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape),
        )
      } else {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        ) {
          Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = person.name,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (person.role.isNotBlank()) {
        Text(
          text = person.role,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
