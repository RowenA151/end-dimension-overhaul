"""The Scutter (new prey, 2026-12-17): a small plated forager of the End Wastes, an isopod the colour of End Stone with
a dark violet underside, six short legs and two long antennae. Its plates are a chain (plate_2 in the middle, the
front ones hung off it toward the head and the back ones toward the tail) so it can roll up into a ball when hurt.

Clips: idle, walk, forage (head down, nosing the dust), curl (rolls into a ball; held while curled).
Run from the repo root: python3 scripts/models/scutter.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

m = Model('scutter', bounds=(1.2, 0.8, 0.3))

STONE = Material(hexc('d9d49c'), var=12, blot=10, edge=0.3, specks=((hexc('bdb47a'), 0.1),))
RIDGE = Material(hexc('c4bd84'), var=10, edge=0.2)
STONE_D = Material(hexc('a79f6c'), var=10, edge=0.25)
BELLY = Material(hexc('6b4f86'), var=8, edge=0.2)
EYE = Material(hexc('e6b8ff'), var=4, edge=0, glow=(230, 184, 255, 255))
LEG = Material(hexc('4a3a5c'), var=8, edge=0.2)

root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 3, 0))
# Plates: z centres, and each link's hinge (front links hinge at their back edge, rear links at their front edge).
Z = [-4.6, -2.3, 0.0, 2.3, 4.6]


def plate(b, i, z):
    w = 8.6 - abs(i - 2) * 0.7
    b.box((0, 2.2, z), (w - 1.6, 2.4, 2.4), BELLY)
    b.box((0, 4.0, z), (w, 2.0, 2.8), STONE)
    b.box((0, 5.0, z + 0.3), (w - 2, 0.8, 2.2), RIDGE)


mid = m.bone('plate_2', body, pivot=(0, 3, 0))
plate(mid, 2, Z[2])
p1 = m.bone('plate_1', mid, pivot=(0, 4, -1.15))
plate(p1, 1, Z[1])
p0 = m.bone('plate_0', p1, pivot=(0, 4, -3.45))
plate(p0, 0, Z[0])
p3 = m.bone('plate_3', mid, pivot=(0, 4, 1.15))
plate(p3, 3, Z[3])
p4 = m.bone('plate_4', p3, pivot=(0, 4, 3.45))
plate(p4, 4, Z[4])

head = m.bone('head', p0, pivot=(0, 3.5, -5.9))
head.box((0, 2.8, -6.9), (5, 2.6, 2.2), STONE_D)
head.box((1.6, 3.3, -8.05), (1, 1, 0.3), EYE)
head.box((-1.6, 3.3, -8.05), (1, 1, 0.3), EYE)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    a = m.bone(f'antenna_{s}', head, pivot=(sx * 1.4, 3.8, -7.8), rotation=(-25, -sx * 25, 0))
    a.box((sx * 1.4, 3.8, -10.6), (0.6, 0.6, 5.6), LEG)
tail = m.bone('tail', p4, pivot=(0, 3.6, 5.9))
tail.box((0, 3.4, 6.6), (5, 1.4, 1.8), STONE_D)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    for i, (z, host) in enumerate([(-3.5, p1), (0.0, mid), (3.5, p3)]):
        lg = m.bone(f'leg_{i}_{s}', host, pivot=(sx * 3.0, 2, z), rotation=(0, 0, -sx * 35))
        lg.box((sx * 4.2, 1.0, z), (2.6, 0.8, 0.8), LEG)

LEGS = [f'leg_{i}_{s}' for i in range(3) for s in 'lr']

a = m.anim('idle', 3.0)
a.wave('antenna_l', 'rotation', (6, 8, 0), 1, 0.0)
a.wave('antenna_r', 'rotation', (6, -8, 0), 1, 0.35)
a.wave('head', 'rotation', (3, 0, 0), 1, 0.2)
a.wave('body', 'scale', (0.02, 0.03, 0), 1, 0.0, base=(1, 1, 1))

w = m.anim('walk', 0.6)
for i in range(3):
    for s in 'lr':
        # Tripod gait: front-left, mid-right and back-left step together.
        ph = 0.0 if (i + (s == 'r')) % 2 == 0 else 0.5
        w.wave(f'leg_{i}_{s}', 'rotation', (0, 28, 10 if s == 'l' else -10), 1, ph)
w.wave('body', 'rotation', (0, 0, 2.5), 2, 0.0)
w.wave('antenna_l', 'rotation', (8, 6, 0), 2, 0.1)
w.wave('antenna_r', 'rotation', (8, -6, 0), 2, 0.4)

f = m.anim('forage', 2.0, loop=False)
f.rot('plate_0', (0, (0, 0, 0)), (0.3, (14, 0, 0)), (1.7, (14, 0, 0)), (2.0, (0, 0, 0)))
f.rot('head', (0, (0, 0, 0)), (0.3, (22, 0, 0)), (0.6, (30, 6, 0)), (0.9, (22, -6, 0)), (1.2, (30, 4, 0)), (1.5, (24, 0, 0)), (2.0, (0, 0, 0)))
f.rot('antenna_l', (0, (0, 0, 0)), (0.4, (30, 0, 0)), (0.6, (15, 0, 0)), (0.8, (32, 0, 0)), (1.1, (14, 0, 0)), (1.4, (30, 0, 0)), (2.0, (0, 0, 0)))
f.rot('antenna_r', (0, (0, 0, 0)), (0.5, (28, 0, 0)), (0.7, (12, 0, 0)), (0.9, (30, 0, 0)), (1.2, (16, 0, 0)), (1.5, (28, 0, 0)), (2.0, (0, 0, 0)))

c = m.anim('curl', 0.5, loop='hold')
K = lambda v: ((0, (0, 0, 0)), (0.5, v))
c.rot('plate_1', *K((38, 0, 0)))
c.rot('plate_0', *K((40, 0, 0)))
c.rot('head', *K((45, 0, 0)))
c.rot('plate_3', *K((-38, 0, 0)))
c.rot('plate_4', *K((-40, 0, 0)))
c.rot('tail', *K((-45, 0, 0)))
c.pos('body', *K((0, 1.5, 0)))
for l in LEGS:
    c.scale(l, (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)))
c.scale('antenna_l', (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)))
c.scale('antenna_r', (0, (1, 1, 1)), (0.3, (0.01, 0.01, 0.01)))

m.write()
