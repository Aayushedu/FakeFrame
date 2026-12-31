package com.fakeframes.game.games

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.edit
import com.fakeframes.game.FakeFramePalette
import java.security.SecureRandom
import kotlin.random.Random
import kotlin.random.asKotlinRandom

/** Uniform cryptographic RNG source shared across party games. */
val partySecureRng: Random = SecureRandom().asKotlinRandom()

enum class ContentLevel(val id: String, val label: String, val description: String) {
    CHILL("chill", "Chill", "Family & all-friends friendly (default)"),
    SPICY("spicy", "Spicy", "Cheeky, bold party questions for friends"),
    ADULTS("adults", "18+", "Unlocked only after host confirmation");

    fun allows(requiredMax: ContentLevel): Boolean = ordinal >= requiredMax.ordinal

    companion object {
        fun fromId(id: String?): ContentLevel =
            entries.firstOrNull { it.id == id } ?: CHILL
    }
}

enum class GameCategory(val id: String, val label: String) {
    BLUFF("bluff", "Bluff and guess"),
    QUICK("quick", "Quick-fire"),
    TEAMS("teams", "Teams and acting"),
    ROLES("roles", "Hidden roles"),
    TALK("talk", "Talk and know me"),
    VOTES("votes", "Votes and trivia"),
    TOOLS("tools", "Party tools");

    fun badgeColors(p: FakeFramePalette): Pair<Color, Color> = when (this) {
        BLUFF -> p.coral to p.onCoral
        QUICK -> p.lemon to p.onLemon
        TEAMS -> p.mint to p.onMint
        ROLES -> p.pink to p.onPink
        TALK -> p.sky to p.onSky
        VOTES -> p.mint to p.onMint
        TOOLS -> p.lemon to p.onLemon
    }

    companion object {
        fun fromId(id: String?): GameCategory? =
            entries.firstOrNull { it.id == id }
    }
}

enum class EngineKind {
    STANDALONE,
    CARD_DECK,
    VOTING,
    QUICK_FIRE,
    INTRUDER,
    BLUFF_PICK,
    DIAL_GRID,
    HIDDEN_ROLE,
    TEAM_TIMER,
    SPECIAL
}

enum class GroupPenalty(val id: String, val label: String, val promptLine: String) {
    SING_TWO_LINES("sing", "Sing two lines", "Sing two dramatic lines from any song!"),
    SILLY_VOICE("voice", "Silly voice (1 round)", "Speak in an over-the-top cartoon or villain voice next round."),
    HARMLESS_STORY("story", "Short harmless story", "Tell a funny 20-second embarrassing-moment story."),
    COMPLIMENT("compliment", "Hype the next player", "Give the next player a surprisingly intense compliment."),
    SWAP_SEATS("swap", "Swap seats", "Trade seats cleanly with another player in the room.");

    companion object {
        fun fromId(id: String?): GroupPenalty =
            entries.firstOrNull { it.id == id } ?: SING_TWO_LINES
    }
}

/**
 * Enforces House Rule #1: 2 free judgment-free skips per player per session;
 * subsequent skips deduct 1 point cleanly without social pressure.
 */
class FreeSkipTracker(val freePerPlayer: Int = 2) {
    private val usedByPlayer = mutableStateMapOf<Int, Int>()

    fun skipsUsed(playerIdx: Int): Int = usedByPlayer[playerIdx] ?: 0

    fun freeSkipsLeft(playerIdx: Int): Int = (freePerPlayer - skipsUsed(playerIdx)).coerceAtLeast(0)

    /**
     * Records a skip for [playerIdx]. Returns the point cost (0 while free skips remain,
     * 1 once exhausted).
     */
    fun recordSkip(playerIdx: Int): Int {
        val used = skipsUsed(playerIdx)
        val cost = if (used < freePerPlayer) 0 else 1
        usedByPlayer[playerIdx] = used + 1
        return cost
    }

    fun reset() {
        usedByPlayer.clear()
    }
}

/** Persisted Hub & House Rules preferences stored separately from legacy filter/player stores. */
class PartyHubState(private val prefs: SharedPreferences? = null, initialPlayers: Int = 4) {
    var playersTonight by mutableIntStateOf(
        (prefs?.getInt("hub_players", initialPlayers) ?: initialPlayers).coerceIn(2, 20)
    )
        private set

    var contentLevel by mutableStateOf(
        ContentLevel.fromId(prefs?.getString("hub_level", ContentLevel.CHILL.id))
    )
        private set

    var adultsConfirmed by mutableStateOf(
        prefs?.getBoolean("hub_adults_confirmed", false) ?: false
    )
        private set

    var selectedPenalty by mutableStateOf(
        GroupPenalty.fromId(prefs?.getString("hub_penalty", GroupPenalty.SING_TWO_LINES.id))
    )
        private set

    private val skippedRuleIds = mutableStateMapOf<String, Boolean>().apply {
        prefs?.getStringSet("hub_skip_rules_ids", emptySet())?.forEach { put(it, true) }
    }

    private val favoriteIds = mutableStateMapOf<String, Boolean>().apply {
        prefs?.getStringSet("hub_favorite_ids", emptySet())?.forEach { put(it, true) }
    }

    fun updatePlayersTonight(count: Int) {
        val clamped = count.coerceIn(2, 20)
        playersTonight = clamped
        prefs?.edit { putInt("hub_players", clamped) }
    }

    fun setLevel(level: ContentLevel, hostConfirmedAdults: Boolean = false) {
        if (level == ContentLevel.ADULTS) {
            if (!adultsConfirmed && !hostConfirmedAdults) return
            adultsConfirmed = true
            prefs?.edit { putBoolean("hub_adults_confirmed", true) }
        }
        contentLevel = level
        prefs?.edit { putString("hub_level", level.id) }
    }

    fun updatePenalty(penalty: GroupPenalty) {
        selectedPenalty = penalty
        prefs?.edit { putString("hub_penalty", penalty.id) }
    }

    fun shouldSkipRules(gameId: String): Boolean = skippedRuleIds[gameId] == true

    fun setSkipRules(gameId: String, skip: Boolean) {
        if (skip) skippedRuleIds[gameId] = true else skippedRuleIds.remove(gameId)
        prefs?.edit { putStringSet("hub_skip_rules_ids", skippedRuleIds.keys.toSet()) }
    }

    fun resetSkipRules() {
        skippedRuleIds.clear()
        prefs?.edit { putStringSet("hub_skip_rules_ids", emptySet()) }
    }

    fun isFavorite(gameId: String): Boolean = favoriteIds[gameId] == true

    fun favoriteCount(): Int = favoriteIds.size

    fun toggleFavorite(gameId: String): Boolean {
        val next = !(favoriteIds[gameId] == true)
        if (next) favoriteIds[gameId] = true else favoriteIds.remove(gameId)
        prefs?.edit { putStringSet("hub_favorite_ids", favoriteIds.keys.toSet()) }
        return next
    }

    companion object {
        fun fromContext(ctx: Context, playerCount: Int): PartyHubState {
            val sp = ctx.getSharedPreferences("game_hub_prefs", Context.MODE_PRIVATE)
            return PartyHubState(sp, playerCount)
        }
    }
}
