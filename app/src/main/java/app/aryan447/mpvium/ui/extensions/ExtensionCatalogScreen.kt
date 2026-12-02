package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.extensions.ExtensionMediaItem
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.browser.states.LoadingState
import app.aryan447.mpvium.ui.preferences.SettingsTopBar
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.serialization.Serializable

@Serializable
data class ExtensionCatalogScreen(
  val initialExtensionId: String? = null,
  val initialCatalogId: String? = null,
  val initialCatalogType: String? = null,
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val haptic = LocalHapticFeedback.current
    val isTv = LocalIsTv.current
    val vm: ExtensionCatalogViewModel = viewModel(
      key = "catalog_${initialExtensionId}_${initialCatalogId}_${initialCatalogType}",
      factory = ExtensionCatalogViewModel.factory(
        application = context.applicationContext as Application,
        initialExtensionId = initialExtensionId,
        initialCatalogId = initialCatalogId,
        initialCatalogType = initialCatalogType,
      ),
    )

    val state by vm.state.collectAsState()

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SettingsTopBar(
          title = state.selectedExtension?.name ?: stringResource(R.string.extensions_catalog_title),
        )
      },
    ) { innerPadding ->
      if (state.extensions.isEmpty() && !state.isLoading) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          EmptyState(
            icon = Icons.Filled.Extension,
            title = stringResource(R.string.extensions_catalog_no_addons_title),
            message = stringResource(R.string.extensions_catalog_no_addons_message),
          )
        }
        return@Scaffold
      }

      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        // Extension selector when multiple extensions provide catalogs
        if (state.extensions.size > 1) {
          LazyRow(
            contentPadding = PaddingValues(horizontal = MaterialTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            items(state.extensions, key = { it.id }) { ext ->
              FilterChip(
                selected = ext.id == state.selectedExtension?.id,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  vm.selectExtension(ext)
                },
                label = { Text(ext.name) },
              )
            }
          }
        }

        // Catalog selector
        val catalogs = state.selectedExtension?.catalogs.orEmpty()
        if (catalogs.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.extraSmall,
            ),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            items(catalogs, key = { "${it.type}:${it.id}" }) { catalog ->
              FilterChip(
                selected = catalog.id == state.selectedCatalog?.id && catalog.type == state.selectedCatalog?.type,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  vm.selectCatalog(catalog)
                },
                label = { Text("${catalog.name} (${catalog.type})") },
              )
            }
          }
        }

        // Search input if supported by selected catalog
        val selectedCatalog = state.selectedCatalog
        if (selectedCatalog?.supportsSearch == true) {
          OutlinedTextField(
            value = state.searchQuery,
            onValueChange = vm::updateSearchQuery,
            placeholder = { Text(stringResource(R.string.extensions_catalog_search_hint)) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = {
                    vm.updateSearchQuery("")
                    vm.submitSearch()
                  },
                ) {
                  Icon(Icons.Filled.Clear, contentDescription = null)
                }
              }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.submitSearch() }),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = MaterialTheme.spacing.medium, vertical = MaterialTheme.spacing.extraSmall),
          )
        }

        // Genre filter chips if advertised
        val genres = selectedCatalog?.genres.orEmpty()
        if (genres.isNotEmpty()) {
          LazyRow(
            contentPadding = PaddingValues(
              horizontal = MaterialTheme.spacing.medium,
              vertical = MaterialTheme.spacing.extraSmall,
            ),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            item {
              FilterChip(
                selected = state.selectedGenre == null,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  vm.selectGenre(null)
                },
                label = { Text(stringResource(R.string.extensions_catalog_all_genres)) },
              )
            }
            items(genres, key = { it }) { genre ->
              FilterChip(
                selected = state.selectedGenre == genre,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  vm.selectGenre(genre)
                },
                label = { Text(genre) },
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(MaterialTheme.spacing.extraSmall))

        when {
          state.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              LoadingState(
                icon = Icons.Filled.Movie,
                title = state.selectedCatalog?.name ?: stringResource(R.string.extensions_catalog_title),
                message = stringResource(R.string.extensions_streams_loading),
              )
            }
          }

          state.error != null && state.items.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              EmptyState(
                icon = Icons.Filled.Extension,
                title = stringResource(R.string.extensions_catalog_empty_title),
                message = state.error.orEmpty(),
                actionLabel = stringResource(R.string.extensions_retry),
                onAction = vm::reloadCatalog,
              )
            }
          }

          state.items.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              EmptyState(
                icon = Icons.Filled.Movie,
                title = stringResource(R.string.extensions_catalog_empty_title),
                message = stringResource(R.string.extensions_catalog_empty_message),
              )
            }
          }

          else -> {
            val minCellWidth = if (isTv) 150.dp else 116.dp
            LazyVerticalGrid(
              columns = GridCells.Adaptive(minSize = minCellWidth),
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(
                start = MaterialTheme.spacing.medium,
                end = MaterialTheme.spacing.medium,
                top = MaterialTheme.spacing.smaller,
                bottom = MaterialTheme.spacing.larger,
              ),
              horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
              verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
            ) {
              items(state.items, key = { "${it.type}:${it.id}" }) { item ->
                CatalogPosterCard(
                  item = item,
                  onClick = {
                    val extId = state.selectedExtension?.id ?: return@CatalogPosterCard
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    backstack.add(
                      ExtensionMediaDetailScreen(
                        extensionId = extId,
                        mediaType = item.type,
                        mediaId = item.id,
                        fallbackTitle = item.name,
                        fallbackPosterUrl = item.posterUrl,
                      )
                    )
                  },
                )
              }

              if (state.canLoadMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = MaterialTheme.spacing.small),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (state.isLoadingMore) {
                      CircularProgressIndicator()
                    } else {
                      OutlinedButton(onClick = vm::loadMore) {
                        Text(stringResource(R.string.extensions_load_more))
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CatalogPosterCard(
  item: ExtensionMediaItem,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val posterShape = RoundedCornerShape(14.dp)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .tvFocusHighlight(shape = posterShape, interactionSource = interactionSource)
      .clip(posterShape)
      .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .aspectRatio(2f / 3f),
      shape = posterShape,
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
    ) {
      StreamingImage(
        url = item.posterUrl,
        isSeries = item.type.equals("series", ignoreCase = true),
        contentDescription = item.name,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Text(
      text = item.name,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 2.dp),
    )
    val subtitle = listOfNotNull(
      item.releaseInfo,
      item.imdbRating?.let { "★ $it" },
    ).joinToString(" • ")
    if (subtitle.isNotBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 2.dp),
      )
    }
  }
}
