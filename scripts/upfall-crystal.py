#!/usr/bin/env python3
"""Upfall Crystal and Upfall Cluster: their textures, block models and block states (needs pillow).

A crystal is a shell of pearl facets one can look into, round a lilac core that gives its own light. Each facet is painted
for the side it faces (the End's light comes from the south-east), so the models are never turned. The parts are those of
gravity/UpfallCrystalBlock.Part. Run it, then look: scripts/tour.sh crystals.
  python3 scripts/upfall-crystal.py [--preview OUT.png]
"""
import json, math, os, random, sys
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul')
PEARL, LILAC, WHITE = (0xF4, 0xF0, 0xFF), (0x9C, 0x7B, 0xFF), (255, 255, 255)
SHADE = (0x9A, 0x82, 0xE2)  # pearl on its dark side
DEEP = (0x6F, 0x4E, 0xD8)
# how dark each side is: lit from the south-east
TONE = {'se': 0.0, 's': 0.12, 'e': 0.22, 'sw': 0.4, 'ne': 0.45, 'w': 0.72, 'n': 0.82, 'nw': 1.0, 'up': 0.0, 'down': 0.8}
S = 128
atlas = Image.new('RGBA', (S, S))
_x = _y = _row = 0
rng = random.Random(7)


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def rgba(c, a=255):
    return tuple(max(0, min(255, round(v))) for v in c) + (round(a),)


def alloc(w, h, paint):
    """A new patch of the sheet, one pixel a unit; paint(x, y) -> rgba. Returns its uv."""
    global _x, _y, _row
    w, h = max(1, math.ceil(w)), max(1, math.ceil(h))
    if _x + w > S:
        _x, _y, _row = 0, _y + _row, 0
    assert _y + h <= S, 'the sheet is full'
    for i in range(w):
        for j in range(h):
            atlas.putpixel((_x + i, _y + j), paint(i, j))
    uv = [_x * 16 / S, _y * 16 / S, (_x + w) * 16 / S, (_y + h) * 16 / S]
    _x, _row = _x + w, max(_row, h)
    return uv


def facet(w, h, side, tip=False):
    """One face of a crystal: a bright edge, a clear middle with glints slanting through it; tip: a triangle coming to a point."""
    t = TONE[side]
    wide = max(1, math.ceil(w))
    base = mix(PEARL, SHADE, t)
    phase = rng.randrange(12)

    def paint(x, y):
        left, right = 0, wide - 1
        if tip:
            half = max(1.0, (y + 1.6) / h * wide / 2)
            mid = (wide - 1) / 2
            left, right = math.ceil(mid - half), math.floor(mid + half)
            if x < left or x > right:
                return (0, 0, 0, 0)
            # solid, with the core's lilac as if seen through it (see model())
            if left < x < right:
                k = (x * 2 + y + phase) % 13
                return rgba(mix(base, WHITE, 0.75 - 0.3 * t) if k < 2 else mix(base, LILAC, 0.22 if k < 8 else 0.3))
        if x == left:
            return rgba(mix(base, WHITE, 0.9 - 0.5 * t), 255)
        if x == right and wide > 2:
            return rgba(mix(base, LILAC, 0.16 + 0.12 * t), 255 if tip else 245)
        k = (x * 2 + y + phase) % 13
        if k < 2:
            return rgba(mix(base, WHITE, 0.75 - 0.3 * t), 238)
        return rgba(mix(base, LILAC, 0.05 if k < 8 else 0.12), 176 if k < 8 else 192)
    return alloc(w, h, paint)


def core(w, h, tip=False):
    wide = max(1, math.ceil(w))
    phase = rng.randrange(9)

    def paint(x, y):
        if tip:
            half = max(0.8, (y + 1.6) / h * wide / 2)
            if abs(x - (wide - 1) / 2) > half:
                return (0, 0, 0, 0)
        d = abs(x - (wide - 1) / 2) / max(1, wide / 2)
        c = mix(mix(PEARL, LILAC, 0.62), LILAC, d)
        return rgba(mix(c, WHITE, 0.45) if (x + y * 2 + phase) % 9 == 0 else c)
    return alloc(w, h, paint)


def fresh(w, h):
    """Where it broke: uneven, bright."""
    return alloc(w, h, lambda x, y: rgba(mix(PEARL, LILAC, rng.choice([0, .05, .1, .3, .45])), 250))


GLOW = {'block_light': 15, 'sky_light': 15}  # the core lights the whole of it; anything less is yellow in the End's dark


def el(frm, to, faces, rot=None):
    e = {'from': [round(v, 3) for v in frm], 'to': [round(v, 3) for v in to]}
    if rot:
        e['rotation'] = {'origin': list(rot[0]), 'axis': rot[1], 'angle': rot[2]}
    e['shade'] = False
    e['faces'] = {k: {'uv': [round(v, 4) for v in uv], 'texture': '#c'} for k, uv in faces.items()}
    e['neoforge_data'] = GLOW
    return e


class Column:
    """An eight-sided crystal of half width a, its corners cut by c; its faces painted once and used by every part."""

    def __init__(self, a, c, h=16, glow=False):
        self.a, self.c, self.h = a, c, h
        w, d = 2 * (a - c), c * math.sqrt(2)
        self.uv = {s: core(w, h) if glow else facet(w, h, s) for s in ('s', 'e', 'n', 'w')}
        self.uv |= {s: core(d, h) if glow else facet(d, h, s) for s in ('se', 'sw', 'ne', 'nw')}

    def cut(self, s, y0, y1):
        u0, v0, u1, v1 = self.uv[s]
        k = (v1 - v0) / self.h
        return [u0, v1 - y1 * k, u1, v1 - y0 * k]

    def at(self, y0, y1, x=8.0, z=8.0):
        a, c = self.a, self.c
        w, far, d = a - c, (2 * a - c) / math.sqrt(2), c / math.sqrt(2)
        o = (x, 8, z)
        return [el((x - w, y0, z - a), (x + w, y1, z + a), {'north': self.cut('n', y0, y1), 'south': self.cut('s', y0, y1)}),
                el((x - a, y0, z - w), (x + a, y1, z + w), {'east': self.cut('e', y0, y1), 'west': self.cut('w', y0, y1)}),
                el((x - d, y0, z - far), (x + d, y1, z + far), {'north': self.cut('nw', y0, y1), 'south': self.cut('se', y0, y1)}, (o, 'y', 45)),
                el((x - d, y0, z - far), (x + d, y1, z + far), {'north': self.cut('ne', y0, y1), 'south': self.cut('sw', y0, y1)}, (o, 'y', -45))]


TAN, COS = math.tan(math.radians(22.5)), math.cos(math.radians(22.5))


class Point:
    """Four faces leaning in to a point."""

    def __init__(self, a, glow=False):
        self.a, self.slant = a, a / TAN / COS
        self.uv = {s: core(2 * a, self.slant, True) if glow else facet(2 * a, self.slant, s, True) for s in ('s', 'e', 'n', 'w')}

    def at(self, top, x=8.0, z=8.0):
        a, o, y0 = self.a, (x, round(top, 3), z), top - self.slant
        out = [el((x - a, y0, z), (x + a, top, z), {'south': self.uv['s']}, (o, 'x', -22.5)),
                el((x - a, y0, z), (x + a, top, z), {'north': self.uv['n']}, (o, 'x', 22.5)),
                el((x, y0, z - a), (x, top, z + a), {'east': self.uv['e']}, (o, 'z', 22.5)),
                el((x, y0, z - a), (x, top, z + a), {'west': self.uv['w']}, (o, 'z', -22.5))]
        for e in out:
            e['cut'] = True
        return out


class Splinter:
    """A small four-sided crystal that can lean: a shell, a core and a tip in two steps."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.uv = {s: facet(w, h, s) for s in ('s', 'e', 'n', 'w')}
        self.tip = {s: facet(max(1, w * 0.62), max(1, w * 0.8), s) for s in ('s', 'e', 'n', 'w')}
        self.end = fresh(w, w)
        self.heart = core(max(1, w - 1.6), h)

    def at(self, foot, tilt=None):
        x, y, z = foot
        rot = (foot, tilt[0], tilt[1]) if tilt else None
        out, w, h = [], self.w, self.h
        four = lambda uv: {'south': uv['s'], 'east': uv['e'], 'north': uv['n'], 'west': uv['w'], 'up': self.end}
        i = w / 2 - 0.8
        if i > 0.2:
            out.append(el((x - i, y, z - i), (x + i, y + h - 0.6, z + i), {k: self.heart for k in ('north', 'south', 'east', 'west')}, rot))
        out.append(el((x - w / 2, y, z - w / 2), (x + w / 2, y + h, z + w / 2), four(self.uv), rot))
        y += h
        for f, s in ((0.62, 0.8), (0.28, 0.6)):
            r = w * f / 2
            out.append(el((x - r, y, z - r), (x + r, y + w * s, z + r), four(self.tip), rot))
            y += w * s
        return out


def flip(els):
    """The same hanging: up is down, and each side still faces, and is lit, as it was."""
    out = []
    for e in els:
        e = json.loads(json.dumps(e))
        a, b = e['from'][1], e['to'][1]
        e['from'][1], e['to'][1] = round(16 - b, 3), round(16 - a, 3)
        faces = {}
        for k, f in e['faces'].items():
            u = f['uv']
            f['uv'] = [u[0], u[3], u[2], u[1]]
            faces[{'up': 'down', 'down': 'up'}.get(k, k)] = f
        e['faces'] = faces
        if 'rotation' in e:
            r = e['rotation']
            r['origin'][1] = round(16 - r['origin'][1], 3)
            if r['axis'] != 'y':
                r['angle'] = -r['angle']
        out.append(e)
    return out


shell, heart = Column(7, 2.5), Column(3.4, 1.3, glow=True)
point, spark = Point(7), Point(3.2, True)
slim, slimheart = Column(3.6, 1.2), Column(1.7, 0.6, glow=True)
slimpoint, slimspark = Point(3.4), Point(1.6, True)
big, mid, small = Splinter(4, 7), Splinter(3, 5), Splinter(2, 3)
broken = {s: facet(6, 16, s) for s in ('s', 'e', 'n', 'w')}
crack, ledge = fresh(6, 6), fresh(14, 9)
stand, top = {s: facet(9, 16, s) for s in ('s', 'e', 'n', 'w')}, fresh(9, 9)


def cap(y):
    """The end of a shaft that breaks off at y."""
    return [el((1, y - 0.02, 3.5), (15, y, 12.5), {'up': ledge}), el((3.5, y - 0.03, 1), (12.5, y - 0.01, 15), {'up': ledge})]


def spire(top):
    return spark.at(top - 6.5) + point.at(top)


def collar():
    """What grows round a crystal's foot."""
    return (mid.at((3.4, 0, 12.6), ('x', 22.5)) + big.at((13, 0, 9.6), ('z', -22.5)) + small.at((11, 0, 14), ('x', 22.5))
            + mid.at((5, 0, 2.8), ('x', -22.5)) + small.at((2.2, 0, 7), ('z', 22.5)) + small.at((12.6, 0, 3), ('x', -22.5)))


def stump():
    """A broken end: four pieces left standing at their own heights, round one that carries what sits on the end."""
    out = heart.at(0, 9) + shell.at(0, 6) + cap(6)
    for x, z, h in ((2.3, 2.3, 9), (8, 2.3, 14), (2.3, 8, 12.6), (8, 8, 11)):
        f = {'up': crack}
        for k, s, outer in (('north', 'n', z < 5), ('south', 's', z > 5), ('west', 'w', x < 5), ('east', 'e', x > 5)):
            u = broken[s]
            f[k] = [u[0], u[3] - (h - 4) * 16 / S, u[2], u[3]]
        out.append(el((x, 4, z), (x + 5.7, h, z + 5.7), f))
    sides = {k: [u[0], u[1], u[2], u[3] - 4 * 16 / S] for k, u in ((k, stand[k[0]]) for k in ('north', 'south', 'west', 'east'))}
    return out + [el((3.6, 4, 3.6), (12.4, 16, 12.4), {**sides, 'up': top})]


def grown(ripe):
    """The cluster: one tall crystal, others leaning out round it; ripe, with fresh shards between."""
    out = slimheart.at(0, 8) + slim.at(0, 8) + slimspark.at(12) + slimpoint.at(16)
    out += big.at((4.6, 0, 8.6), ('z', 22.5)) + big.at((9, 0, 4.4), ('x', -22.5)) + mid.at((11.6, 0, 7.4), ('z', -22.5)) + mid.at((7, 0, 11.8), ('x', 22.5))
    out += small.at((12, 0, 11.4), ('x', 22.5)) + small.at((4.2, 0, 4), ('z', 22.5))
    if ripe:
        out += small.at((11.6, 0, 4.2)) + small.at((4, 0, 12.2)) + mid.at((12.6, 0, 9.4), ('z', -45)) + mid.at((3.4, 0, 6.4), ('z', 45))
    return out


FACES = {f: {'uv': [0, 0, 16, 16], 'texture': '#all', 'cullface': f} for f in ('down', 'up', 'north', 'south', 'west', 'east')}


def rough():
    seams = json.loads(json.dumps(FACES))
    for f in seams.values():
        f['texture'] = '#seams'
    return [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': FACES}, {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': seams, 'shade': False, 'neoforge_data': GLOW}]


def rough_textures():
    """Crystal in the mass: plates of pearl, each tilted its own way, with the core's light in the seams between them."""
    r = random.Random(23)
    seeds = [(r.uniform(0, 16), r.uniform(0, 16), r.choice([0.0, 0.08, 0.2, 0.34, 0.5])) for _ in range(7)]
    plate, seam = Image.new('RGBA', (16, 16)), Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            near = sorted((math.hypot((x - sx + 8) % 16 - 8, ((y - sy + 8) % 16 - 8) * 0.75), i) for i, (sx, sy, _) in enumerate(seeds))
            gap, (sx, sy, t) = near[1][0] - near[0][0], seeds[near[0][1]]
            dx, dy = (x - sx + 8) % 16 - 8, (y - sy + 8) % 16 - 8
            c = mix(PEARL, SHADE, min(1, max(0, t + (dx + dy) * 0.045)))
            if gap < 0.5:
                c = mix(LILAC, PEARL, 0.4)
                seam.putpixel((x, y), rgba(mix(LILAC, PEARL, 0.55 if (x * 5 + y * 3) % 7 < 3 else 0.25)))
            elif dx + dy < -2.6 and gap < 2.2:
                c = mix(c, WHITE, 0.85)
            plate.putpixel((x, y), rgba(c))
    return plate, seam


def model(name, els, **extra):
    """The see-through layer writes its depth even where a pixel is empty, and would cut dark corners out of the void's haze
    round every point: so the points (triangles) are drawn solid in the cutout layer, the rest see-through."""
    m = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent', 'ambientocclusion': False,
         'textures': {'c': 'endoverhaul:block/upfall_crystal_facets', 'particle': 'endoverhaul:block/upfall_crystal'}, 'elements': els}
    m.update(extra)
    cut, glass = ([{k: v for k, v in e.items() if k != 'cut'} for e in els if e.get('cut', False) == c] for c in (True, False))
    if cut:
        del m['elements']
        layer = lambda kind, e: {'render_type': 'minecraft:' + kind, 'ambientocclusion': False, 'textures': m['textures'], 'elements': e}
        del m['render_type']
        m |= {'loader': 'neoforge:composite', 'children': {'points': layer('cutout', cut), 'glass': layer('translucent', glass)}}
    write('models/block/' + name + '.json', m)
    return m


def write(path, data):
    with open(os.path.join(ROOT, path), 'w') as f:
        json.dump(data, f, separators=(',', ':'))
        f.write('\n')




def main():
    P = 'endoverhaul:block/upfall_crystal_'
    twin = (heart.at(0, 5) + shell.at(0, 5) + cap(5) + slim.at(5, 9, 5.2, 6) + slimheart.at(5, 9, 5.2, 6) + slimpoint.at(16, 5.2, 6) + slimspark.at(13, 5.2, 6)
            + slimpoint.at(12.5, 10.6, 9.8) + slimspark.at(9, 10.6, 9.8) + mid.at((10.4, 4, 5), ('z', -22.5)))
    models = {
        'shaft': heart.at(0, 16) + shell.at(0, 16),
        'shaft_spur': heart.at(0, 16) + shell.at(0, 16) + mid.at((13.4, 5, 7), ('z', -45)) + small.at((5, 9, 13.6), ('x', 45)),
        'foot': heart.at(0, 16) + shell.at(0, 16) + collar(),
        'tip': spire(16), 'tip_twin': twin,
        'broken': stump(),
        'stub': spire(16) + collar(),
    }
    for a, b in (('head', 'foot'), ('drop', 'tip'), ('drop_twin', 'tip_twin'), ('broken_down', 'broken'), ('stub_down', 'stub')):
        models[a] = flip(models[b])
    for k, els in models.items():
        model('upfall_crystal_' + k, els)
    model('upfall_crystal', rough(), render_type='minecraft:cutout', ambientocclusion=True,
          textures={'all': 'endoverhaul:block/upfall_crystal', 'seams': 'endoverhaul:block/upfall_crystal_seams', 'particle': 'endoverhaul:block/upfall_crystal'})
    v = lambda *names: [{'model': P + n, 'weight': w} for n, w in names]
    write('blockstates/upfall_crystal.json', {'variants': {
        'part=rough': {'model': 'endoverhaul:block/upfall_crystal'}, 'part=shaft': v(('shaft', 4), ('shaft_spur', 1)),
        'part=foot': {'model': P + 'foot'}, 'part=head': {'model': P + 'head'}, 'part=tip': v(('tip', 3), ('tip_twin', 2)), 'part=drop': v(('drop', 3), ('drop_twin', 2)),
        'part=broken': {'model': P + 'broken'}, 'part=broken_down': {'model': P + 'broken_down'}, 'part=stub': {'model': P + 'stub'}, 'part=stub_down': {'model': P + 'stub_down'}}})
    for ripe in (False, True):
        n = 'upfall_cluster' + ('_ripe' if ripe else '')
        model(n, grown(ripe))
        model(n + '_down', flip(grown(ripe)))
    states = {}
    for face, turn in (('up', {}), ('down', {}), ('north', {'x': 90}), ('south', {'x': 90, 'y': 180}), ('west', {'x': 90, 'y': 270}), ('east', {'x': 90, 'y': 90})):
        for ripe in (False, True):
            states[f'facing={face},ripe={str(ripe).lower()}'] = {'model': 'endoverhaul:block/upfall_cluster' + ('_ripe' if ripe else '') + ('_down' if face == 'down' else ''), **turn}
    write('blockstates/upfall_cluster.json', {'variants': states})
    plate, seam = rough_textures()
    plate.save(os.path.join(ROOT, 'textures/block/upfall_crystal.png'))
    seam.save(os.path.join(ROOT, 'textures/block/upfall_crystal_seams.png'))
    atlas.save(os.path.join(ROOT, 'textures/block/upfall_crystal_facets.png'))
    # held and in a slot: a crystal with its foot, as one stands alone
    write('models/item/upfall_crystal.json', {'parent': P + 'stub', 'gui_light': 'front', 'display': {
        'gui': {'rotation': [22, -30, 0], 'translation': [0, 0.4, 0], 'scale': [0.8, 0.8, 0.8]}}})
    write('models/item/upfall_cluster.json', {'parent': 'endoverhaul:block/upfall_cluster', 'gui_light': 'front', 'display': {
        'gui': {'rotation': [22, -30, 0], 'translation': [0, 0.2, 0], 'scale': [0.9, 0.9, 0.9]}}})
    if '--preview' in sys.argv:
        preview(sys.argv[sys.argv.index('--preview') + 1], {**models, 'cluster': grown(False), 'cluster_ripe': grown(True), 'rough': rough()})


def preview(out, models):
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '../packs/endoverhaul3d/gen'))
    import numpy as np
    import render as R

    faces = []

    def raster(col, zbuf, P, UV, tex, shade, tint, N):
        faces.append((sum(p[2] for p in P), P, UV, tex, shade, N))
    R_raster, R.raster = R.raster, raster

    def blend(col, P, UV, tex, shade, N):
        sx, sy = np.array([(p[0] + .5) * N for p in P]), np.array([(.5 - p[1]) * N for p in P])
        den = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
        if abs(den) < 1e-9:
            return
        X, Y = np.meshgrid(np.arange(N) + .5, np.arange(N) + .5)
        a = ((sy[1] - sy[2]) * (X - sx[2]) + (sx[2] - sx[1]) * (Y - sy[2])) / den
        b = ((sy[2] - sy[0]) * (X - sx[2]) + (sx[0] - sx[2]) * (Y - sy[2])) / den
        c = 1 - a - b
        ok = (a >= 0) & (b >= 0) & (c >= 0)
        u, v = a * UV[0][0] + b * UV[1][0] + c * UV[2][0], a * UV[0][1] + b * UV[1][1] + c * UV[2][1]
        h, w = tex.shape[:2]
        t = tex[np.clip((v / 16 * h).astype(int), 0, h - 1), np.clip((u / 16 * w).astype(int), 0, w - 1)]
        al = (t[..., 3:] * ok[..., None])
        col[..., :3] = col[..., :3] * (1 - al) + t[..., :3] * shade * al
        col[..., 3] = 1
    cells, n = [], 224
    for name, els in models.items():
        faces.clear()
        m = {'textures': {'c': 'f', 'all': 'a', 'seams': 's'}, 'elements': els, 'display': {'gui': {'rotation': [15, -35, 0], 'scale': [.62] * 3}}}
        files = {'f': 'upfall_crystal_facets', 'a': 'upfall_crystal', 's': 'upfall_crystal_seams'}
        R.render(m, lambda r: os.path.join(ROOT, 'textures/block', files[r] + '.png'), size=n, ss=1)
        col = np.zeros((n, n, 4), np.float32)
        col[...] = (.07, .2, .22, 1)
        for _, P, UV, tex, shade, N in sorted(faces, key=lambda f: f[0]):
            blend(col, P, UV, tex, shade, N)
        cells.append(Image.fromarray((np.clip(col, 0, 1) * 255).astype(np.uint8), 'RGBA'))
    sheet = Image.new('RGBA', (5 * n, (len(cells) + 4) // 5 * n))
    for i, c in enumerate(cells):
        sheet.paste(c, (i % 5 * n, i // 5 * n))
    sheet.save(out)
    R.raster = R_raster


if __name__ == '__main__':
    main()
