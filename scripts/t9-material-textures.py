#!/usr/bin/env python3
"""T9 textures: Breath Gel (from the Breath Bulb, as a glowing jelly), the Breath Gel Block (slime's shape, the
gel's colours), Grazer Flank raw and cooked (vanilla mutton recoloured violet), the Wyrm Scale (an iridescent scale)
and the Floating effect icon.

Usage: python3 scripts/t9-material-textures.py <vanilla textures root>   (an unzipped client-extra jar's assets/minecraft/textures)"""
import colorsys, math, os, sys
from PIL import Image

VAN = sys.argv[1]
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures')
GEL = [(70, 12, 72), (150, 40, 150), (222, 100, 210), (255, 170, 240), (255, 236, 252)]
FLESH = [(46, 14, 40), (110, 38, 92), (172, 76, 140), (214, 132, 186), (248, 214, 236)]
COOKED = [(34, 14, 22), (82, 34, 44), (136, 66, 70), (186, 112, 100), (232, 186, 160)]


def lum(p):
    return (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255


def ramp(stops, t):
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    f = t - i
    return tuple(round(stops[i][k] + (stops[i + 1][k] - stops[i][k]) * f) for k in range(3))


def px(im):
    return [im.getpixel((x, y)) for y in range(im.size[1]) for x in range(im.size[0])]


def remap(im, stops, alpha=None):
    im = im.convert('RGBA')
    vals = [lum(p) for p in px(im) if p[3]]
    lo, hi = min(vals), max(vals)
    out = Image.new('RGBA', im.size)
    out.putdata([(*ramp(stops, (lum(p) - lo) / max(1e-6, hi - lo)), alpha if alpha and p[3] else p[3]) if p[3] else p for p in px(im)])
    return out


def save(im, *path):
    p = os.path.join(ROOT, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def main():
    bulb = os.path.join(ROOT, 'item', 'breath_bulb.png')
    src = Image.open(bulb) if os.path.exists(bulb) else Image.open(os.path.join(VAN, 'item', 'slime_ball.png'))
    save(remap(src, GEL), 'item', 'breath_gel.png')
    block = remap(Image.open(os.path.join(VAN, 'block', 'slime_block.png')), GEL)
    # Translucent like slime: keep the edge solid-ish, the inside clear.
    block.putdata([(r, g, b, 200 if a else 0) for (r, g, b, a) in px(block)])
    save(block, 'block', 'breath_gel_block.png')
    save(remap(Image.open(os.path.join(VAN, 'item', 'mutton.png')), FLESH), 'item', 'grazer_flank.png')
    save(remap(Image.open(os.path.join(VAN, 'item', 'cooked_mutton.png')), COOKED), 'item', 'cooked_grazer_flank.png')
    # Wyrm Scale: a rounded, pointed scale, its hue sweeping teal -> violet -> pink across it, a pale rim and a ridge.
    scale = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            cx, cy = x - 7.5, y - 6.5
            inside = (cx * cx) / 36 + (cy * cy) / 30 <= 1 if cy < 2 else abs(cx) <= 6 * (1 - (cy - 2) / 7.5)
            if not inside or y > 14 or y < 1:
                continue
            hue = 0.48 + 0.42 * ((x + y) / 30) % 1
            light = 0.42 + 0.25 * math.cos((x - y) / 4.0) + (0.2 if abs(cx) < 0.6 else 0)
            r, g, b = colorsys.hls_to_rgb(hue % 1, max(0.15, min(0.85, light)), 0.55)
            scale.putpixel((x, y), (round(r * 255), round(g * 255), round(b * 255), 255))
    # Outline
    edge = scale.copy()
    for y in range(16):
        for x in range(16):
            if scale.getpixel((x, y))[3] and any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or scale.getpixel((x + dx, y + dy))[3] == 0
                                                 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                edge.putpixel((x, y), (40, 24, 60, 255))
    save(edge, 'item', 'wyrm_scale.png')
    # Floating icon: a gel drop hovering over three soft rings.
    icon = Image.new('RGBA', (18, 18))
    drop = remap(src, GEL).resize((12, 12), Image.NEAREST)
    icon.alpha_composite(drop, (3, 1))
    for i, w in enumerate((10, 7, 4)):
        y = 14 + i
        for x in range(9 - w // 2, 9 + w // 2):
            icon.putpixel((x, min(17, y)), (*ramp(GEL, 0.85 - 0.2 * i), 220 - 50 * i))
    save(icon, 'mob_effect', 'floating.png')


if __name__ == '__main__':
    main()
