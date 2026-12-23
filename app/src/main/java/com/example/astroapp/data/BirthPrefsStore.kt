package com.example.astroapp.data

import android.content.Context
import com.example.astroapp.domain.data.TurkeyCities
import com.example.astroapp.domain.model.BirthInput
import com.example.astroapp.domain.model.City
import java.time.LocalDate
import java.time.LocalTime

class BirthPrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("astroapp_birth_prefs", Context.MODE_PRIVATE)

    fun save(input: BirthInput) {
        prefs.edit()
            .putString(KEY_DATE, input.date.toString())
            .putString(KEY_TIME, input.time.toString())
            .putString(KEY_CITY, input.city.name)
            .apply()
    }

    fun load(): BirthInput {
        val defaultCity = TurkeyCities.all.firstOrNull { it.name == "Kütahya" }
            ?: TurkeyCities.all.first()
        val cityName = prefs.getString(KEY_CITY, defaultCity.name) ?: defaultCity.name
        val city = TurkeyCities.all.firstOrNull { it.name == cityName } ?: defaultCity

        val date = runCatching {
            LocalDate.parse(prefs.getString(KEY_DATE, "2000-01-01") ?: "2000-01-01")
        }.getOrElse { LocalDate.of(2000, 1, 1) }

        val time = runCatching {
            LocalTime.parse(prefs.getString(KEY_TIME, "15:00") ?: "15:00")
        }.getOrElse { LocalTime.of(15, 0) }

        return BirthInput(date = date, time = time, city = city)
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_DATE = "birth_date"
        private const val KEY_TIME = "birth_time"
        private const val KEY_CITY = "birth_city"
    }
}
