package com.shadowvault.core.security

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Tüm gizli ekranların tabanı:
 *  - FLAG_SECURE: ekran görüntüsü/kayıt engeli + Recents'ta boş önizleme
 *  - Oturum yoksa (ör. süreç yeniden başladı) anında kapanır
 *  - Kilit olayında (flip, arka plan, manuel) kendini kapatır -> altındaki hesap makinesi görünür
 */
abstract class SecureActivity : ComponentActivity() {

    private val flipMonitor by lazy { FlipToLockMonitor(this) { SessionManager.lock() } }

    @Composable protected abstract fun Content()

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        if (SessionManager.mode == VaultMode.NONE) { finish(); return }
        lifecycleScope.launch { SessionManager.lockEvents.collect { finish() } }
        setContent { MaterialTheme { Content() } }
    }

    override fun onStart() {
        super.onStart()
        if (SessionManager.mode == VaultMode.NONE) { finish(); return }
        flipMonitor.start()
    }

    override fun onStop() {
        super.onStop()
        flipMonitor.stop()
    }
}
