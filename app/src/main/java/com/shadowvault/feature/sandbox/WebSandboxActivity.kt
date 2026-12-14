package com.shadowvault.feature.sandbox

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.shadowvault.ShadowVaultApp
import com.shadowvault.core.security.SecureActivity
import com.shadowvault.core.security.SessionManager

/**
 * Her web uygulaması ayrı bir WebView Profile'ında çalışır (ayrı çerez/localStorage/IndexedDB/önbellek).
 * Profil API'si yoksa (eski WebView) geçici moda düşer: önbellek kapalı, kapanışta tüm web verisi silinir.
 * Aynı WebView motoru kullanıldığı için bu "ağ izolasyonu" DEĞİL, depolama izolasyonudur (bkz. README).
 */
class WebSandboxActivity : SecureActivity() {
    private var web: WebView? = null
    private var ephemeral = false

    @Composable
    override fun Content() {
        val app = ShadowVaultApp.instance.webStore(SessionManager.mode).get(intent.getStringExtra("id") ?: "")
        if (app == null) { LaunchedEffect(Unit) { finish() }; return }

        BackHandler { web?.takeIf { it.canGoBack() }?.goBack() ?: finish() }

        AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
            WebView(ctx).apply {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                    ProfileStore.getInstance().getOrCreateProfile(app.profileName)
                    WebViewCompat.setProfile(this, app.profileName) // loadUrl'den ÖNCE çağrılmalı
                } else {
                    ephemeral = true
                    settings.cacheMode = WebSettings.LOAD_NO_CACHE
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    setGeolocationEnabled(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                webViewClient = object : WebViewClient() {
                    // intent://, file://, market:// gibi şemaları engelle; yalnızca http(s)
                    override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) =
                        r.url.scheme !in listOf("http", "https")
                }
                loadUrl(app.url)
                web = this
            }
        })
    }

    override fun onDestroy() {
        web?.apply { clearCache(true); clearHistory(); destroy() }
        if (ephemeral) { CookieManager.getInstance().removeAllCookies(null); WebStorage.getInstance().deleteAllData() }
        web = null
        super.onDestroy()
    }
}
