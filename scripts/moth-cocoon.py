"""The Moth Cocoon's textures, models and blockstate (Rowen 2026-12-22). Run from the repo root: python3 scripts/moth-cocoon.py

Wound thread in the Moth Roost's papery lilac, turned wrap over wrap round a hanging body that grows a stage at a time and
glows from inside where there is life; open, the split husk and the finished wings, which are vanilla's own Elytra texture
(minecraft:entity/elytra, put on the block atlas by assets/minecraft/atlases/blocks.json), so a resource pack's Elytra shows.
"""
import json
from pathlib import Path

import numpy as np

from texture_kit import canvas, clumps, put, save

ASSETS = Path('src/main/resources/assets/endoverhaul')
DULL = ['5a5276', '6f6790', '8980a8', 'a49bbf', 'bfb7d4', 'd8d2e6']
GLOW = ['6d5a9c', '9384c0', 'b7a9dc', 'd6caf0', 'ece4fb', 'ffffff']


def textures():
    """Thread wound round and round: soft slanting bands, each lit along its top and dark where the next laps under it."""
    tint = clumps('cocoon', 30, (1.0, 2.0), 3.0, 0.0)
    for suffix, c in (('', DULL), ('_lit', GLOW)):
        im = canvas()
        for y in range(16):
            for x in range(16):
                band = (y * 4 + x) % 16 // 4  # drops a pixel every four, and tiles
                i = [4, 3, 3, 1][band] - int(tint[y, x] < 0.2 and band in (1, 2))
                if (y * 4 - x * 2) % 64 in (0, 1, 2):  # a stray thread across the wraps
                    i = 5
                put(im, x, y, c[i])
        save(im, 'block/moth_cocoon' + suffix)
    im = canvas()
    for y in range(16):  # the silk of the open husk: thin, frayed at its lower edge
        for x in range(16):
            end = 11 + int(4 * np.sin(x * 1.9) + 2 * np.sin(x * 0.7))
            if y <= end:
                put(im, x, y, DULL[max(0, [4, 3, 3, 2][(y * 4 + x) % 16 // 4] - (y == end))])
    save(im, 'block/moth_cocoon_husk')
    im = canvas()  # threads that hold it, spread over the wall from where it hangs
    for ex, ey in ((0, 1), (0, 6), (1, 12), (4, 15), (11, 15), (15, 11), (15, 5), (15, 0), (5, 0), (10, 0)):
        n = max(abs(ex - 7.5), abs(ey - 5.5)) * 2
        for k in range(int(n) + 1):
            t = k / n
            put(im, round(7.5 + (ex - 7.5) * t), round(5.5 + (ey - 5.5) * t), DULL[5 if t < 0.6 else 4 if t < 0.85 else 3])
    for x, y in ((2, 3), (3, 2), (12, 2), (13, 3), (2, 9), (3, 10), (13, 8), (12, 9), (6, 13), (7, 13), (8, 13)):
        put(im, x, y, DULL[4])
    save(im, 'block/moth_cocoon_threads')


def box(a, b, tex, faces='north south east west up down', uv=None, **more):
    """A cube whose faces take the texture at their own place on the block, as vanilla's default uv."""
    x0, y0, z0, x1, y1, z1 = *a, *b
    own = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0],
           'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    clamp = lambda q: [round(max(0, min(16, v)), 3) for v in q]
    return {'from': list(a), 'to': list(b), 'faces': {f: {'uv': clamp((uv or own).get(f, own[f])), 'texture': '#' + tex} for f in faces.split()}, **more}


def threads():
    return box((0, 0, 15.9), (16, 16, 15.9), 'threads', 'north')


def strand(top, x=8, z=14):
    return box((x - 1, top, z - 1), (x + 1, 16, z + 1), 'side')


# Facing north: the wall is at z 16. Each body is boxes narrowing to both ends.
BODIES = [
    [strand(14), box((6, 12, 12), (10, 14, 16), 'side'), box((5.5, 8, 11.5), (10.5, 12, 16), 'side'), box((6.5, 6, 12.5), (9.5, 8, 16), 'side')],
    [strand(15), box((5.5, 13, 11.5), (10.5, 15, 16), 'side'), box((4.5, 6, 10.5), (11.5, 13, 16), 'side'), box((5.5, 4, 11.5), (10.5, 6, 16), 'side'),
     box((7, 3, 13), (9, 4, 16), 'side')],
    [box((5.5, 14, 11.5), (10.5, 16, 16), 'side'), box((4, 11, 10), (12, 14, 16), 'side'), box((3.5, 5, 9), (12.5, 11, 16), 'side'), box((4.5, 2, 10), (11.5, 5, 16), 'side'),
     box((6, 0, 12), (10, 2, 16), 'side')],
]


def wing(left):
    """One wing as the Elytra's own model has it (10 x 20 x 2 at texOffs 22, 0), a little smaller, half spread from the shoulder."""
    w, top, h, z0, z1 = 9, 15, 18, 13.6, 13.9  # thin: the sheet's cut corners would leave any edge face standing alone
    if not left:
        z0, z1 = z0 - 0.6, z1 - 0.6
    x0 = 0 if left else 7
    sheet = lambda u0, v0, u1, v1: [u0 / 4, v0 / 2, u1 / 4, v1 / 2]
    face = sheet(36, 2, 46, 22) if left else sheet(46, 2, 36, 22)
    back = [face[2], face[1], face[0], face[3]]
    return {'from': [x0, top - h, z0], 'to': [x0 + w, top, z1], 'rotation': {'origin': [8, 15, 14], 'axis': 'z', 'angle': -22.5 if left else 22.5},
            'faces': {'north': {'uv': face, 'texture': '#wings'}, 'south': {'uv': back, 'texture': '#wings'}}}


def husk():
    """The split husk: its cap and strand over the wings' shoulders, and frayed silk hanging between them."""
    return [threads(), box((5.5, 14.5, 11.5), (10.5, 16, 16), 'side'), box((4, 11.5, 12), (12, 14.5, 16), 'side'), box((5, 10, 12.6), (11, 11.5, 16), 'side'),
            box((3, 0, 15.5), (13, 12, 15.5), 'husk', 'north')]


def write(path, o):
    p = ASSETS / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(o, separators=(',', ':')) + '\n')


def models():
    for stage, body in enumerate(BODIES):
        for suffix in ('', '_lit'):
            t = 'endoverhaul:block/moth_cocoon' + suffix
            write(f'models/block/moth_cocoon_{stage}{suffix}.json', {
                'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'side': t, 'threads': 'endoverhaul:block/moth_cocoon_threads', 'particle': t}, 'elements': [threads()] + body})
    write('models/block/moth_cocoon_open.json', {
        'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
        'textures': {'side': 'endoverhaul:block/moth_cocoon', 'husk': 'endoverhaul:block/moth_cocoon_husk', 'threads': 'endoverhaul:block/moth_cocoon_threads', 'wings': 'minecraft:entity/elytra', 'particle': 'endoverhaul:block/moth_cocoon'},
        'elements': husk() + [wing(True), wing(False)]})
    write('models/item/moth_cocoon.json', {'parent': 'endoverhaul:block/moth_cocoon_2_lit', 'display': {
        'gui': {'rotation': [20, 150, 0], 'translation': [-1.5, 0, 0], 'scale': [0.85, 0.85, 0.85]}, 'ground': {'translation': [0, 3, -2], 'scale': [0.4, 0.4, 0.4]},
        'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, -8], 'scale': [1, 1, 1]}}})
    variants = {}
    for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for stage in range(4):
            for lit in ('false', 'true'):
                name = 'open' if stage == 3 else f'{stage}{"_lit" if lit == "true" else ""}'
                variants[f'facing={facing},lit={lit},stage={stage}'] = {'model': f'endoverhaul:block/moth_cocoon_{name}', **({'y': y} if y else {})}
    write('blockstates/moth_cocoon.json', {'variants': variants})


if __name__ == '__main__':
    textures()
    models()
