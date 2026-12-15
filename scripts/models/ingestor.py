"""The Ingestor: a Brewer grown huge on dragon's breath. A heavy, translucent sac on short, thick legs, its liquid
churning with breath, a purpur band round its middle, and a wide mouth on top that opens to take things in.
The liquid_* cubes are painted pale so the renderer can tint them; the culture bone is where its seed is drawn."""
import math, sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

m = Model('ingestor', bounds=(3.5, 4, 1.8))

def glass_fn(face, x, y, w, h, rng):
    a = 105
    col = [196, 176, 232]
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        return (120, 92, 170, 190)
    # long highlight streaks down the curve, like the Brewer's bulb
    if face in ('north', 'west') and (x % 11 in (3, 4)) and y > 1 and y < h - 2:
        return (236, 226, 255, 150)
    if rng.random() < 0.04:
        return (230, 215, 255, 140)
    n = rng.uniform(-6, 6)
    return (col[0] + n, col[1] + n, col[2] + n, a)

glass = Material((196, 176, 232, 105), fn=glass_fn)
glass_dark = Material((150, 120, 200, 130), var=6, edge=0.2)

def liquid_fn(face, x, y, w, h, rng):
    # pale swirls, so the tint (the culture's colour) shows churning breath through it
    s = math.sin(x * 0.45 + y * 0.3) + math.sin(x * 0.17 - y * 0.6 + 1.3)
    v = 205 + 22 * s + rng.uniform(-8, 8)
    if face == 'up':
        v += 15
    return (v, v, v + 6, 235)

liquid = Material((230, 230, 235), fn=liquid_fn)
swirl = Material((255, 255, 255, 200), var=4, edge=0)
purpur = Material(hexc('a77ba7'), var=8, edge=0.3, stripes=(hexc('7d5a7d'), 4, 'u'))
purpur_dark = Material(hexc('6f4f78'), var=8, edge=0.2)
stone = Material(hexc('c9c58f'), var=12, blot=18, edge=0.25, specks=((hexc('9f9b6c'), 0.08), (hexc('e3e0b0'), 0.04)))
stone_dark = Material(hexc('8f8a62'), var=10, edge=0.2)
lip = Material(hexc('5a2e7a'), var=10, edge=0.3, stripes=(hexc('7c4a9c'), 3, 'v'))
lip_tip = Material(hexc('8a5bb0'), var=8, edge=0.2)
throat = Material(hexc('1a0826'), var=4, edge=0.1, glow=(160, 90, 220, 255))
bud = Material(hexc('b38ad6'), var=10, edge=0.25, specks=((hexc('e0c6f5'), 0.1),))
eye = Material(hexc('1a0826'), var=2, edge=0, glow=(200, 140, 255, 255))

root = m.bone('root', pivot=(0, 0, 0))
# legs: four thick end stone stubs, pivot at the hip
for nm, x, z in (('leg_front_right', -13, -13), ('leg_front_left', 13, -13), ('leg_back_right', -13, 13), ('leg_back_left', 13, 13)):
    lg = m.bone(nm, root, pivot=(x, 13, z))
    lg.box((x, 7, z), (11, 12, 11), stone)
    lg.box((x, 1.5, z), (13, 3, 13), stone_dark)
    lg.box((x + (2 if x > 0 else -2), 1, z - 6.5), (4, 2, 3), stone_dark)  # toes
    lg.box((x - (2 if x > 0 else -2), 1, z - 6.5), (4, 2, 3), stone_dark)

body = m.bone('body', root, pivot=(0, 12, 0))
def round_box(bone, c, w, h, mat, cut):
    """A cross of two boxes: a box with its vertical edges chamfered, so the sac reads round."""
    bone.box(c, (w, h, w - cut), mat)
    bone.box(c, (w - cut, h, w), mat)

round_box(body, (0, 14, 0), 28, 4, glass_dark, 6)
round_box(body, (0, 27, 0), 38, 22, glass, 8)
round_box(body, (0, 28, 0), 41, 4, purpur, 8)           # the purpur band
round_box(body, (0, 41, 0), 32, 6, glass, 7)
round_box(body, (0, 45.5, 0), 24, 3, glass_dark, 5)
# vestigial bottle-holder arms, as on the Brewer
for nm, x in (('arm_right', -21), ('arm_left', 21)):
    a = m.bone(nm, body, pivot=(x, 30, 0))
    a.box((x + (-2 if x < 0 else 2), 30, 0), (5, 3, 3), purpur_dark)
    a.box((x + (-5 if x < 0 else 5), 31.5, 0), (3, 5, 5), purpur_dark)

liq = m.bone('liquid', body, pivot=(0, 16, 0))
round_box(liq, (0, 25, 0), 35, 18, liquid, 8)
round_box(liq, (0, 15, 0), 26, 3, liquid, 6)
liq.box((0, 36, 0), (28, 4, 28), liquid)
for i in range(3):
    s = m.bone(f'swirl_{i + 1}', liq, pivot=(0, 22 + i * 5, 0))
    r = 8 + i * 3
    s.box((r, 22 + i * 5, 0), (6, 1, 2), swirl)
    s.box((-r, 22 + i * 5, 0), (6, 1, 2), swirl)
m.bone('culture', liq, pivot=(0, 25, 0))

mouth = m.bone('mouth', body, pivot=(0, 47, 0))
mouth.box((0, 47.5, 0), (18, 1, 18), throat)
for nm, piv, c, sz in (('lip_front', (0, 47, -9), (0, 49, -10), (18, 4, 3)), ('lip_back', (0, 47, 9), (0, 49, 10), (18, 4, 3)),
                        ('lip_right', (-9, 47, 0), (-10, 49, 0), (3, 4, 14)), ('lip_left', (9, 47, 0), (10, 49, 0), (3, 4, 14))):
    lb = m.bone(nm, mouth, pivot=piv)
    lb.box(c, sz, lip)
    tip = (c[0] + (0 if sz[0] > 4 else (-1 if c[0] < 0 else 1) * 0), c[1] + 2.5, c[2])
    lb.box(tip, (sz[0] - 2 if sz[0] > 4 else sz[0] - 1, 1, sz[2] - 2 if sz[2] > 4 else sz[2] - 1), lip_tip)
# two chorus buds beside the mouth and a pair of tiny dim eyes below it
for nm, x, z in (('bud_right', -11, 8), ('bud_left', 12, -7)):
    b = m.bone(nm, body, pivot=(x, 47, z))
    b.box((x, 48.5, z), (3, 3, 3), bud)
    b.box((x, 50.5, z), (2, 2, 2), bud)
body.box((-5, 43, -16.2), (3.5, 0.8, 0.4), eye)
body.box((5, 43, -16.2), (3.5, 0.8, 0.4), eye)

# ---------- animations ----------
def legs_rest(a):
    pass

a = m.anim('idle', 4)
a.wave('body', 'scale', (0.025, 0.035, 0.025), base=(1, 1, 1))
a.wave('liquid', 'position', (0, 0.8, 0), phase=0.25)
for i in range(3):
    a.rot(f'swirl_{i + 1}', (0, (0, 0, 0)), (4, (0, 360 * (1 if i % 2 == 0 else -1), 0)), lerp='linear')
for lb in ('lip_front', 'lip_back', 'lip_right', 'lip_left'):
    pass
a.wave('lip_front', 'rotation', (-4, 0, 0), cycles=1)
a.wave('lip_back', 'rotation', (4, 0, 0), cycles=1)
a.wave('lip_right', 'rotation', (0, 0, 4), cycles=1, phase=0.5)
a.wave('lip_left', 'rotation', (0, 0, -4), cycles=1, phase=0.5)
a.wave('bud_right', 'rotation', (6, 0, 4), phase=0.1)
a.wave('bud_left', 'rotation', (-5, 0, 6), phase=0.6)

a = m.anim('walk', 2.4)
a.wave('body', 'rotation', (0, 0, 3.5))
a.wave('body', 'position', (0, 0.8, 0), cycles=2, phase=0.25)
a.wave('liquid', 'rotation', (0, 0, -2.5), phase=0.1)
a.wave('leg_front_right', 'rotation', (16, 0, 0))
a.wave('leg_back_left', 'rotation', (16, 0, 0))
a.wave('leg_front_left', 'rotation', (16, 0, 0), phase=0.5)
a.wave('leg_back_right', 'rotation', (16, 0, 0), phase=0.5)
a.wave('arm_right', 'rotation', (0, 0, 8), phase=0.25)
a.wave('arm_left', 'rotation', (0, 0, -8), phase=0.25)
for i in range(3):
    a.rot(f'swirl_{i + 1}', (0, (0, 0, 0)), (2.4, (0, 360 * (1 if i % 2 == 0 else -1), 0)), lerp='linear')

a = m.anim('cultivate', 3)
a.wave('body', 'scale', (0.04, 0.03, 0.04), cycles=2, base=(1, 1, 1))
a.wave('liquid', 'position', (0, 1.2, 0), cycles=2, phase=0.25)
a.wave('liquid', 'scale', (0.02, 0.05, 0.02), cycles=1, base=(1, 1, 1))
for i in range(3):
    a.rot(f'swirl_{i + 1}', (0, (0, 0, 0)), (3, (0, 720 * (1 if i % 2 == 0 else -1), 0)), lerp='linear')
a.wave('lip_front', 'rotation', (-10, 0, 0), cycles=2, base=(-6, 0, 0))
a.wave('lip_back', 'rotation', (10, 0, 0), cycles=2, base=(6, 0, 0))
a.wave('lip_right', 'rotation', (0, 0, 10), cycles=2, phase=0.25, base=(0, 0, 6))
a.wave('lip_left', 'rotation', (0, 0, -10), cycles=2, phase=0.25, base=(0, 0, -6))
a.wave('bud_right', 'rotation', (10, 0, 6), cycles=2)
a.wave('bud_left', 'rotation', (-8, 0, 10), cycles=2, phase=0.5)

OPEN = 62
def lips(a, keys):
    """keys: (t, openness 0..1)"""
    a.rot('lip_front', *[(t, (OPEN * o, 0, 0)) for t, o in keys])
    a.rot('lip_back', *[(t, (-OPEN * o, 0, 0)) for t, o in keys])
    a.rot('lip_right', *[(t, (0, 0, -OPEN * o)) for t, o in keys])
    a.rot('lip_left', *[(t, (0, 0, OPEN * o)) for t, o in keys])

a = m.anim('feed', 1.8, loop=False)
lips(a, [(0, 0), (0.35, 1), (0.8, 1), (1.0, -0.05), (1.8, 0)])
a.pos('mouth', (0, (0, 0, 0)), (0.35, (0, 2, 0)), (0.9, (0, 0, 0)), (1.1, (0, -2.5, 0)), (1.8, (0, 0, 0)))
a.scale('body', (0, (1, 1, 1)), (0.35, (0.97, 1.05, 0.97)), (1.05, (1.07, 0.92, 1.07)), (1.4, (0.98, 1.03, 0.98)), (1.8, (1, 1, 1)))
a.pos('liquid', (0, (0, 0, 0)), (1.05, (0, 2.5, 0)), (1.8, (0, 0, 0)))

a = m.anim('give', 1.2, loop=False)
lips(a, [(0, 0), (0.3, 0.7), (0.6, 0.9), (1.2, 0)])
a.scale('body', (0, (1, 1, 1)), (0.35, (1.04, 0.95, 1.04)), (0.6, (0.95, 1.06, 0.95)), (1.2, (1, 1, 1)))
a.pos('liquid', (0, (0, 0, 0)), (0.6, (0, 3, 0)), (1.2, (0, 0, 0)))

a = m.anim('pour', 1.6, loop=False)
a.rot('body', (0, (0, 0, 0)), (0.4, (22, 0, 0)), (1.1, (22, 0, 0)), (1.6, (0, 0, 0)))
lips(a, [(0, 0), (0.4, 1), (1.1, 1), (1.6, 0)])
a.pos('liquid', (0, (0, 0, 0)), (0.5, (0, -1, -1)), (1.1, (0, -6, -1)), (1.6, (0, 0, 0)))
a.rot('leg_front_right', (0, (0, 0, 0)), (0.4, (-12, 0, 0)), (1.1, (-12, 0, 0)), (1.6, (0, 0, 0)))
a.rot('leg_front_left', (0, (0, 0, 0)), (0.4, (-12, 0, 0)), (1.1, (-12, 0, 0)), (1.6, (0, 0, 0)))

a = m.anim('hurt', 0.5, loop=False)
a.scale('body', (0, (1, 1, 1)), (0.1, (1.08, 0.9, 1.08)), (0.25, (0.95, 1.06, 0.95)), (0.5, (1, 1, 1)))
a.rot('body', (0, (0, 0, 0)), (0.1, (-4, 0, 3)), (0.5, (0, 0, 0)))
lips(a, [(0, 0), (0.1, 0.4), (0.5, 0)])

a = m.anim('death', 2.6, loop='hold')
a.scale('body', (0, (1, 1, 1)), (0.3, (1.06, 0.92, 1.06)), (1.4, (1.18, 0.55, 1.18)), (2.6, (1.25, 0.42, 1.25)))
a.pos('body', (0, (0, 0, 0)), (1.4, (0, -4, 0)), (2.6, (0, -6, 0)))
a.pos('liquid', (0, (0, 0, 0)), (1.0, (0, -3, 0)), (2.6, (0, -6, 0)))
a.scale('liquid', (0, (1, 1, 1)), (2.6, (1, 0.3, 1)))
lips(a, [(0, 0), (0.4, 1), (1.6, 0.8), (2.6, 1.1)])
for nm, sx, sz in (('leg_front_right', 1, 1), ('leg_front_left', -1, 1), ('leg_back_right', 1, -1), ('leg_back_left', -1, -1)):
    a.rot(nm, (0, (0, 0, 0)), (1.4, (-25 * sz, 0, 28 * sx)), (2.6, (-30 * sz, 0, 34 * sx)))
    a.pos(nm, (0, (0, 0, 0)), (2.6, (0, -3, 0)))
for nm in ('arm_right', 'arm_left', 'bud_right', 'bud_left'):
    a.rot(nm, (0, (0, 0, 0)), (2.6, (30, 0, 0)))

m.write()
