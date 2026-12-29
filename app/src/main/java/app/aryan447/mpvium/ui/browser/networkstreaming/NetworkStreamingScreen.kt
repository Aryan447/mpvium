package app.aryan447.mpvium.ui.browser.networkstreaming

import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SignalWifiConnectedNoInternet4
import androidx.compose.material.icons.rounded.SignalWifiStatusbarConnectedNoInternet4
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.network.NetworkConnection
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.browser.components.BrowserTopBar
import app.aryan447.mpvium.ui.browser.cards.NetworkConnectionCard
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.rememberTvTextFieldState
import app.aryan447.mpvium.ui.utils.tvTextFieldControl
import app.aryan447.mpvium.ui.browser.dialogs.AddConnectionSheet
import app.aryan447.mpvium.ui.browser.dialogs.EditConnectionSheet
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.preferences.PreferencesScreen
import app.aryan447.mpvium.ui.theme.GlassKind
import app.aryan447.mpvium.ui.theme.LocalGlass
import app.aryan447.mpvium.ui.theme.glassBackdropSource
import app.aryan447.mpvium.ui.theme.glassChrome
import app.aryan447.mpvium.ui.theme.glassFrostColor
import app.aryan447.mpvium.ui.theme.glassIsDark
import app.aryan447.mpvium.ui.theme.glassSurfaceStyle
import app.aryan447.mpvium.ui.theme.rememberGlassBackdrop
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.utils.media.MediaUtils
import app.aryan447.mpvium.utils.media.StreamLinkOps
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import app.aryan447.mpvium.preferences.FolderViewMode

@Serializable
object NetworkStreamingScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    val viewModel: NetworkStreamingViewModel =
      viewModel(factory = NetworkStreamingViewModel.factory(context.applicationContext as android.app.Application))

    val connections by viewModel.connections.collectAsState()
    val connectionStatuses by viewModel.connectionStatuses.collectAsState()
    val browserPreferences = koinInject<app.aryan447.mpvium.preferences.BrowserPreferences>()
    val isTv = LocalIsTv.current
    var showAddSheet by remember { mutableStateOf(false) }
    var editingConnection by remember { mutableStateOf<NetworkConnection?>(null) }
    val navigationBarHeight = app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight.current

    // LazyList state for scroll tracking
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    // Track scroll direction to show/hide FAB
    var previousFirstVisibleItemIndex by remember { mutableIntStateOf(0) }
    var previousFirstVisibleItemScrollOffset by remember { mutableIntStateOf(0) }

    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

    val isFabVisible by remember {
      derivedStateOf {
        // Always visible on TV to prevent remote D-pad focus loss on scroll
        if (isTv) return@derivedStateOf true

        val currentIndex = listState.firstVisibleItemIndex
        val currentOffset = listState.firstVisibleItemScrollOffset

        // Show FAB when at the top
        if (currentIndex == 0 && currentOffset == 0) {
          true
        } else {
          // Show when scrolling up, hide when scrolling down
          val isScrollingUp = currentIndex < previousFirstVisibleItemIndex ||
            (currentIndex == previousFirstVisibleItemIndex && currentOffset < previousFirstVisibleItemScrollOffset)

          previousFirstVisibleItemIndex = currentIndex
          previousFirstVisibleItemScrollOffset = currentOffset

          isScrollingUp
        }
      }
    }

    Scaffold(
        topBar = {
          BrowserTopBar(
            title = "Network",
            isInSelectionMode = false,
            selectedCount = 0,
            totalCount = 0,
            onBackClick = null, // No back button for network screen (root tab)
            onCancelSelection = { },
          onSortClick = null,
          // Search functionality disabled for production
          onSearchClick = null,
          onSettingsClick = {
            backstack.add(app.aryan447.mpvium.ui.preferences.PreferencesScreen)
          },
          onDeleteClick = null,
          onRenameClick = null,
          isSingleSelection = false,
          onInfoClick = null,
          onShareClick = null,
          onPlayClick = null,
          onSelectAll = null,
          onInvertSelection = null,
          onDeselectAll = null,
        )
      },
      floatingActionButton = {
        val navigationBarHeight = app.aryan447.mpvium.ui.browser.LocalNavigationBarHeight.current
        // On Android TV, the inline "+ Add Connection" button in the Local Network header
        // replaces the FAB so it never overlaps connection cards' Connect/Browse buttons.
        if (!isTv && isFabVisible) {
          val isGlassFab = LocalGlass.current
          val fabBackdrop = rememberGlassBackdrop()
          val fabGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Chip)
          val fabShape = RoundedCornerShape(16.dp)
          ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text("Add Connection") },
            shape = fabShape,
            modifier = Modifier
              .padding(bottom = navigationBarHeight)
              .glassChrome(
                state = fabBackdrop,
                style = fabGlassStyle,
                shape = fabShape,
                enabled = isGlassFab,
                rim = true,
              ),
            containerColor = if (isGlassFab) {
              Color.Transparent
            } else {
              FloatingActionButtonDefaults.containerColor
            },
            elevation = if (isGlassFab) {
              FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
            } else {
              FloatingActionButtonDefaults.elevation()
            },
          )
        }
      },
    ) { padding ->
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
        contentPadding = PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 16.dp,
          bottom = navigationBarHeight + 24.dp,
        ),
      ) {
          // Section 1: Stream Link
          item {
            val foldersPreferences = koinInject<app.aryan447.mpvium.preferences.FoldersPreferences>()
            StreamLinkSection(
              onPlayLink = { url ->
                if (!app.aryan447.mpvium.BuildConfig.ENABLE_YOUTUBE_PLAYBACK &&
                  app.aryan447.mpvium.utils.media.YouTubeExtractor.isYouTubeUrl(url)
                ) {
                  Toast.makeText(
                    context,
                    R.string.youtube_not_supported_playstore,
                    Toast.LENGTH_LONG,
                  ).show()
                } else {
                  MediaUtils.playFile(url, context, "network_stream")
                }
              },
              onAddToLibrary = { url, title ->
                foldersPreferences.addLibraryStreamLink(url, title)
                android.widget.Toast.makeText(
                  context,
                  context.getString(R.string.added_to_library_named, title),
                  android.widget.Toast.LENGTH_SHORT,
                ).show()
              },
            )
          }

          // Section 2: Local Network header
          item {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Local Network",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              if (isTv) {
                FilledTonalButton(
                  onClick = { showAddSheet = true },
                ) {
                  Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                  )
                  Text("Add Connection")
                }
              }
            }
          }

          // Show empty state or connection list
          if (connections.isEmpty()) {
            item {
              val isGlassCard = LocalGlass.current
              val cardBackdrop = rememberGlassBackdrop()
              val cardGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Card)
              val cardShape = RoundedCornerShape(16.dp)
              Card(
                shape = cardShape,
                modifier = Modifier
                  .fillMaxWidth()
                  .glassChrome(
                    state = cardBackdrop,
                    style = cardGlassStyle,
                    shape = cardShape,
                    enabled = isGlassCard,
                    rim = true,
                  ),
                colors = CardDefaults.cardColors(
                  containerColor = if (isGlassCard) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
                ),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SignalWifiStatusbarConnectedNoInternet4,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                  )
                  Spacer(modifier = Modifier.height(16.dp))
                  Text(
                    text = "No network connections",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, // a
                  )
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = "Add SMB, FTP, or WebDAV connections to browse network files",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(connections, key = { it.id }) { connection ->
              val status = connectionStatuses[connection.id]
              NetworkConnectionCard(
                connection = connection,
                onConnect = { conn ->
                  viewModel.connect(conn)
                },
                onDisconnect = { conn -> viewModel.disconnect(conn) },
                onEdit = { conn -> editingConnection = conn },
                onDelete = { conn -> viewModel.deleteConnection(conn) },
                onBrowse = { conn ->
                  // Navigate to browser screen if connected
                  if (status?.isConnected == true) {
                    backstack.add(
                      NetworkBrowserScreen(
                        connectionId = conn.id,
                        connectionName = conn.name,
                        currentPath = "/",  // Always start at root - conn.path is already included in connection
                      ),
                    )
                  }
                },
                onAutoConnectChange = { conn, autoConnect ->
                  viewModel.updateConnection(conn.copy(autoConnect = autoConnect))
                },
                isConnected = status?.isConnected ?: false,
                isConnecting = status?.isConnecting ?: false,
                error = status?.error,
                modifier = Modifier.padding(bottom = 16.dp),
              )
            }
          }
        }

      // Add Connection Sheet
      AddConnectionSheet(
        isOpen = showAddSheet,
        onDismiss = { showAddSheet = false },
        onSave = { connection ->
          viewModel.addConnection(connection)
          showAddSheet = false
        },
      )

      // Edit Connection Sheet
      editingConnection?.let { connection ->
        EditConnectionSheet(
          connection = connection,
          isOpen = true,
          onDismiss = { editingConnection = null },
          onSave = { updatedConnection ->
            viewModel.updateConnection(updatedConnection)
            editingConnection = null
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamLinkSection(
  onPlayLink: (String) -> Unit,
  onAddToLibrary: (url: String, title: String) -> Unit,
) {
  val context = LocalContext.current
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var linkUrl by rememberSaveable { mutableStateOf("") }
  var pendingLibraryUrl by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingLibraryTitle by rememberSaveable { mutableStateOf("") }
  var resolvingLibraryTitle by remember { mutableStateOf(false) }
  val coroutineScope = rememberCoroutineScope()

  Column(
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = "Stream Link",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(vertical = 8.dp),
    )
    val isGlassCard = LocalGlass.current
    val cardBackdrop = rememberGlassBackdrop()
    val cardGlassStyle = glassSurfaceStyle(isDark = glassIsDark(), kind = GlassKind.Card)
    val cardShape = RoundedCornerShape(16.dp)
    Card(
      shape = cardShape,
      modifier = Modifier
        .fillMaxWidth()
        .glassChrome(
          state = cardBackdrop,
          style = cardGlassStyle,
          shape = cardShape,
          enabled = isGlassCard,
          rim = true,
        ),
      colors = CardDefaults.cardColors(
        containerColor = if (isGlassCard) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
      ),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
      ) {
        OutlinedTextField(
          value = linkUrl,
          onValueChange = { linkUrl = it },
          readOnly = tvState.readOnly,
          label = { Text("Video URL") },
          placeholder = {
            Text(
              text = stringResource(R.string.network_stream_url_placeholder),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Link,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          modifier = Modifier
            .fillMaxWidth()
            .tvTextFieldControl(tvState),
          singleLine = true,
        )
        FlowRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = {
              val clipboardManager =
                context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
              val clipData = clipboardManager?.primaryClip
              if (clipData != null && clipData.itemCount > 0) {
                val text = clipData.getItemAt(0).text?.toString() ?: ""
                if (text.isNotBlank()) {
                  linkUrl = text
                }
              }
            },
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentPaste,
              contentDescription = null,
              modifier = Modifier.padding(end = 8.dp),
            )
            Text(
              text = "Paste",
              fontWeight = FontWeight.Bold,
            )
          }

          FilledTonalButton(
            onClick = {
              val trimmed = linkUrl.trim()
              if (trimmed.isNotBlank()) {
                resolvingLibraryTitle = true
                coroutineScope.launch {
                  val title = StreamLinkOps.resolveTitle(trimmed)
                  resolvingLibraryTitle = false
                  if (title != null) {
                    onAddToLibrary(trimmed, title)
                    linkUrl = ""
                  } else {
                    // Nothing readable in the link or from the server: ask for a title.
                    pendingLibraryUrl = trimmed
                    pendingLibraryTitle = ""
                  }
                }
              }
            },
            enabled = linkUrl.isNotBlank() && !resolvingLibraryTitle,
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.tertiaryContainer,
              contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
          ) {
            if (resolvingLibraryTitle) {
              CircularProgressIndicator(
                modifier = Modifier
                  .padding(end = 8.dp)
                  .size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.LibraryAdd,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp),
              )
            }
            Text(
              text = "Add to Library",
              fontWeight = FontWeight.Bold,
            )
          }

          FilledTonalButton(
            onClick = {
              val trimmed = linkUrl.trim()
              if (trimmed.isNotBlank()) {
                onPlayLink(trimmed)
                linkUrl = ""
              }
            },
            enabled = linkUrl.isNotBlank(),
            colors = ButtonDefaults.filledTonalButtonColors(
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
          ) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              modifier = Modifier.padding(end = 8.dp),
            )
            Text(
              text = "Play",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  pendingLibraryUrl?.let { url ->
    AlertDialog(
      onDismissRequest = { pendingLibraryUrl = null },
      title = { Text("Add to Library") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "This link has no readable name. Enter a title (e.g. Movie (2024) or Show S01E01) so it appears in Titles and Featured banners.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = pendingLibraryTitle,
            onValueChange = { pendingLibraryTitle = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onAddToLibrary(url, pendingLibraryTitle)
            pendingLibraryUrl = null
            linkUrl = ""
          },
          enabled = pendingLibraryTitle.isNotBlank(),
        ) {
          Text("Add")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingLibraryUrl = null }) {
          Text("Cancel")
        }
      },
    )
  }
}
