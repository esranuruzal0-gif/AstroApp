package com.example.astroapp.data

import android.content.Context
import java.security.MessageDigest

class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("astro_auth_prefs", Context.MODE_PRIVATE)

    fun isGuest(): Boolean = prefs.getBoolean(KEY_IS_GUEST, true)

    fun currentUserEmail(): String? = prefs.getString(KEY_ACTIVE_EMAIL, null)

    fun currentUserName(): String? {
        val email = currentUserEmail() ?: return null
        if (isGuest()) return null
        return prefs.getString(nameKey(email), null)?.takeIf { it.isNotBlank() }
    }

    fun isLoggedIn(): Boolean = !isGuest() && !currentUserEmail().isNullOrBlank()

    fun isPremium(): Boolean {
        val email = currentUserEmail() ?: return false
        if (isGuest()) return false
        return prefs.getBoolean(premiumKey(email), false)
    }

    fun register(email: String, password: String, fullName: String = ""): Boolean {
        val normalized = email.trim().lowercase()
        if (normalized.isEmpty() || password.length < 4) return false
        if (prefs.contains(passwordKey(normalized))) return false
        val editor = prefs.edit()
            .putString(passwordKey(normalized), hash(password))
            .putBoolean(premiumKey(normalized), false)
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_EMAIL, normalized)
        val cleanedName = fullName.trim()
        if (cleanedName.isNotEmpty()) {
            editor.putString(nameKey(normalized), cleanedName)
        }
        editor.apply()
        return true
    }

    fun login(email: String, password: String): Boolean {
        val normalized = email.trim().lowercase()
        val stored = prefs.getString(passwordKey(normalized), null) ?: return false
        if (stored != hash(password)) return false
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, false)
            .putString(KEY_ACTIVE_EMAIL, normalized)
            .apply()
        return true
    }

    fun continueAsGuest() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, true)
            .remove(KEY_ACTIVE_EMAIL)
            .apply()
    }

    fun logout() {
        prefs.edit()
            .putBoolean(KEY_IS_GUEST, true)
            .remove(KEY_ACTIVE_EMAIL)
            .apply()
    }

    fun unlockPremiumDemo(): Boolean {
        val email = currentUserEmail() ?: return false
        if (isGuest()) return false
        prefs.edit()
            .putBoolean(premiumKey(email), true)
            .apply()
        return true
    }

    fun resetPremiumDemo(): Boolean {
        val email = currentUserEmail() ?: return false
        if (isGuest()) return false
        prefs.edit()
            .putBoolean(premiumKey(email), false)
            .apply()
        return true
    }

    private fun passwordKey(email: String): String = "user_pass_$email"

    private fun premiumKey(email: String): String = "user_premium_$email"

    private fun nameKey(email: String): String = "user_name_$email"

    private fun hash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_IS_GUEST = "is_guest"
        private const val KEY_ACTIVE_EMAIL = "active_email"
    }
}
