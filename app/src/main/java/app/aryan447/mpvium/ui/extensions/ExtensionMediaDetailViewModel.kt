package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.aryan447.mpvium.domain.extensions.ExtensionEpisode
import app.aryan447.mpvium.domain.extensions.ExtensionMediaDetail
import app.aryan447.mpvium.domain.extensions.ExtensionRepository
import app.aryan447.mpvium.domain.extensions.ExtensionStream
import app.aryan447.mpvium.domain.extensions.SavedExtensionMedia
import app.aryan447.mpvium.domain.extensions.StreamResolutionResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class ExtensionMediaDetailUiState(
  val title: String = "",
  val posterUrl: String? = null,
  val detail: ExtensionMediaDetail? = null,
  val isLoadingMeta: Boolean = true,
  val metaError: String? = null,
  val selectedSeason: Int? = null,
  val selectedEpisode: ExtensionEpisode? = null,
  val streams: List<ExtensionStream> = emptyList(),
  val isLoadingStreams: Boolean = false,
  val resolvingStreamKey: String? = null,
  val streamErrors: List<String> = emptyList(),
  val isSavedInLibrary: Boolean = false,
  val feedbackMessage: String? = null,
)

class ExtensionMediaDetailViewModel(
  application: Application,
  private val extensionId: String,
  private val mediaType: String,
  private val mediaId: String,
  fallbackTitle: String,
  fallbackPosterUrl: String?,
) : AndroidViewModel(application), KoinComponent {

  private val repository: ExtensionRepository by inject()

  private val _state = MutableStateFlow(
    ExtensionMediaDetailUiState(
      title = fallbackTitle,
      posterUrl = fallbackPosterUrl,
    )
  )
  val state: StateFlow<ExtensionMediaDetailUiState> = _state.asStateFlow()

  private var streamsJob: Job? = null
  private var resolveJob: Job? = null

  init {
    viewModelScope.launch {
      repository.observeIsSavedInLibrary(extensionId, mediaType, mediaId).collect { saved ->
        _state.update { it.copy(isSavedInLibrary = saved) }
      }
    }
    loadMetaAndInitialStreams()
  }

  fun toggleSavedInLibrary() {
    viewModelScope.launch {
      val current = _state.value
      if (current.isSavedInLibrary) {
        repository.removeFromLibrary(extensionId, mediaType, mediaId)
        _state.update { it.copy(feedbackMessage = "Removed from Library") }
      } else {
        val detail = current.detail
        val year = detail?.releaseInfo?.take(4)?.toIntOrNull()
        val rating = detail?.imdbRating?.toFloatOrNull()
        repository.saveToLibrary(
          SavedExtensionMedia(
            extensionId = extensionId,
            mediaType = mediaType,
            mediaId = mediaId,
            title = current.title.ifBlank { mediaId },
            posterUrl = detail?.posterUrl ?: current.posterUrl,
            backdropUrl = detail?.backgroundUrl,
            releaseYear = year,
            rating = rating,
          )
        )
        _state.update { it.copy(feedbackMessage = "Saved to Library") }
      }
    }
  }

  fun loadMetaAndInitialStreams() {
    viewModelScope.launch {
      _state.update { it.copy(isLoadingMeta = true, metaError = null) }
      val ext = repository.getExtension(extensionId)
      if (ext == null) {
        _state.update {
          it.copy(
            isLoadingMeta = false,
            metaError = "Extension is no longer installed",
          )
        }
        return@launch
      }

      if (ext.supportsMeta) {
        repository.fetchMeta(ext, mediaType, mediaId)
          .onSuccess { detail ->
            val seasons = detail.episodes.mapNotNull { it.season }.distinct().sorted()
            val firstSeason = seasons.firstOrNull()
            val firstEpisode = if (detail.episodes.isNotEmpty()) {
              detail.episodes.firstOrNull { firstSeason == null || it.season == firstSeason }
                ?: detail.episodes.first()
            } else {
              null
            }
            _state.update {
              it.copy(
                title = detail.name,
                posterUrl = detail.posterUrl ?: it.posterUrl,
                detail = detail,
                isLoadingMeta = false,
                selectedSeason = firstSeason,
                selectedEpisode = firstEpisode,
              )
            }
            val targetId = firstEpisode?.id ?: mediaId
            loadStreamsForId(targetId)
          }
          .onFailure { err ->
            _state.update {
              it.copy(
                isLoadingMeta = false,
                metaError = err.message ?: "Failed to load metadata",
              )
            }
            // Still try to fetch streams for the title directly if meta failed
            loadStreamsForId(mediaId)
          }
      } else {
        _state.update { it.copy(isLoadingMeta = false) }
        loadStreamsForId(mediaId)
      }
    }
  }

  fun selectSeason(season: Int) {
    val episodes = _state.value.detail?.episodes.orEmpty()
    val firstInSeason = episodes.firstOrNull { it.season == season }
    _state.update {
      it.copy(
        selectedSeason = season,
        selectedEpisode = firstInSeason,
      )
    }
    firstInSeason?.let { loadStreamsForId(it.id) }
  }

  fun selectEpisode(episode: ExtensionEpisode) {
    _state.update { it.copy(selectedEpisode = episode) }
    loadStreamsForId(episode.id)
  }

  fun refreshStreams() {
    val targetId = _state.value.selectedEpisode?.id ?: mediaId
    loadStreamsForId(targetId)
  }

  private fun loadStreamsForId(targetId: String) {
    streamsJob?.cancel()
    streamsJob = viewModelScope.launch {
      _state.update {
        it.copy(
          isLoadingStreams = true,
          streams = emptyList(),
          streamErrors = emptyList(),
        )
      }
      val (streams, errors) = repository.fetchStreamsAcrossEnabled(
        type = mediaType,
        mediaId = targetId,
        preferredExtensionId = extensionId,
      )
      _state.update {
        it.copy(
          streams = streams,
          isLoadingStreams = false,
          streamErrors = errors,
        )
      }
    }
  }

  fun streamKey(stream: ExtensionStream): String =
    "${stream.extensionId}:${stream.url ?: stream.infoHash ?: stream.externalUrl ?: stream.ytId}:${stream.fileIdx}:${stream.name}:${stream.description}"

  fun resolveAndPlay(
    stream: ExtensionStream,
    onPlayable: (StreamResolutionResult.Playable) -> Unit,
  ) {
    val key = streamKey(stream)
    resolveJob?.cancel()
    resolveJob = viewModelScope.launch {
      _state.update { it.copy(resolvingStreamKey = key) }
      val episode = _state.value.selectedEpisode
      val displayTitle = if (episode != null) {
        val code = buildString {
          episode.season?.let { append("S${it.toString().padStart(2, '0')}") }
          episode.episode?.let { append("E${it.toString().padStart(2, '0')}") }
        }
        listOfNotNull(_state.value.title, code.takeIf { it.isNotEmpty() }, episode.title)
          .joinToString(" • ")
      } else {
        _state.value.title
      }

      when (val result = repository.resolveStream(stream, displayTitle)) {
        is StreamResolutionResult.Playable -> {
          _state.update { it.copy(resolvingStreamKey = null) }
          onPlayable(result)
        }
        is StreamResolutionResult.Unsupported -> {
          _state.update { it.copy(resolvingStreamKey = null, feedbackMessage = result.reason) }
        }
      }
    }
  }

  fun clearFeedback() {
    _state.update { it.copy(feedbackMessage = null) }
  }

  companion object {
    fun factory(
      application: Application,
      extensionId: String,
      mediaType: String,
      mediaId: String,
      fallbackTitle: String,
      fallbackPosterUrl: String?,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
          ExtensionMediaDetailViewModel(
            application = application,
            extensionId = extensionId,
            mediaType = mediaType,
            mediaId = mediaId,
            fallbackTitle = fallbackTitle,
            fallbackPosterUrl = fallbackPosterUrl,
          ) as T
      }
  }
}
