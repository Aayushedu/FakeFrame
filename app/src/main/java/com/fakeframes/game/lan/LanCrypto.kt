package com.fakeframes.game.lan

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Generates an ephemeral ECDSA P-256 keypair, self-signed ASN.1 DER X.509 certificate,
 * standard TLS SSLContext, certificate SHA-256 fingerprint pinning, and HMAC pairing proof.
 * Uses only standard Java/Android JCA & JSSE primitives (zero custom cipher math).
 */
object LanCrypto {

    private val secureRandom = SecureRandom()

    data class HostTlsIdentity(
        val keyPair: KeyPair,
        val certificate: X509Certificate,
        val certSha256Hex: String,
        val sslContext: SSLContext
    )

    fun generatePairingPin(digits: Int = 6): String {
        val sb = StringBuilder(digits)
        repeat(digits) {
            sb.append(secureRandom.nextInt(10))
        }
        return sb.toString()
    }

    fun formatPinForDisplay(pin: String): String {
        val clean = pin.filter { it.isDigit() }
        return if (clean.length == 6) "${clean.substring(0, 3)}-${clean.substring(3)}" else clean
    }

    fun generateSessionToken(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun generateNonce(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun constantTimeEqualsHex(a: String, b: String): Boolean {
        val ba = a.lowercase(Locale.ROOT).toByteArray(StandardCharsets.UTF_8)
        val bb = b.lowercase(Locale.ROOT).toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(ba, bb)
    }

    /**
     * Channel-bound pairing proof combining roomId, verified server TLS certificate fingerprint,
     * server challenge nonce, and client nonce using HMAC-SHA256 keyed by the 6-digit pairing PIN.
     */
    fun computePairingProof(
        pairingPin: String,
        roomId: String,
        certSha256Hex: String,
        serverChallenge: String,
        clientNonce: String
    ): String {
        val normalizedPin = pairingPin.filter { it.isDigit() }.toByteArray(StandardCharsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(normalizedPin, "HmacSHA256"))
        val msg = "$roomId:${certSha256Hex.lowercase(Locale.ROOT)}:$serverChallenge:$clientNonce"
        return mac.doFinal(msg.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun createHostIdentity(commonName: String = "FakeFrame-LAN"): HostTlsIdentity {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        val keyPair = kpg.generateKeyPair()
        val now = System.currentTimeMillis()
        val cert = buildSelfSignedEcCertificate(
            keyPair = keyPair,
            commonName = commonName,
            notBefore = Date(now - 60_000L),
            notAfter = Date(now + 24L * 60L * 60L * 1000L)
        )
        val fp = sha256Hex(cert.encoded)
        val ssl = createServerSslContext(keyPair.private, cert)
        return HostTlsIdentity(keyPair, cert, fp, ssl)
    }

    fun createClientSslContext(
        expectedCertSha256Hex: String?,
        onServerCertFingerprint: (String) -> Unit = {}
    ): SSLContext {
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                    ?: throw CertificateException("Empty server certificate chain")
                leaf.checkValidity()
                val actualFp = sha256Hex(leaf.encoded)
                if (!expectedCertSha256Hex.isNullOrBlank() &&
                    !constantTimeEqualsHex(expectedCertSha256Hex, actualFp)
                ) {
                    throw CertificateException("TLS certificate fingerprint mismatch")
                }
                onServerCertFingerprint(actualFp)
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        return SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(tm), secureRandom)
        }
    }

    private fun createServerSslContext(privateKey: PrivateKey, cert: X509Certificate): SSLContext {
        val pwd = CharArray(0)
        val ksType = runCatching { KeyStore.getInstance("PKCS12") }
            .getOrElse { KeyStore.getInstance(KeyStore.getDefaultType()) }
        ksType.load(null, pwd)
        ksType.setKeyEntry("host", privateKey, pwd, arrayOf(cert))
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
        kmf.init(ksType, pwd)
        return SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, null, secureRandom)
        }
    }

    private fun buildSelfSignedEcCertificate(
        keyPair: KeyPair,
        commonName: String,
        notBefore: Date,
        notAfter: Date
    ): X509Certificate {
        val sigAlgId = byteArrayOf(
            0x30, 0x0A, // SEQUENCE len 10
            0x06, 0x08, 0x2A, 0x86.toByte(), 0x48, 0xCE.toByte(), 0x3D, 0x04, 0x03, 0x02 // sha256WithECDSA
        )
        val serial = BigInteger(127, secureRandom).add(BigInteger.ONE)
        val cnBytes = commonName.toByteArray(StandardCharsets.UTF_8)
        val attrTypeAndValue = derSeq(
            byteArrayOf(0x06, 0x03, 0x55, 0x04, 0x03) + derTag(0x0C, cnBytes)
        )
        val rdnSeq = derSeq(derTag(0x31, attrTypeAndValue))

        val utcFmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val validity = derSeq(
            derTag(0x17, utcFmt.format(notBefore).toByteArray(StandardCharsets.US_ASCII)) +
                derTag(0x17, utcFmt.format(notAfter).toByteArray(StandardCharsets.US_ASCII))
        )

        val versionExplicit = derTag(0xA0, derTag(0x02, byteArrayOf(0x02))) // v3 = 2
        val serialDer = derTag(0x02, serial.toByteArray())
        val spkiDer = keyPair.public.encoded

        val tbsCert = derSeq(
            versionExplicit + serialDer + sigAlgId + rdnSeq + validity + rdnSeq + spkiDer
        )
        val sig = Signature.getInstance("SHA256withECDSA").apply {
            initSign(keyPair.private, secureRandom)
            update(tbsCert)
        }.sign()

        val sigBitString = derTag(0x03, byteArrayOf(0x00) + sig)
        val fullCertDer = derSeq(tbsCert + sigAlgId + sigBitString)

        val factory = CertificateFactory.getInstance("X.509")
        return factory.generateCertificate(ByteArrayInputStream(fullCertDer)) as X509Certificate
    }

    private fun derSeq(content: ByteArray): ByteArray = derTag(0x30, content)

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(content.size + 6)
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            else -> {
                out.write(0x82)
                out.write((len shr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }
}
