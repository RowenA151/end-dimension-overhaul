#!/usr/bin/env python3
"""What the First, the Peeled, the Hollow, the Threshold Keeper and the Onlookers do about a player, and at their
meetings (alive/antic/FirstAntics, alive/FarMeetings): one-shots from the main idle's first pose and back. The Stilled's
and the Wick's side of the First's meeting with them is here too.

Run after the scripts that make their idles: python3 scripts/models/first_antics.py [model ...]
"""
import math
import sys

import clipends
import the_first_moods as fm
from animlib import write
from moments import Moments, arc, snap
from posekit import TAU, arrive, loop_noise, merge, pos, rot, scaled, scl, settle, ss, sst, wave, window

SIDES = (("right", 1), ("left", -1))


def env(t, a, b, c, d, over=0.1):
    """Gets there from a to b, a little too far, stays, and goes back from c to d."""
    return arrive(t, a, b, over) * (1 - sst(c, d, t))


# ---------------------------------------------------------------- the First
HALOS = fm.HALOS
WIDE = ((1, 0), (.45, 1), (-.45, 1), (-1, 0))     # which way each shard goes when the halo opens


def halo(p, t, out, turn=0.0):
    """The shards out(t) px apart, each a little after the last, turned by turn degrees."""
    for i, h in enumerate(HALOS):
        o = out(t - .07 * i)
        pos(p, h, WIDE[i][0] * o, WIDE[i][1] * o, 0)
        rot(p, h, 0, 0, turn * (1 if i < 2 else -1))


def first(length, pose, feet=None, hands=None):
    c = fm.build(length, pose, feet, hands=hands)
    idle = {"bones": {b: {ch: {"0.0": {"post": {"vector": list(v)}}} for ch, v in chans.items()} for b, chans in fm.START.items()}}
    return clipends.pin(c, idle, idle, .12)


def regard_tall(t):
    """Seen from a way off: it sinks a little into its knees, the halo's shards swing out, and it draws itself up,
    joint by joint, past its own height; and from up there its head comes down and forward, to look."""
    p = {}
    sink = window(t, 0, .42, .5, .95)
    tall = env(t, .5, 1.05, 2.75, 3.5, .14)
    look = env(t, 1.25, 1.95, 2.6, 3.35, .06)
    pos(p, "pelvis", 0, -4.2 * sink, 1.2 * sink)
    rot(p, "torso", 9 * sink - 7 * tall + 9 * look, 0, 0)
    rot(p, "chest", 9 * sink - 9 * tall + 14 * look, 0, 0)
    pos(p, "torso", 0, 1.1 * tall, 0)
    pos(p, "chest", 0, 1.0 * tall, 0)
    pos(p, "neck", 0, 1.0 * tall, 0)
    pos(p, "head", 0, 1.4 * tall, 0)
    rot(p, "neck", 10 * sink - 5 * tall + 28 * look, 0, 0)
    rot(p, "head", 18 * sink - 10 * tall + 10 * look, 0, -17 * look)
    for side, s in SIDES:
        late = env(t, .62 if s > 0 else .74, 1.3, 2.9, 3.55, .12)
        rot(p, "upper_arm_" + side, 16 * sink - 10 * late, 0, s * (17 * late - 3 * sink))
        rot(p, "forearm_" + side, -26 * sink - 14 * late, 0, 0)
        rot(p, "hand_" + side, -26 * late, 0, s * 12 * late)
        pos(p, "upper_arm_" + side, 0, 1.0 * tall, 0)
    rot(p, "tabard_back", 7 * sink - 5 * settle(t, .9, 1, 1.4, 3), 0, 0)
    rot(p, "tabard_front", -6 * sink + 5 * settle(t, 1.0, 1, 1.4, 3), 0, 0)
    halo(p, t, lambda u: 5.0 * env(u, .1, .6, 2.8, 3.4, .2), 34 * env(t, .15, .8, 2.7, 3.5))
    return p


def lantern_lift(t):
    """The Wayfinder: the lamp swings back, and comes up on the long arm between it and whoever is there, high, and its
    head comes round the light to see; it takes the lamp slowly across, and lets it down."""
    p = {}
    back = window(t, 0, .4, .45, .75)
    up = env(t, .45, 1.1, 2.85, 3.5, .1)
    look = env(t, .85, 1.45, 2.7, 3.3, .05)
    way = 26 * (sst(1.3, 1.6, t) - 2 * sst(1.75, 2.45, t) + sst(2.6, 3.1, t))
    arm = 26 * back - 108 * up
    fore = -10 * back - 16 * up
    rot(p, "upper_arm_left", arm, .5 * way * up - 32 * up, -10 * back)
    rot(p, "forearm_left", fore, 0, 0)
    rot(p, "hand_left", 20 * up, 0, 0)
    pos(p, "upper_arm_left", 0, 1.4 * up, -.8 * up)
    lean = 9 * back + 17 * look
    swing = 16 * settle(t, .95, 1, 1.2, 1.6) + 10 * settle(t, 3.2, 1, 1.6, 3)
    rot(p, "role_wayfinder_1", -(arm + fore + 20 * up + 1.3 * lean) + swing, 0, 0)
    pos(p, "pelvis", 0, -1.8 * back - 1.8 * look, 1.6 * back - 1.5 * look)
    rot(p, "pelvis", 0, -7 * back + 5 * up, 0)
    rot(p, "torso", .55 * lean, -7 * back + 5 * up, 0)
    rot(p, "chest", .45 * lean, -12 * back + 5 * up + .2 * way, 0)
    rot(p, "neck", 15 * look, .2 * way, 0)
    rot(p, "head", 6 * back - 8 * up + 5 * look, -14 * up + .8 * way, 18 * look)
    rot(p, "upper_arm_right", 20 * up, 0, 9 * up)
    rot(p, "forearm_right", -22 * up, 0, 0)
    rot(p, "tabard_back", 7 * back - 6 * settle(t, .8, 1, 1.3, 3), 0, 0)
    halo(p, t, lambda u: 2.4 * env(u, .7, 1.2, 2.8, 3.4), 16 * up)
    return p


def vessel_heed(t):
    """The Wellkeeper: both hands go to the vessel and it turns its shoulder on you, bent over what it carries, its
    head still on you; then it comes round again, slowly, and holds it out from its chest a little for you to see."""
    p = {}
    start = window(t, 0, .16, .22, .5)
    guard = env(t, .18, .62, 1.6, 2.25, .1)
    show = env(t, 1.85, 2.4, 3.0, 3.6, .06)
    hands = env(t, .2, .62, 3.05, 3.65, .04)
    pos(p, "pelvis", 0, -3.4 * guard + .3 * start, 2.0 * guard - 1.2 * show)
    rot(p, "pelvis", 0, -13 * guard, 0)
    rot(p, "torso", -6 * start + 10 * guard + 3 * show, -14 * guard, 0)
    rot(p, "chest", -6 * start + 14 * guard + 5 * show, -20 * guard, 0)
    rot(p, "neck", 4 * guard + 6 * show, 12 * guard, 0)
    rot(p, "head", -12 * start - 12 * guard + 12 * show, 40 * guard, 10 * guard - 6 * show)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 30 * hands - 6 * guard - 34 * show, 0, s * (9 * hands + 2 * show))
        rot(p, "forearm_" + side, -118 * hands + 22 * show, -s * (44 * hands - 26 * show), 0)
        rot(p, "hand_" + side, -14 * hands, -s * 20 * hands + s * 30 * show, 0)
        pos(p, "upper_arm_" + side, 0, 1.3 * guard, 0)
    pos(p, "role_wellkeeper_1", 0, 0, -2.2 * show)
    rot(p, "role_wellkeeper_1", 8 * show, 0, 0)
    rot(p, "tabard_back", 9 * window(t, .3, .6, .7, 1.2) - 6 * window(t, 1.9, 2.3, 2.4, 2.9), 0, 0)
    halo(p, t, lambda u: -2.4 * env(u, .2, .6, 1.7, 2.3) + 2.4 * env(u, 2.0, 2.5, 3.0, 3.5), -20 * guard)
    return p


def veil_lift(t):
    """The Mourner bends deeper first. Then its head comes up, by hitches, the veil swinging clear of its face, until it
    looks at you; that is all it has; the head turns away and goes down again."""
    p = {}
    down = window(t, 0, .7, .8, 1.5)
    up = (sst(.85, 1.2, t) * .4 + sst(1.4, 1.95, t) * .6) * (1 - sst(2.75, 3.35, t))
    away = window(t, 2.6, 3.1, 3.4, 4.1)
    pos(p, "pelvis", 0, -4.0 * down - 2.0 * away, 1.5 * down)
    rot(p, "torso", 14 * down - 6 * up + 8 * away, -4 * away, 0)
    rot(p, "chest", 16 * down - 9 * up + 9 * away, -8 * away, 0)
    rot(p, "neck", 14 * down - 6 * up + 10 * away, -8 * away, 0)
    rot(p, "head", 28 * down - 17 * up + 22 * away, -26 * away, -9 * up + 8 * away)
    late = env(t, 1.0, 2.05, 2.7, 3.1, .15)
    rot(p, "role_mourner_1", 9 * down + 9 * up + 5 * settle(t, 2.0, 1, 1.1, 2), 0, 3 * away)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -(28 * down + 14 * away) + 8 * up, 0, s * 7 * late)
        rot(p, "forearm_" + side, -10 * down - 16 * late, 0, 0)
        rot(p, "hand_" + side, -30 * late, s * 26 * late, 0)
        pos(p, "upper_arm_" + side, 0, .9 * up, 0)
    pos(p, "halo", 0, -5 * down - 3 * away, 0)
    rot(p, "halo", 16 * down - 8 * up + 12 * away, 0, 0)
    halo(p, t, lambda u: -1.6 * window(u, 0, .7, .8, 1.5) + 2.6 * env(u, 1.3, 2.0, 2.7, 3.2), 14 * up)
    return p


def mend_look(t):
    """The Mender: it takes a step into you and stoops, from its height to yours, and its bound hand goes down past you
    from head to foot, a hand's breadth off, the head going with it: looking for what is cracked. Then it stands."""
    p = {}
    lift = window(t, 0, .25, .3, .6)
    low = env(t, .35, 1.1, 3.0, 3.8, .07)
    hand = env(t, .6, 1.2, 2.9, 3.5, .06)
    run = sst(1.35, 2.6, t) * (1 - sst(3.0, 3.6, t))
    pos(p, "pelvis", 0, .3 * lift - 7.5 * low, 1.0 * lift - 3.6 * low)
    rot(p, "torso", -5 * lift + 21 * low, 0, 0)
    rot(p, "chest", -6 * lift + 17 * low, 7 * low, 0)
    rot(p, "neck", 12 * low, 0, 0)
    rot(p, "head", -9 * lift - 42 * low + 40 * run, -10 * low, 13 * low - 20 * run)
    rot(p, "upper_arm_right", 12 * lift - 128 * hand + 66 * run, -20 * hand, -5 * hand)
    rot(p, "forearm_right", -26 * lift - 40 * hand + 10 * run, 0, 0)
    rot(p, "hand_right", 30 * hand - 42 * run + 5 * hand * wave(t, .45), 0, 0)
    rot(p, "upper_arm_left", -30 * low + 14 * lift, 0, -14 * low)
    rot(p, "forearm_left", -30 * low, 0, 0)
    rot(p, "tabard_front", -24 * low, 0, 0)
    rot(p, "tabard_back", 7 * window(t, .5, .9, 1.0, 1.5) - 26 * low, 0, 0)
    rot(p, "halo", -12 * low, 0, 0)
    halo(p, t, lambda u: 2.8 * env(u, .9, 1.4, 2.8, 3.4), 16 * low)
    return p


def mend_feet(side, t):
    a, b = (.35, .85), (3.1, 3.6)
    if side == "right":
        return fm.STOOD[side]
    k = sst(*a, t) * (1 - sst(*b, t))
    up = 2.6 * (math.sin(math.pi * ss(*a, t)) + math.sin(math.pi * ss(*b, t)))
    return fm.moved(side, 7.5 * k, up)


def glean(t):
    """The Gatherer goes down on a knee, its fingers run over the ground and close on something too small to see; it lifts
    that between you and it and turns it over, and lets it fall, and gets up."""
    p = scaled(fm.kneel(1, .55, 1, .6), env(t, .3, 1.15, 3.35, 4.2, .03))
    tip = window(t, .55, 1.15, 1.55, 2.1)
    see = env(t, 1.75, 2.3, 2.95, 3.5, .06)
    rot(p, "torso", 17 * tip - 4 * see, 0, 0)
    rot(p, "chest", 16 * tip - 6 * see, 14 * tip, 0)
    rot(p, "head", 4 * tip - 14 * see, 6 * tip, 24 * see)
    comb = wave(t, .32) * window(t, 1.0, 1.1, 1.45, 1.55)
    rot(p, "upper_arm_right", -52 * tip - 62 * see, 8 * comb + 8 * see, 3 * tip - 6 * see)
    rot(p, "forearm_right", -12 * tip - 62 * see, 0, 0)
    fall = window(t, 2.85, 2.95, 3.05, 3.4)
    rot(p, "hand_right", 26 * tip - 20 * see + 44 * fall, 50 * window(t, 2.2, 2.45, 2.5, 2.8) * see, 6 * comb)
    rot(p, "upper_arm_left", -34 * env(t, .5, 1.1, 3.3, 3.9), 0, -5 * env(t, .5, 1.1, 3.3, 3.9))
    rot(p, "forearm_left", -52 * env(t, .5, 1.1, 3.3, 3.9), 0, 0)
    rot(p, "role_gatherer_0", 7 * settle(t, 1.05, 1, 1.8, 3) + 5 * settle(t, 3.9, 1, 1.8, 4), 0, 0)
    halo(p, t, lambda u: 2.0 * env(u, 1.9, 2.4, 2.9, 3.5), 0)
    return p


def knee_feet(a0, a1, b0, b1):
    """Both feet of a kneel that goes down over a0..a1 and comes up over b0..b1."""
    def feet(side, t):
        d, u = a1 - a0, b1 - b0
        if side == "left":
            a, b, h = (a0, a0 + .55 * d), (b0 + .45 * u, b1), 2.4
        else:
            a, b, h = (a0 + .4 * d, a1), (b0, b0 + .65 * u), 1.4
        return fm.knelt(side, sst(*a, t) * (1 - sst(*b, t)), h * (math.sin(math.pi * ss(*a, t)) + math.sin(math.pi * ss(*b, t))))
    return feet


def stoop(t):
    """Bowed to, it comes down the whole way: a breath, and it folds onto one knee until its face is on a level with
    yours. It looks at you from there. Then the head goes down, the halo sinking behind it; and it gets up again."""
    p = {}
    sigh = window(t, 0, .25, .3, .62)
    w = env(t, .35, 1.25, 2.9, 3.75, .02)
    bow = env(t, 1.75, 2.25, 2.75, 3.4, .07)
    p = merge(scaled(fm.kneel(1, 0, 1, 0), w), scaled(fm.kneel(0, 1, 1, 1), bow))
    pos(p, "torso", 0, .8 * sigh, 0)
    rot(p, "chest", -9 * sigh + 9 * w, 0, 0)
    rot(p, "torso", 8 * window(t, .4, .8, .9, 1.4) + 5 * w, 0, 0)
    rot(p, "neck", -6 * sigh, 0, 0)
    rot(p, "head", -13 * sigh - 9 * w * (1 - bow), 0, 13 * w * (1 - bow))
    for side, s in SIDES:
        late = env(t, .5 if s > 0 else .62, 1.35, 2.95, 3.6, .05)
        rot(p, "upper_arm_" + side, -4 * late + 14 * window(t, .4, .75, .85, 1.3), 0, s * (6 * sigh + 13 * late))
        rot(p, "forearm_" + side, -44 * late, -s * 16 * late, 0)
        rot(p, "hand_" + side, 8 * late, s * 44 * late, 0)
        pos(p, "upper_arm_" + side, 0, 1.0 * sigh, 0)
    pos(p, "halo", 0, -4 * bow, 0)
    rot(p, "halo", 20 * bow, 0, 0)
    halo(p, t, lambda u: 2.2 * window(u, .05, .4, 1.6, 2.1) - 1.5 * env(u, 1.8, 2.3, 2.8, 3.3), 10 * bow)
    return p


def elder_halo(t):
    """The Elder kneels to nobody. It bends from the hips, so slowly that you wait for it, and its halo comes on over its
    head and hangs open above you; its long chin threads swing out; and it takes all of that back up."""
    p = {}
    up = window(t, 0, .4, .5, 1.0)
    down = env(t, .55, 1.6, 2.85, 4.0, .05)
    over = env(t, 1.0, 1.95, 2.7, 3.7, .08)
    pos(p, "torso", 0, .9 * up, 0)
    pos(p, "pelvis", 0, -2.2 * down, 3.4 * down)
    rot(p, "pelvis", 5 * down, 0, 0)
    rot(p, "torso", -5 * up + 19 * down, 0, 0)
    rot(p, "chest", -7 * up + 15 * down, 0, 0)
    rot(p, "neck", 12 * over, 0, 0)
    rot(p, "head", -10 * up + 14 * over, 0, 0)
    for side, s in SIDES:
        late = env(t, .75 if s > 0 else .95, 1.8, 3.0, 4.0, .06)
        rot(p, "upper_arm_" + side, -34 * late + 8 * up, 0, s * 12 * late)
        rot(p, "forearm_" + side, -9 * late, 0, 0)
        rot(p, "hand_" + side, -8 * late, s * 30 * late, 0)
    rot(p, "tabard_front", -26 * down, 0, 0)
    rot(p, "tabard_back", -9 * down, 0, 0)
    rot(p, "role_elder_0", -40 * over + 14 * settle(t, 1.9, 1, .9, 1.6), 0, 5 * settle(t, 2.0, 1, .8, 1.5))
    pos(p, "halo", 0, 2.0 * up + 3 * over, -12 * over)
    rot(p, "halo", 26 * over, 0, 0)
    halo(p, t, lambda u: 5.5 * env(u, 1.0, 1.9, 2.7, 3.6, .12), 40 * over)
    return p


def reach_near(t):
    """Stared at, it wants to know: a hand is drawn to its chest and then goes out to your face, the arm lengthening past
    what an arm is. A finger's breadth off it stops. It snatches it back, as from something hot, and looks at the hand."""
    p = {}
    cock = window(t, .05, .5, .62, 1.0)
    out = arrive(t, .65, 1.45, .06) * (1 - ss(2.2, 2.36, t))
    back = snap(t, 2.2, .14, .25) * (1 - sst(3.1, 3.75, t))
    shy = window(t, 1.6, 1.75, 2.1, 2.2)
    rot(p, "upper_arm_right", 18 * cock - 86 * out - 34 * back, 7 * out, 8 * cock)
    rot(p, "forearm_right", -100 * cock - 3 * out - 92 * back, -18 * cock - 14 * back, 0)
    rot(p, "hand_right", -20 * cock - 16 * out + 24 * back + 9 * shy * wave(t, .13), 40 * back, 0)
    scl(p, "upper_arm_right", 1, 1 + .34 * out, 1)
    pos(p, "pelvis", 0, -1.6 * cock - 2.4 * out - 3.0 * back, 1.6 * cock - 2.6 * out + 3.0 * back)
    rot(p, "torso", -4 * cock + 11 * out - 5 * back, -6 * cock - 6 * out + 5 * back, 0)
    rot(p, "chest", -5 * cock + 9 * out - 7 * back, 9 * cock - 13 * out + 8 * back, 0)
    rot(p, "neck", 12 * out - 8 * back, 0, 0)
    rot(p, "head", 5 * cock - 8 * out + 4 * back, 5 * out - 5 * back, 24 * out - 6 * back)
    look = env(t, 2.45, 2.75, 3.1, 3.7)
    rot(p, "head", 22 * look, 12 * look, 0)
    rot(p, "upper_arm_left", 14 * out - 22 * back, 0, -8 * out - 14 * back)
    rot(p, "forearm_left", -20 * out - 24 * back, 0, 0)
    rot(p, "tabard_back", 6 * out - 10 * settle(t, 2.3, 1, 1.5, 3), 0, 0)
    halo(p, t, lambda u: 2.6 * env(u, 1.0, 1.5, 2.2, 2.3) - 2.4 * window(u, 2.2, 2.35, 3.0, 3.6), 22 * out)
    return p


def shard_shy(t):
    """An Echo Shard in your hand. It bends toward it; it knows what that was. Then an arm goes up before its face and it
    turns from you, small, the halo fallen in on itself; and the arm comes down, and the head hangs."""
    p = {}
    near = window(t, 0, .7, .85, 1.1)
    shy = snap(t, .92, .24, .1) * (1 - sst(2.15, 2.9, t))
    hang = env(t, 2.2, 2.7, 3.1, 3.8, .04)
    pos(p, "pelvis", 0, -2.0 * near - 5.0 * shy - 1.8 * hang, -2.0 * near + 3.2 * shy)
    rot(p, "pelvis", 0, -10 * shy, 0)
    rot(p, "torso", 11 * near + 4 * shy + 9 * hang, -14 * shy, 0)
    rot(p, "chest", 12 * near + 9 * shy + 9 * hang, -20 * shy, -5 * shy)
    rot(p, "neck", 14 * near + 8 * shy + 8 * hang, -8 * shy, 0)
    rot(p, "head", 6 * near + 20 * shy + 20 * hang, -30 * shy, 12 * near - 12 * shy)
    rot(p, "upper_arm_right", 9 * near - 86 * shy, 16 * shy, -4 * shy)
    rot(p, "forearm_right", -14 * near - 78 * shy, -34 * shy, 0)
    rot(p, "hand_right", -30 * shy, 0, 0)
    rot(p, "upper_arm_left", 9 * near + 10 * shy - 14 * hang, 0, 4 * shy)
    rot(p, "forearm_left", -10 * near - 84 * shy, 40 * shy, 0)
    rot(p, "tabard_back", 6 * near + 9 * settle(t, 1.1, 1, 1.6, 3), 0, 0)
    pos(p, "halo", 0, -7 * shy - 4 * hang, 0)
    rot(p, "halo", 18 * shy + 8 * hang, 0, 0)
    halo(p, t, lambda u: 2.2 * window(u, .1, .6, .85, 1.0) - 3.0 * snap(u, .95, .2, .2) * (1 - sst(3.0, 3.7, u)), 0)
    return p


def kin_halo(t):
    """Before one the dragons made of its own: both long hands go up to either side of its head, not touching, where a
    halo would be; and the First's own shards come away from its back, over its arms, and hang there for a while."""
    p = {}
    sink = window(t, 0, .4, .45, .9)
    arms = env(t, .45, 1.3, 3.3, 4.1, .05)
    give = env(t, 1.05, 2.0, 3.0, 3.9, .04)
    pos(p, "pelvis", 0, -2.6 * sink - 2.2 * arms, -1.4 * arms)
    rot(p, "torso", 8 * sink + 6 * arms, 0, 0)
    rot(p, "chest", 7 * sink + 5 * arms, 0, 0)
    rot(p, "neck", 10 * give, 0, 0)
    rot(p, "head", 15 * sink + 9 * give, 0, 7 * give)
    for side, s in SIDES:
        lag = env(t, .45 if s > 0 else .57, 1.35, 3.3, 4.1, .05)
        rot(p, "upper_arm_" + side, 14 * sink - 103 * lag, -s * 3 * lag, s * 4 * lag)
        rot(p, "forearm_" + side, -26 * sink - 7 * lag, 0, 0)
        rot(p, "hand_" + side, 12 * lag, s * 60 * lag, 0)
        pos(p, "upper_arm_" + side, 0, 1.2 * lag, -.6 * lag)
    rise = math.sin(math.pi * min(1.0, give))
    pos(p, "halo", 0, -7 * give + 7 * rise, -33 * give)
    rot(p, "halo", -11 * give, 0, 0)
    halo(p, t, lambda u: 1.4 * env(u, 1.3, 1.9, 3.0, 3.8) - 1.4 * window(u, 0, .4, .5, 1), 30 * give)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, .7 * give * wave(t, 1.6, 1.3 * i), 0)
    rot(p, "tabard_front", -9 * arms, 0, 0)
    return p


def the_first():
    st = lambda fn, L, **k: first(L, fn, **k)
    write("the_first", {
        "regard_tall": st(regard_tall, 3.6), "lantern_lift": st(lantern_lift, 3.6), "vessel_heed": st(vessel_heed, 3.7),
        "veil_lift": st(veil_lift, 4.2), "mend_look": st(mend_look, 3.9, feet=mend_feet), "glean": st(glean, 4.3, feet=knee_feet(.3, 1.15, 3.35, 4.15)),
        "stoop": st(stoop, 3.9, feet=knee_feet(.35, 1.25, 2.9, 3.75)), "elder_halo": st(elder_halo, 4.2), "reach_near": st(reach_near, 3.8),
        "shard_shy": st(shard_shy, 3.9), "kin_halo": st(kin_halo, 4.2)})


# ---------------------------------------------------------------- the Peeled
BACK = ("peel_back_1", "peel_back_2", "peel_back_3", "peel_back_4")


def skin(p, up, t, shiver=0.0):
    for i, n in enumerate(BACK):
        rot(p, n, (30 + 6 * i) * up + 5 * shiver * wave(t, .11 + .01 * i, i), 0, 0)
    for n in ("peel_arm_right", "peel_forearm_right", "peel_upper_arm_left"):
        rot(p, n, 0, 0, 16 * up * (1 if "right" in n else -1))


def carry_nothing(t):
    """It sees you, and its arms come up as an Enderman's do round a block, and it holds that out to you. There is no
    block. Its head jerks down to look; the hands close on each other; it lets them drop, one and then the other."""
    p = {}
    sag = window(t, 0, .3, .36, .7)
    r, l = env(t, .36, .72, 2.35, 2.62, .16), env(t, .4, .78, 2.62, 2.95, .16)
    give = env(t, .95, 1.3, 1.62, 1.95, .1)
    down = snap(t, 1.5, .09, .25) * (1 - sst(2.8, 3.3, t))
    shut = env(t, 1.8, 2.05, 2.3, 2.6, .1)
    slump = env(t, 2.45, 2.8, 2.95, 3.5, .1)
    pos(p, "pelvis", 0, -3.4 * sag - 2.4 * give - 2.2 * slump, 1.2 * sag - 1.8 * give)
    rot(p, "torso", 13 * sag - 13 * max(r, l) * (1 - give) + 15 * give + 12 * slump, 6 * (r - l), 0)
    rot(p, "neck", 7 * sag + 10 * down, 0, 0)
    rot(p, "head", 17 * sag - 7 * r + 32 * down, 0, 10 * give - 14 * down * window(t, 2.0, 2.1, 2.3, 2.4))
    rot(p, "jaw", 14 * give + 9 * slump, 0, 0)
    for side, s, a in (("right", 1, r), ("left", -1, l)):
        rot(p, "upper_arm_" + side, 14 * sag - 46 * a - 20 * give, 0, s * (6 * a - 11 * shut))
        rot(p, "forearm_" + side, -10 * sag - 36 * a + 18 * give - 18 * shut, 0, 0)
        rot(p, "hand_" + side, -14 * a + 34 * shut, 0, s * (10 * a - 16 * shut))
        t0 = 2.62 if s > 0 else 2.95
        rot(p, "upper_arm_" + side, 13 * settle(t, t0 - .1, 1, 1.7, 4), 0, 0)
    skin(p, .4 * r + .6 * window(t, 1.5, 1.6, 1.8, 2.3), t)
    return p


def fold_over(t):
    """It begins your bow well enough, stops where one stops, and goes on: folded in two, arms swinging against the
    ground. It hangs there. It gets back up in two jerks, too far, and stands swaying."""
    p = {}
    lift = window(t, 0, .2, .24, .5)
    a = .27 * arrive(t, .28, .62, .05) + .73 * arrive(t, .98, 1.3, .14, 1.5, 3.5)
    up = .5 * snap(t, 2.35, .16, .12) + .5 * snap(t, 2.72, .2, .3)
    f = a * (1 - up)
    pos(p, "pelvis", 0, .3 * lift - 1.4 * f, 6.2 * f - 1.6 * settle(t, 2.9, 1, 1.4, 3))
    rot(p, "pelvis", 13 * f, 0, 0)
    rot(p, "torso", -8 * lift + 66 * f - 9 * settle(t, 2.85, 1, 1.3, 2.6), 0, 5 * settle(t, 1.25, 1, .9, 2) + 6 * settle(t, 2.9, 1, 1, 2.4))
    rot(p, "neck", 12 * f - 5 * lift, 0, 0)
    rot(p, "head", 26 * f - 9 * lift - 16 * settle(t, 2.86, 1, 1.5, 3), 7 * settle(t, 1.3, 1, .9, 1.4), 12 * settle(t, 1.3, 1, .8, 1.2))
    rot(p, "jaw", 20 * f, 0, 0)
    for side, s in SIDES:
        swing = 26 * settle(t, 1.15 + .06 * (s > 0), 1, .85, 1.1)
        rot(p, "upper_arm_" + side, -76 * f - swing + 12 * settle(t, 2.9, 1, 1.4, 2.6), 0, s * (4 * f + 15 * window(t, 2.7, 2.9, 3.05, 3.5)))
        rot(p, "forearm_" + side, -54 * f - .6 * swing, 0, 0)
        rot(p, "hand_" + side, -16 * f, 0, 0)
    skin(p, .8 * f, t)
    return p


def shy_back(t):
    """Too near. It twists back from you with both long arms thrown up across its eyes, every strip of its skin on end;
    one arm comes down a little and there is half a face, looking; and up it goes again. Don't meet its eyes."""
    p = {}
    a = snap(t, .06, .16, .12) * (1 - sst(2.45, 3.15, t))
    peek = env(t, 1.15, 1.45, 1.8, 1.92, .1)
    pos(p, "pelvis", 1.2 * a, -5.0 * a + 1.0 * peek, 4.6 * a - 1.4 * peek)
    rot(p, "pelvis", 0, -9 * a, 0)
    rot(p, "torso", 6 * a + 5 * peek, -27 * a + 8 * peek, -5 * a)
    rot(p, "neck", 6 * a, 6 * a, 0)
    rot(p, "head", 16 * a - 13 * peek, 13 * a + 10 * peek, -9 * a + 25 * peek)
    rot(p, "jaw", 15 * a - 10 * peek, 0, 0)
    q = 1.6 * a * (1 - peek) * wave(t, .14)
    rot(p, "upper_arm_right", -90 * a + 26 * peek + q, -4 * a, 0)
    rot(p, "forearm_right", -80 * a + 14 * peek, -30 * a, 0)
    rot(p, "hand_right", -14 * a, 0, 0)
    rot(p, "upper_arm_left", -80 * a + 4 * peek - q, 8 * a, 0)
    rot(p, "forearm_left", -84 * a, 34 * a, 0)
    rot(p, "hand_left", -18 * a, 0, 0)
    skin(p, a * (1 - .4 * peek), t, a * (1 - peek))
    return p


def want_block(t):
    """A block, in your hand. Its arm goes out for it, longer than it was, the fingers opening and shutting on the air;
    the rest of it leans the other way. It pulls the arm in with the other hand and holds on to it."""
    p = {}
    cock = window(t, 0, .3, .4, .75)
    out = arrive(t, .4, 1.1, .08) * (1 - ss(2.2, 2.42, t))
    grip = env(t, 2.2, 2.42, 3.0, 3.6, .15)
    grab = window(t, 1.15, 1.25, 1.32, 1.45) + window(t, 1.55, 1.65, 1.72, 1.85) + window(t, 1.92, 2.0, 2.05, 2.15)
    pos(p, "pelvis", 0, -2.0 * cock - 3.2 * out - 3.4 * grip, 2.0 * cock - 1.4 * out + 2.6 * grip)
    rot(p, "torso", -8 * cock + 14 * out + 15 * grip, 14 * cock - 24 * out + 16 * grip, 6 * out)
    rot(p, "neck", 5 * out, 6 * out, 0)
    rot(p, "head", -5 * cock - 9 * out + 14 * grip, 16 * out - 24 * grip, -20 * out + 8 * grip)
    rot(p, "jaw", 18 * out + 6 * grab, 0, 0)
    rot(p, "upper_arm_right", 24 * cock - 82 * out - 30 * grip, 10 * out, 5 * cock)
    rot(p, "forearm_right", -44 * cock - 5 * out - 84 * grip, -30 * grip, 0)
    rot(p, "hand_right", -34 * out + 66 * grab + 20 * grip, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + .3 * out, 1)
    rot(p, "upper_arm_left", 26 * out - 34 * grip, 0, -16 * out)
    rot(p, "forearm_left", -26 * out - 78 * grip, 38 * grip, 0)
    rot(p, "hand_left", 20 * grip, 0, 0)
    skin(p, .5 * out + .3 * grip, t, .6 * out)
    return p


def no_blink(t):
    """You are leaving, and it would come after as Endermen do. It gathers itself up small, shaking harder and harder,
    and flings itself open. It is where it was. It looks to one side of itself, and the other, and sags."""
    p = {}
    g = sst(.05, .95, t) * (1 - ss(1.05, 1.15, t))
    go = snap(t, 1.05, .1, .1) * (1 - sst(1.6, 2.1, t))
    after = env(t, 1.75, 2.15, 2.75, 3.3, .08)
    sh = g * ss(.35, 1.0, t)
    look = snap(t, 1.72, .1, .2) - 2 * snap(t, 2.15, .12, .2) + sst(2.6, 2.95, t)
    pos(p, "pelvis", .55 * sh * wave(t, .09), -8.5 * g + .3 * go - 2.4 * after, 2.6 * g)
    rot(p, "torso", 31 * g - 21 * go + 11 * after, 3 * sh * wave(t, .11), 0)
    rot(p, "neck", 10 * g - 9 * go + 6 * after, 0, 0)
    rot(p, "head", 22 * g - 26 * go + 8 * after, 33 * look, 5 * sh * wave(t, .1) + 9 * look)
    rot(p, "jaw", 32 * go, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -26 * g - 24 * go + 4 * after, 0, s * (-5 * g + 62 * go))
        rot(p, "forearm_" + side, -104 * g - 20 * go - 8 * after, -s * 16 * g, 0)
        rot(p, "hand_" + side, 28 * g - 44 * go, 0, s * 16 * go)
        rot(p, "upper_arm_" + side, 12 * settle(t, 2.0 + .1 * (s > 0), 1, 1.4, 2.6), 0, 0)
    skin(p, -.2 * g + 1.0 * go, t, sh)
    return p


def regard_lean(t):
    """Face to face with what it was. Its head goes over to one side, and to the other; one hand comes up toward that
    face and stops, and turns round, and it looks at the hand instead."""
    p = {}
    lean = env(t, .2, .85, 3.3, 4.1, .06)
    tilt = 34 * (arrive(t, .5, .85, .1) - 1.9 * arrive(t, 1.35, 1.75, .1) + .9 * sst(2.55, 3.0, t))
    h = env(t, 1.2, 2.0, 3.35, 4.0, .05)
    own = env(t, 2.45, 2.9, 3.3, 3.8, .05)
    pos(p, "pelvis", 0, -1.6 * lean - 1.6 * own, -2.2 * lean + 3.2 * own)
    rot(p, "torso", -5 * window(t, 0, .15, .2, .45) + 13 * lean - 6 * own, -8 * h + 5 * own, 0)
    rot(p, "neck", 8 * lean, 0, .2 * tilt)
    rot(p, "head", -15 * lean + 25 * own, 5 * own, .8 * tilt)
    rot(p, "jaw", 9 * h + 6 * own, 0, 0)
    rot(p, "upper_arm_right", -88 * h + 38 * own, 0, 2 * h)
    rot(p, "forearm_right", -14 * h - 64 * own, 0, 0)
    rot(p, "hand_right", -24 * h + 10 * own + 5 * h * wave(t, .3), 85 * own, 0)
    rot(p, "upper_arm_left", 10 * lean, 0, -5 * lean)
    skin(p, .35 * lean, t)
    return p


def regard_gone(t):
    """The other one is gone, as it can't be. Its hand shoots out to where that stood, and finds nothing; the head looks
    one way and the other; everything on it comes down."""
    p = {}
    r = snap(t, .1, .14, .12) * (1 - sst(1.55, 2.0, t))
    look = snap(t, .75, .1, .2) - 2 * snap(t, 1.15, .12, .2) + sst(1.6, 2.0, t)
    sag = env(t, 1.6, 2.1, 2.4, 3.0, .1)
    pos(p, "pelvis", 0, -3.0 * r - 3.4 * sag, -2.6 * r + 1.0 * sag)
    rot(p, "torso", 17 * r + 16 * sag, -15 * r, 0)
    rot(p, "neck", 4 * r + 10 * sag, 0, 0)
    rot(p, "head", -14 * r + 24 * sag, 12 * r + 36 * look, 9 * look)
    rot(p, "jaw", 24 * r, 0, 0)
    rot(p, "upper_arm_right", -90 * r + 13 * settle(t, 1.9, 1, 1.5, 3), 8 * r, 0)
    rot(p, "hand_right", -32 * r + 60 * window(t, .5, .6, .68, .85), 0, 0)
    scl(p, "upper_arm_right", 1, 1 + .16 * r, 1)
    rot(p, "upper_arm_left", 24 * r, 0, -14 * r)
    rot(p, "forearm_left", -22 * r, 0, 0)
    skin(p, .8 * r, t)
    return p


def lead_show(t):
    """The one with eyes: it lays the back of a hand on the blind one's arm, twice, and that hand goes out long to one
    side: there."""
    p = {}
    tap = env(t, .1, .4, .95, 1.2, .05)
    knock = window(t, .45, .52, .56, .66) + window(t, .72, .79, .83, .93)
    go = env(t, 1.05, 1.4, 1.75, 2.15, .12)
    pos(p, "pelvis", 0, -2.0 * tap - 1.2 * go, -1.4 * tap)
    rot(p, "torso", 9 * tap, -6 * tap + 24 * go, 0)
    rot(p, "head", -4 * tap, 24 * go, 14 * tap)
    rot(p, "upper_arm_right", -56 * tap + 13 * knock - 66 * go, 46 * go, 0)
    rot(p, "forearm_right", -24 * tap - 14 * knock - 8 * go, 0, 0)
    rot(p, "hand_right", 20 * tap - 18 * go, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + .18 * go, 1)
    rot(p, "upper_arm_left", 14 * go, 0, -12 * go)
    skin(p, .3 * go, t)
    return p


def lead_wait(t):
    """A few steps on: it turns up one long arm and shakes it, so that the loose skin rattles for the blind one to hear."""
    p = {}
    a = env(t, .2, .65, 1.9, 2.45, .1)
    r = window(t, .7, .8, 1.05, 1.2) + window(t, 1.35, 1.45, 1.7, 1.85)
    pos(p, "pelvis", 0, -2.2 * window(t, 0, .25, .3, .6) - 1.2 * r, 0)
    rot(p, "torso", 10 * window(t, 0, .25, .3, .6) - 8 * a, 12 * a, 0)
    rot(p, "head", 6 * a, -12 * a, 20 * a)
    rot(p, "upper_arm_right", -142 * a, 0, 12 * a + 9 * r * wave(t, .13))
    rot(p, "forearm_right", -26 * a + 12 * r * wave(t, .13, 1), 0, 0)
    rot(p, "hand_right", -20 * a + 34 * r * wave(t, .13, 2), 0, 0)
    skin(p, .8 * r + .2 * a, t, 1.6 * r)
    for n in ("peel_arm_right", "peel_forearm_right"):
        rot(p, n, 0, 0, 24 * r * (1 + wave(t, .13, .8)))
    return p


def lead_hear(t):
    """The blind one: the head drops and cocks, stops, turns onto where that went; an arm comes up after it, feeling."""
    p = {}
    d = snap(t, .06, .1, .15) * (1 - sst(1.4, 1.75, t))
    on = arrive(t, .6, .8, .12) * (1 - sst(1.35, 1.75, t))
    pos(p, "pelvis", 0, -4.2 * d, 0)
    rot(p, "torso", 17 * d - 4 * on, -9 * d + 9 * on, 0)
    rot(p, "neck", 9 * d, 0, 0)
    rot(p, "head", 13 * d - 15 * on, 46 * d - 46 * on, 24 * d - 14 * on)
    rot(p, "upper_arm_right", -10 * d - 58 * on, 0, 9 * d)
    rot(p, "forearm_right", -20 * d, 0, 0)
    rot(p, "hand_right", -24 * on + 9 * on * wave(t, .22), 0, 0)
    rot(p, "upper_arm_left", 9 * d, 0, -14 * d)
    skin(p, .4 * d, t)
    return p


def lead_met(t, s=1):
    """There: they stand brow to brow, a hand of each on the other's shoulder, and rock a little; and let go."""
    p = {}
    a = env(t, .25, .95, 3.0, 3.8, .04)
    h = env(t, .45, 1.15, 2.9, 3.6, .05)
    rock = a * wave(t, 1.5, 0 if s > 0 else .4)
    pos(p, "pelvis", .5 * rock, -2.6 * a - 1.6 * window(t, 0, .2, .3, .6), -.6 * a)
    rot(p, "torso", 14 * a, 0, 3.0 * rock)
    rot(p, "neck", 9 * a, 0, 0)
    rot(p, "head", 11 * a, 0, 9 * a - 3 * rock)
    rot(p, "upper_arm_right", -88 * h, 9 * h, 0)
    rot(p, "forearm_right", -34 * h, 0, 0)
    rot(p, "hand_right", 40 * h, 0, 0)
    rot(p, "upper_arm_left", -12 * h, 0, -5 * h)
    rot(p, "forearm_left", -16 * h, 0, 0)
    skin(p, .25 * a, t)
    return p


def reach_cup(t):
    """A light, near. Both its hands come up, turned open, one after the other, and make a hollow in front of its face
    for the light to stand in; and it bends its head over that, as if there were something to read in it."""
    p = {}
    sag = window(t, 0, .35, .45, .9)
    r, l = env(t, .4, 1.2, 4.0, 4.6, .06), env(t, .65, 1.5, 4.1, 4.75, .06)
    bow = env(t, 1.5, 2.3, 3.9, 4.6, .05)
    tr = bow * (1 - sst(3.6, 4.0, t))
    pos(p, "pelvis", 0, -3.0 * sag - 4.2 * r, 1.4 * r)
    rot(p, "torso", 9 * sag + 9 * bow, 0, 0)
    rot(p, "neck", 12 * bow, 0, 0)
    rot(p, "head", 10 * sag - 7 * r + 13 * bow, 0, 12 * bow + 2 * tr * wave(t, 1.1))
    rot(p, "jaw", 9 * bow, 0, 0)
    for side, s, a in (("right", 1, r), ("left", -1, l)):
        rot(p, "upper_arm_" + side, 12 * sag - 62 * a - 15 * bow, s * 4 * a, s * -7 * a)
        rot(p, "forearm_" + side, -10 * sag - 44 * a, -s * 22 * a, 0)
        rot(p, "hand_" + side, -22 * a + 2.4 * tr * wave(t, .17, s), -s * 80 * a, 0)
    skin(p, .3 * bow, t)
    return p


def reach_let(t):
    """The hands close, and it has gone up out of them. The arms go after it, up and up, longer than arms, the head
    right back; it can't. They come down by themselves."""
    p = {}
    shut = window(t, 0, .32, .42, .7)
    r, l = env(t, .55, 1.25, 2.2, 2.9, .06), env(t, .75, 1.55, 2.05, 2.7, .06)
    sag = env(t, 2.3, 2.85, 3.05, 3.7, .08)
    pos(p, "pelvis", 0, -4.0 * shut + .2 * r - 3.0 * sag, -1.0 * r)
    rot(p, "torso", 14 * shut - 15 * r + 14 * sag, 5 * (r - l), 0)
    rot(p, "neck", 10 * shut - 15 * r + 8 * sag, 0, 0)
    rot(p, "head", 18 * shut - 33 * r + 21 * sag, 0, -8 * r + 6 * sag)
    rot(p, "jaw", 24 * r, 0, 0)
    for side, s, a in (("right", 1, r), ("left", -1, l)):
        rot(p, "upper_arm_" + side, -58 * shut - 148 * a + 10 * settle(t, 2.75, 1, 1.5, 2.6), 0, s * (-9 * shut + 5 * a))
        rot(p, "forearm_" + side, -56 * shut - 8 * a, 0, 0)
        rot(p, "hand_" + side, 40 * shut - 24 * a + 26 * a * max(0.0, wave(t, .5, s)), 0, 0)
        scl(p, "upper_arm_" + side, 1, 1 + .26 * a * a, 1)
    skin(p, .7 * r, t)
    return p


# the Hushed one, blind
def feel_ground(t):
    """Something walks here. It goes down on its haunches, a hand flat on the ground and the side of its head after it,
    and holds quite still; the head gives a jerk at each step it feels; and it comes up by degrees, facing you."""
    p = {}
    d = env(t, .15, .85, 2.75, 3.65, .05)
    on = window(t, 1.2, 1.26, 1.3, 1.5) + window(t, 1.7, 1.76, 1.8, 2.0) + window(t, 2.2, 2.26, 2.3, 2.55)
    pos(p, "pelvis", 0, -12.5 * d, 5.0 * d)
    rot(p, "pelvis", 12 * d, 0, 0)
    rot(p, "torso", 42 * d, -14 * d, 6 * d)
    rot(p, "neck", 5 * d, 16 * d, 10 * d)
    rot(p, "head", -8 * d - 7 * on, 34 * d + 9 * on, 30 * d)
    rot(p, "jaw", 10 * on, 0, 0)
    rot(p, "upper_arm_right", -66 * d, 0, 5 * d)
    rot(p, "forearm_right", 3 * d, 0, 0)
    rot(p, "hand_right", -34 * d, 0, 0)
    rot(p, "upper_arm_left", -46 * d, 0, -6 * d)
    rot(p, "forearm_left", -34 * d, 0, 0)
    rot(p, "head", -10 * window(t, 3.0, 3.4, 3.5, 3.95), 0, 0)
    skin(p, .4 * d, t)
    return p


def feel_air(t):
    """Cloth moved, there. Its face stays turned aside, to hear; a long arm goes out and feels its way slowly across the
    air in front of you, all its fingers open, stops short of you, and is drawn in."""
    p = {}
    c = snap(t, .04, .12, .15) * (1 - sst(3.0, 3.6, t))
    a = env(t, .4, 1.0, 2.7, 3.3, .06)
    x = -34 * sst(.4, .95, t) + 62 * sst(1.15, 2.2, t) - 28 * sst(2.7, 3.3, t)
    st = window(t, 2.2, 2.26, 2.55, 2.8)
    pos(p, "pelvis", 0, -4.0 * c, -1.4 * a + 2 * st)
    rot(p, "torso", 11 * c, .4 * x, 0)
    rot(p, "neck", 4 * c, 0, 6 * c)
    rot(p, "head", 8 * c - 9 * st, -44 * c - .3 * x + 30 * st, -16 * c)
    rot(p, "jaw", 12 * st, 0, 0)
    rot(p, "upper_arm_right", -80 * a, .6 * x * a, 0)
    rot(p, "forearm_right", -9 * a - 24 * st, 0, 0)
    rot(p, "hand_right", -30 * a + 9 * a * wave(t, .24) + 26 * st, 0, 0)
    scl(p, "upper_arm_right", 1, 1 + .18 * a * (1 - st), 1)
    rot(p, "upper_arm_left", 18 * a, 0, -14 * a)
    rot(p, "forearm_left", -20 * a, 0, 0)
    skin(p, .4 * c, t)
    return p


def lose_you(t):
    """You make no sound, and so you are not there. The head goes to one side, to the other, down; it takes a long time
    over each; and it lets you go: the shoulders come down, and then the jaw."""
    p = {}
    c = window(t, 0, .2, 2.4, 3.0)
    y = 52 * (snap(t, .1, .12, .12) - 2 * snap(t, 1.0, .14, .12) + snap(t, 1.85, .16, .1))
    down = env(t, 1.85, 2.05, 2.4, 2.8, .1)
    sag = env(t, 2.45, 2.95, 3.2, 3.9, .08)
    pos(p, "pelvis", 0, -3.2 * c - 2.2 * sag, 0)
    rot(p, "torso", 7 * c + 13 * sag, .25 * y, .05 * y)
    rot(p, "neck", 4 * c + 6 * sag, 0, 0)
    rot(p, "head", -5 * c + 26 * down + 18 * sag, .8 * y, .34 * y)
    rot(p, "jaw", 24 * env(t, 2.75, 3.05, 3.2, 3.8), 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 5 * c, 0, s * 17 * c)
        rot(p, "forearm_" + side, -22 * c, 0, 0)
        rot(p, "hand_" + side, -30 * c, 0, 0)
        rot(p, "upper_arm_" + side, 8 * settle(t, 2.9, 1, 1.4, 2.6), 0, 0)
    skin(p, .4 * c, t)
    return p


def peeled():
    m = Moments("peeled", "idle", legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,))] for side, _ in SIDES])
    write("peeled", {n: m.once(L, fn) for n, L, fn in (
        ("carry_nothing", 3.6, carry_nothing), ("fold_over", 3.8, fold_over), ("shy_back", 3.2, shy_back), ("want_block", 3.7, want_block),
        ("no_blink", 3.4, no_blink), ("regard_lean", 4.2, regard_lean), ("regard_gone", 3.1, regard_gone), ("lead_show", 2.2, lead_show),
        ("lead_wait", 2.5, lead_wait), ("lead_hear", 1.8, lead_hear), ("lead_met", 3.9, lead_met), ("reach_cup", 4.8, reach_cup),
        ("reach_let", 3.8, reach_let), ("feel_ground", 4.0, feel_ground), ("feel_air", 3.7, feel_air), ("lose_you", 4.0, lose_you))})


# ---------------------------------------------------------------- the Hollow
FLAKES = ["flake_%d" % i for i in range(1, 11)]
RAGS = ("shroud_left", "shroud_left_tip", "shroud_right")


def flakes(p, t, f):
    """Each flake moved by f(i, t) -> (x, y, z), later ones a little later."""
    for i, n in enumerate(FLAKES):
        pos(p, n, *f(i, t - .03 * i))


def almost_whole(t):
    """For a moment it is one of the First again: the flakes run in, the halo closes up, it stands upright in the air with
    its head up, and holds its hands before it as they do. It can't keep that. It comes loose from the hands up, and drifts."""
    p = {}
    sink = window(t, 0, .45, .5, .95)
    w = env(t, .5, 1.3, 2.55, 2.95, .04)
    hand = env(t, 1.15, 1.9, 2.5, 3.0, .05)
    gone = env(t, 2.6, 2.95, 3.3, 4.2, .15)
    pos(p, "root", 0, -3.6 * sink + 2.4 * w - 3.4 * gone, 0)
    rot(p, "torso", 16 * sink - 9 * w + 15 * gone, 0, 5 * gone)
    rot(p, "chest", 13 * sink - 9 * w + 11 * gone, 0, 0)
    rot(p, "neck", 9 * sink - 6 * w + 8 * gone, 0, 0)
    rot(p, "head", 17 * sink - 21 * w + 25 * gone, 0, -16 * gone)
    pos(p, "head", 0, 2.8 * gone, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, 6 * w + 10 * sink, 0, s * (-9 * w + 24 * gone))
        rot(p, "forearm_" + side, 10 * w - 24 * sink, 0, 0)
        rot(p, "thigh_" + side, -8 * w + 12 * gone, 0, 0)
        rot(p, "shin_" + side, -15 * w + 20 * sink + 18 * gone, 0, 0)
        rot(p, "foot_" + side, -22 * w, 0, 0)
        for k, b in enumerate(("hand_", "forearm_", "upper_arm_")):
            g = env(t, 2.5 + .12 * k, 2.85 + .12 * k, 3.3, 4.1, .2) * (1.0 if s > 0 else .6)
            pos(p, b + side, s * -1.0 * g, -1.7 * g, .8 * g)
    for side, s, h in (("right", 1, hand), ("left", -1, env(t, 1.3, 2.0, 2.4, 2.9, .05))):
        rot(p, "upper_arm_" + side, -6 * h, 0, s * 13 * h)
        rot(p, "forearm_" + side, -58 * h, -s * 34 * h, 0)
        rot(p, "hand_" + side, -16 * h, 0, 0)
    for i, h in enumerate(("halo_1", "halo_2", "halo_3", "halo_4")):
        pos(p, h, (-1, -.3, .3, 1)[i] * 1.6 * w + (1, .4, -.4, -1)[i] * 4 * gone, 1.4 * w - 3.0 * gone * (1 + i % 2), 0)
    rot(p, "halo", 8 * w + 14 * gone, 0, 0)

    def fl(i, u):
        k, out = env(u, .5, 1.1, 2.5, 2.8, .05), window(u, 2.55, 2.95, 3.2, 4.0)
        a = i * 2.1
        x = (-5, 6, -9.5, 9.6, -4.5, 4, -1.5, 2.5, -10, 9)[i]
        return -.62 * x * k + 4 * out * math.cos(a), 3 * out * math.sin(1.7 * a), 3.4 * out * math.sin(a)
    flakes(p, t, fl)
    for i, n in enumerate(RAGS):
        rot(p, n, -8 * w + 16 * window(t, 2.65 + .1 * i, 3.0 + .1 * i, 3.2, 4.0), 0, 0)
    return p


def bow_apart(t):
    """It still knows a bow. It goes down as the First go down, and part of it goes on: the head comes off its neck, the
    arms off its shoulders, and hang lower than they should; it draws up, and they come after it into their places."""
    p = {}
    lift = window(t, 0, .3, .36, .7)
    d = env(t, .4, 1.1, 2.35, 3.1, .04)
    off = env(t, .95, 1.5, 2.6, 3.35, .18)
    pos(p, "root", 0, 1.6 * lift - 2.4 * d, 2.6 * d)
    rot(p, "torso", -6 * lift + 29 * d, 0, 0)
    rot(p, "chest", -6 * lift + 21 * d, 0, 0)
    rot(p, "neck", 9 * d, 0, 0)
    rot(p, "head", -13 * lift + 20 * d + 17 * off, 0, 14 * off)
    pos(p, "head", 1.2 * off, 5.5 * off, -2.2 * off)
    rot(p, "upper_arm_right", -46 * d, 0, 0)
    rot(p, "forearm_right", -24 * d, 0, 0)
    rot(p, "upper_arm_left", -52 * d, 0, -5 * d)
    rot(p, "forearm_left", -8 * d, 0, 0)
    for k, (b, dly) in enumerate((("upper_arm_", 0), ("forearm_", .1), ("hand_", .2))):
        for side, s in SIDES:
            g = env(t, 1.0 + dly + .1 * (s > 0), 1.45 + dly + .1 * (s > 0), 2.6, 3.3, .25)
            pos(p, b + side, -s * .4 * g, -2.0 * g, 0)
    for side, s in SIDES:
        rot(p, "thigh_" + side, 9 * d, 0, 0)
        rot(p, "shin_" + side, 16 * d - 8 * lift, 0, 0)
    for i in range(4):
        pos(p, "halo_%d" % (i + 1), 0, -1.5 * env(t, 1.0 + .08 * i, 1.5 + .08 * i, 2.5, 3.2, .3), -3.5 * off * (1 + .3 * i))
    rot(p, "halo", 22 * off, 0, 0)
    flakes(p, t, lambda i, u: (0, -(3.5 + i % 4) * window(u, 1.0, 1.55, 2.4, 3.2), -(3 + i % 3) * window(u, .9, 1.4, 2.4, 3.2)))
    for i, n in enumerate(RAGS):
        rot(p, n, 12 * lift - 14 * d + 13 * settle(t, 1.1 + .1 * i, 1, 1, 2), 0, 0)
    return p


def hold_together(t):
    """Somebody this close stirs the air, and it is only air: its pieces start apart. It catches hold of its own ribs with
    both long arms, bends over them, and keeps itself; and little by little lets go."""
    p = {}
    b = snap(t, .06, .16, .25) * (1 - sst(.75, 1.2, t))
    hug = env(t, .6, 1.1, 2.7, 3.5, .06)
    sq = window(t, 1.3, 1.5, 1.6, 1.95) + window(t, 2.0, 2.2, 2.3, 2.65)
    pos(p, "root", 0, 1.6 * b - 2.6 * hug, 3.0 * b + 1.5 * hug)
    rot(p, "torso", -11 * b + 15 * hug + 3 * sq, 0, 0)
    rot(p, "chest", -10 * b + 16 * hug + 3 * sq, 0, 0)
    rot(p, "neck", 9 * hug, 0, 0)
    rot(p, "head", -17 * b + 23 * hug, 0, 12 * hug)
    pos(p, "head", 0, 3.6 * b, 1.0 * b)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -18 * b - 34 * hug, 0, s * (34 * b - 9 * hug))
        rot(p, "forearm_" + side, -14 * b - (96 if s > 0 else 84) * hug, -s * 52 * hug, 0)
        rot(p, "hand_" + side, -20 * b - 6 * hug, 0, 0)
        pos(p, "upper_arm_" + side, -s * 3.0 * b, .8 * b, 0)
        pos(p, "forearm_" + side, -s * 1.6 * b, -1.2 * b, 0)
        pos(p, "hand_" + side, -s * 1.0 * b, -1.6 * b, 0)
        rot(p, "thigh_" + side, -20 * hug - 6 * sq, 0, 0)
        rot(p, "shin_" + side, 34 * hug + 10 * b, 0, 0)
        pos(p, "shin_" + side, 0, -1.8 * b, 0)
    for i, h in enumerate(("halo_1", "halo_2", "halo_3", "halo_4")):
        pos(p, h, WIDE[i][0] * (5 * b - 1.6 * hug), WIDE[i][1] * 5 * b - 2 * hug, 0)

    def fl(i, u):
        a, o = i * 2.1, 6.5 * snap(u, .05, .2, .2) * (1 - sst(.8, 1.4, u)) - 2.5 * window(u, 1.0, 1.4, 2.6, 3.4)
        return o * math.cos(a), .6 * o * math.sin(1.7 * a), o * math.sin(a)
    flakes(p, t, fl)
    for i, n in enumerate(RAGS):
        rot(p, n, 30 * b - 8 * hug, 0, 0)
    return p


def mote_yearn(t):
    """A mote in your hand. All of it leans to that, like smoke to a draught: arms out, head out, the flakes streaming
    ahead, its legs left behind; it strains there; and the draught drops, and it hangs as it hung."""
    p = {}
    back = window(t, 0, .3, .36, .7)
    a = env(t, .4, 1.15, 2.7, 3.7, .06)
    st = a * wave(t, .55)
    pos(p, "root", 0, -1.4 * back - 4.0 * a, 2.6 * back - 5.5 * a - .5 * st)
    rot(p, "pelvis", -8 * back + 26 * a, 0, 0)
    rot(p, "torso", -6 * back + 14 * a, 0, 0)
    rot(p, "chest", -6 * back + 11 * a, 0, 0)
    rot(p, "neck", 4 * a, 0, 0)
    rot(p, "head", 10 * back - 46 * a, 0, 6 * a)
    pos(p, "head", 0, 1.4 * a, -3.0 * a)
    for side, s in SIDES:
        l = env(t, .55 if s > 0 else .75, 1.35, 2.6, 3.5, .07)
        rot(p, "upper_arm_" + side, 14 * back - 134 * l, 0, s * (2 * l - 3 * back))
        rot(p, "forearm_" + side, -16 * back + 4 * l, 0, 0)
        rot(p, "hand_" + side, -10 * l + 5 * st, 0, 0)
        for k, b in enumerate(("upper_arm_", "forearm_", "hand_")):
            pos(p, b + side, 0, -(.6 + .6 * k) * l, 0)
        rot(p, "thigh_" + side, 14 * a + 3 * st, 0, 0)
        rot(p, "shin_" + side, 22 * a - 8 * back, 0, 0)
        rot(p, "foot_" + side, 14 * a, 0, 0)
    pos(p, "halo", 0, 0, -4 * a)
    rot(p, "halo", 24 * a, 0, 0)
    flakes(p, t, lambda i, u: (0, 1.6 * wave(u, 1.1, i) * a, -(9 + 2.2 * (i % 5)) * env(u, .45, 1.2 + .06 * i, 2.6, 3.4, .1)))
    for i, n in enumerate(RAGS):
        rot(p, n, 12 * back - 6 * a + 7 * a * wave(t, .6, i), 0, 0)
    rot(p, "tabard_back", 14 * a, 0, 0)
    rot(p, "tabard_front", 16 * a, 0, 0)
    return p


def hollow():
    m = Moments("hollow", "drift")
    write("hollow", {n: m.once(L, fn) for n, L, fn in (
        ("almost_whole", 4.3, almost_whole), ("bow_apart", 3.5, bow_apart), ("hold_together", 3.7, hold_together), ("mote_yearn", 3.9, mote_yearn))})


# ---------------------------------------------------------------- the Threshold Keeper
CHAIN = ("chain_1", "chain_2", "chain_3", "keystone")


def bar_way(t):
    """Its post is a door. It swings the keystone back on its chain, and round, and sets it down before its feet with a
    blow that goes up through all of it; stands over that; and hauls it in again."""
    p = {}
    wind = window(t, 0, .55, .62, .95)
    out = env(t, .66, 1.0, 2.6, 3.4, .03)
    hit = settle(t, 1.0, 1, 2.6, 5)
    glare = env(t, 1.25, 1.8, 2.5, 3.1, .06)
    pos(p, "pelvis", 0, -1.8 * wind - 3.0 * out - 1.8 * hit, 1.0 * wind - 1.4 * out)
    rot(p, "pelvis", 0, 7 * wind - 4 * out, 0)
    rot(p, "waist", -4 * wind + 8 * out + 3 * hit, 14 * wind - 8 * out, 0)
    rot(p, "chest", -7 * wind + 9 * out - 5 * glare + 4 * hit, 20 * wind - 13 * out + 6 * glare, 0)
    rot(p, "head", 6 * wind - 14 * out + 12 * glare + 5 * hit, -26 * wind + 14 * out, 0)
    rot(p, "visor_top", -20 * glare, 0, 0)
    rot(p, "visor_bottom", 13 * glare, 0, 0)
    arm = 42 * wind - 50 * out
    rot(p, "upper_arm_right", arm, 0, 24 * wind - 2 * out)
    rot(p, "forearm_right", -14 * wind - 4 * out, -18 * out, 0)
    plumb = -(arm - 14 * wind - 4 * out + 17 * out - 11 * wind)
    rot(p, "chain_1", .8 * plumb + 26 * window(t, .15, .5, .6, .8) - 30 * window(t, .7, .85, .9, 1.02), 0, -16 * wind)
    rot(p, "chain_2", .2 * plumb + 14 * window(t, .2, .55, .62, .85), 0, 0)
    rot(p, "keystone", 14 * window(t, .25, .6, .66, .9) + 4 * hit, 0, 0)
    rot(p, "upper_arm_left", -16 * wind + 10 * out, 0, -16 * wind - 13 * out)
    rot(p, "forearm_left", -30 * wind - 26 * out, 0, 0)
    rot(p, "hand_left", -14 * out, 0, 0)
    return p


def visor_open(t):
    """Nobody has bowed to it in a very long time. The whole of it grinds down to your height, by hitches; the visor
    opens, and what looks out at you there is not stone. The visor drops shut. It stands up."""
    p = {}
    d = (.35 * sst(.15, .5, t) + .3 * sst(.65, .95, t) + .35 * sst(1.1, 1.4, t)) * (1 - sst(3.0, 3.9, t))
    v = arrive(t, 1.55, 1.9, .12) * (1 - ss(2.72, 2.8, t))
    tilt = env(t, 1.95, 2.25, 2.6, 2.95, .08)
    jar = settle(t, 2.8, 1, 4, 7) + .7 * (settle(t, .5, 1, 4, 7) + settle(t, .95, 1, 4, 7) + settle(t, 1.4, 1, 4, 7))
    pos(p, "pelvis", 0, -4.2 * d - .5 * jar, 2.2 * d)
    rot(p, "waist", 15 * d + jar, 0, 0)
    rot(p, "chest", 17 * d + 1.5 * jar, 0, 0)
    rot(p, "head", -7 * d + 9 * d * d + 3 * jar, 0, 17 * tilt)
    pos(p, "head", 0, 0, -1.6 * v)
    rot(p, "visor_top", -40 * v, 0, 0)
    rot(p, "visor_bottom", 28 * v, 0, 0)
    for side, s in SIDES:
        rot(p, "upper_arm_" + side, -30 * d, 0, s * 9 * d)
        rot(p, "forearm_" + side, -12 * d, 0, 0)
    rot(p, "chain_1", 7 * d + 6 * jar, 0, 5 * tilt)
    rot(p, "keystone", 5 * d, 0, 0)
    return p


def slack_arm(t):
    """Four small ones work it from inside. Whoever has the left arm nods off: the arm sinks, drops, and swings like a dead
    thing. The head turns to it. A jerk; another; the arm is hauled up, too high, and put where it belongs."""
    p = {}
    out = env(t, .1, .55, .8, .95, .05)
    dead = arrive(t, .85, 1.0, 0) * (1 - ss(2.35, 2.5, t))
    sw = 1.15 * settle(t, .95, 1, .95, 1.0) * (1 - ss(2.3, 2.45, t))
    look = arrive(t, 1.25, 1.65, .08) * (1 - sst(3.1, 3.7, t))
    yank = .5 * snap(t, 2.35, .1, .2) + .5 * snap(t, 2.68, .12, .3)
    high = yank * (1 - sst(3.05, 3.4, t))
    jolt = settle(t, .97, 1, 3, 5) + settle(t, 2.4, 1, 4, 7) + settle(t, 2.74, 1, 4, 6) + settle(t, 3.4, 1, 4, 7)
    pos(p, "pelvis", -1.0 * dead, -2.6 * dead - 1.0 * jolt, 0)
    rot(p, "waist", 0, 0, -5 * dead + 2 * jolt)
    rot(p, "chest", 3 * dead - 6 * high, -9 * dead + 4 * high, -8 * dead + 7 * high)
    rot(p, "head", 17 * look, -44 * look, -7 * look + 3 * jolt)
    rot(p, "visor_top", -14 * look + 26 * window(t, 2.36, 2.42, 2.5, 2.7), 0, 0)
    rot(p, "visor_bottom", 9 * look, 0, 0)
    rot(p, "upper_arm_left", -38 * out + 50 * sw - 84 * high, 0, -26 * out - 9 * dead * (1 - high) - 32 * high)
    rot(p, "forearm_left", -30 * out + 34 * sw + 12 * dead * (1 - high) - 40 * high, 0, 0)
    rot(p, "hand_left", 40 * dead * (1 - high) + 26 * sw - 20 * high, 0, 0)
    rot(p, "upper_arm_right", -7 * dead - 6 * high, 0, 8 * dead)
    rot(p, "chain_1", 9 * settle(t, 1.0, 1, 1.4, 2) + 9 * settle(t, 2.7, 1, 1.4, 2), 0, 6 * dead * (1 - high))
    rot(p, "keystone", 8 * settle(t, 1.15, 1, 1.4, 2) + 8 * settle(t, 2.85, 1, 1.4, 2), 0, 0)
    return p


def threshold_keeper():
    m = Moments("threshold_keeper", "idle_guard", legs=[[("thigh_" + side, (0, 2)), ("shin_" + side, (0,)), ("foot_" + side, (0, 1, 2))] for side, _ in SIDES])
    write("threshold_keeper", {"bar_way": m.once(3.6, bar_way), "visor_open": m.once(4.1, visor_open), "slack_arm": m.once(4.0, slack_arm)})


# ---------------------------------------------------------------- the Onlooker
def threads(p, f):
    """f(i, j) -> (x, y) degrees for joint j of thread i."""
    for i in range(3):
        for j in range(4):
            x, y = f(i, j)
            rot(p, "trail_%d_%d" % (i + 1, j + 1), x, y, 0)


FAN = ((1, 0), (-.7, -1), (-.7, 1))


def take_in(t):
    """Somebody. It starts back, lids thrown wide, the pupil a point; then it comes on, and comes on, the iris turning
    and the pupil opening until there is hardly anything else; it has had its look; and it floats back."""
    p = {}
    b = snap(t, .06, .14, .15) * (1 - sst(.85, 1.45, t))
    on = env(t, .95, 1.8, 2.5, 3.3, .06)
    wide = env(t, 1.2, 2.0, 2.45, 2.8, .05)
    pos(p, "root", 0, 3.4 * b - 1.6 * on, 6.0 * b - 9.0 * on)
    rot(p, "body", -20 * b + 11 * on, 0, 9 * b - 17 * on)
    rot(p, "eye", 11 * b - 5 * on, 0, 0)
    rot(p, "lid_top", -17 * b - 8 * wide + 19 * window(t, 2.5, 2.7, 2.75, 3.1), 0, 0)
    rot(p, "lid_bottom", 14 * b + 7 * wide - 13 * window(t, 2.5, 2.7, 2.75, 3.1), 0, 0)
    scl(p, "pupil", 1 - .62 * b + 1.05 * wide, 1 - .62 * b + 1.05 * wide, 1)
    scl(p, "iris", 1 + .05 * b + .07 * wide, 1 + .05 * b + .07 * wide, 1)
    rot(p, "iris", 0, 0, 100 * sst(1.0, 2.3, t) - 100 * sst(2.5, 3.5, t))
    threads(p, lambda i, j: tuple((26 if j == 0 else 7) * FAN[i][k] * snap(t, .08 + .03 * j, .16, .2) * (1 - sst(.8, 1.4, t))
                                  - (13 if j == 0 else 5) * FAN[i][k] * env(t, 1.0 + .08 * j, 1.8 + .08 * j, 2.4, 3.3) for k in (0, 1)))
    return p


def close_lids(t):
    """An eye that never shuts, shuts: the lids come together all the way and it leans its whole round self toward you,
    blind, for as long as you could do anything you liked. It opens them on you again, a crack, then wide."""
    p = {}
    lift = window(t, 0, .25, .3, .6)
    shut = env(t, .35, .85, 2.0, 2.75, 0)
    crack = window(t, 2.0, 2.2, 2.35, 2.75)
    bow = env(t, .45, 1.15, 2.1, 3.0, .06)
    beat = arc(t, 2.7, 3.05)
    pos(p, "root", 0, 1.6 * lift - 4.4 * bow, -3.6 * bow)
    rot(p, "body", -9 * lift + 30 * bow, 0, 6 * bow)
    rot(p, "lid_top", -9 * lift + LID[0] * shut - 8 * beat, 0, 0)
    rot(p, "lid_bottom", 7 * lift - LID[1] * shut + 6 * beat, 0, 0)
    scl(p, "pupil", 1 + .35 * lift - .3 * crack + .4 * beat, 1 + .35 * lift - .3 * crack + .4 * beat, 1)
    threads(p, lambda i, j: ((-9 if j == 0 else -5) * env(t, .6 + .1 * j, 1.3 + .1 * j, 2.0, 3.0) + 10 * lift * (j == 0), (8 if j == 0 else 4) * FAN[i][1] * bow))
    return p


LID = (47, 42)


def stare_back(t):
    """You stare; it stares. It draws itself in, trembling, the pupil closing down; and it is the eye that gives way: it
    slides off to one side, comes back to see if you are still at it, and rolls off to the other."""
    p = {}
    hard = sst(.05, .9, t) * (1 - ss(1.3, 1.42, t))
    tr = hard * ss(.4, 1.1, t)
    y = 46 * (snap(t, 1.3, .12, .1) - snap(t, 1.95, .1, .1) - .95 * snap(t, 2.3, .16, .1) + .95 * sst(2.9, 3.5, t))
    off = window(t, 1.3, 1.45, 3.0, 3.5)
    pos(p, "root", .3 * tr * wave(t, .09), -1.6 * hard - 1.4 * off, -4.0 * hard + 3.0 * off)
    rot(p, "body", 7 * hard - 4 * off, .35 * y, -.22 * y)
    rot(p, "eye", -5 * off, .75 * y, 0)
    rot(p, "lid_top", 13 * hard + 5 * off + tr * wave(t, .1), 0, 0)
    rot(p, "lid_bottom", -12 * hard - 3 * off, 0, 0)
    scl(p, "pupil", 1 - .52 * hard + .3 * off, 1 - .52 * hard + .3 * off, 1)
    threads(p, lambda i, j: (1.8 * tr * wave(t, .1, i + j) * (j + 1) + 5 * off * (j > 0), -.16 * y * (j + 1)))
    return p


def follow_hop(t):
    """What goes up must come down, and it goes with it: up, over the top, down, a beat behind you, twice, all of it
    following the pupil; and a third time, though you have stopped."""
    p = {}
    hop = lambda u: arc(u, .15, .85) + arc(u, .95, 1.65) + .55 * arc(u, 1.85, 2.45)
    a, b = hop(t), hop(t - .13)
    dn = window(t, .8, .92, .95, 1.1) + window(t, 1.6, 1.72, 1.76, 1.95) + window(t, 2.4, 2.52, 2.56, 2.8)
    pos(p, "root", 0, 6.5 * b - 1.8 * dn, 0)
    rot(p, "eye", -25 * a + 13 * dn, 0, 0)
    rot(p, "body", -10 * b + 7 * dn, 0, 8 * (arc(t - .13, .15, .85) - arc(t - .13, .95, 1.65)))
    rot(p, "lid_top", -13 * a + 9 * dn, 0, 0)
    rot(p, "lid_bottom", 5 * a - 8 * dn, 0, 0)
    scl(p, "pupil", 1 + .25 * a - .2 * dn, 1 + .25 * a - .2 * dn, 1)
    threads(p, lambda i, j: ((17 if j == 0 else 9) * (hop(t - .2 - .07 * j) - .5 * hop(t - .4 - .07 * j)), 0))
    return p


def thirst(t):
    """Experience, bottled. The pupil swells, and the threads come round from behind it, one after another, past its
    rim toward your hand, and taste the air there. It minds itself, and gathers them in."""
    p = {}
    on = env(t, .35, 1.15, 2.8, 3.6, .06)
    pos(p, "root", 0, -1.8 * on, -5.0 * on + 1.6 * window(t, 0, .25, .3, .55))
    rot(p, "body", 12 * on, 0, 10 * on * wave(t, 2.2))
    rot(p, "lid_top", -11 * on + 20 * window(t, 2.75, 2.95, 3.0, 3.35), 0, 0)
    rot(p, "lid_bottom", 8 * on - 13 * window(t, 2.75, 2.95, 3.0, 3.35), 0, 0)
    scl(p, "pupil", 1 + .75 * on, 1 + .75 * on, 1)
    rot(p, "iris", 0, 0, 40 * on)

    def f(i, j):
        k = env(t, .5 + .28 * i, 1.3 + .28 * i + .05 * j, 2.75, 3.5, .06)
        lick = 8 * j * k * wave(t, .7, 1.4 * i - .8 * j)
        r = (84, 2, 22, 34)[j] * k
        return r * (FAN[i][0] if i == 0 else -.35) + lick, r * FAN[i][1] * 1.05
    threads(p, f)
    return p


def onlooker():
    m = Moments("onlooker", "idle")
    write("onlooker", {n: m.once(L, fn) for n, L, fn in (
        ("take_in", 3.6, take_in), ("close_lids", 3.3, close_lids), ("stare_back", 3.6, stare_back), ("follow_hop", 3.1, follow_hop), ("thirst", 3.7, thirst))})


# ---------------------------------------------------------------- those the First bow to
def two_legs():
    return [[("thigh_" + s, (0, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s, _ in SIDES]


def stilled_kin(t):
    """Hands go up over it: it knows what that is, and has its own up round its head already, and is half its height.
    Nothing falls. It looks. And it stands up under the halo, straight, as it has not stood since the irons."""
    p = {}
    c = snap(t, .16, .2, .1) * (1 - sst(1.25, 1.9, t))
    peek = window(t, .95, 1.1, 1.25, 1.6)
    tall = env(t, 1.55, 2.35, 3.2, 4.0, .08)
    pos(p, "pelvis", 0, -3.4 * c + .3 * tall, 1.6 * c)
    rot(p, "torso", 15 * c - 7 * tall, 0, 0)
    rot(p, "chest", 17 * c - 15 * tall, 0, 0)
    rot(p, "neck", 9 * c - 10 * tall, 0, 0)
    rot(p, "head", 16 * c - 28 * peek - 22 * tall, 0, 10 * peek)
    rot(p, "brow", -9 * tall, 0, 0)
    rot(p, "jaw", 9 * c + 8 * tall, 0, 0)
    pos(p, "torso", 0, .8 * tall, 0)
    for side, s in SIDES:
        lag = env(t, 1.6 if s > 0 else 1.75, 2.5, 3.2, 4.0, .08)
        k = c * (1 - .3 * peek * (s > 0))
        rot(p, "upper_arm_" + side, -112 * k + 8 * lag, -s * 16 * k, s * 17 * lag)
        rot(p, "forearm_" + side, -88 * k - 8 * lag, -s * 20 * k, 0)
        rot(p, "hand_" + side, -20 * k - 24 * lag, s * 34 * lag, 0)
    rot(p, "rag_front", -10 * c + 5 * settle(t, 2.2, 1, 1.4, 3), 0, 0)
    rot(p, "rag_back", 8 * c, 0, 0)
    rot(p, "chain_1", 12 * settle(t, .4, 1, 1.6, 2.4) - 12 * settle(t, 2.2, 1, 1.4, 2.4), 0, 0)
    return p


def stilled_answer(t):
    """The other goes down before it. It has never been bowed to; it looks at that; it holds its two hands out, open, with
    the marks of the irons up, and lowers its head over them."""
    p = {}
    step = window(t, 0, .3, .4, .8)
    h = env(t, .75, 1.45, 2.8, 3.6, .07)
    bow = env(t, 1.6, 2.2, 2.75, 3.5, .06)
    pos(p, "pelvis", 0, -1.0 * step - 2.2 * h, 1.4 * step - .8 * h)
    rot(p, "torso", -5 * step + 9 * h, 0, 0)
    rot(p, "chest", -6 * step + 11 * h, 0, 0)
    rot(p, "neck", 9 * bow, 0, 0)
    rot(p, "head", -9 * step - 8 * h + 34 * bow, 0, 11 * window(t, .2, .5, 1.3, 1.8))
    for side, s in SIDES:
        a = env(t, .75 if s > 0 else .95, 1.6, 2.8, 3.6, .07)
        rot(p, "upper_arm_" + side, -48 * a, 0, s * 4 * a)
        rot(p, "forearm_" + side, -38 * a, 0, 0)
        rot(p, "hand_" + side, -10 * a, -s * 75 * a, 0)
    rot(p, "rag_front", -9 * h, 0, 0)
    rot(p, "chain_1", 9 * settle(t, 1.3, 1, 1.4, 2.4), 0, 0)
    return p


def wick_kin(t):
    """Something so tall bends over it, and it ducks behind its own lamp. Then there is a ring of lights over its head:
    its face goes up to that, its lids open, and the flame in it stands up as tall as it can."""
    p = {}
    c = snap(t, .16, .18, .12) * (1 - sst(1.2, 1.75, t))
    up = env(t, 1.45, 2.2, 3.2, 4.0, .08)
    pos(p, "pelvis", 0, -3.2 * c + .15 * up, 1.6 * c)
    rot(p, "spine", 10 * c - 5 * up, 0, 0)
    rot(p, "chest", 13 * c - 13 * up, 10 * c, 0)
    rot(p, "neck", 8 * c - 14 * up, 0, 0)
    rot(p, "head", 13 * c - 26 * up, 0, -9 * c + 8 * up)
    rot(p, "cap", 6 * settle(t, .3, 1, 2, 3) - 6 * up, 0, 0)
    for n in ("lid_left", "lid_right"):
        rot(p, n, -14 * up, 0, 0)
    scl(p, "flame", 1 - .15 * c + .1 * up, 1 - .3 * c + .2 * up, 1 - .15 * c + .1 * up)
    scl(p, "flame_tip", 1, 1 + .2 * up * (1 + .5 * wave(t, .3)), 1)
    a = -46 * c - 34 * up
    rot(p, "upper_arm_right", a, 8 * c, 0)
    rot(p, "forearm_right", -14 * c - 10 * up, 0, 0)
    rot(p, "pole", 40 * c + 14 * up, 0, 0)
    rot(p, "lamp_1", 6 * c + 30 * up - 8 * settle(t, .4, 1, 1.4, 2) + 8 * settle(t, 2.0, 1, 1.2, 1.6), 0, 0)
    rot(p, "upper_arm_left", -76 * c - 20 * up, 0, -26 * up)
    rot(p, "forearm_left", -66 * c - 14 * up, 24 * c, 0)
    rot(p, "hand_left", -24 * up, 0, 0)
    return p


def wick_answer(t):
    """The tall one is on its knee, and their faces are on a level. It opens its arm from its cage, so that the light falls
    on that face, and makes its own small bow behind it."""
    p = {}
    o = env(t, .35, .95, 2.9, 3.6, .1)
    bow = env(t, 1.5, 2.0, 2.45, 3.2, .1)
    pos(p, "pelvis", 0, -1.4 * window(t, 0, .25, .3, .6) - 1.5 * bow, -1.0 * o + 1.6 * bow)
    rot(p, "spine", 5 * bow, 0, 0)
    rot(p, "chest", -10 * o + 26 * bow, 0, 0)
    rot(p, "neck", 8 * bow, 0, 0)
    rot(p, "head", 6 * o + 15 * bow, 0, 14 * o * (1 - bow))
    rot(p, "cap", 7 * settle(t, 1.95, 1, 1.8, 3), 0, 0)
    scl(p, "flame", 1 + .08 * o, 1 + .3 * o, 1 + .08 * o)
    rot(p, "upper_arm_left", -18 * o, 0, -44 * o)
    rot(p, "forearm_left", -20 * o, 0, 0)
    rot(p, "hand_left", -16 * o, 0, 0)
    rot(p, "upper_arm_right", 8 * o - 24 * bow, 0, 14 * o)
    rot(p, "pole", -4 * o + 6 * bow, 0, 0)
    rot(p, "lamp_1", 9 * settle(t, .9, 1, 1.3, 1.8) + 9 * settle(t, 2.0, 1, 1.3, 1.8), 0, 0)
    return p


def stilled():
    m = Moments("stilled", "free_idle", legs=two_legs())
    write("stilled", {"free_kin": m.once(4.2, stilled_kin), "free_kin_answer": m.once(3.8, stilled_answer)})


def wick():
    m = Moments("wick", "free_idle", legs=two_legs())
    write("wick", {"free_kin": m.once(4.2, wick_kin), "free_kin_answer": m.once(3.8, wick_answer)})


ALL = {f.__name__: f for f in (the_first, peeled, hollow, threshold_keeper, onlooker, stilled, wick)}

if __name__ == "__main__":
    for n in sys.argv[1:] or ALL:
        ALL[n]()
