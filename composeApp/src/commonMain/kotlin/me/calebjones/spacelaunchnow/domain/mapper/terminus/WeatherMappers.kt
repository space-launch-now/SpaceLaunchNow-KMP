package me.calebjones.spacelaunchnow.domain.mapper.terminus

import kotlinx.datetime.Instant
import me.calebjones.spacelaunchnow.api.terminus.models.SourceEnum
import me.calebjones.spacelaunchnow.api.terminus.models.StateA80Enum
import me.calebjones.spacelaunchnow.api.terminus.models.WeatherHour as TerminusWeatherHour
import me.calebjones.spacelaunchnow.api.terminus.models.WeatherReadingDetailed
import me.calebjones.spacelaunchnow.domain.model.LaunchWeather
import me.calebjones.spacelaunchnow.domain.model.WeatherHour
import me.calebjones.spacelaunchnow.domain.model.WeatherSource
import me.calebjones.spacelaunchnow.domain.model.WeatherState

private fun kotlin.time.Instant.toDatetimeInstant(): Instant =
    Instant.fromEpochMilliseconds(toEpochMilliseconds())

/** The Terminus weather reading of one launch as the domain model. An empty credit link becomes `null`. */
fun WeatherReadingDetailed.toDomain(): LaunchWeather = LaunchWeather(
    state = when (state) {
        StateA80Enum.forecast -> WeatherState.FORECAST
        StateA80Enum.now -> WeatherState.NOW
        StateA80Enum.liftoff -> WeatherState.LIFTOFF
    },
    validTime = validTime.toDatetimeInstant(),
    fetchedAt = fetchedAt.toDatetimeInstant(),
    isDay = isDay,
    temperatureC = temperatureC,
    windSpeedMs = windSpeedMs,
    windGustMs = windGustMs,
    windDirectionDeg = windDirectionDeg,
    cloudCoverPct = cloudCoverPct,
    cloudLowPct = cloudLowPct,
    cloudMidPct = cloudMidPct,
    cloudHighPct = cloudHighPct,
    precipProbabilityPct = precipProbabilityPct,
    weatherCode = weatherCode,
    source = when (source) {
        SourceEnum.model -> WeatherSource.MODEL
        SourceEnum.archive -> WeatherSource.ARCHIVE
    },
    creditText = credit.text,
    creditUrl = credit.url.takeIf { it.isNotBlank() },
    hourly = hourly.map { it.toDomain() }
)

private fun TerminusWeatherHour.toDomain(): WeatherHour = WeatherHour(
    validTime = validTime.toDatetimeInstant(),
    isDay = isDay,
    temperatureC = temperatureC,
    precipProbabilityPct = precipProbabilityPct,
    weatherCode = weatherCode
)
