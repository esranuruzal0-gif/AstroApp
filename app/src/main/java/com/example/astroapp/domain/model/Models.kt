package com.example.astroapp.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Kullanıcı girdisi: yerel (Türkiye) doğum tarihi, saati ve ili. */
data class BirthInput(val date: LocalDate, val time: LocalTime, val city: City)

/**
 * Bir noktanın harita üzerindeki konumu.
 * @property longitude 0..360 mutlak ekliptik boylam
 * @property degree burç içindeki derece, 0.00..29.99
 * @property house 1..12 (Whole Sign ev sistemi)
 */
data class PlanetPosition(
    val point: ChartPoint,
    val longitude: Double,
    val degree: Double,
    val sign: ZodiacSign,
    val house: Int
)

data class NatalChart(
    val input: BirthInput,
    val utcDateTime: LocalDateTime,
    val positions: List<PlanetPosition>,
    val ascendant: Double,
    val midheaven: Double
) {
    fun position(point: ChartPoint): PlanetPosition = positions.first { it.point == point }
}

/** Astrokartografi hattı ve ev karşılığı: MC=10, IC=4, ASC=1, DSC=7. */
enum class LineType(val label: String, val house: Int) {
    MC("MC", 10), IC("IC", 4), ASC("ASC", 1), DSC("DSC", 7)
}

/**
 * Bir şehir için bir gezegen hattı.
 * @property sign gezegenin doğum haritasındaki burcu
 * @property orbDegrees şehrin hatta boylam farkı (derece)
 * @property distanceKm şehrin hatta yaklaşık uzaklığı
 */
data class AstroLine(
    val city: City,
    val lineType: LineType,
    val planet: ChartPoint,
    val sign: ZodiacSign,
    val orbDegrees: Double,
    val distanceKm: Int
)
