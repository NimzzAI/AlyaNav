plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "app.alya.core"
    testOptions {
        // The on-demand obf harnesses (ObfSpeedLimitProbeTest, ObfRoadNamesProbeTest) run the real
        // engine on the JVM, and its android.util.Log lines would otherwise throw "not mocked".
        unitTests.isReturnDefaultValues = true
    }
    compileSdk = 37
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.rhino.runtime)
    // OsmAnd obf routing engine (ObfRouteEngine): the router + binary obf reader as plain Java
    // jars, vendored from OsmAndMapCreator's lib (GPLv3, same license as Alya). Gitignored like
    // the sherpa AAR - CI fetches them from the `obf-runtime` infra release; locally copy them in
    // (see CLAUDE.md). Everything else the router needs is already on Android (org.json,
    // kotlin-stdlib) or in this module (kotlinx-serialization). commons-logging + kxml2 are the
    // two desktop assumptions Android does NOT satisfy: OsmAnd logs through commons-logging and
    // instantiates org.kxml2.io.KXmlParser directly (present on a desktop classpath, not visible
    // to apps on modern Android) - both device-caught on the release canary, 2026-07-23.
    // kxml2-alya.jar is upstream kxml2 2.3.0 with its bundled org/xmlpull/** REMOVED - the stock
    // Maven jar duplicates the platform's XmlPullParser interfaces and R8 hard-fails on the
    // library/program split ("Library class android.content.res.XmlResourceParser implements
    // program class org.xmlpull.v1.XmlPullParser").
    // osmand-java.jar comes through :osmand-shaded (its protobuf relocated, so Cronet's can coexist).
    implementation(project(mapOf("path" to ":osmand-shaded", "configuration" to "shadow")))
    implementation(files("libs/osmand-shared-jvm.jar", "libs/gnu-trove-osmand.jar", "libs/kxml2-alya.jar"))
    implementation("commons-logging:commons-logging:1.4.0")

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    // The real org.json for the on-demand obf harness (ObfSpeedLimitProbeTest): the engine reads
    // its region index with JSONArray, and Android's unit-test jar only stubs it.
    testImplementation("org.json:json:20260719")
}

// Forward the trip-audit harness property into the TEST JVM (see NavReplayTest.auditSharedTripLog):
// `-DalyaTrip=…` on the command line sets a GRADLE-daemon property, which the forked test JVM does
// NOT inherit — without this the documented audit command silently skipped the test every time.
tasks.withType<Test>().configureEach {
    System.getProperty("alyaTrip")?.let { systemProperty("alyaTrip", it) }
    System.getProperty("alyaSeg")?.let { systemProperty("alyaSeg", it) }
    System.getProperty("alyaProbe")?.let { systemProperty("alyaProbe", it) }
    System.getProperty("alyaObf")?.let { systemProperty("alyaObf", it) }
    System.getProperty("alyaCells")?.let { systemProperty("alyaCells", it) }
    System.getProperty("alyaLive")?.let { systemProperty("alyaLive", it) }
    System.getProperty("alyaChecks")?.let { systemProperty("alyaChecks", it) }
    System.getProperty("alyaGpx")?.let { systemProperty("alyaGpx", it) }
    System.getProperty("alyaTrips")?.let { systemProperty("alyaTrips", it) }
    // DriveReplayTest: every recorded drive against the accepted summaries (folders outside the repo).
    System.getProperty("alyaDrives")?.let { systemProperty("alyaDrives", it) }
    System.getProperty("alyaDrivesOut")?.let { systemProperty("alyaDrivesOut", it) }
    System.getProperty("alyaDrivesAccept")?.let { systemProperty("alyaDrivesAccept", it) }
    System.getProperty("alyaStudy")?.let { systemProperty("alyaStudy", it) }
    System.getProperty("alyaOne")?.let { systemProperty("alyaOne", it) }
    System.getProperty("alyaLines")?.let { systemProperty("alyaLines", it) }
    System.getProperty("alyaNudge")?.let { systemProperty("alyaNudge", it) }
    System.getProperty("alyaCensus")?.let { systemProperty("alyaCensus", it) }
    System.getProperty("alyaNoSteps")?.let { systemProperty("alyaNoSteps", it) }
    System.getProperty("alyaFeedProbe")?.let { systemProperty("alyaFeedProbe", it) }
    System.getProperty("alyaParity")?.let { systemProperty("alyaParity", it) }
    System.getProperty("alyaParityCase")?.let { systemProperty("alyaParityCase", it) }
    // Painted-roads bake (PaintedRoadsBakeTest): a whole state's streets need a big heap.
    System.getProperty("alyaPaintIn")?.let { systemProperty("alyaPaintIn", it); maxHeapSize = "20g" }
    System.getProperty("alyaPaintOut")?.let { systemProperty("alyaPaintOut", it) }
}
