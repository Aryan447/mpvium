package app.aryan447.mpvium.ui.streaming.series

import android.Manifest
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.browser.components.MotionPreviewOverlay
import app.aryan447.mpvium.ui.browser.components.WatchedUndoPill
import app.aryan447.mpvium.ui.browser.components.rememberMotionPreviewActive
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFilterChipColors
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.glassSheen
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import app.aryan447.mpvium.preferences.preference.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingArtworkStore
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.BrowserPreferences
import app.aryan447.mpvium.preferences.MediaLayoutMode
import app.aryan447.mpvium.repository.intro.IntroSkipRepository
import app.aryan447.mpvium.domain.streaming.model.LocalEpisode
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult
import app.aryan447.mpvium.ui.browser.components.MediaLayoutToggle
import app.aryan447.mpvium.ui.browser.dialogs.DeleteConfirmationDialog
import app.aryan447.mpvium.ui.browser.dialogs.MarkAsDialog
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.streaming.components.CastCrewSheet
import app.aryan447.mpvium.ui.streaming.components.RelatedTitlesSheet
import app.aryan447.mpvium.ui.streaming.components.ImmersiveDetailHero
import app.aryan447.mpvium.ui.streaming.components.EditMetadataSheet
import app.aryan447.mpvium.ui.streaming.components.MediaTechPreviewSheet
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import app.aryan447.mpvium.ui.streaming.components.swipeDownToDismiss
import app.aryan447.mpvium.ui.theme.AppTheme
import app.aryan447.mpvium.ui.theme.AuraThemeManager
import app.aryan447.mpvium.ui.theme.LocalAppTheme
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalDetailPaneBack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.utils.announcement.AnnouncementNotificationHelper
import app.aryan447.mpvium.utils.announcement.EpisodeReleaseChecker
import app.aryan447.mpvium.utils.announcement.EpisodeSubscription
import app.aryan447.mpvium.repository.wyzie.WyzieEpisode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.media.VideoWatchStatusOps
import app.aryan447.mpvium.utils.permission.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data class SeriesDetailScreen(
  val seriesId: String,
  val initialPosterUrl: String? = null,
  // Set when opened from a Home featured banner so its artwork and title morph into this hero.
  val sharedHeroKey: String? = null,
) : Screen {

  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
      ActivityResultContracts.RequestPermission(),
    ) { _ -> }
    val backstack = LocalBackStack.current
    val paneBack = LocalDetailPaneBack.current
    val libraryIndexRepository = koinInject<LibraryIndexRepository>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()
    val customSeriesRepository = koinInject<app.aryan447.mpvium.database.repository.CustomSeriesRepository>()
    val artworkStore = koinInject<StreamingArtworkStore>()
    val introSkipRepository = koinInject<IntroSkipRepository>()
    val appearancePreferences = koinInject<AppearancePreferences>()
    val episodeReleaseChecker = koinInject<EpisodeReleaseChecker>()
    val browserPreferences = koinInject<BrowserPreferences>()
    val showDetailPoster by appearancePreferences.showDetailPoster.collectAsState()
    val showPosterRatings by appearancePreferences.showPosterRatings.collectAsState()
    val spoilerFreeGlobal by appearancePreferences.spoilerFreeShowMode.collectAsState()
    val spoilerFreeOverrides by appearancePreferences.spoilerFreeSeriesOverrides.collectAsState()
    val motionPreviewEnabled by appearancePreferences.motionPreviewEnabled.collectAsState()
    val episodeSubscriptions by appearancePreferences.episodeSubscriptions.collectAsState()
    val isSubscribedToEpisodes = remember(episodeSubscriptions, seriesId) {
      episodeSubscriptions.any { it.seriesId == seriesId }
    }
    var upcomingEpisode by remember(seriesId) { mutableStateOf<WyzieEpisode?>(null) }
    val isSpoilerFree = remember(spoilerFreeGlobal, spoilerFreeOverrides, seriesId) {
      appearancePreferences.isSpoilerFreeForSeries(seriesId)
    }
    val layoutEpisodes by browserPreferences.layoutEpisodes.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val isCustomSeries = remember(seriesId) { seriesId.startsWith("custom:") }
    val customSeriesId = remember(seriesId, isCustomSeries) {
      if (isCustomSeries) seriesId.removePrefix("custom:").toIntOrNull() else null
    }

    var series by remember { mutableStateOf<LocalSeries?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedSeason by remember { mutableIntStateOf(1) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var pendingDeletion by remember { mutableStateOf<Pair<String, List<Video>>?>(null) }
    var showDeleteCustomSeriesDialog by remember { mutableStateOf(false) }
    var showMatchPicker by remember { mutableStateOf(false) }
    var showEditMetadataSheet by remember { mutableStateOf(false) }
    var matchOptions by remember { mutableStateOf<List<WyzieTmdbResult>>(emptyList()) }
    var isSearchingMatches by remember { mutableStateOf(false) }
    var matchQuery by remember { mutableStateOf("") }
    // Manual watch status (issue #94) & queue actions: long-press an episode
    var markAsEpisode by remember { mutableStateOf<LocalEpisode?>(null) }
    var episodeActionTarget by remember { mutableStateOf<LocalEpisode?>(null) }
    // Show-level Mark as: applies to all episodes (e.g. mark whole show finished)
    var markShowAsOpen by remember { mutableStateOf(false) }
    var versionPickerEpisodes by remember { mutableStateOf<List<LocalEpisode>?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showCastCrewSheet by remember { mutableStateOf(false) }
    var showRelatedTitlesSheet by remember { mutableStateOf(false) }

    val currentTheme = LocalAppTheme.current
    val auraArtwork = if (showDetailPoster) (series?.posterUrl ?: series?.backdropUrl) else null
    DisposableEffect(auraArtwork, currentTheme) {
      if (currentTheme == AppTheme.Aura && !auraArtwork.isNullOrBlank()) {
        AuraThemeManager.setPreviewArtwork(auraArtwork)
      }
      onDispose {
        if (currentTheme == AppTheme.Aura) {
          AuraThemeManager.clearPreviewArtwork(auraArtwork)
        }
      }
    }

    LaunchedEffect(seriesId, reloadKey) {
      withContext(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary(force = reloadKey > 0)
        val found = detected.series.find { it.id == seriesId }
        if (found != null) {
          series = metadataRepository.applyCachedSeries(found)
          selectedSeason = found.seasons.keys.firstOrNull() ?: 1
          isLoading = false

          // Enrich in background; manual reload (reloadKey > 0) forces a re-fetch
          val enriched = if (isCustomSeries) {
            metadataRepository.applyCachedSeries(found)
          } else {
            metadataRepository.enrichSeries(found, forceRefresh = reloadKey > 0)
          }
          series = enriched
        } else {
          isLoading = false
        }
      }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-read episode progress through the existing detector using cached
    // metadata only, so the remaining time updates immediately after exiting
    // the player without extra network calls, loading flicker, or resetting
    // the selected season.
    fun refreshPlaybackProgress(preserveSeason: Int) {
      coroutineScope.launch(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary()
        val found = detected.series.find { it.id == seriesId } ?: return@launch
        val enriched = if (isCustomSeries) {
          metadataRepository.applyCachedSeries(found)
        } else {
          metadataRepository.enrichSeries(found, forceRefresh = false)
        }
        withContext(Dispatchers.Main) {
          series = enriched
          selectedSeason =
            if (enriched.seasons.containsKey(preserveSeason)) {
              preserveSeason
            } else {
              enriched.seasons.keys.firstOrNull() ?: preserveSeason
            }
        }
      }
    }

    // Returning from PlayerActivity resumes this screen. The player persists
    // its final position in onStop/onDestroy, which can land after ON_RESUME,
    // so also refresh on the post-save notification to correct a stale read.
    DisposableEffect(lifecycleOwner) {
      var resumedOnce = false
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          if (resumedOnce) {
            refreshPlaybackProgress(selectedSeason)
          } else {
            resumedOnce = true
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
      MediaLibraryEvents.changes.collect { refreshPlaybackProgress(selectedSeason) }
    }

    // Search candidates for the match picker; re-runnable with a typed query
    fun searchMatches(query: String) {
      if (query.isBlank()) return
      coroutineScope.launch {
        isSearchingMatches = true
        matchOptions = withContext(Dispatchers.IO) {
          metadataRepository.searchSeriesMatches(query)
        }
        isSearchingMatches = false
      }
    }

    // Load search candidates whenever the match picker opens
    LaunchedEffect(showMatchPicker) {
      val target = series
      if (showMatchPicker && target != null) {
        matchQuery = target.title
        searchMatches(target.title)
      }
    }

    val configuration = LocalConfiguration.current
    val isTv = LocalIsTv.current
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val useClassicLandscapePoster = isTv || (isTablet && isLandscape)

    Scaffold { innerPadding ->
      if (isLoading) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator()
        }
      } else if (series == null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          Text("TV show not found", style = MaterialTheme.typography.bodyLarge)
        }
      } else {
        val currentSeries = series!!
        val episodesForSeason = currentSeries.seasons[selectedSeason] ?: emptyList()
        val groupedEpisodes = remember(episodesForSeason) {
          val unnumbered = mutableListOf<List<LocalEpisode>>()
          val byEpNum = LinkedHashMap<Int, MutableList<LocalEpisode>>()
          for (ep in episodesForSeason) {
            val epNum = ep.episodeNumber
            if (epNum != null) {
              byEpNum.getOrPut(epNum) { mutableListOf() }.add(ep)
            } else {
              unnumbered.add(listOf(ep))
            }
          }
          byEpNum.values.toList() + unnumbered
        }
        val backdropUrl = currentSeries.backdropUrl ?: currentSeries.posterUrl
        val fallbackVideo = currentSeries.seasons.values.firstOrNull()?.firstOrNull()?.video

        val detailTopBar: @Composable (Modifier) -> Unit = { modifier ->
          Row(
            modifier = modifier
              .statusBarsPadding()
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val isGlassTop = LocalGlass.current
            val topBarBackdrop = rememberGlassBackdrop()
            val topBarGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
            FilledTonalIconButton(
              onClick = {
                if (paneBack != null) {
                  paneBack()
                } else if (backstack.size > 1) {
                  backstack.removeLastOrNull()
                } else {
                  (context as? android.app.Activity)?.finish()
                }
              },
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (isGlassTop) {
                  Color.Transparent
                } else {
                  MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                },
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              modifier = Modifier
                .size(42.dp)
                .glassChrome(
                  state = topBarBackdrop,
                  style = topBarGlassStyle,
                  shape = CircleShape,
                  enabled = isGlassTop,
                  rim = true,
                ),
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
              )
            }

            Box {
              FilledTonalIconButton(
                onClick = { menuExpanded = true },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                  containerColor = if (isGlassTop) {
                    Color.Transparent
                  } else {
                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                  },
                  contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier
                  .size(42.dp)
                  .glassChrome(
                    state = topBarBackdrop,
                    style = topBarGlassStyle,
                    shape = CircleShape,
                    enabled = isGlassTop,
                    rim = true,
                  ),
              ) {
                Icon(
                  Icons.Filled.MoreVert,
                  contentDescription = stringResource(R.string.more_options),
                )
              }

              DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = glassMenuContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
              ) {
                DropdownMenuItem(
                  text = { Text(stringResource(if (showDetailPoster) R.string.hide_poster else R.string.show_poster)) },
                  trailingIcon = {
                    Icon(
                      if (showDetailPoster) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    appearancePreferences.showDetailPoster.set(!showDetailPoster)
                  },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      stringResource(
                        if (isSpoilerFree) R.string.spoiler_free_disable else R.string.spoiler_free_enable,
                      ),
                    )
                  },
                  trailingIcon = {
                    Icon(
                      if (isSpoilerFree) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                      contentDescription = null,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    appearancePreferences.setSpoilerFreeForSeries(seriesId, !isSpoilerFree)
                  },
                )
                if (!isCustomSeries) {
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.cast_crew_title)) },
                    trailingIcon = {
                      Icon(Icons.Filled.Groups, contentDescription = null)
                    },
                    onClick = {
                      menuExpanded = false
                      showCastCrewSheet = true
                    },
                  )
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.related_titles_menu)) },
                    trailingIcon = {
                      Icon(Icons.Filled.AutoAwesomeMotion, contentDescription = null)
                    },
                    onClick = {
                      menuExpanded = false
                      showRelatedTitlesSheet = true
                    },
                  )
                  DropdownMenuItem(
                    text = {
                      Text(
                        stringResource(
                          if (isSubscribedToEpisodes) {
                            R.string.series_notify_unsubscribe
                          } else {
                            R.string.series_notify_subscribe
                          },
                        ),
                      )
                    },
                    trailingIcon = {
                      Icon(
                        if (isSubscribedToEpisodes) {
                          Icons.Outlined.NotificationsActive
                        } else {
                          Icons.Outlined.NotificationsNone
                        },
                        contentDescription = null,
                      )
                    },
                    onClick = {
                      menuExpanded = false
                      if (isSubscribedToEpisodes) {
                        appearancePreferences.unsubscribeFromSeries(seriesId)
                        android.widget.Toast.makeText(
                          context,
                          context.getString(R.string.series_notify_unsubscribed_toast, currentSeries.title),
                          android.widget.Toast.LENGTH_SHORT,
                        ).show()
                      } else {
                        val allEps = currentSeries.seasons.values.flatten()
                        val maxSeason = allEps.maxOfOrNull { it.seasonNumber ?: 1 } ?: 1
                        val maxEpisode = allEps
                          .filter { (it.seasonNumber ?: 1) == maxSeason }
                          .maxOfOrNull { it.episodeNumber ?: 0 } ?: 0
                        appearancePreferences.subscribeToSeries(
                          EpisodeSubscription(
                            seriesId = seriesId,
                            title = currentSeries.originalTitle ?: currentSeries.title,
                            tmdbId = currentSeries.tmdbId,
                            lastNotifiedSeason = maxSeason,
                            lastNotifiedEpisode = maxEpisode,
                          ),
                        )
                        if (!isTv &&
                          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                          !AnnouncementNotificationHelper.hasNotificationPermission(context)
                        ) {
                          appearancePreferences.notificationPermissionPrompted.set(true)
                          notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        android.widget.Toast.makeText(
                          context,
                          context.getString(R.string.series_notify_subscribed_toast, currentSeries.title),
                          android.widget.Toast.LENGTH_SHORT,
                        ).show()
                      }
                    },
                  )
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.fix_match)) },
                    trailingIcon = {
                      Icon(Icons.Filled.Refresh, contentDescription = null)
                    },
                    onClick = {
                      menuExpanded = false
                      showMatchPicker = true
                    },
                  )
                }
                DropdownMenuItem(
                  text = {
                    Text(
                      stringResource(if (isCustomSeries) R.string.edit_series else R.string.metadata_edit_title)
                    )
                  },
                  trailingIcon = {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                  },
                  onClick = {
                    menuExpanded = false
                    if (isCustomSeries && customSeriesId != null) {
                      backstack.add(CustomSeriesBuilderScreen(seriesId = customSeriesId))
                    } else {
                      showEditMetadataSheet = true
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.mark_as_action)) },
                  trailingIcon = {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                  },
                  onClick = {
                    menuExpanded = false
                    markShowAsOpen = true
                  },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      stringResource(if (isCustomSeries) R.string.delete_series_action else R.string.delete),
                      color = MaterialTheme.colorScheme.error,
                    )
                  },
                  trailingIcon = {
                    Icon(
                      Icons.Filled.Delete,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                    )
                  },
                  onClick = {
                    menuExpanded = false
                    if (isCustomSeries) {
                      showDeleteCustomSeriesDialog = true
                    } else {
                      pendingDeletion = currentSeries.title to currentSeries.seasons.values.flatten().map { it.video }
                    }
                  },
                )
              }
            }
          }
        }

        val episodeGridConfiguration = LocalConfiguration.current
        val episodeGridIsLandscape = episodeGridConfiguration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val episodeGridIsTablet = episodeGridConfiguration.smallestScreenWidthDp >= 600
        val episodeGridColumns = when {
          episodeGridIsTablet -> if (episodeGridIsLandscape) 4 else 3
          episodeGridIsLandscape -> 3
          else -> 2
        }

        var heroAmbientColor by remember { mutableStateOf(Color.Transparent) }
        var showTechPreview by remember { mutableStateOf(false) }
        val listState = rememberLazyListState()
        var alternatePortraitPoster by remember(seriesId, currentSeries.detailPosterUrl) {
          mutableStateOf(
            currentSeries.detailPosterUrl ?: metadataRepository.getCachedDetailPoster(
              title = currentSeries.originalTitle ?: currentSeries.title,
              year = currentSeries.originalYear ?: currentSeries.year,
              isTv = true,
              tmdbId = currentSeries.tmdbId,
              seriesId = seriesId,
            ),
          )
        }
        LaunchedEffect(currentSeries.title, currentSeries.tmdbId, currentSeries.posterUrl, useClassicLandscapePoster) {
          if (!useClassicLandscapePoster && alternatePortraitPoster.isNullOrBlank()) {
            alternatePortraitPoster = metadataRepository.fetchAlternateDetailPoster(
              title = currentSeries.originalTitle ?: currentSeries.title,
              year = currentSeries.originalYear ?: currentSeries.year,
              isTv = true,
              tmdbId = currentSeries.tmdbId,
              currentPosterUrl = currentSeries.posterUrl ?: initialPosterUrl,
              seriesId = seriesId,
            )
          }
        }
        var titleLogoUrl by remember(seriesId, currentSeries.logoUrl) {
          mutableStateOf(
            currentSeries.logoUrl ?: metadataRepository.getCachedTitleLogo(
              title = currentSeries.originalTitle ?: currentSeries.title,
              year = currentSeries.originalYear ?: currentSeries.year,
              isTv = true,
              tmdbId = currentSeries.tmdbId,
              seriesId = seriesId,
            ),
          )
        }
        LaunchedEffect(currentSeries.title, currentSeries.tmdbId, currentSeries.logoUrl) {
          if (titleLogoUrl.isNullOrBlank()) {
            titleLogoUrl = metadataRepository.fetchTitleLogo(
              title = currentSeries.originalTitle ?: currentSeries.title,
              year = currentSeries.originalYear ?: currentSeries.year,
              isTv = true,
              tmdbId = currentSeries.tmdbId,
              seriesId = seriesId,
            )
          }
        }
        LaunchedEffect(seriesId, currentSeries.tmdbId, currentSeries.title, isCustomSeries) {
          if (!isCustomSeries) {
            val allEps = currentSeries.seasons.values.flatten()
            val maxSeason = allEps.maxOfOrNull { it.seasonNumber ?: 1 } ?: 1
            val maxEpisode = allEps
              .filter { (it.seasonNumber ?: 1) == maxSeason }
              .maxOfOrNull { it.episodeNumber ?: 0 } ?: 0
            upcomingEpisode = runCatching {
              episodeReleaseChecker.findNextUpcomingEpisode(
                title = currentSeries.originalTitle ?: currentSeries.title,
                tmdbId = currentSeries.tmdbId,
                lastSeason = maxSeason,
                lastEpisode = maxEpisode,
              )
            }.getOrNull()
          }
        }
        val heroImageUrl = if (useClassicLandscapePoster) {
          backdropUrl
        } else {
          backdropUrl ?: alternatePortraitPoster ?: currentSeries.posterUrl
        }
        val heroHeight = when {
          isTv -> 340.dp
          isTablet && isLandscape -> 360.dp
          isTablet -> 540.dp
          else -> 480.dp
        }
        val playNext = currentSeries.nextEpisodeToWatch ?: currentSeries.seasons.values.firstOrNull()?.firstOrNull()
        val metadataLine = remember(currentSeries) {
          (listOf("TV Show") + currentSeries.genres.take(2)).joinToString(" · ")
        }
        val techSummaryLine = remember(currentSeries, playNext, showPosterRatings) {
          listOfNotNull(
            currentSeries.year?.takeIf { it.isNotBlank() },
            playNext?.video?.durationFormatted?.takeIf { it.isNotBlank() && it != "0s" },
            "${currentSeries.seasonCount} ${if (currentSeries.seasonCount == 1) "Season" else "Seasons"}",
            if (showPosterRatings) {
              currentSeries.rating?.takeIf { it > 0f }?.let {
                "★ ${String.format(java.util.Locale.US, "%.1f", it)}"
              }
            } else {
              null
            },
          ).joinToString(" · ")
        }
        val techBadges = remember(currentSeries.contentRating, playNext, fallbackVideo) {
          val sampleVideo = playNext?.video ?: fallbackVideo
          buildList {
            currentSeries.contentRating?.takeIf { it.isNotBlank() }?.let {
              add(app.aryan447.mpvium.ui.streaming.components.formatLaymanContentRating(it).uppercase())
            }
            val res = sampleVideo?.resolution?.takeIf { it != "--" }?.substringBefore("@")
            if (!res.isNullOrBlank()) {
              add(
                when {
                  res.contains("2160") || res.contains("4K", ignoreCase = true) -> "4K"
                  res.contains("1080") || res.contains("720") -> "HD"
                  else -> res.uppercase()
                },
              )
            }
          }
        }
        val playLabel = if (playNext != null) {
          "Play ${playNext.formattedEpisodeTag}"
        } else {
          "Play"
        }

        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .swipeDownToDismiss(
              enabled = !useClassicLandscapePoster,
              listState = listState,
              onDismiss = {
                if (paneBack != null) {
                  paneBack()
                } else if (backstack.size > 1) {
                  backstack.removeLastOrNull()
                }
              },
            )
            .padding(bottom = 24.dp),
        ) {
          if (showDetailPoster) {
            item {
              ImmersiveDetailHero(
                imageUrl = heroImageUrl,
                fallbackVideo = fallbackVideo,
                isSeries = true,
                title = currentSeries.title,
                metadataLine = metadataLine,
                playLabel = playLabel,
                onPlayClick = {
                  if (playNext != null) {
                    MediaUtils.playFile(playNext.video, context, "series_detail_play")
                  }
                },
                heroHeight = heroHeight,
                leadingActionIcon = Icons.Outlined.CheckCircle,
                leadingActionContentDescription = stringResource(R.string.mark_as_action),
                onLeadingActionClick = { markShowAsOpen = true },
                trailingActionIcon = if (!isCustomSeries) Icons.Outlined.AutoAwesome else Icons.Filled.Edit,
                trailingActionContentDescription = stringResource(if (!isCustomSeries) R.string.fix_match else R.string.edit_series),
                onTrailingActionClick = {
                  if (!isCustomSeries) {
                    showMatchPicker = true
                  } else if (customSeriesId != null) {
                    backstack.add(CustomSeriesBuilderScreen(seriesId = customSeriesId))
                  }
                },
                onMetadataClick = if (playNext != null || fallbackVideo != null) {
                  { showTechPreview = true }
                } else {
                  null
                },
                overview = currentSeries.overview,
                techSummaryLine = techSummaryLine,
                techBadges = techBadges,
                topBar = detailTopBar,
                onAmbientColorResolved = { heroAmbientColor = it },
                logoUrl = titleLogoUrl,
                sharedHeroKey = sharedHeroKey,
              )
            }
          } else {
            item {
              detailTopBar(Modifier)
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = currentSeries.title,
                  style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                  ),
                  color = MaterialTheme.colorScheme.onBackground,
                  textAlign = TextAlign.Center,
                )
                if (metadataLine.isNotBlank()) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
                if (playNext != null) {
                  Spacer(modifier = Modifier.height(16.dp))
                  Button(
                    onClick = { MediaUtils.playFile(playNext.video, context, "series_detail_play") },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(50.dp),
                    shape = RoundedCornerShape(32.dp),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = playLabel,
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                  }
                }
              }
            }
          }

          // Season Selector Dropdown & Layout Toggle
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
              if (!showDetailPoster && !currentSeries.overview.isNullOrBlank()) {
                Text(
                  text = currentSeries.overview,
                  style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(bottom = 14.dp),
                )
              }

              upcomingEpisode?.let { nextEp ->
                val airDate = nextEp.air_date?.take(10)?.let { raw ->
                  runCatching { LocalDate.parse(raw) }.getOrNull()
                }
                if (airDate != null) {
                  val code = "S%02dE%02d".format(nextEp.season_number, nextEp.episode_number)
                  val label = if (airDate == LocalDate.now()) {
                    stringResource(R.string.series_upcoming_episode_today, code)
                  } else {
                    val formatted = airDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                    stringResource(R.string.series_upcoming_episode, code, formatted)
                  }
                  Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 12.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                    }
                  }
                }
              }

              var seasonMenuExpanded by remember { mutableStateOf(false) }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box {
                  val isGlassSeason = LocalGlass.current && currentSeries.seasons.size > 1
                  val seasonBackdrop = rememberGlassBackdrop()
                  val seasonGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
                  val seasonShape = if (isGlassSeason) RoundedCornerShape(50) else RoundedCornerShape(10.dp)
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                      .glassChrome(
                        state = seasonBackdrop,
                        style = seasonGlassStyle,
                        shape = seasonShape,
                        enabled = isGlassSeason,
                        rim = true,
                      )
                      .clip(seasonShape)
                      .clickable(enabled = currentSeries.seasons.size > 1) {
                        seasonMenuExpanded = true
                      }
                      .padding(
                        vertical = if (isGlassSeason) 6.dp else 4.dp,
                        horizontal = if (isGlassSeason) 14.dp else 2.dp,
                      ),
                  ) {
                    Text(
                      text = "Season $selectedSeason",
                      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                      color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (currentSeries.seasons.size > 1) {
                      Spacer(modifier = Modifier.width(4.dp))
                      Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = "Select season",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }

                  DropdownMenu(
                    expanded = seasonMenuExpanded,
                    onDismissRequest = { seasonMenuExpanded = false },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = glassMenuContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                  ) {
                    currentSeries.seasons.keys.forEach { seasonNum ->
                      DropdownMenuItem(
                        text = {
                          Text(
                            text = "Season $seasonNum",
                            fontWeight = if (seasonNum == selectedSeason) FontWeight.Bold else FontWeight.Normal,
                          )
                        },
                        onClick = {
                          selectedSeason = seasonNum
                          seasonMenuExpanded = false
                        },
                      )
                    }
                  }
                }

                MediaLayoutToggle(
                  mode = layoutEpisodes,
                  onToggle = {
                    val next = if (layoutEpisodes == MediaLayoutMode.GRID) {
                      MediaLayoutMode.LIST
                    } else {
                      MediaLayoutMode.GRID
                    }
                    browserPreferences.layoutEpisodes.set(next)
                  },
                )
              }
            }
          }

          // Episodes Horizontal Carousel or Vertical List
          if (layoutEpisodes == MediaLayoutMode.GRID) {
            item(key = "episodes_carousel_$selectedSeason") {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 12.dp),
              ) {
                items(
                  items = groupedEpisodes,
                  key = { group -> "ep_card_${group.first().video.id}_${group.first().seasonNumber}_${group.first().episodeNumber}" },
                ) { group ->
                  val episode = group.firstOrNull { it.progressPercentage > 0f && !it.isWatched } ?: group.first()
                  ImmersiveEpisodeCard(
                    episode = episode,
                    onClick = { MediaUtils.playFile(episode.video, context, "series_episode_click") },
                    onMoreClick = { episodeActionTarget = episode },
                    spoilerFree = isSpoilerFree,
                    motionPreviewEnabled = motionPreviewEnabled,
                    versionCount = group.size,
                    onVersionClick = if (group.size > 1) { { versionPickerEpisodes = group } } else null,
                  )
                }
              }
            }
          } else {
            items(groupedEpisodes, key = { group -> "ep_${group.first().video.id}_${group.first().seasonNumber}_${group.first().episodeNumber}" }) { group ->
              val episode = group.firstOrNull { it.progressPercentage > 0f && !it.isWatched } ?: group.first()
              EpisodeItemCard(
                episode = episode,
                onClick = { MediaUtils.playFile(episode.video, context, "series_episode_click") },
                onDelete = { pendingDeletion = episode.displayTitle to group.map { it.video } },
                onLongClick = { episodeActionTarget = episode },
                showRating = showPosterRatings,
                spoilerFree = isSpoilerFree,
                motionPreviewEnabled = motionPreviewEnabled,
                versionCount = group.size,
                onVersionClick = if (group.size > 1) { { versionPickerEpisodes = group } } else null,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
              )
            }
          }
        }

        val previewVideo = playNext?.video ?: fallbackVideo
        if (showTechPreview && previewVideo != null) {
          MediaTechPreviewSheet(
            video = previewVideo,
            title = currentSeries.title,
            onDismiss = { showTechPreview = false },
          )
        }
      }

      versionPickerEpisodes?.let { versions ->
        AlertDialog(
          onDismissRequest = { versionPickerEpisodes = null },
          containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
          title = {
            Text(
              text = stringResource(R.string.series_choose_version_title),
              style = MaterialTheme.typography.titleMedium,
            )
          },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              versions.forEach { version ->
                Surface(
                  onClick = {
                    versionPickerEpisodes = null
                    MediaUtils.playFile(version.video, context, "series_episode_click")
                  },
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                      text = version.video.displayName,
                      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOfNotNull(
                      version.video.resolution?.takeIf { it.isNotBlank() },
                      version.video.sizeFormatted.takeIf { it.isNotBlank() },
                      version.video.durationFormatted.takeIf { it.isNotBlank() && it != "0s" },
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          },
          confirmButton = {
            TextButton(onClick = { versionPickerEpisodes = null }) {
              Text(stringResource(R.string.generic_cancel))
            }
          },
        )
      }

      WatchedUndoPill(
        onUndone = { reloadKey++ },
      )
    }

    episodeActionTarget?.let { targetEp ->
      androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = { episodeActionTarget = null },
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${targetEp.formattedEpisodeTag}: ${targetEp.displayTitle}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 8.dp),
          )
          androidx.compose.material3.ListItem(
            headlineContent = { Text("Play Next") },
            leadingContent = {
              Icon(Icons.Filled.PlayArrow, contentDescription = null)
            },
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                app.aryan447.mpvium.utils.media.PlaybackQueueStore.playNext(targetEp.video.uri)
                android.widget.Toast.makeText(context, "Playing next", android.widget.Toast.LENGTH_SHORT).show()
                episodeActionTarget = null
              },
          )
          androidx.compose.material3.ListItem(
            headlineContent = { Text("Add to Queue") },
            leadingContent = {
              Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null)
            },
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                val count = app.aryan447.mpvium.utils.media.PlaybackQueueStore.addToQueue(targetEp.video.uri)
                android.widget.Toast.makeText(context, "Added to queue ($count)", android.widget.Toast.LENGTH_SHORT).show()
                episodeActionTarget = null
              },
          )
          androidx.compose.material3.ListItem(
            headlineContent = { Text(stringResource(R.string.mark_as_action)) },
            leadingContent = {
              Icon(Icons.Filled.CheckCircle, contentDescription = null)
            },
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                markAsEpisode = targetEp
                episodeActionTarget = null
              },
          )
        }
      }
    }

    MarkAsDialog(
      isOpen = markAsEpisode != null,
      selectedCount = 1,
      onDismiss = { markAsEpisode = null },
      onSelect = { status ->
        val target = markAsEpisode
        markAsEpisode = null
        if (target != null) {
          coroutineScope.launch(Dispatchers.IO) {
            val applied = VideoWatchStatusOps.markVideo(target.video, status)
            withContext(Dispatchers.Main) {
              android.widget.Toast.makeText(
                context,
                context.getString(
                  if (applied) app.aryan447.mpvium.R.string.mark_as_updated
                  else app.aryan447.mpvium.R.string.mark_as_failed,
                ),
                android.widget.Toast.LENGTH_SHORT,
              ).show()
            }
          }
        }
      },
    )

    MarkAsDialog(
      isOpen = markShowAsOpen,
      selectedCount = series?.totalEpisodes ?: 0,
      onDismiss = { markShowAsOpen = false },
      onSelect = { status ->
        markShowAsOpen = false
        val videos = series?.seasons?.values?.flatten()?.map { it.video } ?: emptyList()
        if (videos.isNotEmpty()) {
          coroutineScope.launch(Dispatchers.IO) {
            val applied = VideoWatchStatusOps.markVideos(videos, status)
            withContext(Dispatchers.Main) {
              android.widget.Toast.makeText(
                context,
                context.getString(
                  if (applied > 0) app.aryan447.mpvium.R.string.mark_as_updated
                  else app.aryan447.mpvium.R.string.mark_as_failed,
                ),
                android.widget.Toast.LENGTH_SHORT,
              ).show()
            }
          }
        }
      },
    )

    pendingDeletion?.let { (name, videos) ->
      DeleteConfirmationDialog(
        isOpen = true,
        onDismiss = { pendingDeletion = null },
        onConfirm = {
            coroutineScope.launch {
              val targetId = series?.id
              val totalEpisodes = series?.totalEpisodes ?: videos.size
              val (deleted, _) = PermissionUtils.StorageOps.deleteVideos(context, videos)
              // Drop cached intro/recap windows for the deleted episodes so the
              // disk cache shrinks per-episode. Survivors keep working offline.
              runCatching { introSkipRepository.evictAll(videos.map { it.displayName }) }
              if (deleted == videos.size && videos.size == totalEpisodes) {
                // Every episode of the show is gone: drop its cached TMDB entry.
                // Partial episode deletes keep the cache.
                if (targetId != null) {
                  runCatching { metadataRepository.clearSeriesMetadata(targetId) }
                }
                if (paneBack != null) {
                  paneBack()
                } else if (backstack.size > 1) {
                  backstack.removeLastOrNull()
                } else {
                  (context as? android.app.Activity)?.finish()
                }
              } else {
              isLoading = true
              reloadKey++
            }
          }
        },
        itemType = if (videos.size == 1) "episode" else "show",
        itemCount = videos.size,
        itemNames = if (videos.size == 1) listOf(name) else emptyList(),
      )
    }

    if (showDeleteCustomSeriesDialog && customSeriesId != null) {
      val seriesTitle = series?.title.orEmpty()
      AlertDialog(
        onDismissRequest = { showDeleteCustomSeriesDialog = false },
        containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
        title = {
          Text(
            text = stringResource(R.string.delete_custom_series_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          Text(
            text = stringResource(R.string.delete_custom_series_message, seriesTitle),
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        confirmButton = {
          Button(
            onClick = {
              showDeleteCustomSeriesDialog = false
              coroutineScope.launch {
                withContext(Dispatchers.IO) {
                  customSeriesRepository.deleteSeries(customSeriesId)
                  runCatching { metadataRepository.clearSeriesMetadata(seriesId) }
                  MediaLibraryEvents.notifyChanged()
                }
                withContext(Dispatchers.Main) {
                  if (paneBack != null) {
                    paneBack()
                  } else if (backstack.size > 1) {
                    backstack.removeLastOrNull()
                  } else {
                    (context as? android.app.Activity)?.finish()
                  }
                }
              }
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          ) {
            Text(stringResource(R.string.delete_series_action))
          }
        },
        dismissButton = {
          TextButton(onClick = { showDeleteCustomSeriesDialog = false }) {
            Text(stringResource(R.string.generic_cancel))
          }
        },
        shape = MaterialTheme.shapes.extraLarge,
      )
    }

    if (showMatchPicker) {
      AlertDialog(
        onDismissRequest = { showMatchPicker = false },
        containerColor = glassSheetContainerColor(MaterialTheme.colorScheme.surface),
        title = {
          Text(
            text = "Choose the correct match",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
        },
        text = {
          val keyboardController = LocalSoftwareKeyboardController.current
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedTextField(
              value = matchQuery,
              onValueChange = { matchQuery = it },
              modifier = Modifier.fillMaxWidth(),
              placeholder = { Text("Type TV show name…") },
              singleLine = true,
              trailingIcon = {
                Row {
                  if (matchQuery.isNotEmpty()) {
                    IconButton(onClick = { matchQuery = "" }) {
                      Icon(Icons.Filled.Close, contentDescription = "Clear")
                    }
                  }
                  IconButton(
                    onClick = {
                      searchMatches(matchQuery)
                      keyboardController?.hide()
                    },
                    enabled = matchQuery.isNotBlank() && !isSearchingMatches,
                  ) {
                    Icon(Icons.Filled.Search, contentDescription = "Search")
                  }
                }
              },
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(onSearch = {
                searchMatches(matchQuery)
                keyboardController?.hide()
              }),
            )
            Text(
              text = if (matchQuery.isNotBlank()) "Search results for \"$matchQuery\" — pick the one that matches your show." else "Type a name above and search.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when {
              isSearchingMatches -> {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  CircularProgressIndicator()
                }
              }

              matchOptions.isEmpty() -> {
                Text(
                  text = "No matches found. Check your connection and try again.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(vertical = 12.dp),
                )
              }

              else -> {
                LazyColumn(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(matchOptions, key = { "${it.id}_${it.mediaType}" }) { option ->
                    MatchOptionRow(
                      option = option,
                      onClick = {
                        showMatchPicker = false
                        val selectedTarget = series
                        if (selectedTarget != null) {
                          coroutineScope.launch {
                            val enriched = withContext(Dispatchers.IO) {
                              metadataRepository.enrichSeries(
                                selectedTarget,
                                forceRefresh = true,
                                preferred = option,
                              )
                            }
                            series = enriched
                          }
                        }
                        matchOptions = emptyList()
                      },
                    )
                  }
                }
              }
            }
          }
        },
        confirmButton = {
          TextButton(onClick = { showMatchPicker = false }) {
            Text("Cancel", fontWeight = FontWeight.Medium)
          }
        },
        dismissButton = {
          TextButton(
            onClick = {
              showMatchPicker = false
              coroutineScope.launch(Dispatchers.IO) {
                val targetId = series?.id
                if (targetId != null) {
                  metadataRepository.clearSeriesMetadata(targetId)
                  reloadKey++
                }
              }
            },
          ) {
            Text("Use auto match", fontWeight = FontWeight.Medium)
          }
        },
        tonalElevation = 6.dp,
        shape = MaterialTheme.shapes.extraLarge,
      )
    }

    val currentSeriesForSheet = series
    if (currentSeriesForSheet != null) {
      EditMetadataSheet(
        isOpen = showEditMetadataSheet,
        onDismiss = { showEditMetadataSheet = false },
        currentTitle = currentSeriesForSheet.title,
        currentYear = currentSeriesForSheet.year,
        currentPosterUrl = currentSeriesForSheet.posterUrl,
        fallbackVideo = currentSeriesForSheet.seasons.values.firstOrNull()?.firstOrNull()?.video,
        isSeries = true,
        onSave = { newTitle, newYear, posterUri, removePoster ->
          coroutineScope.launch(Dispatchers.IO) {
            val target = series ?: return@launch
            val cached = metadataRepository.getCachedSeriesMetadata(target.id)
            val finalPosterPath = when {
              posterUri != null -> artworkStore.storeCustomArtwork(posterUri, keyHint = target.id)
              removePoster -> null
              else -> cached?.customPosterPath
            }
            val updated = metadataRepository.updateSeriesOverrides(
              series = target,
              customTitle = newTitle,
              customYear = newYear,
              customPosterPath = finalPosterPath,
            )
            withContext(Dispatchers.Main) {
              series = updated
              showEditMetadataSheet = false
              MediaLibraryEvents.notifyChanged()
            }
          }
        },
        onResetToAutomatic = {
          coroutineScope.launch(Dispatchers.IO) {
            val target = series ?: return@launch
            val updated = metadataRepository.resetSeriesOverrides(target)
            withContext(Dispatchers.Main) {
              series = updated
              showEditMetadataSheet = false
              MediaLibraryEvents.notifyChanged()
            }
          }
        },
      )
      if (showCastCrewSheet) {
        CastCrewSheet(
          title = currentSeriesForSheet.title,
          year = currentSeriesForSheet.year,
          tmdbId = currentSeriesForSheet.tmdbId,
          isTv = true,
          onDismiss = { showCastCrewSheet = false },
        )
      }
      if (showRelatedTitlesSheet) {
        RelatedTitlesSheet(
          title = currentSeriesForSheet.title,
          year = currentSeriesForSheet.year,
          tmdbId = currentSeriesForSheet.tmdbId,
          isTv = true,
          onDismiss = { showRelatedTitlesSheet = false },
        )
      }
    }
  }
}

@Composable
private fun MatchOptionRow(
  option: WyzieTmdbResult,
  onClick: () -> Unit,
) {
  val isTv = option.mediaType.equals("tv", ignoreCase = true)
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
    color = MaterialTheme.colorScheme.surfaceContainer,
    shape = RoundedCornerShape(10.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .width(52.dp)
          .height(76.dp)
          .clip(RoundedCornerShape(6.dp)),
      ) {
        StreamingImage(
          url = option.poster,
          isSeries = isTv,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = option.title,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = buildString {
            append(if (isTv) "Show" else "Movie")
            option.releaseYear?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun EpisodeThumbnail(
  episode: LocalEpisode,
  showRating: Boolean,
  spoilerFree: Boolean = false,
  motionPreviewActive: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val hideSpoilers = spoilerFree && !episode.isWatched
  Box(
    modifier = modifier
      .aspectRatio(16f / 9f)
      .clip(RoundedCornerShape(10.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    contentAlignment = Alignment.Center,
  ) {
    StreamingImage(
      url = episode.stillUrl,
      fallbackVideo = episode.video,
      isSeries = true,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .then(if (hideSpoilers) Modifier.blur(18.dp) else Modifier),
    )

    MotionPreviewOverlay(
      video = episode.video,
      active = motionPreviewActive,
      spoilerSuppressed = hideSpoilers,
      modifier = Modifier.fillMaxSize(),
    )

    if (hideSpoilers) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.25f)),
      )
    }

    // Center Play Icon
    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.50f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        Icons.Filled.PlayArrow,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
    }

    // Top-End badges: Rating and Watched
    if ((showRating && episode.rating != null && episode.rating > 0f) || episode.isWatched) {
      Row(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showRating && episode.rating != null && episode.rating > 0f) {
          Surface(
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(4.dp),
          ) {
            Text(
              text = String.format(java.util.Locale.US, "%.1f", episode.rating),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 9.sp,
              ),
              color = Color.White,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
        }
        if (episode.isWatched) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          ) {
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = "Watched",
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(2.dp),
            )
          }
        }
      }
    }

    // Progress bar at bottom of thumbnail
    if (episode.progressPercentage > 0f && !episode.isWatched) {
      LinearProgressIndicator(
        progress = { episode.progressPercentage },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(3.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = Color.Black.copy(alpha = 0.45f),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ImmersiveEpisodeCard(
  episode: LocalEpisode,
  onClick: () -> Unit,
  onMoreClick: () -> Unit,
  modifier: Modifier = Modifier,
  spoilerFree: Boolean = false,
  motionPreviewEnabled: Boolean = false,
  versionCount: Int = 1,
  onVersionClick: (() -> Unit)? = null,
  previewArtwork: ImageBitmap? = null,
) {
  val hideSpoilers = spoilerFree && !episode.isWatched
  val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  val motionPreviewActive = rememberMotionPreviewActive(
    interactionSource = interactionSource,
    enabled = motionPreviewEnabled,
    spoilerSuppressed = hideSpoilers,
  )
  val episodeTitle = if (hideSpoilers) {
    episode.episodeNumber?.let { num ->
      stringResource(R.string.spoiler_free_episode_number, num)
    } ?: episode.formattedEpisodeTag
  } else {
    episode.displayTitle
  }
  val cardSurface = Color(0xFF1C1C1E)

  Card(
    modifier = modifier
      .width(248.dp)
      .height(310.dp)
      .clip(RoundedCornerShape(16.dp))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
        onLongClick = onMoreClick,
      ),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = cardSurface),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (previewArtwork != null) {
        Image(
          bitmap = previewArtwork,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .align(Alignment.TopCenter)
            .then(if (hideSpoilers) Modifier.blur(18.dp) else Modifier),
        )
      } else {
        StreamingImage(
          url = if (hideSpoilers) null else episode.stillUrl,
          fallbackVideo = if (hideSpoilers) null else episode.video,
          isSeries = false,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(196.dp)
            .align(Alignment.TopCenter),
        )
      }

      MotionPreviewOverlay(
        video = episode.video,
        active = motionPreviewActive,
        modifier = Modifier
          .fillMaxWidth()
          .height(196.dp)
          .align(Alignment.TopCenter),
      )

      // Smooth gradient fading artwork into card footer
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Transparent,
              0.38f to Color.Transparent,
              0.56f to cardSurface.copy(alpha = 0.88f),
              0.66f to cardSurface,
              1.0f to cardSurface,
            ),
          ),
      )

      Column(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Text(
          text = "EPISODE ${episode.episodeNumber}",
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
          ),
          color = Color.White.copy(alpha = 0.62f),
          maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = episodeTitle,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!hideSpoilers && !episode.overview.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = episode.overview,
            style = MaterialTheme.typography.bodySmall.copy(
              fontSize = 12.sp,
              lineHeight = 16.sp,
            ),
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (episode.isWatched) Icons.Filled.CheckCircle else Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.78f),
              modifier = Modifier.size(15.dp),
            )
            if (episode.video.durationFormatted.isNotBlank() && episode.video.durationFormatted != "0s") {
              Text(
                text = episode.video.durationFormatted,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
              )
            }
            if (versionCount > 1 && onVersionClick != null) {
              Surface(
                onClick = onVersionClick,
                shape = RoundedCornerShape(6.dp),
                color = Color.White.copy(alpha = 0.14f),
              ) {
                Text(
                  text = "$versionCount files",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }

          IconButton(
            onClick = onMoreClick,
            modifier = Modifier.size(28.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.MoreHoriz,
              contentDescription = stringResource(R.string.more_options),
              tint = Color.White.copy(alpha = 0.78f),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      if (!episode.isWatched && episode.progressPercentage > 0f) {
        LinearProgressIndicator(
          progress = { (episode.progressPercentage / 100f).coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .align(Alignment.BottomCenter),
          color = Color.White,
          trackColor = Color.White.copy(alpha = 0.22f),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeGridCard(
  episode: LocalEpisode,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  showRating: Boolean = false,
  spoilerFree: Boolean = false,
  motionPreviewEnabled: Boolean = false,
  versionCount: Int = 1,
  onVersionClick: (() -> Unit)? = null,
  previewArtwork: ImageBitmap? = null,
) {
  val hideSpoilers = spoilerFree && !episode.isWatched
  val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  val motionPreviewActive = rememberMotionPreviewActive(
    interactionSource = interactionSource,
    enabled = motionPreviewEnabled,
    spoilerSuppressed = hideSpoilers,
  )
  val episodeTitle = if (hideSpoilers) {
    episode.episodeNumber?.let { num ->
      stringResource(R.string.spoiler_free_episode_number, num)
    } ?: episode.formattedEpisodeTag
  } else {
    episode.displayTitle
  }
  Card(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
        onLongClick = onLongClick,
      ),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = if (LocalGlass.current) BorderStroke(1.dp, glassRimColor(isSystemInDarkTheme())) else null,
  ) {
    Column(modifier = Modifier.padding(8.dp)) {
      EpisodeThumbnail(
        episode = episode,
        showRating = showRating,
        spoilerFree = spoilerFree,
        motionPreviewActive = motionPreviewActive,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = if (hideSpoilers) episodeTitle else "${episode.formattedEpisodeTag} • $episodeTitle",
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (episode.video.durationFormatted.isNotBlank() && episode.video.durationFormatted != "0s") {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = episode.video.durationFormatted,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
      }
      if (versionCount > 1 && onVersionClick != null) {
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
          onClick = onVersionClick,
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
          Text(
            text = stringResource(R.string.series_versions_count, versionCount),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeItemCard(
  episode: LocalEpisode,
  onClick: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: (() -> Unit)? = null,
  showRating: Boolean = false,
  spoilerFree: Boolean = false,
  motionPreviewEnabled: Boolean = false,
  versionCount: Int = 1,
  onVersionClick: (() -> Unit)? = null,
  previewArtwork: ImageBitmap? = null,
) {
  val hideSpoilers = spoilerFree && !episode.isWatched
  val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
  val motionPreviewActive = rememberMotionPreviewActive(
    interactionSource = interactionSource,
    enabled = motionPreviewEnabled,
    spoilerSuppressed = hideSpoilers,
  )
  val episodeTitle = if (hideSpoilers) {
    episode.episodeNumber?.let { num ->
      stringResource(R.string.spoiler_free_episode_number, num)
    } ?: episode.formattedEpisodeTag
  } else {
    episode.displayTitle
  }
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .combinedClickable(
        interactionSource = interactionSource,
        indication = androidx.compose.material3.ripple(),
        onClick = onClick,
        onLongClick = onLongClick,
      ),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = if (LocalGlass.current) BorderStroke(1.dp, glassRimColor(isSystemInDarkTheme())) else null,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EpisodeThumbnail(
        episode = episode,
        showRating = showRating,
        spoilerFree = spoilerFree,
        motionPreviewActive = motionPreviewActive,
        modifier = Modifier.width(120.dp),
      )

      Spacer(modifier = Modifier.width(12.dp))

      // Episode Details
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = episode.formattedEpisodeTag,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = episodeTitle,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Duration & Size
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (episode.video.durationFormatted.isNotBlank() && episode.video.durationFormatted != "0s") {
            Text(
              text = episode.video.durationFormatted,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (episode.video.sizeFormatted.isNotBlank()) {
            Text(
              text = "• ${episode.video.sizeFormatted}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (versionCount > 1 && onVersionClick != null) {
            Surface(
              onClick = onVersionClick,
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
              Text(
                text = stringResource(R.string.series_versions_count, versionCount),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Overview snippet if present (hidden when Spoiler-Free Show Mode is active)
        if (!hideSpoilers) {
          episode.overview?.takeIf { it.isNotBlank() }?.let { epOverview ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = epOverview,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      IconButton(onClick = onDelete) {
        Icon(
          Icons.Filled.Delete,
          contentDescription = "Delete episode",
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
      }
    }
  }
}
