package app.aryan447.mpvium.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.aryan447.mpvium.R
import app.aryan447.mpvium.domain.anime4k.Anime4KManager
import app.aryan447.mpvium.domain.companion.CompanionBookmark
import app.aryan447.mpvium.domain.companion.CompanionCommand
import app.aryan447.mpvium.domain.companion.CompanionDeviceInfo
import app.aryan447.mpvium.domain.companion.CompanionDeviceType
import app.aryan447.mpvium.domain.companion.CompanionLibraryItem
import app.aryan447.mpvium.domain.companion.CompanionManager
import app.aryan447.mpvium.domain.companion.CompanionPlaybackState
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.preferences.CompanionPreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.preferences.SettingsTopBar
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.ui.utils.rememberTvTextFieldState
import app.aryan447.mpvium.ui.utils.tvTextFieldControl
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import java.util.Locale

@Serializable
object CompanionScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val companionManager = koinInject<CompanionManager>()
    val companionPrefs = koinInject<CompanionPreferences>()
    val libraryRepo = koinInject<LibraryIndexRepository>()
    val isTv = LocalIsTv.current
    val haptic = LocalHapticFeedback.current
    val spacing = MaterialTheme.spacing

    val isOnLocalNetwork by companionManager.isOnLocalNetwork.collectAsState()
    val localIp by companionManager.localIp.collectAsState()
    val serverPort by companionManager.serverPort.collectAsState()
    val currentPin by companionManager.currentPin.collectAsState()
    val peers by companionManager.discoveredPeers.collectAsState()
    val connectedPeer by companionManager.connectedPeer.collectAsState()
    val remoteState by companionManager.remoteState.collectAsState()
    val remoteLibrary by companionManager.remoteLibrary.collectAsState()
    val peerLibraries by companionManager.peerLibraries.collectAsState()
    val connectionError by companionManager.connectionError.collectAsState()
    val isPairing by companionManager.isPairing.collectAsState()
    val privateAudioActive by companionManager.privateAudioPlayer.isActive.collectAsState()
    val bookmarks by companionManager.bookmarks.collectAsState()
    val deviceName by companionPrefs.deviceName.collectAsState()
    val localLibrary by libraryRepo.library.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var pinDialogPeer by remember { mutableStateOf<CompanionDeviceInfo?>(null) }
    var showManualConnectDialog by remember { mutableStateOf(false) }
    var browsingPeerTitles by remember { mutableStateOf<CompanionDeviceInfo?>(null) }
    var showPairingCode by remember { mutableStateOf(isTv) }

    LaunchedEffect(Unit) {
      companionManager.refreshDiscovery()
    }

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SettingsTopBar(
          title = stringResource(R.string.companion_title),
          onBack = { backstack.removeLastOrNull() },
        )
      },
    ) { padding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
        contentAlignment = Alignment.TopCenter,
      ) {
        val contentModifier = Modifier
          .fillMaxSize()
          .then(if (isTv) Modifier.widthIn(max = 920.dp) else Modifier)

        if (connectedPeer == null) {
          LazyColumn(
            modifier = contentModifier,
            contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
          ) {
            if (!isOnLocalNetwork) {
              item {
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = MaterialTheme.colorScheme.errorContainer,
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(spacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.WifiOff,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = stringResource(R.string.companion_no_wifi_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                      Text(
                        text = stringResource(R.string.companion_no_wifi_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                      )
                    }
                    TextButton(onClick = { companionManager.refreshDiscovery() }) {
                      Text(stringResource(R.string.companion_retry))
                    }
                  }
                }
              }
            }

            // Host Pairing Card
            item {
              HostPairingCard(
                deviceName = deviceName,
                localIp = localIp,
                port = serverPort,
                pin = currentPin,
                showCode = showPairingCode,
                qrUri = companionManager.buildPairingQrUri(),
                onToggleCode = { showPairingCode = !showPairingCode },
                onRefreshPin = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.regeneratePin()
                },
              )
            }

            connectionError?.let { err ->
              item {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.errorContainer,
                ) {
                  Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(spacing.small),
                  )
                }
              }
            }

            // Nearby Devices Header
            item {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = spacing.smaller),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.companion_nearby_devices),
                  style = MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                  TextButton(
                    onClick = { showManualConnectDialog = true },
                    modifier = Modifier.tvFocusHighlight(),
                  ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.companion_manual_connect))
                  }
                  IconButton(
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      companionManager.refreshDiscovery()
                    },
                    modifier = Modifier.tvFocusHighlight(),
                  ) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.companion_refresh))
                  }
                }
              }
            }

            if (peers.isEmpty()) {
              item {
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(spacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.smaller),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.CastConnected,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(36.dp),
                    )
                    Text(
                      text = stringResource(R.string.companion_empty_title),
                      style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                      text = stringResource(R.string.companion_empty_subtitle),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            } else {
              items(peers, key = { it.deviceId }) { peer ->
                val paired = companionManager.isPeerPaired(peer.deviceId)
                PeerDeviceCard(
                  peer = peer,
                  isPaired = paired,
                  isConnecting = isPairing,
                  onConnect = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (paired || !peer.requiresPin) {
                      companionManager.connectToPeer(peer)
                    } else {
                      pinDialogPeer = peer
                    }
                  },
                  onBrowseTitles = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    companionManager.fetchPeerLibrary(peer)
                    browsingPeerTitles = peer
                  },
                )
              }
            }

            // If TV/Tablet is browsing a connected/paired Phone's titles
            browsingPeerTitles?.let { peer ->
              val snapshot = peerLibraries[peer.deviceId]
              item {
                PeerTitlesBrowserCard(
                  peer = peer,
                  items = snapshot?.items.orEmpty(),
                  onClose = { browsingPeerTitles = null },
                  onPlayLocally = { item ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    companionManager.playPeerLibraryItemLocally(peer, item)
                  },
                )
              }
            }
          }
        } else {
          // Connected Remote Deck
          val peer = connectedPeer!!
          val tabs = listOf(
            stringResource(R.string.companion_tab_remote),
            stringResource(R.string.companion_tab_peer_library),
            stringResource(R.string.companion_tab_my_titles),
            stringResource(R.string.companion_tab_tracks),
            stringResource(R.string.companion_tab_pro),
          )
          Column(modifier = contentModifier) {
            ConnectedPeerBanner(
              peer = peer,
              onDisconnect = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                companionManager.disconnectPeer()
              },
            )
            PrimaryScrollableTabRow(
              selectedTabIndex = selectedTab,
              containerColor = Color.Transparent,
              edgePadding = spacing.medium,
            ) {
              tabs.forEachIndexed { index, title ->
                Tab(
                  selected = selectedTab == index,
                  onClick = {
                    if (selectedTab != index) {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      selectedTab = index
                    }
                  },
                  text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
            }

            when (selectedTab) {
              0 -> RemoteControlTab(
                state = remoteState ?: CompanionPlaybackState(),
                onCommand = { companionManager.sendCommand(it) },
                onPullToPhone = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.pullPlaybackFromPeer()
                },
                onSyncWatch = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.syncWatchWithPeer()
                },
                onBookmarkMoment = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.addBookmarkFromRemoteState()
                },
              )

              1 -> PeerLibraryTab(
                peerName = peer.name,
                items = remoteLibrary?.items.orEmpty(),
                onRefresh = { companionManager.refreshConnectedPeerLibrary() },
                onPlayOnPeer = { item ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.sendCommand(
                    CompanionCommand(
                      action = CompanionCommand.ACTION_PLAY_LOCAL_ID,
                      stringValue = item.id,
                      doubleValue = (item.playbackPositionMs / 1000.0).coerceAtLeast(0.0),
                    ),
                  )
                },
                onPlayLocally = { item ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.playPeerLibraryItemLocally(peer, item)
                },
              )

              2 -> PhoneTitlesThrowTab(
                peerName = peer.name,
                localLibrary = localLibrary,
                onThrowToPeer = { id, title, posSec ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.throwLocalVideoToConnectedPeer(id, title, posSec)
                },
                onQueueOnPeer = { id, title ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  val ip = localIp ?: return@PhoneTitlesThrowTab
                  if (serverPort <= 0) return@PhoneTitlesThrowTab
                  val url = "http://$ip:$serverPort/api/stream/$id"
                  companionManager.sendCommand(
                    CompanionCommand(
                      action = CompanionCommand.ACTION_QUEUE_ADD,
                      stringValue = url,
                      extraValue = title,
                    ),
                  )
                },
              )

              3 -> TracksAndSubtitlesTab(
                state = remoteState ?: CompanionPlaybackState(),
                onCommand = { companionManager.sendCommand(it) },
              )

              4 -> ProExtrasTab(
                state = remoteState ?: CompanionPlaybackState(),
                privateAudioActive = privateAudioActive,
                bookmarks = bookmarks,
                onTogglePrivateAudio = { enable ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.togglePrivateAudio(enable)
                },
                onJumpBookmark = { bm ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.jumpToBookmark(bm)
                },
                onDeleteBookmark = { id ->
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  companionManager.deleteBookmark(id)
                },
                onCommand = { companionManager.sendCommand(it) },
              )
            }
          }
        }
      }
    }

    pinDialogPeer?.let { peer ->
      PinPairingDialog(
        peer = peer,
        onDismiss = { pinDialogPeer = null },
        onSubmitPin = { pin ->
          companionManager.connectToPeer(peer, pin)
          pinDialogPeer = null
        },
      )
    }

    if (showManualConnectDialog) {
      ManualConnectDialog(
        onDismiss = { showManualConnectDialog = false },
        onConnectUri = { raw ->
          val parsed = companionManager.parsePairingQrUri(raw)
          if (parsed != null) {
            companionManager.connectByQrOrManual(parsed.first, parsed.second, parsed.third)
          } else {
            val parts = raw.trim().split(":")
            val host = parts.getOrNull(0).orEmpty()
            val port = parts.getOrNull(1)?.toIntOrNull() ?: 8080
            val pin = parts.getOrNull(2)
            companionManager.connectByQrOrManual(host, port, pin)
          }
          showManualConnectDialog = false
        },
      )
    }
  }
}

@Composable
private fun HostPairingCard(
  deviceName: String,
  localIp: String?,
  port: Int,
  pin: String,
  showCode: Boolean,
  qrUri: String?,
  onToggleCode: () -> Unit,
  onRefreshPin: () -> Unit,
) {
  val spacing = MaterialTheme.spacing
  ElevatedCard(
    shape = RoundedCornerShape(28.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(spacing.medium),
      verticalArrangement = Arrangement.spacedBy(spacing.smaller),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = deviceName,
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = if (localIp != null && port > 0) "$localIp:$port" else stringResource(R.string.companion_waiting_lan),
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.companion_pin_label, pin),
              style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
              ),
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            IconButton(
              onClick = onRefreshPin,
              modifier = Modifier
                .size(24.dp)
                .tvFocusHighlight(),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = stringResource(R.string.companion_refresh_pin),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }

      if (showCode && qrUri != null) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
            text = qrUri,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .fillMaxWidth()
              .padding(spacing.small),
          )
        }
      }

      TextButton(
        onClick = onToggleCode,
        modifier = Modifier.tvFocusHighlight(),
      ) {
        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (showCode) stringResource(R.string.companion_hide_code) else stringResource(R.string.companion_show_code),
        )
      }
    }
  }
}

@Composable
private fun PeerDeviceCard(
  peer: CompanionDeviceInfo,
  isPaired: Boolean,
  isConnecting: Boolean,
  onConnect: () -> Unit,
  onBrowseTitles: () -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val icon = when (peer.deviceType) {
    CompanionDeviceType.TV -> Icons.Filled.Tv
    CompanionDeviceType.TABLET -> Icons.Filled.TabletAndroid
    CompanionDeviceType.PHONE -> Icons.Filled.Smartphone
  }
  ElevatedCard(
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(spacing.medium),
      verticalArrangement = Arrangement.spacedBy(spacing.smaller),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = peer.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${peer.deviceType.name} • ${peer.host}:${peer.port}" +
              if (isPaired) " • Paired" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
      ) {
        Button(
          onClick = onConnect,
          enabled = !isConnecting,
          modifier = Modifier
            .weight(1f)
            .tvFocusHighlight(),
        ) {
          Text(stringResource(R.string.companion_connect_remote))
        }
        if (peer.shareLibrary) {
          FilledTonalButton(
            onClick = onBrowseTitles,
            modifier = Modifier
              .weight(1f)
              .tvFocusHighlight(),
          ) {
            Text(stringResource(R.string.companion_browse_titles))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeerTitlesBrowserCard(
  peer: CompanionDeviceInfo,
  items: List<CompanionLibraryItem>,
  onClose: () -> Unit,
  onPlayLocally: (CompanionLibraryItem) -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var query by remember { mutableStateOf("") }
  var kindFilter by remember { mutableStateOf("all") }

  val filtered = remember(items, query, kindFilter) {
    items.filter { item ->
      val matchesKind = kindFilter == "all" || item.kind == kindFilter
      val matchesQuery = query.isBlank() ||
        item.title.contains(query, ignoreCase = true) ||
        item.subtitle.contains(query, ignoreCase = true)
      matchesKind && matchesQuery
    }
  }

  ElevatedCard(
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(spacing.medium),
      verticalArrangement = Arrangement.spacedBy(spacing.smaller),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.companion_peer_titles_header, peer.name),
          style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onClose, modifier = Modifier.tvFocusHighlight()) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
        }
      }
      if (items.isNotEmpty()) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text(stringResource(R.string.companion_search_library, peer.name)) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .tvTextFieldControl(tvState),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller)) {
          listOf(
            "all" to R.string.companion_filter_all,
            "movie" to R.string.companion_filter_movies,
            "episode" to R.string.companion_filter_shows,
          ).forEach { (key, labelRes) ->
            FilterChip(
              selected = kindFilter == key,
              onClick = { kindFilter = key },
              label = { Text(stringResource(labelRes)) },
            )
          }
        }
      }
      if (filtered.isEmpty()) {
        Text(
          text = stringResource(R.string.companion_library_empty),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        filtered.forEach { item ->
          Surface(
            onClick = { onPlayLocally(item) },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
              .fillMaxWidth()
              .tvFocusHighlight(),
          ) {
            Row(
              modifier = Modifier.padding(spacing.small),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (item.subtitle.isNotBlank()) {
                  Text(
                    item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
              Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ConnectedPeerBanner(
  peer: CompanionDeviceInfo,
  onDisconnect: () -> Unit,
) {
  val spacing = MaterialTheme.spacing
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.smaller),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
        modifier = Modifier.weight(1f),
      ) {
        Icon(
          imageVector = Icons.Filled.CastConnected,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Column {
          Text(
            text = peer.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${peer.host}:${peer.port}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
        }
      }
      TextButton(onClick = onDisconnect, modifier = Modifier.tvFocusHighlight()) {
        Text(stringResource(R.string.companion_disconnect))
      }
    }
  }
}

@Composable
private fun RemoteControlTab(
  state: CompanionPlaybackState,
  onCommand: (CompanionCommand) -> Unit,
  onPullToPhone: () -> Unit,
  onSyncWatch: () -> Unit,
  onBookmarkMoment: () -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val haptic = LocalHapticFeedback.current
  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPos by remember { mutableFloatStateOf(0f) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(spacing.medium),
    verticalArrangement = Arrangement.spacedBy(spacing.small),
  ) {
    item {
      ElevatedCard(
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(spacing.medium),
          verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
          Text(
            text = state.title.ifBlank { stringResource(R.string.companion_nothing_playing) },
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (state.subtitle.isNotBlank()) {
            Text(
              text = state.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          val dur = state.durationSec.toFloat().coerceAtLeast(1f)
          val current = if (isScrubbing) scrubPos else state.positionSec.toFloat().coerceIn(0f, dur)

          Slider(
            value = current,
            onValueChange = {
              if (!isScrubbing) isScrubbing = true
              scrubPos = it
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onValueChangeFinished = {
              isScrubbing = false
              onCommand(CompanionCommand(action = CompanionCommand.ACTION_SEEK_TO, intValue = scrubPos.toInt()))
            },
            valueRange = 0f..dur,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = formatSeconds(current.toLong()),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
            Text(
              text = formatSeconds(state.durationSec.toLong()),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            )
          }

          // Transport Controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledTonalIconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_PREVIOUS))
              },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.companion_prev))
            }
            FilledTonalIconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_SEEK_BY, intValue = -10))
              },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(Icons.Filled.FastRewind, contentDescription = "-10s")
            }
            Surface(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_PLAY_PAUSE))
              },
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .size(60.dp)
                .tvFocusHighlight(),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                  contentDescription = stringResource(R.string.companion_play_pause),
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
            FilledTonalIconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_SEEK_BY, intValue = 10))
              },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(Icons.Filled.FastForward, contentDescription = "+10s")
            }
            FilledTonalIconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_NEXT))
              },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.companion_next))
            }
          }

          // Volume row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
          ) {
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_TOGGLE_MUTE))
              },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(
                imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringResource(R.string.companion_mute),
              )
            }
            Slider(
              value = state.volume.toFloat(),
              onValueChange = { vol ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_VOLUME, intValue = vol.toInt()))
              },
              valueRange = 0f..state.maxVolume.coerceAtLeast(1).toFloat(),
              modifier = Modifier.weight(1f),
            )
          }

          // Seamless Handoff, Sync Watch & Bookmark Moment
          if (state.hasActiveMedia) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
            ) {
              OutlinedButton(
                onClick = onPullToPhone,
                modifier = Modifier
                  .weight(1f)
                  .tvFocusHighlight(),
              ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.companion_pull_to_phone), maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              FilledTonalButton(
                onClick = onSyncWatch,
                modifier = Modifier
                  .weight(1f)
                  .tvFocusHighlight(),
              ) {
                Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.companion_sync_watch), maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            TextButton(
              onClick = onBookmarkMoment,
              modifier = Modifier
                .fillMaxWidth()
                .tvFocusHighlight(),
            ) {
              Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.companion_bookmark_moment))
            }
          }
        }
      }
    }

    item {
      CompanionJogAndTouchpad(
        onSeekBy = { offset ->
          onCommand(CompanionCommand(action = CompanionCommand.ACTION_SEEK_BY, intValue = offset))
        },
        onVolumeDelta = { delta ->
          val nextVol = (state.volume + delta).coerceIn(0, state.maxVolume)
          onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_VOLUME, intValue = nextVol))
        },
        onTogglePlayPause = {
          onCommand(CompanionCommand(action = CompanionCommand.ACTION_PLAY_PAUSE))
        },
      )
    }
  }
}

@Composable
private fun PeerLibraryTab(
  peerName: String,
  items: List<CompanionLibraryItem>,
  onRefresh: () -> Unit,
  onPlayOnPeer: (CompanionLibraryItem) -> Unit,
  onPlayLocally: (CompanionLibraryItem) -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var query by remember { mutableStateOf("") }

  val filtered = remember(items, query) {
    if (query.isBlank()) items
    else items.filter {
      it.title.contains(query, ignoreCase = true) ||
        it.subtitle.contains(query, ignoreCase = true)
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(spacing.medium),
    verticalArrangement = Arrangement.spacedBy(spacing.smaller),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text(stringResource(R.string.companion_search_library, peerName)) },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .tvTextFieldControl(tvState),
        )
        IconButton(onClick = onRefresh, modifier = Modifier.tvFocusHighlight()) {
          Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.companion_refresh))
        }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Text(
          text = stringResource(R.string.companion_library_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = spacing.large),
        )
      }
    } else {
      items(filtered, key = { it.id }) { item ->
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
          ) {
            Icon(Icons.Filled.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
              Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (item.subtitle.isNotBlank()) {
                Text(
                  item.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
            FilledTonalButton(onClick = { onPlayOnPeer(item) }, modifier = Modifier.tvFocusHighlight()) {
              Text(stringResource(R.string.companion_play_there))
            }
            IconButton(onClick = { onPlayLocally(item) }, modifier = Modifier.tvFocusHighlight()) {
              Icon(Icons.Filled.PhoneAndroid, contentDescription = stringResource(R.string.companion_play_here))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PhoneTitlesThrowTab(
  peerName: String,
  localLibrary: app.aryan447.mpvium.domain.streaming.DetectedMediaLibrary?,
  onThrowToPeer: (id: String, title: String, posSec: Double) -> Unit,
  onQueueOnPeer: (id: String, title: String) -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var query by remember { mutableStateOf("") }

  val allItems = remember(localLibrary) {
    if (localLibrary == null) emptyList()
    else buildList {
      localLibrary.movies.forEach { m ->
        add(
          CompanionLibraryItem(
            id = m.video.id.toString(),
            title = m.title.ifBlank { m.video.title },
            subtitle = listOfNotNull(m.year, m.video.resolution.takeIf { it.isNotBlank() }).joinToString(" • "),
            playbackPositionMs = m.playbackPositionMs,
          ),
        )
      }
      localLibrary.series.forEach { s ->
        s.seasons.values.flatten().forEach { ep ->
          add(
            CompanionLibraryItem(
              id = ep.video.id.toString(),
              title = "${s.title} • ${ep.formattedEpisodeTag}",
              subtitle = ep.displayTitle,
              playbackPositionMs = ep.playbackPositionMs,
            ),
          )
        }
      }
    }
  }

  val filtered = remember(allItems, query) {
    if (query.isBlank()) allItems
    else allItems.filter { it.title.contains(query, ignoreCase = true) }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(spacing.medium),
    verticalArrangement = Arrangement.spacedBy(spacing.smaller),
  ) {
    item {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(stringResource(R.string.companion_search_my_titles)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .tvTextFieldControl(tvState),
      )
    }

    if (filtered.isEmpty()) {
      item {
        Text(
          text = stringResource(R.string.companion_library_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = spacing.large),
        )
      }
    } else {
      items(filtered, key = { it.id }) { item ->
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              if (item.subtitle.isNotBlank()) {
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Button(
              onClick = { onThrowToPeer(item.id, item.title, (item.playbackPositionMs / 1000.0).coerceAtLeast(0.0)) },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Text(stringResource(R.string.companion_throw_to, peerName))
            }
            IconButton(
              onClick = { onQueueOnPeer(item.id, item.title) },
              modifier = Modifier.tvFocusHighlight(),
            ) {
              Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.companion_add_queue))
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TracksAndSubtitlesTab(
  state: CompanionPlaybackState,
  onCommand: (CompanionCommand) -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val haptic = LocalHapticFeedback.current
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var subUrl by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(spacing.medium),
    verticalArrangement = Arrangement.spacedBy(spacing.small),
  ) {
    item {
      Text(stringResource(R.string.companion_audio_tracks), style = MaterialTheme.typography.titleMedium)
    }
    item {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        state.audioTracks.forEach { track ->
          FilterChip(
            selected = track.isSelected,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_AUDIO_TRACK, intValue = track.id))
            },
            label = {
              val label = listOfNotNull(track.title, track.lang.takeIf { it.isNotBlank() }).joinToString(" • ")
              Text(label)
            },
          )
        }
      }
    }

    item {
      Text(stringResource(R.string.companion_sub_tracks), style = MaterialTheme.typography.titleMedium)
    }
    item {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        FilterChip(
          selected = state.subtitleTracks.none { it.isSelected },
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_SUB_TRACK, intValue = -1))
          },
          label = { Text(stringResource(R.string.companion_sub_off)) },
        )
        state.subtitleTracks.forEach { track ->
          FilterChip(
            selected = track.isSelected,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
              onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_SUB_TRACK, intValue = track.id))
            },
            label = {
              val label = listOfNotNull(track.title, track.lang.takeIf { it.isNotBlank() }).joinToString(" • ")
              Text(label)
            },
          )
        }
      }
    }

    item {
      ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
          Text(
            text = stringResource(
              R.string.companion_sub_delay,
              String.format(Locale.US, "%+.1fs", state.subDelaySec),
            ),
            style = MaterialTheme.typography.titleSmall,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(spacing.smaller)) {
            listOf(-0.5, -0.1, 0.0, 0.1, 0.5).forEach { delta ->
              FilledTonalButton(
                onClick = {
                  val target = if (delta == 0.0) 0.0 else state.subDelaySec + delta
                  onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_SUB_DELAY, doubleValue = target))
                },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp),
              ) {
                Text(if (delta == 0.0) "0s" else String.format(Locale.US, "%+.1f", delta), style = MaterialTheme.typography.labelSmall)
              }
            }
          }
          OutlinedTextField(
            value = subUrl,
            onValueChange = { subUrl = it },
            label = { Text(stringResource(R.string.companion_load_sub_url)) },
            leadingIcon = { Icon(Icons.Filled.Subtitles, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .tvTextFieldControl(tvState),
          )
          Button(
            onClick = {
              if (subUrl.isNotBlank()) {
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_LOAD_SUBTITLE_URL, stringValue = subUrl.trim()))
                subUrl = ""
              }
            },
            enabled = subUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.companion_apply_sub))
          }
        }
      }
    }

    if (state.chapters.isNotEmpty()) {
      item {
        Text(stringResource(R.string.companion_chapters_title), style = MaterialTheme.typography.titleMedium)
      }
      items(state.chapters, key = { it.index }) { chapter ->
        Surface(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onCommand(CompanionCommand(action = CompanionCommand.ACTION_JUMP_CHAPTER, intValue = chapter.index))
          },
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(),
        ) {
          Row(
            modifier = Modifier.padding(spacing.small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Filled.List, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(chapter.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
              text = formatSeconds(chapter.timeSec.toLong()),
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProExtrasTab(
  state: CompanionPlaybackState,
  privateAudioActive: Boolean,
  bookmarks: List<CompanionBookmark>,
  onTogglePrivateAudio: (Boolean) -> Unit,
  onJumpBookmark: (CompanionBookmark) -> Unit,
  onDeleteBookmark: (String) -> Unit,
  onCommand: (CompanionCommand) -> Unit,
) {
  val spacing = MaterialTheme.spacing
  val haptic = LocalHapticFeedback.current
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  var throwUrl by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(spacing.medium),
    verticalArrangement = Arrangement.spacedBy(spacing.small),
  ) {
    // Late-Night Private Audio
    item {
      ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(spacing.medium),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
              Text(stringResource(R.string.companion_private_audio_title), style = MaterialTheme.typography.titleSmall)
              Text(
                stringResource(R.string.companion_private_audio_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Switch(
            checked = privateAudioActive || state.privateAudioActive,
            onCheckedChange = onTogglePrivateAudio,
          )
        }
      }
    }

    // Sleep Timer
    item {
      ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Hotel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(stringResource(R.string.companion_sleep_timer_title), style = MaterialTheme.typography.titleSmall)
            }
            if (state.sleepTimerRemainingSec != 0) {
              val label = if (state.sleepTimerRemainingSec < 0) {
                stringResource(R.string.companion_sleep_end_of_video)
              } else {
                formatSeconds(state.sleepTimerRemainingSec.toLong())
              }
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
            listOf(
              0 to R.string.companion_sleep_off,
              15 to R.string.companion_sleep_15m,
              30 to R.string.companion_sleep_30m,
              45 to R.string.companion_sleep_45m,
              60 to R.string.companion_sleep_60m,
              -1 to R.string.companion_sleep_end_of_video,
            ).forEach { (mins, labelRes) ->
              val selected = when {
                mins == 0 -> state.sleepTimerRemainingSec == 0
                mins < 0 -> state.sleepTimerRemainingSec < 0
                else -> state.sleepTimerRemainingSec > 0 && (state.sleepTimerRemainingSec + 59) / 60 == mins
              }
              FilterChip(
                selected = selected,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_SLEEP_TIMER, intValue = mins))
                },
                label = { Text(stringResource(labelRes)) },
              )
            }
          }
        }
      }
    }

    // Saved Moment Bookmarks
    if (bookmarks.isNotEmpty()) {
      item {
        ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Bookmarks, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Text(stringResource(R.string.companion_bookmarks_title), style = MaterialTheme.typography.titleSmall)
            }
            bookmarks.forEach { bm ->
              Surface(
                onClick = { onJumpBookmark(bm) },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.smaller),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(bm.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      text = formatSeconds(bm.positionSec.toLong()),
                      style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.generic_cancel))
                  }
                }
              }
            }
          }
        }
      }
    }

    // Second-Screen MediaInfo Inspector
    state.mediaInfo?.let { info ->
      item {
        ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
            Text(stringResource(R.string.companion_mediainfo_title), style = MaterialTheme.typography.titleSmall)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(spacing.smaller),
              verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            ) {
              listOf(
                info.resolution,
                info.videoCodec,
                info.hdrFormat,
                info.fps,
                info.audioCodec,
                info.audioChannels,
                info.bitrate,
                info.container,
              ).filter { it.isNotBlank() }.forEach { badge ->
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Live Anime4K Shader & Speed Switcher
    item {
      ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.companion_anime4k_title), style = MaterialTheme.typography.titleSmall)
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
            Anime4KManager.Mode.entries.forEach { mode ->
              FilterChip(
                selected = state.anime4kMode == mode.name,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_ANIME4K, stringValue = mode.name))
                },
                label = { Text(stringResource(mode.titleRes)) },
              )
            }
          }

          Text(stringResource(R.string.companion_speed_title), style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.smaller)) {
            listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
              FilterChip(
                selected = kotlin.math.abs(state.speed - spd) < 0.05f,
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                  onCommand(CompanionCommand(action = CompanionCommand.ACTION_SET_SPEED, floatValue = spd))
                },
                label = { Text("${spd}×") },
              )
            }
          }

          FilledTonalButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onCommand(CompanionCommand(action = CompanionCommand.ACTION_SKIP_INTRO))
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.companion_skip_intro))
          }
        }
      }
    }

    // URL Thrower
    item {
      ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.smaller)) {
          Text(stringResource(R.string.companion_throw_url_title), style = MaterialTheme.typography.titleSmall)
          OutlinedTextField(
            value = throwUrl,
            onValueChange = { throwUrl = it },
            placeholder = { Text("https://...") },
            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .tvTextFieldControl(tvState),
          )
          Button(
            onClick = {
              if (throwUrl.isNotBlank()) {
                onCommand(CompanionCommand(action = CompanionCommand.ACTION_PLAY_URL, stringValue = throwUrl.trim()))
                throwUrl = ""
              }
            },
            enabled = throwUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(R.string.companion_throw_url_action))
          }
        }
      }
    }
  }
}

@Composable
private fun PinPairingDialog(
  peer: CompanionDeviceInfo,
  onDismiss: () -> Unit,
  onSubmitPin: (String) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.companion_pair_dialog_title, peer.name)) },
    text = {
      OutlinedTextField(
        value = pin,
        onValueChange = { if (it.length <= 6) pin = it },
        label = { Text(stringResource(R.string.companion_enter_pin)) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .tvTextFieldControl(tvState),
      )
    },
    confirmButton = {
      Button(onClick = { onSubmitPin(pin) }, enabled = pin.isNotBlank()) {
        Text(stringResource(R.string.companion_pair_confirm))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.generic_cancel))
      }
    },
  )
}

@Composable
private fun ManualConnectDialog(
  onDismiss: () -> Unit,
  onConnectUri: (String) -> Unit,
) {
  var input by remember { mutableStateOf("") }
  val isTv = LocalIsTv.current
  val tvState = rememberTvTextFieldState(isTv)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.companion_manual_connect)) },
    text = {
      OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        label = { Text(stringResource(R.string.companion_manual_hint)) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .tvTextFieldControl(tvState),
      )
    },
    confirmButton = {
      Button(onClick = { onConnectUri(input) }, enabled = input.isNotBlank()) {
        Text(stringResource(R.string.companion_connect_remote))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.generic_cancel))
      }
    },
  )
}

private fun formatSeconds(totalSec: Long): String {
  val sec = totalSec.coerceAtLeast(0L)
  val h = sec / 3600
  val m = (sec % 3600) / 60
  val s = sec % 60
  return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
  else String.format(Locale.US, "%02d:%02d", m, s)
}

@Composable
private fun Modifier.tvFocusHighlight(): Modifier {
  val isTv = LocalIsTv.current
  if (!isTv) return this
  var isFocused by remember { mutableStateOf(false) }
  val primary = MaterialTheme.colorScheme.primary
  return this
    .onFocusChanged { isFocused = it.isFocused }
    .then(if (isFocused) Modifier.border(3.dp, primary, CircleShape) else Modifier)
}
