package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.aryan447.mpvium.domain.extensions.ExtensionRepository
import app.aryan447.mpvium.domain.extensions.InstalledExtension
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class AddExtensionUiState(
  val urlInput: String = "",
  val isLoading: Boolean = false,
  val preview: InstalledExtension? = null,
  val error: String? = null,
)

class ExtensionsViewModel(
  application: Application,
) : AndroidViewModel(application), KoinComponent {

  private val repository: ExtensionRepository by inject()

  val extensions: StateFlow<List<InstalledExtension>> = repository.observeExtensions()
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  private val _addState = MutableStateFlow(AddExtensionUiState())
  val addState: StateFlow<AddExtensionUiState> = _addState.asStateFlow()

  private val _refreshingIds = MutableStateFlow<Set<String>>(emptySet())
  val refreshingIds: StateFlow<Set<String>> = _refreshingIds.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  fun updateUrlInput(value: String) {
    _addState.update {
      it.copy(
        urlInput = value,
        preview = null,
        error = null,
      )
    }
  }

  fun resetAddDialog() {
    _addState.value = AddExtensionUiState()
  }

  fun previewOrInstall(onSuccess: () -> Unit) {
    val current = _addState.value
    if (current.isLoading) return

    val preview = current.preview
    if (preview != null) {
      viewModelScope.launch {
        _addState.update { it.copy(isLoading = true, error = null) }
        repository.saveExtension(preview)
        _addState.value = AddExtensionUiState()
        _feedbackMessage.value = "${preview.name} installed"
        onSuccess()
      }
      return
    }

    val url = current.urlInput.trim()
    if (url.isEmpty()) {
      _addState.update { it.copy(error = "Enter an add-on manifest URL") }
      return
    }

    viewModelScope.launch {
      _addState.update { it.copy(isLoading = true, error = null) }
      repository.previewManifest(url)
        .onSuccess { fetched ->
          _addState.update { it.copy(isLoading = false, preview = fetched, error = null) }
        }
        .onFailure { err ->
          _addState.update {
            it.copy(
              isLoading = false,
              preview = null,
              error = err.message ?: "Failed to fetch manifest",
            )
          }
        }
    }
  }

  fun toggleEnabled(id: String, enabled: Boolean) {
    viewModelScope.launch {
      repository.setEnabled(id, enabled)
    }
  }

  fun refreshExtension(id: String) {
    if (id in _refreshingIds.value) return
    viewModelScope.launch {
      _refreshingIds.update { it + id }
      repository.refreshExtension(id)
        .onSuccess { updated ->
          _feedbackMessage.value = "${updated.name} refreshed (v${updated.version})"
        }
        .onFailure { err ->
          _feedbackMessage.value = err.message ?: "Failed to refresh extension"
        }
      _refreshingIds.update { it - id }
    }
  }

  fun removeExtension(id: String) {
    viewModelScope.launch {
      repository.removeExtension(id)
    }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
          ExtensionsViewModel(application) as T
      }
  }
}
