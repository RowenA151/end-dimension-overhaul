#!/usr/bin/env python3
"""Shardmole, animation pass (2026-12-18): a heavy little digger that waddles on spade hands and vanishes into the
ground, leaving its crystals standing like a cluster.

Run after shardmole.py (which rewrites the model): python3 scripts/models/shardmole_anims.py
Every clip is written here; Shardmole.java wires them (see the list at the end of this docstring).

Limbs: each limb (upper arm + spade hand, thigh + foot) is solved by IK over the real model (animcheck.Rig) at every
sample, on the hand's palm and the foot's sole, so the feet stay planted in the world: the walk is a four-beat
waddle (left hind, left fore, right hind, right fore; three quarters of the cycle down), the run a trot. Idles keep
the feet planted while it breathes, sniffs, scratches, shakes its crystals or nibbles at the ground.
Digging in: the spade hands throw dirt back and out in turn while the body noses down and sinks until only the
crystals stand above the ground; the crystals rise against the sinking body so they end upright on the surface.
Directions in the JSON: +X pitches a bone nose-down (a hanging limb swings back), -Y turns it to the creature's left.

Clips: idle, idle_sniff, idle_scratch, idle_shake, idle_eat (idles), walk, run, dig_in > burrowed, dig_out (state),
hurt (action), death.
"""
import math

import numpy as np

from animlib import TAU, bump, env, fresh, sn, write
from animcheck import Rig
from gaitlib import Table, jiggle, jiggle_once, limb_foot, smooth, solve_path, step_shape

M = "shardmole"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
CRYSTALS = [f"crystal_{i}" for i in range(7)]
# limbs: (chain, foot point in the last bone's unposed space (geo x negated))
LIMBS = []
for s, sx in SIDES:
    LIMBS.append(([(f"arm_{s}", [0, 2]), (f"claw_{s}", [0])], (-sx * 5.1, 0.1, -4.6)))
for s, sx in SIDES:
    LIMBS.append(([(f"hind_{s}", [0, 2]), (f"foot_{s}", [0])], (-sx * 3.9, 0.0, 4.0)))
NAMES = ["fore_l", "fore_r", "hind_l", "hind_r"]
GROUND = 0.0
SINK = 9.6   # px the body sinks when dug in
CROUCH = 0.3  # px it stands lower than the model's rest pose (knees and elbows a little bent)


def seg(u, a, b):
    return 0.0 if u <= a else 1.0 if u >= b else smooth((u - a) / (b - a))


def win(u, a, b):
    return math.sin(math.pi * (u - a) / (b - a)) if a < u < b else 0.0


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in (m or {}).items():
            out.setdefault(b, {}).update(chans)
    return out


def absolute(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def overrides(pose, t):
    return {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in pose.items()}


def foot_world(mats, k):
    chain, pt = LIMBS[k]
    return (mats[chain[-1][0]] @ np.array([*pt, 1.0]))[:3]


REST = [foot_world(rig.matrices({}, 0), k) * [1, 0, 1] + [0, GROUND, 0] for k in range(4)]


LIMIT = [115, 115, 100, 100]
STIFF = 0.004  # how much a limb would rather miss its mark a hair than whip (gaitlib.solve_path)
MISS = {}      # kind of clip -> the worst miss of any foot on the ground, px (checked at the end)


def limbs(L, steps, pose, target, free=None, name=None):
    """All four limbs solved over the whole loop at once: target(k, t) -> the foot's point in the root frame;
    free(k, t) -> (weight, [values]) blends a limb toward a free pose. Returns animlib mods (absolute) for every limb
    bone. Every clip ends on its first pose."""
    vals = {b: [] for chain, _ in LIMBS for b, _ in chain}
    ts = [L * i / steps for i in range(steps)]
    mats = [rig.matrices({}, t, overrides(pose, t)) for t in ts]
    for k, (chain, pt) in enumerate(LIMBS):
        parent = rig.bones[chain[0][0]]["parent"]
        sols, miss = solve_path(limb_foot(rig, chain, [m[parent] for m in mats], pt), [target(k, t) for t in ts],
                                [0.0, 0.0, 0.0], STIFF, -LIMIT[k], LIMIT[k])
        MISS[name] = max(MISS.get(name, 0.0), max(m for m, t in zip(miss, ts)
                             if target(k, t)[1] <= GROUND and not (free and free(k, t)[0])))
        for i, t in enumerate(ts + [0.0]):
            sol = sols[i % steps]
            if free:
                w, fp = free(k, t)
                sol = [a + (b - a) * w for a, b in zip(sol, fp)]
            vals[chain[0][0]].append([sol[0], 0, sol[1]])
            vals[chain[1][0]].append([sol[2], 0, 0])
    return {b: {"rotation": (lambda tab: lambda t, base: tab(t))(Table(L, v))} for b, v in vals.items()}


def planted(off=None):
    return lambda k, t: REST[k] + np.array(off(k, t) if off else (0, 0, 0))


# ------------------------------------------------------------------ idle base
def base_pose(L, extra=None):
    """A deep breath that heaves its whole back (period 2 s, the slower sway and look 4 s: every idle is 4 or 8 s long, so each ends where the main idle starts), its weight rolling
    from one side to the other over planted feet, the head nosing left and right, the snout working, whiskers flicking,
    the crystals rocking on its back a beat behind, the tail wagging. Sized to be seen from six blocks off."""
    nose = lambda t: 13 * (seg((t / 4) % 1, 0.05, 0.17) - 2 * seg((t / 4) % 1, 0.45, 0.6) + seg((t / 4) % 1, 0.9, 1.0))
    pose = {
        "root": {"position": lambda t: [0, -CROUCH, 0]},
        "body": {"scale": lambda t: [1 + 0.055 * sn(2.0, t), 1 + 0.07 * sn(2.0, t), 1 + 0.02 * sn(2.0, t)],
                 "position": lambda t: [0.35 * sn(4.0, t), -0.35 + 0.35 * sn(2.0, t), 0],
                 "rotation": lambda t: [1.2 * sn(2.0, t, 0.8), 0.1 * nose(t), 2.6 * sn(4.0, t, 0.3)]},
        "head": {"rotation": lambda t: [4 * sn(2.0, t, 1.0), nose(t), -0.25 * nose(t)]},
        "snout": {"rotation": lambda t: [-9 * max(0, sn(0.5, t)) ** 3 * (0.5 + 0.5 * sn(2.0, t)), 0, 0]},
        "whisker_l": {"rotation": lambda t: [0, -16 * max(0, sn(1.0, t, 0.3)) ** 5, 0]},
        "whisker_r": {"rotation": lambda t: [0, 16 * max(0, sn(1.0, t, 1.9)) ** 5, 0]},
        "jaw": {"rotation": lambda t: [1.0 + sn(2.0, t, 2.0), 0, 0]},
        "tail": {"rotation": lambda t: [0, 20 * sn(2.0, t), 0]},
        "tail_tip": {"rotation": lambda t: [0, 24 * sn(2.0, t, -1.0), 0]},
    }
    for i, c in enumerate(CRYSTALS):
        pose[c] = {"scale": (lambda i: lambda t: [1, 1 + 0.03 * sn(2.0, t, i * 1.3), 1])(i),
                   "rotation": (lambda i: lambda t: [2.5 * sn(2.0, t, -0.9 - i * 0.2), 0, 3.5 * sn(4.0, t, -0.8 - i * 0.2)])(i)}
    for b, ch in (extra or {}).items():
        for c, fn in ch.items():
            if b in pose and c in pose[b]:
                old = pose[b][c]
                mulc = c == "scale"
                pose[b][c] = (lambda old, fn, mulc: lambda t: [x * y if mulc else x + y for x, y in zip(old(t), fn(t))])(old, fn, mulc)
            else:
                pose.setdefault(b, {})[c] = fn
    return pose


def standing(L, pose, steps, off=None, free=None, loop=True):
    return fresh(L, merge(absolute(pose), limbs(L, steps, pose, planted(off), free, "standing")), loop=loop, steps=steps)


clips = {}
L = 4.0
clips["idle"] = standing(L, base_pose(L), 40)

# Sniff and look: it lifts its front off its hands a little, points the snout up and sniffs in quick bursts (the nose
# star flexing, whiskers forward), turns to the left, then the right, and settles.
L = 8.0
up = env(L, 0.12, 0.16, start=0.3, end=6.6)
burst = lambda t: sum(max(0.0, math.sin(TAU * (t - t0) / 0.18)) ** 2 * (t0 < t < t0 + 0.72) for t0 in (1.0, 2.6, 4.2))
look = lambda t: 22 * seg(t, 1.8, 2.2) * (1 - seg(t, 3.0, 3.4)) - 22 * seg(t, 3.3, 3.7) * (1 - seg(t, 4.6, 5.0))
pose = base_pose(L, {
    "body": {"rotation": lambda t: [-5 * up(t), 0.12 * look(t), 0], "position": lambda t: [0, 0.15 * up(t), 0]},
    "head": {"rotation": lambda t: [-14 * up(t) - 3 * burst(t), look(t) * 0.75, -0.12 * look(t)]},
    "snout": {"rotation": lambda t: [-6 * burst(t), 0, 0], "scale": lambda t: [1 + 0.05 * burst(t), 1 + 0.05 * burst(t), 1 - 0.06 * burst(t)]},
    "whisker_l": {"rotation": lambda t: [0, 14 * up(t) - 8 * burst(t), 0]},
    "whisker_r": {"rotation": lambda t: [0, -14 * up(t) + 8 * burst(t), 0]},
})
clips["idle_sniff"] = standing(L, pose, 96)

# Scratch: it leans onto its left side, the right hind foot comes up to the flank and scratches in quick strokes,
# the head tilting into it, eyes squeezed; a shake of the ear after.
L = 8.0
lean = env(L, 0.13, 0.15, start=0.5, end=5.0)
strokes = lambda t: math.sin(TAU * t / 0.16) * env(L, 0.1, 0.1, start=1.4, end=4.0)(t)
pose = base_pose(L, {
    "body": {"rotation": lambda t: [-4 * lean(t), 0, -7 * lean(t) + 1.2 * strokes(t)], "position": lambda t: [0.4 * lean(t), -0.3 * lean(t), 0]},
    "head": {"rotation": lambda t: [4 * lean(t), 10 * lean(t), -16 * lean(t) + 2 * strokes(t)]},
    "tail": {"rotation": lambda t: [0, 14 * lean(t), 0]},
})


def scratch_free(k, t):
    if NAMES[k] != "hind_r":
        return (0.0, [0, 0, 0])
    w = seg(t, 0.9, 1.3) * (1 - seg(t, 4.1, 4.5))
    return (w, [-30 + 12 * strokes(t), 40, -45 + 20 * strokes(t)])


clips["idle_scratch"] = standing(L, pose, 128, free=scratch_free)

# Shake: like a wet dog, a shiver that runs head to tail; each crystal rattles a moment behind the body, the tail
# flails last, and it blinks the dust out of its eyes.
L = 4.0
sh = env(L, 0.2, 0.35, start=0.8, end=2.6)
osc = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.16) * sh(t - lag)
pose = base_pose(L, {
    "body": {"rotation": lambda t: [0, 5 * osc(t, 0.03), 6 * osc(t, 0.03)]},
    "head": {"rotation": lambda t: [0, -10 * osc(t), -6 * osc(t)]},
    "tail": {"rotation": lambda t: [0, 25 * osc(t, 0.08), 0]},
    "tail_tip": {"rotation": lambda t: [0, 35 * osc(t, 0.12), 0]},
    "whisker_l": {"rotation": lambda t: [0, -15 * osc(t, 0.05), 0]},
    "whisker_r": {"rotation": lambda t: [0, -15 * osc(t, 0.05), 0]},
})
for i, c in enumerate(CRYSTALS):
    j = jiggle(lambda t, i=i: osc(t, 0.04 + 0.01 * i), L, 7 + i * 0.6, 0.15)
    rock = pose[c]["rotation"]
    pose[c]["rotation"] = (lambda i, j, rock: lambda t: [rock(t)[0] + 6 * j(t), 0, rock(t)[2] + (10 + i) * osc(t, 0.05 + 0.015 * i) + 8 * j(t)])(i, j, rock)
clips["idle_shake"] = standing(L, pose, 96)

# Eat: it scrapes the ground once with its left spade, noses down into the scrape and nibbles (the jaw working fast,
# the snout pushing), then lifts its head and chews with its cheeks.
L = 8.0
down = env(L, 0.12, 0.2, start=1.3, end=4.0)
chew = lambda t: max(0.0, math.sin(TAU * t / 0.22)) * (env(L, 0.1, 0.1, start=1.6, end=3.8)(t) + env(L, 0.1, 0.2, start=4.0, end=5.4)(t))
pose = base_pose(L, {
    "body": {"rotation": lambda t: [6 * down(t), 0, 0]},
    "head": {"rotation": lambda t: [24 * down(t) + 3 * chew(t), 0, 0]},
    "snout": {"rotation": lambda t: [5 * chew(t), 0, 0]},
    "jaw": {"rotation": lambda t: [9 * chew(t), 0, 0]},
})


def scrape_off(k, t):
    if NAMES[k] != "fore_l":
        return (0, 0, 0)
    w = win(t, 0.4, 1.3)
    return (0, 1.4 * w, -2.0 * math.sin(math.pi * min(1, max(0, (t - 0.4) / 0.9))) + 1.2 * win(t, 0.8, 1.3))


clips["idle_eat"] = standing(L, pose, 128, off=scrape_off)


# ------------------------------------------------------------------ walk and run
def gait(L, stride, duty, phases, steps, lift, bob, roll, yaw, pitch=0.0, low=0.6):
    pose = {
        "root": {"position": lambda t: [0, -low + bob * (0.5 + 0.5 * math.cos(TAU * 2 * t / L)), 0]},
        "body": {"rotation": lambda t: [pitch + 2.5 * sn(L / 2, t, 0.4), yaw * sn(L, t), roll * sn(L, t, 0.5)]},
    }

    def target(k, t):
        f, h = step_shape(t / L - phases[k], duty, lift)
        p = REST[k]
        back = 0.9 if k < 2 else 0.0  # the spade hands step centred under the shoulder (their reach forward is short)
        return np.array([p[0], GROUND + h, p[2] + back - stride * f])

    mods = limbs(L, steps, pose, target, name="gait")
    feel = {
        "head": {"rotation": lambda t: [-6 * sn(L / 2, t, 1.2), -1.3 * yaw * sn(L, t), -0.6 * roll * sn(L, t, 0.5)]},
        "snout": {"rotation": lambda t: [-5 * sn(L / 2, t, 2.0), 0, 0]},
        "tail": {"rotation": lambda t: [0, 3.2 * yaw * sn(L, t, -1.2), 0]},
        "tail_tip": {"rotation": lambda t: [0, 4.4 * yaw * sn(L, t, -2.0), 0]},
        "whisker_l": {"rotation": lambda t: [0, 9 * sn(L / 2, t), 0]},
        "whisker_r": {"rotation": lambda t: [0, -9 * sn(L / 2, t), 0]},
    }
    for i, c in enumerate(CRYSTALS):
        feel[c] = {"rotation": (lambda i: lambda t: [5 * sn(L / 2, t, 1.5 + i * 0.3), 0, 6 * sn(L, t, -0.6 - i * 0.25)])(i)}
    return fresh(L, merge(absolute(pose), absolute(feel), mods), steps=steps)


# four-beat walk: left hind, left fore, right hind, right fore
WALK_L, WALK_S, WALK_D = 0.56, 3.2, 0.68
RUN_L, RUN_S, RUN_D = 0.32, 3.4, 0.5
clips["walk"] = gait(WALK_L, WALK_S, WALK_D, [0.25, 0.75, 0.0, 0.5], 42, lift=1.5, bob=0.4, roll=5.5, yaw=4.0)
clips["run"] = gait(RUN_L, RUN_S, RUN_D, [0.0, 0.5, 0.5, 0.0], 30, lift=1.6, bob=0.4, roll=3.0, yaw=3.0)


# ------------------------------------------------------------------ digging in and out
def dig_hands(t, w, rate=0.28, lag=0.0):
    """The spades' scoop: hands reach forward and down, then sweep back and out, throwing dirt; alternating."""
    out = {}
    for s, sx in SIDES:
        ph = 0.0 if s == "l" else 0.5
        u = ((t - lag) / rate + ph) % 1.0
        reach = math.sin(TAU * u)
        out[f"arm_{s}"] = [(-30 * reach + 18) * w, 0, sx * (-12 - 18 * max(0.0, -reach)) * w]
        out[f"claw_{s}"] = [(25 * reach + 10) * w, 0, 0]
    return out


def table_clip(L, steps, rows_fn, loop):
    rows = [rows_fn(L * i / steps) for i in range(steps + 1)]
    bones = sorted({b for r in rows for b in r})
    mods = {}
    for b in bones:
        for ci, ch in enumerate(("rotation", "position", "scale")):
            d = [1, 1, 1] if ch == "scale" else [0, 0, 0]
            vals = [list(r[b][ci]) if b in r else d for r in rows]
            if any(v != vals[0] for v in vals) or vals[0] != d:
                mods.setdefault(b, {})[ch] = (lambda tab: lambda t, base: tab(t))(Table(L, vals))
    return fresh(L, mods, loop=loop, steps=steps)


def R(rot=(0, 0, 0), pos=(0, 0, 0), sc=(1, 1, 1)):
    return (tuple(rot), tuple(pos), tuple(sc))


# The dug-in pose: sunk, level, the crystals raised against the sink so their roots sit just under the surface.
CRYS_RISE = 2.6


def buried(t, twitch=0.0):
    ov = {"root": R(pos=(0, -SINK, 0)), "crystals": R(pos=(0, CRYS_RISE, 0))}
    ov["head"] = R((18, 0, 0))
    for s, sx in SIDES:
        ov[f"arm_{s}"] = R((40, 0, -sx * 25))
        ov[f"claw_{s}"] = R((30, 0, 0))
        ov[f"hind_{s}"] = R((-30, 0, 0))
        ov[f"foot_{s}"] = R((40, 0, 0))
    ov["tail"] = R((20, 0, 0))
    return ov


# Dig in (1.4 s): anticipation (it ducks its head and gathers), then the spades churn in turn, throwing dirt back
# and out, the body noses down and sinks in jerks with each scoop, the rump and tail go last, the crystals settle.
L = 1.4


def dig_in(t):
    u = t / L
    w = seg(u, 0.1, 0.2) * (1 - seg(u, 0.85, 1.0))
    sink = seg(u, 0.18, 0.92) + 0.04 * math.sin(TAU * t / 0.14) * win(u, 0.2, 0.85)
    final = buried(t)
    ov = {}
    ov["root"] = R(pos=(0, -CROUCH + (CROUCH - SINK) * sink, 0))
    nose = 20 * win(u, 0.1, 0.8)
    ov["body"] = R((nose - 4 * win(u, 0.0, 0.14), 0, 3 * math.sin(TAU * t / 0.28) * w),
                   sc=(1 + 0.05 * win(u, 0.0, 0.14), 1 - 0.06 * win(u, 0.0, 0.14), 1))
    ov["crystals"] = R(pos=(0, CRYS_RISE * seg(u, 0.5, 1.0), 0), rot=(-nose * seg(u, 0.4, 0.9), 0, 0))
    ov["head"] = R((10 * win(u, 0.0, 0.2) + 18 * seg(u, 0.2, 0.6), 0, 4 * math.sin(TAU * t / 0.28) * w))
    hands = dig_hands(t, w)
    for s, sx in SIDES:
        fa, fc = final[f"arm_{s}"][0], final[f"claw_{s}"][0]
        e = seg(u, 0.8, 1.0)
        ov[f"arm_{s}"] = R([a + (b - a) * e for a, b in zip(hands[f"arm_{s}"], fa)])
        ov[f"claw_{s}"] = R([a + (b - a) * e for a, b in zip(hands[f"claw_{s}"], fc)])
        ov[f"hind_{s}"] = R((-30 * seg(u, 0.3, 0.9) + 15 * math.sin(TAU * t / 0.2 + (0 if s == 'l' else 3)) * win(u, 0.3, 0.9), 0, 0))
        ov[f"foot_{s}"] = R((40 * seg(u, 0.3, 0.9), 0, 0))
    ov["tail"] = R((20 * seg(u, 0.5, 1.0), 25 * math.sin(TAU * t / 0.3) * win(u, 0.2, 0.9), 0))
    for i, c in enumerate(CRYSTALS):
        ov[c] = R((0, 0, 6 * math.sin(TAU * t / 0.14 + i) * win(u, 0.3, 1.0)))
    return ov


clips["dig_in"] = table_clip(L, 56, dig_in, loop="hold")

# Burrowed (loop, 5 s): only the crystals stand above the ground; now and then one twitches, and the cluster
# shifts as the mole breathes and turns under the earth.
L = 5.0


def burrowed(t):
    ov = buried(t)
    ov["crystals"] = R(pos=(0, CRYS_RISE + 0.12 * sn(2.5, t), 0), rot=(0, 3 * sn(L, t), 1.2 * sn(L / 2, t, 1)))
    for i, c in enumerate(CRYSTALS):
        tw = bump(0.6 + i * 0.63, 0.1)(t)
        ov[c] = R((5 * tw * math.sin(i * 2.4), 0, 7 * tw * (1 if i % 2 else -1)), sc=(1, 1 + 0.02 * sn(2.5, t, i), 1))
    return ov


clips["burrowed"] = table_clip(L, 60, burrowed, loop=True)

# Dig out (1.2 s): the crystals heave, the snout breaks the surface first, the spades reach out onto the ground and
# haul it up, the hind legs kick it free, and it ends with a shake that throws the dirt off its crystals.
L = 1.2
shake = lambda t: math.sin(TAU * t / 0.13) * win(t / L, 0.72, 1.0)


def dig_out_pose(t):
    u = t / L
    rise = seg(u, 0.1, 0.72)
    final = buried(0)
    ov = {}
    ov["root"] = R(pos=(0, -SINK * (1 - rise) - CROUCH * rise + 0.5 * win(u, 0.55, 0.8), 0))
    nose_up = -24 * win(u, 0.05, 0.75)
    ov["body"] = R((nose_up, 3 * shake(t), 6 * shake(t)))
    ov["crystals"] = R(pos=(0, CRYS_RISE * (1 - seg(u, 0.05, 0.45)) + 0.6 * win(u, 0.0, 0.15), 0),
                       rot=(-nose_up * 0.5 * seg(u, 0.0, 0.3), 0, 0))
    ov["head"] = R((18 * (1 - seg(u, 0.05, 0.3)) - 14 * win(u, 0.15, 0.65), -5 * shake(t), -4 * shake(t)))
    ov["snout"] = R((-8 * win(u, 0.15, 0.5), 0, 0))
    for s, sx in SIDES:
        reach = win(u, 0.2, 0.7)
        e = 1 - seg(u, 0.0, 0.25)
        haul = seg(u, 0.35, 0.65)
        ov[f"arm_{s}"] = R((final[f"arm_{s}"][0][0] * e - 55 * reach * (1 - haul) + 25 * reach * haul, 0, final[f"arm_{s}"][0][2] * e - sx * 10 * reach))
        ov[f"claw_{s}"] = R((final[f"claw_{s}"][0][0] * e + 30 * reach * (1 - haul), 0, 0))
        kick = win(u, 0.45, 0.85)
        ov[f"hind_{s}"] = R((final[f"hind_{s}"][0][0] * (1 - seg(u, 0.4, 0.8)) + 25 * kick * math.sin(TAU * t / 0.2 + (0 if s == 'l' else 2)), 0, 0))
        ov[f"foot_{s}"] = R((final[f"foot_{s}"][0][0] * (1 - seg(u, 0.4, 0.85)), 0, 0))
    ov["tail"] = R((20 * (1 - seg(u, 0.5, 0.9)), 30 * shake(t), 0))
    ov["tail_tip"] = R((0, 40 * math.sin(TAU * (t - 0.04) / 0.13) * win(u, 0.72, 1.0), 0))
    for i, c in enumerate(CRYSTALS):
        ov[c] = R((0, 0, (10 + i) * math.sin(TAU * (t - 0.02 * i) / 0.13) * win(u, 0.74, 1.0)))
    return ov


clips["dig_out"] = table_clip(L, 48, dig_out_pose, loop="hold")

# ------------------------------------------------------------------ hurt and death
L = 0.4
hit = lambda t: math.exp(-((t - 0.05) / 0.05) ** 2)
rec = jiggle_once(lambda t: -hit(t), L, 5.0, 0.3)
mods = {
    "body": {"scale": lambda t, b: [1 + 0.14 * hit(t) - 0.06 * rec(t), 1 - 0.22 * hit(t) + 0.12 * rec(t), 1 + 0.08 * hit(t)],
             "position": lambda t, b: [0, 1.8 * bump(0.15, 0.11)(t), 0.8 * bump(0.12, 0.11)(t)]},
    "root": {"rotation": lambda t, b: [-8 * bump(0.12, 0.11)(t), 0, 11 * bump(0.14, 0.13)(t) - 4 * bump(0.3, 0.08)(t)]},
    "head": {"rotation": lambda t, b: [-24 * hit(t) + 8 * rec(t), 0, -9 * bump(0.16, 0.12)(t)]},
    "snout": {"rotation": lambda t, b: [-10 * hit(t), 0, 0]},
    "jaw": {"rotation": lambda t, b: [12 * hit(t), 0, 0]},
}
for i, c in enumerate(CRYSTALS):
    mods[c] = {"rotation": (lambda i: lambda t, b: [6 * rec(t - 0.01 * i), 0, (8 + i) * rec(t - 0.01 * i)])(i)}
clips["hurt"] = fresh(L, mods, loop=False, steps=24)

# Death (1.3 s, held): it rears with its snout up, topples onto its side, the spades paddle twice and curl in.
L = 1.3


def death(t):
    u = t / L
    fall = seg(u, 0.18, 0.6)
    ov = {"root": R((0, 0, 90 * fall + 5 * bump(0.64, 0.06)(u)), (0, 4.6 * fall + 1.2 * math.sin(math.pi * fall), 0))}
    ov["body"] = R((-10 * win(u, 0.0, 0.3), 0, 0))
    ov["head"] = R((-15 * win(u, 0.0, 0.35) + 12 * seg(u, 0.6, 1.0), 0, 0))
    ov["jaw"] = R((18 * seg(u, 0.5, 0.9), 0, 0))
    ov["snout"] = R((-6 * seg(u, 0.6, 1.0), 0, 0))
    slow = max(0.0, 1 - u) ** 1.5
    for s, sx in SIDES:
        pad = 28 * math.sin(TAU * t * 2.5 + (0 if s == 'l' else 1.4)) * slow * fall
        ov[f"arm_{s}"] = R((pad - 30 * seg(u, 0.7, 1.0), 0, 0))
        ov[f"claw_{s}"] = R((45 * seg(u, 0.7, 1.0), 0, 0))
        ov[f"hind_{s}"] = R((-pad * 0.7 + 20 * seg(u, 0.7, 1.0), 0, 0))
        ov[f"foot_{s}"] = R((-25 * seg(u, 0.7, 1.0), 0, 0))
    ov["tail"] = R((0, -25 * seg(u, 0.5, 1.0), 0))
    return ov


clips["death"] = table_clip(L, 44, death, loop="hold")

write(M, clips)

# ------------------------------------------------------------------ checks
rig = Rig(M)
for name, L, S, D in (("walk", WALK_L, WALK_S, WALK_D), ("run", RUN_L, RUN_S, RUN_D)):
    v = S / (D * L)
    ln, tr = rig.clip(name)
    worst = 0.0
    for k in range(4):
        pts = [(ln * i / 120, foot_world(rig.matrices(tr, ln * i / 120), k)) for i in range(121)]
        low = min(p[1] for _, p in pts)
        st = [(t, p) for t, p in pts if p[1] - low < 0.05]
        slip = sum(abs((p1[2] - p0[2]) - v * (t1 - t0)) + 0.5 * abs(p1[0] - p0[0]) for (t0, p0), (t1, p1) in zip(st, st[1:]) if t1 - t0 < 1.5 * ln / 120)
        worst = max(worst, slip)
        print("  %s %-7s low %5.2f stance %3d%% slip %.2f px" % (name, NAMES[k], low, 100 * len(st) // len(pts), slip))
    print("%s: %.2f blocks/s at speed 1, worst slip %.2f px" % (name, S / 16 / (D * L), worst))
for name in ("idle", "idle_sniff", "idle_scratch", "idle_shake", "idle_eat"):
    ln, tr = rig.clip(name)
    drift = 0.0
    for k in range(4):
        p0 = foot_world(rig.matrices(tr, 0), k)
        for i in range(61):
            p = foot_world(rig.matrices(tr, ln * i / 60), k)
            if p[1] < 0.1:
                drift = max(drift, float(np.linalg.norm((p - p0)[[0, 2]])))
    print("%s: planted feet drift at most %.2f px" % (name, drift))
for what, most in (("gait", 0.35), ("standing", 0.3)):
    print("%s: a foot misses its mark by at most %.2f px" % (what, MISS[what]))
    assert MISS[what] < most, "a limb can't reach: shorten the stride or settle the body"
# dug in: everything but the crystals below the ground
ln, tr = rig.clip("burrowed")
mats = rig.matrices(tr, 0)
top = -1e9
for b, bone in rig.bones.items():
    if b.startswith("crystal"):
        continue
    for c in bone.get("cubes", []):
        (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
        for x in (ox, ox + sx):
            for y in (oy, oy + sy):
                for z in (oz, oz + sz):
                    top = max(top, (mats[b] @ np.array([-x, y, z, 1.0]))[1])
print("burrowed: highest non-crystal point %.2f px (want < 0)" % top)
