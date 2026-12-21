# AstroApp (MVP)

Kotlin + Jetpack Compose ile Astro-Seek mantığında astroloji uygulaması (mobil programlama dersi).
Min SDK 26 · Compose · Navigation Compose · ViewModel · harici API yok.

## Commit planı
1. Proje iskeleti + veri modeli + deterministik hesaplama motoru (bu commit)
2. Yorum üretimi (birleşik yorum, sentez analizi, astrokartografi) + katman/erişim (SharedPreferences) + ViewModel
3. Compose arayüzü, Navigation ve "Denemeyi Bitir / Premium Aç / Sıfırla" demo kontrolü

## Hesaplama notları
- Yöntem: Schlyter analitik yörünge elemanları (1800–2100), tropikal zodyak.
- Ev sistemi: Whole Sign. Saat dilimi: Türkiye için sabit UTC+3 varsayımı.
- Astrokartografi hatları doğum anına bağlıdır; orb = şehrin hatta boylam farkı.
