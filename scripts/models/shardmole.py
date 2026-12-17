"""The Shardmole (new prey, 2026-12-17): a low dark-violet digger of the Crystal Shelf with big pale claws, a pink
snout and Shelf crystals grown through its back. When something comes close it digs itself in, leaving only the
crystals showing, like a little crystal cluster in the ground.

Clips: idle (sniffing), walk, burrow (digs in; held while burrowed; it climbs back out as the pose blends home).
Run from the repo root: python3 scripts/models/shardmole.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

CRYS = Material((160, 214, 222, 235), var=12, edge=0.2, glow=(150, 230, 240, 200))
HIDE = Material(hexc('3a3248'), var=10, blot=10, edge=0.25, specks=((hexc('544866'), 0.15),))
HIDE_L = Material(hexc('6e6384'), var=10, edge=0.2)
CLAW = Material(hexc('d8d2e4'), var=8, edge=0.2)
NOSE = Material(hexc('d58fb5'), var=8, edge=0.2)
EYE = Material(hexc('e6b8ff'), var=4, edge=0, glow=(230, 184, 255, 255))

m = Model('shardmole', bounds=(1.2, 1.0, 0.4))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 4, 0))
body.box((0, 4, 0.5), (8, 6, 11), HIDE)
body.box((0, 7.2, 0.5), (6, 1, 9), HIDE)
cr = m.bone('crystals', body, pivot=(0, 7.5, 0))
for i, (x, z, h, rx, rz) in enumerate([(0, -1, 5, -10, 0), (2, 2, 4, 5, -20), (-2, 2.5, 3.5, 10, 18), (0.5, 4.5, 3, 20, -8), (-1.5, -2.5, 3, -15, 15)]):
    c = m.bone(f'crystal_{i}', cr, pivot=(x, 7.5, z), rotation=(rx, 0, rz))
    c.box((x, 7.5 + h / 2, z), (1.6, h, 1.6), CRYS)
head = m.bone('head', body, pivot=(0, 4, -5))
head.box((0, 3.6, -6.8), (6, 4.5, 4), HIDE)
head.box((0, 3.0, -9.4), (3, 2.5, 2), HIDE_L)
snout = m.bone('snout', head, pivot=(0, 2.8, -10.2))
snout.box((0, 2.8, -10.5), (2, 1.6, 0.6), NOSE)
head.box((2.2, 4.8, -8.85), (0.8, 0.6, 0.2), EYE)
head.box((-2.2, 4.8, -8.85), (0.8, 0.6, 0.2), EYE)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    f = m.bone(f'claw_{s}', body, pivot=(sx * 3.5, 3, -3.5), rotation=(0, -sx * 20, sx * 25))
    f.box((sx * 4.6, 1.6, -4.4), (3.6, 1.2, 3.6), HIDE_L)
    for k in range(3):
        f.box((sx * 4.6 + (k - 1) * 1.1, 1.3, -6.8), (0.7, 0.7, 1.8), CLAW)
    b = m.bone(f'hind_{s}', body, pivot=(sx * 3, 2, 4))
    b.box((sx * 3.4, 1, 4.4), (2, 2, 3), HIDE_L)
t = m.bone('tail', body, pivot=(0, 4, 6))
t.box((0, 4, 7.4), (1, 1, 3), HIDE_L)

a = m.anim('idle', 4.0)
a.rot('snout', (0, (0, 0, 0)), (0.2, (0, 0, 0)), (0.35, (-8, 0, 0)), (0.5, (0, 0, 0)), (0.65, (-8, 0, 0)), (0.8, (0, 0, 0)),
      (2.4, (0, 0, 0)), (2.55, (-8, 0, 0)), (2.7, (0, 0, 0)), (4.0, (0, 0, 0)))
a.rot('head', (0, (0, 0, 0)), (1.0, (4, 12, 0)), (1.8, (4, 12, 0)), (2.6, (2, -10, 0)), (3.4, (2, -10, 0)), (4.0, (0, 0, 0)))
a.wave('body', 'scale', (0.03, 0.03, 0), 2, 0.0, base=(1, 1, 1))
a.wave('tail', 'rotation', (0, 10, 0), 1, 0.0)

w = m.anim('walk', 0.8)
w.wave('claw_l', 'rotation', (30, 0, 0), 1, 0.0)
w.wave('claw_r', 'rotation', (30, 0, 0), 1, 0.5)
w.wave('hind_l', 'rotation', (30, 0, 0), 1, 0.5)
w.wave('hind_r', 'rotation', (30, 0, 0), 1, 0.0)
w.wave('body', 'rotation', (0, 3, 4), 1, 0.0)
w.wave('tail', 'rotation', (0, 14, 0), 1, 0.25)
w.wave('head', 'rotation', (3, 0, 0), 2, 0.1)

b = m.anim('burrow', 1.0, loop='hold')
# Nose down, claws scrabbling, the body sinking until only the crystals stand above the ground.
b.rot('body', (0, (0, 0, 0)), (0.3, (18, 0, 0)), (0.8, (8, 0, 0)), (1.0, (0, 0, 0)))
b.pos('root', (0, (0, 0, 0)), (0.3, (0, -1, 0)), (1.0, (0, -8.5, 0)))
for s, ph in (('l', 0.0), ('r', 0.08)):
    b.rot(f'claw_{s}', *[(round(t, 3), ((-50 if i % 2 else 40), 0, 0)) for i, t in enumerate([ph + k * 0.16 for k in range(6)])], (1.0, (0, 0, 0)))
b.scale('head', (0, (1, 1, 1)), (0.8, (1, 1, 1)), (1.0, (0.9, 0.9, 0.9)))

m.write()
