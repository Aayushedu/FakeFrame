package com.fakeframes.game.lan

import com.fakeframes.game.Movie
import com.fakeframes.game.PlayerProfile
import com.fakeframes.game.ProfileFrame
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random

class LanTlsIntegrationTest {

    @Test
    fun fullMultiPhoneTlsGameplaySyncPrivacyAndReconnectOverLocalhost() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val identity = LanCrypto.createHostIdentity("FakeFrame-Test")
        val pin = "482910"
        val hostProfile = PlayerProfile("h1", "Ananya", 0, 1, ProfileFrame.CINEMA, true)
        val engine = LanRoomEngine(
            roomId = "r-tls-1",
            initialRoomName = "Ananya's LAN Room",
            hostProfile = hostProfile,
            pairingPin = pin,
            certSha256Hex = identity.certSha256Hex,
            rng = Random(2026)
        )

        val latestHostSnap = AtomicReference(engine.publicSnapshot())
        val latestHostCard = AtomicReference<LanPrivateRoleCard?>(null)

        val server = LanHostServer(
            engine = engine,
            identity = identity,
            scope = scope,
            onStateUpdated = { snap, hostCard ->
                latestHostSnap.set(snap)
                if (hostCard != null) latestHostCard.set(hostCard)
            }
        )
        val port = server.start(0)
        assertTrue(port in 1..65535)

        val clients = mutableListOf<LanClientConnection>()
        val clientSnapshots = ConcurrentHashMap<String, MutableList<LanPublicSnapshot>>()
        val clientCards = ConcurrentHashMap<String, LanPrivateRoleCard>()
        val clientSids = ConcurrentHashMap<String, Int>()
        val joinedGates = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

        try {
            // 1) Wrong PIN over real TLS socket is rejected without joining
            val wrongPinGate = CompletableDeferred<String>()
            val badClient = LanClientConnection(
                hostIp = "127.0.0.1",
                port = port,
                roomId = "r-tls-1",
                pairingPin = "999999",
                expectedCertSha256Hex = identity.certSha256Hex,
                profile = PlayerProfile("bad", "Intruder", 1, 5, ProfileFrame.NONE, true),
                scope = scope,
                onJoined = { _, _, _ -> },
                onSnapshot = {},
                onPrivateCard = {},
                onReconnecting = {},
                onRejectedOrClosed = { code, _ -> wrongPinGate.complete(code) }
            )
            badClient.connect()
            assertEquals("wrong_pin", withTimeout(8_000) { wrongPinGate.await() })
            badClient.disconnectAndLeave()

            // 2) Connect 3 genuine TLS guests cleanly
            val guestNames = listOf("Kiran", "Meera", "Zain")
            guestNames.forEachIndexed { idx, name ->
                val gate = CompletableDeferred<Unit>()
                joinedGates[name] = gate
                val list = CopyOnWriteArrayList<LanPublicSnapshot>()
                clientSnapshots[name] = list
                val conn = LanClientConnection(
                    hostIp = "127.0.0.1",
                    port = port,
                    roomId = "r-tls-1",
                    pairingPin = pin,
                    expectedCertSha256Hex = identity.certSha256Hex,
                    profile = PlayerProfile("g$idx", name, idx % 2, idx + 4, ProfileFrame.MINT, true),
                    scope = scope,
                    onJoined = { sid, snap, _ ->
                        clientSids[name] = sid
                        list.add(snap)
                        gate.complete(Unit)
                    },
                    onSnapshot = { snap -> list.add(snap) },
                    onPrivateCard = { card -> clientCards[name] = card },
                    onReconnecting = {},
                    onRejectedOrClosed = { code, msg ->
                        if (!gate.isCompleted) gate.completeExceptionally(IllegalStateException("$code: $msg"))
                    }
                )
                clients.add(conn)
                conn.connect()
            }

            guestNames.forEach { withTimeout(8_000) { joinedGates[it]!!.await() } }

            // Wait until host snapshot observes all 4 players in lobby
            withTimeout(6_000) {
                while (latestHostSnap.get().members.size < 4) kotlinx.coroutines.delay(40)
            }
            assertEquals(4, latestHostSnap.get().members.size)

            // 3) Host starts Movie Impostor round over TLS
            val movie = Movie(
                id = 505,
                title = "Drishyam",
                year = "2013",
                language = "ml",
                clues = listOf("Actor: Mohanlal", "Actor: Meena"),
                genres = listOf("Thriller film", "Drama"),
                directors = listOf("Jeethu Joseph")
            )
            server.startRound(movie)

            withTimeout(6_000) {
                while (latestHostSnap.get().phase != LanPhase.ROLE_REVEAL ||
                    latestHostCard.get() == null ||
                    guestNames.any { clientCards[it] == null }
                ) {
                    kotlinx.coroutines.delay(40)
                }
            }

            // Strictly verify Impostor card did NOT receive "Drishyam" or "Jeethu Joseph"
            val allCardsBySid = buildMap {
                put(engine.hostSessionId, latestHostCard.get()!!)
                guestNames.forEach { name -> put(clientSids[name]!!, clientCards[name]!!) }
            }
            val impostorSid = allCardsBySid.entries
                .first { it.value is LanPrivateRoleCard.MovieImpostor }
                .key
            val impCard = allCardsBySid[impostorSid] as LanPrivateRoleCard.MovieImpostor
            assertEquals("Thriller", impCard.genreClue)
            assertEquals("Mohanlal", impCard.actorClue)
            assertFalse(impCard.toJson().toString().contains("Drishyam"))
            assertFalse(impCard.toJson().toString().contains("Jeethu"))

            // Speaking order first speaker must not be the impostor
            assertNotEqualsOrNull(impostorSid, latestHostSnap.get().speakingOrderSessionIds.firstOrNull())

            // All 4 confirm card ready -> phase transitions automatically to SPEAKING_ORDER on all phones
            server.markHostRoleReady()
            val activeRoundId = latestHostSnap.get().roundId
            clients.forEach { it.sendRoleCardReady(activeRoundId) }
            withTimeout(6_000) {
                while (latestHostSnap.get().phase != LanPhase.SPEAKING_ORDER ||
                    guestNames.any { clientSnapshots[it]?.lastOrNull()?.phase != LanPhase.SPEAKING_ORDER }
                ) {
                    kotlinx.coroutines.delay(40)
                }
            }
            guestNames.forEach { name ->
                val guestSnap = clientSnapshots[name]!!.last()
                assertEquals(4, guestSnap.speakingOrderSessionIds.size)
                assertEquals(90, guestSnap.discussionTotalSec)
            }

            // Host starts discussion, then opens voting
            server.beginDiscussionFromOrder()
            withTimeout(5_000) {
                while (latestHostSnap.get().phase != LanPhase.DISCUSSION) kotlinx.coroutines.delay(40)
            }
            server.beginVoting()
            withTimeout(5_000) {
                while (latestHostSnap.get().phase != LanPhase.VOTING) kotlinx.coroutines.delay(40)
            }

            // Everyone votes for the impostor -> Crew wins +1 pt each!
            val nonImpTarget = latestHostSnap.get().members.first { it.sessionPlayerId != impostorSid }.sessionPlayerId
            if (engine.hostSessionId == impostorSid) {
                server.submitHostVote(nonImpTarget)
            } else {
                server.submitHostVote(impostorSid)
            }
            guestNames.forEachIndexed { idx, name ->
                val sid = clientSids[name]!!
                val target = if (sid == impostorSid) nonImpTarget else impostorSid
                clients[idx].sendVote(activeRoundId, target)
            }

            withTimeout(6_000) {
                while (latestHostSnap.get().phase != LanPhase.RESULTS ||
                    guestNames.any { clientSnapshots[it]?.lastOrNull()?.phase != LanPhase.RESULTS }
                ) {
                    kotlinx.coroutines.delay(40)
                }
            }
            val resultSnap = clientSnapshots[guestNames[0]]!!.last()
            assertTrue(resultSnap.result!!.crewWin)
            assertFalse(resultSnap.result!!.isTie)
            assertEquals("Drishyam", resultSnap.result!!.answerTitle)
            resultSnap.members.forEach { m ->
                val expectedScore = if (m.sessionPlayerId == impostorSid) 0 else 1
                assertEquals(expectedScore, m.score)
            }

            // 4) Host kicks 1 guest -> kicked client receives SESSION_CLOSED
            server.returnToLobby()
            withTimeout(4_000) {
                while (latestHostSnap.get().phase != LanPhase.LOBBY) kotlinx.coroutines.delay(40)
            }
            val targetKickSid = clientSids[guestNames[2]]!!
            server.removePlayer(targetKickSid)
            withTimeout(5_000) {
                while (latestHostSnap.get().members.any { it.sessionPlayerId == targetKickSid }) kotlinx.coroutines.delay(40)
            }
            assertEquals(3, latestHostSnap.get().members.size)

            // 5) Word Impostor + mid-round reconnect over real TLS socket restores private card & score without duplicating member
            server.updateSettings(
                LanLobbySettings(modeId = LanModeId.WORD_IMPOSTOR, wordCategory = "Places", wordHint = true)
            )
            server.startRound(Movie(id = -1200, title = "Lighthouse", year = "", language = "Places", clues = listOf("Places")))
            withTimeout(5_000) {
                while (latestHostSnap.get().phase != LanPhase.ROLE_REVEAL) kotlinx.coroutines.delay(40)
            }
            val reconnectingGuest = guestNames[0]
            val guestMember = engine.memberById(clientSids[reconnectingGuest]!!)!!
            val reconnectCtx = LanCrypto.createClientSslContext(identity.certSha256Hex)
            val reconSock = reconnectCtx.socketFactory.createSocket("127.0.0.1", port) as javax.net.ssl.SSLSocket
            reconSock.startHandshake()
            val reconIn = java.io.DataInputStream(java.io.BufferedInputStream(reconSock.inputStream))
            val reconOut = java.io.DataOutputStream(java.io.BufferedOutputStream(reconSock.outputStream))
            val challenge = readLanFrame(reconIn)!!
            assertEquals(LanMessageType.AUTH_CHALLENGE, challenge.type)
            writeLanFrame(
                reconOut,
                LanEnvelope(
                    type = LanMessageType.RECONNECT_REQUEST,
                    roomId = engine.roomId,
                    payload = org.json.JSONObject()
                        .put("sid", guestMember.sessionPlayerId)
                        .put("token", guestMember.sessionToken)
                )
            )
            val accepted = readLanFrame(reconIn)!!
            assertEquals(LanMessageType.RECONNECT_ACCEPTED, accepted.type)
            val restoredSnap = LanPublicSnapshot.fromJson(accepted.payload.getJSONObject("snapshot"))
            assertEquals(3, restoredSnap.members.size)
            assertNotNull(LanPrivateRoleCard.fromJson(accepted.payload.optJSONObject("privateCard")))
            reconSock.close()
        } finally {
            clients.forEach { it.disconnectAndLeave() }
            server.stop()
            scope.cancel()
        }
    }

    private fun assertNotEqualsOrNull(unexpected: Int, actual: Int?) {
        assertNotNull(actual)
        assertTrue("Expected non-impostor starter, got $actual", unexpected != actual)
    }
}
