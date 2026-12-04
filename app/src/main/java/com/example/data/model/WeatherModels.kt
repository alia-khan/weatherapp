package com.example.data.model

import com.squareup.moshi.JsonClass

enum class WeatherConditionType {
  CLEAR,
  PARTLY_CLOUDY,
  CLOUDY,
  FOG,
  DRIZZLE,
  RAIN,
  SNOW,
  THUNDERSTORM,
}

@JsonClass(generateAdapter = true)
data class HourlyForecastItem(
  val timeIso: String,
  val hourLabel: String,
  val temperatureC: Double,
  val weatherCode: Int,
  val precipitationProbability: Int,
)

@JsonClass(generateAdapter = true)
data class DailyForecastItem(
  val dateIso: String,
  val dayLabel: String,
  val weatherCode: Int,
  val tempMinC: Double,
  val tempMaxC: Double,
  val precipitationProbabilityMax: Int,
)

data class CitySearchResult(
  val id: String,
  val name: String,
  val region: String,
  val country: String,
  val countryCode: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
) {
  val subtitle: String
    get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class CityWeatherDetail(
  val id: String,
  val cityName: String,
  val region: String,
  val country: String,
  val countryCode: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: String,
  val temperatureC: Double,
  val apparentTempC: Double,
  val tempMinC: Double,
  val tempMaxC: Double,
  val humidity: Int,
  val windSpeedKmh: Double,
  val pressureHpa: Double,
  val cloudCover: Int,
  val uvIndexMax: Double,
  val weatherCode: Int,
  val isDay: Boolean,
  val sunrise: String,
  val sunset: String,
  val hourlyForecast: List<HourlyForecastItem>,
  val dailyForecast: List<DailyForecastItem>,
  val lastUpdatedMillis: Long,
) {
  val subtitle: String
    get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

object WeatherCodeMapper {
  fun describe(code: Int, isDay: Boolean = true): String =
    when (code) {
      0 -> if (isDay) "Clear Sky" else "Clear Night"
      1 -> "Mainly Clear"
      2 -> "Partly Cloudy"
      3 -> "Overcast"
      45, 48 -> "Foggy"
      51, 53, 55 -> "Light Drizzle"
      56, 57 -> "Freezing Drizzle"
      61 -> "Light Rain"
      63 -> "Moderate Rain"
      65 -> "Heavy Rain"
      66, 67 -> "Freezing Rain"
      71 -> "Light Snow"
      73 -> "Moderate Snow"
      75 -> "Heavy Snow"
      77 -> "Snow Grains"
      80, 81, 82 -> "Rain Showers"
      85, 86 -> "Snow Showers"
      95 -> "Thunderstorm"
      96, 99 -> "Severe Storm"
      else -> "Clear"
    }

  fun conditionType(code: Int): WeatherConditionType =
    when (code) {
      0, 1 -> WeatherConditionType.CLEAR
      2 -> WeatherConditionType.PARTLY_CLOUDY
      3 -> WeatherConditionType.CLOUDY
      45, 48 -> WeatherConditionType.FOG
      51, 53, 55, 56, 57 -> WeatherConditionType.DRIZZLE
      61, 63, 65, 66, 67, 80, 81, 82 -> WeatherConditionType.RAIN
      71, 73, 75, 77, 85, 86 -> WeatherConditionType.SNOW
      95, 96, 99 -> WeatherConditionType.THUNDERSTORM
      else -> WeatherConditionType.PARTLY_CLOUDY
    }

  fun uvCategory(uvIndex: Double): String =
    when {
      uvIndex < 3.0 -> "Low"
      uvIndex < 6.0 -> "Moderate"
      uvIndex < 8.0 -> "High"
      uvIndex < 11.0 -> "Very High"
      else -> "Extreme"
    }
}

fun formatTemperature(tempCelsius: Double, useFahrenheit: Boolean): String {
  val value = if (useFahrenheit) (tempCelsius * 9.0 / 5.0) + 32.0 else tempCelsius
  return "${kotlin.math.round(value).toInt()}°"
}

fun convertTemperature(tempCelsius: Double, useFahrenheit: Boolean): Double =
  if (useFahrenheit) (tempCelsius * 9.0 / 5.0) + 32.0 else tempCelsius
