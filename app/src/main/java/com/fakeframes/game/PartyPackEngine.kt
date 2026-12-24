package com.fakeframes.game

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.random.Random

const val FORBIDDEN_CUSTOM_FORMAT_NOTE =
    "Existing custom .txt decks store one prompt per line ('Truth:' / 'Dare:'). Because Forbidden Words needs both a target word and multiple forbidden terms (e.g. 'Target | word1, word2, word3'), this mode uses the curated offline deck."

@Immutable
data class DeckPromptOutcome(
    val prompt: String,
    val guessedCorrectly: Boolean,
    val violation: Boolean = false
)

@Immutable
data class ForbiddenCard(
    val id: String,
    val target: String,
    val forbidden: List<String>,
    val category: String,
    val difficulty: String = "medium"
)

@Immutable
data class CategoriesItem(
    val id: String,
    val title: String,
    val group: String
)

class PartyRoundTimer(defaultSeconds: Int = 60) {
    var totalSeconds by mutableIntStateOf(defaultSeconds.coerceAtLeast(5))
    var remainingSeconds by mutableIntStateOf(defaultSeconds.coerceAtLeast(5))
    var isRunning by mutableStateOf(false)
    var isPaused by mutableStateOf(false)
    var isExpired by mutableStateOf(false)
    var autoPausedByLifecycle by mutableStateOf(false)

    fun configure(durationSec: Int) {
        val clamped = durationSec.coerceAtLeast(5)
        totalSeconds = clamped
        remainingSeconds = clamped
        isRunning = false
        isPaused = false
        isExpired = false
        autoPausedByLifecycle = false
    }

    fun start(durationSec: Int = totalSeconds) {
        val clamped = durationSec.coerceAtLeast(5)
        totalSeconds = clamped
        remainingSeconds = clamped
        isRunning = true
        isPaused = false
        isExpired = false
        autoPausedByLifecycle = false
    }

    fun pause(fromLifecycle: Boolean = false) {
        if (isRunning && !isExpired) {
            isRunning = false
            isPaused = true
            autoPausedByLifecycle = fromLifecycle
        }
    }

    fun resume() {
        if (isPaused && !isExpired && remainingSeconds > 0) {
            isRunning = true
            isPaused = false
            autoPausedByLifecycle = false
        }
    }

    fun stop() {
        isRunning = false
        isPaused = false
        autoPausedByLifecycle = false
    }

    fun tick(): Boolean {
        if (!isRunning || isExpired || remainingSeconds <= 0) return false
        remainingSeconds--
        if (remainingSeconds <= 0) {
            remainingSeconds = 0
            isRunning = false
            isPaused = false
            isExpired = true
            autoPausedByLifecycle = false
            return false
        }
        return true
    }
}

class NonRepeatingDeck<T>(
    initialItems: List<T>,
    private val keySelector: (T) -> String
) {
    private var allItems: List<T> = emptyList()
    private val available = mutableListOf<T>()
    private var lastDrawnKey: String? = null

    init {
        reset(initialItems)
    }

    fun reset(items: List<T>) {
        val unique = linkedMapOf<String, T>()
        items.forEach { item ->
            val key = keySelector(item).trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty() && key !in unique) {
                unique[key] = item
            }
        }
        allItems = unique.values.toList()
        available.clear()
        available.addAll(allItems)
        lastDrawnKey = null
    }

    fun totalCount(): Int = allItems.size

    fun remainingCount(): Int = available.size

    fun drawNext(rng: Random = Random.Default): T? {
        if (allItems.isEmpty()) return null
        if (available.isEmpty()) {
            val refill = if (allItems.size > 1 && lastDrawnKey != null) {
                allItems.filter { keySelector(it).trim().lowercase(Locale.ROOT) != lastDrawnKey }
            } else {
                allItems
            }
            available.addAll(refill.ifEmpty { allItems })
        }
        val idx = rng.nextInt(available.size)
        val picked = available.removeAt(idx)
        lastDrawnKey = keySelector(picked).trim().lowercase(Locale.ROOT)
        return picked
    }
}

// --------------------- 1. Movie Charades State Machine ---------------------

enum class CharadesPhase { SETUP, HANDOFF, PLAYING, SUMMARY }

class CharadesSession {
    var phase by mutableStateOf(CharadesPhase.SETUP)
    var useTeams by mutableStateOf(true)
    var fishbowlMode by mutableStateOf(false)
    var fishbowlRound by mutableIntStateOf(1) // 1: Describe, 2: Act silently, 3: One word only
    private var fishbowlMatchPool: List<String> = emptyList()
    private var fishbowlWorkingDeck: NonRepeatingDeck<String>? = null
    var durationSeconds by mutableIntStateOf(60)
    var languageFilter by mutableStateOf("all")
    var decadeFilter by mutableIntStateOf(0)
    var difficultyFilter by mutableStateOf("popular") // "popular" | "all"
    var activeTurnIndex by mutableIntStateOf(0)

    val timer = PartyRoundTimer(60)
    var currentPrompt by mutableStateOf<String?>(null)
    val correctTitles = mutableStateListOf<String>()
    val skippedTitles = mutableStateListOf<String>()
    var outcomes by mutableStateOf<List<DeckPromptOutcome>>(emptyList())
    var teamScores by mutableStateOf<Map<String, Int>>(mapOf("Team A" to 0, "Team B" to 0))
    var roundsCompleted by mutableIntStateOf(0)
    var lastActionFeedback by mutableStateOf("")

    val roundScore: Int get() = correctTitles.size

    fun activeTeamName(): String = if (activeTurnIndex % 2 == 0) "Team A" else "Team B"

    fun fishbowlStageLabel(): String = when {
        !fishbowlMode -> "ACT OUT THIS MOVIE SILENTLY"
        fishbowlRound == 1 -> "ROUND 1/3 · DESCRIBE WITHOUT TITLE"
        fishbowlRound == 2 -> "ROUND 2/3 · ACT SILENTLY"
        else -> "ROUND 3/3 · ONE WORD ONLY"
    }

    fun prepareTurn(deck: NonRepeatingDeck<String>, rng: Random = Random.Default): Boolean {
        if (fishbowlMode) {
            if (fishbowlMatchPool.isEmpty() || fishbowlRound !in 1..3) {
                val drawn = buildList {
                    repeat(8.coerceAtMost(deck.totalCount().coerceAtLeast(1))) {
                        deck.drawNext(rng)?.let { add(it) }
                    }
                }
                if (drawn.isEmpty()) return false
                fishbowlMatchPool = drawn
                fishbowlRound = 1
                fishbowlWorkingDeck = NonRepeatingDeck(drawn) { it }
            } else if (fishbowlWorkingDeck == null) {
                fishbowlWorkingDeck = NonRepeatingDeck(fishbowlMatchPool) { it }
            }
        }
        val activeDeck = if (fishbowlMode) fishbowlWorkingDeck ?: deck else deck
        val next = activeDeck.drawNext(rng) ?: return false
        correctTitles.clear()
        skippedTitles.clear()
        outcomes = emptyList()
        lastActionFeedback = ""
        currentPrompt = next
        timer.configure(durationSeconds)
        phase = CharadesPhase.HANDOFF
        return true
    }

    fun revealPrompt() {
        if (currentPrompt == null) return
        phase = CharadesPhase.PLAYING
        timer.start(durationSeconds)
    }

    fun markCorrect(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != CharadesPhase.PLAYING) return
        val prompt = currentPrompt ?: return
        correctTitles += prompt
        outcomes = outcomes + DeckPromptOutcome(prompt, guessedCorrectly = true)
        lastActionFeedback = "correct"
        val activeDeck = if (fishbowlMode) fishbowlWorkingDeck ?: deck else deck
        currentPrompt = activeDeck.drawNext(rng) ?: prompt
    }

    fun markSkip(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != CharadesPhase.PLAYING) return
        val prompt = currentPrompt ?: return
        skippedTitles += prompt
        outcomes = outcomes + DeckPromptOutcome(prompt, guessedCorrectly = false)
        lastActionFeedback = "skip"
        val activeDeck = if (fishbowlMode) fishbowlWorkingDeck ?: deck else deck
        currentPrompt = activeDeck.drawNext(rng) ?: prompt
    }

    fun advanceFishbowlRound() {
        if (!fishbowlMode) return
        if (fishbowlRound < 3) {
            fishbowlRound++
            fishbowlWorkingDeck = NonRepeatingDeck(fishbowlMatchPool) { it }
        } else {
            fishbowlMatchPool = emptyList()
            fishbowlWorkingDeck = null
            fishbowlRound = 1
        }
    }

    fun finishRound(
        participantCount: Int,
        onAwardPlayerPoint: ((Int, Int) -> Unit)? = null
    ) {
        if (phase != CharadesPhase.PLAYING && phase != CharadesPhase.HANDOFF) return
        timer.stop()
        if (useTeams) {
            val team = activeTeamName()
            teamScores = teamScores.toMutableMap().also { map ->
                map[team] = (map[team] ?: 0) + correctTitles.size
            }
        } else if (participantCount > 0 && correctTitles.isNotEmpty()) {
            onAwardPlayerPoint?.invoke(activeTurnIndex % participantCount, correctTitles.size)
        }
        roundsCompleted++
        phase = CharadesPhase.SUMMARY
    }

    fun advanceNextActor(participantCount: Int) {
        val mod = if (useTeams) 2 else participantCount.coerceAtLeast(1)
        activeTurnIndex = (activeTurnIndex + 1) % mod
    }

    fun resetToSetup() {
        timer.stop()
        currentPrompt = null
        lastActionFeedback = ""
        fishbowlMatchPool = emptyList()
        fishbowlWorkingDeck = null
        fishbowlRound = 1
        phase = CharadesPhase.SETUP
    }
}

// --------------------- 2. Forehead Guess State Machine ---------------------

enum class ForeheadPhase { SETUP, HOLD_READY, PLAYING, SUMMARY }

class ForeheadSession {
    var phase by mutableStateOf(ForeheadPhase.SETUP)
    var deckType by mutableStateOf(ForeheadDeckType.MOVIES)
    var tiltControlsEnabled by mutableStateOf(false)
    var durationSeconds by mutableIntStateOf(60)
    var languageFilter by mutableStateOf("all")
    var decadeFilter by mutableIntStateOf(0)
    var activePlayerIndex by mutableIntStateOf(0)

    val timer = PartyRoundTimer(60)
    var currentPrompt by mutableStateOf<String?>(null)
    var outcomes by mutableStateOf<List<DeckPromptOutcome>>(emptyList())
    var roundsPlayed by mutableIntStateOf(0)
    var lastActionFeedback by mutableStateOf("")

    val correctCount: Int get() = outcomes.count { it.guessedCorrectly }
    val skipCount: Int get() = outcomes.count { !it.guessedCorrectly }

    fun startPromptPool(deck: NonRepeatingDeck<String>, rng: Random = Random.Default): Boolean {
        val next = deck.drawNext(rng) ?: return false
        outcomes = emptyList()
        lastActionFeedback = ""
        currentPrompt = next
        timer.configure(durationSeconds)
        phase = ForeheadPhase.HOLD_READY
        return true
    }

    fun beginTimer() {
        if (currentPrompt == null) return
        phase = ForeheadPhase.PLAYING
        timer.start(durationSeconds)
    }

    fun markCorrect(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != ForeheadPhase.PLAYING) return
        val prompt = currentPrompt ?: return
        outcomes = outcomes + DeckPromptOutcome(prompt, guessedCorrectly = true)
        lastActionFeedback = "correct"
        currentPrompt = deck.drawNext(rng) ?: prompt
    }

    fun markSkip(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != ForeheadPhase.PLAYING) return
        val prompt = currentPrompt ?: return
        outcomes = outcomes + DeckPromptOutcome(prompt, guessedCorrectly = false)
        lastActionFeedback = "skip"
        currentPrompt = deck.drawNext(rng) ?: prompt
    }

    fun finishRound(
        participantCount: Int = 0,
        onAwardPlayerPoint: ((Int, Int) -> Unit)? = null
    ) {
        if (phase != ForeheadPhase.PLAYING && phase != ForeheadPhase.HOLD_READY) return
        timer.stop()
        if (participantCount > 0 && correctCount > 0) {
            onAwardPlayerPoint?.invoke(activePlayerIndex % participantCount, correctCount)
        }
        roundsPlayed++
        phase = ForeheadPhase.SUMMARY
    }

    fun advanceNextGuesser(participantCount: Int) {
        if (participantCount > 0) {
            activePlayerIndex = (activePlayerIndex + 1) % participantCount
        }
    }

    fun resetToSetup() {
        timer.stop()
        currentPrompt = null
        lastActionFeedback = ""
        phase = ForeheadPhase.SETUP
    }
}

// --------------------- 3. Forbidden Words State Machine ---------------------

enum class ForbiddenPhase { SETUP, HANDOFF, PLAYING, SUMMARY }

class ForbiddenSession {
    var phase by mutableStateOf(ForbiddenPhase.SETUP)
    var useTeams by mutableStateOf(true)
    var durationSeconds by mutableIntStateOf(60)
    var deckFilter by mutableStateOf("all") // "all" | "cinema" | "general"
    var difficultyFilter by mutableStateOf("all") // "all" | "easy" | "medium" | "hard"
    var activeTurnIndex by mutableIntStateOf(0)

    val timer = PartyRoundTimer(60)
    var currentCard by mutableStateOf<ForbiddenCard?>(null)
    val correctCards = mutableStateListOf<ForbiddenCard>()
    val skippedCards = mutableStateListOf<ForbiddenCard>()
    val violationCards = mutableStateListOf<ForbiddenCard>()
    var outcomes by mutableStateOf<List<DeckPromptOutcome>>(emptyList())
    var teamScores by mutableStateOf<Map<String, Int>>(mapOf("Team A" to 0, "Team B" to 0))
    var lastActionFeedback by mutableStateOf("")
    var roundsCompleted by mutableIntStateOf(0)

    val score: Int get() = correctCards.size

    fun activeTeamName(): String = if (activeTurnIndex % 2 == 0) "Team A" else "Team B"

    fun prepareTurn(deck: NonRepeatingDeck<ForbiddenCard>, rng: Random = Random.Default): Boolean {
        val next = deck.drawNext(rng) ?: return false
        correctCards.clear()
        skippedCards.clear()
        violationCards.clear()
        outcomes = emptyList()
        lastActionFeedback = ""
        currentCard = next
        timer.configure(durationSeconds)
        phase = ForbiddenPhase.HANDOFF
        return true
    }

    fun revealAndStart() {
        if (currentCard == null) return
        phase = ForbiddenPhase.PLAYING
        timer.start(durationSeconds)
    }

    fun markCorrect(deck: NonRepeatingDeck<ForbiddenCard>, rng: Random = Random.Default) {
        if (phase != ForbiddenPhase.PLAYING) return
        val card = currentCard ?: return
        correctCards += card
        outcomes = outcomes + DeckPromptOutcome(card.target, guessedCorrectly = true)
        lastActionFeedback = "correct"
        currentCard = deck.drawNext(rng) ?: card
    }

    fun markSkip(deck: NonRepeatingDeck<ForbiddenCard>, rng: Random = Random.Default) {
        if (phase != ForbiddenPhase.PLAYING) return
        val card = currentCard ?: return
        skippedCards += card
        outcomes = outcomes + DeckPromptOutcome(card.target, guessedCorrectly = false)
        lastActionFeedback = "skip"
        currentCard = deck.drawNext(rng) ?: card
    }

    fun markViolation(deck: NonRepeatingDeck<ForbiddenCard>, rng: Random = Random.Default) {
        if (phase != ForbiddenPhase.PLAYING) return
        val card = currentCard ?: return
        violationCards += card
        outcomes = outcomes + DeckPromptOutcome(card.target, guessedCorrectly = false, violation = true)
        lastActionFeedback = "violation"
        currentCard = deck.drawNext(rng) ?: card
    }

    fun finishRound(
        participantCount: Int = 0,
        onAwardPlayerPoint: ((Int, Int) -> Unit)? = null
    ) {
        if (phase != ForbiddenPhase.PLAYING && phase != ForbiddenPhase.HANDOFF) return
        timer.stop()
        if (useTeams) {
            val team = activeTeamName()
            teamScores = teamScores.toMutableMap().also { map ->
                map[team] = (map[team] ?: 0) + score
            }
        } else if (participantCount > 0 && score > 0) {
            onAwardPlayerPoint?.invoke(activeTurnIndex % participantCount, score)
        }
        roundsCompleted++
        phase = ForbiddenPhase.SUMMARY
    }

    fun advanceNextTurn(participantCount: Int) {
        val mod = if (useTeams) 2 else participantCount.coerceAtLeast(1)
        activeTurnIndex = (activeTurnIndex + 1) % mod
    }

    fun resetToSetup() {
        timer.stop()
        currentCard = null
        lastActionFeedback = ""
        phase = ForbiddenPhase.SETUP
    }
}

// --------------------- 4. Most Likely To State Machine ---------------------

enum class MostLikelyPhase { PROMPT_PREVIEW, VOTE_HANDOFF, RESULTS }

class MostLikelySession {
    var phase by mutableStateOf(MostLikelyPhase.PROMPT_PREVIEW)
    var currentPrompt by mutableStateOf(mostLikelyToStarterDeck.first())
    var includeCustomPrompts by mutableStateOf(true)
    var customOnly by mutableStateOf(false)
    var keepScore by mutableStateOf(false)

    var voterIndex by mutableIntStateOf(0)
    var revealChoices by mutableStateOf(false)
    var voterChoices by mutableStateOf<List<Int>>(emptyList())
    var voteCounts by mutableStateOf<Map<Int, Int>>(emptyMap())
    var winnerIndices by mutableStateOf<Set<Int>>(emptySet())
    var isTie by mutableStateOf(false)
    var roundsPlayed by mutableIntStateOf(0)

    fun preparePrompt(deck: NonRepeatingDeck<String>, rng: Random = Random.Default): Boolean {
        val next = deck.drawNext(rng) ?: return false
        currentPrompt = next
        voterIndex = 0
        revealChoices = false
        voterChoices = emptyList()
        voteCounts = emptyMap()
        winnerIndices = emptySet()
        isTie = false
        phase = MostLikelyPhase.PROMPT_PREVIEW
        return true
    }

    fun startVoting() {
        if (currentPrompt.isBlank()) return
        voterIndex = 0
        revealChoices = false
        voterChoices = emptyList()
        voteCounts = emptyMap()
        winnerIndices = emptySet()
        isTie = false
        phase = MostLikelyPhase.VOTE_HANDOFF
    }

    fun revealBallot() {
        if (phase == MostLikelyPhase.VOTE_HANDOFF) {
            revealChoices = true
        }
    }

    fun castVote(
        targetPlayerIndex: Int,
        playerCount: Int,
        onAwardWinners: (Set<Int>) -> Unit = {}
    ) {
        if (phase != MostLikelyPhase.VOTE_HANDOFF || targetPlayerIndex !in 0 until playerCount) return
        voterChoices = voterChoices + targetPlayerIndex
        voterIndex++
        revealChoices = false
        if (voterIndex >= playerCount) {
            val counts = voterChoices.groupingBy { it }.eachCount()
            val maxVotes = counts.values.maxOrNull() ?: 0
            val winners = if (maxVotes > 0) {
                counts.filterValues { it == maxVotes }.keys
            } else {
                emptySet()
            }
            voteCounts = counts
            winnerIndices = winners
            isTie = winners.size > 1
            if (keepScore && winners.isNotEmpty()) {
                onAwardWinners(winners)
            }
            roundsPlayed++
            phase = MostLikelyPhase.RESULTS
        }
    }

    fun resetToPreview() {
        voterIndex = 0
        revealChoices = false
        voterChoices = emptyList()
        phase = MostLikelyPhase.PROMPT_PREVIEW
    }
}

// --------------------- 5. Categories Countdown State Machine ---------------------

enum class CategoriesPhase { SETUP, PLAYING, SUMMARY }

class CategoriesSession {
    var phase by mutableStateOf(CategoriesPhase.SETUP)
    var selectedCategory by mutableStateOf(categoriesCountdownDeck.first())
    var turnSeconds by mutableIntStateOf(15)
    var keepScore by mutableStateOf(true)

    val timer = PartyRoundTimer(15)
    var activePlayerIndices by mutableStateOf<List<Int>>(emptyList())
    var eliminatedOrder by mutableStateOf<List<Int>>(emptyList())
    var currentTurnPos by mutableIntStateOf(0)
    var roundAnswersCount by mutableIntStateOf(0)
    var winnerIndex by mutableStateOf<Int?>(null)
    var endedEarly by mutableStateOf(false)
    var roundsPlayed by mutableIntStateOf(0)

    val currentPlayerIndex: Int
        get() = activePlayerIndices.getOrElse(currentTurnPos) { activePlayerIndices.firstOrNull() ?: 0 }

    fun startRound(
        playerCount: Int,
        category: CategoriesItem = selectedCategory,
        turnSec: Int = turnSeconds
    ) {
        if (playerCount < 2) return
        selectedCategory = category
        turnSeconds = turnSec.coerceIn(5, 60)
        activePlayerIndices = (0 until playerCount).toList()
        eliminatedOrder = emptyList()
        currentTurnPos = 0
        roundAnswersCount = 0
        winnerIndex = null
        endedEarly = false
        phase = CategoriesPhase.PLAYING
        timer.start(turnSeconds)
    }

    fun markValidAnswer() {
        if (phase != CategoriesPhase.PLAYING || activePlayerIndices.isEmpty()) return
        roundAnswersCount++
        currentTurnPos = (currentTurnPos + 1) % activePlayerIndices.size
        timer.start(turnSeconds)
    }

    fun markCurrentPlayerOut(onAwardWinner: ((Int) -> Unit)? = null) {
        if (phase != CategoriesPhase.PLAYING || activePlayerIndices.isEmpty()) return
        val outPlayer = currentPlayerIndex
        val remaining = activePlayerIndices.filterIndexed { idx, _ -> idx != currentTurnPos }
        eliminatedOrder = eliminatedOrder + outPlayer
        activePlayerIndices = remaining
        if (remaining.size <= 1) {
            timer.stop()
            val winner = remaining.firstOrNull()
            winnerIndex = winner
            endedEarly = false
            if (keepScore && winner != null) {
                onAwardWinner?.invoke(winner)
            }
            roundsPlayed++
            phase = CategoriesPhase.SUMMARY
        } else {
            currentTurnPos %= remaining.size
            timer.start(turnSeconds)
        }
    }

    fun endRoundEarly() {
        if (phase != CategoriesPhase.PLAYING) return
        timer.stop()
        winnerIndex = activePlayerIndices.singleOrNull()
        endedEarly = true
        roundsPlayed++
        phase = CategoriesPhase.SUMMARY
    }

    fun resetToSetup() {
        timer.stop()
        phase = CategoriesPhase.SETUP
    }
}

// --------------------- Offline Curated Starter Decks & Helpers ---------------------

fun parseCompatibleCustomLikelyPrompts(
    input: String,
    existing: List<String> = emptyList(),
    maxPrompts: Int = 200
): List<String> {
    val seen = existing.map { it.trim().lowercase(Locale.ROOT) }.toMutableSet()
    val added = mutableListOf<String>()
    for (raw in input.lineSequence()) {
        if (seen.size >= maxPrompts) break
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) continue
        val colonIdx = trimmed.indexOf(':')
        val text = if (colonIdx in 1..20) {
            val prefix = trimmed.substring(0, colonIdx).trim().lowercase(Locale.ROOT)
            val body = trimmed.substring(colonIdx + 1).trim()
            when (prefix) {
                "dare", "d" -> continue
                "truth", "t", "likely", "most likely", "most likely to", "prompt" -> body
                else -> trimmed
            }
        } else {
            trimmed
        }
        val clean = text.replace(Regex("\\s+"), " ").take(180)
        if (clean.length < 6) continue
        val key = clean.lowercase(Locale.ROOT)
        if (seen.add(key)) {
            added += clean
        }
    }
    return added
}

val forbiddenWordsStarterDeck: List<ForbiddenCard> = listOf(
    // Curated Cinema Cards (deliberately authored forbidden words; never generated from incomplete plot guesses)
    ForbiddenCard("fw1", "Inception", listOf("Dream", "Leonardo", "Spinning Top", "Subconscious", "Sleep"), "Cinema", "medium"),
    ForbiddenCard("fw2", "Jurassic Park", listOf("Dinosaur", "T-Rex", "Island", "Fossil", "Spielberg"), "Cinema", "easy"),
    ForbiddenCard("fw3", "Drishyam", listOf("Mohanlal", "Alibi", "Police", "Georgekutty", "Family"), "Cinema", "easy"),
    ForbiddenCard("fw4", "Titanic", listOf("Ship", "Iceberg", "Ocean", "Jack", "Rose"), "Cinema", "easy"),
    ForbiddenCard("fw5", "Spider-Man", listOf("Web", "Peter Parker", "Bite", "Wall", "Hero"), "Cinema", "easy"),
    ForbiddenCard("fw6", "Popcorn", listOf("Cinema", "Corn", "Butter", "Snack", "Bucket"), "Cinema", "easy"),
    ForbiddenCard("fw37", "Interstellar", listOf("Space", "Black Hole", "Nolan", "Astronaut", "Time"), "Cinema", "medium"),
    ForbiddenCard("fw38", "Avatar", listOf("Blue", "Pandora", "Cameron", "Alien", "Forest"), "Cinema", "easy"),
    ForbiddenCard("fw39", "The Matrix", listOf("Neo", "Red Pill", "Simulation", "Keanu", "Code"), "Cinema", "medium"),
    ForbiddenCard("fw40", "3 Idiots", listOf("College", "Rancho", "Engineering", "Aamir", "All Is Well"), "Cinema", "easy"),
    ForbiddenCard("fw41", "Harry Potter", listOf("Wizard", "Hogwarts", "Wand", "Scar", "Magic"), "Cinema", "easy"),
    ForbiddenCard("fw42", "Avengers", listOf("Marvel", "Thanos", "Iron Man", "Snap", "Team"), "Cinema", "easy"),
    ForbiddenCard("fw43", "Manjummel Boys", listOf("Guna", "Cave", "Friends", "Rescue", "Kodaikanal"), "Cinema", "medium"),
    ForbiddenCard("fw44", "Aavesham", listOf("Ranga", "Fahadh", "Hostel", "Reels", "Illuminati"), "Cinema", "medium"),
    ForbiddenCard("fw45", "Premam", listOf("George", "Malar", "School", "Red Velvet", "Love"), "Cinema", "medium"),
    ForbiddenCard("fw46", "Star Wars", listOf("Jedi", "Lightsaber", "Force", "Vader", "Galaxy"), "Cinema", "easy"),
    ForbiddenCard("fw47", "Christopher Nolan", listOf("Director", "Inception", "Oppenheimer", "Time", "IMAX"), "Cinema", "hard"),
    ForbiddenCard("fw48", "Plot Twist", listOf("Ending", "Surprise", "Shock", "Spoiler", "Story"), "Cinema", "hard"),
    // Everyday & Lifestyle
    ForbiddenCard("fw7", "Smartphone", listOf("Phone", "Call", "Screen", "App", "Battery"), "Everyday", "easy"),
    ForbiddenCard("fw8", "Umbrella", listOf("Rain", "Wet", "Open", "Weather", "Handle"), "Everyday", "easy"),
    ForbiddenCard("fw9", "Sunglasses", listOf("Sun", "Eyes", "Dark", "Shades", "Summer"), "Everyday", "easy"),
    ForbiddenCard("fw10", "Backpack", listOf("Bag", "School", "Shoulders", "Straps", "Zip"), "Everyday", "medium"),
    ForbiddenCard("fw11", "Alarm Clock", listOf("Wake", "Morning", "Ring", "Bed", "Snooze"), "Everyday", "medium"),
    ForbiddenCard("fw12", "Traffic Jam", listOf("Cars", "Road", "Stuck", "Horn", "Honk"), "Everyday", "medium"),
    ForbiddenCard("fw13", "Headphones", listOf("Music", "Ears", "Listen", "Sound", "Wireless"), "Everyday", "easy"),
    ForbiddenCard("fw14", "Selfie", listOf("Camera", "Photo", "Phone", "Face", "Pose"), "Everyday", "medium"),
    // Food & Drink
    ForbiddenCard("fw15", "Pizza", listOf("Cheese", "Slice", "Italian", "Oven", "Delivery"), "Food", "easy"),
    ForbiddenCard("fw16", "Biryani", listOf("Rice", "Spices", "Chicken", "Pot", "Dum"), "Food", "medium"),
    ForbiddenCard("fw17", "Ice Cream", listOf("Cold", "Cone", "Scoop", "Melt", "Sweet"), "Food", "easy"),
    ForbiddenCard("fw18", "Coffee", listOf("Drink", "Morning", "Caffeine", "Cup", "Beans"), "Food", "easy"),
    ForbiddenCard("fw19", "Banana", listOf("Yellow", "Peel", "Fruit", "Monkey", "Smoothie"), "Food", "easy"),
    ForbiddenCard("fw20", "Birthday Cake", listOf("Candles", "Blow", "Party", "Frosting", "Year"), "Food", "medium"),
    // Places & Events
    ForbiddenCard("fw21", "Airport", listOf("Plane", "Flight", "Luggage", "Passport", "Runway"), "Places", "medium"),
    ForbiddenCard("fw22", "Library", listOf("Books", "Quiet", "Read", "Borrow", "Whisper"), "Places", "medium"),
    ForbiddenCard("fw23", "Beach", listOf("Sand", "Ocean", "Waves", "Sun", "Towel"), "Places", "easy"),
    ForbiddenCard("fw24", "Wedding", listOf("Bride", "Groom", "Marriage", "Ring", "Ceremony"), "Places", "medium"),
    ForbiddenCard("fw25", "Hospital", listOf("Doctor", "Nurse", "Sick", "Medicine", "Patient"), "Places", "medium"),
    ForbiddenCard("fw26", "Roller Coaster", listOf("Theme Park", "Track", "Fast", "Scream", "Drop"), "Places", "hard"),
    // Animals & Nature
    ForbiddenCard("fw27", "Elephant", listOf("Trunk", "Big", "Gray", "Tusks", "Ears"), "Animals", "easy"),
    ForbiddenCard("fw28", "Penguin", listOf("Ice", "Bird", "Waddle", "Black", "Tuxedo"), "Animals", "medium"),
    ForbiddenCard("fw29", "Chameleon", listOf("Color", "Lizard", "Blend", "Camouflage", "Tongue"), "Animals", "hard"),
    ForbiddenCard("fw30", "Volcano", listOf("Lava", "Mountain", "Erupt", "Ash", "Hot"), "Nature", "medium"),
    ForbiddenCard("fw31", "Rainbow", listOf("Colors", "Rain", "Sky", "Seven", "Arch"), "Nature", "easy"),
    ForbiddenCard("fw32", "Monsoon", listOf("Rain", "Season", "Cloud", "Umbrella", "Flood"), "Nature", "hard"),
    // Actions & Fun
    ForbiddenCard("fw33", "Moonwalk", listOf("Dance", "Michael Jackson", "Backward", "Slide", "Space"), "Fun", "hard"),
    ForbiddenCard("fw34", "Karaoke", listOf("Sing", "Microphone", "Lyrics", "Song", "Screen"), "Fun", "hard"),
    ForbiddenCard("fw35", "Password", listOf("Secret", "Login", "Account", "Type", "Forgot"), "Tech", "medium"),
    ForbiddenCard("fw36", "Screenshot", listOf("Phone", "Save", "Picture", "Button", "Share"), "Tech", "hard")
)

val mostLikelyToStarterDeck: List<String> = listOf(
    "Who is most likely to forget why they walked into a room?",
    "Who is most likely to cry first during an emotional movie scene?",
    "Who is most likely to become accidentally internet famous?",
    "Who is most likely to finish all the snacks before the movie even starts?",
    "Who is most likely to reply 'On my way!' while still at home?",
    "Who is most likely to keep ten alarm clocks set and still oversleep?",
    "Who is most likely to win an argument over a minor movie detail?",
    "Who is most likely to spoil the ending by accident?",
    "Who is most likely to befriend a stray cat or dog on any trip?",
    "Who is most likely to watch a whole trilogy in one sitting?",
    "Who is most likely to turn a simple coffee run into a three-hour adventure?",
    "Who is most likely to win at charades using only eyebrows?",
    "Who is most likely to order the exact same dish at every restaurant?",
    "Who is most likely to pack twice as many outfits as needed for a weekend trip?",
    "Who is most likely to know a random actor's entire filmography?",
    "Who is most likely to laugh during a completely serious moment?",
    "Who is most likely to get lost even while holding live GPS directions?",
    "Who is most likely to save leftover food and defend it fiercely?",
    "Who is most likely to learn a viral dance before anyone else?",
    "Who is most likely to adopt five hobbies in one month?",
    "Who is most likely to clap when the airplane lands?",
    "Who is most likely to carry snacks, charger, and bandages for the whole squad?",
    "Who is most likely to name every movie quote in trivia?",
    "Who is most likely to fall asleep mid-conversation on the couch?",
    "Who is most likely to invent a brand-new house rule during board games?",
    "Who is most likely to still have 2% battery at the worst moment?",
    "Who is most likely to double-check a locked door three times?",
    "Who is most likely to hum the same movie song all week?",
    "Who is most likely to stay calmest when everyone else panics in a timer game?",
    "Who is most likely to take twenty photos before picking one to keep?",
    "Who is most likely to negotiate extra time out of every host?",
    "Who is most likely to survive longest in Categories Countdown?",
    "Who is most likely to suggest 'one more round' at 2 AM?",
    "Who is most likely to give an Oscar speech after winning a party game?"
)

val categoriesCountdownDeck: List<CategoriesItem> = listOf(
    CategoriesItem("cat_ml_films", "Malayalam Films", "Movies"),
    CategoriesItem("cat_actors_dirs", "Film Actors & Directors", "Movies"),
    CategoriesItem("cat_animals", "Animals & Birds", "General"),
    CategoriesItem("cat_foods", "Foods & Street Snacks", "General"),
    CategoriesItem("cat_wedding", "Things Found at a Wedding", "General"),
    CategoriesItem("cat_places", "Countries & Cities", "General"),
    CategoriesItem("cat_objects", "Everyday Household Objects", "General"),
    CategoriesItem("cat_jobs", "Jobs & Professions", "General"),
    CategoriesItem("cat_kitchen", "Items in a Kitchen", "General"),
    CategoriesItem("cat_sports", "Sports & Outdoor Games", "General"),
    CategoriesItem("cat_music", "Musical Instruments & Songs", "General"),
    CategoriesItem("cat_nature", "Things in Nature & Weather", "General"),
    CategoriesItem("cat_cinema_villains", "Action & Adventure Movies", "Movies"),
    CategoriesItem("cat_snacks_drinks", "Drinks, Coffees & Desserts", "General")
)
