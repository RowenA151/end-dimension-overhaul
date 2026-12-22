"""The Deepwisp, the Puffwisp's sister in the water. With water to hold it up it lost its gas: the round sac flattened to a
wide bell that swims by clenching, the stubby frill became a skirt of eight lappets, and the five short tendrils grew
long and stinging, round a knot of frilled arms. It keeps the pale violet membrane with its veins and the pink heart, and
wears lamps along its rim, since no sky lights it.

Model and clips in one file. Run from the repo root:  python3 scripts/models/deepwisp.py
Clips: swim (one clench of the bell a loop: closed by 0.35 s, open again by 1.6 s, WaterKin times its push by it), sink (open
and still, tendrils trailing up), clench (one hard clench that throws the water up), sting, hurt, death.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model
from waterkin_kit import *

TOP = 27.0
PINK = hexc('ffd9fb')
m = Model('deepwisp', density=1, bounds=(2.2, 2.4, 0.9))
root = m.bone('root', pivot=(0, 20, 0))
body = m.bone('body', root, pivot=(0, 20, 0))


def membrane(face, x, y, w, h, r):
    fx, fy, fz = where(face, x, y, w, h)
    px, pz = (fx - 0.5) * w, (fz - 0.5) * h if face in ('up', 'down') else (fz - 0.5) * w
    if face == 'up':
        turn = math.atan2(px, pz) / (2 * math.pi) * 8
        if abs(turn - round(turn)) < 0.09 and math.hypot(px, pz) > 2.5:
            return (*LILAC[:3], 200)  # eight veins run down from the crown
    if r.random() < 0.05:
        return (*PALE[:3], 210)
    c = mix(hexc('b89ae8'), VIOLET, 1 - fy if face not in ('up', 'down') else 0.25)
    return lit(c, r, a=128)


SAC = Material(LILAC, fn=membrane, edge=0)
heart = m.bone('heart', body, pivot=(0, 22.5, 0))
heart.box((0, 22.5, 0), (3, 2.4, 3), Material(PINK, var=6, edge=0, glow=(255, 214, 250, 255)))
heart.box((0, 22.5, 0), (5, 3.4, 5), Material((240, 180, 245, 120), var=6, edge=0))
bell = m.bone('bell', body, pivot=(0, 22, 0))
for y, w in ((26.6, 5), (25.8, 9), (24.8, 12), (23.6, 14)):
    bell.box((0, y, 0), (w, 1.0 if y > 25 else 1.2, w), SAC)
    bell.box((0, y, 0), (w * 0.78, 1.0 if y > 25 else 1.2, w * 0.78), SAC, rotation=(0, 45, 0), pivot=(0, y, 0))
LAMP = Material(CYAN, var=0, edge=0, glow=(*CYAN[:3], 255))
HEM = Material(VIOLET, var=6, edge=0, fn=lambda f, x, y, w, h, r: lit(mix(LILAC, VIOLET, where(f, x, y, w, h)[1]), r, a=205))
for i in range(8):
    yaw = i * 45
    # corners of the square layers reach farther out than their sides
    out = 7.0 if i % 2 == 0 else 7.6
    lap = m.bone(f'lap_{i + 1}', bell, pivot=(0, 23.2, 0), rotation=(0, yaw, 0))
    fold = m.bone(f'lap_{i + 1}_fold', lap, pivot=(0, 23.2, -out + 0.6), rotation=(-24, 0, 0))
    fold.box((0, 21.7, -out), (5.4, 3.2, 0.8), SAC)
    hem = m.bone(f'lap_{i + 1}_hem', fold, pivot=(0, 20.2, -out), rotation=(-14, 0, 0))
    hem.box((0, 19.3, -out), (4.2, 1.8, 0.7), HEM)
    hem.box((0, 18.2, -out), (1.0, 1.0, 1.0), LAMP)
FRILL = Material(LILAC, edge=0, fn=lambda f, x, y, w, h, r: NONE if (x + y * 2) % 5 == 0 and x in (0, w - 1) else lit(mix(LILAC, PALE, 0.5 * (y % 2)), r, a=215))
for i, (x, z) in enumerate(((1.6, 1.6), (-1.6, 1.6), (1.6, -1.6), (-1.6, -1.6))):
    prev, top = body, 21.0
    for j, (ln, wd) in enumerate(((4.0, 2.4), (4.0, 1.8), (3.0, 1.2))):
        b = m.bone(f'arm_{i + 1}_{j + 1}', prev, pivot=(x, top, z))
        b.box((x, top - ln / 2, z), (wd, ln, 0.4), FRILL, rotation=(0, 45 if x * z > 0 else -45, 0), pivot=(x, top, z))
        b.box((x, top - ln / 2, z), (0.4, ln, wd), FRILL, rotation=(0, 45 if x * z > 0 else -45, 0), pivot=(x, top, z))
        prev, top = b, top - ln
THREAD = Material(VIOLET, var=8, edge=0, fn=lambda f, x, y, w, h, r: lit(LILAC if y % 3 == 0 else VIOLET, r, a=225))
for i in range(5):  # five, as the Puffwisp has
    ang = 2 * math.pi * i / 5 + 0.3
    x, z = 5.0 * math.sin(ang), 5.0 * math.cos(ang)
    prev, top = body, 21.5
    for j in range(4):
        b = m.bone(f'thread_{i + 1}_{j + 1}', prev, pivot=(x, top, z))
        ln = 5.0
        b.box((x, top - ln / 2, z), (0.9 - 0.12 * j, ln, 0.9 - 0.12 * j), THREAD)
        if j == 3:
            b.box((x, top - ln, z), (1.1, 1.1, 1.1), LAMP)
        prev, top = b, top - ln

ARMS, THREADS = [f'arm_{i + 1}' for i in range(4)], [f'thread_{i + 1}' for i in range(5)]


def out(i, n, deg, start=0.0):
    """Rotation that swings a part hanging at the {i}th of {n} places outward by {deg}."""
    ang = 2 * math.pi * i / n + start
    return (deg * math.cos(ang), 0, -deg * math.sin(ang))


def clench(a, t0, close, open_, end, hard=1.0):
    """The bell shuts, drives the body up, and opens slowly; arms and threads stream after it, link by link."""
    a.scale('bell', (t0, (1, 1, 1)), (close, (1 - 0.20 * hard, 1 + 0.16 * hard, 1 - 0.20 * hard)), (open_, (1.07, 0.95, 1.07)), (end, (1, 1, 1)))
    a.pos('body', (t0, (0, 0, 0)), (close + 0.1, (0, 1.6 * hard, 0)), (end, (0, 0, 0)))
    a.scale('heart', (t0, (1, 1, 1)), (close, (1.25, 0.85, 1.25)), (open_, (0.95, 1.05, 0.95)), (end, (1, 1, 1)))
    for i in range(8):
        d = 0.02 * (i % 3)
        a.rot(f'lap_{i + 1}_fold', (t0, (0, 0, 0)), (close + d, (46 * hard, 0, 0)), (open_ + d, (-20, 0, 0)), (end, (0, 0, 0)))
        a.rot(f'lap_{i + 1}_hem', (t0, (0, 0, 0)), (close * 0.6 + d, (-26 * hard, 0, 0)), (close + 0.18 + d, (40 * hard, 0, 0)), (open_ + 0.1 + d, (-22, 0, 0)), (end, (0, 0, 0)))
    for names, links, amt in ((ARMS, 3, 9), (THREADS, 4, 11)):
        n = len(names)
        for i, b in enumerate(names):
            start = math.pi / 4 if n == 4 else 0.3
            for j in range(links):
                lag = 0.10 * (j + 1)
                peak, last = min(end - 0.2, close + lag), min(end - 0.1, open_ + lag)
                a.rot(f'{b}_{j + 1}', (t0, (0, 0, 0)), (peak, out(i, n, -amt * hard * 0.3, start)), (last, out(i, n, amt * (0.5 + 0.2 * j), start)), (end, (0, 0, 0)))


a = m.anim('swim', 1.6)
clench(a, 0, 0.35, 0.95, 1.6)

a = m.anim('sink', 4.0)
a.wave('bell', 'scale', (0.03, -0.03, 0.03), 1, base=(1.05, 0.95, 1.05))
a.wave('heart', 'scale', (0.1, 0.1, 0.1), 3, base=(1, 1, 1))
a.wave('body', 'rotation', (3, 0, 5), 1)
for i in range(8):
    a.wave(f'lap_{i + 1}_fold', 'rotation', (7, 0, 0), 1, i / 8, base=(-14, 0, 0))
    a.wave(f'lap_{i + 1}_hem', 'rotation', (10, 0, 0), 1, i / 8 - 0.12, base=(-12, 0, 0))
for names, links in ((ARMS, 3), (THREADS, 4)):
    n = len(names)
    for i, b in enumerate(names):
        o = out(i, n, 1, math.pi / 4 if n == 4 else 0.3)
        for j in range(links):
            a.wave(f'{b}_{j + 1}', 'rotation', (o[0] * 5, 0, o[2] * 5), 1, i / n - 0.13 * j, base=(o[0] * (7 + 2 * j), 0, o[2] * (7 + 2 * j)))

a = m.anim('clench', 1.2, loop=False)
clench(a, 0, 0.2, 0.65, 1.2, 1.35)

a = m.anim('sting', 0.7, loop=False)
for i, b in enumerate(THREADS):
    for j in range(4):
        a.rot(f'{b}_{j + 1}', (0, (0, 0, 0)), (0.12 + 0.03 * j, out(i, 5, 16, 0.3)), (0.3 + 0.03 * j, out(i, 5, -13, 0.3)), (0.7, (0, 0, 0)))
a.scale('heart', (0, (1, 1, 1)), (0.12, (1.5, 1.5, 1.5)), (0.7, (1, 1, 1)))

a = m.anim('hurt', 0.4, loop=False)
a.rot('root', (0, (0, 0, 0)), (0.1, (10, 0, 16)), (0.25, (-5, 0, -7)), (0.4, (0, 0, 0)))
a.scale('bell', (0, (1, 1, 1)), (0.1, (0.86, 1.14, 0.86)), (0.4, (1, 1, 1)))

a = m.anim('death', 1.5, loop='hold')
a.scale('bell', (0, (1, 1, 1)), (0.25, (1.25, 0.7, 1.25)), (1.5, (1.15, 0.35, 1.15)))
a.rot('body', (0, (0, 0, 0)), (0.6, (10, 0, 24)), (1.5, (16, 0, 58)))
a.pos('body', (0, (0, 0, 0)), (1.5, (0, -7, 0)))
a.scale('heart', (0, (1, 1, 1)), (0.2, (1.6, 1.6, 1.6)), (1.0, (0.1, 0.1, 0.1)), (1.5, (0.1, 0.1, 0.1)))
for i in range(8):
    a.rot(f'lap_{i + 1}_fold', (0, (0, 0, 0)), (0.4, (-50, 0, 0)), (1.5, (-64, 0, 0)))
for i, b in enumerate(THREADS):
    for j in range(4):
        a.rot(f'{b}_{j + 1}', (0, (0, 0, 0)), (0.5, out(i, 5, 14, 0.3)), (1.5, out(i, 5, 22, 0.3)))

fresh('deepwisp')
m.write()
