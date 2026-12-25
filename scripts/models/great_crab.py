"""The Great Crab (2026-12-25): the surface's summoned boss. A hermit crab as large as a house, in the skull of a dragon built of Bone
Blocks. Under it a slate-dark body with bone-pale tips, star-gold eyes on stalks with lids of their own (most of its face is in
those), one claw as large as a cow and one small, and a soft pale tail that it never lets anyone see.

The house comes to bits as it is beaten: the `piece_*` bones, in the order GreatCrab.PIECES names them, are hidden one by one.
Clips are written by great_crab_anims.py (run it after this script). Run from the repo root:
python3 scripts/models/great_crab.py && python3 scripts/models/great_crab_anims.py
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Material, Model, hexc, mix, where

m = Model('great_crab', bounds=(12, 9, 3))


def whole(c):
    return tuple(int(v) for v in c)


def slate(dark=0.0, seed=0, knobs=0.02):
    """Its own shell: slate, lit from above, plated in broad bands with a pale worn rim, a pale knob here and there."""
    lo, mid, hi, rim = hexc('20242f'), hexc('3a4152'), hexc('566078'), hexc('8b93a4')

    def fn(face, x, y, w, h, rng):
        u, v, d = where(face, x, y, w, h)
        t = 0.62 * v + (0.38 if face == 'up' else 0.0) - (0.35 if face == 'down' else 0.0) - dark
        t += 0.16 * (((x // 3) * 7 + (y // 3) * 13 + seed * 5) % 5 / 4 - 0.5) + rng.uniform(-0.05, 0.05)
        c = mix(lo, mid, max(0, min(1, t * 1.6))) if t < 0.62 else mix(mid, hi, min(1, (t - 0.62) * 2))
        edge = min(x, w - 1 - x, y, h - 1 - y)
        if edge == 0 and w > 4 and h > 4:
            c = mix(c, rim, 0.42) if face == 'up' or y == 0 else mix(c, lo, 0.45)
        elif edge == 1 and w > 10 and h > 10:
            c = mix(c, lo, 0.28)
        if rng.random() < knobs and edge > 1:
            c = mix(c, rim, 0.6)
        return c
    return Material(mid, fn=fn, seed=seed)


def tip(seed=0, share=1.0):
    """Claw tips and points: bone pale, dark toward the root."""
    a, b, c0 = hexc('efe9d2'), hexc('c9c1a0'), hexc('49526a')

    def fn(face, x, y, w, h, rng):
        u, v, d = where(face, x, y, w, h)
        t = (1 - d) if face != 'north' else 1.0
        c = mix(b, a, v) if t > 1 - share else mix(c0, b, max(0, t / max(0.01, 1 - share)))
        if (x + y * 2 + seed) % 7 == 0:
            c = mix(c, hexc('9d9576'), 0.35)
        return mix(c, hexc('7b7458'), 0.3) if face == 'down' else c
    return Material(a, fn=fn, seed=seed)


def claw(seed=0):
    """The great claw's palm: slate behind, pale and pitted in front, with rows of worn knobs."""
    back, front, pit = hexc('3f475b'), hexc('cfc8ab'), hexc('8d8568')

    def fn(face, x, y, w, h, rng):
        u, v, d = where(face, x, y, w, h)
        if face == 'south':
            d = 1.0
        s = max(0, min(1, (0.62 - d) * 2.2 + 0.2 * (((x // 2) * 5 + (y // 2) * 3) % 5 / 4 - 0.5)))
        c = mix(back, front, round(s * 5) / 5)
        c = mix(c, hexc('ffffff'), 0.10) if face == 'up' else mix(c, hexc('14161e'), 0.42 if face == 'down' else 0.22 * (1 - v))
        if x % 6 == 3 and y % 5 == 2 and 1 < x < w - 2:
            c = mix(c, hexc('f4efdc') if s > 0.5 else hexc('6f7a90'), 0.7)
        elif x % 6 == 3 and y % 5 == 3:
            c = mix(c, pit, 0.5)
        if min(x, w - 1 - x, y, h - 1 - y) == 0:
            c = mix(c, hexc('20242f'), 0.3)
        return mix(c, hexc('ffffff'), rng.uniform(0, 0.05))
    return Material(front, fn=fn, seed=seed)


SLATE, SLATE_2, SLATE_D, SLATE_L = slate(), slate(seed=3), slate(0.32, 1), slate(0.05, 2, 0.05)
JOINT = Material(hexc('6f7a90'), var=7, blot=6, edge=0.2, stripes=(hexc('535d72'), 3, 'v'))
SOFT = Material(hexc('c8a3b4'), var=5, blot=8, edge=0.1, top=1.08, bottom=0.82, stripes=(hexc('ab8799'), 5, 'v'))
SOFT_2 = Material(hexc('d6b4c2'), var=5, blot=8, edge=0.1, top=1.08, bottom=0.82, stripes=(hexc('b594a4'), 4, 'v'))
MOUTH = Material(hexc('14151d'), var=3, edge=0.0)
DARK = Material(hexc('12141b'), var=2, edge=0.0)
LID = slate(-0.1, 5, 0)


def eye_px(face, x, y, w, h, *_):
    """Star-gold, with a flat dark pupil like a goat's to the front."""
    if face == 'north' and y in (h // 2 - 1, h // 2) and 1 <= x <= w - 2:
        return hexc('17130a')
    k = y / max(1, h - 1) if face not in ('up', 'down') else (0.0 if face == 'up' else 1.0)
    return mix(hexc('fff3bf'), hexc('c9922c'), k)


def eye_glow(face, x, y, w, h):
    c = eye_px(face, x, y, w, h)
    return None if c[0] < 40 else whole(c)


EYE = Material(hexc('f0d27a'), fn=eye_px, glow_fn=eye_glow)

# ---- Bone Block, texel for texel in the manner of the game's: fluted sides with dark splits, ringed ends
BONE = [hexc(c) for c in ('f3efdf', 'e5e1cf', 'd6d1ba', 'bfb998', '9c9576', '6e6850')]


def bone(axis='y', seed=0, worn=0.0):
    """Bone Blocks laid along `axis`: 16 texels each, the seams between them showing."""
    ends = {'y': ('up', 'down'), 'x': ('east', 'west'), 'z': ('north', 'south')}[axis]

    def fn(face, x, y, w, h, rng):
        bx, by = x // 16, y // 16
        tx, ty = x % 16, y % 16
        k = {'up': 1.0, 'down': 0.62}.get(face, 0.93 - 0.13 * (y / max(1, h - 1)) - (0.05 if face in ('east', 'west') else 0))
        if face in ends:
            r = min(tx, ty, 15 - tx, 15 - ty)
            c = BONE[(3, 1, 2, 1, 0, 2, 3, 4)[r]]
        else:
            a, b = (ty, tx) if (axis == 'x' or axis == 'z' and face in ('east', 'west')) else (tx, ty)
            c = BONE[(2, 1, 0, 1, 2, 1, 1, 0, 1, 2, 1, 0, 1, 1, 2, 3)[a]]
            split = (bx * 7 + by * 11 + seed * 3 + a * 5) % 23
            if a in (3, 8, 12) and split < 12 and split <= b < split + 3 + (a % 3):
                c = BONE[5] if (b - split) in (1, 2) else BONE[4]
            if b == 0:
                c = mix(c, BONE[4], 0.6)
        if rng.random() < 0.03 + worn:
            c = mix(c, BONE[4], 0.6)
        if min(x, w - 1 - x, y, h - 1 - y) == 0:
            c = mix(c, BONE[4], 0.35)
        return tuple(int(v * k) for v in c[:3]) + (255,)
    return Material(BONE[1], fn=fn, seed=seed)


def socket_px(face, x, y, w, h, *_):
    """The hollow of an eye: black, with the last of an abyss light low in it."""
    dx, dy = abs(x + 0.5 - w / 2) / (w / 2), abs(y + 0.5 - h * 0.62) / (h * 0.62)
    k = max(0.0, 1 - (dx * dx * 2.2 + dy * dy * 2.6))
    return whole(mix(hexc('0d1a20'), hexc('3fe6d2'), round(k * 5) / 5))


def socket_glow(face, x, y, w, h):
    c = socket_px(face, x, y, w, h)
    return c if c[1] > 60 else None


SOCKET = Material(hexc('0d1a20'), fn=socket_px, glow_fn=socket_glow)

root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 30, -6))

# ---- the carapace: a broad shield, stepped up to a ridge, with a frill of points round its front
body.box((0, 31, -8), (46, 13, 34), SLATE)
body.box((0, 39.5, -7), (36, 6, 28), SLATE_2)
body.box((0, 43.5, -6), (22, 4, 22), SLATE_L)
body.box((0, 23, -7), (36, 6, 30), SLATE_D)
body.box((0, 33, -26), (34, 9, 6), SLATE_2)
for sx in (1, -1):
    body.box((sx * 25, 31, -10), (8, 8, 24), SLATE_L, rotation=(0, 0, -sx * 14))
    for i, (x, z, r) in enumerate(((13, -30, 8), (20, -27, 26), (27.5, -21, 48), (30, -10, 70))):
        body.box((sx * x, 34 - i, z), (4, 4, 9), tip(i, 0.55), rotation=(-6, sx * -r, 0))
for i in range(3):
    body.box((0, 46.5 - i * 0.6, -13 + i * 8), (6, 5, 5), tip(i + 4, 0.8), rotation=(18, 0, 0))

# ---- the face
head = m.bone('head', body, pivot=(0, 29, -28))
head.box((0, 28, -30), (24, 12, 8), SLATE)
head.box((0, 34.5, -32), (7, 4, 8), tip(9, 0.6), rotation=(8, 0, 0))
head.box((0, 24.5, -33.5), (12, 8, 2), MOUTH)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    p = m.bone(f'jaw_{s}', head, pivot=(sx * 8, 26, -33))                    # the two doors of its mouth
    p.box((sx * 4.2, 24, -35), (7.6, 10, 3), SLATE_L)
    p.box((sx * 2.4, 18.6, -35.4), (3.4, 4, 2.6), tip(2, 1))
    f = m.bone(f'palp_{s}', head, pivot=(sx * 10.5, 26, -33))
    f.box((sx * 10.5, 21, -34.5), (3, 11, 3), JOINT)
    f.box((sx * 10.0, 15.5, -35.5), (2.4, 3, 2.4), SOFT)
    st = m.bone(f'stalk_{s}', head, pivot=(sx * 8, 34, -30), rotation=(6, 0, sx * 38))
    st.box((sx * 8, 40, -30), (6, 15, 6), JOINT)
    st2 = m.bone(f'stalk_{s}_2', st, pivot=(sx * 8, 46, -30), rotation=(0, 0, -sx * 28))
    st2.box((sx * 8, 51, -30), (5, 13, 5), JOINT)
    e = m.bone('eye_left' if sx > 0 else 'eye_right', st2, pivot=(sx * 8, 61, -30))
    e.box((sx * 8, 62.5, -30.5), (11, 11, 11), EYE)
    l = m.bone(f'lid_{s}', st2, pivot=(sx * 8, 62.5, -26))                    # tips forward over the eye
    l.box((sx * 8, 68.2, -29.4), (12.6, 3.4, 13.4), LID)
    l.box((sx * 8, 62.5, -23.6), (12.6, 10, 2.4), LID)
    a = m.bone(f'antenna_{s}', head, pivot=(sx * 11, 32, -33), rotation=(-26, -sx * 30, 0))
    a.box((sx * 11, 32, -43), (1.8, 1.8, 20), JOINT)
    a2 = m.bone(f'antenna_{s}_tip', a, pivot=(sx * 11, 32, -53), rotation=(18, -sx * 12, 0))
    a2.box((sx * 11, 32, -63), (1.2, 1.2, 20), tip(1, 0.9))

# ---- the soft tail, coiled up into the house
tail = m.bone('tail', body, pivot=(0, 31, 7))
tail.box((0, 31, 15), (28, 20, 18), SOFT)
tail_2 = m.bone('tail_2', tail, pivot=(0, 32, 22), rotation=(-16, 10, 0))
tail_2.box((0, 32, 30), (21, 16, 17), SOFT_2)
tail_3 = m.bone('tail_3', tail_2, pivot=(0, 33, 37), rotation=(-26, 18, 0))
tail_3.box((0, 33, 43), (13, 11, 13), SOFT)
tail_3.box((1, 34, 51), (7, 7, 6), SOFT_2)

# ---- the claws: the right one great, the left one small
for sx, k in ((-1, 1.0), (1, 0.6)):
    s = 'l' if sx > 0 else 'r'
    arm = m.bone(f'arm_{s}', body, pivot=(sx * 19, 27, -20), rotation=(0, -sx * 58, 0))
    w = 11 * (0.45 + 0.55 * k)
    arm.box((sx * 19, 26, -29), (w, w, 20), SLATE_D)
    arm.box((sx * 19, 26 + w * 0.5, -31), (w * 0.7, 3, 12), SLATE_L)
    fore = m.bone(f'fore_{s}', arm, pivot=(sx * 19, 26, -38), rotation=(0, sx * 24, 0))
    fore.box((sx * 19, 26, -44), (w * 0.9, w * 0.95, 13), JOINT)
    c = m.bone(f'claw_{s}', fore, pivot=(sx * 19, 26, -50), rotation=(0, sx * 46, 0))
    z = -50
    c.box((sx * 19, 26, z - 15 * k), (22 * k, 26 * k, 28 * k), claw(1))                              # the palm
    c.box((sx * 19 - sx * 2 * k, 26 + 14 * k, z - 13 * k), (15 * k, 5 * k, 20 * k), claw(2))
    c.box((sx * 19, 26 - 14 * k, z - 13 * k), (16 * k, 5 * k, 20 * k), slate(0.2, 7))
    c.box((sx * 19, 26 - 6 * k, z - 37 * k), (12 * k, 13 * k, 20 * k), claw(3))                      # the fixed finger, and its teeth
    c.box((sx * 19, 26 - 6 * k, z - 51 * k), (8 * k, 9 * k, 10 * k), tip(3, 1))
    for i in range(3):
        c.box((sx * 19, 26 + 2 * k, z - (33 + i * 6) * k), (5 * k, 5 * k, 3.6 * k), tip(i, 1))
    if k == 1:
        for i in range(3):
            c.box((sx * 31, 32 - i * 7, z - 9 - i * 4), (6, 5, 5), tip(i, 1), rotation=(0, 0, sx * 12))
    f = m.bone(f'finger_{s}', c, pivot=(sx * 19, 26 + 9 * k, z - 26 * k))
    f.box((sx * 19, 26 + 10 * k, z - 37 * k), (13 * k, 11 * k, 24 * k), claw(4))
    f.box((sx * 19, 26 + 7.5 * k, z - 53 * k), (8.4 * k, 9 * k, 11 * k), tip(4, 1), rotation=(10, 0, 0))
    for i in range(3):
        f.box((sx * 19, 26 + 3.6 * k, z - (32 + i * 6) * k), (4.4 * k, 4 * k, 3.4 * k), tip(i + 1, 1))

# ---- the legs: a knee held high, the shin down to a pale point
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    for i, z in enumerate((-15, -4, 7)):
        yaw = (1 - i) * 20
        lg = m.bone(f'leg_{i}_{s}', body, pivot=(sx * 18, 26, z), rotation=(0, sx * yaw, 0))
        lg.box((sx * 32, 32, z), (32, 9, 9), SLATE_D, rotation=(0, 0, sx * 24), pivot=(sx * 32, 32, z))
        lg.box((sx * 34, 37, z), (22, 3, 6), SLATE_L, rotation=(0, 0, sx * 24), pivot=(sx * 34, 37, z))
        sh = m.bone(f'shin_{i}_{s}', lg, pivot=(sx * 46, 37, z))
        sh.box((sx * 49, 4, z), (4.6, 8, 4.6), tip(i, 1))                      # first: its outer end is the foot
        sh.box((sx * 48, 30, z), (9, 18, 9), SLATE)
        sh.box((sx * 48.6, 15, z), (7, 16, 7), SLATE_D)
        sh.box((sx * 52.6, 27, z), (3.4, 5, 3.4), tip(i + 2, 1), rotation=(0, 0, -sx * 30))

# ---- the house: a dragon's skull of Bone Blocks, its snout over the crab's own brow
shell = m.bone('shell', root, pivot=(0, 40, 26), rotation=(-11, 0, 0))
house = m.bone('house', shell, pivot=(0, 40, 26))
house.box((0, 62, 40), (56, 40, 58), DARK)                                    # the dark inside
house.box((0, 87, 40), (64, 12, 64), bone('z', 1))
for sx in (1, -1):
    house.box((sx * 35, 64, 46), (12, 42, 52), bone('y', 2 + sx))
house.box((0, 64, 73), (64, 42, 12), bone('y', 4))
house.box((0, 81, 8), (52, 14, 12), bone('x', 5))                              # the brow
house.box((0, 60, 9), (18, 30, 12), bone('y', 6))                              # between the eyes
for sx in (1, -1):
    house.box((sx * 20, 64, 10), (24, 20, 3), SOCKET)                          # what is left in its eyes
    house.box((sx * 21, 49, 10), (26, 10, 14), bone('x', 7))
    house.box((sx * 36, 66, 14), (10, 34, 14), bone('y', 8))
house.box((0, 60, -12), (34, 16, 34), bone('z', 9))                            # the snout
house.box((0, 69, -6), (20, 6, 26), bone('z', 10))
house.box((0, 58, -33), (28, 12, 10), bone('x', 11))
for sx in (1, -1):
    house.box((sx * 8, 62.2, -38.2), (5, 4, 1), DARK)                          # its nostrils
    for i in range(4):
        house.box((sx * 14, 48.5 - (i == 0) * 2, -34 + i * 10), (5, 9 + (i == 0) * 4, 5), tip(i, 1))
for i, (z, h) in enumerate(((22, 11), (40, 14), (58, 10))):
    house.box((0, 93 + h / 2, z), (9, h, 9), bone('y', 12 + i), rotation=(-22, 0, 0))

# the bits that come off, first to last
pc = m.bone('piece_cheek_l', house, pivot=(37, 46, 40))
pc.box((39, 41, 38), (12, 14, 38), bone('z', 20))
pc.box((40, 32, 28), (9, 9, 12), bone('y', 21))
for sx, order in ((1, 'l'), (-1, 'r')):
    hn = m.bone(f'piece_horn_{order}', house, pivot=(sx * 30, 88, 56))
    y, z = 88, 54                                                             # each length grows out of the end of the last
    for n, (w, ln, up) in enumerate(((15, 24, 14), (11.4, 20, 34), (8, 18, 54), (4.8, 14, 68))):
        dy, dz = math.sin(math.radians(up)) * ln * 0.5, math.cos(math.radians(up)) * ln * 0.5
        hn.box((sx * (32 + n * 2.5), y + dy, z + dz), (w, w, ln + 3), bone('z', 23 + n) if n < 3 else tip(5, 1), rotation=(up, sx * 9, 0))
        y, z = y + dy * 2, z + dz * 2
pc = m.bone('piece_cheek_r', house, pivot=(-37, 46, 40))
pc.box((-39, 41, 38), (12, 14, 38), bone('z', 22))
pc.box((-40, 32, 28), (9, 9, 12), bone('y', 25))
crown = m.bone('piece_crown', house, pivot=(16, 88, 44))
crown.box((17, 96, 44), (26, 8, 40), bone('x', 26))
crown.box((-18, 95.5, 34), (22, 7, 30), bone('x', 27))

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))
m.write()
