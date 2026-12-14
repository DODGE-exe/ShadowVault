package com.shadowvault.core.security

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class VaultMode { NONE, REAL, DECOY }

/** Bellekte tutulan oturum. Süreç ölürse mod NONE olur -> tüm gizli ekranlar kendini kapatır. */
object SessionManager {
    @Volatile var mode: VaultMode = VaultMode.NONE
        private set

    /** Dosya seçici gibi sistem ekranları açılırken arka plan kilidini askıya alır. */
    @Volatile var pickerInFlight: Boolean = false

    private val _lockEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val lockEvents = _lockEvents.asSharedFlow()

    fun unlock(newMode: VaultMode) { mode = newMode }

    fun lock() {
        if (mode == VaultMode.NONE) return
        mode = VaultMode.NONE
        pickerInFlight = false
        _lockEvents.tryEmit(Unit)
    }
}
