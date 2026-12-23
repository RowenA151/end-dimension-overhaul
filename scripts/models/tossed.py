#!/usr/bin/env python3
"""How each creature that flies, swims or clings takes a blow (anim/Tossed, anim/GaitController.FLYERS). There is no ground to land on, so
each clip holds the whole of it: struck, carried off, and right way up again. No two do it alike.

stagger   a plain hit
reel      a hard one: it tumbles, out of its own control (config thrown.tumbleTicks; the clip is played in that time)
pitch     struck from behind

Poses are written as in thrown.py, off the pose it hangs in (REST). A body that goes right over ends a full turn on; the clip's last key
takes the turn off again, unseen, so nothing whirls back.

Usage: python3 scripts/models/tossed.py [model ...]     (run it after a creature's own scripts)
"""
import sys

import posekit as pk
import thrown
from animlib import write
from thrown import P, STAND, Track, both

MOVES, REST = {}, {}


def legs(prefix, joints, *bends):
    """One bend for each joint of a chain."""
    return {prefix % j: b if isinstance(b, tuple) else (b, 0, 0) for j, b in zip(joints, bends)}


def ropes(n, a, b, c, turn=0.0):
    """The Puffwisp's tendrils, each its three joints."""
    return {"tendril_%d_%d" % (i, j): (v, 0, turn) for i in range(1, n + 1) for j, v in zip((1, 2, 3), (a, b, c))}


# The Breath Grazer: a balloon with three more on strings. The sacs arrive after it, then pull it on.
REST["breath_grazer"] = "idle"


def sacs(x, z, bend=0.0):
    return {"tether_left_a": (x, 0, z), "tether_right_a": (x, 0, -z), "tether_top_a": (x, 0, 0), "tether_left_b": (bend, 0, 0), "tether_right_b": (bend, 0, 0), "tether_top_b": (bend, 0, 0)}


MOVES["breath_grazer"] = {
    "stagger": [(0, STAND), (.08, both(sacs(-34, 6, -20), P(body=(12, 0, 0, 0, 0, 0, 1.12, 1.06, .8), head=(26, 0, 0), wing_left=(0, 30, -20), wing_right=(0, -30, 20)))),
                (.26, both(sacs(40, 16, 26), P(body=(-20, 0, 6, 0, 0, 0, .95, .98, 1.1), head=(-20, 0, 0), tail=(30, 0, 0), wing_left=(0, -24, 40), wing_right=(0, 24, -40)))),
                (.46, both(sacs(-18, 4, -16), P(body=(8, 0, -4), head=(12, 8, 0), tail=(-14, 0, 0), wing_left=(0, 10, -30), wing_right=(0, -10, 30)))),
                (.66, both(sacs(8, 0, 6), P(body=(-3, 0, 2), wing_left=(0, 0, 16), wing_right=(0, 0, -16)))), (.85, STAND)],
    "reel": [(0, STAND), (.08, both(sacs(-50, 8, -30), P(body=(16, 0, 0, 0, 0, 0, 1.2, 1.08, .68), head=(34, 0, 0)))),
             (.28, both(sacs(60, 40, 50), P(root=(-120, 0, 14), head=(30, 0, 0), tail=(40, 0, 0), lid=(20, 0, 0), wing_left=(0, 40, 60), wing_right=(0, -40, -60)))),
             (.5, both(sacs(80, -30, 60), P(root=(-250, 0, -10), head=(20, 0, 0), tail=(-30, 0, 0), wing_left=(0, -30, -50), wing_right=(0, 30, 50)))),
             (.7, both(sacs(-50, 20, -40), P(root=(-348, 0, 6), body=(0, 0, 0, 0, 0, 0, 1.1, .9, 1.06), head=(-24, 0, 0), wing_left=(0, 0, 58), wing_right=(0, 0, -58)))),
             (.84, both(sacs(34, 10, 30), P(root=(-372, 0, 0), head=(14, 12, 0), wing_left=(0, 0, -44), wing_right=(0, 0, 44)))),
             (1.0, both(sacs(-14, 0, -10), P(root=(-356, 0, -4), head=(0, -14, 0), wing_left=(0, 0, 36), wing_right=(0, 0, -36)))), (1.2, P(root=(-360, 0, 0)))],
    "pitch": [(0, STAND), (.08, both(sacs(30, 0, 20), P(body=(-12, 0, 0, 0, 0, 0, 1.1, 1.04, .84), head=(-24, 0, 0)))),
              (.28, both(sacs(-70, 8, -50), P(body=(38, 0, 0), head=(-10, 0, 0), tail=(-40, 0, 0), wing_left=(0, -50, 30), wing_right=(0, 50, -30)))),
              (.52, both(sacs(30, 14, 20), P(body=(-14, 0, 0), head=(-10, 0, 0), wing_left=(0, 20, -30), wing_right=(0, -20, 30)))), (.85, STAND)],
}

# The Chorus Moth: weighs nothing. Its wings shut on it and it spins off like a leaf until it finds the beat again.
REST["chorus_moth"] = "hover"


def wings(f, h=None, sweep=0.0):
    """How far both pairs are up."""
    h = f if h is None else h
    p = {}
    for s, k in (("l", 1), ("r", -1)):
        p["wing_f_" + s] = (0, k * sweep, k * f)
        p["wing_h_" + s] = (0, k * sweep * .5, k * h)
        p["wing_f_%s_tip" % s] = (0, 0, k * f * .3)
    return p


FEET = {"leg_%d_%s" % (i, s): ((-1) ** i * 26, 0, k * 18) for i in range(3) for s, k in (("l", 1), ("r", -1))}
MOVES["chorus_moth"] = {
    "stagger": [(0, STAND), (.06, both(wings(70), P(body=(18, 0, 0), abdomen_1=(-24, 0, 0)))), (.18, both(wings(-46, -30), FEET, P(root=(-34, 0, 24), abdomen_1=(30, 0, 0), antenna_l=(40, 0, 0), antenna_r=(40, 0, 0)))),
                (.28, both(wings(60, 50), P(root=(-20, 30, -16), abdomen_1=(12, 0, 0)))), (.38, both(wings(-30), P(root=(6, 20, 14)))), (.48, both(wings(46), P(root=(4, 6, -8)))), (.58, wings(-16)), (.7, STAND)],
    "reel": [(0, STAND), (.06, both(wings(84), P(body=(24, 0, 0)))), (.22, both(wings(80, 74, 30), FEET, P(root=(-60, 130, 60), abdomen_1=(34, 0, 0), abdomen_2=(24, 0, 0)))),
             (.42, both(wings(66, 80, 40), P(root=(-20, 300, -56), abdomen_1=(40, 0, 0), abdomen_2=(26, 0, 0), antenna_l=(50, 0, 0), antenna_r=(50, 0, 0)))),
             (.6, both(wings(-20, 70, 10), FEET, P(root=(30, 460, 50), abdomen_1=(10, 0, 0)))), (.72, both(wings(74), P(root=(-24, 590, -34), abdomen_1=(-20, 0, 0)))),
             (.82, both(wings(-50), P(root=(-12, 660, 18), abdomen_1=(20, 0, 0)))), (.92, both(wings(66), P(root=(6, 700, -10)))), (1.02, both(wings(-36), P(root=(0, 720, 6)))),
             (1.1, both(wings(30), P(root=(0, 720, 0)))), (1.2, P(root=(0, 720, 0)))],
    "pitch": [(0, STAND), (.06, both(wings(-50), P(body=(-20, 0, 0)))), (.2, both(wings(76, 70, -30), FEET, P(root=(64, 0, 20), abdomen_1=(-34, 0, 0)))), (.32, both(wings(-40), P(root=(30, -20, -20)))),
              (.42, both(wings(60), P(root=(-10, 0, 10)))), (.54, wings(-20)), (.7, STAND)],
}

# The Puffwisp: a bubble. The blow goes in as a dent and out as a ring, and hard enough it goes over inside its own tendrils.
REST["puffwisp"] = "idle"
MOVES["puffwisp"] = {
    "stagger": [(0, STAND), (.08, both(ropes(5, -20, -24, -20), P(sac=(0, 0, 0, 0, 0, 0, 1.16, 1.1, .66), frill=(12, 0, 0)))),
                (.24, both(ropes(5, 34, 30, 24), P(body=(-30, 0, 0), sac=(0, 0, 0, 0, 0, 0, .84, .96, 1.24), frill=(20, 0, 0)))),
                (.42, both(ropes(5, 6, 24, 30), P(body=(14, 0, 5), sac=(0, 0, 0, 0, 0, 0, 1.12, 1.02, .9)))), (.6, both(ropes(5, -10, -6, 8), P(body=(-6, 0, -3), sac=(0, 0, 0, 0, 0, 0, .96, 1, 1.05)))), (.9, STAND)],
    "reel": [(0, STAND), (.07, both(ropes(5, -34, -30, -20), P(sac=(0, 0, 0, 0, 0, 0, 1.3, 1.14, .5), frill=(20, 0, 0)))),
             (.26, both(ropes(5, 60, 50, 40), P(root=(-110, 0, 0), sac=(0, 0, 0, 0, 0, 0, .8, 1.2, 1.1), frill=(0, 0, 0, 0, 0, 0, 1.3, .8, 1.3)))),
             (.46, both(ropes(5, 120, 60, 40), P(root=(-205, 0, 16), sac=(0, 0, 0, 0, 0, 0, 1.12, .84, 1.12), frill=(0, 0, 0, 0, 0, 0, 1.4, .7, 1.4)))),
             (.7, both(ropes(5, 90, 70, 60), P(root=(-290, 0, -10), sac=(0, 0, 0, 0, 0, 0, .94, 1.06, .94)))), (.86, both(ropes(5, -40, 10, 40), P(root=(-374, 0, 4), sac=(0, 0, 0, 0, 0, 0, 1.2, .74, 1.2)))),
             (1.0, both(ropes(5, 16, -14, -20), P(root=(-356, 0, 0), sac=(0, 0, 0, 0, 0, 0, .88, 1.16, .88)))), (1.12, both(ropes(5, -4, 6, 8), P(root=(-360, 0, 0), sac=(0, 0, 0, 0, 0, 0, 1.05, .95, 1.05)))),
             (1.3, P(root=(-360, 0, 0)))],
    "pitch": [(0, STAND), (.08, both(ropes(5, 24, 20, 16), P(sac=(0, 0, 0, 0, 0, 0, 1.14, 1.08, .7)))), (.26, both(ropes(5, -44, -36, -30), P(body=(40, 0, 0), sac=(0, 0, 0, 0, 0, 0, .86, .98, 1.2)))),
              (.5, both(ropes(5, 10, -20, -30), P(body=(-12, 0, 0), sac=(0, 0, 0, 0, 0, 0, 1.08, .98, .96)))), (.9, STAND)],
}

# The Deepwisp: a flower. Struck, it shuts, goes over as a closed bud, and opens petal by petal once it is still.
REST["deepwisp"] = "sink"


def bud(shut, late=0.0, thread=0.0, arm=0.0):
    """How far its laps are closed; {@code late}: the far ones less."""
    p = {}
    for i in range(1, 9):
        s = shut - late * ((i * 3) % 8) / 8
        p["lap_%d_fold" % i] = (s * .8, 0, 0)
        p["lap_%d_hem" % i] = (s * .6, 0, 0)
    for i in range(1, 6):
        for j in range(1, 5):
            p["thread_%d_%d" % (i, j)] = (thread, 0, 0)
    for i in range(1, 5):
        for j in range(1, 4):
            p["arm_%d_%d" % (i, j)] = (arm, 0, 0)
    return p


MOVES["deepwisp"] = {
    "stagger": [(0, STAND), (.08, both(bud(26, 0, -8, -6), P(bell=(0, 0, 0, 0, 0, 0, 1.1, 1.04, .78)))), (.26, both(bud(44, 10, 16, 12), P(body=(-34, 0, 0), bell=(0, 0, 0, 0, 0, 0, .86, 1.12, .92)))),
                (.5, both(bud(-14, -10, 10, 14), P(body=(10, 0, 6), bell=(0, 0, 0, 0, 0, 0, 1.1, .92, 1.1)))), (.72, both(bud(10, 0, -4, -4), P(body=(-4, 0, -3)))), (1.0, STAND)],
    "reel": [(0, STAND), (.08, both(bud(40, 0, -10, -10), P(bell=(0, 0, 0, 0, 0, 0, 1.2, 1.1, .62)))), (.26, both(bud(74, 0, 26, 24), P(root=(-100, 0, 24), bell=(0, 0, 0, 0, 0, 0, .74, 1.2, .74)))),
             (.52, both(bud(80, 0, 38, 34), P(root=(-240, 0, 10), bell=(0, 0, 0, 0, 0, 0, .7, 1.16, .7)))), (.76, both(bud(76, 0, 14, 20), P(root=(-346, 0, -12), bell=(0, 0, 0, 0, 0, 0, .74, 1.1, .74)))),
             (.92, both(bud(50, 60, -8, 0), P(root=(-368, 0, 6), bell=(0, 0, 0, 0, 0, 0, .86, 1.02, .86)))), (1.1, both(bud(-20, -20, -6, -10), P(root=(-358, 0, -3), bell=(0, 0, 0, 0, 0, 0, 1.16, .88, 1.16)))),
             (1.24, both(bud(6), P(root=(-360, 0, 0)))), (1.4, P(root=(-360, 0, 0)))],
    "pitch": [(0, STAND), (.08, both(bud(20, 0, 8, 8), P(bell=(0, 0, 0, 0, 0, 0, 1.08, 1.04, .8)))), (.28, both(bud(36, 10, -18, -16), P(body=(44, 0, 0), bell=(0, 0, 0, 0, 0, 0, .88, 1.1, .94)))),
              (.55, both(bud(-12, -8, -10, -8), P(body=(-12, 0, 0)))), (1.0, STAND)],
}

# The Onlooker: an eyeball. It is struck shut, rolls like a marble with its trails wound round it, and opens looking the wrong way.
REST["onlooker"] = "idle"


def lids(shut):
    return {"lid_top": (62 * shut, 0, 0), "lid_bottom": (-62 * shut, 0, 0)}


def trails(x, y=0.0):
    return {"trail_%d_%d" % (i, j): (x, y, 0) for i in (1, 2, 3) for j in (1, 2, 3, 4)}


MOVES["onlooker"] = {
    "stagger": [(0, STAND), (.06, both(lids(1), trails(-10), P(eye=(14, 0, 0, 0, 0, 0, 1.08, 1.04, .84)))), (.22, both(lids(1), trails(18), P(eye=(-46, 0, 10, 0, 0, 0, .96, .98, 1.08)))),
                (.4, both(lids(.35), trails(8, 6), P(eye=(16, 34, -6), pupil=(0, 0, 0, 0, 0, 0, .55, .55, 1)))), (.56, both(lids(0), trails(-6, -6), P(eye=(0, -26, 0), pupil=(0, 0, 0, 0, 0, 0, .6, .6, 1)))),
                (.72, both(lids(1), P(eye=(0, -4, 0)))), (.8, both(lids(0), P(eye=(0, 3, 0)))), (.92, STAND)],
    "reel": [(0, STAND), (.06, both(lids(1), trails(-16), P(eye=(20, 0, 0, 0, 0, 0, 1.16, 1.08, .7)))), (.26, both(lids(1), trails(30, 14), P(eye=(-170, 0, 30)))), (.46, both(lids(1), trails(42, 20), P(eye=(-380, 0, 50)))),
             (.66, both(lids(1), trails(34, 24), P(eye=(-560, 0, 30)))), (.82, both(lids(.9), trails(10, 14), P(eye=(-690, 0, -14)))),
             (.94, both(lids(.2), trails(-16, -10), P(eye=(-734, 60, 8), pupil=(0, 0, 0, 0, 0, 0, 1.5, 1.5, 1)))), (1.08, both(lids(.45), trails(-6, -14), P(eye=(-712, -50, -6), pupil=(0, 0, 0, 0, 0, 0, .5, .5, 1)))),
             (1.2, both(lids(1), P(eye=(-722, -8, 0)))), (1.28, both(lids(0), P(eye=(-720, 0, 0), pupil=(0, 0, 0, 0, 0, 0, .8, .8, 1)))), (1.4, P(eye=(-720, 0, 0)))],
    "pitch": [(0, STAND), (.06, both(lids(.7), trails(10), P(eye=(-12, 0, 0, 0, 0, 0, 1.08, 1.04, .84)))), (.24, both(lids(1), trails(-24), P(eye=(60, 0, 0)))),
              (.44, both(lids(0), trails(8), P(eye=(-20, 0, 0), pupil=(0, 0, 0, 0, 0, 0, .5, .5, 1)))), (.56, both(lids(.1), trails(4), P(eye=(-10, 170, 0), pupil=(0, 0, 0, 0, 0, 0, .5, .5, 1)))),
              (.72, both(lids(.2), P(eye=(0, 150, 0), pupil=(0, 0, 0, 0, 0, 0, .6, .6, 1)))), (1.0, STAND)],
}

# The Rasp: it holds on. A blow peels it up from one end and the feet at the other end keep their grip.
REST["rasp"] = "cling"


def ribs(up):
    return {"rib_%d_%s" % (i, s): (0, 0, k * up) for i in range(1, 7) for s, k in (("l", 1), ("r", -1))}


def tail(a, side=0.0):
    return {"tail_%d" % i: (a, side, 0) for i in (1, 2, 3, 4)}


MOVES["rasp"] = {
    "stagger": [(0, STAND), (.06, both(ribs(-14), P(body=(0, 0, 0, 0, -.4, 0, 1.06, .7, 1.04), neck=(16, 0, 0)))), (.18, both(ribs(38), tail(-12), P(neck=(-34, 0, 0), head=(-10, 0, 0), jaw=(26, 0, 0), leg_f_l=(-24, 0, 20), leg_f_r=(-24, 0, -20)))),
                (.32, both(ribs(10), tail(8, 12), P(neck=(8, 0, 0)))), (.44, both(ribs(26), tail(4, -12), P(neck=(-6, 0, 0)))), (.6, STAND)],
    "reel": [(0, STAND), (.06, both(ribs(-16), P(body=(0, 0, 0, 0, -.5, 0, 1.1, .6, 1.06), neck=(22, 0, 0)))),
             (.22, both(ribs(48), tail(-26), P(body=(-58, 0, 0, 0, 4, 3), hips=(46, 0, 0), neck=(-30, 0, 0), jaw=(40, 0, 0), leg_f_l=(-70, 0, 50), leg_f_r=(-50, 0, -50)))),
             (.42, both(ribs(30), tail(-10, 14), P(body=(-74, 0, 10, 0, 5, 4), hips=(62, 0, 0), neck=(20, 0, 0), jaw=(20, 0, 0), leg_f_l=(20, 0, 60), leg_f_r=(-80, 0, -30)))),
             (.6, both(ribs(40), tail(-14, -14), P(body=(-62, 0, -12, 0, 4.4, 3.4), hips=(52, 0, 0), neck=(-16, 0, 0), jaw=(34, 0, 0), leg_f_l=(-80, 0, 30), leg_f_r=(20, 0, -60)))),
             (.8, both(ribs(-10), P(body=(6, 0, 0, 0, -.5, 0, 1.08, .7, 1.06), neck=(-20, 0, 0)))), (.94, both(ribs(40), tail(6, 14), P(neck=(-24, 16, 0), jaw=(24, 0, 0)))), (1.06, both(ribs(8), tail(2, -10), P(neck=(4, -8, 0)))), (1.2, STAND)],
    "pitch": [(0, STAND), (.06, both(ribs(-14), P(hips=(-8, 0, 0)))), (.22, both(ribs(34), tail(30), P(hips=(-54, 0, 0), neck=(10, 0, 0), jaw=(20, 0, 0), leg_b_l=(50, 0, 40), leg_b_r=(30, 0, -40)))),
              (.38, both(ribs(16), tail(10, 14), P(hips=(-34, 0, 12), leg_b_l=(-20, 0, 40), leg_b_r=(50, 0, -40)))), (.52, both(ribs(-6), tail(-6), P(hips=(4, 0, 0)))), (.8, STAND)],
}

# The Skylance: a thrown spear. It bends round the blow and springs straight; a hard one sends it end over end behind its streamers.
REST["skylance"] = "glide"


def lance(a, b, c, side=0.0, stream=0.0):
    return {"body_2": (a, side, 0), "body_3": (b, side, 0), "tail": (c, side, 0), "streamer_u": (stream, side * 2, 0), "streamer_d": (stream, side * 2, 0),
            "streamer_u_tip": (stream, side * 2, 0), "streamer_d_tip": (stream, side * 2, 0)}


MOVES["skylance"] = {
    "stagger": [(0, STAND), (.06, both(lance(-6, -10, -10, 0, -20), P(head=(20, 0, 0), sail=(30, 0, 0)))), (.18, both(lance(2, 4, 6, 26, 12), P(root=(-14, 26, 0), head=(0, -28, 0), fin_l=(0, 0, 50), fin_r=(0, 0, -50), sail=(-20, 0, 0)))),
                (.32, both(lance(0, 0, 0, -20, 0), P(root=(0, -14, 0), head=(0, 16, 0)))), (.44, both(lance(0, 0, 0, 13, 0), P(root=(0, 7, 0), head=(0, -8, 0)))), (.56, lance(0, 0, 0, -6, 0)), (.7, STAND)],
    "reel": [(0, STAND), (.06, both(lance(-10, -16, -16, 0, -30), P(head=(26, 0, 0)))), (.22, both(lance(20, 24, 26, 0, 24), P(root=(-130, 10, 0), head=(-20, 0, 0), jaw=(30, 0, 0), fin_l=(0, 0, 50), fin_r=(0, 0, -50)))),
             (.4, both(lance(22, 26, 28, 0, 30), P(root=(-330, 20, 0), head=(-20, 0, 0), jaw=(20, 0, 0)))), (.6, both(lance(16, 20, 24, 0, 28), P(root=(-520, 10, 0), head=(-10, 0, 0)))),
             (.8, both(lance(-12, -18, -22, 0, -20), P(root=(-706, 0, 0), head=(14, 0, 0), fin_l=(0, 0, 60), fin_r=(0, 0, -60), sail=(-30, 0, 0)))),
             (.92, both(lance(0, 0, 0, 22, 6), P(root=(-724, 10, 0), head=(0, -20, 0)))), (1.02, both(lance(0, 0, 0, -14, 0), P(root=(-720, -8, 0), head=(0, 12, 0)))), (1.2, P(root=(-720, 0, 0)))],
    "pitch": [(0, STAND), (.06, lance(8, 12, 12, 0, 20)), (.22, both(lance(-10, -14, -18, 0, -24), P(root=(34, 0, 0), head=(-16, 0, 0), fin_l=(0, 0, 40), fin_r=(0, 0, -40)))), (.4, both(lance(8, 10, 10, 8, 0), P(root=(-10, 0, 0)))),
              (.52, lance(0, 0, 0, -8, 0)), (.7, STAND)],
}

# The Skyray: a kite. The wind gets under it: it folds its wings, flips over its side like a page, and lies on the air again.
REST["skyray"] = "glide"


def kite(a, b, c, k2=1):
    return {"wing_l": (0, 0, a), "wing_l_mid": (0, 0, b), "wing_l_tip": (0, 0, c), "wing_r": (0, 0, -a * k2), "wing_r_mid": (0, 0, -b * k2), "wing_r_tip": (0, 0, -c * k2)}


def whip(x, y=0.0):
    return {"tail_%d" % i: (x, y, 0) for i in (1, 2, 3, 4)}


MOVES["skyray"] = {
    "stagger": [(0, STAND), (.08, both(kite(-24, -20, -20), whip(-14), P(head=(20, 0, 0)))), (.24, both(kite(34, 26, 24), whip(18), P(root=(-34, 0, 12), head=(-10, 0, 0), horn_l=(-30, 0, 0), horn_r=(-30, 0, 0)))),
                (.44, both(kite(-20, -14, -18), whip(-8, 8), P(root=(10, 0, -6)))), (.62, both(kite(10, 8, 10), whip(4, -6), P(root=(-4, 0, 2)))), (.85, STAND)],
    "reel": [(0, STAND), (.08, both(kite(-30, -26, -26), whip(-18), P(head=(24, 0, 0)))), (.26, both(kite(60, 44, 36), whip(20, 16), P(root=(-40, 0, 80)))), (.46, both(kite(70, 50, 40), whip(16, 24), P(root=(-20, 0, 190)))),
             (.66, both(kite(44, 34, 30), whip(10, 20), P(root=(10, 0, 290)))), (.82, both(kite(-34, -24, -30), whip(-14, -10), P(root=(8, 0, 374)))), (.98, both(kite(24, 16, 20), whip(8, -10), P(root=(-6, 0, 354)))),
             (1.12, both(kite(-8, -6, -8), whip(-3, 5), P(root=(0, 0, 361)))), (1.3, P(root=(0, 0, 360)))],
    "pitch": [(0, STAND), (.08, both(kite(20, 16, 14), whip(14))), (.26, both(kite(-40, -26, -22), whip(-24), P(root=(38, 0, 0), head=(-20, 0, 0)))), (.5, both(kite(24, 16, 18), whip(10), P(root=(-14, 0, 0)))), (.85, STAND)],
}

# The Moonfish: a ball. It is bowled along heels over head, and rocks from side to side until it has stopped.
REST["moonfish"] = "glide"


def flap(z, y=0.0):
    return {"fin_l": (0, y, z), "fin_r": (0, -y, -z)}


def stream(x, y=0.0):
    return {"tail": (0, y, 0), "streamer_u": (x, y, 0), "streamer_d": (x, y, 0), "streamer_u_tip": (x, y, 0), "streamer_d_tip": (x, y, 0)}


MOVES["moonfish"] = {
    "stagger": [(0, STAND), (.07, both(flap(-30), P(body=(0, 0, 0, 0, 0, 0, 1.12, 1.06, .84), mouth=(0, 0, 0, 0, 0, 0, .6, .6, 1)))), (.24, both(flap(60, 20), stream(24), P(root=(-38, 0, 0), crest=(-24, 0, 0), mouth=(0, 0, 0, 0, 0, 0, 1.6, 1.6, 1)))),
                (.42, both(flap(-20), stream(-8), P(root=(16, 0, 12)))), (.58, both(flap(24), P(root=(-6, 0, -9)))), (.72, both(flap(-8), P(root=(2, 0, 5)))), (.9, STAND)],
    "reel": [(0, STAND), (.07, both(flap(-40), P(body=(0, 0, 0, 0, 0, 0, 1.24, 1.1, .7)))), (.24, both(flap(70, 30), stream(34), P(root=(-190, 0, 8), mouth=(0, 0, 0, 0, 0, 0, 1.8, 1.8, 1)))),
             (.42, both(flap(76, 30), stream(40), P(root=(-420, 0, -8), mouth=(0, 0, 0, 0, 0, 0, 1.6, 1.6, 1)))), (.62, both(flap(60), stream(34), P(root=(-620, 0, 14)))),
             (.8, both(flap(-40), stream(-10), P(root=(-732, 0, 34)))), (.94, both(flap(50), stream(6, 14), P(root=(-714, 0, -28)))), (1.08, both(flap(-24), stream(0, -12), P(root=(-722, 0, 18)))),
             (1.2, both(flap(12), P(root=(-720, 0, -8)))), (1.35, P(root=(-720, 0, 0)))],
    "pitch": [(0, STAND), (.07, both(flap(30), P(body=(0, 0, 0, 0, 0, 0, 1.1, 1.05, .85)))), (.24, both(flap(-40, -20), stream(-20), P(root=(56, 0, 0), crest=(20, 0, 0)))), (.46, both(flap(40), stream(8), P(root=(-18, 0, 8)))), (.62, P(root=(4, 0, -5))), (.85, STAND)],
}

# The Bellfish: struck, a bell swings, and its heart is the clapper. Hard enough, it goes right round its own dome.
REST["bellfish"] = "glide"


def veil(x, y=0.0):
    return {"tail": (0, y, 0), "tail_tip": (0, y, 0), "veil_u": (x, y, 0), "veil_d": (x, y, 0), "veil_u_tip": (x, y, 0), "veil_d_tip": (x, y, 0)}


def ring(z, clap, *more):
    return both(P(root=(0, 0, z), core=(0, 0, 0, clap, 0, 0), fin_l=(0, 0, 40 - z), fin_r=(0, 0, -40 - z)), *more)


MOVES["bellfish"] = {
    "stagger": [(0, STAND), (.06, P(dome=(0, 0, 0, 0, 0, 0, 1.12, 1.08, .78), core=(0, 0, 0, 0, 0, -1.6))), (.2, both(ring(34, -1.4), veil(12, 10), P(root=(-22, 0, 34)))), (.36, ring(-26, 1.4, veil(4, -10))), (.52, ring(18, -1.1, veil(0, 8))),
                (.68, ring(-11, .8, veil(0, -5))), (.84, ring(6, -.4)), (1.0, STAND)],
    "reel": [(0, STAND), (.06, P(dome=(0, 0, 0, 0, 0, 0, 1.24, 1.12, .62), core=(0, 0, 0, 0, 0, -2))), (.24, ring(120, -1.8, veil(20, 20))), (.44, ring(270, 1.8, veil(24, 26))), (.62, ring(402, -1.8, veil(8, -20))),
             (.78, ring(326, 1.7, veil(2, 18))), (.92, ring(383, -1.3, veil(0, -12))), (1.06, ring(346, .9, veil(0, 7))), (1.18, ring(367, -.5)), (1.35, P(root=(0, 0, 360)))],
    "pitch": [(0, STAND), (.06, P(hull=(0, 0, 0, 0, 0, 0, 1.08, 1.05, .88), core=(0, 0, 0, 0, 0, 1.6))), (.22, both(veil(-26), P(root=(44, 0, 0), core=(0, 0, 0, 0, .8, -1.4), fin_l=(0, 0, 40), fin_r=(0, 0, -40)))), (.42, both(veil(12), P(root=(-26, 0, 0), core=(0, 0, 0, 0, 0, 1.2)))),
              (.6, P(root=(13, 0, 0), core=(0, 0, 0, 0, 0, -.8))), (.76, P(root=(-5, 0, 0))), (.95, STAND)],
}

# The Gloamfish: its lamp goes out. It curls up in the dark and turns over slowly, and the light comes back in two tries.
REST["gloamfish"] = "glide"


def lamp(k):
    return {"halo": (0, 0, 0, 0, 0, 0, k, k, k), "lamp": (0, 0, 0, 0, 0, 0, .7 + .3 * k, .7 + .3 * k, .7 + .3 * k)}


def shawl(z, tip):
    return {"veil_l": (0, 0, z), "veil_r": (0, 0, -z), "veil_l_tip": (0, 0, tip), "veil_r_tip": (0, 0, -tip)}


MOVES["gloamfish"] = {
    "stagger": [(0, STAND), (.06, both(lamp(1.5), P(head=(18, 0, 0), stalk=(-40, 0, 0)))), (.2, both(lamp(.2), shawl(40, 30), P(root=(-28, 0, 0), stalk=(50, 0, 0), stalk_tip=(40, 0, 0), jaw=(34, 0, 0), tail=(24, 0, 0), tail_tip=(20, 0, 0)))),
                (.4, both(lamp(1.2), shawl(-20, -16), P(root=(10, 0, 6), stalk=(-26, 0, 0), stalk_tip=(-20, 0, 0), jaw=(8, 0, 0), tail=(-10, 10, 0)))), (.52, both(lamp(.4), P(stalk=(12, 0, 0)))), (.62, lamp(1.1)), (.8, STAND)],
    "reel": [(0, STAND), (.06, both(lamp(1.8), P(head=(24, 0, 0), stalk=(-50, 0, 0)))), (.18, both(lamp(.02), shawl(60, 50), P(root=(-50, 0, 40), stalk=(70, 0, 0), stalk_tip=(50, 0, 0), tail=(30, 30, 0), tail_tip=(20, 40, 0)))),
             (.45, both(lamp(.02), shawl(76, 66), P(root=(-60, 0, 170), head=(24, -20, 0), stalk=(40, 0, 0), stalk_tip=(50, 0, 0), tail=(20, 50, 0), tail_tip=(20, 60, 0)))),
             (.75, both(lamp(.02), shawl(70, 60), P(root=(-20, 0, 300), head=(20, -20, 0), stalk=(20, 0, 0), stalk_tip=(30, 0, 0), tail=(10, 44, 0), tail_tip=(10, 50, 0)))),
             (.88, both(lamp(.9), shawl(20, 10), P(root=(0, 0, 350), stalk=(-20, 0, 0), tail=(0, 10, 0)))), (.94, both(lamp(.05), shawl(-10, 0), P(root=(4, 0, 366)))), (1.04, both(lamp(.05), P(root=(0, 0, 362), stalk=(6, 0, 0)))),
             (1.1, both(lamp(1.7), shawl(-34, -26), P(root=(0, 0, 360), stalk=(-24, 0, 0), jaw=(20, 0, 0)))), (1.3, P(root=(0, 0, 360)))],
    "pitch": [(0, STAND), (.06, both(lamp(.4), P(stalk=(40, 0, 0)))), (.22, both(lamp(.2), shawl(-34, -30), P(root=(34, 0, 0), stalk=(-60, 0, 0), stalk_tip=(-50, 0, 0), jaw=(20, 0, 0), tail=(-30, 0, 0), tail_tip=(-20, 0, 0)))),
              (.42, both(lamp(1.4), shawl(20, 14), P(root=(-10, 0, 0), stalk=(24, 0, 0), stalk_tip=(20, 0, 0)))), (.54, lamp(.5)), (.75, STAND)],
}

# The Reedlance: a stalk in a stream. It folds in the middle where it was struck; hard enough it winds itself up like a screw and unwinds.
REST["reedlance"] = "glide"


def reed(*y, x=0.0, z=0.0):
    return {"body_%d" % (i + 2): (x, v, z) for i, v in enumerate(y[:4])} | {"tail": (x, y[4], z)}


def leaves(x):
    return {"leaf_%d" % i: (x, 0, 0) for i in range(1, 7)} | {"tuft_%d" % i: (x, 0, 0) for i in (1, 2, 3)}


MOVES["reedlance"] = {
    "stagger": [(0, STAND), (.07, both(reed(-6, -10, -12, -10, -10), leaves(-26), P(head=(0, 10, 0)))), (.22, both(reed(34, 40, 30, 14, 0), leaves(30), P(root=(0, 34, 0), head=(0, -26, 0), snout=(-10, 0, 0), jaw=(26, 0, 0), fin_l=(0, 0, 50), fin_r=(0, 0, -50)))),
                (.4, both(reed(-14, -26, -34, -34, -30), leaves(8), P(root=(0, -10, 0), head=(0, 12, 0)))), (.56, both(reed(8, 12, 18, 24, 26), P(root=(0, 4, 0)))), (.72, reed(-3, -6, -8, -10, -12)), (.9, STAND)],
    "reel": [(0, STAND), (.07, both(reed(-10, -14, -16, -14, -14), leaves(-34), P(head=(0, 14, 0)))),
             (.26, both(reed(30, 34, 36, 36, 36, x=10, z=24), leaves(40), P(root=(-20, 0, 110), head=(0, -34, 0), jaw=(34, 0, 0), fin_l=(0, 0, 60), fin_r=(0, 0, -60)))),
             (.48, both(reed(34, 40, 42, 44, 44, x=12, z=30), leaves(30), P(root=(-10, 0, 280), head=(0, -36, 0), jaw=(20, 0, 0)))), (.7, both(reed(26, 32, 36, 40, 40, x=6, z=20), leaves(20), P(root=(0, 0, 480), head=(0, -24, 0)))),
             (.88, both(reed(-12, -22, -30, -34, -36), leaves(-10), P(root=(0, 0, 640), head=(0, 14, 0), fin_l=(0, 0, 40), fin_r=(0, 0, -40)))), (1.02, both(reed(8, 14, 20, 26, 30), P(root=(0, 0, 722), head=(0, -8, 0)))),
             (1.16, both(reed(-3, -6, -8, -12, -14), P(root=(0, 0, 720)))), (1.3, P(root=(0, 0, 720)))],
    "pitch": [(0, STAND), (.07, reed(0, 0, 0, 0, 0, x=8)), (.24, both(reed(0, 0, 0, 0, 0, x=-22), leaves(-30), P(root=(30, 0, 0), head=(-26, 0, 0), jaw=(24, 0, 0)))), (.42, both(reed(10, 14, 18, 20, 20, x=8), leaves(16), P(root=(-8, 0, 0)))), (.6, reed(-6, -8, -12, -14, -16)), (.85, STAND)],
}

# The Tideray: a wet cloth. Its rim claps up round it, a hard blow turns the whole cloth over and shows the pale side, and it slaps flat.
REST["tideray"] = "glide"


def cloth(*lift, edge=0.0):
    p = {}
    for i, v in enumerate(lift):
        for s, k in (("l", 1), ("r", -1)):
            p["disc_%s%d" % (s, i + 1)] = (0, 0, k * v)
            p["edge_%s%d" % (s, i + 1)] = (0, 0, k * (v * .8 + edge))
    return p


def rope(x, y=0.0):
    return {"tail_1": (x, y, 0), "tail_2": (x, y, 0), "tail_3": (x, y, 0), "paddle": (x, y, 0)}


MOVES["tideray"] = {
    "stagger": [(0, STAND), (.08, both(cloth(-20, -14, -6, 0, 0, edge=-10), rope(-10), P(head=(16, 0, 0)))), (.22, both(cloth(44, 34, 20, 8, 0, edge=14), rope(16), P(root=(-28, 0, 0), head=(-20, 0, 0)))),
                (.38, both(cloth(-10, 10, 30, 34, 28), rope(-6), P(root=(6, 0, 8)))), (.54, both(cloth(-10, -16, -14, 6, 20), rope(-8, 8), P(root=(6, 0, -5)))), (.7, both(cloth(6, 4, -4, -10, -8), rope(4, -6))), (.9, STAND)],
    "reel": [(0, STAND), (.08, both(cloth(-30, -24, -16, -8, 0, edge=-14), rope(-14), P(head=(20, 0, 0)))), (.26, both(cloth(60, 54, 44, 34, 24, edge=20), rope(26), P(root=(-110, 0, 0), head=(-20, 0, 0)))),
             (.5, both(cloth(30, 40, 54, 60, 56, edge=16), rope(30, 10), P(root=(-200, 0, 10)))), (.72, both(cloth(-20, -10, 10, 30, 40), rope(14, 10), P(root=(-310, 0, -8)))),
             (.86, both(cloth(-40, -40, -36, -30, -20, edge=-10), rope(-20), P(root=(-372, 0, 0), head=(14, 0, 0)))), (1.0, both(cloth(24, 26, 26, 22, 18, edge=8), rope(8, -10), P(root=(-354, 0, 0)))),
             (1.14, both(cloth(-8, -8, -8, -8, -8), rope(-4, 6), P(root=(-361, 0, 0)))), (1.3, P(root=(-360, 0, 0)))],
    "pitch": [(0, STAND), (.08, both(cloth(0, 0, -8, -14, -20, edge=-8), rope(12))), (.24, both(cloth(-20, 0, 20, 40, 50, edge=14), rope(-24), P(root=(30, 0, 0), head=(-24, 0, 0)))),
              (.42, both(cloth(30, 24, 6, -14, -24), rope(12), P(root=(-10, 0, 0)))), (.6, both(cloth(-8, -6, 0, 8, 12), rope(-4))), (.9, STAND)],
}

# The Void Drifter: too long to spin. It is knocked onto its side, hangs there with one wing up, and wallows back like a boat.
REST["void_drifter"] = "drift"


def sway(y, x=0.0, fan=0.0):
    p = {"body_2": (x, y, 0), "body_3": (x, y, 0), "body_4": (x, y, 0), "tail_fan": (x + fan, y, 0)}
    for i in (1, 2, 3):
        p["filament_%d_a" % i] = p["filament_%d_b" % i] = (x + fan, y * 1.6, 0)
    return p


def oars(l, r, tip=.6):
    return {"fin_wing_left": (0, 0, l), "fin_wing_left_tip": (0, 0, l * tip), "fin_wing_right": (0, 0, -r), "fin_wing_right_tip": (0, 0, -r * tip)}


def frills(z):
    return {"fin_%s_%d" % (s, i): (0, 0, k * z) for s, k in (("left", 1), ("right", -1)) for i in (1, 2, 3, 4)}


MOVES["void_drifter"] = {
    "stagger": [(0, STAND), (.1, both(sway(0, -5), oars(-22, -22), frills(-20), P(head=(20, 0, 0)))), (.32, both(sway(9, 5, 10), oars(44, 26), frills(26), P(root=(-10, 0, 22), head=(-14, -14, 0), jaw=(22, 0, 0)))),
                (.6, both(sway(-7), oars(-20, 14), frills(-8), P(root=(3, 0, -12), head=(6, 10, 0), jaw=(4, 0, 0)))), (.85, both(sway(3), oars(10, -6), P(root=(0, 0, 5)))), (1.1, STAND)],
    "reel": [(0, STAND), (.1, both(sway(0, -8), oars(-34, -34), frills(-30), P(head=(28, 0, 0)))), (.32, both(sway(16, 8, 14), oars(70, 30), frills(40), P(root=(-14, 0, 76), head=(-20, -22, 0), jaw=(36, 0, 0)))),
             (.56, both(sway(20, 4, 10), oars(80, -40), frills(20), P(root=(-6, 0, 104), head=(-10, -30, 0), jaw=(26, 0, 0)))), (.76, both(sway(-6, -4), oars(-10, -64), frills(-10), P(root=(6, 0, 52), head=(10, 0, 0), jaw=(10, 0, 0)))),
             (.94, both(sway(-14), oars(-40, 40), frills(-24), P(root=(4, 0, -26), head=(0, 16, 0)))), (1.12, both(sway(8), oars(30, -20), frills(14), P(root=(0, 0, 15), head=(0, -10, 0)))), (1.28, both(sway(-4), oars(-10, 6), P(root=(0, 0, -6)))), (1.45, STAND)],
    "pitch": [(0, STAND), (.1, both(sway(0, 6), oars(20, 20), P(head=(-16, 0, 0)))), (.32, both(sway(0, -10, -14), oars(-40, -40), frills(-26), P(root=(24, 0, 0), head=(-22, 0, 0), jaw=(24, 0, 0)))),
              (.6, both(sway(5, 5), oars(40, 40), frills(20), P(root=(-10, 0, 4), head=(6, 0, 0)))), (.82, both(sway(-3), oars(-12, -12))), (1.1, STAND)],
}


class Body(thrown.Body):
    """As a walker's, off the pose it hangs in; and there is no floor."""

    def __init__(self, m):
        thrown.IDLE = REST[m]
        super().__init__(m)

    def frame(self, track, t, flying):
        self.floor = -1e9
        return super().frame(track, t, True)


def unwind(clip, name):
    """Whole turns come off in the last key, a thousandth of a second after the clip is over."""
    L = clip["animation_length"]
    for bone, chans in clip["bones"].items():
        keys = chans.get("rotation", {})
        if len(keys) < 2:
            continue
        end, start = list(keys.values())[-1]["post"]["vector"], list(keys.values())[0]["post"]["vector"]
        turns = [round((e - s) / 360) for e, s in zip(end, start)]
        if any(turns):
            off = max(abs(e - s - 360 * k) for e, s, k in zip(end, start, turns))
            assert off < 1, (name, bone, end)
            keys["%.4f" % (L + 0.001)] = {"post": {"vector": [round(e - 360 * k, 4) for e, k in zip(end, turns)]}, "lerp_mode": "linear"}
    clip["animation_length"] = round(L + 0.001, 4)
    return clip


def main(models):
    for m in models:
        body = Body(m)
        depth = {b: d for b, d in body.depth().items()}
        for name, keys in MOVES[m].items():
            lost = {b for _, p in keys for b in p} - set(body.rig.bones)
            assert not lost, (m, name, lost)
        clips = {}
        for name, keys in MOVES[m].items():
            track = Track(m, keys, depth)
            clips[name] = unwind(pk.clip(track.end + track.late, lambda t: body.frame(track, t, True), loop="hold", fps=30), m + "." + name)
        write(m, clips)


if __name__ == "__main__":
    main(sys.argv[1:] or list(MOVES))
