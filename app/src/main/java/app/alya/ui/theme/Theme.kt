package app.alya.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

// Containers are set to blue tints too - otherwise Material's defaults leave
// primaryContainer/secondaryContainer a stock purple, which made the map FABs and
// selected chips read "weirdly purple" against the brand.
private val LightColors = lightColorScheme(
    // Neutral near-whites like Google Maps (no teal cast): a full-white page is
    // harsh, and the container roles step down so bars/cards still read as layers.
    background = androidx.compose.ui.graphics.Color(0xFFF8FBFF),
    surface = androidx.compose.ui.graphics.Color(0xFFF8FBFF),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFFF0F6FD),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFFE6EFFA),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFD9E6F5),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFFCFDFF1),
    // Google's neutral grays for the roles Material otherwise fills with its stock purple-tinted
    // baseline: lavender tiles and road-ahead track, purple-gray secondary text and borders.
    onSurface = androidx.compose.ui.graphics.Color(0xFF1F1F1F),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE3ECF7),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF43505F),
    outline = androidx.compose.ui.graphics.Color(0xFF747775),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFFC3D0E0),
    primary = AlyaSky,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFD6E8FA),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0B2540),
    secondary = AlyaSkyDark,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFE4EFFB),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF10263D),
    tertiary = AlyaAmber,
    // Attention surfaces (the faster-route offer, warn-level notices) ride tertiaryContainer.
    // Without these, Material's baseline kicked in and drew them PINK (user 2026-07-14) -
    // amber tints keep them on-brand with the AlyaAmber accent.
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDCBE),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF2C1600),
)

private val DarkColors = darkColorScheme(
    // Neutral near-black surfaces under the sky-blue accent.
    background = androidx.compose.ui.graphics.Color(0xFF131314),
    surface = androidx.compose.ui.graphics.Color(0xFF131314),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF131314),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF131314),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFF1E1F20),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF282A2C),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF333537),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE8EAED),
    // Material's baseline here is a purple-gray (#49454F); Google's neutral instead.
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF444746),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFE3E3E3),
    outline = androidx.compose.ui.graphics.Color(0xFF5F6368),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF5F6368),
    primary = AlyaSkyLight,
    onPrimary = androidx.compose.ui.graphics.Color(0xFF0B2540),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF2C4C70),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFD6E8FA),
    secondary = AlyaSky,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF263B52),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFD0E2F5),
    tertiary = AlyaAmber,
    // See LightColors: baseline tertiaryContainer is pink; keep the attention cards amber.
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF6B4520),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFFFDCBE),
)

// AMOLED: the dark scheme on TRUE BLACK surfaces (every lit pixel costs battery on OLED, and
// pure black is its own look). Container roles step up in near-blacks so cards and the title bar
// still read as layers; the thin borders on Settings cards carry the structure.
private val AmoledColors = DarkColors.onTrueBlack()

/** A dark scheme on true black surfaces, its accents kept: Alya's own, or the wallpaper's. */
private fun androidx.compose.material3.ColorScheme.onTrueBlack() = copy(
    background = androidx.compose.ui.graphics.Color(0xFF000000),
    surface = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceDim = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF060606),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFF0C0C0D),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF131314),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF1A1A1B),
)

/**
 * App theme. Alya's explicit Google-style light/dark schemes by default; Material You dynamic
 * color (issue #15) when the user opts in via Settings -> Appearance ([DynamicColor]).
 *
 * The dynamic scheme is sanity-checked before use: on some ROMs (observed on GrapheneOS)
 * `dynamicDarkColorScheme` handed back a *light* background, which broke "Dark" for every
 * MaterialTheme surface (Settings etc.). If the scheme's background luminance contradicts
 * the requested theme, Alya falls back to its own colors - the Light/Dark switch is the
 * contract and always wins. Accent legibility comes from using the scheme's PAIRED slots
 * everywhere (primary with onPrimary, container with onContainer), which the system
 * generates at accessible contrast in both themes.
 */
@Composable
fun AlyaTheme(
    darkTheme: Boolean = isAppInDarkTheme(),
    dynamicColor: Boolean = DynamicColor.on.value,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dyn = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            val saneBackground = if (darkTheme) dyn.background.luminance() < 0.4f else dyn.background.luminance() > 0.6f
            val scheme = if (saneBackground) dyn else if (darkTheme) DarkColors else LightColors
            // AMOLED with the wallpaper's colors: its accents on the same true black surfaces.
            // The wallpaper's own dark surfaces are a tinted gray, which made the two settings
            // together look like plain Dark on every menu screen (issue 709).
            if (darkTheme && isAppInAmoled()) scheme.onTrueBlack() else scheme
        }
        // AMOLED is a flavor of DARK, so it must yield when something resolves the app to light -
        // the day/night-while-navigating override (issue #262) does exactly that, and without the
        // darkTheme guard a daylight drive got a black UI over a light map.
        isAppInAmoled() && darkTheme -> AmoledColors
        darkTheme -> DarkColors
        else -> LightColors
    }
    val family = app.alya.ui.AppFont.family.value
    val typography = androidx.compose.runtime.remember(family) { alyaTypography(family) }
    MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
}

/** True only while the wallpaper's colors are really in use: the setting is on AND the phone's
 *  scheme passed the check above. Where it fell back to Alya's own scheme, a "wallpaper colored"
 *  button would come out teal. */
@Composable
fun wallpaperColorsInUse(): Boolean =
    DynamicColor.on.value && MaterialTheme.colorScheme.primary.let { it != AlyaSky && it != AlyaSkyLight }
