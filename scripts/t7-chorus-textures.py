#!/usr/bin/env python3
"""T7 chorus textures: the unstable chorus set (hot pink to near-black), per-type sprouts and litter, the litter
block palette, Pith Joint, Driftvine and Driftberries (from the ecosystem QA mock-ups), and the Unstable effect icon.

Usage: python3 scripts/t7-chorus-textures.py <vanilla-assets-root> <mockups-v2-tex-dir>
(vanilla root = an unzipped client-extra jar's assets/minecraft/textures)."""
import os, random, shutil, sys
from PIL import Image

VAN, MOCK = sys.argv[1], sys.argv[2]
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures')
BLOCK, ITEM, EFFECT = (os.path.join(ROOT, d) for d in ('block', 'item', 'mob_effect'))

UNSTABLE = [(14, 4, 14), (52, 8, 44), (128, 16, 92), (214, 44, 150), (255, 120, 205)]
STABLE = [(30, 34, 60), (70, 96, 130), (120, 170, 190), (176, 222, 226), (236, 250, 255)]
PLAIN = [(34, 20, 40), (74, 46, 84), (124, 86, 132), (178, 140, 180), (232, 210, 232)]


def lum(p):
    return (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255


def ramp(stops, t):
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    f = t - i
    a, b = stops[i], stops[i + 1]
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3))


def remap(src, stops, gamma=1.0):
    im = Image.open(src).convert('RGBA')
    px = [p for p in im.getdata() if p[3] > 0]
    lo, hi = min(lum(p) for p in px), max(lum(p) for p in px)
    out = Image.new('RGBA', im.size)
    out.putdata([(*ramp(stops, ((lum(p) - lo) / max(1e-6, hi - lo)) ** gamma), p[3]) if p[3] else p for p in im.getdata()])
    return out


def save(im, d, name):
    os.makedirs(d, exist_ok=True)
    im.save(os.path.join(d, name + '.png'))


def litter_block(litter, stops, seed):
    """A packed full block: a dark base of the type's colour with three litter layers scattered over it."""
    r = random.Random(seed)
    out = Image.new('RGBA', (16, 16), (*ramp(stops, 0.18), 255))
    base = out.load()
    for x in range(16):
        for y in range(16):
            base[x, y] = (*ramp(stops, 0.12 + r.random() * 0.14), 255)
    for k in range(3):
        layer = litter.rotate(90 * k)
        out.alpha_composite(layer)
    return out


def litter_bricks(stops, seed):
    """Pressed litter bricks: four courses, staggered, mortar in the type's darkest tone, speckled faces."""
    r = random.Random(seed)
    out = Image.new('RGBA', (16, 16))
    p = out.load()
    for y in range(16):
        course = y // 4
        for x in range(16):
            off = 0 if course % 2 == 0 else 4
            mortar = y % 4 == 3 or (x + off) % 8 == 7
            if mortar:
                p[x, y] = (*ramp(stops, 0.05), 255)
            else:
                t = 0.42 + r.random() * 0.2 - (0.1 if y % 4 == 2 else 0) + (0.08 if y % 4 == 0 else 0)
                if r.random() < 0.12:
                    t += 0.25
                p[x, y] = (*ramp(stops, t), 255)
    return out


def main():
    vb, vi = os.path.join(VAN, 'block'), os.path.join(VAN, 'item')
    # Unstable chorus: vanilla's own pixels, recoloured.
    save(remap(os.path.join(vb, 'chorus_plant.png'), UNSTABLE), BLOCK, 'unstable_chorus_plant')
    save(remap(os.path.join(vb, 'chorus_flower.png'), UNSTABLE, 0.8), BLOCK, 'unstable_chorus_flower')
    save(remap(os.path.join(vb, 'chorus_flower_dead.png'), UNSTABLE, 1.2), BLOCK, 'unstable_chorus_flower_ripe')
    save(remap(os.path.join(vi, 'chorus_fruit.png'), UNSTABLE, 0.9), ITEM, 'unstable_chorus_fruit')
    # Sprouts and litter per type (plain keeps the existing grove_sprout and chorus_litter).
    sprout, litter = os.path.join(BLOCK, 'grove_sprout.png'), os.path.join(BLOCK, 'chorus_litter.png')
    for name, stops in (('stable', STABLE), ('unstable', UNSTABLE)):
        save(remap(sprout, stops, 0.9), BLOCK, name + '_grove_sprout')
        # T8's 3D sprout model samples grove_sprout_3d: give each type its own.
        if os.path.exists(os.path.join(BLOCK, 'grove_sprout_3d.png')):
            save(remap(os.path.join(BLOCK, 'grove_sprout_3d.png'), stops, 0.9), BLOCK, name + '_grove_sprout_3d')
        save(remap(litter, stops), BLOCK, name + '_chorus_litter')
    # The litter palette.
    for i, (prefix, stops) in enumerate((('', PLAIN), ('stable_', STABLE), ('unstable_', UNSTABLE))):
        lit = Image.open(os.path.join(BLOCK, prefix + 'chorus_litter.png')).convert('RGBA')
        save(litter_block(lit, stops, 70 + i), BLOCK, prefix + 'chorus_litter_block')
        save(litter_bricks(stops, 90 + i), BLOCK, prefix + 'chorus_litter_bricks')
    # Pith Joint and Driftvine straight from the mock-ups.
    for n in ('pith_joint', 'pith_joint_top', 'driftvine', 'driftvine_tip', 'driftvine_berries', 'driftvine_berries_glow'):
        shutil.copy(os.path.join(MOCK, n + '.png'), os.path.join(BLOCK, n + '.png'))
    shutil.copy(os.path.join(MOCK, 'driftberries.png'), os.path.join(ITEM, 'driftberries.png'))
    # The Unstable effect icon: a hot-pink fruit split by a blink, with a ghost of it one step aside.
    icon = Image.new('RGBA', (18, 18))
    fruit = remap(os.path.join(vi, 'chorus_fruit.png'), UNSTABLE, 0.9)
    ghost = fruit.copy()
    ghost.putdata([(p[0], p[1], p[2], p[3] // 3) for p in ghost.getdata()])
    icon.alpha_composite(ghost, (2, 1))
    icon.alpha_composite(fruit, (0, 2))
    d = icon.load()
    for y in range(18):
        x = 9 + (y % 3) - 1
        if d[x, y][3]:
            d[x, y] = (255, 200, 240, 255)
    save(icon, EFFECT, 'unstable')


if __name__ == '__main__':
    main()
