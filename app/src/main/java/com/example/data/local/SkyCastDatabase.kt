package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WeatherCityEntity::class], version = 1, exportSchema = false)
abstract class SkyCastDatabase : RoomDatabase() {
  abstract fun weatherCityDao(): WeatherCityDao

  companion object {
    @Volatile private var instance: SkyCastDatabase? = null

    fun getInstance(context: Context): SkyCastDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                SkyCastDatabase::class.java,
                "skycast_weather.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
  }
}
