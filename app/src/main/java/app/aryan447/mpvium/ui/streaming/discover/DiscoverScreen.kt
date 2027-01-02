package app.aryan447.mpvium.ui.streaming.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.repository.wyzie.DiscoverFeed
import app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository
import app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult
import app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import app.aryan447.mpvium.ui.streaming.movies.MovieDetailScreen
import app.aryan447.mpvium.ui.streaming.series.SeriesDetailScreen
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

private enum class DiscoverFilter(val labelRes: Int) {
  ALL(R.string.discover_filter_all),
  MOVIES(R.string.nav_movies),
  SHOWS(R.string.nav_shows),
}

private data class DiscoverItem(
  val result: WyzieTmdbResult,
  val localMovie: LocalMovie? = null,
  val localSeries: LocalSeries? = null,
) {
  val isInLibrary: Boolean get() = localMovie != null || localSeries != null
  val isTv: Boolean get() = result.mediaType.equals("tv", ignoreCase = true)
}

private data class DiscoverData(
  val trending: List<DiscoverItem> = emptyList(),
  val popular: List<DiscoverItem> = emptyList(),
  val topRated: List<DiscoverItem> = emptyList(),
) {
  val isEmpty: Boolean get() = trending.isEmpty() && popular.isEmpty() && topRated.isEmpty()
}

@Serializable
object DiscoverScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val navigationBarHeight = LocalNavigationBarHeight.current
    val isGlass = LocalGlass.current
    val glassBackdrop = rememberGlassBackdrop()
    val glassStyle = glassSurfaceStyle(isDark = isSystemInDarkTheme(), kind = GlassKind.Bar)
    val isTv = LocalIsTv.current

    val wyzieRepository = koinInject<WyzieSearchRepository>()
    val libraryIndexRepository = koinInject<LibraryIndexRepository>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()

    var filter by remember { mutableStateOf(DiscoverFilter.ALL) }
    var inLibraryOnly by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf(DiscoverData()) }
    var previewItem by remember { mutableStateOf<DiscoverItem?>(null) }

    LaunchedEffect(refreshKey) {
      isLoading = true
      val loaded = withContext(Dispatchers.IO) {
        val library = runCatching { libraryIndexRepository.getLibrary() }.getOrNull()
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

        fun resolve(result: WyzieTmdbResult): DiscoverItem {
          val isTvItem = result.mediaType.equals("tv", ignoreCase = true)
          val normKey = StreamingMetadataRepository.normalizeKey(result.title)
          return if (isTvItem) {
            val matched = seriesByTmdb[result.id] ?: seriesByKey[normKey]
            DiscoverItem(result = result, localSeries = matched)
          } else {
            val matched = movieByTmdb[result.id] ?: movieByKey[normKey]
            DiscoverItem(result = result, localMovie = matched)
          }
        }

        val trendingMovies = async { wyzieRepository.getDiscoverList(DiscoverFeed.TRENDING, "movie") }
        val trendingTv = async { wyzieRepository.getDiscoverList(DiscoverFeed.TRENDING, "tv") }
        val popularMovies = async { wyzieRepository.getDiscoverList(DiscoverFeed.POPULAR, "movie") }
        val popularTv = async { wyzieRepository.getDiscoverList(DiscoverFeed.POPULAR, "tv") }
        val topRatedMovies = async { wyzieRepository.getDiscoverList(DiscoverFeed.TOP_RATED, "movie") }
        val topRatedTv = async { wyzieRepository.getDiscoverList(DiscoverFeed.TOP_RATED, "tv") }

        fun merge(movies: List<WyzieTmdbResult>, shows: List<WyzieTmdbResult>): List<DiscoverItem> =
          (movies + shows)
            .distinctBy { it.mediaType.lowercase() to it.id }
            .sortedByDescending { it.popularity ?: (it.voteAverage?.toDouble() ?: 0.0) }
            .map(::resolve)

        DiscoverData(
          trending = merge(trendingMovies.await(), trendingTv.await()),
          popular = merge(popularMovies.await(), popularTv.await()),
          topRated = (topRatedMovies.await() + topRatedTv.await())
            .distinctBy { it.mediaType.lowercase() to it.id }
            .sortedByDescending { it.voteAverage ?: 0f }
            .map(::resolve),
        )
      }
      data = loaded
      isLoading = false
    }

    fun List<DiscoverItem>.applyFilters(): List<DiscoverItem> = filter { item ->
      val typeMatches = when (filter) {
        DiscoverFilter.ALL -> true
        DiscoverFilter.MOVIES -> !item.isTv
        DiscoverFilter.SHOWS -> item.isTv
      }
      typeMatches && (!inLibraryOnly || item.isInLibrary)
    }

    val filteredTrending = remember(data.trending, filter, inLibraryOnly) { data.trending.applyFilters() }
    val filteredPopular = remember(data.popular, filter, inLibraryOnly) { data.popular.applyFilters() }
    val filteredTopRated = remember(data.topRated, filter, inLibraryOnly) { data.topRated.applyFilters() }

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.library_discover_title),
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
          },
          navigationIcon = {
            IconButton(
              onClick = {
                if (backstack.size > 1) backstack.removeLastOrNull()
              },
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back),
              )
            }
          },
          actions = {
            IconButton(
              onClick = { refreshKey++ },
              enabled = !isLoading,
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.discover_refresh),
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          modifier = Modifier.glassChrome(
            state = glassBackdrop,
            style = glassStyle,
            shape = RoundedCornerShape(0.dp),
            enabled = isGlass,
          ),
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        when {
          isLoading && data.isEmpty -> {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }

          data.isEmpty -> {
            EmptyState(
              icon = Icons.Filled.Explore,
              title = stringResource(R.string.discover_empty_title),
              message = stringResource(R.string.discover_empty_message),
              actionLabel = stringResource(R.string.discover_refresh),
              onAction = { refreshKey++ },
              modifier = Modifier.fillMaxSize(),
            )
          }

          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(
                top = 8.dp,
                bottom = navigationBarHeight + 24.dp,
              ),
              verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
              item {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(DiscoverFilter.entries) { entry ->
                    FilterChip(
                      selected = filter == entry,
                      onClick = { filter = entry },
                      label = { Text(stringResource(entry.labelRes)) },
                      colors = glassFilterChipColors(),
                    )
                  }
                  item {
                    FilterChip(
                      selected = inLibraryOnly,
                      onClick = { inLibraryOnly = !inLibraryOnly },
                      label = { Text(stringResource(R.string.discover_in_library)) },
                      leadingIcon = if (inLibraryOnly) {
                        {
                          Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      } else {
                        null
                      },
                      colors = glassFilterChipColors(),
                    )
                  }
                }
              }

              val onCardClick: (DiscoverItem) -> Unit = { item ->
                when {
                  item.localSeries != null -> backstack.add(SeriesDetailScreen(item.localSeries.id))
                  item.localMovie != null -> backstack.add(
                    MovieDetailScreen(
                      videoId = item.localMovie.video.id,
                      movieTitle = item.localMovie.title,
                      initialPosterUrl = item.localMovie.posterUrl ?: item.result.poster,
                    ),
                  )
                  else -> previewItem = item
                }
              }

              if (filteredTrending.isNotEmpty()) {
                item {
                  DiscoverSectionRow(
                    title = stringResource(R.string.discover_section_trending),
                    items = filteredTrending,
                    cardWidth = if (isTv) 156.dp else 132.dp,
                    onItemClick = onCardClick,
                  )
                }
              }

              if (filteredPopular.isNotEmpty()) {
                item {
                  DiscoverSectionRow(
                    title = stringResource(R.string.discover_section_popular),
                    items = filteredPopular,
                    cardWidth = if (isTv) 156.dp else 132.dp,
                    onItemClick = onCardClick,
                  )
                }
              }

              if (filteredTopRated.isNotEmpty()) {
                item {
                  DiscoverSectionRow(
                    title = stringResource(R.string.discover_section_top_rated),
                    items = filteredTopRated,
                    cardWidth = if (isTv) 156.dp else 132.dp,
                    onItemClick = onCardClick,
                  )
                }
              }

              if (filteredTrending.isEmpty() && filteredPopular.isEmpty() && filteredTopRated.isEmpty()) {
                item {
                  EmptyState(
                    icon = Icons.Filled.Explore,
                    title = stringResource(R.string.discover_filtered_empty_title),
                    message = stringResource(R.string.discover_filtered_empty_message),
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 48.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    previewItem?.let { item ->
      ModalBottomSheet(
        onDismissRequest = { previewItem = null },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerLow),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier = Modifier
                .width(96.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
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
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = item.result.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
              )
              val meta = buildList {
                add(if (item.isTv) "TV Show" else "Movie")
                item.result.releaseYear?.takeIf { it.isNotBlank() }?.let(::add)
                item.result.voteAverage?.takeIf { it > 0f }?.let {
                  add("★ ${String.format(java.util.Locale.US, "%.1f", it)}")
                }
              }.joinToString(" · ")
              Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Text(
                  text = stringResource(R.string.discover_not_in_library),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
          item.result.overview?.takeIf { it.isNotBlank() }?.let { overview ->
            Text(
              text = overview,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DiscoverSectionRow(
  title: String,
  items: List<DiscoverItem>,
  cardWidth: androidx.compose.ui.unit.Dp,
  onItemClick: (DiscoverItem) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(horizontal = 16.dp),
    )
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(items, key = { "${it.result.mediaType}_${it.result.id}" }) { item ->
        DiscoverPosterCard(
          item = item,
          cardWidth = cardWidth,
          onClick = { onItemClick(item) },
        )
      }
    }
  }
}

@Composable
private fun DiscoverPosterCard(
  item: DiscoverItem,
  cardWidth: androidx.compose.ui.unit.Dp,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Column(
    modifier = Modifier
      .width(cardWidth)
      .tvFocusHighlight(
        shape = RoundedCornerShape(14.dp),
        interactionSource = interactionSource,
        scale = 1.05f,
      )
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
      ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(2f / 3f)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
      StreamingImage(
        url = item.result.poster,
        fallbackVideo = null,
        isSeries = item.isTv,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      item.result.voteAverage?.takeIf { it > 0f }?.let { score ->
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = Color.Black.copy(alpha = 0.68f),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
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
              color = Color.White,
            )
          }
        }
      }

      if (item.isInLibrary) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
          border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(11.dp),
            )
            Text(
              text = stringResource(R.string.discover_in_library_badge),
              style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = item.result.title,
      style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
      color = MaterialTheme.colorScheme.onBackground,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    item.result.releaseYear?.takeIf { it.isNotBlank() }?.let { year ->
      Text(
        text = year,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
    }
  }
}
