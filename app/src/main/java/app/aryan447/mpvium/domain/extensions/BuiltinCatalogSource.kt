package app.aryan447.mpvium.domain.extensions

/**
 * Built-in catalog and metadata descriptor backed by keyless Cinemeta (same metadata source
 * already used by [app.aryan447.mpvium.repository.wyzie.WyzieSearchRepository]), so users can
 * browse movies, series, search, and episodes without manually installing a catalog extension.
 */
object BuiltinCatalogSource {
  const val EXTENSION_ID = "app.aryan447.mpvium.builtin.catalog"

  private val defaultGenres = listOf(
    "Action",
    "Adventure",
    "Animation",
    "Comedy",
    "Crime",
    "Documentary",
    "Drama",
    "Family",
    "Fantasy",
    "Horror",
    "Mystery",
    "Romance",
    "Sci-Fi",
    "Thriller",
  )

  private val standardExtra = listOf(
    ExtensionCatalogExtra(name = "search", isRequired = false),
    ExtensionCatalogExtra(name = "genre", isRequired = false, options = defaultGenres),
    ExtensionCatalogExtra(name = "skip", isRequired = false),
  )

  val extension: InstalledExtension = InstalledExtension(
    id = EXTENSION_ID,
    providerType = ExtensionProviderType.STREMIO,
    manifestUrl = "https://v3-cinemeta.strem.io/manifest.json",
    baseUrl = "https://v3-cinemeta.strem.io",
    name = "Discover",
    version = "1.0.0",
    description = "Built-in movie and series catalog",
    enabled = true,
    supportedResources = listOf(ExtensionResource.CATALOG, ExtensionResource.META),
    supportedTypes = listOf("movie", "series"),
    catalogs = listOf(
      ExtensionCatalog(id = "top", type = "movie", name = "Popular Movies", extra = standardExtra),
      ExtensionCatalog(id = "top", type = "series", name = "Popular Series", extra = standardExtra),
      ExtensionCatalog(id = "imdbRating", type = "movie", name = "Featured Movies", extra = standardExtra),
      ExtensionCatalog(id = "imdbRating", type = "series", name = "Featured Series", extra = standardExtra),
    ),
    idPrefixes = listOf("tt"),
  )
}
