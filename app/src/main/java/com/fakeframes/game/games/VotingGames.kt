package com.fakeframes.game.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fakeframes.game.ConfettiOverlay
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
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.Spacing
import kotlin.random.Random

enum class VotingGamePhase { SETUP, ENTRY_PASS, VOTE_PASS, RESULTS }

/**
 * Shared engine powering #20 Choose One, #32 Comedy Vote, and #49 Anonymous Vote.
 * #49 Anonymous Vote discards individual voter indices immediately, keeping only aggregate counts.
 */
class VotingGamesSession {
    var activeGameId by mutableStateOf("choose_one")
    var phase by mutableStateOf(VotingGamePhase.SETUP)
    var currentPrompt by mutableStateOf<CardDeckPrompt?>(null)
    var roundIndex by mutableIntStateOf(1)
    var totalRounds by mutableIntStateOf(5)
    var switchAllowed by mutableStateOf(false) // #20 Choose One twist

    var activePassIndex by mutableIntStateOf(0)
    var cardRevealed by mutableStateOf(false)

    // #32 Comedy Vote shuffled punchlines (authorIdx to clean text)
    val shuffledComedyLines = mutableStateListOf<Pair<Int, String>>()
    private val pendingEntries = mutableMapOf<Int, String>()

    // Aggregate tallies ONLY (#49 never retains who voted for whom)
    val aggregateTallies = mutableStateMapOf<Int, Int>()
    val optionVotes = mutableStateMapOf<Int, Int>() // 0 = Option A, 1 = Option B
    private val chooseOnePicks = mutableMapOf<Int, Int>() // cleared on round reset
    val winnerIndices = mutableStateListOf<Int>()
    private val recentIds = mutableListOf<String>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == VotingGamePhase.SETUP) {
            activeGameId = gameId
            totalRounds = if (gameId == "comedy_vote") 4 else 5
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = VotingGamePhase.SETUP
        roundIndex = 1
        currentPrompt = null
        activePassIndex = 0
        cardRevealed = false
        shuffledComedyLines.clear()
        pendingEntries.clear()
        aggregateTallies.clear()
        optionVotes.clear()
        chooseOnePicks.clear()
        winnerIndices.clear()
        recentIds.clear()
    }

    fun start(
        gameId: String,
        playerCount: Int,
        level: ContentLevel,
        rng: Random = partySecureRng
    ): Boolean {
        configureFor(gameId)
        val pool = CardDeckBanks.promptsFor(gameId, level)
        if (pool.isEmpty() || playerCount < 2) return false
        roundIndex = 1
        return startNextRound(pool, playerCount, incrementRound = false, rng = rng)
    }

    fun startNextRound(
        pool: List<CardDeckPrompt>,
        playerCount: Int,
        incrementRound: Boolean,
        rng: Random = partySecureRng
    ): Boolean {
        if (incrementRound) {
            if (roundIndex >= totalRounds) {
                resetMatch()
                return true
            }
            roundIndex++
        }
        val candidates = pool.filter { it.id !in recentIds }.ifEmpty {
            recentIds.clear()
            pool
        }
        currentPrompt = candidates[rng.nextInt(candidates.size)].also {
            recentIds.add(it.id)
        }
        activePassIndex = 0
        cardRevealed = false
        shuffledComedyLines.clear()
        pendingEntries.clear()
        aggregateTallies.clear()
        optionVotes.clear()
        chooseOnePicks.clear()
        winnerIndices.clear()
        phase = if (activeGameId == "comedy_vote") VotingGamePhase.ENTRY_PASS else VotingGamePhase.VOTE_PASS
        return true
    }

    fun submitComedyEntry(text: String, playerCount: Int, rng: Random = partySecureRng) {
        val cleaned = text.trim().ifEmpty { "(Silent shrug)" }
        pendingEntries[activePassIndex] = cleaned
        cardRevealed = false
        if (activePassIndex + 1 >= playerCount) {
            shuffledComedyLines.clear()
            shuffledComedyLines.addAll(pendingEntries.entries.map { it.key to it.value }.shuffled(rng))
            pendingEntries.clear()
            activePassIndex = 0
            phase = VotingGamePhase.VOTE_PASS
        } else {
            activePassIndex++
        }
    }

    fun removeFlaggedComedyLine(authorIdx: Int) {
        shuffledComedyLines.removeAll { it.first == authorIdx }
    }

    fun castVote(
        targetKey: Int,
        playerCount: Int,
        onAwardWinnerPoints: (Set<Int>, Int) -> Unit
    ) {
        // #32 forbids voting for own punchline; targets are authorIdx
        if (activeGameId == "comedy_vote" && targetKey == activePassIndex) return

        aggregateTallies[targetKey] = (aggregateTallies[targetKey] ?: 0) + 1
        if (activeGameId == "choose_one") chooseOnePicks[activePassIndex] = targetKey
        cardRevealed = false

        if (activePassIndex + 1 >= playerCount) {
            // Compute outcome cleanly
            winnerIndices.clear()
            when (activeGameId) {
                "choose_one" -> {
                    val countA = aggregateTallies[0] ?: 0
                    val countB = aggregateTallies[1] ?: 0
                    if (countA > 0 && countB > 0 && countA != countB) {
                        val minorityKey = if (countA < countB) 0 else 1
                        val minorityPlayers = chooseOnePicks.filterValues { it == minorityKey }.keys
                        winnerIndices.add(minorityKey)
                        if (minorityPlayers.isNotEmpty()) onAwardWinnerPoints(minorityPlayers, 1)
                    }
                    chooseOnePicks.clear()
                }
                "comedy_vote" -> {
                    shuffledComedyLines.forEach { (author, _) ->
                        val v = aggregateTallies[author] ?: 0
                        if (v > 0) onAwardWinnerPoints(setOf(author), v)
                    }
                    val top = aggregateTallies.values.maxOrNull() ?: 0
                    if (top > 0) {
                        val best = aggregateTallies.filterValues { it == top }.keys
                        winnerIndices.addAll(best)
                        onAwardWinnerPoints(best, 1) // winner bonus
                    }
                }
                "anonymous_vote" -> {
                    val top = aggregateTallies.values.maxOrNull() ?: 0
                    if (top > 0) {
                        winnerIndices.addAll(aggregateTallies.filterValues { it == top }.keys)
                    }
                }
            }
            phase = VotingGamePhase.RESULTS
        } else {
            activePassIndex++
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VotingGameScreen(
    gameId: String,
    s: GameState,
    session: VotingGamesSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val hub = s.hubState
    val pool = remember(gameId, hub.contentLevel) { CardDeckBanks.promptsFor(gameId, hub.contentLevel) }
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    PinnedScreenScaffold(fillMaxViewport = session.phase == VotingGamePhase.RESULTS) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase in setOf(VotingGamePhase.ENTRY_PASS, VotingGamePhase.VOTE_PASS),
            onBack = {
                if (session.phase in setOf(VotingGamePhase.ENTRY_PASS, VotingGamePhase.VOTE_PASS)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            VotingGamePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.category.label.uppercase()} · ${pool.size} PROMPTS", color = p.successText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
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
                if (gameId == "choose_one") {
                    ExpressiveSwitchRow(
                        title = "Allow side-switch moment",
                        subtitle = "Players can debate briefly before locking",
                        checked = session.switchAllowed,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.switchAllowed = it }
                    )
                }
                ExpressivePrimaryButton(
                    label = "Start ${def.title}",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers && pool.isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng) }
                )
            }

            VotingGamePhase.ENTRY_PASS -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                val writer = s.playerSlots.getOrElse(session.activePassIndex) { PlayerSlot(1, "Player 1") }
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "ROUND ${session.roundIndex}/${session.totalRounds} · COMEDY LINE",
                        recipientName = writer.name,
                        subtitle = "Pass privately so you can type a funny punchline.",
                        ctaLabel = "Write my punchline",
                        accentColor = p.lemon,
                        onAccentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onReveal = { session.cardRevealed = true }
                    )
                } else {
                    var line by remember(session.roundIndex, session.activePassIndex) { mutableStateOf("") }
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("${writer.name.uppercase()} WRITES:", color = p.accentText)
                            Text(prompt.title, style = MaterialTheme.typography.titleLarge, color = p.text)
                            TextField(
                                value = line,
                                onValueChange = { if (it.length <= 70) line = it },
                                placeholder = { Text("Write a punchline (no targeting friends)") },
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
                        label = "Lock & pass phone",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = line.trim().isNotEmpty(),
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.CONFIRM)
                            session.submitComedyEntry(line, s.playerSlots.size, partySecureRng)
                        }
                    )
                }
            }

            VotingGamePhase.VOTE_PASS -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                val voter = s.playerSlots.getOrElse(session.activePassIndex) { PlayerSlot(1, "Player 1") }
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "SECRET VOTE ${session.activePassIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = voter.name,
                        subtitle = if (gameId == "anonymous_vote") "Your individual vote is never stored—only room totals survive." else "Tap privately without showing neighbors.",
                        ctaLabel = "Vote privately",
                        accentColor = p.coral,
                        onAccentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onReveal = { session.cardRevealed = true }
                    )
                } else {
                    Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            SectionLabel(prompt.categoryTag.uppercase(), color = p.accentText)
                            Text(prompt.title, style = MaterialTheme.typography.titleLarge, color = p.text)
                        }
                    }
                    val onVote: (Int) -> Unit = { targetKey ->
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.castVote(targetKey, s.playerSlots.size) { winners, pts ->
                            s.awardIndices(winners, pts)
                        }
                    }
                    when {
                        prompt.optionA.isNotBlank() && prompt.optionB.isNotBlank() -> {
                            ExpressivePrimaryButton(
                                label = "Option A: ${prompt.optionA}",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = { onVote(0) }
                            )
                            ExpressivePrimaryButton(
                                label = "Option B: ${prompt.optionB}",
                                containerColor = p.sky,
                                contentColor = p.onSky,
                                animationsOn = animationsOn,
                                onClick = { onVote(1) }
                            )
                        }
                        gameId == "comedy_vote" -> {
                            session.shuffledComedyLines.forEachIndexed { idx, (author, line) ->
                                if (author != session.activePassIndex) {
                                    DealCard(cardKey = "${session.roundIndex}_$idx", index = idx, animationsOn = animationsOn) {
                                        Surface(
                                            onClick = { onVote(author) },
                                            shape = FakeFrameShapes.pill,
                                            color = p.surface,
                                            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = line,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = p.text,
                                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                s.playerSlots.forEachIndexed { idx, slot ->
                                    ExpressiveChip(
                                        label = slot.name,
                                        selected = false,
                                        selectedColor = p.coral,
                                        selectedContentColor = p.onCoral,
                                        animationsOn = animationsOn,
                                        onClick = { onVote(idx) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            VotingGamePhase.RESULTS -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SectionLabel(if (gameId == "anonymous_vote") "AGGREGATE TOTALS ONLY" else "VOTES ARE IN", color = p.successText)
                        Text(prompt.title, style = MaterialTheme.typography.titleLarge, color = p.text)
                    }
                }

                if (prompt.optionA.isNotBlank() && prompt.optionB.isNotBlank()) {
                    val vA = session.aggregateTallies[0] ?: 0
                    val vB = session.aggregateTallies[1] ?: 0
                    BarGrowVoteRow(
                        player = PlayerSlot(1, prompt.optionA, 0, 0),
                        playerIndex = 0,
                        votes = vA,
                        maxVotes = maxOf(1, vA, vB),
                        isWinner = (vA >= vB && vA > 0),
                        animationsOn = animationsOn
                    )
                    BarGrowVoteRow(
                        player = PlayerSlot(2, prompt.optionB, 3, 3),
                        playerIndex = 1,
                        votes = vB,
                        maxVotes = maxOf(1, vA, vB),
                        isWinner = (vB >= vA && vB > 0),
                        animationsOn = animationsOn
                    )
                } else if (gameId == "comedy_vote") {
                    val maxV = (session.aggregateTallies.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    session.shuffledComedyLines.forEach { (author, line) ->
                        val v = session.aggregateTallies[author] ?: 0
                        val authorSlot = s.playerSlots.getOrNull(author) ?: PlayerSlot(author + 1, "Player")
                        BarGrowVoteRow(
                            player = authorSlot.copy(name = "${authorSlot.name}: $line"),
                            playerIndex = author,
                            votes = v,
                            maxVotes = maxV,
                            isWinner = author in session.winnerIndices,
                            animationsOn = animationsOn
                        )
                    }
                } else {
                    val maxV = (session.aggregateTallies.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    s.playerSlots.forEachIndexed { idx, slot ->
                        BarGrowVoteRow(
                            player = slot,
                            playerIndex = idx,
                            votes = session.aggregateTallies[idx] ?: 0,
                            maxVotes = maxV,
                            isWinner = idx in session.winnerIndices,
                            animationsOn = animationsOn
                        )
                    }
                }

                Spacer(Modifier.weight(1f, fill = true))

                if (gameId != "anonymous_vote") {
                    EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                }

                val hasMore = session.roundIndex < session.totalRounds
                ExpressivePrimaryButton(
                    label = if (hasMore) "Next prompt (${session.roundIndex + 1}/${session.totalRounds})" else "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        if (hasMore) session.startNextRound(pool, s.playerSlots.size, incrementRound = true, rng = partySecureRng)
                        else session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng)
                    }
                )
            }
        }
    }
}
