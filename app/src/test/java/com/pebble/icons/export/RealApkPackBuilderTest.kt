package com.pebble.icons.export

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64

class RealApkPackBuilderTest {
    // Valid minimal 1x1 PNG (RGBA cobalt pixel)
    private val tinyPng: ByteArray = Base64.getDecoder().decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
    )

    @Test
    fun buildsValidStandaloneSignedIconPackApk() {
        val dexFile = File("src/main/assets/pack_template/classes.dex")
        assertTrue("Template classes.dex must exist at ${dexFile.absolutePath}", dexFile.exists())
        val classesDex = dexFile.readBytes()

        val unsigned = RealApkPackBuilder.assembleUnsignedApk(
            packName = "Pebble Test Pack",
            packageName = "com.pebble.pack.test_demo",
            versionName = "1.0.0",
            versionCode = 1,
            logoPng = tinyPng,
            iconPngs = mapOf("camera" to tinyPng, "music" to tinyPng),
            filterItems = listOf(
                "ComponentInfo{com.android.camera/com.android.camera.Camera}" to "camera",
                "ComponentInfo{com.spotify.music/com.spotify.music.MainActivity}" to "music",
            ),
            classesDex = classesDex,
        )

        val identity = ApkV2Signer.generateIdentity("Pebble Test Pack")
        val signed = ApkV2Signer.signApk(unsigned, identity)
        assertTrue("Signed APK should be larger than unsigned APK", signed.size > unsigned.size)

        val tmpApk = File.createTempFile("pebble_test_pack_", ".apk")
        try {
            tmpApk.writeBytes(signed)

            val aapt2 = File("/opt/android-sdk/build-tools/35.0.0/aapt2")
            if (aapt2.exists()) {
                val proc = ProcessBuilder(aapt2.absolutePath, "dump", "badging", tmpApk.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val output = proc.inputStream.bufferedReader().readText()
                val exit = proc.waitFor()
                assertTrue("aapt2 dump badging failed (exit $exit):\n$output", exit == 0)
                assertTrue("Package name missing in badging:\n$output", output.contains("name='com.pebble.pack.test_demo'"))
                assertTrue("Label missing in badging:\n$output", output.contains("application-label:'Pebble Test Pack'"))
                assertTrue("Launchable activity missing:\n$output", output.contains("com.pebble.pack.ThemeActivity"))
            }

            val apksigner = File("/opt/android-sdk/build-tools/35.0.0/apksigner")
            if (apksigner.exists()) {
                val proc = ProcessBuilder(apksigner.absolutePath, "verify", "--verbose", tmpApk.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val output = proc.inputStream.bufferedReader().readText()
                val exit = proc.waitFor()
                assertTrue("apksigner verify failed (exit $exit):\n$output", exit == 0)
                assertTrue("APK v2 scheme must verify:\n$output", output.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))
            }
        } finally {
            tmpApk.delete()
        }
    }
}
