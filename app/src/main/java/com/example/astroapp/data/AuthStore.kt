package com.example.astroapp.data

import android.content.Context
import java.security.MessageDigest

class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("astroapp_auth_prefs", Context.MODE_PRIVATE)

    fun isAuthenticated(): Boolean =
        prefs.getBoolean(KEY_IS_GUEST, false) || !prefs.getString(KEY_ACTIVE_USER, null).isNullOrBlank()

    fun currentUser(): String =
        when {
            prefs.getBoolean(KEY_IS_GUEST, false) -> "Misafir"
            else -> prefs.getString(KEY_ACTIVE_USER, null) ?: "Misafir"
        }

    fun register(name: String, email: String, password: String): Result<String> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Ad soyad en az 2 karakter olmali."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Gecerli bir e-posta girin."))
        }
        if (password.length < 4) return Result.failure(IllegalArgumentException("Sifre en az 4 karakter olmali."))

        val users = prefs.getStringSet(KEY_USERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (users.any { it.startsWith("$cleanEmail:") }) {
            return Result.failure(IllegalArgumentException("Bu e-posta zaten kayitli."))
        }

        val hash = sha256(password)
        users.add("$cleanEmail:$hash:$cleanName")
        prefs.edit()
            .putStringSet(KEY_USERS, users)
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_USER, cleanName)
            .apply()
        return Result.success("Kayit basarili.")
    }

    fun login(email: String, password: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("E-posta ve sifre zorunlu."))
        }

        val hash = sha256(password)
        val users = prefs.getStringSet(KEY_USERS, emptySet()) ?: emptySet()
        val matched = users.firstOrNull { entry ->
            val parts = entry.split(":", limit = 3)
            parts.size == 3 && parts[0] == cleanEmail && parts[1] == hash
        } ?: return Result.failure(IllegalArgumentException("E-posta veya sifre hatali."))

        val displayName = matched.split(":", limit = 3)[2]
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_USER, displayName)
            .apply()
        return Result.success("Giris basarili.")
    }

    fun continueAsGuest() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, true)
            .remove(KEY_ACTIVE_USER)
            .apply()
    }

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, false)
            .remove(KEY_ACTIVE_USER)
            .apply()
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_USERS = "users"
        private const val KEY_ACTIVE_USER = "active_user"
        private const val KEY_IS_GUEST = "is_guest"
    }
}
