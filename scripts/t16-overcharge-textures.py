#!/usr/bin/env python3
"""T16: Overcharge textures.

Usage: python3 scripts/t16-overcharge-textures.py <vanilla-assets-dir>
  vanilla-assets-dir: an unpacked client resources jar's assets/minecraft (for the chorus fruit to gild)

Writes:
  item/golden_chorus_fruit.png      vanilla chorus fruit, gilded (gold ramp by brightness, a few violet seeds left)
  misc/overcharge_glint_item.png    the Overcharge shimmer for items: diagonal violet and gold bands, like a trim
  misc/overcharge_glint_entity.png  the same for worn armour and items in the world (finer)
The glint shaders add the texture's colour, so black is no change and the bands are the shimmer.
"""
import math, os, random, sys
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'endoverhaul', 'textures')
GOLD_RAMP = [(74, 44, 8), (140, 92, 14), (214, 158, 30), (250, 214, 72), (255, 246, 170)]
VIOLET = (150, 70, 230)
GOLD = (255, 196, 60)


def ramp(t, stops):
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    f = t - i
    return tuple(int(stops[i][k] + (stops[i + 1][k] - stops[i][k]) * f) for k in range(3))


def golden_fruit(van):
    src = Image.open(os.path.join(van, 'textures/item/chorus_fruit.png')).convert('RGBA')
    out = Image.new('RGBA', src.size, (0, 0, 0, 0))
    sp, op = src.load(), out.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = sp[x, y]
            if a == 0:
                continue
            lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            # The chorus fruit's darkest specks stay violet: the End still shows through the gilt.
            if lum < 0.22 and b > r:
                op[x, y] = (96, 40, 140, a)
            else:
                op[x, y] = (*ramp(lum * 1.25, GOLD_RAMP), a)
    out.save(os.path.join(OUT, 'item', 'golden_chorus_fruit.png'))


def glint(size, bands, name, seed):
    rnd = random.Random(seed)
    img = Image.new('RGB', (size, size), (0, 0, 0))
    px = img.load()
    for y in range(size):
        for x in range(size):
            # Diagonal bands that tile: u runs across them, wrapping every `size` pixels.
            u = ((x + y) % size) / size
            v = 0.5 + 0.5 * math.sin(2 * math.pi * bands * u)
            w = 0.5 + 0.5 * math.sin(2 * math.pi * (bands * u + 0.5))
            band_v = max(0.0, v - 0.35) / 0.65
            band_g = max(0.0, w - 0.6) / 0.4
            n = rnd.uniform(0.85, 1.0)
            # A violet haze over the whole surface (so it reads as tinted at a glance), violet bands, brighter gold bands.
            c = [VIOLET[k] * (0.3 + band_v * 0.9) * n + GOLD[k] * band_g * 1.15 * n for k in range(3)]
            px[x, y] = tuple(min(255, int(ch)) for ch in c)
    os.makedirs(os.path.join(OUT, 'misc'), exist_ok=True)
    img.save(os.path.join(OUT, 'misc', name))


if __name__ == '__main__':
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    golden_fruit(sys.argv[1])
    glint(128, 4, 'overcharge_glint_item.png', 1)
    glint(128, 6, 'overcharge_glint_entity.png', 2)
    print('golden_chorus_fruit, overcharge_glint_item, overcharge_glint_entity')
