package com.example.astroapp.domain.engine

import com.example.astroapp.domain.engine.AstroMath.acosD
import com.example.astroapp.domain.engine.AstroMath.cosD
import com.example.astroapp.domain.engine.AstroMath.norm180
import com.example.astroapp.domain.engine.AstroMath.tanD
import com.example.astroapp.domain.model.AstroLine
import com.example.astroapp.domain.model.City
import com.example.astroapp.domain.model.LineType
import com.example.astroapp.domain.model.NatalChart
import com.example.astroapp.domain.model.TurkeyCities
import kotlin.math.abs

/**
 * Türkiye astrokartografisi. Hatlar yalnızca doğum anına bağlıdır (doğum yerine değil).
 *  - MC/IC: gezegenin gün ortasında/gece yarısında kulminasyon yaptığı boylam.
 *  - ASC/DSC: gezegenin şehrin enleminde doğduğu/battığı boylam (saat açısı ile).
 * Orb = şehrin hatta boylam farkı; km = bu farkın şehrin paralelindeki yaklaşık uzunluğu.
 */
object AstroCartographyEngine {

    const val ORB_LIMIT_DEG = 3.0
    private const val KM_PER_DEG_AT_EQUATOR = 111.32
    private const val MIN_LINES_PER_CITY = 3

    /**
     * Her şehir için orb sınırı içindeki hatları (orb'a göre artan) döndürür.
     * Sınır içinde hiç hat yoksa şehre en yakın 3 hat verilir, böylece liste boş kalmaz.
     */
    fun calculate(chart: NatalChart, cities: List<City> = TurkeyCities.all): List<AstroLine> {
        val sky = Ephemeris.compute(chart.utcDateTime)
        return cities.flatMap { linesForCity(chart, sky, it) }
    }

    private fun linesForCity(chart: NatalChart, sky: SkyState, city: City): List<AstroLine> {
        val kmPerDegree = KM_PER_DEG_AT_EQUATOR * cosD(city.latitude)
        val candidates = mutableListOf<AstroLine>()

        fun add(body: BodyCoords, type: LineType, lineLongitude: Double) {
            val orb = abs(norm180(city.longitude - lineLongitude))
            candidates += AstroLine(
                city = city,
                lineType = type,
                planet = body.point,
                sign = chart.position(body.point).sign,
                orbDegrees = Math.round(orb * 100.0) / 100.0,
                distanceKm = Math.round(orb * kmPerDegree).toInt()
            )
        }

        for (body in sky.bodies) {
            val mcLongitude = norm180(body.rightAscension - sky.gmst)
            add(body, LineType.MC, mcLongitude)
            add(body, LineType.IC, mcLongitude + 180.0)

            val cosH = -tanD(city.latitude) * tanD(body.declination)
            if (abs(cosH) < 1.0) {
                val h0 = acosD(cosH)
                add(body, LineType.ASC, body.rightAscension - h0 - sky.gmst)
                add(body, LineType.DSC, body.rightAscension + h0 - sky.gmst)
            }
        }

        val sorted = candidates.sortedBy { it.orbDegrees }
        return sorted.filter { it.orbDegrees <= ORB_LIMIT_DEG }
            .ifEmpty { sorted.take(MIN_LINES_PER_CITY) }
    }
}
