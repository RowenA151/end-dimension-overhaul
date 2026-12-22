"""The Bellfish, the Moonfish's sister in the water: a living diving bell. Reworked after Rowen's look at the first one
(2026-12-22, "do some work on the bellfish"), which had a flat rim, plates and a cage of ribs and read as a submarine.

Now it is a fish first, after the barreleye of the real deep sea: the Moonfish's clear skin is left only over the brow,
swollen with air round a star-gold heart, and the rest has closed into a dark, soft, spotted body that tapers to the tail.
There is no seam: the dark comes up in a ragged edge and thins out over the glass. It keeps the Moonfish's round outline,
big gold-rimmed eyes, pout, white shine and two long tail streamers, now broad veils to push water with.

Model and clips in one file. Run from the repo root:  python3 scripts/models/bellfish.py
Clips: swim, glide (hanging), dart, gulp (at the surface: the brow swells full), spent (loop: its air given away, the brow a
slack little bubble in its hollow, the crest folded), give (its air goes out), hurt, death (the brow bursts, it rolls over).
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model
from waterkin_kit import *

MID = 6.5
FRONT, BACK = -7, 9


def girth(z):
    """Half the body's height over and under its middle line, and half its width, at {z}: round in front, drawn out behind."""
    t = (z + 7.6) / 16.8
    if not 0 < t < 1:
        return 0, 0, 0
    r = math.sin(math.pi * t ** 0.62) ** 0.62
    return 6.6 * r, 5.0 * r, 5.0 * r


def inside(i, j, k):
    x, y, z = i + .5, j + .5, k + .5
    up, dn, w = girth(z)
    return w > 0 and (x / w) ** 2 + (y / (up if y > 0 else dn)) ** 2 <= 1


def noise(x, y, z):
    """Slow soft spots, -1 to 1."""
    return (math.sin(1.1 * x + 0.7 * z + 1.3) * math.cos(0.9 * y - 0.8 * z) + math.sin(0.6 * z - 1.2 * y + 2.0 * abs(x) * 0.4)) / 2


def brow(x, y, z):
    """How far a place is over the edge of the dark skin: the clear brow is everything over 0. It dips in front and climbs behind."""
    return y - (-0.6 + 0.09 * (z + 3) ** 2 * (1 if z > -3 else 0.35)) - 0.8 * noise(x, y, z)


m = Model('bellfish', density=2, bounds=(2.0, 1.4, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, 0))
all_ = {(i, j, k) for i in range(-7, 7) for j in range(-7, 8) for k in range(FRONT - 1, BACK + 1) if inside(i, j, k)}
clear = {c for c in all_ if brow(c[0] + .5, c[1] + .5, c[2] + .5) > 0}
dark = all_ - clear


def film(px, py, pz, r):
    up, dn, w = girth(max(-7, min(8.6, pz)))
    side = min(1.0, math.hypot(py / max(1, up), (pz + 2) / 7))
    c = mix(mix(LILAC, CYAN, 0.5 + 0.5 * math.sin(0.5 * py + 0.35 * pz)), PALE, 0.45)
    a = 20 + 130 * side ** 4
    over = brow(px, py, pz)
    if over < 1.6:  # the dark skin thins out over the glass
        c, a = mix(VIOLET, c, max(0, over) / 1.6), max(a, 200 - 100 * max(0, over))
    if abs(px) > 1.5 and (math.hypot((py - 4.2) / 0.9, (pz + 2.6) / 1.9) < 1 or math.hypot(py - 2.7, pz + 5.0) < 0.6):
        return (*WHITE[:3], 235)
    return (c[0], c[1], c[2], min(230, a))


def freckle(x, y, z):
    """Small round lamps along its sides, in one curving row."""
    line = -1.6 + 0.035 * (z - 1) ** 2
    return z > -2.5 and abs(y - line) < 0.55 and (z + 20) % 2.0 < 1.0 and abs(x) > 0.8


def skin(px, py, pz, r):
    over = brow(px, py, pz)
    if freckle(px, py, pz):
        return lit(CYAN, r)
    c = mix(VIOLET, SLATE, min(1, max(0, -over) / 2.2))
    c = mix(c, DEEP, min(1, max(0, (pz - 2) / 7)) * 0.6)
    if py < -2.2:  # pale underneath, as fish are
        c = mix(c, LILAC, min(0.75, (-2.2 - py) * 0.3))
    n = noise(px * 1.7 + 3, py * 1.7, pz * 1.5)
    if n > 0.45:
        c = mix(c, LILAC, 0.35)
    elif n < -0.5:
        c = mix(c, INK, 0.45)
    return lit(c, r, var=4)


core = m.bone('core', body, pivot=(0, MID + 1.4, -1.6))
flesh = Material(BONE, edge=0, fn=lambda f, x, y, w, h, r: lit(mix(BONE, VIOLET, 1 - where(f, x, y, w, h)[1]), r))
core.box((0, MID + 0.9, -1.2), (1.4, 2.2, 1.8), flesh)
core.box((0, MID + 2.1, 0.4), (0.8, 1.6, 2.4), flesh)
heart = m.bone('heart', core, pivot=(0, MID + 2.4, -2.0))
heart.box((0, MID + 2.4, -2.0), (2.2, 2.2, 2.2), Material(GOLD, var=8, edge=0, glow=(*GOLD[:3], 255)))
hull = m.bone('hull', body, pivot=(0, MID - 1, 0))
plates(hull, dark, (0, MID, 0), skin, glow=lambda x, y, z: (*CYAN[:3], 255) if freckle(x, y, z) else None)
mouth = m.bone('mouth', hull, pivot=(0, MID - 1.7, -6.2))
mouth.box((0, MID - 1.7, -7.0), (2.6, 2.0, 1.4), Material(LILAC, var=6, edge=0, fn=lambda f, x, y, w, h, r:
          INK if f == 'north' and 0 < x < w - 1 and 0 < y < h - 1 else None))
for s, k in (('l', 1), ('r', -1)):
    e = m.bone(f'eye_{s}', hull, pivot=(k * 4.4, MID - 0.4, -4.0), rotation=(0, k * 26, 0))
    e.box((k * 5.0, MID - 0.3, -4.1), (1.2, 3.4, 3.4), Material(GOLD, edge=0, fn=lambda f, x, y, w, h, r:
          mix(GOLD, VIOLET, 0.35) if f not in ('east', 'west') else NONE if (d := math.hypot((x + .5) / w - .5, (y + .5) / h - .5) * 2) > 1.2
          else WHITE if (x, y) == (2, 2) else INK if d < 0.72 else GOLD))
    p1 = m.bone(f'fin_{s}', hull, pivot=(k * 4.4, MID - 2.6, -0.4), rotation=(0, -k * 28, -k * 24))
    p1.box((k * 6.0, MID - 2.6, 0.6), (3.6, 0.6, 3.4), fin(SLATE, VIOLET, 'x+' if k > 0 else 'x-', torn=0))
    p2 = m.bone(f'fin_{s}_tip', p1, pivot=(k * 7.7, MID - 2.6, 0.8))
    p2.box((k * 9.7, MID - 2.6, 1.4), (4.0, 0, 4.6), fin(VIOLET, CYAN, 'x+' if k > 0 else 'x-', glow=0.22, torn=0.5), faces=('up',))
# a soft crest, raised over a full brow and folded when it is slack
crest = m.bone('crest', hull, pivot=(0, MID + 4.2, 2.6), rotation=(-14, 0, 0))
crest.box((0, MID + 6.4, 4.6), (0, 4.6, 5.0), fin(VIOLET, CYAN, 'y+', glow=0.2), faces=('west',))
keel = m.bone('keel', hull, pivot=(0, MID - 4.2, 2.0), rotation=(16, 0, 0))
keel.box((0, MID - 5.6, 3.6), (0, 3.2, 3.8), fin(SLATE, LILAC, 'y-'), faces=('west',))
tail = m.bone('tail', hull, pivot=(0, MID, 7.6))
tail.box((0, MID, 9.2), (1.8, 2.8, 3.4), Material(DEEP, edge=0.15, var=6))
t2 = m.bone('tail_tip', tail, pivot=(0, MID, 10.6))
t2.box((0, MID, 11.4), (1.0, 2.2, 1.8), Material(SLATE, edge=0.15, var=6))
for s, k in (('u', 1), ('d', -1)):
    v1 = m.bone(f'veil_{s}', t2, pivot=(0, MID + k * 0.6, 11.8), rotation=(k * 30, 0, 0))
    v1.box((0, MID + k * 0.9, 14.0), (0, 3.2, 4.6), fin(SLATE, VIOLET, 'z', torn=0), faces=('west',))
    v2 = m.bone(f'veil_{s}_tip', v1, pivot=(0, MID + k * 0.9, 16.2), rotation=(-k * 12, 0, 0))
    v2.box((0, MID + k * 0.9, 18.6), (0, 2.6, 5.0), fin(VIOLET, CYAN, 'z', glow=0.24, torn=0.5), faces=('west',))
dome = m.bone('dome', body, pivot=(0, MID, -1.6))  # last: drawn over what is inside it
plates(dome, clear, (0, MID, 0), film, solid=dark)


def scull(a, amp, cycles, phase=0.0):
    for b, share, lag in (('tail', 0.7, 0), ('tail_tip', 0.9, 0.12), ('veil_u', 0.6, 0.24), ('veil_d', 0.6, 0.27), ('veil_u_tip', 0.9, 0.38), ('veil_d_tip', 0.9, 0.41)):
        a.wave(b, 'rotation', (0, amp * share, 0), cycles, phase - lag)


def paddles(a, amp, cycles, base=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'fin_{s}', 'rotation', (amp * 0.5, k * amp * 0.6, k * amp), cycles, 0, base=(0, -k * base, 0))
        a.wave(f'fin_{s}_tip', 'rotation', (0, 0, k * amp * 1.1), cycles, -0.18)


def slosh(a, amp, cycles):
    """The air in its brow shifts with every stroke, and the heart hangs in it."""
    a.wave('dome', 'scale', (amp, -amp * 1.3, amp * 0.7), cycles, 0, base=(1, 1, 1))
    a.wave('core', 'position', (0, 0.35, 0), cycles, -0.3)
    a.wave('heart', 'scale', (0.12, 0.12, 0.12), cycles, 0, base=(1, 1, 1))


a = m.anim('swim', 1.8)
scull(a, 24, 1)
paddles(a, 24, 1)
slosh(a, 0.03, 2)
a.wave('body', 'rotation', (4, 6, 5), 1)
a.wave('body', 'position', (0, 0.6, 0), 1, 0.25)
a.wave('crest', 'rotation', (4, 0, 6), 1, -0.2)

a = m.anim('glide', 4.0)
scull(a, 10, 1)
paddles(a, 18, 2)
slosh(a, 0.03, 2)
a.wave('body', 'rotation', (4, 0, 7), 1)
a.wave('body', 'position', (0, 0.9, 0), 1, 0.25)
a.wave('crest', 'rotation', (5, 0, 8), 1, -0.2)

a = m.anim('dart', 0.6)
scull(a, 38, 1)
paddles(a, 10, 1, base=40)
a.wave('body', 'rotation', (0, 7, 0), 1, 0.5, base=(4, 0, 0))
a.wave('crest', 'rotation', (0, 0, 4), 1, base=(-34, 0, 0))

a = m.anim('gulp', 1.6, loop=False)
a.rot('body', (0, (0, 0, 0)), (0.35, (-26, 0, 0)), (1.0, (-22, 0, 0)), (1.6, (0, 0, 0)))
a.scale('dome', (0, (0.62, 0.5, 0.62)), (0.4, (0.66, 0.54, 0.66)), (0.95, (1.1, 1.16, 1.08)), (1.25, (0.97, 0.95, 0.98)), (1.6, (1, 1, 1)))
a.scale('mouth', (0, (1, 1, 1)), (0.35, (1.4, 1.5, 1.2)), (0.9, (1.4, 1.5, 1.2)), (1.1, (1, 1, 1)), (1.6, (1, 1, 1)))
a.rot('crest', (0, (-44, 0, 0)), (0.4, (-40, 0, 0)), (0.95, (12, 0, 0)), (1.6, (0, 0, 0)))

a = m.anim('spent', 2.4)
a.wave('dome', 'scale', (0.03, 0.04, 0.03), 2, 0, base=(0.62, 0.5, 0.62))
a.wave('core', 'scale', (0, 0, 0), 1, base=(0.72, 0.72, 0.72))
a.wave('core', 'position', (0, 0.2, 0), 2, base=(0, -0.9, 0))
a.wave('crest', 'rotation', (3, 0, 3), 1, 0.1, base=(-44, 0, 0))

a = m.anim('give', 0.9, loop=False)
a.scale('dome', (0, (1, 1, 1)), (0.15, (1.1, 0.92, 1.1)), (0.35, (0.82, 0.8, 0.82)), (0.9, (0.62, 0.5, 0.62)))
a.scale('core', (0, (1, 1, 1)), (0.9, (0.72, 0.72, 0.72)))
a.pos('core', (0, (0, 0, 0)), (0.9, (0, -0.9, 0)))
a.scale('mouth', (0, (1, 1, 1)), (0.15, (1.4, 1.4, 1.3)), (0.6, (1.3, 1.3, 1.2)), (0.9, (1, 1, 1)))
a.rot('crest', (0, (0, 0, 0)), (0.15, (12, 0, 0)), (0.9, (-44, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (6, 0, 20)), (0.25, (-3, 0, -9)), (0.4, (0, 0, 0)))
a.scale('mouth', (0, (1, 1, 1)), (0.08, (1.4, 1.5, 1.2)), (0.4, (1, 1, 1)))

a = m.anim('death', 1.5, loop='hold')
a.scale('dome', (0, (1, 1, 1)), (0.12, (1.25, 1.25, 1.25)), (0.17, (0, 0, 0)), (1.5, (0, 0, 0)))
a.rot('root', (0, (0, 0, 0)), (0.2, (0, 0, 14)), (0.8, (24, 0, 70)), (1.5, (30, 0, 128)))
a.pos('root', (0, (0, 0, 0)), (0.2, (0, 0.8, 0)), (1.5, (0, -3, 0)))
a.scale('heart', (0, (1, 1, 1)), (0.2, (1.6, 1.6, 1.6)), (1.3, (0.2, 0.2, 0.2)), (1.5, (0.2, 0.2, 0.2)))
a.rot('crest', (0, (0, 0, 0)), (0.17, (20, 0, 0)), (1.2, (-50, 0, 0)), (1.5, (-50, 0, 0)))
for i, b in enumerate(('tail', 'tail_tip', 'veil_u', 'veil_d')):
    a.rot(b, (0, (0, 0, 0)), (0.3, (0, 24, 0)), (1.5, (0, -12 - 3 * i, 0)))

fresh('bellfish')
m.write()
