package com.pebble.icons.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

class RealApkPackBuilderTest {
    private val tinyPng: ByteArray = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
    )

    @Test
    fun buildsValidStandaloneSignedIconPackApkWithNodpiResources() {
        val dexFile = File("src/main/assets/pack_template/classes.dex")
        assertTrue("Template classes.dex must exist at ${dexFile.absolutePath}", dexFile.exists())
        val classesDex = dexFile.readBytes()

        val unsigned = RealApkPackBuilder.assembleUnsignedApk(
            packName = "Pebble Fixed Pack",
            packageName = "com.pebble.pack.fixed_demo",
            versionName = "2.1.0",
            versionCode = 3,
            logoPng = tinyPng,
            iconPngs = mapOf(
                "camera" to tinyPng,
                "music" to tinyPng,
                "whatsapp" to tinyPng,
            ),
            filterItems = listOf(
                "ComponentInfo{com.android.camera/com.android.camera.Camera}" to "camera",
                // Intentional duplicate (case difference) must be deduplicated
                "ComponentInfo{com.android.camera/com.android.camera.camera}" to "camera",
                // Secondary activity alias of same app
                "ComponentInfo{com.android.camera/com.android.camera.CameraAlias}" to "camera",
                "ComponentInfo{com.spotify.music/com.spotify.music.MainActivity}" to "music",
                "ComponentInfo{com.whatsapp/com.whatsapp.Main}" to "whatsapp",
            ),
            classesDex = classesDex,
        )

        val identity = ApkV2Signer.generateIdentity("Pebble Fixed Pack")
        val signed = ApkV2Signer.signApk(unsigned, identity)
        assertTrue("Signed APK should be larger than unsigned APK", signed.size > unsigned.size)

        val tmpApk = File.createTempFile("pebble_fixed_pack_", ".apk")
        try {
            tmpApk.writeBytes(signed)

            val aapt2 = File("/opt/android-sdk/build-tools/35.0.0/aapt2")
            if (aapt2.exists()) {
                // 1. Verify badging
                val badging = runCmd(aapt2.absolutePath, "dump", "badging", tmpApk.absolutePath)
                assertTrue("aapt2 badging missing package:\n$badging", badging.contains("name='com.pebble.pack.fixed_demo'"))
                assertTrue("aapt2 badging missing label:\n$badging", badging.contains("application-label:'Pebble Fixed Pack'"))
                assertTrue("aapt2 badging missing activity:\n$badging", badging.contains("com.pebble.pack.ThemeActivity"))

                // 2. CRITICAL REGRESSION CHECK: Verify ALL drawables are tagged (nodpi), NOT default 160 dpi!
                val resources = runCmd(aapt2.absolutePath, "dump", "resources", tmpApk.absolutePath)
                assertTrue("drawable/camera must be (nodpi):\n$resources", resources.contains("drawable/camera\n      (nodpi)"))
                assertTrue("drawable/music must be (nodpi):\n$resources", resources.contains("drawable/music\n      (nodpi)"))
                assertTrue("drawable/ic_pack_logo must be (nodpi):\n$resources", resources.contains("drawable/ic_pack_logo\n      (nodpi)"))
                assertFalse("No drawable may fall back to default mdpi () config:\n$resources", resources.contains("() (file) res/drawable-nodpi/"))

                // 3. Verify binary res/xml/appfilter.xml includes <scale factor="1.0"> and deduplicated items
                val appFilterTree = runCmd(aapt2.absolutePath, "dump", "xmltree", tmpApk.absolutePath, "--file", "res/xml/appfilter.xml")
                assertTrue("appfilter must include scale tag:\n$appFilterTree", appFilterTree.contains("E: scale"))
                assertTrue("appfilter must keep alias mapping:\n$appFilterTree", appFilterTree.contains("CameraAlias"))
                val itemCount = Regex("E: item ").findAll(appFilterTree).count()
                assertEquals("Duplicate component must be stripped (expected 4 items)", 4, itemCount)

                // 4. Verify binary res/xml/icon_pack.xml carries real CDATA text nodes (not empty items)
                val iconPackTree = runCmd(aapt2.absolutePath, "dump", "xmltree", tmpApk.absolutePath, "--file", "res/xml/icon_pack.xml")
                assertTrue("icon_pack.xml must carry camera text:\n$iconPackTree", iconPackTree.contains("camera"))
                assertTrue("icon_pack.xml must carry music text:\n$iconPackTree", iconPackTree.contains("music"))
                assertTrue("icon_pack.xml must carry whatsapp text:\n$iconPackTree", iconPackTree.contains("whatsapp"))
            }

            val apksigner = File("/opt/android-sdk/build-tools/35.0.0/apksigner")
            if (apksigner.exists()) {
                val verify = runCmd(apksigner.absolutePath, "verify", "--verbose", tmpApk.absolutePath)
                assertTrue("APK v2 signature must verify:\n$verify", verify.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))
            }
        } finally {
            tmpApk.delete()
        }
    }

    @Test
    fun supportsRepeatedExportsWithUniquePackages() {
        val dex = File("src/main/assets/pack_template/classes.dex").readBytes()
        val id = ApkV2Signer.generateIdentity("Pebble Repeater")
        val apk1 = ApkV2Signer.signApk(
            RealApkPackBuilder.assembleUnsignedApk("Pack A", "com.pebble.pack.a", "1.0.0", 1, tinyPng, mapOf("cam" to tinyPng), listOf("ComponentInfo{a/a.Main}" to "cam"), dex),
            id,
        )
        val apk2 = ApkV2Signer.signApk(
            RealApkPackBuilder.assembleUnsignedApk("Pack B", "com.pebble.pack.b", "1.0.1", 2, tinyPng, mapOf("cam" to tinyPng, "mus" to tinyPng), listOf("ComponentInfo{a/a.Main}" to "cam", "ComponentInfo{b/b.Main}" to "mus"), dex),
            id,
        )
        assertTrue(apk1.size > 2000 && apk2.size > apk1.size)
    }

    private fun runCmd(vararg cmd: String): String {
        val proc = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        val code = proc.waitFor()
        assertTrue("Command failed (exit $code): ${cmd.joinToString(" ")}\n$out", code == 0)
        return out
    }
}
