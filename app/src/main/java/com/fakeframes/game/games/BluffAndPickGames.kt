package com.fakeframes.game.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.EqualScoreboardGrid
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.ExpressiveTextAction
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.HandoffPrivacyCard
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing
import kotlin.math.abs
import kotlin.random.Random

enum class BluffPickPhase { SETUP, HOLDER_OR_PASS, PLAY, VOTE_OR_MERGE, RESULT }

/**
 * Shared engine for Batch 3 games:
 * #8 Secret Pattern, #10 Guess My Identity, #16 Hidden Rating,
 * #30 Estimate and Vote, #31 Bluff Trivia, #36 Survey Showdown, #37 Biggest Wins.
 */
class BluffAndPickSession {
    var activeGameId by mutableStateOf("bluff_trivia")
    var phase by mutableStateOf(BluffPickPhase.SETUP)
    var roundIndex by mutableIntStateOf(1)
    var totalRounds by mutableIntStateOf(5)
    var doubleFinalRound by mutableStateOf(true) // #31 Bluff Trivia

    // #8 Secret Pattern
    var holderIdx by mutableIntStateOf(0)
    var mysteryRuleMode by mutableStateOf(false)
    var activePattern by mutableStateOf<SecretPatternRule?>(null)
    val patternExamples = mutableStateListOf<Pair<String, Boolean>>() // word to fits
    var patternGuessWinnerIdx by mutableIntStateOf(-1)
    var holderBonusPoints by mutableIntStateOf(0)

    // #10 Guess My Identity
    var activeIdentity by mutableStateOf<IdentityCard?>(null)
    var identityQuestionCount by mutableIntStateOf(0)
    var hintUsedThisTurn by mutableStateOf(false)
    var showIdentityOneWordHint by mutableStateOf(false)

    // #16 Hidden Rating
    var ratingTopic by mutableStateOf("")
    var secretRating by mutableIntStateOf(5)
    var raterPeeking by mutableStateOf(false)
    val ratingGuesses = mutableStateMapOf<Int, Int>() // playerIdx -> 1..10

    // #30 Estimate & Vote, #31 Bluff Trivia, #36 Survey Showdown, #37 Biggest Wins
    var activeEstimate by mutableStateOf<EstimateFact?>(null)
    var activeTrivia by mutableStateOf<BluffTriviaFact?>(null)
    var activeSurvey by mutableStateOf("")
    var activeBiggest by mutableStateOf<BiggestQuestion?>(null)

    var passIndex by mutableIntStateOf(0)
    var revealed by mutableStateOf(false)
    val numericEntries = mutableStateMapOf<Int, Double>() // #30
    val textEntries = mutableStateMapOf<Int, String>() // #31 fake or #36 survey
    val canonicalSurvey = mutableStateMapOf<Int, String>() // #36 merged
    val optionPickEntries = mutableStateMapOf<Int, Int>() // #37 picked option idx
    val triviaVoteTargets = mutableStateMapOf<Int, Int>() // voter -> authorIdx (-1 == truth!)
    val shuffledTriviaChoices = mutableStateListOf<Pair<Int, String>>() // -1 for truth
    val exactTruthWriters = mutableStateListOf<Int>() // #31 players who wrote real answer
    var voteSubIndex by mutableIntStateOf(0)
    var blockedDuplicateMsg by mutableStateOf("")

    private val recentIds = mutableListOf<String>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == BluffPickPhase.SETUP) {
            activeGameId = gameId
            totalRounds = when (gameId) {
                "bluff_trivia", "estimate_and_vote", "survey_showdown" -> 4
                "biggest_wins" -> 6
                else -> 5
            }
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = BluffPickPhase.SETUP
        roundIndex = 1
        holderIdx = 0
        patternExamples.clear()
        patternGuessWinnerIdx = -1
        holderBonusPoints = 0
        identityQuestionCount = 0
        hintUsedThisTurn = false
        showIdentityOneWordHint = false
        raterPeeking = false
        ratingGuesses.clear()
        passIndex = 0
        revealed = false
        numericEntries.clear()
        textEntries.clear()
        canonicalSurvey.clear()
        optionPickEntries.clear()
        triviaVoteTargets.clear()
        shuffledTriviaChoices.clear()
        exactTruthWriters.clear()
        voteSubIndex = 0
        blockedDuplicateMsg = ""
        recentIds.clear()
    }

    fun start(
        gameId: String,
        playerCount: Int,
        level: ContentLevel,
        rng: Random = partySecureRng
    ): Boolean {
        if (playerCount < 2) return false
        configureFor(gameId)
        roundIndex = 1
        holderIdx = 0
        return prepareRound(playerCount, level, rng)
    }

    fun prepareRound(playerCount: Int, level: ContentLevel, rng: Random = partySecureRng): Boolean {
        patternExamples.clear()
        patternGuessWinnerIdx = -1
        holderBonusPoints = 0
        identityQuestionCount = 0
        hintUsedThisTurn = false
        showIdentityOneWordHint = false
        raterPeeking = false
        ratingGuesses.clear()
        passIndex = 0
        voteSubIndex = 0
        revealed = false
        numericEntries.clear()
        textEntries.clear()
        canonicalSurvey.clear()
        optionPickEntries.clear()
        triviaVoteTargets.clear()
        shuffledTriviaChoices.clear()
        exactTruthWriters.clear()
        blockedDuplicateMsg = ""

        when (activeGameId) {
            "secret_pattern" -> {
                val pool = BluffAndPickBanks.secretPatterns
                val pick = pool.filter { it.id !in recentIds }.ifEmpty { recentIds.clear(); pool }
                activePattern = pick[rng.nextInt(pick.size)].also { recentIds.add(it.id) }
                phase = BluffPickPhase.HOLDER_OR_PASS
            }
            "guess_identity" -> {
                val pool = BluffAndPickBanks.identities.filter { level.allows(it.level) }
                val pick = pool.filter { it.id !in recentIds }.ifEmpty { recentIds.clear(); pool }
                activeIdentity = pick[rng.nextInt(pick.size)].also { recentIds.add(it.id) }
                phase = BluffPickPhase.PLAY
            }
            "hidden_rating" -> {
                val pool = BluffAndPickBanks.ratingTopics
                val idxPool = pool.indices.filter { "hr$it" !in recentIds }.ifEmpty { recentIds.clear(); pool.indices.toList() }
                val idx = idxPool[rng.nextInt(idxPool.size)]
                recentIds.add("hr$idx")
                ratingTopic = pool[idx]
                secretRating = rng.nextInt(1, 11)
                phase = BluffPickPhase.PLAY
            }
            "estimate_and_vote" -> {
                val pool = BluffAndPickBanks.estimateFacts
                val pick = pool.filter { it.id !in recentIds }.ifEmpty { recentIds.clear(); pool }
                activeEstimate = pick[rng.nextInt(pick.size)].also { recentIds.add(it.id) }
                phase = BluffPickPhase.HOLDER_OR_PASS
            }
            "bluff_trivia" -> {
                val pool = BluffAndPickBanks.bluffTriviaFacts
                val pick = pool.filter { it.id !in recentIds }.ifEmpty { recentIds.clear(); pool }
                activeTrivia = pick[rng.nextInt(pick.size)].also { recentIds.add(it.id) }
                phase = BluffPickPhase.HOLDER_OR_PASS
            }
            "survey_showdown" -> {
                val pool = BluffAndPickBanks.surveyPrompts
                val idxPool = pool.indices.filter { "ss$it" !in recentIds }.ifEmpty { recentIds.clear(); pool.indices.toList() }
                val idx = idxPool[rng.nextInt(idxPool.size)]
                recentIds.add("ss$idx")
                activeSurvey = pool[idx]
                phase = BluffPickPhase.HOLDER_OR_PASS
            }
            "biggest_wins" -> {
                val pool = BluffAndPickBanks.biggestQuestions
                val pick = pool.filter { it.id !in recentIds }.ifEmpty { recentIds.clear(); pool }
                activeBiggest = pick[rng.nextInt(pick.size)].also { recentIds.add(it.id) }
                phase = BluffPickPhase.HOLDER_OR_PASS
            }
        }
        return true
    }

    // #8 Secret Pattern
    fun recordPatternExample(word: String, fits: Boolean) {
        val cleaned = word.trim()
        if (cleaned.isNotEmpty() && patternExamples.size < 12) {
            patternExamples.add(cleaned to fits)
        }
        if (patternExamples.size >= 12) {
            phase = BluffPickPhase.RESULT
        }
    }

    fun resolvePatternGuess(guesserIdx: Int, correct: Boolean, onScore: (Int, Int) -> Unit) {
        if (correct) {
            patternGuessWinnerIdx = guesserIdx
            onScore(guesserIdx, 3)
            phase = BluffPickPhase.RESULT
        } else {
            holderBonusPoints++
            onScore(holderIdx, 1)
        }
    }

    // #10 Guess My Identity
    fun recordIdentityQuestion(answeredYes: Boolean, playerCount: Int) {
        identityQuestionCount++
        if (!answeredYes && playerCount > 1) {
            // Next player continues / rotation tracked cleanly
        }
    }

    fun resolveIdentityGuess(correct: Boolean, onScore: (Int, Int) -> Unit): Int {
        val delta = if (correct) (3 - (identityQuestionCount / 5)).coerceAtLeast(1) else -1
        onScore(holderIdx, delta)
        phase = BluffPickPhase.RESULT
        return delta
    }

    // #16 Hidden Rating
    fun submitRatingGuess(guesserIdx: Int, guessVal: Int) {
        ratingGuesses[guesserIdx] = guessVal.coerceIn(1, 10)
    }

    fun scoreHiddenRating(playerCount: Int, onScore: (Int, Int) -> Unit) {
        for (i in 0 until playerCount) {
            if (i == holderIdx) continue
            val g = ratingGuesses[i] ?: continue
            val diff = abs(g - secretRating)
            when {
                diff == 0 -> onScore(i, 3)
                diff == 1 -> onScore(i, 1)
                else -> onScore(holderIdx, 1) // Rater gets 1 pt for wrong guesses
            }
        }
        phase = BluffPickPhase.RESULT
    }

    // #30 Estimate and Vote
    fun submitEstimate(playerIdx: Int, value: Double, playerCount: Int) {
        numericEntries[playerIdx] = value
        revealed = false
        if (passIndex + 1 >= playerCount) {
            passIndex = 0
            phase = BluffPickPhase.VOTE_OR_MERGE
        } else {
            passIndex++
        }
    }

    fun voteFurthestEstimate(voterIdx: Int, suspectIdx: Int, playerCount: Int, onScore: (Int, Int) -> Unit) {
        if (voterIdx == suspectIdx) return
        triviaVoteTargets[voterIdx] = suspectIdx
        revealed = false
        if (voteSubIndex + 1 >= playerCount) {
            val fact = activeEstimate ?: return
            val distances = (0 until playerCount).mapNotNull { i ->
                numericEntries[i]?.let { v -> i to abs(v - fact.trueValue) }
            }
            val minDist = distances.minOfOrNull { it.second } ?: 0.0
            val maxDist = distances.maxOfOrNull { it.second } ?: 0.0
            distances.filter { it.second == minDist }.forEach { (i, _) -> onScore(i, 3) }
            val furthestSet = distances.filter { it.second == maxDist }.map { it.first }.toSet()
            triviaVoteTargets.forEach { (vIdx, target) ->
                if (target in furthestSet) onScore(vIdx, 1)
            }
            phase = BluffPickPhase.RESULT
        } else {
            voteSubIndex++
        }
    }

    // #31 Bluff Trivia
    fun submitBluffFake(playerIdx: Int, rawText: String, playerCount: Int, rng: Random = partySecureRng): Boolean {
        val fact = activeTrivia ?: return false
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return false
        val norm = cleaned.lowercase()
        if (norm == fact.truth.trim().lowercase()) {
            // Exact truth entered: credit truth automatically & block fake entry so nobody steals points!
            if (playerIdx !in exactTruthWriters) exactTruthWriters.add(playerIdx)
            blockedDuplicateMsg = "Spot on—that's the real answer! Enter a fake instead to fool others."
            return false
        }
        val duplicateFake = textEntries.any { (other, txt) -> other != playerIdx && txt.trim().lowercase() == norm }
        if (duplicateFake) {
            blockedDuplicateMsg = "Someone already wrote that fake—tweak yours slightly!"
            return false
        }
        blockedDuplicateMsg = ""
        textEntries[playerIdx] = cleaned
        revealed = false
        if (passIndex + 1 >= playerCount) {
            shuffledTriviaChoices.clear()
            shuffledTriviaChoices.add(-1 to fact.truth)
            textEntries.entries.forEach { (author, fake) -> shuffledTriviaChoices.add(author to fake) }
            shuffledTriviaChoices.shuffle(rng)
            passIndex = 0
            voteSubIndex = 0
            phase = BluffPickPhase.VOTE_OR_MERGE
        } else {
            passIndex++
        }
        return true
    }

    fun voteBluffTrivia(voterIdx: Int, chosenAuthorKey: Int, playerCount: Int, onScore: (Int, Int) -> Unit) {
        if (chosenAuthorKey == voterIdx) return
        triviaVoteTargets[voterIdx] = chosenAuthorKey
        revealed = false
        if (voteSubIndex + 1 >= playerCount) {
            val mult = if (doubleFinalRound && roundIndex == totalRounds) 2 else 1
            triviaVoteTargets.forEach { (vIdx, key) ->
                if (key == -1) onScore(vIdx, 2 * mult)
                else if (key >= 0) onScore(key, 1 * mult)
            }
            exactTruthWriters.forEach { author -> onScore(author, 2 * mult) }
            phase = BluffPickPhase.RESULT
        } else {
            voteSubIndex++
        }
    }

    // #36 Survey Showdown
    fun submitSurveyEntry(playerIdx: Int, rawText: String, playerCount: Int) {
        val cleaned = rawText.trim().ifEmpty { "None" }
        textEntries[playerIdx] = cleaned
        canonicalSurvey[playerIdx] = cleaned.lowercase()
        revealed = false
        if (passIndex + 1 >= playerCount) {
            phase = BluffPickPhase.VOTE_OR_MERGE
        } else {
            passIndex++
        }
    }

    fun mergeSurveyCluster(fromIdx: Int, intoIdx: Int) {
        val target = canonicalSurvey[intoIdx] ?: return
        canonicalSurvey[fromIdx] = target
    }

    fun scoreSurveyShowdown(playerCount: Int, onScore: (Int, Int) -> Unit) {
        val counts = (0 until playerCount).groupingBy { canonicalSurvey[it].orEmpty() }.eachCount()
        for (i in 0 until playerCount) {
            val groupSize = counts[canonicalSurvey[i].orEmpty()] ?: 1
            if (groupSize >= 2) onScore(i, groupSize)
        }
        phase = BluffPickPhase.RESULT
    }

    // #37 Biggest Wins
    fun submitBiggestPick(playerIdx: Int, optionIdx: Int, playerCount: Int) {
        optionPickEntries[playerIdx] = optionIdx
        revealed = false
        if (passIndex + 1 >= playerCount) {
            phase = BluffPickPhase.VOTE_OR_MERGE
        } else {
            passIndex++
        }
    }

    fun scoreBiggestWins(playerCount: Int, onScore: (Int, Int) -> Unit) {
        val q = activeBiggest ?: return
        val maxMetric = q.options.maxOfOrNull { it.metricValue } ?: 0.0
        for (i in 0 until playerCount) {
            val picked = optionPickEntries[i] ?: continue
            val valPicked = q.options.getOrNull(picked)?.metricValue ?: continue
            if (valPicked >= maxMetric) onScore(i, 2)
        }
        phase = BluffPickPhase.RESULT
    }

    fun advanceNextRound(playerCount: Int, level: ContentLevel, rng: Random): Boolean {
        if (roundIndex >= totalRounds) {
            resetMatch()
            return true
        }
        roundIndex++
        holderIdx = (holderIdx + 1) % playerCount.coerceAtLeast(1)
        return prepareRound(playerCount, level, rng)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BluffAndPickGameScreen(
    gameId: String,
    s: GameState,
    session: BluffAndPickSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val hub = s.hubState
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(BluffPickPhase.PLAY, BluffPickPhase.RESULT)) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase !in setOf(BluffPickPhase.SETUP, BluffPickPhase.RESULT),
            onBack = {
                if (session.phase !in setOf(BluffPickPhase.SETUP, BluffPickPhase.RESULT)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            BluffPickPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(def.category.label.uppercase(), color = p.accentText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                if (gameId == "secret_pattern") {
                    ExpressiveSwitchRow(
                        title = "Mystery Rule Mode",
                        subtitle = "Rule Holder sees Fits example words instead of rule name",
                        checked = session.mysteryRuleMode,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.mysteryRuleMode = it }
                    )
                }
                if (gameId == "bluff_trivia") {
                    ExpressiveSwitchRow(
                        title = "2x Double Final Round",
                        subtitle = "Final round doubles truth and fake points",
                        checked = session.doubleFinalRound,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.doubleFinalRound = it }
                    )
                }
                SectionLabel("ROUNDS")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(3, 5, 8).forEach { r ->
                        ExpressiveChip(
                            label = "$r rounds",
                            selected = session.totalRounds == r,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { session.totalRounds = r }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start ${def.title}",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng) }
                )
            }

            BluffPickPhase.HOLDER_OR_PASS -> {
                when (gameId) {
                    "secret_pattern" -> {
                        val rule = session.activePattern ?: return@PinnedScreenScaffold
                        val holder = s.playerSlots.getOrElse(session.holderIdx) { PlayerSlot(1, "Player 1") }
                        if (!session.revealed) {
                            HandoffPrivacyCard(
                                badgeLabel = "RULE HOLDER ONLY",
                                recipientName = holder.name,
                                subtitle = "Hide screen while reading the secret pattern.",
                                ctaLabel = "Reveal secret rule",
                                accentColor = p.coral,
                                onAccentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onReveal = { session.revealed = true }
                            )
                        } else {
                            ExpressiveHeroCard(cornerIndex = 0, containerColor = p.coral, blobColor = p.lemon, animationsOn = animationsOn) {
                                Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                    SectionLabel("DIFFICULTY: ${rule.difficulty.uppercase()}", color = p.onCoral)
                                    Text(
                                        text = if (session.mysteryRuleMode) "Acceptable Examples Only:\n${rule.mysterySamples.joinToString(", ")}" else rule.ruleTitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = p.onCoral,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            ExpressivePrimaryButton(
                                label = "Hide rule & start questioning",
                                containerColor = p.surfaceHigh,
                                contentColor = p.text,
                                animationsOn = animationsOn,
                                onClick = {
                                    session.revealed = false
                                    session.phase = BluffPickPhase.PLAY
                                }
                            )
                        }
                    }

                    "biggest_wins" -> {
                        val q = session.activeBiggest ?: return@PinnedScreenScaffold
                        val cur = s.playerSlots.getOrElse(session.passIndex) { PlayerSlot(1, "Player 1") }
                        if (!session.revealed) {
                            HandoffPrivacyCard(
                                badgeLabel = "PICK ${session.passIndex + 1} OF ${s.playerSlots.size}",
                                recipientName = cur.name,
                                subtitle = "Lock your secret option cleanly before passing.",
                                ctaLabel = "View choices",
                                accentColor = p.mint,
                                onAccentColor = p.onMint,
                                animationsOn = animationsOn,
                                onReveal = { session.revealed = true }
                            )
                        } else {
                            Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                    SectionLabel("PICK BIGGEST REAL VALUE", color = p.successText)
                                    Text(q.prompt, style = MaterialTheme.typography.titleLarge, color = p.text)
                                }
                            }
                            q.options.forEachIndexed { idx, opt ->
                                DealCard(cardKey = "${session.roundIndex}_$idx", index = idx, animationsOn = animationsOn) {
                                    ExpressivePrimaryButton(
                                        label = "${"ABCD"[idx]}. ${opt.label}",
                                        containerColor = p.surface,
                                        contentColor = p.text,
                                        animationsOn = animationsOn,
                                        onClick = {
                                            feedback?.trigger(HapticEvent.SELECT)
                                            session.submitBiggestPick(session.passIndex, idx, s.playerSlots.size)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val cur = s.playerSlots.getOrElse(session.passIndex) { PlayerSlot(1, "Player 1") }
                        if (!session.revealed) {
                            HandoffPrivacyCard(
                                badgeLabel = "ENTRY ${session.passIndex + 1} OF ${s.playerSlots.size}",
                                recipientName = cur.name,
                                subtitle = "Pass privately so you can enter without peeking.",
                                ctaLabel = "Open private prompt",
                                accentColor = p.coral,
                                onAccentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onReveal = { session.revealed = true }
                            )
                        } else {
                            var entryText by remember(session.roundIndex, session.passIndex) { mutableStateOf("") }
                            val promptHeadline = when (gameId) {
                                "estimate_and_vote" -> session.activeEstimate?.question.orEmpty()
                                "bluff_trivia" -> session.activeTrivia?.question.orEmpty()
                                else -> session.activeSurvey
                            }
                            ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                                Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                    SectionLabel("${cur.name.uppercase()} ENTERS:", color = p.accentText)
                                    Text(promptHeadline, style = MaterialTheme.typography.titleLarge, color = p.text)
                                    TextField(
                                        value = entryText,
                                        onValueChange = { if (it.length <= 50) entryText = it },
                                        singleLine = true,
                                        keyboardOptions = if (gameId == "estimate_and_vote") KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                                        placeholder = {
                                            Text(
                                                when (gameId) {
                                                    "estimate_and_vote" -> "Number (${session.activeEstimate?.unitLabel.orEmpty()})..."
                                                    "bluff_trivia" -> "Write believable fake answer..."
                                                    else -> "Write top survey answer..."
                                                }
                                            )
                                        },
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = p.surface,
                                            unfocusedContainerColor = p.surface,
                                            focusedTextColor = p.text,
                                            unfocusedTextColor = p.text
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (session.blockedDuplicateMsg.isNotBlank()) {
                                        Text(session.blockedDuplicateMsg, style = MaterialTheme.typography.bodySmall, color = p.dangerText)
                                    }
                                }
                            }
                            ExpressivePrimaryButton(
                                label = "Lock & pass",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                enabled = entryText.trim().isNotEmpty(),
                                animationsOn = animationsOn,
                                onClick = {
                                    when (gameId) {
                                        "estimate_and_vote" -> {
                                            val num = entryText.trim().toDoubleOrNull()
                                            if (num != null) session.submitEstimate(session.passIndex, num, s.playerSlots.size)
                                            else session.blockedDuplicateMsg = "Enter a valid number."
                                        }
                                        "bluff_trivia" -> session.submitBluffFake(session.passIndex, entryText, s.playerSlots.size, partySecureRng)
                                        else -> session.submitSurveyEntry(session.passIndex, entryText, s.playerSlots.size)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            BluffPickPhase.PLAY -> {
                when (gameId) {
                    "secret_pattern" -> {
                        val rule = session.activePattern ?: return@PinnedScreenScaffold
                        val holder = s.playerSlots.getOrElse(session.holderIdx) { PlayerSlot(1, "Player 1") }
                        var wordIn by remember { mutableStateOf("") }
                        var showGuessDialog by remember { mutableStateOf(false) }

                        Text("${holder.name} is Rule Holder · ${session.patternExamples.size}/12 examples", style = MaterialTheme.typography.titleSmall, color = p.accentText)
                        Surface(shape = FakeFrameShapes.card, color = p.surface, modifier = Modifier.fillMaxWidth().weight(1f, fill = true)) {
                            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                SectionLabel("TESTED EXAMPLES")
                                if (session.patternExamples.isEmpty()) {
                                    Text("Players say words aloud—Holder taps Fits or Does Not Fit!", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                                } else {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        session.patternExamples.forEach { (w, fits) ->
                                            Surface(shape = FakeFrameShapes.pill, color = if (fits) p.mint else p.coral) {
                                                Text(
                                                    text = "${if (fits) "✓" else "✕"} $w",
                                                    color = if (fits) p.onMint else p.onCoral,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        TextField(
                            value = wordIn,
                            onValueChange = { if (it.length <= 28) wordIn = it },
                            singleLine = true,
                            placeholder = { Text("Example word spoken (optional)") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = p.surface,
                                unfocusedContainerColor = p.surface,
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressivePrimaryButton(
                                label = "Fits rule",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    session.recordPatternExample(wordIn.ifBlank { "Item ${session.patternExamples.size + 1}" }, true)
                                    wordIn = ""
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePrimaryButton(
                                label = "Does NOT fit",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = {
                                    session.recordPatternExample(wordIn.ifBlank { "Item ${session.patternExamples.size + 1}" }, false)
                                    wordIn = ""
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ExpressiveSecondaryButton(
                            label = "Someone guesses the rule (+3 / +1)",
                            animationsOn = animationsOn,
                            onClick = { showGuessDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (showGuessDialog) {
                            AlertDialog(
                                onDismissRequest = { showGuessDialog = false },
                                containerColor = p.surface,
                                titleContentColor = p.text,
                                textContentColor = p.textMuted,
                                title = { Text("Evaluate rule guess") },
                                text = { Text("Secret pattern: ${rule.ruleTitle}\nTap Right Guesser (+3 pts) or Missed (+1 pt for Holder).") },
                                confirmButton = {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        s.playerSlots.forEachIndexed { idx, slot ->
                                            if (idx != session.holderIdx) {
                                                ExpressiveTextAction("${slot.name} Right", color = p.successText, onClick = {
                                                    showGuessDialog = false
                                                    session.resolvePatternGuess(idx, true) { i, pts -> s.adjustPlayerScore(i, pts) }
                                                })
                                            }
                                        }
                                        ExpressiveTextAction("Wrong Guess (+1 Holder)", color = p.dangerText, onClick = {
                                            showGuessDialog = false
                                            session.resolvePatternGuess(-1, false) { i, pts -> s.adjustPlayerScore(i, pts) }
                                        })
                                    }
                                },
                                dismissButton = { ExpressiveTextAction("Cancel", color = p.textMuted, onClick = { showGuessDialog = false }) }
                            )
                        }
                    }

                    "guess_identity" -> {
                        val idCard = session.activeIdentity ?: return@PinnedScreenScaffold
                        val guesser = s.playerSlots.getOrElse(session.holderIdx) { PlayerSlot(1, "Player 1") }
                        ExpressiveHeroCard(cornerIndex = 0, containerColor = p.mint, blobColor = p.sky, animationsOn = animationsOn, modifier = Modifier.weight(1f, fill = true)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                SectionLabel("${guesser.name.uppercase()} IS GUESSING (HOLD SCREEN OUT) · ${idCard.category.uppercase()}", color = p.onMint)
                                Spacer(Modifier.heightIn(min = Spacing.lg))
                                Text(idCard.name, style = MaterialTheme.typography.displayMedium, color = p.onMint, textAlign = TextAlign.Center)
                                Spacer(Modifier.heightIn(min = Spacing.md))
                                Text("Questions asked: ${session.identityQuestionCount}", style = MaterialTheme.typography.titleMedium, color = p.onMint.copy(alpha = 0.85f))
                                if (session.showIdentityOneWordHint) {
                                    Surface(shape = FakeFrameShapes.pill, color = p.onMint.copy(alpha = 0.16f), modifier = Modifier.padding(top = Spacing.sm)) {
                                        Text("Hint card: Category '${idCard.category}' — group can say 1 clue word!", color = p.onMint, modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressivePrimaryButton(label = "Yes (Keep Q)", containerColor = p.mint, contentColor = p.onMint, animationsOn = animationsOn, onClick = { session.recordIdentityQuestion(true, s.playerSlots.size) }, modifier = Modifier.weight(1f))
                            ExpressivePrimaryButton(label = "No (+1 Q)", containerColor = p.lemon, contentColor = p.onLemon, animationsOn = animationsOn, onClick = { session.recordIdentityQuestion(false, s.playerSlots.size) }, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressivePrimaryButton(label = "Correct Guess!", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = { session.resolveIdentityGuess(true) { i, d -> s.adjustPlayerScore(i, d) } }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton(label = "Wrong (-1)", animationsOn = animationsOn, onClick = { session.resolveIdentityGuess(false) { i, d -> s.adjustPlayerScore(i, d) } }, modifier = Modifier.weight(1f))
                        }
                        ExpressiveSecondaryButton(
                            label = if (session.hintUsedThisTurn) "1-word hint active" else "Use 1-word hint",
                            enabled = !session.hintUsedThisTurn,
                            animationsOn = animationsOn,
                            onClick = {
                                session.hintUsedThisTurn = true
                                session.showIdentityOneWordHint = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> {
                        // #16 Hidden Rating: Hold-to-Peek + Group Guesses
                        val rater = s.playerSlots.getOrElse(session.holderIdx) { PlayerSlot(1, "Player 1") }
                        ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                            Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                SectionLabel("${rater.name.uppercase()} NAMES 3 THINGS FOR:", color = p.accentText)
                                Text(session.ratingTopic, style = MaterialTheme.typography.headlineMedium, color = p.text)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = SizeTokens.buttonPrimaryHeight)
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onPress = {
                                                    session.raterPeeking = true
                                                    tryAwaitRelease()
                                                    session.raterPeeking = false
                                                }
                                            )
                                        }
                                ) {
                                    Surface(shape = FakeFrameShapes.pill, color = if (session.raterPeeking) p.lemon else p.surface, border = BorderStroke(1.dp, p.outline), modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonPrimaryHeight)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (session.raterPeeking) "Secret rating: ${session.secretRating} / 10" else "Press & hold to peek (${rater.name} only)",
                                                color = if (session.raterPeeking) p.onLemon else p.text,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SectionLabel("GROUP 1-10 GUESSES")
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.weight(1f, fill = true)) {
                            s.playerSlots.forEachIndexed { idx, slot ->
                                if (idx != session.holderIdx) {
                                    val gVal = session.ratingGuesses[idx] ?: 5
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Text(slot.name, style = MaterialTheme.typography.titleSmall, color = p.text, modifier = Modifier.weight(1f))
                                        ExpressiveSecondaryButton(label = "-", animationsOn = animationsOn, onClick = { session.submitRatingGuess(idx, gVal - 1) })
                                        Text("$gVal/10", style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = p.accentText)
                                        ExpressiveSecondaryButton(label = "+", animationsOn = animationsOn, onClick = { session.submitRatingGuess(idx, gVal + 1) })
                                    }
                                }
                            }
                        }

                        ExpressivePrimaryButton(
                            label = "Reveal rating (${session.secretRating}) & score",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { session.scoreHiddenRating(s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) } }
                        )
                    }
                }
            }

            BluffPickPhase.VOTE_OR_MERGE -> {
                when (gameId) {
                    "survey_showdown" -> {
                        SectionLabel("HOST MERGE SIMILAR ANSWERS")
                        var anchor by remember { mutableStateOf<Int?>(null) }
                        s.playerSlots.forEachIndexed { idx, slot ->
                            Surface(shape = FakeFrameShapes.card, color = p.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.fillMaxWidth().padding(Spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${slot.name}: ${session.textEntries[idx].orEmpty()}", color = p.text, style = MaterialTheme.typography.titleSmall)
                                        Text("Group: ${session.canonicalSurvey[idx].orEmpty()}", color = p.textMuted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    ExpressiveSecondaryButton(
                                        label = if (anchor == null) "Merge" else if (anchor == idx) "Cancel" else "Into #$anchor",
                                        animationsOn = animationsOn,
                                        onClick = {
                                            val f = anchor
                                            if (f == null) anchor = idx
                                            else if (f == idx) anchor = null
                                            else {
                                                session.mergeSurveyCluster(idx, f)
                                                anchor = null
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        ExpressivePrimaryButton(
                            label = "Score matching clusters",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { session.scoreSurveyShowdown(s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) } }
                        )
                    }

                    "biggest_wins" -> {
                        ExpressivePrimaryButton(
                            label = "Reveal real measurements!",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { session.scoreBiggestWins(s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) } }
                        )
                    }

                    "estimate_and_vote" -> {
                        val voter = s.playerSlots.getOrElse(session.voteSubIndex) { PlayerSlot(1, "Player 1") }
                        if (!session.revealed) {
                            HandoffPrivacyCard(
                                badgeLabel = "SPOT FURTHEST ESTIMATE · ${session.voteSubIndex + 1}/${s.playerSlots.size}",
                                recipientName = voter.name,
                                subtitle = "Vote which guess looks furthest from truth.",
                                ctaLabel = "View estimates",
                                accentColor = p.coral,
                                onAccentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onReveal = { session.revealed = true }
                            )
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                s.playerSlots.forEachIndexed { idx, slot ->
                                    if (idx != session.voteSubIndex) {
                                        ExpressiveChip(
                                            label = "${slot.name}: ${session.numericEntries[idx] ?: 0.0}",
                                            selected = false,
                                            selectedColor = p.coral,
                                            selectedContentColor = p.onCoral,
                                            animationsOn = animationsOn,
                                            onClick = {
                                                session.voteFurthestEstimate(session.voteSubIndex, idx, s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // #31 Bluff Trivia voting
                        val voter = s.playerSlots.getOrElse(session.voteSubIndex) { PlayerSlot(1, "Player 1") }
                        if (!session.revealed) {
                            HandoffPrivacyCard(
                                badgeLabel = "FIND REAL ANSWER · ${session.voteSubIndex + 1}/${s.playerSlots.size}",
                                recipientName = voter.name,
                                subtitle = "Spot the genuine truth among your friends' fakes.",
                                ctaLabel = "Show options",
                                accentColor = p.coral,
                                onAccentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onReveal = { session.revealed = true }
                            )
                        } else {
                            Text(session.activeTrivia?.question.orEmpty(), style = MaterialTheme.typography.titleLarge, color = p.text)
                            session.shuffledTriviaChoices.forEachIndexed { idx, (author, text) ->
                                if (author != session.voteSubIndex) {
                                    DealCard(cardKey = "${session.roundIndex}_$idx", index = idx, animationsOn = animationsOn) {
                                        Surface(
                                            onClick = {
                                                feedback?.trigger(HapticEvent.SELECT)
                                                session.voteBluffTrivia(session.voteSubIndex, author, s.playerSlots.size) { i, d -> s.adjustPlayerScore(i, d) }
                                            },
                                            shape = FakeFrameShapes.pill,
                                            color = p.surface,
                                            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("${"ABCDEFG".getOrElse(idx) { '?' }} · $text", style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.padding(Spacing.lg))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BluffPickPhase.RESULT -> {
                ConfettiOverlay(animationsOn = animationsOn)
                ResultPop(popKey = session.roundIndex, animationsOn = animationsOn) {
                    ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("REVEAL · ROUND ${session.roundIndex}", color = p.successText)
                            when (gameId) {
                                "secret_pattern" -> Text("Pattern: ${session.activePattern?.ruleTitle.orEmpty()}", style = MaterialTheme.typography.headlineSmall, color = p.text)
                                "guess_identity" -> Text("Identity: ${session.activeIdentity?.name.orEmpty()}", style = MaterialTheme.typography.headlineSmall, color = p.text)
                                "hidden_rating" -> Text("True rating: ${session.secretRating} / 10", style = MaterialTheme.typography.headlineSmall, color = p.text)
                                "estimate_and_vote" -> {
                                    val f = session.activeEstimate
                                    Text("Truth: ${f?.trueValue} ${f?.unitLabel.orEmpty()}", style = MaterialTheme.typography.headlineSmall, color = p.text)
                                    Text(f?.verifiedNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                                }
                                "bluff_trivia" -> {
                                    val bt = session.activeTrivia
                                    Text("Real truth: ${bt?.truth.orEmpty()}", style = MaterialTheme.typography.headlineSmall, color = p.successText)
                                    Text(bt?.sourceNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                                }
                                "survey_showdown" -> Text("Matched answers scored cluster size points!", style = MaterialTheme.typography.headlineSmall, color = p.text)
                                "biggest_wins" -> {
                                    val bq = session.activeBiggest
                                    bq?.options?.sortedByDescending { it.metricValue }?.forEach { opt ->
                                        Text("${opt.label}: ${opt.displayValue}", style = MaterialTheme.typography.bodyLarge, color = p.text)
                                    }
                                    Text(bq?.sourceNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                val more = session.roundIndex < session.totalRounds
                ExpressivePrimaryButton(
                    label = if (more) "Next round (${session.roundIndex + 1}/${session.totalRounds})" else "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        if (more) session.advanceNextRound(s.playerSlots.size, hub.contentLevel, partySecureRng)
                        else session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng)
                    }
                )
            }
        }
    }
}
