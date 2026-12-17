#!/usr/bin/env python3
"""End Stone's stone path textures (2026-12-17): vanilla's stone-family textures re-coloured into End Stone's palette.

Each texture keeps its vanilla counterpart's shapes (cobble, cracks, chiselling, furnace) and takes End Stone's colours
by brightness rank; moss becomes Breath Moss violet, the furnace's fire stays as it is, its dark mouth goes void-violet.
Needs vanilla's block textures: unzip assets/minecraft/textures/block/*.png from
build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar, then
python3 scripts/end-cobble-textures.py <dir with the vanilla PNGs> [src/main/resources/assets/endoverhaul/textures/block]
"""
import colorsys
import os
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')


def load(name, folder=None):
    return Image.open(os.path.join(folder or VAN, name + '.png')).convert('RGBA')


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def ramp(im):
    """An image's colours, darkest first (one entry per pixel, so common shades weigh more)."""
    return sorted((p for p in im.get_flattened_data() if p[3] > 0), key=lum)


def pick(r, t):
    return r[max(0, min(len(r) - 1, int(t * (len(r) - 1))))]


def lum_range(im):
    ls = [lum(p) for p in im.get_flattened_data() if p[3] > 0]
    ls.sort()
    return ls[len(ls) // 50], ls[-len(ls) // 50 - 1]


def recolour(src, r, rng=None, keep=lambda p: False, dark=None):
    lo, hi = rng or lum_range(src)
    out = src.copy()
    px = out.load()
    for y in range(src.height):
        for x in range(src.width):
            p = px[x, y]
            if p[3] == 0 or keep(p):
                continue
            if dark and lum(p) < dark[0]:
                px[x, y] = dark[1](p)
                continue
            t = (lum(p) - lo) / max(1.0, hi - lo)
            q = pick(r, t)
            px[x, y] = q[:3] + (p[3],)
    return out


def green(p):
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in p[:3]))
    return s > 0.18 and 0.15 < h < 0.45


def fiery(p):
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in p[:3]))
    return s > 0.45 and (h < 0.17 or h > 0.95) and v > 0.45


def save(im, name):
    im.save(os.path.join(OUT, name + '.png'))


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)


def deep(r):
    """A ramp with End Stone's own shadows below it: vanilla's stone textures have far darker gaps than End Stone."""
    return sorted([mul(c, 0.58) for c in r[::4]] + [mul(c, 0.76) for c in r[::4]] + r, key=lum)


END = deep(ramp(load('end_stone')))
BRICKS = deep(ramp(load('end_stone_bricks')))
# Breath Moss's first frame, its upper half lifted a little: the moss block is dark, a moss film on pale stone reads lighter.
MOSS = [mul(c, 1.25) for c in ramp(load('breath_moss', OUT).crop((0, 0, 16, 16)))]
MOSS = MOSS[len(MOSS) // 3:]

# Cobble: vanilla cobblestone's stones in End Stone's colours.
save(recolour(load('cobblestone'), END), 'end_cobblestone')

# Mossy cobble: the stone as above, the moss in Breath Moss's violet.
mc = load('mossy_cobblestone')
stone = recolour(mc, END, rng=lum_range(load('cobblestone')), keep=green)
moss_px = [p for p in mc.get_flattened_data() if green(p)]
glo, ghi = min(map(lum, moss_px)), max(map(lum, moss_px))
px = stone.load()
for y in range(16):
    for x in range(16):
        p = mc.getpixel((x, y))
        if green(p):
            px[x, y] = pick(MOSS, (lum(p) - glo) / max(1.0, ghi - glo))[:3] + (255,)
save(stone, 'mossy_end_cobblestone')

# Bricks: End Stone Bricks with stone bricks' cracks / moss laid over (the same 16x16 grid of courses is close enough).
eb = load('end_stone_bricks')
sb, cr, ms = load('stone_bricks'), load('cracked_stone_bricks'), load('mossy_stone_bricks')
dark = BRICKS[:max(1, len(BRICKS) // 5)]
cracked = eb.copy()
cp = cracked.load()
for y in range(16):
    for x in range(16):
        d = lum(sb.getpixel((x, y))) - lum(cr.getpixel((x, y)))
        if d > 12:
            cp[x, y] = pick(dark, max(0.0, 1 - d / 60))[:3] + (255,)
save(cracked, 'cracked_end_stone_bricks')

mossy = eb.copy()
mp = mossy.load()
moss_px = [p for p in ms.get_flattened_data() if green(p)]
glo, ghi = min(map(lum, moss_px)), max(map(lum, moss_px))
for y in range(16):
    for x in range(16):
        p = ms.getpixel((x, y))
        if green(p):
            mp[x, y] = pick(MOSS, (lum(p) - glo) / max(1.0, ghi - glo))[:3] + (255,)
save(mossy, 'mossy_end_stone_bricks')

save(recolour(load('chiseled_stone_bricks'), BRICKS), 'chiseled_end_stone_bricks')

# Furnace: every face on one brightness scale (the side's), so the faces match; fire kept, the mouth void-violet.
rng = lum_range(load('furnace_side'))


def void(p):
    k = lum(p) / 60
    return (int(30 + 34 * k), int(22 + 24 * k), int(40 + 40 * k), p[3])


for face in ('front', 'front_on', 'side', 'top'):
    save(recolour(load('furnace_' + face), BRICKS, rng=rng, keep=fiery, dark=(34, void)), 'end_furnace_' + face)
print('ok')
