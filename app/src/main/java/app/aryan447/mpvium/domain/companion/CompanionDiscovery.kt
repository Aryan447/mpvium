package app.aryan447.mpvium.domain.companion

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/**
 * mDNS / NSD discovery and advertisement for mpvium Companion Mode on the local network.
 */
class CompanionDiscovery(
  private val context: Context,
) {
  companion object {
    private const val TAG = "CompanionDiscovery"
    const val SERVICE_TYPE = "_mpvium._tcp."
    private const val ATTR_DEVICE_ID = "id"
    private const val ATTR_DEVICE_TYPE = "type"
    private const val ATTR_DEVICE_NAME = "name"
    private const val ATTR_REQUIRES_PIN = "pin"
  }

  private val nsdManager: NsdManager? by lazy {
    context.getSystemService(Context.NSD_SERVICE) as? NsdManager
  }

  private val _discoveredPeers = MutableStateFlow<List<CompanionDeviceInfo>>(emptyList())
  val discoveredPeers: StateFlow<List<CompanionDeviceInfo>> = _discoveredPeers.asStateFlow()

  private val _isDiscovering = MutableStateFlow(false)
  val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

  private val peersMap = ConcurrentHashMap<String, CompanionDeviceInfo>()
  private var localDeviceId: String = ""
  private var registeredServiceName: String? = null
  private var registrationListener: NsdManager.RegistrationListener? = null
  private var discoveryListener: NsdManager.DiscoveryListener? = null

  fun startAdvertising(
    deviceId: String,
    deviceName: String,
    deviceType: CompanionDeviceType,
    port: Int,
    requiresPin: Boolean,
  ) {
    stopAdvertising()
    localDeviceId = deviceId
    val manager = nsdManager ?: return
    if (port <= 0) return

    val serviceInfo = NsdServiceInfo().apply {
      serviceName = "mpvium-${deviceId.take(6)}"
      serviceType = SERVICE_TYPE
      setPort(port)
      setAttribute(ATTR_DEVICE_ID, deviceId)
      setAttribute(ATTR_DEVICE_TYPE, deviceType.name)
      setAttribute(ATTR_DEVICE_NAME, deviceName.take(48))
      setAttribute(ATTR_REQUIRES_PIN, requiresPin.toString())
    }

    val listener = object : NsdManager.RegistrationListener {
      override fun onServiceRegistered(info: NsdServiceInfo) {
        registeredServiceName = info.serviceName
        Log.d(TAG, "NSD registered: ${info.serviceName} on port $port")
      }

      override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
        Log.w(TAG, "NSD registration failed: $errorCode")
      }

      override fun onServiceUnregistered(arg0: NsdServiceInfo) {
        registeredServiceName = null
      }

      override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
        Log.w(TAG, "NSD unregistration failed: $errorCode")
      }
    }

    registrationListener = listener
    try {
      manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to register NSD service", e)
    }
  }

  fun stopAdvertising() {
    val listener = registrationListener ?: return
    registrationListener = null
    try {
      nsdManager?.unregisterService(listener)
    } catch (_: Exception) {
    }
  }

  fun startDiscovery(selfDeviceId: String) {
    stopDiscovery()
    localDeviceId = selfDeviceId
    val manager = nsdManager ?: return
    if (!CompanionNetworkUtils.isOnLocalNetwork(context)) {
      _discoveredPeers.value = emptyList()
      return
    }

    val listener = object : NsdManager.DiscoveryListener {
      override fun onDiscoveryStarted(regType: String) {
        _isDiscovering.value = true
      }

      override fun onServiceFound(service: NsdServiceInfo) {
        if (!service.serviceType.contains("_mpvium")) return
        if (service.serviceName == registeredServiceName) return
        resolveService(service)
      }

      override fun onServiceLost(service: NsdServiceInfo) {
        val toRemove = peersMap.entries.firstOrNull {
          service.serviceName.contains(it.key.take(6))
        }?.key
        if (toRemove != null) {
          peersMap.remove(toRemove)
          emitPeers()
        }
      }

      override fun onDiscoveryStopped(serviceType: String) {
        _isDiscovering.value = false
      }

      override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
        _isDiscovering.value = false
        Log.w(TAG, "NSD discovery start failed: $errorCode")
      }

      override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
        _isDiscovering.value = false
      }
    }

    discoveryListener = listener
    try {
      manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to start NSD discovery", e)
      _isDiscovering.value = false
    }
  }

  @Suppress("DEPRECATION")
  private fun resolveService(service: NsdServiceInfo) {
    val manager = nsdManager ?: return
    try {
      manager.resolveService(
        service,
        object : NsdManager.ResolveListener {
          override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            Log.d(TAG, "Resolve failed for ${serviceInfo.serviceName}: $errorCode")
          }

          override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
            val host = serviceInfo.host?.hostAddress ?: return
            if (!CompanionNetworkUtils.isPrivateLanHost(host)) return

            val attrs = serviceInfo.attributes
            val id = attrs[ATTR_DEVICE_ID]?.decodeToString() ?: serviceInfo.serviceName
            if (id == localDeviceId) return

            val typeStr = attrs[ATTR_DEVICE_TYPE]?.decodeToString()
            val deviceType = runCatching {
              CompanionDeviceType.valueOf(typeStr ?: "")
            }.getOrDefault(CompanionDeviceType.TV)

            val name = attrs[ATTR_DEVICE_NAME]?.decodeToString()
              ?.takeIf { it.isNotBlank() }
              ?: serviceInfo.serviceName

            val requiresPin = attrs[ATTR_REQUIRES_PIN]?.decodeToString()?.toBooleanStrictOrNull() ?: true

            val peer = CompanionDeviceInfo(
              deviceId = id,
              name = name,
              deviceType = deviceType,
              host = host,
              port = serviceInfo.port,
              requiresPin = requiresPin,
            )
            peersMap[id] = peer
            emitPeers()
          }
        },
      )
    } catch (e: Exception) {
      Log.d(TAG, "resolveService exception", e)
    }
  }

  fun upsertManualPeer(peer: CompanionDeviceInfo) {
    if (peer.deviceId == localDeviceId) return
    if (!CompanionNetworkUtils.isPrivateLanHost(peer.host)) return
    peersMap[peer.deviceId] = peer
    emitPeers()
  }

  fun stopDiscovery() {
    val listener = discoveryListener ?: return
    discoveryListener = null
    _isDiscovering.value = false
    try {
      nsdManager?.stopServiceDiscovery(listener)
    } catch (_: Exception) {
    }
  }

  fun clearPeers() {
    peersMap.clear()
    _discoveredPeers.update { emptyList() }
  }

  private fun emitPeers() {
    _discoveredPeers.value = peersMap.values.sortedWith(
      compareBy<CompanionDeviceInfo> { it.deviceType.ordinal }.thenBy { it.name.lowercase() },
    )
  }
}
