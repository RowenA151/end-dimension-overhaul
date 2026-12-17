"""The Chorus Moth (new prey, 2026-12-17): a pale fuzzy moth of the Chorus Grove with broad dusky-violet forewings,
each with a pale eye spot like a chorus flower, smaller hindwings and feathered antennae.

Clips: fly (flapping), rest (perched, wings swept back in a tent, now and then opening slowly).
Run from the repo root: python3 scripts/models/chorus_moth.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc


def spot(f, x, y, w, h, r):
    if f not in ('up', 'down'):
        return None
    d = (x - w * 0.62) ** 2 + (y - h * 0.45) ** 2
    if d < 2.6:
        return (232, 210, 250, 255)
    if d < 6:
        return (170, 120, 210, 255)
    return None


WING = Material((92, 60, 130, 255), var=10, blot=14, edge=0.35, fn=spot)
WING2 = Material((120, 84, 160, 255), var=10, blot=10, edge=0.35)
FUZZ = Material(hexc('e7dff0'), var=16, blot=6, edge=0.15, specks=((hexc('c9b6dd'), 0.2),))
EYE = Material(hexc('e6b8ff'), var=4, edge=0, glow=(230, 184, 255, 255))
DARK = Material(hexc('4a3a5c'), var=8, edge=0.2)
FEATHER = Material(hexc('9b8aae'), var=10, edge=0.2)

m = Model('chorus_moth', bounds=(1.4, 1.0, 0.4))
root = m.bone('root', pivot=(0, 4, 0))
body = m.bone('body', root, pivot=(0, 4, 0))
body.box((0, 4, -1), (3, 3, 4), FUZZ)
body.box((0, 3.8, 2.5), (2.4, 2.4, 4), FUZZ)
head = m.bone('head', body, pivot=(0, 4.4, -3))
head.box((0, 4.4, -3.6), (2.6, 2.4, 1.6), FUZZ)
head.box((1.0, 4.8, -4.45), (0.8, 0.8, 0.2), EYE)
head.box((-1.0, 4.8, -4.45), (0.8, 0.8, 0.2), EYE)
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    fw = m.bone(f'wing_f_{s}', body, pivot=(sx * 1.5, 5, -1), rotation=(0, -sx * 10, 0))
    fw.box((sx * 6.5, 5, -0.5), (10, 0.4, 7), WING)
    hw = m.bone(f'wing_h_{s}', body, pivot=(sx * 1.2, 4.8, 1.5), rotation=(0, sx * 15, 0))
    hw.box((sx * 4.8, 4.8, 3.2), (7, 0.4, 5), WING2)
    an = m.bone(f'antenna_{s}', head, pivot=(sx * 0.7, 5.5, -4), rotation=(-40, -sx * 25, 0))
    an.box((sx * 0.7, 5.5, -6.5), (0.4, 0.4, 5), DARK)
    an.box((sx * 0.7, 5.5, -7), (1.6, 0.2, 3), FEATHER)
    for i, z in enumerate((-1.8, 0.2)):
        lg = m.bone(f'leg_{i}_{s}', body, pivot=(sx * 1.0, 2.6, z), rotation=(0, 0, -sx * 30))
        lg.box((sx * 1.0, 1.6, z), (0.4, 2, 0.4), DARK)

a = m.anim('fly', 0.4)
for s, k in (('l', 1), ('r', -1)):
    # +Z swings a bone's +x end down: a left wing (out along +x) flaps down on +Z, the right one on -Z.
    a.wave(f'wing_f_{s}', 'rotation', (0, 0, 38 * k), 1, 0.0, base=(0, 0, -8 * k))
    a.wave(f'wing_h_{s}', 'rotation', (0, 0, 30 * k), 1, -0.08, base=(0, 0, -6 * k))
a.wave('body', 'position', (0, 0.6, 0), 1, 0.25)
a.wave('body', 'rotation', (4, 0, 0), 1, 0.25, base=(-8, 0, 0))
a.wave('antenna_l', 'rotation', (6, 0, 0), 1, 0.3)
a.wave('antenna_r', 'rotation', (6, 0, 0), 1, 0.3)

r = m.anim('rest', 6.0)
for s, k in (('l', 1), ('r', -1)):
    # Wings swept back over the body in a low tent; once a cycle they open slowly and close again.
    keys = [(0, (0, 55 * k, -18 * k)), (3.6, (0, 55 * k, -18 * k)), (4.2, (0, 10 * k, -4 * k)), (4.8, (0, 10 * k, -4 * k)),
            (5.4, (0, 55 * k, -18 * k)), (6.0, (0, 55 * k, -18 * k))]
    r.rot(f'wing_f_{s}', *keys)
    r.rot(f'wing_h_{s}', *[(t, (0, v[1] * 0.5, v[2])) for t, v in keys])
r.wave('antenna_l', 'rotation', (5, 4, 0), 2, 0.0)
r.wave('antenna_r', 'rotation', (5, -4, 0), 2, 0.3)
r.wave('body', 'scale', (0.02, 0.03, 0), 3, 0.0, base=(1, 1, 1))

m.write()
