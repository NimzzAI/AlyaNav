package app.alya.ui.settings.sections

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.alya.R
import app.alya.ui.settings.GroupDivider
import app.alya.ui.settings.Hint
import app.alya.ui.settings.SectionTitle
import app.alya.ui.settings.SettingsGroup
import app.alya.ui.settings.ToggleRow

// The switches that decide what Google is asked. Each is one row here, drawn on its own page
// and again in [GoogleUsesSection] (Settings > Privacy, and the first run). The state lives in
// process-wide holders, so the two copies stay in step.

/** Whether a tapped open place is looked up on Google. Only meaningful while open places draw. */
@Composable
internal fun TappedLookupRow(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_places_lookup),
        checked = app.alya.ui.MapPoiPrefs.lookupTappedPlaces.value,
        onCheckedChange = { app.alya.ui.MapPoiPrefs.setLookupTappedPlaces(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_places_lookup_hint),
    )
}

/** Whether a dropped pin, a tapped house number or a building asks Google for its address. */
@Composable
internal fun PinAddressRow(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_pin_lookup),
        checked = app.alya.ui.GooglePinLookup.on.value,
        onCheckedChange = { app.alya.ui.GooglePinLookup.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_pin_lookup_hint),
    )
}

/** What a place page loads from Google: reviews, the full reviews page, photos, popular times. */
@Composable
internal fun ReviewAndPhotoRows(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_show_reviews),
        checked = app.alya.ui.ShowReviews.on.value,
        onCheckedChange = { app.alya.ui.ShowReviews.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_show_reviews_hint),
    )
    if (app.alya.ui.ShowReviews.on.value) {
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_reviews_on_tap),
            checked = app.alya.ui.ReviewsOnTap.on.value,
            onCheckedChange = { app.alya.ui.ReviewsOnTap.set(context, it) },
            hint = if (compact) null else stringResource(R.string.settings_reviews_on_tap_hint),
        )
    }
    GroupDivider()
    ToggleRow(
        label = stringResource(R.string.settings_read_all_reviews),
        checked = app.alya.ui.LiveReviews.on.value,
        onCheckedChange = { app.alya.ui.LiveReviews.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_read_all_reviews_hint),
    )
    GroupDivider()
    ToggleRow(
        label = stringResource(R.string.settings_load_photos),
        checked = app.alya.ui.LoadPhotos.on.value,
        onCheckedChange = { app.alya.ui.LoadPhotos.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_load_photos_hint),
    )
    if (app.alya.ui.LoadPhotos.on.value) {
        GroupDivider()
        ToggleRow(
            label = stringResource(R.string.settings_photos_on_tap),
            checked = app.alya.ui.PhotosOnTap.on.value,
            onCheckedChange = { app.alya.ui.PhotosOnTap.set(context, it) },
            hint = if (compact) null else stringResource(R.string.settings_photos_on_tap_hint),
        )
    }
    GroupDivider()
    ToggleRow(
        label = stringResource(R.string.settings_details_retry),
        checked = app.alya.ui.DetailsRetry.on.value,
        onCheckedChange = { app.alya.ui.DetailsRetry.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_details_retry_hint),
    )
}

@Composable
internal fun FullPlaceLoadRow(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_full_place_load),
        checked = app.alya.ui.FullPlaceLoad.on.value,
        onCheckedChange = { app.alya.ui.FullPlaceLoad.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_full_place_load_hint),
    )
}

@Composable
internal fun OtherLocationsRow(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_other_locations_auto),
        checked = app.alya.ui.OtherLocationsAuto.on.value,
        onCheckedChange = { app.alya.ui.OtherLocationsAuto.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_other_locations_auto_hint),
    )
}

@Composable
internal fun LiveTrafficRow(switchModifier: Modifier = Modifier, compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_live_traffic),
        checked = app.alya.ui.Traffic.on.value,
        onCheckedChange = { app.alya.ui.Traffic.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_live_traffic_hint),
        switchModifier = switchModifier,
    )
}

@Composable
internal fun RouteTrafficOnTapRow(vm: app.alya.ui.map.MapViewModel, compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_route_traffic_on_tap),
        checked = app.alya.ui.RouteTrafficOnTap.on.value,
        onCheckedChange = { app.alya.ui.RouteTrafficOnTap.set(context, it); vm.syncRouteTraffic() },
        hint = if (compact) null else stringResource(R.string.settings_route_traffic_on_tap_hint),
    )
}

/** A second directions request per planned drive, with tolls avoided ([app.alya.ui.TollOption]). */
@Composable
internal fun NoTollRouteRow(compact: Boolean = false) {
    val context = LocalContext.current
    ToggleRow(
        label = stringResource(R.string.settings_toll_option),
        checked = app.alya.ui.TollOption.on.value,
        onCheckedChange = { app.alya.ui.TollOption.set(context, it) },
        hint = if (compact) null else stringResource(R.string.settings_toll_option_hint),
    )
}

/** The traffic and route re-check during navigation, a Google request about every two minutes. */
@Composable
internal fun LiveRechecksRow(vm: app.alya.ui.map.MapViewModel, compact: Boolean = false) {
    var liveRechecks by remember { mutableStateOf(vm.liveRechecksOn()) }
    ToggleRow(
        label = stringResource(R.string.settings_live_rechecks),
        checked = liveRechecks,
        onCheckedChange = { on ->
            liveRechecks = on
            vm.setLiveRechecks(on)
        },
        hint = if (compact) null else stringResource(R.string.settings_live_rechecks_hint),
    )
}

/**
 * Every switch that decides what Google is asked, in one list: where the map's places come from,
 * what a place page loads, and what a route and a drive ask. Shown in Settings > Privacy while
 * Google is on, and on the first run behind "Choose what Google is used for". Labels only: each
 * row's explanation is on its own page, and here it would bury the list.
 */
@Composable
internal fun GoogleUsesSection(vm: app.alya.ui.map.MapViewModel, topRow: Modifier = Modifier, title: Boolean = true) {
    if (title) SectionTitle(stringResource(R.string.settings_google_uses))
    Hint(stringResource(R.string.settings_google_uses_hint))
    Spacer(Modifier.height(4.dp))
    PlacesSourceGroup(topRow, compact = true)
    Spacer(Modifier.height(8.dp))
    SettingsGroup(title = stringResource(R.string.settings_place_pages)) {
        if (app.alya.ui.MapPoiPrefs.showPois.value && app.alya.ui.MapPoiPrefs.openPlaces) {
            TappedLookupRow(compact = true)
            GroupDivider()
        }
        PinAddressRow(compact = true)
        GroupDivider()
        ReviewAndPhotoRows(compact = true)
        GroupDivider()
        FullPlaceLoadRow(compact = true)
        GroupDivider()
        OtherLocationsRow(compact = true)
    }
    Spacer(Modifier.height(8.dp))
    SettingsGroup(title = stringResource(R.string.settings_google_uses_traffic)) {
        RouteTrafficOnTapRow(vm, compact = true)
        GroupDivider()
        NoTollRouteRow(compact = true)
        GroupDivider()
        LiveRechecksRow(vm, compact = true)
        GroupDivider()
        LiveTrafficRow(compact = true)
    }
}
