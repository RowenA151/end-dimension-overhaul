#!/usr/bin/env python3
"""The Peeled's small moments: perk and look_up, over the first pose of its idle (moments.Moments). Its feet stay where
they stand.

Run after peeled_anims.py:  python3 scripts/models/peeled_moods.py
"""
from animlib import write
from moments import Moments, snap
from posekit import loop_noise, pos, rot, sst, wave, window

M = "peeled"
SIDES = (("right", 1), ("left", -1))
BACK = ("peel_back_1", "peel_back_2", "peel_back_3", "peel_back_4")


def perk(t):
    """It stops dead. No start, no turn to look: between one moment and the next its head is up and round, its shoulders
    are at its ears, its jaw hangs, and nothing on it moves at all, not even the skin. Then it lets go, joint by joint."""
    p = {}
    a = snap(t, 0.015, 0.045, 0.1)
    go = lambda t0: a * (1 - sst(t0, t0 + 0.17, t))
    h, b, arms = go(0.43), go(0.4), go(0.38)
    rot(p, "head", -17 * h, -34 * h, -13 * h)
    rot(p, "neck", -6 * h, -8 * h, 0)
    rot(p, "jaw", 21 * h, 0, 0)
    rot(p, "torso", -7 * b, -6 * b, 2 * b)
    for side, s in SIDES:
        pos(p, "upper_arm_" + side, 0, (1.3 if s > 0 else 0.9) * arms, 0)
        rot(p, "upper_arm_" + side, 9 * arms, 0, s * 9 * arms)
        rot(p, "forearm_" + side, -26 * arms, 0, 0)
        rot(p, "hand_" + side, (30 if s > 0 else -18) * arms, 0, 0)
    for i, n in enumerate(BACK):
        rot(p, n, (24 + 5 * i) * b, 0, 0)
    for n in ("peel_arm_right", "peel_forearm_right", "peel_upper_arm_left"):
        rot(p, n, 0, 0, 12 * arms * (1 if "right" in n else -1))
    return p


def look_up(t):
    """It sags at the hips and its head goes back, and back, further than it should, jaw falling open; it follows
    something over the sky in small jerks, one hand coming up toward it, and then folds forward again."""
    p = {}
    up = sst(0.05, 0.6, t) * (1 - sst(1.95, 2.42, t))
    body = sst(0.0, 0.7, t) * (1 - sst(1.95, 2.5, t))
    # across the sky from its left to its right in four hitches
    way = sum(sst(t0, t0 + 0.13, t) for t0 in (0.8, 1.08, 1.32, 1.62)) / 4
    y = 32 * up * (2 * way - 1)
    pos(p, "pelvis", 0, -0.55 * body, 0.5 * body)
    rot(p, "pelvis", 4 * body, 0, 0)
    rot(p, "torso", -19 * body, 0.2 * y, 0)
    rot(p, "neck", -17 * up, 0.25 * y, 0)
    rot(p, "head", -43 * up, 0.75 * y, -0.18 * y + 2.5 * up * loop_noise(t, 2.5, 3, (5, 7, 9)))
    rot(p, "jaw", 26 * up + 4 * up * wave(t, 0.5), 0, 0)
    r = sst(0.55, 1.2, t) * (1 - sst(1.7, 2.35, t))
    rot(p, "upper_arm_right", 13 * body - 62 * r, 0, 0)
    rot(p, "forearm_right", -34 * r, 0, 0)
    rot(p, "hand_right", -30 * r + 14 * window(t, 1.3, 1.42, 1.5, 1.7), 0, 0)
    rot(p, "upper_arm_left", 20 * body, 0, -5 * body)
    rot(p, "forearm_left", -9 * body, 0, 0)
    for i, n in enumerate(BACK):
        rot(p, n, (15 + 4 * i) * sst(0.12 + 0.05 * i, 0.8, t) * (1 - sst(1.95, 2.5, t)), 0, 0)
    return p


if __name__ == "__main__":
    m = Moments(M, "idle", legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,))] for side, _ in SIDES])
    write(M, {"perk": m.once(0.6, perk, fps=50), "look_up": m.once(2.5, look_up, fps=24)})
