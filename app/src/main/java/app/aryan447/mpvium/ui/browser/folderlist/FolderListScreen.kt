package app.aryan447.mpvium.ui.browser.folderlist

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFrostColor
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor
import app.aryan447.mpvium.ui.theme.glassSearchBarColors
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import android.util.Log
import app.aryan447.mpvium.domain.browser.FileSystemItem
import app.aryan447.mpvium.domain.media.model.VideoFolder
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.AdvancedPreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.FolderSortType
import app.aryan447.mpvium.preferences.FolderViewMode
import app.aryan447.mpvium.preferences.FoldersPreferences
import app.aryan447.mpvium.preferences.GesturePreferences
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.preferences.SortOrder
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.components.pullrefresh.PullRefreshBox
import app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight
import app.aryan447.mpvium.ui.browser.cards.FolderCard
import app.aryan447.mpvium.ui.browser.cards.VideoCard
import app.aryan447.mpvium.ui.browser.components.BrowserTopBar
import app.aryan447.mpvium.ui.browser.dialogs.DeleteConfirmationDialog
import app.aryan447.mpvium.ui.browser.dialogs.GridColumnSelector
import app.aryan447.mpvium.ui.browser.dialogs.SortDialog
import app.aryan447.mpvium.ui.browser.dialogs.ViewModeSelector
import app.aryan447.mpvium.ui.browser.dialogs.VisibilityToggle
import app.aryan447.mpvium.ui.browser.filesystem.FileSystemDirectoryScreen
import app.aryan447.mpvium.ui.browser.filesystem.FileSystemBrowserRootScreen
import app.aryan447.mpvium.ui.browser.selection.rememberSelectionManager
import app.aryan447.mpvium.ui.browser.sheets.PlayLinkSheet
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.browser.states.LoadingState
import app.aryan447.mpvium.ui.browser.states.PermissionDeniedState
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.utils.history.RecentlyPlayedOps
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.permission.PermissionUtils
import app.aryan447.mpvium.utils.sort.SortUtils
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.LazyVerticalGridScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.compose.koinInject
import java.io.File

@Serializable
object FolderListScreen : Screen {
  @OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val browserPreferences = koinInject<BrowserPreferences>()
    val folderViewMode by browserPreferences.folderViewMode.collectAsState()

    when (folderViewMode) {
      FolderViewMode.FileManager -> FileSystemBrowserRootScreen.Content()
      FolderViewMode.AlbumView -> MediaStoreFolderListContent()
    }
  }

  @OptIn(ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  private fun MediaStoreFolderListContent() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    // ViewModels and preferences
    val viewModel: FolderListViewModel = viewModel(
      factory = FolderListViewModel.factory(context.applicationContext as android.app.Application)
    )
    val browserPreferences = koinInject<BrowserPreferences>()
    val gesturePreferences = koinInject<GesturePreferences>()
    val foldersPreferences = koinInject<FoldersPreferences>()
    val advancedPreferences = koinInject<AdvancedPreferences>()

    // State collection
    val videoFolders by viewModel.videoFolders.collectAsState()
    val foldersWithNewCount by viewModel.foldersWithNewCount.collectAsState()
    val recentlyPlayedFilePath by viewModel.recentlyPlayedFilePath.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val scanStatus by viewModel.scanStatus.collectAsState()
    val hasCompletedInitialLoad by viewModel.hasCompletedInitialLoad.collectAsState()
    val foldersWereDeleted by viewModel.foldersWereDeleted.collectAsState()

    // Preferences
    val mediaLayoutMode by browserPreferences.layoutFolders.collectAsState()
    val folderGridColumnsPortrait by browserPreferences.folderGridColumnsPortrait.collectAsState()
  val folderGridColumnsLandscape by browserPreferences.folderGridColumnsLandscape.collectAsState()
  val configuration = androidx.compose.ui.platform.LocalConfiguration.current
  val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
  val folderGridColumns = if (isLandscape) folderGridColumnsLandscape else folderGridColumnsPortrait
    val showSubtitleIndicator by browserPreferences.showSubtitleIndicator.collectAsState()
    val folderSortType by browserPreferences.folderSortType.collectAsState()
    val folderSortOrder by browserPreferences.folderSortOrder.collectAsState()
    val tapThumbnailToSelect by gesturePreferences.tapThumbnailToSelect.collectAsState()
    val enableRecentlyPlayed by advancedPreferences.enableRecentlyPlayed.collectAsState()
    val isPermissionDenied by app.aryan447.mpvium.ui.browser.MainScreen.isPermissionDeniedFlow.collectAsState()

    // UI state - use standalone states to avoid scroll issues with predictive back gesture
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    var lastLayoutMode by remember { mutableStateOf(mediaLayoutMode) }
    LaunchedEffect(mediaLayoutMode) {
      if (lastLayoutMode != mediaLayoutMode) {
        if (mediaLayoutMode == MediaLayoutMode.GRID) {
          gridState.scrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
        } else {
          listState.scrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
        lastLayoutMode = mediaLayoutMode
      }
    }

    // Top bar turns glassy (like the bottom pill bar) once content scrolls
    val topBarScrolled by remember(mediaLayoutMode, listState, gridState) {
      derivedStateOf {
        if (mediaLayoutMode == MediaLayoutMode.GRID) {
          gridState.firstVisibleItemIndex != 0 || gridState.firstVisibleItemScrollOffset != 0
        } else {
          listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0
        }
      }
    }
    val navigationBarHeight = LocalNavigationBarHeight.current
    val isRefreshing = remember { mutableStateOf(false) }
    val sortDialogOpen = rememberSaveable { mutableStateOf(false) }
    val deleteDialogOpen = rememberSaveable { mutableStateOf(false) }
    var pendingDeleteFolder by remember { mutableStateOf<VideoFolder?>(null) }
    val showLinkDialog = remember { mutableStateOf(false) }
    var colorPickerFolder by remember { mutableStateOf<VideoFolder?>(null) }

    // Search state
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<FileSystemItem>>(emptyList()) }
    var isSearchLoading by remember { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    // Search logic
    LaunchedEffect(searchQuery, isSearching) {
      if (isSearching && searchQuery.isNotBlank()) {
        isSearchLoading = true
        try {
          val results = searchFoldersAndVideos(context, searchQuery)
          searchResults = filterSearchResults(results, foldersPreferences)
        } catch (e: Exception) {
          Log.e("FolderListScreen", "Error during search", e)
          searchResults = emptyList()
        } finally {
          isSearchLoading = false
        }
      } else {
        searchResults = emptyList()
        isSearchLoading = false
      }
    }

    // FAB state
    val isFabVisible = remember { mutableStateOf(true) }
    val isFabExpanded = remember { mutableStateOf(false) }

    // File picker
    val filePicker = rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      uri?.let {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            it,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        MediaUtils.playFile(it.toString(), context, "open_file")
      }
    }

    // Sorting and filtering
    val sortedFolders = remember(videoFolders, folderSortType, folderSortOrder) {
      SortUtils.sortFolders(videoFolders, folderSortType, folderSortOrder)
    }

    val filteredFolders = sortedFolders

    val playFolders: (List<VideoFolder>) -> Unit = { selectedFolders ->
      coroutineScope.launch {
        val selectedIds = selectedFolders.map { it.bucketId }.toSet()
        val allVideos = app.aryan447.mpvium.repository.MediaFileRepository
          .getVideosForBuckets(context, selectedIds)
        if (allVideos.isNotEmpty()) {
          if (allVideos.size == 1) {
            MediaUtils.playFile(allVideos.first(), context)
          } else {
            val intent = Intent(Intent.ACTION_VIEW, allVideos.first().uri)
            intent.setClass(context, app.aryan447.mpvium.ui.player.PlayerActivity::class.java)
            intent.putExtra("internal_launch", true)
            intent.putParcelableArrayListExtra("playlist", ArrayList(allVideos.map { it.uri }))
            intent.putExtra("playlist_index", 0)
            intent.putExtra("launch_source", "playlist")
            context.startActivity(intent)
          }
        }
      }
    }

    val shareFolders: (List<VideoFolder>) -> Unit = { selectedFolders ->
      coroutineScope.launch {
        val selectedIds = selectedFolders.map { it.bucketId }.toSet()
        val allVideos = app.aryan447.mpvium.repository.MediaFileRepository
          .getVideosForBuckets(context, selectedIds)
        if (allVideos.isNotEmpty()) {
          MediaUtils.shareVideos(context, allVideos)
        }
      }
    }

    val blacklistFolders: (List<VideoFolder>) -> Unit = { selectedFolders ->
      coroutineScope.launch {
        val blacklistedFolders = foldersPreferences.blacklistedFolders.get().toMutableSet()
        selectedFolders.forEach { folder ->
          blacklistedFolders.add(folder.path)
        }
        foldersPreferences.blacklistedFolders.set(blacklistedFolders)
        viewModel.refresh()
        android.widget.Toast.makeText(
          context,
          context.getString(app.aryan447.mpvium.R.string.pref_folders_blacklisted),
          android.widget.Toast.LENGTH_SHORT,
        ).show()
      }
    }

    // Selection manager
    val selectionManager = rememberSelectionManager(
      items = sortedFolders,
      getId = { it.bucketId },
      onDeleteItems = { folders, _ ->
        val ids = folders.map { it.bucketId }.toSet()
        val videos = app.aryan447.mpvium.repository.MediaFileRepository.getVideosForBuckets(context, ids)
        viewModel.deleteVideos(videos)
        Pair(videos.size, 0)
      },
      onOperationComplete = { viewModel.refresh() },
    )

    // Permissions
    val permissionState = PermissionUtils.handleStoragePermission(
      onPermissionGranted = { viewModel.refresh() },
    )

    // Update MainScreen about permission state
    LaunchedEffect(permissionState.status) {
      app.aryan447.mpvium.ui.browser.MainScreen.updatePermissionState(
        isDenied = permissionState.status is PermissionStatus.Denied
      )
    }

    // Lifecycle observer for refresh
    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          viewModel.recalculateNewVideoCounts()
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Optimized back handler for immediate response
    val shouldHandleBack = selectionManager.isInSelectionMode || isSearching || isFabExpanded.value
    androidx.activity.compose.BackHandler(enabled = shouldHandleBack) {
      when {
        isFabExpanded.value -> isFabExpanded.value = false
        selectionManager.isInSelectionMode -> selectionManager.clear()
        isSearching -> {
          isSearching = false
          searchQuery = ""
        }
      }
    }

    // FAB scroll tracking
    app.aryan447.mpvium.ui.browser.fab.FabScrollHelper.trackScrollForFabVisibility(
      listState = listState,
      gridState = if (mediaLayoutMode == MediaLayoutMode.GRID) gridState else null,
      isFabVisible = isFabVisible,
      expanded = isFabExpanded.value,
      onExpandedChange = { isFabExpanded.value = it },
    )

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        if (isSearching) {
          SearchBar(
            inputField = {
              SearchBarDefaults.InputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSearch = { },
                expanded = false,
                onExpandedChange = { },
                placeholder = { Text("Search folders and videos...") },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                  )
                },
                trailingIcon = {
                  IconButton(
                    onClick = {
                      isSearching = false
                      searchQuery = ""
                    },
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Cancel",
                    )
                  }
                },
                modifier = Modifier.focusRequester(focusRequester),
              )
            },
            expanded = false,
            onExpandedChange = { },
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            colors = glassSearchBarColors(),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
          ) {
            // Empty content for SearchBar
          }
        } else {
          BrowserTopBar(
            title = stringResource(app.aryan447.mpvium.R.string.app_name),
            isInSelectionMode = selectionManager.isInSelectionMode,
            selectedCount = selectionManager.selectedCount,
            totalCount = videoFolders.size,
            scrolled = topBarScrolled,
            mediaLayoutMode = mediaLayoutMode,
            onLayoutToggleClick = {
              val next = if (mediaLayoutMode == MediaLayoutMode.GRID) MediaLayoutMode.LIST else MediaLayoutMode.GRID
              browserPreferences.layoutFolders.set(next)
            },
            onBackClick = null,
            onCancelSelection = { selectionManager.clear() },
            onSortClick = { sortDialogOpen.value = true },
            onSearchClick = { isSearching = !isSearching },
            useOverflowMenu = true,
            onDeleteClick = { deleteDialogOpen.value = true },
            onRenameClick = null,
            isSingleSelection = selectionManager.isSingleSelection,
            onInfoClick = null,
            onShareClick = {
              shareFolders(selectionManager.getSelectedItems())
            },
            onPlayClick = {
              playFolders(selectionManager.getSelectedItems())
              selectionManager.clear()
            },
            onBlacklistClick = {
              blacklistFolders(selectionManager.getSelectedItems())
              selectionManager.clear()
            },
            onSelectAll = { selectionManager.selectAll() },
            onInvertSelection = { selectionManager.invertSelection() },
            onDeselectAll = { selectionManager.clear() },
            onFolderColorClick = {
              selectionManager.getSelectedItems().singleOrNull()?.let { selected ->
                colorPickerFolder = selected
              }
            },
          )
        }
      },
      floatingActionButton = {
        FloatingActionButtonMenu(
          modifier = Modifier.padding(bottom = 88.dp),
          expanded = isFabExpanded.value,
          button = {
            TooltipBox(
              positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                if (isFabExpanded.value) {
                  TooltipAnchorPosition.Start
                } else {
                  TooltipAnchorPosition.Above
                }
              ),
              tooltip = {
                PlainTooltip(
                  containerColor = glassMenuContainerColor(
                    TooltipDefaults.plainTooltipContainerColor,
                  ),
                  contentColor = glassButtonContentColor(
                    TooltipDefaults.plainTooltipContentColor,
                  ),
                ) { Text("Toggle menu") }
              },
              state = rememberTooltipState(),
            ) {
              val isGlassFab = LocalGlass.current
              val fabBackdrop = rememberGlassBackdrop()
              val fabGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
              val defaultToggleContainer = ToggleFloatingActionButtonDefaults.containerColor()
              ToggleFloatingActionButton(
                modifier = Modifier
                  .animateFloatingActionButton(
                    visible = !selectionManager.isInSelectionMode && isFabVisible.value && !isPermissionDenied,
                    alignment = Alignment.BottomEnd,
                  )
                  .glassChrome(
                    state = fabBackdrop,
                    style = fabGlassStyle,
                    shape = RoundedCornerShape(16.dp),
                    enabled = isGlassFab,
                    rim = true,
                  ),
                checked = isFabExpanded.value,
                onCheckedChange = { isFabExpanded.value = !isFabExpanded.value },
                containerColor = if (isGlassFab) {
                  { _ -> Color.Transparent }
                } else {
                  defaultToggleContainer
                },
              ) {
                val imageVector by remember {
                  derivedStateOf {
                    if (checkedProgress > 0.5f) Icons.Filled.Close else Icons.Filled.PlayArrow
                  }
                }
                Icon(
                  painter = rememberVectorPainter(imageVector),
                  contentDescription = null,
                  modifier = Modifier.animateIcon(
                    checkedProgress = { checkedProgress },
                    color = if (isGlassFab) {
                      ToggleFloatingActionButtonDefaults.iconColor(
                        initialColor = MaterialTheme.colorScheme.onSurface,
                        finalColor = MaterialTheme.colorScheme.onSurface,
                      )
                    } else {
                      ToggleFloatingActionButtonDefaults.iconColor()
                    },
                  ),
                )
              }
            }
          },
        ) {
          FloatingActionButtonMenuItem(
            onClick = {
              isFabExpanded.value = false
              filePicker.launch(arrayOf("video/*"))
            },
            icon = { Icon(Icons.Filled.FileOpen, contentDescription = null) },
            text = { Text(text = "Open File") },
          )

          FloatingActionButtonMenuItem(
            onClick = {
              isFabExpanded.value = false
              coroutineScope.launch {
                val recentlyPlayedVideos = RecentlyPlayedOps.getRecentlyPlayed(limit = 1)
                val lastPlayed = recentlyPlayedVideos.firstOrNull()
                if (lastPlayed != null) {
                  MediaUtils.playFile(lastPlayed.filePath, context, "recently_played_button")
                }
              }
            },
            icon = { Icon(Icons.Filled.History, contentDescription = null) },
            text = { Text(text = "Recently Played") },
          )

          FloatingActionButtonMenuItem(
            onClick = {
              isFabExpanded.value = false
              showLinkDialog.value = true
            },
            icon = { Icon(Icons.Filled.Link, contentDescription = null) },
            text = { Text(text = "Open Link") },
          )
        }
      },
    ) { padding ->
      Box(modifier = Modifier.padding(padding)) {
        when (permissionState.status) {
          PermissionStatus.Granted -> {
            if (isSearching) {
              // Show search results
              Box(modifier = Modifier.fillMaxSize()) {
                if (isSearchLoading) {
                  // Loading state
                  Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                  ) {
                    CircularProgressIndicator()
                  }
                } else if (searchResults.isEmpty()) {
                  // No results
                  EmptyState(
                    icon = Icons.Filled.Search,
                    title = "No results found",
                    message = "No folders or videos match your search query",
                    modifier = Modifier.fillMaxSize(),
                    actionLabel = "Clear search",
                    onAction = {
                      isSearching = false
                      searchQuery = ""
                    },
                  )
                } else {
                  // Show search results
                  SearchResultsContent(
                    searchResults = searchResults,
                    navigationBarHeight = navigationBarHeight,
                    onFolderClick = { folder ->
                      backstack.add(app.aryan447.mpvium.ui.browser.videolist.VideoListScreen(folder.bucketId, folder.name))
                    },
                    onVideoClick = { video ->
                      MediaUtils.playFile(video, context)
                    },
                    onSetColorClick = { folder -> colorPickerFolder = folder },
                    onResetColorClick = { folder ->
                      foldersPreferences.clearFolderColor(folder.bucketId, folder.path)
                    },
                    mediaLayoutMode = mediaLayoutMode,
                    folderGridColumns = folderGridColumns,
                  )
                }
              }
            } else {
              FolderListContent(
                folders = filteredFolders,
                foldersWithNewCount = foldersWithNewCount,
                recentlyPlayedFilePath = recentlyPlayedFilePath,
                isLoading = isLoading,
                scanStatus = scanStatus,
                hasCompletedInitialLoad = hasCompletedInitialLoad,
                foldersWereDeleted = foldersWereDeleted,
                mediaLayoutMode = mediaLayoutMode,
                folderGridColumns = folderGridColumns,
                tapThumbnailToSelect = tapThumbnailToSelect,
                navigationBarHeight = navigationBarHeight,
                listState = listState,
                gridState = gridState,
                isRefreshing = isRefreshing,
                selectionManager = selectionManager,
                onRefresh = { viewModel.refresh() },
                onFolderClick = { folder ->
                  if (selectionManager.isInSelectionMode) {
                    selectionManager.toggle(folder)
                  } else {
                    backstack.add(app.aryan447.mpvium.ui.browser.videolist.VideoListScreen(folder.bucketId, folder.name))
                  }
                },
                onFolderLongClick = { folder ->
                  selectionManager.toggle(folder)
                },
                onPlayFolderClick = { folder -> playFolders(listOf(folder)) },
                onShareFolderClick = { folder -> shareFolders(listOf(folder)) },
                onBlacklistFolderClick = { folder -> blacklistFolders(listOf(folder)) },
                onDeleteFolderClick = { folder -> pendingDeleteFolder = folder },
                onSetColorClick = { folder -> colorPickerFolder = folder },
                onResetColorClick = { folder ->
                  foldersPreferences.clearFolderColor(folder.bucketId, folder.path)
                },
              )
            }
          }

          is PermissionStatus.Denied -> {
            PermissionDeniedState(
              onRequestPermission = { permissionState.launchPermissionRequest() },
              modifier = Modifier,
            )
          }
        }
      }

      // Dialogs
      PlayLinkSheet(
        isOpen = showLinkDialog.value,
        onDismiss = { showLinkDialog.value = false },
        onPlayLink = { url -> MediaUtils.playFile(url, context, "play_link") },
      )

      FolderSortDialog(
        isOpen = sortDialogOpen.value,
        onDismiss = { sortDialogOpen.value = false },
        sortType = folderSortType,
        sortOrder = folderSortOrder,
        onSortTypeChange = { browserPreferences.folderSortType.set(it) },
        onSortOrderChange = { browserPreferences.folderSortOrder.set(it) },
      )

      DeleteConfirmationDialog(
        isOpen = deleteDialogOpen.value,
        onDismiss = { deleteDialogOpen.value = false },
        onConfirm = { selectionManager.deleteSelected() },
        itemType = "folder",
        itemCount = selectionManager.selectedCount,
        itemNames = selectionManager.getSelectedItems().map { it.name },
      )

      pendingDeleteFolder?.let { targetFolder ->
        DeleteConfirmationDialog(
          isOpen = true,
          onDismiss = { pendingDeleteFolder = null },
          onConfirm = {
            coroutineScope.launch {
              val videos = app.aryan447.mpvium.repository.MediaFileRepository
                .getVideosForBuckets(context, setOf(targetFolder.bucketId))
              viewModel.deleteVideos(videos)
              viewModel.refresh()
            }
          },
          itemType = "folder",
          itemCount = 1,
          itemNames = listOf(targetFolder.name),
        )
      }

      colorPickerFolder?.let { targetFolder ->
        val folderColorOverrides by foldersPreferences.folderColorOverrides.collectAsState()
        val currentOverrideArgb = app.aryan447.mpvium.preferences.FolderColorOverrides.resolveColorArgb(
          folderColorOverrides,
          targetFolder.bucketId,
          targetFolder.path,
        )
        app.aryan447.mpvium.ui.browser.dialogs.FolderColorPickerDialog(
          folder = targetFolder,
          currentOverrideArgb = currentOverrideArgb,
          onDismiss = { colorPickerFolder = null },
          onApplyColor = { argb ->
            foldersPreferences.setFolderColor(targetFolder.bucketId, targetFolder.path, argb)
          },
          onResetColor = {
            foldersPreferences.clearFolderColor(targetFolder.bucketId, targetFolder.path)
          },
        )
      }
    }
  }
}

@Composable
private fun FolderListContent(
  folders: List<VideoFolder>,
  foldersWithNewCount: List<app.aryan447.mpvium.ui.browser.folderlist.FolderWithNewCount>,
  recentlyPlayedFilePath: String?,
  isLoading: Boolean,
  scanStatus: String?,
  hasCompletedInitialLoad: Boolean,
  foldersWereDeleted: Boolean,
  mediaLayoutMode: MediaLayoutMode,
  folderGridColumns: Int,
  tapThumbnailToSelect: Boolean,
  navigationBarHeight: androidx.compose.ui.unit.Dp,
  listState: LazyListState,
  gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
  isRefreshing: androidx.compose.runtime.MutableState<Boolean>,
  selectionManager: app.aryan447.mpvium.ui.browser.selection.SelectionManager<VideoFolder, String>,
  onRefresh: suspend () -> Unit,
  onFolderClick: (VideoFolder) -> Unit,
  onFolderLongClick: (VideoFolder) -> Unit,
  onPlayFolderClick: (VideoFolder) -> Unit,
  onShareFolderClick: (VideoFolder) -> Unit,
  onBlacklistFolderClick: (VideoFolder) -> Unit,
  onDeleteFolderClick: (VideoFolder) -> Unit,
  onSetColorClick: (VideoFolder) -> Unit,
  onResetColorClick: (VideoFolder) -> Unit,
) {
  val isGridMode = mediaLayoutMode == MediaLayoutMode.GRID
  val showLoading = isLoading && !hasCompletedInitialLoad
  val showEmpty = folders.isEmpty() && hasCompletedInitialLoad && !foldersWereDeleted

  // Scrollbar alpha animation
  val isAtTop by remember {
    derivedStateOf {
      if (isGridMode) {
        gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
      } else {
        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
      }
    }
  }

  val hasEnoughItems = folders.size > 20
  val scrollbarAlpha by androidx.compose.animation.core.animateFloatAsState(
    targetValue = if (isAtTop || !hasEnoughItems) 0f else 1f,
    animationSpec = androidx.compose.animation.core.tween(durationMillis = 200),
    label = "scrollbarAlpha",
  )

  PullRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    listState = listState,
    modifier = Modifier.fillMaxSize(),
  ) {
    if (showLoading || showEmpty) {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        if (showLoading) {
          LoadingState(
            icon = Icons.Filled.Folder,
            message = scanStatus ?: stringResource(app.aryan447.mpvium.R.string.browser_scanning_message),
          )
        } else if (showEmpty) {
          EmptyState(
            icon = Icons.Filled.Folder,
            title = "No video folders found",
            message = "Add some video files to your device to see them here",
          )
        }
      }
    } else {
      if (isGridMode) {
        GridContent(
          folders = folders,
          foldersWithNewCount = foldersWithNewCount,
          recentlyPlayedFilePath = recentlyPlayedFilePath,
          folderGridColumns = folderGridColumns,
          tapThumbnailToSelect = tapThumbnailToSelect,
          navigationBarHeight = navigationBarHeight,
          gridState = gridState,
          scrollbarAlpha = scrollbarAlpha,
          selectionManager = selectionManager,
          onFolderClick = onFolderClick,
          onFolderLongClick = onFolderLongClick,
          onSetColorClick = onSetColorClick,
          onResetColorClick = onResetColorClick,
        )
      } else {
        ListContent(
          folders = folders,
          foldersWithNewCount = foldersWithNewCount,
          recentlyPlayedFilePath = recentlyPlayedFilePath,
          tapThumbnailToSelect = tapThumbnailToSelect,
          navigationBarHeight = navigationBarHeight,
          listState = listState,
          scrollbarAlpha = scrollbarAlpha,
          selectionManager = selectionManager,
          onFolderClick = onFolderClick,
          onFolderLongClick = onFolderLongClick,
          onPlayFolderClick = onPlayFolderClick,
          onShareFolderClick = onShareFolderClick,
          onBlacklistFolderClick = onBlacklistFolderClick,
          onDeleteFolderClick = onDeleteFolderClick,
          onSetColorClick = onSetColorClick,
          onResetColorClick = onResetColorClick,
        )
      }

      // Show background enrichment progress
      if (scanStatus != null && !showLoading) {
        androidx.compose.material3.LinearProgressIndicator(
          modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp),
          color = MaterialTheme.colorScheme.secondary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
      }
    }
  }
}

@Composable
private fun GridContent(
  folders: List<VideoFolder>,
  foldersWithNewCount: List<app.aryan447.mpvium.ui.browser.folderlist.FolderWithNewCount>,
  recentlyPlayedFilePath: String?,
  folderGridColumns: Int,
  tapThumbnailToSelect: Boolean,
  navigationBarHeight: androidx.compose.ui.unit.Dp,
  gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
  scrollbarAlpha: Float,
  selectionManager: app.aryan447.mpvium.ui.browser.selection.SelectionManager<VideoFolder, String>,
  onFolderClick: (VideoFolder) -> Unit,
  onFolderLongClick: (VideoFolder) -> Unit,
  onSetColorClick: (VideoFolder) -> Unit,
  onResetColorClick: (VideoFolder) -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(folderGridColumns),
      state = gridState,
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 8.dp,
        end = 8.dp,
        bottom = navigationBarHeight
      ),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(folders.size) { index ->
        val folder = folders[index]
        val isRecentlyPlayed = recentlyPlayedFilePath?.let { filePath ->
          val file = File(filePath)
          file.parent == folder.path
        } ?: false

        val newCount = foldersWithNewCount
          .find { it.folder.bucketId == folder.bucketId }
          ?.newVideoCount ?: 0

        FolderCard(
          folder = folder,
          isSelected = selectionManager.isSelected(folder),
          isRecentlyPlayed = isRecentlyPlayed,
          onClick = { onFolderClick(folder) },
          onLongClick = { onFolderLongClick(folder) },
          onThumbClick = if (tapThumbnailToSelect) {
            { onFolderLongClick(folder) }
          } else {
            { onFolderClick(folder) }
          },
          newVideoCount = newCount,
          isGridMode = true,
          expressive = true,
          onSetColorClick = { onSetColorClick(folder) },
          onResetColorClick = { onResetColorClick(folder) },
        )
      }
    }

    // Scrollbar with bottom padding
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = navigationBarHeight)
    ) {
      LazyVerticalGridScrollbar(
        state = gridState,
        settings = ScrollbarSettings(
          thumbUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f * scrollbarAlpha),
          thumbSelectedColor = MaterialTheme.colorScheme.primary.copy(alpha = scrollbarAlpha),
        ),
      ) {
        // Empty content - scrollbar only
      }
    }
  }
}

@Composable
private fun ListContent(
  folders: List<VideoFolder>,
  foldersWithNewCount: List<FolderWithNewCount>,
  recentlyPlayedFilePath: String?,
  tapThumbnailToSelect: Boolean,
  navigationBarHeight: androidx.compose.ui.unit.Dp,
  listState: LazyListState,
  scrollbarAlpha: Float,
  selectionManager: app.aryan447.mpvium.ui.browser.selection.SelectionManager<VideoFolder, String>,
  onFolderClick: (VideoFolder) -> Unit,
  onFolderLongClick: (VideoFolder) -> Unit,
  onPlayFolderClick: (VideoFolder) -> Unit,
  onShareFolderClick: (VideoFolder) -> Unit,
  onBlacklistFolderClick: (VideoFolder) -> Unit,
  onDeleteFolderClick: (VideoFolder) -> Unit,
  onSetColorClick: (VideoFolder) -> Unit,
  onResetColorClick: (VideoFolder) -> Unit,
) {
  val browserPreferences = koinInject<BrowserPreferences>()
  val compactFolders by browserPreferences.compactFolders.collectAsState()
  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 8.dp,
        end = 8.dp,
        bottom = navigationBarHeight
      ),
      verticalArrangement = Arrangement.spacedBy(if (compactFolders) 2.dp else 6.dp),
    ) {
      items(folders) { folder ->
        val isRecentlyPlayed = recentlyPlayedFilePath?.let { filePath ->
          val file = File(filePath)
          file.parent == folder.path
        } ?: false

        val newCount = foldersWithNewCount
          .find { it.folder.bucketId == folder.bucketId }
          ?.newVideoCount ?: 0

        FolderCard(
          folder = folder,
          isSelected = selectionManager.isSelected(folder),
          isRecentlyPlayed = isRecentlyPlayed,
          onClick = { onFolderClick(folder) },
          onLongClick = { onFolderLongClick(folder) },
          onThumbClick = if (tapThumbnailToSelect) {
            { onFolderLongClick(folder) }
          } else {
            { onFolderClick(folder) }
          },
          newVideoCount = newCount,
          isGridMode = false,
          expressive = true,
          onPlayClick = { onPlayFolderClick(folder) },
          onShareClick = { onShareFolderClick(folder) },
          onBlacklistClick = { onBlacklistFolderClick(folder) },
          onDeleteClick = { onDeleteFolderClick(folder) },
          onSetColorClick = { onSetColorClick(folder) },
          onResetColorClick = { onResetColorClick(folder) },
        )
      }
    }

    // Scrollbar with bottom padding
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = navigationBarHeight)
    ) {
      LazyColumnScrollbar(
        state = listState,
        settings = ScrollbarSettings(
          thumbUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f * scrollbarAlpha),
          thumbSelectedColor = MaterialTheme.colorScheme.primary.copy(alpha = scrollbarAlpha),
        ),
      ) {
        // Empty content - scrollbar only
      }
    }
  }
}

@Composable
private fun FolderSortDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  sortType: FolderSortType,
  sortOrder: SortOrder,
  onSortTypeChange: (FolderSortType) -> Unit,
  onSortOrderChange: (SortOrder) -> Unit,
) {
  val browserPreferences = koinInject<BrowserPreferences>()
  val appearancePreferences = koinInject<AppearancePreferences>()
  val showTotalVideosChip by browserPreferences.showTotalVideosChip.collectAsState()
  val showTotalDurationChip by browserPreferences.showTotalDurationChip.collectAsState()
  val showTotalSizeChip by browserPreferences.showTotalSizeChip.collectAsState()
  val showDateChip by browserPreferences.showDateChip.collectAsState()
  val showFolderPath by browserPreferences.showFolderPath.collectAsState()
  val unlimitedNameLines by appearancePreferences.unlimitedNameLines.collectAsState()
  val folderViewMode by browserPreferences.folderViewMode.collectAsState()
  val mediaLayoutMode by browserPreferences.layoutFolders.collectAsState()
  val folderGridColumnsPortrait by browserPreferences.folderGridColumnsPortrait.collectAsState()
  val folderGridColumnsLandscape by browserPreferences.folderGridColumnsLandscape.collectAsState()
  val videoGridColumnsPortrait by browserPreferences.videoGridColumnsPortrait.collectAsState()
  val videoGridColumnsLandscape by browserPreferences.videoGridColumnsLandscape.collectAsState()

  val configuration = androidx.compose.ui.platform.LocalConfiguration.current
  val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

  val folderGridColumns = if (isLandscape) folderGridColumnsLandscape else folderGridColumnsPortrait
  val videoGridColumns = if (isLandscape) videoGridColumnsLandscape else videoGridColumnsPortrait

  val folderGridColumnSelector = if (mediaLayoutMode == MediaLayoutMode.GRID) {
    GridColumnSelector(
      label = "Grid Columns (${if (isLandscape) "Landscape" else "Portrait"})",
      currentValue = folderGridColumns,
      onValueChange = {
        if (isLandscape) browserPreferences.folderGridColumnsLandscape.set(it)
        else browserPreferences.folderGridColumnsPortrait.set(it)
      },
      valueRange = if (isLandscape) 3f..5f else 2f..4f,
      steps = if (isLandscape) 1 else 1,
    )
  } else null

  val videoGridColumnSelector = if (mediaLayoutMode == MediaLayoutMode.GRID) {
    GridColumnSelector(
      label = "Video Grid Columns (${if (isLandscape) "Landscape" else "Portrait"})",
      currentValue = videoGridColumns,
      onValueChange = {
        if (isLandscape) browserPreferences.videoGridColumnsLandscape.set(it)
        else browserPreferences.videoGridColumnsPortrait.set(it)
      },
      valueRange = if (isLandscape) 3f..5f else 1f..3f,
      steps = if (isLandscape) 1 else 1,
    )
  } else null

  val isAlbumView = folderViewMode == FolderViewMode.AlbumView

  SortDialog(
    isOpen = isOpen,
    onDismiss = onDismiss,
    title = if (isAlbumView) "Sort & View Options" else "View Options",
    sortType = sortType.displayName,
    onSortTypeChange = { typeName ->
      FolderSortType.entries
        .find { it.displayName == typeName }
        ?.let(onSortTypeChange)
    },
    sortOrderAsc = sortOrder.isAscending,
    onSortOrderChange = { isAsc ->
      onSortOrderChange(if (isAsc) SortOrder.Ascending else SortOrder.Descending)
    },
    types = listOf(
      FolderSortType.Title.displayName,
      FolderSortType.Date.displayName,
      FolderSortType.Size.displayName,
    ),
    icons = listOf(
      Icons.Filled.Title,
      Icons.Filled.CalendarToday,
      Icons.Filled.SwapVert,
    ),
    getLabelForType = { type, _ ->
      when (type) {
        FolderSortType.Title.displayName -> Pair("A-Z", "Z-A")
        FolderSortType.Date.displayName -> Pair("Oldest", "Newest")
        FolderSortType.Size.displayName -> Pair("Smallest", "Largest")
        else -> Pair("Asc", "Desc")
      }
    },
    showSortOptions = isAlbumView,
    viewModeSelector = ViewModeSelector(
      label = "View Mode",
      firstOptionLabel = "Folder",
      secondOptionLabel = "Tree",
      firstOptionIcon = Icons.Filled.ViewModule,
      secondOptionIcon = Icons.Filled.AccountTree,
      isFirstOptionSelected = folderViewMode == FolderViewMode.AlbumView,
      onViewModeChange = { isFirstOption ->
        browserPreferences.folderViewMode.set(
          if (isFirstOption) FolderViewMode.AlbumView else FolderViewMode.FileManager,
        )
      },
    ),
    layoutModeSelector = ViewModeSelector(
      label = "Layout",
      firstOptionLabel = "List",
      secondOptionLabel = "Grid",
      firstOptionIcon = Icons.AutoMirrored.Filled.ViewList,
      secondOptionIcon = Icons.Filled.GridView,
      isFirstOptionSelected = mediaLayoutMode == MediaLayoutMode.LIST,
      onViewModeChange = { isFirstOption ->
        browserPreferences.layoutFolders.set(
          if (isFirstOption) MediaLayoutMode.LIST else MediaLayoutMode.GRID
        )
      },
    ),
    visibilityToggles = listOf(
      VisibilityToggle(
        label = "Full Name",
        checked = unlimitedNameLines,
        onCheckedChange = { appearancePreferences.unlimitedNameLines.set(it) },
      ),
      VisibilityToggle(
        label = "Path",
        checked = showFolderPath,
        onCheckedChange = { browserPreferences.showFolderPath.set(it) },
      ),
      VisibilityToggle(
        label = "Total Videos",
        checked = showTotalVideosChip,
        onCheckedChange = { browserPreferences.showTotalVideosChip.set(it) },
      ),
      VisibilityToggle(
        label = "Total Duration",
        checked = showTotalDurationChip,
        onCheckedChange = { browserPreferences.showTotalDurationChip.set(it) },
      ),
      VisibilityToggle(
        label = "Folder Size",
        checked = showTotalSizeChip,
        onCheckedChange = { browserPreferences.showTotalSizeChip.set(it) },
      ),
      VisibilityToggle(
        label = "Date",
        checked = showDateChip,
        onCheckedChange = { browserPreferences.showDateChip.set(it) },
      ),
    ),
    folderGridColumnSelector = folderGridColumnSelector,
    videoGridColumnSelector = videoGridColumnSelector,
  )
}


/**
 * Displays search results based on the user's layout preference (grid or list)
 */
@Composable
private fun SearchResultsContent(
  searchResults: List<FileSystemItem>,
  navigationBarHeight: androidx.compose.ui.unit.Dp,
  onFolderClick: (app.aryan447.mpvium.domain.media.model.VideoFolder) -> Unit,
  onVideoClick: (app.aryan447.mpvium.domain.media.model.Video) -> Unit,
  onSetColorClick: (app.aryan447.mpvium.domain.media.model.VideoFolder) -> Unit,
  onResetColorClick: (app.aryan447.mpvium.domain.media.model.VideoFolder) -> Unit,
  mediaLayoutMode: app.aryan447.mpvium.preferences.MediaLayoutMode,
  folderGridColumns: Int,
) {
  val folders = searchResults.filterIsInstance<FileSystemItem.Folder>().map { folder ->
    app.aryan447.mpvium.domain.media.model.VideoFolder(
      bucketId = folder.path,  // Use path as bucketId since FileSystemItem.Folder doesn't have bucketId
      name = folder.name,
      path = folder.path,
      videoCount = folder.videoCount,
      totalSize = folder.totalSize,
      totalDuration = folder.totalDuration,
      lastModified = folder.lastModified
    )
  }
  val videos = searchResults.filterIsInstance<FileSystemItem.VideoFile>().map { it.video }

  val isGridMode = mediaLayoutMode == app.aryan447.mpvium.preferences.MediaLayoutMode.GRID

  Box(modifier = Modifier.fillMaxSize()) {
    if (isGridMode) {
      LazyVerticalGrid(
        columns = GridCells.Fixed(folderGridColumns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          start = 8.dp,
          end = 8.dp,
          top = 8.dp,
          bottom = navigationBarHeight + 8.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        items(folders.size) { index ->
          val folder = folders[index]
          FolderCard(
            folder = folder,
            isSelected = false,
            isRecentlyPlayed = false,
            onClick = { onFolderClick(folder) },
            onLongClick = {},
            onThumbClick = { onFolderClick(folder) },
            newVideoCount = 0,
            isGridMode = true,
            onSetColorClick = { onSetColorClick(folder) },
            onResetColorClick = { onResetColorClick(folder) },
          )
        }

        items(videos.size) { index ->
          val video = videos[index]
          VideoCard(
            video = video,
            isSelected = false,
            onClick = { onVideoClick(video) },
            onLongClick = {},
            onThumbClick = { onVideoClick(video) },
            isGridMode = true,
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
          start = 8.dp,
          end = 8.dp,
          top = 8.dp,
          bottom = navigationBarHeight + 8.dp
        ),
      ) {
        items(folders.size) { index ->
          val folder = folders[index]
          FolderCard(
            folder = folder,
            isSelected = false,
            isRecentlyPlayed = false,
            onClick = { onFolderClick(folder) },
            onLongClick = {},
            onThumbClick = { onFolderClick(folder) },
            newVideoCount = 0,
            isGridMode = false,
            onSetColorClick = { onSetColorClick(folder) },
            onResetColorClick = { onResetColorClick(folder) },
          )
        }

        items(videos.size) { index ->
          val video = videos[index]
          VideoCard(
            video = video,
            isSelected = false,
            onClick = { onVideoClick(video) },
            onLongClick = {},
            onThumbClick = { onVideoClick(video) },
            isGridMode = false,
          )
        }
      }
    }
  }
}

/**
 * Applies blacklist-only rules to album search results.
 * The Folders tab is full-storage (issue #87): the whitelist-only library
 * filter never applies here.
 */
private fun filterSearchResults(
  results: List<FileSystemItem>,
  foldersPreferences: FoldersPreferences,
): List<FileSystemItem> {
  val blacklist = foldersPreferences.blacklistedFolders.get()
  if (blacklist.isEmpty()) return results
  return results.filter { item ->
    when (item) {
      is FileSystemItem.Folder ->
        app.aryan447.mpvium.preferences.FolderVisibility.isBrowserVisible(
          item.path, blacklist,
        )
      is FileSystemItem.VideoFile -> {
        val parent = try {
          java.io.File(item.video.path).parent ?: item.path
        } catch (_: Exception) {
          item.path
        }
        app.aryan447.mpvium.preferences.FolderVisibility.isBrowserVisible(
          parent, blacklist,
        )
      }
    }
  }
}

/**
 * Searches for folders and videos matching the query
 * Returns FileSystemItem results containing matching folders and videos
 */
private suspend fun searchFoldersAndVideos(
  context: Context,
  query: String,
): List<FileSystemItem> {
  val results = mutableListOf<FileSystemItem>()

  try {
    Log.d("FolderListScreen", "Searching for: $query")

    // Get all video folders
    val folders = app.aryan447.mpvium.repository.MediaFileRepository
      .getAllVideoFoldersFast(context)

    // Search in folders
    folders.forEach { folder ->
      if (folder.name.contains(query, ignoreCase = true) ||
          folder.path.contains(query, ignoreCase = true)) {
        results.add(
          FileSystemItem.Folder(
            name = folder.name,
            path = folder.path,
            lastModified = folder.lastModified,
            videoCount = folder.videoCount,
            totalSize = folder.totalSize,
            totalDuration = folder.totalDuration,
          )
        )
      }

      // Also search within videos in this folder
      val videos = app.aryan447.mpvium.repository.MediaFileRepository
        .getVideosInFolder(context, folder.bucketId)

      videos.forEach { video ->
        if (video.displayName.contains(query, ignoreCase = true)) {
          results.add(
            FileSystemItem.VideoFile(
              name = video.displayName,
              path = video.path,
              lastModified = video.dateModified,
              video = video,
            )
          )
        }
      }
    }

    Log.d("FolderListScreen", "Found ${results.size} results for: $query")
  } catch (e: Exception) {
    Log.e("FolderListScreen", "Error searching folders and videos", e)
  }

  return results
}
