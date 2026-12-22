"""The Chainbound Crawler, the Carapace (2026-12-17; redesigned 2026-12-22): a crawler the Keeper's builders yoked into its
service. Low and broad, a shell of overlapping stone tergites under End Stone plates strapped on with iron (their own
bones, plate_front and plate_back, so they can rattle), a brow plate over one green Eye among its violet slits, a collar
of chain links behind its head and a long chain trailing from its abdomen (chain_1 .. chain_5, swung by the life layer
and by the lash clips).

Its own clips, over the shared ones (crawler_clips.py): walk (heavier and lower under its plates, the plates knocking at
every step, the chain dragging), lash_windup (it rears and swings the chain up over its back), lash (the chain whips
forward over its head, link after link), yank (it hauls back on the chain, then lets it fall back to trail) and deflect
(it ducks behind its plates as an arrow glances off them).
Run from the repo root: python3 scripts/models/chainbound_crawler.py
"""
import math

from animcheck import Rig
from animlib import TAU, add, bump, fresh, sn, write
from crawler_clips import GROUND, LEGS, WALK, check, crawler_clips, merge, pose_mods, tripod
from crawler_kit import CLAW, EYE, EYE_GLOW, IRON, PLATE, PLUM, STONE, VEIN, VIOLET_GLOW, Frame, Skin, seams, slit_face, write_model
from gaitlib import legs_gait
from mobgen import Model
from posekit import settle, sst

M = 'chainbound_crawler'
CHAIN, LINK = 5, 3.0
m = Model(M, bounds=(3, 1.2, 0.4))
RIVET = IRON[2]
rivets = lambda f, x, y, w, h: RIVET if f == 'up' and w > 4 and h > 2 and x in (1, w - 2) and y in (1, h - 2) else None
shell = Skin(STONE, 'shell', lift=-0.05, vein=VEIN, vein_at=seams)
under, joint = Skin(PLUM, 'under'), Skin(PLUM, 'joint', lift=0.1)
femur, shin, claw = Skin(STONE, 'femur', lift=-0.08), Skin(STONE, 'shin', lift=-0.2), Skin(CLAW, 'claw')
plate, iron, eye = Skin(PLATE, 'plate', face_fn=rivets), Skin(IRON, 'iron'), Skin(EYE, 'eye', glow=EYE_GLOW)
face = slit_face(PLUM, 'face', VIOLET_GLOW, {(0, 1), (1, 0), (4, 0), (5, 1)})

f = Frame(m)
f.head.box((0, 4.5, -8), (6, 3, 4), face)
f.head.box((0, 4.9, -9.9), (2, 2, 1), eye)
f.head.cube((-4, 6, -9.6), (8, 1, 5), shell, rotation=(-6, 0, 0), pivot=(0, 6, -5))
f.head.cube((-3, 6.9, -9.4), (6, 1, 4), plate, rotation=(-6, 0, 0), pivot=(0, 6, -5))
for s in (1, -1):
    f.head.box((3.5 * s, 5, -7), (1, 2, 3), shell)
f.fangs(-9.6, 3.0, joint, claw)
f.thorax.box((0, 5, -1.4), (8, 4, 6), under)
f.thorax.box((0, 6.6, -1.6), (9, 2, 6), shell)
for k, x in enumerate((-4.2, -2.1, 0, 2.1, 4.2)):  # the collar: links laid round behind the head
    wide = 2 if k % 2 == 0 else 1
    f.thorax.box((x, 7.4 if 0 < k < 4 else 6.2, -4.8), (wide, wide, 1), iron)
a = f.abdomen
a.box((0, 5, 1.8), (4, 2, 2), joint)
a.box((0, 5, 6.6), (8, 4, 9), under)
for z, w, y, r in ((2.2, 9, 6.4, 9), (5.0, 10, 6.9, 5), (7.8, 8, 6.5, -7)):  # overlapping tergites
    a.cube((-w / 2, y, z), (w, 2, 4), shell, rotation=(-r, 0, 0), pivot=(0, y, z))
a.box((0, 5, 11.6), (5, 3, 2), shell)
for name, bone, pivot, (cy, cz), (w, d) in (('plate_front', f.thorax, (0, 6.5, 1.6), (8.3, -1.4), (8, 6)), ('plate_back', a, (0, 6.5, 2.0), (9.3, 6), (9, 8))):
    p = m.bone(name, bone, pivot=pivot)
    p.box((0, cy, cz), (w, 1, d), plate)
    for s in (1, -1):
        p.box((s * (w / 2 + 0.5), cy - 1, cz), (1, 3, d - 2), plate)
    p.box((0, cy + 0.6, cz), (2, 1, d + 0.4), iron)  # the strap holding it on
sp = m.bone('spinnerets', a, pivot=(0, 5, 10.6))
for s in (1, -1):
    sp.box((1.2 * s, 5, 13), (1, 1, 2), joint)
parent, z0 = a, 12.6
for i, droop in enumerate((-12, -5, -4, -3, -2)):
    c = m.bone(f'chain_{i + 1}', parent, pivot=(0, 5.4, z0), rotation=(droop, 0, 0))
    c.box((0, 5.4, z0 + 0.75), (1, 2, 2), iron)
    c.box((0, 5.4, z0 + 2.25), (2, 1, 2), iron)
    if i == CHAIN - 1:
        c.box((0, 5.4, z0 + 3.6), (3, 2, 1), iron)  # the broken end: a heavy open link
    parent, z0 = c, z0 + LINK
f.legs(4.2, [(9, 2, 45), (11, 1.4, -55), (2.6, 1, -88)], [femur, shin, claw],
       [[(0, 2, 3, joint), (6.6, 3, 2.6, femur)], [(0, 4, 2, shin)], []])
write_model(m)

# ------------------------------------------------------------------ clips
rig = Rig(M)
CHAINS = [f"chain_{i + 1}" for i in range(CHAIN)]
clips = crawler_clips(M, belly_up=8.0, idle=(0.6, 0.9, 4.0, 13.0))

# Walk: the shared tripod at the same stride and speed (so its planted feet keep the same pace), but carried
# lower and steadier under the plates: less sway, a heavier dip as each tripod lands, the plates knocking on their
# rivets a beat late, the chain swinging and dragging behind.
WALK_L, WALK_DUTY, WALK_STRIDE = WALK
L = WALK_L
land = lambda t: math.exp(-((((t / L) % 0.5) - 0.06) / 0.07) ** 2)
late = lambda t: math.exp(-((((t / L) % 0.5) - 0.16) / 0.08) ** 2)
pose = {
    "body": {"position": lambda t: [0, -1.1 - 0.25 * land(t), 0], "rotation": lambda t: [1.5, 1.2 * sn(L, t), -0.8 * sn(L, t, 0.4)]},
    "abdomen": {"rotation": lambda t: [-1 + 1.2 * late(t), -2 * sn(L, t, -1.2), 0]},
    "head": {"rotation": lambda t: [0.5 - 1.0 * land(t), -1.5 * sn(L, t, math.pi), 0]},
    "fang_left": {"rotation": lambda t: [0, -4, 0]},
    "fang_right": {"rotation": lambda t: [0, 4, 0]},
    "plate_front": {"rotation": lambda t: [-1.6 * late(t), 0, 0.8 * sn(L, t, 0.6)]},
    "plate_back": {"rotation": lambda t: [1.8 * late(t), 0, -0.8 * sn(L, t, 1.0)]},
}
for k, b in enumerate(CHAINS):
    pose[b] = {"rotation": (lambda k: lambda t: [3 * (k + 1) * sn(L / 2, t, -0.9 - 0.6 * k), 4 * (k + 1) * sn(L, t, -1.3 - 0.7 * k), 0])(k)}
clips["walk"] = fresh(L, merge(pose_mods(pose), legs_gait(rig, L, LEGS, tripod, WALK_DUTY, 24, pose=pose, stride=WALK_STRIDE, lift=2.0,
                                                            ground=GROUND, spread=0.4)), steps=24)

# The lash clips key no legs: it may lash on the move, and the base clip keeps its feet.
# Lash wind-up (lashWindup, 8 ticks): it rears, front up and back, the abdomen cocked high; the chain is swung up over
# its back and round once overhead, gathering speed; the fangs spread.
L = 0.45
up = lambda t: sst(0.0, 0.3, t)
mods = {
    "body": {"rotation": add(lambda t: [-10 * up(t), 0, 0]), "position": add(lambda t: [0, 1.0 * up(t), 1.0 * up(t)])},
    "abdomen": {"rotation": add(lambda t: [24 * up(t), 0, 0])},
    "head": {"rotation": add(lambda t: [6 * up(t), 0, 0])},
    "fang_left": {"rotation": add(lambda t: [0, -26 * up(t), 0])},
    "fang_right": {"rotation": add(lambda t: [0, 26 * up(t), 0])},
    "plate_back": {"rotation": add(lambda t: [2 * math.sin(TAU * t / 0.1) * up(t), 0, 0])},
}
swing = lambda t: TAU * (0.6 * t + 1.6 * t * t)  # a circle overhead, quickening
for k, b in enumerate(CHAINS):
    mods[b] = {"rotation": (lambda k: add(lambda t: [60 * up(t) / (1 + 0.6 * k) + 14 * up(t) * math.sin(swing(t) - 0.6 * k),
                                                   0, 22 * up(t) * math.cos(swing(t) - 0.6 * k)]))(k)}
clips["lash_windup"] = fresh(L, mods, loop="hold", steps=27)

# Lash: from the wind-up's last pose the chain whips forward over its head, link after link (each snaps straight a few
# hundredths after the one before and overshoots), the body lunging after it and the fangs snapping shut.
L = 0.3
w0 = {b: clips["lash_windup"]["bones"][b]["rotation"] for b in CHAINS}
last = {b: list(w0[b].values())[-1]["post"]["vector"] for b in CHAINS}
LASH = (82.0, 40.0, 34.0, 28.0, 20.0)  # the chain's arc at full reach, link by link
lunge = lambda t: math.sin(math.pi * min(1.0, t / 0.22)) if t < 0.22 else 0.0
mods = {
    "body": {"rotation": add(lambda t: [-10 * (1 - sst(0.0, 0.08, t)) + 8 * lunge(t), 0, 0]),
             "position": add(lambda t: [0, 1.0 * (1 - sst(0.0, 0.1, t)), 1.0 * (1 - sst(0.0, 0.08, t)) - 1.6 * lunge(t)])},
    "abdomen": {"rotation": add(lambda t: [24 * (1 - sst(0.0, 0.1, t)) - 10 * lunge(t), 0, 0])},
    "head": {"rotation": add(lambda t: [6 * (1 - sst(0.0, 0.08, t)) + 6 * lunge(t), 0, 0])},
    "fang_left": {"rotation": add(lambda t: [0, -26 * (1 - sst(0.04, 0.1, t)) + 8 * bump(0.12, 0.05)(t), 0])},
    "fang_right": {"rotation": add(lambda t: [0, 26 * (1 - sst(0.04, 0.1, t)) - 8 * bump(0.12, 0.05)(t), 0])},
}
for k, b in enumerate(CHAINS):
    t0 = 0.02 + 0.025 * k
    # over the top: an arc from the tail up over its back to hang out ahead of its head (+X lifts a backward-pointing
    # bone), each link snapping into the arc a little after the one before, the rest lie
    # straight along it, overshooting as they snap
    whip = (lambda k, t0: lambda t: sst(t0, t0 + 0.08, t) + 0.25 * settle(t, t0 + 0.08, 1.0, 5.0, 9.0))(k, t0)
    target = [LASH[k], 0.0, 0.0]
    mods[b] = {"rotation": (lambda k, whip, a, tg: lambda t, base: [a[i] + (tg[i] - a[i]) * whip(t) for i in range(3)])(k, whip, last[b], target)}
clips["lash"] = fresh(L, mods, loop=False, steps=30)

# Yank: it hauls back on the chain (the body thrown back and nose up, braced), holds a beat, and the chain falls back
# over it and drops to trail behind, bouncing as it lands.
L = 0.6
haul = lambda t: sst(0.0, 0.08, t) * (1 - sst(0.25, 0.45, t))
fall = lambda t: sst(0.2, 0.42, t)
mods = {
    "body": {"rotation": add(lambda t: [-9 * haul(t), 0, 0]), "position": add(lambda t: [0, -0.4 * haul(t), 0.8 * haul(t)])},
    "abdomen": {"rotation": add(lambda t: [-8 * haul(t), 0, 0])},
    "head": {"rotation": add(lambda t: [-6 * haul(t), 0, 0])},
    "plate_front": {"rotation": add(lambda t: [2 * settle(t, 0.05, 1.0, 6.0, 9.0), 0, 0])},
    "plate_back": {"rotation": add(lambda t: [-2 * settle(t, 0.07, 1.0, 6.0, 9.0) + 1.5 * settle(t, 0.42, 1.0, 6.0, 9.0), 0, 0])},
}
for k, b in enumerate(CHAINS):
    taut = [LASH[k], 0.0, 0.0]
    mods[b] = {"rotation": (lambda k, tg: lambda t, base: [tg[0] * (1 - fall(t)) - (6 + 3 * k) * settle(t, 0.42 + 0.03 * k, 1.0, 3.0, 6.0)
                                                         - (4 * k * math.sin(math.pi * fall(t))), 0, 0])(k, taut)}
clips["yank"] = fresh(L, mods, loop=False, steps=36)

# Deflect: it ducks its head behind the brow and the plates jump on their rivets.
L = 0.35
duck = lambda t: bump(0.07, 0.07)(t)
mods = {
    "body": {"position": add(lambda t: [0, -1.0 * duck(t), 1.0 * duck(t)]), "rotation": add(lambda t: [6 * duck(t), 0, 0])},
    "head": {"rotation": add(lambda t: [14 * duck(t), 0, 0])},
    "plate_front": {"rotation": add(lambda t: [-5 * settle(t, 0.03, 1.0, 9.0, 9.0), 0, 0])},
    "plate_back": {"rotation": add(lambda t: [4 * settle(t, 0.05, 1.0, 9.0, 9.0), 0, 0])},
}
clips["deflect"] = fresh(L, mods, loop=False, steps=28)

write(M, clips)
check(M)
