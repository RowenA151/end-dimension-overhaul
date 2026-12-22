"""The Tear Cube: a cube of void tears, dark violet and see-through. Its skin is wet: a bright rim along the top edges, a
hard glint in one corner of every side, clear in the middle and thick with settled tears below; it bulges a little on
top, spreads a lip where it stands, and tears run down it. Inside, a second, fainter skin; a black core cracked into
eight pieces with violet light in the cracks; tears and small bubbles hanging round it, going round with the motes. The
renderer stretches it as it hops (the slime's squish) and scales it by size.

Run from the repo root, then tear_cube_anims.py and tear_cube_moods.py (this rewrites its idle, hurt and death), then
tear_cube_water.py."""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

m = Model('tear_cube', bounds=(1, 1, 0.3))
RIM, WET, GLINT, DEEP, CLEAR = (168, 116, 226), (206, 170, 246), (244, 232, 255), (58, 24, 92), (92, 46, 138)


def shell_fn(face, x, y, w, h, rng):
    """One side of the skin, 8 by 8: lit rim on top, dark thick foot, clear middle, a glint high on the left."""
    edge = x in (0, w - 1)
    if face == 'up':
        if edge or y in (0, h - 1):
            return (*(WET if (x + y) % 5 else GLINT), 215)
        return (*mix(CLEAR, RIM, 0.35), 74)
    if face == 'down':
        return (*DEEP, 205 if edge or y in (0, h - 1) else 150)
    if y == 0:
        return (*(GLINT if x in (1, 2) else WET), 225)
    if (x, y) in ((1, 2), (1, 3), (2, 2)):
        return (*GLINT, 205)
    if (x, y) in ((1, 5), (w - 2, h - 3)):
        return (*WET, 120)
    t = y / (h - 1)
    if y == h - 1:
        return (*mix(DEEP, RIM, 0.12), 214)
    if edge:
        return (*mix(RIM, DEEP, t * 0.75), 196)
    sheen = 0.5 + 0.5 * math.sin((x + y) * 0.95 + 0.4)
    return (*mix(mix(CLEAR, RIM, 0.3 * sheen), DEEP, t * 0.85), 52 + 105 * t * t + 14 * sheen)


def inner_fn(face, x, y, w, h, rng):
    """The second skin: only its edges and a slow swirl show."""
    if x in (0, w - 1) or y in (0, h - 1):
        return (*mix(RIM, CLEAR, 0.4), 88)
    return (*CLEAR, 34 if (x * 2 + y * 3) % 7 else 80)


def rock_fn(face, x, y, w, h, rng):
    return hexc('2a1440') if face == 'up' else hexc('150a20') if (x, y) == (0, 0) and face != 'down' else hexc('07030b')


def tear_fn(lit, dark, a=215):
    return lambda face, x, y, w, h, rng: (*(lit if face == 'up' or y == 0 and x == 0 else dark), a)


shell, inner_skin = Material((70, 30, 105, 130), fn=shell_fn), Material((92, 46, 138, 40), fn=inner_fn)
rock = Material(hexc('07030b'), fn=rock_fn)
kernel = Material(hexc('b48cff'), var=6, edge=0.2, glow=(158, 98, 240, 255))
seam = Material(hexc('7a46c0'), var=6, edge=0, glow=(120, 60, 200, 255))
drop = Material((90, 40, 135, 170), fn=tear_fn(WET, (104, 52, 152), 190))
tear = Material((150, 96, 214, 215), fn=tear_fn(GLINT, (150, 96, 214)), glow_fn=lambda f, x, y, w, h: (150, 96, 214, 90))
bubble = Material((214, 190, 250, 120), fn=tear_fn(GLINT, (196, 160, 240), 125))
bulge = Material((92, 46, 138, 90), fn=lambda f, x, y, w, h, r: (*GLINT, 200) if f == 'up' and (x, y) in ((1, 1), (2, 1), (1, 2)) else
                 (*mix(CLEAR, RIM, 0.55), 96) if f == 'up' else (*RIM, 120))
lip = Material(DEEP, fn=lambda f, x, y, w, h, r: (*(WET if f == 'up' else mix(RIM, DEEP, 0.45)), 200))

root = m.bone('root')
inner = m.bone('inner', root, pivot=(0, 4, 0))
c = m.bone('core', inner, pivot=(0, 4, 0))
# The core: eight black pieces, no two alike, round a lit kernel; the light runs out along the cracks.
c.box((0, 4, 0), (1.6, 1.6, 1.6), kernel)
for size in ((2.9, .45, 1.3), (.45, 2.9, 1.3), (1.3, .45, 2.9)):
    c.box((0, 4, 0), size, seam)
for i, (sx, sy, sz) in enumerate((a, b, d) for a in (-1, 1) for b in (-1, 1) for d in (-1, 1)):
    s = (1.5, 1.25, 1.4, 1.6, 1.3, 1.5, 1.45, 1.2)[i]
    k = 0.27 + s / 2 + (0.25 if i == 5 else 0.0)  # one has come away
    c.box((sx * k, 4 + sy * k, sz * k), (s, s, s), rock, rotation=(sy * 4, sx * (12 if i == 5 else 5), sz * -4))
for i, (x, y, z, s) in enumerate(((2.25, 5.5, -1.55, .8), (-2.1, 2.5, 1.7, .9), (1.25, 2.1, 2.25, .7))):
    mb = m.bone(f'mote_{i + 1}', inner, pivot=(0, 4, 0))
    mb.box((x, y, z), (s, s, s), tear)
    mb.box((x, y + s * 0.72, z), (s * 0.5, s * 0.6, s * 0.5), tear)  # the point of the tear
    mb.box((-x * 0.95, y + (1.5 if y < 4 else -2.6), -z * 1.05), (.5, .5, .5), bubble)
    mb.box((-z * 0.9, 8.1 - y, x * 0.85), (.4, .4, .4), bubble)
sh = m.bone('shell', root, pivot=(0, 0, 0))
sh.box((0, 4, 0), (6.6, 6.6, 6.6), inner_skin)
sh.box((0, 4, 0), (8, 8, 8), shell)
sh.box((0, 8.15, 0), (5.6, 0.3, 5.6), bulge, faces=('up', 'north', 'south', 'east', 'west'))
for o, s in (((-4.3, 0.02, -4.3), (8.6, .45, .5)), ((-4.3, 0.02, 3.8), (8.6, .45, .5)), ((-4.3, 0.02, -3.8), (.5, .45, 7.6)), ((3.8, 0.02, -3.8), (.5, .45, 7.6))):
    sh.cube(o, s, lip)
# tears running down the outside, each a bead with its track above it
for x, y, z, ln in ((-1.9, 5.0, -4.08, 1.7), (4.08, 3.4, 1.6, 2.3), (1.2, 4.4, 4.08, 1.4), (-4.08, 5.6, -0.9, 1.2)):
    side = abs(z) > 4
    sh.box((x, y, z), (.8, .8, .3) if side else (.3, .8, .8), tear)
    sh.box((x, y + 0.4 + ln / 2, z), (.4, ln, .2) if side else (.2, ln, .4), bubble)
for i, (x, z) in enumerate(((-2.6, -2.6), (2.8, 1.2), (-0.8, 2.9))):
    d = m.bone(f'drip_{i + 1}', root, pivot=(x, 0.2, z))
    d.box((x, -0.4, z), (0.8, 1.2, 0.8), drop)

a = m.anim('idle', 6)
a.rot('core', (0, (0, 0, 0)), (6, (40, 360, 20)), lerp='linear')
a.wave('core', 'position', (0, 0.4, 0), cycles=2)
for i in range(3):
    a.rot(f'mote_{i + 1}', (0, (0, 0, 0)), (6, (0, -360 if i % 2 else 360, 0)), lerp='linear')
for i in range(3):
    t0 = i * 1.7
    a.scale(f'drip_{i + 1}', (0, (1, 0.6, 1)), ((t0 + 1.2) % 6, (1, 1.8, 1)), ((t0 + 1.5) % 6, (1, 0.1, 1)), (6, (1, 0.6, 1)), lerp='linear') if False else None
    keys = sorted([(0.0, 0.5), (t0 % 6, 0.4), ((t0 + 1.4) % 6, 1.9), ((t0 + 1.6) % 6, 0.05), (6.0, 0.5)])
    a.scale(f'drip_{i + 1}', *[(t, (1, v, 1)) for t, v in keys], lerp='linear')
a.wave('shell', 'scale', (0.015, 0.02, 0.015), cycles=3, base=(1, 1, 1))

a = m.anim('hurt', 0.4, loop=False)
a.scale('shell', (0, (1, 1, 1)), (0.08, (1.15, 0.85, 1.15)), (0.2, (0.92, 1.08, 0.92)), (0.4, (1, 1, 1)))
a.pos('core', (0, (0, 0, 0)), (0.08, (0, -1, 0)), (0.4, (0, 0, 0)))

a = m.anim('death', 0.8, loop='hold')
a.scale('shell', (0, (1, 1, 1)), (0.25, (1.25, 0.6, 1.25)), (0.8, (1.7, 0.08, 1.7)))
a.pos('inner', (0, (0, 0, 0)), (0.8, (0, -3.4, 0)))
a.scale('inner', (0, (1, 1, 1)), (0.8, (1.2, 0.3, 1.2)))
for i in range(3):
    a.scale(f'drip_{i + 1}', (0, (1, 1, 1)), (0.8, (0.01, 0.01, 0.01)))

m.write()
