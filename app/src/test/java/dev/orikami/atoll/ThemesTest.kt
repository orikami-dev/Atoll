package dev.orikami.atoll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemesTest {
    @Test fun unknownOrMissingIdGivesDefault() {
        assertEquals("atoll", Themes.byId(null).id)
        assertEquals("atoll", Themes.byId("nope").id)
        assertEquals("sunset", Themes.byId("sunset").id)
    }

    @Test fun idsAreUnique() {
        assertEquals(Themes.ALL.size, Themes.ALL.map { it.id }.toSet().size)
    }

    @Test fun lightAccentsAskForDarkText() {
        assertTrue(Themes.isLight(Themes.byId("amber").accent))
        assertTrue(Themes.isLight(Themes.byId("atoll").accent))
        assertFalse(Themes.isLight(Themes.byId("breeze").accent))
        assertFalse(Themes.isLight(0xFF000000.toInt()))
    }

    private fun luminance(color: Int): Double {
        fun part(shift: Int): Double {
            val c = ((color shr shift) and 0xFF) / 255.0
            return if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * part(16) + 0.7152 * part(8) + 0.0722 * part(0)
    }

    private fun contrast(a: Int, b: Int): Double {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    @Test fun textStaysReadableOnEveryTheme() {
        for (t in Themes.ALL) {
            for (ground in listOf(t.bg, t.card, t.fill)) {
                assertTrue(t.id, contrast(t.secondary, ground) >= 4.5)
                assertTrue(t.id, contrast(Ui.LABEL, ground) >= 7.0)
            }
            assertTrue(t.id + " accent", contrast(t.accent, t.card) >= 3.0)
        }
    }

    @Test fun everyThemeHasItsOwnNight() {
        assertEquals(Themes.ALL.size, Themes.ALL.map { it.bg }.toSet().size)
        assertEquals(Themes.ALL.size, Themes.ALL.map { it.second to it.accent }.toSet().size)
    }
}
