#!/usr/bin/env python3
"""Textures and block models of the home blocks (docs/08): Void Anchor, Ward Lantern, Living Loam.

python3 scripts/home-textures.py   (from the repo root; fixed seeds, so a rerun gives the same files)
"""
import json
import os

from texture_kit import CYAN, art, canvas, clumps, mix, put, ramp, save

BASE = 'src/main/resources/assets/endoverhaul/'
SLATE = ['16141f', '221f30', '2d2a40', '383451', '464162', '5a5480']
PEARL = ['0d3a40', '17605f', '258a80', '3fb8a4', '7fe6cf', 'd8fff4']
SOIL = ['2f2233', '3c2b3f', '4a354b', '584058', '6a4f68', '7d617a']
SPROUT = ['1c7a80', '3fe6d2', '9ff5ea']


def slate(seed, w=16, h=16):
    """Polished Void Slate without its frame: broad quiet strokes."""
    return ramp(clumps(seed, count=26, size=(1.2, 2.6), stretch=2.6, angle=0.0), SLATE[1:5], [16, 34, 34, 16])


def framed(im, x0, y0, x1, y1):
    for x in range(x0, x1 + 1):
        put(im, x, y0, SLATE[5])
        put(im, x, y1, SLATE[0])
    for y in range(y0, y1 + 1):
        put(im, x0, y, SLATE[5] if y < y1 else SLATE[0])
        put(im, x1, y, SLATE[0])
    return im


def anchor():
    top = framed(slate(7), 1, 1, 14, 14)
    # The socket the pearls sit over.
    art(top, ['.dddd.', 'dccccd', 'dcbbcd', 'dcbbcd', 'dccccd', '.dddd.'], {'d': SLATE[0], 'c': PEARL[0], 'b': PEARL[1]}, 5, 5)
    save(top, 'block/void_anchor_top')
    save(framed(slate(9), 1, 1, 14, 14), 'block/void_anchor_rim')
    post = slate(11)
    for y in range(16):
        for x in range(0, 16, 2):
            put(post, x, y, SLATE[4])
            put(post, x + 1, y, SLATE[1])
    save(post, 'block/void_anchor_post')
    for n in range(5):
        # The foot's side fills the bottom four rows; four pins, lit from the left, one for each pearl held.
        side = framed(slate(8), 0, 12, 15, 15)
        for i in range(4):
            x = 2 + i * 3 + (1 if i > 1 else 0)
            lit = i < n
            put(side, x, 13, PEARL[5] if lit else SLATE[0])
            put(side, x + 1, 13, PEARL[4] if lit else SLATE[0])
            put(side, x, 14, PEARL[4] if lit else SLATE[0])
            put(side, x + 1, 14, PEARL[3] if lit else SLATE[1])
        save(side, f'block/void_anchor_side_{n}')
    core = ramp(clumps(5, count=20, size=(1.6, 3.2), stretch=1.1), PEARL[1:5], [22, 34, 28, 16])
    for x, y in ((3, 3), (4, 3), (3, 4), (10, 9), (11, 9), (10, 10)):
        put(core, x, y, PEARL[5])
    save(core, 'block/void_anchor_core')


def lantern():
    """One sheet: side of the glass at 0,0 (6x7), plates at 0,8 (6x6), collar at 8,8 (4x4), edges at 8,0, ring at 8,3."""
    for off in (False, True):
        im = canvas()
        dark, deep, mid, pale, glow = (('24304a', '2c4256', '3a5a6c', '6a8d9c', '456a78') if off else ('1c7a80', '2bb0a8', '3fe6d2', 'dffffa', '9ff5ea'))
        key = {'p': pale, 'm': mid, 'd': deep, 'k': dark, 'g': glow, 's': SLATE[1], 'S': SLATE[4]}
        art(im, ['Smmdds', 'Spgmds', 'SgkgmS', 'SmgkgS', 'SdmgpS', 'Sdmmgs', 'sddmms'], key)
        plate = {'a': SLATE[5], 'b': SLATE[3], 'c': SLATE[2], 'd': SLATE[1]}
        art(im, ['aaaaab', 'abbbcd', 'abccbd', 'abccbd', 'abbbcd', 'bddddd'], plate, 0, 8)
        art(im, ['aabb', 'abcd', 'bccd', 'bddd'], plate, 8, 8)
        art(im, ['aabbcd', 'bccddd'], plate, 8, 0)
        art(im, ['.ab.', 'a..c', 'b..d', '.cd.'], plate, 8, 3)
        art(im, ['ab', 'cd', 'ab', 'cd', 'ab', 'cd', 'ab', 'cd'], plate, 14, 8)
        save(im, 'block/ward_lantern' + ('_off' if off else ''))


def loam():
    for name, seed, sprouts in (('living_loam', 31, ((3, 11), (10, 5))), ('living_loam_top', 34, ((3, 3), (11, 2), (7, 8), (13, 10), (2, 12), (9, 14)))):
        im = ramp(clumps(seed), SOIL, [8, 18, 26, 24, 16, 8])
        for x, y in sprouts:  # a shoot: two leaves on a dark foot
            put(im, x, y, SPROUT[1], True)
            put(im, x + 1, y - 1, SPROUT[2], True)
            put(im, x - 1, y - 1, SPROUT[0], True)
            put(im, x, y + 1, mix(SOIL[0], SPROUT[0], 0.35), True)
        if name == 'living_loam':  # rootlets down the side
            for x, y0, n in ((3, 13, 2), (10, 7, 5), (6, 2, 3), (14, 9, 4)):
                for i in range(n):
                    put(im, x + (i // 2) % 2, y0 + i, SOIL[5], True)
        save(im, 'block/' + name)


def write(path, data):
    with open(BASE + path + '.json', 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def box(a, b, tex, skip=(), uv=None, light=False):
    x0, y0, z0 = a
    x1, y1, z1 = b
    auto = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0],
            'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    faces = {}
    for d in auto:
        if d in skip:
            continue
        kind = d if d in ('up', 'down') else 'side'
        faces[d] = {'uv': (uv or {}).get(kind, auto[d]), 'texture': '#' + (tex if isinstance(tex, str) else tex.get(kind, tex['side']))}
        if (d == 'down' and y0 == 0) or (d == 'up' and y1 == 16):
            faces[d]['cullface'] = d
    e = {'from': list(a), 'to': list(b), 'faces': faces}
    if light:
        e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
        e['shade'] = False
    return e


def anchor_models():
    for n in range(5):
        t = 'endoverhaul:block/void_anchor_'
        parts = [box((0, 0, 0), (16, 4, 16), {'side': 'side', 'up': 'top', 'down': 'rim'})]
        for x in (1, 13):
            for z in (1, 13):
                parts.append(box((x, 4, z), (x + 2, 14, z + 2), 'post', ('up', 'down')))
        rim = {'side': 'rim', 'up': 'rim', 'down': 'rim'}
        parts += [box((0, 14, 0), (16, 16, 4), rim), box((0, 14, 12), (16, 16, 16), rim), box((0, 14, 4), (4, 16, 12), rim, ('north', 'south')),
                  box((12, 14, 4), (16, 16, 12), rim, ('north', 'south'))]
        if n:
            r = 1.5 + n * 0.5
            parts.append(box((8 - r, 9 - r, 8 - r), (8 + r, 9 + r, 8 + r), 'core', light=True))
        write(f'models/block/void_anchor_{n}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {
            'particle': t + 'rim', 'top': t + 'top', 'rim': t + 'rim', 'post': t + 'post', 'side': f'{t}side_{n}', 'core': t + 'core'}, 'elements': parts})
    write('blockstates/void_anchor', {'variants': {f'charges={n}': {'model': f'endoverhaul:block/void_anchor_{n}'} for n in range(5)}})
    write('models/item/void_anchor', {'parent': 'endoverhaul:block/void_anchor_0'})


def lantern_models():
    variants = {}
    plate, edge, glass, collar = [0, 8, 6, 14], [8, 0, 14, 1], [0, 0, 6, 7], [8, 8, 12, 12]
    for off in (False, True):
        for hung in (False, True):
            y = 1 if hung else 0
            e = [box((5, y, 5), (11, y + 1, 11), 'all', uv={'up': plate, 'down': plate, 'side': edge}),
                 box((5.5, y + 1, 5.5), (10.5, y + 7, 10.5), 'all', ('up', 'down'), {'side': glass}, light=not off),
                 box((5, y + 7, 5), (11, y + 8, 11), 'all', uv={'up': plate, 'down': plate, 'side': edge}),
                 box((6, y + 8, 6), (10, y + 9, 10), 'all', ('down',), {'up': collar, 'side': [8, 1, 12, 2]})]
            for turn in (45, -45):  # the ring, or the chain it hangs by
                h = (y + 9, 16) if hung else (y + 9, y + 11)
                uv = [14, 8, 16, 8 + h[1] - h[0]] if hung else [8, 3, 12, 5]
                w = 1 if hung else 2
                e.append({'from': [8 - w, h[0], 8], 'to': [8 + w, h[1], 8], 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': turn}, 'shade': False,
                          'faces': {d: {'uv': uv, 'texture': '#all'} for d in ('north', 'south')}})
            name = 'ward_lantern' + ('_hanging' if hung else '') + ('_off' if off else '')
            tex = 'endoverhaul:block/ward_lantern' + ('_off' if off else '')
            write('models/block/' + name, {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': tex, 'all': tex}, 'elements': e})
            variants[f'hanging={str(hung).lower()},powered={str(off).lower()}'] = {'model': 'endoverhaul:block/' + name}
    write('blockstates/ward_lantern', {'variants': variants})
    write('models/item/ward_lantern', {'parent': 'endoverhaul:block/ward_lantern', 'display': {
        'gui': {'rotation': [30, 225, 0], 'translation': [0, 3.4, 0], 'scale': [1.05, 1.05, 1.05]},
        'ground': {'translation': [0, 4, 0], 'scale': [0.6, 0.6, 0.6]}, 'fixed': {'translation': [0, 3, 0], 'scale': [1, 1, 1]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 4, 2], 'scale': [0.6, 0.6, 0.6]},
        'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 4, 0], 'scale': [0.7, 0.7, 0.7]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 4, 0], 'scale': [0.7, 0.7, 0.7]}}})


def loam_models():
    t = 'endoverhaul:block/living_loam'
    write('models/block/living_loam', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': t, 'top': t + '_top', 'bottom': t}})
    write('blockstates/living_loam', {'variants': {'': [{'model': t, **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}})
    write('models/item/living_loam', {'parent': t})


if __name__ == '__main__':
    anchor()
    lantern()
    loam()
    anchor_models()
    lantern_models()
    loam_models()
