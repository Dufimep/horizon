# Horizon

[![Rilis](https://img.shields.io/github/v/release/Dufimep/horizon?label=rilis&color=5B4FE8)](https://github.com/Dufimep/horizon/releases/latest)
[![Unduhan](https://img.shields.io/github/downloads/Dufimep/horizon/total?label=unduhan&color=5B4FE8)](https://github.com/Dufimep/horizon/releases)
[![Lisensi](https://img.shields.io/github/license/Dufimep/horizon?label=lisensi&color=5B4FE8)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-5B4FE8)](https://github.com/Dufimep/horizon/releases/latest)

Pemutar musik open source untuk Android. Streaming dari YouTube Music, dengan UI Material 3 yang bersih dan animasi ringan.

## Tampilan

<table>
  <tr>
    <td><img src="docs/screenshots/01-home.png" width="240" alt="Layar Home Horizon"></td>
    <td><img src="docs/screenshots/02-search.png" width="240" alt="Layar pencarian Horizon"></td>
    <td><img src="docs/screenshots/03-player.png" width="240" alt="Layar Now Playing Horizon"></td>
  </tr>
  <tr>
    <td align="center"><sub>Home</sub></td>
    <td align="center"><sub>Search</sub></td>
    <td align="center"><sub>Now Playing</sub></td>
  </tr>
</table>

Mockup lengkap dan file desain FigCraft ada di [`design/`](design/README.md).

## ⬇️ Download

**[Unduh APK terbaru](https://github.com/Dufimep/horizon/releases/latest/download/Horizon.apk)** · Android 8.0+

Atau buka halaman [Releases](https://github.com/Dufimep/horizon/releases/latest) untuk melihat versi dan catatan rilis. Link `Horizon.apk` selalu menunjuk ke versi terbaru.

### Cara install

1. Unduh `Horizon.apk`.
2. Saat diminta, izinkan browser atau file manager memasang aplikasi dari sumber tidak dikenal.
3. Buka Horizon, lalu cari lagu, artis, atau album.

> APK ditandatangani dengan kunci rilis yang sama di setiap versi, jadi update bisa dipasang langsung di atas versi lama tanpa menghapus data.

### Update otomatis dengan Obtainium

1. Install [Obtainium](https://github.com/ImranR98/Obtainium).
2. Tambahkan `https://github.com/Dufimep/horizon`.
3. Obtainium akan memantau rilis GitHub dan menawarkan update otomatis.

## Fitur v0.1

- Cari lagu di YouTube Music
- Putar audio tanpa iklan
- Background playback + notifikasi media
- Mini player dan layar Now Playing
- Queue, shuffle, repeat
- Tema Sistem / Terang / Gelap
- UI Material 3, edge-to-edge, animasi halus tanpa efek berat

## Roadmap

- v0.2: favorit, playlist, riwayat permanen
- v0.3: lirik tersinkron
- v0.4: unduh / offline
- v0.5: login & sinkron akun YouTube Music
- v0.6: equalizer, sleep timer, crossfade
- v0.7: widget, Android Auto
- v1.0: polish

## Teknologi

- Kotlin + Jetpack Compose + Material 3
- AndroidX Media3 / ExoPlayer + MediaSessionService
- NewPipeExtractor untuk pencarian dan stream YouTube Music
- OkHttp, Coil, DataStore

## Build sendiri

Butuh JDK 17 dan Android SDK 35.

```bash
./gradlew :app:assembleDebug
```

APK debug ada di `app/build/outputs/apk/debug/app-debug.apk`.

Build rilis otomatis lewat GitHub Actions setiap push ke `main`. Saat tag `v*` di-push, Actions membuat APK rilis bertanda tangan dan menerbitkannya di halaman Releases.

### Signing

Release publik memakai keystore yang disimpan sebagai GitHub Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Tanpa secrets tersebut, build rilis otomatis memakai debug signing agar CI tetap jalan.

## Cara kerja stream

Aplikasi memakai URI internal `horizon://track/<videoId>`. Saat ExoPlayer membuka lagu, `ResolvingDataSource` meminta URL audio terbaru ke NewPipeExtractor, lalu memutarnya. Dengan begitu URL yang kedaluwarsa tidak disimpan.

## Lisensi

GNU General Public License v3.0. Lihat [LICENSE](LICENSE).

NewPipeExtractor juga GPL-3.0. Karena itu Horizon wajib GPL-3.0.

## Disclaimer

Horizon bukan produk resmi YouTube atau Google. Ini klien pihak ketiga yang tidak berafiliasi. Penggunaan dapat melanggar Ketentuan Layanan YouTube. Gunakan dengan risiko sendiri, dan dukung artis lewat kanal resmi.

Nama dan logo Horizon tidak boleh dipakai untuk mengklaim afiliasi dengan proyek ini.
