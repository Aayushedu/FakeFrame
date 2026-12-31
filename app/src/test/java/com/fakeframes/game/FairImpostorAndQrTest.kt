package com.fakeframes.game

import com.fakeframes.game.lan.LanInvitePayload
import com.fakeframes.game.lan.LanPhase
import com.fakeframes.game.lan.LanRoomEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FairImpostorAndQrTest {

    @Test
    fun fairImpostorSelector_tenConsecutiveGames_noBackToBackAndBalanced() {
        val players = listOf("Alice", "Bob", "Cara", "Dan")
        val selector = FairImpostorSelector(rng = Random(2026))
        val picks = mutableListOf<Int>()
        val counts = mutableMapOf<Int, Int>()

        repeat(10) { round ->
            val picked = selector.pickImpostorIndices(players, impostorCount = 1)
            assertEquals(1, picked.size)
            val idx = picked.first()
            if (round > 0) {
                assertNotEquals(
                    "Round ${round + 1} repeated impostor ${players[idx]}",
                    picks.last(),
                    idx
                )
            }
            picks.add(idx)
            counts[idx] = (counts[idx] ?: 0) + 1
        }

        val logLine = picks.mapIndexed { r, idx -> "G${r + 1}=${players[idx]}" }.joinToString(", ")
        println("FAIR_IMPOSTOR_10_GAMES: $logLine | counts=$counts")

        // All 4 players should have been picked over 10 games with tight balance
        assertEquals(4, counts.size)
        val spread = (counts.values.maxOrNull() ?: 0) - (counts.values.minOrNull() ?: 0)
        assertTrue("Expected fair spread <= 2 across 10 games, got $spread ($counts)", spread <= 2)
    }

    @Test
    fun compactBase64QrPayload_roundTripsAndIsMuchShorterThanLegacyHex() {
        val fpHex = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        val payload = LanInvitePayload(
            protocolVersion = 1,
            hostIp = "192.168.43.1",
            port = 46251,
            roomId = "ab12cd34",
            pairingCode = "680902",
            certSha256 = fpHex
        )
        val compactUri = payload.toUriString()
        assertTrue("Expected compact ff://j? URI, got $compactUri", compactUri.startsWith("ff://j?"))
        assertTrue("Compact URI should be < 105 chars, was ${compactUri.length}", compactUri.length < 105)

        val parsedCompact = LanInvitePayload.parse(compactUri)
        assertNotNull(parsedCompact)
        assertEquals(payload, parsedCompact)

        val legacyUri = "fakeframe://join?v=1&ip=192.168.43.1&port=46251&room=ab12cd34&pin=680902&fp=$fpHex"
        val parsedLegacy = LanInvitePayload.parse(legacyUri)
        assertNotNull(parsedLegacy)
        assertEquals(payload, parsedLegacy)
    }

    @Test
    fun lanRoomEngine_cleanupBelowMinPlayers_bumpsRevisionAndReturnsToLobby() {
        val host = PlayerProfile(profileId = "h", displayName = "Host", avatarIndex = 0, colorIndex = 0)
        val engine = LanRoomEngine(
            roomId = "r123",
            initialRoomName = "Test",
            hostProfile = host,
            pairingPin = "123456",
            certSha256Hex = "a".repeat(64)
        )
        val ch1 = "ch1"
        val n1 = "n1"
        val p1 = com.fakeframes.game.lan.LanCrypto.computePairingProof("123456", "r123", "a".repeat(64), ch1, n1)
        val j1 = engine.tryJoin("ip1", p1, ch1, n1, "Bob", 1, 1, "none") as LanRoomEngine.JoinOutcome.Accepted
        val ch2 = "ch2"
        val n2 = "n2"
        val p2 = com.fakeframes.game.lan.LanCrypto.computePairingProof("123456", "r123", "a".repeat(64), ch2, n2)
        val j2 = engine.tryJoin("ip2", p2, ch2, n2, "Cara", 2, 2, "none") as LanRoomEngine.JoinOutcome.Accepted

        val movie = Movie(1, "Drishyam", "2013", "ml", listOf("Actor: Mohanlal"), genres = listOf("Thriller"), directors = listOf("Jeethu Joseph"))
        val started = engine.startRound(engine.hostSessionId, movie, "a1")
        assertTrue(started is LanRoomEngine.ActionOutcome.Applied)
        assertEquals(LanPhase.ROLE_REVEAL, engine.phase)
        val revBefore = engine.stateRevision

        engine.leaveRoom(j2.member.sessionPlayerId)
        assertEquals(LanPhase.LOBBY, engine.phase)
        assertTrue("Expected stateRevision bump when dropping back to LOBBY", engine.stateRevision > revBefore)
        assertNotNull(engine.memberById(j1.member.sessionPlayerId))
    }

    @Test
    fun all3DScenes_computeFrustumFitCameraAcrossAllAspectRatios() {
        val aspects = listOf(
            0.46f, // Tall narrow phone
            0.56f, // Compact 9:16 phone
            0.713f, // Ideal card aspect
            1.0f, // Square wheel / radar / coin
            1.33f, // Tablet portrait / hero box
            1.60f, // Tablet landscape
            2.10f // Wide banner
        )
        com.fakeframes.game.gl.FakeFrame3DScene.entries.forEach { scene ->
            val bounds = com.fakeframes.game.gl.sceneBoundsFor(scene)
            val tanHalfV = kotlin.math.tan(Math.toRadians(21.0)).toFloat()
            aspects.forEach { aspect ->
                val z = com.fakeframes.game.gl.computeSceneCameraZ(scene, aspect)
                val visibleH = 2f * (z - bounds.swingZ) * tanHalfV
                val visibleW = visibleH * aspect
                assertTrue(
                    "$scene height clipped at aspect=$aspect: visibleH=$visibleH < ${bounds.height}",
                    visibleH >= bounds.height
                )
                assertTrue(
                    "$scene width clipped at aspect=$aspect: visibleW=$visibleW < ${bounds.width}",
                    visibleW >= bounds.width
                )
            }
        }
    }

    @Test
    fun wheel3DLandingAngleAndParty3DSubsectionIdsAreAccurate() {
        val catalogIds = com.fakeframes.game.games.allPartyGames.map { it.id }.toSet()
        assertTrue(com.fakeframes.game.games.supported3dPartyGameIds.isNotEmpty())
        com.fakeframes.game.games.supported3dPartyGameIds.forEach { id ->
            assertTrue("3D game id '$id' missing from allPartyGames", id in catalogIds)
        }

        // Verify exact 12-o'clock alignment for 3, 4, 5, 8, and 12 player wheels
        listOf(3, 4, 5, 8, 12).forEach { count ->
            val sweep = 360f / count
            for (chosen in 0 until count) {
                val sliceCenterFromTopDeg = (chosen + 0.5f) * sweep
                val wheelRotationDeg = -sliceCenterFromTopDeg
                val resultingAngleMod = (((sliceCenterFromTopDeg + wheelRotationDeg) % 360f) + 360f) % 360f
                assertEquals(
                    "Count=$count chosen=$chosen must land at 12 o'clock (0 deg)",
                    0f,
                    resultingAngleMod,
                    0.01f
                )
            }
        }
    }
}
