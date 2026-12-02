package org.honeycomb.launcher

import org.honeycomb.launcher.design.HoneycombColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GridWallpaperAndLensTest {
    private val camera = "com.android.camera2/.Camera"
    private val chrome = "com.android.chrome/.Main"
    private val maps = "com.google.android.apps.maps/.Maps"
    private val messages = "com.google.android.apps.messaging/.Ui"
    private val spotify = "com.spotify.music/.Main"
    private val wallet = "com.google.android.apps.walletnfcrel/.Wallet"
    private val installed = listOf(wallet, chrome, camera, spotify, maps, messages)
    private val labels = mapOf(
        camera to "Camera",
        chrome to "Chrome",
        maps to "Maps",
        messages to "Messages",
        spotify to "Spotify",
        wallet to "Wallet",
    )

    @Test
    fun mostUsedModeKeepsPinnedTopIconsWhileAutoSortingRemainderByHabit() {
        val habit = listOf("com.spotify.music", "com.google.android.apps.messaging", "com.google.android.apps.maps")
        val ordered = AppOrder.gridOrder(
            mode = GridSortMode.MOST_USED,
            installed = installed,
            habitUsed = habit,
            savedManual = emptyList(),
            topPins = listOf(wallet),
            hidden = setOf(chrome),
            label = { labels.getValue(it) },
        )
        // Wallet stays pinned at index 0, remaining non-hidden apps follow habit then alphabetical, Chrome buried last
        assertEquals(listOf(wallet, spotify, messages, maps, camera, chrome), ordered)
    }

    @Test
    fun alphabeticalAndManualModesOrderDeterministically() {
        val alpha = AppOrder.gridOrder(
            mode = GridSortMode.ALPHABETICAL,
            installed = installed,
            habitUsed = listOf("com.spotify.music"),
            savedManual = emptyList(),
            label = { labels.getValue(it) },
        )
        assertEquals(listOf(camera, chrome, maps, messages, spotify, wallet), alpha)

        val custom = listOf(maps, wallet, camera, chrome, messages, spotify)
        val manual = AppOrder.gridOrder(
            mode = GridSortMode.MANUAL,
            installed = installed,
            habitUsed = listOf("com.spotify.music"),
            savedManual = custom,
            label = { labels.getValue(it) },
        )
        assertEquals(custom, manual)
    }

    @Test
    fun habitRankerPrioritizesSustainedDwellOverSingleBounce() {
        val now = 1_796_200_000_000L
        val events = listOf(
            LaunchEvent("com.spotify.music", now - 3600_000L, dwellMs = 180_000L),
            LaunchEvent("com.spotify.music", now - 7200_000L, dwellMs = 120_000L),
            LaunchEvent("com.spotify.music", now - 24 * 3600_000L, dwellMs = 90_000L),
            LaunchEvent("com.calc.once", now - 60_000L, dwellMs = 2_000L),
        )
        val ranked = rankHabitPackages(events, emptyMap(), now, "org.honeycomb.launcher")
        assertEquals("com.spotify.music", ranked.first())
    }

    @Test
    fun watchOsOpticalLensKeepsTopCrownFullSizeAtRestAndTapersEdges() {
        // At rest at top of grid (canScrollBackward = false): top row stays 1.0f!
        assertEquals(
            1f,
            honeycombLensScale(
                centerY = 20f,
                viewportStart = 0f,
                viewportEnd = 800f,
                topZonePx = 80f,
                bottomZonePx = 100f,
                canScrollBackward = false,
                canScrollForward = true,
            ),
            0.0001f,
        )
        // Bottom edge tapers smoothly toward 0.78f
        val bottomEdge = honeycombLensScale(
            centerY = 795f,
            viewportStart = 0f,
            viewportEnd = 800f,
            topZonePx = 80f,
            bottomZonePx = 100f,
            canScrollBackward = false,
            canScrollForward = true,
        )
        assertTrue(bottomEdge in 0.78f..0.82f)

        // Once scrolled down (canScrollBackward = true), top exit zone also tapers smoothly
        val topExit = honeycombLensScale(
            centerY = 10f,
            viewportStart = 0f,
            viewportEnd = 800f,
            topZonePx = 80f,
            bottomZonePx = 100f,
            canScrollBackward = true,
            canScrollForward = true,
        )
        assertTrue(topExit in 0.78f..0.85f)
    }

    @Test
    fun wallpaperPassThroughToggleUpdatesScrimAndQuickSearchFindsWallpaperAndSort() {
        HoneycombColors.showWallpaper = true
        assertTrue(HoneycombColors.wallpaperGround.alpha in 0.2f..0.6f)
        HoneycombColors.showWallpaper = false

        assertTrue(matchQuickActions("wallpaper").any { it.id == "settings" })
        assertTrue(matchQuickActions("grid").any { it.id == "settings" })
    }
}
