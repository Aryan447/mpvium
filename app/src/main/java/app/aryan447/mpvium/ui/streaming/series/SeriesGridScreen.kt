package app.aryan447.mpvium.ui.streaming.series

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.FoldersPreferences
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.preferences.SeriesSort
import app.aryan447.mpvium.preferences.StreamingPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.components.pullrefresh.PullRefreshBox
import app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight
import app.aryan447.mpvium.ui.browser.components.MediaLayoutMenuItem
import app.aryan447.mpvium.ui.browser.components.SettingsOverflowMenu
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.preferences.FoldersPreferencesScreen
import app.aryan447.mpvium.ui.streaming.components.DETAIL_PANE_WEIGHT
import app.aryan447.mpvium.ui.streaming.components.LIST_PANE_WEIGHT
import app.aryan447.mpvium.ui.streaming.components.ListPaneTopBar
import app.aryan447.mpvium.ui.streaming.components.LibraryFilterBar
import app.aryan447.mpvium.ui.streaming.components.LibraryResultCount
import app.aryan447.mpvium.ui.streaming.components.SeriesListRow
import app.aryan447.mpvium.ui.streaming.components.ScrollToTopPill
import app.aryan447.mpvium.ui.streaming.components.SeriesPosterCard
import app.aryan447.mpvium.ui.streaming.components.SeriesWatchFilter
import app.aryan447.mpvium.ui.streaming.components.SortOption
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalDetailPaneBack
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object SeriesGridScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val streamingPreferences = koinInject<StreamingPreferences>()
    val libraryIndexRepository = koinInject<LibraryIndexRepository>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()
    val foldersPreferences = koinInject<FoldersPreferences>()
    val browserPreferences = koinInject<BrowserPreferences>()
    val layoutShows by browserPreferences.layoutShows.collectAsState()
    // Empty-state hint (issue #87): when whitelist-only leaves no results,
    // offer a one-tap route to Settings → Folders.
    val whitelistOnlyEnabled by foldersPreferences.whitelistOnlyEnabled.collectAsState()
    val whitelistedFolders by foldersPreferences.whitelistedFolders.collectAsState()
    val libraryFiltered = whitelistOnlyEnabled && whitelistedFolders.isNotEmpty()
    val isTv = app.aryan447.mpvium.ui.utils.LocalIsTv.current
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

    var seriesList by remember { mutableStateOf<List<LocalSeries>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val isRefreshing = remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    var lastLayoutMode by remember { mutableStateOf(layoutShows) }
    LaunchedEffect(layoutShows) {
      if (lastLayoutMode != layoutShows) {
        if (layoutShows == MediaLayoutMode.GRID) {
          gridState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        } else {
          listState.scrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
        lastLayoutMode = layoutShows
      }
    }

    // Master-detail on wide screens when this grid is the tab root.
    // Pushed instances (e.g. from home See-all) stay single-pane.
    var selectedSeriesId by rememberSaveable { mutableStateOf<String?>(null) }
    val twoPane = !isTv && configuration.screenWidthDp >= 840 && backstack.size == 1
    BackHandler(enabled = twoPane && selectedSeriesId != null) {
      selectedSeriesId = null
    }
    val isGrid = layoutShows == MediaLayoutMode.GRID
    val atTop by remember(isGrid) {
      derivedStateOf {
        if (isGrid) {
          gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
        } else {
          listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
      }
    }

    LaunchedEffect(refreshKey) {
      withContext(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary(force = isRefreshing.value)
        // Drop cached TMDB entries for shows with zero episodes left.
        // Remaining shows reuse their cache with no re-scrape.
        runCatching {
          metadataRepository.pruneStaleMetadata(
            presentSeriesIds = detected.series.map { it.id }.toSet(),
          )
        }
        val cachedSeries = detected.series.map { metadataRepository.applyCachedSeries(it) }
        seriesList = cachedSeries
        isLoading = false

        // Background enrichment
        val enriched = detected.series.map { metadataRepository.enrichSeries(it) }
        seriesList = enriched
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

    var seriesFilterOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val seriesFilter = SeriesWatchFilter.entries[seriesFilterOrdinal.coerceIn(SeriesWatchFilter.entries.indices)]
    val seriesSort by streamingPreferences.seriesSort.collectAsState()
    val seriesSortOptions = remember {
      SeriesSort.entries.map { SortOption(it, it.label) }
    }

    val filteredSeries = remember(seriesList, searchQuery, seriesFilter, seriesSort) {
      var result = if (searchQuery.isBlank()) {
        seriesList
      } else {
        seriesList.filter { it.title.lowercase().contains(searchQuery.lowercase()) }
      }
      result = when (seriesFilter) {
        SeriesWatchFilter.ALL -> result
        SeriesWatchFilter.IN_PROGRESS -> result.filter { it.watchedEpisodesCount > 0 && !it.isCompleted }
        SeriesWatchFilter.UNWATCHED -> result.filter { it.watchedEpisodesCount == 0 }
        SeriesWatchFilter.FINISHED -> result.filter { it.isCompleted }
      }
      result = when (seriesSort) {
        SeriesSort.NAME -> result.sortedBy { it.title.lowercase() }
        SeriesSort.RECENTLY_ADDED -> result.sortedByDescending { series ->
          series.seasons.values.flatten().maxOfOrNull { it.video.dateAdded } ?: Long.MIN_VALUE
        }
        SeriesSort.PROGRESS -> result.sortedWith(
          compareByDescending<LocalSeries> { it.progressPercentage }.thenBy { it.title.lowercase() },
        )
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
                  placeholder = { Text("Search TV shows...") },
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
                  text = "Shows",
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
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.create_series)) },
                    trailingIcon = {
                      Icon(Icons.Filled.Add, contentDescription = null)
                    },
                    onClick = {
                      dismiss()
                      backstack.add(CustomSeriesBuilderScreen())
                    },
                  )
                  MediaLayoutMenuItem(
                    mode = layoutShows,
                    onModeChange = { browserPreferences.layoutShows.set(it) },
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
            SeriesGridContent(
              innerPadding = innerPadding,
              isLoading = isLoading,
              filteredSeries = filteredSeries,
              searchQuery = searchQuery,
              onClearSearch = { searchQuery = "" },
              columns = columns,
              gridState = gridState,
              listState = listState,
              layoutMode = layoutShows,
              navigationBarHeight = navigationBarHeight,
              isRefreshing = isRefreshing,
              onRefresh = { refreshKey++ },
              refreshEnabled = atTop && !isLoading,
              seriesFilter = seriesFilter,
              onSeriesFilterChange = { seriesFilterOrdinal = it.ordinal },
              seriesSort = seriesSort,
              seriesSortOptions = seriesSortOptions,
              onSeriesSortChange = { streamingPreferences.seriesSort.set(it) },
              totalSeriesCount = seriesList.size,
              libraryFiltered = libraryFiltered,
              onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
              onSeriesClick = { selectedSeriesId = it.id },
              onCreateSeries = { backstack.add(CustomSeriesBuilderScreen()) },
            )
          }
          VerticalDivider(modifier = Modifier.fillMaxHeight())
          Box(
            modifier = Modifier
              .weight(DETAIL_PANE_WEIGHT)
              .fillMaxHeight(),
          ) {
            SeriesDetailPane(
              selectedSeriesId = selectedSeriesId,
              seriesList = seriesList,
              onClearSelection = { selectedSeriesId = null },
            )
          }
        }
      } else {
        SeriesGridContent(
          innerPadding = innerPadding,
          isLoading = isLoading,
          filteredSeries = filteredSeries,
          searchQuery = searchQuery,
          onClearSearch = { searchQuery = "" },
          columns = columns,
          gridState = gridState,
          listState = listState,
          layoutMode = layoutShows,
          navigationBarHeight = navigationBarHeight,
          isRefreshing = isRefreshing,
          onRefresh = { refreshKey++ },
          refreshEnabled = atTop && !isLoading,
          seriesFilter = seriesFilter,
          onSeriesFilterChange = { seriesFilterOrdinal = it.ordinal },
          seriesSort = seriesSort,
          seriesSortOptions = seriesSortOptions,
          onSeriesSortChange = { streamingPreferences.seriesSort.set(it) },
          totalSeriesCount = seriesList.size,
          libraryFiltered = libraryFiltered,
          onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
          onSeriesClick = { backstack.add(SeriesDetailScreen(it.id, it.posterUrl)) },
          onCreateSeries = { backstack.add(CustomSeriesBuilderScreen()) },
        )
      }
    }
  }
}

@Composable
private fun SeriesGridContent(
  innerPadding: PaddingValues,
  isLoading: Boolean,
  filteredSeries: List<LocalSeries>,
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
  seriesFilter: SeriesWatchFilter,
  onSeriesFilterChange: (SeriesWatchFilter) -> Unit,
  seriesSort: SeriesSort,
  seriesSortOptions: List<SortOption<SeriesSort>>,
  onSeriesSortChange: (SeriesSort) -> Unit,
  totalSeriesCount: Int,
  libraryFiltered: Boolean,
  onManageLibrarySources: () -> Unit,
  onSeriesClick: (LocalSeries) -> Unit,
  onCreateSeries: () -> Unit,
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
  } else if (filteredSeries.isEmpty()) {
    val filteringByWatchState = seriesFilter != SeriesWatchFilter.ALL
    EmptyState(
      icon = Icons.Filled.Tv,
      title = when {
        searchQuery.isNotBlank() -> "No TV shows found"
        filteringByWatchState -> "No ${seriesFilter.label.lowercase()} shows"
        else -> "No TV shows detected"
      },
      message = when {
        searchQuery.isNotBlank() -> "No TV shows match '$searchQuery'"
        filteringByWatchState -> "Try a different watch-state filter"
        libraryFiltered -> stringResource(R.string.library_sources_banner_message)
        else -> stringResource(R.string.custom_series_empty_shows_help)
      },
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      actionLabel = when {
        searchQuery.isNotBlank() -> "Clear search"
        filteringByWatchState -> "Show all"
        libraryFiltered -> stringResource(R.string.library_sources_empty_action)
        else -> stringResource(R.string.create_series)
      },
      onAction = when {
        searchQuery.isNotBlank() -> onClearSearch
        filteringByWatchState -> ({ onSeriesFilterChange(SeriesWatchFilter.ALL) })
        libraryFiltered -> onManageLibrarySources
        else -> onCreateSeries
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
            Column {
              LibraryFilterBar(
                options = SeriesWatchFilter.entries,
                selected = seriesFilter,
                labelOf = { it.label },
                onSelect = onSeriesFilterChange,
                sorts = seriesSortOptions,
                selectedSort = seriesSort,
                onSortSelect = onSeriesSortChange,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
              LibraryResultCount(
                shown = filteredSeries.size,
                total = totalSeriesCount,
              )
            }
          }
          items(filteredSeries, key = { "grid_series_${it.id}" }) { series ->
            SeriesPosterCard(
              series = series,
              onClick = { onSeriesClick(series) },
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
            Column {
              LibraryFilterBar(
                options = SeriesWatchFilter.entries,
                selected = seriesFilter,
                labelOf = { it.label },
                onSelect = onSeriesFilterChange,
                sorts = seriesSortOptions,
                selectedSort = seriesSort,
                onSortSelect = onSeriesSortChange,
                modifier = Modifier.padding(horizontal = 4.dp),
              )
              LibraryResultCount(
                shown = filteredSeries.size,
                total = totalSeriesCount,
              )
            }
          }
          items(filteredSeries, key = { "list_series_${it.id}" }) { series ->
            SeriesListRow(
              series = series,
              onClick = { onSeriesClick(series) },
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
private fun SeriesDetailPane(
  selectedSeriesId: String?,
  seriesList: List<LocalSeries>,
  onClearSelection: () -> Unit,
) {
  val selected = seriesList.find { it.id == selectedSeriesId }
  Box(modifier = Modifier.fillMaxSize()) {
    if (selected == null) {
      EmptyState(
        icon = Icons.Filled.Tv,
        title = "Select a TV show",
        message = "Pick a show to see seasons, episodes and actions here",
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      key(selected.id) {
        CompositionLocalProvider(LocalDetailPaneBack provides onClearSelection) {
          SeriesDetailScreen(selected.id).Content()
        }
      }
    }
  }
}
