#!/usr/bin/env python3
"""Shardmole, animation pass (2026-12-18): a heavy little digger that waddles on spade hands and vanishes into the
ground, leaving its crystals standing like a cluster.

Run after shardmole.py (which rewrites the model): python3 scripts/models/shardmole_anims.py
Every clip is written here; Shardmole.java wires them (see the list at the end of this docstring).

Limbs: each limb (upper arm + spade hand, thigh + foot) is posed over the real model (animcheck.Rig) at every
sample with the palm and the sole flat on the ground (limb_pose), so the feet stay planted in the world: the walk is a four-beat
waddle (left hind, left fore, right hind, right fore; three quarters of the cycle down), the run a trot. Idles keep
the feet planted while it breathes, sniffs, scratches, shakes its crystals or nibbles at the ground.
Digging in: the spade hands throw dirt back and out in turn while the body noses down and sinks until only the
crystals stand above the ground; the crystals rise against the sinking body so they end upright on the surface.
Directions in the JSON: +X pitches a bone nose-down (a hanging limb swings back), -Y turns it to the creature's left.

Clips: idle, idle_sniff, idle_scratch, idle_shake, idle_eat (idles), walk, run, dig_in > burrowed, dig_out (state),
hurt (action), death; moods: doze_in > doze, wake, perk, look_up, greet, play (its burrow is its cower).
"""
import math

import numpy as np

from animlib import TAU, bump, env, fresh, sn, write
from animcheck import Rig, _r
from clipends import pin, report
from gaitlib import Table, jiggle, jiggle_once, smooth, step_shape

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


MISS = {}      # kind of clip -> the furthest any shoulder or hip slides, px (checked at the end)
REST_ROT = [rig.matrices({}, 0)[chain[-1][0]][:3, :3] for chain, _ in LIMBS]  # hands and feet lying flat
SWING = 55     # degrees a limb may lean before its shoulder has to slide instead


def euler(m):
    """The JSON rotation of a matrix Rz Ry Rx, less nothing (a bone's own geo rotation still to be taken off)."""
    y = -math.degrees(math.asin(max(-1.0, min(1.0, -m[2, 0]))))
    return [-math.degrees(math.atan2(m[2, 1], m[2, 2])), y, math.degrees(math.atan2(m[1, 0], m[0, 0]))]


def limb_pose(k, parent, target, turn=None, pitch=0.0):
    """One short limb with its hand (or foot) lying flat on `target`: the upper bone leans toward it, slides a little
    in the fur for the length it lacks, and the hand keeps level (turned by the matrix `turn`, pitched toes-down by
    `pitch`). Returns (upper rotation, upper position, hand rotation)."""
    chain, pt = LIMBS[k]
    up, hand = chain[0][0], chain[1][0]
    pu, ph = (np.array([-1, 1, 1]) * rig.bones[b]["pivot"] for b in (up, hand))
    R = parent[:3, :3] / np.linalg.norm(parent[:3, :3], axis=0)
    want = (np.eye(3) if turn is None else turn) @ _r("x", -pitch)[:3, :3] @ REST_ROT[k]
    inv = np.linalg.inv(parent)
    wrist = (inv @ np.array([*(target - want @ (np.array(pt) - ph)), 1.0]))[:3] - pu
    rest = ph - pu
    wrist[1] = min(wrist[1], 0.9 * rest[1])  # a raised foot slides the limb up into the fur, it doesn't fling the knee out
    n = wrist / np.linalg.norm(wrist) * np.linalg.norm(rest)
    # lean about x until the wrist's z is right, then about z
    amp, ph0 = math.hypot(rest[1], rest[2]), math.atan2(rest[2], rest[1])
    th = math.asin(max(-1.0, min(1.0, n[2] / amp)))
    a = min(((x + math.pi) % TAU - math.pi for x in (th - ph0, math.pi - th - ph0)), key=abs)
    y1 = rest[1] * math.cos(a) - rest[2] * math.sin(a)
    b = (math.atan2(n[1], n[0]) - math.atan2(y1, rest[0]) + math.pi) % TAU - math.pi
    ur = [SWING * math.tanh(-math.degrees(a) / SWING), 0.0, SWING * math.tanh(math.degrees(b) / SWING)]
    arm = rig.local(up, ur)
    hr = euler(np.linalg.inv(R @ arm[:3, :3]) @ want)
    hr = [(v - g + 180) % 360 - 180 for v, g in zip(hr, rig.bones[hand].get("rotation", (0, 0, 0)))]
    at = (parent @ arm @ rig.local(hand, hr) @ np.array([*pt, 1.0]))[:3]
    d = inv[:3, :3] @ (target - at)
    return ur, [-d[0], d[1], d[2]], hr


def limbs(L, steps, pose, target, free=None, name=None, cyclic=True, turn=None):
    """All four limbs over the whole clip: target(k, t) -> the foot's point in the root frame; free(k, t) ->
    (weight, [upper x, upper z, hand x]) blends a limb toward a free pose; turn(t) -> a matrix turning the hands (a
    spin). Off the ground a hand hangs toes-down. Returns animlib mods (absolute) for every limb bone. A cyclic clip
    ends on its first pose."""
    vals = {(b, ch): [] for chain, _ in LIMBS for b, _ in chain for ch in ("rotation", "position")}
    for i in range(steps + 1):
        t = 0.0 if cyclic and i == steps else L * i / steps
        mats = rig.matrices({}, t, overrides(pose, t))
        for k, (chain, _) in enumerate(LIMBS):
            tg = np.array(target(k, t), float)
            ur, up, hr = limb_pose(k, mats[rig.bones[chain[0][0]]["parent"]], tg, turn and turn(t), min(28.0, 11 * max(0.0, tg[1])))
            if free:
                w, fp = free(k, t)
                mixv = lambda a, b: [x + (y - x) * w for x, y in zip(a, b)]
                ur, up, hr = mixv(ur, [fp[0], 0, fp[1]]), mixv(up, [0, 0, 0]), mixv(hr, [fp[2], 0, 0])
                up[1] += 1.6 * math.sin(math.pi * w) + 0.8 * w
            MISS[name] = max(MISS.get(name, 0.0), float(np.linalg.norm(up)))
            vals[chain[0][0], "rotation"].append(ur)
            vals[chain[0][0], "position"].append(up)
            vals[chain[1][0], "rotation"].append(hr)
    out = {}
    for (b, ch), v in vals.items():
        if v:
            out.setdefault(b, {})[ch] = (lambda tab: lambda t, base: tab(t))(Table(L, v))
    return out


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
        "ear_l": {"rotation": lambda t: [0, 0, 5 * sn(2.0, t, 0.5) - 22 * bump(1.3, 0.09)(t % 4) - 14 * bump(1.5, 0.09)(t % 4)]},
        "ear_r": {"rotation": lambda t: [0, 0, -5 * sn(2.0, t, 0.5) + 22 * bump(2.9, 0.09)(t % 4)]},
    }
    for e, lag in (("eye_l", 0.0), ("eye_r", 0.02)):
        pose[e] = {"scale": (lambda lag: lambda t: [1, 1 - 0.9 * min(1.0, bump(0.7 + lag, 0.09)(t % 4) + bump(2.45 + lag, 0.09)(t % 4) + bump(2.67 + lag, 0.09)(t % 4)), 1])(lag)}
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
    "body": {"rotation": lambda t: [-4 * lean(t), 0, -7 * lean(t) + 1.2 * strokes(t)], "position": lambda t: [0.4 * lean(t), 0.5 * lean(t), 0]},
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
    "head": {"rotation": lambda t: [17 * down(t) + 3 * chew(t), 0, 0]},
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
    ov = {"root": R((0, 0, 90 * fall + 5 * bump(0.64, 0.06)(u)), (0, 4.8 * fall + 1.4 * math.sin(math.pi * fall) + 0.9 * win(u, 0.0, 0.32), 0))}
    ov["body"] = R((-10 * win(u, 0.0, 0.3), 0, 0))
    ov["head"] = R((-15 * win(u, 0.0, 0.35) + 12 * seg(u, 0.6, 1.0), 0, 0))
    ov["jaw"] = R((18 * seg(u, 0.5, 0.9), 0, 0))
    ov["snout"] = R((-6 * seg(u, 0.6, 1.0), 0, 0))
    slow = max(0.0, 1 - u) ** 1.5
    for s, sx in SIDES:
        pad = 28 * math.sin(TAU * t * 2.5 + (0 if s == 'l' else 1.4)) * slow * fall
        under = seg(u, 0.2, 0.42) if s == "l" else 0.0  # the arm it lies on folds under its chest
        ov[f"arm_{s}"] = R((pad - 30 * seg(u, 0.7, 1.0), 0, 0), (-3.2 * under, 0.6 * under, 0))
        ov[f"claw_{s}"] = R((45 * seg(u, 0.7, 1.0), 0, 0))
        ov[f"hind_{s}"] = R((-pad * 0.7 + 20 * seg(u, 0.7, 1.0), 0, 0), (-0.9 * under, 0, 0))
        ov[f"foot_{s}"] = R((-25 * seg(u, 0.7, 1.0), 0, 0))
    ov["tail"] = R((0, -25 * seg(u, 0.5, 1.0), 0))
    for e, d in (("eye_l", 0.0), ("eye_r", 0.06)):
        ov[e] = R(sc=(1, 1 - 0.9 * seg(u, 0.72 + d, 0.9 + d), 1))
    return ov


clips["death"] = table_clip(L, 44, death, loop="hold")

# ------------------------------------------------------------------ moods (dozing, startled, sky-watching, meeting, playing)
# Each is a set of changes on top of the main idle's first pose, held still; the ends are pinned to the clips they join.
IDLE0 = {b: {ch: (lambda v: lambda t: v)(list(fn(0.0))) for ch, fn in chans.items()} for b, chans in base_pose(4.0).items()}
CRY = lambda fn: {c: {"rotation": (lambda i: lambda t: fn(t, i))(i)} for i, c in enumerate(CRYSTALS)}


def on_idle(extra):
    pose = {b: dict(ch) for b, ch in IDLE0.items()}
    for b, ch in extra.items():
        for c, fn in ch.items():
            old = pose.setdefault(b, {}).get(c)
            pose[b][c] = fn if old is None else (lambda old, fn, m: lambda t: [x * y if m else x + y for x, y in zip(old(t), fn(t))])(old, fn, c == "scale")
    return pose


def mood(L, steps, pose, off=None, start="idle", end="idle", ride=False, ease=0.2):
    """A one-shot from one clip's first pose to another's. ride: the feet go with the root (a hop, a spin)."""
    def target(k, t):
        p = REST[k]
        if ride:
            r = pose["root"]
            m = rig.local("root", r["rotation"](t) if "rotation" in r else (0, 0, 0), np.array(r["position"](t)) + [0, CROUCH, 0])
            p = (m @ np.array([*p, 1.0]))[:3]
            p[1] = max(p[1], GROUND)
        return p + np.array(off(k, t) if off else (0, 0, 0))
    turn = (lambda t: rig.local("root", pose["root"]["rotation"](t))[:3, :3]) if ride else None
    clip = fresh(L, merge(absolute(pose), limbs(L, steps, pose, target, None, "moods", cyclic=False, turn=turn)), loop="hold" if end == "doze" else False, steps=steps)
    return pin(clip, clips[start], clips[end], ease)


def shut(w, tw=None):
    """Both eyes closed by w(t) 0..1, the right a moment later."""
    return {"eye_l": {"scale": lambda t: [1, 1 - 0.9 * w(t), 1]}, "eye_r": {"scale": lambda t: [1, 1 - 0.9 * w(t - 0.03), 1]}}


# Doze (6 s): flat on its belly, weight on its left side, chin laid on its left hand, tail curled round, eyes shut.
# Two slow breaths lift the whole back (the life layer swells it too), the crystals rock with them; its hand paddles
# and an ear and the snout twitch at something in a dream.
DOZE_OFF = [(-0.5, 0, 0.6), (0.8, 0, 0.9), (-0.8, 0, -1.6), (0.9, 0, -0.9)]
D = 6.0
dream = lambda t: math.sin(TAU * t / 0.25) * env(D, 0.3, 0.4, start=3.4, end=4.6)(t)


def doze_pose(w=lambda t: 1.0, live=lambda t: t):
    """The doze's pose at weight w(t), its motion read at live(t)."""
    br = lambda t, lag=0.0: math.sin(TAU * (live(t) - lag) / 3.0) if live(t) is not None else 0.0
    dr = lambda t: dream(live(t)) if live(t) is not None else 0.0
    e = {
        "root": {"position": lambda t: [0, CROUCH * w(t), 0]},
        "body": {"position": lambda t: [-0.4 * w(t) - IDLE0["body"]["position"](0)[0] * w(t), (-0.42 + 0.32 * (1 + br(t))) * w(t), 0.3 * w(t)],
                 "rotation": lambda t: [(1.0 + 1.2 * br(t)) * w(t), 5 * w(t), (6 + 1.5 * br(t, 0.2)) * w(t)]},
        "head": {"rotation": lambda t: [(7 - 2.2 * br(t, 0.25)) * w(t), -24 * w(t), (12 + 1.5 * br(t, 0.4)) * w(t)],
                 "position": lambda t: [0, 0.35 * w(t), 0.2 * w(t)]},
        "snout": {"rotation": lambda t: [(4 + 2 * br(t, 0.5)) * w(t) - 7 * abs(dr(t)), 0, 0]},
        "tail": {"rotation": lambda t: [4 * w(t), (-42 + 4 * br(t, 0.5)) * w(t), 0]},
        "tail_tip": {"rotation": lambda t: [0, (-46 + 7 * br(t, 0.8)) * w(t) + 10 * dr(t), 0]},
        "ear_l": {"rotation": lambda t: [0, 0, 14 * w(t) - 16 * dr(t)]},
        "ear_r": {"rotation": lambda t: [0, 0, -14 * w(t)]},
        "whisker_l": {"rotation": lambda t: [0, 10 * w(t) + 9 * dr(t), 0]},
        "whisker_r": {"rotation": lambda t: [0, -10 * w(t) + 9 * dr(t), 0]},
        **shut(w),
        **CRY(lambda t, i: [2.6 * br(t, 0.3 + 0.07 * i) * w(t), 0, (2 * br(t, 0.4 + 0.07 * i)) * w(t)]),
    }
    return e


paddle = lambda k, t: (0, 0.5 * max(0.0, dream(t)), -0.8 * dream(t)) if k == 1 else (0, 0, 0)
pose = on_idle(doze_pose())
clips["doze"] = fresh(D, merge(absolute(pose), limbs(D, 96, pose, lambda k, t: REST[k] + np.array(DOZE_OFF[k]) + paddle(k, t), name="moods")), steps=96)


def tread(spans):
    """Feet stepping from their rest points to the doze's: spans[k] = (from, to) seconds."""
    def off(k, t):
        a, b = spans[k]
        g = seg(t, a, b)
        return np.array(DOZE_OFF[k]) * g + [0, 1.3 * win(t, a, b), 0]
    return off


# Doze in (1.8 s): it noses the ground, throws its head up in a long yawn, treads itself a bed hand by hand, and
# flops down with a bounce, eyes last.
L = 1.8
down = lambda t: seg(t, 1.0, 1.42) + 0.10 * bump(1.5, 0.09)(t) - 0.12 * bump(1.62, 0.09)(t)
yawn = lambda t: seg(t, 0.3, 0.55) * (1 - seg(t, 0.85, 1.05))
tr = lambda t: math.sin(TAU * (t - 0.75) / 0.36) * env(L, 0.2, 0.3, start=0.75, end=1.35)(t)
pose = on_idle(doze_pose(down, live=lambda t: 0.0))
extra = {
    "body": {"rotation": lambda t: [5 * bump(0.18, 0.17)(t) - 9 * yawn(t), 5 * tr(t), 5 * tr(t)]},
    "head": {"rotation": lambda t: [5 * bump(0.18, 0.17)(t) - 27 * yawn(t), 0, 6 * yawn(t)]},
    "snout": {"rotation": lambda t: [-14 * yawn(t), 0, 0]},
    "jaw": {"rotation": lambda t: [30 * yawn(t), 0, 0]},
    **shut(lambda t: 0.85 * yawn(t) * (1 - down(t))),
    "ear_l": {"rotation": lambda t: [0, 0, 20 * yawn(t)]}, "ear_r": {"rotation": lambda t: [0, 0, -20 * yawn(t)]},
    "tail": {"rotation": lambda t: [-14 * yawn(t), 16 * tr(t - 0.08), 0]},
    **CRY(lambda t, i: [-6 * bump(1.5 + 0.02 * i, 0.12)(t), 0, 6 * tr(t - 0.04 - 0.01 * i)]),
}


def stack(pose, extra):
    for b, ch in extra.items():
        for c, fn in ch.items():
            old = pose.setdefault(b, {}).get(c)
            pose[b][c] = fn if old is None else (lambda old, fn, m: lambda t: [x * y if m else x + y for x, y in zip(old(t), fn(t))])(old, fn, c == "scale")
    return pose


clips["doze_in"] = mood(L, 72, stack(pose, extra), off=tread([(0.7, 0.92), (0.88, 1.1), (1.0, 1.25), (1.12, 1.36)]), end="doze")

# Wake (1.5 s): a start (the head jerks up, eyes wide), a long stretch with its hands out in front and its rump in the
# air, then a shake that ends in its tail.
L = 1.5
asleep = lambda t: 1 - seg(t, 0.02, 0.3)
start = lambda t: seg(t, 0.03, 0.1) * (1 - seg(t, 0.28, 0.45))
st = lambda t: seg(t, 0.36, 0.6) * (1 - seg(t, 0.82, 0.98))
sh = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.14) * env(L, 0.25, 0.45, start=0.92 + lag, end=1.42 + lag * 0.5)(t)
pose = stack(on_idle(doze_pose(asleep, live=lambda t: 0.0)), {
    "body": {"rotation": lambda t: [-9 * start(t) + 13 * st(t), 4 * sh(t, 0.03), 6 * sh(t, 0.03)], "position": lambda t: [0, 0.9 * start(t) + 0.5 * st(t), 0.9 * st(t)]},
    "head": {"rotation": lambda t: [-20 * start(t) - 22 * st(t), -9 * sh(t), -8 * sh(t)]},
    "jaw": {"rotation": lambda t: [24 * st(t), 0, 0]},
    "snout": {"rotation": lambda t: [-9 * st(t), 0, 0]},
    **shut(lambda t: 0.8 * st(t)),
    "ear_l": {"rotation": lambda t: [0, 0, -18 * start(t) + 14 * st(t) + 20 * sh(t, 0.04)]},
    "ear_r": {"rotation": lambda t: [0, 0, 18 * start(t) - 14 * st(t) + 20 * sh(t, 0.04)]},
    "whisker_l": {"rotation": lambda t: [0, -16 * start(t) - 12 * sh(t, 0.03), 0]},
    "whisker_r": {"rotation": lambda t: [0, 16 * start(t) - 12 * sh(t, 0.03), 0]},
    "tail": {"rotation": lambda t: [-24 * st(t), 24 * sh(t, 0.07), 0]},
    "tail_tip": {"rotation": lambda t: [-14 * st(t - 0.05), 32 * sh(t, 0.1), 0]},
    **CRY(lambda t, i: [-6 * start(t - 0.03) + 4 * st(t - 0.05), 0, (9 + i) * sh(t, 0.04 + 0.01 * i)]),
})
back = tread([(0.3, 0.44), (0.36, 0.5), (0.84, 0.96), (0.9, 1.02)])
reach = lambda t: 1.0 * seg(t, 0.36, 0.56) * (1 - seg(t, 0.86, 1.0))


def wake_off(k, t):
    a, b = ((0.3, 0.44), (0.36, 0.5), (0.84, 0.96), (0.9, 1.02))[k]
    p = np.array(DOZE_OFF[k]) * (1 - seg(t, a, b)) + [0, 0.8 * win(t, a, b), 0]
    return p + [0, 0.5 * win(t, 0.86, 1.0), -reach(t)] if k < 2 else p


clips["wake"] = mood(L, 80, pose, off=wake_off, start="doze")

# Perk (0.6 s): something moved: head, ears and whiskers snap up, it freezes dead, then eases down.
L = 0.6
snap = lambda t, lag=0.0: seg(t, lag, 0.08 + lag) * (1 - seg(t, 0.4, 0.6)) + 0.2 * bump(0.1 + lag, 0.05)(t)
pose = on_idle({
    "body": {"rotation": lambda t: [-7 * snap(t, 0.01), 0, 0], "position": lambda t: [0, 0.6 * snap(t, 0.01), 0]},
    "head": {"rotation": lambda t: [-17 * snap(t), -9 * snap(t), 6 * snap(t)]},
    "snout": {"rotation": lambda t: [-8 * snap(t, 0.02) - 3 * math.sin(TAU * t / 0.1) * env(L, 0.2, 0.3, start=0.16, end=0.44)(t), 0, 0]},
    "ear_l": {"rotation": lambda t: [0, 0, -26 * snap(t)]}, "ear_r": {"rotation": lambda t: [0, 0, 26 * snap(t, 0.02)]},
    "eye_l": {"scale": lambda t: [1, 1 + 0.18 * snap(t), 1]}, "eye_r": {"scale": lambda t: [1, 1 + 0.18 * snap(t), 1]},
    "whisker_l": {"rotation": lambda t: [0, -24 * snap(t, 0.02), 0]}, "whisker_r": {"rotation": lambda t: [0, 24 * snap(t, 0.02), 0]},
    "tail": {"rotation": lambda t: [-22 * snap(t, 0.05), 0, 0]}, "tail_tip": {"rotation": lambda t: [-16 * snap(t, 0.09), 0, 0]},
    **CRY(lambda t, i: [6 * snap(t, 0.04) * math.cos(TAU * t / 0.16), 0, 0]),
})
clips["perk"] = mood(L, 36, pose, ease=0.05)

# Look up (2.5 s): it sinks on its haunches, tips its star nose at the sky and follows something across, from its left to its
# right, sniffing after it; a blink, and it settles.
L = 2.5
up = lambda t: seg(t, 0.1, 0.5) * (1 - seg(t, 1.95, 2.35))
track = lambda t: seg(t, 0.2, 0.55) - 2 * seg(t, 0.75, 1.75) + seg(t, 1.95, 2.4)  # 1 its left .. -1 its right
sniff = lambda t: max(0.0, math.sin(TAU * t / 0.2)) * env(L, 0.2, 0.3, start=0.8, end=1.7)(t)
pose = on_idle({
    "body": {"rotation": lambda t: [-9 * up(t) + 3 * bump(0.1, 0.1)(t), -7 * track(t - 0.08), 4 * track(t - 0.08)], "position": lambda t: [0.3 * track(t - 0.08), 0.45 * up(t), 0.5 * up(t)]},
    "head": {"rotation": lambda t: [-31 * up(t) + 6 * bump(0.1, 0.1)(t) - 2 * sniff(t), -27 * track(t), 8 * track(t)]},
    "snout": {"rotation": lambda t: [-9 * up(t) - 6 * sniff(t), 0, 0]},
    "jaw": {"rotation": lambda t: [7 * up(t - 0.1), 0, 0]},
    "ear_l": {"rotation": lambda t: [0, 0, 16 * up(t) - 8 * track(t)]}, "ear_r": {"rotation": lambda t: [0, 0, -16 * up(t) - 8 * track(t)]},
    **shut(lambda t: bump(1.92, 0.1)(t)),
    "whisker_l": {"rotation": lambda t: [0, -10 * sniff(t), 0]}, "whisker_r": {"rotation": lambda t: [0, 10 * sniff(t), 0]},
    "tail": {"rotation": lambda t: [9 * up(t), 24 * track(t - 0.15), 0]}, "tail_tip": {"rotation": lambda t: [0, 26 * track(t - 0.28), 0]},
    **CRY(lambda t, i: [-3 * up(t - 0.1), 0, -4 * track(t - 0.1 - 0.02 * i)]),
})
clips["look_up"] = mood(L, 75, pose)

# Greet (1.2 s): it rears off the ground on its haunches with one spade raised, drops and pats the ground twice with
# it, nose stretched toward the other, its crystals ringing at each pat.
L = 1.2
rear = lambda t: seg(t, 0.1, 0.32) * (1 - seg(t, 0.42, 0.55))
nod = lambda t: seg(t, 0.45, 0.58) * (1 - seg(t, 0.92, 1.15))
pat = lambda t: bump(0.55, 0.08)(t) + bump(0.79, 0.08)(t)
ring = jiggle_once(lambda t: seg(t, 0.52, 0.56) - seg(t, 0.76, 0.8), L, 7.0, 0.12)
pose = on_idle({
    "body": {"rotation": lambda t: [4 * bump(0.08, 0.08)(t) - 19 * rear(t) + 4 * nod(t), 0, -3 * rear(t)],
             "position": lambda t: [0, 1.3 * rear(t) - 0.2 * pat(t), 0.9 * rear(t) - 0.7 * nod(t)]},
    "head": {"rotation": lambda t: [-6 * rear(t) - 10 * nod(t) + 9 * pat(t), 0, -5 * rear(t)]},
    "snout": {"rotation": lambda t: [-9 * nod(t) + 8 * pat(t), 0, 0], "scale": lambda t: [1 + 0.12 * nod(t), 1 + 0.12 * nod(t), 1 + 0.08 * nod(t)]},
    "ear_l": {"rotation": lambda t: [0, 0, -20 * rear(t - 0.03) - 8 * nod(t)]}, "ear_r": {"rotation": lambda t: [0, 0, 20 * rear(t - 0.03) + 8 * nod(t)]},
    "whisker_l": {"rotation": lambda t: [0, -20 * nod(t), 0]}, "whisker_r": {"rotation": lambda t: [0, 20 * nod(t), 0]},
    "tail": {"rotation": lambda t: [-12 * rear(t), 22 * math.sin(TAU * t / 0.3) * env(L, 0.2, 0.3)(t), 0]},
    "tail_tip": {"rotation": lambda t: [0, 28 * math.sin(TAU * (t - 0.06) / 0.3) * env(L, 0.2, 0.3)(t), 0]},
    **CRY(lambda t, i: [10 * ring(t - 0.01 * i), 0, 8 * ring(t - 0.02 * i) * (1 if i % 2 else -1)]),
})


def greet_off(k, t):
    if k > 1:
        return (0, 0, 0)
    lift = seg(t, 0.1, 0.28) * (1 - seg(t, 0.44, 0.55))
    if k == 0:
        return (0, 1.4 * lift, -0.2 * lift)
    return (0, 3.2 * lift + 1.7 * win(t, 0.57, 0.78) + 0.9 * win(t, 0.82, 1.02), -0.9 * seg(t, 0.12, 0.3) * (1 - seg(t, 0.82, 1.02)))


clips["greet"] = mood(L, 60, pose, off=greet_off)

# Play (2 s): a bow with its rump in the air, wagging; it gathers, springs up spinning right round, lands on all fours
# with a bounce, and shakes till its crystals ring.
L = 2.0
bow = lambda t: seg(t, 0.05, 0.25) * (1 - seg(t, 0.5, 0.66))
wag = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.2) * env(L, 0.2, 0.3, start=0.18 + lag, end=0.6 + lag)(t)
gather = bump(0.66, 0.1)
hop = lambda t: 5.5 * math.sin(math.pi * min(1.0, max(0.0, (t - 0.74) / 0.42))) ** 0.8
air = lambda t: win(t, 0.74, 1.16)
spin = lambda t: 360 * seg(t, 0.75, 1.15)
thud = lambda t: bump(1.23, 0.08)(t) - 0.35 * bump(1.38, 0.09)(t)
sh = lambda t, lag=0.0: math.sin(TAU * (t - lag) / 0.14) * env(L, 0.2, 0.5, start=1.32 + lag, end=1.86 + 0.5 * lag)(t)
pose = on_idle({
    "root": {"position": lambda t: [0, hop(t), 0], "rotation": lambda t: [0, spin(t), 0]},
    "body": {"rotation": lambda t: [12 * bow(t) - 9 * bump(0.8, 0.12)(t) + 7 * bump(1.12, 0.1)(t), 6 * wag(t) + 4 * sh(t, 0.03), 5 * wag(t) + 7 * sh(t, 0.03)],
             "position": lambda t: [0, 0.6 * bow(t) - 0.35 * gather(t) - 0.35 * thud(t), 0.7 * bow(t)],
             "scale": lambda t: [1 + 0.07 * gather(t) + 0.1 * thud(t) - 0.05 * air(t), 1 - 0.1 * gather(t) - 0.15 * thud(t) + 0.09 * air(t), 1]},
    "head": {"rotation": lambda t: [-20 * bow(t) - 12 * air(t) + 10 * bump(1.24, 0.09)(t), -6 * wag(t) - 9 * sh(t), 8 * wag(t, 0.05) - 9 * sh(t)]},
    "jaw": {"rotation": lambda t: [14 * bow(t) + 16 * air(t), 0, 0]},
    "ear_l": {"rotation": lambda t: [0, 0, -16 * bow(t) + 34 * air(t) - 20 * thud(t - 0.04) + 18 * sh(t, 0.04)]},
    "ear_r": {"rotation": lambda t: [0, 0, 16 * bow(t) - 34 * air(t) + 20 * thud(t - 0.04) + 18 * sh(t, 0.04)]},
    "whisker_l": {"rotation": lambda t: [0, 18 * air(t) - 14 * sh(t, 0.03), 0]}, "whisker_r": {"rotation": lambda t: [0, -18 * air(t) - 14 * sh(t, 0.03), 0]},
    **shut(lambda t: bump(1.24, 0.1)(t)),
    "tail": {"rotation": lambda t: [-26 * bow(t) + 16 * air(t), 26 * wag(t, 0.05) - 24 * air(t) + 24 * sh(t, 0.07), 0]},
    "tail_tip": {"rotation": lambda t: [-10 * bow(t), 34 * wag(t, 0.09) - 34 * air(t - 0.05) + 34 * sh(t, 0.1), 0]},
    **CRY(lambda t, i: [8 * thud(t - 0.03), 0, 5 * wag(t, 0.05) + (10 + i) * sh(t, 0.04 + 0.012 * i)]),
})
clips["play"] = mood(L, 100, pose, off=lambda k, t: (0, 0, (-0.7 * bow(t) if k < 2 else 0) + (0.5 if k < 2 else -0.5) * air(t)), ride=True)

# Point (a 2 s loop): it has smelled ore. Stock still like a pointing dog: nose to the ground and stretched at it, rump up,
# tail straight out behind, one spade lifted; only the nose works, and every crystal stands up out of its back and shivers.
L = 2.0
sniff = lambda t: max(0.0, math.sin(TAU * t / 0.25)) ** 2 * (0.35 + 0.65 * max(0.0, sn(1.0, t, 0.4)))
shiver = lambda t, i: math.sin(TAU * (t / 0.1 + i * 0.37)) * (0.55 + 0.45 * sn(1.0, t, -0.5 * i))
pose = on_idle({
    "body": {"rotation": lambda t: [7 + 0.8 * sn(2.0, t), 0, -2.5], "position": lambda t: [0.3, 0.5 + 0.12 * sn(2.0, t), -0.9 - 0.2 * sn(2.0, t)]},
    "head": {"rotation": lambda t: [8 + 1.5 * sn(2.0, t, -0.5) - 1.5 * sniff(t), 3 * sn(2.0, t), 0]},
    "snout": {"rotation": lambda t: [3 - 6 * sniff(t), 0, 0], "scale": lambda t: [1 + 0.08 * sniff(t), 1 + 0.08 * sniff(t), 1.1 - 0.05 * sniff(t)]},
    "ear_l": {"rotation": lambda t: [0, 0, 12]}, "ear_r": {"rotation": lambda t: [0, 0, -12]},
    "whisker_l": {"rotation": lambda t: [0, -12 * sniff(t) + 8, 0]}, "whisker_r": {"rotation": lambda t: [0, 12 * sniff(t) - 8, 0]},
    "tail": {"rotation": lambda t: [16 + 1.5 * sn(2.0, t), -IDLE0["tail"]["rotation"](0)[1] + 1.2 * shiver(t, 0), 0]},
    "tail_tip": {"rotation": lambda t: [6, -IDLE0["tail_tip"]["rotation"](0)[1] + 3 * shiver(t, 1), 0]},
    **{c: {"rotation": (lambda i: lambda t: [4 * shiver(t, i + 2), 0, 5 * shiver(t, i)])(i), "scale": (lambda i: lambda t: [1, 1.3 + 0.05 * sn(1.0, t, -0.6 * i), 1])(i)}
       for i, c in enumerate(CRYSTALS)},
})
point_off = lambda k, t: (0, 2.1 + 0.2 * sn(1.0, t), -0.5) if k == 1 else (0, 0, 0)
clips["point"] = fresh(L, merge(absolute(pose), limbs(L, 80, pose, lambda k, t: REST[k] + np.array(point_off(k, t)), name="moods")), steps=80)

write(M, clips)
report(clips)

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
for what, most in (("gait", 2.8), ("standing", 2.4), ("moods", 3.5)):
    print("%s: a shoulder slides at most %.2f px" % (what, MISS[what]))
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
