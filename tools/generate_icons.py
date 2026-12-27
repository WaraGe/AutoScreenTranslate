#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generate launcher icon PNGs (and README SVGs) from text source.

The repository is pushed through a text-only snapshot channel, so binary
PNGs cannot be committed. This script is the source of truth for the
icons: build.sh runs it before compiling resources, producing
res/drawable-nodpi/ic_launcher_*.png (512x512).

Glyphs (中 / 한) are drawn with shapes, not fonts, so the result is
identical on any machine. Requires Pillow for PNG output.

Usage:
    python3 tools/generate_icons.py            # PNGs into res/drawable-nodpi/
    python3 tools/generate_icons.py --assets   # also write assets/*.svg
"""
import os
import sys

# name -> (gradient top, gradient bottom, accent triangle)
ICONS = {
    "ic_launcher_main": ((0, 150, 143), (0, 105, 145), (255, 193, 7)),
    "ic_launcher_alt1": ((248, 101, 6), (232, 55, 18), (255, 235, 59)),
    "ic_launcher_alt2": ((58, 75, 200), (33, 44, 137), (255, 193, 7)),
    "ic_launcher_alt3": ((55, 55, 60), (10, 10, 12), (0, 200, 190)),
    "ic_launcher_alt4": ((140, 90, 250), (81, 47, 181), (255, 213, 79)),
    "ic_launcher_alt5": ((0, 140, 110), (0, 80, 67), (255, 241, 118)),
}
DARK = (18, 32, 42)
WHITE = (255, 255, 255)
S = 512  # output size; draw at 2x for antialiasing
SS = 2


def _lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def draw_icon(top, bottom, accent, size=S):
    from PIL import Image, ImageDraw

    n = size * SS
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    # diagonal gradient
    grad = Image.new("RGB", (n, n))
    gp = grad.load()
    for y in range(n):
        for x in range(0, n, 4):
            c = _lerp(top, bottom, (x + y) / (2 * n))
            for dx in range(4):
                if x + dx < n:
                    gp[x + dx, y] = c
    mask = Image.new("L", (n, n), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, n - 1, n - 1],
                                            radius=int(n * 0.22), fill=255)
    img.paste(grad, (0, 0), mask)
    d = ImageDraw.Draw(img)

    def r(v):
        return v * n / 512.0

    # white speech bubble (top-left) with tail
    d.rounded_rectangle([r(56), r(76), r(300), r(282)], radius=r(28), fill=WHITE)
    d.polygon([(r(86), r(280)), (r(86), r(318)), (r(132), r(280))], fill=WHITE)
    # 中 glyph in teal-dark, drawn as strokes
    ink = _lerp(top, DARK, 0.35)
    w = r(13)
    d.rectangle([r(118), r(146), r(238), r(146) + w], fill=ink)   # top bar
    d.rectangle([r(118), r(146), r(118) + w, r(222)], fill=ink)   # left
    d.rectangle([r(238) - w, r(146), r(238), r(222)], fill=ink)   # right
    d.rectangle([r(118), r(222) - w, r(238), r(222)], fill=ink)   # bottom bar
    d.rectangle([r(178) - w / 2, r(116), r(178) + w / 2, r(256)], fill=ink)  # spine

    # dark speech bubble (bottom-right) with tail
    d.rounded_rectangle([r(216), r(238), r(462), r(448)], radius=r(28), fill=DARK)
    d.polygon([(r(252), r(446)), (r(252), r(484)), (r(300), r(446))], fill=DARK)
    # 한 glyph in white, drawn as strokes
    w = r(11)
    d.rectangle([r(282), r(296), r(372), r(296) + w], fill=WHITE)  # ㅎ top bar
    d.rectangle([r(322), r(272), r(322) + w, r(296)], fill=WHITE)  # ㅎ stem
    d.ellipse([r(296), r(318), r(358), r(368)], outline=WHITE, width=int(w))  # ㅇ
    d.rectangle([r(398), r(272), r(398) + w, r(384)], fill=WHITE)  # ㅏ stem
    d.rectangle([r(398), r(322), r(432), r(322) + w], fill=WHITE)  # ㅏ tick
    d.rectangle([r(300), r(392), r(300) + w, r(430)], fill=WHITE)  # ㄴ left
    d.rectangle([r(300), r(430) - w, r(396), r(430)], fill=WHITE)  # ㄴ bottom

    # accent triangle between bubbles
    d.polygon([(r(238), r(218)), (r(282), r(218)), (r(260), r(254))], fill=accent)
    return img.resize((size, size), Image.LANCZOS)


def _hex(c):
    return "#%02x%02x%02x" % c


def icon_svg(top, bottom, accent):
    ink = _hex(_lerp(top, DARK, 0.35))
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="{_hex(top)}"/>
      <stop offset="1" stop-color="{_hex(bottom)}"/>
    </linearGradient>
  </defs>
  <rect width="512" height="512" rx="113" fill="url(#g)"/>
  <rect x="56" y="76" width="244" height="206" rx="28" fill="#ffffff"/>
  <polygon points="86,280 86,318 132,280" fill="#ffffff"/>
  <g fill="{ink}">
    <rect x="118" y="146" width="120" height="13"/>
    <rect x="118" y="146" width="13" height="76"/>
    <rect x="225" y="146" width="13" height="76"/>
    <rect x="118" y="209" width="120" height="13"/>
    <rect x="171.5" y="116" width="13" height="140"/>
  </g>
  <rect x="216" y="238" width="246" height="210" rx="28" fill="{_hex(DARK)}"/>
  <polygon points="252,446 252,484 300,446" fill="{_hex(DARK)}"/>
  <g fill="#ffffff">
    <rect x="282" y="296" width="90" height="11"/>
    <rect x="322" y="272" width="11" height="24"/>
    <rect x="398" y="272" width="11" height="112"/>
    <rect x="398" y="322" width="34" height="11"/>
    <rect x="300" y="392" width="11" height="38"/>
    <rect x="300" y="419" width="96" height="11"/>
  </g>
  <ellipse cx="327" cy="343" rx="31" ry="25" fill="none" stroke="#ffffff" stroke-width="11"/>
  <polygon points="238,218 282,218 260,254" fill="{_hex(accent)}"/>
</svg>
'''


def banner_svg():
    top, bottom, accent = ICONS["ic_launcher_main"]
    icon = icon_svg(top, bottom, accent)
    inner = icon.split("\n", 1)[1].rsplit("</svg>", 1)[0]
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1280 640">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#006d77"/>
      <stop offset="1" stop-color="#003f66"/>
    </linearGradient>
  </defs>
  <rect width="1280" height="640" fill="url(#bg)"/>
  <g transform="translate(110,130) scale(0.74)">{inner}</g>
  <text x="540" y="285" font-family="sans-serif" font-size="64" fill="#ffffff">AutoScreenTranslate</text>
  <text x="540" y="375" font-family="sans-serif" font-size="44" fill="#cfe8ec">스크롤이 멈추면, 화면이 한국어로</text>
  <text x="540" y="450" font-family="sans-serif" font-size="34" fill="#a8ccd4">타오바오 중국어 자동 번역 · 온디바이스 OCR</text>
</svg>
'''


def main():
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    out_dir = os.path.join(root, "res", "drawable-nodpi")
    os.makedirs(out_dir, exist_ok=True)
    for name, (top, bottom, accent) in ICONS.items():
        draw_icon(top, bottom, accent).save(os.path.join(out_dir, name + ".png"))
        print("generated", name + ".png")
    if "--assets" in sys.argv:
        icons_dir = os.path.join(root, "assets", "icons")
        os.makedirs(icons_dir, exist_ok=True)
        for name, (top, bottom, accent) in ICONS.items():
            with open(os.path.join(icons_dir, name + ".svg"), "w") as f:
                f.write(icon_svg(top, bottom, accent))
        with open(os.path.join(root, "assets", "banner.svg"), "w") as f:
            f.write(banner_svg())
        print("generated assets/*.svg")


if __name__ == "__main__":
    main()
