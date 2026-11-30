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

    @Test fun thirdPartyPackIconBypassesSystemMaskAndPreservesAllFourSquareCorners() {
        val px = 200
        val packPlan = iconRenderPlan(fromIconPack = true, px = px, intrinsicW = 48, intrinsicH = 48)
        assertFalse("third-party pack icons must bypass systemMask clipping", packPlan.applySystemMask)
        assertFalse("third-party pack icons must bypass planIcon auto-zoom crop", packPlan.applyAutoCrop)
        assertEquals(10, packPlan.left)
        assertEquals(10, packPlan.top)
        assertEquals(190, packPlan.right)
        assertEquals(190, packPlan.bottom)

        // Stock icons still keep systemMask + auto-crop intact
        val stockPlan = iconRenderPlan(fromIconPack = false, px = px, intrinsicW = 48, intrinsicH = 48)
        assertTrue(stockPlan.applySystemMask)
        assertTrue(stockPlan.applyAutoCrop)

        // Simulate a transparent-background Arcticons-style square outline rendered with packPlan:
        // its 4 corners lie strictly outside an inscribed circle (r > px/2) yet remain 100% opaque unclipped.
        val pixels = IntArray(px * px)
        val stroke = 4
        for (y in packPlan.top until packPlan.bottom) {
            for (x in packPlan.left until packPlan.right) {
                val onBorder = (x - packPlan.left) < stroke || (packPlan.right - 1 - x) < stroke ||
                    (y - packPlan.top) < stroke || (packPlan.bottom - 1 - y) < stroke
                if (onBorder) pixels[y * px + x] = 0xFFFFFFFF.toInt()
            }
        }
        val corners = listOf(
            packPlan.left to packPlan.top,
            (packPlan.right - 1) to packPlan.top,
            packPlan.left to (packPlan.bottom - 1),
            (packPlan.right - 1) to (packPlan.bottom - 1),
        )
        for ((cx, cy) in corners) {
            val distFromCenter = kotlin.math.hypot((cx + 0.5 - px / 2.0), (cy + 0.5 - px / 2.0))
            assertTrue("corner ($cx,$cy) is outside a circular systemMask (r=$distFromCenter > ${px / 2.0})", distFromCenter > px / 2.0)
            assertEquals("corner ($cx,$cy) must remain unclipped", 0xFFFFFFFF.toInt(), pixels[cy * px + cx])
        }

        // Non-square pack drawables preserve aspect ratio centered inside the inset box
        val widePlan = iconRenderPlan(fromIconPack = true, px = 200, intrinsicW = 200, intrinsicH = 100)
        assertEquals(180, widePlan.right - widePlan.left)
        assertEquals(90, widePlan.bottom - widePlan.top)
        assertEquals(10, widePlan.left)
        assertEquals(55, widePlan.top)
    }
}
