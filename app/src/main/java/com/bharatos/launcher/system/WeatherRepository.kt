package com.bharatos.launcher.system

import com.bharatos.launcher.data.IndianCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

enum class WeatherCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    CLOUDY,
    RAIN,
    STORM,
    FOG
}

data class WeatherSnapshot(
    val city: IndianCity,
    val tempC: Int,
    val windKmh: Int,
    val condition: WeatherCondition,
    val labelEn: String,
    val labelBn: String,
    val isLive: Boolean
)

object WeatherRepository {

    fun fallbackFor(city: IndianCity): WeatherSnapshot {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isNight = hour < 6 || hour >= 18
        val baseTemp = when (city) {
            IndianCity.KOLKATA -> 24
            IndianCity.DELHI -> 17
            IndianCity.MUMBAI -> 28
            IndianCity.BENGALURU -> 22
            IndianCity.CHENNAI -> 29
            IndianCity.HYDERABAD -> 25
            IndianCity.JAIPUR -> 19
            IndianCity.GUWAHATI -> 21
        }
        return WeatherSnapshot(
            city = city,
            tempC = baseTemp,
            windKmh = 9,
            condition = if (isNight) WeatherCondition.CLEAR_NIGHT else WeatherCondition.CLEAR_DAY,
            labelEn = if (isNight) "Clear Night" else "Clear Skies",
            labelBn = if (isNight) "পরিষ্কার রাত" else "পরিষ্কার আকাশ",
            isLive = false
        )
    }

    suspend fun fetchLiveWeather(city: IndianCity): WeatherSnapshot = withContext(Dispatchers.IO) {
        try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}&current=temperature_2m,weather_code,is_day,wind_speed_10m"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return@withContext fallbackFor(city)
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val current = JSONObject(body).getJSONObject("current")
            val temp = current.optDouble("temperature_2m", 24.0).toInt()
            val wind = current.optDouble("wind_speed_10m", 8.0).toInt()
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1

            val (cond, en, bn) = mapWmoCode(code, isDay)
            WeatherSnapshot(
                city = city,
                tempC = temp,
                windKmh = wind,
                condition = cond,
                labelEn = en,
                labelBn = bn,
                isLive = true
            )
        } catch (_: Throwable) {
            fallbackFor(city)
        }
    }

    private fun mapWmoCode(code: Int, isDay: Boolean): Triple<WeatherCondition, String, String> {
        return when (code) {
            0, 1 -> if (isDay) Triple(WeatherCondition.CLEAR_DAY, "Sunny & Clear", "রৌদ্রোজ্জ্বল")
            else Triple(WeatherCondition.CLEAR_NIGHT, "Starry Night", "তারাময় রাত")
            2, 3 -> Triple(WeatherCondition.CLOUDY, "Partly Cloudy", "আংশিক মেঘলা")
            45, 48 -> Triple(WeatherCondition.FOG, "Hazy Mist", "কুয়াশাচ্ছন্ন")
            in 51..67, in 80..82 -> Triple(WeatherCondition.RAIN, "Rain Showers", "বৃষ্টিপাত")
            in 95..99 -> Triple(WeatherCondition.STORM, "Thunderstorm", "বজ্রসহ বৃষ্টি")
            else -> if (isDay) Triple(WeatherCondition.CLEAR_DAY, "Clear Skies", "পরিষ্কার আকাশ")
            else Triple(WeatherCondition.CLEAR_NIGHT, "Clear Night", "পরিষ্কার রাত")
        }
    }
}
