#!/usr/bin/env python3
"""The Seam Crawler, the Stalker (2026-12-22): a gaunt ambusher of the End caves, its narrow body slung between six long
needle legs whose plum knees stand well above its back, a low wedge of a head with a broken row of violet slits and no
eyes, and a ridge of stone spines up its raised abdomen. The colour of end stone in shadow, with thin amethyst veins.

Its own clips, over the shared ones (crawler_clips.py): pounce_windup (it sinks and draws back, spines up, fangs
spreading), sprawl (it lies flat, legs out, after a pounce that missed) and drop_windup (it loosens its grip on a wall).
Run from the repo root: python3 scripts/models/seam_crawler.py
"""
import math

from animlib import TAU, add, fresh, write
from crawler_clips import check, crawler_clips
from crawler_kit import CLAW, PLUM, STONE, VEIN, VIOLET_GLOW, Frame, Skin, seams, slit_face, write_model
from mobgen import Model
from posekit import settle, sst

M = 'seam_crawler'
m = Model(M, bounds=(2.4, 1.2, 0.4))
shell = Skin(STONE, 'shell', vein=VEIN, vein_at=seams)
under, joint = Skin(PLUM, 'under'), Skin(PLUM, 'joint', lift=0.1)
femur, shin, claw = Skin(STONE, 'femur', lift=-0.06), Skin(STONE, 'shin', lift=-0.2), Skin(CLAW, 'claw')
face = slit_face(PLUM, 'face', VIOLET_GLOW, {(0, 1), (2, 0), (3, 1), (5, 1), (1, 1)})

f = Frame(m)
f.head.box((0, 4.9, -8.2), (6, 3, 5), face)
f.head.cube((-3, 6.1, -10.2), (6, 1, 7), shell, rotation=(7, 0, 0), pivot=(0, 6.1, -5))
f.head.cube((-1, 6.9, -8.6), (2, 1, 5), shell, rotation=(7, 0, 0), pivot=(0, 6.1, -5))
f.fangs(-10.4, 3.6, joint, claw)
f.thorax.box((0, 5, -1.2), (6, 3, 7), under)
f.thorax.box((0, 6.9, -1.2), (5, 1, 7), shell)
f.thorax.box((0, 7.7, -1), (1, 1, 5), shell)
a = f.abdomen
a.box((0, 5.2, 1.9), (2, 2, 2), joint)
a.cube((-3, 4.4, 2.6), (6, 3, 5), under, rotation=(14, 0, 0), pivot=(0, 5, 2.6))
a.cube((-2.5, 5.6, 6.6), (5, 3, 5), under, rotation=(20, 0, 0), pivot=(0, 5, 6.6))
a.cube((-3, 7, 2.6), (6, 1, 5), shell, rotation=(14, 0, 0), pivot=(0, 5, 2.6))
a.cube((-2.5, 8, 6.8), (5, 1, 5), shell, rotation=(20, 0, 0), pivot=(0, 5, 6.6))
sp = m.bone('spines', a, pivot=(0, 8, 6))
for z, y, h in ((3.6, 8, 2), (5.8, 8.8, 3), (8, 10.2, 3), (10.2, 11.2, 2)):
    sp.cube((-0.5, y, z - 0.5), (1, h, 1), shell, rotation=(-30, 0, 0), pivot=(0, y, z))
s = m.bone('spinnerets', a, pivot=(0, 5, 10.6))
s.cube((-0.5, 8, 11), (1, 1, 3), joint, rotation=(26, 0, 0), pivot=(0, 8, 11))
f.legs(2.8, [(10, 1.4, 58), (12.5, 1, -60), (3, 0.7, -86)], [femur, shin, claw],
       [[(8.6, 1.8, 2, joint)], [(0, 3, 1.4, shin)], []])
write_model(m)

clips = crawler_clips(M, belly_up=9.0, idle=(0.6, 1.0, 5.0, 18.0))
SIDES = (('left', 1), ('right', -1))

# Pounce wind-up (pounceWindup, 14 ticks): it sinks and draws back on its haunches, trembling, spines up, fangs wide.
L = 0.7
w = lambda t: sst(0.0, 0.4, t)
shiver = lambda t: math.sin(TAU * t / 0.07) * sst(0.3, 0.65, t)
mods = {
    'body': {'position': add(lambda t: [0.15 * shiver(t), -2.0 * w(t), 2.2 * w(t)]), 'rotation': add(lambda t: [-9 * w(t), 0, 0])},
    'head': {'rotation': add(lambda t: [10 * w(t), 0, 0])},
    'abdomen': {'rotation': add(lambda t: [14 * w(t) + shiver(t), 0, 0])},
    'spines': {'rotation': add(lambda t: [22 * w(t), 0, 0]), 'scale': lambda t, b: [1, 1 + 0.35 * w(t), 1]},
    'fang_left': {'rotation': add(lambda t: [0, -34 * w(t), 0])}, 'fang_right': {'rotation': add(lambda t: [0, 34 * w(t), 0])},
}
for side, sg in SIDES:
    for i, back in ((1, 16), (2, 6), (3, -14)):  # the feet stay about where they are as the body sinks and draws back
        mods[f'leg_{side}_{i}_1'] = {'rotation': add(lambda t, sg=sg, back=back: [0, sg * back * w(t), -sg * 12 * w(t)])}
        mods[f'leg_{side}_{i}_2'] = {'rotation': add(lambda t, sg=sg: [0, 0, sg * 8 * w(t)])}
clips['pounce_windup'] = fresh(L, mods, loop='hold', steps=42)

# Sprawl (pounceMissTicks, 24 ticks): it hits the ground flat, legs flung out, scrabbles, and gathers itself.
L = 1.2
flat = lambda t: sst(0.0, 0.08, t) * (1 - sst(0.85, 1.15, t))
mods = {
    'body': {'position': add(lambda t: [0, -3.2 * flat(t) + 0.8 * settle(t, 0.08, 1.0, 5.0, 8.0) * flat(t), 0]),
             'rotation': add(lambda t: [3 * flat(t), 0, 3 * flat(t) * math.sin(TAU * t / 0.5)])},
    'head': {'rotation': add(lambda t: [6 * flat(t), 9 * flat(t) * math.sin(TAU * t / 0.4), 0])},
    'abdomen': {'rotation': add(lambda t: [-12 * flat(t), 0, 0])},
    'fang_left': {'rotation': add(lambda t: [0, -14 * flat(t), 0])}, 'fang_right': {'rotation': add(lambda t: [0, 14 * flat(t), 0])},
}
for side, sg in SIDES:
    for i in (1, 2, 3):
        kick = lambda t, i=i, sg=sg: 7 * flat(t) * math.sin(TAU * t / 0.24 + i * 2 + sg)
        mods[f'leg_{side}_{i}_1'] = {'rotation': add(lambda t, sg=sg, kick=kick: [0, kick(t), sg * 16 * flat(t)])}
        mods[f'leg_{side}_{i}_2'] = {'rotation': add(lambda t, sg=sg, kick=kick: [0, 0, -sg * (56 * flat(t) + abs(kick(t)))])}
clips['sprawl'] = fresh(L, mods, loop=False, steps=72)

# Drop wind-up (dropWarning, 12 ticks): still clinging, it lets its front feet go one after the other and spreads its fangs.
L = 0.6
mods = {
    'head': {'rotation': add(lambda t: [-18 * sst(0, 0.3, t), 0, 0])},
    'abdomen': {'rotation': add(lambda t: [10 * sst(0, 0.4, t) + 2 * math.sin(TAU * t / 0.08) * sst(0.2, 0.5, t), 0, 0])},
    'spines': {'rotation': add(lambda t: [22 * sst(0, 0.4, t), 0, 0])},
    'fang_left': {'rotation': add(lambda t: [0, -34 * sst(0.1, 0.4, t), 0])}, 'fang_right': {'rotation': add(lambda t: [0, 34 * sst(0.1, 0.4, t), 0])},
}
for (side, sg), t0 in zip(SIDES, (0.05, 0.25)):
    mods[f'leg_{side}_1_1'] = {'rotation': add(lambda t, sg=sg, t0=t0: [0, sg * 14 * sst(t0, t0 + 0.15, t), -sg * 26 * sst(t0, t0 + 0.15, t)])}
    mods[f'leg_{side}_1_2'] = {'rotation': add(lambda t, sg=sg, t0=t0: [0, 0, sg * 24 * sst(t0, t0 + 0.15, t)])}
clips['drop_windup'] = fresh(L, mods, loop='hold', steps=36)

write(M, clips)
check(M)
