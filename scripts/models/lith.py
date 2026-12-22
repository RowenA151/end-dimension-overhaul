"""The Lith: a living slab of pitted end stone five blocks across that drifts its lane between islands. It is as big as a
house, so it is laid up like a cliff: three courses of broken rock round a dark heart, a cracked crust to stand on, crying
obsidian seams glowing in the clefts between the courses with a row of stone lids over them that lift as it breathes,
roots of stone hanging from its underside, and loose stones its pull drags along beneath it. What grows on or got stuck to
it is in variant bone groups (var_<variant>), of which the renderer shows only its own.

You stand at y 32 on the middle 5x5 blocks less the corners (LithPart), so only the corners rise above that.

Bones: root > body > seams*, lid_1..14, root_1..9 > root_N_tip, stone_1..8, chunk_1..6 (fall away when it crumbles),
var_*. The clips are lith_anims.py's (run it after this script)."""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Material, Model, hexc, mix

m = Model('lith', bounds=(7, 5, 1))
R = random.Random(20261222)


def rock(base, low, seed, pits=0.06, strata=0.0, dark=(138, 132, 98)):
    """End stone: soft blotches, darker pits with a lit lip under them, paler where it faces the sky and dusky below;
    strata: how strongly the old layers band its sides."""
    def fn(face, x, y, w, h, rng):
        n = math.sin(x * 0.7 + y * 1.3 + seed) * 5 + math.sin(x * 0.23 - y * 0.41 + seed * 2.1) * 8 + rng.uniform(-6, 6)
        c = base
        if face == 'down':
            c = mix(base, low, 0.9)
        elif face != 'up':
            c = mix(base, low, 0.75 * (y + 0.5) / h)
            if strata:
                c = mix(c, (150, 132, 150), strata * max(0.0, math.sin((y + 0.6 * math.sin(x * 0.35 + seed)) * 1.7 + seed)) ** 3)
        p = math.sin(x * 2.9 + seed * 3.7) * math.sin(y * 2.3 + x * 0.6 + seed)
        if p > 1 - pits * 4 or rng.random() < pits * 0.3:
            c = mix(c, dark, 0.65)
        if w > 3 and h > 3:
            if y == 0 or x == 0:
                n += 9  # the edge that catches the light
            elif y == h - 1 or x == w - 1:
                n -= 22
        return (c[0] + n, c[1] + n, c[2] + n, 255)
    return Material(base, fn=fn, seed=seed)


CRUST = [rock(c, (186, 180, 142), s, strata=0.2) for s, c in enumerate(((224, 226, 170), (216, 217, 160), (229, 230, 180), (208, 208, 156)))]
MIDDLE = [rock(c, (138, 130, 116), 10 + s, strata=0.75) for s, c in enumerate(((190, 186, 146), (178, 172, 138), (200, 196, 152), (168, 160, 134)))]
LOWER = [rock(c, (92, 84, 88), 20 + s, pits=0.09, strata=0.4) for s, c in enumerate(((146, 139, 112), (132, 124, 104), (156, 149, 118)))]
gap = Material((52, 46, 50), var=8, edge=0.1)  # the dark between the rocks


def seam_fn(face, x, y, w, h, rng):
    v = rng.uniform(-6, 6)
    k = math.sin(x * 0.9 + y * 2.0) * math.sin(x * 0.31 + 1.0)
    if k > 0.55:
        return (206, 130, 255, 255)
    if k > 0.2:
        return (124 + v, 48 + v, 200 + v, 255)
    return (40 + v, 12 + v, 72 + v, 255)


def seam_glow(face, x, y, w, h):
    k = math.sin(x * 0.9 + y * 2.0) * math.sin(x * 0.31 + 1.0)
    return (190, 110, 255, 255) if k > 0.55 else (130, 50, 210, 230) if k > 0.2 else (70, 20, 130, 150)


seam = Material(hexc('20083c'), fn=seam_fn, glow_fn=seam_glow)
tear = Material((150, 70, 230), var=14, edge=0, glow=(150, 70, 230, 220))


def front(theta, dist, along=0.0):
    """The point `dist` out from the middle on the side facing theta (0 the front, 90 its right), `along` to that side's
    left; and the way a cube turned (0, theta, 0) faces."""
    a = math.radians(theta)
    return -math.sin(a) * dist + math.cos(a) * along, -math.cos(a) * dist - math.sin(a) * along


SIDES = [(0, 40.0, 31.0), (90, 40.0, 31.0), (180, 40.0, 31.0), (270, 40.0, 31.0),
         (45, 48.6, 9.0), (135, 48.6, 9.0), (225, 48.6, 9.0), (315, 48.6, 9.0)]


def course(bone, y0, y1, inset, mats, wide, out=2.5, tilt=3.0, skip=()):
    """One course of broken rock laid round the slab between heights y0 and y1, its face `inset` in from the rim."""
    for theta, dist, half in SIDES:
        half -= inset * 0.3
        u = -half
        while u < half - 1:
            w = min(R.uniform(*wide), half - u)
            if half - u - w < wide[0] * 0.5:
                w = half - u
            mid = u + w / 2
            u += w
            if (theta, round(mid / 8)) in skip:
                continue
            deep = 8 + R.uniform(0, 3)
            lift, drop = R.uniform(0, 1.4), R.uniform(0, 1.4)
            x, z = front(theta, dist - inset + R.uniform(-0.6, out) - deep / 2, mid)
            y, h = (y0 + drop + y1 - lift) / 2, y1 - lift - y0 - drop
            bone.box((x, y, z), (w - 0.5, h, deep), R.choice(mats), pivot=(x, y, z),
                     rotation=(R.uniform(-tilt, tilt) * 0.6, theta + R.uniform(-tilt, tilt), R.uniform(-tilt, tilt) * 0.5),
                     faces=('north', 'east', 'west', 'up', 'down'))


def cross(bone, c, w, h, d, mat, cut):
    bone.box(c, (w, h, d - cut), mat)
    bone.box(c, (w - cut, h, d), mat)


root = m.bone('root')
body = m.bone('body', root, pivot=(0, 16, 0))
# ---- the slab: a dark heart, and three courses of rock round it with a cleft between each
cross(body, (0, 21, 0), 73, 15, 73, gap, 18)
cross(body, (0, 9, 0), 60, 9, 60, gap, 18)
course(body, 22.5, 30.6, 0.5, CRUST, (9, 17))
course(body, 13.0, 20.4, 1.5, MIDDLE, (7, 13), out=2.0)
course(body, 5.5, 12.6, 8.5, LOWER, (7, 12), out=3.0, tilt=5.0)
course(body, 0.5, 6.5, 17.0, LOWER, (6, 11), out=3.0, tilt=8.0)
# ---- the crust you stand on: cracked plates, a hair apart and never quite level
PITS = [(24, 24), (-24, -24), (-24, 24), (24, -24)]
cells = {(i, j) for i in range(-4, 4) for j in range(-4, 4)}
while cells:
    i, j = min(cells)
    ni = 2 if R.random() < 0.45 and (i + 1, j) in cells else 1
    nj = 2 if R.random() < 0.45 and all((i + a, j + 1) in cells for a in range(ni)) else 1
    cells -= {(i + a, j + b) for a in range(ni) for b in range(nj)}
    x0, z0, x1, z1 = i * 9.4, j * 9.4, (i + ni) * 9.4, (j + nj) * 9.4
    cx, cz = (x0 + x1) / 2, (z0 + z1) / 2
    if abs(cx) + abs(cz) > 58:
        continue
    sink = any(math.hypot(cx - a, cz - b) < 7 for a, b in PITS)
    top = 29.4 if sink else 30.5 + R.uniform(0, 0.75)
    body.box((cx, top - 1.5, cz), (x1 - x0 - R.uniform(0.5, 1.1), 3, z1 - z0 - R.uniform(0.5, 1.1)), R.choice(CRUST[:3]), pivot=(cx, top, cz),
             rotation=(R.uniform(-0.8, 0.8), R.uniform(-2.5, 2.5), R.uniform(-0.8, 0.8)), faces=('north', 'south', 'east', 'west', 'up'))
for k in range(26):  # grit in the cracks and heaped against the pits
    a = R.uniform(0, 360)
    if k < 16:
        px, pz = PITS[k % 4]
        x, z = px + 6.2 * math.cos(math.radians(a)), pz + 6.2 * math.sin(math.radians(a))
    else:
        d = R.uniform(12, 34)
        x, z = d * math.cos(math.radians(a)), d * math.sin(math.radians(a))
    s = R.uniform(1.6, 3.4)
    body.box((x, 31.0, z), (s, s * 0.7, s * R.uniform(0.7, 1.3)), R.choice(CRUST), rotation=(R.uniform(-14, 14), a, R.uniform(-14, 14)), pivot=(x, 31, z))
for theta in (45, 135, 225, 315):  # the corners, where nobody stands: the last of the cliff it broke from
    for k in range(4):
        along, dist = (k - 1.5) * 4.6, R.uniform(41, 46)
        x, z = front(theta, dist, along)
        h = R.uniform(5, 11) if k in (1, 2) else R.uniform(3, 6)
        body.box((x, 29 + h / 2, z), (R.uniform(4.5, 6.5), h, R.uniform(5, 8)), R.choice(CRUST), pivot=(x, 29, z),
                 rotation=(R.uniform(-9, 4), theta + R.uniform(-14, 14), R.uniform(-8, 8)))
# ---- clefts: each height of seam is its own bone, pivoted on it, so a seam opens where it is (lith_anims.py drives
# them as one)
seams = m.bone('seams', body, pivot=(0, 21.4, 0))
for z in (-37.6, 37.6):
    seams.box((0, 21.4, z), (60, 1.8, 1.2), seam)
seams_side = m.bone('seams_side', body, pivot=(0, 21.4, 0))
for x in (-37.6, 37.6):
    seams_side.box((x, 21.4, 0), (1.2, 1.8, 60), seam)
brow = m.bone('seams_brow', body, pivot=(0, 12.8, 0))
for theta in (0, 90, 180, 270):
    x, z = front(theta, 33)
    brow.box((x, 12.8, z), (54, 1.2, 1), seam, rotation=(0, theta, 0), pivot=(x, 12.8, z), faces=('north',))
crown = m.bone('seams_crown', body, pivot=(0, 6.4, 0))
for theta in (0, 90, 180, 270):
    x, z = front(theta, 27)
    crown.box((x, 6.4, z), (40, 1.0, 1), seam, rotation=(0, theta, 0), pivot=(x, 6.4, z), faces=('north',))

# ---- lids: slabs of crust hinged over the upper seam. In its own frame each one faces the front, so -X lifts it.
LIDS = [(theta, along) for theta in (0, 90, 180, 270) for along in (-20, 0.5, 20.5)] + [(45, 0), (225, 0)]
for i, (theta, along) in enumerate(LIDS):
    dist = 41.6 if theta % 90 == 0 else 49.4
    x, z = front(theta, dist, along)
    b = m.bone(f'lid_{i + 1}', body, pivot=(x, 24.4, z), rotation=(0, theta, 0))
    w = 15 if theta % 90 == 0 else 12
    for k, (dx, ww, hh) in enumerate(((-w * 0.34, w * 0.31, 4.4), (0, w * 0.35, 5.6), (w * 0.34, w * 0.3, 3.9))):
        hh += R.uniform(-0.4, 0.4)
        b.box((x + dx, 24.6 - hh / 2, z - 0.9 - 0.4 * (k == 1)), (ww, hh, 1.8), R.choice(CRUST), rotation=(0, 0, R.uniform(-3, 3)), pivot=(x + dx, 24.4, z))
        b.box((x + dx + R.uniform(-1, 1), 24.8 - hh, z - 1.1), (ww * 0.6, 1.1, 1.3), R.choice(MIDDLE))
    b.box((x, 24.9, z - 0.7), (w * 0.8, 1.3, 2.4), R.choice(CRUST))

# ---- roots of stone under it, each a stack that tapers, its tip a joint of its own; crying obsidian runs down three
ROOTS = [(0, 0, 15, 11), (17, 8, 10, 8.5), (-16, 11, 12, 9), (-13, -15, 9, 8), (13, -14, 12, 9), (2, 21, 8, 7), (-26, -2, 7, 7), (27, -5, 7, 6.5), (0, -25, 6, 6.5)]
for i, (x, z, L, s) in enumerate(ROOTS):
    b = m.bone(f'root_{i + 1}', body, pivot=(x, 3, z))
    y = 4.0
    for k, f in enumerate((1.0, 0.8, 0.62)):
        h = L * (0.42, 0.36, 0.32)[k]
        b.box((x + R.uniform(-0.8, 0.8), y - h / 2, z + R.uniform(-0.8, 0.8)), (s * f, h + 0.6, s * f * R.uniform(0.85, 1.1)), R.choice(LOWER),
              rotation=(R.uniform(-5, 5), R.uniform(0, 90), R.uniform(-5, 5)), pivot=(x, y, z))
        y -= h
    for k in range(2):
        a = R.uniform(0, 6.28)
        b.box((x + s * 0.55 * math.cos(a), 1.5 - 2 * k, z + s * 0.55 * math.sin(a)), (s * 0.4, L * 0.4, s * 0.4), R.choice(LOWER), rotation=(R.uniform(-9, 9), 30 * k, R.uniform(-9, 9)))
    t = m.bone(f'root_{i + 1}_tip', b, pivot=(x, y, z))
    t.box((x, y - L * 0.16, z), (s * 0.44, L * 0.36, s * 0.44), R.choice(LOWER), rotation=(0, 45, 0), pivot=(x, y, z))
    t.box((x, y - L * 0.42, z), (s * 0.26, L * 0.3, s * 0.26), LOWER[1])
    if i in (0, 2, 4):
        b.box((x, 0.5 - L * 0.3, z - s * 0.5), (1.4, L * 0.8, 1.2), seam)
        t.box((x, y - L * 0.57 - 0.6, z), (1.3, 1.5, 1.3), tear)

# ---- loose stones it drags along beneath it, held by nothing you can see
STONES = [(-30, -6, -24, 5), (28, -9, -20, 6), (34, -2, 14, 4), (-34, -8, 12, 5.5), (9, -17, 27, 4.5), (-10, -19, -8, 4), (17, -15, 3, 3.4), (-22, -14, 27, 3.6)]
for i, (x, y, z, s) in enumerate(STONES):
    b = m.bone(f'stone_{i + 1}', body, pivot=(x, y, z))
    b.box((x, y, z), (s, s * 0.8, s * 0.9), R.choice(LOWER), rotation=(R.uniform(-30, 30), R.uniform(0, 90), R.uniform(-30, 30)), pivot=(x, y, z))
    b.box((x + s * 0.4, y + s * 0.25, z), (s * 0.6, s * 0.6, s * 0.7), R.choice(MIDDLE), rotation=(R.uniform(-30, 30), R.uniform(0, 90), 10), pivot=(x, y, z))
    if i % 2:
        b.box((x - s * 0.3, y - s * 0.3, z + s * 0.2), (s * 0.5, s * 0.4, s * 0.5), R.choice(LOWER), rotation=(20, 40, 0), pivot=(x, y, z))

# ---- rim chunks that fall away when it crumbles (part of its outline until then)
CHUNKS = [((-31, 26, -31), (12, 6, 12)), ((30, 25, 26), (14, 8, 12)), ((-34, 15, 22), (10, 12, 16)),
          ((33, 16, -18), (10, 10, 18)), ((-6, 25, 34), (18, 6, 10)), ((12, 6, -26), (14, 8, 10))]
for i, (c, s) in enumerate(CHUNKS):
    b = m.bone(f'chunk_{i + 1}', body, pivot=c)
    mats = CRUST if c[1] > 20 else MIDDLE if c[1] > 12 else LOWER
    d = math.hypot(c[0], c[2])
    ox, oz = c[0] / d * 4.0, c[2] / d * 4.0  # proud of the rock behind them
    yaw = math.degrees(math.atan2(-c[0], -c[2]))
    b.box((c[0] + ox, c[1], c[2] + oz), [v * 0.8 for v in s], R.choice(mats), rotation=(4, yaw * 0.12, -5), pivot=c)
    for k in range(4):
        q = [c[0] + ox * 1.3 + R.uniform(-0.45, 0.45) * s[0], c[1] + R.uniform(-0.4, 0.45) * s[1], c[2] + oz * 1.3 + R.uniform(-0.45, 0.45) * s[2]]
        b.box(q, [v * R.uniform(0.3, 0.5) for v in s], R.choice(mats), rotation=(R.uniform(-15, 15), R.uniform(-40, 40), R.uniform(-15, 15)), pivot=q)

# ---------------------------------------------------------------- variants
chorus = Material(hexc('8a5f8a'), var=10, edge=0.3, specks=((hexc('5e3d5e'), 0.1),))
chorus_joint = Material(hexc('74507a'), var=8, edge=0.3)
chorus_flower = Material(hexc('d3b0d8'), var=10, edge=0.3, specks=((hexc('9a72a3'), 0.15),))
amethyst = Material(hexc('a77fe0'), var=12, edge=0.3, specks=((hexc('e8d2ff'), 0.1), (hexc('7a52b8'), 0.1)),
                    glow_fn=lambda face, x, y, w, h: (150, 110, 220, int(110 * (1 - y / h))) if face not in ('up', 'down') else None)
amethyst_base = Material(hexc('6e4aa0'), var=10, edge=0.2)
pool = Material(hexc('1d0636'), var=6, edge=0.0, specks=((hexc('9b3cff'), 0.12), (hexc('5c1aa8'), 0.15)), glow=(120, 40, 220, 255))
rim = Material(hexc('1c1229'), var=9, edge=0.25, specks=((hexc('4a1a7a'), 0.12),))
tendril = Material(hexc('1f4b55'), var=12, edge=0.2, specks=((hexc('49a7a8'), 0.08),))
tendril_tip = Material(hexc('5fd8cc'), var=10, edge=0.1, glow=(90, 220, 200, 255))


def carved_fn(face, x, y, w, h, rng):
    # end stone bricks with First glyph lines worn into them
    line = (y % 6 == 5) or ((x + (y // 6) * 4) % 9 == 8)
    glyph = (y % 6 in (2, 3)) and (x % 9 in (2, 3, 5)) and ((x // 9 + y // 6) % 2 == 0)
    if glyph:
        return hexc('2b9c95')
    c = hexc('c9c48a') if not line else hexc('9c9768')
    n = rng.uniform(-8, 8)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


carved = Material(hexc('c9c48a'), fn=carved_fn)
worked = Material(hexc('c9c48a'), var=8, edge=0.28, stripes=(hexc('9c9768'), 6, 'v'))
purpur = Material(hexc('a77ba7'), var=10, edge=0.3, stripes=(hexc('8a618a'), 4, 'v'))
purpur_pillar = Material(hexc('b089b0'), var=8, edge=0.25, stripes=(hexc('94709a'), 3, 'u'))
crater = Material(hexc('4f4b38'), var=10, edge=0.35, specks=((hexc('2a2820'), 0.2),))
obsidian = Material(hexc('140d1e'), var=6, edge=0.1, specks=((hexc('3a2a55'), 0.15),))


def at(bone, p, size, mat, rot=(0, 0, 0), **kw):
    """A box centred on p and turned about its own middle."""
    return bone.box(p, size, mat, rotation=rot, pivot=p, **kw)


# grove: three chorus plants, jointed, with side arms and open flowers, small shoots at their feet
g = m.bone('var_grove', body, pivot=(0, 31, 0))
for i, (x, z, hgt) in enumerate(((12, -10, 26), (-16, 14, 18), (-4, -22, 13))):
    st = m.bone(f'chorus_{i + 1}', g, pivot=(x, 31, z))
    y, n = 30.5, max(2, round(hgt / 6))
    for k in range(n):
        s = 5.2 - 0.35 * k
        st.box((x, y + hgt / n / 2, z), (s, hgt / n - 0.9, s), chorus)
        st.box((x, y + hgt / n, z), (s - 1.4, 1.4, s - 1.4), chorus_joint)
        y += hgt / n
        if 0 < k:
            a = 90 * k + 40 * i
            ox, oz = math.cos(math.radians(a)), math.sin(math.radians(a))
            st.box((x + 3.6 * ox, y - 3, z + 3.6 * oz), (4 if abs(ox) > 0.7 else 3, 3, 4 if abs(oz) > 0.7 else 3), chorus)
            st.box((x + 5.6 * ox, y - 0.4, z + 5.6 * oz), (3.2, 4.6, 3.2), chorus)
            st.box((x + 5.6 * ox, y + 3.4, z + 5.6 * oz), (4, 3.4, 4), chorus_flower)
            for t in (0, 90, 180, 270):
                px, pz = front(t, 2.1)
                at(st, (x + 5.6 * ox + px, y + 5.2, z + 5.6 * oz + pz), (2.4, 2.2, 0.7), chorus_flower, (-28, t, 0))
    st.box((x, y + 2.8, z), (5, 4.4, 5), chorus_flower)
    for t in (0, 90, 180, 270):
        px, pz = front(t, 2.8)
        at(st, (x + px, y + 5.4, z + pz), (3.6, 3, 0.8), chorus_flower, (-30, t, 0))
    for k in range(5):
        a = 72 * k + 20 * i
        px, pz = front(a, 4.6)
        at(g, (x + px, 31.4, z + pz), (1.8, R.uniform(1.6, 4), 1.8), chorus, (R.uniform(-14, 14), a, R.uniform(-14, 14)))

# shelf: clusters of crystal, tall ones leaning out of a ring of small ones
sh = m.bone('var_shelf', body, pivot=(0, 31, 0))
for i, (x, z, hgt, rx, rz) in enumerate(((14, 12, 14, 10, -14), (-18, -12, 18, -12, 10), (2, -20, 10, 18, 4), (-22, 16, 8, 0, 20), (24, -14, 11, -8, -18))):
    for k in range(3):
        at(sh, (x + R.uniform(-2.5, 2.5), 31.2, z + R.uniform(-2.5, 2.5)), (6.5 - k, 1.6 + 0.3 * k, 6 - k), amethyst_base, (R.uniform(-6, 6), 30 * k, R.uniform(-6, 6)))
    for k, (dx, dz, f) in enumerate(((0, 0, 1.0), (2.5, 1.5, 0.66), (-2, 2, 0.52), (1, -2.6, 0.44), (-2.8, -1.4, 0.36))):
        w = 3.0 * (0.62 + 0.38 * f)
        h, lean = hgt * f, (rx + k * 7 - 10 * (k > 2), 25 * k, rz - k * 6 + 14 * (k > 2))
        foot = (x + dx, 31, z + dz)
        sh.box((x + dx, 31 + h * 0.42, z + dz), (w, h * 0.84, w), amethyst, rotation=lean, pivot=foot)
        sh.box((x + dx, 31 + h * 0.88, z + dz), (w * 0.62, h * 0.24, w * 0.62), amethyst, rotation=lean, pivot=foot)

# pooled: a hollow of crying obsidian ringed with broken rock, runnels down its sides
p = m.bone('var_pooled', body, pivot=(0, 31, 0))
cross(p, (0, 31.6, -2), 38, 0.5, 30, pool, 8)
for k in range(26):
    a = 360 * k / 26 + R.uniform(-4, 4)
    x, z = 20 * math.cos(math.radians(a)), -2 + 16 * math.sin(math.radians(a))
    at(p, (x, 31.7, z), (R.uniform(3.4, 5.4), R.uniform(1.4, 2.6), R.uniform(2.6, 4)), rim, (R.uniform(-9, 9), -a + 90, R.uniform(-9, 9)))
for x, z, yaw in ((9, -18, 12), (-12, 14, 196), (20, 4, 262), (-20, -8, 80)):  # runnels, crooked, thinning out
    for k in range(4):
        yaw += R.uniform(-28, 28)
        dx, dz = front(yaw, 2.4)
        at(p, (x + dx, 31.3, z + dz), (2.2 - 0.4 * k, 0.6, 5.2), seam, (0, yaw, 0))
        x, z = x + 2 * dx, z + 2 * dz

# kelp: void tendrils from its underside, jointed, leaved in pairs, a lit bulb at each end
k_ = m.bone('var_kelp', body, pivot=(0, 0, 0))
for i, (x, z, n) in enumerate(((10, 6, 6), (-12, -4, 7), (2, -12, 5), (-4, 14, 6), (20, -8, 4))):
    parent, y = k_, -2
    for j in range(n):
        b = m.bone(f'tendril_{i + 1}_{j + 1}', parent, pivot=(x, y, z))
        s = 2.4 - 0.18 * j
        b.box((x, y - 3.5, z), (s, 7, s), tendril_tip if j == n - 1 else tendril)
        for q in (0, 180):
            t = q + 70 * j + 30 * i
            px, pz = front(t, s / 2 + 1.7)
            at(b, (x + px, y - 2.6 - 2 * (q > 0), z + pz), (1.7, 0.5, 4.4), tendril, (34, t, 0))
        if j == n - 1:
            at(b, (x, y - 7, z), (2.8, 2.4, 2.8), tendril_tip, (0, 45, 0))
        parent, y = b, y - 7

# carved: the First's glyph courses let into its flanks between worn pilasters, two of them fallen in
c = m.bone('var_carved', body, pivot=(0, 18, 0))
for theta, along, wide in ((0, -6, 40), (180, -8, 36), (90, -8, 30)):
    n = round(wide / 9)
    for k in range(n):
        a = along + (k - (n - 1) / 2) * wide / n
        x, z = front(theta, 40.6 + 0.4 * (k % 2), a)
        at(c, (x, 16.8, z), (wide / n - 0.4, 8.4 - (k == 1), 2), carved, (R.uniform(-2, 2), theta, R.uniform(-2, 2)))
    for k in range(n + 1):
        x, z = front(theta, 41.4, along + (k - n / 2) * wide / n)
        at(c, (x, 16.8, z), (2, 10.4, 2.4), worked, (0, theta, 6 if k == 2 else 0))
    x, z = front(theta, 41, along)
    at(c, (x, 11.6, z), (wide + 2, 1.6, 3), worked, (0, theta, 0))
for x, z, h in ((-20, -8, 7), (-20, 6, 4), (18, 4, 5)):  # stumps of what stood on it
    c.box((x, 31.6, z), (7, 1.6, 7), worked)
    at(c, (x, 32 + h / 2, z), (4.6, h, 4.6), carved, (0, 45, 3))

# ruin: a corner of a purpur tower, broken off with its floor, rubble round its foot
r = m.bone('var_ruin', body, pivot=(0, 31, 0))
lean = dict(rotation=(0, 0, 8), pivot=(-14, 31, 6))
for k, (h, s) in enumerate(((3, 12), (18, 9), (2, 11), (4, 8))):
    y = 31 + sum((3, 18, 2, 4)[:k]) + h / 2
    r.box((-14, y, 6), (s, h, s), purpur if k % 2 == 0 else purpur_pillar, **lean)
for k in range(4):
    r.box((-14 + 3 * (k % 2 * 2 - 1), 59 + R.uniform(0, 1.5), 6 + 3 * (k // 2 * 2 - 1)), (3, R.uniform(1, 4), 3), purpur, **lean)
for i, row in enumerate(((0, 1, 2, 3, 4), (0, 1, 2, 3), (0, 1, 2), (0, 1), (0,))):
    for k in row:  # its wall, courses of brick stepping down to where it broke
        at(r, (-6 + 5.4 * k + 1.3 * (i % 2), 33 + 3.7 * i, 9), (5.2, 3.5, 4.6 + R.uniform(0, 0.8)), purpur, (0, R.uniform(-2, 2), R.uniform(-1.5, 1.5)))
for i, row in enumerate(((0, 1, 2), (0, 1), (0,))):
    for k in row:
        at(r, (-14 + R.uniform(-0.3, 0.3), 33 + 3.7 * i, 14 + 5.4 * k), (4.6, 3.5, 5.2), purpur, (R.uniform(-1.5, 1.5), R.uniform(-2, 2), 0))
for k in range(12):
    s = R.uniform(1.8, 4.2)
    at(r, (R.uniform(-8, 22), 31 + s * 0.3, R.uniform(12, 24) if k % 2 else R.uniform(-8, 5)), (s, s * 0.7, s), purpur if k % 3 else purpur_pillar, (R.uniform(-25, 25), R.uniform(0, 90), R.uniform(-25, 25)))

# pocked: craters with thrown-up rims, obsidian splashed over the flank it was struck on
pk = m.bone('var_pocked', body, pivot=(0, 31, 0))
for (x, z, s) in ((-12, -8, 12), (14, 10, 9), (6, -18, 7), (-18, 16, 8)):
    pk.box((x, 31.35, z), (s, 0.3, s - 2), crater)
    pk.box((x, 31.3, z), (s - 2, 0.3, s), crater)
    pk.box((x, 31.55, z), (s * 0.5, 0.3, s * 0.5), obsidian)
    n = round(s * 1.1)
    for k in range(n):
        a = 360 * k / n + R.uniform(-6, 6)
        px, pz = front(a, s * 0.58)
        at(pk, (x + px, 31.6, z + pz), (s * 0.42, R.uniform(1.2, 2.4), 1.8), R.choice(CRUST), (R.uniform(18, 34), a, R.uniform(-6, 6)))
for theta, along, y, w, h in ((0, 0, 16, 9, 7), (0, 7, 19, 7, 5), (0, -7, 14, 8, 4), (270, 10, 24, 9, 6), (270, 3, 21, 6, 5), (270, 16, 20, 7, 4)):
    x, z = front(theta, 40.8, along)
    at(pk, (x, y, z), (w, h, 2.4), obsidian, (R.uniform(-5, 5), theta, R.uniform(-12, 12)))

VARIANTS = ['grove', 'shelf', 'pooled', 'kelp', 'carved', 'ruin', 'pocked']

# ---------- animations: all but the breath are lith_anims.py's ----------
m.write()
print('variants:', ', '.join('var_' + v for v in VARIANTS))
