"""The Chainbound Crawler (2026-12-17; its own clips 2026-12-18): a Seam Crawler the Keeper's builders yoked into its
service. The Seam Crawler's body and legs with the same bones and hinges (LifeLayerTest SHARED_RIGS checks it), plus
End Stone plates riveted over its thorax and abdomen (their own bones, plate_front and plate_back, so they can rattle),
a collar of chain links behind its head, a long chain trailing from its abdomen (chain_1 .. chain_5, swung by the life
layer and by the lash clips) and one green Eye glint in the middle of its slits (glowmask).

Its animation file is the Seam Crawler's clips (copied from seam_crawler.animation.json: run seam_crawler_anims.py
first) with these of its own: walk (heavier and lower under its plates, the plates knocking at every step, the chain
dragging), lash_windup (it rears and swings the chain up over its back), lash (the chain whips forward over its head,
link after link) and yank (it hauls back on the chain, then lets it fall back to trail).
Writes geo/chainbound_crawler.geo.json, animations/chainbound_crawler.animation.json and
textures/entity/chainbound_crawler(.png, _glowmask.png). Run from the repo root: python3 scripts/models/chainbound_crawler.py

Order: crawlers.py, then seam_crawler_anims.py, then this. Rerun this script every time seam_crawler_anims.py (or
crawlers.py) changes, or chainbound_crawler.animation.json keeps a stale copy of the Seam Crawler's clips.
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
    # a thin amethyst vein through the stone (2026-12-18, Rowen: not fully End Stone coloured)
    if face != 'down' and (x + 2 * y + w) % 9 == 0 and rng.random() < 0.7:
        a = rng.uniform(-10, 10)
        return (150 + a, 104 + a, 196 + a, 255) if face == 'up' else (118 + a, 82 + a, 158 + a, 255)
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
seg = Material(hexc('4a4152'), var=6, edge=0.2, specks=((hexc('7a5a9c'), 0.12),))  # amethyst-tinged joints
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
pf = m.bone('plate_front', th, pivot=(0, 6.5, 1.6))
pf.box((0, 7.0, -1.2), (9, 1.0, 5.6), plate)
# the collar: chain links laid round behind the head
for k, x in enumerate((-4.2, -2.6, -1.0, 0.6, 2.2, 3.8)):
    th.box((x, 6.0, -4.3), (1.2 if k % 2 == 0 else 0.5, 1.4 if k % 2 == 0 else 0.6, 0.5), iron)
ab = m.bone('abdomen', body, pivot=(0, 5.2, 2))
ab.box((0, 5.4, 6.2), (9, 2.4, 9), shell)
pb = m.bone('plate_back', ab, pivot=(0, 6.5, 2.0))
pb.box((0, 7.0, 5.6), (8.4, 1.0, 7.4), plate)
pb.box((0, 7.6, 5.6), (1.2, 0.4, 7.0), iron)  # the strap holding the plate on
for z in (2.6, 8.6):
    ab.box((0, 6.2, z), (9.4, 2.6, 0.6), iron)
sp = m.bone('spinnerets', ab, pivot=(0, 5, 10.6))
sp.box((0, 5, 11.2), (2, 1.2, 1.4), seg)
# the trailing chain: five bones of two links each, drooping back off the spinnerets to the ground
CHAIN = 5
LINK = 3.0
par, z0 = ab, 11.4
for i, droop in enumerate((-12, -5, -4, -3, -2)):
    c = m.bone(f"chain_{i + 1}", par, pivot=(0, 5.6, z0), rotation=(droop, 0, 0))
    c.box((0, 5.6, z0 + 0.75), (0.5, 1.2, 1.6), iron)
    c.box((0, 5.6, z0 + 2.25), (1.2, 0.5, 1.6), iron)
    if i == CHAIN - 1:
        c.box((0, 5.6, z0 + 3.3), (1.4, 1.4, 0.6), iron)  # the broken end: a heavy open link
    par, z0 = c, z0 + LINK

for i, (z, yaw) in enumerate(((-3.6, -40), (-1.2, -5), (1.2, 32))):
    for s in (1, -1):
        nm = f'leg_{"left" if s > 0 else "right"}_{i + 1}'
        leg(m, th, nm, s, (4.6 * s, 5.4, z), yaw, [(9, 1.1, 42), (11, 0.9, -58), (2.6, 0.6, -88)], [legm, legm, legtip])

apath = os.path.join(ASSETS, 'animations', 'chainbound_crawler.animation.json')
if os.path.exists(apath):
    os.remove(apath)  # every clip is (re)written below
m.write()

# ------------------------------------------------------------------ clips
from animlib import add, bump, env, fresh, load, sn, write
from animcheck import Rig
from gaitlib import legs_gait, speed_bps
from posekit import TAU, settle, sst, window

M = 'chainbound_crawler'
rig = Rig(M)
SIDES = (("left", 1), ("right", -1))
LEGS = [[(f"leg_{side}_{i}_1", [0, 2]), (f"leg_{side}_{i}_2", [2]), (f"leg_{side}_{i}_3", [])] for side, _ in SIDES for i in (1, 2, 3)]
GROUND = 0.2
CHAINS = [f"chain_{i + 1}" for i in range(CHAIN)]

# The Seam Crawler's clips, every one, under this model's name (the bones are the same).
seam = load('seam_crawler')['animations']
clips = {k.split('.')[-1]: v for k, v in seam.items()}


def pose_mods(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def merge(*ms):
    out = {}
    for mm in ms:
        for b, chans in (mm or {}).items():
            out.setdefault(b, {}).update(chans)
    return out


# Walk: the Seam Crawler's tripod at the same stride and speed (so its planted feet keep the same pace), but carried
# lower and steadier under the plates: less sway, a heavier dip as each tripod lands, the plates knocking on their
# rivets a beat late, the chain swinging and dragging behind.
WALK_L, WALK_DUTY, WALK_STRIDE = 0.26, 0.5, 7.0
tripod = [0.5 * ((i + (0 if side == "left" else 1)) % 2) for side, _ in SIDES for i in (1, 2, 3)]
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

write(M, clips)
print("walk: %.2f blocks/s at speed 1 (the Seam Crawler's)" % speed_bps(WALK_L, WALK_DUTY, WALK_STRIDE))
print("  worst slip %.2f px" % Rig(M).foot_report("walk", [leg[-1][0] for leg in LEGS], WALK_STRIDE / (WALK_DUTY * WALK_L)))
