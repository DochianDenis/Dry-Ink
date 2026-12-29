package com.denis.dryink.ui.theme

import androidx.compose.ui.graphics.Color
import com.denis.dryink.domain.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DryInkThemeTest {

    @Test
    fun allThreeThemesHaveUniqueMetadataAndSwatches() {
        assertEquals(3, AppTheme.entries.size)
        assertEquals(3, AppTheme.entries.map { it.id }.toSet().size)
        assertEquals(3, AppTheme.entries.map { it.displayName }.toSet().size)
        assertEquals(3, AppTheme.entries.map { it.description }.toSet().size)

        val palettes = AppTheme.entries.map { dryInkColorsFor(it) }
        assertEquals(3, palettes.map { it.swatchColors }.toSet().size)
        palettes.forEach { palette ->
            assertEquals(4, palette.swatchColors.size)
            assertEquals(4, palette.swatchColors.toSet().size)
        }
    }

    @Test
    fun whitePaperAndOledDarkHaveExpectedSurfaces() {
        val classic = dryInkColorsFor(AppTheme.CLASSIC_PAPER)
        val white = dryInkColorsFor(AppTheme.WHITE_PAPER)
        val oled = dryInkColorsFor(AppTheme.OLED_DARK)

        assertFalse(classic.isDark)
        assertFalse(white.isDark)
        assertTrue(oled.isDark)

        assertEquals(Color(0xFFFFFFFF), white.paperSurface)
        assertEquals(Color(0xFF000000), oled.coverDesk)
        assertEquals(Color(0xFF000000), oled.paperSurface)
        assertNotEquals(classic.paperSurface, white.paperSurface)
        assertNotEquals(white.paperSurface, oled.paperSurface)
    }
}
