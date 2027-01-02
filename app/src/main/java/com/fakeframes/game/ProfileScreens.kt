package com.fakeframes.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileFramedAvatar(
    name: String,
    avatarIndex: Int,
    colorIndex: Int,
    frame: ProfileFrame,
    modifier: Modifier = Modifier,
    size: Dp = SizeTokens.avatarDefault,
    animationsOn: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null
) {
    val p = LocalFakeFramePalette.current
    val slot = remember(name, avatarIndex, colorIndex) {
        PlayerSlot(id = 0, name = name, colorIndex = colorIndex, avatarIndex = avatarIndex)
    }
    val shape = avatarShapeForIndex(avatarIndex)
    val outerPad = if (frame == ProfileFrame.NONE) 0.dp else 4.dp
    val ringColor = when (frame) {
        ProfileFrame.NONE -> Color.Transparent
        ProfileFrame.CINEMA -> p.lemon
        ProfileFrame.CORAL -> p.coral
        ProfileFrame.MINT -> p.mint
        ProfileFrame.SUNFLOWER -> if (p.isDark) Color(0xFFFFCA3A) else Color(0xFFD97706)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val innerModifier = modifier
        .then(
            if (frame != ProfileFrame.NONE) {
                Modifier
                    .border(2.5.dp, ringColor, shape)
                    .padding(outerPad)
            } else {
                Modifier
            }
        )
        .let { base ->
            if (onClick != null) {
                base
                    .pressScale(interactionSource, animationsOn)
                    .clip(shape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.foundation.LocalIndication.current,
                        role = Role.Button,
                        onClick = onClick
                    )
                    .then(
                        if (contentDescription != null) {
                            Modifier.semantics { this.contentDescription = contentDescription }
                        } else Modifier
                    )
            } else {
                base
            }
        }

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = innerModifier) {
            PlayerAvatar(
                player = slot,
                index = avatarIndex,
                size = size,
                animationsOn = animationsOn
            )
        }
        if (frame == ProfileFrame.SUNFLOWER) {
            SunflowerIcon(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.40f).coerceIn(14.dp, 26.dp))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorScreen(
    initialProfile: PlayerProfile,
    isOnboarding: Boolean,
    animationsOn: Boolean,
    onSave: (displayName: String, avatarIndex: Int, colorIndex: Int, frame: ProfileFrame) -> Unit,
    onSkip: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val palette = remember(p) { playerColorPalette(p) }

    var nameInput by remember(initialProfile.profileId, initialProfile.displayName) {
        mutableStateOf(if (initialProfile.configured) initialProfile.displayName else "")
    }
    var avatarIndex by remember(initialProfile.profileId) { mutableIntStateOf(initialProfile.avatarIndex.mod(2)) }
    var colorIndex by remember(initialProfile.profileId) { mutableIntStateOf(initialProfile.colorIndex.mod(palette.size)) }
    var frame by remember(initialProfile.profileId) { mutableStateOf(initialProfile.frame) }
    var nameFocused by remember { mutableStateOf(false) }
    var showValidationError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset && onReset != null) {
        ExpressiveConfirmDialog(
            title = "Reset local profile?",
            message = "Clears your saved display name, avatar color, frame, and generates a new local profile ID.",
            confirmLabel = "Reset",
            dismissLabel = "Cancel",
            animationsOn = animationsOn,
            confirmContainerColor = p.pink,
            confirmContentColor = p.onPink,
            onConfirm = {
                confirmReset = false
                onReset()
            },
            onDismiss = { confirmReset = false }
        )
    }

    val previewDisplayName = nameInput.trim().ifBlank { "Player" }
    val selectedColorSpec = palette[colorIndex.mod(palette.size)]

    PinnedScreenScaffold(
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ExpressivePrimaryButton(
                    label = if (isOnboarding) "Save & continue" else "Save profile",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        val trimmed = nameInput.trim()
                        if (trimmed.isEmpty()) {
                            showValidationError = true
                            shakeTrigger++
                            feedback?.trigger(HapticEvent.BUZZ)
                        } else {
                            showValidationError = false
                            onSave(trimmed, avatarIndex, colorIndex, frame)
                        }
                    }
                )
                if (isOnboarding && onSkip != null) {
                    ExpressiveTextAction(
                        label = "Set up later",
                        color = p.textMuted,
                        onClick = onSkip
                    )
                } else if (!isOnboarding && onReset != null) {
                    ExpressiveTextAction(
                        label = "Reset local profile",
                        color = p.dangerText,
                        onClick = { confirmReset = true }
                    )
                }
            }
        }
    ) {
        ScreenHeader(
            title = if (isOnboarding) "Create Profile" else "Your Profile",
            backDescription = "Back",
            onBack = onBack
        )

        // Breathable Hero Preview Card: tap avatar directly to toggle Circle / Rounded square
        StaggeredEntry(index = 0, animationsOn = animationsOn) {
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    ProfileFramedAvatar(
                        name = previewDisplayName,
                        avatarIndex = avatarIndex,
                        colorIndex = colorIndex,
                        frame = frame,
                        size = 68.dp,
                        animationsOn = animationsOn,
                        contentDescription = "Toggle avatar shape",
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            avatarIndex = (avatarIndex + 1) % 2
                        }
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = previewDisplayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap avatar to switch ${avatarShapeNameForIndex(0).lowercase()} / ${avatarShapeNameForIndex(1).lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                }
            }
        }

        // Display name
        StaggeredEntry(index = 1, animationsOn = animationsOn) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("DISPLAY NAME")
                TextField(
                    value = nameInput,
                    onValueChange = { raw ->
                        nameInput = clampProfileInput(raw)
                        if (showValidationError && nameInput.trim().isNotEmpty()) {
                            showValidationError = false
                        }
                    },
                    singleLine = true,
                    placeholder = { Text("Enter your name", color = p.textMuted) },
                    shape = FakeFrameShapes.medium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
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
                        .fillMaxWidth()
                        .validationShake(shakeTrigger, animationsOn)
                        .onFocusChanged { nameFocused = it.isFocused }
                        .then(
                            if (nameFocused) {
                                Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium)
                            } else Modifier
                        )
                )
                if (showValidationError) {
                    Text(
                        text = "Enter a display name to continue (or choose Set up later).",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.dangerText
                    )
                }
            }
        }

        // Frame selector
        StaggeredEntry(index = 2, animationsOn = animationsOn) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("FRAME STYLE")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    ProfileFrame.entries.forEach { item ->
                        ExpressiveChip(
                            label = item.label,
                            selected = frame == item,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = { frame = item }
                        )
                    }
                }
            }
        }

        // Spacious color picker
        StaggeredEntry(index = 3, animationsOn = animationsOn) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SectionLabel("COLOR · ${selectedColorSpec.name.uppercase()}")
                Surface(
                    shape = FakeFrameShapes.card,
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        palette.forEachIndexed { idx, spec ->
                            val selected = idx == colorIndex
                            val interactionSource = remember(idx) { MutableInteractionSource() }
                            val scale by animateFloatAsState(
                                targetValue = if (selected && animationsOn) 1.08f else 1f,
                                animationSpec = MotionTokens.bouncySpring(),
                                label = "swatchScale"
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(SizeTokens.minTouchTarget)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .pressScale(interactionSource, animationsOn)
                                    .clip(FakeFrameShapes.pill)
                                    .background(spec.fill)
                                    .then(
                                        if (selected) {
                                            Modifier.border(2.5.dp, p.text, FakeFrameShapes.pill)
                                        } else Modifier
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = androidx.compose.foundation.LocalIndication.current,
                                        role = Role.RadioButton
                                    ) {
                                        feedback?.trigger(HapticEvent.SELECT)
                                        colorIndex = idx
                                    }
                                    .semantics {
                                        contentDescription = spec.name
                                        stateDescription = if (selected) "Selected" else "Not selected"
                                    }
                            ) {
                                if (selected) {
                                    CheckmarkIcon(tint = spec.onFill, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
