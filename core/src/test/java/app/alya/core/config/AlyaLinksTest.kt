package app.alya.core.config

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlyaLinksTest {
    @After fun reset() {
        AlyaLinks.overrides = emptyMap()
        AlyaLinks.compiled = emptyMap()
    }

    @Test fun `defaults derive the files from their bases`() {
        assertEquals("https://github.com/PimpinPumpkin/Vela/releases/download/obf-regions/obf-manifest.json", AlyaLinks.obfManifest())
        assertEquals("https://raw.githubusercontent.com/PimpinPumpkin/Vela/main/calibration.json", AlyaLinks.calibration())
        assertEquals(AlyaLinks.calibration() + ".sig", AlyaLinks.calibrationSig())
        assertEquals("https://nimzzai.github.io/AlyaNav/calibration.json", AlyaLinks.calibrationMirror())
        assertEquals("https://pimpinpumpkin.github.io/Vela/fonts", AlyaLinks.mapFonts())
        assertEquals("https://nimzzai.github.io/AlyaNav", AlyaLinks.site())
        assertEquals("https://pimpinpumpkin.github.io/Vela/docs/android-auto/", AlyaLinks.androidAutoGuide())
        // The website and the Pages address are separate keys: moving the site leaves the fonts.
        AlyaLinks.overrides = mapOf(AlyaLinks.SITE to "https://alya.example")
        assertEquals("https://pimpinpumpkin.github.io/Vela/fonts", AlyaLinks.mapFonts())
        assertEquals("https://github.com/PimpinPumpkin/Vela/releases/download/voices/x.tar.bz2", AlyaLinks.release("voices", "x.tar.bz2"))
        assertEquals("https://api.github.com/repos/NimzzAI/AlyaNav/releases/latest", AlyaLinks.api("/releases/latest"))
    }

    @Test fun `a pushed base moves every file under it, and a pushed key moves that one`() {
        AlyaLinks.overrides = mapOf(AlyaLinks.RELEASES to "https://github.com/NewName/Alya/releases/download")
        assertEquals("https://github.com/NewName/Alya/releases/download/obf-regions/obf-manifest.json", AlyaLinks.obfManifest())
        assertEquals("https://github.com/NewName/Alya/releases/download/fuel-gb/", AlyaLinks.fuelGb())
        assertEquals("https://github.com/NimzzAI/AlyaNav", AlyaLinks.repo())
        AlyaLinks.overrides = mapOf(AlyaLinks.RAW to "https://example.org/alya", AlyaLinks.PRIVACY to "https://example.org/privacy")
        assertEquals("https://example.org/alya/calibration.json", AlyaLinks.calibration())
        assertEquals("https://example.org/privacy", AlyaLinks.privacy())
    }

    @Test fun `a pushed link loses its trailing slash and must be printable ascii`() {
        AlyaLinks.overrides = mapOf(AlyaLinks.RAW to "https://example.org/alya/")
        assertEquals("https://example.org/alya/calibration.json", AlyaLinks.calibration())
        assertEquals(true, AlyaLinks.acceptable(mapOf(AlyaLinks.REPO to "https://example.org/Alya")))
        assertEquals(false, AlyaLinks.acceptable(mapOf(AlyaLinks.REPO to "https://véla.example")))
        assertEquals(false, AlyaLinks.acceptable(mapOf(AlyaLinks.REPO to "https://example.org/a b")))
        assertEquals(false, AlyaLinks.acceptable(mapOf("nope" to "https://example.org")))
    }

    @Test fun `a build's own link beats the default and loses to a pushed one`() {
        AlyaLinks.compiled = mapOf(AlyaLinks.OBF_MANIFEST to "http://127.0.0.1:8099/obf-manifest.json", AlyaLinks.CELLS_MANIFEST to "")
        assertEquals("http://127.0.0.1:8099/obf-manifest.json", AlyaLinks.obfManifest())
        assertEquals(AlyaLinks.default(AlyaLinks.CELLS_MANIFEST), AlyaLinks.cellsManifest())
        AlyaLinks.overrides = mapOf(AlyaLinks.OBF_MANIFEST to "https://example.org/obf.json")
        assertEquals("https://example.org/obf.json", AlyaLinks.obfManifest())
    }

    @Test fun `a bundle may push https links under known names only`() {
        assertTrue(AlyaLinks.acceptable(mapOf(AlyaLinks.SITE to "https://alya.example")))
        assertFalse(AlyaLinks.acceptable(mapOf(AlyaLinks.SITE to "http://alya.example")))
        assertFalse(AlyaLinks.acceptable(mapOf("somethingElse" to "https://alya.example")))
        assertFalse(AlyaLinks.acceptable(mapOf(AlyaLinks.SITE to "https://alya.example/a b")))
        val c = CalibrationStore.parseBundle("""{"version": 99, "links": {"site": "https://alya.example", "repo": ""}}""")!!
        assertEquals(mapOf("site" to "https://alya.example"), c.links)
    }
}
