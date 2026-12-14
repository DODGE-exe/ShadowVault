package com.shadowvault.core.crypto

import android.content.Context
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import java.io.File
import java.io.InputStream

/**
 * Android Keystore'da tutulan AES-256-GCM ana anahtar + Tink akış şifrelemesi
 * (AES256_GCM_HKDF_4KB). Anahtar cihazdan çıkmaz; dosyalar parça parça şifrelenir/doğrulanır.
 */
class VaultCrypto(private val context: Context) {

    val masterKey: MasterKey by lazy {
        fun build(strongBox: Boolean) = MasterKey.Builder(context, "shadowvault_master")
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .setRequestStrongBoxBacked(strongBox)
            .build()
        try { build(true) } catch (e: Exception) { build(false) } // StrongBox yoksa TEE'ye düş
    }

    private fun enc(file: File) = EncryptedFile.Builder(
        context, file, masterKey, EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
    ).build()

    /** Şifreli yazar; EncryptedFile var olan dosyanın üstüne yazamadığı için önce siler. Kopyalanan bayt sayısını döner. */
    fun writeStream(file: File, input: InputStream): Long {
        if (file.exists()) file.delete()
        return enc(file).openFileOutput().use { input.copyTo(it) }
    }

    fun openStream(file: File): InputStream = enc(file).openFileInput()

    fun writeBytes(file: File, data: ByteArray) {
        if (file.exists()) file.delete()
        enc(file).openFileOutput().use { it.write(data) }
    }

    fun readBytes(file: File): ByteArray = enc(file).openFileInput().use { it.readBytes() }
}
