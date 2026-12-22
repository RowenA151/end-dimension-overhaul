#!/usr/bin/env python3
"""The Chime Crawler, the Brood (2026-12-22): a pack hunter of the Crystal Hollows. A small amethyst head with pale slits,
thick calcite legs, and a heavy round abdomen like a geode, a cluster of crystals standing out of the top of it (their
own bone, `crystals`, so they can ring).

Its own clips, over the shared ones (crawler_clips.py): hum (it plants itself, abdomen up, the crystals shaking faster and
faster) and burst (the abdomen slams down and the crystals flare).
Run from the repo root: python3 scripts/models/chime_crawler.py
"""
import math

from animlib import TAU, add, fresh, write
from crawler_clips import check, crawler_clips
from crawler_kit import AMETHYST, CALCITE, CRYSTAL_GLOW, PALE_GLOW, Frame, Skin, seams, slit_face, write_model
from mobgen import Model
from posekit import settle, sst

M = 'chime_crawler'
m = Model(M, bounds=(2.4, 1.6, 0.5))
shell = Skin(AMETHYST, 'shell', lift=-0.06, vein=CALCITE, vein_at=seams)
under, joint = Skin(CALCITE, 'under', lift=-0.12), Skin(AMETHYST, 'joint', lift=0.1)
femur, shin, claw = Skin(CALCITE, 'femur', lift=-0.04), Skin(CALCITE, 'shin', lift=-0.16), Skin(AMETHYST, 'claw', lift=0.2)
crystal, tip = Skin(AMETHYST, 'crystal', rough=0.2), Skin(AMETHYST, 'tip', rough=0.1, lift=0.3, glow=CRYSTAL_GLOW)
face = slit_face(AMETHYST, 'face', PALE_GLOW, {(0, 1), (5, 1), (1, 2), (4, 2), (2, 1), (3, 1)})

f = Frame(m)
f.head.box((0, 4.6, -7.4), (6, 4, 4), face)
f.head.box((0, 6.9, -7), (6, 1, 4), shell)
f.fangs(-9.2, 3.4, joint, claw)
f.thorax.box((0, 5, -1.6), (8, 4, 6), under)
f.thorax.box((0, 7, -1.6), (7, 1, 5), shell)
a = f.abdomen
a.box((0, 5.4, 1.8), (4, 3, 2), joint)
for size in ((10, 7, 10), (12, 5, 8), (8, 9, 8), (8, 5, 12)):  # crossed boxes: the nearest a few cubes get to round
    a.box((0, 6.6, 7.4), size, shell)
c = m.bone('crystals', a, pivot=(0, 10.5, 7.4))
# (x, y, z, width, height, lean back, lean out)
for x, y, z, w, h, rx, rz in ((0, 11, 7.4, 3, 6, -8, 0), (-3, 10.4, 5.2, 2, 5, 14, 24), (3, 10.4, 6.2, 2, 4, 6, -26), (-1.8, 10.8, 10, 2, 4, -34, 14),
                              (2.6, 10.6, 10, 1, 4, -36, -22), (-4.8, 9, 8.4, 1, 4, -10, 50), (4.9, 9, 8.8, 1, 3, -14, -52), (0.8, 10.8, 4.2, 1, 3, 26, -8)):
    lean = dict(rotation=(rx, 0, rz), pivot=(x, y, z))
    c.cube((x - w / 2, y - 1, z - w / 2), (w, h, w), crystal, **lean)
    t = max(0.6, w - 1)
    c.cube((x - t / 2, y + h - 1, z - t / 2), (t, 1, t), tip, **lean)
s = m.bone('spinnerets', a, pivot=(0, 5, 10.6))
for sg in (1, -1):
    s.box((sg, 4.6, 14), (1, 1, 2), joint)
f.legs(4, [(8, 2.2, 40), (9, 1.8, -52), (3, 1.2, -84)], [femur, shin, claw], [[(0, 2, 3, joint)], [(0, 3, 2.4, shin)], []])
write_model(m)

clips = crawler_clips(M, belly_up=12.0, idle=(0.9, 0.6, 7.0, 10.0))
SIDES = (('left', 1), ('right', -1))

# Hum (burstWindup, 30 ticks): it plants its feet and tips its abdomen up at you; the crystals shake, faster and wider.
L = 1.5
up = lambda t: sst(0.0, 0.35, t)
ring = lambda t: math.sin(TAU * (5 * t + 4 * t * t)) * (0.25 + 0.75 * t / L) * up(t)
mods = {
    'body': {'position': add(lambda t: [0, -0.8 * up(t), 0.8 * up(t)]), 'rotation': add(lambda t: [5 * up(t), 0, 0])},
    'head': {'rotation': add(lambda t: [8 * up(t), 0, 0])},
    'abdomen': {'rotation': add(lambda t: [26 * up(t) + 0.8 * ring(t), 0, 1.2 * ring(t)]), 'scale': lambda t, b: [1 + 0.03 * ring(t)] * 3},
    'crystals': {'rotation': add(lambda t: [0, 0, 4 * ring(t)]), 'scale': lambda t, b: [1 + 0.1 * t / L, 1 + 0.25 * t / L + 0.06 * ring(t), 1 + 0.1 * t / L]},
    'fang_left': {'rotation': add(lambda t: [0, -16 * up(t), 0])}, 'fang_right': {'rotation': add(lambda t: [0, 16 * up(t), 0])},
}
clips['hum'] = fresh(L, mods, loop='hold', steps=120)

# Burst: the abdomen slams down, the crystals flare and ring themselves still.
L = 0.6
down = lambda t: sst(0.0, 0.08, t)
flare = lambda t: math.exp(-((t - 0.08) / 0.07) ** 2)
mods = {
    'body': {'position': add(lambda t: [0, -0.8 * (1 - down(t)) - 1.4 * flare(t), 0.8 * (1 - down(t))]), 'rotation': add(lambda t: [5 * (1 - down(t)) - 6 * flare(t), 0, 0])},
    'head': {'rotation': add(lambda t: [8 * (1 - down(t)) - 6 * flare(t), 0, 0])},
    'abdomen': {'rotation': add(lambda t: [26 * (1 - down(t)) - 8 * flare(t) + 3 * settle(t, 0.1, 1.0, 5.0, 7.0), 0, 0])},
    'crystals': {'rotation': add(lambda t: [0, 0, 7 * settle(t, 0.08, 1.0, 9.0, 6.0)]),
                 'scale': lambda t, b: [1 + 0.1 * (1 - down(t)) + 0.3 * flare(t), 1 + 0.25 * (1 - down(t)) + 0.5 * flare(t), 1 + 0.1 * (1 - down(t)) + 0.3 * flare(t)]},
}
clips['burst'] = fresh(L, mods, loop=False, steps=48)

write(M, clips)
check(M)
