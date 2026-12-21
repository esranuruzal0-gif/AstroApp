package com.example.astroapp.domain.model

enum class Element(val trName: String) {
    ATES("Ateş"), TOPRAK("Toprak"), HAVA("Hava"), SU("Su")
}

enum class Modality(val trName: String) {
    ONCU("Öncü"), SABIT("Sabit"), DEGISKEN("Değişken")
}

/** Burçlar zodyak sırasıyla; element ordinal % 4, nitelik ordinal % 3 ile bulunur. */
enum class ZodiacSign(val trName: String) {
    KOC("Koç"), BOGA("Boğa"), IKIZLER("İkizler"), YENGEC("Yengeç"),
    ASLAN("Aslan"), BASAK("Başak"), TERAZI("Terazi"), AKREP("Akrep"),
    YAY("Yay"), OGLAK("Oğlak"), KOVA("Kova"), BALIK("Balık");

    val element: Element get() = Element.values()[ordinal % 4]
    val modality: Modality get() = Modality.values()[ordinal % 3]

    companion object {
        /** 0..360 arası ekliptik boylamdan burcu bulur. */
        fun fromLongitude(longitude: Double): ZodiacSign =
            values()[(longitude / 30.0).toInt().coerceIn(0, 11)]
    }
}
