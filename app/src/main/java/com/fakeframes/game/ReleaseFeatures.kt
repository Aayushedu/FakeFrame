package com.fakeframes.game

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import androidx.compose.ui.unit.sp

const val GITHUB_PROFILE_URL = "https://github.com/Aayushedu"
const val GITHUB_REPO_URL = "$GITHUB_PROFILE_URL/FakeFrame"
const val GITHUB_NEW_ISSUE_BASE_URL = "$GITHUB_REPO_URL/issues/new"

@Immutable
data class WhatsNewSection(
    val title: String,
    val badge: String,
    val items: List<String>
)

@Immutable
data class WhatsNewRelease(
    val versionCode: Int,
    val versionName: String,
    val headline: String,
    val subtitle: String,
    val sections: List<WhatsNewSection>
)

internal val FAKE_FRAME_RELEASES: List<WhatsNewRelease> = listOf(
    WhatsNewRelease(
        versionCode = 10,
        versionName = "3.1",
        headline = "What's New in v3.1",
        subtitle = "UI polish, balanced shapes, contrast fixes & crisp micro-animations.",
        sections = listOf(
            WhatsNewSection(
                title = "Balanced UI & Contrast",
                badge = "UI POLISH",
                items = listOf(
                    "Added soft-rounded badge (8dp), metadata (10dp), and banner (12dp) shapes while keeping action buttons and filter chips pill-shaped.",
                    "Improved light-theme text contrast on BETA/3D tags, dialogs, and the 2D/3D toggle (now a 48dp touch target).",
                    "Replaced hardcoded dark hero card badge tints with theme-derived palette colors.",
                    "Unified confirmation dialogs with ExpressiveConfirmDialog matching the Update dialog style."
                )
            ),
            WhatsNewSection(
                title = "Micro-Animations",
                badge = "MOTION",
                items = listOf(
                    "Spring-sliding thumb indicator on Pass & Play / LAN toggle and bottom nav (with balanced Home & Players icons).",
                    "Favorite star bounce + radial ring burst and directional rolling player count in All Games.",
                    "Breathing unread dot on New release notes, input validation shake, animated update checkmark draw, and staggered How to Play steps."
                )
            ),
            WhatsNewSection(
                title = "Layout & Updater",
                badge = "POLISH",
                items = listOf(
                    "Tighter Home top bar so FakeFrames Party stays on a single line on narrow phones.",
                    "Stacked LAN Rejoin banner to prevent long room names from truncating.",
                    "Decluttered All games hub (8 rows → 4 calm rows) with a Filter dialog, ★ Favorites pinned at the top, and compact Playlist / 3D Beta shortcuts.",
                    "Includes the simplified Update dialog with a compact What's New pop-up button."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 9,
        versionName = "3.0",
        headline = "What's New in v3.0",
        subtitle = "Everything new and fixed since v2.2.0.",
        sections = listOf(
            WhatsNewSection(
                title = "LAN Multiplayer Fixes",
                badge = "MULTIPLAYER",
                items = listOf(
                    "Fixed the host crash when starting rounds, flipping cards, and voting.",
                    "Fixed the Start Game lobby error and added Resume Round / End Round buttons.",
                    "Fixed Nearby Games discovery (Wi-Fi & hotspot, Android 14+) and made QR scanning much faster.",
                    "Keeps LAN sessions connected for 5+ minutes while locked and auto-reconnects on unlock."
                )
            ),
            WhatsNewSection(
                title = "Gameplay, Audio & Hub",
                badge = "GAMEPLAY",
                items = listOf(
                    "Added 3D animations for limited games (Beta).",
                    "Fair impostor picks across local & LAN modes (no back-to-back repeats, balanced over time, saved per group).",
                    "Rounds survive phone lock and rotation without auto-revealing secret cards.",
                    "Custom .wav sound effects (Bomb blast, Buzzer, Urgent tick) and a smoother Rapid Duel orb trail.",
                    "Added Surprise Me, Sync Squad, and Pinned Favorites in the Party Pack hub."
                )
            ),
            WhatsNewSection(
                title = "Rules & Polish",
                badge = "POLISH",
                items = listOf(
                    "Goal-first How to Play sheets with all 49 game rules double-checked and compact 48dp footer actions.",
                    "Kept haptics on with Reduced Motion, hid secrets on backgrounding, kept the screen awake in active rounds, and fixed minor bugs and typos."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 7,
        versionName = "2.3.1",
        headline = "What's New in v2.3.1",
        subtitle = "Major LAN multiplayer fixes, instant QR scan, fair impostor picks, phone-lock survival & cleaner 3D beta.",
        sections = listOf(
            WhatsNewSection(
                title = "LAN Multiplayer & Discovery Fixes",
                badge = "MULTIPLAYER",
                items = listOf(
                    "Fixed a main-thread network crash on the host when starting rounds, flipping cards, and sending votes by routing all host socket writes through an ordered background worker.",
                    "Fixed the lobby Start Game error ('Finish or end the current round before starting.') and added Resume Round / End Round controls whenever a round is already active.",
                    "Improved Nearby Games discovery with separate host/discovery Wi-Fi multicast locks, serialized API < 34 resolve queue, Android 14+ ServiceInfoCallback support, IPv4 preference, and clearer Wi-Fi isolation errors.",
                    "Made QR scanning much faster with a smaller Base64URL QR payload, pure black/white high-contrast QR rendering, QR-only center-cropped scanning, reusable frame buffers, and continuous autofocus."
                )
            ),
            WhatsNewSection(
                title = "Fair Impostors & Phone-Lock Survival",
                badge = "GAMEPLAY",
                items = listOf(
                    "Added a shared fair impostor selector across single-device and LAN modes: prevents the same player from being impostor two games in a row, weights picks fairly toward players chosen less often, and remembers history per group across app restarts.",
                    "Kept active rounds alive through phone lock, brief app switching, and process recreation—restoring your exact screen and turn while keeping secret cards hidden until tapped.",
                    "Added WakeLock/WifiLock foreground keep-alive for both LAN Host and Client devices with a 6.5-minute reconnect window that retries immediately on unlock, plus screen-awake protection during active games."
                )
            ),
            WhatsNewSection(
                title = "3D Animation Mode (BETA)",
                badge = "BETA",
                items = listOf(
                    "Fixed duplicate 2D/3D visuals: when 3D is on, only the 3D view renders; when 3D is off, zero 3D rendering runs.",
                    "Removed 3D completely from the 'Set the stage' setup screen so it stays clean and uncluttered.",
                    "Fixed the black 3D background to match every theme exactly, upgraded 3D cards to display full movie/word details and theme styling (while keeping impostor cards strictly limited to clues), and added a BETA badge with an Enable/Cancel confirmation pop-up every time 3D is turned on."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 6,
        versionName = "2.3.0",
        headline = "What's New in v2.3.0",
        subtitle = "3D & 2D game stages, custom WAV audio, GameHub shortcuts & polish fixes.",
        sections = listOf(
            WhatsNewSection(
                title = "3D & 2D Animations",
                badge = "VISUALS",
                items = listOf(
                    "Added real-time theme-matched OpenGL ES 2.0 3D stages across Movie Impostor cards, Hot Bomb fuses & shrapnel blasts, Party Wheel, Clapperboard, Crown/Tie Scale trophies, Orbital Duel Toss, Blind Stopwatch Gyro, Secret Scale Dial, Village Moon/Sun Coin, LAN Radar, and Ballot Box.",
                    "Drag any 3D stage to inspect angles with smooth spring-back release, plus a full-span 2D Orbital Duel Toss trail in Rapid Duel.",
                    "Added a 3D / 2D visual toggle in Settings and on-stage corners—automatically stepping back to 2D while Battery Saver is active."
                )
            ),
            WhatsNewSection(
                title = "Audio & Party Hub Quick Wins",
                badge = "EXPERIENCE",
                items = listOf(
                    "Replaced synthetic tone beeps with custom .wav sound clips (Bomb blast, Buzzer, Urgent tick) and subtle pitch micro-variation.",
                    "Added Surprise Me randomizer, Sync Squad pill, and Pinned Favorites filter & strip inside the 49-game Party Pack hub."
                )
            ),
            WhatsNewSection(
                title = "Polish & Privacy Fixes",
                badge = "STABILITY",
                items = listOf(
                    "Fixed haptics staying enabled when Animations/Reduced Motion is off (Battery Saver still mutes animations, sound, and haptics together).",
                    "Auto-hid Pass & Play reveal overlays on app backgrounding, kept the screen awake during Bomb/Charades/Forehead/Forbidden/Stopwatch rounds, hardened coroutine cancellation handling, bumped header targets to 48dp, and refined Two Truths draft handling."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 5,
        versionName = "2.2.1",
        headline = "What's New in v2.2.1",
        subtitle = "Goal-first How to Play sheets and an exact 49-game rules audit matched to live gameplay.",
        sections = listOf(
            WhatsNewSection(
                title = "Goal-First How to Play Sheets",
                badge = "CLARITY",
                items = listOf(
                    "Moved every game's Goal into its own highlighted GOAL banner right above the numbered rules so step 1 starts straight with the action.",
                    "Balanced bottom sheet touch targets cleanly around Start game, Skip the rules next time, and Report a bug."
                )
            ),
            WhatsNewSection(
                title = "All 49 Rules Double-Checked",
                badge = "VERIFIED",
                items = listOf(
                    "Aligned Forbidden Clues buttons (+1 / Skip 0 / Forbidden 0), \$20 Budget Draft, Three-Round Charades (Speak, Mime, 3 Words Only), Wink Murder (2s cue), and Random Picker modes (Name Draw & Finger Hold) with exact in-game mechanics.",
                    "Corrected default round counts on Bluff Trivia, Estimate & Vote, Survey Showdown (4 rounds), and Biggest Wins (6 rounds)."
                )
            ),
            WhatsNewSection(
                title = "Update & Sheet Polish",
                badge = "CONSISTENCY",
                items = listOf(
                    "Placed Skip the rules next time and Report a bug side by side in a 48dp footer row beneath Start game, keeping more rules and scoring in view.",
                    "Version v2.2.1 (build 5) refines v2.2.0 cleanly ahead of the v2.3.0, v2.3.1, and v2.3.2 minor updates."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 4,
        versionName = "2.2.0",
        headline = "Version 2.2.0 Highlights",
        subtitle = "Everything added since v2.1.0: LAN Multi-Phone, Profiles, Wallpaper themes, Battery Saver, 120 Hz, 49 plain-English rules & screenshot bug reports.",
        sections = listOf(
            WhatsNewSection(
                title = "LAN Multi-Phone & Profiles",
                badge = "MULTIPLAYER",
                items = listOf(
                    "Host or join Stage 1 LAN rooms over Wi-Fi or Hotspot via tap-to-enlarge QR scan, Nearby Rooms, or manual IP + 6-digit PIN — zero internet required.",
                    "Create a saved Player Profile (reusable in Pass & Play), plus Rejoin saved room card on Home, host Reset Scores, notification return, clockwise Turn Order pop-ups, 3D card flips, and Tie animations."
                )
            ),
            WhatsNewSection(
                title = "Clearer 49-Game Rules & Polish",
                badge = "49 GAMES",
                items = listOf(
                    "Rewrote all 49 Party Pack How to Play guides into plain-English steps matched accurately to real timers, Split 2P modes, wrapping scoring pills, and pinned Start buttons.",
                    "Added 48 original Truth & Dare starter prompts across 4 Vibe packs in Spill or Thrill, updated sample_truth_or_dare.txt, and added a Players Shuffle turn order button."
                )
            ),
            WhatsNewSection(
                title = "FakeFrames Party UI & Personalization",
                badge = "DESIGN",
                items = listOf(
                    "Renamed to FakeFrames Party with a new adaptive/monochrome launcher icon, What's New Home header toggle pill, compact squad shortcut, cleaner Settings, and Setup Wikidata library shortcut.",
                    "Added Android 12+ Wallpaper Dynamic Theme (Auto / Light / Dark), Sunflower Gold accent preset, Sunflower avatar frame, and Made by Aayush badge (tap to spin, double-tap for GitHub)."
                )
            ),
            WhatsNewSection(
                title = "Speed, Updates & Bug Screenshots",
                badge = "SYSTEM",
                items = listOf(
                    "Added Battery Saver mode, 60 / 90 / 120 Hz refresh rate controls, optimized lazy scrolling & draw-phase animations, and smart startup update checks with 3-dismissal opt-out + friendly 404 status.",
                    "Upgraded Feedback & Bugs with automatic email pre-fill (kept hidden in UI), up to 3 screenshot attachments via Photo Picker (zero storage permission), last-screen diagnostics, and Report a bug inside rules."
                )
            )
        )
    ),
    WhatsNewRelease(
        versionCode = 3,
        versionName = "2.1.0",
        headline = "Version 2.1.0 Highlights",
        subtitle = "49-game offline Party Pack Hub, 50/50 tabletop modes & offline movie library.",
        sections = listOf(
            WhatsNewSection(
                title = "49-Game Party Pack & Data",
                badge = "PARTY PACK",
                items = listOf(
                    "50/50 rotated split-screen layouts for 2-player duels, Reverse Voice Challenge, and Codeword Teams 5x5.",
                    "669 bundled offline Malayalam films + Wikidata live sync, categorized Game Hub filters, and Game Night playlists."
                )
            )
        )
    )
)

internal fun shouldAutoOpenWhatsNew(
    previousSeenVersionCode: Int,
    currentVersionCode: Int,
    autoShowEnabled: Boolean,
    appWasUpgradedByOs: Boolean = false
): Boolean {
    if (!autoShowEnabled || currentVersionCode <= 0) return false
    if (previousSeenVersionCode in 1 until currentVersionCode) return true
    return previousSeenVersionCode == 0 && appWasUpgradedByOs
}

enum class FeedbackKind(
    val id: String,
    val label: String,
    val githubLabel: String,
    val prefix: String,
    val summaryHint: String,
    val detailsHint: String
) {
    FEATURE(
        id = "feature",
        label = "Feature request",
        githubLabel = "enhancement",
        prefix = "[Feature]",
        summaryHint = "e.g. Add Malayalam trivia filter or team scoreboard",
        detailsHint = "Describe the idea, how your group would play it, and which screen it belongs on."
    ),
    BUG(
        id = "bug",
        label = "Bug report",
        githubLabel = "bug",
        prefix = "[Bug]",
        summaryHint = "e.g. Timer overlaps on landscape split screen",
        detailsHint = "What happened, what you expected instead, and steps to reproduce it."
    )
}

internal const val MAX_FEEDBACK_SCREENSHOTS = 3
internal const val MAX_FEEDBACK_ATTACHMENTS_BYTES = 10L * 1024L * 1024L

@Immutable
internal data class FeedbackAttachmentMeta(
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long
)

internal fun formatAttachmentSize(bytes: Long): String = when {
    bytes <= 0L -> "size unknown"
    bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    else -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
}

internal fun tryMergeFeedbackAttachments(
    current: List<FeedbackAttachmentMeta>,
    incoming: List<FeedbackAttachmentMeta>
): Pair<List<FeedbackAttachmentMeta>, String?> {
    val updated = current.toMutableList()
    var warning: String? = null
    for (item in incoming) {
        if (updated.any { it.uriString == item.uriString }) continue
        if (updated.size >= MAX_FEEDBACK_SCREENSHOTS) {
            warning = "Maximum $MAX_FEEDBACK_SCREENSHOTS screenshots per report."
            break
        }
        val nextTotal = updated.sumOf { it.sizeBytes.coerceAtLeast(0L) } + item.sizeBytes.coerceAtLeast(0L)
        if (nextTotal > MAX_FEEDBACK_ATTACHMENTS_BYTES) {
            warning = "Total screenshot size cannot exceed 10 MB."
            continue
        }
        updated += item
    }
    return updated to warning
}

private fun readAttachmentMeta(context: Context, uri: Uri): FeedbackAttachmentMeta {
    var name = "screenshot.png"
    var size = 0L
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.trim()?.takeIf { it.isNotEmpty() }?.let { name = it }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }
    }
    return FeedbackAttachmentMeta(uri.toString(), name, size)
}

internal fun buildFeedbackDiagnostics(
    versionName: String,
    versionCode: Int,
    androidRelease: String,
    sdkInt: Int,
    deviceName: String,
    themeMode: String,
    offlineCatalogSize: Int,
    lastScreen: String = "home"
): String = buildString {
    appendLine("### Environment")
    appendLine("- App version: FakeFrames Party v$versionName (build $versionCode)")
    appendLine("- Android: $androidRelease (API $sdkInt)")
    appendLine("- Device: $deviceName")
    appendLine("- Last screen: $lastScreen")
    appendLine("- Active appearance: $themeMode")
    append("- Offline movies available: $offlineCatalogSize")
}

internal fun buildFeedbackMarkdown(
    kind: FeedbackKind,
    details: String,
    includeDiagnostics: Boolean,
    diagnosticsBlock: String
): String {
    val cleanDetails = details.trim().take(1200)
    return buildString {
        appendLine("### ${kind.label}")
        appendLine(cleanDetails.ifBlank { "(Add details here)" })
        if (includeDiagnostics && diagnosticsBlock.isNotBlank()) {
            appendLine()
            append(diagnosticsBlock.trim())
        }
    }.trim()
}

internal fun buildFeedbackIssueQueryUrl(
    kind: FeedbackKind,
    title: String,
    details: String,
    includeDiagnostics: Boolean,
    diagnosticsBlock: String
): String {
    val cleanTitle = title.trim().take(100)
    val fullTitle = if (cleanTitle.isBlank()) {
        "${kind.prefix} User feedback from FakeFrames Party"
    } else {
        "${kind.prefix} $cleanTitle"
    }
    val body = buildFeedbackMarkdown(
        kind = kind,
        details = details,
        includeDiagnostics = includeDiagnostics,
        diagnosticsBlock = diagnosticsBlock
    )
    fun enc(v: String): String = URLEncoder.encode(v, Charsets.UTF_8.name()).replace("+", "%20")
    return "$GITHUB_NEW_ISSUE_BASE_URL?title=${enc(fullTitle)}&labels=${enc(kind.githubLabel)}&body=${enc(body)}"
}

@Immutable
internal data class FeedbackSubmitResult(
    val success: Boolean,
    val message: String,
    val issueUrl: String? = null
)

internal fun validateFeedbackDraft(title: String, details: String): Boolean =
    title.trim().isNotEmpty() || details.trim().isNotEmpty()

internal fun buildFeedbackJsonPayload(
    kind: FeedbackKind,
    title: String,
    details: String,
    includeDiagnostics: Boolean,
    diagnosticsBlock: String,
    versionName: String,
    versionCode: Int
): String {
    val cleanTitle = title.trim().take(100)
    val fullTitle = if (cleanTitle.isBlank()) {
        "${kind.prefix} User feedback from FakeFrames Party"
    } else {
        "${kind.prefix} $cleanTitle"
    }
    val body = buildFeedbackMarkdown(
        kind = kind,
        details = details,
        includeDiagnostics = includeDiagnostics,
        diagnosticsBlock = diagnosticsBlock
    )
    return JSONObject()
        .put("type", kind.id)
        .put("label", kind.githubLabel)
        .put("title", fullTitle)
        .put("body", body)
        .put("versionName", versionName)
        .put("versionCode", versionCode)
        .toString()
}

internal fun buildFeedbackMailtoUri(
    supportEmail: String,
    kind: FeedbackKind,
    title: String,
    details: String,
    includeDiagnostics: Boolean,
    diagnosticsBlock: String
): String {
    val cleanTitle = title.trim().take(100)
    val subject = if (cleanTitle.isBlank()) {
        "${kind.prefix} FakeFrames Party feedback"
    } else {
        "${kind.prefix} $cleanTitle"
    }
    val body = buildFeedbackMarkdown(kind, details, includeDiagnostics, diagnosticsBlock)
    fun enc(v: String): String = URLEncoder.encode(v, Charsets.UTF_8.name()).replace("+", "%20")
    val recipient = supportEmail.trim()
    return "mailto:$recipient?subject=${enc(subject)}&body=${enc(body)}"
}

internal fun submitFeedbackToEndpoint(
    endpointUrl: String,
    jsonPayload: String
): FeedbackSubmitResult {
    val trimmedUrl = endpointUrl.trim()
    val parsed = runCatching { URL(trimmedUrl) }.getOrElse {
        return FeedbackSubmitResult(false, "Invalid feedback endpoint URL.")
    }
    val isLocalTestHost = parsed.host.equals("127.0.0.1", ignoreCase = true) ||
        parsed.host.equals("localhost", ignoreCase = true)
    val allowedScheme = parsed.protocol.equals("https", ignoreCase = true) ||
        (isLocalTestHost && parsed.protocol.equals("http", ignoreCase = true))
    if (!allowedScheme) {
        return FeedbackSubmitResult(false, "Feedback endpoint must use HTTPS.")
    }
    var conn: HttpURLConnection? = null
    return try {
        conn = (parsed.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "FakeFramesParty/${BuildConfig.VERSION_NAME} (Android)")
        }
        val bytes = jsonPayload.toByteArray(Charsets.UTF_8)
        conn.setFixedLengthStreamingMode(bytes.size)
        conn.outputStream.use { it.write(bytes) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val responseText = stream?.use { input ->
            input.readBytes().take(8192).toByteArray().toString(Charsets.UTF_8)
        }.orEmpty()
        if (code in 200..299) {
            val parsedJson = runCatching { JSONObject(responseText) }.getOrNull()
            val issueUrl = parsedJson?.optString("url", "")?.takeIf { it.startsWith("https://") }
            FeedbackSubmitResult(
                success = true,
                message = "Report sent! Thank you for helping improve FakeFrames Party.",
                issueUrl = issueUrl
            )
        } else {
            FeedbackSubmitResult(
                success = false,
                message = "Could not send directly (HTTP $code). Use Email, GitHub, or Copy below."
            )
        }
    } catch (_: IOException) {
        FeedbackSubmitResult(
            success = false,
            message = "Network unavailable right now. Your text is safe — use Email, GitHub, or Copy below."
        )
    } finally {
        conn?.disconnect()
    }
}

@Composable
fun HomeWhatsNewTogglePill(
    showingWhatsNew: Boolean,
    hasUnread: Boolean,
    animationsOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg = if (showingWhatsNew) p.lemon else p.surface
    val fg = if (showingWhatsNew) p.onLemon else p.text

    Surface(
        shape = FakeFrameShapes.banner,
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (showingWhatsNew) p.lemon else p.outline.copy(alpha = 0.28f)
        ),
        modifier = modifier
            .heightIn(min = SizeTokens.minTouchTarget)
            .pressScale(interactionSource, animationsOn)
            .clip(FakeFrameShapes.banner)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Switch
            ) {
                feedback?.trigger(HapticEvent.SELECT)
                onToggle()
            }
            .semantics {
                contentDescription = if (showingWhatsNew) {
                    "Switch to Games view"
                } else {
                    "Switch to What's New"
                }
                stateDescription = if (showingWhatsNew) "Showing What's New" else "Showing Games"
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = Spacing.xs + 2.dp)
        ) {
            WhatsNewSparkIcon(tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = if (showingWhatsNew) "Games" else "New",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
            if (hasUnread && !showingWhatsNew) {
                BreathingUnreadDot(color = p.coral, animationsOn = animationsOn)
            }
        }
    }
}

@Composable
private fun BreathingUnreadDot(
    color: Color,
    animationsOn: Boolean
) {
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var isStarted by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
    }
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            isStarted = lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val pulseProgress = if (animationsOn && isStarted) {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "unreadDot")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = MotionTokens.easeStandard),
                repeatMode = androidx.compose.animation.core.RepeatMode.Restart
            ),
            label = "unreadPulse"
        ).value
    } else {
        0f
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(12.dp)
    ) {
        if (animationsOn && isStarted) {
            Box(
                Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        val sc = 1f + pulseProgress * 1.15f
                        scaleX = sc
                        scaleY = sc
                        alpha = (1f - pulseProgress) * 0.65f
                    }
                    .clip(FakeFrameShapes.pill)
                    .background(color)
            )
        }
        Box(
            Modifier
                .size(7.dp)
                .clip(FakeFrameShapes.pill)
                .background(color)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CreatorLogoBadge(
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val ctx = LocalContext.current
    val feedback = LocalFeedback.current
    val showSnackbar = LocalShowSnackbar.current
    val scope = rememberCoroutineScope()
    val sunflowerRotation = remember { Animatable(0f) }
    val avatarScale = remember { Animatable(1f) }
    val interactionSource = remember { MutableInteractionSource() }

    fun triggerCheerfulBounce() {
        feedback?.trigger(HapticEvent.SELECT)
        if (!animationsOn) return
        scope.launch {
            avatarScale.animateTo(1.10f, MotionTokens.bouncySpring())
            avatarScale.animateTo(1f, MotionTokens.gentleSpring())
        }
        scope.launch {
            sunflowerRotation.animateTo(
                targetValue = sunflowerRotation.value + 180f,
                animationSpec = tween(durationMillis = 520, easing = MotionTokens.easeWheelDecel)
            )
        }
    }

    fun openGitHubProfile() {
        feedback?.trigger(HapticEvent.SUCCESS)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, GITHUB_PROFILE_URL.toUri())
            ctx.startActivity(intent)
        }.onFailure {
            showSnackbar?.invoke("Could not open browser for GitHub.", null, null)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .graphicsLayer {
                    scaleX = avatarScale.value
                    scaleY = avatarScale.value
                }
                .pressScale(interactionSource, animationsOn)
                .clip(FakeFrameShapes.card)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClickLabel = "Animate logo",
                    onClick = { triggerCheerfulBounce() },
                    onDoubleClick = { openGitHubProfile() }
                )
                .semantics { contentDescription = "Made by Aayush. Double-tap to open GitHub." }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .clip(FakeFrameShapes.pill)
                    .border(
                        width = 2.5.dp,
                        color = if (p.isDark) Color(0xFFFFCA3A) else Color(0xFFD97706),
                        shape = FakeFrameShapes.pill
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_creator_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(FakeFrameShapes.pill)
                )
            }
            SunflowerIcon(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .graphicsLayer { rotationZ = sunflowerRotation.value }
            )
        }
        Text(
            text = "Made by Aayush",
            style = MaterialTheme.typography.labelSmall,
            color = p.textMuted.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

@Composable
fun WhatsNewHomeContent(
    animationsOn: Boolean,
    onBackToGames: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenAppearanceSettings: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    var showPreviousVersion by remember { mutableStateOf(false) }
    val latest = FAKE_FRAME_RELEASES.first()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StaggeredEntry(index = 0, animationsOn = animationsOn) {
            ExpressiveHeroCard(
                cornerIndex = 0,
                containerColor = p.lemon,
                blobColor = p.softCoral,
                animationsOn = animationsOn,
                onClick = onBackToGames
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(SizeTokens.avatarLarge)
                            .clip(FakeFrameShapes.pill)
                            .background(p.onLemon.copy(alpha = 0.88f))
                    ) {
                        SunflowerIcon(modifier = Modifier.size(32.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Surface(
                            shape = FakeFrameShapes.badge,
                            color = p.onLemon.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = "RELEASE v${latest.versionName}",
                                color = p.lemon,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                            )
                        }
                        Text(
                            text = latest.headline,
                            style = MaterialTheme.typography.headlineMedium,
                            color = p.onLemon
                        )
                        Text(
                            text = latest.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = p.onLemon.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        latest.sections.forEachIndexed { idx, section ->
            StaggeredEntry(index = idx + 1, animationsOn = animationsOn) {
                Surface(
                    shape = expressiveCardShape(idx + 1),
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = if (idx == 0) p.coral else p.surfaceHigh
                            ) {
                                Text(
                                    text = section.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (idx == 0) p.onCoral else p.accentText,
                                    modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = Spacing.xs)
                                )
                            }
                        }

                        section.items.forEach { bullet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    Modifier
                                        .padding(top = 7.dp)
                                        .size(6.dp)
                                        .clip(FakeFrameShapes.pill)
                                        .background(p.accentText)
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = p.textMuted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        val olderReleases = FAKE_FRAME_RELEASES.drop(1)
        if (olderReleases.isNotEmpty()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ExpressiveTextAction(
                    label = if (showPreviousVersion) "Hide earlier updates" else "Show earlier updates",
                    color = p.accentText,
                    onClick = { showPreviousVersion = !showPreviousVersion }
                )
            }
            if (showPreviousVersion) {
                olderReleases.forEachIndexed { idx, old ->
                    Surface(
                        shape = expressiveCardShape(idx),
                        color = p.surface,
                        border = BorderStroke(1.dp, p.outline.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.gutter),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Text(old.headline, style = MaterialTheme.typography.titleMedium, color = p.text)
                            Text(old.subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                            old.sections.forEach { sec ->
                                Text(
                                    text = sec.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = p.accentText
                                )
                                sec.items.forEach { item ->
                                    Text(
                                        text = "• $item",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            ExpressiveSecondaryButton(
                label = "Wallpaper theme",
                containerColor = p.surfaceHigh,
                contentColor = p.text,
                animationsOn = animationsOn,
                onClick = onOpenAppearanceSettings,
                modifier = Modifier.weight(1f)
            )
            ExpressiveSecondaryButton(
                label = "Feedback",
                containerColor = p.surfaceHigh,
                contentColor = p.text,
                animationsOn = animationsOn,
                onClick = onOpenFeedback,
                modifier = Modifier.weight(1f)
            )
        }

        ExpressivePrimaryButton(
            label = "Back to Games",
            containerColor = p.coral,
            contentColor = p.onCoral,
            animationsOn = animationsOn,
            onClick = onBackToGames
        )

        CreatorLogoBadge(animationsOn = animationsOn)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    themeMode: String,
    offlineCatalogSize: Int,
    lastTrackedScreen: String = "home",
    initialKind: FeedbackKind = FeedbackKind.FEATURE,
    initialTitle: String = "",
    animationsOn: Boolean = true,
    onBack: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val ctx = LocalContext.current
    val feedback = LocalFeedback.current
    val scope = rememberCoroutineScope()

    var kind by remember(initialKind) { mutableStateOf(initialKind) }
    var titleInput by remember(initialTitle) { mutableStateOf(initialTitle.take(100)) }
    var detailsInput by remember { mutableStateOf("") }
    var attachments by remember { mutableStateOf<List<FeedbackAttachmentMeta>>(emptyList()) }
    var includeDiagnostics by remember { mutableStateOf(true) }
    var titleFocused by remember { mutableStateOf(false) }
    var detailsFocused by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var noticeError by remember { mutableStateOf(false) }

    val pickScreenshots = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_FEEDBACK_SCREENSHOTS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val metas = withContext(Dispatchers.IO) {
                uris.map { readAttachmentMeta(ctx, it) }
            }
            val (merged, warn) = tryMergeFeedbackAttachments(attachments, metas)
            val addedCount = merged.size - attachments.size
            attachments = merged
            if (warn != null) {
                noticeError = addedCount == 0
                notice = warn
                feedback?.trigger(if (addedCount > 0) HapticEvent.SELECT else HapticEvent.ERROR)
            } else if (addedCount > 0) {
                noticeError = false
                notice = "Attached $addedCount screenshot(s)."
                feedback?.trigger(HapticEvent.SUCCESS)
            }
        }
    }

    val diagnosticsBlock = remember(themeMode, offlineCatalogSize, lastTrackedScreen) {
        buildFeedbackDiagnostics(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            deviceName = listOfNotNull(Build.MANUFACTURER, Build.MODEL)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(" ")
                .ifBlank { "Android device" },
            themeMode = themeMode,
            offlineCatalogSize = offlineCatalogSize,
            lastScreen = lastTrackedScreen
        )
    }

    val fullMarkdown = remember(kind, titleInput, detailsInput, includeDiagnostics, diagnosticsBlock) {
        val header = titleInput.trim().let {
            if (it.isEmpty()) "${kind.prefix} FakeFrames Party feedback" else "${kind.prefix} $it"
        }
        "$header\n\n" + buildFeedbackMarkdown(kind, detailsInput, includeDiagnostics, diagnosticsBlock)
    }

    fun openGitHubIssue() {
        val url = buildFeedbackIssueQueryUrl(
            kind = kind,
            title = titleInput,
            details = detailsInput,
            includeDiagnostics = includeDiagnostics,
            diagnosticsBlock = diagnosticsBlock
        )
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, url.toUri())
            ctx.startActivity(intent)
            noticeError = false
            notice = "Opened GitHub Issues form in your browser."
            feedback?.trigger(HapticEvent.SUCCESS)
        }.onFailure {
            noticeError = true
            notice = "No browser found to open GitHub. Use Email or Copy below."
            feedback?.trigger(HapticEvent.ERROR)
        }
    }

    fun openEmailOrShareFallback(): Boolean {
        val supportEmail = BuildConfig.FEEDBACK_SUPPORT_EMAIL.trim()
        val subject = titleInput.trim().let {
            if (it.isEmpty()) "${kind.prefix} FakeFrames Party feedback" else "${kind.prefix} $it"
        }
        val body = buildFeedbackMarkdown(kind, detailsInput, includeDiagnostics, diagnosticsBlock)
        val shotUris = attachments.map { it.uriString.toUri() }

        val launched = if (shotUris.isEmpty()) {
            val mailUri = buildFeedbackMailtoUri(
                supportEmail = supportEmail,
                kind = kind,
                title = titleInput,
                details = detailsInput,
                includeDiagnostics = includeDiagnostics,
                diagnosticsBlock = diagnosticsBlock
            )
            runCatching {
                val intent = Intent(Intent.ACTION_SENDTO, mailUri.toUri())
                ctx.startActivity(Intent.createChooser(intent, "Send report via Email"))
                true
            }.getOrDefault(false)
        } else {
            runCatching {
                val action = if (shotUris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE
                val sendIntent = Intent(action).apply {
                    type = "image/*"
                    if (supportEmail.isNotEmpty()) {
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(supportEmail))
                    }
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    if (shotUris.size == 1) {
                        putExtra(Intent.EXTRA_STREAM, shotUris.first())
                    } else {
                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(shotUris))
                    }
                    val clip = ClipData.newRawUri("Feedback screenshots", shotUris.first())
                    shotUris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                    clipData = clip
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(sendIntent, "Send report with screenshots"))
                true
            }.getOrDefault(false)
        }

        if (launched) {
            noticeError = false
            notice = if (shotUris.isEmpty()) {
                "Opened your email app with the report pre-filled."
            } else {
                "Opened email app with ${shotUris.size} screenshot(s) attached."
            }
            feedback?.trigger(HapticEvent.SUCCESS)
            return true
        }
        val launchedShare = runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                if (supportEmail.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(supportEmail))
                }
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, fullMarkdown)
            }
            ctx.startActivity(Intent.createChooser(shareIntent, "Send FakeFrames Party feedback"))
            true
        }.getOrDefault(false)
        if (launchedShare) {
            noticeError = false
            notice = "Opened share sheet to send your report."
            feedback?.trigger(HapticEvent.SUCCESS)
            return true
        }
        return false
    }

    fun sendReport() {
        if (isSending) return
        if (!validateFeedbackDraft(titleInput, detailsInput)) {
            noticeError = true
            notice = "Please add a short summary or details before sending."
            feedback?.trigger(HapticEvent.ERROR)
            return
        }
        val endpoint = BuildConfig.FEEDBACK_ENDPOINT_URL.trim()
        if (endpoint.isNotEmpty()) {
            val payload = buildFeedbackJsonPayload(
                kind = kind,
                title = titleInput,
                details = detailsInput,
                includeDiagnostics = includeDiagnostics,
                diagnosticsBlock = diagnosticsBlock,
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE
            )
            isSending = true
            notice = ""
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    submitFeedbackToEndpoint(endpoint, payload)
                }
                isSending = false
                noticeError = !res.success
                notice = res.message
                if (res.success) {
                    titleInput = ""
                    detailsInput = ""
                    feedback?.trigger(HapticEvent.SUCCESS)
                } else {
                    feedback?.trigger(HapticEvent.ERROR)
                }
            }
        } else {
            if (!openEmailOrShareFallback()) {
                noticeError = true
                notice = "No email or sharing app found. Use GitHub or Copy below."
                feedback?.trigger(HapticEvent.ERROR)
            }
        }
    }

    PinnedScreenScaffold(
        bottomBar = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                ExpressivePrimaryButton(
                    label = if (isSending) "Sending report…" else "Send report",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = !isSending,
                    animationsOn = animationsOn,
                    onClick = { sendReport() }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    ExpressiveSecondaryButton(
                        label = "Email",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = {
                            if (!validateFeedbackDraft(titleInput, detailsInput)) {
                                noticeError = true
                                notice = "Please add a short summary or details first."
                                feedback?.trigger(HapticEvent.ERROR)
                            } else if (!openEmailOrShareFallback()) {
                                noticeError = true
                                notice = "No email app found on this device. Use Copy below."
                                feedback?.trigger(HapticEvent.ERROR)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveSecondaryButton(
                        label = "GitHub",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = { openGitHubIssue() },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveSecondaryButton(
                        label = "Copy",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("FakeFrames Party Feedback", fullMarkdown))
                            noticeError = false
                            notice = "Copied report text to clipboard."
                            feedback?.trigger(HapticEvent.SUCCESS)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) {
        ScreenHeader(
            title = "Feedback & Bugs",
            backDescription = "Back to Settings",
            onBack = onBack
        )

        Text(
            text = "Share an idea or bug report with optional screenshots. Tapping Send opens your email app ready to send.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SectionLabel("FEEDBACK TYPE")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                FeedbackKind.entries.forEach { entry ->
                    val selected = kind == entry
                    ExpressiveChip(
                        label = entry.label,
                        selected = selected,
                        selectedColor = if (entry == FeedbackKind.BUG) p.pink else p.sky,
                        selectedContentColor = if (entry == FeedbackKind.BUG) p.onPink else p.onSky,
                        animationsOn = animationsOn,
                        onClick = { kind = entry }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SectionLabel("SHORT SUMMARY")
            TextField(
                value = titleInput,
                onValueChange = { titleInput = it.take(100) },
                singleLine = true,
                placeholder = { Text(kind.summaryHint, color = p.textMuted) },
                shape = FakeFrameShapes.medium,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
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
                    .onFocusChanged { titleFocused = it.isFocused }
                    .then(
                        if (titleFocused) Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium) else Modifier
                    )
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            SectionLabel("DETAILS")
            TextField(
                value = detailsInput,
                onValueChange = { detailsInput = it.take(1000) },
                minLines = 4,
                maxLines = 8,
                placeholder = { Text(kind.detailsHint, color = p.textMuted) },
                shape = FakeFrameShapes.medium,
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
                    .onFocusChanged { detailsFocused = it.isFocused }
                    .then(
                        if (detailsFocused) Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium) else Modifier
                    )
            )
        }

        ExpressiveSwitchRow(
            title = "Include app & device info",
            subtitle = "Attaches version v${BuildConfig.VERSION_NAME}, Android API, last visited screen ($lastTrackedScreen), and palette mode — never personal data",
            checked = includeDiagnostics,
            animationsOn = animationsOn,
            onCheckedChange = { includeDiagnostics = it }
        )

        Surface(
            shape = expressiveCardShape(1),
            color = p.surface,
            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val attachedTotal = attachments.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Screenshots (optional)", style = MaterialTheme.typography.titleSmall, color = p.text)
                        Text(
                            text = "${attachments.size}/$MAX_FEEDBACK_SCREENSHOTS attached · ${formatAttachmentSize(attachedTotal)} / 10 MB",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    }
                    if (attachments.size < MAX_FEEDBACK_SCREENSHOTS) {
                        ExpressiveChip(
                            label = "+ Attach",
                            selected = false,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                pickScreenshots.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    } else {
                        Surface(
                            shape = FakeFrameShapes.pill,
                            color = p.surfaceHigh,
                            border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "Max $MAX_FEEDBACK_SCREENSHOTS",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.textMuted,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                            )
                        }
                    }
                }
                if (attachments.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        attachments.forEach { item ->
                            androidx.compose.runtime.key(item.uriString) {
                                Surface(
                                    shape = FakeFrameShapes.pill,
                                    color = p.surfaceHigh,
                                    border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                        modifier = Modifier.padding(start = Spacing.md, end = Spacing.xs, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = "${item.displayName} (${formatAttachmentSize(item.sizeBytes)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(end = Spacing.xs)
                                        )
                                        Surface(
                                            onClick = {
                                                attachments = attachments.filterNot { it.uriString == item.uriString }
                                                feedback?.trigger(HapticEvent.TAP)
                                            },
                                            shape = FakeFrameShapes.pill,
                                            color = p.surface,
                                            modifier = Modifier
                                                .size(SizeTokens.minTouchTarget)
                                                .semantics { contentDescription = "Remove screenshot ${item.displayName}" }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                CloseCrossIcon(tint = p.dangerText, modifier = Modifier.size(14.dp))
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

        if (notice.isNotBlank()) {
            Text(
                text = notice,
                color = if (noticeError) p.dangerText else p.successText,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        CreatorLogoBadge(animationsOn = animationsOn)

        Spacer(Modifier.height(Spacing.xs))
    }
}
