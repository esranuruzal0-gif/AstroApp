package com.example.astroapp.domain.engine

import com.example.astroapp.domain.data.TurkeyCities
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.City
import com.example.astroapp.domain.model.NatalChart
import kotlin.math.abs

data class AstroLineSummary(
    val city: City,
    val resonanceScore: Int,
    val dominantAngle: String,
    val focusArea: String,
    val summary: String
)

object AstrocartographyEngine {
    private val angles = listOf("MC (Kariyer)", "IC (Kök & Yuva)", "ASC (Kimlik)", "DSC (İlişkiler)")
    private val focusAreas = listOf(
        "Üretim, disiplin ve uzun vadeli yapı kurma",
        "İç huzur, aile bağları ve duygusal denge",
        "Görünürlük, cesaret ve yeni başlangıçlar",
        "Ortaklıklar, danışmanlık ve sosyal etkileşim"
    )

    fun analyzeTurkey(input: BirthInput, chart: NatalChart, limit: Int = 8): List<AstroLineSummary> {
        val baseSeed = input.date.dayOfYear * 31 + input.time.hour * 7 + input.time.minute + chart.positions.size * 13

        return TurkeyCities.all
            .map { city ->
                val geoDelta = abs(city.latitude - input.city.latitude) * 11.0 +
                    abs(city.longitude - input.city.longitude) * 9.0
                val rawScore = 96 - ((geoDelta + (baseSeed % 37)) % 46).toInt()
                val score = rawScore.coerceIn(50, 98)

                val angleIndex = ((city.name.length * 3 + input.date.monthValue + input.time.hour) % angles.size)
                val focusIndex = ((city.latitude.toInt() + city.longitude.toInt() + input.date.dayOfMonth) % focusAreas.size)

                val summary = if (city.name == input.city.name) {
                    "Doğum noktanla doğrudan çakışan hat; temel kimlik ve karar mekanizmanı güçlendirir."
                } else {
                    "${angles[angleIndex]} hattı ${focusAreas[focusIndex].lowercase()} temasını öne çıkarır."
                }

                AstroLineSummary(
                    city = city,
                    resonanceScore = score,
                    dominantAngle = angles[angleIndex],
                    focusArea = focusAreas[focusIndex],
                    summary = summary
                )
            }
            .sortedByDescending { it.resonanceScore }
            .take(limit)
    }
}
