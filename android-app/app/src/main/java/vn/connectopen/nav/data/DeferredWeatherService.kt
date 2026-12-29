package vn.connectopen.nav.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Ultra-light, boot-deferred weather & 2-level locality fetcher for the Car Launcher Home screen:
 * - Zero work at launch (caller waits until Home is stable)
 * - Only fires when network is genuinely VALIDATED (Wi-Fi/4G connected)
 * - Caches last result 30 minutes to minimize network/battery use on car head unit
 * - Never outputs street/house/lot names (strictly Province or Ward/City + Province)
 */
object DeferredWeatherService {

    private const val PREF_NAME = "nav_home_weather_cache"
    private const val KEY_TEMP = "temp_c"
    private const val KEY_LABEL = "label_vi"
    private const val KEY_EFFECT = "effect"
    private const val KEY_LOC = "locality"
    private const val KEY_TS = "fetched_ms"

    fun readCached(context: Context, maxAgeMs: Long = HomeLauncherPolicy.WEATHER_CACHE_TTL_MS): HomeWeatherSnapshot? {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val ts = prefs.getLong(KEY_TS, 0L)
        if (ts <= 0L) return null
        if (maxAgeMs > 0 && System.currentTimeMillis() - ts > maxAgeMs) return null
        val effectName = prefs.getString(KEY_EFFECT, WeatherEffect.SUNNY.name) ?: WeatherEffect.SUNNY.name
        val effect = enumValues<WeatherEffect>().firstOrNull { it.name == effectName } ?: WeatherEffect.SUNNY
        val loc = prefs.getString(KEY_LOC, "").orEmpty()
        val label = prefs.getString(KEY_LABEL, "").orEmpty()
        if (label.isBlank()) return null
        return HomeWeatherSnapshot(
            tempC = prefs.getInt(KEY_TEMP, 28),
            labelVi = label,
            effect = effect,
            localityLabel = loc,
            fetchedAtMs = ts
        )
    }

    fun isNetworkValidated(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun fetchIfConnected(
        context: Context,
        twoLevelLocality: Boolean,
        forceRefresh: Boolean = false
    ): HomeWeatherSnapshot? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            readCached(context)?.let { return@withContext it }
        }
        if (!isNetworkValidated(context)) return@withContext null

        val loc = findBestLastKnownLocation(context)
        val lat = loc?.latitude ?: 10.7769  // Fallback center TP.HCM if head unit lacks GPS fix yet
        val lon = loc?.longitude ?: 106.7009

        val weather = fetchOpenMeteoCurrent(lat, lon) ?: return@withContext null
        val localityText = if (loc != null) {
            resolveTwoLevelLocality(context, lat, lon, twoLevelLocality)
                .ifBlank { if (twoLevelLocality) "TP. Hồ Chí Minh" else "Thành phố Hồ Chí Minh" }
        } else {
            if (twoLevelLocality) "TP. Hồ Chí Minh" else "Thành phố Hồ Chí Minh"
        }

        val snap = HomeWeatherSnapshot(
            tempC = weather.first,
            labelVi = weather.second.second,
            effect = weather.second.first,
            localityLabel = localityText,
            fetchedAtMs = System.currentTimeMillis()
        )
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_TEMP, snap.tempC)
            .putString(KEY_LABEL, snap.labelVi)
            .putString(KEY_EFFECT, snap.effect.name)
            .putString(KEY_LOC, snap.localityLabel)
            .putLong(KEY_TS, snap.fetchedAtMs)
            .apply()
        snap
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var best: Location? = null
        for (p in providers) {
            val candidate = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    private fun fetchOpenMeteoCurrent(lat: Double, lon: Double): Pair<Int, Pair<WeatherEffect, String>>? {
        val urlStr = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
            }
            if (conn.responseCode !in 200..299) return null
            val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val current = JSONObject(raw).optJSONObject("current") ?: return null
            val temp = Math.round(current.optDouble("temperature_2m", 28.0)).toInt()
            val code = current.optInt("weather_code", 1)
            temp to HomeLauncherPolicy.weatherEffectFromWmoCode(code)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveTwoLevelLocality(
        context: Context,
        lat: Double,
        lon: Double,
        twoLevel: Boolean
    ): String {
        if (Geocoder.isPresent()) {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    runCatching {
                        geocoder.getFromLocation(lat, lon, 2) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(emptyList())
                    }
                }
            } else {
                runCatching { geocoder.getFromLocation(lat, lon, 2).orEmpty() }.getOrDefault(emptyList())
            }
            val first = addresses.firstOrNull()
            if (first != null) {
                val formatted = HomeLauncherPolicy.formatTwoLevelLocality(
                    subLocality = first.subLocality,
                    districtOrCity = first.subAdminArea ?: first.locality,
                    province = first.adminArea,
                    twoLevel = twoLevel
                )
                if (formatted.isNotBlank()) return formatted
            }
        }
        return ""
    }
}
