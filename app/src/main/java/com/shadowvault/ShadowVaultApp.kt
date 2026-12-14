package com.shadowvault

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.shadowvault.core.crypto.VaultCrypto
import com.shadowvault.core.security.PinStore
import com.shadowvault.core.security.SessionManager
import com.shadowvault.core.security.VaultMode
import com.shadowvault.data.vault.EncryptedVaultRepository
import com.shadowvault.data.web.WebAppStore
import com.shadowvault.domain.repository.VaultRepository

/** Basit servis bulucu (Hilt eklenebilir). Gerçek ve tuzak kasa farklı dizinlerde yaşar. */
class ShadowVaultApp : Application() {
    val crypto by lazy { VaultCrypto(this) }
    val pinStore by lazy { PinStore(this, crypto.masterKey) }

    fun vaultRepo(mode: VaultMode): VaultRepository =
        EncryptedVaultRepository(this, crypto, if (mode == VaultMode.DECOY) "d_cache" else "v_data")

    fun webStore(mode: VaultMode) =
        WebAppStore(this, crypto.masterKey, if (mode == VaultMode.DECOY) "web_d" else "web_r")

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Uygulama tamamen arka plana (veya ekran kapanışına) geçtiğinde oturumu kilitle.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                if (!SessionManager.pickerInFlight) SessionManager.lock()
            }
        })
    }

    companion object { lateinit var instance: ShadowVaultApp; private set }
}
