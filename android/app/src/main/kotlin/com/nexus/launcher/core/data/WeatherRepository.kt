package com.nexus.launcher.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class ForecastDay(
    val dateIso: String,
    val minTempC: Float,
    val maxTempC: Float,
    val conditionLabel: String
)

data class WeatherSnapshot(
    val locationLabel: String,
    val temperatureC: Float,
    val apparentTempC: Float,
    val humidityPercent: Int,
    val windKmh: Float,
    val conditionLabel: String,
    val forecast: List<ForecastDay>,
    val updatedAtMillis: Long
)

sealed interface WeatherUiState {
    data object Unconfigured : WeatherUiState
    data object Loading : WeatherUiState
    data class Ready(val snapshot: WeatherSnapshot) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

/**
 * Real weather provider backed by Open-Meteo (no API key required).
 * Never fabricates weather data: returns Unconfigured until the user provides coordinates,
 * and Error when offline or unreachable.
 */
class WeatherRepository {
    private var lastCacheKey: String? = null
    private var lastSnapshot: WeatherSnapshot? = null
    private val minRefreshIntervalMs = 20 * 60 * 1000L // Respect battery & network limits.

    suspend fun fetchWeather(config: WeatherLocationConfig, force: Boolean = false): WeatherUiState {
        if (!config.isConfigured || config.latitude == null || config.longitude == null) {
            return WeatherUiState.Unconfigured
        }
        val cacheKey = "${config.label}:${config.latitude}:${config.longitude}"
        val cached = lastSnapshot
        val now = System.currentTimeMillis()
        if (!force && cacheKey == lastCacheKey && cached != null && (now - cached.updatedAtMillis) < minRefreshIntervalMs) {
            return WeatherUiState.Ready(cached)
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val latStr = String.format(Locale.US, "%.4f", config.latitude)
                val lonStr = String.format(Locale.US, "%.4f", config.longitude)
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast" +
                        "?latitude=$latStr&longitude=$lonStr" +
                        "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                        "&forecast_days=4&timezone=auto"
                )
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        error("Weather provider returned HTTP ${conn.responseCode}.")
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val current = json.getJSONObject("current")
                    val daily = json.getJSONObject("daily")

                    val dates = daily.getJSONArray("time")
                    val maxTemps = daily.getJSONArray("temperature_2m_max")
                    val minTemps = daily.getJSONArray("temperature_2m_min")
                    val codes = daily.getJSONArray("weather_code")

                    val forecast = List(minOf(3, dates.length())) { idx ->
                        ForecastDay(
                            dateIso = dates.optString(idx),
                            minTempC = minTemps.optDouble(idx, 0.0).toFloat(),
                            maxTempC = maxTemps.optDouble(idx, 0.0).toFloat(),
                            conditionLabel = mapWmoCode(codes.optInt(idx, -1))
                        )
                    }

                    val snapshot = WeatherSnapshot(
                        locationLabel = config.label,
                        temperatureC = current.optDouble("temperature_2m", 0.0).toFloat(),
                        apparentTempC = current.optDouble("apparent_temperature", 0.0).toFloat(),
                        humidityPercent = current.optInt("relative_humidity_2m", 0),
                        windKmh = current.optDouble("wind_speed_10m", 0.0).toFloat(),
                        conditionLabel = mapWmoCode(current.optInt("weather_code", -1)),
                        forecast = forecast,
                        updatedAtMillis = now
                    )
                    lastCacheKey = cacheKey
                    lastSnapshot = snapshot
                    WeatherUiState.Ready(snapshot)
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { err ->
                WeatherUiState.Error(err.message ?: "Weather data unavailable.")
            }
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Unknown"
    }
}
