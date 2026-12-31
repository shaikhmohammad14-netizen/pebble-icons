package com.pebble.icons.render

import com.pebble.icons.data.normalizeActivityName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconRenderingVerificationTest {
    @Test
    fun preservesAspectRatioAcrossNonSquareArtwork() {
        // Wide 2:1 banner icon on 256px canvas
        val wide = IconBoundsMath.fitCenter(400, 200, 256f, insetFraction = 0.10f)
        assertEquals(2.0f, wide.width / wide.height, 0.01f)
        assertEquals(128f, wide.centerX, 0.01f)
        assertEquals(128f, wide.centerY, 0.01f)
        assertTrue(IconBoundsMath.isWithinBounds(wide, 256f))

        // Tall 1:2 asymmetric icon on 256px canvas
        val tall = IconBoundsMath.fitCenter(120, 240, 256f, insetFraction = 0.10f)
        assertEquals(0.5f, tall.width / tall.height, 0.01f)
        assertEquals(128f, tall.centerX, 0.01f)
        assertEquals(128f, tall.centerY, 0.01f)
        assertTrue(IconBoundsMath.isWithinBounds(tall, 256f))
    }

    @Test
    fun keepsArtworkInsideAdaptiveSafeZoneAndDrawableBounds() {
        val sizes = listOf(192f, 256f, 512f)
        val samples = listOf(
            256 to 256, // full-bleed square
            64 to 64,   // small foreground
            300 to 150, // wide asymmetric
            150 to 300, // tall asymmetric
            0 to 0,     // unknown/fallback bounds
        )
        for (canvas in sizes) {
            for ((w, h) in samples) {
                val safeInset = (1f - IconBoundsMath.ADAPTIVE_SAFE_ZONE_RATIO) / 2f
                val fitted = IconBoundsMath.fitCenter(w, h, canvas, insetFraction = safeInset)
                assertTrue("Bounds overflow for ${w}x${h} on $canvas", IconBoundsMath.isWithinBounds(fitted, canvas))
                assertTrue(fitted.width <= canvas * IconBoundsMath.ADAPTIVE_SAFE_ZONE_RATIO + 0.05f)
                assertTrue(fitted.height <= canvas * IconBoundsMath.ADAPTIVE_SAFE_ZONE_RATIO + 0.05f)
            }
        }
    }

    @Test
    fun normalizesRelativeAndShortActivityNames() {
        assertEquals("com.example.app.MainActivity", normalizeActivityName("com.example.app", ".MainActivity"))
        assertEquals("com.example.app.Launch", normalizeActivityName("com.example.app", "Launch"))
        assertEquals("org.other.RealActivity", normalizeActivityName("com.example.app", "org.other.RealActivity"))
        assertEquals("com.example.app.MainActivity", normalizeActivityName("com.example.app", ""))
    }

    @Test
    fun originFitNeverClipsOutsideMaxBox() {
        val wide = IconBoundsMath.fitCenteredAtOrigin(600, 200, 180f)
        assertEquals(3.0f, wide.width / wide.height, 0.01f)
        assertEquals(180f, wide.width, 0.01f)
        assertTrue(wide.left >= -90.01f && wide.right <= 90.01f)
        assertTrue(wide.top >= -90.01f && wide.bottom <= 90.01f)
    }
}
