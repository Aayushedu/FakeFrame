package com.fakeframes.game.lan

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

data class DiscoveredLanRoom(
    val serviceName: String,
    val roomId: String,
    val roomName: String,
    val hostName: String,
    val selectedGameTitle: String,
    val connectedCount: Int,
    val maxPlayers: Int,
    val isLocked: Boolean,
    val hostIp: String,
    val port: Int,
    val protocolVersion: Int
)

enum class LocalNetworkHealth(
    val okForLan: Boolean,
    val headline: String,
    val guidance: String
) {
    WIFI_OR_HOTSPOT_READY(
        okForLan = true,
        headline = "Local network ready",
        guidance = "Friends on the same Wi-Fi or your mobile hotspot can scan QR or join nearby."
    ),
    HOTSPOT_LIKELY(
        okForLan = true,
        headline = "Hotspot / local interface active",
        guidance = "No internet needed. Have friends join your hotspot and scan the room QR."
    ),
    WIFI_DISABLED(
        okForLan = false,
        headline = "Wi-Fi appears disabled",
        guidance = "Connect all phones to the same Wi-Fi network, or turn on your personal mobile hotspot."
    ),
    NO_LOCAL_NETWORK(
        okForLan = false,
        headline = "No local Wi-Fi or hotspot address found",
        guidance = "Turn on Wi-Fi or mobile hotspot, then reopen Host/Join LAN."
    )
}

object LanNetworkDiagnostics {

    fun inspectNetwork(context: Context): Pair<LocalNetworkHealth, String?> {
        val localIp = findBestLocalIpv4()
        val wm = runCatching {
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        }.getOrNull()
        val wifiEnabled = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)

        if (localIp != null) {
            val isHotspotIp = localIp.startsWith("192.168.43.") ||
                localIp.startsWith("192.168.137.") ||
                localIp.startsWith("172.20.10.")
            val cm = runCatching {
                context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            }.getOrNull()
            val hasWifiTransport = runCatching {
                if (cm != null) {
                    val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                } else wifiEnabled
            }.getOrDefault(wifiEnabled)

            return if (isHotspotIp || (!hasWifiTransport && localIp.startsWith("192.168."))) {
                LocalNetworkHealth.HOTSPOT_LIKELY to localIp
            } else {
                LocalNetworkHealth.WIFI_OR_HOTSPOT_READY to localIp
            }
        }
        return if (!wifiEnabled) {
            LocalNetworkHealth.WIFI_DISABLED to null
        } else {
            LocalNetworkHealth.NO_LOCAL_NETWORK to null
        }
    }

    fun findBestLocalIpv4(): String? {
        return runCatching {
            val candidates = mutableListOf<Pair<Int, String>>()
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
                val name = nif.name.lowercase()
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val score = when {
                            name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 100
                            ip.startsWith("192.168.") -> 90
                            ip.startsWith("172.") -> 70
                            ip.startsWith("10.") -> 55
                            else -> 10
                        }
                        candidates.add(score to ip)
                    }
                }
            }
            candidates.maxByOrNull { it.first }?.second
        }.getOrNull()
    }
}

/**
 * Android NsdManager service registration + discovery.
 * Uses separate MulticastLocks for hosting and discovery, FIFO resolve queue on API < 34,
 * ServiceInfoCallback on API 34+, and IPv4 preference.
 * Never embeds pairing pins, session tokens, or private clues inside NSD TXT records.
 */
class LanNsdDiscoveryManager(context: Context) {
    private val nsdManager: NsdManager? = runCatching {
        context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }.getOrNull()
    private val wifiManager: WifiManager? = runCatching {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    }.getOrNull()

    private var hostMulticastLock: WifiManager.MulticastLock? = null
    private var discoveryMulticastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var registeredServiceName: String? = null
    private var registeredRoomId: String? = null
    private var lastRegisteredKey: String? = null
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private val _discoveredRooms = MutableStateFlow<List<DiscoveredLanRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredLanRoom>> = _discoveredRooms.asStateFlow()

    private val _discoveryStatus = MutableStateFlow("Ready")
    val discoveryStatus: StateFlow<String> = _discoveryStatus.asStateFlow()

    private val resolvedMap = LinkedHashMap<String, DiscoveredLanRoom>()
    private val resolveQueue = ArrayDeque<NsdServiceInfo>()
    private var resolvingLegacy = false
    private val api34Callbacks = LinkedHashMap<String, NsdManager.ServiceInfoCallback>()

    fun registerHostService(snapshot: LanPublicSnapshot, port: Int) {
        val regKey = "${snapshot.roomId}|$port|${snapshot.members.size}|${snapshot.isLocked}|${snapshot.settings.modeId.id}"
        if (regKey == lastRegisteredKey && registrationListener != null) return
        lastRegisteredKey = regKey

        unregisterHostServiceInternal(keepLastKey = true)
        val mgr = nsdManager ?: return
        acquireHostMulticastLock()
        registeredRoomId = snapshot.roomId
        val safeServiceName = ("FakeFrame-" + snapshot.roomId.take(6)).take(32)
        val info = NsdServiceInfo().apply {
            serviceName = safeServiceName
            serviceType = LAN_SERVICE_TYPE
            setPort(port)
            setAttribute("v", LAN_PROTOCOL_VERSION.toString())
            setAttribute("roomId", snapshot.roomId)
            setAttribute("room", snapshot.roomName.take(24))
            setAttribute("host", snapshot.members.firstOrNull { it.isHost }?.displayName?.take(16) ?: "Host")
            setAttribute("game", snapshot.settings.modeId.title.take(24))
            setAttribute("cnt", snapshot.members.size.toString())
            setAttribute("max", snapshot.settings.modeId.maxPlayers.toString())
            setAttribute("locked", if (snapshot.isLocked) "1" else "0")
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                registeredServiceName = serviceInfo.serviceName
            }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                lastRegisteredKey = null
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            lastRegisteredKey = null
        }
    }

    fun unregisterHostService() {
        unregisterHostServiceInternal(keepLastKey = false)
    }

    private fun unregisterHostServiceInternal(keepLastKey: Boolean) {
        val listener = registrationListener
        registrationListener = null
        if (listener != null) {
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registeredServiceName = null
        if (!keepLastKey) {
            registeredRoomId = null
            lastRegisteredKey = null
        }
        releaseLock(hostMulticastLock)
    }

    fun startDiscovery() {
        stopDiscovery()
        val mgr = nsdManager
        if (mgr == null) {
            _discoveryStatus.value = "Discovery unavailable on this device. Use QR or Manual IP."
            return
        }
        acquireDiscoveryMulticastLock()
        synchronized(resolvedMap) {
            resolvedMap.clear()
            _discoveredRooms.value = emptyList()
        }
        synchronized(resolveQueue) {
            resolveQueue.clear()
            resolvingLegacy = false
        }
        _discoveryStatus.value = "Searching local Wi-Fi or hotspot..."
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _discoveryStatus.value = "Searching local Wi-Fi or hotspot..."
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_fakeframe")) return
                if (registeredServiceName != null && serviceInfo.serviceName == registeredServiceName) return
                if (registeredRoomId != null && serviceInfo.serviceName.startsWith("FakeFrame-${registeredRoomId!!.take(6)}")) return
                resolveServiceCompat(mgr, serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                unregisterApi34Callback(mgr, serviceInfo.serviceName)
                synchronized(resolvedMap) {
                    resolvedMap.remove(serviceInfo.serviceName)
                    _discoveredRooms.value = resolvedMap.values.toList()
                }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _discoveryStatus.value = "Discovery blocked or unavailable (err $errorCode). Try Scan QR or Manual IP."
                runCatching { mgr.stopServiceDiscovery(this) }
                releaseLock(discoveryMulticastLock)
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                runCatching { mgr.stopServiceDiscovery(this) }
            }
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(LAN_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _discoveryStatus.value = "Discovery failed to start. Try Scan QR or Manual IP."
            releaseLock(discoveryMulticastLock)
        }
    }

    fun stopDiscovery() {
        val mgr = nsdManager
        val listener = discoveryListener
        discoveryListener = null
        if (listener != null && mgr != null) {
            runCatching { mgr.stopServiceDiscovery(listener) }
        }
        if (mgr != null && Build.VERSION.SDK_INT >= 34) {
            synchronized(api34Callbacks) {
                api34Callbacks.values.forEach { cb ->
                    runCatching { mgr.unregisterServiceInfoCallback(cb) }
                }
                api34Callbacks.clear()
            }
        }
        synchronized(resolveQueue) {
            resolveQueue.clear()
            resolvingLegacy = false
        }
        releaseLock(discoveryMulticastLock)
    }

    private fun resolveServiceCompat(mgr: NsdManager, info: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= 34) {
            resolveApi34(mgr, info)
            return
        }
        synchronized(resolveQueue) {
            if (resolveQueue.none { it.serviceName == info.serviceName }) {
                resolveQueue.addLast(info)
            }
            if (!resolvingLegacy) {
                pumpLegacyResolveQueue(mgr)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun pumpLegacyResolveQueue(mgr: NsdManager) {
        val next = synchronized(resolveQueue) {
            if (resolveQueue.isEmpty()) {
                resolvingLegacy = false
                return
            }
            resolvingLegacy = true
            resolveQueue.removeFirst()
        }
        val started = runCatching {
            mgr.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    pumpLegacyResolveQueue(mgr)
                }

                override fun onServiceResolved(resolved: NsdServiceInfo) {
                    publishResolvedService(resolved)
                    pumpLegacyResolveQueue(mgr)
                }
            })
        }.isSuccess
        if (!started) {
            pumpLegacyResolveQueue(mgr)
        }
    }

    private fun resolveApi34(mgr: NsdManager, info: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT < 34) return
        synchronized(api34Callbacks) {
            if (api34Callbacks.containsKey(info.serviceName)) return
            val cb = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                    publishResolvedService(serviceInfo)
                }
                override fun onServiceLost() {
                    synchronized(resolvedMap) {
                        resolvedMap.remove(info.serviceName)
                        _discoveredRooms.value = resolvedMap.values.toList()
                    }
                }
                override fun onServiceInfoCallbackUnregistered() = Unit
            }
            api34Callbacks[info.serviceName] = cb
            runCatching {
                mgr.registerServiceInfoCallback(info, callbackExecutor, cb)
            }.onFailure {
                api34Callbacks.remove(info.serviceName)
            }
        }
    }

    private fun unregisterApi34Callback(mgr: NsdManager, serviceName: String) {
        if (Build.VERSION.SDK_INT < 34) return
        val cb = synchronized(api34Callbacks) { api34Callbacks.remove(serviceName) } ?: return
        runCatching { mgr.unregisterServiceInfoCallback(cb) }
    }

    @Suppress("DEPRECATION")
    private fun publishResolvedService(resolved: NsdServiceInfo) {
        val ipv4 = if (Build.VERSION.SDK_INT >= 34) {
            resolved.hostAddresses.firstOrNull { it is Inet4Address && !it.isLoopbackAddress }?.hostAddress
                ?: resolved.host?.hostAddress
        } else {
            val h = resolved.host
            if (h is Inet4Address) h.hostAddress else h?.hostAddress?.substringBefore('%')
        } ?: return

        val attrs = resolved.attributes
        fun attr(key: String, default: String): String =
            attrs[key]?.let { String(it, StandardCharsets.UTF_8) } ?: default

        val roomId = attr("roomId", resolved.serviceName)
        if (registeredRoomId != null && roomId == registeredRoomId) return

        val room = DiscoveredLanRoom(
            serviceName = resolved.serviceName,
            roomId = roomId,
            roomName = attr("room", resolved.serviceName),
            hostName = attr("host", "Host"),
            selectedGameTitle = attr("game", "Movie Impostor"),
            connectedCount = attr("cnt", "1").toIntOrNull() ?: 1,
            maxPlayers = attr("max", "20").toIntOrNull() ?: 20,
            isLocked = attr("locked", "0") == "1",
            hostIp = ipv4,
            port = resolved.port,
            protocolVersion = attr("v", "1").toIntOrNull() ?: 1
        )
        synchronized(resolvedMap) {
            resolvedMap[resolved.serviceName] = room
            _discoveredRooms.value = resolvedMap.values.toList()
        }
    }

    private fun acquireHostMulticastLock() {
        runCatching {
            if (hostMulticastLock == null) {
                hostMulticastLock = wifiManager?.createMulticastLock("fakeframe_lan_host_nsd")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (hostMulticastLock?.isHeld == false) {
                hostMulticastLock?.acquire()
            }
        }
    }

    private fun acquireDiscoveryMulticastLock() {
        runCatching {
            if (discoveryMulticastLock == null) {
                discoveryMulticastLock = wifiManager?.createMulticastLock("fakeframe_lan_disc_nsd")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (discoveryMulticastLock?.isHeld == false) {
                discoveryMulticastLock?.acquire()
            }
        }
    }

    private fun releaseLock(lock: WifiManager.MulticastLock?) {
        runCatching {
            if (lock?.isHeld == true) {
                lock.release()
            }
        }
    }
}
