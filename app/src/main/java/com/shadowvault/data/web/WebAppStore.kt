package com.shadowvault.data.web

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.shadowvault.domain.model.WebApp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Kayıtlı izole web uygulamaları (şifreli tercihlerde). Gerçek ve tuzak kasa ayrı depolar kullanır. */
class WebAppStore(context: Context, masterKey: MasterKey, prefsName: String) {
    private val prefs = EncryptedSharedPreferences.create(
        context, prefsName, masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun list(): List<WebApp> {
        val arr = JSONArray(prefs.getString("apps", "[]"))
        return (0 until arr.length()).map { arr.getJSONObject(it).run { WebApp(getString("id"), getString("n"), getString("u")) } }
    }

    fun get(id: String) = list().firstOrNull { it.id == id }

    fun add(name: String, rawUrl: String): WebApp {
        val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
        val app = WebApp(UUID.randomUUID().toString(), name.ifBlank { url }, url)
        save(list() + app)
        return app
    }

    fun remove(id: String) = save(list().filterNot { it.id == id })

    private fun save(items: List<WebApp>) {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("id", it.id).put("n", it.name).put("u", it.url)) }
        prefs.edit().putString("apps", arr.toString()).apply()
    }
}
