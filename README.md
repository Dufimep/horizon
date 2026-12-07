# Horizon

Pemutar musik open source untuk Android. Streaming dari YouTube Music, dengan UI Material 3 yang bersih dan animasi ringan.

> **Status: v0.1.0** — fokus ke alur inti: cari lagu, putar, mini player, dan background playback.

## Fitur v0.1

- Cari lagu di YouTube Music
- Putar audio tanpa iklan
- Background playback + notifikasi media
- Mini player dan layar Now Playing
- Queue, shuffle, repeat
- Tema Sistem / Terang / Gelap
- UI Material 3, edge-to-edge, animasi halus tanpa efek berat

## Belum ada (roadmap)

- v0.2: favorit, playlist, riwayat permanen, file lokal
- v0.3: lirik tersinkron
- v0.4: unduh / offline
- v0.5: login & sinkron akun YouTube Music
- v0.6: equalizer, sleep timer, crossfade, scrobble
- v0.7: kustom tampilan, widget, Android Auto
- v1.0: module system, polish

## Teknologi

- Kotlin + Jetpack Compose + Material 3
- AndroidX Media3 / ExoPlayer + MediaSessionService
- NewPipeExtractor untuk pencarian dan stream YouTube Music
- OkHttp, Coil, DataStore

## Build

Butuh JDK 17 dan Android SDK 35.

```bash
./gradlew :app:assembleDebug
```

APK ada di `app/build/outputs/apk/debug/app-debug.apk`.

Build otomatis lewat GitHub Actions setiap push. APK rilis dibuat saat tag `v*` di-push.

## Cara kerja stream

Aplikasi memakai URI internal `horizon://track/<videoId>`. Saat ExoPlayer membuka lagu, `ResolvingDataSource` meminta URL audio terbaru ke NewPipeExtractor, lalu memutarnya. Dengan begitu URL yang kedaluwarsa tidak disimpan.

## Lisensi

GNU General Public License v3.0. Lihat [LICENSE](LICENSE).

NewPipeExtractor juga GPL-3.0. Karena itu Horizon wajib GPL-3.0.

## Disclaimer

Horizon bukan produk resmi YouTube atau Google. Ini klien pihak ketiga yang tidak berafiliasi. Penggunaan dapat melanggar Ketentuan Layanan YouTube. Gunakan dengan risiko sendiri, dan dukung artis lewat kanal resmi.

Nama dan logo Horizon tidak boleh dipakai untuk mengklaim afiliasi dengan proyek ini.
