package com.example.astroapp.domain.engine

import com.example.astroapp.domain.engine.AstroMath.atan2D
import com.example.astroapp.domain.engine.AstroMath.cosD
import com.example.astroapp.domain.engine.AstroMath.norm360
import com.example.astroapp.domain.engine.AstroMath.rad
import com.example.astroapp.domain.engine.AstroMath.sinD
import com.example.astroapp.domain.engine.AstroMath.tanD
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.ChartPoint
import com.example.astroapp.domain.model.NatalChart
import com.example.astroapp.domain.model.PlanetPosition
import com.example.astroapp.domain.model.ZodiacSign
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Doğum haritası: aynı girdi her zaman aynı sonucu üretir.
 * Ev sistemi: Whole Sign (1. ev = Yükselen burcunun tamamı).
 * Saat dilimi: Türkiye için sabit UTC+3 varsayımı.
 */
object NatalChartEngine {

    const val TURKEY_UTC_OFFSET_HOURS = 3L

    fun calculate(input: BirthInput): NatalChart {
        val utc = LocalDateTime.of(input.date, input.time).minusHours(TURKEY_UTC_OFFSET_HOURS)
        val sky = Ephemeris.compute(utc)

        val eps = rad(sky.obliquity)
        val ramc = norm360(sky.gmst + input.city.longitude)
        val mc = atan2D(sinD(ramc), cosD(ramc) * cos(eps))
        val asc = atan2D(
            cosD(ramc),
            -(sinD(ramc) * cos(eps) + tanD(input.city.latitude) * sin(eps))
        )
        val ascSignIndex = ZodiacSign.fromLongitude(asc).ordinal

        val longitudes = sky.bodies.associate { it.point to it.eclipticLon } +
            (ChartPoint.YUKSELEN to asc)

        val positions = ChartPoint.values().map { point ->
            val lon = longitudes.getValue(point)
            val sign = ZodiacSign.fromLongitude(lon)
            PlanetPosition(
                point = point,
                longitude = lon,
                degree = degreeInSign(lon),
                sign = sign,
                house = (sign.ordinal - ascSignIndex + 12) % 12 + 1
            )
        }
        return NatalChart(input, utc, positions, asc, mc)
    }

    /** Burç içi derece, iki ondalığa kırpılır: 0.00..29.99 (30.00 asla çıkmaz). */
    internal fun degreeInSign(longitude: Double): Double {
        val inSign = longitude % 30.0
        return (floor(inSign * 100.0) / 100.0).coerceIn(0.0, 29.99)
    }
}
