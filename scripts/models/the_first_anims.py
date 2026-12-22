#!/usr/bin/env python3
"""The First's clips: every role shares one body (scripts/models/first_roles.py dresses it), so every clip is here.

Personality: tall, ancient, unhurried, a little out of phase with the world. At rest they stand in a deep contrapposto
and breathe slowly; they consider things for a long time. They move by the stretch-phase (bestiary): the limbs reach
out first, slowly, longer than they should be, then the body follows in one fast slide (the server's reach/follow
rhythm, entity/TheFirst.reachPhase: 20 ticks of reach, 6 of follow). The walk clips are 52 ticks (two strides) and the
game keeps their phase on that clock (anim/GaitController.lockTo), so the dash in the clip lands on the real dash.

Each role has idle mannerisms of its own (entity/TheFirst picks them): the Wellkeeper cradles its vessel and keeps
watch, the Mender works its brace and peers through its lens, the Gatherer settles its basket and forages, the Wayfinder
lifts its lantern and points the way, the Mourner keeps vigil and grieves behind its veil, the Elder strokes its chin
tendrils and rests as on a staff that isn't there.

Kept as they were (hand made, still fine): phase_in, phase_out, convert. Every other clip is (re)written here.
Usage: python3 scripts/models/the_first_anims.py
"""
import math

from animlib import write
from posekit import (TAU, arrive, check_loop, clip, loop_noise, merge, mirror, pos, rot, scaled, scl, settle, ss, sst,
                     wave, window)

M = "the_first"
HALOS = ["halo_%d" % i for i in range(1, 5)]
ALL = ["root", "pelvis", "torso", "chest", "neck", "head", "halo", "upper_arm_right", "forearm_right", "hand_right",
       "upper_arm_left", "forearm_left", "hand_left", "tabard_front", "tabard_back", "thigh_right", "shin_right",
       "foot_right", "thigh_left", "shin_left", "foot_left"] + HALOS


# ---------------------------------------------------------------- rest
def contra_right():
    """Weight on the right leg: the right hip hikes, the left drops and its knee softens; the shoulders tilt the other
    way and the head rights itself (the S-curve of a body at ease)."""
    p = {}
    pos(p, "pelvis", -0.8, -0.35, 0)
    rot(p, "pelvis", 0, -2, 3)
    rot(p, "torso", 0, 1, -1.5)
    rot(p, "chest", 0, 1.5, -2.2)
    rot(p, "neck", 0, 0, 1)
    rot(p, "head", 0, 0, 2.2)
    rot(p, "thigh_right", 1, 0, -3)
    rot(p, "foot_right", -1, 0, 0)
    rot(p, "thigh_left", -7, -4, -2)
    rot(p, "shin_left", 13, 0, 0)
    rot(p, "foot_left", -6, 4, 0)
    rot(p, "upper_arm_right", 3, 0, 3)
    rot(p, "forearm_right", -6, 0, 0)
    rot(p, "upper_arm_left", -4, 0, -4)
    rot(p, "forearm_left", -12, 0, 0)
    rot(p, "hand_left", -4, 0, 0)
    return p


CR = contra_right()
CL = mirror(CR)


def contra(c):
    """c = 1: weight on the right leg, -1 on the left, between: shifting."""
    return merge(CR, CL, weights=[(1 + c) / 2, (1 - c) / 2])


def breath(t, period=4.0, depth=1.0):
    b = wave(t, period)
    p = {}
    # sized to be seen across a clearing: the shoulders lift a good half pixel and the long arms float out with them
    rot(p, "chest", -2.8 * b * depth, 0, 0)
    rot(p, "head", 2.0 * b * depth, 0, 0)
    pos(p, "upper_arm_right", 0, 0.45 * b * depth, 0)
    pos(p, "upper_arm_left", 0, 0.45 * b * depth, 0)
    rot(p, "upper_arm_right", 0, 0, 2.2 * wave(t, period, -0.4) * depth)
    rot(p, "upper_arm_left", 0, 0, -2.2 * wave(t, period, -0.7) * depth)
    rot(p, "forearm_right", -3.0 * wave(t, period, -0.8) * depth, 0, 0)
    rot(p, "forearm_left", -3.0 * wave(t, period, -1.1) * depth, 0, 0)
    pos(p, "pelvis", 0, -0.08 * b * depth, 0)
    rot(p, "hand_right", 4 * wave(t, period, -1.2) * depth, 0, 0)
    rot(p, "hand_left", 4 * wave(t, period, -1.5) * depth, 0, 0)
    return p


def halo_drift(t, L, amt=1.0):
    p = {}
    rot(p, "halo", 4 * wave(t, L / 2) * amt, 10 * loop_noise(t, L, 3) * amt, 0)
    for k, h in enumerate(HALOS):
        pos(p, h, 0, 1.1 * wave(t, L / 2, k * 1.3) * amt, 0)
        rot(p, h, 0, 0, 12 * wave(t, L / 2, k * 1.3 + 0.7) * amt)
    return p


IL = 8.0  # the idle family's loop


def idle(t, c=1.0):
    """The main idle: deep contrapposto on the right leg, slow breath, a head that drifts, hands that never quite still."""
    p = merge(contra(c * (1 - 0.35 * (0.5 - 0.5 * math.cos(TAU * t / IL))) + 0.1 * loop_noise(t, IL, 1)), breath(t), halo_drift(t, IL))
    gaze = sst(0.8, 2.2, t) - 2 * sst(3.6, 5.2, t) + sst(6.2, 7.6, t)  # a slow look one way, a pause, the other way
    rot(p, "head", 3 * loop_noise(t, IL, 5), 15 * gaze + 3 * loop_noise(t, IL, 6), -2.5 * gaze)
    rot(p, "neck", 1.5 * loop_noise(t, IL, 7), 4 * gaze, 0)
    rot(p, "chest", 0, 3 * gaze, 0)
    rot(p, "forearm_left", 6 * loop_noise(t, IL, 9), 0, 0)
    rot(p, "forearm_right", 4 * loop_noise(t, IL, 12), 0, 0)
    rot(p, "hand_right", 0, 12 * loop_noise(t, IL, 10), 0)
    rot(p, "hand_left", 0, -12 * loop_noise(t, IL, 11), 0)
    return p


def over_idle(extra, a=0.15, r=0.2, L=IL, c=None):
    """A variation: the idle plus `extra(t)` faded in and out (whole loop), optionally with its own weight curve."""
    def f(t):
        e = window(t, 0, a * L, (1 - r) * L, L)
        cc = 1.0 if c is None else c(t)
        return merge(idle(t, cc), extra(t, e))
    return f


# ---------------------------------------------------------------- shared idle variations
def shift_weight(t):
    """Right -> left (at 1.8-3.2 s) -> right (5.4-6.8 s), each with a little settle."""
    return 1 - 2 * (sst(1.8, 3.2, t) - sst(5.4, 6.8, t))


def shift_extra(t, e):
    p = {}
    # A dip as the weight passes through the middle, and a shrug of the shoulders on each change.
    m = math.sin(math.pi * clamp01((t - 1.8) / 1.4)) ** 2 + math.sin(math.pi * clamp01((t - 5.4) / 1.4)) ** 2
    pos(p, "pelvis", 0, -0.5 * m, 0)
    pos(p, "upper_arm_right", 0, 0.3 * m, 0)
    pos(p, "upper_arm_left", 0, 0.3 * m, 0)
    rot(p, "head", -2 * m + settle(t, 3.2, 1.5) + settle(t, 6.8, 1.5), 0, 0)
    rot(p, "chest", 0, 3 * (sst(1.8, 3.2, t) - sst(5.4, 6.8, t)), 0)
    return p


def clamp01(x):
    return 0.0 if x < 0 else 1.0 if x > 1 else x


def glance_extra(t, e):
    """A look over the left shoulder (head first, then neck and chest), a pause, back; then a shorter look right."""
    p = {}
    a1 = arrive(t, 1.0, 1.6, 0.1) * (1 - sst(3.4, 4.2, t))
    a1c = sst(1.2, 2.0, t) * (1 - sst(3.5, 4.4, t))
    a2 = arrive(t, 5.0, 5.5, 0.12) * (1 - sst(6.3, 7.0, t))
    pre = math.sin(math.pi * clamp01((t - 0.7) / 0.4))  # a small turn the other way before the look
    rot(p, "head", -4 * a1 + 3 * a2, -48 * a1 + 30 * a2 + 4 * pre, 4 * a1)
    rot(p, "neck", 0, -14 * a1c + 8 * a2, 0)
    rot(p, "chest", 0, -10 * a1c + 4 * a2, 0)
    rot(p, "torso", 0, -4 * a1c, 0)
    rot(p, "upper_arm_left", 0, 0, -4 * a1c)
    rot(p, "halo", 0, -12 * a1c + 6 * a2, 0)
    return p


def consider_extra(t, e):
    """It weighs something: the right hand comes up to its chin, the left arm folds across to hold the right elbow; the
    head tilts, the fingers tap, and at the end a slow nod, decided."""
    p = {}
    up = sst(0.6, 1.6, t) * (1 - sst(6.4, 7.6, t))
    rot(p, "upper_arm_right", 5 * up, 0, -30 * up)
    rot(p, "forearm_right", -150 * up, -30 * up, 0)
    rot(p, "hand_right", (-10 + 6 * max(0.0, wave(t, 0.9)) * window(t, 2.4, 2.7, 4.2, 4.6)) * up, 0, 0)
    rot(p, "upper_arm_left", -14 * up, 0, 6 * up)
    rot(p, "forearm_left", -80 * up, 50 * up, 0)
    tilt = sst(1.2, 2.2, t) * (1 - sst(5.0, 6.0, t))
    rot(p, "head", 6 * up, 6 * tilt, -9 * tilt)
    rot(p, "neck", 3 * up, 0, -2 * tilt)
    nod = math.sin(math.pi * clamp01((t - 5.2) / 0.8)) ** 2
    rot(p, "head", 9 * nod, 0, 0)
    rot(p, "chest", 3 * up, 0, 0)
    return p


def halo_extra(t, e):
    """It tips its head back to watch its halo turn, which quickens and tilts."""
    p = {}
    rot(p, "halo", 8 * e * wave(t, IL / 2), 70 * e * wave(t, IL), 0)
    rot(p, "head", -16 * e, 0, 10 * e * wave(t, IL / 2))
    rot(p, "neck", -6 * e, 0, 0)
    rot(p, "chest", -2 * e, 0, 0)
    for k, h in enumerate(HALOS):
        pos(p, h, 0, 0.8 * e * wave(t, 2.0, k), 0)
    return p


def sway_extra(t, e):
    """A long slow sway from the hips, the wave running up the body and out along the arms like weeds in water."""
    p = {}
    for b, a, lag in (("pelvis", 4, 0), ("torso", -2.5, 0.6), ("chest", -2.5, 1.2), ("head", 3, 1.8), ("tabard_front", -4, 1.0),
                      ("tabard_back", -4, 1.0)):
        rot(p, b, 0, 0, a * e * wave(t, 4.0, -lag))
    pos(p, "pelvis", -0.6 * e * wave(t, 4.0), 0, 0)
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, 0, 0, s * (6 + 6 * wave(t, 4.0, -1.4)) * e)
        rot(p, "forearm_" + side, -6 * e, 0, s * 5 * wave(t, 4.0, -2.0) * e)
        rot(p, "hand_" + side, 0, 0, s * 6 * wave(t, 4.0, -2.6) * e)
    return p


def hands_extra(t, e):
    """It lifts its long hands and turns them over, studying them, as if surprised they are still there."""
    p = {}
    turn = wave(t, 2.67)
    lr = sst(0.6, 1.6, t) * (1 - sst(6.2, 7.2, t))
    ll = sst(1.0, 2.0, t) * (1 - sst(5.8, 6.8, t))
    rot(p, "upper_arm_right", -50 * lr, 0, -12 * lr)
    rot(p, "upper_arm_left", -44 * ll, 0, 12 * ll)
    rot(p, "forearm_right", -42 * lr, 0, 0)
    rot(p, "forearm_left", -46 * ll, 0, 0)
    rot(p, "hand_right", 0, 60 * turn * lr, 0)
    rot(p, "hand_left", 0, -60 * wave(t, 2.67, 0.8) * ll, 0)
    rot(p, "head", 22 * max(lr, ll), 8 * turn * lr, 0)
    rot(p, "neck", 8 * max(lr, ll), 0, 0)
    return p


def reach_extra(t, e):
    """Its arms grow: both reach slowly up and out toward something far away, longer than arms should be, hold, then
    snap back to length with a shiver through the halo."""
    p = {}
    g = sst(0.8, 3.6, t)
    back = sst(5.2, 5.6, t)
    r = g * (1 - back)
    rot(p, "upper_arm_right", -120 * r, 0, -12 * r)
    rot(p, "upper_arm_left", -112 * r, 0, 14 * r)
    rot(p, "forearm_right", -8 * r, 0, 0)
    rot(p, "forearm_left", -12 * r, 0, 0)
    rot(p, "hand_right", -16 * r, 0, 0)
    rot(p, "hand_left", -12 * r, 0, 0)
    for side in ("right", "left"):
        scl(p, "upper_arm_" + side, 1, 1 + 0.45 * r, 1)
    rot(p, "head", -22 * r, 0, 0)
    rot(p, "neck", -6 * r, 0, 0)
    rot(p, "chest", -7 * r, 0, 0)
    rot(p, "torso", -3 * r, 0, 0)
    pos(p, "pelvis", 0, 0.3 * r, 0)
    sh = settle(t, 5.6, 1.0, 6, 3)
    for k, h in enumerate(HALOS):
        pos(p, h, 0.7 * sh * (1 if k % 2 else -1), 0.6 * sh, 0)
    rot(p, "chest", 2.5 * settle(t, 5.6, 1, 2.2, 4), 0, 0)
    for side in ("right", "left"):
        rot(p, "upper_arm_" + side, 10 * settle(t, 5.6, 1, 1.6, 4), 0, 0)
    return p


# ---------------------------------------------------------------- role mannerisms
def wellkeeper_vessel(t, e):
    """The Wellkeeper cradles the vessel of First Liquid on its chest in both hands and looks down into it; a slow nod."""
    p = {}
    h = sst(0.6, 1.8, t) * (1 - sst(6.2, 7.4, t))
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, -18 * h, 0, s * -10 * h)
        rot(p, "forearm_" + side, -88 * h, -s * 22 * h, 0)
        rot(p, "hand_" + side, -10 * h, -s * 30 * h, 0)
    look = sst(1.4, 2.4, t) * (1 - sst(5.6, 6.6, t))
    rot(p, "head", 24 * look + 6 * math.sin(math.pi * clamp01((t - 3.6) / 1.2)) ** 2, 0, 3 * look)
    rot(p, "neck", 8 * look, 0, 0)
    rot(p, "chest", 3 * look, 0, 0)
    return p


def wellkeeper_watch(t, e):
    """The Wellkeeper stands tall, hands clasped behind its back, and sweeps the village with its gaze, the chest
    following the head a beat late."""
    p = {}
    h = sst(0.5, 1.5, t) * (1 - sst(6.6, 7.6, t))
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, 30 * h, 0, s * -6 * h)
        rot(p, "forearm_" + side, -30 * h, s * -50 * h, 0)
    sweep = math.sin(TAU * (t - 1.5) / 5.0) * sst(1.5, 2.5, t) * (1 - sst(5.8, 6.8, t))
    sweep_late = math.sin(TAU * (t - 1.9) / 5.0) * sst(1.9, 2.9, t) * (1 - sst(6.0, 7.0, t))
    rot(p, "head", -4 * h, 40 * sweep, 0)
    rot(p, "neck", 0, 10 * sweep_late, 0)
    rot(p, "chest", -3 * h, 8 * sweep_late, 0)
    pos(p, "pelvis", 0, 0.4 * h, 0)
    rot(p, "halo", 0, 14 * sweep_late, 0)
    return p


def mender_brace(t, e):
    """The Mender lifts its braced right forearm, turns the wrist this way and that to see the shards catch the light,
    and its left hand reaches over to adjust the brace."""
    p = {}
    h = sst(0.5, 1.5, t) * (1 - sst(6.4, 7.4, t))
    rot(p, "upper_arm_right", -30 * h, 0, -8 * h)
    rot(p, "forearm_right", -70 * h, 0, 0)
    rot(p, "hand_right", 0, 50 * wave(t, 2.2) * window(t, 1.5, 2.0, 3.6, 4.2), 0)
    adj = window(t, 3.8, 4.6, 5.6, 6.4)
    rot(p, "upper_arm_left", -30 * adj, 0, 16 * adj)
    rot(p, "forearm_left", -60 * adj, 40 * adj, 0)
    rot(p, "hand_left", 6 * adj * wave(t, 0.6), 0, 0)
    rot(p, "head", 18 * h, -8 * h, -4 * h)
    rot(p, "chest", 4 * h, -6 * h, 0)
    return p


def mender_lens(t, e):
    """The Mender bends to peer through its eye lens at something low in front, a hand at the lens to focus it."""
    p = {}
    h = sst(0.6, 1.8, t) * (1 - sst(6.0, 7.2, t))
    rot(p, "torso", 14 * h, 0, 0)
    rot(p, "chest", 8 * h, 0, 0)
    rot(p, "neck", 6 * h, 0, 0)
    rot(p, "head", 10 * h + 3 * wave(t, 1.7) * h, 0, -6 * h)
    pos(p, "pelvis", 0, -0.8 * h, 0.8 * h)
    for side in ("right", "left"):
        rot(p, "thigh_" + side, -8 * h, 0, 0)
        rot(p, "shin_" + side, 14 * h, 0, 0)
        rot(p, "foot_" + side, -6 * h, 0, 0)
    f = window(t, 1.6, 2.4, 5.2, 6.0)
    rot(p, "upper_arm_right", -50 * f, 0, 0)
    rot(p, "forearm_right", -150 * f, -30 * f, 0)
    rot(p, "hand_right", -10 * f, 0, 0)
    rot(p, "hand_right", -4 * f * wave(t, 0.8), 0, 0)
    rot(p, "upper_arm_left", 10 * h, 0, 0)
    return p


def gatherer_basket(t, e):
    """The Gatherer reaches over its shoulder into the basket on its back, counts what is there, then hitches the basket
    up with a shrug that bounces through its body."""
    p = {}
    r = sst(0.8, 1.8, t) * (1 - sst(3.6, 4.4, t))
    rot(p, "upper_arm_right", -150 * r, 0, -24 * r)
    rot(p, "forearm_right", -70 * r, 0, 0)
    rot(p, "hand_right", 10 * r * wave(t, 0.7), 0, 0)
    rot(p, "head", 0, 30 * r, -8 * r)
    rot(p, "chest", 0, 12 * r, 4 * r)
    hitch = math.sin(math.pi * clamp01((t - 4.8) / 0.5))
    pos(p, "upper_arm_right", 0, 0.8 * hitch, 0)
    pos(p, "upper_arm_left", 0, 0.8 * hitch, 0)
    rot(p, "chest", -4 * hitch + 3 * settle(t, 5.3, 1, 2.5, 4), 0, 0)
    pos(p, "pelvis", 0, 0.4 * hitch - 0.3 * settle(t, 5.3, 1, 2.5, 4), 0)
    rot(p, "head", 3 * settle(t, 5.3, 1, 2.2, 3.5), 0, 0)
    return p


def gatherer_forage(t, e):
    """The Gatherer stoops low and sweeps a hand over the ground, picks something up, turns it to the light, keeps it."""
    p = {}
    s = sst(0.6, 1.8, t) * (1 - sst(5.6, 6.8, t))
    rot(p, "torso", 30 * s, 0, 0)
    rot(p, "chest", 16 * s, 0, 0)
    rot(p, "head", 6 * s, 0, 0)
    pos(p, "pelvis", 0, -3.0 * s, 1.4 * s)
    for side in ("right", "left"):
        rot(p, "thigh_" + side, -26 * s, 0, 0)
        rot(p, "shin_" + side, 42 * s, 0, 0)
        rot(p, "foot_" + side, -16 * s, 0, 0)
    sweep = window(t, 1.6, 2.0, 3.4, 3.8)
    rot(p, "upper_arm_right", -36 * s, 18 * sweep * wave(t, 1.6), -8 * s)
    rot(p, "forearm_right", -10 * s, 0, 0)
    look = window(t, 4.0, 4.6, 5.4, 6.0)
    rot(p, "upper_arm_right", -20 * look, 0, 0)
    rot(p, "forearm_right", -60 * look, 0, 0)
    rot(p, "hand_right", 0, 40 * look * wave(t, 1.2), 0)
    rot(p, "head", -10 * look, 0, 6 * look)
    rot(p, "upper_arm_left", -14 * s, 0, 6 * s)
    return p


def wayfinder_lantern(t, e):
    """The Wayfinder lifts its mote lantern high and peers past it into the distance, turning slowly; the lantern sways."""
    p = {}
    h = sst(0.6, 1.8, t) * (1 - sst(6.2, 7.4, t))
    rot(p, "upper_arm_left", -96 * h, 0, 12 * h)
    rot(p, "forearm_left", -20 * h, 0, 0)
    rot(p, "hand_left", 70 * h + 8 * wave(t, 1.6) * h, 0, 6 * wave(t, 2.1) * h)
    scan = math.sin(TAU * (t - 1.8) / 6.0) * sst(1.8, 2.6, t) * (1 - sst(5.6, 6.6, t))
    rot(p, "head", -10 * h, 26 * scan, 0)
    rot(p, "neck", -4 * h, 8 * scan, 0)
    rot(p, "chest", -3 * h, 8 * scan, 0)
    rot(p, "upper_arm_right", 0, 0, 6 * h)
    return p


def wayfinder_point(t, e):
    """The Wayfinder turns its head first, then points the way with its long right arm, a hold, and a small beckon."""
    p = {}
    look = arrive(t, 0.8, 1.4, 0.1) * (1 - sst(5.8, 6.8, t))
    arm = arrive(t, 1.3, 2.0, 0.15) * (1 - sst(5.4, 6.4, t))
    rot(p, "head", -4 * look, -34 * look, 0)
    rot(p, "neck", 0, -10 * look, 0)
    rot(p, "chest", 0, -14 * arm, 0)
    rot(p, "torso", 0, -4 * arm, 0)
    rot(p, "upper_arm_right", -86 * arm, -30 * arm, -10 * arm)
    rot(p, "forearm_right", -6 * arm, 0, 0)
    rot(p, "hand_right", -10 * arm, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + 0.2 * arm, 1)
    beck = window(t, 3.8, 4.1, 4.7, 5.0)
    rot(p, "forearm_right", -40 * beck * max(0.0, wave(t, 0.5)), 0, 0)
    return p


def mourner_vigil(t, e):
    """The Mourner folds its hands before it, bows its veiled head and rocks, barely, as if keeping time for the dead."""
    p = {}
    h = sst(0.8, 2.0, t) * (1 - sst(6.0, 7.4, t))
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, -16 * h, 0, s * -12 * h)
        rot(p, "forearm_" + side, -58 * h, -s * 30 * h, 0)
        rot(p, "hand_" + side, -6 * h, -s * 20 * h, 0)
    rock = wave(t, 4.0) * window(t, 1.8, 2.6, 5.6, 6.4)
    rot(p, "head", 26 * h + 2 * rock, 0, 0)
    rot(p, "neck", 10 * h, 0, 0)
    rot(p, "chest", 6 * h + 2 * rock, 0, 0)
    rot(p, "torso", 3 * h + 1.5 * rock, 0, 0)
    rot(p, "halo", 10 * h, 0, 0)
    pos(p, "halo", 0, -1.5 * h, 0)
    return p


def mourner_grieve(t, e):
    """The Mourner raises a hand to its veiled face; its shoulders sink, lift on a shuddering breath, and sink again."""
    p = {}
    h = sst(0.8, 1.8, t) * (1 - sst(5.8, 7.0, t))
    rot(p, "upper_arm_right", 0, 0, 0)
    rot(p, "forearm_right", -140 * h, -30 * h, 0)
    rot(p, "hand_right", -50 * h, 0, 0)
    rot(p, "head", 18 * h, 8 * h, -6 * h)
    rot(p, "neck", 6 * h, 0, 0)
    sob = window(t, 2.4, 2.6, 4.6, 5.0) * max(0.0, wave(t, 0.7)) ** 2
    pos(p, "upper_arm_right", 0, 0.5 * sob, 0)
    pos(p, "upper_arm_left", 0, 0.6 * sob - 0.6 * h, 0)
    rot(p, "chest", 10 * h - 3 * sob, 0, 0)
    scl(p, "chest", 1 + 0.03 * sob, 1 + 0.02 * sob, 1 + 0.04 * sob)
    rot(p, "upper_arm_left", 4 * h, 0, -2 * h)
    return p


def elder_tendrils(t, e):
    """The Elder strokes its long chin tendrils, slowly, head lifted, as if remembering."""
    p = {}
    h = sst(0.8, 2.0, t) * (1 - sst(6.0, 7.2, t))
    stroke = window(t, 2.0, 2.4, 5.4, 5.8) * (0.5 + 0.5 * wave(t, 1.6))
    rot(p, "upper_arm_right", 10 * h, 0, -10 * h)
    rot(p, "forearm_right", -150 * h + 12 * stroke, -30 * h, 0)
    rot(p, "hand_right", -10 * h + 10 * stroke, 0, 0)
    pos(p, "upper_arm_right", 0, -0.6 * stroke, 0)
    rot(p, "head", -14 * h, 0, 6 * h)
    rot(p, "neck", -4 * h, 0, 0)
    rot(p, "upper_arm_left", 14 * h, 0, 0)
    rot(p, "forearm_left", -30 * h, 0, 0)
    return p


def elder_rest(t, e):
    """The Elder rests as on a staff that isn't there: hands stacked before it, knees soft, a deep slow breath, a
    tremor in the old hands."""
    p = {}
    h = sst(0.8, 2.2, t) * (1 - sst(6.0, 7.4, t))
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, -28 * h, 0, s * -10 * h)
        rot(p, "forearm_" + side, -40 * h, -s * 26 * h, 0)
        rot(p, "hand_" + side, -20 * h + 1.5 * wave(t, 0.23, s) * h, 0, 1.5 * wave(t, 0.31, s) * h)
    rot(p, "torso", 8 * h, 0, 0)
    rot(p, "chest", 4 * h - 2.5 * wave(t, 4.0) * h, 0, 0)
    pos(p, "pelvis", 0, -0.9 * h, 0)
    for side in ("right", "left"):
        rot(p, "thigh_" + side, -6 * h, 0, 0)
        rot(p, "shin_" + side, 11 * h, 0, 0)
        rot(p, "foot_" + side, -5 * h, 0, 0)
    rot(p, "head", -6 * h, 0, 0)
    return p


# ---------------------------------------------------------------- listening (a player close by)
def listen(t):
    """It turns to the player (the life layer aims the head) and listens: head tilted, the near hand lifted a little,
    open, as if it might answer; once the fingers stir."""
    p = idle(t)
    tilt = 9 + 3 * loop_noise(t, IL, 21)
    rot(p, "head", -3, 0, tilt)
    rot(p, "neck", -3, 0, 3)
    g = window(t, 2.8, 3.6, 5.6, 6.6)
    rot(p, "upper_arm_left", -12 - 8 * g, 0, -4)
    rot(p, "forearm_left", -26 - 22 * g, 10 * g, 0)
    rot(p, "hand_left", -8 + 6 * g * wave(t, 0.9), 20 * g, 0)
    rot(p, "chest", -2, 0, 0)
    return p


# ---------------------------------------------------------------- the stretch-phase walk
STRIDE = 26  # ticks: reach + follow (config first.reachTicks + first.followTicks, the defaults)
DASH = 21  # the tick of a stride the follow shows on screen (the server's 20, plus a tick of client lag)


def dash_shape(x):
    """The body's follow: up in 2.5 ticks, held, then settles back with one overshoot (x in ticks after the dash)."""
    x %= STRIDE
    if x < 2.5:
        return sst(0, 2.5, x)
    if x < 4.5:
        return 1.0
    u = x - 4.5
    return math.exp(-u / 1.4) * math.cos(u * math.pi / 3.2)


def stride_left(p_t, k):
    """One stride (p_t in ticks 0..26) leading with the left leg; k: amp, arm, stoop, low, bent, reach_arms."""
    amp = k["amp"]
    p = {}
    r = sst(3.5, 19.5, p_t) * (1 - sst(20.8, 24.5, p_t))
    u = clamp01((p_t - 3.0) / 15.0)
    lift = math.sin(math.pi * u) ** 2
    # the leading leg lifts, then reaches far ahead, lengthening, and sets its foot down
    th = -(40 * r + 14 * lift) * amp
    sh = 32 * lift * amp
    rot(p, "thigh_left", th, 0, -3 * r)
    rot(p, "shin_left", sh, 0, 0)
    rot(p, "foot_left", -(th + sh) - 8 * lift, 0, 0)
    grow = 1 + 0.3 * r * amp
    scl(p, "thigh_left", 1, grow, 1)
    scl(p, "foot_left", 1, 1 / grow, 1)
    # the stance leg angles back a little as the hips settle onto it
    rot(p, "thigh_right", 6 * r * amp, 0, -3 * r)
    rot(p, "foot_right", -6 * r * amp, 0, 0)
    # hips onto the stance leg, the leading hip forward; shoulders counter-rotate; the head keeps facing ahead
    pos(p, "pelvis", -0.9 * r, -0.5 * r, 0)
    rot(p, "pelvis", 0, 7 * r * amp, 3 * r)
    rot(p, "torso", -5 * r * amp, -3 * r * amp, -1 * r)
    rot(p, "chest", 0, -7 * r * amp, -1.5 * r)
    rot(p, "head", 3 * r, 3 * r * amp, 1 * r)
    # the opposite arm reaches ahead, lengthening, fingers first; the near arm swings back
    ra = k["arm"]
    rot(p, "upper_arm_right", -48 * r * ra, 0, 4 * r)
    scl(p, "upper_arm_right", 1, 1 + 0.3 * r * ra, 1)
    rot(p, "forearm_right", -12 * r * ra, 0, 0)
    rot(p, "hand_right", -14 * r * ra, 0, 0)
    rot(p, "upper_arm_left", 14 * r * amp, 0, -3 * r)
    rot(p, "forearm_left", -6 * r, 0, 0)
    # coil before the follow
    c = window(p_t, 18.5, 20.5, 20.8, 22.0)
    pos(p, "pelvis", 0, -0.8 * c, 0)
    rot(p, "torso", -3 * c, 0, 0)
    rot(p, "head", 2 * c, 0, 0)
    # the follow: the trailing leg kicks back as the body slides over the planted foot
    td = (p_t - DASH) % STRIDE
    kick = window(td, 0.5, 2.0, 2.8, 4.5) if p_t >= DASH else 0.0
    rot(p, "thigh_right", 28 * kick * amp, 0, 0)
    rot(p, "shin_right", 40 * kick * amp, 0, 0)
    rot(p, "foot_right", 15 * kick * amp, 0, 0)
    return p


def follow(T, k):
    """Everything the dash moves that is the same for either leg (and its settle runs into the next stride)."""
    td = (T - DASH) % STRIDE
    g = dash_shape(td)
    gl = dash_shape(td - 1.4)
    g1 = window(td, 0, 1.5, 3.5, 5.5)
    p = {}
    rot(p, "torso", 13 * g, 0, 0)
    rot(p, "chest", 4 * g, 0, 0)
    rot(p, "neck", -3 * g, 0, 0)
    rot(p, "head", -10 * g, 0, 0)
    for side in ("right", "left"):
        rot(p, "upper_arm_" + side, 22 * gl * k["amp"], 0, 0)
        rot(p, "forearm_" + side, -8 * gl, 0, 0)
        rot(p, "hand_" + side, 12 * dash_shape(td - 2.2), 0, 0)
    # a smear along the slide: it is a little out of phase while it moves that fast
    scl(p, "root", 1 - 0.07 * g1, 1, 1 + 0.16 * g1)
    pos(p, "halo", 0, -0.6 * gl, 3.0 * gl)
    rot(p, "halo", 10 * gl, 0, 0)
    rot(p, "tabard_front", 16 * gl, 0, 0)
    rot(p, "tabard_back", 18 * gl, 0, 0)
    for i, h in enumerate(HALOS):
        x = dash_shape(td - 1.8 - 0.4 * i)
        pos(p, h, 0, -0.7 * x, 0.8 * x)
        rot(p, h, 0, 0, (10 if i < 2 else -10) * x)
    return p


def walk_pose(t, k):
    T = t * 20.0
    n = int(T // STRIDE) % 2
    p_t = T % STRIDE
    s = stride_left(p_t, k)
    if n == 1:
        s = mirror(s)
    p = merge(s, follow(T, k))
    # the stance it walks in (stoop, crouch, arms held ahead) and the slow breath of a walk
    st = {}
    rot(st, "torso", k["stoop"], 0, 0)
    rot(st, "head", -k["stoop"] * 0.8, 0, 0)
    pos(st, "pelvis", 0, -k["low"], 0)
    for side in ("right", "left"):
        rot(st, "thigh_" + side, -k["bent"], 0, 0)
        rot(st, "shin_" + side, 2 * k["bent"], 0, 0)
        rot(st, "foot_" + side, -k["bent"], 0, 0)
        rot(st, "upper_arm_" + side, -k["reach_arms"], 0, 0)
        rot(st, "hand_" + side, -k["reach_arms"] * 0.3, 0, 0)
    rot(st, "halo", 0, 40 * k.get("halo_spin", 0) * wave(t, 2.6), 0)
    for i, h in enumerate(HALOS):
        pos(st, h, 0, 0.35 * wave(t, 1.3, i * 1.4), 0)
    return merge(p, st, breath(t, 1.3, 0.6))


WALK = {"amp": 1.0, "arm": 1.0, "stoop": 0.0, "low": 0.0, "bent": 0.0, "reach_arms": 0.0}
STALK = {"amp": 1.15, "arm": 0.5, "stoop": 13.0, "low": 1.5, "bent": 7.0, "reach_arms": 34.0, "halo_spin": 1}
ELDER = {"amp": 0.72, "arm": 0.6, "stoop": 7.0, "low": 0.5, "bent": 4.0, "reach_arms": 0.0}


# ---------------------------------------------------------------- reactions and one-shots
def mourn(t):
    """Bowed almost double over its folded hands, knees bent, rocking slowly; every few breaths a shudder; the halo sinks
    and dims behind it. Loops for as long as it mourns (6 s)."""
    L = 6.0
    p = contra(0.2)
    rock = wave(t, 3.0)
    rot(p, "torso", 16 + 5 * rock, 0, 0)
    rot(p, "chest", 10 + 3.5 * wave(t, 3.0, -0.6), 0, 0)
    rot(p, "neck", 8, 0, 0)
    rot(p, "head", 26 + 6 * wave(t, 3.0, -1.2), 0, -4)
    pos(p, "pelvis", 0, -1.4 + 0.2 * rock, 1.0)
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "thigh_" + side, -12, 0, 0)
        rot(p, "shin_" + side, 22, 0, 0)
        rot(p, "foot_" + side, -10, 0, 0)
        rot(p, "upper_arm_" + side, -30, 0, s * -12)
        rot(p, "forearm_" + side, -64, -s * 32, 0)
        rot(p, "hand_" + side, -10, -s * 24, 0)
    sob = max(0.0, wave(t, 0.6)) ** 2 * window(t, 3.4, 3.6, 4.6, 5.0)
    pos(p, "upper_arm_right", 0, 0.5 * sob, 0)
    pos(p, "upper_arm_left", 0, 0.5 * sob, 0)
    scl(p, "chest", 1 + 0.03 * sob, 1 + 0.02 * sob, 1 + 0.04 * sob)
    rot(p, "head", 3 * sob, 0, 0)
    rot(p, "halo", 18, 25 * wave(t, L), 0)
    pos(p, "halo", 0, -2.5, -0.5)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, -0.8 + 0.3 * wave(t, L / 2, i), 0)
        rot(p, h, 0, 0, (-14 if i < 2 else 14))
    return p


def offering(t):
    """An offering accepted: it draws its hands to its chest, then opens them out and up, palms up, presenting; a bow;
    the halo lifts and turns; and back, the arms floating down last. Upper body only: it may play over a walk."""
    p = {}
    gather = window(t, 0.1, 0.7, 0.8, 1.3)
    opn = arrive(t, 0.9, 1.6, 0.1) * (1 - sst(2.5, 3.3, t))
    bow = math.sin(math.pi * clamp01((t - 1.4) / 1.2)) ** 2
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, -26 * gather - 58 * opn, 0, s * (-14 * gather + 26 * opn))
        rot(p, "forearm_" + side, -86 * gather - 22 * opn, -s * 20 * gather, 0)
        rot(p, "hand_" + side, -10 * gather - 20 * opn, s * 70 * opn, 0)
        scl(p, "upper_arm_" + side, 1, 1 + 0.16 * opn, 1)
    rot(p, "chest", 4 * gather - 3 * opn + 8 * bow, 0, 0)
    rot(p, "head", 8 * gather - 8 * opn + 16 * bow, 0, 0)
    rot(p, "torso", 6 * bow, 0, 0)
    lift = sst(0.9, 1.8, t) * (1 - sst(2.6, 3.4, t))
    rot(p, "halo", 0, 90 * window(t, 0.9, 1.8, 2.4, 3.3), 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.6 * lift, 0)
    return p


def bow(t):
    """A greeting (1.9 s): a small lift, then it folds slowly from the hips, one long hand drawn to its chest and the
    other swept back, the head going down last; held, and up again, the head last."""
    p = {}
    lift = math.exp(-((t - 0.16) / 0.1) ** 2)
    down = arrive(t, 0.2, 0.75, 0.05) * (1 - sst(1.15, 1.75, t))
    head = arrive(t, 0.32, 0.88, 0.06) * (1 - sst(1.28, 1.88, t))
    rot(p, "torso", 24 * down - 3 * lift, 0, 0)
    rot(p, "chest", 14 * down - 3 * lift, 0, 0)
    rot(p, "neck", 8 * head, 0, 0)
    rot(p, "head", 22 * head - 6 * lift, 0, 0)
    rot(p, "upper_arm_right", -34 * down, 0, -10 * down)
    rot(p, "forearm_right", -96 * down, -28 * down, 0)
    rot(p, "hand_right", -8 * down, 0, 0)
    rot(p, "upper_arm_left", 26 * down, 0, -16 * down)
    rot(p, "forearm_left", -12 * down, 0, 0)
    rot(p, "halo", 14 * down, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 1.0 * lift - 1.2 * head, 0)
    return p


def nod(t):
    """A slow nod (1.5 s): the chin lifts a little, the head goes down and stays a moment, and comes up; the shoulders and
    the halo follow late. Head and shoulders only: it may play over any stand."""
    p = {}
    lift = math.exp(-((t - 0.18) / 0.11) ** 2)
    down = arrive(t, 0.24, 0.6, 0.05) * (1 - sst(0.85, 1.4, t))
    late = arrive(t, 0.32, 0.72, 0.03) * (1 - sst(0.9, 1.46, t))
    rot(p, "head", 26 * down - 7 * lift, 0, 0)
    rot(p, "neck", 12 * down - 3 * lift, 0, 0)
    rot(p, "chest", 6 * late, 0, 0)
    rot(p, "halo", 12 * late, 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 0.8 * lift - 1.0 * late, 0)
    return p


def flicker(t):
    """It slips out of phase for a moment: three jolts sideways (each a little smaller), squashed thin, the halo shards
    scattering, then it snaps back whole."""
    p = {}
    jolts = [(0.04, 2.6, 0.12), (0.2, -2.0, 0.1), (0.34, 1.2, 0.08)]
    x = sx = 0.0
    for t0, a, w in jolts:
        b = window(t, t0, t0 + 0.02, t0 + w - 0.02, t0 + w)
        x += a * b
        sx += abs(a) * 0.12 * b
    pos(p, "root", x, 0, 0)
    scl(p, "root", 1 - sx, 1 + 0.04 * sx, 1)
    for i, h in enumerate(HALOS):
        sc = window(t, 0.03, 0.1, 0.4, 0.6)
        pos(p, h, (1.5 if i >= 2 else -1.5) * sc, 0.8 * sc * (1 if i % 2 else -1), 0)
    rot(p, "head", 0, 0, 6 * settle(t, 0.45, 1, 3, 6))
    rot(p, "chest", 2 * settle(t, 0.45, 1, 2.5, 6), 0, 0)
    return p


def hurt(t):
    """Struck: the body jolts back and out of phase (squashed thin for an instant), the head whips after it, the arms
    fly out, the halo shards scatter; then it rights itself with a wobble."""
    p = {}
    j = window(t, 0.0, 0.04, 0.1, 0.22)
    rec = math.exp(-((t - 0.08) / 0.09) ** 2)
    rot(p, "torso", -9 * rec + 3 * settle(t, 0.18, 1, 2.2, 6), 0, 0)
    rot(p, "chest", -6 * rec, 0, 3 * rec)
    rot(p, "head", 10 * math.exp(-((t - 0.05) / 0.05) ** 2) - 12 * math.exp(-((t - 0.16) / 0.08) ** 2) + 4 * settle(t, 0.25, 1, 2.5, 6), 0, -6 * rec)
    pos(p, "pelvis", 0, -0.6 * rec, 1.0 * rec)
    scl(p, "root", 1 - 0.22 * j, 1, 1)
    for side, s in (("right", 1), ("left", -1)):
        rot(p, "upper_arm_" + side, -14 * rec, 0, s * 18 * rec)
        rot(p, "forearm_" + side, -16 * math.exp(-((t - 0.14) / 0.1) ** 2), 0, 0)
    for i, h in enumerate(HALOS):
        pos(p, h, (1.8 if i < 2 else -1.8) * rec, 0.9 * rec, 0)
    return p


def attack(t):
    """Against an Aberrant: it rears back and raises its long right arm high (anticipation), then strikes down and out,
    the arm lengthening into the blow and the left leg lunging; follows through past the target and recovers."""
    p = {}
    wind = sst(0.0, 0.42, t) * (1 - sst(0.42, 0.56, t))
    strike = sst(0.42, 0.56, t) * (1 - sst(0.85, 1.25, t))
    thru = window(t, 0.5, 0.62, 0.7, 1.1)
    rot(p, "torso", -12 * wind + 20 * strike + 4 * thru, -10 * wind + 12 * strike, 0)
    rot(p, "chest", -6 * wind + 8 * strike, -8 * wind + 8 * strike, 0)
    rot(p, "head", 10 * wind - 18 * strike, 10 * wind - 12 * strike, 0)
    rot(p, "upper_arm_right", -150 * wind - 50 * strike - 20 * thru, 0, 10 * wind)
    rot(p, "forearm_right", -30 * wind, 0, 0)
    rot(p, "hand_right", 20 * wind - 20 * strike, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + 0.12 * wind + 0.5 * strike, 1)
    rot(p, "upper_arm_left", 20 * wind - 20 * strike, 0, -10 * wind - 6 * strike)
    rot(p, "forearm_left", -30 * strike, 0, 0)
    lunge = sst(0.38, 0.55, t) * (1 - sst(0.9, 1.25, t))
    rot(p, "thigh_left", -30 * lunge, 0, 0)
    rot(p, "shin_left", 22 * lunge, 0, 0)
    rot(p, "foot_left", 8 * lunge, 0, 0)
    rot(p, "thigh_right", 16 * lunge, 0, 0)
    rot(p, "foot_right", -16 * lunge, 0, 0)
    pos(p, "pelvis", 0, -1.6 * lunge + 0.4 * wind, -1.0 * lunge)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 0.8 * wind, 1.2 * strike)
    return p


def death(t):
    """Death: a jolt, the knees buckle and it sinks to kneel, folds forward with one hand reaching for the ground;
    then it thins out of phase (flattening to nothing) while the halo shards drift up apart and fade. Holds."""
    p = {}
    hit = math.exp(-((t - 0.08) / 0.08) ** 2)
    kneel = sst(0.25, 1.0, t)
    fold = arrive(t, 0.9, 1.6, 0.08)
    fade = sst(1.7, 2.9, t)
    rot(p, "torso", -8 * hit + 30 * fold, 0, 4 * fold)
    rot(p, "chest", 16 * fold, 0, 0)
    rot(p, "head", 12 * hit + 30 * fold, 0, -10 * fold)
    pos(p, "pelvis", 0, -10.5 * kneel, 1.0 * kneel)
    for side in ("right", "left"):
        rot(p, "thigh_" + side, -8 * kneel, 0, 0)
        rot(p, "shin_" + side, 88 * kneel, 0, 0)
        rot(p, "foot_" + side, -2 * kneel, 0, 0)
    rot(p, "thigh_left", -10 * kneel, 0, -4 * kneel)
    rot(p, "upper_arm_right", -36 * fold, 0, 6 * fold)
    rot(p, "forearm_right", -12 * fold, 0, 0)
    rot(p, "hand_right", -10 * fold, 0, 0)
    rot(p, "upper_arm_left", -10 * fold + 12 * hit, 0, -10 * fold - 14 * hit)
    rot(p, "forearm_left", -30 * fold, 0, 0)
    scl(p, "root", 1 - 0.9 * fade, 1 + 0.05 * fade, 1 - 0.6 * fade)
    for i, h in enumerate(HALOS):
        pos(p, h, (i - 1.5) * 3 * fade, 6 * fade + 1.5 * kneel, 0)
        rot(p, h, 0, 0, (i - 1.5) * 30 * fade)
        scl(p, h, 1 - 0.6 * fade, 1 - 0.6 * fade, 1 - 0.6 * fade)
    return p


def main():
    c = {}
    c["idle"] = clip(IL, idle)
    c["idle_shift"] = clip(IL, over_idle(shift_extra, c=shift_weight))
    c["idle_glance"] = clip(IL, over_idle(glance_extra))
    c["consider"] = clip(IL, over_idle(consider_extra))
    c["idle_halo"] = clip(IL, over_idle(halo_extra))
    c["idle_sway"] = clip(IL, over_idle(sway_extra))
    c["idle_hands"] = clip(IL, over_idle(hands_extra))
    c["idle_reach"] = clip(IL, over_idle(reach_extra), fps=16)
    for name, fn in (("wellkeeper_vessel", wellkeeper_vessel), ("wellkeeper_watch", wellkeeper_watch),
                     ("mender_brace", mender_brace), ("mender_lens", mender_lens),
                     ("gatherer_basket", gatherer_basket), ("gatherer_forage", gatherer_forage),
                     ("wayfinder_lantern", wayfinder_lantern), ("wayfinder_point", wayfinder_point),
                     ("mourner_vigil", mourner_vigil), ("mourner_grieve", mourner_grieve),
                     ("elder_tendrils", elder_tendrils), ("elder_rest", elder_rest)):
        c["idle_" + name] = clip(IL, over_idle(fn))
    c["listen"] = clip(IL, listen)
    # 52 ticks, two strides; sampled every tick so the dash keeps its snap
    for name, k in (("stretch_walk", WALK), ("stalk", STALK), ("stretch_walk_elder", ELDER)):
        c[name] = clip(2.6, lambda t, k=k: walk_pose(t, k), steps=52)
    c["mourn"] = clip(6.0, mourn)
    c["offering"] = clip(3.4, offering, loop=False, fps=20)
    c["bow"] = clip(1.9, bow, loop=False, fps=24)
    c["nod"] = clip(1.5, nod, loop=False, fps=24)
    c["flicker"] = clip(0.7, flicker, loop=False, fps=40)
    c["hurt"] = clip(0.5, hurt, loop=False, fps=40)
    c["attack"] = clip(1.3, attack, loop=False, fps=30)
    c["death"] = clip(3.0, death, loop="hold", fps=20)
    for n, cl in c.items():
        check_loop(n, cl)
    write(M, c)


if __name__ == "__main__":
    main()
