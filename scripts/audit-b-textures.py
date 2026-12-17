#!/usr/bin/env python3
"""Audit B textures: the Drifter Fillet raw and cooked (vanilla salmon recoloured: the Drifter's dusky violet skin over
pale lilac flesh) and Moth Dust (vanilla glowstone dust recoloured to the Chorus Moth's pale lavender, with a few
violet specks from its wings).

Usage: python3 scripts/audit-b-textures.py <vanilla textures root>   (an unzipped client-extra jar's assets/minecraft/textures)"""
import os, sys
from PIL import Image

VAN = sys.argv[1] if len(sys.argv) > 1 else sys.exit(__doc__)
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures/item')
# Dark skin to pale flesh, by brightness: the Void Drifter's colours (its egg is 0x14101C over 0x6B3FA0).
RAW = [(20, 14, 32), (60, 34, 96), (107, 63, 160), (178, 140, 214), (236, 220, 246)]
COOKED = [(28, 16, 24), (74, 40, 58), (128, 78, 92), (190, 138, 128), (238, 206, 176)]
DUST = [(52, 30, 78), (120, 86, 160), (190, 168, 222), (231, 223, 240), (255, 252, 255)]


def lum(p):
    return (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255


def ramp(stops, t):
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    f = t - i
    return tuple(round(stops[i][k] + (stops[i + 1][k] - stops[i][k]) * f) for k in range(3))


def px(im):
    return [im.getpixel((x, y)) for y in range(im.size[1]) for x in range(im.size[0])]


def recolour(src, stops, out, gain=1.0, specks=None):
    im = Image.open(os.path.join(VAN, 'item', src)).convert('RGBA')
    lo = min(lum(p) for p in px(im) if p[3])
    hi = max(lum(p) for p in px(im) if p[3])
    res = Image.new('RGBA', im.size, (0, 0, 0, 0))
    for y in range(im.size[1]):
        for x in range(im.size[0]):
            p = im.getpixel((x, y))
            if not p[3]:
                continue
            t = (lum(p) - lo) / max(1e-6, hi - lo) * gain
            c = ramp(stops, t)
            if specks and (x * 7 + y * 13) % specks == 0 and t > 0.4:
                c = stops[1]  # a fleck of wing colour in the dust
            res.putpixel((x, y), (*c, p[3]))
    res.save(os.path.join(ROOT, out))


if __name__ == '__main__':
    recolour('salmon.png', RAW, 'drifter_fillet.png')
    recolour('cooked_salmon.png', COOKED, 'cooked_drifter_fillet.png')
    recolour('glowstone_dust.png', DUST, 'moth_dust.png', gain=1.05, specks=11)
    print('drifter_fillet, cooked_drifter_fillet, moth_dust')
