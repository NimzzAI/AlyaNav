package app.alya.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApkChoiceTest {
    private val split = listOf(
        "alya-maps-all.apk", "alya-maps-arm64.apk", "alya-maps-armv7.apk",
        "alya-maps-x86.apk", "alya-maps-x86_64.apk",
    )
    private val arm64Phone = listOf("arm64-v8a", "armeabi-v7a", "armeabi")

    @Test fun `each phone gets its own chip type`() {
        assertEquals("alya-maps-arm64.apk", ApkChoice.pick(split, arm64Phone))
        assertEquals("alya-maps-arm64.apk", ApkChoice.pick(split, listOf("arm64-v8a")))
        assertEquals("alya-maps-armv7.apk", ApkChoice.pick(split, listOf("armeabi-v7a", "armeabi")))
        assertEquals("alya-maps-x86_64.apk", ApkChoice.pick(split, listOf("x86_64", "x86", "arm64-v8a")))
        assertEquals("alya-maps-x86.apk", ApkChoice.pick(split, listOf("x86")))
    }

    @Test fun `an unknown chip falls back to the all-in-one APK`() {
        assertEquals("alya-maps-all.apk", ApkChoice.pick(split, listOf("riscv64")))
    }

    @Test fun `a release with one APK is taken whatever its name`() {
        assertEquals("alya-maps-v0.4.1802.apk", ApkChoice.pick(listOf("alya-maps-v0.4.1802.apk"), arm64Phone))
        assertEquals("alya-maps-canary.apk", ApkChoice.pick(listOf("alya-maps-canary.apk", "notes.txt"), arm64Phone))
        assertNull(ApkChoice.pick(listOf("notes.txt"), arm64Phone))
    }

    @Test fun `the canary names work the same way`() {
        val canary = listOf("alya-maps-canary-all.apk", "alya-maps-canary-arm64.apk", "alya-maps-canary-armv7.apk")
        assertEquals("alya-maps-canary-arm64.apk", ApkChoice.pick(canary, arm64Phone))
        assertEquals("alya-maps-canary-all.apk", ApkChoice.pick(canary, listOf("x86_64")))
    }

    @Test fun `old updaters see the all-in-one APK first`() {
        // GitHub lists assets by name; an updater before ApkChoice takes the first .apk.
        assertEquals("alya-maps-all.apk", split.sorted().first())
        assertEquals("alya-maps-canary-all.apk", listOf("alya-maps-canary-arm64.apk", "alya-maps-canary-all.apk", "alya-maps-canary-armv7.apk").sorted().first())
    }

    @Test fun `version codes fold onto the legacy scale`() {
        assertEquals(3802, legacyCode(3802))
        assertEquals(3810, legacyCode(38100))
        assertEquals(3810, legacyCode(38102))
        assertEquals(3810, legacyCode(38104))
        assertEquals(1, legacyCode(1))
    }
}
