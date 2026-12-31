package com.fakeframes.game.lan

import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.net.ProtocolException
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

const val LAN_PROTOCOL_VERSION = 1
const val MAX_LAN_FRAME_BYTES = 256 * 1024
const val LAN_SERVICE_TYPE = "_fakeframe._tcp."

enum class LanMessageType(val wire: String) {
    // Connection
    JOIN_REQUEST("JoinRequest"),
    JOIN_ACCEPTED("JoinAccepted"),
    JOIN_REJECTED("JoinRejected"),
    RECONNECT_REQUEST("ReconnectRequest"),
    RECONNECT_ACCEPTED("ReconnectAccepted"),
    PLAYER_CONNECTED("PlayerConnected"),
    PLAYER_DISCONNECTED("PlayerDisconnected"),
    LEAVE_ROOM("LeaveRoom"),

    // Lobby
    LOBBY_STATE("LobbyState"),
    PLAYER_READY("PlayerReady"),
    UPDATE_GAME_SETTINGS("UpdateGameSettings"),
    START_GAME("StartGame"),
    LOCK_ROOM("LockRoom"),
    REMOVE_PLAYER("RemovePlayer"),

    // Gameplay
    GAME_STARTED("GameStarted"),
    PHASE_CHANGED("PhaseChanged"),
    PRIVATE_PLAYER_STATE("PrivatePlayerState"),
    PUBLIC_GAME_STATE("PublicGameState"),
    SUBMIT_ACTION("SubmitAction"),
    ACTION_ACCEPTED("ActionAccepted"),
    ACTION_REJECTED("ActionRejected"),
    SUBMIT_VOTE("SubmitVote"),
    VOTE_PROGRESS("VoteProgress"),
    ROUND_RESULT("RoundResult"),
    SESSION_RESULT("SessionResult"),
    END_SESSION("EndSession"),

    // Health
    PING("Ping"),
    PONG("Pong"),
    SESSION_PAUSED("SessionPaused"),
    SESSION_RESUMED("SessionResumed"),
    SESSION_CLOSED("SessionClosed"),

    // Handshake challenge issued immediately after TLS accept
    AUTH_CHALLENGE("AuthChallenge");

    companion object {
        private val byWire = entries.associateBy { it.wire }
        fun fromWire(wire: String): LanMessageType? = byWire[wire]
    }
}

enum class LanModeId(
    val id: String,
    val title: String,
    val minPlayers: Int,
    val maxPlayers: Int
) {
    MOVIE_IMPOSTOR("movie", "Movie Impostor", 3, 20),
    WORD_IMPOSTOR("word", "Word Impostor", 3, 20);

    companion object {
        fun fromId(raw: String?): LanModeId =
            entries.firstOrNull { it.id == raw } ?: MOVIE_IMPOSTOR
    }
}

enum class LanPhase(val wire: String) {
    LOBBY("LOBBY"),
    ROLE_REVEAL("ROLE_REVEAL"),
    SPEAKING_ORDER("SPEAKING_ORDER"),
    DISCUSSION("DISCUSSION"),
    VOTING("VOTING"),
    RESULTS("RESULTS"),
    PAUSED("PAUSED"),
    ENDED("ENDED");

    companion object {
        fun fromWire(raw: String?): LanPhase =
            entries.firstOrNull { it.wire == raw } ?: LOBBY
    }
}

data class LanEnvelope(
    val protocolVersion: Int = LAN_PROTOCOL_VERSION,
    val type: LanMessageType,
    val roomId: String = "",
    val roundId: Int = 0,
    val stateRevision: Long = 0L,
    val actionId: String = "",
    val payload: JSONObject = JSONObject()
) {
    fun toJsonString(): String = JSONObject()
        .put("v", protocolVersion)
        .put("type", type.wire)
        .put("roomId", roomId)
        .put("roundId", roundId)
        .put("rev", stateRevision)
        .put("actionId", actionId)
        .put("payload", payload)
        .toString()

    companion object {
        fun fromJsonString(raw: String): LanEnvelope {
            val j = JSONObject(raw)
            val v = j.optInt("v", -1)
            if (v != LAN_PROTOCOL_VERSION) {
                throw LanVersionMismatchException(v)
            }
            val typeWire = j.optString("type", "")
            val type = LanMessageType.fromWire(typeWire)
                ?: throw ProtocolException("Unknown LAN message type: $typeWire")
            val payload = j.optJSONObject("payload") ?: JSONObject()
            return LanEnvelope(
                protocolVersion = v,
                type = type,
                roomId = j.optString("roomId", "").take(64),
                roundId = j.optInt("roundId", 0).coerceAtLeast(0),
                stateRevision = j.optLong("rev", 0L).coerceAtLeast(0L),
                actionId = j.optString("actionId", "").take(64),
                payload = payload
            )
        }
    }
}

class LanVersionMismatchException(val remoteVersion: Int) :
    ProtocolException("Incompatible protocol version: $remoteVersion (expected $LAN_PROTOCOL_VERSION)")

@Throws(IOException::class)
fun writeLanFrame(output: DataOutputStream, env: LanEnvelope) {
    val bytes = env.toJsonString().toByteArray(StandardCharsets.UTF_8)
    if (bytes.size > MAX_LAN_FRAME_BYTES) {
        throw ProtocolException("Outgoing frame exceeds cap (${bytes.size} > $MAX_LAN_FRAME_BYTES)")
    }
    output.writeInt(bytes.size)
    output.write(bytes)
    output.flush()
}

@Throws(IOException::class)
fun readLanFrame(input: DataInputStream): LanEnvelope? {
    val len = try {
        input.readInt()
    } catch (_: EOFException) {
        return null
    }
    if (len <= 0 || len > MAX_LAN_FRAME_BYTES) {
        throw ProtocolException("Invalid LAN frame length: $len")
    }
    val buf = ByteArray(len)
    input.readFully(buf)
    val raw = String(buf, StandardCharsets.UTF_8)
    return LanEnvelope.fromJsonString(raw)
}

data class LanLobbySettings(
    val modeId: LanModeId = LanModeId.MOVIE_IMPOSTOR,
    val impostorCount: Int = 1,
    val discussionSeconds: Int = 90,
    val language: String = "all",
    val releaseDecade: Int = 0,
    val popularityTier: String = "popular",
    val allowCharacters: Boolean = true,
    val wordCategory: String = "Random",
    val wordHint: Boolean = true,
    val playablePoolCount: Int = 0
) {
    fun toJson(): JSONObject = JSONObject()
        .put("modeId", modeId.id)
        .put("impostorCount", impostorCount.coerceIn(1, 9))
        .put("discussionSeconds", discussionSeconds.coerceIn(30, 300))
        .put("language", language)
        .put("releaseDecade", releaseDecade)
        .put("popularityTier", popularityTier)
        .put("allowCharacters", allowCharacters)
        .put("wordCategory", wordCategory)
        .put("wordHint", wordHint)
        .put("playablePoolCount", playablePoolCount.coerceAtLeast(0))

    companion object {
        fun fromJson(j: JSONObject?): LanLobbySettings {
            if (j == null) return LanLobbySettings()
            return LanLobbySettings(
                modeId = LanModeId.fromId(j.optString("modeId", "movie")),
                impostorCount = j.optInt("impostorCount", 1).coerceIn(1, 9),
                discussionSeconds = j.optInt("discussionSeconds", 90).coerceIn(30, 300),
                language = j.optString("language", "all").take(12),
                releaseDecade = j.optInt("releaseDecade", 0),
                popularityTier = j.optString("popularityTier", "popular").let {
                    if (it in setOf("popular", "balanced", "all")) it else "popular"
                },
                allowCharacters = j.optBoolean("allowCharacters", true),
                wordCategory = j.optString("wordCategory", "Random").take(24),
                wordHint = j.optBoolean("wordHint", true),
                playablePoolCount = j.optInt("playablePoolCount", 0).coerceAtLeast(0)
            )
        }
    }
}

data class LanPlayerInfo(
    val sessionPlayerId: Int,
    val displayName: String,
    val avatarIndex: Int,
    val colorIndex: Int,
    val sessionColorIndex: Int,
    val frameId: String,
    val isHost: Boolean,
    val isReady: Boolean,
    val connectionStatus: String, // "connected" | "reconnecting" | "disconnected"
    val colorAdjusted: Boolean,
    val score: Int
) {
    fun toJson(): JSONObject = JSONObject()
        .put("sid", sessionPlayerId)
        .put("name", displayName)
        .put("av", avatarIndex.mod(20))
        .put("col", colorIndex.mod(20))
        .put("scol", sessionColorIndex.mod(20))
        .put("frame", frameId)
        .put("host", isHost)
        .put("ready", isReady)
        .put("conn", connectionStatus)
        .put("cadj", colorAdjusted)
        .put("score", score)

    companion object {
        fun fromJson(j: JSONObject): LanPlayerInfo = LanPlayerInfo(
            sessionPlayerId = j.getInt("sid"),
            displayName = j.optString("name", "Player").take(20),
            avatarIndex = j.optInt("av", 0).mod(20),
            colorIndex = j.optInt("col", 0).mod(20),
            sessionColorIndex = j.optInt("scol", 0).mod(20),
            frameId = j.optString("frame", "none"),
            isHost = j.optBoolean("host", false),
            isReady = j.optBoolean("ready", false),
            connectionStatus = j.optString("conn", "connected"),
            colorAdjusted = j.optBoolean("cadj", false),
            score = j.optInt("score", 0)
        )
    }
}

/**
 * Strictly isolated private role payload sent ONLY to the owning player's TLS connection.
 * Impostor variants have ZERO fields capable of carrying the secret movie title or word.
 */
sealed class LanPrivateRoleCard {
    data class MovieCrew(
        val title: String,
        val year: String,
        val language: String,
        val genres: List<String>,
        val directors: List<String>,
        val cast: List<String>
    ) : LanPrivateRoleCard()

    data class MovieImpostor(
        val genreClue: String,
        val actorClue: String
    ) : LanPrivateRoleCard()

    data class WordCrew(
        val word: String,
        val category: String
    ) : LanPrivateRoleCard()

    data class WordImpostor(
        val categoryHint: String?
    ) : LanPrivateRoleCard()

    fun toJson(): JSONObject = when (this) {
        is MovieCrew -> JSONObject()
            .put("kind", "movie_crew")
            .put("title", title)
            .put("year", year)
            .put("lang", language)
            .put("genres", JSONArray(genres))
            .put("directors", JSONArray(directors))
            .put("cast", JSONArray(cast))
        is MovieImpostor -> JSONObject()
            .put("kind", "movie_impostor")
            .put("genre", genreClue)
            .put("actor", actorClue)
        is WordCrew -> JSONObject()
            .put("kind", "word_crew")
            .put("word", word)
            .put("category", category)
        is WordImpostor -> JSONObject()
            .put("kind", "word_impostor")
            .put("hint", categoryHint ?: "")
    }

    companion object {
        fun fromJson(j: JSONObject?): LanPrivateRoleCard? {
            if (j == null) return null
            return when (j.optString("kind", "")) {
                "movie_crew" -> MovieCrew(
                    title = j.optString("title", ""),
                    year = j.optString("year", ""),
                    language = j.optString("lang", ""),
                    genres = j.optJSONArray("genres").toStringList(),
                    directors = j.optJSONArray("directors").toStringList(),
                    cast = j.optJSONArray("cast").toStringList()
                )
                "movie_impostor" -> MovieImpostor(
                    genreClue = j.optString("genre", "Unknown"),
                    actorClue = j.optString("actor", "Unknown")
                )
                "word_crew" -> WordCrew(
                    word = j.optString("word", ""),
                    category = j.optString("category", "")
                )
                "word_impostor" -> WordImpostor(
                    categoryHint = j.optString("hint", "").takeIf { it.isNotBlank() }
                )
                else -> null
            }
        }
    }
}

data class LanRoundResult(
    val answerTitle: String,
    val answerSubtitle: String,
    val answerYear: String,
    val impostorSessionIds: Set<Int>,
    val eliminatedSessionIds: Set<Int>,
    val voteCountsBySessionId: Map<Int, Int>,
    val crewWin: Boolean,
    val isTie: Boolean,
    val winnerSessionIds: Set<Int>
) {
    fun toJson(): JSONObject {
        val vc = JSONObject()
        voteCountsBySessionId.forEach { (sid, cnt) -> vc.put(sid.toString(), cnt) }
        return JSONObject()
            .put("answerTitle", answerTitle)
            .put("answerSubtitle", answerSubtitle)
            .put("answerYear", answerYear)
            .put("impostors", JSONArray(impostorSessionIds.toList()))
            .put("eliminated", JSONArray(eliminatedSessionIds.toList()))
            .put("voteCounts", vc)
            .put("crewWin", crewWin)
            .put("isTie", isTie)
            .put("winners", JSONArray(winnerSessionIds.toList()))
    }

    companion object {
        fun fromJson(j: JSONObject?): LanRoundResult? {
            if (j == null) return null
            val vc = mutableMapOf<Int, Int>()
            val vcObj = j.optJSONObject("voteCounts") ?: JSONObject()
            val keys = vcObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                k.toIntOrNull()?.let { sid -> vc[sid] = vcObj.optInt(k, 0) }
            }
            return LanRoundResult(
                answerTitle = j.optString("answerTitle", ""),
                answerSubtitle = j.optString("answerSubtitle", ""),
                answerYear = j.optString("answerYear", ""),
                impostorSessionIds = j.optJSONArray("impostors").toIntSet(),
                eliminatedSessionIds = j.optJSONArray("eliminated").toIntSet(),
                voteCountsBySessionId = vc,
                crewWin = j.optBoolean("crewWin", false),
                isTie = j.optBoolean("isTie", false),
                winnerSessionIds = j.optJSONArray("winners").toIntSet()
            )
        }
    }
}

data class LanPublicSnapshot(
    val roomId: String,
    val roomName: String,
    val hostSessionId: Int,
    val isLocked: Boolean,
    val phase: LanPhase,
    val prePausePhase: LanPhase? = null,
    val pauseReason: String = "",
    val roundId: Int,
    val stateRevision: Long,
    val settings: LanLobbySettings,
    val members: List<LanPlayerInfo>,
    val readySessionIds: Set<Int>,
    val speakingOrderSessionIds: List<Int>,
    val discussionTotalSec: Int,
    val timerRemainingSec: Int,
    val timerPaused: Boolean,
    val votesSubmittedCount: Int,
    val totalVotersCount: Int,
    val result: LanRoundResult? = null
) {
    fun toJson(): JSONObject = JSONObject()
        .put("roomId", roomId)
        .put("roomName", roomName)
        .put("hostSid", hostSessionId)
        .put("locked", isLocked)
        .put("phase", phase.wire)
        .put("prePausePhase", prePausePhase?.wire ?: "")
        .put("pauseReason", pauseReason)
        .put("roundId", roundId)
        .put("rev", stateRevision)
        .put("settings", settings.toJson())
        .put("members", JSONArray().apply { members.forEach { put(it.toJson()) } })
        .put("readySids", JSONArray(readySessionIds.toList()))
        .put("speakingOrder", JSONArray(speakingOrderSessionIds))
        .put("discTotalSec", discussionTotalSec)
        .put("timerRemSec", timerRemainingSec)
        .put("timerPaused", timerPaused)
        .put("votesCount", votesSubmittedCount)
        .put("totalVoters", totalVotersCount)
        .apply {
            if (result != null && phase == LanPhase.RESULTS) {
                put("result", result.toJson())
            }
        }

    companion object {
        fun fromJson(j: JSONObject): LanPublicSnapshot {
            val membersArr = j.optJSONArray("members") ?: JSONArray()
            val membersList = (0 until membersArr.length()).mapNotNull { idx ->
                membersArr.optJSONObject(idx)?.let { LanPlayerInfo.fromJson(it) }
            }
            val preWire = j.optString("prePausePhase", "")
            val parsedPhase = LanPhase.fromWire(j.optString("phase", "LOBBY"))
            return LanPublicSnapshot(
                roomId = j.optString("roomId", ""),
                roomName = j.optString("roomName", "Fake Frame Room"),
                hostSessionId = j.optInt("hostSid", 1),
                isLocked = j.optBoolean("locked", false),
                phase = parsedPhase,
                prePausePhase = preWire.takeIf { it.isNotBlank() }?.let { LanPhase.fromWire(it) },
                pauseReason = j.optString("pauseReason", ""),
                roundId = j.optInt("roundId", 0),
                stateRevision = j.optLong("rev", 0L),
                settings = LanLobbySettings.fromJson(j.optJSONObject("settings")),
                members = membersList,
                readySessionIds = j.optJSONArray("readySids").toIntSet(),
                speakingOrderSessionIds = j.optJSONArray("speakingOrder").toIntList(),
                discussionTotalSec = j.optInt("discTotalSec", 90),
                timerRemainingSec = j.optInt("timerRemSec", 90),
                timerPaused = j.optBoolean("timerPaused", false),
                votesSubmittedCount = j.optInt("votesCount", 0),
                totalVotersCount = j.optInt("totalVoters", 0),
                result = if (parsedPhase == LanPhase.RESULTS) LanRoundResult.fromJson(j.optJSONObject("result")) else null
            )
        }
    }
}

data class LanInvitePayload(
    val protocolVersion: Int = LAN_PROTOCOL_VERSION,
    val hostIp: String,
    val port: Int,
    val roomId: String,
    val pairingCode: String,
    val certSha256: String
) {
    /**
     * Compact QR payload (~95 chars instead of ~133 hex chars) using URL-safe Base64 for the
     * 32-byte certificate SHA-256 fingerprint so QR modules stay larger and lock faster.
     */
    fun toUriString(): String {
        val enc = { s: String -> URLEncoder.encode(s, StandardCharsets.UTF_8.name()) }
        val fpB64 = hexToBase64Url(certSha256)
        return "ff://j?v=$protocolVersion&i=${enc(hostIp)}&p=$port&r=${enc(roomId)}&c=${enc(pairingCode)}&f=$fpB64"
    }

    companion object {
        fun parse(raw: String): LanInvitePayload? {
            val trimmed = raw.trim()
            val isCompact = trimmed.startsWith("ff://j?")
            val isLegacy = trimmed.startsWith("fakeframe://join?")
            if (!isCompact && !isLegacy) return null
            val query = trimmed.substringAfter("?")
            val params = mutableMapOf<String, String>()
            query.split("&").forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8.name())
                    val v = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8.name())
                    params[k] = v
                }
            }
            val ver = params["v"]?.toIntOrNull() ?: return null
            val ip = (params["i"] ?: params["ip"])?.trim().orEmpty()
            val port = (params["p"] ?: params["port"])?.toIntOrNull() ?: return null
            val room = (params["r"] ?: params["room"])?.trim().orEmpty()
            val pin = (params["c"] ?: params["pin"])?.filter { it.isDigit() }.orEmpty()
            val rawFp = (params["f"] ?: params["fp"])?.trim().orEmpty()
            val fpHex = if (rawFp.length == 64) {
                rawFp.lowercase()
            } else {
                base64UrlToHex(rawFp) ?: ""
            }
            if (ip.isBlank() || port !in 1..65535 || room.isBlank() || pin.length !in 4..12 || fpHex.length != 64) {
                return null
            }
            return LanInvitePayload(ver, ip, port, room, pin, fpHex)
        }

        private const val B64_URL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

        private fun hexToBase64Url(hex: String): String {
            val clean = hex.trim().lowercase()
            if (clean.length != 64) return clean
            val bytes = ByteArray(32)
            for (i in 0 until 32) {
                bytes[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            val out = StringBuilder(44)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xFF else 0
                out.append(B64_URL[(b0 ushr 2) and 0x3F])
                out.append(B64_URL[((b0 shl 4) or (b1 ushr 4)) and 0x3F])
                if (i + 1 < bytes.size) out.append(B64_URL[((b1 shl 2) or (b2 ushr 6)) and 0x3F])
                if (i + 2 < bytes.size) out.append(B64_URL[b2 and 0x3F])
                i += 3
            }
            return out.toString()
        }

        private fun base64UrlToHex(b64: String): String? {
            if (b64.isBlank()) return null
            val vals = IntArray(b64.length)
            for (i in b64.indices) {
                val ch = b64[i]
                val v = when (ch) {
                    in 'A'..'Z' -> ch - 'A'
                    in 'a'..'z' -> ch - 'a' + 26
                    in '0'..'9' -> ch - '0' + 52
                    '-', '+' -> 62
                    '_', '/' -> 63
                    else -> return null
                }
                vals[i] = v
            }
            val bytes = mutableListOf<Byte>()
            var i = 0
            while (i + 1 < vals.size) {
                val v0 = vals[i]
                val v1 = vals[i + 1]
                bytes.add(((v0 shl 2) or (v1 ushr 4)).toByte())
                if (i + 2 < vals.size) {
                    val v2 = vals[i + 2]
                    bytes.add((((v1 and 0x0F) shl 4) or (v2 ushr 2)).toByte())
                    if (i + 3 < vals.size) {
                        val v3 = vals[i + 3]
                        bytes.add((((v2 and 0x03) shl 6) or v3).toByte())
                    }
                }
                i += 4
            }
            if (bytes.size != 32) return null
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}

fun redactLanSecrets(text: String): String = text
    .replace(Regex("(pin=|pairingCode=|sessionToken=|proof=|fp=)[A-Za-z0-9\\-_]+"), "$1<redacted>")

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
}

private fun JSONArray?.toIntSet(): Set<Int> {
    if (this == null) return emptySet()
    val set = LinkedHashSet<Int>(length())
    for (i in 0 until length()) {
        set.add(optInt(i))
    }
    return set
}

private fun JSONArray?.toIntList(): List<Int> {
    if (this == null) return emptyList()
    return (0 until length()).map { optInt(it) }
}
