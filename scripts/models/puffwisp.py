"""The Puffwisp (T20): a translucent pale-violet gas sac with a soft glowing heart and five trailing tendrils, the End's
balloon. Rounded from three crossed slabs; the tendrils hang in three-jointed chains so they can sway, stream and curl.

Clips (GeckoLib): idle and its variations idle_pulse / idle_curl (resting states); drift (moving: leans into its way,
tendrils streaming back) and tethered (on a lead: pulled taut, tendrils reaching down) as the active states; one-shot
pulse (the lift it gives small creatures), hurt, breed; pop (death: swells and bursts, held).
Run from the repo root: python3 scripts/models/puffwisp.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

m = Model('puffwisp', bounds=(1.5, 1.6, 0.6))


def sac_fn(face, x, y, w, h, rng):
    # Pale violet membrane: a lighter rim, faint veins, a few bright glints; mostly see-through.
    rim = x == 0 or y == 0 or x == w - 1 or y == h - 1
    if rim:
        return (226, 205, 255, 190)
    v = math.sin(x * 0.9 + y * 0.4) * math.sin(y * 0.7 - x * 0.3)
    if abs(v) > 0.85:
        return (240, 222, 255, 175)  # veins
    if rng.random() < 0.04:
        return (255, 245, 255, 210)  # glints
    t = y / max(1, h - 1)
    return (196 - 20 * t, 168 - 25 * t, 236 - 10 * t, 118 + int(18 * t))


sac = Material((196, 168, 236, 120), fn=sac_fn)
cap = Material((150, 112, 205, 200), var=8, edge=0.1, specks=((hexc('f0dcff', 220), 0.12),))
heart = Material(hexc('ffd9fb'), var=6, edge=0, glow=(255, 214, 250, 255))
heart_halo = Material((240, 180, 245, 150), var=6, edge=0, glow=(200, 140, 230, 200))
tendril = Material((176, 140, 222, 190), var=10, edge=0.15, grad=((120, 80, 180, 170), 'bottom', 0.6))
tip = Material((232, 190, 255, 220), var=6, edge=0, glow=(220, 170, 255, 255))

root = m.bone('root', pivot=(0, 12, 0))
body = m.bone('body', root, pivot=(0, 12, 0))
# The heart before the sac: drawn first, it shows through the translucent membrane (drawn after, the sac's depth hid it).
hb = m.bone('heart', body, pivot=(0, 13, 0))
hb.box((0, 13, 0), (3, 3, 3), heart)
hb.box((0, 13, 0), (4.4, 4.4, 4.4), heart_halo)
s = m.bone('sac', body, pivot=(0, 13, 0))
# Three crossed slabs make the round sac.
s.box((0, 13.5, 0), (12, 8, 12), sac)
s.box((0, 13.5, 0), (10, 11, 10), sac)
s.box((0, 13.5, 0), (7, 13, 7), sac)
c = m.bone('cap', s, pivot=(0, 19.5, 0))
c.box((0, 19.6, 0), (5, 1.2, 5), cap)
c.box((0, 20.4, 0), (2, 1, 2), cap)
# A frill round its underside, where the tendrils hang.
fr = m.bone('frill', body, pivot=(0, 8.5, 0))
fr.box((0, 8.4, 0), (9, 1, 9), cap)

TENDRILS = [(0.0, -3.2), (3.0, -1.0), (1.9, 2.6), (-1.9, 2.6), (-3.0, -1.0)]
SEG = 2.6
for i, (x, z) in enumerate(TENDRILS):
    parent = fr
    top = 8.0
    for j in range(3):
        b = m.bone(f'tendril_{i + 1}_{j + 1}', parent, pivot=(x, top, z))
        size = 0.9 - 0.15 * j
        b.box((x, top - SEG / 2, z), (size, SEG, size), tip if j == 2 else tendril)
        parent, top = b, top - SEG


def tendrils(a, fn):
    """Per tendril and joint: fn(i, j) -> list of (t, (rx, ry, rz)) keys."""
    for i in range(len(TENDRILS)):
        for j in range(3):
            a.rot(f'tendril_{i + 1}_{j + 1}', *fn(i, j))


def sway(length, amp, cycles=1, extra=0.0):
    def f(i, j):
        keys = []
        n = 8 * cycles
        for k in range(n + 1):
            t = length * k / n
            ph = 2 * math.pi * (cycles * k / n) + i * 1.3 + j * 0.7
            keys.append((t, (extra + amp * (1 + 0.4 * j) * math.sin(ph), 0, amp * 0.6 * math.cos(ph + 0.5))))
        return keys
    return f


# ---- resting ----
a = m.anim('idle', 4)
a.wave('sac', 'scale', (0.03, 0.04, 0.03), cycles=1, base=(1, 1, 1))
a.wave('heart', 'position', (0, 0.4, 0), cycles=1, phase=0.25)
a.wave('root', 'position', (0, 0.6, 0), cycles=1)
tendrils(a, sway(4, 5))

a = m.anim('idle_pulse', 4)
a.wave('sac', 'scale', (0.05, 0.07, 0.05), cycles=2, base=(1, 1, 1))
a.wave('heart', 'scale', (0.25, 0.25, 0.25), cycles=2, base=(1, 1, 1), shape=lambda v: max(0.0, v) ** 3)
a.wave('root', 'position', (0, 0.8, 0), cycles=1)
tendrils(a, sway(4, 4))

a = m.anim('idle_curl', 4)
a.wave('sac', 'scale', (0.03, 0.04, 0.03), cycles=1, base=(1, 1, 1))
a.wave('root', 'position', (0, 0.5, 0), cycles=1)


def curl(i, j):
    ang = math.degrees(math.atan2(TENDRILS[i][0], -TENDRILS[i][1]))
    k = 22 + 10 * j
    # Each tendril curls in toward the middle and lets go: a smooth 0 -> 1 -> 0 over the clip.
    keys = []
    for n in range(9):
        t = 4 * n / 8
        e = math.sin(math.pi * n / 8) ** 2
        keys.append((t, (-k * e * math.cos(math.radians(ang)), 0, k * e * math.sin(math.radians(ang)))))
    return keys


tendrils(a, curl)

# ---- active ----
a = m.anim('drift', 2)
a.rot('body', (0, (8, 0, 0)), (1, (10, 0, 2)), (2, (8, 0, 0)))
a.wave('sac', 'scale', (0.04, 0.05, 0.04), cycles=2, base=(1, 1, 1))
a.wave('heart', 'scale', (0.08, 0.08, 0.08), cycles=2, base=(1, 1, 1))
tendrils(a, sway(2, 7, cycles=2, extra=22))

a = m.anim('tethered', 3)
a.pos('root', (0, (0, 0, 0)), (1.5, (0, 0.8, 0)), (3, (0, 0, 0)))
a.wave('sac', 'scale', (0.02, 0.03, 0.02), cycles=1, base=(0.97, 1.06, 0.97))
a.wave('heart', 'scale', (0.12, 0.12, 0.12), cycles=2, base=(1.05, 1.05, 1.05))
tendrils(a, sway(3, 2))

# ---- one-shots ----
a = m.anim('pulse', 0.8, loop=False)
a.scale('sac', (0, (1, 1, 1)), (0.15, (0.86, 0.9, 0.86)), (0.4, (1.16, 1.12, 1.16)), (0.8, (1, 1, 1)))
a.scale('heart', (0, (1, 1, 1)), (0.2, (1.6, 1.6, 1.6)), (0.8, (1, 1, 1)))
a.pos('root', (0, (0, 0, 0)), (0.4, (0, 1.2, 0)), (0.8, (0, 0, 0)))
for i, (x, z) in enumerate(TENDRILS):
    ang = math.atan2(x, -z)
    a.rot(f'tendril_{i + 1}_1', (0, (0, 0, 0)), (0.35, (28 * math.cos(ang), 0, -28 * math.sin(ang))), (0.8, (0, 0, 0)))

a = m.anim('hurt', 0.4, loop=False)
a.scale('sac', (0, (1, 1, 1)), (0.08, (1.18, 0.82, 1.18)), (0.22, (0.93, 1.07, 0.93)), (0.4, (1, 1, 1)))
a.pos('heart', (0, (0, 0, 0)), (0.08, (0, -1, 0)), (0.4, (0, 0, 0)))

a = m.anim('breed', 1.2, loop=False)
a.pos('root', (0, (0, 0, 0)), (0.3, (0, 1.5, 0)), (0.6, (0, 0, 0)), (0.9, (0, 1.0, 0)), (1.2, (0, 0, 0)))
a.scale('heart', (0, (1, 1, 1)), (0.3, (1.5, 1.5, 1.5)), (0.6, (1, 1, 1)), (0.9, (1.4, 1.4, 1.4)), (1.2, (1, 1, 1)))

a = m.anim('pop', 0.3, loop='hold')
a.scale('sac', (0, (1, 1, 1)), (0.12, (1.5, 1.45, 1.5)), (0.18, (1.6, 1.55, 1.6)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('heart', (0, (1, 1, 1)), (0.15, (1.8, 1.8, 1.8)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
a.scale('frill', (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')
for i in range(len(TENDRILS)):
    a.scale(f'tendril_{i + 1}_1', (0, (1, 1, 1)), (0.2, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)), lerp='linear')

m.write()
