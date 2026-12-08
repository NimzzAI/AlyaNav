package app.alya

import android.app.Application
import android.content.Context
import app.alya.core.diag.DiagLog
import app.alya.diag.CrashCatcher
import app.alya.ui.AppLocale
import app.alya.ui.Onboarding
import app.alya.ui.Traffic
import app.alya.ui.TransitLayer
import app.alya.ui.Units
import app.alya.ui.theme.AppTheme
import app.alya.ui.theme.DynamicColor
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AlyaApp : Application(), coil.ImageLoaderFactory {
    @Inject lateinit var diag: DiagLog
    @Inject lateinit var http: okhttp3.OkHttpClient
    @Inject lateinit var locationProvider: app.alya.core.location.LocationProvider
    // Built here, before anything below asks for a link: the store applies the cached bundle's
    // pushed links as it is made, and the fonts and camera fetches at start read them.
    @Inject lateinit var calibrationStore: app.alya.core.config.CalibrationStore

    /** Coil with a HARD memory-cache cap. The default budget is ~25% of the app's heap CLASS,
     *  and largeHeap makes that class huge - on a 512 MB large heap Coil happily retains up to
     *  ~128 MB of decoded gallery bitmaps by design, which is most of the "rapid place churn
     *  runs into the ceiling" OOM (issue #182; measured: 3 gallery-bearing places grew the live
     *  Dalvik heap 14 -> 94 MB). 48 MB still holds a couple of screens of thumbnails + a hero
     *  or two; everything else re-decodes from Coil's disk cache, which is untouched. */
    override fun newImageLoader(): coil.ImageLoader = coil.ImageLoader.Builder(this)
        // The shared client (Google hosts go over Cronet and are counted), with Chrome's image
        // headers put on Google image requests first; Coil's own client said "okhttp/4.12.0".
        .okHttpClient { http.newBuilder().apply { interceptors().add(0, app.alya.core.net.GoogleTransport.imageHeaders) }.build() }
        .memoryCache {
            coil.memory.MemoryCache.Builder(this)
                .maxSizeBytes(if (app.alya.ui.MemoryPressure.lowRam) 16 * 1024 * 1024 else 48 * 1024 * 1024)
                .build()
        }
        .build()

    /** Apply the persisted in-app language to the Application context too (no-op when following the
     *  system), so `getString` from the ViewModel/nav-notification also localizes — resolved at launch
     *  from the saved pref (an in-session change re-reads it on next launch). */
    /**
     * Hand OS memory pressure to every holder that owns a large or native allocation (ported from
     * alya-dpad, 2026-07-23). Before this existed nothing in the app implemented
     * ComponentCallbacks2, so a TRIM_MEMORY_COMPLETE released nothing at all and the OS had no
     * option but to kill us. Coil's own cache is trimmed here; everything else releases through
     * [app.alya.ui.MemoryPressure].
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        app.alya.ui.MemoryPressure.dispatch(level)
        app.alya.diag.TripNote.add("memory: the system asked for memory back (level $level)")
        if (app.alya.ui.MemoryPressure.isSevere(level)) {
            runCatching { coil.Coil.imageLoader(this).memoryCache?.clear() }
        }
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLocale.wrap(app.alya.ui.AdaptiveDensity.wrap(base)))
    }

    override fun onCreate() {
        // Before super.onCreate injects anything: a dial read while the graph is built (the
        // fan-out's ambientFanoutPermits) takes the adb override too.
        app.alya.ui.AppTune.install()
        super.onCreate()
        // A build's own data links (a local test server, -PobfManifestUrl= and the like), before
        // anything fetches. Blank means the compiled default in AlyaLinks.
        app.alya.core.config.AlyaLinks.compiled = mapOf(
            app.alya.core.config.AlyaLinks.OBF_MANIFEST to BuildConfig.OBF_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.OVERLAY_MANIFEST to BuildConfig.OVERLAY_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.MAXSPEED_MANIFEST to BuildConfig.MAXSPEED_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.ADDRESS_MANIFEST to BuildConfig.ADDRESS_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.PLACES_MANIFEST to BuildConfig.PLACES_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.CELLS_MANIFEST to BuildConfig.CELLS_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.BASEMAP_MANIFEST to BuildConfig.BASEMAP_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.WORLD_BASEMAP to BuildConfig.WORLD_BASEMAP_URL,
            app.alya.core.config.AlyaLinks.POI_PACK_MANIFEST to BuildConfig.POI_PACK_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.FLOCK_MANIFEST to BuildConfig.FLOCK_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.ROAD_FEATURES_MANIFEST to BuildConfig.ROAD_FEATURES_MANIFEST_URL,
            app.alya.core.config.AlyaLinks.MAP_FONTS to BuildConfig.MAP_FONTS_URL,
        ).filterValues { it.isNotBlank() }
        // Device memory class first: the Coil cap and the eager-warm decisions read it.
        app.alya.ui.MemoryPressure.init(this)
        app.alya.ui.SpeechPreload.init(this) // after MemoryPressure: its default reads the RAM tier
        app.alya.ui.FullPlaceLoad.init(this)
        // Google-host requests over Chrome's network stack (Cronet), built lazily on the first one.
        // Calibration `useCronet` 0, or an engine that fails to build, leaves them on OkHttp.
        // Before Cronet opens its cache: a due rotation deletes it (Settings > Privacy).
        app.alya.web.SessionRotation.init(this)
        app.alya.web.GoogleStanding.init(this)
        app.alya.web.GoogleTelemetry.init(this)
        app.alya.diag.GoogleUsageStore.init(this) // Settings > Privacy > Requests to Google
        // adb-only: `setprop debug.alya.tune.feedDump 1` saves raw review-feed replies to
        // Android/data/app.alya/files/feeddump/ (ReviewFeedDebug). Never on otherwise.
        if (app.alya.ui.AppTune.localOn("feedDump")) {
            val dir = getExternalFilesDir("feeddump")
            app.alya.core.data.google.ReviewFeedDebug.sink = { raw ->
                dir?.let { java.io.File(it, "qv9Egd-${System.currentTimeMillis()}.txt").writeText(raw) }
            }
        }
        // adb-only: `setprop debug.alya.tune.netLog 1` also opens the WebViews to Chrome's remote
        // inspector (adb forward to webview_devtools_remote_<pid>), for reading their real headers.
        if (app.alya.ui.AppTune.localOn("netLog")) android.webkit.WebView.setWebContentsDebuggingEnabled(true)
        // A test switch for the routes' fallbacks (ValhallaRouter.matchOff). adb only.
        app.alya.core.data.ValhallaRouter.matchOff = app.alya.ui.AppTune.localOn("noMatch")
        // Google's turns kept even where both open routers find them banned (TurnBans). adb only.
        app.alya.core.data.naming.TurnBans.off = app.alya.ui.AppTune.localOn("turnBansOff")
        app.alya.ui.AppTune.local("turnBanSpliceMaxM")?.let { app.alya.core.data.naming.TurnBans.spliceMaxM = it }
        app.alya.web.SessionRotation.appJar = http.cookieJar as? app.alya.core.di.ResettableCookieJar
        app.alya.net.CronetHolder.init(this)
        app.alya.core.net.GoogleTransport.interceptor = app.alya.net.CronetTransport(http.cookieJar, app.alya.web.WebViewCookieJar())
        // Push the device class down to :core, which cannot read an :app holder (same seam as
        // CategoryFilter.enabled). Gates the ambient POI fan-out in GoogleMapsDataSource.
        app.alya.core.data.LowRamMode.enabled = app.alya.ui.MemoryPressure.lowRam
        app.alya.core.data.RouterTestHooks.openRouterDown = app.alya.ui.AppTune.localOn("openRouterDown")
        app.alya.offline.StorageLocation.init(this)
        app.alya.offline.RoadNameTileSource.install(this) // street names for LineNamer (issue #478)
        Units.init(this)
        // The desktop window size Google's requests describe: picked once per install, then kept
        // (a size that changed per launch would be its own oddity). See BrowserViewport.
        run {
            val p = getSharedPreferences("alya_settings", MODE_PRIVATE)
            val idx = p.getInt("browser_viewport", -1).takeIf { it >= 0 }
                ?: kotlin.random.Random.nextInt(app.alya.core.data.google.BrowserViewport.CHOICES.size).also { p.edit().putInt("browser_viewport", it).apply() }
            val (w, h) = app.alya.core.data.google.BrowserViewport.choice(idx)
            app.alya.core.data.google.BrowserViewport.set(w, h)
        }
        app.alya.ui.Clock24.refresh(this) // the 12/24-hour clock setting (issue #357); MainActivity refreshes it on resume
        app.alya.core.data.transit.Transitous.durationFormatter = { secs -> app.alya.ui.formatDuration(secs.toDouble()) }
        app.alya.core.i18n.DelayText.formatter = { min ->
            if (min > 0) getString(R.string.transit_min_late, min) else getString(R.string.transit_min_early, -min)
        }
        AppTheme.init(this)
        DynamicColor.init(this)
        AppLocale.init(this) // resolve the app language (system default) → drives the nav-text locale
        Traffic.init(this)
        TransitLayer.init(this)
        app.alya.ui.BikeShareLayer.init(this) // bike-share stations, off by default (SPEC 8)
        app.alya.ui.BikeShareTrips.init(this) // bike-share trips in transit directions, off by default (SPEC 8)
        app.alya.ui.SatelliteLayer.init(this) // persisted satellite-imagery toggle
        app.alya.ui.LayersButton.init(this) // persisted show/hide of the map layers button
        app.alya.ui.MapTilt.init(this) // two-finger tilt on/off (issue #627)
        app.alya.ui.SmoothZoom.init(this) // Settings > Map "Smooth zoom"
        app.alya.ui.NorthLock.init(this) // Settings > Map "Keep north up"
        app.alya.ui.PopularTimesHint.init(this) // the popular-times placeholder (issue #904)
        app.alya.ui.TurnWithTravel.init(this) // Settings > Map "Turn the map as you drive" (issue #905)
        app.alya.ui.ParkingButton.init(this) // parking button shown with no spot saved (issue #626)
        app.alya.ui.LinkAction.init(this) // what a location link from another app does (discussion #640)
        app.alya.ui.StartView.init(this) // where the map opens, and the view picked for it
        app.alya.ui.NavEndConfirm.init(this) // ask before ending a drive, off by default (issue #624)
        app.alya.ui.SpeedDisplay.init(this) // speed + limit badge on/off, phone and car (issue #625)
        app.alya.ui.Topography.init(this)
        app.alya.ui.Flock.init(this) // load the persisted surveillance-camera toggle (else it read false every launch)
        app.alya.ui.SpeedCams.init(this) // same init-or-it-reads-false trap as Flock
        app.alya.ui.SpeedCamWarn.init(this) // spoken camera warning (issue #229), off by default
        app.alya.ui.SpeedingAlert.init(this) // spoken over-the-limit alert (issue #404), off by default
        app.alya.ui.LimitDropAlert.init(this) // warning before the limit ahead drops (issue #857), off by default
        app.alya.ui.BridgeAlert.init(this) // bridge openings on the route in the Netherlands, on by default
        app.alya.ui.TollOption.init(this) // a no-toll route beside the others when the fastest may have tolls, on by default
        app.alya.ui.TollTransponder.init(this) // a toll shown on a route leaves out the no-transponder fee, off by default
        app.alya.ui.TollWarning.init(this) // Start asks before a drive with tolls (issue #909), off by default
        app.alya.ui.GooglePinLookup.init(this) // a dropped pin's address from Google, on by default
        app.alya.ui.BikeSafe.init(this) // bike routes prefer lanes and quiet streets (issue #401), on by default
        // The chooser's sticky avoid toggles, for the nav session's own fetches from the first
        // drive on (a resumed drive or an Android Auto start never opens the phone's chooser).
        getSharedPreferences("alya_settings", MODE_PRIVATE).let { p ->
            app.alya.core.data.RoutingPrefs.avoidTolls = p.getBoolean("avoid_tolls", false)
            app.alya.core.data.RoutingPrefs.avoidHighways = p.getBoolean("avoid_highways", false)
            app.alya.core.data.RoutingPrefs.avoidFerries = p.getBoolean("avoid_ferries", false)
        }
        app.alya.ui.FlockRouteAlert.init(this) // load the persisted "warn about cameras on route" toggle
        app.alya.ui.FlockDetour.init(this) // side-street detours around cameras (issue #600), nested under it
        app.alya.ui.FlockNavAlert.init(this) // plate-camera card + spoken alert while navigating, off by default
        // Parse the bundled on-device ALPR/Flock camera dataset off the main thread (map layer draws
        // instantly, route counts are reliable), then refresh from the hosted manifest so the data updates
        // without an app release (weekly CI cron re-hosts a newer version; a bump swaps it in on next launch).
        CoroutineScope(Dispatchers.IO).launch {
            // The "maps app" entry follows the launcher's name (one call, then a no-op).
            runCatching { app.alya.ui.AppNameAlias.syncPanel(this@AlyaApp) }
            // The catalog regions' real boundaries (issue #599): until this lands, region picks
            // fall back to their boxes, which is what they always were.
            app.alya.offline.RegionPolys.ensureLoaded(this@AlyaApp)
            app.alya.data.FlockCameras.ensureLoaded(this@AlyaApp)
            app.alya.data.FlockCameras.refresh(this@AlyaApp, app.alya.core.config.AlyaLinks.flockManifest())
            // Toll prices (SPEC 7): the bundled file, then a newer one from the tolls release.
            app.alya.data.TollFile.ensureLoaded(this@AlyaApp)
            app.alya.data.TollFile.refresh(this@AlyaApp, app.alya.core.config.AlyaLinks.tollsManifest())
        }
        app.alya.ui.SimLocation.onChange = {
            locationProvider.pinned = it
            android.util.Log.i("AlyaSim", "simulated location " + if (it != null) "on" else "off")
        }
        app.alya.ui.SimLocation.init(this)
        app.alya.ui.UiScale.init(this)
        app.alya.ui.PageTransitions.init(this)
        app.alya.ui.AppFont.init(this) // user-supplied UI font (issue #252)
        app.alya.ui.MapColors.init(this)
        app.alya.ui.MapButtonShape.init(this) // round or square map buttons (issue #797)
        app.alya.ui.TurnArrows.init(this) // arrows on the route at the turns ahead (issue #804)
        app.alya.ui.CarSpeed.init(this) // the car's speed badge, off by default
        app.alya.ui.CarLanes.init(this) // lane guidance on the car's turn card, on by default (issue #866)
        app.alya.ui.LiveReviews.init(this)
        app.alya.ui.ShowReviews.init(this)
        app.alya.ui.LoadPhotos.init(this)
        app.alya.ui.OfflinePlaces.init(this)
        app.alya.ui.ReviewsOnTap.init(this)
        app.alya.ui.PhotosOnTap.init(this)
        app.alya.ui.DetailsRetry.init(this)
        app.alya.ui.OtherLocationsAuto.init(this)
        app.alya.ui.OpenNowDefault.init(this) // kinds of places start with Open now on, off by default (issue #1027)
        app.alya.ui.ResultTapZoom.init(this) // a tapped result pin zooms in, on by default (issue #1003)
        app.alya.ui.RouteTrafficOnTap.init(this)
        app.alya.core.data.RoutingPrefs.googleTraffic = !app.alya.ui.RouteTrafficOnTap.on.value
        app.alya.ui.HideAdult.init(this)
        app.alya.ui.HideExternalLinks.init(this)
        app.alya.ui.GoogleFree.init(this) // "Use Alya without Google": mirrors into the :core NoGoogle flag
        app.alya.ui.Buildings3d.init(this)
        app.alya.ui.RouteTrail.init(this)
        app.alya.ui.TurnDeclutterPref.init(this)
        app.alya.ui.CategoryChipsPref.init(this)
        app.alya.ui.QuickChipsPref.init(this) // which quick-category chips show, and their order (issue #779)
        app.alya.ui.RoadLabel.init(this)
        app.alya.ui.NavNorthUp.init(this)
        app.alya.ui.ZoomToTurn.init(this) // zoom out to the next turn while driving, off by default (issue #781)
        app.alya.ui.FreeFused.init(this) // guidance by FreeFused, the fused position, on by default
        app.alya.ui.LockScreenNav.init(this) // a drive shows over the lock screen, on by default
        app.alya.ui.PuckStyle.init(this)
        app.alya.ui.HouseNumbers.init(this) // house-number zoom gate (issue #329)
        app.alya.ui.MapNames.init(this) // which name a map label shows (issue #738)
        app.alya.ui.PreferButtons.init(this)
        app.alya.ui.MapKeys.init(this)
        app.alya.ui.PipTurnCard.init(this)
        app.alya.ui.PauseInBar.init(this)
        app.alya.ui.FasterRouteAuto.init(this)
        app.alya.ui.RegionUpdates.init(this)
        app.alya.ui.BuildingOverlay.init(this)
        app.alya.ui.BuildingDebug.init(this)
        app.alya.ui.MapPoiPrefs.init(this)
        app.alya.offline.OfflineMaps.init(this)
        // Mirrors into the :core flag NavEngine reads (issue #596).
        app.alya.ui.SpokenRoadNames.init(this)
        app.alya.ui.RoadNumbers.init(this) // numbered roads go by their number (issue #836), off by default
        app.alya.ui.SpokenDetail.init(this)
        app.alya.ui.RoutePicker.init(this)
        app.alya.ui.VoiceSearch.init(this)
        app.alya.ui.ContactsSearch.init(this) // contacts-in-search toggle (issue #243)
        app.alya.diag.NavTrace.init(this) // opt-in nav smoothness trace (issue #251)
        app.alya.ui.GyroTurn.init(this) // the drive arrow turned by the gyroscope (Diagnostics)
        app.alya.ui.AutoParking.init(this) // "Save where I park" (Settings > Map)
        app.alya.ui.MapLook.init(this) // which OpenFreeMap look the basemap loads (issue #750); before MapFonts
        app.alya.ui.map.MapFonts.init(this) // Roboto basemap glyphs (cached patched style + async refresh)
        Onboarding.init(this)
        app.alya.ui.WhatsNew.init(this)
        // Persist any fatal crash (stack trace + breadcrumbs) so it survives the
        // restart and can be exported from Settings → Diagnostics next launch.
        CrashCatcher.install(this) { diag.snapshot() }
    }
}
