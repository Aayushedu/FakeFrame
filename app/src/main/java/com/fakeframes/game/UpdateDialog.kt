package com.fakeframes.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun AppUpdateDialog(
    updateState: UpdateUiState,
    animationsOn: Boolean,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onRetryDownload: () -> Unit,
    onDismissError: () -> Unit,
    onNeverMention: () -> Unit = {},
    onKeepReminding: () -> Unit = {}
) {
    val manifest = updateState.manifest ?: return
    if (updateState.phase == UpdateDialogPhase.HIDDEN) return

    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val canDismiss = !manifest.mandatory && updateState.phase != UpdateDialogPhase.DOWNLOADING
    var showWhatsNew by remember(manifest.versionCode) { mutableStateOf(false) }

    val enterAnim = remember(manifest.versionCode) { Animatable(if (animationsOn) 0f else 1f) }
    LaunchedEffect(manifest.versionCode, animationsOn) {
        if (animationsOn) {
            enterAnim.animateTo(1f, MotionTokens.bouncySpring())
        } else {
            enterAnim.snapTo(1f)
        }
    }

    Dialog(
        onDismissRequest = {
            if (canDismiss) {
                feedback?.trigger(HapticEvent.TAP)
                when (updateState.phase) {
                    UpdateDialogPhase.ERROR -> onDismissError()
                    UpdateDialogPhase.CONFIRM_NEVER_MENTION -> onKeepReminding()
                    else -> onLater()
                }
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.gutter)
        ) {
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                border = BorderStroke(1.5.dp, p.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = SizeTokens.maxTabletWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = enterAnim.value
                        alpha = t.coerceIn(0f, 1f)
                        val scale = 0.92f + 0.08f * t
                        scaleX = scale
                        scaleY = scale
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = p.surfaceHigh,
                            modifier = Modifier.size(SizeTokens.avatarDefault)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                UpdateArrowIcon(tint = p.accentText, modifier = Modifier.size(22.dp))
                            }
                        }
                        Text(
                            text = "New version available",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = FakeFrameShapes.badge, color = p.lemon) {
                            Text(
                                text = "v${manifest.versionName}",
                                color = p.onLemon,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                            )
                        }
                        if (manifest.mandatory) {
                            Surface(shape = FakeFrameShapes.badge, color = p.pink) {
                                Text(
                                    text = "Required update",
                                    color = p.onPink,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 1.dp)
                                )
                            }
                        }
                    }

                    ExpressiveSecondaryButton(
                        label = "What's New",
                        animationsOn = animationsOn,
                        onClick = { showWhatsNew = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (updateState.phase) {
                        UpdateDialogPhase.AVAILABLE -> {
                            ExpressivePrimaryButton(
                                label = "Update now",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = onUpdateNow
                            )
                            if (!manifest.mandatory) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ExpressiveTextAction(
                                        label = "Later",
                                        color = p.textMuted,
                                        onClick = onLater
                                    )
                                }
                                if (updateState.dismissCount >= 2 && !updateState.neverMentionUpdates) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ExpressiveTextAction(
                                            label = "Don't mention updates again",
                                            color = p.accentText,
                                            onClick = onNeverMention
                                        )
                                    }
                                }
                            }
                        }

                        UpdateDialogPhase.CONFIRM_NEVER_MENTION -> {
                            Surface(
                                shape = FakeFrameShapes.medium,
                                color = p.surfaceHigh
                            ) {
                                Text(
                                    text = "You closed the update popup 3 times. Keep showing update popups on launch, or stop mentioning them automatically?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.text,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg)
                                )
                            }
                            Text(
                                text = "You can always check for updates manually anytime from Settings → Updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textMuted
                            )
                            ExpressivePrimaryButton(
                                label = "Keep showing updates",
                                containerColor = p.mint,
                                contentColor = p.onMint,
                                animationsOn = animationsOn,
                                onClick = onKeepReminding
                            )
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                ExpressiveTextAction(
                                    label = "Don't mention updates again",
                                    color = p.dangerText,
                                    onClick = onNeverMention
                                )
                            }
                        }

                        UpdateDialogPhase.DOWNLOADING -> {
                            val smoothedProgress by animateFloatAsState(
                                targetValue = updateState.progressFraction.coerceIn(0f, 1f),
                                animationSpec = if (animationsOn) tween(200, easing = MotionTokens.easeStandard) else tween(0),
                                label = "updateProgress"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (updateState.indeterminateProgress) "Downloading APK…" else "Downloading update…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textMuted
                                    )
                                    Text(
                                        text = if (updateState.indeterminateProgress) "…" else "${updateState.progressPercent}%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = p.successText,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (updateState.indeterminateProgress) {
                                    LinearProgressIndicator(
                                        color = p.mint,
                                        trackColor = p.surfaceHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(Spacing.sm)
                                            .clip(FakeFrameShapes.pill)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        progress = { smoothedProgress },
                                        color = p.mint,
                                        trackColor = p.surfaceHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(Spacing.sm)
                                            .clip(FakeFrameShapes.pill)
                                    )
                                }
                            }
                            Spacer(Modifier.height(Spacing.xs))
                            ExpressiveSecondaryButton(
                                label = "Cancel",
                                animationsOn = animationsOn,
                                onClick = onCancelDownload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        UpdateDialogPhase.NEEDS_PERMISSION -> {
                            Surface(
                                shape = FakeFrameShapes.medium,
                                color = p.surfaceHigh
                            ) {
                                Text(
                                    text = "Allow FakeFrames Party to install updates",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.accentText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg)
                                )
                            }
                            ExpressivePrimaryButton(
                                label = "Allow install permission",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = onOpenInstallPermission
                            )
                            if (!manifest.mandatory) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    ExpressiveTextAction(
                                        label = "Later",
                                        color = p.textMuted,
                                        onClick = onLater
                                    )
                                }
                            }
                        }

                        UpdateDialogPhase.READY_OR_INSTALLING -> {
                            val checkScale = remember { Animatable(if (animationsOn) 0.5f else 1f) }
                            val checkDraw = remember { Animatable(if (animationsOn) 0f else 1f) }
                            LaunchedEffect(Unit) {
                                if (animationsOn) {
                                    checkScale.animateTo(1f, MotionTokens.bouncySpring())
                                } else {
                                    checkScale.snapTo(1f)
                                }
                            }
                            LaunchedEffect(Unit) {
                                if (animationsOn) {
                                    checkDraw.animateTo(1f, tween(360, easing = MotionTokens.easeStandard))
                                } else {
                                    checkDraw.snapTo(1f)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(SizeTokens.avatarSmall)
                                        .graphicsLayer {
                                            scaleX = checkScale.value
                                            scaleY = checkScale.value
                                        }
                                ) {
                                    Surface(shape = FakeFrameShapes.pill, color = p.mint, modifier = Modifier.matchParentSize()) {}
                                    CheckmarkIcon(
                                        tint = p.onMint,
                                        progress = checkDraw.value,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Update downloaded and verified. Confirm install on the Android prompt.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.successText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            ExpressivePrimaryButton(
                                label = "Open installer",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = onRetryInstall
                            )
                            if (!manifest.mandatory) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    ExpressiveTextAction(
                                        label = "Close",
                                        color = p.textMuted,
                                        onClick = onDismissError
                                    )
                                }
                            }
                        }

                        UpdateDialogPhase.ERROR -> {
                            Surface(
                                shape = FakeFrameShapes.medium,
                                color = p.surfaceHighest,
                                border = BorderStroke(1.dp, p.dangerText.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = updateState.errorMessage.ifBlank { "Download failed, try again" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.dangerText,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Spacing.lg)
                                )
                            }
                            ExpressivePrimaryButton(
                                label = "Retry",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = onRetryDownload
                            )
                            if (!manifest.mandatory) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    ExpressiveTextAction(
                                        label = "Later",
                                        color = p.textMuted,
                                        onClick = onLater
                                    )
                                }
                            }
                        }

                        UpdateDialogPhase.HIDDEN -> Unit
                    }
                }
            }
        }
    }

    if (showWhatsNew) {
        val notesText = manifest.notes.ifBlank {
            "Includes bug fixes, smoother gameplay, and updated release polish."
        }
        Dialog(
            onDismissRequest = {
                feedback?.trigger(HapticEvent.TAP)
                showWhatsNew = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.gutter)
            ) {
                Surface(
                    shape = expressiveCardShape(0),
                    color = p.surface,
                    border = BorderStroke(1.5.dp, p.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(max = SizeTokens.maxTabletWidth)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Text(
                            text = "What's New in v${manifest.versionName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = p.text
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = notesText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textMuted
                            )
                        }
                        ExpressivePrimaryButton(
                            label = "Close",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { showWhatsNew = false }
                        )
                    }
                }
            }
        }
    }
}
