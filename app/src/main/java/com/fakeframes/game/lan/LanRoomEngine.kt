package com.fakeframes.game.lan

import com.fakeframes.game.FairImpostorSelector
import com.fakeframes.game.Movie
import com.fakeframes.game.PlayerProfile
import com.fakeframes.game.ProfileFrame
import com.fakeframes.game.evaluateSecretVote
import com.fakeframes.game.safeGenreForClue
import com.fakeframes.game.safeMainActorForClue
import com.fakeframes.game.sanitizeProfileName
import com.fakeframes.game.selectStartingPlayerIndex
import java.security.SecureRandom
import kotlin.random.Random
import kotlin.random.asKotlinRandom

/**
 * Pure Kotlin host-authoritative state machine for Stage 1 LAN rooms (Movie Impostor & Word Impostor).
 * Keeps all round secrets strictly on the host side and projects only authorized snapshots/private cards.
 */
class LanRoomEngine(
    val roomId: String,
    initialRoomName: String,
    hostProfile: PlayerProfile,
    val pairingPin: String,
    val certSha256Hex: String,
    private val clockNowMs: () -> Long = { System.currentTimeMillis() },
    private val rng: Random = SecureRandom().asKotlinRandom(),
    private val impostorSelector: FairImpostorSelector = FairImpostorSelector(rng = rng)
) {
    data class HostMember(
        val sessionPlayerId: Int,
        val sessionToken: String,
        val displayName: String,
        val avatarIndex: Int,
        val colorIndex: Int,
        val sessionColorIndex: Int,
        val frame: ProfileFrame,
        val isHost: Boolean,
        var isReady: Boolean,
        var connectionStatus: String,
        val colorAdjusted: Boolean,
        var score: Int = 0
    ) {
        fun toPublicInfo(): LanPlayerInfo = LanPlayerInfo(
            sessionPlayerId = sessionPlayerId,
            displayName = displayName,
            avatarIndex = avatarIndex,
            colorIndex = colorIndex,
            sessionColorIndex = sessionColorIndex,
            frameId = frame.id,
            isHost = isHost,
            isReady = isReady,
            connectionStatus = connectionStatus,
            colorAdjusted = colorAdjusted,
            score = score
        )
    }

    sealed class JoinOutcome {
        data class Accepted(
            val member: HostMember,
            val snapshot: LanPublicSnapshot
        ) : JoinOutcome()

        data class Rejected(
            val code: String,
            val message: String
        ) : JoinOutcome()
    }

    sealed class ReconnectOutcome {
        data class Accepted(
            val member: HostMember,
            val snapshot: LanPublicSnapshot,
            val privateCard: LanPrivateRoleCard?
        ) : ReconnectOutcome()

        data class Rejected(
            val code: String,
            val message: String
        ) : ReconnectOutcome()
    }

    sealed class ActionOutcome {
        data class Applied(
            val snapshotChanged: Boolean,
            val roundStarted: Boolean = false,
            val privateCardsChanged: Boolean = false
        ) : ActionOutcome()

        data class Duplicate(val reason: String = "Already applied") : ActionOutcome()
        data class Rejected(val code: String, val message: String) : ActionOutcome()
    }

    private data class HostRoundSecrets(
        val selectedMovie: Movie,
        val modeId: LanModeId,
        val impostorSessionIds: Set<Int>,
        val activeSessionIds: List<Int>,
        val speakingOrderSessionIds: List<Int>,
        val votesByVoterSessionId: MutableMap<Int, Int> = linkedMapOf()
    )

    var roomName: String = initialRoomName.trim().take(28).ifBlank { "Fake Frame Room" }
        private set
    val hostSessionId: Int = 1
    var isLocked: Boolean = false
        private set
    var phase: LanPhase = LanPhase.LOBBY
        private set
    var prePausePhase: LanPhase? = null
        private set
    var pauseReason: String = ""
        private set
    var roundId: Int = 0
        private set
    var stateRevision: Long = 1L
        private set
    var settings: LanLobbySettings = LanLobbySettings()
        private set

    private var nextSessionId = 2
    private val members = mutableListOf<HostMember>()
    private val revokedTokens = mutableSetOf<String>()
    private val revokedSessionIds = mutableSetOf<Int>()
    private val failedAttemptsByRemote = mutableMapOf<String, MutableList<Long>>()
    private val seenActionIds = LinkedHashSet<String>()

    private val roleReadySessionIds = linkedSetOf<Int>()
    private var discussionRemainingSec: Int = 90
    private var timerPaused: Boolean = false
    private var roundSecrets: HostRoundSecrets? = null
    private var lastResult: LanRoundResult? = null
    private var closed: Boolean = false

    init {
        val hostName = sanitizeProfileName(hostProfile.displayName)
        members.add(
            HostMember(
                sessionPlayerId = hostSessionId,
                sessionToken = LanCrypto.generateSessionToken(),
                displayName = hostName,
                avatarIndex = hostProfile.avatarIndex.mod(20),
                colorIndex = hostProfile.colorIndex.mod(20),
                sessionColorIndex = hostProfile.colorIndex.mod(20),
                frame = hostProfile.frame,
                isHost = true,
                isReady = true,
                connectionStatus = "connected",
                colorAdjusted = false
            )
        )
    }

    @Synchronized
    fun hostMember(): HostMember = members.first { it.isHost }

    @Synchronized
    fun memberById(sessionPlayerId: Int): HostMember? =
        members.firstOrNull { it.sessionPlayerId == sessionPlayerId }

    @Synchronized
    fun memberByToken(token: String?): HostMember? {
        if (token.isNullOrBlank() || token in revokedTokens || closed) return null
        return members.firstOrNull {
            LanCrypto.constantTimeEqualsHex(it.sessionToken, token)
        }
    }

    @Synchronized
    fun currentMembers(): List<HostMember> = members.toList()

    @Synchronized
    fun tryJoin(
        remoteKey: String,
        pairingProof: String,
        serverChallenge: String,
        clientNonce: String,
        profileName: String,
        avatarIndex: Int,
        colorIndex: Int,
        frameId: String
    ): JoinOutcome {
        if (closed) {
            return JoinOutcome.Rejected("room_closed", "This room has ended.")
        }
        val now = clockNowMs()
        if (isRateLimited(remoteKey, now)) {
            return JoinOutcome.Rejected("rate_limited", "Too many failed pairing attempts. Wait a moment and retry.")
        }
        val expectedProof = LanCrypto.computePairingProof(
            pairingPin = pairingPin,
            roomId = roomId,
            certSha256Hex = certSha256Hex,
            serverChallenge = serverChallenge,
            clientNonce = clientNonce
        )
        if (!LanCrypto.constantTimeEqualsHex(expectedProof, pairingProof)) {
            recordFailedAttempt(remoteKey, now)
            return JoinOutcome.Rejected("wrong_pin", "Incorrect pairing code for this room.")
        }
        if (isLocked) {
            return JoinOutcome.Rejected("room_locked", "Room is locked by the host.")
        }
        if (phase != LanPhase.LOBBY) {
            return JoinOutcome.Rejected("game_in_progress", "A round is already in progress.")
        }
        if (members.size >= settings.modeId.maxPlayers) {
            return JoinOutcome.Rejected("room_full", "Room is full (${settings.modeId.maxPlayers} players max).")
        }

        val resolvedName = disambiguateDisplayName(sanitizeProfileName(profileName))
        val preferredColor = colorIndex.mod(20)
        val (sessionColor, adjusted) = pickSessionColor(preferredColor)

        val member = HostMember(
            sessionPlayerId = nextSessionId++,
            sessionToken = LanCrypto.generateSessionToken(),
            displayName = resolvedName,
            avatarIndex = avatarIndex.mod(20),
            colorIndex = preferredColor,
            sessionColorIndex = sessionColor,
            frame = ProfileFrame.fromId(frameId),
            isHost = false,
            isReady = false,
            connectionStatus = "connected",
            colorAdjusted = adjusted,
            score = 0
        )
        members.add(member)
        bumpRevision()
        return JoinOutcome.Accepted(member, publicSnapshotLocked())
    }

    @Synchronized
    fun tryReconnect(
        sessionToken: String?,
        claimedSessionId: Int
    ): ReconnectOutcome {
        if (closed) {
            return ReconnectOutcome.Rejected("room_closed", "This session has ended.")
        }
        if (sessionToken.isNullOrBlank() || sessionToken in revokedTokens || claimedSessionId in revokedSessionIds) {
            return ReconnectOutcome.Rejected("removed", "Your access to this room was removed or expired.")
        }
        val member = members.firstOrNull {
            it.sessionPlayerId == claimedSessionId &&
                LanCrypto.constantTimeEqualsHex(it.sessionToken, sessionToken)
        } ?: return ReconnectOutcome.Rejected("unauthorized", "Invalid session credential.")

        member.connectionStatus = "connected"
        if (member.isHost && phase == LanPhase.PAUSED) {
            phase = prePausePhase ?: LanPhase.LOBBY
            prePausePhase = null
            pauseReason = ""
            timerPaused = false
        }
        bumpRevision()
        return ReconnectOutcome.Accepted(
            member = member,
            snapshot = publicSnapshotLocked(),
            privateCard = privateCardForLocked(member.sessionPlayerId)
        )
    }

    @Synchronized
    fun markDisconnected(sessionPlayerId: Int): Boolean {
        if (closed) return false
        val m = memberById(sessionPlayerId) ?: return false
        if (m.connectionStatus == "disconnected") return false
        m.connectionStatus = "disconnected"
        if (m.isHost && phase !in setOf(LanPhase.LOBBY, LanPhase.ENDED, LanPhase.PAUSED)) {
            prePausePhase = phase
            phase = LanPhase.PAUSED
            pauseReason = "Host disconnected — waiting for Host to return"
            timerPaused = true
        }
        bumpRevision()
        return true
    }

    @Synchronized
    fun leaveRoom(sessionPlayerId: Int): Boolean {
        if (closed || sessionPlayerId == hostSessionId) return false
        val removed = members.firstOrNull { it.sessionPlayerId == sessionPlayerId } ?: return false
        revokedTokens.add(removed.sessionToken)
        revokedSessionIds.add(removed.sessionPlayerId)
        members.removeAll { it.sessionPlayerId == sessionPlayerId }
        cleanupRemovedPlayerFromRound(sessionPlayerId)
        bumpRevision()
        return true
    }

    @Synchronized
    fun removePlayerByHost(actorSessionId: Int, targetSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can remove players.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (targetSessionId == hostSessionId) {
            return ActionOutcome.Rejected("invalid", "Host cannot remove themselves.")
        }
        val target = memberById(targetSessionId)
            ?: return ActionOutcome.Rejected("not_found", "Player not in room.")
        revokedTokens.add(target.sessionToken)
        revokedSessionIds.add(target.sessionPlayerId)
        members.removeAll { it.sessionPlayerId == targetSessionId }
        cleanupRemovedPlayerFromRound(targetSessionId)
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun setRoomLocked(actorSessionId: Int, locked: Boolean, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can lock or unlock the room.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (isLocked == locked) return ActionOutcome.Applied(snapshotChanged = false)
        isLocked = locked
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun setPlayerReady(sessionPlayerId: Int, ready: Boolean, actionId: String = ""): ActionOutcome {
        if (closed) return ActionOutcome.Rejected("closed", "Room is closed.")
        if (sessionPlayerId in revokedSessionIds) {
            return ActionOutcome.Rejected("removed", "Removed players cannot act.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        val m = memberById(sessionPlayerId)
            ?: return ActionOutcome.Rejected("unauthorized", "Player not in room.")
        if (phase != LanPhase.LOBBY) {
            return ActionOutcome.Rejected("wrong_phase", "Ready toggle only applies in the lobby.")
        }
        if (m.isReady == ready) return ActionOutcome.Applied(snapshotChanged = false)
        m.isReady = ready
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun updateSettings(actorSessionId: Int, newSettings: LanLobbySettings, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can change game settings.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.LOBBY) {
            return ActionOutcome.Rejected("wrong_phase", "Cannot change game setup during an active round.")
        }
        val maxImp = ((members.size.coerceAtLeast(3) - 1) / 2).coerceAtLeast(1)
        settings = newSettings.copy(
            impostorCount = newSettings.impostorCount.coerceIn(1, maxImp),
            discussionSeconds = newSettings.discussionSeconds.coerceIn(30, 300)
        )
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun startRound(
        actorSessionId: Int,
        selectedItem: Movie,
        actionId: String = ""
    ): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can start the round.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase !in setOf(LanPhase.LOBBY, LanPhase.RESULTS)) {
            return ActionOutcome.Rejected("wrong_phase", "Finish or end the current round before starting.")
        }
        val eligibleMembers = members.filter { it.connectionStatus != "disconnected" }
        val minRequired = settings.modeId.minPlayers
        if (eligibleMembers.size < minRequired) {
            return ActionOutcome.Rejected("too_few_players", "Need at least $minRequired connected players.")
        }
        if (eligibleMembers.size > settings.modeId.maxPlayers) {
            return ActionOutcome.Rejected("too_many_players", "Maximum ${settings.modeId.maxPlayers} players supported.")
        }
        if (settings.modeId == LanModeId.MOVIE_IMPOSTOR &&
            (safeGenreForClue(selectedItem) == null || safeMainActorForClue(selectedItem) == null)
        ) {
            return ActionOutcome.Rejected("invalid_movie", "Selected movie lacks eligible genre/actor clues.")
        }

        val activeIds = eligibleMembers.map { it.sessionPlayerId }
        val maxImp = ((activeIds.size - 1) / 2).coerceAtLeast(1)
        val impCount = settings.impostorCount.coerceIn(1, maxImp)
        val impostorIdxSet = impostorSelector.pickImpostorIndices(
            playerNames = eligibleMembers.map { it.displayName },
            impostorCount = impCount
        )
        val impostorIds = impostorIdxSet.map { activeIds[it] }.toSet()

        val starterIdx = selectStartingPlayerIndex(activeIds.size, impostorIdxSet, rng).let {
            if (it in activeIds.indices) it else 0
        }
        val clockwiseOrder = (0 until activeIds.size).map { offset ->
            activeIds[(starterIdx + offset) % activeIds.size]
        }

        roundId++
        roundSecrets = HostRoundSecrets(
            selectedMovie = selectedItem,
            modeId = settings.modeId,
            impostorSessionIds = impostorIds,
            activeSessionIds = activeIds,
            speakingOrderSessionIds = clockwiseOrder
        )
        lastResult = null
        roleReadySessionIds.clear()
        discussionRemainingSec = settings.discussionSeconds
        timerPaused = false
        phase = LanPhase.ROLE_REVEAL
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true, roundStarted = true, privateCardsChanged = true)
    }

    @Synchronized
    fun markRoleCardReady(
        sessionPlayerId: Int,
        submittedRoundId: Int,
        actionId: String = ""
    ): ActionOutcome {
        if (closed || sessionPlayerId in revokedSessionIds) {
            return ActionOutcome.Rejected("removed", "Removed or closed.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.ROLE_REVEAL || submittedRoundId != roundId) {
            return ActionOutcome.Rejected("wrong_phase", "Role confirmation is only valid in the current reveal phase.")
        }
        val secrets = roundSecrets ?: return ActionOutcome.Rejected("no_round", "No active round.")
        if (sessionPlayerId !in secrets.activeSessionIds) {
            return ActionOutcome.Rejected("not_in_round", "Spectators cannot mark role ready.")
        }

        roleReadySessionIds.add(sessionPlayerId)
        val connectedActive = secrets.activeSessionIds.filter { sid ->
            memberById(sid)?.connectionStatus == "connected"
        }
        if (connectedActive.isNotEmpty() && connectedActive.all { it in roleReadySessionIds }) {
            phase = LanPhase.SPEAKING_ORDER
            discussionRemainingSec = settings.discussionSeconds
            timerPaused = false
        }
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun advanceFromRoleRevealByHost(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can advance the phase.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.ROLE_REVEAL) {
            return ActionOutcome.Rejected("wrong_phase", "Not in role reveal phase.")
        }
        phase = LanPhase.SPEAKING_ORDER
        discussionRemainingSec = settings.discussionSeconds
        timerPaused = false
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun beginDiscussionFromOrder(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host starts the discussion timer.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.SPEAKING_ORDER) {
            return ActionOutcome.Rejected("wrong_phase", "Not in speaking order announcement.")
        }
        phase = LanPhase.DISCUSSION
        discussionRemainingSec = settings.discussionSeconds
        timerPaused = false
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun tickDiscussionSecond(): Boolean {
        if (phase != LanPhase.DISCUSSION || timerPaused || closed) return false
        if (discussionRemainingSec > 0) {
            discussionRemainingSec--
        }
        if (discussionRemainingSec <= 0) {
            phase = LanPhase.VOTING
            bumpRevision()
            return true
        }
        return false
    }

    @Synchronized
    fun setHostPaused(actorSessionId: Int, paused: Boolean, reason: String = "Paused by host", actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can pause or resume.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (paused) {
            if (phase !in setOf(LanPhase.ROLE_REVEAL, LanPhase.SPEAKING_ORDER, LanPhase.DISCUSSION, LanPhase.VOTING)) {
                return ActionOutcome.Rejected("wrong_phase", "Nothing active to pause.")
            }
            prePausePhase = phase
            phase = LanPhase.PAUSED
            pauseReason = reason
            timerPaused = true
        } else {
            if (phase != LanPhase.PAUSED) {
                return ActionOutcome.Rejected("wrong_phase", "Session is not paused.")
            }
            phase = prePausePhase ?: LanPhase.LOBBY
            prePausePhase = null
            pauseReason = ""
            timerPaused = false
        }
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun beginVoting(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can open voting.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase !in setOf(LanPhase.DISCUSSION, LanPhase.SPEAKING_ORDER)) {
            return ActionOutcome.Rejected("wrong_phase", "Can only begin voting from discussion.")
        }
        phase = LanPhase.VOTING
        timerPaused = true
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun submitVote(
        voterSessionId: Int,
        targetSessionId: Int,
        submittedRoundId: Int,
        actionId: String
    ): ActionOutcome {
        if (closed || voterSessionId in revokedSessionIds) {
            return ActionOutcome.Rejected("removed", "Removed or closed.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.VOTING || submittedRoundId != roundId) {
            return ActionOutcome.Rejected("wrong_phase", "Voting is not open for round $submittedRoundId.")
        }
        val secrets = roundSecrets ?: return ActionOutcome.Rejected("no_round", "No active round.")
        if (voterSessionId !in secrets.activeSessionIds || targetSessionId !in secrets.activeSessionIds) {
            return ActionOutcome.Rejected("invalid_target", "Player is not part of this round.")
        }
        if (voterSessionId == targetSessionId) {
            return ActionOutcome.Rejected("self_vote", "You cannot vote for yourself.")
        }
        if (secrets.votesByVoterSessionId.containsKey(voterSessionId)) {
            return ActionOutcome.Rejected("already_voted", "You have already voted in this round.")
        }

        secrets.votesByVoterSessionId[voterSessionId] = targetSessionId
        val eligibleConnectedVoters = secrets.activeSessionIds.filter { sid ->
            memberById(sid)?.connectionStatus == "connected"
        }
        if (eligibleConnectedVoters.isNotEmpty() &&
            eligibleConnectedVoters.all { secrets.votesByVoterSessionId.containsKey(it) }
        ) {
            finalizeRoundResultLocked(secrets)
        } else {
            bumpRevision()
        }
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun closeVotingEarlyByHost(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can finalize voting early.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase != LanPhase.VOTING) {
            return ActionOutcome.Rejected("wrong_phase", "Voting is not currently active.")
        }
        val secrets = roundSecrets ?: return ActionOutcome.Rejected("no_round", "No active round.")
        finalizeRoundResultLocked(secrets)
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun returnToLobby(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can return the room to lobby.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        phase = LanPhase.LOBBY
        prePausePhase = null
        pauseReason = ""
        roundSecrets = null
        lastResult = null
        roleReadySessionIds.clear()
        members.forEach { if (!it.isHost) it.isReady = false }
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun resetScores(actorSessionId: Int, actionId: String = ""): ActionOutcome {
        if (actorSessionId != hostSessionId) {
            return ActionOutcome.Rejected("forbidden", "Only the host can reset scores.")
        }
        if (isDuplicateAction(actionId)) return ActionOutcome.Duplicate()
        if (phase !in setOf(LanPhase.LOBBY, LanPhase.RESULTS)) {
            return ActionOutcome.Rejected("wrong_phase", "Can reset scores between rounds in Lobby or Results.")
        }
        var anyNonZero = false
        members.forEach {
            if (it.score != 0) anyNonZero = true
            it.score = 0
        }
        if (!anyNonZero) return ActionOutcome.Applied(snapshotChanged = false)
        bumpRevision()
        return ActionOutcome.Applied(snapshotChanged = true)
    }

    @Synchronized
    fun closeSession(actorSessionId: Int): Boolean {
        if (actorSessionId != hostSessionId) return false
        closed = true
        phase = LanPhase.ENDED
        roundSecrets = null
        members.forEach { revokedTokens.add(it.sessionToken) }
        bumpRevision()
        return true
    }

    @Synchronized
    fun publicSnapshot(): LanPublicSnapshot = publicSnapshotLocked()

    @Synchronized
    fun privateCardFor(sessionPlayerId: Int): LanPrivateRoleCard? =
        privateCardForLocked(sessionPlayerId)

    @Synchronized
    fun discussionSecondsRemaining(): Int = discussionRemainingSec

    private fun finalizeRoundResultLocked(secrets: HostRoundSecrets) {
        val activeIds = secrets.activeSessionIds
        val idxBySid = activeIds.withIndex().associate { (idx, sid) -> sid to idx }
        val voteTargetIndices = secrets.votesByVoterSessionId.values.mapNotNull { targetSid ->
            idxBySid[targetSid]
        }
        val impostorIndices = secrets.impostorSessionIds.mapNotNull { idxBySid[it] }.toSet()

        val outcome = evaluateSecretVote(
            votes = voteTargetIndices,
            playerCount = activeIds.size,
            impostors = impostorIndices,
            impostorWinPoints = 1
        )
        val eliminatedIds = outcome.eliminated.mapNotNull { activeIds.getOrNull(it) }.toSet()
        val winnerIds = outcome.winnerIndices.mapNotNull { activeIds.getOrNull(it) }.toSet()
        val countsBySid = mutableMapOf<Int, Int>()
        activeIds.forEachIndexed { idx, sid ->
            countsBySid[sid] = outcome.counts[idx] ?: 0
        }
        if (!outcome.tie && outcome.pointsAwarded > 0) {
            winnerIds.forEach { sid ->
                memberById(sid)?.let { it.score += outcome.pointsAwarded }
            }
        }
        val m = secrets.selectedMovie
        val sub = if (secrets.modeId == LanModeId.WORD_IMPOSTOR) {
            "Category: ${m.language}"
        } else {
            val dirs = m.directors.take(2).joinToString(", ").ifBlank { "Director unknown" }
            val genres = m.genres.take(2).joinToString(" · ")
            if (genres.isNotBlank()) "Director: $dirs · $genres" else "Director: $dirs"
        }
        lastResult = LanRoundResult(
            answerTitle = m.title,
            answerSubtitle = sub,
            answerYear = m.year,
            impostorSessionIds = secrets.impostorSessionIds,
            eliminatedSessionIds = eliminatedIds,
            voteCountsBySessionId = countsBySid,
            crewWin = outcome.crewWin,
            isTie = outcome.tie,
            winnerSessionIds = winnerIds
        )
        phase = LanPhase.RESULTS
        timerPaused = true
        bumpRevision()
    }

    private fun privateCardForLocked(sessionPlayerId: Int): LanPrivateRoleCard? {
        val secrets = roundSecrets ?: return null
        if (sessionPlayerId !in secrets.activeSessionIds) return null
        if (phase !in setOf(
                LanPhase.ROLE_REVEAL,
                LanPhase.SPEAKING_ORDER,
                LanPhase.DISCUSSION,
                LanPhase.VOTING,
                LanPhase.PAUSED
            )
        ) {
            return null
        }
        val isImpostor = sessionPlayerId in secrets.impostorSessionIds
        val m = secrets.selectedMovie
        return when (secrets.modeId) {
            LanModeId.WORD_IMPOSTOR -> {
                if (isImpostor) {
                    LanPrivateRoleCard.WordImpostor(
                        categoryHint = if (settings.wordHint) m.language else null
                    )
                } else {
                    LanPrivateRoleCard.WordCrew(
                        word = m.title,
                        category = m.language
                    )
                }
            }
            LanModeId.MOVIE_IMPOSTOR -> {
                if (isImpostor) {
                    LanPrivateRoleCard.MovieImpostor(
                        genreClue = safeGenreForClue(m) ?: "Unknown",
                        actorClue = safeMainActorForClue(m) ?: "Unknown"
                    )
                } else {
                    val cast = m.clues
                        .filter { it.startsWith("Actor: ") }
                        .map { it.removePrefix("Actor: ").trim() }
                        .distinct()
                        .take(3)
                    LanPrivateRoleCard.MovieCrew(
                        title = m.title,
                        year = m.year,
                        language = m.language,
                        genres = m.genres.take(3),
                        directors = m.directors.take(2),
                        cast = cast
                    )
                }
            }
        }
    }

    private fun publicSnapshotLocked(): LanPublicSnapshot {
        val secrets = roundSecrets
        val eligibleConnectedCount = if (secrets != null) {
            secrets.activeSessionIds.count { sid -> memberById(sid)?.connectionStatus == "connected" }
        } else {
            0
        }
        return LanPublicSnapshot(
            roomId = roomId,
            roomName = roomName,
            hostSessionId = hostSessionId,
            isLocked = isLocked,
            phase = phase,
            prePausePhase = prePausePhase,
            pauseReason = pauseReason,
            roundId = roundId,
            stateRevision = stateRevision,
            settings = settings,
            members = members.map { it.toPublicInfo() },
            readySessionIds = roleReadySessionIds.toSet(),
            speakingOrderSessionIds = secrets?.speakingOrderSessionIds ?: emptyList(),
            discussionTotalSec = settings.discussionSeconds,
            timerRemainingSec = discussionRemainingSec,
            timerPaused = timerPaused,
            votesSubmittedCount = secrets?.votesByVoterSessionId?.size ?: 0,
            totalVotersCount = eligibleConnectedCount,
            result = if (phase == LanPhase.RESULTS) lastResult else null
        )
    }

    private fun cleanupRemovedPlayerFromRound(sessionPlayerId: Int) {
        roleReadySessionIds.remove(sessionPlayerId)
        val secrets = roundSecrets ?: return
        secrets.votesByVoterSessionId.remove(sessionPlayerId)
        if (phase in setOf(LanPhase.ROLE_REVEAL, LanPhase.SPEAKING_ORDER, LanPhase.DISCUSSION, LanPhase.VOTING)) {
            val activeConnected = secrets.activeSessionIds.filter { sid ->
                sid != sessionPlayerId && memberById(sid)?.connectionStatus != "disconnected"
            }
            if (activeConnected.size < settings.modeId.minPlayers) {
                phase = LanPhase.LOBBY
                roundSecrets = null
                lastResult = null
                prePausePhase = null
                pauseReason = "Round ended: fewer than ${settings.modeId.minPlayers} players remaining."
                bumpRevision()
                return
            }
            if (phase == LanPhase.ROLE_REVEAL && activeConnected.all { it in roleReadySessionIds }) {
                phase = LanPhase.SPEAKING_ORDER
            } else if (phase == LanPhase.VOTING && activeConnected.all { secrets.votesByVoterSessionId.containsKey(it) }) {
                finalizeRoundResultLocked(secrets)
            }
        }
    }

    private fun disambiguateDisplayName(desired: String): String {
        val existingLower = members.map { it.displayName.lowercase() }.toSet()
        if (desired.lowercase() !in existingLower) return desired
        var suffix = 2
        while (true) {
            val tag = " ($suffix)"
            val candidate = desired.take((16 - tag.length).coerceAtLeast(1)).trimEnd() + tag
            if (candidate.lowercase() !in existingLower) return candidate
            suffix++
        }
    }

    private fun pickSessionColor(preferred: Int): Pair<Int, Boolean> {
        val used = members.map { it.sessionColorIndex }.toSet()
        if (preferred !in used) return preferred to false
        val free = (0 until 20).firstOrNull { it !in used }
        return if (free != null) free to true else preferred to false
    }

    private fun isRateLimited(remoteKey: String, nowMs: Long): Boolean {
        val attempts = failedAttemptsByRemote[remoteKey] ?: return false
        attempts.removeAll { nowMs - it > 60_000L }
        return attempts.size >= 5
    }

    private fun recordFailedAttempt(remoteKey: String, nowMs: Long) {
        val list = failedAttemptsByRemote.getOrPut(remoteKey) { mutableListOf() }
        list.removeAll { nowMs - it > 60_000L }
        list.add(nowMs)
    }

    private fun isDuplicateAction(actionId: String): Boolean {
        if (actionId.isBlank()) return false
        if (actionId in seenActionIds) return true
        if (seenActionIds.size >= MAX_ACTION_ID_HISTORY) {
            val first = seenActionIds.firstOrNull()
            if (first != null) seenActionIds.remove(first)
        }
        seenActionIds.add(actionId)
        return false
    }

    private fun bumpRevision() {
        stateRevision++
    }

    companion object {
        private const val MAX_ACTION_ID_HISTORY = 256
    }
}
