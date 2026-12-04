# SkyCast — Android Weather App (SQLite + Jetpack Compose)

**SkyCast** is a two-screen Android weather application built with Kotlin, Jetpack Compose (Material 3), Room (SQLite), Retrofit, and the Open-Meteo API. Search any city worldwide to fetch live weather conditions and automatically persist the full forecast snapshot locally in SQLite for fast offline viewing.

---

## Features

- **Screen 1 — City Search & Saved SQLite Vault (`SearchScreen`)**
  - Debounced live city search via Open-Meteo Geocoding API (with offline SQLite fallback matching saved cities).
  - Quick-explore city chips (Tokyo, London, New York, Paris, Dubai).
  - Reactive list of cities saved in SQLite (`weather_cities` table), displaying current temperature, condition icon, high/low, last updated timestamp, and delete action.
  - Global `°C` / `°F` temperature unit toggle.
- **Screen 2 — City Weather Detail (`WeatherDetailScreen`)**
  - Observes the selected city directly from SQLite via Room `Flow<CityWeatherDetail?>`.
  - Dynamic sky gradient and custom `Canvas` weather glyphs tailored to the WMO weather code and day/night state.
  - Hero summary (current temperature, condition, feels-like, daily high/low).
  - 24-hour horizontal outlook with precipitation probabilities.
  - Atmospheric metrics grid: Humidity, Wind Speed, UV Index, Surface Pressure, Cloud Cover, and Sunrise/Sunset.
  - 7-day forecast with proportional min–max temperature range bars.
  - Manual refresh action to re-fetch live weather from Open-Meteo and update the SQLite record.

---

## Screenshots

> **Note:** Capture screenshots from the running app in the AI Studio Streaming Emulator (or a connected Android device) and save them to `docs/screenshots/` using the filenames below.

| Screen 1: Search & Saved Cities (SQLite) | Screen 2: City Weather Detail |
| :---: | :---: |
| ![Search Screen](docs/screenshots/search_screen.png) | ![Weather Detail Screen](docs/screenshots/weather_detail_screen.png) |
| *Live city search, quick destinations, and saved SQLite weather cards* | *Dynamic atmospheric gradient, hourly outlook, metrics grid, and 7-day forecast* |

---

## Project Structure & File Details

### App Entry & Navigation
- `app/src/main/java/com/example/MainActivity.kt` — Enables edge-to-edge rendering, applies `SkyCastTheme`, and hosts the two-destination Navigation Compose graph (`weather_search` → `weather_detail/{cityId}`).
- `app/src/main/java/com/example/ui/WeatherViewModel.kt` — `AndroidViewModel` managing `WeatherMainUiState`, debounced search queries (`SearchUiState`), `savedCities` `StateFlow` from SQLite, city refresh, deletion, and `°C`/`°F` unit toggling.

### UI Screens, Components & Theme
- `app/src/main/java/com/example/ui/screens/SearchScreen.kt` — Screen 1 composable featuring the hero banner, search bar, live city suggestions, quick destination chips, empty state, and SQLite-backed saved weather cards.
- `app/src/main/java/com/example/ui/screens/WeatherDetailScreen.kt` — Screen 2 composable displaying the top navigation/refresh bar, hero temperature, 24-hour `LazyRow`, 6-tile atmospheric metrics grid, and 7-day forecast card.
- `app/src/main/java/com/example/ui/components/WeatherVisuals.kt` — Custom Jetpack Compose `Canvas` weather glyphs (`WeatherConditionGlyph`), condition-based vertical sky gradients (`weatherGradientBrush`), and timestamp formatter (`formatLastUpdated`).
- `app/src/main/java/com/example/ui/theme/Color.kt` — Light/dark Material 3 color palette and atmospheric gradient color tokens.
- `app/src/main/java/com/example/ui/theme/Type.kt` — Material 3 `SkyCastTypography` configured with bundled `Outfit` and `Plus Jakarta Sans` fonts.
- `app/src/main/java/com/example/ui/theme/Theme.kt` — `SkyCastTheme` combining color schemes, typography, and rounded `SkyCastShapes`.

### SQLite Persistence (Room)
- `app/src/main/java/com/example/data/local/WeatherCityEntity.kt` — Room `@Entity(tableName = "weather_cities")` storing city metadata, current metrics, sunrise/sunset, JSON-serialized hourly/daily forecasts, and `lastUpdatedMillis`.
- `app/src/main/java/com/example/data/local/WeatherCityDao.kt` — Room `@Dao` providing `Flow` observers (`observeAllCities`, `observeCityById`), local search (`searchSavedCities`), `upsertCity`, and `deleteCityById`.
- `app/src/main/java/com/example/data/local/SkyCastDatabase.kt` — Thread-safe Room SQLite database singleton (`skycast_weather.db`).

### Networking & Domain Models
- `app/src/main/java/com/example/data/remote/OpenMeteoDtos.kt` — Moshi `@JsonClass(generateAdapter = true)` data transfer objects for Open-Meteo Geocoding and Forecast JSON responses.
- `app/src/main/java/com/example/data/remote/OpenMeteoService.kt` — Retrofit interfaces (`GeocodingApi`, `ForecastApi`) and `OpenMeteoClient` (OkHttp + Moshi). No API key is required.
- `app/src/main/java/com/example/data/model/WeatherModels.kt` — Domain models (`CitySearchResult`, `CityWeatherDetail`, `HourlyForecastItem`, `DailyForecastItem`), `WeatherCodeMapper`, and temperature conversion helpers.
- `app/src/main/java/com/example/data/repository/WeatherRepository.kt` — Coordinates Open-Meteo API requests, maps hourly/daily forecasts, persists records in Room SQLite, and handles offline fallback queries.

### Resources, Build & Tests
- `app/src/main/AndroidManifest.xml` — Declares `INTERNET` and `ACCESS_NETWORK_STATE` permissions and configures the `MainActivity` launcher and adaptive icon.
- `app/src/main/res/values/strings.xml` — App name (`SkyCast`) and localized UI strings.
- `app/src/main/res/font/outfit.ttf` & `app/src/main/res/font/plus_jakarta_sans.ttf` — Bundled typography assets.
- `app/src/main/res/drawable/img_weather_hero_1796362698702.jpg` — Twilight sky banner artwork used on the Search screen.
- `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_skycast_1796362697376.jpg`, and `app/src/main/res/mipmap-*/` — Custom adaptive and legacy launcher icons.
- `app/build.gradle.kts` & `gradle/libs.versions.toml` — Dependencies for Compose, Material 3, Navigation Compose, Room + KSP, Retrofit, Moshi, and Coroutines.
- `app/src/test/java/com/example/WeatherRepositoryTest.kt` — Unit tests verifying city search, weather mapping, DAO persistence/deletion, temperature conversion, and WMO weather code mapping.
- `app/src/test/java/com/example/ExampleRobolectricTest.kt` — Robolectric resource verification test.

---

## Build & Run

```bash
# Build debug APK
gradle :app:assembleDebug

# Run repository & weather model unit tests
gradle :app:testDebugUnitTest --tests "com.example.WeatherRepositoryTest"
```
