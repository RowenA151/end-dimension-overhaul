#!/usr/bin/env python3
"""Textures of the gallery polish round (Dec 21): the well's light, the void crystals' chain, the Void Drifter's
membranes. Run from the repo root: python3 scripts/look-textures.py, then scripts/glow-textures.py and scripts/etf-pack.py
(both read the Drifter's texture). Seeded, so it redraws the same pixels. Palette: docs/THEME.md.

  particle/well_light.png          plain white, for the light over a well that answers
  effect/crystal_chain.png         16x32: a chain of pale-cyan links in navy outline (left half one plane's links, right half the other's, half a link along)
  effect/crystal_chain_glow.png    the soft light round it
  effect/breath_flow.png           32x32, tiles both ways: heaps of breath, for a stream of it (client/RayView lays it along the stream and runs it)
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


def well_light():
    Image.new('RGBA', (16, 16), (255, 255, 255, 255)).save(TEX + 'particle/well_light.png')


def breath_flow():
    """Round heaps in five tones, longer along the stream (down the picture) than across it."""
    r = random.Random(28)
    n = 32
    heaps = [(r.random() * n, r.random() * n, 3.0 + 4.5 * r.random(), 0.35 + 0.65 * r.random()) for _ in range(30)]
    tones = [((0x17, 0x86, 0x92), 176), ((0x25, 0xB4, 0xB4), 208), (CYAN, 232), (mix(CYAN, PALE, 0.5), 246), (PALE, 255)]
    im = Image.new('RGBA', (n, n))
    for y in range(n):
        for x in range(n):
            v = 0.0
            for hx, hy, size, tall in heaps:
                dx, dy = min(abs(x - hx), n - abs(x - hx)), min(abs(y - hy), n - abs(y - hy)) / 1.7
                v = max(v, tall * max(0.0, 1 - (dx * dx + dy * dy) / (size * size)))
            c, a = tones[min(4, int(v * 5.2))]
            im.putpixel((x, y), c + (a,))
    im.save(TEX + 'effect/breath_flow.png')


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
    well_light()
    chain()
    breath_flow()
    drifter()
