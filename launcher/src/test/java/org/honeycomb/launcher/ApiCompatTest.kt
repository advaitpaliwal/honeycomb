package org.honeycomb.launcher

import android.app.Notification
import android.content.pm.PackageInstaller
import org.honeycomb.launcher.design.Native
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class ApiCompatTest {
    @Test
    fun liveUpdatesDefaultSdkFullIsSafeAcrossLegacyApis() {
        // On JVM unit tests Build.VERSION.SDK_INT == 0 (< 36), exercising the pre-API-36 fallback path
        val sdkFull = LiveUpdate.currentSdkFull()
        assertEquals(0, sdkFull)
        assertFalse(LiveUpdate.isLive(flags = 0, requested = true))
        assertTrue(LiveUpdate.isLive(flags = Notification.FLAG_ONGOING_EVENT, requested = true))
    }

    @Test
    fun restrictedSettingsFalseForStoreAndTrueForFiles() {
        assertTrue(Restricted.sideloaded(PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE))
        assertTrue(Restricted.sideloaded(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE))
        assertFalse(Restricted.sideloaded(PackageInstaller.PACKAGE_SOURCE_STORE))
        assertFalse(Restricted.sideloaded(PackageInstaller.PACKAGE_SOURCE_UNSPECIFIED))
    }

    @Test
    fun honeyPaletteWorksWithoutAndroid12WallpaperScheme() {
        val dark = Native.scheme(dark = true, wallpaper = null, grayscale = false, contrastLevel = 0.0)
        val light = Native.scheme(dark = false, wallpaper = null, grayscale = false, contrastLevel = 0.0)
        assertNotNull(dark.primary)
        assertNotNull(light.primary)
    }

    @Test
    fun javaTimeDesugaringApisOperateDeterministically() {
        val zdt = Instant.ofEpochMilli(1_700_000_000_000L).atZone(ZoneOffset.UTC)
        assertEquals(2023, zdt.year)
        val buckets = DeviceContext(onWifi = true, charging = true).activeBuckets(1_700_000_000_000L, ZoneOffset.UTC)
        assertTrue(buckets.isNotEmpty())
    }
}
