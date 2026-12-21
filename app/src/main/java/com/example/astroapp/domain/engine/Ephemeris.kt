package com.example.astroapp.domain.engine

import com.example.astroapp.domain.engine.AstroMath.atan2D
import com.example.astroapp.domain.engine.AstroMath.cosD
import com.example.astroapp.domain.engine.AstroMath.deg
import com.example.astroapp.domain.engine.AstroMath.norm360
import com.example.astroapp.domain.engine.AstroMath.rad
import com.example.astroapp.domain.engine.AstroMath.sinD
import com.example.astroapp.domain.model.ChartPoint
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Bir cismin gökyüzündeki konumu (derece cinsinden, geosentrik). */
data class BodyCoords(
    val point: ChartPoint,
    val eclipticLon: Double,
    val eclipticLat: Double,
    val rightAscension: Double,
    val declination: Double
)

/** Belirli bir anın gökyüzü: JD, ekliptik eğikliği, GMST ve cisimler. */
data class SkyState(
    val julianDay: Double,
    val obliquity: Double,
    val gmst: Double,
    val bodies: List<BodyCoords>
)

/**
 * Harici API kullanmayan, deterministik analitik efemeris.
 * Yöntem: Paul Schlyter'in "How to compute planetary positions" yörünge elemanları
 * (1800-2100 arası). Tipik hata: Güneş/iç gezegenler ~1', Ay ~0.3°, dış gezegenler ~1'-2'.
 * Konumlar tarihin ekinoksuna göre (tropikal zodyak) verilir.
 */
object Ephemeris {

    /** 1999-12-31 00:00 UT'nin Jülyen günü (Schlyter'in d=0 noktası). */
    private const val JD_EPOCH = 2451543.5

    fun compute(utc: LocalDateTime): SkyState {
        val jd = julianDay(utc)
        val d = jd - JD_EPOCH
        val eps = 23.4393 - 3.563E-7 * d
        val gmst = norm360(280.46061837 + 360.98564736629 * (jd - 2451545.0))
        val sun = orbitVector(elements(ChartPoint.GUNES, d))

        val bodies = ChartPoint.bodies.map { p ->
            val geo = when (p) {
                ChartPoint.GUNES -> sun
                ChartPoint.AY -> moonVector(d)
                else -> heliocentric(p, d) + sun
            }
            toCoords(p, geo, eps)
        }
        return SkyState(jd, eps, gmst, bodies)
    }

    fun julianDay(t: LocalDateTime): Double {
        var y = t.year
        var m = t.monthValue
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        val dayFraction = t.dayOfMonth + (t.hour + t.minute / 60.0 + t.second / 3600.0) / 24.0
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + dayFraction + b - 1524.5
    }

    // ---------------------------------------------------------------- iç yapı

    private class Vec(val x: Double, val y: Double, val z: Double) {
        operator fun plus(o: Vec) = Vec(x + o.x, y + o.y, z + o.z)
        val length: Double get() = sqrt(x * x + y * y + z * z)
    }

    private class Elements(
        val n: Double, val i: Double, val w: Double,
        val a: Double, val e: Double, val m: Double
    )

    private fun spherical(lon: Double, lat: Double, r: Double) = Vec(
        r * cosD(lat) * cosD(lon),
        r * cosD(lat) * sinD(lon),
        r * sinD(lat)
    )

    private fun elements(p: ChartPoint, d: Double): Elements = when (p) {
        ChartPoint.GUNES -> Elements(
            0.0, 0.0, 282.9404 + 4.70935E-5 * d, 1.0,
            0.016709 - 1.151E-9 * d, norm360(356.0470 + 0.9856002585 * d)
        )
        ChartPoint.AY -> Elements(
            125.1228 - 0.0529538083 * d, 5.1454, 318.0634 + 0.1643573223 * d, 60.2666,
            0.054900, norm360(115.3654 + 13.0649929509 * d)
        )
        ChartPoint.MERKUR -> Elements(
            48.3313 + 3.24587E-5 * d, 7.0047 + 5.00E-8 * d, 29.1241 + 1.01444E-5 * d, 0.387098,
            0.205635 + 5.59E-10 * d, norm360(168.6562 + 4.0923344368 * d)
        )
        ChartPoint.VENUS -> Elements(
            76.6799 + 2.46590E-5 * d, 3.3946 + 2.75E-8 * d, 54.8910 + 1.38374E-5 * d, 0.723330,
            0.006773 - 1.302E-9 * d, norm360(48.0052 + 1.6021302244 * d)
        )
        ChartPoint.MARS -> Elements(
            49.5574 + 2.11081E-5 * d, 1.8497 - 1.78E-8 * d, 286.5016 + 2.92961E-5 * d, 1.523688,
            0.093405 + 2.516E-9 * d, norm360(18.6021 + 0.5240207766 * d)
        )
        ChartPoint.JUPITER -> Elements(
            100.4542 + 2.76854E-5 * d, 1.3030 - 1.557E-7 * d, 273.8777 + 1.64505E-5 * d, 5.20256,
            0.048498 + 4.469E-9 * d, norm360(19.8950 + 0.0830853001 * d)
        )
        ChartPoint.SATURN -> Elements(
            113.6634 + 2.38980E-5 * d, 2.4886 - 1.081E-7 * d, 339.3939 + 2.97661E-5 * d, 9.55475,
            0.055546 - 9.499E-9 * d, norm360(316.9670 + 0.0334442282 * d)
        )
        ChartPoint.URANUS -> Elements(
            74.0005 + 1.3978E-5 * d, 0.7733 + 1.9E-8 * d, 96.6612 + 3.0565E-5 * d,
            19.18171 - 1.55E-8 * d, 0.047318 + 7.45E-9 * d, norm360(142.5905 + 0.011725806 * d)
        )
        ChartPoint.NEPTUN -> Elements(
            131.7806 + 3.0173E-5 * d, 1.7700 - 2.55E-7 * d, 272.8461 - 6.027E-6 * d,
            30.05826 + 3.313E-8 * d, 0.008606 + 2.15E-9 * d, norm360(260.2471 + 0.005995147 * d)
        )
        else -> throw IllegalArgumentException("Yörünge elemanı yok: $p")
    }

    /** Kepler denklemini Newton yöntemiyle çözer (radyan). */
    private fun eccentricAnomaly(meanAnomalyDeg: Double, e: Double): Double {
        val m = rad(meanAnomalyDeg)
        var ea = m + e * sin(m) * (1.0 + e * cos(m))
        for (k in 0 until 50) {
            val delta = (ea - e * sin(ea) - m) / (1.0 - e * cos(ea))
            ea -= delta
            if (abs(delta) < 1e-12) break
        }
        return ea
    }

    /** Yörünge elemanlarından ekliptik kartezyen vektör (merkez gövdeye göre). */
    private fun orbitVector(el: Elements): Vec {
        val ea = eccentricAnomaly(el.m, el.e)
        val xv = el.a * (cos(ea) - el.e)
        val yv = el.a * sqrt(1.0 - el.e * el.e) * sin(ea)
        val v = atan2(yv, xv)
        val r = hypot(xv, yv)
        val vw = v + rad(el.w)
        val n = rad(el.n)
        val i = rad(el.i)
        return Vec(
            r * (cos(n) * cos(vw) - sin(n) * sin(vw) * cos(i)),
            r * (sin(n) * cos(vw) + cos(n) * sin(vw) * cos(i)),
            r * sin(vw) * sin(i)
        )
    }

    /** Heliosentrik vektör; Jüpiter/Satürn/Uranüs için karşılıklı çekim düzeltmesi dahil. */
    private fun heliocentric(p: ChartPoint, d: Double): Vec {
        if (p == ChartPoint.PLUTON) return plutoVector(d)
        val v = orbitVector(elements(p, d))
        if (p != ChartPoint.JUPITER && p != ChartPoint.SATURN && p != ChartPoint.URANUS) return v

        val mj = elements(ChartPoint.JUPITER, d).m
        val ms = elements(ChartPoint.SATURN, d).m
        val mu = elements(ChartPoint.URANUS, d).m
        val perturbation = when (p) {
            ChartPoint.JUPITER ->
                -0.332 * sinD(2 * mj - 5 * ms - 67.6) - 0.056 * sinD(2 * mj - 2 * ms + 21) +
                    0.042 * sinD(3 * mj - 5 * ms + 21) - 0.036 * sinD(mj - 2 * ms) +
                    0.022 * cosD(mj - ms) + 0.023 * sinD(2 * mj - 3 * ms + 52) -
                    0.016 * sinD(mj - 5 * ms - 69)
            ChartPoint.SATURN ->
                0.812 * sinD(2 * mj - 5 * ms - 67.6) - 0.229 * cosD(2 * mj - 4 * ms - 2) +
                    0.119 * sinD(mj - 2 * ms - 3) + 0.046 * sinD(2 * mj - 6 * ms - 69) +
                    0.014 * sinD(mj - 3 * ms + 32)
            else ->
                0.040 * sinD(ms - mu + 6) + 0.035 * sinD(ms - 2 * mu + 33) -
                    0.015 * sinD(mj - mu + 20)
        }
        val r = v.length
        val lon = atan2D(v.y, v.x) + perturbation
        val lat = deg(asin(v.z / r))
        return spherical(lon, lat, r)
    }

    /** Ay: geosentrik yörünge + ana periyodik düzeltmeler (boylam ve enlem). */
    private fun moonVector(d: Double): Vec {
        val moon = elements(ChartPoint.AY, d)
        val sun = elements(ChartPoint.GUNES, d)
        val v = orbitVector(moon)
        val ms = sun.m
        val mm = moon.m
        val ls = ms + sun.w
        val lm = mm + moon.w + moon.n
        val dd = lm - ls
        val f = lm - moon.n

        val lonCorr =
            -1.274 * sinD(mm - 2 * dd) + 0.658 * sinD(2 * dd) - 0.186 * sinD(ms) -
                0.059 * sinD(2 * mm - 2 * dd) - 0.057 * sinD(mm - 2 * dd + ms) +
                0.053 * sinD(mm + 2 * dd) + 0.046 * sinD(2 * dd - ms) + 0.041 * sinD(mm - ms) -
                0.035 * sinD(dd) - 0.031 * sinD(mm + ms) - 0.015 * sinD(2 * f - 2 * dd) +
                0.011 * sinD(mm - 4 * dd)
        val latCorr =
            -0.173 * sinD(f - 2 * dd) - 0.055 * sinD(mm - f - 2 * dd) -
                0.046 * sinD(mm + f - 2 * dd) + 0.033 * sinD(f + 2 * dd) +
                0.017 * sinD(2 * mm + f)

        val r = v.length
        return spherical(atan2D(v.y, v.x) + lonCorr, deg(asin(v.z / r)) + latCorr, r)
    }

    /** Plüton: 1800-2100 için periyodik terim yaklaşımı (heliosentrik). */
    private fun plutoVector(d: Double): Vec {
        val s = 50.03 + 0.033459652 * d
        val p = 238.95 + 0.003968789 * d
        val lon = 238.9508 + 0.00400703 * d -
            19.799 * sinD(p) + 19.848 * cosD(p) + 0.897 * sinD(2 * p) - 4.956 * cosD(2 * p) +
            0.610 * sinD(3 * p) + 1.211 * cosD(3 * p) - 0.341 * sinD(4 * p) - 0.190 * cosD(4 * p) +
            0.128 * sinD(5 * p) - 0.034 * cosD(5 * p) - 0.038 * sinD(6 * p) + 0.031 * cosD(6 * p) +
            0.020 * sinD(s - p) - 0.010 * cosD(s - p)
        val lat = -3.9082 -
            5.453 * sinD(p) - 14.975 * cosD(p) + 3.527 * sinD(2 * p) + 1.673 * cosD(2 * p) -
            1.051 * sinD(3 * p) + 0.328 * cosD(3 * p) + 0.179 * sinD(4 * p) - 0.292 * cosD(4 * p) +
            0.019 * sinD(5 * p) + 0.100 * cosD(5 * p) - 0.031 * sinD(6 * p) - 0.026 * cosD(6 * p) +
            0.011 * cosD(s - p)
        val r = 40.72 +
            6.68 * sinD(p) + 6.90 * cosD(p) - 1.18 * sinD(2 * p) - 0.03 * cosD(2 * p) +
            0.15 * sinD(3 * p) - 0.14 * cosD(3 * p)
        return spherical(lon, lat, r)
    }

    /** Geosentrik ekliptik vektörden boylam/enlem ve ekvatoral (RA, Dec) koordinatları. */
    private fun toCoords(p: ChartPoint, v: Vec, eps: Double): BodyCoords {
        val lon = atan2D(v.y, v.x)
        val lat = deg(atan2(v.z, hypot(v.x, v.y)))
        val e = rad(eps)
        val lr = rad(lon)
        val br = rad(lat)
        val ra = atan2D(sin(lr) * cos(e) - tan(br) * sin(e), cos(lr))
        val dec = deg(asin(sin(br) * cos(e) + cos(br) * sin(e) * sin(lr)))
        return BodyCoords(p, lon, lat, ra, dec)
    }
}
