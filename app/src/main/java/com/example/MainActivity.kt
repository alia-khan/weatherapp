package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.WeatherViewModel
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WeatherDetailScreen
import com.example.ui.theme.SkyCastTheme

const val ROUTE_SEARCH = "weather_search"
const val ROUTE_DETAIL_PATTERN = "weather_detail/{cityId}"

fun detailRoute(cityId: String): String = "weather_detail/${Uri.encode(cityId)}"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SkyCastTheme {
        SkyCastApp()
      }
    }
  }
}

@Composable
fun SkyCastApp(viewModel: WeatherViewModel = viewModel()) {
  val navController = rememberNavController()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val savedCities by viewModel.savedCities.collectAsStateWithLifecycle()

  NavHost(
    navController = navController,
    startDestination = ROUTE_SEARCH,
  ) {
    composable(route = ROUTE_SEARCH) {
      SearchScreen(
        uiState = uiState,
        savedCities = savedCities,
        quickDestinations = viewModel.quickDestinations,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        onSubmitSearch = {
          viewModel.submitSearch { cityId ->
            navController.navigate(detailRoute(cityId))
          }
        },
        onSelectSearchResult = { city ->
          viewModel.selectCityAndOpenDetail(city) { cityId ->
            navController.navigate(detailRoute(cityId))
          }
        },
        onSelectSavedCity = { cityId ->
          navController.navigate(detailRoute(cityId))
        },
        onDeleteSavedCity = viewModel::deleteSavedCity,
        onToggleUnit = viewModel::toggleTemperatureUnit,
        onDismissError = viewModel::dismissError,
      )
    }

    composable(
      route = ROUTE_DETAIL_PATTERN,
      arguments = listOf(navArgument("cityId") { type = NavType.StringType }),
    ) { backStackEntry ->
      val rawCityId = backStackEntry.arguments?.getString("cityId").orEmpty()
      val cityId = Uri.decode(rawCityId)
      val cityDetail by viewModel.observeCityDetail(cityId).collectAsStateWithLifecycle(initialValue = null)

      WeatherDetailScreen(
        cityDetail = cityDetail,
        isRefreshing = uiState.isRefreshingDetail,
        useFahrenheit = uiState.useFahrenheit,
        transientError = uiState.transientError,
        onBack = { navController.popBackStack() },
        onRefresh = { viewModel.refreshDetail(cityId) },
        onToggleUnit = viewModel::toggleTemperatureUnit,
        onDismissError = viewModel::dismissError,
      )
    }
  }
}
