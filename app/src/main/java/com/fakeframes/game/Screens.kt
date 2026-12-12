package com.fakeframes.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.atan2

// ---------------------------- Shared Headers ----------------------------

@Composable
fun ScreenHeader(
    title: String,
    backDescription: String = "Back",
    isClose: Boolean = false,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = p.surface,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable {
                    feedback?.trigger(HapticEvent.TAP)
                    onBack()
                }
                .semantics { contentDescription = backDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isClose) {
                    CloseCrossIcon(tint = p.text, modifier = Modifier.size(22.dp))
                } else {
                    ChevronBackIcon(tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = p.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) trailing()
    }
}

// ---------------------------- Home Screen ----------------------------

@Composable
fun HomeScreen(
    s: GameState,
    animationsOn: Boolean,
    onShowHelp: (String) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Top header: Lemon logo badge + Fake Frame wordmark + Theme quick button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.lemon)
            ) {
                FramePlayLogoIcon(tint = p.onLemon, modifier = Modifier.size(24.dp))
            }
            Text(
                text = "Fake Frame",
                style = MaterialTheme.typography.headlineSmall,
                color = p.text,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = p.surface,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        feedback?.trigger(HapticEvent.TAP)
                        s.navigateTo("settings")
                    }
                    .semantics { contentDescription = "Settings" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SettingsGearIcon(tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "One phone · Pass and play",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )
            Text(
                text = buildAnnotatedString {
                    append("Pick your ")
                    withStyle(SpanStyle(color = p.coral)) { append("chaos") }
                    append(" for tonight")
                },
                style = MaterialTheme.typography.displayLarge,
                color = p.text
            )
        }

        // Card 1: Movie Impostor (Coral hero card matching 01-home.png)
        StaggeredEntry(index = 0, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.coral,
                blobColor = p.softCoral,
                onClick = {
                    s.gameMode = "movie"
                    s.navigateTo("setup")
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF1D0C0B).copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "3 to 20 players",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = p.onCoral.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        feedback?.trigger(HapticEvent.TAP)
                                        onShowHelp("movie")
                                    }
                                    .semantics { contentDescription = "How to play Movie Impostor" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HelpQuestionIcon(tint = p.onCoral, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1D0C0B).copy(alpha = 0.88f))
                        ) {
                            SolidPlayTriangleIcon(tint = p.lemon, modifier = Modifier.size(26.dp))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Movie Impostor",
                            style = MaterialTheme.typography.displaySmall,
                            color = p.onCoral
                        )
                        Text(
                            text = "Private roles, subtle clues, and secret votes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.onCoral.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // Card 2: Word Impostor (Retained offline mode styled in matching Expressive card language)
        StaggeredEntry(index = 1, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 1,
                containerColor = p.mint,
                blobColor = p.sky,
                onClick = {
                    s.gameMode = "word"
                    s.navigateTo("setup")
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF06251A).copy(alpha = 0.90f))
                    ) {
                        WordSparkleIcon(tint = p.mint, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Word Impostor", style = MaterialTheme.typography.headlineSmall, color = p.onMint)
                        Text(
                            "Offline word pack, optional category hints, quick bluffing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onMint.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = p.onMint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                feedback?.trigger(HapticEvent.TAP)
                                onShowHelp("word")
                            }
                            .semantics { contentDescription = "How to play Word Impostor" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HelpQuestionIcon(tint = p.onMint, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Card 3: Spotlight Shuffle / Truth or Dare (Lemon card matching 01-home.png bottom card)
        StaggeredEntry(index = 2, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 2,
                containerColor = p.lemon,
                blobColor = p.softCoral,
                onClick = {
                    s.gameMode = "party"
                    s.navigateTo("setup")
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2B2100).copy(alpha = 0.90f))
                    ) {
                        FlameIcon(tint = p.lemon, modifier = Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Truth or Dare", style = MaterialTheme.typography.headlineSmall, color = p.onLemon)
                        Text(
                            "Spotlight Shuffle · Your custom deck & wheel spin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onLemon.copy(alpha = 0.86f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = p.onLemon.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                feedback?.trigger(HapticEvent.TAP)
                                onShowHelp("party")
                            }
                            .semantics { contentDescription = "How to play Truth or Dare" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HelpQuestionIcon(tint = p.onLemon, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Card 4: Party Pack Hub (5 additional pass-and-play games)
        StaggeredEntry(index = 3, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 3,
                containerColor = p.sky,
                blobColor = p.mint,
                onClick = { s.navigateTo("party_hub") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF06203F).copy(alpha = 0.90f))
                    ) {
                        ArcadeGridIcon(tint = p.sky, modifier = Modifier.size(24.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Party Pack", style = MaterialTheme.typography.headlineSmall, color = p.onSky)
                        Text(
                            "5 more games · Charades, Forehead, Forbidden, Likely & Categories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onSky.copy(alpha = 0.86f)
                        )
                    }
                    Surface(shape = CircleShape, color = Color(0xFF06203F).copy(alpha = 0.86f)) {
                        Text(
                            text = "5 GAMES",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // TONIGHT'S SQUAD avatar row matching 01-home.png
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "TONIGHT'S SQUAD",
                style = MaterialTheme.typography.labelMedium,
                color = p.textMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                s.playerSlots.forEachIndexed { idx, slot ->
                    androidx.compose.runtime.key(slot.id) {
                        PlayerAvatar(
                            player = slot,
                            index = idx,
                            size = 48.dp,
                            modifier = Modifier
                                .clickable {
                                    feedback?.trigger(HapticEvent.TAP)
                                    s.navigateTo("players")
                                }
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            feedback?.trigger(HapticEvent.TAP)
                            s.navigateTo("players")
                        }
                        .semantics { contentDescription = "Manage squad players" }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(
                            color = p.outline,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                    Text("+", style = MaterialTheme.typography.titleLarge, color = p.text)
                }
            }
        }
    }
}

// ---------------------------- Squad Editor & Game Setup ("Set the stage") ----------------------------

@Composable
fun SquadEditorSection(s: GameState, animationsOn: Boolean) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val palette = remember(p) { playerColorPalette(p) }
    val validPlayers = s.hasValidPlayers()

    Text("PLAYERS (${s.playerSlots.size}/20)", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        s.playerSlots.forEachIndexed { i, slot ->
            androidx.compose.runtime.key(slot.id) {
                val spec = palette[slot.colorIndex.mod(palette.size)]
                Surface(
                    shape = CircleShape,
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(avatarShapeForIndex(i))
                                .clickable {
                                    feedback?.trigger(HapticEvent.SELECT)
                                    s.cyclePlayerColor(i)
                                }
                                .semantics {
                                    contentDescription = "Change color for ${slot.name}"
                                }
                        ) {
                            PlayerAvatar(player = slot, index = i, size = 44.dp)
                        }
                        OutlinedTextField(
                            value = slot.name,
                            onValueChange = { s.updatePlayer(i, it) },
                            singleLine = true,
                            placeholder = { Text("Player ${i + 1}") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text,
                                focusedBorderColor = p.lemon,
                                unfocusedBorderColor = p.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = spec.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = p.textMuted
                            )
                            TextButton(
                                onClick = {
                                    feedback?.trigger(HapticEvent.TAP)
                                    s.removePlayerAt(i)
                                },
                                enabled = s.playerSlots.size > 2,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                Text("Remove", color = if (s.playerSlots.size > 2) p.pink else p.textMuted.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
        }
    }

    Text(
        "Tap any avatar badge to cycle player color (${avatarShapeNameForIndex(0)} / ${avatarShapeNameForIndex(1)} shapes alternate automatically).",
        style = MaterialTheme.typography.bodySmall,
        color = p.textMuted
    )

    if (!validPlayers) {
        Text(
            "Player names must be non-empty and unique.",
            color = p.pink,
            style = MaterialTheme.typography.bodySmall
        )
    }

    // Dashed "+ Add player" pill matching 02-game-setup.png
    val dashColor = p.outline
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(CircleShape)
            .clickable(enabled = s.playerSlots.size < 20) {
                feedback?.trigger(HapticEvent.SELECT)
                s.addPlayer()
            }
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawRoundRect(
                color = dashColor.copy(alpha = 0.7f),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            )
        }
        Text(
            text = if (s.playerSlots.size < 20) "+ Add player" else "Maximum 20 players reached",
            style = MaterialTheme.typography.titleSmall,
            color = if (s.playerSlots.size < 20) p.text else p.textMuted
        )
    }
}

@Composable
fun PlayersScreen(s: GameState, animationsOn: Boolean) {
    val p = LocalFakeFramePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Squad roster", style = MaterialTheme.typography.displaySmall, color = p.text)
            Text(
                "Customize 2–20 players (3+ for Impostor modes). Saved locally.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )
        }
        SquadEditorSection(s, animationsOn)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    s: GameState,
    animationsOn: Boolean,
    onShowHelp: (String) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val minRequired = if (s.gameMode == "movie" || s.gameMode == "word") 3 else 2
    val validPlayers = s.hasValidPlayers(minRequired)
    val matchingCount = s.availableMatchCount

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeader(
            title = "Set the stage",
            backDescription = "Back to Home",
            onBack = { s.navigateTo("home") },
            trailing = {
                Surface(
                    shape = CircleShape,
                    color = p.surface,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            feedback?.trigger(HapticEvent.TAP)
                            onShowHelp(s.gameMode)
                        }
                        .semantics { contentDescription = "How to play" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HelpQuestionIcon(tint = p.text, modifier = Modifier.size(22.dp))
                    }
                }
            }
        )

        SquadEditorSection(s, animationsOn)

        if (s.playerSlots.size < minRequired) {
            Text(
                "Add at least $minRequired players to play this mode.",
                color = p.pink,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (s.gameMode == "party") {
            ExpressivePrimaryButton(
                label = "Start Spotlight Shuffle",
                containerColor = p.lemon,
                contentColor = p.onLemon,
                enabled = validPlayers,
                animationsOn = animationsOn,
                onClick = { s.navigateTo("party") }
            )
            return
        }

        StepperRow(
            label = "Impostors",
            value = s.impostorCount,
            min = 1,
            max = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1),
            animationsOn = animationsOn
        ) {
            s.impostorCount = it
        }

        if (s.gameMode == "word") {
            Text("WORD CATEGORY", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                wordCategories.forEach { category ->
                    ExpressiveChip(
                        label = category,
                        selected = s.wordCategory == category,
                        selectedColor = p.lemon,
                        selectedContentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = { s.wordCategory = category }
                    )
                }
            }
            ExpressiveSwitchRow(
                title = "Hint for impostor",
                subtitle = "Give impostors the broad word category",
                checked = s.wordHint,
                animationsOn = animationsOn,
                onCheckedChange = { s.wordHint = it }
            )
            Text(
                "Word pack works completely offline · ${wordDeck.size} curated words.",
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RELEASE ERA", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                Text(
                    "$matchingCount movies match",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (matchingCount > 0) p.lemon else p.pink
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val decadeOptions = listOf(
                    0 to "Any year",
                    -1 to "Classics",
                    1980 to "1980s",
                    1990 to "1990s",
                    2000 to "2000s",
                    2010 to "2010s",
                    2020 to "2020s"
                )
                decadeOptions.forEach { (decade, label) ->
                    ExpressiveChip(
                        label = label,
                        selected = s.releaseDecade == decade,
                        selectedColor = p.lemon,
                        selectedContentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = { s.selectDecade(decade) }
                    )
                }
            }
            if (s.releaseDecade != 0) {
                Text(
                    "Films without a known release year are excluded cleanly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }

            LanguagePicker(
                langs = supportedLanguages,
                selected = s.language,
                countFor = { code -> s.languageCounts[code] ?: s.availableMovies(lang = code).size }
            ) { code -> s.selectLanguage(code) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = p.bg.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "CLUE & ROLE RULES",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.textMuted
                    )
                    Text(
                        "Impostor receives the movie's genre and main actor only.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text
                    )
                    Text(
                        "Crew sees title, release year, cast, director, and genres.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }
            }

            Text(
                if (s.bundledTotalCount > 0) {
                    "$matchingCount playable movie(s) (${s.bundledTotalCount} offline DB + ${s.cached.size} cached + ${demoMovies.size} starter)."
                } else {
                    "$matchingCount playable movie(s) (${s.cached.size} cached + ${demoMovies.size} offline starter)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted
            )

            if (matchingCount == 0) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = p.surfaceHighest,
                    border = BorderStroke(1.dp, p.pink)
                ) {
                    Text(
                        "No playable movies match these filters. Pick 'Any year' / another language, or download more from Wikidata.",
                        color = p.softPink,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        ExpressivePrimaryButton(
            label = if (s.isStartingRound) "Picking movie…" else "Roll the reel",
            containerColor = p.coral,
            contentColor = p.onCoral,
            enabled = validPlayers && !s.isStartingRound && (s.gameMode == "word" || matchingCount > 0),
            animationsOn = animationsOn,
            leadingIcon = { SolidPlayTriangleIcon(tint = p.onCoral, modifier = Modifier.size(18.dp)) },
            onClick = {
                if (s.gameMode == "movie" && matchingCount == 0) {
                    feedback?.trigger(HapticEvent.ERROR)
                } else {
                    s.start()
                }
            }
        )

        if (s.gameMode == "movie") {
            ExpressiveSecondaryButton(
                label = "Wikidata movie library (${s.cached.size} cached)",
                animationsOn = animationsOn,
                onClick = { s.openLibraryFrom("setup") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------------------- Wikidata Movie Library ----------------------------

@Composable
fun LibraryScreen(s: GameState, animationsOn: Boolean) {
    val p = LocalFakeFramePalette.current
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Clear downloaded movies?") },
            text = { Text("Downloaded Wikidata movies will be removed from this device. Offline starter and bundled Malayalam movies remain available.") },
            confirmButton = {
                TextButton(onClick = { s.clearDownloadedMovies(); confirmClear = false }) {
                    Text("Clear cache", color = p.pink)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Cancel", color = p.text)
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenHeader(
            title = "Movie library",
            backDescription = if (s.libraryReturnScreen == "settings") "Back to Settings" else "Back to setup",
            onBack = { s.navigateTo(s.libraryReturnScreen) }
        )

        Surface(
            shape = expressiveCardShape(0),
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (s.bundledTotalCount > 0) {
                        "${s.bundledTotalCount} offline Malayalam DB · ${s.cached.size} synced · ${demoMovies.size} starter"
                    } else {
                        "${s.cached.size} downloaded · ${demoMovies.size} offline starter films"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = p.text
                )
                Text(
                    "${s.availableMatchCount} playable under your current filters. Offline DB and downloaded movies work without any API key.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }
        }

        if (!s.cacheLoaded) {
            Text("Loading cached library…", color = p.textMuted)
        }
        if (s.cacheError) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = p.surfaceHighest,
                border = BorderStroke(1.5.dp, p.pink)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Movie cache could not be read. Existing file preserved; downloads are paused until cleared.",
                        color = p.softPink,
                        style = MaterialTheme.typography.bodySmall
                    )
                    ExpressiveSecondaryButton(
                        label = "Clear unreadable cache",
                        animationsOn = animationsOn,
                        onClick = { confirmClear = true }
                    )
                }
            }
        }

        LanguagePicker(
            langs = supportedLanguages,
            selected = s.language,
            countFor = { code -> s.languageCounts[code] ?: s.availableMovies(lang = code, minClues = 1).size },
            enabled = !s.isSyncing
        ) { s.selectLanguage(it) }

        StepperRow(
            label = "Wikidata search page",
            value = s.libraryPage,
            min = 1,
            max = 500,
            enabled = !s.isSyncing,
            animationsOn = animationsOn
        ) { s.libraryPage = it }

        ExpressivePrimaryButton(
            label = if (s.isSyncing) "Downloading from Wikidata…" else "Sync movies from Wikidata",
            containerColor = p.lemon,
            contentColor = p.onLemon,
            enabled = s.cacheLoaded && !s.cacheError && !s.isSyncing,
            animationsOn = animationsOn,
            onClick = { s.syncMovies() }
        )

        if (s.cached.isNotEmpty()) {
            ExpressiveSecondaryButton(
                label = "Refresh cached movies",
                enabled = s.cacheLoaded && !s.cacheError && !s.isSyncing,
                animationsOn = animationsOn,
                onClick = { s.refreshCachedMovies() },
                modifier = Modifier.fillMaxWidth()
            )
            ExpressiveSecondaryButton(
                label = "Clear downloaded cache",
                enabled = !s.isSyncing,
                animationsOn = animationsOn,
                onClick = { confirmClear = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (s.isSyncing) {
            LinearProgressIndicator(
                color = p.lemon,
                trackColor = p.surfaceHigh,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = p.surfaceHigh
        ) {
            Text(
                "Movie metadata combines non-commercial IMDb datasets verified via Wikidata original spoken language (P364) with optional live Wikidata downloads (CC0 1.0 Public Domain Dedication). Missing fields are shown honestly and films without safe clues are skipped.",
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted,
                modifier = Modifier.padding(14.dp)
            )
        }

        Text("AVAILABLE TITLES PREVIEW", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
        s.previewMovies.forEach { m ->
            androidx.compose.runtime.key(m.id) {
                val eligibleCount = s.eligibleClues(m).size
            val yearLabel = m.year.ifBlank { "Year unknown" }
            val langLabel = supportedLanguages[m.language] ?: "Language unknown"
            val (badgeLabel, badgeBg, badgeInk) = when {
                m.id <= BUNDLED_MOVIE_ID_THRESHOLD -> Triple("Offline DB", p.sky, p.onSky)
                m.id < 0 -> Triple("Starter", p.mint, p.onMint)
                else -> Triple("Wikidata", p.lemon, p.onLemon)
            }
            val metaLine = buildList {
                if (m.directors.isNotEmpty()) add("Dir. ${m.directors.take(2).joinToString(", ")}")
                m.rating?.let { add("IMDb ${"%.1f".format(Locale.US, it)}") }
                m.runtimeMinutes?.let { add("${it}m") }
            }.joinToString(" · ")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = p.surface,
                border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f))
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = m.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = p.text,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = CircleShape, color = badgeBg) {
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        "$yearLabel · $langLabel · $eligibleCount eligible clue(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                    if (metaLine.isNotBlank()) {
                        Text(
                            metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted.copy(alpha = 0.85f)
                        )
                    }
                }
            }
            }
        }
    }
}

// ---------------------------- Reveal, Discussion, Secret Voting ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevealScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val activePlayer = s.playerSlots.getOrNull(s.index) ?: return
    val currentMovie = s.movie ?: return

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeader(
            title = "Player ${s.index + 1} of ${s.playerSlots.size}",
            backDescription = "Leave round",
            isClose = true,
            onBack = onRequestLeave
        )

        LinearProgressIndicator(
            progress = { (s.index + 1).toFloat() / s.playerSlots.size.coerceAtLeast(1) },
            color = p.mint,
            trackColor = p.surfaceHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlayerAvatar(player = activePlayer, index = s.index, size = 54.dp)
            Column {
                Text("Private card", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                Text(activePlayer.name, style = MaterialTheme.typography.headlineMedium, color = p.text)
            }
        }

        val isImpostor = s.index in s.impostors
        val density = LocalDensity.current.density
        androidx.compose.runtime.key(s.index, isImpostor) {
            val flipRotation = remember { Animatable(if (s.reveal) 180f else 0f) }
            val entryProgress = remember { Animatable(if (animationsOn && !s.reveal) 0.94f else 1f) }
            LaunchedEffect(s.index) {
                if (animationsOn && !s.reveal) {
                    entryProgress.animateTo(1f, MotionTokens.bouncySpring())
                }
            }
            LaunchedEffect(s.reveal) {
                if (s.reveal) {
                    if (flipRotation.value < 180f) {
                        feedback?.trigger(HapticEvent.CARD_FLIP)
                        if (animationsOn) {
                            flipRotation.animateTo(
                                targetValue = 180f,
                                animationSpec = tween(
                                    durationMillis = MotionTokens.DURATION_FLIP,
                                    easing = MotionTokens.easeFlip
                                )
                            )
                        } else {
                            flipRotation.snapTo(180f)
                        }
                        feedback?.trigger(if (isImpostor) HapticEvent.BUZZ else HapticEvent.CONFIRM)
                    }
                } else if (flipRotation.value != 0f) {
                    flipRotation.snapTo(0f)
                }
            }

            val showBackFace = flipRotation.value >= 90f
            val lifecycleOwner = LocalLifecycleOwner.current
            var lifecycleStarted by remember(lifecycleOwner) {
                mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
            }
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, _ ->
                    lifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }
            val badgePulse = if (!showBackFace && animationsOn && lifecycleStarted) {
                val inf = rememberInfiniteTransition(label = "revealPromptPulse")
                val v by inf.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
                    label = "revealPromptScale"
                )
                v
            } else {
                1f
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val angle = flipRotation.value
                        val flipped = angle >= 90f
                        rotationY = if (flipped) angle - 180f else angle
                        cameraDistance = 14f * density
                        val lift = sin((angle / 180f) * PI).toFloat()
                        val sc = entryProgress.value * (1f + lift * 0.045f)
                        scaleX = sc
                        scaleY = sc
                    }
            ) {
                if (!showBackFace) {
                    ExpressiveHeroCard(
                        cornerIndex = s.index,
                        containerColor = p.surfaceHigh,
                        blobColor = p.surfaceHighest,
                        animationsOn = animationsOn,
                        onClick = if (!s.reveal) {
                            { s.reveal = true }
                        } else {
                            null
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = p.lemon,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = badgePulse
                                    scaleY = badgePulse
                                }
                            ) {
                                Text(
                                    text = "Pass phone cleanly",
                                    color = p.onLemon,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = "Make sure only ${activePlayer.name} can see this screen.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.text
                            )
                            Text(
                                text = "Tap the card or Reveal below to flip it over. Do not let others peek.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textMuted
                            )
                        }
                    }
                } else {
                    ExpressiveHeroCard(
                        cornerIndex = if (isImpostor) 3 else 0,
                        containerColor = if (isImpostor) p.surfaceHighest else p.surfaceHigh,
                        blobColor = if (isImpostor) p.pink else p.mint
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (isImpostor) {
                                val devilBounce = remember(s.index) { Animatable(if (animationsOn) 0f else 1f) }
                                LaunchedEffect(showBackFace) {
                                    if (showBackFace && animationsOn) {
                                        devilBounce.animateTo(1f, MotionTokens.bouncySpring())
                                    }
                                }
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        val b = devilBounce.value
                                        val sc = 0.82f + 0.18f * b
                                        scaleX = sc
                                        scaleY = sc
                                        rotationZ = (1f - b) * -10f
                                    }
                                ) {
                                    DevilMascotMark(accent = p.pink, ink = p.onPink)
                                }
                                Surface(shape = CircleShape, color = p.pink) {
                                    Text(
                                        text = "IMPOSTOR",
                                        color = p.onPink,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = "You're the impostor!",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = p.text
                                )
                                if (s.hints.isNotEmpty()) {
                                    Text("YOUR CLUES", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        s.hints.forEach { hintText ->
                                            Surface(shape = CircleShape, color = p.surface) {
                                                Text(
                                                    text = hintText,
                                                    color = p.text,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No hint this round. Listen carefully and blend in!",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.lemon
                                    )
                                }
                                Text(
                                    text = "Blend in without giving away that you don't know the secret.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                            } else {
                                Surface(shape = CircleShape, color = p.mint) {
                                    Text(
                                        text = if (s.gameMode == "word") "SECRET WORD" else "SECRET MOVIE",
                                        color = p.onMint,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = currentMovie.title,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = p.text
                                )
                                if (s.gameMode == "movie") {
                                    val actors = currentMovie.clues
                                        .filter { it.startsWith("Actor: ") }
                                        .map { it.removePrefix("Actor: ").trim() }
                                    if (actors.isNotEmpty()) {
                                        Text("STARRING", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            actors.take(3).forEach { actor ->
                                                Surface(shape = CircleShape, color = p.bg.copy(alpha = 0.72f)) {
                                                    Text(
                                                        text = actor,
                                                        color = p.text,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (currentMovie.directors.isNotEmpty()) {
                                        Text("DIRECTOR", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            currentMovie.directors.take(2).forEach { director ->
                                                Surface(shape = CircleShape, color = p.bg.copy(alpha = 0.72f)) {
                                                    Text(
                                                        text = director,
                                                        color = p.text,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (currentMovie.year.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, p.lemon.copy(alpha = 0.65f)),
                                                color = Color.Transparent
                                            ) {
                                                Text(
                                                    text = "Released in ${currentMovie.year}",
                                                    color = p.lemon,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        currentMovie.genres.take(2).forEach { genre ->
                                            Surface(
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, p.outline),
                                                color = Color.Transparent
                                            ) {
                                                Text(
                                                    text = genre,
                                                    color = p.textMuted,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Category: ${currentMovie.language}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.lemon
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!showBackFace) {
                ExpressivePrimaryButton(
                    label = "Reveal my card",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { s.reveal = true }
                )
            } else {
                ExpressivePrimaryButton(
                    label = "Hide & pass",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { s.next() }
                )
            }
        }
    }
}

@Composable
fun DiscussionScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    var timerRunning by remember { mutableStateOf(true) }
    var secondsLeft by remember { mutableIntStateOf(60) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
            if (secondsLeft in 1..5) {
                feedback?.trigger(HapticEvent.TICK)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeader(
            title = "Round ${s.roundsPlayed + 1}",
            backDescription = "Leave round",
            isClose = true,
            onBack = onRequestLeave,
            trailing = {
                val lifecycleOwner = LocalLifecycleOwner.current
                var lifecycleStarted by remember(lifecycleOwner) {
                    mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
                }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, _ ->
                        lifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
                val livePulseAlpha = if (timerRunning && secondsLeft > 0 && animationsOn && lifecycleStarted) {
                    val inf = rememberInfiniteTransition(label = "timerLiveDot")
                    val a by inf.animateFloat(
                        initialValue = 1f,
                        targetValue = 0.25f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "timerLiveDotAlpha"
                    )
                    a
                } else {
                    1f
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            timerRunning = !timerRunning
                            feedback?.trigger(HapticEvent.TAP)
                        }
                        .padding(start = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .graphicsLayer { alpha = livePulseAlpha }
                            .background(if (timerRunning && secondsLeft > 0) p.mint else p.textMuted)
                    )
                    CountdownRing(secondsLeft = secondsLeft, totalSeconds = 60, animationsOn = animationsOn)
                }
            }
        )

        // Score tiles row matching 03-clue-round.png
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            s.playerSlots.forEachIndexed { idx, slot ->
                androidx.compose.runtime.key(slot.id) {
                    ScoreTile(
                        player = slot,
                        index = idx,
                        score = s.scores[slot.id] ?: 0,
                        pulse = idx in s.lastWinnerIndices,
                        animationsOn = animationsOn
                    )
                }
            }
        }

        val starterPlayer = s.playerSlots.getOrNull(s.startingPlayerIndex)
        if (starterPlayer != null) {
            val starterEntrance = remember(s.startingPlayerIndex) {
                Animatable(if (animationsOn) 0f else 1f)
            }
            LaunchedEffect(s.startingPlayerIndex) {
                if (animationsOn) {
                    starterEntrance.animateTo(1f, MotionTokens.bouncySpring())
                }
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.surface,
                border = BorderStroke(1.5.dp, p.mint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = starterEntrance.value
                        alpha = t
                        val sc = 0.94f + 0.06f * t
                        scaleX = sc
                        scaleY = sc
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PlayerAvatar(player = starterPlayer, index = s.startingPlayerIndex, size = 46.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(shape = CircleShape, color = p.mint) {
                            Text(
                                text = "FIRST TO SPEAK",
                                color = p.onMint,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "${starterPlayer.name} starts first",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Start the discussion, then go clockwise.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }
            }
        }

        ExpressiveHeroCard(
            cornerIndex = 1,
            containerColor = p.surfaceHigh,
            blobColor = p.surfaceHighest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = CircleShape, color = p.lemon) {
                    Text(
                        text = "${s.impostorCount} impostor${if (s.impostorCount == 1) "" else "s"} hidden",
                        color = p.onLemon,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "Let the bluff begin.",
                    style = MaterialTheme.typography.displaySmall,
                    color = p.text
                )
                Text(
                    text = if (s.gameMode == "word") {
                        "Take turns giving one clue without saying the secret word. Discuss, then vote privately."
                    } else {
                        "Take turns describing the movie without saying its title. Discuss, then vote privately."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = p.textMuted
                )
                Text(
                    text = if (s.impostorCount == 1) {
                        "Voting rule: No self-votes. Top vote-getter is accused; a tie awards 0 points."
                    } else {
                        "Voting rule: No self-votes. Top ${s.impostorCount} vote-getters are accused; ties at the cutoff award 0 points."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.lemon
                )
            }
        }

        ExpressivePrimaryButton(
            label = "Start secret voting",
            containerColor = p.coral,
            contentColor = p.onCoral,
            animationsOn = animationsOn,
            onClick = { s.beginVoting() }
        )
    }
}

@Composable
fun VoteScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val activePlayer = s.playerSlots.getOrNull(s.index) ?: return
    val palette = remember(p) { playerColorPalette(p) }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeader(
            title = "Vote ${s.index + 1} of ${s.playerSlots.size}",
            backDescription = "Leave round",
            isClose = true,
            onBack = onRequestLeave
        )

        LinearProgressIndicator(
            progress = { (s.index + 1).toFloat() / s.playerSlots.size.coerceAtLeast(1) },
            color = p.coral,
            trackColor = p.surfaceHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlayerAvatar(player = activePlayer, index = s.index, size = 52.dp)
            Column {
                Text("Secret ballot", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                Text(activePlayer.name, style = MaterialTheme.typography.headlineMedium, color = p.text)
            }
        }

        if (!s.reveal) {
            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.surface,
                blobColor = p.surfaceHigh
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Pass the phone to ${activePlayer.name}.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text
                    )
                    Text(
                        text = "Self-votes are blocked automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textMuted
                    )
                }
            }

            ExpressivePrimaryButton(
                label = "Show voting choices",
                containerColor = p.lemon,
                contentColor = p.onLemon,
                animationsOn = animationsOn,
                onClick = {
                    feedback?.trigger(HapticEvent.CARD_FLIP)
                    s.reveal = true
                }
            )
        } else {
            val ballotReveal = remember(s.index) { Animatable(if (animationsOn) 0f else 1f) }
            LaunchedEffect(s.index, s.reveal) {
                if (animationsOn) {
                    ballotReveal.animateTo(1f, tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeEmphasized))
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.graphicsLayer {
                    val v = ballotReveal.value
                    alpha = v
                    val sc = 0.96f + 0.04f * v
                    scaleX = sc
                    scaleY = sc
                }
            ) {
            Text("WHO DO YOU SUSPECT?", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

            // 2-column colored player suspect buttons matching 03-clue-round.png buzz grid
            val candidates = s.playerSlots.mapIndexedNotNull { idx, slot ->
                if (idx == s.index) null else idx to slot
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                candidates.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (idx, suspect) ->
                            val spec = palette[suspect.colorIndex.mod(palette.size)]
                            val interactionSource = remember { MutableInteractionSource() }
                            Surface(
                                onClick = {
                                    feedback?.trigger(HapticEvent.BUZZ)
                                    s.vote(idx)
                                },
                                interactionSource = interactionSource,
                                shape = expressiveCardShape(idx),
                                color = spec.fill,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 66.dp)
                                    .pressScale(interactionSource, animationsOn)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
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
        }
    }
}

// ---------------------------- Result & Session Scoreboard ("Winner" 04-winner.png) ----------------------------

@Composable
fun ResultScreen(s: GameState, animationsOn: Boolean) {
    val p = LocalFakeFramePalette.current
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Reset the scoreboard?") },
            text = { Text("All points in this session will be cleared to zero.") },
            confirmButton = {
                TextButton(onClick = { s.resetScores(); confirmReset = false }) {
                    Text("Reset", color = p.pink)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", color = p.text)
                }
            }
        )
    }

    val currentMovie = s.movie ?: return
    val tie = s.isTie()
    val crewWin = !tie && s.impostors == s.eliminated
    val counts = s.voteCounts()

    val heroAccent = when {
        tie -> p.lemon
        crewWin -> p.mint
        else -> p.coral
    }
    val heroLeadPlayer = s.lastWinnerIndices.firstOrNull()?.let { s.playerSlots.getOrNull(it) }
        ?: s.playerSlots.firstOrNull()
    val heroInitial = when {
        tie -> "="
        crewWin -> "C"
        else -> heroLeadPlayer?.name?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "!"
    }

    Box(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = CircleShape, color = p.surface) {
                Text(
                    text = "Round ${s.roundsPlayed} done",
                    color = p.lemon,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            WinnerBlobHero(
                initial = heroInitial,
                accentColor = heroAccent,
                animationsOn = animationsOn
            )

            Text(
                text = when {
                    tie -> "It's a tie!"
                    crewWin -> "Crew wins!"
                    else -> "Impostors win!"
                },
                style = MaterialTheme.typography.displayLarge,
                color = p.text
            )
            Text(
                text = when {
                    tie -> "Votes tied at the cutoff · No points awarded this round."
                    crewWin -> "+1 point to every crew member!"
                    else -> "+1 point to every impostor!"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )

            // Reveal movie/word + impostors + vote tally
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (s.gameMode == "word") "THE SECRET WORD" else "THE SECRET MOVIE",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.textMuted
                    )
                    Text(
                        text = formatMovieTitleYear(currentMovie),
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text
                    )
                    if (s.gameMode == "movie" && currentMovie.year.isBlank()) {
                        Text("Release year unknown", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                    }
                    Text(
                        text = "Impostors: ${s.impostors.sorted().joinToString { s.playerSlots[it].name }}",
                        style = MaterialTheme.typography.titleSmall,
                        color = p.pink
                    )
                    Text(
                        text = "Most votes: ${s.eliminated.sorted().joinToString { s.playerSlots[it].name }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text
                    )
                    val tallyText = s.playerSlots.indices
                        .sortedByDescending { counts[it] ?: 0 }
                        .joinToString(" · ") { "${s.playerSlots[it].name}: ${counts[it] ?: 0}" }
                    Text("Vote tally: $tallyText", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                }
            }

            // Session Scoreboard matching 04-winner.png colored ranked rows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (s.roundsPlayed == 1) "Scoreboard · 1 round" else "Scoreboard · ${s.roundsPlayed} rounds",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.text
                )
                TextButton(onClick = { confirmReset = true }) {
                    Text("Reset scores", color = p.lemon)
                }
            }

            val ranked = s.playerSlots.mapIndexed { idx, slot -> idx to slot }
                .sortedByDescending { (_, slot) -> s.scores[slot.id] ?: 0 }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ranked.forEachIndexed { rankIdx, (playerIdx, slot) ->
                    androidx.compose.runtime.key(slot.id) {
                        StaggeredEntry(index = rankIdx, animationsOn = animationsOn) {
                            RankedScoreRow(
                                rank = rankIdx + 1,
                                player = slot,
                                playerIndex = playerIdx,
                                score = s.scores[slot.id] ?: 0,
                                animationsOn = animationsOn
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveSecondaryButton(
                    label = "Home",
                    animationsOn = animationsOn,
                    onClick = { s.navigateTo("home") },
                    modifier = Modifier.weight(1f)
                )
                ExpressiveSecondaryButton(
                    label = "Change setup",
                    animationsOn = animationsOn,
                    onClick = { s.navigateTo("setup") },
                    modifier = Modifier.weight(1f)
                )
            }

            ExpressivePrimaryButton(
                label = "Play again",
                containerColor = p.coral,
                contentColor = p.onCoral,
                animationsOn = animationsOn,
                onClick = { s.start() }
            )
        }

        if (!tie) {
            ConfettiOverlay(animationsOn = animationsOn)
        }
    }
}

// ---------------------------- Unified Settings ("Settings") ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemesAndSettingsScreen(
    s: GameState,
    themeMode: String,
    customHue: Float,
    animationsPreference: Boolean,
    soundEffectsPreference: Boolean,
    hapticsPreference: Boolean,
    animationsOn: Boolean,
    updateState: UpdateUiState = UpdateUiState(),
    onCheckForUpdates: () -> Unit = {},
    onOpenLibrary: () -> Unit = { s.openLibraryFrom("settings") },
    onThemeChange: (String) -> Unit,
    onCustomHueChange: (Float) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onSoundEffectsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    var showCustomControls by remember {
        mutableStateOf(themeMode == "custom_light" || themeMode == "custom_dark")
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeader(
            title = "Settings",
            backDescription = "Back to Home",
            onBack = onBack
        )

        // Card 1: Appearance & Theme
        Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

        Surface(
            shape = expressiveCardShape(0),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                    ) {
                        ThemeContrastIcon(tint = p.lemon, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.text,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = CircleShape, color = p.surfaceHigh) {
                        Text(
                            text = if (themeMode == "system") "Device · ${p.label}" else p.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = p.lemon,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                val gridThemes = remember {
                    listOf(
                        MidnightPartyPalette,
                        SunnySidePalette,
                        NeonArcadePalette,
                        RetroReelPalette
                    )
                }
                gridThemes.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { pal ->
                            androidx.compose.runtime.key(pal.id) {
                                val selected = p.id == pal.id && themeMode != "custom_light" && themeMode != "custom_dark"
                                ThemePreviewCard(
                                    palette = pal,
                                    selected = selected,
                                    animationsOn = animationsOn,
                                    onClick = { onThemeChange(pal.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                ThemePreviewCard(
                    palette = AmoledBlackPalette,
                    selected = themeMode == "amoled",
                    animationsOn = animationsOn,
                    onClick = { onThemeChange("amoled") },
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(
                    onClick = { showCustomControls = !showCustomControls },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showCustomControls) "Hide Follow device & custom hue" else "Follow device & custom hue wheel",
                        color = p.lemon
                    )
                }

                if (showCustomControls) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = p.surfaceHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExpressiveChip(
                                    label = "Follow device",
                                    selected = themeMode == "system",
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { onThemeChange("system") }
                                )
                                ExpressiveChip(
                                    label = "Custom light",
                                    selected = themeMode == "custom_light",
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { onThemeChange("custom_light") }
                                )
                                ExpressiveChip(
                                    label = "Custom dark",
                                    selected = themeMode == "custom_dark",
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { onThemeChange("custom_dark") }
                                )
                            }

                            Text("Custom accent color", style = MaterialTheme.typography.titleSmall, color = p.text)
                            HueWheel(
                                hue = customHue,
                                onChange = { newHue ->
                                    onCustomHueChange(newHue)
                                    if (themeMode != "custom_light" && themeMode != "custom_dark") {
                                        onThemeChange("custom_dark")
                                    }
                                }
                            )
                            Slider(
                                value = customHue,
                                onValueChange = { newHue ->
                                    onCustomHueChange(newHue)
                                    if (themeMode != "custom_light" && themeMode != "custom_dark") {
                                        onThemeChange("custom_dark")
                                    }
                                },
                                valueRange = 0f..359f,
                                modifier = Modifier.semantics { contentDescription = "Custom color hue" }
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Gameplay & Feedback
        Text("GAMEPLAY & FEEDBACK", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

        Surface(
            shape = expressiveCardShape(1),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSwitchRow(
                    title = "Animations",
                    subtitle = "Respects your device's reduced motion setting",
                    checked = animationsPreference,
                    animationsOn = animationsOn,
                    onCheckedChange = onAnimationsChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                SettingsSwitchRow(
                    title = "Sound effects",
                    subtitle = "Subtle audio feedback on spins and reveals",
                    checked = soundEffectsPreference,
                    animationsOn = animationsOn,
                    onCheckedChange = onSoundEffectsChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                SettingsSwitchRow(
                    title = "Haptic buzz",
                    subtitle = "Tactile taps, wheel ticks, and win pulse",
                    checked = hapticsPreference,
                    animationsOn = animationsOn,
                    onCheckedChange = onHapticsChange
                )
            }
        }

        // Card 3: App Updates
        Text("APP UPDATES", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

        Surface(
            shape = expressiveCardShape(2),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(p.surfaceHigh)
                    ) {
                        UpdateArrowIcon(tint = p.mint, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Fake Frame Updates", style = MaterialTheme.typography.titleMedium, color = p.text)
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                    Surface(shape = CircleShape, color = p.lemon) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.onLemon,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (updateState.settingsStatusText.isNotBlank()) {
                    Text(
                        text = updateState.settingsStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }

                ExpressiveSecondaryButton(
                    label = if (updateState.isChecking) "Checking for updates…" else "Check for updates",
                    containerColor = p.surfaceHigh,
                    contentColor = p.text,
                    enabled = !updateState.isChecking,
                    animationsOn = animationsOn,
                    onClick = onCheckForUpdates,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Card 4: Movie Data & About (miscellaneous moved cleanly here)
        Text("MOVIE DATA & ABOUT", style = MaterialTheme.typography.labelMedium, color = p.textMuted)

        Surface(
            shape = expressiveCardShape(3),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Offline movie library · ${s.cached.size} cached (${s.totalKnownLibraryCount()} total)",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.text
                )
                Text(
                    text = "Manage Wikidata sync, cache recovery, and browse the ${s.bundledTotalCount} bundled offline Malayalam films + ${demoMovies.size} starter films.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
                ExpressiveSecondaryButton(
                    label = "Open Movie library",
                    containerColor = p.surfaceHigh,
                    contentColor = p.text,
                    animationsOn = animationsOn,
                    onClick = onOpenLibrary,
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                Text(
                    text = "Local pass-and-play · No ads, accounts, or tracking · Screenshots allowed · Data from non-commercial IMDb datasets & Wikidata (CC0 1.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    animationsOn: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val trackColor = if (checked) p.mint else p.toggleOffTrack
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
        label = "settingsToggleThumb"
    )
    val thumbColor = if (checked) p.onMint else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
            .clickable(
                role = Role.Switch,
                onClickLabel = title
            ) {
                feedback?.trigger(HapticEvent.SELECT)
                onCheckedChange(!checked)
            }
            .semantics {
                contentDescription = title
                stateDescription = if (checked) "On" else "Off"
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.text)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
            }
        }
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 30.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
private fun HueWheel(hue: Float, onChange: (Float) -> Unit) {
    fun angle(x: Float, y: Float, w: Float, h: Float): Float =
        ((Math.toDegrees(atan2((y - h / 2).toDouble(), (x - w / 2).toDouble())).toFloat() + 360f) % 360f)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(168.dp)
                .pointerInput(Unit) {
                    detectTapGestures { onChange(angle(it.x, it.y, size.width.toFloat(), size.height.toFloat())) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        onChange(angle(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat()))
                    }
                }
                .semantics { contentDescription = "Accent color wheel" }
                .drawWithCache {
                    val sliceColors = List(120) { i -> Color.hsv(i * 3f, 0.82f, 0.95f) }
                    val strokeSpec = Stroke(width = 3.dp.toPx())
                    val centerRadius = size.minDimension * 0.25f
                    onDrawBehind {
                        sliceColors.forEachIndexed { i, col ->
                            drawArc(col, i * 3f, 3.6f, true)
                        }
                        drawCircle(Color.hsv(hue, 0.65f, 0.90f), radius = centerRadius)
                        drawCircle(Color.White, radius = centerRadius, style = strokeSpec)
                    }
                }
        )
    }
}

// ---------------------------- Reusable Helpers ----------------------------

@Composable
fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    enabled: Boolean = true,
    animationsOn: Boolean = true,
    onChange: (Int) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = p.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.weight(1f))
            FilledTonalButton(
                onClick = { feedback?.trigger(HapticEvent.TAP); onChange(value - 1) },
                enabled = enabled && value > min,
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleLarge,
                color = p.text,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            FilledTonalButton(
                onClick = { feedback?.trigger(HapticEvent.TAP); onChange(value + 1) },
                enabled = enabled && value < max,
                modifier = Modifier.size(48.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("+", style = MaterialTheme.typography.titleLarge) }
        }
    }
}

@Composable
fun LanguagePicker(
    langs: Map<String, String>,
    selected: String,
    countFor: ((String) -> Int)? = null,
    enabled: Boolean = true,
    change: (String) -> Unit
) {
    val p = LocalFakeFramePalette.current
    var expanded by remember { mutableStateOf(false) }
    val labelFor: (String, String) -> String = { code, name ->
        if (countFor != null) "$name (${countFor(code)})" else name
    }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            shape = CircleShape,
            border = BorderStroke(1.dp, p.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
        ) {
            Text(labelFor(selected, langs[selected] ?: selected), color = p.text)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = p.surfaceHigh
        ) {
            langs.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(labelFor(code, name), color = p.text) },
                    onClick = {
                        change(code)
                        expanded = false
                    }
                )
            }
        }
    }
}
