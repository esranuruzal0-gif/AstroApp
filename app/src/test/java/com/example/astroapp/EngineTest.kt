package com.example.astroapp

import com.example.astroapp.domain.engine.AstroCartographyEngine
import com.example.astroapp.domain.engine.NatalChartEngine
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.ChartPoint
import com.example.astroapp.domain.model.City
import com.example.astroapp.domain.model.LineType
import com.example.astroapp.domain.model.TurkeyCities
import com.example.astroapp.domain.model.ZodiacSign
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {

    // 01.01.2000 15:00 (UTC+3) = J2000.0 anı (12:00 UT)
    private val sample = BirthInput(LocalDate.of(2000, 1, 1), LocalTime.of(15, 0), TurkeyCities.all.first())

    @Test
    fun planetsMatchJ2000Reference() {
        val c = NatalChartEngine.calculate(sample)
        assertEquals(280.38, c.position(ChartPoint.GUNES).longitude, 0.1)
        assertEquals(ZodiacSign.OGLAK, c.position(ChartPoint.GUNES).sign)
        assertEquals(223.35, c.position(ChartPoint.AY).longitude, 0.5)
        assertEquals(25.27, c.position(ChartPoint.JUPITER).longitude, 0.3)
        assertEquals(40.38, c.position(ChartPoint.SATURN).longitude, 0.3)
        assertEquals(251.46, c.position(ChartPoint.PLUTON).longitude, 0.3)
    }

    @Test
    fun ascendantForIstanbul() {
        val c = NatalChartEngine.calculate(sample)
        assertEquals(350.09, c.ascendant, 0.2)
        assertEquals(ZodiacSign.BALIK, c.position(ChartPoint.YUKSELEN).sign)
        assertEquals(1, c.position(ChartPoint.YUKSELEN).house)
    }

    @Test
    fun sameInputGivesSameResult() {
        assertEquals(NatalChartEngine.calculate(sample), NatalChartEngine.calculate(sample))
    }

    @Test
    fun degreesAndHousesStayInRange() {
        val c = NatalChartEngine.calculate(sample)
        assertEquals(11, c.positions.size)
        c.positions.forEach {
            assertTrue(it.degree in 0.0..29.99)
            assertTrue(it.house in 1..12)
        }
    }

    @Test
    fun sunMcLineIsAtExpectedLongitude() {
        val chart = NatalChartEngine.calculate(sample)
        val city = City("Test", 41.0, 0.83) // J2000 anında Güneş MC hattı ~0.83°D
        val line = AstroCartographyEngine.calculate(chart, listOf(city))
            .first { it.planet == ChartPoint.GUNES && it.lineType == LineType.MC }
        assertEquals(0.0, line.orbDegrees, 0.1)
    }

    @Test
    fun everyCityGetsAtLeastOneLine() {
        val chart = NatalChartEngine.calculate(sample)
        val byCity = AstroCartographyEngine.calculate(chart).groupBy { it.city }
        assertEquals(TurkeyCities.all.size, byCity.size)
        byCity.values.forEach { assertTrue(it.isNotEmpty()) }
    }
}
