#!/usr/bin/env python3
"""Dragon variants by age (docs/20) and the young dragon's hide, made from the existing dragon textures.

  textures/entity/dragon_age/<name>_young.png  a young adult: paler, a little washed out
  textures/entity/dragon_age/<name>_old.png    an old dragon: darker, drawn toward dusk, its hide scarred with pale
                                               healed slashes (each with a dark rim)
  textures/entity/young_dragon.png             a young dragon (wild dragon rig): the palest of all, soft and creamy
  textures/entity/sky_dragon.png               a sky dragon (wild dragon rig, docs/22): storm-blue hide, moon-pale belly,
                                               deep teal wings that darken toward night at their roots

for <name> in cluster_dragon and wild_dragon. Only opaque texels change, so the UV layout is the same.
The age variants live in a subfolder so the ETF pack (scripts/etf-pack.py) does not take them for creatures of their own.

Run from the repo root: python3 scripts/dragon-age-textures.py
"""
import colorsys, random
from PIL import Image

SRC = 'src/main/resources/assets/endoverhaul/textures/entity/'
OUT = SRC + 'dragon_age/'


def recolour(im, ds, dv, toward=None, k=0.0, lift=0.0):
    """Saturation times ds, value times dv, then blended k of the way to `toward` and `lift` of the way to white."""
    out = im.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            r2, g2, b2 = colorsys.hsv_to_rgb(h, min(1, s * ds), min(1, v * dv))
            if toward:
                r2, g2, b2 = (r2 * (1 - k) + toward[0] / 255 * k, g2 * (1 - k) + toward[1] / 255 * k, b2 * (1 - k) + toward[2] / 255 * k)
            r2, g2, b2 = (r2 + (1 - r2) * lift, g2 + (1 - g2) * lift, b2 + (1 - b2) * lift)
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    return out


def scars(im, seed, count):
    """Pale healed slashes, three short parallel strokes each, a dark texel under every scar texel."""
    out = im.copy()
    px = out.load()
    rnd = random.Random(seed)
    w, h = out.size
    made = 0
    for _ in range(count * 20):
        if made >= count:
            break
        x0, y0 = rnd.randrange(w), rnd.randrange(h)
        if px[x0, y0][3] == 0:
            continue
        length = rnd.randint(4, 9)
        dx, dy = rnd.choice([(1, 1), (1, -1), (1, 0), (0, 1)])
        for k in range(rnd.randint(1, 3)):
            ox, oy = (k * 2 * (1 if dy == 0 else 0), k * (3 if dx else 2) * (1 if dy != 0 else 0))
            for i in range(length):
                x, y = x0 + ox + i * dx, y0 + oy + i * dy
                if not (0 <= x < w and 0 <= y + 1 < h) or px[x, y][3] == 0:
                    break
                r, g, b, a = px[x, y]
                px[x, y] = (min(255, (r + 205) // 2), min(255, (g + 192) // 2), min(255, (b + 196) // 2), a)
                if px[x, y + 1][3]:
                    r, g, b, a = px[x, y + 1]
                    px[x, y + 1] = (r * 3 // 5, g * 3 // 5, b * 3 // 5, a)
        made += 1
    return out


DUSK = (40, 24, 58)
# A sky dragon's hide, dark to light, by what the wild dragon wears there.
SKY = {'hide': ((46, 62, 96), (142, 170, 204)), 'belly': ((140, 162, 184), (232, 243, 247)), 'wing': ((26, 62, 94), (76, 182, 192)), 'horn': ((48, 58, 74), (170, 182, 192))}


RANGE = {'hide': (0.3, 0.7), 'belly': (0.66, 0.88), 'wing': (0.2, 0.62), 'horn': (0.2, 0.5)}


def sky(im):
    """The wild dragon's hide in the sky's colours: each part keeps its own shading, stretched over a ramp of SKY."""
    w, h = im.size
    src = im.load()
    parts = {}
    for y in range(h):
        for x in range(w):
            r, g, b, a = src[x, y]
            if a:
                hue, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                eye = 0.4 < hue < 0.6 and s > 0.25
                parts[x, y] = None if eye else 'wing' if hue > 0.65 else 'belly' if v > 0.68 else 'horn' if s < 0.17 else 'hide', v
    out = im.copy()
    px = out.load()
    for (x, y), (part, v) in parts.items():
        if part is None:
            continue  # the eyes are cyan already
        if part != 'wing':
            # what most of its neighbours are: one bright fleck in the hide is not a belly
            near = [parts[x + i, y + j][0] for i in (-1, 0, 1) for j in (-1, 0, 1) if (x + i, y + j) in parts]
            part = max(('hide', 'belly', 'horn'), key=near.count)
        lo, hi = RANGE[part]
        t = max(0.0, min(1.0, (v - lo) / (hi - lo)))
        px[x, y] = tuple(round(p + (q - p) * t) for p, q in zip(*SKY[part])) + (src[x, y][3],)
    return out


def main():
    for name in ('cluster_dragon', 'wild_dragon'):
        base = Image.open(SRC + name + '.png').convert('RGBA')
        recolour(base, 0.6, 1.12, lift=0.12).save(OUT + name + '_young.png', optimize=True)
        old = recolour(base, 0.85, 0.72, toward=DUSK, k=0.15)
        scars(old, sum(map(ord, name)) * 31, base.width * base.height // 900).save(OUT + name + '_old.png', optimize=True)
    wild = Image.open(SRC + 'wild_dragon.png').convert('RGBA')
    recolour(wild, 0.42, 1.18, toward=(236, 228, 210), k=0.18, lift=0.2).save(SRC + 'young_dragon.png', optimize=True)
    sky(wild).save(SRC + 'sky_dragon.png', optimize=True)


if __name__ == '__main__':
    main()
