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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.extensions.InstalledExtension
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
object ExtensionsScreen : Screen {

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val haptic = LocalHapticFeedback.current
    val vm: ExtensionsViewModel = viewModel(
      factory = ExtensionsViewModel.factory(context.applicationContext as Application),
    )

    val extensions by vm.extensions.collectAsState()
    val addState by vm.addState.collectAsState()
    val refreshingIds by vm.refreshingIds.collectAsState()
    val feedbackMessage by vm.feedbackMessage.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var pendingRemoval by remember { mutableStateOf<InstalledExtension?>(null) }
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
          title = stringResource(R.string.extensions_title),
          actions = {
            FilledTonalButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                backstack.add(ExtensionCatalogScreen())
              },
              modifier = Modifier.padding(end = MaterialTheme.spacing.smaller),
            ) {
              Icon(
                imageVector = Icons.Filled.Explore,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.extensions_browse_catalogs))
            }
          },
        )
      },
      floatingActionButton = {
        val fabInteraction = remember { MutableInteractionSource() }
        ExtendedFloatingActionButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            vm.resetAddDialog()
            showAddDialog = true
          },
          interactionSource = fabInteraction,
          modifier = Modifier.tvFocusHighlight(
            shape = MaterialTheme.shapes.large,
            interactionSource = fabInteraction,
          ),
          icon = { Icon(Icons.Filled.Add, contentDescription = null) },
          text = { Text(stringResource(R.string.extensions_add)) },
        )
      },
    ) { innerPadding ->
      if (extensions.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.Center,
        ) {
          EmptyState(
            icon = Icons.Filled.Extension,
            title = stringResource(R.string.extensions_empty_title),
            message = stringResource(R.string.extensions_empty_message),
            actionLabel = stringResource(R.string.extensions_add),
            onAction = {
              vm.resetAddDialog()
              showAddDialog = true
            },
          )
        }
      } else {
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
              bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
          ) {
            items(extensions, key = { it.id }) { extension ->
              InstalledExtensionCard(
                extension = extension,
                isRefreshing = extension.id in refreshingIds,
                onOpenDetails = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  backstack.add(ExtensionDetailScreen(extension.id))
                },
                onBrowseCatalogs = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  backstack.add(ExtensionCatalogScreen(initialExtensionId = extension.id))
                },
                onToggleEnabled = { enabled ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  vm.toggleEnabled(extension.id, enabled)
                },
                onRefresh = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  vm.refreshExtension(extension.id)
                },
                onRequestRemove = {
                  pendingRemoval = extension
                },
              )
            }

            item {
              ThirdPartyExtensionNotice()
            }
          }
        }
      }
    }

    if (showAddDialog) {
      AddExtensionDialog(
        state = addState,
        onUrlChange = vm::updateUrlInput,
        onSubmit = {
          vm.previewOrInstall {
            showAddDialog = false
          }
        },
        onDismiss = {
          showAddDialog = false
          vm.resetAddDialog()
        },
      )
    }

    pendingRemoval?.let { target ->
      ConfirmDialog(
        title = stringResource(R.string.extensions_remove_title),
        subtitle = stringResource(R.string.extensions_remove_message, target.name),
        onConfirm = {
          vm.removeExtension(target.id)
          pendingRemoval = null
        },
        onCancel = { pendingRemoval = null },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledExtensionCard(
  extension: InstalledExtension,
  isRefreshing: Boolean,
  onOpenDetails: () -> Unit,
  onBrowseCatalogs: () -> Unit,
  onToggleEnabled: (Boolean) -> Unit,
  onRefresh: () -> Unit,
  onRequestRemove: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val shape = RoundedCornerShape(24.dp)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .tvFocusHighlight(shape = shape, interactionSource = interactionSource)
      .clip(shape)
      .clickable(interactionSource = interactionSource, indication = null, onClick = onOpenDetails),
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(MaterialTheme.spacing.medium),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
      ) {
        Surface(
          modifier = Modifier.size(48.dp),
          shape = RoundedCornerShape(12.dp),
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
              Icon(
                imageVector = Icons.Filled.Extension,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller),
          ) {
            Text(
              text = extension.name,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = stringResource(R.string.extensions_version_label, extension.version),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          if (extension.description.isNotBlank()) {
            Text(
              text = extension.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Switch(
          checked = extension.enabled,
          onCheckedChange = onToggleEnabled,
        )
      }

      if (extension.supportedResources.isNotEmpty() || extension.supportedTypes.isNotEmpty()) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          extension.supportedResources.forEach { res ->
            CapabilityBadge(label = res.wireName)
          }
          extension.supportedTypes.forEach { type ->
            CapabilityBadge(label = type, isType = true)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.smaller)) {
          if (extension.enabled && extension.browsableCatalogs.isNotEmpty()) {
            FilledTonalButton(onClick = onBrowseCatalogs) {
              Text(stringResource(R.string.extensions_browse))
            }
          }
          OutlinedButton(onClick = onOpenDetails) {
            Text(stringResource(R.string.extensions_details))
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onRefresh, enabled = !isRefreshing) {
            if (isRefreshing) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.extensions_refresh),
              )
            }
          }
          IconButton(onClick = onRequestRemove) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = stringResource(R.string.extensions_remove),
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ThirdPartyExtensionNotice() {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = stringResource(R.string.extensions_third_party_disclaimer),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(MaterialTheme.spacing.medium),
    )
  }
}

@Composable
internal fun CapabilityBadge(
  label: String,
  isType: Boolean = false,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (isType) {
      MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerHighest
    },
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (isType) {
        MaterialTheme.colorScheme.onTertiaryContainer
      } else {
        MaterialTheme.colorScheme.onSurfaceVariant
      },
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddExtensionDialog(
  state: AddExtensionUiState,
  onUrlChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onDismiss: () -> Unit,
) {
  BasicAlertDialog(onDismissRequest = onDismiss) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      color = AlertDialogDefaults.containerColor,
      tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
      Column(
        modifier = Modifier.padding(MaterialTheme.spacing.large),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
      ) {
        Text(
          text = stringResource(R.string.extensions_add_dialog_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = stringResource(R.string.extensions_add_dialog_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = stringResource(R.string.extensions_third_party_disclaimer),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
          value = state.urlInput,
          onValueChange = onUrlChange,
          label = { Text(stringResource(R.string.extensions_manifest_url_label)) },
          placeholder = { Text(stringResource(R.string.extensions_manifest_url_hint)) },
          singleLine = true,
          enabled = !state.isLoading,
          isError = state.error != null,
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(onDone = { onSubmit() }),
          modifier = Modifier.fillMaxWidth(),
        )

        state.error?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        state.preview?.let { preview ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(MaterialTheme.spacing.small),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = preview.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = stringResource(R.string.extensions_version_label, preview.version),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (preview.description.isNotBlank()) {
                Text(
                  text = preview.description,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                preview.supportedResources.forEach { CapabilityBadge(it.wireName) }
                preview.supportedTypes.forEach { CapabilityBadge(it, isType = true) }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(onClick = onDismiss, enabled = !state.isLoading) {
            Text(stringResource(R.string.generic_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(onClick = onSubmit, enabled = !state.isLoading) {
            if (state.isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (state.preview != null) {
                  stringResource(R.string.extensions_installing)
                } else {
                  stringResource(R.string.extensions_checking)
                },
              )
            } else {
              Text(
                text = if (state.preview != null) {
                  stringResource(R.string.extensions_install)
                } else {
                  stringResource(R.string.extensions_fetch_preview)
                },
              )
            }
          }
        }
      }
    }
  }
}
