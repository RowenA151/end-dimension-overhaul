#!/usr/bin/env python3
"""The Stilled's clips, on stilled.py's rig.

Personality: weight. An Enderman hovers; this one is held down. It stands bowed under a load whether it has one or not,
moves from the shoulders, plants each foot flat and lets the body catch up. Nothing about it is quick until one of
its own is struck: then its head snaps up and it comes at a trudge that doesn't stop. Free, it straightens, slowly, and looks at
its own hands.

Base: idle, idle_load, idle_shift, idle_hands, idle_up (it looks up, as if something were there), walk, walk_load, run,
free_idle, free_walk, death. Actions: lift, lay (a purpur block put in its place), called, freed, shove_windup, shove,
shove_miss, slam_windup, slam, slam_miss, hurt.
Usage: python3 scripts/models/stilled_anims.py   (after stilled.py)
"""
import json
import math
import os

from animlib import ROOT, hand_over, write
from posekit import (TAU, arrive, check_loop, clip, foot_path, leg_ik, loop_noise, merge, pos, rot, scaled, settle, ss, sst, window)

M = "stilled"
SIDES = (("left", 1), ("right", -1))
HIP, L1, L2 = 11.0, 5.5, 5.5  # hip and leg above the ankle


def bowed(k=1.0):
    """Its stance under the load; k 0 is upright (free)."""
    p = {}
    rot(p, "torso", 9 * k)
    rot(p, "chest", 13 * k)
    rot(p, "neck", 10 * k + 2)
    rot(p, "head", -17 * k - 2)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -20 * k - 2, 0, -5 * sg)
        rot(p, "forearm_" + s, -16 * k - 6, 0, 2 * sg)
        rot(p, "hand_" + s, 8 * k, 0, 0)
    rot(p, "chain_1", -20 * k)
    rot(p, "rag_front", -9 * k)
    return p


def legs(p, drop, feet=None, sway=0.0, pitch=0.0):
    """Lowers the hips by `drop` px (sway px to its left) and keeps both feet where `feet` says ({side: (fwd, up)})."""
    pos(p, "pelvis", sway, -drop, 0)
    if pitch:
        rot(p, "pelvis", pitch)
    for s, sg in SIDES:
        f, up = (feet or {}).get(s, (0.0, 0.0))
        th, sh = leg_ik(f, up, HIP - drop, L1, L2)
        lean = math.degrees(math.atan2(sway, HIP - drop))
        rot(p, "thigh_" + s, th - pitch, 0, lean)
        rot(p, "shin_" + s, sh)
        rot(p, "foot_" + s, -(th + sh), 0, -lean)
    return p


REST_FEET = {"left": (1.4, 0), "right": (-1.2, 0)}


def hold(p, k=1.0):
    """Both arms round the block before its chest."""
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -34 * k, 0, 13 * sg * k)
        rot(p, "forearm_" + s, -20 * k, 0, 12 * sg * k)
        rot(p, "hand_" + s, -10 * k, 0, 6 * sg * k)
    rot(p, "chest", -9 * k)
    rot(p, "head", 5 * k)
    return p


def breath(t, L, k=1.0):
    p = {}
    b = math.sin(TAU * t / L)
    rot(p, "chest", 2.6 * b * k)
    rot(p, "neck", -1.2 * b * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 2.2 * math.sin(TAU * t / L - 0.5) * k, 0, -2.4 * b * sg * k)
    pos(p, "head", 0, 0.35 * b * k, 0)
    rot(p, "chain_1", -2.6 * b * k, 0, 2.5 * math.sin(TAU * t / L + 0.8) * k)
    rot(p, "chain_2", 0, 0, 3.5 * math.sin(TAU * t / L + 0.3) * k)
    return p


def idle(t, L=6.0, k=1.0, load=False):
    """Bowed, breathing hard; twice a cycle the weight goes over to the other foot and the shoulders follow late."""
    p = merge(bowed(k), breath(t, 3.0))
    side = math.sin(TAU * t / L)
    late = math.sin(TAU * t / L - 0.7)
    legs(p, 0.9, REST_FEET, 0.9 * side)
    rot(p, "torso", 0, 0, 2.2 * side)
    rot(p, "chest", 0, 3 * late, -2.5 * late)
    rot(p, "head", 2 * math.sin(TAU * 2 * t / L), 6 * math.sin(TAU * t / L + 1.2), 2.5 * late)
    if load:
        hold(p)
    return p


def idle_shift(t):
    """The straps bite: it heaves the hod higher with a jolt of both shoulders, and sets itself again."""
    p = idle(0)
    d = window(t, 0.3, 0.9, 1.1, 1.25)
    up = arrive(t, 1.1, 1.3, 0.35, 2.4, 5) * (1 - ss(2.2, 3.0, t))
    legs(p, 1.6 * d - 0.5 * up, None)
    rot(p, "torso", 8 * d - 5 * up)
    rot(p, "chest", 7 * d - 9 * up)
    rot(p, "head", 5 * d + 3 * up)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 14 * d - 16 * up, 0, -8 * up * sg)
        rot(p, "forearm_" + s, -34 * up)
    j = settle(t, 1.3, 1.0, 3.2, 4)
    pos(p, "hod", 0, 1.1 * up + 0.6 * j, 0)
    rot(p, "hod", 5 * j)
    rot(p, "chain_1", 16 * j)
    rot(p, "chain_2", 22 * j)
    return fixlegs(p)


def fixlegs(p):
    """legs() was put on top of a pose that had legs already: solve them once more from the hips' final height."""
    drop = -p["pelvis"]["position"][1]
    sway = p["pelvis"]["position"][0]
    for s, _ in SIDES:
        for b in ("thigh_", "shin_", "foot_"):
            p.pop(b + s, None)
    p.pop("pelvis")
    return legs(p, min(drop, 5.5), REST_FEET, sway)


def idle_hands(t):
    """It brings one great pale hand up, turns it over, and looks at it; the fingers work once; it lets it drop."""
    p = idle(0)
    k = sst(0.4, 1.4, t) * (1 - sst(3.8, 4.6, t))
    turn = sst(1.7, 2.4, t) * (1 - sst(3.8, 4.5, t))
    rot(p, "upper_arm_right", -26 * k, 0, 12 * -k)
    rot(p, "forearm_right", -66 * k, 0, -14 * k)
    rot(p, "hand_right", -12 * k + 14 * math.sin(TAU * 1.4 * (t - 2.5)) * window(t, 2.5, 2.7, 3.4, 3.7), 80 * turn, 0)
    rot(p, "head", 14 * k, 13 * k, 5 * k)
    rot(p, "neck", 4 * k, 5 * k)
    rot(p, "chest", 0, 4 * k)
    d = settle(t, 4.6, 1.0, 2.6, 5)
    rot(p, "forearm_right", 12 * d)
    return p


def idle_up(t):
    """Its head comes up, further than its stoop should let it, and stays: something it nearly remembers. Then the
    weight has it again."""
    p = idle(0)
    k = sst(0.5, 2.0, t) * (1 - sst(4.4, 5.2, t))
    rot(p, "torso", -6 * k)
    rot(p, "chest", -12 * k)
    rot(p, "neck", -14 * k)
    rot(p, "head", -26 * k, 8 * math.sin(TAU * t / 4.0) * k, 6 * k)
    rot(p, "jaw", 9 * window(t, 2.2, 2.8, 3.6, 4.2))
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 14 * k, 0, -5 * sg * k)
        rot(p, "hand_" + s, -14 * k)
    rot(p, "head", 7 * settle(t, 5.2, 1.0, 2.2, 5))
    return p


def gait(t, L, step, stance, drop, lift, k, load=False, hurry=0.0):
    p = bowed(k)
    u = (t / L) % 1
    feet = {}
    for s, off in (("left", 0.0), ("right", 0.5)):
        f, up, _ = foot_path(u + off, step, stance, lift)
        feet[s] = (f, up)
    b = math.cos(TAU * 2 * (u - 0.08))  # low just after each foot lands
    sway = math.sin(TAU * (u + 0.08))
    legs(p, drop + 0.55 * b, feet, 0.8 * sway)
    c = math.cos(TAU * u)
    rot(p, "torso", 4 * hurry + 1.5 * b, 4 * c, 2.5 * sway)
    rot(p, "chest", 6 * hurry + 2.2 * math.cos(TAU * 2 * (u - 0.16)), 7 * c, -5.5 * sway)
    rot(p, "neck", -3 * math.cos(TAU * 2 * (u - 0.2)))
    rot(p, "head", -9 * hurry - 1.5 * b, -8 * c, 3.0 * sway)
    if load:
        hold(p)
        rot(p, "chest", 0, -4 * c, 1.5 * sway)
        for s, sg in SIDES:
            rot(p, "upper_arm_" + s, 2.0 * b)
    else:
        for s, sg in SIDES:
            w = math.cos(TAU * u + (0 if s == "left" else math.pi))
            wl = math.cos(TAU * u - 0.5 + (0 if s == "left" else math.pi))
            rot(p, "upper_arm_" + s, (22 + 10 * hurry) * w, 0, -3 * sg)
            rot(p, "forearm_" + s, -8 - 18 * hurry + 9 * wl)
            rot(p, "hand_" + s, 8 * math.cos(TAU * u - 0.9 + (0 if s == "left" else math.pi)))
    rot(p, "hod", 2.2 * math.cos(TAU * 2 * (u - 0.2)), 0, 2.0 * sway)
    for i, a in (("chain_1", 11), ("chain_2", 15)):
        rot(p, i, a * math.cos(TAU * 2 * (u - 0.24)) * (1 + 0.5 * hurry), 0, a * 0.9 * math.sin(TAU * (u - 0.12)))
    rot(p, "rag_front", -7 - 9 * abs(math.sin(TAU * u)))
    rot(p, "rag_back", 7 + 7 * abs(math.sin(TAU * u)))
    return p


# step px, stance share, seconds: StilledAnims' WALK and RUN speeds are step / (stance * length) / 16
WALK = dict(L=1.2, step=10.5, stance=0.62, drop=1.7, lift=2.2)
RUN = dict(L=0.68, step=11.5, stance=0.45, drop=2.0, lift=3.4)


def lift(t):
    """It squats to a block at its feet, gets its hands under it and comes up slowly with it."""
    p = bowed()
    d = sst(0.0, 0.5, t) * (1 - sst(0.75, 1.3, t))
    legs(p, 0.9 + 4.3 * d, REST_FEET)
    rot(p, "torso", 22 * d)
    rot(p, "chest", 16 * d)
    rot(p, "head", -14 * d)
    h = sst(0.35, 0.7, t)
    q = hold({}, h)
    for s, _ in SIDES:
        rot(q, "upper_arm_" + s, -26 * d)
        rot(q, "forearm_" + s, 14 * d)
    pos(q, "load", 0, -7 * d, 0)
    return merge(p, q)


def lay(t):
    """It reaches the block out, sets it against the wall, leans its weight on it until it holds, and takes its hands
    away as if it might fall. The block is placed at 0.7 s."""
    p = bowed()
    out = sst(0.05, 0.45, t) * (1 - sst(1.15, 1.7, t))
    press = window(t, 0.55, 0.7, 0.95, 1.15)
    legs(p, 0.9 + 1.0 * press, {"left": (1.4 + 2.2 * out, 0), "right": (-1.2 - 1.0 * out, 0)})
    rot(p, "torso", 7 * out + 7 * press)
    rot(p, "chest", 5 * press - 4 * out)
    rot(p, "head", -4 * out + 5 * press)
    q = hold({}, 1 - sst(1.0, 1.5, t))
    for s, sg in SIDES:
        rot(q, "upper_arm_" + s, -28 * out - 5 * press)
        rot(q, "forearm_" + s, 24 * out, 0, -4 * sg * out)
        rot(q, "hand_" + s, -40 * press)
    pos(q, "load", 0, 2.5 * out, -4.5 * out - 1.0 * press)
    return merge(p, q)


def called(t):
    """One of its own is struck: every part of it stops, and its head snaps up to them. The chain jumps. Then it leans into the going."""
    p = idle(0)
    k = arrive(t, 0.0, 0.12, 0.3, 4.0, 7.0) * (1 - sst(0.75, 1.0, t))
    rot(p, "torso", -7 * k)
    rot(p, "chest", -14 * k)
    rot(p, "neck", -8 * k)
    rot(p, "head", -9 * k)
    rot(p, "jaw", 14 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 18 * k, 0, -16 * sg * k)
        rot(p, "forearm_" + s, -18 * k)
        rot(p, "hand_" + s, 24 * k)
    j = settle(t, 0.05, 1.0, 3.5, 4.0)
    rot(p, "chain_1", 38 * j)
    rot(p, "chain_2", 46 * settle(t, 0.1, 1.0, 3.5, 4.0))
    return p


def freed(t):
    """The collar goes. For a while it stays bowed: nothing has told it to stop. Then it comes up, by stages, its back
    not used to it; it lifts both hands and looks at them, then at the sky."""
    up = 0.45 * arrive(t, 1.0, 1.7, 0.1, 1.5, 4) + 0.55 * arrive(t, 2.3, 3.2, 0.06, 1.2, 4)
    p = merge(bowed(1 - up), scaled(breath(t, 3.0), 1.0))
    legs(p, 0.9 - 0.5 * up, REST_FEET)
    j = settle(t, 0.05, 1.0, 3.0, 4.0)
    rot(p, "head", 10 * j)
    rot(p, "chest", -6 * j)
    h = sst(1.5, 2.4, t) * (1 - sst(4.0, 4.7, t))
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -36 * h, 0, 5 * sg * h)
        rot(p, "forearm_" + s, -50 * h, 0, 10 * sg * h)
        rot(p, "hand_" + s, -8 * h, 70 * sg * h, 0)
    rot(p, "head", 20 * h - 24 * window(t, 3.9, 4.5, 5.2, 5.8), 0, 0)
    rot(p, "neck", 6 * h - 8 * window(t, 3.9, 4.5, 5.2, 5.8))
    fade = sst(5.3, 6.0, t)
    return merge(scaled(p, 1 - fade), scaled(idle(0, k=FREE), fade)) if fade else p


FREE = 0.3


def shove_windup(t):
    """Both forearms drawn back to its ribs, weight on the back foot."""
    k = arrive(t, 0.0, 0.32, 0.08, 2.0, 5)
    p = bowed(1 - 0.3 * k)
    legs(p, 0.9 + 1.2 * k, {"left": (1.4 + 2.0 * k, 0), "right": (-1.2 - 2.6 * k, 0)})
    rot(p, "torso", -9 * k)
    rot(p, "chest", -8 * k)
    rot(p, "head", 9 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 34 * k, 0, -14 * sg * k)
        rot(p, "forearm_" + s, -78 * k)
        rot(p, "hand_" + s, -30 * k)
    return merge(p, tremble(t, k))


def tremble(t, k, a=1.0):
    p = {}
    rot(p, "chest", 0.8 * a * k * math.sin(TAU * 9 * t), 0, 0.6 * a * k * math.sin(TAU * 7 * t))
    return p


def shove(t):
    """Out with both hands (lands at 0.15 s), its whole weight behind them, then back under itself."""
    w = shove_windup(0.45)
    k = sst(0.0, 0.14, t)
    back = sst(0.35, 0.75, t)
    hit = bowed(0.75)
    legs(hit, 2.0, {"left": (4.2, 0), "right": (-3.8, 0)})
    rot(hit, "torso", 14)
    rot(hit, "chest", 7)
    rot(hit, "head", -12)
    for s, sg in SIDES:
        rot(hit, "upper_arm_" + s, -62, 0, 9 * sg)
        rot(hit, "forearm_" + s, 12)
        rot(hit, "hand_" + s, -46)
    p = merge(w, hit, weights=[1 - k, k])
    rot(p, "chest", 7 * settle(t, 0.15, 1.0, 5.0, 8.0))
    return merge(p, idle(0), weights=[1 - back, back]) if back else p


def slam_windup(t):
    """Both fists go up over its head, slowly, and it leans back under them: this is the one to step away from."""
    k = arrive(t, 0.05, 0.6, 0.05, 1.6, 4)
    p = bowed(1 - 0.8 * k)
    legs(p, 0.9 + 0.5 * k, {"left": (1.4 + 1.5 * k, 0), "right": (-1.2 - 1.8 * k, 0)})
    rot(p, "torso", -10 * k)
    rot(p, "chest", -14 * k)
    rot(p, "head", 8 * k)
    rot(p, "jaw", 16 * k)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -150 * k, 0, 10 * sg * k)
        rot(p, "forearm_" + s, -26 * k, 0, 14 * sg * k)
        rot(p, "hand_" + s, -18 * k)
    rot(p, "chain_1", -30 * k)
    return merge(p, tremble(t, k, 1.6))


def slam(t):
    """Down (lands at 0.2 s): fists into the floor, the hod lurching up its back; it stays down a moment, then has to
    push itself up."""
    w = slam_windup(0.8)
    k = sst(0.02, 0.19, t) ** 1.3
    back = sst(0.65, 1.2, t)
    hit = bowed(1.0)
    legs(hit, 4.0, {"left": (3.6, 0), "right": (-3.2, 0)})
    rot(hit, "torso", 34)
    rot(hit, "chest", 20)
    rot(hit, "neck", -10)
    rot(hit, "head", -22)
    for s, sg in SIDES:
        rot(hit, "upper_arm_" + s, -28, 0, 9 * sg)
        rot(hit, "forearm_" + s, 6, 0, 4 * sg)
        rot(hit, "hand_" + s, 16)
    p = merge(w, hit, weights=[1 - k, k])
    j = settle(t, 0.2, 1.0, 4.5, 6.0)
    pos(p, "hod", 0, 2.2 * j, 0)
    rot(p, "chest", 5 * j)
    rot(p, "chain_1", 26 * j)
    rot(p, "chain_2", 34 * j)
    return merge(p, idle(0), weights=[1 - back, back]) if back else p


def miss(t, deep):
    """Nothing there: it goes past itself, catches its weight on one hand and stands open, breathing."""
    p = idle(0)
    k = arrive(t, 0.0, 0.2, 0.15, 2.2, 5) * (1 - sst(deep - 0.45, deep, t))
    legs(p, 2.4 * k, None)
    rot(p, "torso", 20 * k, -8 * k, 7 * k)
    rot(p, "chest", 14 * k, -12 * k, 0)
    rot(p, "head", -14 * k, 14 * k, 0)
    rot(p, "upper_arm_left", -24 * k, 0, -6 * k)
    rot(p, "forearm_left", 12 * k)
    rot(p, "upper_arm_right", 24 * k, 0, 20 * k)
    rot(p, "chest", 4 * math.sin(TAU * t / 0.6) * k)
    return fixlegs(p)


def hurt(t):
    """It takes a blow the way a wall does: a jolt, the head turned aside, and it is where it was."""
    p = {}
    h = settle(t, 0.0, 1.0, 2.6, 7.0)
    rot(p, "torso", -11 * h, 6 * h, 5 * h)
    rot(p, "chest", -8 * h)
    rot(p, "head", 13 * h, 15 * h)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 16 * h, 0, -12 * sg * h)
    rot(p, "chain_2", 40 * h)
    return p


def death(t):
    """The knees go first. It kneels, stays there bowed, as if still carrying; then it tips on its side and is still."""
    k = sst(0.0, 0.45, t)
    p = merge(bowed(1 - 0.2 * k))
    legs(p, 0.9 + 0.1 * k, None)
    for s, sg in SIDES:
        for b in ("thigh_", "shin_", "foot_"):
            p.pop(b + s)
        rot(p, "thigh_" + s, 8 * k, 0, 0)
        rot(p, "shin_" + s, 82 * k)
        rot(p, "foot_" + s, 20 * k)
    p["pelvis"]["position"] = [0, -4.6 * k - 0.4, 0]
    j = settle(t, 0.45, 1.0, 3.0, 5.0)
    rot(p, "torso", 14 * k + 7 * j)
    rot(p, "chest", 9 * k + 5 * j)
    rot(p, "head", 14 * k + 9 * settle(t, 0.5, 1.0, 2.5, 5.0))
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 6 * k, 0, -4 * sg * k)
        rot(p, "forearm_" + s, 8 * k)
    f = sst(1.2, 1.85, t) ** 1.7
    rot(p, "root", 0, 0, 86 * f - 3 * settle(t, 1.85, 1.0, 3.0, 6.0))
    pos(p, "root", 2.0 * f, 5.2 * f, 0)
    rot(p, "chain_1", 20 * j, 0, 40 * f)
    return p


def main():
    path = os.path.join(ROOT, M + ".animation.json")
    if not os.path.exists(path):
        with open(path, "w") as f:
            json.dump({"format_version": "1.8.0", "animations": {}, "geckolib_format_version": 2}, f)
    c = {}
    c["idle"] = clip(6.0, idle, fps=16)
    c["idle_shift"] = clip(3.4, idle_shift, loop=False, fps=20)
    c["idle_hands"] = clip(5.4, idle_hands, loop=False, fps=16)
    c["idle_up"] = clip(6.0, idle_up, loop=False, fps=16)
    hand_over(c)
    c["idle_load"] = clip(6.0, lambda t: idle(t, load=True), fps=16)
    c["free_idle"] = clip(6.0, lambda t: idle(t, k=FREE), fps=16)
    c["walk"] = clip(WALK["L"], lambda t: gait(t, k=1.0, **WALK), steps=36)
    c["walk_load"] = clip(WALK["L"], lambda t: gait(t, k=1.0, load=True, **WALK), steps=36)
    c["free_walk"] = clip(WALK["L"], lambda t: gait(t, k=FREE, **WALK), steps=36)
    c["run"] = clip(RUN["L"], lambda t: gait(t, k=1.0, hurry=1.0, **RUN), steps=28)
    c["lift"] = clip(1.4, lift, loop=False, fps=24)
    c["lay"] = clip(1.8, lay, loop=False, fps=24)
    c["called"] = clip(1.0, called, loop=False, fps=30)
    c["freed"] = clip(6.0, freed, loop=False, fps=20)
    c["shove_windup"] = clip(2.0, shove_windup, loop="hold", fps=30)
    c["shove"] = clip(0.75, shove, loop=False, fps=40)
    c["shove_miss"] = clip(1.0, lambda t: miss(t, 1.0), loop=False, fps=24)
    c["slam_windup"] = clip(2.0, slam_windup, loop="hold", fps=30)
    c["slam"] = clip(1.2, slam, loop=False, fps=40)
    c["slam_miss"] = clip(1.6, lambda t: miss(t, 1.6), loop=False, fps=24)
    c["hurt"] = clip(0.5, hurt, loop=False, fps=40)
    c["death"] = clip(2.6, death, loop="hold", fps=24)
    for n, cl in c.items():
        check_loop(n, cl, tol=0.3)
    write(M, c)
    for n, g in (("WALK", WALK), ("RUN", RUN)):
        print(n, "%.3f blocks/s" % (g["step"] / (g["stance"] * g["L"]) / 16))


if __name__ == "__main__":
    main()
