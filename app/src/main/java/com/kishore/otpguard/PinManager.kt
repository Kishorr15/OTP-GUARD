package com.kishore.otpguard

import android.content.Context
import androidx.core.content.edit
import java.security.MessageDigest

object PinManager {

    private const val PREF_NAME = "otp_guard_secure"
    private const val KEY_PIN = "hashed_pin"
    private const val KEY_ATTEMPTS = "failed_attempts"
    private const val MAX_ATTEMPTS = 3

    // Hash the PIN before storing — never store raw PIN
    private fun hash(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun isPinSet(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PIN, null) != null
    }

    fun savePin(context: Context, pin: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_PIN, hash(pin)) }
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getString(KEY_PIN, null) ?: return false
        val correct = stored == hash(pin)
        if (correct) {
            resetAttempts(context)
        } else {
            incrementAttempts(context)
        }
        return correct
    }

    fun getFailedAttempts(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_ATTEMPTS, 0)
    }

    fun isLockedOut(context: Context) = getFailedAttempts(context) >= MAX_ATTEMPTS

    private fun incrementAttempts(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit { putInt(KEY_ATTEMPTS, getFailedAttempts(context) + 1) }
    }

    private fun resetAttempts(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit { putInt(KEY_ATTEMPTS, 0) }
    }
}