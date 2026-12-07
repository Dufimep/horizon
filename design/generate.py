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

def mini_player(dark=False, y=690, title="Sialan", artist="Juicy Luicy"):
    bg = DARK_CARD if dark else LIGHT_CARD
    c = DARK_TEXT if dark else LIGHT_TEXT
    m = DARK_MUTED if dark else LIGHT_MUTED
    on = DARK_TEXT if dark else LIGHT_TEXT
    return {
        "type": "frame", "x": 16, "y": y, "width": 358, "height": 72,
        "name": "Mini player", "props": {"fill": bg, "cornerRadius": 20}, "children": [
            artwork(12, 12, 48, 13, c1="#7263FF", c2="#00C2C7", dark=dark),
            text(72, 16, title, 15, 600, c, width=180, max_lines=1),
            text(72, 40, artist, 12, 400, m, width=180, max_lines=1),
            {"type": "rectangle", "x": 268, "y": 24, "width": 6, "height": 22,
             "props": {"fill": on, "cornerRadius": 2}},
            {"type": "rectangle", "x": 280, "y": 24, "width": 6, "height": 22,
             "props": {"fill": on, "cornerRadius": 2}},
            vec(304, 24, ICON_NEXT, on, w=20, h=22),
        ],
    }

def track_row(x, y, w, title, artist, dur, dark=False, active=False):
    c = DARK_TEXT if dark else LIGHT_TEXT
    m = DARK_MUTED if dark else LIGHT_MUTED
    tcol = ACCENT_SOFT if (active and dark) else (ACCENT if active else c)
    dur_w = 44
    return {
        "type": "frame", "x": x, "y": y, "width": w, "height": 60,
        "name": f"Row {title[:18]}", "props": {"fill": "none"}, "children": [
            artwork(0, 2, 56, 14, c1="#7263FF", c2="#00C2C7", dark=dark),
            text(70, 8, title, 15, 600, tcol, width=w - 70 - dur_w - 8),
            text(70, 31, artist, 12, 400, m, width=w - 70 - dur_w - 8),
            text(w - dur_w, 20, dur, 11, 500, m, width=dur_w, align="right"),
        ],
    }

# ---------------- HOME (light) ----------------
home_children = []
home_children += status_bar(False)
home_children.append(ellipse(24, 56, 30, 30, ACCENT))
home_children.append(vec(31, 63, "M2 3 L2 11 L10 7 Z", "#FFFFFF", w=12, h=12))
home_children.append(text(64, 62, "HORIZON", 12, 700, ACCENT, ls=3, width=160))
home_children.append(text(24, 100, "Musik tanpa\ngangguan.", 38, 700, LIGHT_TEXT, width=340, lh="110%"))
home_children.append(text(24, 206, "Cari lagu dari YouTube Music, putar di latar\nbelakang, tanpa iklan.", 14, 400, LIGHT_MUTED, width=330, lh="150%"))
home_children.append(rect(24, 276, 342, 60, ACCENT, 22, name="Search"))
home_children.append(vec(44, 296, ICON_SEARCH, "none", stroke="#FFFFFF", sw=2, cap="round"))
home_children.append(text(76, 299, "Cari lagu, artis, atau album", 15, 500, "#FFFFFF", width=240))
chip_y = 356
chips = [("Tulus", 24, 74), ("Sheila On 7", 108, 118), ("Bernadya", 236, 96)]
for label, x, w in chips:
    home_children.append(rect(x, chip_y, w, 36, LIGHT_CARD, 18))
    home_children.append(text(x, chip_y + 10, label, 12, 500, LIGHT_MUTED, width=w, align="center"))
home_children.append(text(24, 416, "Baru diputar", 20, 600, LIGHT_TEXT))
home_children.append(text(300, 422, "3 lagu", 11, 500, LIGHT_MUTED, width=66, align="right"))
home_children.append(track_row(24, 452, 342, "Untungnya, Hidup Tetap...", "Bernadya", "3:03", dark=False, active=True))
home_children.append(track_row(24, 520, 342, "Kita Buat Menyenangkan", "Bernadya", "4:10"))
home_children.append(track_row(24, 588, 342, "Hati-Hati di Jalan", "Tulus", "4:03"))
home_children.append(mini_player(False))
home_children.append(rect(22, 758, 346, 1, "#E7E2F2"))
home_children.append(nav_bar(False, active=0))

home = {"type": "frame", "x": 0, "y": 0, "width": 390, "height": 844, "name": "01 Home",
        "props": {"fill": LIGHT_BG, "cornerRadius": 36, "clip": True}, "children": home_children}

# ---------------- SEARCH (dark) ----------------
search_children = []
search_children += status_bar(True)
search_children.append(text(24, 52, "Cari", 28, 700, DARK_TEXT))
search_children.append(rect(24, 106, 342, 56, DARK_CARD, 28, name="Search field"))
search_children.append(vec(44, 124, ICON_SEARCH, "none", stroke=DARK_MUTED, sw=2, cap="round"))
search_children.append(text(76, 127, "Cari di YouTube Music", 14, 400, DARK_MUTED, width=260))
search_children.append(text(24, 184, '6 HASIL UNTUK "BERNADYA"', 10, 600, ACCENT_SOFT, ls=1.4, width=300))
rows = [
    ("Untungnya, Hidup Harus...", "Bernadya", "3:03", True),
    ("Kita Buat Menyenangkan", "Bernadya", "4:10", False),
    ("Kata Mereka Ini Berlebihan", "Bernadya", "3:12", False),
    ("Sisakan Satu Untukku", "Celine & Nadya", "4:08", False),
    ("Lebih Beruntung Sedikit", "Bernadya", "4:02", False),
]
y = 212
for title, artist, dur, active in rows:
    search_children.append(track_row(24, y, 342, title, artist, dur, dark=True, active=active))
    y += 68

search_children.append(text(24, 578, "COBA CARI", 10, 600, DARK_MUTED, ls=1.4, width=200))
chip2 = [("Tulus", 24, 76), ("NIKI", 108, 66), ("Hindia", 182, 80)]
for label, x, w in chip2:
    search_children.append(rect(x, 600, w, 36, DARK_CARD, 18))
    search_children.append(text(x, 610, label, 12, 500, DARK_MUTED, width=w, align="center"))

search_children.append(mini_player(True, title="Kata Mereka Ini Berlebihan", artist="Bernadya"))
search_children.append(rect(22, 758, 346, 1, DARK_LINE))
search_children.append(nav_bar(True, active=1))

search = {"type": "frame", "x": 430, "y": 0, "width": 390, "height": 844, "name": "02 Search",
          "props": {"fill": DARK_BG, "cornerRadius": 36, "clip": True}, "children": search_children}

# ---------------- PLAYER (dark) ----------------
player_children = []
player_children.append(ellipse(-100, -150, 590, 430, "#4136C9", opacity=0.45))
player_children.append(ellipse(120, -120, 380, 300, "#004F52", opacity=0.35))
player_children.append(vec(24, 44, ICON_CHEVRON_DOWN, "none", stroke=DARK_TEXT, sw=2.4, cap="round"))
player_children.append(text(130, 42, "SEDANG DIPUTAR", 9, 600, DARK_MUTED, ls=1.6, width=130, align="center"))
player_children.append(text(130, 58, "YouTube Music", 11, 600, ACCENT_SOFT, width=130, align="center"))
player_children.append(artwork(40, 118, 310, 28, base="#5B4FE8", c1="#00C2C7", c2="#FF7263", dark=True))
player_children.append(text(40, 460, "Untungnya, Hidup\nHarus Tetap Berjalan", 22, 700, DARK_TEXT, width=330, lh="122%"))
player_children.append(text(40, 526, "Bernadya", 14, 400, DARK_MUTED, width=300))
# progress
player_children.append(rect(40, 574, 310, 4, DARK_LINE, 2))
player_children.append(rect(40, 574, 124, 4, ACCENT_SOFT, 2))
player_children.append(ellipse(158, 568, 16, 16, ACCENT_SOFT))
player_children.append(text(40, 590, "1:14", 10, 500, DARK_MUTED, width=60))
player_children.append(text(290, 590, "3:03", 10, 500, DARK_MUTED, width=60, align="right"))
# controls
player_children.append(vec(96, 640, ICON_PREV, DARK_TEXT, w=24, h=28))
player_children.append(ellipse(159, 624, 72, 72, ACCENT_SOFT))
player_children.append({"type": "rectangle", "x": 185, "y": 644, "width": 6, "height": 32,
                        "props": {"fill": "#2A2278", "cornerRadius": 2}})
player_children.append({"type": "rectangle", "x": 197, "y": 644, "width": 6, "height": 32,
                        "props": {"fill": "#2A2278", "cornerRadius": 2}})
player_children.append(vec(272, 640, ICON_NEXT, DARK_TEXT, w=24, h=28))
# secondary actions
player_children.append(rect(40, 730, 150, 48, DARK_CARD, 18))
player_children.append(text(40, 745, "Lirik", 13, 600, DARK_TEXT, width=150, align="center"))
player_children.append(rect(200, 730, 150, 48, DARK_CARD, 18))
player_children.append(text(200, 745, "Antrean", 13, 600, DARK_TEXT, width=150, align="center"))
player_children.append(rect(135, 816, 120, 4, DARK_LINE, 2))

player = {"type": "frame", "x": 860, "y": 0, "width": 390, "height": 844, "name": "03 Now Playing",
          "props": {"fill": DARK_BG, "cornerRadius": 36, "clip": True}, "children": player_children}

# Page: three separate top-level frames (exported individually)
add("node.create", type="frame", name="01 Home", x=0, y=0, width=390, height=844,
    props={"fill": LIGHT_BG, "cornerRadius": 36, "clip": True}, children=home_children)
add("node.create", type="frame", name="02 Search", x=440, y=0, width=390, height=844,
    props={"fill": DARK_BG, "cornerRadius": 36, "clip": True}, children=search_children)
add("node.create", type="frame", name="03 Now Playing", x=880, y=0, width=390, height=844,
    props={"fill": DARK_BG, "cornerRadius": 36, "clip": True}, children=player_children)

script = os.path.join(os.path.dirname(os.path.abspath(__file__)), "horizon-v0.1.json")
with open(script, "w", encoding="utf-8") as f:
    json.dump(cmds, f, ensure_ascii=False, indent=1)
print(f"wrote {script} with {len(cmds)} top-level command(s)")
