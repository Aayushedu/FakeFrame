package com.fakeframes.game

import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import org.json.JSONObject
import java.util.UUID

const val MAX_PROFILE_NAME_LENGTH = 16

@Immutable
enum class ProfileFrame(val id: String, val label: String) {
    NONE("none", "Classic"),
    CINEMA("cinema", "Cinema"),
    CORAL("coral", "Neon"),
    MINT("mint", "Mint"),
    SUNFLOWER("sunflower", "Sunflower");

    companion object {
        fun fromId(raw: String?): ProfileFrame =
            entries.firstOrNull { it.id == raw } ?: NONE
    }
}

@Immutable
data class PlayerProfile(
    val profileId: String,
    val displayName: String,
    val avatarIndex: Int = 0,
    val colorIndex: Int = 0,
    val frame: ProfileFrame = ProfileFrame.NONE,
    val configured: Boolean = false
)

fun clampProfileInput(raw: String): String =
    raw.replace(Regex("[\\r\\n\\t]+"), " ").take(MAX_PROFILE_NAME_LENGTH)

fun sanitizeProfileName(raw: String): String =
    raw.replace(Regex("[\\r\\n\\t\\p{Cntrl}]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(MAX_PROFILE_NAME_LENGTH)
        .ifBlank { "Player" }

fun serializeProfileJson(profile: PlayerProfile): String = JSONObject()
    .put("profileId", profile.profileId)
    .put("displayName", sanitizeProfileName(profile.displayName))
    .put("avatarIndex", profile.avatarIndex.mod(20))
    .put("colorIndex", profile.colorIndex.mod(20))
    .put("frame", profile.frame.id)
    .put("configured", profile.configured)
    .toString()

fun parseProfileJson(
    raw: String?,
    uuidGenerator: () -> String = { UUID.randomUUID().toString() }
): PlayerProfile {
    if (raw.isNullOrBlank()) {
        return PlayerProfile(
            profileId = uuidGenerator(),
            displayName = "Player",
            avatarIndex = 0,
            colorIndex = 0,
            frame = ProfileFrame.NONE,
            configured = false
        )
    }
    return runCatching {
        val j = JSONObject(raw)
        val pid = j.optString("profileId", "").trim().ifBlank { uuidGenerator() }
        val name = sanitizeProfileName(j.optString("displayName", "Player"))
        val avatar = j.optInt("avatarIndex", 0).mod(20)
        val color = j.optInt("colorIndex", 0).mod(20)
        val frame = ProfileFrame.fromId(j.optString("frame", "none"))
        val configured = j.optBoolean("configured", false)
        PlayerProfile(
            profileId = pid,
            displayName = name,
            avatarIndex = avatar,
            colorIndex = color,
            frame = frame,
            configured = configured
        )
    }.getOrElse {
        PlayerProfile(
            profileId = uuidGenerator(),
            displayName = "Player",
            avatarIndex = 0,
            colorIndex = 0,
            frame = ProfileFrame.NONE,
            configured = false
        )
    }
}

class ProfileStore(
    private val prefs: SharedPreferences?
) {
    fun load(): PlayerProfile {
        val raw = prefs?.getString(KEY_PROFILE, null)
        val parsed = parseProfileJson(raw)
        if (raw.isNullOrBlank() && prefs != null) {
            save(parsed)
        }
        return parsed
    }

    fun save(profile: PlayerProfile) {
        prefs?.edit { putString(KEY_PROFILE, serializeProfileJson(profile)) }
    }

    fun reset(): PlayerProfile {
        val fresh = PlayerProfile(
            profileId = UUID.randomUUID().toString(),
            displayName = "Player",
            avatarIndex = 0,
            colorIndex = 0,
            frame = ProfileFrame.NONE,
            configured = false
        )
        prefs?.edit { putString(KEY_PROFILE, serializeProfileJson(fresh)) }
        return fresh
    }

    companion object {
        const val PREFS_NAME = "player_profile"
        private const val KEY_PROFILE = "profile_json"
    }
}
