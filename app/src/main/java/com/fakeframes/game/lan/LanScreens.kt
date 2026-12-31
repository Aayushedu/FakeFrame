package com.fakeframes.game.lan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fakeframes.game.CheckmarkIcon
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.CountdownRing
import com.fakeframes.game.DevilMascotMark
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.ExpressiveTextAction
import com.fakeframes.game.EyePeekIcon
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LanguagePicker
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.LocalVisual3dEnabled
import com.fakeframes.game.ResponsiveCardStage
import com.fakeframes.game.VisualModeTogglePill
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import com.fakeframes.game.gl.FakeFrame3DProps
import com.fakeframes.game.gl.FakeFrame3DScene
import com.fakeframes.game.gl.FakeFrame3DStage
import com.fakeframes.game.LockRoomIcon
import com.fakeframes.game.MotionTokens
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ProfileFrame
import com.fakeframes.game.ProfileFramedAvatar
import com.fakeframes.game.QrCodeIcon
import com.fakeframes.game.RankedScoreRow
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.SolidPlayTriangleIcon
import com.fakeframes.game.Spacing
import com.fakeframes.game.SpeakerOrderIcon
import com.fakeframes.game.StepperRow
import com.fakeframes.game.TrashRemoveIcon
import com.fakeframes.game.WifiLanIcon
import com.fakeframes.game.WinnerBlobHero
import com.fakeframes.game.avatarShapeForIndex
import com.fakeframes.game.elasticSwipeGesture
import com.fakeframes.game.expressiveCardShape
import com.fakeframes.game.expressiveOrbGlow
import com.fakeframes.game.inkSparkleOverlay
import com.fakeframes.game.playerColorPalette
import com.fakeframes.game.pressScale
import com.fakeframes.game.supportedLanguages
import com.fakeframes.game.wordCategories
import com.fakeframes.game.wordDeck
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

// ---------------------------- Shared Helpers ----------------------------

private fun LanPlayerInfo.toPlayerSlot(): PlayerSlot = PlayerSlot(
    id = sessionPlayerId,
    name = displayName,
    colorIndex = sessionColorIndex,
    avatarIndex = avatarIndex
)

private fun formatDurationLabel(seconds: Int): String {
    val m = seconds / 60
    val rem = seconds % 60
    return if (m > 0) String.format(Locale.US, "%d:%02d", m, rem) else "${seconds}s"
}

@Composable
private fun rememberLifecycleStarted(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return started
}

@Composable
private fun LocalNetworkStatusBanner(
    health: LocalNetworkHealth,
    ipAddress: String?,
    onRefresh: () -> Unit,
    animationsOn: Boolean
) {
    val p = LocalFakeFramePalette.current
    val accent = if (health.okForLan) p.successText else p.dangerText
    Surface(
        shape = FakeFrameShapes.medium,
        color = p.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(SizeTokens.iconControl)
                    .clip(FakeFrameShapes.pill)
                    .background(accent.copy(alpha = 0.14f))
            ) {
                WifiLanIcon(tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (ipAddress != null) "${health.headline} · $ipAddress" else health.headline,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
                Text(
                    text = health.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }
            ExpressiveTextAction(
                label = "Refresh",
                color = p.accentText,
                onClick = onRefresh
            )
        }
    }
}

// ---------------------------- Host Setup Screen ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HostLanSetupScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestEditProfile: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val lan = s.lanSession

    var roomName by rememberSaveable {
        mutableStateOf("${s.localProfile.displayName}'s Room".take(24))
    }
    var selectedMode by rememberSaveable { mutableStateOf(LanModeId.MOVIE_IMPOSTOR.id) }
    var discussionSec by rememberSaveable { mutableIntStateOf(90) }
    var impostorCount by rememberSaveable { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        lan.inspectLocalNetwork()
    }

    val initialSettings = remember(selectedMode, discussionSec, impostorCount, s.language, s.releaseDecade, s.popularityTier, s.wordCategory, s.wordHint) {
        LanLobbySettings(
            modeId = LanModeId.fromId(selectedMode),
            impostorCount = impostorCount,
            discussionSeconds = discussionSec,
            language = s.language,
            releaseDecade = s.releaseDecade,
            popularityTier = s.popularityTier,
            allowCharacters = false,
            wordCategory = s.wordCategory,
            wordHint = s.wordHint
        )
    }

    PinnedScreenScaffold(
        bottomBar = {
            ExpressivePrimaryButton(
                label = if (lan.busyAction) "Opening room…" else "Create LAN Room",
                containerColor = p.coral,
                contentColor = p.onCoral,
                enabled = !lan.busyAction && roomName.trim().isNotEmpty(),
                animationsOn = animationsOn,
                leadingIcon = { WifiLanIcon(tint = p.onCoral, modifier = Modifier.size(18.dp)) },
                onClick = {
                    feedback?.trigger(HapticEvent.CONFIRM)
                    lan.createAndHostRoom(
                        roomName = roomName,
                        initialSettings = initialSettings,
                        onReady = { s.navigateTo("lan_lobby") }
                    )
                }
            )
        }
    ) {
        ScreenHeader(
            title = "Host LAN Room",
            backDescription = "Back to Home",
            onBack = { s.navigateTo("home") }
        )

        LocalNetworkStatusBanner(
            health = lan.hostAddressInfo.first,
            ipAddress = lan.hostAddressInfo.second,
            onRefresh = { lan.inspectLocalNetwork() },
            animationsOn = animationsOn
        )

        SectionLabel("HOST IDENTITY")
        Surface(
            shape = expressiveCardShape(0),
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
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
                        Text(s.localProfile.displayName, style = MaterialTheme.typography.titleMedium, color = p.text)
                        Text("Hosting with your profile badge", style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                    }
                    ExpressiveChip(
                        label = "Edit",
                        selected = false,
                        selectedColor = p.lemon,
                        selectedContentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = onRequestEditProfile
                    )
                }

                TextField(
                    value = roomName,
                    onValueChange = { roomName = it.take(24) },
                    label = { Text("Room name", color = p.textMuted) },
                    singleLine = true,
                    shape = FakeFrameShapes.medium,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = p.surfaceHigh,
                        unfocusedContainerColor = p.surfaceHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SectionLabel("STARTING GAME MODE")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            LanModeId.entries.forEach { mode ->
                ExpressiveChip(
                    label = mode.title,
                    selected = selectedMode == mode.id,
                    selectedColor = p.lemon,
                    selectedContentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = { selectedMode = mode.id }
                )
            }
        }

        SectionLabel("DISCUSSION TIMER")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            listOf(60, 90, 120, 150).forEach { sec ->
                ExpressiveChip(
                    label = formatDurationLabel(sec),
                    selected = discussionSec == sec,
                    selectedColor = p.mint,
                    selectedContentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = { discussionSec = sec }
                )
            }
        }

        StepperRow(
            label = "Impostors",
            value = impostorCount,
            min = 1,
            max = 3,
            animationsOn = animationsOn
        ) { impostorCount = it }

        if (lan.statusBanner.isNotBlank()) {
            Surface(
                shape = FakeFrameShapes.medium,
                color = p.surfaceHighest,
                border = BorderStroke(1.dp, p.dangerText)
            ) {
                Text(
                    text = lan.statusBanner,
                    color = p.dangerText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(Spacing.md)
                )
            }
        }

        Text(
            text = "TLS encrypted socket + fresh 6-digit pairing PIN · Movie titles stay strictly on the host for crew only.",
            style = MaterialTheme.typography.bodySmall,
            color = p.textMuted
        )
    }
}

// ---------------------------- Join LAN Screen ----------------------------

@Composable
fun JoinLanScreen(
    s: GameState,
    animationsOn: Boolean
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val ctx = LocalContext.current
    val lan = s.lanSession

    var activeTab by rememberSaveable { mutableStateOf("nearby") } // nearby | qr | manual
    var manualIp by rememberSaveable { mutableStateOf("") }
    var manualPort by rememberSaveable { mutableStateOf("") }
    var manualPin by rememberSaveable { mutableStateOf("") }
    var selectedNearbyRoom by remember { mutableStateOf<DiscoveredLanRoom?>(null) }
    var nearbyPin by remember { mutableStateOf("") }
    var qrConsumed by remember { mutableStateOf(false) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) {
            lan.statusBanner = "Camera access declined. Use Nearby Rooms or Manual IP instead."
        }
    }

    LaunchedEffect(Unit) {
        lan.startDiscovery()
    }
    DisposableEffect(Unit) {
        onDispose { lan.stopDiscovery() }
    }

    if (selectedNearbyRoom != null) {
        val target = selectedNearbyRoom!!
        AlertDialog(
            onDismissRequest = { selectedNearbyRoom = null },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Enter 6-digit room PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Text(
                        text = "Joining ${target.roomName} hosted by ${target.hostName}. Check the host's screen for the pairing PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                    TextField(
                        value = nearbyPin,
                        onValueChange = { nearbyPin = it.filter { ch -> ch.isDigit() }.take(8) },
                        placeholder = { Text("e.g. 482910", color = p.textMuted) },
                        singleLine = true,
                        shape = FakeFrameShapes.medium,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = p.surfaceHigh,
                            unfocusedContainerColor = p.surfaceHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = p.text,
                            unfocusedTextColor = p.text
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Join Room",
                    color = p.accentText,
                    onClick = {
                        val pin = nearbyPin
                        selectedNearbyRoom = null
                        lan.joinManual(
                            hostIp = target.hostIp,
                            port = target.port,
                            pin = pin,
                            roomId = target.roomId,
                            expectedCertSha256 = null,
                            onSuccessNavigate = { s.navigateTo("lan_lobby") }
                        )
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.textMuted,
                    onClick = { selectedNearbyRoom = null }
                )
            }
        )
    }

    PinnedScreenScaffold(
        bottomBar = {
            if (activeTab == "manual") {
                ExpressivePrimaryButton(
                    label = if (lan.manualJoinConnecting) "Connecting…" else "Connect to Room",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = !lan.manualJoinConnecting && manualIp.isNotBlank() && manualPin.length >= 4,
                    animationsOn = animationsOn,
                    onClick = {
                        val pNum = manualPort.trim().toIntOrNull() ?: 0
                        lan.joinManual(
                            hostIp = manualIp,
                            port = pNum,
                            pin = manualPin,
                            onSuccessNavigate = { s.navigateTo("lan_lobby") }
                        )
                    }
                )
            } else if (activeTab == "nearby") {
                ExpressivePrimaryButton(
                    label = "Refresh Nearby Rooms",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = { lan.startDiscovery() }
                )
            }
        }
    ) {
        ScreenHeader(
            title = "Join LAN Room",
            backDescription = "Back to Home",
            onBack = {
                lan.stopDiscovery()
                s.navigateTo("home")
            }
        )

        LocalNetworkStatusBanner(
            health = lan.hostAddressInfo.first,
            ipAddress = lan.hostAddressInfo.second,
            onRefresh = { lan.inspectLocalNetwork() },
            animationsOn = animationsOn
        )

        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                listOf("nearby" to "Nearby", "qr" to "Scan QR", "manual" to "Manual IP").forEach { (id, label) ->
                    val sel = activeTab == id
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SizeTokens.minTouchTarget)
                            .pressScale(interaction, animationsOn)
                            .clip(FakeFrameShapes.pill)
                            .background(if (sel) p.lemon else Color.Transparent)
                            .clickable(
                                interactionSource = interaction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                                role = Role.Tab
                            ) {
                                feedback?.trigger(HapticEvent.TAP)
                                activeTab = id
                                qrConsumed = false
                                lan.statusBanner = ""
                            }
                    ) {
                        Text(
                            text = label,
                            color = if (sel) p.onLemon else p.textMuted,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (lan.statusBanner.isNotBlank()) {
            Surface(
                shape = FakeFrameShapes.medium,
                color = p.surfaceHighest,
                border = BorderStroke(1.dp, p.dangerText),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lan.statusBanner,
                    color = p.dangerText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(Spacing.md)
                )
            }
        }

        when (activeTab) {
            "nearby" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("NEARBY ROOMS")
                    Text(
                        text = lan.discoveryStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }

                if (lan.discoveredRooms.isEmpty()) {
                    Surface(
                        shape = expressiveCardShape(1),
                        color = p.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(
                                text = "Listening for local rooms…",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text
                            )
                            Text(
                                text = "Make sure your friend already created a LAN room on the same Wi-Fi or mobile hotspot, or tap Scan QR / Manual IP above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        lan.discoveredRooms.forEachIndexed { idx, room ->
                            ExpressiveHeroCard(
                                cornerIndex = idx,
                                containerColor = p.surface,
                                blobColor = p.surfaceHigh,
                                animationsOn = animationsOn,
                                onClick = if (!room.isLocked && room.protocolVersion == LAN_PROTOCOL_VERSION) {
                                    {
                                        nearbyPin = ""
                                        selectedNearbyRoom = room
                                    }
                                } else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = p.text)
                                        Text(
                                            text = "Host: ${room.hostName} · ${room.selectedGameTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textMuted
                                        )
                                        Text(
                                            text = "${room.connectedCount}/${room.maxPlayers} players · ${room.hostIp}:${room.port}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = p.accentText
                                        )
                                    }
                                    if (room.protocolVersion != LAN_PROTOCOL_VERSION) {
                                        Surface(shape = FakeFrameShapes.pill, color = p.surfaceHighest) {
                                            Text(
                                                "Update needed",
                                                color = p.dangerText,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                            )
                                        }
                                    } else if (room.isLocked) {
                                        Surface(shape = FakeFrameShapes.pill, color = p.surfaceHighest) {
                                            Text(
                                                "Locked",
                                                color = p.textMuted,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                            )
                                        }
                                    } else {
                                        Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                                            Text(
                                                "Join",
                                                color = p.onMint,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs + 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "qr" -> {
                SectionLabel("OFFLINE CAMERA SCANNER")
                Surface(
                    shape = expressiveCardShape(2),
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!hasCameraPerm) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(FakeFrameShapes.card)
                                    .background(p.surfaceHigh)
                            ) {
                                QrCodeIcon(tint = p.accentText, modifier = Modifier.size(38.dp))
                            }
                            Text(
                                text = "Scan the host's QR code",
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text
                            )
                            Text(
                                text = "Camera permission is only used locally to read the room QR invite. Nothing is recorded or uploaded.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                                textAlign = TextAlign.Center
                            )
                            ExpressivePrimaryButton(
                                label = "Allow Camera to Scan",
                                containerColor = p.lemon,
                                contentColor = p.onLemon,
                                animationsOn = animationsOn,
                                onClick = {
                                    cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(FakeFrameShapes.card)
                                    .border(2.dp, p.mint.copy(alpha = 0.65f), FakeFrameShapes.card)
                            ) {
                                LanQrScannerPreview(
                                    onScanned = { rawText ->
                                        if (!qrConsumed) {
                                            val ok = lan.joinFromInviteUri(rawText) {
                                                s.navigateTo("lan_lobby")
                                            }
                                            if (ok) {
                                                qrConsumed = true
                                                feedback?.trigger(HapticEvent.CONFIRM)
                                            }
                                        }
                                    },
                                    onError = { err -> lan.statusBanner = err },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "Point your camera at the QR code on the host phone (tap QR on host to enlarge it).",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            else -> {
                SectionLabel("MANUAL IP CONNECTION")
                Surface(
                    shape = expressiveCardShape(0),
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        TextField(
                            value = manualIp,
                            onValueChange = { manualIp = it.trim().take(48) },
                            label = { Text("Host IP address", color = p.textMuted) },
                            placeholder = { Text("e.g. 192.168.43.1", color = p.textMuted) },
                            singleLine = true,
                            shape = FakeFrameShapes.medium,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = p.surfaceHigh,
                                unfocusedContainerColor = p.surfaceHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            TextField(
                                value = manualPort,
                                onValueChange = { manualPort = it.filter { ch -> ch.isDigit() }.take(5) },
                                label = { Text("Port", color = p.textMuted) },
                                placeholder = { Text("e.g. 42015", color = p.textMuted) },
                                singleLine = true,
                                shape = FakeFrameShapes.medium,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = p.surfaceHigh,
                                    unfocusedContainerColor = p.surfaceHigh,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = p.text,
                                    unfocusedTextColor = p.text
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            TextField(
                                value = manualPin,
                                onValueChange = { manualPin = it.filter { ch -> ch.isDigit() }.take(8) },
                                label = { Text("6-digit PIN", color = p.textMuted) },
                                placeholder = { Text("123456", color = p.textMuted) },
                                singleLine = true,
                                shape = FakeFrameShapes.medium,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = p.surfaceHigh,
                                    unfocusedContainerColor = p.surfaceHigh,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = p.text,
                                    unfocusedTextColor = p.text
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Note: Manual PIN verify checks room identity cleanly even when router mDNS is blocked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }
            }
        }

        Surface(
            shape = FakeFrameShapes.medium,
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Network tip: Some public Wi-Fi routers block phone-to-phone traffic. If connection times out, have one player open a personal hotspot (no mobile data needed).",
                style = MaterialTheme.typography.bodySmall,
                color = p.textMuted,
                modifier = Modifier.padding(Spacing.md)
            )
        }
    }
}

// ---------------------------- LAN Lobby Screen ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanLobbyScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val lan = s.lanSession
    val snap = lan.snapshot

    LaunchedEffect(snap?.phase) {
        val ph = snap?.phase
        if (ph != null && ph != LanPhase.LOBBY && ph != LanPhase.ENDED) {
            s.navigateTo("lan_game")
        }
    }

    if (snap == null) {
        PinnedScreenScaffold {
            ScreenHeader(title = "LAN Lobby", isClose = true, onBack = onRequestLeave)
            Text("Connecting to room…", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
        }
        return
    }

    val isHost = lan.roleMode == LanRoleMode.HOST
    val localMember = snap.members.firstOrNull { it.sessionPlayerId == lan.localSessionId }
    val activeCount = snap.members.count { it.connectionStatus != "disconnected" }
    val minRequired = snap.settings.modeId.minPlayers

    var showEnlargedQr by remember { mutableStateOf(false) }
    var kickCandidate by remember { mutableStateOf<LanPlayerInfo?>(null) }
    var confirmResetScores by remember { mutableStateOf(false) }

    if (showEnlargedQr && isHost) {
        Dialog(onDismissRequest = { showEnlargedQr = false }) {
            Surface(
                shape = FakeFrameShapes.card,
                color = Color.White,
                border = BorderStroke(2.dp, p.lemon),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text(
                        text = snap.roomName,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1A1033),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Scan from another phone using Join → Scan QR",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF4A3D6E),
                        textAlign = TextAlign.Center
                    )
                    lan.qrBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Enlarged room QR code",
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, Color(0xFFE3DDF5), RoundedCornerShape(16.dp))
                        )
                    }
                    Surface(
                        shape = FakeFrameShapes.pill,
                        color = Color(0xFFF3EEFF)
                    ) {
                        Text(
                            text = "${lan.hostAddressInfo.second ?: "127.0.0.1"}:${lan.hostPort} · PIN ${LanCrypto.formatPinForDisplay(lan.pairingPin)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = Color(0xFF1A1033),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                        )
                    }
                    ExpressivePrimaryButton(
                        label = "Done",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { showEnlargedQr = false }
                    )
                }
            }
        }
    }

    if (kickCandidate != null) {
        val target = kickCandidate!!
        AlertDialog(
            onDismissRequest = { kickCandidate = null },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Remove ${target.displayName}?") },
            text = { Text("Their device will be disconnected and their current session token invalidated.") },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Remove player",
                    color = p.dangerText,
                    onClick = {
                        lan.kickMember(target.sessionPlayerId)
                        kickCandidate = null
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.text,
                    onClick = { kickCandidate = null }
                )
            }
        )
    }

    if (confirmResetScores) {
        AlertDialog(
            onDismissRequest = { confirmResetScores = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Reset LAN scores?") },
            text = { Text("All connected players' room scores will return to 0 while keeping everyone in the lobby.") },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Reset scores",
                    color = p.dangerText,
                    onClick = {
                        lan.hostResetScores()
                        confirmResetScores = false
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.text,
                    onClick = { confirmResetScores = false }
                )
            }
        )
    }

    PinnedScreenScaffold(
        bottomBar = {
            if (isHost) {
                val roundInProgress = snap.phase !in setOf(LanPhase.LOBBY, LanPhase.RESULTS, LanPhase.ENDED)
                val canStart = activeCount >= minRequired &&
                    !lan.busyAction &&
                    (snap.settings.modeId == LanModeId.WORD_IMPOSTOR || snap.settings.playablePoolCount > 0)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    if (roundInProgress) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            ExpressiveSecondaryButton(
                                label = "End Round",
                                containerColor = p.surfaceHigh,
                                contentColor = p.dangerText,
                                animationsOn = animationsOn,
                                onClick = { lan.hostReturnToLobby() },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePrimaryButton(
                                label = "Resume Round",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = { s.navigateTo("lan_game") },
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            ExpressiveSecondaryButton(
                                label = if (snap.isLocked) "Unlock Room" else "Lock Room",
                                containerColor = p.surfaceHigh,
                                contentColor = p.text,
                                animationsOn = animationsOn,
                                onClick = { lan.toggleRoomLock() },
                                modifier = Modifier.weight(1f)
                            )
                            ExpressivePrimaryButton(
                                label = if (lan.busyAction) "Starting…" else "Start Game",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                enabled = canStart,
                                animationsOn = animationsOn,
                                leadingIcon = { SolidPlayTriangleIcon(tint = p.onCoral, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    feedback?.trigger(HapticEvent.CONFIRM)
                                    lan.startHostRound()
                                },
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                    }
                }
            } else {
                val amReady = localMember?.isReady == true
                ExpressivePrimaryButton(
                    label = if (amReady) "Ready · Waiting for Host" else "I'm Ready",
                    containerColor = if (amReady) p.mint else p.lemon,
                    contentColor = if (amReady) p.onMint else p.onLemon,
                    animationsOn = animationsOn,
                    onClick = {
                        feedback?.trigger(HapticEvent.SELECT)
                        lan.setClientLobbyReady(!amReady)
                    }
                )
            }
        }
    ) {
        ScreenHeader(
            title = snap.roomName,
            backDescription = if (isHost) "Close room" else "Leave room",
            isClose = true,
            onBack = onRequestLeave,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    VisualModeTogglePill()
                    Surface(
                        shape = FakeFrameShapes.pill,
                        color = if (snap.isLocked) p.coral.copy(alpha = 0.2f) else p.surface
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        ) {
                            LockRoomIcon(
                                tint = if (snap.isLocked) p.dangerText else p.successText,
                                locked = snap.isLocked,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (snap.isLocked) "Locked" else "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (snap.isLocked) p.dangerText else p.successText
                            )
                        }
                    }
                }
            }
        )

        if (isHost) {
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                border = BorderStroke(1.dp, p.lemon.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    val qrBmp = lan.qrBitmap
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        onClick = {
                            if (qrBmp != null) {
                                feedback?.trigger(HapticEvent.TAP)
                                showEnlargedQr = true
                            }
                        },
                        modifier = Modifier.size(86.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            if (qrBmp != null) {
                                Image(
                                    bitmap = qrBmp.asImageBitmap(),
                                    contentDescription = "Room invite QR code. Tap to enlarge",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                QrCodeIcon(tint = Color(0xFF1A1033), modifier = Modifier.size(44.dp))
                            }
                        }
                    }

                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("INVITE FRIENDS", style = MaterialTheme.typography.labelSmall, color = p.accentText)
                        Text(
                            text = "PIN: ${LanCrypto.formatPinForDisplay(lan.pairingPin)}",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = p.text,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${lan.hostAddressInfo.second ?: "127.0.0.1"}:${lan.hostPort}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = p.textMuted
                        )
                        Text(
                            text = "Tap QR to enlarge",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.coral
                        )
                    }
                    FakeFrame3DStage(
                        props = FakeFrame3DProps(
                            scene = FakeFrame3DScene.LAN_RADAR,
                            countA = snap.members.size,
                            primaryBool = snap.isLocked
                        ),
                        interactiveDrag = false,
                        showToggle = false,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        fallback2D = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                WifiLanIcon(tint = p.mint, modifier = Modifier.size(34.dp))
                            }
                        }
                    )
                }
            }
        }

        SectionLabel("GAME SETUP · ${snap.settings.modeId.title.uppercase()}")
        if (isHost) {
            Surface(
                shape = FakeFrameShapes.card,
                color = p.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        LanModeId.entries.forEach { m ->
                            ExpressiveChip(
                                label = m.title,
                                selected = snap.settings.modeId == m,
                                selectedColor = p.lemon,
                                selectedContentColor = p.onLemon,
                                animationsOn = animationsOn,
                                onClick = { lan.updateHostSettings(snap.settings.copy(modeId = m)) }
                            )
                        }
                    }

                    StepperRow(
                        label = "Impostors",
                        value = snap.settings.impostorCount,
                        min = 1,
                        max = ((activeCount.coerceAtLeast(3) - 1) / 2).coerceAtLeast(1),
                        animationsOn = animationsOn
                    ) { count ->
                        lan.updateHostSettings(snap.settings.copy(impostorCount = count))
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        listOf(60, 90, 120, 150).forEach { sec ->
                            ExpressiveChip(
                                label = "Discuss ${formatDurationLabel(sec)}",
                                selected = snap.settings.discussionSeconds == sec,
                                selectedColor = p.mint,
                                selectedContentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = { lan.updateHostSettings(snap.settings.copy(discussionSeconds = sec)) }
                            )
                        }
                    }

                    if (snap.settings.modeId == LanModeId.WORD_IMPOSTOR) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            wordCategories.forEach { cat ->
                                ExpressiveChip(
                                    label = cat,
                                    selected = snap.settings.wordCategory == cat,
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { lan.updateHostSettings(snap.settings.copy(wordCategory = cat)) }
                                )
                            }
                        }
                        ExpressiveSwitchRow(
                            title = "Hint for impostor",
                            subtitle = "Give impostors the broad word category",
                            checked = snap.settings.wordHint,
                            animationsOn = animationsOn,
                            onCheckedChange = { lan.updateHostSettings(snap.settings.copy(wordHint = it)) }
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            listOf(
                                0 to "Any year",
                                -1 to "Classics",
                                1990 to "1990s",
                                2000 to "2000s",
                                2010 to "2010s",
                                2020 to "2020s"
                            ).forEach { (dec, lbl) ->
                                ExpressiveChip(
                                    label = lbl,
                                    selected = snap.settings.releaseDecade == dec,
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { lan.updateHostSettings(snap.settings.copy(releaseDecade = dec)) }
                                )
                            }
                        }
                        LanguagePicker(
                            langs = supportedLanguages,
                            selected = snap.settings.language,
                            countFor = lan.hostLanguageCounts.takeIf { it.isNotEmpty() }?.let { counts -> { code -> counts[code] ?: 0 } }
                        ) { code ->
                            lan.updateHostSettings(snap.settings.copy(language = code))
                        }
                        Text(
                            text = if (snap.settings.playablePoolCount > 0) {
                                "${snap.settings.playablePoolCount} playable movies ready on host"
                            } else {
                                "No playable movies match current filters — pick 'Any year' or All languages."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (snap.settings.playablePoolCount > 0) p.accentText else p.dangerText
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = FakeFrameShapes.card,
                color = p.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Text(
                        text = "${snap.settings.modeId.title} · ${snap.settings.impostorCount} impostor(s) · Discuss ${formatDurationLabel(snap.settings.discussionSeconds)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.text
                    )
                    Text(
                        text = if (snap.settings.modeId == LanModeId.WORD_IMPOSTOR) {
                            "Word category: ${snap.settings.wordCategory} · Hint: ${if (snap.settings.wordHint) "On" else "Off"}"
                        } else {
                            "Host controls movie filters · ${snap.settings.playablePoolCount} eligible movies ready"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                }
            }
        }

        if (lan.statusBanner.isNotBlank()) {
            Surface(
                shape = FakeFrameShapes.medium,
                color = p.surfaceHighest,
                border = BorderStroke(1.dp, p.dangerText),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lan.statusBanner,
                    color = p.dangerText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(Spacing.md)
                )
            }
        }

        if (activeCount < minRequired) {
            Text(
                text = "Waiting for at least $minRequired players to join ($activeCount/$minRequired connected).",
                style = MaterialTheme.typography.bodySmall,
                color = p.accentText
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("PLAYERS IN ROOM · ${snap.members.size}/${snap.settings.modeId.maxPlayers}")
            if (isHost && snap.members.any { it.score > 0 }) {
                ExpressiveTextAction(
                    label = "Reset scores",
                    color = p.dangerText,
                    onClick = { confirmResetScores = true }
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            snap.members.forEach { member ->
                val isSelf = member.sessionPlayerId == lan.localSessionId
                val frame = ProfileFrame.fromId(member.frameId)
                Surface(
                    shape = FakeFrameShapes.card,
                    color = if (isSelf) p.surfaceHigh else p.surface,
                    border = if (isSelf) BorderStroke(1.dp, p.lemon.copy(alpha = 0.55f)) else null,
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
                            name = member.displayName,
                            avatarIndex = member.avatarIndex,
                            colorIndex = member.sessionColorIndex,
                            frame = frame,
                            size = SizeTokens.avatarDefault,
                            animationsOn = animationsOn
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isSelf) "${member.displayName} (You)" else member.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaParts = buildList {
                                if (member.isHost) add("Host")
                                if (member.connectionStatus != "connected") add(member.connectionStatus.replaceFirstChar { it.uppercase() })
                                if (member.colorAdjusted) add("Color adjusted")
                                if (member.score > 0) add("${member.score} pts")
                            }
                            if (metaParts.isNotEmpty()) {
                                Text(
                                    text = metaParts.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                            }
                        }
                        if (member.isReady || member.isHost) {
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = if (member.isHost) p.lemon else p.mint
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                ) {
                                    if (!member.isHost) {
                                        CheckmarkIcon(tint = p.onMint, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = if (member.isHost) "HOST" else "READY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (member.isHost) p.onLemon else p.onMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text("Waiting", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                        }
                        if (isHost && !member.isHost) {
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = p.surfaceHighest,
                                modifier = Modifier
                                    .size(SizeTokens.minTouchTarget)
                                    .clip(FakeFrameShapes.pill)
                                    .clickable {
                                        feedback?.trigger(HapticEvent.TAP)
                                        kickCandidate = member
                                    }
                                    .semantics { contentDescription = "Remove ${member.displayName}" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    TrashRemoveIcon(tint = p.dangerText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------- LAN Game Screen ----------------------------

@Composable
fun LanGameScreen(
    s: GameState,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val lan = s.lanSession
    val snap = lan.snapshot

    LaunchedEffect(snap?.phase) {
        if (snap?.phase == LanPhase.LOBBY) {
            s.navigateTo("lan_lobby")
        }
    }

    if (snap == null) {
        PinnedScreenScaffold {
            ScreenHeader(title = "LAN Game", isClose = true, onBack = onRequestLeave)
            Text("Syncing game state…", style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
        }
        return
    }

    val isHost = lan.roleMode == LanRoleMode.HOST

    if (lan.showMyCluesSheet && lan.privateCard != null) {
        LanMyCluesDialog(
            card = lan.privateCard!!,
            onDismiss = { lan.showMyCluesSheet = false }
        )
    }

    if (snap.phase == LanPhase.PAUSED) {
        LanPausedView(
            snap = snap,
            isHost = isHost,
            animationsOn = animationsOn,
            onResume = { lan.hostTogglePause() },
            onLeave = onRequestLeave
        )
        return
    }

    when (snap.phase) {
        LanPhase.ROLE_REVEAL -> LanRoleRevealView(
            snap = snap,
            lan = lan,
            isHost = isHost,
            animationsOn = animationsOn,
            onRequestLeave = onRequestLeave
        )

        LanPhase.SPEAKING_ORDER -> LanSpeakingOrderView(
            snap = snap,
            lan = lan,
            isHost = isHost,
            animationsOn = animationsOn,
            onRequestLeave = onRequestLeave
        )

        LanPhase.DISCUSSION -> LanDiscussionView(
            snap = snap,
            lan = lan,
            isHost = isHost,
            animationsOn = animationsOn,
            onRequestLeave = onRequestLeave
        )

        LanPhase.VOTING -> LanVotingView(
            snap = snap,
            lan = lan,
            isHost = isHost,
            animationsOn = animationsOn,
            onRequestLeave = onRequestLeave
        )

        LanPhase.RESULTS -> LanResultsView(
            snap = snap,
            lan = lan,
            isHost = isHost,
            animationsOn = animationsOn,
            onRequestLeave = onRequestLeave
        )

        else -> LanLobbyScreen(s, animationsOn, onRequestLeave)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanPrivateCardContent(
    card: LanPrivateRoleCard,
    animationsOn: Boolean,
    showBackFace: Boolean
) {
    val p = LocalFakeFramePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        when (card) {
            is LanPrivateRoleCard.MovieImpostor, is LanPrivateRoleCard.WordImpostor -> {
                val devilBounce = remember(card) { Animatable(if (animationsOn) 0f else 1f) }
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
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                    )
                }
                Text(
                    text = "You're the impostor!",
                    style = MaterialTheme.typography.displaySmall,
                    color = p.text
                )
                SectionLabel("YOUR CLUES")
                when (card) {
                    is LanPrivateRoleCard.MovieImpostor -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            listOf("Genre: ${card.genreClue}", "Actor: ${card.actorClue}").forEach { clue ->
                                Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                    Text(
                                        text = clue,
                                        color = p.text,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                                    )
                                }
                            }
                        }
                    }
                    is LanPrivateRoleCard.WordImpostor -> {
                        if (!card.categoryHint.isNullOrBlank()) {
                            Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                Text(
                                    text = "Category: ${card.categoryHint}",
                                    color = p.text,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                                )
                            }
                        } else {
                            Text(
                                text = "No hint this round. Listen carefully and blend in!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = p.accentText
                            )
                        }
                    }
                    else -> Unit
                }
                Text(
                    text = "Blend in without giving away that you don't know the secret.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }

            is LanPrivateRoleCard.MovieCrew -> {
                Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                    Text(
                        text = "SECRET MOVIE",
                        color = p.onMint,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                    )
                }
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = p.text
                )
                Text(
                    text = if (card.year.isNotBlank()) "Released ${card.year}" else "Release year unknown",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
                if (card.cast.isNotEmpty()) {
                    SectionLabel("STARRING")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        card.cast.forEach { actor ->
                            Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                                Text(
                                    text = actor,
                                    color = p.text,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                                )
                            }
                        }
                    }
                }
                if (card.directors.isNotEmpty()) {
                    SectionLabel("DIRECTOR")
                    Text(card.directors.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = p.text)
                }
                if (card.genres.isNotEmpty()) {
                    SectionLabel("GENRES")
                    Text(card.genres.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                }
            }

            is LanPrivateRoleCard.WordCrew -> {
                Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                    Text(
                        text = "SECRET WORD",
                        color = p.onMint,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                    )
                }
                Text(
                    text = card.word,
                    style = MaterialTheme.typography.displaySmall,
                    color = p.text
                )
                Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                    Text(
                        text = "Category: ${card.category}",
                        color = p.accentText,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LanRoleRevealView(
    snap: LanPublicSnapshot,
    lan: LanSessionController,
    isHost: Boolean,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val density = LocalDensity.current.density
    val card = lan.privateCard
    val isImpostor = card is LanPrivateRoleCard.MovieImpostor || card is LanPrivateRoleCard.WordImpostor
    val amReady = lan.localSessionId in snap.readySessionIds
    val activeConnected = snap.members.count { it.connectionStatus != "disconnected" }
    val started = rememberLifecycleStarted()

    val flipRotation = remember(snap.roundId) { Animatable(0f) }
    val entryProgress = remember(snap.roundId) { Animatable(if (animationsOn) 0.94f else 1f) }
    LaunchedEffect(snap.roundId) {
        if (animationsOn) {
            entryProgress.animateTo(1f, MotionTokens.bouncySpring())
        }
    }
    LaunchedEffect(lan.privateCardRevealed) {
        if (lan.privateCardRevealed) {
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
            if (animationsOn) {
                flipRotation.animateTo(0f, tween(220, easing = MotionTokens.easeFlip))
            } else {
                flipRotation.snapTo(0f)
            }
        }
    }

    val showBackFace = flipRotation.value >= 90f && card != null
    val badgePulseState: State<Float>? = if (!showBackFace && animationsOn && started) {
        val inf = rememberInfiniteTransition(label = "lanCardPulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "lanCardPulseVal"
        )
    } else null

    PinnedScreenScaffold(
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (!amReady) {
                    if (!lan.privateCardRevealed) {
                        ExpressivePrimaryButton(
                            label = if (card == null) "Receiving card…" else "Flip my secret card",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            enabled = card != null,
                            animationsOn = animationsOn,
                            onClick = { lan.privateCardRevealed = true }
                        )
                    } else {
                        ExpressivePrimaryButton(
                            label = "I saw my card · Ready",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.CONFIRM)
                                lan.privateCardRevealed = false
                                lan.markLocalRoleReady()
                            }
                        )
                    }
                } else {
                    if (isHost) {
                        ExpressivePrimaryButton(
                            label = "Show Speaking Order (${snap.readySessionIds.size}/$activeConnected ready)",
                            containerColor = p.lemon,
                            contentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { lan.hostAdvanceFromReveal() }
                        )
                    } else {
                        ExpressiveSecondaryButton(
                            label = "Waiting for players (${snap.readySessionIds.size}/$activeConnected)",
                            containerColor = p.surfaceHigh,
                            contentColor = p.text,
                            enabled = false,
                            animationsOn = animationsOn,
                            onClick = {}
                        )
                    }
                }
            }
        }
    ) {
        ScreenHeader(
            title = "Round ${snap.roundId} · Your Phone",
            isClose = true,
            backDescription = "Leave round",
            onBack = onRequestLeave,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    VisualModeTogglePill()
                    Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                        Text(
                            text = "${snap.readySessionIds.size}/$activeConnected ready",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.accentText,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                }
            }
        )

        LinearProgressIndicator(
            progress = { snap.readySessionIds.size.toFloat() / activeConnected.coerceAtLeast(1) },
            color = p.mint,
            trackColor = p.surfaceHigh,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.sm - 2.dp)
                .clip(FakeFrameShapes.pill)
        )

        if (LocalVisual3dEnabled.current) {
            val localPlayerName = snap.members.firstOrNull { it.sessionPlayerId == lan.localSessionId }?.displayName ?: "You"
            val cardProps = when (val c = card) {
                is LanPrivateRoleCard.MovieCrew -> FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = showBackFace,
                    secondaryBool = false,
                    labelA = localPlayerName,
                    labelB = if (showBackFace) c.title else "",
                    actionTick = snap.roundId,
                    cardFrontBadge = if (amReady) "Card locked · Hidden" else "Only on your screen",
                    cardFrontBody = if (amReady) {
                        "Once everyone confirms, clockwise speaking order will pop up on every phone."
                    } else {
                        "Tap or flip to view your private card."
                    },
                    cardBadge = if (showBackFace) "SECRET MOVIE" else "",
                    cardTitle = if (showBackFace) c.title else "",
                    cardActors = if (showBackFace) c.cast else emptyList(),
                    cardDirectors = if (showBackFace) c.directors else emptyList(),
                    cardYear = if (showBackFace) c.year else "",
                    cardGenres = if (showBackFace) c.genres else emptyList()
                )
                is LanPrivateRoleCard.WordCrew -> FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = showBackFace,
                    secondaryBool = false,
                    labelA = localPlayerName,
                    labelB = if (showBackFace) c.word else "",
                    actionTick = snap.roundId,
                    cardFrontBadge = if (amReady) "Card locked · Hidden" else "Only on your screen",
                    cardFrontBody = if (amReady) {
                        "Once everyone confirms, clockwise speaking order will pop up on every phone."
                    } else {
                        "Tap or flip to view your private card."
                    },
                    cardBadge = if (showBackFace) "SECRET WORD" else "",
                    cardTitle = if (showBackFace) c.word else "",
                    cardSubtitle = if (showBackFace) "Category: ${c.category}" else ""
                )
                is LanPrivateRoleCard.MovieImpostor -> FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = showBackFace,
                    secondaryBool = showBackFace,
                    labelA = localPlayerName,
                    actionTick = snap.roundId,
                    cardFrontBadge = if (amReady) "Card locked · Hidden" else "Only on your screen",
                    cardFrontBody = if (amReady) {
                        "Once everyone confirms, clockwise speaking order will pop up on every phone."
                    } else {
                        "Tap or flip to view your private card."
                    },
                    cardBadge = if (showBackFace) "IMPOSTOR" else "",
                    cardTitle = if (showBackFace) "You're the impostor!" else "",
                    cardClues = if (showBackFace) listOf("Genre: ${c.genreClue}", "Actor: ${c.actorClue}") else emptyList(),
                    cardFooter = if (showBackFace) "Blend in without giving away that you don't know the secret." else ""
                )
                is LanPrivateRoleCard.WordImpostor -> FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = showBackFace,
                    secondaryBool = showBackFace,
                    labelA = localPlayerName,
                    actionTick = snap.roundId,
                    cardFrontBadge = if (amReady) "Card locked · Hidden" else "Only on your screen",
                    cardFrontBody = if (amReady) {
                        "Once everyone confirms, clockwise speaking order will pop up on every phone."
                    } else {
                        "Tap or flip to view your private card."
                    },
                    cardBadge = if (showBackFace) "IMPOSTOR" else "",
                    cardTitle = if (showBackFace) "You're the impostor!" else "",
                    cardClues = if (showBackFace && !c.categoryHint.isNullOrBlank()) listOf("Category: ${c.categoryHint}") else emptyList(),
                    cardSubtitle = if (showBackFace && c.categoryHint.isNullOrBlank()) "No hint this round. Listen carefully and blend in!" else "",
                    cardFooter = if (showBackFace) "Blend in without giving away that you don't know the secret." else ""
                )
                null -> FakeFrame3DProps(
                    scene = FakeFrame3DScene.CARD,
                    primaryBool = false,
                    secondaryBool = false,
                    labelA = localPlayerName,
                    cardFrontBadge = "Receiving card…",
                    cardFrontBody = "Waiting for host to deal your private role."
                )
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
                    onClick = if (card != null && !amReady) {
                        { lan.privateCardRevealed = !lan.privateCardRevealed }
                    } else null,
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
                    enabled = card != null && !amReady,
                    animationsOn = animationsOn,
                    onSwipeRight = { lan.privateCardRevealed = !lan.privateCardRevealed },
                    onSwipeLeft = { lan.privateCardRevealed = !lan.privateCardRevealed }
                )
                .inkSparkleOverlay(
                    color = if (isImpostor) p.pink else p.lemon,
                    triggerKey = lan.privateCardRevealed,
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
                    cornerIndex = lan.localSessionId,
                    containerColor = p.surfaceHigh,
                    blobColor = p.surfaceHighest,
                    animationsOn = animationsOn,
                    onClick = if (card != null && !amReady) {
                        { lan.privateCardRevealed = true }
                    } else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = if (amReady) p.mint else p.lemon,
                            modifier = Modifier.graphicsLayer {
                                val bp = badgePulseState?.value ?: 1f
                                scaleX = bp
                                scaleY = bp
                            }
                        ) {
                            Text(
                                text = if (amReady) "Card locked · Hidden" else "Only on your screen",
                                color = if (amReady) p.onMint else p.onLemon,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                            )
                        }
                        Text(
                            text = if (amReady) {
                                "You're ready! Keep an eye on the table."
                            } else {
                                "Tap or flip to view your private card."
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text
                        )
                        Text(
                            text = if (amReady) {
                                "Once everyone confirms, clockwise speaking order will pop up on every phone."
                            } else {
                                "If you need to re-check it during discussion, tap My Clues."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted
                        )
                    }
                }
            } else {
                ExpressiveHeroCard(
                    cornerIndex = if (isImpostor) 3 else 0,
                    containerColor = if (isImpostor) p.surfaceHighest else p.surfaceHigh,
                    blobColor = if (isImpostor) p.pink else p.mint,
                    animationsOn = animationsOn
                ) {
                    card?.let { safeCard ->
                        LanPrivateCardContent(card = safeCard, animationsOn = animationsOn, showBackFace = true)
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun LanSpeakingOrderView(
    snap: LanPublicSnapshot,
    lan: LanSessionController,
    isHost: Boolean,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val started = rememberLifecycleStarted()
    val orderedMembers = remember(snap.speakingOrderSessionIds, snap.members) {
        val byId = snap.members.associateBy { it.sessionPlayerId }
        snap.speakingOrderSessionIds.mapNotNull { byId[it] }
    }
    val starter = orderedMembers.firstOrNull()
    val showPopup = lan.speakingOrderDismissedRound != snap.roundId

    val enterScale = remember(snap.roundId) { Animatable(if (animationsOn) 0.86f else 1f) }
    LaunchedEffect(snap.roundId) {
        feedback?.trigger(HapticEvent.CONFIRM)
        if (animationsOn) {
            enterScale.animateTo(1f, MotionTokens.bouncySpring())
        }
    }
    val iconSpinState: State<Float>? = if (animationsOn && started) {
        val inf = rememberInfiniteTransition(label = "clockwiseSpin")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "clockwiseRot"
        )
    } else null

    // Discussion screen renders behind so tapping "Got it" reveals the table cleanly
    LanDiscussionView(
        snap = snap,
        lan = lan,
        isHost = isHost,
        animationsOn = animationsOn,
        onRequestLeave = onRequestLeave
    )

    if (showPopup) {
        Dialog(
            onDismissRequest = { lan.speakingOrderDismissedRound = snap.roundId }
        ) {
            Surface(
                shape = expressiveCardShape(2),
                color = p.surface,
                border = BorderStroke(2.dp, p.mint),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = enterScale.value
                        scaleY = enterScale.value
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(p.mint.copy(alpha = 0.16f))
                            .graphicsLayer { rotationZ = iconSpinState?.value ?: 0f }
                    ) {
                        SpeakerOrderIcon(tint = p.mint, modifier = Modifier.size(32.dp))
                    }

                    Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                        Text(
                            text = "CLOCKWISE ORDER · TIME ${formatDurationLabel(snap.discussionTotalSec)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = p.onLemon,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        )
                    }

                    if (starter != null) {
                        Text(
                            text = "${starter.displayName} starts first!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Speak in clockwise order around the room. You have ${formatDurationLabel(snap.discussionTotalSec)} before voting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        orderedMembers.forEachIndexed { idx, member ->
                            val isFirst = idx == 0
                            val isSelf = member.sessionPlayerId == lan.localSessionId
                            Surface(
                                shape = FakeFrameShapes.medium,
                                color = if (isFirst) p.surfaceHigh else p.surfaceHighest,
                                border = if (isFirst) BorderStroke(1.5.dp, p.mint) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = if (isFirst) p.mint else p.textMuted,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    ProfileFramedAvatar(
                                        name = member.displayName,
                                        avatarIndex = member.avatarIndex,
                                        colorIndex = member.sessionColorIndex,
                                        frame = ProfileFrame.fromId(member.frameId),
                                        size = SizeTokens.avatarSmall,
                                        animationsOn = animationsOn
                                    )
                                    Text(
                                        text = if (isSelf) "${member.displayName} (You)" else member.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.text,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isFirst) {
                                        Text(
                                            text = "1st · Clockwise",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.mint,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (isHost) {
                        ExpressivePrimaryButton(
                            label = "Start Timer (${formatDurationLabel(snap.discussionTotalSec)})",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            leadingIcon = { SolidPlayTriangleIcon(tint = p.onCoral, modifier = Modifier.size(16.dp)) },
                            onClick = { lan.hostBeginDiscussion() }
                        )
                    } else {
                        ExpressivePrimaryButton(
                            label = "Got it",
                            containerColor = p.mint,
                            contentColor = p.onMint,
                            animationsOn = animationsOn,
                            onClick = { lan.speakingOrderDismissedRound = snap.roundId }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanDiscussionView(
    snap: LanPublicSnapshot,
    lan: LanSessionController,
    isHost: Boolean,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val starter = snap.speakingOrderSessionIds.firstOrNull()?.let { sid ->
        snap.members.firstOrNull { it.sessionPlayerId == sid }
    }
    var lastTickedSec by remember(snap.roundId) { mutableIntStateOf(-1) }
    LaunchedEffect(snap.timerRemainingSec, snap.timerPaused, snap.phase) {
        if (snap.phase == LanPhase.DISCUSSION &&
            !snap.timerPaused &&
            snap.timerRemainingSec in 1..10 &&
            snap.timerRemainingSec != lastTickedSec
        ) {
            lastTickedSec = snap.timerRemainingSec
            feedback?.trigger(HapticEvent.TICK)
        }
    }

    PinnedScreenScaffold(
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ExpressiveSecondaryButton(
                    label = "My Clues",
                    containerColor = p.surfaceHigh,
                    contentColor = p.text,
                    animationsOn = animationsOn,
                    onClick = { lan.showMyCluesSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        ExpressiveSecondaryButton(
                            label = "Pause",
                            containerColor = p.surface,
                            contentColor = p.text,
                            animationsOn = animationsOn,
                            onClick = { lan.hostTogglePause() },
                            modifier = Modifier.weight(0.75f)
                        )
                        ExpressivePrimaryButton(
                            label = "Start Secret Voting",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { lan.hostBeginVoting() },
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                }
            }
        }
    ) {
        ScreenHeader(
            title = "Round ${snap.roundId}",
            isClose = true,
            backDescription = "Leave round",
            onBack = onRequestLeave,
            trailing = {
                CountdownRing(
                    secondsLeft = snap.timerRemainingSec,
                    totalSeconds = snap.discussionTotalSec,
                    animationsOn = animationsOn
                )
            }
        )

        if (starter != null) {
            Surface(
                shape = FakeFrameShapes.card,
                color = p.surface,
                border = BorderStroke(1.dp, p.mint.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    SpeakerOrderIcon(tint = p.mint, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Clockwise from ${starter.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text
                        )
                        Text(
                            text = "Total discussion: ${formatDurationLabel(snap.discussionTotalSec)} · Tap My Clues below anytime",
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
            blobColor = p.surfaceHighest,
            animationsOn = animationsOn
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                    Text(
                        text = snap.settings.modeId.title.uppercase(),
                        color = p.onLemon,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    )
                }
                Text(
                    text = "Let the bluff begin",
                    style = MaterialTheme.typography.displaySmall,
                    color = p.text
                )
                Text(
                    text = if (snap.settings.modeId == LanModeId.WORD_IMPOSTOR) {
                        "Give careful one-line clues about the secret word without naming it directly."
                    } else {
                        "Describe the vibe, scenes, or reactions without giving away the movie title."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted
                )
            }
        }

        SectionLabel("SCOREBOARD")
        FlowRow(
            maxItemsInEachRow = 4,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            snap.members.forEach { member ->
                val spec = playerColorPalette(p)[member.sessionColorIndex.mod(20)]
                Surface(
                    shape = FakeFrameShapes.medium,
                    color = p.surface,
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(spec.fill)
                        )
                        Text(
                            text = member.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${member.score} pt${if (member.score == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = p.accentText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanVotingView(
    snap: LanPublicSnapshot,
    lan: LanSessionController,
    isHost: Boolean,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val palette = remember(p) { playerColorPalette(p) }
    val hasVoted = lan.votedRoundId == snap.roundId && lan.selectedVoteTargetSid != null
    val candidates = remember(snap.members, lan.localSessionId) {
        snap.members.filter {
            it.connectionStatus != "disconnected" && it.sessionPlayerId != lan.localSessionId
        }
    }

    PinnedScreenScaffold(
        bottomBar = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                if (lan.privateCard != null) {
                    ExpressiveSecondaryButton(
                        label = "My Clues",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = { lan.showMyCluesSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isHost) {
                    ExpressivePrimaryButton(
                        label = "Finalize Votes (${snap.votesSubmittedCount}/${snap.totalVotersCount})",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { lan.hostCloseVotingEarly() }
                    )
                }
            }
        }
    ) {
        ScreenHeader(
            title = "Secret Ballot",
            isClose = true,
            backDescription = "Leave round",
            onBack = onRequestLeave,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    VisualModeTogglePill()
                    Surface(shape = FakeFrameShapes.pill, color = p.surface) {
                        Text(
                            text = "${snap.votesSubmittedCount}/${snap.totalVotersCount} voted",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = p.accentText,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                }
            }
        )

        LinearProgressIndicator(
            progress = { snap.votesSubmittedCount.toFloat() / snap.totalVotersCount.coerceAtLeast(1) },
            color = p.mint,
            trackColor = p.surfaceHigh,
            gapSize = 0.dp,
            drawStopIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(Spacing.sm - 2.dp)
                .clip(FakeFrameShapes.pill)
        )

        if (hasVoted) {
            val suspectName = snap.members
                .firstOrNull { it.sessionPlayerId == lan.selectedVoteTargetSid }
                ?.displayName ?: "Selected player"
            if (LocalVisual3dEnabled.current) {
                FakeFrame3DStage(
                    props = FakeFrame3DProps(
                        scene = FakeFrame3DScene.LAN_BALLOT,
                        primaryBool = true,
                        countA = snap.votesSubmittedCount,
                        countB = snap.totalVotersCount.coerceAtLeast(1),
                        actionTick = snap.votesSubmittedCount
                    ),
                    showToggle = false,
                    accessibilityLabel = "Vote submitted for $suspectName. ${snap.votesSubmittedCount} of ${snap.totalVotersCount} votes submitted.",
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.28f)
                        .heightIn(min = 180.dp, max = 280.dp),
                    fallback2D = {}
                )
            } else {
                ExpressiveHeroCard(
                cornerIndex = 2,
                containerColor = p.surfaceHigh,
                blobColor = p.mint,
                animationsOn = animationsOn
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        ) {
                            CheckmarkIcon(tint = p.onMint, modifier = Modifier.size(16.dp))
                            Text("VOTE SEALED", color = p.onMint, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Text(
                        text = "You voted for $suspectName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${snap.votesSubmittedCount} of ${snap.totalVotersCount} votes submitted. Results reveal as soon as everyone votes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
            }
        } else {
            Text(
                text = "Tap the player you suspect. Self-votes are blocked automatically and choices stay private until reveal.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )

            SectionLabel("WHO IS THE IMPOSTOR?")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                candidates.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        pair.forEach { suspect ->
                            val spec = palette[suspect.sessionColorIndex.mod(palette.size)]
                            val interaction = remember(suspect.sessionPlayerId) { MutableInteractionSource() }
                            val isPressed by interaction.collectIsPressedAsState()
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed && animationsOn) 1.03f else 1f,
                                animationSpec = MotionTokens.bouncySpring(),
                                label = "lanVoteCardScale"
                            )
                            Surface(
                                onClick = {
                                    feedback?.trigger(HapticEvent.BUZZ)
                                    lan.submitLocalVote(suspect.sessionPlayerId)
                                },
                                interactionSource = interaction,
                                shape = expressiveCardShape(suspect.sessionPlayerId),
                                color = spec.fill,
                                border = if (isPressed) BorderStroke(2.5.dp, spec.onFill) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 72.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Spacing.md, vertical = Spacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(SizeTokens.avatarSmall)
                                            .clip(avatarShapeForIndex(suspect.avatarIndex))
                                            .background(spec.onFill.copy(alpha = 0.16f))
                                    ) {
                                        Text(
                                            text = suspect.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                            color = spec.onFill,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = suspect.displayName,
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
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanTieDuelHero(animationsOn: Boolean) {
    val p = LocalFakeFramePalette.current
    val started = rememberLifecycleStarted()
    val tiltState: State<Float>? = if (animationsOn && started) {
        val inf = rememberInfiniteTransition(label = "lanTieSeesaw")
        inf.animateFloat(
            initialValue = -9f,
            targetValue = 9f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "lanTieAngle"
        )
    } else null

    val pulseState: State<Float>? = if (animationsOn && started) {
        val inf = rememberInfiniteTransition(label = "lanTiePulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "lanTieScale"
        )
    } else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(196.dp)
            .expressiveOrbGlow(p.lemon, animationsOn)
    ) {
        Canvas(
            modifier = Modifier
                .size(180.dp)
                .graphicsLayer { rotationZ = tiltState?.value ?: 0f }
        ) {
            val w = size.width
            val h = size.height
            // Seesaw balance plank
            drawRoundRect(
                color = p.lemon,
                topLeft = Offset(w * 0.14f, h * 0.46f),
                size = Size(w * 0.72f, h * 0.08f),
                cornerRadius = CornerRadius(h * 0.04f, h * 0.04f)
            )
            // Crew weight node on left, Impostor weight node on right
            drawCircle(color = p.mint, radius = w * 0.13f, center = Offset(w * 0.22f, h * 0.35f))
            drawCircle(color = p.pink, radius = w * 0.13f, center = Offset(w * 0.78f, h * 0.35f))
        }
        Surface(
            shape = CircleShape,
            color = p.lemon,
            border = BorderStroke(3.dp, p.bg),
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    val ps = pulseState?.value ?: 1f
                    scaleX = ps
                    scaleY = ps
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "=",
                    style = MaterialTheme.typography.displayMedium,
                    color = p.onLemon,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun LanResultsView(
    snap: LanPublicSnapshot,
    lan: LanSessionController,
    isHost: Boolean,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val res = snap.result ?: return

    val heroAccent = when {
        res.isTie -> p.lemon
        res.crewWin -> p.mint
        else -> p.coral
    }
    val revealScale = remember(snap.roundId) { Animatable(if (animationsOn) 0.94f else 1f) }
    LaunchedEffect(snap.roundId) {
        feedback?.trigger(if (res.isTie) HapticEvent.SELECT else HapticEvent.WIN)
        if (animationsOn) {
            revealScale.animateTo(1f, MotionTokens.bouncySpring())
        }
    }

    val byId = remember(snap.members) { snap.members.associateBy { it.sessionPlayerId } }
    val impostorNames = res.impostorSessionIds.mapNotNull { byId[it]?.displayName }
    val ranked = remember(snap.members) { snap.members.sortedByDescending { it.score } }

    Box(Modifier.fillMaxSize()) {
        PinnedScreenScaffold(
            bottomBar = {
                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        ExpressiveSecondaryButton(
                            label = "Lobby",
                            containerColor = p.surfaceHigh,
                            contentColor = p.text,
                            animationsOn = animationsOn,
                            onClick = { lan.hostReturnToLobby() },
                            modifier = Modifier.weight(0.75f)
                        )
                        ExpressivePrimaryButton(
                            label = "Play Next Round",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            enabled = !lan.busyAction,
                            animationsOn = animationsOn,
                            onClick = { lan.startHostRound() },
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                } else {
                    ExpressiveSecondaryButton(
                        label = "Waiting for Host to pick next round…",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        enabled = false,
                        animationsOn = animationsOn,
                        onClick = {}
                    )
                }
            }
        ) {
            ScreenHeader(
                title = "Round ${snap.roundId} Results",
                isClose = true,
                backDescription = if (isHost) "Close room" else "Leave room",
                onBack = onRequestLeave
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                FakeFrame3DStage(
                    props = FakeFrame3DProps(
                        scene = if (res.isTie) FakeFrame3DScene.SCALE else FakeFrame3DScene.CROWN,
                        primaryBool = true,
                        actionTick = snap.roundId
                    ),
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.38f)
                        .heightIn(min = 190.dp, max = 300.dp)
                        .clip(expressiveCardShape(1)),
                    fallback2D = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (res.isTie) {
                                LanTieDuelHero(animationsOn = animationsOn)
                            } else {
                                WinnerBlobHero(
                                    initial = if (res.crewWin) "C" else "I",
                                    accentColor = heroAccent,
                                    animationsOn = animationsOn,
                                    modifier = Modifier.expressiveOrbGlow(heroAccent, animationsOn)
                                )
                            }
                        }
                    }
                )

                Text(
                    text = when {
                        res.isTie -> "Vote Split · It's a Tie!"
                        res.crewWin -> "Crew Wins!"
                        else -> "Impostors Win!"
                    },
                    style = MaterialTheme.typography.displayLarge,
                    color = p.text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        res.isTie -> "Votes tied at the cutoff · No points awarded this round."
                        res.crewWin -> "+1 point to every crew member!"
                        else -> "+1 point to every impostor!"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .inkSparkleOverlay(heroAccent, triggerKey = snap.roundId, animationsOn = animationsOn)
                    .graphicsLayer {
                        scaleX = revealScale.value
                        scaleY = revealScale.value
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.gutter),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    SectionLabel(if (snap.settings.modeId == LanModeId.WORD_IMPOSTOR) "THE SECRET WORD" else "THE SECRET MOVIE")
                    Text(
                        text = if (res.answerYear.isNotBlank()) "${res.answerTitle} (${res.answerYear})" else res.answerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text
                    )
                    if (res.answerSubtitle.isNotBlank()) {
                        Text(
                            text = res.answerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                    SectionLabel("IMPOSTORS REVEALED")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        DevilMascotMark(accent = p.pink, ink = p.onPink)
                        Text(
                            text = if (impostorNames.isNotEmpty()) impostorNames.joinToString(", ") else "Unknown",
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            SectionLabel("VOTE BREAKDOWN")
            Surface(
                shape = FakeFrameShapes.card,
                color = p.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    snap.members.forEach { m ->
                        val votesFor = res.voteCountsBySessionId[m.sessionPlayerId] ?: 0
                        val wasImp = m.sessionPlayerId in res.impostorSessionIds
                        val wasElim = m.sessionPlayerId in res.eliminatedSessionIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            ProfileFramedAvatar(
                                name = m.displayName,
                                avatarIndex = m.avatarIndex,
                                colorIndex = m.sessionColorIndex,
                                frame = ProfileFrame.fromId(m.frameId),
                                size = SizeTokens.avatarSmall,
                                animationsOn = animationsOn
                            )
                            Text(
                                text = m.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (wasImp) {
                                Surface(shape = FakeFrameShapes.pill, color = p.pink) {
                                    Text(
                                        "IMPOSTOR",
                                        color = p.onPink,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp)
                                    )
                                }
                            }
                            if (wasElim) {
                                Surface(shape = FakeFrameShapes.pill, color = p.coral) {
                                    Text(
                                        "VOTED",
                                        color = p.onCoral,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "$votesFor vote${if (votesFor == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = p.accentText
                            )
                        }
                    }
                }
            }

            SectionLabel("SESSION SCOREBOARD")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ranked.forEachIndexed { idx, member ->
                    RankedScoreRow(
                        rank = idx + 1,
                        player = member.toPlayerSlot(),
                        playerIndex = idx,
                        score = member.score,
                        animationsOn = animationsOn
                    )
                }
            }
        }

        if (!res.isTie) {
            ConfettiOverlay(animationsOn = animationsOn)
        }
    }
}

@Composable
private fun LanPausedView(
    snap: LanPublicSnapshot,
    isHost: Boolean,
    animationsOn: Boolean,
    onResume: () -> Unit,
    onLeave: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    PinnedScreenScaffold(
        bottomBar = {
            if (isHost) {
                ExpressivePrimaryButton(
                    label = "Resume Game",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    onClick = onResume
                )
            } else {
                ExpressiveSecondaryButton(
                    label = "Waiting for Host to resume…",
                    containerColor = p.surfaceHigh,
                    contentColor = p.textMuted,
                    enabled = false,
                    animationsOn = animationsOn,
                    onClick = {}
                )
            }
        }
    ) {
        ScreenHeader(title = "Game Paused", isClose = true, onBack = onLeave)
        ExpressiveHeroCard(
            cornerIndex = 1,
            containerColor = p.surface,
            blobColor = p.surfaceHigh,
            animationsOn = animationsOn
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text(snap.pauseReason.ifBlank { "Paused by host" }, style = MaterialTheme.typography.headlineMedium, color = p.text)
                Text(
                    "All roles, clues, and scores stay safely synchronized while paused.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.textMuted
                )
            }
        }
    }
}

@Composable
private fun LanMyCluesDialog(
    card: LanPrivateRoleCard,
    onDismiss: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.surface,
        titleContentColor = p.text,
        textContentColor = p.textMuted,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                EyePeekIcon(tint = p.accentText, modifier = Modifier.size(20.dp))
                Text("Your Private Card")
            }
        },
        text = {
            LanPrivateCardContent(card = card, animationsOn = false, showBackFace = true)
        },
        confirmButton = {
            ExpressiveTextAction(
                label = "Hide Card",
                color = p.coral,
                onClick = onDismiss
            )
        }
    )
}

// ---------------------------- Global LAN Overlays ----------------------------

@Composable
fun LanReconnectingBanner(
    attempt: Int,
    onRetryNow: () -> Unit,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    AnimatedVisibility(
        visible = attempt > 0,
        enter = fadeIn(tween(MotionTokens.DURATION_FAST)) + slideInVertically { -it },
        exit = fadeOut(tween(MotionTokens.DURATION_FAST)),
        modifier = modifier
    ) {
        Surface(
            shape = FakeFrameShapes.pill,
            color = p.surfaceHighest,
            border = BorderStroke(1.5.dp, p.lemon),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.gutter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                WifiLanIcon(tint = p.lemon, modifier = Modifier.size(18.dp))
                Text(
                    text = "Reconnecting to host ($attempt/6)…",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = p.text,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveTextAction(
                    label = "Retry",
                    color = p.accentText,
                    onClick = onRetryNow
                )
            }
        }
    }
}

@Composable
fun LanSessionFatalDialog(
    error: Pair<String, String>,
    onConfirmExit: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val (code, msg) = error
    val title = when (code) {
        "removed" -> "Removed from room"
        "version_mismatch" -> "App update required"
        "room_closed" -> "Host closed the room"
        "reconnect_failed" -> "Connection lost"
        else -> "Disconnected from LAN room"
    }
    AlertDialog(
        onDismissRequest = onConfirmExit,
        containerColor = p.surface,
        titleContentColor = p.text,
        textContentColor = p.textMuted,
        title = { Text(title) },
        text = { Text(msg) },
        confirmButton = {
            ExpressiveTextAction(
                label = "Back to Home",
                color = p.coral,
                onClick = onConfirmExit
            )
        }
    )
}
