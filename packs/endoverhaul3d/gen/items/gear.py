"""Gear, tools and gadgets: spyglass, compass (every needle frame), elytra, saddle, rods, keys, tethers, trinkets.

Most shapes are built from boxes; their colours are sampled from the item's own sprite (a face whose uv is one
sprite pixel is that pixel's flat colour), so the pack keeps the mod's palette. Flat parts that really are flat
(elytra membranes, the compass face and needle, the door panel, the template's emblem) are the sprite's own pixels
extruded."""
import math
from collections import Counter
from PIL import Image

import mc
import voxel

# Shown like a block in the inventory (vanilla block/block display).
DISPLAY_BLOCK = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.25, 0.25, 0.25]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.6, 0.6, 0.6]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.5, 0.5, 0.5]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
}


def disp(base, **slots):
    d = dict(base)
    d.update(slots)
    return d


# ---------------------------------------------------------------- helpers

def px(x, y):
    """uv of one sprite pixel: a face mapped to it is that pixel's flat colour."""
    return (x + 0.3, y + 0.3, x + 0.7, y + 0.7)


def sbox(tex, sx0, sy0, sx1, sy1, z0, z1, skip=(), rotation=None):
    """A box over the sprite rectangle (sprite coords, y down) from z0 to z1: front and back show that rectangle,
    the sides its edge pixels (like an extruded pixel block, but any size and thickness)."""
    f = {
        'south': mc.face(tex, (sx0, sy0, sx1, sy1)),
        'north': mc.face(tex, (sx1, sy0, sx0, sy1)),
        'up': mc.face(tex, (sx0, sy0, sx1, min(sy1, sy0 + 1))),
        'down': mc.face(tex, (sx0, max(sy0, sy1 - 1), sx1, sy1)),
        'east': mc.face(tex, (max(sx0, sx1 - 1), sy0, sx1, sy1)),
        'west': mc.face(tex, (sx0, sy0, min(sx1, sx0 + 1), sy1)),
    }
    for d in skip:
        f.pop(d, None)
    return mc.box((sx0, 16 - sy1, z0), (sx1, 16 - sy0, z1), f, rotation)


def cbox(frm, to, tex, uv, skip=(), rotation=None, uvs=None):
    """A box with one uv on every face (a sprite pixel for a flat colour, or a texture region)."""
    faces = {}
    for d in mc.FACES:
        if d not in skip:
            faces[d] = mc.face(tex, (uvs or {}).get(d, uv))
    return mc.box(frm, to, faces, rotation)


def snap_angle(dx, dy):
    a = math.degrees(math.atan2(dy, dx))
    # along x with a z rotation in -45..45, or along y with a rotation in -45..45
    for base in (0, 180, -180):
        r = a - base
        if -45.01 <= r <= 45.01:
            return 'x', min(mc.ROT_ANGLES, key=lambda v: abs(v - r))
    r = a - 90 if a > 0 else a + 90
    return 'y', min(mc.ROT_ANGLES, key=lambda v: abs(v - r))


def bar(p, q, t, tex, uv, z=8.0, depth=None, extra=0.0, round_=True, uvs=None):
    """A rope/rod segment in the xy plane from p to q (model coords), cross-section t x depth, centred on z. Built
    along x or y and rotated about z (snapped to 22.5 degree steps). round_ adds a second, crossing box so the
    section reads as round. extra lengthens both ends (to close joints)."""
    depth = depth or t
    (x0, y0), (x1, y1) = p, q
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    L = math.hypot(x1 - x0, y1 - y0) / 2 + extra
    axis, ang = snap_angle(x1 - x0, y1 - y0)
    rot = ((cx, cy, z), 'z', ang) if ang else None
    out = []
    shapes = [(t / 2, depth / 2)] if not round_ else [(t * 0.5, depth * 0.34), (t * 0.34, depth * 0.5)]
    for hw, hd in shapes:
        if axis == 'x':
            frm, to = (cx - L, cy - hw, z - hd), (cx + L, cy + hw, z + hd)
        else:
            frm, to = (cx - hw, cy - L, z - hd), (cx + hw, cy + L, z + hd)
        out.append(cbox(frm, to, tex, uv, rotation=rot, uvs=uvs))
    return out


def polyline(pts, t, tex, uv, z=8.0, depth=None, round_=True, uvs=None, closed=False):
    els = []
    seq = list(pts) + ([pts[0]] if closed else [])
    for a, b in zip(seq, seq[1:]):
        els += bar(a, b, t, tex, uv, z=z, depth=depth, extra=t * 0.3, round_=round_, uvs=uvs)
    return els


def octagon(cx, cy, r):
    """Corners of an octagon with flat top and sides, apothem r."""
    s = r * math.tan(math.radians(22.5))
    return [(cx - s, cy + r), (cx + s, cy + r), (cx + r, cy + s), (cx + r, cy - s),
            (cx + s, cy - r), (cx - s, cy - r), (cx - r, cy - s), (cx - r, cy + s)]


def column(cx, cz, sections, tex, uvfn, rotation=None):
    """A round column along y: sections = [(y0, y1, r, uv-or-{dir: uv})]. Two crossing boxes per section."""
    els = []
    for y0, y1, r, uv in sections:
        a, b = r * math.cos(math.radians(22.5)), r * math.sin(math.radians(22.5))
        for hx, hz in ((a, b), (b, a)):
            u = dict(uv) if isinstance(uv, dict) else {d: uv for d in mc.FACES}
            for d in ('up', 'down'):  # planar caps: the crossing boxes agree where they overlap (no z-fight)
                if d in u:
                    u0, v0, u1, v1 = u[d]
                    uc, vc, hu, hv = (u0 + u1) / 2, (v0 + v1) / 2, (u1 - u0) / 2 * hx / r, (v1 - v0) / 2 * hz / r
                    u[d] = (uc - hu, vc - hv, uc + hu, vc + hv)
            faces = {d: mc.face(tex, u[d]) for d in mc.FACES if d in u}
            els.append(mc.box((cx - hx, y0, cz - hz), (cx + hx, y1, cz + hz), faces, rotation))
    return els


def rope_texture(cols):
    """Twisted rope: diagonal stripes of (highlight, main, main, shadow)."""
    im = Image.new('RGBA', (16, 16))
    p = im.load()
    for y in range(16):
        for x in range(16):
            p[x, y] = cols[(x + y) % 4] + (255,)
    return im


def rgb(im, x, y):
    return im.getpixel((x, y))[:3]


# ---------------------------------------------------------------- amethyst spyglass

def amethyst_spyglass(ctx):
    rot = ((8, 8, 8), 'z', -45)
    dark, eye, body, body2, band, rim, lens, lens2, glint = (
        px(1, 13), px(2, 12), px(9, 7), px(6, 10), px(7, 5), px(13, 4), px(12, 4), px(11, 3), px(12, 3))
    secs = [
        (-1.4, 0.0, 1.25, dark),
        (0.0, 3.2, 1.45, eye),
        (3.2, 4.2, 1.9, band),
        (4.2, 10.6, 1.75, {'north': body, 'south': body2, 'east': body, 'west': body2, 'up': body, 'down': body}),
        (10.6, 11.6, 2.15, band),
        (11.6, 15.2, 2.45, rim),
        (15.2, 16.0, 2.6, band),
    ]
    els = column(8, 8, secs, 'tex', None, rotation=rot)
    # the amethyst lens: a crystal set in the wide end
    els += column(8, 8, [(16.0, 16.9, 1.8, lens), (16.9, 17.5, 1.0, lens2)], 'tex', None, rotation=rot)
    els.append(cbox((7.0, 16.2, 9.2), (8.2, 17.2, 10.6), 'tex', glint, rotation=rot))
    return mc.model({'tex': ctx.layer0}, els, display=disp(mc.DISPLAY_TOOL, gui={
        'rotation': [22, -32, 0], 'translation': [0, 0, 0], 'scale': [0.86, 0.86, 0.86]}))


# ---------------------------------------------------------------- draconic compass (base + 31 needle frames)

_COMPASS = {}


def compass_face(ctx):
    """The face without a needle: each pixel's most common colour over all 32 frames."""
    if 'face' not in _COMPASS:
        frames = [ctx.image(f'endoverhaul:item/draconic_compass_{i:02d}') for i in range(32)]
        face = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                face.putpixel((x, y), Counter(f.getpixel((x, y)) for f in frames).most_common(1)[0][0])
        _COMPASS['face'] = face
    return _COMPASS['face']


def compass(frame):
    def build(ctx):
        sprite_ref = f'endoverhaul:item/draconic_compass_{frame:02d}'
        face_im = compass_face(ctx)
        face = ctx.save_texture('draconic_compass_face', face_im)
        grid = voxel.alpha_grid(ctx.tex_path(sprite_ref))
        lv = voxel.depth_levels(grid, 3)
        rim = [[grid[y][x] and lv[y][x] <= 2 for x in range(16)] for y in range(16)]
        inner = [[grid[y][x] and lv[y][x] >= 3 for x in range(16)] for y in range(16)]
        im = ctx.image(sprite_ref)
        needle = [[inner[y][x] and im.getpixel((x, y)) != face_im.getpixel((x, y)) for x in range(16)]
                  for y in range(16)]
        els = []
        # the case: a raised rim around a sunken dial
        els += voxel.extrude('face', grid, profile='flat', thickness=3.2, z=8.0, region=rim)
        els += voxel.extrude('face', grid, profile='flat', thickness=2.2, z=7.7, region=inner, sides=False)
        # the needle, standing proud of the dial
        els += voxel.extrude('needle', needle, profile='flat', thickness=0.7, z=9.1)
        # pivot
        els.append(cbox((7.55, 7.55, 8.7), (8.45, 8.45, 9.75), 'face', px(7, 7)))
        return mc.model({'face': face, 'needle': sprite_ref, 'particle': sprite_ref}, els, display=mc.DISPLAY_ITEM)
    return build


# ---------------------------------------------------------------- elytra

def elytra(ctx):
    grid = ctx.sprite()
    els = []
    for side, (xa, xb), ang, hinge in (('l', (0, 8), -22.5, 7.0), ('r', (8, 16), 22.5, 9.0)):
        region = [[xa <= x < xb for x in range(16)] for _ in range(16)]
        wing = voxel.extrude('layer0', grid, profile='puff', thickness=0.9, step=0.45, levels=2, region=region)
        for e in wing:
            e['rotation'] = {'origin': [hinge, 8, 8], 'axis': 'y', 'angle': ang}
        els += wing
        # the leading-edge bone along the top of each wing
        if side == 'l':
            b = sbox('layer0', 1.6, 2, 7, 3.2, 7.05, 8.95, rotation=((hinge, 8, 8), 'y', ang))
        else:
            b = sbox('layer0', 9, 2, 14.4, 3.2, 7.05, 8.95, rotation=((hinge, 8, 8), 'y', ang))
        for d in ('south', 'north', 'up', 'down', 'east', 'west'):
            b['faces'][d] = mc.face('layer0', px(4, 2))
        els.append(b)
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_ITEM)


# ---------------------------------------------------------------- chorus saddle

def chorus_saddle(ctx):
    T = 'layer0'
    pad, pad_hi, rim, light, strap, stirrup, stud = px(4, 5), px(3, 7), px(2, 5), px(6, 3), px(4, 9), px(4, 13), px(4, 4)
    els = [
        # seat pad, dipped in the middle
        cbox((3, 6.5, 4), (13, 8.5, 12), T, pad),
        cbox((3.5, 8.5, 4.5), (6.5, 9.2, 11.5), T, pad_hi),
        # cantle (raised back) and pommel (front)
        cbox((10.5, 8.5, 4.3), (13.2, 10.2, 11.7), T, rim),
        cbox((11.2, 10.2, 4.8), (13.4, 11.3, 11.2), T, light),
        cbox((2.6, 8.5, 6.0), (4.6, 10.4, 10.0), T, rim),
        cbox((2.8, 10.4, 6.6), (4.4, 11.0, 9.4), T, light),
        # side flaps
        cbox((4.5, 3.2, 3.0), (11.5, 7.0, 4.0), T, pad, uvs={'south': pad, 'north': pad}),
        cbox((4.5, 3.2, 12.0), (11.5, 7.0, 13.0), T, pad),
        cbox((4.3, 3.0, 2.9), (11.7, 3.6, 4.1), T, rim),
        cbox((4.3, 3.0, 11.9), (11.7, 3.6, 13.1), T, rim),
    ]
    # studs along the flaps and seat edge
    for x in (5.5, 7.5, 9.5):
        els.append(cbox((x, 5.0, 12.95), (x + 1, 6.0, 13.25), T, stud))
        els.append(cbox((x, 5.0, 2.75), (x + 1, 6.0, 3.05), T, stud))
    # straps and stirrups
    for z0 in (3.2, 12.2):
        els.append(cbox((7.4, 1.6, z0), (8.6, 3.2, z0 + 0.6), T, strap))
        els += [
            cbox((6.4, 0.0, z0 - 0.2), (9.6, 0.8, z0 + 0.8), T, stirrup),
            cbox((6.4, 0.8, z0 - 0.2), (7.2, 1.8, z0 + 0.8), T, stirrup),
            cbox((8.8, 0.8, z0 - 0.2), (9.6, 1.8, z0 + 0.8), T, stirrup),
        ]
    return mc.model({'layer0': ctx.layer0}, els, display=disp(mc.DISPLAY_OBJECT, gui={
        'rotation': [25, -35, 0], 'translation': [0, 0.5, 0], 'scale': [1.05, 1.05, 1.05]}))


# ---------------------------------------------------------------- chorus fruit on a stick

def chorus_fruit_on_a_stick(ctx):
    T = 'layer0'
    wood, wood2, grey, reel, fruit, fruit2, fruit3, flower = (
        px(6, 8), px(5, 9), px(13, 8), px(6, 11), px(10, 13), px(11, 12), px(12, 12), px(10, 11))
    els = bar((1.6, 1.6), (13.2, 13.2), 1.4, T, wood, uvs={'up': wood2, 'east': wood2})
    els.append(cbox((12.6, 12.6, 7.3), (14.0, 14.4, 8.7), T, grey))  # tip ring
    els.append(cbox((13.2, 5.6, 7.8), (13.7, 13.2, 8.3), T, grey))   # line
    els.append(cbox((4.0, 3.6, 8.6), (6.2, 5.8, 10.0), T, reel))     # reel
    els.append(cbox((4.6, 4.2, 10.0), (5.6, 5.2, 10.6), T, grey))
    # the chorus fruit: a lumpy cluster
    els += [
        cbox((10.6, 2.0, 6.6), (14.0, 5.4, 9.8), T, fruit),
        cbox((9.6, 1.4, 7.4), (11.8, 3.6, 9.4), T, fruit2),
        cbox((12.6, 1.2, 7.0), (14.8, 3.4, 9.2), T, fruit3),
        cbox((11.4, 4.8, 7.6), (13.4, 6.0, 9.4), T, fruit2),
        cbox((9.4, 3.8, 8.2), (10.8, 5.0, 9.6), T, flower),
    ]
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_ROD)


# ---------------------------------------------------------------- tuning fork

def tuning_fork(ctx):
    T = 'layer0'
    els = [
        sbox(T, 5, 2, 7, 8, 7.3, 8.7), sbox(T, 9, 2, 11, 8, 7.3, 8.7),     # tines
        sbox(T, 5, 8, 11, 9, 7.3, 8.7), sbox(T, 6, 9, 10, 10, 7.4, 8.6),    # the bend
        sbox(T, 7, 10, 9, 15, 7.25, 8.75),                                  # stem / handle
        cbox((6.6, 0.6, 7.0), (9.4, 1.4, 9.0), T, px(7, 14)),               # foot of the handle
    ]
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_TOOL)


# ---------------------------------------------------------------- trial key

def trial_key(ctx):
    T = 'layer0'
    els = [
        sbox(T, 4, 0, 12, 5, 7.0, 9.0),          # the bow
        sbox(T, 5, 1, 11, 4, 6.6, 9.4),          # its raised centre
        sbox(T, 5, 5, 11, 8, 7.2, 8.8),          # collar
        sbox(T, 6, 8, 10, 16, 7.3, 8.7),         # shaft
        sbox(T, 10, 11, 12, 13, 7.4, 8.6),       # bit
        sbox(T, 10, 14, 11, 15, 7.4, 8.6),
    ]
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_TOOL)


# ---------------------------------------------------------------- ender bundle

def ender_bundle(ctx):
    T = 'layer0'
    side = lambda y0, y1: {d: (3, 16 - y1, 13, 16 - y0) for d in ('north', 'south', 'east', 'west')}
    secs = []
    prof = [(0.6, 2.2, 5.0), (2.2, 4.4, 6.4), (4.4, 7.4, 6.9), (7.4, 9.6, 6.3), (9.6, 11.2, 4.6)]
    for y0, y1, r in prof:
        u = side(y0, y1)
        u['up'] = u['down'] = (4, 6, 12, 12)
        secs.append((y0, y1, r, u))
    els = column(8, 8, secs, T, None)
    tie, tie_hi, frill = px(0, 9), px(5, 3), px(8, 4)
    els += column(8, 8, [(11.2, 12.4, 2.4, tie), (12.4, 13.0, 2.9, tie_hi)], T, None)
    # the gathered neck flaring out above the tie
    els += column(8, 8, [(13.0, 14.6, 3.4, {**side(11, 13), 'up': frill, 'down': frill})], T, None)
    # a loop of the drawstring
    els.append(cbox((10.4, 11.0, 7.4), (11.4, 13.6, 8.6), T, tie, rotation=((10.9, 12.0, 8), 'z', -22.5)))
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_OBJECT)


# ---------------------------------------------------------------- tethers (coiled rope)

def tether(cols, kind):
    def build(ctx):
        rope = ctx.save_texture(f'{ctx.name}_rope', rope_texture(cols))
        U = (0, 0, 4, 4)
        T = 'rope'
        els = []
        tex = {'rope': rope, 'particle': ctx.layer0}
        if kind == 'lead':
            loop = octagon(7.4, 9.0, 5.0)
            els += polyline(loop, 1.7, T, U, closed=True)
            els += polyline([loop[4], (12.0, 2.6)], 1.6, T, U, z=8.4)
            tex['layer0'] = ctx.layer0
            els.append(cbox((11.6, 0.6, 7.2), (14.6, 3.0, 9.6), 'layer0', px(12, 13)))
            els.append(cbox((12.2, 1.2, 9.6), (14.0, 2.4, 9.9), 'layer0', px(13, 13)))
            els.append(cbox((12.6, 0.2, 7.6), (14.2, 0.6, 9.2), 'layer0', px(13, 14)))
        else:
            # a "9": a loop with its tail running down the right and back along the bottom
            loop = octagon(7.8, 10.6, 4.2)
            els += polyline(loop, 1.7, T, U, closed=True)
            r = loop[3]
            tail = [r, (r[0], 5.6), (r[0] - 2.4, 3.2), (5.2, 3.2), (3.6, 4.8)]
            els += polyline(tail, 1.7, T, U, z=8.5)
            if kind == 'severed':
                end = tail[-1]
                for dx, dy in ((-1.6, 1.6), (-2.2, 0.0), (-0.6, 2.2)):
                    els += bar(end, (end[0] + dx, end[1] + dy), 0.6, T, (0, 0, 2, 2), z=8.5, round_=False,
                               extra=0.1)
        return mc.model(tex, els, display=mc.DISPLAY_ITEM)
    return build


# ---------------------------------------------------------------- first trinket (pendant on a chain)

def first_trinket(ctx):
    T = 'layer0'
    link, link2, clasp, setting, gem, gem2 = px(6, 2), px(9, 2), px(4, 4), px(8, 9), px(8, 10), px(7, 11)
    chain = [(4.6, 8.4), (4.6, 11.4), (6.6, 13.4), (9.4, 13.4), (11.4, 11.4), (11.4, 8.4)]
    els = []
    for i, (a, b) in enumerate(zip(chain, chain[1:])):
        els += bar(a, b, 0.9, T, link if i % 2 else link2, extra=0.25, round_=False)
    els.append(cbox((4.0, 7.4, 7.4), (5.2, 8.6, 8.6), T, clasp))
    els.append(cbox((10.8, 7.4, 7.4), (12.0, 8.6, 8.6), T, clasp))
    # the pendant: a dark diamond setting with the gem standing out of it
    c = (8.5, 4.5)
    els.append(cbox((c[0] - 2.4, c[1] - 2.4, 7.0), (c[0] + 2.4, c[1] + 2.4, 9.0), T, setting,
                    rotation=((c[0], c[1], 8), 'z', 45)))
    els.append(cbox((c[0] - 1.3, c[1] - 1.3, 8.6), (c[0] + 1.3, c[1] + 1.3, 9.7), T, gem2,
                    rotation=((c[0], c[1], 8), 'z', 45)))
    els.append(cbox((c[0] - 0.6, c[1] - 0.6, 9.4), (c[0] + 0.6, c[1] + 0.6, 10.0), T, gem,
                    rotation=((c[0], c[1], 8), 'z', 45)))
    els.append(cbox((8.0, 7.6, 7.5), (9.0, 8.8, 8.5), T, setting))  # bail
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_ITEM)


# ---------------------------------------------------------------- drifting ender eye (an orb)

def drifting_ender_eye(ctx):
    T = 'layer0'
    cx, cy, R = 8.5, 8.0, 6.3
    rim, top = px(2, 8), px(6, 3)
    els = []
    n = 6
    for i in range(n):
        y0 = cy - R + 2 * R * i / n
        y1 = cy - R + 2 * R * (i + 1) / n
        ym = (y0 + y1) / 2
        r = math.sqrt(max(0.0, R * R - (ym - cy) ** 2)) + 0.35
        a, b = r * math.cos(math.radians(22.5)), r * math.sin(math.radians(22.5))
        for hx, hz in ((a, b), (b, a)):
            front = (cx - hx, 16 - y1, cx + hx, 16 - y0)
            faces = {
                'south': mc.face(T, front), 'north': mc.face(T, (front[2], front[1], front[0], front[3])),
                'east': mc.face(T, rim), 'west': mc.face(T, rim), 'up': mc.face(T, top), 'down': mc.face(T, rim),
            }
            els.append(mc.box((cx - hx, y0, 8 - hz), (cx + hx, y1, 8 + hz), faces))
    # the slit pupil, standing out of the iris
    els.append(sbox(T, 8, 5, 9, 11, 8 + R * 0.92, 8 + R * 0.92 + 0.6))
    els.append(sbox(T, 8, 5, 9, 11, 8 - R * 0.92 - 0.6, 8 - R * 0.92))
    return mc.model({'layer0': ctx.layer0}, els, display=disp(mc.DISPLAY_OBJECT, gui={
        'rotation': [15, -25, 0], 'translation': [0, 0, 0], 'scale': [1.0, 1.0, 1.0]}))


# ---------------------------------------------------------------- anchored upgrade smithing template

def anchored_upgrade_smithing_template(ctx):
    T = 'layer0'
    im = ctx.image()
    els = [
        sbox(T, 3, 1, 14, 13, 7.3, 8.7),
        sbox(T, 4, 13, 13, 14, 7.3, 8.7),
        sbox(T, 5, 14, 10, 15, 7.35, 8.65),
    ]
    grid = ctx.sprite()
    emblem = [[grid[y][x] and rgb(im, x, y)[2] > 150 and rgb(im, x, y)[1] > 120 for x in range(16)]
              for y in range(16)]
    els += voxel.extrude(T, grid, profile='flat', thickness=2.2, z=8, region=emblem)
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_ITEM)


# ---------------------------------------------------------------- void enchantment (a dark crystal)

def crystal_texture(im):
    """Dark facets with a lavender seam down the middle, in the sprite's colours."""
    dark, mid, edge, light, glow = rgb(im, 5, 5), rgb(im, 6, 6), rgb(im, 3, 7), rgb(im, 8, 7), rgb(im, 7, 4)
    out = Image.new('RGBA', (16, 16))
    p = out.load()
    for y in range(16):
        for x in range(16):
            c = mid if (x * 5 + y * 3) % 7 else dark
            if x in (0, 15):
                c = edge
            if x in (7, 8):
                c = light if (y % 5) else glow
            elif x in (6, 9) and y % 4 == 1:
                c = glow
            p[x, y] = c + (255,)
    return out


def void_enchantment(ctx):
    tex = ctx.save_texture('void_enchantment_facet', crystal_texture(ctx.image()))
    els = []
    n, H, W = 8, 7.2, 5.3
    for i in range(n):
        y0, y1 = 8 - H + 2 * H * i / n, 8 - H + 2 * H * (i + 1) / n
        t = abs((y0 + y1) / 2 - 8) / H
        s = W * (1 - t) + 0.45
        v0, v1 = 16 * (1 - (i + 1) / n), 16 * (1 - i / n)
        uv = {d: (0, v0, 16, v1) for d in ('north', 'south', 'east', 'west')}
        uv['up'] = uv['down'] = (2, 2, 14, 14)
        faces = {d: mc.face('f', uv[d]) for d in mc.FACES}
        els.append(mc.box((8 - s, y0, 8 - s), (8 + s, y1, 8 + s), faces, ((8, 8, 8), 'y', 45)))
    # two splinters drifting beside it
    for (x, y, k) in ((2.4, 11.6, 0.9), (13.2, 4.0, 0.7)):
        els.append(cbox((x - k, y - k * 1.6, 8 - k), (x + k, y + k * 1.6, 8 + k), 'f', (6, 2, 10, 8),
                        rotation=((x, y, 8), 'y', 45)))
    return mc.model({'f': tex, 'particle': ctx.layer0}, els, display=disp(mc.DISPLAY_ITEM, gui={
        'rotation': [18, -20, 0], 'translation': [0, 0, 0], 'scale': [0.95, 0.95, 0.95]}))


# ---------------------------------------------------------------- broken rift gate (a cracked block)

def broken_rift_gate(ctx):
    T = 'layer0'
    full = (0, 0, 16, 16)

    def blk(frm, to, skip=()):
        (x0, y0, z0), (x1, y1, z1) = frm, to
        uv = {'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': (x0, 16 - y1, x1, 16 - y0),
              'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0), 'west': (z0, 16 - y1, z1, 16 - y0),
              'up': (x0, z0, x1, z1), 'down': (x0, 16 - z1, x1, 16 - z0)}
        return cbox(frm, to, T, full, skip=skip, uvs=uv)

    els = [
        blk((1, 0, 1), (15, 9, 15)),
        blk((1, 9, 8), (15, 14, 15)),
        blk((8, 9, 1), (15, 14, 8)),
        blk((8, 14, 8), (15, 15, 15)),
        # rubble knocked out of the missing corner
        blk((3, 9, 3), (6, 11.5, 6)),
        cbox((1.6, 9, 10.2), (3.4, 10.4, 12.0), T, (2, 2, 6, 6), rotation=((2.5, 9.7, 11.1), 'y', 22.5)),
    ]
    return mc.model({'layer0': ctx.layer0}, els, display=disp(DISPLAY_BLOCK, gui={
        'rotation': [30, 225, 0], 'translation': [0, -0.5, 0], 'scale': [0.68, 0.68, 0.68]}))


# ---------------------------------------------------------------- chorus door

def chorus_door(ctx):
    T = 'layer0'
    grid = ctx.sprite()
    els = voxel.extrude(T, grid, profile='flat', thickness=2.4, z=8)
    hinge = px(4, 0)
    for y in (2.0, 12.0):
        els.append(cbox((3.4, y, 7.0), (4.2, y + 2.0, 9.0), T, hinge))
    els.append(cbox((10.4, 7.0, 9.2), (11.2, 8.4, 9.9), T, hinge))   # handle, front
    els.append(cbox((10.4, 7.0, 6.1), (11.2, 8.4, 6.8), T, hinge))   # and back
    return mc.model({'layer0': ctx.layer0}, els, display=mc.DISPLAY_ITEM)


MODELS = {
    'amethyst_spyglass': amethyst_spyglass,
    'draconic_compass': compass(16),
    'dragonwing_elytra': elytra,
    'broken_dragonwing_elytra': elytra,
    'chorus_saddle': chorus_saddle,
    'chorus_fruit_on_a_stick': chorus_fruit_on_a_stick,
    'tuning_fork': tuning_fork,
    'trial_key': trial_key,
    'ender_bundle': ender_bundle,
    'rift_tether': tether(((0x92, 0x63, 0xbd), (0x6e, 0x4d, 0x8d), (0x65, 0x47, 0x82), (0x3a, 0x2c, 0x48)), 'loop'),
    'severed_tether': tether(((0x49, 0x49, 0x49), (0x34, 0x34, 0x34), (0x2f, 0x2f, 0x2f), (0x16, 0x16, 0x16)),
                             'severed'),
    'tether_lead': tether(((0xde, 0xce, 0xe8), (0xc4, 0xa6, 0xda), (0x96, 0x70, 0xb0), (0x5c, 0x40, 0x70)), 'lead'),
    'first_trinket': first_trinket,
    'drifting_ender_eye': drifting_ender_eye,
    'anchored_upgrade_smithing_template': anchored_upgrade_smithing_template,
    'void_enchantment': void_enchantment,
    'broken_rift_gate': broken_rift_gate,
    'chorus_door': chorus_door,
}
MODELS.update({f'draconic_compass_{i:02d}': compass(i) for i in range(32) if i != 16})
