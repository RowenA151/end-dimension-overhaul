#!/usr/bin/env python3
"""The Wick's clips, on wick.py's rig.

Personality: a servant that was never spoken to, and is glad of anyone. It is light on its feet where the Stilled is
heavy: small quick steps, head tilting, the lamp always held before it for someone else to see by. Caged, it stoops round
its own light as if to keep it from being seen. Free, it stands up out of itself, and looks back to see that you follow.

Base: idle, idle_tend (it lifts its lamp to a light that isn't there), idle_flame (it looks down through its own bars),
walk, free_idle, free_look (over its shoulder: are you coming?), free_walk, run, warn (at an edge: lamp held out over it,
the other arm barring the way), rest (sat down with the pole upright), cower, death. Actions: opened, bow, hurt.
Usage: python3 scripts/models/wick_anims.py   (after wick.py)
"""
import json
import math
import os

from animlib import ROOT, hand_over, write
from posekit import TAU, arrive, check_loop, clip, foot_path, leg_ik, loop_noise, merge, pos, rot, scl, settle, sst, window

M = "wick"
SIDES = (("left", 1), ("right", -1))
HIP, L1, L2 = 9.8, 5.0, 4.8  # hip and leg above the ankle


def get(p, bone, i=0):
    return p.get(bone, {}).get("rotation", [0, 0, 0])[i]


def lamp(p, up=36.0, swing=0.0, side=0.0, out=0.0):
    """Turns the pole in its hand so that it points `up` degrees over the level whatever the arm does, `out` degrees to
    its right; the lamp hangs straight down but for `swing` and `side`."""
    held = sum(get(p, b) for b in ("root", "pelvis", "spine", "chest", "upper_arm_right", "forearm_right", "hand_right"))
    rot(p, "pole", -up - held, out, 0)
    rot(p, "lamp_1", up + swing, 0, side)
    rot(p, "lamp_2", 0.7 * swing, 0, 0.7 * side)
    return p


def flicker(p, t, L, k=1.0, big=1.0):
    """Its flame: never still, and tall when it is glad."""
    a = loop_noise(t, L, 3, (3, 5, 8, 13))
    b = loop_noise(t, L, 7, (4, 7, 11, 17))
    s = 1 + 0.10 * a * k
    scl(p, "flame", big * (1 - 0.05 * a * k), big * s, big * (1 - 0.05 * a * k))
    pos(p, "flame_tip", 0.35 * b * k, 0.4 * a * k, 0)
    scl(p, "flame_tip", 1 - 0.12 * a * k, 1 + 0.3 * b * k, 1 - 0.12 * a * k)
    return p


def stance(k):
    """k 1: stooped round its cage. k 0: free, upright."""
    p = {}
    rot(p, "spine", 11 * k + 1)
    rot(p, "chest", 13 * k - 1)
    rot(p, "neck", 8 * k)
    rot(p, "head", -20 * k)
    rot(p, "upper_arm_right", -24 - 8 * k, 0, 6)
    rot(p, "forearm_right", -44 - 8 * k, -8, 0)
    rot(p, "upper_arm_left", -16 * k + 3, 0, -5 - 3 * k)
    rot(p, "forearm_left", -34 * k - 9, 16 * k, 0)     # one hand near the door of its cage
    rot(p, "rag_front", -9 * k)
    return p


def legs(p, drop, feet=None, sway=0.0):
    pos(p, "pelvis", sway, -drop, 0)
    for s, _ in SIDES:
        f, up = (feet or REST).get(s, (0.0, 0.0))
        th, sh = leg_ik(f, up, HIP - drop, L1, L2)
        lean = math.degrees(math.atan2(sway, HIP - drop))
        for b in ("thigh_", "shin_", "foot_"):
            p.pop(b + s, None)
        rot(p, "thigh_" + s, th, 0, lean)
        rot(p, "shin_" + s, sh)
        rot(p, "foot_" + s, -(th + sh), 0, -lean)
    return p


REST = {"left": (0.9, 0), "right": (-0.8, 0)}


def standing(t, L, k):
    p = stance(k)
    b, late = math.sin(TAU * 2 * t / L), math.sin(TAU * 2 * t / L - 0.8)
    side = math.sin(TAU * t / L)
    legs(p, 0.35 + 0.15 * b, None, 0.55 * side)
    rot(p, "chest", 2.2 * b, 2.5 * side, -1.8 * side)
    rot(p, "neck", -1.4 * late)
    rot(p, "head", 0, 9 * math.sin(TAU * t / L + 1.3), 7 * math.sin(TAU * t / L + 0.4))
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 2.4 * late, 0, -1.8 * b * sg)
    blink(p, t, 0.31 * L)
    return p


def blink(p, t, at):
    k = window(t, at, at + 0.07, at + 0.1, at + 0.2)
    for s, _ in SIDES:
        pos(p, "lid_" + s, 0, -1.3 * k, 0)
        scl(p, "lid_" + s, 1, 1 + 1.4 * k, 1)
    return p


def idle(t, L=6.0, k=1.0, raw=False):
    p = standing(t, L, k)
    if raw:
        return p
    flicker(p, t, L, big=0.82 if k > 0.5 else 1.12)
    return lamp(p, 30 - 0 * k + 2 * math.sin(TAU * t / L), 5 * math.sin(TAU * 2 * t / L - 0.6), 6 * math.sin(TAU * t / L - 0.5))


def fin(p, t, L, up=30.0, swing=0.0, side=0.0, big=0.82):
    """A one-off clip ends as it began: the flame's and the lamp's own motion laid on last."""
    flicker(p, t, L, big=big)
    return lamp(p, up, 5 * math.sin(TAU * 2 * t / 6 - 0.6) + swing, 6 * math.sin(TAU * t / 6 - 0.5) + side)


def idle_tend(t):
    """Up on its toes, lamp high, to a light that needs it; it waits for it to catch, and lets itself down."""
    p = idle(0, raw=True)
    k = sst(0.4, 1.3, t) * (1 - sst(3.6, 4.5, t))
    legs(p, 0.35 - 0.35 * k, {"left": (0.9 - 0.6 * k, 0.0), "right": (-0.8, 0)})
    rot(p, "spine", -10 * k)
    rot(p, "chest", -14 * k)
    rot(p, "head", -10 * k, -6 * k, -7 * k * math.sin(TAU * t / 2.2))
    rot(p, "upper_arm_right", -72 * k)
    rot(p, "forearm_right", 26 * k)
    rot(p, "upper_arm_left", 18 * k, 0, -14 * k)
    j = window(t, 1.9, 2.1, 2.9, 3.1) * math.sin(TAU * 2.2 * (t - 1.9))   # two small shakes: light, then
    return fin(p, t, 6.0, 30 + 28 * k + 5 * j, 16 * j + 18 * settle(t, 4.5, 1.0, 1.4, 1.6))


def idle_flame(t):
    """It bows its head right down to look through its own bars, one finger on the latch; the latch does not turn from in
    here."""
    p = idle(0, raw=True)
    k = sst(0.3, 1.2, t) * (1 - sst(4.2, 5.0, t))
    rot(p, "neck", 26 * k)
    rot(p, "head", 34 * k, 4 * k, 9 * k * math.sin(TAU * t / 5.6))
    rot(p, "upper_arm_left", -14 * k, 0, 6 * k)
    rot(p, "forearm_left", -52 * k, 26 * k, 0)
    tap = window(t, 1.8, 1.9, 1.95, 2.1) + window(t, 2.3, 2.4, 2.45, 2.6) + window(t, 3.3, 3.4, 3.5, 3.7)
    rot(p, "hand_left", -16 * tap)
    rot(p, "latch", 0, 0, 7 * tap)
    return fin(p, t, 6.0, 30 - 8 * k)


def free_look(t):
    """Are you coming? Round over its shoulder, the lamp lifted to see you by, and a small hop of the shoulders."""
    p = idle(0, k=0.0, raw=True)
    k = sst(0.2, 0.75, t) * (1 - sst(2.6, 3.2, t))
    rot(p, "spine", 0, -16 * k)
    rot(p, "chest", 0, -20 * k, 3 * k)
    rot(p, "neck", 0, -16 * k)
    rot(p, "head", 2 * k, -34 * k, 12 * k)
    hop = window(t, 1.3, 1.42, 1.46, 1.62) + window(t, 1.7, 1.82, 1.86, 2.05)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -7 * hop, 0, -5 * hop * sg)
    pos(p, "head", 0, 0.7 * hop, 0)
    rot(p, "upper_arm_right", -22 * k)
    return fin(p, t, 6.0, 30 + 16 * k, 12 * hop + 9 * settle(t, 3.2, 1.0, 1.4, 2.0), big=1.12 + 0.08 * k)


def gait(t, L, step, stance_share, drop, lift, k, hurry=0.0):
    p = stance(k)
    u = (t / L) % 1
    feet = {}
    for s, off in (("left", 0.0), ("right", 0.5)):
        f, up, _ = foot_path(u + off, step, stance_share, lift)
        feet[s] = (f, up)
    b = math.cos(TAU * 2 * (u - 0.08))
    sway, c = math.sin(TAU * (u + 0.08)), math.cos(TAU * u)
    legs(p, drop + 0.45 * b, feet, 0.45 * sway)
    rot(p, "spine", 5 * hurry + 1.0 * b, 5 * c, 2 * sway)
    rot(p, "chest", 6 * hurry + 1.6 * math.cos(TAU * 2 * (u - 0.16)), 5 * c, -4 * sway)
    rot(p, "head", -9 * hurry - 2.0 * math.cos(TAU * 2 * (u - 0.22)), -9 * c, 4 * sway)
    w = math.cos(TAU * u)
    rot(p, "upper_arm_left", (26 + 12 * hurry) * w * (1 - 0.45 * k), 0, -4)
    rot(p, "forearm_left", -10 - 26 * hurry + 9 * math.cos(TAU * u - 0.6))
    rot(p, "hand_left", 9 * math.cos(TAU * u - 1.0))
    rot(p, "upper_arm_right", 4 * b - 6 * hurry)
    rot(p, "rag_front", -8 - 9 * abs(math.sin(TAU * u)))
    rot(p, "rag_back", 8 + 8 * abs(math.sin(TAU * u)))
    flicker(p, t, L, 1.0, 0.82 if k > 0.5 else 1.1)
    rot(p, "flame", 7 + 8 * hurry)                       # it leans back from the way it goes
    return lamp(p, 30 + 6 * hurry + 1.5 * b, 11 * math.cos(TAU * 2 * (u - 0.26)) + 8 * hurry, 11 * math.sin(TAU * (u - 0.14)))


WALK = dict(L=0.95, step=9.0, stance_share=0.6, drop=0.9, lift=2.2)
RUN = dict(L=0.56, step=10.5, stance_share=0.44, drop=1.2, lift=3.2)


def warn(t, L=2.4):
    """The edge: lamp out over it, arm across your way, its weight on the back foot."""
    p = stance(0.0)
    b = math.sin(TAU * t / L)
    legs(p, 1.5 + 0.12 * b, {"left": (3.2, 0), "right": (-2.6, 0)})
    rot(p, "spine", -4, 14)
    rot(p, "chest", -3 + 2 * b, 12)
    rot(p, "neck", 0, -8)
    rot(p, "head", 6 + 5 * math.sin(TAU * 2 * t / L), -20 + 16 * b, 5 * b)
    rot(p, "upper_arm_right", -44)
    rot(p, "forearm_right", 24)
    rot(p, "upper_arm_left", -22, 0, -76 - 4 * b)
    rot(p, "forearm_left", 6, 0, 12)
    rot(p, "hand_left", -10 * b)
    flicker(p, t, L, 1.3, 1.15)
    return lamp(p, 8 + 4 * b, 16 * math.sin(TAU * t / L - 0.7), 7 * math.sin(TAU * t / L - 0.2))


def rest(t, L=6.0):
    """Sat on the ground, knees up, the pole stood beside it with the lamp over its head."""
    p = {}
    b = math.sin(TAU * 2 * t / L)
    pos(p, "pelvis", 0, -9.4, 0.6)
    rot(p, "pelvis", -8)
    for s, sg in SIDES:
        rot(p, "thigh_" + s, -96, 0, -7 * sg)
        rot(p, "shin_" + s, 88)
        rot(p, "foot_" + s, 16)
    rot(p, "spine", 10)
    rot(p, "chest", 6 + 2.4 * b)
    rot(p, "neck", 3 - 1.2 * b)
    rot(p, "head", -4, 13 * math.sin(TAU * t / L), 8 * math.sin(TAU * t / L + 0.9))
    rot(p, "upper_arm_left", -44 + 1.6 * b, 0, 8)
    rot(p, "forearm_left", -30, 22, 0)
    rot(p, "upper_arm_right", -36, 0, 12)
    rot(p, "forearm_right", -40)
    rot(p, "rag_front", -70)
    rot(p, "rag_back", 62)
    blink(p, t, 1.7)
    flicker(p, t, L, 1.0, 1.12)
    return lamp(p, 80, 3 * math.sin(TAU * 2 * t / L), 4 * math.sin(TAU * t / L))


def cower(t, L=1.6):
    """Folded over its own light, cap down, shaking."""
    p = stance(1.0)
    sh = math.sin(TAU * 8 * t / L)
    legs(p, 3.6, {"left": (1.0, 0), "right": (-1.0, 0)}, 0.2 * sh)
    rot(p, "spine", 22, 0, 1.2 * sh)
    rot(p, "chest", 16)
    rot(p, "neck", 16)
    rot(p, "head", 26, 2 * sh, 1.5 * sh)
    rot(p, "upper_arm_left", -30, 0, 10)
    rot(p, "forearm_left", -52, 20)
    for s, _ in SIDES:
        pos(p, "lid_" + s, 0, -1.0, 0)
        scl(p, "lid_" + s, 1, 2.0, 1)
    flicker(p, t, L, 1.8, 0.5)
    return lamp(p, 26 + 0.8 * sh, 7 * math.sin(TAU * 2 * t / L), 3 * sh)


def opened(t):
    """The latch turns, the door swings, hangs, and drops from its hinge (1.5 s). It looks down at the open bars, then
    up; the flame stands taller than it ever has, and it straightens, arms out, all the way to its toes."""
    k = 1 - sst(1.7, 2.7, t)
    p = idle(0, k=k, raw=True)
    rot(p, "latch", 0, 0, 90 * sst(0.0, 0.2, t))
    swing = arrive(t, 0.25, 0.75, 0.18, 1.8, 3.0)
    fall = sst(1.15, 1.5, t) ** 1.8
    rot(p, "door", 60 * fall, -128 * swing, 0)
    pos(p, "door", 1.5 * fall, -13.5 * fall, -1.0 * fall)
    down = sst(0.5, 0.95, t) * (1 - sst(1.6, 2.1, t))
    rot(p, "neck", 20 * down)
    rot(p, "head", 30 * down, 0, 6 * down)
    up = sst(1.9, 2.7, t) * (1 - sst(3.7, 4.5, t))
    legs(p, 0.35 - 0.35 * up, {"left": (0.9 - 0.5 * up, 0), "right": (-0.8 + 0.4 * up, 0)})
    rot(p, "spine", -8 * up)
    rot(p, "chest", -12 * up)
    rot(p, "head", -22 * up, 8 * math.sin(TAU * t / 1.8) * up)
    rot(p, "upper_arm_left", -30 * up, 0, -62 * up)
    rot(p, "forearm_left", 6 * up)
    rot(p, "hand_left", -20 * up)
    rot(p, "upper_arm_right", -26 * up, 0, 16 * up)
    big = 0.82 + 0.30 * sst(1.2, 2.4, t) + 0.35 * up
    return fin(p, t, 5.0, 30 + 26 * up, 14 * settle(t, 2.7, 1.0, 1.3, 1.4), big=big)


def bow(t):
    """Yes. A quick dip of cap and lamp together."""
    k = window(t, 0.0, 0.25, 0.42, 0.75)
    p = {}
    rot(p, "spine", 9 * k)
    rot(p, "chest", 12 * k)
    rot(p, "head", 16 * k, 0, 6 * k)
    rot(p, "pole", 10 * k)
    rot(p, "lamp_1", -31 * k + 12 * settle(t, 0.5, 1.0, 2.0, 4.0))
    scl(p, "flame", 1 + 0.12 * k, 1 + 0.25 * k, 1 + 0.12 * k)
    return p


def hurt(t):
    p = {}
    h = settle(t, 0.0, 1.0, 3.0, 7.5)
    rot(p, "spine", 14 * h, 8 * h)
    rot(p, "head", 18 * h, -12 * h, 9 * h)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -18 * h, 0, -16 * sg * h)
    rot(p, "lamp_1", 34 * h, 0, 18 * h)
    k = window(t, 0, 0.04, 0.12, 0.4)
    scl(p, "flame", 1 - 0.3 * k, 1 - 0.55 * k, 1 - 0.3 * k)
    return p


def death(t):
    """It gutters. It sits down where it is, sets its lamp on the ground before it, and the light goes out of its chest."""
    k = sst(0.0, 0.7, t)
    s0, r0 = idle(0, k=0.4, raw=True), rest(0)
    for q in (s0, r0):
        for b in ("pole", "lamp_1", "lamp_2", "flame", "flame_tip"):
            q.pop(b, None)
    p = merge(s0, r0, weights=[1 - k, k])
    d = sst(0.7, 1.5, t)
    rot(p, "chest", 14 * d)
    rot(p, "neck", 18 * d)
    rot(p, "head", 26 * d + 6 * settle(t, 1.5, 1.0, 2.0, 4.0), 0, 8 * d)
    rot(p, "upper_arm_right", 14 * d)
    for s, _ in SIDES:
        pos(p, "lid_" + s, 0, -1.3 * d, 0)
        scl(p, "lid_" + s, 1, 1 + 1.6 * d, 1)
    gut = 1 - 0.35 * window(t, 0.2, 0.3, 0.4, 0.6) - 0.5 * window(t, 0.9, 1.0, 1.05, 1.25)
    out = max(0.02, gut * (1 - sst(1.45, 2.0, t)))
    scl(p, "flame_tip", 1, max(0.05, out), 1)
    scl(p, "flame", out, out, out)
    lamp(p, 34 + 30 * k - 58 * d, 10 * settle(t, 1.5, 1.0, 1.6, 2.5), 0)
    return p


def main():
    path = os.path.join(ROOT, M + ".animation.json")
    if not os.path.exists(path):
        with open(path, "w") as f:
            json.dump({"format_version": "1.8.0", "animations": {}, "geckolib_format_version": 2}, f)
    c = {}
    c["idle"] = clip(6.0, idle, fps=16)
    c["idle_tend"] = clip(5.6, idle_tend, loop=False, fps=16)
    c["idle_flame"] = clip(5.6, idle_flame, loop=False, fps=16)
    hand_over(c)
    f = {"free_idle": clip(6.0, lambda t: idle(t, k=0.0), fps=16), "free_look": clip(3.8, free_look, loop=False, fps=18)}
    hand_over(f, main="free_idle")
    c.update(f)
    c["walk"] = clip(WALK["L"], lambda t: gait(t, k=1.0, **WALK), steps=30)
    c["free_walk"] = clip(WALK["L"], lambda t: gait(t, k=0.0, **WALK), steps=30)
    c["run"] = clip(RUN["L"], lambda t: gait(t, k=0.0, hurry=1.0, **RUN), steps=24)
    c["warn"] = clip(2.4, warn, fps=16)
    c["rest"] = clip(6.0, rest, fps=16)
    c["cower"] = clip(1.6, cower, fps=30)
    c["opened"] = clip(5.0, opened, loop=False, fps=20)
    c["bow"] = clip(1.2, bow, loop=False, fps=24)
    c["hurt"] = clip(0.5, hurt, loop=False, fps=40)
    c["death"] = clip(2.4, death, loop="hold", fps=24)
    for n, cl in c.items():
        check_loop(n, cl, tol=0.3)
    write(M, c)
    for n, g in (("WALK", WALK), ("RUN", RUN)):
        print(n, "%.3f blocks/s" % (g["step"] / (g["stance_share"] * g["L"]) / 16))


if __name__ == "__main__":
    main()
