package app.aryan447.mpvium.ui.streaming.movies

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.glassSearchBarColors
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.streaming.MovieLibraryClassifier
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.repository.intro.IntroSkipRepository
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.FoldersPreferences
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.preferences.MovieSort
import app.aryan447.mpvium.preferences.StreamingPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.components.pullrefresh.PullRefreshBox
import app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight
import app.aryan447.mpvium.ui.browser.components.MediaLayoutMenuItem
import app.aryan447.mpvium.ui.browser.components.SettingsOverflowMenu
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.browser.dialogs.DeleteConfirmationDialog
import app.aryan447.mpvium.ui.preferences.FoldersPreferencesScreen
import app.aryan447.mpvium.ui.streaming.components.DETAIL_PANE_WEIGHT
import app.aryan447.mpvium.ui.streaming.components.LIST_PANE_WEIGHT
import app.aryan447.mpvium.ui.streaming.components.ListPaneTopBar
import app.aryan447.mpvium.ui.streaming.components.LibraryFilterBar
import app.aryan447.mpvium.ui.streaming.components.LibraryResultCount
import app.aryan447.mpvium.ui.streaming.components.MovieDurationFilter
import app.aryan447.mpvium.ui.streaming.components.MovieDurationFilterButton
import app.aryan447.mpvium.ui.streaming.components.MovieListRow
import app.aryan447.mpvium.ui.streaming.components.MoviePosterCard
import app.aryan447.mpvium.ui.streaming.components.ScrollToTopPill
import app.aryan447.mpvium.ui.streaming.components.MovieWatchFilter
import app.aryan447.mpvium.ui.streaming.components.SortOption
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalDetailPaneBack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.permission.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object MoviesGridScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val streamingPreferences = koinInject<StreamingPreferences>()
    val libraryIndexRepository = koinInject<LibraryIndexRepository>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()
    val introSkipRepository = koinInject<IntroSkipRepository>()
    val foldersPreferences = koinInject<FoldersPreferences>()
    val browserPreferences = koinInject<BrowserPreferences>()
    val layoutMovies by browserPreferences.layoutMovies.collectAsState()
    // Empty-state hint (issue #87): when whitelist-only leaves no results,
    // offer a one-tap route to Settings → Folders.
    val whitelistOnlyEnabled by foldersPreferences.whitelistOnlyEnabled.collectAsState()
    val whitelistedFolders by foldersPreferences.whitelistedFolders.collectAsState()
    val libraryFiltered = whitelistOnlyEnabled && whitelistedFolders.isNotEmpty()
    val isTv = LocalIsTv.current
    val navigationBarHeight = LocalNavigationBarHeight.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val columns = when {
      isTv -> 7
      isTablet -> if (isLandscape) 5 else 4
      isLandscape -> 4
      else -> 3
    }

    var movieList by remember { mutableStateOf<List<LocalMovie>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var moviePendingDeletion by remember { mutableStateOf<LocalMovie?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val isRefreshing = remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    var lastLayoutMode by remember { mutableStateOf(layoutMovies) }
    LaunchedEffect(layoutMovies) {
      if (lastLayoutMode != layoutMovies) {
        if (layoutMovies == MediaLayoutMode.GRID) {
          gridState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        } else {
          listState.scrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
        lastLayoutMode = layoutMovies
      }
    }

    // Master-detail on wide screens when this grid is the tab root.
    // Pushed instances (e.g. from home See-all) stay single-pane.
    var selectedMovieId by rememberSaveable { mutableStateOf<Long?>(null) }
    val twoPane = !isTv && configuration.screenWidthDp >= 840 && backstack.size == 1
    BackHandler(enabled = twoPane && selectedMovieId != null) {
      selectedMovieId = null
    }
    val isGrid = layoutMovies == MediaLayoutMode.GRID
    val atTop by remember(isGrid) {
      derivedStateOf {
        if (isGrid) {
          gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        } else {
          listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
      }
    }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(refreshKey) {
      withContext(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary(force = isRefreshing.value)
        // The scanner treats every non-episode file as a movie. Keep reels,
        // trailers, social exports and personal clips out of the Movies grid;
        // they are not deleted or moved, and Folders still lists every file.
        val libraryMovies = detected.movies.filter { MovieLibraryClassifier.isMovieLibraryItem(it, isTv = isTv) }
        // Drop cached TMDB entries for deleted movies.
        // Remaining movies reuse their cache with no re-scrape.
        runCatching {
          metadataRepository.pruneStaleMetadata(
            presentMovieKeys = detected.movies.map {
              StreamingMetadataRepository.movieKeyFor(it.title, it.year)
            }.toSet(),
          )
        }
        val cachedMovies = libraryMovies.map { metadataRepository.applyCachedMovie(it) }
        movieList = cachedMovies
        isLoading = false

        // Background enrichment. Start from the detected copies so cache keys
        // keep using the filename title/year, not the TMDb display year.
        val enriched = libraryMovies.map { metadataRepository.enrichMovie(it) }
        movieList = enriched
      }
    }

    // Refresh progress after exiting the player. The player persists its final
    // position in onStop/onDestroy, which can land after ON_RESUME, so also
    // refresh on the post-save notification to correct a stale read. Cached
    // enrichment only: no extra network calls.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
      var resumedOnce = false
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          if (resumedOnce) {
            refreshKey++
          } else {
            resumedOnce = true
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
      MediaLibraryEvents.changes.collect { refreshKey++ }
    }

    var movieFilterOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val movieFilter = MovieWatchFilter.entries[movieFilterOrdinal.coerceIn(MovieWatchFilter.entries.indices)]
    val movieDurationFilter by streamingPreferences.movieDurationFilter.collectAsState()
    val movieSort by streamingPreferences.movieSort.collectAsState()
    val movieSortOptions = remember {
      MovieSort.entries.map { SortOption(it, it.label) }
    }

    val filteredMovies = remember(movieList, searchQuery, movieFilter, movieDurationFilter, movieSort) {
      var result = if (searchQuery.isBlank()) {
        movieList
      } else {
        movieList.filter { it.title.lowercase().contains(searchQuery.lowercase()) }
      }
      result = when (movieFilter) {
        MovieWatchFilter.ALL -> result
        MovieWatchFilter.UNWATCHED -> result.filter { !it.isWatched && it.progressPercentage <= 0f }
        MovieWatchFilter.STARTED -> result.filter { !it.isWatched && it.progressPercentage > 0f }
        MovieWatchFilter.WATCHED -> result.filter { it.isWatched }
      }
      result = when (movieDurationFilter) {
        MovieDurationFilter.ALL -> result
        MovieDurationFilter.AT_LEAST_30M -> result.filter { it.video.duration >= 30 * 60 * 1000L }
        MovieDurationFilter.AT_LEAST_1H -> result.filter { it.video.duration >= 60 * 60 * 1000L }
        MovieDurationFilter.AT_LEAST_1H30M -> result.filter { it.video.duration >= 90 * 60 * 1000L }
      }
      result = when (movieSort) {
        MovieSort.NAME -> result.sortedBy { it.title.lowercase() }
        MovieSort.RECENTLY_ADDED -> result.sortedByDescending { it.video.dateAdded }
        MovieSort.RATING -> result.sortedByDescending { it.rating ?: -1f }
        MovieSort.LONGEST -> result.sortedByDescending { it.video.duration }
        MovieSort.SHORTEST -> result.sortedBy { it.video.duration }
      }
      result
    }

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        val isGlass = LocalGlass.current
        val glassBackdrop = rememberGlassBackdrop()
        val glassStyle = glassSurfaceStyle(isDark = isSystemInDarkTheme(), kind = GlassKind.Bar)
        ListPaneTopBar(twoPane = twoPane) {
          if (isSearching) {
            SearchBar(
              inputField = {
                SearchBarDefaults.InputField(
                  query = searchQuery,
                  onQueryChange = { searchQuery = it },
                  onSearch = {},
                  expanded = false,
                  onExpandedChange = {},
                  placeholder = { Text("Search movies...") },
                  leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                  trailingIcon = {
                    IconButton(onClick = {
                      isSearching = false
                      searchQuery = ""
                    }) {
                      Icon(Icons.Filled.Close, contentDescription = "Close search")
                    }
                  },
                )
              },
              expanded = false,
              onExpandedChange = {},
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .glassChrome(
                  state = glassBackdrop,
                  style = glassStyle,
                  shape = RoundedCornerShape(28.dp),
                  enabled = isGlass,
                  rim = true,
                ),
              colors = if (isGlass) {
                SearchBarDefaults.colors(containerColor = Color.Transparent)
              } else {
                glassSearchBarColors()
              },
              shape = RoundedCornerShape(28.dp),
              tonalElevation = if (isGlass) 0.dp else 6.dp,
            ) {}
          } else {
            TopAppBar(
              title = {
                Text(
                  text = "Movies",
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
              },
              navigationIcon = {
                if (backstack.size > 1) {
                  IconButton(
                    onClick = {
                      if (backstack.size > 1) {
                        backstack.removeLastOrNull()
                      }
                    }
                  ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                  }
                }
              },
              actions = {
                IconButton(onClick = { isSearching = true }) {
                  Icon(Icons.Filled.Search, contentDescription = "Search")
                }
                SettingsOverflowMenu { dismiss ->
                  MediaLayoutMenuItem(
                    mode = layoutMovies,
                    onModeChange = { browserPreferences.layoutMovies.set(it) },
                    dismiss = dismiss,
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
          }
        }
      },
    ) { innerPadding ->
      if (twoPane) {
        Row(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .weight(LIST_PANE_WEIGHT)
              .fillMaxHeight(),
          ) {
            MoviesGridContent(
              innerPadding = innerPadding,
              isLoading = isLoading,
              filteredMovies = filteredMovies,
              searchQuery = searchQuery,
              onClearSearch = { searchQuery = "" },
              columns = columns,
              gridState = gridState,
              listState = listState,
              layoutMode = layoutMovies,
              navigationBarHeight = navigationBarHeight,
              isRefreshing = isRefreshing,
              onRefresh = { refreshKey++ },
              refreshEnabled = atTop && !isLoading,
              movieFilter = movieFilter,
              onMovieFilterChange = { movieFilterOrdinal = it.ordinal },
              movieDurationFilter = movieDurationFilter,
              onMovieDurationFilterChange = { streamingPreferences.movieDurationFilter.set(it) },
              movieSort = movieSort,
              movieSortOptions = movieSortOptions,
              onMovieSortChange = { streamingPreferences.movieSort.set(it) },
              totalMovieCount = movieList.size,
              libraryFiltered = libraryFiltered,
              onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
              onMovieClick = { selectedMovieId = it.video.id },
              onMovieLongClick = { moviePendingDeletion = it },
            )
          }
          VerticalDivider(modifier = Modifier.fillMaxHeight())
          Box(
            modifier = Modifier
              .weight(DETAIL_PANE_WEIGHT)
              .fillMaxHeight(),
          ) {
            MovieDetailPane(
              selectedMovieId = selectedMovieId,
              movieList = movieList,
              onClearSelection = { selectedMovieId = null },
            )
          }
        }
      } else {
        MoviesGridContent(
          innerPadding = innerPadding,
          isLoading = isLoading,
          filteredMovies = filteredMovies,
          searchQuery = searchQuery,
          onClearSearch = { searchQuery = "" },
          columns = columns,
          gridState = gridState,
          listState = listState,
          layoutMode = layoutMovies,
          navigationBarHeight = navigationBarHeight,
          isRefreshing = isRefreshing,
          onRefresh = { refreshKey++ },
          refreshEnabled = atTop && !isLoading,
          movieFilter = movieFilter,
          onMovieFilterChange = { movieFilterOrdinal = it.ordinal },
          movieDurationFilter = movieDurationFilter,
          onMovieDurationFilterChange = { streamingPreferences.movieDurationFilter.set(it) },
          movieSort = movieSort,
          movieSortOptions = movieSortOptions,
          onMovieSortChange = { streamingPreferences.movieSort.set(it) },
          totalMovieCount = movieList.size,
          libraryFiltered = libraryFiltered,
          onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
          onMovieClick = { backstack.add(MovieDetailScreen(it.video.id, it.title, it.posterUrl)) },
          onMovieLongClick = { moviePendingDeletion = it },
        )
      }
    }

    moviePendingDeletion?.let { movie ->
      DeleteConfirmationDialog(
        isOpen = true,
        onDismiss = { moviePendingDeletion = null },
        onConfirm = {
          coroutineScope.launch {
            PermissionUtils.StorageOps.deleteVideos(context, listOf(movie.video))
            // Movie file is gone: drop its cached TMDB entry immediately.
            runCatching { metadataRepository.clearMovieMetadata(movie.title, movie.originalTitle) }
            // Movie file is gone: drop its cached intro/recap windows too.
            runCatching { introSkipRepository.evictAll(listOf(movie.video.displayName, movie.title)) }
            movieList = movieList.filterNot { it.video.id == movie.video.id }
          }
        },
        itemType = "movie",
        itemCount = 1,
        itemNames = listOf(movie.title),
      )
    }
  }
}

@Composable
private fun MoviesGridContent(
  innerPadding: PaddingValues,
  isLoading: Boolean,
  filteredMovies: List<LocalMovie>,
  searchQuery: String,
  onClearSearch: () -> Unit,
  columns: Int,
  gridState: LazyGridState,
  listState: LazyListState,
  layoutMode: MediaLayoutMode,
  navigationBarHeight: Dp,
  isRefreshing: MutableState<Boolean>,
  onRefresh: suspend () -> Unit,
  refreshEnabled: Boolean,
  movieFilter: MovieWatchFilter,
  onMovieFilterChange: (MovieWatchFilter) -> Unit,
  movieDurationFilter: MovieDurationFilter,
  onMovieDurationFilterChange: (MovieDurationFilter) -> Unit,
  movieSort: MovieSort,
  movieSortOptions: List<SortOption<MovieSort>>,
  onMovieSortChange: (MovieSort) -> Unit,
  totalMovieCount: Int,
  libraryFiltered: Boolean,
  onManageLibrarySources: () -> Unit,
  onMovieClick: (LocalMovie) -> Unit,
  onMovieLongClick: (LocalMovie) -> Unit,
) {
  if (isLoading) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.Center,
    ) {
      CircularProgressIndicator()
    }
  } else if (filteredMovies.isEmpty()) {
    val filteringByWatchState = movieFilter != MovieWatchFilter.ALL
    val filteringByDuration = movieDurationFilter != MovieDurationFilter.ALL
    val hasFilter = filteringByWatchState || filteringByDuration
    EmptyState(
      icon = Icons.Filled.Movie,
      title = when {
        searchQuery.isNotBlank() -> "No movies found"
        filteringByWatchState && filteringByDuration -> "No matching movies"
        filteringByWatchState -> "No ${movieFilter.label.lowercase()} movies"
        filteringByDuration -> "No movies (${stringResource(movieDurationFilter.labelRes)})"
        else -> "No movies detected"
      },
      message = when {
        searchQuery.isNotBlank() -> "No movies match '$searchQuery'"
        hasFilter -> "Try a different filter"
        libraryFiltered -> stringResource(R.string.library_sources_banner_message)
        else -> "Add movie files to your device storage to see them here"
      },
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      actionLabel = when {
        searchQuery.isNotBlank() -> "Clear search"
        hasFilter -> "Show all"
        libraryFiltered -> stringResource(R.string.library_sources_empty_action)
        else -> null
      },
      onAction = when {
        searchQuery.isNotBlank() -> onClearSearch
        hasFilter -> ({
          onMovieFilterChange(MovieWatchFilter.ALL)
          onMovieDurationFilterChange(MovieDurationFilter.ALL)
        })
        libraryFiltered -> onManageLibrarySources
        else -> null
      },
    )
  } else {
    PullRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      enabled = refreshEnabled,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      val appearancePreferences = koinInject<AppearancePreferences>()
      val showPosterRatings by appearancePreferences.showPosterRatings.collectAsState()
      val isGlass = LocalGlass.current
      val scrollPillBackdrop = rememberGlassBackdrop()
      if (layoutMode == MediaLayoutMode.GRID) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(columns),
          state = gridState,
          modifier = Modifier
            .fillMaxSize()
            .glassBackdropSource(scrollPillBackdrop, enabled = isGlass),
          contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = navigationBarHeight + 24.dp,
          ),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item(span = { GridItemSpan(columns) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              LibraryFilterBar(
                options = MovieWatchFilter.entries,
                selected = movieFilter,
                labelOf = { it.label },
                onSelect = onMovieFilterChange,
                sorts = movieSortOptions,
                selectedSort = movieSort,
                onSortSelect = onMovieSortChange,
                modifier = Modifier.padding(horizontal = 4.dp),
              ) {
                MovieDurationFilterButton(
                  selected = movieDurationFilter,
                  onSelect = onMovieDurationFilterChange,
                )
              }
              LibraryResultCount(
                shown = filteredMovies.size,
                total = totalMovieCount,
              )
            }
          }
          items(filteredMovies, key = { "grid_movie_${it.video.id}" }) { movie ->
            MoviePosterCard(
              movie = movie,
              onClick = { onMovieClick(movie) },
              onLongClick = { onMovieLongClick(movie) },
              cardWidth = 180.dp,
              showRating = showPosterRatings,
              enableSharedTransition = true,
            )
          }
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .glassBackdropSource(scrollPillBackdrop, enabled = isGlass),
          contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = navigationBarHeight + 24.dp,
          ),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item(key = "filter_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              LibraryFilterBar(
                options = MovieWatchFilter.entries,
                selected = movieFilter,
                labelOf = { it.label },
                onSelect = onMovieFilterChange,
                sorts = movieSortOptions,
                selectedSort = movieSort,
                onSortSelect = onMovieSortChange,
                modifier = Modifier.padding(horizontal = 4.dp),
              ) {
                MovieDurationFilterButton(
                  selected = movieDurationFilter,
                  onSelect = onMovieDurationFilterChange,
                )
              }
              LibraryResultCount(
                shown = filteredMovies.size,
                total = totalMovieCount,
              )
            }
          }
          items(filteredMovies, key = { "list_movie_${it.video.id}" }) { movie ->
            MovieListRow(
              movie = movie,
              onClick = { onMovieClick(movie) },
              onLongClick = { onMovieLongClick(movie) },
              showRating = showPosterRatings,
            )
          }
        }
      }

      ScrollToTopPill(
        gridState = if (layoutMode == MediaLayoutMode.GRID) gridState else null,
        listState = if (layoutMode != MediaLayoutMode.GRID) listState else null,
        bottomPadding = navigationBarHeight + 16.dp,
        glassBackdrop = scrollPillBackdrop,
      )
    }
  }
}

@Composable
private fun MovieDetailPane(
  selectedMovieId: Long?,
  movieList: List<LocalMovie>,
  onClearSelection: () -> Unit,
) {
  val selected = movieList.find { it.video.id == selectedMovieId }
  Box(modifier = Modifier.fillMaxSize()) {
    if (selected == null) {
      EmptyState(
        icon = Icons.Filled.Movie,
        title = "Select a movie",
        message = "Pick a movie to see details, actions and matches here",
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      key(selected.video.id) {
        CompositionLocalProvider(LocalDetailPaneBack provides onClearSelection) {
          MovieDetailScreen(selected.video.id, selected.title).Content()
        }
      }
    }
  }
}
