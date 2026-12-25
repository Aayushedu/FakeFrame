package com.fakeframes.game.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.Spacing
import com.fakeframes.game.playerColorPalette
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

object DialAndGridBanks {
    // 32 reaction scenarios for #15 Secret Scale (1-10 Intensity Lineup)
    val intensityScenarios: List<String> = listOf(
        "You spot a giant spider casually sitting inside your sneaker.",
        "Your favorite snack drops cleanly onto your own shoe in slow motion.",
        "Opening a mystery gift box that turns out to be one sock.",
        "Realizing you replied 'you too!' after someone wished you happy birthday.",
        "Your phone slips at the edge of a staircase and lands upright unscathed.",
        "Discovering extra fries hidden cleanly at the bottom of the bag.",
        "Trying to act completely calm when your favorite celebrity walks past.",
        "Tasting coffee expecting it sweet and discovering someone salted it.",
        "Hearing your morning alarm ring on Saturday by complete accident.",
        "Spotting your strict boss or teacher seated right beside you at cinema.",
        "Trying to parallel park calmly while four people watch silently.",
        "Stepping barefoot onto a stray ice cube on the kitchen floor.",
        "Opening the fridge at midnight only to find your saved cake gone.",
        "Hearing someone mispronounce a tiny word seriously in a dramatic scene.",
        "Trying to sneeze silently during an ultra-quiet movie theater trailer.",
        "Catching a rogue falling mug in midair with zero witnesses.",
        "Reading a surprise plot twist in a book at 2 AM without sleeping.",
        "Hearing fireworks start literally two inches outside your window.",
        "Discovering you forgot your umbrella right as monsoon rain hits.",
        "Ordering spicy level 10 thinking 'it won't be too hot' on bite one.",
        "Trying to stay awake gracefully during a warm sunny 2 PM lecture.",
        "Getting upgraded suddenly to front-row seats at a packed concert.",
        "Finding 20 crisp cash bills inside an old winter jacket pocket.",
        "Trying to open an impossible child-proof jar calmly in front of guests.",
        "Seeing the exact person you were just gently gossiping nicely about enter.",
        "Watching your favorite underdog sports team score in the final 2 seconds.",
        "Realizing your mic wasn't muted while humming loudly at home.",
        "Stepping cleanly out of rain into a warm bright bakery shop.",
        "Hearing three tiny suspicious creaks upstairs in an empty house.",
        "Receiving 'hey we need to talk' followed two minutes later by 'about snacks'.",
        "Trying to suppress an unstoppable laugh at a deeply serious wedding.",
        "Completing a puzzle at 99% and immediately finding the missing last piece."
    )

    // 30 strictly upbeat & kind 2-axis trait pairs for #39 Self-View Grid
    val selfViewAxes: List<Pair<String, String>> = listOf(
        "Morning Lark (1-10)" to "Tidy Planner (1-10)",
        "Cozy Introvert (1-10)" to "Wild Spontaneity (1-10)",
        "Spice Tolerance (1-10)" to "Sweet Tooth (1-10)",
        "Logic Brain (1-10)" to "Daydreamer Artist (1-10)",
        "Patient Listener (1-10)" to "Loud Laugher (1-10)",
        "Beach Vibe (1-10)" to "Mountain Explorer (1-10)",
        "Trivia Nerd (1-10)" to "Fast Improviser (1-10)",
        "Cozy Comfort (1-10)" to "Thrill Seeker (1-10)",
        "Cinema Rewatcher (1-10)" to "Trailer Dodger (1-10)",
        "Playlist DJ (1-10)" to "Calm Humming (1-10)",
        "Over-Packer (1-10)" to "Last-Minute Flyer (1-10)",
        "Snack Sharer (1-10)" to "Menu Explorer (1-10)",
        "Early Arriver (1-10)" to "Scenic Route Taker (1-10)",
        "Home Chef (1-10)" to "Takeout Connoisseur (1-10)",
        "Competitive Gamer (1-10)" to "Pure Cheerleader (1-10)",
        "Rain Lover (1-10)" to "Sunshine Magnet (1-10)",
        "Coffee Devotee (1-10)" to "Herbal Tea Fan (1-10)",
        "Nostalgic Keeper (1-10)" to "Fresh Minimalist (1-10)",
        "Bold Jokester (1-10)" to "Pun Appreciation (1-10)",
        "Night Owl (1-10)" to "Nap Enthusiast (1-10)",
        "Secret Romantic (1-10)" to "Practical Fixer (1-10)",
        "Animal Whisperer (1-10)" to "Plant Parent (1-10)",
        "Story Collector (1-10)" to "Photo Documentarian (1-10)",
        "Clean Poker Face (1-10)" to "Open Book Face (1-10)",
        "Singing Soloist (1-10)" to "Hype-Up Crowd (1-10)",
        "Fast Reader (1-10)" to "Audiobook Wanderer (1-10)",
        "DIY Crafter (1-10)" to "Tech Tinkerer (1-10)",
        "Comfort Re-reader (1-10)" to "Blind Gamble (1-10)",
        "Optimist (1-10)" to "Realist Planner (1-10)",
        "Host Organizer (1-10)" to "Fun Guest Energy (1-10)"
    )
}

enum class DialGridPhase { SETUP, PASS_PRIVATE, PLAY, REVEAL }

/**
 * Shared engine for #15 Secret Scale (1-10 Intensity Lineup) and #39 Self-View Grid.
 */
class DialAndGridSession {
    var activeGameId by mutableStateOf("intensity_scale")
    var phase by mutableStateOf(DialGridPhase.SETUP)
    var roundIndex by mutableIntStateOf(1)
    var totalRounds by mutableIntStateOf(4)

    // #15 Secret Scale (1-10 acting)
    var sorterIdx by mutableIntStateOf(0)
    var silentRoundMode by mutableStateOf(false)
    var currentScenario by mutableStateOf("")
    val actorIndices = mutableStateListOf<Int>()
    val secretNumbers = mutableStateMapOf<Int, Int>() // actorIdx -> 1..10 unique
    val sortedOrder = mutableStateListOf<Int>() // Sorter's arranged order of actorIndices
    var dealCursor by mutableIntStateOf(0)
    var revealed by mutableStateOf(false)

    // #39 Self-View Grid
    var subjectIdx by mutableIntStateOf(0)
    var axisXLabel by mutableStateOf("Funny")
    var axisYLabel by mutableStateOf("Organized")
    var subjectTargetX by mutableIntStateOf(5)
    var subjectTargetY by mutableIntStateOf(5)
    val friendGuesses = mutableStateMapOf<Int, Pair<Int, Int>>() // playerIdx -> (1..10, 1..10)
    var curDotX by mutableIntStateOf(5)
    var curDotY by mutableIntStateOf(5)

    private val recentIds = mutableListOf<Int>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == DialGridPhase.SETUP) {
            activeGameId = gameId
            totalRounds = if (gameId == "intensity_scale") 4 else 4
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = DialGridPhase.SETUP
        roundIndex = 1
        sorterIdx = 0
        subjectIdx = 0
        actorIndices.clear()
        secretNumbers.clear()
        sortedOrder.clear()
        friendGuesses.clear()
        dealCursor = 0
        revealed = false
        recentIds.clear()
    }

    fun start(
        gameId: String,
        playerCount: Int,
        rng: Random = partySecureRng
    ): Boolean {
        if (playerCount < 3) return false
        configureFor(gameId)
        roundIndex = 1
        sorterIdx = rng.nextInt(playerCount)
        subjectIdx = 0
        return prepareRound(playerCount, rng)
    }

    fun prepareRound(playerCount: Int, rng: Random = partySecureRng): Boolean {
        actorIndices.clear()
        secretNumbers.clear()
        sortedOrder.clear()
        friendGuesses.clear()
        dealCursor = 0
        revealed = false
        curDotX = 5
        curDotY = 5

        if (activeGameId == "intensity_scale") {
            val pool = DialAndGridBanks.intensityScenarios
            val avail = pool.indices.filter { it !in recentIds }.ifEmpty { recentIds.clear(); pool.indices.toList() }
            val pick = avail[rng.nextInt(avail.size)]
            recentIds.add(pick)
            currentScenario = pool[pick]

            val actors = (0 until playerCount).filter { it != sorterIdx }
            actorIndices.addAll(actors)
            sortedOrder.addAll(actors)
            val nums = (1..10).shuffled(rng).take(actors.size)
            actors.forEachIndexed { i, actor ->
                secretNumbers[actor] = nums[i]
            }
            phase = DialGridPhase.PASS_PRIVATE
        } else {
            val pool = DialAndGridBanks.selfViewAxes
            val avail = pool.indices.filter { it !in recentIds }.ifEmpty { recentIds.clear(); pool.indices.toList() }
            val pick = avail[rng.nextInt(avail.size)]
            recentIds.add(pick)
            axisXLabel = pool[pick].first
            axisYLabel = pool[pick].second
            subjectTargetX = 5
            subjectTargetY = 5
            val guessers = (0 until playerCount).filter { it != subjectIdx }
            actorIndices.addAll(guessers)
            phase = DialGridPhase.PASS_PRIVATE
        }
        return true
    }

    // #15 Secret Scale actions
    fun advanceIntensityDeal() {
        revealed = false
        if (dealCursor + 1 >= actorIndices.size) {
            phase = DialGridPhase.PLAY
        } else {
            dealCursor++
        }
    }

    fun moveSortedUp(pos: Int) {
        if (pos in 1 until sortedOrder.size) {
            val tmp = sortedOrder[pos - 1]
            sortedOrder[pos - 1] = sortedOrder[pos]
            sortedOrder[pos] = tmp
        }
    }

    fun moveSortedDown(pos: Int) {
        if (pos in 0 until sortedOrder.lastIndex) {
            val tmp = sortedOrder[pos + 1]
            sortedOrder[pos + 1] = sortedOrder[pos]
            sortedOrder[pos] = tmp
        }
    }

    fun submitIntensityOrder(onScore: (Int, Int) -> Unit) {
        val trueOrder = actorIndices.sortedBy { secretNumbers[it] ?: 0 }
        sortedOrder.forEachIndexed { idx, actor ->
            val trueIdx = trueOrder.indexOf(actor)
            if (idx == trueIdx) {
                onScore(sorterIdx, 1)
                onScore(actor, 1)
            } else if (abs(idx - trueIdx) <= 1) {
                onScore(actor, 1)
            }
        }
        phase = DialGridPhase.REVEAL
    }

    // #39 Self-View Grid actions
    fun lockSubjectDot(x: Int, y: Int) {
        subjectTargetX = x.coerceIn(1, 10)
        subjectTargetY = y.coerceIn(1, 10)
        curDotX = 5
        curDotY = 5
        dealCursor = 0
        revealed = false
        phase = DialGridPhase.PLAY
    }

    fun submitFriendGridGuess(x: Int, y: Int, onScore: (Int, Int) -> Unit) {
        val guesser = actorIndices.getOrNull(dealCursor) ?: return
        friendGuesses[guesser] = x.coerceIn(1, 10) to y.coerceIn(1, 10)
        revealed = false
        if (dealCursor + 1 >= actorIndices.size) {
            scoreSelfViewGrid(onScore)
        } else {
            dealCursor++
            curDotX = 5
            curDotY = 5
        }
    }

    private fun scoreSelfViewGrid(onScore: (Int, Int) -> Unit) {
        val dists = friendGuesses.entries.map { (pIdx, pt) ->
            val d = hypot((pt.first - subjectTargetX).toDouble(), (pt.second - subjectTargetY).toDouble())
            pIdx to d
        }.sortedBy { it.second }

        dists.getOrNull(0)?.let { onScore(it.first, 3) }
        dists.getOrNull(1)?.let { onScore(it.first, 2) }
        dists.getOrNull(2)?.let { onScore(it.first, 1) }

        val withinTwo = dists.count { it.second <= 2.2 }
        if (withinTwo > 0) onScore(subjectIdx, withinTwo)
        phase = DialGridPhase.REVEAL
    }

    fun advanceRound(playerCount: Int, rng: Random): Boolean {
        if (roundIndex >= totalRounds) {
            resetMatch()
            return true
        }
        roundIndex++
        if (activeGameId == "intensity_scale") {
            sorterIdx = (sorterIdx + 1) % playerCount
        } else {
            subjectIdx = (subjectIdx + 1) % playerCount
        }
        return prepareRound(playerCount, rng)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialAndGridGameScreen(
    gameId: String,
    s: GameState,
    session: DialAndGridSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val validPlayers = s.hasValidPlayers(def.minPlayers)
    val palette = remember(p) { playerColorPalette(p) }

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(DialGridPhase.PLAY, DialGridPhase.REVEAL)) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase in setOf(DialGridPhase.PASS_PRIVATE, DialGridPhase.PLAY),
            onBack = {
                if (session.phase in setOf(DialGridPhase.PASS_PRIVATE, DialGridPhase.PLAY)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            DialGridPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(def.category.label.uppercase(), color = p.infoText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                if (gameId == "intensity_scale") {
                    ExpressiveSwitchRow(
                        title = "Silent Facial-Only Acting",
                        subtitle = "Perform intensity purely with expressions & gestures",
                        checked = session.silentRoundMode,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.silentRoundMode = it }
                    )
                }
                ExpressivePrimaryButton(
                    label = "Start ${def.title}",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, partySecureRng) }
                )
            }

            DialGridPhase.PASS_PRIVATE -> {
                if (gameId == "intensity_scale") {
                    val actorIdx = session.actorIndices.getOrElse(session.dealCursor) { 0 }
                    val actor = s.playerSlots.getOrElse(actorIdx) { PlayerSlot(1, "Player") }
                    val sorter = s.playerSlots.getOrElse(session.sorterIdx) { PlayerSlot(1, "Sorter") }
                    if (!session.revealed) {
                        HandoffPrivacyCard(
                            badgeLabel = "SORTER: ${sorter.name.uppercase()} · CARD ${session.dealCursor + 1}/${session.actorIndices.size}",
                            recipientName = actor.name,
                            subtitle = "View your secret 1-10 intensity rank silently!",
                            ctaLabel = "Reveal my number",
                            accentColor = p.coral,
                            onAccentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onReveal = {
                                feedback?.trigger(HapticEvent.CARD_FLIP)
                                session.revealed = true
                            }
                        )
                    } else {
                        val num = session.secretNumbers[actorIdx] ?: 5
                        ExpressiveHeroCard(cornerIndex = 0, containerColor = p.lemon, blobColor = Color.White.copy(0.25f), animationsOn = animationsOn) {
                            Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                SectionLabel("${actor.name.uppercase()}'S SECRET INTENSITY", color = p.onLemon)
                                Text("$num / 10", style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"), color = p.onLemon)
                                Text(session.currentScenario, style = MaterialTheme.typography.bodyLarge, color = p.onLemon)
                            }
                        }
                        ExpressivePrimaryButton(
                            label = "Hide & pass",
                            containerColor = p.surfaceHigh,
                            contentColor = p.text,
                            animationsOn = animationsOn,
                            onClick = { session.advanceIntensityDeal() }
                        )
                    }
                } else {
                    // #39 Self-View Grid Subject dot selection
                    val subj = s.playerSlots.getOrElse(session.subjectIdx) { PlayerSlot(1, "Subject") }
                    if (!session.revealed) {
                        HandoffPrivacyCard(
                            badgeLabel = "SELF-VIEW SUBJECT · ROUND ${session.roundIndex}",
                            recipientName = subj.name,
                            subtitle = "Rate yourself privately on tonight's positive 2-axis grid!",
                            ctaLabel = "Place my secret dot",
                            accentColor = p.sky,
                            onAccentColor = p.onSky,
                            animationsOn = animationsOn,
                            onReveal = { session.revealed = true }
                        )
                    } else {
                        SectionLabel("${subj.name.uppercase()} RATES SELF (PRIVATE)")
                        SelfViewGridCanvas(
                            xLabel = session.axisXLabel,
                            yLabel = session.axisYLabel,
                            dotX = session.curDotX,
                            dotY = session.curDotY,
                            revealedDots = emptyList(),
                            onMoveDot = { x, y ->
                                session.curDotX = x
                                session.curDotY = y
                            }
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            ExpressiveSecondaryButton("X -", animationsOn = animationsOn, onClick = { session.curDotX = (session.curDotX - 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("X +", animationsOn = animationsOn, onClick = { session.curDotX = (session.curDotX + 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("Y -", animationsOn = animationsOn, onClick = { session.curDotY = (session.curDotY - 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("Y +", animationsOn = animationsOn, onClick = { session.curDotY = (session.curDotY + 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                        }
                        ExpressivePrimaryButton(
                            label = "Lock my (${session.curDotX}, ${session.curDotY}) dot",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { session.lockSubjectDot(session.curDotX, session.curDotY) }
                        )
                    }
                }
            }

            DialGridPhase.PLAY -> {
                if (gameId == "intensity_scale") {
                    val sorter = s.playerSlots.getOrElse(session.sorterIdx) { PlayerSlot(1, "Sorter") }
                    ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            SectionLabel(if (session.silentRoundMode) "SILENT FACIAL ROUND · SORTER: ${sorter.name.uppercase()}" else "SCENARIO · SORTER: ${sorter.name.uppercase()}", color = p.accentText)
                            Text(session.currentScenario, style = MaterialTheme.typography.titleLarge, color = p.text)
                        }
                    }
                    SectionLabel("LINE PLAYERS LOWEST (1) TO HIGHEST (10):")
                    Column(Modifier.weight(1f, fill = true), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        session.sortedOrder.forEachIndexed { pos, actorIdx ->
                            val actor = s.playerSlots.getOrElse(actorIdx) { PlayerSlot(1, "Player") }
                            Surface(shape = FakeFrameShapes.card, color = p.surface, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Text("#${pos + 1}", style = MaterialTheme.typography.titleMedium, color = p.accentText, fontWeight = FontWeight.ExtraBold)
                                    PlayerAvatar(player = actor, index = actorIdx, size = 32.dp, animationsOn = animationsOn)
                                    Text(actor.name, color = p.text, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    ExpressiveSecondaryButton("Up", enabled = pos > 0, animationsOn = animationsOn, onClick = { session.moveSortedUp(pos) })
                                    ExpressiveSecondaryButton("Dn", enabled = pos < session.sortedOrder.lastIndex, animationsOn = animationsOn, onClick = { session.moveSortedDown(pos) })
                                }
                            }
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Lock lineup & reveal numbers",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = { session.submitIntensityOrder { i, d -> s.adjustPlayerScore(i, d) } }
                    )
                } else {
                    val guesserIdx = session.actorIndices.getOrElse(session.dealCursor) { 0 }
                    val guesser = s.playerSlots.getOrElse(guesserIdx) { PlayerSlot(1, "Friend") }
                    val subj = s.playerSlots.getOrElse(session.subjectIdx) { PlayerSlot(1, "Subject") }
                    if (!session.revealed) {
                        HandoffPrivacyCard(
                            badgeLabel = "GUESS ${session.dealCursor + 1}/${session.actorIndices.size} · FOR ${subj.name.uppercase()}",
                            recipientName = guesser.name,
                            subtitle = "Place your dot where you think ${subj.name} rated themselves.",
                            ctaLabel = "Open grid",
                            accentColor = p.mint,
                            onAccentColor = p.onMint,
                            animationsOn = animationsOn,
                            onReveal = { session.revealed = true }
                        )
                    } else {
                        SectionLabel("${guesser.name.uppercase()} GUESSES ${subj.name.uppercase()}")
                        SelfViewGridCanvas(
                            xLabel = session.axisXLabel,
                            yLabel = session.axisYLabel,
                            dotX = session.curDotX,
                            dotY = session.curDotY,
                            revealedDots = emptyList(),
                            onMoveDot = { x, y ->
                                session.curDotX = x
                                session.curDotY = y
                            }
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            ExpressiveSecondaryButton("X -", animationsOn = animationsOn, onClick = { session.curDotX = (session.curDotX - 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("X +", animationsOn = animationsOn, onClick = { session.curDotX = (session.curDotX + 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("Y -", animationsOn = animationsOn, onClick = { session.curDotY = (session.curDotY - 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton("Y +", animationsOn = animationsOn, onClick = { session.curDotY = (session.curDotY + 1).coerceIn(1, 10) }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.weight(1f, fill = true))
                        ExpressivePrimaryButton(
                            label = "Lock guess (${session.curDotX}, ${session.curDotY})",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { session.submitFriendGridGuess(session.curDotX, session.curDotY) { i, d -> s.adjustPlayerScore(i, d) } }
                        )
                    }
                }
            }

            DialGridPhase.REVEAL -> {
                ConfettiOverlay(animationsOn = animationsOn)
                if (gameId == "intensity_scale") {
                    ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("TRUE INTENSITY ORDER", color = p.successText)
                            val sortedTrue = session.actorIndices.sortedBy { session.secretNumbers[it] ?: 0 }
                            sortedTrue.forEachIndexed { truePos, actorIdx ->
                                val actor = s.playerSlots.getOrNull(actorIdx)?.name ?: "Player"
                                val placedPos = session.sortedOrder.indexOf(actorIdx) + 1
                                val num = session.secretNumbers[actorIdx] ?: 0
                                Text("#${truePos + 1} $actor ($num/10) — Placed #$placedPos", style = MaterialTheme.typography.titleMedium, color = p.text)
                            }
                        }
                    }
                } else {
                    val subj = s.playerSlots.getOrElse(session.subjectIdx) { PlayerSlot(1, "Subject") }
                    val dots = buildList {
                        add(Triple(subj.name, session.subjectTargetX to session.subjectTargetY, p.lemon))
                        session.friendGuesses.forEach { (pIdx, pt) ->
                            val nm = s.playerSlots.getOrNull(pIdx)?.name ?: "Friend"
                            val col = palette[pIdx % palette.size].fill
                            add(Triple(nm, pt, col))
                        }
                    }
                    SectionLabel("${subj.name.uppercase()} WAS AT (${session.subjectTargetX}, ${session.subjectTargetY})!")
                    SelfViewGridCanvas(
                        xLabel = session.axisXLabel,
                        yLabel = session.axisYLabel,
                        dotX = session.subjectTargetX,
                        dotY = session.subjectTargetY,
                        revealedDots = dots,
                        onMoveDot = { _, _ -> }
                    )
                }
                Spacer(Modifier.weight(1f, fill = true))
                EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                val hasNext = session.roundIndex < session.totalRounds
                ExpressivePrimaryButton(
                    label = if (hasNext) "Next round (${session.roundIndex + 1}/${session.totalRounds})" else "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        if (hasNext) session.advanceRound(s.playerSlots.size, partySecureRng)
                        else session.start(gameId, s.playerSlots.size, partySecureRng)
                    }
                )
            }
        }
    }
}

@Composable
private fun SelfViewGridCanvas(
    xLabel: String,
    yLabel: String,
    dotX: Int,
    dotY: Int,
    revealedDots: List<Triple<String, Pair<Int, Int>, Color>>,
    onMoveDot: (Int, Int) -> Unit
) {
    val p = LocalFakeFramePalette.current
    Surface(shape = FakeFrameShapes.hero, color = p.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("↑ $yLabel", style = MaterialTheme.typography.labelMedium, color = p.accentText)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .aspectRatio(1f)
                    .pointerInput(revealedDots.isEmpty()) {
                        if (revealedDots.isEmpty()) {
                            detectTapGestures { pos ->
                                val gx = (1 + (pos.x / size.width.toFloat().coerceAtLeast(1f)) * 9f).toInt().coerceIn(1, 10)
                                val gy = (10 - (pos.y / size.height.toFloat().coerceAtLeast(1f)) * 9f).toInt().coerceIn(1, 10)
                                onMoveDot(gx, gy)
                            }
                        }
                    }
                    .pointerInput(revealedDots.isEmpty()) {
                        if (revealedDots.isEmpty()) {
                            detectDragGestures { ch, _ ->
                                ch.consume()
                                val gx = (1 + (ch.position.x / size.width.toFloat().coerceAtLeast(1f)) * 9f).toInt().coerceIn(1, 10)
                                val gy = (10 - (ch.position.y / size.height.toFloat().coerceAtLeast(1f)) * 9f).toInt().coerceIn(1, 10)
                                onMoveDot(gx, gy)
                            }
                        }
                    }
            ) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    val pad = 20.dp.toPx()
                    val span = (size.width - pad * 2f).coerceAtLeast(1f)
                    for (step in 0..9 step 3) {
                        val pos = pad + (step / 9f) * span
                        drawLine(p.outline.copy(alpha = 0.25f), Offset(pos, pad), Offset(pos, pad + span), 1.5f)
                        drawLine(p.outline.copy(alpha = 0.25f), Offset(pad, pos), Offset(pad + span, pos), 1.5f)
                    }
                    if (revealedDots.isNotEmpty()) {
                        revealedDots.forEachIndexed { idx, (_, pt, col) ->
                            val cx = pad + ((pt.first - 1) / 9f) * span
                            val cy = pad + ((10 - pt.second) / 9f) * span
                            drawCircle(color = col, radius = if (idx == 0) 20f else 13f, center = Offset(cx, cy))
                            if (idx == 0) drawCircle(color = p.text, radius = 20f, center = Offset(cx, cy), style = Stroke(4f))
                        }
                    } else {
                        val cx = pad + ((dotX - 1) / 9f) * span
                        val cy = pad + ((10 - dotY) / 9f) * span
                        drawCircle(color = p.coral, radius = 18f, center = Offset(cx, cy))
                        drawCircle(color = p.text, radius = 18f, center = Offset(cx, cy), style = Stroke(3.5f))
                    }
                }
            }
            Text("→ $xLabel", style = MaterialTheme.typography.labelMedium, color = p.infoText)
        }
    }
}
