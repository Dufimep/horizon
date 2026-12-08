import json, os

# Palette
LIGHT_BG = "#FBF8FF"
LIGHT_TEXT = "#1B1B21"
LIGHT_MUTED = "#5F5C71"
LIGHT_CARD = "#F1EDFB"
LIGHT_CARD2 = "#E9E4F8"
ACCENT = "#5B4FE8"
ACCENT_SOFT = "#C5C0FF"
DARK_BG = "#101015"
DARK_TEXT = "#E6E1E9"
DARK_MUTED = "#9E9AAB"
DARK_CARD = "#1D1D26"
DARK_LINE = "#2B2B36"

cmds = []

def add(command, **params):
    cmds.append({"command": command, "params": params})

def text(x, y, s, size=14, weight=400, color=LIGHT_TEXT, width=None, name=None,
         ls=None, lh=None, align=None, opacity=None, max_lines=None):
    props = {"fontSize": size, "fontWeight": weight, "fill": color}
    if ls is not None: props["letterSpacing"] = ls
    if lh is not None: props["lineHeight"] = lh
    if align is not None: props["textAlign"] = align
    if opacity is not None: props["opacity"] = opacity
    if max_lines is not None:
        props["maxLines"] = max_lines
        props["textAutoResize"] = "truncate"
    p = {"type": "text", "x": x, "y": y, "text": s, "props": props}
    if width is not None: p["width"] = width
    if name is not None: p["name"] = name
    return p

def rect(x, y, w, h, fill, r=0, name=None, opacity=None, stroke=None, sw=None):
    props = {"fill": fill}
    if r: props["cornerRadius"] = r
    if opacity is not None: props["opacity"] = opacity
    if stroke is not None:
        props["stroke"] = stroke
        props["fill"] = "none"
        props["strokeWeight"] = sw or 1.5
    p = {"type": "rectangle", "x": x, "y": y, "width": w, "height": h, "props": props}
    if name: p["name"] = name
    return p

def ellipse(x, y, w, h, fill, opacity=None, stroke=None, sw=None):
    props = {"fill": fill}
    if opacity is not None: props["opacity"] = opacity
    if stroke is not None:
        props["fill"] = "none"; props["stroke"] = stroke; props["strokeWeight"] = sw or 1.5
    return {"type": "ellipse", "x": x, "y": y, "width": w, "height": h, "props": props}

def vec(x, y, path, fill, w=None, h=None, stroke=None, sw=None, opacity=None, cap=None):
    props = {"fill": fill if stroke is None else "none"}
    if stroke is not None:
        props["stroke"] = stroke
        props["strokeWeight"] = sw or 2
        if cap: props["strokeCap"] = cap
    if opacity is not None: props["opacity"] = opacity
    p = {"type": "vector", "x": x, "y": y, "path": path, "props": props}
    if w: p["width"] = w
    if h: p["height"] = h
    return p

ICON_PLAY = "M8 4 L20 12 L8 20 Z"
ICON_NEXT = "M5 4 L15 12 L5 20 Z M17 4 h3 v16 h-3 Z"
ICON_PREV = "M19 4 L9 12 L19 20 Z M4 4 h3 v16 h-3 Z"
ICON_SEARCH = "M11 4 a7 7 0 1 0 0.01 0 Z M16 16 L21 21"
ICON_CHEVRON_DOWN = "M6 9 L12 15 L18 9"
ICON_HOME = "M4 11 L12 4 L20 11 V20 H14 V14 H10 V20 H4 Z"
ICON_LIBRARY = "M5 6 h3 v12 h-3 Z M10.5 6 h3 v12 h-3 Z M16 6 h3 v12 h-3 Z"
ICON_SLIDERS = "M5 7 h14 M5 12 h14 M5 17 h14"
ICON_NOTE = "M9 17 V5 l9-2 v12 M9 17 a2.4 2.4 0 1 0 0.01 0 Z M18 15 a2.4 2.4 0 1 0 0.01 0 Z"
ICON_HEART = "M12 20 C4 14 3 8 7 6 C9 5 12 7 12 9 C12 7 15 5 17 6 C21 8 20 14 12 20 Z"
ICON_HEADPHONES = "M4 14 v-2 a8 8 0 0 1 16 0 v2 M4 14 h3 v6 h-3 Z M17 14 h3 v6 h-3 Z"
ICON_BOLT = "M13 3 L6 14 h5 l-1 7 8-12 h-5 Z"
ICON_ALBUM = "M12 4 a8 8 0 1 0 0.01 0 Z M12 10 a2 2 0 1 0 0.01 0 Z"
ICON_SHARE = "M7 12 a1.6 1.6 0 1 0 0.01 0 Z M18 6 a1.6 1.6 0 1 0 0.01 0 Z M18 18 a1.6 1.6 0 1 0 0.01 0 Z M8.4 11.2 L16.6 6.8 M8.4 12.8 L16.6 17.2"
ICON_SHUFFLE = "M4 7 h4 l8 10 h4 M4 17 h4 l2-2.5 M15 7 h5 M20 7 l-2-2 M20 7 l-2 2 M20 17 l-2-2 M20 17 l-2 2"
ICON_REPEAT = "M6 8 h10 a3 3 0 0 1 3 3 M19 16 H9 a3 3 0 0 1-3-3 M16 5 l3 3 -3 3 M8 19 l-3-3 3-3"
ICON_QUEUE = "M4 7 h12 M4 12 h12 M4 17 h8 M18 12 l5 3 -5 3 Z"
ICON_LYRICS = "M5 5 h14 v10 h-7 l-3 4 v-4 h-4 Z M9 9 h6 M9 12 h4"
ICON_LOGO = "M6 3 V13.5 M18 3 V13.5 M12 4.8 a7 7 0 1 0 0.01 0 Z M12.6 12.4 C11 15 8.2 16.8 6 17.8 C8.6 19.8 12.5 19.2 14.5 17.6"

def artwork(x, y, size, r, base=ACCENT, c1="#00C2C7", c2="#FF7263", dark=False):
    note = "#FFFFFF"
    return {
        "type": "frame", "x": x, "y": y, "width": size, "height": size,
        "name": "Artwork", "props": {"fill": base, "cornerRadius": r, "clip": True},
        "children": [
            ellipse(-size * 0.28, -size * 0.22, size * 0.95, size * 0.95, c1, opacity=0.55),
            ellipse(size * 0.42, size * 0.34, size * 0.9, size * 0.9, c2, opacity=0.42),
            ellipse(size * 0.08, size * 0.38, size * 0.6, size * 0.6, "#FFFFFF", opacity=0.10),
            {"type": "ellipse", "x": size * 0.3, "y": size * 0.62, "width": size * 0.16,
             "height": size * 0.12, "props": {"fill": note}},
            {"type": "rectangle", "x": size * 0.44, "y": size * 0.28, "width": size * 0.035,
             "height": size * 0.38, "props": {"fill": note}},
            {"type": "vector", "x": size * 0.44, "y": size * 0.28,
             "path": f"M0 0 L{size*0.13} {size*0.05} L0 {size*0.16} Z",
             "props": {"fill": note}},
        ],
    }

def status_bar(dark=False, y=16):
    c = DARK_TEXT if dark else LIGHT_TEXT
    return [
        text(28, y, "9:41", 12, 600, c, name="Clock"),
        rect(330, y + 4, 30, 10, "none", 3, stroke=c, sw=1.2),
        rect(333, y + 8, 20, 3, c, 1.5),
        rect(363, y + 7, 2, 4, c, 1),
    ]

def nav_bar(dark=False, active=0):
    bg = DARK_BG if dark else LIGHT_BG
    on = ACCENT_SOFT if dark else ACCENT
    off = "#6E6A7B" if dark else "#8B8798"
    items = [("Beranda", ICON_HOME), ("Cari", ICON_SEARCH), ("Koleksi", ICON_LIBRARY), ("Atur", ICON_SLIDERS)]
    children = [rect(0, 0, 390, 1, DARK_LINE if dark else "#E7E2F2")]
    xs = [52, 146, 240, 334]
    for i, ((label, path), cx) in enumerate(zip(items, xs)):
        col = on if i == active else off
        if path == ICON_SEARCH:
            children.append(vec(cx - 11, 12, path, "none", stroke=col, sw=2, cap="round"))
        else:
            children.append(vec(cx - 11, 12, path, col, w=22, h=22))
        children.append(text(cx - 30, 40, label, 10, 500, col, width=60, align="center"))
    return {"type": "frame", "x": 0, "y": 782, "width": 390, "height": 62,
            "name": "Bottom nav", "props": {"fill": bg}, "children": children}

def mini_player(dark=False, y=690, title="Sialan", artist="Juicy Luicy", progress=0.34):
    bg = DARK_CARD if dark else LIGHT_CARD
    c = DARK_TEXT if dark else LIGHT_TEXT
    m = DARK_MUTED if dark else LIGHT_MUTED
    on = DARK_TEXT if dark else LIGHT_TEXT
    return {
        "type": "frame", "x": 14, "y": y, "width": 362, "height": 74,
        "name": "Mini player", "props": {"fill": bg, "cornerRadius": 24, "clip": True}, "children": [
            artwork(9, 9, 52, 15, c1="#7263FF", c2="#00C2C7", dark=dark),
            text(71, 16, title, 14, 600, c, width=190, max_lines=1),
            text(71, 38, artist, 11, 400, m, width=190, max_lines=1),
            vec(276, 24, ICON_PLAY, on, w=16, h=20),
            vec(312, 24, ICON_NEXT, on, w=20, h=22),
            rect(0, 71, 362, 3, "#E0DAF2" if not dark else DARK_LINE, 1.5),
            rect(0, 71, 362 * progress, 3, ACCENT_SOFT if dark else ACCENT, 1.5),
        ],
    }

def track_row(x, y, w, title, artist, dur, dark=False, active=False, index=None, favorite=False):
    c = DARK_TEXT if dark else LIGHT_TEXT
    m = DARK_MUTED if dark else LIGHT_MUTED
    tcol = ACCENT_SOFT if (active and dark) else (ACCENT if active else c)
    dur_w = 44
    offset = 26 if index is not None else 0
    children = []
    if index is not None:
        children.append(text(0, 20, index, 9, 600, m, width=20))
    children += [
        artwork(offset, 2, 56, 15, c1="#7263FF", c2="#00C2C7", dark=dark),
        text(offset + 70, 8, title, 14, 600, tcol, width=w - offset - 70 - dur_w - 8, max_lines=1),
        text(offset + 70, 31, artist, 11, 400, m, width=w - offset - 70 - dur_w - 8, max_lines=1),
    ]
    if favorite:
        children.append(vec(w - 36, 14, ICON_HEART, ACCENT if not dark else ACCENT_SOFT, w=20, h=20))
    elif active:
        for i, hh in enumerate((8, 14, 10)):
            children.append(rect(w - dur_w + i * 5, 24 - hh / 2, 3, hh, tcol, 1.5))
    else:
        children.append(text(w - dur_w, 20, dur, 10, 500, m, width=dur_w, align="right"))
    return {
        "type": "frame", "x": x, "y": y, "width": w, "height": 60,
        "name": f"Row {title[:18]}", "props": {"fill": "none"}, "children": children,
    }

def genre_tile(x, y, w, h, label, sub, base, c1, icon, dark=False):
    return {
        "type": "frame", "x": x, "y": y, "width": w, "height": h,
        "name": f"Genre {label}", "props": {"fill": base, "cornerRadius": 20, "clip": True},
        "children": [
            ellipse(w * 0.55, -h * 0.55, w * 0.9, w * 0.9, "#FFFFFF", opacity=0.13),
            ellipse(-w * 0.3, h * 0.55, w * 0.8, w * 0.8, "#000000", opacity=0.07),
            rect(12, 12, 28, 28, "#FFFFFF", 14, opacity=0.20),
            vec(18, 18, icon, "#FFFFFF", w=16, h=16),
            text(12, h - 38, label, 13, 600, "#FFFFFF", width=w - 24, max_lines=1),
            text(12, h - 22, sub, 9, 400, "#FFFFFF", width=w - 24, opacity=0.72, max_lines=1),
        ],
    }

# ---------------- HOME (light) ----------------
home_children = []
home_children.append(ellipse(-120, -150, 460, 330, "#7C6CFF", opacity=0.20))
home_children.append(ellipse(180, -110, 330, 260, "#34E4D0", opacity=0.16))
home_children.append(ellipse(210, 300, 300, 240, "#FF8FB1", opacity=0.10))
home_children += status_bar(False)

# Header
home_children.append(ellipse(24, 50, 38, 38, ACCENT))
home_children.append(text(24, 59, "HZ", 13, 800, "#FFFFFF", width=38, align="center"))
home_children.append(text(74, 56, "HORIZON", 11, 700, LIGHT_TEXT, ls=3, width=170))
home_children.append(text(74, 73, "music, without noise", 9, 400, LIGHT_MUTED, width=170))
home_children.append(ellipse(324, 50, 42, 42, LIGHT_CARD))
home_children.append(vec(334, 60, ICON_SEARCH, "none", stroke=LIGHT_TEXT, sw=2, cap="round"))

home_children.append(text(24, 104, "SELAMAT DATANG", 9, 700, ACCENT, ls=1.6, width=200))
home_children.append(text(24, 120, "Mau dengar apa\nhari ini?", 33, 700, LIGHT_TEXT, width=310, lh="108%"))
home_children.append(text(24, 194, "Streaming musik tanpa iklan, tanpa ribet.", 12, 400, LIGHT_MUTED, width=330))

# Search bar
home_children.append(rect(24, 220, 342, 58, LIGHT_CARD, 20, name="Search"))
home_children.append(vec(42, 239, ICON_SEARCH, "none", stroke=ACCENT, sw=2, cap="round"))
home_children.append(text(72, 243, "Cari lagu, artis, atau album", 13, 400, LIGHT_MUTED, width=220))
home_children.append(rect(292, 233, 58, 32, ACCENT, 16))
home_children.append(text(292, 241, "Cari", 11, 600, "#FFFFFF", width=58, align="center"))

# Quick chips
chip_y = 290
chips = [("Tulus", 24, 66), ("Bernadya", 98, 88), ("NIKI", 194, 58), ("Hindia", 260, 72)]
for label, x, w in chips:
    home_children.append(rect(x, chip_y, w, 34, LIGHT_CARD, 17))
    home_children.append(text(x, chip_y + 9, label, 11, 500, LIGHT_MUTED, width=w, align="center"))

# Continue card
card_y = 340
card = {
    "type": "frame", "x": 24, "y": card_y, "width": 342, "height": 156,
    "name": "Lanjutkan card", "props": {"fill": "#6B5BF0", "cornerRadius": 28, "clip": True},
    "children": [
        ellipse(-60, -70, 250, 210, "#B388FF", opacity=0.55),
        ellipse(190, 70, 220, 200, "#34E4D0", opacity=0.30),
        text(20, 18, "LANJUTKAN", 9, 700, "#FFFFFF", ls=1.6, width=180, opacity=0.85),
        text(20, 38, "Untungnya, Hidup\nHarus Tetap Berjalan", 18, 700, "#FFFFFF", width=190, lh="118%"),
        text(20, 100, "Bernadya", 11, 400, "#FFFFFF", width=170, opacity=0.75),
        ellipse(20, 118, 30, 30, "#FFFFFF", opacity=0.18, stroke="#FFFFFF", sw=1),
        vec(29, 126, ICON_PLAY, "#FFFFFF", w=11, h=13),
        text(58, 126, "Putar lagi", 11, 600, "#FFFFFF", width=120),
        artwork(236, 22, 92, 20, c1="#00C2C7", c2="#FF7263", dark=False),
    ],
}
home_children.append(card)

# Genres
home_children.append(text(24, 512, "Jelajahi genre", 19, 700, LIGHT_TEXT))
home_children.append(text(24, 537, "Pilih suasana, biar Horizon yang cari", 10, 400, LIGHT_MUTED, width=320))
gy = 558
home_children.append(genre_tile(24, gy, 106, 82, "Pop", "Hits lokal", "#FF7C93", "#FFB388", ICON_HEART))
home_children.append(genre_tile(142, gy, 106, 82, "Chill", "Santai", "#2FC9B9", "#2FC9B9", ICON_HEADPHONES))
home_children.append(genre_tile(260, gy, 106, 82, "Galau", "Mood hujan", "#7C6CFF", "#B388FF", ICON_NOTE))

home_children.append(text(24, 654, "Untukmu", 17, 700, LIGHT_TEXT))
home_children.append(text(300, 657, "SEGARKAN", 8, 600, ACCENT, width=66, align="right"))
home_children.append(text(24, 678, "Karena kamu sering memutar Bernadya", 9, 400, LIGHT_MUTED, width=280))

# Bottom
home_children.append(mini_player(False, title="Untungnya, Hidup Harus...", artist="Bernadya", progress=0.42))
home_children.append(nav_bar(False, active=0))

home = {"type": "frame", "x": 0, "y": 0, "width": 390, "height": 844, "name": "01 Home",
        "props": {"fill": LIGHT_BG, "cornerRadius": 36, "clip": True}, "children": home_children}

# ---------------- SEARCH (dark) ----------------
search_children = []
search_children.append(ellipse(-120, -170, 460, 320, "#4C6FFF", opacity=0.28))
search_children.append(ellipse(200, -120, 320, 280, "#12A594", opacity=0.20))
search_children += status_bar(True)

search_children.append(text(24, 50, "Cari", 29, 700, DARK_TEXT))
search_children.append(text(24, 86, "Temukan lagu, artis, dan album favoritmu", 11, 400, DARK_MUTED, width=270))
search_children.append(rect(306, 54, 60, 24, DARK_CARD, 12))
search_children.append(text(306, 60, "ONLINE", 8, 600, DARK_MUTED, ls=1, width=60, align="center"))

search_children.append(rect(24, 112, 342, 56, DARK_CARD, 20, name="Search field"))
search_children.append(vec(42, 130, ICON_SEARCH, "none", stroke=ACCENT_SOFT, sw=2, cap="round"))
search_children.append(text(72, 133, "Cari lagu, artis, atau album", 12, 400, DARK_MUTED, width=250))

search_children.append(text(24, 192, "Coba cari", 18, 700, DARK_TEXT))
search_children.append(text(24, 216, "Ketuk untuk langsung mencari", 10, 400, DARK_MUTED, width=250))
chip2 = [("Tulus", 24, 64), ("Bernadya", 96, 84), ("NIKI", 188, 54), ("Hindia", 250, 68)]
for label, x, w in chip2:
    search_children.append(rect(x, 236, w, 32, DARK_CARD, 16))
    search_children.append(text(x, 244, label, 10, 500, DARK_MUTED, width=w, align="center"))

search_children.append(text(24, 288, "Jelajahi genre", 18, 700, DARK_TEXT))
search_children.append(text(24, 312, "Dari galau sampai fokus kerja", 10, 400, DARK_MUTED, width=280))
search_children.append(genre_tile(24, 334, 165, 72, "Pop Indonesia", "Hits lokal", "#E86A8A", "#FFB388", ICON_HEART, dark=True))
search_children.append(genre_tile(199, 334, 167, 72, "Chill", "Santai & fokus", "#22B8AC", "#34E4D0", ICON_HEADPHONES, dark=True))
search_children.append(genre_tile(24, 416, 165, 72, "Galau", "Mood hujan", "#6B5BF0", "#B388FF", ICON_NOTE, dark=True))
search_children.append(genre_tile(199, 416, 167, 72, "Rock", "Tenaga penuh", "#FF7A45", "#FF5C8A", ICON_BOLT, dark=True))
search_children.append(genre_tile(24, 498, 165, 72, "Lo-fi", "Belajar & kerja", "#3E8BFF", "#5AC8FA", ICON_ALBUM, dark=True))
search_children.append(genre_tile(199, 498, 167, 72, "Baru", "Rilisan segar", "#8B5CF6", "#EC4899", ICON_PLAY, dark=True))

search_children.append(text(24, 592, "Terakhir diputar", 16, 700, DARK_TEXT))
search_children.append(text(280, 594, "1 lagu", 9, 500, DARK_MUTED, width=86, align="right"))
search_children.append(track_row(24, 614, 342, "Kata Mereka Ini Berlebihan", "Bernadya", "4:10", dark=True, index="01"))

search_children.append(mini_player(True, title="Kata Mereka Ini Berlebihan", artist="Bernadya", progress=0.28))
search_children.append(nav_bar(True, active=1))

search = {"type": "frame", "x": 440, "y": 0, "width": 390, "height": 844, "name": "02 Search",
          "props": {"fill": DARK_BG, "cornerRadius": 36, "clip": True}, "children": search_children}

# ---------------- PLAYER (dark) ----------------
player_children = []
player_children.append(ellipse(-120, -170, 480, 340, "#4136C9", opacity=0.48))
player_children.append(ellipse(160, -130, 350, 280, "#004F52", opacity=0.36))
player_children.append(ellipse(20, 90, 350, 350, "#7C6CFF", opacity=0.22))
player_children.append(vec(24, 42, ICON_CHEVRON_DOWN, "none", stroke=DARK_TEXT, sw=2.4, cap="round"))
player_children.append(text(120, 38, "SEDANG DIPUTAR", 8, 600, DARK_MUTED, ls=1.6, width=150, align="center"))
player_children.append(text(120, 54, "Streaming audio", 10, 600, ACCENT_SOFT, width=150, align="center"))
player_children.append(ellipse(318, 36, 40, 40, DARK_CARD))
player_children.append(vec(328, 46, ICON_SHARE, "none", stroke=DARK_TEXT, sw=1.6))

# Glow + artwork
player_children.append(ellipse(30, 84, 330, 330, "#7C6CFF", opacity=0.24))
player_children.append(ellipse(46, 100, 298, 298, "#34E4D0", opacity=0.12))
player_children.append(artwork(44, 98, 302, 28, base="#5B4FE8", c1="#00C2C7", c2="#FF7263", dark=True))

player_children.append(text(44, 426, "Untungnya, Hidup\nHarus Tetap Berjalan", 21, 700, DARK_TEXT, width=250, lh="118%"))
player_children.append(text(44, 486, "Bernadya", 12, 400, DARK_MUTED, width=250))
player_children.append(ellipse(306, 426, 40, 40, DARK_CARD))
player_children.append(vec(316, 436, ICON_HEART, DARK_TEXT, w=20, h=20))

# Lyrics preview
player_children.append(text(44, 516, "Lirik tersinkron", 10, 500, DARK_MUTED, width=240))
player_children.append(vec(330, 515, "M9 3 L15 9 L9 15", "none", stroke=DARK_MUTED, sw=1.6, cap="round"))

# Progress
player_children.append(text(44, 552, "1:14", 9, 500, DARK_MUTED, width=50))
player_children.append(text(296, 552, "-2:49", 9, 500, DARK_MUTED, width=50, align="right"))
player_children.append(rect(44, 572, 302, 4, DARK_LINE, 2))
player_children.append(rect(44, 572, 122, 4, ACCENT_SOFT, 2))
player_children.append(ellipse(159, 565, 16, 16, "#5B4FE8"))
player_children.append(ellipse(163, 569, 8, 8, "#FFFFFF"))

# Controls
player_children.append(vec(64, 616, ICON_SHUFFLE, "none", stroke=DARK_MUTED, sw=1.8, cap="round"))
player_children.append(vec(118, 604, ICON_PREV, DARK_TEXT, w=24, h=28))
player_children.append(ellipse(157, 592, 76, 76, "#7C6CFF"))
player_children.append(ellipse(157, 592, 76, 76, "none", stroke="#FFFFFF", sw=1, opacity=0.22))
player_children.append(rect(185, 612, 6, 34, "#2A2278", 3))
player_children.append(rect(197, 612, 6, 34, "#2A2278", 3))
player_children.append(vec(252, 604, ICON_NEXT, DARK_TEXT, w=24, h=28))
player_children.append(vec(316, 616, ICON_REPEAT, "none", stroke=DARK_MUTED, sw=1.8, cap="round"))

# Radio status
player_children.append(rect(44, 696, 302, 38, DARK_CARD, 15))
player_children.append(ellipse(58, 710, 8, 8, "#34D399"))
player_children.append(text(74, 708, "Radio otomatis", 10, 600, DARK_TEXT, width=150))
player_children.append(text(300, 709, "AKTIF", 8, 600, "#9CF1C8", ls=1.2, width=34, align="right"))

# Footer
player_children.append(rect(44, 752, 3, 10, "#34D399", 1.5))
player_children.append(text(56, 751, "Streaming audio · 128 kbps", 7, 500, DARK_MUTED, width=190))
player_children.append(text(300, 751, "HORIZON", 7, 600, DARK_MUTED, ls=1.6, width=48, align="right"))

player_children.append(rect(135, 812, 120, 4, DARK_LINE, 2))

player = {"type": "frame", "x": 880, "y": 0, "width": 390, "height": 844, "name": "03 Now Playing",
          "props": {"fill": DARK_BG, "cornerRadius": 36, "clip": True}, "children": player_children}


# ---------------- LIBRARY (light) ----------------
library_children = []
library_children.append(ellipse(-120, 520, 430, 330, "#7C6CFF", opacity=0.16))
library_children.append(ellipse(190, 560, 330, 260, "#34E4D0", opacity=0.14))
library_children += status_bar(False)

library_children.append(text(24, 52, "Koleksi", 30, 700, LIGHT_TEXT, width=260))
library_children.append(text(24, 92, "Favorit, playlist, riwayat, dan unduhanmu tersimpan di sini.", 11, 400, LIGHT_MUTED, width=340))

# Summary card
library_children.append({
    "type": "frame", "x": 24, "y": 118, "width": 342, "height": 140, "name": "Library summary",
    "props": {"fill": "#5B4FE8", "cornerRadius": 26, "clip": True},
    "children": [
        ellipse(250, -70, 210, 210, "#FFFFFF", opacity=0.12),
        ellipse(-50, 90, 190, 190, "#000000", opacity=0.08),
        ellipse(18, 16, 30, 30, "#FFFFFF", opacity=0.18),
        vec(25, 23, ICON_LIBRARY, "#FFFFFF", w=16, h=16),
        text(56, 18, "KOLEKSI PRIBADI", 8, 600, "#FFFFFF", ls=1.4, width=200, opacity=0.85),
        text(18, 54, "12", 26, 700, "#FFFFFF"),
        text(18, 88, "Favorit", 9, 400, "#FFFFFF", opacity=0.75),
        text(100, 54, "3", 26, 700, "#FFFFFF"),
        text(100, 88, "Playlist", 9, 400, "#FFFFFF", opacity=0.75),
        text(182, 54, "48", 26, 700, "#FFFFFF"),
        text(182, 88, "Riwayat", 9, 400, "#FFFFFF", opacity=0.75),
        text(264, 54, "7", 26, 700, "#FFFFFF"),
        text(264, 88, "Unduhan", 9, 400, "#FFFFFF", opacity=0.75),
        text(18, 112, "Cari lagu untuk menambah koleksi", 9, 500, "#FFFFFF", width=260, opacity=0.85),
    ],
})

# Tabs
library_children.append(rect(24, 274, 342, 44, LIGHT_CARD, 22))
library_children.append(rect(28, 278, 80, 36, ACCENT, 18))
library_children.append(text(28, 287, "Favorit", 10, 600, "#FFFFFF", width=80, align="center"))
library_children.append(text(110, 287, "Playlist", 10, 500, LIGHT_MUTED, width=80, align="center"))
library_children.append(text(192, 287, "Riwayat", 10, 500, LIGHT_MUTED, width=80, align="center"))
library_children.append(text(274, 287, "Unduhan", 10, 500, LIGHT_MUTED, width=80, align="center"))

# Section header
library_children.append(text(24, 338, "Favorit", 17, 700, LIGHT_TEXT))
library_children.append(text(300, 341, "PUTAR", 8, 600, ACCENT, width=66, align="right"))

rows = [
    ("Untungnya, Hidup...", "Bernadya", "3:26"),
    ("Kata Mereka Ini...", "Bernadya", "4:10"),
    ("Teh Hijau", "Tulus", "3:33"),
    ("Monokrom", "Tulus", "3:39"),
    ("Sialan", "Juicy Luicy", "3:14"),
]
for i, (title, artist, dur) in enumerate(rows):
    library_children.append(track_row(24, 362 + i * 60, 342, title, artist, dur, favorite=True))

library_children.append(mini_player(False, y=686, title="Sialan", artist="Juicy Luicy", progress=0.34))
library_children.append(nav_bar(False, active=2))

# Page: top-level frames (exported individually)
add("node.create", type="frame", name="01 Home", x=0, y=0, width=390, height=844,
    props={"fill": LIGHT_BG, "cornerRadius": 36, "clip": True}, children=home_children)
add("node.create", type="frame", name="02 Search", x=440, y=0, width=390, height=844,
    props={"fill": DARK_BG, "cornerRadius": 36, "clip": True}, children=search_children)
add("node.create", type="frame", name="03 Now Playing", x=880, y=0, width=390, height=844,
    props={"fill": DARK_BG, "cornerRadius": 36, "clip": True}, children=player_children)
add("node.create", type="frame", name="04 Library", x=1320, y=0, width=390, height=844,
    props={"fill": LIGHT_BG, "cornerRadius": 36, "clip": True}, children=library_children)

script = os.path.join(os.path.dirname(os.path.abspath(__file__)), "horizon-v0.1.json")
with open(script, "w", encoding="utf-8") as f:
    json.dump(cmds, f, ensure_ascii=False, indent=1)
print(f"wrote {script} with {len(cmds)} top-level command(s)")
