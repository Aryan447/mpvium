package app.aryan447.mpvium.ui.extensions

import android.app.Application
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.extensions.ExtensionUrlValidator
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.components.ConfirmDialog
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.preferences.SettingsTopBar
import app.aryan447.mpvium.ui.streaming.components.StreamingImage
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.tvFocusHighlight
import kotlinx.serialization.Serializable

@Serializable
data class ExtensionDetailScreen(
  val extensionId: String,
) : Screen {

  @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val vm: ExtensionsViewModel = viewModel(
      factory = ExtensionsViewModel.factory(context.applicationContext as Application),
    )

    val extensions by vm.extensions.collectAsState()
    val refreshingIds by vm.refreshingIds.collectAsState()
    val feedbackMessage by vm.feedbackMessage.collectAsState()
    val extension = remember(extensions, extensionId) {
      extensions.firstOrNull { it.id == extensionId }
    }

    var showRemoveConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
      feedbackMessage?.let { msg ->
        snackbarHostState.showSnackbar(msg)
        vm.clearFeedback()
      }
    }

    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        SettingsTopBar(
          title = extension?.name ?: stringResource(R.string.extensions_details),
        )
      },
    ) { innerPadding ->
      if (extension == null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          EmptyState(
            icon = Icons.Filled.Extension,
            title = stringResource(R.string.extensions_not_found),
            message = stringResource(R.string.extensions_empty_message),
          )
        }
        return@Scaffold
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 920.dp),
          contentPadding = PaddingValues(
            start = MaterialTheme.spacing.medium,
            end = MaterialTheme.spacing.medium,
            top = MaterialTheme.spacing.small,
            bottom = MaterialTheme.spacing.larger,
          ),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
        ) {
          item {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            ) {
              Column(
                modifier = Modifier.padding(MaterialTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
                ) {
                  Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  ) {
                    if (!extension.logoUrl.isNullOrBlank()) {
                      StreamingImage(
                        url = extension.logoUrl,
                        contentDescription = extension.name,
                        modifier = Modifier.fillMaxSize(),
                      )
                    } else {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      }
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = extension.name,
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${extension.id} • ${stringResource(R.string.extensions_version_label, extension.version)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = extension.enabled,
                    onCheckedChange = { vm.toggleEnabled(extension.id, it) },
                  )
                }

                if (extension.description.isNotBlank()) {
                  Text(
                    text = extension.description,
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }

                Text(
                  text = "${stringResource(R.string.extensions_manifest_label)}: ${ExtensionUrlValidator.redactForLog(extension.manifestUrl)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller)) {
                  FilledTonalButton(
                    onClick = { vm.refreshExtension(extension.id) },
                    enabled = extension.id !in refreshingIds,
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.extensions_refresh))
                  }
                  OutlinedButton(onClick = { showRemoveConfirm = true }) {
                    Icon(
                      Icons.Filled.Delete,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.extensions_remove), color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }

          if (extension.supportedResources.isNotEmpty() || extension.supportedTypes.isNotEmpty()) {
            item {
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(MaterialTheme.spacing.medium),
                  verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
                ) {
                  if (extension.supportedResources.isNotEmpty()) {
                    Text(
                      text = stringResource(R.string.extensions_resources_label),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      extension.supportedResources.forEach { CapabilityBadge(it.wireName) }
                    }
                  }
                  if (extension.supportedTypes.isNotEmpty()) {
                    Text(
                      text = stringResource(R.string.extensions_types_label),
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      extension.supportedTypes.forEach { CapabilityBadge(it, isType = true) }
                    }
                  }
                }
              }
            }
          }

          if (extension.catalogs.isNotEmpty()) {
            item {
              Text(
                text = stringResource(R.string.extensions_catalogs_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            items(extension.catalogs, key = { "${it.type}:${it.id}" }) { catalog ->
              val interactionSource = remember { MutableInteractionSource() }
              val shape = RoundedCornerShape(20.dp)
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .tvFocusHighlight(shape = shape, interactionSource = interactionSource)
                  .clip(shape)
                  .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = extension.enabled && !catalog.searchRequired,
                  ) {
                    backstack.add(
                      ExtensionCatalogScreen(
                        initialExtensionId = extension.id,
                        initialCatalogId = catalog.id,
                        initialCatalogType = catalog.type,
                      )
                    )
                  },
                shape = shape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                Row(
                  modifier = Modifier.padding(MaterialTheme.spacing.medium),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = catalog.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = "${catalog.type} • ${catalog.id}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (extension.enabled && !catalog.searchRequired) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (showRemoveConfirm) {
        ConfirmDialog(
          title = stringResource(R.string.extensions_remove_title),
          subtitle = stringResource(R.string.extensions_remove_message, extension.name),
          onConfirm = {
            vm.removeExtension(extension.id)
            showRemoveConfirm = false
            backstack.removeLastOrNull()
          },
          onCancel = { showRemoveConfirm = false },
        )
      }
    }
  }
}
