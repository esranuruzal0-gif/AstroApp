package com.example.astroapp.domain.model

/** Enlem kuzey (+), boylam doğu (+) pozitiftir. */
data class City(val name: String, val latitude: Double, val longitude: Double)

object TurkeyCities {
    val all: List<City> = listOf(
        City("İstanbul", 41.0082, 28.9784),
        City("Ankara", 39.9334, 32.8597),
        City("İzmir", 38.4237, 27.1428),
        City("Bursa", 40.1885, 29.0610),
        City("Antalya", 36.8969, 30.7133),
        City("Konya", 37.8746, 32.4932),
        City("Trabzon", 41.0027, 39.7168),
        City("Kütahya", 39.4242, 29.9833),
        City("Adana", 37.0000, 35.3213),
        City("Gaziantep", 37.0662, 37.3833),
        City("Diyarbakır", 37.9144, 40.2306),
        City("Erzurum", 39.9043, 41.2679),
        City("Samsun", 41.2867, 36.3300),
        City("Eskişehir", 39.7667, 30.5256),
        City("Van", 38.4891, 43.4089),
        City("Edirne", 41.6771, 26.5557)
    )

    fun byName(name: String): City? = all.firstOrNull { it.name == name }
}
