"""Spawn eggs: a round 3D egg instead of the flat sprite. The egg's two colours come from the game exactly as for
the vanilla template (tint 0 = shell, tint 1 = spots), so every mob keeps its own egg colours.
build.py uses egg() for every item model whose parent is item/template_spawn_egg, so new eggs need no list here.

The egg is stacked octagonal slices. Every face maps one texel per model unit (u offset by the face's position, v by
its height), so the speckles keep their size and shape on every face instead of stretching into stripes."""
import math
from PIL import Image

import mc


Y0, Y1, LAYERS = 1.0, 15.0, 10


def shell_texture():
    """Near-white with a faint mottle; the game's tint 0 colours it and the model's shading gives the roundness."""
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            n = ((x * 7 + y * 13) % 5 + (x * 3 + y * 5) % 3) - 3
            v = 238 + 2 * n - (y // 6)
            px[x, y] = (v, v, v, 255)
    return im


# Speckles of a tileable 16x16 sheet: (x, y, shape) with shape 1 = one pixel, 2 = a 2x2 blob, 3 = a rounded 3x3.
SPECKS = ((2, 1, 3), (9, 2, 1), (13, 4, 2), (6, 6, 1), (0, 8, 2), (10, 9, 3), (4, 11, 2), (14, 12, 1), (7, 14, 1),
          (12, 15, 2), (15, 7, 1))


def spot_texture():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for cx, cy, s in SPECKS:
        cells = {1: [(0, 0)], 2: [(0, 0), (1, 0), (0, 1), (1, 1)],
                 3: [(1, 0), (0, 1), (1, 1), (2, 1), (1, 2), (0, 0), (2, 2)]}[s]
        for dx, dy in cells:
            g = 255 if (dx, dy) in ((0, 0), (1, 0), (0, 1)) else 228
            px[(cx + dx) % 16, (cy + dy) % 16] = (g, g, g, 255)
    return im


def radius(t):
    """Egg profile: t 0 bottom .. 1 top; fullest a little below the middle, narrower at the top."""
    m = 0.42
    k = (t - m) / ((1 - m) if t > m else m)
    return 6.0 * math.sqrt(max(0.0, 1 - k * k)) ** (0.85 if t > m else 0.7) + 0.5


def egg_elements(tex, tint, grow=0.0):
    els = []
    for i in range(LAYERS):
        a, b = Y0 + (Y1 - Y0) * i / LAYERS, Y0 + (Y1 - Y0) * (i + 1) / LAYERS
        r = radius(((a + b) / 2 - Y0) / (Y1 - Y0)) + grow
        v0, v1 = 16 - b, 16 - a  # one texel per unit, top of the egg at the top of the texture
        a, b = a - grow, b + grow  # the spot shell's caps clear the shell's own (coplanar caps z-fight)
        for k, (ra, rb) in enumerate(((r, r * 0.42), (r * 0.42, r), (r * 0.78, r * 0.78))):
            uvs = {}
            # u: where the face sits around the egg (its centre at u 8 plus a per-side shift), width = its width.
            for d, w, shift in (('south', ra, 0), ('north', ra, 5), ('east', rb, 10), ('west', rb, 13)):
                c = (8 + shift + 3 * k + 2 * i) % 16
                u0 = min(max(c - w, 0), 16 - 2 * w)
                uvs[d] = (u0, v0, u0 + 2 * w, v1)
            for d in ('up', 'down'):
                uvs[d] = (8 - ra, 8 - rb, 8 + ra, 8 + rb)
            skip = () if i in (0, LAYERS - 1) or k == 2 else ('up', 'down')
            if i not in (0, LAYERS - 1):
                # inner caps only show where the next slice is narrower
                skip = tuple(d for d in ('up', 'down')
                             if (d == 'up' and radius_at(i + 1) >= r - grow - 0.2)
                             or (d == 'down' and radius_at(i - 1) >= r - grow - 0.2))
            els.append(mc.solid((8 - ra, a, 8 - rb), (8 + ra, b, 8 + rb), tex, uvs, tint=tint, skip=skip))
    return els


def radius_at(i):
    a, b = Y0 + (Y1 - Y0) * i / LAYERS, Y0 + (Y1 - Y0) * (i + 1) / LAYERS
    return radius(((a + b) / 2 - Y0) / (Y1 - Y0))


def egg(ctx):
    shell = ctx.save_texture('spawn_egg_shell', shell_texture())
    spots = ctx.save_texture('spawn_egg_spots', spot_texture())
    els = egg_elements('shell', 0) + egg_elements('spots', 1, grow=0.06)
    disp = dict(mc.DISPLAY_OBJECT, gui={'rotation': [20, -35, 0], 'translation': [0, 0, 0], 'scale': [0.95] * 3})
    return mc.model({'shell': shell, 'spots': spots, 'particle': shell}, els, display=disp)

