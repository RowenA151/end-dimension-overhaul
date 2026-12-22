"""The Lith: a living slab of pitted end stone five blocks across that drifts its lane between islands, crying
obsidian seams breathing along its flanks. What grows on or got stuck to it is in variant bone groups (var_<variant>),
of which the renderer shows only its own. Chunks on its rim fall away when it crumbles.

Animations: breathe (its own controller, always), drift (moving), dock (settling against a shore, holds), crumble
(limping to its end, then death; holds), hurt."""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

m = Model('lith', bounds=(6, 4, 1))

def stone_fn(face, x, y, w, h, rng):
    # end stone, pitted: pale yellow with darker pits and faint violet wear toward the bottom
    if rng.random() < 0.07:
        return hexc('a8a374')
    if rng.random() < 0.03:
        return hexc('8a8560')
    n = math.sin(x * 0.7 + y * 1.3) * 5 + math.sin(x * 0.23 - y * 0.41) * 7 + rng.uniform(-7, 7)
    base = (221, 223, 165)
    if face == 'down':
        base = (170, 166, 128)
    elif face != 'up':
        t = y / max(1, h - 1)
        base = mix(base, (176, 168, 150), t * 0.55)
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 18
    return (base[0] + n, base[1] + n, base[2] + n, 255)

stone = Material((221, 223, 165), fn=stone_fn)
under = Material(hexc('8f8a6a'), var=10, blot=14, edge=0.2, specks=((hexc('6d6852'), 0.1),))

def seam_fn(face, x, y, w, h, rng):
    if rng.random() < 0.18:
        return hexc('b44cff')
    v = rng.uniform(-6, 6)
    return (32 + v, 8 + v, 60 + v, 255)

seam = Material(hexc('20083c'), fn=seam_fn, glow=(150, 60, 230, 255))
# variant materials
chorus = Material(hexc('8a5f8a'), var=10, edge=0.3, specks=((hexc('5e3d5e'), 0.1),))
chorus_flower = Material(hexc('d3b0d8'), var=10, edge=0.3, specks=((hexc('9a72a3'), 0.15),))
amethyst = Material(hexc('a77fe0'), var=16, edge=0.25, specks=((hexc('e8d2ff'), 0.12), (hexc('7a52b8'), 0.1)))
amethyst_base = Material(hexc('6e4aa0'), var=10, edge=0.2)
pool = Material(hexc('1d0636'), var=6, edge=0.0, specks=((hexc('9b3cff'), 0.12), (hexc('5c1aa8'), 0.15)), glow=(120, 40, 220, 255))
rim = Material(hexc('140b1f'), var=8, edge=0.2, specks=((hexc('4a1a7a'), 0.1),))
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
purpur = Material(hexc('a77ba7'), var=10, edge=0.3, stripes=(hexc('8a618a'), 4, 'v'))
purpur_pillar = Material(hexc('b089b0'), var=8, edge=0.25, stripes=(hexc('94709a'), 3, 'u'))
crater = Material(hexc('4f4b38'), var=10, edge=0.35, specks=((hexc('2a2820'), 0.2),))
obsidian = Material(hexc('140d1e'), var=6, edge=0.1, specks=((hexc('3a2a55'), 0.15),))


def cross(bone, c, w, h, d, mat, cut):
    bone.box(c, (w, h, d - cut), mat)
    bone.box(c, (w - cut, h, d), mat)


root = m.bone('root')
body = m.bone('body', root, pivot=(0, 16, 0))
cross(body, (0, 18, 0), 80, 12, 80, stone, 18)          # the slab
cross(body, (0, 27, 0), 70, 6, 70, stone, 22)           # its back
body.box((0, 30.5, -2), (44, 1, 38), stone)
body.box((-20, 31.5, 18), (14, 3, 10), stone)            # lumps on its back
body.box((22, 31, -16), (10, 2, 14), stone)
body.box((-26, 23, -20), (16, 4, 14), stone)
body.box((26, 22.5, 20), (14, 3, 16), stone)
cross(body, (0, 8, 0), 62, 8, 62, under, 18)            # the underside, narrowing
cross(body, (0, 1, 0), 34, 6, 30, under, 10)
body.box((6, -4.5, -4), (14, 5, 12), under)              # a jag below
body.box((-10, -2.5, 8), (10, 3, 8), under)

# each height of seam is its own bone, pivoted on it, so that a seam opens where it is (lith_anims.py drives them as one)
seams = m.bone('seams', body, pivot=(0, 17, 0))
seams.box((0, 17, -40.2), (54, 1.5, 0.6), seam)
seams.box((0, 17, 40.2), (54, 1.5, 0.6), seam)
seams_side = m.bone('seams_side', body, pivot=(0, 19, 0))
seams_side.box((-40.2, 19, 0), (0.6, 1.5, 54), seam)
seams_side.box((40.2, 19, 0), (0.6, 1.5, 54), seam)
m.bone('seams_brow', body, pivot=(0, 21.5, 0)).box((20, 21.5, -40.2), (14, 1, 0.6), seam)
m.bone('seams_crown', body, pivot=(0, 26, 0)).box((-35.2, 26, 10), (0.6, 1, 20), seam)

# rim chunks that fall away when it crumbles (part of its outline until then)
CHUNKS = [((-31, 26, -31), (12, 6, 12)), ((30, 25, 26), (14, 8, 12)), ((-34, 15, 22), (10, 12, 16)),
          ((33, 16, -18), (10, 10, 18)), ((-6, 25, 34), (18, 6, 10)), ((12, 6, -26), (14, 8, 10))]
for i, (c, s) in enumerate(CHUNKS):
    b = m.bone(f'chunk_{i + 1}', body, pivot=c)
    b.box(c, s, stone if c[1] > 12 else under)

# ---- variants ----
g = m.bone('var_grove', body, pivot=(0, 31, 0))
for i, (x, z, hgt) in enumerate(((12, -10, 26), (-16, 14, 18), (-4, -22, 13))):
    st = m.bone(f'chorus_{i + 1}', g, pivot=(x, 31, z))
    st.box((x, 31 + hgt / 2, z), (5, hgt, 5), chorus)
    st.box((x + 4, 31 + hgt * 0.6, z), (5, 4, 4), chorus)
    st.box((x + 6, 31 + hgt * 0.6 + 4, z), (4, 5, 4), chorus)
    st.box((x, 31 + hgt + 3, z), (6, 6, 6), chorus_flower)
    st.box((x + 6, 31 + hgt * 0.6 + 8.5, z), (5, 5, 5), chorus_flower)

sh = m.bone('var_shelf', body, pivot=(0, 31, 0))
for i, (x, z, hgt, rx, rz) in enumerate(((14, 12, 14, 10, -14), (-18, -12, 18, -12, 10), (2, -20, 10, 18, 4), (-22, 16, 8, 0, 20), (24, -14, 11, -8, -18))):
    sh.box((x, 31.5, z), (8, 1, 8), amethyst_base)
    for k, (dx, dz, f) in enumerate(((0, 0, 1.0), (2.5, 1.5, 0.6), (-2, 2, 0.5))):
        sh.box((x + dx, 31 + hgt * f / 2, z + dz), (2.5, hgt * f, 2.5), amethyst,
               rotation=(rx + k * 7, 0, rz - k * 6), pivot=(x + dx, 31, z + dz))

p = m.bone('var_pooled', body, pivot=(0, 31, 0))
p.box((0, 31.2, -2), (38, 0.6, 30), pool)
p.box((0, 31.6, -17.6), (40, 1.2, 2), rim)
p.box((0, 31.6, 13.6), (40, 1.2, 2), rim)
p.box((-20, 31.6, -2), (2, 1.2, 32), rim)
p.box((20, 31.6, -2), (2, 1.2, 32), rim)

k = m.bone('var_kelp', body, pivot=(0, 0, 0))
for i, (x, z, n) in enumerate(((10, 6, 6), (-12, -4, 7), (2, -12, 5), (-4, 14, 6), (20, -8, 4))):
    parent, y = k, -2
    for j in range(n):
        b = m.bone(f'tendril_{i + 1}_{j + 1}', parent, pivot=(x, y, z))
        b.box((x, y - 3.5, z), (2, 7, 2), tendril_tip if j == n - 1 else tendril)
        parent, y = b, y - 7

c = m.bone('var_carved', body, pivot=(0, 18, 0))
c.box((-6, 19, -40.4), (40, 9, 0.8), carved)
c.box((8, 19, 40.4), (36, 9, 0.8), carved)
c.box((-40.4, 19, -8), (0.8, 9, 30), carved)

r = m.bone('var_ruin', body, pivot=(0, 31, 0))
r.box((-14, 43, 6), (10, 24, 10), purpur_pillar, rotation=(0, 0, 8), pivot=(-14, 31, 6))
r.box((-2, 37, 8), (14, 12, 14), purpur)
r.box((6, 33, 14), (16, 4, 10), purpur)
r.box((-14, 56, 6), (10, 3, 10), purpur, rotation=(0, 0, 8), pivot=(-14, 31, 6))

pk = m.bone('var_pocked', body, pivot=(0, 31, 0))
for (x, z, s) in ((-12, -8, 12), (14, 10, 9), (6, -18, 7), (-18, 16, 8)):
    pk.box((x, 31.1, z), (s, 0.4, s), crater)
    pk.box((x, 31.4, z - s / 2 - 0.5), (s + 2, 0.8, 1), stone)
pk.box((0, 14, -40.3), (22, 6, 0.6), obsidian)
pk.box((40.3, 22, 10), (0.6, 5, 18), obsidian)

VARIANTS = ['grove', 'shelf', 'pooled', 'kelp', 'carved', 'ruin', 'pocked']

# ---------- animations ----------
a = m.anim('breathe', 6)
a.wave('body', 'scale', (0.006, 0.02, 0.006), base=(1, 1, 1))
a.wave('body', 'position', (0, 0.7, 0), phase=0.25)
a.wave('seams', 'scale', (0.04, 0.6, 0.04), base=(1, 1.4, 1), cycles=1)

a = m.anim('drift', 10)
a.wave('root', 'rotation', (1.6, 0, 1.2), cycles=1)
a.wave('root', 'rotation', (0.8, 0, -0.8), cycles=2, phase=0.3) if False else None
for i, n in enumerate((6, 7, 5, 6, 4)):
    for j in range(n):
        a.wave(f'tendril_{i + 1}_{j + 1}', 'rotation', (6 + j * 1.5, 0, 3 + j), cycles=2, phase=0.12 * j + 0.2 * i, base=(5, 0, 0))
for i in range(3):
    a.wave(f'chorus_{i + 1}', 'rotation', (3, 0, 4), cycles=2, phase=0.3 * i)

a = m.anim('dock', 2.4, loop='hold')
a.pos('root', (0, (0, 0, 0)), (0.9, (0, -2.5, 0)), (1.5, (0, -1.6, 0)), (2.4, (0, -2, 0)))
a.rot('root', (0, (0, 0, 0)), (0.9, (-2.5, 0, 1.2)), (1.5, (0.8, 0, -0.5)), (2.4, (-0.6, 0, 0.3)))
for i, n in enumerate((6, 7, 5, 6, 4)):
    for j in range(n):
        a.rot(f'tendril_{i + 1}_{j + 1}', (0, (5, 0, 0)), (0.9, (-4 - j * 2, 0, 0)), (2.4, (3, 0, 1)))

a = m.anim('crumble', 3, loop='hold')
a.wave('body', 'rotation', (1.5, 0, 2.0), cycles=9)
a.pos('root', (0, (0, 0, 0)), (3, (0, -3, 0)))
a.rot('root', (0, (0, 0, 0)), (3, (5, 0, -6)))
for i, (c, s) in enumerate(CHUNKS):
    t0 = 0.3 + i * 0.4
    dx = (1 if c[0] > 0 else -1) * 6
    dz = (1 if c[2] > 0 else -1) * 6
    a.pos(f'chunk_{i + 1}', (0, (0, 0, 0)), (t0, (0, 0, 0)), (t0 + 0.25, (dx * 0.3, 1, dz * 0.3)), (min(3, t0 + 1.2), (dx, -60, dz)), (3, (dx, -60, dz)))
    a.rot(f'chunk_{i + 1}', (0, (0, 0, 0)), (t0, (0, 0, 0)), (min(3, t0 + 1.2), (60 * (1 if i % 2 else -1), 30, 45)), (3, (60 * (1 if i % 2 else -1), 30, 45)))
    a.scale(f'chunk_{i + 1}', (0, (1, 1, 1)), (min(2.9, t0 + 1.1), (1, 1, 1)), (3, (0.01, 0.01, 0.01)))
a.scale('seams', (0, (1, 1, 1)), (1.5, (1, 2, 1)), (3, (1, 0.2, 1)))

a = m.anim('hurt', 0.5, loop=False)
a.pos('body', (0, (0, 0, 0)), (0.08, (0, -1.2, 0)), (0.5, (0, 0, 0)))
a.rot('body', (0, (0, 0, 0)), (0.08, (1.5, 0, -1)), (0.5, (0, 0, 0)))
a.scale('seams', (0, (1, 1, 1)), (0.08, (1.1, 3, 1.1)), (0.5, (1, 1, 1)))

m.write()
print('variants:', ', '.join('var_' + v for v in VARIANTS))
