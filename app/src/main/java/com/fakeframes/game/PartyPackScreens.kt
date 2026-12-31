package com.fakeframes.game

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.core.content.edit
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.security.SecureRandom
import kotlin.random.asKotlinRandom

// ---------------------------- Shared Party Pack Helpers ----------------------------

@Composable
fun LifecycleTimerTicker(
    timer: PartyRoundTimer,
    feedback: AppFeedbackService?,
    onExpire: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, timer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                timer.pause(fromLifecycle = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(timer.isRunning) {
        while (timer.isRunning) {
            delay(1000L)
            val stillRunning = timer.tick()
            if (timer.remainingSeconds in 1..5 && stillRunning) {
                feedback?.trigger(HapticEvent.TICK)
            }
            if (!stillRunning && timer.isExpired) {
                feedback?.trigger(HapticEvent.WIN)
                onExpire()
                break
            }
        }
    }
}

@Composable
fun RoundTimerBar(
    timer: PartyRoundTimer,
    animationsOn: Boolean,
    feedback: AppFeedbackService?
) {
    val p = LocalFakeFramePalette.current
    Surface(
        shape = FakeFrameShapes.card,
        color = p.surface,
        border = BorderStroke(1.dp, if (timer.isExpired) p.dangerText else p.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            CountdownRing(
                secondsLeft = timer.remainingSeconds,
                totalSeconds = timer.totalSeconds,
                animationsOn = animationsOn
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = when {
                        timer.isExpired -> "Time's up!"
                        timer.isPaused && timer.autoPausedByLifecycle -> "Paused (app paused)"
                        timer.isPaused -> "Paused"
                        timer.isRunning -> "Timer running"
                        else -> "Ready"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (timer.isExpired) p.dangerText else p.text
                )
                Text(
                    text = if (timer.isPaused) "Tap Resume when ready." else "Tap Pause any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }
            if (!timer.isExpired && (timer.isRunning || timer.isPaused)) {
                ExpressiveSecondaryButton(
                    label = if (timer.isPaused) "Resume" else "Pause",
                    containerColor = if (timer.isPaused) p.lemon else p.surfaceHigh,
                    contentColor = if (timer.isPaused) p.onLemon else p.text,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.TAP)
                        if (timer.isPaused) timer.resume() else timer.pause(fromLifecycle = false)
                    }
                )
            }
        }
    }
}

@Composable
fun HandoffPrivacyCard(
    badgeLabel: String,
    recipientName: String,
    subtitle: String,
    ctaLabel: String,
    accentColor: Color,
    onAccentColor: Color,
    animationsOn: Boolean,
    onReveal: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        ExpressiveHeroCard(
            cornerIndex = 0,
            containerColor = p.surfaceHigh,
            blobColor = accentColor,
            animationsOn = animationsOn,
            onClick = onReveal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Surface(shape = FakeFrameShapes.pill, color = accentColor) {
                    Text(
                        text = badgeLabel,
                        color = onAccentColor,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                    )
                }
                Text(
                    text = "Pass phone to $recipientName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.text
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted
                )
            }
        }

        ExpressivePrimaryButton(
            label = ctaLabel,
            containerColor = accentColor,
            contentColor = onAccentColor,
            animationsOn = animationsOn,
            onClick = onReveal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArcadeDurationChips(
    options: List<Int>,
    selectedSeconds: Int,
    animationsOn: Boolean,
    onSelect: (Int) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        options.forEach { sec ->
            val p = LocalFakeFramePalette.current
            ExpressiveChip(
                label = "${sec}s",
                selected = selectedSeconds == sec,
                selectedColor = p.lemon,
                selectedContentColor = p.onLemon,
                animationsOn = animationsOn,
                onClick = { onSelect(sec) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MovieFilterSelectors(
    language: String,
    decade: Int,
    animationsOn: Boolean,
    onLanguageSelected: (String) -> Unit,
    onDecadeSelected: (Int) -> Unit
) {
    val p = LocalFakeFramePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SectionLabel("LANGUAGE")
        LanguagePicker(
            langs = supportedLanguages,
            selected = language,
            countFor = null,
            change = onLanguageSelected
        )
        SectionLabel("RELEASE ERA")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            listOf(
                0 to "Any year",
                -1 to "Classics",
                1980 to "1980s",
                1990 to "1990s",
                2000 to "2000s",
                2010 to "2010s",
                2020 to "2020s"
            ).forEach { (dec, label) ->
                ExpressiveChip(
                    label = label,
                    selected = decade == dec,
                    selectedColor = p.lemon,
                    selectedContentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = { onDecadeSelected(if (dec != 0 && decade == dec) 0 else dec) }
                )
            }
        }
    }
}

@Composable
fun ModeHeaderActions(
    onShowHelp: () -> Unit,
    onHome: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surface,
            modifier = Modifier
                .size(SizeTokens.iconControl)
                .clip(FakeFrameShapes.pill)
                .clickable {
                    feedback?.trigger(HapticEvent.TAP)
                    onShowHelp()
                }
                .semantics { contentDescription = "How to play" }
        ) {
            Box(contentAlignment = Alignment.Center) {
                HelpQuestionIcon(tint = p.text, modifier = Modifier.size(Spacing.gutter))
            }
        }
        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surface,
            modifier = Modifier
                .size(SizeTokens.iconControl)
                .clip(FakeFrameShapes.pill)
                .clickable {
                    feedback?.trigger(HapticEvent.TAP)
                    onHome()
                }
                .semantics { contentDescription = "Go Home" }
        ) {
            Box(contentAlignment = Alignment.Center) {
                HomeIcon(tint = p.text, modifier = Modifier.size(Spacing.gutter))
            }
        }
    }
}

@Composable
fun ActionFeedbackBanner(kind: String, animationsOn: Boolean) {
    if (kind.isBlank()) return
    val p = LocalFakeFramePalette.current
    val targetBg = when (kind) {
        "correct" -> p.mint
        "violation" -> p.pink
        else -> p.lemon
    }
    val fg = when (kind) {
        "correct" -> p.onMint
        "violation" -> p.onPink
        else -> p.onLemon
    }
    val animBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard) else tween(0),
        label = "feedbackFlash"
    )
    Surface(shape = FakeFrameShapes.pill, color = animBg) {
        Text(
            text = when (kind) {
                "correct" -> "Point scored! (+1)"
                "violation" -> "Forbidden word used (0 pts)"
                else -> "Skipped (0 pts)"
            },
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
        )
    }
}

// ---------------------------- Party Pack Hub ("party_hub") ----------------------------

@Composable
fun PartyPackHubScreen(
    s: GameState,
    animationsOn: Boolean,
    onShowHelp: (String) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    var expandedPreviewId by remember { mutableStateOf<String?>(null) }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Party Pack",
            backDescription = "Back to Home",
            onBack = { s.navigateTo("home") }
        )

        Text(
            text = "Sixteen pass-and-play party games working completely offline on one phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )

        if (s.gameNightSession.phase == GameNightPhase.RUNNING) {
            val gnItem = s.gameNightSession.currentItem
            ExpressivePrimaryButton(
                label = if (gnItem != null) "Resume Game Night (${gnItem.title})" else "Resume Game Night Playlist",
                containerColor = p.lemon,
                contentColor = p.onLemon,
                animationsOn = animationsOn,
                onClick = { s.navigateTo("game_night") }
            )
        }

        ExpressiveHeroCard(
            cornerIndex = 2,
            containerColor = p.surfaceHigh,
            blobColor = p.lemon,
            animationsOn = animationsOn,
            onClick = { s.navigateTo("game_night") }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.gutter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(SizeTokens.avatarDefault)
                        .clip(FakeFrameShapes.pill)
                        .background(p.lemon)
                ) {
                    PlaylistIcon(tint = p.onLemon, modifier = Modifier.size(Spacing.xl))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Surface(shape = FakeFrameShapes.pill, color = p.lemon.copy(alpha = 0.22f)) {
                        Text(
                            text = "PLAYLIST · SMART QUEUE",
                            color = p.accentText,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 3.dp)
                        )
                    }
                    Text("Game Night Playlist", style = MaterialTheme.typography.headlineSmall, color = p.text)
                    Text("Queue games in order, track scores together & get next-game picks.", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                }
            }
        }

        data class HubGameEntry(
            val id: String,
            val category: String,
            val title: String,
            val pitch: String,
            val previewTip: String,
            val pill: String,
            val bg: Color,
            val fg: Color,
            val blob: Color,
            val icon: @Composable () -> Unit
        )

        val entries = listOf(
            // Quick & Funny
            HubGameEntry(
                id = "dont_say_same",
                category = "Quick & Funny",
                title = "Don't Say the Same",
                pitch = "Everyone shouts one category answer after 3-2-1—matching players lose a life!",
                previewTip = "Think 5s -> 3-2-1 shout -> Host taps matching answers -> Undo & Casual included.",
                pill = "2+ players · ~5 min",
                bg = p.sky,
                fg = p.onSky,
                blob = p.mint,
                icon = { SameWaveIcon(tint = p.sky, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "hot_bomb",
                category = "Quick & Funny",
                title = "Hot Bomb",
                pitch = "Shout a matching answer and pass the hidden monotonic fuse before it blows!",
                previewTip = "Hidden 10–30s fuse, 3-lives elimination or 2P Split Duel, plus Pass Undo.",
                pill = "2+ players · ~4 min",
                bg = p.coral,
                fg = p.onCoral,
                blob = p.pink,
                icon = { BombIcon(tint = p.coral, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "wrong_answers",
                category = "Quick & Funny",
                title = "Wrong Answers Only",
                pitch = "Give an intentionally wrong answer before the 4-second pressure clock expires.",
                previewTip = "4s fast timer, 3 lives or Casual score, Skip & Undo controls.",
                pill = "2+ players · ~4 min",
                bg = p.pink,
                fg = p.onPink,
                blob = p.lemon,
                icon = { WrongBoltIcon(tint = p.pink, modifier = Modifier.size(Spacing.xl)) }
            ),
            // Bluff & Deduction
            HubGameEntry(
                id = "prompt_impostor",
                category = "Bluff & Deduction",
                title = "Question Impostor",
                pitch = "Everyone privately answers a question or number twist—both questions stay hidden until voting ends.",
                previewTip = "Private answer handoff, hidden-question group debate, +1 crew / +2 impostor.",
                pill = "3+ players · ~7 min",
                bg = p.sky,
                fg = p.onSky,
                blob = p.mint,
                icon = { QuestionBadgeIcon(tint = p.sky, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "stopwatch",
                category = "Bluff & Deduction",
                title = "Stopwatch Impostor",
                pitch = "Everyone runs a monotonic blind stopwatch toward a target; spot who got a decoy time.",
                previewTip = "Crew target vs impostor decoy target, timeline plot, +1 crew / +2 impostor.",
                pill = "3+ players · ~6 min",
                bg = p.lemon,
                fg = p.onLemon,
                blob = p.softCoral,
                icon = { StopwatchIcon(tint = p.lemon, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "two_truths",
                category = "Bluff & Deduction",
                title = "Two Truths and a Lie",
                pitch = "Share three personal statements privately—let non-storytellers vote out the fake one.",
                previewTip = "Private lie marker, storyteller excluded from voting, +1 bonus if <50% guess right.",
                pill = "2+ players · ~8 min",
                bg = p.coral,
                fg = p.onCoral,
                blob = p.lemon,
                icon = { TwoTruthsIcon(tint = p.coral, modifier = Modifier.size(Spacing.xl)) }
            ),
            // Movie & Performance
            HubGameEntry(
                id = "charades",
                category = "Movie & Performance",
                title = "Movie Charades",
                pitch = "Act out secret movie titles silently while teammates beat the timer.",
                previewTip = "Popular Hits filter, Malayalam & multi-language support, optional 3-Round Escalation.",
                pill = "2+ players · ~6 min",
                bg = p.coral,
                fg = p.onCoral,
                blob = p.softCoral,
                icon = { ClapperIcon(tint = p.coral, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "forbidden",
                category = "Movie & Performance",
                title = "Forbidden Words",
                pitch = "Describe the secret target word without saying any banned words below it.",
                previewTip = "48 curated Cards across Movies Deck & Everyday Mix with Easy/Medium/Hard filters.",
                pill = "2+ players · ~6 min",
                bg = p.lemon,
                fg = p.onLemon,
                blob = p.softCoral,
                icon = { BanSlashIcon(tint = p.lemon, modifier = Modifier.size(Spacing.xl)) }
            ),
            // Creativity & Challenges
            HubGameEntry(
                id = "prove_it",
                category = "Creativity & Challenges",
                title = "Prove It!",
                pitch = "Escalate live bids on a topic, then shout 'Prove It!' to race the 30s clock.",
                previewTip = "Raise Bid loop, challenger earns +1 on missed proof, -1 count fix.",
                pill = "2+ players · ~5 min",
                bg = p.coral,
                fg = p.onCoral,
                blob = p.lemon,
                icon = { SolidPlayTriangleIcon(tint = p.coral, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "secret_scale",
                category = "Creativity & Challenges",
                title = "Secret Scale",
                pitch = "Give one creative clue for a secret 0–100 target; teams dial the spectrum to score 1–4 pts.",
                previewTip = "Opposite concepts 0–100 spectrum, drag + +/- steppers, band zones revealed at end.",
                pill = "2+ players · ~7 min",
                bg = p.mint,
                fg = p.onMint,
                blob = p.lemon,
                icon = { ScaleBalanceIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl)) }
            ),
            // Classic Party Favorites
            HubGameEntry(
                id = "forehead",
                category = "Classic Party Favorites",
                title = "Forehead Guess",
                pitch = "Hold phone facing the group; guess movies, actors, or characters from clues.",
                previewTip = "Large screen-out prompt, Correct/Skip buttons & optional tilt gestures.",
                pill = "2+ players · ~5 min",
                bg = p.mint,
                fg = p.onMint,
                blob = p.sky,
                icon = { ForeheadCardIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "likely",
                category = "Classic Party Favorites",
                title = "Most Likely To",
                pitch = "Pick a lighthearted prompt and pass the phone for secret group votes.",
                previewTip = "34 curated prompts plus custom deck import, fair tie reveal.",
                pill = "3+ rec. · ~5 min",
                bg = p.sky,
                fg = p.onSky,
                blob = p.mint,
                icon = { CrownIcon(tint = p.sky, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "categories",
                category = "Classic Party Favorites",
                title = "Categories Countdown",
                pitch = "Name a fit before the shared turn clock expires, or get knocked out.",
                previewTip = "14 Malayalam cinema & general categories with shared turn timer.",
                pill = "2+ players · ~4 min",
                bg = p.pink,
                fg = p.onPink,
                blob = p.softPink,
                icon = { WordSparkleIcon(tint = p.pink, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "fact_fiction",
                category = "Classic Party Favorites",
                title = "Fact or Fiction",
                pitch = "Crew learns a real surprising fact; the impostor invents a fake one from a topic clue.",
                previewTip = "15+ verified trivia secrets vs bluffing impostor.",
                pill = "3+ players · ~6 min",
                bg = p.mint,
                fg = p.onMint,
                blob = p.sky,
                icon = { FactCheckIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "budget_draft",
                category = "Classic Party Favorites",
                title = "\$20 Draft",
                pitch = "Secretly build the best 5-pick squad under a \$20 budget, then let the table crown a winner.",
                previewTip = "3 themed boards, \$5/\$3/\$1 picks, strict budget solver.",
                pill = "2 teams · ~5 min",
                bg = p.mint,
                fg = p.onMint,
                blob = p.lemon,
                icon = { DraftTicketIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl)) }
            ),
            HubGameEntry(
                id = "wink_murder",
                category = "Classic Party Favorites",
                title = "Wink Murder",
                pitch = "Private role deal—put the phone away while murderers secretly wink across the room.",
                previewTip = "Secret Murderer / Detective / Civilian pass-and-play card deal.",
                pill = "4+ players · ~6 min",
                bg = p.sky,
                fg = p.onSky,
                blob = p.pink,
                icon = { MaskEyeIcon(tint = p.sky, modifier = Modifier.size(Spacing.xl)) }
            )
        )

        val categoryOrder = listOf(
            "Quick & Funny",
            "Bluff & Deduction",
            "Movie & Performance",
            "Creativity & Challenges",
            "Classic Party Favorites"
        )
        var cardIdx = 0
        categoryOrder.forEach { catName ->
            val groupItems = entries.filter { it.category == catName }
            SectionLabel(catName.uppercase())
            groupItems.forEach { item ->
                val globalIndex = cardIdx++
                val isPreviewOpen = expandedPreviewId == item.id
                androidx.compose.runtime.key(item.id) {
                    StaggeredEntry(index = globalIndex, animationsOn = animationsOn) {
                        ExpressiveHeroCard(
                            cornerIndex = globalIndex,
                            containerColor = item.bg,
                            blobColor = item.blob,
                            animationsOn = animationsOn,
                            onClick = { s.navigateTo(item.id) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.gutter),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(SizeTokens.avatarDefault)
                                            .clip(FakeFrameShapes.pill)
                                            .background(Color(0xFF140D24).copy(alpha = 0.88f))
                                    ) {
                                        item.icon()
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Surface(
                                            shape = FakeFrameShapes.pill,
                                            color = item.fg.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .clip(FakeFrameShapes.pill)
                                                .clickable {
                                                    feedback?.trigger(HapticEvent.TAP)
                                                    expandedPreviewId = if (isPreviewOpen) null else item.id
                                                }
                                        ) {
                                            Text(
                                                text = "${item.pill} · Preview",
                                                color = item.fg,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 3.dp)
                                            )
                                        }
                                        Text(item.title, style = MaterialTheme.typography.headlineSmall, color = item.fg)
                                        Text(item.pitch, style = MaterialTheme.typography.bodySmall, color = item.fg.copy(alpha = 0.88f))
                                    }
                                    Surface(
                                        shape = FakeFrameShapes.pill,
                                        color = item.fg.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .size(SizeTokens.iconControl)
                                            .clip(FakeFrameShapes.pill)
                                            .clickable {
                                                feedback?.trigger(HapticEvent.TAP)
                                                onShowHelp(item.id)
                                            }
                                            .semantics { contentDescription = "How to play ${item.title}" }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            HelpQuestionIcon(tint = item.fg, modifier = Modifier.size(Spacing.gutter))
                                        }
                                    }
                                }
                                AnimatedVisibility(
                                    visible = isPreviewOpen,
                                    enter = if (animationsOn) (fadeIn(tween(180)) + expandVertically(tween(200))) else fadeIn(tween(0)),
                                    exit = if (animationsOn) (fadeOut(tween(120)) + shrinkVertically(tween(160))) else fadeOut(tween(0))
                                ) {
                                    Surface(
                                        shape = FakeFrameShapes.medium,
                                        color = item.fg.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = item.previewTip,
                                            color = item.fg,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(Spacing.md)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------- 1. Movie Charades ("charades") ----------------------------

@Composable
fun MovieCharadesScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.charadesSession
    val rng = remember { SecureRandom().asKotlinRandom() }

    LaunchedEffect(session.languageFilter, session.decadeFilter, session.difficultyFilter, s.cached.size, s.bundledDbReady) {
        s.refreshArcadeDeck(
            deckType = ForeheadDeckType.MOVIES,
            languageFilter = session.languageFilter,
            decadeFilter = session.decadeFilter,
            forCharades = true
        )
    }

    KeepScreenOnEffect(session.phase == CharadesPhase.PLAYING && session.timer.isRunning)

    if (session.phase == CharadesPhase.PLAYING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
            }
        }
    }

    val actorLabel = if (session.useTeams) {
        session.activeTeamName()
    } else {
        s.playerSlots.getOrElse(session.activeTurnIndex % s.playerSlots.size.coerceAtLeast(1)) {
            PlayerSlot(1, "Player 1")
        }.name
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == CharadesPhase.PLAYING) {
        ScreenHeader(
            title = "Movie Charades",
            backDescription = "Back",
            isClose = session.phase == CharadesPhase.PLAYING || session.phase == CharadesPhase.HANDOFF,
            onBack = {
                if (session.phase == CharadesPhase.PLAYING || session.phase == CharadesPhase.HANDOFF) {
                    onRequestLeave()
                } else {
                    s.navigateTo("party_hub")
                }
            },
            trailing = {
                ModeHeaderActions(
                    onShowHelp = onShowHelp,
                    onHome = { if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home") }
                )
            }
        )

        when (session.phase) {
            CharadesPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.coral) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.accentText)
                        Text(
                            "One player acts out a secret movie silently while their team guesses before the timer ends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }

                ExpressiveSwitchRow(
                    title = "Play in teams",
                    subtitle = if (session.useTeams) "Alternating Team A & Team B" else "Rotate through saved players",
                    checked = session.useTeams,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.useTeams = it
                        s.savePartyPref { putBoolean("charades_teams", it) }
                    }
                )

                ExpressiveSwitchRow(
                    title = "3-Round Escalation",
                    subtitle = "Round 1 Describe -> Round 2 Mime -> Round 3 One Word (same titles)",
                    checked = session.fishbowlMode,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.fishbowlMode = it
                        s.savePartyPref { putBoolean("charades_escalation", it) }
                    }
                )

                SectionLabel("MOVIE DIFFICULTY")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("popular" to "Popular Hits", "all" to "Full Library").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.difficultyFilter == id,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                session.difficultyFilter = id
                                s.savePartyPref { putString("charades_diff", id) }
                            }
                        )
                    }
                }

                Surface(shape = FakeFrameShapes.card, color = p.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionLabel("NEXT TURN")
                            Text(
                                text = actorLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ExpressiveSecondaryButton(
                            label = "Switch actor",
                            animationsOn = animationsOn,
                            onClick = { session.advanceNextActor(s.playerSlots.size) }
                        )
                    }
                }

                SectionLabel("ROUND TIMER")
                ArcadeDurationChips(listOf(45, 60, 90), session.durationSeconds, animationsOn) {
                    session.durationSeconds = it
                    s.savePartyPref { putInt("charades_dur", it) }
                }

                MovieFilterSelectors(
                    language = session.languageFilter,
                    decade = session.decadeFilter,
                    animationsOn = animationsOn,
                    onLanguageSelected = {
                        session.languageFilter = it
                        s.savePartyPref { putString("charades_lang", it) }
                    },
                    onDecadeSelected = {
                        session.decadeFilter = it
                        s.savePartyPref { putInt("charades_decade", it) }
                    }
                )

                Text(
                    text = if (s.arcadeDeckLoading) "Loading movie pool..." else "${s.arcadeDeckItems.size} movies ready offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (s.arcadeDeckItems.isNotEmpty()) p.accentText else p.dangerText
                )
                if (!s.arcadeDeckLoading && s.arcadeDeckItems.isEmpty()) {
                    Text(
                        text = s.arcadeDeckMessage.ifBlank { "No movies match these filters. Try 'Any year' or 'All languages'." },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }

                ExpressivePrimaryButton(
                    label = "Start charades turn",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = !s.arcadeDeckLoading && s.arcadeDeckItems.isNotEmpty() && s.hasValidPlayers(2),
                    animationsOn = animationsOn,
                    onClick = { session.prepareTurn(s.charadesDeck, rng) }
                )
            }

            CharadesPhase.HANDOFF -> {
                HandoffPrivacyCard(
                    badgeLabel = "SECRET ACTOR",
                    recipientName = actorLabel,
                    subtitle = "Hide the screen from teammates before revealing the movie title.",
                    ctaLabel = "Reveal movie title",
                    accentColor = p.coral,
                    onAccentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onReveal = { session.revealPrompt() }
                )
            }

            CharadesPhase.PLAYING -> {
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                        Text(
                            "$actorLabel · ${session.roundScore} pts",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                    ActionFeedbackBanner(session.lastActionFeedback, animationsOn)
                }

                ExpressiveHeroCard(
                    cornerIndex = 1,
                    containerColor = p.surfaceHighest,
                    blobColor = p.coral,
                    animationsOn = animationsOn,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .elasticSwipeGesture(
                        enabled = true,
                        animationsOn = animationsOn,
                        onSwipeRight = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markCorrect(s.charadesDeck, rng)
                        },
                        onSwipeLeft = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.markSkip(s.charadesDeck, rng)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SectionLabel(session.fishbowlStageLabel(), color = p.accentText)
                        Text(
                            text = session.currentPrompt.orEmpty(),
                            style = MaterialTheme.typography.displaySmall,
                            color = p.text,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Skip",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.markSkip(s.charadesDeck, rng)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Correct (+1)",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markCorrect(s.charadesDeck, rng)
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                            s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
                        }
                    },
                    shape = FakeFrameShapes.pill,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonSecondaryHeight)
                ) {
                    Text("End round", color = p.text)
                }
            }

            CharadesPhase.SUMMARY -> {
                if (session.roundScore > 0) ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.mint) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("$actorLabel SUMMARY", color = p.accentText)
                        Text(
                            "${session.correctTitles.size} correct · ${session.skippedTitles.size} skipped",
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                        if (session.useTeams) {
                            Text(
                                "Team A: ${session.teamScores["Team A"] ?: 0} pts · Team B: ${session.teamScores["Team B"] ?: 0} pts",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = p.successText
                            )
                        }
                        if (session.outcomes.isNotEmpty()) {
                            session.outcomes.forEach { item ->
                                Text(
                                    text = "${if (item.guessedCorrectly) "[+1]" else "[Skip]"} ${item.prompt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.guessedCorrectly) p.successText else p.textMuted
                                )
                            }
                        }
                    }
                }

                val nextActorIndex = (session.activeTurnIndex + 1) % (if (session.useTeams) 2 else s.playerSlots.size.coerceAtLeast(1))
                val nextActorLabel = if (session.useTeams) {
                    if (nextActorIndex % 2 == 0) "Team A" else "Team B"
                } else {
                    s.playerSlots.getOrElse(nextActorIndex) { PlayerSlot(1, "Player 1") }.name
                }

                if (session.fishbowlMode && session.fishbowlRound < 3) {
                    ExpressivePrimaryButton(
                        label = if (session.fishbowlRound == 1) "Next stage · Round 2 (Mime)" else "Next stage · Round 3 (1 Word)",
                        containerColor = p.lemon,
                        contentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = {
                            session.advanceFishbowlRound()
                            session.prepareTurn(s.charadesDeck, rng)
                        }
                    )
                }

                ExpressivePrimaryButton(
                    label = "Switch to $nextActorLabel · Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        if (session.fishbowlMode && session.fishbowlRound >= 3) {
                            session.advanceFishbowlRound()
                        }
                        session.advanceNextActor(s.playerSlots.size)
                        session.prepareTurn(s.charadesDeck, rng)
                    }
                )
                ExpressiveSecondaryButton(
                    label = "Change setup",
                    animationsOn = animationsOn,
                    onClick = { session.resetToSetup() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------- 2. Forehead Guess ("forehead") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForeheadGuessScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.foreheadSession
    val rng = remember { SecureRandom().asKotlinRandom() }

    LaunchedEffect(session.deckType, session.languageFilter, session.decadeFilter, s.cached.size, s.bundledDbReady) {
        s.refreshArcadeDeck(
            deckType = session.deckType,
            languageFilter = session.languageFilter,
            decadeFilter = session.decadeFilter,
            forCharades = false
        )
    }

    KeepScreenOnEffect(session.phase == ForeheadPhase.PLAYING && session.timer.isRunning)

    if (session.phase == ForeheadPhase.PLAYING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
            }
        }
    }

    val guesser = s.playerSlots.getOrElse(session.activePlayerIndex % s.playerSlots.size.coerceAtLeast(1)) {
        PlayerSlot(1, "Player 1")
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == ForeheadPhase.PLAYING) {
        ScreenHeader(
            title = "Forehead Guess",
            backDescription = "Back",
            isClose = session.phase == ForeheadPhase.PLAYING || session.phase == ForeheadPhase.HOLD_READY,
            onBack = {
                if (session.phase == ForeheadPhase.PLAYING || session.phase == ForeheadPhase.HOLD_READY) {
                    onRequestLeave()
                } else {
                    s.navigateTo("party_hub")
                }
            },
            trailing = {
                ModeHeaderActions(
                    onShowHelp = onShowHelp,
                    onHome = { if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home") }
                )
            }
        )

        when (session.phase) {
            ForeheadPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.mint) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.successText)
                        Text(
                            "Hold the phone up facing away from you so everyone else can see the big prompt and shout clues.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }

                SectionLabel("DECK (MOVIES DEFAULT)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ForeheadDeckType.entries.forEach { dtype ->
                        ExpressiveChip(
                            label = dtype.label,
                            selected = session.deckType == dtype,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { session.deckType = dtype }
                        )
                    }
                }

                Surface(shape = FakeFrameShapes.card, color = p.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionLabel("GUESSING PLAYER")
                            Text(
                                text = guesser.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ExpressiveSecondaryButton(
                            label = "Next player",
                            animationsOn = animationsOn,
                            onClick = { session.advanceNextGuesser(s.playerSlots.size) }
                        )
                    }
                }

                SectionLabel("ROUND TIMER")
                ArcadeDurationChips(listOf(45, 60, 90), session.durationSeconds, animationsOn) {
                    session.durationSeconds = it
                }

                ExpressiveSwitchRow(
                    title = "Tilt gestures (optional)",
                    subtitle = "Tilt down = Correct, tilt up = Skip · manual buttons remain active",
                    checked = session.tiltControlsEnabled,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.tiltControlsEnabled = it }
                )

                MovieFilterSelectors(
                    language = session.languageFilter,
                    decade = session.decadeFilter,
                    animationsOn = animationsOn,
                    onLanguageSelected = { session.languageFilter = it },
                    onDecadeSelected = { session.decadeFilter = it }
                )

                Text(
                    text = if (s.arcadeDeckLoading) "Checking ${session.deckType.label.lowercase()} deck..." else "${s.arcadeDeckItems.size} ${session.deckType.label.lowercase()} prompts ready.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (s.arcadeDeckItems.isNotEmpty()) p.accentText else p.dangerText
                )
                if (!s.arcadeDeckLoading && s.arcadeDeckItems.isEmpty()) {
                    Text(
                        text = s.arcadeDeckMessage.ifBlank { "No prompts match this deck and filter. Switch back to Movies or clear filters." },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }

                ExpressivePrimaryButton(
                    label = "Start Forehead Guess",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = !s.arcadeDeckLoading && s.arcadeDeckItems.isNotEmpty() && s.hasValidPlayers(2),
                    animationsOn = animationsOn,
                    onClick = { session.startPromptPool(s.foreheadDeck, rng) }
                )
            }

            ForeheadPhase.HOLD_READY -> {
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.sky) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Surface(shape = FakeFrameShapes.pill, color = p.sky) {
                            Text(
                                "${guesser.name} HOLDS PHONE",
                                color = p.onSky,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                            )
                        }
                        Text(
                            "Hold phone on your forehead facing the group.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                        Text(
                            "Keep the screen turned toward your friends so you cannot read it, then let someone tap Start.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted
                        )
                    }
                }

                ExpressivePrimaryButton(
                    label = "Ready, start timer",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = { session.beginTimer() }
                )
            }

            ForeheadPhase.PLAYING -> {
                val context = LocalContext.current
                val runningTimer = session.timer.isRunning
                DisposableEffect(session.phase, session.tiltControlsEnabled, runningTimer) {
                    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                    val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                    if (!session.tiltControlsEnabled || !runningTimer || sensor == null) {
                        onDispose { }
                    } else {
                        var awaitingNeutral = false
                        var lastTriggerAt = 0L
                        val listener = object : SensorEventListener {
                            override fun onSensorChanged(ev: SensorEvent) {
                                val z = ev.values.getOrNull(2) ?: return
                                if (awaitingNeutral) {
                                    if (z in -3.0f..3.0f) awaitingNeutral = false
                                    return
                                }
                                val now = android.os.SystemClock.uptimeMillis()
                                if (now - lastTriggerAt < 850L) return
                                when {
                                    z > 6.2f -> {
                                        awaitingNeutral = true
                                        lastTriggerAt = now
                                        feedback?.trigger(HapticEvent.TILT_CORRECT)
                                        session.markCorrect(s.foreheadDeck, rng)
                                    }
                                    z < -6.2f -> {
                                        awaitingNeutral = true
                                        lastTriggerAt = now
                                        feedback?.trigger(HapticEvent.TILT_SKIP)
                                        session.markSkip(s.foreheadDeck, rng)
                                    }
                                }
                            }
                            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                        }
                        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                        onDispose { sm.unregisterListener(listener) }
                    }
                }

                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                        Text(
                            "${session.deckType.label} · ${session.correctCount} guessed",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = p.text,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                    ActionFeedbackBanner(session.lastActionFeedback, animationsOn)
                }

                ExpressiveHeroCard(
                    cornerIndex = 0,
                    containerColor = p.mint,
                    blobColor = p.sky,
                    animationsOn = animationsOn,
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .elasticSwipeGesture(
                        enabled = true,
                        animationsOn = animationsOn,
                        onSwipeRight = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markCorrect(s.foreheadDeck, rng)
                        },
                        onSwipeLeft = {
                            feedback?.trigger(HapticEvent.SWIPE_STEP)
                            session.markSkip(s.foreheadDeck, rng)
                        }
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp)
                            .padding(horizontal = Spacing.gutter, vertical = Spacing.xl)
                    ) {
                        Text(
                            text = session.currentPrompt.orEmpty(),
                            color = p.onMint,
                            fontFamily = BricolageFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 38.sp,
                            lineHeight = 44.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Skip",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.markSkip(s.foreheadDeck, rng)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Correct (+1)",
                        containerColor = p.lemon,
                        contentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markCorrect(s.foreheadDeck, rng)
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                }

                OutlinedButton(
                    onClick = {
                        session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                            s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
                        }
                    },
                    shape = FakeFrameShapes.pill,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonSecondaryHeight)
                ) {
                    Text("End round", color = p.text)
                }
            }

            ForeheadPhase.SUMMARY -> {
                if (session.correctCount > 0) ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("${guesser.name} RESULT", color = p.successText)
                        Text(
                            "${session.correctCount} guessed · ${session.skipCount} skipped",
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                        session.outcomes.forEach { outcome ->
                            Text(
                                text = "${if (outcome.guessedCorrectly) "[+1]" else "[Skip]"} ${outcome.prompt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (outcome.guessedCorrectly) p.successText else p.textMuted
                            )
                        }
                    }
                }

                ExpressivePrimaryButton(
                    label = "Next player & play again",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        session.advanceNextGuesser(s.playerSlots.size)
                        session.startPromptPool(s.foreheadDeck, rng)
                    }
                )
                ExpressiveSecondaryButton(
                    label = "Change setup",
                    animationsOn = animationsOn,
                    onClick = { session.resetToSetup() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------- 3. Forbidden Words ("forbidden") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ForbiddenWordsScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.forbiddenSession
    val rng = remember { SecureRandom().asKotlinRandom() }

    KeepScreenOnEffect(session.phase == ForbiddenPhase.PLAYING && session.timer.isRunning)

    if (session.phase == ForbiddenPhase.PLAYING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
            }
        }
    }

    val turnLabel = if (session.useTeams) {
        session.activeTeamName()
    } else {
        s.playerSlots.getOrElse(session.activeTurnIndex % s.playerSlots.size.coerceAtLeast(1)) {
            PlayerSlot(1, "Player 1")
        }.name
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == ForbiddenPhase.PLAYING) {
        ScreenHeader(
            title = "Forbidden Words",
            backDescription = "Back",
            isClose = session.phase == ForbiddenPhase.PLAYING || session.phase == ForbiddenPhase.HANDOFF,
            onBack = {
                if (session.phase == ForbiddenPhase.PLAYING || session.phase == ForbiddenPhase.HANDOFF) {
                    onRequestLeave()
                } else {
                    s.navigateTo("party_hub")
                }
            },
            trailing = {
                ModeHeaderActions(
                    onShowHelp = onShowHelp,
                    onHome = { if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home") }
                )
            }
        )

        when (session.phase) {
            ForbiddenPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHigh, blobColor = p.lemon) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY & SCORING", color = p.accentText)
                        Text(
                            "Describe the target word to your team without speaking any of its forbidden words. Correct = +1 pt · Skip = 0 pts · Forbidden word used = 0 pts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }

                ExpressiveSwitchRow(
                    title = "Play in teams",
                    subtitle = if (session.useTeams) "Alternating Team A & Team B" else "Rotate through saved players",
                    checked = session.useTeams,
                    animationsOn = animationsOn,
                    onCheckedChange = {
                        session.useTeams = it
                        s.savePartyPref { putBoolean("forbidden_teams", it) }
                    }
                )

                SectionLabel("DECK THEME")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "All Cards", "cinema" to "Movies Deck", "general" to "Everyday Mix").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.deckFilter == id,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                session.deckFilter = id
                                s.savePartyPref { putString("forbidden_deck", id) }
                            }
                        )
                    }
                }

                SectionLabel("DIFFICULTY")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    listOf("all" to "All", "easy" to "Easy", "medium" to "Medium", "hard" to "Hard").forEach { (id, lbl) ->
                        ExpressiveChip(
                            label = lbl,
                            selected = session.difficultyFilter == id,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                session.difficultyFilter = id
                                s.savePartyPref { putString("forbidden_diff", id) }
                            }
                        )
                    }
                }

                SectionLabel("ROUND TIMER")
                ArcadeDurationChips(listOf(45, 60, 90), session.durationSeconds, animationsOn) {
                    session.durationSeconds = it
                    s.savePartyPref { putInt("forbidden_dur", it) }
                }

                val filteredDeck = s.forbiddenDeckFor(session.deckFilter, session.difficultyFilter)
                Surface(shape = FakeFrameShapes.card, color = p.surface) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            "${filteredDeck.totalCount()} curated cards offline (general & verified cinema)",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.accentText
                        )
                        Text(
                            FORBIDDEN_CUSTOM_FORMAT_NOTE,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }

                ExpressivePrimaryButton(
                    label = "Start Forbidden Words",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = filteredDeck.totalCount() > 0 && s.hasValidPlayers(2),
                    animationsOn = animationsOn,
                    onClick = { session.prepareTurn(filteredDeck, rng) }
                )
            }

            ForbiddenPhase.HANDOFF -> {
                HandoffPrivacyCard(
                    badgeLabel = "DESCRIBER ONLY",
                    recipientName = turnLabel,
                    subtitle = "Make sure your team cannot peek at the target word or forbidden terms.",
                    ctaLabel = "Reveal card & start",
                    accentColor = p.lemon,
                    onAccentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onReveal = { session.revealAndStart() }
                )
            }

            ForbiddenPhase.PLAYING -> {
                val card = session.currentCard ?: return@PinnedScreenScaffold
                val activeForbiddenDeck = s.forbiddenDeckFor(session.deckFilter, session.difficultyFilter)
                val targetPulse = remember { Animatable(1f) }
                LaunchedEffect(session.correctCards.size, session.violationCards.size) {
                    if (animationsOn && (session.correctCards.isNotEmpty() || session.violationCards.isNotEmpty())) {
                        targetPulse.snapTo(1.07f)
                        targetPulse.animateTo(1f, tween(200))
                    }
                }
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                        Text(
                            "$turnLabel · ${session.score} pts",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                    ActionFeedbackBanner(session.lastActionFeedback, animationsOn)
                }

                AnimatedContent(
                    targetState = card,
                    modifier = Modifier.weight(1f, fill = true),
                    transitionSpec = {
                        if (animationsOn) (fadeIn(tween(200)) + scaleIn(tween(200), 0.96f)) togetherWith fadeOut(tween(130))
                        else fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    },
                    label = "forbiddenCardAnim"
                ) { activeCard ->
                    ExpressiveHeroCard(
                        cornerIndex = 0,
                        containerColor = p.surfaceHighest,
                        blobColor = p.lemon,
                        animationsOn = animationsOn,
                        modifier = Modifier.graphicsLayer {
                            scaleX = targetPulse.value
                            scaleY = targetPulse.value
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                                    Text(
                                        activeCard.category.uppercase(),
                                        color = p.onLemon,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                    )
                                }
                                BanSlashIcon(tint = p.dangerText, modifier = Modifier.size(22.dp))
                            }

                            Text(
                                text = activeCard.target,
                                style = MaterialTheme.typography.displaySmall,
                                color = p.text
                            )

                            SectionLabel("DO NOT SAY", color = p.dangerText)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                activeCard.forbidden.forEachIndexed { idx, taboo ->
                                    StaggeredEntry(index = idx, animationsOn = animationsOn) {
                                        Surface(
                                            shape = FakeFrameShapes.pill,
                                            color = p.surface,
                                            border = BorderStroke(
                                                width = if (session.lastActionFeedback == "violation") 2.dp else 1.dp,
                                                color = if (session.lastActionFeedback == "violation") p.dangerText else p.dangerText.copy(alpha = 0.7f)
                                            )
                                        ) {
                                            Text(
                                                text = taboo,
                                                color = p.text,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Skip (0)",
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.markSkip(activeForbiddenDeck, rng)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Correct (+1)",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markCorrect(activeForbiddenDeck, rng)
                        },
                        modifier = Modifier.weight(1.3f)
                    )
                }

                ExpressiveSecondaryButton(
                    label = "Forbidden word used (0)",
                    containerColor = p.pink,
                    contentColor = p.onPink,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.ERROR)
                        session.markViolation(activeForbiddenDeck, rng)
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        session.finishRound(s.playerSlots.size) { playerIdx, pts ->
                            s.playerSlots.getOrNull(playerIdx)?.let { s.awardPoints(listOf(it.id), pts) }
                        }
                    },
                    shape = FakeFrameShapes.pill,
                    border = BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = SizeTokens.buttonSecondaryHeight)
                ) {
                    Text("End round", color = p.text)
                }
            }

            ForbiddenPhase.SUMMARY -> {
                if (session.score > 0) ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.lemon) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("$turnLabel SUMMARY", color = p.accentText)
                        Text(
                            "${session.correctCards.size} correct · ${session.skippedCards.size} skipped · ${session.violationCards.size} violations",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text
                        )
                        if (session.useTeams) {
                            Text(
                                "Team A: ${session.teamScores["Team A"] ?: 0} pts · Team B: ${session.teamScores["Team B"] ?: 0} pts",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = p.successText
                            )
                        }
                        session.outcomes.forEach { outcome ->
                            val tag = when {
                                outcome.violation -> "[Forbidden]"
                                outcome.guessedCorrectly -> "[+1]"
                                else -> "[Skip]"
                            }
                            Text(
                                text = "$tag ${outcome.prompt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    outcome.violation -> p.dangerText
                                    outcome.guessedCorrectly -> p.successText
                                    else -> p.textMuted
                                }
                            )
                        }
                    }
                }

                val nextIdx = (session.activeTurnIndex + 1) % (if (session.useTeams) 2 else s.playerSlots.size.coerceAtLeast(1))
                val nextLabel = if (session.useTeams) {
                    if (nextIdx % 2 == 0) "Team A" else "Team B"
                } else {
                    s.playerSlots.getOrElse(nextIdx) { PlayerSlot(1, "Player 1") }.name
                }
                ExpressivePrimaryButton(
                    label = "Switch to $nextLabel · Play again",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = {
                        session.advanceNextTurn(s.playerSlots.size)
                        session.prepareTurn(s.forbiddenDeck, rng)
                    }
                )
                ExpressiveSecondaryButton(
                    label = "Change setup",
                    animationsOn = animationsOn,
                    onClick = { session.resetToSetup() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------- 4. Most Likely To ("likely") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MostLikelyToScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val context = LocalContext.current
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.mostLikelySession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val palette = remember(p) { playerColorPalette(p) }

    val appContext = remember(context) { context.applicationContext }

    var customPrompts by remember { mutableStateOf<List<String>>(emptyList()) }
    var compatibleSpotlightPrompts by remember { mutableStateOf<List<String>>(emptyList()) }
    var customDirty by remember { mutableStateOf(false) }

    LaunchedEffect(appContext) {
        val (loadedCustom, loadedSpotlight) = withContext(Dispatchers.IO) {
            val customPrefs = appContext.getSharedPreferences("most_likely_custom", Context.MODE_PRIVATE)
            val spotlightPrefs = appContext.getSharedPreferences("party_prompts", Context.MODE_PRIVATE)
            val cList = runCatching {
                val arr = JSONArray(customPrefs.getString("items", "[]"))
                (0 until arr.length()).mapNotNull { i ->
                    arr.optString(i).trim().takeIf { it.isNotBlank() }
                }
            }.getOrDefault(emptyList())
            val sList = runCatching {
                val arr = JSONArray(spotlightPrefs.getString("items", "[]"))
                (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { obj ->
                        if (!obj.optBoolean("dare")) {
                            obj.optString("text").trim().takeIf { it.length >= 6 }
                        } else null
                    }
                }
            }.getOrDefault(emptyList())
            cList to sList
        }
        if (!customDirty) {
            customPrompts = loadedCustom
        }
        compatibleSpotlightPrompts = loadedSpotlight
    }

    var promptDraft by remember { mutableStateOf("") }
    var deckNotice by remember { mutableStateOf("") }
    val ioScope = androidx.compose.runtime.rememberCoroutineScope()

    fun saveCustomPrompts(updated: List<String>) {
        customDirty = true
        customPrompts = updated
        ioScope.launch(Dispatchers.IO) {
            val customPrefs = appContext.getSharedPreferences("most_likely_custom", Context.MODE_PRIVATE)
            customPrefs.edit { putString("items", JSONArray(updated).toString()) }
        }
    }

    val activePool = remember(session.customOnly, session.includeCustomPrompts, customPrompts, compatibleSpotlightPrompts) {
        val customMerged = (customPrompts + if (session.includeCustomPrompts) compatibleSpotlightPrompts else emptyList())
            .distinctBy { it.lowercase() }
        if (session.customOnly) {
            customMerged
        } else if (session.includeCustomPrompts) {
            (mostLikelyToStarterDeck + customMerged).distinctBy { it.lowercase() }
        } else {
            mostLikelyToStarterDeck
        }
    }

    LaunchedEffect(activePool) {
        s.mostLikelyDeck.reset(activePool)
        if (activePool.isNotEmpty() && activePool.none { it.equals(session.currentPrompt, ignoreCase = true) }) {
            session.preparePrompt(s.mostLikelyDeck, rng)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        ioScope.launch {
            runCatching {
                val text = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        readPartyTextSafely(stream)
                    } ?: throw java.io.IOException("Could not open selected file.")
                }
                val added = parseCompatibleCustomLikelyPrompts(text, customPrompts)
                if (added.isNotEmpty()) {
                    saveCustomPrompts(customPrompts + added)
                    deckNotice = "Imported ${added.size} custom prompt(s)."
                    feedback?.trigger(HapticEvent.CONFIRM)
                } else {
                    deckNotice = "No new compatible prompts found (Dare lines are skipped)."
                    feedback?.trigger(HapticEvent.ERROR)
                }
            }.onFailure { err ->
                deckNotice = err.message ?: "Unable to read prompt file."
                feedback?.trigger(HapticEvent.ERROR)
            }
        }
    }

    fun submitCustomPrompt() {
        val added = parseCompatibleCustomLikelyPrompts(promptDraft, customPrompts)
        if (added.isNotEmpty()) {
            saveCustomPrompts(customPrompts + added)
            promptDraft = ""
            deckNotice = "Added '${added.first()}'"
            feedback?.trigger(HapticEvent.CONFIRM)
        } else {
            deckNotice = "Enter at least 6 characters (not a duplicate)."
            feedback?.trigger(HapticEvent.ERROR)
        }
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Most Likely To",
            backDescription = "Back",
            isClose = session.phase == MostLikelyPhase.VOTE_HANDOFF,
            onBack = {
                if (session.phase == MostLikelyPhase.VOTE_HANDOFF) {
                    onRequestLeave()
                } else {
                    s.navigateTo("party_hub")
                }
            },
            trailing = {
                ModeHeaderActions(
                    onShowHelp = onShowHelp,
                    onHome = { if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home") }
                )
            }
        )

        when (session.phase) {
            MostLikelyPhase.PROMPT_PREVIEW -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.sky, blobColor = p.mint) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("PROMPT PREVIEW", color = p.onSky)
                        Text(
                            text = if (activePool.isEmpty()) "No prompts selected yet." else session.currentPrompt,
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.onSky
                        )
                        Text(
                            text = "Everyone privately votes for who fits best. Ties stay friendly!",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onSky.copy(alpha = 0.88f)
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Skip prompt",
                        enabled = activePool.isNotEmpty(),
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            session.preparePrompt(s.mostLikelyDeck, rng)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Start secret voting",
                        containerColor = p.lemon,
                        contentColor = p.onLemon,
                        enabled = activePool.isNotEmpty() && s.hasValidPlayers(2),
                        animationsOn = animationsOn,
                        onClick = { session.startVoting() },
                        modifier = Modifier.weight(1.3f)
                    )
                }

                if (activePool.isEmpty()) {
                    Text(
                        "No custom prompts available. Add one below or turn off Custom only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.dangerText
                    )
                }

                ExpressiveSwitchRow(
                    title = "Optional scoring (+1 pt)",
                    subtitle = if (session.keepScore) "Adds +1 pt to winner(s) scoreboard" else "Casual conversation mode (no points)",
                    checked = session.keepScore,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.keepScore = it }
                )

                ExpressiveSwitchRow(
                    title = "Custom prompts only",
                    subtitle = "Starter deck (${mostLikelyToStarterDeck.size}) + custom (${customPrompts.size}) when off",
                    checked = session.customOnly,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.customOnly = it }
                )

                Surface(shape = FakeFrameShapes.card, color = p.surface) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(
                            "Custom prompts saved: ${customPrompts.size}" +
                                if (compatibleSpotlightPrompts.isNotEmpty()) " (+${compatibleSpotlightPrompts.size} Truth prompts compatible)" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = p.text
                        )
                        var draftFocused by remember { mutableStateOf(false) }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                            TextField(
                                value = promptDraft,
                                onValueChange = { promptDraft = it },
                                singleLine = true,
                                placeholder = { Text("Add a 'Who is most likely to...' prompt", color = p.textMuted) },
                                shape = FakeFrameShapes.medium,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitCustomPrompt() }),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = p.text,
                                    unfocusedTextColor = p.text,
                                    focusedContainerColor = p.surfaceHigh,
                                    unfocusedContainerColor = p.surfaceHigh,
                                    cursorColor = p.coral,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { draftFocused = it.isFocused }
                                    .then(if (draftFocused) Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium) else Modifier)
                            )
                            ExpressiveSecondaryButton(
                                label = "Add prompt",
                                animationsOn = animationsOn,
                                onClick = { submitCustomPrompt() }
                            )
                        }
                        ExpressiveSecondaryButton(
                            label = "Import .txt prompts",
                            animationsOn = animationsOn,
                            onClick = { importLauncher.launch(arrayOf("text/plain")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (deckNotice.isNotBlank()) {
                            Text(deckNotice, style = MaterialTheme.typography.bodySmall, color = p.accentText)
                        }
                    }
                }
            }

            MostLikelyPhase.VOTE_HANDOFF -> {
                val voter = s.playerSlots.getOrNull(session.voterIndex) ?: return@PinnedScreenScaffold
                LinearProgressIndicator(
                    progress = { (session.voterIndex + 1).toFloat() / s.playerSlots.size.coerceAtLeast(1) },
                    color = p.sky,
                    trackColor = p.surfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Spacing.sm - 2.dp)
                        .clip(FakeFrameShapes.pill)
                )
                Text(
                    "Vote ${session.voterIndex + 1} of ${s.playerSlots.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = p.textMuted
                )
                if (!session.revealChoices) {
                    HandoffPrivacyCard(
                        badgeLabel = "PRIVATE BALLOT",
                        recipientName = voter.name,
                        subtitle = "Pass phone privately before tapping to reveal the voting choices.",
                        ctaLabel = "Reveal voting choices",
                        accentColor = p.sky,
                        onAccentColor = p.onSky,
                        animationsOn = animationsOn,
                        onReveal = { session.revealBallot() }
                    )
                } else {
                    Text(session.currentPrompt, style = MaterialTheme.typography.titleMedium, color = p.text)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        s.playerSlots.chunked(2).forEach { pair ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                pair.forEach { target ->
                                    val targetIdx = s.playerSlots.indexOfFirst { it.id == target.id }
                                    val spec = palette[target.colorIndex.mod(palette.size)]
                                    val interactionSource = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = {
                                            feedback?.trigger(HapticEvent.SELECT)
                                            session.castVote(targetIdx, s.playerSlots.size) { winners ->
                                                val ids = winners.mapNotNull { w -> s.playerSlots.getOrNull(w)?.id }
                                                s.awardPoints(ids, 1)
                                            }
                                        },
                                        interactionSource = interactionSource,
                                        shape = expressiveCardShape(targetIdx),
                                        color = spec.fill,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 64.dp)
                                            .pressScale(interactionSource, animationsOn)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            PlayerAvatar(player = target, index = targetIdx, size = SizeTokens.avatarSmall)
                                            Text(
                                                text = target.name,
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
            }

            MostLikelyPhase.RESULTS -> {
                val winnerNames = session.winnerIndices.mapNotNull { idx -> s.playerSlots.getOrNull(idx)?.name }
                if (!session.isTie && winnerNames.isNotEmpty()) {
                    ConfettiOverlay(animationsOn = animationsOn)
                }
                ExpressiveHeroCard(
                    cornerIndex = 1,
                    containerColor = p.surfaceHigh,
                    blobColor = if (session.isTie) p.lemon else p.sky
                ) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(session.currentPrompt, style = MaterialTheme.typography.titleMedium, color = p.textMuted)
                        Text(
                            text = when {
                                session.isTie -> "Friendly tie between ${winnerNames.joinToString(" & ")}!"
                                winnerNames.isNotEmpty() -> "${winnerNames.first()} was voted most likely!"
                                else -> "Votes are in!"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                        Text(
                            text = if (session.keepScore) {
                                "+1 scoreboard point awarded to ${winnerNames.joinToString(", ")}."
                            } else {
                                "Casual mode · Conversation starter (no score points changed)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.accentText
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    s.playerSlots.forEachIndexed { idx, slot ->
                        val count = session.voteCounts[idx] ?: 0
                        val spec = palette[slot.colorIndex.mod(palette.size)]
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = if (idx in session.winnerIndices) spec.fill else p.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                PlayerAvatar(player = slot, index = idx, size = SizeTokens.avatarSmall)
                                Text(
                                    slot.name,
                                    color = if (idx in session.winnerIndices) spec.onFill else p.text,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (count == 1) "1 vote" else "$count votes",
                                    color = if (idx in session.winnerIndices) spec.onFill else p.textMuted,
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                    }
                }

                ExpressivePrimaryButton(
                    label = "Next prompt · Play again",
                    containerColor = p.sky,
                    contentColor = p.onSky,
                    animationsOn = animationsOn,
                    onClick = { session.preparePrompt(s.mostLikelyDeck, rng) }
                )
                ExpressiveSecondaryButton(
                    label = "Back to Party Pack",
                    animationsOn = animationsOn,
                    onClick = {
                        session.resetToPreview()
                        s.navigateTo("party_hub")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ---------------------------- 5. Categories Countdown ("categories") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesCountdownScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val session = s.categoriesSession
    val rng = remember { SecureRandom().asKotlinRandom() }
    val palette = remember(p) { playerColorPalette(p) }

    if (session.phase == CategoriesPhase.PLAYING) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            feedback?.trigger(HapticEvent.ERROR)
        }
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase == CategoriesPhase.PLAYING) {
        ScreenHeader(
            title = "Categories Countdown",
            backDescription = "Back",
            isClose = session.phase == CategoriesPhase.PLAYING,
            onBack = {
                if (session.phase == CategoriesPhase.PLAYING) {
                    onRequestLeave()
                } else {
                    s.navigateTo("party_hub")
                }
            },
            trailing = {
                ModeHeaderActions(
                    onShowHelp = onShowHelp,
                    onHome = { if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home") }
                )
            }
        )

        when (session.phase) {
            CategoriesPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.pink) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HOW TO PLAY", color = p.dangerText)
                        Text(
                            "Take turns naming something in the category before time runs out. The group judges spoken answers: host taps Valid answer / Next player or Out.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.text
                        )
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("CHOOSE CATEGORY")
                    ExpressiveTextAction(
                        label = "Random",
                        color = p.accentText,
                        onClick = { session.selectedCategory = categoriesCountdownDeck.random(rng) }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    categoriesCountdownDeck.forEach { cat ->
                        ExpressiveChip(
                            label = cat.title,
                            selected = session.selectedCategory.id == cat.id,
                            selectedColor = p.pink,
                            selectedContentColor = p.onPink,
                            animationsOn = animationsOn,
                            onClick = { session.selectedCategory = cat }
                        )
                    }
                }

                SectionLabel("SECONDS PER TURN")
                ArcadeDurationChips(listOf(10, 15, 20, 30), session.turnSeconds, animationsOn) {
                    session.turnSeconds = it
                }

                ExpressiveSwitchRow(
                    title = "Award +1 pt to last survivor",
                    subtitle = "Winner earns +1 scoreboard point",
                    checked = session.keepScore,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.keepScore = it }
                )

                ExpressivePrimaryButton(
                    label = "Start Categories",
                    containerColor = p.pink,
                    contentColor = p.onPink,
                    enabled = s.hasValidPlayers(2),
                    animationsOn = animationsOn,
                    onClick = {
                        session.startRound(
                            playerCount = s.playerSlots.size,
                            category = session.selectedCategory,
                            turnSec = session.turnSeconds
                        )
                    }
                )
            }

            CategoriesPhase.PLAYING -> {
                val currentIdx = session.currentPlayerIndex
                val activePlayer = s.playerSlots.getOrElse(currentIdx) { PlayerSlot(1, "Player 1") }

                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)

                if (session.timer.isExpired) {
                    Surface(shape = FakeFrameShapes.medium, color = p.pink) {
                        Text(
                            text = "Time's up for ${activePlayer.name}! Tap Out or pass if they beat the buzzer.",
                            color = p.onPink,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md)
                        )
                    }
                }

                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.pink) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Surface(shape = FakeFrameShapes.pill, color = p.pink) {
                            Text(
                                "${session.selectedCategory.group.uppercase()} · ${session.activePlayerIndices.size} of ${s.playerSlots.size} players in",
                                color = p.onPink,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                            )
                        }
                        Text(session.selectedCategory.title, style = MaterialTheme.typography.displaySmall, color = p.text)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            PlayerAvatar(player = activePlayer, index = currentIdx, size = SizeTokens.avatarDefault)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SectionLabel("CURRENT TURN", color = p.accentText)
                                Text(
                                    text = activePlayer.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            "${session.roundAnswersCount} accepted answer(s) this round",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = p.textMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    s.playerSlots.forEachIndexed { idx, slot ->
                        val isIn = idx in session.activePlayerIndices
                        val isCurrent = idx == currentIdx
                        val spec = palette[slot.colorIndex.mod(palette.size)]
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = if (isIn) spec.fill else p.surface,
                            border = if (isCurrent) BorderStroke(2.5.dp, p.lemon) else null
                        ) {
                            Text(
                                text = if (isIn) slot.name else "${slot.name} (Out)",
                                color = if (isIn) spec.onFill else p.textMuted.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                            )
                        }
                    }
                }

                ExpressivePrimaryButton(
                    label = "Valid answer / Next player",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.CONFIRM)
                        session.markValidAnswer()
                    }
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    ExpressiveSecondaryButton(
                        label = "Out",
                        containerColor = p.pink,
                        contentColor = p.onPink,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.BUZZ)
                            session.markCurrentPlayerOut { winnerIdx ->
                                s.playerSlots.getOrNull(winnerIdx)?.let { s.awardPoints(listOf(it.id), 1) }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { session.endRoundEarly() },
                        shape = FakeFrameShapes.pill,
                        border = BorderStroke(1.dp, p.outline),
                        modifier = Modifier.weight(1f).heightIn(min = SizeTokens.buttonSecondaryHeight)
                    ) {
                        Text("End round early", color = p.text)
                    }
                }
            }

            CategoriesPhase.SUMMARY -> {
                val winner = session.winnerIndex?.let { s.playerSlots.getOrNull(it) }
                if (winner != null && !session.endedEarly) {
                    ConfettiOverlay(animationsOn = animationsOn)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    if (winner != null && !session.endedEarly) {
                        val wSpec = palette[winner.colorIndex.mod(palette.size)]
                        WinnerBlobHero(
                            initial = winner.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W",
                            accentColor = wSpec.fill,
                            animationsOn = animationsOn
                        )
                        Text(
                            "${winner.name} wins Categories Countdown!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            "Round ended early",
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                    }
                    Surface(shape = FakeFrameShapes.card, color = p.surface) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("CATEGORY: ${session.selectedCategory.title}", color = p.accentText)
                            Text("${session.roundAnswersCount} accepted answer(s)", style = MaterialTheme.typography.bodyLarge, color = p.text)
                            if (session.keepScore && winner != null && !session.endedEarly) {
                                Text("+1 scoreboard point awarded to ${winner.name}.", style = MaterialTheme.typography.bodySmall, color = p.successText)
                            }
                        }
                    }

                    ExpressivePrimaryButton(
                        label = "Play again",
                        containerColor = p.pink,
                        contentColor = p.onPink,
                        animationsOn = animationsOn,
                        onClick = {
                            session.startRound(
                                playerCount = s.playerSlots.size,
                                category = session.selectedCategory,
                                turnSec = session.turnSeconds
                            )
                        }
                    )
                    ExpressiveSecondaryButton(
                        label = "Pick new category",
                        animationsOn = animationsOn,
                        onClick = { session.resetToSetup() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
