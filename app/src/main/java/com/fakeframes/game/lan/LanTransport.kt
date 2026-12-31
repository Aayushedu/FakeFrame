package com.fakeframes.game.lan

import com.fakeframes.game.Movie
import com.fakeframes.game.PlayerProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.SocketException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

class LanHostServer(
    private val engine: LanRoomEngine,
    private val identity: LanCrypto.HostTlsIdentity,
    private val scope: CoroutineScope,
    private val onStateUpdated: (LanPublicSnapshot, LanPrivateRoleCard?) -> Unit
) {
    private data class ClientHandle(
        val sessionPlayerId: Int,
        val socket: SSLSocket,
        val output: DataOutputStream,
        val writeLock: Any = Any()
    ) {
        fun send(env: LanEnvelope): Boolean = synchronized(writeLock) {
            return try {
                writeLanFrame(output, env)
                true
            } catch (_: IOException) {
                false
            }
        }
    }

    private val clients = ConcurrentHashMap<Int, ClientHandle>()
    private val sendQueue = Channel<() -> Unit>(Channel.UNLIMITED)
    private var serverSocket: SSLServerSocket? = null
    private var acceptJob: Job? = null
    private var timerJob: Job? = null
    private var sendWorkerJob: Job? = null

    @Volatile
    var boundPort: Int = 0
        private set

    fun start(requestedPort: Int = 0): Int {
        if (serverSocket != null) return boundPort
        val ss = identity.sslContext.serverSocketFactory.createServerSocket() as SSLServerSocket
        ss.reuseAddress = true
        ss.bind(InetSocketAddress("0.0.0.0", requestedPort))
        serverSocket = ss
        boundPort = ss.localPort

        sendWorkerJob = scope.launch(Dispatchers.IO) {
            for (task in sendQueue) {
                runCatching { task() }
            }
        }

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !ss.isClosed) {
                val sock = try {
                    ss.accept() as SSLSocket
                } catch (_: SocketException) {
                    break
                } catch (_: IOException) {
                    continue
                }
                launch(Dispatchers.IO) {
                    handleIncomingSocket(sock)
                }
            }
        }

        timerJob = scope.launch(Dispatchers.IO) {
            var nextTickMono = System.nanoTime() + 1_000_000_000L
            while (isActive && !ss.isClosed) {
                val now = System.nanoTime()
                val sleepMs = ((nextTickMono - now) / 1_000_000L).coerceIn(100L, 1_000L)
                delay(sleepMs)
                if (System.nanoTime() >= nextTickMono) {
                    nextTickMono += 1_000_000_000L
                    if (engine.phase == LanPhase.DISCUSSION) {
                        val expired = engine.tickDiscussionSecond()
                        val rem = engine.discussionSecondsRemaining()
                        if (expired) {
                            broadcastState()
                        } else if (rem <= 10 || rem % 5 == 0) {
                            broadcastState()
                        }
                    }
                }
            }
        }

        notifyHostListener()
        return boundPort
    }

    fun startRound(selectedMovie: Movie, actionId: String = UUID.randomUUID().toString()): LanRoomEngine.ActionOutcome {
        val outcome = engine.startRound(engine.hostSessionId, selectedMovie, actionId)
        if (outcome is LanRoomEngine.ActionOutcome.Applied && outcome.snapshotChanged) {
            broadcastState(sendPrivateCards = outcome.privateCardsChanged)
        }
        return outcome
    }

    fun updateSettings(newSettings: LanLobbySettings): LanRoomEngine.ActionOutcome {
        val out = engine.updateSettings(engine.hostSessionId, newSettings)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun setRoomLocked(locked: Boolean): LanRoomEngine.ActionOutcome {
        val out = engine.setRoomLocked(engine.hostSessionId, locked)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun removePlayer(targetSessionId: Int): LanRoomEngine.ActionOutcome {
        val handle = clients.remove(targetSessionId)
        val out = engine.removePlayerByHost(engine.hostSessionId, targetSessionId)
        if (handle != null) {
            val env = LanEnvelope(
                type = LanMessageType.SESSION_CLOSED,
                roomId = engine.roomId,
                stateRevision = engine.stateRevision,
                payload = JSONObject()
                    .put("code", "removed")
                    .put("message", "You were removed from the room by the host.")
            )
            sendQueue.trySend {
                handle.send(env)
                runCatching { handle.socket.close() }
            }
        }
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) {
            broadcastState()
        }
        return out
    }

    fun advanceFromReveal(): LanRoomEngine.ActionOutcome {
        val out = engine.advanceFromRoleRevealByHost(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun markHostRoleReady(): LanRoomEngine.ActionOutcome {
        val out = engine.markRoleCardReady(engine.hostSessionId, engine.roundId, UUID.randomUUID().toString())
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun beginDiscussionFromOrder(): LanRoomEngine.ActionOutcome {
        val out = engine.beginDiscussionFromOrder(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun beginVoting(): LanRoomEngine.ActionOutcome {
        val out = engine.beginVoting(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun closeVotingEarly(): LanRoomEngine.ActionOutcome {
        val out = engine.closeVotingEarlyByHost(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun setPaused(paused: Boolean, reason: String = "Paused by host"): LanRoomEngine.ActionOutcome {
        val out = engine.setHostPaused(engine.hostSessionId, paused, reason)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun submitHostVote(targetSessionId: Int): LanRoomEngine.ActionOutcome {
        val out = engine.submitVote(engine.hostSessionId, targetSessionId, engine.roundId, UUID.randomUUID().toString())
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun returnToLobby(): LanRoomEngine.ActionOutcome {
        val out = engine.returnToLobby(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun resetScores(): LanRoomEngine.ActionOutcome {
        val out = engine.resetScores(engine.hostSessionId)
        if (out is LanRoomEngine.ActionOutcome.Applied && out.snapshotChanged) broadcastState()
        return out
    }

    fun stop() {
        engine.closeSession(engine.hostSessionId)
        val snap = engine.publicSnapshot()
        val closeEnv = LanEnvelope(
            type = LanMessageType.SESSION_CLOSED,
            roomId = engine.roomId,
            roundId = snap.roundId,
            stateRevision = snap.stateRevision,
            payload = JSONObject()
                .put("code", "room_closed")
                .put("message", "Host ended the LAN room.")
        )
        val activeHandles = clients.values.toList()
        clients.clear()
        val ss = serverSocket
        serverSocket = null
        boundPort = 0
        timerJob?.cancel()
        acceptJob?.cancel()
        sendWorkerJob?.cancel()
        sendQueue.close()
        scope.launch(Dispatchers.IO) {
            activeHandles.forEach { h ->
                h.send(closeEnv)
                runCatching { h.socket.close() }
            }
            runCatching { ss?.close() }
        }
    }

    private fun handleIncomingSocket(socket: SSLSocket) {
        var authSid: Int? = null
        try {
            socket.soTimeout = 12_000
            socket.startHandshake()
            val input = DataInputStream(BufferedInputStream(socket.inputStream))
            val output = DataOutputStream(BufferedOutputStream(socket.outputStream))
            val remoteKey = socket.inetAddress?.hostAddress ?: "unknown"
            val serverChallenge = LanCrypto.generateNonce()

            writeLanFrame(
                output,
                LanEnvelope(
                    type = LanMessageType.AUTH_CHALLENGE,
                    roomId = engine.roomId,
                    payload = JSONObject()
                        .put("challenge", serverChallenge)
                        .put("fp", identity.certSha256Hex)
                )
            )

            val authMsg = try {
                readLanFrame(input)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: LanVersionMismatchException) {
                writeLanFrame(
                    output,
                    LanEnvelope(
                        type = LanMessageType.JOIN_REJECTED,
                        roomId = engine.roomId,
                        payload = JSONObject()
                            .put("code", "version_mismatch")
                            .put("message", "Incompatible app version (protocol v${e.remoteVersion} vs v$LAN_PROTOCOL_VERSION).")
                    )
                )
                return
            } ?: return

            val acceptedHandle: ClientHandle? = when (authMsg.type) {
                LanMessageType.JOIN_REQUEST -> {
                    val p = authMsg.payload
                    when (val outcome = engine.tryJoin(
                        remoteKey = remoteKey,
                        pairingProof = p.optString("proof", ""),
                        serverChallenge = serverChallenge,
                        clientNonce = p.optString("nonce", ""),
                        profileName = p.optString("name", "Player"),
                        avatarIndex = p.optInt("av", 0),
                        colorIndex = p.optInt("col", 0),
                        frameId = p.optString("frame", "none")
                    )) {
                        is LanRoomEngine.JoinOutcome.Accepted -> {
                            val h = ClientHandle(outcome.member.sessionPlayerId, socket, output)
                            clients[outcome.member.sessionPlayerId] = h
                            h.send(
                                LanEnvelope(
                                    type = LanMessageType.JOIN_ACCEPTED,
                                    roomId = engine.roomId,
                                    roundId = outcome.snapshot.roundId,
                                    stateRevision = outcome.snapshot.stateRevision,
                                    payload = JSONObject()
                                        .put("sid", outcome.member.sessionPlayerId)
                                        .put("token", outcome.member.sessionToken)
                                        .put("snapshot", outcome.snapshot.toJson())
                                )
                            )
                            h
                        }
                        is LanRoomEngine.JoinOutcome.Rejected -> {
                            writeLanFrame(
                                output,
                                LanEnvelope(
                                    type = LanMessageType.JOIN_REJECTED,
                                    roomId = engine.roomId,
                                    payload = JSONObject()
                                        .put("code", outcome.code)
                                        .put("message", outcome.message)
                                )
                            )
                            null
                        }
                    }
                }
                LanMessageType.RECONNECT_REQUEST -> {
                    val p = authMsg.payload
                    when (val outcome = engine.tryReconnect(
                        sessionToken = p.optString("token", ""),
                        claimedSessionId = p.optInt("sid", -1)
                    )) {
                        is LanRoomEngine.ReconnectOutcome.Accepted -> {
                            val sid = outcome.member.sessionPlayerId
                            clients.remove(sid)?.let { old -> runCatching { old.socket.close() } }
                            val h = ClientHandle(sid, socket, output)
                            clients[sid] = h
                            h.send(
                                LanEnvelope(
                                    type = LanMessageType.RECONNECT_ACCEPTED,
                                    roomId = engine.roomId,
                                    roundId = outcome.snapshot.roundId,
                                    stateRevision = outcome.snapshot.stateRevision,
                                    payload = JSONObject()
                                        .put("sid", sid)
                                        .put("snapshot", outcome.snapshot.toJson())
                                        .apply {
                                            outcome.privateCard?.let { put("privateCard", it.toJson()) }
                                        }
                                )
                            )
                            h
                        }
                        is LanRoomEngine.ReconnectOutcome.Rejected -> {
                            writeLanFrame(
                                output,
                                LanEnvelope(
                                    type = LanMessageType.JOIN_REJECTED,
                                    roomId = engine.roomId,
                                    payload = JSONObject()
                                        .put("code", outcome.code)
                                        .put("message", outcome.message)
                                )
                            )
                            null
                        }
                    }
                }
                else -> {
                    writeLanFrame(
                        output,
                        LanEnvelope(
                            type = LanMessageType.JOIN_REJECTED,
                            roomId = engine.roomId,
                            payload = JSONObject()
                                .put("code", "unauthorized")
                                .put("message", "Authentication required before sending game actions.")
                        )
                    )
                    null
                }
            }

            if (acceptedHandle == null) return
            authSid = acceptedHandle.sessionPlayerId
            socket.soTimeout = 45_000
            broadcastState(excludeSid = null)

            while (!socket.isClosed) {
                val frame = try {
                    readLanFrame(input)
                } catch (_: IOException) {
                    break
                } ?: break
                processClientMessage(acceptedHandle, frame)
            }
        } catch (_: Exception) {
            // Socket/TLS handshake interrupted or timed out cleanly
        } finally {
            val sid = authSid
            if (sid != null) {
                val current = clients[sid]
                if (current != null && current.socket === socket) {
                    clients.remove(sid)
                    if (engine.markDisconnected(sid)) {
                        broadcastState()
                    }
                }
            }
            runCatching { socket.close() }
        }
    }

    private fun processClientMessage(handle: ClientHandle, env: LanEnvelope) {
        val sid = handle.sessionPlayerId
        if (env.type == LanMessageType.PING) {
            handle.send(
                LanEnvelope(
                    type = LanMessageType.PONG,
                    roomId = engine.roomId,
                    roundId = engine.roundId,
                    stateRevision = engine.stateRevision
                )
            )
            return
        }
        if (env.type == LanMessageType.LEAVE_ROOM) {
            clients.remove(sid)
            if (engine.leaveRoom(sid)) {
                broadcastState()
            }
            runCatching { handle.socket.close() }
            return
        }

        val outcome: LanRoomEngine.ActionOutcome = when (env.type) {
            LanMessageType.PLAYER_READY -> {
                if (engine.phase == LanPhase.LOBBY) {
                    engine.setPlayerReady(sid, env.payload.optBoolean("ready", false), env.actionId)
                } else {
                    engine.markRoleCardReady(sid, env.roundId, env.actionId)
                }
            }
            LanMessageType.SUBMIT_ACTION -> {
                when (env.payload.optString("action", "")) {
                    "role_ready" -> engine.markRoleCardReady(sid, env.roundId, env.actionId)
                    else -> LanRoomEngine.ActionOutcome.Rejected("unknown_action", "Unsupported client action.")
                }
            }
            LanMessageType.SUBMIT_VOTE -> {
                engine.submitVote(
                    voterSessionId = sid,
                    targetSessionId = env.payload.optInt("targetSid", -1),
                    submittedRoundId = env.roundId,
                    actionId = env.actionId
                )
            }
            LanMessageType.UPDATE_GAME_SETTINGS,
            LanMessageType.START_GAME,
            LanMessageType.LOCK_ROOM,
            LanMessageType.REMOVE_PLAYER,
            LanMessageType.END_SESSION -> {
                LanRoomEngine.ActionOutcome.Rejected("forbidden", "Host-only control.")
            }
            else -> LanRoomEngine.ActionOutcome.Rejected("unsupported", "Unsupported message in current state.")
        }

        when (outcome) {
            is LanRoomEngine.ActionOutcome.Applied -> {
                handle.send(
                    LanEnvelope(
                        type = LanMessageType.ACTION_ACCEPTED,
                        roomId = engine.roomId,
                        roundId = engine.roundId,
                        stateRevision = engine.stateRevision,
                        actionId = env.actionId
                    )
                )
                if (outcome.snapshotChanged) {
                    broadcastState(sendPrivateCards = outcome.privateCardsChanged)
                }
            }
            is LanRoomEngine.ActionOutcome.Duplicate -> {
                handle.send(
                    LanEnvelope(
                        type = LanMessageType.ACTION_ACCEPTED,
                        roomId = engine.roomId,
                        roundId = engine.roundId,
                        stateRevision = engine.stateRevision,
                        actionId = env.actionId
                    )
                )
            }
            is LanRoomEngine.ActionOutcome.Rejected -> {
                handle.send(
                    LanEnvelope(
                        type = LanMessageType.ACTION_REJECTED,
                        roomId = engine.roomId,
                        roundId = engine.roundId,
                        stateRevision = engine.stateRevision,
                        actionId = env.actionId,
                        payload = JSONObject()
                            .put("code", outcome.code)
                            .put("message", outcome.message)
                    )
                )
            }
        }
    }

    private fun broadcastState(sendPrivateCards: Boolean = false, excludeSid: Int? = null) {
        val snap = engine.publicSnapshot()
        val pubEnv = LanEnvelope(
            type = LanMessageType.PUBLIC_GAME_STATE,
            roomId = engine.roomId,
            roundId = snap.roundId,
            stateRevision = snap.stateRevision,
            payload = snap.toJson()
        )
        val targets = clients.values.toList().filter { excludeSid == null || it.sessionPlayerId != excludeSid }
        val payloads = targets.map { h ->
            val cardEnv = if (sendPrivateCards) {
                engine.privateCardFor(h.sessionPlayerId)?.let { card ->
                    LanEnvelope(
                        type = LanMessageType.PRIVATE_PLAYER_STATE,
                        roomId = engine.roomId,
                        roundId = snap.roundId,
                        stateRevision = snap.stateRevision,
                        payload = card.toJson()
                    )
                }
            } else null
            Triple(h, cardEnv, pubEnv)
        }
        sendQueue.trySend {
            payloads.forEach { (h, cardEnv, pEnv) ->
                if (cardEnv != null) h.send(cardEnv)
                h.send(pEnv)
            }
        }
        notifyHostListener()
    }

    private fun notifyHostListener() {
        val snap = engine.publicSnapshot()
        val hostCard = engine.privateCardFor(engine.hostSessionId)
        onStateUpdated(snap, hostCard)
    }
}

class LanClientConnection(
    private val hostIp: String,
    private val port: Int,
    private val roomId: String?,
    private val pairingPin: String,
    private val expectedCertSha256Hex: String?,
    private val profile: PlayerProfile,
    private val scope: CoroutineScope,
    private val onJoined: (sessionPlayerId: Int, snapshot: LanPublicSnapshot, pinnedCertSha256: String) -> Unit,
    private val onSnapshot: (LanPublicSnapshot) -> Unit,
    private val onPrivateCard: (LanPrivateRoleCard) -> Unit,
    private val onReconnecting: (attempt: Int) -> Unit,
    private val onRejectedOrClosed: (code: String, message: String) -> Unit,
    initialSessionPlayerId: Int = -1,
    initialSessionToken: String = ""
) {
    private val writeLock = Any()

    @Volatile
    private var socket: SSLSocket? = null

    @Volatile
    private var output: DataOutputStream? = null

    @Volatile
    private var stoppedByUser = false

    @Volatile
    private var sessionPlayerId: Int = initialSessionPlayerId

    @Volatile
    private var sessionToken: String = initialSessionToken

    @Volatile
    private var pinnedCertHex: String = expectedCertSha256Hex?.lowercase().orEmpty()

    @Volatile
    private var lastStateRevision: Long = -1L

    @Volatile
    private var lastRoundId: Int = -1

    private val retryWake = Channel<Unit>(Channel.CONFLATED)
    private var connectionJob: Job? = null

    fun connect() {
        stoppedByUser = false
        connectionJob?.cancel()
        connectionJob = scope.launch(Dispatchers.IO) {
            runConnectLoop()
        }
    }

    fun sendReadyLobby(ready: Boolean) {
        sendMessage(
            LanMessageType.PLAYER_READY,
            payload = JSONObject().put("ready", ready)
        )
    }

    fun sendRoleCardReady(roundId: Int) {
        sendMessage(
            LanMessageType.SUBMIT_ACTION,
            roundId = roundId,
            payload = JSONObject().put("action", "role_ready")
        )
    }

    fun sendVote(roundId: Int, targetSessionId: Int) {
        sendMessage(
            LanMessageType.SUBMIT_VOTE,
            roundId = roundId,
            payload = JSONObject().put("targetSid", targetSessionId)
        )
    }

    fun retryNow() {
        if (!stoppedByUser) {
            if (connectionJob?.isActive == true) {
                retryWake.trySend(Unit)
            } else {
                connect()
            }
        }
    }

    fun currentSessionCredentials(): Pair<Int, String> = sessionPlayerId to sessionToken

    fun disconnectAndLeave() {
        stoppedByUser = true
        retryWake.trySend(Unit)
        val out = output
        val sock = socket
        output = null
        socket = null
        connectionJob?.cancel()
        scope.launch(Dispatchers.IO) {
            if (out != null) {
                withTimeoutOrNull(400L) {
                    synchronized(writeLock) {
                        runCatching {
                            writeLanFrame(
                                out,
                                LanEnvelope(
                                    type = LanMessageType.LEAVE_ROOM,
                                    roomId = roomId.orEmpty(),
                                    actionId = UUID.randomUUID().toString()
                                )
                            )
                        }
                    }
                }
            }
            runCatching { sock?.close() }
        }
    }

    private fun sendMessage(
        type: LanMessageType,
        roundId: Int = 0,
        payload: JSONObject = JSONObject()
    ) {
        val out = output ?: return
        scope.launch(Dispatchers.IO) {
            synchronized(writeLock) {
                runCatching {
                    writeLanFrame(
                        out,
                        LanEnvelope(
                            type = type,
                            roomId = roomId.orEmpty(),
                            roundId = roundId,
                            actionId = UUID.randomUUID().toString(),
                            payload = payload
                        )
                    )
                }
            }
        }
    }

    private suspend fun runConnectLoop() {
        var attempt = 0
        var disconnectStartMs = 0L
        val maxReconnectWindowMs = 6L * 60L * 1000L + 30_000L // Survive 5+ min phone lock
        while (!stoppedByUser) {
            var shouldRetry = false
            var authFatal = false
            try {
                var negotiatedFp = pinnedCertHex
                val sslCtx = LanCrypto.createClientSslContext(
                    expectedCertSha256Hex = pinnedCertHex.takeIf { it.isNotBlank() },
                    onServerCertFingerprint = { actualFp -> negotiatedFp = actualFp }
                )
                val sock = sslCtx.socketFactory.createSocket() as SSLSocket
                sock.connect(InetSocketAddress(hostIp, port), 8_000)
                sock.soTimeout = 15_000
                sock.startHandshake()
                socket = sock
                val input = DataInputStream(BufferedInputStream(sock.inputStream))
                val out = DataOutputStream(BufferedOutputStream(sock.outputStream))
                output = out

                val challengeEnv = readLanFrame(input)
                    ?: throw IOException("Host closed connection before challenge.")
                if (challengeEnv.type == LanMessageType.JOIN_REJECTED) {
                    authFatal = true
                    onRejectedOrClosed(
                        challengeEnv.payload.optString("code", "rejected"),
                        challengeEnv.payload.optString("message", "Could not join room.")
                    )
                    return
                }
                if (challengeEnv.type != LanMessageType.AUTH_CHALLENGE) {
                    throw IOException("Unexpected handshake packet: ${challengeEnv.type}")
                }
                val serverChallenge = challengeEnv.payload.optString("challenge", "")
                val serverRoomId = roomId?.takeIf { it.isNotBlank() } ?: challengeEnv.roomId
                if (negotiatedFp.isBlank()) {
                    throw IOException("Missing verified TLS server certificate fingerprint.")
                }
                pinnedCertHex = negotiatedFp

                if (sessionToken.isNotBlank() && sessionPlayerId > 0) {
                    writeLanFrame(
                        out,
                        LanEnvelope(
                            type = LanMessageType.RECONNECT_REQUEST,
                            roomId = serverRoomId,
                            payload = JSONObject()
                                .put("sid", sessionPlayerId)
                                .put("token", sessionToken)
                        )
                    )
                } else {
                    val clientNonce = LanCrypto.generateNonce()
                    val proof = LanCrypto.computePairingProof(
                        pairingPin = pairingPin,
                        roomId = serverRoomId,
                        certSha256Hex = negotiatedFp,
                        serverChallenge = serverChallenge,
                        clientNonce = clientNonce
                    )
                    writeLanFrame(
                        out,
                        LanEnvelope(
                            type = LanMessageType.JOIN_REQUEST,
                            roomId = serverRoomId,
                            payload = JSONObject()
                                .put("nonce", clientNonce)
                                .put("proof", proof)
                                .put("name", profile.displayName)
                                .put("av", profile.avatarIndex)
                                .put("col", profile.colorIndex)
                                .put("frame", profile.frame.id)
                        )
                    )
                }

                val resp = readLanFrame(input)
                    ?: throw IOException("No auth response from host.")
                when (resp.type) {
                    LanMessageType.JOIN_ACCEPTED -> {
                        sessionPlayerId = resp.payload.getInt("sid")
                        sessionToken = resp.payload.getString("token")
                        val snap = LanPublicSnapshot.fromJson(resp.payload.getJSONObject("snapshot"))
                        lastStateRevision = snap.stateRevision
                        lastRoundId = snap.roundId
                        attempt = 0
                        disconnectStartMs = 0L
                        onJoined(sessionPlayerId, snap, pinnedCertHex)
                    }
                    LanMessageType.RECONNECT_ACCEPTED -> {
                        sessionPlayerId = resp.payload.getInt("sid")
                        val snap = LanPublicSnapshot.fromJson(resp.payload.getJSONObject("snapshot"))
                        lastStateRevision = snap.stateRevision
                        lastRoundId = snap.roundId
                        attempt = 0
                        disconnectStartMs = 0L
                        resp.payload.optJSONObject("privateCard")
                            ?.let { LanPrivateRoleCard.fromJson(it) }
                            ?.let { onPrivateCard(it) }
                        onSnapshot(snap)
                    }
                    LanMessageType.JOIN_REJECTED -> {
                        authFatal = true
                        onRejectedOrClosed(
                            resp.payload.optString("code", "rejected"),
                            resp.payload.optString("message", "Join rejected by host.")
                        )
                        return
                    }
                    else -> throw IOException("Unexpected response: ${resp.type}")
                }

                sock.soTimeout = 45_000
                val pingJob = scope.launch(Dispatchers.IO) {
                    while (!sock.isClosed && !stoppedByUser) {
                        delay(15_000)
                        synchronized(writeLock) {
                            runCatching {
                                writeLanFrame(
                                    out,
                                    LanEnvelope(
                                        type = LanMessageType.PING,
                                        roomId = serverRoomId
                                    )
                                )
                            }
                        }
                    }
                }
                try {
                    while (!sock.isClosed && !stoppedByUser) {
                        val env = readLanFrame(input) ?: break
                        when (env.type) {
                            LanMessageType.PUBLIC_GAME_STATE,
                            LanMessageType.LOBBY_STATE -> {
                                if (env.stateRevision > lastStateRevision) {
                                    lastStateRevision = env.stateRevision
                                    lastRoundId = maxOf(lastRoundId, env.roundId)
                                    onSnapshot(LanPublicSnapshot.fromJson(env.payload))
                                }
                            }
                            LanMessageType.PRIVATE_PLAYER_STATE -> {
                                if (env.roundId >= lastRoundId) {
                                    lastRoundId = env.roundId
                                    LanPrivateRoleCard.fromJson(env.payload)?.let { onPrivateCard(it) }
                                }
                            }
                            LanMessageType.SESSION_CLOSED -> {
                                authFatal = true
                                stoppedByUser = true
                                onRejectedOrClosed(
                                    env.payload.optString("code", "room_closed"),
                                    env.payload.optString("message", "Session ended by host.")
                                )
                                return
                            }
                            LanMessageType.PONG,
                            LanMessageType.ACTION_ACCEPTED,
                            LanMessageType.ACTION_REJECTED -> Unit
                            else -> Unit
                        }
                    }
                } finally {
                    pingJob.cancel()
                }
                if (!stoppedByUser && !authFatal) shouldRetry = true
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: LanVersionMismatchException) {
                onRejectedOrClosed("version_mismatch", e.message ?: "Incompatible app version.")
                return
            } catch (e: Exception) {
                if (stoppedByUser) return
                // Before initial join succeeds with no token, fail fast instead of endless reconnects on wrong IP
                if (sessionToken.isBlank()) {
                    onRejectedOrClosed(
                        "unreachable",
                        "Could not reach host on $hostIp:$port. If you're on public or college Wi-Fi, client isolation may block LAN—try a personal hotspot."
                    )
                    return
                }
                shouldRetry = true
            } finally {
                closeSocket()
            }

            if (!shouldRetry || stoppedByUser) return
            val nowMs = System.currentTimeMillis()
            if (disconnectStartMs == 0L) disconnectStartMs = nowMs
            if (nowMs - disconnectStartMs > maxReconnectWindowMs) {
                onRejectedOrClosed("reconnect_failed", "Lost connection to host for over 6 minutes. Please rejoin.")
                return
            }
            attempt++
            onReconnecting(attempt)
            val backoffMs = minOf(8_000L, 1_000L shl (attempt - 1).coerceAtMost(3))
            // Wake early if user unlocks the phone and triggers retryNow()
            withTimeoutOrNull(backoffMs) { retryWake.receive() }
        }
    }

    private fun closeSocket() {
        output = null
        runCatching { socket?.close() }
        socket = null
    }
}
