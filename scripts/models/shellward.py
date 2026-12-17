"""The Shellward (2026-12-17): a small guard of the Keeper's dungeon. The builders housed a Shellless Shulker in a box of
the Keeper's banded End Stone, bound it shut with chain, and gave it four stubby stone feet; one green Eye looks out of
the soft body when the lid lifts. Lower shell (body), a lid hinged at the back (lid), the soft body inside (soft) with
its head and Eye (head, eye), and four feet (leg_fl, leg_fr, leg_bl, leg_br).

Clips: idle (shut; a breath, now and then the lid lifts a crack to peek), walk (a trotting shuffle on diagonal pairs),
open (held: lid up, the soft head risen to look out), charge (the Glare's wind-up: the Eye swells), bash (a shove with
the shell), hurt, death (held: the chain gives, the lid slides off, the box settles).
Run from the repo root: python3 scripts/models/shellward.py
Directions in the JSON: +X pitches a forward-pointing part down, so the lid (forward of its back hinge) opens on -X.
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc


def band_fn(face, x, y, w, h, rng):
    # the Keeper's dressed end stone: pale, a dark mortar course every fourth row, chipped edges
    n = rng.uniform(-6, 6)
    c = (220, 216, 166) if face == 'up' else (196, 190, 140) if face != 'down' else (150, 144, 104)
    if face != 'up' and face != 'down' and y % 4 == 3:
        c = (132, 124, 92)
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 20
    if rng.random() < 0.05:
        n -= 30
    return (c[0] + n, c[1] + n, c[2] + n, 255)


m = Model('shellward', bounds=(1.4, 1.4, 1.0))

STONE = Material((210, 205, 155), fn=band_fn)
STONE_D = Material(hexc('8f8866'), var=10, edge=0.3, specks=((hexc('6e684e'), 0.2),))
IRON = Material(hexc('3c3f4a'), var=10, edge=0.3, specks=((hexc('5d6170'), 0.25),))
SLOT = Material(hexc('14101c'), var=2, edge=0)
FLESH = Material(hexc('e7d9a0'), var=8, blot=6, edge=0.2, specks=((hexc('cbb98a'), 0.15),))
FLESH_D = Material(hexc('957d49'), var=8, edge=0.2)
EYE = Material(hexc('2f8f6e'), var=3, edge=0, glow=(120, 255, 190, 255))
PUPIL = Material(hexc('0c2a20'), var=2, edge=0, glow=(40, 140, 100, 255))

root = m.bone('root')
body = m.bone('body', root, pivot=(0, 4, 0))
# the lower shell, open at the top, a chain band round it
body.box((0, 4.5, 0), (12, 1, 12), STONE_D)
for x, z, sx, sz in ((0, -5.5, 12, 1), (0, 5.5, 12, 1), (-5.5, 0, 1, 10), (5.5, 0, 1, 10)):
    body.box((x, 7.5, z), (sx, 5, sz), STONE)
for x, z, sx, sz in ((0, -6.1, 12.4, 0.4), (0, 6.1, 12.4, 0.4), (-6.1, 0, 0.4, 12.4), (6.1, 0, 0.4, 12.4)):
    body.box((x, 7.0, z), (sx, 1.0, sz), IRON)
# rivets on the band's corners
for sx in (1, -1):
    for sz in (1, -1):
        body.box((sx * 6.0, 8.6, sz * 6.0), (1.2, 1.2, 1.2), IRON)

soft = m.bone('soft', body, pivot=(0, 5, 0))
soft.box((0, 7.5, 0.5), (9, 4, 9), FLESH)
head = m.bone('head', soft, pivot=(0, 9, -1))
head.box((0, 10.0, -1.5), (6, 3, 5), FLESH)
head.box((0, 8.9, -1.5), (6.4, 0.8, 5.4), FLESH_D)
head.box((0, 6.6, -1.0), (4.6, 4.0, 3.6), FLESH)  # the neck, inside the shell until it rises
eye = m.bone('eye', head, pivot=(0, 10.2, -4.1))
eye.box((0, 10.2, -4.1), (3, 2.2, 0.4), EYE)
eye.box((0, 10.2, -4.35), (1.0, 1.4, 0.2), PUPIL)

lid = m.bone('lid', body, pivot=(0, 10, 6))
lid.box((0, 11.5, 0), (12, 3, 12), STONE)
lid.box((0, 13.4, 0), (8, 0.8, 8), STONE_D)  # the dressed boss on top
lid.box((0, 11.0, -6.1), (12.4, 1.0, 0.4), IRON)
lid.box((0, 13.4, 0), (0.6, 1.0, 12.6), IRON)  # the strap over the top, front to back
lid.box((0, 11.6, -6.05), (4, 1.0, 0.3), SLOT)  # the keyhole slot the Eye watches through when shut
# a short chain off each back corner, the binding
for sx in (1, -1):
    c = m.bone(f'chain_{"l" if sx > 0 else "r"}', lid, pivot=(sx * 5.5, 12, 6.2))
    for k in range(3):
        y = 11.4 - k * 1.2
        c.box((sx * 5.5, y, 6.5), (0.5, 1.2, 0.5) if k % 2 == 0 else (0.5, 1.2, 1.1), IRON)

LEGS = {'leg_fl': (1, -1), 'leg_fr': (-1, -1), 'leg_bl': (1, 1), 'leg_br': (-1, 1)}
for n, (sx, sz) in LEGS.items():
    lg = m.bone(n, root, pivot=(sx * 4.0, 4, sz * 4.0))
    lg.box((sx * 4.2, 2.0, sz * 4.2), (3.2, 4, 3.2), STONE_D)
    lg.box((sx * 4.4, 0.5, sz * 4.4 - 0.4), (3.6, 1, 4.0), STONE)  # the foot's broad toe

# ---------------- clips ----------------
a = m.anim('idle', 4.0)
a.wave('body', 'scale', (0.015, 0.02, 0.015), 1, 0.0, base=(1, 1, 1))
a.rot('lid', (0, (0, 0, 0)), (2.4, (0, 0, 0)), (2.7, (-9, 0, 0)), (3.3, (-9, 0, 0)), (3.6, (0, 0, 0)), (4.0, (0, 0, 0)))
a.pos('head', (0, (0, 0, 0)), (2.5, (0, 0, 0)), (2.8, (0, 1.2, 0)), (3.3, (0, 1.2, 0)), (3.6, (0, 0, 0)), (4.0, (0, 0, 0)))

w = m.anim('walk', 0.5)
for n, (sx, sz) in LEGS.items():
    ph = 0.0 if sx * sz < 0 else 0.5  # front-left with back-right, front-right with back-left
    w.wave(n, 'rotation', (30, 0, 0), 1, ph)
w.wave('body', 'position', (0, 0.5, 0), 2, 0.0)
w.wave('body', 'rotation', (0, 0, 3), 1, 0.25)
w.wave('lid', 'rotation', (-2, 0, 0), 2, 0.1)
w.wave('chain_l', 'rotation', (12, 0, 0), 2, 0.2)
w.wave('chain_r', 'rotation', (12, 0, 0), 2, 0.3)

o = m.anim('open', 0.5, loop='hold')
o.rot('lid', (0, (0, 0, 0)), (0.3, (-62, 0, 0)), (0.42, (-56, 0, 0)), (0.5, (-58, 0, 0)))
o.pos('head', (0, (0, 0, 0)), (0.35, (0, 3.0, -0.6)), (0.5, (0, 2.6, -0.6)))
o.pos('soft', (0, (0, 0, 0)), (0.4, (0, 1.2, 0)), (0.5, (0, 1.0, 0)))
o.rot('chain_l', (0, (0, 0, 0)), (0.3, (60, 0, 0)), (0.5, (55, 0, 0)))
o.rot('chain_r', (0, (0, 0, 0)), (0.3, (60, 0, 0)), (0.5, (55, 0, 0)))

c = m.anim('charge', 1.5, loop=False)
c.pos('head', (0, (0, 2.6, -0.6)), (0.6, (0, 3.0, -1.4)), (1.3, (0, 3.2, -1.8)), (1.5, (0, 2.6, -0.6)))
c.rot('lid', (0, (-58, 0, 0)), (1.5, (-58, 0, 0)))
c.pos('soft', (0, (0, 1.0, 0)), (1.5, (0, 1.0, 0)))
c.scale('eye', (0, (1, 1, 1)), (0.5, (1.2, 1.2, 1)), (0.9, (1.1, 1.1, 1)), (1.3, (1.5, 1.5, 1)), (1.4, (0.8, 0.8, 1)), (1.5, (1, 1, 1)))
c.rot('chain_l', (0, (55, 0, 0)), (1.5, (55, 0, 0)))
c.rot('chain_r', (0, (55, 0, 0)), (1.5, (55, 0, 0)))

b = m.anim('bash', 0.5, loop=False)
b.pos('body', (0, (0, 0, 0)), (0.12, (0, 0, 1.2)), (0.22, (0, 0.6, -3.0)), (0.5, (0, 0, 0)))
b.rot('body', (0, (0, 0, 0)), (0.12, (-6, 0, 0)), (0.22, (10, 0, 0)), (0.5, (0, 0, 0)))
b.rot('leg_fl', (0, (0, 0, 0)), (0.22, (-25, 0, 0)), (0.5, (0, 0, 0)))
b.rot('leg_fr', (0, (0, 0, 0)), (0.22, (-25, 0, 0)), (0.5, (0, 0, 0)))
b.rot('leg_bl', (0, (0, 0, 0)), (0.22, (30, 0, 0)), (0.5, (0, 0, 0)))
b.rot('leg_br', (0, (0, 0, 0)), (0.22, (30, 0, 0)), (0.5, (0, 0, 0)))

h = m.anim('hurt', 0.35, loop=False)
h.rot('body', (0, (0, 0, 0)), (0.06, (4, 0, 6)), (0.35, (0, 0, 0)))
h.pos('body', (0, (0, 0, 0)), (0.06, (0, -0.6, 0)), (0.35, (0, 0, 0)))

d = m.anim('death', 1.4, loop='hold')
d.rot('lid', (0, (0, 0, 0)), (0.3, (-20, 0, 0)), (0.7, (-15, 30, 25)), (1.0, (10, 35, 70)), (1.4, (8, 35, 78)))
d.pos('lid', (0, (0, 0, 0)), (0.3, (0, 1, 0)), (0.7, (-3, 1.5, 0)), (1.0, (-7, -6, 1)), (1.4, (-7.5, -7, 1)))
d.pos('body', (0, (0, 0, 0)), (0.9, (0, -1.5, 0)), (1.4, (0, -2.4, 0)))
d.rot('body', (0, (0, 0, 0)), (0.9, (6, 0, -4)), (1.4, (8, 0, -5)))
d.pos('head', (0, (0, 0, 0)), (0.5, (0, 2.5, -0.5)), (1.2, (0, -1.0, 0)), (1.4, (0, -1.2, 0)))
d.scale('eye', (0, (1, 1, 1)), (0.8, (1, 1, 1)), (1.2, (1, 0.1, 1)), (1.4, (1, 0.1, 1)))
for n, (sx, sz) in LEGS.items():
    d.rot(n, (0, (0, 0, 0)), (0.9, (sz * 20, 0, -sx * 25)), (1.4, (sz * 25, 0, -sx * 35)))
for n in ('chain_l', 'chain_r'):
    d.rot(n, (0, (0, 0, 0)), (0.3, (40, 0, 0)), (1.4, (80, 0, 0)))

m.write()
