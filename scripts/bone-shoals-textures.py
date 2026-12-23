#!/usr/bin/env python3
"""The Bone Shoals' blocks and items: textures, models and blockstates of the marrow bone, the Breath Bone, the Bone Plume and Dragon Marrow.

python3 scripts/bone-shoals-textures.py            writes them into the mod
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from texture_kit import art, canvas, mix, put, save  # noqa: E402

ROOT = 'src/main/resources/assets/endoverhaul/'
BONE = ['b3ae90', 'cbc7ab', 'dcd8c2', 'e3dfcc', 'e9e6d4']  # as pale as the Bone Blocks it lies among
CRACKS = 3  # sides that differ, so a rib does not repeat one mark
# marrow: dark and dry, lit, and swollen full. Pale star-gold, never orange.
MARROW = [['3d3828', '575039', '71694c', '877e5c'], ['8f8250', 'cdbb7c', 'f2e3a6', 'fffbe2'], ['a89a5e', 'e2d292', 'fbf0bd', 'fffef0']]
PLUME = ['0f3a48', '17606c', '279a9a', '56d3cb', 'a6f3ea', 'e6fffb']


def bone_side(seed):
    """Smooth bone, a little darker towards its edges, with a few faint lines of grain along it. Tiles."""
    rnd = random.Random(seed)
    col = [2, 2, 3, 4, 3, 4, 4, 4, 4, 4, 4, 3, 3, 2, 2, 2]
    im = canvas()
    for x in range(16):
        start, run = rnd.randrange(16), rnd.randint(3, 7)
        for y in range(16):
            k = col[x] - (1 if (y - start) % 16 < run and rnd.random() < 0.9 and 1 < x < 14 and x % 3 == 0 else 0)
            put(im, x, y, BONE[k])
    return im


def crack(state, kind=0):
    """Where the marrow shows in the side: {(x, y): depth 0 rim .. 1 middle}. Fuller marrow stands wider open.
    kind 0 is a long split, 1 a worn hole, 2 a split that forks."""
    grow = (0.0, 0.25, 0.8)[state]
    out = {}

    def split(y0, y1, x0, x1, wide, bend=0.0):
        for y in range(y0, y1):
            t = (y - y0 + 0.5) / (y1 - y0)
            half = (wide + grow) * math.sin(math.pi * t) ** 0.6
            for x in range(16):
                d = abs(x - x0 - (x1 - x0) * t - bend * math.sin(t * 5.4 + 0.6)) / max(half, 0.45)
                if d <= 1:
                    out[x, y] = max(out.get((x, y), 0), 1 - d)

    if kind == 0:
        split(1, 15, 7.6, 7.6, 1.3, 1.4)
    elif kind == 1:
        for y in range(16):
            for x in range(16):
                a = math.atan2(y - 8, x - 7)
                d = math.hypot((x - 7) / (2.7 + grow), (y - 8) / (3.3 + grow)) / (1 + 0.16 * math.sin(3 * a + 1) + 0.1 * math.sin(5 * a))
                if d <= 1:
                    out[x, y] = 1 - d
        split(1, 6, 9.4, 8.2, 0.4)
    else:
        split(3, 15, 5.5, 9.0, 1.2, 0.5)
        split(2, 9, 11.0, 7.2, 0.8)
    return out


def marrow(at, state, seed):
    rnd = random.Random(seed)
    k = min(3, int(at * 3.4 + rnd.random() * 0.9))
    return MARROW[state][k]


def side(state, kind=0):
    im, glow = bone_side(4 + kind), canvas()
    hole = crack(state, kind)
    for (x, y) in hole:  # the lip: dark above and left, bright below and right
        for dx, dy, c in ((-1, 0, BONE[0]), (0, -1, BONE[0]), (1, 0, BONE[4]), (0, 1, BONE[4])):
            if (x + dx, y + dy) not in hole:
                put(im, x + dx, y + dy, c, True)
    for i, ((x, y), at) in enumerate(sorted(hole.items())):
        c = marrow(at, state, i * 7 + 3)
        put(im, x, y, c)
        put(glow, x, y, c)
    return im, glow


def end(state):
    """The cut end: a hard ring, spongy bone, and marrow in the middle."""
    rnd = random.Random(11)
    im, glow = canvas(), canvas()
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5)) * 0.55 + math.hypot(x - 7.5, y - 7.5) * 0.45
            if r > 6.6:
                k = 2 if r > 7.6 else 3 + (x + y < 15)
                put(im, x, y, BONE[min(4, k)])
            elif r > (4.4, 4.2, 4.9)[state] + rnd.random() * 0.7:
                put(im, x, y, BONE[2 if rnd.random() < 0.18 else 1])
            else:
                c = marrow(1 - r / 6, state, x * 31 + y * 17)
                put(im, x, y, c)
                put(glow, x, y, c)
    return im, glow


def write(path, obj):
    with open(ROOT + path + '.json', 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def marrow_bone():
    lit = {'block_light': 15, 'sky_light': 15}
    faces = lambda side_, end_: {d: {'texture': end_ if d in ('up', 'down') else side_, 'cullface': d} for d in ('down', 'up', 'north', 'south', 'west', 'east')}
    variants = {}
    for s, name in enumerate(('marrow_bone', 'marrow_bone_lit', 'marrow_bone_full')):
        b, bg = end(s)
        save(b, f'block/{name}_top')
        if s:
            save(bg, f'block/{name}_top_glow')
        names = [name + (f'_{k}' if k else '') for k in range(CRACKS)]
        for k, n in enumerate(names):
            a, ag = side(s, k)
            save(a, f'block/{n}')
            t = {'particle': f'endoverhaul:block/{n}', 'side': f'endoverhaul:block/{n}', 'end': f'endoverhaul:block/{name}_top'}
            parts = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces('#side', '#end')}]
            if s:
                save(ag, f'block/{n}_glow')
                t |= {'side_glow': f'endoverhaul:block/{n}_glow', 'end_glow': f'endoverhaul:block/{name}_top_glow'}
                parts.append({'from': [0, 0, 0], 'to': [16, 16, 16], 'shade': False, 'faces': faces('#side_glow', '#end_glow'), 'neoforge_data': lit})
            write(f'models/block/{n}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': t, 'elements': parts})
        for axis, turn in (('y', {}), ('z', {'x': 90}), ('x', {'x': 90, 'y': 90})):
            variants[f'axis={axis},marrow={s}'] = [{'model': f'endoverhaul:block/{n}', **turn} for n in names]
    write('blockstates/marrow_bone', {'variants': variants})
    write('models/item/marrow_bone', {'parent': 'endoverhaul:block/marrow_bone_lit'})


def vent(breathing):
    """The Breath Bone's open end: a hard ring of bone round a hollow the breath glows in. And what of it glows."""
    rnd = random.Random(23)
    im, glow = canvas(), canvas()
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5)) * 0.4 + math.hypot(x - 7.5, y - 7.5) * 0.6
            a = math.atan2(y - 7.5, x - 7.5)
            hole = 4.9 + 0.5 * math.sin(3 * a + 0.7)
            if r > hole + 1.1:
                k = 2 if r > 7.7 else 3 + (x + y < 15)
                put(im, x, y, BONE[min(4, k)])
            elif r > hole:
                put(im, x, y, BONE[0 if x + y < 15 else 1])
            else:  # deep in it the breath is brightest
                k = int((1 - r / hole) * 3.2 + rnd.random() * 0.9) + (2 if breathing else 0)
                c = PLUME[min(5, k)]
                put(im, x, y, c)
                if k or breathing:
                    put(glow, x, y, c)
    return im, glow


def breath_side(breathing):
    """Smooth bone with a few round pores along it, the breath showing in them."""
    im, glow = bone_side(9), canvas()
    for cx, cy, r in ((5, 3, 1.1), (10, 6, 1.6), (6, 10, 1.6), (11, 13, 1.1)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    c = PLUME[(4 if d < 0.8 else 3) if breathing else (2 if d < 0.8 else 1)]
                    put(im, x, y, c)
                    put(glow, x, y, c)
                elif d <= r + 0.9:
                    put(im, x, y, BONE[0] if x + y < cx + cy else BONE[4])
    return im, glow


def breath_bone():
    light = {'block_light': 15, 'sky_light': 15}
    save(end(0)[0], 'block/breath_bone_end')
    names = {False: 'breath_bone', True: 'breath_bone_breathing'}
    for on, name in names.items():
        for part, (im, glow) in (('side', breath_side(on)), ('vent', vent(on))):
            save(im, f'block/{name}_{part}')
            save(glow, f'block/{name}_{part}_glow')
        t = {k: f'endoverhaul:block/{name}_{k}' for k in ('side', 'vent', 'side_glow', 'vent_glow')} | {'end': 'endoverhaul:block/breath_bone_end', 'particle': f'endoverhaul:block/{name}_side'}
        sides = ('north', 'south', 'west', 'east')
        solid = {d: {'texture': '#side', 'cullface': d} for d in sides} | {'up': {'texture': '#vent', 'cullface': 'up'}, 'down': {'texture': '#end', 'cullface': 'down'}}
        lit = {d: {'texture': '#side_glow', 'cullface': d} for d in sides} | {'up': {'texture': '#vent_glow', 'cullface': 'up'}}
        write(f'models/block/{name}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': t, 'elements': [
            {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': solid}, {'from': [0, 0, 0], 'to': [16, 16, 16], 'shade': False, 'faces': lit, 'neoforge_data': light}]})
    turns = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
    write('blockstates/breath_bone', {'variants': {f'breathing={str(on).lower()},facing={d}': {'model': f'endoverhaul:block/{name}', **t} for on, name in names.items() for d, t in turns.items()}})
    write('models/item/breath_bone', {'parent': 'endoverhaul:block/breath_bone_breathing'})


def crown(frame, frames=6):
    """The feathers, seen from the side: a fan of barbed fronds that sways a little."""
    im = canvas()
    lean = 0.09 * math.sin(2 * math.pi * frame / frames)
    for f in (-2, 2, -1, 1, 0):
        a = f * 0.34 + lean * (1 + 0.4 * abs(f))
        long = 14.2 - 1.6 * abs(f)
        for i in range(int(long * 3)):
            t = i / 3 / long
            r = t * long
            bend = a * (0.55 + 0.75 * t)
            x, y = 7.5 + math.sin(bend) * r, 15.4 - math.cos(bend) * r
            shade = 1 + t * 3.4 - 0.35 * (abs(f) % 2)
            put(im, round(x), round(y), PLUME[max(0, min(5, round(shade)))])
            if t > 0.3 and i % 6 == 0:  # barbs, paler than the shaft
                for s in (-1, 1):
                    bx, by = round(x + s * math.cos(bend)), round(y + s * math.sin(bend))
                    if 0 <= bx < 16 and 0 <= by < 16 and im.getpixel((bx, by))[3] == 0:
                        put(im, bx, by, PLUME[max(0, min(5, round(shade - 1)))])
    return im


def plume_block():
    frames = [crown(f) for f in range(6)]
    strip = canvas(16, 16 * len(frames))
    for i, f in enumerate(frames):
        strip.paste(f, (0, 16 * i))
    save(strip, 'block/bone_plume_crown')
    with open(ROOT + 'textures/block/bone_plume_crown.png.mcmeta', 'w') as f:
        json.dump({'animation': {'interpolate': True, 'frametime': 9}}, f, indent=2)
        f.write('\n')
    # the tube: rings of bone, a dark mouth (top right) and the lid it pulls shut (bottom right)
    tube = canvas()
    rnd = random.Random(2)
    for y in range(16):
        ring = y % 4
        for x in range(6):
            k = (3, 2, 2, 1)[ring] + (1 if x in (1, 2) else 0) - (1 if x == 5 else 0) + (rnd.random() < 0.12)
            put(tube, x, y, BONE[max(0, min(4, k))])
    for y in range(6):
        for x in range(6):
            rim = x in (0, 5) or y in (0, 5)
            put(tube, 8 + x, y, BONE[3 if x + y < 5 else 2] if rim else PLUME[0] if (x + y) % 2 else PLUME[1])
            put(tube, 8 + x, 8 + y, BONE[2 if x + y < 6 else 1] if rim else PLUME[2] if x in (2, 3) and y in (2, 3) else BONE[4 if x + y < 5 else 3])
    save(tube, 'block/bone_plume')

    def box(lo, hi, y0, y1, top):
        w, h = hi - lo, y1 - y0
        sides = {d: {'uv': [0, 0, min(6, w), h], 'texture': '#tube'} for d in ('north', 'south', 'west', 'east')}
        return {'from': [lo, y0, lo], 'to': [hi, y1, hi], 'faces': {**sides, 'up': {'uv': top, 'texture': '#tube'}}}

    light = {'block_light': 13, 'sky_light': 13}
    fans = [{'from': [1, 6, 8], 'to': [15, 16, 8], 'shade': False, 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': a, 'rescale': False},
             'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#crown'} for d in ('north', 'south')}, 'neoforge_data': light} for a in (45, -45)]
    tex = {'particle': 'endoverhaul:block/bone_plume', 'tube': 'endoverhaul:block/bone_plume', 'crown': 'endoverhaul:block/bone_plume_crown'}
    head = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}
    write('models/block/bone_plume', {**head, 'textures': tex, 'elements': [box(5, 11, 0, 2, [8, 0, 14, 6]), box(6, 10, 2, 7, [9, 1, 13, 5]), *fans]})
    write('models/block/bone_plume_shut', {**head, 'textures': {k: v for k, v in tex.items() if k != 'crown'}, 'elements': [box(5, 11, 0, 2, [8, 0, 14, 6]), box(6, 10, 2, 4, [9, 9, 13, 13])]})
    turns = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
    write('blockstates/bone_plume', {'variants': {f'facing={d},open={str(o).lower()}': {'model': 'endoverhaul:block/bone_plume' + ('' if o else '_shut'), **t}
                                                  for d, t in turns.items() for o in (True, False)}})


def icons():
    p = dict(zip('abcdef', PLUME)) | {'O': '0a2630', 'k': '6f6a52', 'h': BONE[4], 'n': BONE[3], 'm': BONE[2], 'l': BONE[1]}
    im = canvas()
    art(im, ['....O..OO..O....', '...OfOOffOOfO...', '..OeeOeffeOeeO..', '..OdeOdeedOedO..', '.OfOdedeedeOdfO.', '.OeeOcddddcOeeO.',
             '..OdeOcddcOedO..', '...OdcccccccO...', '....OccbbccO....', '.....ObaabO.....', '.....khnmlk.....', '.....klmmlk.....', '.....khnmlk.....',
             '....khhnmmlk....', '....klmmmllk....', '.....kkkkkk.....'], p)
    save(im, 'item/bone_plume')
    write('models/item/bone_plume', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'endoverhaul:item/bone_plume'}})
    # a shard of the bone it came from with the marrow heaped in it
    g = {'O': '6b6038', 'W': 'fffef0', 'L': 'fbf0bd', 'g': 'f2e3a6', 'd': 'cdbb7c', 'D': 'a4935a', 'k': '6f6a52', 'h': BONE[4], 'n': BONE[3], 'm': BONE[2], 'l': BONE[1], 'q': BONE[0]}
    im = canvas()
    art(im, ['................', '......OOO.......', '.....OLLgOO.....', '....OLWWLgdO....', '...OLWWLLggdO...', '...OLWLgLggdDO..', '..kOgLLggLgdDOk.', '.khOdgLgggddDOlk',
             '.khnODdgddDDOmlk', '.khnnOOOOOOOmmlk', '..khnnnmmmmmmlk.', '..khnnmmnmmmllk.', '...khnnmmmmllk..', '....kkmmmlqkk...', '......kkkkk.....', '................'], g)
    save(im, 'item/dragon_marrow')
    write('models/item/dragon_marrow', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'endoverhaul:item/dragon_marrow'}})


if __name__ == '__main__':
    marrow_bone()
    breath_bone()
    plume_block()
    icons()
