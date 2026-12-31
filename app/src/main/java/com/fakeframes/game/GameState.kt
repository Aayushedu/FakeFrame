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
import com.fakeframes.game.games.BluffAndPickSession
import com.fakeframes.game.games.BluffPickPhase
import com.fakeframes.game.games.CardDeckPhase
import com.fakeframes.game.games.CardDeckSession
import com.fakeframes.game.games.DialAndGridSession
import com.fakeframes.game.games.DialGridPhase
import com.fakeframes.game.games.HiddenRolePhase
import com.fakeframes.game.games.HiddenRoleSession
import com.fakeframes.game.games.IntruderGamesSession
import com.fakeframes.game.games.IntruderPhase
import com.fakeframes.game.games.PartyHubState
import com.fakeframes.game.games.QuickFirePhase
import com.fakeframes.game.games.QuickFireSession
import com.fakeframes.game.games.ReverseVoiceStage
import com.fakeframes.game.games.SpecialGamesSession
import com.fakeframes.game.games.TeamAndCodewordSession
import com.fakeframes.game.games.TeamEnginePhase
import com.fakeframes.game.games.VotingGamePhase
import com.fakeframes.game.games.VotingGamesSession
import androidx.core.content.edit
import com.fakeframes.game.lan.LanPhase
import com.fakeframes.game.lan.LanSessionController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import kotlin.math.pow
import kotlin.random.Random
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

fun pickPopularRankedIndex(
    poolSize: Int,
    popularityTier: String,
    rng: Random = Random.Default
): Int {
    if (poolSize <= 1) return 0
    return when (popularityTier) {
        "popular" -> {
            val window = maxOf(1, minOf(poolSize, maxOf(28, (poolSize * 22) / 100)))
            val u = rng.nextDouble()
            (u * u * window).toInt().coerceIn(0, window - 1)
        }
        "balanced" -> {
            val window = maxOf(1, minOf(poolSize, maxOf(45, (poolSize * 58) / 100)))
            val u = rng.nextDouble()
            (u.pow(1.4) * window).toInt().coerceIn(0, window - 1)
        }
        else -> rng.nextInt(poolSize)
    }
}

fun pickPopularInMemoryMovie(
    pool: List<Movie>,
    langFilter: String,
    popularityTier: String,
    rng: Random = Random.Default
): Movie {
    val ranked = pool.sortedByDescending { it.votes }
    if (ranked.size <= 1 || popularityTier == "all") {
        return ranked[rng.nextInt(ranked.size)]
    }
    if (langFilter == "all") {
        val byLang = ranked.groupBy { it.language.ifBlank { "other" } }
        if (byLang.size > 1) {
            val pickedLang = byLang.keys.elementAt(rng.nextInt(byLang.size))
            val bucket = byLang[pickedLang] ?: ranked
            return bucket[pickPopularRankedIndex(bucket.size, popularityTier, rng)]
        }
    }
    return ranked[pickPopularRankedIndex(ranked.size, popularityTier, rng)]
}

class GameState(
    private val repo: MovieRepository? = null,
    private var playerPrefs: SharedPreferences? = null,
    private var filterPrefs: SharedPreferences? = null,
    private val appContextForPrefs: android.content.Context? = null,
    private var profilePrefs: SharedPreferences? = null
) : ViewModel() {

    private var nextPlayerId = 5

    var screen by mutableStateOf("home")
    var topTab by mutableStateOf("home") // "home" | "players"
    var homePlayMode by mutableStateOf("local") // "local" | "lan"
    var homeShowsWhatsNew by mutableStateOf(false)
    var feedbackInitialKind by mutableStateOf(FeedbackKind.FEATURE)
    var feedbackPrefillTitle by mutableStateOf("")
    var lastTrackedScreen by mutableStateOf("home")
    var libraryReturnScreen by mutableStateOf("setup")
    var gameMode by mutableStateOf("movie") // "movie" | "word" | "party"

    var localProfile by mutableStateOf(parseProfileJson(null))
    var profileReturnScreen by mutableStateOf("settings")
    var profileOnboardingNext by mutableStateOf<String?>(null)
    var profileIsOnboarding by mutableStateOf(false)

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
    // "popular" (Popular Hits default) | "balanced" | "all" (Full Library)
    var popularityTier by mutableStateOf("popular")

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
    val twoTruthsSession = TwoTruthsSession()
    val factFictionSession = FactFictionSession()
    val wrongAnswersSession = WrongAnswersSession()
    val dontSaySameSession = DontSaySameSession()
    val proveItSession = ProveItSession()
    val secretScaleSession = SecretScaleSession()
    val gameNightSession = GameNightSession()
    val budgetDraftSession = BudgetDraftSession()
    val winkMurderSession = WinkMurderSession()
    val hubState = PartyHubState(
        prefs = appContextForPrefs?.getSharedPreferences("game_hub_prefs", android.content.Context.MODE_PRIVATE),
        initialPlayers = 4
    )
    val cardDeckSession = CardDeckSession()
    val votingGamesSession = VotingGamesSession()
    val quickFireSession = QuickFireSession()
    val intruderGamesSession = IntruderGamesSession()
    val bluffPickSession = BluffAndPickSession()
    val dialGridSession = DialAndGridSession()
    val hiddenRoleSession = HiddenRoleSession()
    val teamCodewordSession = TeamAndCodewordSession()
    val specialGamesSession = SpecialGamesSession()
    val lanSession by lazy {
        LanSessionController(
            scope = viewModelScope,
            appContext = appContextForPrefs,
            repo = repo,
            profileProvider = { localProfile },
            combinedLibraryProvider = { combinedLibrary() },
            bundledReadyProvider = { bundledDbReady }
        )
    }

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
    private val promptFilterCache = mutableMapOf<Pair<String, String>, NonRepeatingDeck<PromptPair>>()
    fun promptImpostorDeckFor(mode: String = promptImpostorSession.modeFilter, category: String = promptImpostorSession.categoryFilter): NonRepeatingDeck<PromptPair> {
        if (category == "All") {
            return when (mode) {
                "questions" -> promptImpostorQuestionsDeck
                "numbers" -> promptImpostorNumbersDeck
                else -> promptImpostorAllDeck
            }
        }
        return promptFilterCache.getOrPut(mode to category) {
            val filtered = promptImpostorStarterDeck.filter { pair ->
                val okMode = when (mode) {
                    "questions" -> !pair.isNumber
                    "numbers" -> pair.isNumber
                    else -> true
                }
                val okCat = pair.category == category
                okMode && okCat
            }.ifEmpty { promptImpostorStarterDeck.filter { mode == "all" || (mode == "questions" && !it.isNumber) || (mode == "numbers" && it.isNumber) } }
            NonRepeatingDeck(filtered) { it.id }
        }
    }
    val factFictionDeck = NonRepeatingDeck(factFictionStarterDeck) { it.id }
    val wrongAnswersDeck = NonRepeatingDeck(wrongAnswersStarterDeck) { it }
    private val wrongAnswersEasyDeck = NonRepeatingDeck(wrongAnswersItemsDeck.filter { it.difficulty == "easy" }.map { it.prompt }) { it }
    private val wrongAnswersCinemaDeck = NonRepeatingDeck(wrongAnswersItemsDeck.filter { it.difficulty == "cinema" }.map { it.prompt }) { it }
    val dontSaySameAllDeck = NonRepeatingDeck(dontSaySameStarterDeck) { it.id }
    private val dontSaySameGeneralDeck = NonRepeatingDeck(dontSaySameStarterDeck.filter { it.group == "General" }) { it.id }
    private val dontSaySameMoviesDeck = NonRepeatingDeck(dontSaySameStarterDeck.filter { it.group == "Movies" }) { it.id }
    private val dontSaySameMalayalamDeck = NonRepeatingDeck(dontSaySameStarterDeck.filter { it.group == "Malayalam Cinema" }) { it.id }
    private val hotBombFoodDeck = NonRepeatingDeck(hotBombStarterDeck.filter { it.group == "Food" }) { it.id }
    private val hotBombCinemaDeck = NonRepeatingDeck(hotBombStarterDeck.filter { it.group == "Cinema" }) { it.id }
    private val hotBombEverydayDeck = NonRepeatingDeck(hotBombStarterDeck.filter { it.group == "Everyday" }) { it.id }
    val proveItDeck = NonRepeatingDeck(proveItStarterDeck) { it }
    private val proveItMoviesDeck = NonRepeatingDeck(proveItItemsDeck.filter { it.group == "Movies" }.map { it.prompt }) { it }
    private val proveItGeneralDeck = NonRepeatingDeck(proveItItemsDeck.filter { it.group == "General" }.map { it.prompt }) { it }
    val secretScaleAllDeck = NonRepeatingDeck(secretScaleStarterDeck) { it.id }
    private val secretScaleGeneralDeck = NonRepeatingDeck(secretScaleStarterDeck.filter { it.group == "General" }) { it.id }
    private val secretScaleMoviesDeck = NonRepeatingDeck(secretScaleStarterDeck.filter { it.group == "Movies" }) { it.id }

    fun proveItDeckFor(filter: String = proveItSession.categoryFilter): NonRepeatingDeck<String> = when (filter) {
        "Movies" -> proveItMoviesDeck
        "General" -> proveItGeneralDeck
        else -> proveItDeck
    }

    fun secretScaleDeckFor(group: String = secretScaleSession.categoryGroup): NonRepeatingDeck<SecretScalePair> = when (group) {
        "General" -> secretScaleGeneralDeck
        "Movies" -> secretScaleMoviesDeck
        else -> secretScaleAllDeck
    }

    fun hotBombDeckFor(filter: String): NonRepeatingDeck<HotBombPrompt> = when (filter) {
        "Food" -> hotBombFoodDeck
        "Cinema" -> hotBombCinemaDeck
        "Everyday" -> hotBombEverydayDeck
        else -> hotBombDeck
    }

    fun wrongAnswersDeckFor(diff: String): NonRepeatingDeck<String> = when (diff) {
        "easy" -> wrongAnswersEasyDeck
        "cinema" -> wrongAnswersCinemaDeck
        else -> wrongAnswersDeck
    }

    private val forbiddenFilterCache = mutableMapOf<Pair<String, String>, NonRepeatingDeck<ForbiddenCard>>()
    fun forbiddenDeckFor(deckFilter: String = forbiddenSession.deckFilter, diffFilter: String = forbiddenSession.difficultyFilter): NonRepeatingDeck<ForbiddenCard> {
        if (deckFilter == "all" && diffFilter == "all") return forbiddenDeck
        return forbiddenFilterCache.getOrPut(deckFilter to diffFilter) {
            val filtered = forbiddenWordsStarterDeck.filter { card ->
                val okDeck = when (deckFilter) {
                    "cinema" -> card.category == "Cinema"
                    "general" -> card.category != "Cinema"
                    else -> true
                }
                val okDiff = diffFilter == "all" || card.difficulty == diffFilter
                okDeck && okDiff
            }.ifEmpty { forbiddenWordsStarterDeck }
            NonRepeatingDeck(filtered) { it.id }
        }
    }

    fun dontSaySameDeckFor(group: String): NonRepeatingDeck<DontSaySamePrompt> = when (group) {
        "General" -> dontSaySameGeneralDeck
        "Movies" -> dontSaySameMoviesDeck
        "Malayalam Cinema" -> dontSaySameMalayalamDeck
        else -> dontSaySameAllDeck
    }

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
    private var profileModifiedByUser = false
    internal var partyPrefs: SharedPreferences? = null
    private val rng = SecureRandom().asKotlinRandom()
    private val localImpostorSelector = FairImpostorSelector(
        prefs = appContextForPrefs?.getSharedPreferences("fair_impostor_history", android.content.Context.MODE_PRIVATE),
        prefsKey = "local_impostor_history_v1",
        rng = rng
    )

    init {
        recomputeInMemoryStats()
        val hasPrefsOrRepo = playerPrefs != null || filterPrefs != null || profilePrefs != null || appContextForPrefs != null || repo != null
        if (hasPrefsOrRepo) {
            viewModelScope.launch {
                val (loadedPlayers, loadedFilters, loadedProfile) = withContext(Dispatchers.IO) {
                    val pPrefs = playerPrefs ?: appContextForPrefs?.getSharedPreferences("players", android.content.Context.MODE_PRIVATE)?.also {
                        playerPrefs = it
                    }
                    val fPrefs = filterPrefs ?: appContextForPrefs?.getSharedPreferences("movie_filters", android.content.Context.MODE_PRIVATE)?.also {
                        filterPrefs = it
                    }
                    val profPrefs = profilePrefs ?: appContextForPrefs?.getSharedPreferences(ProfileStore.PREFS_NAME, android.content.Context.MODE_PRIVATE)?.also {
                        profilePrefs = it
                    }
                    if (partyPrefs == null) {
                        partyPrefs = appContextForPrefs?.getSharedPreferences("party_game_prefs", android.content.Context.MODE_PRIVATE)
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
                            prefs.getInt("clue_count", 1).coerceIn(1, 3),
                            prefs.getString("popularity_tier", "popular") ?: "popular"
                        )
                    }
                    val loadedProf = profPrefs?.let { ProfileStore(it).load() }
                    Triple(playersList, filtersTuple, loadedProf)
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
                    popularityTier = loadedFilters[4] as String
                }
                if (loadedProfile != null && !profileModifiedByUser) {
                    localProfile = loadedProfile
                }
                loadSavedPartySettings()
                restoreActiveSessionIfFresh()
                recomputeInMemoryStats()

                if (repo != null) {
                    try {
                        bundledDbReady = repo.isBundledDatabaseAvailable()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        bundledDbReady = false
                    }
                    try {
                        cached = repo.load()
                    } catch (ce: CancellationException) {
                        throw ce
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

    fun openProfileEditor(
        returnTo: String = "settings",
        onboarding: Boolean = false,
        continueToAfterSave: String? = null
    ) {
        profileReturnScreen = returnTo
        profileIsOnboarding = onboarding
        profileOnboardingNext = continueToAfterSave
        navigateTo("profile")
    }

    fun saveLocalProfile(
        displayName: String,
        avatarIndex: Int,
        colorIndex: Int,
        frame: ProfileFrame
    ) {
        profileModifiedByUser = true
        val updated = localProfile.copy(
            displayName = sanitizeProfileName(displayName),
            avatarIndex = avatarIndex.mod(20),
            colorIndex = colorIndex.mod(20),
            frame = frame,
            configured = true
        )
        localProfile = updated
        val prefs = profilePrefs
        if (prefs != null) {
            viewModelScope.launch(Dispatchers.IO) {
                ProfileStore(prefs).save(updated)
            }
        }
        val dest = profileOnboardingNext ?: profileReturnScreen
        profileOnboardingNext = null
        profileIsOnboarding = false
        navigateTo(dest)
    }

    fun skipProfileOnboarding() {
        profileModifiedByUser = true
        val skipped = localProfile.copy(configured = true)
        localProfile = skipped
        val prefs = profilePrefs
        if (prefs != null) {
            viewModelScope.launch(Dispatchers.IO) {
                ProfileStore(prefs).save(skipped)
            }
        }
        val dest = profileOnboardingNext ?: profileReturnScreen
        profileOnboardingNext = null
        profileIsOnboarding = false
        navigateTo(dest)
    }

    fun resetLocalProfile() {
        profileModifiedByUser = true
        val fresh = ProfileStore(profilePrefs).reset()
        localProfile = fresh
    }

    fun isLocalProfileInSquad(): Boolean {
        if (!localProfile.configured) return false
        val target = localProfile.displayName.trim()
        if (target.isEmpty()) return false
        return playerSlots.any { it.name.trim().equals(target, ignoreCase = true) }
    }

    fun addLocalProfileToSquad() {
        val targetName = sanitizeProfileName(localProfile.displayName)
        if (playerSlots.any { it.name.trim().equals(targetName, ignoreCase = true) }) return
        val first = playerSlots.firstOrNull()
        if (first != null && first.name.trim() == "Player 1") {
            playerSlots[0] = first.copy(
                name = targetName,
                colorIndex = localProfile.colorIndex.mod(20),
                avatarIndex = localProfile.avatarIndex.mod(20)
            )
            savePlayers()
        } else if (playerSlots.size < 20) {
            playerSlots.add(
                PlayerSlot(
                    id = nextPlayerId++,
                    name = targetName,
                    colorIndex = localProfile.colorIndex.mod(20),
                    avatarIndex = localProfile.avatarIndex.mod(20)
                )
            )
            savePlayers()
        }
    }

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
            prefs.edit { putString("players", a.toString()) }
        }
    }

    fun persistMovieFilters() {
        filtersModifiedByUser = true
        val snapDecade = releaseDecade
        val snapLang = language
        val snapChars = allowCharacters
        val snapClues = clueCount
        val snapPopularity = popularityTier
        filterPrefs?.let { prefs ->
            viewModelScope.launch(Dispatchers.IO) {
                prefs.edit {
                    putInt("decade", snapDecade)
                    putString("language", snapLang)
                    putBoolean("allow_characters", snapChars)
                    putInt("clue_count", snapClues)
                    putString("popularity_tier", snapPopularity)
                }
            }
        }
        recomputeInMemoryStats()
        scheduleLibraryStatsRefresh()
    }

    internal fun loadSavedPartySettings() {
        val prefs = partyPrefs ?: return
        charadesSession.durationSeconds = prefs.getInt("charades_dur", 60).coerceIn(20, 180)
        charadesSession.fishbowlMode = prefs.getBoolean("charades_escalation", false)
        charadesSession.useTeams = prefs.getBoolean("charades_teams", true)
        charadesSession.difficultyFilter = prefs.getString("charades_diff", "popular") ?: "popular"
        charadesSession.languageFilter = prefs.getString("charades_lang", "all") ?: "all"
        charadesSession.decadeFilter = prefs.getInt("charades_decade", 0)
        forbiddenSession.durationSeconds = prefs.getInt("forbidden_dur", 60).coerceIn(20, 180)
        forbiddenSession.useTeams = prefs.getBoolean("forbidden_teams", true)
        forbiddenSession.deckFilter = prefs.getString("forbidden_deck", "all") ?: "all"
        forbiddenSession.difficultyFilter = prefs.getString("forbidden_diff", "all") ?: "all"
        categoriesSession.turnSeconds = prefs.getInt("categories_turn", 10).coerceIn(5, 30)
        hotBombSession.duelMode = prefs.getBoolean("hot_bomb_duel", false)
        hotBombSession.eliminationMode = prefs.getBoolean("hot_bomb_elim", true)
        hotBombSession.livesPerPlayer = prefs.getInt("hot_bomb_lives", 3).coerceIn(1, 5)
        hotBombSession.minFuseMs = prefs.getLong("hot_bomb_min_ms", 10_000L).coerceIn(4_000L, 40_000L)
        hotBombSession.maxFuseMs = prefs.getLong("hot_bomb_max_ms", 30_000L).coerceIn(hotBombSession.minFuseMs + 2_000L, 60_000L)
        hotBombSession.categoryFilter = prefs.getString("hot_bomb_cat", "All") ?: "All"
        hotBombSession.soundOn = prefs.getBoolean("hot_bomb_sound", true)
        hotBombSession.hapticsOn = prefs.getBoolean("hot_bomb_haptic", true)
        stopwatchSession.rangeMode = prefs.getString("stopwatch_range", "medium") ?: "medium"
        stopwatchSession.useDecoyTarget = prefs.getBoolean("stopwatch_decoy", true)
        stopwatchSession.votingEnabled = prefs.getBoolean("stopwatch_voting", true)
        stopwatchSession.totalRounds = prefs.getInt("stopwatch_rounds", 1).coerceIn(1, 5)
        promptImpostorSession.modeFilter = prefs.getString("pi_mode", "all") ?: "all"
        promptImpostorSession.categoryFilter = prefs.getString("pi_cat", "All") ?: "All"
        promptImpostorSession.discussionSeconds = prefs.getInt("pi_disc", 60)
        promptImpostorSession.totalRounds = prefs.getInt("pi_rounds", 1).coerceIn(1, 5)
        promptImpostorSession.scoringEnabled = prefs.getBoolean("pi_score", true)
        twoTruthsSession.casualMode = prefs.getBoolean("tt_casual", false)
        twoTruthsSession.totalRounds = prefs.getInt("tt_rounds", 3).coerceIn(1, 10)
        twoTruthsSession.discussionSeconds = prefs.getInt("tt_disc", 0)
        twoTruthsSession.showIdeaPrompts = prefs.getBoolean("tt_ideas", true)
        wrongAnswersSession.turnSeconds = prefs.getInt("wrong_answers_turn", 4).coerceIn(3, 15)
        wrongAnswersSession.livesPerPlayer = prefs.getInt("wrong_answers_lives", 3).coerceIn(1, 5)
        wrongAnswersSession.casualMode = prefs.getBoolean("wrong_answers_casual", false)
        wrongAnswersSession.difficulty = prefs.getString("wrong_answers_diff", "all") ?: "all"
        dontSaySameSession.livesPerPlayer = prefs.getInt("dss_lives", 3).coerceIn(1, 5)
        dontSaySameSession.thinkSeconds = prefs.getInt("dss_think", 5).coerceIn(2, 10)
        dontSaySameSession.casualMode = prefs.getBoolean("dss_casual", false)
        dontSaySameSession.categoryGroup = prefs.getString("dss_group", "all") ?: "all"
        proveItSession.durationSeconds = prefs.getInt("prove_it_dur", 30).coerceIn(15, 60)
        proveItSession.maxBidCap = prefs.getInt("prove_it_maxbid", 15).coerceIn(8, 25)
        proveItSession.targetMatchScore = prefs.getInt("prove_it_target", 5).coerceIn(3, 10)
        proveItSession.categoryFilter = prefs.getString("prove_it_cat", "All") ?: "All"
        secretScaleSession.totalRounds = prefs.getInt("ss_rounds", 3).coerceIn(1, 10)
        secretScaleSession.categoryGroup = prefs.getString("ss_group", "all") ?: "all"
        secretScaleSession.discussionSeconds = prefs.getInt("ss_disc", 0)
    }

    fun savePartyPref(editBlock: SharedPreferences.Editor.() -> Unit) {
        val prefs = partyPrefs ?: return
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit { editBlock() }
        }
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

    fun shufflePlayers() {
        if (playerSlots.size < 2) return
        val shuffled = playerSlots.toList().shuffled()
        playerSlots.clear()
        playerSlots.addAll(shuffled)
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

    fun selectPopularityTier(tier: String) {
        if (tier !in setOf("popular", "balanced", "all")) return
        popularityTier = tier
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
        promptImpostorSession.discussionTimer.pause(fromLifecycle = false)
        twoTruthsSession.discussionTimer.pause(fromLifecycle = false)
        secretScaleSession.discussionTimer.pause(fromLifecycle = false)
        proveItSession.timer.pause(fromLifecycle = false)
        cardDeckSession.openTableTimer.pause(fromLifecycle = false)
        hiddenRoleSession.dayTimer.pause(fromLifecycle = false)
        teamCodewordSession.timer.pause(fromLifecycle = false)
        specialGamesSession.defendTimer.pause(fromLifecycle = false)
        if (screen.startsWith("game_card/") && target != screen) cardDeckSession.resetMatch()
        if (screen.startsWith("game_vote/") && target != screen) votingGamesSession.resetMatch()
        if (screen.startsWith("game_quick/") && target != screen) quickFireSession.resetMatch()
        if (screen.startsWith("game_intruder/") && target != screen) intruderGamesSession.resetMatch()
        if (screen.startsWith("game_bluff/") && target != screen) bluffPickSession.resetMatch()
        if (screen.startsWith("game_dial/") && target != screen) dialGridSession.resetMatch()
        if (screen.startsWith("game_role/") && target != screen) hiddenRoleSession.resetMatch()
        if (screen.startsWith("game_team/") && target != screen) teamCodewordSession.resetMatch()
        if (screen.startsWith("game_special/") && target != screen) {
            specialGamesSession.clearAllAudioBuffers()
            specialGamesSession.defendTimer.stop()
        }
        if (screen == "charades" && target != "charades") charadesSession.resetToSetup()
        if (screen == "forehead" && target != "forehead") foreheadSession.resetToSetup()
        if (screen == "forbidden" && target != "forbidden") forbiddenSession.resetToSetup()
        if (screen == "categories" && target != "categories") categoriesSession.resetToSetup()
        if (screen == "stopwatch" && target != "stopwatch") stopwatchSession.resetToSetup()
        if (screen == "hot_bomb" && target != "hot_bomb") hotBombSession.resetToSetup()
        if (screen == "prompt_impostor" && target != "prompt_impostor") promptImpostorSession.resetToSetup()
        if (screen == "two_truths" && target != "two_truths") twoTruthsSession.resetToSetup()
        if (screen == "fact_fiction" && target != "fact_fiction") factFictionSession.resetToSetup()
        if (screen == "wrong_answers" && target != "wrong_answers") wrongAnswersSession.resetToSetup()
        if (screen == "dont_say_same" && target != "dont_say_same") dontSaySameSession.resetToSetup()
        if (screen == "prove_it" && target != "prove_it") proveItSession.resetToBidding()
        if (screen == "secret_scale" && target != "secret_scale") secretScaleSession.resetToSetup()
        if (screen == "budget_draft" && target != "budget_draft") budgetDraftSession.resetToSetup()
        if (screen == "wink_murder" && target != "wink_murder") winkMurderSession.resetToSetup()
        if (screen == "lan_join" && target != "lan_join") lanSession.stopDiscovery()
        if ((screen == "lan_lobby" || screen == "lan_game") && target != "lan_lobby" && target != "lan_game") {
            lanSession.closeOrLeaveRoom()
        }
        if (target in setOf("home", "players", "settings", "setup")) {
            startingPlayerIndex = -1
        }
        message = ""
        if (target !in setOf("feedback", "settings", "library", "profile")) {
            lastTrackedScreen = if (target == "setup") "setup ($gameMode)" else target
        }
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

    fun openFeedback(kind: FeedbackKind = FeedbackKind.FEATURE, prefillTitle: String = "") {
        feedbackInitialKind = kind
        feedbackPrefillTitle = prefillTitle.trim().take(100)
        navigateTo("feedback")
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
        val bundledPreview = repository.previewBundled(
            language = language,
            releaseDecade = releaseDecade,
            allowCharacters = false,
            minClues = 1,
            inMemoryMovies = allInMemory,
            limit = 10
        )
        bundledTotalCount = bundledDistinct
        languageCounts = mergedCounts
        availableMatchCount = mergedCounts[language] ?: 0
        val memSlice = if (bundledPreview.isNotEmpty()) {
            inMemMatching.sortedByDescending { it.votes }.take((20 - bundledPreview.size).coerceAtLeast(10))
        } else {
            inMemMatching.sortedByDescending { it.votes }.take(20)
        }
        previewMovies = (memSlice + bundledPreview).take(20)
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
        impostors = localImpostorSelector.pickImpostorIndices(
            playerNames = playerSlots.map { it.name },
            impostorCount = impostorCount
        )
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

    fun saveActiveSessionSnapshot() {
        val prefs = appContextForPrefs?.getSharedPreferences("active_round_snapshot", android.content.Context.MODE_PRIVATE) ?: return
        val curScreen = screen
        if (curScreen !in setOf("reveal", "discussion", "vote", "result") || movie == null) {
            prefs.edit { remove("snapshot_json") }
            return
        }
        val m = movie ?: return
        val root = JSONObject()
            .put("savedAt", System.currentTimeMillis())
            .put("screen", curScreen)
            .put("gameMode", gameMode)
            .put("wordHint", wordHint)
            .put("wordCategory", wordCategory)
            .put("impostorCount", impostorCount)
            .put("index", index)
            .put("startingPlayerIndex", startingPlayerIndex)
            .put("impostors", JSONArray(impostors.toList()))
            .put("votes", JSONArray(votes))
            .put("eliminated", JSONArray(eliminated.toList()))
            .put("hints", JSONArray(hints))
            .put("roundsPlayed", roundsPlayed)
            .put("movie", JSONObject().apply {
                put("id", m.id)
                put("title", m.title)
                put("year", m.year)
                put("language", m.language)
                put("clues", JSONArray(m.clues))
                put("genres", JSONArray(m.genres))
                put("directors", JSONArray(m.directors))
                put("votes", m.votes)
            })
        val scoresObj = JSONObject()
        scores.forEach { (id, pts) -> scoresObj.put(id.toString(), pts) }
        root.put("scores", scoresObj)
        prefs.edit { putString("snapshot_json", root.toString()) }
    }

    fun clearActiveSessionSnapshot() {
        val prefs = appContextForPrefs?.getSharedPreferences("active_round_snapshot", android.content.Context.MODE_PRIVATE) ?: return
        prefs.edit { remove("snapshot_json") }
    }

    private fun restoreActiveSessionIfFresh() {
        val prefs = appContextForPrefs?.getSharedPreferences("active_round_snapshot", android.content.Context.MODE_PRIVATE) ?: return
        val raw = prefs.getString("snapshot_json", null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val savedAt = root.optLong("savedAt", 0L)
            // Restore only if saved within the last 30 minutes
            if (System.currentTimeMillis() - savedAt > 30L * 60L * 1000L) {
                prefs.edit { remove("snapshot_json") }
                return
            }
            val savedScreen = root.optString("screen", "")
            if (savedScreen !in setOf("reveal", "discussion", "vote", "result")) return
            val mj = root.optJSONObject("movie") ?: return
            val cluesArr = mj.optJSONArray("clues") ?: JSONArray()
            val genresArr = mj.optJSONArray("genres") ?: JSONArray()
            val dirsArr = mj.optJSONArray("directors") ?: JSONArray()
            val restoredMovie = Movie(
                id = mj.getInt("id"),
                title = mj.getString("title"),
                year = mj.optString("year", ""),
                language = mj.optString("language", "en"),
                clues = (0 until cluesArr.length()).map { cluesArr.getString(it) },
                genres = (0 until genresArr.length()).map { genresArr.getString(it) },
                directors = (0 until dirsArr.length()).map { dirsArr.getString(it) },
                votes = mj.optInt("votes", 0)
            )
            val impArr = root.optJSONArray("impostors") ?: JSONArray()
            val votesArr = root.optJSONArray("votes") ?: JSONArray()
            val elimArr = root.optJSONArray("eliminated") ?: JSONArray()
            val hintsArr = root.optJSONArray("hints") ?: JSONArray()
            val scoresObj = root.optJSONObject("scores") ?: JSONObject()
            val restoredScores = mutableMapOf<Int, Int>()
            scoresObj.keys().forEach { k ->
                k.toIntOrNull()?.let { pid -> restoredScores[pid] = scoresObj.optInt(k, 0) }
            }
            gameMode = root.optString("gameMode", "movie")
            wordHint = root.optBoolean("wordHint", true)
            wordCategory = root.optString("wordCategory", "Random")
            impostorCount = root.optInt("impostorCount", 1).coerceAtLeast(1)
            movie = restoredMovie
            impostors = (0 until impArr.length()).map { impArr.getInt(it) }.toSet()
            votes = (0 until votesArr.length()).map { votesArr.getInt(it) }
            eliminated = (0 until elimArr.length()).map { elimArr.getInt(it) }.toSet()
            hints = (0 until hintsArr.length()).map { hintsArr.getString(it) }
            startingPlayerIndex = root.optInt("startingPlayerIndex", -1)
            index = root.optInt("index", 0).coerceIn(0, (playerSlots.size - 1).coerceAtLeast(0))
            roundsPlayed = root.optInt("roundsPlayed", 0)
            scores = restoredScores
            // Never auto-reveal secret card after unlocking / restoring
            reveal = false
            // Only restore if user hasn't already navigated away
            if (screen == "home") {
                screen = savedScreen
            }
        }
    }

    fun hasSensitivePassAndPlayOverlayVisible(): Boolean = when {
        (screen == "reveal" || screen == "vote") && reveal -> true
        screen == "likely" && mostLikelySession.revealChoices -> true
        screen == "prompt_impostor" && (promptImpostorSession.cardRevealed || promptImpostorSession.voteRevealed) -> true
        screen == "fact_fiction" && (factFictionSession.cardRevealed || factFictionSession.voteRevealed) -> true
        screen == "stopwatch" && (stopwatchSession.cardRevealed || stopwatchSession.voteRevealed) -> true
        screen == "two_truths" && (twoTruthsSession.inputRevealed || twoTruthsSession.voterRevealed) -> true
        screen == "secret_scale" && (secretScaleSession.phase == SecretScalePhase.CLUE_REVEAL || secretScaleSession.targetVisibleToGiver) -> true
        screen == "wink_murder" && winkMurderSession.phase == WinkMurderPhase.DEAL && winkMurderSession.cardRevealed -> true
        screen.startsWith("game_card/") && cardDeckSession.subjectAnswerRevealed -> true
        screen.startsWith("game_vote/") && votingGamesSession.cardRevealed -> true
        screen.startsWith("game_quick/") && quickFireSession.cardRevealed -> true
        screen.startsWith("game_intruder/") && intruderGamesSession.revealed -> true
        screen.startsWith("game_bluff/") && bluffPickSession.revealed -> true
        screen.startsWith("game_dial/") && dialGridSession.revealed -> true
        screen.startsWith("game_role/") && hiddenRoleSession.nightCardOpen -> true
        else -> false
    }

    fun hideSensitivePassAndPlayOverlaysOnBackground() {
        reveal = false
        mostLikelySession.revealChoices = false
        promptImpostorSession.cardRevealed = false
        promptImpostorSession.voteRevealed = false
        factFictionSession.cardRevealed = false
        factFictionSession.voteRevealed = false
        stopwatchSession.cardRevealed = false
        stopwatchSession.voteRevealed = false
        twoTruthsSession.inputRevealed = false
        twoTruthsSession.voterRevealed = false
        secretScaleSession.targetVisibleToGiver = false
        if (secretScaleSession.phase == SecretScalePhase.CLUE_REVEAL) {
            secretScaleSession.phase = SecretScalePhase.CLUE_HANDOFF
        }
        winkMurderSession.cardRevealed = false
        cardDeckSession.subjectAnswerRevealed = false
        votingGamesSession.cardRevealed = false
        quickFireSession.cardRevealed = false
        intruderGamesSession.revealed = false
        bluffPickSession.revealed = false
        dialGridSession.revealed = false
        hiddenRoleSession.nightCardOpen = false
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
        (screen == "two_truths" && twoTruthsSession.phase in setOf(TwoTruthsPhase.STORYTELLER_INPUT, TwoTruthsPhase.DISCUSSION, TwoTruthsPhase.VOTE)) ||
        (screen == "fact_fiction" && factFictionSession.phase in setOf(FactFictionPhase.REVEAL, FactFictionPhase.DISCUSSION, FactFictionPhase.VOTE)) ||
        (screen == "wrong_answers" && wrongAnswersSession.phase == WrongAnswersPhase.PLAYING) ||
        (screen == "dont_say_same" && dontSaySameSession.phase in setOf(DontSaySamePhase.COUNTDOWN, DontSaySamePhase.MARK)) ||
        (screen == "prove_it" && proveItSession.phase == ProveItPhase.PROVING) ||
        (screen == "secret_scale" && secretScaleSession.phase in setOf(SecretScalePhase.CLUE_HANDOFF, SecretScalePhase.CLUE_REVEAL, SecretScalePhase.GUESS)) ||
        (screen == "game_night" && gameNightSession.phase == GameNightPhase.RUNNING) ||
        (screen == "budget_draft" && budgetDraftSession.phase in setOf(BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.HANDOFF_B, BudgetDraftPhase.DRAFT_B)) ||
        (screen == "wink_murder" && winkMurderSession.phase in setOf(WinkMurderPhase.DEAL, WinkMurderPhase.LIVE_ROOM)) ||
        (screen.startsWith("game_card/") && cardDeckSession.phase in setOf(CardDeckPhase.HANDOFF_SECRET, CardDeckPhase.PLAY)) ||
        (screen.startsWith("game_vote/") && votingGamesSession.phase in setOf(VotingGamePhase.ENTRY_PASS, VotingGamePhase.VOTE_PASS)) ||
        (screen.startsWith("game_quick/") && quickFireSession.phase in setOf(QuickFirePhase.PLAY, QuickFirePhase.PASS_ENTRY, QuickFirePhase.MERGE_REVIEW)) ||
        (screen.startsWith("game_intruder/") && intruderGamesSession.phase in setOf(IntruderPhase.PASS_REVEAL, IntruderPhase.CLUE_DISCUSSION, IntruderPhase.VOTE, IntruderPhase.WORD_LAST_GUESS)) ||
        (screen.startsWith("game_bluff/") && bluffPickSession.phase in setOf(BluffPickPhase.HOLDER_OR_PASS, BluffPickPhase.PLAY, BluffPickPhase.VOTE_OR_MERGE)) ||
        (screen.startsWith("game_dial/") && dialGridSession.phase in setOf(DialGridPhase.PASS_PRIVATE, DialGridPhase.PLAY)) ||
        (screen.startsWith("game_role/") && hiddenRoleSession.phase in setOf(HiddenRolePhase.NIGHT_PASS, HiddenRolePhase.DAY_DEBATE, HiddenRolePhase.DAY_VOTE)) ||
        (screen.startsWith("game_team/") && teamCodewordSession.phase in setOf(TeamEnginePhase.PREP_POOL, TeamEnginePhase.PLAY, TeamEnginePhase.CODEWORD_BOARD)) ||
        (screen.startsWith("game_special/reverse_voice") && specialGamesSession.rvStage in setOf(ReverseVoiceStage.RECORD_ORIGINAL, ReverseVoiceStage.HEAR_REVERSED_IMITATE, ReverseVoiceStage.COMPARE_AND_VOTE)) ||
        (screen == "lan_game" && lanSession.snapshot?.phase in setOf(
            LanPhase.ROLE_REVEAL,
            LanPhase.SPEAKING_ORDER,
            LanPhase.DISCUSSION,
            LanPhase.VOTING,
            LanPhase.PAUSED
        )) ||
        (screen == "lan_lobby" && (lanSession.snapshot?.members?.count { it.connectionStatus != "disconnected" } ?: 0) > 1)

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
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                arcadeDeckLoading = false
                arcadeDeckItems = emptyList()
                arcadeDeckMessage = e.message?.takeIf { it.isNotBlank() } ?: "Could not load offline movie deck."
            }
        }
    }

    private fun applyLoadedArcadeDeck(loaded: List<String>, forCharades: Boolean) {
        arcadeDeckLoading = false
        val effectiveLoaded = if (forCharades && charadesSession.difficultyFilter == "popular" && loaded.size > 30) {
            loaded.take(maxOf(28, (loaded.size * 28) / 100))
        } else {
            loaded
        }
        arcadeDeckItems = effectiveLoaded
        if (forCharades) {
            charadesDeck.reset(effectiveLoaded)
        } else {
            foreheadDeck.reset(effectiveLoaded)
        }
        arcadeDeckMessage = if (effectiveLoaded.isEmpty()) {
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

    fun adjustPlayerScore(playerIndex: Int, delta: Int) {
        val id = playerSlots.getOrNull(playerIndex)?.id ?: return
        val next = ((scores[id] ?: 0) + delta).coerceAtLeast(0)
        scores = scores.toMutableMap().also { totals ->
            if (next == 0) totals.remove(id) else totals[id] = next
        }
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
            val candidates = fresh.ifEmpty { pool }
            val selected = pickPopularInMemoryMovie(candidates, language, popularityTier, rng)
            launchReadyRound(selected, pool.size)
            return
        }

        isStartingRound = true
        message = ""
        val snapshotLang = language
        val snapshotDecade = releaseDecade
        val snapshotTier = popularityTier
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
                val pickFromMemory = when {
                    activeInMemory.isEmpty() -> false
                    bundledEligible <= 0 -> true
                    snapshotLang == "all" && snapshotTier == "popular" -> rng.nextDouble() < 0.72
                    snapshotLang == "all" && snapshotTier == "balanced" -> rng.nextDouble() < 0.55
                    else -> rng.nextInt(totalEligible) < activeInMemory.size
                }
                val selected = if (pickFromMemory) {
                    pickPopularInMemoryMovie(activeInMemory, snapshotLang, snapshotTier, rng)
                } else {
                    val bundledOffset = pickPopularRankedIndex(bundledEligible, snapshotTier, rng)
                    repository.pickBundledAtOffset(
                        language = snapshotLang,
                        releaseDecade = snapshotDecade,
                        allowCharacters = false,
                        minClues = 1,
                        inMemoryMovies = snapshotInMemoryAll,
                        recentIds = effectiveRecent,
                        offset = bundledOffset
                    )
                }
                if (selected == null) {
                    isStartingRound = false
                    message = "No movies for these filters. Sync more films or change filters."
                    return@launch
                }
                val totalPoolSize = languageCounts[snapshotLang] ?: totalEligible
                launchReadyRound(selected, maxOf(totalEligible, totalPoolSize))
            } catch (ce: CancellationException) {
                throw ce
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
            } catch (ce: CancellationException) {
                throw ce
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
            } catch (ce: CancellationException) {
                throw ce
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
        lanSession.onViewModelCleared()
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
