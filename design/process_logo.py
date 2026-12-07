"""Turn the supplied HZ logo into clean, transparent app assets.

Source: design/logo-source.jpg (black mark on white).
Output: docs PNGs, in-app mark, adaptive-icon foreground and splash icon.
"""
from PIL import Image, ImageDraw, ImageFilter
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
DOCS = os.path.join(ROOT, "..", "docs")
DRAWABLE = os.path.join(ROOT, "..", "app", "src", "main", "res", "drawable-nodpi")
os.makedirs(DOCS, exist_ok=True)
os.makedirs(DRAWABLE, exist_ok=True)


def load_mark():
    source = Image.open(os.path.join(ROOT, "logo-source.jpg")).convert("L")
    # White background -> transparent, black mark -> opaque. Soft edges kept.
    lut = []
    for value in range(256):
        if value >= 238:
            alpha = 0
        elif value <= 12:
            alpha = 255
        else:
            alpha = round((238 - value) * 255 / (238 - 12))
        lut.append(alpha)
    alpha = source.point(lut)
    bbox = alpha.point(lambda v: 255 if v > 18 else 0).getbbox()
    alpha = alpha.crop(bbox)
    master = Image.new("RGBA", alpha.size, (0, 0, 0, 0))
    master.putalpha(alpha)
    return master


def paste_centered(canvas, mark, height, color=(0, 0, 0, 255)):
    ratio = height / mark.height
    width = round(mark.width * ratio)
    resized = mark.resize((width, height), Image.LANCZOS)
    tinted = Image.new("RGBA", resized.size, color)
    tinted.putalpha(resized.getchannel("A"))
    x = (canvas.width - width) // 2
    y = (canvas.height - height) // 2
    canvas.alpha_composite(tinted, (x, y))
    return canvas


def transparent(size, height, color):
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    return paste_centered(canvas, MARK, height, color)


def gradient_canvas(size):
    top = (139, 124, 255)
    bottom = (36, 25, 122)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    px = img.load()
    for y in range(size):
        t = y / (size - 1)
        color = tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        for x in range(size):
            px[x, y] = (*color, 255)

    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse(
        [-size * 0.22, -size * 0.30, size * 0.58, size * 0.48],
        fill=(255, 255, 255, 32),
    )
    gd.ellipse(
        [size * 0.55, size * 0.52, size * 1.22, size * 1.20],
        fill=(52, 228, 208, 36),
    )
    glow = glow.filter(ImageFilter.GaussianBlur(size / 40))
    return Image.alpha_composite(img, glow)


MARK = load_mark()
print("mark size", MARK.size)

# Documentation / README
transparent(512, 430, (11, 11, 18, 255)).save(os.path.join(DOCS, "logo.png"))
transparent(512, 430, (255, 255, 255, 255)).save(os.path.join(DOCS, "logo-white.png"))

icon = gradient_canvas(512)
paste_centered(icon, MARK, 300, (255, 255, 255, 255))
icon.save(os.path.join(DOCS, "icon-512.png"))

# In-app mark: nearly fills its square so 28dp icons stay readable
transparent(512, 460, (255, 255, 255, 255)).save(
    os.path.join(DRAWABLE, "ic_logo_mark.png")
)

# Adaptive icon foreground: 432px canvas, content inside the 66dp safe zone
transparent(432, 250, (255, 255, 255, 255)).save(
    os.path.join(DRAWABLE, "ic_launcher_foreground.png")
)

# Splash icon (icon background comes from windowSplashScreenIconBackgroundColor)
transparent(432, 258, (255, 255, 255, 255)).save(
    os.path.join(DRAWABLE, "ic_splash.png")
)

print("wrote docs and drawable-nodpi assets")
