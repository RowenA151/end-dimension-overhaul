"""The Bellfish, the Moonfish's sister in the water: a living diving bell. A bubble is no use for floating down there, but
it is air. The lower half of the old see-through skin thickened into a dark plated hull that weighs it down, four ribs
grew up over the bubble to hold it, and the two long streamers shortened to a sculling tail. It keeps the clear dome with
its white shine, the small silver fish curled inside round a star-gold heart, the gold-rimmed eyes and the pout.

Model and clips in one file. Run from the repo root:  python3 scripts/models/bellfish.py
Clips: swim, glide (hanging), dart, gulp (at the surface: the dome swells full), spent (loop: its air given away, the dome a
third the size and the ribs folded in), give (a string of its air goes out), hurt, death (the dome bursts, the hull sinks).
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model
from waterkin_kit import *

MID, RX, RY, RZ = 6.0, 5.5, 6.0, 6.5
RIM = -1  # the hull is every cell under this height, from the middle

m = Model('bellfish', density=2, bounds=(1.8, 1.4, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, MID, 0))
all_ = heap(RX, RY, RZ)
low = {c for c in all_ if c[1] < RIM}


def film(px, py, pz, r):
    nx, ny, nz = px / RX, py / RY, pz / RZ
    side = min(1.0, math.hypot(ny, nz))
    c = mix(mix(LILAC, CYAN, 0.5 + 0.5 * math.sin(3.2 * ny + 2.1 * nz + 0.6)), PALE, 0.5)
    a = 18 + 150 * side ** 5
    if abs(nx) > 0.25:
        if math.hypot((ny - 0.60) / 0.15, (nz + 0.10) / 0.28) < 1 or math.hypot(ny - 0.36, nz + 0.58) < 0.09:
            return (*WHITE[:3], 230)
    return (c[0], c[1], c[2], min(225, a))


def plate(px, py, pz, r):
    """Overlapping scutes in rows, pale at each lower edge, a lit cyan rim where the bubble sits."""
    if py > RIM - 0.01:  # the deck the bubble stands on
        return lit(CYAN if math.hypot(px / RX, pz / RZ) > 0.86 else INK, r)
    if py > RIM - 0.6:
        return lit(CYAN, r)
    row = int((-py) // 1.5)
    turn = math.atan2(px, -pz) * 3.2 + (row % 2) * 0.5
    edge = (-py) % 1.5 > 1.0
    gap = abs(turn % 1.0 - 0.5) > 0.40
    c = mix(SLATE, DEEP, min(1, -py / RY))
    if gap:
        c = INK
    elif edge:
        c = mix(c, LILAC, 0.5)
    return lit(c, r)


core = m.bone('core', body, pivot=(0, MID + 1.2, 0))
flesh = Material(BONE, edge=0, fn=lambda f, x, y, w, h, r: lit(SLATE if f == 'up' else mix(BONE, VIOLET, max(0, where(f, x, y, w, h)[1] - 0.4)), r))
core.box((0, MID + 1.3, 0.4), (1.6, 2.6, 3.6), flesh)
core.box((0, MID + 1.5, 2.7), (1.0, 1.4, 1.4), flesh)
core.box((0, MID + 1.6, 4.0), (0, 2.6, 1.6), fin(SLATE, CYAN, 'z'), faces=('west',))
core.box((0, MID + 1.3, -1.9), (1.2, 1.8, 1.2), flesh)
heart = m.bone('heart', core, pivot=(0, MID + 1.1, 0.4))
heart.box((0, MID + 1.1, 0.4), (2.3, 1.5, 1.5), Material(GOLD, var=8, edge=0, glow=(*GOLD[:3], 255)))
hull = m.bone('hull', body, pivot=(0, MID - 1, 0))
plates(hull, low, (0, MID, 0), plate, glow=lambda x, y, z: (*CYAN[:3], 255) if RIM - 0.6 < y < RIM - 0.01 else None)
keel = m.bone('keel', hull, pivot=(0, MID - 5.6, 0))
keel.box((0, MID - 6.2, 0.4), (1.6, 1.4, 5.0), Material(DEEP, var=6, edge=0.3))
keel.box((0, MID - 7.6, 1.2), (0, 1.8, 4.0), fin(SLATE, LILAC, 'y-'), faces=('west',))
mouth = m.bone('mouth', hull, pivot=(0, MID - 1.8, -5.6))
mouth.box((0, MID - 1.9, -6.3), (2.4, 1.8, 1.2), Material(LILAC, var=6, edge=0, fn=lambda f, x, y, w, h, r:
          INK if f == 'north' and 0 < x < w - 1 and 0 < y < h - 1 else None))
for s, k in (('l', 1), ('r', -1)):
    e = m.bone(f'eye_{s}', hull, pivot=(k * 4.2, MID - 0.6, -3.6), rotation=(0, k * 34, 0))
    e.box((k * 4.4, MID - 0.5, -3.6), (1.0, 2.8, 2.8), Material(GOLD, edge=0, fn=lambda f, x, y, w, h, r:
          GOLD if f not in ('east', 'west') else NONE if (d := math.hypot((x + .5) / w - .5, (y + .5) / h - .5) * 2) > 1.25
          else WHITE if (x, y) == (2, 1) else INK if d < 0.7 else GOLD))
    p1 = m.bone(f'fin_{s}', hull, pivot=(k * 5.2, MID - 2.4, -0.6), rotation=(0, -k * 20, -k * 14))
    p1.box((k * 6.8, MID - 2.4, 0.2), (3.4, 0.7, 3.2), fin(SLATE, LILAC, 'x+' if k > 0 else 'x-', torn=0))
    p2 = m.bone(f'fin_{s}_tip', p1, pivot=(k * 8.4, MID - 2.4, 0.4))
    p2.box((k * 9.5, MID - 2.4, 0.7), (2.4, 0, 3.0), fin(LILAC, CYAN, 'x+' if k > 0 else 'x-', glow=0.3), faces=('up',))
# Four ribs stand up from the rim and curl in over the dome, in three links each.
RIB = Material(SLATE, edge=0, fn=lambda f, x, y, w, h, r: lit(mix(SLATE, LILAC, 0.35 + 0.4 * where(f, x, y, w, h)[1]), r))
for n, yaw in (('fl', 45), ('fr', -45), ('bl', 135), ('br', -135)):
    b1 = m.bone(f'rib_{n}', hull, pivot=(0, MID - 1, 0), rotation=(0, -yaw, 0))
    b1.box((0, MID + 0.7, -6.1), (0.9, 3.6, 0.8), RIB)
    b2 = m.bone(f'rib_{n}_mid', b1, pivot=(0, MID + 2.4, -6.1), rotation=(-34, 0, 0))
    b2.box((0, MID + 3.8, -6.1), (0.8, 3.0, 0.7), RIB)
    b3 = m.bone(f'rib_{n}_tip', b2, pivot=(0, MID + 5.2, -6.1), rotation=(-32, 0, 0))
    b3.box((0, MID + 6.4, -6.1), (0.6, 2.6, 0.5), Material(CYAN, var=6, edge=0, glow_fn=lambda f, x, y, w, h: (*CYAN[:3], 255) if where(f, x, y, w, h)[1] > 0.5 else None))
tail = m.bone('tail', hull, pivot=(0, MID - 2, 5.4))
tail.box((0, MID - 2, 6.8), (1.8, 2.6, 3.2), Material(SLATE, edge=0.2, var=6))
t2 = m.bone('tail_tip', tail, pivot=(0, MID - 2, 8.2))
t2.box((0, MID - 2, 9.2), (1.0, 1.8, 2.2), Material(DEEP, edge=0.2, var=6))
for s, k in (('u', 1), ('d', -1)):
    lobe = m.bone(f'lobe_{s}', t2, pivot=(0, MID - 2, 9.8), rotation=(k * 24, 0, 0))
    lobe.box((0, MID - 2 + k * 0.6, 12.0), (0, 2.6, 4.4), fin(SLATE, CYAN, 'z', glow=0.28), faces=('west',))
dome = m.bone('dome', body, pivot=(0, MID - 1, 0))  # last: drawn over what is inside it
plates(dome, all_ - low, (0, MID, 0), film, solid=low)


def scull(a, amp, cycles, phase=0.0):
    for b, share, lag in (('tail', 0.7, 0), ('tail_tip', 1.0, 0.13), ('lobe_u', 0.6, 0.24), ('lobe_d', 0.6, 0.27)):
        a.wave(b, 'rotation', (0, amp * share, 0), cycles, phase - lag)


def paddles(a, amp, cycles, base=0.0):
    for s, k in (('l', 1), ('r', -1)):
        a.wave(f'fin_{s}', 'rotation', (amp * 0.5, k * amp * 0.6, k * amp), cycles, 0, base=(0, -k * base, 0))
        a.wave(f'fin_{s}_tip', 'rotation', (0, 0, k * amp * 1.1), cycles, -0.18)


def slosh(a, amp, cycles):
    a.wave('dome', 'scale', (amp, -amp * 1.3, amp * 0.7), cycles, 0, base=(1, 1, 1))
    a.wave('core', 'position', (0, 0.35, 0), cycles, -0.3)
    a.wave('core', 'rotation', (0, 7, 0), cycles, -0.2)
    a.wave('heart', 'scale', (0.12, 0.12, 0.12), cycles, 0, base=(1, 1, 1))


RIBS = ('fl', 'fr', 'bl', 'br')
a = m.anim('swim', 1.8)
scull(a, 24, 1)
paddles(a, 24, 1)
slosh(a, 0.03, 2)
a.wave('body', 'rotation', (4, 0, 5), 1)
a.wave('body', 'position', (0, 0.6, 0), 1, 0.25)

a = m.anim('glide', 4.0)
scull(a, 9, 1)
paddles(a, 16, 2)
slosh(a, 0.03, 2)
a.wave('body', 'rotation', (3, 0, 8), 1)
a.wave('body', 'position', (0, 0.9, 0), 1, 0.25)

a = m.anim('dart', 0.6)
scull(a, 38, 1)
paddles(a, 10, 1, base=40)
a.wave('body', 'rotation', (0, 5, 0), 1, 0.5, base=(4, 0, 0))

a = m.anim('gulp', 1.6, loop=False)
a.rot('body', (0, (0, 0, 0)), (0.35, (-26, 0, 0)), (1.0, (-22, 0, 0)), (1.6, (0, 0, 0)))
a.scale('dome', (0, (0.55, 0.45, 0.55)), (0.4, (0.6, 0.5, 0.6)), (0.95, (1.1, 1.2, 1.1)), (1.25, (0.96, 0.94, 0.97)), (1.6, (1, 1, 1)))
a.scale('mouth', (0, (1, 1, 1)), (0.35, (1.5, 1.6, 1.2)), (0.9, (1.5, 1.6, 1.2)), (1.1, (1, 1, 1)), (1.6, (1, 1, 1)))
for n in RIBS:
    a.rot(f'rib_{n}_mid', (0, (-22, 0, 0)), (0.4, (-20, 0, 0)), (0.95, (10, 0, 0)), (1.6, (0, 0, 0)))

a = m.anim('spent', 2.4)
a.wave('dome', 'scale', (0.02, 0.03, 0.02), 2, 0, base=(0.55, 0.42, 0.55))
a.wave('core', 'scale', (0, 0, 0), 1, base=(0.7, 0.7, 0.7))
a.wave('core', 'position', (0, 0.2, 0), 2, base=(0, -1.0, 0))
for n in RIBS:
    a.wave(f'rib_{n}_mid', 'rotation', (2, 0, 0), 1, 0.1, base=(-24, 0, 0))
    a.wave(f'rib_{n}_tip', 'rotation', (2, 0, 0), 1, 0, base=(-16, 0, 0))

a = m.anim('give', 0.9, loop=False)
a.scale('dome', (0, (1, 1, 1)), (0.15, (1.12, 0.9, 1.12)), (0.35, (0.8, 0.8, 0.8)), (0.9, (0.55, 0.42, 0.55)))
a.scale('core', (0, (1, 1, 1)), (0.9, (0.7, 0.7, 0.7)))
a.pos('core', (0, (0, 0, 0)), (0.9, (0, -1.0, 0)))
a.scale('mouth', (0, (1, 1, 1)), (0.15, (1.5, 1.5, 1.3)), (0.6, (1.3, 1.4, 1.2)), (0.9, (1, 1, 1)))
for n in RIBS:
    a.rot(f'rib_{n}_mid', (0, (0, 0, 0)), (0.15, (10, 0, 0)), (0.9, (-24, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (6, 0, 20)), (0.25, (-3, 0, -9)), (0.4, (0, 0, 0)))
for n in RIBS:
    a.rot(f'rib_{n}', (0, (0, 0, 0)), (0.08, (12, 0, 0)), (0.2, (-5, 0, 0)), (0.4, (0, 0, 0)))

a = m.anim('death', 1.5, loop='hold')
a.scale('dome', (0, (1, 1, 1)), (0.12, (1.3, 1.3, 1.3)), (0.17, (0, 0, 0)), (1.5, (0, 0, 0)))
a.rot('root', (0, (0, 0, 0)), (0.2, (0, 0, 14)), (0.8, (24, 0, 70)), (1.5, (30, 0, 118)))
a.pos('root', (0, (0, 0, 0)), (0.2, (0, 0.8, 0)), (1.5, (0, -3, 0)))
a.scale('heart', (0, (1, 1, 1)), (0.2, (1.6, 1.6, 1.6)), (1.3, (0.2, 0.2, 0.2)), (1.5, (0.2, 0.2, 0.2)))
for i, n in enumerate(RIBS):
    a.rot(f'rib_{n}', (0, (0, 0, 0)), (0.17, (26, 0, 0)), (1.2, (40 + 4 * i, 0, 0)), (1.5, (40 + 4 * i, 0, 0)))
for b in ('tail', 'tail_tip'):
    a.rot(b, (0, (0, 0, 0)), (0.3, (0, 26, 0)), (1.5, (0, -14, 0)))

fresh('bellfish')
m.write()
