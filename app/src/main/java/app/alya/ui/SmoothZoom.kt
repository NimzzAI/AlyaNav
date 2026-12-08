package app.alya.ui

import android.content.Context
import androidx.compose.runtime.mutableStateOf

/** Settings > Map "Smooth zoom" (pref `smooth_zoom`, on). On, the map's zoom gestures and its fling
 *  are Alya's own ([app.alya.ui.map.MapZoomGestures]). Off, they are MapLibre's, with the pinch
 *  speeds in `res/values/map_gestures.xml`. Takes effect at once. */
object SmoothZoom {
    val on = mutableStateOf(true)

    fun init(context: Context) {
        on.value = prefs(context).getBoolean(KEY, true)
    }

    fun set(context: Context, value: Boolean) {
        on.value = value
        prefs(context).edit().putBoolean(KEY, value).apply()
    }

    private fun prefs(c: Context) = c.getSharedPreferences("alya_settings", Context.MODE_PRIVATE)
    private const val KEY = "smooth_zoom"
}
