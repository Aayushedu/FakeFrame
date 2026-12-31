package com.fakeframes.game

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.AtomicFile
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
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
const val BUNDLED_MOVIE_ID_THRESHOLD = -100_000_000

@Immutable
data class Movie(
    val id: Int,
    val title: String,
    val year: String,
    val language: String,
    val clues: List<String>,
    val genres: List<String> = emptyList(),
    val imdbId: String = "",
    val wikidataQid: String = "",
    val directors: List<String> = emptyList(),
    val rating: Double? = null,
    val votes: Int = 0,
    val runtimeMinutes: Int? = null
) {
    fun json(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("year", year)
        put("language", language)
        put("clues", JSONArray(clues))
        put("genres", JSONArray(genres))
        if (imdbId.isNotBlank()) put("imdbId", imdbId)
        if (wikidataQid.isNotBlank()) put("wikidataQid", wikidataQid)
        if (directors.isNotEmpty()) put("directors", JSONArray(directors))
        if (rating != null) put("rating", rating)
        if (votes > 0) put("votes", votes)
        if (runtimeMinutes != null) put("runtimeMinutes", runtimeMinutes)
    }

    companion object {
        fun parse(j: JSONObject): Movie {
            val cluesArr = j.optJSONArray("clues") ?: JSONArray()
            val genresArr = j.optJSONArray("genres") ?: JSONArray()
            val dirsArr = j.optJSONArray("directors") ?: JSONArray()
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
                },
                imdbId = j.optString("imdbId", ""),
                wikidataQid = j.optString("wikidataQid", ""),
                directors = (0 until dirsArr.length()).mapNotNull {
                    dirsArr.optString(it).takeIf { d -> d.isNotBlank() }
                },
                rating = if (j.has("rating") && !j.isNull("rating")) j.optDouble("rating").takeIf { !it.isNaN() } else null,
                votes = j.optInt("votes", 0),
                runtimeMinutes = if (j.has("runtimeMinutes") && !j.isNull("runtimeMinutes")) j.optInt("runtimeMinutes") else null
            )
        }
    }
}

enum class ForeheadDeckType(val label: String) {
    MOVIES("Movies"),
    ACTORS("Actors"),
    CHARACTERS("Characters")
}

interface BundledMovieStore {
    fun hasDatabase(): Boolean = false
    fun totalDistinctCount(inMemoryMovies: List<Movie>): Int = 0
    fun countMatchingByLanguage(
        languages: Collection<String>,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>
    ): Map<String, Int> = emptyMap()
    fun countEligibleForPick(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>
    ): Int = 0
    fun pickAtOffset(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>,
        offset: Int
    ): Movie? = null
    fun previewMatching(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        limit: Int
    ): List<Movie> = emptyList()
    fun queryFilteredTitles(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = emptyList()
    fun queryDistinctActors(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = emptyList()
    fun queryDistinctCharacters(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = emptyList()
    fun close() {}
}

object EmptyBundledMovieStore : BundledMovieStore {
    override fun hasDatabase(): Boolean = false
    override fun totalDistinctCount(inMemoryMovies: List<Movie>): Int = 0
    override fun countMatchingByLanguage(
        languages: Collection<String>,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>
    ): Map<String, Int> = emptyMap()
    override fun countEligibleForPick(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>
    ): Int = 0
    override fun pickAtOffset(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>,
        offset: Int
    ): Movie? = null
    override fun previewMatching(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        limit: Int
    ): List<Movie> = emptyList()
}

class SqliteBundledMovieStore(
    private val context: Context,
    private val assetName: String = "movies.db",
    private val localDbName: String = "bundled-movies.db"
) : BundledMovieStore {

    private val lock = Any()
    @Volatile
    private var openedDb: SQLiteDatabase? = null

    private fun appStamp(): String = runCatching {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val ver = if (android.os.Build.VERSION.SDK_INT >= 28) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        "$ver:${info.lastUpdateTime}"
    }.getOrDefault("1")

    private fun ensureDb(): SQLiteDatabase? = synchronized(lock) {
        openedDb?.let { if (it.isOpen) return it }
        val dbFile = File(context.filesDir, localDbName)
        val metaFile = File(context.filesDir, "$localDbName.meta")
        val stamp = appStamp()
        val needsCopy = !dbFile.exists() || !metaFile.exists() ||
            runCatching { metaFile.readText(Charsets.UTF_8) }.getOrNull() != stamp

        if (needsCopy) {
            val copied = runCatching {
                val tmp = File(context.filesDir, "$localDbName.tmp")
                context.assets.open(assetName).use { input ->
                    tmp.outputStream().use { out ->
                        input.copyTo(out)
                    }
                }
                if (dbFile.exists()) dbFile.delete()
                if (!tmp.renameTo(dbFile)) {
                    tmp.copyTo(dbFile, overwrite = true)
                    tmp.delete()
                }
                metaFile.writeText(stamp, Charsets.UTF_8)
                true
            }.getOrDefault(false)
            if (!copied && !dbFile.exists()) return null
        }

        return runCatching {
            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).also {
                openedDb = it
            }
        }.getOrNull()
    }

    override fun hasDatabase(): Boolean = ensureDb() != null

    private fun findCollidingIds(db: SQLiteDatabase, inMemoryMovies: List<Movie>): Set<Int> {
        if (inMemoryMovies.isEmpty()) return emptySet()
        val titleYears = inMemoryMovies.map {
            it.title.trim().lowercase(Locale.ROOT) to it.year.trim()
        }.toSet()
        val qids = inMemoryMovies.mapNotNull { m ->
            when {
                m.wikidataQid.isNotBlank() -> m.wikidataQid
                m.id > 0 -> "Q${m.id}"
                else -> null
            }
        }.toSet()
        val imdbIds = inMemoryMovies.mapNotNull { it.imdbId.takeIf(String::isNotBlank) }.toSet()

        val colliding = hashSetOf<Int>()
        val titles = inMemoryMovies.map { it.title.trim() }.filter { it.isNotEmpty() }.distinct()
        titles.chunked(400).forEach { chunk ->
            val ph = chunk.joinToString(",") { "?" }
            db.rawQuery(
                "SELECT id, title, year, wikidata_qid, imdb_id FROM movies WHERE title IN ($ph) COLLATE NOCASE",
                chunk.toTypedArray()
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getInt(0)
                    val t = c.getString(1).trim().lowercase(Locale.ROOT)
                    val y = if (c.isNull(2)) "" else c.getInt(2).toString()
                    val qid = if (c.isNull(3)) "" else c.getString(3)
                    val iid = if (c.isNull(4)) "" else c.getString(4)
                    if ((t to y) in titleYears || (qid.isNotBlank() && qid in qids) || (iid.isNotBlank() && iid in imdbIds)) {
                        colliding += id
                    }
                }
            }
        }
        qids.toList().chunked(400).forEach { chunk ->
            val ph = chunk.joinToString(",") { "?" }
            db.rawQuery(
                "SELECT id FROM movies WHERE wikidata_qid IN ($ph)",
                chunk.toTypedArray()
            ).use { c ->
                while (c.moveToNext()) colliding += c.getInt(0)
            }
        }
        return colliding
    }

    private fun buildFilterClause(
        language: String?,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        excludedIds: Set<Int>
    ): Pair<String, Array<String>> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        if (!language.isNullOrBlank() && language != "all") {
            clauses += "language = ?"
            args += language
        }
        when (releaseDecade) {
            0 -> Unit
            -1 -> clauses += "decade = -1"
            else -> {
                clauses += "decade = ?"
                args += releaseDecade.toString()
            }
        }
        clauses += "genres_json != '[]'"
        clauses += "clues_json LIKE '%\"Actor: %'"
        val clueCol = if (allowCharacters) "clue_count_all" else "clue_count_no_char"
        clauses += "$clueCol >= ?"
        args += minClues.coerceAtLeast(1).toString()

        val sqlExcluded = excludedIds.take(800)
        if (sqlExcluded.isNotEmpty()) {
            clauses += "id NOT IN (${sqlExcluded.joinToString(",")})"
        }
        val where = if (clauses.isEmpty()) "1=1" else clauses.joinToString(" AND ")
        return where to args.toTypedArray()
    }

    private fun parseRow(c: android.database.Cursor): Movie {
        val id = c.getInt(0)
        val imdbId = c.getString(1) ?: ""
        val qid = c.getString(2) ?: ""
        val title = c.getString(3) ?: ""
        val year = if (c.isNull(4)) "" else c.getInt(4).toString()
        val lang = c.getString(5) ?: ""
        val genres = parseJsonStringList(c.getString(6))
        val dirs = parseJsonStringList(c.getString(7))
        val rating = if (c.isNull(8)) null else c.getDouble(8)
        val votes = c.getInt(9)
        val runtime = if (c.isNull(10)) null else c.getInt(10)
        val clues = parseJsonStringList(c.getString(11))
        return Movie(
            id = id,
            title = title,
            year = year,
            language = lang,
            clues = clues,
            genres = genres,
            imdbId = imdbId,
            wikidataQid = qid,
            directors = dirs,
            rating = rating,
            votes = votes,
            runtimeMinutes = runtime
        )
    }

    private fun parseJsonStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    override fun totalDistinctCount(inMemoryMovies: List<Movie>): Int {
        val db = ensureDb() ?: return 0
        val colliding = findCollidingIds(db, inMemoryMovies)
        val total = db.rawQuery("SELECT COUNT(*) FROM movies", emptyArray()).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        return (total - colliding.size).coerceAtLeast(0)
    }

    override fun countMatchingByLanguage(
        languages: Collection<String>,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>
    ): Map<String, Int> {
        val db = ensureDb() ?: return emptyMap()
        val colliding = findCollidingIds(db, inMemoryMovies)
        val (where, args) = buildFilterClause(
            language = null,
            releaseDecade = releaseDecade,
            allowCharacters = allowCharacters,
            minClues = minClues,
            excludedIds = colliding
        )
        val byLang = mutableMapOf<String, Int>()
        var total = 0
        db.rawQuery(
            "SELECT language, COUNT(*) FROM movies WHERE $where GROUP BY language",
            args
        ).use { c ->
            while (c.moveToNext()) {
                val lang = c.getString(0) ?: ""
                val cnt = c.getInt(1)
                byLang[lang] = cnt
                total += cnt
            }
        }
        byLang["all"] = total
        return byLang
    }

    override fun countEligibleForPick(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>
    ): Int {
        val db = ensureDb() ?: return 0
        val excluded = findCollidingIds(db, inMemoryMovies) + recentIds
        val (where, args) = buildFilterClause(language, releaseDecade, allowCharacters, minClues, excluded)
        return db.rawQuery("SELECT COUNT(*) FROM movies WHERE $where", args).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    override fun pickAtOffset(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>,
        offset: Int
    ): Movie? {
        val db = ensureDb() ?: return null
        val excluded = findCollidingIds(db, inMemoryMovies) + recentIds
        val (where, args) = buildFilterClause(language, releaseDecade, allowCharacters, minClues, excluded)
        val cols = "id, imdb_id, wikidata_qid, title, year, language, genres_json, directors_json, rating, votes, runtime_min, clues_json"
        return db.rawQuery(
            "SELECT $cols FROM movies WHERE $where ORDER BY votes DESC LIMIT 1 OFFSET ?",
            args + offset.coerceAtLeast(0).toString()
        ).use { c ->
            if (c.moveToFirst()) parseRow(c) else null
        }
    }

    override fun previewMatching(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        limit: Int
    ): List<Movie> {
        val db = ensureDb() ?: return emptyList()
        val colliding = findCollidingIds(db, inMemoryMovies)
        val (where, args) = buildFilterClause(language, releaseDecade, allowCharacters, minClues, colliding)
        val cols = "id, imdb_id, wikidata_qid, title, year, language, genres_json, directors_json, rating, votes, runtime_min, clues_json"
        val out = mutableListOf<Movie>()
        db.rawQuery(
            "SELECT $cols FROM movies WHERE $where ORDER BY votes DESC LIMIT ?",
            args + limit.coerceAtLeast(1).toString()
        ).use { c ->
            while (c.moveToNext()) {
                out += parseRow(c)
            }
        }
        return out
    }

    private fun buildDeckWhereClause(
        language: String,
        releaseDecade: Int,
        extraClauses: List<String>,
        excludedIds: Set<Int>
    ): Pair<String, Array<String>> {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (language.isNotBlank() && language != "all") {
            clauses += "language = ?"
            args += language
        }
        when (releaseDecade) {
            0 -> Unit
            -1 -> clauses += "decade = -1"
            else -> {
                clauses += "decade = ?"
                args += releaseDecade.toString()
            }
        }
        clauses += extraClauses
        val sqlExcluded = excludedIds.take(800)
        if (sqlExcluded.isNotEmpty()) {
            clauses += "id NOT IN (${sqlExcluded.joinToString(",")})"
        }
        val where = if (clauses.isEmpty()) "1=1" else clauses.joinToString(" AND ")
        return where to args.toTypedArray()
    }

    override fun queryFilteredTitles(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> {
        val db = ensureDb() ?: return emptyList()
        val colliding = findCollidingIds(db, inMemoryMovies)
        val (where, args) = buildDeckWhereClause(language, releaseDecade, emptyList(), colliding)
        val out = linkedMapOf<String, String>()
        db.rawQuery(
            "SELECT title FROM movies WHERE $where ORDER BY votes DESC",
            args
        ).use { c ->
            while (c.moveToNext()) {
                sanitizePromptName(c.getString(0))?.let { clean ->
                    val k = clean.lowercase(Locale.ROOT)
                    if (k !in out) out[k] = clean
                }
            }
        }
        return out.values.toList()
    }

    override fun queryDistinctActors(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = queryCluePrefixValues(language, releaseDecade, "Actor: ", inMemoryMovies)

    override fun queryDistinctCharacters(
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = queryCluePrefixValues(language, releaseDecade, "Character: ", inMemoryMovies)

    private fun queryCluePrefixValues(
        language: String,
        releaseDecade: Int,
        prefix: String,
        inMemoryMovies: List<Movie>
    ): List<String> {
        val db = ensureDb() ?: return emptyList()
        val colliding = findCollidingIds(db, inMemoryMovies)
        val (where, args) = buildDeckWhereClause(
            language = language,
            releaseDecade = releaseDecade,
            extraClauses = listOf("clues_json LIKE '%\"$prefix%'"),
            excludedIds = colliding
        )
        val out = linkedMapOf<String, String>()
        db.rawQuery(
            "SELECT clues_json FROM movies WHERE $where ORDER BY votes DESC",
            args
        ).use { c ->
            while (c.moveToNext()) {
                parseJsonStringList(c.getString(0))
                    .asSequence()
                    .filter { it.startsWith(prefix) }
                    .forEach { raw ->
                        sanitizePromptName(raw.removePrefix(prefix))?.let { clean ->
                            val k = clean.lowercase(Locale.ROOT)
                            if (k !in out) out[k] = clean
                        }
                    }
            }
        }
        return out.values.toList()
    }

    override fun close() {
        synchronized(lock) {
            runCatching { openedDb?.close() }
            openedDb = null
        }
    }
}

fun sanitizePromptName(raw: String?): String? {
    val clean = raw?.trim()?.replace(Regex("\\s+"), " ") ?: return null
    if (clean.length !in 2..90) return null
    if (clean.matches(Regex("Q\\d+"))) return null
    return clean
}

fun extractInMemoryDeckPrompts(
    movies: List<Movie>,
    deckType: ForeheadDeckType,
    language: String,
    releaseDecade: Int
): List<String> {
    val matching = movies.filter { matchesMovieFilters(it, language, releaseDecade) }
    val unique = linkedMapOf<String, String>()
    fun addClean(raw: String?) {
        sanitizePromptName(raw)?.let { clean ->
            val k = clean.lowercase(Locale.ROOT)
            if (k !in unique) unique[k] = clean
        }
    }
    when (deckType) {
        ForeheadDeckType.MOVIES -> matching.forEach { addClean(it.title) }
        ForeheadDeckType.ACTORS -> matching.forEach { m ->
            m.clues.filter { it.startsWith("Actor: ") }.forEach { addClean(it.removePrefix("Actor: ")) }
        }
        ForeheadDeckType.CHARACTERS -> matching.forEach { m ->
            m.clues.filter { it.startsWith("Character: ") }.forEach { addClean(it.removePrefix("Character: ")) }
        }
    }
    return unique.values.toList()
}

fun matchesMovieFilters(movie: Movie, language: String, releaseDecade: Int): Boolean {
    val langOk = language == "all" || movie.language == language
    val yearNum = movie.year.toIntOrNull()
    val yearOk = when (releaseDecade) {
        0 -> true
        -1 -> yearNum != null && yearNum < 1980
        else -> yearNum != null && yearNum in releaseDecade..(releaseDecade + 9)
    }
    return langOk && yearOk
}

fun formatMovieTitleYear(movie: Movie): String =
    if (movie.year.isNotBlank()) "${movie.title} (${movie.year})" else movie.title

fun safeGenreForClue(movie: Movie): String? {
    val titleWords = movie.title.lowercase(Locale.ROOT)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 3 }
        .toSet()
    return movie.genres
        .asSequence()
        .map { it.trim() }
        .map { g ->
            if (g.endsWith(" film", ignoreCase = true) && g.length > 6) {
                g.dropLast(5).trim().replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                }
            } else {
                g
            }
        }
        .firstOrNull { g ->
            g.length in 2..60 &&
                !g.equals("film", ignoreCase = true) &&
                !g.equals("feature film", ignoreCase = true) &&
                !g.equals("movie", ignoreCase = true) &&
                g.lowercase(Locale.ROOT)
                    .split(Regex("[^\\p{L}\\p{N}]+"))
                    .filter { it.length >= 3 }
                    .none { it in titleWords }
        }
}

fun safeMainActorForClue(movie: Movie): String? {
    val titleWords = movie.title.lowercase(Locale.ROOT)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.length >= 3 }
        .toSet()
    return movie.clues
        .asSequence()
        .filter { it.startsWith("Actor: ") }
        .map { it.removePrefix("Actor: ").trim() }
        .firstOrNull { actor ->
            actor.length in 2..60 &&
                !actor.matches(Regex("Q\\d+")) &&
                !actor.contains("spoiler", ignoreCase = true) &&
                actor.lowercase(Locale.ROOT)
                    .split(Regex("[^\\p{L}\\p{N}]+"))
                    .filter { it.length >= 3 }
                    .none { it in titleWords }
        }
}

fun impostorCluesFor(movie: Movie): List<String> {
    val genre = safeGenreForClue(movie) ?: return emptyList()
    val mainActor = safeMainActorForClue(movie) ?: return emptyList()
    return listOf("Genre: $genre", "Actor: $mainActor")
}

interface CacheStore {
    fun readText(): String?
    fun writeText(text: String)
    fun clear()
}

class AtomicFileCacheStore(private val context: Context) : CacheStore {
    // Preserves legacy "wikidata-genres.json" filename so upgrades keep cached Wikidata films.
    private val cacheFile by lazy { File(context.filesDir, "wikidata-genres.json") }
    private val cache by lazy { AtomicFile(cacheFile) }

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
    private val apiBase: String = WIKIDATA_API_URL,
    private val bundledStore: BundledMovieStore = EmptyBundledMovieStore
) {
    constructor(context: Context) : this(
        AtomicFileCacheStore(context),
        HttpWikidataTransport(),
        WIKIDATA_API_URL,
        SqliteBundledMovieStore(context)
    )

    suspend fun isBundledDatabaseAvailable(): Boolean = withContext(Dispatchers.IO) {
        bundledStore.hasDatabase()
    }

    suspend fun bundledTotalCount(inMemoryMovies: List<Movie>): Int = withContext(Dispatchers.IO) {
        bundledStore.totalDistinctCount(inMemoryMovies)
    }

    suspend fun bundledCountsByLanguage(
        languages: Collection<String>,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        bundledStore.countMatchingByLanguage(languages, releaseDecade, allowCharacters, minClues, inMemoryMovies)
    }

    suspend fun bundledPlayableCountForPick(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>
    ): Int = withContext(Dispatchers.IO) {
        bundledStore.countEligibleForPick(language, releaseDecade, allowCharacters, minClues, inMemoryMovies, recentIds)
    }

    suspend fun pickBundledAtOffset(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        recentIds: Set<Int>,
        offset: Int
    ): Movie? = withContext(Dispatchers.IO) {
        bundledStore.pickAtOffset(language, releaseDecade, allowCharacters, minClues, inMemoryMovies, recentIds, offset)
    }

    suspend fun previewBundled(
        language: String,
        releaseDecade: Int,
        allowCharacters: Boolean,
        minClues: Int,
        inMemoryMovies: List<Movie>,
        limit: Int = 20
    ): List<Movie> = withContext(Dispatchers.IO) {
        bundledStore.previewMatching(language, releaseDecade, allowCharacters, minClues, inMemoryMovies, limit)
    }

    suspend fun loadDeckPrompts(
        deckType: ForeheadDeckType,
        language: String,
        releaseDecade: Int,
        inMemoryMovies: List<Movie>
    ): List<String> = withContext(Dispatchers.IO) {
        val collected = linkedMapOf<String, String>()
        fun addClean(raw: String?) {
            sanitizePromptName(raw)?.let { clean ->
                val k = clean.lowercase(Locale.ROOT)
                if (k !in collected) collected[k] = clean
            }
        }
        extractInMemoryDeckPrompts(inMemoryMovies, deckType, language, releaseDecade).forEach(::addClean)
        val bundled = when (deckType) {
            ForeheadDeckType.MOVIES -> bundledStore.queryFilteredTitles(language, releaseDecade, inMemoryMovies)
            ForeheadDeckType.ACTORS -> bundledStore.queryDistinctActors(language, releaseDecade, inMemoryMovies)
            ForeheadDeckType.CHARACTERS -> bundledStore.queryDistinctCharacters(language, releaseDecade, inMemoryMovies)
        }
        bundled.forEach(::addClean)
        collected.values.toList()
    }

    fun close() {
        runCatching { bundledStore.close() }
    }

    suspend fun load(): List<Movie> = withContext(Dispatchers.IO) {
        val raw = store.readText() ?: return@withContext emptyList()
        try {
            val a = JSONArray(raw)
            (0 until a.length()).map { Movie.parse(a.getJSONObject(it)) }
        } catch (ce: CancellationException) {
            throw ce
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
            "&srlimit=10&sroffset=$offset&srsort=sitelinks_desc&format=json"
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
                    genres = (old.genres + movie.genres).distinct(),
                    directors = (old.directors + movie.directors).distinct(),
                    votes = maxOf(movie.votes, old.votes)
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
                    genres = (old.genres + fresh.genres).distinct(),
                    directors = (old.directors + fresh.directors).distinct(),
                    votes = maxOf(fresh.votes, old.votes)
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
            "&props=labels|claims|sitelinks&languages=en|en-us|en-gb|mul&languagefallback=1&format=json"
        val entities = transport.getJson(filmsUrl).optJSONObject("entities") ?: JSONObject()

        data class RawFilm(
            val id: Int,
            val title: String,
            val year: String,
            val lang: String,
            val genreQids: List<String>,
            val themeQids: List<String>,
            val characterQids: List<String>,
            val actorQids: List<String>,
            val directorQids: List<String>,
            val sitelinkCount: Int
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
            val directorQids = extractClaimQids(claims.optJSONArray("P57"), limit = 3)
            val sitelinks = entity.optJSONObject("sitelinks")?.length() ?: 0

            labelQids.addAll(genreQids)
            labelQids.addAll(themeQids)
            labelQids.addAll(charQids)
            labelQids.addAll(actorQids)
            labelQids.addAll(directorQids)
            rawList += RawFilm(numericId, title, year, langCode, genreQids, themeQids, charQids, actorQids, directorQids, sitelinks)
        }

        val resolvedLabels = resolveLabels(labelQids.toList())
        return rawList.map { rf ->
            val genres = rf.genreQids.mapNotNull { resolvedLabels[it] }.distinct()
            val directors = rf.directorQids.mapNotNull { resolvedLabels[it] }.distinct()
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
                genres = genres,
                wikidataQid = "Q${rf.id}",
                directors = directors,
                votes = if (rf.sitelinkCount > 0) rf.sitelinkCount * 500 else 0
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

// Offline curated starter library (preserves original IDs -1..-12 plus popular global crowd-pleasers across en/hi/ko/ja without colliding with bundled ml rows).
val demoMovies = listOf(
    Movie(
        id = -1,
        title = "Interstellar",
        year = "2014",
        language = "en",
        clues = listOf("Theme: Family", "Theme: Survival", "Theme: Spaceflight", "Character: Cooper", "Actor: Matthew McConaughey", "Actor: Anne Hathaway"),
        genres = listOf("Sci-Fi", "Drama"),
        directors = listOf("Christopher Nolan"),
        votes = 2_200_000
    ),
    Movie(
        id = -2,
        title = "Inception",
        year = "2010",
        language = "en",
        clues = listOf("Theme: Dreams", "Theme: Reality", "Theme: Subconscious", "Character: Cobb", "Actor: Leonardo DiCaprio", "Actor: Joseph Gordon-Levitt"),
        genres = listOf("Sci-Fi", "Thriller"),
        directors = listOf("Christopher Nolan"),
        votes = 2_600_000
    ),
    Movie(
        id = -3,
        title = "The Dark Knight",
        year = "2008",
        language = "en",
        clues = listOf("Theme: Justice", "Theme: Chaos", "Theme: Vigilantism", "Character: Bruce Wayne", "Actor: Christian Bale", "Actor: Heath Ledger"),
        genres = listOf("Action", "Crime"),
        directors = listOf("Christopher Nolan"),
        votes = 2_900_000
    ),
    Movie(
        id = -4,
        title = "Drishyam",
        year = "2013",
        language = "ml",
        clues = listOf("Theme: Family", "Theme: Secrets", "Theme: Alibi", "Character: Georgekutty", "Actor: Mohanlal", "Actor: Meena"),
        genres = listOf("Crime", "Thriller"),
        directors = listOf("Jeethu Joseph"),
        votes = 2_100_000
    ),
    Movie(
        id = -5,
        title = "Manjummel Boys",
        year = "2024",
        language = "ml",
        clues = listOf("Theme: Friendship", "Theme: Survival", "Theme: Rescue", "Actor: Soubin Shahir", "Actor: Sreenath Bhasi"),
        genres = listOf("Adventure", "Drama"),
        directors = listOf("Chidambaram"),
        votes = 1_900_000
    ),
    Movie(
        id = -6,
        title = "Jurassic Park",
        year = "1993",
        language = "en",
        clues = listOf("Theme: Genetic engineering", "Theme: Survival", "Theme: Dinosaurs", "Character: Alan Grant", "Actor: Sam Neill", "Actor: Jeff Goldblum"),
        genres = listOf("Sci-Fi", "Adventure"),
        directors = listOf("Steven Spielberg"),
        votes = 1_800_000
    ),
    Movie(
        id = -7,
        title = "3 Idiots",
        year = "2009",
        language = "hi",
        clues = listOf("Theme: Friendship", "Theme: Education", "Theme: Pressure", "Character: Rancho", "Actor: Aamir Khan", "Actor: R. Madhavan"),
        genres = listOf("Comedy", "Drama"),
        directors = listOf("Rajkumar Hirani"),
        votes = 2_100_000
    ),
    Movie(
        id = -8,
        title = "The Truman Show",
        year = "1998",
        language = "en",
        clues = listOf("Theme: Media manipulation", "Theme: Artificial town", "Theme: Surveillance", "Character: Meryl Burbank", "Actor: Jim Carrey", "Actor: Laura Linney"),
        genres = listOf("Drama", "Satire"),
        directors = listOf("Peter Weir"),
        votes = 1_650_000
    ),
    Movie(
        id = -9,
        title = "Back to the Future",
        year = "1985",
        language = "en",
        clues = listOf("Theme: Time paradox", "Theme: Small town diner", "Theme: Lightning clocktower", "Character: Marty McFly", "Actor: Michael J. Fox", "Actor: Christopher Lloyd"),
        genres = listOf("Adventure", "Comedy"),
        directors = listOf("Robert Zemeckis"),
        votes = 1_550_000
    ),
    Movie(
        id = -10,
        title = "12 Angry Men",
        year = "1957",
        language = "en",
        clues = listOf("Theme: Reasonable doubt", "Theme: Jury deliberation", "Theme: Heatwave courtroom", "Character: Juror 8", "Actor: Henry Fonda", "Actor: Lee J. Cobb"),
        genres = listOf("Drama"),
        directors = listOf("Sidney Lumet"),
        votes = 1_200_000
    ),
    Movie(
        id = -11,
        title = "Parasite",
        year = "2019",
        language = "ko",
        clues = listOf("Theme: Wealth inequality", "Theme: Basement secret", "Theme: Tutoring", "Character: Kim Ki-woo", "Actor: Song Kang-ho", "Actor: Cho Yeo-jeong"),
        genres = listOf("Thriller", "Drama"),
        directors = listOf("Bong Joon Ho"),
        votes = 2_000_000
    ),
    Movie(
        id = -12,
        title = "Spirited Away",
        year = "2001",
        language = "ja",
        clues = listOf("Theme: Spirit bathhouse", "Theme: Forgotten names", "Theme: Coming of age", "Character: Chihiro", "Character: Haku", "Actor: Rumi Hiiragi"),
        genres = listOf("Animation", "Fantasy"),
        directors = listOf("Hayao Miyazaki"),
        votes = 1_700_000
    ),
    Movie(-13, "Titanic", "1997", "en", listOf("Actor: Leonardo DiCaprio", "Actor: Kate Winslet", "Theme: Ocean liner"), listOf("Romance", "Drama"), directors = listOf("James Cameron"), votes = 2_300_000),
    Movie(-14, "The Matrix", "1999", "en", listOf("Actor: Keanu Reeves", "Actor: Laurence Fishburne", "Theme: Simulated reality"), listOf("Sci-Fi", "Action"), directors = listOf("Lana Wachowski", "Lilly Wachowski"), votes = 2_100_000),
    Movie(-15, "Avengers: Endgame", "2019", "en", listOf("Actor: Robert Downey Jr.", "Actor: Chris Evans", "Theme: Time heist"), listOf("Action", "Sci-Fi"), directors = listOf("Anthony Russo", "Joe Russo"), votes = 2_400_000),
    Movie(-16, "Avatar", "2009", "en", listOf("Actor: Sam Worthington", "Actor: Zoe Saldana", "Theme: Alien moon"), listOf("Sci-Fi", "Adventure"), directors = listOf("James Cameron"), votes = 2_000_000),
    Movie(-17, "The Shawshank Redemption", "1994", "en", listOf("Actor: Tim Robbins", "Actor: Morgan Freeman", "Theme: Hope inside prison"), listOf("Drama"), directors = listOf("Frank Darabont"), votes = 2_950_000),
    Movie(-18, "The Godfather", "1972", "en", listOf("Actor: Marlon Brando", "Actor: Al Pacino", "Theme: Family dynasty"), listOf("Crime", "Drama"), directors = listOf("Francis Ford Coppola"), votes = 2_100_000),
    Movie(-19, "Forrest Gump", "1994", "en", listOf("Actor: Tom Hanks", "Actor: Robin Wright", "Theme: Park bench storytelling"), listOf("Drama", "Comedy"), directors = listOf("Robert Zemeckis"), votes = 2_300_000),
    Movie(-20, "Pulp Fiction", "1994", "en", listOf("Actor: John Travolta", "Actor: Samuel L. Jackson", "Theme: Intersecting stories"), listOf("Crime", "Drama"), directors = listOf("Quentin Tarantino"), votes = 2_250_000),
    Movie(-21, "Toy Story", "1995", "en", listOf("Actor: Tom Hanks", "Actor: Tim Allen", "Theme: Living childhood keepsakes"), listOf("Animation", "Comedy"), directors = listOf("John Lasseter"), votes = 1_500_000),
    Movie(-22, "The Lion King", "1994", "en", listOf("Actor: Matthew Broderick", "Actor: James Earl Jones", "Theme: Circle of life"), listOf("Animation", "Adventure"), directors = listOf("Roger Allers", "Rob Minkoff"), votes = 1_450_000),
    Movie(-23, "Finding Nemo", "2003", "en", listOf("Actor: Albert Brooks", "Actor: Ellen DeGeneres", "Theme: Ocean rescue journey"), listOf("Animation", "Adventure"), directors = listOf("Andrew Stanton"), votes = 1_400_000),
    Movie(-24, "Gladiator", "2000", "en", listOf("Actor: Russell Crowe", "Actor: Joaquin Phoenix", "Theme: Roman arena"), listOf("Action", "Drama"), directors = listOf("Ridley Scott"), votes = 1_700_000),
    Movie(-25, "Spider-Man: Into the Spider-Verse", "2018", "en", listOf("Actor: Shameik Moore", "Actor: Hailee Steinfeld", "Theme: Multiverse portals"), listOf("Animation", "Action"), directors = listOf("Bob Persichetti"), votes = 1_650_000),
    Movie(-26, "Harry Potter and the Philosopher's Stone", "2001", "en", listOf("Actor: Daniel Radcliffe", "Actor: Emma Watson", "Theme: Magic boarding school"), listOf("Fantasy", "Adventure"), directors = listOf("Chris Columbus"), votes = 1_850_000),
    Movie(-27, "The Lord of the Rings: The Fellowship of the Ring", "2001", "en", listOf("Actor: Elijah Wood", "Actor: Ian McKellen", "Theme: Volcano quest"), listOf("Fantasy", "Adventure"), directors = listOf("Peter Jackson"), votes = 2_050_000),
    Movie(-28, "Home Alone", "1990", "en", listOf("Actor: Macaulay Culkin", "Actor: Joe Pesci", "Theme: Holiday burglar traps"), listOf("Comedy", "Family"), directors = listOf("Chris Columbus"), votes = 1_350_000),
    Movie(-29, "Oppenheimer", "2023", "en", listOf("Actor: Cillian Murphy", "Actor: Emily Blunt", "Theme: Los Alamos desert project"), listOf("Biography", "Drama"), directors = listOf("Christopher Nolan"), votes = 1_800_000),
    Movie(-30, "Barbie", "2023", "en", listOf("Actor: Margot Robbie", "Actor: Ryan Gosling", "Theme: Plastic utopia"), listOf("Comedy", "Fantasy"), directors = listOf("Greta Gerwig"), votes = 1_650_000),
    Movie(-31, "Dune", "2021", "en", listOf("Actor: Timothee Chalamet", "Actor: Zendaya", "Theme: Desert spice harvest"), listOf("Sci-Fi", "Adventure"), directors = listOf("Denis Villeneuve"), votes = 1_600_000),
    Movie(-32, "Top Gun: Maverick", "2022", "en", listOf("Actor: Tom Cruise", "Actor: Miles Teller", "Theme: Fighter jet training"), listOf("Action", "Drama"), directors = listOf("Joseph Kosinski"), votes = 1_450_000),
    Movie(-33, "Shutter Island", "2010", "en", listOf("Actor: Leonardo DiCaprio", "Actor: Mark Ruffalo", "Theme: Remote storm investigation"), listOf("Mystery", "Thriller"), directors = listOf("Martin Scorsese"), votes = 1_550_000),
    Movie(-34, "Get Out", "2017", "en", listOf("Actor: Daniel Kaluuya", "Actor: Allison Williams", "Theme: Weekend family estate"), listOf("Horror", "Thriller"), directors = listOf("Jordan Peele"), votes = 1_450_000),
    Movie(-35, "Knives Out", "2019", "en", listOf("Actor: Daniel Craig", "Actor: Ana de Armas", "Theme: Mansion inheritance mystery"), listOf("Mystery", "Comedy"), directors = listOf("Rian Johnson"), votes = 1_400_000),
    Movie(-36, "Everything Everywhere All at Once", "2022", "en", listOf("Actor: Michelle Yeoh", "Actor: Ke Huy Quan", "Theme: Laundromat tax audit"), listOf("Sci-Fi", "Action"), directors = listOf("Daniel Kwan", "Daniel Scheinert"), votes = 1_500_000),
    Movie(-37, "Whiplash", "2014", "en", listOf("Actor: Miles Teller", "Actor: J.K. Simmons", "Theme: Jazz conservatory drumming"), listOf("Drama", "Music"), directors = listOf("Damien Chazelle"), votes = 1_350_000),
    Movie(-38, "La La Land", "2016", "en", listOf("Actor: Emma Stone", "Actor: Ryan Gosling", "Theme: Hollywood audition dreams"), listOf("Romance", "Musical"), directors = listOf("Damien Chazelle"), votes = 1_300_000),
    Movie(-39, "Coco", "2017", "en", listOf("Actor: Anthony Gonzalez", "Actor: Gael Garcia Bernal", "Theme: Ancestor guitar legacy"), listOf("Animation", "Family"), directors = listOf("Lee Unkrich"), votes = 1_350_000),
    Movie(-40, "Frozen", "2013", "en", listOf("Actor: Kristen Bell", "Actor: Idina Menzel", "Theme: Eternal royal winter"), listOf("Animation", "Family"), directors = listOf("Chris Buck", "Jennifer Lee"), votes = 1_400_000),
    Movie(-41, "Jaws", "1975", "en", listOf("Actor: Roy Scheider", "Actor: Richard Dreyfuss", "Theme: Summer beach closure"), listOf("Thriller", "Adventure"), directors = listOf("Steven Spielberg"), votes = 1_250_000),
    Movie(-42, "Star Wars", "1977", "en", listOf("Actor: Mark Hamill", "Actor: Harrison Ford", "Theme: Galactic rebellion"), listOf("Sci-Fi", "Adventure"), directors = listOf("George Lucas"), votes = 1_900_000),
    Movie(-43, "The Prestige", "2006", "en", listOf("Actor: Hugh Jackman", "Actor: Christian Bale", "Theme: Rival stage illusionists"), listOf("Mystery", "Drama"), directors = listOf("Christopher Nolan"), votes = 1_550_000),
    Movie(-44, "Mad Max: Fury Road", "2015", "en", listOf("Actor: Tom Hardy", "Actor: Charlize Theron", "Theme: Desert tanker convoy"), listOf("Action", "Sci-Fi"), directors = listOf("George Miller"), votes = 1_400_000),
    Movie(-45, "Dangal", "2016", "hi", listOf("Actor: Aamir Khan", "Actor: Fatima Sana Shaikh", "Theme: Amateur wrestling coaching"), listOf("Biography", "Drama"), directors = listOf("Nitesh Tiwari"), votes = 1_500_000),
    Movie(-46, "PK", "2014", "hi", listOf("Actor: Aamir Khan", "Actor: Anushka Sharma", "Theme: Stranded outsider"), listOf("Comedy", "Sci-Fi"), directors = listOf("Rajkumar Hirani"), votes = 1_350_000),
    Movie(-47, "Lagaan", "2001", "hi", listOf("Actor: Aamir Khan", "Actor: Gracy Singh", "Theme: Village cricket wager"), listOf("Drama", "Sport"), directors = listOf("Ashutosh Gowariker"), votes = 1_250_000),
    Movie(-48, "Zindagi Na Milegi Dobara", "2011", "hi", listOf("Actor: Hrithik Roshan", "Actor: Farhan Akhtar", "Theme: Spain bachelor roadtrip"), listOf("Comedy", "Drama"), directors = listOf("Zoya Akhtar"), votes = 1_200_000),
    Movie(-49, "Andhadhun", "2018", "hi", listOf("Actor: Ayushmann Khurrana", "Actor: Tabu", "Theme: Blind pianist witness"), listOf("Crime", "Thriller"), directors = listOf("Sriram Raghavan"), votes = 1_200_000),
    Movie(-50, "Train to Busan", "2016", "ko", listOf("Actor: Gong Yoo", "Actor: Ma Dong-seok", "Theme: High-speed rail outbreak"), listOf("Horror", "Action"), directors = listOf("Yeon Sang-ho"), votes = 1_400_000),
    Movie(-51, "Your Name", "2016", "ja", listOf("Actor: Ryunosuke Kamiki", "Actor: Mone Kamishiraishi", "Theme: Comet body-swap"), listOf("Animation", "Romance"), directors = listOf("Makoto Shinkai"), votes = 1_350_000)
)
