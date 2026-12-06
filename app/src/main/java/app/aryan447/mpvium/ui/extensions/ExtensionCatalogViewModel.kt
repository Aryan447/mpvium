package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.aryan447.mpvium.domain.extensions.BuiltinCatalogSource
import app.aryan447.mpvium.domain.extensions.ExtensionCatalog
import app.aryan447.mpvium.domain.extensions.ExtensionMediaItem
import app.aryan447.mpvium.domain.extensions.ExtensionRepository
import app.aryan447.mpvium.domain.extensions.InstalledExtension
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class ExtensionCatalogUiState(
  val extensions: List<InstalledExtension> = emptyList(),
  val selectedExtension: InstalledExtension? = null,
  val selectedCatalog: ExtensionCatalog? = null,
  val selectedGenre: String? = null,
  val searchQuery: String = "",
  val items: List<ExtensionMediaItem> = emptyList(),
  val isLoading: Boolean = false,
  val isLoadingMore: Boolean = false,
  val canLoadMore: Boolean = false,
  val error: String? = null,
)

class ExtensionCatalogViewModel(
  application: Application,
  private val initialExtensionId: String?,
  private val initialCatalogId: String?,
  private val initialCatalogType: String?,
) : AndroidViewModel(application), KoinComponent {

  private val repository: ExtensionRepository by inject()

  private val _state = MutableStateFlow(ExtensionCatalogUiState(isLoading = true))
  val state: StateFlow<ExtensionCatalogUiState> = _state.asStateFlow()

  private var loadJob: Job? = null
  private var initialized = false

  init {
    viewModelScope.launch {
      repository.observeEnabledExtensions().collect { enabled ->
        val userBrowsable = enabled.filter {
          it.browsableCatalogs.isNotEmpty() || it.catalogs.any { c -> c.supportsSearch }
        }
        val browsable = userBrowsable + BuiltinCatalogSource.extension
        if (!initialized) {
          initialized = true
          val initialExt = browsable.firstOrNull { it.id == initialExtensionId } ?: browsable.firstOrNull()
          val initialCat = initialExt?.let { ext ->
            ext.catalogs.firstOrNull {
              it.id == initialCatalogId && (initialCatalogType == null || it.type == initialCatalogType)
            } ?: ext.browsableCatalogs.firstOrNull() ?: ext.catalogs.firstOrNull()
          }
          _state.update {
            it.copy(
              extensions = browsable,
              selectedExtension = initialExt,
              selectedCatalog = initialCat,
              isLoading = false,
            )
          }
          if (initialExt != null && initialCat != null && !initialCat.searchRequired) {
            reloadCatalog()
          }
        } else {
          _state.update { current ->
            val currentExt = browsable.firstOrNull { it.id == current.selectedExtension?.id }
              ?: browsable.firstOrNull()
            current.copy(
              extensions = browsable,
              selectedExtension = currentExt,
            )
          }
        }
      }
    }
  }

  fun selectExtension(extension: InstalledExtension) {
    val firstCat = extension.browsableCatalogs.firstOrNull() ?: extension.catalogs.firstOrNull()
    _state.update {
      it.copy(
        selectedExtension = extension,
        selectedCatalog = firstCat,
        selectedGenre = null,
        searchQuery = "",
        items = emptyList(),
        error = null,
      )
    }
    if (firstCat != null && !firstCat.searchRequired) {
      reloadCatalog()
    }
  }

  fun selectCatalog(catalog: ExtensionCatalog) {
    _state.update {
      it.copy(
        selectedCatalog = catalog,
        selectedGenre = null,
        items = emptyList(),
        error = null,
      )
    }
    if (!catalog.searchRequired || _state.value.searchQuery.isNotBlank()) {
      reloadCatalog()
    }
  }

  fun selectGenre(genre: String?) {
    _state.update { it.copy(selectedGenre = genre) }
    reloadCatalog()
  }

  fun updateSearchQuery(query: String) {
    _state.update { it.copy(searchQuery = query) }
  }

  fun submitSearch() {
    reloadCatalog()
  }

  fun reloadCatalog() {
    val ext = _state.value.selectedExtension ?: return
    val cat = _state.value.selectedCatalog ?: return
    val query = _state.value.searchQuery.trim().takeIf { it.isNotEmpty() }
    val genre = _state.value.selectedGenre

    if (cat.searchRequired && query == null) {
      _state.update { it.copy(items = emptyList(), isLoading = false, error = null) }
      return
    }

    loadJob?.cancel()
    loadJob = viewModelScope.launch {
      _state.update { it.copy(isLoading = true, error = null, items = emptyList()) }
      repository.fetchCatalog(
        extension = ext,
        catalog = cat,
        skip = 0,
        search = query,
        genre = genre,
      ).onSuccess { items ->
        _state.update {
          it.copy(
            items = items,
            isLoading = false,
            canLoadMore = cat.supportsSkip && items.isNotEmpty(),
            error = null,
          )
        }
      }.onFailure { err ->
        _state.update {
          it.copy(
            isLoading = false,
            error = err.message ?: "Failed to load catalog",
          )
        }
      }
    }
  }

  fun loadMore() {
    val current = _state.value
    if (current.isLoading || current.isLoadingMore || !current.canLoadMore) return
    val ext = current.selectedExtension ?: return
    val cat = current.selectedCatalog ?: return
    val query = current.searchQuery.trim().takeIf { it.isNotEmpty() }

    viewModelScope.launch {
      _state.update { it.copy(isLoadingMore = true) }
      repository.fetchCatalog(
        extension = ext,
        catalog = cat,
        skip = current.items.size,
        search = query,
        genre = current.selectedGenre,
      ).onSuccess { nextItems ->
        val existingIds = current.items.mapTo(HashSet()) { "${it.type}:${it.id}" }
        val uniqueNew = nextItems.filter { "${it.type}:${it.id}" !in existingIds }
        _state.update {
          it.copy(
            items = it.items + uniqueNew,
            isLoadingMore = false,
            canLoadMore = uniqueNew.isNotEmpty(),
          )
        }
      }.onFailure {
        _state.update { it.copy(isLoadingMore = false) }
      }
    }
  }

  companion object {
    fun factory(
      application: Application,
      initialExtensionId: String?,
      initialCatalogId: String?,
      initialCatalogType: String?,
    ): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
          ExtensionCatalogViewModel(
            application = application,
            initialExtensionId = initialExtensionId,
            initialCatalogId = initialCatalogId,
            initialCatalogType = initialCatalogType,
          ) as T
      }
  }
}
