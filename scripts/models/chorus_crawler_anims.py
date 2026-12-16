#!/usr/bin/env python3
"""Chorus Crawler, animation pass: a busy, eyeless worker that feels its way with its antennae.

Run after crawlers.py (which rewrites the model and its first clips): python3 scripts/models/chorus_crawler_anims.py
Every clip below replaces the one of the same name; hatch, enter_hive and tend stay as crawlers.py makes them.

Its eight legs stand and walk with planted feet (gaitlib: numeric IK over the real model), so the body can sway, bob,
rise and settle over them. Two gaits: a slow metachronal wave (each side's legs stepping back to front, three of four
feet down) for pottering about, a fast alternating tetrapod for the scurry it moves at most of the time, plus a turn on
the spot each way and a climb. The entity picks the clip and plays it at the speed the feet need (Anims.gait).
Directions in the JSON: +X pitches nose-down, -Y turns a bone to the creature's left, legs on the left are geo +x.
"""
import math

from animlib import TAU, add, bump, env, fresh, sn, write
from animcheck import Rig
from gaitlib import legs_gait, speed_bps

M = "chorus_crawler"
SIDES = (("left", 1), ("right", -1))
LEGS = [[(f"leg_{side}_{i}_1", [1, 2]), (f"leg_{side}_{i}_2", [2])] for side, _ in SIDES for i in (1, 2, 3, 4)]
LEG_NAMES = [f"leg_{side}_{i}" for side, _ in SIDES for i in (1, 2, 3, 4)]
GROUND = 0.15  # foot tips just on the ground (the modelled legs hover a pixel and a bit)
rig = Rig(M)


def legset(i, side):
    return LEG_NAMES.index(f"leg_{side}_{i}")


def pose_mods(pose):
    """Absolute pose functions {bone: {ch: fn(t)}} as animlib mods (over the rest pose)."""
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in m.items():
            out.setdefault(b, {}).update(chans)
    return out


def clip(length, pose, legs=None, extra=None, steps=None, loop=True):
    return fresh(length, merge(pose_mods(pose), legs or {}, extra or {}), loop=loop, steps=steps)


def stand(length, pose, steps, taps=()):
    """Legs standing under a moving body (feet planted), with optional taps: (leg, start, duration, reach px) where a
    foot lifts, reaches forward by `reach`, touches and comes back to its hold. A leg may tap more than once."""
    import numpy as np
    from gaitlib import ik, Table
    mods = legs_gait(rig, length, LEGS, [0] * 8, 1.0, steps, pose=pose, ground=GROUND, still=True)
    by_leg = {}
    for leg, t0, dur, reach in taps:
        by_leg.setdefault(legset(*leg), []).append((t0, dur, reach))
    rest = rig.matrices({}, 0)
    for k, its in by_leg.items():
        vals = {b: [] for b, _ in LEGS[k]}
        guess = [0.0, 0.0, 0.0]
        tipb = LEGS[k][-1][0]
        p0 = (rest[tipb] @ rig.tip(tipb))[:3].copy()
        p0[1] = GROUND
        for i in range(steps + 1):
            t = length * i / steps
            h = f = 0.0
            for t0, dur, reach in its:
                w = (t - t0) / dur
                if 0 < w < 1:
                    h += math.sin(math.pi * w)
                    f += reach * math.sin(math.pi * w) ** 2
            override = {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                            ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in pose.items()}
            mats = rig.matrices({}, t, override)
            target = np.array([p0[0], GROUND + 1.4 * h, p0[2] - f])
            sol = ik(rig, mats[rig.bones[LEGS[k][0][0]]["parent"]], LEGS[k], target, guess)
            guess = sol
            vals[LEGS[k][0][0]].append([0, sol[0], sol[1]])
            vals[LEGS[k][1][0]].append([0, 0, sol[2]])
        for b, v in vals.items():
            tab = Table(length, v)
            mods[b] = {"rotation": (lambda tab: lambda t, base: [x + y for x, y in zip(base, tab(t))])(tab)}
    return mods


def antennae(t, amp=(8, 6), period=2.3, base=(0, 0), lag=0.9):
    """Both antennae feeling about, never in step: (left, right) rotations."""
    l = [base[0] + amp[0] * sn(period, t), -base[1] + amp[1] * sn(period * 1.37, t, 0.4), 0]
    r = [base[0] + amp[0] * sn(period, t, lag), base[1] + amp[1] * sn(period * 1.21, t, 2.1), 0]
    return l, r


clips = {}

# ------------------------------------------------------------------ idles (all loops; the game picks among them)
# Main idle: a slow weight shift over planted feet, the head nodding a little, antennae feeling the air, mandibles
# working now and then. The life layer adds breathing on the abdomen, head looks and antenna flicks on top.
L = 4.0
pose = {
    "body": {"position": lambda t: [0.25 * sn(L, t), 0.12 * sn(L / 2, t, 0.5), 0.15 * sn(L, t, 1.2)],
             "rotation": lambda t: [1.2 * sn(L / 2, t, 0.5), 2.5 * sn(L, t, 0.3), -2 * sn(L, t)]},
    "abdomen": {"rotation": lambda t: [2 * sn(L / 2, t, 1.6), -3 * sn(L, t, 1.0), 0]},
    "head": {"rotation": lambda t: [3 * sn(L / 2, t, 2.2), -4 * sn(L, t, 1.5), 1.5 * sn(L, t, 0.2)]},
    "antenna_left": {"rotation": lambda t: antennae(t, period=L / 2)[0]},
    "antenna_right": {"rotation": lambda t: antennae(t, period=L / 2)[1]},
    "mandible_left": {"rotation": lambda t: [0, 10 * bump(1.2, 0.25)(t) + 8 * bump(1.7, 0.2)(t), 0]},
    "mandible_right": {"rotation": lambda t: [0, -12 * bump(1.25, 0.25)(t) - 6 * bump(1.75, 0.2)(t), 0]},
}
clips["idle"] = clip(L, pose, stand(L, pose, 48, taps=[((4, "right"), 2.6, 0.45, 0.6)]), steps=48)

# Scan: it rises on its legs, lifts its front and sweeps its antennae wide, left then right, testing the air.
L = 6.0
e = env(L, 0.18, 0.25)
sweep = lambda t: math.sin(TAU * t / L)
pose = {
    "body": {"position": lambda t: [0, 0.9 * e(t), 0.3 * e(t)],
             "rotation": lambda t: [-9 * e(t) + 1 * sn(L / 3, t), -6 * sweep(t) * e(t), 2 * sweep(t) * e(t)]},
    "abdomen": {"rotation": lambda t: [8 * e(t), 4 * sweep(t) * e(t), 0]},
    "head": {"rotation": lambda t: [-6 * e(t), -16 * sweep(t) * e(t), 4 * sweep(t) * e(t)]},
    "antenna_left": {"rotation": lambda t: [-25 * e(t) + 8 * sn(1.1, t), (-18 - 14 * sweep(t)) * e(t), 0]},
    "antenna_right": {"rotation": lambda t: [-25 * e(t) + 8 * sn(1.3, t, 1), (18 - 14 * sweep(t)) * e(t), 0]},
    "mandible_left": {"rotation": lambda t: [0, 14 * e(t), 0]},
    "mandible_right": {"rotation": lambda t: [0, -14 * e(t), 0]},
}
clips["idle_scan"] = clip(L, pose, stand(L, pose, 60), steps=60)

# Tap: head down, antennae on the ground, it pats the ground ahead with one front foot and then the other.
L = 5.0
e = env(L, 0.15, 0.2)
pose = {
    "body": {"position": lambda t: [0, -0.3 * e(t), -0.3 * e(t)], "rotation": lambda t: [7 * e(t), 0, 0]},
    "head": {"rotation": lambda t: [16 * e(t) + 3 * bump(1.6, 0.2)(t) + 3 * bump(3.3, 0.2)(t), -6 * bump(1.6, 0.6)(t) + 6 * bump(3.3, 0.6)(t), 0]},
    "abdomen": {"rotation": lambda t: [-4 * e(t), 0, 0]},
    "antenna_left": {"rotation": lambda t: [(38 + 6 * sn(0.7, t)) * e(t), 6 * e(t), 0]},
    "antenna_right": {"rotation": lambda t: [(38 + 6 * sn(0.8, t, 2)) * e(t), -6 * e(t), 0]},
    "mandible_left": {"rotation": lambda t: [0, 10 * e(t) * (0.5 + 0.5 * sn(0.4, t)), 0]},
    "mandible_right": {"rotation": lambda t: [0, -10 * e(t) * (0.5 + 0.5 * sn(0.4, t, 1)), 0]},
}
clips["idle_tap"] = clip(L, pose, stand(L, pose, 60, taps=[((1, "left"), 1.3, 0.45, 1.2), ((1, "left"), 1.9, 0.4, 1.0),
                                                          ((1, "right"), 3.0, 0.45, 1.2), ((1, "right"), 3.6, 0.4, 0.8)]), steps=60)

# Settle: it lowers itself onto its belly, antennae folding back, lies still a while, shuffles a back foot and rises.
L = 7.0
e = env(L, 0.2, 0.22)
pose = {
    "body": {"position": lambda t: [0, -1.0 * e(t), 0], "rotation": lambda t: [1.5 * e(t), 0, 0.6 * sn(L, t) * e(t)]},
    "abdomen": {"rotation": lambda t: [-5 * e(t) + 1.5 * sn(L / 4, t) * e(t), 0, 0]},
    "head": {"rotation": lambda t: [8 * e(t), 0, 2 * e(t)]},
    "antenna_left": {"rotation": lambda t: [-30 * e(t) + 4 * bump(4.2, 0.3)(t), -15 * e(t), 0]},
    "antenna_right": {"rotation": lambda t: [-28 * e(t), 14 * e(t) - 6 * bump(3.0, 0.25)(t), 0]},
}
clips["idle_settle"] = clip(L, pose, stand(L, pose, 70, taps=[((4, "left"), 3.6, 0.5, 0.5)]), steps=70)

# ------------------------------------------------------------------ locomotion
# Walk: the metachronal wave, slow and careful: on each side the legs step back to front, the sides half a cycle apart
# (plus a little more, so no two feet lift together); three of each side's four feet are always down.
WALK_L, WALK_DUTY, WALK_STRIDE = 0.5, 0.72, 2.8
phases = []
for side, _ in SIDES:
    for i in (1, 2, 3, 4):
        phases.append(((4 - i) * 0.25 + (0.0 if side == "left" else 0.5 + 0.06)) % 1)
L = WALK_L
pose = {
    "body": {"position": lambda t: [0.12 * sn(L, t), 0.12 * sn(L / 2, t, 0.8), 0],
             "rotation": lambda t: [0.8 * sn(L / 2, t), 2 * sn(L, t), -1.5 * sn(L, t, 0.6)]},
    "abdomen": {"rotation": lambda t: [1.5 * sn(L / 2, t, -0.8), -4 * sn(L, t, -1.0), 0]},
    "head": {"rotation": lambda t: [2 * sn(L / 2, t, 1.5), -3 * sn(L, t, math.pi), 0]},
    "antenna_left": {"rotation": lambda t: [-8 + 10 * sn(L, t), -6 + 8 * sn(L, t, 1.2), 0]},
    "antenna_right": {"rotation": lambda t: [-8 + 10 * sn(L, t, math.pi), 6 + 8 * sn(L, t, 2.6), 0]},
}
clips["walk"] = clip(L, pose, legs_gait(rig, L, LEGS, phases, WALK_DUTY, 30, pose=pose, stride=WALK_STRIDE, lift=1.4,
                                        ground=GROUND, spread=0.3), steps=30)

# Scurry: the fast alternating tetrapod (L1 R2 L3 R4 against R1 L2 R3 L4), half the feet down at a time; the body
# rocks from diagonal to diagonal, the abdomen swings behind, antennae swept forward and quivering.
RUN_L, RUN_DUTY, RUN_STRIDE = 0.24, 0.5, 3.6
phases = [0.5 * ((i + (0 if side == "left" else 1)) % 2) for side, _ in SIDES for i in (1, 2, 3, 4)]
L = RUN_L
pose = {
    "body": {"position": lambda t: [0, -0.35 + 0.18 * sn(L / 2, t, -0.6), 0],
             "rotation": lambda t: [2 + 1 * sn(L / 2, t), 3 * sn(L, t), -2.5 * sn(L, t, 0.4)]},
    "abdomen": {"rotation": lambda t: [-3 + 2 * sn(L / 2, t, -1.4), -6 * sn(L, t, -1.3), 0]},
    "head": {"rotation": lambda t: [-2 + 1.5 * sn(L / 2, t, 1.0), -3 * sn(L, t, math.pi), 0]},
    "antenna_left": {"rotation": lambda t: [-18 + 5 * sn(L / 2, t), -8 + 3 * sn(L, t), 0]},
    "antenna_right": {"rotation": lambda t: [-18 + 5 * sn(L / 2, t, 1.3), 8 + 3 * sn(L, t, 2), 0]},
    "mandible_left": {"rotation": lambda t: [0, 6, 0]},
    "mandible_right": {"rotation": lambda t: [0, -6, 0]},
}
clips["scurry"] = clip(L, pose, legs_gait(rig, L, LEGS, phases, RUN_DUTY, 16, pose=pose, stride=RUN_STRIDE, lift=1.6,
                                          ground=GROUND, spread=0.4), steps=16)

# Turning on the spot, each way: the tetrapod again, every foot planted turning the body about its centre.
TURN_L, TURN_DUTY, TURN_DEG = 0.4, 0.6, 16.0
for name, sign in (("turn_left", 1), ("turn_right", -1)):
    L = TURN_L
    pose = {
        "body": {"position": lambda t: [0, 0.08 * sn(L / 2, t), 0], "rotation": lambda t, s=sign: [0, -1.5 * s, 1.2 * sn(L, t)]},
        "head": {"rotation": lambda t, s=sign: [0, -8 * s, 0]},
        "abdomen": {"rotation": lambda t, s=sign: [0, 5 * s + 2 * sn(L, t), 0]},
        "antenna_left": {"rotation": lambda t, s=sign: [-6, -10 * s + 4 * sn(L, t), 0]},
        "antenna_right": {"rotation": lambda t, s=sign: [-6, -10 * s + 4 * sn(L, t, 1.5), 0]},
    }
    clips[name] = clip(L, pose, legs_gait(rig, L, LEGS, phases, TURN_DUTY, 24, pose=pose, turn=TURN_DEG * sign, lift=1.3,
                                          ground=GROUND), steps=24)

# Climb: up a chorus stem, body upright against it (the root turned nose-up about its feet), the tetrapod gripping and
# reaching up the stem, the abdomen swaying out behind.
CLIMB_L, CLIMB_DUTY, CLIMB_STRIDE = 0.36, 0.55, 3.2
L = CLIMB_L
pose = {
    "body": {"rotation": lambda t: [0, 0, -2 * sn(L, t)], "position": lambda t: [0, 0.1 * sn(L / 2, t), 0]},
    "abdomen": {"rotation": lambda t: [2 * sn(L / 2, t), -7 * sn(L, t, -1), 0]},
    "head": {"rotation": lambda t: [-6 + 2 * sn(L / 2, t, 1), 3 * sn(L, t, 2), 0]},
    "antenna_left": {"rotation": lambda t: [-12 + 8 * sn(L, t), -10, 0]},
    "antenna_right": {"rotation": lambda t: [-12 + 8 * sn(L, t, 2), 10, 0]},
}
legs = legs_gait(rig, L, LEGS, phases, CLIMB_DUTY, 20, pose=pose, stride=CLIMB_STRIDE, lift=1.3, ground=GROUND)
clips["climb"] = clip(L, pose, legs, extra={"root": {"rotation": lambda t, b: [-82, 0, 0], "position": lambda t, b: [0, 3.0, -3.8]}}, steps=20)

# ------------------------------------------------------------------ work
# Chew: braced on all eight feet, head down in the plant, mandibles working fast, the body rocking into each bite.
L = 0.8
pose = {
    "body": {"position": lambda t: [0, -0.4, -0.25 * (0.5 + 0.5 * sn(L / 2, t))], "rotation": lambda t: [10 + 2.5 * sn(L / 2, t), 0, 0.8 * sn(L, t)]},
    "head": {"rotation": lambda t: [26 + 7 * sn(L / 2, t, -0.5), 3 * sn(L, t), 0]},
    "abdomen": {"rotation": lambda t: [-6 + 2 * sn(L / 2, t, -1.2), 0, 0], "scale": lambda t: [1 + 0.03 * sn(L / 2, t, -1), 1 + 0.06 * sn(L / 2, t, -1), 1 + 0.03 * sn(L / 2, t, -1)]},
    "mandible_left": {"rotation": lambda t: [0, 12 + 26 * sn(L / 4, t), 0]},
    "mandible_right": {"rotation": lambda t: [0, -12 - 26 * sn(L / 4, t, 0.6), 0]},
    "antenna_left": {"rotation": lambda t: [22 + 6 * sn(L / 2, t), 8, 0]},
    "antenna_right": {"rotation": lambda t: [22 + 6 * sn(L / 2, t, 1.6), -8, 0]},
}
clips["chew"] = clip(L, pose, stand(L, pose, 24), steps=24)

# Weave: the abdomen curled under, front legs drawing threads in turn (free of the ground), the back six braced.
L = 2.4
pose = {
    "body": {"rotation": lambda t: [14 + 2 * sn(L / 2, t), 3 * sn(L, t), 0], "position": lambda t: [0, -0.2, 0]},
    "abdomen": {"rotation": lambda t: [-30 + 5 * sn(L, t), 8 * sn(L, t, 0.5), 0]},
    "abdomen_swell": {"scale": lambda t: [1 + 0.05 * sn(L / 2, t)] * 3},
    "head": {"rotation": lambda t: [20 + 4 * sn(L / 2, t), -8 * sn(L, t), 0]},
    "antenna_left": {"rotation": lambda t: [-20 + 5 * sn(L / 2, t), 0, 0]},
    "antenna_right": {"rotation": lambda t: [-20 + 5 * sn(L / 2, t, 1.5), 0, 0]},
}
legs = stand(L, pose, 48)
for s, side in ((1, "left"), (-1, "right")):
    ph = 0.0 if s > 0 else math.pi
    legs[f"leg_{side}_1_1"] = {"rotation": (lambda s, ph: lambda t, b: [b[0], b[1] - s * (8 + 26 * math.sin(TAU * t / L + ph)), b[2] - s * (24 + 14 * math.sin(TAU * t / L + ph + 0.8))])(s, ph)}
    legs[f"leg_{side}_1_2"] = {"rotation": (lambda s, ph: lambda t, b: [b[0], b[1], b[2] + s * (22 * math.sin(TAU * t / L + ph + 1.6))])(s, ph)}
clips["weave"] = clip(L, pose, legs, steps=48)

# ------------------------------------------------------------------ actions (one-shots over the base)
# Groom: it rears a little, draws each antenna down through a front foot in turn, twice, and shakes them out.
L = 2.0
e = env(L, 0.12, 0.2)
def draw(t, t0):
    return bump(t0, 0.28)(t)
mods = {
    "body": {"rotation": add(lambda t: [-7 * e(t), 0, 0]), "position": add(lambda t: [0, 0.4 * e(t), 0])},
    "head": {"rotation": add(lambda t: [14 * e(t), -8 * (draw(t, 0.5) + draw(t, 1.1)) + 8 * (draw(t, 0.8) + draw(t, 1.4)), 0])},
}
for s, side, t1, t2 in ((1, "left", 0.5, 1.1), (-1, "right", 0.8, 1.4)):
    g = lambda t, t1=t1, t2=t2: max(draw(t, t1), draw(t, t2))
    mods[f"leg_{side}_1_1"] = {"rotation": add(lambda t, g=g, s=s: [0, s * (40 * g(t) + 10 * e(t)), -s * (-40 * g(t) - 12 * e(t))])}
    mods[f"leg_{side}_1_2"] = {"rotation": add(lambda t, g=g, s=s: [0, 0, s * 40 * g(t)])}
    mods[f"antenna_{side}"] = {"rotation": add(lambda t, g=g, s=s: [45 * g(t) + 8 * e(t) + 10 * bump(1.75, 0.12)(t) * sn(0.12, t), 6 * s * g(t), 0])}
clips["groom"] = fresh(L, mods, loop=False, steps=60)

# Hop (it phases, chorus-fashion, so this is the arrival): it pops out compressed, overshoots tall, settles with a
# wobble, legs flung out and then planted, antennae shivering.
L = 0.6
def sq(t):
    """Squash/stretch: y over 1 when stretched (volume kept roughly: x, z go the other way)."""
    k = 0.55 if t <= 0 else 1 + (-0.45 * math.exp(-t / 0.05)) + 0.28 * math.exp(-t / 0.13) * math.sin(TAU * t / 0.22)
    return k
mods = {"root": {"scale": lambda t, b: [1 / math.sqrt(sq(t)), sq(t), 1 / math.sqrt(sq(t))]}}
for side, s in SIDES:
    for i in (1, 2, 3, 4):
        mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, s * 34 * math.exp(-max(0, t - 0.04 * i) / 0.09) * (1 if t > 0.0 else 0)])}
        mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, -s * 20 * math.exp(-max(0, t - 0.04 * i) / 0.1)])}
for side, s in SIDES:
    mods[f"antenna_{side}"] = {"rotation": add(lambda t, s=s: [-20 * math.exp(-t / 0.15) + 10 * math.exp(-t / 0.2) * math.sin(TAU * t / 0.09), 0, 0])}
clips["hop"] = fresh(L, mods, loop=False, steps=36)

# Hurt: a flinch back and over, legs snatched in, antennae flattened, then a shake and the legs back down.
L = 0.5
f = lambda t: math.exp(-((t - 0.06) / 0.09) ** 2) if t > 0 else 0
shake = lambda t: math.sin(TAU * t / 0.11) * math.exp(-(t - 0.18) / 0.1) if t > 0.18 else 0
mods = {
    "body": {"rotation": add(lambda t: [-14 * f(t), 0, 12 * f(t) + 4 * shake(t)]), "position": add(lambda t: [0, 0.8 * f(t), 0.8 * f(t)])},
    "abdomen": {"scale": lambda t, b: [1 + 0.12 * f(t), 1 - 0.14 * f(t), 1 + 0.12 * f(t)], "rotation": add(lambda t: [10 * f(t), 6 * shake(t), 0])},
    "head": {"rotation": add(lambda t: [10 * f(t), 0, -6 * shake(t)])},
    "antenna_left": {"rotation": add(lambda t: [-35 * f(t), -10 * f(t), 0])},
    "antenna_right": {"rotation": add(lambda t: [-35 * f(t), 10 * f(t), 0])},
}
for side, s in SIDES:
    for i in (1, 2, 3, 4):
        mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, s * 26 * f(t - 0.01 * i)])}
        mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, s * 30 * f(t - 0.01 * i)])}
clips["hurt"] = fresh(L, mods, loop=False, steps=30)

# Death: it rears, topples onto its back, legs paddling the air then curling in from front to back, a last twitch.
L = 1.2
flip = lambda t: 0 if t < 0.12 else 1 if t > 0.55 else (lambda u: u * u * (3 - 2 * u))((t - 0.12) / 0.43)
rear = bump(0.12, 0.14)
mods = {
    "root": {"rotation": add(lambda t: [-10 * rear(t), 0, 180 * flip(t) + 8 * bump(0.62, 0.08)(t)]),
             "position": add(lambda t: [0, 6.2 * flip(t) + 2.2 * math.sin(math.pi * flip(t)) - 0.4 * bump(0.6, 0.06)(t), 0])},
    "abdomen": {"rotation": add(lambda t: [-12 * flip(t) + 6 * bump(1.0, 0.06)(t), 0, 0])},
    "head": {"rotation": add(lambda t: [20 * flip(t), 0, 0])},
    "antenna_left": {"rotation": add(lambda t: [30 * flip(t) - 20 * rear(t), 10 * flip(t), 0])},
    "antenna_right": {"rotation": add(lambda t: [26 * flip(t) - 20 * rear(t), -14 * flip(t), 0])},
    "mandible_left": {"rotation": add(lambda t: [0, 20 * flip(t), 0])},
    "mandible_right": {"rotation": add(lambda t: [0, -20 * flip(t), 0])},
}
for side, s in SIDES:
    for i in (1, 2, 3, 4):
        curl = lambda t, i=i: 0 if t < 0.6 + 0.06 * i else min(1, (t - 0.6 - 0.06 * i) / 0.2) ** 0.7
        paddle = lambda t, i=i, s=s: 14 * math.sin(TAU * t / 0.18 + i * 1.3 + (0 if s > 0 else 1.6)) * (flip(t) - curl(t))
        mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, curl=curl, paddle=paddle: [0, paddle(t) * s, s * (-30 * flip(t) - 25 * curl(t))])}
        mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, curl=curl, i=i: [0, 0, s * (40 * curl(t) + 10 * bump(1.05, 0.05)(t) * (i % 2))])}
clips["death"] = fresh(L, mods, loop="hold", steps=48)

write(M, clips)

# ------------------------------------------------------------------ checks: planted feet
feet = [leg[-1][0] for leg in LEGS]
for name, length, duty, stride in (("walk", WALK_L, WALK_DUTY, WALK_STRIDE), ("scurry", RUN_L, RUN_DUTY, RUN_STRIDE)):
    v = stride / (duty * length)
    print("%s: %.2f blocks/s at speed 1" % (name, speed_bps(length, duty, stride)))
    worst = rig.__class__(M).foot_report(name, feet, v)
    print("  worst slip %.2f px over a stance of %.1f px" % (worst, stride))
print("idle:")
Rig(M).foot_report("idle", feet, 0.0)
print("turn: %.0f deg/s at speed 1" % (TURN_DEG / (TURN_DUTY * TURN_L)))
print("climb: %.2f blocks/s at speed 1" % speed_bps(CLIMB_L, CLIMB_DUTY, CLIMB_STRIDE))
