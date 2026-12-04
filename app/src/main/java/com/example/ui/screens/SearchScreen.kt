package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CitySearchResult
import com.example.data.model.CityWeatherDetail
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.formatTemperature
import com.example.ui.SearchUiState
import com.example.ui.WeatherMainUiState
import com.example.ui.components.WeatherConditionGlyph
import com.example.ui.components.formatLastUpdated
import com.example.ui.components.weatherGradientBrush

@Composable
fun SearchScreen(
  uiState: WeatherMainUiState,
  savedCities: List<CityWeatherDetail>,
  quickDestinations: List<CitySearchResult>,
  onQueryChange: (String) -> Unit,
  onClearQuery: () -> Unit,
  onSubmitSearch: () -> Unit,
  onSelectSearchResult: (CitySearchResult) -> Unit,
  onSelectSavedCity: (String) -> Unit,
  onDeleteSavedCity: (String) -> Unit,
  onToggleUnit: () -> Unit,
  onDismissError: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val keyboardController = LocalSoftwareKeyboardController.current

  LaunchedEffect(uiState.transientError) {
    val msg = uiState.transientError
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      onDismissError()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item(key = "hero_banner") {
          HeroSearchHeader(
            useFahrenheit = uiState.useFahrenheit,
            onToggleUnit = onToggleUnit,
          )
        }

        item(key = "search_bar") {
          CitySearchBar(
            query = uiState.query,
            isFetching = uiState.isFetchingCityWeather,
            onQueryChange = onQueryChange,
            onClearQuery = onClearQuery,
            onSubmit = {
              keyboardController?.hide()
              onSubmitSearch()
            },
          )
        }

        if (uiState.isFetchingCityWeather) {
          item(key = "fetching_progress") {
            LinearProgressIndicator(
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        when (val search = uiState.searchState) {
          is SearchUiState.Searching -> {
            item(key = "searching_row") {
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                Text(
                  text = "Finding matching cities…",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          is SearchUiState.Results -> {
            item(key = "search_results_header") {
              Text(
                text = stringResource(R.string.search_results_header),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
            if (search.cities.isEmpty()) {
              item(key = "no_city_match") {
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "No cities matched \"${uiState.query}\". Try another spelling.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                  )
                }
              }
            } else {
              itemsIndexed(
                items = search.cities,
                key = { idx, city -> "${city.id}_$idx" },
              ) { index, city ->
                CitySuggestionCard(
                  city = city,
                  index = index,
                  onClick = {
                    keyboardController?.hide()
                    onSelectSearchResult(city)
                  },
                )
              }
            }
          }
          is SearchUiState.Error -> {
            item(key = "search_error") {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = search.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }
          is SearchUiState.Idle -> {
            item(key = "quick_explore") {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = stringResource(R.string.popular_cities_header),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  items(items = quickDestinations, key = { it.id }) { destination ->
                    AssistChip(
                      onClick = { onSelectSearchResult(destination) },
                      label = { Text(destination.name) },
                      leadingIcon = {
                        Icon(
                          imageVector = Icons.Rounded.LocationOn,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      colors =
                        AssistChipDefaults.assistChipColors(
                          containerColor = MaterialTheme.colorScheme.surface,
                          labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                      modifier = Modifier.testTag("quick_city_${destination.name.lowercase()}"),
                    )
                  }
                }
              }
            }
          }
        }

        item(key = "saved_header") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.saved_cities_header),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
            if (savedCities.isNotEmpty()) {
              Text(
                text = "${savedCities.size} saved",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (savedCities.isEmpty()) {
          item(key = "empty_saved") {
            EmptySavedCitiesCard()
          }
        } else {
          items(items = savedCities, key = { it.id }) { savedCity ->
            SavedCityWeatherCard(
              city = savedCity,
              useFahrenheit = uiState.useFahrenheit,
              onClick = { onSelectSavedCity(savedCity.id) },
              onDelete = { onDeleteSavedCity(savedCity.id) },
            )
          }
        }

        item(key = "bottom_spacer") {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }
}

@Composable
private fun HeroSearchHeader(
  useFahrenheit: Boolean,
  onToggleUnit: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(156.dp)
        .clip(RoundedCornerShape(28.dp)),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_weather_hero_1796362698702),
      contentDescription = "Atmospheric twilight sky banner",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color(0xFF0A1628).copy(alpha = 0.62f),
                  Color(0xFF0A1628).copy(alpha = 0.38f),
                  Color(0xFF0A1628).copy(alpha = 0.72f),
                )
            )
          )
    )
    Column(
      modifier = Modifier.fillMaxSize().padding(20.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WbSunny,
            contentDescription = null,
            tint = Color(0xFFFBBF24),
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = stringResource(R.string.search_screen_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
        }
        Surface(
          onClick = onToggleUnit,
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.20f),
          modifier = Modifier.testTag("unit_toggle_button"),
        ) {
          Text(
            text = if (useFahrenheit) "°F" else "°C",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }
      Text(
        text = stringResource(R.string.search_screen_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.90f),
      )
    }
  }
}

@Composable
private fun CitySearchBar(
  query: String,
  isFetching: Boolean,
  onQueryChange: (String) -> Unit,
  onClearQuery: () -> Unit,
  onSubmit: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    OutlinedTextField(
      value = query,
      onValueChange = onQueryChange,
      placeholder = {
        Text(
          text = stringResource(R.string.search_hint),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      trailingIcon = {
        AnimatedVisibility(visible = query.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
          IconButton(
            onClick = onClearQuery,
            modifier = Modifier.testTag("clear_search_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.clear_search_desc),
            )
          }
        }
      },
      singleLine = true,
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
      keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
      shape = RoundedCornerShape(20.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        ),
      modifier = Modifier.weight(1f).testTag("city_search_input"),
    )

    FilledTonalButton(
      onClick = onSubmit,
      enabled = query.trim().length >= 2 && !isFetching,
      shape = RoundedCornerShape(18.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      modifier = Modifier.height(56.dp).testTag("search_submit_button"),
    ) {
      Text("Go", style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun CitySuggestionCard(
  city: CitySearchResult,
  index: Int,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("search_result_item_$index"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = city.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (city.subtitle.isNotEmpty()) {
            Text(
              text = city.subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = "View weather details",
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun SavedCityWeatherCard(
  city: CityWeatherDetail,
  useFahrenheit: Boolean,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(weatherGradientBrush(city.weatherCode, city.isDay))
        .clickable(onClick = onClick)
        .testTag("saved_city_card_${city.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = city.cityName,
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = city.subtitle.ifEmpty { city.timezone },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.82f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          WeatherConditionGlyph(
            weatherCode = city.weatherCode,
            isDay = city.isDay,
            size = 42.dp,
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = formatTemperature(city.temperatureC, useFahrenheit),
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
          )
        }
      }

      HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = WeatherCodeMapper.describe(city.weatherCode, city.isDay),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
          )
          Text(
            text =
              "H: ${formatTemperature(city.tempMaxC, useFahrenheit)}  •  " +
                "L: ${formatTemperature(city.tempMinC, useFahrenheit)}  •  " +
                "Saved ${formatLastUpdated(city.lastUpdatedMillis)}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.80f),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_city_button_${city.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.delete_city_desc),
            tint = Color.White.copy(alpha = 0.85f),
          )
        }
      }
    }
  }
}

@Composable
private fun EmptySavedCitiesCard() {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(56.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp),
          )
        }
      }
      Text(
        text = stringResource(R.string.empty_saved_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.empty_saved_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
