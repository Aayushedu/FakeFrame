package com.fakeframes.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.fakeframes.game.gl.FakeFrame3DProps
import com.fakeframes.game.gl.FakeFrame3DScene
import com.fakeframes.game.gl.FakeFrame3DStage
import com.fakeframes.game.LocalVisual3dEnabled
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surface,
            modifier = Modifier
                .size(SizeTokens.iconControl)
                .clip(FakeFrameShapes.pill)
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
    whatsNewUnread: Boolean = false,
    onMarkWhatsNewSeen: () -> Unit = {},
    onShowHelp: (String) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current

    PinnedScreenScaffold(hasOuterBottomNav = true) {
        // Top header: Logo badge + FakeFrames Party + What's New toggle + Settings gear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(FakeFrameShapes.medium)
                    .background(p.lemon)
            ) {
                FramePlayLogoIcon(tint = p.onLemon, modifier = Modifier.size(20.dp))
            }
            Text(
                text = "FakeFrames Party",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = BricolageFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    lineHeight = 20.sp
                ),
                color = p.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            HomeWhatsNewTogglePill(
                showingWhatsNew = s.homeShowsWhatsNew,
                hasUnread = whatsNewUnread,
                animationsOn = animationsOn,
                onToggle = {
                    val next = !s.homeShowsWhatsNew
                    s.homeShowsWhatsNew = next
                    if (next) onMarkWhatsNewSeen()
                }
            )
            Surface(
                shape = FakeFrameShapes.pill,
                color = p.surface,
                modifier = Modifier
                    .size(SizeTokens.minTouchTarget)
                    .clip(FakeFrameShapes.pill)
                    .clickable {
                        feedback?.trigger(HapticEvent.TAP)
                        s.navigateTo("settings")
                    }
                    .semantics { contentDescription = "Settings" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SettingsGearIcon(tint = p.text, modifier = Modifier.size(21.dp))
                }
            }
        }

        AnimatedContent(
            targetState = s.homeShowsWhatsNew,
            transitionSpec = {
                if (!animationsOn) {
                    androidx.compose.animation.EnterTransition.None togetherWith
                        androidx.compose.animation.ExitTransition.None
                } else {
                    fadeIn(tween(MotionTokens.DURATION_BASE)) togetherWith
                        fadeOut(tween(MotionTokens.DURATION_FAST))
                }
            },
            label = "homeWhatsNewSwitch"
        ) { showingWhatsNew ->
            if (showingWhatsNew) {
                WhatsNewHomeContent(
                    animationsOn = animationsOn,
                    onBackToGames = {
                        s.homeShowsWhatsNew = false
                        onMarkWhatsNewSeen()
                    },
                    onOpenFeedback = {
                        s.homeShowsWhatsNew = false
                        onMarkWhatsNewSeen()
                        s.openFeedback(FeedbackKind.FEATURE)
                    },
                    onOpenAppearanceSettings = {
                        s.homeShowsWhatsNew = false
                        onMarkWhatsNewSeen()
                        s.navigateTo("settings")
                    }
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.gutter)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (s.homePlayMode == "lan") {
                                "Multi-phone Wi-Fi & Hotspot · Private screens"
                            } else {
                                "One phone · Pass and play"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                feedback?.trigger(HapticEvent.TAP)
                                s.navigateTo("players")
                            },
                            shape = FakeFrameShapes.badge,
                            color = p.surface,
                            modifier = Modifier.semantics {
                                contentDescription = "${s.playerSlots.size} players in squad. Tap to manage."
                            }
                        ) {
                            Text(
                                text = "${s.playerSlots.size} in squad",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.accentText,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                            )
                        }
                    }

        // Play mode toggle: Pass & Play vs LAN Multi-Phone (sliding pill indicator)
        val playModeIdx = if (s.homePlayMode == "lan") 1 else 0
        val playModeThumb by animateFloatAsState(
            targetValue = playModeIdx.toFloat(),
            animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
            label = "homePlayModeSlide"
        )
        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xs)
            ) {
                val slotW = (maxWidth - Spacing.xs) / 2f
                Box(
                    modifier = Modifier
                        .size(width = slotW, height = SizeTokens.minTouchTarget)
                        .graphicsLayer {
                            translationX = ((slotW + Spacing.xs) * playModeThumb).toPx()
                        }
                        .clip(FakeFrameShapes.pill)
                        .background(p.lemon)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    listOf("local" to "Pass & Play", "lan" to "LAN Multi-Phone").forEach { (id, label) ->
                        val selected = s.homePlayMode == id
                        val interaction = remember { MutableInteractionSource() }
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) p.onLemon else p.textMuted,
                            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
                            label = "homePlayModeFg"
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = SizeTokens.minTouchTarget)
                                .pressScale(interaction, animationsOn)
                                .clip(FakeFrameShapes.pill)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = androidx.compose.foundation.LocalIndication.current,
                                    role = Role.Tab
                                ) {
                                    feedback?.trigger(HapticEvent.TAP)
                                    s.homePlayMode = id
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                            ) {
                                if (id == "lan") {
                                    WifiLanIcon(tint = pillFg, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = label,
                                    color = pillFg,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = s.homePlayMode,
            transitionSpec = {
                if (!animationsOn) {
                    androidx.compose.animation.EnterTransition.None togetherWith
                        androidx.compose.animation.ExitTransition.None
                } else {
                    fadeIn(tween(MotionTokens.DURATION_FAST)) togetherWith
                        fadeOut(tween(MotionTokens.DURATION_FAST))
                }
            },
            label = "homePlayModeSwitch"
        ) { playMode ->
            if (playMode == "lan") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    val savedTicket = s.lanSession.pendingReconnectTicket
                    if (s.lanSession.roleMode == com.fakeframes.game.lan.LanRoleMode.NONE && savedTicket != null) {
                        Surface(
                            shape = FakeFrameShapes.banner,
                            color = p.surfaceHigh,
                            border = BorderStroke(1.5.dp, p.lemon.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    WifiLanIcon(tint = p.accentText, modifier = Modifier.size(22.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Rejoin ${savedTicket.roomName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = p.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${savedTicket.hostIp}:${savedTicket.port}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = p.textMuted
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExpressiveTextAction(
                                        label = "Dismiss",
                                        color = p.textMuted,
                                        onClick = { s.lanSession.clearSavedReconnectTicket() }
                                    )
                                    Surface(
                                        shape = FakeFrameShapes.pill,
                                        color = p.lemon,
                                        onClick = {
                                            s.lanSession.rejoinSavedTicket(savedTicket) {
                                                s.navigateTo("lan_lobby")
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "Rejoin",
                                            color = p.onLemon,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    StaggeredEntry(index = 0, animationsOn = animationsOn) {
                        ExpressiveHeroCard(
                            cornerIndex = 0,
                            containerColor = p.coral,
                            blobColor = p.softCoral,
                            animationsOn = animationsOn,
                            onClick = {
                                if (!s.localProfile.configured) {
                                    s.openProfileEditor(
                                        returnTo = "home",
                                        onboarding = true,
                                        continueToAfterSave = "lan_host_setup"
                                    )
                                } else {
                                    s.navigateTo("lan_host_setup")
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.xl),
                                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = FakeFrameShapes.badge,
                                        color = p.onCoral.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = "1 host + friends",
                                            color = p.coral,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                                        )
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(SizeTokens.avatarLarge)
                                            .clip(FakeFrameShapes.pill)
                                            .background(p.onCoral.copy(alpha = 0.88f))
                                    ) {
                                        WifiLanIcon(tint = p.coral, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp)) {
                                    Text("Host LAN Room", style = MaterialTheme.typography.displayMedium, color = p.onCoral)
                                    Text(
                                        "Create a Wi-Fi or Hotspot room. Friends join via QR or PIN and see private cards on their own phones.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = p.onCoral.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }

                    StaggeredEntry(index = 1, animationsOn = animationsOn) {
                        ExpressiveHeroCard(
                            cornerIndex = 1,
                            containerColor = p.mint,
                            blobColor = p.lemon,
                            animationsOn = animationsOn,
                            onClick = {
                                if (!s.localProfile.configured) {
                                    s.openProfileEditor(
                                        returnTo = "home",
                                        onboarding = true,
                                        continueToAfterSave = "lan_join"
                                    )
                                } else {
                                    s.navigateTo("lan_join")
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.gutter, vertical = Spacing.gutter),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(SizeTokens.avatarDefault)
                                        .clip(FakeFrameShapes.pill)
                                        .background(p.onMint.copy(alpha = 0.88f))
                                ) {
                                    QrCodeIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                    Text("Join LAN Room", style = MaterialTheme.typography.headlineSmall, color = p.onMint)
                                    Text(
                                        "Scan a host's QR code, pick a nearby room, or enter IP & PIN.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.onMint.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = FakeFrameShapes.card,
                        color = p.surface,
                        onClick = { s.openProfileEditor(returnTo = "home") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            ProfileFramedAvatar(
                                name = s.localProfile.displayName,
                                avatarIndex = s.localProfile.avatarIndex,
                                colorIndex = s.localProfile.colorIndex,
                                frame = s.localProfile.frame,
                                size = SizeTokens.avatarDefault,
                                animationsOn = animationsOn
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Your LAN Identity · ${s.localProfile.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = p.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Movie Impostor & Word Impostor · Tap to customize",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                            }
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = p.accentText
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {

        // Card 1: Movie Impostor
        StaggeredEntry(index = 0, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.coral,
                blobColor = p.softCoral,
                animationsOn = animationsOn,
                onClick = {
                    s.gameMode = "movie"
                    s.navigateTo("setup")
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = FakeFrameShapes.badge,
                                color = p.onCoral.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "3 to 20 players",
                                    color = p.coral,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                                )
                            }
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = p.onCoral.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(SizeTokens.iconControl)
                                    .clip(FakeFrameShapes.pill)
                                    .clickable {
                                        feedback?.trigger(HapticEvent.TAP)
                                        onShowHelp("movie")
                                    }
                                    .semantics { contentDescription = "How to play Movie Impostor" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    HelpQuestionIcon(tint = p.onCoral, modifier = Modifier.size(Spacing.gutter))
                                }
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(SizeTokens.avatarLarge)
                                .clip(FakeFrameShapes.pill)
                                .background(p.onCoral.copy(alpha = 0.88f))
                        ) {
                            SolidPlayTriangleIcon(tint = p.coral, modifier = Modifier.size(Spacing.xl))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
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

        // Card 2: Word Impostor
        StaggeredEntry(index = 1, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 1,
                containerColor = p.mint,
                blobColor = p.sky,
                animationsOn = animationsOn,
                onClick = {
                    s.gameMode = "word"
                    s.navigateTo("setup")
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.gutter, vertical = Spacing.gutter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarDefault)
                            .clip(FakeFrameShapes.pill)
                            .background(p.onMint.copy(alpha = 0.88f))
                    ) {
                        WordSparkleIcon(tint = p.mint, modifier = Modifier.size(Spacing.xl))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Word Impostor", style = MaterialTheme.typography.headlineSmall, color = p.onMint)
                        Text(
                            "Offline word pack, optional category hints, quick bluffing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onMint.copy(alpha = 0.88f)
                        )
                    }
                    Surface(
                        shape = FakeFrameShapes.pill,
                        color = p.onMint.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(SizeTokens.iconControl)
                            .clip(FakeFrameShapes.pill)
                            .clickable {
                                feedback?.trigger(HapticEvent.TAP)
                                onShowHelp("word")
                            }
                            .semantics { contentDescription = "How to play Word Impostor" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HelpQuestionIcon(tint = p.onMint, modifier = Modifier.size(Spacing.gutter))
                        }
                    }
                }
            }
        }

        // Card 3: Spill or Thrill / Truth or Dare
        StaggeredEntry(index = 2, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 2,
                containerColor = p.lemon,
                blobColor = p.softCoral,
                animationsOn = animationsOn,
                onClick = {
                    s.gameMode = "party"
                    s.navigateTo("setup")
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.gutter, vertical = Spacing.gutter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarDefault)
                            .clip(FakeFrameShapes.pill)
                            .background(p.onLemon.copy(alpha = 0.88f))
                    ) {
                        FlameIcon(tint = p.lemon, modifier = Modifier.size(Spacing.xl))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Truth or Dare", style = MaterialTheme.typography.headlineSmall, color = p.onLemon)
                        Text(
                            "Spill or Thrill · Your custom deck & wheel spin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onLemon.copy(alpha = 0.88f)
                        )
                    }
                    Surface(
                        shape = FakeFrameShapes.pill,
                        color = p.onLemon.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(SizeTokens.iconControl)
                            .clip(FakeFrameShapes.pill)
                            .clickable {
                                feedback?.trigger(HapticEvent.TAP)
                                onShowHelp("party")
                            }
                            .semantics { contentDescription = "How to play Truth or Dare" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            HelpQuestionIcon(tint = p.onLemon, modifier = Modifier.size(Spacing.gutter))
                        }
                    }
                }
            }
        }

        // Card 4: Party Pack Hub
        StaggeredEntry(index = 3, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 3,
                containerColor = p.sky,
                blobColor = p.mint,
                animationsOn = animationsOn,
                onClick = { s.navigateTo("party_hub") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.gutter, vertical = Spacing.gutter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarDefault)
                            .clip(FakeFrameShapes.pill)
                            .background(p.onSky.copy(alpha = 0.88f))
                    ) {
                        ArcadeGridIcon(tint = p.sky, modifier = Modifier.size(Spacing.xl))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text("Party Pack", style = MaterialTheme.typography.headlineSmall, color = p.onSky)
                        Text(
                            "49 offline party games · Quick-fire, Bluffing, Teams, Roles & Talk decks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onSky.copy(alpha = 0.88f)
                        )
                    }
                    Surface(shape = FakeFrameShapes.badge, color = p.onSky.copy(alpha = 0.86f)) {
                        Text(
                            text = "49 GAMES",
                            color = p.sky,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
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
    }
}

// ---------------------------- Squad Editor & Game Setup ("Set the stage") ----------------------------

@Composable
fun SquadEditorSection(
    s: GameState,
    animationsOn: Boolean,
    minPlayers: Int = 2,
    minExplanation: String = "Need at least 2 players · Impostor modes require 3+ players."
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val showSnackbar = LocalShowSnackbar.current
    val palette = remember(p) { playerColorPalette(p) }
    val validPlayers = s.hasValidPlayers(minPlayers)
    val canRemoveAny = s.playerSlots.size > minPlayers

    SectionLabel("PLAYERS (${s.playerSlots.size}/20)")

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        s.playerSlots.forEachIndexed { i, slot ->
            androidx.compose.runtime.key(slot.id) {
                val spec = palette[slot.colorIndex.mod(palette.size)]
                var nameFocused by remember { mutableStateOf(false) }
                Surface(
                    shape = FakeFrameShapes.card,
                    color = p.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SizeTokens.rosterRowMinHeight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            PlayerAvatar(
                                player = slot,
                                index = i,
                                size = SizeTokens.avatarDefault,
                                animationsOn = animationsOn,
                                contentDescription = "Change color for ${slot.name}",
                                onClick = {
                                    feedback?.trigger(HapticEvent.SELECT)
                                    s.cyclePlayerColor(i)
                                }
                            )
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = p.surfaceHigh
                            ) {
                                Text(
                                    text = spec.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = p.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp)
                                )
                            }
                        }

                        TextField(
                            value = slot.name,
                            onValueChange = { s.updatePlayer(i, it) },
                            singleLine = true,
                            placeholder = { Text("Player ${i + 1}", color = p.textMuted) },
                            shape = FakeFrameShapes.medium,
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (i == s.playerSlots.lastIndex) ImeAction.Done else ImeAction.Next
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text,
                                focusedContainerColor = p.surfaceHigh,
                                unfocusedContainerColor = p.surfaceHigh,
                                cursorColor = p.coral,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { nameFocused = it.isFocused }
                                .then(
                                    if (nameFocused) {
                                        Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium)
                                    } else {
                                        Modifier
                                    }
                                )
                        )

                        Surface(
                            onClick = {
                                feedback?.trigger(HapticEvent.TAP)
                                val removed = s.removePlayerAt(i, minPlayers = minPlayers)
                                if (removed != null) {
                                    showSnackbar?.invoke("Removed ${removed.name}", "Undo") {
                                        s.restorePlayerAt(i, removed)
                                    }
                                }
                            },
                            enabled = canRemoveAny,
                            shape = FakeFrameShapes.pill,
                            color = if (canRemoveAny) p.surfaceHigh else p.surfaceHigh.copy(alpha = 0.45f),
                            modifier = Modifier
                                .size(SizeTokens.minTouchTarget)
                                .semantics { contentDescription = "Remove ${slot.name}" }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                TrashRemoveIcon(
                                    tint = if (canRemoveAny) p.dangerText else p.textMuted.copy(alpha = 0.40f),
                                    modifier = Modifier.size(Spacing.gutter)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Text(
        "Tap the avatar to change the color (${avatarShapeNameForIndex(0)} / ${avatarShapeNameForIndex(1)} shapes alternate automatically).",
        style = MaterialTheme.typography.bodySmall,
        color = p.textMuted
    )

    if (!canRemoveAny || s.playerSlots.size < 3) {
        Text(
            text = minExplanation,
            style = MaterialTheme.typography.bodySmall,
            color = p.accentText
        )
    }

    if (!validPlayers) {
        Text(
            "Player names must be non-empty and unique.",
            color = p.dangerText,
            style = MaterialTheme.typography.bodySmall
        )
    }

    // Dashed "+ Add player" pill
    val dashColor = p.outline
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SizeTokens.buttonPrimaryHeight)
            .clip(FakeFrameShapes.pill)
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
    val feedback = LocalFeedback.current
    val showSnackbar = LocalShowSnackbar.current
    val inSquad = s.isLocalProfileInSquad()
    PinnedScreenScaffold(hasOuterBottomNav = true) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Squad roster", style = MaterialTheme.typography.displaySmall, color = p.text)
            Text(
                "Customize 2–20 players (3+ for Impostor modes). Saved locally.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ExpressiveChip(
                label = when {
                    !s.localProfile.configured -> "Set up my profile"
                    inSquad -> "In squad: ${s.localProfile.displayName}"
                    else -> "Use my profile (${s.localProfile.displayName})"
                },
                selected = inSquad,
                selectedColor = p.mint,
                selectedContentColor = p.onMint,
                animationsOn = animationsOn,
                onClick = {
                    feedback?.trigger(HapticEvent.SELECT)
                    if (!s.localProfile.configured) {
                        s.openProfileEditor(returnTo = "players", onboarding = true)
                    } else {
                        s.addLocalProfileToSquad()
                    }
                }
            )
            ExpressiveChip(
                label = "Shuffle order",
                selected = false,
                selectedColor = p.lemon,
                selectedContentColor = p.onLemon,
                animationsOn = animationsOn,
                onClick = {
                    feedback?.trigger(HapticEvent.SELECT)
                    s.shufflePlayers()
                    showSnackbar?.invoke("Shuffled squad turn order", null, null)
                }
            )
        }
        SquadEditorSection(
            s = s,
            animationsOn = animationsOn,
            minPlayers = 2,
            minExplanation = if (s.playerSlots.size <= 2) {
                "Minimum 2 players reached · Impostor modes need 3+ players."
            } else {
                "Party Pack & Spill or Thrill work with 2+ · Impostor modes need 3+."
            }
        )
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

    PinnedScreenScaffold(
        bottomBar = {
            if (s.gameMode == "party") {
                ExpressivePrimaryButton(
                    label = "Start Spill or Thrill",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { s.navigateTo("party") }
                )
            } else {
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
            }
        }
    ) {
        ScreenHeader(
            title = "Set the stage",
            backDescription = "Back to Home",
            onBack = { s.navigateTo("home") },
            trailing = {
                Surface(
                    shape = FakeFrameShapes.pill,
                    color = p.surface,
                    modifier = Modifier
                        .size(SizeTokens.iconControl)
                        .clip(FakeFrameShapes.pill)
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

        SquadEditorSection(
            s = s,
            animationsOn = animationsOn,
            minPlayers = minRequired,
            minExplanation = when (s.gameMode) {
                "movie" -> "Minimum 3 players required for Movie Impostor."
                "word" -> "Minimum 3 players required for Word Impostor."
                else -> "Spill or Thrill supports 2+ players (Impostor modes need 3+)."
            }
        )

        if (s.playerSlots.size < minRequired) {
            Text(
                "Add at least $minRequired players to play this mode.",
                color = p.dangerText,
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (s.gameMode != "party") {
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
                SectionLabel("WORD CATEGORY")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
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
                    SectionLabel("RELEASE ERA")
                    Text(
                        "$matchingCount movies match",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = if (matchingCount > 0) p.accentText else p.dangerText
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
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

                SectionLabel("MOVIE POPULARITY")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    listOf(
                        "popular" to "Popular Hits",
                        "balanced" to "Balanced",
                        "all" to "Full Library"
                    ).forEach { (tierId, label) ->
                        ExpressiveChip(
                            label = label,
                            selected = s.popularityTier == tierId,
                            selectedColor = p.mint,
                            selectedContentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { s.selectPopularityTier(tierId) }
                        )
                    }
                }

                Surface(
                    shape = FakeFrameShapes.medium,
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        SectionLabel("CLUE & ROLE RULES")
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
                        shape = FakeFrameShapes.medium,
                        color = p.surfaceHighest,
                        border = BorderStroke(1.dp, p.dangerText)
                    ) {
                        Text(
                            "No playable movies match these filters. Pick 'Any year' / another language, or download more from Wikidata.",
                            color = p.dangerText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(Spacing.lg)
                        )
                    }
                }

                ExpressiveSecondaryButton(
                    label = "Wikidata movie library · Manage & sync (${s.cached.size} cached)",
                    animationsOn = animationsOn,
                    onClick = { s.openLibraryFrom("setup") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                ExpressiveTextAction(
                    label = "Clear cache",
                    color = p.dangerText,
                    onClick = { s.clearDownloadedMovies(); confirmClear = false }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.text,
                    onClick = { confirmClear = false }
                )
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Spacing.gutter, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            item(key = "lib_header") {
                ScreenHeader(
                    title = "Movie library",
                    backDescription = if (s.libraryReturnScreen == "settings") "Back to Settings" else "Back to setup",
                    onBack = { s.navigateTo(s.libraryReturnScreen) }
                )
            }

            item(key = "lib_stats") {
                Surface(
                    shape = expressiveCardShape(0),
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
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
            }

            if (!s.cacheLoaded) {
                item(key = "lib_loading") {
                    Text("Loading cached library…", color = p.textMuted)
                }
            }
            if (s.cacheError) {
                item(key = "lib_cache_err") {
                    Surface(
                        shape = FakeFrameShapes.card,
                        color = p.surfaceHighest,
                        border = BorderStroke(1.5.dp, p.dangerText)
                    ) {
                        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text(
                                "Movie cache could not be read. Existing file preserved; downloads are paused until cleared.",
                                color = p.dangerText,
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
            }

            item(key = "lib_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(FakeFrameShapes.pill)
                        )
                    }

                    Surface(
                        shape = FakeFrameShapes.medium,
                        color = p.surfaceHigh
                    ) {
                        Text(
                            "Movie metadata combines non-commercial IMDb datasets verified via Wikidata original spoken language (P364) with optional live Wikidata downloads (CC0 1.0 Public Domain Dedication). Missing fields are shown honestly and films without safe clues are skipped.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            modifier = Modifier.padding(Spacing.lg)
                        )
                    }

                    SectionLabel("AVAILABLE TITLES PREVIEW")
                }
            }

            itemsIndexed(s.previewMovies, key = { _, m -> m.id }) { _, m ->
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
                    shape = FakeFrameShapes.medium,
                    color = p.surface,
                    border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = p.text,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = FakeFrameShapes.pill, color = badgeBg) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeInk,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs)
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
                                color = p.textMuted
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = p.bg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.sm, bottom = Spacing.lg)
            ) {
                ExpressivePrimaryButton(
                    label = if (s.isSyncing) "Downloading from Wikidata…" else "Sync movies from Wikidata",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = s.cacheLoaded && !s.cacheError && !s.isSyncing,
                    animationsOn = animationsOn,
                    onClick = { s.syncMovies() }
                )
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
        val badgePulseState: androidx.compose.runtime.State<Float>? = if (!showBackFace && animationsOn && lifecycleStarted) {
            val inf = rememberInfiniteTransition(label = "revealPromptPulse")
            inf.animateFloat(
                initialValue = 1f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
                label = "revealPromptScale"
            )
        } else {
            null
        }

        PinnedScreenScaffold(
            bottomBar = {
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
        ) {
            ScreenHeader(
                title = "Player ${s.index + 1} of ${s.playerSlots.size}",
                backDescription = "Leave round",
                isClose = true,
                onBack = onRequestLeave,
                trailing = { VisualModeTogglePill() }
            )

            LinearProgressIndicator(
                progress = { (s.index + 1).toFloat() / s.playerSlots.size.coerceAtLeast(1) },
                color = p.mint,
                trackColor = p.surfaceHigh,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.sm - 2.dp)
                    .clip(FakeFrameShapes.pill)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                PlayerAvatar(player = activePlayer, index = s.index, size = SizeTokens.avatarLarge)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Private card", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                    Text(
                        text = activePlayer.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (LocalVisual3dEnabled.current) {
                val actors = if (showBackFace && !isImpostor && s.gameMode == "movie") {
                    currentMovie.clues
                        .filter { it.startsWith("Actor: ") }
                        .map { it.removePrefix("Actor: ").trim() }
                        .distinct()
                        .take(3)
                } else emptyList()
                val directors = if (showBackFace && !isImpostor && s.gameMode == "movie") {
                    currentMovie.directors.take(2)
                } else emptyList()
                val genres = if (showBackFace && !isImpostor && s.gameMode == "movie") {
                    currentMovie.genres.take(3)
                } else emptyList()
                val cardProps = FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = showBackFace,
                    secondaryBool = showBackFace && isImpostor,
                    labelA = activePlayer.name,
                    labelB = if (showBackFace && !isImpostor) currentMovie.title else "",
                    actionTick = s.index,
                    cardFrontBadge = "Pass phone cleanly",
                    cardFrontBody = "Tap the card or Reveal below to flip it over. Do not let others peek.",
                    cardBadge = when {
                        !showBackFace -> ""
                        isImpostor -> "IMPOSTOR"
                        s.gameMode == "word" -> "SECRET WORD"
                        else -> "SECRET MOVIE"
                    },
                    cardTitle = when {
                        !showBackFace -> ""
                        isImpostor -> "You're the impostor!"
                        else -> currentMovie.title
                    },
                    cardSubtitle = when {
                        !showBackFace -> ""
                        isImpostor && s.hints.isEmpty() -> "No hint this round. Listen carefully and blend in!"
                        !isImpostor && s.gameMode == "word" -> "Category: ${currentMovie.language}"
                        else -> ""
                    },
                    cardActors = actors,
                    cardDirectors = directors,
                    cardYear = if (showBackFace && !isImpostor && s.gameMode == "movie") currentMovie.year else "",
                    cardGenres = genres,
                    cardClues = if (showBackFace && isImpostor) s.hints else emptyList(),
                    cardFooter = if (showBackFace && isImpostor) "Blend in without giving away that you don't know the secret." else ""
                )
                val a11ySummary = when {
                    !showBackFace -> "Private card for ${activePlayer.name}. Tap to reveal."
                    isImpostor -> "You're the impostor. ${s.hints.joinToString(", ")}"
                    s.gameMode == "word" -> "Secret word: ${currentMovie.title}. Category: ${currentMovie.language}."
                    else -> buildString {
                        append("Secret movie: ${currentMovie.title}. ")
                        if (actors.isNotEmpty()) append("Starring ${actors.joinToString(", ")}. ")
                        if (directors.isNotEmpty()) append("Director ${directors.joinToString(", ")}. ")
                        if (currentMovie.year.isNotBlank()) append("Released in ${currentMovie.year}. ")
                        if (genres.isNotEmpty()) append("Genres: ${genres.joinToString(", ")}.")
                    }
                }
                ResponsiveCardStage(
                    modifier = Modifier.fillMaxWidth(),
                    aspectRatio = 0.713f,
                    maxWidthDp = 460.dp,
                    maxHeightDp = 640.dp,
                    minHeightDp = 380.dp
                ) { _, _ ->
                    FakeFrame3DStage(
                        props = cardProps,
                        showToggle = false,
                        onClick = {
                            if (!s.reveal) {
                                feedback?.trigger(HapticEvent.CARD_FLIP)
                                s.reveal = true
                            }
                        },
                        accessibilityLabel = a11ySummary,
                        modifier = Modifier.fillMaxSize(),
                        fallback2D = {}
                    )
                }
            } else {
                ResponsiveCardStage(
                    modifier = Modifier.fillMaxWidth(),
                    aspectRatio = 0.713f,
                    maxWidthDp = 460.dp,
                    maxHeightDp = 640.dp,
                    minHeightDp = 360.dp
                ) { _, _ ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .elasticSwipeGesture(
                            enabled = true,
                            animationsOn = animationsOn,
                            onSwipeRight = {
                                if (!s.reveal) {
                                    feedback?.trigger(HapticEvent.CARD_FLIP)
                                    s.reveal = true
                                } else {
                                    feedback?.trigger(HapticEvent.SWIPE_STEP)
                                    s.next()
                                }
                            },
                            onSwipeLeft = {
                                if (!s.reveal) {
                                    feedback?.trigger(HapticEvent.CARD_FLIP)
                                    s.reveal = true
                                } else {
                                    feedback?.trigger(HapticEvent.SWIPE_STEP)
                                    s.next()
                                }
                            }
                        )
                        .inkSparkleOverlay(
                            color = if (isImpostor) p.pink else p.lemon,
                            triggerKey = s.reveal,
                            animationsOn = animationsOn
                        )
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
                        modifier = Modifier.fillMaxSize(),
                        onClick = if (!s.reveal) {
                            { s.reveal = true }
                        } else {
                            null
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(Spacing.xl),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                Surface(
                                    shape = FakeFrameShapes.pill,
                                    color = p.lemon,
                                    modifier = Modifier.graphicsLayer {
                                        val bp = badgePulseState?.value ?: 1f
                                        scaleX = bp
                                        scaleY = bp
                                    }
                                ) {
                                    Text(
                                        text = "Pass phone cleanly",
                                        color = p.onLemon,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 3.dp)
                                    )
                                }
                                Text(
                                    text = "Make sure only ${activePlayer.name} can see this screen.",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = p.text
                                )
                                Text(
                                    text = "Tap the card or Reveal below to flip it over. Do not let others peek.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = p.textMuted
                                )
                            }
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = p.coral,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = Spacing.md)
                                ) {
                                    Text(
                                        text = "TAP TO REVEAL",
                                        color = p.onCoral,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    ExpressiveHeroCard(
                        cornerIndex = if (isImpostor) 3 else 0,
                        containerColor = if (isImpostor) p.surfaceHighest else p.surfaceHigh,
                        blobColor = if (isImpostor) p.pink else p.mint,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(Spacing.xl),
                            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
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
                                Surface(shape = FakeFrameShapes.pill, color = p.pink) {
                                    Text(
                                        text = "IMPOSTOR",
                                        color = p.onPink,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                                    )
                                }
                                Text(
                                    text = "You're the impostor!",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = p.text
                                )
                                if (s.hints.isNotEmpty()) {
                                    SectionLabel("YOUR CLUES")
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                    ) {
                                        s.hints.forEach { hintText ->
                                            Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                                Text(
                                                    text = hintText,
                                                    color = p.text,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No hint this round. Listen carefully and blend in!",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.accentText
                                    )
                                }
                                Text(
                                    text = "Blend in without giving away that you don't know the secret.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                            } else {
                                Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                                    Text(
                                        text = if (s.gameMode == "word") "SECRET WORD" else "SECRET MOVIE",
                                        color = p.onMint,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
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
                                        SectionLabel("STARRING")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            actors.take(3).forEach { actor ->
                                                Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                                    Text(
                                                        text = actor,
                                                        color = p.text,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (currentMovie.directors.isNotEmpty()) {
                                        SectionLabel("DIRECTOR")
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            currentMovie.directors.take(2).forEach { director ->
                                                Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                                    Text(
                                                        text = director,
                                                        color = p.text,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                    ) {
                                        if (currentMovie.year.isNotBlank()) {
                                            Surface(
                                                shape = FakeFrameShapes.pill,
                                                border = BorderStroke(1.dp, p.outline),
                                                color = p.surface
                                            ) {
                                                Text(
                                                    text = "Released in ${currentMovie.year}",
                                                    color = p.accentText,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                                                )
                                            }
                                        }
                                        currentMovie.genres.take(2).forEach { genre ->
                                            Surface(
                                                shape = FakeFrameShapes.pill,
                                                border = BorderStroke(1.dp, p.outline),
                                                color = Color.Transparent
                                            ) {
                                                Text(
                                                    text = genre,
                                                    color = p.text,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Category: ${currentMovie.language}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = p.accentText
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

    var shuffleHighlight by remember(s.roundsPlayed, s.startingPlayerIndex) { mutableIntStateOf(-1) }
    LaunchedEffect(s.roundsPlayed, s.startingPlayerIndex, animationsOn) {
        if (animationsOn && s.startingPlayerIndex in s.playerSlots.indices && s.playerSlots.size >= 2) {
            val count = s.playerSlots.size
            for (step in 0..2) {
                shuffleHighlight = (s.startingPlayerIndex + step + 1) % count
                delay(70L)
            }
            shuffleHighlight = s.startingPlayerIndex
            delay(220L)
        }
        shuffleHighlight = -1
    }

    PinnedScreenScaffold(
        bottomBar = {
            ExpressivePrimaryButton(
                label = "Start secret voting",
                containerColor = p.coral,
                contentColor = p.onCoral,
                animationsOn = animationsOn,
                onClick = { s.beginVoting() }
            )
        }
    ) {
        ScreenHeader(
            title = "Round ${s.roundsPlayed + 1}",
            backDescription = "Leave round",
            isClose = true,
            onBack = onRequestLeave,
            trailing = {
                CountdownRing(
                    secondsLeft = secondsLeft,
                    totalSeconds = 60,
                    animationsOn = animationsOn,
                    modifier = Modifier
                        .clip(FakeFrameShapes.pill)
                        .clickable {
                            timerRunning = !timerRunning
                            feedback?.trigger(HapticEvent.TAP)
                        }
                        .semantics {
                            contentDescription = if (timerRunning) "Pause timer" else "Resume timer"
                        }
                )
            }
        )

        val tileHighlights = if (shuffleHighlight >= 0) setOf(shuffleHighlight) else s.lastWinnerIndices
        EqualScoreboardGrid(
            playerSlots = s.playerSlots,
            scores = s.scores,
            highlightedIndices = tileHighlights,
            animationsOn = animationsOn
        )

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
                shape = FakeFrameShapes.card,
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
                        .padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    PlayerAvatar(player = starterPlayer, index = s.startingPlayerIndex, size = SizeTokens.avatarDefault)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                            Text(
                                text = "FIRST TO SPEAK",
                                color = p.onMint,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = Spacing.xs)
                            )
                        }
                        Text(
                            text = "${starterPlayer.name} starts first",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                    Text(
                        text = "${s.impostorCount} impostor${if (s.impostorCount == 1) "" else "s"} hidden",
                        color = p.onLemon,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.accentText
                )
            }
        }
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

    PinnedScreenScaffold(
        bottomBar = if (!s.reveal) {
            {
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
            }
        } else null
    ) {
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
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.sm - 2.dp)
                .clip(FakeFrameShapes.pill)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            PlayerAvatar(player = activePlayer, index = s.index, size = SizeTokens.avatarLarge)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Secret ballot", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                Text(
                    text = activePlayer.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!s.reveal) {
            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.surface,
                blobColor = p.surfaceHigh,
                animationsOn = animationsOn,
                onClick = {
                    feedback?.trigger(HapticEvent.CARD_FLIP)
                    s.reveal = true
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    if (s.index > 0) {
                        val badgeReveal = remember(s.index) { Animatable(if (animationsOn) 0f else 1f) }
                        LaunchedEffect(s.index, animationsOn) {
                            if (animationsOn) {
                                badgeReveal.snapTo(0.84f)
                                badgeReveal.animateTo(1f, MotionTokens.bouncySpring())
                            }
                        }
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = p.mint.copy(alpha = 0.22f),
                            modifier = Modifier.graphicsLayer {
                                val sc = badgeReveal.value
                                scaleX = sc
                                scaleY = sc
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                            ) {
                                CheckmarkIcon(
                                    tint = p.successText,
                                    modifier = Modifier.size(Spacing.lg),
                                    progress = if (animationsOn) ((badgeReveal.value - 0.84f) / 0.16f).coerceIn(0f, 1f) else 1f
                                )
                                Text(
                                    text = "Vote ${s.index} sealed",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.successText
                                )
                            }
                        }
                    }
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
        } else {
            val ballotReveal = remember(s.index) { Animatable(if (animationsOn) 0f else 1f) }
            LaunchedEffect(s.index, s.reveal) {
                if (animationsOn) {
                    ballotReveal.animateTo(1f, tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeEmphasized))
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.graphicsLayer {
                    val v = ballotReveal.value
                    alpha = v
                    val sc = 0.96f + 0.04f * v
                    scaleX = sc
                    scaleY = sc
                }
            ) {
                SectionLabel("WHO DO YOU SUSPECT?")

                val candidates = s.playerSlots.mapIndexedNotNull { idx, slot ->
                    if (idx == s.index) null else idx to slot
                }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    candidates.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            pair.forEach { (idx, suspect) ->
                                val spec = palette[suspect.colorIndex.mod(palette.size)]
                                val interactionSource = remember(s.index, idx) { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val liftScale by animateFloatAsState(
                                    targetValue = if (isPressed && animationsOn) 1.03f else 1f,
                                    animationSpec = MotionTokens.bouncySpring(),
                                    label = "votePickScale"
                                )
                                Surface(
                                    onClick = {
                                        feedback?.trigger(HapticEvent.BUZZ)
                                        s.vote(idx)
                                    },
                                    interactionSource = interactionSource,
                                    shape = expressiveCardShape(idx),
                                    color = spec.fill,
                                    border = if (isPressed) BorderStroke(2.5.dp, spec.onFill) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 64.dp)
                                        .graphicsLayer {
                                            scaleX = liftScale
                                            scaleY = liftScale
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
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
                                            if (isPressed) {
                                                CheckmarkIcon(tint = spec.onFill, modifier = Modifier.size(18.dp))
                                            } else {
                                                Text(
                                                    text = suspect.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                                    color = spec.onFill,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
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

// ---------------------------- Result & Session Scoreboard ("Winner") ----------------------------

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
                ExpressiveTextAction(
                    label = "Reset",
                    color = p.dangerText,
                    onClick = { s.resetScores(); confirmReset = false }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.text,
                    onClick = { confirmReset = false }
                )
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

    val revealCardScale = remember(s.roundsPlayed) { Animatable(if (animationsOn) 0.94f else 1f) }
    LaunchedEffect(s.roundsPlayed) {
        if (animationsOn) {
            revealCardScale.animateTo(1f, MotionTokens.bouncySpring())
        }
    }

    Box(Modifier.fillMaxSize()) {
        PinnedScreenScaffold(
            bottomBar = {
                ExpressivePrimaryButton(
                    label = "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { s.start() }
                )
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                    Text(
                        text = "Round ${s.roundsPlayed} done",
                        color = p.accentText,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs + 2.dp)
                    )
                }

                FakeFrame3DStage(
                    props = FakeFrame3DProps(
                        scene = if (tie) FakeFrame3DScene.SCALE else FakeFrame3DScene.CROWN,
                        primaryBool = true,
                        actionTick = s.roundsPlayed
                    ),
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.38f)
                        .heightIn(min = 190.dp, max = 300.dp)
                        .clip(expressiveCardShape(2)),
                    fallback2D = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            WinnerBlobHero(
                                initial = heroInitial,
                                accentColor = heroAccent,
                                animationsOn = animationsOn,
                                modifier = Modifier.expressiveOrbGlow(heroAccent, animationsOn)
                            )
                        }
                    }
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

                Surface(
                    shape = expressiveCardShape(0),
                    color = p.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .inkSparkleOverlay(heroAccent, triggerKey = s.roundsPlayed, animationsOn = animationsOn)
                        .graphicsLayer {
                            scaleX = revealCardScale.value
                            scaleY = revealCardScale.value
                        }
                ) {
                    Column(Modifier.padding(Spacing.gutter), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(if (s.gameMode == "word") "THE SECRET WORD" else "THE SECRET MOVIE")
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
                            color = p.dangerText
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (s.roundsPlayed == 1) "Scoreboard · 1 round" else "Scoreboard · ${s.roundsPlayed} rounds",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.text,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveTextAction(
                        label = "Reset scores",
                        color = p.accentText,
                        onClick = { confirmReset = true }
                    )
                }

                val ranked = s.playerSlots.mapIndexed { idx, slot -> idx to slot }
                    .sortedByDescending { (_, slot) -> s.scores[slot.id] ?: 0 }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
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
            }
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
    onThemeChange: (String) -> Unit,
    onCustomHueChange: (Float) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onSoundEffectsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    batterySaverPreference: Boolean = false,
    onBatterySaverChange: (Boolean) -> Unit = {},
    visual3dPreference: Boolean = true,
    onVisual3dChange: (Boolean) -> Unit = {},
    preferredFps: Int = 0,
    onPreferredFpsChange: (Int) -> Unit = {},
    onOpenFeedback: (FeedbackKind) -> Unit = { s.openFeedback(it) },
    onResumeUpdateReminders: () -> Unit = {},
    onBack: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dynamicSupported = remember { isDynamicThemeSupported() }
    val dynamicPreviewPalette = remember(ctx, systemDark, dynamicSupported) {
        if (dynamicSupported) {
            buildDynamicPalette(ctx, dark = systemDark, id = "dynamic", label = "Wallpaper")
        } else {
            (if (systemDark) MidnightPartyPalette else SunnySidePalette).copy(
                id = "dynamic",
                label = "Wallpaper (12+)"
            )
        }
    }
    val panelRates = remember(ctx) { supportedRefreshRates(ctx) }
    var showCustomControls by remember {
        mutableStateOf(
            themeMode == "custom_light" ||
                themeMode == "custom_dark" ||
                themeMode == "dynamic_light" ||
                themeMode == "dynamic_dark"
        )
    }

    PinnedScreenScaffold {
        ScreenHeader(
            title = "Settings",
            backDescription = "Back to Home",
            onBack = onBack
        )

        val palette = remember(p) { playerColorPalette(p) }
        val profileColor = palette[s.localProfile.colorIndex.mod(palette.size)]

        SectionLabel("YOUR PROFILE")

        Surface(
            shape = expressiveCardShape(3),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                ProfileFramedAvatar(
                    name = s.localProfile.displayName,
                    avatarIndex = s.localProfile.avatarIndex,
                    colorIndex = s.localProfile.colorIndex,
                    frame = s.localProfile.frame,
                    size = SizeTokens.avatarLarge,
                    animationsOn = animationsOn
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (s.localProfile.configured) s.localProfile.displayName else "Set up your profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (s.localProfile.configured) {
                            "${profileColor.name} · Auto-joins LAN rooms"
                        } else {
                            "Pick a name, badge & frame for LAN play"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ExpressiveSecondaryButton(
                    label = if (s.localProfile.configured) "Edit" else "Create",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = {
                        s.openProfileEditor(
                            returnTo = "settings",
                            onboarding = !s.localProfile.configured
                        )
                    }
                )
            }
        }

        SectionLabel("APPEARANCE")

        Surface(
            shape = expressiveCardShape(0),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarSmall)
                            .clip(FakeFrameShapes.pill)
                            .background(p.surfaceHigh)
                    ) {
                        ThemeContrastIcon(tint = p.accentText, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.text,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                        Text(
                            text = if (themeMode == "system") "Device · ${p.label}" else p.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = p.accentText,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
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
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    ThemePreviewCard(
                        palette = AmoledBlackPalette,
                        selected = themeMode == "amoled",
                        animationsOn = animationsOn,
                        onClick = { onThemeChange("amoled") },
                        modifier = Modifier.weight(1f)
                    )
                    ThemePreviewCard(
                        palette = dynamicPreviewPalette,
                        selected = themeMode == "dynamic" || themeMode == "dynamic_light" || themeMode == "dynamic_dark",
                        animationsOn = animationsOn,
                        onClick = {
                            if (dynamicSupported) onThemeChange("dynamic")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = if (dynamicSupported) {
                        "Wallpaper adapts FakeFrames Party's surfaces & accents from your Android Material You wallpaper."
                    } else {
                        "Wallpaper dynamic theme requires Android 12 or newer."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )

                ExpressiveTextAction(
                    label = if (showCustomControls) "Hide device, wallpaper & custom hue" else "Device, wallpaper & custom hue wheel",
                    color = p.accentText,
                    onClick = { showCustomControls = !showCustomControls }
                )

                if (showCustomControls) {
                    Surface(
                        shape = FakeFrameShapes.card,
                        color = p.surfaceHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                ExpressiveChip(
                                    label = "Follow device",
                                    selected = themeMode == "system",
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { onThemeChange("system") }
                                )
                                if (dynamicSupported) {
                                    ExpressiveChip(
                                        label = "Wallpaper Auto",
                                        selected = themeMode == "dynamic",
                                        selectedColor = p.mint,
                                        selectedContentColor = p.onMint,
                                        animationsOn = animationsOn,
                                        onClick = { onThemeChange("dynamic") }
                                    )
                                    ExpressiveChip(
                                        label = "Wallpaper Light",
                                        selected = themeMode == "dynamic_light",
                                        selectedColor = p.mint,
                                        selectedContentColor = p.onMint,
                                        animationsOn = animationsOn,
                                        onClick = { onThemeChange("dynamic_light") }
                                    )
                                    ExpressiveChip(
                                        label = "Wallpaper Dark",
                                        selected = themeMode == "dynamic_dark",
                                        selectedColor = p.mint,
                                        selectedContentColor = p.onMint,
                                        animationsOn = animationsOn,
                                        onClick = { onThemeChange("dynamic_dark") }
                                    )
                                }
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Custom accent color", style = MaterialTheme.typography.titleSmall, color = p.text)
                                ExpressiveChip(
                                    label = "Sunflower Gold",
                                    selected = kotlin.math.abs(customHue - 44f) < 6f &&
                                        (themeMode == "custom_light" || themeMode == "custom_dark"),
                                    selectedColor = Color(0xFFFFCA3A),
                                    selectedContentColor = Color(0xFF2B1B04),
                                    animationsOn = animationsOn,
                                    onClick = {
                                        onCustomHueChange(44f)
                                        if (themeMode != "custom_light" && themeMode != "custom_dark") {
                                            onThemeChange("custom_dark")
                                        }
                                    }
                                )
                            }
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

        SectionLabel("GAMEPLAY & FEEDBACK")

        Surface(
            shape = expressiveCardShape(1),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ExpressiveSwitchRow(
                    title = "Battery saver",
                    subtitle = "Turns off animations, sound, and haptics at once & caps 60 FPS",
                    checked = batterySaverPreference,
                    animationsOn = animationsOn,
                    containerColor = Color.Transparent,
                    onCheckedChange = onBatterySaverChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                ExpressiveSwitchRow(
                    title = "3D visual effects · BETA",
                    subtitle = if (batterySaverPreference) {
                        "Beta · Paused while Battery Saver is active (2D mode)"
                    } else {
                        "Beta · May not work properly on all devices. Switch back to 2D anytime."
                    },
                    checked = visual3dPreference && !batterySaverPreference,
                    animationsOn = animationsOn,
                    enabled = !batterySaverPreference,
                    containerColor = Color.Transparent,
                    onCheckedChange = onVisual3dChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                ExpressiveSwitchRow(
                    title = "Animations",
                    subtitle = if (batterySaverPreference) {
                        "Turned off while Battery saver is on"
                    } else {
                        "Respects your device's reduced motion setting"
                    },
                    checked = !batterySaverPreference && animationsPreference,
                    animationsOn = animationsOn,
                    enabled = !batterySaverPreference,
                    containerColor = Color.Transparent,
                    onCheckedChange = onAnimationsChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                ExpressiveSwitchRow(
                    title = "Sound effects",
                    subtitle = if (batterySaverPreference) {
                        "Turned off while Battery saver is on"
                    } else {
                        "Subtle audio feedback on spins and reveals"
                    },
                    checked = !batterySaverPreference && soundEffectsPreference,
                    animationsOn = animationsOn,
                    enabled = !batterySaverPreference,
                    containerColor = Color.Transparent,
                    onCheckedChange = onSoundEffectsChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                ExpressiveSwitchRow(
                    title = "Haptic buzz",
                    subtitle = if (batterySaverPreference) {
                        "Turned off while Battery saver is on"
                    } else {
                        "Tactile taps, wheel ticks, and win pulse"
                    },
                    checked = !batterySaverPreference && hapticsPreference,
                    animationsOn = animationsOn,
                    enabled = !batterySaverPreference,
                    containerColor = Color.Transparent,
                    onCheckedChange = onHapticsChange
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg)
                        .height(1.dp)
                        .background(p.outline.copy(alpha = 0.16f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Frame rate", style = MaterialTheme.typography.titleSmall, color = p.text)
                        Text(
                            text = when {
                                batterySaverPreference -> "60 FPS (Battery saver)"
                                preferredFps == 0 -> "Auto"
                                else -> "$preferredFps FPS"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.accentText
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        listOf(0 to "Auto", 60 to "60 FPS", 90 to "90 FPS", 120 to "120 FPS").forEach { (fps, label) ->
                            val isSelected = if (batterySaverPreference) fps == 60 else preferredFps == fps
                            ExpressiveChip(
                                label = label,
                                selected = isSelected,
                                selectedColor = if (batterySaverPreference) p.surfaceHighest else p.mint,
                                selectedContentColor = if (batterySaverPreference) p.textMuted else p.onMint,
                                animationsOn = animationsOn,
                                onClick = {
                                    if (!batterySaverPreference) {
                                        onPreferredFpsChange(fps)
                                    }
                                }
                            )
                        }
                    }
                    Text(
                        text = if (batterySaverPreference) {
                            "Capped to 60 FPS while Battery saver is active · Panel supports ${panelRates.joinToString(", ")} Hz"
                        } else {
                            "Requests your preferred display refresh rate · Panel supports ${panelRates.joinToString(", ")} Hz"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }
            }
        }

        SectionLabel("APP UPDATES")

        Surface(
            shape = expressiveCardShape(2),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarSmall)
                            .clip(FakeFrameShapes.pill)
                            .background(p.surfaceHigh)
                    ) {
                        UpdateArrowIcon(tint = p.successText, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("FakeFrames Party Updates", style = MaterialTheme.typography.titleMedium, color = p.text)
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                    Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.onLemon,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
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
                if (updateState.neverMentionUpdates) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ExpressiveTextAction(
                            label = "Show update popups again",
                            color = p.accentText,
                            onClick = onResumeUpdateReminders
                        )
                    }
                }
            }
        }

        SectionLabel("FEEDBACK")

        Surface(
            shape = expressiveCardShape(0),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarSmall)
                            .clip(FakeFrameShapes.pill)
                            .background(p.surfaceHigh)
                    ) {
                        FeedbackBubbleIcon(tint = p.accentText, modifier = Modifier.size(18.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Send feedback or bug reports", style = MaterialTheme.typography.titleMedium, color = p.text)
                        Text(
                            text = "Report glitches or suggest new party ideas with optional screenshots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    ExpressiveSecondaryButton(
                        label = "Request feature",
                        containerColor = p.sky,
                        contentColor = p.onSky,
                        animationsOn = animationsOn,
                        onClick = { onOpenFeedback(FeedbackKind.FEATURE) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveSecondaryButton(
                        label = "Report bug",
                        containerColor = p.pink,
                        contentColor = p.onPink,
                        animationsOn = animationsOn,
                        onClick = { onOpenFeedback(FeedbackKind.BUG) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        CreatorLogoBadge(animationsOn = animationsOn)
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
        shape = FakeFrameShapes.card,
        color = p.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.weight(1f))
            FilledTonalButton(
                onClick = { feedback?.trigger(HapticEvent.TAP); onChange(value - 1) },
                enabled = enabled && value > min,
                modifier = Modifier
                    .size(SizeTokens.minTouchTarget)
                    .semantics { contentDescription = "Decrease $label" },
                contentPadding = PaddingValues(0.dp)
            ) { Text("−", style = MaterialTheme.typography.titleLarge) }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = p.text,
                modifier = Modifier.padding(horizontal = Spacing.lg)
            )
            FilledTonalButton(
                onClick = { feedback?.trigger(HapticEvent.TAP); onChange(value + 1) },
                enabled = enabled && value < max,
                modifier = Modifier
                    .size(SizeTokens.minTouchTarget)
                    .semantics { contentDescription = "Increase $label" },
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
            shape = FakeFrameShapes.pill,
            border = BorderStroke(1.dp, p.outline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SizeTokens.buttonSecondaryHeight)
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
