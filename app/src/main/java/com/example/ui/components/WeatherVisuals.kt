package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.WeatherCodeMapper
import com.example.data.model.WeatherConditionType
import com.example.ui.theme.ClearDayBottom
import com.example.ui.theme.ClearDayTop
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.CloudyBottom
import com.example.ui.theme.CloudyTop
import com.example.ui.theme.FrostIce
import com.example.ui.theme.RainBottom
import com.example.ui.theme.RainTop
import com.example.ui.theme.SnowBottom
import com.example.ui.theme.SnowTop
import com.example.ui.theme.StormBottom
import com.example.ui.theme.StormTop
import com.example.ui.theme.SunAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

fun weatherGradientColors(weatherCode: Int, isDay: Boolean): List<Color> {
  val type = WeatherCodeMapper.conditionType(weatherCode)
  return when {
    !isDay && (type == WeatherConditionType.CLEAR || type == WeatherConditionType.PARTLY_CLOUDY) ->
      listOf(ClearNightTop, ClearNightBottom)
    type == WeatherConditionType.CLEAR || type == WeatherConditionType.PARTLY_CLOUDY ->
      listOf(ClearDayTop, ClearDayBottom)
    type == WeatherConditionType.CLOUDY || type == WeatherConditionType.FOG ->
      listOf(CloudyTop, CloudyBottom)
    type == WeatherConditionType.DRIZZLE || type == WeatherConditionType.RAIN ->
      listOf(RainTop, RainBottom)
    type == WeatherConditionType.THUNDERSTORM -> listOf(StormTop, StormBottom)
    type == WeatherConditionType.SNOW -> listOf(SnowTop, SnowBottom)
    else -> listOf(ClearDayTop, ClearDayBottom)
  }
}

fun weatherGradientBrush(weatherCode: Int, isDay: Boolean): Brush =
  Brush.verticalGradient(colors = weatherGradientColors(weatherCode, isDay))

@Composable
fun WeatherConditionGlyph(
  weatherCode: Int,
  isDay: Boolean,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
) {
  val type = WeatherCodeMapper.conditionType(weatherCode)
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height

    fun drawSun(center: Offset, radius: Float) {
      drawCircle(
        color = SunAmber.copy(alpha = 0.24f),
        radius = radius * 1.42f,
        center = center,
      )
      drawCircle(color = SunAmber, radius = radius, center = center)
      val rayInner = radius * 1.25f
      val rayOuter = radius * 1.62f
      for (i in 0 until 8) {
        val angle = Math.toRadians((i * 45).toDouble())
        val start =
          Offset(
            x = center.x + (cos(angle) * rayInner).toFloat(),
            y = center.y + (sin(angle) * rayInner).toFloat(),
          )
        val end =
          Offset(
            x = center.x + (cos(angle) * rayOuter).toFloat(),
            y = center.y + (sin(angle) * rayOuter).toFloat(),
          )
        drawLine(
          color = SunAmber,
          start = start,
          end = end,
          strokeWidth = w * 0.06f,
          cap = StrokeCap.Round,
        )
      }
    }

    fun drawMoon(center: Offset, radius: Float) {
      drawCircle(
        color = FrostIce.copy(alpha = 0.22f),
        radius = radius * 1.38f,
        center = center,
      )
      drawCircle(color = Color(0xFFFFF3C4), radius = radius, center = center)
      drawCircle(
        color = ClearNightTop.copy(alpha = 0.85f),
        radius = radius * 0.82f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.28f),
      )
    }

    fun drawCloud(topLeftX: Float, topLeftY: Float, cloudW: Float, cloudH: Float, color: Color) {
      drawRoundRect(
        color = color,
        topLeft = Offset(topLeftX, topLeftY + cloudH * 0.35f),
        size = Size(cloudW, cloudH * 0.65f),
        cornerRadius = CornerRadius(cloudH * 0.35f, cloudH * 0.35f),
      )
      drawCircle(
        color = color,
        radius = cloudH * 0.38f,
        center = Offset(topLeftX + cloudW * 0.36f, topLeftY + cloudH * 0.42f),
      )
      drawCircle(
        color = color,
        radius = cloudH * 0.30f,
        center = Offset(topLeftX + cloudW * 0.66f, topLeftY + cloudH * 0.48f),
      )
    }

    when (type) {
      WeatherConditionType.CLEAR -> {
        if (isDay) {
          drawSun(Offset(w * 0.5f, h * 0.5f), w * 0.24f)
        } else {
          drawMoon(Offset(w * 0.48f, h * 0.52f), w * 0.28f)
        }
      }
      WeatherConditionType.PARTLY_CLOUDY -> {
        if (isDay) {
          drawSun(Offset(w * 0.36f, h * 0.36f), w * 0.17f)
        } else {
          drawMoon(Offset(w * 0.35f, h * 0.36f), w * 0.19f)
        }
        drawCloud(w * 0.20f, h * 0.34f, w * 0.66f, h * 0.42f, Color.White.copy(alpha = 0.96f))
      }
      WeatherConditionType.CLOUDY -> {
        drawCloud(w * 0.14f, h * 0.24f, w * 0.60f, h * 0.38f, Color.White.copy(alpha = 0.65f))
        drawCloud(w * 0.22f, h * 0.36f, w * 0.66f, h * 0.42f, Color.White.copy(alpha = 0.95f))
      }
      WeatherConditionType.FOG -> {
        drawCloud(w * 0.18f, h * 0.20f, w * 0.64f, h * 0.38f, Color.White.copy(alpha = 0.9f))
        for (row in 0..1) {
          val y = h * (0.68f + row * 0.14f)
          drawLine(
            color = Color.White.copy(alpha = 0.8f),
            start = Offset(w * 0.22f, y),
            end = Offset(w * 0.78f, y),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round,
          )
        }
      }
      WeatherConditionType.DRIZZLE,
      WeatherConditionType.RAIN -> {
        drawCloud(w * 0.16f, h * 0.16f, w * 0.68f, h * 0.42f, Color.White.copy(alpha = 0.96f))
        val drops = listOf(0.32f, 0.50f, 0.68f)
        drops.forEachIndexed { idx, xFrac ->
          val yOffset = if (idx == 1) 0.05f else 0f
          drawLine(
            color = FrostIce,
            start = Offset(w * xFrac, h * (0.64f + yOffset)),
            end = Offset(w * (xFrac - 0.06f), h * (0.82f + yOffset)),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round,
          )
        }
      }
      WeatherConditionType.SNOW -> {
        drawCloud(w * 0.16f, h * 0.16f, w * 0.68f, h * 0.40f, Color.White.copy(alpha = 0.96f))
        val flakes = listOf(Offset(w * 0.32f, h * 0.70f), Offset(w * 0.52f, h * 0.78f), Offset(w * 0.70f, h * 0.68f))
        flakes.forEach { pt ->
          drawCircle(color = Color.White, radius = w * 0.055f, center = pt)
        }
      }
      WeatherConditionType.THUNDERSTORM -> {
        drawCloud(w * 0.16f, h * 0.14f, w * 0.68f, h * 0.40f, Color.White.copy(alpha = 0.94f))
        val bolt =
          Path().apply {
            moveTo(w * 0.53f, h * 0.54f)
            lineTo(w * 0.40f, h * 0.73f)
            lineTo(w * 0.52f, h * 0.73f)
            lineTo(w * 0.44f, h * 0.90f)
          }
        drawPath(
          path = bolt,
          color = SunAmber,
          style = Stroke(width = w * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }
    }
  }
}

fun formatLastUpdated(millis: Long): String {
  val diff = System.currentTimeMillis() - millis
  return when {
    diff < 60_000L -> "Just now"
    diff < 3_600_000L -> "${diff / 60_000L}m ago"
    else -> SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
  }
}
