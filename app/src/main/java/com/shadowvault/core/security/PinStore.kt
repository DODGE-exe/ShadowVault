package com.shadowvault.core.security

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PIN'ler asla düz saklanmaz: tuzlu PBKDF2-HMAC-SHA256, üstüne Keystore destekli EncryptedSharedPreferences. */
class PinStore(context: Context, masterKey: MasterKey) {

    private val prefs = EncryptedSharedPreferences.create(
        context, "sv_auth", masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isSetup() = prefs.contains(KEY_REAL)

    fun setPin(pin: String): Boolean {
        if (!valid(pin) || matches(KEY_PANIC, pin)) return false
        store(KEY_REAL, pin); return true
    }

    fun setPanicPin(pin: String): Boolean {
        if (!valid(pin) || (isSetup() && matches(KEY_REAL, pin))) return false
        store(KEY_PANIC, pin); return true
    }

    /** İki karşılaştırma da her zaman yapılır (zamanlama farkı sızdırmasın). */
    fun verify(input: String): VaultMode {
        val real = matches(KEY_REAL, input)
        val panic = matches(KEY_PANIC, input)
        return when { real -> VaultMode.REAL; panic -> VaultMode.DECOY; else -> VaultMode.NONE }
    }

    private fun valid(p: String) = p.length in 4..12 && p.all(Char::isDigit)

    private fun store(key: String, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val h = hash(pin, salt)
        prefs.edit().putString(key, b64(salt) + ":" + b64(h)).apply()
    }

    private fun matches(key: String, pin: String): Boolean {
        val stored = prefs.getString(key, null)
        if (stored == null) { hash(pin, ByteArray(16)); return false } // sabit süre
        val (s, h) = stored.split(":")
        return MessageDigest.isEqual(hash(pin, Base64.decode(s, Base64.NO_WRAP)), Base64.decode(h, Base64.NO_WRAP))
    }

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)).encoded

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)

    private companion object { const val KEY_REAL = "real"; const val KEY_PANIC = "panic" }
}
