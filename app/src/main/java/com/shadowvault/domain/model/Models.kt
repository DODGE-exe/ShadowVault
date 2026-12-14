package com.shadowvault.domain.model

data class VaultItem(val id: String, val name: String, val mime: String, val size: Long, val addedAt: Long) {
    val isImage get() = mime.startsWith("image/")
    val isVideo get() = mime.startsWith("video/")
}

data class WebApp(val id: String, val name: String, val url: String) {
    /** Her web uygulaması kendi WebView profiline (çerez, localStorage, önbellek) sahiptir. */
    val profileName get() = "sv_" + id.replace("-", "")
}
