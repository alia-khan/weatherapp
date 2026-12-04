package com.example.data.repository

import com.example.data.local.WeatherCityDao
import com.example.data.local.WeatherCityEntity
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeatherDetail
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyForecastItem
import com.example.data.remote.ForecastApi
import com.example.data.remote.ForecastResponse
import com.example.data.remote.GeocodingApi
import com.example.data.remote.OpenMeteoClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WeatherRepository(
  private val dao: WeatherCityDao,
  private val geocodingApi: GeocodingApi = OpenMeteoClient.geocodingApi,
  private val forecastApi: ForecastApi = OpenMeteoClient.forecastApi,
  private val moshi: Moshi = OpenMeteoClient.moshi,
) {
  private val hourlyListType =
    Types.newParameterizedType(List::class.java, HourlyForecastItem::class.java)
  private val dailyListType =
    Types.newParameterizedType(List::class.java, DailyForecastItem::class.java)

  private val hourlyAdapter = moshi.adapter<List<HourlyForecastItem>>(hourlyListType)
  private val dailyAdapter = moshi.adapter<List<DailyForecastItem>>(dailyListType)

  val savedCities: Flow<List<CityWeatherDetail>> =
    dao.observeAllCities().map { entities -> entities.map { it.toDomain() } }

  fun observeCityDetail(cityId: String): Flow<CityWeatherDetail?> =
    dao.observeCityById(cityId).map { it?.toDomain() }

  suspend fun searchCities(query: String): Result<List<CitySearchResult>> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.length < 2) {
        return@withContext Result.success(emptyList())
      }
      try {
        val response = geocodingApi.searchCities(name = trimmed)
        val remoteResults =
          response.results.orEmpty().map { dto ->
            CitySearchResult(
              id = buildCityId(dto.latitude, dto.longitude),
              name = dto.name,
              region = dto.admin1.orEmpty(),
              country = dto.country.orEmpty(),
              countryCode = dto.countryCode.orEmpty(),
              latitude = dto.latitude,
              longitude = dto.longitude,
              timezone = dto.timezone ?: "auto",
            )
          }
        Result.success(remoteResults)
      } catch (e: Exception) {
        val cachedMatches = dao.searchSavedCities(trimmed)
        if (cachedMatches.isNotEmpty()) {
          Result.success(
            cachedMatches.map { entity ->
              CitySearchResult(
                id = entity.id,
                name = entity.cityName,
                region = entity.region,
                country = entity.country,
                countryCode = entity.countryCode,
                latitude = entity.latitude,
                longitude = entity.longitude,
                timezone = entity.timezone,
              )
            }
          )
        } else {
          Result.failure(e)
        }
      }
    }

  suspend fun fetchAndSaveCityWeather(city: CitySearchResult): Result<String> =
    withContext(Dispatchers.IO) {
      try {
        val forecast = forecastApi.getForecast(latitude = city.latitude, longitude = city.longitude)
        val entity = mapForecastToEntity(city, forecast)
        dao.upsertCity(entity)
        Result.success(entity.id)
      } catch (e: Exception) {
        val existing = dao.getCityById(city.id)
        if (existing != null) {
          Result.success(existing.id)
        } else {
          Result.failure(e)
        }
      }
    }

  suspend fun refreshCityWeather(cityId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val existing = dao.getCityById(cityId)
        ?: return@withContext Result.failure(IllegalStateException("City not found in SQLite"))
      try {
        val forecast =
          forecastApi.getForecast(latitude = existing.latitude, longitude = existing.longitude)
        val city =
          CitySearchResult(
            id = existing.id,
            name = existing.cityName,
            region = existing.region,
            country = existing.country,
            countryCode = existing.countryCode,
            latitude = existing.latitude,
            longitude = existing.longitude,
            timezone = existing.timezone,
          )
        dao.upsertCity(mapForecastToEntity(city, forecast))
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteSavedCity(cityId: String) = withContext(Dispatchers.IO) {
    dao.deleteCityById(cityId)
  }

  private fun mapForecastToEntity(
    city: CitySearchResult,
    forecast: ForecastResponse,
  ): WeatherCityEntity {
    val current = forecast.current
    val daily = forecast.daily
    val hourly = forecast.hourly

    val dailyItems = buildList {
      val dates = daily?.time.orEmpty()
      for (i in dates.indices) {
        val dateIso = dates[i]
        add(
          DailyForecastItem(
            dateIso = dateIso,
            dayLabel = formatDayLabel(dateIso, i),
            weatherCode = daily?.weatherCode?.getOrNull(i) ?: 0,
            tempMinC = daily?.temperature2mMin?.getOrNull(i) ?: 0.0,
            tempMaxC = daily?.temperature2mMax?.getOrNull(i) ?: 0.0,
            precipitationProbabilityMax =
              daily?.precipitationProbabilityMax?.getOrNull(i) ?: 0,
          )
        )
      }
    }

    val currentTimePrefix = current?.time?.take(13).orEmpty()
    val allHourlyTimes = hourly?.time.orEmpty()
    val startIndex =
      if (currentTimePrefix.isNotEmpty()) {
        allHourlyTimes.indexOfFirst { it >= currentTimePrefix }.coerceAtLeast(0)
      } else {
        0
      }

    val hourlyItems = buildList {
      val endIndex = (startIndex + 24).coerceAtMost(allHourlyTimes.size)
      for (i in startIndex until endIndex) {
        val timeIso = allHourlyTimes[i]
        add(
          HourlyForecastItem(
            timeIso = timeIso,
            hourLabel = if (i == startIndex) "Now" else formatHourLabel(timeIso),
            temperatureC = hourly?.temperature2m?.getOrNull(i) ?: 0.0,
            weatherCode = hourly?.weatherCode?.getOrNull(i) ?: 0,
            precipitationProbability = hourly?.precipitationProbability?.getOrNull(i) ?: 0,
          )
        )
      }
    }

    val todayMin = dailyItems.firstOrNull()?.tempMinC ?: (current?.temperature2m ?: 0.0)
    val todayMax = dailyItems.firstOrNull()?.tempMaxC ?: (current?.temperature2m ?: 0.0)
    val sunrise = daily?.sunrise?.firstOrNull()?.let { formatTimeOnly(it) } ?: "--:--"
    val sunset = daily?.sunset?.firstOrNull()?.let { formatTimeOnly(it) } ?: "--:--"

    return WeatherCityEntity(
      id = city.id,
      cityName = city.name,
      region = city.region,
      country = city.country,
      countryCode = city.countryCode,
      latitude = city.latitude,
      longitude = city.longitude,
      timezone = forecast.timezone ?: city.timezone,
      temperatureC = current?.temperature2m ?: 0.0,
      apparentTempC = current?.apparentTemperature ?: 0.0,
      tempMinC = todayMin,
      tempMaxC = todayMax,
      humidity = current?.relativeHumidity2m ?: 0,
      windSpeedKmh = current?.windSpeed10m ?: 0.0,
      pressureHpa = current?.surfacePressure ?: 1013.0,
      cloudCover = current?.cloudCover ?: 0,
      uvIndexMax = daily?.uvIndexMax?.firstOrNull() ?: 0.0,
      weatherCode = current?.weatherCode ?: 0,
      isDay = (current?.isDay ?: 1) == 1,
      sunrise = sunrise,
      sunset = sunset,
      hourlyForecastJson = hourlyAdapter.toJson(hourlyItems),
      dailyForecastJson = dailyAdapter.toJson(dailyItems),
      lastUpdatedMillis = System.currentTimeMillis(),
    )
  }

  private fun WeatherCityEntity.toDomain(): CityWeatherDetail {
    val hourlyList =
      runCatching { hourlyAdapter.fromJson(hourlyForecastJson) }.getOrNull().orEmpty()
    val dailyList =
      runCatching { dailyAdapter.fromJson(dailyForecastJson) }.getOrNull().orEmpty()
    return CityWeatherDetail(
      id = id,
      cityName = cityName,
      region = region,
      country = country,
      countryCode = countryCode,
      latitude = latitude,
      longitude = longitude,
      timezone = timezone,
      temperatureC = temperatureC,
      apparentTempC = apparentTempC,
      tempMinC = tempMinC,
      tempMaxC = tempMaxC,
      humidity = humidity,
      windSpeedKmh = windSpeedKmh,
      pressureHpa = pressureHpa,
      cloudCover = cloudCover,
      uvIndexMax = uvIndexMax,
      weatherCode = weatherCode,
      isDay = isDay,
      sunrise = sunrise,
      sunset = sunset,
      hourlyForecast = hourlyList,
      dailyForecast = dailyList,
      lastUpdatedMillis = lastUpdatedMillis,
    )
  }

  companion object {
    fun buildCityId(latitude: Double, longitude: Double): String =
      String.format(Locale.US, "%.2f_%.2f", latitude, longitude)

    private fun formatHourLabel(isoDateTime: String): String {
      return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        val date = parser.parse(isoDateTime) ?: return isoDateTime.takeLast(5)
        SimpleDateFormat("ha", Locale.US).format(date).lowercase(Locale.US)
      } catch (_: Exception) {
        isoDateTime.takeLast(5)
      }
    }

    private fun formatTimeOnly(isoDateTime: String): String {
      return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        val date = parser.parse(isoDateTime) ?: return isoDateTime.takeLast(5)
        SimpleDateFormat("h:mm a", Locale.US).format(date)
      } catch (_: Exception) {
        isoDateTime.takeLast(5)
      }
    }

    private fun formatDayLabel(isoDate: String, index: Int): String {
      if (index == 0) return "Today"
      if (index == 1) return "Tomorrow"
      return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(isoDate) ?: return isoDate
        val cal = Calendar.getInstance().apply { time = date }
        SimpleDateFormat("EEE", Locale.US).format(cal.time)
      } catch (_: Exception) {
        isoDate
      }
    }
  }
}
