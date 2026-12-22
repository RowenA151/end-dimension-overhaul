"""Bottles, buckets, bowls, food, fruit, dusts and the music disc: round things turned on a lathe (octagonal or
16-sided columns of boxes), slabs of meat, berry clusters and dust piles. Every colour is sampled from the item's
own sprite, so each model keeps its sprite's palette; the pack textures drawn here are small noise/gradient swatches
in those colours.

Shared building block: lathe() makes one round slice from 4 (octagon) or 8 (16-gon) overlapping boxes, the
diagonal ones rotated 22.5/45 degrees about y. Stacking slices of different radii gives bottles, bowls and fruit.
"""
import math
import random

from PIL import Image

import mc

# ---------------------------------------------------------------------------------------------------- helpers


def blank():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def sprite_px(ctx):
    im = ctx.image()
    px = im.load()
    return lambda x, y: px[x, y]


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def alpha(c, a):
    return tuple(c[:3]) + (a,)


def fill(im, rect, cols, seed, weights=None):
    """Noise fill of rect (x0, y0, x1, y1, exclusive) with colours picked at random (deterministic)."""
    rng = random.Random(seed)
    px = im.load()
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[x, y] = tuple(rng.choices(cols, weights)[0])
    return im


def gradient(im, rect, bands, seed):
    """Rows of rect go through bands (list of colour lists, top to bottom); each row is noise of its band."""
    x0, y0, x1, y1 = rect
    for y in range(y0, y1):
        t = (y - y0) / max(1, y1 - y0 - 1)
        fill(im, (x0, y, x1, y + 1), bands[min(len(bands) - 1, int(t * len(bands)))], seed * 31 + y)
    return im


def specks(im, rect, cols, n, seed):
    rng = random.Random(seed)
    px = im.load()
    x0, y0, x1, y1 = rect
    for _ in range(n):
        px[rng.randrange(x0, x1), rng.randrange(y0, y1)] = tuple(cols[rng.randrange(len(cols))])
    return im


def disc_tex(im, rings, cx=7.5, cy=7.5):
    """Concentric colour rings: rings = [(radius, colour list), ...] from the inside out; noise per ring."""
    px = im.load()
    rng = random.Random(7)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            for r, cols in rings:
                if d <= r:
                    px[x, y] = tuple(cols[rng.randrange(len(cols))])
                    break
    return im


def azimuth(base, end, rot):
    """Outward normal azimuth (degrees, atan2(z, x)) of a lathe box end after its y rotation."""
    n = {'east': (1, 0), 'west': (-1, 0), 'south': (0, 1), 'north': (0, -1)}[end]
    a = math.radians(rot)
    c, s = math.cos(a), math.sin(a)
    x, z = c * n[0] + s * n[1], -s * n[0] + c * n[1]
    return math.degrees(math.atan2(z, x)) % 360


def lathe(tex, cx, cz, a, y0, y1, n=8, side=None, top=None, bottom=None, eps=0.004):
    """One round slice of apothem a from y0 to y1: n=8 (4 boxes) or n=16 (8 boxes). side: uv, or fn(azimuth, y0,
    y1) -> uv or None (face skipped). top/bottom: uv rect the slice's full a-by-a square maps onto (planar), or
    None. The diagonal boxes sit eps lower at the caps so coplanar caps don't fight."""
    angles = (0, 45, 90, 135) if n == 8 else (0, 22.5, 45, 67.5, 90, 112.5, 135, 157.5)
    w = a * math.tan(math.pi / n)
    els = []
    for th in angles:
        if th <= 45:
            base, rot = 'x', th
        elif th <= 112.5:
            base, rot = 'z', th - 90
        else:
            base, rot = 'x', th - 180
        d = eps * (0 if th % 90 == 0 else 1 if th % 45 == 0 else 2)
        if base == 'x':
            frm, to, ends = (cx - a, y0 + d, cz - w), (cx + a, y1 - d, cz + w), ('east', 'west')
        else:
            frm, to, ends = (cx - w, y0 + d, cz - a), (cx + w, y1 - d, cz + a), ('south', 'north')
        faces = {}
        for e in ends:
            uv = side(azimuth(base, e, rot), y0, y1) if callable(side) else side
            if uv:
                faces[e] = mc.face(tex, uv)
        for cap, uv in (('up', top), ('down', bottom)):
            if uv:
                u0, v0, u1, v1 = uv
                fu = lambda x: u0 + (x - (cx - a)) / (2 * a) * (u1 - u0)
                fv = lambda z: v0 + (z - (cz - a)) / (2 * a) * (v1 - v0)
                faces[cap] = mc.face(tex, (fu(frm[0]), fv(frm[2]), fu(to[0]), fv(to[2])))
        if faces:
            els.append(mc.box(frm, to, faces, ((cx, (y0 + y1) / 2, cz), 'y', rot) if rot else None))
    return els


def turn(tex, cx, cz, profile, n=8, side=None, top=None, bottom=None):
    """Stack lathe slices: profile = [(y0, y1, a), ...] bottom to top. A slice draws its top cap only where the
    slice above is narrower (or it is the last one), its bottom cap only on the first slice (bottom may be None).
    side as for lathe; top: uv or fn(index) -> uv."""
    els = []
    for i, (y0, y1, a) in enumerate(profile):
        above = profile[i + 1][2] if i + 1 < len(profile) else 0
        t = (top(i) if callable(top) else top) if above < a else None
        els += lathe(tex, cx, cz, a, y0, y1, n, side, t, bottom if i == 0 else None)
    return els


def band(u0, u1, ytop, ybot, v0=0, v1=16, faces=4):
    """Side uv callback: v follows height (ytop..ybot maps to v0..v1); every face takes a different u window."""
    span = (u1 - u0) / faces

    def f(az, y0, y1):
        k = int(round(az / (360 / 8))) % faces
        a = u0 + k * span
        return (a, v0 + (ytop - y1) / (ytop - ybot) * (v1 - v0), a + span,
                v0 + (ytop - y0) / (ytop - ybot) * (v1 - v0))
    return f


def shift(els, dx=0, dy=0, dz=0):
    for e in els:
        e['from'] = [round(e['from'][0] + dx, 4), round(e['from'][1] + dy, 4), round(e['from'][2] + dz, 4)]
        e['to'] = [round(e['to'][0] + dx, 4), round(e['to'][1] + dy, 4), round(e['to'][2] + dz, 4)]
        if 'rotation' in e:
            o = e['rotation']['origin']
            e['rotation']['origin'] = [round(o[0] + dx, 4), round(o[1] + dy, 4), round(o[2] + dz, 4)]
    return els


def rotate(els, origin, axis, angle):
    """Give unrotated elements one shared rotation (the format allows one per element)."""
    for e in els:
        assert 'rotation' not in e
        e['rotation'] = {'origin': [round(v, 4) for v in origin], 'axis': axis, 'angle': angle}
    return els


def cube(tex, frm, to, uv, uvs=None, rotation=None, skip=()):
    """A box with one uv for every face (uvs overrides per face)."""
    faces = {d: mc.face(tex, (uvs or {}).get(d, uv)) for d in mc.FACES if d not in skip}
    return mc.box(frm, to, faces, rotation)


def display(base, **slots):
    d = {k: dict(v) for k, v in base.items()}
    for k, v in slots.items():
        d[k] = dict(d[k], **v)
    return d


# GUI views: objects that stand up (bottles, buckets) and things seen from above (bowls, piles).
D_BOTTLE = display(mc.DISPLAY_OBJECT, gui={'rotation': [20, -40, 0], 'translation': [0, -0.2, 0],
                                           'scale': [1.12, 1.12, 1.12]},
                   firstperson_righthand={'rotation': [0, -40, 0], 'translation': [1.13, 2.0, 1.13]})
D_BOWL = display(mc.DISPLAY_OBJECT, gui={'rotation': [30, -40, 0], 'translation': [0, 1.5, 0],
                                         'scale': [1.0, 1.0, 1.0]})


def model(textures, els, disp):
    return mc.model(textures, els, display=disp)

# ---------------------------------------------------------------------------------------------------- bottles


GLASS = [(0xd4, 0xe5, 0xf7), (0xb3, 0xcf, 0xec), (0x8b, 0xad, 0xd0), (0x5d, 0x8f, 0xc2)]


def glass_texture(tint=GLASS, hl=(255, 255, 255)):
    """Glass shell: faint tint (translucent in game, invisible in the cutout preview), a bright streak at u 12..16
    that only the faces turned to the light use, and a solid glass base row at the bottom."""
    im = blank()
    px = im.load()
    for y in range(16):
        for x in range(12):
            c = tint[(x + y) % 2 + (1 if y > 11 else 0)]
            px[x, y] = alpha(c, 70)
        for x in range(12, 16):
            px[x, y] = alpha(tint[1], 70)
    for y in range(2, 11):
        px[13, y] = alpha(hl, 215)
        if y < 8:
            px[14, y] = alpha(tint[0], 170)
    for x in range(16):
        px[x, 15] = alpha(tint[3], 200)
    return im


def bottle(ctx, liquid, specks_cols, cork_side, cork_top, rim, seed, sealed=False):
    """A round flask: liquid body, translucent glass shell with a highlight, glass neck and lip, cork."""
    im = blank()
    gradient(im, (0, 0, 16, 12), liquid, seed)
    specks(im, (0, 1, 16, 11), specks_cols, 7, seed + 1)
    fill(im, (0, 12, 8, 16), cork_side, seed + 2)
    fill(im, (8, 12, 12, 16), cork_top, seed + 3)
    fill(im, (12, 12, 16, 16), rim, seed + 4)
    tex = ctx.save_texture(ctx.name, im)
    glass = ctx.save_texture('bottle_glass' if not sealed else 'sealed_glass',
                             glass_texture() if not sealed else glass_texture(
                                 [(0x4a, 0xc8, 0xd5), (0x16, 0x3e, 0x48), (0x11, 0x30, 0x39), (0x0b, 0x21, 0x27)],
                                 (0x9a, 0xf2, 0xf8)))
    if sealed:
        body = [(1.0, 2.0, 3.4), (2.0, 3.0, 4.6), (3.0, 5.4, 5.1), (5.4, 6.6, 4.4), (6.6, 7.6, 3.2)]
    else:
        body = [(1.0, 2.0, 3.0), (2.0, 3.0, 4.0), (3.0, 5.8, 4.5), (5.8, 7.0, 3.9), (7.0, 8.0, 2.8)]
    top_y = body[-1][1]
    els = turn('t', 8, 8, body, side=band(0, 16, top_y, body[0][0], 0, 12), top=(0, 0, 16, 12),
               bottom=(0, 0, 16, 12))
    # the glass sits 0.4 outside the liquid: also 0.4 above each shoulder, so its caps don't share the liquid's plane
    last = len(body) - 1
    shell = [(y0 - 0.4 if i == 0 else y0 + (0.4 if body[i - 1][2] > a else 0),
              y1 + (0.4 if i == last or body[i + 1][2] < a else 0), a + 0.4)
             for i, (y0, y1, a) in enumerate(body)]

    def gside(az, y0, y1):
        lit = 70 <= az <= 125  # the faces turned to the gui camera's left, where the light comes from
        v0 = (top_y + 0.4 - y1) / (top_y + 0.4 - 0.6) * 16
        v1 = (top_y + 0.4 - y0) / (top_y + 0.4 - 0.6) * 16
        return (12, v0, 16, v1) if lit else (0, v0, 12, v1)
    els += turn('g', 8, 8, shell, side=gside, top=(0, 0, 12, 12), bottom=(0, 15, 12, 16))
    # neck, lip, cork
    n0 = top_y + 0.4
    neck_h = 2.2 if not sealed else 2.6
    els.append(cube('g', (6.6, n0 - 0.4, 6.6), (9.4, n0 + neck_h, 9.4), (0, 4, 3, 7),
                    {'east': (12, 2, 15, 5), 'south': (12, 2, 15, 5)}, skip=('down', 'up')))
    if not sealed:
        els.append(cube('t', (7.0, n0 - 0.4, 7.0), (9.0, n0 + neck_h - 0.6, 9.0), (2, 4, 4, 8), skip=('down', 'up')))
        lip = n0 + neck_h
        els.append(cube('t', (6.0, lip - 0.2, 6.0), (10.0, lip + 1.0, 10.0), (12, 12, 16, 14), skip=('down',)))
        els.append(cube('t', (6.8, lip + 0.4, 6.8), (9.2, lip + 2.6, 9.2), (0, 12, 3, 15),
                        {'up': (8, 12, 11, 15)}, skip=('down',)))
    else:
        # wax-sealed: a copper stopper under a cyan wax cap that runs down the neck
        lip = n0 + neck_h
        els.append(cube('t', (6.5, lip - 0.6, 6.5), (9.5, lip + 1.4, 9.5), (0, 12, 3, 15),
                        {'up': (8, 12, 11, 15)}, skip=('down',)))
        els.append(cube('t', (6.1, lip - 0.9, 6.1), (9.9, lip + 0.2, 9.9), (12, 12, 16, 14), skip=()))
        for x, z, h in ((6.0, 7.2, 1.9), (8.9, 9.8, 1.4), (9.8, 7.6, 1.1)):
            els.append(cube('t', (x, lip - 0.9 - h, z), (x + 0.6, lip - 0.9, z + 0.6), (12, 14, 13, 16),
                            skip=('up',)))
    return model({'t': tex, 'g': glass, 'particle': tex}, els, D_BOTTLE)


def body_colours(ctx, rect, skip=(), dark=80):
    """Colours of the sprite inside rect, minus skip (outline/glass): (dark ones darkest first, bright ones)."""
    im = ctx.image()
    px = im.load()
    x0, y0, x1, y1 = rect
    count = {}
    for y in range(y0, y1):
        for x in range(x0, x1):
            p = px[x, y]
            if p[3] > 128 and p[:3] not in skip:
                count[p] = count.get(p, 0) + 1
    cols = sorted(count, key=lum)
    return [c for c in cols if lum(c) < dark], [c for c in cols if lum(c) >= dark]


def liquid_bands(darks):
    """Three bands, lighter on top: liquid colours sorted darkest first."""
    n = len(darks)
    return [darks[n // 2:] or darks, darks, darks[:max(1, n // 2 + 1)]]


def plain_bottle(ctx, seed):
    c = sprite_px(ctx)
    darks, brights = body_colours(ctx, (5, 8, 12, 14), skip=GLASS)
    return bottle(ctx, liquid_bands(darks), brights or darks, [c(7, 3), c(8, 3), c(8, 4)], [c(7, 2), c(9, 2)],
                  [c(6, 3), c(10, 3)], seed)


def bottled_culture(ctx):
    """The same flask with a grey liquid the game tints (tint 0, the sprite's layer0), stopped with chorus pith."""
    g = lambda *vs: [(v, v, v, 255) for v in vs]
    m = bottle(ctx, [g(235, 215, 205), g(205, 190, 180), g(130, 115, 95)], g(255, 245),
               [(0x8a, 0x5e, 0xa0, 255), (0x6a, 0x42, 0x80, 255)], [(0xc9, 0xa0, 0xd8, 255), (0x8a, 0x5e, 0xa0, 255)],
               [(0xc4, 0xb4, 0xdc, 255), (0xb3, 0xcf, 0xec, 255)], 31)
    for e in m['elements']:
        for f in e['faces'].values():
            if f['texture'] == '#t' and max(f['uv'][1], f['uv'][3]) <= 12:  # the liquid's rows; pith and lip sit below them
                f['tintindex'] = 0
    return m


def sealed_first_liquid(ctx):
    c = sprite_px(ctx)
    darks, brights = body_colours(ctx, (4, 8, 12, 14), skip=[c(4, 9)[:3]], dark=60)
    return bottle(ctx, liquid_bands(darks), [c(4, 9), c(6, 8)], [c(7, 2), c(8, 2), c(6, 2)],
                  [c(7, 2), c(8, 2)], [c(5, 3), c(6, 3), c(4, 9)], 14, sealed=True)


# ---------------------------------------------------------------------------------------------------- buckets


def bucket(ctx, liquid, seed, extra=None):
    """A tapered iron pail with a rolled rim, the liquid surface inside it and a handle leaning back."""
    c = sprite_px(ctx)
    iron = [c(3, 7), c(4, 8), c(7, 8), c(9, 9), c(10, 10)]  # light .. mid greys of the sprite's pail
    dark = [c(2, 6), c(2, 7)]
    im = blank()
    gradient(im, (0, 0, 16, 10), [[iron[0], iron[1], iron[3]], [iron[1], iron[2], iron[3]],
                                  [iron[2], iron[3], iron[4]]], seed)
    for x in (2, 7, 12):  # seams
        for y in range(10):
            im.putpixel((x, y), tuple(iron[4]))
    fill(im, (0, 10, 16, 12), [dark[1], iron[4]], seed + 1)
    fill(im, (0, 12, 16, 16), dark, seed + 2)
    tex = ctx.save_texture(ctx.name, im)
    top = blank()
    disc_tex(top, [(5.2, liquid), (6.5, [iron[3], iron[2]]), (12, [dark[0]])])
    toptex = ctx.save_texture(ctx.name + '_top', top)
    body = [(1.0, 2.0, 3.7), (2.0, 4.6, 4.2), (4.6, 7.4, 4.7), (7.4, 10.0, 5.2)]
    els = turn('t', 8, 8, body, side=band(0, 16, 10.0, 1.0, 0, 10), top=None, bottom=(0, 12, 16, 16))
    els += lathe('o', 8, 8, 5.7, 10.0, 11.2, side=(6, 1, 10, 2), top=(1, 1, 15, 15))
    # handle: two lugs and a bar over the top, tipped back
    rot = ((8, 10.6, 8), 'x', -22.5)
    hz0, hz1 = 7.6, 8.4
    els.append(cube('t', (1.7, 9.2, hz0), (2.4, 14.2, hz1), (0, 12, 1, 16), rotation=rot, skip=('down',)))
    els.append(cube('t', (13.6, 9.2, hz0), (14.3, 14.2, hz1), (0, 12, 1, 16), rotation=rot, skip=('down',)))
    els.append(cube('t', (2.4, 13.5, hz0), (13.6, 14.2, hz1), (0, 12, 16, 13), rotation=rot,
                    skip=('east', 'west')))
    if extra:
        els += extra
    return model({'t': tex, 'o': toptex, 'particle': tex}, els, D_BUCKET)


D_BUCKET = display(mc.DISPLAY_OBJECT, gui={'rotation': [25, -40, 0], 'translation': [0, -0.3, 0],
                                           'scale': [0.92, 0.92, 0.92]})


def void_tears_bucket(ctx):
    c = sprite_px(ctx)
    return bucket(ctx, [c(4, 3), c(5, 3), c(6, 3), c(7, 4), c(6, 4), c(9, 4)], 21)


def void_drifter_bucket(ctx):
    c = sprite_px(ctx)
    liquid = [c(5, 6), c(6, 6), c(9, 6), c(8, 7), c(8, 9), c(10, 6)]
    # the Drifter, leaning out of the tears: glass plates down its back, a lilac head, three lures standing up behind
    glass, pane, stalk, light, head, eye = c(4, 3), c(4, 4), c(4, 2), c(3, 0), c(10, 3), c(11, 4)
    im = blank()
    fill(im, (0, 0, 8, 8), [glass], 23)
    for x, y in ((1, 1), (2, 1), (4, 1), (5, 1), (1, 2), (2, 2), (4, 2), (5, 2)):
        im.putpixel((x, y), tuple(pane))
    fill(im, (8, 0, 16, 8), [head, c(10, 2), head], 24)
    fill(im, (0, 8, 8, 16), [stalk], 25)
    fill(im, (8, 8, 12, 16), [light], 26)
    fill(im, (12, 8, 16, 16), [eye], 27)
    fish = ctx.save_texture('void_drifter_bucket_fish', im)
    rot = ((8.0, 10.5, 8.0), 'z', 22.5)

    def part(a, b, uv, turn=rot):
        return mc.box(a, b, {d: mc.face('f', uv) for d in mc.FACES}, turn)
    extra = [
        part((4.2, 10.4, 5.8), (9.4, 13.0, 10.2), (0, 0, 7, 4)),            # plates
        part((9.4, 10.0, 6.2), (12.4, 13.4, 9.8), (8, 0, 11, 3)),           # head
        part((10.8, 11.6, 9.8), (11.8, 12.6, 10.0), (12, 8, 13, 9)),
        part((10.8, 11.6, 6.0), (11.8, 12.6, 6.2), (12, 8, 13, 9)),
    ]
    for x, z, h in ((5.0, 6.6, 1.5), (6.2, 8.0, 2.1), (5.0, 9.4, 1.5)):
        extra += [part((x - 0.3, 13.0, z - 0.3), (x + 0.3, 13.0 + h, z + 0.3), (0, 8, 1, 12)),
                  part((x - 0.6, 13.0 + h, z - 0.6), (x + 0.6, 14.2 + h, z + 0.6), (8, 8, 9, 9))]
    model_ = bucket(ctx, liquid, 22, extra)
    model_['textures']['f'] = fish
    return model_


def fish_bucket(name, seed, parts):
    """A Water Bucket with one of the Hanging Waters' fish in it: parts are (from, to, colour), leaning out over the rim."""
    def build(ctx):
        c = sprite_px(ctx)
        im = blank()
        cols = list(dict.fromkeys(p[2] for p in parts))
        for i, xy in enumerate(cols):
            fill(im, (i * 4 % 16, i // 4 * 4, i * 4 % 16 + 4, i // 4 * 4 + 4), [c(*xy)], seed + i)
        fish = ctx.save_texture(name + '_fish', im)
        rot = ((8.0, 10.5, 8.0), 'z', 22.5)
        extra = []
        for a, b, xy in parts:
            i = cols.index(xy)
            uv = (i * 4 % 16, i // 4 * 4, i * 4 % 16 + 3, i // 4 * 4 + 3)
            extra.append(mc.box(a, b, {d: mc.face('f', uv) for d in mc.FACES}, rot))
        out = bucket(ctx, [(0x4a, 0x86, 0xe8, 255), (0x3f, 0x76, 0xd8, 255), (0x5c, 0x96, 0xf0, 255)], seed + 9, extra)
        out['textures']['f'] = fish
        return out
    return build


# ---------------------------------------------------------------------------------------------------- bowls

WOOD = [(0xb8, 0x8c, 0x48, 255), (0x96, 0x6c, 0x2a, 255), (0x70, 0x4e, 0x1a, 255), (0x4e, 0x34, 0x10, 255),
        (0x26, 0x18, 0x08, 255)]  # the mod's bowl colours (every bowl sprite uses them)
SW = {0: (0, 0, 8, 8), 1: (8, 0, 16, 8), 2: (0, 8, 8, 16), 3: (8, 8, 16, 16)}  # swatch quadrants of the 'x' atlas


def sw(k, x0=0, y0=0, w=None, h=None):
    """A sub-rect of swatch k (offset x0, y0 inside it, w x h texels; default the whole 8x8)."""
    u, v, _, _ = SW[k]
    return (u + x0, v + y0, u + x0 + (w or 8 - x0), v + y0 + (h or 8 - y0))


def swatches(ctx, name, cols4, seed, hl=None):
    """The 'x' atlas: four 8x8 noise swatches; hl = {k: [(x, y, colour)]} extra pixels."""
    im = blank()
    for k, cols in cols4.items():
        fill(im, SW[k], cols, seed + k)
    for k, pts in (hl or {}).items():
        for x, y, col in pts:
            im.putpixel((SW[k][0] + x, SW[k][1] + y), tuple(col))
    return ctx.save_texture(name, im)


def bowl_parts(ctx, contents, seed, rim_r=6.6, top_y=6.2):
    """Wooden bowl; its top cap shows a rim ring and `contents` (colour list) inside."""
    im = blank()
    gradient(im, (0, 0, 16, 8), [[WOOD[0], WOOD[1]], [WOOD[1], WOOD[2]], [WOOD[2], WOOD[1]], [WOOD[2], WOOD[3]]],
             seed)
    fill(im, (0, 8, 16, 16), [WOOD[3], WOOD[4], WOOD[3]], seed + 1)
    tex = ctx.save_texture(ctx.name, im)
    top = blank()
    disc_tex(top, [(6.3, contents), (7.2, [WOOD[0], WOOD[1]]), (12, [WOOD[1]])])
    toptex = ctx.save_texture(ctx.name + '_top', top)
    body = [(0.6, 1.8, 3.6), (1.8, 3.2, 5.0), (3.2, 4.8, 6.0), (4.8, top_y, rim_r)]
    els = turn('t', 8, 8, body, side=band(0, 16, top_y, 0.6, 0, 8), bottom=(0, 8, 16, 16))
    els[-4:] = []  # the top slice is redrawn with the contents cap
    y0, y1, a = body[-1]
    els += lathe('t', 8, 8, a, y0, y1, side=band(0, 16, top_y, 0.6, 0, 8))
    els += lathe('o', 8, 8, a, y1 - 0.01, y1, side=None, top=(0.5, 0.5, 15.5, 15.5))
    return els, {'t': tex, 'o': toptex, 'particle': tex}


def bowl_model(ctx, contents, seed, extras, xcols, hl=None):
    els, tex = bowl_parts(ctx, contents, seed)
    tex['x'] = swatches(ctx, ctx.name + '_bits', xcols, seed + 5, hl)
    return model(tex, els + extras, D_BOWL)


def lump(k, frm, to, rot=None, top=None):
    """A chunk textured with swatch k; top: another swatch rect for its upper face."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    f = lambda a, b: sw(k, 0, 0, max(1, min(8, round(a))), max(1, min(8, round(b))))
    faces = {'north': f(w, h), 'south': f(w, h), 'east': f(d, h), 'west': f(d, h), 'up': top or f(w, d)}
    return mc.box(frm, to, {n: mc.face('x', uv) for n, uv in faces.items()}, rot)


def duskcap_stew(ctx):
    c = sprite_px(ctx)
    broth = [c(7, 9), c(8, 9), c(6, 9), c(7, 8), c(5, 9)]
    cap, stem, spot = [c(4, 6), c(5, 6), c(5, 7)], [c(4, 8), c(3, 8)], c(11, 7)
    els = []
    for (x, z, h, r) in ((5.2, 6.6, 2.6, 1.9), (10.6, 9.0, 1.9, 1.6), (9.6, 5.2, 1.2, 1.2)):
        els.append(lump(1, (x - 0.5, 6.0, z - 0.5), (x + 0.5, 6.0 + h, z + 0.5)))
        els.append(lump(0, (x - r, 6.0 + h, z - r), (x + r, 6.0 + h + 1.1, z + r), top=sw(0, 1, 1, 4, 4)))
        els.append(lump(0, (x - r + 0.6, 7.1 + h, z - r + 0.6), (x + r - 0.6, 7.6 + h, z + r - 0.6),
                        top=sw(0, 2, 2, 3, 3)))
    els.append(lump(2, (6.8, 6.0, 9.6), (7.8, 6.5, 10.6), ((7.3, 6, 10), 'y', 45)))
    hl = {0: [(2, 2, spot), (4, 3, spot), (3, 5, spot), (6, 1, spot)]}
    return bowl_model(ctx, broth, 31, els, {0: cap, 1: stem, 2: [spot], 3: broth}, hl)


def grazer_stew(ctx):
    c = sprite_px(ctx)
    broth = [c(4, 9), c(5, 9), c(13, 9), c(8, 8), c(9, 7)]
    meat = [c(4, 6), c(5, 6), c(6, 6), c(6, 7)]
    els = [
        lump(0, (4.0, 5.8, 5.5), (6.6, 7.8, 8.1), ((5.3, 6.8, 6.8), 'y', 22.5)),
        lump(0, (8.6, 5.8, 8.6), (10.8, 7.4, 10.8), ((9.7, 6.6, 9.7), 'y', -22.5)),
        lump(0, (8.0, 5.8, 4.2), (9.8, 7.0, 6.0), ((8.9, 6.4, 5.1), 'y', 45)),
        lump(2, (11.0, 6.0, 5.8), (12.2, 7.6, 7.0), ((11.6, 6.8, 6.4), 'y', 45)),
        lump(1, (5.6, 5.9, 9.8), (7.2, 6.8, 11.4), ((6.4, 6.4, 10.6), 'y', 22.5)),
    ]
    return bowl_model(ctx, broth, 32, els, {0: meat, 1: [c(8, 8), c(10, 8), c(9, 7)], 2: [c(11, 6), c(12, 6)],
                                            3: broth})


def driftberry_jelly(ctx):
    c = sprite_px(ctx)
    jelly = [c(4, 7), c(5, 7), c(6, 8), c(4, 6)]
    shine = [c(4, 5), c(5, 5), c(5, 4)]
    berry = [c(7, 7), c(8, 6), c(9, 7)]
    im = blank()
    pink = [c(4, 7), c(4, 7), c(5, 6)]
    gradient(im, (0, 0, 16, 16), [pink + [c(4, 5)], pink, pink + [c(11, 8)], [c(11, 8), c(4, 7)]], 33)
    specks(im, (0, 2, 16, 14), berry, 6, 34)
    specks(im, (0, 0, 16, 5), [c(5, 4)], 4, 38)
    jt = ctx.save_texture(ctx.name + '_jelly', im)
    dome = [(6.0, 7.6, 5.7), (7.6, 9.0, 5.0), (9.0, 10.2, 3.9), (10.2, 11.0, 2.4)]
    els = turn('j', 8, 8, dome, side=band(0, 16, 11.0, 6.0, 0, 16), top=lambda i: (4, 0, 12, 8))
    els.append(lump(2, (7.0, 11.0, 7.0), (9.0, 12.6, 9.0), ((8, 11.8, 8), 'y', 45), top=sw(2, 2, 2, 2, 2)))
    m = bowl_model(ctx, jelly, 35, els, {0: jelly, 1: shine, 2: berry, 3: [c(7, 6)]},
                   {2: [(2, 2, c(8, 5)), (3, 2, c(9, 6))]})
    m['textures']['j'] = jt
    return m


def garnish(kc, kl, x, z, y=6.0):
    """A pale blue breath crystal (swatch kc) and a lavender sprig (swatch kl) on the rim."""
    return [
        lump(kc, (x - 0.9, y, z - 0.9), (x + 0.9, y + 2.6, z + 0.9), ((x, y, z), 'z', -22.5), top=sw(kc, 1, 1, 2, 2)),
        lump(kc, (x + 0.4, y, z + 0.6), (x + 1.4, y + 1.6, z + 1.6), ((x, y, z), 'z', -45)),
        lump(kl, (16 - x - 1.6, y, z - 0.4), (16 - x + 1.0, y + 0.6, z + 0.6), ((16 - x, y, z), 'y', 22.5)),
        lump(kl, (16 - x - 0.9, y, z - 1.4), (16 - x - 0.1, y + 0.6, z + 1.2), ((16 - x, y, z), 'y', 22.5)),
    ]


def meat_dome(k_side, k_top, y, rs):
    """A rounded roast of stacked rotated chunks: rs = radii bottom to top, 1 unit apart."""
    els = []
    for i, r in enumerate(rs):
        top = sw(k_top, 1, 1, 6, 6)
        k = k_side if i < (len(rs) + 1) // 2 else k_top
        els.append(lump(k, (8 - r, y + i, 8 - r * 0.8),
                        (8 + r, y + i + 1.05, 8 + r * 0.8), None, top))
        els.append(lump(k, (8 - r * 0.8, y + i, 8 - r),
                        (8 + r * 0.8, y + i + 1.05, 8 + r), ((8, y, 8), 'y', 45), top))
    return els


def seared_grazer_flank(ctx):
    c = sprite_px(ctx)
    meat, sear = [c(6, 5), c(7, 6), c(4, 7), c(8, 6), c(5, 6)], [c(7, 5), c(9, 6), c(7, 8)]
    im_hl = {0: [(x, y, c(7, 5)) for x in range(8) for y in (1, 4, 7) if (x + y) % 3]}
    els = [lump(0, (3.8, 5.8, 5.0), (12.2, 7.9, 11.0), ((8, 6.8, 8), 'y', 22.5), top=sw(0)),
           lump(1, (4.6, 5.8, 4.2), (11.4, 8.4, 11.8), ((8, 6.8, 8), 'y', 22.5), top=sw(0))]
    els += garnish(2, 3, 12.6, 8.4)
    return bowl_model(ctx, [c(5, 9), c(4, 8), c(3, 7)], 36, els,
                      {0: meat, 1: meat + sear, 2: [c(14, 7), c(15, 7), c(14, 8)], 3: [c(2, 8), c(1, 9), c(2, 9)]},
                      im_hl)


def breath_glazed_grazer(ctx):
    c = sprite_px(ctx)
    glaze, meat = [c(5, 6), c(7, 6), c(7, 6), c(8, 6)], [c(7, 7), c(8, 7), c(9, 7), c(6, 7)]
    els = meat_dome(1, 0, 5.8, [4.6, 4.0, 3.0])
    els += garnish(2, 3, 12.8, 8.6)
    return bowl_model(ctx, [c(4, 10), c(5, 10), c(3, 10)], 37, els,
                      {0: glaze, 1: meat + [glaze[2]], 2: [c(14, 8), c(15, 8), c(14, 9)],
                       3: [c(2, 9), c(3, 10), c(2, 10)]})


def breath_glazed_grazer_block(ctx):
    """The placeable roast: a lavender platter with a big glazed roast and its garnish."""
    c = sprite_px(ctx)
    glaze, meat = [c(3, 5), c(5, 6), c(5, 6), c(4, 4), c(3, 7)], [c(6, 7), c(7, 7), c(5, 8), c(9, 8)]
    xt = swatches(ctx, ctx.name + '_bits', {0: glaze, 1: meat + [c(8, 9)], 2: [c(15, 8), c(15, 9), c(15, 10)],
                                            3: [c(0, 10), c(14, 11), c(1, 11)]}, 41)
    im = blank()
    gradient(im, (0, 0, 16, 16), [[c(2, 12), c(3, 12)], [c(1, 12), c(2, 13)], [c(1, 14), c(0, 12)]], 42)
    pt = ctx.save_texture(ctx.name + '_platter', im)
    top = blank()
    disc_tex(top, [(6.0, [c(3, 12), c(4, 12)]), (7.0, [c(2, 12)]), (12, [c(0, 12)])])
    tt = ctx.save_texture(ctx.name + '_top', top)
    els = lathe('p', 8, 8, 6.2, 0.4, 1.0, n=16, side=(0, 10, 16, 12), bottom=(0, 12, 16, 16))
    els += lathe('p', 8, 8, 7.6, 1.0, 2.0, n=16, side=(0, 0, 16, 4))
    els += lathe('q', 8, 8, 7.6, 1.99, 2.0, n=16, side=None, top=(0.5, 0.5, 15.5, 15.5))
    els += meat_dome(1, 0, 2.0, [6.0, 5.6, 5.0, 4.0, 2.6])
    els += garnish(2, 3, 13.6, 9.2, y=2.0)
    return model({'p': pt, 'q': tt, 'x': xt, 'particle': pt}, els, D_BOWL)


# ---------------------------------------------------------------------------------------------------- meat


D_MEAT = display(mc.DISPLAY_ITEM, gui={'rotation': [22, -32, 0], 'translation': [0, 0, 0], 'scale': [0.95] * 3})


def slab(segs, length, hmax, back='m'):
    """A rounded slab along local x (0..length) centred on y = z = 8, laid diagonally (45 degrees about z, thick end
    bottom left as in the sprites). segs: [(x0, x1, half height, half thickness)]. Texture 'm' (south face, also
    the north face unless back is given): rows 0..10 the face, 10..12 the upper (fat/skin) edge, 12..16 the lower
    edge and ends. Each segment is a core box plus a thinner, taller one, so its edges read rounded."""
    els = []
    off = 8 - length / 2
    fu = lambda x: x / length * 16
    fv = lambda y: (8 + hmax - y) / (2 * hmax) * 10
    for x0, x1, h, t in segs:
        for hh, tt, edge in ((h, t - 0.45, True), (h - 0.55, t, False)):
            y0, y1 = 8 - hh, 8 + hh
            face_uv = (fu(x0), fv(y1), fu(x1), fv(y0))
            f = {'south': mc.face('m', face_uv),
                 'north': mc.face(back, (face_uv[2], face_uv[1], face_uv[0], face_uv[3]))}
            if edge:
                f['up'] = mc.face('m', (fu(x0), 10, fu(x1), 12))
                f['down'] = mc.face('m', (fu(x0), 12, fu(x1), 14))
            else:
                f['east'] = mc.face('m', (0, 12, 2 * t, 16))
                f['west'] = mc.face('m', (14 - 2 * t, 12, 14, 16))
                f['up'] = mc.face('m', (fu(x0), 10, fu(x1), 11))
                f['down'] = mc.face('m', (fu(x0), 14, fu(x1), 15))
            els.append(mc.box((x0 + off, y0, 8 - tt), (x1 + off, y1, 8 + tt), f))
    return rotate(els, (8, 8, 8), 'z', 45)


def flank(ctx):
    c = sprite_px(ctx)
    light, mid, dark = [c(6, 9), c(6, 10), c(5, 10)], [c(7, 10), c(8, 11), c(5, 11), c(6, 13)], [c(2, 13), c(3, 14)]
    im = blank()
    fill(im, (0, 0, 16, 10), [mid[0]] * 6 + mid, 51)
    rng = random.Random(52)
    for k in range(5):  # marbling: short light streaks along the grain
        y, x = rng.randrange(2, 10), rng.randrange(0, 12)
        for i in range(rng.randrange(2, 5)):
            im.putpixel((min(15, x + i), y), tuple(light[1]))
    fill(im, (0, 0, 16, 2), light, 53)
    fill(im, (0, 10, 16, 12), light + [c(5, 9)], 54)
    fill(im, (0, 12, 16, 14), [mid[0], mid[1], c(3, 13)], 55)
    fill(im, (0, 14, 16, 16), dark + [c(3, 13)], 56)
    tex = ctx.save_texture(ctx.name, im)
    segs = [(0.0, 0.8, 3.0, 1.6), (0.8, 5.0, 4.2, 2.1), (5.0, 9.4, 3.5, 1.9), (9.4, 13.4, 2.6, 1.6),
            (13.4, 17.0, 1.8, 1.3), (17.0, 17.8, 1.2, 0.9)]
    return model({'m': tex, 'particle': tex}, slab(segs, 17.8, 4.2), D_MEAT)


def fillet(ctx):
    c = sprite_px(ctx)
    flesh, skin = [c(5, 7), c(7, 7), c(8, 7), c(4, 8), c(5, 8)], [c(4, 5), c(4, 7), c(9, 8)]
    edge = [c(11, 6), c(10, 10)]
    im = blank()
    fill(im, (0, 0, 16, 10), [flesh[1]] * 5 + flesh, 61)
    for x in range(1, 16, 3):  # the white lines of a fillet, across the grain
        for y in range(1, 10):
            if (y + x) % 4:
                im.putpixel((min(15, x + (y > 5)), y), tuple(c(6, 9)))
    fill(im, (0, 10, 16, 12), skin, 62)
    fill(im, (0, 12, 16, 14), skin + flesh[:1], 63)
    fill(im, (0, 14, 16, 16), edge + skin[:1], 66)
    tex = ctx.save_texture(ctx.name, im)
    bk = blank()
    fill(bk, (0, 0, 16, 16), skin + edge[:1], 64)
    fill(bk, (0, 0, 8, 4), [c(12, 2), c(12, 3), c(13, 3)], 65)  # pale fin colours for the tail
    back = ctx.save_texture(ctx.name + '_skin', bk)
    segs = [(0.0, 2.2, 1.7, 0.9), (2.2, 6.0, 3.0, 1.5), (6.0, 10.0, 2.7, 1.4), (10.0, 13.0, 1.9, 1.1),
            (13.0, 15.0, 1.1, 0.8)]
    els = slab(segs, 15.0, 3.0, back='k')
    fin = lambda frm, to: cube('k', frm, to, (0, 0, 8, 4), {'east': (0, 0, 1, 1), 'west': (0, 0, 1, 1)})
    els += [fin((12.8, 12.2, 7.6), (16.0, 13.6, 8.4)), fin((12.2, 12.8, 7.6), (13.6, 16.0, 8.4)),
            fin((2.2, 1.0, 7.7), (3.6, 2.4, 8.3))]
    return model({'m': tex, 'k': back, 'particle': tex}, els, D_MEAT)


# ---------------------------------------------------------------------------------------------------- round food


def lit_side(base_uv, lit_uv, ytop, ybot):
    """Side callback: faces turned to the gui light (left front) use lit_uv's columns, others base_uv's; v follows
    height over ytop..ybot."""
    def f(az, y0, y1):
        u0, v0, u1, v1 = lit_uv if 70 <= az <= 125 else base_uv
        return (u0, v0 + (ytop - y1) / (ytop - ybot) * (v1 - v0), u1, v0 + (ytop - y0) / (ytop - ybot) * (v1 - v0))
    return f


def cap_rows(prof, v0, v1):
    """turn() top callback: each slice's cap takes the texture row its height maps to (so steps don't show as
    rings of another colour)."""
    ytop, ybot = prof[-1][1], prof[0][0]

    def f(i):
        v = v0 + (ytop - prof[i][1]) / (ytop - ybot) * (v1 - v0)
        v = min(v1 - 1, max(v0, v))
        return (2, v, 14, v + 1)
    return f


D_ROUND = display(mc.DISPLAY_OBJECT, gui={'rotation': [20, -40, 0], 'translation': [0, -0.4, 0],
                                          'scale': [0.92, 0.92, 0.92]})


def breath_gel(ctx):
    """A glossy drop of gel with its curled tip."""
    c = sprite_px(ctx)
    im = blank()
    gradient(im, (0, 0, 16, 16), [[c(4, 7), c(4, 6), c(5, 6)], [c(5, 6), c(7, 9)], [c(7, 9), c(7, 9), c(12, 9)],
                                  [c(12, 9), c(3, 13)]], 71)
    for x, y in ((13, 3), (14, 3), (13, 4), (14, 4), (13, 5), (14, 2), (12, 4)):  # the shine
        im.putpixel((x, y), tuple(c(5, 7)))
    tex = ctx.save_texture(ctx.name, im)
    prof = [(0.6, 1.4, 3.4), (1.4, 2.4, 4.8), (2.4, 4.0, 5.7), (4.0, 6.6, 6.0), (6.6, 8.2, 5.6), (8.2, 9.4, 4.8),
            (9.4, 10.4, 3.6), (10.4, 11.2, 2.0)]
    els = turn('t', 8, 8, prof, side=lit_side((0, 0, 11, 16), (11, 0, 16, 16), 11.2, 0.6), top=cap_rows(prof, 0, 16),
               bottom=(4, 12, 12, 16))
    tip = [c(7, 3), c(7, 2), c(8, 1)]
    im2 = blank()
    fill(im2, (0, 0, 16, 16), tip, 72)
    tt = ctx.save_texture(ctx.name + '_tip', im2)
    els.append(cube('p', (7.2, 11.0, 7.2), (8.8, 12.8, 8.8), (0, 0, 2, 2)))
    els.append(cube('p', (7.6, 12.4, 7.6), (8.6, 14.4, 8.6), (2, 2, 3, 4), rotation=((8, 12.4, 8), 'z', -22.5)))
    return model({'t': tex, 'p': tt, 'particle': tex}, els, D_ROUND)


def chorus(ctx, seed):
    """A lumpy round fruit (colours of the sprite's fruit) and the sprite's own sprout, extruded and crossed."""
    import voxel
    c = sprite_px(ctx)
    darks, brights = body_colours(ctx, (3, 8, 15, 14), dark=0)
    cols = darks + brights  # every fruit colour, darkest first
    n = len(cols)
    im = blank()
    gradient(im, (0, 0, 16, 16), [cols[n * 2 // 3:], cols[n // 3:], cols[n // 4: n * 3 // 4], cols[:n // 2]],
             seed)
    tex = ctx.save_texture(ctx.name + '_fruit', im)
    prof = [(0.8, 1.6, 3.4), (1.6, 2.8, 4.8), (2.8, 6.8, 5.8), (6.8, 8.6, 5.3), (8.6, 9.8, 4.2), (9.8, 10.6, 2.6)]
    els = turn('t', 8, 7.5, prof, side=band(0, 16, 10.6, 0.8, 0, 16), top=cap_rows(prof, 0, 16),
               bottom=(4, 8, 12, 16))
    for (x, y, z, r) in ((3.0, 4.6, 6.2, 1.3), (11.6, 6.2, 10.2, 1.4), (6.6, 7.4, 12.4, 1.2), (10.8, 3.0, 4.0, 1.2)):
        els.append(cube('t', (x - r, y - r, z - r), (x + r, y + r, z + r), (2, 4, 4, 6), {'up': (4, 0, 6, 2)}))
    grid = ctx.sprite()
    mask = [[x <= 7 and y <= 7 for x in range(16)] for y in range(16)]
    for ang in (45, -45):
        crown = voxel.extrude('s', grid, profile='flat', thickness=0.9, region=mask)
        shift(crown, 2.6, 2.2, -0.5)
        rotate(crown, (8, 10, 7.5), 'y', ang)
        els += crown
    return model({'t': tex, 's': ctx.layer0, 'particle': tex}, els, D_ROUND)


def driftberries(ctx):
    """A sprig of five pale berries on thin stems; each berry wears the sprite's own 3x3 berry pixels."""
    c = sprite_px(ctx)
    stem_im = blank()
    fill(stem_im, (0, 0, 16, 16), [c(7, 1), c(6, 2), c(7, 3), c(5, 3)], 81)
    st = ctx.save_texture(ctx.name + '_stem', stem_im)
    els = []
    j = (8.0, 14.0, 8.0)

    def stem(o, axis, ang, length):
        x, y, z = o
        els.append(cube('k', (x - 0.3, y - length, z - 0.3), (x + 0.3, y, z + 0.3), (0, 0, 1, 4),
                        rotation=(o, axis, ang) if ang else None, skip=('up', 'down')))
        a = math.radians(ang)
        if axis == 'z':
            return (x + length * math.sin(a), y - length * math.cos(a), z)
        return (x, y - length * math.cos(a), z - length * math.sin(a))

    def berry(p, r=1.5):
        x, y, z = p
        els.append(cube('s', (x - r, y - 2 * r + 0.3, z - r), (x + r, y + 0.3, z + r), (2, 6, 5, 9),
                        {'up': (2, 6, 5, 7), 'down': (2, 8, 5, 9)}))
    els.append(cube('k', (7.7, 14.0, 7.7), (8.3, 16.0, 8.3), (0, 0, 1, 2), rotation=((8, 14, 8), 'z', -22.5),
                    skip=('down',)))
    berry(stem(j, 'z', -45, 5.0))
    b2 = stem(j, 'z', 22.5, 5.6)
    berry(b2)
    berry(stem(j, 'x', 22.5, 7.4), 1.6)
    berry(stem(j, 'x', -45, 4.6))
    berry(stem(b2, 'z', 45, 3.6), 1.4)
    return model({'s': ctx.layer0, 'k': st, 'particle': ctx.layer0}, els, D_ITEM3)


D_ITEM3 = display(mc.DISPLAY_OBJECT, gui={'rotation': [15, -30, 0], 'translation': [0, 0.4, 0],
                                          'scale': [1.15, 1.15, 1.15]})


# ---------------------------------------------------------------------------------------------------- dusts


D_PILE = display(mc.DISPLAY_OBJECT, gui={'rotation': [30, -40, 0], 'translation': [0, 2.2, 0],
                                         'scale': [1.05, 1.05, 1.05]})


def moth_dust(ctx):
    """A soft heap of pale scale dust with a few loose flakes."""
    darks, brights = body_colours(ctx, (2, 3, 14, 14), dark=0)
    cols = darks + brights
    n = len(cols)
    im = blank()
    gradient(im, (0, 0, 16, 12), [cols[n // 2:], cols[n // 3:], cols[n // 5:], cols[:n * 2 // 3]], 91)
    fill(im, (0, 12, 16, 16), cols[n // 3:], 92)
    tex = ctx.save_texture(ctx.name, im)
    prof = [(0.4, 1.6, 6.2), (1.6, 2.8, 5.0), (2.8, 4.0, 3.6), (4.0, 4.9, 2.2)]
    els = turn('t', 8, 8, prof, side=band(0, 16, 4.9, 0.4, 0, 12), top=(0, 12, 16, 16), bottom=(0, 12, 16, 16))
    for x, z, ang in ((3.6, 11.6, 22.5), (12.4, 5.0, -22.5), (11.6, 11.8, 45)):
        els.append(cube('t', (x - 0.7, 0.4, z - 0.7), (x + 0.7, 0.9, z + 0.7), (1, 13, 2, 14),
                        rotation=((x, 0.4, z), 'y', ang), skip=('down',)))
    return model({'t': tex, 'particle': tex}, els, D_PILE)


def coral_dust(ctx):
    """A low pinch of magenta grit with cyan and pink glitter hanging over it."""
    c = sprite_px(ctx)
    grit = [c(5, 10), c(6, 10), c(5, 8), c(4, 10), c(6, 6)]
    im = blank()
    gradient(im, (0, 0, 16, 16), [grit + [c(7, 4)], grit, [c(5, 10), c(2, 11)]], 95)
    tex = ctx.save_texture(ctx.name, im)
    prof = [(0.4, 1.2, 4.2), (1.2, 2.0, 2.8), (2.0, 2.6, 1.4)]
    els = turn('t', 8, 8, prof, side=band(0, 16, 3.0, 0.4, 0, 16), top=(0, 0, 16, 8), bottom=(0, 8, 16, 16))
    rng = random.Random(96)
    for i in range(12):
        ang = rng.uniform(0, 2 * math.pi)
        d = rng.uniform(2.0, 6.0)
        x, z, y = 8 + d * math.cos(ang), 8 + d * math.sin(ang), rng.uniform(3.2, 8.5)
        r = 0.35 if i % 3 else 0.5
        uv = (8, 0, 9, 1) if i % 2 else (0, 15, 1, 16)
        els.append(cube('g', (x - r, y - r, z - r), (x + r, y + r, z + r), uv,
                        rotation=((x, y, z), 'y', 45) if i % 2 else None))
    g = blank()
    fill(g, (0, 0, 16, 8), [c(7, 4), c(11, 5)], 97)
    fill(g, (0, 8, 16, 16), [c(6, 5), c(5, 6)], 98)
    gt = ctx.save_texture(ctx.name + '_glitter', g)
    return model({'t': tex, 'g': gt, 'particle': tex}, els, D_PILE)


def brewer_residue(ctx):
    """A crumbly cake of dried residue: flaky slabs piled at angles."""
    c = sprite_px(ctx)
    im = blank()
    gradient(im, (0, 0, 16, 16), [[c(6, 8), c(7, 8), c(8, 8)], [c(7, 8), c(6, 9), c(7, 9)],
                                  [c(7, 9), c(8, 9), c(7, 8)]], 101)
    tex = ctx.save_texture(ctx.name, im)
    els = []
    flakes = [((3.0, 0.4, 4.0), (11.0, 1.8, 11.5), 22.5), ((5.0, 1.6, 3.0), (12.6, 3.0, 9.0), -22.5),
              ((4.0, 2.8, 6.4), (10.0, 4.2, 12.6), 45), ((6.0, 4.0, 5.4), (10.6, 5.2, 10.0), 0),
              ((10.4, 0.4, 9.4), (13.6, 2.6, 13.0), 45), ((2.6, 0.4, 9.6), (5.6, 1.8, 13.0), -22.5),
              ((7.2, 5.0, 7.0), (9.4, 6.2, 9.2), 22.5), ((11.6, 2.6, 4.6), (13.4, 3.6, 6.8), 0)]
    for i, (frm, to, ang) in enumerate(flakes):
        mid = tuple((frm[k] + to[k]) / 2 for k in range(3))
        u = (i * 5) % 12
        els.append(cube('t', frm, to, (u, 4, u + 4, 7), {'up': (u, 0, u + 4, 4), 'down': (u, 12, u + 4, 16)},
                        rotation=(mid, 'y', ang) if ang else None))
    return model({'t': tex, 'particle': tex}, els, D_PILE)


# ---------------------------------------------------------------------------------------------------- music disc


def swap_yz(els):
    """Stand a model built lying flat (in xz) up so it faces south: y <-> z, faces and rotations follow."""
    ren = {'up': 'south', 'south': 'up', 'down': 'north', 'north': 'down'}
    for e in els:
        f, t = e['from'], e['to']
        e['from'], e['to'] = [f[0], f[2], f[1]], [t[0], t[2], t[1]]
        e['faces'] = {ren.get(k, k): v for k, v in e['faces'].items()}
        r = e.get('rotation')
        if r:
            o = r['origin']
            r['origin'] = [o[0], o[2], o[1]]
            r['axis'] = {'x': 'x', 'y': 'z', 'z': 'y'}[r['axis']]
            r['angle'] = -r['angle']
    return els


D_DISC = display(mc.DISPLAY_ITEM, gui={'rotation': [-50, 0, 0], 'translation': [0, 0, 0], 'scale': [1.0] * 3})


def music_disc_lattice(ctx):
    """A real 16-sided disc with grooves and a raised label (the sprite shows it tilted; the gui does too)."""
    c = sprite_px(ctx)
    groove = [c(2, 7), c(1, 7), c(3, 6)]
    im = blank()
    px = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 3.1:
                col = c(7, 8)  # label violet
            elif d <= 7.0:
                col = groove[0] if int(d * 1.6) % 2 else groove[1]
            else:
                col = c(0, 7)
            px[x, y] = tuple(col)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        px[x, y] = tuple(c(6, 6))  # the yellow lattice eye
    for x, y in ((6, 7), (9, 8)):
        px[x, y] = tuple(c(7, 7))
    tex = ctx.save_texture(ctx.name, im)
    els = lathe('t', 8, 8, 7.4, 7.6, 8.4, n=16, side=(0, 7, 1, 8), top=(0, 0, 16, 16), bottom=(0, 0, 16, 16))
    els += lathe('t', 8, 8, 3.0, 7.4, 8.6, n=8, side=(7, 5, 8, 6), top=(4.5, 4.5, 10.5, 10.5),
                 bottom=(4.5, 4.5, 10.5, 10.5))
    return model({'t': tex, 'particle': tex}, swap_yz(els), D_DISC)


MODELS = {
    'bottled_void_mote': lambda ctx: plain_bottle(ctx, 11),
    'first_liquid': lambda ctx: plain_bottle(ctx, 12),
    'void_tears_bottle': lambda ctx: plain_bottle(ctx, 13),
    'bottled_culture': bottled_culture,
    'sealed_first_liquid': sealed_first_liquid,
    'void_tears_bucket': void_tears_bucket,
    'void_drifter_bucket': void_drifter_bucket,
    'tideray_bucket': fish_bucket('tideray_bucket', 31, [
        ((4.6, 10.6, 4.4), (11.0, 12.0, 11.6), (6, 4)), ((3.4, 11.0, 5.8), (12.6, 11.8, 10.2), (5, 3)),
        ((9.4, 12.0, 6.0), (10.4, 12.6, 6.8), (8, 3)), ((9.4, 12.0, 9.2), (10.4, 12.6, 10.0), (8, 3))]),
    'bellfish_bucket': fish_bucket('bellfish_bucket', 41, [
        ((5.0, 10.4, 5.2), (10.8, 12.0, 10.8), (6, 5)), ((5.4, 12.0, 5.6), (10.4, 15.6, 10.4), (7, 2)),
        ((10.8, 10.8, 5.8), (11.0, 11.6, 6.6), (5, 6)), ((10.8, 10.8, 9.4), (11.0, 11.6, 10.2), (5, 6)), ((3.4, 10.6, 7.4), (5.0, 12.6, 8.6), (13, 5))]),
    'reedlance_bucket': fish_bucket('reedlance_bucket', 51, [
        ((6.6, 10.2, 6.8), (9.0, 14.6, 9.2), (7, 3)), ((7.4, 14.6, 7.6), (8.2, 18.0, 8.4), (6, 0)),
        ((9.0, 10.4, 7.6), (11.2, 14.0, 8.4), (9, 4)), ((6.8, 12.6, 6.6), (7.6, 13.4, 9.4), (6, 4))]),
    'deepwisp_bucket': fish_bucket('deepwisp_bucket', 61, [
        ((3.8, 11.8, 3.8), (12.2, 13.6, 12.2), (7, 3)), ((5.2, 13.6, 5.2), (10.8, 14.8, 10.8), (6, 1)),
        ((3.4, 11.2, 3.4), (12.6, 11.8, 12.6), (2, 5))]),
    'duskcap_stew': duskcap_stew,
    'breath_gel': breath_gel,
    'golden_chorus_fruit': lambda ctx: chorus(ctx, 75),
    'stabilised_chorus_fruit': lambda ctx: chorus(ctx, 76),
    'unstable_chorus_fruit': lambda ctx: chorus(ctx, 77),
    'driftberries': driftberries,
    'moth_dust': moth_dust,
    'coral_dust': coral_dust,
    'brewer_residue': brewer_residue,
    'music_disc_lattice': music_disc_lattice,
    'grazer_flank': flank,
    'cooked_grazer_flank': flank,
    'drifter_fillet': fillet,
    'cooked_drifter_fillet': fillet,
    'grazer_stew': grazer_stew,
    'driftberry_jelly': driftberry_jelly,
    'seared_grazer_flank': seared_grazer_flank,
    'breath_glazed_grazer': breath_glazed_grazer,
    'breath_glazed_grazer_block': breath_glazed_grazer_block,
}
