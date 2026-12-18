"""Spawn eggs: a round 3D egg instead of the flat sprite. The egg's two colours come from the game exactly as for
the vanilla template (tint 0 = shell, tint 1 = spots), so every mob keeps its own egg colours.
build.py uses egg() for every item model whose parent is item/template_spawn_egg, so new eggs need no list here."""
import math
from PIL import Image

import mc


def shell_texture():
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            v = 236 - 3 * abs(x - 7.5) - 2 * abs(y - 6) + ((x * 7 + y * 13) % 5) * 3
            px[x, y] = (int(v), int(v), int(v), 255)
    return im


def spot_texture():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    for cx, cy, r in ((3, 3, 1.6), (11, 4, 2.1), (6, 10, 1.9), (13, 12, 1.3), (1, 13, 1.1), (9, 15, 1.0),
                      (14, 0, 1.0)):
        for y in range(16):
            for x in range(16):
                if math.hypot(x - cx, y - cy) <= r:
                    g = 250 - int(25 * math.hypot(x - cx, y - cy) / r)
                    px[x, y] = (g, g, g, 255)
    return im


def egg_elements(tex, tint, grow=0.0):
    """Stacked octagonal slices, wider below the middle like an egg; grow pushes every face outward (spot shell)."""
    els = []
    layers = 8
    y0, y1 = 1.5, 14.5
    for i in range(layers):
        a, b = y0 + (y1 - y0) * i / layers, y0 + (y1 - y0) * (i + 1) / layers
        t = ((a + b) / 2 - y0) / (y1 - y0)  # 0 bottom .. 1 top
        r = 5.6 * math.sqrt(max(0.0, 1 - ((t - 0.42) / (0.58 if t > 0.42 else 0.42)) ** 2)) + 0.6
        r += grow
        v0, v1 = 16 * (1 - (i + 1) / layers), 16 * (1 - i / layers)
        side = (0, v0, 16, v1)
        for k, (ra, rb) in enumerate(((r, r * 0.42), (r * 0.42, r), (r * 0.78, r * 0.78))):
            uvs = {d: side for d in ('north', 'south', 'east', 'west')}
            # Caps take the texture by position (the game's default uv), so where the three boxes of a slice overlap
            # in one plane they show the same texel and cannot z-fight. Boxes are centred, so up and down match.
            uvs['up'] = uvs['down'] = (8 - ra, 8 - rb, 8 + ra, 8 + rb)
            # The spot shell's caps sit grow above/below the shell's, never in the same plane.
            els.append(mc.solid((8 - ra, a - grow, 8 - rb), (8 + ra, b + grow, 8 + rb), tex, uvs, tint=tint))
    return els


def egg(ctx):
    shell = ctx.save_texture('spawn_egg_shell', shell_texture())
    spots = ctx.save_texture('spawn_egg_spots', spot_texture())
    els = egg_elements('shell', 0) + egg_elements('spots', 1, grow=0.05)
    return mc.model({'shell': shell, 'spots': spots, 'particle': shell}, els, display=mc.DISPLAY_OBJECT)
