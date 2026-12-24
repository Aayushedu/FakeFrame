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
    val winnerIndices: Set<Int>
)

fun evaluateSecretVote(
    votes: List<Int>,
    playerCount: Int,
    impostors: Set<Int>
): SecretVoteOutcome {
    val counts = votes.groupingBy { it }.eachCount()
    if (playerCount <= 0) {
        return SecretVoteOutcome(emptyMap(), emptySet(), false, true, emptySet())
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
    return SecretVoteOutcome(counts, eliminated, crewWin, tie, winners)
}

// --------------------- 6. Stopwatch Impostor ---------------------

enum class StopwatchPhase { SETUP, PLAY, DISCUSSION, VOTE, RESULT }

class StopwatchImpostorSession {
    var phase by mutableStateOf(StopwatchPhase.SETUP)
    var impostorCount by mutableIntStateOf(1)
    var rangeMode by mutableStateOf("medium") // "short" (3-6s) | "medium" (4-8s) | "long" (5-10s)

    var targetMillis by mutableLongStateOf(5400L)
    var impostors by mutableStateOf<Set<Int>>(emptySet())
    var turnIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)
    var stopwatchRunning by mutableStateOf(false)
    var liveElapsedMs by mutableLongStateOf(0L)
    var recordedTimes by mutableStateOf<Map<Int, Long>>(emptyMap())

    var voteIndex by mutableIntStateOf(0)
    var voteRevealed by mutableStateOf(false)
    var votes by mutableStateOf<List<Int>>(emptyList())
    var outcome by mutableStateOf<SecretVoteOutcome?>(null)

    fun startRound(playerCount: Int, rng: Random = Random.Default) {
        val count = playerCount.coerceAtLeast(3)
        val maxImp = ((count - 1) / 2).coerceAtLeast(1)
        val safeImp = impostorCount.coerceIn(1, maxImp)
        impostors = (0 until count).shuffled(rng).take(safeImp).toSet()
        val (minSec, maxSec) = when (rangeMode) {
            "short" -> 30 to 60
            "long" -> 50 to 100
            else -> 40 to 80
        }
        val tenths = rng.nextInt(minSec, maxSec + 1)
        targetMillis = tenths * 100L
        turnIndex = 0
        cardRevealed = false
        stopwatchRunning = false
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
        liveElapsedMs = 0L
        stopwatchRunning = true
    }

    fun advanceStopwatchMs(deltaMs: Long) {
        if (!stopwatchRunning) return
        liveElapsedMs = (liveElapsedMs + deltaMs.coerceAtLeast(0L)).coerceAtMost(30_000L)
    }

    fun stopAndRecord(playerCount: Int) {
        if (phase != StopwatchPhase.PLAY || !stopwatchRunning) return
        stopwatchRunning = false
        val finalMs = liveElapsedMs.coerceAtLeast(100L)
        recordedTimes = recordedTimes + (turnIndex to finalMs)
        cardRevealed = false
        liveElapsedMs = 0L
        if (turnIndex + 1 >= playerCount) {
            phase = StopwatchPhase.DISCUSSION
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
            val res = evaluateSecretVote(votes, playerCount, impostors)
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
    var minFuseMs by mutableLongStateOf(8_000L)
    var maxFuseMs by mutableLongStateOf(24_000L)

    var totalFuseMs by mutableLongStateOf(14_000L)
    var remainingFuseMs by mutableLongStateOf(14_000L)
    var isRunning by mutableStateOf(false)
    var pausedByLifecycle by mutableStateOf(false)

    var currentPrompt by mutableStateOf<HotBombPrompt?>(null)
    var holderIndex by mutableIntStateOf(0)
    var passCount by mutableIntStateOf(0)
    var duelScoreA by mutableIntStateOf(0)
    var duelScoreB by mutableIntStateOf(0)
    var roundWinnerIndex by mutableIntStateOf(-1)

    val fractionRemaining: Float
        get() = (remainingFuseMs.toFloat() / totalFuseMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

    fun startRound(
        deck: NonRepeatingDeck<HotBombPrompt>,
        playerCount: Int,
        rng: Random = Random.Default
    ): Boolean {
        val next = deck.drawNext(rng) ?: return false
        val lo = minFuseMs.coerceAtLeast(4_000L)
        val hi = maxFuseMs.coerceAtLeast(lo + 1_000L)
        val fuse = rng.nextLong(lo, hi + 1L)
        totalFuseMs = fuse
        remainingFuseMs = fuse
        currentPrompt = next
        holderIndex = if (duelMode) rng.nextInt(2) else rng.nextInt(playerCount.coerceAtLeast(1))
        passCount = 0
        pausedByLifecycle = false
        isRunning = true
        roundWinnerIndex = -1
        phase = HotBombPhase.ACTIVE
        return true
    }

    fun passBomb(playerCount: Int) {
        if (phase != HotBombPhase.ACTIVE) return
        val mod = if (duelMode) 2 else playerCount.coerceAtLeast(2)
        holderIndex = (holderIndex + 1) % mod
        passCount++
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
        if (phase != HotBombPhase.ACTIVE || !isRunning) return false
        val next = (remainingFuseMs - deltaMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        remainingFuseMs = next
        if (next == 0L) {
            detonate(onAwardDuelMatchPoint)
            return true
        }
        return false
    }

    fun detonate(onAwardDuelMatchPoint: ((Int) -> Unit)? = null) {
        if (phase != HotBombPhase.ACTIVE) return
        isRunning = false
        remainingFuseMs = 0L
        if (duelMode) {
            if (holderIndex == 0) duelScoreB++ else duelScoreA++
            if (duelScoreA >= 3) {
                roundWinnerIndex = 0
                onAwardDuelMatchPoint?.invoke(0)
            } else if (duelScoreB >= 3) {
                roundWinnerIndex = 1
                onAwardDuelMatchPoint?.invoke(1)
            }
        }
        phase = HotBombPhase.DETONATED
    }

    fun resetDuelScores() {
        duelScoreA = 0
        duelScoreB = 0
    }

    fun resetToSetup() {
        isRunning = false
        pausedByLifecycle = false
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
    val crewHintUnit: String = ""
)

val promptImpostorStarterDeck: List<PromptPair> = listOf(
    PromptPair("pi_q1", false, "Name a food you could eat every day of the year.", "Name a snack you'd always pack for a train trip."),
    PromptPair("pi_q2", false, "What movie villain actually had a relatable point?", "What fictional hero had the worst fashion sense?"),
    PromptPair("pi_q3", false, "What superpower sounds awesome until you have to pay taxes on it?", "What normal hobby suddenly sounds cool in slow motion?"),
    PromptPair("pi_q4", false, "Name a place you'd never want to hear someone whisper 'Oops'.", "Name a job where singing loudly makes things worse."),
    PromptPair("pi_q5", false, "What household chore secretly relaxes you?", "What pointless errand takes way longer than it should?"),
    PromptPair("pi_q6", false, "Name an actor who steals every scene they walk into.", "Name a character whose haircut became a cultural meme."),
    PromptPair("pi_q7", false, "Which holiday dish disappears from the table first?", "Which café drink has the most absurdly long order name?"),
    PromptPair("pi_q8", false, "What's the worst animal to adopt as an apartment roommate?", "What's the funniest sound to set as an alarm tone?"),
    PromptPair("pi_n1", true, "Hours: How long is the ideal Sunday afternoon nap? (0–12)", "Hours: How long is an unforgettable road-trip playlist? (0–12)", "h"),
    PromptPair("pi_n2", true, "Scale 1–10: How spicy do you prefer authentic biryani?", "Scale 1–10: How dramatic is your reaction to spoilers?", "/10"),
    PromptPair("pi_n3", true, "Minutes: How early should you reach a movie theater before previews?", "Minutes: How long can a group spend just picking a restaurant?", "min"),
    PromptPair("pi_n4", true, "Number 0–20: How many unread group chats do you check tonight?", "Number 0–20: How many browser tabs are open on your phone right now?", "tabs"),
    PromptPair("pi_n5", true, "Scale 1–10: How well would this squad survive a zombie blackout?", "Scale 1–10: How loud does this room get during board games?", "/10"),
    PromptPair("pi_n6", true, "Percentage 0–100: Chance you finish popcorn before the title card?", "Percentage 0–100: Chance you cry at an animated Pixar scene?", "%")
)

class PromptImpostorSession {
    var phase by mutableStateOf(PromptImpostorPhase.SETUP)
    var modeFilter by mutableStateOf("all") // "all" | "questions" | "numbers"
    var impostorCount by mutableIntStateOf(1)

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
        rng: Random = Random.Default
    ): Boolean {
        val next = pool.drawNext(rng) ?: return false
        val count = playerCount.coerceAtLeast(3)
        val maxImp = ((count - 1) / 2).coerceAtLeast(1)
        impostors = (0 until count).shuffled(rng).take(impostorCount.coerceIn(1, maxImp)).toSet()
        activePair = next
        passIndex = 0
        cardRevealed = false
        answers = emptyMap()
        voteIndex = 0
        voteRevealed = false
        votes = emptyList()
        outcome = null
        phase = PromptImpostorPhase.PASS_ANSWER
        return true
    }

    fun submitAnswer(answerText: String, playerCount: Int) {
        if (phase != PromptImpostorPhase.PASS_ANSWER || !cardRevealed) return
        val clean = answerText.trim().take(80)
        if (clean.isBlank()) return
        answers = answers + (passIndex to clean)
        cardRevealed = false
        if (passIndex + 1 >= playerCount) {
            phase = PromptImpostorPhase.DISCUSSION
        } else {
            passIndex++
        }
    }

    fun beginVoting() {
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
            val res = evaluateSecretVote(votes, playerCount, impostors)
            outcome = res
            if (!res.tie && res.winnerIndices.isNotEmpty()) {
                onAwardWinners?.invoke(res.winnerIndices)
            }
            phase = PromptImpostorPhase.RESULT
        }
    }

    fun resetToSetup() {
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

val wrongAnswersStarterDeck: List<String> = listOf(
    "What color is a ripe banana?",
    "How many wheels does a standard bicycle have?",
    "What animal barks and chases mail carriers?",
    "What falls from rain clouds?",
    "Who directed Jurassic Park?",
    "What planet do humans live on?",
    "How many months are in a calendar year?",
    "What melts when ice gets warm?",
    "What fruit gives orange juice?",
    "What vehicle flies passengers across oceans?",
    "What tool do you hammer nails with?",
    "Which season usually comes after winter?",
    "What sport uses hoops and a bouncing orange ball?",
    "What beverage is brewed from roasted coffee beans?",
    "What shape has three sides?",
    "Which giant ship hit an iceberg in Titanic?",
    "What does a rooster shout at sunrise?",
    "What footwear do people tie with shoelaces?",
    "Which utensil do people eat soup with?",
    "What freezes in an ice tray?",
    "Which organ pumps blood around the body?",
    "What big white bear lives in the Arctic?",
    "How many fingers are on one typical hand?",
    "Which holiday uses wrapped gifts on December 25?",
    "What lights up the daytime sky?",
    "Which small rodent loves cheese in cartoons?"
)

class WrongAnswersSession {
    var phase by mutableStateOf(WrongAnswersPhase.SETUP)
    var turnSeconds by mutableIntStateOf(5)
    val timer = PartyRoundTimer(5)

    var activePlayerIndices by mutableStateOf<List<Int>>(emptyList())
    var eliminatedIndices by mutableStateOf<List<Int>>(emptyList())
    var currentTurnPos by mutableIntStateOf(0)
    var currentPrompt by mutableStateOf<String?>(null)
    var validWrongCount by mutableIntStateOf(0)
    var winnerIndex by mutableIntStateOf(-1)

    val currentPlayerIndex: Int
        get() = activePlayerIndices.getOrNull(currentTurnPos) ?: 0

    fun startRound(
        playerCount: Int,
        deck: NonRepeatingDeck<String>,
        rng: Random = Random.Default
    ): Boolean {
        if (playerCount < 2) return false
        val prompt = deck.drawNext(rng) ?: return false
        activePlayerIndices = (0 until playerCount).toList()
        eliminatedIndices = emptyList()
        currentTurnPos = 0
        validWrongCount = 0
        winnerIndex = -1
        currentPrompt = prompt
        timer.start(turnSeconds)
        phase = WrongAnswersPhase.PLAYING
        return true
    }

    fun markWrongAccepted(deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (phase != WrongAnswersPhase.PLAYING || activePlayerIndices.isEmpty()) return
        validWrongCount++
        currentTurnPos = (currentTurnPos + 1) % activePlayerIndices.size
        currentPrompt = deck.drawNext(rng) ?: currentPrompt
        timer.start(turnSeconds)
    }

    fun markCurrentPlayerOut(
        deck: NonRepeatingDeck<String>,
        rng: Random = Random.Default,
        onAwardWinner: ((Int) -> Unit)? = null
    ) {
        if (phase != WrongAnswersPhase.PLAYING || activePlayerIndices.isEmpty()) return
        val out = currentPlayerIndex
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
        phase = WrongAnswersPhase.SETUP
    }
}

// --------------------- 11. Prove It! (Name Bid) ---------------------

enum class ProveItPhase { BIDDING, PROVING, RESULT }

val proveItStarterDeck: List<String> = listOf(
    "Malayalam films released since 2010",
    "Toppings on a loaded pizza",
    "Pixar or Disney animated features",
    "Indian street foods",
    "Animals you can spot at a zoo",
    "European capital cities",
    "Things inside a backpack",
    "Car brands on the road today",
    "Fruits with seeds or pits",
    "Villains in superhero movies",
    "Sports in the Summer Olympics",
    "Musical instruments in an orchestra",
    "Sci-fi films set in space",
    "Appetizers on a restaurant menu",
    "Things found in a kitchen drawer",
    "Famous comedy duos or actors"
)

class ProveItSession {
    var phase by mutableStateOf(ProveItPhase.BIDDING)
    var durationSeconds by mutableIntStateOf(30)
    var timer = PartyRoundTimer(30)

    var challengerIndex by mutableIntStateOf(0)
    var targetBid by mutableIntStateOf(6)
    var namedCount by mutableIntStateOf(0)
    var currentTopic by mutableStateOf("")
    var challengeWon by mutableStateOf(false)

    fun drawTopic(deck: NonRepeatingDeck<String>, rng: Random = Random.Default): Boolean {
        val next = deck.drawNext(rng) ?: return false
        currentTopic = next
        return true
    }

    fun startProving() {
        if (currentTopic.isBlank()) return
        namedCount = 0
        challengeWon = false
        timer.start(durationSeconds)
        phase = ProveItPhase.PROVING
    }

    fun incrementNamed(onAwardPoint: ((Int) -> Unit)? = null) {
        if (phase != ProveItPhase.PROVING) return
        namedCount++
        if (namedCount >= targetBid) {
            timer.stop()
            challengeWon = true
            onAwardPoint?.invoke(challengerIndex)
            phase = ProveItPhase.RESULT
        }
    }

    fun failChallenge() {
        if (phase != ProveItPhase.PROVING) return
        timer.stop()
        challengeWon = false
        phase = ProveItPhase.RESULT
    }

    fun nextRound(playerCount: Int, deck: NonRepeatingDeck<String>, rng: Random = Random.Default) {
        if (playerCount > 0) {
            challengerIndex = (challengerIndex + 1) % playerCount
        }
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
