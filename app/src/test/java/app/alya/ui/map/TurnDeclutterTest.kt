package app.alya.ui.map

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnDeclutterTest {
    @Test
    fun theTurnArrowsKeepTheirHeads() {
        for (id in listOf("alya-turn-arrows-head", "alya-turn-arrows-head-casing", "alya-turn-arrows-head-near0", "alya-turn-arrows-head-casing-near1")) {
            assertTrue(id, TurnDeclutter.keeps(id))
        }
    }

    @Test
    fun everyLooksStreetNamesAndNumbersStay() {
        // Liberty, Bright and Positron.
        for (id in listOf("highway-name-major", "highway-name-minor", "highway-name-path", "road_shield_us", "highway-shield-non-us", "highway-shield-us-interstate")) {
            assertTrue(id, TurnDeclutter.keeps(id))
        }
        // Fiord and Black.
        for (id in listOf("highway_name_other", "highway_name_motorway", "highway_ref")) assertTrue(id, TurnDeclutter.keeps(id))
        for (id in listOf("alya-exit-shield", "alya-nav-roadlabels", "alya-me-arrow")) assertTrue(id, TurnDeclutter.keeps(id))
    }

    @Test
    fun placesAndOtherLabelsGo() {
        for (id in listOf("poi_r1", "poi_transit", "label_city", "place_city", "water_name", "alya-places-0", "alya-controls")) {
            assertFalse(id, TurnDeclutter.keeps(id))
        }
    }
}
