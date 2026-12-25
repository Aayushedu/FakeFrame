package com.fakeframes.game.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.fakeframes.game.LifecycleTimerTicker
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.LocalShowSnackbar
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.MotionTokens
import com.fakeframes.game.NonRepeatingDeck
import com.fakeframes.game.PartyRoundTimer
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.RoundTimerBar
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing
import kotlin.random.Random

enum class CardDeckPhase { SETUP, HANDOFF_SECRET, PLAY, SUMMARY }

/**
 * Shared engine powering all 9 Card Deck family games (#5, #6, #12, #17, #18, #27, #28, #29, #35).
 * Pure Kotlin state logic, unit testable with zero Android dependencies.
 */
class CardDeckSession {
    var activeGameId by mutableStateOf("party_card_mix")
    var phase by mutableStateOf(CardDeckPhase.SETUP)
    var cardsDrawn by mutableIntStateOf(0)
    var targetTotalCards by mutableIntStateOf(15)
    var activePlayerIndex by mutableIntStateOf(0)
    var currentCard by mutableStateOf<CardDeckPrompt?>(null)

    var showFollowUp by mutableStateOf(false)
    var showSafeAlternative by mutableStateOf(false)
    var tabletopFacingSplit by mutableStateOf(true) // used in #27 Couple Connection
    var optionalScoring by mutableStateOf(true)
    var beKindPaused by mutableStateOf(false) // used in #28 Open Table
    val openTableTimer = PartyRoundTimer(30)

    // Game-specific trackers
    val sessionPoints = mutableStateMapOf<Int, Int>()
    val answerCounts = mutableStateMapOf<Int, Int>() // #5 Open Book
    val penaltyCounts = mutableStateMapOf<Int, Int>() // #5 Wild Card
    val passItOnUsed = mutableStateMapOf<Int, Boolean>() // #5 once per player
    val fingersLeft = mutableStateMapOf<Int, Int>() // #18 NHIE starts at 5
    val checkedFingerPlayers = mutableStateListOf<Int>() // #18 toggled players for card
    val matchedFavoritePlayers = mutableStateListOf<Int>() // #29 Know My Favorites
    var subjectSecretAnswer by mutableStateOf("") // #29 written privately
    var subjectAnswerRevealed by mutableStateOf(false) // #29
    var hotSeatPredictorIdx by mutableIntStateOf(-1) // #12
    val skipTracker = FreeSkipTracker(2)
    private var lastDrawIndex = 0
    private val recentIds = mutableListOf<String>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == CardDeckPhase.SETUP) {
            activeGameId = gameId
            targetTotalCards = when (gameId) {
                "never_have_i_ever" -> 15
                "know_my_favorites" -> 5
                "deep_questions", "couple_connection" -> 12
                else -> 15
            }
            optionalScoring = gameId !in setOf("deep_questions", "couple_connection")
            tabletopFacingSplit = gameId == "couple_connection"
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = CardDeckPhase.SETUP
        cardsDrawn = 0
        activePlayerIndex = 0
        currentCard = null
        showFollowUp = false
        showSafeAlternative = false
        beKindPaused = false
        openTableTimer.stop()
        sessionPoints.clear()
        answerCounts.clear()
        penaltyCounts.clear()
        passItOnUsed.clear()
        fingersLeft.clear()
        checkedFingerPlayers.clear()
        matchedFavoritePlayers.clear()
        subjectSecretAnswer = ""
        subjectAnswerRevealed = false
        hotSeatPredictorIdx = -1
        skipTracker.reset()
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
        cardsDrawn = 0
        activePlayerIndex = 0
        if (gameId == "never_have_i_ever") {
            for (i in 0 until playerCount) fingersLeft[i] = 5
        }
        return drawNext(pool, playerCount, advanceTurn = false, rng = rng)
    }

    fun drawNext(
        pool: List<CardDeckPrompt>,
        playerCount: Int,
        advanceTurn: Boolean,
        rng: Random = partySecureRng
    ): Boolean {
        if (pool.isEmpty()) return false
        if (advanceTurn && cardsDrawn >= targetTotalCards) {
            openTableTimer.stop()
            phase = CardDeckPhase.SUMMARY
            return true
        }
        if (advanceTurn && playerCount > 0) {
            activePlayerIndex = (activePlayerIndex + 1) % playerCount
        }
        checkedFingerPlayers.clear()
        matchedFavoritePlayers.clear()
        subjectSecretAnswer = ""
        subjectAnswerRevealed = false
        showFollowUp = false
        showSafeAlternative = false
        beKindPaused = false

        // #6 Truth or Challenge: 6th turn deals a Group Challenge when available
        val nextNum = cardsDrawn + 1
        val candidates = if (activeGameId == "truth_or_challenge" && nextNum % 6 == 0) {
            pool.filter { it.isGroupChallenge && it.id !in recentIds }.ifEmpty { pool.filter { it.isGroupChallenge }.ifEmpty { pool } }
        } else if (activeGameId == "deep_questions") {
            // Tier progression: 1..4 Tier 1, 5..9 Tier 2, 10..11 Tier 3, final = Gratitude
            val tierKey = when {
                nextNum >= targetTotalCards -> "Gratitude"
                nextNum > (targetTotalCards * 2) / 3 -> "Tier 3"
                nextNum > targetTotalCards / 3 -> "Tier 2"
                else -> "Tier 1"
            }
            pool.filter { it.categoryTag.startsWith(tierKey) && it.id !in recentIds }
                .ifEmpty { pool.filter { it.id !in recentIds }.ifEmpty { pool } }
        } else {
            pool.filter { it.id !in recentIds }.ifEmpty {
                recentIds.clear()
                pool
            }
        }
        val picked = candidates[rng.nextInt(candidates.size)]
        recentIds.add(picked.id)
        if (recentIds.size >= pool.size) recentIds.removeAt(0)
        currentCard = picked
        cardsDrawn = nextNum

        if (activeGameId == "open_table") {
            openTableTimer.start(30)
        } else {
            openTableTimer.stop()
        }

        phase = if (activeGameId == "know_my_favorites") {
            CardDeckPhase.HANDOFF_SECRET
        } else {
            CardDeckPhase.PLAY
        }
        return true
    }

    fun lockFavoriteAnswer(answer: String) {
        subjectSecretAnswer = answer.trim().ifEmpty { "(Secret pick)" }
        subjectAnswerRevealed = false
        phase = CardDeckPhase.PLAY
    }

    fun addSessionPoint(playerIdx: Int, pts: Int) {
        sessionPoints[playerIdx] = ((sessionPoints[playerIdx] ?: 0) + pts).coerceAtLeast(0)
    }

    fun recordAnswerOrPenalty(
        tookPenalty: Boolean,
        playerCount: Int,
        pool: List<CardDeckPrompt>,
        rng: Random,
        onScoreDelta: (Int, Int) -> Unit
    ) {
        val idx = activePlayerIndex
        if (tookPenalty) {
            penaltyCounts[idx] = (penaltyCounts[idx] ?: 0) + 1
        } else {
            answerCounts[idx] = (answerCounts[idx] ?: 0) + 1
        }
        addSessionPoint(idx, 1)
        onScoreDelta(idx, 1)
        drawNext(pool, playerCount, advanceTurn = true, rng = rng)
    }

    fun passItOn(targetPlayerIdx: Int, playerCount: Int): Boolean {
        if (passItOnUsed[activePlayerIndex] == true || targetPlayerIdx !in 0 until playerCount || targetPlayerIdx == activePlayerIndex) {
            return false
        }
        passItOnUsed[activePlayerIndex] = true
        activePlayerIndex = targetPlayerIdx
        return true
    }

    fun recordFreeSkip(
        playerCount: Int,
        pool: List<CardDeckPrompt>,
        rng: Random,
        onScoreDelta: (Int, Int) -> Unit
    ): Int {
        val cost = skipTracker.recordSkip(activePlayerIndex)
        if (cost > 0 && optionalScoring) {
            addSessionPoint(activePlayerIndex, -cost)
            onScoreDelta(activePlayerIndex, -cost)
        }
        drawNext(pool, playerCount, advanceTurn = true, rng = rng)
        return cost
    }

    fun swapCard(playerCount: Int) {
        if (playerCount < 2) return
        activePlayerIndex = (activePlayerIndex + 1) % playerCount
    }

    fun toggleFinger(playerIdx: Int) {
        if (playerIdx in checkedFingerPlayers) checkedFingerPlayers.remove(playerIdx)
        else checkedFingerPlayers.add(playerIdx)
    }

    fun confirmNhieCard(playerCount: Int, pool: List<CardDeckPrompt>, rng: Random) {
        checkedFingerPlayers.forEach { idx ->
            fingersLeft[idx] = ((fingersLeft[idx] ?: 5) - 1).coerceAtLeast(0)
        }
        val aliveCount = (0 until playerCount).count { (fingersLeft[it] ?: 0) > 0 }
        if (aliveCount <= 1 && playerCount >= 2) {
            phase = CardDeckPhase.SUMMARY
        } else {
            drawNext(pool, playerCount, advanceTurn = true, rng = rng)
        }
    }

    fun toggleFavoriteMatch(playerIdx: Int) {
        if (playerIdx == activePlayerIndex) return
        if (playerIdx in matchedFavoritePlayers) matchedFavoritePlayers.remove(playerIdx)
        else matchedFavoritePlayers.add(playerIdx)
    }

    fun scoreFavoriteMatches(onScoreDelta: (Int, Int) -> Unit) {
        val isLeastFav = currentCard?.categoryTag == "Least Favorite" || cardsDrawn == targetTotalCards
        val pts = if (isLeastFav) 2 else 1
        matchedFavoritePlayers.forEach { idx ->
            addSessionPoint(idx, pts)
            onScoreDelta(idx, pts)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardDeckGameScreen(
    gameId: String,
    s: GameState,
    session: CardDeckSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val showSnackbar = LocalShowSnackbar.current
    val hub = s.hubState
    val pool = remember(gameId, hub.contentLevel) { CardDeckBanks.promptsFor(gameId, hub.contentLevel) }
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    if (session.phase == CardDeckPhase.PLAY && gameId == "open_table" && !session.beKindPaused) {
        LifecycleTimerTicker(timer = session.openTableTimer, feedback = feedback) {}
    }

    // 2-player facing tabletop mode for Couple Connection (#27)
    if (gameId == "couple_connection" && session.phase == CardDeckPhase.PLAY && session.tabletopFacingSplit) {
        val card = session.currentCard
        val pA = s.playerSlots.getOrNull(0) ?: PlayerSlot(1, "Player 1")
        val pB = s.playerSlots.getOrNull(1) ?: PlayerSlot(2, "Player 2")
        if (card != null) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.sm)) {
                    ScreenHeader(
                        title = def.title,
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
                    activeIsA = session.activePlayerIndex % 2 == 0,
                    scoreLabelA = "${session.cardsDrawn}/${session.targetTotalCards}",
                    scoreLabelB = card.categoryTag,
                    animationsOn = animationsOn,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    topHalfContent = {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (session.showFollowUp && card.followUp.isNotBlank()) {
                            Text("Follow-up: ${card.followUp}", style = MaterialTheme.typography.bodySmall, color = p.accentText, textAlign = TextAlign.Center)
                        }
                    },
                    centerBridge = {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(
                                label = if (session.showFollowUp) "Follow-up shown" else "Follow-up",
                                animationsOn = animationsOn,
                                onClick = { session.showFollowUp = !session.showFollowUp },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePrimaryButton(
                                label = "Next card",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.CARD_FLIP)
                                    session.drawNext(pool, s.playerSlots.size, advanceTurn = true, rng = partySecureRng)
                                },
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                    },
                    bottomHalfContent = {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = card.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (session.showFollowUp && card.followUp.isNotBlank()) {
                            Text("Follow-up: ${card.followUp}", style = MaterialTheme.typography.bodySmall, color = p.accentText, textAlign = TextAlign.Center)
                        }
                    }
                )
            }
            return
        }
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == CardDeckPhase.PLAY) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase in setOf(CardDeckPhase.HANDOFF_SECRET, CardDeckPhase.PLAY),
            onBack = {
                if (session.phase in setOf(CardDeckPhase.HANDOFF_SECRET, CardDeckPhase.PLAY)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            CardDeckPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.category.label.uppercase()} · ${pool.size} CARDS READY", color = p.accentText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                        Text(
                            "House rule penalty: ${hub.selectedPenalty.label} · Free skips: 2 per player.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }

                if (gameId in setOf("either_or", "party_card_mix")) {
                    ExpressiveSwitchRow(
                        title = if (gameId == "either_or") "Rebel minority scoring (+1 pt)" else "Score +1 pt per completed card",
                        subtitle = if (session.optionalScoring) "Live scoreboard updates" else "Casual conversation mode",
                        checked = session.optionalScoring,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.optionalScoring = it }
                    )
                }

                if (gameId == "couple_connection") {
                    ExpressiveSwitchRow(
                        title = "2P Facing Tabletop Layout",
                        subtitle = if (session.tabletopFacingSplit) "Splits 50/50 rotated halves for sitting face-to-face" else "Single upright shared card",
                        checked = session.tabletopFacingSplit,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.tabletopFacingSplit = it }
                    )
                }

                SectionLabel("DECK LENGTH")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(8, 12, 15, 20).forEach { cnt ->
                        ExpressiveChip(
                            label = "$cnt cards",
                            selected = session.targetTotalCards == cnt,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { session.targetTotalCards = cnt }
                        )
                    }
                }

                if (!validPlayers) {
                    Text(
                        "Needs at least ${def.minPlayers} players (currently ${s.playerSlots.size}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.dangerText
                    )
                }

                ExpressivePrimaryButton(
                    label = "Deal ${def.title}",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers && pool.isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng)
                    }
                )
            }

            CardDeckPhase.HANDOFF_SECRET -> {
                val subj = s.playerSlots.getOrElse(session.activePlayerIndex) { PlayerSlot(1, "Player 1") }
                var draftText by remember(session.cardsDrawn) { mutableStateOf("") }
                val card = session.currentCard ?: return@PinnedScreenScaffold
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("${subj.name.uppercase()} ONLY · ${card.categoryTag.uppercase()}", color = p.accentText)
                        Text(card.title, style = MaterialTheme.typography.headlineMedium, color = p.text)
                        TextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 45) draftText = it },
                            placeholder = { Text("Enter your private pick...") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = p.surfaceHigh,
                                unfocusedContainerColor = p.surfaceHigh,
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Lock my pick & show prompt",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = draftText.trim().isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.lockFavoriteAnswer(draftText)
                    }
                )
            }

            CardDeckPhase.PLAY -> {
                val card = session.currentCard ?: return@PinnedScreenScaffold
                val activePlayer = s.playerSlots.getOrElse(session.activePlayerIndex) { PlayerSlot(1, "Player 1") }
                val skipsLeft = session.skipTracker.freeSkipsLeft(session.activePlayerIndex)

                // Top Turn Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    PlayerAvatar(player = activePlayer, index = session.activePlayerIndex, size = SizeTokens.avatarDefault, animationsOn = animationsOn)
                    Column(Modifier.weight(1f)) {
                        SectionLabel(if (gameId == "know_my_favorites") "SUBJECT" else "YOUR TURN")
                        Text(activePlayer.name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                        Text(
                            text = if (skipsLeft > 0) "Free skips $skipsLeft" else "Skips -1 pt",
                            color = if (skipsLeft > 0) p.accentText else p.dangerText,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                }

                if (gameId == "open_table") {
                    RoundTimerBar(timer = session.openTableTimer, animationsOn = animationsOn, feedback = feedback)
                }

                // Stacked Card Visual matching TalkCard.dc.html + Fill available height cleanly
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .heightIn(min = 240.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(start = 18.dp, end = 18.dp, top = 16.dp)
                            .background(p.surface, RoundedCornerShape(36.dp, 36.dp, 36.dp, 14.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(start = 9.dp, end = 9.dp, top = 8.dp)
                            .background(p.surfaceHigh, RoundedCornerShape(36.dp, 36.dp, 36.dp, 14.dp))
                    )
                    DealCard(
                        cardKey = "${session.cardsDrawn}_${card.id}",
                        animationsOn = animationsOn,
                        modifier = Modifier.matchParentSize()
                    ) {
                        val cardBg = when {
                            card.isGroupChallenge -> p.pink
                            gameId == "party_card_mix" -> p.lemon
                            gameId == "deep_questions" -> p.sky
                            else -> p.lemon
                        }
                        val cardFg = when {
                            card.isGroupChallenge -> p.onPink
                            gameId == "deep_questions" -> p.onSky
                            else -> p.onLemon
                        }
                        ExpressiveHeroCard(
                            cornerIndex = 0,
                            containerColor = cardBg,
                            blobColor = Color.White.copy(alpha = 0.25f),
                            animationsOn = animationsOn,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(Spacing.xl),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                    Surface(shape = FakeFrameShapes.pill, color = cardFg) {
                                        Text(
                                            text = card.categoryTag,
                                            color = cardBg,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                                        )
                                    }
                                    Surface(shape = FakeFrameShapes.pill, color = cardFg.copy(alpha = 0.14f)) {
                                        Text(
                                            text = "Card ${session.cardsDrawn} of ${session.targetTotalCards}",
                                            color = cardFg,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (card.optionA.isNotBlank() && card.optionB.isNotBlank()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Text(card.title, style = MaterialTheme.typography.titleMedium, color = cardFg.copy(alpha = 0.85f))
                                        Text("A: ${card.optionA}", style = MaterialTheme.typography.headlineMedium, color = cardFg, fontWeight = FontWeight.ExtraBold)
                                        Text("OR", style = MaterialTheme.typography.labelLarge, color = cardFg.copy(alpha = 0.7f))
                                        Text("B: ${card.optionB}", style = MaterialTheme.typography.headlineMedium, color = cardFg, fontWeight = FontWeight.ExtraBold)
                                    }
                                } else {
                                    Text(
                                        text = card.title,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = cardFg,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                if (session.showSafeAlternative && card.safeAlternative.isNotBlank()) {
                                    Surface(shape = FakeFrameShapes.medium, color = cardFg.copy(alpha = 0.14f)) {
                                        Text(
                                            text = "Safe alternative: ${card.safeAlternative}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = cardFg,
                                            modifier = Modifier.padding(Spacing.md)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode-specific interactive area + controls
                when (gameId) {
                    "answer_or_penalty" -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressivePrimaryButton(
                                label = "Answered (+1)",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.SUCCESS)
                                    session.recordAnswerOrPenalty(false, s.playerSlots.size, pool, partySecureRng) { i, d -> s.adjustPlayerScore(i, d) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePrimaryButton(
                                label = "Penalty (+1)",
                                containerColor = p.pink,
                                contentColor = p.onPink,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.CONFIRM)
                                    showSnackbar?.invoke(hub.selectedPenalty.promptLine, null, null)
                                    session.recordAnswerOrPenalty(true, s.playerSlots.size, pool, partySecureRng) { i, d -> s.adjustPlayerScore(i, d) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(
                                label = if (skipsLeft > 0) "Skip safely" else "Skip (-1)",
                                animationsOn = animationsOn,
                                onClick = { session.recordFreeSkip(s.playerSlots.size, pool, partySecureRng) { i, d -> s.adjustPlayerScore(i, d) } },
                                modifier = Modifier.weight(1f)
                            )
                            val canPassOn = session.passItOnUsed[session.activePlayerIndex] != true && s.playerSlots.size >= 2
                            ExpressiveSecondaryButton(
                                label = "Pass it on",
                                enabled = canPassOn,
                                animationsOn = animationsOn,
                                onClick = {
                                    val target = (session.activePlayerIndex + 1) % s.playerSlots.size
                                    if (session.passItOn(target, s.playerSlots.size)) {
                                        showSnackbar?.invoke("Passed to ${s.playerSlots[target].name}!", null, null)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    "never_have_i_ever" -> {
                        SectionLabel("TAP ANYONE WHO HAS DONE IT (-1 FINGER)")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            s.playerSlots.forEachIndexed { idx, slot ->
                                val fLeft = session.fingersLeft[idx] ?: 5
                                val marked = idx in session.checkedFingerPlayers
                                ExpressiveChip(
                                    label = "${slot.name} ($fLeft)",
                                    selected = marked,
                                    selectedColor = p.coral,
                                    selectedContentColor = p.onCoral,
                                    animationsOn = animationsOn,
                                    onClick = { session.toggleFinger(idx) }
                                )
                            }
                        }
                        ExpressivePrimaryButton(
                            label = "Apply fingers & next card",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.CONFIRM)
                                session.confirmNhieCard(s.playerSlots.size, pool, partySecureRng)
                            }
                        )
                    }

                    "know_my_favorites" -> {
                        if (!session.subjectAnswerRevealed) {
                            ExpressivePrimaryButton(
                                label = "Everyone guessed · Reveal answer",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.CARD_FLIP)
                                    session.subjectAnswerRevealed = true
                                }
                            )
                        } else {
                            ResultPop(popKey = session.cardsDrawn, animationsOn = animationsOn) {
                                Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        SectionLabel("${activePlayer.name.uppercase()} WROTE:", color = p.successText)
                                        Text(session.subjectSecretAnswer, style = MaterialTheme.typography.headlineSmall, color = p.text, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                s.playerSlots.forEachIndexed { idx, slot ->
                                    if (idx != session.activePlayerIndex) {
                                        val isLeast = card.categoryTag == "Least Favorite" || session.cardsDrawn == session.targetTotalCards
                                        ExpressiveChip(
                                            label = "${slot.name} (${if (isLeast) "+2" else "+1"})",
                                            selected = idx in session.matchedFavoritePlayers,
                                            selectedColor = p.mint,
                                            selectedContentColor = p.onMint,
                                            animationsOn = animationsOn,
                                            onClick = { session.toggleFavoriteMatch(idx) }
                                        )
                                    }
                                }
                            }
                            ExpressivePrimaryButton(
                                label = "Award matches & next",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = {
                                    session.scoreFavoriteMatches { i, pts -> s.adjustPlayerScore(i, pts) }
                                    session.drawNext(pool, s.playerSlots.size, advanceTurn = true, rng = partySecureRng)
                                }
                            )
                        }
                    }

                    "open_table" -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(
                                label = if (session.beKindPaused) "Resume timer" else "Be kind pause",
                                animationsOn = animationsOn,
                                onClick = {
                                    session.beKindPaused = !session.beKindPaused
                                    if (session.beKindPaused) session.openTableTimer.pause(false) else session.openTableTimer.resume()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressiveSecondaryButton(
                                label = "Good point (+1)",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.SUCCESS)
                                    session.addSessionPoint(session.activePlayerIndex, 1)
                                    s.adjustPlayerScore(session.activePlayerIndex, 1)
                                    showSnackbar?.invoke("Good point token awarded to ${activePlayer.name}!", null, null)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ExpressivePrimaryButton(
                            label = "Next speaker / card",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { session.drawNext(pool, s.playerSlots.size, advanceTurn = true, rng = partySecureRng) }
                        )
                    }

                    else -> {
                        if (gameId == "either_or" && session.optionalScoring) {
                            SectionLabel("REBEL MINORITY? TAP PLAYERS FOR +1")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                s.playerSlots.forEachIndexed { idx, slot ->
                                    ExpressiveChip(
                                        label = "${slot.name} +1",
                                        selected = false,
                                        selectedColor = p.mint,
                                        selectedContentColor = p.onMint,
                                        animationsOn = animationsOn,
                                        onClick = {
                                            feedback?.trigger(HapticEvent.SELECT)
                                            session.addSessionPoint(idx, 1)
                                            s.adjustPlayerScore(idx, 1)
                                            showSnackbar?.invoke("+1 Rebel point to ${slot.name}", null, null)
                                        }
                                    )
                                }
                            }
                        }

                        ExpressivePrimaryButton(
                            label = if (gameId == "deep_questions") "Next question" else "Done · Next card",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.SUCCESS)
                                if (session.optionalScoring && gameId in setOf("truth_or_challenge", "party_card_mix")) {
                                    session.addSessionPoint(session.activePlayerIndex, 1)
                                    s.adjustPlayerScore(session.activePlayerIndex, 1)
                                }
                                session.drawNext(pool, s.playerSlots.size, advanceTurn = true, rng = partySecureRng)
                            }
                        )

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(
                                label = if (skipsLeft > 0 || !session.optionalScoring) "Skip safely" else "Skip (-1)",
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.TAP)
                                    session.recordFreeSkip(s.playerSlots.size, pool, partySecureRng) { i, d -> s.adjustPlayerScore(i, d) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (gameId == "deep_questions") {
                                ExpressiveSecondaryButton(
                                    label = "Swap player",
                                    animationsOn = animationsOn,
                                    onClick = { session.swapCard(s.playerSlots.size) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (card.safeAlternative.isNotBlank()) {
                                ExpressiveSecondaryButton(
                                    label = "Safe alt",
                                    animationsOn = animationsOn,
                                    onClick = { session.showSafeAlternative = !session.showSafeAlternative },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                ExpressiveSecondaryButton(
                                    label = "Group penalty",
                                    containerColor = p.surfaceHigh,
                                    contentColor = p.dangerText,
                                    animationsOn = animationsOn,
                                    onClick = {
                                        showSnackbar?.invoke(hub.selectedPenalty.promptLine, null, null)
                                        session.drawNext(pool, s.playerSlots.size, advanceTurn = true, rng = partySecureRng)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            CardDeckPhase.SUMMARY -> {
                if (session.optionalScoring || gameId == "never_have_i_ever") ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.title.uppercase()} COMPLETE", color = p.successText)
                        val titleMsg = when (gameId) {
                            "answer_or_penalty" -> {
                                val openBook = session.answerCounts.maxByOrNull { it.value }?.key?.let { s.playerSlots.getOrNull(it)?.name }
                                val wildCard = session.penaltyCounts.maxByOrNull { it.value }?.key?.let { s.playerSlots.getOrNull(it)?.name }
                                "Open Book: ${openBook ?: "Everyone"} · Wild Card: ${wildCard ?: "None"}"
                            }
                            "never_have_i_ever" -> {
                                val topF = s.playerSlots.indices.maxOfOrNull { session.fingersLeft[it] ?: 0 } ?: 0
                                val champs = s.playerSlots.indices.filter { (session.fingersLeft[it] ?: 0) == topF }
                                    .mapNotNull { s.playerSlots.getOrNull(it)?.name }
                                "Remaining finger champ(s): ${champs.joinToString(", ")}"
                            }
                            "deep_questions", "couple_connection" -> "Thanks for sharing honestly together!"
                            else -> "All ${session.cardsDrawn} cards wrapped up!"
                        }
                        Text(titleMsg, style = MaterialTheme.typography.headlineMedium, color = p.text)
                    }
                }

                if (session.optionalScoring) {
                    EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                }

                ExpressivePrimaryButton(
                    label = "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, hub.contentLevel, partySecureRng) }
                )
                ExpressiveSecondaryButton(
                    label = "Back to All games",
                    animationsOn = animationsOn,
                    onClick = {
                        session.resetMatch()
                        s.navigateTo("party_hub")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
