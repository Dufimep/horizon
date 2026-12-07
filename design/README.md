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

1. **Home** — hero, pencarian, chip cepat, riwayat, mini player, bottom nav.
2. **Search** — field pencarian, hasil lagu, saran pencarian, mini player.
3. **Now Playing** — artwork besar, judul/artis, progress, kontrol, tombol Lirik/Antrean.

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
