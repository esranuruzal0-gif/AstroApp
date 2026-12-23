package com.example.astroapp.data

import android.content.Context
import com.example.astroapp.domain.model.PlanetPosition
import org.json.JSONObject
import java.util.Locale

data class AstroAnalysisOutput(
    val title: String,
    val subtitle: String,
    val whatItIs: String,
    val houseEffect: String,
    val rulerSummary: String,
    val meaning: String,
    val guidanceSteps: List<String>
)

class AstroKnowledgeRepository(private val context: Context) {

    private val rootJson: JSONObject by lazy {
        val raw = context.assets.open("astro_knowledge.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        JSONObject(raw)
    }

    fun buildAngleAnalysis(
        angleCode: String,
        cityName: String,
        positions: List<PlanetPosition>
    ): AstroAnalysisOutput {
        val anglesObj = rootJson.optJSONObject("angles")
        val signsObj = rootJson.optJSONObject("signs")
        val angleObj = anglesObj?.optJSONObject(angleCode.uppercase(Locale.ROOT))

        val house = angleObj?.optInt("house", 1) ?: 1
        val title = angleObj?.optString("title", "$angleCode Hattı") ?: "$angleCode Hattı"
        val houseTheme = angleObj?.optString("houseTheme", "$house. Ev") ?: "$house. Ev"
        val meaning = angleObj?.optString("meaning", "") ?: ""
        val turkeyGuide = angleObj?.optString("turkeyGuide", "") ?: ""

        val matchedPos = positions.firstOrNull { it.house == house } ?: positions.firstOrNull()
        val signName = matchedPos?.sign?.name
            ?: (angleObj?.optString("rulerSignDefault", "Oğlak") ?: "Oğlak")
        val signObj = signsObj?.optJSONObject(signName)
        val rulerPlanet = signObj?.optString("ruler")
            ?: (angleObj?.optString("rulerPlanetDefault", "Satürn") ?: "Satürn")
        val signTheme = signObj?.optString("theme", "") ?: ""

        return AstroAnalysisOutput(
            title = title,
            subtitle = "$cityName • $house. Ev • Yönetici: $signName ($rulerPlanet)",
            whatItIs = meaning,
            houseEffect = "Haritanda $houseTheme hattını etkiler.",
            rulerSummary = "Yönetici burç: $signName • Yönetici gezegen: $rulerPlanet",
            meaning = if (turkeyGuide.isNotBlank()) turkeyGuide else meaning,
            guidanceSteps = emptyList()
        )
    }

    fun buildPlanetAnalysis(
        planetCode: String,
        nearestCitiesText: String,
        longitude: Double,
        positions: List<PlanetPosition>
    ): AstroAnalysisOutput {
        val code = planetCode.uppercase(Locale.ROOT)
        val planetsObj = rootJson.optJSONObject("planets")
        val signsObj = rootJson.optJSONObject("signs")
        val pObj = planetsObj?.optJSONObject(code)

        val pos = positions.firstOrNull { shortCode(it.point.name) == code }
        val house = pos?.house ?: 1
        val signName = pos?.sign?.name ?: "Koç"

        val signObj = signsObj?.optJSONObject(signName)
        val rulerPlanet = signObj?.optString("ruler", "Mars") ?: "Mars"
        val signTheme = signObj?.optString("theme", "") ?: ""

        val houseTheme = when (house) {
            10, 9, 11 -> "10. Ev (Kariyer & Görünürlük)"
            4, 3, 5 -> "4. Ev (Ev, Aile & Kökler)"
            1, 12, 2 -> "1. Ev (Kimlik & İlk İzlenim)"
            else -> "7. Ev (İlişkiler & Ortaklıklar)"
        }

        val name = pObj?.optString("name", code) ?: code
        val meaning = pObj?.optString("meaning", "Astrolojik vurgu hattı.") ?: "Astrolojik vurgu hattı."
        val rawTemplate = pObj?.optString(
            "effectTemplate",
            "Doğum haritanda {sign} burcunda ve {house}. evde yer alır."
        ) ?: ""

        val effectText = rawTemplate
            .replace("{sign}", signName)
            .replace("{house}", house.toString())
            .replace("{rulerSign}", signName)
            .replace("{rulerPlanet}", rulerPlanet)
            .replace("{houseTheme}", houseTheme)

        return AstroAnalysisOutput(
            title = "$name ($code) Hattı",
            subtitle = "Yakın şehirler: $nearestCitiesText • ${String.format(Locale.US, "%.2f", longitude)}°D",
            whatItIs = meaning,
            houseEffect = effectText,
            rulerSummary = "Yönetici burç: $signName • Yönetici gezegen: $rulerPlanet${if (signTheme.isNotBlank()) " ($signTheme)" else ""}",
            meaning = "Bu hat $nearestCitiesText civarında hissedildiğinde $houseTheme temasını görünür kılar.",
            guidanceSteps = emptyList()
        )
    }

    private fun shortCode(name: String): String {
        val n = name.lowercase(Locale("tr", "TR"))
            .replace('ç', 'c').replace('ğ', 'g').replace('ı', 'i')
            .replace('ö', 'o').replace('ş', 's').replace('ü', 'u')
        return when {
            n.contains("gunes") || n.contains("sun") -> "SUN"
            n.contains("ay") || n.contains("moon") -> "MOON"
            n.contains("merkur") -> "MER"
            n.contains("venus") -> "VEN"
            n.contains("mars") -> "MARS"
            n.contains("jupiter") -> "JUP"
            n.contains("saturn") -> "SAT"
            n.contains("uranus") -> "URA"
            n.contains("neptun") -> "NEP"
            n.contains("pluton") -> "PLU"
            else -> name.take(3).uppercase(Locale.ROOT)
        }
    }
}
