package com.example.astroapp.domain.engine

import com.example.astroapp.domain.model.PlanetPosition

object InterpretationEngine {

    private val signTraits = mapOf(
        "Koç" to "cesur, başlatıcı ve doğrudan bir enerji",
        "Boğa" to "sabırlı, güven arayan ve somut adımlar atan bir yapı",
        "İkizler" to "meraklı, iletişim odaklı ve hızlı düşünen bir zihin",
        "Yengeç" to "duygusal, koruyucu ve sezgisel bir tutum",
        "Aslan" to "yaratıcı, görünür olmayı seven ve cömert bir ifade",
        "Başak" to "analitik, düzenli ve detaylara önem veren bir yaklaşım",
        "Terazi" to "uyum arayan, estetik ve ilişkiler odaklı bir denge",
        "Akrep" to "derin, dönüştürücü ve yoğun bir kararlılık",
        "Yay" to "keşifçi, iyimser ve geniş perspektifli bir bakış",
        "Oğlak" to "disiplinli, hedef odaklı ve sorumluluk sahibi bir duruş",
        "Kova" to "yenilikçi, özgün ve toplumsal farkındalığı yüksek bir tavır",
        "Balık" to "hayal gücü güçlü, empatik ve akışa açık bir duyarlılık"
    )

    private val houseThemes = mapOf(
        1 to "benlik, dış görünüş ve hayata yaklaşım",
        2 to "maddi kaynaklar, öz değer ve sahip olunanlar",
        3 to "iletişim, yakın çevre ve kısa yolculuklar",
        4 to "ev, aile ve duygusal kökler",
        5 to "yaratıcılık, aşk ve keyif alanları",
        6 to "günlük rutinler, çalışma düzeni ve sağlık",
        7 to "ikili ilişkiler, ortaklıklar ve evlilik",
        8 to "dönüşüm, kriz yönetimi ve ortak kaynaklar",
        9 to "yükseköğrenim, uzak yolculuklar ve yaşam felsefesi",
        10 to "kariyer, toplumsal statü ve uzun vadeli hedefler",
        11 to "arkadaş çevreleri, gruplar ve gelecek idealleri",
        12 to "bilinçaltı, içe dönüş ve ruhsal konular"
    )

    fun interpret(pointName: String, signName: String, house: Int): String {
        val trait = signTraits[signName] ?: "özgün bir nitelik"
        val theme = houseThemes[house] ?: "hayatın önemli bir alanı"
        return "$pointName konumun $signName burcunda ($house. ev) yer alıyor. " +
            "Bu yerleşim $theme alanında $trait sergilediğini gösterir."
    }

    fun formatDegree(degree: Double): String = "%.2f°".format(degree)

    fun buildSummary(position: PlanetPosition): String {
        val pointName = position.point.name
        val signName = position.sign.name
        return interpret(pointName, signName, position.house)
    }
}
