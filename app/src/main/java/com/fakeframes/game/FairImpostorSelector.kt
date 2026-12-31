package com.fakeframes.game

import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import kotlin.math.pow
import kotlin.random.Random
import kotlin.random.asKotlinRandom

/**
 * Persisted, group-aware fair impostor selector shared by Pass & Play and LAN modes.
 *
 * Guarantees:
 * - Uses SecureRandom by default so picks are never fixed or predictable.
 * - Prevents the immediately preceding round's impostor(s) from repeating whenever
 *   enough other eligible players exist.
 * - Favours players who have been impostor less often using inverse-power weighted
 *   sampling without replacement.
 * - Remembers per-group history across app restarts via SharedPreferences.
 */
class FairImpostorSelector(
    private val prefs: SharedPreferences? = null,
    private val prefsKey: String = "impostor_history_v1",
    private val rng: Random = SecureRandom().asKotlinRandom()
) {
    private data class GroupHistory(
        val counts: MutableMap<String, Int> = mutableMapOf(),
        val lastImpostors: MutableSet<String> = mutableSetOf()
    )

    private val histories = mutableMapOf<String, GroupHistory>()

    init {
        loadFromPrefs()
    }

    @Synchronized
    fun pickImpostorIndices(
        playerNames: List<String>,
        impostorCount: Int
    ): Set<Int> {
        val n = playerNames.size
        if (n <= 0) return emptySet()
        val needed = impostorCount.coerceIn(1, n)
        if (needed == n) return (0 until n).toSet()

        val normNames = playerNames.map { normalizeName(it) }
        // Make keys unique within a round even if names somehow match
        val roundKeys = normNames.mapIndexed { idx, base ->
            if (normNames.count { it == base } > 1) "$base#$idx" else base
        }
        val groupKey = groupKeyFor(normNames)
        val history = histories.getOrPut(groupKey) { GroupHistory() }

        val nonPrevious = roundKeys.indices.filter { roundKeys[it] !in history.lastImpostors }
        val chosenIndices = mutableListOf<Int>()

        if (nonPrevious.size >= needed) {
            chosenIndices += weightedSampleWithoutReplacement(
                indices = nonPrevious,
                count = needed,
                keys = roundKeys,
                counts = history.counts
            )
        } else {
            // Take all non-previous players first if not enough remain, then fill fairly from previous
            chosenIndices += weightedSampleWithoutReplacement(
                indices = nonPrevious,
                count = nonPrevious.size,
                keys = roundKeys,
                counts = history.counts
            )
            val remainingNeed = needed - chosenIndices.size
            val fallbackPool = roundKeys.indices.filter { it !in chosenIndices }
            chosenIndices += weightedSampleWithoutReplacement(
                indices = fallbackPool,
                count = remainingNeed,
                keys = roundKeys,
                counts = history.counts
            )
        }

        val chosenKeys = chosenIndices.map { roundKeys[it] }.toSet()
        history.lastImpostors.clear()
        history.lastImpostors.addAll(chosenKeys)
        chosenKeys.forEach { key ->
            history.counts[key] = (history.counts[key] ?: 0) + 1
        }
        saveToPrefs()
        return chosenIndices.toSet()
    }

    @Synchronized
    fun historyCountFor(playerNames: List<String>, targetPlayerName: String): Int {
        val groupKey = groupKeyFor(playerNames.map { normalizeName(it) })
        return histories[groupKey]?.counts?.get(normalizeName(targetPlayerName)) ?: 0
    }

    @Synchronized
    fun lastImpostorsFor(playerNames: List<String>): Set<String> {
        val groupKey = groupKeyFor(playerNames.map { normalizeName(it) })
        return histories[groupKey]?.lastImpostors?.toSet() ?: emptySet()
    }

    private fun weightedSampleWithoutReplacement(
        indices: List<Int>,
        count: Int,
        keys: List<String>,
        counts: Map<String, Int>
    ): List<Int> {
        if (count <= 0 || indices.isEmpty()) return emptyList()
        val remaining = indices.toMutableList()
        val picked = mutableListOf<Int>()
        while (picked.size < count && remaining.isNotEmpty()) {
            val weights = remaining.map { idx ->
                val c = counts[keys[idx]] ?: 0
                1.0 / (1.0 + c).pow(1.6)
            }
            val totalWeight = weights.sum()
            var r = rng.nextDouble() * totalWeight
            var chosenPos = remaining.lastIndex
            for (pos in weights.indices) {
                r -= weights[pos]
                if (r <= 0.0) {
                    chosenPos = pos
                    break
                }
            }
            picked += remaining.removeAt(chosenPos)
        }
        return picked
    }

    private fun normalizeName(raw: String): String = raw.trim().lowercase()

    private fun groupKeyFor(normalizedNames: List<String>): String =
        normalizedNames.sorted().joinToString("|")

    private fun loadFromPrefs() {
        val raw = prefs?.getString(prefsKey, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val keys = root.keys()
            while (keys.hasNext()) {
                val gKey = keys.next()
                val obj = root.optJSONObject(gKey) ?: continue
                val countsObj = obj.optJSONObject("c") ?: JSONObject()
                val counts = mutableMapOf<String, Int>()
                val cKeys = countsObj.keys()
                while (cKeys.hasNext()) {
                    val ck = cKeys.next()
                    counts[ck] = countsObj.optInt(ck, 0).coerceAtLeast(0)
                }
                val lastArr = obj.optJSONArray("l") ?: JSONArray()
                val last = mutableSetOf<String>()
                for (i in 0 until lastArr.length()) {
                    lastArr.optString(i).takeIf { it.isNotBlank() }?.let { last.add(it) }
                }
                histories[gKey] = GroupHistory(counts, last)
            }
        }
    }

    private fun saveToPrefs() {
        val sp = prefs ?: return
        val root = JSONObject()
        // Keep up to 30 most recent groups so prefs stay tiny
        val entries = histories.entries.toList().takeLast(30)
        entries.forEach { (gKey, gh) ->
            val obj = JSONObject()
            val cObj = JSONObject()
            gh.counts.forEach { (k, v) -> cObj.put(k, v) }
            obj.put("c", cObj)
            obj.put("l", JSONArray(gh.lastImpostors.toList()))
            root.put(gKey, obj)
        }
        sp.edit { putString(prefsKey, root.toString()) }
    }
}
