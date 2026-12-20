#!/usr/bin/env python3
"""T22b visual pass: textures and models fixed after looking at them in game.

- Breath Gel Block: the T9 remap stretched slime's shading over the gel's whole ramp, so the block read as speckled pink
  granite, nearly opaque. Now a soft, low-contrast pink jelly: a firmer rim, a clearer middle (slime's inner cube shows
  through, as slime's does).
- Mote Light: was the Bottled Void Mote's item sprite on a cross (a flat X of a bottle). Now a small 3D flask (body,
  shoulder, neck, cork) of faintly violet glass with the mote glowing inside, in the bottle sprite's colours.

Usage: python3 scripts/t22b-visual-textures.py <vanilla textures root>   (an unzipped client-extra jar's assets/minecraft/textures)
"""
import json, math, os, random, sys
from PIL import Image

VAN = sys.argv[1]
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul')
TEX = os.path.join(ASSETS, 'textures')

# Breath Gel's soft ramp (the T9 item's colours, without its near-black end).
GEL_SOFT = [(176, 74, 172), (214, 112, 206), (240, 152, 230), (255, 192, 244), (255, 232, 252)]


def lum(p):
    return (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255


def ramp(stops, t):
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    f = t - i
    return tuple(round(stops[i][k] + (stops[i + 1][k] - stops[i][k]) * f) for k in range(3))


def save(im, *path):
    p = os.path.join(TEX, *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)


def gel_block():
    src = Image.open(os.path.join(VAN, 'block', 'slime_block.png')).convert('RGBA')
    w, h = src.size
    vals = [lum(src.getpixel((x, y))) for y in range(h) for x in range(w)]
    lo, hi = min(vals), max(vals)
    out = Image.new('RGBA', src.size)
    for y in range(h):
        for x in range(w):
            t = (lum(src.getpixel((x, y))) - lo) / max(1e-6, hi - lo)
            t = 0.35 + 0.55 * t  # low contrast: jelly, not stone
            rim = x in (0, w - 1) or y in (0, h - 1)
            out.putpixel((x, y), (*ramp(GEL_SOFT, t + (0.08 if rim else 0)), 205 if rim else 150))
    save(out, 'block', 'breath_gel_block.png')


# Mote Light: the bottle sprite's glass rim, void glass and mote colours.
RIM = (179, 207, 236)
SHINE = (212, 229, 247)
DEEP = (93, 143, 194)
GLASS = (88, 64, 150)
CORK = (204, 175, 165)
CORK_DARK = (82, 31, 82)

# Texture rects (u0, v0, u1, v1) in mote_light_glass.png, one per face size.
BODY_SIDE = (0, 0, 6, 6)
SHOULDER_SIDE = (6, 0, 10, 1)
SHOULDER_TOP = (6, 1, 10, 5)
NECK_SIDE = (10, 0, 12, 2)
NECK_TOP = (10, 2, 12, 4)


def mote_textures():
    glass = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for (u0, v0, u1, v1) in (BODY_SIDE, SHOULDER_SIDE, SHOULDER_TOP, NECK_SIDE, NECK_TOP):
        for y in range(v0, v1):
            for x in range(u0, u1):
                edge = x in (u0, u1 - 1) or y in (v0, v1 - 1)
                if edge:
                    glass.putpixel((x, y), (*(DEEP if y == v1 - 1 else RIM), 200))
                else:
                    glass.putpixel((x, y), (*GLASS, 70))
        # A shine streak down the left of each face.
        for y in range(v0 + 1, v1 - 1):
            if u1 - u0 > 3:
                glass.putpixel((u0 + 1, y), (*SHINE, 150))
    save(glass, 'block', 'mote_light_glass.png')

    core = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 2.2
            t = max(0.0, 1.0 - d)
            c = ramp([(170, 140, 240), (210, 190, 255), (235, 225, 255), (255, 250, 255)], t)
            core.putpixel((x, y), (*c, 255))
    save(core, 'block', 'mote_light_core.png')

    rng = random.Random(22)
    cork = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            base = CORK_DARK if y == 0 else CORK
            j = rng.randint(-10, 10)
            cork.putpixel((x, y), (*(max(0, min(255, c + j)) for c in base), 255))
    save(cork, 'block', 'mote_light_cork.png')


def faces(tex, side, top, sides=('north', 'south', 'east', 'west'), ends=('up', 'down'), extra=None):
    f = {}
    for s in sides:
        f[s] = {'texture': tex, 'uv': list(side)}
    for s in ends:
        f[s] = {'texture': tex, 'uv': list(top)}
    if extra:
        for v in f.values():
            v.update(extra)
    return f


def mote_model():
    glow = {'neoforge_data': {'block_light': 15, 'sky_light': 15}}
    core_uv = (6, 6, 10, 10)
    model = {
        'parent': 'minecraft:block/block',
        'render_type': 'minecraft:translucent',
        'ambientocclusion': False,
        'textures': {
            'particle': 'endoverhaul:block/mote_light_glass',
            'glass': 'endoverhaul:block/mote_light_glass',
            'core': 'endoverhaul:block/mote_light_core',
            'cork': 'endoverhaul:block/mote_light_cork',
        },
        # The mote first, so it shows through the glass drawn after it.
        'elements': [
            {'from': [6.75, 1.5, 6.75], 'to': [9.25, 4.0, 9.25], 'shade': False, 'faces': faces('#core', core_uv, core_uv, extra=glow)},
            {'from': [7.25, 4.0, 7.25], 'to': [8.75, 5.0, 8.75], 'shade': False, 'faces': faces('#core', (7, 7, 9, 9), (7, 7, 9, 9), extra=glow)},
            {'from': [5, 0, 5], 'to': [11, 6, 11], 'faces': faces('#glass', BODY_SIDE, BODY_SIDE)},
            {'from': [6, 6, 6], 'to': [10, 7, 10], 'faces': faces('#glass', SHOULDER_SIDE, SHOULDER_TOP, ends=('up',))},
            {'from': [7, 7, 7], 'to': [9, 9, 9], 'faces': faces('#glass', NECK_SIDE, NECK_TOP, ends=())},
            {'from': [6.5, 9, 6.5], 'to': [9.5, 10.5, 9.5], 'faces': faces('#cork', (0, 0, 3, 1.5), (0, 2, 3, 5))},
        ],
    }
    p = os.path.join(ASSETS, 'models', 'block', 'mote_light.json')
    with open(p, 'w') as f:
        json.dump(model, f, indent=2)
        f.write('\n')


if __name__ == '__main__':
    gel_block()
    mote_textures()
    mote_model()
    print('t22b textures: breath_gel_block, mote_light glass/core/cork + model')
