package app.aryan447.mpvium.ui.streaming.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.repository.wyzie.RelatedFeed
import app.aryan447.mpvium.repository.wyzie.WyzieMediaMatcher
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult
import app.aryan447.mpvium.ui.streaming.movies.MovieDetailScreen
import app.aryan447.mpvium.ui.streaming.series.SeriesDetailScreen
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.utils.LocalBackStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

private enum class RelatedTab {
  RECOMMENDED,
  SIMILAR,
}

private data class RelatedTitleItem(
  val result: WyzieTmdbResult,
  val localMovie: LocalMovie? = null,
  val localSeries: LocalSeries? = null,
) {
  val isInLibrary: Boolean get() = localMovie != null || localSeries != null
  val isTv: Boolean get() = result.mediaType.equals("tv", ignoreCase = true)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelatedTitlesSheet(
  title: String,
  year: String? = null,
  tmdbId: Int?,
  isTv: Boolean,
  onDismiss: () -> Unit,
) {
  val backstack = LocalBackStack.current
  val wyzieRepository = koinInject<WyzieSearchRepository>()
  val libraryIndexRepository = koinInject<LibraryIndexRepository>()
  val metadataRepository = koinInject<StreamingMetadataRepository>()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var isLoading by remember { mutableStateOf(true) }
  var recommended by remember { mutableStateOf<List<RelatedTitleItem>>(emptyList()) }
  var similar by remember { mutableStateOf<List<RelatedTitleItem>>(emptyList()) }
  var selectedTab by remember { mutableStateOf(RelatedTab.RECOMMENDED) }

  LaunchedEffect(title, year, tmdbId, isTv) {
    isLoading = true
    val pair = withContext(Dispatchers.IO) {
      val resolvedId = tmdbId ?: run {
        val expectedType = if (isTv) "tv" else "movie"
        val results = wyzieRepository.searchMedia(title).getOrNull() ?: return@withContext emptyList<RelatedTitleItem>() to emptyList()
        WyzieMediaMatcher.pickBest(results, expectedType, title, year)?.id
      } ?: return@withContext emptyList<RelatedTitleItem>() to emptyList()

      val libraryDeferred = async { runCatching { libraryIndexRepository.getLibrary() }.getOrNull() }
      val recDeferred = async { wyzieRepository.getTmdbRelated(resolvedId, isTv = isTv, feed = RelatedFeed.RECOMMENDATIONS) }
      val simDeferred = async { wyzieRepository.getTmdbRelated(resolvedId, isTv = isTv, feed = RelatedFeed.SIMILAR) }

      val library = libraryDeferred.await()
      val cachedMovies = library?.movies.orEmpty().map { metadataRepository.applyCachedMovie(it) }
      val cachedSeries = library?.series.orEmpty().map { metadataRepository.applyCachedSeries(it) }

      val movieByTmdb = cachedMovies.mapNotNull { m -> m.tmdbId?.let { it to m } }.toMap()
      val movieByKey = cachedMovies.associateBy {
        StreamingMetadataRepository.normalizeKey(it.originalTitle ?: it.title)
      }
      val seriesByTmdb = cachedSeries.mapNotNull { s -> s.tmdbId?.let { it to s } }.toMap()
      val seriesByKey = cachedSeries.associateBy {
        StreamingMetadataRepository.normalizeKey(it.originalTitle ?: it.title)
      }

      fun resolve(result: WyzieTmdbResult): RelatedTitleItem {
        val isTvItem = result.mediaType.equals("tv", ignoreCase = true)
        val normKey = StreamingMetadataRepository.normalizeKey(result.title)
        return if (isTvItem) {
          RelatedTitleItem(result = result, localSeries = seriesByTmdb[result.id] ?: seriesByKey[normKey])
        } else {
          RelatedTitleItem(result = result, localMovie = movieByTmdb[result.id] ?: movieByKey[normKey])
        }
      }

      recDeferred.await().map(::resolve) to simDeferred.await().map(::resolve)
    }

    recommended = pair.first
    similar = pair.second
    if (recommended.isEmpty() && similar.isNotEmpty()) {
      selectedTab = RelatedTab.SIMILAR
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
        .heightIn(max = 580.dp)
        .padding(bottom = 20.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = stringResource(R.string.related_titles_menu),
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

        recommended.isEmpty() && similar.isEmpty() -> {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesomeMotion,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = stringResource(R.string.related_titles_empty),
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
              selected = selectedTab == RelatedTab.RECOMMENDED,
              onClick = { selectedTab = RelatedTab.RECOMMENDED },
              label = { Text(stringResource(R.string.related_recommended_count, recommended.size)) },
              colors = glassFilterChipColors(),
            )
            FilterChip(
              selected = selectedTab == RelatedTab.SIMILAR,
              onClick = { selectedTab = RelatedTab.SIMILAR },
              label = { Text(stringResource(R.string.related_similar_count, similar.size)) },
              colors = glassFilterChipColors(),
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          val items = if (selectedTab == RelatedTab.RECOMMENDED) recommended else similar
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(items, key = { "${it.result.mediaType}_${it.result.id}" }) { item ->
              RelatedTitleRow(
                item = item,
                onClick = if (item.isInLibrary) {
                  {
                    onDismiss()
                    when {
                      item.localSeries != null -> backstack.add(SeriesDetailScreen(item.localSeries.id))
                      item.localMovie != null -> backstack.add(
                        MovieDetailScreen(
                          videoId = item.localMovie.video.id,
                          movieTitle = item.localMovie.title,
                          initialPosterUrl = item.localMovie.posterUrl ?: item.result.poster,
                        ),
                      )
                    }
                  }
                } else {
                  null
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RelatedTitleRow(
  item: RelatedTitleItem,
  onClick: (() -> Unit)?,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .width(56.dp)
        .aspectRatio(2f / 3f)
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
      StreamingImage(
        url = item.result.poster,
        fallbackVideo = null,
        isSeries = item.isTv,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = item.result.title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val meta = buildList {
          add(if (item.isTv) "TV Show" else "Movie")
          item.result.releaseYear?.takeIf { it.isNotBlank() }?.let(::add)
        }.joinToString(" · ")
        Text(
          text = meta,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        item.result.voteAverage?.takeIf { it > 0f }?.let { score ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = Color(0xFFFFC107),
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = String.format(java.util.Locale.US, "%.1f", score),
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (item.isInLibrary) {
          Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(10.dp),
              )
              Text(
                text = stringResource(R.string.discover_in_library_badge),
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }
      item.result.overview?.takeIf { it.isNotBlank() }?.let { overview ->
        Text(
          text = overview,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
