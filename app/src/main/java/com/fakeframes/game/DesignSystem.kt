package com.fakeframes.game

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

object Spacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val gutter: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object SizeTokens {
    val minTouchTarget: Dp = 48.dp
    val iconControl: Dp = 48.dp
    val avatarSmall: Dp = 32.dp
    val avatarDefault: Dp = 48.dp
    val avatarLarge: Dp = 56.dp
    val buttonPrimaryHeight: Dp = 56.dp
    val buttonSecondaryHeight: Dp = 48.dp
    val timerRingSize: Dp = 56.dp
    val timerRingStroke: Dp = 5.dp
    val rosterRowMinHeight: Dp = 72.dp
    val maxTabletWidth: Dp = 680.dp
}

object FakeFrameShapes {
    val small: Shape = RoundedCornerShape(12.dp)
    val medium: Shape = RoundedCornerShape(16.dp)
    val card: Shape = RoundedCornerShape(24.dp)
    val hero: Shape = RoundedCornerShape(32.dp)
    val pill: Shape = CircleShape
}

object MotionTokens {
    const val DURATION_FAST = 120
    const val DURATION_BASE = 250
    const val DURATION_SLOW = 400
    const val DURATION_FLIP = 440
    const val DURATION_WHEEL_SPIN = 3400
    const val STAGGER_STEP_MS = 40
    const val MAX_STAGGER_ITEMS = 8

    val easeStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val easeEmphasized = CubicBezierEasing(0.3f, 0f, 0f, 1f)
    val easeFlip = CubicBezierEasing(0.22f, 0.85f, 0.30f, 1.0f)
    val easeWheelDecel = CubicBezierEasing(0.08f, 0.92f, 0.16f, 1.0f)

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = 400f
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

val BricolageFontFamily = FontFamily(
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
    Font(R.font.bricolage_grotesque_extrabold, FontWeight.ExtraBold)
)

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_bold, FontWeight.Bold)
)

val FakeFrameTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-1.1).sp
    ),
    displaySmall = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = BricolageFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = DmSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Immutable
data class FakeFramePalette(
    val id: String,
    val label: String,
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val text: Color,
    val textMuted: Color,
    val outline: Color,
    val toggleOffTrack: Color,
    val coral: Color,
    val onCoral: Color,
    val softCoral: Color,
    val lemon: Color,
    val onLemon: Color,
    val mint: Color,
    val onMint: Color,
    val sky: Color,
    val onSky: Color,
    val pink: Color,
    val onPink: Color,
    val softPink: Color
) {
    val dotColors: List<Color> get() = listOf(coral, lemon, mint)

    /** High-contrast warm accent text (>= 4.5:1 against all surface elevations, including Sunny Side & Retro Reel). */
    val accentText: Color
        get() = ensureReadableText(
            preferred = if (isDark) lemon else Color(0xFF7A4E00),
            surfaces = listOf(bg, surface, surfaceHigh, surfaceHighest),
            isDark = isDark
        )

    /** High-contrast positive/mint text (>= 4.5:1 against all surface elevations). */
    val successText: Color
        get() = ensureReadableText(
            preferred = if (isDark) mint else Color(0xFF0A6642),
            surfaces = listOf(bg, surface, surfaceHigh, surfaceHighest),
            isDark = isDark
        )

    /** High-contrast error/warning text (>= 4.5:1 against all surface elevations). */
    val dangerText: Color
        get() = ensureReadableText(
            preferred = if (isDark) softPink else Color(0xFF9F164D),
            surfaces = listOf(bg, surface, surfaceHigh, surfaceHighest),
            isDark = isDark
        )

    /** High-contrast info/sky text (>= 4.5:1 against all surface elevations). */
    val infoText: Color
        get() = ensureReadableText(
            preferred = if (isDark) sky else Color(0xFF0E4FA8),
            surfaces = listOf(bg, surface, surfaceHigh, surfaceHighest),
            isDark = isDark
        )
}

fun ensureReadableText(
    preferred: Color,
    surfaces: List<Color>,
    isDark: Boolean,
    minRatio: Float = 4.5f
): Color {
    if (surfaces.all { contrastRatio(preferred, it) >= minRatio }) return preferred
    val fallback = if (isDark) Color.White else Color(0xFF140D24)
    for (step in 1..20) {
        val t = step / 20f
        val blended = Color(
            red = preferred.red + (fallback.red - preferred.red) * t,
            green = preferred.green + (fallback.green - preferred.green) * t,
            blue = preferred.blue + (fallback.blue - preferred.blue) * t,
            alpha = 1f
        )
        if (surfaces.all { contrastRatio(blended, it) >= minRatio }) return blended
    }
    return fallback
}

fun contrastRatio(a: Color, b: Color): Float {
    val l1 = maxOf(a.luminance(), b.luminance())
    val l2 = minOf(a.luminance(), b.luminance())
    return (l1 + 0.05f) / (l2 + 0.05f)
}

fun bestInkFor(background: Color): Color {
    val darkInk = Color(0xFF140D24)
    return if (contrastRatio(background, darkInk) >= contrastRatio(background, Color.White)) {
        darkInk
    } else {
        Color.White
    }
}

val MidnightPartyPalette = FakeFramePalette(
    id = "midnight",
    label = "Midnight Party",
    isDark = true,
    bg = Color(0xFF1A1033),
    surface = Color(0xFF2A1D47),
    surfaceHigh = Color(0xFF33264F),
    surfaceHighest = Color(0xFF44336A),
    text = Color(0xFFFFFFFF),
    textMuted = Color(0xFFC9BDE8),
    outline = Color(0xFF8E7FB5),
    toggleOffTrack = Color(0xFF5B4B82),
    coral = Color(0xFFFF6B5A),
    onCoral = Color(0xFF2A0C08),
    softCoral = Color(0xFFFF9A8C),
    lemon = Color(0xFFFFD43B),
    onLemon = Color(0xFF2B2100),
    mint = Color(0xFF3DDC97),
    onMint = Color(0xFF06251A),
    sky = Color(0xFF4DA3FF),
    onSky = Color(0xFF06203F),
    pink = Color(0xFFFF5FA2),
    onPink = Color(0xFF2E0719),
    softPink = Color(0xFFFF8FBE)
)

val SunnySidePalette = FakeFramePalette(
    id = "sunny",
    label = "Sunny Side",
    isDark = false,
    bg = Color(0xFFFFF8E1),
    surface = Color(0xFFFFE9A8),
    surfaceHigh = Color(0xFFFFDF85),
    surfaceHighest = Color(0xFFF6CB5C),
    text = Color(0xFF2B1B04),
    textMuted = Color(0xFF4E3511),
    outline = Color(0xFF8C6830),
    toggleOffTrack = Color(0xFFCBB17B),
    coral = Color(0xFFD4431E),
    onCoral = Color(0xFFFFFFFF),
    softCoral = Color(0xFFF38364),
    lemon = Color(0xFFF3B700),
    onLemon = Color(0xFF2B1B04),
    mint = Color(0xFF16A46B),
    onMint = Color(0xFF052116),
    sky = Color(0xFF1E6FD9),
    onSky = Color(0xFFFFFFFF),
    pink = Color(0xFFD13478),
    onPink = Color(0xFFFFFFFF),
    softPink = Color(0xFFEB6BA2)
)

val NeonArcadePalette = FakeFramePalette(
    id = "neon",
    label = "Neon Arcade",
    isDark = true,
    bg = Color(0xFF061920),
    surface = Color(0xFF0B2A33),
    surfaceHigh = Color(0xFF123945),
    surfaceHighest = Color(0xFF1A4B5A),
    text = Color(0xFFFFFFFF),
    textMuted = Color(0xFFB1DDE7),
    outline = Color(0xFF4F93A6),
    toggleOffTrack = Color(0xFF2B5967),
    coral = Color(0xFFFF4FD8),
    onCoral = Color(0xFF2A0322),
    softCoral = Color(0xFFFF8BE6),
    lemon = Color(0xFF7CFF6B),
    onLemon = Color(0xFF062903),
    mint = Color(0xFF35D4FF),
    onMint = Color(0xFF03232D),
    sky = Color(0xFF35D4FF),
    onSky = Color(0xFF03232D),
    pink = Color(0xFFFF4FD8),
    onPink = Color(0xFF2A0322),
    softPink = Color(0xFFFF8BE6)
)

val RetroReelPalette = FakeFramePalette(
    id = "retro",
    label = "Retro Reel",
    isDark = false,
    bg = Color(0xFFFBF1E7),
    surface = Color(0xFFF4D9C2),
    surfaceHigh = Color(0xFFEBC5A6),
    surfaceHighest = Color(0xFFDFB08A),
    text = Color(0xFF2E1B12),
    textMuted = Color(0xFF523528),
    outline = Color(0xFF8A6552),
    toggleOffTrack = Color(0xFFC5A491),
    coral = Color(0xFFB8442B),
    onCoral = Color(0xFFFFFFFF),
    softCoral = Color(0xFFD66E57),
    lemon = Color(0xFFD99A21),
    onLemon = Color(0xFF2B1C00),
    mint = Color(0xFF2F6B6B),
    onMint = Color(0xFFFFFFFF),
    sky = Color(0xFF2E5E8A),
    onSky = Color(0xFFFFFFFF),
    pink = Color(0xFFAA3C62),
    onPink = Color(0xFFFFFFFF),
    softPink = Color(0xFFCD6B8E)
)

val AmoledBlackPalette = MidnightPartyPalette.copy(
    id = "amoled",
    label = "AMOLED Black",
    isDark = true,
    bg = Color(0xFF000000),
    surface = Color(0xFF12101B),
    surfaceHigh = Color(0xFF1B1829),
    surfaceHighest = Color(0xFF28223A),
    toggleOffTrack = Color(0xFF423A5C)
)

val BuiltInPalettes: List<FakeFramePalette> = listOf(
    MidnightPartyPalette,
    SunnySidePalette,
    NeonArcadePalette,
    RetroReelPalette,
    AmoledBlackPalette
)

private fun hslColor(hue: Float, sat: Float, light: Float): Color {
    val h = ((hue % 360f) + 360f) % 360f
    val c = (1f - abs(2f * light - 1f)) * sat
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = light - c / 2f
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f)
    )
}

private fun ensureContrastAccent(hue: Float, sat: Float, darkBg: Boolean): Color {
    var l = if (darkBg) 0.72f else 0.42f
    var color = hslColor(hue, sat, l)
    if (darkBg) {
        val ink = Color(0xFF140D24)
        while (contrastRatio(color, ink) < 5.5f && l < 0.88f) {
            l += 0.02f
            color = hslColor(hue, sat, l)
        }
    } else {
        while (contrastRatio(color, Color.White) < 4.8f && l > 0.16f) {
            l -= 0.02f
            color = hslColor(hue, sat, l)
        }
    }
    return color
}

fun buildCustomPalette(hue: Float, dark: Boolean): FakeFramePalette {
    val h = ((hue % 360f) + 360f) % 360f
    val accent = ensureContrastAccent(h, 0.80f, dark)
    val base = if (dark) MidnightPartyPalette else SunnySidePalette
    return if (dark) {
        base.copy(
            id = "custom_dark",
            label = "Custom dark",
            bg = hslColor(h, 0.34f, 0.09f),
            surface = hslColor(h, 0.30f, 0.16f),
            surfaceHigh = hslColor(h, 0.28f, 0.21f),
            surfaceHighest = hslColor(h, 0.26f, 0.28f),
            text = Color.White,
            textMuted = hslColor(h, 0.24f, 0.78f),
            outline = hslColor(h, 0.32f, 0.56f),
            coral = accent,
            onCoral = bestInkFor(accent),
            softCoral = hslColor(h, 0.75f, 0.80f)
        )
    } else {
        base.copy(
            id = "custom_light",
            label = "Custom light",
            bg = hslColor(h, 0.42f, 0.96f),
            surface = hslColor(h, 0.44f, 0.88f),
            surfaceHigh = hslColor(h, 0.44f, 0.83f),
            surfaceHighest = hslColor(h, 0.42f, 0.76f),
            text = Color(0xFF1A1423),
            textMuted = Color(0xFF3E344D),
            outline = hslColor(h, 0.30f, 0.44f),
            coral = accent,
            onCoral = bestInkFor(accent),
            softCoral = hslColor(h, 0.65f, 0.62f)
        )
    }
}

fun resolvePalette(themeMode: String, customHue: Float, systemDark: Boolean): FakeFramePalette =
    when (themeMode) {
        "midnight", "dark" -> MidnightPartyPalette
        "sunny", "light" -> SunnySidePalette
        "neon" -> NeonArcadePalette
        "retro" -> RetroReelPalette
        "amoled" -> AmoledBlackPalette
        "custom_dark" -> buildCustomPalette(customHue, dark = true)
        "custom_light" -> buildCustomPalette(customHue, dark = false)
        else -> if (systemDark) MidnightPartyPalette else SunnySidePalette // "system" follows device on first launch
    }

val LocalFakeFramePalette = staticCompositionLocalOf { MidnightPartyPalette }

fun expressiveCardShape(cornerIndex: Int): Shape {
    val big = 40.dp
    val small = 16.dp
    return when (cornerIndex.mod(4)) {
        0 -> RoundedCornerShape(topStart = big, topEnd = big, bottomEnd = small, bottomStart = big)
        1 -> RoundedCornerShape(topStart = big, topEnd = big, bottomEnd = big, bottomStart = small)
        2 -> RoundedCornerShape(topStart = small, topEnd = big, bottomEnd = big, bottomStart = big)
        else -> RoundedCornerShape(topStart = big, topEnd = small, bottomEnd = big, bottomStart = big)
    }
}

val ExpressivePrimaryButtonShape = RoundedCornerShape(
    topStart = 32.dp,
    topEnd = 32.dp,
    bottomEnd = 32.dp,
    bottomStart = 14.dp
)

fun avatarShapeForIndex(index: Int): Shape =
    if (index % 2 == 0) CircleShape else RoundedCornerShape(16.dp)

fun avatarShapeNameForIndex(index: Int): String =
    if (index % 2 == 0) "Circle" else "Rounded square"

@Immutable
data class PlayerColorSpec(val name: String, val fill: Color) {
    val onFill: Color get() = bestInkFor(fill)
}

fun playerColorPalette(p: FakeFramePalette): List<PlayerColorSpec> = listOf(
    PlayerColorSpec("Coral", p.coral),
    PlayerColorSpec("Lemon", p.lemon),
    PlayerColorSpec("Mint", p.mint),
    PlayerColorSpec("Sky", p.sky),
    PlayerColorSpec("Pink", p.pink),
    PlayerColorSpec("Soft Coral", p.softCoral),
    PlayerColorSpec("Soft Pink", p.softPink),
    PlayerColorSpec("Teal", Color(0xFF28B899)),
    PlayerColorSpec("Cobalt", Color(0xFF3E7BFA)),
    PlayerColorSpec("Gold", Color(0xFFF5B731)),
    PlayerColorSpec("Berry", Color(0xFFD9468F)),
    PlayerColorSpec("Lime", Color(0xFF7AD957)),
    PlayerColorSpec("Tangerine", Color(0xFFFF884D)),
    PlayerColorSpec("Periwinkle", Color(0xFF8B80FF)),
    PlayerColorSpec("Cyan", Color(0xFF3FD5EB)),
    PlayerColorSpec("Rose", Color(0xFFFF6D8A)),
    PlayerColorSpec("Amber", Color(0xFFFFAC38)),
    PlayerColorSpec("Emerald", Color(0xFF24C97A)),
    PlayerColorSpec("Azure", Color(0xFF66B5FF)),
    PlayerColorSpec("Orchid", Color(0xFFC86BFF))
)

fun areAnimationsAllowed(context: Context, userPrefersAnimations: Boolean): Boolean {
    if (!userPrefersAnimations) return false
    if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return false
    val scale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale > 0f
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FakeFrameTheme(
    themeMode: String,
    customHue: Float,
    animationsOn: Boolean,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val p = remember(themeMode, customHue, systemDark) {
        resolvePalette(themeMode, customHue, systemDark)
    }

    val colorScheme: ColorScheme = remember(p) {
        if (p.isDark) {
            darkColorScheme(
                primary = p.coral,
                onPrimary = p.onCoral,
                primaryContainer = p.surfaceHigh,
                onPrimaryContainer = p.text,
                secondary = p.lemon,
                onSecondary = p.onLemon,
                secondaryContainer = p.surfaceHighest,
                onSecondaryContainer = p.text,
                tertiary = p.mint,
                onTertiary = p.onMint,
                tertiaryContainer = p.surfaceHigh,
                onTertiaryContainer = p.text,
                background = p.bg,
                onBackground = p.text,
                surface = p.surface,
                onSurface = p.text,
                surfaceVariant = p.surfaceHigh,
                onSurfaceVariant = p.textMuted,
                outline = p.outline,
                outlineVariant = p.toggleOffTrack,
                error = p.pink,
                onError = p.onPink,
                errorContainer = p.surfaceHighest,
                onErrorContainer = p.softPink
            )
        } else {
            lightColorScheme(
                primary = p.coral,
                onPrimary = p.onCoral,
                primaryContainer = p.surface,
                onPrimaryContainer = p.text,
                secondary = p.sky,
                onSecondary = p.onSky,
                secondaryContainer = p.surfaceHigh,
                onSecondaryContainer = p.text,
                tertiary = p.mint,
                onTertiary = p.onMint,
                tertiaryContainer = p.surfaceHighest,
                onTertiaryContainer = p.text,
                background = p.bg,
                onBackground = p.text,
                surface = p.surface,
                onSurface = p.text,
                surfaceVariant = p.surfaceHigh,
                onSurfaceVariant = p.textMuted,
                outline = p.outline,
                outlineVariant = p.toggleOffTrack,
                error = Color(0xFFB91C1C),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF7F1D1D)
            )
        }
    }

    val shapes = androidx.compose.runtime.remember {
        Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(32.dp),
            extraLarge = RoundedCornerShape(40.dp)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var curCtx = view.context
            while (curCtx is ContextWrapper && curCtx !is Activity) {
                curCtx = curCtx.baseContext
            }
            val act = curCtx as? Activity
            if (act != null) {
                WindowCompat.getInsetsController(act.window, view).apply {
                    isAppearanceLightStatusBars = !p.isDark
                    isAppearanceLightNavigationBars = !p.isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalFakeFramePalette provides p) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = FakeFrameTypography,
            shapes = shapes,
            content = content
        )
    }
}
