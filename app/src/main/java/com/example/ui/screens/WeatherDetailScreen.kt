package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CityWeatherDetail
import com.example.data.model.DailyForecastItem
import com.example.data.model.HourlyForecastItem
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.convertTemperature
import com.example.data.model.formatTemperature
import com.example.ui.components.WeatherConditionGlyph
import com.example.ui.components.formatLastUpdated
import com.example.ui.components.weatherGradientBrush
import com.example.ui.theme.FrostIce
import com.example.ui.theme.SunAmber

@Composable
fun WeatherDetailScreen(
  cityDetail: CityWeatherDetail?,
  isRefreshing: Boolean,
  useFahrenheit: Boolean,
  transientError: String?,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onToggleUnit: () -> Unit,
  onDismissError: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(transientError) {
    if (transientError != null) {
      snackbarHostState.showSnackbar(transientError)
      onDismissError()
    }
  }

  val backgroundBrush =
    if (cityDetail != null) {
      weatherGradientBrush(cityDetail.weatherCode, cityDetail.isDay)
    } else {
      weatherGradientBrush(weatherCode = 0, isDay = true)
    }

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    modifier = Modifier.fillMaxSize().background(backgroundBrush),
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (cityDetail == null) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          CircularProgressIndicator(color = Color.White)
          Spacer(modifier = Modifier.height(16.dp))
          Text(
            text = "Loading weather from SQLite…",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item(key = "detail_top_bar") {
            DetailTopBar(
              lastUpdatedMillis = cityDetail.lastUpdatedMillis,
              isRefreshing = isRefreshing,
              useFahrenheit = useFahrenheit,
              onBack = onBack,
              onRefresh = onRefresh,
              onToggleUnit = onToggleUnit,
            )
          }

          item(key = "hero_weather") {
            HeroWeatherSection(
              detail = cityDetail,
              useFahrenheit = useFahrenheit,
            )
          }

          if (cityDetail.hourlyForecast.isNotEmpty()) {
            item(key = "hourly_section") {
              HourlyForecastCard(
                hourly = cityDetail.hourlyForecast,
                isDay = cityDetail.isDay,
                useFahrenheit = useFahrenheit,
              )
            }
          }

          item(key = "metrics_grid") {
            WeatherMetricsSection(detail = cityDetail)
          }

          if (cityDetail.dailyForecast.isNotEmpty()) {
            item(key = "daily_section") {
              DailyForecastCard(
                daily = cityDetail.dailyForecast,
                useFahrenheit = useFahrenheit,
              )
            }
          }

          item(key = "detail_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun DetailTopBar(
  lastUpdatedMillis: Long,
  isRefreshing: Boolean,
  useFahrenheit: Boolean,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onToggleUnit: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      shape = CircleShape,
      color = Color.White.copy(alpha = 0.16f),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("detail_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = stringResource(R.string.back_button_desc),
          tint = Color.White,
        )
      }
    }

    Surface(
      shape = CircleShape,
      color = Color.White.copy(alpha = 0.16f),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Storage,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.9f),
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = "SQLite • ${formatLastUpdated(lastUpdatedMillis)}",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        onClick = onToggleUnit,
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
        modifier = Modifier.testTag("detail_unit_toggle"),
      ) {
        Text(
          text = if (useFahrenheit) "°F" else "°C",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }

      Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.16f),
      ) {
        IconButton(
          onClick = onRefresh,
          enabled = !isRefreshing,
          modifier = Modifier.testTag("detail_refresh_button"),
        ) {
          if (isRefreshing) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(20.dp),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.refresh_button_desc),
              tint = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroWeatherSection(
  detail: CityWeatherDetail,
  useFahrenheit: Boolean,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = detail.cityName,
      style = MaterialTheme.typography.headlineMedium,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.testTag("detail_city_name"),
    )
    if (detail.subtitle.isNotEmpty()) {
      Text(
        text = detail.subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.85f),
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      WeatherConditionGlyph(
        weatherCode = detail.weatherCode,
        isDay = detail.isDay,
        size = 76.dp,
      )
      Text(
        text = formatTemperature(detail.temperatureC, useFahrenheit),
        style = MaterialTheme.typography.displayLarge,
        color = Color.White,
        modifier = Modifier.testTag("detail_temperature"),
      )
    }

    Text(
      text = WeatherCodeMapper.describe(detail.weatherCode, detail.isDay),
      style = MaterialTheme.typography.titleLarge,
      color = Color.White,
    )

    Text(
      text =
        "${stringResource(R.string.feels_like_label)} ${formatTemperature(detail.apparentTempC, useFahrenheit)}" +
          "   •   H: ${formatTemperature(detail.tempMaxC, useFahrenheit)}" +
          "   L: ${formatTemperature(detail.tempMinC, useFahrenheit)}",
      style = MaterialTheme.typography.bodyMedium,
      color = Color.White.copy(alpha = 0.88f),
    )
  }
}

@Composable
private fun HourlyForecastCard(
  hourly: List<HourlyForecastItem>,
  isDay: Boolean,
  useFahrenheit: Boolean,
) {
  GlassPanel {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.hourly_forecast_title),
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        items(items = hourly, key = { it.timeIso }) { item ->
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.width(56.dp),
          ) {
            Text(
              text = item.hourLabel,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.88f),
            )
            WeatherConditionGlyph(
              weatherCode = item.weatherCode,
              isDay = isDay,
              size = 30.dp,
            )
            Text(
              text = if (item.precipitationProbability > 0) "${item.precipitationProbability}%" else "",
              style = MaterialTheme.typography.labelSmall,
              color = FrostIce,
              modifier = Modifier.height(14.dp),
            )
            Text(
              text = formatTemperature(item.temperatureC, useFahrenheit),
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WeatherMetricsSection(detail: CityWeatherDetail) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
      text = stringResource(R.string.weather_details_title),
      style = MaterialTheme.typography.titleMedium,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 4.dp),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      MetricTile(
        icon = Icons.Rounded.WaterDrop,
        label = stringResource(R.string.humidity_label),
        value = "${detail.humidity}%",
        subtitle = if (detail.humidity > 70) "Humid air" else if (detail.humidity < 30) "Dry air" else "Comfortable",
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        icon = Icons.Rounded.Air,
        label = stringResource(R.string.wind_label),
        value = "${kotlin.math.round(detail.windSpeedKmh).toInt()} km/h",
        subtitle = "10m surface wind",
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      MetricTile(
        icon = Icons.Rounded.WbSunny,
        label = stringResource(R.string.uv_index_label),
        value = String.format("%.1f", detail.uvIndexMax),
        subtitle = WeatherCodeMapper.uvCategory(detail.uvIndexMax),
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        icon = Icons.Rounded.Compress,
        label = stringResource(R.string.pressure_label),
        value = "${kotlin.math.round(detail.pressureHpa).toInt()} hPa",
        subtitle = "Surface pressure",
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      MetricTile(
        icon = Icons.Rounded.Cloud,
        label = stringResource(R.string.cloud_cover_label),
        value = "${detail.cloudCover}%",
        subtitle = if (detail.cloudCover < 25) "Clear skies" else "Cloud layer",
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        icon = Icons.Rounded.WbTwilight,
        label = stringResource(R.string.sun_cycle_label),
        value = detail.sunrise,
        subtitle = "Sunset ${detail.sunset}",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun MetricTile(
  icon: ImageVector,
  label: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color.White.copy(alpha = 0.14f),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.82f),
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.82f),
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.78f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DailyForecastCard(
  daily: List<DailyForecastItem>,
  useFahrenheit: Boolean,
) {
  val weekMin = daily.minOfOrNull { convertTemperature(it.tempMinC, useFahrenheit) } ?: 0.0
  val weekMax = daily.maxOfOrNull { convertTemperature(it.tempMaxC, useFahrenheit) } ?: 30.0
  val weekSpan = (weekMax - weekMin).coerceAtLeast(1.0)

  GlassPanel {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = stringResource(R.string.daily_forecast_title),
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
      daily.forEachIndexed { index, item ->
        if (index > 0) {
          HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        }
        val dayMin = convertTemperature(item.tempMinC, useFahrenheit)
        val dayMax = convertTemperature(item.tempMaxC, useFahrenheit)
        val startFraction = ((dayMin - weekMin) / weekSpan).toFloat().coerceIn(0f, 0.9f)
        val endFraction = ((dayMax - weekMin) / weekSpan).toFloat().coerceIn(startFraction + 0.08f, 1f)

        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = item.dayLabel,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
            color = Color.White,
            modifier = Modifier.width(84.dp),
            maxLines = 1,
          )
          WeatherConditionGlyph(
            weatherCode = item.weatherCode,
            isDay = true,
            size = 28.dp,
          )
          Text(
            text = if (item.precipitationProbabilityMax > 0) "${item.precipitationProbabilityMax}%" else "",
            style = MaterialTheme.typography.labelSmall,
            color = FrostIce,
            modifier = Modifier.width(34.dp),
          )
          Text(
            text = formatTemperature(item.tempMinC, useFahrenheit),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.width(36.dp),
          )
          Box(
            modifier =
              Modifier.weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
          ) {
            Row(modifier = Modifier.fillMaxSize()) {
              if (startFraction > 0f) {
                Spacer(modifier = Modifier.weight(startFraction))
              }
              Box(
                modifier =
                  Modifier.weight((endFraction - startFraction).coerceAtLeast(0.08f))
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(FrostIce, SunAmber)))
              )
              val trailing = (1f - endFraction).coerceAtLeast(0f)
              if (trailing > 0f) {
                Spacer(modifier = Modifier.weight(trailing))
              }
            }
          }
          Text(
            text = formatTemperature(item.tempMaxC, useFahrenheit),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.width(36.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun GlassPanel(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.White.copy(alpha = 0.14f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.padding(18.dp)) { content() }
  }
}
