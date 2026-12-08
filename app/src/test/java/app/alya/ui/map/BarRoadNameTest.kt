package app.alya.ui.map

import app.alya.core.model.LatLng
import app.alya.core.model.Maneuver
import app.alya.core.model.ManeuverType
import app.alya.core.model.Route
import app.alya.core.model.RouteLeg
import app.alya.core.nav.NavState
import app.alya.ui.RoadLabel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class BarRoadNameTest {
    @After fun restore() { RoadLabel.mode.value = RoadLabel.PUCK }

    @Test fun `the road name inside the bar is shortened as the pill's is`() {
        val mans = listOf(
            Maneuver(ManeuverType.DEPART, "Head west", LatLng(38.5560, -121.7500), 600.0, 60.0),
            Maneuver(ManeuverType.TURN_LEFT, "Turn left onto West Covell Boulevard", LatLng(38.5560, -121.7570), 900.0, 80.0, road = "West Covell Boulevard"),
            Maneuver(ManeuverType.ARRIVE, "Arrive", LatLng(38.5600, -121.7650), 0.0, 0.0),
        )
        val route = Route(mans.map { it.location }, listOf(RouteLeg(1500.0, 140.0, null, mans)), 1500.0, 140.0, null)
        val state = MapUiState(navigating = true, activeRoute = route, nav = NavState(stepIndex = 2, distanceToNextManeuver = 400.0))
        RoadLabel.mode.value = RoadLabel.IN_BAR
        assertEquals("W Covell Blvd", barRoadName(state))
    }
}
