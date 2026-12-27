package com.fakeframes.game.lan

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.ProtocolException
import java.nio.charset.StandardCharsets
import javax.net.ssl.SSLHandshakeException

class LanProtocolAndCryptoTest {

    @Test
    fun invitePayloadRoundTripAndTamperRejection() {
        val validFp = "a".repeat(64)
        val payload = LanInvitePayload(
            protocolVersion = LAN_PROTOCOL_VERSION,
            hostIp = "192.168.43.1",
            port = 48123,
            roomId = "room99ab",
            pairingCode = "482910",
            certSha256 = validFp
        )
        val parsed = LanInvitePayload.parse(payload.toUriString())
        assertEquals(payload, parsed)

        assertNull(LanInvitePayload.parse("https://example.com/join"))
        assertNull(LanInvitePayload.parse("fakeframe://join?v=1&ip=192.168.1.2&port=0&room=r1&pin=123456&fp=$validFp"))
        assertNull(LanInvitePayload.parse("fakeframe://join?v=1&ip=192.168.1.2&port=4000&room=r1&pin=12&fp=$validFp"))
        assertNull(LanInvitePayload.parse("fakeframe://join?v=1&ip=192.168.1.2&port=4000&room=r1&pin=123456&fp=short"))
    }

    @Test
    fun framingRoundTripRejectsOversizedFramesAndVersionMismatch() {
        val baos = ByteArrayOutputStream()
        val env = LanEnvelope(
            type = LanMessageType.SUBMIT_VOTE,
            roomId = "r42",
            roundId = 3,
            stateRevision = 17L,
            actionId = "act-1",
            payload = JSONObject().put("targetSid", 2)
        )
        writeLanFrame(DataOutputStream(baos), env)
        val dis = DataInputStream(ByteArrayInputStream(baos.toByteArray()))
        val decoded = readLanFrame(dis)
        assertNotNull(decoded)
        assertEquals(LanMessageType.SUBMIT_VOTE, decoded!!.type)
        assertEquals(3, decoded.roundId)
        assertEquals(17L, decoded.stateRevision)
        assertEquals(2, decoded.payload.getInt("targetSid"))
        assertNull(readLanFrame(dis))

        // Oversized length prefix must fail safely without allocation DoS
        val badLenOut = ByteArrayOutputStream()
        DataOutputStream(badLenOut).writeInt(MAX_LAN_FRAME_BYTES + 1)
        var threwSize = false
        try {
            readLanFrame(DataInputStream(ByteArrayInputStream(badLenOut.toByteArray())))
        } catch (_: ProtocolException) {
            threwSize = true
        }
        assertTrue(threwSize)

        // Protocol version mismatch must surface LanVersionMismatchException
        val verOut = ByteArrayOutputStream()
        val verBytes = """{"v":99,"type":"Ping"}""".toByteArray(StandardCharsets.UTF_8)
        DataOutputStream(verOut).apply {
            writeInt(verBytes.size)
            write(verBytes)
        }
        var caughtVersion = -1
        try {
            readLanFrame(DataInputStream(ByteArrayInputStream(verOut.toByteArray())))
        } catch (e: LanVersionMismatchException) {
            caughtVersion = e.remoteVersion
        }
        assertEquals(99, caughtVersion)
    }

    @Test
    fun channelBoundHmacPairingAndFingerprintPinningVerify() {
        val idA = LanCrypto.createHostIdentity("Host-A")
        val idB = LanCrypto.createHostIdentity("Host-B")
        assertEquals(64, idA.certSha256Hex.length)

        val proofA = LanCrypto.computePairingProof(
            pairingPin = "654321",
            roomId = "room1",
            certSha256Hex = idA.certSha256Hex,
            serverChallenge = "srv123",
            clientNonce = "cli456"
        )
        val proofWrongCert = LanCrypto.computePairingProof(
            pairingPin = "654321",
            roomId = "room1",
            certSha256Hex = idB.certSha256Hex,
            serverChallenge = "srv123",
            clientNonce = "cli456"
        )
        assertFalse(LanCrypto.constantTimeEqualsHex(proofA, proofWrongCert))

        // Verify TLS server socket rejects wrong pinned cert
        val ss = idA.sslContext.serverSocketFactory.createServerSocket(0) as javax.net.ssl.SSLServerSocket
        try {
            val port = ss.localPort
            val serverThread = Thread {
                runCatching {
                    val c = ss.accept() as javax.net.ssl.SSLSocket
                    c.startHandshake()
                    c.close()
                }
            }
            serverThread.start()

            // Correct pin succeeds
            var seenFp = ""
            val okClientCtx = LanCrypto.createClientSslContext(idA.certSha256Hex) { seenFp = it }
            val okSock = okClientCtx.socketFactory.createSocket("127.0.0.1", port) as javax.net.ssl.SSLSocket
            okSock.startHandshake()
            okSock.close()
            assertEquals(idA.certSha256Hex, seenFp)
        } finally {
            ss.close()
        }

        // Wrong pin fails handshake
        val ss2 = idA.sslContext.serverSocketFactory.createServerSocket(0) as javax.net.ssl.SSLServerSocket
        try {
            val port2 = ss2.localPort
            val serverThread2 = Thread {
                runCatching {
                    val c = ss2.accept() as javax.net.ssl.SSLSocket
                    c.startHandshake()
                    c.close()
                }
            }
            serverThread2.start()

            val badCtx = LanCrypto.createClientSslContext(idB.certSha256Hex)
            val badSock = badCtx.socketFactory.createSocket("127.0.0.1", port2) as javax.net.ssl.SSLSocket
            var handshakeRejected = false
            try {
                badSock.startHandshake()
            } catch (_: SSLHandshakeException) {
                handshakeRejected = true
            } catch (_: Exception) {
                handshakeRejected = true
            } finally {
                runCatching { badSock.close() }
            }
            assertTrue(handshakeRejected)
        } finally {
            ss2.close()
        }
    }

    @Test
    fun redactionSanitizesSensitiveUriAndTokenFields() {
        val raw = "uri=fakeframe://join?pin=123456&fp=abcd1234&sessionToken=deadbeef"
        val clean = redactLanSecrets(raw)
        assertFalse(clean.contains("123456"))
        assertFalse(clean.contains("deadbeef"))
        assertFalse(clean.contains("abcd1234"))
    }
}
