package com.example

import com.example.data.local.WeatherCityDao
import com.example.data.local.WeatherCityEntity
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.formatTemperature
import com.example.data.remote.CurrentWeatherDto
import com.example.data.remote.DailyWeatherDto
import com.example.data.remote.ForecastApi
import com.example.data.remote.ForecastResponse
import com.example.data.remote.GeocodingApi
import com.example.data.remote.GeocodingCityDto
import com.example.data.remote.GeocodingResponse
import com.example.data.remote.HourlyWeatherDto
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherRepositoryTest {

  private class FakeWeatherCityDao : WeatherCityDao {
    private val store = MutableStateFlow<Map<String, WeatherCityEntity>>(emptyMap())

    override fun observeAllCities(): Flow<List<WeatherCityEntity>> =
      store.map { map -> map.values.sortedByDescending { it.lastUpdatedMillis } }

    override fun observeCityById(id: String): Flow<WeatherCityEntity?> =
      store.map { map -> map[id] }

    override suspend fun getCityById(id: String): WeatherCityEntity? = store.value[id]

    override suspend fun searchSavedCities(query: String): List<WeatherCityEntity> =
      store.value.values.filter {
        it.cityName.contains(query, ignoreCase = true) ||
          it.country.contains(query, ignoreCase = true)
      }

    override suspend fun upsertCity(city: WeatherCityEntity) {
      store.value = store.value + (city.id to city)
    }

    override suspend fun deleteCityById(id: String) {
      store.value = store.value - id
    }
  }

  @Test
  fun `search city saves weather details and retrieves from DAO`() = runTest {
    val dao = FakeWeatherCityDao()
    val fakeGeocoding =
      object : GeocodingApi {
        override suspend fun searchCities(
          name: String,
          count: Int,
          language: String,
          format: String,
        ) =
          GeocodingResponse(
            results =
              listOf(
                GeocodingCityDto(
                  id = 1L,
                  name = "Tokyo",
                  latitude = 35.68,
                  longitude = 139.76,
                  country = "Japan",
                  countryCode = "JP",
                  admin1 = "Tokyo",
                  timezone = "Asia/Tokyo",
                )
              )
          )
      }
    val fakeForecast =
      object : ForecastApi {
        override suspend fun getForecast(
          latitude: Double,
          longitude: Double,
          current: String,
          hourly: String,
          daily: String,
          timezone: String,
          forecastDays: Int,
        ) =
          ForecastResponse(
            latitude = latitude,
            longitude = longitude,
            timezone = "Asia/Tokyo",
            current =
              CurrentWeatherDto(
                time = "2026-12-03T15:00",
                temperature2m = 18.4,
                relativeHumidity2m = 52,
                apparentTemperature = 17.6,
                isDay = 1,
                weatherCode = 2,
                windSpeed10m = 11.2,
                surfacePressure = 1018.0,
                cloudCover = 35,
              ),
            hourly =
              HourlyWeatherDto(
                time = listOf("2026-12-03T15:00", "2026-12-03T16:00"),
                temperature2m = listOf(18.4, 17.9),
                weatherCode = listOf(2, 1),
                precipitationProbability = listOf(10, 5),
              ),
            daily =
              DailyWeatherDto(
                time = listOf("2026-12-03", "2026-12-04"),
                weatherCode = listOf(2, 0),
                temperature2mMax = listOf(20.0, 21.5),
                temperature2mMin = listOf(11.0, 12.2),
                uvIndexMax = listOf(4.2, 4.8),
                sunrise = listOf("2026-12-03T06:34", "2026-12-04T06:35"),
                sunset = listOf("2026-12-03T16:28", "2026-12-04T16:28"),
                precipitationProbabilityMax = listOf(15, 0),
              ),
          )
      }

    val repository = WeatherRepository(dao, fakeGeocoding, fakeForecast)
    val results = repository.searchCities("Tokyo").getOrThrow()
    assertEquals(1, results.size)

    val savedId = repository.fetchAndSaveCityWeather(results.first()).getOrThrow()
    val detail = repository.observeCityDetail(savedId).first()

    assertNotNull(detail)
    assertEquals("Tokyo", detail?.cityName)
    assertEquals(18.4, detail?.temperatureC ?: 0.0, 0.01)
    assertEquals(52, detail?.humidity)
    assertEquals(2, detail?.hourlyForecast?.size)
    assertEquals(2, detail?.dailyForecast?.size)

    repository.deleteSavedCity(savedId)
    assertNull(repository.observeCityDetail(savedId).first())
  }

  @Test
  fun `temperature formatting and weather code mapping work as expected`() {
    assertEquals("20°", formatTemperature(20.2, useFahrenheit = false))
    assertEquals("68°", formatTemperature(20.0, useFahrenheit = true))
    assertEquals("Clear Sky", WeatherCodeMapper.describe(0, isDay = true))
    assertEquals("Clear Night", WeatherCodeMapper.describe(0, isDay = false))
    assertEquals("Thunderstorm", WeatherCodeMapper.describe(95, isDay = true))
  }
}
