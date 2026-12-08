<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-white.png">
    <img src="docs/logo.png" width="92" alt="Logo Horizon">
  </picture>
</p>

# Horizon

[![Rilis](https://img.shields.io/github/v/release/Dufimep/horizon?label=rilis&color=5B4FE8)](https://github.com/Dufimep/horizon/releases/latest)
[![Unduhan](https://img.shields.io/github/downloads/Dufimep/horizon/total?label=unduhan&color=5B4FE8)](https://github.com/Dufimep/horizon/releases)
[![Lisensi](https://img.shields.io/github/license/Dufimep/horizon?label=lisensi&color=5B4FE8)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-5B4FE8)](https://github.com/Dufimep/horizon/releases/latest)

Pemutar musik open source untuk Android. Streaming dari YouTube Music dengan antarmuka premium: tipografi Plus Jakarta Sans, gradien aurora, dan animasi ringan. Ada radio pintar yang otomatis memutar lagu serupa setelah antrean habis.

## Tampilan

<table>
  <tr>
    <td><img src="docs/screenshots/01-home.png" width="240" alt="Layar Home Horizon"></td>
    <td><img src="docs/screenshots/02-search.png" width="240" alt="Layar pencarian Horizon"></td>
    <td><img src="docs/screenshots/03-player.png" width="240" alt="Layar Now Playing Horizon"></td>
    <td><img src="docs/screenshots/04-library.png" width="240" alt="Layar Koleksi Horizon"></td>
  </tr>
  <tr>
    <td align="center"><sub>Home</sub></td>
    <td align="center"><sub>Search</sub></td>
    <td align="center"><sub>Now Playing</sub></td>
    <td align="center"><sub>Koleksi</sub></td>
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

### Update otomatis

Horizon punya pembaruan bawaan:

1. Buka **Pengaturan → Pembaruan**.
2. Horizon mengecek rilis GitHub sekali sehari saat aplikasi dibuka.
3. Ketuk **Unduh & pasang** — APK diunduh, diverifikasi tanda tangannya, lalu installer Android terbuka.
4. Setujui satu kali instalasi. Data dan koleksimu tetap aman.

Android mewajibkan satu konfirmasi **Install** dari sistem; tidak ada aplikasi sideload yang bisa melewatinya. Kalau lebih suka alur lain, [Obtainium](https://github.com/ImranR98/Obtainium) tetap kompatibel dengan repo ini.

### Unduh untuk offline

1. Buka pemutar lagu, lalu ketuk ikon unduh di samping favorit.
2. Horizon mengunduh **3 lagu sekaligus**, bisa lanjut setelah gangguan jaringan, dan otomatis mencoba ulang bila gagal. Progres plus kecepatan dan perkiraan sisa waktu muncul di pemutar dan di tab **Koleksi → Unduhan**.
3. Atur kualitas unduhan di **Pengaturan → Unduhan**: Hemat (~96 kbps), Seimbang (~128 kbps), atau Terbaik.
4. Aktifkan **Unduhan cerdas** agar lagu favorit atau riwayat tersimpan otomatis saat terhubung Wi-Fi. Batas penyimpanan bisa diatur, dan berkas tertua dibersihkan lebih dulu.
5. Setelah selesai, lagu otomatis diputar dari berkas lokal saat kamu memutarnya lagi, tanpa internet.
6. Jeda, lanjutkan, coba lagi unduhan yang gagal, atau hapus semua dari tab **Unduhan**.

Berkas disimpan di penyimpanan aplikasi, jadi tidak perlu izin penyimpanan dan tidak muncul di galeri.

### Akun & sinkronisasi

Horizon sengaja tidak meminta sandi Google/YouTube. Di **Pengaturan → Akun & sinkronisasi** kamu bisa:

- membuat profil lokal (nama dan email opsional) untuk menandai cadangan;
- mengekspor favorit, playlist, dan riwayat ke berkas JSON, lalu memulihkannya di perangkat lain;
- menghubungkan berkas cadangan ke server **WebDAV** (Nextcloud, Synology, dan sejenisnya). Horizon menggabungkan data lokal dengan data di server, lalu mengunggah hasilnya.

Dengan begitu koleksi tetap bisa dibawa antarperangkat tanpa berbagi kredensial YouTube.

## Fitur

- Cari lagu, artis, dan playlist di YouTube Music
- Saran pencarian langsung saat mengetik, seperti YouTube Music
- Halaman artis dengan lagu populer, dan halaman playlist publik siapa pun
- Simpan playlist publik ke koleksi lokal dengan satu ketukan
- Putar audio tanpa iklan
- Background playback + notifikasi media
- Mini player mengambang dan layar Now Playing full-screen: artwork memenuhi layar, metadata, dan kontrol di bawah seperti video player
- Widget layar utama untuk lagu yang sedang diputar: artwork, judul/artis, progress, serta tombol putar, berikutnya, dan sebelumnya. Tersedia versi ringkas 2x2 dan lebar 4x2
- Thumbnail resolusi tinggi otomatis sehingga artwork tetap tajam di layar besar
- Queue, shuffle, repeat, seek bar kustom, plus tombol lirik, timer, bagikan, dan unduh di pemutar
- Radio otomatis: lagu serupa ditambahkan sendiri saat antrean hampir habis, dengan chip ringkas di pemutar
- Rekomendasi “Untukmu” berdasarkan artis yang paling sering kamu putar
- Favorit, playlist, dan riwayat permanen — tersimpan setelah aplikasi ditutup
- Tambah lagu ke playlist langsung dari pemutar, lengkap dengan ubah nama dan hapus
- Pencarian di koleksi dengan urutan Terbaru, Judul, Artis, atau Ukuran
- Pembaruan bawaan: cek versi, unduh APK, verifikasi tanda tangan, lalu pasang
- Lirik tersinkron dari LRCLIB dengan tampilan imersif: backdrop artwork tajam, baris rata kiri dengan penanda aktif, auto-scroll, skeleton loading, kontrol putar, dan ketuk baris untuk melompat
- Deteksi lirik otomatis untuk semua lagu: LRCLIB plus cadangan NetEase, deteksi bahasa, dan prefetch lagu berikutnya
- Terjemahan lirik otomatis ke Indonesia atau English, plus romanisasi Jepang/Korea/Mandarin, dengan cache per lagu
- Bahasa aplikasi Indonesia atau English (mengikuti sistem secara bawaan); semua layar, dialog, dan pengaturan ikut berganti
- Unduh lagu untuk offline: 3 unduhan paralel, resume, retry, kualitas pilihan, dan progres kecepatan
- Unduhan cerdas: simpan favorit/riwayat otomatis di Wi-Fi dengan batas penyimpanan
- Equalizer 5 band dengan preset Bass, Vokal, Treble, dan Ramaikan
- Sleep timer dengan fade-out, plus crossfade 3/6/12 detik
- Profil lokal dan sinkronisasi: cadangkan ke berkas atau WebDAV (Nextcloud, Synology)
- Hero "Lanjutkan", kartu genre, dan riwayat sesi di Home
- Tema Sistem / Terang / Gelap dengan pemilih visual
- Kustom tampilan di Pengaturan: pilihan font (Jakarta/Sans/Serif/Mono), ukuran teks, dan lima warna aksen
- UI premium: Plus Jakarta Sans, aurora gradient, animasi tekan halus

## Roadmap

- v0.3: favorit, playlist, riwayat permanen ✅
- v0.4: pembaruan bawaan di dalam aplikasi ✅
- v0.5: lirik tersinkron ✅
- v0.6: unduh / offline ✅
- v0.7: unduhan cerdas, equalizer, sleep timer, crossfade, profil & sinkronisasi ✅
- v0.8: saran pencarian, halaman artis, playlist publik, pencarian koleksi ✅
- v0.9: kustom tampilan, Now Playing baru, lirik imersif ✅
- v0.10: pemutar full-screen, artwork resolusi tinggi, aksi cepat ✅
- v0.11: lirik multi-sumber, terjemahan otomatis, UI dwibahasa ✅
- v0.12: widget Now Playing untuk layar utama ✅
- v1.0: Android Auto, polish akhir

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

## Radio pintar

Setiap lagu punya “mix” YouTube Music berisi lagu-lagu yang mirip. Horizon mengambil mix itu di latar belakang, membuang lagu yang sudah pernah diputar, lalu menambahkan sekitar 12 lagu ke antrean sebelum lagu terakhir habis. Profil selera lokal (artis dan lagu yang paling sering diputar) dipakai untuk mendahulukan artis favoritmu — jadi kalau kamu mulai dari Tulus, lanjutannya tetap terasa satu suasana.

Rekomendasi “Untukmu” di Home memakai sinyal yang sama: lagu terakhir diputar + artis paling sering diputar. Radio bisa dimatikan kapan saja lewat Pengaturan → Pemutaran atau tombol Radio otomatis di layar Now Playing.

## Cara kerja stream

Aplikasi memakai URI internal `horizon://track/<videoId>`. Saat ExoPlayer membuka lagu, `ResolvingDataSource` meminta URL audio terbaru ke NewPipeExtractor, lalu memutarnya. Dengan begitu URL yang kedaluwarsa tidak disimpan.

## Lisensi

GNU General Public License v3.0. Lihat [LICENSE](LICENSE).

NewPipeExtractor juga GPL-3.0. Karena itu Horizon wajib GPL-3.0.

## Disclaimer

Horizon bukan produk resmi YouTube atau Google. Ini klien pihak ketiga yang tidak berafiliasi. Penggunaan dapat melanggar Ketentuan Layanan YouTube. Gunakan dengan risiko sendiri, dan dukung artis lewat kanal resmi.

Nama dan logo Horizon tidak boleh dipakai untuk mengklaim afiliasi dengan proyek ini.
