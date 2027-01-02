package com.fakeframes.game

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import com.fakeframes.game.games.ResultPop
import com.fakeframes.game.games.SpectrumDialCanvas
import com.fakeframes.game.games.SplitTabletopArena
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import com.fakeframes.game.gl.FakeFrame3DProps
import com.fakeframes.game.gl.FakeFrame3DScene
import com.fakeframes.game.gl.FakeFrame3DStage
import com.fakeframes.game.LocalVisual3dEnabled
import kotlin.random.asKotlinRandom

private fun formatSecondsTenth(ms: Long): String =
    String.format(Locale.US, "%.2f s", ms.coerceAtLeast(0L) / 1000.0)

@Composable
private fun StopwatchAccuracyTimeline(
    slots: List<PlayerSlot>,
    recordedTimes: Map<Int, Long>,
    revealTargets: Boolean,
    crewTargetMs: Long,
    impostorTargetMs: Long,
    useDecoyTarget: Boolean,
    impostors: Set<Int>
) {
    val p = LocalFakeFramePalette.current
    val values = recordedTimes.values + if (revealTargets) listOf(crewTargetMs) else emptyList()
    val minMs = ((values.minOrNull() ?: 2000L) - 500L).coerceAtLeast(0L)
    val maxMs = ((values.maxOrNull() ?: 10_000L) + 500L).coerceAtLeast(minMs + 1000L)
    val span = (maxMs - minMs).coerceAtLeast(1000L).toFloat()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val y = size.height * 0.55f
            val pad = 12.dp.toPx()
            val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
            drawLine(p.outline.copy(alpha = 0.35f), Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 4.dp.toPx())
            if (revealTargets) {
                val crewX = pad + (((crewTargetMs - minMs).toFloat() / span).coerceIn(0f, 1f)) * trackW
                drawLine(p.mint, Offset(crewX, 2.dp.toPx()), Offset(crewX, size.height - 2.dp.toPx()), strokeWidth = 3.dp.toPx())
                if (useDecoyTarget && impostorTargetMs != crewTargetMs) {
                    val impX = pad + (((impostorTargetMs - minMs).toFloat() / span).coerceIn(0f, 1f)) * trackW
                    drawLine(p.pink, Offset(impX, 6.dp.toPx()), Offset(impX, size.height - 6.dp.toPx()), strokeWidth = 2.dp.toPx())
                }
            }
            slots.indices.forEach { idx ->
                val ms = recordedTimes[idx] ?: return@forEach
                val x = pad + (((ms - minMs).toFloat() / span).coerceIn(0f, 1f)) * trackW
                val dotColor = if (revealTargets && idx in impostors) p.dangerText else p.accentText
                drawCircle(color = dotColor, radius = if (revealTargets && idx in impostors) 7.dp.toPx() else 5.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatSecondsTenth(minMs), style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
            if (revealTargets) {
                Text(
                    if (useDecoyTarget) "Mint = Crew · Pink = Decoy" else "Mint line = Crew target",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.textMuted
                )
            }
            Text(formatSecondsTenth(maxMs), style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
        }
    }
}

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
    scoringEnabled: Boolean = true,
    playAgainLabel: String = "Play again",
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
                    res.tie -> "Tied at the cutoff · No survival bonus awarded."
                    !scoringEnabled -> "Casual round · No points awarded."
                    res.crewWin -> "+${res.pointsAwarded} point to every crew player!"
                    else -> "+${res.pointsAwarded} point(s) to every undetected impostor!"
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
                label = playAgainLabel,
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
            if (ev == Lifecycle.Event.ON_PAUSE || ev == Lifecycle.Event.ON_STOP) {
                session.invalidateAttemptOnBackground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    KeepScreenOnEffect(session.phase == StopwatchPhase.PLAY && session.stopwatchRunning)

    LaunchedEffect(session.stopwatchRunning) {
        var lastRealMs = SystemClock.elapsedRealtime()
        while (session.stopwatchRunning) {
            delay(50L)
            val nowRealMs = SystemClock.elapsedRealtime()
            val wallDelta = nowRealMs - lastRealMs
            lastRealMs = nowRealMs
            val stepMs = if (wallDelta >= 25L) wallDelta else 50L
            session.advanceStopwatchMs(stepMs)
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
                        SectionLabel("HOW TO PLAY & SCORING", color = p.accentText)
                        Text(
                            "Crew see a shared target time while impostors get a slightly off target (or '??.??' blind). Crew +1 pt · Undetected Impostor +2 pts · Tie 0 pts.",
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
                    listOf("short" to "3–6s (Fast)", "medium" to "4–10s", "long" to "5–12s").forEach { (id, label) ->
                        ExpressiveChip(
                            label = label,
                            selected = session.rangeMode == id,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.rangeMode = id
                                s.savePartyPref { putString("stopwatch_range", id) }
                            }
                        )
                    }
                }
                SectionLabel("ROUNDS PER GAME")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(1, 3).forEach { r ->
                        ExpressiveChip(
                            label = if (r == 1) "1 Round" else "3 Rounds",
                            selected = session.totalRounds == r,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.totalRounds = r
                                s.savePartyPref { putInt("stopwatch_rounds", r) }
                            }
                        )
                    }
                }
                ExpressiveSwitchRow(
                    title = "Plausible Decoy Target for Impostors",
                    subtitle = if (session.useDecoyTarget) "Impostors see an offset target (~2.0s off crew)" else "Impostors see blind '??.?? s'",
                    checked = session.useDecoyTarget,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.useDecoyTarget = it
                        s.savePartyPref { putBoolean("stopwatch_decoy", it) }
                    }
                )
                ExpressiveSwitchRow(
                    title = "Secret voting after round",
                    subtitle = if (session.votingEnabled) "Discuss timeline and vote out impostors" else "Instant closest-attempt winner",
                    checked = session.votingEnabled,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.votingEnabled = it
                        s.savePartyPref { putBoolean("stopwatch_voting", it) }
                    }
                )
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
                        badgeLabel = "ROUND ${session.currentRound}/${session.totalRounds} · PLAYER ${session.turnIndex + 1}/${s.playerSlots.size}",
                        recipientName = activePlayer.name,
                        subtitle = "Peek privately before running your monotonic blind stopwatch.",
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
                    val useNeutralDecoyStyle = isImp && session.useDecoyTarget
                    val shownTargetText = when {
                        !isImp -> formatSecondsTenth(session.targetMillis)
                        session.useDecoyTarget -> formatSecondsTenth(session.impostorTargetMillis)
                        else -> "??.?? s"
                    }
                    val badgeLabel = when {
                        !isImp -> "YOUR TARGET TIME"
                        session.useDecoyTarget -> "YOUR TARGET TIME"
                        else -> "IMPOSTOR · BLIND RUN"
                    }
                    ExpressiveHeroCard(
                        cornerIndex = if (isImp && !useNeutralDecoyStyle) 3 else 0,
                        containerColor = if (isImp && !useNeutralDecoyStyle) p.surfaceHighest else p.surfaceHigh,
                        blobColor = if (isImp && !useNeutralDecoyStyle) p.pink else p.mint,
                        animationsOn = animationsOn
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(Spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = if (isImp && !useNeutralDecoyStyle) p.pink else p.mint
                            ) {
                                Text(
                                    text = badgeLabel,
                                    color = if (isImp && !useNeutralDecoyStyle) p.onPink else p.onMint,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                )
                            }
                            Text(
                                text = shownTargetText,
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                color = p.text
                            )
                            val displayStopwatch = when {
                                session.attemptInvalidated -> "Attempt paused · Tap Retry"
                                !session.stopwatchRunning && session.liveElapsedMs == 0L -> "0.00 s"
                                session.liveElapsedMs < 1000L -> formatSecondsTenth(session.liveElapsedMs)
                                else -> "?.?? s (counting blind)"
                            }
                            Text(
                                text = displayStopwatch,
                                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (session.attemptInvalidated) p.dangerText else if (session.stopwatchRunning) p.accentText else p.textMuted
                            )
                        }
                    }

                    if (LocalVisual3dEnabled.current) {
                        FakeFrame3DStage(
                            props = FakeFrame3DProps(
                                scene = FakeFrame3DScene.GYRO,
                                primaryBool = session.stopwatchRunning,
                                actionTick = session.turnIndex
                            ),
                            modifier = Modifier
                                .widthIn(max = 380.dp)
                                .fillMaxWidth()
                                .aspectRatio(1.32f)
                                .heightIn(min = 156.dp, max = 250.dp)
                                .clip(expressiveCardShape(2)),
                            fallback2D = {}
                        )
                    }

                    if (!session.stopwatchRunning) {
                        ExpressivePrimaryButton(
                            label = if (session.attemptInvalidated) "Retry blind clock" else "Start blind clock",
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
                                session.stopAndRecord(s.playerSlots.size) { winners, pts ->
                                    if (pts > 0) s.awardIndices(winners, pts)
                                }
                            }
                        )
                    }
                }
            }

            StopwatchPhase.DISCUSSION -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("RECORDED TIMES TIMELINE", color = p.accentText)
                        Text("Inspect who stopped unusually fast or slow before revealing targets:", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        StopwatchAccuracyTimeline(
                            slots = s.playerSlots,
                            recordedTimes = session.recordedTimes,
                            revealTargets = false,
                            crewTargetMs = session.targetMillis,
                            impostorTargetMs = session.impostorTargetMillis,
                            useDecoyTarget = session.useDecoyTarget,
                            impostors = session.impostors
                        )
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
                        session.castVote(target, s.playerSlots.size) { winners ->
                            val pts = if (session.scoringEnabled) (session.outcome?.pointsAwarded ?: 1) else 0
                            if (pts > 0) s.awardIndices(winners, pts)
                        }
                    }
                )
            }

            StopwatchPhase.RESULT -> {
                val res = session.outcome ?: return@PinnedScreenScaffold
                val hasNext = session.currentRound < session.totalRounds
                SharedImpostorOutcomeBanner(
                    s = s,
                    res = res,
                    impostors = session.impostors,
                    animationsOn = animationsOn,
                    scoringEnabled = session.scoringEnabled,
                    playAgainLabel = if (hasNext) "Next round (${session.currentRound + 1}/${session.totalRounds})" else "Play again",
                    secretBlock = {
                        SectionLabel("TARGET CLOCK & OUTLIERS", color = p.accentText)
                        Text(
                            text = if (session.useDecoyTarget) {
                                "Crew target: ${formatSecondsTenth(session.targetMillis)} · Impostor target: ${formatSecondsTenth(session.impostorTargetMillis)}"
                            } else {
                                "Crew target: ${formatSecondsTenth(session.targetMillis)} · Impostors ran blind"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.text
                        )
                        StopwatchAccuracyTimeline(
                            slots = s.playerSlots,
                            recordedTimes = session.recordedTimes,
                            revealTargets = true,
                            crewTargetMs = session.targetMillis,
                            impostorTargetMs = session.impostorTargetMillis,
                            useDecoyTarget = session.useDecoyTarget,
                            impostors = session.impostors
                        )
                        val deltas = s.playerSlots.mapIndexed { idx, slot ->
                            val rec = session.recordedTimes[idx] ?: 0L
                            val diff = abs(rec - session.targetMillis)
                            "${slot.name}: ${formatSecondsTenth(rec)} (±${formatSecondsTenth(diff)})"
                        }.joinToString(" · ")
                        Text(deltas, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
                    },
                    onPlayAgain = {
                        if (hasNext) {
                            session.currentRound++
                            session.startRound(s.playerSlots.size, rng, keepMatchProgress = true)
                        } else {
                            session.startRound(s.playerSlots.size, rng, keepMatchProgress = false)
                        }
                    },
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

    KeepScreenOnEffect(session.phase == HotBombPhase.ACTIVE && session.isRunning)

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
        var lastRealMs = SystemClock.elapsedRealtime()
        var tickAccumMs = 0L
        while (session.phase == HotBombPhase.ACTIVE && session.isRunning) {
            delay(60L)
            val nowRealMs = SystemClock.elapsedRealtime()
            val deltaMs = (nowRealMs - lastRealMs).coerceIn(0L, 400L)
            lastRealMs = nowRealMs
            tickAccumMs += deltaMs
            val tickIntervalMs = when {
                session.fractionRemaining < 0.25f -> 200L
                session.fractionRemaining < 0.55f -> 400L
                else -> 700L
            }
            if (tickAccumMs >= tickIntervalMs) {
                tickAccumMs = 0L
                val pitch = 0.85f + (1f - session.fractionRemaining) * 0.55f
                if (session.soundOn) feedback?.tickSegment(pitch)
                if (session.hapticsOn && session.fractionRemaining < 0.30f) feedback?.haptic(HapticEvent.BOMB_TICK)
            }
            val blewUp = session.advanceTimeMs(deltaMs) { matchWinnerIdx ->
                s.awardIndices(setOf(matchWinnerIdx))
            }
            if (blewUp) {
                if (session.hapticsOn) feedback?.haptic(HapticEvent.BOMB_EXPLODE)
                if (session.soundOn) feedback?.playSound(HapticEvent.BOMB_EXPLODE)
                break
            }
        }
    }

    val passShake = remember { Animatable(0f) }
    LaunchedEffect(session.passCount) {
        if (session.passCount > 0 && animationsOn) {
            listOf(-7f, 7f, -4f, 0f).forEach { offset ->
                passShake.animateTo(offset, tween(45, easing = LinearEasing))
            }
        }
    }

    fun triggerBombFeedback(event: HapticEvent) {
        if (session.hapticsOn) feedback?.haptic(event)
        if (session.soundOn) feedback?.playSound(event)
    }

    if (session.phase == HotBombPhase.ACTIVE && session.duelMode) {
        val prompt = session.currentPrompt
        val pA = s.playerSlots.getOrNull(0) ?: PlayerSlot(1, "Player 1")
        val pB = s.playerSlots.getOrNull(1) ?: PlayerSlot(2, "Player 2")
        if (prompt != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.md)) {
                    ScreenHeader(
                        title = "Hot Bomb Duel",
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
                    activeIsA = session.holderIndex == 0,
                    scoreLabelA = "${session.duelScoreA}/3",
                    scoreLabelB = "${session.duelScoreB}/3",
                    animationsOn = animationsOn,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    topHalfContent = {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (session.holderIndex == 1) "YOUR TURN · NAME ONE & TAP PASS" else "Watch ${pA.name}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (session.holderIndex == 1) p.dangerText else p.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        ExpressivePrimaryButton(
                            label = if (session.holderIndex == 1) "${pB.name}: Shout & PASS" else "Wait for ${pA.name}...",
                            containerColor = if (session.holderIndex == 1) p.coral else p.surfaceHigh,
                            contentColor = if (session.holderIndex == 1) p.onCoral else p.textMuted,
                            enabled = session.holderIndex == 1 && session.isRunning,
                            animationsOn = animationsOn,
                            onClick = {
                                triggerBombFeedback(HapticEvent.SWIPE_STEP)
                                session.passBomb(2)
                            }
                        )
                    },
                    centerBridge = {
                        Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                FakeFrame3DStage(
                                    props = FakeFrame3DProps(
                                        scene = FakeFrame3DScene.BOMB,
                                        primaryFloat = session.fractionRemaining,
                                        primaryBool = false,
                                        secondaryBool = session.fractionRemaining < 0.25f,
                                        actionTick = session.passCount
                                    ),
                                    interactiveDrag = false,
                                    showToggle = false,
                                    modifier = Modifier.size(72.dp).graphicsLayer { translationX = passShake.value * 4f },
                                    fallback2D = {
                                        BombFuseVisual(
                                            fractionRemaining = session.fractionRemaining,
                                            exploded = false,
                                            bodyColor = p.coral,
                                            sparkColor = p.lemon,
                                            inkColor = p.text,
                                            animationsOn = animationsOn,
                                            modifier = Modifier.size(64.dp)
                                        )
                                    }
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    SectionLabel(prompt.group, color = p.accentText)
                                    Text(prompt.text, style = MaterialTheme.typography.titleLarge, color = p.text)
                                }
                            }
                        }
                    },
                    bottomHalfContent = {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (session.holderIndex == 0) "YOUR TURN · NAME ONE & TAP PASS" else "Watch ${pB.name}...",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (session.holderIndex == 0) p.successText else p.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                        ExpressivePrimaryButton(
                            label = if (session.holderIndex == 0) "${pA.name}: Shout & PASS" else "Wait for ${pB.name}...",
                            containerColor = if (session.holderIndex == 0) p.mint else p.surfaceHigh,
                            contentColor = if (session.holderIndex == 0) p.onMint else p.textMuted,
                            enabled = session.holderIndex == 0 && session.isRunning,
                            animationsOn = animationsOn,
                            onClick = {
                                triggerBombFeedback(HapticEvent.SWIPE_STEP)
                                session.passBomb(2)
                            }
                        )
                    }
                )
            }
            return
        }
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == HotBombPhase.ACTIVE) {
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
                            "Name something matching the category and pass the bomb before the hidden monotonic fuse explodes!",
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
                    onCheckedChange = {
                        session.duelMode = it
                        s.savePartyPref { putBoolean("hot_bomb_duel", it) }
                    }
                )
                if (!session.duelMode) {
                    ExpressiveSwitchRow(
                        title = "Multi-round Elimination",
                        subtitle = if (session.eliminationMode) "Players lose a life on explosion; last survivor wins" else "Single-round quick pass play",
                        checked = session.eliminationMode,
                        animationsOn = animationsOn,
                        onCheckedChange = {
                            session.eliminationMode = it
                            s.savePartyPref { putBoolean("hot_bomb_elim", it) }
                        }
                    )
                    if (session.eliminationMode) {
                        StepperRow(label = "Lives per player", value = session.livesPerPlayer, min = 1, max = 5, animationsOn = animationsOn) {
                            session.livesPerPlayer = it
                            s.savePartyPref { putInt("hot_bomb_lives", it) }
                        }
                    }
                }
                SectionLabel("HIDDEN TIMER RANGE")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(
                        Triple("8–20s", 8_000L, 20_000L),
                        Triple("10–30s", 10_000L, 30_000L),
                        Triple("15–40s", 15_000L, 40_000L)
                    ).forEach { (label, lo, hi) ->
                        ExpressiveChip(
                            label = label,
                            selected = session.minFuseMs == lo && session.maxFuseMs == hi,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                session.minFuseMs = lo
                                session.maxFuseMs = hi
                                s.savePartyPref { putLong("hot_bomb_min_ms", lo); putLong("hot_bomb_max_ms", hi) }
                            }
                        )
                    }
                }
                SectionLabel("CATEGORY")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("All", "Food", "Cinema", "Everyday").forEach { cat ->
                        ExpressiveChip(
                            label = cat,
                            selected = session.categoryFilter == cat,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.categoryFilter = cat
                                s.savePartyPref { putString("hot_bomb_cat", cat) }
                            }
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveChip(
                        label = if (session.soundOn) "Sound: On" else "Sound: Off",
                        selected = session.soundOn,
                        selectedColor = p.mint,
                        selectedContentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = {
                            session.soundOn = !session.soundOn
                            s.savePartyPref { putBoolean("hot_bomb_sound", session.soundOn) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveChip(
                        label = if (session.hapticsOn) "Vibe: On" else "Vibe: Off",
                        selected = session.hapticsOn,
                        selectedColor = p.sky,
                        selectedContentColor = p.onSky,
                        animationsOn = animationsOn,
                        onClick = {
                            session.hapticsOn = !session.hapticsOn
                            s.savePartyPref { putBoolean("hot_bomb_haptic", session.hapticsOn) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                ExpressivePrimaryButton(
                    label = if (session.duelMode) "Start 2P Bomb Duel" else "Light the fuse",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.hotBombDeckFor(session.categoryFilter), s.playerSlots.size, rng) }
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
                    ExpressivePrimaryButton(
                        label = if (session.holderIndex == 1) "${pB.name}: Shout & PASS" else "Wait for ${pA.name}...",
                        containerColor = if (session.holderIndex == 1) p.coral else p.surfaceHigh,
                        contentColor = if (session.holderIndex == 1) p.onCoral else p.textMuted,
                        enabled = session.holderIndex == 1 && session.isRunning,
                        animationsOn = animationsOn,
                        onClick = {
                            triggerBombFeedback(HapticEvent.SWIPE_STEP)
                            session.passBomb(2)
                        },
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                    Box(Modifier.fillMaxWidth().padding(vertical = Spacing.sm), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            FakeFrame3DStage(
                                props = FakeFrame3DProps(
                                    scene = FakeFrame3DScene.BOMB,
                                    primaryFloat = session.fractionRemaining,
                                    primaryBool = false,
                                    secondaryBool = session.fractionRemaining < 0.25f,
                                    actionTick = session.passCount
                                ),
                                modifier = Modifier
                                    .widthIn(max = 380.dp)
                                    .fillMaxWidth()
                                    .aspectRatio(1.22f)
                                    .heightIn(min = 156.dp, max = 260.dp)
                                    .clip(expressiveCardShape(0))
                                    .graphicsLayer { translationX = passShake.value * 4f },
                                fallback2D = {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        BombFuseVisual(
                                            fractionRemaining = session.fractionRemaining,
                                            exploded = false,
                                            bodyColor = p.coral,
                                            sparkColor = p.lemon,
                                            inkColor = p.text,
                                            animationsOn = animationsOn
                                        )
                                    }
                                }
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
                            triggerBombFeedback(HapticEvent.SWIPE_STEP)
                            session.passBomb(2)
                        }
                    )
                } else {
                    val holder = s.playerSlots.getOrElse(session.holderIndex % s.playerSlots.size.coerceAtLeast(1)) { pA }
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                        FakeFrame3DStage(
                            props = FakeFrame3DProps(
                                scene = FakeFrame3DScene.BOMB,
                                primaryFloat = session.fractionRemaining,
                                primaryBool = false,
                                secondaryBool = session.fractionRemaining < 0.25f,
                                actionTick = session.passCount
                            ),
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxWidth()
                                .aspectRatio(1.20f)
                                .heightIn(min = 180.dp, max = 310.dp)
                                .clip(expressiveCardShape(0))
                                .graphicsLayer { translationX = passShake.value * 4f },
                            fallback2D = {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    BombFuseVisual(
                                        fractionRemaining = session.fractionRemaining,
                                        exploded = false,
                                        bodyColor = p.coral,
                                        sparkColor = p.lemon,
                                        inkColor = p.text,
                                        animationsOn = animationsOn
                                    )
                                }
                            }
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
                        if (session.eliminationMode && session.lives.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                s.playerSlots.forEachIndexed { idx, slot ->
                                    val lf = session.lives[idx] ?: 0
                                    Surface(
                                        shape = FakeFrameShapes.pill,
                                        color = if (idx == session.holderIndex) p.coral else if (lf > 0) p.surface else p.surfaceHigh.copy(alpha = 0.45f)
                                    ) {
                                        Text(
                                            text = "${slot.name} ($lf)",
                                            color = if (idx == session.holderIndex) p.onCoral else if (lf > 0) p.text else p.textMuted,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)
                                        )
                                    }
                                }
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
                                    triggerBombFeedback(HapticEvent.SWIPE_STEP)
                                    session.passBomb(s.playerSlots.size)
                                }
                            )
                            if (session.passCount > 0) {
                                ExpressiveSecondaryButton(
                                    label = "Undo accidental pass",
                                    animationsOn = animationsOn,
                                    onClick = {
                                        triggerBombFeedback(HapticEvent.TAP)
                                        session.undoLastPass()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            HotBombPhase.DETONATED -> {
                val caught = s.playerSlots.getOrElse(session.holderIndex % s.playerSlots.size.coerceAtLeast(1)) { PlayerSlot(1, "Player 1") }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    if (session.roundWinnerIndex >= 0) ConfettiOverlay(animationsOn = animationsOn)
                    FakeFrame3DStage(
                        props = FakeFrame3DProps(
                            scene = FakeFrame3DScene.BOMB,
                            primaryFloat = 0f,
                            primaryBool = true,
                            actionTick = session.passCount + 1
                        ),
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .aspectRatio(1.20f)
                            .heightIn(min = 180.dp, max = 310.dp)
                            .clip(expressiveCardShape(1)),
                        fallback2D = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                BombFuseVisual(fractionRemaining = 0f, exploded = true, bodyColor = p.coral, sparkColor = p.lemon, inkColor = p.text, animationsOn = animationsOn)
                            }
                        }
                    )
                    Text("BOOM!", style = MaterialTheme.typography.displayLarge, color = p.dangerText)
                    val winner = s.playerSlots.getOrNull(session.roundWinnerIndex)
                    Text(
                        text = when {
                            session.duelMode && winner != null -> "${winner.name} wins the Hot Bomb Duel (+1 pt)!"
                            !session.duelMode && winner != null -> "Last survivor: ${winner.name} wins (+1 pt)!"
                            !session.duelMode && session.eliminationMode -> "Bomb exploded on ${caught.name}! Lives left: ${session.lives[session.holderIndex] ?: 0}"
                            else -> "Bomb went off in ${caught.name}'s hands!"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        textAlign = TextAlign.Center
                    )
                    if (!session.duelMode && session.eliminationMode && session.lastExplodedIndex in s.playerSlots.indices) {
                        ExpressiveSecondaryButton(
                            label = "Host fix: Restore 1 life to ${caught.name}",
                            animationsOn = animationsOn,
                            onClick = {
                                val prevWinner = session.roundWinnerIndex
                                session.adjustLife(session.lastExplodedIndex, +1, s.playerSlots.size)
                                if (prevWinner >= 0 && session.roundWinnerIndex < 0) s.adjustPlayerScore(prevWinner, -1)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val continueMultiRound = (session.duelMode || session.eliminationMode) && session.roundWinnerIndex < 0
                    ExpressivePrimaryButton(
                        label = when {
                            session.duelMode && session.roundWinnerIndex < 0 -> "Next Duel round"
                            continueMultiRound -> "Next fuse round"
                            else -> "Play again"
                        },
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = {
                            val resetLives = !continueMultiRound
                            if (resetLives) session.resetDuelScores()
                            session.startRound(s.hotBombDeckFor(session.categoryFilter), s.playerSlots.size, rng, keepLives = !resetLives)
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

    if (session.phase == PromptImpostorPhase.DISCUSSION && session.discussionSeconds > 0) {
        LifecycleTimerTicker(timer = session.discussionTimer, feedback = feedback) {}
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Question Impostor",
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
                        SectionLabel("HOW TO PLAY & SCORING", color = p.infoText)
                        Text(
                            "Everyone privately answers a prompt while impostors answer a related twist question! Crew +1 pt · Undetected Impostor +2 pts · Tie 0 pts.",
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
                            onClick = {
                                session.modeFilter = id
                                s.savePartyPref { putString("pi_mode", id) }
                            }
                        )
                    }
                }
                SectionLabel("CATEGORY")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("All", "Food", "Cinema", "Everyday", "Fun").forEach { cat ->
                        ExpressiveChip(
                            label = cat,
                            selected = session.categoryFilter == cat,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.categoryFilter = cat
                                s.savePartyPref { putString("pi_cat", cat) }
                            }
                        )
                    }
                }
                SectionLabel("ROUNDS & DISCUSSION")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(1 to "1 Round", 3 to "3 Rounds", 5 to "5 Rounds").forEach { (r, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.totalRounds == r,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.totalRounds = r
                                s.savePartyPref { putInt("pi_rounds", r) }
                            }
                        )
                    }
                    listOf(0 to "No timer", 45 to "45s disc.", 60 to "60s disc.").forEach { (sec, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.discussionSeconds == sec,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                session.discussionSeconds = sec
                                s.savePartyPref { putInt("pi_disc", sec) }
                            }
                        )
                    }
                }
                val maxImp = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1)
                StepperRow(label = "Impostors", value = session.impostorCount.coerceIn(1, maxImp), min = 1, max = maxImp, enabled = validPlayers) {
                    session.impostorCount = it
                }
                ExpressiveSwitchRow(
                    title = "Host-led Speak Aloud mode",
                    subtitle = if (session.hostLedAloud) "Skip private text typing; everyone answers out loud" else "Private pass-and-type answers",
                    checked = session.hostLedAloud,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.hostLedAloud = it }
                )
                ExpressiveSwitchRow(
                    title = "Keep score (+1 / +2)",
                    subtitle = if (session.scoringEnabled) "Award points across rounds" else "Casual fun mode (0 pts)",
                    checked = session.scoringEnabled,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.scoringEnabled = it
                        s.savePartyPref { putBoolean("pi_score", it) }
                    }
                )
                if (!validPlayers) Text("Needs at least 3 unique players.", color = p.dangerText, style = MaterialTheme.typography.bodySmall)
                ExpressivePrimaryButton(
                    label = "Start Question Impostor",
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = {
                        session.startRound(s.promptImpostorDeckFor(), s.playerSlots.size, rng)
                    }
                )
            }

            PromptImpostorPhase.PASS_ANSWER -> {
                val pair = session.activePair ?: return@PinnedScreenScaffold
                val activePlayer = s.playerSlots.getOrNull(session.passIndex) ?: return@PinnedScreenScaffold
                val isImp = session.passIndex in session.impostors
                if (!session.cardRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "ROUND ${session.currentRound}/${session.totalRounds} · PLAYER ${session.passIndex + 1}/${s.playerSlots.size}",
                        recipientName = activePlayer.name,
                        subtitle = if (session.hostLedAloud) "Peek privately at your question; memorize it before speaking aloud." else "Type your answer secretly—neither question shows until voting ends.",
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
                    var draft by remember(session.passIndex, session.currentRound) { mutableStateOf("") }
                    var focused by remember { mutableStateOf(false) }
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("${activePlayer.name}'S PRIVATE PROMPT", color = p.infoText)
                            Text(if (isImp) pair.impostorPrompt else pair.crewPrompt, style = MaterialTheme.typography.headlineMedium, color = p.text)
                        }
                    }
                    if (!session.hostLedAloud) {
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
                        )
                    }
                    ExpressivePrimaryButton(
                        label = if (session.passIndex + 1 >= s.playerSlots.size) "Hide & show room" else "Lock answer & pass",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = session.hostLedAloud || draft.isNotBlank(),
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
                if (session.discussionSeconds > 0) {
                    RoundTimerBar(timer = session.discussionTimer, animationsOn = animationsOn, feedback = feedback)
                }
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surface, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("GROUP ANSWERS · QUESTIONS HIDDEN", color = p.infoText)
                        Text("Discuss the answers! Both questions stay secret until after the vote.", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                        s.playerSlots.forEachIndexed { idx, slot ->
                            StaggeredEntry(index = idx, animationsOn = animationsOn) {
                                Surface(shape = FakeFrameShapes.medium, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                    ) {
                                        PlayerAvatar(player = slot, index = idx, size = SizeTokens.avatarSmall)
                                        Text(slot.name, style = MaterialTheme.typography.titleSmall, color = p.textMuted, modifier = Modifier.weight(0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = session.answers[idx].orEmpty() + if (!session.hostLedAloud && pair.crewHintUnit.isNotBlank()) " ${pair.crewHintUnit}" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = p.text,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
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
                        session.castVote(target, s.playerSlots.size) { winners ->
                            val pts = if (session.scoringEnabled) (session.outcome?.pointsAwarded ?: 1) else 0
                            if (pts > 0) s.awardIndices(winners, pts)
                        }
                    }
                )
            }

            PromptImpostorPhase.RESULT -> {
                val res = session.outcome ?: return@PinnedScreenScaffold
                val pair = session.activePair ?: return@PinnedScreenScaffold
                val hasNext = session.currentRound < session.totalRounds
                SharedImpostorOutcomeBanner(
                    s = s,
                    res = res,
                    impostors = session.impostors,
                    animationsOn = animationsOn,
                    scoringEnabled = session.scoringEnabled,
                    playAgainLabel = if (hasNext) "Next round (${session.currentRound + 1}/${session.totalRounds})" else "Play again",
                    secretBlock = {
                        SectionLabel("BOTH QUESTIONS REVEALED", color = p.infoText)
                        Text("Crew Question: ${pair.crewPrompt}", color = p.text, style = MaterialTheme.typography.bodyMedium)
                        Text("Impostor Question: ${pair.impostorPrompt}", color = p.dangerText, style = MaterialTheme.typography.bodyMedium)
                    },
                    onPlayAgain = {
                        if (hasNext) {
                            session.currentRound++
                            session.startRound(s.promptImpostorDeckFor(), s.playerSlots.size, rng, keepMatchProgress = true)
                        } else {
                            session.startRound(s.promptImpostorDeckFor(), s.playerSlots.size, rng, keepMatchProgress = false)
                        }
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
            session.recordTurnMissOrOut(s.wrongAnswersDeckFor(session.difficulty), rng) { winIdx -> s.awardIndices(setOf(winIdx)) }
        }
    }

    val wrongSuccessScale = remember { Animatable(1f) }
    val wrongFailShake = remember { Animatable(0f) }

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
                            "Answer obvious questions completely WRONG before the clock hits 0! Saying the right answer or freezing costs a life.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("PRESSURE CLOCK")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(3, 4, 5, 7).forEach { sec ->
                        ExpressiveChip(
                            label = "${sec}s / turn",
                            selected = session.turnSeconds == sec,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.turnSeconds = sec
                                s.savePartyPref { putInt("wrong_answers_turn", sec) }
                            }
                        )
                    }
                }
                ExpressiveSwitchRow(
                    title = "Casual score mode (no elimination)",
                    subtitle = if (session.casualMode) "Score +1 per chaotic wrong answer; no lives lost" else "Knockout lives until last player stands",
                    checked = session.casualMode,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.casualMode = it
                        s.savePartyPref { putBoolean("wrong_answers_casual", it) }
                    }
                )
                if (!session.casualMode) {
                    StepperRow(label = "Lives per player", value = session.livesPerPlayer, min = 1, max = 5, animationsOn = animationsOn) {
                        session.livesPerPlayer = it
                        s.savePartyPref { putInt("wrong_answers_lives", it) }
                    }
                }
                SectionLabel("QUESTION DECK")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "All questions", "easy" to "Family / Easy", "cinema" to "Movie Mix").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.difficulty == id,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.difficulty = id
                                s.savePartyPref { putString("wrong_answers_diff", id) }
                            }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start rapid round",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(s.playerSlots.size, s.wrongAnswersDeckFor(session.difficulty), rng) }
                )
            }

            WrongAnswersPhase.PLAYING -> {
                val active = s.playerSlots.getOrElse(session.currentPlayerIndex) { PlayerSlot(1, "Player 1") }
                val activeLives = session.lives[session.currentPlayerIndex] ?: 0
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)
                AnimatedContent(
                    targetState = session.currentPlayerIndex,
                    transitionSpec = {
                        if (animationsOn) (fadeIn(tween(180)) + scaleIn(tween(180), 0.94f)) togetherWith fadeOut(tween(120))
                        else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    },
                    label = "wrongPlayerBadge"
                ) { activeIdx ->
                    val pl = s.playerSlots.getOrElse(activeIdx) { active }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        PlayerAvatar(player = pl, index = activeIdx, size = SizeTokens.avatarDefault)
                        Text(
                            text = if (session.casualMode) "${pl.name} · ${session.casualScores[activeIdx] ?: 0} pts"
                            else "${pl.name} · $activeLives lives (${session.activePlayerIndices.size} left)",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.text
                        )
                    }
                }
                AnimatedContent(
                    targetState = session.currentPrompt.orEmpty(),
                    transitionSpec = {
                        if (animationsOn) (fadeIn(tween(180)) + scaleIn(tween(180), 0.96f)) togetherWith fadeOut(tween(120))
                        else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    },
                    label = "wrongPromptCard"
                ) { promptText ->
                    ExpressiveHeroCard(
                        cornerIndex = 1,
                        containerColor = p.surfaceHighest,
                        blobColor = p.pink,
                        animationsOn = animationsOn,
                        modifier = Modifier.graphicsLayer {
                            scaleX = wrongSuccessScale.value
                            scaleY = wrongSuccessScale.value
                            translationX = wrongFailShake.value * 8f
                        }
                    ) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("GIVE A WRONG ANSWER", color = p.dangerText)
                            Text(promptText, style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                        }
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
                            session.recordTurnMissOrOut(s.wrongAnswersDeckFor(session.difficulty), rng) { winIdx -> s.awardIndices(setOf(winIdx)) }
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
                            session.markWrongAccepted(s.wrongAnswersDeckFor(session.difficulty), rng)
                        },
                        modifier = Modifier.weight(1.25f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveSecondaryButton(
                        label = "Skip prompt",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.skipPrompt(s.wrongAnswersDeckFor(session.difficulty), rng)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (session.canUndo()) {
                        ExpressiveSecondaryButton(
                            label = "Undo last",
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.TAP)
                                session.undoLastTurn()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                ExpressiveSecondaryButton(
                    label = "End game now",
                    animationsOn = animationsOn,
                    onClick = {
                        session.endCasualOrManualGame { winIdx -> s.awardIndices(setOf(winIdx)) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            WrongAnswersPhase.SUMMARY -> {
                val champ = s.playerSlots.getOrElse(session.winnerIndex) { PlayerSlot(1, "Player 1") }
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel(if (session.casualMode) "MOST CHAOTIC WRONG ANSWERS" else "LAST ONE STANDING", color = p.successText)
                        WinnerBlobHero(champ.name.firstOrNull()?.uppercaseChar()?.toString() ?: "W", p.mint, animationsOn)
                        Text("${champ.name} wins (+1 pt)!", style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                        Text("${session.validWrongCount} chaotic wrong answers fired off.", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
                    }
                }
                ExpressivePrimaryButton(label = "Play again", containerColor = p.lemon, contentColor = p.onLemon, animationsOn = animationsOn, onClick = {
                    session.startRound(s.playerSlots.size, s.wrongAnswersDeckFor(session.difficulty), rng)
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
    LaunchedEffect(session.categoryFilter) {
        if (session.currentTopic.isBlank()) session.drawTopic(s.proveItDeckFor(session.categoryFilter), rng)
    }

    if (session.phase == ProveItPhase.PROVING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            session.failChallenge { defenderIdx -> s.awardIndices(setOf(defenderIdx)) }
        }
    }

    val challenger = s.playerSlots.getOrElse(session.challengerIndex % s.playerSlots.size.coerceAtLeast(1)) { PlayerSlot(1, "Player 1") }
    val defender = s.playerSlots.getOrElse(session.defenderIndex % s.playerSlots.size.coerceAtLeast(1)) { PlayerSlot(2, "Player 2") }
    val bidPop = remember { Animatable(1f) }
    LaunchedEffect(session.targetBid) {
        if (animationsOn) {
            bidPop.snapTo(1.12f)
            bidPop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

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
                        SectionLabel("BID TOPIC (${session.categoryFilter.uppercase()})", color = p.accentText)
                        Text(session.currentTopic, style = MaterialTheme.typography.headlineMedium, color = p.text)
                        Text("Raise the bid around the table until someone taps Challenge / Prove It! Failed proof awards Challenger +1 pt.", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                    }
                }
                SectionLabel("TOPIC CATEGORY")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("All", "General", "Movies").forEach { cat ->
                        ExpressiveChip(
                            label = cat,
                            selected = session.categoryFilter == cat,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.categoryFilter = cat
                                session.drawTopic(s.proveItDeckFor(cat), rng)
                                s.savePartyPref { putString("prove_it_cat", cat) }
                            }
                        )
                    }
                }
                ExpressiveSecondaryButton(label = "Draw new topic", animationsOn = animationsOn, onClick = { session.drawTopic(s.proveItDeckFor(session.categoryFilter), rng) }, modifier = Modifier.fillMaxWidth())

                Surface(shape = FakeFrameShapes.card, color = p.surface) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("LIVE BIDDING")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                PlayerAvatar(player = challenger, index = session.challengerIndex, size = SizeTokens.avatarDefault)
                                Column {
                                    Text(challenger.name, style = MaterialTheme.typography.titleLarge, color = p.text)
                                    Text("Challenger if missed: ${defender.name}", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                                }
                            }
                            Text(
                                "${session.targetBid}",
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                                color = p.accentText,
                                modifier = Modifier.graphicsLayer { scaleX = bidPop.value; scaleY = bidPop.value }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(label = "Raise Bid (+1)", animationsOn = animationsOn, onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                session.raiseBid(s.playerSlots.size)
                            }, modifier = Modifier.weight(1f))
                            ExpressiveSecondaryButton(label = "Switch bidder", animationsOn = animationsOn, onClick = {
                                val next = (session.challengerIndex + 1) % s.playerSlots.size.coerceAtLeast(1)
                                session.challengerIndex = next
                                session.defenderIndex = (next + 1) % s.playerSlots.size.coerceAtLeast(1)
                            }, modifier = Modifier.weight(1f))
                        }
                    }
                }

                StepperRow(label = "Target count", value = session.targetBid, min = 1, max = session.maxBidCap, enabled = true) {
                    session.targetBid = it
                }
                SectionLabel("PROOF TIMER & TARGET SCORE")
                ArcadeDurationChips(listOf(20, 30, 45), session.durationSeconds, animationsOn) {
                    session.durationSeconds = it
                    s.savePartyPref { putInt("prove_it_dur", it) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(3 to "First to 3", 5 to "First to 5", 7 to "First to 7").forEach { (pts, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.targetMatchScore == pts,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.targetMatchScore = pts
                                s.savePartyPref { putInt("prove_it_target", pts) }
                            }
                        )
                    }
                }

                ExpressivePrimaryButton(label = "Prove ${session.targetBid} in ${session.durationSeconds}s!", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.startProving(s.playerSlots.size)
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveSecondaryButton(label = "-1 Fix", animationsOn = animationsOn, onClick = {
                        feedback?.trigger(HapticEvent.TAP)
                        session.decrementNamed()
                    }, modifier = Modifier.weight(0.55f))
                    ExpressivePrimaryButton(label = "+1 Valid item named", containerColor = p.mint, contentColor = p.onMint, animationsOn = animationsOn, onClick = {
                        feedback?.trigger(HapticEvent.SUCCESS)
                        session.incrementNamed { idx -> s.awardIndices(setOf(idx)) }
                    }, modifier = Modifier.weight(1.45f))
                }
                OutlinedButton(
                    onClick = { session.failChallenge { defenderIdx -> s.awardIndices(setOf(defenderIdx)) } },
                    shape = FakeFrameShapes.pill,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonSecondaryHeight)
                ) { Text("End / Out of time", color = p.text) }
            }

            ProveItPhase.RESULT -> {
                if (session.challengeWon || session.matchChampIndex >= 0) ConfettiOverlay(animationsOn = animationsOn)
                val awardedPl = s.playerSlots.getOrNull(session.awardedWinnerIndex)
                val champPl = s.playerSlots.getOrNull(session.matchChampIndex)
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
                        if (!session.challengeWon && awardedPl != null) {
                            Text("Challenger ${awardedPl.name} earns +1 pt!", style = MaterialTheme.typography.titleMedium, color = p.accentText)
                        }
                        if (champPl != null) {
                            Text("Match champion: ${champPl.name} reached ${session.targetMatchScore} pts!", style = MaterialTheme.typography.titleLarge, color = p.successText, textAlign = TextAlign.Center)
                        }
                    }
                }
                ExpressivePrimaryButton(label = if (champPl != null) "Play new match" else "Next round", containerColor = p.coral, contentColor = p.onCoral, animationsOn = animationsOn, onClick = {
                    session.nextRound(s.playerSlots.size, s.proveItDeckFor(session.categoryFilter), rng)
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

    PinnedScreenScaffold(
        fillMaxViewport = session.phase == BudgetDraftPhase.COMPARE,
        bottomBar = draftBottomBar
    ) {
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

// ---------------------------- 14. Don't Say the Same ("dont_say_same") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DontSaySameScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.dontSaySameSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(2)
    val countScale = remember { Animatable(1f) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var lifecycleActive by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            lifecycleActive = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(session.phase, session.roundNumber, lifecycleActive) {
        if (session.phase == DontSaySamePhase.COUNTDOWN && lifecycleActive) {
            while (session.thinkSecondsLeft > 0 && lifecycleActive) {
                delay(1000L)
                session.thinkSecondsLeft--
            }
            for (beat in 3 downTo 1) {
                if (!lifecycleActive || session.phase != DontSaySamePhase.COUNTDOWN) return@LaunchedEffect
                session.pulseCount = beat
                feedback?.trigger(HapticEvent.TICK)
                if (animationsOn) {
                    countScale.snapTo(1.25f)
                    countScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
                }
                delay(850L)
            }
            if (session.phase == DontSaySamePhase.COUNTDOWN) {
                session.pulseCount = 0
                feedback?.trigger(HapticEvent.WIN)
                session.skipToMark()
            }
        }
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Don't Say the Same",
            backDescription = "Back",
            isClose = session.phase in setOf(DontSaySamePhase.COUNTDOWN, DontSaySamePhase.MARK),
            onBack = {
                if (session.phase in setOf(DontSaySamePhase.COUNTDOWN, DontSaySamePhase.MARK)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            DontSaySamePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.infoText)
                        Text(
                            "Everyone thinks silently about a category, then shouts ONE answer on 3-2-1. Anyone who matched answers loses a life!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                ExpressiveSwitchRow(
                    title = "Casual score mode (no elimination)",
                    subtitle = if (session.casualMode) "Score +1 whenever nobody else shares your answer" else "Everyone starts with lives until 1 survivor remains",
                    checked = session.casualMode,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.casualMode = it
                        s.savePartyPref { putBoolean("dss_casual", it) }
                    }
                )
                if (!session.casualMode) {
                    StepperRow(label = "Lives per player", value = session.livesPerPlayer, min = 1, max = 5, animationsOn = animationsOn) {
                        session.livesPerPlayer = it
                        s.savePartyPref { putInt("dss_lives", it) }
                    }
                }
                SectionLabel("THINKING TIME")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(3, 5, 8).forEach { sec ->
                        ExpressiveChip(
                            label = "${sec}s think",
                            selected = session.thinkSeconds == sec,
                            selectedColor = p.sky,
                            selectedContentColor = p.onSky,
                            animationsOn = animationsOn,
                            onClick = {
                                session.thinkSeconds = sec
                                s.savePartyPref { putInt("dss_think", sec) }
                            }
                        )
                    }
                }
                SectionLabel("CATEGORY DECK")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "All Categories", "General" to "General", "Movies" to "Movies", "Malayalam Cinema" to "Malayalam").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.categoryGroup == id,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.categoryGroup = id
                                s.savePartyPref { putString("dss_group", id) }
                            }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start Don't Say the Same",
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startMatch(s.playerSlots.size, s.dontSaySameDeckFor(session.categoryGroup), rng) }
                )
            }

            DontSaySamePhase.COUNTDOWN -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(
                        Modifier.fillMaxWidth().padding(Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        SectionLabel("ROUND ${session.roundNumber} · ${prompt.group.uppercase()}", color = p.infoText)
                        Text(prompt.text, style = MaterialTheme.typography.headlineLarge, color = p.text, textAlign = TextAlign.Center)
                        Text(
                            text = if (session.thinkSecondsLeft > 0) "Think silently… (${session.thinkSecondsLeft}s)" else "SHOUT ON ZERO!",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.accentText
                        )
                        Text(
                            text = if (session.thinkSecondsLeft > 0) "${session.thinkSecondsLeft}" else if (session.pulseCount > 0) "${session.pulseCount}" else "NOW!",
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                            color = p.dangerText,
                            modifier = Modifier.graphicsLayer {
                                scaleX = countScale.value
                                scaleY = countScale.value
                            }
                        )
                    }
                }
                ExpressiveSecondaryButton(
                    label = "Skip countdown -> Mark matches",
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.TAP)
                        session.skipToMark()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (session.canUndo()) {
                    ExpressiveSecondaryButton(
                        label = "Undo last mark",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.undoLastMark()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            DontSaySamePhase.MARK -> {
                val prompt = session.currentPrompt ?: return@PinnedScreenScaffold
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surface, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        SectionLabel("WHO MATCHED AN ANSWER? · ${prompt.text}", color = p.dangerText)
                        Text("Tap every player who said a duplicate answer (even multiple groups).", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                    }
                }
                s.playerSlots.forEachIndexed { idx, slot ->
                    val lf = session.lives[idx] ?: 0
                    val alive = session.casualMode || lf > 0
                    val picked = idx in session.selectedMatchers
                    Surface(
                        onClick = {
                            if (alive) {
                                feedback?.trigger(HapticEvent.SELECT)
                                session.toggleMatchPlayer(idx)
                            }
                        },
                        enabled = alive,
                        shape = FakeFrameShapes.medium,
                        color = if (picked) p.coral else if (alive) p.surface else p.surfaceHigh.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (picked) p.coral else p.outline.copy(alpha = if (alive) 0.35f else 0.14f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.minTouchTarget)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            PlayerAvatar(player = slot, index = idx, size = SizeTokens.avatarSmall)
                            Text(
                                text = slot.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (picked) p.onCoral else if (alive) p.text else p.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (session.casualMode) "${session.casualScores[idx] ?: 0} pts" else if (alive) "$lf lives" else "Out",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = if (picked) p.onCoral else if (alive) p.accentText else p.dangerText
                            )
                            if (picked) {
                                CheckmarkIcon(tint = p.onCoral, progress = 1f, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                val matchCount = session.selectedMatchers.size
                ExpressivePrimaryButton(
                    label = when {
                        session.casualMode && matchCount > 0 -> "Score unique answers & Next"
                        matchCount == 0 -> "No duplicates! Next category"
                        else -> "Deduct 1 life from $matchCount player(s)"
                    },
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(if (matchCount > 0) HapticEvent.CONFIRM else HapticEvent.SUCCESS)
                        session.applyMatchesAndAdvance(s.playerSlots.size, s.dontSaySameDeckFor(session.categoryGroup), rng) { winners ->
                            s.awardIndices(winners)
                        }
                    }
                )
                if (session.canUndo()) {
                    ExpressiveSecondaryButton(
                        label = "Undo last mark",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.undoLastMark()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (session.casualMode) {
                    ExpressiveSecondaryButton(
                        label = "Finish & show standings",
                        animationsOn = animationsOn,
                        onClick = {
                            session.finishCasualGame(s.playerSlots.size) { winners -> s.awardIndices(winners) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            DontSaySamePhase.RESULT -> {
                if (session.winnerIndices.isNotEmpty()) ConfettiOverlay(animationsOn = animationsOn)
                val winnerText = when {
                    session.simultaneousTie -> "Simultaneous knockout! Everyone dropped out together (0 pts)."
                    session.winnerIndices.isEmpty() -> "Match finished!"
                    else -> {
                        val names = session.winnerIndices.mapNotNull { s.playerSlots.getOrNull(it)?.name }
                        "${names.joinToString(", ")} wins Don't Say the Same (+1 pt)!"
                    }
                }
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel(if (session.simultaneousTie) "SIMULTANEOUS TIE" else "CHAMPION", color = if (session.simultaneousTie) p.accentText else p.successText)
                        val firstWin = session.winnerIndices.firstOrNull()?.let { s.playerSlots.getOrNull(it) }
                        if (firstWin != null) {
                            WinnerBlobHero(firstWin.name.firstOrNull()?.uppercaseChar()?.toString() ?: "W", p.sky, animationsOn)
                        }
                        Text(winnerText, style = MaterialTheme.typography.headlineMedium, color = p.text, textAlign = TextAlign.Center)
                        Text("Played ${session.roundNumber} round(s).", style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = p.textMuted)
                    }
                }
                ExpressivePrimaryButton(
                    label = if (session.simultaneousTie) "Tiebreaker rematch" else "Play again",
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    animationsOn = animationsOn,
                    onClick = { session.startMatch(s.playerSlots.size, s.dontSaySameDeckFor(session.categoryGroup), rng) }
                )
                ExpressiveSecondaryButton(label = "Change setup", animationsOn = animationsOn, onClick = { session.resetToSetup() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------- 15. Two Truths and a Lie ("two_truths") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwoTruthsScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.twoTruthsSession
    val validPlayers = s.hasValidPlayers(2)

    if (session.phase == TwoTruthsPhase.DISCUSSION && session.discussionSeconds > 0) {
        LifecycleTimerTicker(timer = session.discussionTimer, feedback = feedback) {}
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Two Truths and a Lie",
            backDescription = "Back",
            isClose = session.phase != TwoTruthsPhase.SETUP,
            onBack = {
                if (session.phase != TwoTruthsPhase.SETUP) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            TwoTruthsPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY & SCORING", color = p.dangerText)
                        Text(
                            "One storyteller writes two true statements and one lie privately. Correct guesses earn +1 pt; the storyteller earns +1 pt if under half find the lie!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("ROUNDS PER SESSION")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(1, 3, s.playerSlots.size.coerceAtLeast(2)).distinct().forEach { r ->
                        ExpressiveChip(
                            label = if (r == s.playerSlots.size) "All (${r})" else "$r round(s)",
                            selected = session.totalRounds == r,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                session.totalRounds = r
                                s.savePartyPref { putInt("tt_rounds", r) }
                            }
                        )
                    }
                }
                SectionLabel("DISCUSSION TIMER")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(0 to "Off", 45 to "45s", 60 to "60s").forEach { (sec, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.discussionSeconds == sec,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.discussionSeconds = sec
                                s.savePartyPref { putInt("tt_disc", sec) }
                            }
                        )
                    }
                }
                ExpressiveSwitchRow(
                    title = "Casual mode (no scoring)",
                    subtitle = if (session.casualMode) "Pure conversation game; no scoreboard points" else "Standard +1 scoring & storyteller bluff bonus",
                    checked = session.casualMode,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.casualMode = it
                        s.savePartyPref { putBoolean("tt_casual", it) }
                    }
                )
                ExpressiveSwitchRow(
                    title = "Show storyteller idea starters",
                    subtitle = "Gentle suggestions when a player needs inspiration",
                    checked = session.showIdeaPrompts,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.showIdeaPrompts = it
                        s.savePartyPref { putBoolean("tt_ideas", it) }
                    }
                )
                ExpressivePrimaryButton(
                    label = "Start Two Truths & a Lie",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startMatch(s.playerSlots.size) }
                )
            }

            TwoTruthsPhase.STORYTELLER_INPUT -> {
                val storyteller = s.playerSlots.getOrElse(session.storytellerIndex) { PlayerSlot(1, "Player 1") }
                if (!session.inputRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "ROUND ${session.currentRound}/${session.totalRounds} · STORYTELLER",
                        recipientName = storyteller.name,
                        subtitle = "Take the phone privately to enter 3 personal statements and mark the lie.",
                        ctaLabel = "Write my 3 statements",
                        accentColor = p.coral,
                        onAccentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.inputRevealed = true
                        }
                    )
                    ExpressiveSecondaryButton(
                        label = "Skip turn -> Next storyteller",
                        animationsOn = animationsOn,
                        onClick = { session.skipStorytellerTurn(s.playerSlots.size) },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val s1 = session.draftStatements.getOrElse(0) { "" }
                    val s2 = session.draftStatements.getOrElse(1) { "" }
                    val s3 = session.draftStatements.getOrElse(2) { "" }
                    val lieIdx = session.draftLieIndex
                    var reviewConfirm by remember(session.currentRound, session.storytellerIndex) { mutableStateOf(false) }

                    if (session.showIdeaPrompts) {
                        Text(
                            text = "Ideas: ${twoTruthsIdeaStarters[session.currentRound % twoTruthsIdeaStarters.size]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                    listOf(
                        0 to Triple(s1, { v: String -> if (v.length <= 120) session.draftStatements = listOf(v, s2, s3) }, "Statement #1"),
                        1 to Triple(s2, { v: String -> if (v.length <= 120) session.draftStatements = listOf(s1, v, s3) }, "Statement #2"),
                        2 to Triple(s3, { v: String -> if (v.length <= 120) session.draftStatements = listOf(s1, s2, v) }, "Statement #3")
                    ).forEach { (_, item) ->
                        val (value, onChange, hint) = item
                        TextField(
                            value = value,
                            onValueChange = onChange,
                            placeholder = { Text(hint, color = p.textMuted) },
                            shape = FakeFrameShapes.medium,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = p.surfaceHigh,
                                unfocusedContainerColor = p.surfaceHigh,
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val allFilled = s1.isNotBlank() && s2.isNotBlank() && s3.isNotBlank()
                    if (!reviewConfirm) {
                        SectionLabel("WHICH ONE IS THE LIE? (PRIVATE)")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            listOf(0 to "#1 is Lie", 1 to "#2 is Lie", 2 to "#3 is Lie").forEach { (idx, lbl) ->
                                ExpressiveChip(
                                    label = lbl,
                                    selected = lieIdx == idx,
                                    selectedColor = p.pink,
                                    selectedContentColor = p.onPink,
                                    animationsOn = animationsOn,
                                    onClick = {
                                        session.draftLieIndex = idx
                                        reviewConfirm = false
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        ExpressivePrimaryButton(
                            label = "Lock & hide lie before reveal",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            enabled = allFilled,
                            animationsOn = animationsOn,
                            onClick = { reviewConfirm = true }
                        )
                    } else {
                        Surface(shape = FakeFrameShapes.medium, color = p.surfaceHigh) {
                            Text(
                                "Ready! Statements stay visible, lie marker hidden. Tap Edit to adjust or Reveal to show everyone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.accentText,
                                modifier = Modifier.padding(Spacing.md)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            ExpressiveSecondaryButton(label = "Edit", animationsOn = animationsOn, onClick = { reviewConfirm = false }, modifier = Modifier.weight(1f))
                            ExpressivePrimaryButton(
                                label = "Show to group",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.CONFIRM)
                                    session.lockStatements(s1, s2, s3, lieIdx)
                                },
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    }
                }
            }

            TwoTruthsPhase.DISCUSSION -> {
                val storyteller = s.playerSlots.getOrElse(session.storytellerIndex) { PlayerSlot(1, "Player 1") }
                if (session.discussionSeconds > 0) {
                    RoundTimerBar(timer = session.discussionTimer, animationsOn = animationsOn, feedback = feedback)
                }
                SectionLabel("${storyteller.name}'S THREE STATEMENTS", color = p.accentText)
                session.statements.forEachIndexed { idx, statement ->
                    StaggeredEntry(index = idx, animationsOn = animationsOn) {
                        ExpressiveHeroCard(cornerIndex = idx % 4, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                            Row(
                                Modifier.fillMaxWidth().padding(Spacing.lg),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                Surface(shape = FakeFrameShapes.pill, color = p.sky) {
                                    Text("#${idx + 1}", color = p.onSky, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs))
                                }
                                Text(statement, style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                ExpressivePrimaryButton(
                    label = "Vote for the lie (${session.voteOrder.size} voters)",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.beginVoting(s.playerSlots.size) }
                )
            }

            TwoTruthsPhase.VOTE -> {
                val voterIdx = session.activeVoterIndex
                val voter = voterIdx?.let { s.playerSlots.getOrNull(it) }
                if (voter == null) {
                    ExpressivePrimaryButton(
                        label = "Reveal Lie & Results",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { session.phase = TwoTruthsPhase.RESULT }
                    )
                    return@PinnedScreenScaffold
                }
                if (!session.voterRevealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "LIE VOTE ${session.voteCursor + 1}/${session.voteOrder.size}",
                        recipientName = voter.name,
                        subtitle = "Storyteller does not vote. Pick which statement is the lie privately.",
                        ctaLabel = "Reveal my vote sheet",
                        accentColor = p.coral,
                        onAccentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.voterRevealed = true
                        }
                    )
                } else {
                    var picked by remember(session.voteCursor) { mutableIntStateOf(-1) }
                    SectionLabel("${voter.name}: WHICH ONE IS FALSE?", color = p.dangerText)
                    session.statements.forEachIndexed { idx, statement ->
                        val selected = picked == idx
                        Surface(
                            onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                picked = idx
                            },
                            shape = FakeFrameShapes.medium,
                            color = if (selected) p.coral else p.surfaceHigh,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.coral else p.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.minTouchTarget)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(Spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                Text("#${idx + 1}: $statement", style = MaterialTheme.typography.titleMedium, color = if (selected) p.onCoral else p.text, modifier = Modifier.weight(1f))
                                if (selected) CheckmarkIcon(tint = p.onCoral, progress = 1f, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Lock guess & pass",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = picked in 0..2,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.CONFIRM)
                            session.castLieVote(picked) { winners -> s.awardIndices(winners, 1) }
                        }
                    )
                }
            }

            TwoTruthsPhase.RESULT -> {
                val storyteller = s.playerSlots.getOrElse(session.storytellerIndex) { PlayerSlot(1, "Player 1") }
                if (session.storytellerEarnedPoint || session.correctVoterIndices.isNotEmpty()) ConfettiOverlay(animationsOn = animationsOn)
                SectionLabel("THE LIE WAS STATEMENT #${session.lieIndex + 1}", color = p.dangerText)
                session.statements.forEachIndexed { idx, statement ->
                    val isLie = idx == session.lieIndex
                    ExpressiveHeroCard(
                        cornerIndex = idx % 4,
                        containerColor = if (isLie) p.surfaceHighest else p.surface,
                        blobColor = if (isLie) p.pink else p.mint,
                        animationsOn = animationsOn
                    ) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            SectionLabel(if (isLie) "LIE #${idx + 1}" else "TRUTH #${idx + 1}", color = if (isLie) p.dangerText else p.successText)
                            Text(statement, style = MaterialTheme.typography.titleMedium, color = p.text)
                            val votersWhoPicked = session.votes.filterValues { it == idx }.keys.mapNotNull { s.playerSlots.getOrNull(it)?.name }
                            if (votersWhoPicked.isNotEmpty()) {
                                Text("Picked by: ${votersWhoPicked.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                            }
                        }
                    }
                }
                Text(
                    text = when {
                        session.casualMode -> "${session.correctVoterIndices.size}/${session.voteOrder.size} spotted ${storyteller.name}'s lie (Casual mode)."
                        session.storytellerEarnedPoint -> "${storyteller.name} fooled the majority (+1 pt) · ${session.correctVoterIndices.size} guessed right (+1 pt)!"
                        else -> "${session.correctVoterIndices.size}/${session.voteOrder.size} spotted the lie (+1 pt each)!"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = p.text
                )
                val hasNext = session.currentRound < session.totalRounds
                ExpressivePrimaryButton(
                    label = if (hasNext) "Next storyteller (${session.currentRound + 1}/${session.totalRounds})" else "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        if (hasNext) session.advanceNextRound(s.playerSlots.size)
                        else session.startMatch(s.playerSlots.size)
                    }
                )
                ExpressiveSecondaryButton(label = "Change setup", animationsOn = animationsOn, onClick = { session.resetToSetup() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------- 16. Secret Scale ("secret_scale") ----------------------------

@Composable
private fun SecretScaleSpectrumBar(
    leftLabel: String,
    rightLabel: String,
    markerPos: Int,
    showTargetZones: Boolean,
    secretTarget: Int,
    showGuessMarker: Boolean,
    interactive: Boolean,
    animationsOn: Boolean,
    onChangePos: (Int) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val smoothMarker by animateFloatAsState(
        targetValue = markerPos.coerceIn(0, 100) / 100f,
        animationSpec = if (animationsOn) spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium) else tween(0),
        label = "scaleMarker"
    )
    val zoneRevealFrac by animateFloatAsState(
        targetValue = if (showTargetZones) 1f else 0f,
        animationSpec = if (animationsOn) tween(260) else tween(0),
        label = "scaleZones"
    )

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(leftLabel, style = MaterialTheme.typography.labelLarge, color = p.text, modifier = Modifier.weight(1f))
            Text(rightLabel, style = MaterialTheme.typography.labelLarge, color = p.text, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        val baseModifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics {
                contentDescription = if (interactive) "Guess position $markerPos out of 100" else "Scale spectrum display"
            }
        val gestureModifier = if (interactive) {
            baseModifier
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onChangePos((frac * 100f).toInt())
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onChangePos((frac * 100f).toInt())
                    }
                }
        } else baseModifier

        Canvas(modifier = gestureModifier) {
            val pad = 18.dp.toPx()
            val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
            val cy = size.height * 0.5f
            val barH = 18.dp.toPx()
            drawRoundRect(
                color = p.surfaceHighest,
                topLeft = Offset(pad, cy - barH / 2f),
                size = Size(trackW, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            if (zoneRevealFrac > 0.01f) {
                val targetFrac = (secretTarget.coerceIn(0, 100) / 100f)
                fun drawBand(radiusPts: Int, col: Color, alpha: Float) {
                    val left = ((targetFrac - radiusPts / 100f).coerceIn(0f, 1f)) * trackW + pad
                    val right = ((targetFrac + radiusPts / 100f).coerceIn(0f, 1f)) * trackW + pad
                    drawRect(
                        color = col.copy(alpha = alpha * zoneRevealFrac),
                        topLeft = Offset(left, cy - barH / 2f),
                        size = Size((right - left).coerceAtLeast(2f), barH)
                    )
                }
                drawBand(35, p.sky, 0.35f)
                drawBand(25, p.lemon, 0.45f)
                drawBand(15, p.mint, 0.65f)
                drawBand(5, p.coral, 0.90f)
                val tx = pad + targetFrac * trackW
                drawLine(p.text, Offset(tx, cy - 22.dp.toPx()), Offset(tx, cy + 22.dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
            if (showGuessMarker) {
                val mx = pad + smoothMarker * trackW
                drawCircle(color = p.text, radius = 15.dp.toPx(), center = Offset(mx, cy))
                drawCircle(color = p.mint, radius = 11.dp.toPx(), center = Offset(mx, cy))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecretScaleScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.secretScaleSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val validPlayers = s.hasValidPlayers(2)

    if (session.phase == SecretScalePhase.GUESS && session.discussionSeconds > 0) {
        LifecycleTimerTicker(timer = session.discussionTimer, feedback = feedback) {}
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(SecretScalePhase.CLUE_REVEAL, SecretScalePhase.GUESS, SecretScalePhase.REVEAL)) {
        ScreenHeader(
            title = "Secret Scale",
            backDescription = "Back",
            isClose = session.phase != SecretScalePhase.SETUP,
            onBack = {
                if (session.phase != SecretScalePhase.SETUP) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            SecretScalePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY & BANDS", color = p.successText)
                        Text(
                            "One clue giver peaks at a 0–100 target between two opposite concepts and gives one clue. Guess within ±5 (4 pts), ±15 (3 pts), ±25 (2 pts), or ±35 (1 pt)!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("ROUNDS")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(3, 5, s.playerSlots.size.coerceAtLeast(2)).distinct().forEach { r ->
                        ExpressiveChip(
                            label = "$r round(s)",
                            selected = session.totalRounds == r,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.totalRounds = r
                                s.savePartyPref { putInt("ss_rounds", r) }
                            }
                        )
                    }
                }
                SectionLabel("SCALE DECK")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "All Scales", "General" to "General", "Movies" to "Movies").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.categoryGroup == id,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.categoryGroup = id
                                s.savePartyPref { putString("ss_group", id) }
                            }
                        )
                    }
                }
                SectionLabel("DISCUSSION TIMER")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf(0 to "Off", 45 to "45s", 60 to "60s").forEach { (sec, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.discussionSeconds == sec,
                            selectedColor = p.sky,
                            selectedContentColor = p.onSky,
                            animationsOn = animationsOn,
                            onClick = {
                                session.discussionSeconds = sec
                                s.savePartyPref { putInt("ss_disc", sec) }
                            }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start Secret Scale",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startMatch(s.secretScaleDeckFor(session.categoryGroup), s.playerSlots.size, rng) }
                )
            }

            SecretScalePhase.CLUE_HANDOFF -> {
                val giver = s.playerSlots.getOrElse(session.clueGiverIndex) { PlayerSlot(1, "Player 1") }
                HandoffPrivacyCard(
                    badgeLabel = "ROUND ${session.currentRound}/${session.totalRounds} · CLUE GIVER",
                    recipientName = giver.name,
                    subtitle = "Hide the screen from your team before viewing the secret 0–100 target position.",
                    ctaLabel = "Reveal my target point",
                    accentColor = p.mint,
                    onAccentColor = p.onMint,
                    animationsOn = animationsOn,
                    onReveal = {
                        feedback?.trigger(HapticEvent.CARD_FLIP)
                        session.revealToClueGiver()
                    }
                )
            }

            SecretScalePhase.CLUE_REVEAL -> {
                val pair = session.currentScale ?: return@PinnedScreenScaffold
                val giver = s.playerSlots.getOrElse(session.clueGiverIndex) { PlayerSlot(1, "Player 1") }
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("${giver.name}'S PRIVATE TARGET: ${session.secretTarget} / 100", color = p.accentText)
                        SecretScaleSpectrumBar(
                            leftLabel = pair.leftLabel,
                            rightLabel = pair.rightLabel,
                            markerPos = session.secretTarget,
                            showTargetZones = true,
                            secretTarget = session.secretTarget,
                            showGuessMarker = false,
                            interactive = false,
                            animationsOn = animationsOn,
                            onChangePos = {}
                        )
                        Text("Think of one short clue representing position ${session.secretTarget}.", style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                ExpressivePrimaryButton(
                    label = "Hide target & let group guess",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.lockClueAndStartGuessing()
                    }
                )
            }

            SecretScalePhase.GUESS -> {
                val pair = session.currentScale ?: return@PinnedScreenScaffold
                val giver = s.playerSlots.getOrElse(session.clueGiverIndex) { PlayerSlot(1, "Player 1") }
                if (session.discussionSeconds > 0) {
                    RoundTimerBar(timer = session.discussionTimer, animationsOn = animationsOn, feedback = feedback)
                }
                SectionLabel("${giver.name.uppercase()} GAVE A CLUE · DIAL YOUR GUESS", color = p.infoText)
                FakeFrame3DStage(
                    props = FakeFrame3DProps(
                        scene = FakeFrame3DScene.GAUGE,
                        primaryFloat = session.guessValue / 100f,
                        secondaryFloat = 0f,
                        primaryBool = false
                    ),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.48f)
                        .heightIn(min = 175.dp, max = 285.dp)
                        .clip(expressiveCardShape(1)),
                    fallback2D = {
                        SpectrumDialCanvas(
                            guessValue = session.guessValue,
                            targetValue = null,
                            revealTarget = false,
                            leftLabel = pair.leftLabel,
                            rightLabel = pair.rightLabel,
                            animationsOn = animationsOn,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
                SecretScaleSpectrumBar(
                    leftLabel = pair.leftLabel,
                    rightLabel = pair.rightLabel,
                    markerPos = session.guessValue,
                    showTargetZones = false,
                    secretTarget = 0,
                    showGuessMarker = true,
                    interactive = true,
                    animationsOn = animationsOn,
                    onChangePos = { session.setGuess(it) }
                )
                Text(
                    text = "Guess: ${session.guessValue} / 100",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    color = p.accentText,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    listOf(-5 to "-5", -1 to "-1", 1 to "+1", 5 to "+5").forEach { (delta, lbl) ->
                        ExpressiveSecondaryButton(
                            label = lbl,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.TAP)
                                session.nudgeGuess(delta)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Lock guess (${session.guessValue}) & reveal",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.submitGuess { giverIdx, pts ->
                            s.awardIndices(setOf(giverIdx), pts)
                        }
                    }
                )
            }

            SecretScalePhase.REVEAL -> {
                val pair = session.currentScale ?: return@PinnedScreenScaffold
                if (session.lastPoints >= 3) ConfettiOverlay(animationsOn = animationsOn)
                FakeFrame3DStage(
                    props = FakeFrame3DProps(
                        scene = FakeFrame3DScene.GAUGE,
                        primaryFloat = session.guessValue / 100f,
                        secondaryFloat = session.secretTarget / 100f,
                        primaryBool = true,
                        actionTick = session.currentRound
                    ),
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.48f)
                        .heightIn(min = 175.dp, max = 285.dp)
                        .clip(expressiveCardShape(1)),
                    fallback2D = {
                        SpectrumDialCanvas(
                            guessValue = session.guessValue,
                            targetValue = session.secretTarget,
                            revealTarget = true,
                            leftLabel = pair.leftLabel,
                            rightLabel = pair.rightLabel,
                            animationsOn = animationsOn
                        )
                    }
                )
                ResultPop(popKey = "${session.currentRound}_${session.lastPoints}", animationsOn = animationsOn) {
                    ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = if (session.lastPoints > 0) p.mint else p.pink, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                            SectionLabel(if (session.lastPoints == 4) "BULLSEYE!" else "TARGET REVEALED", color = if (session.lastPoints > 0) p.successText else p.dangerText)
                            Text(
                                text = "+${session.lastPoints} pt(s)!",
                                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                                color = if (session.lastPoints > 0) p.successText else p.dangerText
                            )
                            Text(
                                text = "Target: ${session.secretTarget} · Guess: ${session.guessValue} (Distance: ${session.lastDistance}) · Total team score: ${session.teamScore}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                val hasNext = session.currentRound < session.totalRounds
                ExpressivePrimaryButton(
                    label = if (hasNext) "Next round (${session.currentRound + 1}/${session.totalRounds})" else "Play again",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        if (hasNext) session.advanceNextRound(s.secretScaleDeckFor(session.categoryGroup), s.playerSlots.size, rng)
                        else session.startMatch(s.secretScaleDeckFor(session.categoryGroup), s.playerSlots.size, rng)
                    }
                )
                ExpressiveSecondaryButton(label = "Change setup", animationsOn = animationsOn, onClick = { session.resetToSetup() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------------------------- 17. Game Night Playlist ("game_night") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameNightScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.gameNightSession

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Game Night",
            backDescription = "Back",
            isClose = session.phase == GameNightPhase.RUNNING,
            onBack = {
                if (session.phase == GameNightPhase.RUNNING) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            GameNightPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("OFFLINE PLAYLIST RUNNER", color = p.accentText)
                        Text(
                            "Build your custom Game Night lineup, reorder games freely, reuse the active squad (${s.playerSlots.size} players), and track one shared session scoreboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }
                SectionLabel("SELECT GAMES (${session.selectedIds.size} QUEUED)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    partyGameCatalog.forEach { item ->
                        val picked = item.id in session.selectedIds
                        val supportsGroup = s.playerSlots.size in item.minPlayers..item.maxPlayers
                        ExpressiveChip(
                            label = if (supportsGroup) item.title else "${item.title} (${item.minPlayers}–${item.maxPlayers})",
                            selected = picked,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { if (supportsGroup) session.toggleGame(item.id) }
                        )
                    }
                }

                if (session.selectedIds.isNotEmpty()) {
                    SectionLabel("PLAYLIST ORDER")
                    session.selectedIds.forEachIndexed { idx, id ->
                        val entry = partyGameCatalog.firstOrNull { it.id == id } ?: return@forEachIndexed
                        Surface(shape = FakeFrameShapes.medium, color = p.surface, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Text("${idx + 1}. ${entry.title}", style = MaterialTheme.typography.titleSmall, color = p.text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                ExpressiveSecondaryButton(label = "↑", animationsOn = animationsOn, onClick = { session.moveUp(idx) })
                                ExpressiveSecondaryButton(label = "↓", animationsOn = animationsOn, onClick = { session.moveDown(idx) })
                            }
                        }
                    }
                }

                StepperRow(label = "Target rounds / game", value = session.roundsPerGame, min = 1, max = 3, animationsOn = animationsOn) {
                    session.roundsPerGame = it
                }
                ExpressiveSwitchRow(
                    title = "Track session scoreboard",
                    subtitle = if (session.keepScore) "Leaderboard persists across every queued game" else "Casual fun playlist",
                    checked = session.keepScore,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.keepScore = it }
                )
                ExpressivePrimaryButton(
                    label = "Start Game Night (${session.selectedIds.size} games)",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = session.selectedIds.isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.startPlaylist(s.playerSlots.size)
                    }
                )
            }

            GameNightPhase.RUNNING -> {
                val item = session.currentItem
                if (item == null) {
                    session.finishEarly()
                    return@PinnedScreenScaffold
                }
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("UP NEXT · GAME ${session.currentIndex + 1} OF ${session.selectedIds.size}", color = p.accentText)
                        Text(item.title, style = MaterialTheme.typography.displaySmall, color = p.text)
                        Text("${item.category} · ${item.durationLabel} · Suggested ${session.roundsPerGame} round(s)", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                    }
                }
                ExpressivePrimaryButton(
                    label = "Play ${item.title} now",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        val dest = com.fakeframes.game.games.findGameDefinition(item.id)?.route ?: item.id
                        s.navigateTo(dest)
                    }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveSecondaryButton(
                        label = "Skip game",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.advanceStep(skipped = true)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveSecondaryButton(
                        label = "Mark done & Next",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.advanceStep(skipped = false)
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }

                val recs = recommendNextPartyGames(
                    playerCount = s.playerSlots.size,
                    alreadyPlayedIds = session.playedIds + session.skippedIds,
                    excludedIds = session.selectedIds.toSet()
                )
                if (recs.isNotEmpty()) {
                    SectionLabel("RECOMMENDED ADD-ONS FOR ${s.playerSlots.size} PLAYERS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        recs.forEach { rec ->
                            ExpressiveChip(
                                label = "+ Add ${rec.title}",
                                selected = false,
                                selectedColor = p.sky,
                                selectedContentColor = p.onSky,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.SELECT)
                                    session.appendAndJumpTo(rec.id)
                                }
                            )
                        }
                    }
                }

                if (session.keepScore) {
                    SectionLabel("SESSION LEADERBOARD")
                    EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                }
                ExpressiveSecondaryButton(
                    label = "End Game Night early",
                    containerColor = p.pink,
                    contentColor = p.onPink,
                    animationsOn = animationsOn,
                    onClick = { session.finishEarly() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            GameNightPhase.SUMMARY -> {
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
                        SectionLabel("GAME NIGHT COMPLETE", color = p.successText)
                        Text("${session.playedIds.size} game(s) finished · ${session.skippedIds.size} skipped.", style = MaterialTheme.typography.titleLarge, color = p.text, textAlign = TextAlign.Center)
                    }
                }
                if (session.keepScore) {
                    SectionLabel("FINAL LEADERBOARD")
                    EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                }
                ExpressivePrimaryButton(label = "Plan new Game Night", containerColor = p.lemon, contentColor = p.onLemon, animationsOn = animationsOn, onClick = {
                    session.resetToSetup()
                })
                ExpressiveSecondaryButton(label = "Back to Party Pack", animationsOn = animationsOn, onClick = {
                    session.resetToSetup()
                    s.navigateTo("party_hub")
                }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
