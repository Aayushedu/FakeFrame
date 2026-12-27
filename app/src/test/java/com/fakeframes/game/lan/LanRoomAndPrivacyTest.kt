package com.fakeframes.game.lan

import com.fakeframes.game.Movie
import com.fakeframes.game.PlayerProfile
import com.fakeframes.game.ProfileFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LanRoomAndPrivacyTest {

    private fun hostProfile() = PlayerProfile(
        profileId = "host-uuid",
        displayName = "Alex",
        avatarIndex = 0,
        colorIndex = 2,
        frame = ProfileFrame.CINEMA,
        configured = true
    )

    private fun proofFor(engine: LanRoomEngine, srvChallenge: String, cliNonce: String, pin: String = engine.pairingPin): String =
        LanCrypto.computePairingProof(pin, engine.roomId, engine.certSha256Hex, srvChallenge, cliNonce)

    private fun sampleMovie() = Movie(
        id = 777,
        title = "Inception",
        year = "2010",
        language = "en",
        clues = listOf("Actor: Leonardo DiCaprio", "Actor: Joseph Gordon-Levitt"),
        genres = listOf("Science fiction film", "Action"),
        directors = listOf("Christopher Nolan")
    )

    @Test
    fun disambiguatesDuplicateNamesAdjustsColorsAndEnforcesRateLimit() {
        var now = 10_000L
        val engine = LanRoomEngine(
            roomId = "room1",
            initialRoomName = "Movie Night",
            hostProfile = hostProfile(),
            pairingPin = "112233",
            certSha256Hex = "b".repeat(64),
            clockNowMs = { now },
            rng = Random(42)
        )

        // Failed PIN rate limit after 5 attempts from same remote IP
        repeat(5) { idx ->
            val bad = engine.tryJoin(
                remoteKey = "192.168.1.99",
                pairingProof = proofFor(engine, "c$idx", "n$idx", pin = "000000"),
                serverChallenge = "c$idx",
                clientNonce = "n$idx",
                profileName = "Mallory",
                avatarIndex = 0,
                colorIndex = 1,
                frameId = "none"
            )
            assertTrue(bad is LanRoomEngine.JoinOutcome.Rejected)
            assertEquals("wrong_pin", (bad as LanRoomEngine.JoinOutcome.Rejected).code)
        }
        val limited = engine.tryJoin(
            remoteKey = "192.168.1.99",
            pairingProof = proofFor(engine, "c9", "n9", pin = "112233"),
            serverChallenge = "c9",
            clientNonce = "n9",
            profileName = "Alex",
            avatarIndex = 0,
            colorIndex = 2,
            frameId = "none"
        )
        assertTrue(limited is LanRoomEngine.JoinOutcome.Rejected)
        assertEquals("rate_limited", (limited as LanRoomEngine.JoinOutcome.Rejected).code)

        // After 61 seconds rate limit resets
        now += 61_000L
        val j1 = engine.tryJoin(
            remoteKey = "192.168.1.99",
            pairingProof = proofFor(engine, "c10", "n10"),
            serverChallenge = "c10",
            clientNonce = "n10",
            profileName = "Alex",
            avatarIndex = 1,
            colorIndex = 2,
            frameId = "coral"
        )
        assertTrue(j1 is LanRoomEngine.JoinOutcome.Accepted)
        val m1 = (j1 as LanRoomEngine.JoinOutcome.Accepted).member
        assertEquals("Alex (2)", m1.displayName)
        assertTrue(m1.colorAdjusted)
        assertNotEquals(2, m1.sessionColorIndex)
    }

    @Test
    fun enforcesStrictPrivateCardIsolationClockwiseNonImpostorStarterAndHostAuth() {
        val engine = LanRoomEngine(
            roomId = "roomSec",
            initialRoomName = "Secret Night",
            hostProfile = hostProfile(),
            pairingPin = "987654",
            certSha256Hex = "c".repeat(64),
            rng = Random(7)
        )
        val guests = listOf("Maya", "Rohan", "Dev").mapIndexed { idx, name ->
            val out = engine.tryJoin(
                remoteKey = "10.0.0.${idx + 2}",
                pairingProof = proofFor(engine, "ch$idx", "cn$idx"),
                serverChallenge = "ch$idx",
                clientNonce = "cn$idx",
                profileName = name,
                avatarIndex = idx,
                colorIndex = idx + 3,
                frameId = "mint"
            )
            (out as LanRoomEngine.JoinOutcome.Accepted).member
        }

        // Non-host cannot modify settings or start round
        val guestSettings = engine.updateSettings(guests[0].sessionPlayerId, LanLobbySettings(impostorCount = 2))
        assertTrue(guestSettings is LanRoomEngine.ActionOutcome.Rejected)
        assertEquals("forbidden", (guestSettings as LanRoomEngine.ActionOutcome.Rejected).code)

        // Run multiple rounds and confirm speakingOrder first speaker is NEVER impostor & card leaks zero secrets
        repeat(10) {
            val started = engine.startRound(engine.hostSessionId, sampleMovie(), actionId = "start-$it")
            assertTrue(started is LanRoomEngine.ActionOutcome.Applied)

            val snapReveal = engine.publicSnapshot()
            assertEquals(LanPhase.ROLE_REVEAL, snapReveal.phase)
            assertNull(snapReveal.result)
            val snapJson = snapReveal.toJson().toString()
            assertFalse("Public snapshot must NEVER leak secret movie title!", snapJson.contains("Inception"))
            assertFalse("Public snapshot must NEVER leak director!", snapJson.contains("Nolan"))

            // Inspect all member cards: impostor sees strictly Genre + Actor and ZERO title/director
            var impostorCount = 0
            var crewCount = 0
            val starterSid = snapReveal.speakingOrderSessionIds.first()
            var starterIsImpostor = false

            engine.currentMembers().forEach { member ->
                val card = engine.privateCardFor(member.sessionPlayerId)
                assertNotNull(card)
                val cardJson = card!!.toJson().toString()
                if (card is LanPrivateRoleCard.MovieImpostor) {
                    impostorCount++
                    if (member.sessionPlayerId == starterSid) starterIsImpostor = true
                    assertEquals("Science fiction", card.genreClue)
                    assertEquals("Leonardo DiCaprio", card.actorClue)
                    assertFalse(cardJson.contains("Inception"))
                    assertFalse(cardJson.contains("Nolan"))
                } else {
                    crewCount++
                    assertTrue(card is LanPrivateRoleCard.MovieCrew)
                    assertEquals("Inception", (card as LanPrivateRoleCard.MovieCrew).title)
                }
            }
            assertEquals(1, impostorCount)
            assertEquals(3, crewCount)
            assertFalse("Clockwise first speaker must not be the impostor when crew exist", starterIsImpostor)

            // Confirm self-vote rejection and reset cleanly to lobby
            val allMembers = engine.currentMembers()
            allMembers.forEach { m ->
                engine.markRoleCardReady(m.sessionPlayerId, engine.roundId)
            }
            assertEquals(LanPhase.SPEAKING_ORDER, engine.publicSnapshot().phase)
            engine.beginDiscussionFromOrder(engine.hostSessionId)
            engine.beginVoting(engine.hostSessionId)

            val selfVote = engine.submitVote(allMembers[0].sessionPlayerId, allMembers[0].sessionPlayerId, engine.roundId, "sv-$it")
            assertTrue(selfVote is LanRoomEngine.ActionOutcome.Rejected)
            assertEquals("self_vote", (selfVote as LanRoomEngine.ActionOutcome.Rejected).code)

            engine.returnToLobby(engine.hostSessionId)
        }
    }

    @Test
    fun tieVoteAwardsZeroPointsAndKickedTokenIsRevoked() {
        val engine = LanRoomEngine(
            roomId = "roomTie",
            initialRoomName = "Tie Test",
            hostProfile = hostProfile(),
            pairingPin = "555666",
            certSha256Hex = "d".repeat(64),
            rng = Random(12)
        )
        val guests = listOf("Nina", "Kiran", "Sara").mapIndexed { idx, name ->
            (engine.tryJoin(
                remoteKey = "10.1.0.${idx + 2}",
                pairingProof = proofFor(engine, "s$idx", "c$idx"),
                serverChallenge = "s$idx",
                clientNonce = "c$idx",
                profileName = name,
                avatarIndex = idx,
                colorIndex = idx + 5,
                frameId = "none"
            ) as LanRoomEngine.JoinOutcome.Accepted).member
        }

        engine.updateSettings(engine.hostSessionId, LanLobbySettings(modeId = LanModeId.WORD_IMPOSTOR, wordHint = false))
        val wordItem = Movie(id = -1000, title = "Volcano", year = "", language = "Nature", clues = listOf("Nature"))
        engine.startRound(engine.hostSessionId, wordItem)

        // With wordHint=false, impostor gets null categoryHint and zero secret word
        engine.currentMembers().forEach { m ->
            val card = engine.privateCardFor(m.sessionPlayerId)!!
            if (card is LanPrivateRoleCard.WordImpostor) {
                assertNull(card.categoryHint)
                assertFalse(card.toJson().toString().contains("Volcano"))
            }
            engine.markRoleCardReady(m.sessionPlayerId, engine.roundId)
        }
        engine.beginDiscussionFromOrder(engine.hostSessionId)
        engine.beginVoting(engine.hostSessionId)

        // 2 votes for p1, 2 votes for p2 -> exact 2-way tie for 1 impostor cutoff -> isTie = true, 0 points!
        val members = engine.currentMembers()
        val p0 = members[0].sessionPlayerId
        val p1 = members[1].sessionPlayerId
        val p2 = members[2].sessionPlayerId
        val p3 = members[3].sessionPlayerId

        engine.submitVote(p0, p1, engine.roundId, "v1")
        engine.submitVote(p2, p1, engine.roundId, "v2")
        engine.submitVote(p1, p2, engine.roundId, "v3")
        // Duplicate actionId is ignored idempotently
        val dup = engine.submitVote(p1, p3, engine.roundId, "v3")
        assertTrue(dup is LanRoomEngine.ActionOutcome.Duplicate)
        engine.submitVote(p3, p2, engine.roundId, "v4")

        val snap = engine.publicSnapshot()
        assertEquals(LanPhase.RESULTS, snap.phase)
        assertNotNull(snap.result)
        assertTrue(snap.result!!.isTie)
        assertTrue(snap.members.all { it.score == 0 })

        // Return to lobby and verify kick revokes token
        engine.returnToLobby(engine.hostSessionId)
        val kicked = guests[0]
        engine.removePlayerByHost(engine.hostSessionId, kicked.sessionPlayerId)
        val recon = engine.tryReconnect(kicked.sessionToken, kicked.sessionPlayerId)
        assertTrue(recon is LanRoomEngine.ReconnectOutcome.Rejected)
        assertEquals("removed", (recon as LanRoomEngine.ReconnectOutcome.Rejected).code)
    }

    @Test
    fun hostResetScoresAndReconnectTicketRoundTripAndExpiryWork() {
        val engine = LanRoomEngine(
            roomId = "roomReset",
            initialRoomName = "Score Room",
            hostProfile = hostProfile(),
            pairingPin = "333444",
            certSha256Hex = "e".repeat(64),
            rng = Random(9)
        )
        val g1 = (engine.tryJoin(
            remoteKey = "10.0.0.5",
            pairingProof = proofFor(engine, "sc1", "nc1"),
            serverChallenge = "sc1",
            clientNonce = "nc1",
            profileName = "Riya",
            avatarIndex = 0,
            colorIndex = 4,
            frameId = "none"
        ) as LanRoomEngine.JoinOutcome.Accepted).member
        val g2 = (engine.tryJoin(
            remoteKey = "10.0.0.6",
            pairingProof = proofFor(engine, "sc2", "nc2"),
            serverChallenge = "sc2",
            clientNonce = "nc2",
            profileName = "Sam",
            avatarIndex = 1,
            colorIndex = 6,
            frameId = "none"
        ) as LanRoomEngine.JoinOutcome.Accepted).member

        // Play quick round where everyone votes out impostor so scores > 0
        engine.startRound(engine.hostSessionId, sampleMovie())
        engine.currentMembers().forEach { engine.markRoleCardReady(it.sessionPlayerId, engine.roundId) }
        engine.beginDiscussionFromOrder(engine.hostSessionId)
        engine.beginVoting(engine.hostSessionId)
        val impSid = engine.currentMembers().first {
            engine.privateCardFor(it.sessionPlayerId) is LanPrivateRoleCard.MovieImpostor
        }.sessionPlayerId
        val crewSid = engine.currentMembers().first { it.sessionPlayerId != impSid }.sessionPlayerId
        engine.currentMembers().forEach { m ->
            val target = if (m.sessionPlayerId == impSid) crewSid else impSid
            engine.submitVote(m.sessionPlayerId, target, engine.roundId, "rv-${m.sessionPlayerId}")
        }
        assertTrue(engine.publicSnapshot().members.any { it.score > 0 })

        // Non-host cannot reset scores
        val guestReset = engine.resetScores(g1.sessionPlayerId)
        assertTrue(guestReset is LanRoomEngine.ActionOutcome.Rejected)
        assertEquals("forbidden", (guestReset as LanRoomEngine.ActionOutcome.Rejected).code)

        // Host resets all scores cleanly
        engine.returnToLobby(engine.hostSessionId)
        val hostReset = engine.resetScores(engine.hostSessionId)
        assertTrue(hostReset is LanRoomEngine.ActionOutcome.Applied)
        assertTrue(engine.publicSnapshot().members.all { it.score == 0 })

        // Reconnect ticket serializes cleanly and enforces expiry
        val ticket = LanReconnectTicket(
            roomId = "roomReset",
            roomName = "Score Room",
            hostIp = "192.168.43.1",
            port = 51000,
            sessionPlayerId = g2.sessionPlayerId,
            sessionToken = "abc123token",
            certSha256 = "f".repeat(64),
            savedAtMs = 1_000_000L
        )
        val parsed = LanReconnectTicket.parse(ticket.toJsonString())
        assertEquals(ticket, parsed)
        assertFalse(parsed!!.isExpired(1_000_000L + 60_000L))
        assertTrue(parsed.isExpired(1_000_000L + 3L * 60L * 60L * 1000L))
    }
}
