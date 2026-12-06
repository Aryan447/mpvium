package app.aryan447.mpvium.domain.companion

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
import app.aryan447.mpvium.domain.media.model.Video
import app.aryan447.mpvium.domain.streaming.LibraryIndexRepository
import app.aryan447.mpvium.preferences.CompanionPreferences
import app.aryan447.mpvium.ui.player.PlayerActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

/**
 * Central coordinator for Companion Mode:
 * - Advertises this device on the local network (NSD/mDNS) and runs [CompanionServer]
 * - Discovers nearby mpvium devices on the same Wi-Fi/LAN
 * - Manages pairing (4-digit PIN / QR URI) and trusted tokens
 * - Bridges remote commands to the active [CompanionHostController] or launches [PlayerActivity]
 * - Streams live playback state, peer libraries, handoffs, and Late-Night Private Audio
 */
class CompanionManager(
  private val context: Context,
  private val preferences: CompanionPreferences,
  private val libraryIndexRepository: LibraryIndexRepository,
  okHttpClient: OkHttpClient,
) {
  interface CompanionHostController {
    fun executeCompanionCommand(command: CompanionCommand): CompanionCommandResult
  }

  companion object {
    private const val TAG = "CompanionManager"
    const val EXTRA_COMPANION_START_SEC = "companion_start_position_sec"
  }

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val discovery = CompanionDiscovery(context)
  private val client = CompanionClient(okHttpClient, json)
  val privateAudioPlayer = CompanionPrivateAudioPlayer(context)

  private var server: CompanionServer? = null
  private var sseJob: Job? = null
  private var networkCallback: ConnectivityManager.NetworkCallback? = null

  @Volatile
  private var hostController: CompanionHostController? = null

  private val localVideoById = ConcurrentHashMap<String, Video>()
  private val localPosterById = ConcurrentHashMap<String, File>()

  private val _isRunning = MutableStateFlow(false)
  val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _serverPort = MutableStateFlow(0)
  val serverPort: StateFlow<Int> = _serverPort.asStateFlow()

  private val _localIp = MutableStateFlow<String?>(null)
  val localIp: StateFlow<String?> = _localIp.asStateFlow()

  private val _isOnLocalNetwork = MutableStateFlow(false)
  val isOnLocalNetwork: StateFlow<Boolean> = _isOnLocalNetwork.asStateFlow()

  private val _currentPin = MutableStateFlow(generatePin())
  val currentPin: StateFlow<String> = _currentPin.asStateFlow()

  val discoveredPeers: StateFlow<List<CompanionDeviceInfo>> = discovery.discoveredPeers
  val isDiscovering: StateFlow<Boolean> = discovery.isDiscovering

  private val _connectedPeer = MutableStateFlow<CompanionDeviceInfo?>(null)
  val connectedPeer: StateFlow<CompanionDeviceInfo?> = _connectedPeer.asStateFlow()

  private val _remoteState = MutableStateFlow<CompanionPlaybackState?>(null)
  val remoteState: StateFlow<CompanionPlaybackState?> = _remoteState.asStateFlow()

  private val _remoteLibrary = MutableStateFlow<CompanionLibrarySnapshot?>(null)
  val remoteLibrary: StateFlow<CompanionLibrarySnapshot?> = _remoteLibrary.asStateFlow()

  private val _peerLibraries = MutableStateFlow<Map<String, CompanionLibrarySnapshot>>(emptyMap())
  val peerLibraries: StateFlow<Map<String, CompanionLibrarySnapshot>> = _peerLibraries.asStateFlow()

  private val _hostState = MutableStateFlow(CompanionPlaybackState())
  val hostState: StateFlow<CompanionPlaybackState> = _hostState.asStateFlow()

  private val _connectionError = MutableStateFlow<String?>(null)
  val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

  private val _isPairing = MutableStateFlow(false)
  val isPairing: StateFlow<Boolean> = _isPairing.asStateFlow()

  private val _bookmarks = MutableStateFlow<List<CompanionBookmark>>(
    runCatching {
      json.decodeFromString<List<CompanionBookmark>>(preferences.bookmarksJson.get())
    }.getOrDefault(emptyList()),
  )
  val bookmarks: StateFlow<List<CompanionBookmark>> = _bookmarks.asStateFlow()

  private val trustedPeerTokens: MutableMap<String, String> by lazy {
    runCatching {
      json.decodeFromString<MutableMap<String, String>>(preferences.trustedPeersJson.get())
    }.getOrElse { mutableMapOf() }
  }

  private val localDeviceType: CompanionDeviceType by lazy {
    CompanionNetworkUtils.detectDeviceType(context)
  }

  fun start() {
    if (!preferences.enabled.get()) {
      stop()
      return
    }
    registerNetworkCallback()
    refreshNetworkStatus()
    if (!CompanionNetworkUtils.isOnLocalNetwork(context)) {
      _isRunning.value = false
      return
    }
    if (server == null) {
      val newServer = CompanionServer(
        context = context,
        json = json,
        getDeviceInfo = ::buildSelfDeviceInfo,
        validateToken = ::validateIncomingToken,
        onPairRequest = ::handlePairRequest,
        onGetState = { _hostState.value },
        onCommand = ::handleIncomingCommand,
        onGetLibrary = ::buildLocalLibrarySnapshot,
        onResolveMedia = ::resolveLocalMedia,
        onResolvePoster = { id -> localPosterById[id] },
      )
      try {
        newServer.start()
        server = newServer
        _serverPort.value = newServer.listeningPort
        _isRunning.value = true
        discovery.startAdvertising(
          deviceId = preferences.deviceId.get(),
          deviceName = preferences.deviceName.get(),
          deviceType = localDeviceType,
          port = newServer.listeningPort,
          requiresPin = preferences.requirePin.get(),
        )
        discovery.startDiscovery(preferences.deviceId.get())
        Log.d(TAG, "CompanionServer started on port ${newServer.listeningPort}")
      } catch (e: Exception) {
        Log.w(TAG, "Failed to start CompanionServer", e)
        _isRunning.value = false
      }
    } else {
      discovery.startDiscovery(preferences.deviceId.get())
    }
  }

  fun stop() {
    unregisterNetworkCallback()
    disconnectPeer()
    discovery.stopDiscovery()
    discovery.stopAdvertising()
    server?.stop()
    server = null
    _serverPort.value = 0
    _isRunning.value = false
  }

  fun refreshDiscovery() {
    refreshNetworkStatus()
    if (!preferences.enabled.get() || !CompanionNetworkUtils.isOnLocalNetwork(context)) {
      discovery.clearPeers()
      return
    }
    if (server == null) {
      start()
    } else {
      discovery.startDiscovery(preferences.deviceId.get())
    }
  }

  fun refreshNetworkStatus() {
    _isOnLocalNetwork.value = CompanionNetworkUtils.isOnLocalNetwork(context)
    _localIp.value = CompanionNetworkUtils.getLocalLanIpAddress()
  }

  fun regeneratePin(): String {
    val pin = generatePin()
    _currentPin.value = pin
    return pin
  }

  fun buildPairingQrUri(): String? {
    val ip = _localIp.value ?: CompanionNetworkUtils.getLocalLanIpAddress() ?: return null
    val port = _serverPort.value
    if (port <= 0) return null
    return "mpvium://companion?host=$ip&port=$port&pin=${_currentPin.value}&id=${preferences.deviceId.get()}"
  }

  fun parsePairingQrUri(raw: String): Triple<String, Int, String>? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("mpvium://companion")) return null
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
    val host = uri.getQueryParameter("host")?.takeIf { it.isNotBlank() } ?: return null
    val port = uri.getQueryParameter("port")?.toIntOrNull() ?: return null
    val pin = uri.getQueryParameter("pin").orEmpty()
    return Triple(host, port, pin)
  }

  fun isPeerPaired(deviceId: String): Boolean = trustedPeerTokens.containsKey(deviceId)

  fun connectByQrOrManual(host: String, port: Int, pin: String?) {
    scope.launch {
      _connectionError.value = null
      if (!CompanionNetworkUtils.isPrivateLanHost(host)) {
        _connectionError.value = "Only devices on the same local Wi-Fi/LAN can connect."
        return@launch
      }
      val info = client.fetchInfo(host, port)
      if (info == null) {
        _connectionError.value = "Could not reach mpvium at $host:$port"
        return@launch
      }
      discovery.upsertManualPeer(info)
      connectToPeer(info, pin)
    }
  }

  fun connectToPeer(peer: CompanionDeviceInfo, pin: String? = null) {
    scope.launch {
      _connectionError.value = null
      if (!CompanionNetworkUtils.isOnLocalNetwork(context) || !CompanionNetworkUtils.isPrivateLanHost(peer.host)) {
        _connectionError.value = "Both devices must be on the same local network."
        return@launch
      }

      var token = trustedPeerTokens[peer.deviceId]
      if (token == null || !pin.isNullOrBlank()) {
        _isPairing.value = true
        val response = client.pair(
          peer,
          CompanionPairRequest(
            deviceId = preferences.deviceId.get(),
            deviceName = preferences.deviceName.get(),
            deviceType = localDeviceType,
            pin = pin.orEmpty(),
          ),
        )
        _isPairing.value = false
        if (!response.success || response.token.isNullOrBlank()) {
          _connectionError.value = response.error ?: "Pairing failed"
          return@launch
        }
        token = response.token
        saveTrustedToken(peer.deviceId, token)
      }

      _connectedPeer.value = peer.copy(isPaired = true)
      startObservingPeer(peer, token)
      refreshConnectedPeerLibrary()
    }
  }

  fun disconnectPeer() {
    sseJob?.cancel()
    sseJob = null
    privateAudioPlayer.stop()
    _connectedPeer.value = null
    _remoteState.value = null
    _remoteLibrary.value = null
    _connectionError.value = null
  }

  fun refreshConnectedPeerLibrary() {
    val peer = _connectedPeer.value ?: return
    val token = trustedPeerTokens[peer.deviceId]
    scope.launch {
      val snapshot = client.fetchLibrary(peer, token)
      if (snapshot != null) {
        _remoteLibrary.value = snapshot
        _peerLibraries.value = _peerLibraries.value + (peer.deviceId to snapshot)
      }
    }
  }

  fun fetchPeerLibrary(peer: CompanionDeviceInfo) {
    val token = trustedPeerTokens[peer.deviceId]
    scope.launch {
      val snapshot = client.fetchLibrary(peer, token) ?: return@launch
      _peerLibraries.value = _peerLibraries.value + (peer.deviceId to snapshot)
    }
  }

  fun sendCommand(command: CompanionCommand) {
    val peer = _connectedPeer.value ?: return
    val token = trustedPeerTokens[peer.deviceId]
    scope.launch {
      val result = client.sendCommand(peer, token, command)
      if (!result.success && result.message == "HTTP 401") {
        trustedPeerTokens.remove(peer.deviceId)
        persistTrustedTokens()
        _connectionError.value = "Session expired. Please pair again with PIN."
      }
    }
  }

  fun throwLocalVideoToConnectedPeer(videoId: String, title: String, positionSec: Double = 0.0) {
    val peer = _connectedPeer.value ?: return
    val localIp = _localIp.value ?: CompanionNetworkUtils.getLocalLanIpAddress() ?: return
    val port = _serverPort.value
    if (port <= 0) return

    // Issue/reuse a token so the TV/Tablet can stream directly from this phone
    val streamToken = trustedPeerTokens[peer.deviceId] ?: UUID.randomUUID().toString().take(16).also {
      saveTrustedToken(peer.deviceId, it)
    }
    val streamUrl = "http://$localIp:$port/api/stream/$videoId?token=$streamToken"
    sendCommand(
      CompanionCommand(
        action = CompanionCommand.ACTION_PLAY_URL,
        stringValue = streamUrl,
        extraValue = title,
        doubleValue = positionSec,
      ),
    )
  }

  fun pullPlaybackFromPeer() {
    val peer = _connectedPeer.value ?: return
    val state = _remoteState.value ?: return
    val token = trustedPeerTokens[peer.deviceId]
    val url = when {
      state.activeStreamUrl.startsWith("http://") || state.activeStreamUrl.startsWith("https://") -> state.activeStreamUrl
      state.mediaId.isNotBlank() -> client.buildStreamUrl(peer, state.mediaId, token)
      else -> return
    }
    sendCommand(CompanionCommand(action = CompanionCommand.ACTION_PAUSE))
    launchLocalPlayer(
      uri = Uri.parse(url),
      title = state.title.ifBlank { "Companion Playback" },
      startPositionSec = state.positionSec,
    )
  }

  /**
   * Watch Together: opens the peer's active stream on this device at the current timestamp
   * without pausing the TV/Tablet so both screens play in sync.
   */
  fun syncWatchWithPeer() {
    val peer = _connectedPeer.value ?: return
    val state = _remoteState.value ?: return
    val token = trustedPeerTokens[peer.deviceId]
    val url = when {
      state.activeStreamUrl.startsWith("http://") || state.activeStreamUrl.startsWith("https://") -> state.activeStreamUrl
      state.mediaId.isNotBlank() -> client.buildStreamUrl(peer, state.mediaId, token)
      else -> return
    }
    launchLocalPlayer(
      uri = Uri.parse(url),
      title = state.title.ifBlank { "Sync Watch" },
      startPositionSec = state.positionSec,
    )
  }

  fun addBookmarkFromRemoteState(note: String = "") {
    val state = _remoteState.value ?: return
    if (!state.hasActiveMedia) return
    val entry = CompanionBookmark(
      id = UUID.randomUUID().toString().take(8),
      title = state.title.ifBlank { "Untitled" },
      mediaId = state.mediaId,
      positionSec = state.positionSec,
      note = note.trim(),
    )
    val updated = listOf(entry) + _bookmarks.value.take(49)
    _bookmarks.value = updated
    preferences.bookmarksJson.set(json.encodeToString(updated))
  }

  fun deleteBookmark(id: String) {
    val updated = _bookmarks.value.filterNot { it.id == id }
    _bookmarks.value = updated
    preferences.bookmarksJson.set(json.encodeToString(updated))
  }

  fun jumpToBookmark(bookmark: CompanionBookmark) {
    val currentMediaId = _remoteState.value?.mediaId
    if (bookmark.mediaId.isNotBlank() && bookmark.mediaId != currentMediaId) {
      sendCommand(
        CompanionCommand(
          action = CompanionCommand.ACTION_PLAY_LOCAL_ID,
          stringValue = bookmark.mediaId,
          doubleValue = bookmark.positionSec,
        ),
      )
    } else {
      sendCommand(
        CompanionCommand(
          action = CompanionCommand.ACTION_SEEK_TO,
          intValue = bookmark.positionSec.toInt(),
        ),
      )
    }
  }

  fun playPeerLibraryItemLocally(peer: CompanionDeviceInfo, item: CompanionLibraryItem) {
    val token = trustedPeerTokens[peer.deviceId]
    val url = client.buildStreamUrl(peer, item.id, token)
    val startSec = (item.playbackPositionMs / 1000.0).coerceAtLeast(0.0)
    launchLocalPlayer(
      uri = Uri.parse(url),
      title = item.title,
      startPositionSec = startSec,
    )
  }

  fun togglePrivateAudio(enable: Boolean) {
    val peer = _connectedPeer.value ?: return
    val state = _remoteState.value
    if (!enable) {
      privateAudioPlayer.stop()
      sendCommand(CompanionCommand(action = CompanionCommand.ACTION_PRIVATE_AUDIO_STOP))
      return
    }
    if (state == null || !state.hasActiveMedia) return
    val token = trustedPeerTokens[peer.deviceId]
    val streamUrl = when {
      state.activeStreamUrl.startsWith("http://") || state.activeStreamUrl.startsWith("https://") -> state.activeStreamUrl
      state.mediaId.isNotBlank() -> client.buildStreamUrl(peer, state.mediaId, token)
      else -> return
    }
    sendCommand(CompanionCommand(action = CompanionCommand.ACTION_PRIVATE_AUDIO_START))
    privateAudioPlayer.start(
      streamUrl = streamUrl,
      positionSec = state.positionSec,
      isPaused = state.isPaused,
    )
  }

  fun buildPeerPosterUrl(peer: CompanionDeviceInfo, itemId: String): String {
    return client.buildPosterUrl(peer, itemId, trustedPeerTokens[peer.deviceId])
  }

  fun registerHostController(controller: CompanionHostController) {
    hostController = controller
  }

  fun unregisterHostController(controller: CompanionHostController) {
    if (hostController === controller) {
      hostController = null
      updateHostPlaybackState(CompanionPlaybackState())
    }
  }

  fun updateHostPlaybackState(state: CompanionPlaybackState) {
    _hostState.value = state
    server?.broadcastState(state)
  }

  private fun startObservingPeer(peer: CompanionDeviceInfo, token: String?) {
    sseJob?.cancel()
    sseJob = scope.launch {
      while (_connectedPeer.value?.deviceId == peer.deviceId) {
        client.observeEvents(peer, token)
          .catch { e ->
            Log.d(TAG, "SSE stream ended: ${e.message}")
          }
          .collect { state ->
            _remoteState.value = state
            if (privateAudioPlayer.isActive.value) {
              privateAudioPlayer.sync(state.positionSec, state.isPaused)
            }
          }
        delay(2000)
      }
    }
  }

  private fun buildSelfDeviceInfo(): CompanionDeviceInfo {
    return CompanionDeviceInfo(
      deviceId = preferences.deviceId.get(),
      name = preferences.deviceName.get(),
      deviceType = localDeviceType,
      host = _localIp.value ?: CompanionNetworkUtils.getLocalLanIpAddress().orEmpty(),
      port = _serverPort.value,
      requiresPin = preferences.requirePin.get(),
      shareLibrary = preferences.shareLibraryWithPeers.get(),
      allowRemoteControl = preferences.allowRemoteControl.get(),
    )
  }

  private fun validateIncomingToken(token: String?): Boolean {
    if (!preferences.requirePin.get()) return true
    if (token.isNullOrBlank()) return false
    return trustedPeerTokens.values.any { it == token }
  }

  private fun handlePairRequest(request: CompanionPairRequest): CompanionPairResponse {
    if (preferences.requirePin.get() && request.pin.trim() != _currentPin.value) {
      return CompanionPairResponse(success = false, error = "Incorrect PIN")
    }
    val token = trustedPeerTokens[request.deviceId] ?: UUID.randomUUID().toString().replace("-", "")
    saveTrustedToken(request.deviceId, token)
    return CompanionPairResponse(
      success = true,
      token = token,
      deviceInfo = buildSelfDeviceInfo(),
    )
  }

  private fun handleIncomingCommand(command: CompanionCommand): CompanionCommandResult {
    if (!preferences.allowRemoteControl.get()) {
      return CompanionCommandResult(success = false, message = "Remote control is disabled on this device")
    }

    when (command.action) {
      CompanionCommand.ACTION_PLAY_LOCAL_ID -> {
        val id = command.stringValue ?: return CompanionCommandResult(false, "Missing media ID")
        val video = localVideoById[id] ?: run {
          buildLocalLibrarySnapshot()
          localVideoById[id]
        } ?: return CompanionCommandResult(false, "Video not found")
        val uri = if (video.uri != Uri.EMPTY) video.uri else Uri.fromFile(File(video.path))
        launchLocalPlayer(
          uri = uri,
          title = video.title.ifBlank { video.displayName },
          startPositionSec = command.doubleValue ?: 0.0,
        )
        return CompanionCommandResult(true)
      }

      CompanionCommand.ACTION_PLAY_URL -> {
        val url = command.stringValue?.takeIf { it.isNotBlank() }
          ?: return CompanionCommandResult(false, "Missing URL")
        launchLocalPlayer(
          uri = Uri.parse(url),
          title = command.extraValue?.takeIf { it.isNotBlank() } ?: "Companion Stream",
          startPositionSec = command.doubleValue ?: 0.0,
        )
        return CompanionCommandResult(true)
      }
    }

    val controller = hostController
      ?: return CompanionCommandResult(false, "No active player on host")
    return controller.executeCompanionCommand(command)
  }

  private fun buildLocalLibrarySnapshot(): CompanionLibrarySnapshot {
    if (!preferences.shareLibraryWithPeers.get()) {
      return CompanionLibrarySnapshot(
        deviceId = preferences.deviceId.get(),
        deviceName = preferences.deviceName.get(),
        totalCount = 0,
        items = emptyList(),
      )
    }

    val detected = libraryIndexRepository.library.value
      ?: runBlocking { libraryIndexRepository.getLibrary(force = false) }

    val items = mutableListOf<CompanionLibraryItem>()
    val seenVideoIds = HashSet<String>()

    detected.movies.forEach { movie ->
      val id = movie.video.id.toString()
      localVideoById[id] = movie.video
      seenVideoIds.add(id)
      items += CompanionLibraryItem(
        id = id,
        title = movie.title.ifBlank { movie.video.title },
        subtitle = listOfNotNull(movie.year, movie.video.resolution.takeIf { it.isNotBlank() }).joinToString(" • "),
        kind = "movie",
        year = movie.year,
        durationMs = movie.video.duration,
        resolution = movie.video.resolution,
        playbackPositionMs = movie.playbackPositionMs,
      )
    }

    detected.series.forEach { series ->
      series.seasons.values.flatten().forEach { ep ->
        val id = ep.video.id.toString()
        localVideoById[id] = ep.video
        seenVideoIds.add(id)
        items += CompanionLibraryItem(
          id = id,
          title = "${series.title} • ${ep.formattedEpisodeTag}",
          subtitle = ep.displayTitle,
          kind = "episode",
          year = series.year,
          durationMs = ep.video.duration,
          resolution = ep.video.resolution,
          seriesId = series.id,
          seriesTitle = series.title,
          seasonNumber = ep.seasonNumber,
          episodeNumber = ep.episodeNumber,
          playbackPositionMs = ep.playbackPositionMs,
        )
      }
    }

    return CompanionLibrarySnapshot(
      deviceId = preferences.deviceId.get(),
      deviceName = preferences.deviceName.get(),
      totalCount = items.size,
      items = items,
    )
  }

  private fun resolveLocalMedia(id: String): CompanionServer.ResolvedLocalMedia? {
    if (!preferences.shareLibraryWithPeers.get()) return null
    val video = localVideoById[id] ?: run {
      buildLocalLibrarySnapshot()
      localVideoById[id]
    } ?: return null

    return CompanionServer.ResolvedLocalMedia(
      uri = video.uri,
      path = video.path,
      mimeType = video.mimeType.ifBlank { "video/mp4" },
      sizeBytes = video.size,
    )
  }

  private fun launchLocalPlayer(uri: Uri, title: String, startPositionSec: Double) {
    val intent = Intent(context, PlayerActivity::class.java).apply {
      action = Intent.ACTION_VIEW
      data = uri
      putExtra("title", title)
      if (startPositionSec > 0.0) {
        putExtra(EXTRA_COMPANION_START_SEC, startPositionSec)
      }
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }

  private fun saveTrustedToken(deviceId: String, token: String) {
    trustedPeerTokens[deviceId] = token
    persistTrustedTokens()
  }

  private fun persistTrustedTokens() {
    preferences.trustedPeersJson.set(json.encodeToString(trustedPeerTokens))
  }

  private fun generatePin(): String = Random.nextInt(1000, 10000).toString()

  private fun registerNetworkCallback() {
    if (networkCallback != null) return
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    val request = NetworkRequest.Builder()
      .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
      .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
      .build()
    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        scope.launch {
          delay(400)
          if (preferences.enabled.get()) {
            refreshNetworkStatus()
            if (server == null) start() else discovery.startDiscovery(preferences.deviceId.get())
          }
        }
      }

      override fun onLost(network: Network) {
        scope.launch {
          delay(300)
          refreshNetworkStatus()
          if (!CompanionNetworkUtils.isOnLocalNetwork(context)) {
            discovery.clearPeers()
          }
        }
      }
    }
    networkCallback = callback
    runCatching { cm.registerNetworkCallback(request, callback) }
  }

  private fun unregisterNetworkCallback() {
    val callback = networkCallback ?: return
    networkCallback = null
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
    runCatching { cm.unregisterNetworkCallback(callback) }
  }
}
