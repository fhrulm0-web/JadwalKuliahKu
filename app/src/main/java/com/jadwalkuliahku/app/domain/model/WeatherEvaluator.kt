package com.jadwalkuliahku.app.domain.model

enum class AlertLevel { AMAN, WASPADA, BAHAYA }

data class WeatherAssessment(
    val level: AlertLevel,
    val title: String,
    val description: String,
    val badgeText: String
)

object WeatherEvaluator {

    const val PRECIP_PROB_WASPADA = 40
    const val PRECIP_PROB_BAHAYA = 70
    const val PRECIP_MM_WASPADA = 0.5
    const val PRECIP_MM_BAHAYA = 5.0
    const val WIND_KMH_WASPADA = 25.0
    const val WIND_KMH_BAHAYA = 40.0

    val SEVERE_WEATHER_CODES = setOf(65, 82, 95, 96, 99)
    val RAIN_WEATHER_CODES = setOf(51, 53, 55, 56, 57, 61, 63, 66, 67, 80, 81)

    fun evaluateCurrent(
        tempC: Double,
        weatherCode: Int,
        windKmh: Double,
        precipitationMm: Double,
        precipitationProb: Int = 0
    ): WeatherAssessment {
        val isSevereRain = weatherCode in SEVERE_WEATHER_CODES ||
            precipitationMm >= PRECIP_MM_BAHAYA ||
            precipitationProb >= PRECIP_PROB_BAHAYA
        val isSevereWind = windKmh >= WIND_KMH_BAHAYA
        val isRainOrDrizzle = precipitationMm >= PRECIP_MM_WASPADA ||
            precipitationProb in PRECIP_PROB_WASPADA..<PRECIP_PROB_BAHAYA ||
            (weatherCode in RAIN_WEATHER_CODES && (precipitationMm > 0.0 || precipitationProb >= PRECIP_PROB_WASPADA))
        val isWindy = windKmh in WIND_KMH_WASPADA..<WIND_KMH_BAHAYA

        val triggers = mutableListOf<String>()
        if (isSevereRain) {
            triggers.add("hujan lebat/badai")
        } else if (isRainOrDrizzle) {
            triggers.add("gerimis/hujan ringan")
        }
        if (isSevereWind || isWindy) {
            triggers.add("berangin")
        }

        val level = when {
            isSevereRain || isSevereWind -> AlertLevel.BAHAYA
            triggers.isNotEmpty() -> AlertLevel.WASPADA
            else -> AlertLevel.AMAN
        }

        val conditionText = if (triggers.isEmpty()) {
            "Cerah/berawan"
        } else {
            "Berpotensi ${triggers.joinToString(" & ")}"
        }

        val advice = if (isRainOrDrizzle || isSevereRain) " Siapkan payung/jas hujan." else ""
        val windText = if (windKmh > 0.0) ", angin ${windKmh.toInt()} km/j" else ""

        val title = when (level) {
            AlertLevel.BAHAYA -> "Peringatan Cuaca Ekstrem"
            AlertLevel.WASPADA -> "Waspada Cuaca Hari Ini"
            AlertLevel.AMAN -> "Cuaca Kondusif"
        }

        return WeatherAssessment(
            level = level,
            title = title,
            description = "$conditionText (${tempC.toInt()}°C$windText).$advice",
            badgeText = level.name
        )
    }

    fun evaluateHourlyClass(
        tempC: Double,
        precipProb: Int,
        weatherCode: Int,
        windKmh: Double
    ): WeatherAssessment {
        val isHeavy = precipProb >= PRECIP_PROB_BAHAYA || weatherCode in SEVERE_WEATHER_CODES || windKmh >= WIND_KMH_BAHAYA
        val isWaspada = precipProb in PRECIP_PROB_WASPADA..<PRECIP_PROB_BAHAYA ||
            (weatherCode in RAIN_WEATHER_CODES && precipProb >= PRECIP_PROB_WASPADA) ||
            (windKmh in WIND_KMH_WASPADA..<WIND_KMH_BAHAYA)

        val level = when {
            isHeavy -> AlertLevel.BAHAYA
            isWaspada -> AlertLevel.WASPADA
            else -> AlertLevel.AMAN
        }

        val label = when (level) {
            AlertLevel.BAHAYA -> "Bahaya"
            AlertLevel.WASPADA -> "Waspada"
            AlertLevel.AMAN -> "Aman"
        }

        return WeatherAssessment(
            level = level,
            title = label,
            description = "${tempC.toInt()}°C • $precipProb% Hujan",
            badgeText = "$label • ${tempC.toInt()}°C • $precipProb% Hujan"
        )
    }
}
