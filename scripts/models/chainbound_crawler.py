"""The Chainbound Crawler (2026-12-17): a Seam Crawler the Keeper's builders yoked into its service. The Seam Crawler's
body and legs with the same bones (so it plays seam_crawler.animation.json unchanged), plus an End Stone plate riveted
over its thorax and abdomen with iron rivets, a collar of chain links behind its head, a short chain trailing from
its abdomen, and one green Eye glint in the middle of its slits (glowmask).

Writes geo/chainbound_crawler.geo.json and textures/entity/chainbound_crawler(.png, _glowmask.png); no animation file
(the renderer reads the Seam Crawler's). Run from the repo root: python3 scripts/models/chainbound_crawler.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, ASSETS


def leg(m, parent, name, s, hip, yaw, segs, mats):
    """As crawlers.py's leg (yaw_sign -1): a jointed leg whose segments are bones hinged at the end of the last."""
    x, y, z = hip
    par, prev = parent, 0
    for i, (ln, th, ang) in enumerate(segs):
        b = m.bone(f'{name}_{i + 1}', par, pivot=(x, y, z), rotation=(0, -yaw * s if i == 0 else 0, -(ang - prev) * s))
        x0 = x if s > 0 else x - ln
        b.cube((x0, y - th / 2, z - th / 2), (ln, th, th), mats[min(i, len(mats) - 1)])
        par, x, prev = b, x + ln * s, ang


m = Model('chainbound_crawler', bounds=(2.4, 1, 0.3))


def shell_fn(face, x, y, w, h, rng):
    # the Seam Crawler's shadowed end stone, a shade warmer where the plate's rust has run
    if rng.random() < 0.08:
        return hexc('3f3c31')
    n = rng.uniform(-7, 7) + math.sin(x * 0.6 + y * 0.9) * 4
    c = (116, 108, 84) if face == 'up' else (90, 84, 66) if face != 'down' else (64, 61, 52)
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 14
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def plate_fn(face, x, y, w, h, rng):
    # the Keeper's banded end stone: pale and dressed, a dark band every fourth row, worn edges
    if face == 'up' and (x + 1) % 4 == 0 and (y + 1) % 4 == 0:
        return hexc('5a5a60')  # rivet
    n = rng.uniform(-6, 6)
    c = (214, 210, 160) if face == 'up' else (176, 170, 124)
    if y % 4 == 3:
        c = (150, 140, 100)
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 22
    return (c[0] + n, c[1] + n, c[2] + n, 255)


shell = Material((112, 107, 86), fn=shell_fn)
plate = Material((214, 210, 160), fn=plate_fn)
seg = Material(hexc('4a4638'), var=6, edge=0.2)
legm = Material(hexc('6d6852'), var=8, edge=0.1, specks=((hexc('48443a'), 0.15),))
legtip = Material(hexc('2d2a22'), var=4, edge=0)
slit = Material(hexc('1a0d2a'), var=2, edge=0, glow=(170, 90, 255, 255))
eye = Material(hexc('2f8f6e'), var=3, edge=0, glow=(120, 255, 190, 255))
mouth = Material(hexc('231b20'), var=4, edge=0.1)
iron = Material(hexc('3c3f4a'), var=10, edge=0.3, specks=((hexc('5d6170'), 0.25),))

root = m.bone('root')
body = m.bone('body', root, pivot=(0, 5, 0))
head = m.bone('head', body, pivot=(0, 5, -4))
head.box((0, 5, -7), (8, 2.2, 6), shell)
head.box((0, 5.6, -7.2), (6.5, 0.4, 5), seg)
for i, x in enumerate((-3, -1.8, 1.8, 3)):
    head.box((x, 5.2, -10.05), (0.7, 0.35, 0.2), slit)
head.box((0, 5.45, -10.1), (1.6, 1.0, 0.3), eye)  # the Eye's glint, where the middle slits were
# a brow plate over the eye
head.box((0, 6.35, -8.6), (5.0, 0.6, 3.2), plate)
for s in (1, -1):
    f = m.bone(f'fang_{"left" if s > 0 else "right"}', head, pivot=(1.6 * s, 4.2, -9.6))
    f.box((1.6 * s, 3.6, -10.4), (0.8, 1.4, 1.6), mouth)
th = m.bone('thorax', body, pivot=(0, 5, -1))
th.box((0, 5.2, -1.2), (10, 2.8, 6.4), shell)
th.box((0, 7.0, -1.2), (9, 1.0, 5.6), plate)
# the collar: chain links laid round behind the head
for k, x in enumerate((-4.2, -2.6, -1.0, 0.6, 2.2, 3.8)):
    th.box((x, 6.0, -4.3), (1.2 if k % 2 == 0 else 0.5, 1.4 if k % 2 == 0 else 0.6, 0.5), iron)
ab = m.bone('abdomen', body, pivot=(0, 5.2, 2))
ab.box((0, 5.4, 6.2), (9, 2.4, 9), shell)
ab.box((0, 7.0, 5.6), (8.4, 1.0, 7.4), plate)
ab.box((0, 7.6, 5.6), (1.2, 0.4, 7.0), iron)  # the strap holding the plate on
for z in (2.6, 8.6):
    ab.box((0, 6.2, z), (9.4, 2.6, 0.6), iron)
sp = m.bone('spinnerets', ab, pivot=(0, 5, 10.6))
sp.box((0, 5, 11.2), (2, 1.2, 1.4), seg)
# the trailing chain: three links hanging back off the spinnerets
ch = m.bone("chain", ab, pivot=(0, 5.6, 11.4), rotation=(-30, 0, 0))
for k in range(4):
    z = 12.0 + k * 1.3
    ch.box((0, 5.6, z), (0.5, 1.2, 1.4) if k % 2 == 0 else (1.2, 0.5, 1.4), iron)

for i, (z, yaw) in enumerate(((-3.6, -40), (-1.2, -5), (1.2, 32))):
    for s in (1, -1):
        nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
        leg(m, th, nm, s, (4.6 * s, 5.4, z), yaw, [(9, 1.1, 42), (11, 0.9, -58), (2.6, 0.6, -88)], [legm, legm, legtip])

# The clips are the Seam Crawler's: write a placeholder clip, then drop the animation file mobgen writes.
m.anim('idle', 1)
m.write()
os.remove(os.path.join(ASSETS, 'animations', 'chainbound_crawler.animation.json'))
