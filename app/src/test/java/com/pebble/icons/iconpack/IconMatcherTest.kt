package com.pebble.icons.iconpack

import com.pebble.icons.data.InstalledAppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconMatcherTest {
    @Test
    fun prioritizesExactComponentThenPackageThenFuzzyLabel() {
        val apps = listOf(
            InstalledAppInfo("com.cam.app", "com.cam.Main", "Camera"),
            InstalledAppInfo("com.music.app", "com.music.Player", "Music"),
            InstalledAppInfo("com.chat.app", "com.chat.Launcher", "Telegram"),
            InstalledAppInfo("com.unknown.tool", "com.unknown.Main", "Quantum Calc"),
        )
        val entries = listOf(
            AppFilterEntry("ComponentInfo{com.cam.app/com.cam.Main}", "com.cam.app", "com.cam.Main", "camera_exact"),
            AppFilterEntry("ComponentInfo{com.music.app/com.music.Other}", "com.music.app", "com.music.Other", "music_pkg"),
        )
        val drawables = listOf("camera_exact", "music_pkg", "telegram_icon", "notes")

        val results = IconMatcher.matchApps(apps, "pack.demo", entries, drawables)
            .associateBy { it.app.packageName }

        assertEquals(3, results.size)
        assertEquals(MatchQuality.EXACT_COMPONENT, results["com.cam.app"]?.quality)
        assertEquals("camera_exact", results["com.cam.app"]?.drawableName)
        assertEquals(MatchQuality.PACKAGE, results["com.music.app"]?.quality)
        assertEquals("music_pkg", results["com.music.app"]?.drawableName)
        assertEquals(MatchQuality.FUZZY_LABEL, results["com.chat.app"]?.quality)
        assertEquals("telegram_icon", results["com.chat.app"]?.drawableName)
        assertTrue("com.unknown.tool" !in results)
    }

    @Test
    fun generatesCleanRequestListAndSlugs() {
        assertEquals("my_cool_app", IconMatcher.toDrawableSlug("My Cool App!"))
        assertEquals("ic_2048", IconMatcher.toDrawableSlug("2048"))
        val text = IconMatcher.buildRequestListText(
            listOf(InstalledAppInfo("com.example.foo", "com.example.Main", "Foo App")),
        )
        assertTrue(text.contains("Apps needing icons: 1"))
        assertTrue(text.contains("""ComponentInfo{com.example.foo/com.example.Main}"""))
        assertTrue(text.contains("""drawable="foo_app""""))
    }
}
