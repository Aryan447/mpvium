package app.aryan447.mpvium.ui.streaming.titles

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.FoldersPreferences
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.preferences.StreamingPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.components.ExpressiveChoiceRow
import app.aryan447.mpvium.presentation.components.pullrefresh.PullRefreshBox
import app.aryan447.mpvium.repository.intro.IntroSkipRepository
import app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight
import app.aryan447.mpvium.ui.browser.components.BrowserTopBar
import app.aryan447.mpvium.ui.browser.components.MediaLayoutMenuItem
import app.aryan447.mpvium.ui.browser.components.SettingsOverflowMenu
import app.aryan447.mpvium.ui.browser.dialogs.AddToPlaylistDialog
import app.aryan447.mpvium.ui.browser.dialogs.DeleteConfirmationDialog
import app.aryan447.mpvium.ui.browser.dialogs.MarkAsDialog
import app.aryan447.mpvium.ui.browser.selection.rememberSelectionManager
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.mediainfo.MediaInfoActivity
import app.aryan447.mpvium.ui.player.PlayerActivity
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
import app.aryan447.mpvium.ui.streaming.components.SeriesListRow
import app.aryan447.mpvium.ui.streaming.components.SeriesPosterCard
import app.aryan447.mpvium.ui.streaming.components.SortOption
import app.aryan447.mpvium.ui.streaming.components.TitleWatchFilterButton
import app.aryan447.mpvium.ui.streaming.movies.MovieDetailScreen
import app.aryan447.mpvium.ui.streaming.series.CustomSeriesBuilderScreen
import app.aryan447.mpvium.ui.streaming.series.SeriesDetailScreen
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.glassSearchBarColors
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalDetailPaneBack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.media.VideoWatchStatusOps
import app.aryan447.mpvium.utils.permission.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data class TitlesScreen(
  val initialTypeFilter: TitlesTypeFilter? = null,
) : Screen {

  companion object {
    private val _pendingFilter = MutableStateFlow<TitlesTypeFilter?>(null)
    val pendingFilterFlow = _pendingFilter.asStateFlow()

    /**
     * Request preselection of a specific type filter (e.g. Movies from launcher shortcut 2).
     */
    fun preselectFilter(filter: TitlesTypeFilter) {
      _pendingFilter.value = filter
    }
  }

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val streamingPreferences = koinInject<StreamingPreferences>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()
    val introSkipRepository = koinInject<IntroSkipRepository>()
    val foldersPreferences = koinInject<FoldersPreferences>()
    val browserPreferences = koinInject<BrowserPreferences>()
    val titlesViewModel: TitlesViewModel = viewModel(
      factory = TitlesViewModel.factory(context.applicationContext as android.app.Application),
    )
    val titlesUiState by titlesViewModel.uiState.collectAsState()
    val seriesList = titlesUiState.seriesList
    val movieList = titlesUiState.movieList
    val isLoading = titlesUiState.isLoading

    val layoutTitles by browserPreferences.layoutTitles.collectAsState()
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

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    val deleteDialogOpen = rememberSaveable { mutableStateOf(false) }
    val addToPlaylistDialogOpen = rememberSaveable { mutableStateOf(false) }
    val markAsDialogOpen = rememberSaveable { mutableStateOf(false) }
    val isRefreshing = remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    var lastLayoutMode by remember { mutableStateOf(layoutTitles) }
    LaunchedEffect(layoutTitles) {
      if (lastLayoutMode != layoutTitles) {
        if (layoutTitles == MediaLayoutMode.GRID) {
          gridState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        } else {
          listState.scrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
        lastLayoutMode = layoutTitles
      }
    }

    // Persisted type filter (All | TV Shows | Movies)
    val activeTypeFilter by streamingPreferences.titlesTypeFilter.collectAsState()

    // Handle initialTypeFilter if provided (e.g., from constructor parameter)
    LaunchedEffect(initialTypeFilter) {
      if (initialTypeFilter != null) {
        streamingPreferences.titlesTypeFilter.set(initialTypeFilter)
      }
    }

    // External preselect requests (e.g. launcher shortcut requestTab(2))
    LaunchedEffect(Unit) {
      pendingFilterFlow.collect { pending ->
        if (pending != null) {
          streamingPreferences.titlesTypeFilter.set(pending)
          _pendingFilter.value = null
        }
      }
    }

    var selectedItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedItemType by rememberSaveable { mutableStateOf<String?>(null) }
    val twoPane = !isTv && configuration.screenWidthDp >= 840 && backstack.size == 1

    val isGrid = layoutTitles == MediaLayoutMode.GRID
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

    LaunchedEffect(isTv) {
      titlesViewModel.ensureLoaded(isTv = isTv)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isTv) {
      var resumedOnce = false
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          if (resumedOnce) {
            titlesViewModel.refresh(isTv = isTv, force = false)
          } else {
            resumedOnce = true
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var watchFilterOrdinal by rememberSaveable { mutableIntStateOf(0) }
    val watchFilter = TitleWatchFilter.entries[watchFilterOrdinal.coerceIn(TitleWatchFilter.entries.indices)]
    val durationFilter by streamingPreferences.movieDurationFilter.collectAsState()

    val hasActiveFilter = activeTypeFilter != TitlesTypeFilter.ALL ||
      watchFilter != TitleWatchFilter.ALL ||
      durationFilter != MovieDurationFilter.ALL
    val titlesSort by streamingPreferences.titlesSort.collectAsState()
    val titlesSortOptions = remember {
      TitlesSort.entries.map { SortOption(it, it.label) }
    }

    val allTitleItems = remember(seriesList, movieList) {
      val items = ArrayList<TitleItem>(seriesList.size + movieList.size)
      seriesList.forEach { items.add(TitleItem.Show(it)) }
      movieList.forEach { items.add(TitleItem.Movie(it)) }
      items
    }

    val filteredTitles = remember(
      allTitleItems,
      searchQuery,
      activeTypeFilter,
      watchFilter,
      durationFilter,
      titlesSort,
    ) {
      var result: List<TitleItem> = when (activeTypeFilter) {
        TitlesTypeFilter.ALL -> allTitleItems
        TitlesTypeFilter.SHOWS -> allTitleItems.filterIsInstance<TitleItem.Show>()
        TitlesTypeFilter.MOVIES -> allTitleItems.filterIsInstance<TitleItem.Movie>()
      }

      if (searchQuery.isNotBlank()) {
        val query = searchQuery.lowercase()
        result = result.filter { it.title.lowercase().contains(query) }
      }

      if (watchFilter != TitleWatchFilter.ALL) {
        result = result.filter { watchFilter.matches(it) }
      }

      if (durationFilter != MovieDurationFilter.ALL) {
        result = result.filter { durationFilter.matches(it) }
      }

      result.sortedByTitlesSort(titlesSort)
    }

    val totalCount = remember(activeTypeFilter, seriesList, movieList) {
      when (activeTypeFilter) {
        TitlesTypeFilter.ALL -> seriesList.size + movieList.size
        TitlesTypeFilter.SHOWS -> seriesList.size
        TitlesTypeFilter.MOVIES -> movieList.size
      }
    }

    val selectionManager = rememberSelectionManager(
      items = filteredTitles,
      getId = { it.id },
      onDeleteItems = { items, _ ->
        val videos = items.flatMap { it.videos }
        if (videos.isEmpty()) {
          0 to 0
        } else {
          val (deleted, failed) = PermissionUtils.StorageOps.deleteVideos(context, videos)
          if (deleted > 0) {
            val deletedMovieIds = mutableSetOf<Long>()
            val deletedSeriesIds = mutableSetOf<String>()
            items.forEach { item ->
              when (item) {
                is TitleItem.Movie -> {
                  deletedMovieIds.add(item.movie.video.id)
                  runCatching { metadataRepository.clearMovieMetadata(item.movie.title) }
                  runCatching {
                    introSkipRepository.evictAll(listOf(item.movie.video.displayName, item.movie.title))
                  }
                }
                is TitleItem.Show -> {
                  deletedSeriesIds.add(item.series.id)
                  runCatching { metadataRepository.clearSeriesMetadata(item.series.id) }
                  runCatching {
                    introSkipRepository.evictAll(item.videos.map { it.displayName } + item.series.title)
                  }
                }
              }
            }
            if (failed == 0) {
              titlesViewModel.removeItems(deletedMovieIds, deletedSeriesIds)
              if (selectedItemType == "movie" && selectedItemId?.toLongOrNull() in deletedMovieIds) {
                selectedItemId = null
                selectedItemType = null
              } else if (selectedItemType == "series" && selectedItemId in deletedSeriesIds) {
                selectedItemId = null
                selectedItemType = null
              }
            } else {
              titlesViewModel.refresh(isTv = isTv, force = true)
            }
          }
          deleted to failed
        }
      },
    )

    BackHandler(enabled = selectionManager.isInSelectionMode) {
      selectionManager.clear()
    }
    BackHandler(enabled = !selectionManager.isInSelectionMode && isSearching) {
      isSearching = false
      searchQuery = ""
    }
    BackHandler(enabled = !selectionManager.isInSelectionMode && !isSearching && twoPane && selectedItemId != null) {
      selectedItemId = null
      selectedItemType = null
    }
    BackHandler(
      enabled = !selectionManager.isInSelectionMode &&
        !isSearching &&
        !(twoPane && selectedItemId != null) &&
        hasActiveFilter,
    ) {
      if (watchFilter != TitleWatchFilter.ALL || durationFilter != MovieDurationFilter.ALL) {
        watchFilterOrdinal = TitleWatchFilter.ALL.ordinal
        streamingPreferences.movieDurationFilter.set(MovieDurationFilter.ALL)
      } else {
        streamingPreferences.titlesTypeFilter.set(TitlesTypeFilter.ALL)
      }
    }

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        val isGlass = LocalGlass.current
        val glassBackdrop = rememberGlassBackdrop()
        val glassStyle = glassSurfaceStyle(isDark = isSystemInDarkTheme(), kind = GlassKind.Bar)
        ListPaneTopBar(twoPane = twoPane) {
          if (selectionManager.isInSelectionMode) {
            val selectedItems = selectionManager.getSelectedItems()
            val selectedVideos = selectedItems.flatMap { it.videos }
            val singleMovie = (selectedItems.singleOrNull() as? TitleItem.Movie)?.movie
            BrowserTopBar(
              title = stringResource(R.string.tab_titles),
              isInSelectionMode = true,
              selectedCount = selectionManager.selectedCount,
              totalCount = filteredTitles.size,
              onCancelSelection = { selectionManager.clear() },
              isSingleSelection = singleMovie != null,
              onPlayClick = if (selectedVideos.isNotEmpty()) {
                {
                  if (selectedVideos.size == 1) {
                    MediaUtils.playFile(selectedVideos.first(), context)
                  } else {
                    val intent = Intent(Intent.ACTION_VIEW, selectedVideos.first().uri).apply {
                      setClass(context, PlayerActivity::class.java)
                      putExtra("internal_launch", true)
                      putParcelableArrayListExtra("playlist", ArrayList(selectedVideos.map { it.uri }))
                      putExtra("playlist_index", 0)
                      putExtra("launch_source", "playlist")
                    }
                    context.startActivity(intent)
                  }
                  selectionManager.clear()
                }
              } else {
                null
              },
              onAddToPlaylistClick = if (selectedVideos.isNotEmpty()) {
                { addToPlaylistDialogOpen.value = true }
              } else {
                null
              },
              onMarkAsClick = if (selectedVideos.isNotEmpty()) {
                { markAsDialogOpen.value = true }
              } else {
                null
              },
              onInfoClick = if (singleMovie != null) {
                {
                  val intent = Intent(context, MediaInfoActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = singleMovie.video.uri
                  }
                  context.startActivity(intent)
                  selectionManager.clear()
                }
              } else {
                null
              },
              onShareClick = if (selectedVideos.isNotEmpty()) {
                { MediaUtils.shareVideos(context, selectedVideos) }
              } else {
                null
              },
              onDeleteClick = { deleteDialogOpen.value = true },
              onSelectAll = { selectionManager.selectAll() },
              onInvertSelection = { selectionManager.invertSelection() },
              onDeselectAll = { selectionManager.clear() },
            )
          } else if (isSearching) {
            SearchBar(
              inputField = {
                SearchBarDefaults.InputField(
                  query = searchQuery,
                  onQueryChange = { searchQuery = it },
                  onSearch = {},
                  expanded = false,
                  onExpandedChange = {},
                  placeholder = { Text(stringResource(R.string.titles_search_placeholder)) },
                  leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search)) },
                  trailingIcon = {
                    IconButton(onClick = {
                      isSearching = false
                      searchQuery = ""
                    }) {
                      Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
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
                  text = stringResource(R.string.tab_titles),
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                  }
                }
              },
              actions = {
                IconButton(onClick = { isSearching = true }) {
                  Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search))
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
                    mode = layoutTitles,
                    onModeChange = { browserPreferences.layoutTitles.set(it) },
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
            TitlesGridContent(
              innerPadding = innerPadding,
              isLoading = isLoading,
              filteredTitles = filteredTitles,
              searchQuery = searchQuery,
              onClearSearch = { searchQuery = "" },
              columns = columns,
              gridState = gridState,
              listState = listState,
              layoutMode = layoutTitles,
              navigationBarHeight = navigationBarHeight,
              isRefreshing = isRefreshing,
              onRefresh = { titlesViewModel.refresh(isTv = isTv, force = true) },
              refreshEnabled = atTop && !isLoading && !selectionManager.isInSelectionMode,
              typeFilter = activeTypeFilter,
              onTypeFilterChange = { streamingPreferences.titlesTypeFilter.set(it) },
              watchFilter = watchFilter,
              onWatchFilterChange = { watchFilterOrdinal = it.ordinal },
              durationFilter = durationFilter,
              onDurationFilterChange = { streamingPreferences.movieDurationFilter.set(it) },
              titlesSort = titlesSort,
              titlesSortOptions = titlesSortOptions,
              onTitlesSortChange = { streamingPreferences.titlesSort.set(it) },
              totalTitlesCount = totalCount,
              libraryTotalTitlesCount = allTitleItems.size,
              libraryFiltered = libraryFiltered,
              onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
              isItemSelected = { selectionManager.isSelected(it) },
              onItemClick = { item ->
                if (selectionManager.isInSelectionMode) {
                  selectionManager.toggle(item)
                } else {
                  when (item) {
                    is TitleItem.Show -> {
                      selectedItemId = item.series.id
                      selectedItemType = "series"
                    }
                    is TitleItem.Movie -> {
                      selectedItemId = item.movie.video.id.toString()
                      selectedItemType = "movie"
                    }
                  }
                }
              },
              onItemLongClick = { selectionManager.toggle(it) },
              onCreateSeries = { backstack.add(CustomSeriesBuilderScreen()) },
            )
          }
          VerticalDivider(modifier = Modifier.fillMaxHeight())
          Box(
            modifier = Modifier
              .weight(DETAIL_PANE_WEIGHT)
              .fillMaxHeight(),
          ) {
            TitlesDetailPane(
              selectedItemId = selectedItemId,
              selectedItemType = selectedItemType,
              seriesList = seriesList,
              movieList = movieList,
              onClearSelection = {
                selectedItemId = null
                selectedItemType = null
              },
            )
          }
        }
      } else {
        TitlesGridContent(
          innerPadding = innerPadding,
          isLoading = isLoading,
          filteredTitles = filteredTitles,
          searchQuery = searchQuery,
          onClearSearch = { searchQuery = "" },
          columns = columns,
          gridState = gridState,
          listState = listState,
          layoutMode = layoutTitles,
          navigationBarHeight = navigationBarHeight,
          isRefreshing = isRefreshing,
          onRefresh = { titlesViewModel.refresh(isTv = isTv, force = true) },
          refreshEnabled = atTop && !isLoading && !selectionManager.isInSelectionMode,
          typeFilter = activeTypeFilter,
          onTypeFilterChange = { streamingPreferences.titlesTypeFilter.set(it) },
          watchFilter = watchFilter,
          onWatchFilterChange = { watchFilterOrdinal = it.ordinal },
          durationFilter = durationFilter,
          onDurationFilterChange = { streamingPreferences.movieDurationFilter.set(it) },
          titlesSort = titlesSort,
          titlesSortOptions = titlesSortOptions,
          onTitlesSortChange = { streamingPreferences.titlesSort.set(it) },
          totalTitlesCount = totalCount,
          libraryTotalTitlesCount = allTitleItems.size,
          libraryFiltered = libraryFiltered,
          onManageLibrarySources = { backstack.add(FoldersPreferencesScreen) },
          isItemSelected = { selectionManager.isSelected(it) },
          onItemClick = { item ->
            if (selectionManager.isInSelectionMode) {
              selectionManager.toggle(item)
            } else {
              when (item) {
                is TitleItem.Show -> backstack.add(SeriesDetailScreen(item.series.id, item.series.posterUrl))
                is TitleItem.Movie -> backstack.add(MovieDetailScreen(item.movie.video.id, item.movie.title, item.movie.posterUrl))
              }
            }
          },
          onItemLongClick = { selectionManager.toggle(it) },
          onCreateSeries = { backstack.add(CustomSeriesBuilderScreen()) },
        )
      }
    }

    val selectedItemsForDialogs = selectionManager.getSelectedItems()
    val selectedVideosForDialogs = selectedItemsForDialogs.flatMap { it.videos }

    DeleteConfirmationDialog(
      isOpen = deleteDialogOpen.value,
      onDismiss = { deleteDialogOpen.value = false },
      onConfirm = { selectionManager.deleteSelected() },
      itemType = when {
        selectedItemsForDialogs.all { it is TitleItem.Movie } -> "movie"
        selectedItemsForDialogs.all { it is TitleItem.Show } -> "show"
        else -> "title"
      },
      itemCount = selectedItemsForDialogs.size,
      itemNames = selectedItemsForDialogs.map { item ->
        when (item) {
          is TitleItem.Movie -> item.title
          is TitleItem.Show -> "${item.title} (${item.series.totalEpisodes} ep)"
        }
      },
    )

    AddToPlaylistDialog(
      isOpen = addToPlaylistDialogOpen.value,
      videos = selectedVideosForDialogs,
      onDismiss = { addToPlaylistDialogOpen.value = false },
      onSuccess = { selectionManager.clear() },
    )

    MarkAsDialog(
      isOpen = markAsDialogOpen.value,
      selectedCount = selectionManager.selectedCount,
      onDismiss = { markAsDialogOpen.value = false },
      onSelect = { status ->
        markAsDialogOpen.value = false
        if (selectedVideosForDialogs.isNotEmpty()) {
          coroutineScope.launch(Dispatchers.IO) {
            val applied = VideoWatchStatusOps.markVideos(selectedVideosForDialogs, status)
            withContext(Dispatchers.Main) {
              Toast.makeText(
                context,
                context.getString(
                  if (applied > 0) R.string.mark_as_updated else R.string.mark_as_failed,
                ),
                Toast.LENGTH_SHORT,
              ).show()
              selectionManager.clear()
            }
          }
        }
      },
    )
  }
}

@Composable
private fun TitlesDetailPane(
  selectedItemId: String?,
  selectedItemType: String?,
  seriesList: List<LocalSeries>,
  movieList: List<LocalMovie>,
  onClearSelection: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    when {
      selectedItemType == "series" -> {
        val series = seriesList.find { it.id == selectedItemId }
        if (series == null) {
          TitlesDetailEmptyState()
        } else {
          key(series.id) {
            CompositionLocalProvider(LocalDetailPaneBack provides onClearSelection) {
              SeriesDetailScreen(series.id).Content()
            }
          }
        }
      }
      selectedItemType == "movie" -> {
        val movieId = selectedItemId?.toLongOrNull()
        val movie = movieList.find { it.video.id == movieId }
        if (movie == null) {
          TitlesDetailEmptyState()
        } else {
          key(movie.video.id) {
            CompositionLocalProvider(LocalDetailPaneBack provides onClearSelection) {
              MovieDetailScreen(movie.video.id, movie.title).Content()
            }
          }
        }
      }
      else -> {
        TitlesDetailEmptyState()
      }
    }
  }
}

@Composable
private fun TitlesDetailEmptyState() {
  EmptyState(
    icon = Icons.Filled.Movie,
    title = stringResource(R.string.titles_pane_select_title),
    message = stringResource(R.string.titles_pane_select_message),
    modifier = Modifier.fillMaxSize(),
  )
}

@Composable
private fun TitlesGridContent(
  innerPadding: PaddingValues,
  isLoading: Boolean,
  filteredTitles: List<TitleItem>,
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
  typeFilter: TitlesTypeFilter,
  onTypeFilterChange: (TitlesTypeFilter) -> Unit,
  watchFilter: TitleWatchFilter,
  onWatchFilterChange: (TitleWatchFilter) -> Unit,
  durationFilter: MovieDurationFilter,
  onDurationFilterChange: (MovieDurationFilter) -> Unit,
  titlesSort: TitlesSort,
  titlesSortOptions: List<SortOption<TitlesSort>>,
  onTitlesSortChange: (TitlesSort) -> Unit,
  totalTitlesCount: Int,
  libraryTotalTitlesCount: Int,
  libraryFiltered: Boolean,
  onManageLibrarySources: () -> Unit,
  isItemSelected: (TitleItem) -> Boolean,
  onItemClick: (TitleItem) -> Unit,
  onItemLongClick: (TitleItem) -> Unit,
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
  } else if (filteredTitles.isEmpty()) {
    val filteringByType = typeFilter != TitlesTypeFilter.ALL
    val filteringByWatchState = watchFilter != TitleWatchFilter.ALL
    val filteringByDuration = durationFilter != MovieDurationFilter.ALL
    val hasFilter = filteringByType || filteringByWatchState || filteringByDuration
    val showFilterControls = libraryTotalTitlesCount > 0 || hasFilter || searchQuery.isNotBlank()

    val emptyIcon = when (typeFilter) {
      TitlesTypeFilter.SHOWS -> Icons.Filled.Tv
      TitlesTypeFilter.MOVIES, TitlesTypeFilter.ALL -> Icons.Filled.Movie
    }

    val emptyTitle = when {
      searchQuery.isNotBlank() -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> stringResource(R.string.titles_empty_search_no_shows_title)
        TitlesTypeFilter.MOVIES -> stringResource(R.string.titles_empty_search_no_movies_title)
        TitlesTypeFilter.ALL -> stringResource(R.string.titles_empty_search_no_titles_title)
      }
      filteringByWatchState || filteringByDuration -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> {
          val watchLabel = if (watchFilter == TitleWatchFilter.WATCHED) "finished" else watchFilter.label.lowercase()
          "No $watchLabel TV shows"
        }
        TitlesTypeFilter.MOVIES -> stringResource(R.string.titles_empty_filter_no_movies)
        TitlesTypeFilter.ALL -> stringResource(R.string.titles_empty_filter_no_titles)
      }
      else -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> stringResource(R.string.titles_empty_no_shows_title)
        TitlesTypeFilter.MOVIES -> stringResource(R.string.titles_empty_no_movies_title)
        TitlesTypeFilter.ALL -> stringResource(R.string.titles_empty_no_titles_title)
      }
    }

    val emptyMessage = when {
      searchQuery.isNotBlank() -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> stringResource(R.string.titles_empty_search_no_shows_message, searchQuery)
        TitlesTypeFilter.MOVIES -> stringResource(R.string.titles_empty_search_no_movies_message, searchQuery)
        TitlesTypeFilter.ALL -> stringResource(R.string.titles_empty_search_no_titles_message, searchQuery)
      }
      filteringByWatchState || filteringByDuration -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> stringResource(R.string.titles_empty_filter_watch_state_message)
        else -> stringResource(R.string.titles_empty_filter_message)
      }
      libraryFiltered -> stringResource(R.string.library_sources_banner_message)
      typeFilter == TitlesTypeFilter.SHOWS -> stringResource(R.string.custom_series_empty_shows_help)
      else -> when (typeFilter) {
        TitlesTypeFilter.SHOWS -> stringResource(R.string.custom_series_empty_shows_help)
        TitlesTypeFilter.MOVIES -> stringResource(R.string.titles_empty_no_movies_message)
        TitlesTypeFilter.ALL -> stringResource(R.string.titles_empty_no_titles_message)
      }
    }

    val actionLabel = when {
      searchQuery.isNotBlank() -> stringResource(R.string.clear_search)
      hasFilter -> stringResource(R.string.titles_empty_action_show_all)
      libraryFiltered -> stringResource(R.string.library_sources_empty_action)
      else -> stringResource(R.string.create_series)
    }

    val onAction = when {
      searchQuery.isNotBlank() -> onClearSearch
      hasFilter -> ({
        onTypeFilterChange(TitlesTypeFilter.ALL)
        onWatchFilterChange(TitleWatchFilter.ALL)
        onDurationFilterChange(MovieDurationFilter.ALL)
      })
      libraryFiltered -> onManageLibrarySources
      else -> onCreateSeries
    }

    val secondaryActionLabel = if (hasFilter && typeFilter == TitlesTypeFilter.SHOWS) {
      stringResource(R.string.create_series)
    } else {
      null
    }

    val secondaryOnAction = if (hasFilter && typeFilter == TitlesTypeFilter.SHOWS) {
      onCreateSeries
    } else {
      null
    }

    PullRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      enabled = refreshEnabled,
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (showFilterControls) {
        Column(modifier = Modifier.fillMaxSize()) {
          TitlesFilterControls(
            typeFilter = typeFilter,
            onTypeFilterChange = onTypeFilterChange,
            watchFilter = watchFilter,
            onWatchFilterChange = onWatchFilterChange,
            durationFilter = durationFilter,
            onDurationFilterChange = onDurationFilterChange,
            titlesSort = titlesSort,
            titlesSortOptions = titlesSortOptions,
            onTitlesSortChange = onTitlesSortChange,
            shownCount = filteredTitles.size,
            totalCount = totalTitlesCount,
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
          )
          EmptyState(
            icon = emptyIcon,
            title = emptyTitle,
            message = emptyMessage,
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f),
            actionLabel = actionLabel,
            onAction = onAction,
            secondaryActionLabel = secondaryActionLabel,
            onSecondaryAction = secondaryOnAction,
          )
        }
      } else {
        EmptyState(
          icon = emptyIcon,
          title = emptyTitle,
          message = emptyMessage,
          modifier = Modifier.fillMaxSize(),
          actionLabel = actionLabel,
          onAction = onAction,
          secondaryActionLabel = secondaryActionLabel,
          onSecondaryAction = secondaryOnAction,
        )
      }
    }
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
            TitlesFilterControls(
              typeFilter = typeFilter,
              onTypeFilterChange = onTypeFilterChange,
              watchFilter = watchFilter,
              onWatchFilterChange = onWatchFilterChange,
              durationFilter = durationFilter,
              onDurationFilterChange = onDurationFilterChange,
              titlesSort = titlesSort,
              titlesSortOptions = titlesSortOptions,
              onTitlesSortChange = onTitlesSortChange,
              shownCount = filteredTitles.size,
              totalCount = totalTitlesCount,
            )
          }
          items(filteredTitles, key = { it.id }) { item ->
            val selected = isItemSelected(item)
            when (item) {
              is TitleItem.Show -> SeriesPosterCard(
                series = item.series,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                showRating = showPosterRatings,
                enableSharedTransition = true,
                isSelected = selected,
              )
              is TitleItem.Movie -> MoviePosterCard(
                movie = item.movie,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                showRating = showPosterRatings,
                enableSharedTransition = true,
                isSelected = selected,
              )
            }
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
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            TitlesFilterControls(
              typeFilter = typeFilter,
              onTypeFilterChange = onTypeFilterChange,
              watchFilter = watchFilter,
              onWatchFilterChange = onWatchFilterChange,
              durationFilter = durationFilter,
              onDurationFilterChange = onDurationFilterChange,
              titlesSort = titlesSort,
              titlesSortOptions = titlesSortOptions,
              onTitlesSortChange = onTitlesSortChange,
              shownCount = filteredTitles.size,
              totalCount = totalTitlesCount,
            )
          }
          items(filteredTitles, key = { it.id }) { item ->
            val selected = isItemSelected(item)
            when (item) {
              is TitleItem.Show -> SeriesListRow(
                series = item.series,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                showRating = showPosterRatings,
                isSelected = selected,
              )
              is TitleItem.Movie -> MovieListRow(
                movie = item.movie,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
                showRating = showPosterRatings,
                isSelected = selected,
              )
            }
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
private fun TitlesFilterControls(
  typeFilter: TitlesTypeFilter,
  onTypeFilterChange: (TitlesTypeFilter) -> Unit,
  watchFilter: TitleWatchFilter,
  onWatchFilterChange: (TitleWatchFilter) -> Unit,
  durationFilter: MovieDurationFilter,
  onDurationFilterChange: (MovieDurationFilter) -> Unit,
  titlesSort: TitlesSort,
  titlesSortOptions: List<SortOption<TitlesSort>>,
  onTitlesSortChange: (TitlesSort) -> Unit,
  shownCount: Int,
  totalCount: Int,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Single row: All | Shows | Movies chips, followed by Watch filter button, Duration filter button, and Sort button
    LibraryFilterBar(
      options = TitlesTypeFilter.entries,
      selected = typeFilter,
      labelOf = { it.label },
      onSelect = onTypeFilterChange,
      sorts = titlesSortOptions,
      selectedSort = titlesSort,
      onSortSelect = onTitlesSortChange,
      modifier = Modifier.padding(horizontal = 4.dp),
      actions = {
        TitleWatchFilterButton(
          selected = watchFilter,
          typeFilter = typeFilter,
          onSelect = onWatchFilterChange,
        )
        MovieDurationFilterButton(
          selected = durationFilter,
          onSelect = onDurationFilterChange,
        )
      },
    )

    // Result count
    LibraryResultCount(
      shown = shownCount,
      total = totalCount,
      filterType = typeFilter,
    )
  }
}
