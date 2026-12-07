"""Compose the exported screen PNGs into one overview image for the README."""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "docs" / "screenshots"
OUT = SRC / "overview.png"

FILES = [
    ("01-home.png", "01 — Home"),
    ("02-search.png", "02 — Search"),
    ("03-player.png", "03 — Now Playing"),
    ("04-library.png", "04 — Koleksi"),
]
WIDTH = 600
PAD, GAP, LABEL_H = 72, 56, 64


def main() -> None:
    images = []
    for name, label in FILES:
        image = Image.open(SRC / name).convert("RGB")
        height = round(image.height * WIDTH / image.width)
        images.append((image.resize((WIDTH, height), Image.LANCZOS), label))

    height = images[0][0].height
    sheet = Image.new(
        "RGB",
        (PAD * 2 + WIDTH * len(images) + GAP * (len(images) - 1), PAD * 2 + height + LABEL_H),
        "#08080C",
    )
    draw = ImageDraw.Draw(sheet)

    font_path = Path("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
    font = ImageFont.truetype(str(font_path), 26) if font_path.exists() else ImageFont.load_default()

    x = PAD
    for image, label in images:
        sheet.paste(image, (x, PAD))
        draw.text((x + 4, PAD + height + 18), label, font=font, fill="#B9B3CF")
        x += WIDTH + GAP

    sheet.save(OUT, optimize=True)
    print(f"wrote {OUT} ({sheet.width}x{sheet.height})")


if __name__ == "__main__":
    main()
