# ShadowVault (iskelet)

Derleme: Android Studio'da aç -> Run. Ya da GitHub'a yükle; `.github/workflows/build.yml` debug APK üretir (Artifacts).

Mimari (tek modül, paket bazlı Clean Architecture; gerekirse Gradle modüllerine bölünür):
- core/{crypto,security,disguise}  : Keystore+EncryptedFile, PIN, oturum, sensör, alias
- domain/{model,repository}        : saf Kotlin, Android bağımlılığı yok
- data/{vault,web}                 : şifreli depolama uygulamaları
- feature/{calculator,vault,sandbox,container}: UI + ViewModel

Bilinen sınırlar:
- WebView izolasyonu = çerez/depolama/önbellek ayrımı. OS düzeyinde ağ izolasyonu yoktur (VPN/proxy gerekir).
- Orijinal silme: yalnızca silmeye izin veren SAF sağlayıcılarında çalışır (MediaStore için ayrıca createDeleteRequest gerekir).
- Video oynatma: şifreli akıştan oynatmak için Media3 + özel DataSource eklenmeli (şimdilik yalnızca resim önizleme).
- security-crypto kütüphanesi Google tarafından "deprecated" işaretli; çalışır, ama uzun vadede doğrudan Tink + Keystore'a geçilebilir.
- PIN deneme sınırı/kilitleme (rate limit) eklenmedi.
