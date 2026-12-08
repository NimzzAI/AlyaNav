package app.alya.ui.settings.sections

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.alya.R
import app.alya.core.feedback.Haptics
import app.alya.core.model.TravelMode
import app.alya.ui.map.MapViewModel
import app.alya.ui.settings.GroupDivider
import app.alya.ui.settings.settingsAnchor
import app.alya.ui.settings.Hint
import app.alya.ui.settings.SelectableRow
import app.alya.ui.settings.SettingsGroup
import app.alya.ui.settings.SettingsScaffold
import app.alya.ui.settings.ToggleRow
import app.alya.ui.dpadHighlight
import app.alya.ui.map.NavFraming
import app.alya.ui.dpadRowSibling
import androidx.compose.foundation.shape.RoundedCornerShape as DpadShape

/** Navigation sub-screen: guidance toggles, vibrate chips, cameras, live re-checks. Parking
 *  history moved to Saved places and the demo modes to Diagnostics (2026-09-17). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun NavigationSettingsScreen(vm: MapViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("alya_settings", android.content.Context.MODE_PRIVATE) }
    SettingsScaffold(stringResource(R.string.settings_navigation), onBack) { topRow ->
        Spacer(Modifier.height(4.dp))
        var keepAwake by remember { mutableStateOf(prefs.getBoolean("keep_screen_on_nav", true)) }
        SettingsGroup {
        ToggleRow(
            label = stringResource(R.string.settings_keep_screen_on),
            checked = keepAwake,
            onCheckedChange = {
                keepAwake = it
                prefs.edit().putBoolean("keep_screen_on_nav", it).apply()
            },
            hint = stringResource(R.string.settings_keep_screen_on_hint),
            // The top focusable control: Back routes its DOWN here, UP from here goes back to Back.
            switchModifier = topRow,
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_lock_screen_nav),
            checked = app.alya.ui.LockScreenNav.on.value,
            onCheckedChange = { app.alya.ui.LockScreenNav.set(context, it) },
            hint = stringResource(R.string.settings_lock_screen_nav_hint),
        )
        // Lighting the screen for a turn shows the route only over the lock screen, so it hides
        // with the switch above.
        if (app.alya.ui.LockScreenNav.on.value) {
            ToggleRow(
                label = stringResource(R.string.settings_wake_for_turns),
                checked = app.alya.ui.LockScreenNav.wake.value,
                onCheckedChange = { app.alya.ui.LockScreenNav.setWake(context, it) },
                hint = stringResource(R.string.settings_wake_for_turns_hint),
            )
        }

        // Which route chooser Directions opens. The Google-style picker graduated from an
        // experiment to the default on 2026-09-18; the classic panel stays one toggle away.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_route_picker),
            checked = app.alya.ui.RoutePicker.googleStyle.value,
            onCheckedChange = { app.alya.ui.RoutePicker.set(context, it) },
            hint = stringResource(R.string.settings_route_picker_hint),
        )
        GroupDivider()
        NoTollRouteRow()
        ToggleRow(
            label = stringResource(R.string.settings_toll_transponder),
            checked = app.alya.ui.TollTransponder.on.value,
            onCheckedChange = { app.alya.ui.TollTransponder.set(context, it) },
            hint = stringResource(R.string.settings_toll_transponder_hint),
        )
        // Asks before a drive with tolls starts (issue #909), off by default.
        ToggleRow(
            label = stringResource(R.string.settings_toll_warning),
            checked = app.alya.ui.TollWarning.on.value,
            onCheckedChange = { app.alya.ui.TollWarning.set(context, it) },
            hint = stringResource(R.string.settings_toll_warning_hint),
        )

        // Route bar (issue #228). Off by default: it is extra chrome on the nav screen, and the
        // congestion color already on the route line covers some of the same ground.
        var routeBar by remember { mutableStateOf(prefs.getBoolean("route_bar", false)) }
        GroupDivider()
        // Arrows on the route at the turns ahead (issue #804), on by default.
        ToggleRow(
            label = stringResource(R.string.settings_turn_arrows),
            checked = app.alya.ui.TurnArrows.on.value,
            onCheckedChange = { app.alya.ui.TurnArrows.set(context, it) },
            hint = stringResource(R.string.settings_turn_arrows_hint),
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_route_bar),
            checked = routeBar,
            onCheckedChange = { routeBar = it; vm.setRouteBar(it) },
            hint = stringResource(R.string.settings_route_bar_hint),
        )
        if (routeBar) {
            // Off by default: a bar the driver turned on stays visible (issue #1058).
            var hideEmpty by remember { mutableStateOf(prefs.getBoolean("route_bar_hide_empty", false)) }
            GroupDivider()
            ToggleRow(
                label = stringResource(R.string.settings_route_bar_hide_empty),
                checked = hideEmpty,
                onCheckedChange = { hideEmpty = it; vm.setRouteBarHideEmpty(it) },
                hint = stringResource(R.string.settings_route_bar_hide_empty_hint),
            )
        }
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_nav_north_up),
            checked = app.alya.ui.NavNorthUp.on.value,
            onCheckedChange = { app.alya.ui.NavNorthUp.set(context, it) },
            hint = stringResource(R.string.settings_nav_north_up_hint),
        )
        // Zoom to the next turn (issue #781): heading-up only, the camera pulls out until the next
        // maneuver sits under the turn card (NavFraming, SPEC 4.7).
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_zoom_to_turn),
            checked = app.alya.ui.ZoomToTurn.on.value,
            onCheckedChange = { app.alya.ui.ZoomToTurn.set(context, it) },
            hint = stringResource(R.string.settings_zoom_to_turn_hint),
        )
        // How far out it may go (issue #781): three floors as chips, the pick kept on its own.
        if (app.alya.ui.ZoomToTurn.on.value) {
            androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.settings_zoom_to_turn_floor), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    val floorFocus = remember { List(3) { FocusRequester() } }
                    val picked = app.alya.ui.ZoomToTurn.floor.value.takeIf { it > 0.0 } ?: NavFraming.ZOOM_TURN_MIN
                    listOf(
                        R.string.settings_zoom_to_turn_floor_town,
                        R.string.settings_zoom_to_turn_floor_region,
                        R.string.settings_zoom_to_turn_floor_far,
                    ).forEachIndexed { i, label ->
                        val value = app.alya.ui.ZoomToTurn.FLOORS[i]
                        FilterChip(
                            selected = picked == value,
                            onClick = { app.alya.ui.ZoomToTurn.setFloor(context, value) },
                            label = { Text(stringResource(label)) },
                            shape = CircleShape,
                            modifier = Modifier.dpadHighlight(CircleShape).dpadRowSibling(floorFocus, i),
                        )
                    }
                }
                Hint(stringResource(R.string.settings_zoom_to_turn_floor_hint))
            }
        }
        // Road numbers first (issue #836): a numbered road goes by its number on the pill, the car
        // screen and the directions, instead of a dedication name no sign shows.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_road_numbers),
            checked = app.alya.ui.RoadNumbers.on.value,
            onCheckedChange = { app.alya.ui.RoadNumbers.set(context, it) },
            hint = stringResource(R.string.settings_road_numbers_hint),
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_route_trail),
            checked = app.alya.ui.RouteTrail.on.value,
            onCheckedChange = { app.alya.ui.RouteTrail.set(context, it) },
            hint = stringResource(R.string.settings_route_trail_hint),
        )

        // Bike routing preference (issue #401): safety over speed, on by default.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_bike_safe),
            checked = app.alya.ui.BikeSafe.on.value,
            onCheckedChange = { app.alya.ui.BikeSafe.set(context, it) },
            hint = stringResource(R.string.settings_bike_safe_hint),
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_prefer_buttons),
            checked = app.alya.ui.PreferButtons.on.value,
            onCheckedChange = { app.alya.ui.PreferButtons.set(context, it) },
            hint = stringResource(R.string.settings_prefer_buttons_hint),
        )
        GroupDivider()
        MapKeyRows()
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_pip_turn_card),
            checked = app.alya.ui.PipTurnCard.on.value,
            onCheckedChange = { app.alya.ui.PipTurnCard.set(context, it) },
            hint = stringResource(R.string.settings_pip_turn_card_hint),
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_faster_auto),
            checked = app.alya.ui.FasterRouteAuto.accept.value,
            onCheckedChange = { app.alya.ui.FasterRouteAuto.set(context, it) },
            hint = stringResource(R.string.settings_faster_auto_hint),
        )
        // The least saving an unanswered offer is taken for (issue #1029), hidden with the switch.
        if (app.alya.ui.FasterRouteAuto.accept.value) {
            androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.settings_faster_auto_min), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    val minFocus = remember { List(app.alya.ui.FasterRouteAuto.MIN_SAVE_CHOICES.size) { FocusRequester() } }
                    app.alya.ui.FasterRouteAuto.MIN_SAVE_CHOICES.forEachIndexed { i, minutes ->
                        FilterChip(
                            selected = app.alya.ui.FasterRouteAuto.minSave.value == minutes,
                            onClick = { app.alya.ui.FasterRouteAuto.setMinSave(context, minutes) },
                            // The minutes print as the offer card prints its saving.
                            label = {
                                Text(
                                    if (minutes == 0) stringResource(R.string.settings_faster_auto_min_any)
                                    else app.alya.ui.formatDuration(minutes * 60.0)
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.dpadHighlight(CircleShape).dpadRowSibling(minFocus, i),
                        )
                    }
                }
                Hint(stringResource(R.string.settings_faster_auto_min_hint))
            }
        }
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_pause_in_bar),
            checked = app.alya.ui.PauseInBar.on.value,
            onCheckedChange = { app.alya.ui.PauseInBar.set(context, it) },
            // With Prefer buttons on the bar carries the step-list button as well, so say so.
            hint = stringResource(
                if (app.alya.ui.PreferButtons.on.value) R.string.settings_pause_in_bar_hint_buttons
                else R.string.settings_pause_in_bar_hint
            ),
        )
        }
        Spacer(Modifier.height(12.dp))
        SettingsGroup {
        Text(
            stringResource(R.string.settings_road_label),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
        )
        listOf(
            app.alya.ui.RoadLabel.BAR to stringResource(R.string.settings_road_label_bar),
            app.alya.ui.RoadLabel.IN_BAR to stringResource(R.string.settings_road_label_inbar),
            app.alya.ui.RoadLabel.PUCK to stringResource(R.string.settings_road_label_puck),
            app.alya.ui.RoadLabel.OFF to stringResource(R.string.settings_road_label_off),
        ).forEach { (id, label) ->
            SelectableRow(
                label = label,
                selected = app.alya.ui.RoadLabel.mode.value == id,
                onClick = { app.alya.ui.RoadLabel.set(context, id) },
            )
        }
        Hint(stringResource(R.string.settings_road_label_hint))

        // Arrow size + colors (issue #344): bigger targets for aging eyes, and a white disc so
        // the puck does not blend into the blue route line.
        GroupDivider()
        Text(
            stringResource(R.string.settings_puck_size),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.settingsAnchor(stringResource(R.string.settings_puck_size)).padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
        )
        listOf(
            app.alya.ui.PuckStyle.SIZE_NORMAL to stringResource(R.string.settings_puck_size_normal),
            app.alya.ui.PuckStyle.SIZE_LARGE to stringResource(R.string.settings_puck_size_large),
            app.alya.ui.PuckStyle.SIZE_XL to stringResource(R.string.settings_puck_size_xl),
        ).forEach { (id, label) ->
            SelectableRow(
                label = label,
                selected = app.alya.ui.PuckStyle.size.value == id,
                onClick = { app.alya.ui.PuckStyle.setSize(context, id) },
            )
        }
        if (app.alya.ui.PuckStyle.shape.value == app.alya.ui.PuckStyle.SHAPE_ARROW) {
        GroupDivider()
        Text(
            stringResource(R.string.settings_puck_style),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.settingsAnchor(stringResource(R.string.settings_puck_style)).padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
        )
        listOf(
            app.alya.ui.PuckStyle.STYLE_BLUE to stringResource(R.string.settings_puck_style_blue),
            app.alya.ui.PuckStyle.STYLE_WHITE to stringResource(R.string.settings_puck_style_white),
        ).forEach { (id, label) ->
            SelectableRow(
                label = label,
                selected = app.alya.ui.PuckStyle.style.value == id,
                onClick = { app.alya.ui.PuckStyle.setStyle(context, id) },
            )
        }
        }

        // The nav icon (discussion #611): the arrow above, or a car in one of a few colors.
        GroupDivider()
        Text(
            stringResource(R.string.settings_puck_shape),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp),
        )
        Text(
            stringResource(R.string.settings_puck_shape_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
        )
        app.alya.ui.map.PuckPicker.SHAPES.forEach { (id, labelRes) ->
            SelectableRow(
                label = stringResource(labelRes),
                selected = app.alya.ui.PuckStyle.shape.value == id,
                onClick = { app.alya.ui.PuckStyle.setShape(context, id) },
            )
        }
        // What the drive will show, drawn by the same code.
        val puckKey = app.alya.ui.PuckStyle.key()
        val puckPreview = androidx.compose.runtime.remember(puckKey) {
            // The alternatives preview as the 3D model they drive as; the arrow as it is drawn now.
            val shape = app.alya.ui.PuckStyle.shape.value
            if (shape == app.alya.ui.PuckStyle.SHAPE_ARROW) app.alya.ui.map.navPuckBitmap().asImageBitmap()
            else app.alya.ui.map.puckPreviewBitmap(shape, app.alya.ui.PuckStyle.carColor.value, 202).asImageBitmap()
        }
        androidx.compose.foundation.Image(
            puckPreview, contentDescription = null,
            modifier = Modifier.padding(start = 20.dp, top = 4.dp).size(64.dp),
        )
        if (app.alya.ui.PuckStyle.isCar()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                app.alya.ui.map.PuckPicker.CAR_COLORS.forEach { (id, label) ->
                    FilterChip(
                        selected = app.alya.ui.PuckStyle.carColor.value == id,
                        onClick = { app.alya.ui.PuckStyle.setCarColor(context, id) },
                        label = { Text(stringResource(label)) },
                        shape = CircleShape,
                        modifier = Modifier.dpadHighlight(CircleShape),
                    )
                }
            }
        }

        var trafficLights by remember { mutableStateOf(prefs.getBoolean("nav_traffic_lights", app.alya.ui.map.NAV_TRAFFIC_LIGHTS_DEFAULT)) }
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_nav_tap_places),
            checked = app.alya.ui.MapPoiPrefs.navTapPlaces.value,
            onCheckedChange = { app.alya.ui.MapPoiPrefs.setNavTapPlaces(context, it) },
            hint = stringResource(R.string.settings_nav_tap_places_hint),
        )
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_traffic_lights),
            checked = trafficLights,
            onCheckedChange = {
                trafficLights = it
                prefs.edit().putBoolean("nav_traffic_lights", it).apply()
            },
            hint = stringResource(R.string.settings_traffic_lights_hint),
        )
        // Ask before ending a drive (issue #624), off by default.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_confirm_end_nav),
            checked = app.alya.ui.NavEndConfirm.on.value,
            onCheckedChange = { app.alya.ui.NavEndConfirm.set(context, it) },
            hint = stringResource(R.string.settings_confirm_end_nav_hint),
        )
        // Lane arrows on the car's turn card (issue #866), on by default; the car's settings have
        // the same switch.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_car_lanes),
            checked = app.alya.ui.CarLanes.on.value,
            onCheckedChange = { app.alya.ui.CarLanes.set(context, it) },
            hint = stringResource(R.string.settings_car_lanes_hint),
        )
        // The speed + limit badge, phone and car (issue #625). On by default; a dash that shows
        // both already makes it clutter.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_speed_display),
            checked = app.alya.ui.SpeedDisplay.on.value,
            onCheckedChange = { app.alya.ui.SpeedDisplay.set(context, it) },
            hint = stringResource(R.string.settings_speed_display_hint),
        )
        // The car's own badge, nested: off by default since the car has a speedometer.
        if (app.alya.ui.SpeedDisplay.on.value) {
            ToggleRow(
                label = stringResource(R.string.settings_car_speed),
                checked = app.alya.ui.CarSpeed.on.value,
                onCheckedChange = { app.alya.ui.CarSpeed.set(context, it) },
                hint = stringResource(R.string.settings_car_speed_hint),
            )
        }
        // Over-the-limit voice alert (issue #404): its own opt-in, off by default. Sits with the
        // other spoken extras; the timing is in :core SpeedingAlerts.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_speeding_alert),
            checked = app.alya.ui.SpeedingAlert.on.value,
            onCheckedChange = { app.alya.ui.SpeedingAlert.set(context, it) },
            hint = stringResource(R.string.settings_speeding_alert_hint),
        )
        // Warning before the posted limit ahead drops sharply (issue #857): off by default, with
        // the size of drop and the voice nested under it. The logic is in :core LimitDrops.
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_limit_drop_alert),
            checked = app.alya.ui.LimitDropAlert.on.value,
            onCheckedChange = { app.alya.ui.LimitDropAlert.set(context, it) },
            hint = stringResource(R.string.settings_limit_drop_alert_hint),
        )
        if (app.alya.ui.LimitDropAlert.on.value) {
            androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(stringResource(R.string.settings_limit_drop_min), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    val dropFocus = remember { List(app.alya.ui.LimitDropAlert.KMH.size) { FocusRequester() } }
                    val values = if (app.alya.ui.Units.imperial.value) app.alya.ui.LimitDropAlert.MPH else app.alya.ui.LimitDropAlert.KMH
                    val unit = if (app.alya.ui.Units.imperial.value) "mph" else "km/h"
                    values.forEachIndexed { i, v ->
                        FilterChip(
                            selected = app.alya.ui.LimitDropAlert.level.intValue == i,
                            onClick = { app.alya.ui.LimitDropAlert.setLevel(context, i) },
                            label = { Text("$v $unit") },
                            shape = CircleShape,
                            modifier = Modifier.dpadHighlight(CircleShape).dpadRowSibling(dropFocus, i),
                        )
                    }
                }
            }
            ToggleRow(
                label = stringResource(R.string.settings_limit_drop_voice),
                checked = app.alya.ui.LimitDropAlert.voice.value,
                onCheckedChange = { app.alya.ui.LimitDropAlert.setVoice(context, it) },
                hint = stringResource(R.string.settings_limit_drop_voice_hint),
            )
        }
        }

        SettingsGroup {
        androidx.compose.foundation.layout.Column(Modifier.padding(horizontal = 16.dp)) {
        Text(stringResource(R.string.settings_vibrate_on_turns), style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
        // One chip per travel mode (was four stacked switch rows - a lot of vertical space
        // for a setting most people touch once). Selected = that mode vibrates at turns.
        // FlowRow, not a scrollable Row: on a narrow screen / low density the fourth chip
        // rendered partially cut with no hint that the row scrolls (user report, 2026-07-16) -
        // wrapping onto a second line keeps every chip fully visible instead.
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // The ROOT swallows bare LEFT/RIGHT (SettingsScaffold), so this horizontal row drives
            // its OWN LEFT/RIGHT via FocusRequesters - requestFocus (not moveFocus) never clears at
            // the ends, and consuming the key stops it reaching the root swallow.
            val chipFocus = remember { List(4) { FocusRequester() } }
            listOf(
                TravelMode.DRIVE to stringResource(R.string.settings_mode_driving),
                TravelMode.WALK to stringResource(R.string.settings_mode_walking),
                TravelMode.BICYCLE to stringResource(R.string.settings_mode_cycling),
                TravelMode.TRANSIT to stringResource(R.string.settings_mode_transit),
            ).forEachIndexed { i, (mode, label) ->
                var on by remember(mode) {
                    val default = if (!prefs.getBoolean(Haptics.KEY, true)) false else Haptics.defaultFor(mode)
                    mutableStateOf(prefs.getBoolean(Haptics.keyFor(mode), default))
                }
                FilterChip(
                    selected = on,
                    onClick = {
                        on = !on
                        prefs.edit().putBoolean(Haptics.keyFor(mode), on).apply()
                    },
                    label = { Text(label) },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier
                        .dpadHighlight(androidx.compose.foundation.shape.CircleShape)
                        .focusRequester(chipFocus[i])
                        .onKeyEvent { ev ->
                            if (ev.key == Key.DirectionRight || ev.key == Key.DirectionLeft) {
                                if (ev.type == KeyEventType.KeyDown) {
                                    if (ev.key == Key.DirectionRight && i < chipFocus.lastIndex) chipFocus[i + 1].requestFocus()
                                    if (ev.key == Key.DirectionLeft && i > 0) chipFocus[i - 1].requestFocus()
                                }
                                true
                            } else {
                                false
                            }
                        },
                )
            }
        }
        Hint(stringResource(R.string.settings_vibrate_hint))
        }
        }

        Spacer(Modifier.height(8.dp))
        // What a location link from another app does (discussion #640).
        SettingsGroup(title = stringResource(R.string.settings_link_action)) {
            listOf(
                app.alya.ui.LinkAction.PLACE to R.string.settings_link_action_place,
                app.alya.ui.LinkAction.DIRECTIONS to R.string.settings_link_action_directions,
                app.alya.ui.LinkAction.START to R.string.settings_link_action_start,
            ).forEachIndexed { i, (key, label) ->
                if (i > 0) GroupDivider()
                SelectableRow(
                    label = stringResource(label),
                    selected = app.alya.ui.LinkAction.mode.value == key,
                    onClick = { app.alya.ui.LinkAction.set(context, key) },
                )
            }
        }
        Hint(stringResource(R.string.settings_link_action_hint))
        Spacer(Modifier.height(8.dp))
        CameraSettingsGroup()
        Spacer(Modifier.height(8.dp))
        SettingsGroup(title = stringResource(R.string.settings_road_alerts_group)) {
            ToggleRow(
                label = stringResource(R.string.settings_bridge_openings),
                checked = app.alya.ui.BridgeAlert.on.value,
                onCheckedChange = { app.alya.ui.BridgeAlert.set(context, it) },
                hint = stringResource(R.string.settings_bridge_openings_hint),
            )
        }
        Spacer(Modifier.height(8.dp))
        LiveRechecksGroup(vm)
        Spacer(Modifier.height(8.dp))
        SettingsGroup {
            ToggleRow(
                label = stringResource(R.string.settings_fused_position),
                checked = app.alya.ui.FreeFused.on.value,
                onCheckedChange = { app.alya.ui.FreeFused.set(context, it) },
                hint = stringResource(R.string.settings_fused_position_hint),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
