#!/usr/bin/env python3
"""The Peeled's clips (an Enderman far from every anchor, unwinding back toward something older). All but step_in
(hand made, kept) are written here.

Personality: an Enderman coming undone. Twitchy and unsure of its body, a little hunched, it hangs its long arms and
sways; its skin peels and flutters. It no longer teleports: where an Enderman would blink away, its limbs stretch a
moment as the First's do and snap back (stretch_glimpse). It walks with the long, loose Enderman stride, feet planted
(leg IK in posekit), and runs low and long at whatever provoked it.

Usage: python3 scripts/models/peeled_anims.py
"""
import math

from animlib import write
from posekit import (TAU, arrive, check_loop, clip, foot_path, hip_height, leg_ik, loop_noise, merge, mirror, pos, rot,
                     scaled, scl, settle, ss, sst, wave, window)

M = "peeled"
SIDES = (("right", 1), ("left", -1))
L1, L2 = 13.2, 13.8  # thigh, shin (to the sole)
HIP = 27.0
PEELS = ["peel_back_1", "peel_back_2", "peel_back_3", "peel_back_4", "peel_chest", "peel_arm_right", "peel_forearm_right",
         "peel_upper_arm_left", "peel_thigh_right", "peel_shin_left", "peel_head"]
FLAKES = ["flake_%d" % i for i in range(1, 6)]


def clamp01(x):
    return 0.0 if x < 0 else 1.0 if x > 1 else x


def peels(p, t, L, amt=1.0, speed=0.0):
    """Peeled skin lifting and settling, each strip on its own time; faster and further when it moves."""
    for i, b in enumerate(PEELS):
        n = 2 + i % 3
        rot(p, b, (10 + 8 * speed) * amt * wave(t, L / n, i * 1.3) + 6 * speed, 0, 3 * amt * wave(t, L / (n + 1), i * 0.7))
    for i, f in enumerate(FLAKES):
        pos(p, f, 0, 0.3 * amt * wave(t, L / 2, i), 0.3 * amt * wave(t, L / 3, i * 2))


# ---------------------------------------------------------------- standing
IL = 8.0


def stance(t, c=1.0):
    """Its stand: a slight hunch, weight on one leg (c = 1 right, -1 left), arms hanging a little forward, head low."""
    p = {}
    w = (1 + c) / 2
    pos(p, "pelvis", -0.5 * c, -0.4, 0)
    rot(p, "pelvis", 0, 0, 2.5 * c)
    rot(p, "torso", 7, 0, -2 * c)
    rot(p, "neck", 4, 0, 0)
    rot(p, "head", 6, 0, 1.5 * c)
    for side, s in SIDES:
        loaded = w if s > 0 else 1 - w
        rot(p, "thigh_" + side, -5 * (1 - loaded), 0, -2.5 * c)
        rot(p, "shin_" + side, 10 * (1 - loaded) + 2, 0, 0)
        rot(p, "upper_arm_" + side, -6, 0, s * 4)
        rot(p, "forearm_" + side, -8, 0, 0)
    return p


def idle(t, c=1.0):
    """Breathing, an unsteady sway it keeps correcting, the head never quite still, the jaw working, skin fluttering."""
    p = stance(t, c + 0.15 * loop_noise(t, IL, 1))
    b = wave(t, 4.0)
    rot(p, "torso", -3.5 * b, 0, 0)
    pos(p, "upper_arm_right", 0, 0.5 * b, 0)
    pos(p, "upper_arm_left", 0, 0.5 * b, 0)
    sway = loop_noise(t, IL, 4)
    rot(p, "pelvis", 0, 0, 1.2 * sway)
    rot(p, "torso", 0, 3 * loop_noise(t, IL, 4.6), -4.5 * loop_noise(t, IL, 4.3))
    rot(p, "head", 5 * loop_noise(t, IL, 5), 17 * loop_noise(t, IL, 6), 6 * loop_noise(t, IL, 7))
    rot(p, "jaw", 3 + 9 * max(0.0, loop_noise(t, IL, 8)), 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 9 * wave(t, IL / 2, s), 0, s * 4 * wave(t, IL, s))
        rot(p, "forearm_" + side, -5 * wave(t, IL / 2, s - 0.8), 0, 0)
        rot(p, "hand_" + side, 13 * loop_noise(t, IL, 9 + s), 0, 0)
    peels(p, t, IL)
    return p


def over_idle(extra, c=None):
    def f(t):
        e = window(t, 0, 0.15 * IL, 0.8 * IL, IL)
        return merge(idle(t, 1.0 if c is None else c(t)), extra(t, e))
    return f


def pick(t, e):
    """It picks at the peeling skin of its right arm with the left hand, head bent to look, then flicks a flake off."""
    p = {}
    h = sst(0.8, 1.8, t) * (1 - sst(5.6, 6.6, t))
    rot(p, "upper_arm_right", -36 * h, 0, -10 * h)
    rot(p, "forearm_right", -40 * h, 0, 0)
    rot(p, "upper_arm_left", 5 * h, 0, -30 * h)
    rot(p, "forearm_left", -110 * h, 40 * h, 0)
    rot(p, "hand_left", (-10 + 14 * max(0.0, wave(t, 0.45))) * window(t, 2.0, 2.3, 4.2, 4.5), 0, 0)
    flick = math.exp(-((t - 4.7) / 0.12) ** 2)
    rot(p, "forearm_left", 0, 30 * flick, 0)
    rot(p, "head", 22 * h, -18 * h, 8 * h)
    rot(p, "neck", 6 * h, 0, 0)
    pos(p, "peel_arm_right", 0, 0, 0)
    rot(p, "peel_arm_right", -20 * window(t, 2.0, 2.6, 4.4, 4.8), 0, 0)
    return p


def twitch(t, e):
    """Something misfires: a sharp jerk of the head, a shoulder hitches, an arm jolts out; a beat; another, smaller."""
    p = {}
    for t0, a in ((1.4, 1.0), (1.75, -0.6), (4.2, 0.7), (6.0, -0.4)):
        j = math.exp(-((t - t0) / 0.05) ** 2) + 0.4 * settle(t, t0 + 0.05, 1, 4, 6)
        rot(p, "head", 0, 18 * a * j, -14 * a * j)
        pos(p, "upper_arm_right", 0, 0.8 * max(0.0, a) * j, 0)
        rot(p, "upper_arm_left", -20 * abs(a) * j, 0, -18 * abs(a) * j)
        rot(p, "torso", 0, 0, 4 * a * j)
        rot(p, "jaw", 14 * abs(a) * j, 0, 0)
    return p


def look(t, e):
    """A look round that is too slow and goes too far: the head turns well past where a neck should stop, and back."""
    p = {}
    y = 90 * math.sin(TAU * (t - 1.0) / 6.0) * sst(1.0, 2.0, t) * (1 - sst(6.0, 7.0, t))
    rot(p, "head", -4 * e, y, 0)
    rot(p, "neck", 0, 0.15 * y, 0)
    rot(p, "torso", 0, 0.1 * y, 0)
    return p


def scratch(t, e):
    """It reaches over its shoulder to scratch where the skin peels off its back; the strips there lift."""
    p = {}
    h = sst(0.8, 1.8, t) * (1 - sst(5.4, 6.4, t))
    rot(p, "upper_arm_right", -150 * h, 0, -10 * h)
    rot(p, "forearm_right", -60 * h + 12 * h * wave(t, 0.35), 0, 0)
    rot(p, "head", 8 * h, 20 * h, -6 * h)
    rot(p, "torso", 4 * h, -8 * h, 0)
    for b in ("peel_back_1", "peel_back_2", "peel_back_3", "peel_back_4"):
        rot(p, b, -16 * h * (0.5 + 0.5 * wave(t, 0.35)), 0, 0)
    return p


def stumble_weight(t):
    return 1 - 2 * (sst(2.2, 2.9, t) - sst(5.6, 6.4, t))


def stumble(t, e):
    """Its balance goes: it tips, the arms fly out, a quick catching step, and it rights itself, unsure."""
    p = {}
    tip = math.sin(math.pi * clamp01((t - 1.8) / 1.2))
    catch = window(t, 2.4, 2.6, 2.8, 3.2)
    rot(p, "torso", 0, 0, 9 * tip)
    rot(p, "pelvis", 0, 0, 4 * tip)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -10 * tip, 0, s * 30 * tip)
    rot(p, "thigh_left", -20 * catch, 0, 0)
    rot(p, "shin_left", 28 * catch, 0, 0)
    rot(p, "head", -6 * tip, 0, -8 * tip + 5 * settle(t, 3.0, 1, 2, 3))
    return p


def remember(t, e):
    """It lifts a hand and stares at it: the fingers lengthen as a First's limbs do, flicker, and snap back short."""
    p = {}
    h = sst(0.8, 1.8, t) * (1 - sst(5.6, 6.6, t))
    rot(p, "upper_arm_right", -50 * h, 0, -10 * h)
    rot(p, "forearm_right", -60 * h, 0, 0)
    g = sst(2.4, 3.8, t) * (1 - sst(4.4, 4.6, t))
    scl(p, "forearm_right", 1, 1 + 0.5 * g, 1)
    scl(p, "hand_right", 1, 1 + 0.6 * g, 1)
    fl = window(t, 4.3, 4.35, 4.5, 4.6)
    pos(p, "root", 0.8 * fl * wave(t, 0.05), 0, 0)
    rot(p, "head", 20 * h - 6 * g, -10 * h, 0)
    rot(p, "jaw", 10 * g, 0, 0)
    rot(p, "head", 0, 0, 6 * settle(t, 4.6, 1, 3, 4))
    return p


# ---------------------------------------------------------------- walking and running
def smooth_hip(T, step, stance, rest, lift):
    """Hip height over a cycle: the most every planted foot allows, smoothed (sampled across the cycle)."""
    n = 96
    raw = []
    for i in range(n):
        u = i / n
        feet = [foot_path(u, step, stance, lift), foot_path(u + 0.5, step, stance, lift)]
        raw.append(hip_height(feet, rest, L1, L2))
    k = 5
    sm = [sum(raw[(i + j) % n] for j in range(-k, k + 1)) / (2 * k + 1) for i in range(n)]
    # never above what a planted foot allows (the smoothing may raise a dip)
    sm = [min(a, b + 0.3) for a, b in zip(sm, raw)]
    return lambda u: sm[int((u % 1.0) * n) % n] + (sm[(int((u % 1.0) * n) + 1) % n] - sm[int((u % 1.0) * n) % n]) * ((u % 1.0) * n % 1)


def gait(t, T, step, st, lift, k):
    """A walk or run cycle of T seconds: feet planted (IK), hips riding as high as the planted feet allow and rolling
    over the stance leg, shoulders turning against the hips, arms swinging opposite their legs a beat late, the head
    steadying."""
    u = t / T
    hip = k["hip"]
    p = {}
    H = hip(u)
    pos(p, "pelvis", 0, H - HIP, 0)
    for side, s in SIDES:
        uu = u + (0 if s > 0 else 0.5)
        fwd, up, g = foot_path(uu, step, st, lift)
        # the hip is ahead of its pivot by the torso's lean: none here; legs from the pelvis
        th, sh = leg_ik(fwd, up, H, L1, L2)
        rot(p, "thigh_" + side, th, 0, 0)
        rot(p, "shin_" + side, sh, 0, 0)
        # arms: opposite their own leg, a little late, swinging wider forward than back
        ph = TAU * (uu - 0.08)
        sw = math.sin(ph + math.pi / 2)  # + when this side's foot is ahead
        rot(p, "upper_arm_" + side, k["arm"] * sw + k["arm_bias"], 0, s * (5 + 2 * abs(sw)))
        rot(p, "forearm_" + side, -k["elbow"] - 0.5 * k["elbow"] * max(0.0, -sw), 0, 0)
        rot(p, "hand_" + side, 6 * math.sin(ph + math.pi / 2 - 0.8), 0, 0)
    # right foot down at u = 0: hips turn with the forward leg, shoulders against them
    c = math.cos(TAU * u)
    rot(p, "pelvis", 0, -k["twist"] * c, k["roll"] * math.sin(TAU * u * 2 + 0.6))
    pos(p, "pelvis", -k["shift"] * math.sin(TAU * u + 0.9), 0, 0)
    rot(p, "torso", k["lean"] + k["bob_pitch"] * math.sin(TAU * u * 2 + 1.2), k["twist"] * 1.6 * c, -0.6 * k["roll"] * math.sin(TAU * u * 2 + 0.9))
    rot(p, "neck", 0, -0.4 * k["twist"] * c, 0)
    rot(p, "head", -k["lean"] * 0.6 - k["bob_pitch"] * 1.3 * math.sin(TAU * u * 2 + 0.4), -0.4 * k["twist"] * c, 0)
    rot(p, "jaw", k["jaw"] * (0.5 + 0.5 * math.sin(TAU * u * 2)), 0, 0)
    peels(p, t, T, 1.0, k["peel"])
    return p


WALK_T, WALK_STEP = 1.1, 22.0
RUN_T, RUN_STEP = 0.55, 29.0
LED_T, LED_STEP = 1.6, 14.0
WALK = {"arm": 18, "arm_bias": -4, "elbow": 10, "twist": 7, "roll": 2.5, "shift": 0.6, "lean": 6, "bob_pitch": 1.5, "jaw": 2, "peel": 0.5}
RUN = {"arm": 34, "arm_bias": 8, "elbow": 26, "twist": 10, "roll": 3, "shift": 0.4, "lean": 20, "bob_pitch": 3, "jaw": 8, "peel": 1.4}
LED = {"arm": 8, "arm_bias": 4, "elbow": 6, "twist": 4, "roll": 3, "shift": 0.8, "lean": 12, "bob_pitch": 2, "jaw": 1, "peel": 0.3}


def walk(t):
    k = dict(WALK, hip=smooth_hip(WALK_T, WALK_STEP, 0.62, HIP - 0.8, 3.0))
    return gait(t, WALK_T, WALK_STEP, 0.62, 3.0, k)


_RUN_HIP = smooth_hip(RUN_T, RUN_STEP, 0.4, HIP - 3.5, 6.0)


def run(t):
    k = dict(RUN, hip=lambda u: _RUN_HIP(u) - 1.2 * math.sin(TAU * u * 2 - 0.4) ** 2)
    return gait(t, RUN_T, RUN_STEP, 0.4, 6.0, k)


def led(t):
    """On a lead: a reluctant shuffle, head hung, leaning back against the pull, looking back the way it came."""
    k = dict(LED, hip=smooth_hip(LED_T, LED_STEP, 0.7, HIP - 1.0, 2.0))
    p = gait(t, LED_T, LED_STEP, 0.7, 2.0, k)
    rot(p, "torso", -14, 0, 0)  # leaning back against the pull (and the gait's forward lean)
    rot(p, "head", 26, 0, 0)
    rot(p, "head", 0, 30 * wave(t, 2 * LED_T) ** 3, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -8, 0, -s * 2)
    return p


# ---------------------------------------------------------------- one-shots
def provoked(t):
    """Provoked: it jerks upright, the jaw drops wide in a silent scream, arms flung out and shaking; then it hunches
    low to come at you."""
    p = {}
    up = arrive(t, 0.0, 0.18, 0.15) * (1 - sst(0.8, 1.2, t))
    shake = window(t, 0.15, 0.25, 0.7, 0.85) * wave(t, 0.08)
    rot(p, "torso", -12 * up, 0, 2 * shake)
    rot(p, "head", -24 * up, 6 * shake, 0)
    rot(p, "jaw", 40 * up, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -30 * up, 0, s * (50 * up + 4 * shake))
        rot(p, "forearm_" + side, -20 * up, 0, 0)
        rot(p, "hand_" + side, -30 * up, 0, 0)
    low = sst(0.9, 1.2, t)
    rot(p, "torso", 14 * low, 0, 0)
    for b in PEELS:
        rot(p, b, -25 * up, 0, 0)
    return p


def reach_back(p, w, side="right", s=1):
    """One arm drawn up and back behind its head, elbow bent, the torso wound round after it; w = how far."""
    other = "left" if side == "right" else "right"
    rot(p, "upper_arm_" + side, -150 * w, 0, s * 38 * w)
    rot(p, "forearm_" + side, -62 * w, 0, 0)
    rot(p, "hand_" + side, 34 * w, 0, 0)
    rot(p, "torso", -13 * w, s * 26 * w, s * 5 * w)
    rot(p, "head", 12 * w, -s * 20 * w, 0)
    rot(p, "jaw", 14 * w, 0, 0)
    rot(p, "upper_arm_" + other, -34 * w, 0, -s * 12 * w)
    rot(p, "forearm_" + other, -24 * w, 0, 0)
    pos(p, "pelvis", 0, -0.8 * w, 1.2 * w)


def through(p, h, side="right", s=1):
    """That arm brought down and across, low past its other knee, the whole body thrown after it; h = how far."""
    other = "left" if side == "right" else "right"
    rot(p, "upper_arm_" + side, -58 * h, -s * 30 * h, -s * 34 * h)
    rot(p, "forearm_" + side, -10 * h, 0, 0)
    rot(p, "hand_" + side, -34 * h, 0, 0)
    rot(p, "torso", 26 * h, -s * 34 * h, -s * 6 * h)
    rot(p, "head", -14 * h, s * 22 * h, 0)
    rot(p, "jaw", 34 * h, 0, 0)
    rot(p, "upper_arm_" + other, 34 * h, 0, -s * 22 * h)
    pos(p, "pelvis", 0, -1.4 * h, -2.0 * h)
    for b in PEELS:
        rot(p, b, 26 * h, 0, 0)


def windup(side, s, rise=0.25):
    """The swipe's warning (combat/SwingGoal): the arm goes up and back and hangs there shaking; it lowers it by itself
    if no strike comes."""
    def f(t):
        p = {}
        w = arrive(t, 0.0, rise, 0.1) * (1 - sst(1.9, 2.4, t))
        reach_back(p, w, side, s)
        rot(p, "hand_" + side, 9 * w * wave(t, 0.09), 0, 0)
        rot(p, "head", 0, 0, 3 * w * wave(t, 0.13))
        return p
    return f


def swipe(side, s):
    """The strike: from the raised arm down and across, the blow 0.15 s in, following through and slowly up again."""
    def f(t):
        p = {}
        reach_back(p, 1 - sst(0.02, 0.13, t), side, s)
        through(p, sst(0.05, 0.16, t) * (1 - sst(0.3, 0.7, t)), side, s)
        return p
    return f


def swipe_miss(t):
    """Nothing there: its own swing turns it half round, it staggers, arms flailing for balance, and straightens."""
    p = {}
    o = sst(0.0, 0.12, t) * (1 - sst(0.6, 1.0, t))
    st = window(t, 0.1, 0.2, 0.5, 0.9) * wave(t, 0.36)
    rot(p, "torso", 30 * o, -34 * o, 10 * st)
    rot(p, "head", -10 * o, 20 * o, -14 * st)
    rot(p, "upper_arm_right", -40 * o, 0, -30 * o + 24 * st)
    rot(p, "upper_arm_left", 30 * o, 0, -46 * o + 20 * st)
    rot(p, "forearm_left", -30 * o, 0, 0)
    pos(p, "pelvis", 1.4 * st, -1.6 * o, -1.6 * o)
    rot(p, "jaw", 20 * o, 0, 0)
    for b in PEELS:
        rot(p, b, 14 * st, 0, 0)
    return p


def whip_windup(t):
    """Out of reach, it remembers how to stretch: the right arm sinks back and down and lengthens, hand dragging, the
    body coiling low the other way; it quivers harder as it nears."""
    p = {}
    w = sst(0.0, 0.55, t) * (1 - sst(2.0, 2.5, t))
    q = w * min(1.0, t / 0.8) * wave(t, 0.08)
    rot(p, "upper_arm_right", 62 * w + 2 * q, 0, 24 * w)
    rot(p, "forearm_right", -14 * w, 0, 0)
    rot(p, "hand_right", 30 * w + 8 * q, 0, 0)
    scl(p, "upper_arm_right", 1 - 0.12 * w, 1 + 0.45 * w, 1 - 0.12 * w)
    rot(p, "torso", 12 * w, 40 * w, 0)
    rot(p, "head", -6 * w, -34 * w, 4 * q)
    rot(p, "jaw", 24 * w, 0, 0)
    rot(p, "upper_arm_left", -58 * w, 0, -10 * w)  # the other points at you
    rot(p, "forearm_left", -16 * w, 0, 0)
    rot(p, "thigh_right", 14 * w, 0, 0)
    rot(p, "thigh_left", -16 * w, 0, 0)
    rot(p, "shin_left", 16 * w, 0, 0)
    pos(p, "pelvis", 0, -1.6 * w, 1.4 * w)
    return p


def whip(t):
    """It throws the arm straight out at you, three times its length at the crack (0.15 s), and reels it in slack."""
    p = {}
    w = 1 - sst(0.0, 0.1, t)
    o = sst(0.04, 0.15, t) * (1 - sst(0.24, 0.62, t))
    slack = window(t, 0.25, 0.35, 0.5, 0.85)
    rot(p, "upper_arm_right", 62 * w - 88 * o - 30 * slack, 0, 24 * w)
    rot(p, "forearm_right", -14 * w - 2 * o - 30 * slack, 0, 0)
    rot(p, "hand_right", 30 * w - 10 * o + 40 * slack, 0, 0)
    scl(p, "upper_arm_right", 1 - 0.12 * w - 0.3 * o, 1 + 0.45 * w + 2.1 * o, 1 - 0.12 * w - 0.3 * o)
    rot(p, "torso", 12 * w + 24 * o, 40 * w - 30 * o, 0)
    rot(p, "head", -6 * w - 16 * o, -34 * w + 24 * o, 0)
    rot(p, "jaw", 24 * w + 42 * o, 0, 0)
    rot(p, "upper_arm_left", -58 * w + 40 * o, 0, -10 * w - 20 * o)
    rot(p, "thigh_right", 14 * w + 20 * o, 0, 0)
    rot(p, "thigh_left", -16 * w - 26 * o, 0, 0)
    rot(p, "shin_left", 16 * w + 20 * o, 0, 0)
    pos(p, "pelvis", 0, -1.6 * w - 2.2 * o, 1.4 * w - 2.4 * o)
    for b in PEELS:
        rot(p, b, 34 * o, 0, 0)
    return p


def whip_miss(t):
    """The arm has nothing to stop it: it is dragged over after it, on one knee, and hauls the long limp arm back in."""
    p = {}
    d = sst(0.0, 0.15, t) * (1 - sst(1.1, 1.5, t))
    haul = sst(0.35, 1.1, t)
    tug = window(t, 0.35, 0.45, 1.0, 1.1) * wave(t, 0.3)
    rot(p, "torso", 46 * d + 6 * tug, -24 * d, 0)
    rot(p, "head", -30 * d, 20 * d, 0)
    rot(p, "jaw", 26 * d, 0, 0)
    rot(p, "upper_arm_right", -70 * d + 10 * tug, 0, 0)
    rot(p, "hand_right", 30 * d, 0, 0)
    scl(p, "upper_arm_right", 1 - 0.2 * d * (1 - haul), 1 + 1.3 * d * (1 - haul), 1 - 0.2 * d * (1 - haul))
    rot(p, "upper_arm_left", -50 * d, 0, 20 * d)
    rot(p, "forearm_left", -30 * d + 12 * tug, 0, 0)
    pos(p, "pelvis", 0, -5.5 * d, -1.5 * d)
    rot(p, "thigh_left", -62 * d, 0, 0)
    rot(p, "shin_left", 78 * d, 0, 0)
    rot(p, "thigh_right", 22 * d, 0, 0)
    rot(p, "shin_right", 46 * d, 0, 0)
    return p


def glimpse(t):
    """Where an Enderman would blink away: its limbs stretch out long, the body thins out of phase, it jitters, and
    all of it snaps back short (it no longer remembers how)."""
    p = {}
    g = sst(0.05, 0.45, t) * (1 - sst(0.75, 0.85, t))
    for side, s in SIDES:
        scl(p, "upper_arm_" + side, 1, 1 + 0.5 * g, 1)
        scl(p, "thigh_" + side, 1, 1 + 0.25 * g, 1)
        rot(p, "upper_arm_" + side, -30 * g, 0, s * 20 * g)
    rot(p, "torso", -8 * g, 0, 0)
    rot(p, "head", -12 * g, 0, 0)
    jit = window(t, 0.4, 0.45, 0.75, 0.8)
    pos(p, "root", jit * 1.2 * math.sin(TAU * t / 0.07), 0, 0)
    scl(p, "root", 1 - 0.3 * jit, 1 + 0.05 * g, 1)
    snap = settle(t, 0.85, 1, 3, 5)
    rot(p, "torso", 4 * snap, 0, 0)
    rot(p, "head", 8 * snap, 0, 6 * snap)
    return p


def hurt(t):
    """Struck: it flinches back, curls a shoulder in, the head jerks, the peels flare; a wobble back."""
    p = {}
    j = math.exp(-((t - 0.06) / 0.08) ** 2)
    pos(p, "root", 0, 0, 1.6 * j)
    rot(p, "torso", -22 * j + 8 * settle(t, 0.16, 1, 2.2, 6), 8 * j, 10 * j)
    rot(p, "head", 14 * math.exp(-((t - 0.04) / 0.04) ** 2) - 12 * math.exp(-((t - 0.15) / 0.07) ** 2), 0, -8 * j)
    rot(p, "jaw", 24 * j, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -30 * j, 0, s * 30 * j)
    for b in PEELS:
        rot(p, b, -30 * j, 0, 0)
    return p


def death(t):
    """Death: it reels, staggers a step back, drops to its knees, sways, and pitches forward onto its face; the peels
    lift off it last. 2.2 s, held."""
    p = {}
    reel = math.exp(-((t - 0.12) / 0.1) ** 2)
    knees = sst(0.35, 0.9, t)
    fall = sst(1.2, 1.75, t)
    pos(p, "pelvis", 0, -12.5 * knees, 1.5 * knees)
    for side, s in SIDES:
        rot(p, "thigh_" + side, -6 * knees, 0, s * -4 * knees)
        rot(p, "shin_" + side, 90 * knees, 0, 0)
        rot(p, "upper_arm_" + side, (-10 + 12 * reel) * knees - 150 * fall, 0, s * (6 * knees + 18 * reel))
    rot(p, "torso", -14 * reel + 4 * settle(t, 0.9, 1, 1.4, 2.5) * (1 - fall) + 78 * fall, 0, 6 * settle(t, 0.9, 1, 1.1, 2))
    rot(p, "head", 18 * reel - 10 * fall, 0, 0)
    rot(p, "jaw", 20 * reel + 14 * fall, 0, 0)
    pos(p, "root", 0, -1.0 * fall, -2 * fall)
    for i, b in enumerate(PEELS):
        rot(p, b, -40 * sst(1.6 + 0.04 * i, 2.1, t), 0, 0)
    return p


def main():
    c = {}
    c["idle"] = clip(IL, idle)
    c["idle_pick"] = clip(IL, over_idle(pick))
    c["idle_twitch"] = clip(IL, over_idle(twitch), fps=24)
    c["idle_look"] = clip(IL, over_idle(look))
    c["idle_scratch"] = clip(IL, over_idle(scratch))
    c["idle_stumble"] = clip(IL, over_idle(stumble, c=stumble_weight), fps=20)
    c["idle_remember"] = clip(IL, over_idle(remember), fps=20)
    c["walk"] = clip(WALK_T, walk, steps=22)
    c["run"] = clip(RUN_T, run, steps=22)
    c["led"] = clip(LED_T, led, steps=32)
    c["provoked"] = clip(1.2, provoked, loop=False, fps=30)
    c["swipe_windup"] = clip(2.4, windup("right", 1), loop=False, fps=40)
    c["swipe"] = clip(0.7, swipe("right", 1), loop=False, fps=60)
    c["backhand_windup"] = clip(2.4, windup("left", -1, 0.15), loop=False, fps=40)
    c["backhand"] = clip(0.7, swipe("left", -1), loop=False, fps=60)
    c["swipe_miss"] = clip(1.0, swipe_miss, loop=False, fps=40)
    c["whip_windup"] = clip(2.5, whip_windup, loop=False, fps=40)
    c["whip"] = clip(0.85, whip, loop=False, fps=60)
    c["whip_miss"] = clip(1.5, whip_miss, loop=False, fps=40)
    c["stretch_glimpse"] = clip(1.4, glimpse, loop=False, fps=40)
    c["hurt"] = clip(0.45, hurt, loop=False, fps=40)
    c["death"] = clip(2.2, death, loop="hold", fps=20)
    for n, cl in c.items():
        check_loop(n, cl)
    write(M, c)


if __name__ == "__main__":
    main()
