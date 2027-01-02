package app.aryan447.mpvium.ui.streaming.movies

import android.content.res.Configuration

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.cinemaFilmStrip
import app.aryan447.mpvium.ui.theme.glassButtonContainerColor
import app.aryan447.mpvium.ui.theme.glassButtonContentColor
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassMenuContainerColor
import app.aryan447.mpvium.ui.theme.glassRimBrush
import app.aryan447.mpvium.ui.theme.glassRimColor
import app.aryan447.mpvium.ui.theme.glassSheen
import app.aryan447.mpvium.ui.theme.glassSheetContainerColor
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingArtworkStore
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.repository.intro.IntroSkipRepository
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.repository.wyzie.WyzieTmdbResult
import app.aryan447.mpvium.ui.browser.dialogs.DeleteConfirmationDialog
import app.aryan447.mpvium.ui.browser.dialogs.MarkAsDialog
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
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.media.StreamLinkOps
import app.aryan447.mpvium.utils.media.VideoWatchStatusOps
import app.aryan447.mpvium.utils.permission.PermissionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
data class MovieDetailScreen(
  val videoId: Long,
  val movieTitle: String,
  val initialPosterUrl: String? = null,
  // Set when opened from a Home featured banner so its artwork and title morph into this hero.
  val sharedHeroKey: String? = null,
) : Screen {

  @OptIn(ExperimentalLayoutApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val paneBack = LocalDetailPaneBack.current
    val libraryIndexRepository = koinInject<LibraryIndexRepository>()
    val metadataRepository = koinInject<StreamingMetadataRepository>()
    val artworkStore = koinInject<StreamingArtworkStore>()
    val introSkipRepository = koinInject<IntroSkipRepository>()
    val appearancePreferences = koinInject<AppearancePreferences>()
    val showDetailPoster by appearancePreferences.showDetailPoster.collectAsState()
    val showPosterRatings by appearancePreferences.showPosterRatings.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var movie by remember { mutableStateOf<LocalMovie?>(null) }
    var detectedMovie by remember { mutableStateOf<LocalMovie?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var pendingDeletion by remember { mutableStateOf<Video?>(null) }
    var showMatchPicker by remember { mutableStateOf(false) }
    var showEditMetadataSheet by remember { mutableStateOf(false) }
    var showCastCrewSheet by remember { mutableStateOf(false) }
    var showRelatedTitlesSheet by remember { mutableStateOf(false) }
    var matchOptions by remember { mutableStateOf<List<WyzieTmdbResult>>(emptyList()) }
    var isSearchingMatches by remember { mutableStateOf(false) }
    var matchQuery by remember { mutableStateOf("") }
    // Manual watch status (issue #94)
    var markAsOpen by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val currentTheme = LocalAppTheme.current
    val auraArtwork = if (showDetailPoster) (movie?.posterUrl ?: movie?.backdropUrl) else null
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

    LaunchedEffect(videoId, reloadKey) {
      withContext(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary(force = reloadKey > 0)
        val found = detected.movies.find { it.video.id == videoId } ?: detected.movies.find { it.title.equals(movieTitle, ignoreCase = true) }
        if (found != null) {
          detectedMovie = found
          movie = metadataRepository.applyCachedMovie(found)
          isLoading = false

          val enriched = metadataRepository.enrichMovie(found, forceRefresh = reloadKey > 0)
          movie = enriched
        } else {
          isLoading = false
        }
      }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-read playback progress through the existing detector using cached
    // metadata only, so the remaining time updates immediately after exiting
    // the player without extra network calls or loading flicker.
    fun refreshPlaybackProgress() {
      coroutineScope.launch(Dispatchers.IO) {
        val detected = libraryIndexRepository.getLibrary()
        val found = detected.movies.find { it.video.id == videoId }
          ?: detected.movies.find { it.title.equals(movieTitle, ignoreCase = true) }
          ?: return@launch
        val enriched = metadataRepository.enrichMovie(found, forceRefresh = false)
        withContext(Dispatchers.Main) {
          movie = enriched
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
            refreshPlaybackProgress()
          } else {
            resumedOnce = true
          }
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
      MediaLibraryEvents.changes.collect { refreshPlaybackProgress() }
    }

    // Search candidates for the match picker; re-runnable with a typed query
    fun searchMatches(query: String) {
      if (query.isBlank()) return
      coroutineScope.launch {
        isSearchingMatches = true
        matchOptions = withContext(Dispatchers.IO) {
          metadataRepository.searchMovieMatches(query)
        }
        isSearchingMatches = false
      }
    }

    LaunchedEffect(showMatchPicker) {
      val target = movie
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
      } else if (movie == null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          Text("Movie not found", style = MaterialTheme.typography.bodyLarge)
        }
      } else {
        val currentMovie = movie!!
        val backdropUrl = currentMovie.backdropUrl ?: currentMovie.posterUrl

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
                  text = { Text(stringResource(R.string.fix_match)) },
                  trailingIcon = {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                  },
                  onClick = {
                    menuExpanded = false
                    showMatchPicker = true
                  },
                )
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.metadata_edit_title)) },
                  trailingIcon = {
                    Icon(Icons.Filled.Edit, contentDescription = null)
                  },
                  onClick = {
                    menuExpanded = false
                    showEditMetadataSheet = true
                  },
                )
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.mark_as_action)) },
                  trailingIcon = {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                  },
                  onClick = {
                    menuExpanded = false
                    markAsOpen = true
                  },
                )
                if (StreamLinkOps.isSavedLink(currentMovie.video.path)) {
                  DropdownMenuItem(
                    text = { Text(stringResource(R.string.copy_link)) },
                    trailingIcon = {
                      Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    },
                    onClick = {
                      menuExpanded = false
                      StreamLinkOps.copyLink(context, currentMovie.video.path)
                    },
                  )
                }
                DropdownMenuItem(
                  text = {
                    Text(
                      stringResource(R.string.delete),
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
                    pendingDeletion = currentMovie.video
                  },
                )
              }
            }
          }
        }

        var heroAmbientColor by remember { mutableStateOf(Color.Transparent) }
        var showTechPreview by remember { mutableStateOf(false) }
        val listState = rememberLazyListState()
        var alternatePortraitPoster by remember(videoId, currentMovie.detailPosterUrl) {
          mutableStateOf(
            currentMovie.detailPosterUrl ?: metadataRepository.getCachedDetailPoster(
              title = currentMovie.originalTitle ?: currentMovie.title,
              year = currentMovie.originalYear ?: currentMovie.year,
              isTv = false,
              tmdbId = currentMovie.tmdbId,
            ),
          )
        }
        LaunchedEffect(currentMovie.title, currentMovie.tmdbId, currentMovie.posterUrl, useClassicLandscapePoster) {
          if (!useClassicLandscapePoster && alternatePortraitPoster.isNullOrBlank()) {
            alternatePortraitPoster = metadataRepository.fetchAlternateDetailPoster(
              title = currentMovie.originalTitle ?: currentMovie.title,
              year = currentMovie.originalYear ?: currentMovie.year,
              isTv = false,
              tmdbId = currentMovie.tmdbId,
              currentPosterUrl = currentMovie.posterUrl ?: initialPosterUrl,
            )
          }
        }
        var titleLogoUrl by remember(videoId, currentMovie.logoUrl) {
          mutableStateOf(
            currentMovie.logoUrl ?: metadataRepository.getCachedTitleLogo(
              title = currentMovie.originalTitle ?: currentMovie.title,
              year = currentMovie.originalYear ?: currentMovie.year,
              isTv = false,
              tmdbId = currentMovie.tmdbId,
            ),
          )
        }
        LaunchedEffect(currentMovie.title, currentMovie.tmdbId, currentMovie.logoUrl) {
          if (titleLogoUrl.isNullOrBlank()) {
            titleLogoUrl = metadataRepository.fetchTitleLogo(
              title = currentMovie.originalTitle ?: currentMovie.title,
              year = currentMovie.originalYear ?: currentMovie.year,
              isTv = false,
              tmdbId = currentMovie.tmdbId,
            )
          }
        }
        val heroImageUrl = if (useClassicLandscapePoster) {
          backdropUrl
        } else {
          backdropUrl ?: alternatePortraitPoster ?: currentMovie.posterUrl
        }
        val heroHeight = when {
          isTv -> 340.dp
          isTablet && isLandscape -> 360.dp
          isTablet -> 540.dp
          else -> 480.dp
        }
        val isResumable = !currentMovie.isWatched &&
          currentMovie.progressPercentage > 0f &&
          currentMovie.video.duration > 0L
        val playLabel = remember(currentMovie, isResumable) {
          if (isResumable) {
            val watchedMs = (currentMovie.video.duration * (currentMovie.progressPercentage / 100f)).toLong()
            val remainingMin = ((currentMovie.video.duration - watchedMs) / 60_000L).coerceAtLeast(1L)
            "Resume · ${app.aryan447.mpvium.ui.streaming.components.formatRemainingDuration(remainingMin)} left"
          } else {
            "Play Movie"
          }
        }
        val metadataLine = remember(currentMovie) {
          (listOf("Movie") + currentMovie.genres.take(2)).joinToString(" · ")
        }
        val techSummaryLine = remember(currentMovie, showPosterRatings) {
          listOfNotNull(
            currentMovie.year?.takeIf { it.isNotBlank() },
            currentMovie.video.durationFormatted.takeIf { it.isNotBlank() && it != "0s" },
            if (showPosterRatings) {
              currentMovie.rating?.takeIf { it > 0f }?.let {
                "★ ${String.format(java.util.Locale.US, "%.1f", it)}"
              }
            } else {
              null
            },
          ).joinToString(" · ")
        }
        val techBadges = remember(currentMovie) {
          buildList {
            currentMovie.contentRating?.takeIf { it.isNotBlank() }?.let {
              add(app.aryan447.mpvium.ui.streaming.components.formatLaymanContentRating(it).uppercase())
            }
            val res = currentMovie.video.resolution.takeIf { it != "--" }?.substringBefore("@")
            if (!res.isNullOrBlank()) {
              add(
                when {
                  res.contains("2160") || res.contains("4K", ignoreCase = true) -> "4K"
                  res.contains("1080") || res.contains("720") -> "HD"
                  else -> res.uppercase()
                },
              )
            }
            if (currentMovie.video.sizeFormatted.isNotBlank()) {
              add(currentMovie.video.sizeFormatted)
            }
          }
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
                fallbackVideo = currentMovie.video,
                isSeries = false,
                title = currentMovie.title,
                metadataLine = metadataLine,
                playLabel = playLabel,
                onPlayClick = { MediaUtils.playFile(currentMovie.video, context, "movie_detail_play") },
                heroHeight = heroHeight,
                leadingActionIcon = if (currentMovie.isWatched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                leadingActionContentDescription = stringResource(R.string.mark_as_action),
                onLeadingActionClick = { markAsOpen = true },
                trailingActionIcon = if (isResumable) Icons.Filled.Replay else Icons.Outlined.AutoAwesome,
                trailingActionContentDescription = if (isResumable) "Start Over" else stringResource(R.string.fix_match),
                onTrailingActionClick = {
                  if (isResumable) {
                    coroutineScope.launch {
                      VideoWatchStatusOps.markVideo(
                        currentMovie.video,
                        app.aryan447.mpvium.utils.media.ManualWatchStatus.NEW,
                      )
                      MediaUtils.playFile(currentMovie.video, context, "movie_detail_start_over")
                    }
                  } else {
                    showMatchPicker = true
                  }
                },
                onMetadataClick = { showTechPreview = true },
                overview = currentMovie.overview,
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
                  text = currentMovie.title,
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
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                  onClick = { MediaUtils.playFile(currentMovie.video, context, "movie_detail_play") },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                  shape = RoundedCornerShape(32.dp),
                ) {
                  Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Play Movie",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  )
                }
              }
            }
          }

          // Lower Media Details section
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
              if (!showDetailPoster && !currentMovie.overview.isNullOrBlank()) {
                Text(
                  text = currentMovie.overview,
                  style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(bottom = 16.dp),
                )
              }
              Text(
                text = "Media Info",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 10.dp),
              )
              Surface(
                onClick = { showTechPreview = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = currentMovie.video.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val detailsLine = listOfNotNull(
                    currentMovie.video.resolution.takeIf { it != "--" },
                    currentMovie.video.durationFormatted.takeIf { it.isNotBlank() && it != "0s" },
                    currentMovie.video.sizeFormatted.takeIf { it.isNotBlank() },
                  ).joinToString(" · ")
                  if (detailsLine.isNotBlank()) {
                    Text(
                      text = detailsLine,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
        if (showTechPreview) {
          MediaTechPreviewSheet(
            video = currentMovie.video,
            title = currentMovie.title,
            onDismiss = { showTechPreview = false },
          )
        }
      }
    }

    pendingDeletion?.let { video ->
      DeleteConfirmationDialog(
        isOpen = true,
        onDismiss = { pendingDeletion = null },
        onConfirm = {
            coroutineScope.launch {
              val deletedTitle = movie?.title
              val deletedOriginalTitle = movie?.originalTitle
              PermissionUtils.StorageOps.deleteVideos(context, listOf(video))
              // Movie file is gone: drop its cached TMDB entry immediately.
              if (deletedTitle != null) {
                runCatching { metadataRepository.clearMovieMetadata(deletedTitle, deletedOriginalTitle) }
              }
              // Movie file is gone: drop its cached intro/recap windows too.
              runCatching { introSkipRepository.evictAll(listOfNotNull(video.displayName, deletedTitle)) }
              if (paneBack != null) {
                paneBack()
              } else if (backstack.size > 1) {
                backstack.removeLastOrNull()
              } else {
                (context as? android.app.Activity)?.finish()
              }
            }
        },
        itemType = "movie",
        itemCount = 1,
        itemNames = listOf(movie?.title ?: video.title),
      )
    }

    MarkAsDialog(
      isOpen = markAsOpen,
      selectedCount = 1,
      onDismiss = { markAsOpen = false },
      onSelect = { status ->
        markAsOpen = false
        val target = movie?.video
        if (target != null) {
          coroutineScope.launch(Dispatchers.IO) {
            val applied = VideoWatchStatusOps.markVideo(target, status)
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
              placeholder = { Text("Type movie name…") },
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
              text = if (matchQuery.isNotBlank()) "Search results for \"$matchQuery\" — pick the one that matches your movie." else "Type a name above and search.",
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
                        // Key the manual pick from the file's detected title/year.
                        // `movie` may already carry the TMDb display year, which
                        // would store the entry under a key the rescan prunes.
                        val selectedTarget = detectedMovie ?: movie
                        if (selectedTarget != null) {
                          coroutineScope.launch {
                            val enriched = withContext(Dispatchers.IO) {
                              metadataRepository.enrichMovie(
                                selectedTarget,
                                forceRefresh = true,
                                preferred = option,
                              )
                            }
                            movie = enriched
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
                val targetTitle = movie?.title
                if (targetTitle != null) {
                  metadataRepository.clearMovieMetadata(targetTitle)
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

    val currentMovieForSheet = movie
    if (currentMovieForSheet != null) {
      EditMetadataSheet(
        isOpen = showEditMetadataSheet,
        onDismiss = { showEditMetadataSheet = false },
        currentTitle = currentMovieForSheet.title,
        currentYear = currentMovieForSheet.year,
        currentPosterUrl = currentMovieForSheet.posterUrl,
        fallbackVideo = currentMovieForSheet.video,
        isSeries = false,
        onSave = { newTitle, newYear, posterUri, removePoster ->
          coroutineScope.launch(Dispatchers.IO) {
            val target = detectedMovie ?: currentMovieForSheet
            val cached = metadataRepository.getCachedMovieMetadata(target)
            val finalPosterPath = when {
              posterUri != null -> artworkStore.storeCustomArtwork(posterUri, keyHint = target.title)
              removePoster -> null
              else -> cached?.customPosterPath
            }
            val updated = metadataRepository.updateMovieOverrides(
              movie = target,
              customTitle = newTitle,
              customYear = newYear,
              customPosterPath = finalPosterPath,
            )
            withContext(Dispatchers.Main) {
              movie = updated
              showEditMetadataSheet = false
              MediaLibraryEvents.notifyChanged()
            }
          }
        },
        onResetToAutomatic = {
          coroutineScope.launch(Dispatchers.IO) {
            val target = detectedMovie ?: currentMovieForSheet
            val updated = metadataRepository.resetMovieOverrides(target)
            withContext(Dispatchers.Main) {
              movie = updated
              showEditMetadataSheet = false
              MediaLibraryEvents.notifyChanged()
            }
          }
        },
      )
      if (showCastCrewSheet) {
        CastCrewSheet(
          title = currentMovieForSheet.title,
          year = currentMovieForSheet.year,
          tmdbId = currentMovieForSheet.tmdbId,
          isTv = false,
          onDismiss = { showCastCrewSheet = false },
        )
      }
      if (showRelatedTitlesSheet) {
        RelatedTitlesSheet(
          title = currentMovieForSheet.title,
          year = currentMovieForSheet.year,
          tmdbId = currentMovieForSheet.tmdbId,
          isTv = false,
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
  val isMovie = option.mediaType.equals("movie", ignoreCase = true)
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
          isSeries = !isMovie,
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
            append(if (isMovie) "Movie" else "Show")
            option.releaseYear?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
