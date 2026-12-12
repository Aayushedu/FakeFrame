package com.fakeframes.game

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
    onDismissError: () -> Unit
) {
    val manifest = updateState.manifest ?: return
    if (updateState.phase == UpdateDialogPhase.HIDDEN) return

    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val canDismiss = !manifest.mandatory && updateState.phase != UpdateDialogPhase.DOWNLOADING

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
                if (updateState.phase == UpdateDialogPhase.ERROR) onDismissError() else onLater()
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
                .padding(horizontal = 20.dp)
        ) {
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                border = BorderStroke(1.5.dp, p.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = 480.dp)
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
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = p.surfaceHigh,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                UpdateArrowIcon(tint = p.lemon, modifier = Modifier.size(22.dp))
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = p.lemon) {
                            Text(
                                text = "v${manifest.versionName}",
                                color = p.onLemon,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (manifest.mandatory) {
                            Surface(shape = CircleShape, color = p.pink) {
                                Text(
                                    text = "Required update",
                                    color = p.onPink,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    val notesText = manifest.notes.ifBlank {
                        "Includes bug fixes, smoother gameplay, and updated release polish."
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = notesText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = p.textMuted
                        )
                    }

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
                                    TextButton(
                                        onClick = {
                                            feedback?.trigger(HapticEvent.TAP)
                                            onLater()
                                        }
                                    ) {
                                        Text("Later", color = p.textMuted, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        UpdateDialogPhase.DOWNLOADING -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        style = MaterialTheme.typography.labelLarge,
                                        color = p.mint,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (updateState.indeterminateProgress) {
                                    LinearProgressIndicator(
                                        color = p.mint,
                                        trackColor = p.surfaceHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                                        color = p.mint,
                                        trackColor = p.surfaceHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            ExpressiveSecondaryButton(
                                label = "Cancel",
                                animationsOn = animationsOn,
                                onClick = onCancelDownload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        UpdateDialogPhase.NEEDS_PERMISSION -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = p.surfaceHigh
                            ) {
                                Text(
                                    text = "Allow Fake Frame to install updates",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.lemon,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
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
                                    TextButton(onClick = {
                                        feedback?.trigger(HapticEvent.TAP)
                                        onLater()
                                    }) {
                                        Text("Later", color = p.textMuted)
                                    }
                                }
                            }
                        }

                        UpdateDialogPhase.READY_OR_INSTALLING -> {
                            Text(
                                text = "Update downloaded and verified. Confirm install on the Android prompt.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.mint
                            )
                            ExpressivePrimaryButton(
                                label = "Open installer",
                                containerColor = p.coral,
                                contentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = onRetryInstall
                            )
                            if (!manifest.mandatory) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = {
                                        feedback?.trigger(HapticEvent.TAP)
                                        onDismissError()
                                    }) {
                                        Text("Close", color = p.textMuted)
                                    }
                                }
                            }
                        }

                        UpdateDialogPhase.ERROR -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = p.surfaceHighest,
                                border = BorderStroke(1.dp, p.pink.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = updateState.errorMessage.ifBlank { "Download failed, try again" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.softPink,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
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
                                    TextButton(onClick = {
                                        feedback?.trigger(HapticEvent.TAP)
                                        onLater()
                                    }) {
                                        Text("Later", color = p.textMuted)
                                    }
                                }
                            }
                        }

                        UpdateDialogPhase.HIDDEN -> Unit
                    }
                }
            }
        }
    }
}
