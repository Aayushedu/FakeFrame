package com.fakeframes.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.abs
import kotlin.random.asKotlinRandom

private fun formatSecondsTenth(ms: Long): String =
    String.format(Locale.US, "%.2f s", ms.coerceAtLeast(0L) / 1000.0)

@Composable
private fun SharedSecretBallotStage(
    s: GameState,
    voterIndex: Int,
    ballotRevealed: Boolean,
    animationsOn: Boolean,
    onRevealBallot: () -> Unit,
    onVote: (Int) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val voter = s.playerSlots.getOrNull(voterIndex) ?: return
    val palette = remember(p) { playerColorPalette(p) }

    if (!ballotRevealed) {
        HandoffPrivacyCard(
            badgeLabel = "VOTE ${voterIndex + 1} OF ${s.playerSlots.size}",
            recipientName = voter.name,
            subtitle = "Choose who you suspect secretly. Self-votes are excluded.",
            ctaLabel = "Show suspect choices",
            accentColor = p.coral,
            onAccentColor = p.onCoral,
            animationsOn = animationsOn,
            onReveal = {
                feedback?.trigger(HapticEvent.CARD_FLIP)
                onRevealBallot()
            }
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            PlayerAvatar(player = voter, index = voterIndex, size = SizeTokens.avatarDefault)
            Column {
                SectionLabel("WHO IS BLUFFING? (${voterIndex + 1}/${s.playerSlots.size})")
                Text(voter.name, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val candidates = s.playerSlots.mapIndexedNotNull { idx, slot -> if (idx == voterIndex) null else idx to slot }
        candidates.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                pair.forEach { (idx, suspect) ->
                    val spec = palette[suspect.colorIndex.mod(palette.size)]
                    val interaction = remember(voterIndex, idx) { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.BUZZ)
                            onVote(idx)
                        },
                        interactionSource = interaction,
                        shape = expressiveCardShape(idx),
                        color = spec.fill,
                        border = if (pressed) BorderStroke(2.5.dp, spec.onFill) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .pressScale(interaction, animationsOn)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(SizeTokens.avatarSmall)
                                    .clip(avatarShapeForIndex(idx))
                                    .background(spec.onFill.copy(alpha = 0.16f))
                            ) {
                                Text(
                                    text = suspect.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                    color = spec.onFill,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = suspect.name,
                                color = spec.onFill,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SharedImpostorOutcomeBanner(
    s: GameState,
    res: SecretVoteOutcome,
    impostors: Set<Int>,
    animationsOn: Boolean,
    secretBlock: @Composable () -> Unit,
    onPlayAgain: () -> Unit,
    onChangeSetup: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val heroAccent = when {
        res.tie -> p.lemon
        res.crewWin -> p.mint
        else -> p.coral
    }
    val heroInitial = when {
        res.tie -> "="
        res.crewWin -> "C"
        else -> res.winnerIndices.firstOrNull()?.let { s.playerSlots.getOrNull(it)?.name?.firstOrNull()?.uppercaseChar()?.toString() } ?: "!"
    }

    Box(Modifier.fillMaxWidth()) {
        if (!res.tie) ConfettiOverlay(animationsOn = animationsOn)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            WinnerBlobHero(
                initial = heroInitial,
                accentColor = heroAccent,
                animationsOn = animationsOn,
                modifier = Modifier.expressiveOrbGlow(heroAccent, animationsOn)
            )
            Text(
                text = when {
                    res.tie -> "It's a tie!"
                    res.crewWin -> "Crew wins!"
                    else -> "Impostors win!"
                },
                style = MaterialTheme.typography.displayLarge,
                color = p.text
            )
            Text(
                text = when {
                    res.tie -> "Tied at the cutoff · No points awarded."
                    res.crewWin -> "+1 point to every crew player!"
                    else -> "+1 point to every impostor!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )

            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.surface,
                blobColor = p.surfaceHigh,
                animationsOn = animationsOn,
                modifier = Modifier.inkSparkleOverlay(heroAccent, triggerKey = res, animationsOn = animationsOn)
            ) {
                Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    secretBlock()
                    val impNames = impostors.sorted().mapNotNull { s.playerSlots.getOrNull(it)?.name }.joinToString(", ")
                    Text("Impostors: $impNames", color = p.dangerText, style = MaterialTheme.typography.titleMedium)
                    val tally = s.playerSlots.mapIndexed { idx, slot -> "${slot.name}: ${res.counts[idx] ?: 0}" }.joinToString(" · ")
                    Text("Votes: $tally", color = p.textMuted, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"))
                }
            }

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("SESSION SCOREBOARD")
                EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
            }

            ExpressivePrimaryButton(
                label = "Play again",
                containerColor = p.coral,
                contentColor = p.onCoral,
                animationsOn = animationsOn,
                onClick = onPlayAgain
            )
            ExpressiveSecondaryButton(
                label = "Change setup",
                animationsOn = animationsOn,
                onClick = onChangeSetup,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------------------- 6. Stopwatch Impostor ("stopwatch") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StopwatchImpostorScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.stopwatchSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(3)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, session) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_PAUSE && session.stopwatchRunning) {
                session.stopwatchRunning = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(session.stopwatchRunning) {
        while (session.stopwatchRunning) {
            delay(50L)
            session.advanceStopwatchMs(50L)
        }
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Stopwatch Impostor",
            backDescription = "Back",
            isClose = session.phase in setOf(StopwatchPhase.PLAY, StopwatchPhase.DISCUSSION, StopwatchPhase.VOTE),
            onBack = {
                if (session.phase in setOf(StopwatchPhase.PLAY, StopwatchPhase.DISCUSSION, StopwatchPhase.VOTE)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            StopwatchPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.accentText)
                        Text(
                            "Crew members see the exact target stopwatch time; impostors see only '??.??'. Everyone starts and stops a hidden clock blind!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                val maxImp = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1)
                StepperRow(label = "Impostors", value = session.impostorCount.coerceIn(1, maxImp), min = 1, max = maxImp, enabled = validPlayers) {
                    session.impostorCount = it
                }
                SectionLabel("TARGET WINDOW")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("short" to "3–6s (Fast)", "medium" to "4–8s", "long" to "5–10s").forEach { (id, label) ->
                        ExpressiveChip(
                            label = label,
                            selected = session.rangeMode == id,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { session.rangeMode = id }
                        )
                    }
                }
                if (!validPlayers) {
                    Text("Stopwatch Impostor needs at least 3 unique players.", color = p.dangerText, style = MaterialTheme.typography.bodySmall)
                }
                ExpressivePrimaryButton(
                    label = "Start Stopwatch Impostor",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.playerSlots.size, rng) }
                )
            }

            StopwatchPhase.PLAY -> {
                val activePlayer = s.playerSlots.getOrNull(session.turnIndex) ?: return@PinnedScreenScaffold
                val isImp = session.turnIndex in session.impostors
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "PLAYER ${session.turnIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = activePlayer.name,
                        subtitle = "Peek privately before counting in your head.",
                        ctaLabel = "Reveal my target",
                        accentColor = p.lemon,
                        onAccentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.cardRevealed = true
                        }
                    )
                } else {
                    ExpressiveHeroCard(
                        cornerIndex = if (isImp) 3 else 0,
                        containerColor = if (isImp) p.surfaceHighest else p.surfaceHigh,
                        blobColor = if (isImp) p.pink else p.mint,
                        animationsOn = animationsOn,
                        modifier = Modifier.inkSparkleOverlay(if (isImp) p.pink else p.mint, session.cardRevealed, animationsOn)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(Spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Surface(shape = FakeFrameShapes.pill, color = if (isImp) p.pink else p.mint) {
                                Text(
                                    text = if (isImp) "IMPOSTOR · BLIND RUN" else "TARGET TIME",
                                    color = if (isImp) p.onPink else p.onMint,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                )
                            }
                            Text(
                                text = if (isImp) "??.?? s" else formatSecondsTenth(session.targetMillis),
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                color = p.text
                            )
                            val displayStopwatch = when {
                                !session.stopwatchRunning && session.liveElapsedMs == 0L -> "0.00 s"
                                session.liveElapsedMs < 1000L -> formatSecondsTenth(session.liveElapsedMs)
                                else -> "?.?? s (counting blind)"
                            }
                            Text(
                                text = displayStopwatch,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (session.stopwatchRunning) p.accentText else p.textMuted
                            )
                        }
                    }

                    if (!session.stopwatchRunning) {
                        ExpressivePrimaryButton(
                            label = "Start blind clock",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.TAP)
                                session.startPlayerStopwatch()
                            }
                        )
                    } else {
                        ExpressivePrimaryButton(
                            label = "Stop & lock time",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.CONFIRM)
                                session.stopAndRecord(s.playerSlots.size)
                            }
                        )
                    }
                }
            }

            StopwatchPhase.DISCUSSION -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("RECORDED TIMES", color = p.accentText)
                        Text("Look at who landed suspiciously far off target:", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        s.playerSlots.forEachIndexed { idx, slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.xs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatar(player = slot, index = idx, size = SizeTokens.avatarSmall)
                                    Text(slot.name, style = MaterialTheme.typography.titleMedium, color = p.text)
                                }
                                Text(
                                    text = formatSecondsTenth(session.recordedTimes[idx] ?: 0L),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    color = p.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                ExpressivePrimaryButton(
                    label = "Vote out the impostor",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.beginVoting() }
                )
            }

            StopwatchPhase.VOTE -> {
                SharedSecretBallotStage(
                    s = s,
                    voterIndex = session.voteIndex,
                    ballotRevealed = session.voteRevealed,
                    animationsOn = animationsOn,
                    onRevealBallot = { session.voteRevealed = true },
                    onVote = { target ->
                        session.castVote(target, s.playerSlots.size) { winners -> s.awardIndices(winners) }
                    }
                )
            }

            StopwatchPhase.RESULT -> {
                val res = session.outcome ?: return@PinnedScreenScaffold
                SharedImpostorOutcomeBanner(
                    s = s,
                    res = res,
                    impostors = session.impostors,
                    animationsOn = animationsOn,
                    secretBlock = {
                        SectionLabel("TARGET CLOCK", color = p.accentText)
                        Text(formatSecondsTenth(session.targetMillis), style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"), color = p.text)
                        val deltas = s.playerSlots.mapIndexed { idx, slot ->
                            val rec = session.recordedTimes[idx] ?: 0L
                            val diff = abs(rec - session.targetMillis)
                            "${slot.name}: ${formatSecondsTenth(rec)} (±${formatSecondsTenth(diff)})"
                        }.joinToString(" · ")
                        Text(deltas, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
                    },
                    onPlayAgain = { session.startRound(s.playerSlots.size, rng) },
                    onChangeSetup = { session.resetToSetup() }
                )
            }
        }
    }
}

// ---------------------------- 7. Hot Bomb & 2P Duel ("hot_bomb") ----------------------------

@Composable
fun HotBombScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.hotBombSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(2)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, session) {
        val obs = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_PAUSE || ev == Lifecycle.Event.ON_STOP) {
                session.pause(fromLifecycle = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(session.phase, session.isRunning) {
        var tickAccumMs = 0L
        while (session.phase == HotBombPhase.ACTIVE && session.isRunning) {
            delay(100L)
            tickAccumMs += 100L
            val tickIntervalMs = when {
                session.fractionRemaining < 0.25f -> 200L
                session.fractionRemaining < 0.55f -> 400L
                else -> 700L
            }
            if (tickAccumMs >= tickIntervalMs) {
                tickAccumMs = 0L
                val pitch = 0.85f + (1f - session.fractionRemaining) * 0.55f
                feedback?.tickSegment(pitch)
                if (session.fractionRemaining < 0.30f) feedback?.haptic(HapticEvent.BOMB_TICK)
            }
            val blewUp = session.advanceTimeMs(100L) { duelWinnerIdx ->
                s.awardIndices(setOf(duelWinnerIdx))
            }
            if (blewUp) {
                feedback?.trigger(HapticEvent.BOMB_EXPLODE)
                break
            }
        }
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Hot Bomb",
            backDescription = "Back",
            isClose = session.phase == HotBombPhase.ACTIVE,
            onBack = {
                if (session.phase == HotBombPhase.ACTIVE) onRequestLeave() else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            HotBombPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.dangerText)
                        Text(
                            "Name something matching the category and pass the bomb before the hidden fuse explodes!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                ExpressiveSwitchRow(
                    title = "Split-Screen Duel (2 Players)",
                    subtitle = if (session.duelMode) "Place phone flat between 2 players; tap your half to toss bomb back (first to 3)" else "Pass phone around the whole squad",
                    checked = session.duelMode,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.duelMode = it }
                )
                ExpressivePrimaryButton(
                    label = if (session.duelMode) "Start 2P Bomb Duel" else "Light the fuse",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.hotBombDeck, s.playerSlots.size, rng) }
                )
            }

            HotBombPhase.ACTIVE -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                val pA = s.playerSlots.getOrNull(0) ?: PlayerSlot(1, "Player 1")
                val pB = s.playerSlots.getOrNull(1) ?: PlayerSlot(2, "Player 2")

                if (session.duelMode) {
                    Text(
                        "${pA.name}: ${session.duelScoreA}/3 · ${pB.name}: ${session.duelScoreB}/3",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = p.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Opposing side B (rotated 180 deg so facing player reads upright!)
                    ExpressivePrimaryButton(
                        label = if (session.holderIndex == 1) "${pB.name}: Shout & PASS" else "Wait for ${pA.name}...",
                        containerColor = if (session.holderIndex == 1) p.coral else p.surfaceHigh,
                        contentColor = if (session.holderIndex == 1) p.onCoral else p.textMuted,
                        enabled = session.holderIndex == 1 && session.isRunning,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.passBomb(2)
                        },
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                    Box(Modifier.fillMaxWidth().padding(vertical = Spacing.sm), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            BombFuseVisual(
                                fractionRemaining = session.fractionRemaining,
                                exploded = false,
                                bodyColor = p.coral,
                                sparkColor = p.lemon,
                                inkColor = p.text,
                                animationsOn = animationsOn
                            )
                            Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh) {
                                Column(Modifier.padding(Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                                    SectionLabel(prompt.group, color = p.accentText)
                                    Text(prompt.text, style = MaterialTheme.typography.headlineMedium, color = p.text, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                    ExpressivePrimaryButton(
                        label = if (session.holderIndex == 0) "${pA.name}: Shout & PASS" else "Wait for ${pB.name}...",
                        containerColor = if (session.holderIndex == 0) p.mint else p.surfaceHigh,
                        contentColor = if (session.holderIndex == 0) p.onMint else p.textMuted,
                        enabled = session.holderIndex == 0 && session.isRunning,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.passBomb(2)
                        }
                    )
                } else {
                    val holder = s.playerSlots.getOrElse(session.holderIndex % s.playerSlots.size.coerceAtLeast(1)) { pA }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                        BombFuseVisual(
                            fractionRemaining = session.fractionRemaining,
                            exploded = false,
                            bodyColor = p.coral,
                            sparkColor = p.lemon,
                            inkColor = p.text,
                            animationsOn = animationsOn
                        )
                        ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                            Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                                SectionLabel("HOLDING: ${holder.name.uppercase()} · ${prompt.group.uppercase()}", color = p.dangerText)
                                Text(prompt.text, style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                                Text(
                                    text = if (session.pausedByLifecycle) "Paused while backgrounded" else "Passes so far: ${session.passCount}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = p.textMuted
                                )
                            }
                        }
                        if (!session.isRunning) {
                            ExpressivePrimaryButton(label = "Resume fuse", containerColor = p.lemon, contentColor = p.onLemon, animationsOn = animationsOn, onClick = {
                                session.resume()
                            })
                        } else {
                            ExpressivePrimaryButton(
                                label = "Pass phone to next player",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.SWIPE_STEP)
                                    session.passBomb(s.playerSlots.size)
                                }
                            )
                        }
                    }
                }
            }

            HotBombPhase.DETONATED -> {
                val caught = s.playerSlots.getOrElse(session.holderIndex % s.playerSlots.size.coerceAtLeast(1)) { PlayerSlot(1, "Player 1") }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    if (session.roundWinnerIndex >= 0) ConfettiOverlay(animationsOn = animationsOn)
                    BombFuseVisual(fractionRemaining = 0f, exploded = true, bodyColor = p.coral, sparkColor = p.lemon, inkColor = p.text, animationsOn = animationsOn)
                    Text("BOOM!", style = MaterialTheme.typography.displayLarge, color = p.dangerText)
                    Text(
                        text = if (session.duelMode && session.roundWinnerIndex in s.playerSlots.indices) {
                            "${s.playerSlots[session.roundWinnerIndex].name} wins the Hot Bomb Duel (+1 pt)!"
                        } else {
                            "Bomb went off in ${caught.name}'s hands!"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        textAlign = TextAlign.Center
                    )
                    ExpressivePrimaryButton(
                        label = if (session.duelMode && session.roundWinnerIndex < 0) "Next Duel round" else "Play again",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = {
                            if (session.roundWinnerIndex >= 0) session.resetDuelScores()
                            session.startRound(s.hotBombDeck, s.playerSlots.size, rng)
                        }
                    )
                    ExpressiveSecondaryButton(label = "Change setup", animationsOn = animationsOn, onClick = { session.resetToSetup() }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

// ---------------------------- 8. Question & Number Impostor ("prompt_impostor") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptImpostorScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.promptImpostorSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(3)

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Prompt Impostor",
            backDescription = "Back",
            isClose = session.phase in setOf(PromptImpostorPhase.PASS_ANSWER, PromptImpostorPhase.DISCUSSION, PromptImpostorPhase.VOTE),
            onBack = {
                if (session.phase in setOf(PromptImpostorPhase.PASS_ANSWER, PromptImpostorPhase.DISCUSSION, PromptImpostorPhase.VOTE)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            PromptImpostorPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.infoText)
                        Text(
                            "Everyone privately answers a prompt or number estimate—except the impostor, who silently gets a slightly different prompt!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("PROMPT STYLE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "Mix Questions & Numbers", "questions" to "Questions Only", "numbers" to "Numbers Only").forEach { (id, label) ->
                        ExpressiveChip(
                            label = label,
                            selected = session.modeFilter == id,
                            selectedColor = p.sky,
                            selectedContentColor = p.onSky,
                            animationsOn = animationsOn,
                            onClick = { session.modeFilter = id }
                        )
                    }
                }
                val maxImp = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1)
                StepperRow(label = "Impostors", value = session.impostorCount.coerceIn(1, maxImp), min = 1, max = maxImp, enabled = validPlayers) {
                    session.impostorCount = it
                }
                if (!validPlayers) Text("Needs at least 3 unique players.", color = p.dangerText, style = MaterialTheme.typography.bodySmall)
                ExpressivePrimaryButton(
                    label = "Start Prompt Impostor",
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = {
                        val pool = when (session.modeFilter) {
                            "questions" -> s.promptImpostorQuestionsDeck
                            "numbers" -> s.promptImpostorNumbersDeck
                            else -> s.promptImpostorAllDeck
                        }
                        session.startRound(pool, s.playerSlots.size, rng)
                    }
                )
            }

            PromptImpostorPhase.PASS_ANSWER -> {
                val pair = session.activePair ?: return@PinnedScreenScaffold
                val activePlayer = s.playerSlots.getOrNull(session.passIndex) ?: return@PinnedScreenScaffold
                val isImp = session.passIndex in session.impostors
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "ANSWER ${session.passIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = activePlayer.name,
                        subtitle = "Type your answer secretly—no one sees your prompt until voting ends.",
                        ctaLabel = "View my prompt",
                        accentColor = p.sky,
                        onAccentColor = p.onSky,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.cardRevealed = true
                        }
                    )
                } else {
                    var draft by remember(session.passIndex) { mutableStateOf("") }
                    var focused by remember { mutableStateOf(false) }
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("${activePlayer.name}'S PRIVATE PROMPT", color = p.infoText)
                            Text(if (isImp) pair.impostorPrompt else pair.crewPrompt, style = MaterialTheme.typography.headlineMedium, color = p.text)
                        }
                    }
                    TextField(
                        value = draft,
                        onValueChange = { if (it.length <= 80) draft = it },
                        placeholder = { Text(if (pair.isNumber) "Enter a number..." else "Type your short answer...", color = p.textMuted) },
                        singleLine = true,
                        shape = FakeFrameShapes.medium,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = p.surfaceHigh,
                            unfocusedContainerColor = p.surfaceHigh,
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (pair.isNumber) KeyboardType.Number else KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            if (draft.isNotBlank()) session.submitAnswer(draft, s.playerSlots.size)
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused }
                            .then(if (focused) Modifier else Modifier)
                    )
                    ExpressivePrimaryButton(
                        label = if (session.passIndex + 1 >= s.playerSlots.size) "Submit & reveal answers" else "Lock answer & pass",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = draft.isNotBlank(),
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.CONFIRM)
                            session.submitAnswer(draft, s.playerSlots.size)
                        }
                    )
                }
            }

            PromptImpostorPhase.DISCUSSION -> {
                val pair = session.activePair ?: return@PinnedScreenScaffold
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("CREW PROMPT", color = p.infoText)
                        Text(pair.crewPrompt, style = MaterialTheme.typography.titleLarge, color = p.text)
                        s.playerSlots.forEachIndexed { idx, slot ->
                            Surface(shape = FakeFrameShapes.medium, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    PlayerAvatar(player = slot, index = idx, size = SizeTokens.avatarSmall)
                                    Text(slot.name, style = MaterialTheme.typography.titleSmall, color = p.textMuted, modifier = Modifier.weight(0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = session.answers[idx].orEmpty() + if (pair.crewHintUnit.isNotBlank()) " ${pair.crewHintUnit}" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = p.text,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                ExpressivePrimaryButton(label = "Start secret voting", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.beginVoting()
                })
            }

            PromptImpostorPhase.VOTE -> {
                SharedSecretBallotStage(
                    s = s,
                    voterIndex = session.voteIndex,
                    ballotRevealed = session.voteRevealed,
                    animationsOn = animationsOn,
                    onRevealBallot = { session.voteRevealed = true },
                    onVote = { target ->
                        session.castVote(target, s.playerSlots.size) { winners -> s.awardIndices(winners) }
                    }
                )
            }

            PromptImpostorPhase.RESULT -> {
                val res = session.outcome ?: return@PinnedScreenScaffold
                val pair = session.activePair ?: return@PinnedScreenScaffold
                SharedImpostorOutcomeBanner(
                    s = s,
                    res = res,
                    impostors = session.impostors,
                    animationsOn = animationsOn,
                    secretBlock = {
                        SectionLabel("CREW VS IMPOSTOR PROMPTS", color = p.infoText)
                        Text("Crew: ${pair.crewPrompt}", color = p.text, style = MaterialTheme.typography.bodyMedium)
                        Text("Impostor: ${pair.impostorPrompt}", color = p.dangerText, style = MaterialTheme.typography.bodyMedium)
                    },
                    onPlayAgain = {
                        val pool = when (session.modeFilter) {
                            "questions" -> s.promptImpostorQuestionsDeck
                            "numbers" -> s.promptImpostorNumbersDeck
                            else -> s.promptImpostorAllDeck
                        }
                        session.startRound(pool, s.playerSlots.size, rng)
                    },
                    onChangeSetup = { session.resetToSetup() }
                )
            }
        }
    }
}

// ---------------------------- 9. Fact or Fiction ("fact_fiction") ----------------------------

@Composable
fun FactFictionScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.factFictionSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(3)

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Fact or Fiction",
            backDescription = "Back",
            isClose = session.phase in setOf(FactFictionPhase.REVEAL, FactFictionPhase.DISCUSSION, FactFictionPhase.VOTE),
            onBack = {
                if (session.phase in setOf(FactFictionPhase.REVEAL, FactFictionPhase.DISCUSSION, FactFictionPhase.VOTE)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            FactFictionPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.successText)
                        Text(
                            "Crew members see an astonishing true trivia fact. The impostor sees only the topic and must bluff one on the spot!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                val maxImp = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1)
                StepperRow(label = "Impostors", value = session.impostorCount.coerceIn(1, maxImp), min = 1, max = maxImp, enabled = validPlayers) {
                    session.impostorCount = it
                }
                if (!validPlayers) Text("Needs at least 3 unique players.", color = p.dangerText, style = MaterialTheme.typography.bodySmall)
                ExpressivePrimaryButton(
                    label = "Deal trivia cards",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.factFictionDeck, s.playerSlots.size, rng) }
                )
            }

            FactFictionPhase.REVEAL -> {
                val card = session.activeCard ?: return@PinnedScreenScaffold
                val activePlayer = s.playerSlots.getOrNull(session.revealIndex) ?: return@PinnedScreenScaffold
                val isImp = session.revealIndex in session.impostors
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "PLAYER ${session.revealIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = activePlayer.name,
                        subtitle = "Check privately—memorize your fact or prepare your bluff.",
                        ctaLabel = "Reveal trivia card",
                        accentColor = p.mint,
                        onAccentColor = p.onMint,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.cardRevealed = true
                        }
                    )
                } else {
                    ExpressiveHeroCard(
                        cornerIndex = if (isImp) 2 else 0,
                        containerColor = if (isImp) p.surfaceHighest else p.surfaceHigh,
                        blobColor = if (isImp) p.pink else p.mint,
                        animationsOn = animationsOn,
                        modifier = Modifier
                            .elasticSwipeGesture(
                                enabled = true,
                                animationsOn = animationsOn,
                                onSwipeLeft = { session.nextReveal(s.playerSlots.size) },
                                onSwipeRight = { session.nextReveal(s.playerSlots.size) }
                            )
                            .inkSparkleOverlay(if (isImp) p.pink else p.mint, session.cardRevealed, animationsOn)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            Surface(shape = FakeFrameShapes.pill, color = if (isImp) p.pink else p.mint) {
                                Text(
                                    text = if (isImp) "IMPOSTOR · INVENT ONE" else "TRUE FACT · ${card.topic.uppercase()}",
                                    color = if (isImp) p.onPink else p.onMint,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                )
                            }
                            Text(
                                text = if (isImp) "Topic: ${card.topic}" else card.fact,
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.text
                            )
                            Text(
                                text = if (isImp) "Make up a convincing wild fact on this topic when everyone shares aloud!" else "Present this fact confidently as true.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Hide & pass",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.nextReveal(s.playerSlots.size)
                        }
                    )
                }
            }

            FactFictionPhase.DISCUSSION -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("PITCH YOUR FACTS", color = p.successText)
                        Text("Take turns stating your trivia fact aloud. Spot whoever sounds like they are improvising!", style = MaterialTheme.typography.headlineMedium, color = p.text)
                    }
                }
                ExpressivePrimaryButton(label = "Start secret voting", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.beginVoting()
                })
            }

            FactFictionPhase.VOTE -> {
                SharedSecretBallotStage(
                    s = s,
                    voterIndex = session.voteIndex,
                    ballotRevealed = session.voteRevealed,
                    animationsOn = animationsOn,
                    onRevealBallot = { session.voteRevealed = true },
                    onVote = { target ->
                        session.castVote(target, s.playerSlots.size) { winners -> s.awardIndices(winners) }
                    }
                )
            }

            FactFictionPhase.RESULT -> {
                val res = session.outcome ?: return@PinnedScreenScaffold
                val card = session.activeCard ?: return@PinnedScreenScaffold
                SharedImpostorOutcomeBanner(
                    s = s,
                    res = res,
                    impostors = session.impostors,
                    animationsOn = animationsOn,
                    secretBlock = {
                        SectionLabel("THE REAL FACT (${card.topic.uppercase()})", color = p.successText)
                        Text(card.fact, color = p.text, style = MaterialTheme.typography.titleMedium)
                    },
                    onPlayAgain = { session.startRound(s.factFictionDeck, s.playerSlots.size, rng) },
                    onChangeSetup = { session.resetToSetup() }
                )
            }
        }
    }
}

// ---------------------------- 10. Wrong Answers Only ("wrong_answers") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WrongAnswersScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.wrongAnswersSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(2)

    if (session.phase == WrongAnswersPhase.PLAYING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            session.markCurrentPlayerOut(s.wrongAnswersDeck, rng) { winIdx -> s.awardIndices(setOf(winIdx)) }
        }
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Wrong Answers Only",
            backDescription = "Back",
            isClose = session.phase == WrongAnswersPhase.PLAYING,
            onBack = {
                if (session.phase == WrongAnswersPhase.PLAYING) onRequestLeave() else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            WrongAnswersPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.accentText)
                        Text(
                            "Answer simple questions completely WRONG within seconds! Say the true answer or freeze and you are eliminated.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("PRESSURE CLOCK")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(4, 5, 7).forEach { sec ->
                        ExpressiveChip(
                            label = "${sec}s / turn",
                            selected = session.turnSeconds == sec,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { session.turnSeconds = sec }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start rapid round",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.playerSlots.size, s.wrongAnswersDeck, rng) }
                )
            }

            WrongAnswersPhase.PLAYING -> {
                val active = s.playerSlots.getOrElse(session.currentPlayerIndex) { PlayerSlot(1, "Player 1") }
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    PlayerAvatar(player = active, index = session.currentPlayerIndex, size = SizeTokens.avatarDefault)
                    Text(
                        text = "${active.name} · ${session.activePlayerIndices.size} left",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = p.text
                    )
                }
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("GIVE A WRONG ANSWER", color = p.dangerText)
                        Text(session.currentPrompt.orEmpty(), style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Out (True / Froze)",
                        containerColor = p.pink,
                        contentColor = p.onPink,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.ERROR)
                            session.markCurrentPlayerOut(s.wrongAnswersDeck, rng) { winIdx -> s.awardIndices(setOf(winIdx)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Good wrong -> Next",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markWrongAccepted(s.wrongAnswersDeck, rng)
                        },
                        modifier = Modifier.weight(1.25f)
                    )
                }
            }

            WrongAnswersPhase.SUMMARY -> {
                val champ = s.playerSlots.getOrElse(session.winnerIndex) { PlayerSlot(1, "Player 1") }
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("LAST ONE STANDING", color = p.successText)
                        WinnerBlobHero(champ.name.firstOrNull()?.uppercaseChar()?.toString() ?: "W", p.mint, animationsOn)
                        Text("${champ.name} wins (+1 pt)!", style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                        Text("${session.validWrongCount} chaotic wrong answers fired off.", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
                    }
                }
                ExpressivePrimaryButton(label = "Play again", containerColor = p.lemon, contentColor = p.onLemon, animationsOn = animationsOn, onClick = {
                    session.startRound(s.playerSlots.size, s.wrongAnswersDeck, rng)
                })
                ExpressiveSecondaryButton(label = "Change setup", animationsOn = animationsOn, onClick = { session.resetToSetup() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------- 11. Prove It! (Name Bid) ("prove_it") ----------------------------

@Composable
fun ProveItScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.proveItSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    LaunchedEffect(Unit) {
        if (session.currentTopic.isBlank()) session.drawTopic(s.proveItDeck, rng)
    }

    if (session.phase == ProveItPhase.PROVING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) { session.failChallenge() }
    }

    val challenger = s.playerSlots.getOrElse(session.challengerIndex % s.playerSlots.size.coerceAtLeast(1)) { PlayerSlot(1, "Player 1") }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Prove It!",
            backDescription = "Back",
            isClose = session.phase == ProveItPhase.PROVING,
            onBack = { if (session.phase == ProveItPhase.PROVING) onRequestLeave() else s.navigateTo("party_hub") },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            ProveItPhase.BIDDING -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("BID TOPIC", color = p.accentText)
                        Text(session.currentTopic, style = MaterialTheme.typography.headlineMedium, color = p.text)
                        Text("Raise oral bids around the table until someone shouts 'Prove it!'", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                    }
                }
                ExpressiveSecondaryButton(label = "Draw new topic", animationsOn = animationsOn, onClick = { session.drawTopic(s.proveItDeck, rng) }, modifier = Modifier.fillMaxWidth())

                SectionLabel("BIDDER")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(player = challenger, index = session.challengerIndex, size = SizeTokens.avatarDefault)
                        Text(challenger.name, style = MaterialTheme.typography.titleLarge, color = p.text)
                    }
                    ExpressiveSecondaryButton(label = "Switch bidder", animationsOn = animationsOn, onClick = {
                        session.challengerIndex = (session.challengerIndex + 1) % s.playerSlots.size.coerceAtLeast(1)
                    })
                }

                StepperRow(label = "Target count", value = session.targetBid, min = 3, max = 20, enabled = true) { session.targetBid = it }
                SectionLabel("PROOF TIMER")
                ArcadeDurationChips(listOf(20, 30, 45), session.durationSeconds, animationsOn) { session.durationSeconds = it }

                ExpressivePrimaryButton(label = "Prove ${session.targetBid} in ${session.durationSeconds}s!", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.startProving()
                })
            }

            ProveItPhase.PROVING -> {
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${challenger.name.uppercase()} IS PROVING", color = p.successText)
                        Text(session.currentTopic, style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center)
                        Text("${session.namedCount} / ${session.targetBid}", style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"), color = p.accentText)
                    }
                }
                ExpressivePrimaryButton(label = "+1 Valid item named", containerColor = p.mint, contentColor = p.onMint, animationsOn = animationsOn, onClick = {
                    feedback?.trigger(HapticEvent.SUCCESS)
                    session.incrementNamed { idx -> s.awardIndices(setOf(idx)) }
                })
                OutlinedButton(
                    onClick = { session.failChallenge() },
                    shape = FakeFrameShapes.pill,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonSecondaryHeight)
                ) { Text("End / Out of time", color = p.text) }
            }

            ProveItPhase.RESULT -> {
                if (session.challengeWon) ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = if (session.challengeWon) p.mint else p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(
                            text = if (session.challengeWon) "Proved it! (+1 pt)" else "Fell short!",
                            style = MaterialTheme.typography.displaySmall,
                            color = if (session.challengeWon) p.successText else p.dangerText
                        )
                        Text(
                            "${challenger.name} named ${session.namedCount} / ${session.targetBid} for \"${session.currentTopic}\".",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.text,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                ExpressivePrimaryButton(label = "Next round", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.nextRound(s.playerSlots.size, s.proveItDeck, rng)
                })
            }
        }
    }
}

// ---------------------------- 12. $20 Budget Draft ("budget_draft") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetDraftScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.budgetDraftSession
    val pA = s.playerSlots.getOrNull(session.playerAIndex) ?: PlayerSlot(1, "Player 1")
    val pB = s.playerSlots.getOrNull(session.playerBIndex) ?: PlayerSlot(2, "Player 2")

    val draftBottomBar: (@Composable () -> Unit)? = when (session.phase) {
        BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.DRAFT_B -> {
            val isA = session.phase == BudgetDraftPhase.DRAFT_A
            {
                ExpressivePrimaryButton(
                    label = if (isA) "Lock lineup & pass to ${pB.name}" else "Compare lineups",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = session.isLineupComplete(isA),
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        if (isA) session.advanceFromA() else session.advanceToCompare()
                    }
                )
            }
        }
        else -> null
    }

    PinnedScreenScaffold(bottomBar = draftBottomBar) {
        ScreenHeader(
            title = "\$20 Draft",
            backDescription = "Back",
            isClose = session.phase in setOf(BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.HANDOFF_B, BudgetDraftPhase.DRAFT_B),
            onBack = {
                if (session.phase in setOf(BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.HANDOFF_B, BudgetDraftPhase.DRAFT_B)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            BudgetDraftPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.successText)
                        Text(
                            "Two players secretly build the strongest squad with a strict \$20 budget (\$5, \$3, or \$1 per category), then the group votes on whose lineup wins!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("THEME BOARD")
                budgetDraftBoards.forEachIndexed { idx, board ->
                    ExpressiveChip(
                        label = board.title,
                        selected = session.boardIndex == idx,
                        selectedColor = p.mint,
                        selectedContentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = { session.boardIndex = idx }
                    )
                }
                ExpressivePrimaryButton(
                    label = "Start \$20 Draft",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = s.hasValidPlayers(2),
                    animationsOn = animationsOn,
                    onClick = { session.startDraft(0, 1.coerceAtMost(s.playerSlots.lastIndex)) }
                )
            }

            BudgetDraftPhase.DRAFT_A, BudgetDraftPhase.DRAFT_B -> {
                val isA = session.phase == BudgetDraftPhase.DRAFT_A
                val active = if (isA) pA else pB
                val picks = if (isA) session.picksA else session.picksB
                val remaining = session.remainingBudget(isA)

                Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${active.name}'s secret draft", style = MaterialTheme.typography.titleMedium, color = p.text)
                        Text("Budget left: \$$remaining", style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = p.accentText, fontWeight = FontWeight.ExtraBold)
                    }
                }

                session.currentBoard.categories.forEachIndexed { catIdx, cat ->
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SectionLabel(cat.name.uppercase())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            cat.options.forEach { opt ->
                                val selected = picks.getOrNull(catIdx) == opt
                                val canPick = selected || session.canSelectOption(isA, catIdx, opt)
                                Surface(
                                    onClick = {
                                        if (canPick) {
                                            feedback?.trigger(HapticEvent.SELECT)
                                            session.selectOption(isA, catIdx, opt)
                                        }
                                    },
                                    enabled = canPick,
                                    shape = FakeFrameShapes.pill,
                                    color = if (selected) p.mint else p.surfaceHigh,
                                    border = BorderStroke(1.dp, if (selected) p.mint else p.outline.copy(alpha = if (canPick) 0.4f else 0.14f)),
                                    modifier = Modifier.heightIn(min = SizeTokens.minTouchTarget)
                                ) {
                                    Box(Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "\$${opt.cost} · ${opt.label}",
                                            color = if (selected) p.onMint else if (canPick) p.text else p.textMuted.copy(alpha = 0.45f),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            BudgetDraftPhase.HANDOFF_B -> {
                HandoffPrivacyCard(
                    badgeLabel = "NEXT DRAFTER",
                    recipientName = pB.name,
                    subtitle = "${pA.name} locked their \$${session.spentFor(true)} squad. Pass privately!",
                    ctaLabel = "Draft my \$20 squad",
                    accentColor = p.sky,
                    onAccentColor = p.onSky,
                    animationsOn = animationsOn,
                    onReveal = { session.beginB() }
                )
            }

            BudgetDraftPhase.COMPARE -> {
                if (session.winnerSide in 0..1) ConfettiOverlay(animationsOn = animationsOn)
                Text(session.currentBoard.title, style = MaterialTheme.typography.titleLarge, color = p.accentText)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    listOf(Triple(true, pA, session.picksA), Triple(false, pB, session.picksB)).forEach { (isA, pl, list) ->
                        Surface(shape = FakeFrameShapes.card, color = p.surface, modifier = Modifier.weight(1f)) {
                            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Spent \$${session.spentFor(isA)}", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = p.accentText)
                                session.currentBoard.categories.forEachIndexed { i, cat ->
                                    Text("${cat.name}: ${list.getOrNull(i)?.label ?: "-"} (\$${list.getOrNull(i)?.cost ?: 0})", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                                }
                            }
                        }
                    }
                }
                if (session.winnerSide !in 0..1) {
                    SectionLabel("CROWN THE WINNER (+1 PT)")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        ExpressivePrimaryButton(label = pA.name, containerColor = p.mint, contentColor = p.onMint, animationsOn = animationsOn, onClick = {
                            session.awardWinner(0) { idx -> s.awardIndices(setOf(idx)) }
                        }, modifier = Modifier.weight(1f))
                        ExpressivePrimaryButton(label = pB.name, containerColor = p.sky, contentColor = p.onSky, animationsOn = animationsOn, onClick = {
                            session.awardWinner(1) { idx -> s.awardIndices(setOf(idx)) }
                        }, modifier = Modifier.weight(1f))
                    }
                } else {
                    val w = if (session.winnerSide == 0) pA.name else pB.name
                    Text("$w wins this draft (+1 pt)!", style = MaterialTheme.typography.headlineMedium, color = p.successText)
                    ExpressivePrimaryButton(label = "Play again", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                        session.startDraft(0, 1.coerceAtMost(s.playerSlots.lastIndex))
                    })
                }
            }
        }
    }
}

// ---------------------------- 13. Wink Murder ("wink_murder") ----------------------------

@Composable
fun WinkMurderScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.winkMurderSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(4)

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Wink Murder",
            backDescription = "Back",
            isClose = session.phase in setOf(WinkMurderPhase.DEAL, WinkMurderPhase.LIVE_ROOM),
            onBack = {
                if (session.phase in setOf(WinkMurderPhase.DEAL, WinkMurderPhase.LIVE_ROOM)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            WinkMurderPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.dangerText)
                        Text(
                            "Deal secret roles cleanly, then put the phone away! Murderers eliminate civilians by secretly winking; victims wait 2s and fold arms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                val maxM = (s.playerSlots.size / 3).coerceAtLeast(1)
                StepperRow(label = "Murderers", value = session.murdererCount.coerceIn(1, maxM), min = 1, max = maxM, enabled = validPlayers) {
                    session.murdererCount = it
                }
                ExpressiveSwitchRow(
                    title = "Include Detective",
                    subtitle = "One civilian tries to catch the wink before everyone falls",
                    checked = session.includeDetective,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.includeDetective = it }
                )
                if (!validPlayers) Text("Wink Murder requires 4+ unique players.", color = p.dangerText, style = MaterialTheme.typography.bodySmall)
                ExpressivePrimaryButton(
                    label = "Deal secret roles",
                    containerColor = p.pink,
                    contentColor = p.onPink,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startDeal(s.playerSlots.size, rng) }
                )
            }

            WinkMurderPhase.DEAL -> {
                val active = s.playerSlots.getOrNull(session.dealIndex) ?: return@PinnedScreenScaffold
                val role = session.roles.getOrElse(session.dealIndex) { WinkRole.CIVILIAN }
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "ROLE ${session.dealIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = active.name,
                        subtitle = "Peek privately before putting the phone away.",
                        ctaLabel = "Reveal my role",
                        accentColor = p.pink,
                        onAccentColor = p.onPink,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.cardRevealed = true
                        }
                    )
                } else {
                    val accent = when (role) {
                        WinkRole.MURDERER -> p.pink
                        WinkRole.DETECTIVE -> p.sky
                        WinkRole.CIVILIAN -> p.mint
                    }
                    val onAccent = when (role) {
                        WinkRole.MURDERER -> p.onPink
                        WinkRole.DETECTIVE -> p.onSky
                        WinkRole.CIVILIAN -> p.onMint
                    }
                    ExpressiveHeroCard(
                        cornerIndex = role.ordinal,
                        containerColor = p.surfaceHigh,
                        blobColor = accent,
                        animationsOn = animationsOn,
                        modifier = Modifier
                            .elasticSwipeGesture(true, animationsOn, onSwipeLeft = { session.advanceDeal(s.playerSlots.size) }, onSwipeRight = { session.advanceDeal(s.playerSlots.size) })
                            .inkSparkleOverlay(accent, session.cardRevealed, animationsOn)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            Surface(shape = FakeFrameShapes.pill, color = accent) {
                                Text(role.label.uppercase(), color = onAccent, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs))
                            }
                            Text("${active.name}: ${role.label}", style = MaterialTheme.typography.headlineLarge, color = p.text)
                            Text(role.pitch, style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        }
                    }
                    ExpressivePrimaryButton(label = "Hide & pass", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                        feedback?.trigger(HapticEvent.SWIPE_STEP)
                        session.advanceDeal(s.playerSlots.size)
                    })
                }
            }

            WinkMurderPhase.LIVE_ROOM -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surface, blobColor = p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
                        MaskEyeIcon(tint = p.pink, modifier = Modifier.size(48.dp))
                        SectionLabel("EYES UP · PHONE FACE DOWN", color = p.dangerText)
                        Text("Look around the room cleanly. Suspect someone in pairs and point together on three!", style = MaterialTheme.typography.headlineMedium, color = p.text, textAlign = TextAlign.Center)
                    }
                }
                ExpressivePrimaryButton(label = "End round & reveal roles", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.revealAllRoles()
                })
            }

            WinkMurderPhase.REVEAL -> {
                if (session.winningSide.isNotBlank()) ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("SECRET ROLES REVEALED", color = p.dangerText)
                        s.playerSlots.forEachIndexed { idx, slot ->
                            val r = session.roles.getOrElse(idx) { WinkRole.CIVILIAN }
                            Text("${slot.name}: ${r.label}", style = MaterialTheme.typography.titleMedium, color = if (r == WinkRole.MURDERER) p.dangerText else p.text)
                        }
                    }
                }
                if (session.winningSide.isBlank()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        ExpressivePrimaryButton(label = "Civilians won (+1)", containerColor = p.mint, contentColor = p.onMint, animationsOn = animationsOn, onClick = {
                            session.awardWinningSide(true, s.playerSlots.size) { winners -> s.awardIndices(winners) }
                        }, modifier = Modifier.weight(1f))
                        ExpressivePrimaryButton(label = "Murderers won (+1)", containerColor = p.pink, contentColor = p.onPink, animationsOn = animationsOn, onClick = {
                            session.awardWinningSide(false, s.playerSlots.size) { winners -> s.awardIndices(winners) }
                        }, modifier = Modifier.weight(1f))
                    }
                } else {
                    Text("${session.winningSide} win (+1 pt)!", style = MaterialTheme.typography.headlineLarge, color = p.successText)
                    ExpressivePrimaryButton(label = "Deal again", containerColor = p.pink, contentColor = p.onPink, animationsOn = animationsOn, onClick = {
                        session.startDeal(s.playerSlots.size, rng)
                    })
                }
            }
        }
    }
}
