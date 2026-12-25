#!/usr/bin/env python3
"""Textures and block models of what the summoned bosses leave (2026-12-25): the Great Shell and the Gathered Heart.

python3 scripts/boss-blocks.py   (from the repo root; fixed seeds, so a rerun gives the same files)
"""
import json
import os

from texture_kit import art, canvas, clumps, mix, put, ramp, save

BASE = 'src/main/resources/assets/endoverhaul/'
BONE = ['8d8469', 'ada383', 'c9c0a0', 'dcd5b9', 'e9e4cd', 'f6f2e2']
SLATE = ['171b25', '262c3a', '3a4152', '566078']
CYAN = ['12706e', '27b5ac', '3fe6d2', 'b6fff4']
GOLD = ['a8722a', 'e2ae45', 'ffe08a']


def model(name, textures, boxes, particle, state=''):
    """boxes: (from, to, texture, {face: uv or texture}, light, rotation). Faces take their pixels from where they lie.
    state: a second blockstate property ('full'); the model of its true side is called <name>_<state> and is written by its own call."""
    out = []
    for frm, to, tex, over, light, turn in boxes:
        x0, y0, z0 = frm
        x1, y1, z1 = to
        cl = lambda *v: [max(0, min(16, a)) for a in v]
        uv = {'north': cl(16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': cl(x0, 16 - y1, x1, 16 - y0), 'west': cl(z0, 16 - y1, z1, 16 - y0), 'east': cl(16 - z1, 16 - y1, 16 - z0, 16 - y0),
              'up': cl(x0, z0, x1, z1), 'down': cl(x0, 16 - z1, x1, 16 - z0)}
        e = {'from': frm, 'to': to, 'faces': {}}
        if turn:
            e['rotation'] = turn
        if light:
            e['neoforge_data'] = {'block_light': light, 'sky_light': light}
        for f, box in uv.items():
            t = over.get(f, tex)
            if t is None:
                continue
            e['faces'][f] = {'uv': box, 'texture': '#' + t}
            if f == 'down' and y0 == 0:
                e['faces'][f]['cullface'] = 'down'
        out.append(e)
    path = BASE + f'models/block/{name}.json'
    json.dump({'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': particle, **textures}, 'elements': out}, open(path, 'w'), indent=2)
    if state and name.endswith('_' + state):
        return  # the block's files come with its plain side
    json.dump({'parent': f'endoverhaul:block/{name}'}, open(BASE + f'models/item/{name}.json', 'w'), indent=2)
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    sides = [(f',{state}=false', name), (f',{state}=true', f'{name}_{state}')] if state else [('', name)]
    json.dump({'variants': {f'facing={d}{more}': ({'model': f'endoverhaul:block/{which}', 'y': y} if y else {'model': f'endoverhaul:block/{which}'}) for d, y in turns.items() for more, which in sides}},
              open(BASE + f'blockstates/{name}.json', 'w'), indent=2)


def bone(seed):
    """Worn bone: long quiet grain, a hairline crack or two."""
    return ramp(clumps(seed, count=30, size=(0.8, 2.0), stretch=3.4, angle=0.05), BONE, [5, 14, 26, 30, 18, 7])


def great_shell():
    side, top = bone(41), bone(42)
    crack = {'a': BONE[0], 'b': '6f674f'}
    art(side, ['...a....', '...ba...', '....b...', '....ab..', '......a.'], crack, 6, 2)
    art(top, ['.a......', '.ba.....', '..b..a..', '..abb...', '....a...'], crack, 3, 6)
    # Every fourth row a seam, as the big one's blocks have them.
    for im in (side, top):
        for x in range(16):
            for y in (4, 11):
                put(im, x, y, mix(BONE[1], BONE[2], (x * 5 % 7) / 7))
    save(side, 'block/great_shell_side')
    save(top, 'block/great_shell_top')
    dark = ramp(clumps(43, count=22, size=(1.2, 2.4), stretch=1.4), SLATE[:3], [40, 40, 20])
    save(dark, 'block/great_shell_dark')
    lit = canvas()
    for y in range(16):
        for x in range(16):
            put(lit, x, y, CYAN[2] if (x + y) % 5 else CYAN[3])
    save(lit, 'block/great_shell_light')
    eye = canvas()
    for y in range(16):
        for x in range(16):
            put(eye, x, y, GOLD[1] if y % 2 else GOLD[2])
    save(eye, 'block/great_shell_eye')
    b = lambda f, t, tex='side', over=None, light=0, turn=None: (f, t, tex, {'up': 'top', 'down': 'top'} if over is None else over, light, turn)
    lean = lambda a, o: {'origin': o, 'axis': 'x', 'angle': a}
    model('great_shell', {'side': 'endoverhaul:block/great_shell_side', 'top': 'endoverhaul:block/great_shell_top', 'dark': 'endoverhaul:block/great_shell_dark',
                          'light': 'endoverhaul:block/great_shell_light', 'eye': 'endoverhaul:block/great_shell_eye'}, [
        b([2, 2, 5], [14, 11, 15]),                     # the skull
        b([3, 11, 6], [13, 12.5, 14]),                  # its crown
        b([6.5, 12.5, 7], [9.5, 13.5, 13]),             # and the ridge on it
        b([1, 0, 4], [3, 6, 14]), b([13, 0, 4], [15, 6, 14]),  # cheeks, down to the ground
        b([3, 0, 13], [13, 3, 15]),                     # closed behind
        b([5, 3.5, 1], [11, 7.5, 5]),                   # the snout
        b([5.5, 7.5, 2], [10.5, 8.25, 5]),
        b([5, 2.5, 1], [6, 3.5, 2]), b([7.5, 2.5, 1], [8.5, 3.5, 2]), b([10, 2.5, 1], [11, 3.5, 2]),  # teeth
        b([5.5, 6, 0.75], [6.5, 7, 1], 'dark', {}), b([9.5, 6, 0.75], [10.5, 7, 1], 'dark', {}),       # nostrils
        b([2.5, 9.5, 3.75], [13.5, 11, 5]),             # the brow
        b([2.75, 6.5, 4.75], [5, 9.5, 5], 'dark', {}), b([11, 6.5, 4.75], [13.25, 9.5, 5], 'dark', {}),  # the sockets
        b([3.25, 7.25, 4.5], [4.5, 8.75, 4.75], 'light', {}, 15), b([11.5, 7.25, 4.5], [12.75, 8.75, 4.75], 'light', {}, 15),
        b([3, 0.02, 4.5], [13, 2, 13], 'dark', {}),     # it is dark under there
        b([5.5, 0.5, 3], [6.25, 1.5, 4.5], 'dark', {}), b([9.75, 0.5, 3], [10.5, 1.5, 4.5], 'dark', {}),  # and somebody small lives in it
        b([5.25, 1, 2.5], [6.5, 2.25, 3.25], 'eye', {}, 10), b([9.5, 1, 2.5], [10.75, 2.25, 3.25], 'eye', {}, 10),
        b([5.7, 1, 2.4], [6.05, 2.25, 2.5], 'dark', {}), b([9.95, 1, 2.4], [10.3, 2.25, 2.5], 'dark', {}),
        b([0.5, 9, 11], [3, 11.5, 13.5], turn=lean(22.5, [2, 10, 12])), b([13, 9, 11], [15.5, 11.5, 13.5], turn=lean(22.5, [14, 10, 12])),  # horns
        b([0.75, 11, 11.5], [2.5, 14, 13.25], turn=lean(22.5, [2, 10, 12])), b([13.5, 11, 11.5], [15.25, 14, 13.25], turn=lean(22.5, [14, 10, 12])),
        b([1, 14, 11.75], [2, 16, 12.75], turn=lean(22.5, [2, 10, 12])), b([14, 14, 11.75], [15, 16, 12.75], turn=lean(22.5, [14, 10, 12])),
    ], 'endoverhaul:block/great_shell_side')


def gathered_heart():
    flesh = ramp(clumps(51, count=26, size=(1.0, 2.2), stretch=1.6), ['060c12', '0a161d', '0f212a', '173441'], [30, 36, 24, 10])
    for x, y in ((3, 4), (11, 2), (6, 11), (13, 9), (1, 13), (8, 6)):
        put(flesh, x, y, CYAN[0])
    save(flesh, 'block/gathered_heart_flesh')
    rib = bone(52)
    for y in (3, 8, 13):
        for x in range(16):
            put(rib, x, y, BONE[2] if x % 5 else BONE[1])
    save(rib, 'block/gathered_heart_rib')
    vein = {'d': CYAN[0], 'c': CYAN[1], 'l': CYAN[2], 'w': CYAN[3]}
    for name, seed, lit in (('core', 53, ['0f3f45', '12706e', '1b8d88', '27b5ac']), ('core_full', 53, ['27b5ac', '3fe6d2', '8ff5e8', 'e2fffb'])):
        core = ramp(clumps(seed, count=16, size=(1.4, 2.8), stretch=1.2), lit, [24, 36, 26, 14])
        art(core, ['w..l..w.', '.l.w.l..', '..lwl...', '.wl.lw..'] if name == 'core_full' else ['c..d..c.', '.d.c.d..', '..dcd...', '.cd.dc..'], vein, 4, 5)
        save(core, f'block/gathered_heart_{name}')
    for full in (False, True):
        c, glow = 'core', 15 if full else 5
        b = lambda f, t, tex='flesh', light=0, turn=None: (f, t, tex, {}, light, turn)
        lean = lambda a, o, axis='z': {'origin': o, 'axis': axis, 'angle': a}
        boxes = [
            b([2, 0, 2], [14, 2, 14]), b([3.5, 2, 3.5], [12.5, 3.5, 12.5]),                      # what it has grown on
            b([1, 0, 6], [2, 1, 9]), b([14, 0, 4], [15, 1, 8]), b([5, 0, 1], [8, 1, 2]), b([9, 0, 14], [12, 1, 15]),
            b([5, 3.5, 5.25], [11, 11, 10.75], c, glow), b([5.75, 11, 6], [10.25, 12.5, 10], c, glow),   # the heart
            b([4.25, 5, 6], [5, 9.5, 10]), b([11, 5, 6], [11.75, 9.5, 10]), b([6.25, 4.5, 10.75], [9.75, 10, 11.5]),   # bound in what is left of them
            b([7.25, 12.5, 7.25], [8.75, 15, 8.75]), b([9, 12, 7], [10.25, 14, 8.25], turn=lean(-22.5, [9.5, 12, 7.5])),   # cut vessels
            b([7.25, 2, 12], [8.75, 13.5, 13.5], 'rib'),                                                  # a backbone
        ]
        for y, w in ((4, 0.0), (7.25, 0.6), (10.5, 0.2)):                                                     # three pairs of ribs, open in front
            for s in (0, 1):
                m = (lambda a, z: (a, z)) if not s else (lambda a, z: (16 - z, 16 - a))
                x0, x1 = m(2.5 - w, 7.25)
                boxes.append(b([x0, y, 11.75], [x1, y + 1.4, 13], 'rib'))
                x0, x1 = m(2.5 - w, 3.75 - w)
                boxes.append(b([x0, y - 0.4, 5], [x1, y + 1, 12], 'rib'))
                x0, x1 = m(3.0 - w, 5.75 - w)
                boxes.append(b([x0, y - 0.8, 3.75], [x1, y + 0.6, 5], 'rib'))
        model('gathered_heart_full' if full else 'gathered_heart', {'flesh': 'endoverhaul:block/gathered_heart_flesh', 'rib': 'endoverhaul:block/gathered_heart_rib',
              'core': 'endoverhaul:block/gathered_heart_core' + ('_full' if full else '')}, boxes, 'endoverhaul:block/gathered_heart_flesh', 'full')


if __name__ == '__main__':
    os.makedirs(BASE + 'textures/block', exist_ok=True)
    great_shell()
    gathered_heart()
