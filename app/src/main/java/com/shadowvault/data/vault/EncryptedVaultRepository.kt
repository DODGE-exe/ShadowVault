package com.shadowvault.data.vault

import android.content.Context
import com.shadowvault.core.crypto.VaultCrypto
import com.shadowvault.domain.model.VaultItem
import com.shadowvault.domain.repository.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Dosyalar: filesDir/<dir>/<uuid>.svx (tamamı şifreli, gerçek ad/tür bilgisi yok).
 * Dosya adları, türler ve boyutlar da şifreli idx.svx dizininde tutulur. `.nomedia` MediaStore taramasını engeller
 * (filesDir zaten harici taramaya açık değildir; ikinci katman olarak eklendi).
 */
class EncryptedVaultRepository(context: Context, private val crypto: VaultCrypto, dirName: String) : VaultRepository {

    private val dir = File(context.filesDir, dirName).apply { mkdirs(); File(this, ".nomedia").createNewFile() }
    private val indexFile = File(dir, "idx.svx")
    private val mutex = Mutex()

    override suspend fun list(): List<VaultItem> = withContext(Dispatchers.IO) {
        mutex.withLock { readIndex() }.sortedByDescending { it.addedAt }
    }

    override suspend fun import(name: String, mime: String, input: InputStream): VaultItem =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val id = UUID.randomUUID().toString()
                val size = crypto.writeStream(File(dir, "$id.svx"), input)
                val item = VaultItem(id, name, mime, size, System.currentTimeMillis())
                writeIndex(readIndex() + item)
                item
            }
        }

    override suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            File(dir, "$id.svx").delete()
            writeIndex(readIndex().filterNot { it.id == id })
        }
    }

    override suspend fun open(id: String): InputStream = withContext(Dispatchers.IO) {
        crypto.openStream(File(dir, "$id.svx"))
    }

    private fun readIndex(): List<VaultItem> {
        if (!indexFile.exists()) return emptyList()
        val arr = JSONArray(String(crypto.readBytes(indexFile)))
        return (0 until arr.length()).map {
            arr.getJSONObject(it).run { VaultItem(getString("id"), getString("n"), getString("m"), getLong("s"), getLong("t")) }
        }
    }

    private fun writeIndex(items: List<VaultItem>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("n", it.name).put("m", it.mime).put("s", it.size).put("t", it.addedAt)) }
        crypto.writeBytes(indexFile, arr.toString().toByteArray())
    }
}
