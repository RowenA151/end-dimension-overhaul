#!/usr/bin/env python3
"""The Crawlers' nests (2026-12-22, Rowen: every spider has a hive, in its own style): block models and textures.

  crawler_sac       Seam Crawler: a wall of dusty webbing with clutches of pale eggs bulging out of every open face, a
                    dark shape with a violet slit in each; crawler_sac_0 to _2 have fewer eggs left, the rest torn husks.
  chime_nest        Chime Crawler: calcite-white webbing round lilac eggs, amethyst growing out of it; chime_nest_egg
                    adds the big glowing egg it lays when fed.
  bound_cocoon      Chainbound Crawler: a cocoon of the Keeper's plates hung from a chain and bound in iron, green light
                    in its seams; bound_cocoon_stirring is the same with the seams wide open, just before it hatches.
  chorus_nest       Chorus Crawler: a ball of chewed chorus rind with rimmed cells; as many heads look out as crawlers are
                    home (_c1 to _c3), and full its cells glow violet (_full...). Its crafted hive is made by
                    scripts/chorus-hive-models.py.

The sac and the chime nest stay full cubes underneath (their eggs only stand out of them), so nothing about how they
sit in a wall changes. BoundCocoonBlock.SHAPE matches the cocoon's boxes. Usage: python3 scripts/crawler-nests.py
"""
import json
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
sys.path.insert(0, os.path.join(ROOT, 'scripts/models'))
sys.path.insert(0, os.path.join(ROOT, 'scripts'))
from crawler_kit import AMETHYST, CALCITE, EYE, IRON, PLATE, PLUM, STONE, VEIN, _blotches, ramp  # noqa: E402
from mobgen import hexc  # noqa: E402
from texture_kit import clumps  # noqa: E402

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/endoverhaul')
SILK = ramp('6b6656', '8b866f', 'aaa58a', 'c7c2a6', 'dedabf')
EGG = ramp('9a9277', 'b9b191', 'd3ccaa', 'e8e2c4', 'f6f2dc')
LILAC = ramp('7d62ad', '9c80c8', 'b99fdd', 'd4bfee', 'ebdffa')
FACES = ('down', 'up', 'north', 'south', 'west', 'east')


def paint(name, fn):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tuple(fn(x, y)))
    img.save(os.path.join(ASSETS, 'textures/block', name + '.png'))


def tone(tones, v):
    return tones[min(len(tones) - 1, max(0, int(v * len(tones))))]


def webbing(name, back, silk, key):
    """Matted silk: soft wads of it, a few dark gaps between them, and short slack threads lying over it every way, so
    a wall of it has no stripes."""
    field = clumps(key + ' silk', 34, (1.5, 2.6), 1.2, 0.8, 0.9, 0.04)
    rnd, lines = random.Random(key), {}
    for i in range(9):  # spread over a 3 by 3 grid, each a third of a turn from the last
        x, y, turn = i % 3 * 5.3 + rnd.uniform(0, 3), i // 3 * 5.3 + rnd.uniform(0, 3), i * 1.05 + rnd.uniform(-.3, .3)
        bend = rnd.choice((-.14, .14))
        for step in range(rnd.randint(5, 7)):
            lines[round(x) % 16, round(y) % 16] = silk[4] if step else silk[3]
            x, y, turn = x + math.cos(turn), y + math.sin(turn), turn + bend

    def px(x, y):
        if (x, y) in lines:
            return lines[x, y]
        v = field[y, x]
        if (x, (y - 1) % 16) in lines:
            v = min(v, .3)  # a thread's shadow on the wad under it
        return back[2] if v < .05 else tone(silk[:4], v * .95)
    paint(name, px)


def eggs_texture(name, tones, core, slit):
    """An atlas of egg skins: 0-8,0-8 the outer end with what's inside showing, 8-16,0-8 the sides, 0-8,8-16 plain."""
    blot = _blotches(name)

    def px(x, y):
        qx, qy = x % 8, y % 8
        v = .85 - .5 * (qy / 7) + blot(x, y) * .3
        if x < 8 and y < 8:
            if (qx, qy) in slit:
                return VEIN[3] if core is PLUM else AMETHYST[5]
            if 2 <= qx <= 5 and 2 <= qy <= 5 and (qx, qy) not in ((2, 2), (5, 2), (2, 5), (5, 5)):
                return tone(core, .55 + blot(x, y))
            if 1 <= qx <= 6 and 1 <= qy <= 6:
                v -= .2
        return tone(tones, v)
    paint(name, px)


def place(face, u, v, w, h, out0, out1):
    """A box standing on a block face: u, v across it from its lower left, out0..out1 px off its surface."""
    a, b = (u, v), (u + w, v + h)
    lo, hi = -out1, -out0
    return {
        'up': ([a[0], 16 + out0, a[1]], [b[0], 16 + out1, b[1]]), 'down': ([a[0], lo, a[1]], [b[0], hi, b[1]]),
        'north': ([a[0], a[1], lo], [b[0], b[1], hi]), 'south': ([a[0], a[1], 16 + out0], [b[0], b[1], 16 + out1]),
        'west': ([lo, a[1], a[0]], [hi, b[1], b[0]]), 'east': ([16 + out0, a[1], a[0]], [16 + out1, b[1], b[0]]),
    }[face]


OPPOSITE = {'up': 'down', 'down': 'up', 'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def box(frm, to, tex, uv=None, glow=0, skip=(), rotation=None, own=None):
    """An element with every face but `skip`; uv(face, w, h) -> [u0, v0, u1, v1]; own: {face: texture}."""
    dx, dy, dz = (to[i] - frm[i] for i in range(3))
    size = {'up': (dx, dz), 'down': (dx, dz), 'north': (dx, dy), 'south': (dx, dy), 'west': (dz, dy), 'east': (dz, dy)}
    faces = {}
    for f in FACES:
        if f in skip:
            continue
        w, h = size[f]
        faces[f] = {'uv': [round(c, 3) for c in (uv(f, w, h) if uv else [0, 0, min(16, w), min(16, h)])], 'texture': (own or {}).get(f, tex)}
    e = {'from': [round(c, 3) for c in frm], 'to': [round(c, 3) for c in to], 'faces': faces}
    if rotation:
        e['rotation'] = rotation
    if glow:
        e['shade'] = False
        e['neoforge_data'] = {'block_light': glow, 'sky_light': glow}
    if min(frm) < 0 or max(to) > 16 or rotation:  # smooth lighting turns what pokes out of the block black
        e.setdefault('neoforge_data', {})['ambient_occlusion'] = False
    return e


def egg(face, u, v, w, out, tex='#egg', glow=0):
    """A bulging egg: a body, and a smaller cap over it whose end shows what is inside."""
    shell = lambda f, a, b: [8, 0, 16, 8]
    end = lambda f, a, b: [0, 0, 8, 8] if f == face else [8, 0, 16, 8]
    f0, t0 = place(face, u, v, w, w, 0, out - 1)
    f1, t1 = place(face, u + 1, v + 1, w - 2, w - 2, out - 1, out)
    hide = (OPPOSITE[face],)
    return [box(f0, t0, tex, lambda f, a, b: [0, 8, 8, 16] if f == face else shell(f, a, b), glow, hide), box(f1, t1, tex, end, glow, hide)]


def clutch(face, rnd, sizes, tex='#egg', taken=()):
    """Eggs of these sizes set on a face without touching each other."""
    out, spots = [], list(taken)
    for w in sizes:
        for _ in range(200):
            u, v = rnd.randint(1, 15 - w), rnd.randint(1, 15 - w)
            if all(u + w <= a or a + c <= u or v + w <= b or b + c <= v for a, b, c in spots):
                spots.append((u, v, w))
                out += egg(face, u, v, w, {6: 3, 5: 2.5, 4: 2, 3: 1.6}[w], tex)
                break
    return out, spots


def cube(tex):
    e = box([0, 0, 0], [16, 16, 16], tex)
    for f in FACES:
        e['faces'][f]['cullface'] = f
    return e


def crystal(face, u, v, w, length, angle, axis, tex='#crystal'):
    f, t = place(face, u, v, w, w, -1, length)
    mid = [(a + b) / 2 for a, b in zip(*place(face, u, v, w, w, 0, 0))]
    return box(f, t, tex, lambda fc, a, b: [4, 4, 4 + min(12, max(1, a)), 4 + min(12, max(1, b))], 11, (OPPOSITE[face],), {'origin': mid, 'axis': axis, 'angle': angle})


def model(name, textures, elements, parent='minecraft:block/block'):
    with open(os.path.join(ASSETS, 'models/block', name + '.json'), 'w') as f:
        head = json.dumps({'parent': parent, 'render_type': 'minecraft:cutout', 'textures': textures})
        f.write(head[:-1] + ', "elements": [\n' + ',\n'.join(json.dumps(e) for e in elements) + '\n]}\n')  # an element a line


def tilt(face):
    """The two axes a crystal on this face may lean about."""
    return {'up': 'xz', 'down': 'xz', 'north': 'xy', 'south': 'xy', 'east': 'yz', 'west': 'yz'}[face]


def husk(face, u, v, w):
    """What a hatched or cut egg leaves: its torn rim round a dark hollow."""
    f, t = place(face, u, v, w, w, 0, .7)
    f1, t1 = place(face, u + 1, v + 1, w - 2, w - 2, .7, .75)
    hide = (OPPOSITE[face],)
    rim = lambda fc, a, b: [8, 8, 8 + min(8, a), 8 + min(8, b)]
    return [box(f, t, '#egg', rim, 0, hide), box(f1, t1, '#husk', lambda fc, a, b: [4, 4, 4 + min(8, a), 4 + min(8, b)], 0, hide)]


def sac():
    """Four looks, one a count of eggs left (crawler_sac is the full one): a face's five eggs go to husks a few at a time,
    and only a full sac's eggs are ripe, with a lit violet slit in each."""
    webbing('crawler_sac', STONE[:3], SILK, 'sac')
    eggs_texture('crawler_sac_egg', EGG, PLUM, {(3, 3), (4, 3)})
    eggs_texture('crawler_sac_egg_unripe', EGG[:4], [EGG[1], EGG[2], EGG[2]], set())
    # a hollow with torn threads across it, paler toward its rim (a husk shows the middle of this)
    torn, threads = _blotches('husk'), {(4, 4), (5, 4), (6, 4), (4, 5), (5, 5), (4, 6), (7, 5), (8, 6), (5, 7), (6, 8)}
    paint('crawler_sac_husk', lambda x, y: SILK[2] if (x, y) in threads else SILK[0] if x == 4 or y == 4
          else tone(PLUM[:3], .5 + torn(x, y)))
    slit = hexc(VEIN[3]) if isinstance(VEIN[3], str) else VEIN[3]
    paint('crawler_sac_slit', lambda x, y: slit)
    for eggs, whole in ((3, 5), (2, 3), (1, 1), (0, 0)):
        rnd = random.Random('sac')
        parts = [cube('#all')]
        for f in FACES:
            made, spots = clutch(f, rnd, (6, 5, 4, 4, 3))
            parts += made[:2 * whole]
            for u, v, w in spots[whole:]:
                parts += husk(f, u, v, w)
            if eggs == 3:
                for u, v, w in spots[:3]:  # the slit of each big egg shines, so a ripe sac reads in the dark
                    out = {6: 3, 5: 2.5, 4: 2}[w]
                    c = (w - 2) / 4
                    parts.append(box(*place(f, u + 1 + c * 1.5, v + 1 + c * 2, c, c, out, out + .05), '#slit', None, 13, (OPPOSITE[f],)))
        model('crawler_sac' if eggs == 3 else 'crawler_sac_%d' % eggs,
              {'all': 'endoverhaul:block/crawler_sac', 'egg': 'endoverhaul:block/crawler_sac_egg' + ('' if eggs == 3 else '_unripe'),
               'husk': 'endoverhaul:block/crawler_sac_husk', 'slit': 'endoverhaul:block/crawler_sac_slit', 'particle': '#all'}, parts)
    with open(os.path.join(ASSETS, 'blockstates/crawler_sac.json'), 'w') as f:
        json.dump({'variants': {'eggs=%d' % n: {'model': 'endoverhaul:block/crawler_sac' + ('' if n == 3 else '_%d' % n)} for n in range(4)}}, f)
        f.write('\n')


def chime():
    webbing('chime_nest', VEIN[:3], CALCITE, 'chime')
    eggs_texture('chime_nest_egg', LILAC, AMETHYST[1:4], {(3, 3), (4, 4)})
    tex = {'all': 'endoverhaul:block/chime_nest', 'egg': 'endoverhaul:block/chime_nest_egg', 'crystal': 'minecraft:block/amethyst_block', 'particle': '#all'}
    for name, laid in (('chime_nest', False), ('chime_nest_egg', True)):
        rnd = random.Random('chime_nest')
        parts = [cube('#all')]
        for f in FACES:
            big = [(4, 4, 8)] if laid else []
            if laid:
                a, b = place(f, 4, 4, 8, 8, 0, 3)
                c, d = place(f, 5, 5, 6, 6, 3, 4.5)
                parts.append(box(a, b, '#egg', lambda fc, w, h, f=f: [0, 8, 8, 16] if fc == f else [8, 0, 16, 8], 12, (OPPOSITE[f],)))
                parts.append(box(c, d, '#egg', lambda fc, w, h, f=f: [0, 0, 8, 8] if fc == f else [8, 0, 16, 8], 12, (OPPOSITE[f],)))
            got, spots = clutch(f, rnd, (3, 3) if laid else (5, 4, 4), taken=big)
            parts += got
            grown = 0
            for u, v in rnd.sample([(1, 1), (12, 1), (1, 12), (12, 12), (7, 0), (0, 7), (13, 7), (7, 13)], 8):
                if grown == 3:
                    break
                w = 1.3 if grown else 2
                if all(u + w <= a or a + c <= u or v + w <= b or b + c <= v for a, b, c in spots):
                    parts.append(crystal(f, u, v, w, 2.8 + 2 * (grown == 0), rnd.choice((-22.5, 22.5)), rnd.choice(tilt(f))))
                    spots.append((u, v, w))
                    grown += 1
        model(name, tex, parts)


COCOON = [  # (inset, y0, y1): BoundCocoonBlock.SHAPE
    (6, 14, 16), (4, 11, 14), (2, 3, 11), (4, 1, 3), (6, 0, 1)]


def cocoon():
    blot = _blotches('cocoon')

    def plate(x, y):
        # overlapping plates, four high, each row set half a plate over from the last
        row, col = y // 4, (x + (y // 4 % 2) * 3) % 6
        if y % 4 == 3:
            return STONE[1]
        if col == 0:
            return PLATE[0]
        return tone(PLATE, .9 - .2 * (y % 4) + blot(x, y) * .5) if y % 4 else PLATE[4]
    paint('bound_cocoon', plate)
    iron = _blotches('cocoon_iron')
    paint('bound_cocoon_iron', lambda x, y: IRON[0] if (x % 4, y % 2) in ((3, 0), (3, 1)) else tone(IRON[1:], .75 - .35 * (y % 2) + iron(x, y) * .3))
    paint('bound_cocoon_seam', lambda x, y: tone(EYE, .75 + iron(x, y) * .6) if 1 <= x % 8 <= 6 else EYE[0])
    tex = {'plate': 'endoverhaul:block/bound_cocoon', 'iron': 'endoverhaul:block/bound_cocoon_iron', 'seam': 'endoverhaul:block/bound_cocoon_seam', 'particle': '#plate'}
    side = ('north', 'south', 'west', 'east')
    for name, gap in (('bound_cocoon', 1), ('bound_cocoon_stirring', 2.5)):
        parts = []
        for i, (n, y0, y1) in enumerate(COCOON):
            uv = lambda f, w, h, n=n, y0=y0, y1=y1: [n, n, 16 - n, 16 - n] if f in ('up', 'down') else [n, 16 - y1, 16 - n, 16 - y0]
            parts.append(box([n, y0, n], [16 - n, y1, 16 - n], '#iron' if i in (0, 4) else '#plate', uv))
        # two bands of iron round it, and a lock on each side where the chains cross
        for y in (4, 9):
            parts.append(box([1.5, y, 1.5], [14.5, y + 1.2, 14.5], '#iron', lambda f, w, h: [0, 0, 13, 13] if f in ('up', 'down') else [0, 2, 13, 3.2]))
        for f in side:
            c0, c1 = place(f, 7, 3, 2, 8, -1.8, -1.2)
            parts.append(box(c0, c1, '#iron', lambda fc, w, h: [0, 0, 2, 8], skip=(OPPOSITE[f],)))
            # the light in its seams: slits either side of the chain, wider when it stirs
            for u in (4 - gap / 2, 12 - gap / 2):
                s0, s1 = place(f, u, 5.4, gap, 3.4, -2.6, -1.95)
                parts.append(box(s0, s1, '#seam', lambda fc, w, h: [1, 1, 1 + w, 1 + h], 15 if gap > 1 else 9, (OPPOSITE[f],)))
        model(name, tex, parts)



HUSK = ramp('5b3d6e', '7a5590', '9a73af', 'b895c9', 'd3b9de')
PALE_HUSK = ramp('8a6a9c', 'a98bb8', 'c8b0d2', 'e2d3e8', 'f6eef8')
CELLS = ((1, 8.5, 6), (9, 7, 6), (4.5, .8, 5.5))  # (across, up, width) on each side


def chorus():
    blot = _blotches('chorus_nest')

    def rind(x, y):
        # strips of chewed rind laid round and round, each overlapping the one below
        wave = (y + round(math.sin(x * math.tau / 16 + (y // 4) * 1.7))) % 4
        v = (.95, .7, .5, .12)[wave] + blot(x, y) * .5
        return tone(HUSK, v)
    paint('chorus_nest_side', rind)
    paint('chorus_nest_top', lambda x, y: tone(HUSK, (.95, .6, .2)[int(((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5 + math.atan2(y - 7.5, x - 7.5) / math.tau * 3) % 3] + blot(x, y) * .4))

    def cells(x, y):
        # 4x4 tiles, across: empty, a head looking out, full, full with a head; below them the rim's own skin
        if y >= 4:
            return tone(PALE_HUSK, .9 - .1 * (y % 6) + blot(x, y) * .4)
        kind, a, b = x // 4, x % 4, y
        deep, glow = [hexc(c) for c in ('1c1024', '24162e', '3a2549')], [hexc(c) for c in ('7a3fc0', 'a45ee8', 'cf94ff', 'e9c8ff')]
        c = glow[min(3, 3 - b + (a % 3 == 1))] if kind >= 2 else deep[2 if b == 3 else (a + b) % 2]
        if kind % 2:
            if b >= 1 and 1 <= a <= 2:
                c = HUSK[0] if b > 1 else HUSK[2]
            if b == 2 and a in (0, 3):
                c = HUSK[1]  # feelers either side
            if b == 0 and a in (0, 3):
                c = PALE_HUSK[3]
        return c
    paint('chorus_nest_cells', cells)
    tex = {'side': 'endoverhaul:block/chorus_nest_side', 'top': 'endoverhaul:block/chorus_nest_top', 'cells': 'endoverhaul:block/chorus_nest_cells', 'particle': '#side'}
    for full in (False, True):
        for home in range(4):
            shell = cube('#side')
            shell['faces']['up']['texture'] = shell['faces']['down']['texture'] = '#top'
            parts = [shell]
            for f in ('north', 'south', 'west', 'east'):
                for i, (u, v, w) in enumerate(CELLS):
                    back = (OPPOSITE[f],)
                    rim = lambda fc, a, b: [0, 5, min(16, a), 5 + min(11, b)]
                    for du, dv, dw, dh in ((0, 0, w, 1), (0, w - 1, w, 1), (0, 1, 1, w - 2), (w - 1, 1, 1, w - 2)):
                        parts.append(box(*place(f, u + du, v + dv, dw, dh, 0, 1.6 if dv == 0 and dh == 1 else 1.1), '#cells', rim, skip=back))
                    t = (2 if full else 0) + (1 if i < home else 0)
                    parts.append(box(*place(f, u + 1, v + 1, w - 2, w - 2, 0, .15), '#cells', lambda fc, a, b, f=f, t=t: [t * 4, 0, t * 4 + 4, 4] if fc == f else [0, 0, 1, 1],
                                     11 if full else 0, back))
            for f in ('up', 'down'):
                parts.append(box(*place(f, 3, 3, 10, 10, 0, 1.2), '#top', lambda fc, a, b, f=f: [3, 3, 13, 13] if fc == f else [0, 0, 10, 1.2], skip=(OPPOSITE[f],)))
            model('chorus_nest' + ('_full' if full else '') + (f'_c{home}' if home else ''), tex, parts)


sac()
chime()
cocoon()
chorus()
