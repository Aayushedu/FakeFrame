package com.fakeframes.game.lan

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import org.json.JSONObject
import com.fakeframes.game.FairImpostorSelector
import com.fakeframes.game.Movie
import com.fakeframes.game.MovieRepository
import com.fakeframes.game.PlayerProfile
import com.fakeframes.game.pickPopularInMemoryMovie
import com.fakeframes.game.pickPopularRankedIndex
import com.fakeframes.game.safeGenreForClue
import com.fakeframes.game.safeMainActorForClue
import com.fakeframes.game.supportedLanguages
import com.fakeframes.game.wordDeck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

enum class LanRoleMode {
    NONE,
    HOST,
    CLIENT
}

private const val LAN_TICKET_MAX_AGE_MS = 2L * 60L * 60L * 1000L

data class LanReconnectTicket(
    val roomId: String,
    val roomName: String,
    val hostIp: String,
    val port: Int,
    val sessionPlayerId: Int,
    val sessionToken: String,
    val certSha256: String,
    val savedAtMs: Long
) {
    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs - savedAtMs > LAN_TICKET_MAX_AGE_MS

    fun toJsonString(): String = JSONObject()
        .put("roomId", roomId)
        .put("roomName", roomName)
        .put("hostIp", hostIp)
        .put("port", port)
        .put("sid", sessionPlayerId)
        .put("token", sessionToken)
        .put("fp", certSha256)
        .put("savedAt", savedAtMs)
        .toString()

    companion object {
        fun parse(raw: String?): LanReconnectTicket? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val j = JSONObject(raw)
                val ticket = LanReconnectTicket(
                    roomId = j.optString("roomId", ""),
                    roomName = j.optString("roomName", "LAN Room"),
                    hostIp = j.optString("hostIp", ""),
                    port = j.optInt("port", 0),
                    sessionPlayerId = j.optInt("sid", -1),
                    sessionToken = j.optString("token", ""),
                    certSha256 = j.optString("fp", ""),
                    savedAtMs = j.optLong("savedAt", 0L)
                )
                if (ticket.roomId.isBlank() || ticket.hostIp.isBlank() ||
                    ticket.port !in 1..65535 || ticket.sessionPlayerId <= 0 ||
                    ticket.sessionToken.isBlank() || ticket.certSha256.length != 64
                ) {
                    null
                } else {
                    ticket
                }
            }.getOrNull()
        }
    }
}

class LanReconnectTicketStore(private val prefs: SharedPreferences?) {
    fun loadValid(nowMs: Long = System.currentTimeMillis()): LanReconnectTicket? {
        val raw = prefs?.getString("active_ticket", null)
        val parsed = LanReconnectTicket.parse(raw)
        if (parsed == null || parsed.isExpired(nowMs)) {
            if (raw != null) clear()
            return null
        }
        return parsed
    }

    fun save(ticket: LanReconnectTicket) {
        prefs?.edit { putString("active_ticket", ticket.toJsonString()) }
    }

    fun clear() {
        prefs?.edit { remove("active_ticket") }
    }
}

/**
 * Coordinates the Host TLS room engine/server or Client TLS socket, NSD discovery, QR bitmaps,
 * ForegroundService lifecycle, and movie/word round selection across Compose screens and ViewModel rotation.
 */
class LanSessionController(
    private val scope: CoroutineScope,
    private val appContext: Context?,
    private val repo: MovieRepository?,
    private val profileProvider: () -> PlayerProfile,
    private val combinedLibraryProvider: () -> List<Movie>,
    private val bundledReadyProvider: () -> Boolean
) {
    private val rng = Random.Default
    private val discoveryManager: LanNsdDiscoveryManager? = appContext?.let { LanNsdDiscoveryManager(it) }
    private val ticketStore = LanReconnectTicketStore(
        appContext?.getSharedPreferences("lan_reconnect_tmp", Context.MODE_PRIVATE)
    )
    private val impostorSelector = FairImpostorSelector(
        prefs = appContext?.getSharedPreferences("fair_impostor_history", Context.MODE_PRIVATE),
        prefsKey = "lan_impostor_history_v1"
    )

    private var hostServer: LanHostServer? = null
    private var clientConn: LanClientConnection? = null
    private var discoveryCollectJob: Job? = null
    private var poolCountJob: Job? = null
    private var recentLanMovieIds: List<Int> = emptyList()
    private var lastNsdSignature: Triple<Int, Boolean, LanModeId>? = null

    var roleMode by mutableStateOf(LanRoleMode.NONE)
        private set
    var snapshot by mutableStateOf<LanPublicSnapshot?>(null)
        private set
    var localSessionId by mutableIntStateOf(-1)
        private set
    var privateCard by mutableStateOf<LanPrivateRoleCard?>(null)
        private set
    var privateCardRevealed by mutableStateOf(false)
    var showMyCluesSheet by mutableStateOf(false)

    var hostAddressInfo by mutableStateOf<Pair<LocalNetworkHealth, String?>>(
        LocalNetworkHealth.WIFI_OR_HOTSPOT_READY to null
    )
        private set
    var hostPort by mutableIntStateOf(0)
        private set
    var pairingPin by mutableStateOf("")
        private set
    var certSha256 by mutableStateOf("")
        private set
    var inviteUri by mutableStateOf("")
        private set
    var qrBitmap by mutableStateOf<Bitmap?>(null)
        private set

    var discoveredRooms by mutableStateOf<List<DiscoveredLanRoom>>(emptyList())
        private set
    var discoveryStatus by mutableStateOf("Ready")
        private set
    var isDiscoveryRunning by mutableStateOf(false)
        private set

    var manualJoinConnecting by mutableStateOf(false)
        private set
    var reconnectingAttempt by mutableIntStateOf(0)
        private set
    var fatalError by mutableStateOf<Pair<String, String>?>(null)
        private set
    var statusBanner by mutableStateOf("")

    var busyAction by mutableStateOf(false)
        private set
    var hostPoolCount by mutableIntStateOf(0)
        private set
    var hostLanguageCounts by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    var selectedVoteTargetSid by mutableStateOf<Int?>(null)
    var votedRoundId by mutableIntStateOf(0)
    var speakingOrderDismissedRound by mutableIntStateOf(0)
    var pendingReconnectTicket by mutableStateOf<LanReconnectTicket?>(null)
        private set

    init {
        scope.launch(Dispatchers.IO) {
            val loaded = ticketStore.loadValid()
            withContext(Dispatchers.Main.immediate) {
                pendingReconnectTicket = loaded
            }
        }
        if (discoveryManager != null) {
            discoveryCollectJob = scope.launch(Dispatchers.Main.immediate) {
                launch {
                    discoveryManager.discoveredRooms.collect { rooms ->
                        discoveredRooms = rooms
                    }
                }
                launch {
                    discoveryManager.discoveryStatus.collect { msg ->
                        discoveryStatus = msg
                    }
                }
            }
        }
    }

    fun inspectLocalNetwork() {
        val ctx = appContext ?: return
        scope.launch(Dispatchers.IO) {
            val diag = LanNetworkDiagnostics.inspectNetwork(ctx)
            withContext(Dispatchers.Main.immediate) {
                hostAddressInfo = diag
            }
        }
    }

    fun refreshHostPoolEstimate(settings: LanLobbySettings) {
        if (settings.modeId == LanModeId.WORD_IMPOSTOR) {
            val count = wordDeck.count {
                settings.wordCategory == "Random" || it.language == settings.wordCategory
            }
            hostPoolCount = count
            val currentSnap = snapshot
            if (roleMode == LanRoleMode.HOST && currentSnap != null && currentSnap.settings.playablePoolCount != count) {
                hostServer?.updateSettings(currentSnap.settings.copy(playablePoolCount = count))
            }
            return
        }
        poolCountJob?.cancel()
        poolCountJob = scope.launch(Dispatchers.IO) {
            val inMemAll = combinedLibraryProvider()
            val byLang = linkedMapOf<String, Int>()
            supportedLanguages.keys.forEach { code ->
                byLang[code] = eligibleMoviePoolFor(inMemAll, code, settings.releaseDecade).size
            }
            val bundledReady = bundledReadyProvider()
            val repository = repo
            if (repository != null && bundledReady) {
                val bundledByLang = repository.bundledCountsByLanguage(
                    languages = supportedLanguages.keys,
                    releaseDecade = settings.releaseDecade,
                    allowCharacters = false,
                    minClues = 2,
                    inMemoryMovies = inMemAll
                )
                supportedLanguages.keys.forEach { code ->
                    byLang[code] = (byLang[code] ?: 0) + (bundledByLang[code] ?: 0)
                }
            }
            val matching = byLang[settings.language] ?: eligibleMoviePoolFor(
                inMemAll,
                settings.language,
                settings.releaseDecade
            ).size
            withContext(Dispatchers.Main.immediate) {
                hostLanguageCounts = byLang
                hostPoolCount = matching
                val srv = hostServer
                val snap = snapshot
                if (roleMode == LanRoleMode.HOST && srv != null && snap != null &&
                    snap.settings.playablePoolCount != matching
                ) {
                    srv.updateSettings(snap.settings.copy(playablePoolCount = matching))
                }
            }
        }
    }

    fun createAndHostRoom(
        roomName: String,
        initialSettings: LanLobbySettings,
        onReady: () -> Unit
    ) {
        closeOrLeaveRoom()
        busyAction = true
        statusBanner = ""
        fatalError = null
        val hostProfile = profileProvider()
        scope.launch(Dispatchers.IO) {
            try {
                val netInfo = appContext?.let { LanNetworkDiagnostics.inspectNetwork(it) }
                    ?: (LocalNetworkHealth.WIFI_OR_HOTSPOT_READY to "127.0.0.1")
                val cleanRoomName = roomName.trim().ifBlank { "${hostProfile.displayName}'s Room" }.take(24)
                val pin = LanCrypto.generatePairingPin(6)
                val roomId = LanCrypto.generateNonce().take(8)
                val identity = LanCrypto.createHostIdentity("FakeFrame-$roomId")
                val initialPool = computeQuickPoolCount(initialSettings)
                val seededSettings = initialSettings.copy(playablePoolCount = initialPool)
                val engine = LanRoomEngine(
                    roomId = roomId,
                    initialRoomName = cleanRoomName,
                    hostProfile = hostProfile,
                    pairingPin = pin,
                    certSha256Hex = identity.certSha256Hex,
                    impostorSelector = impostorSelector
                ).also {
                    it.updateSettings(it.hostSessionId, seededSettings)
                }
                val srv = LanHostServer(
                    engine = engine,
                    identity = identity,
                    scope = scope,
                    onStateUpdated = { newSnap, hostCard ->
                        applyIncomingSnapshot(newSnap, hostCard)
                    }
                )
                val boundPort = srv.start(0)
                val bestIp = netInfo.second ?: "127.0.0.1"
                val invite = LanInvitePayload(
                    hostIp = bestIp,
                    port = boundPort,
                    roomId = roomId,
                    pairingCode = pin,
                    certSha256 = identity.certSha256Hex
                )
                val uri = invite.toUriString()
                val qr = if (appContext != null) LanQrGenerator.generateBitmap(uri, 768) else null
                val initSnap = engine.publicSnapshot()
                lastNsdSignature = Triple(initSnap.members.size, initSnap.isLocked, initSnap.settings.modeId)
                discoveryManager?.registerHostService(initSnap, boundPort)
                appContext?.let { LanHostService.start(it, cleanRoomName, isHost = true) }

                withContext(Dispatchers.Main.immediate) {
                    hostServer = srv
                    roleMode = LanRoleMode.HOST
                    localSessionId = engine.hostSessionId
                    hostAddressInfo = netInfo
                    hostPort = boundPort
                    pairingPin = pin
                    certSha256 = identity.certSha256Hex
                    inviteUri = uri
                    qrBitmap = qr
                    snapshot = initSnap
                    hostPoolCount = initialPool
                    busyAction = false
                    refreshHostPoolEstimate(seededSettings)
                    onReady()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                withContext(Dispatchers.Main.immediate) {
                    busyAction = false
                    statusBanner = e.message?.takeIf { it.isNotBlank() } ?: "Could not start LAN host."
                }
            }
        }
    }

    private fun computeQuickPoolCount(settings: LanLobbySettings): Int =
        if (settings.modeId == LanModeId.WORD_IMPOSTOR) {
            wordDeck.count { settings.wordCategory == "Random" || it.language == settings.wordCategory }
        } else {
            eligibleMoviePoolFor(combinedLibraryProvider(), settings.language, settings.releaseDecade).size
        }

    fun updateHostSettings(newSettings: LanLobbySettings) {
        if (roleMode != LanRoleMode.HOST) return
        val srv = hostServer ?: return
        srv.updateSettings(newSettings)
        refreshHostPoolEstimate(newSettings)
    }

    fun toggleRoomLock() {
        if (roleMode != LanRoleMode.HOST) return
        val current = snapshot?.isLocked ?: false
        hostServer?.setRoomLocked(!current)
    }

    fun kickMember(targetSid: Int) {
        if (roleMode != LanRoleMode.HOST || targetSid == localSessionId) return
        hostServer?.removePlayer(targetSid)
    }

    fun startHostRound() {
        if (roleMode != LanRoleMode.HOST || busyAction) return
        val currentSnap = snapshot ?: return
        val srv = hostServer ?: return
        val s = currentSnap.settings

        if (s.modeId == LanModeId.WORD_IMPOSTOR) {
            val pool = wordDeck.filter { s.wordCategory == "Random" || it.language == s.wordCategory }
            val fresh = pool.filter { it.id !in recentLanMovieIds }
            val picked = (fresh.ifEmpty { pool }).randomOrNull(rng)
            if (picked == null) {
                statusBanner = "No words available in this category."
                return
            }
            recentLanMovieIds = (recentLanMovieIds + picked.id).takeLast((pool.size - 1).coerceIn(0, 30))
            val out = srv.startRound(picked)
            if (out is LanRoomEngine.ActionOutcome.Rejected) {
                statusBanner = out.message
            } else {
                statusBanner = ""
            }
            return
        }

        busyAction = true
        statusBanner = ""
        scope.launch(Dispatchers.IO) {
            try {
                val allInMemory = combinedLibraryProvider()
                val inMemPool = eligibleMoviePoolFor(allInMemory, s.language, s.releaseDecade)
                var activeMem = inMemPool.filter { it.id !in recentLanMovieIds }
                val repository = repo
                val bundledReady = bundledReadyProvider()
                var effectiveRecent = recentLanMovieIds.toSet()

                var bundledEligible = if (repository != null && bundledReady) {
                    repository.bundledPlayableCountForPick(
                        language = s.language,
                        releaseDecade = s.releaseDecade,
                        allowCharacters = false,
                        minClues = 2,
                        inMemoryMovies = allInMemory,
                        recentIds = effectiveRecent
                    )
                } else 0

                if (activeMem.isEmpty() && bundledEligible == 0) {
                    effectiveRecent = emptySet()
                    activeMem = inMemPool
                    bundledEligible = if (repository != null && bundledReady) {
                        repository.bundledPlayableCountForPick(
                            language = s.language,
                            releaseDecade = s.releaseDecade,
                            allowCharacters = false,
                            minClues = 2,
                            inMemoryMovies = allInMemory,
                            recentIds = emptySet()
                        )
                    } else 0
                }

                var selected: Movie? = null
                val totalEligible = activeMem.size + bundledEligible
                if (totalEligible > 0) {
                    val tryBundledFirst = when {
                        activeMem.isEmpty() -> true
                        bundledEligible <= 0 -> false
                        s.language == "all" && s.popularityTier == "popular" -> rng.nextDouble() >= 0.72
                        s.language == "all" && s.popularityTier == "balanced" -> rng.nextDouble() >= 0.55
                        else -> rng.nextInt(totalEligible) >= activeMem.size
                    }
                    if (tryBundledFirst && repository != null && bundledEligible > 0) {
                        repeat(6) {
                            val offset = pickPopularRankedIndex(bundledEligible, s.popularityTier, rng)
                            val candidate = repository.pickBundledAtOffset(
                                language = s.language,
                                releaseDecade = s.releaseDecade,
                                allowCharacters = false,
                                minClues = 2,
                                inMemoryMovies = allInMemory,
                                recentIds = effectiveRecent,
                                offset = offset
                            )
                            if (candidate != null && safeGenreForClue(candidate) != null && safeMainActorForClue(candidate) != null) {
                                selected = candidate
                                return@repeat
                            }
                        }
                    }
                    if (selected == null && activeMem.isNotEmpty()) {
                        selected = pickPopularInMemoryMovie(activeMem, s.language, s.popularityTier, rng)
                    }
                }

                withContext(Dispatchers.Main.immediate) {
                    busyAction = false
                    val movie = selected
                    if (movie == null) {
                        statusBanner = "No movies match these filters with Genre + Main Actor clues."
                        return@withContext
                    }
                    recentLanMovieIds = (recentLanMovieIds + movie.id).takeLast(24)
                    val out = srv.startRound(movie)
                    if (out is LanRoomEngine.ActionOutcome.Rejected) {
                        statusBanner = out.message
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                withContext(Dispatchers.Main.immediate) {
                    busyAction = false
                    statusBanner = e.message?.takeIf { it.isNotBlank() } ?: "Failed to pick movie for LAN round."
                }
            }
        }
    }

    fun startDiscovery() {
        inspectLocalNetwork()
        isDiscoveryRunning = true
        discoveryManager?.startDiscovery()
    }

    fun stopDiscovery() {
        isDiscoveryRunning = false
        discoveryManager?.stopDiscovery()
    }

    fun joinFromInviteUri(rawUri: String, onSuccessNavigate: () -> Unit): Boolean {
        val parsed = LanInvitePayload.parse(rawUri)
        if (parsed == null) {
            statusBanner = "Invalid Fake Frame room QR code."
            return false
        }
        if (parsed.protocolVersion != LAN_PROTOCOL_VERSION) {
            statusBanner = "Incompatible app version (QR v${parsed.protocolVersion} vs v$LAN_PROTOCOL_VERSION)."
            return false
        }
        joinManual(
            hostIp = parsed.hostIp,
            port = parsed.port,
            pin = parsed.pairingCode,
            roomId = parsed.roomId,
            expectedCertSha256 = parsed.certSha256,
            onSuccessNavigate = onSuccessNavigate
        )
        return true
    }

    fun joinManual(
        hostIp: String,
        port: Int,
        pin: String,
        roomId: String? = null,
        expectedCertSha256: String? = null,
        onSuccessNavigate: () -> Unit
    ) {
        val cleanIp = hostIp.trim()
        val cleanPin = pin.filter { it.isDigit() }
        if (cleanIp.isBlank()) {
            statusBanner = "Enter the host IP address shown in the room."
            return
        }
        if (port !in 1..65535) {
            statusBanner = "Enter a valid port between 1 and 65535."
            return
        }
        if (cleanPin.length !in 4..12) {
            statusBanner = "Enter the 6-digit pairing PIN shown on the host screen."
            return
        }

        closeOrLeaveRoom()
        stopDiscovery()
        manualJoinConnecting = true
        statusBanner = ""
        fatalError = null

        val profile = profileProvider()
        lateinit var connRef: LanClientConnection
        connRef = LanClientConnection(
            hostIp = cleanIp,
            port = port,
            roomId = roomId,
            pairingPin = cleanPin,
            expectedCertSha256Hex = expectedCertSha256,
            profile = profile,
            scope = scope,
            onJoined = { sid, snap, fp ->
                val (_, tok) = connRef.currentSessionCredentials()
                val ticket = if (tok.isNotBlank()) {
                    LanReconnectTicket(
                        roomId = snap.roomId,
                        roomName = snap.roomName,
                        hostIp = cleanIp,
                        port = port,
                        sessionPlayerId = sid,
                        sessionToken = tok,
                        certSha256 = fp,
                        savedAtMs = System.currentTimeMillis()
                    )
                } else null
                if (ticket != null) ticketStore.save(ticket)
                appContext?.let { LanHostService.start(it, snap.roomName, isHost = false) }
                scope.launch(Dispatchers.Main.immediate) {
                    localSessionId = sid
                    certSha256 = fp
                    roleMode = LanRoleMode.CLIENT
                    manualJoinConnecting = false
                    reconnectingAttempt = 0
                    fatalError = null
                    pendingReconnectTicket = null
                    applySnapshotState(snap, null)
                    onSuccessNavigate()
                }
            },
            onSnapshot = { snap ->
                scope.launch(Dispatchers.Main.immediate) {
                    reconnectingAttempt = 0
                    applySnapshotState(snap, null)
                }
            },
            onPrivateCard = { card ->
                scope.launch(Dispatchers.Main.immediate) {
                    privateCard = card
                }
            },
            onReconnecting = { attempt ->
                scope.launch(Dispatchers.Main.immediate) {
                    reconnectingAttempt = attempt
                }
            },
            onRejectedOrClosed = { code, message ->
                if (code in setOf("removed", "room_closed", "unauthorized", "reconnect_failed")) {
                    ticketStore.clear()
                }
                scope.launch(Dispatchers.Main.immediate) {
                    manualJoinConnecting = false
                    reconnectingAttempt = 0
                    pendingReconnectTicket = null
                    if (roleMode == LanRoleMode.NONE) {
                        statusBanner = message
                    } else {
                        fatalError = code to message
                    }
                }
            }
        )
        clientConn = connRef
        connRef.connect()
    }

    fun clearSavedReconnectTicket() {
        pendingReconnectTicket = null
        scope.launch(Dispatchers.IO) { ticketStore.clear() }
    }

    fun rejoinSavedTicket(ticket: LanReconnectTicket, onSuccessNavigate: () -> Unit) {
        closeOrLeaveRoom(preserveTicket = true)
        stopDiscovery()
        manualJoinConnecting = true
        statusBanner = ""
        fatalError = null
        var navigated = false

        val conn = LanClientConnection(
            hostIp = ticket.hostIp,
            port = ticket.port,
            roomId = ticket.roomId,
            pairingPin = "",
            expectedCertSha256Hex = ticket.certSha256,
            profile = profileProvider(),
            scope = scope,
            onJoined = { _, _, _ -> },
            onSnapshot = { snap ->
                appContext?.let { LanHostService.start(it, snap.roomName, isHost = false) }
                scope.launch(Dispatchers.Main.immediate) {
                    localSessionId = ticket.sessionPlayerId
                    certSha256 = ticket.certSha256
                    roleMode = LanRoleMode.CLIENT
                    manualJoinConnecting = false
                    reconnectingAttempt = 0
                    pendingReconnectTicket = null
                    applySnapshotState(snap, null)
                    if (!navigated) {
                        navigated = true
                        onSuccessNavigate()
                    }
                }
            },
            onPrivateCard = { card ->
                scope.launch(Dispatchers.Main.immediate) { privateCard = card }
            },
            onReconnecting = { attempt ->
                scope.launch(Dispatchers.Main.immediate) { reconnectingAttempt = attempt }
            },
            onRejectedOrClosed = { _, msg ->
                scope.launch(Dispatchers.Main.immediate) {
                    manualJoinConnecting = false
                    pendingReconnectTicket = null
                    statusBanner = msg
                }
                scope.launch(Dispatchers.IO) { ticketStore.clear() }
            },
            initialSessionPlayerId = ticket.sessionPlayerId,
            initialSessionToken = ticket.sessionToken
        )
        clientConn = conn
        conn.connect()
    }

    fun retryReconnectNow() {
        clientConn?.retryNow()
    }

    fun onAppResume() {
        if (roleMode == LanRoleMode.CLIENT) {
            clientConn?.retryNow()
        }
    }

    fun setClientLobbyReady(ready: Boolean) {
        clientConn?.sendReadyLobby(ready)
    }

    fun markLocalRoleReady() {
        val round = snapshot?.roundId ?: return
        if (roleMode == LanRoleMode.HOST) {
            hostServer?.markHostRoleReady()
        } else if (roleMode == LanRoleMode.CLIENT) {
            clientConn?.sendRoleCardReady(round)
        }
    }

    fun hostAdvanceFromReveal() {
        if (roleMode == LanRoleMode.HOST) hostServer?.advanceFromReveal()
    }

    fun hostBeginDiscussion() {
        if (roleMode == LanRoleMode.HOST) hostServer?.beginDiscussionFromOrder()
    }

    fun hostBeginVoting() {
        if (roleMode == LanRoleMode.HOST) hostServer?.beginVoting()
    }

    fun hostCloseVotingEarly() {
        if (roleMode == LanRoleMode.HOST) hostServer?.closeVotingEarly()
    }

    fun hostTogglePause() {
        if (roleMode != LanRoleMode.HOST) return
        val currentlyPaused = snapshot?.phase == LanPhase.PAUSED
        hostServer?.setPaused(!currentlyPaused)
    }

    fun hostReturnToLobby() {
        if (roleMode == LanRoleMode.HOST) hostServer?.returnToLobby()
    }

    fun hostResetScores() {
        if (roleMode == LanRoleMode.HOST) hostServer?.resetScores()
    }

    fun submitLocalVote(targetSid: Int) {
        val round = snapshot?.roundId ?: return
        if (targetSid == localSessionId) return
        selectedVoteTargetSid = targetSid
        votedRoundId = round
        if (roleMode == LanRoleMode.HOST) {
            hostServer?.submitHostVote(targetSid)
        } else if (roleMode == LanRoleMode.CLIENT) {
            clientConn?.sendVote(round, targetSid)
        }
    }

    fun clearFatalError() {
        fatalError = null
        closeOrLeaveRoom()
    }

    fun hasSensitiveOverlayVisible(): Boolean {
        val ph = snapshot?.phase
        return (ph == LanPhase.ROLE_REVEAL && privateCardRevealed) || showMyCluesSheet
    }

    fun hideSensitiveOverlaysOnBackground() {
        privateCardRevealed = false
        showMyCluesSheet = false
    }

    fun onViewModelCleared() {
        val keepClientTicket = roleMode == LanRoleMode.CLIENT
        closeOrLeaveRoom(preserveTicket = keepClientTicket)
    }

    fun closeOrLeaveRoom(preserveTicket: Boolean = false) {
        stopDiscovery()
        discoveryManager?.unregisterHostService()
        appContext?.let { LanHostService.stop(it) }
        hostServer?.stop()
        hostServer = null
        clientConn?.disconnectAndLeave()
        clientConn = null
        lastNsdSignature = null
        if (!preserveTicket) {
            pendingReconnectTicket = null
            scope.launch(Dispatchers.IO) { ticketStore.clear() }
        }

        roleMode = LanRoleMode.NONE
        snapshot = null
        localSessionId = -1
        privateCard = null
        privateCardRevealed = false
        showMyCluesSheet = false
        hostPort = 0
        pairingPin = ""
        certSha256 = ""
        inviteUri = ""
        qrBitmap = null
        manualJoinConnecting = false
        reconnectingAttempt = 0
        fatalError = null
        busyAction = false
        selectedVoteTargetSid = null
        votedRoundId = 0
        speakingOrderDismissedRound = 0
    }

    private fun applyIncomingSnapshot(newSnap: LanPublicSnapshot, hostCard: LanPrivateRoleCard?) {
        scope.launch(Dispatchers.Main.immediate) {
            applySnapshotState(newSnap, hostCard)
            if (roleMode == LanRoleMode.HOST && newSnap.phase == LanPhase.LOBBY && hostPort > 0) {
                val sig = Triple(newSnap.members.size, newSnap.isLocked, newSnap.settings.modeId)
                if (sig != lastNsdSignature) {
                    lastNsdSignature = sig
                    discoveryManager?.registerHostService(newSnap, hostPort)
                }
            }
        }
    }

    private fun applySnapshotState(newSnap: LanPublicSnapshot, hostCard: LanPrivateRoleCard?) {
        val prevRound = snapshot?.roundId ?: -1
        val prevPhase = snapshot?.phase
        snapshot = newSnap
        if (hostCard != null) {
            privateCard = hostCard
        }
        if (newSnap.roundId != prevRound || newSnap.phase == LanPhase.LOBBY) {
            privateCardRevealed = false
            showMyCluesSheet = false
            selectedVoteTargetSid = null
            if (newSnap.phase == LanPhase.LOBBY) {
                privateCard = null
                votedRoundId = 0
                speakingOrderDismissedRound = 0
            }
        } else if (newSnap.phase != prevPhase && newSnap.phase != LanPhase.ROLE_REVEAL) {
            privateCardRevealed = false
            if (newSnap.phase !in setOf(LanPhase.SPEAKING_ORDER, LanPhase.DISCUSSION, LanPhase.VOTING)) {
                showMyCluesSheet = false
            }
        }
    }

    private fun eligibleMoviePoolFor(
        allMovies: List<Movie>,
        language: String,
        releaseDecade: Int
    ): List<Movie> = allMovies.filter { m ->
        com.fakeframes.game.matchesMovieFilters(m, language, releaseDecade) &&
            safeGenreForClue(m) != null &&
            safeMainActorForClue(m) != null
    }
}
