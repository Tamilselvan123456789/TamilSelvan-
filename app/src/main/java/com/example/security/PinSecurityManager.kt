package com.example.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

class PinSecurityManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPinConfigured(): Boolean {
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun getRecoveryQuestion(): String {
        return prefs.getString(KEY_RECOVERY_QUESTION, null).orEmpty()
    }

    fun setupPin(pin: String, recoveryQuestion: String, recoveryAnswer: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val salt = generateSalt()
        val pinHash = hash(pin, salt)
        val recSalt = generateSalt()
        val normalizedAns = recoveryAnswer.trim().lowercase()
        val recHash = if (normalizedAns.isNotBlank()) hash(normalizedAns, recSalt) else ""
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, pinHash)
            .putString(KEY_RECOVERY_QUESTION, recoveryQuestion.trim())
            .putString(KEY_RECOVERY_SALT, recSalt)
            .putString(KEY_RECOVERY_HASH, recHash)
            .apply()
        return true
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expectedHash = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return MessageDigest.isEqual(
            hash(pin, salt).toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun changePin(oldPin: String, newPin: String): Boolean {
        if (!verifyPin(oldPin)) return false
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return false
        val salt = generateSalt()
        val newHash = hash(newPin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, newHash)
            .apply()
        return true
    }

    fun hasRecoveryAnswer(): Boolean {
        return !prefs.getString(KEY_RECOVERY_HASH, null).isNullOrBlank()
    }

    fun verifyRecoveryAnswer(answer: String): Boolean {
        val salt = prefs.getString(KEY_RECOVERY_SALT, null) ?: return false
        val expectedHash = prefs.getString(KEY_RECOVERY_HASH, null) ?: return false
        if (expectedHash.isBlank()) return false
        val computed = hash(answer.trim().lowercase(), salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun resetPinWithRecovery(recoveryAnswer: String, newPin: String): Boolean {
        if (!verifyRecoveryAnswer(recoveryAnswer)) return false
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return false
        val salt = generateSalt()
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash(newPin, salt))
            .apply()
        return true
    }

    /**
     * Allows resetting PIN back to first-run setup when recovery answer was skipped
     * or admin confirms local device reset. Does not touch financial records.
     */
    fun clearPinForFreshSetup() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .remove(KEY_RECOVERY_SALT)
            .remove(KEY_RECOVERY_HASH)
            .remove(KEY_RECOVERY_QUESTION)
            .apply()
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hash(secret: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$secret:DEGO_CHIT_V1".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(digest.digest(input), Base64.NO_WRAP)
    }

    companion object {
        private const val PREFS_NAME = "dego_chit_security_prefs"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_RECOVERY_QUESTION = "recovery_question"
        private const val KEY_RECOVERY_SALT = "recovery_salt"
        private const val KEY_RECOVERY_HASH = "recovery_hash"
    }
}
