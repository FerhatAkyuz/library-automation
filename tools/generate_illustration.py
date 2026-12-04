# -*- coding: utf-8 -*-
"""Giriş ekranı çizimi (özgün, anime tarzı iki okuyucu karakter).

Kullanım:
    python tools/generate_illustration.py            # Java sınıfını üretir
    python tools/generate_illustration.py preview.svg # ek olarak SVG önizleme yazar

Çizim yalnızca yol (path) verisinden oluşur; JavaFX SVGPath düğümleriyle çizilir, ek resim dosyası gerekmez.
"""
import math
import sys
from pathlib import Path

W, H = 500, 580
S = []  # (d, fill, stroke, stroke_width, opacity)


def add(d, fill=None, stroke=None, sw=0, op=1.0):
    S.append((d, fill, stroke, sw, op))


def f(v):
    return f"{v:.1f}".rstrip("0").rstrip(".")


def circle(cx, cy, r, fill, op=1.0, stroke=None, sw=0):
    add(f"M{f(cx - r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx + r)} {f(cy)} A{f(r)} {f(r)} 0 1 0 {f(cx - r)} {f(cy)} Z",
        fill, stroke, sw, op)


def ellipse(cx, cy, rx, ry, fill, op=1.0, stroke=None, sw=0):
    add(f"M{f(cx - rx)} {f(cy)} A{f(rx)} {f(ry)} 0 1 0 {f(cx + rx)} {f(cy)} A{f(rx)} {f(ry)} 0 1 0 {f(cx - rx)} {f(cy)} Z",
        fill, stroke, sw, op)


def rrect(x, y, w, h, r, fill, op=1.0):
    add(f"M{f(x + r)} {f(y)} H{f(x + w - r)} A{f(r)} {f(r)} 0 0 1 {f(x + w)} {f(y + r)} V{f(y + h - r)} "
        f"A{f(r)} {f(r)} 0 0 1 {f(x + w - r)} {f(y + h)} H{f(x + r)} A{f(r)} {f(r)} 0 0 1 {f(x)} {f(y + h - r)} "
        f"V{f(y + r)} A{f(r)} {f(r)} 0 0 1 {f(x + r)} {f(y)} Z", fill, None, 0, op)


def poly(points, fill, op=1.0, stroke=None, sw=0):
    d = "M" + " L".join(f"{f(x)} {f(y)}" for x, y in points) + " Z"
    add(d, fill, stroke, sw, op)


def line(d, stroke, sw, op=1.0):
    add(d, None, stroke, sw, op)


def star(cx, cy, r, fill="#ffffff", op=0.9):
    k = r * 0.28
    add(f"M{f(cx)} {f(cy - r)} Q{f(cx + k)} {f(cy - k)} {f(cx + r)} {f(cy)} Q{f(cx + k)} {f(cy + k)} {f(cx)} {f(cy + r)} "
        f"Q{f(cx - k)} {f(cy + k)} {f(cx - r)} {f(cy)} Q{f(cx - k)} {f(cy - k)} {f(cx)} {f(cy - r)} Z", fill, None, 0, op)


def tilted_book(cx, cy, w, h, angle, cover, pages="#fff7e0"):
    a = math.radians(angle)
    def rot(x, y):
        return cx + x * math.cos(a) - y * math.sin(a), cy + x * math.sin(a) + y * math.cos(a)
    poly([rot(-w / 2, -h / 2), rot(w / 2, -h / 2), rot(w / 2, h / 2), rot(-w / 2, h / 2)], cover)
    poly([rot(-w / 2 + 5, h / 2 - 7), rot(w / 2, h / 2 - 7), rot(w / 2, h / 2), rot(-w / 2 + 5, h / 2)], pages)


def open_book(cx, cy, s, cover="#4338ca"):
    def p(x, y):
        return cx + x * s, cy + y * s
    poly([p(-77, -12), p(0, 3), p(77, -12), p(77, 46), p(0, 62), p(-77, 46)], cover)
    poly([p(-70, -18), p(0, -5), p(0, 50), p(-70, 37)], "#ffffff")
    poly([p(70, -18), p(0, -5), p(0, 50), p(70, 37)], "#eef2ff")
    for i in range(4):
        y0 = -4 + i * 11
        line(f"M{f(p(-60, y0)[0])} {f(p(-60, y0)[1])} L{f(p(-10, y0 + 9)[0])} {f(p(-10, y0 + 9)[1])}", "#c7d2fe", 2.6 * s)
        line(f"M{f(p(60, y0)[0])} {f(p(60, y0)[1])} L{f(p(10, y0 + 9)[0])} {f(p(10, y0 + 9)[1])}", "#c7d2fe", 2.6 * s)
    line(f"M{f(p(0, -5)[0])} {f(p(0, -5)[1])} L{f(p(0, 52)[0])} {f(p(0, 52)[1])}", "#a5b4fc", 2 * s)


SKIN, SKIN_SHADE = "#ffe2d1", "#f6c3aa"
G_HAIR, G_HI = "#3b2a6b", "#7a63c9"
B_HAIR, B_HI = "#1f2a52", "#4d68b3"

# ---------- Arka plan ----------
circle(250, 300, 235, "#ffffff", 0.07)
circle(90, 120, 70, "#ffffff", 0.06)
circle(430, 470, 90, "#ffffff", 0.05)
for (x, y, r) in [(70, 80, 11), (440, 70, 8), (460, 250, 6), (45, 330, 7), (300, 60, 6), (120, 190, 5)]:
    star(x, y, r)
tilted_book(78, 215, 52, 38, -16, "#fbbf24")
tilted_book(425, 160, 48, 36, 18, "#34d399", "#ecfdf5")
tilted_book(52, 300, 40, 30, -12, "#f472b6", "#fdf2f8")
ellipse(250, 548, 215, 15, "#0f172a", 0.22)

# ---------- Kitap yığını ----------
rrect(58, 500, 275, 42, 7, "#f59e0b"); rrect(300, 505, 28, 32, 5, "#fff7e0"); rrect(90, 512, 70, 5, 2, "#ffffff", 0.55)
rrect(84, 460, 232, 40, 7, "#fb7185"); rrect(286, 465, 26, 30, 5, "#fff1f2"); rrect(114, 472, 54, 5, 2, "#ffffff", 0.55)
rrect(104, 424, 202, 38, 7, "#38bdf8"); rrect(276, 429, 26, 28, 5, "#e0f2fe"); rrect(132, 435, 48, 5, 2, "#ffffff", 0.55)

# ---------- Kız karakter ----------
add("M132 250 C128 170 170 150 205 150 C240 150 282 170 278 250 C278 310 292 352 272 384 L138 384 C118 352 132 310 132 250 Z", G_HAIR)
rrect(178, 398, 22, 56, 10, SKIN); rrect(214, 398, 22, 56, 10, SKIN)
rrect(178, 430, 22, 24, 6, "#ffffff"); rrect(214, 430, 22, 24, 6, "#ffffff")
rrect(171, 450, 36, 14, 7, "#1e293b"); rrect(207, 450, 36, 14, 7, "#1e293b")
add("M148 388 L262 388 L290 426 L120 426 Z", "#7c6cf0")
add("M158 305 Q205 322 252 305 L264 400 L146 400 Z", "#ffffff")
add("M175 308 L205 346 L235 308 Q205 322 175 308 Z", "#6d5bd0")
circle(205, 344, 6, "#ff6b8b")
line("M162 318 Q132 345 138 372", "#ffffff", 20)
line("M248 318 Q278 345 272 372", "#ffffff", 20)
open_book(205, 352, 1.0)
circle(138, 374, 11, SKIN); circle(272, 374, 11, SKIN)
circle(205, 250, 66, SKIN)
ellipse(205, 306, 22, 6, SKIN_SHADE, 0.55)
# yüz
for ex in (180, 230):
    ellipse(ex, 262, 12, 15, "#2a1d5a")
    ellipse(ex, 266, 7, 9, "#6d5bd0")
    circle(ex - 4, 257, 4, "#ffffff")
    circle(ex + 5, 270, 2, "#ffffff", 0.9)
    line(f"M{ex - 14} 258 Q{ex} 245 {ex + 14} 258", "#1a1040", 4)
line("M168 238 Q180 232 192 237", G_HAIR, 3)
line("M218 237 Q230 232 242 238", G_HAIR, 3)
ellipse(160, 286, 11, 6, "#ff8fa3", 0.55); ellipse(250, 286, 11, 6, "#ff8fa3", 0.55)
line("M198 291 Q205 297 212 291", "#c2556b", 3)
line("M205 277 l2 4", "#e0a58e", 2)
# yan perçemler ve kakül
add("M138 255 C132 300 138 340 150 362 L168 352 C160 322 158 290 160 250 Z", G_HAIR)
add("M272 255 C278 300 272 340 260 362 L242 352 C250 322 252 290 250 250 Z", G_HAIR)
add("M139 238 C140 170 175 150 205 150 C235 150 270 170 271 238 C262 205 248 190 232 188 C228 212 214 224 205 224 "
    "C196 224 182 212 178 188 C162 190 148 205 139 238 Z", G_HAIR)
line("M160 176 Q185 160 215 163", G_HI, 5, 0.85)
poly([(262, 172), (294, 154), (294, 190)], "#ff6b8b")
poly([(262, 172), (230, 154), (230, 190)], "#ff6b8b")
circle(262, 172, 8, "#e11d48")

# ---------- Erkek karakter ----------
rrect(355, 440, 26, 84, 11, "#334155"); rrect(390, 440, 26, 84, 11, "#334155")
rrect(347, 514, 40, 17, 8, "#0f172a"); rrect(386, 514, 40, 17, 8, "#0f172a")
add("M335 335 Q385 320 435 335 L450 455 L320 455 Z", "#1e293b")
add("M368 330 L385 376 L402 330 Z", "#ffffff")
add("M385 376 l-7 12 l7 32 l7 -32 z", "#f59e0b")
line("M342 346 Q330 385 352 402", "#1e293b", 24)
line("M428 346 Q440 385 418 402", "#1e293b", 24)
open_book(385, 372, 0.78, "#0ea5e9")
circle(346, 396, 10, SKIN); circle(424, 396, 10, SKIN)
circle(327, 282, 9, SKIN); circle(443, 282, 9, SKIN)
circle(385, 270, 58, SKIN)
rrect(372, 316, 26, 18, 6, SKIN_SHADE, 0.7)
add("M326 266 C320 200 355 188 385 188 C415 188 450 200 444 266 C438 238 426 224 410 219 L398 234 L386 213 L372 234 "
    "L358 217 C344 225 333 240 326 266 Z", B_HAIR)
add("M326 266 C322 285 326 300 334 306 L340 280 Z", B_HAIR)
add("M444 266 C448 285 444 300 436 306 L430 280 Z", B_HAIR)
line("M350 205 Q372 194 396 197", B_HI, 5, 0.85)
for ex in (364, 406):
    circle(ex, 284, 15, "#ffffff", 0.22, "#1e293b", 3)
    ellipse(ex, 288, 6, 8, "#1a1a3a")
    circle(ex - 2, 284, 2.6, "#ffffff")
line("M379 284 H391", "#1e293b", 3)
line("M349 266 Q364 259 378 265", B_HAIR, 3)
line("M392 265 Q406 259 421 266", B_HAIR, 3)
ellipse(350, 302, 9, 5, "#ff8fa3", 0.5); ellipse(420, 302, 9, 5, "#ff8fa3", 0.5)
line("M377 306 Q385 312 393 306", "#c2556b", 3)

# ---------- Önde sütunlar ve parıltılar ----------
star(255, 140, 9); star(330, 330, 7); star(40, 420, 8); star(470, 410, 7)


def svg():
    parts = [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">',
             '<rect width="100%" height="100%" fill="#4f46e5"/>']
    for d, fill, stroke, sw, op in S:
        attrs = f'd="{d}" fill="{fill or "none"}"'
        if stroke:
            attrs += f' stroke="{stroke}" stroke-width="{f(sw)}" stroke-linecap="round" stroke-linejoin="round"'
        if op != 1.0:
            attrs += f' opacity="{op}"'
        parts.append(f"<path {attrs}/>")
    parts.append("</svg>")
    return "\n".join(parts)


def java():
    rows = []
    for d, fill, stroke, sw, op in S:
        rows.append('        {"%s", "%s", "%s", "%s", "%s"}' % (d, fill or "", stroke or "", f(sw), op))
    body = ",\n".join(rows)
    return f'''package com.library.ui;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Giriş ekranı ve ana sayfa için özgün çizim: kitap okuyan iki anime tarzı karakter.
 *
 * <p>Otomatik üretilmiştir ({{@code tools/generate_illustration.py}}); elle düzenlemeyin. Çizim yalnızca
 * vektör yollardan oluşur, bu yüzden ek resim dosyası gerekmez ve her boyutta keskin görünür.</p>
 */
final class LoginIllustration {{

    /** Çizimin tasarım genişliği. */
    static final double WIDTH = {W};
    /** Çizimin tasarım yüksekliği. */
    static final double HEIGHT = {H};

    /** Her satır: yol verisi, dolgu, çizgi rengi, çizgi kalınlığı, saydamlık. */
    private static final String[][] SHAPES = {{
{body}
    }};

    private LoginIllustration() {{
    }}

    /**
     * @return çizimi içeren grup (tasarım boyutunda)
     */
    static Group create() {{
        Group group = new Group();
        for (String[] shape : SHAPES) {{
            SVGPath path = new SVGPath();
            path.setContent(shape[0]);
            path.setFill(shape[1].isEmpty() ? null : Color.web(shape[1]));
            if (!shape[2].isEmpty()) {{
                path.setStroke(Color.web(shape[2]));
                path.setStrokeWidth(Double.parseDouble(shape[3]));
                path.setStrokeLineCap(StrokeLineCap.ROUND);
                path.setStrokeLineJoin(StrokeLineJoin.ROUND);
            }}
            path.setOpacity(Double.parseDouble(shape[4]));
            group.getChildren().add(path);
        }}
        return group;
    }}

    /**
     * @param scale ölçek (1 = tasarım boyutu)
     * @return ölçeklenmiş çizim; yerleşimde ölçeklenmiş boyutu kaplar
     */
    static Group createScaled(double scale) {{
        Group inner = create();
        inner.setScaleX(scale);
        inner.setScaleY(scale);
        return new Group(inner);
    }}
}}
'''


if __name__ == "__main__":
    out = Path(__file__).parent.parent / "src/main/java/com/library/ui/LoginIllustration.java"
    out.write_text(java(), encoding="utf-8")
    if len(sys.argv) > 1:
        Path(sys.argv[1]).write_text(svg(), encoding="utf-8")
    print(f"{len(S)} şekil -> {out}")
