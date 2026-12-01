package org.honeycomb.launcher

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import org.honeycomb.launcher.design.HoneycombColors
import org.honeycomb.launcher.design.Native
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class FuzzySearchAndGrayscaleTest {
    private fun ranked(labels: List<String>, query: String): List<String> =
        labels.mapNotNull { label -> fuzzyScore(label, query)?.let { score -> label to score } }
            .sortedWith(compareBy<Pair<String, Int>>({ it.second }, { it.first.lowercase() }))
            .map { it.first }

    private fun contrast(a: Color, b: Color): Float {
        fun lin(v: Float) = if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        fun l(c: Color) = 0.2126f * lin(c.red) + 0.7152f * lin(c.green) + 0.0722f * lin(c.blue)
        val (hi, lo) = listOf(l(a), l(b)).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun chroma(c: Color): Float = maxOf(abs(c.red - c.green), abs(c.green - c.blue), abs(c.red - c.blue))

    @Test
    fun tiersRankPrefixOverAcronymOverSubstringOverSubsequenceOverTypo() {
        // Prefix ("Gmail") beats Acronym ("Google Maps") for "gm"
        val gm = ranked(listOf("Google Maps", "Gmail", "Telegram", "Signal"), "gm")
        assertEquals(listOf("Gmail", "Google Maps"), gm)

        // Exact prefix ("Maps") beats word-boundary prefix ("Google Maps") beats substring ("Sitemap")
        val map = ranked(listOf("Sitemap", "Google Maps", "Maps", "WhatsApp"), "map")
        assertEquals(listOf("Maps", "Google Maps", "Sitemap"), map)

        // CamelCase acronyms: "yt" -> YouTube, "wa" -> WhatsApp
        assertEquals("YouTube", ranked(listOf("Spotify", "YouTube", "Calendar"), "yt").firstOrNull())
        assertEquals("WhatsApp", ranked(listOf("Calendar", "WhatsApp", "Camera"), "wa").firstOrNull())
    }

    @Test
    fun orderedSubsequenceMatchesCommonShortcutsAndRanksTightMatchesFirst() {
        val apps = listOf("WhatsApp", "Spotify", "Calendar", "Google Maps", "Messages", "Camera", "Clock")
        assertEquals("WhatsApp", ranked(apps, "wtsp").firstOrNull())
        assertEquals("Spotify", ranked(apps, "sptfy").firstOrNull())
        assertEquals("Calendar", ranked(apps, "clndr").firstOrNull())
        assertEquals("Google Maps", ranked(apps, "gmaps").firstOrNull())
    }

    @Test
    fun typoToleranceHandlesTranspositionsDeletionsAndSubstitutions() {
        val apps = listOf("Calendar", "Messages", "Spotify", "Google Maps", "Camera", "Clock", "Settings")
        assertEquals("Calendar", ranked(apps, "calnedar").firstOrNull())
        assertEquals("Messages", ranked(apps, "mesages").firstOrNull())
        assertEquals("Spotify", ranked(apps, "spotfiy").firstOrNull())
        assertEquals("Google Maps", ranked(apps, "gogle").firstOrNull())
    }

    @Test
    fun nonMatchesAreExcludedCleanly() {
        val apps = listOf("Calendar", "Messages", "Spotify", "Google Maps", "WhatsApp", "YouTube")
        assertTrue(ranked(apps, "zzzzz").isEmpty())
        assertTrue(ranked(apps, "qwerty").isEmpty())
        assertTrue(ranked(apps, "xz").isEmpty())
    }

    @Test
    fun quickActionsMatchGrayscaleMonochromeAndContrastKeywords() {
        for (q in listOf("grayscale", "greyscale", "monochrome", "contrast", "grayscl")) {
            val ids = matchQuickActions(q).map { it.id }
            assertTrue("Expected settings quick action for '$q', got $ids", "settings" in ids)
        }
        assertTrue(matchQuickActions("g").isEmpty())
        assertTrue("block" in matchQuickActions("reels").map { it.id })
    }

    @Test
    fun monochromeSchemeIsAchromaticAndHighContrastInDarkAndLight() {
        for (dark in listOf(true, false)) {
            val mono = Native.monochrome(dark = dark)
            val ground = Native.ground(mono, dark)
            // Every core UI role is neutral grayscale (R == G == B within rounding tolerance)
            listOf(
                mono.primary, mono.onPrimary, mono.surface, mono.onSurface,
                mono.surfaceContainerHigh, mono.secondaryContainer, mono.onSecondaryContainer,
            ).forEach { c ->
                assertTrue("dark=$dark expected achromatic colour, got $c (chroma=${chroma(c)})", chroma(c) <= 0.02f)
            }
            // High-contrast legibility (WCAG AAA for primary text on ground, AA+ for primary accent)
            assertTrue("dark=$dark onSurface contrast=${contrast(mono.onSurface, ground)}", contrast(mono.onSurface, ground) >= 7.0f)
            assertTrue("dark=$dark primary contrast=${contrast(mono.primary, ground)}", contrast(mono.primary, ground) >= 4.5f)
            assertTrue("dark=$dark onPrimary contrast=${contrast(mono.onPrimary, mono.primary)}", contrast(mono.onPrimary, mono.primary) >= 7.0f)
        }
    }

    @Test
    fun grayscaleModeOverridesWallpaperAndTogglesIconColorFilter() {
        val wallpaper = darkColorScheme(primary = Color(0xFF8AB4F8))
        // Default (grayscale = false) still returns the phone's wallpaper untouched
        assertSame(wallpaper, Native.scheme(dark = true, wallpaper = wallpaper, grayscale = false))
        // Grayscale on overrides wallpaper with achromatic monochrome scheme
        val mono = Native.scheme(dark = true, wallpaper = wallpaper, grayscale = true)
        assertTrue(chroma(mono.primary) <= 0.02f)

        val prev = HoneycombColors.grayscale
        try {
            HoneycombColors.grayscale = false
            assertNull(HoneycombColors.iconColorFilter)
            HoneycombColors.grayscale = true
            assertNotNull(HoneycombColors.iconColorFilter)
        } finally {
            HoneycombColors.grayscale = prev
        }
    }
}
