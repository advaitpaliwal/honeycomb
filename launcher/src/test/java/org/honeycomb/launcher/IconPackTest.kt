package org.honeycomb.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

/** Unit tests for third-party Android icon pack `appfilter.xml` parsing in IconTheme.kt. */
class IconPackTest {

    @Test fun parseComponentInfoNormalizesFullAndShorthandActivities() {
        assertEquals(
            "com.example.app" to "com.example.app/com.example.app.MainActivity",
            parseComponentInfo("ComponentInfo{com.example.app/com.example.app.MainActivity}"),
        )
        assertEquals(
            "com.example.app" to "com.example.app/com.example.app.MainActivity",
            parseComponentInfo("ComponentInfo{com.example.app/.MainActivity}"),
        )
        assertEquals(
            "com.example.app" to "com.example.app/com.example.app.MainActivity",
            parseComponentInfo("ComponentInfo{com.example.app/MainActivity}"),
        )
        assertNull(parseComponentInfo(""))
        assertNull(parseComponentInfo("ComponentInfo{invalid}"))
        assertNull(parseComponentInfo(null))
    }

    @Test fun parseAppFilterXmlReadsItemsCalendarsTemplatesAndScale() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <iconback img1="icon_back_1" img2="icon_back_2" />
                <iconmask img1="icon_mask" />
                <iconupon img1="icon_upon" />
                <scale factor="0.75" />
                <item component="ComponentInfo{com.whatsapp/.Main}" drawable="whatsapp" />
                <item component="ComponentInfo{com.spotify.music/com.spotify.music.MainActivity}" drawable="spotify" />
                <item component="ComponentInfo{com.whatsapp/.Secondary}" drawable="whatsapp_alt" />
                <calendar component="ComponentInfo{com.google.android.calendar/com.android.calendar.AllInOneActivity}" prefix="calendar_" />
                <item component="bad" drawable="ignored" />
            </resources>
        """.trimIndent()

        val filter = parseAppFilterStream(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

        assertEquals("whatsapp", filter.componentDrawables["com.whatsapp/com.whatsapp.Main"])
        assertEquals("whatsapp_alt", filter.componentDrawables["com.whatsapp/com.whatsapp.Secondary"])
        assertEquals("spotify", filter.componentDrawables["com.spotify.music/com.spotify.music.MainActivity"])
        // Package-level fallback keeps first declared drawable for the package
        assertEquals("whatsapp", filter.packageDrawables["com.whatsapp"])
        assertEquals(
            "calendar_",
            filter.calendarPrefixes["com.google.android.calendar/com.android.calendar.AllInOneActivity"],
        )
        assertEquals(listOf("icon_back_1", "icon_back_2"), filter.iconBacks)
        assertEquals(listOf("icon_mask"), filter.iconMasks)
        assertEquals(listOf("icon_upon"), filter.iconUpons)
        assertEquals(0.75f, filter.scale, 0.0001f)
        assertTrue(filter.hasFallbackTemplate)
    }

    @Test fun parseAppFilterDefaultsWhenNoTemplatePresent() {
        val xml = """
            <resources>
                <item component="ComponentInfo{org.example/.Home}" drawable="home_icon" />
            </resources>
        """.trimIndent()

        val filter = parseAppFilterStream(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals("home_icon", filter.componentDrawables["org.example/org.example.Home"])
        assertEquals(1f, filter.scale, 0f)
        assertFalse(filter.hasFallbackTemplate)
    }
}
