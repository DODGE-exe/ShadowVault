package com.shadowvault.domain.repository

import com.shadowvault.domain.model.VaultItem
import java.io.InputStream

interface VaultRepository {
    suspend fun list(): List<VaultItem>
    suspend fun import(name: String, mime: String, input: InputStream): VaultItem
    suspend fun delete(id: String)
    suspend fun open(id: String): InputStream
}
