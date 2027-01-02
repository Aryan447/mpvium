package app.aryan447.mpvium.ui.streaming.titles

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.domain.streaming.MovieLibraryClassifier
import app.aryan447.mpvium.domain.streaming.StreamingMetadataRepository
import app.aryan447.mpvium.domain.streaming.model.LocalMovie
import app.aryan447.mpvium.domain.streaming.model.LocalSeries
import app.aryan447.mpvium.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.inject

data class TitlesUiState(
  val isLoading: Boolean = true,
  val seriesList: List<LocalSeries> = emptyList(),
  val movieList: List<LocalMovie> = emptyList(),
)

/**
 * Holds Titles tab library state across tab switches so navigating between
 * Home and Titles renders immediately without rescanning or re-enriching.
 */
class TitlesViewModel(
  application: Application,
) : AndroidViewModel(application) {

  private val libraryIndexRepository: LibraryIndexRepository by inject(LibraryIndexRepository::class.java)
  private val metadataRepository: StreamingMetadataRepository by inject(StreamingMetadataRepository::class.java)

  private val _uiState = MutableStateFlow(TitlesUiState())
  val uiState: StateFlow<TitlesUiState> = _uiState.asStateFlow()

  private var lastIsTv: Boolean = false
  private var hasRequestedInitialLoad: Boolean = false

  init {
    viewModelScope.launch(Dispatchers.IO) {
      MediaLibraryEvents.changes.collectLatest {
        if (hasRequestedInitialLoad) {
          loadLibrary(isTv = lastIsTv, force = false)
        }
      }
    }
  }

  fun ensureLoaded(isTv: Boolean) {
    if (hasRequestedInitialLoad && lastIsTv == isTv) return
    lastIsTv = isTv
    hasRequestedInitialLoad = true
    loadLibrary(isTv = isTv, force = false)
  }

  fun refresh(isTv: Boolean, force: Boolean = false) {
    lastIsTv = isTv
    hasRequestedInitialLoad = true
    loadLibrary(isTv = isTv, force = force)
  }

  fun removeMovie(videoId: Long) {
    removeItems(movieVideoIds = setOf(videoId), seriesIds = emptySet())
  }

  fun removeItems(
    movieVideoIds: Set<Long>,
    seriesIds: Set<String>,
  ) {
    if (movieVideoIds.isEmpty() && seriesIds.isEmpty()) return
    _uiState.update { state ->
      state.copy(
        movieList = if (movieVideoIds.isEmpty()) state.movieList else state.movieList.filterNot { it.video.id in movieVideoIds },
        seriesList = if (seriesIds.isEmpty()) state.seriesList else state.seriesList.filterNot { it.id in seriesIds },
      )
    }
  }

  private fun loadLibrary(isTv: Boolean, force: Boolean) {
    viewModelScope.launch(Dispatchers.IO) {
      val hasData = _uiState.value.seriesList.isNotEmpty() || _uiState.value.movieList.isNotEmpty()
      if (!hasData) {
        _uiState.update { it.copy(isLoading = true) }
      }

      try {
        val detected = libraryIndexRepository.getLibrary(force = force)
        val libraryMovies = detected.movies.filter { MovieLibraryClassifier.isMovieLibraryItem(it, isTv = isTv) }

        runCatching {
          metadataRepository.pruneStaleMetadata(
            presentSeriesIds = detected.series.map { it.id }.toSet(),
            presentMovieKeys = detected.movies.map {
              StreamingMetadataRepository.movieKeyFor(it.title, it.year)
            }.toSet(),
          )
        }

        val cachedSeries = detected.series.map { metadataRepository.applyCachedSeries(it) }
        val cachedMovies = libraryMovies.map { metadataRepository.applyCachedMovie(it) }
        _uiState.update {
          it.copy(
            isLoading = false,
            seriesList = cachedSeries,
            movieList = cachedMovies,
          )
        }

        val enrichedSeries = detected.series.map { metadataRepository.enrichSeries(it) }
        val enrichedMovies = libraryMovies.map { metadataRepository.enrichMovie(it) }
        _uiState.update { state ->
          if (state.seriesList == enrichedSeries && state.movieList == enrichedMovies) {
            state
          } else {
            state.copy(seriesList = enrichedSeries, movieList = enrichedMovies)
          }
        }
      } catch (e: Exception) {
        Log.e("TitlesViewModel", "Error loading titles library", e)
        _uiState.update { it.copy(isLoading = false) }
      }
    }
  }

  companion object {
    fun factory(application: Application) = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return TitlesViewModel(application) as T
      }
    }
  }
}
