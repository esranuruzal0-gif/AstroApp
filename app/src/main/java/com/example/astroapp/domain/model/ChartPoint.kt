package com.example.astroapp.domain.model

/** Doğum haritasındaki 11 nokta (Yükselen gezegen değildir, haritanın açısıdır). */
enum class ChartPoint(val trName: String) {
    GUNES("Güneş"),
    AY("Ay"),
    YUKSELEN("Yükselen"),
    MERKUR("Merkür"),
    VENUS("Venüs"),
    MARS("Mars"),
    JUPITER("Jüpiter"),
    SATURN("Satürn"),
    URANUS("Uranüs"),
    NEPTUN("Neptün"),
    PLUTON("Plüton");

    /** Gökyüzünde gerçekten bir cisim olan noktalar (Yükselen hariç). */
    val isBody: Boolean get() = this != YUKSELEN

    companion object {
        val bodies: List<ChartPoint> = values().filter { it.isBody }
    }
}
