package com.fakeframes.game.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.CountdownRing
import com.fakeframes.game.EqualScoreboardGrid
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.HandoffPrivacyCard
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.LocalShowSnackbar
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.random.Random

object QuickFireBanks {
    // 32 fast category topics shared across #9 Letter Sprint, #23 Rapid Duel, and #42 Rare Answer
    val categories: List<String> = listOf(
        "Animals", "Fruits", "Kitchen tools", "Movie villains", "Countries", "Vegetables",
        "Sports", "Musical instruments", "School subjects", "Breakfast foods", "Jobs", "Colors & shades",
        "Things with wheels", "Ocean creatures", "Board & party games", "Pizza toppings",
        "Things at an airport", "Superpowers", "Animated movies", "Malayalam & Indian snacks",
        "Clothing items", "Cold things", "Round objects", "Space & astronomy",
        "Street foods", "Things in a backpack", "City landmarks", "Drinks & beverages",
        "Fantasy creatures", "Rainy day items", "Movie stars", "Things louder than a whisper"
    )

    // Allowed starting letters excluding Q, X, Z (matching Rule #9)
    val sprintLetters: List<Char> = ('A'..'Z').filter { it !in setOf('Q', 'X', 'Z') }

    // 45 curated compound starters + safe valid next hints (#45 Word Link)
    val wordLinks: List<Pair<String, List<String>>> = listOf(
        "Fire" to listOf("work", "truck", "place", "fly"),
        "Sun" to listOf("flower", "glass", "rise", "burn"),
        "Snow" to listOf("ball", "man", "flake", "storm"),
        "Star" to listOf("fish", "light", "ship", "struck"),
        "Book" to listOf("worm", "mark", "shelf", "club"),
        "Water" to listOf("fall", "melon", "proof", "line"),
        "Moon" to listOf("light", "walk", "beam", "stone"),
        "Rain" to listOf("bow", "coat", "drop", "forest"),
        "Time" to listOf("line", "table", "zone", "keeper"),
        "Back" to listOf("pack", "stage", "bone", "yard"),
        "Head" to listOf("light", "line", "phone", "band"),
        "Key" to listOf("board", "hole", "stone", "note"),
        "Ice" to listOf("berg", "cream", "land", "breaker"),
        "Hand" to listOf("shake", "bag", "made", "writing"),
        "Door" to listOf("bell", "way", "mat", "step"),
        "Foot" to listOf("ball", "print", "note", "path"),
        "Day" to listOf("dream", "break", "light", "trip"),
        "Night" to listOf("mare", "fall", "club", "owl"),
        "Gold" to listOf("fish", "mine", "rush", "smith"),
        "Paper" to listOf("clip", "back", "work", "weight"),
        "Screen" to listOf("play", "shot", "saver", "test"),
        "Movie" to listOf("star", "goer", "buff", "night"),
        "Sound" to listOf("track", "wave", "proof", "bar"),
        "Air" to listOf("port", "line", "craft", "tight"),
        "Earth" to listOf("quake", "worm", "bound", "ship"),
        "Sea" to listOf("shell", "food", "shore", "weed"),
        "Pan" to listOf("cake", "handle", "orama", "try"),
        "Cup" to listOf("cake", "board", "holder", "winner"),
        "Tea" to listOf("cup", "pot", "spoon", "bag"),
        "Coffee" to listOf("shop", "cup", "table", "break"),
        "Blue" to listOf("berry", "print", "bird", "tooth"),
        "Green" to listOf("house", "room", "screen", "light"),
        "Black" to listOf("board", "berry", "mail", "list"),
        "Fast" to listOf("food", "track", "forward", "ball"),
        "Hot" to listOf("spot", "line", "dog", "shot"),
        "Wild" to listOf("fire", "life", "card", "flower"),
        "Home" to listOf("work", "town", "made", "coming"),
        "Side" to listOf("walk", "kick", "line", "dish"),
        "Show" to listOf("time", "case", "down", "stopper"),
        "Light" to listOf("house", "year", "bulb", "weight"),
        "Heart" to listOf("beat", "break", "land", "felt"),
        "Rock" to listOf("star", "slide", "band", "solid"),
        "Brain" to listOf("storm", "wave", "child", "freeze"),
        "Flash" to listOf("light", "back", "card", "drive"),
        "Cross" to listOf("word", "road", "walk", "bow")
    )

    val compoundVocabulary: Map<String, List<String>> by lazy {
        buildMap {
            wordLinks.forEach { (starter, nexts) ->
                put(starter.lowercase(), nexts)
                nexts.forEach { nxt ->
                    val chainFollows = listOf("case", "time", "light", "work", "man", "room", "line", "box")
                    val key = nxt.lowercase()
                    if (key !in this) put(key, chainFollows)
                }
            }
        }
    }
}

enum class QuickFirePhase { SETUP, PLAY, PASS_ENTRY, MERGE_REVIEW, RESULT }

/**
 * Shared engine powering #9 Letter Sprint, #23 Rapid Duel, #42 Rare Answer, and #45 Word Link.
 * Pure Kotlin state machine.
 */
class QuickFireSession {
    var activeGameId by mutableStateOf("letter_sprint")
    var phase by mutableStateOf(QuickFirePhase.SETUP)

    var roundNumber by mutableIntStateOf(1)
    var maxRounds by mutableIntStateOf(8)
    var targetScore by mutableIntStateOf(7)

    // #9 Letter Sprint & #42 Rare Answer
    var currentCategory by mutableStateOf("Animals")
    var currentLetter by mutableStateOf('B')
    var sprintLongWordBonus by mutableStateOf(true)
    val scores = mutableStateMapOf<Int, Int>()

    // #23 Rapid Duel (best of 5 -> first to 3)
    var duelPlayerAIdx by mutableIntStateOf(0)
    var duelPlayerBIdx by mutableIntStateOf(1)
    var duelBallOnA by mutableStateOf(true)
    var duelPointsA by mutableIntStateOf(0)
    var duelPointsB by mutableIntStateOf(0)
    var duelTurnMs by mutableFloatStateOf(4000f)
    var duelMsLeft by mutableFloatStateOf(4000f)
    var duelRunning by mutableStateOf(false)
    var duelWinnerIdx by mutableIntStateOf(-1)

    // #42 Rare Answer secret text + host merge groups
    var entryIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)
    val rawEntries = mutableStateMapOf<Int, String>() // playerIdx -> text
    val canonicalEntries = mutableStateMapOf<Int, String>() // after host twin merge
    val invalidPlayers = mutableStateListOf<Int>()
    val rareRoundPoints = mutableStateMapOf<Int, Int>()

    // #45 Word Link
    var currentWord by mutableStateOf("Fire")
    var linkActiveIdx by mutableIntStateOf(0)
    var linkHintLetter by mutableStateOf<Char?>(null)
    var linkElapsedSec by mutableIntStateOf(0)
    val linkHistory = mutableStateListOf<String>()

    private val recentCategories = mutableListOf<String>()
    private val recentLinks = mutableListOf<Int>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == QuickFirePhase.SETUP) {
            activeGameId = gameId
            targetScore = when (gameId) {
                "letter_sprint" -> 7
                "word_link" -> 10
                "rapid_duel" -> 3
                else -> 7
            }
            maxRounds = if (gameId == "rare_answer") 5 else 10
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = QuickFirePhase.SETUP
        roundNumber = 1
        scores.clear()
        duelBallOnA = true
        duelPointsA = 0
        duelPointsB = 0
        duelTurnMs = 4000f
        duelMsLeft = 4000f
        duelRunning = false
        duelWinnerIdx = -1
        entryIndex = 0
        cardRevealed = false
        rawEntries.clear()
        canonicalEntries.clear()
        invalidPlayers.clear()
        rareRoundPoints.clear()
        linkHistory.clear()
        linkHintLetter = null
        linkElapsedSec = 0
        recentCategories.clear()
        recentLinks.clear()
    }

    fun start(
        gameId: String,
        playerCount: Int,
        rng: Random = partySecureRng
    ): Boolean {
        if (playerCount < 2) return false
        configureFor(gameId)
        scores.clear()
        for (i in 0 until playerCount) scores[i] = 0
        roundNumber = 1
        duelPlayerAIdx = 0
        duelPlayerBIdx = 1.coerceAtMost(playerCount - 1)
        duelPointsA = 0
        duelPointsB = 0
        duelWinnerIdx = -1
        linkActiveIdx = 0
        return prepareRound(playerCount, rng)
    }

    fun prepareRound(playerCount: Int, rng: Random = partySecureRng): Boolean {
        val freshCats = QuickFireBanks.categories.filter { it !in recentCategories }.ifEmpty {
            recentCategories.clear()
            QuickFireBanks.categories
        }
        currentCategory = freshCats[rng.nextInt(freshCats.size)].also { recentCategories.add(it) }
        currentLetter = QuickFireBanks.sprintLetters[rng.nextInt(QuickFireBanks.sprintLetters.size)]
        rawEntries.clear()
        canonicalEntries.clear()
        invalidPlayers.clear()
        rareRoundPoints.clear()
        entryIndex = 0
        cardRevealed = false

        when (activeGameId) {
            "rapid_duel" -> {
                duelTurnMs = 4000f
                duelMsLeft = 4000f
                duelBallOnA = rng.nextBoolean()
                duelRunning = true
                phase = QuickFirePhase.PLAY
            }
            "rare_answer" -> {
                phase = QuickFirePhase.PASS_ENTRY
            }
            "word_link" -> {
                val idxPool = QuickFireBanks.wordLinks.indices.filter { it !in recentLinks }.ifEmpty {
                    recentLinks.clear()
                    QuickFireBanks.wordLinks.indices.toList()
                }
                val pick = idxPool[rng.nextInt(idxPool.size)]
                recentLinks.add(pick)
                val (word, _) = QuickFireBanks.wordLinks[pick]
                currentWord = word
                linkHistory.clear()
                linkHistory.add(word)
                linkHintLetter = null
                linkElapsedSec = 0
                phase = QuickFirePhase.PLAY
            }
            else -> phase = QuickFirePhase.PLAY
        }
        return true
    }

    // #9 Letter Sprint
    fun awardSprintPlayer(playerIdx: Int, pts: Int, onScore: (Int, Int) -> Unit): Boolean {
        scores[playerIdx] = (scores[playerIdx] ?: 0) + pts
        onScore(playerIdx, pts)
        if ((scores[playerIdx] ?: 0) >= targetScore || roundNumber >= maxRounds) {
            phase = QuickFirePhase.RESULT
            return true
        }
        roundNumber++
        prepareRound(scores.size.coerceAtLeast(2), partySecureRng)
        return false
    }

    // #23 Rapid Duel
    fun passDuelBomb(): Boolean {
        if (!duelRunning) return false
        duelBallOnA = !duelBallOnA
        duelTurnMs = (duelTurnMs - 300f).coerceAtLeast(1600f)
        duelMsLeft = duelTurnMs
        return true
    }

    fun failCurrentDuelPlayer(onAwardWinner: (Int) -> Unit) {
        if (!duelRunning) return
        duelRunning = false
        val winnerIdx = if (duelBallOnA) duelPlayerBIdx else duelPlayerAIdx
        if (winnerIdx == duelPlayerAIdx) duelPointsA++ else duelPointsB++
        if (duelPointsA >= targetScore || duelPointsB >= targetScore) {
            duelWinnerIdx = winnerIdx
            scores[winnerIdx] = (scores[winnerIdx] ?: 0) + 1
            onAwardWinner(winnerIdx)
            phase = QuickFirePhase.RESULT
        } else {
            roundNumber++
            prepareRound(2, partySecureRng)
        }
    }

    fun tickDuelMs(deltaMs: Float, onAwardWinner: (Int) -> Unit) {
        if (activeGameId != "rapid_duel" || !duelRunning) return
        duelMsLeft = (duelMsLeft - deltaMs).coerceAtLeast(0f)
        if (duelMsLeft <= 0f) {
            failCurrentDuelPlayer(onAwardWinner)
        }
    }

    // #42 Rare Answer
    fun submitRareEntry(text: String, playerCount: Int) {
        val cleaned = text.trim()
        rawEntries[entryIndex] = cleaned
        canonicalEntries[entryIndex] = cleaned.lowercase()
        cardRevealed = false
        if (entryIndex + 1 >= playerCount) {
            phase = QuickFirePhase.MERGE_REVIEW
        } else {
            entryIndex++
        }
    }

    fun mergeEntries(fromPlayerIdx: Int, intoPlayerIdx: Int) {
        val targetCanon = canonicalEntries[intoPlayerIdx] ?: return
        canonicalEntries[fromPlayerIdx] = targetCanon
    }

    fun toggleInvalidRare(playerIdx: Int) {
        if (playerIdx in invalidPlayers) invalidPlayers.remove(playerIdx)
        else invalidPlayers.add(playerIdx)
    }

    fun scoreRareRound(playerCount: Int, onScore: (Int, Int) -> Unit) {
        val validFreq = mutableMapOf<String, Int>()
        for (i in 0 until playerCount) {
            val c = canonicalEntries[i]?.trim().orEmpty()
            if (i !in invalidPlayers && c.isNotEmpty()) {
                validFreq[c] = (validFreq[c] ?: 0) + 1
            }
        }
        rareRoundPoints.clear()
        for (i in 0 until playerCount) {
            val c = canonicalEntries[i]?.trim().orEmpty()
            val pts = if (i in invalidPlayers || c.isEmpty()) 0 else when (validFreq[c] ?: 0) {
                1 -> 3
                2 -> 1
                else -> 0
            }
            rareRoundPoints[i] = pts
            scores[i] = (scores[i] ?: 0) + pts
            if (pts > 0) onScore(i, pts)
        }
        phase = QuickFirePhase.RESULT
    }

    // #45 Word Link
    fun advanceWordLink(nextWord: String, playerCount: Int, onScore: (Int, Int) -> Unit): Boolean {
        val trimmed = nextWord.trim()
        if (trimmed.isEmpty()) return false
        scores[linkActiveIdx] = (scores[linkActiveIdx] ?: 0) + 1
        onScore(linkActiveIdx, 1)
        currentWord = trimmed.replaceFirstChar { it.uppercaseChar() }
        linkHistory.add(currentWord)
        linkHintLetter = null
        linkElapsedSec = 0
        if ((scores[linkActiveIdx] ?: 0) >= targetScore) {
            phase = QuickFirePhase.RESULT
            return true
        }
        linkActiveIdx = (linkActiveIdx + 1) % playerCount.coerceAtLeast(1)
        return false
    }

    fun penalizeLinkPlayer(playerIdx: Int, onScore: (Int, Int) -> Unit) {
        scores[playerIdx] = ((scores[playerIdx] ?: 0) - 1).coerceAtLeast(0)
        onScore(playerIdx, -1)
    }

    fun requestHintLetter(rng: Random = partySecureRng) {
        val candidates = QuickFireBanks.compoundVocabulary[currentWord.lowercase()]
        linkHintLetter = candidates?.random(rng)?.firstOrNull()?.uppercaseChar()
            ?: QuickFireBanks.sprintLetters[rng.nextInt(QuickFireBanks.sprintLetters.size)]
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickFireGameScreen(
    gameId: String,
    s: GameState,
    session: QuickFireSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    // Monotonic timer loop for #23 Rapid Duel (trims 0.3s per pass!)
    LaunchedEffect(session.activeGameId, session.phase, session.duelRunning) {
        if (gameId == "rapid_duel" && session.phase == QuickFirePhase.PLAY && session.duelRunning) {
            var last = SystemClock.elapsedRealtime()
            while (session.phase == QuickFirePhase.PLAY && session.duelRunning) {
                delay(50L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - last).coerceIn(0L, 300L).toFloat()
                last = now
                session.tickDuelMs(delta) { winnerIdx ->
                    feedback?.haptic(HapticEvent.BOMB_EXPLODE)
                    s.awardIndices(setOf(winnerIdx), 1)
                }
            }
        }
    }

    // 10s hint counter for #45 Word Link
    LaunchedEffect(gameId, session.phase, session.currentWord) {
        if (gameId == "word_link" && session.phase == QuickFirePhase.PLAY) {
            session.linkElapsedSec = 0
            while (session.phase == QuickFirePhase.PLAY) {
                delay(1000L)
                session.linkElapsedSec++
            }
        }
    }

    // #23 Rapid Duel full-screen 50/50 split-tabletop layout!
    if (gameId == "rapid_duel" && session.phase == QuickFirePhase.PLAY) {
        val pA = s.playerSlots.getOrNull(session.duelPlayerAIdx) ?: PlayerSlot(1, "Player 1")
        val pB = s.playerSlots.getOrNull(session.duelPlayerBIdx) ?: PlayerSlot(2, "Player 2")
        val secLeft = (session.duelMsLeft / 1000f).coerceAtLeast(0f)
        val urgent = secLeft <= 1.2f

        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.sm)) {
                ScreenHeader(
                    title = "Rapid Duel",
                    backDescription = "Back",
                    isClose = true,
                    onBack = onRequestLeave,
                    trailing = {
                        ModeHeaderActions(onShowHelp = onShowHelp) {
                            if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                        }
                    }
                )
            }
            SplitTabletopArena(
                playerA = pA,
                playerB = pB,
                activeIsA = session.duelBallOnA,
                scoreLabelA = "${session.duelPointsA}/${session.targetScore}",
                scoreLabelB = "${session.duelPointsB}/${session.targetScore}",
                animationsOn = animationsOn,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                topHalfContent = {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            CountdownRing(
                                secondsLeft = secLeft.toInt().coerceAtLeast(1),
                                totalSeconds = (session.duelTurnMs / 1000f).toInt().coerceAtLeast(2),
                                animationsOn = animationsOn
                            )
                            Text(
                                text = if (!session.duelBallOnA) "NAME ONE & PASS (${String.format(Locale.US, "%.1fs", secLeft)})" else "Wait for ${pA.name}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (!session.duelBallOnA && urgent) p.dangerText else p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "${pB.name}: Answered! Toss orb",
                        containerColor = if (!session.duelBallOnA) p.coral else p.surfaceHigh,
                        contentColor = if (!session.duelBallOnA) p.onCoral else p.textMuted,
                        enabled = !session.duelBallOnA,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.passDuelBomb()
                        }
                    )
                },
                centerBridge = {
                    DuelOrbIndicator(
                        ballOnBottomPlayerA = session.duelBallOnA,
                        animationsOn = animationsOn,
                        categoryText = session.currentCategory
                    )
                },
                bottomHalfContent = {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            CountdownRing(
                                secondsLeft = secLeft.toInt().coerceAtLeast(1),
                                totalSeconds = (session.duelTurnMs / 1000f).toInt().coerceAtLeast(2),
                                animationsOn = animationsOn
                            )
                            Text(
                                text = if (session.duelBallOnA) "NAME ONE & PASS (${String.format(Locale.US, "%.1fs", secLeft)})" else "Wait for ${pB.name}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (session.duelBallOnA && urgent) p.dangerText else p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "${pA.name}: Answered! Toss orb",
                        containerColor = if (session.duelBallOnA) p.mint else p.surfaceHigh,
                        contentColor = if (session.duelBallOnA) p.onMint else p.textMuted,
                        enabled = session.duelBallOnA,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.passDuelBomb()
                        }
                    )
                }
            )
        }
        return
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == QuickFirePhase.PLAY) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase in setOf(QuickFirePhase.PLAY, QuickFirePhase.PASS_ENTRY, QuickFirePhase.MERGE_REVIEW),
            onBack = {
                if (session.phase in setOf(QuickFirePhase.PLAY, QuickFirePhase.PASS_ENTRY, QuickFirePhase.MERGE_REVIEW)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            QuickFirePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.category.label.uppercase()} · FAST PLAY", color = p.accentText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                if (gameId == "letter_sprint") {
                    ExpressiveSwitchRow(
                        title = "6+ Letter Long Word (+2 pts)",
                        subtitle = "Reward bold longer answers cleanly",
                        checked = session.sprintLongWordBonus,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.sprintLongWordBonus = it }
                    )
                }
                if (gameId == "rare_answer") {
                    SectionLabel("ROUNDS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        listOf(3, 5, 8).forEach { r ->
                            ExpressiveChip(
                                label = "$r rounds",
                                selected = session.maxRounds == r,
                                selectedColor = p.lemon,
                                selectedContentColor = p.onLemon,
                                animationsOn = animationsOn,
                                onClick = { session.maxRounds = r }
                            )
                        }
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start ${def.title}",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.start(gameId, s.playerSlots.size, partySecureRng)
                    }
                )
            }

            QuickFirePhase.PASS_ENTRY -> {
                val player = s.playerSlots.getOrElse(session.entryIndex) { PlayerSlot(1, "Player 1") }
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "RARE ANSWER · ROUND ${session.roundNumber}/${session.maxRounds}",
                        recipientName = player.name,
                        subtitle = "Enter one unique valid item without letting others read it.",
                        ctaLabel = "Enter secret answer",
                        accentColor = p.lemon,
                        onAccentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onReveal = { session.cardRevealed = true }
                    )
                } else {
                    var ans by remember(session.roundNumber, session.entryIndex) { mutableStateOf("") }
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("CATEGORY: ${session.currentCategory.uppercase()}", color = p.accentText)
                            Text("Write one valid answer nobody else will pick:", style = MaterialTheme.typography.titleMedium, color = p.text)
                            TextField(
                                value = ans,
                                onValueChange = { if (it.length <= 40) ans = it },
                                singleLine = true,
                                placeholder = { Text("Your unique pick...") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = p.surface,
                                    unfocusedContainerColor = p.surface,
                                    focusedTextColor = p.text,
                                    unfocusedTextColor = p.text
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Lock & pass",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = ans.trim().isNotEmpty(),
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.CONFIRM)
                            session.submitRareEntry(ans, s.playerSlots.size)
                        }
                    )
                }
            }

            QuickFirePhase.MERGE_REVIEW -> {
                SectionLabel("TAP TO MERGE SPELLING TWINS OR MARK INVALID")
                var selectedForMerge by remember { mutableStateOf<Int?>(null) }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    s.playerSlots.forEachIndexed { idx, slot ->
                        val raw = session.rawEntries[idx].orEmpty()
                        val canon = session.canonicalEntries[idx].orEmpty()
                        val isInvalid = idx in session.invalidPlayers
                        Surface(
                            shape = FakeFrameShapes.card,
                            color = if (selectedForMerge == idx) p.lemon.copy(alpha = 0.25f) else p.surface,
                            border = BorderStroke(1.dp, if (isInvalid) p.dangerText else p.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${slot.name}: $raw", style = MaterialTheme.typography.titleSmall, color = p.text)
                                    Text(
                                        text = if (isInvalid) "Marked invalid (0 pts)" else "Group: $canon",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isInvalid) p.dangerText else p.textMuted
                                    )
                                }
                                ExpressiveSecondaryButton(
                                    label = if (selectedForMerge == null) "Merge" else if (selectedForMerge == idx) "Cancel" else "Into #$selectedForMerge",
                                    animationsOn = animationsOn,
                                    onClick = {
                                        val first = selectedForMerge
                                        if (first == null) selectedForMerge = idx
                                        else if (first == idx) selectedForMerge = null
                                        else {
                                            session.mergeEntries(idx, first)
                                            selectedForMerge = null
                                        }
                                    }
                                )
                                ExpressiveSecondaryButton(
                                    label = if (isInvalid) "Keep" else "Invalid",
                                    animationsOn = animationsOn,
                                    onClick = { session.toggleInvalidRare(idx) }
                                )
                            }
                        }
                    }
                }
                ExpressivePrimaryButton(
                    label = "Score unique answers (+3 / +1)",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        session.scoreRareRound(s.playerSlots.size) { i, pts ->
                            s.adjustPlayerScore(i, pts)
                        }
                    }
                )
            }

            QuickFirePhase.PLAY -> {
                if (gameId == "letter_sprint") {
                    ExpressiveHeroCard(
                        cornerIndex = 0,
                        containerColor = p.surfaceHighest,
                        blobColor = p.lemon,
                        animationsOn = animationsOn,
                        modifier = Modifier.weight(1f, fill = true)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(Spacing.xl),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SectionLabel("ROUND ${session.roundNumber} · FIRST TO ${session.targetScore}", color = p.accentText)
                            Spacer(Modifier.heightIn(min = Spacing.md))
                            Text(session.currentCategory, style = MaterialTheme.typography.displayMedium, color = p.text, textAlign = TextAlign.Center)
                            Spacer(Modifier.heightIn(min = Spacing.md))
                            Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                                Text(
                                    text = "Starts with ${session.currentLetter}",
                                    color = p.onLemon,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.md)
                                )
                            }
                        }
                    }
                    SectionLabel("TAP WHO SHOUTED VALID FIRST:")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        s.playerSlots.forEachIndexed { idx, slot ->
                            ExpressiveChip(
                                label = "${slot.name} (${session.scores[idx] ?: 0})",
                                selected = false,
                                selectedColor = p.lemon,
                                selectedContentColor = p.onLemon,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.SUCCESS)
                                    session.awardSprintPlayer(idx, 1) { pIdx, d -> s.adjustPlayerScore(pIdx, d) }
                                }
                            )
                        }
                    }
                    if (session.sprintLongWordBonus) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            s.playerSlots.forEachIndexed { idx, slot ->
                                ExpressiveChip(
                                    label = "${slot.name} +2 (6+ chars)",
                                    selected = false,
                                    selectedColor = p.mint,
                                    selectedContentColor = p.onMint,
                                    animationsOn = animationsOn,
                                    onClick = {
                                        feedback?.trigger(HapticEvent.SUCCESS)
                                        session.awardSprintPlayer(idx, 2) { pIdx, d -> s.adjustPlayerScore(pIdx, d) }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // #45 Word Link
                    val activeP = s.playerSlots.getOrElse(session.linkActiveIdx) { PlayerSlot(1, "Player 1") }
                    var linkInput by remember(session.currentWord, session.linkActiveIdx) { mutableStateOf("") }

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        PlayerAvatar(player = activeP, index = session.linkActiveIdx, size = SizeTokens.avatarDefault, animationsOn = animationsOn)
                        Column(Modifier.weight(1f)) {
                            SectionLabel("BUILD PHRASE FROM WORD · FIRST TO ${session.targetScore}")
                            Text("${activeP.name} (${session.scores[session.linkActiveIdx] ?: 0} pts)", style = MaterialTheme.typography.titleLarge, color = p.text)
                        }
                    }

                    DealCard(cardKey = session.currentWord, animationsOn = animationsOn, modifier = Modifier.weight(1f, fill = true)) {
                        ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.mint, animationsOn = animationsOn, modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(Spacing.xl),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SectionLabel("CURRENT WORD", color = p.successText)
                                Text(session.currentWord, style = MaterialTheme.typography.displayLarge, color = p.text, textAlign = TextAlign.Center)
                                Spacer(Modifier.heightIn(min = Spacing.md))
                                Text(
                                    text = "Chain: ${session.linkHistory.takeLast(5).joinToString(" -> ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted,
                                    textAlign = TextAlign.Center
                                )
                                if (session.linkHintLetter != null) {
                                    Surface(shape = FakeFrameShapes.pill, color = p.lemon, modifier = Modifier.padding(top = Spacing.md)) {
                                        Text(
                                            text = "Hint letter: ${session.linkHintLetter}",
                                            color = p.onLemon,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    TextField(
                        value = linkInput,
                        onValueChange = { if (it.length <= 24) linkInput = it },
                        singleLine = true,
                        placeholder = { Text("Type linked next word (e.g. 'work')...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = p.surface,
                            unfocusedContainerColor = p.surface,
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    ExpressivePrimaryButton(
                        label = "Valid link (+1 pt) & continue",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = linkInput.trim().isNotEmpty(),
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.advanceWordLink(linkInput, s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) }
                        }
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        ExpressiveSecondaryButton(
                            label = if (session.linkElapsedSec >= 10) "Letter hint (Ready)" else "Letter hint (${(10 - session.linkElapsedSec).coerceAtLeast(0)}s)",
                            enabled = session.linkElapsedSec >= 10,
                            animationsOn = animationsOn,
                            onClick = { session.requestHintLetter(partySecureRng) },
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveSecondaryButton(
                            label = "Invalid (-1)",
                            containerColor = p.surfaceHigh,
                            contentColor = p.dangerText,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.ERROR)
                                session.penalizeLinkPlayer(session.linkActiveIdx) { i, d -> s.adjustPlayerScore(i, d) }
                                session.prepareRound(s.playerSlots.size, partySecureRng)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            QuickFirePhase.RESULT -> {
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.title.uppercase()} WINNER", color = p.successText)
                        val topIdx = session.scores.maxByOrNull { it.value }?.key ?: 0
                        val winnerName = s.playerSlots.getOrNull(topIdx)?.name ?: "Winner"
                        Text("$winnerName takes the round!", style = MaterialTheme.typography.headlineMedium, color = p.text)
                    }
                }
                EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                if (gameId == "rare_answer" && session.roundNumber < session.maxRounds) {
                    ExpressivePrimaryButton(
                        label = "Next round (${session.roundNumber + 1}/${session.maxRounds})",
                        containerColor = p.lemon,
                        contentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = {
                            session.roundNumber++
                            session.prepareRound(s.playerSlots.size, partySecureRng)
                        }
                    )
                }
                ExpressivePrimaryButton(
                    label = "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, partySecureRng) }
                )
            }
        }
    }
}
