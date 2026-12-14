package com.shadowvault.feature.vault

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shadowvault.domain.model.VaultItem
import com.shadowvault.domain.repository.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VaultViewModel(private val repo: VaultRepository) : ViewModel() {
    private val _items = MutableStateFlow<List<VaultItem>>(emptyList())
    val items = _items.asStateFlow()

    init { viewModelScope.launch { _items.value = repo.list() } }

    /** Seçilen dosyaları şifreleyip içeri alır, ardından kaynağı silmeyi dener (SAF sağlayıcısı izin veriyorsa). */
    fun import(resolver: ContentResolver, uris: List<Uri>) = viewModelScope.launch(Dispatchers.IO) {
        for (uri in uris) runCatching {
            var name = "dosya"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) name = it.getString(0) ?: name
            }
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            resolver.openInputStream(uri)!!.use { repo.import(name, mime, it) }
            runCatching { DocumentsContract.deleteDocument(resolver, uri) } // orijinali sil
        }
        _items.value = repo.list()
    }

    fun delete(item: VaultItem) = viewModelScope.launch { repo.delete(item.id); _items.value = repo.list() }

    /** Şifre çözme yalnızca bellekte yapılır; diske düz dosya yazılmaz. */
    suspend fun bitmap(item: VaultItem): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            repo.open(item.id).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 }) }
        }.getOrNull()
    }
}
