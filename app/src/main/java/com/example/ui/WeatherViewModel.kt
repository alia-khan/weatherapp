package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SkyCastDatabase
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeatherDetail
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SearchUiState {
  data object Idle : SearchUiState
  data object Searching : SearchUiState
  data class Results(val cities: List<CitySearchResult>) : SearchUiState
  data class Error(val message: String) : SearchUiState
}

data class WeatherMainUiState(
  val query: String = "",
  val searchState: SearchUiState = SearchUiState.Idle,
  val isFetchingCityWeather: Boolean = false,
  val isRefreshingDetail: Boolean = false,
  val useFahrenheit: Boolean = false,
  val transientError: String? = null,
)

@OptIn(FlowPreview::class)
class WeatherViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: WeatherRepository =
    WeatherRepository(SkyCastDatabase.getInstance(application).weatherCityDao())

  private val _uiState = MutableStateFlow(WeatherMainUiState())
  val uiState: StateFlow<WeatherMainUiState> = _uiState.asStateFlow()

  private val queryFlow = MutableStateFlow("")

  val savedCities: StateFlow<List<CityWeatherDetail>> =
    repository.savedCities.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val quickDestinations: List<CitySearchResult> =
    listOf(
      CitySearchResult(
        id = WeatherRepository.buildCityId(35.68, 139.76),
        name = "Tokyo",
        region = "Tokyo",
        country = "Japan",
        countryCode = "JP",
        latitude = 35.6762,
        longitude = 139.6503,
        timezone = "Asia/Tokyo",
      ),
      CitySearchResult(
        id = WeatherRepository.buildCityId(51.51, -0.13),
        name = "London",
        region = "England",
        country = "United Kingdom",
        countryCode = "GB",
        latitude = 51.5074,
        longitude = -0.1278,
        timezone = "Europe/London",
      ),
      CitySearchResult(
        id = WeatherRepository.buildCityId(40.71, -74.01),
        name = "New York",
        region = "New York",
        country = "United States",
        countryCode = "US",
        latitude = 40.7128,
        longitude = -74.0060,
        timezone = "America/New_York",
      ),
      CitySearchResult(
        id = WeatherRepository.buildCityId(48.86, 2.35),
        name = "Paris",
        region = "Île-de-France",
        country = "France",
        countryCode = "FR",
        latitude = 48.8566,
        longitude = 2.3522,
        timezone = "Europe/Paris",
      ),
      CitySearchResult(
        id = WeatherRepository.buildCityId(25.20, 55.27),
        name = "Dubai",
        region = "Dubai",
        country = "United Arab Emirates",
        countryCode = "AE",
        latitude = 25.2048,
        longitude = 55.2708,
        timezone = "Asia/Dubai",
      ),
    )

  init {
    viewModelScope.launch {
      queryFlow
        .debounce(350)
        .distinctUntilChanged()
        .collectLatest { q -> performCitySearch(q) }
    }
  }

  fun onQueryChange(newQuery: String) {
    _uiState.update { it.copy(query = newQuery, transientError = null) }
    queryFlow.value = newQuery
    if (newQuery.trim().length < 2) {
      _uiState.update { it.copy(searchState = SearchUiState.Idle) }
    }
  }

  fun clearQuery() {
    _uiState.update {
      it.copy(query = "", searchState = SearchUiState.Idle, transientError = null)
    }
    queryFlow.value = ""
  }

  fun submitSearch(onNavigateToDetail: (String) -> Unit) {
    val currentQuery = _uiState.value.query.trim()
    if (currentQuery.length < 2) return
    viewModelScope.launch {
      _uiState.update { it.copy(searchState = SearchUiState.Searching, transientError = null) }
      val result = repository.searchCities(currentQuery)
      result.fold(
        onSuccess = { cities ->
          if (cities.isEmpty()) {
            _uiState.update {
              it.copy(
                searchState = SearchUiState.Error("No city found matching \"$currentQuery\".")
              )
            }
          } else {
            _uiState.update { it.copy(searchState = SearchUiState.Results(cities)) }
            // Auto-open the top exact/best match when user explicitly hits Search
            selectCityAndOpenDetail(cities.first(), onNavigateToDetail)
          }
        },
        onFailure = { err ->
          _uiState.update {
            it.copy(
              searchState =
                SearchUiState.Error(
                  err.localizedMessage ?: "Unable to search right now. Check your connection."
                )
            )
          }
        },
      )
    }
  }

  private suspend fun performCitySearch(rawQuery: String) {
    val trimmed = rawQuery.trim()
    if (trimmed.length < 2) {
      _uiState.update { it.copy(searchState = SearchUiState.Idle) }
      return
    }
    _uiState.update { it.copy(searchState = SearchUiState.Searching) }
    repository.searchCities(trimmed).fold(
      onSuccess = { cities ->
        _uiState.update { it.copy(searchState = SearchUiState.Results(cities)) }
      },
      onFailure = {
        _uiState.update {
          it.copy(searchState = SearchUiState.Error("Offline or network error while searching."))
        }
      },
    )
  }

  fun selectCityAndOpenDetail(city: CitySearchResult, onNavigateToDetail: (String) -> Unit) {
    viewModelScope.launch {
      _uiState.update { it.copy(isFetchingCityWeather = true, transientError = null) }
      repository.fetchAndSaveCityWeather(city).fold(
        onSuccess = { savedId ->
          _uiState.update { it.copy(isFetchingCityWeather = false) }
          onNavigateToDetail(savedId)
        },
        onFailure = {
          _uiState.update {
            it.copy(
              isFetchingCityWeather = false,
              transientError = "Could not load weather for ${city.name}. Please try again.",
            )
          }
        },
      )
    }
  }

  fun observeCityDetail(cityId: String): Flow<CityWeatherDetail?> =
    repository.observeCityDetail(cityId)

  fun refreshDetail(cityId: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isRefreshingDetail = true, transientError = null) }
      repository.refreshCityWeather(cityId).onFailure {
        _uiState.update {
          it.copy(transientError = "Showing cached SQLite data (refresh failed).")
        }
      }
      _uiState.update { it.copy(isRefreshingDetail = false) }
    }
  }

  fun deleteSavedCity(cityId: String) {
    viewModelScope.launch { repository.deleteSavedCity(cityId) }
  }

  fun toggleTemperatureUnit() {
    _uiState.update { it.copy(useFahrenheit = !it.useFahrenheit) }
  }

  fun dismissError() {
    _uiState.update { it.copy(transientError = null) }
  }
}
