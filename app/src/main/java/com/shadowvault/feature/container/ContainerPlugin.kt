package com.shadowvault.feature.container

import android.content.Context
import java.io.File

/**
 * Harici APK'ları izole çalıştırmak için SÖZLEŞME (arayüz). Bilerek uygulanmadı: kök olmadan "gerçek" APK sanallaştırma
 * (VirtualApp/benzeri) kırılgan, Play Store politikalarına aykırı olabilir ve her Android sürümünde bozulur.
 * Önerilen, sağlam uygulamalar:
 *  1) Android 15+ "Private Space" (sistem özelliği; kullanıcı kurar)
 *  2) Work Profile (DevicePolicyManager.createAndManageUser / Shelter benzeri) — gerçek süreç/depolama ayrımı
 *  3) Yalnızca bu uygulama içinde: izole WebView profilleri (WebSandboxActivity)
 * Bu arayüz, ileride seçeceğin altyapıyı takabilmen için modüler bir sınır sağlar.
 */
interface ContainerPlugin {
    val id: String
    suspend fun install(apk: File): Result<Unit>
    fun launch(context: Context)
    suspend fun uninstall(): Result<Unit>
}

object ContainerHost {
    private val plugins = mutableMapOf<String, ContainerPlugin>()
    fun register(p: ContainerPlugin) { plugins[p.id] = p }
    fun get(id: String): ContainerPlugin? = plugins[id]
}
