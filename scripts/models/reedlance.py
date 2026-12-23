"""The Reedlance, the Skylance's sister in the water. There is nowhere to race to in a lake, so it hides: the silver blade
turned round, dark and mottled, long as a Void Tendril and jointed to bend like one; the bill became a tube that snaps
open; the tall sail broke up into a row of leaves; the fork of the tail closed to a tuft. It keeps the build of a lance, the
cyan line down each flank, cut into dashes that pass for lit tendril tips, and the pale ring round its eye.

Model and clips in one file. Run from the repo root:  python3 scripts/models/reedlance.py
Clips: swim, glide, lurk (upright, nose down, swaying with the tendrils), coil (drawn into an S before it strikes, held), dart
(in a hurry), strike (at its prey), gape (the tube snaps shut on it), hurt, death.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model
from waterkin_kit import *

MID = 4.0
TEAL, REED = hexc('1a4f55'), hexc('16323f')


def dash(face, x, y, w, h):
    return face in ('east', 'west') and y == h // 2 and (x // 2) % 5 < 2


def hide(k=0.0):
    """Tendril bark: dark teal, banded and blotched, paler beneath, with lit dashes down the side."""
    def f(face, x, y, w, h, r):
        fx, fy, fz = where(face, x, y, w, h)
        if dash(face, x, y, w, h):
            return CYAN
        c = mix(REED, TEAL, 0.5 + 0.5 * math.sin(fz * 9 + k * 5))
        if face == 'down':
            c = mix(c, LILAC, 0.5)
        elif face != 'up':
            c = mix(c, LILAC, max(0, 0.35 - fy) * 1.1)
        if (x * 5 + y * 3 + int(k * 10)) % 11 == 0:
            c = mix(c, INK, 0.6)
        elif (x * 3 + y * 7) % 17 == 0:
            c = mix(c, MOSS, 0.9)
        return lit(c, r)
    return Material(TEAL, fn=f, edge=0, seed=int(k * 10), glow_fn=lambda face, x, y, w, h: (*CYAN[:3], 255) if dash(face, x, y, w, h) else None)


m = Model('reedlance', density=2, bounds=(3.4, 1.4, 0.3))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, -4))
body.box((0, MID, -4.0), (2.4, 2.8, 6.0), hide(0.1))
body.box((0, MID, -4.0), (3.0, 2.0, 5.2), hide(0.2))
head = m.bone('head', body, pivot=(0, MID, -6.9))
head.box((0, MID, -8.2), (2.2, 2.4, 3.0), hide(0.3))
snout = m.bone('snout', head, pivot=(0, MID, -9.6))
snout.box((0, MID + 0.1, -10.9), (1.0, 1.3, 8.8), hide(0.4))
jaw = m.bone('jaw', snout, pivot=(0, MID - 0.3, -14.6))
jaw.box((0, MID - 0.4, -15.7), (1.4, 0.7, 2.2), Material(LILAC, var=6, edge=0))
lip = m.bone('lip', snout, pivot=(0, MID + 0.4, -14.6))
lip.box((0, MID + 0.45, -15.5), (1.4, 0.8, 1.8), hide(0.5))
for s, k in (('l', 1), ('r', -1)):
    e = m.bone(f'eye_{s}', head, pivot=(k * 1.1, MID + 0.5, -8.4))
    e.box((k * 1.2, MID + 0.5, -8.4), (0.5, 1.5, 1.5), Material(PALE, var=0, edge=0, fn=lambda f, x, y, w, h, r: INK if f in ('east', 'west') and x == 1 else PALE))
    p = m.bone(f'fin_{s}', body, pivot=(k * 1.4, MID - 0.4, -5.0), rotation=(0, -k * 30, -k * 20))
    p.box((k * 2.9, MID - 0.4, -4.4), (3.0, 0, 2.6), fin(TEAL, CYAN, 'x+' if k > 0 else 'x-', glow=0.2), faces=('up',))
barbel = m.bone('barbel', snout, pivot=(0, MID - 0.6, -13.6), rotation=(20, 0, 0))
barbel.box((0, MID - 1.7, -13.6), (0, 2.2, 1.0), fin(TEAL, CYAN, 'y-', glow=0.35), faces=('west',))


def leaf(bone, name, y, z, size, up=1):
    b = m.bone(name, bone, pivot=(0, y, z), rotation=(up * 32, 0, 0))
    b.box((0, y + up * size / 2, z), (0, size, 1.6), fin(REED, CYAN, 'y+' if up > 0 else 'y-', torn=0.6, glow=0.25), faces=('west',))


leaf(body, 'leaf_1', MID + 1.2, -5.4, 2.6)
leaf(body, 'leaf_2', MID + 1.2, -2.8, 3.2)
prev, z = body, -1.2
SEGS = [(2.6, 2.4, 5.0), (2.2, 2.0, 5.0), (1.7, 1.6, 4.6), (1.2, 1.2, 4.2)]
for i, (w, h, l) in enumerate(SEGS):
    b = m.bone(f'body_{i + 2}', prev, pivot=(0, MID, z))
    b.box((0, MID, z + l / 2 - 0.15), (w, h, l + 0.3), hide(0.6 + 0.1 * i))
    leaf(b, f'leaf_{i + 3}', MID + h / 2 - 0.2, z + l * 0.5, (3.4, 3.0, 2.4, 2.0)[i])
    if i in (1, 3):
        leaf(b, f'under_{i}', MID - h / 2 + 0.2, z + l * 0.6, 2.0, -1)
    prev, z = b, z + l
tail = m.bone('tail', prev, pivot=(0, MID, z))
for n, (rx, ry, ln) in enumerate(((0, 0, 5.6), (20, 0, 4.6), (-20, 0, 4.6))):
    t = m.bone(f'tuft_{n + 1}', tail, pivot=(0, MID, z), rotation=(rx, ry, 0))
    t.box((0, MID, z + ln / 2), (0, 1.8, ln), fin(TEAL, CYAN, 'z', torn=0.4, glow=0.3), faces=('west',))

CHAIN = ('body_2', 'body_3', 'body_4', 'body_5', 'tail')
LEAVES = ('leaf_1', 'leaf_2', 'leaf_3', 'leaf_4', 'leaf_5', 'leaf_6')


def snake(a, amp, cycles, phase=0.0, axis=1):
    """A bend that runs from the head back, growing on the way: an eel's stroke where the Skylance only beats its tail."""
    for i, b in enumerate(('body',) + CHAIN):
        v = [0, 0, 0]
        v[axis] = amp * (0.25 if i == 0 else 0.45 + 0.17 * i)
        a.wave(b, 'rotation', v, cycles, phase - 0.12 * i)


def leaves(a, amp, cycles):
    for i, b in enumerate(LEAVES):
        a.wave(b, 'rotation', (amp, 0, amp * 0.7), cycles, -0.1 * i)


def fins(a, amp, cycles, swept=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'fin_{s}', 'rotation', (amp * 0.4, 0, k * amp), cycles, 0.1 * k, base=(0, -k * swept, 0))


a = m.anim('swim', 1.8)
snake(a, 17, 1)
leaves(a, 9, 1)
fins(a, 12, 2)

a = m.anim('glide', 4.0)
snake(a, 6, 1)
leaves(a, 7, 1)
fins(a, 16, 3)
a.wave('body', 'position', (0, 0.5, 0), 1)
a.wave('jaw', 'rotation', (5, 0, 0), 2)

a = m.anim('lurk', 5.0)
a.wave('root', 'rotation', (3, 0, 4), 1, base=(86, 0, 0))
a.wave('root', 'position', (0, 0.6, 0), 2, base=(0, 16.5, 0))
snake(a, 7, 1)
leaves(a, 12, 1)
fins(a, 10, 4)
a.wave('jaw', 'rotation', (4, 0, 0), 2)

a = m.anim('coil', 0.6, loop='hold')
for i, (b, yaw) in enumerate(zip(('body',) + CHAIN, (-16, 34, 38, -30, -42, -30))):
    a.rot(b, (0, (0, 0, 0)), (0.45, (0, yaw, 0)), (0.6, (0, yaw * 1.04, 0)))
a.rot('head', (0, (0, 0, 0)), (0.45, (0, 14, 0)), (0.6, (0, 14, 0)))
a.pos('root', (0, (0, 0, 0)), (0.6, (0, 0, 4)))
for b in LEAVES:
    a.rot(b, (0, (0, 0, 0)), (0.5, (34, 0, 0)), (0.6, (34, 0, 0)))
for s, k in (('l', 1), ('r', -1)):
    a.rot(f'fin_{s}', (0, (0, 0, 0)), (0.45, (0, k * 24, k * 26)), (0.6, (0, k * 24, k * 26)))

a = m.anim('dart', 0.4)
snake(a, 15, 1)
fins(a, 3, 1, swept=46)
for b in LEAVES:
    a.rot(b, (0, (42, 0, 0)), (0.4, (42, 0, 0)))
a.rot('jaw', (0, (26, 0, 0)), (0.4, (26, 0, 0)))
a.rot('lip', (0, (-20, 0, 0)), (0.4, (-20, 0, 0)))

# its strike: straight as a spear behind a tube held wide open
a = m.anim('strike', 0.4)
snake(a, 6, 2)
fins(a, 3, 1, swept=58)
for b in LEAVES:
    a.rot(b, (0, (46, 0, 0)), (0.4, (46, 0, 0)))
a.rot('jaw', (0, (50, 0, 0)), (0.4, (50, 0, 0)))
a.rot('lip', (0, (-40, 0, 0)), (0.4, (-40, 0, 0)))
a.pos('snout', (0, (0, 0, -2.0)), (0.4, (0, 0, -2.0)))

# and the snap at what it meets: shut at once, the shock running back through it
a = m.anim('gape', 0.5, loop=False)
a.rot('jaw', (0, (50, 0, 0)), (0.05, (-8, 0, 0)), (0.16, (6, 0, 0)), (0.3, (0, 0, 0)), (0.5, (0, 0, 0)))
a.rot('lip', (0, (-40, 0, 0)), (0.05, (6, 0, 0)), (0.16, (-4, 0, 0)), (0.3, (0, 0, 0)), (0.5, (0, 0, 0)))
a.pos('snout', (0, (0, 0, -2.0)), (0.05, (0, 0, -2.6)), (0.2, (0, 0, 0.8)), (0.5, (0, 0, 0)))
for i, b in enumerate(('head',) + CHAIN):
    a.rot(b, (0, (0, 0, 0)), (0.08 + 0.03 * i, (0, 20 if i % 2 else -20, 0)), (0.24 + 0.03 * i, (0, -9 if i % 2 else 9, 0)), (0.5, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.08, (8, 18, 16)), (0.22, (-4, -10, -8)), (0.4, (0, 0, 0)))
for i, b in enumerate(CHAIN):
    a.rot(b, (0, (0, 0, 0)), (0.1 + 0.02 * i, (0, -24, 0)), (0.26, (0, 16, 0)), (0.4, (0, 0, 0)))

a = m.anim('death', 1.5, loop='hold')
a.rot('root', (0, (0, 0, 0)), (0.5, (-10, 10, 60)), (1.5, (-14, 24, 172)))
for i, b in enumerate(CHAIN):
    a.rot(b, (0, (0, 0, 0)), (0.4 + 0.08 * i, (0, 26, 0)), (1.5, (6, 12, 0)))
a.rot('jaw', (0, (0, 0, 0)), (0.4, (40, 0, 0)), (1.5, (30, 0, 0)))
for b in LEAVES:
    a.rot(b, (0, (0, 0, 0)), (1.5, (46, 0, 0)))

fresh('reedlance')
m.write()
