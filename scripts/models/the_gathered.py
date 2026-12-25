"""The Gathered (2026-12-25): the deep's summoned boss. Seven of the First who faded in the same ring and set into one another: a stooped
body of sculk on four long arms with their elbows higher than its back, two more arms folded over it, no legs, and seven faces, no two
at the same height. It hears; it does not see. What light it has is behind its ribs.

The faces go out and drop off as it is beaten: the `face_*` bones, in the order TheGathered.FACES names them. Each has a `jaw_*`.
Clips are written by the_gathered_anims.py (run it after this script). Run from the repo root:
python3 scripts/models/the_gathered.py && python3 scripts/models/the_gathered_anims.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Material, Model, hexc, mix, where

m = Model('the_gathered', bounds=(14, 10, 3))
GLOW, GLOW_HI, GLOW_LO = hexc('3fe6d2'), hexc('c9fff4'), hexc('14756f')


def whole(c):
    return tuple(int(v) for v in c)


def _spot(face, x, y, seed, one_in):
    """A sculk speck here? 0 none, 1 dim, 2 lit. The same for the texture and for its glow."""
    h = (x * 73856093 ^ y * 19349663 ^ (seed * 83492791 + sum(map(ord, face)) * 2654435)) & 0xFFFFFF
    h = (h ^ h >> 11) * 48271 & 0xFFFFFF
    return 2 if h % (one_in * 4) == 0 else 1 if h % one_in == 0 else 0


def flesh(seed=0, dark=0.0, one_in=34, fibre=None):
    """Sculk grown into limbs: near black, matted along its length (fibre 'x' or 'y'), lit specks in it."""
    lo, mid, hi = hexc('060d12'), hexc('0d1d25'), hexc('17343d')

    def fn(face, x, y, w, h, rng):
        u, v, d = where(face, x, y, w, h)
        t = 0.45 * v + (0.35 if face == 'up' else 0) - (0.25 if face == 'down' else 0) - dark + 0.12
        a = x if fibre == 'y' else y if fibre == 'x' else x // 2 + y // 3
        t += (0.22, -0.12, 0.05, -0.2, 0.14)[(a * 3 + seed) % 5] * 0.8 + rng.uniform(-0.04, 0.04)
        c = mix(lo, mid, max(0, min(1, t * 2))) if t < 0.5 else mix(mid, hi, min(1, (t - 0.5) * 2))
        k = _spot(face, x, y, seed, one_in)
        return mix(c, hexc('1f6f74'), 0.75) if k == 1 else GLOW if k == 2 else c

    def glow(face, x, y, w, h):
        return whole(GLOW) if _spot(face, x, y, seed, one_in) == 2 else None
    return Material(mid, fn=fn, glow_fn=glow, seed=seed)


def seam(axis='y'):
    """The light under the skin: a line of it, brightest in the middle."""
    def fn(face, x, y, w, h, *_):
        n, a = (h, y) if axis == 'y' else (w, x)
        k = 1 - abs((a + 0.5) / n * 2 - 1)
        return mix(GLOW_LO, GLOW, min(1, k * 2.4)) if (a * 5) % 7 else mix(GLOW, GLOW_HI, k)
    return Material(GLOW, fn=fn, glow_fn=lambda *a: whole(fn(*a)))


def _gone(x, y, w, h, side, seed):
    """How far the sculk has eaten into this texel of a mask: from one side and from below, in steps."""
    u = (x + 0.5) / w if side > 0 else 1 - (x + 0.5) / w
    n = (((x // 2) * 5 + (y // 2) * 11 + seed * 7) % 6) / 5 - 0.5
    return u * 1.15 + 0.10 * (y / h) + 0.34 * n - 0.86


def mask(side, seed, eyes=(), blank=0.0):
    """One of the First's masks: bone pale, worn along its edges, sculk grown over one side; eyes are (x, y, w, h) texels on its front."""
    a, b, c0 = hexc('ece4c9'), hexc('cdc3a2'), hexc('8f876c')

    def eye(face, x, y):
        return face == 'north' and any(ex <= x < ex + ew and ey <= y < ey + eh for ex, ey, ew, eh in eyes)

    def rim(face, x, y):
        return face == 'north' and any(ex - 1 <= x < ex + ew + 1 and ey - 1 <= y < ey + eh + 1 for ex, ey, ew, eh in eyes)

    def fn(face, x, y, w, h, rng):
        if eye(face, x, y):
            return GLOW_HI
        if rim(face, x, y):
            return hexc('0a1418')
        u, v, d = where(face, x, y, w, h)
        g = _gone(x, y, w, h, side, seed) if face in ('north', 'up', 'down') else (0.4 if (face == 'east') == (side > 0) else -0.5)
        if g > 0:
            return GLOW if _spot(face, x, y, seed, 12) == 2 else mix(hexc('0c1b22'), hexc('1b4a50'), min(1, max(0, 0.5 - g)) * 1.5)
        c = mix(b, a, v) if face != 'down' else c0
        if (y + seed) % 7 == 0:
            c = mix(c, c0, 0.32)                                                # the grain of it
        if min(x, w - 1 - x) == 0 or y in (0, h - 1):
            c = mix(c, c0, 0.55)
        if (x * 5 + y * 3 + seed) % 17 == 0:
            c = mix(c, c0, 0.4)
        return mix(c, hexc('0d1d25'), blank)

    def glow(face, x, y, w, h):
        if eye(face, x, y):
            return whole(GLOW_HI)
        if rim(face, x, y):
            return None
        g = _gone(x, y, w, h, side, seed) if face == 'north' else 0
        return whole(GLOW) if g > 0 and _spot(face, x, y, seed, 12) == 2 else None
    return Material(a, fn=fn, glow_fn=glow, seed=seed)


def crest(seed=0):
    """The pale points over a mask, dark at the root."""
    def fn(face, x, y, w, h, rng):
        u, v, d = where(face, x, y, w, h)
        c = mix(hexc('b9ae8c'), hexc('f1ead2'), v)
        if v < 0.28:
            c = mix(hexc('0d1d25'), c, max(0, v - 0.08) / 0.2 * 0.8)
        return mix(c, hexc('8f876c'), 0.4) if (y * 3 + x + seed) % 6 == 0 else c
    return Material(hexc('e6dec2'), fn=fn, seed=seed)


def _throat(face, x, y, w, h, *_):
    k = 1 - max(abs(x + 0.5 - w / 2) / (w / 2), abs(y + 0.5 - h / 2) / (h / 2))
    return mix(hexc('051015'), GLOW, max(0.0, min(1.0, k * 1.6 - 0.15)))


THROAT = Material(GLOW, fn=_throat, glow_fn=lambda f, x, y, w, h: whole(_throat(f, x, y, w, h)) if _throat(f, x, y, w, h)[1] > 90 else None)
BODY, BODY_2, BODY_D = flesh(1), flesh(2, -0.06), flesh(3, 0.12, 40)
LIMB, LIMB_X, TIP = flesh(4, 0, 30, 'y'), flesh(5, 0, 30, 'x'), flesh(6, -0.3, 9)
CLOTH = Material(hexc('231b33'), var=5, blot=9, edge=0.1, top=1.15, bottom=0.55, stripes=(hexc('17122a'), 3, 'v'))
CLOTH_X = Material(hexc('33264a'), var=6, blot=9, edge=0.15, top=1.15, bottom=0.7, stripes=(hexc('231b33'), 4, 'h'))

root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 52, 10))

# ---- the hips it has no legs under, and what is left of what they wore
body.box((0, 48, 12), (26, 14, 18), BODY_D)
body.box((0, 54.5, 11), (30, 5, 21), CLOTH_X)
for i, (x, z, w, ln, yaw) in enumerate(((-9, 21, 11, 30, 160), (9, 21, 12, 34, 200), (-14, 12, 10, 26, 90), (14, 12, 10, 24, -90), (0, 3, 12, 20, 0))):
    v = m.bone(f'veil_{i}', body, pivot=(x, 50, z), rotation=((-14, -20, 0, 0, 10)[i], 0, (0, 0, -9, 9, 0)[i]))
    size = (w, ln * 0.55, 2) if i in (0, 1, 4) else (2, ln * 0.55, w)
    v.box((x, 50 - ln * 0.275, z), size, CLOTH if i != 4 else CLOTH_X)
    v2 = m.bone(f'veil_{i}_tip', v, pivot=(x, 50 - ln * 0.55, z))
    v2.box((x + 1, 50 - ln * 0.55 - ln * 0.22, z), (w * 0.7, ln * 0.45, 1.6) if i in (0, 1, 4) else (1.6, ln * 0.45, w * 0.7), CLOTH)
    v2.box((x - w * 0.2, 50 - ln * 0.9, z), (w * 0.3, ln * 0.3, 1.2) if i in (0, 1, 4) else (1.2, ln * 0.3, w * 0.3), CLOTH)

# ---- the chest, stooped forward over the ground; its ribs are doors with the light behind them
chest = m.bone('chest', body, pivot=(0, 55, 8), rotation=(24, 0, 0))
chest.box((0, 64, 9), (30, 24, 14), BODY)                                      # the back half
chest.box((0, 78, 5), (40, 14, 22), BODY_2)                                    # the shoulders
chest.box((0, 86.5, 7), (26, 6, 16), BODY_D)
for i in range(5):
    chest.box((0, 58 + i * 6.5, 17.5), (6, 4.6, 5), crest(i), rotation=(-16, 0, 0))      # a spine
    chest.box((0, 58 + i * 6.5, 15.9), (12, 1.6, 1.2), seam('x'))
core = m.bone('core', chest, pivot=(0, 65, 2))
core.box((0, 65, 0), (13, 17, 7), seam('y'))
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    rib = m.bone(f'rib_{s}', chest, pivot=(sx * 14, 65, 2))                     # swings open sideways
    for i in range(4):
        rib.box((sx * 8.2, 57 + i * 5.2, -5.5), (13.4 - (i % 2) * 2.5, 3.8, 3), crest(i + 3) if i in (1, 2) else BODY_2)
    rib.box((sx * 14, 65, -2), (4, 21, 8), BODY)
    chest.box((sx * 18.5, 72, -6.4), (2, 15, 1.4), seam('y'), rotation=(0, 0, sx * 18))


# ---- the faces
def face(i, parent, at, k, side, yaw=0, pitch=0, roll=0, eyes=None, horns=3, seed=0):
    """Mask i with its jaw, its hood and its crest, about its own pivot, k times the size of the First's."""
    x, y, z = at
    f = m.bone(f'face_{i}', parent, pivot=at, rotation=(pitch, yaw, roll))
    w, h = 13 * k, 15 * k
    f.box((x, y + 5 * k, z + 1.5 * k), (15 * k, 19 * k, 9 * k), BODY_D)
    f.box((x, y + 5.5 * k, z - 4.5 * k), (w, h, 4 * k), mask(side, seed, eyes or ()))
    f.box((x, y - 2.4 * k, z - 3 * k), (9 * k, 7 * k, 2.4 * k), THROAT)
    j = m.bone(f'jaw_{i}', f, pivot=(x, y - 1.6 * k, z - 1.5 * k))
    j.box((x, y - 5 * k, z - 4.4 * k), (10.4 * k, 6.6 * k, 3.8 * k), mask(side, seed + 1))
    j.box((x, y - 5.6 * k, z - 0.5 * k), (11.4 * k, 6 * k, 6 * k), BODY_D)
    for n, (dx, ln, tilt) in enumerate(((0, 17, 0), (-5.4, 11, 13), (5.4, 13, -13))[:horns]):
        f.box((x + dx * k, y + (13 + ln / 2) * k, z - 2.6 * k), (3.6 * k, ln * k, 3 * k), crest(n + seed), rotation=(-9, 0, tilt), pivot=(x + dx * k, y + 13 * k, z - 2.6 * k))
        f.box((x + dx * 1.1 * k, y + (13 + ln) * k, z - 1.2 * k), (2.4 * k, 6 * k, 2.2 * k), crest(n + 2 + seed), rotation=(-20, 0, tilt * 1.5), pivot=(x + dx * k, y + 13 * k, z - 2.6 * k))
    return f


neck = m.bone('neck', chest, pivot=(0, 86, 4), rotation=(-8, 0, 0))
neck.box((0, 93, 2), (12, 18, 11), LIMB)
neck.box((0, 93, -4), (3, 15, 1.4), seam())
neck_2 = m.bone('neck_2', neck, pivot=(0, 101, 1), rotation=(-6, 0, 9))
neck_2.box((0, 105, 0), (10, 11, 10), LIMB)
face(0, neck_2, (0, 111, -3), 1.5, 1, eyes=((3, 8, 3, 4), (12, 11, 3, 3)), seed=3)
face(1, chest, (19, 80, -7), 1.02, -1, yaw=-20, roll=-20, pitch=-6, eyes=((3, 5, 2, 2), (8, 4, 3, 3)), seed=5)
face(2, chest, (-20, 77, -7), 1.06, 1, yaw=20, roll=19, pitch=-8, eyes=((3, 4, 3, 2), (9, 6, 2, 3)), seed=8)
face(3, body, (9, 50, -2), 0.74, 1, yaw=-14, roll=-28, pitch=8, eyes=((2, 3, 2, 2), (6, 4, 2, 2)), horns=1, seed=11)
face(4, body, (-10, 46, 0), 0.68, -1, yaw=24, roll=22, pitch=12, eyes=((2, 3, 2, 2), (6, 2, 2, 2)), horns=2, seed=14)
face(5, chest, (4, 76, 20), 0.95, -1, yaw=172, roll=12, pitch=14, eyes=((3, 4, 2, 3), (8, 5, 2, 2)), seed=17)
hang = m.bone('hang', chest, pivot=(-15, 84, 10), rotation=(0, 0, 58))          # the seventh, on a neck of its own that leans out from the shoulder
hang.box((-15, 93, 10), (7, 20, 7), LIMB)
hang.box((-15, 93, 6.2), (2, 14, 1), seam())
hang_2 = m.bone('hang_2', hang, pivot=(-15, 102, 10), rotation=(0, 0, -24))
hang_2.box((-15, 107, 9), (6, 12, 6), LIMB)
face(6, hang_2, (-15, 114, 6), 0.84, 1, yaw=8, roll=-20, eyes=((2, 4, 2, 3), (7, 5, 3, 2)), horns=2, seed=20)


# ---- the four it stands on: elbows over its back, fingertips on the ground
def fingers(parent, x, y, z, n, ln, k, spread, prefix):
    """n long fingers pointing down from (x, y, z), each its own bone with a second joint."""
    for i in range(n):
        a = (i - (n - 1) / 2) * spread
        f = m.bone(f'{prefix}_f{i}', parent, pivot=(x, y, z), rotation=(math.cos(math.radians(a)) * 24, 0, math.sin(math.radians(a)) * 34))
        f.box((x, y - ln * 0.3, z), (3 * k, ln * 0.62, 3 * k), LIMB)
        g = m.bone(f'{prefix}_f{i}_tip', f, pivot=(x, y - ln * 0.6, z), rotation=(-22, 0, 0))
        g.box((x, y - ln * 0.8, z), (2.2 * k, ln * 0.46, 2.2 * k), TIP)


for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    for i, (z, sy, yaw, out, up) in enumerate(((-4, 78, 30, 34, 20), (12, 72, -34, 30, 24))):
        a = m.bone(f'prop_{i}_{s}', body, pivot=(sx * 17, sy, z), rotation=(0, sx * yaw, 0))
        ln, tilt = math.hypot(out, up), math.degrees(math.atan2(up, out))
        a.box((sx * (17 + out / 2), sy + up / 2, z), (ln + 5, 9.5, 9.5), LIMB_X, rotation=(0, 0, sx * tilt), pivot=(sx * (17 + out / 2), sy + up / 2, z))
        a.box((sx * (17 + out / 2), sy + up / 2 - 5.4, z), (ln * 0.8, 1.4, 2), seam('x'), rotation=(0, 0, sx * tilt), pivot=(sx * (17 + out / 2), sy + up / 2, z))
        ex, ey = 17 + out, sy + up
        b = m.bone(f'prop_{i}_{s}_fore', a, pivot=(sx * ex, ey, z), rotation=(0, 0, -sx * (13, 16)[i]))
        b.box((sx * (ex + 0.1), ey / 2 + 9, z), (6, ey - 18, 6), LIMB)                  # first: down to the wrist
        b.box((sx * ex, ey - 1, z), (10.5, 11, 10.5), BODY_2)
        b.box((sx * ex, ey * 0.66, z), (8.6, ey * 0.4, 8.6), LIMB)
        b.box((sx * (ex - 4.6), ey * 0.62, z), (1, ey * 0.36, 2), seam())
        h = m.bone(f'prop_{i}_{s}_hand', b, pivot=(sx * ex, 18, z), rotation=(0, 0, sx * (13, 16)[i]))
        h.box((sx * ex, 15.5, z), (9, 8, 9), BODY)
        fingers(h, sx * ex, 13, z, 4, 15, 1.1, 90, f'prop_{i}_{s}')

# ---- the two it reaches with, folded over its back while it listens
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    x = sx * 12
    a = m.bone(f'arm_{s}', chest, pivot=(x, 84, 10), rotation=(-32, 0, -sx * 40))        # up and out from the shoulder
    a.box((x, 106, 10), (10, 48, 10), LIMB)
    a.box((x - sx * 5.4, 106, 10), (1.2, 34, 2.4), seam())
    f = m.bone(f'fore_{s}', a, pivot=(x, 128, 10), rotation=(96, 0, sx * 12))            # and forward from the elbow
    f.box((x, 129, 10), (12, 11, 12), BODY_2)
    f.box((x, 151, 10), (8.4, 44, 8.4), LIMB)
    f.box((x - sx * 4.6, 151, 10), (1.2, 30, 2.2), seam())
    h = m.bone(f'hand_{s}', f, pivot=(x, 172, 10), rotation=(62, 0, 0))
    h.box((x, 177, 10), (12, 13, 6), BODY)
    h.box((x, 177, 6.8), (5, 5, 1), THROAT)
    for i, (dx, ln, tilt) in enumerate(((-4.6, 21, 9), (-1.5, 25, 3), (1.7, 24, -4), (4.7, 19, -11))):
        g = m.bone(f'hand_{s}_f{i}', h, pivot=(x + dx, 182, 10), rotation=(12, 0, tilt))
        g.box((x + dx, 182 + ln * 0.3, 10), (3, ln * 0.64, 3.2), LIMB)
        t = m.bone(f'hand_{s}_f{i}_tip', g, pivot=(x + dx, 182 + ln * 0.6, 10), rotation=(22, 0, 0))
        t.box((x + dx, 182 + ln * 0.82, 10), (2.2, ln * 0.5, 2.4), TIP)
    g = m.bone(f'hand_{s}_thumb', h, pivot=(x - sx * 6, 175, 10), rotation=(18, 0, sx * 52))
    g.box((x - sx * 6, 183, 10), (3.2, 17, 3.2), LIMB)

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))
m.write()

# ---- one of its hands by itself, up out of the ground (GatheredHand): palm up, five long fingers round whoever stands there
m = Model('gathered_hand', bounds=(3, 4, 1))
root = m.bone('root', pivot=(0, 0, 0))
root.box((0, -14, 0), (9, 28, 9), LIMB)
root.box((0, -14, -5), (2.4, 24, 1), seam())
palm = m.bone('palm', root, pivot=(0, 0, 0))
palm.box((0, 2, 0), (15, 6, 15), BODY)
palm.box((0, 5.3, 0), (7, 1, 7), THROAT)
for i in range(5):
    a = math.radians(i * 72 + 18)
    x, z = math.cos(a) * 8, math.sin(a) * 8
    turn = m.bone(f'turn_{i}', palm, pivot=(x, 3, z), rotation=(0, math.degrees(math.atan2(x, z)), 0))       # +z is outward from here
    f = m.bone(f'finger_{i}', turn, pivot=(x, 3, z), rotation=(-24, 0, 0))
    ln = (17, 20, 18, 21, 16)[i]
    f.box((x, 3 + ln * 0.45, z), (4.4, ln, 4.4), LIMB)
    f.box((x, 3 + ln * 0.45, z - 2.5), (1.2, ln * 0.6, 0.8), seam())
    g = m.bone(f'finger_{i}_tip', f, pivot=(x, 3 + ln * 0.92, z), rotation=(18, 0, 0))
    g.box((x, 3 + ln * 1.32, z), (3.2, ln * 0.85, 3.2), TIP)
a = m.anim('grab', 2.0)
a.rot('palm', (0, (0, 0, 0)), (2.0, (0, 0, 0)))
m.write()
