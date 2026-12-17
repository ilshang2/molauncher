// molauncher contributors: added or modified for the reading dashboard, 2026-12-03. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WeatherCity(val name: String, val latitude: Double, val longitude: Double, val zone: String, val region: String = "") {
    val key: String get() = "$latitude,$longitude,$zone"
    fun today(now: Long): LocalDate = Instant.ofEpochMilli(now).atZone(ZoneId.of(zone)).toLocalDate()
    companion object {
        val TAIPEI = WeatherCity("台北市", 25.05306, 121.52639, "Asia/Taipei", "台灣")
        val QUICK = listOf(TAIPEI,
            WeatherCity("台中市", 24.1469, 120.6839, "Asia/Taipei", "台灣"),
            WeatherCity("高雄市", 22.61626, 120.31333, "Asia/Taipei", "台灣"))
    }
}

data class WeatherForecast(
    val cityKey: String,
    val date: LocalDate,
    val temp: Double,
    val low: Double,
    val high: Double,
    val code: Int,
    val fetchedAt: Long,
    val source: String = SOURCE_OPEN_METEO,
    val observedAt: Long? = null
) {
    companion object {
        const val SOURCE_OPEN_METEO = "Open-Meteo"
        const val SOURCE_WTTR = "wttr.in"

        fun normalizeSource(raw: String?): String = when (raw) {
            SOURCE_WTTR -> SOURCE_WTTR
            else -> SOURCE_OPEN_METEO
        }
    }
}

enum class WeatherKind(val label: String) {
    SUN("晴"), PARTLY_CLOUDY("晴時多雲"), CLOUD("陰"), FOG("霧"), DRIZZLE("毛毛雨"),
    RAIN("雨"), FREEZING_RAIN("凍雨"), SLEET("雨夾雪"), SNOW("雪"), THUNDER("雷雨"), UNKNOWN("未知")
}

object WeatherRules {
    const val CACHE_MS = 30 * 60 * 1000L
    const val OBSERVATION_STALE_MS = 2 * 60 * 60 * 1000L
    const val AUTO_COOLDOWN_MS = 15 * 60 * 1000L
    const val FORCE_COOLDOWN_MS = 10_000L

    fun kind(code: Int): WeatherKind = when (code) {
        0, 1 -> WeatherKind.SUN
        2 -> WeatherKind.PARTLY_CLOUDY
        3 -> WeatherKind.CLOUD
        45, 48 -> WeatherKind.FOG
        51, 53, 55 -> WeatherKind.DRIZZLE
        56, 57, 66, 67 -> WeatherKind.FREEZING_RAIN
        68, 69 -> WeatherKind.SLEET
        61, 63, 65, 80, 81, 82 -> WeatherKind.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherKind.SNOW
        95, 96, 97, 99 -> WeatherKind.THUNDER
        else -> WeatherKind.UNKNOWN
    }

    /** Maps WorldWeatherOnline (wttr.in) weatherCode values into WMO-compatible codes used by [kind]. */
    fun wmoFromWttrCode(wwoCode: Int): Int = when (wwoCode) {
        113 -> 0
        116 -> 2
        119, 122 -> 3
        143, 248, 260 -> 45
        176, 263, 266 -> 51
        185, 281, 284, 311, 314, 350, 374, 377 -> 66
        182, 317, 320, 362, 365 -> 68
        293, 296, 299, 302, 305, 308, 353, 356, 359 -> 61
        179, 227, 230, 323, 326, 329, 332, 335, 338, 368, 371 -> 73
        200, 386, 389, 392, 395 -> 95
        else -> -1
    }

    fun usable(data: WeatherForecast?, city: WeatherCity, now: Long): Boolean = data != null &&
        data.cityKey == city.key && data.date == city.today(now) &&
        data.temp.isFinite() && data.low.isFinite() && data.high.isFinite() && data.low <= data.high

    fun isObservationStale(data: WeatherForecast?, city: WeatherCity, now: Long): Boolean {
        if (data == null) return false
        val obs = data.observedAt ?: return (now - data.fetchedAt !in -15 * 60 * 1000L until CACHE_MS)
        val obsDate = Instant.ofEpochMilli(obs).atZone(ZoneId.of(city.zone)).toLocalDate()
        return obsDate != data.date || (now - obs) !in -15 * 60 * 1000L until OBSERVATION_STALE_MS
    }

    fun shouldFetch(data: WeatherForecast?, city: WeatherCity, now: Long, lastAttempt: Long, force: Boolean): Boolean {
        val sinceAttempt = now - lastAttempt
        val cooldown = if (force) FORCE_COOLDOWN_MS else AUTO_COOLDOWN_MS
        if (lastAttempt != 0L && sinceAttempt in 0 until cooldown) {
            val crossedMidnight = !force && city.today(lastAttempt) != city.today(now)
            if (!crossedMidnight) return false
        }
        return force || !usable(data, city, now) || now - data!!.fetchedAt !in 0 until CACHE_MS
    }
}

class WeatherRepository(
    context: Context,
    private val httpGet: suspend (String) -> String = { url -> NetworkUtil.httpGetBounded(url) },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    fun city(): WeatherCity = runCatching { decodeCity(MiniJson.parseObject(prefs.getString("city", "")!!)) }
        .getOrDefault(WeatherCity.TAIPEI)

    fun saveCity(city: WeatherCity) {
        prefs.edit().putString("city", encodeCity(city).toString()).apply()
    }

    fun cached(city: WeatherCity): WeatherForecast? {
        val raw = prefs.getString("forecast:${city.key}", null) ?: return null
        return try {
            val j = MiniJson.parseObject(raw)
            val obs = j.fields["observedAt"]?.let { (it as? JsonNum)?.value?.toLong() }
            WeatherForecast(
                cityKey = city.key,
                date = LocalDate.parse(j.str("date") ?: return null),
                temp = j.num("temp") ?: return null,
                low = j.num("low") ?: return null,
                high = j.num("high") ?: return null,
                code = j.intVal("code") ?: return null,
                fetchedAt = j.num("fetchedAt")?.toLong() ?: return null,
                source = WeatherForecast.normalizeSource(j.str("source")),
                observedAt = obs
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun forecast(city: WeatherCity, persist: Boolean = true): WeatherForecast {
        currentCoroutineContext().ensureActive()
        val data = try {
            fetchOpenMeteo(city)
        } catch (primaryErr: Exception) {
            if (primaryErr is CancellationException) throw primaryErr
            currentCoroutineContext().ensureActive()
            try {
                fetchWttrIn(city)
            } catch (fallbackErr: Exception) {
                if (fallbackErr is CancellationException) throw fallbackErr
                primaryErr.addSuppressed(fallbackErr)
                throw primaryErr
            }
        }
        currentCoroutineContext().ensureActive()
        if (persist) saveForecast(city, data)
        return data
    }

    fun saveForecast(city: WeatherCity, data: WeatherForecast) {
        val encoded = JSONObject()
            .put("date", data.date.toString())
            .put("temp", data.temp)
            .put("low", data.low)
            .put("high", data.high)
            .put("code", data.code)
            .put("fetchedAt", data.fetchedAt)
            .put("source", data.source)
            .apply {
                if (data.observedAt != null) put("observedAt", data.observedAt)
            }
        prefs.edit().putString("forecast:${city.key}", encoded.toString()).apply()
    }

    private suspend fun fetchOpenMeteo(city: WeatherCity): WeatherForecast {
        val raw = httpGet(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,weather_code&daily=temperature_2m_min,temperature_2m_max&temperature_unit=celsius&timezone=${encode(city.zone)}&forecast_days=2"
        )
        return parseOpenMeteoForecast(raw, city, clock())
    }

    private suspend fun fetchWttrIn(city: WeatherCity): WeatherForecast {
        val raw = httpGet("https://wttr.in/${city.latitude},${city.longitude}?format=j1")
        return parseWttrForecast(raw, city, clock())
    }

    suspend fun search(query: String): List<WeatherCity> {
        val raw = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=${encode(query.trim())}&count=8&language=zh&format=json")
        val json = MiniJson.parseObject(raw)
        val rows = json.arr("results") ?: return emptyList()
        return rows.items.mapNotNull { item ->
            try {
                val j = item as? JsonObj ?: return@mapNotNull null
                decodeCity(j).copy(
                    region = listOfNotNull(j.str("admin1"), j.str("country"))
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" · ")
                )
            } catch (_: Exception) {
                null
            }
        }.distinctBy { it.key }
    }

    private fun decodeCity(j: JsonObj): WeatherCity {
        val name = j.str("name") ?: throw IllegalArgumentException("Missing city name")
        val lat = j.num("latitude") ?: throw IllegalArgumentException("Missing latitude")
        val lon = j.num("longitude") ?: throw IllegalArgumentException("Missing longitude")
        val tz = j.str("timezone") ?: throw IllegalArgumentException("Missing timezone")
        val region = j.str("region").orEmpty()
        require(name.isNotBlank() && lat in -90.0..90.0 && lon in -180.0..180.0)
        ZoneId.of(tz)
        return WeatherCity(name, lat, lon, tz, region)
    }

    private fun encodeCity(city: WeatherCity) = JSONObject()
        .put("name", city.name)
        .put("latitude", city.latitude)
        .put("longitude", city.longitude)
        .put("timezone", city.zone)
        .put("region", city.region)

    private fun encode(value: String) = URLEncoder.encode(value, "UTF-8")

    companion object {
        private val WTTR_OBS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd h:mm a", Locale.ENGLISH)

        fun parseOpenMeteoForecast(raw: String, city: WeatherCity, now: Long): WeatherForecast {
            val json = MiniJson.parseObject(raw)
            val current = json.obj("current") ?: throw IOException("Missing Open-Meteo current object")
            val temp = current.num("temperature_2m") ?: throw IOException("Missing temperature_2m")
            val code = current.intVal("weather_code") ?: throw IOException("Missing weather_code")
            val obsAt = current.str("time")?.let { parseIsoLocalTime(it, city.zone) }

            val daily = json.obj("daily") ?: throw IOException("Missing Open-Meteo daily object")
            val dates = daily.arr("time")?.items ?: throw IOException("Missing daily time array")
            val mins = daily.arr("temperature_2m_min")?.items ?: throw IOException("Missing temperature_2m_min")
            val maxs = daily.arr("temperature_2m_max")?.items ?: throw IOException("Missing temperature_2m_max")
            val today = city.today(now)
            val index = dates.indexOfFirst { (it as? JsonStr)?.value == today.toString() }
            if (index < 0 || index >= mins.size || index >= maxs.size) {
                throw IOException("Missing forecast for selected city's current day")
            }
            val low = (mins[index] as? JsonNum)?.value ?: throw IOException("Invalid low temperature")
            val high = (maxs[index] as? JsonNum)?.value ?: throw IOException("Invalid high temperature")
            val data = WeatherForecast(city.key, today, temp, low, high, code, now, WeatherForecast.SOURCE_OPEN_METEO, obsAt)
            if (!WeatherRules.usable(data, city, now)) throw IOException("Invalid weather data")
            return data
        }

        fun parseWttrForecast(raw: String, city: WeatherCity, now: Long): WeatherForecast {
            val json = MiniJson.parseObject(raw)
            val currentArr = json.arr("current_condition")?.items ?: throw IOException("Missing wttr.in current_condition")
            val current = currentArr.firstOrNull() as? JsonObj ?: throw IOException("Empty wttr.in current_condition")
            val temp = current.num("temp_C") ?: throw IOException("Missing wttr.in temp_C")
            val wwoCode = current.intVal("weatherCode") ?: throw IOException("Missing wttr.in weatherCode")
            val code = WeatherRules.wmoFromWttrCode(wwoCode)
            val obsAt = current.str("localObsDateTime")?.let { parseWttrObsTime(it, city.zone) }

            val today = city.today(now)
            val days = json.arr("weather")?.items ?: throw IOException("Missing wttr.in daily forecast")
            val dayObj = days.asSequence()
                .mapNotNull { it as? JsonObj }
                .firstOrNull { row ->
                    runCatching { row.str("date") == today.toString() }.getOrDefault(false)
                } ?: throw IOException("Missing wttr.in forecast for $today")

            val low = dayObj.num("mintempC") ?: throw IOException("Missing wttr.in mintempC")
            val high = dayObj.num("maxtempC") ?: throw IOException("Missing wttr.in maxtempC")
            val data = WeatherForecast(city.key, today, temp, low, high, code, now, WeatherForecast.SOURCE_WTTR, obsAt)
            if (!WeatherRules.usable(data, city, now)) throw IOException("Invalid wttr.in weather data")
            return data
        }

        private fun parseIsoLocalTime(text: String, zoneId: String): Long? = try {
            LocalDateTime.parse(text).atZone(ZoneId.of(zoneId)).toInstant().toEpochMilli()
        } catch (_: DateTimeException) {
            null
        }

        private fun parseWttrObsTime(text: String, zoneId: String): Long? = try {
            LocalDateTime.parse(text.trim(), WTTR_OBS_FMT).atZone(ZoneId.of(zoneId)).toInstant().toEpochMilli()
        } catch (_: DateTimeException) {
            null
        }
    }
}

/**
 * Activity-scoped weather request coordinator shared across all themes.
 * Keeps in-flight requests detached from Compose minute ticks and theme remounts.
 */
class WeatherCoordinator(
    private val repository: WeatherRepository,
    private val scope: CoroutineScope,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    var city by mutableStateOf(repository.city())
        private set
    var forecast by mutableStateOf<WeatherForecast?>(repository.cached(city))
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var throttledNotice by mutableStateOf(false)
        private set

    private val attemptsByCityDate = mutableMapOf<Pair<String, LocalDate>, Long>()
    private var inFlightJob: Job? = null
    private var generation = 0L

    fun selectCity(newCity: WeatherCity) {
        if (newCity.key == city.key && newCity.name == city.name) return
        repository.saveCity(newCity)
        inFlightJob?.cancel()
        inFlightJob = null
        generation++
        city = newCity
        forecast = repository.cached(newCity)
        loading = false
        failed = false
        throttledNotice = false
        refreshIfNeeded(force = false)
    }

    fun refreshIfNeeded(force: Boolean) {
        val targetCity = city
        val now = clock()
        val today = targetCity.today(now)
        val key = targetCity.key to today
        val cached = forecast?.takeIf { it.cityKey == targetCity.key } ?: repository.cached(targetCity)
        if (cached != null && forecast?.cityKey != targetCity.key) {
            forecast = cached
        }

        if (inFlightJob?.isActive == true) return
        val lastAttempt = attemptsByCityDate[key] ?: 0L
        if (!force && (lastAttempt == 0L || now - lastAttempt >= WeatherRules.FORCE_COOLDOWN_MS)) {
            throttledNotice = false
        }
        if (!WeatherRules.shouldFetch(cached, targetCity, now, lastAttempt, force)) {
            if (force) throttledNotice = true
            return
        }

        throttledNotice = false
        attemptsByCityDate.keys.removeAll { it.first == targetCity.key && it.second != today }
        attemptsByCityDate[key] = now
        val reqGen = ++generation
        loading = true
        failed = false
        inFlightJob = scope.launch {
            try {
                val result = repository.forecast(targetCity, persist = false)
                if (reqGen == generation && targetCity.key == city.key) {
                    repository.saveForecast(targetCity, result)
                    forecast = result
                    failed = false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (reqGen == generation && targetCity.key == city.key) {
                    failed = true
                }
            } finally {
                if (reqGen == generation) {
                    loading = false
                }
            }
        }
    }
}
