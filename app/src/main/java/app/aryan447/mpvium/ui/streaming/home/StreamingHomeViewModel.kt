package app.aryan447.mpvium.ui.streaming.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.aryan447.mpvium.domain.audio.AudioCollectionsRepository
import app.aryan447.mpvium.domain.audio.model.ContinueListeningItem
import app.aryan447.mpvium.domain.media.model.VideoFolder
import app.aryan447.mpvium.domain.streaming.ContinueWatchingDismissals
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.preferences.PlayerPreferences
import app.aryan447.mpvium.repository.intro.IntroSkipRepository
import app.aryan447.mpvium.repository.subtitle.SubtitleProfileRepository
import app.aryan447.mpvium.domain.streaming.model.ContinueWatchingItem
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.domain.streaming.model.StreamingCategory
import app.aryan447.mpvium.utils.history.RecentlyPlayedOps
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject

data class StreamingHomeUiState(
  val isLoading: Boolean = true,
  val heroSeries: LocalSeries? = null,
  val continueWatching: List<ContinueWatchingItem> = emptyList(),
  val continueListening: List<ContinueListeningItem> = emptyList(),
  val series: List<LocalSeries> = emptyList(),
  val movies: List<LocalMovie> = emptyList(),
  val folders: List<VideoFolder> = emptyList(),
  val selectedCategory: StreamingCategory = StreamingCategory.ALL,
  val searchQuery: String = "",
  val isSearching: Boolean = false,
  val totalVideos: Int = 0,
)

class StreamingHomeViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val libraryIndexRepository: LibraryIndexRepository by inject(LibraryIndexRepository::class.java)
  private val metadataRepository: StreamingMetadataRepository by inject(StreamingMetadataRepository::class.java)
  private val introSkipRepository: IntroSkipRepository by inject(IntroSkipRepository::class.java)
  private val playerPreferences: PlayerPreferences by inject(PlayerPreferences::class.java)
  private val subtitleProfileRepository: SubtitleProfileRepository by inject(SubtitleProfileRepository::class.java)
  private val audioCollectionsRepository: AudioCollectionsRepository by inject(AudioCollectionsRepository::class.java)

  private val _uiState = MutableStateFlow(StreamingHomeUiState())
  val uiState: StateFlow<StreamingHomeUiState> = _uiState.asStateFlow()

  init {
    loadLibrary()
    // Stack behavior: the just-played item jumps to the front instantly,
    // ahead of the slower full-library rescan that follows on resume.
    viewModelScope.launch {
      RecentlyPlayedOps.observeLastPlayedPath().collect { path ->
        if (path.isNullOrBlank()) return@collect
        val now = System.currentTimeMillis()
        _uiState.update { state ->
          val index = state.continueWatching.indexOfFirst {
            it.video.path == path || it.video.uri.toString() == path
          }
          val reorderedContinueWatching = if (index <= 0) {
            state.continueWatching
          } else {
            state.continueWatching.toMutableList().apply {
              add(0, removeAt(index))
            }
          }

          var matchedSeries: LocalSeries? = null
          val updatedSeries = state.series.map { s ->
            val hasEpisode = s.seasons.values.any { eps ->
              eps.any { it.video.path == path || it.video.uri.toString() == path }
            }
            if (hasEpisode) {
              s.copy(lastPlayedTimestamp = now).also { matchedSeries = it }
            } else {
              s
            }
          }
          val updatedMovies = state.movies.map { m ->
            if (m.video.path == path || m.video.uri.toString() == path) {
              m.copy(lastPlayedTimestamp = now)
            } else {
              m
            }
          }

          if (
            reorderedContinueWatching === state.continueWatching &&
            matchedSeries == null &&
            updatedMovies == state.movies
          ) {
            state
          } else {
            state.copy(
              heroSeries = matchedSeries ?: state.heroSeries,
              continueWatching = reorderedContinueWatching,
              series = updatedSeries,
              movies = updatedMovies,
            )
          }
        }
      }
    }
    // Observe Continue Listening items from audio collections
    viewModelScope.launch {
      audioCollectionsRepository.continueListening.collect { items ->
        _uiState.update { it.copy(continueListening = items) }
      }
    }
    // The player notifies after its final position is persisted, which can
    // land after ON_RESUME. Reload then so remaining times reflect the
    // newly saved value instead of a stale pre-save read.
    viewModelScope.launch(Dispatchers.IO) {
      MediaLibraryEvents.changes.collectLatest {
        loadLibrary()
        audioCollectionsRepository.refresh()
      }
    }
  }

  fun refresh() {
    loadLibrary()
    viewModelScope.launch(Dispatchers.IO) {
      audioCollectionsRepository.refresh()
    }
  }

  fun removeFromContinueListening(item: ContinueListeningItem) {
    audioCollectionsRepository.dismissContinueListening(item)
  }

  /**
   * Removes a show or movie from Continue Watching immediately and persists
   * the dismissal across rescans. It reappears on its own if played again.
   */
  fun removeFromContinueWatching(item: ContinueWatchingItem) {
    val key = ContinueWatchingDismissals.keyFor(item)
    viewModelScope.launch(Dispatchers.IO) {
      runCatching { ContinueWatchingDismissals.dismiss(item) }
      _uiState.update { state ->
        state.copy(
          continueWatching = state.continueWatching.filterNot {
            ContinueWatchingDismissals.keyFor(it) == key
          },
        )
      }
    }
  }

  fun setCategory(category: StreamingCategory) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun setSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun setSearching(isSearching: Boolean) {
    _uiState.update { it.copy(isSearching = isSearching, searchQuery = if (!isSearching) "" else it.searchQuery) }
  }

  private fun loadLibrary() {
    viewModelScope.launch(Dispatchers.IO) {
      // Stale-while-revalidate: only show the full-screen loader on first
      // load. Refreshes (e.g. returning from the player) keep the current
      // list visible and swap in fresh data when the scan completes.
      val hasData = _uiState.value.series.isNotEmpty() || _uiState.value.movies.isNotEmpty()
      if (!hasData) {
        _uiState.update { it.copy(isLoading = true) }
      }

      try {
        val detected = libraryIndexRepository.getLibrary()

        // Evict cached TMDB entries for media that no longer exists, so the
        // disk cache only shrinks when a movie or a whole show is deleted.
        // Surviving entries are reused as-is with no re-scrape on app open.
        runCatching {
          metadataRepository.pruneStaleMetadata(
            presentSeriesIds = detected.series.map { it.id }.toSet(),
            presentMovieKeys = detected.movies.map {
              StreamingMetadataRepository.movieKeyFor(it.title, it.year)
            }.toSet(),
          )
        }
        // Drop cached intro/recap windows for deleted episodes/movies so the
        // intro disk cache only shrinks when its file is gone. Surviving
        // entries are reused offline with no re-fetch on app open.
        val presentIntroTitles = buildSet {
          detected.series.forEach { series ->
            series.seasons.values.forEach { episodes ->
              episodes.forEach { add(it.video.displayName) }
            }
          }
          detected.movies.forEach { add(it.video.displayName) }
        }
        runCatching {
          introSkipRepository.pruneStale(presentIntroTitles)
        }
        runCatching {
          subtitleProfileRepository.pruneStale(
            presentSeriesIds = detected.series.map { it.id }.toSet(),
            presentMovieKeys = detected.movies.map {
              StreamingMetadataRepository.movieKeyFor(it.title, it.year)
            }.toSet(),
          )
        }

        // Pick Hero banner: first in-progress series or highest episode count series
        val cachedSeries = detected.series.map { metadataRepository.applyCachedSeries(it) }
        val cachedMovies = detected.movies.map { metadataRepository.applyCachedMovie(it) }
        val seriesById = cachedSeries.associateBy { it.id }
        val movieByVideoId = cachedMovies.associateBy { it.video.id }
        val enrichedContinueWatching = detected.continueWatching.map { item ->
          if (item.isSeries) {
            val s = seriesById[item.seriesId]
            if (s != null) item.copy(title = s.title, posterUrl = s.posterUrl) else item
          } else {
            val m = movieByVideoId[item.video.id]
            if (m != null) item.copy(title = m.title, posterUrl = m.posterUrl) else item
          }
        }
        val hero = selectHeroSeries(cachedSeries)

        _uiState.update {
          it.copy(
            isLoading = false,
            heroSeries = hero,
            continueWatching = enrichedContinueWatching,
            series = cachedSeries,
            movies = cachedMovies,
            folders = detected.folders,
            totalVideos = detected.totalVideoCount,
          )
        }

        // Enrich series with TMDb posters & ratings in background
        enrichSeriesMetadata(detected.series, detected.movies)

        // Warm the intro/recap disk cache on unmetered connections so later
        // playback works offline. Already-cached titles are skipped with no
        // network call; misses stay memory-only and retry next app open.
        prefetchIntroWindows(presentIntroTitles)
      } catch (e: Exception) {
        Log.e("StreamingHomeViewModel", "Error loading library", e)
        _uiState.update { it.copy(isLoading = false) }
      }
    }
  }

  private fun enrichSeriesMetadata(seriesList: List<LocalSeries>, moviesList: List<LocalMovie>, forceRefresh: Boolean = false) {
    viewModelScope.launch(Dispatchers.IO) {
      val enrichedSeries = seriesList.map { series ->
        metadataRepository.enrichSeries(series, forceRefresh = forceRefresh)
      }
      val enrichedMovies = moviesList.map { movie ->
        metadataRepository.enrichMovie(movie, forceRefresh = forceRefresh)
      }

      _uiState.update { state ->
        if (state.series == enrichedSeries && state.movies == enrichedMovies) {
          return@update state
        }
        val seriesById = enrichedSeries.associateBy { it.id }
        val movieByVideoId = enrichedMovies.associateBy { it.video.id }
        val updatedHero = state.heroSeries?.let { seriesById[it.id] ?: it }
        val updatedContinueWatching = state.continueWatching.map { item ->
          if (item.isSeries) {
            val s = seriesById[item.seriesId]
            if (s != null) item.copy(title = s.title, posterUrl = s.posterUrl) else item
          } else {
            val m = movieByVideoId[item.video.id]
            if (m != null) item.copy(title = m.title, posterUrl = m.posterUrl) else item
          }
        }
        state.copy(
          heroSeries = updatedHero,
          series = enrichedSeries,
          movies = enrichedMovies,
          continueWatching = updatedContinueWatching,
        )
      }
    }
  }

  private fun prefetchIntroWindows(titles: Set<String>) {
    viewModelScope.launch(Dispatchers.IO) {
      runCatching {
        if (!playerPreferences.skipIntroEnabled.get()) {
          return@launch
        }
        if (!introSkipRepository.canPrefetch()) {
          Log.d("StreamingHomeViewModel", "Skipping intro prefetch: no unmetered connection")
          return@launch
        }
        introSkipRepository.prefetchAll(titles)
      }
    }
  }

  fun refreshMetadata() {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val detected = libraryIndexRepository.refresh(force = true)
        val cachedSeries = detected.series.map { metadataRepository.applyCachedSeries(it) }
        val cachedMovies = detected.movies.map { metadataRepository.applyCachedMovie(it) }
        val seriesById = cachedSeries.associateBy { it.id }
        val movieByVideoId = cachedMovies.associateBy { it.video.id }
        val enrichedContinueWatching = detected.continueWatching.map { item ->
          if (item.isSeries) {
            val s = seriesById[item.seriesId]
            if (s != null) item.copy(title = s.title, posterUrl = s.posterUrl) else item
          } else {
            val m = movieByVideoId[item.video.id]
            if (m != null) item.copy(title = m.title, posterUrl = m.posterUrl) else item
          }
        }
        _uiState.update {
          it.copy(
            heroSeries = selectHeroSeries(cachedSeries),
            continueWatching = enrichedContinueWatching,
            series = cachedSeries,
            movies = cachedMovies,
            folders = detected.folders,
            totalVideos = detected.totalVideoCount,
          )
        }
        enrichSeriesMetadata(detected.series, detected.movies, forceRefresh = true)
      } catch (e: Exception) {
        Log.e("StreamingHomeViewModel", "Error refreshing library", e)
      }
    }
  }

  /**
   * Picks the featured hero series, preferring the most recently played show,
   * then an in-progress show, and finally the first detected series.
   */
  private fun selectHeroSeries(series: List<LocalSeries>): LocalSeries? =
    series
      .filter { it.lastPlayedTimestamp > 0L || (it.lastWatchedEpisode != null && !it.lastWatchedEpisode.isWatched) }
      .maxByOrNull { it.lastPlayedTimestamp }
      ?: series.firstOrNull()

  companion object {
    fun factory(application: Application) = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return StreamingHomeViewModel(application) as T
      }
    }
  }
}
