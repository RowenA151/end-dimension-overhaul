"""End nature: corals, shelf and drift crystals, grove plants, chorus litter, tendrils, and the creature drops
(husk segment, cracked shulker shell, dragon and wyrm scales, wing membrane, architectural fragment).

Most shapes are thin square bars (stems, branches, bones) and prisms (crystals) built with mc boxes, coloured from
small gradient textures drawn here in each sprite's own palette. Thin flat parts (coral fan blades, the scales'
faces, membrane panels) are the sprite's own pixels extruded with voxel.extrude and bent with element rotations.
"""
import json
import math
import os

from PIL import Image

import mc
from items import containers
import voxel

MOD = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../../../src/main/resources/assets/endoverhaul')


# ---------------------------------------------------------------------------------------------------- colours

def hexrgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def jitter(x, y, seed):
    """Deterministic -1..1 noise."""
    n = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xffffffff
    n = ((n ^ (n >> 13)) * 1274126177) & 0xffffffff
    return ((n >> 8) & 0xff) / 127.5 - 1.0


def band_texture(bands, noise=5, seed=0):
    """16x16 texture of 8 vertical bands, each 2 px wide: band k fades from bands[k][0] (top) to bands[k][1]
    (bottom). A face takes band k with uv (2k, v0, 2k+2, v1), so v picks where along the gradient it sits."""
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for k in range(8):
        top, bot = bands[min(k, len(bands) - 1)]
        top, bot = hexrgb(top) if isinstance(top, str) else top, hexrgb(bot) if isinstance(bot, str) else bot
        for y in range(16):
            c = mix(top, bot, y / 15)
            for x in (2 * k, 2 * k + 1):
                j = jitter(x, y, seed) * noise
                px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def dense(im):
    """The sprite with every transparent pixel filled from its nearest opaque one: a solid swatch in its palette."""
    im = im.copy()
    px = im.load()
    opaque = [(x, y) for y in range(16) for x in range(16) if px[x, y][3] >= 128]
    src = {p: px[p] for p in opaque}
    for y in range(16):
        for x in range(16):
            if px[x, y][3] < 128:
                q = min(opaque, key=lambda p: (p[0] - x) ** 2 + (p[1] - y) ** 2 + 0.01 * ((p[0] * 7 + p[1] * 3 + x + y) % 5))
                px[x, y] = src[q][:3] + (255,)
            else:
                px[x, y] = px[x, y][:3] + (255,)
    return im


# ---------------------------------------------------------------------------------------------------- shapes

def band_uv(k, v0=0, v1=16, w=2):
    return (2 * k, v0, 2 * k + min(2, w), v1)


def tip_of(base, h, tilt):
    x, y, z = base
    if not tilt:
        return (x, y + h, z)
    axis, a = tilt
    r = math.radians(a)
    if axis == 'z':
        return (x - h * math.sin(r), y + h * math.cos(r), z)
    return (x, y + h * math.cos(r), z + h * math.sin(r))


def bar(tex, k, base, h, w=1.0, tilt=None, v=(0, 16), d=None, ends=('up', 'down'), tint=None):
    """An upright w x d bar of height h standing on base (x, y, z), turned about its foot by tilt=(axis, angle).
    Coloured from band k of tex, v the gradient span its sides take. -> element."""
    d = d or w
    x, y, z = base
    side = band_uv(k, v[0], v[1])
    uvs = {s: side for s in ('north', 'south', 'east', 'west')}
    uvs['up'] = band_uv(k, v[0], v[0] + 1)
    uvs['down'] = band_uv(k, v[1] - 1, v[1])
    skip = tuple(s for s in ('up', 'down') if s not in ends)
    rot = (base, tilt[0], tilt[1]) if tilt and tilt[1] else None
    return mc.solid((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), tex, uvs, rotation=rot, skip=skip,
                    tint=tint)


def cube(tex, k, c, s, v=(0, 16), sy=None, sz=None):
    x, y, z = c
    sy, sz = sy or s, sz or s
    uv = band_uv(k, v[0], v[1])
    return mc.solid((x - s / 2, y - sy / 2, z - sz / 2), (x + s / 2, y + sy / 2, z + sz / 2), tex,
                    {d: uv for d in mc.FACES})


def branch(tex, k, base, segs, w=1.0, joints=True, v=(0, 16)):
    """A chain of bars: segs = [(length, tilt)], each starting where the last ended. -> (elements, end point)."""
    els, p = [], base
    n = len(segs)
    for i, (h, tilt) in enumerate(segs):
        vv = (v[0] + (v[1] - v[0]) * (n - 1 - i) / n, v[0] + (v[1] - v[0]) * (n - i) / n)
        els.append(bar(tex, k, p, h, w, tilt, v=vv))
        p = tip_of(p, h, tilt)
        if joints and i < n - 1:
            els.append(cube(tex, k, (p[0], p[1], p[2]), w * 1.02, v=(vv[0], vv[0] + 1)))
    return els, p


def rotate_all(els, origin, axis, angle):
    for e in els:
        e['rotation'] = {'origin': [round(c, 4) for c in origin], 'axis': axis, 'angle': angle}
    return els


def region(fn):
    return [[bool(fn(x, y)) for x in range(16)] for y in range(16)]


def disp(base, gui=None, **slots):
    d = dict(base)
    if gui:
        d['gui'] = gui
    d.update(slots)
    return d


def gui(rx=25, ry=-40, s=1.0, tx=0.0, ty=0.0):
    return {'rotation': [rx, ry, 0], 'translation': [tx, ty, 0], 'scale': [s, s, s]}


def held(base, s):
    """base with the in-hand views scaled to s (big chunky objects fill the screen at the object default)."""
    d = dict(base)
    for k in ('firstperson_righthand', 'firstperson_lefthand', 'thirdperson_righthand', 'thirdperson_lefthand'):
        if k in d:
            d[k] = dict(d[k], scale=[s * (1 if 'first' in k else 0.85)] * 3)
    return d


# Upright plants and crystals: shown like a block in the inventory, held upright like a flower.
PLANT = disp(mc.DISPLAY_OBJECT)


# ---------------------------------------------------------------------------------------------------- coral

CORAL = {  # stem top, stem bottom, tip, base
    'domain_coral': ('d866ba', '922a7c', '8ff3ff', '6e1d5e'),
    'bleached_domain_coral': ('f0eef4', 'bebac6', 'ffffff', 'a8a3b2'),
}
# Branches of a coral bush: (foot, [(length, (axis, angle))...]); each ends in a glowing tip.
CORAL_BRANCHES = [
    ((7.6, 1.5, 8), [(5, ('z', 45)), (3.5, ('z', 22.5)), (3, ('z', 0))]),
    ((8.4, 1.5, 8), [(4.5, ('z', -45)), (4, ('z', -22.5)), (2.5, ('z', 0))]),
    ((8, 1.5, 8), [(5, None), (4.5, ('z', 0)), (3, ('z', -22.5))]),
    ((8, 1.5, 8.4), [(4.5, ('x', 45)), (3.5, ('x', 22.5)), (3, ('x', 0))]),
    ((8, 1.5, 7.6), [(4, ('x', -45)), (3.5, ('x', -22.5)), (2.5, ('z', 22.5))]),
]
# Side twigs: (branch index, segment end index, length, tilt)
CORAL_TWIGS = [(0, 1, 2.5, ('z', -22.5)), (1, 1, 2.5, ('z', 22.5)), (2, 0, 3, ('x', 45)), (2, 1, 2.5, ('z', 45)),
               (3, 0, 2.5, ('z', -45)), (4, 1, 2, ('z', 45))]


def coral(ctx, kind):
    top, bot, tip, base = CORAL[kind]
    tex = ctx.save_texture(kind, band_texture([(top, bot), (mix(hexrgb(tip), (255, 255, 255), 0.4), tip),
                                               (bot, base)]))
    els = [mc.solid((6, 0, 6), (10, 1.2, 10), 't', {d: band_uv(2, 12, 16) for d in mc.FACES}),
           mc.solid((7, 1.2, 7), (9, 2, 9), 't', {d: band_uv(0, 13, 16) for d in mc.FACES})]
    ends = []
    for foot, segs in CORAL_BRANCHES:
        e, p = branch('t', 0, foot, segs, w=1.2, v=(2, 16))
        els += e
        ends.append(p)
        els.append(cube('t', 1, p, 1.45, v=(0, 6)))
    for bi, si, h, tilt in CORAL_TWIGS:
        foot, segs = CORAL_BRANCHES[bi]
        p = foot
        for h0, t0 in segs[:si + 1]:
            p = tip_of(p, h0, t0)
        els.append(bar('t', 0, p, h, 0.9, tilt, v=(4, 10)))
        els.append(cube('t', 1, tip_of(p, h, tilt), 1.15, v=(0, 6)))
    return mc.model({'t': tex}, els, display=disp(PLANT, gui(s=1.0)))


def coral_fan(ctx, kind):
    """The sprite's fan, a pixel thick, folded into a shallow cup on a little stem."""
    im = ctx.image()
    grid = ctx.sprite()
    els = []
    for lo, hi, ang in ((0, 8, 22.5), (8, 16, -22.5)):
        part = voxel.extrude('fan', grid, profile='flat', thickness=1.0, z=8,
                             region=region(lambda x, y, lo=lo, hi=hi: lo <= x < hi))
        els += rotate_all(part, (8, 8, 8), 'y', ang)
    # a short 3D stem and foot below the fan
    c = im.getpixel((7, 12))[:3]
    d = tuple(int(v * 0.7) for v in c)
    tex = ctx.save_texture(kind + '_stem', band_texture([(c, d)]))
    els.append(bar('s', 0, (8, 0.5, 8), 3.6, 1.6))
    els.append(mc.solid((6.5, 0, 6.5), (9.5, 0.8, 9.5), 's', {f: band_uv(0, 12, 16) for f in mc.FACES}))
    return mc.model({'fan': ctx.layer0, 's': tex}, els, display=disp(PLANT, gui(rx=20, ry=-25, s=1.15, tx=1, ty=1.5)))



# ---------------------------------------------------------------------------------------------------- crystals

def crystal_texture(dark, mid, light, high):
    """Crystal faces: a bright left edge and top row, body fading from light (top) to dark (bottom), a shaded
    right strip. Side faces map (0, 1, w, 16); caps map the top rows."""
    dark, mid, light, high = (hexrgb(c) for c in (dark, mid, light, high))
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        t = y / 15
        body = mix(light, mid, min(1, t * 1.6)) if t < 0.62 else mix(mid, dark, (t - 0.62) / 0.38)
        for x in range(16):
            c = body
            if x == 0 or y == 0:
                c = mix(body, high, 0.75)
            elif x >= 13:
                c = mix(body, dark, 0.45)
            elif x == 1 and y < 8:
                c = mix(body, high, 0.3)
            j = jitter(x, y, 3) * 3
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def prism(tex, foot, w, h, tilt=None, point=0.0, d=None):
    """A crystal column of w x d on its foot, optionally with a pointed tip (point = tip height), turned about the
    foot. -> elements."""
    d = d or w
    x, y, z = foot
    rot = (foot, tilt[0], tilt[1]) if tilt and tilt[1] else None
    side = lambda ww: (0, 1, min(16, ww), 16)
    uvs = {'north': side(w), 'south': side(w), 'east': side(d), 'west': side(d),
           'up': (1, 1, min(13, 1 + w), min(13, 1 + d)), 'down': (0, 14, min(16, w), 16)}
    els = [mc.solid((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), tex, uvs, rotation=rot)]
    if point:
        for f, hh in ((0.62, point * 0.6), (0.28, point * 0.4)):
            y0 = y + h + (0 if f > 0.5 else point * 0.6)
            ww, dd = w * f, d * f
            uv = {k: (2, 1, 2 + max(0.5, min(12, ww)), 1 + max(0.5, hh)) for k in ('north', 'south', 'east', 'west')}
            uv['up'] = (3, 0, 4, 1)
            els.append(mc.solid((x - ww / 2, y0, z - dd / 2), (x + ww / 2, y0 + hh, z + dd / 2), tex, uv,
                                rotation=rot, skip=('down',)))
    return els


SHELF = {  # (x, z, width, height, tilt)
    'small_shelf_crystal_bud': [(8, 8.3, 2.6, 3.2, None), (6.2, 8.8, 2, 2.2, ('z', 22.5)),
                                (9.6, 7.0, 1.8, 1.8, ('x', -22.5))],
    'medium_shelf_crystal_bud': [(8, 8, 3, 5.5, None), (5.8, 8.6, 2.4, 3.8, ('z', 22.5)),
                                 (10.2, 8.4, 2.4, 3.2, ('z', -22.5)), (8.2, 5.8, 2, 2.6, ('x', -22.5))],
    'large_shelf_crystal_bud': [(8, 8, 3.4, 9, None), (5.2, 8.4, 2.8, 6.2, ('z', 22.5)),
                                (10.8, 8.2, 2.8, 5.2, ('z', -22.5)), (8.4, 5.4, 2.4, 4.2, ('x', -22.5)),
                                (7.6, 10.8, 2.4, 3.6, ('x', 22.5))],
    'shelf_crystal_cluster': [(8, 8, 3.8, 12.5, None), (4.9, 8.4, 3, 9, ('z', 22.5)), (11.1, 8.0, 3, 8, ('z', -22.5)),
                              (8.4, 4.8, 2.8, 6.5, ('x', -22.5)), (7.6, 11.2, 2.8, 7, ('x', 22.5)),
                              (3.2, 6.0, 2.2, 4.5, ('z', 45)), (12.8, 10.6, 2.2, 4, ('z', -45)),
                              (11.0, 4.6, 2.0, 3.5, ('x', -45))],
}
SHELF_GUI = {'small_shelf_crystal_bud': 1.7, 'medium_shelf_crystal_bud': 1.3, 'large_shelf_crystal_bud': 1.12,
             'shelf_crystal_cluster': 1.0}


def shelf_crystal(ctx, kind):
    tex = ctx.save_texture('shelf_crystal', crystal_texture('4c869a', '6faebe', 'c8eef2', 'eefbfc'))
    parts = SHELF[kind]
    top = max(p[3] for p in parts)
    y0 = 8 - top / 2  # stand the bud so it is centred in the slot
    els = []
    for x, z, w, h, tilt in parts:
        els += prism('c', (x, y0, z), w, h, tilt)
    s = SHELF_GUI[kind]
    return mc.model({'c': tex}, els, display=disp(PLANT, gui(s=s)))


UPFALL = ('6a4cc4', '9a7cff', 'cdbcff', 'ffffff')


def upfall_cluster(ctx):
    """Tall violet crystals, slimmer and more pointed than the Shelf's, leaning out of one foot."""
    tex = ctx.save_texture('upfall_crystal', crystal_texture(*UPFALL))
    els = []
    for x, z, w, h, tilt, tip in ((8, 8, 3.0, 11, None, 3.4), (5.4, 8.6, 2.4, 7.6, ('z', 22.5), 2.6), (10.6, 7.6, 2.4, 8.2, ('z', -22.5), 2.8),
                                  (8.6, 5.4, 2.2, 6.6, ('x', -22.5), 2.4), (7.4, 10.6, 2.2, 5.6, ('x', 22.5), 2.2),
                                  (3.8, 7.2, 1.7, 3.6, ('z', 45), 1.6), (12.2, 9.4, 1.7, 3.6, ('z', -45), 1.6)):
        els += prism('c', (x, 0.5, z), w, h, tilt, point=tip)
    return mc.model({'c': tex}, els, display=disp(PLANT, gui(s=0.98)))


def upfall_shard(ctx):
    """One long splinter off a cluster with a stub of its neighbour still on it."""
    tex = ctx.save_texture('upfall_crystal', crystal_texture(*UPFALL))
    els = prism('c', (7.6, 2.4, 8), 4.2, 7.6, ('z', -22.5), point=4.6, d=3.4)
    els += prism('c', (6.6, 2.0, 8.8), 2.4, 3.6, ('z', 22.5), point=2.2)
    els += prism('c', (8.6, 2.2, 6.6), 1.8, 2.6, ('x', -22.5), point=1.6)
    els.append(cube('f', 0, (7.7, 2.4, 8), 3.4, v=(10, 16), sy=1.8, sz=3.7))
    foot = ctx.save_texture('upfall_shard_foot', band_texture([(UPFALL[1], UPFALL[0])]))
    return mc.model({'c': tex, 'f': foot}, els, display=disp(mc.DISPLAY_ITEM, gui(rx=20, ry=-30, s=1.05)))


def gravity_crystal(ctx):
    """An Upfall crystal rooted in a clod of the End's dark rock, with star-gold flecks."""
    tex = ctx.save_texture('upfall_crystal', crystal_texture(*UPFALL))
    rock = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            j = jitter(x // 2, y // 2, 11) + 0.5 * jitter(x, y, 12)
            c = '3d2863' if j > 0.55 else '2a1b45' if j > -0.35 else '160d27'
            rock.putpixel((x, y), hexrgb(c) + (255,))
    for x, y in ((2, 3), (7, 1), (11, 4), (5, 9), (13, 10), (9, 13), (1, 12)):
        rock.putpixel((x, y), hexrgb('f0e0a8') + (255,))
    r = ctx.save_texture('gravity_crystal_rock', rock)
    els = []
    for frm, to in (((3, 0, 4), (13, 3.4, 12)), ((4.2, 0.4, 2.8), (11.6, 3.0, 13.2)), ((5, 3.4, 5.2), (11.2, 4.6, 10.8))):
        w, h, d = (to[i] - frm[i] for i in range(3))
        uv = {f: (frm[0], 16 - h, frm[0] + w, 16) for f in ('north', 'south')} | {f: (frm[2], 8 - h, frm[2] + d, 8) for f in ('east', 'west')}
        uv |= {f: (frm[0], frm[2], to[0], to[2]) for f in ('up', 'down')}
        els.append(mc.solid(frm, to, 'r', uv))
    for x, z, w, h, tilt, tip in ((8, 8, 4.0, 7.4, None, 3.6), (5.2, 8.6, 2.6, 4.4, ('z', 45), 2.0), (10.8, 7.4, 2.6, 4.4, ('z', -45), 2.0),
                                  (8.4, 10.4, 2.2, 3.6, ('x', 45), 1.6), (7.6, 5.4, 2.2, 3.4, ('x', -45), 1.6)):
        els += prism('c', (x, 3.4, z), w, h, tilt, point=tip)
    return mc.model({'c': tex, 'r': r}, els, display=disp(PLANT, gui(s=0.98)))


def drift_crystal(ctx):
    """The block as it stands while its field works, with its loose shards (scripts/drift-crystal.py makes both)."""
    els = []
    for part in ('drift_crystal', 'drift_crystal_ring'):
        with open(os.path.join(MOD, 'models/block', part + '.json')) as f:
            els += json.load(f)['elements']
    for e in els:
        e.pop('neoforge_data', None)
        e.pop('shade', None)
    return mc.model({'gem': 'endoverhaul:block/drift_crystal', 'ice': 'endoverhaul:block/drift_crystal_shard'}, els,
                    display=disp(PLANT, gui(s=0.86)))



# ---------------------------------------------------------------------------------------------------- plants

def roots(tex, k, c, reach=2.4, h=2.6, v=(12, 16), w=1.0):
    """Three little feet leaning in to the stem's base at c."""
    x, y, z = c
    return [bar(tex, k, (x + reach, y, z), h, w, ('z', 45), v=v), bar(tex, k, (x - reach, y, z), h, w, ('z', -45), v=v),
            bar(tex, k, (x, y, z + reach), h, w, ('x', -45), v=v)]


def petal_texture(light, mid, dark, seam):
    light, mid, dark, seam = (hexrgb(c) for c in (light, mid, dark, seam))
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        t = y / 15
        body = mix(light, mid, t * 2) if t < 0.5 else mix(mid, dark, (t - 0.5) * 2)
        for x in range(16):
            c = mix(body, seam, 0.55) if x % 4 == 0 else (mix(body, light, 0.25) if x % 4 == 2 else body)
            j = jitter(x, y, 7) * 3
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def bulb(tex, cx, cz, y0, y1, rmax, layers=5, top=0.45):
    """An upright rounded bud from stacked plus-shaped slices; widest at 'top' fraction... of its height."""
    els = []
    for i in range(layers):
        a, b = y0 + (y1 - y0) * i / layers, y0 + (y1 - y0) * (i + 1) / layers
        t = (i + 0.5) / layers
        k = (t - top) / ((1 - top) if t > top else top)
        r = rmax * math.sqrt(max(0.0, 1 - k * k)) ** 0.8 + 0.6
        v0, v1 = 16 * (1 - (i + 1) / layers), 16 * (1 - i / layers)
        for ra, rb in ((r, r * 0.5), (r * 0.5, r), (r * 0.82, r * 0.82)):
            uvs = {d: (8 - ra, v0, 8 + ra, v1) for d in ('north', 'south')}
            uvs.update({d: (8 - rb, v0, 8 + rb, v1) for d in ('east', 'west')})
            uvs['up'] = uvs['down'] = (8 - ra, 8 - rb, 8 + ra, 8 + rb)  # planar: overlapping caps agree
            els.append(mc.solid((cx - ra, a, cz - rb), (cx + ra, b, cz + rb), tex, uvs))
    return els


def breathbloom(ctx):
    stem = ctx.save_texture('breathbloom_stem', band_texture([('542668', '261630'), ('6e3884', '3a184a')]))
    pet = ctx.save_texture('breathbloom_bud', petal_texture('6e3884', '542668', '341e42', '1e0e28'))
    els = [bar('s', 0, (8, 0, 8), 8.5, 1.4)]
    els += roots('s', 0, (8, 0, 8), 2.0, 2.2)
    # two leaves, thin and angled up
    els.append(bar('s', 1, (8.4, 3.2, 8), 3.6, 1.5, ('z', -45), d=0.6))
    els.append(bar('s', 1, (7.6, 4.4, 8), 3.2, 1.5, ('z', 45), d=0.6))
    els += bulb('p', 8, 8, 7.5, 15.5, 3.2)
    els.append(bar('s', 0, (8, 15.3, 8), 0.9, 0.9, v=(0, 3)))
    return mc.model({'s': stem, 'p': pet}, els, display=disp(PLANT, gui(s=1.0)))


SPROUT = {  # stem top, stem bottom, glow tip
    'grove_sprout': ('7a3a9a', '4a1f62', '78f0ff'),
    'stable_grove_sprout': ('4a6a92', '24344f', 'ecfaff'),
    'unstable_grove_sprout': ('7a1656', '2a0a22', 'ff78cd'),
}


def grove_sprout(ctx, kind):
    top, bot, tip = SPROUT[kind]
    tex = ctx.save_texture(kind, band_texture([(top, bot), (mix(hexrgb(tip), (255, 255, 255), 0.35), tip),
                                               (mix(hexrgb(top), hexrgb(tip), 0.25), top)]))
    els = [bar('t', 0, (8, 0, 8), 8.4, 1.3, v=(8, 16))]
    els += roots('t', 0, (8, 0, 8), 2.2, 2.6)
    # the crown: three prongs on a cross-bar, and a shorter fourth reaching back for depth
    els.append(mc.solid((3.9, 7.7, 7.45), (12.1, 8.8, 8.55), 't', {d: band_uv(0, 7, 9) for d in mc.FACES}))
    els.append(bar('t', 0, (4.45, 7.7, 8), 1.1, 1.1, ('z', 45), v=(7, 9)))
    els.append(bar('t', 0, (11.55, 7.7, 8), 1.1, 1.1, ('z', -45), v=(7, 9)))
    for foot, h, tilt in (((4.45, 8.8, 8), 4.0, None), ((8, 8.8, 8), 5.2, None), ((11.55, 8.8, 8), 4.0, None)):
        els.append(bar('t', 2, foot, h, 1.1, tilt, v=(2, 9)))
        p = tip_of(foot, h, tilt)
        els.append(bar('t', 1, p, 1.6, 1.25, tilt, v=(0, 4)))
    return mc.model({'t': tex}, els, display=disp(PLANT, gui(ry=-25, s=1.0)))



# ---------------------------------------------------------------------------------------------------- chorus litter

# Flakes of dropped husk heaped in a little pile: (x0, z0, x1, z1, y, tilt axis, angle).
FLAKES = [
    (2.0, 5.0, 7.5, 10.0, 0.0, 'z', 22.5), (8.5, 3.0, 14.0, 8.0, 0.0, 'x', -22.5), (7.5, 9.0, 13.5, 14.0, 0.0, 'z', -22.5),
    (3.0, 2.0, 8.0, 6.5, 0.3, 'x', 22.5), (4.0, 10.5, 9.0, 14.5, 0.2, 'x', -22.5),
    (5.0, 5.5, 10.0, 10.5, 1.6, 'z', -22.5), (8.0, 6.0, 12.5, 10.5, 2.2, 'x', 22.5), (4.5, 7.5, 9.0, 11.5, 2.6, 'x', -22.5),
    (6.5, 4.5, 10.5, 8.5, 3.8, 'z', 22.5), (6.0, 7.0, 10.0, 11.0, 4.8, 'x', 45), (7.0, 5.5, 10.0, 9.0, 6.0, 'z', -45),
    (2.5, 8.0, 6.0, 12.0, 1.6, 'z', 45), (10.5, 9.0, 14.0, 12.5, 1.4, 'z', -45),
]
TWIGS = [((3.0, 1.2, 11.0), 7.0, ('z', -45)), ((12.5, 2.5, 4.0), 5.5, ('x', 45))]


def chorus_litter(ctx, kind):
    sw = ctx.save_texture(kind + '_flakes', dense(ctx.image()))
    im = ctx.image()
    pal = sorted({im.getpixel((x, y))[:3] for x in range(16) for y in range(16) if im.getpixel((x, y))[3] >= 128},
                 key=sum)
    stick = ctx.save_texture(kind + '_twig', band_texture([(pal[2], pal[0]), (pal[-1], pal[len(pal) // 2])]))
    els = []
    for i, (x0, z0, x1, z1, y, ax, ang) in enumerate(FLAKES):
        u, v = (i * 5) % 10, (i * 3) % 10
        top = (u, v, u + min(6, x1 - x0), v + min(6, z1 - z0))
        edge = (u, v, u + 4, v + 0.6)
        c = ((x0 + x1) / 2, y + 0.3, (z0 + z1) / 2)
        els.append(mc.box((x0, y, z0), (x1, y + 0.6, z1),
                          {'up': mc.face('f', top), 'down': mc.face('f', top),
                           'north': mc.face('f', edge), 'south': mc.face('f', edge),
                           'east': mc.face('f', edge), 'west': mc.face('f', edge)},
                          rotation=(c, ax, ang)))
    for foot, h, tilt in TWIGS:
        els.append(bar('s', 0, foot, h, 0.7, tilt, v=(4, 12)))
        p = tip_of(foot, h, tilt)
        els.append(cube('s', 1, p, 1.1, v=(0, 3)))
    return mc.model({'f': sw, 's': stick}, els,
                    display=disp(mc.DISPLAY_OBJECT, gui(rx=35, ry=-35, s=1.0, tx=-0.5, ty=3)))



# ---------------------------------------------------------------------------------------------------- tendrils

def vine(tex, k, foot, segs, w, v=(0, 16)):
    """A twisting strand: chained bars; returns (elements, joint points)."""
    els, pts, p = [], [], foot
    n = len(segs)
    for i, (h, tilt) in enumerate(segs):
        vv = (v[0] + (v[1] - v[0]) * (n - 1 - i) / n, v[0] + (v[1] - v[0]) * (n - i) / n)
        els.append(bar(tex, k, p, h, w, tilt, v=vv))
        p = tip_of(p, h, tilt)
        pts.append(p)
        if i < n - 1:
            els.append(cube(tex, k, p, w * 1.05, v=(vv[0], vv[0] + 1)))
    return els, pts


def leaf(tex, k, at, length, tilt, v=(0, 8)):
    """A small flat leaf on a strand: thin plate leaning out from the joint."""
    return bar(tex, k, at, length, 2.0, tilt, v=v, d=0.6) if tilt[0] == 'z' else bar(tex, k, at, length, 0.6, tilt, v=v, d=2.0)


def pulse_pod(ctx):
    """A ribbed lantern of a pod: glowing ribs between dark seams, hanging from a violet stalk."""
    skin = Image.new('RGBA', (16, 16))
    for y in range(16):
        t = abs(y - 7.5) / 7.5
        for x in range(16):
            k = x % 4
            c = mix(hexrgb('9ff5ea') if k == 2 else hexrgb('3fe6d2') if k == 1 else hexrgb('23a69c'), hexrgb('17605c'), t ** 1.6 * 0.9)
            skin.putpixel((x, y), (hexrgb('0f3f48') if k == 0 else c) + (255,))
    p = ctx.save_texture('pulse_pod', skin)
    s = ctx.save_texture('pulse_pod_stalk', band_texture([('a04cc0', '6b2a7c'), ('17303f', '0c2032')]))
    els = bulb('p', 8, 8, 1.4, 12.2, 4.9, layers=6, top=0.5)
    els += [cube('s', 1, (8, 1.1, 8), 4.2, sy=1.0), cube('s', 1, (8, 12.4, 8), 4.4, sy=1.0)]
    els.append(bar('s', 0, (8, 12.8, 8), 2.0, 1.1))
    els.append(bar('s', 0, (8, 14.2, 8), 2.0, 1.5, ('z', -45), d=1.3))
    return mc.model({'p': p, 's': s}, els, display=disp(PLANT, gui(s=0.98)))


def void_tendril(ctx):
    tex = ctx.save_texture('void_tendril', band_texture([('0f3940', '06191c'), ('22818e', '0f3940'), ('12464d', '082023')]))
    els = []
    a, pa = vine('t', 0, (5.5, 0, 7.6), [(3.5, ('z', 22.5)), (3.5, ('z', -22.5)), (3.5, ('z', 22.5)), (3.5, ('z', -22.5))], 1.8)
    b, pb = vine('t', 2, (10.5, 0, 8.6), [(3.0, ('x', 22.5)), (3.5, ('z', -22.5)), (3.5, ('x', -22.5)), (3.5, ('z', 22.5)),
                                         (1.5, ('z', 0))], 1.8)
    els += a + b
    for p, tilt in ((pa[0], ('z', -45)), (pa[1], ('x', 45)), (pa[2], ('z', 45)), (pb[0], ('z', 45)),
                    (pb[1], ('x', -45)), (pb[2], ('z', -45)), (pb[3], ('x', 45))):
        els.append(leaf('t', 1, p, 3.4, tilt))
    return mc.model({'t': tex}, els, display=disp(PLANT, gui(ry=-30, s=1.0)))


def tendril_pods(ctx):
    tex = ctx.save_texture('tendril_pods', band_texture([('0f3940', '092225'), ('5ce0d0', '2fb8b0'),
                                                         ('2fb8b0', '1c7a78'), ('c8fff6', '5ce0d0')]))
    els, pts = vine('t', 0, (7.5, 0.5, 8), [(4, ('z', -22.5)), (4, ('z', 22.5)), (3.5, ('x', 22.5)), (3, ('z', 22.5))], 1.0)
    pods = [(pts[0], (2.0, 0, 0)), (pts[0], (-1.9, 0.4, 0.6)), (pts[1], (-2.2, 0.2, 0)), (pts[1], (1.2, 0.6, 1.8)),
            (pts[2], (2.0, 0.3, -0.4)), (pts[3], (0, 1.3, 0)), (tip_of((7.5, 0.5, 8), 2, ('z', -22.5)), (0.3, 0, -2.0))]
    for (x, y, z), (dx, dy, dz) in pods:
        c = (x + dx, y + dy, z + dz)
        els.append(cube('t', 2, c, 2.2, v=(2, 14)))
        els.append(cube('t', 1, (c[0], c[1] + 0.35, c[2]), 1.6, v=(0, 6), sy=2.0, sz=2.6))
        els.append(cube('t', 3, (c[0] - 0.2, c[1] + 0.75, c[2] + 0.2), 1.0, v=(0, 4), sy=0.8, sz=1.0))
    return mc.model({'t': tex}, els, display=disp(PLANT, gui(ry=-30, s=1.05)))



# ---------------------------------------------------------------------------------------------------- creature drops

def arc_pieces(tex, k, cx, cy, r, t, z0, z1, angles, v=(0, 16), legs=0.0):
    """An arch of radius r round (cx, cy) in the xy plane, t thick, from z0 to z1: one tangent box per angle
    (degrees from the top, positive to the left, 22.5 steps from -90 to 90). legs extends the ends straight down."""
    els = []
    L = 2 * r * math.tan(math.radians(11.25)) + 0.35
    uv = band_uv(k, v[0], v[1])
    uvs = {d: uv for d in mc.FACES}
    for th in angles:
        a = math.radians(th)
        x, y = cx - r * math.sin(a), cy + r * math.cos(a)
        if abs(th) <= 45:
            frm, to, rot = (x - L / 2, y - t / 2, z0), (x + L / 2, y + t / 2, z1), th
        else:
            frm, to, rot = (x - t / 2, y - L / 2, z0), (x + t / 2, y + L / 2, z1), th - 90 if th > 0 else th + 90
        if abs(th) == 90 and legs:
            frm = (frm[0], frm[1] - legs, frm[2])
        els.append(mc.solid(frm, to, tex, uvs, rotation=((x, y, (z0 + z1) / 2), 'z', rot) if rot else None))
    return els


ARC = (-90, -67.5, -45, -22.5, 0, 22.5, 45, 67.5, 90)


def husk_segment(ctx):
    tex = ctx.save_texture('husk_segment', band_texture([('aa8ab8', '806190'), ('9c7caa', '715281'),
                                                         ('755685', '3e3546'), ('5a5064', '3e3546')]))
    els = arc_pieces('h', 0, 8, 4.0, 5.6, 1.8, 4.0, 12.0, ARC, legs=2.2)
    # a raised rim at each edge of the segment and a ridge down the middle
    for z0, z1 in ((3.4, 4.8), (11.2, 12.6)):
        els += arc_pieces('h', 2, 8, 4.0, 5.9, 2.0, z0, z1, ARC[1:-1], v=(2, 14))
    els += arc_pieces('h', 1, 8, 4.0, 6.4, 1.0, 7.2, 8.8, (-45, -22.5, 0, 22.5, 45), v=(0, 10))
    els.append(cube('h', 3, (8, 10.9, 8), 1.6, v=(0, 8), sy=1.4))
    return mc.model({'h': tex}, els, display=disp(held(mc.DISPLAY_OBJECT, 0.5), gui(rx=25, ry=-35, s=0.85, ty=0.5)))


def shell_texture(light, mid, dark, crack, cracks):
    light, mid, dark, crack = (hexrgb(c) for c in (light, mid, dark, crack))
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            t = y / 15
            c = mix(light, mid, t * 1.5) if t < 0.66 else mix(mid, dark, (t - 0.66) * 3)
            if x in (0, 15) or y == 15:
                c = mix(c, dark, 0.5)
            j = jitter(x, y, 11) * 4
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    for pts in cracks:
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            for i in range(n + 1):
                px[round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)] = crack + (255,)
    return im


def cracked_shulker_shell(ctx):
    lid = ctx.save_texture('cracked_shulker_lid', shell_texture('a67ca6', '966796', '744f73', '28142d',
                                                                [((3, 0), (6, 5), (5, 9), (8, 13)), ((6, 5), (11, 7), (15, 6))]))
    wall = ctx.save_texture('cracked_shulker_wall', shell_texture('87568b', '744f73', '53355e', '28142d',
                                                                  [((9, 0), (8, 4), (10, 8)), ((2, 3), (4, 9), (3, 15))]))
    inner = ctx.save_texture('cracked_shulker_inner', band_texture([('53355e', '28142d')]))
    s, n, i = 'w', 'l', 'i'
    full = lambda w, h: (0, 16 - min(16, h), min(16, w), 16)
    els = []
    # the lid: a domed top plate with a raised centre
    els.append(mc.box((1.5, 10, 1.5), (14.5, 12, 14.5), {
        'up': mc.face(n, (1.5, 1.5, 14.5, 14.5)), 'down': mc.face(i, band_uv(0, 0, 16)),
        'north': mc.face(s, (0, 0, 13, 2)), 'south': mc.face(s, (0, 0, 13, 2)),
        'east': mc.face(s, (0, 0, 13, 2)), 'west': mc.face(s, (0, 0, 13, 2))}))
    els.append(mc.solid((4, 12, 4), (12, 13, 12), n, {'up': (4, 4, 12, 12), 'north': (4, 0, 12, 1), 'south': (4, 0, 12, 1),
                                                     'east': (4, 0, 12, 1), 'west': (4, 0, 12, 1)}, skip=('down',)))
    # four walls, open below; the front-left one broken off short
    walls = [((1.5, 0.8, 1.5), (14.5, 10, 2.8)), ((1.5, 0.8, 13.2), (8.5, 10, 14.5)), ((8.5, 5.0, 13.2), (14.5, 10, 14.5)),
             ((1.5, 0.8, 2.8), (2.8, 10, 13.2)), ((13.2, 0.8, 2.8), (14.5, 10, 13.2))]
    for frm, to in walls:
        w, h, d = to[0] - frm[0], to[1] - frm[1], to[2] - frm[2]
        els.append(mc.box(frm, to, {
            'north': mc.face(s, full(w, h)), 'south': mc.face(s, full(w, h)),
            'east': mc.face(s, full(d, h)), 'west': mc.face(s, full(d, h)),
            'down': mc.face(i, band_uv(0, 12, 16)), 'up': mc.face(s, (0, 0, min(16, w), 1))}))
    # the broken-off piece, leaning against the gap
    els.append(mc.box((9.5, 0.0, 14.8), (14.5, 1.3, 17.6), {
        'up': mc.face(s, (2, 6, 7, 9)), 'down': mc.face(i, band_uv(0, 12, 16)),
        'north': mc.face(s, (0, 9, 5, 10.3)), 'south': mc.face(s, (0, 9, 5, 10.3)),
        'east': mc.face(s, (0, 9, 3, 10.3)), 'west': mc.face(s, (0, 9, 3, 10.3))}, rotation=((12, 0.6, 16.2), 'y', 22.5)))
    return mc.model({'w': wall, 'l': lid, 'i': inner}, els,
                    display=disp(held(mc.DISPLAY_OBJECT, 0.45), gui(rx=25, ry=-35, s=0.72, ty=0.5)))


def bent_extrusion(tex, grid, levels=3, step=0.6, thickness=1.0, bend=22.5, cut=(5, 11)):
    """The sprite extruded with rounded (puffed) pixels and bent like a curved plate: the strips left of cut[0] and
    right of cut[1] fold back about those columns."""
    els = []
    for lo, hi, hinge, ang in ((0, cut[0], cut[0], -bend), (cut[0], cut[1], None, 0), (cut[1], 16, cut[1], bend)):
        part = voxel.extrude(tex, grid, profile='puff', thickness=thickness, step=step, levels=levels, z=8,
                             region=region(lambda x, y, lo=lo, hi=hi: lo <= x < hi))
        if ang:
            rotate_all(part, (hinge, 8, 8), 'y', ang)
        els += part
    return els


def scale_texture(fill, border, high):
    """A shield-shaped scale: rounded top, pointed bottom, dark rim, a light ridge down the middle."""
    border, high = hexrgb(border), hexrgb(high)
    src = fill.load()
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()

    def inside(x, y):
        cx = 7.5
        if y < 1 or y > 15:
            return False
        if y <= 6:
            return math.hypot((x - cx) / 6.6, (y - 6.5) / 5.6) <= 1.0
        return abs(x - cx) <= 6.6 * (1 - (y - 6.5) / 9.2) ** 0.8

    for y in range(16):
        for x in range(16):
            if not inside(x, y):
                continue
            edge = not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            c = src[x, y][:3]
            if edge:
                c = border
            elif abs(x - 7.5) < 1:
                c = mix(c, high, 0.6 - y / 40)
            elif x < 7 and y < 7:
                c = mix(c, high, 0.15)
            px[x, y] = c + (255,)
    return im


def ringed_fill(top, bottom, ring):
    top, bottom, ring = hexrgb(top), hexrgb(bottom), hexrgb(ring)
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = mix(top, bottom, y / 15)
            r = math.hypot((x - 7.5) / 1.3, y - 15)  # growth lines round the scale's root at the bottom tip
            if int(r) % 4 == 0:
                c = mix(c, ring, 0.45)
            j = jitter(x, y, 13) * 3
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def dragon_scale(ctx):
    sc = ctx.save_texture('dragon_scale', scale_texture(ringed_fill('dcd9c0', 'a99b87', '826d72'), '6f516c', 'ffffff'))
    grid = voxel.alpha_grid(ctx.tex_path(sc))
    els = bent_extrusion('s', grid, levels=3, step=0.6, thickness=1.2)
    return mc.model({'s': sc}, els, display=disp(mc.DISPLAY_ITEM, gui(rx=22, ry=-32, s=0.95)))


def wyrm_scale(ctx):
    els = bent_extrusion('s', ctx.sprite(), levels=3, step=0.55, thickness=1.0, cut=(5, 11))
    return mc.model({'s': ctx.layer0}, els, display=disp(mc.DISPLAY_ITEM, gui(rx=22, ry=-32, s=1.05)))


KNUCKLE = (2.5, 2.0, 8.0)
BONES = [(13.2, ('z', -22.5)), (14.2, ('z', -45)), (None, 22.5)]  # last: a near-flat bone, 22.5 above horizontal


def wing_texture(fill, edge):
    """The membrane between the wing's fingers, with a scalloped trailing edge."""
    src = [hexrgb(c) for c in fill]
    edge = hexrgb(edge)
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    kx, ky = KNUCKLE[0], 16 - KNUCKLE[1]
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - kx, ky - (y + 0.5)
            if dx < -0.5 or dy < -0.5:
                continue
            ang = math.degrees(math.atan2(dx, max(dy, 1e-6)))  # 0 = straight up, 90 = right
            if not 18 <= ang <= 69:
                continue
            r = math.hypot(dx, dy)
            reach = 14.2 - 2.0 * abs(math.sin(math.radians((ang - 22.5) * 8)))  # scallops between fingers
            if r > reach:
                continue
            # lighter in the middle of each panel, darker along the fingers and the trailing edge
            mid = abs(math.sin(math.radians((ang - 22.5) * 8)))
            c = mix(src[0], src[1], 0.3 + 0.7 * mid)
            if r > reach - 1.2:
                c = mix(c, edge, 0.55)
            j = jitter(x, y, 9) * 4
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def wing_membrane(ctx):
    mem = ctx.save_texture('wing_membrane', wing_texture(('c3b9a1', 'f2efdc'), '6f516c'))
    bone = ctx.save_texture('wing_bone', band_texture([('a99b87', '6f516c'), ('c3b9a1', '826d72')]))
    els = voxel.extrude('m', voxel.alpha_grid(ctx.tex_path(mem)), profile='flat', thickness=0.6, z=8)
    for h, tilt in BONES:
        if h is None:  # near-horizontal finger: a bar along x turned up 22.5
            x, y, z = KNUCKLE
            els.append(mc.solid((x, y - 0.55, z - 0.55), (x + 13.2, y + 0.55, z + 0.55), 'b',
                                {d: band_uv(0, 4, 12) for d in mc.FACES}, rotation=(KNUCKLE, 'z', tilt)))
            continue
        els.append(bar('b', 0, KNUCKLE, h, 1.1, tilt, v=(2, 14)))
        els.append(cube('b', 1, tip_of(KNUCKLE, h, tilt), 1.3, v=(0, 3)))
    els.append(cube('b', 1, KNUCKLE, 2.2, v=(4, 10)))
    els.append(bar('b', 0, (KNUCKLE[0], KNUCKLE[1], 8), 3.2, 1.6, ('z', 45), v=(8, 16)))  # the arm it hung from
    return mc.model({'m': mem, 'b': bone}, els, display=disp(mc.DISPLAY_ITEM, gui(rx=22, ry=-32, s=1.0)))


def stone_texture(light, mid, dark, groove):
    light, mid, dark, groove = (hexrgb(c) for c in (light, mid, dark, groove))
    im = Image.new('RGBA', (16, 16))
    px = im.load()
    for y in range(16):
        for x in range(16):
            c = mid
            if x == 0 or y == 0:
                c = light
            elif x == 15 or y == 15:
                c = dark
            elif x in (5, 11) and 2 < y < 13 or y == 9 and 2 < x < 13:
                c = groove
            j = jitter(x, y, 5) * 5
            px[x, y] = tuple(max(0, min(255, int(v + j))) for v in c) + (255,)
    return im


def architectural_fragment(ctx):
    """A corner broken off one of the First's carved blocks: a ring cut in its top, a chevron in each side, still lit."""
    stone, pale, dark, cut, glow = (hexrgb(c) for c in ('7d8f90', 'a3b2b0', '4a5a5e', '2bb0a8', '9ff5ea'))
    side, top = Image.new('RGBA', (16, 16)), Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            j = jitter(x // 2, y // 2, 21) + 0.4 * jitter(x, y, 22)
            base = mix(stone, pale, 0.45) if j > 0.6 else mix(stone, dark, 0.35) if j < -0.6 else stone
            c = pale if x == 2 or y == 2 else dark if x == 13 or y == 13 else base
            if 4 <= y <= 11 and abs(x - 7.5) < 5 and 0 <= y - 4 - abs(x - 7.5) * 0.7 < 2.2:
                c = glow if abs(x - 7.5) < 1 else cut
            side.putpixel((x, y), c + (255,))
            c = mix(base, pale, 0.55) if 2 < x < 13 and 2 < y < 13 else pale
            ring = max(abs(x - 7.5), abs(y - 7.5))
            if ring == 2.5 or ring == 1.5 and abs(abs(x - 7.5) - abs(y - 7.5)) == 0:
                c = cut
            elif ring == 0.5:
                c = glow
            top.putpixel((x, y), c + (255,))
    t = ctx.save_texture('architectural_fragment_side', side), ctx.save_texture('architectural_fragment_top', top)
    raw = Image.new('RGBA', (16, 16))  # the broken faces: rough and dark
    for y in range(16):
        for x in range(16):
            raw.putpixel((x, y), mix(dark, stone, max(0, 0.35 + 0.4 * jitter(x // 2, y, 23))) + (255,))
    r = ctx.save_texture('architectural_fragment_broken', raw)

    def blk(frm, to, whole):
        """whole: the faces that are still the carved block's own; the rest are breaks."""
        (x0, y0, z0), (x1, y1, z1) = frm, to
        uv = {'south': (x0, 16 - y1, x1, 16 - y0), 'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'west': (z0, 16 - y1, z1, 16 - y0),
              'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0), 'up': (x0, z0, x1, z1), 'down': (x0, z0, x1, z1)}
        return mc.box(frm, to, {f: mc.face('r' if f not in whole else 't' if f in ('up', 'down') else 's', uv[f]) for f in mc.FACES})
    els = [  # the south-east upper corner is gone in steps, and the foot on the far side
        blk((2, 5, 2), (14, 9, 14), ('south', 'west', 'east', 'north')),
        blk((2, 9, 2), (14, 12, 10), ('west', 'north', 'east')), blk((2, 9, 10), (10.5, 12, 14), ('west', 'south')),
        blk((2, 12, 2), (12.5, 14, 11), ('west', 'north', 'up')), blk((2, 12, 11), (11, 14, 14), ('west', 'south', 'up')),
        blk((3.2, 2, 4), (12.6, 5, 14), ('south',)), blk((4.6, 0.6, 6), (9.8, 2, 12.4), ()),
    ]
    els.append(mc.solid((13.4, 1.0, 11.6), (15.2, 2.8, 13.4), 'r', rotation=((14.3, 1.9, 12.5), 'y', 22.5)))
    return mc.model({'s': t[0], 't': t[1], 'r': r}, els, display=disp(held(mc.DISPLAY_OBJECT, 0.5), gui(rx=28, ry=-35, s=0.78)))


# ------------------------------------------------------------------------------ the Bone Shoals and the Moult

BONE = ('e9e6d4', 'dcd8c2', 'b3ae90')


def bone_texture():
    """Smooth bone, its grain running up it."""
    return band_texture([(BONE[0], BONE[1]), (BONE[1], 'cbc7ab'), ('cbc7ab', BONE[2]), (BONE[0], 'cbc7ab')], noise=4, seed=3)


def bone_plume(ctx):
    """The worm out of its bone: a ringed tube with a lip, and its crown of feathers fanned wide."""
    bone = ctx.save_texture('bone_plume_tube', bone_texture())
    crown = ctx.save_texture('bone_plume_crown', band_texture([('a6f3ea', '279a9a'), ('e6fffb', '56d3cb'), ('17606c', '0f3a48')]))
    side = lambda a, y0, y1: band_uv(1 if a % 90 else 0, 16 - min(16, 2 * y1), 16 - 2 * y0)
    els = []
    for y0, y1, r in ((0, 1.4, 3.4), (1.4, 2.6, 2.3), (2.6, 3.5, 2.6), (3.5, 4.7, 2.2), (4.7, 5.6, 2.5), (5.6, 6.4, 2.9)):
        els += containers.lathe('b', 8, 8, r, y0, y1, side=lambda a, p, q: side(a, p, q), top=band_uv(0, 0, 4), bottom=band_uv(2, 8, 16))
    els += containers.lathe('c', 8, 8, 2.2, 6.4, 6.5, side=None, top=band_uv(2, 4, 16))
    # feathers: a ring that leans far out, a steeper one inside it, each a stalk that opens into a paler vane
    for axis, sign in (('z', 1), ('z', -1), ('x', 1), ('x', -1)):
        turn = lambda a: (axis, a * sign)
        for angle, h, out in ((45, 4.0, 0.9), (22.5, 5.0, 0.5)):
            t = turn(angle)
            off = (-sign * out, 0) if axis == 'z' else (0, sign * out)
            foot = (8 + off[0], 6.3, 8 + off[1])
            els.append(bar('c', 0, foot, h, 0.8, t, v=(6, 16)))
            p = tip_of(foot, h * 0.45, t)
            vane = dict(w=0.4, d=3.4) if axis == 'z' else dict(w=3.4, d=0.4)
            els.append(bar('c', 0, p, h * 0.62, tilt=t, v=(2, 11), **vane))
            tip = tip_of(foot, h, t)
            up = turn(angle - 22.5) if angle > 22.5 else None
            els.append(bar('c', 1, tip, 1.7, 0.9, up, v=(0, 9)))
            els.append(bar('c', 1, tip_of(foot, h * 0.8, t), 1.2, 1.9, t, v=(2, 12), d=0.6) if axis == 'x' else
                       bar('c', 1, tip_of(foot, h * 0.8, t), 1.2, 0.6, t, v=(2, 12), d=1.9))
    els.append(bar('c', 0, (8, 6.4, 8), 6.6, 1.1, v=(3, 16)))
    els.append(bar('c', 1, (8, 13.0, 8), 1.8, 1.3, v=(0, 8)))
    return mc.model({'b': bone, 'c': crown}, els, display=disp(held(PLANT, 0.48), gui(ry=-30, s=0.98)))


def dragon_marrow(ctx):
    """Marrow heaped in the shard of bone it was scooped out with."""
    bone = ctx.save_texture('dragon_marrow_bone', bone_texture())
    gold = ctx.save_texture('dragon_marrow', band_texture([('fbe9a4', 'c2a551'), ('fffbe0', 'efd98a'), ('c2a551', '8f7a3e')], noise=6, seed=5))
    els = []
    shell = lambda a, y0, y1: band_uv(int(a / 45) % 2, 16 - 2 * y1, 16 - 2 * y0)
    for y0, y1, r in ((0.6, 1.8, 3.2), (1.8, 3.4, 4.9), (3.4, 5.4, 5.9), (5.4, 6.6, 6.3)):
        els += containers.lathe('b', 8, 8, r, y0, y1, side=shell, top=band_uv(0, 0, 3), bottom=band_uv(2, 8, 16))
    # the shard's rim is broken: three splinters stand above it
    for x, z, h, tilt in ((2.9, 6.6, 2.4, None), (12.9, 9.2, 1.7, None), (9.6, 13.0, 1.3, None)):
        els.append(bar('b', 0, (x, 6.2, z), h, 1.5, tilt, v=(0, 8)))
    heap = lambda a, y0, y1: band_uv(int(a / 45) % 2, max(0, 14 - 2.2 * (y1 - 6)), 16 - 2.2 * (y0 - 6.0))
    for y0, y1, r in ((6.0, 7.3, 5.3), (7.3, 8.5, 4.8), (8.5, 9.5, 4.0), (9.5, 10.3, 3.0), (10.3, 10.9, 1.8)):
        els += containers.lathe('g', 8, 8, r, y0, y1, side=heap, top=band_uv(1, 0, 8))
    els += [cube('g', 1, (6.9, 10.6, 9.0), 1.9, v=(0, 6)), cube('g', 1, (10.9, 8.6, 10.6), 1.7, v=(0, 6))]
    return mc.model({'b': bone, 'g': gold}, els, display=disp(held(mc.DISPLAY_OBJECT, 0.45), gui(s=0.98)))


PEARL = ('9fb0bb', 'bccbd0', 'd5e0e0', 'e9f0ea', 'fbfdf4')


def slough_texture():
    """Shed skin with the print of the scales that lay under it, as the block's texture has it, but solid."""
    scale = ['e..e', 'e..e', '.ee.', '....']
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            sx = (x + (2 if (y // 4) % 2 else 0)) % 4
            c = PEARL[3] if scale[y % 4][sx] == 'e' else PEARL[1] if y % 4 == 3 or scale[y % 4 - 1][sx] == 'e' and y % 4 else PEARL[2]
            im.putpixel((x, y), hexrgb(c) + (255,))
    return im


def sheet_box(frm, to, tex='s', at=(0, 0), rotation=None, skip=()):
    """A box of slough: every face takes its own size of the scale print, starting at texel at."""
    size = {'x': to[0] - frm[0], 'y': to[1] - frm[1], 'z': to[2] - frm[2]}
    uvs = {}
    for d in mc.FACES:
        w, h = (size['x'], size['y']) if d in ('north', 'south') else (size['z'], size['y']) if d in ('east', 'west') else (size['x'], size['z'])
        u, v = min(at[0], 16 - w), min(at[1], 16 - h)
        uvs[d] = (u, v, u + w, v + h)
    return mc.solid(frm, to, tex, uvs, rotation=rotation, skip=skip)


def second_skin(ctx):
    """An empty skin holding the shape of whoever wore it: a hood with dark holes for eyes, slack arms, legs in rags."""
    skin = ctx.save_texture('second_skin', slough_texture())
    dark = ctx.save_texture('second_skin_holes', band_texture([('26303e', '1a222e'), ('4b5a6c', '3a4656')], noise=2))
    hole = lambda frm, to, k=0: mc.solid(frm, to, 'd', {d: band_uv(k, 0, 8) for d in mc.FACES})
    els = [sheet_box((5, 9.6, 5.6), (11, 15.2, 10.6)), sheet_box((5.6, 15.2, 6.2), (10.4, 15.8, 10.0), at=(3, 2)),  # the head
           hole((5.8, 12.0, 10.4), (7.4, 13.8, 10.7)), hole((8.6, 12.0, 10.4), (10.2, 13.8, 10.7)), hole((7.0, 10.2, 10.4), (9.0, 11.2, 10.7), 1),
           sheet_box((6.6, 8.6, 6.8), (9.4, 9.6, 9.4), at=(1, 5)),                                        # the slack neck
           sheet_box((4.4, 4.4, 6.4), (11.6, 8.8, 9.8), at=(2, 1)),                                       # the body
           hole((7.7, 4.8, 9.7), (8.3, 8.6, 9.95), 1)]                                                   # where it split
    # arms, hung out from the shoulders and torn at the hand
    for sign in (1, -1):
        x = 8 + 3.4 * sign
        turn = ((x, 8.6, 8), 'z', 22.5 * sign)
        lo, hi = (x, x + 2.2) if sign > 0 else (x - 2.2, x)
        els.append(sheet_box((lo, 3.6, 6.9), (hi, 8.5, 9.2), at=(4, 3), rotation=turn))
        els.append(sheet_box((lo + 0.1, 2.4, 7.1), (lo + 1.0, 3.6, 8.9), at=(1, 9), rotation=turn))
        els.append(sheet_box((lo + 1.3, 1.6, 7.2), (lo + 2.1, 3.6, 8.8), at=(5, 9), rotation=turn))
    # and the legs: strips of different lengths
    for x, w, y, z in ((4.6, 1.8, 1.6, 7.0), (6.6, 1.3, 2.8, 7.3), (8.2, 1.6, 0.6, 6.9), (10.0, 1.4, 2.2, 7.2)):
        els.append(sheet_box((x, y, z), (x + w, 4.4, z + 2.0), at=(int(x), 8)))
        els.append(sheet_box((x + 0.3, y - 0.8, z + 0.3), (x + w - 0.4, y, z + 1.4), at=(int(x), 12)))
    return mc.model({'s': skin, 'd': dark}, els, display=disp(held(mc.DISPLAY_ITEM, 0.5), gui(rx=15, ry=-28, s=0.95)))


def slough_tatters(ctx):
    """Three rags hanging from a fold of skin, each kinked its own way and torn to a point."""
    skin = ctx.save_texture('slough_tatters', slough_texture())
    els = [sheet_box((1.4, 14.2, 6.6), (14.6, 15.8, 9.4), at=(0, 1))]
    rags = [(3.4, 8.2, 3.2, [(4.2, 0), (3.4, 22.5), (2.2, 0)]), (8.2, 7.6, 3.8, [(4.8, 0), (4.4, -22.5), (3.2, 0)]),
            (12.6, 8.4, 2.8, [(3.4, 0), (2.8, 22.5)])]
    for n, (x, z, w, segs) in enumerate(rags):
        y = 14.4
        for i, (h, a) in enumerate(segs):
            wide = w * (1 - 0.2 * i)
            els.append(sheet_box((x - wide / 2, y - h, z - 0.45 + 0.03 * i), (x + wide / 2, y, z + 0.45 + 0.03 * i), at=(3 * n, 3 * i),
                                 rotation=((x, y, z), 'z', a) if a else None))
            x, y = x + h * math.sin(math.radians(a)), y - h * math.cos(math.radians(a)) + 0.35
        els.append(sheet_box((x - w * 0.25, y - 1.4, z - 0.3), (x + w * 0.12, y, z + 0.3), at=(2 * n, 12)))
        els.append(sheet_box((x + w * 0.16, y - 0.7, z - 0.25), (x + w * 0.28, y, z + 0.25), at=(2 * n, 12)))
    return mc.model({'s': skin}, els, display=disp(held(mc.DISPLAY_ITEM, 0.5), gui(rx=15, ry=-28, s=0.95)))


MODELS = {
    'bone_plume': bone_plume,
    'dragon_marrow': dragon_marrow,
    'second_skin': second_skin,
    'slough_tatters': slough_tatters,
    'domain_coral': lambda c: coral(c, 'domain_coral'),
    'bleached_domain_coral': lambda c: coral(c, 'bleached_domain_coral'),
    'domain_coral_fan': lambda c: coral_fan(c, 'domain_coral_fan'),
    'bleached_domain_coral_fan': lambda c: coral_fan(c, 'bleached_domain_coral_fan'),
    'drift_crystal': drift_crystal,
    'upfall_cluster': upfall_cluster,
    'upfall_shard': upfall_shard,
    'gravity_crystal': gravity_crystal,
    'pulse_pod': pulse_pod,
    'breathbloom': breathbloom,
    'void_tendril': void_tendril,
    'tendril_pods': tendril_pods,
    'husk_segment': husk_segment,
    'cracked_shulker_shell': cracked_shulker_shell,
    'dragon_scale': dragon_scale,
    'wyrm_scale': wyrm_scale,
    'wing_membrane': wing_membrane,
    'architectural_fragment': architectural_fragment,
}
for _k in ('chorus_litter', 'stable_chorus_litter', 'unstable_chorus_litter'):
    MODELS[_k] = (lambda k: lambda c: chorus_litter(c, k))(_k)
for _k in SPROUT:
    MODELS[_k] = (lambda k: lambda c: grove_sprout(c, k))(_k)
for _k in SHELF:
    MODELS[_k] = (lambda k: lambda c: shelf_crystal(c, k))(_k)
