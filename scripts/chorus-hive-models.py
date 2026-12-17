#!/usr/bin/env python3
"""Chorus Hive block models: a skep-shaped hive instead of a full cube (visual polish, 2026-12-16).

From range the crafted hive read as a plain purple box. Its models now step in like a woven skep: a full-width foot
band, the woven body tapering in by steps to a shoulder and a small bound crown, all cut from the existing 16x16 textures
(side: bands at rows 0-1 and 14-15, the entrance hole in the body rows; top: the honeycomb). The Chorus Nest (world
gen, hangs off chorus) keeps its full cube. ChorusHiveBlock.HIVE_SHAPE matches these boxes.

Writes models/block/chorus_hive{,_c1,_c2,_c3,_full,_full_c1,_full_c2,_full_c3}.json and the shared parent
models/block/chorus_hive_shape.json. Usage: python3 scripts/chorus-hive-models.py
"""
import json, os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
MODELS = os.path.join(ROOT, 'src/main/resources/assets/endoverhaul/models/block')
M = 'endoverhaul'

# (from, to, side uv rows (v0, v1), top-face texture) per box; side uv columns follow the box's own x/z extent.
BOXES = [
    ([0, 0, 0], [16, 2, 16], (14, 16)),   # foot band
    ([1, 2, 1], [15, 8, 15], (2, 8)),     # lower body, the entrance's lower half
    ([2, 8, 2], [14, 12, 14], (8, 12)),   # upper body, the entrance's upper half
    ([3, 12, 3], [13, 14, 13], (12, 14)), # shoulder
    ([5, 14, 5], [11, 16, 11], (0, 2)),   # crown, the binding band
]


def element(frm, to, rows):
    x0, y0, z0 = frm
    x1, y1, z1 = to
    v0, v1 = rows
    faces = {
        'north': {'uv': [16 - x1, v0, 16 - x0, v1], 'texture': '#side'},
        'south': {'uv': [x0, v0, x1, v1], 'texture': '#side'},
        'west': {'uv': [z0, v0, z1, v1], 'texture': '#side'},
        'east': {'uv': [16 - z1, v0, 16 - z0, v1], 'texture': '#side'},
        'up': {'uv': [x0, z0, x1, z1], 'texture': '#top'},
    }
    if y0 == 0:
        faces['down'] = {'uv': [x0, 16 - z1, x1, 16 - z0], 'texture': '#bottom', 'cullface': 'down'}
    for d in ('north', 'south', 'west', 'east'):
        if (d == 'north' and z0 == 0) or (d == 'south' and z1 == 16) or (d == 'west' and x0 == 0) or (d == 'east' and x1 == 16):
            faces[d]['cullface'] = d
    return {'from': frm, 'to': to, 'faces': faces}


def write(name, data):
    with open(os.path.join(MODELS, name + '.json'), 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def main():
    write('chorus_hive_shape', {
        'parent': 'minecraft:block/block',
        'textures': {'particle': '#side'},
        'elements': [element(f, t, r) for f, t, r in BOXES],
    })
    for full in (False, True):
        for c in ('', '_c1', '_c2', '_c3'):
            side = 'chorus_hive_side' + ('_full' if full else '') + c
            write('chorus_hive' + ('_full' if full else '') + c, {
                'parent': f'{M}:block/chorus_hive_shape',
                'textures': {'side': f'{M}:block/{side}', 'top': f'{M}:block/chorus_hive_top', 'bottom': f'{M}:block/chorus_hive_top'},
            })
    print('chorus hive models written')


if __name__ == '__main__':
    main()
