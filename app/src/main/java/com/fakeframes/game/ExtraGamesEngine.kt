package com.fakeframes.game

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.random.Random

// --------------------- Shared Voting / Tie Helper ---------------------

data class SecretVoteOutcome(
    val counts: Map<Int, Int>,
    val eliminated: Set<Int>,
    val crewWin: Boolean,
    val tie: Boolean,
    val winnerIndices: Set<Int>,
    val pointsAwarded: Int = 1
)

fun evaluateSecretVote(
    votes: List<Int>,
    playerCount: Int,
    impostors: Set<Int>,
    impostorWinPoints: Int = 1
): SecretVoteOutcome {
    val counts = votes.groupingBy { it }.eachCount()
    if (playerCount <= 0) {
        return SecretVoteOutcome(emptyMap(), emptySet(), false, true, emptySet(), 0)
    }
    val ranked = (0 until playerCount).sortedByDescending { counts[it] ?: 0 }
    val impCount = impostors.size.coerceAtLeast(1)
    val cutoffIdx = (impCount - 1).coerceIn(0, ranked.lastIndex)
    val cutoffVotes = counts[ranked[cutoffIdx]] ?: 0
    val eliminated = ranked.filter { (counts[it] ?: 0) >= cutoffVotes }.toSet()
    val tie = eliminated.size != impCount
    val crewWin = !tie && eliminated == impostors
    val winners = if (tie) {
        emptySet()
    } else {
        (0 until playerCount).filter { (it in impostors) != crewWin }.toSet()
    }
    val pts = if (tie) 0 else if (crewWin) 1 else impostorWinPoints.coerceAtLeast(1)
    return SecretVoteOutcome(counts, eliminated, crewWin, tie, winners, pts)
}

// --------------------- 6. Stopwatch Impostor ---------------------

enum class StopwatchPhase { SETUP, PLAY, DISCUSSION, VOTE, RESULT }

class StopwatchImpostorSession {
    var phase by mutableStateOf(StopwatchPhase.SETUP)
    var impostorCount by mutableIntStateOf(1)
    var rangeMode by mutableStateOf("medium") // "short" (3-6s) | "medium" (4-10s) | "long" (5-12s)
    var useDecoyTarget by mutableStateOf(true)
    var targetDiffTenths by mutableIntStateOf(20) // ~2.0s decoy offset default
    var totalRounds by mutableIntStateOf(1)
    var currentRound by mutableIntStateOf(1)
    var votingEnabled by mutableStateOf(true)
    var scoringEnabled by mutableStateOf(true)

    var targetMillis by mutableLongStateOf(6200L)
    var impostorTargetMillis by mutableLongStateOf(4200L)
    var impostors by mutableStateOf<Set<Int>>(emptySet())
    var turnIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)
    var stopwatchRunning by mutableStateOf(false)
    var attemptInvalidated by mutableStateOf(false)
    var liveElapsedMs by mutableLongStateOf(0L)
    var recordedTimes by mutableStateOf<Map<Int, Long>>(emptyMap())

    var voteIndex by mutableIntStateOf(0)
    var voteRevealed by mutableStateOf(false)
    var votes by mutableStateOf<List<Int>>(emptyList())
    var outcome by mutableStateOf<SecretVoteOutcome?>(null)

    fun startRound(
        playerCount: Int,
        rng: Random = Random.Default,
        keepMatchProgress: Boolean = false
    ) {
        val count = playerCount.coerceAtLeast(3)
        val maxImp = ((count - 1) / 2).coerceAtLeast(1)
        val safeImp = impostorCount.coerceIn(1, maxImp)
        if (!keepMatchProgress) currentRound = 1
        impostors = (0 until count).shuffled(rng).take(safeImp).toSet()
        val (minTenths, maxTenths) = when (rangeMode) {
            "short" -> 30 to 60
            "long" -> 50 to 120
            else -> 40 to 100
        }
        val crewTenths = rng.nextInt(minTenths, maxTenths + 1)
        targetMillis = crewTenths * 100L
        val diff = targetDiffTenths.coerceIn(12, 30)
        val impTenths = when {
            crewTenths - diff >= minTenths -> crewTenths - diff
            crewTenths + diff <= maxTenths -> crewTenths + diff
            crewTenths > (minTenths + maxTenths) / 2 -> minTenths
            else -> maxTenths
        }
        impostorTargetMillis = impTenths * 100L
        turnIndex = 0
        cardRevealed = false
        stopwatchRunning = false
        attemptInvalidated = false
        liveElapsedMs = 0L
        recordedTimes = emptyMap()
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        outcome = null
        phase = StopwatchPhase.PLAY
    }

    fun startPlayerStopwatch() {
        if (phase != StopwatchPhase.PLAY || !cardRevealed || stopwatchRunning) return
        attemptInvalidated = false
        liveElapsedMs = 0L
        stopwatchRunning = true
    }

    fun advanceStopwatchMs(deltaMs: Long) {
        if (!stopwatchRunning) return
        liveElapsedMs = (liveElapsedMs + deltaMs.coerceAtLeast(0L)).coerceAtMost(30_000L)
    }

    fun invalidateAttemptOnBackground() {
        if (phase == StopwatchPhase.PLAY && stopwatchRunning) {
            stopwatchRunning = false
            liveElapsedMs = 0L
            attemptInvalidated = true
        }
    }

    fun stopAndRecord(playerCount: Int, onDirectAward: ((Set<Int>, Int) -> Unit)? = null) {
        if (phase != StopwatchPhase.PLAY || !stopwatchRunning) return
        stopwatchRunning = false
        val finalMs = liveElapsedMs.coerceAtLeast(100L)
        recordedTimes = recordedTimes + (turnIndex to finalMs)
        cardRevealed = false
        liveElapsedMs = 0L
        attemptInvalidated = false
        if (turnIndex + 1 >= playerCount) {
            if (votingEnabled) {
                phase = StopwatchPhase.DISCUSSION
            } else {
                // Closest crew wins when voting is skipped
                val bestCrew = (0 until playerCount)
                    .filter { it !in impostors }
                    .minByOrNull { deltaMillisFor(it) ?: Long.MAX_VALUE }
                val res = SecretVoteOutcome(
                    counts = emptyMap(),
                    eliminated = emptySet(),
                    crewWin = true,
                    tie = bestCrew == null,
                    winnerIndices = bestCrew?.let { setOf(it) } ?: emptySet(),
                    pointsAwarded = if (scoringEnabled && bestCrew != null) 1 else 0
                )
                outcome = res
                if (res.pointsAwarded > 0 && res.winnerIndices.isNotEmpty()) {
                    onDirectAward?.invoke(res.winnerIndices, res.pointsAwarded)
                }
                phase = StopwatchPhase.RESULT
            }
        } else {
            turnIndex++
        }
    }

    fun beginVoting() {
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        phase = StopwatchPhase.VOTE
    }

    fun castVote(
        targetIndex: Int,
        playerCount: Int,
        onAwardWinners: ((Set<Int>) -> Unit)? = null
    ) {
        if (phase != StopwatchPhase.VOTE || targetIndex == voteIndex || targetIndex !in 0 until playerCount) return
        votes = votes + targetIndex
        voteIndex++
        voteRevealed = false
        if (voteIndex >= playerCount) {
            val res = evaluateSecretVote(votes, playerCount, impostors, impostorWinPoints = 2)
            outcome = res
            if (!res.tie && res.winnerIndices.isNotEmpty()) {
                onAwardWinners?.invoke(res.winnerIndices)
            }
            phase = StopwatchPhase.RESULT
        }
    }

    fun deltaMillisFor(playerIdx: Int): Long? =
        recordedTimes[playerIdx]?.let { abs(it - targetMillis) }

    fun resetToSetup() {
        stopwatchRunning = false
        attemptInvalidated = false
        cardRevealed = false
        phase = StopwatchPhase.SETUP
    }
}

// --------------------- 7. Hot Bomb & 2P Split Duel ---------------------

enum class HotBombPhase { SETUP, ACTIVE, DETONATED }

@Immutable
data class HotBombPrompt(val id: String, val text: String, val group: String)

val hotBombStarterDeck: List<HotBombPrompt> = listOf(
    HotBombPrompt("hb_1", "Fruits you peel", "Food"),
    HotBombPrompt("hb_2", "Malayalam film heroes", "Cinema"),
    HotBombPrompt("hb_3", "Items inside a school bag", "Everyday"),
    HotBombPrompt("hb_4", "Animals faster than a dog", "Nature"),
    HotBombPrompt("hb_5", "Street foods across India", "Food"),
    HotBombPrompt("hb_6", "Things with screens", "Objects"),
    HotBombPrompt("hb_7", "Movies with numbers in the title", "Cinema"),
    HotBombPrompt("hb_8", "Countries starting with B or S", "Places"),
    HotBombPrompt("hb_9", "Jobs that wear uniforms", "Jobs"),
    HotBombPrompt("hb_10", "Reasons to be late", "Fun"),
    HotBombPrompt("hb_11", "Red things at home", "Everyday"),
    HotBombPrompt("hb_12", "Songs people sing at weddings", "Music"),
    HotBombPrompt("hb_13", "Animated movie characters", "Cinema"),
    HotBombPrompt("hb_14", "Vegetables that grow underground", "Nature"),
    HotBombPrompt("hb_15", "Things found at an airport", "Places"),
    HotBombPrompt("hb_16", "Pizza toppings", "Food"),
    HotBombPrompt("hb_17", "Superhero movies", "Cinema"),
    HotBombPrompt("hb_18", "Sports played with a ball", "Sports"),
    HotBombPrompt("hb_19", "Cold desserts", "Food"),
    HotBombPrompt("hb_20", "Things you take to the beach", "Places"),
    HotBombPrompt("hb_21", "Famous directors", "Cinema"),
    HotBombPrompt("hb_22", "Breakfast foods", "Food"),
    HotBombPrompt("hb_23", "Musical instruments", "Music"),
    HotBombPrompt("hb_24", "Excuses for forgetting a homework", "Fun")
)

class HotBombSession {
    var phase by mutableStateOf(HotBombPhase.SETUP)
    var duelMode by mutableStateOf(false)
    var eliminationMode by mutableStateOf(true)
    var livesPerPlayer by mutableIntStateOf(3)
    var categoryFilter by mutableStateOf("All") // "All" | "Food" | "Cinema" | "Everyday"
    var soundOn by mutableStateOf(true)
    var hapticsOn by mutableStateOf(true)
    var minFuseMs by mutableLongStateOf(10_000L)
    var maxFuseMs by mutableLongStateOf(30_000L)

    var totalFuseMs by mutableLongStateOf(16_000L)
    var remainingFuseMs by mutableLongStateOf(16_000L)
    var isRunning by mutableStateOf(false)
    var pausedByLifecycle by mutableStateOf(false)

    var currentPrompt by mutableStateOf<HotBombPrompt?>(null)
    var holderIndex by mutableIntStateOf(0)
    var passCount by mutableIntStateOf(0)
    var duelScoreA by mutableIntStateOf(0)
    var duelScoreB by mutableIntStateOf(0)
    var roundWinnerIndex by mutableIntStateOf(-1)
    var lives by mutableStateOf<Map<Int, Int>>(emptyMap())
    var lastExplodedIndex by mutableIntStateOf(-1)
    private var detonatedOnce = false
    private val passHistory = mutableListOf<Int>()

    val fractionRemaining: Float
        get() = (remainingFuseMs.toFloat() / totalFuseMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

    fun startRound(
        deck: NonRepeatingDeck<HotBombPrompt>,
        playerCount: Int,
        rng: Random = Random.Default,
        keepLives: Boolean = false
    ): Boolean {
        val next = deck.drawNext(rng) ?: return false
        val count = playerCount.coerceAtLeast(2)
        if (!keepLives || lives.size != count) {
            lives = (0 until count).associateWith { livesPerPlayer.coerceIn(1, 5) }
        }
        val alive = (0 until count).filter { (lives[it] ?: 0) > 0 }
        val lo = minFuseMs.coerceAtLeast(4_000L)
        val hi = maxFuseMs.coerceAtLeast(lo + 1_000L)
        val fuse = rng.nextLong(lo, hi + 1L)
        totalFuseMs = fuse
        remainingFuseMs = fuse
        currentPrompt = next
        holderIndex = if (duelMode) rng.nextInt(2) else (alive.randomOrNull(rng) ?: rng.nextInt(count))
        passCount = 0
        passHistory.clear()
        detonatedOnce = false
        lastExplodedIndex = -1
        pausedByLifecycle = false
        isRunning = true
        roundWinnerIndex = -1
        phase = HotBombPhase.ACTIVE
        return true
    }

    fun passBomb(playerCount: Int) {
        if (phase != HotBombPhase.ACTIVE) return
        passHistory.add(holderIndex)
        if (duelMode) {
            holderIndex = (holderIndex + 1) % 2
        } else {
            val count = playerCount.coerceAtLeast(2)
            val alive = if (eliminationMode) {
                (0 until count).filter { (lives[it] ?: 0) > 0 }
            } else emptyList()
            holderIndex = if (alive.size >= 2) {
                val curPos = alive.indexOf(holderIndex)
                alive[(curPos + 1) % alive.size]
            } else {
                (holderIndex + 1) % count
            }
        }
        passCount++
    }

    fun undoLastPass(): Boolean {
        if (phase != HotBombPhase.ACTIVE || passHistory.isEmpty()) return false
        holderIndex = passHistory.removeAt(passHistory.lastIndex)
        passCount = (passCount - 1).coerceAtLeast(0)
        return true
    }

    fun adjustLife(playerIdx: Int, delta: Int, playerCount: Int, onAwardMatchWinner: ((Int) -> Unit)? = null) {
        val current = lives[playerIdx] ?: return
        val updated = (current + delta).coerceIn(0, livesPerPlayer.coerceIn(1, 5))
        lives = lives + (playerIdx to updated)
        if (!duelMode && eliminationMode) {
            val alive = (0 until playerCount).filter { (lives[it] ?: 0) > 0 }
            if (alive.size == 1 && roundWinnerIndex < 0) {
                roundWinnerIndex = alive.single()
                onAwardMatchWinner?.invoke(roundWinnerIndex)
            } else if (alive.size > 1) {
                roundWinnerIndex = -1
            }
        }
    }

    fun pause(fromLifecycle: Boolean = false) {
        if (isRunning) {
            isRunning = false
            pausedByLifecycle = fromLifecycle
        }
    }

    fun resume() {
        if (phase == HotBombPhase.ACTIVE && remainingFuseMs > 0L) {
            pausedByLifecycle = false
            isRunning = true
        }
    }

    fun advanceTimeMs(
        deltaMs: Long,
        onAwardDuelMatchPoint: ((Int) -> Unit)? = null
    ): Boolean {
        if (phase != HotBombPhase.ACTIVE || !isRunning || detonatedOnce) return false
        val next = (remainingFuseMs - deltaMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        remainingFuseMs = next
        if (next == 0L) {
            detonate(onAwardDuelMatchPoint)
            return true
        }
        return false
    }

    fun detonate(onAwardDuelMatchPoint: ((Int) -> Unit)? = null) {
        if (phase != HotBombPhase.ACTIVE || detonatedOnce) return
        detonatedOnce = true
        isRunning = false
        remainingFuseMs = 0L
        lastExplodedIndex = holderIndex
        if (duelMode) {
            if (holderIndex == 0) duelScoreB++ else duelScoreA++
            if (duelScoreA >= 3) {
                roundWinnerIndex = 0
                onAwardDuelMatchPoint?.invoke(0)
            } else if (duelScoreB >= 3) {
                roundWinnerIndex = 1
                onAwardDuelMatchPoint?.invoke(1)
            }
        } else if (eliminationMode && lives.isNotEmpty()) {
            val nextLives = ((lives[holderIndex] ?: 1) - 1).coerceAtLeast(0)
            lives = lives + (holderIndex to nextLives)
            val alive = lives.entries.filter { it.value > 0 }.map { it.key }
            if (alive.size == 1) {
                roundWinnerIndex = alive.single()
                onAwardDuelMatchPoint?.invoke(roundWinnerIndex)
            }
        }
        phase = HotBombPhase.DETONATED
    }

    fun resetDuelScores() {
        duelScoreA = 0
        duelScoreB = 0
        roundWinnerIndex = -1
        lives = emptyMap()
    }

    fun resetToSetup() {
        isRunning = false
        pausedByLifecycle = false
        detonatedOnce = false
        phase = HotBombPhase.SETUP
    }
}

// --------------------- 8. Question & Number Impostor ---------------------

enum class PromptImpostorPhase { SETUP, PASS_ANSWER, DISCUSSION, VOTE, RESULT }

@Immutable
data class PromptPair(
    val id: String,
    val isNumber: Boolean,
    val crewPrompt: String,
    val impostorPrompt: String,
    val crewHintUnit: String = "",
    val category: String = "Fun"
)

val promptImpostorStarterDeck: List<PromptPair> = listOf(
    PromptPair("pi_q1", false, "What food would you eat on a long road trip?", "What food would you eat inside a dark movie theater?", category = "Food"),
    PromptPair("pi_q2", false, "What movie villain actually had a relatable point?", "What fictional hero had the worst fashion sense?", category = "Cinema"),
    PromptPair("pi_q3", false, "What superpower sounds awesome until you have to pay taxes on it?", "What normal hobby suddenly sounds cool in slow motion?", category = "Fun"),
    PromptPair("pi_q4", false, "Name a place you'd never want to hear someone whisper 'Oops'.", "Name a job where singing loudly makes things worse.", category = "Fun"),
    PromptPair("pi_q5", false, "What household chore secretly relaxes you?", "What pointless errand takes way longer than it should?", category = "Everyday"),
    PromptPair("pi_q6", false, "Name an actor who steals every scene they walk into.", "Name a character whose haircut became a cultural meme.", category = "Cinema"),
    PromptPair("pi_q7", false, "Which holiday dish disappears from the table first?", "Which cafe drink has the most absurdly long order name?", category = "Food"),
    PromptPair("pi_q8", false, "What's the worst animal to adopt as an apartment roommate?", "What's the funniest sound to set as an alarm tone?", category = "Fun"),
    PromptPair("pi_q9", false, "Which movie sequel was better than the original?", "Which childhood cartoon still holds up today?", category = "Cinema"),
    PromptPair("pi_q10", false, "What dessert could you eat at midnight without regretting it?", "What breakfast item tastes completely wrong for dinner?", category = "Food"),
    PromptPair("pi_q11", false, "Where is the worst place for your phone battery to hit 1%?", "Where is the easiest place to lose your car keys?", category = "Everyday"),
    PromptPair("pi_q12", false, "What song gets everyone in the car singing out loud?", "What dance move looks hilarious when everyone copies it?", category = "Fun"),
    PromptPair("pi_q13", false, "Which Malayalam or Indian movie ending shocked you most?", "Which blockbuster opening scene had you hooked immediately?", category = "Cinema"),
    PromptPair("pi_q14", false, "What snack do you never share with friends?", "What dip or sauce goes with almost everything?", category = "Food"),
    PromptPair("pi_n1", true, "Hours: How long is the ideal Sunday afternoon nap? (0–12)", "Hours: How long is an unforgettable road-trip playlist? (0–12)", "h", "Everyday"),
    PromptPair("pi_n2", true, "Scale 1–10: How spicy do you prefer authentic biryani?", "Scale 1–10: How dramatic is your reaction to spoilers?", "/10", "Food"),
    PromptPair("pi_n3", true, "Minutes: How early should you reach a movie theater before previews?", "Minutes: How long can a group spend just picking a restaurant?", "min", "Cinema"),
    PromptPair("pi_n4", true, "Number 0–20: How many unread group chats do you check tonight?", "Number 0–20: How many browser tabs are open on your phone right now?", "tabs", "Everyday"),
    PromptPair("pi_n5", true, "Scale 1–10: How well would this squad survive a zombie blackout?", "Scale 1–10: How loud does this room get during board games?", "/10", "Fun"),
    PromptPair("pi_n6", true, "Percentage 0–100: Chance you finish popcorn before the title card?", "Percentage 0–100: Chance you cry at an animated Pixar scene?", "%", "Cinema")
)

class PromptImpostorSession {
    var phase by mutableStateOf(PromptImpostorPhase.SETUP)
    var modeFilter by mutableStateOf("all") // "all" | "questions" | "numbers"
    var categoryFilter by mutableStateOf("All") // "All" | "Food" | "Cinema" | "Everyday" | "Fun"
    var impostorCount by mutableIntStateOf(1)
    var totalRounds by mutableIntStateOf(1)
    var currentRound by mutableIntStateOf(1)
    var discussionSeconds by mutableIntStateOf(60) // 0 = untimed, 45 / 60 / 90
    val discussionTimer = PartyRoundTimer(60)
    var scoringEnabled by mutableStateOf(true)
    var hostLedAloud by mutableStateOf(false)

    var activePair by mutableStateOf<PromptPair?>(null)
    var impostors by mutableStateOf<Set<Int>>(emptySet())
    var passIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)
    var answers by mutableStateOf<Map<Int, String>>(emptyMap())

    var voteIndex by mutableIntStateOf(0)
    var voteRevealed by mutableStateOf(false)
    var votes by mutableStateOf<List<Int>>(emptyList())
    var outcome by mutableStateOf<SecretVoteOutcome?>(null)

    fun startRound(
        pool: NonRepeatingDeck<PromptPair>,
        playerCount: Int,
        rng: Random = Random.Default,
        keepMatchProgress: Boolean = false
    ): Boolean {
        val next = pool.drawNext(rng) ?: return false
        val count = playerCount.coerceAtLeast(3)
        val maxImp = ((count - 1) / 2).coerceAtLeast(1)
        if (!keepMatchProgress) currentRound = 1
        impostors = (0 until count).shuffled(rng).take(impostorCount.coerceIn(1, maxImp)).toSet()
        activePair = next
        passIndex = 0
        cardRevealed = false
        answers = emptyMap()
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        outcome = null
        discussionTimer.stop()
        phase = PromptImpostorPhase.PASS_ANSWER
        return true
    }

    fun submitAnswer(answerText: String, playerCount: Int) {
        if (phase != PromptImpostorPhase.PASS_ANSWER || !cardRevealed) return
        val clean = if (hostLedAloud) "Spoken aloud" else answerText.trim().take(80)
        if (clean.isBlank()) return
        answers = answers + (passIndex to clean)
        cardRevealed = false
        if (passIndex + 1 >= playerCount) {
            if (discussionSeconds > 0) discussionTimer.start(discussionSeconds) else discussionTimer.stop()
            phase = PromptImpostorPhase.DISCUSSION
        } else {
            passIndex++
        }
    }

    fun beginVoting() {
        discussionTimer.stop()
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        phase = PromptImpostorPhase.VOTE
    }

    fun castVote(
        targetIndex: Int,
        playerCount: Int,
        onAwardWinners: ((Set<Int>) -> Unit)? = null
    ) {
        if (phase != PromptImpostorPhase.VOTE || targetIndex == voteIndex || targetIndex !in 0 until playerCount) return
        votes = votes + targetIndex
        voteIndex++
        voteRevealed = false
        if (voteIndex >= playerCount) {
            val res = evaluateSecretVote(votes, playerCount, impostors, impostorWinPoints = 2)
            outcome = res
            if (scoringEnabled && !res.tie && res.winnerIndices.isNotEmpty()) {
                onAwardWinners?.invoke(res.winnerIndices)
            }
            phase = PromptImpostorPhase.RESULT
        }
    }

    fun resetToSetup() {
        discussionTimer.stop()
        cardRevealed = false
        phase = PromptImpostorPhase.SETUP
    }
}

// --------------------- 9. Fact or Fiction ---------------------

enum class FactFictionPhase { SETUP, REVEAL, DISCUSSION, VOTE, RESULT }

@Immutable
data class TriviaFactCard(val id: String, val topic: String, val fact: String)

val factFictionStarterDeck: List<TriviaFactCard> = listOf(
    TriviaFactCard("ff_1", "Marine Life", "Octopuses have three hearts, nine brains, and blue copper-based blood."),
    TriviaFactCard("ff_2", "Food History", "Honey found in ancient Egyptian tombs is still chemically edible thousands of years later."),
    TriviaFactCard("ff_3", "Cinema", "The iconic green Matrix falling code is made of scanned Japanese sushi cookbook characters."),
    TriviaFactCard("ff_4", "Botany", "Botanically, bananas are classified as berries while strawberries are not."),
    TriviaFactCard("ff_5", "Astronomy", "A single day on Venus lasts longer than a full Venusian year around the Sun."),
    TriviaFactCard("ff_6", "Animal Kingdom", "Wombats produce cube-shaped droppings so they don't roll away off rocks."),
    TriviaFactCard("ff_7", "Engineering", "The Eiffel Tower grows up to 15 centimeters taller during hot summer expansion."),
    TriviaFactCard("ff_8", "Sound & Music", "The first movie sound of a dinosaur roar in Jurassic Park mixed tortoise, koala, and whale recordings."),
    TriviaFactCard("ff_9", "Ocean", "Sharks existed on Earth earlier than both trees and the rings of Saturn."),
    TriviaFactCard("ff_10", "Aviation", "Commercial airplane cabins compress air and humidity lower than the Sahara Desert."),
    TriviaFactCard("ff_11", "Language", "The word 'quarantine' derives from Venetian 'quaranta giorni' meaning 40 days."),
    TriviaFactCard("ff_12", "Geography", "France shares its longest land border not with a European neighbor, but with Brazil."),
    TriviaFactCard("ff_13", "Animation", "Toy Story 2 was almost completely deleted in 1998 until a technical director's home backup saved it."),
    TriviaFactCard("ff_14", "Invention", "Nintendo was founded in 1889 in Kyoto as a handmade playing-card company.")
)

class FactFictionSession {
    var phase by mutableStateOf(FactFictionPhase.SETUP)
    var impostorCount by mutableIntStateOf(1)
    var activeCard by mutableStateOf<TriviaFactCard?>(null)
    var impostors by mutableStateOf<Set<Int>>(emptySet())
    var revealIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)

    var voteIndex by mutableIntStateOf(0)
    var voteRevealed by mutableStateOf(false)
    var votes by mutableStateOf<List<Int>>(emptyList())
    var outcome by mutableStateOf<SecretVoteOutcome?>(null)

    fun startRound(
        deck: NonRepeatingDeck<TriviaFactCard>,
        playerCount: Int,
        rng: Random = Random.Default
    ): Boolean {
        val next = deck.drawNext(rng) ?: return false
        val count = playerCount.coerceAtLeast(3)
        val maxImp = ((count - 1) / 2).coerceAtLeast(1)
        impostors = (0 until count).shuffled(rng).take(impostorCount.coerceIn(1, maxImp)).toSet()
        activeCard = next
        revealIndex = 0
        cardRevealed = false
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        outcome = null
        phase = FactFictionPhase.REVEAL
        return true
    }

    fun nextReveal(playerCount: Int) {
        if (phase != FactFictionPhase.REVEAL) return
        cardRevealed = false
        if (revealIndex + 1 >= playerCount) {
            phase = FactFictionPhase.DISCUSSION
        } else {
            revealIndex++
        }
    }

    fun beginVoting() {
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        phase = FactFictionPhase.VOTE
    }

    fun castVote(
        targetIndex: Int,
        playerCount: Int,
        onAwardWinners: ((Set<Int>) -> Unit)? = null
    ) {
        if (phase != FactFictionPhase.VOTE || targetIndex == voteIndex || targetIndex !in 0 until playerCount) return
        votes = votes + targetIndex
        voteIndex++
        voteRevealed = false
        if (voteIndex >= playerCount) {
            val res = evaluateSecretVote(votes, playerCount, impostors)
            outcome = res
            if (!res.tie && res.winnerIndices.isNotEmpty()) {
                onAwardWinners?.invoke(res.winnerIndices)
            }
            phase = FactFictionPhase.RESULT
        }
    }

    fun resetToSetup() {
        cardRevealed = false
        phase = FactFictionPhase.SETUP
    }
}

// --------------------- 10. Wrong Answers Only ---------------------

enum class WrongAnswersPhase { SETUP, PLAYING, SUMMARY }

@Immutable
data class WrongQuestionItem(val prompt: String, val difficulty: String)

val wrongAnswersItemsDeck: List<WrongQuestionItem> = listOf(
    WrongQuestionItem("What color is a ripe banana?", "easy"),
    WrongQuestionItem("What color is fresh green grass?", "easy"),
    WrongQuestionItem("How many wheels does a standard bicycle have?", "easy"),
    WrongQuestionItem("What animal barks and chases mail carriers?", "easy"),
    WrongQuestionItem("What falls from rain clouds?", "easy"),
    WrongQuestionItem("What planet do humans live on?", "easy"),
    WrongQuestionItem("How many months are in a calendar year?", "easy"),
    WrongQuestionItem("What melts when ice gets warm?", "easy"),
    WrongQuestionItem("What fruit gives orange juice?", "easy"),
    WrongQuestionItem("What vehicle flies passengers across oceans?", "easy"),
    WrongQuestionItem("What tool do you hammer nails with?", "easy"),
    WrongQuestionItem("Which season usually comes after winter?", "easy"),
    WrongQuestionItem("What shape has three sides?", "easy"),
    WrongQuestionItem("What footwear do people tie with shoelaces?", "easy"),
    WrongQuestionItem("Which utensil do people eat soup with?", "easy"),
    WrongQuestionItem("What freezes in an ice tray?", "easy"),
    WrongQuestionItem("What big white bear lives in the Arctic?", "easy"),
    WrongQuestionItem("How many fingers are on one typical hand?", "easy"),
    WrongQuestionItem("What lights up the daytime sky?", "easy"),
    WrongQuestionItem("Which small rodent loves cheese in cartoons?", "easy"),
    WrongQuestionItem("Who directed Jurassic Park?", "cinema"),
    WrongQuestionItem("Which giant ship hit an iceberg in Titanic?", "cinema"),
    WrongQuestionItem("What beverage is brewed from roasted coffee beans?", "standard"),
    WrongQuestionItem("What sport uses hoops and a bouncing orange ball?", "standard"),
    WrongQuestionItem("Which organ pumps blood around the body?", "standard"),
    WrongQuestionItem("Which holiday uses wrapped gifts on December 25?", "standard"),
    WrongQuestionItem("What superpower does Spider-Man shoot from his wrists?", "cinema"),
    WrongQuestionItem("Which icy animated queen sings Let It Go?", "cinema"),
    WrongQuestionItem("What number comes right after nine?", "easy"),
    WrongQuestionItem("What cold white stuff falls during a snowstorm?", "easy")
)

val wrongAnswersStarterDeck: List<String> = wrongAnswersItemsDeck.map { it.prompt }

private data class WrongAnswersSnapshot(
    val active: List<Int>,
    val eliminated: List<Int>,
    val lives: Map<Int, Int>,
    val roundScores: Map<Int, Int>,
    val turnPos: Int,
    val prompt: String?,
    val validCount: Int
)

class WrongAnswersSession {
    var phase by mutableStateOf(WrongAnswersPhase.SETUP)
    var turnSeconds by mutableIntStateOf(4)
    var livesPerPlayer by mutableIntStateOf(3)
    var casualMode by mutableStateOf(false)
    var difficulty by mutableStateOf("all") // "all" | "easy" | "cinema"
    val timer = PartyRoundTimer(4)

    var activePlayerIndices by mutableStateOf<List<Int>>(emptyList())
    var eliminatedIndices by mutableStateOf<List<Int>>(emptyList())
    var lives by mutableStateOf<Map<Int, Int>>(emptyMap())
    var casualScores by mutableStateOf<Map<Int, Int>>(emptyMap())
    var currentTurnPos by mutableIntStateOf(0)
    var currentPrompt by mutableStateOf<String?>(null)
    var validWrongCount by mutableIntStateOf(0)
    var winnerIndex by mutableIntStateOf(-1)
    private var lastSnapshot: WrongAnswersSnapshot? = null

    val currentPlayerIndex: Int
        get() = activePlayerIndices.getOrNull(currentTurnPos) ?: 0

    fun canUndo(): Boolean = lastSnapshot != null && phase == WrongAnswersPhase.PLAYING

    fun startRound(
        playerCount: Int,
        deck: NonRepeatingDeck<String>,
        rng: Random = Random.Default
    ): Boolean {
        if (playerCount < 2) return false
        val prompt = deck.drawNext(rng) ?: return false
        activePlayerIndices = (0 until playerCount).toList()
        eliminatedIndices = emptyList()
        lives = (0 until playerCount).associateWith { livesPerPlayer.coerceIn(1, 5) }
        casualScores = emptyMap()
        currentTurnPos = 0
        validWrongCount = 0
        winnerIndex = -1
        lastSnapshot = null
        currentPrompt = prompt
        timer.start(turnSeconds)
        phase = WrongAnswersPhase.PLAYING
        return true
    }

    private fun saveSnapshot() {
        lastSnapshot = WrongAnswersSnapshot(
            active = activePlayerIndices,
            eliminated = eliminatedIndices,
            lives = lives,
            roundScores = casualScores,
            turnPos = currentTurnPos,
            prompt = currentPrompt,
            validCount = validWrongCount
        )
    }

    fun markWrongAccepted(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != WrongAnswersPhase.PLAYING || activePlayerIndices.isEmpty()) return
        saveSnapshot()
        if (casualMode) {
            val cur = currentPlayerIndex
            casualScores = casualScores + (cur to (casualScores[cur] ?: 0) + 1)
        }
        validWrongCount++
        currentTurnPos = (currentTurnPos + 1) % activePlayerIndices.size
        currentPrompt = deck.drawNext(rng) ?: currentPrompt
        timer.start(turnSeconds)
    }

    fun skipPrompt(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != WrongAnswersPhase.PLAYING) return
        currentPrompt = deck.drawNext(rng) ?: currentPrompt
        timer.start(turnSeconds)
    }

    fun recordTurnMissOrOut(
        deck: NonRepeatingDeck<String>,
        rng: Random = Random.Default,
        onAwardWinner: ((Int) -> Unit)? = null
    ) {
        if (phase != WrongAnswersPhase.PLAYING || activePlayerIndices.isEmpty()) return
        if (casualMode) {
            saveSnapshot()
            currentTurnPos = (currentTurnPos + 1) % activePlayerIndices.size
            currentPrompt = deck.drawNext(rng) ?: currentPrompt
            timer.start(turnSeconds)
            return
        }
        val cur = currentPlayerIndex
        val remLives = (lives[cur] ?: 1) - 1
        if (remLives > 0) {
            saveSnapshot()
            lives = lives + (cur to remLives)
            currentTurnPos = (currentTurnPos + 1) % activePlayerIndices.size
            currentPrompt = deck.drawNext(rng) ?: currentPrompt
            timer.start(turnSeconds)
        } else {
            lives = lives + (cur to 0)
            markCurrentPlayerOut(deck, rng, onAwardWinner)
        }
    }

    fun undoLastTurn(): Boolean {
        val snap = lastSnapshot ?: return false
        if (phase != WrongAnswersPhase.PLAYING) return false
        activePlayerIndices = snap.active
        eliminatedIndices = snap.eliminated
        lives = snap.lives
        casualScores = snap.roundScores
        currentTurnPos = snap.turnPos
        currentPrompt = snap.prompt
        validWrongCount = snap.validCount
        lastSnapshot = null
        timer.start(turnSeconds)
        return true
    }

    fun endCasualOrManualGame(onAwardWinner: ((Int) -> Unit)? = null) {
        if (phase != WrongAnswersPhase.PLAYING) return
        timer.stop()
        val best = if (casualMode) {
            casualScores.maxByOrNull { it.value }?.key ?: currentPlayerIndex
        } else {
            activePlayerIndices.maxByOrNull { lives[it] ?: 0 } ?: 0
        }
        winnerIndex = best
        onAwardWinner?.invoke(best)
        phase = WrongAnswersPhase.SUMMARY
    }

    fun markCurrentPlayerOut(
        deck: NonRepeatingDeck<String>,
        rng: Random = Random.Default,
        onAwardWinner: ((Int) -> Unit)? = null
    ) {
        if (phase != WrongAnswersPhase.PLAYING || activePlayerIndices.isEmpty()) return
        saveSnapshot()
        val out = currentPlayerIndex
        lives = lives + (out to 0)
        val remaining = activePlayerIndices.filterIndexed { idx, _ -> idx != currentTurnPos }
        eliminatedIndices = eliminatedIndices + out
        activePlayerIndices = remaining
        if (remaining.size <= 1) {
            timer.stop()
            val winner = remaining.firstOrNull() ?: out
            winnerIndex = winner
            onAwardWinner?.invoke(winner)
            phase = WrongAnswersPhase.SUMMARY
        } else {
            currentTurnPos %= remaining.size
            currentPrompt = deck.drawNext(rng) ?: currentPrompt
            timer.start(turnSeconds)
        }
    }

    fun resetToSetup() {
        timer.stop()
        lastSnapshot = null
        phase = WrongAnswersPhase.SETUP
    }
}

// --------------------- 14. Don't Say the Same ---------------------

enum class DontSaySamePhase { SETUP, COUNTDOWN, MARK, RESULT }

@Immutable
data class DontSaySamePrompt(val id: String, val text: String, val group: String)

val dontSaySameStarterDeck: List<DontSaySamePrompt> = listOf(
    DontSaySamePrompt("dss_g1", "Fruits with seeds", "General"),
    DontSaySamePrompt("dss_g2", "Things found in a kitchen", "General"),
    DontSaySamePrompt("dss_g3", "Ice cream flavors", "General"),
    DontSaySamePrompt("dss_g4", "Animals you see at a zoo", "General"),
    DontSaySamePrompt("dss_g5", "Breakfast foods", "General"),
    DontSaySamePrompt("dss_g6", "School subjects", "General"),
    DontSaySamePrompt("dss_g7", "Sports played with a ball", "General"),
    DontSaySamePrompt("dss_g8", "Colors in a rainbow", "General"),
    DontSaySamePrompt("dss_g9", "Items inside a backpack", "General"),
    DontSaySamePrompt("dss_g10", "Winter clothing items", "General"),
    DontSaySamePrompt("dss_g11", "Musical instruments", "General"),
    DontSaySamePrompt("dss_g12", "Months of the year", "General"),
    DontSaySamePrompt("dss_g13", "Pizza toppings", "General"),
    DontSaySamePrompt("dss_g14", "Indian street foods", "General"),
    DontSaySamePrompt("dss_g15", "Modes of city transport", "General"),
    DontSaySamePrompt("dss_m1", "Iconic movie villains", "Movies"),
    DontSaySamePrompt("dss_m2", "Superhero movies", "Movies"),
    DontSaySamePrompt("dss_m3", "Animated Pixar or Disney movies", "Movies"),
    DontSaySamePrompt("dss_m4", "Christopher Nolan films", "Movies"),
    DontSaySamePrompt("dss_m5", "Movies set in outer space", "Movies"),
    DontSaySamePrompt("dss_m6", "Oscar Best Picture winners", "Movies"),
    DontSaySamePrompt("dss_m7", "Famous Bollywood blockbusters", "Movies"),
    DontSaySamePrompt("dss_m8", "Time-travel movies", "Movies"),
    DontSaySamePrompt("dss_ml1", "Malayalam films starring Mohanlal", "Malayalam Cinema"),
    DontSaySamePrompt("dss_ml2", "Malayalam films starring Mammootty", "Malayalam Cinema"),
    DontSaySamePrompt("dss_ml3", "Recent Malayalam hit films (2020s)", "Malayalam Cinema"),
    DontSaySamePrompt("dss_ml4", "Iconic Malayalam comedy films", "Malayalam Cinema"),
    DontSaySamePrompt("dss_ml5", "Malayalam thriller movies", "Malayalam Cinema"),
    DontSaySamePrompt("dss_ml6", "Films starring Fahadh Faasil", "Malayalam Cinema")
)

private data class DontSaySameSnapshot(
    val lives: Map<Int, Int>,
    val scores: Map<Int, Int>,
    val selectedMatchers: Set<Int>,
    val prompt: DontSaySamePrompt?,
    val roundNumber: Int
)

class DontSaySameSession {
    var phase by mutableStateOf(DontSaySamePhase.SETUP)
    var livesPerPlayer by mutableIntStateOf(3)
    var thinkSeconds by mutableIntStateOf(5)
    var casualMode by mutableStateOf(false)
    var categoryGroup by mutableStateOf("all") // "all" | "General" | "Movies" | "Malayalam Cinema"

    var lives by mutableStateOf<Map<Int, Int>>(emptyMap())
    var casualScores by mutableStateOf<Map<Int, Int>>(emptyMap())
    var currentPrompt by mutableStateOf<DontSaySamePrompt?>(null)
    var thinkSecondsLeft by mutableIntStateOf(5)
    var pulseCount by mutableIntStateOf(3) // 3 -> 2 -> 1 -> 0 (SHOUT!)
    var selectedMatchers by mutableStateOf<Set<Int>>(emptySet())
    var roundNumber by mutableIntStateOf(1)
    var winnerIndices by mutableStateOf<Set<Int>>(emptySet())
    var simultaneousTie by mutableStateOf(false)
    private var undoSnapshot: DontSaySameSnapshot? = null

    fun canUndo(): Boolean = undoSnapshot != null && (phase == DontSaySamePhase.MARK || phase == DontSaySamePhase.COUNTDOWN)

    fun startMatch(
        playerCount: Int,
        deck: NonRepeatingDeck<DontSaySamePrompt>,
        rng: Random = Random.Default
    ): Boolean {
        if (playerCount < 2) return false
        val first = deck.drawNext(rng) ?: return false
        lives = (0 until playerCount).associateWith { livesPerPlayer.coerceIn(1, 5) }
        casualScores = (0 until playerCount).associateWith { 0 }
        currentPrompt = first
        roundNumber = 1
        winnerIndices = emptySet()
        simultaneousTie = false
        undoSnapshot = null
        beginCountdownStep()
        return true
    }

    private fun beginCountdownStep() {
        selectedMatchers = emptySet()
        thinkSecondsLeft = thinkSeconds.coerceIn(2, 10)
        pulseCount = 3
        phase = DontSaySamePhase.COUNTDOWN
    }

    fun skipToMark() {
        if (phase == DontSaySamePhase.COUNTDOWN) {
            phase = DontSaySamePhase.MARK
        }
    }

    fun toggleMatchPlayer(playerIdx: Int) {
        if (phase != DontSaySamePhase.MARK) return
        if (!casualMode && (lives[playerIdx] ?: 0) <= 0) return
        selectedMatchers = if (playerIdx in selectedMatchers) selectedMatchers - playerIdx else selectedMatchers + playerIdx
    }

    fun aliveIndices(playerCount: Int): List<Int> =
        if (casualMode) (0 until playerCount).toList() else (0 until playerCount).filter { (lives[it] ?: 0) > 0 }

    fun applyMatchesAndAdvance(
        playerCount: Int,
        deck: NonRepeatingDeck<DontSaySamePrompt>,
        rng: Random = Random.Default,
        onAwardWinner: ((Set<Int>) -> Unit)? = null
    ) {
        if (phase != DontSaySamePhase.MARK) return
        undoSnapshot = DontSaySameSnapshot(
            lives = lives,
            scores = casualScores,
            selectedMatchers = selectedMatchers,
            prompt = currentPrompt,
            roundNumber = roundNumber
        )
        if (casualMode) {
            val nextScores = casualScores.toMutableMap()
            (0 until playerCount).forEach { i ->
                if (i !in selectedMatchers) {
                    nextScores[i] = (nextScores[i] ?: 0) + 1
                }
            }
            casualScores = nextScores
            roundNumber++
            currentPrompt = deck.drawNext(rng) ?: currentPrompt
            beginCountdownStep()
            return
        }

        val nextLives = lives.toMutableMap()
        selectedMatchers.forEach { idx ->
            val cur = nextLives[idx] ?: 0
            if (cur > 0) nextLives[idx] = cur - 1
        }
        lives = nextLives
        val remaining = (0 until playerCount).filter { (lives[it] ?: 0) > 0 }
        when {
            remaining.size == 1 -> {
                winnerIndices = setOf(remaining.single())
                simultaneousTie = false
                onAwardWinner?.invoke(winnerIndices)
                phase = DontSaySamePhase.RESULT
            }
            remaining.isEmpty() -> {
                winnerIndices = emptySet()
                simultaneousTie = true
                phase = DontSaySamePhase.RESULT
            }
            else -> {
                roundNumber++
                currentPrompt = deck.drawNext(rng) ?: currentPrompt
                beginCountdownStep()
            }
        }
    }

    fun undoLastMark(): Boolean {
        val snap = undoSnapshot ?: return false
        lives = snap.lives
        casualScores = snap.scores
        selectedMatchers = snap.selectedMatchers
        currentPrompt = snap.prompt
        roundNumber = snap.roundNumber
        undoSnapshot = null
        phase = DontSaySamePhase.MARK
        return true
    }

    fun finishCasualGame(playerCount: Int, onAwardWinner: ((Set<Int>) -> Unit)? = null) {
        val bestScore = casualScores.values.maxOrNull() ?: 0
        val tops = (0 until playerCount).filter { (casualScores[it] ?: 0) == bestScore }.toSet()
        simultaneousTie = tops.size > 1
        winnerIndices = if (simultaneousTie) emptySet() else tops
        if (winnerIndices.isNotEmpty()) onAwardWinner?.invoke(winnerIndices)
        phase = DontSaySamePhase.RESULT
    }

    fun resetToSetup() {
        undoSnapshot = null
        phase = DontSaySamePhase.SETUP
    }
}

// --------------------- 15. Two Truths and a Lie ---------------------

enum class TwoTruthsPhase { SETUP, STORYTELLER_INPUT, DISCUSSION, VOTE, RESULT }

val twoTruthsIdeaStarters: List<String> = listOf(
    "A childhood habit, a hidden talent, or a weird food combo",
    "A place you've traveled, a movie you saw in theaters, or an animal encounter",
    "A celebrity sighting, an injury story, or a language skill"
)

class TwoTruthsSession {
    var phase by mutableStateOf(TwoTruthsPhase.SETUP)
    var casualMode by mutableStateOf(false)
    var totalRounds by mutableIntStateOf(3)
    var discussionSeconds by mutableIntStateOf(0) // 0 = untimed, 45 / 60
    var showIdeaPrompts by mutableStateOf(true)
    val discussionTimer = PartyRoundTimer(45)

    var storytellerIndex by mutableIntStateOf(0)
    var currentRound by mutableIntStateOf(1)
    var inputRevealed by mutableStateOf(false)
    var statements by mutableStateOf<List<String>>(listOf("", "", ""))
    var lieIndex by mutableIntStateOf(2) // 0..2 private during discussion/vote

    var voteOrder by mutableStateOf<List<Int>>(emptyList())
    var voteCursor by mutableIntStateOf(0)
    var voterRevealed by mutableStateOf(false)
    var votes by mutableStateOf<Map<Int, Int>>(emptyMap()) // playerIdx -> 0..2
    var correctVoterIndices by mutableStateOf<Set<Int>>(emptySet())
    var storytellerEarnedPoint by mutableStateOf(false)

    val activeVoterIndex: Int?
        get() = voteOrder.getOrNull(voteCursor)

    fun startMatch(playerCount: Int, startIndex: Int = 0) {
        if (playerCount < 2) return
        currentRound = 1
        storytellerIndex = startIndex % playerCount
        prepareStorytellerTurn(playerCount)
    }

    private fun prepareStorytellerTurn(playerCount: Int) {
        inputRevealed = false
        statements = listOf("", "", "")
        lieIndex = 2
        voteOrder = (0 until playerCount).filter { it != storytellerIndex }
        voteCursor = 0
        voterRevealed = false
        votes = emptyMap()
        correctVoterIndices = emptySet()
        storytellerEarnedPoint = false
        discussionTimer.stop()
        phase = TwoTruthsPhase.STORYTELLER_INPUT
    }

    fun lockStatements(s1: String, s2: String, s3: String, lieIdx: Int): Boolean {
        if (phase != TwoTruthsPhase.STORYTELLER_INPUT || !inputRevealed) return false
        val cleaned = listOf(s1.trim().take(120), s2.trim().take(120), s3.trim().take(120))
        if (cleaned.any { it.isBlank() } || lieIdx !in 0..2) return false
        statements = cleaned
        lieIndex = lieIdx
        inputRevealed = false
        if (discussionSeconds > 0) discussionTimer.start(discussionSeconds) else discussionTimer.stop()
        phase = TwoTruthsPhase.DISCUSSION
        return true
    }

    fun skipStorytellerTurn(playerCount: Int) {
        if (playerCount < 2) return
        storytellerIndex = (storytellerIndex + 1) % playerCount
        prepareStorytellerTurn(playerCount)
    }

    fun beginVoting(playerCount: Int) {
        discussionTimer.stop()
        voteOrder = (0 until playerCount).filter { it != storytellerIndex }
        voteCursor = 0
        voterRevealed = false
        votes = emptyMap()
        phase = TwoTruthsPhase.VOTE
    }

    fun castLieVote(
        choiceIdx: Int,
        onAwardPoints: ((Set<Int>) -> Unit)? = null
    ) {
        if (phase != TwoTruthsPhase.VOTE || !voterRevealed || choiceIdx !in 0..2) return
        val voter = activeVoterIndex ?: return
        if (voter == storytellerIndex) return
        votes = votes + (voter to choiceIdx)
        voterRevealed = false
        voteCursor++
        if (voteCursor >= voteOrder.size) {
            val winners = voteOrder.filter { votes[it] == lieIndex }.toSet()
            correctVoterIndices = winners
            val eligibleCount = voteOrder.size
            storytellerEarnedPoint = !casualMode && eligibleCount > 0 && (winners.size * 2 < eligibleCount)
            if (!casualMode) {
                val toAward = buildSet {
                    addAll(winners)
                    if (storytellerEarnedPoint) add(storytellerIndex)
                }
                if (toAward.isNotEmpty()) onAwardPoints?.invoke(toAward)
            }
            phase = TwoTruthsPhase.RESULT
        }
    }

    fun advanceNextRound(playerCount: Int) {
        // Erase personal statements immediately so nothing lingers
        statements = listOf("", "", "")
        if (currentRound < totalRounds && playerCount >= 2) {
            currentRound++
            storytellerIndex = (storytellerIndex + 1) % playerCount
            prepareStorytellerTurn(playerCount)
        } else {
            resetToSetup()
        }
    }

    fun resetToSetup() {
        discussionTimer.stop()
        statements = listOf("", "", "")
        inputRevealed = false
        voterRevealed = false
        phase = TwoTruthsPhase.SETUP
    }
}

// --------------------- 11. Prove It! (Name Bid) ---------------------

enum class ProveItPhase { BIDDING, PROVING, RESULT }

@Immutable
data class ProveItTopic(val prompt: String, val group: String)

val proveItItemsDeck: List<ProveItTopic> = listOf(
    ProveItTopic("Malayalam films released since 2010", "Movies"),
    ProveItTopic("Pixar or Disney animated features", "Movies"),
    ProveItTopic("Villains in superhero movies", "Movies"),
    ProveItTopic("Sci-fi films set in space", "Movies"),
    ProveItTopic("Famous comedy duos or actors", "Movies"),
    ProveItTopic("Oscar Best Picture winners", "Movies"),
    ProveItTopic("Toppings on a loaded pizza", "General"),
    ProveItTopic("Indian street foods", "General"),
    ProveItTopic("Animals you can spot at a zoo", "General"),
    ProveItTopic("European capital cities", "General"),
    ProveItTopic("Things inside a backpack", "General"),
    ProveItTopic("Car brands on the road today", "General"),
    ProveItTopic("Fruits with seeds or pits", "General"),
    ProveItTopic("Sports in the Summer Olympics", "General"),
    ProveItTopic("Musical instruments in an orchestra", "General"),
    ProveItTopic("Appetizers on a restaurant menu", "General"),
    ProveItTopic("Things found in a kitchen drawer", "General")
)

val proveItStarterDeck: List<String> = proveItItemsDeck.map { it.prompt }

class ProveItSession {
    var phase by mutableStateOf(ProveItPhase.BIDDING)
    var durationSeconds by mutableIntStateOf(30)
    var timer = PartyRoundTimer(30)

    var challengerIndex by mutableIntStateOf(0)
    var defenderIndex by mutableIntStateOf(1)
    var targetBid by mutableIntStateOf(6)
    var maxBidCap by mutableIntStateOf(15)
    var targetMatchScore by mutableIntStateOf(5)
    var categoryFilter by mutableStateOf("All") // "All" | "Movies" | "General"
    var namedCount by mutableIntStateOf(0)
    var currentTopic by mutableStateOf("")
    var challengeWon by mutableStateOf(false)
    var matchScores by mutableStateOf<Map<Int, Int>>(emptyMap())
    var awardedWinnerIndex by mutableIntStateOf(-1)
    var matchChampIndex by mutableIntStateOf(-1)

    fun drawTopic(deck: NonRepeatingDeck<String>, rng: Random = Random.Default): Boolean {
        val next = deck.drawNext(rng) ?: return false
        currentTopic = next
        return true
    }

    fun raiseBid(playerCount: Int): Boolean {
        if (phase != ProveItPhase.BIDDING || targetBid >= maxBidCap) return false
        defenderIndex = challengerIndex
        if (playerCount > 1) {
            challengerIndex = (challengerIndex + 1) % playerCount
        }
        targetBid = (targetBid + 1).coerceIn(1, maxBidCap)
        return true
    }

    fun adjustBid(delta: Int) {
        if (phase != ProveItPhase.BIDDING) return
        targetBid = (targetBid + delta).coerceIn(1, maxBidCap)
    }

    fun startProving(playerCount: Int = 2) {
        if (currentTopic.isBlank() || targetBid <= 0) return
        if (playerCount > 1 && defenderIndex == challengerIndex) {
            defenderIndex = (challengerIndex + 1) % playerCount
        }
        namedCount = 0
        challengeWon = false
        awardedWinnerIndex = -1
        timer.start(durationSeconds)
        phase = ProveItPhase.PROVING
    }

    fun incrementNamed(onAwardPoint: ((Int) -> Unit)? = null) {
        if (phase != ProveItPhase.PROVING) return
        namedCount++
        if (namedCount >= targetBid) {
            timer.stop()
            challengeWon = true
            awardedWinnerIndex = challengerIndex
            val nextScore = (matchScores[challengerIndex] ?: 0) + 1
            matchScores = matchScores + (challengerIndex to nextScore)
            if (nextScore >= targetMatchScore) matchChampIndex = challengerIndex
            onAwardPoint?.invoke(challengerIndex)
            phase = ProveItPhase.RESULT
        }
    }

    fun decrementNamed() {
        if (phase != ProveItPhase.PROVING) return
        namedCount = (namedCount - 1).coerceAtLeast(0)
    }

    fun failChallenge(onAwardChallenger: ((Int) -> Unit)? = null) {
        if (phase != ProveItPhase.PROVING) return
        timer.stop()
        challengeWon = false
        val opp = defenderIndex
        if (opp != challengerIndex && opp >= 0) {
            awardedWinnerIndex = opp
            val nextScore = (matchScores[opp] ?: 0) + 1
            matchScores = matchScores + (opp to nextScore)
            if (nextScore >= targetMatchScore) matchChampIndex = opp
            onAwardChallenger?.invoke(opp)
        }
        phase = ProveItPhase.RESULT
    }

    fun nextRound(playerCount: Int, deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (matchChampIndex >= 0) {
            matchScores = emptyMap()
            matchChampIndex = -1
        }
        if (playerCount > 0) {
            challengerIndex = (challengerIndex + 1) % playerCount
            defenderIndex = if (playerCount > 1) (challengerIndex + 1) % playerCount else 0
        }
        targetBid = targetBid.coerceIn(1, maxBidCap)
        drawTopic(deck, rng)
        phase = ProveItPhase.BIDDING
    }

    fun resetToBidding() {
        timer.stop()
        phase = ProveItPhase.BIDDING
    }
}

// --------------------- 12. $20 Budget Draft ---------------------

enum class BudgetDraftPhase { SETUP, DRAFT_A, HANDOFF_B, DRAFT_B, COMPARE }

@Immutable
data class DraftOption(val label: String, val cost: Int)

@Immutable
data class DraftCategory(val name: String, val options: List<DraftOption>)

@Immutable
data class DraftThemeBoard(val id: String, val title: String, val categories: List<DraftCategory>)

val budgetDraftBoards: List<DraftThemeBoard> = listOf(
    DraftThemeBoard(
        id = "film_crew",
        title = "Make a Blockbuster Film (\$20)",
        categories = listOf(
            DraftCategory("Director", listOf(DraftOption("Oscar Auteur", 5), DraftOption("Indie Darling", 3), DraftOption("Rookie Cousin", 1))),
            DraftCategory("Lead Star", listOf(DraftOption("Action Icon", 5), DraftOption("Scene Stealer", 3), DraftOption("TikTok Cameo", 1))),
            DraftCategory("Soundtrack", listOf(DraftOption("Live Orchestra", 5), DraftOption("Synth Loop", 3), DraftOption("Kazoo Solo", 1))),
            DraftCategory("Locations", listOf(DraftOption("World Tour", 5), DraftOption("City Night", 3), DraftOption("Backyard Shed", 1))),
            DraftCategory("Effects", listOf(DraftOption("Real Stunts", 5), DraftOption("Practical Puppets", 3), DraftOption("Cardboard Props", 1)))
        )
    ),
    DraftThemeBoard(
        id = "road_trip",
        title = "Ultimate Road Trip (\$20)",
        categories = listOf(
            DraftCategory("Ride", listOf(DraftOption("Camper Van", 5), DraftOption("Classic Sedan", 3), DraftOption("Foldable Scooter", 1))),
            DraftCategory("Snacks", listOf(DraftOption("Cooler Feast", 5), DraftOption("Spicy Chips", 3), DraftOption("Warm Tap Water", 1))),
            DraftCategory("Audio", listOf(DraftOption("Car Karaoke", 5), DraftOption("Mystery Podcast", 3), DraftOption("One AM Radio Station", 1))),
            DraftCategory("Stops", listOf(DraftOption("Cliffside Beach", 5), DraftOption("Roadside Chai", 3), DraftOption("Toll Booth Queue", 1))),
            DraftCategory("Co-Pilot", listOf(DraftOption("Human GPS", 5), DraftOption("Snack DJ", 3), DraftOption("Perpetual Napper", 1)))
        )
    ),
    DraftThemeBoard(
        id = "heist_squad",
        title = "Vault Heist Squad (\$20)",
        categories = listOf(
            DraftCategory("Mastermind", listOf(DraftOption("Chess Genius", 5), DraftOption("Smooth Talker", 3), DraftOption("Wing-It Optimist", 1))),
            DraftCategory("Tech", listOf(DraftOption("Laser Cutter", 5), DraftOption("Walkie-Talkies", 3), DraftOption("Paperclip", 1))),
            DraftCategory("Getaway", listOf(DraftOption("Stealth Electric", 5), DraftOption("City Tuk-Tuk", 3), DraftOption("Shopping Cart", 1))),
            DraftCategory("Disguise", listOf(DraftOption("Custom Tuxedos", 5), DraftOption("High-Vis Vests", 3), DraftOption("Fake Mustache", 1))),
            DraftCategory("Distraction", listOf(DraftOption("Flash Mob", 5), DraftOption("Free Donuts", 3), DraftOption("Dropped Coins", 1)))
        )
    ),
    DraftThemeBoard(
        id = "haunted_escape",
        title = "Survive Haunted Night (\$20)",
        categories = listOf(
            DraftCategory("Light", listOf(DraftOption("Searchlight", 5), DraftOption("Camp Lantern", 3), DraftOption("1% Phone Screen", 1))),
            DraftCategory("Transport", listOf(DraftOption("Locked Jeep", 5), DraftOption("Mountain Bike", 3), DraftOption("Loose Rollerblades", 1))),
            DraftCategory("Buddy", listOf(DraftOption("Brave Dog", 5), DraftOption("Skeptical Scientist", 3), DraftOption("Friend Going 'Wait Up!'", 1))),
            DraftCategory("Gear", listOf(DraftOption("Crowbar + Map", 5), DraftOption("Pocket Compass", 3), DraftOption("Squeaky Sneakers", 1))),
            DraftCategory("Defense", listOf(DraftOption("Salt + Garlic", 5), DraftOption("Loud Whistle", 3), DraftOption("Polite Greeting", 1)))
        )
    )
)

class BudgetDraftSession {
    companion object {
        const val BUDGET_CAP = 20
    }

    var phase by mutableStateOf(BudgetDraftPhase.SETUP)
    var boardIndex by mutableIntStateOf(0)
    var playerAIndex by mutableIntStateOf(0)
    var playerBIndex by mutableIntStateOf(1)

    val picksA = mutableStateListOf<DraftOption?>()
    val picksB = mutableStateListOf<DraftOption?>()
    var winnerSide by mutableIntStateOf(-1) // 0 = A, 1 = B

    val currentBoard: DraftThemeBoard
        get() = budgetDraftBoards[boardIndex.mod(budgetDraftBoards.size)]

    fun startDraft(pA: Int = 0, pB: Int = 1) {
        playerAIndex = pA
        playerBIndex = pB
        val size = currentBoard.categories.size
        picksA.clear(); repeat(size) { picksA.add(null) }
        picksB.clear(); repeat(size) { picksB.add(null) }
        winnerSide = -1
        phase = BudgetDraftPhase.DRAFT_A
    }

    fun spentFor(isA: Boolean): Int {
        val list = if (isA) picksA else picksB
        return list.sumOf { it?.cost ?: 0 }
    }

    fun remainingBudget(isA: Boolean): Int = (BUDGET_CAP - spentFor(isA)).coerceAtLeast(0)

    fun canSelectOption(isA: Boolean, categoryIndex: Int, option: DraftOption): Boolean {
        val list = if (isA) picksA else picksB
        if (categoryIndex !in list.indices) return false
        val currentCost = list[categoryIndex]?.cost ?: 0
        val newTotal = spentFor(isA) - currentCost + option.cost
        if (newTotal > BUDGET_CAP) return false
        // Also ensure at least $1 minimum remains for every remaining unpicked category
        val unpickedOthers = list.indices.count { it != categoryIndex && list[it] == null }
        return (BUDGET_CAP - newTotal) >= unpickedOthers
    }

    fun selectOption(isA: Boolean, categoryIndex: Int, option: DraftOption): Boolean {
        if (!canSelectOption(isA, categoryIndex, option)) return false
        val list = if (isA) picksA else picksB
        list[categoryIndex] = option
        return true
    }

    fun isLineupComplete(isA: Boolean): Boolean {
        val list = if (isA) picksA else picksB
        return list.isNotEmpty() && list.all { it != null } && spentFor(isA) <= BUDGET_CAP
    }

    fun advanceFromA() {
        if (isLineupComplete(true)) phase = BudgetDraftPhase.HANDOFF_B
    }

    fun beginB() {
        phase = BudgetDraftPhase.DRAFT_B
    }

    fun advanceToCompare() {
        if (isLineupComplete(true) && isLineupComplete(false)) {
            phase = BudgetDraftPhase.COMPARE
        }
    }

    fun awardWinner(side: Int, onAward: ((Int) -> Unit)? = null) {
        if (side !in 0..1 || winnerSide != -1) return
        winnerSide = side
        onAward?.invoke(if (side == 0) playerAIndex else playerBIndex)
    }

    fun resetToSetup() {
        phase = BudgetDraftPhase.SETUP
    }
}

// --------------------- 13. Wink Murder ---------------------

enum class WinkMurderPhase { SETUP, DEAL, LIVE_ROOM, REVEAL }

enum class WinkRole(val label: String, val pitch: String) {
    MURDERER("Murderer", "Secretly wink at players without others catching you. If caught accusing, bluff!"),
    DETECTIVE("Detective", "Watch the room carefully. When two civilians suspect someone—or you spot the wink—call the catch."),
    CIVILIAN("Civilian", "Stay alert! If someone winks at you, wait 2 seconds then fold your arms calmly.")
}

class WinkMurderSession {
    var phase by mutableStateOf(WinkMurderPhase.SETUP)
    var murdererCount by mutableIntStateOf(1)
    var includeDetective by mutableStateOf(true)

    var roles by mutableStateOf<List<WinkRole>>(emptyList())
    var dealIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)
    var winningSide by mutableStateOf("") // "" | "Civilians" | "Murderers"

    fun startDeal(playerCount: Int, rng: Random = Random.Default) {
        val n = playerCount.coerceAtLeast(4)
        val m = murdererCount.coerceIn(1, (n / 3).coerceAtLeast(1))
        val det = if (includeDetective && n - m >= 2) 1 else 0
        val civ = (n - m - det).coerceAtLeast(0)
        val list = buildList {
            repeat(m) { add(WinkRole.MURDERER) }
            repeat(det) { add(WinkRole.DETECTIVE) }
            repeat(civ) { add(WinkRole.CIVILIAN) }
        }.shuffled(rng)
        roles = list
        dealIndex = 0
        cardRevealed = false
        winningSide = ""
        phase = WinkMurderPhase.DEAL
    }

    fun advanceDeal(playerCount: Int) {
        if (phase != WinkMurderPhase.DEAL) return
        cardRevealed = false
        if (dealIndex + 1 >= playerCount) {
            phase = WinkMurderPhase.LIVE_ROOM
        } else {
            dealIndex++
        }
    }

    fun revealAllRoles() {
        phase = WinkMurderPhase.REVEAL
    }

    fun awardWinningSide(
        civiliansWon: Boolean,
        playerCount: Int,
        onAwardWinners: ((Set<Int>) -> Unit)? = null
    ) {
        if (winningSide.isNotBlank()) return
        winningSide = if (civiliansWon) "Civilians" else "Murderers"
        val winners = (0 until playerCount).filter { idx ->
            val role = roles.getOrNull(idx)
            if (civiliansWon) role != WinkRole.MURDERER else role == WinkRole.MURDERER
        }.toSet()
        onAwardWinners?.invoke(winners)
    }

    fun resetToSetup() {
        cardRevealed = false
        phase = WinkMurderPhase.SETUP
    }
}

// --------------------- 16. Secret Scale (0-100 Spectrum) ---------------------

enum class SecretScalePhase { SETUP, CLUE_HANDOFF, CLUE_REVEAL, GUESS, REVEAL }

@Immutable
data class SecretScalePair(
    val id: String,
    val leftLabel: String,
    val rightLabel: String,
    val group: String
)

fun scoreForScaleDistance(target: Int, guess: Int): Int {
    return when (abs(target - guess)) {
        in 0..5 -> 4
        in 6..15 -> 3
        in 16..25 -> 2
        in 26..35 -> 1
        else -> 0
    }
}

val secretScaleStarterDeck: List<SecretScalePair> = listOf(
    SecretScalePair("ss_g1", "Terrible gift", "Best gift ever", "General"),
    SecretScalePair("ss_g2", "Whisper quiet", "Jet engine loud", "General"),
    SecretScalePair("ss_g3", "Ice cold", "Lava hot", "General"),
    SecretScalePair("ss_g4", "Completely safe", "Wildly reckless", "General"),
    SecretScalePair("ss_g5", "Fits in a pocket", "Needs a warehouse", "General"),
    SecretScalePair("ss_g6", "Unpopular hot take", "Everyone agrees", "General"),
    SecretScalePair("ss_g7", "Awful pizza topping", "Elite pizza topping", "General"),
    SecretScalePair("ss_g8", "Boring errand", "Peak Friday night", "General"),
    SecretScalePair("ss_g9", "Pocket change", "Billionaire luxury", "General"),
    SecretScalePair("ss_g10", "Forgotten trend", "Timeless classic", "General"),
    SecretScalePair("ss_g11", "Useless superpower", "God-tier superpower", "General"),
    SecretScalePair("ss_g12", "Easy in 5 seconds", "Takes a decade", "General"),
    SecretScalePair("ss_g13", "Morning vibe", "3 AM vibe", "General"),
    SecretScalePair("ss_g14", "Cozy comfort", "Pure chaos", "General"),
    SecretScalePair("ss_m1", "Terrible movie", "Masterpiece film", "Movies"),
    SecretScalePair("ss_m2", "Slow sleepy plot", "Edge-of-seat intense", "Movies"),
    SecretScalePair("ss_m3", "Underrated gem", "Overhyped hype", "Movies"),
    SecretScalePair("ss_m4", "Zero surprises", "Brain-melting twist", "Movies"),
    SecretScalePair("ss_m5", "Wholesome comfort", "Nightmare terrifying", "Movies"),
    SecretScalePair("ss_m6", "Weak movie villain", "Iconic movie villain", "Movies"),
    SecretScalePair("ss_m7", "Forgettable score", "Instant earworm song", "Movies"),
    SecretScalePair("ss_m8", "Tiny indie room", "Massive CGI spectacle", "Movies"),
    SecretScalePair("ss_m9", "Bad sequel", "Beats the original", "Movies"),
    SecretScalePair("ss_m10", "Cheesy rom-com", "Full adrenaline action", "Movies"),
    SecretScalePair("ss_m11", "Terrible movie ending", "Unforgettable ending", "Movies"),
    SecretScalePair("ss_m12", "Sidekick side-role", "Instant scene stealer", "Movies")
)

class SecretScaleSession {
    var phase by mutableStateOf(SecretScalePhase.SETUP)
    var totalRounds by mutableIntStateOf(3)
    var categoryGroup by mutableStateOf("all") // "all" | "General" | "Movies"
    var discussionSeconds by mutableIntStateOf(0) // 0 = untimed, 45 / 60
    val discussionTimer = PartyRoundTimer(45)

    var clueGiverIndex by mutableIntStateOf(0)
    var currentRound by mutableIntStateOf(1)
    var currentScale by mutableStateOf<SecretScalePair?>(null)
    var secretTarget by mutableIntStateOf(50)
    var targetVisibleToGiver by mutableStateOf(false)
    var guessValue by mutableIntStateOf(50)
    var lastDistance by mutableIntStateOf(0)
    var lastPoints by mutableIntStateOf(0)
    var teamScore by mutableIntStateOf(0)

    fun startMatch(
        deck: NonRepeatingDeck<SecretScalePair>,
        playerCount: Int,
        rng: Random = Random.Default
    ): Boolean {
        if (playerCount < 2) return false
        currentRound = 1
        clueGiverIndex = 0
        teamScore = 0
        return prepareRound(deck, rng)
    }

    private fun prepareRound(deck: NonRepeatingDeck<SecretScalePair>, rng: Random): Boolean {
        val next = deck.drawNext(rng) ?: return false
        currentScale = next
        secretTarget = rng.nextInt(0, 101)
        targetVisibleToGiver = false
        guessValue = 50
        lastDistance = 0
        lastPoints = 0
        discussionTimer.stop()
        phase = SecretScalePhase.CLUE_HANDOFF
        return true
    }

    fun revealToClueGiver() {
        if (phase != SecretScalePhase.CLUE_HANDOFF) return
        targetVisibleToGiver = true
        phase = SecretScalePhase.CLUE_REVEAL
    }

    fun lockClueAndStartGuessing() {
        if (phase != SecretScalePhase.CLUE_REVEAL) return
        targetVisibleToGiver = false
        if (discussionSeconds > 0) discussionTimer.start(discussionSeconds) else discussionTimer.stop()
        phase = SecretScalePhase.GUESS
    }

    fun setGuess(pos: Int) {
        if (phase != SecretScalePhase.GUESS) return
        guessValue = pos.coerceIn(0, 100)
    }

    fun nudgeGuess(delta: Int) {
        setGuess(guessValue + delta)
    }

    fun submitGuess(onAwardPoints: ((Int, Int) -> Unit)? = null) {
        if (phase != SecretScalePhase.GUESS) return
        discussionTimer.stop()
        targetVisibleToGiver = false
        lastDistance = abs(secretTarget - guessValue)
        lastPoints = scoreForScaleDistance(secretTarget, guessValue)
        teamScore += lastPoints
        if (lastPoints > 0) onAwardPoints?.invoke(clueGiverIndex, lastPoints)
        phase = SecretScalePhase.REVEAL
    }

    fun advanceNextRound(
        deck: NonRepeatingDeck<SecretScalePair>,
        playerCount: Int,
        rng: Random = Random.Default
    ): Boolean {
        if (currentRound < totalRounds && playerCount >= 2) {
            currentRound++
            clueGiverIndex = (clueGiverIndex + 1) % playerCount
            return prepareRound(deck, rng)
        }
        resetToSetup()
        return true
    }

    fun resetToSetup() {
        discussionTimer.stop()
        targetVisibleToGiver = false
        phase = SecretScalePhase.SETUP
    }
}

// --------------------- 17. Game Night Playlist ("game_night") ---------------------

enum class GameNightPhase { SETUP, RUNNING, SUMMARY }

@Immutable
data class GameNightItem(
    val id: String,
    val title: String,
    val minPlayers: Int,
    val durationLabel: String,
    val category: String
)

val partyGameCatalog: List<GameNightItem> = listOf(
    GameNightItem("dont_say_same", "Don't Say the Same", 2, "~5 min", "Quick & Funny"),
    GameNightItem("hot_bomb", "Hot Bomb", 2, "~4 min", "Quick & Funny"),
    GameNightItem("wrong_answers", "Wrong Answers Only", 2, "~4 min", "Quick & Funny"),
    GameNightItem("prompt_impostor", "Question Impostor", 3, "~7 min", "Bluff & Deduction"),
    GameNightItem("stopwatch", "Stopwatch Impostor", 3, "~6 min", "Bluff & Deduction"),
    GameNightItem("two_truths", "Two Truths and a Lie", 2, "~8 min", "Bluff & Deduction"),
    GameNightItem("charades", "Movie Charades", 2, "~6 min", "Movie & Performance"),
    GameNightItem("forbidden", "Forbidden Words", 2, "~6 min", "Movie & Performance"),
    GameNightItem("prove_it", "Prove It!", 2, "~5 min", "Creativity & Challenges"),
    GameNightItem("secret_scale", "Secret Scale", 2, "~7 min", "Creativity & Challenges"),
    GameNightItem("forehead", "Forehead Guess", 2, "~5 min", "Classic Favorites"),
    GameNightItem("likely", "Most Likely To", 3, "~5 min", "Classic Favorites"),
    GameNightItem("categories", "Categories Countdown", 2, "~4 min", "Classic Favorites"),
    GameNightItem("fact_fiction", "Fact or Fiction", 3, "~6 min", "Classic Favorites"),
    GameNightItem("budget_draft", "\$20 Draft", 2, "~5 min", "Classic Favorites"),
    GameNightItem("wink_murder", "Wink Murder", 4, "~6 min", "Classic Favorites")
)

fun recommendNextPartyGames(
    playerCount: Int,
    alreadyPlayedIds: Set<String>,
    excludedIds: Set<String> = emptySet()
): List<GameNightItem> {
    val eligible = partyGameCatalog.filter {
        playerCount >= it.minPlayers && it.id !in excludedIds
    }
    val unplayed = eligible.filter { it.id !in alreadyPlayedIds }
    return (unplayed.ifEmpty { eligible }).take(3)
}

class GameNightSession {
    var phase by mutableStateOf(GameNightPhase.SETUP)
    val selectedIds = mutableStateListOf("dont_say_same", "hot_bomb", "secret_scale", "charades")
    var roundsPerGame by mutableIntStateOf(1)
    var keepScore by mutableStateOf(true)

    var currentIndex by mutableIntStateOf(0)
    var playedIds by mutableStateOf<Set<String>>(emptySet())
    var skippedIds by mutableStateOf<Set<String>>(emptySet())

    val currentItem: GameNightItem?
        get() = selectedIds.getOrNull(currentIndex)?.let { id -> partyGameCatalog.firstOrNull { it.id == id } }

    fun toggleGame(id: String) {
        if (id in selectedIds) selectedIds.remove(id) else selectedIds.add(id)
    }

    fun moveUp(index: Int) {
        if (index in 1 until selectedIds.size) {
            val tmp = selectedIds[index - 1]
            selectedIds[index - 1] = selectedIds[index]
            selectedIds[index] = tmp
        }
    }

    fun moveDown(index: Int) {
        if (index in 0 until selectedIds.lastIndex) {
            val tmp = selectedIds[index + 1]
            selectedIds[index + 1] = selectedIds[index]
            selectedIds[index] = tmp
        }
    }

    fun startPlaylist(playerCount: Int): Boolean {
        val playable = selectedIds.filter { id ->
            val item = partyGameCatalog.firstOrNull { it.id == id }
            item != null && playerCount >= item.minPlayers
        }
        if (playable.isEmpty()) return false
        selectedIds.clear()
        selectedIds.addAll(playable)
        currentIndex = 0
        playedIds = emptySet()
        skippedIds = emptySet()
        phase = GameNightPhase.RUNNING
        return true
    }

    fun appendAndJumpTo(id: String) {
        if (id !in selectedIds) selectedIds.add(id)
        val idx = selectedIds.indexOf(id)
        if (idx >= 0) currentIndex = idx
    }

    fun advanceStep(skipped: Boolean) {
        val cur = currentItem?.id
        if (cur != null) {
            if (skipped) skippedIds = skippedIds + cur else playedIds = playedIds + cur
        }
        if (currentIndex + 1 >= selectedIds.size) {
            phase = GameNightPhase.SUMMARY
        } else {
            currentIndex++
        }
    }

    fun finishEarly() {
        phase = GameNightPhase.SUMMARY
    }

    fun resetToSetup() {
        phase = GameNightPhase.SETUP
    }
}
