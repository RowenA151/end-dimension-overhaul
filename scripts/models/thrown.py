#!/usr/bin/env python3
"""How each walker takes a blow (anim/GaitController plays these, by how hard it was thrown). No two do it alike: each is made of its own
key poses, out of its shape, its weight and its character.

stagger / regain   a plain hit: knocked back a step, then its feet under it again
reel / recover     a hard one: off its feet, down, and up again (the server keeps it where it lies meanwhile, anim/Floored)
pitch              struck from behind
rock               the ones too heavy to throw (HEAVY) take it standing

A pose names bones and how far they are off the idle stance. "arm_*" is a pair: written for the left one, the right one mirrors it (the
third number is how far out from the body). Bones further out arrive later, which is what makes a throw look like one. In the air the
body turns about its middle; on the ground the lowest part of it, whatever that is, lies on the ground.

Usage: python3 scripts/models/thrown.py [model ...]     (run it after a creature's own script and edge_clips.py)
"""
import sys

import numpy as np

import animcheck
import posekit as pk
from animlib import Base, base_of, write

IDLE = "idle"  # the pose all of it is written off (tossed.py: another)
DRAG = 0.012  # seconds each joint comes after the one it hangs on


def P(**bones):
    return bones


def both(a, *more):
    out = dict(a)
    for m in more:
        out.update(m)
    return out


def legs3(x, out, knee, shin=0.0, foot=0.0, pairs=(1, 2, 3)):
    """Crawler legs, all alike: forward (+) or back, how far out and up, and the bend of the outer joints."""
    p = {}
    for i in pairs:
        p["leg_*_%d_1" % i] = (0, x, out)
        p["leg_*_%d_2" % i] = (0, 0, knee)
        p["leg_*_%d_3" % i] = (0, 0, shin)
    return p


def feet7(swing, out, knee):
    p = {}
    for i in range(1, 8):
        p["leg_*_%d_1" % i] = (0, swing * (1 if i % 2 else -1), out)
        p["leg_*_%d_2" % i] = (0, 0, knee)
    return p


def small(swing, out, knee):
    p = {}
    for i in range(3):
        for s, k in (("l", 1), ("r", -1)):
            p["leg_%d_%s" % (i, s)] = (0, k * swing * (1, 0, -1)[i], -k * out)
            p["shin_%d_%s" % (i, s)] = (0, 0, -k * knee)
    return p


def body7(x=0.0, y=0.0, z=0.0):
    """One bend through the whole of the Chorus Crawler."""
    return {**{b: (-x, -y, z) for b in ("fore_2", "fore_1", "head")}, **{"tail_%d" % i: (x, y, z) for i in (1, 2, 3, 4)}}


def worm(front, back, twist=0.0):
    """The Vaulter's back: each half as four bends, head end first (minus lifts the head, plus lifts the tail's end)."""
    p = {b: (v, 0, twist) for b, v in zip(("seg_f1", "seg_f2", "seg_f3", "head"), front)}
    p.update({b: (v, 0, -twist) for b, v in zip(("seg_b1", "seg_b2", "seg_b3", "tail"), back)})
    return p


STAND = {}

# (length, [(second, pose)]). Reel, stagger and pitch hold their last pose until it lands; regain and recover begin in it.
MOVES = {}

# The Peeled: long, thin and limp. It folds round the blow like washing, sits down hard, and its head is the last thing to come up.
MOVES["peeled"] = {
    "stagger": [(0, STAND), (.08, P(pelvis=(6, 0, 0), torso=(26, 6, 0), head=(22, 0, 0), **{"upper_arm_*": (-38, 0, 6), "forearm_*": (-20, 0, 0)})),
                (.32, P(pelvis=(-8, 0, 0), torso=(12, 8, 4), head=(-14, 0, 8), thigh_right=(36, 0, 0), shin_right=(16, 0, 0), thigh_left=(-20, 0, 0), shin_left=(14, 0, 0),
                        upper_arm_left=(-46, 0, -10), upper_arm_right=(-16, 0, 26), **{"forearm_*": (-8, 0, 0)}))],
    "regain": [(.14, P(pelvis=(4, 0, 0), torso=(30, -4, -4), head=(34, 0, -10), thigh_right=(30, 0, 0), shin_right=(46, 0, 0), thigh_left=(-38, 0, 0), shin_left=(58, 0, 0),
                       **{"upper_arm_*": (-10, 0, 8)})),
               (.34, P(torso=(18, 0, 3), head=(36, 0, 6), thigh_right=(4, 0, 0), shin_right=(10, 0, 0), thigh_left=(-8, 0, 0), shin_left=(14, 0, 0), **{"upper_arm_*": (8, 0, 3)})),
               (.5, P(torso=(-3, 0, 0), head=(-8, 0, 0))), (.6, STAND)],
    "reel": [(0, STAND), (.07, P(torso=(38, 0, 0), head=(34, 0, 0), **{"upper_arm_*": (-74, 0, 0), "forearm_*": (-14, 0, 0), "thigh_*": (-34, 0, 2), "shin_*": (10, 0, 0)})),
             (.26, P(root=(-24, 0, 0), pelvis=(-6, 0, 4), torso=(26, 6, 0), head=(-30, 0, 10), thigh_left=(-66, 0, -4), thigh_right=(-44, 0, 6), shin_left=(26, 0, 0), shin_right=(44, 0, 0),
                     **{"upper_arm_*": (-104, 0, 6), "forearm_*": (-6, 0, 0)})),
             (.46, P(root=(-34, 0, 0), torso=(14, 4, 0), head=(-38, 0, 8), thigh_left=(-74, 0, -6), thigh_right=(-56, 0, 8), shin_left=(20, 0, 0), shin_right=(30, 0, 0),
                     **{"upper_arm_*": (-70, 0, 30), "forearm_*": (-12, 0, 0)}))],
    "recover": [(.1, P(root=(-30, 0, 0), torso=(4, 0, 0), head=(30, 0, 0), thigh_left=(-62, 0, -10), thigh_right=(-58, 0, 12), shin_left=(18, 0, 0), shin_right=(30, 0, 0),
                       **{"upper_arm_*": (92, 0, 26), "forearm_*": (-6, 0, 0)})),
                (.3, P(root=(-12, 0, 0), torso=(34, 0, 0), head=(44, 0, 8), thigh_left=(-84, 0, -8), thigh_right=(-84, 0, 8), shin_left=(80, 0, 0), shin_right=(92, 0, 0),
                       **{"upper_arm_*": (38, 0, 22), "forearm_*": (-14, 0, 0)})),
                (.56, P(pelvis=(10, 0, 0), torso=(44, 0, -6), head=(50, 0, -10), **{"thigh_*": (-56, 0, 4), "shin_*": (92, 0, 0), "upper_arm_*": (-24, 0, 4)})),
                (.82, P(torso=(26, 0, 3), head=(46, 0, 8), **{"thigh_*": (-10, 0, 0), "shin_*": (18, 0, 0), "upper_arm_*": (4, 0, 2)})),
                (.96, P(torso=(-4, 0, 0), head=(-12, 0, -4))), (1.1, STAND)],
    "pitch": [(0, STAND), (.08, P(torso=(-22, 0, 0), head=(-34, 0, 0), **{"upper_arm_*": (30, 0, 12)})),
              (.36, P(root=(16, 0, 0), torso=(8, 0, 6), head=(-20, 0, 6), thigh_left=(34, 0, 0), thigh_right=(-22, 0, 0), shin_left=(34, 0, 0), shin_right=(20, 0, 0),
                      **{"upper_arm_*": (66, 0, 24), "forearm_*": (-6, 0, 0)}))],
}

# The Wick: small, and its lantern comes first. The lamp goes up out of harm, whatever becomes of the rest.
MOVES["wick"] = {
    "stagger": [(0, STAND), (.07, P(spine=(16, 0, 0), head=(18, 0, 0), upper_arm_right=(16, 0, 0))),
                (.3, P(pelvis=(-10, 16, 0), spine=(-8, 14, -5), head=(-6, -12, 6), upper_arm_right=(-64, 0, 24), pole=(20, 0, 0), lamp_1=(-34, 0, 0), upper_arm_left=(-118, 0, -16),
                       forearm_left=(-52, 0, 0), cap=(-24, 0, 0), thigh_right=(28, 0, 0), shin_right=(30, 0, 0), thigh_left=(-30, 0, 0), shin_left=(20, 0, 0)))],
    "regain": [(.12, P(pelvis=(4, 6, 0), spine=(22, 6, 0), head=(-4, 0, 0), upper_arm_right=(-46, 0, 14), lamp_1=(30, 0, 0), upper_arm_left=(-104, 0, -10), forearm_left=(-58, 0, 0),
                       cap=(12, 0, 0), **{"thigh_*": (-40, 0, 4), "shin_*": (64, 0, 0)})),
               (.32, P(spine=(6, 0, 0), head=(16, 12, 0), upper_arm_right=(-34, 0, 4), lamp_1=(-16, 0, 0), upper_arm_left=(-46, 0, 0), forearm_left=(-52, 0, 0),
                       **{"thigh_*": (-6, 0, 0), "shin_*": (10, 0, 0)})),
               (.5, P(head=(10, 12, 0), upper_arm_right=(-12, 0, 0), lamp_1=(8, 0, 0))), (.62, STAND)],
    "reel": [(0, STAND), (.07, P(spine=(24, 0, 0), head=(26, 0, 0), upper_arm_right=(14, 0, 0), **{"thigh_*": (-20, 0, 0)})),
             (.26, P(root=(-26, 54, 0), spine=(8, 16, 0), head=(-18, -10, 10), upper_arm_right=(-104, 0, 34), pole=(10, 0, 0), lamp_1=(-46, 0, 0), lamp_2=(-20, 0, 0),
                     upper_arm_left=(-30, 0, -84), forearm_left=(-20, 0, 0), cap=(-34, 0, 0), thigh_left=(-64, 0, -6), thigh_right=(-40, 0, 10), shin_left=(52, 0, 0), shin_right=(24, 0, 0))),
             (.46, P(root=(-34, 38, 0), spine=(14, 6, 0), head=(16, 0, 0), upper_arm_right=(-120, 0, 18), lamp_1=(26, 0, 0), upper_arm_left=(36, 0, -44), cap=(-10, 0, 0),
                     **{"thigh_*": (-76, 0, 10), "shin_*": (16, 0, 0)}))],
    "recover": [(.1, P(root=(-14, 30, 0), pelvis=(-6, 0, 0), spine=(34, 0, 0), head=(28, 0, 0), upper_arm_right=(-128, 0, 14), pole=(-6, 0, 0), lamp_1=(44, 0, 0), lamp_2=(14, 0, 0), upper_arm_left=(44, 0, -26),
                       cap=(16, 0, 0), **{"thigh_*": (-84, 0, 14), "shin_*": (8, 0, 0)})),
                (.34, P(root=(-8, 20, 0), spine=(16, 0, 0), head=(-22, 10, 0), upper_arm_right=(-104, 0, 6), lamp_1=(-22, 0, 0), upper_arm_left=(26, 0, -20),
                        **{"thigh_*": (-86, 0, 10), "shin_*": (22, 0, 0)})),
                (.6, P(root=(0, 8, 0), pelvis=(8, 0, 0), spine=(34, 0, 0), head=(-10, 0, 0), upper_arm_right=(-66, 0, 0), pole=(24, 0, 0), lamp_1=(10, 0, 0), upper_arm_left=(-60, 0, 10), forearm_left=(-30, 0, 0),
                       thigh_left=(-92, 0, 0), shin_left=(96, 0, 0), thigh_right=(-20, 0, 0), shin_right=(98, 0, 0))),
                (.84, P(spine=(10, 0, 0), head=(18, 12, 0), upper_arm_right=(-36, 0, 0), pole=(6, 0, 0), upper_arm_left=(-52, 0, 4), forearm_left=(-40, 0, 0), **{"thigh_*": (-8, 0, 0), "shin_*": (14, 0, 0)})),
                (1.0, P(head=(12, 12, 0), upper_arm_right=(-14, 0, 0))), (1.15, STAND)],
    "pitch": [(0, STAND), (.08, P(spine=(-20, 0, 0), head=(-26, 0, 0), upper_arm_right=(-20, 0, 0))),
              (.34, P(root=(14, 0, 0), spine=(16, 0, 0), head=(-26, 0, 0), upper_arm_right=(-88, 0, 12), lamp_1=(-30, 0, 0), upper_arm_left=(40, 0, -48), cap=(18, 0, 0),
                      thigh_left=(30, 0, 0), shin_left=(40, 0, 0), thigh_right=(-40, 0, 0), shin_right=(26, 0, 0)))],
}

# The Stilled: a loaded back. The hod pulls it over, it goes down on a knee and a fist, and has to heave the load up again.
MOVES["stilled"] = {
    "stagger": [(0, STAND), (.09, P(torso=(12, 0, 0), chest=(8, 0, 0), head=(16, 0, 0), hod=(10, 0, 0))),
                (.32, P(pelvis=(-6, 0, 0), torso=(-10, 0, 4), chest=(-6, 0, 0), head=(12, 0, 0), hod=(-13, 0, 0), hod_stack=(-8, 0, 0), chain_1=(-22, 0, 0), thigh_right=(20, 0, 0), shin_right=(10, 0, 0),
                        thigh_left=(-14, 0, 0), **{"upper_arm_*": (-30, 0, 8), "forearm_*": (12, 0, 0)}))],
    "regain": [(.16, P(torso=(16, 0, -2), chest=(6, 0, 0), head=(-6, 0, 0), hod=(12, 0, 0), hod_stack=(6, 0, 0), chain_1=(16, 0, 0), thigh_right=(22, 0, 0), shin_right=(36, 0, 0), thigh_left=(-34, 0, 0),
                       shin_left=(46, 0, 0), **{"upper_arm_*": (-6, 0, 16)})),
               (.4, P(torso=(-5, 0, 0), chest=(-4, 0, 0), hod=(-5, 0, 0), head=(4, 0, 0), chain_1=(-8, 0, 0))), (.62, STAND)],
    "reel": [(0, STAND), (.09, P(torso=(18, 0, 0), head=(22, 0, 0), hod=(14, 0, 0), **{"upper_arm_*": (-20, 0, 0)})),
             (.3, P(root=(-20, 0, 0), torso=(-14, 0, 5), chest=(-8, 0, 0), head=(20, 0, 0), hod=(-26, 0, 0), hod_stack=(-14, 0, 0), chain_1=(-44, 0, 0), thigh_left=(-52, 0, -6), thigh_right=(-30, 0, 6),
                    shin_left=(30, 0, 0), shin_right=(20, 0, 0), upper_arm_left=(-88, 0, -20), upper_arm_right=(-60, 0, 44), **{"forearm_*": (-14, 0, 0)})),
             (.5, P(root=(-14, 0, 0), torso=(-4, 0, 5), head=(10, 0, 0), hod=(-20, 0, 0), hod_stack=(-10, 0, 0), chain_1=(-20, 0, 0), thigh_left=(-60, 0, -6), thigh_right=(0, 0, 6), shin_left=(44, 0, 0),
                    shin_right=(50, 0, 0), upper_arm_left=(-50, 0, -24), upper_arm_right=(-20, 0, 30)))],
    "recover": [(.12, P(pelvis=(12, 0, 0), torso=(28, 0, 6), chest=(10, 0, 0), head=(20, 0, 0), hod=(22, 0, 0), hod_stack=(12, 0, 0), chain_1=(24, 0, 0), thigh_left=(-86, 0, -4), shin_left=(84, 0, 0),
                        thigh_right=(-4, 0, 4), shin_right=(90, 0, 0), upper_arm_left=(-26, 0, -20), forearm_left=(-14, 0, 0), upper_arm_right=(-44, 0, 4), forearm_right=(4, 0, 0))),
                (.4, P(pelvis=(12, 0, 0), torso=(34, 0, 4), chest=(12, 0, 0), head=(28, 0, 0), hod=(4, 0, 0), thigh_left=(-88, 0, -4), shin_left=(88, 0, 0), thigh_right=(-6, 0, 4), shin_right=(94, 0, 0),
                       upper_arm_left=(-36, 0, -8), forearm_left=(-20, 0, 0), upper_arm_right=(-48, 0, 4))),
                (.66, P(pelvis=(8, 0, 0), torso=(20, 0, 0), head=(-10, 0, 0), hod=(-14, 0, 0), hod_stack=(-8, 0, 0), thigh_left=(-52, 0, 0), shin_left=(56, 0, 0), thigh_right=(6, 0, 0), shin_right=(46, 0, 0),
                        **{"upper_arm_*": (-18, 0, 6)})),
                (.94, P(torso=(-7, 0, 0), chest=(-5, 0, 0), hod=(8, 0, 0), head=(-4, 0, 0))), (1.2, STAND)],
    "pitch": [(0, STAND), (.1, P(torso=(-10, 0, 0), head=(-16, 0, 0), hod=(-12, 0, 0))),
              (.36, P(pelvis=(12, 0, 0), torso=(14, 0, 0), head=(-20, 0, 0), hod=(18, 0, 0), hod_stack=(10, 0, 0), thigh_left=(22, 0, 0), shin_left=(20, 0, 0), thigh_right=(-30, 0, 0), shin_right=(24, 0, 0),
                      **{"upper_arm_*": (-56, 0, 14), "forearm_*": (-10, 0, 0)}))],
}

# The First: it will not be seen sprawling. It slides back upright, a hand held out; struck hard it comes down on one knee and gathers its halo.
SCATTER = P(halo=(-26, 0, 0), halo_1=(0, 0, -50), halo_2=(0, 0, -24), halo_3=(0, 0, 24), halo_4=(0, 0, 50))
MOVES["the_first"] = {
    "stagger": [(0, STAND), (.08, P(chest=(9, 0, 0), head=(14, 0, 0), halo=(12, 0, 0))),
                (.34, P(pelvis=(-9, -14, 0), chest=(4, -10, 0), head=(6, 20, 0), halo=(-16, 0, 0), upper_arm_left=(-66, 0, -8), forearm_left=(-14, 0, 0), upper_arm_right=(26, 0, 20), tabard_front=(-34, 0, 0),
                        tabard_back=(-20, 0, 0), thigh_right=(26, 0, 0), shin_right=(10, 0, 0), thigh_left=(-22, 0, 0), shin_left=(6, 0, 0)))],
    "regain": [(.16, P(pelvis=(4, -10, 0), chest=(8, -6, 0), head=(-6, 14, 0), halo=(8, 0, 0), upper_arm_left=(-52, 0, -4), upper_arm_right=(16, 0, 14), tabard_front=(8, 0, 0), thigh_right=(20, 0, 0),
                       shin_right=(24, 0, 0), thigh_left=(-26, 0, 0), shin_left=(30, 0, 0))),
               (.46, P(chest=(-3, -2, 0), head=(-6, 4, 0), upper_arm_left=(-20, 0, 0))), (.7, STAND)],
    "reel": [(0, STAND), (.08, P(chest=(18, 0, 0), head=(24, 0, 0), halo=(18, 0, 0))),
             (.28, both(SCATTER, P(root=(-24, 0, 0), chest=(-8, 14, 0), head=(-14, 0, 0), upper_arm_left=(-78, 0, -30), upper_arm_right=(-34, 0, 58), forearm_left=(-20, 0, 0), forearm_right=(-30, 0, 0),
                                   tabard_front=(-50, 0, 0), tabard_back=(-30, 0, 0), thigh_left=(-40, 0, -3), thigh_right=(-14, 0, 3), shin_left=(26, 0, 0), shin_right=(38, 0, 0)))),
             (.48, both(SCATTER, P(root=(-12, 0, 0), chest=(6, 8, 0), head=(8, 0, 0), upper_arm_left=(-50, 0, -34), upper_arm_right=(-20, 0, 40), tabard_front=(-26, 0, 0), thigh_left=(-56, 0, -3), shin_left=(46, 0, 0),
                                   thigh_right=(6, 0, 3), shin_right=(56, 0, 0))))],
    "recover": [(.14, both(SCATTER, P(pelvis=(6, 0, 0), torso=(16, 0, 0), chest=(16, 0, 0), head=(26, 0, 0), halo=(22, 0, 0), upper_arm_left=(-44, 0, -22), forearm_left=(-50, 0, 0), upper_arm_right=(-24, 0, 10),
                                      tabard_front=(-60, 0, 0), thigh_left=(-88, 0, -3), shin_left=(88, 0, 0), thigh_right=(0, 0, 3), shin_right=(92, 0, 0)))),
                (.44, P(pelvis=(6, 0, 0), torso=(12, 0, 0), chest=(12, 0, 0), head=(20, 0, 0), halo=(4, 0, 0), halo_1=(0, 0, -20), halo_4=(0, 0, 20), upper_arm_left=(-40, 0, -8), forearm_left=(-56, 0, 0),
                        upper_arm_right=(-20, 0, 8), tabard_front=(-60, 0, 0), thigh_left=(-88, 0, -3), shin_left=(88, 0, 0), thigh_right=(0, 0, 3), shin_right=(92, 0, 0))),
                (.86, P(torso=(6, 0, 0), chest=(4, 0, 0), head=(-8, 0, 0), upper_arm_left=(-12, 0, -4), tabard_front=(-12, 0, 0), thigh_left=(-22, 0, 0), shin_left=(26, 0, 0), thigh_right=(6, 0, 0), shin_right=(18, 0, 0))),
                (1.05, P(chest=(-4, 0, 0), head=(-6, 0, 0))), (1.25, STAND)],
    "pitch": [(0, STAND), (.09, P(chest=(-12, 0, 0), head=(-18, 0, 0), halo=(-20, 0, 0))),
              (.36, P(pelvis=(8, 10, 0), chest=(10, 0, 0), head=(-14, 0, 0), halo=(22, 0, 0), upper_arm_left=(-44, 0, -26), upper_arm_right=(30, 0, 30), tabard_back=(40, 0, 0), thigh_left=(-34, 0, 0), shin_left=(20, 0, 0),
                      thigh_right=(26, 0, 0), shin_right=(20, 0, 0)))],
}

# The End Brewer: a round pot. It bowls over and rocks on its belly like a weeble, arms going, and the brew arrives a beat late.
MOVES["end_brewer"] = {
    "stagger": [(0, STAND), (.08, P(body=(12, 0, 0), liquid=(-16, 0, 0), head=(18, 0, 0))),
                (.3, P(body=(-20, 0, 8), liquid=(24, 0, -8), head=(10, 0, -6), leg_front_left=(-36, 0, 0), leg_front_right=(-26, 0, 0), leg_back=(14, 0, 0), **{"arm_*": (-20, 0, 62)}))],
    "regain": [(.12, P(body=(14, 0, -7), liquid=(-20, 0, 6), head=(-12, 0, 5), **{"arm_*": (0, 0, 40)})), (.28, P(body=(-8, 0, 5), liquid=(12, 0, -4), head=(8, 0, -4), **{"arm_*": (0, 0, 20)})),
               (.44, P(body=(4, 0, -2), liquid=(-6, 0, 2), head=(-3, 0, 0))), (.6, STAND)],
    "reel": [(0, STAND), (.07, P(body=(16, 0, 0), liquid=(-24, 0, 0), head=(26, 0, 0), **{"arm_*": (-40, 0, 20)})),
             (.28, P(root=(-62, 0, 14), liquid=(34, 0, 0), head=(22, 0, 0), leg_front_left=(-34, 0, -10), leg_front_right=(-20, 0, 12), leg_back=(24, 0, 0), arm_left=(-60, 0, -70), arm_right=(20, 0, 80))),
             (.48, P(root=(-94, 0, 8), liquid=(20, 0, 0), head=(16, 0, 0), leg_front_left=(-10, 0, -12), leg_front_right=(-34, 0, 12), leg_back=(-8, 0, 0), arm_left=(30, 0, -80), arm_right=(-50, 0, 60)))],
    "recover": [(.12, P(root=(-100, 0, -10), liquid=(-26, 0, 0), head=(26, 0, 0), leg_front_left=(-34, 0, -12), leg_front_right=(-8, 0, 12), leg_back=(16, 0, 0), arm_left=(-50, 0, -60), arm_right=(20, 0, 84))),
                (.3, P(root=(-58, 0, 8), liquid=(20, 0, 0), head=(-6, 0, 0), leg_front_left=(-8, 0, -12), leg_front_right=(-32, 0, 12), leg_back=(-14, 0, 0), arm_left=(24, 0, -84), arm_right=(-54, 0, 60))),
                (.48, P(root=(-84, 0, -6), liquid=(-18, 0, 0), head=(20, 0, 0), leg_front_left=(-36, 0, -8), leg_front_right=(-10, 0, 8), leg_back=(18, 0, 0), arm_left=(-60, 0, -60), arm_right=(20, 0, 80))),
                (.72, P(root=(24, 0, 4), liquid=(26, 0, 0), head=(-16, 0, 0), leg_back=(-16, 0, 0), **{"arm_*": (-30, 0, 60)})),
                (.9, P(root=(-10, 0, -3), liquid=(-16, 0, 0), head=(10, 0, 0), **{"arm_*": (0, 0, 30)})), (1.05, P(root=(4, 0, 0), liquid=(7, 0, 0), head=(-4, 0, 0))), (1.2, STAND)],
    "pitch": [(0, STAND), (.08, P(body=(-14, 0, 0), liquid=(18, 0, 0), head=(-20, 0, 0))),
              (.32, P(body=(28, 0, -6), liquid=(-26, 0, 0), head=(-22, 0, 0), leg_back=(40, 0, 0), leg_front_left=(16, 0, 0), leg_front_right=(24, 0, 0), **{"arm_*": (-50, 0, 66)}))],
}

# The Overfull Brewer: whatever happens, the cork. It wobbles round on its rim like a dropped plate, the hand slapping the cork back.
MOVES["overfull"] = {
    "stagger": [(0, STAND), (.08, P(body=(10, 0, 0), liquid=(-10, 0, 0), head=(12, 0, 0))),
                (.3, P(body=(-14, 0, -9), liquid=(14, 0, 8), head=(-4, 0, 6), cork=(0, 0, 0, 0, 2.4, 0), hand_up=(0, 0, 0, 0, 2.4, 0), arm_down=(-30, 0, -40), leg_l=(-30, 0, 0), leg_r=(-18, 0, 0), leg_b=(12, 0, 0)))],
    "regain": [(.1, P(body=(9, 0, 6, 0, -.6, 0), liquid=(-14, 0, -6), head=(8, 0, -4), arm_down=(10, 0, -24))), (.26, P(body=(-6, 0, 5), liquid=(10, 0, -5), cork=(0, 0, 0, 0, 1.2, 0), hand_up=(0, 0, 0, 0, 1.2, 0))),
               (.42, P(body=(3, 0, -3), liquid=(-5, 0, 3))), (.6, STAND)],
    "reel": [(0, STAND), (.07, P(body=(14, 0, 0), liquid=(-18, 0, 0), head=(16, 0, 0))),
             (.28, P(root=(-34, 40, -18), liquid=(26, 0, 8), cork=(0, 0, 14, 0, 4.5, 0), hand_up=(0, 0, 0, 0, 4.5, 0), head=(-6, 0, 10), arm_down=(-70, 0, -60), fore_down=(-20, 0, 0), leg_l=(-34, 0, 0), leg_r=(10, 0, 0),
                     leg_b=(26, 0, 0))),
             (.48, P(root=(-30, 70, 14), liquid=(18, 0, -8), cork=(0, 0, -10, 0, 3.0, 0), hand_up=(0, 0, 0, 0, 3.0, 0), head=(4, 0, -8), arm_down=(-30, 0, -80), leg_l=(6, 0, 0), leg_r=(-30, 0, 0), leg_b=(-14, 0, 0)))],
    "recover": [(.1, P(root=(-26, 80, 20), liquid=(-16, 0, -10), head=(14, 0, 0), arm_down=(20, 0, -60), leg_r=(-26, 0, 0), leg_b=(18, 0, 0))),
                (.24, P(root=(22, 74, 16), liquid=(14, 0, 8), cork=(0, 0, 0, 0, 2.5, 0), hand_up=(0, 0, 0, 0, 2.5, 0), head=(-10, 0, 0), arm_down=(-30, 0, -40), leg_l=(16, 0, 0))),
                (.38, P(root=(18, 60, -15), liquid=(-12, 0, 8), head=(6, 0, 6), arm_down=(-20, 0, -50))), (.52, P(root=(-14, 46, -11), liquid=(10, 0, -6), cork=(0, 0, 0, 0, 1.6, 0), hand_up=(0, 0, 0, 0, 1.6, 0), arm_down=(10, 0, -30))),
                (.66, P(root=(-9, 30, 8), liquid=(-7, 0, -4), arm_down=(-10, 0, -20))), (.8, P(root=(6, 16, 5), liquid=(5, 0, 3))), (.95, P(root=(2, 5, -3), body=(0, 0, 0, 0, -.8, 0))), (1.1, STAND)],
    "pitch": [(0, STAND), (.08, P(body=(-10, 0, 0), liquid=(12, 0, 0), head=(-12, 0, 0))),
              (.32, P(body=(20, 0, 8), liquid=(-20, 0, -6), head=(-10, 0, 0), cork=(0, 0, 0, 0, 3, 0), hand_up=(0, 0, 0, 0, 3, 0), arm_down=(-50, 0, -40), leg_b=(34, 0, 0), leg_l=(18, 0, 0), leg_r=(22, 0, 0)))],
}

# The Shardmole: low and wide. It digs its claws in and skids; a hard blow lands it on its own crystals, paws kneading the air.
MOVES["shardmole"] = {
    "stagger": [(0, STAND), (.07, P(body=(-6, 0, 0), head=(22, 0, 0), tail=(20, 0, 0))),
                (.28, P(body=(12, 6, 0), head=(-16, -6, 0), snout=(-12, 0, 0), tail=(-46, 0, 0), arm_l=(-44, 26, -14), arm_r=(-52, -26, 14), claw_l=(26, 0, 0), claw_r=(26, 0, 0), hind_l=(34, 0, -14), hind_r=(26, 0, 14)))],
    "regain": [(.12, P(body=(9, 4, 0), head=(-10, 0, 0), arm_l=(-36, 20, -10), arm_r=(-40, -20, 10), claw_l=(20, 0, 0), claw_r=(20, 0, 0), tail=(-20, 0, 0))),
               (.28, P(body=(-4, 0, 7), head=(0, -14, 10), tail=(6, 16, 0))), (.4, P(body=(-2, 0, -6), head=(0, 14, -10), tail=(0, -14, 0))), (.56, STAND)],
    "reel": [(0, STAND), (.07, P(body=(-14, 0, 0), head=(28, 0, 0), arm_l=(-40, 0, -30), arm_r=(-40, 0, 30))),
             (.26, P(root=(-40, 0, 96), head=(-18, 0, 0), tail=(-30, 0, 0), arm_l=(-20, 0, -60), arm_r=(20, 0, 60), hind_l=(-20, 0, -40), hind_r=(24, 0, 40))),
             (.44, P(root=(-8, 0, 172), head=(-26, 0, 0), tail=(24, 0, 0), arm_l=(20, 0, -50), arm_r=(-30, 0, 50), hind_l=(24, 0, -40), hind_r=(-20, 0, 40)))],
    "recover": [(.1, P(root=(6, 0, 186), head=(-34, 0, 0), arm_l=(-30, 0, -40), arm_r=(24, 0, 40), hind_l=(-24, 0, -30), hind_r=(26, 0, 30), tail=(-20, 0, 0))),
                (.24, P(root=(0, 0, 166), head=(-18, 12, 0), arm_l=(28, 0, -46), arm_r=(-32, 0, 46), hind_l=(26, 0, -34), hind_r=(-22, 0, 34), tail=(16, 0, 0))),
                (.38, P(root=(0, 0, 190), head=(-24, -12, 0), arm_l=(-30, 0, -46), arm_r=(28, 0, 46), hind_l=(-20, 0, -34), hind_r=(24, 0, 34))),
                (.6, P(root=(0, 0, 84), head=(10, 0, 0), tail=(-20, 0, 0), arm_l=(-20, 0, -20), arm_r=(10, 0, 50))),
                (.74, P(root=(0, 0, -10), body=(0, 0, 0, 0, -.6, 0), head=(14, 0, 0), arm_l=(0, 0, -30), arm_r=(0, 0, 30), hind_l=(0, 0, -20), hind_r=(0, 0, 20))),
                (.88, P(body=(0, 0, 9), head=(0, 14, -10), tail=(0, 16, 0))), (1.0, P(body=(0, 0, -7), head=(0, -12, 8), tail=(0, -14, 0))), (1.15, STAND)],
    "pitch": [(0, STAND), (.07, P(body=(8, 0, 0), head=(-20, 0, 0))), (.3, P(root=(26, 0, 0), head=(20, 0, 0), tail=(-50, 0, 0), arm_l=(40, 0, -30), arm_r=(40, 0, 30), hind_l=(50, 0, -10), hind_r=(44, 0, 10)))],
}

# The Shellless Shulker: jelly in a lost body. It splashes flat where it lands and wobbles up out of it.
MOVES["shellless_shulker"] = {
    "stagger": [(0, STAND), (.07, P(body=(0, 0, 0, 0, 0, 0, 1.1, .82, .8), dome=(16, 0, 0))),
                (.28, P(body=(-16, 0, 0, 0, 0, 0, .92, 1.08, 1.14), dome=(-26, 0, 6), tail=(34, 0, 0), foot_front_left=(-34, 0, 0), foot_front_right=(-46, 0, 0), foot_back_left=(20, 0, 0), foot_back_right=(10, 0, 0)))],
    "regain": [(.08, P(body=(4, 0, 0, 0, 0, 0, 1.14, .76, 1.14), dome=(10, 0, 0))), (.2, P(body=(0, 0, 4, 0, 0, 0, .94, 1.12, .94), dome=(-14, 0, 0))), (.32, P(body=(0, 0, -3, 0, 0, 0, 1.05, .93, 1.05), dome=(4, 0, 0))), (.5, STAND)],
    "reel": [(0, STAND), (.07, P(body=(0, 0, 0, 0, 0, 0, 1.16, .8, .66), dome=(24, 0, 0))),
             (.26, P(root=(-50, 0, 10), body=(0, 0, 0, 0, 0, 0, .9, 1.2, .94), dome=(-44, 0, 0), tail=(40, 0, 0), foot_front_left=(-40, 0, -10), foot_front_right=(-24, 0, 14), foot_back_left=(26, 0, -10), foot_back_right=(40, 0, 10))),
             (.44, P(root=(-84, 0, 14), body=(0, 0, 0, 0, 0, 0, .94, 1.1, 1), dome=(-22, 0, 0), tail=(-20, 0, 0), foot_front_left=(20, 0, -16), foot_front_right=(34, 0, 16), foot_back_left=(-30, 0, -14), foot_back_right=(-16, 0, 14)))],
    "recover": [(.07, P(root=(-92, 0, 4), body=(0, 0, 0, 0, 0, 0, 1.3, 1.25, .5), dome=(4, 0, 0), tail=(0, 0, 0))),
                (.22, P(root=(-84, 0, -10), body=(0, 0, 0, 0, 0, 0, .92, .94, 1.14), dome=(-24, 0, 0), foot_front_left=(-36, 0, 0), foot_front_right=(30, 0, 0), foot_back_left=(30, 0, 0), foot_back_right=(-36, 0, 0))),
                (.36, P(root=(-96, 0, 10), body=(0, 0, 0, 0, 0, 0, 1.1, 1.1, .84), dome=(-8, 0, 0), foot_front_left=(30, 0, 0), foot_front_right=(-36, 0, 0), foot_back_left=(-36, 0, 0), foot_back_right=(30, 0, 0))),
                (.58, P(root=(-40, 0, 0), body=(0, 0, 0, 0, 0, 0, .88, 1.2, .9), dome=(-30, 0, 0), tail=(20, 0, 0))),
                (.72, P(root=(6, 0, 0), body=(0, 0, 0, 0, 0, 0, 1.24, .66, 1.24), dome=(8, 0, 0))), (.84, P(body=(0, 0, 0, 0, 0, 0, .9, 1.16, .9), dome=(-14, 0, 0))),
                (.96, P(body=(0, 0, 0, 0, 0, 0, 1.06, .92, 1.06), dome=(5, 0, 0))), (1.1, STAND)],
    "pitch": [(0, STAND), (.07, P(body=(0, 0, 0, 0, 0, 0, 1.1, .84, .8), dome=(-20, 0, 0))), (.28, P(root=(34, 0, 0), body=(0, 0, 0, 0, 0, 0, .92, 1.08, 1.12), dome=(-44, 0, 0), tail=(-40, 0, 0), foot_front_left=(30, 0, 0),
                                                                                                foot_front_right=(40, 0, 0), foot_back_left=(44, 0, 0), foot_back_right=(30, 0, 0)))],
}

# The Scutter: plates. It rolls itself up before it lands (its own curl), and looks out feelers first.
RIPPLE = P(plate_2=(-9, 0, 0), plate_1=(-9, 0, 0), plate_0=(-9, 0, 0), head=(-10, 0, 0), plate_4=(9, 0, 0), plate_5=(9, 0, 0), plate_6=(9, 0, 0), tail=(12, 0, 0))
HUNCH = P(plate_2=(9, 0, 0), plate_1=(9, 0, 0), plate_0=(9, 0, 0), head=(14, 0, 0), plate_4=(-9, 0, 0), plate_5=(-9, 0, 0), plate_6=(-9, 0, 0), tail=(-12, 0, 0))
MOVES["scutter"] = {
    "stagger": [(0, STAND), (.06, both(HUNCH, small(0, 10, 10))), (.26, both(RIPPLE, small(26, 34, 20), P(body=(-10, 0, 10), antenna_l=(-30, 20, 0), antenna_r=(-30, -20, 0))))],
    "regain": [(.1, both(HUNCH, small(18, 24, -10), P(body=(0, 0, 0, 0, -.5, 0)))), (.24, both(small(-10, 6, 0), P(body=(0, 9, 0), antenna_l=(-20, 30, 0), antenna_r=(-20, 10, 0)))),
               (.36, P(body=(0, -8, 0), antenna_l=(10, -10, 0), antenna_r=(10, -30, 0))), (.5, STAND)],
    "reel": [(0, STAND), (.06, both(RIPPLE, small(20, 40, 20))), (.2, both({"=": "curled"}, P(root=(-80, 0, 0)))), (.44, both({"=": "curled"}, P(root=(-190, 0, 10))))],
    "recover": [(.1, both({"=": "curled"}, P(root=(-206, 0, 12)))), (.32, both({"=": "curled"}, P(root=(-70, 0, -9)))), (.46, both({"=": "curled"}, P(root=(16, 0, 4)))), (.58, both({"=": "curled"}, P(root=(-6, 0, 0)))),
                (.7, both({"=": "curled"}, P(root=(3, 0, 0)))), (.82, {"=": "curled"}), (1.0, {"=": "curled"})],
    "pitch": [(0, STAND), (.06, both(RIPPLE, small(0, 20, 0))), (.3, both(HUNCH, small(-30, 36, 20), P(root=(24, 0, -14))))],
}

# The Knucklebone: indoors in a blink. The house goes over, sits on its wall, tips back with a thump, and an eye comes out to look.
MOVES["knucklebone"] = {
    "stagger": [(0, STAND), (.06, P(body=(0, 0, 0, 0, 0, 1.2), head=(12, 0, 0))),
                (.26, both(small(-20, 26, 16), P(root=(-12, 0, 7), body=(8, 0, -6, 0, 0, 1.6), arm_l=(-70, -26, 0), arm_r=(-70, 26, 0), claw_l=(20, 0, 0), claw_r=(20, 0, 0), stalk_l=(44, 0, 0), stalk_r=(44, 0, 0))))],
    "regain": [(.1, both(small(16, 16, -6), P(root=(5, 0, -4), body=(0, 0, 3, 0, -.3, 1.2), arm_l=(-54, -24, 0), arm_r=(-54, 24, 0), stalk_l=(50, 0, 0), stalk_r=(50, 0, 0)))),
               (.28, P(root=(-2, 0, 2), body=(0, 0, 0, 0, 0, .6), arm_l=(-34, -18, 0), arm_r=(-34, 18, 0), stalk_l=(-8, 0, 0), stalk_r=(36, 0, 0))), (.44, P(arm_r=(-16, 8, 0), stalk_l=(-6, 0, 0), stalk_r=(-8, 0, 0))), (.6, STAND)],
    "reel": [(0, STAND), (.08, both({"=": "hidden"}, P(root=(-14, 0, 0)))), (.26, both({"=": "hidden"}, P(root=(-64, 0, 18)))), (.44, both({"=": "hidden"}, P(root=(-100, 0, 6))))],
    "recover": [(.08, both({"=": "hidden"}, P(root=(-86, 0, -5)))), (.18, both({"=": "hidden"}, P(root=(-92, 0, 2)))), (.3, both({"=": "hidden"}, P(root=(-90, 0, 0)))), (.42, both({"=": "hidden"}, P(root=(-78, 0, 0)))),
                (.52, both({"=": "hidden"}, P(root=(-96, 0, 0)))), (.7, both({"=": "hidden"}, P(root=(-44, 0, 0)))), (.79, both({"=": "hidden"}, P(root=(3, 0, 0)))), (.86, both({"=": "hidden"}, P(root=(-5, 0, 0)))),
                (.94, {"=": "hidden"}), (1.12, both(small(8, 20, -8), P(body=(0, 0, 0, 0, 0, 1.6), arm_l=(-30, -20, 0), arm_r=(-30, 20, 0), stalk_l=(-14, 0, 0), stalk_r=(50, 0, 0)))), (1.3, STAND)],
    "pitch": [(0, STAND), (.06, P(head=(-14, 0, 0), stalk_l=(-30, 0, 0), stalk_r=(-30, 0, 0))), (.28, both(small(24, 30, 10), P(root=(20, 0, -8), arm_l=(-30, 30, 0), arm_r=(-30, -30, 0), stalk_l=(50, 0, 0), stalk_r=(50, 0, 0))))],
}

# The Seam Crawler: all leg. A hard blow puts it on its back, legs shut like a dead spider's; then it isn't dead.
MOVES["seam_crawler"] = {
    "stagger": [(0, STAND), (.06, both(legs3(14, 12, 10), P(body=(8, 0, 0), abdomen=(16, 0, 0)))),
                (.26, both(legs3(30, 34, -26, -12), P(body=(-14, 0, 9), head=(14, 0, 0), abdomen=(-20, 8, 0))))],
    "regain": [(.1, both(legs3(16, 16, 6), P(body=(-4, 0, -4), abdomen=(18, 0, 0)))), (.24, both(legs3(-6, 4, 0), P(body=(3, 7, 0), abdomen=(-8, -8, 0)))), (.38, P(body=(0, -5, 0), abdomen=(4, 6, 0))), (.52, STAND)],
    "reel": [(0, STAND), (.06, both(legs3(20, 30, 0), P(body=(12, 0, 0), abdomen=(26, 0, 0)))), (.24, both(legs3(10, 46, -46, -24), P(root=(-20, 0, 88), abdomen=(-24, 0, 0)))),
             (.42, both(legs3(0, -62, -30, -24), P(root=(-8, 0, 170), abdomen=(20, 0, 0), head=(16, 0, 0))))],
    "recover": [(.08, both(legs3(0, -84, -34, -30), P(root=(4, 0, 184), abdomen=(26, 0, 0), head=(20, 0, 0)))), (.4, both(legs3(0, -92, -40, -36), P(root=(0, 0, 178), abdomen=(28, 0, 0), head=(22, 0, 0)))),
                (.5, both(legs3(18, -20, 20, 20), P(root=(0, 0, 160), abdomen=(-22, 0, 0)))), (.62, both(legs3(-14, -60, -10, -10), P(root=(0, 0, 80), abdomen=(-10, 0, 0)))),
                (.74, both(legs3(8, 22, 10), P(root=(0, 0, -8), abdomen=(14, 0, 0), head=(-10, 0, 0)))), (.9, both(legs3(0, 6, 4), P(body=(-3, 0, 2), abdomen=(-6, 0, 0)))), (1.05, STAND)],
    "pitch": [(0, STAND), (.06, both(legs3(-10, 10, 0), P(abdomen=(-20, 0, 0)))), (.28, both(legs3(-34, 36, -20), P(root=(18, 0, -10), abdomen=(-34, 0, 0), head=(-16, 0, 0))))],
}

# The Chainbound Crawler: plated, and tied to its chain, which goes out straight behind it, snatches, and brings it down on its side.
def chain(x, y=0.0):
    return {"chain_%d" % i: (x, y, 0) for i in range(1, 6)}


MOVES["chainbound_crawler"] = {
    "stagger": [(0, STAND), (.07, both(legs3(8, 6, 4), chain(-10), P(body=(5, 0, 0), plate_front=(-10, 0, 0)))), (.28, both(legs3(24, 20, -12), chain(7, 5), P(body=(-9, 0, -5), abdomen=(9, 0, 0), plate_front=(12, 0, 0), plate_back=(16, 0, 0))))],
    "regain": [(.12, both(legs3(10, 14, 8), chain(-8, -7), P(body=(4, 0, 2), abdomen=(-6, 0, 0), plate_front=(-8, 0, 0), plate_back=(-8, 0, 0)))), (.32, both(chain(4, 4), P(body=(-2, 0, 0), plate_back=(4, 0, 0)))), (.55, STAND)],
    "reel": [(0, STAND), (.07, both(legs3(14, 16, 0), chain(-14), P(body=(10, 0, 0), abdomen=(12, 0, 0)))), (.22, both(legs3(26, 38, -30, -10), chain(12), P(root=(-26, 0, 14), abdomen=(16, 0, 0), plate_front=(20, 0, 0), plate_back=(26, 0, 0)))),
             (.34, both(legs3(-18, -20, -10), chain(3), P(root=(6, 16, 50), abdomen=(-10, 0, 0), head=(-18, 0, 0)))), (.46, both(legs3(-8, -46, -20), chain(-10, 8), P(root=(0, 10, 76), abdomen=(-4, 0, 0), head=(-10, 0, 0))))],
    "recover": [(.08, both(legs3(6, -60, -20), chain(-6, 12), P(root=(0, 8, 92), plate_front=(-14, 0, 0), plate_back=(-16, 0, 0)))), (.3, both(legs3(-12, -44, 6), chain(-4, 8), P(root=(0, 8, 84), head=(-12, 0, 0)))),
                (.46, both(legs3(14, -62, -20), chain(-4, -8), P(root=(0, 4, 96), head=(10, 0, 0)))), (.7, both(legs3(0, 20, 16), chain(-6, -6), P(root=(0, 0, 22), abdomen=(8, 0, 0)))),
                (.84, both(legs3(4, 14, 8), chain(5, 6), P(root=(0, 0, -6), plate_front=(10, 0, 0), plate_back=(12, 0, 0)))), (1.0, both(chain(-3, -4), P(body=(-2, 0, 0), plate_back=(-5, 0, 0)))), (1.2, STAND)],
    "pitch": [(0, STAND), (.07, both(chain(-8), P(abdomen=(-10, 0, 0)))), (.3, both(legs3(-22, 24, -12), chain(-9, 5), P(root=(12, 0, 8), abdomen=(-18, 0, 0), plate_back=(20, 0, 0))))],
}

# The Chime Crawler: its weight is the crystal on its back end. That goes down first, and the rest hangs up in the air over it.
MOVES["chime_crawler"] = {
    "stagger": [(0, STAND), (.07, both(legs3(10, 8, 4), P(body=(6, 0, 0), crystals=(-12, 0, 0)))), (.28, both(legs3(20, 16, -10), P(body=(-22, 0, 0), abdomen=(16, 0, 0), crystals=(16, 0, 0), head=(12, 0, 0), **{"leg_*_1_1": (0, 26, 54), "leg_*_1_2": (0, 0, -14)})))],
    "regain": [(.12, both(legs3(8, 14, 8), P(body=(6, 0, 0), abdomen=(-9, 0, 0), crystals=(-12, 0, 0)))), (.26, P(body=(-3, 0, 0), crystals=(9, 0, 5), abdomen=(4, 0, 0))), (.38, P(crystals=(-6, 0, -4))), (.55, STAND)],
    "reel": [(0, STAND), (.07, both(legs3(14, 10, 0), P(body=(12, 0, 0), crystals=(-18, 0, 0)))), (.28, both(legs3(24, 40, -26), P(root=(-48, 0, 0), abdomen=(14, 0, 0), crystals=(16, 0, 0), head=(20, 0, 0)))),
             (.46, both(legs3(14, 44, -10), P(root=(-68, 0, 0), abdomen=(20, 0, 0), crystals=(10, 0, 0), head=(26, 0, 0))))],
    "recover": [(.08, both(legs3(20, 40, -20), P(root=(-74, 0, 0), abdomen=(36, 0, 0), crystals=(-14, 0, 6), head=(30, 0, 0)))), (.22, both(legs3(-6, 50, -30), P(root=(-70, 0, 10), abdomen=(28, 0, 0), crystals=(10, 0, -6), head=(10, 14, 0)))),
                (.38, both(legs3(24, 40, -16), P(root=(-72, 0, -10), abdomen=(30, 0, 0), crystals=(-6, 0, 5), head=(10, -14, 0)))), (.6, both(legs3(14, 40, -10), P(root=(-34, 0, 0), abdomen=(12, 0, 0), head=(-10, 0, 0)))),
                (.7, both(legs3(6, 20, 14), P(root=(6, 0, 0), crystals=(-20, 0, 0), abdomen=(-12, 0, 0)))), (.82, P(body=(-4, 0, 0), crystals=(13, 0, 6))), (.94, P(body=(2, 0, 0), crystals=(-8, 0, -5))), (1.1, STAND)],
    "pitch": [(0, STAND), (.07, P(abdomen=(-14, 0, 0), crystals=(16, 0, 0))), (.3, both(legs3(-20, 22, -8), P(root=(22, 0, 0), abdomen=(-20, 0, 0), crystals=(-18, 0, 0), head=(-20, 0, 0))))],
}

# The Chorus Crawler: a string of beads. The blow runs down it, it winds itself up on the way, and it uncoils a pair of legs at a time.
MOVES["chorus_crawler"] = {
    "stagger": [(0, STAND), (.06, both(body7(-6), feet7(0, 14, 0))), (.26, both(body7(5, 11), feet7(24, 34, 14), P(body=(-8, 0, 8), **{"antenna_*": (-30, 0, 20)})))],
    "regain": [(.1, both(body7(-4, -9), feet7(-14, 16, -6))), (.24, both(body7(0, 6), feet7(10, 6, 0))), (.38, body7(0, -3)), (.52, STAND)],
    "reel": [(0, STAND), (.06, both(body7(-10), feet7(0, 24, 0))), (.24, both(body7(0, 34), feet7(24, 44, 20), P(root=(-20, 30, 46)))), (.42, both(body7(0, 52), feet7(-24, 50, 26), P(root=(-6, 70, 84), **{"antenna_*": (20, 0, 0)})))],
    "recover": [(.08, both(body7(0, 58), feet7(10, 56, 30), P(root=(0, 80, 90)))), (.34, both(body7(0, 54), feet7(-16, 46, 10), P(root=(0, 76, 86)))),
                (.52, both({"head": (0, -14, 0), "fore_1": (0, -20, 0), "fore_2": (0, -30, 0), **{"tail_%d" % i: (0, 46, 0) for i in (1, 2, 3, 4)}}, feet7(20, 30, 6), P(root=(0, 56, 30)))),
                (.72, both({"head": (0, 10, 0), "fore_1": (0, 6, 0), "tail_1": (0, 8, 0), "tail_2": (0, 20, 0), "tail_3": (0, 34, 0), "tail_4": (0, 40, 0)}, feet7(-14, 12, 0), P(root=(0, 24, 0)))),
                (.92, both({"tail_3": (0, -10, 0), "tail_4": (0, -16, 0)}, feet7(8, 4, 0), P(root=(0, 6, 0)))), (1.1, STAND)],
    "pitch": [(0, STAND), (.06, body7(6)), (.28, both(body7(-9, -8), feet7(-26, 34, 10), P(root=(12, 0, -8))))],
}

# The Vaulter: a long beam of a thing. The front end is thrown up and the bend goes back through it; hard, it is stood on its tail and flops.
MOVES["vaulter"] = {
    "stagger": [(0, STAND), (.08, worm((8, 5, 3, 10), (0, 0, 0, 0))), (.32, worm((-16, -13, -9, 14), (-3, 0, 2, 4), 3))],
    "regain": [(.14, worm((7, 5, -2, -10), (9, 4, 0, 0))), (.3, worm((-4, 0, 3, 5), (-6, 7, 7, 2))), (.48, worm((0, 0, 0, -3), (2, -4, -5, -6))), (.66, STAND)],
    "reel": [(0, STAND), (.08, worm((12, 9, 6, 16), (0, 0, 0, 0))), (.28, both(worm((-20, -22, -20, 10), (4, 6, 8, 8), 5), P(root=(-20, 0, 0)))), (.48, both(worm((-15, -26, -30, -20), (8, 10, 12, 10), 8), P(root=(-36, 0, 0))))],
    "recover": [(.12, both(worm((-6, -14, -20, -26), (14, 12, 8, 4), 4), P(root=(-28, 0, 0)))), (.3, both(worm((9, 7, 2, -12), (8, 4, 0, 0)), P(root=(-4, 0, 0)))), (.4, both(worm((-7, -5, -2, 8), (-7, -3, 0, 0)), P(root=(0, 0, 0)))),
                (.58, worm((3, 5, 7, 6), (5, 9, 3, 0), 6)), (.76, worm((-3, -3, -8, -14), (0, -5, -8, -6), -6)), (.94, worm((0, 0, 0, 6), (0, 0, 3, 5))), (1.15, STAND)],
    "pitch": [(0, STAND), (.08, worm((0, 0, 0, -8), (-6, -4, 0, 0))), (.34, both(worm((6, 8, 8, -16), (14, 12, 9, 8), -3), P(root=(6, 0, 0))))],
}

# The Tear Frog: puffs up and skids on its belly; hard, it lands on its back, all belly, and kicks itself over.
def frogs(arm, thigh, shin, foot=(0, 0, 0), left=0.0):
    return {"arm_*": arm, "thigh_*": thigh, "shin_*": shin, "foot_*": foot, "thigh_left": (thigh[0] + left, thigh[1], -thigh[2])}


PUFF = P(sac_left=(0, 0, 0, 0, 0, 0, 1.5, 1.5, 1.5), sac_right=(0, 0, 0, 0, 0, 0, 1.5, 1.5, 1.5), sac_mid=(0, 0, 0, 0, 0, 0, 1.4, 1.4, 1.4))
MOVES["tear_frog"] = {
    "stagger": [(0, STAND), (.06, P(body=(0, 0, 0, 0, -.6, 0), head=(18, 0, 0))), (.26, both(PUFF, frogs((-56, 0, 40), (30, 0, 26), (-20, 0, 0)), P(body=(-12, 0, 6), head=(-8, 0, 0), throat=(0, 0, 0, 0, 0, 0, 1.2, 1.3, 1.2))))],
    "regain": [(.1, both(PUFF, frogs((-30, 0, 44), (8, 0, 24), (0, 0, 0)), P(body=(6, 0, 0, 0, -.6, 0)))), (.26, P(body=(-6, 0, 0), sac_left=(0, 0, 0, 0, 0, 0, .8, .8, .8), sac_right=(0, 0, 0, 0, 0, 0, .8, .8, .8), head=(8, 0, 0))), (.5, STAND)],
    "reel": [(0, STAND), (.06, P(body=(8, 0, 0), head=(24, 0, 0))), (.24, both(PUFF, frogs((-70, 0, 60), (40, 0, 30), (-60, 0, 0), (30, 0, 0)), P(root=(-84, 0, 10)))), (.42, both(PUFF, frogs((-40, 0, 80), (60, 0, 40), (-70, 0, 0), (40, 0, 0)), P(root=(-162, 0, 6), head=(-14, 0, 0))))],
    "recover": [(.08, both(frogs((-30, 0, 86), (50, 0, 44), (-50, 0, 0), (30, 0, 0)), P(root=(-180, 0, 0), belly=(0, 0, 0, 0, 0, 0, 1.12, .8, 1.12), head=(-20, 0, 0)))),
                (.24, both(PUFF, frogs((-50, 0, 70), (70, 0, 40), (-80, 0, 0), (40, 0, 0), -60), P(root=(-176, 0, 10), belly=(0, 0, 0, 0, 0, 0, 1.08, 1.2, 1.08)))),
                (.38, both(PUFF, frogs((-20, 0, 80), (20, 0, 40), (-20, 0, 0), (0, 0, 0), 60), P(root=(-176, 0, -10)))), (.5, both(frogs((-60, 0, 50), (80, 0, 20), (-90, 0, 0), (50, 0, 0)), P(root=(-150, 0, 0)))),
                (.66, both(frogs((-50, 0, 30), (20, 0, 20), (0, 0, 0)), P(root=(-60, 0, 0)))), (.78, both(PUFF, frogs((0, 0, 30), (0, 0, 16), (0, 0, 0)), P(root=(4, 0, 0), body=(4, 0, 0, 0, -.8, 0)))),
                (.94, P(body=(-5, 0, 0), head=(6, 0, 0))), (1.1, STAND)],
    "pitch": [(0, STAND), (.06, P(head=(-20, 0, 0))), (.28, both(PUFF, frogs((30, 0, 40), (56, 0, 16), (-60, 0, 0), (40, 0, 0)), P(root=(22, 0, 0), head=(-14, 0, 0))))],
}

# The ones nothing throws: the blow goes through what they carry.
HEAVY = {
    # The Yoked: the baskets swing on after it has stopped, one a beat behind the other.
    "yoked": [(0, STAND), (.08, P(pelvis=(5, 0, 0), head=(14, 0, 0), yoke=(-7, 0, 4))),
              (.26, P(pelvis=(-5, 0, 2), chest=(-4, 0, -3), neck=(-10, 0, 0), head=(-10, 0, 0), jaw=(16, 0, 0), yoke=(9, 0, -8), basket_left=(-34, 0, 6), basket_right=(-26, 0, 6), load=(-5, 0, 0), sack_2=(-9, 0, 0),
                      leash_1=(-24, 0, 0), upper_arm_left=(-10, 0, 0), forearm_left=(18, 0, 0))),
              (.48, P(pelvis=(2, 0, -1), neck=(6, 0, 0), head=(12, 0, 6), yoke=(-5, 0, 6), basket_left=(26, 0, -5), basket_right=(14, 0, -5), load=(3, 0, 0), leash_1=(16, 0, 0))),
              (.7, P(head=(0, 12, -8), yoke=(3, 0, -3), basket_left=(-14, 0, 3), basket_right=(-16, 0, 3))), (.9, P(head=(0, -9, 6), basket_left=(6, 0, 0), basket_right=(9, 0, 0))), (1.15, STAND)],
    # The Custodian: stone. The top turns with the blow, grinds, and is set square again, plate by plate.
    "custodian": [(0, STAND), (.07, P(chest=(4, 9, 0), head=(8, 12, 4), halo=(8, 0, 0))),
                  (.22, P(torso=(-5, 7, 2), chest=(-7, 13, 3), head=(-9, 20, 9), halo=(-16, 0, 0), halo_1=(0, 0, -16), halo_4=(0, 0, 16), upper_arm_left=(-22, 0, -14), forearm_left=(-14, 0, 0), upper_arm_right=(8, 0, 6),
                          tabard_front=(-15, 0, 0), thigh_right=(7, 0, 0), shin_right=(7, 0, 0), thigh_left=(-9, 0, 0), shin_left=(12, 0, 0))),
                  (.46, P(torso=(-3, 6, 1), chest=(-4, 12, 2), head=(4, 18, 9), halo=(6, 0, 0), upper_arm_left=(-10, 0, -8), thigh_left=(-5, 0, 0), shin_left=(7, 0, 0))), (.6, P(torso=(0, 5, 0), chest=(0, 4, 0), head=(4, 18, 9))),
                  (.74, P(chest=(2, -1, 0), head=(4, 14, 8))), (.86, P(head=(0, -3, 0), halo=(3, 0, 0))), (1.05, STAND)],
    # The Ingestor: a tub. It is tipped onto its back feet and the soup keeps going.
    "ingestor": [(0, STAND), (.08, P(body=(3, 0, 0), liquid=(-5, 0, 0))),
                 (.28, P(body=(-9, 0, 2), liquid=(9, 0, -3), mouth=(6, 0, 0), leg_front_left=(-26, 0, 0), leg_front_right=(-16, 0, 0), foot_front_left=(16, 0, 0), arm_left=(-20, 0, -50), arm_right=(-20, 0, 50), bud_left=(-20, 0, 0),
                         bud_right=(-20, 0, 0), breath_bud=(-14, 0, 0))),
                 (.5, P(body=(5, 0, -2, 0, -.8, 0), liquid=(-10, 0, 3), mouth=(-5, 0, 0), arm_left=(10, 0, -24), arm_right=(10, 0, 24), bud_left=(16, 0, 0), bud_right=(16, 0, 0), breath_bud=(10, 0, 0))),
                 (.72, P(body=(-2, 0, 0), liquid=(7, 0, -2), arm_left=(0, 0, -10), arm_right=(0, 0, 10))), (.92, P(body=(1, 0, 0), liquid=(-4, 0, 0))), (1.15, STAND)],
    # The Shellward: the lid claps to, the legs go in under it, and it looks out before it stands.
    "shellward": [(0, STAND), (.05, P(body=(-6, 0, 0, 0, -1.4, 0), lid=(-9, 0, 0), chain_l=(-20, 0, 0), chain_r=(-20, 0, 0))),
                  (.16, P(body=(-8, 0, 3, 0, -2, 0), lid=(3, 0, 0), chain_l=(30, 0, 0), chain_r=(24, 0, 0), leg_fl=(-36, 0, -6), leg_fr=(-36, 0, 6), shin_fl=(42, 0, 0), shin_fr=(42, 0, 0), leg_bl=(26, 0, -6), leg_br=(26, 0, 6),
                          shin_bl=(-30, 0, 0), shin_br=(-30, 0, 0))),
                  (.42, P(body=(0, 0, -2, 0, -2, 0), chain_l=(-14, 0, 0), chain_r=(-10, 0, 0), leg_fl=(-34, 0, -6), leg_fr=(-34, 0, 6), shin_fl=(42, 0, 0), shin_fr=(42, 0, 0), leg_bl=(28, 0, -6), leg_br=(28, 0, 6), shin_bl=(-32, 0, 0),
                          shin_br=(-32, 0, 0))),
                  (.62, P(body=(2, 0, 0, 0, -.8, 0), lid=(-12, 0, 0), chain_l=(8, 0, 0), chain_r=(8, 0, 0), leg_fl=(-14, 0, 0), leg_fr=(-14, 0, 0), shin_fl=(18, 0, 0), shin_fr=(18, 0, 0))), (.8, P(body=(-1, 0, 0), lid=(4, 0, 0))), (1.0, STAND)],
}

CH = ("rotation", "position", "scale")


def spread(pose, m):
    """A written pose as {(bone, channel): vector}: pairs mirrored, "=" taken from the first frame of one of its own clips (as offsets)."""
    out = {}
    pose = dict(pose)
    own = pose.pop("=", None)
    if own:
        base, idle = base_of(m, own), base_of(m, IDLE)
        for bone, ch in {*base.tracks, *idle.tracks}:
            rest = np.ones(3) if ch == "scale" else np.zeros(3)
            a = np.array(base.at(bone, ch, 0.0)) if (bone, ch) in base.tracks else rest
            b = np.array(idle.at(bone, ch, 0.0)) if (bone, ch) in idle.tracks else rest
            out[bone, ch] = a / np.where(b == 0, 1, b) if ch == "scale" else a - b
    for bone, v in pose.items():
        v = tuple(v) + ((0, 0, 0, 0, 0, 0, 1, 1, 1)[len(v):] if len(v) < 9 else ())
        for name, k in ([(bone.replace("*", "left"), 1), (bone.replace("*", "right"), -1)] if "*" in bone else [(bone, None)]):
            r, d, s = np.array(v[:3], float), np.array(v[3:6], float), np.array(v[6:], float)
            if k:
                r = r * (1, k, -k)
                d = d * (k, 1, 1)
            for ch, w in zip(CH, (r, d, s)):
                if "*" in bone and (name, ch) in out and any(name == b for b in pose):
                    continue
                out[name, ch] = out.get((name, ch), 0) + w if own and ch != "scale" else w
    return out


class Track:
    """Key poses as one smooth motion: no stop at a key it only passes through, a stop where it turns back."""

    def __init__(self, m, keys, depth):
        self.keys = [(t, spread(p, m)) for t, p in keys]
        self.names = {n for _, p in self.keys for n in p}
        self.depth = depth
        self.end = self.keys[-1][0]
        self.late = max([depth.get(b, 0) for b, _ in self.names] + [0]) * DRAG

    def value(self, n, t):
        t = max(0.0, t - self.depth.get(n[0], 0) * DRAG)
        rest = np.ones(3) if n[1] == "scale" else np.zeros(3)
        ts = [k[0] for k in self.keys]
        vs = [k[1].get(n, rest) for k in self.keys]
        if t >= ts[-1]:
            return vs[-1]
        i = max(j for j in range(len(ts)) if ts[j] <= t)

        def slope(j):
            if j in (0, len(ts) - 1):
                return np.zeros(3)
            a, b = (vs[j] - vs[j - 1]) / (ts[j] - ts[j - 1]), (vs[j + 1] - vs[j]) / (ts[j + 1] - ts[j])
            return np.where(a * b > 0, 2 * a * b / np.where(a + b == 0, 1, a + b), 0)
        h = ts[i + 1] - ts[i]
        u = (t - ts[i]) / h
        return ((2 * u ** 3 - 3 * u ** 2 + 1) * vs[i] + (u ** 3 - 2 * u ** 2 + u) * h * slope(i) + (3 * u ** 2 - 2 * u ** 3) * vs[i + 1] + (u ** 3 - u ** 2) * h * slope(i + 1))


class Body:
    def __init__(self, m):
        self.m, self.rig = m, animcheck.Rig(m)
        self.points = {n: animcheck.corners(g) for n, g in self.rig.bones.items() if g.get("cubes")}
        idle = base_of(m, IDLE)
        self.stance = {}
        for bone, ch in idle.tracks:
            self.stance.setdefault(bone, {})[ch] = list(idle.at(bone, ch, 0.0))
        self.floor, self.mid = self.measure(self.stance)

    def depth(self):
        d = {}
        for n in self.rig.bones:
            k, b = 0, self.rig.bones[n]
            while b.get("parent"):
                k, b = k + 1, self.rig.bones[b["parent"]]
            d[n] = max(0, k - 1)
        return d

    def measure(self, pose):
        """Its lowest point, and the middle of it."""
        c = Base(pk.clip(0.1, lambda t: pose, loop=False))
        at = self.rig.matrices(c.tracks, 0.0)
        low, mid, weight = 1e9, np.zeros(3), 0.0
        for n, pts in self.points.items():
            if abs(np.linalg.det(at[n][:3, :3])) < 1e-3:
                continue
            w = (at[n] @ pts)[:3]
            low = min(low, float(w[1].min()))
            for i in range(0, w.shape[1], 8):
                box, own = w[:, i:i + 8], pts[:3, i:i + 8]
                v = max(float(np.prod(np.ptp(own, axis=1))), 0.01)
                mid += v * box.mean(axis=1)
                weight += v
        return low, mid / weight

    def frame(self, track, t, flying):
        p = pk.merge(self.stance)
        for n in track.names:
            if n[0] in self.rig.bones:
                pk.put(p, n[0], n[1], [float(x) for x in track.value(n, t)])
        turned = p.get("root", {}).get("rotation", [0, 0, 0])
        tip = min(1.0, max(abs((turned[0] + 180) % 360 - 180), abs((turned[2] + 180) % 360 - 180)) / 30)
        low, mid = self.measure(p)
        dz, dx = tip * (self.mid[2] - mid[2]), tip * (self.mid[0] - mid[0])
        dy = self.floor - low
        if flying:  # about its middle, but never into the ground
            dy = max(dy, tip * (self.mid[1] - mid[1]))
        pk.pos(p, "root", float(-dx), float(dy), float(dz))
        return p


def main(models):
    for m in models:
        body = Body(m)
        depth = body.depth()
        clips = {}

        def make(name, keys, flying):
            track = Track(m, keys, depth)
            clips[name] = pk.clip(track.end + track.late, lambda t: body.frame(track, t, flying), loop="hold", fps=30)
        if m in HEAVY:
            make("rock", HEAVY[m], False)
        else:
            moves = MOVES[m]
            for name in ("stagger", "reel", "pitch"):
                make(name, moves[name], True)
            make("regain", [(0, moves["stagger"][-1][1])] + moves["regain"], False)
            make("recover", [(0, moves["reel"][-1][1])] + moves["recover"], False)
        write(m, clips)


if __name__ == "__main__":
    main(sys.argv[1:] or [*MOVES, *HEAVY])
