package com.example.astroapp.data

import android.content.Context
import java.security.MessageDigest

class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("astroapp_auth_prefs", Context.MODE_PRIVATE)

    fun isAuthenticated(): Boolean =
        prefs.getBoolean(KEY_IS_GUEST, false) || !prefs.getString(KEY_ACTIVE_USER, null).isNullOrBlank()

    fun isGuest(): Boolean =
        prefs.getBoolean(KEY_IS_GUEST, false) || prefs.getString(KEY_ACTIVE_USER, null).isNullOrBlank()

    fun isPremium(): Boolean =
        prefs.getBoolean(KEY_IS_PREMIUM, false)

    fun unlockPremiumDemo() {
        prefs.edit().putBoolean(KEY_IS_PREMIUM, true).apply()
    }

    fun clearPremium() {
        prefs.edit().putBoolean(KEY_IS_PREMIUM, false).apply()
    }

    fun hasPendingRegistrationConfirmation(): Boolean =
        prefs.getBoolean(KEY_PENDING_REG_CONFIRMATION, false)

    fun consumeRegistrationConfirmation() {
        prefs.edit().putBoolean(KEY_PENDING_REG_CONFIRMATION, false).apply()
    }

    fun currentUser(): String =
        when {
            prefs.getBoolean(KEY_IS_GUEST, false) -> "Misafir"
            else -> prefs.getString(KEY_ACTIVE_USER, null) ?: "Misafir"
        }

    fun register(name: String, email: String, password: String): Result<String> {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Ad soyad en az 2 karakter olmalı."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return Result.failure(IllegalArgumentException("Geçerli bir e-posta girin."))
        }
        if (password.length < 4) return Result.failure(IllegalArgumentException("Şifre en az 4 karakter olmalı."))

        val users = prefs.getStringSet(KEY_USERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (users.any { it.startsWith("$cleanEmail:") }) {
            return Result.failure(IllegalArgumentException("Bu e-posta zaten kayıtlı."))
        }

        val hash = sha256(password)
        users.add("$cleanEmail:$hash:$cleanName")
        prefs.edit()
            .putStringSet(KEY_USERS, users)
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_USER, cleanName)
            .putBoolean(KEY_PENDING_REG_CONFIRMATION, true)
            .apply()
        return Result.success("Kayıt başarıyla tamamlandı")
    }

    fun login(email: String, password: String): Result<String> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("E-posta ve şifre zorunlu."))
        }

        val hash = sha256(password)
        val users = prefs.getStringSet(KEY_USERS, emptySet()) ?: emptySet()
        val matched = users.firstOrNull { entry ->
            val parts = entry.split(":", limit = 3)
            parts.size == 3 && parts[0] == cleanEmail && parts[1] == hash
        } ?: return Result.failure(IllegalArgumentException("E-posta veya şifre hatalı."))

        val displayName = matched.split(":", limit = 3)[2]
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_USER, displayName)
            .putBoolean(KEY_PENDING_REG_CONFIRMATION, false)
            .apply()
        return Result.success("Giriş başarılı.")
    }

    fun continueAsGuest() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, true)
            .remove(KEY_ACTIVE_USER)
            .putBoolean(KEY_PENDING_REG_CONFIRMATION, false)
            .apply()
    }

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, false)
            .remove(KEY_ACTIVE_USER)
            .putBoolean(KEY_PENDING_REG_CONFIRMATION, false)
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
        private const val KEY_IS_PREMIUM = "is_premium"
        private const val KEY_PENDING_REG_CONFIRMATION = "pending_reg_confirmation"
    }
}
