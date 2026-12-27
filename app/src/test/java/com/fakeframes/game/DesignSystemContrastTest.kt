package com.fakeframes.game

import androidx.compose.ui.graphics.Color
import com.fakeframes.game.games.GameCategory
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemContrastTest {

    private fun sampleDynamicWallpaperPalettes(): List<FakeFramePalette> = listOf(
        // Warm Sunset wallpaper (dark & light)
        buildDynamicPaletteFromTokens(
            id = "dyn_sunset_dark",
            label = "Wallpaper Sunset Dark",
            dark = true,
            primary = Color(0xFFFFB59D),
            secondary = Color(0xFFE7BDB0),
            tertiary = Color(0xFFD5C68E),
            error = Color(0xFFFF6B9E),
            background = Color(0xFF1A110F),
            surface = Color(0xFF231917),
            surfaceContainerHigh = Color(0xFF322825),
            surfaceContainerHighest = Color(0xFF3D322F),
            onSurface = Color(0xFFF1DFDA),
            onSurfaceVariant = Color(0xFFD8C2BC),
            outline = Color(0xFFA08C87)
        ),
        buildDynamicPaletteFromTokens(
            id = "dyn_sunset_light",
            label = "Wallpaper Sunset Light",
            dark = false,
            primary = Color(0xFF8F4C38),
            secondary = Color(0xFF77574D),
            tertiary = Color(0xFF695E2F),
            error = Color(0xFFB91C4C),
            background = Color(0xFFFFF8F6),
            surface = Color(0xFFFCEAE5),
            surfaceContainerHigh = Color(0xFFF0DED9),
            surfaceContainerHighest = Color(0xFFEAD9D4),
            onSurface = Color(0xFF231917),
            onSurfaceVariant = Color(0xFF53433F),
            outline = Color(0xFF85736E)
        ),
        // Forest Sage wallpaper (dark & light, includes mid-luminance accent check)
        buildDynamicPaletteFromTokens(
            id = "dyn_forest_dark",
            label = "Wallpaper Forest Dark",
            dark = true,
            primary = Color(0xFF9DD49C),
            secondary = Color(0xFFB8CCB4),
            tertiary = Color(0xFFA1CED5),
            error = Color(0xFFFF6B9E),
            background = Color(0xFF101410),
            surface = Color(0xFF181D18),
            surfaceContainerHigh = Color(0xFF272B26),
            surfaceContainerHighest = Color(0xFF313631),
            onSurface = Color(0xFFE0E4DC),
            onSurfaceVariant = Color(0xFFC2C9BE),
            outline = Color(0xFF8C9389)
        ),
        buildDynamicPaletteFromTokens(
            id = "dyn_forest_light",
            label = "Wallpaper Forest Light",
            dark = false,
            primary = Color(0xFF37693B),
            secondary = Color(0xFF526350),
            tertiary = Color(0xFF39656C),
            error = Color(0xFFB91C4C),
            background = Color(0xFFF7FBF2),
            surface = Color(0xFFECEFE6),
            surfaceContainerHigh = Color(0xFFE0E4DC),
            surfaceContainerHighest = Color(0xFFDADED6),
            onSurface = Color(0xFF181D18),
            onSurfaceVariant = Color(0xFF424940),
            outline = Color(0xFF72796F)
        )
    )

    private fun allTestPalettes(): List<FakeFramePalette> {
        val customHues = (0..330 step 30).flatMap { hue ->
            listOf(
                buildCustomPalette(hue.toFloat(), dark = false),
                buildCustomPalette(hue.toFloat(), dark = true)
            )
        }
        return BuiltInPalettes + customHues + sampleDynamicWallpaperPalettes()
    }

    @Test
    fun allBuiltInAndCustomPalettesMeetWcagAaForAllForegroundText() {
        for (p in allTestPalettes()) {
            val surfaces = listOf("bg" to p.bg, "surface" to p.surface, "surfaceHigh" to p.surfaceHigh)
            for ((sName, bg) in surfaces) {
                assertTrue("${p.id} text on $sName >= 4.5", contrastRatio(p.text, bg) >= 4.5f)
                assertTrue("${p.id} textMuted on $sName >= 4.5", contrastRatio(p.textMuted, bg) >= 4.5f)
                assertTrue("${p.id} accentText on $sName >= 4.5", contrastRatio(p.accentText, bg) >= 4.5f)
                assertTrue("${p.id} successText on $sName >= 4.5", contrastRatio(p.successText, bg) >= 4.5f)
                assertTrue("${p.id} dangerText on $sName >= 4.5", contrastRatio(p.dangerText, bg) >= 4.5f)
                assertTrue("${p.id} infoText on $sName >= 4.5", contrastRatio(p.infoText, bg) >= 4.5f)
            }

            assertTrue("${p.id} onCoral on coral >= 4.5", contrastRatio(p.onCoral, p.coral) >= 4.5f)
            assertTrue("${p.id} onLemon on lemon >= 4.5", contrastRatio(p.onLemon, p.lemon) >= 4.5f)
            assertTrue("${p.id} onMint on mint >= 4.5", contrastRatio(p.onMint, p.mint) >= 4.5f)
            assertTrue("${p.id} onSky on sky >= 4.5", contrastRatio(p.onSky, p.sky) >= 4.5f)
            assertTrue("${p.id} onPink on pink >= 4.5", contrastRatio(p.onPink, p.pink) >= 4.5f)

            for (cat in GameCategory.entries) {
                val (bg, fg) = cat.badgeColors(p)
                assertTrue("${p.id} category ${cat.label} badge contrast >= 4.5", contrastRatio(fg, bg) >= 4.5f)
            }

            for (spec in playerColorPalette(p)) {
                assertTrue(
                    "${p.id} player chip ${spec.name} contrast >= 4.5",
                    contrastRatio(spec.onFill, spec.fill) >= 4.5f
                )
            }
        }
    }
}
