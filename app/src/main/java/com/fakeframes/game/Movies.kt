package com.fakeframes.game

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.Locale

const val WIKIDATA_API_URL = "https://www.wikidata.org/w/api.php"

data class Movie(
    val id: Int,
    val title: String,
    val year: String,
    val language: String,
    val clues: List<String>,
    val genres: List<String> = emptyList()
) {
    fun json(): JSONObject = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("year", year)
        .put("language", language)
        .put("clues", JSONArray(clues))
        .put("genres", JSONArray(genres))

    companion object {
        fun parse(j: JSONObject): Movie {
            val cluesArr = j.optJSONArray("clues") ?: JSONArray()
            val genresArr = j.optJSONArray("genres") ?: JSONArray()
            return Movie(
                id = j.getInt("id"),
                title = j.getString("title"),
                year = j.optString("year", ""),
                language = j.optString("language", ""),
                clues = (0 until cluesArr.length()).mapNotNull {
                    cluesArr.optString(it).takeIf { c -> c.isNotBlank() }
                },
                genres = (0 until genresArr.length()).mapNotNull {
                    genresArr.optString(it).takeIf { g -> g.isNotBlank() }
                }
            )
        }
    }
}

fun formatMovieTitleYear(movie: Movie): String =
    if (movie.year.isNotBlank()) "${movie.title} (${movie.year})" else movie.title

interface CacheStore {
    fun readText(): String?
    fun writeText(text: String)
    fun clear()
}

class AtomicFileCacheStore(context: Context) : CacheStore {
    // Preserves legacy "wikidata-genres.json" filename so upgrades keep cached Wikidata films.
    private val cacheFile = File(context.filesDir, "wikidata-genres.json")
    private val cache = AtomicFile(cacheFile)

    override fun readText(): String? {
        if (!cacheFile.exists() && !File(cacheFile.path + ".bak").exists()) return null
        return String(cache.readFully(), Charsets.UTF_8)
    }

    override fun writeText(text: String) {
        val out = cache.startWrite()
        try {
            out.write(text.toByteArray(Charsets.UTF_8))
            cache.finishWrite(out)
        } catch (e: Exception) {
            cache.failWrite(out)
            throw e
        }
    }

    override fun clear() {
        cache.delete()
    }
}

fun interface WikidataTransport {
    fun getJson(url: String): JSONObject
}

class HttpWikidataTransport : WikidataTransport {
    override fun getJson(url: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("User-Agent", "FakeFrame/2.0 (pass-and-play Android party game)")
        connection.setRequestProperty("Accept", "application/json")
        return try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IOException("Wikidata returned HTTP $code. Please try again.")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
        } catch (e: SocketTimeoutException) {
            throw IOException("Wikidata request timed out. Check your connection and try again.", e)
        } catch (e: UnknownHostException) {
            throw IOException("Cannot reach Wikidata. Check your internet connection.", e)
        } finally {
            connection.disconnect()
        }
    }
}

private val wikidataLangMap = mapOf(
    "en" to "Q1860",
    "ml" to "Q36236",
    "ta" to "Q5885",
    "hi" to "Q1568",
    "te" to "Q8097",
    "kn" to "Q33673",
    "ko" to "Q9176",
    "ja" to "Q5287"
)
private val qidToLangCode = wikidataLangMap.entries.associate { (code, qid) -> qid to code }

class MovieRepository(
    private val store: CacheStore,
    private val transport: WikidataTransport = HttpWikidataTransport(),
    private val apiBase: String = WIKIDATA_API_URL
) {
    constructor(context: Context) : this(
        AtomicFileCacheStore(context),
        HttpWikidataTransport(),
        WIKIDATA_API_URL
    )

    suspend fun load(): List<Movie> = withContext(Dispatchers.IO) {
        val raw = store.readText() ?: return@withContext emptyList()
        try {
            val a = JSONArray(raw)
            (0 until a.length()).map { Movie.parse(a.getJSONObject(it)) }
        } catch (e: Exception) {
            throw IOException("Movie cache could not be read. It has been kept for recovery.", e)
        }
    }

    suspend fun save(movies: List<Movie>) = withContext(Dispatchers.IO) {
        val serialized = JSONArray(movies.map { it.json() }).toString()
        store.writeText(serialized)
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        store.clear()
    }

    suspend fun syncWikidata(language: String, page: Int, existing: List<Movie>): List<Movie> = withContext(Dispatchers.IO) {
        val langQid = wikidataLangMap[language]
        val srSearch = if (langQid != null) {
            "haswbstatement:P31=Q11424 haswbstatement:P364=$langQid"
        } else {
            "haswbstatement:P31=Q11424 haswbstatement:P921"
        }
        val offset = ((page - 1).coerceIn(0, 499)) * 10
        val searchUrl = "$apiBase?action=query&list=search&srsearch=" +
            URLEncoder.encode(srSearch, "UTF-8") +
            "&srlimit=10&sroffset=$offset&format=json"
        val searchJson = transport.getJson(searchUrl)
        val hits = searchJson.optJSONObject("query")?.optJSONArray("search") ?: JSONArray()
        val qids = (0 until hits.length()).mapNotNull { idx ->
            hits.optJSONObject(idx)?.optString("title")?.takeIf { it.matches(Regex("Q\\d+")) }
        }
        if (qids.isEmpty()) return@withContext existing

        val fetched = fetchMoviesByQids(qids)
        val byId = existing.associateBy { it.id }.toMutableMap()
        fetched.forEach { movie ->
            val old = byId[movie.id]
            byId[movie.id] = if (old == null) {
                movie
            } else {
                old.copy(
                    title = movie.title.ifBlank { old.title },
                    year = movie.year.ifBlank { old.year },
                    language = old.language.ifBlank { movie.language },
                    clues = (old.clues + movie.clues).distinct(),
                    genres = (old.genres + movie.genres).distinct()
                )
            }
        }
        val merged = byId.values.toList()
        save(merged)
        merged
    }

    suspend fun refreshCached(existing: List<Movie>): Pair<List<Movie>, Int> = withContext(Dispatchers.IO) {
        val qids = existing.filter { it.id > 0 }.map { "Q${it.id}" }
        if (qids.isEmpty()) return@withContext existing to 0

        val freshById = mutableMapOf<Int, Movie>()
        qids.chunked(12).forEach { chunk ->
            fetchMoviesByQids(chunk).forEach { freshById[it.id] = it }
        }
        var updatedCount = 0
        val merged = existing.map { old ->
            val fresh = freshById[old.id]
            if (fresh != null) {
                val combined = old.copy(
                    title = fresh.title.ifBlank { old.title },
                    year = fresh.year.ifBlank { old.year },
                    language = old.language.ifBlank { fresh.language },
                    clues = (old.clues + fresh.clues).distinct(),
                    genres = (old.genres + fresh.genres).distinct()
                )
                if (combined != old) updatedCount++
                combined
            } else {
                old
            }
        }
        save(merged)
        merged to updatedCount
    }

    private fun fetchMoviesByQids(qids: List<String>): List<Movie> {
        val filmsUrl = "$apiBase?action=wbgetentities&ids=" +
            URLEncoder.encode(qids.joinToString("|"), "UTF-8") +
            "&props=labels|claims&languages=en|en-us|en-gb|mul&languagefallback=1&format=json"
        val entities = transport.getJson(filmsUrl).optJSONObject("entities") ?: JSONObject()

        data class RawFilm(
            val id: Int,
            val title: String,
            val year: String,
            val lang: String,
            val genreQids: List<String>,
            val themeQids: List<String>,
            val characterQids: List<String>,
            val actorQids: List<String>
        )

        val rawList = mutableListOf<RawFilm>()
        val labelQids = linkedSetOf<String>()

        for (qid in qids) {
            val entity = entities.optJSONObject(qid) ?: continue
            val numericId = qid.removePrefix("Q").toIntOrNull() ?: continue
            val title = pickLabel(entity) ?: continue
            if (title.matches(Regex("Q\\d+"))) continue
            val claims = entity.optJSONObject("claims") ?: continue

            val year = extractYear(claims.optJSONArray("P577"))
            val langQids = extractClaimQids(claims.optJSONArray("P364"), limit = 3)
            val langCode = langQids.firstNotNullOfOrNull { qidToLangCode[it] } ?: ""
            val genreQids = extractClaimQids(claims.optJSONArray("P136"), limit = 5)
            val themeQids = extractClaimQids(claims.optJSONArray("P921"), limit = 8)
            val charQids = extractClaimQids(claims.optJSONArray("P674"), limit = 6)
            val actorQids = extractClaimQids(claims.optJSONArray("P161"), limit = 5)

            labelQids.addAll(genreQids)
            labelQids.addAll(themeQids)
            labelQids.addAll(charQids)
            labelQids.addAll(actorQids)
            rawList += RawFilm(numericId, title, year, langCode, genreQids, themeQids, charQids, actorQids)
        }

        val resolvedLabels = resolveLabels(labelQids.toList())
        return rawList.map { rf ->
            val genres = rf.genreQids.mapNotNull { resolvedLabels[it] }.distinct()
            val forbiddenWords = rf.title.lowercase(Locale.ROOT)
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter { it.length >= 3 }
                .toSet()

            fun isSafeClueText(text: String): Boolean {
                if (text.length !in 3..60) return false
                if (text.matches(Regex("Q\\d+"))) return false
                if (text.contains("spoiler", ignoreCase = true)) return false
                if (genres.any { it.equals(text, ignoreCase = true) }) return false
                val words = text.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }
                return words.none { it in forbiddenWords }
            }

            val taggedClues = buildList {
                rf.themeQids.mapNotNull { resolvedLabels[it] }
                    .filter(::isSafeClueText)
                    .forEach { add("Theme: $it") }
                rf.characterQids.mapNotNull { resolvedLabels[it] }
                    .filter(::isSafeClueText)
                    .forEach { add("Character: $it") }
                rf.actorQids.mapNotNull { resolvedLabels[it] }
                    .filter(::isSafeClueText)
                    .forEach { add("Actor: $it") }
            }.distinct()

            Movie(
                id = rf.id,
                title = rf.title,
                year = rf.year,
                language = rf.lang,
                clues = taggedClues,
                genres = genres
            )
        }
    }

    private fun resolveLabels(qids: List<String>): Map<String, String> {
        if (qids.isEmpty()) return emptyMap()
        val result = mutableMapOf<String, String>()
        qids.distinct().chunked(45).forEach { batch ->
            val url = "$apiBase?action=wbgetentities&ids=" +
                URLEncoder.encode(batch.joinToString("|"), "UTF-8") +
                "&props=labels&languages=en|en-us|en-gb|mul&languagefallback=1&format=json"
            val entities = transport.getJson(url).optJSONObject("entities") ?: return@forEach
            batch.forEach { qid ->
                pickLabel(entities.optJSONObject(qid))?.let { result[qid] = it }
            }
        }
        return result
    }

    private fun pickLabel(entity: JSONObject?): String? {
        val labels = entity?.optJSONObject("labels") ?: return null
        for (lang in listOf("en", "en-us", "en-gb", "mul")) {
            val value = labels.optJSONObject(lang)?.optString("value")?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return null
    }

    private fun extractClaimQids(claims: JSONArray?, limit: Int): List<String> {
        if (claims == null) return emptyList()
        return (0 until minOf(claims.length(), limit)).mapNotNull { idx ->
            claims.optJSONObject(idx)
                ?.optJSONObject("mainsnak")
                ?.optJSONObject("datavalue")
                ?.optJSONObject("value")
                ?.optString("id")
                ?.takeIf { it.matches(Regex("Q\\d+")) }
        }
    }

    private fun extractYear(claims: JSONArray?): String {
        if (claims == null || claims.length() == 0) return ""
        for (i in 0 until claims.length()) {
            val time = claims.optJSONObject(i)
                ?.optJSONObject("mainsnak")
                ?.optJSONObject("datavalue")
                ?.optJSONObject("value")
                ?.optString("time")
                .orEmpty()
            val match = Regex("[+-]?(\\d{4})-").find(time)
            if (match != null) return match.groupValues[1]
        }
        return ""
    }
}

// Offline curated starter library (preserves original 7 IDs -1..-7 plus curated classic decade coverage).
val demoMovies = listOf(
    Movie(
        id = -1,
        title = "Interstellar",
        year = "2014",
        language = "en",
        clues = listOf("Theme: Family", "Theme: Survival", "Theme: Spaceflight", "Character: Cooper", "Actor: Matthew McConaughey", "Actor: Anne Hathaway"),
        genres = listOf("Sci-Fi", "Drama")
    ),
    Movie(
        id = -2,
        title = "Inception",
        year = "2010",
        language = "en",
        clues = listOf("Theme: Dreams", "Theme: Reality", "Theme: Subconscious", "Character: Cobb", "Actor: Leonardo DiCaprio", "Actor: Joseph Gordon-Levitt"),
        genres = listOf("Sci-Fi", "Thriller")
    ),
    Movie(
        id = -3,
        title = "The Dark Knight",
        year = "2008",
        language = "en",
        clues = listOf("Theme: Justice", "Theme: Chaos", "Theme: Vigilantism", "Character: Bruce Wayne", "Actor: Christian Bale", "Actor: Heath Ledger"),
        genres = listOf("Action", "Crime")
    ),
    Movie(
        id = -4,
        title = "Drishyam",
        year = "2013",
        language = "ml",
        clues = listOf("Theme: Family", "Theme: Secrets", "Theme: Alibi", "Character: Georgekutty", "Actor: Mohanlal", "Actor: Meena"),
        genres = listOf("Crime", "Thriller")
    ),
    Movie(
        id = -5,
        title = "Manjummel Boys",
        year = "2024",
        language = "ml",
        clues = listOf("Theme: Friendship", "Theme: Survival", "Theme: Rescue", "Actor: Soubin Shahir", "Actor: Sreenath Bhasi"),
        genres = listOf("Adventure", "Drama")
    ),
    Movie(
        id = -6,
        title = "Jurassic Park",
        year = "1993",
        language = "en",
        clues = listOf("Theme: Genetic engineering", "Theme: Survival", "Theme: Dinosaurs", "Character: Alan Grant", "Actor: Sam Neill", "Actor: Jeff Goldblum"),
        genres = listOf("Sci-Fi", "Adventure")
    ),
    Movie(
        id = -7,
        title = "3 Idiots",
        year = "2009",
        language = "hi",
        clues = listOf("Theme: Friendship", "Theme: Education", "Theme: Pressure", "Character: Rancho", "Actor: Aamir Khan", "Actor: R. Madhavan"),
        genres = listOf("Comedy", "Drama")
    ),
    Movie(
        id = -8,
        title = "The Truman Show",
        year = "1998",
        language = "en",
        clues = listOf("Theme: Media manipulation", "Theme: Artificial town", "Theme: Surveillance", "Character: Meryl Burbank", "Actor: Jim Carrey", "Actor: Laura Linney"),
        genres = listOf("Drama", "Satire")
    ),
    Movie(
        id = -9,
        title = "Back to the Future",
        year = "1985",
        language = "en",
        clues = listOf("Theme: Time paradox", "Theme: Small town diner", "Theme: Lightning clocktower", "Character: Marty McFly", "Actor: Michael J. Fox", "Actor: Christopher Lloyd"),
        genres = listOf("Adventure", "Comedy")
    ),
    Movie(
        id = -10,
        title = "12 Angry Men",
        year = "1957",
        language = "en",
        clues = listOf("Theme: Reasonable doubt", "Theme: Jury deliberation", "Theme: Heatwave courtroom", "Character: Juror 8", "Actor: Henry Fonda", "Actor: Lee J. Cobb"),
        genres = listOf("Drama")
    ),
    Movie(
        id = -11,
        title = "Parasite",
        year = "2019",
        language = "ko",
        clues = listOf("Theme: Wealth inequality", "Theme: Basement secret", "Theme: Tutoring", "Character: Kim Ki-woo", "Actor: Song Kang-ho", "Actor: Cho Yeo-jeong"),
        genres = listOf("Thriller", "Drama")
    ),
    Movie(
        id = -12,
        title = "Spirited Away",
        year = "2001",
        language = "ja",
        clues = listOf("Theme: Spirit bathhouse", "Theme: Forgotten names", "Theme: Coming of age", "Character: Chihiro", "Character: Haku", "Actor: Rumi Hiiragi"),
        genres = listOf("Animation", "Fantasy")
    )
)
