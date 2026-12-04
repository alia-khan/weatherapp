package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cities")
data class WeatherCityEntity(
  @PrimaryKey val id: String,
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
  val hourlyForecastJson: String,
  val dailyForecastJson: String,
  val lastUpdatedMillis: Long,
)
