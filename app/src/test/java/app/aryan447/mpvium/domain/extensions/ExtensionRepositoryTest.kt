package app.aryan447.mpvium.domain.extensions

import app.aryan447.mpvium.database.dao.ExtensionDao
import app.aryan447.mpvium.database.dao.SavedExtensionMediaDao
import app.aryan447.mpvium.database.entities.ExtensionEntity
import app.aryan447.mpvium.database.entities.SavedExtensionMediaEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionRepositoryTest {

  private class FakeExtensionDao : ExtensionDao {
    private val store = MutableStateFlow<Map<String, ExtensionEntity>>(emptyMap())

    override fun observeAll(): Flow<List<ExtensionEntity>> =
      store.map { it.values.sortedByDescending { e -> e.installedAt } }

    override fun observeEnabled(): Flow<List<ExtensionEntity>> =
      store.map { it.values.filter { e -> e.enabled }.sortedByDescending { e -> e.installedAt } }

    override suspend fun getAll(): List<ExtensionEntity> =
      store.value.values.sortedByDescending { it.installedAt }

    override suspend fun getById(id: String): ExtensionEntity? = store.value[id]

    override suspend fun upsert(entity: ExtensionEntity) {
      store.value = store.value + (entity.id to entity)
    }

    override suspend fun setEnabled(id: String, enabled: Boolean, updatedAt: Long) {
      val current = store.value[id] ?: return
      store.value = store.value + (id to current.copy(enabled = enabled, updatedAt = updatedAt))
    }

    override suspend fun deleteById(id: String) {
      store.value = store.value - id
    }
  }

  private class FakeSavedExtensionMediaDao : SavedExtensionMediaDao {
    private val store = MutableStateFlow<Map<String, SavedExtensionMediaEntity>>(emptyMap())

    override fun observeAll(): Flow<List<SavedExtensionMediaEntity>> =
      store.map { it.values.sortedByDescending { e -> e.savedAt } }

    override fun observeExists(compositeKey: String): Flow<Boolean> =
      store.map { compositeKey in it }

    override suspend fun upsert(entity: SavedExtensionMediaEntity) {
      store.value = store.value + (entity.compositeKey to entity)
    }

    override suspend fun deleteByKey(compositeKey: String) {
      store.value = store.value - compositeKey
    }
  }

  private class FakeProvider(
    private val manifestResult: () -> Result<InstalledExtension>,
    private val streamsResult: (InstalledExtension) -> Result<List<ExtensionStream>> = { Result.success(emptyList()) },
  ) : ExtensionProvider {
    override val providerType: ExtensionProviderType = ExtensionProviderType.STREMIO

    override suspend fun fetchManifest(manifestUrl: String): Result<InstalledExtension> = manifestResult()

    override suspend fun fetchCatalog(
      extension: InstalledExtension,
      catalog: ExtensionCatalog,
      skip: Int,
      search: String?,
      genre: String?,
    ): Result<List<ExtensionMediaItem>> = Result.success(emptyList())

    override suspend fun fetchMeta(
      extension: InstalledExtension,
      type: String,
      mediaId: String,
    ): Result<ExtensionMediaDetail> = Result.failure(UnsupportedOperationException())

    override suspend fun fetchStreams(
      extension: InstalledExtension,
      type: String,
      mediaId: String,
    ): Result<List<ExtensionStream>> = streamsResult(extension)
  }

  private val json = Json {
    isLenient = true
    ignoreUnknownKeys = true
  }

  @Test
  fun installEnableDisableRefreshAndRemove_persistsCorrectly() = runBlocking {
    val dao = FakeExtensionDao()
    var version = "1.0.0"
    val provider = FakeProvider(
      manifestResult = {
        Result.success(
          InstalledExtension(
            id = "org.demo",
            manifestUrl = "https://demo.example.com/manifest.json",
            baseUrl = "https://demo.example.com",
            name = "Demo Addon",
            version = version,
            supportedResources = listOf(ExtensionResource.CATALOG, ExtensionResource.STREAM),
            supportedTypes = listOf("movie"),
            installedAt = 100L,
            updatedAt = 100L,
          )
        )
      },
    )
    val repo = ExtensionRepository(dao, listOf(provider), DirectUrlStreamResolver(), json)

    val installed = repo.installFromUrl("https://demo.example.com/manifest.json").getOrThrow()
    assertEquals("1.0.0", installed.version)
    assertEquals(1, repo.observeExtensions().first().size)

    repo.setEnabled("org.demo", false)
    assertFalse(repo.getExtension("org.demo")!!.enabled)
    assertTrue(repo.observeEnabledExtensions().first().isEmpty())

    version = "1.1.0"
    val refreshed = repo.refreshExtension("org.demo").getOrThrow()
    assertEquals("1.1.0", refreshed.version)
    // Refresh preserves disabled state and original installedAt timestamp
    assertFalse(refreshed.enabled)
    assertEquals(100L, refreshed.installedAt)

    repo.removeExtension("org.demo")
    assertNull(repo.getExtension("org.demo"))
    assertTrue(repo.observeExtensions().first().isEmpty())
  }

  @Test
  fun fetchStreamsAcrossEnabled_isolatesPerExtensionFailures() = runBlocking {
    val dao = FakeExtensionDao()
    val workingExt = InstalledExtension(
      id = "org.ok",
      manifestUrl = "https://ok.example.com/manifest.json",
      baseUrl = "https://ok.example.com",
      name = "Working Addon",
      version = "1.0.0",
      enabled = true,
      supportedResources = listOf(ExtensionResource.STREAM),
      supportedTypes = listOf("movie"),
    )
    val failingExt = workingExt.copy(
      id = "org.fail",
      manifestUrl = "https://fail.example.com/manifest.json",
      baseUrl = "https://fail.example.com",
      name = "Failing Addon",
    )

    val provider = FakeProvider(
      manifestResult = { Result.failure(IllegalStateException()) },
      streamsResult = { ext ->
        if (ext.id == "org.ok") {
          Result.success(
            listOf(
              ExtensionStream(
                extensionId = ext.id,
                extensionName = ext.name,
                name = "1080p",
                description = "Direct",
                url = "https://cdn.example.com/video.mp4",
                playability = StreamPlayability.DIRECT_URL,
              )
            )
          )
        } else {
          Result.failure(RuntimeException("503 Unavailable"))
        }
      },
    )

    val repo = ExtensionRepository(dao, listOf(provider), DirectUrlStreamResolver(), json)
    repo.saveExtension(workingExt)
    repo.saveExtension(failingExt)

    val (streams, errors) = repo.fetchStreamsAcrossEnabled("movie", "tt123")
    assertEquals(1, streams.size)
    assertEquals(1, errors.size)
    assertTrue(errors.first().contains("Failing Addon"))
  }

  @Test
  fun saveAndRemoveFromLibrary_updatesObservedSavedMedia() = runBlocking {
    val dao = FakeExtensionDao()
    val savedDao = FakeSavedExtensionMediaDao()
    val repo = ExtensionRepository(dao, emptyList(), DirectUrlStreamResolver(), json, savedDao)

    val item = SavedExtensionMedia(
      extensionId = "org.demo",
      mediaType = "movie",
      mediaId = "pd_bbb",
      title = "Big Buck Bunny",
      releaseYear = 2008,
      rating = 7.5f,
    )

    assertFalse(repo.observeIsSavedInLibrary("org.demo", "movie", "pd_bbb").first())
    repo.saveToLibrary(item)
    assertTrue(repo.observeIsSavedInLibrary("org.demo", "movie", "pd_bbb").first())
    assertEquals(1, repo.observeSavedLibrary().first().size)
    assertEquals("Big Buck Bunny", repo.observeSavedLibrary().first().first().title)

    repo.removeFromLibrary("org.demo", "movie", "pd_bbb")
    assertFalse(repo.observeIsSavedInLibrary("org.demo", "movie", "pd_bbb").first())
    assertTrue(repo.observeSavedLibrary().first().isEmpty())
  }
}
