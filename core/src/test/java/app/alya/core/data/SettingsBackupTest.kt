package app.alya.core.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupTest {
    private fun ok(text: String) = SettingsBackup.decode(text) as SettingsBackup.Decoded.Ok

    @Test
    fun choicesTipsAndVoiceLevelsAreKept() {
        for ((file, k) in listOf(
            "alya_settings" to "theme_mode", "alya_settings" to "voice_volume", "alya_settings" to "ui_font_name",
            "alya_settings" to "saved_pin_tip_done", "alya_settings" to "faster_route_auto",
            "alya_settings" to "faster_route_min_save", "alya_units" to "imperial",
            "alya_onboarding" to "welcome_done", "alya_onboarding" to "donate_prompt_done", "alya_onboarding" to "voice_prompt_done",
            "alya_onboarding" to "whats_new_after_update",
            "alya_notices" to "dismissed", "alya_voice_level" to "en_US-amy:0",
        )) assertTrue("$file/$k", SettingsBackup.keep(file, k, places = false))
    }

    @Test
    fun machineStateIsNeverKept() {
        for (k in listOf("first_ms", "last_update_check_ms", "texture_render_auto_ms", "region_autopatch_at",
                "update_dismissed_code", "last_seen_version", "open_links_build",
                "map_init_crashes", "map_init_inflight", "popular_times_misses", "sim_location", "demo_drive",
                "google_session_started", "browser_viewport", "google_limited_session", "theme_sun_lat", "theme_sun_lng", "theme_sun_at", "location_prompt_done",
                "notif_prompt_done", "asr_load_strikes_en", "asr_model_bad_en", "")) {
            assertFalse(k, SettingsBackup.keep("alya_settings", k, places = true))
            assertFalse(k, SettingsBackup.keep("alya_onboarding", k, places = true))
        }
    }

    @Test
    fun whereThisPhoneKeepsItsDownloadsIsNotCarried() {
        // Set on import it would point the stores at another volume without moving the files, and
        // every downloaded region would read as gone.
        assertFalse(SettingsBackup.keep("alya_settings", "offline_storage", places = true))
        val got = ok("""{"format":"alya-settings","version":1,"places":false,"files":{
            "alya_settings":{"offline_storage":{"t":"s","v":"sd"},"theme_mode":{"t":"s","v":"dark"}}}}""")
        assertEquals(mapOf("theme_mode" to "dark"), got.prefs["alya_settings"])
        assertTrue(SettingsBackup.resets(mapOf("alya_settings" to setOf("offline_storage")), got).isEmpty())
    }

    @Test
    fun placesFollowTheSwitch() {
        for ((file, k) in listOf("alya_shortcuts" to "home", "alya_saved_routes" to "routes", "alya_recents" to "q",
                "alya_recent_places" to "p", "alya_settings" to "parking_lat", "alya_settings" to "parking_history", "alya_settings" to "start_view_loc")) {
            assertTrue("$file/$k on", SettingsBackup.keep(file, k, places = true))
            assertFalse("$file/$k off", SettingsBackup.keep(file, k, places = false))
        }
    }

    @Test
    fun otherFilesAreNotKept() {
        assertFalse(SettingsBackup.keep("alya_location", "last_lat", places = true))
        assertFalse(SettingsBackup.keep("alya_nav_resume", "label", places = true))
        assertFalse(SettingsBackup.keep("alya_saved", "places", places = true))
    }

    @Test
    fun everyTypeAndTheFontSurviveTheRoundTrip() {
        val settings = mapOf<String, Any?>(
            "theme_mode" to "dark",
            "keep_screen_on_nav" to true,
            "puck_size" to 3,
            "region_update_mode" to 7L,
            "voice_volume" to 1.6f,
            "quick_chips_hidden" to setOf("gas", "food"),
            "parking_lat" to 38.5449f,
        )
        val font = SettingsBackup.Font("Inter", byteArrayOf(0, 1, 2, 3, -1))
        val text = SettingsBackup.encode(
            mapOf("alya_settings" to settings, "alya_units" to mapOf("imperial" to true), "alya_shortcuts" to mapOf("home" to "{}")),
            font, places = true, appVersion = "0.5.1",
        )
        val got = ok(text)
        assertTrue(got.places)
        assertEquals(settings, got.prefs["alya_settings"])
        assertEquals(mapOf("imperial" to true), got.prefs["alya_units"])
        assertEquals(mapOf("home" to "{}"), got.prefs["alya_shortcuts"])
        assertEquals("Inter", got.font?.name)
        assertArrayEquals(font.bytes, got.font?.bytes)
        assertEquals(10, got.count)
    }

    @Test
    fun placesOffLeavesThemOutOfTheFile() {
        val text = SettingsBackup.encode(
            mapOf(
                "alya_settings" to mapOf("theme_mode" to "dark", "parking_lat" to 38.5449f, "start_view_loc" to "Work|Gym", "parking_history" to "38.5450,-121.7405,1700000000000"),
                "alya_shortcuts" to mapOf("home" to "Davis"),
                "alya_recents" to mapOf("q" to "coffee"),
            ),
            font = null, places = false, appVersion = "0.5.1",
        )
        for (s in listOf("38.5449", "38.5450", "parking_history", "Work|Gym", "Davis", "coffee", "alya_shortcuts", "alya_recents")) assertFalse(s, text.contains(s))
        assertTrue(text.contains("theme_mode"))
        assertFalse(ok(text).places)
    }

    @Test
    fun aFileWithoutPlacesCannotSetThemByHand() {
        val text = """{"format":"alya-settings","version":1,"places":false,"files":{
            "alya_settings":{"theme_mode":{"t":"s","v":"dark"},"parking_lat":{"t":"f","v":38.5},"sim_location":{"t":"b","v":true}},
            "alya_shortcuts":{"home":{"t":"s","v":"x"}}}}"""
        val got = ok(text)
        assertEquals(mapOf("theme_mode" to "dark"), got.prefs["alya_settings"])
        assertNull(got.prefs["alya_shortcuts"])
    }

    @Test
    fun aValueOfTheWrongShapeIsSkipped() {
        val text = """{"format":"alya-settings","version":1,"files":{"alya_settings":{
            "puck_size":{"t":"i","v":"big"},
            "voice_volume":{"t":"zz","v":1},
            "theme_mode":{"t":"s","v":"dark"}}},
            "font":{"name":"","data":"AAEC"}}"""
        val got = ok(text)
        assertEquals(mapOf("theme_mode" to "dark"), got.prefs["alya_settings"])
        assertNull(got.font)
    }

    @Test
    fun aSettingLeftAtItsDefaultGoesBackToItOnImport() {
        // Exported with "keep screen on" never touched (so not stored), then turned off.
        val file = ok(SettingsBackup.encode(mapOf("alya_settings" to mapOf("theme_mode" to "dark")), null, places = false, appVersion = "0.5.1"))
        val phone = mapOf("alya_settings" to setOf("theme_mode", "keep_screen_on_nav", "sim_location", "parking_lat"))
        // keep_screen_on_nav is removed, so it reads its default (on) again; the simulator switch
        // is machine state and the parking spot is a place the file left out: both stay.
        assertEquals(mapOf("alya_settings" to setOf("keep_screen_on_nav")), SettingsBackup.resets(phone, file))
    }

    @Test
    fun placesAreResetOnlyWhenTheFileHasThem() {
        val phone = mapOf("alya_shortcuts" to setOf("home", "work"), "alya_settings" to setOf("parking_lat"))
        val without = ok(SettingsBackup.encode(emptyMap(), null, places = false, appVersion = "0.5.1"))
        assertEquals(emptyMap<String, Set<String>>(), SettingsBackup.resets(phone, without))
        val with = ok(SettingsBackup.encode(mapOf("alya_shortcuts" to mapOf("home" to "{}")), null, places = true, appVersion = "0.5.1"))
        assertEquals(
            mapOf("alya_settings" to setOf("parking_lat"), "alya_shortcuts" to setOf("work")),
            SettingsBackup.resets(phone, with),
        )
    }

    @Test
    fun otherFilesAreRecognized() {
        assertEquals(SettingsBackup.Decoded.Unreadable, SettingsBackup.decode("not json"))
        assertEquals(SettingsBackup.Decoded.WrongFormat, SettingsBackup.decode("""{"places":[]}"""))
        assertEquals(SettingsBackup.Decoded.TooNew, SettingsBackup.decode("""{"format":"alya-settings","version":99,"files":{}}"""))
        assertEquals(0, ok("""{"format":"alya-settings","version":1,"files":{"alya_other":{"x":{"t":"b","v":true}}}}""").count)
    }
}
