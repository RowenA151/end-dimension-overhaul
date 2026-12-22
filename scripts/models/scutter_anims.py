#!/usr/bin/env python3
"""Scutter, animation pass (2026-12-18): a quick, low, many-legged forager that rolls itself into a stone ball.

Run after scutter.py (which rewrites the model): python3 scripts/models/scutter_anims.py
Every clip is written here; Scutter.java wires them (see the list at the end of this docstring).

Legs: every sample solves each leg (femur on Y and Z, shin on Z) by IK over the real model (animcheck.Rig, GeckoLib's
own maths) so a foot on the ground stays put in the world: the walk is a six-leg metachronal wave (back to front on
each side, the sides half a cycle apart, three fifths of the cycle down), the run an alternating tripod. Idles keep the
feet planted while the body breathes, ripples its plates, grooms an antenna or rears up to sniff.
Curl: the plate chain bends about the back's top edge (plates stay overlapped outside); legs fold in first, antennae
fold back under the head shield, and the ball is set down so its lowest point is on the ground at every sample.
Directions in the JSON: +X pitches a bone nose-down (a front plate curls under), -Y turns it to the creature's left.

Clips: idle, idle_groom, idle_ripple, idle_sniff (idles), walk, run, curl_in > curled, curled_roll, uncurl (state),
forage, eat, love, hurt (actions), death, and the moods: doze, doze_in, wake, perk, look_up, greet, play.
"""
import math

import numpy as np

from animlib import TAU, bump, env, fresh, sn, write
from animcheck import Rig
from gaitlib import Table, legs_gait, limb_foot, solve_path, smooth, jiggle_once

M = "scutter"
rig = Rig(M)
N, MID = 7, 3
PLATES = [f"plate_{i}" for i in range(N)]
FRONT = ["plate_2", "plate_1", "plate_0", "head"]      # outward from the middle
BACK = ["plate_4", "plate_5", "plate_6", "tail"]
SIDES = ("l", "r")
LEG_IDS = [(i, s) for i in range(3) for s in SIDES]
LEGS = [[(f"leg_{i}_{s}", [1, 2]), (f"shin_{i}_{s}", [2])] for i, s in LEG_IDS]
FEET = [f"shin_{i}_{s}" for i, s in LEG_IDS]
GROUND = 0.0
SHELL = PLATES + ["head", "tail"]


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
    """pose {bone: {ch: fn(t)}} -> animlib mods (absolute values)."""
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def overrides(pose, t):
    return {b: (ch.get("rotation", lambda t: (0, 0, 0))(t), ch.get("position", lambda t: (0, 0, 0))(t),
                ch.get("scale", lambda t: (1, 1, 1))(t)) for b, ch in pose.items()}


def eyes(shut, wide=lambda t: 0.0, only=("left", "right")):
    """Both eyes' (or only one's) scale: shut(t) 0..1 presses them to a slit under their brows, wide(t) opens them round."""
    return {f"eye_{s}": {"scale": lambda t, *_: [1 + 0.12 * wide(t), (1 - 0.88 * min(1.0, max(0.0, shut(t)))) * (1 + 0.25 * wide(t)), 1]} for s in only}


def smooth_hold(u):
    """A look about over one turn of u: to one side and hold, across to the other and hold, back (-1..1, loops)."""
    u %= 1.0
    return seg(u, 0.05, 0.17) - 2 * seg(u, 0.45, 0.6) + seg(u, 0.9, 1.0)


def shell_low(mats):
    """Lowest point of the shell (plates, head, tail) and the centre of its bounding box, in the root's frame."""
    lo, pts = 1e9, []
    for b in SHELL:
        for c in rig.bones[b].get("cubes", []):
            (ox, oy, oz), (sx, sy, sz) = c["origin"], c["size"]
            for x in (ox, ox + sx):
                for y in (oy, oy + sy):
                    for z in (oz, oz + sz):
                        p = (mats[b] @ np.array([-x, y, z, 1.0]))[:3]
                        pts.append(p)
                        lo = min(lo, p[1])
    pts = np.array(pts)
    return lo, (pts.min(0) + pts.max(0)) / 2


# ------------------------------------------------------------------ legs on targets (idles, rearing, grooming)
REST_FEET = None
STIFF = 0.006  # how much the legs would rather miss their mark a hair than whip (gaitlib.solve_path)
MISS = []


def rest_feet():
    global REST_FEET
    if REST_FEET is None:
        m = rig.matrices({}, 0)
        REST_FEET = []
        for f in FEET:
            p = (m[f] @ rig.tip(f))[:3].copy()
            p[1] = GROUND
            REST_FEET.append(p)
    return REST_FEET


def placed_legs(L, steps, pose, off=None, free=None, cyclic=True):
    """IK for every leg so its foot sits on its rest point plus off(k, t) -> (x, y, z) in the root frame (feet
    planted when that is zero). free(k, t) -> (weight, (femur y, femur z, shin z)): blend toward a free pose (a leg
    lifted into the air, waving). cyclic=False for a clip that ends in another pose than it starts. Returns animlib mods
    for every leg bone."""
    rest = rest_feet()
    vals = {b: [] for leg in LEGS for b, _ in leg}
    ts = [L * i / steps for i in range(steps if cyclic else steps + 1)]
    mats = [rig.matrices({}, t, overrides(pose, t)) for t in ts]
    for k, leg in enumerate(LEGS):
        parent = rig.bones[leg[0][0]]["parent"]
        targets = [rest[k] + np.array(off(k, t) if off else (0, 0, 0)) for t in ts]
        sols, miss = solve_path(limb_foot(rig, leg, [m[parent] for m in mats]), targets, [0.0, 0.0, 0.0], STIFF, -85, 85, cyclic=cyclic)
        MISS.append(max(miss))
        for i, t in enumerate(ts + [ts[0]] if cyclic else ts):  # every idle ends where it starts
            sol = sols[i % len(ts)]
            if free:
                w, fp = free(k, t)
                sol = [a + (b - a) * w for a, b in zip(sol, fp)]
            vals[leg[0][0]].append([0, sol[0], sol[1]])
            vals[leg[1][0]].append([0, 0, sol[2]])
    return {b: {"rotation": (lambda tab: lambda t, base: tab(t))(Table(L, v))} for b, v in vals.items()}


def nested(pose):
    """The plates are a chain (each carries the next one outward), so a scale on every plate would multiply up toward
    the ends: key each one's scale relative to the plate that carries it."""
    want = {p: pose[p]["scale"] for p in PLATES if "scale" in pose.get(p, {})}
    for p, fn in want.items():
        up = want.get(rig.bones[p]["parent"])
        if up:
            pose[p]["scale"] = (lambda fn, up: lambda t: [a / b for a, b in zip(fn(t), up(t))])(fn, up)
    ends = {"head": "plate_0", "tail": "plate_6"}
    for b, p in ends.items():
        if p in want and "scale" not in pose.get(b, {}):
            pose.setdefault(b, {})["scale"] = (lambda fn: lambda t: [1 / v for v in fn(t)])(want[p])
    return pose


def clear_ground(L, pose, steps, gap=0.35):
    """Lift the body just enough that no plate, head or tail dips below `gap` px (the plates swell downward from the
    ridge of the back). The lift is eased so it never shows as a hitch."""
    root = pose.setdefault("root", {})
    old = root.get("position", lambda t: (0, 0, 0))
    lows = [shell_low(rig.matrices({}, 0, overrides(pose, L * i / steps)))[0] for i in range(steps)]
    need = [0.12 * math.log(1 + math.exp((gap - v) / 0.12)) for v in lows]
    tab = Table(L, need + need[:1])
    root["position"] = lambda t: [a + b for a, b in zip(old(t), (0, tab(t), 0))]
    return pose


def standing(L, pose, steps, off=None, free=None, loop=True):
    clear_ground(L, nested(pose), steps)
    return fresh(L, merge(absolute(pose), placed_legs(L, steps, pose, off, free)), loop=loop, steps=steps)


# ------------------------------------------------------------------ the idle's base: breath, feelers, mouth
def base_pose(L, extra=None):
    """Breathing as a swell that rolls along the plates and lifts the whole back (period 2 s: every idle is a multiple
    of that, so each variation ends exactly where the main idle starts), its weight rocking over from side to
    side on planted feet, the head peering about, antennae sweeping wide and out of step, mandibles fidgeting. Sized to
    be seen from six blocks off: the back rises and falls most of a pixel, the antenna tips swing several."""
    peer = lambda t: 11 * smooth_hold(t / 4.0)  # looks one way, holds, looks the other
    pose = {}
    for k, p in enumerate(PLATES):
        pose[p] = {"scale": (lambda k: lambda t: [1 + 0.03 * sn(2.0, t, -k * 0.5), 1 + 0.085 * sn(2.0, t, -k * 0.5), 1])(k),
                   "rotation": (lambda k: lambda t: [1.6 * sn(2.0, t, -k * 0.5 + 1), 0.8 * sn(4.0, t, -k * 0.6), 0])(k)}
    pose["root"] = {"position": lambda t: [0, 0.25 * sn(2.0, t), 0]}
    pose["body"] = {"position": lambda t: [0.35 * sn(4.0, t), 0, 0], "rotation": lambda t: [0, 1.5 * sn(4.0, t, -0.7), 1.8 * sn(4.0, t, 0.3)]}
    pose["antenna_l"] = {"rotation": lambda t: [9 * sn(4.0, t), -15 * sn(4.0, t, 0.6), 0]}
    pose["antenna_r"] = {"rotation": lambda t: [9 * sn(4.0, t, 1.9), 15 * sn(4.0, t, 2.5), 0]}
    pose["antenna_l_tip"] = {"rotation": lambda t: [13 * sn(2.0, t, 0.8), -9 * sn(4.0, t, 1.4), 0]}
    pose["antenna_r_tip"] = {"rotation": lambda t: [13 * sn(2.0, t, 2.6), 9 * sn(4.0, t, 3.3), 0]}
    pose["mandible_l"] = {"rotation": lambda t: [0, -14 * max(0, sn(1.0, t)) ** 3, 0]}
    pose["mandible_r"] = {"rotation": lambda t: [0, 14 * max(0, sn(1.0, t)) ** 3, 0]}
    pose["uropod_l"] = {"rotation": lambda t: [0, -9 * sn(4.0, t, 0.4), 0]}
    pose["uropod_r"] = {"rotation": lambda t: [0, 9 * sn(4.0, t, 0.4), 0]}
    pose["head"] = {"rotation": lambda t: [3.5 * sn(2.0, t, 1.2), peer(t), -0.25 * peer(t)]}
    for b, ch in (extra or {}).items():
        for c, fn in ch.items():
            if b in pose and c in pose[b]:
                old = pose[b][c]
                mulc = c == "scale"
                pose[b][c] = (lambda old, fn, mulc: lambda t: [x * y if mulc else x + y for x, y in zip(old(t), fn(t))])(old, fn, mulc)
            else:
                pose.setdefault(b, {})[c] = fn
    return pose


clips = {}

L = 4.0
clips["idle"] = standing(L, base_pose(L), 40)

# Groom: it tips its head to the left and draws the left antenna down through its mandibles, tip to base, twice; then
# the right. The front leg on that side lifts and hooks over the antenna to help.
L = 8.0
gl = lambda t: env(L, 0.18, 0.18, start=0.4, end=3.8)(t)
gr = lambda t: env(L, 0.18, 0.18, start=4.2, end=7.6)(t)
pull = lambda t, t0: max(0.0, math.sin(TAU * (t - t0) / 1.1)) ** 2   # a draw through the mouth every 1.1 s
pose = base_pose(L, {
    "head": {"rotation": lambda t: [10 * (gl(t) + gr(t)), -14 * gl(t) + 14 * gr(t), 8 * gl(t) - 8 * gr(t)]},
    "plate_0": {"rotation": lambda t: [5 * (gl(t) + gr(t)), -4 * gl(t) + 4 * gr(t), 0]},
    "plate_1": {"rotation": lambda t: [2 * (gl(t) + gr(t)), 0, 2 * gl(t) - 2 * gr(t)]},
    "antenna_l": {"rotation": lambda t: [(48 + 10 * pull(t, 0.8)) * gl(t), (24 - 6 * pull(t, 0.8)) * gl(t), 0]},
    "antenna_l_tip": {"rotation": lambda t: [(20 + 25 * pull(t, 0.95)) * gl(t), 0, 0]},
    "antenna_r": {"rotation": lambda t: [(48 + 10 * pull(t, 4.6)) * gr(t), -(24 - 6 * pull(t, 4.6)) * gr(t), 0]},
    "antenna_r_tip": {"rotation": lambda t: [(20 + 25 * pull(t, 4.75)) * gr(t), 0, 0]},
    "mandible_l": {"rotation": lambda t: [0, -14 * pull(t, 0.75) * gl(t) - 14 * pull(t, 4.55) * gr(t), 0]},
    "mandible_r": {"rotation": lambda t: [0, 14 * pull(t, 0.75) * gl(t) + 14 * pull(t, 4.55) * gr(t), 0]},
})
LIFT = {("l",): gl, ("r",): gr}


def groom_off(k, t):
    i, s = LEG_IDS[k]
    if i != 0:
        return (0, 0, 0)
    w = gl(t) if s == "l" else gr(t)
    sx = 1 if s == "l" else -1
    # bone space x is geo x negated: inward is +x for the left leg
    return (sx * 1.2 * w, 2.0 * w + 0.4 * w * pull(t, 0.7 if s == "l" else 4.5), -1.4 * w)


pose.update(eyes(lambda t: 0.75 * gl(t) + 0.12 * pull(t, 0.8) * gl(t), only=("left",)))   # that side's eye screwed up against it
pose.update(eyes(lambda t: 0.75 * gr(t) + 0.12 * pull(t, 4.6) * gr(t), only=("right",)))
clips["idle_groom"] = standing(L, pose, 80, off=groom_off)

# Ripple: a wave runs along the plates front to back twice (each one lifting and settling in turn), the uropods
# flick at its end, and it shivers its whole back once.
L = 4.0
wave = lambda t, k: bump(0.6 + 0.16 * k, 0.32)(t) + bump(2.2 + 0.16 * k, 0.32)(t)
ex = {}
for k, p in enumerate(PLATES):
    ex[p] = {"rotation": (lambda k: lambda t: [(-3.5 if k < MID else 3.5 if k > MID else 0) * wave(t, k) + 0.6 * math.sin(TAU * t / 0.09) * bump(3.4, 0.25)(t), 0, 0])(k),
             "scale": (lambda k: lambda t: [1 + 0.02 * wave(t, k), 1 + 0.08 * wave(t, k), 1])(k)}
ex["uropod_l"] = {"rotation": lambda t: [0, -14 * (bump(1.85, 0.15)(t) + bump(3.45, 0.15)(t)), 0]}
ex["uropod_r"] = {"rotation": lambda t: [0, 14 * (bump(1.85, 0.15)(t) + bump(3.45, 0.15)(t)), 0]}
ex["tail"] = {"rotation": lambda t: [-6 * (bump(1.75, 0.2)(t) + bump(3.35, 0.2)(t)), 0, 0]}
ex["antenna_l"] = {"rotation": lambda t: [-8 * bump(0.5, 0.3)(t), 0, 0]}
ex["antenna_r"] = {"rotation": lambda t: [-8 * bump(0.55, 0.3)(t), 0, 0]}
clips["idle_ripple"] = standing(L, base_pose(L, ex), 60)

# Rear up and sniff: the front third lifts (the front legs leave the ground and paw the air), the antennae wave high
# and quick, the head jerks toward a smell twice, then it settles back onto all six feet.
L = 8.0
up = env(L, 0.15, 0.2, start=0.3, end=7.2)
sniff = lambda t: (bump(2.4, 0.25)(t) + bump(2.9, 0.2)(t) + bump(4.6, 0.25)(t) + bump(5.0, 0.2)(t))
turn = lambda t: 14 * seg(t, 1.8, 2.3) * (1 - seg(t, 3.6, 4.2)) - 12 * seg(t, 4.0, 4.5) * (1 - seg(t, 6.0, 6.6))
ex = {
    "plate_2": {"rotation": lambda t: [-5 * up(t), 0, 0]},
    "plate_1": {"rotation": lambda t: [-9 * up(t), 0, 0]},
    "plate_0": {"rotation": lambda t: [-8 * up(t), turn(t) * 0.3, 0]},
    "plate_4": {"rotation": lambda t: [1.5 * up(t), 0, 0]},
    "head": {"rotation": lambda t: [10 * up(t) - 7 * sniff(t), turn(t) * 0.7, 0]},
    "antenna_l": {"rotation": lambda t: [-20 * up(t) + 7 * sn(0.45, t) * up(t), -6 * up(t) + 6 * sn(0.6, t) * up(t), 0]},
    "antenna_r": {"rotation": lambda t: [-20 * up(t) + 7 * sn(0.45, t, 1.6) * up(t), 6 * up(t) - 6 * sn(0.6, t, 1.2) * up(t), 0]},
    "antenna_l_tip": {"rotation": lambda t: [-8 * up(t) + 10 * sn(0.3, t, 0.5) * up(t), 0, 0]},
    "antenna_r_tip": {"rotation": lambda t: [-8 * up(t) + 10 * sn(0.3, t, 2.1) * up(t), 0, 0]},
    "mandible_l": {"rotation": lambda t: [0, -10 * sniff(t), 0]},
    "mandible_r": {"rotation": lambda t: [0, 10 * sniff(t), 0]},
}
pose = base_pose(L, ex)


def rear_free(k, t):
    i, s = LEG_IDS[k]
    if i != 0:
        return (0.0, (0, 0, 0))
    ph = 0 if s == "l" else 1.3
    w = seg(t, 0.6, 1.1) * (1 - seg(t, 6.6, 7.1))
    return (w, (-12 + 14 * sn(0.7, t, ph), (8 if s == "l" else -8) * (1 + 0.5 * sn(0.7, t, ph + 1)), (-35 if s == "l" else 35)))


clips["idle_sniff"] = standing(L, pose, 96, free=rear_free)


# ------------------------------------------------------------------ walk and run: planted feet
def gait(L, stride, duty, phases, steps, bob, sway, ripple, lift, antennae_back=0.0, low=0.0):
    pose = {
        "root": {"position": lambda t: [0, -low + bob * (0.5 + 0.5 * math.cos(TAU * 2 * t / L)), 0]},
        "body": {"rotation": lambda t: [0, sway * sn(L, t), 0.9 * sway * sn(L, t, 0.6)]},
    }
    for k, p in enumerate(PLATES):
        pose[p] = {"rotation": (lambda k: lambda t: [ripple * sn(L, t, -k * 0.9), 0.5 * sway * sn(L, t, -k * 0.7), 0])(k)}
    clear_ground(L, pose, steps)
    mods = legs_gait(rig, L, LEGS, phases, duty, steps, pose=pose, stride=stride, lift=lift, ground=GROUND, stiff=STIFF)
    feel = {
        "head": {"rotation": lambda t: [3.5 * sn(L / 2, t, 0.5), -1.1 * sway * sn(L, t, -1.0), 0]},
        "antenna_l": {"rotation": lambda t: [antennae_back + 11 * sn(L, t, 0.3), -antennae_back * 0.3 - 6 * sn(L * 2, t), 0]},
        "antenna_r": {"rotation": lambda t: [antennae_back + 11 * sn(L, t, 2.0), antennae_back * 0.3 + 6 * sn(L * 2, t, 1.3), 0]},
        "antenna_l_tip": {"rotation": lambda t: [14 * sn(L, t, -0.4), 0, 0]},
        "antenna_r_tip": {"rotation": lambda t: [14 * sn(L, t, 1.2), 0, 0]},
        "uropod_l": {"rotation": lambda t: [0, -10 * sn(L, t, -2.5), 0]},
        "uropod_r": {"rotation": lambda t: [0, 10 * sn(L, t, -2.5), 0]},
        "tail": {"rotation": lambda t: [4 * sn(L / 2, t, 1.0), 6 * sn(L, t, -3.0), 0]},
    }
    return fresh(L, merge(absolute(pose), absolute(feel), mods), steps=steps)


def phases_wave():
    # back to front on each side (back leg first), the right side half a cycle on
    out = []
    for i, s in LEG_IDS:
        p = (2 - i) / 3.0
        out.append((p + (0.5 if s == "r" else 0)) % 1.0)
    return out


def phases_tripod():
    return [0.0 if (i + (s == "r")) % 2 == 0 else 0.5 for i, s in LEG_IDS]


WALK_L, WALK_S, WALK_D = 0.40, 4.4, 0.6
RUN_L, RUN_S, RUN_D = 0.26, 4.8, 0.45
clips["walk"] = gait(WALK_L, WALK_S, WALK_D, phases_wave(), 36, bob=0.35, sway=3.0, ripple=2.0, lift=1.4)
clips["run"] = gait(RUN_L, RUN_S, RUN_D, phases_tripod(), 30, bob=0.5, sway=4.0, ripple=2.8, lift=1.6, antennae_back=-16, low=0.1)


# ------------------------------------------------------------------ the ball
CURL = {"plate_2": 38, "plate_1": 40, "plate_0": 40, "head": 46, "plate_4": -38, "plate_5": -40, "plate_6": -40, "tail": -50}


def curl_pose(f_front, f_back, legs_in, ant_in):
    """Bone values for the ball at curl fractions (front and back chains), legs and antennae folded by legs_in and
    ant_in (0..1); returns {bone: (rot, pos, scale)} without the root's set-down (see ball_root)."""
    out = {}
    for b, a in CURL.items():
        f = f_front if b in FRONT else f_back
        out[b] = ((a * f, 0, 0), (0, 0, 0), (1, 1, 1))
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        out[f"leg_{i}_{s}"] = ((0, 0, sx * 70 * legs_in), (0, 0, 0), (1, 1, 1))
        out[f"shin_{i}_{s}"] = ((0, 0, sx * 80 * legs_in), (0, 0, 0), (1 - 0.6 * legs_in,) * 3)
    for s in SIDES:
        sx = 1 if s == "l" else -1
        out[f"antenna_{s}"] = ((60 * ant_in, sx * 40 * ant_in, 0), (0, 0, 0), (1 - 0.75 * ant_in,) * 3)
        out[f"antenna_{s}_tip"] = ((50 * ant_in, 0, 0), (0, 0, 0), (1 - 0.5 * ant_in,) * 3)
        out[f"uropod_{s}"] = ((-30 * f_back, 0, 0), (0, 0, 0), (1,) * 3)
    for e in ("eye_left", "eye_right"):  # shut tight inside the ball
        out[e] = ((0, 0, 0), (0, 0, 0), (1, 1 - 0.88 * ant_in, 1))
    return out


REST_LOW = shell_low(rig.matrices({}, 0))[0]


def ball_root(ov, rest_share):
    """The root's position that sets the shell's lowest point on the ground, blended from the standing height by
    rest_share (1 standing on its legs, 0 on its shell), and keeps the ball centred over where it stood (z)."""
    lo, centre = shell_low(rig.matrices({}, 0, ov))
    y = (REST_LOW - lo) * rest_share + (0 - lo) * (1 - rest_share)
    return [0, y, -centre[2] * (1 - rest_share)]


def table_clip(L, steps, rows_fn, loop):
    """A clip from fn(t) -> {bone: (rot, pos, scale)} sampled at steps+1 times."""
    rows = [rows_fn(L * i / steps) for i in range(steps + 1)]
    bones = sorted({b for r in rows for b in r})
    mods = {}
    for b in bones:
        for ci, ch in enumerate(("rotation", "position", "scale")):
            vals = [list(r.get(b, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))[ci]) for r in rows]
            if any(v != vals[0] for v in vals) or vals[0] != ([1, 1, 1] if ch == "scale" else [0, 0, 0]):
                mods.setdefault(b, {})[ch] = (lambda tab: lambda t, base: tab(t))(Table(L, vals))
    return fresh(L, mods, loop=loop, steps=steps)


def with_root(ov, rest_share, extra_rot=(0, 0, 0)):
    ov = dict(ov)
    ov["root"] = ((0, 0, 0), tuple(ball_root(ov, rest_share)), (1, 1, 1))
    if extra_rot != (0, 0, 0):
        ov["root"] = (extra_rot, ov["root"][1], (1, 1, 1))
    return ov


# Curl in (0.5 s): a flinch (head up, antennae back), the legs fold, the front curls under a beat before the back,
# a little overshoot as the ball closes, and it settles onto the ground.
L = 0.5


def curl_in(t):
    u = t / L
    ff = seg(u, 0.12, 0.75) + 0.06 * win(u, 0.7, 1.0)
    fb = seg(u, 0.2, 0.85) + 0.05 * win(u, 0.78, 1.0)
    flinch = win(u, 0.0, 0.3)
    ov = curl_pose(ff, fb, seg(u, 0.0, 0.45), seg(u, 0.05, 0.5))
    ov["head"] = ((ov["head"][0][0] - 18 * flinch, 0, 0), (0, 0, 0), (1, 1, 1))
    return with_root(ov, 1 - seg(u, 0.15, 0.8))


clips["curl_in"] = table_clip(L, 30, curl_in, loop="hold")

# Curled (loop, 4 s): a slow breath swelling the ball, a slight rock now and then, and once it cracks open the front
# a little and an antenna tip peeks out before it shuts again.
L = 4.0
CLOSED = with_root(curl_pose(1, 1, 1, 1), 0)


def curled(t):
    peek = bump(2.6, 0.45)(t)
    ov = curl_pose(1 - 0.12 * peek, 1, 1, 1 - 0.35 * peek)
    ov = with_root(ov, 0, extra_rot=(2.5 * sn(L, t) * (1 - peek), 0, 3 * sn(L / 2, t, 0.7)))
    breath = 0.03 * sn(L / 2, t)
    for p in PLATES:
        r, pp, s = ov.get(p, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
        ov[p] = (r, pp, (1 + breath, 1 + breath, 1))
    return ov


clips["curled"] = table_clip(L, 48, curled, loop=True)

# Curled roll (loop, 0.6 s): pushed about while rolled up, the ball tumbles forward and back about its own centre.
L = 0.6
cx = shell_low(rig.matrices({}, 0, CLOSED))[1]
mid_rest = cx  # the ball's centre in the root frame


def rolled(t):
    a = 32 * sn(L, t)
    ov = dict(CLOSED)
    # rotate the body about the ball's centre: find where body's own rotation would move the centre and undo it
    base = rig.matrices({}, 0, ov)
    ov2 = dict(ov)
    ov2["body"] = ((a, 0, 0), (0, 0, 0), (1, 1, 1))
    lo, c2 = shell_low(rig.matrices({}, 0, ov2))
    d = mid_rest - c2
    ov2["body"] = ((a, 0, 0), (-d[0], d[1], d[2]), (1, 1, 1))
    return ov2


clips["curled_roll"] = table_clip(L, 24, rolled, loop=True)

# Uncurl (0.8 s): the back end opens first, the legs kick and paddle the air as the ball unrolls, the head comes up
# last with the antennae springing out (and overshooting), and the feet come down under it.
L = 0.8
ant_spring = jiggle_once(lambda t: seg(t / L, 0.45, 0.75), L, 4.0, 0.3)


def uncurl(t):
    u = t / L
    ff = 1 - seg(u, 0.25, 0.85)
    fb = 1 - seg(u, 0.1, 0.7)
    legs = 1 - seg(u, 0.35, 0.9)
    ov = curl_pose(ff, fb, legs, 1 - seg(u, 0.45, 0.75))
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        kick = 25 * math.sin(TAU * u * 3 + i * 2.1 + (0 if s == "l" else 1)) * win(u, 0.1, 0.85)
        r, p, sc = ov[f"leg_{i}_{s}"]
        ov[f"leg_{i}_{s}"] = ((0, kick, r[2]), p, sc)
    for s in SIDES:
        r, p, sc = ov[f"antenna_{s}"]
        ov[f"antenna_{s}"] = ((r[0] - 25 * ant_spring(t), r[1], 0), p, sc)
    r, p, sc = ov["head"]
    ov["head"] = ((r[0] - 8 * win(u, 0.7, 1.0), 0, 0), p, sc)
    return with_root(ov, seg(u, 0.3, 0.95))


clips["uncurl"] = table_clip(L, 32, uncurl, loop="hold")

# ------------------------------------------------------------------ actions
# Forage (2 s, the forage goal): it dips its front and noses the dust in little shoves, mandibles working, antennae
# tapping the ground ahead in turn.
L = 2.0
e = env(L, 0.15, 0.2)
shove = lambda t: max(0.0, math.sin(TAU * t / 0.4)) ** 2
mods = {
    "plate_0": {"rotation": lambda t, b: [12 * e(t), 0, 0]},
    "head": {"rotation": lambda t, b: [(20 + 8 * shove(t)) * e(t), 7 * sn(1.0, t) * e(t), 0],
             "position": lambda t, b: [0, 0, -0.4 * shove(t) * e(t)]},
    "antenna_l": {"rotation": lambda t, b: [(32 + 14 * max(0, sn(0.5, t))) * e(t), -4 * e(t), 0]},
    "antenna_r": {"rotation": lambda t, b: [(32 + 14 * max(0, sn(0.5, t, math.pi))) * e(t), 4 * e(t), 0]},
    "antenna_l_tip": {"rotation": lambda t, b: [(18 + 10 * max(0, sn(0.5, t, 0.6))) * e(t), 0, 0]},
    "antenna_r_tip": {"rotation": lambda t, b: [(18 + 10 * max(0, sn(0.5, t, math.pi + 0.6))) * e(t), 0, 0]},
    "mandible_l": {"rotation": lambda t, b: [0, -16 * max(0, sn(0.2, t)) * e(t), 0]},
    "mandible_r": {"rotation": lambda t, b: [0, 16 * max(0, sn(0.2, t)) * e(t), 0]},
}
clips["forage"] = fresh(L, mods, loop=False, steps=60)

# Eat (1.4 s, fed Chorus Fruit): head down to it, quick chewing with mandibles, head bobbing as it tears bits off;
# the antennae hold the fruit (tips curled in) and a pleased ripple runs down the back at the end.
L = 1.4
e = env(L, 0.12, 0.2)
chew = lambda t: max(0.0, math.sin(TAU * t / 0.16))
tear = lambda t: bump(0.45, 0.08)(t) + bump(0.85, 0.08)(t)
mods = {
    "plate_0": {"rotation": lambda t, b: [9 * e(t), 0, 0]},
    "head": {"rotation": lambda t, b: [(16 - 10 * tear(t)) * e(t), 0, 0]},
    "antenna_l": {"rotation": lambda t, b: [40 * e(t), 22 * e(t), 0]},
    "antenna_r": {"rotation": lambda t, b: [40 * e(t), -22 * e(t), 0]},
    "antenna_l_tip": {"rotation": lambda t, b: [35 * e(t), 0, 0]},
    "antenna_r_tip": {"rotation": lambda t, b: [35 * e(t), 0, 0]},
    "mandible_l": {"rotation": lambda t, b: [0, -20 * chew(t) * e(t), 0]},
    "mandible_r": {"rotation": lambda t, b: [0, 20 * chew(t) * e(t), 0]},
}
mods.update(eyes(lambda t: 0.5 * tear(t) + 0.95 * bump(1.12, 0.2)(t)))   # screwed up as it tears, shut in bliss at the end
for k, p in enumerate(PLATES[1:], 1):
    mods[p] = {"scale": (lambda k: lambda t, b: [1, 1 + 0.07 * bump(1.05 + 0.04 * k, 0.12)(t), 1])(k)}
clips["eat"] = fresh(L, mods, loop=False, steps=56)

# Love (2 s, in love): a little courting dance: it rocks side to side, waves both antennae in circles, flicks the
# uropods and lifts its tail.
L = 2.0
e = env(L, 0.15, 0.2)
mods = {
    "body": {"rotation": lambda t, b: [0, 6 * sn(1.0, t) * e(t), 5 * sn(0.5, t) * e(t)]},
    "head": {"rotation": lambda t, b: [-6 * e(t), -5 * sn(1.0, t) * e(t), 0]},
    "antenna_l": {"rotation": lambda t, b: [(-18 + 14 * sn(0.5, t)) * e(t), 14 * sn(0.5, t, math.pi / 2) * e(t), 0]},
    "antenna_r": {"rotation": lambda t, b: [(-18 + 14 * sn(0.5, t, math.pi)) * e(t), -14 * sn(0.5, t, 3 * math.pi / 2) * e(t), 0]},
    "antenna_l_tip": {"rotation": lambda t, b: [12 * sn(0.5, t, 1) * e(t), 0, 0]},
    "antenna_r_tip": {"rotation": lambda t, b: [12 * sn(0.5, t, 1 + math.pi) * e(t), 0, 0]},
    "tail": {"rotation": lambda t, b: [-12 * e(t), 0, 0]},
    "uropod_l": {"rotation": lambda t, b: [0, -18 * max(0, sn(0.25, t)) * e(t), 0]},
    "uropod_r": {"rotation": lambda t, b: [0, 18 * max(0, sn(0.25, t)) * e(t), 0]},
}
mods.update(eyes(lambda t: 0.55 * e(t)))
clips["love"] = fresh(L, mods, loop=False, steps=60)

# Hurt (0.35 s): it is knocked off its feet, the shell squashing flat and springing back
# tilted; only channels the curl and the roll don't key, so it plays cleanly over both.
L = 0.35
hit = lambda t: math.exp(-((t - 0.05) / 0.05) ** 2)
rec = jiggle_once(lambda t: -hit(t), L, 5.0, 0.3)
mods = {
    "body": {"scale": lambda t, b: [1 + 0.2 * hit(t) - 0.08 * rec(t), 1 - 0.32 * hit(t) + 0.16 * rec(t), 1 + 0.12 * hit(t)]},
    f"plate_{MID}": {"position": lambda t, b: [0, 2.6 * bump(0.14, 0.1)(t), 0],  # the ball's own bones (body, root) stay free
                     "rotation": lambda t, b: [-9 * bump(0.12, 0.11)(t), 0, 13 * bump(0.13, 0.12)(t) - 4 * bump(0.27, 0.07)(t)]},
    "mandible_l": {"rotation": lambda t, b: [0, -20 * hit(t), 0]},
    "mandible_r": {"rotation": lambda t, b: [0, 20 * hit(t), 0]},
}
mods.update(eyes(lambda t: bump(0.09, 0.09)(t) if t < 0.09 else 1 - seg(t, 0.2, 0.32)))
clips["hurt"] = fresh(L, mods, loop=False, steps=21)

# Death (1.2 s, held): it jerks up, flips onto its back, the legs paddle and slow and fold in, the antennae droop.
L = 1.2


def death(t):
    u = t / L
    flip = seg(u, 0.12, 0.5)
    ov = {}
    ov["root"] = ((-8 * win(u, 0.0, 0.2), 0, 180 * flip + 8 * bump(0.55, 0.06)(u)),
                  (0, 6.4 * flip + 2.5 * math.sin(math.pi * flip) - 0.4 * bump(0.52, 0.05)(u), 0), (1, 1, 1))
    slow = max(0.0, 1 - u) ** 1.5
    for i, s in LEG_IDS:
        sx = 1 if s == "l" else -1
        fold = seg(u, 0.6, 1.0)
        pad = 30 * math.sin(TAU * t * 4 + i * 2.1 + (0 if s == "l" else 1.2)) * slow * flip
        ov[f"leg_{i}_{s}"] = ((0, pad, sx * (-25 * flip + 60 * fold)), (0, 0, 0), (1, 1, 1))
        ov[f"shin_{i}_{s}"] = ((0, 0, sx * (30 * flip + 50 * fold)), (0, 0, 0), (1, 1, 1))
    for s in SIDES:
        sx = 1 if s == "l" else -1
        ov[f"antenna_{s}"] = ((25 * seg(u, 0.5, 1.0) - 15 * win(u, 0.0, 0.25), sx * 10 * seg(u, 0.5, 1.0), 0), (0, 0, 0), (1, 1, 1))
        ov[f"antenna_{s}_tip"] = ((30 * seg(u, 0.6, 1.0), 0, 0), (0, 0, 0), (1, 1, 1))
    for e in ("eye_left", "eye_right"):  # screwed up at the blow, wide on its back, and closing last
        ov[e] = ((0, 0, 0), (0, 0, 0), (1, 1 - 0.8 * win(u, 0.0, 0.22) - 0.88 * seg(u, 0.72, 0.98), 1))
    for b in ("plate_1", "plate_0", "head"):
        ov[b] = ((10 * seg(u, 0.55, 1.0), 0, 0), (0, 0, 0), (1, 1, 1))
    for b in ("plate_5", "plate_6", "tail"):
        ov[b] = ((-10 * seg(u, 0.55, 1.0), 0, 0), (0, 0, 0), (1, 1, 1))
    return ov


clips["death"] = table_clip(L, 40, death, loop="hold")

# ------------------------------------------------------------------ moods (played by mood name; no cower: its curl is that)
IDLE0 = {b: {c: list(fn(0.0)) for c, fn in ch.items()} for b, ch in base_pose(4.0).items()}
UNIT = {"rotation": [0.0] * 3, "position": [0.0] * 3, "scale": [1.0] * 3}


def fold(*parts):
    """Poses (absolute-valued parts first) summed channel by channel (scales multiply)."""
    out = {}
    for part in parts:
        for b, chans in part.items():
            for c, fn in chans.items():
                old = out.setdefault(b, {}).get(c)
                out[b][c] = fn if old is None else (
                    (lambda f, g: lambda t: [x * y for x, y in zip(f(t), g(t))])(old, fn) if c == "scale" else
                    (lambda f, g: lambda t: [x + y for x, y in zip(f(t), g(t))])(old, fn))
    return out


def held(values):
    return {b: {c: (lambda v: lambda t: v)(v) for c, v in ch.items()} for b, ch in values.items()}


def pin(clip, start=None, end=None, ease=0.12):
    """Bend a clip's first and last keys onto given poses exactly ({bone: {channel: vec}}), over `ease` seconds: what the
    leg solver leaves over is a fraction of a degree."""
    ln = clip["animation_length"]
    for goal, near in ((start, lambda t: t), (end, lambda t: ln - t)):
        if goal is None:
            continue
        for b in set(clip["bones"]) | set(goal):
            for c in UNIT:
                want = goal.get(b, {}).get(c, UNIT[c])
                fr = clip["bones"].setdefault(b, {}).get(c)
                if not fr:
                    if max(abs(x - y) for x, y in zip(want, UNIT[c])) < 1e-3:
                        continue
                    fr = {"0.0": {"post": {"vector": list(UNIT[c])}, "lerp_mode": "catmullrom"}}
                if len(fr) == 1:
                    v = next(iter(fr.values()))["post"]["vector"]
                    fr = {("%.4f" % (ln * i / 20) if i else "0.0"): {"post": {"vector": list(v)}, "lerp_mode": "catmullrom"} for i in range(21)}
                clip["bones"][b][c] = fr
                key = min(fr, key=lambda k: near(float(k)))
                gap = [w - v for w, v in zip(want, fr[key]["post"]["vector"])]
                for k, f in fr.items():
                    w = 1 - seg(near(float(k)), 0.0, ease)
                    if w > 0:
                        f["post"]["vector"] = [round(v + g * w, 3) for v, g in zip(f["post"]["vector"], gap)]
        clip["bones"] = {b: ch for b, ch in clip["bones"].items() if ch}
    return clip


def first_keys(clip):
    return {b: {c: next(iter(fr.values()))["post"]["vector"] for c, fr in ch.items()} for b, ch in clip["bones"].items()}


def mood(L, pose, steps, gap=None, off=None, free=None, loop=False, cyclic=True, start="idle", end="idle"):
    """A whole-body clip on its feet; the shell stays gap(t) px clear of the ground (0.35 standing, about 0 lying)."""
    pose = nested(pose)
    root = pose.setdefault("root", {})
    old = root.get("position", lambda t: (0, 0, 0))
    gap = gap or (lambda t: 0.35)
    ts = [L * i / steps for i in range(steps + 1)]
    need = [0.12 * math.log(1 + math.exp((gap(t) - shell_low(rig.matrices({}, 0, overrides(pose, t)))[0]) / 0.12)) for t in ts]
    tab = Table(L, need)
    root["position"] = lambda t: [a + b for a, b in zip(old(t), (0, tab(t), 0))]
    clip = fresh(L, merge(absolute(pose), placed_legs(L, steps, pose, off, free, cyclic)), loop=loop, steps=steps)
    if loop is True:
        return clip
    main = first_keys(clips["idle"])
    return pin(clip, main if start == "idle" else start, main if end == "idle" else end)


def both(fn_l, y_out=True):
    """The same motion for a left and right pair: fn(t) -> (x, outward y, z); the right side mirrors Y and Z."""
    return (lambda t: list(fn_l(t)), lambda t: [fn_l(t)[0], -fn_l(t)[1], -fn_l(t)[2]])


# Doze (5 s): settled flat on its belly, bent in a loose crescent, the feelers laid out over the ground; one long
# breath rolls up the plates and lifts them, a feeler tip and the mandibles twitch at a dream.
L = 5.0
DOZE = {
    "root": {"position": [0, -1.35, 0]},
    "body": {"rotation": [0, 0, 1]},
    "plate_2": {"rotation": [0.5, 5, 0]}, "plate_1": {"rotation": [0, 7, 0]}, "plate_0": {"rotation": [-1, 8, 0]},
    "head": {"rotation": [-3, 14, 3]},
    "plate_4": {"rotation": [-0.5, -5, 0]}, "plate_5": {"rotation": [-0.5, -7, 0]}, "plate_6": {"rotation": [-1, -8, 0]},
    "tail": {"rotation": [-4, -12, 0]},
    "antenna_l": {"rotation": [21, -30, 0]}, "antenna_r": {"rotation": [18, 40, 0]},
    "antenna_l_tip": {"rotation": [-14, -26, 0]}, "antenna_r_tip": {"rotation": [-12, 30, 0]},
    "uropod_l": {"rotation": [0, 10, 0]}, "uropod_r": {"rotation": [0, -10, 0]},
    "eye_left": {"scale": [1, 0.12, 1]}, "eye_right": {"scale": [1, 0.12, 1]},
}


def breathing(L, depth=0.13):
    out = {p: {"scale": (lambda k: lambda t: [1 + 0.045 * sn(L, t, -k * 0.35), 1 + depth * (0.5 + 0.5 * sn(L, t, -k * 0.35)), 1])(k),
               "rotation": (lambda k: lambda t: [(0.5 if k < MID else -0.5 if k > MID else 0) * sn(L, t, -k * 0.35 - 0.5), 0, 0])(k)}
           for k, p in enumerate(PLATES)}
    out["head"] = {"rotation": lambda t: [-3 * sn(L, t, -0.5), 0, 0]}
    out["antenna_l"] = {"rotation": lambda t: [0, 2.5 * sn(L, t, -0.9), 0]}
    out["antenna_r"] = {"rotation": lambda t: [0, -2.5 * sn(L, t, -1.3), 0]}
    out["antenna_r_tip"] = {"rotation": lambda t: [0, 14 * bump(3.0, 0.12)(t) - 9 * bump(3.24, 0.12)(t), 0]}
    out["antenna_l_tip"] = {"rotation": lambda t: [0, -8 * bump(3.45, 0.13)(t), 0]}
    for s, sx in (("l", -1), ("r", 1)):
        out[f"mandible_{s}"] = {"rotation": (lambda sx: lambda t: [0, sx * 15 * (bump(3.1, 0.1)(t) + bump(3.4, 0.1)(t) + 0.7 * bump(3.65, 0.1)(t)), 0])(sx)}
    return out


def sprawl(k, w):
    """The feet slid out from under it (w 0..1) as it lies down; bone x is geo x negated."""
    return np.array([(-1.3 if LEG_IDS[k][1] == "l" else 1.3) * w, 0.42 * w, (LEG_IDS[k][0] - 1) * 0.7 * w])


doze_pose = fold(held(DOZE), breathing(L))
clips["doze"] = mood(L, doze_pose, 50, gap=lambda t: 0.0, off=lambda k, t: sprawl(k, 1), loop=True)
DOZE0 = first_keys(clips["doze"])
DOZE_AT0 = {b: {c: list(fn(0.0)) for c, fn in ch.items()} for b, ch in fold(held(DOZE), breathing(5.0)).items()}


def between(a, b, w):
    """Pose a to pose b, each bone by its own weight w(bone, t)."""
    out = {}
    for bone in set(a) | set(b):
        for c in UNIT:
            if c in a.get(bone, {}) or c in b.get(bone, {}):
                va, vb = a.get(bone, {}).get(c, UNIT[c]), b.get(bone, {}).get(c, UNIT[c])
                out.setdefault(bone, {})[c] = (lambda va, vb, bone: lambda t: [x + (y - x) * w(bone, t) for x, y in zip(va, vb)])(va, vb, bone)
    return out


# Doze in (1.8 s): it shuffles its weight round (two steps a side, the tail wagging), gapes and stretches its feelers,
# then lets itself down back end first, bounces a hair on its belly, and the feelers sink last.
L = 1.8
LAG = {"root": 0.0, "body": 0.0, "tail": 0.0, "plate_6": 0.02, "plate_5": 0.04, "plate_4": 0.06, "plate_3": 0.08, "plate_2": 0.1,
       "plate_1": 0.13, "plate_0": 0.16, "head": 0.2, "antenna_l": 0.24, "antenna_r": 0.3, "antenna_l_tip": 0.32, "antenna_r_tip": 0.38, "eye_left": 0.28, "eye_right": 0.2}
down = lambda b, t: seg(t, 0.85 + LAG.get(b, 0.1), 1.35 + LAG.get(b, 0.1)) + (0.1 * bump(1.42, 0.12)(t) if b == "root" else 0)
shuffle = lambda t: math.sin(TAU * t / 0.42) * env(0.86, 0.15, 0.3)(t)
yawn = bump(0.82, 0.32)
ex = {
    "body": {"rotation": lambda t: [0, 8 * shuffle(t), -3 * shuffle(t - 0.05)], "position": lambda t: [0.7 * shuffle(t), 0, 0]},
    "plate_1": {"rotation": lambda t: [-4 * yawn(t), 4 * shuffle(t - 0.05), 0]},
    "plate_0": {"rotation": lambda t: [-6 * yawn(t), 4 * shuffle(t - 0.08), 0]},
    "head": {"rotation": lambda t: [-13 * yawn(t), 4 * shuffle(t - 0.1), 0]},
    "tail": {"rotation": lambda t: [-6 * yawn(t), -9 * shuffle(t - 0.09), 0]},
    "mandible_l": {"rotation": lambda t: [0, -30 * yawn(t), 0]}, "mandible_r": {"rotation": lambda t: [0, 30 * yawn(t), 0]},
    "antenna_l": {"rotation": lambda t: [-24 * yawn(t), -14 * yawn(t), 0]}, "antenna_r": {"rotation": lambda t: [-24 * yawn(t - 0.05), 14 * yawn(t - 0.05), 0]},
    "antenna_l_tip": {"rotation": lambda t: [-22 * yawn(t - 0.08), 0, 0]}, "antenna_r_tip": {"rotation": lambda t: [-22 * yawn(t - 0.13), 0, 0]},
}
ex.update(eyes(lambda t: 0.95 * bump(0.84, 0.24)(t) + 0.4 * bump(0.36, 0.16)(t)))   # heavy already as it shuffles, screwed up in the yawn


def shuffle_off(k, t):
    i, s = LEG_IDS[k]
    j = (i + (s == "r")) % 2      # one tripod, then the other
    return (0, 0.9 * (win(t, 0.06 + 0.21 * j, 0.26 + 0.21 * j) + win(t, 0.48 + 0.21 * j, 0.68 + 0.21 * j)), 0)


clips["doze_in"] = mood(L, fold(between(IDLE0, DOZE_AT0, down), ex), 60, gap=lambda t: 0.35 * (1 - seg(t, 0.85, 1.35)),
                        off=lambda k, t: np.array(shuffle_off(k, t)) + sprawl(k, seg(t, 0.9, 1.4)),
                        loop="hold", cyclic=False, end=DOZE0)

# Wake (1.3 s): a start (it pops up off its belly, feelers snapping forward), a stretch bowed low in front with the tail up,
# and a shake that runs down the plates and flicks out at the uropods.
L = 1.3
RISE = {"antenna_l": 0.0, "antenna_r": 0.01, "antenna_l_tip": 0.03, "antenna_r_tip": 0.04}
up = lambda b, t: 1 - seg(t, 0.02 + RISE.get(b, 0.02), 0.14 + RISE.get(b, 0.02))
jolt, bow, shake = bump(0.12, 0.12), bump(0.5, 0.27), lambda t, k: 1.7 * math.sin(TAU * t / 0.12 - k * 0.7) * bump(0.9 + 0.02 * k, 0.24)(t)
ex = {"root": {"position": lambda t: [0, 3.0 * jolt(t), 0]},
      "head": {"rotation": lambda t: [-14 * jolt(t) - 17 * bow(t), 9 * shake(t, 0), 5 * shake(t, 0)]},
      "body": {"rotation": lambda t: [8 * bow(t), 0, 0], "position": lambda t: [0, 0, 1.3 * bow(t)]},
      "tail": {"rotation": lambda t: [22 * bow(t), 9 * shake(t, 7), 0]}}
for k, p in enumerate(PLATES):
    ex[p] = {"rotation": (lambda k: lambda t: [(-2.5 if k < MID else -2 if k > MID else 0) * bow(t), 2 * shake(t, k), 3.2 * shake(t, k) if k == MID else 0.8 * shake(t, k)])(k),
             "scale": (lambda k: lambda t: [1, 1 + 0.12 * bump(0.1 + 0.015 * k, 0.1)(t), 1])(k)}
for s, sx in (("l", -1), ("r", 1)):
    ex[f"antenna_{s}"] = {"rotation": (lambda sx, d: lambda t: [-26 * jolt(t) + 20 * bow(t) + 9 * shake(t, 1 + d), sx * 14 * bow(t), 0])(sx, sx)}
    ex[f"antenna_{s}_tip"] = {"rotation": (lambda sx, d: lambda t: [-20 * bump(0.17, 0.13)(t) - 16 * bump(0.58, 0.24)(t) + 15 * shake(t, 3 + d), 0, 0])(sx, sx)}
    ex[f"uropod_{s}"] = {"rotation": (lambda sx: lambda t: [0, -sx * 22 * (bump(0.16, 0.12)(t) + bump(1.08, 0.1)(t)), 0])(sx)}
    ex[f"mandible_{s}"] = {"rotation": (lambda sx: lambda t: [0, sx * 24 * bow(t), 0])(sx)}
ex.update(eyes(lambda t: 0.75 * bow(t) + 0.95 * bump(0.93, 0.2)(t), lambda t: 0.9 * bump(0.2, 0.14)(t)))
clips["wake"] = mood(L, fold(between(IDLE0, DOZE_AT0, up), ex), 65, gap=lambda t: 0.35 * seg(t, 0.0, 0.12), cyclic=False, start=DOZE0,
                     off=lambda k, t: np.array([0, 2.2 * jolt(t), 0]) + sprawl(k, 1 - seg(t, 0.03, 0.2)))

# Perk (0.6 s): the feelers whip up and spread, the front jerks up off its forelegs' knees, everything stops dead but the
# feeler tips, and it eases back.
L = 0.6
snap = lambda t: seg(t, 0.0, 0.07) * (1 - seg(t, 0.36, 0.6)) + 0.28 * bump(0.085, 0.045)(t)
late = lambda t: seg(t, 0.03, 0.11) * (1 - seg(t, 0.4, 0.6)) + 0.35 * bump(0.13, 0.05)(t)
quiver = lambda t, p: math.sin(TAU * t / 0.07 + p) * bump(0.26, 0.16)(t)
ex = {"root": {"position": lambda t: [0, 0.35 * snap(t), 0]},
      "plate_2": {"rotation": lambda t: [-3 * snap(t), 0, 0]}, "plate_1": {"rotation": lambda t: [-5 * snap(t), 0, 0]},
      "plate_0": {"rotation": lambda t: [-6 * snap(t), 3 * snap(t), 0]},
      "head": {"rotation": lambda t: [-9 * snap(t), 9 * snap(t), -5 * snap(t)]},
      "antenna_l": {"rotation": lambda t: [-34 * snap(t), -12 * snap(t), 0]}, "antenna_r": {"rotation": lambda t: [-26 * snap(t - 0.01), 20 * snap(t - 0.01), 0]},
      "antenna_l_tip": {"rotation": lambda t: [-20 * late(t) + 5 * quiver(t, 0), 0, 0]}, "antenna_r_tip": {"rotation": lambda t: [-16 * late(t) + 5 * quiver(t, 2), 0, 0]},
      "tail": {"rotation": lambda t: [-7 * late(t), 0, 0]},
      "uropod_l": {"rotation": lambda t: [0, 16 * late(t), 0]}, "uropod_r": {"rotation": lambda t: [0, -16 * late(t), 0]},
      "mandible_l": {"rotation": lambda t: [0, -12 * snap(t), 0]}, "mandible_r": {"rotation": lambda t: [0, 12 * snap(t), 0]}}
ex.update(eyes(lambda t: 0.0, snap))
clips["perk"] = mood(L, fold(held(IDLE0), ex), 36)

# Look up (2.5 s): its back end sinks, the front bends up until its eyes find the sky, and it follows something across it
# from one side to the other, both feelers trained on it, before it settles back onto its feet.
L = 2.5
w = lambda t: seg(t, 0.05, 0.5) * (1 - seg(t, 1.95, 2.42)) + 0.08 * bump(0.55, 0.15)(t)
track = lambda t: (18 * seg(t, 0.25, 0.6) - 36 * seg(t, 0.8, 1.85)) * (1 - seg(t, 1.95, 2.4))
ex = {"root": {"position": lambda t: [0, -0.5 * w(t), 0]},
      "body": {"rotation": lambda t: [-3.5 * w(t), 0, -0.12 * track(t)]},
      "plate_2": {"rotation": lambda t: [-6 * w(t), 0.12 * track(t - 0.1), 0]}, "plate_1": {"rotation": lambda t: [-9 * w(t - 0.03), 0.25 * track(t - 0.07), 0]},
      "plate_0": {"rotation": lambda t: [-10 * w(t - 0.05), 0.35 * track(t - 0.04), 0]},
      "head": {"rotation": lambda t: [-27 * w(t - 0.07), 0.8 * track(t), -0.35 * track(t)]},
      "plate_5": {"rotation": lambda t: [2.5 * w(t), 0, 0]}, "plate_6": {"rotation": lambda t: [3 * w(t), 0, 0]},
      "tail": {"rotation": lambda t: [5 * w(t), -0.4 * track(t - 0.12), 0]},
      "antenna_l": {"rotation": lambda t: [-14 * w(t - 0.1) + 3 * sn(0.5, t) * w(t), 0.5 * track(t - 0.1), 0]},
      "antenna_r": {"rotation": lambda t: [-14 * w(t - 0.15) + 3 * sn(0.45, t) * w(t), 0.5 * track(t - 0.14), 0]},
      "antenna_l_tip": {"rotation": lambda t: [-16 * w(t - 0.16) + 5 * sn(0.5, t, -0.8) * w(t), 0.4 * track(t - 0.18), 0]},
      "antenna_r_tip": {"rotation": lambda t: [-16 * w(t - 0.2) + 5 * sn(0.45, t, -0.8) * w(t), 0.4 * track(t - 0.22), 0]},
      "mandible_l": {"rotation": lambda t: [0, -9 * w(t), 0]}, "mandible_r": {"rotation": lambda t: [0, 9 * w(t), 0]}}
ex.update(eyes(lambda t: 0.95 * bump(1.32, 0.08)(t), lambda t: 0.8 * w(t)))
clips["look_up"] = mood(L, fold(held(IDLE0), ex), 60)

# Greet (1.2 s): two of a kind meet feeler to feeler: it draws back, leans in, and drums both feelers down on the other's
# in turn (left, right, both), a foreleg raised, then wags its tail end.
L = 1.2
back, lean = bump(0.12, 0.13), lambda t: seg(t, 0.14, 0.32) * (1 - seg(t, 0.8, 1.05))
tapl = lambda t: bump(0.34, 0.1)(t) + bump(0.72, 0.11)(t)
tapr = lambda t: bump(0.52, 0.1)(t) + bump(0.74, 0.11)(t)
wag = lambda t: math.sin(TAU * (t - 0.75) / 0.17) * bump(0.95, 0.2)(t)
ex = {"root": {"position": lambda t: [0, 0.5 * lean(t), 0.9 * back(t) - 1.5 * lean(t)]},
      "body": {"rotation": lambda t: [4 * back(t) - 5 * lean(t), 4 * wag(t), 0]},
      "plate_1": {"rotation": lambda t: [-5 * lean(t), 0, 0]}, "plate_0": {"rotation": lambda t: [-5 * lean(t), 0, 0]},
      "head": {"rotation": lambda t: [8 * back(t) - 5 * lean(t) + 7 * (tapl(t) + tapr(t)), 5 * tapl(t) - 5 * tapr(t), 0]},
      "tail": {"rotation": lambda t: [-10 * bump(0.92, 0.25)(t), 15 * wag(t - 0.03), 0]},
      "antenna_l": {"rotation": lambda t: [-26 * back(t) - 22 * lean(t) + 44 * tapl(t), 7 * lean(t), 0]},
      "antenna_r": {"rotation": lambda t: [-26 * back(t) - 22 * lean(t) + 44 * tapr(t), -7 * lean(t), 0]},
      "antenna_l_tip": {"rotation": lambda t: [-16 * lean(t) + 26 * tapl(t - 0.05), 0, 0]},
      "antenna_r_tip": {"rotation": lambda t: [-16 * lean(t) + 26 * tapr(t - 0.05), 0, 0]},
      "uropod_l": {"rotation": lambda t: [0, 14 * wag(t - 0.06), 0]}, "uropod_r": {"rotation": lambda t: [0, 14 * wag(t - 0.06), 0]},
      "mandible_l": {"rotation": lambda t: [0, -14 * (tapl(t) + tapr(t)), 0]}, "mandible_r": {"rotation": lambda t: [0, 14 * (tapl(t) + tapr(t)), 0]}}
ex.update(eyes(lambda t: 0.7 * tapl(t) + 0.7 * tapr(t)))
paw = lambda t: seg(t, 0.2, 0.32) * (1 - seg(t, 0.78, 0.92))
clips["greet"] = mood(L, fold(held(IDLE0), ex), 60, off=lambda k, t: (0, (1.5 + 0.5 * math.sin(TAU * t / 0.2)) * paw(t), -1.4 * paw(t)) if LEG_IDS[k] == (0, "l") else (0, 0, 0))

# Play (2 s): it wiggles its tail end, springs, balls up in the air and turns right over, opens to land in a heap on its
# belly, bounces up and shakes itself. Both sides land where they started.
L = 2.0
T0, T1 = 0.46, 1.06                       # off the ground, down again
air = lambda t: max(0.0, min(1.0, (t - T0) / (T1 - T0)))
hop = lambda t: 11 * 4 * air(t) * (1 - air(t))
crouch, squash = bump(0.36, 0.16), bump(T1 + 0.06, 0.12)
ball = lambda t: seg(t, T0 - 0.02, T0 + 0.17) * (1 - seg(t, T1 - 0.2, T1 - 0.01))
tuck = lambda t: seg(t, T0, T0 + 0.12) * (1 - seg(t, T1 - 0.17, T1 - 0.02))
wig = lambda t: math.sin(TAU * t / 0.16) * bump(0.2, 0.2)(t)
bounce = lambda t: 2.6 * max(0.0, math.sin(math.pi * (t - T1 - 0.16) / 0.24)) if T1 + 0.16 < t < T1 + 0.4 else 0.0
shiver = lambda t, k: math.sin(TAU * t / 0.12 - k * 0.7) * bump(1.62 + 0.02 * k, 0.24)(t)
ex = {"root": {"position": lambda t: [0, -0.7 * crouch(t) - 1.0 * squash(t), 0.8 * crouch(t)]},
      "body": {"rotation": lambda t: [-4 * crouch(t), 7 * wig(t), 0]},
      "tail": {"rotation": lambda t: [-10 * crouch(t), 14 * wig(t - 0.04) + 11 * shiver(t, 7), 0]},
      "head": {"rotation": lambda t: [-8 * bump(1.33, 0.14)(t), 9 * shiver(t, 0), 5 * shiver(t, 0)]}}
for k, p in enumerate(PLATES):
    ex[p] = {"scale": (lambda k: lambda t: [1 + 0.1 * bump(T1 + 0.05 + 0.01 * k, 0.1)(t), 1 - 0.26 * bump(T1 + 0.05 + 0.01 * k, 0.1)(t) - 0.12 * crouch(t) + 0.12 * bump(1.3, 0.1)(t), 1])(k),
             "rotation": (lambda k: lambda t: [0, 1.6 * shiver(t, k), 3 * shiver(t, k) if k == MID else 0.6 * shiver(t, k)])(k)}
for s, sx in (("l", -1), ("r", 1)):
    ex[f"antenna_{s}"] = {"rotation": (lambda sx: lambda t: [12 * crouch(t) + 12 * bump(T1 + 0.08, 0.13)(t) - 22 * bump(1.34, 0.16)(t) + 9 * shiver(t, 1 + sx), 0, 0])(sx)}
    ex[f"antenna_{s}_tip"] = {"rotation": (lambda sx: lambda t: [18 * bump(0.44, 0.15)(t) + 26 * bump(T1 + 0.15, 0.14)(t) - 22 * bump(1.42, 0.16)(t) + 14 * shiver(t, 3 + sx), 0, 0])(sx)}
    ex[f"uropod_{s}"] = {"rotation": (lambda sx: lambda t: [0, -sx * 20 * (bump(T1 + 0.08, 0.14)(t) + bump(1.8, 0.12)(t)), 0])(sx)}
ex.update(eyes(lambda t: 0.9 * bump(T1 + 0.08, 0.16)(t) + 0.9 * bump(1.66, 0.22)(t), lambda t: 0.7 * crouch(t)))
CURLED = {b: {"rotation": list(v[0]), "scale": list(v[2])} for b, v in curl_pose(1, 1, 1, 1).items() if not b.startswith(("leg_", "shin_"))}
stand = between(IDLE0, {**{b: {"rotation": ch["rotation"]} for b, ch in IDLE0.items() if "rotation" in ch}, **CURLED}, lambda b, t: ball(t))
play_pose = fold(stand, ex)
steps = 100
clip = mood(L, play_pose, steps, gap=lambda t: 0.35 - 0.3 * squash(t),
            free=lambda k, t: (tuck(t), (0, 70 * (1 if LEG_IDS[k][1] == "l" else -1), 80 * (1 if LEG_IDS[k][1] == "l" else -1))))
# the turn itself: the root pitches a whole turn about the ball's middle while it rises and falls
base_root = clip["bones"]["root"]["position"]
rows_r, rows_p = {}, {}
for key, f in base_root.items():
    t = float(key)
    a = -360.0 * seg(t, T0 + 0.03, T1 - 0.05)
    p = f["post"]["vector"]
    c = shell_low(rig.matrices({}, 0, overrides(play_pose, t)))[1] - np.array(play_pose["root"]["position"](t))
    q = rig.local("root", (a, 0, 0), (0, 0, 0), (1, 1, 1)) @ np.array([*c, 1.0])
    rows_p[key] = {"post": {"vector": [round(p[0], 3), round(p[1] + hop(t) + bounce(t) + (c[1] - q[1]) - 0.0, 3), round(p[2] + (c[2] - q[2]), 3)]}, "lerp_mode": "catmullrom"}
    rows_r[key] = {"post": {"vector": [round(a, 3), 0, 0]}, "lerp_mode": "catmullrom"}
# the turn is whole by T1: snap back to 0 there (the same pose), so what plays next has no turn to blend out of
flat = lambda v: {"post": {"vector": v}, "lerp_mode": "linear"}
rows_r = {k: f for k, f in rows_r.items() if float(k) < T1 - 0.02}
rows_r.update({"%.4f" % (T1 - 0.02): flat([-360, 0, 0]), "%.4f" % (T1 - 0.0199): flat([0, 0, 0]), "%.4f" % L: flat([0, 0, 0])})
clip["bones"]["root"] = {"rotation": rows_r, "position": rows_p}
clips["play"] = clip

write(M, clips)

# ------------------------------------------------------------------ checks
rig = Rig(M)
for name, L, S, D in (("walk", WALK_L, WALK_S, WALK_D), ("run", RUN_L, RUN_S, RUN_D)):
    print("%s: %.2f blocks/s at speed 1" % (name, S / 16 / (D * L)))
    worst = rig.foot_report(name, FEET, S / (D * L))
    print("  worst slip %.2f px" % worst)
for name in ("idle", "idle_groom", "idle_ripple", "idle_sniff"):
    ln, tr = rig.clip(name)
    drift = 0.0
    for f in FEET:
        ys = []
        p0 = None
        for i in range(41):
            m = rig.matrices(tr, ln * i / 40)
            p = (m[f] @ rig.tip(f))[:3]
            if p[1] < 0.1:
                p0 = p if p0 is None else p0
                drift = max(drift, float(np.linalg.norm((p - p0)[[0, 2]])))
    print("%s: planted feet drift at most %.2f px" % (name, drift))
