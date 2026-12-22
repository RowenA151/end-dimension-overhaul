"""The Tideray, the Skyray's sister in the water. Its wings, no longer needed to glide, drew in to a round disc that
ripples from front to back where the Skyray flaps; the rolled head fins became a shovel for turning over silt; the whip of
a tail thickened to a paddle; the eyes climbed on top, since it lies on the reef with its belly down. It keeps the navy
hide and cyan specks, which grew into lit rings, and the cyan tips.

Model and clips in one file. Run from the repo root:  python3 scripts/models/tideray.py
Clips: swim (the edge ripples), glide (coasting), rest (flat on the reef, breathing), dart (hard ripple, disc swept),
stir (a shuffle that throws silt over its back), hurt, death.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model
from waterkin_kit import *

Y = 1.6
RX, RZ, CZ = 11.0, 9.0, 0.5
RINGS = [(0, -1.6, 1.7), (3.4, 2.2, 1.6), (-3.4, 2.2, 1.6), (5.8, -2.6, 1.7), (-5.8, -2.6, 1.7), (7.4, 1.6, 1.4), (-7.4, 1.6, 1.4),
         (0, 5.0, 1.3), (4.4, 6.0, 1.1), (-4.4, 6.0, 1.1), (2.8, -5.4, 1.1), (-2.8, -5.4, 1.1), (8.8, -0.9, 0.9), (-8.8, -0.9, 0.9)]


def ring(px, pz):
    """1 on a ring's lit line, 2 in its dark eye, 0 off it."""
    for x, z, rad in RINGS:
        d = math.hypot(px - x, pz - z)
        if d < rad * 0.55:
            return 2
        if d < rad:
            return 1
    return 0


def hide(o, s, seed=0):
    """Back: slate with rings, the disc's edge pale lilac to cyan. Belly: bone, dusky to the rim."""
    def spot(face, x, y, w, h):
        fx, _, fz = where(face, x, y, w, h)
        return o[0] + s[0] * fx, o[2] + s[2] * fz

    def f(face, x, y, w, h, r):
        px, pz = spot(face, x, y, w, h)
        out = math.hypot(px / RX, (pz - CZ) / RZ)
        if face == 'down':
            return lit(mix(BONE, SLATE, min(1, max(0, out - 0.45) * 1.5)), r)
        if face != 'up':
            return lit(mix(SLATE, LILAC, 0.25 + 0.5 * max(0, out - 0.6)), r, 0.85)
        k = ring(px, pz)
        if k:
            return CYAN if k == 1 else lit(INK, r)
        if out > 0.94:
            return lit(mix(LILAC, PALE, 0.4), r)
        c = mix(mix(SLATE, DEEP, 0.55), SLATE, min(1, out * 1.1))
        m = math.sin(px * 1.3 + 2) * math.sin(pz * 1.1 - 1) + 0.4 * math.sin(px * 3.1 - pz * 2.3)
        if m > 0.55:
            c = mix(c, MOSS, 0.5)
        elif m < -0.7:
            c = mix(c, LILAC, 0.22)
        if out > 0.84:
            c = mix(c, LILAC, 0.45)
        return lit(c, r)
    return Material(SLATE, fn=f, edge=0, seed=seed, glow_fn=lambda face, x, y, w, h: (*CYAN[:3], 255)
                    if face == 'up' and ring(*spot(face, x, y, w, h)) == 1 else None)


m = Model('tideray', density=2, bounds=(2.2, 1.0, 0.2))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, Y, 0))


def slab(bone, x0, x1, z0, z1, y, h, seed=0):
    o = (min(x0, x1), y - h / 2, z0)
    s = (abs(x1 - x0), h, z1 - z0)
    bone.cube(o, s, hide(o, s, seed))


slab(body, -2.5, 2.5, -7.5, 8.5, Y, 2.2)
slab(body, -1.5, 1.5, -5.0, 6.0, Y + 1.35, 0.7, 1)
# The disc's halves in five strips from front to back, each an inner and an outer plate cut to a round outline.
STRIPS = [(-7.5, -4.5), (-4.5, -1.5), (-1.5, 1.5), (1.5, 4.5), (4.5, 8.0)]
for s, k in (('l', 1), ('r', -1)):
    for i, (z0, z1) in enumerate(STRIPS):
        reach = max(abs(z0 - CZ), abs(z1 - CZ)) * 0.55 + min(abs(z0 - CZ), abs(z1 - CZ)) * 0.45 if z0 * z1 > 0 else 0.6
        edge = round(RX * math.sqrt(max(0.12, 1 - (reach / RZ) ** 2)) * 2) / 2
        half = 2.5 + (edge - 2.5) * 0.52
        a = m.bone(f'disc_{s}{i + 1}', body, pivot=(k * 2.5, Y, (z0 + z1) / 2))
        slab(a, k * 2.5, k * half, z0, z1, Y - 0.05, 1.5 - 0.02 * i)
        b = m.bone(f'edge_{s}{i + 1}', a, pivot=(k * half, Y, (z0 + z1) / 2))
        slab(b, k * half, k * edge, z0 + (0.5 if i == 0 else 0), z1 - (0.5 if i == 4 else 0), Y - 0.1, 0.8 - 0.02 * i)
head = m.bone('head', body, pivot=(0, Y, -7))
o, s_ = (-2.0, Y - 0.9, -9.0), (4.0, 1.6, 1.6)
head.cube(o, s_, hide(o, s_))
for s, k in (('l', 1), ('r', -1)):
    e = m.bone(f'eye_{s}', head, pivot=(k * 1.9, Y + 1.2, -5.6))
    e.box((k * 1.9, Y + 1.5, -5.6), (1.6, 1.4, 2.0), Material(SLATE, var=6, edge=0))
    e.box((k * 2.5, Y + 1.7, -5.7), (0.7, 0.9, 1.4), Material(GOLD, edge=0, var=0,
          fn=lambda f, x, y, w, h, r: INK if f in ('east', 'west') and 0 < x < w - 1 else GOLD, glow_fn=lambda f, x, y, w, h: None))
    sh = m.bone(f'shovel_{s}', head, pivot=(k * 1.2, Y - 0.2, -8.8), rotation=(6, k * 10, 0))
    sh.box((k * 1.3, Y - 0.3, -10.1), (2.0, 0.7, 2.8), fin(SLATE, CYAN, 'z-', torn=0.2, glow=0.22))
    pv = m.bone(f'pelvic_{s}', body, pivot=(k * 1.6, Y - 0.2, 7.6), rotation=(0, k * 22, 0))
    pv.box((k * 1.9, Y - 0.2, 9.2), (2.2, 0.5, 3.4), fin(SLATE, LILAC, 'z', torn=0.3))
prev, z = body, 8.0
for i, (w, h, l) in enumerate(((1.8, 1.6, 4.0), (1.4, 1.3, 4.0), (1.0, 1.0, 4.0))):
    t = m.bone(f'tail_{i + 1}', prev, pivot=(0, Y, z))
    t.box((0, Y, z + l / 2 - 0.1), (w, h, l + 0.2), Material(SLATE, edge=0, fn=lambda f, x, y, ww, hh, r, i=i:
          lit(mix(LILAC if (int(where(f, x, y, ww, hh)[2] * 8) % 4 == 0) else SLATE, DEEP, 0.25 * i), r)))
    if i == 1:
        t.box((0, Y + 1.1, z + 1.6), (0.35, 1.2, 2.6), Material(PALE, var=6, edge=0))
    prev, z = t, z + l
paddle = m.bone('paddle', prev, pivot=(0, Y, z))
paddle.box((0, Y, z + 1.9), (0, 4.4, 4.2), fin(SLATE, CYAN, 'z', torn=0.3, glow=0.3), faces=('west',))


def ripple(a, up, cycles, base=0.0, lag=0.16, sweep=0.0):
    """A wave that runs back along the disc's edge; the inner plates carry a third of it."""
    for s, k in (('l', 1), ('r', -1)):
        for i in range(5):
            grow = 0.65 + 0.12 * i
            a.wave(f'disc_{s}{i + 1}', 'rotation', (0, 0, k * up * 0.45 * grow), cycles, -lag * i, base=(0, k * sweep, k * base * 0.5))
            a.wave(f'edge_{s}{i + 1}', 'rotation', (0, 0, k * up * grow), cycles, -lag * i - 0.1, base=(0, 0, k * base))


def trail(a, y, cycles, x=0.0, phase=0.0):
    for i, b in enumerate(('tail_1', 'tail_2', 'tail_3', 'paddle')):
        a.wave(b, 'rotation', (x, y * (0.6 + 0.3 * i), 0), cycles, phase - 0.13 * i)


def shovels(a, amp, cycles):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'shovel_{s}', 'rotation', (amp, k * amp * 0.4, 0), cycles, 0.12 * k)


a = m.anim('swim', 1.6)
ripple(a, 26, 1)
trail(a, 7, 1)
shovels(a, 4, 1)
a.wave('body', 'position', (0, 0.45, 0), 1, 0.2)
a.wave('body', 'rotation', (2.5, 0, 0), 1)

a = m.anim('glide', 4.0)
ripple(a, 9, 2, base=7)
trail(a, 5, 1)
shovels(a, 4, 2)
a.wave('body', 'rotation', (2, 0, 5), 1, 0.2)
a.wave('body', 'position', (0, 0.4, 0), 1)

a = m.anim('rest', 4.0)
for s, k in (('l', 1), ('r', -1)):
    for i in range(5):
        a.wave(f'disc_{s}{i + 1}', 'rotation', (0, 0, k * 1.5), 1, 0.1, base=(0, 0, -k * 5))
        a.wave(f'edge_{s}{i + 1}', 'rotation', (0, 0, k * 5), 1, -0.14 * i, base=(0, 0, -k * 3))
    a.wave(f'eye_{s}', 'position', (0, 0.35, 0), 1, 0.1 * k)
    a.rot(f'eye_{s}', (0, (0, 0, 0)), (1.4, (0, 0, 0)), (1.6, (0, k * 24, 0)), (2.6, (0, k * 24, 0)), (2.8, (0, -k * 10, 0)), (3.6, (0, 0, 0)), (4.0, (0, 0, 0)))
a.wave('body', 'scale', (0.015, 0.07, 0.01), 1, 0, base=(1, 1, 1))
a.wave('body', 'position', (0, 0, 0), 1, base=(0, -0.4, 0))
trail(a, 3, 1)

a = m.anim('dart', 0.5)
ripple(a, 34, 1, sweep=-9, lag=0.12)
trail(a, 14, 1)
a.wave('body', 'rotation', (4, 0, 0), 1)

a = m.anim('stir', 1.6, loop=False)
for s, k in (('l', 1), ('r', -1)):
    for i in range(5):
        d = 0.05 * i
        a.rot(f'disc_{s}{i + 1}', (0, (0, 0, 0)), (0.2 + d, (0, 0, k * 22)), (0.4 + d, (0, 0, -k * 10)), (0.65 + d, (0, 0, k * 24)), (0.9 + d, (0, 0, -k * 10)), (1.6, (0, 0, 0)))
        a.rot(f'edge_{s}{i + 1}', (0, (0, 0, 0)), (0.27 + d, (0, 0, k * 40)), (0.48 + d, (0, 0, -k * 16)), (0.72 + d, (0, 0, k * 42)), (0.98 + d, (0, 0, -k * 14)), (1.6, (0, 0, 0)))
a.rot('body', (0, (0, 0, 0)), (0.3, (3, 6, 0)), (0.7, (3, -6, 0)), (1.1, (0, 3, 0)), (1.6, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (-12, 0, 18)), (0.25, (5, 0, -8)), (0.4, (0, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    for i in range(5):
        a.rot(f'edge_{s}{i + 1}', (0, (0, 0, 0)), (0.1, (0, 0, k * 46)), (0.4, (0, 0, 0)))
a.rot('tail_1', (0, (0, 0, 0)), (0.1, (30, 0, 0)), (0.4, (0, 0, 0)))

a = m.anim('death', 1.5, loop='hold')
a.rot('root', (0, (0, 0, 0)), (0.5, (-20, 0, 60)), (1.1, (-8, 20, 168)), (1.5, (0, 26, 180)))
a.pos('root', (0, (0, 0, 0)), (0.6, (0, 3, 0)), (1.5, (0, 3.2, 0)))
for s, k in (('l', 1), ('r', -1)):
    for i in range(5):
        a.rot(f'disc_{s}{i + 1}', (0, (0, 0, 0)), (0.5, (0, 0, k * 26)), (1.5, (0, 0, k * 16)))
        a.rot(f'edge_{s}{i + 1}', (0, (0, 0, 0)), (0.6, (0, 0, k * 40)), (1.5, (0, 0, k * 34)))
for i in range(3):
    a.rot(f'tail_{i + 1}', (0, (0, 0, 0)), (0.5 + 0.1 * i, (18, 12, 0)), (1.5, (-8, 10, 0)))

fresh('tideray')
m.write()
