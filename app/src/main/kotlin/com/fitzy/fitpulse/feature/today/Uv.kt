package com.fitzy.fitpulse.feature.today

import com.fitzy.fitpulse.domain.Place
import com.fitzy.fitpulse.domain.parsePlace
import com.fitzy.fitpulse.domain.parseUvMax
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** UV forecast. Only the city name and its coordinates are ever sent. Behind an interface for tests. */
interface UvSource {
    suspend fun place(city: String): Place?
    suspend fun maxToday(latitude: Double, longitude: Double): Double?
}

/** Open-Meteo, free for non-commercial use, data under CC BY 4.0. */
object OpenMeteo : UvSource {
    override suspend fun place(city: String) =
        get("https://geocoding-api.open-meteo.com/v1/search?count=1&name=" + URLEncoder.encode(city, "UTF-8"))
            ?.let(::parsePlace)

    override suspend fun maxToday(latitude: Double, longitude: Double) =
        get(
            "https://api.open-meteo.com/v1/forecast?daily=uv_index_max&timezone=auto&forecast_days=1" +
                "&latitude=$latitude&longitude=$longitude",
        )?.let(::parseUvMax)

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.setRequestProperty("User-Agent", "FitPulse")
                if (connection.responseCode == 200) connection.inputStream.use { it.readBytes().decodeToString() } else null
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
