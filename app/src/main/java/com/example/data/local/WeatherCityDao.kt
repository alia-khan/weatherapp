package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCityDao {
  @Query("SELECT * FROM weather_cities ORDER BY lastUpdatedMillis DESC")
  fun observeAllCities(): Flow<List<WeatherCityEntity>>

  @Query("SELECT * FROM weather_cities WHERE id = :id LIMIT 1")
  fun observeCityById(id: String): Flow<WeatherCityEntity?>

  @Query("SELECT * FROM weather_cities WHERE id = :id LIMIT 1")
  suspend fun getCityById(id: String): WeatherCityEntity?

  @Query(
    """
    SELECT * FROM weather_cities
    WHERE cityName LIKE '%' || :query || '%'
       OR country LIKE '%' || :query || '%'
       OR region LIKE '%' || :query || '%'
    ORDER BY lastUpdatedMillis DESC
    """
  )
  suspend fun searchSavedCities(query: String): List<WeatherCityEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCity(city: WeatherCityEntity)

  @Query("DELETE FROM weather_cities WHERE id = :id")
  suspend fun deleteCityById(id: String)
}
