#!/usr/bin/env python3
"""Textures of the gallery polish round (Dec 21): Spiral Breath's lanes, the void crystals' chain, the Void Drifter's
membranes. Run from the repo root: python3 scripts/look-textures.py, then scripts/glow-textures.py and scripts/etf-pack.py
(both read the Drifter's texture). Seeded, so it redraws the same pixels. Palette: docs/THEME.md.

  particle/breath_band_fill.png    a lane's body: streaks of breath running out along it (white, tinted in game)
  particle/breath_band_edge.png    the curtain on a lane's edge: ragged tongues, clear at the top
  particle/breath_band_arrow.png   the turn arrow: a pale chevron with a thick navy outline, pointing up
  particle/breath_band_solid.png   plain white, for the rims
  effect/crystal_chain.png         16x32: a chain of pale-cyan links in navy outline (left half one plane's links, right half the other's, half a link along)
  effect/crystal_chain_glow.png    the soft light round it
  entity/void_drifter.png          its shell and fins refilled as a veined, see-through membrane (the rest is untouched)
"""
import json, math, os, random, sys
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
ROOT = 'src/main/resources/assets/endoverhaul/'
TEX = ROOT + 'textures/'
CYAN, PALE, NAVY = (0x3F, 0xE6, 0xD2), (0xC8, 0xFF, 0xF6), (0x0E, 0x2A, 0x3A)


def mix(a, b, t):
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def band():
    r = random.Random(7)
    f = Image.new('RGBA', (16, 16))
    lanes = [r.random() for _ in range(16)]
    for x in range(16):
        off, run = r.randrange(16), r.randrange(4, 9)
        for y in range(16):
            streak = ((y + off) % 16) < run
            v = 0.62 + 0.18 * lanes[x] + (0.2 if streak else 0)
            a = 150 + int(50 * lanes[x]) + (45 if streak else 0)
            g = int(255 * min(1, v))
            f.putpixel((x, y), (g, g, g, min(255, a)))
    f.save(TEX + 'particle/breath_band_fill.png')
    e = Image.new('RGBA', (16, 16))
    tall = [r.randrange(8, 16) for _ in range(16)]
    for x in range(16):
        for y in range(16):
            up = 15 - y  # 0 at the ground
            if up >= tall[x]:
                continue
            a = (1 - up / tall[x]) ** 1.25
            e.putpixel((x, y), (255, 255, 255, int(235 * a) if a > 0.12 else 0))
    e.save(TEX + 'particle/breath_band_edge.png')
    Image.new('RGBA', (16, 16), (255, 255, 255, 255)).save(TEX + 'particle/breath_band_solid.png')
    a = Image.new('RGBA', (16, 16))
    inside = set()
    for x in range(16):
        d = abs(x - 7.5) - 0.5  # 0 at the two middle columns
        if d > 5:
            continue
        for k in range(4):
            inside.add((x, int(3 + d + k)))
    for x, y in inside:
        a.putpixel((x, y), PALE + (255,))
    for x in range(16):
        for y in range(16):
            if (x, y) not in inside and any((x + i, y + j) in inside for i in (-1, 0, 1) for j in (-1, 0, 1)):
                a.putpixel((x, y), NAVY + (255,))
    a.save(TEX + 'particle/breath_band_arrow.png')


LINK = [  # one link, face on: 8 wide, 16 long, half hidden under the next
    '..####..',
    '.#wwcc#.',
    '#wc##cc#',
    '#w#..#c#',
    '#w#..#c#',
    '#w#..#c#',
    '#c#..#c#',
    '#c#..#c#',
    '#c#..#c#',
    '#c#..#d#',
    '#c#..#d#',
    '#c#..#d#',
    '#cc##dd#',
    '.#ccdd#.',
    '..####..',
    '........']

def chain():
    pal = {'#': NAVY, 'w': PALE, 'c': mix(CYAN, PALE, 0.45), 'd': mix(CYAN, NAVY, 0.12)}
    im = Image.new('RGBA', (16, 32))
    for half in (0, 1):
        for y in range(32):
            row = LINK[(y + (8 if half else 0)) % 16]
            for x, ch in enumerate(row):
                if ch in pal:
                    im.putpixel((half * 8 + x, y), pal[ch] + (255,))
    im.save(TEX + 'effect/crystal_chain.png')
    g = Image.new('RGBA', (16, 16))
    for x in range(16):
        k = max(0.0, 1 - abs(x - 7.5) / 7.5) ** 2.2
        for y in range(16):
            g.putpixel((x, y), tuple(int(c * k) for c in CYAN) + (255,))
    g.save(TEX + 'effect/crystal_chain_glow.png')


def drifter():
    import importlib
    glow = importlib.import_module('glow-textures')
    path = TEX + 'entity/void_drifter.png'
    im = Image.open(path).convert('RGBA')
    r = random.Random(23)
    deep, mid, rim = (0x17, 0x38, 0x52), (0x23, 0x6E, 0x7C), (0x5A, 0xCB, 0xC4)
    _, _, bones = glow.bones('void_drifter.geo.json')
    for b in bones:
        n = b['name']
        for i, c in enumerate(b.get('cubes', [])):
            if not glow.membrane(n, i, c):
                continue
            for name, x0, y0, x1, y1 in glow.faces(c):
                w, h = x1 - x0, y1 - y0
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        edge = min(x - x0, x1 - 1 - x, y - y0, y1 - 1 - y)
                        t = min(1.0, edge / max(1.0, min(w, h) / 2.0))
                        col = mix(mid, deep, t)
                        a = 176 - int(26 * t)
                        # ribs fan across the membrane every third texel, a little brighter
                        if (x - x0 + (y - y0) // 3) % 3 == 1 and edge > 0:
                            col, a = mix(col, rim, 0.34), a + 28
                        if edge == 0:
                            col, a = mix(mid, rim, 0.6), 214
                        j = r.randint(-5, 5)
                        im.putpixel((x, y), tuple(max(0, min(255, v + j)) for v in col) + (min(255, a),))
    im.save(path)


if __name__ == '__main__':
    band()
    chain()
    drifter()
