# Desain Horizon

Mockup UI Horizon dibuat dengan [FigCraft](https://getartcraft.com/apps/figcraft), app desain open source. Semua layar disusun lewat command engine FigCraft, jadi bisa dibuat ulang tanpa klik manual.

## Isi folder

| File | Keterangan |
| --- | --- |
| `horizon-v0.1.figcraft` | Dokumen desain. Buka dengan FigCraft 0.20+ (Linux/macOS/Windows). |
| `horizon-v0.1.json` | Script command FigCraft yang membentuk dokumen tersebut. |
| `generate.py` | Generator Python yang menulis script di atas. Ubah warna/teks di sini. |
| `make_overview.py` | Menggabungkan screenshot menjadi `docs/screenshots/overview.png`. |

## Layar

1. **Home** — header, sapaan, pencarian, chip cepat, kartu “Lanjutkan”, genre, dan teaser rekomendasi “Untukmu”, mini player.
2. **Search** — field pencarian, saran, grid genre, lagu terakhir diputar, mini player.
3. **Now Playing** — artwork dengan glow, judul/artis, pintasan lirik tersinkron, seek bar kustom dengan sisa waktu, kontrol minimal, dan status Radio otomatis.
4. **Koleksi** — ringkasan favorit/playlist/riwayat/unduhan, tab Favorit-Playlist-Riwayat-Unduhan, daftar lagu dengan tombol hati atau hapus unduhan, dan mini player.

Mockup mengikuti UI **v0.6.0**: aurora gradient, kartu genre, mini player mengambang, radio pintar, favorit/playlist, lirik tersinkron, unduhan offline, dan tipografi Plus Jakarta Sans.

Logo Horizon berasal dari `logo-source.jpg` (mark HZ hitam di atas putih). `process_logo.py` menghapus background dengan alpha lembut lalu menghasilkan `drawable-nodpi/ic_logo_mark.png`, foreground adaptive icon, ikon splash, dan render dokumentasi di `docs/`.

## Regenerate

Butuh `figcraft-cli` (ada di paket rilis FigCraft) dan Python 3 + Pillow untuk overview.

```bash
cd design
python3 generate.py
figcraft-cli run horizon-v0.1.json --out horizon-v0.1.figcraft
figcraft-cli export horizon-v0.1.figcraft -o /tmp/horizon-export --format png --scale 2
cp "/tmp/horizon-export/01 Home.png" ../docs/screenshots/01-home.png
cp "/tmp/horizon-export/02 Search.png" ../docs/screenshots/02-search.png
cp "/tmp/horizon-export/03 Now Playing.png" ../docs/screenshots/03-player.png
python3 make_overview.py
```

## Palet

- Ungu utama `#5B4FE8`, aksen terang `#C5C0FF`
- Latar terang `#FBF8FF`, kartu `#F1EDFB`
- Latar gelap `#101015`, kartu `#1D1D26`
- Teks terang `#1B1B21`, teks gelap `#E6E1E9`

Tipografi memakai font bawaan FigCraft (grotesk geometris) sebagai pengganti sementara; di aplikasi memakai font sistem Android.
