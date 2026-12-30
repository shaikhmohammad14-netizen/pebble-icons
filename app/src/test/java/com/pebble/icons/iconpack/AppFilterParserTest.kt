package com.pebble.icons.iconpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFilterParserTest {
    @Test
    fun parsesComponentInfoAndPlainFormats() {
        val parsed = AppFilterParser.parseComponent("ComponentInfo{com.android.camera/com.android.camera.CameraActivity}")
        assertNotNull(parsed)
        assertEquals("com.android.camera", parsed!!.first)
        assertEquals("com.android.camera.CameraActivity", parsed.second)

        val plain = AppFilterParser.parseComponent("org.mozilla.firefox/.App")
        assertNotNull(plain)
        assertEquals("org.mozilla.firefox", plain!!.first)
        assertEquals(".App", plain.second)

        assertNull(AppFilterParser.parseComponent("invalid"))
    }

    @Test
    fun parsesItemsAndCalendarsFromXml() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <item component="ComponentInfo{com.android.camera/com.android.camera.Camera}" drawable="ic_camera" />
                <item component="ComponentInfo{com.spotify.music/com.spotify.music.MainActivity}" drawable="spotify" />
                <calendar component="ComponentInfo{com.google.android.calendar/com.android.calendar.AllInOneActivity}" prefix="cal_day_" />
                <item component="bad" drawable="" />
            </resources>
        """.trimIndent()

        val result = AppFilterParser.parseXmlString(xml)
        assertEquals(3, result.entries.size)
        assertEquals("ic_camera", result.entries[0].drawableName)
        assertEquals("com.spotify.music", result.entries[1].packageName)
        assertTrue(result.entries[2].isCalendar)
        assertEquals("cal_day_", result.entries[2].drawableName)
        assertTrue(result.uniqueDrawables.contains("cal_day_1"))
    }

    @Test
    fun buildsValidExportXmlMetadata() {
        val appFilter = AppFilterParser.buildAppFilterXml(
            listOf("ComponentInfo{com.demo/com.demo.Main}" to "demo_app"),
        )
        assertTrue(appFilter.contains("""drawable="demo_app""""))
        val drawableXml = AppFilterParser.buildDrawableXml(listOf("demo_app", "demo_app"))
        assertEquals(1, Regex("""<item drawable="demo_app" />""").findAll(drawableXml).count())
        val iconPackXml = AppFilterParser.buildIconPackXml(listOf("demo_app"))
        assertTrue(iconPackXml.contains("<string-array name=\"icon_pack\""))
    }
}
