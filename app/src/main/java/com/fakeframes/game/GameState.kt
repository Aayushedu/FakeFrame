package com.fakeframes.game

import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import kotlin.random.asKotlinRandom

val supportedLanguages = linkedMapOf(
    "all" to "All languages",
    "en" to "English",
    "ml" to "Malayalam",
    "ta" to "Tamil",
    "hi" to "Hindi",
    "te" to "Telugu",
    "kn" to "Kannada",
    "ko" to "Korean",
    "ja" to "Japanese"
)

val wordCategories: List<String> = listOf(
    "Random",
    "Animals",
    "Objects",
    "Jobs",
    "Food",
    "Nature",
    "Places"
)

@Immutable
data class PlayerSlot(
    val id: Int,
    val name: String,
    val colorIndex: Int = (id - 1) % 20,
    val avatarIndex: Int = (id - 1) % 20
)

val wordDeck: List<Movie> = listOf(
    // Food
    "Pizza" to "Food",
    "Chocolate" to "Food",
    "Popcorn" to "Food",
    "Sushi" to "Food",
    "Coconut" to "Food",
    "Pineapple" to "Food",
    "Taco" to "Food",
    "Croissant" to "Food",
    "Pancake" to "Food",
    // Animals
    "Penguin" to "Animals",
    "Giraffe" to "Animals",
    "Elephant" to "Animals",
    "Dolphin" to "Animals",
    "Octopus" to "Animals",
    "Chameleon" to "Animals",
    "Flamingo" to "Animals",
    "Kangaroo" to "Animals",
    // Objects
    "Guitar" to "Objects",
    "Piano" to "Objects",
    "Telescope" to "Objects",
    "Camera" to "Objects",
    "Umbrella" to "Objects",
    "Backpack" to "Objects",
    "Clock" to "Objects",
    "Scissors" to "Objects",
    "Lantern" to "Objects",
    "Compass" to "Objects",
    "Robot" to "Objects",
    "Chessboard" to "Objects",
    // Jobs
    "Doctor" to "Jobs",
    "Chef" to "Jobs",
    "Pilot" to "Jobs",
    "Teacher" to "Jobs",
    "Firefighter" to "Jobs",
    "Astronaut" to "Jobs",
    "Detective" to "Jobs",
    "Architect" to "Jobs",
    // Nature
    "Volcano" to "Nature",
    "Rainbow" to "Nature",
    "Waterfall" to "Nature",
    "Thunder" to "Nature",
    "Camping" to "Nature",
    "Glacier" to "Nature",
    "Monsoon" to "Nature",
    "Canyon" to "Nature",
    // Places
    "Airport" to "Places",
    "Lighthouse" to "Places",
    "Library" to "Places",
    "Castle" to "Places",
    "Subway" to "Places",
    "Museum" to "Places",
    "Rooftop" to "Places",
    "Harbor" to "Places"
).mapIndexed { i, (word, category) ->
    Movie(
        id = -1000 - i,
        title = word,
        year = "",
        language = category,
        clues = listOf(category)
    )
}

fun selectStartingPlayerIndex(
    playerCount: Int,
    impostorIndices: Set<Int>,
    random: kotlin.random.Random = kotlin.random.Random.Default
): Int {
    if (playerCount <= 0) return -1
    val crewIndices = (0 until playerCount).filter { it !in impostorIndices }
    return if (crewIndices.isEmpty()) -1 else crewIndices.random(random)
}

class GameState(
    private val repo: MovieRepository? = null,
    private var playerPrefs: SharedPreferences? = null,
    private var filterPrefs: SharedPreferences? = null,
    private val appContextForPrefs: android.content.Context? = null
) : ViewModel() {

    private var nextPlayerId = 5

    var screen by mutableStateOf("home")
    var topTab by mutableStateOf("home") // "home" | "players"
    var libraryReturnScreen by mutableStateOf("setup")
    var gameMode by mutableStateOf("movie") // "movie" | "word" | "party"

    var wordHint by mutableStateOf(true)
    var wordCategory by mutableStateOf("Random")

    val playerSlots = mutableStateListOf(
        PlayerSlot(1, "Player 1", 0, 0),
        PlayerSlot(2, "Player 2", 1, 1),
        PlayerSlot(3, "Player 3", 2, 2),
        PlayerSlot(4, "Player 4", 3, 3)
    )

    var language by mutableStateOf("all")
    var impostorCount by mutableIntStateOf(1)
    var clueCount by mutableIntStateOf(1)
    var allowCharacters by mutableStateOf(true)
    // 0 = Any year, -1 = Classics (< 1980), 1980..2020 = decade start
    var releaseDecade by mutableIntStateOf(0)

    var movie by mutableStateOf<Movie?>(null)
    var impostors by mutableStateOf(setOf<Int>())
    var startingPlayerIndex by mutableIntStateOf(-1)
    var hints by mutableStateOf(listOf<String>())
    var index by mutableIntStateOf(0)
    var reveal by mutableStateOf(false)
    var votes by mutableStateOf(listOf<Int>())
    var eliminated by mutableStateOf(setOf<Int>())

    var cached by mutableStateOf(listOf<Movie>())
    var recent by mutableStateOf(listOf<Int>())
    var message by mutableStateOf("")
    var scores by mutableStateOf<Map<Int, Int>>(emptyMap())
    var roundsPlayed by mutableIntStateOf(0)
    var lastWinnerIndices by mutableStateOf(setOf<Int>())

    val charadesSession = CharadesSession()
    val foreheadSession = ForeheadSession()
    val forbiddenSession = ForbiddenSession()
    val mostLikelySession = MostLikelySession()
    val categoriesSession = CategoriesSession()
    val stopwatchSession = StopwatchImpostorSession()
    val hotBombSession = HotBombSession()
    val promptImpostorSession = PromptImpostorSession()
    val factFictionSession = FactFictionSession()
    val wrongAnswersSession = WrongAnswersSession()
    val proveItSession = ProveItSession()
    val budgetDraftSession = BudgetDraftSession()
    val winkMurderSession = WinkMurderSession()

    var arcadeDeckLoading by mutableStateOf(false)
    var arcadeDeckItems by mutableStateOf<List<String>>(emptyList())
    var arcadeDeckMessage by mutableStateOf("")
    val charadesDeck = NonRepeatingDeck<String>(emptyList()) { it }
    val foreheadDeck = NonRepeatingDeck<String>(emptyList()) { it }
    val forbiddenDeck = NonRepeatingDeck(forbiddenWordsStarterDeck) { it.id }
    val mostLikelyDeck = NonRepeatingDeck(mostLikelyToStarterDeck) { it }
    val hotBombDeck = NonRepeatingDeck(hotBombStarterDeck) { it.id }
    val promptImpostorAllDeck = NonRepeatingDeck(promptImpostorStarterDeck) { it.id }
    val promptImpostorQuestionsDeck = NonRepeatingDeck(promptImpostorStarterDeck.filter { !it.isNumber }) { it.id }
    val promptImpostorNumbersDeck = NonRepeatingDeck(promptImpostorStarterDeck.filter { it.isNumber }) { it.id }
    val factFictionDeck = NonRepeatingDeck(factFictionStarterDeck) { it.id }
    val wrongAnswersDeck = NonRepeatingDeck(wrongAnswersStarterDeck) { it }
    val proveItDeck = NonRepeatingDeck(proveItStarterDeck) { it }

    // Preserved in-memory session state (optional field retained for test compatibility)
    var token by mutableStateOf("")
    var libraryPage by mutableIntStateOf(1)
    var isSyncing by mutableStateOf(false)
    var cacheLoaded by mutableStateOf(repo == null)
    var cacheError by mutableStateOf(false)
    var bundledDbReady by mutableStateOf(false)
    var bundledTotalCount by mutableIntStateOf(0)
    var availableMatchCount by mutableIntStateOf(0)
    var languageCounts by mutableStateOf<Map<String, Int>>(emptyMap())
    var previewMovies by mutableStateOf<List<Movie>>(demoMovies)
    var isStartingRound by mutableStateOf(false)

    private var statsRefreshJob: Job? = null
    private var prefsModifiedByUser = false
    private var filtersModifiedByUser = false
    private val rng = SecureRandom().asKotlinRandom()

    init {
        recomputeInMemoryStats()
        val hasPrefsOrRepo = playerPrefs != null || filterPrefs != null || appContextForPrefs != null || repo != null
        if (hasPrefsOrRepo) {
            viewModelScope.launch {
                val (loadedPlayers, loadedFilters) = withContext(Dispatchers.IO) {
                    val pPrefs = playerPrefs ?: appContextForPrefs?.getSharedPreferences("players", android.content.Context.MODE_PRIVATE)?.also {
                        playerPrefs = it
                    }
                    val fPrefs = filterPrefs ?: appContextForPrefs?.getSharedPreferences("movie_filters", android.content.Context.MODE_PRIVATE)?.also {
                        filterPrefs = it
                    }
                    val playersList = pPrefs?.getString("players", null)?.let { saved ->
                        runCatching {
                            val a = JSONArray(saved)
                            val loaded = (0 until a.length()).map { i ->
                                val obj = a.getJSONObject(i)
                                PlayerSlot(
                                    id = obj.getInt("id"),
                                    name = obj.getString("name"),
                                    colorIndex = obj.optInt("color", i % 20).coerceIn(0, 19),
                                    avatarIndex = obj.optInt("avatar", i % 20).coerceIn(0, 19)
                                )
                            }
                            if (loaded.size in 2..20 && loaded.map { it.id }.distinct().size == loaded.size) loaded else null
                        }.getOrNull()
                    }
                    val filtersTuple = fPrefs?.let { prefs ->
                        listOf(
                            prefs.getInt("decade", 0),
                            prefs.getString("language", "all") ?: "all",
                            prefs.getBoolean("allow_characters", true),
                            prefs.getInt("clue_count", 1).coerceIn(1, 3)
                        )
                    }
                    playersList to filtersTuple
                }
                if (loadedPlayers != null && !prefsModifiedByUser) {
                    playerSlots.clear()
                    playerSlots.addAll(loadedPlayers)
                    nextPlayerId = (loadedPlayers.maxOfOrNull { it.id } ?: 0) + 1
                }
                if (loadedFilters != null && !filtersModifiedByUser) {
                    releaseDecade = loadedFilters[0] as Int
                    language = loadedFilters[1] as String
                    allowCharacters = loadedFilters[2] as Boolean
                    clueCount = loadedFilters[3] as Int
                }
                recomputeInMemoryStats()

                if (repo != null) {
                    try {
                        bundledDbReady = repo.isBundledDatabaseAvailable()
                    } catch (_: Exception) {
                        bundledDbReady = false
                    }
                    try {
                        cached = repo.load()
                    } catch (_: Exception) {
                        cacheError = true
                        message = "Movie cache could not be read. It has been kept for recovery."
                    } finally {
                        cacheLoaded = true
                    }
                    refreshLibraryStatsNow()
                }
            }
        }
    }

    fun playerNames(): List<String> = playerSlots.map { it.name }

    private fun savePlayers() {
        prefsModifiedByUser = true
        val snapshot = playerSlots.toList()
        val prefs = playerPrefs ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val a = JSONArray()
            snapshot.forEach {
                a.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("name", it.name)
                        .put("color", it.colorIndex)
                        .put("avatar", it.avatarIndex)
                )
            }
            prefs.edit().putString("players", a.toString()).apply()
        }
    }

    fun persistMovieFilters() {
        filtersModifiedByUser = true
        val snapDecade = releaseDecade
        val snapLang = language
        val snapChars = allowCharacters
        val snapClues = clueCount
        filterPrefs?.let { prefs ->
            viewModelScope.launch(Dispatchers.IO) {
                prefs.edit()
                    .putInt("decade", snapDecade)
                    .putString("language", snapLang)
                    .putBoolean("allow_characters", snapChars)
                    .putInt("clue_count", snapClues)
                    .apply()
            }
        }
        recomputeInMemoryStats()
        scheduleLibraryStatsRefresh()
    }

    fun setPlayersForTest(names: List<String>) {
        playerSlots.clear()
        names.forEach { name ->
            val idx = nextPlayerId - 1
            playerSlots.add(PlayerSlot(nextPlayerId++, name, idx % 20, idx % 20))
        }
        impostorCount = impostorCount.coerceIn(1, ((playerSlots.size - 1) / 2).coerceAtLeast(1))
    }

    fun addPlayer() {
        if (playerSlots.size >= 20) return
        val existing = playerSlots.map { it.name.trim().lowercase() }.toSet()
        var candidateNum = playerSlots.size + 1
        while ("player $candidateNum" in existing) {
            candidateNum++
        }
        val slotNum = nextPlayerId++
        playerSlots.add(PlayerSlot(slotNum, "Player $candidateNum", (slotNum - 1) % 20, (slotNum - 1) % 20))
        savePlayers()
    }

    fun removePlayerAt(i: Int, minPlayers: Int = 2): PlayerSlot? {
        if (playerSlots.size <= minPlayers || i !in playerSlots.indices) return null
        val removed = playerSlots.removeAt(i)
        savePlayers()
        impostorCount = impostorCount.coerceIn(1, ((playerSlots.size - 1) / 2).coerceAtLeast(1))
        return removed
    }

    fun restorePlayerAt(i: Int, slot: PlayerSlot) {
        if (playerSlots.size >= 20) return
        val targetIdx = i.coerceIn(0, playerSlots.size)
        if (playerSlots.any { it.id == slot.id }) return
        playerSlots.add(targetIdx, slot)
        savePlayers()
    }

    fun updatePlayer(i: Int, name: String) {
        if (i !in playerSlots.indices) return
        playerSlots[i] = playerSlots[i].copy(name = name)
        savePlayers()
    }

    fun cyclePlayerColor(i: Int) {
        if (i in playerSlots.indices) {
            playerSlots[i] = playerSlots[i].copy(
                colorIndex = (playerSlots[i].colorIndex + 1) % 20,
                avatarIndex = (playerSlots[i].avatarIndex + 1) % 20
            )
            savePlayers()
        }
    }

    fun setPlayerColor(i: Int, colorIndex: Int) {
        if (i in playerSlots.indices) {
            playerSlots[i] = playerSlots[i].copy(colorIndex = colorIndex.mod(20))
            savePlayers()
        }
    }

    fun hasValidPlayers(minPlayers: Int = 2): Boolean {
        if (playerSlots.size < minPlayers) return false
        val trimmed = playerSlots.map { it.name.trim() }
        return trimmed.all { it.isNotEmpty() } &&
            trimmed.map { it.lowercase() }.distinct().size == trimmed.size
    }

    fun selectLanguage(code: String) {
        language = code
        if (!isSyncing) libraryPage = 1
        message = ""
        persistMovieFilters()
    }

    fun selectDecade(decade: Int) {
        releaseDecade = if (decade != 0 && releaseDecade == decade) 0 else decade
        message = ""
        persistMovieFilters()
    }

    fun navigateTo(target: String) {
        reveal = false
        charadesSession.timer.pause(fromLifecycle = false)
        foreheadSession.timer.pause(fromLifecycle = false)
        forbiddenSession.timer.pause(fromLifecycle = false)
        categoriesSession.timer.pause(fromLifecycle = false)
        hotBombSession.pause(fromLifecycle = false)
        wrongAnswersSession.timer.pause(fromLifecycle = false)
        proveItSession.timer.pause(fromLifecycle = false)
        if (screen == "charades" && target != "charades") charadesSession.resetToSetup()
        if (screen == "forehead" && target != "forehead") foreheadSession.resetToSetup()
        if (screen == "forbidden" && target != "forbidden") forbiddenSession.resetToSetup()
        if (screen == "categories" && target != "categories") categoriesSession.resetToSetup()
        if (screen == "stopwatch" && target != "stopwatch") stopwatchSession.resetToSetup()
        if (screen == "hot_bomb" && target != "hot_bomb") hotBombSession.resetToSetup()
        if (screen == "prompt_impostor" && target != "prompt_impostor") promptImpostorSession.resetToSetup()
        if (screen == "fact_fiction" && target != "fact_fiction") factFictionSession.resetToSetup()
        if (screen == "wrong_answers" && target != "wrong_answers") wrongAnswersSession.resetToSetup()
        if (screen == "prove_it" && target != "prove_it") proveItSession.resetToBidding()
        if (screen == "budget_draft" && target != "budget_draft") budgetDraftSession.resetToSetup()
        if (screen == "wink_murder" && target != "wink_murder") winkMurderSession.resetToSetup()
        if (target in setOf("home", "players", "settings", "setup")) {
            startingPlayerIndex = -1
        }
        message = ""
        screen = target
        when (target) {
            "home" -> topTab = "home"
            "players" -> topTab = "players"
        }
    }

    fun openLibraryFrom(origin: String) {
        libraryReturnScreen = origin
        navigateTo("library")
    }

    fun combinedLibrary(): List<Movie> =
        cached + demoMovies.filter { d ->
            cached.none { it.title.equals(d.title, ignoreCase = true) && it.year == d.year }
        }

    fun eligibleClues(movie: Movie): List<String> = impostorCluesFor(movie)

    fun availableMovies(lang: String = language, minClues: Int = 2): List<Movie> =
        combinedLibrary().filter { m ->
            matchesMovieFilters(m, lang, releaseDecade) && eligibleClues(m).size >= minClues.coerceAtLeast(2)
        }

    fun totalKnownLibraryCount(): Int = combinedLibrary().size + bundledTotalCount

    private fun recomputeInMemoryStats() {
        val counts = supportedLanguages.keys.associateWith { code -> availableMovies(lang = code).size }
        languageCounts = counts
        availableMatchCount = counts[language] ?: 0
        if (!bundledDbReady) {
            previewMovies = availableMovies().ifEmpty { combinedLibrary() }.take(20)
        }
    }

    private fun scheduleLibraryStatsRefresh() {
        if (repo == null) {
            recomputeInMemoryStats()
            return
        }
        statsRefreshJob?.cancel()
        statsRefreshJob = viewModelScope.launch {
            refreshLibraryStatsNow()
        }
    }

    private suspend fun refreshLibraryStatsNow() {
        val repository = repo
        val allInMemory = combinedLibrary()
        val inMemByLang = supportedLanguages.keys.associateWith { code -> availableMovies(lang = code).size }
        val inMemMatching = availableMovies()
        if (repository == null || !bundledDbReady) {
            languageCounts = inMemByLang
            availableMatchCount = inMemByLang[language] ?: 0
            previewMovies = inMemMatching.ifEmpty { allInMemory }.take(20)
            return
        }
        val bundledDistinct = repository.bundledTotalCount(allInMemory)
        val bundledByLang = repository.bundledCountsByLanguage(
            languages = supportedLanguages.keys,
            releaseDecade = releaseDecade,
            allowCharacters = false,
            minClues = 1,
            inMemoryMovies = allInMemory
        )
        val mergedCounts = supportedLanguages.keys.associateWith { code ->
            (inMemByLang[code] ?: 0) + (bundledByLang[code] ?: 0)
        }
        val needBundledPreview = (20 - inMemMatching.size).coerceAtLeast(1)
        val bundledPreview = repository.previewBundled(
            language = language,
            releaseDecade = releaseDecade,
            allowCharacters = false,
            minClues = 1,
            inMemoryMovies = allInMemory,
            limit = needBundledPreview
        )
        bundledTotalCount = bundledDistinct
        languageCounts = mergedCounts
        availableMatchCount = mergedCounts[language] ?: 0
        previewMovies = (inMemMatching + bundledPreview).take(20)
    }

    private fun buildHintsForMovie(selected: Movie): List<String> = if (gameMode == "word") {
        if (wordHint) selected.clues else emptyList()
    } else {
        impostorCluesFor(selected)
    }

    private fun launchReadyRound(selected: Movie, poolSize: Int) {
        recent = (recent + selected.id).takeLast((poolSize - 1).coerceIn(0, 30))
        movie = selected
        hints = buildHintsForMovie(selected)
        impostors = playerSlots.indices.shuffled(rng).take(impostorCount).toSet()
        startingPlayerIndex = selectStartingPlayerIndex(playerSlots.size, impostors, rng)
        index = 0
        reveal = false
        votes = emptyList()
        eliminated = emptySet()
        lastWinnerIndices = emptySet()
        message = ""
        isStartingRound = false
        screen = "reveal"
    }

    fun isActiveRound(): Boolean = screen in setOf("reveal", "discussion", "vote") ||
        (screen == "charades" && charadesSession.phase in setOf(CharadesPhase.HANDOFF, CharadesPhase.PLAYING)) ||
        (screen == "forehead" && foreheadSession.phase in setOf(ForeheadPhase.HOLD_READY, ForeheadPhase.PLAYING)) ||
        (screen == "forbidden" && forbiddenSession.phase in setOf(ForbiddenPhase.HANDOFF, ForbiddenPhase.PLAYING)) ||
        (screen == "likely" && mostLikelySession.phase == MostLikelyPhase.VOTE_HANDOFF) ||
        (screen == "categories" && categoriesSession.phase == CategoriesPhase.PLAYING) ||
        (screen == "stopwatch" && stopwatchSession.phase in setOf(StopwatchPhase.PLAY, StopwatchPhase.DISCUSSION, StopwatchPhase.VOTE)) ||
        (screen == "hot_bomb" && hotBombSession.phase == HotBombPhase.ACTIVE) ||
        (screen == "prompt_impostor" && promptImpostorSession.phase in setOf(PromptImpostorPhase.PASS_ANSWER, PromptImpostorPhase.DISCUSSION, PromptImpostorPhase.VOTE)) ||
        (screen == "fact_fiction" && factFictionSession.phase in setOf(FactFictionPhase.REVEAL, FactFictionPhase.DISCUSSION, FactFictionPhase.VOTE)) ||
        (screen == "wrong_answers" && wrongAnswersSession.phase == WrongAnswersPhase.PLAYING) ||
        (screen == "prove_it" && proveItSession.phase == ProveItPhase.PROVING) ||
        (screen == "budget_draft" && budgetDraftSession.phase in setOf(BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.HANDOFF_B, BudgetDraftPhase.DRAFT_B)) ||
        (screen == "wink_murder" && winkMurderSession.phase in setOf(WinkMurderPhase.DEAL, WinkMurderPhase.LIVE_ROOM))

    fun refreshArcadeDeck(
        deckType: ForeheadDeckType,
        languageFilter: String,
        decadeFilter: Int,
        forCharades: Boolean
    ) {
        val repository = repo
        val allInMemory = combinedLibrary()
        if (repository == null) {
            val loaded = extractInMemoryDeckPrompts(allInMemory, deckType, languageFilter, decadeFilter)
            applyLoadedArcadeDeck(loaded, forCharades)
            return
        }
        arcadeDeckLoading = true
        arcadeDeckMessage = ""
        viewModelScope.launch {
            try {
                val loaded = repository.loadDeckPrompts(deckType, languageFilter, decadeFilter, allInMemory)
                applyLoadedArcadeDeck(loaded, forCharades)
            } catch (e: Exception) {
                arcadeDeckLoading = false
                arcadeDeckItems = emptyList()
                arcadeDeckMessage = e.message?.takeIf { it.isNotBlank() } ?: "Could not load offline movie deck."
            }
        }
    }

    private fun applyLoadedArcadeDeck(loaded: List<String>, forCharades: Boolean) {
        arcadeDeckLoading = false
        arcadeDeckItems = loaded
        if (forCharades) {
            charadesDeck.reset(loaded)
        } else {
            foreheadDeck.reset(loaded)
        }
        arcadeDeckMessage = if (loaded.isEmpty()) {
            "No prompts match these filters. Try 'Any year', another language, or another deck."
        } else {
            ""
        }
    }

    fun awardPoints(playerIds: Collection<Int>, points: Int = 1) {
        if (playerIds.isEmpty() || points <= 0) return
        val unique = playerIds.distinct()
        scores = scores.toMutableMap().also { totals ->
            unique.forEach { id -> totals[id] = (totals[id] ?: 0) + points }
        }
        lastWinnerIndices = playerSlots.indices.filter { playerSlots[it].id in unique }.toSet()
    }

    fun awardIndices(indices: Collection<Int>, points: Int = 1) {
        val ids = indices.mapNotNull { playerSlots.getOrNull(it)?.id }
        awardPoints(ids, points)
    }

    fun start() {
        if (isStartingRound) return
        if (!hasValidPlayers(minPlayers = 3)) {
            message = if (playerSlots.size < 3) {
                "Add at least 3 unique players for Impostor mode."
            } else {
                "Player names must be non-empty and unique."
            }
            return
        }
        for (i in playerSlots.indices) {
            val trimmed = playerSlots[i].name.trim()
            if (playerSlots[i].name != trimmed) {
                playerSlots[i] = playerSlots[i].copy(name = trimmed)
            }
        }
        savePlayers()
        val maxImpostors = ((playerSlots.size - 1) / 2).coerceAtLeast(1)
        impostorCount = impostorCount.coerceIn(1, maxImpostors)

        if (gameMode == "word") {
            val pool = wordDeck.filter { wordCategory == "Random" || it.language == wordCategory }
            val fresh = pool.filter { it.id !in recent }
            val selected = (fresh.ifEmpty { pool }).random(rng)
            launchReadyRound(selected, pool.size)
            return
        }

        val repository = repo
        if (repository == null || !bundledDbReady) {
            val pool = availableMovies()
            if (pool.isEmpty()) {
                message = "No movies for these filters. Sync more films or change filters."
                return
            }
            val fresh = pool.filter { it.id !in recent }
            val selected = (fresh.ifEmpty { pool }).random(rng)
            launchReadyRound(selected, pool.size)
            return
        }

        isStartingRound = true
        message = ""
        val snapshotLang = language
        val snapshotDecade = releaseDecade
        val snapshotInMemoryAll = combinedLibrary()
        val snapshotInMemoryPool = availableMovies()
        val snapshotRecent = recent.toSet()

        viewModelScope.launch {
            try {
                var effectiveRecent = snapshotRecent
                var activeInMemory = snapshotInMemoryPool.filter { it.id !in effectiveRecent }
                var bundledEligible = repository.bundledPlayableCountForPick(
                    language = snapshotLang,
                    releaseDecade = snapshotDecade,
                    allowCharacters = false,
                    minClues = 1,
                    inMemoryMovies = snapshotInMemoryAll,
                    recentIds = effectiveRecent
                )
                if (activeInMemory.isEmpty() && bundledEligible == 0) {
                    effectiveRecent = emptySet()
                    activeInMemory = snapshotInMemoryPool
                    bundledEligible = repository.bundledPlayableCountForPick(
                        language = snapshotLang,
                        releaseDecade = snapshotDecade,
                        allowCharacters = false,
                        minClues = 1,
                        inMemoryMovies = snapshotInMemoryAll,
                        recentIds = emptySet()
                    )
                }
                val totalEligible = activeInMemory.size + bundledEligible
                if (totalEligible <= 0) {
                    isStartingRound = false
                    message = "No movies for these filters. Sync more films or change filters."
                    return@launch
                }
                val choice = rng.nextInt(totalEligible)
                val selected = if (choice < activeInMemory.size) {
                    activeInMemory[choice]
                } else {
                    repository.pickBundledAtOffset(
                        language = snapshotLang,
                        releaseDecade = snapshotDecade,
                        allowCharacters = false,
                        minClues = 1,
                        inMemoryMovies = snapshotInMemoryAll,
                        recentIds = effectiveRecent,
                        offset = choice - activeInMemory.size
                    )
                }
                if (selected == null) {
                    isStartingRound = false
                    message = "No movies for these filters. Sync more films or change filters."
                    return@launch
                }
                val totalPoolSize = languageCounts[snapshotLang] ?: totalEligible
                launchReadyRound(selected, maxOf(totalEligible, totalPoolSize))
            } catch (e: Exception) {
                isStartingRound = false
                message = e.message?.takeIf { it.isNotBlank() } ?: "Could not load offline movie pool."
            }
        }
    }

    fun next() {
        if (screen != "reveal" || playerSlots.isEmpty()) return
        reveal = false
        index++
        if (index >= playerSlots.size) {
            index = 0
            screen = "discussion"
        }
    }

    fun beginVoting() {
        if (playerSlots.isEmpty()) return
        index = 0
        reveal = false
        votes = emptyList()
        eliminated = emptySet()
        message = ""
        screen = "vote"
    }

    fun vote(target: Int) {
        if (screen != "vote" || index !in playerSlots.indices || target !in playerSlots.indices || target == index) {
            return
        }
        votes = votes + target
        index++
        reveal = false
        if (index >= playerSlots.size) {
            val counts = votes.groupingBy { it }.eachCount()
            val ranked = playerSlots.indices.sortedByDescending { counts[it] ?: 0 }
            val cutoffIndex = (impostorCount - 1).coerceIn(0, ranked.lastIndex)
            val cutoff = counts[ranked[cutoffIndex]] ?: 0
            eliminated = ranked.filter { (counts[it] ?: 0) >= cutoff }.toSet()
            if (eliminated.size == impostorCount) {
                val crewWin = eliminated == impostors
                val winners = playerSlots.indices.filter { (it in impostors) != crewWin }.toSet()
                lastWinnerIndices = winners
                scores = scores.toMutableMap().also { totals ->
                    winners.forEach { i ->
                        val id = playerSlots[i].id
                        totals[id] = (totals[id] ?: 0) + 1
                    }
                }
            } else {
                lastWinnerIndices = emptySet()
            }
            roundsPlayed++
            screen = "result"
        }
    }

    fun voteCounts(): Map<Int, Int> = votes.groupingBy { it }.eachCount()

    fun isTie(): Boolean = eliminated.size != impostorCount

    fun resetScores() {
        scores = emptyMap()
        roundsPlayed = 0
        lastWinnerIndices = emptySet()
    }

    fun syncMovies() {
        val repository = repo ?: return
        if (isSyncing || !cacheLoaded || cacheError) return
        isSyncing = true
        message = ""
        viewModelScope.launch {
            try {
                val oldSize = cached.size
                val updated = repository.syncWikidata(language, libraryPage, cached)
                cached = updated
                refreshLibraryStatsNow()
                val added = updated.size - oldSize
                message = if (added > 0) {
                    "Added $added movie(s) from Wikidata. ${updated.size} cached."
                } else {
                    "Checked page $libraryPage (${updated.size} cached offline)."
                }
                libraryPage = (libraryPage + 1).coerceAtMost(500)
            } catch (e: Exception) {
                message = e.message?.takeIf { it.isNotBlank() } ?: "Wikidata download failed."
            } finally {
                isSyncing = false
            }
        }
    }

    fun refreshCachedMovies() {
        val repository = repo ?: return
        if (isSyncing || !cacheLoaded || cacheError || cached.isEmpty()) return
        isSyncing = true
        message = ""
        viewModelScope.launch {
            try {
                val (updated, changed) = repository.refreshCached(cached)
                cached = updated
                refreshLibraryStatsNow()
                message = if (changed > 0) {
                    "Updated $changed cached movie(s) with fresh Wikidata info."
                } else {
                    "All ${updated.size} cached movie(s) are up to date."
                }
            } catch (e: Exception) {
                message = e.message?.takeIf { it.isNotBlank() } ?: "Refresh failed. Existing cache preserved."
            } finally {
                isSyncing = false
            }
        }
    }

    fun clearDownloadedMovies() {
        val repository = repo ?: return
        if (isSyncing || !cacheLoaded) return
        viewModelScope.launch {
            repository.clearCache()
            cached = emptyList()
            cacheError = false
            refreshLibraryStatsNow()
            message = if (bundledDbReady) {
                "Cleared downloaded cache. Starter and offline Malayalam DB remain available."
            } else {
                "Cleared downloaded cache. Starter library remains available."
            }
        }
    }

    override fun onCleared() {
        repo?.close()
        super.onCleared()
    }

    companion object {
        fun factory(repo: MovieRepository, context: android.content.Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = GameState(
                    repo = repo,
                    appContextForPrefs = context.applicationContext
                ) as T
            }
    }
}
