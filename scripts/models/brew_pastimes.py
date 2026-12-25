#!/usr/bin/env python3
"""How the End Brewer and the Ingestor work, feed, give and pass the time (brewer/EndBrewer, brewer/Ingestor, brewer/HeldWatch,
alive/antic/BrewPastimes), and how an Overfull one stands about. One-shots leave the first pose of the main idle and come back to
it; the loops are what a Brewer stands in while it brews, stage by stage.

What a Brewer is given it takes in one way: its bulb is a lid. It darts at the thing, smells it, tips the bulb back, drops it in and
claps the bulb shut on it at LAND; only what comes after that differs (the renderer draws the thing itself: client/TakenItem).

Usage: python3 scripts/models/brew_pastimes.py [end_brewer|ingestor|overfull] [clip ...]   (after brew_antics.py)
"""
import math
import sys

import end_brewer_anims as eb
import ingestor_anims as ig
import overfull_anims as of
from animlib import write
from brew_antics import EB, IG, IGL, OF, fade, shot
from posekit import TAU, arrive, clamp, clip, loop_noise, merge, pos, rot, scl, settle, ss, sst, window

LAND = 1.15  # EndBrewer.LANDS, TakenItem: what it is given drops into the brew
SHUT = 1.24


def beats(t, *at, up=0.06, hold=0.03, down=0.12):
    return sum(window(t, a, a + up, a + up + hold, a + up + hold + down) for a in at)


def shake(t, a, b, period, late=0.0):
    """A shudder from a to b, `late` seconds behind."""
    u = t - late
    return window(u, a, a + 0.12, b - 0.25, b) * math.sin(TAU * (u - a) / period)


def crane(p, up):
    """The neck stretched up by about `up` px. (eb.crane stretches it one way only, which pulls a tipped bulb long.)"""
    wide, tall = 1 + 0.2 * up, 1 + 0.4 * up
    scl(p, "neck", wide, tall, wide)
    scl(p, "head", 1 / wide, 1 / tall, 1 / wide)
    pos(p, "neck", 0, 0.3 * up, 0)


def lid(p, k):
    """The bulb tipped back off the collar like a lid, hinged on its back edge."""
    a = 86 * k
    s, c = math.sin(math.radians(a)), math.cos(math.radians(a))
    pos(p, "head", 0, 2.6 * s - 0.7 * k, 2.6 - 2.6 * c + 1.1 * k)
    rot(p, "head", -a, 0, 0)


def swell(p, k):
    """The bowl blown up by k (below 0: flattened and wide)."""
    scl(p, "body", 1 + 0.35 * k, 1 + k, 1 + 0.35 * k)


def step(p, n, k):
    """A peg picked up by k px."""
    pos(p, n, 0, k, 0)


# ================================================================ the End Brewer: taking
def take(p, t, sniffs=(0.42, 0.62), doubt=0.0, open_to=SHUT):
    """It sees it, darts out for it, smells it, throws its bulb back and has it in."""
    draw = window(t, 0.0, 0.08, 0.1, 0.2)
    out = arrive(t, 0.1, 0.28, 0.16, 2.6, 7.0) * (1 - sst(0.72, 0.9, t))
    nose = beats(t, *sniffs, up=0.05, hold=0.02, down=0.09)
    up = window(t, 0.76, 0.96, open_to - 0.1, open_to + 0.02)
    clap = settle(t, open_to, 1.0, 3.2, 6.0) * (1 - sst(open_to + 0.6, open_to + 0.85, t))
    eb.press(p, 0.7 * draw + 0.5 * out - 0.5 * up + 1.3 * max(0.0, clap))
    rot(p, "body", -8 * draw + 17 * out - 9 * up + 4 * clap - 9 * doubt, 0, 0)
    pos(p, "body", 0, 0, -0.9 * out + 0.6 * up)
    rot(p, "liquid", -13 * out + 10 * up + 10 * clap, 0, 6 * clap)
    crane(p, 1.5 * out * (1 - 0.6 * doubt) + 0.5 * up)
    rot(p, "neck", 20 * out - 8 * up, 0, 0)
    lid(p, up)
    rot(p, "head", 12 * draw - 6 * out + 24 * nose + 12 * clap, 0, 9 * out * math.sin(TAU * (t - 0.2) / 0.9))
    pos(p, "neck", 0, -0.9 * max(0.0, clap), 0)
    eb.arms(p, 26 * draw - 58 * out - 70 * up, 14 * out + 78 * up - 20 * clap, 26 * draw - 54 * out - 70 * up, 22 * out + 72 * up - 26 * clap)
    eb.eyes(p, 0.5 * nose + 0.9 * window(t, open_to - 0.02, open_to + 0.03, open_to + 0.1, open_to + 0.2), 0.9 * out)
    return clap


def take_sweet(p, t):
    """Good: it holds it in, and it goes down; the brew turns over once, the whole of it stretches up on its pegs, a shiver
    runs out to the arms, and it stands with its bulb on one side, tasting."""
    take(p, t)
    gulp = window(t, 1.4, 1.52, 1.58, 1.76)
    up = arrive(t, 1.72, 1.98, 0.14, 2.2, 6.0) * (1 - sst(2.3, 2.7, t))
    tw = lambda d: shake(t, 1.95, 2.55, 0.13, d)
    turn = sst(1.35, 2.0, t) * (1 - sst(2.0, 2.8, t))
    eb.press(p, 0.8 * gulp - 1.0 * up)
    swell(p, -0.07 * gulp + 0.08 * up)
    rot(p, "liquid", 5 * tw(0.03), 70 * turn, 0)
    scl(p, "neck", 1 + 0.3 * gulp, 1, 1 + 0.3 * gulp)
    rot(p, "body", -4 * up, 5 * tw(0.0), 0)
    rot(p, "head", 10 * gulp - 10 * up, 7 * tw(0.05), 19 * window(t, 2.25, 2.5, 2.75, 3.05))
    eb.arms(p, 0, 30 * up + 16 * tw(0.06), 0, 34 * up - 16 * tw(0.08))
    eb.eyes(p, 0.85 * window(t, 1.5, 1.6, 2.2, 2.36))


def take_bitter(p, t):
    """Not nice, and it goes in all the same: it smells it, starts back, looks at it from the side, gets it over with. Nothing;
    then it reaches the bottom."""
    recoil = window(t, 0.5, 0.58, 0.68, 0.8)
    take(p, t, sniffs=(0.4,), doubt=recoil)
    rot(p, "head", -26 * recoil, 26 * recoil, 0)
    still = window(t, 1.5, 1.6, 1.84, 1.9)
    hit = window(t, 1.86, 1.96, 2.5, 2.8)
    tw = lambda d: shake(t, 1.92, 2.8, 0.15, d)
    after = settle(t, 2.75, 1.0, 1.6, 3.4) * fade(t, 3.4)
    eb.press(p, 1.5 * hit, 0.5 * hit)
    swell(p, -0.10 * hit)
    rot(p, "body", 8 * hit, 9 * tw(0.0), 5 * tw(0.04) + 4 * after)
    rot(p, "liquid", 0, -12 * tw(0.07), 8 * tw(0.05) - 7 * after)
    pos(p, "neck", 0, -1.6 * hit, 0)
    rot(p, "neck", 0, 0, 7 * tw(0.09))
    rot(p, "head", 12 * hit - 15 * window(t, 2.75, 2.95, 3.1, 3.4), 24 * tw(0.12), 11 * tw(0.1))
    eb.arms(p, -30 * hit, 16 * hit + 14 * tw(0.06), -26 * hit, 22 * hit - 14 * tw(0.1))
    eb.eyes(p, 0.95 * hit, 1.0 * still)


def take_fizz(p, t):
    """Something that goes off in it: a moment's quiet, it swells, claps both arms to itself, and it comes up as one great
    hiccup that lifts it off the ground; the bulb comes down askew and is set straight."""
    take(p, t)
    big = sst(1.42, 1.86, t) * (1 - ss(1.92, 1.98, t))
    rattle = big * math.sin(TAU * t / 0.09)
    a, b = 1.94, 2.24
    u = clamp((t - a) / (b - a))
    hop = 4 * u * (1 - u)
    land = settle(t, b, 1.0, 3.0, 5.0) * (1 - sst(2.8, 3.0, t))
    off = ss(1.95, 2.02, t) * (1 - sst(2.7, 2.82, t))
    fix = window(t, 2.6, 2.7, 2.8, 2.95)
    eb.press(p, 1.1 * big * (1 - hop) + 1.4 * max(0.0, land))
    pos(p, "root", 0, 3.6 * hop, 0)
    for n, (x, z) in eb.LEGS.items():
        rot(p, n, 6 * z * hop, 0, -5 * x * hop)
    swell(p, 0.17 * big + 0.09 * hop - 0.12 * max(0.0, land))
    rot(p, "body", 1.8 * rattle - 7 * hop, 0, 1.6 * rattle)
    rot(p, "liquid", 13 * land, 0, 3 * rattle - 9 * land)
    pos(p, "neck", 0, 0.8 * big + 2.2 * hop - 1.0 * max(0.0, land), 0)
    rot(p, "head", -8 * hop, 3 * rattle, 24 * off + 5 * land)
    eb.arms(p, -46 * big - 70 * fix, -8 * big + 80 * hop + 56 * fix, -46 * big, -8 * big + 86 * hop + 10 * fix)
    eb.eyes(p, 0.9 * window(t, 1.98, 2.03, 2.1, 2.2), 1.1 * big + 1.1 * window(t, 2.22, 2.3, 2.5, 2.62))


def take_glug(p, t):
    """Out of a bottle: the bulb stays back while it runs in, three swallows, each pushing it down on its pegs, a drip, and shut."""
    take(p, t, open_to=2.3)
    lump = beats(t, 1.18, 1.5, 1.84, up=0.08, hold=0.03, down=0.15)
    drip = window(t, 2.08, 2.14, 2.18, 2.28)
    level = sst(1.15, 2.0, t) * (1 - sst(2.5, 3.1, t))
    pat = window(t, 2.62, 2.76, 3.0, 3.16) * math.sin(TAU * (t - 2.62) / 0.24)
    eb.press(p, 0.9 * lump)
    swell(p, -0.05 * lump + 0.05 * level)
    scl(p, "neck", 1 + 0.34 * lump, 1, 1 + 0.34 * lump)
    eb.fill(p, 0.26 * level)
    rot(p, "liquid", 6 * lump, 0, 6 * math.sin(TAU * (t - 1.2) / 0.34) * window(t, 1.2, 1.3, 1.9, 2.3))
    pos(p, "head", 0, 0.6 * drip, 0)
    eb.arms(p, -30 * abs(pat), -20 * lump + 6 * pat, -30 * abs(pat), -20 * lump - 6 * pat)
    rot(p, "body", 0, 0, 3 * pat)
    rot(p, "head", -6 * window(t, 2.6, 2.76, 3.0, 3.2), 0, 9 * window(t, 2.6, 2.76, 3.0, 3.2))


def take_chew(p, t):
    """A mushroom, and it will not go down whole: the bowl works at it, first on one side and then on the other, swallows, stops,
    and looks down at itself: something in there has moved."""
    take(p, t)
    c = window(t, 1.45, 1.55, 2.3, 2.45)
    side = c * math.sin(TAU * (t - 1.45) / 0.36)
    chew = c * abs(math.sin(TAU * (t - 1.45) / 0.36))
    gulp = window(t, 2.42, 2.54, 2.6, 2.78)
    down = arrive(t, 2.86, 3.06, 0.12, 2.0, 6.0) * (1 - sst(3.5, 3.8, t))
    kick = settle(t, 3.14, 1.0, 4.5, 7.0) * (1 - sst(3.6, 3.8, t))
    eb.press(p, 0.7 * chew + 1.1 * gulp - 0.5 * down)
    swell(p, -0.05 * chew - 0.08 * gulp + 0.09 * kick)
    rot(p, "body", 0, 5 * side, 6 * side + 5 * kick)
    rot(p, "liquid", 0, 16 * side, -10 * side - 8 * kick)
    pos(p, "neck", 0.5 * side, -0.8 * gulp, 0)
    rot(p, "head", 5 * chew + 8 * gulp + 30 * down, 0, -10 * side + 12 * down)
    rot(p, "neck", 10 * down, 0, 0)
    eb.arms(p, -36 * down, 6 + 9 * chew + 14 * down, -36 * down, 6 + 9 * chew + 14 * down)
    eb.eyes(p, 0.6 * window(t, 1.5, 1.6, 2.6, 2.75), 1.1 * window(t, 2.95, 3.12, 3.5, 3.7))


def take_gel(p, t):
    """Breath Gel: it goes in with a slap and what is in there is springy now: up, down, less, and less; at the end it is still
    going a little, and holds itself round the middle to stop it."""
    take(p, t)
    w = settle(t, 1.3, 1.0, 2.1, 1.7) * (1 - sst(2.7, 3.1, t))
    late = settle(t, 1.38, 1.0, 2.1, 1.7) * (1 - sst(2.7, 3.1, t))
    hug = window(t, 2.35, 2.52, 2.9, 3.15)
    eb.press(p, 1.5 * max(0.0, w))
    pos(p, "root", 0, 1.8 * max(0.0, -w) * (1 - ss(1.9, 2.1, t)), 0)
    swell(p, -0.22 * w)
    rot(p, "liquid", 9 * late, 0, 11 * late)
    pos(p, "neck", 0, -1.1 * late, 0)
    rot(p, "head", 15 * late, 0, 9 * late)
    eb.arms(p, -64 * hug, 14 - 52 * late - 14 * hug, -64 * hug, 14 - 46 * late - 14 * hug)
    eb.eyes(p, 0.8 * hug, 0.9 * window(t, 1.36, 1.45, 2.1, 2.3))


def refuse(p, t):
    """No: one sniff, and the bulb is away over its other shoulder, collar shut, an arm up between it and that; a look back out of
    one eye; still there; away again."""
    out = arrive(t, 0.04, 0.24, 0.12, 2.4, 7.0) * (1 - ss(0.44, 0.58, t))
    nose = beats(t, 0.32)
    off = arrive(t, 0.46, 0.68, 0.1, 2.0, 6.0) * (1 - sst(1.9, 2.3, t))
    peep = window(t, 1.06, 1.18, 1.36, 1.46)
    huff = window(t, 1.5, 1.6, 1.66, 1.9)
    eb.press(p, 0.4 * out + 0.7 * off + 0.5 * huff)
    rot(p, "body", 15 * out - 11 * off, 15 * off, 6 * off)
    rot(p, "liquid", -9 * out + 9 * off, 0, -8 * off)
    pos(p, "neck", 0, -1.0 * off - 0.4 * huff, 0)
    rot(p, "neck", 20 * out, 0, 0)
    rot(p, "head", -9 * out + 24 * nose - 8 * off + 12 * huff, 62 * off - 44 * peep, -10 * off)
    swell(p, 0.05 * window(t, 1.36, 1.48, 1.52, 1.6) - 0.06 * huff)
    eb.arms(p, 24 * off, 6 * off, -78 * off, 40 * off)
    eb.eyes(p, 0.5 * nose + 0.7 * off * (1 - peep))


# ================================================================ at its brew
def loop_base(t, L, bub):
    p = {}
    eb.planted(p)
    eb.hide_clumps(p)
    eb.bubbles(p, t, L, *bub)
    return p


def brew_simmer(t):
    """What went in is still going down (4 s): it stands low over it and keeps quite still but for the brew, which stirs; a bubble,
    and it cocks its bulb; another."""
    L = 4.0
    p = loop_base(t, L, (0.5, 2.6, 0.2))
    breath = math.sin(TAU * t / L * 2)
    plop = beats(t, 0.9, 2.6, up=0.05, hold=0.01, down=0.25)
    tilt = window(t, 0.98, 1.2, 1.7, 2.2) - window(t, 2.68, 2.9, 3.3, 3.85)
    eb.press(p, 0.55 + 0.18 * breath)
    scl(p, "body", 1.015 - 0.015 * breath + 0.02 * plop, 0.98 + 0.03 * breath + 0.05 * plop, 1.015 - 0.015 * breath + 0.02 * plop)
    rot(p, "body", 1.5, 2 * math.sin(TAU * t / L), 2.2 * math.sin(TAU * t / L + 0.6))
    eb.brew(p, t, L, 2.5 * breath, 4 * math.sin(TAU * t / L - 0.4), 0.02 * breath + 0.05 * plop)
    rot(p, "neck", 8, 0, 0)
    rot(p, "head", 13 + 3 * breath - 6 * plop, 9 * tilt, 15 * tilt)
    for arm, s, o in (("arm_right", 1, 0), ("arm_left", -1, 1.1)):
        rot(p, arm, -16 + 5 * math.sin(TAU * t / L + o), 0, s * (4 + 4 * math.sin(TAU * t / L * 2 + o)))
    return p


def brewing(t):
    """Hard at it (6 s): the brew turns over in slow heaves, never two alike, and it works the bowl round with its pegs, first one
    arm at the rim and then the other, looking down past itself at how it goes."""
    L = 6.0
    p = loop_base(t, L, (1.7, 3.0, 0.4))
    w = TAU * t / L
    heave = 0.55 * math.sin(3 * w) + 0.3 * math.sin(5 * w + 1.1) + 0.15 * math.sin(2 * w + 2)
    lag = 0.55 * math.sin(3 * w - 0.7) + 0.3 * math.sin(5 * w + 0.2) + 0.15 * math.sin(2 * w + 1.5)
    round_x, round_z = math.sin(3 * w), math.cos(3 * w)
    left = window(t, 3.1, 3.5, 5.0, 5.6)
    right = window(t, 0.4, 0.8, 2.3, 2.8)
    eb.press(p, 0.35 - 0.3 * heave)
    rot(p, "body", 5 * round_z + 1.5 * heave, 5 * math.sin(w), 6 * round_x)
    scl(p, "body", 1 - 0.03 * heave, 1 + 0.055 * heave, 1 - 0.03 * heave)
    eb.brew(p, t, L, -7 * math.cos(3 * w - 0.7), -9 * math.sin(3 * w - 0.7), 0.05 * lag)
    rot(p, "liquid", 0, 20 * math.sin(3 * w - 1.2), 0)
    rot(p, "neck", 4 - 3 * round_z, 0, -5 * round_x)
    rot(p, "head", 10 + 7 * lag, 22 * left - 24 * right, -7 * math.sin(3 * w - 1.0) + 9 * (left - right))
    c = TAU * t / 0.75
    rot(p, "arm_right", -14 - 34 * right + 15 * right * math.sin(c), 0, 14 + 10 * right * math.cos(c) + 7 * lag)
    rot(p, "arm_left", -14 - 34 * left + 15 * left * math.sin(c + 1), 0, -14 - 10 * left * math.cos(c + 1) - 7 * lag)
    return p


def brew_boil(t):
    """A rolling boil (3 s): the bowl knocks about on its pegs, the bulb rides up on the steam and is dropped again, and the arms
    are out to keep it all upright."""
    L = 3.0
    p = loop_base(t, L, (3.6, 3.4, 0.6))
    w = TAU * t / L
    knock = 0.5 * math.sin(7 * w) + 0.3 * math.sin(11 * w + 1) + 0.2 * math.sin(16 * w + 2)
    side = 0.6 * math.sin(3 * w + 0.4) + 0.4 * math.sin(5 * w)
    puff = beats(t, 0.25, 0.85, 1.2, 1.9, 2.45, up=0.09, hold=0.02, down=0.2)
    eb.press(p, 0.25 - 0.35 * knock)
    for i, n in enumerate(eb.LEGS):  # the pegs chatter, one and then another
        step(p, n, 0.7 * max(0.0, math.sin(6 * w + i * TAU / 3)) ** 2)
    rot(p, "body", 2.5 * knock, 5 * math.sin(2 * w), 5.5 * side + 1.5 * knock)
    scl(p, "body", 1 + 0.03 * puff, 1.03 + 0.05 * puff, 1 + 0.03 * puff)
    eb.brew(p, t, L, 8 * math.sin(4 * w), -10 * math.sin(3 * w - 0.4), 0.07 + 0.05 * puff)
    pos(p, "neck", 0, 1.1 * puff, 0)
    rot(p, "neck", -3, 0, -4 * side)
    rot(p, "head", -7 - 12 * puff + 5 * math.sin(4 * w - 1), 9 * math.sin(2 * w - 0.6), 8 * math.sin(3 * w - 1.1))
    rot(p, "arm_right", -18 + 12 * math.sin(4 * w), 0, 34 + 15 * math.sin(3 * w) + 16 * puff)
    rot(p, "arm_left", -18 + 12 * math.sin(4 * w + 1.4), 0, -34 + 15 * math.sin(3 * w - 0.4) - 16 * puff)
    return p


def brew_near(t):
    """Nearly (4 s): it draws together. The brew hardly stirs, the bowl hangs heavy between the pegs, a tremor goes through it now
    and again, and it holds its breath over it."""
    L = 4.0
    p = loop_base(t, L, (0.75, 1.6, 0.15))
    w = TAU * t / L
    tr = (window(t, 0.6, 0.7, 1.0, 1.2) + window(t, 2.3, 2.4, 2.9, 3.1)) * math.sin(TAU * t / 0.1)
    hush = math.sin(w)
    eb.press(p, 1.15 + 0.15 * hush, 0.5)
    scl(p, "body", 1.05, 0.93 + 0.02 * hush, 1.05)
    rot(p, "body", 5 + 1.0 * hush, 0, 1.3 * tr + 1.5 * math.sin(w + 1))
    eb.brew(p, t, L, 1.5 * math.sin(2 * w), 2.0 * tr, 0.0)
    pos(p, "neck", 0, -0.5, 0)
    rot(p, "neck", 9, 0, 0)
    rot(p, "head", 16 + 2 * math.sin(2 * w), 4 * math.sin(w), 6 * math.sin(w + 0.5) + 1.5 * tr)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -48 + 3 * math.sin(2 * w + s), 0, s * (-6 + 2 * tr))
    return p


def brew_tend(p, t):
    """It sees to it: an arm over the rim and down, three slow turns the brew comes round after, it takes the arm out, looks at
    what hangs from it, licks it off against its bulb. More. One more turn."""
    e = sst(0.1, 0.45, t) * (1 - sst(1.75, 1.95, t))
    again = window(t, 2.75, 2.9, 3.25, 3.45)
    c = TAU * (t - 0.4) / 0.62 * (1 - 0.12 * ss(0.4, 1.8, t))
    taste = arrive(t, 1.92, 2.14, 0.1, 2.4, 7.0) * (1 - sst(2.55, 2.75, t))
    k = e + again
    lick = beats(t, 2.18, 2.38, up=0.05, hold=0.02, down=0.1)
    eb.press(p, 0.9 * k + 0.3 * taste)
    rot(p, "body", 5 * k + 3 * k * math.cos(c), 0, -9 * k + 3 * k * math.sin(c) + 5 * taste)
    rot(p, "liquid", 6 * k * math.cos(c - 0.7), 34 * k * math.sin(c - 0.6), 6 * k * math.sin(c - 0.7))
    rot(p, "arm_right", -46 * k + 17 * k * math.sin(c) - 104 * taste, 0, -50 * k + 15 * k * math.cos(c) + 46 * taste)
    rot(p, "arm_left", -30 * k, 0, -10 * k - 12 * taste)
    rot(p, "neck", 11 * k + 6 * taste, 0, 8 * taste)
    rot(p, "head", 20 * k + 4 * taste + 16 * lick, 18 * k * math.sin(c - 1.0) * 0.4 - 32 * taste, 10 * k + 14 * taste)
    eb.eyes(p, 0.55 * lick + 0.8 * window(t, 2.42, 2.5, 2.62, 2.74))


def brew_check(p, t):
    """How is it coming: it lifts its bulb off the collar a crack, the steam comes out in its face, it blinks, holds the bulb
    back and looks down its own neck, long, from one side and from the other, and drops it shut."""
    crack = window(t, 0.12, 0.34, 0.5, 0.62)
    puff = window(t, 0.44, 0.5, 0.56, 0.72)
    look = arrive(t, 0.78, 1.05, 0.1, 2.0, 6.0) * (1 - ss(2.2, 2.3, t))
    side = sst(1.1, 1.35, t) - 2 * sst(1.6, 1.88, t) + sst(2.12, 2.28, t)
    clap = settle(t, 2.3, 1.0, 3.2, 5.5) * fade(t, 3.0)
    eb.press(p, -0.9 * look + 1.0 * max(0.0, clap) + 0.4 * puff)
    rot(p, "body", -5 * puff + 12 * look + 3 * clap, 0, 6 * side)
    rot(p, "liquid", -9 * look + 8 * clap, 0, -7 * side)
    crane(p, 0.9 * crack + 2.6 * look)
    pos(p, "neck", 0, -0.7 * max(0.0, clap), 0)
    rot(p, "neck", 6 * crack + 12 * look, 0, 0)
    pos(p, "head", 0, 0.9 * crack + 1.2 * look, -1.4 * look)
    rot(p, "head", -20 * crack - 14 * puff + 50 * look + 9 * clap, 18 * side, 16 * side)
    eb.arms(p, -30 * look, 30 * crack + 38 * look + 16 * clap, -30 * look, 24 * crack + 38 * look + 20 * clap)
    eb.eyes(p, 0.95 * window(t, 0.46, 0.5, 0.6, 0.72), 1.1 * look)


def brew_hiccup(p, t):
    """The brew catches in it: it stops; it swells; up it comes, and the pegs leave the ground; it stands and waits for the next.
    There is none. It has just let go when there is."""
    one = window(t, 0.12, 0.3, 0.34, 0.4)
    hold = window(t, 0.62, 0.74, 1.35, 1.5)

    def hic(a, k):
        u = clamp((t - a) / 0.2)
        h = 4 * u * (1 - u) * k
        l = settle(t, a + 0.2, k, 3.4, 6.5)
        eb.press(p, 1.2 * max(0.0, l))
        pos(p, "root", 0, 2.6 * h, 0)
        swell(p, 0.12 * h - 0.10 * max(0.0, l))
        rot(p, "body", -5 * h, 0, 3 * l)
        rot(p, "liquid", 11 * l, 0, 8 * l)
        pos(p, "neck", 0, 2.4 * h, 0)
        rot(p, "head", -14 * h + 9 * l, 0, 10 * l)
        eb.arms(p, 0, 52 * h + 10 * l, 0, 58 * h + 8 * l)
        for n, (x, z) in eb.LEGS.items():
            rot(p, n, 6 * z * h, 0, -5 * x * h)
    hic(0.36, 1.0)
    hic(1.72, 0.6)
    eb.press(p, 0.5 * one)
    swell(p, 0.10 * one + 0.05 * hold)
    pos(p, "neck", 0, 0.6 * one + 0.5 * hold, 0)
    rot(p, "head", 0, 26 * window(t, 0.86, 0.96, 1.06, 1.16) - 26 * window(t, 1.12, 1.22, 1.3, 1.44), 0)
    eb.arms(p, -40 * hold, -8 * hold)
    eb.eyes(p, 0.9 * beats(t, 0.4, 1.76, up=0.04, hold=0.04, down=0.1) + 0.9 * window(t, 2.05, 2.12, 2.22, 2.32), 0.9 * one + 0.9 * hold)


def brew_hold(p, t):
    """It is boiling over: the bulb is lifted clean off its collar, it slaps it down with both arms, it comes up again, it leans
    on it with all it has, shaking, till it has gone off the boil."""
    pop = window(t, 0.06, 0.16, 0.34, 0.4) + 0.75 * window(t, 0.62, 0.74, 0.84, 0.9)
    slap = settle(t, 0.4, 1.0, 3.6, 8.0) * (1 - sst(0.62, 0.7, t)) + settle(t, 0.9, 1.0, 3.6, 8.0) * (1 - sst(1.2, 1.35, t))
    lean = sst(0.98, 1.2, t) * (1 - sst(1.95, 2.25, t))
    tr = lean * math.sin(TAU * t / 0.085) * (1 - 0.8 * ss(1.4, 1.95, t))
    ease = window(t, 2.0, 2.2, 2.35, 2.7)
    reach = window(t, 0.18, 0.32, 0.9, 1.0)
    eb.press(p, -0.5 * pop + 1.2 * max(0.0, slap) + 1.6 * lean, 0.6 * lean)
    swell(p, 0.09 * pop - 0.07 * lean - 0.08 * max(0.0, slap))
    rot(p, "body", 4 * slap, 1.5 * tr, 1.8 * tr)
    rot(p, "liquid", 9 * slap, 0, 4 * tr)
    pos(p, "head", 0, 1.3 * pop - 0.5 * max(0.0, slap), 0)
    pos(p, "neck", 0, 0.5 * pop - 1.2 * lean, 0)
    rot(p, "head", -17 * pop + 8 * slap + 7 * lean - 12 * ease, 2 * tr, 13 * pop + 11 * ease)
    eb.arms(p, -30 * reach - 30 * lean, 88 * reach + 78 * lean + 4 * tr, -30 * reach - 30 * lean, 82 * reach + 74 * lean - 4 * tr)
    eb.eyes(p, 0.9 * beats(t, 0.4, 0.9, up=0.03, hold=0.05, down=0.1) + 0.9 * lean, 1.0 * pop)


def brew_listen(p, t):
    """It listens for it: it stops where it stands, puts its bulb down against its own bowl, one arm up for quiet, and stays so;
    a knock from inside; the bulb comes up."""
    down = sst(0.15, 0.55, t) * (1 - ss(1.72, 1.86, t))
    knock = settle(t, 1.6, 1.0, 5.0, 8.0) * (1 - sst(1.9, 2.1, t))
    up = window(t, 1.74, 1.88, 2.15, 2.5)
    eb.press(p, 1.0 * down - 0.6 * up)
    rot(p, "body", 4 * down, 0, -7 * down + 4 * knock)
    rot(p, "liquid", 0, 0, 5 * down - 9 * knock)
    pos(p, "neck", 0.9 * down, -1.0 * down + 0.8 * up, -0.5 * down)
    rot(p, "neck", 14 * down, 0, -16 * down)
    rot(p, "head", 18 * down - 10 * up, 34 * down, -24 * down + 3 * knock)
    eb.arms(p, -20 * down, 74 * down + 26 * up, -44 * down, 4 * down + 26 * up)
    eb.eyes(p, 0.62 * down * (1 - ss(1.58, 1.64, t)), 1.1 * up)


BIRTHS = (0.74, 1.12, 1.62)  # EndBrewer.BIRTHS (ticks): when each clump comes through


def brew_done(p, t):
    """Done: it goes down on its pegs with its eyes shut and bears down, and the clumps come through under it, one, and one, and,
    with an effort that turns it half round, the last; all the air goes out of it; it looks under itself, and gets up tall."""
    crouch = sst(0.05, 0.4, t) * (1 - sst(1.75, 1.95, t))
    push = [window(t, b - 0.24, b - 0.04, b - 0.01, b + 0.09) for b in BIRTHS]
    out = sum(settle(t, b, k, 4.0, 8.0) for b, k in zip(BIRTHS, (0.6, 0.7, 1.0)))
    out *= 1 - sst(2.1, 2.3, t)
    hard = push[0] * 0.7 + push[1] * 0.8 + push[2] * 1.2
    tr = hard * math.sin(TAU * t / 0.08)
    sag = window(t, 1.76, 1.9, 1.98, 2.15)
    look = arrive(t, 2.02, 2.26, 0.12, 2.0, 6.0) * (1 - sst(2.72, 2.92, t))
    tall = arrive(t, 2.8, 3.02, 0.14, 2.2, 6.0) * (1 - sst(3.25, 3.6, t))
    eb.press(p, 0.2 * crouch - 1.3 * out - 1.4 * look - 1.6 * tall + 0.8 * sag, 0.9 * crouch)
    swell(p, -0.11 * hard + 0.10 * out - 0.06 * sag + 0.06 * tall)
    rot(p, "body", 4 * crouch - 12 * look - 5 * tall + 1.4 * tr, -12 * push[2] + 6 * tr, 5 * push[0] - 5 * push[1] + 1.4 * tr)
    rot(p, "liquid", 12 * out + 9 * look, 0, 10 * out - 4 * tr)
    pos(p, "neck", 0, -1.3 * hard + 0.8 * out - 0.6 * sag, -0.6 * look)
    crane(p, 0.8 * look + 1.0 * tall)
    rot(p, "neck", 34 * look, 0, 0)
    rot(p, "head", 14 * hard + 30 * look - 13 * tall - 8 * out, 0, 4 * tr + 14 * window(t, 2.36, 2.46, 2.6, 2.72))
    eb.arms(p, -30 * hard - 16 * look, 12 * crouch + 26 * out + 30 * look + 36 * tall, -30 * hard - 16 * look, 12 * crouch + 22 * out + 30 * look + 36 * tall)
    eb.eyes(p, 0.95 * clamp(crouch * (1 - out)) * (1 - ss(1.7, 1.8, t)) + 0.8 * window(t, 2.95, 3.05, 3.2, 3.35), 0.8 * look)


# ================================================================ giving it up
def give_clump(p, t):
    """One is picked from under it: it goes up on its pegs away from the hand, winces, shakes the place it came from, and the bulb
    goes after the clump, up to whoever has it, and stays there."""
    jump = window(t, 0.0, 0.07, 0.16, 0.34)
    pull = settle(t, 0.1, 1.0, 3.0, 5.0) * (1 - sst(0.7, 0.9, t))
    tw = lambda d: shake(t, 0.42, 0.95, 0.14, d)
    see = arrive(t, 0.5, 0.78, 0.12, 2.0, 6.0) * (1 - sst(1.85, 2.3, t))
    nod = beats(t, 1.45, up=0.12, hold=0.05, down=0.2)
    eb.press(p, -1.8 * jump + 0.9 * max(0.0, -pull) - 0.7 * see)
    rot(p, "body", -8 * jump - 6 * see, 8 * tw(0.0), 7 * pull)
    rot(p, "liquid", 8 * pull, 0, -9 * pull)
    crane(p, 0.8 * jump + 1.7 * see)
    rot(p, "neck", 0, 4 * tw(0.05), 0)
    rot(p, "head", 16 * jump - 20 * see + 22 * nod, 10 * tw(0.09), 12 * see)
    eb.arms(p, -20 * jump, 40 * jump + 14 * see + 9 * tw(0.06), -20 * jump, 44 * jump + 14 * see - 9 * tw(0.06))
    eb.eyes(p, 0.95 * window(t, 0.03, 0.08, 0.3, 0.42) + 0.9 * window(t, 1.5, 1.56, 1.64, 1.74), 0.8 * see)


def give_last(p, t):
    """The last of it: the same start; then it lifts itself to look underneath; nothing there; round to the other side; none there
    either; it gives the bowl a shake to be sure, and settles, lighter, with a sigh that empties it."""
    jump = window(t, 0.0, 0.07, 0.16, 0.34)
    look = arrive(t, 0.42, 0.68, 0.12, 2.0, 6.0) * (1 - sst(1.7, 1.86, t))
    side = window(t, 0.5, 0.7, 1.0, 1.2) - window(t, 1.08, 1.3, 1.6, 1.8)
    tw = lambda d: shake(t, 1.86, 2.36, 0.16, d)
    sigh = sst(2.42, 2.75, t) * (1 - sst(3.0, 3.5, t))
    eb.press(p, -1.8 * jump - 1.3 * look + 1.2 * sigh)
    for n, k in (("leg_front_right", max(0.0, side)), ("leg_front_left", max(0.0, -side))):
        step(p, n, 1.6 * k)
    swell(p, 0.05 * window(t, 2.3, 2.44, 2.48, 2.6) - 0.09 * sigh)
    rot(p, "body", -8 * jump - 9 * look, 11 * tw(0.0), 15 * side)
    rot(p, "liquid", 8 * look, -9 * tw(0.06), -13 * side)
    pos(p, "neck", -1.0 * side, -0.7 * sigh, -0.5 * look)
    rot(p, "neck", 30 * look + 7 * sigh, 0, 14 * side)
    rot(p, "head", 16 * jump + 30 * look + 12 * sigh, 12 * tw(0.1), 26 * side)
    eb.arms(p, 6 * look, 34 * jump + 26 * look + 20 * side + 10 * tw(0.06) - 4 * sigh, 6 * look, 34 * jump + 26 * look - 20 * side - 10 * tw(0.06) - 4 * sigh)
    eb.eyes(p, 0.95 * window(t, 0.03, 0.08, 0.3, 0.4) + 0.75 * sigh, 0.9 * look)


READY0 = eb.ready(0.0)


def over_ready(L, fn, fps=30):
    """A variation of the pose it holds its clumps in: the loop itself, with something done in the middle of it."""
    def f(t):
        p = eb.ready(t)
        fn(p, t)
        return p
    return clip(L, f, loop=True, fps=fps)


def ready_look(p, t):
    """It bends right over its own rim to see that they are still there, counts them with its bulb, and once more, for the pleasure."""
    d = arrive(t, 0.7, 1.15, 0.1, 1.8, 5.0) * (1 - sst(3.6, 4.1, t))
    n = sst(1.3, 1.5, t) + sst(1.85, 2.05, t) - 2 * sst(2.5, 2.8, t) + sst(3.0, 3.2, t)
    k = beats(t, 1.45, 2.0, 2.75, 3.15, up=0.08, hold=0.03, down=0.14) * d
    tall = window(t, 4.0, 4.4, 5.2, 5.9)
    rot(p, "body", -13 * d - 4 * tall, 0, 0)
    pos(p, "body", 0, 0.5 * d + 0.5 * tall, 0.5 * d)
    pos(p, "neck", 0, 0, -0.8 * d)
    crane(p, 1.2 * d)
    rot(p, "neck", 36 * d, 0, 0)
    rot(p, "head", 34 * d + 13 * k - 6 * tall, 0, d * 20 * (1 - n))
    rot(p, "liquid", 9 * d, 0, 0)
    eb.arms(p, 10 * d, 20 * d + 12 * tall)


def ready_jog(p, t):
    """They get heavy: it shifts its pegs under them, one, the other, hitches the bowl up, and they swing."""
    a, b = window(t, 1.0, 1.2, 1.4, 1.62), window(t, 1.7, 1.9, 2.1, 2.32)
    hitch = window(t, 2.6, 2.86, 2.9, 3.02)
    up = window(t, 2.92, 3.04, 3.12, 3.4)
    swing = settle(t, 3.06, 1.0, 1.3, 1.3) * (1 - sst(4.9, 5.8, t))
    for n, k in (("leg_front_right", a), ("leg_front_left", b)):
        step(p, n, 1.7 * math.sin(math.pi * clamp(k)))
    pos(p, "body", 0, -1.0 * hitch + 1.4 * up, 0)
    rot(p, "body", 0, 0, 11 * a - 11 * b + 3 * swing)
    rot(p, "liquid", 5 * swing, 0, -9 * a + 9 * b)
    rot(p, "head", 8 * hitch - 8 * up, 0, -13 * a + 13 * b)
    eb.arms(p, -30 * hitch, 16 * b - 10 * hitch + 24 * up, -30 * hitch, 16 * a - 10 * hitch + 24 * up)
    for i, c in enumerate(eb.CLUMPS):
        rot(p, c, 34 * settle(t, 3.08 + 0.05 * i, 1.0, 1.3, 1.1) * (1 - sst(4.9, 5.8, t)), 0, 18 * (a - b) + 14 * swing)
    eb.eyes(p, 0.7 * hitch)


def ready_sulk(p, t):
    """Nobody comes for them: it looks to one side for somebody, to the other, lets itself down over what it made, and sits there."""
    see = sst(0.5, 0.9, t) - 2 * sst(1.6, 2.1, t) + sst(2.9, 3.3, t)
    h = 1.5 * arrive(t, 3.0, 3.6, 0.1, 1.6, 4.0) * (1 - sst(6.6, 7.4, t))
    d = h / 1.5
    puff = window(t, 4.4, 4.8, 4.9, 5.4)
    for n, (x, z) in eb.LEGS.items():
        p.pop(n, None)
        eb.splay(p, n, 0.42 * d)
    pos(p, "body", 0, -h, 0)
    crane(p, 1.1 * window(t, 0.5, 0.8, 2.7, 3.1))
    rot(p, "body", 5 * d, 0.2 * 44 * see, 0)
    rot(p, "head", 17 * d - 9 * puff, 44 * see, 7 * d)
    pos(p, "neck", 0, -0.9 * d + 0.4 * puff, 0)
    swell(p, 0.05 * puff - 0.03 * d)
    eb.arms(p, -34 * d, -24 * d)
    eb.eyes(p, 0.55 * d)


# ================================================================ what somebody has in their hand
def want_reach(p, t):
    """It wants it. Up on the tips of its pegs, both arms up, and one more stretch; it gets that far over that it has to catch
    itself on a front peg; and up at it again."""
    def go(a, b, c, d, k):
        return arrive(t, a, b, 0.1, 2.4, 6.0) * (1 - ss(c, d, t)) * k
    one = go(0.12, 0.42, 1.0, 1.1, 1.0)
    more = window(t, 0.62, 0.8, 0.94, 1.06)
    trip = settle(t, 1.08, 1.0, 2.6, 5.5) * (1 - sst(1.55, 1.7, t))
    two = go(1.6, 1.84, 2.45, 2.8, 0.9)
    k = one + two
    grab = k * math.sin(TAU * t / 0.3)
    eb.press(p, 1.0 * window(t, 0.0, 0.1, 0.12, 0.24) - 1.7 * k - 0.5 * more + 1.6 * max(0.0, trip))
    rot(p, "leg_front_right", -26 * max(0.0, trip), 0, 0)
    rot(p, "root", 5 * more, 0, 0)
    rot(p, "body", 13 * k + 7 * more + 9 * trip, 4 * grab, 0)
    rot(p, "liquid", -10 * k - 6 * more + 12 * trip, 0, 6 * trip)
    crane(p, 2.2 * k + 0.9 * more)
    rot(p, "neck", 4 * k, 0, 0)
    rot(p, "head", -20 * k + 18 * trip, 0, 9 * grab * 0.4)
    eb.arms(p, -74 * k - 20 * trip, 34 * k + 17 * grab + 40 * trip, -74 * k - 20 * trip, 34 * k - 17 * grab + 46 * trip)
    eb.eyes(p, 0.9 * window(t, 1.08, 1.12, 1.2, 1.3), 1.1 * k)


def want_no_more(p, t):
    """It is not going to get it: the arms come down, first one; a last look; it lets out what it was holding, turns its bulb aside
    and finds something to wipe off its own rim."""
    drop = sst(0.1, 0.6, t) * (1 - sst(2.6, 3.0, t))
    look = window(t, 0.55, 0.75, 0.95, 1.15)
    turn = sst(1.05, 1.45, t) * (1 - sst(2.5, 2.95, t))
    wipe = window(t, 1.4, 1.55, 2.3, 2.5)
    c = math.sin(TAU * (t - 1.4) / 0.42)
    eb.press(p, 1.1 * drop)
    swell(p, -0.07 * window(t, 0.95, 1.2, 1.4, 1.9))
    rot(p, "body", -3 * drop, 0, 5 * turn)
    rot(p, "neck", 10 * drop, 0, 0)
    pos(p, "neck", 0, -0.7 * drop, 0)
    rot(p, "head", 17 * drop - 24 * look + 4 * wipe * c, -48 * turn, 9 * turn)
    rot(p, "arm_right", -20 * drop - 26 * wipe + 24 * wipe * c, 0, -8 * drop + 10 * wipe)
    rot(p, "arm_left", 8 * drop, 0, 8 * drop)
    eb.eyes(p, 0.45 * drop - 0.4 * look)


def peer_bottle(p, t):
    """An empty bottle: it puts its bulb right up to it, one eye shut, and looks in at the bottom of it; nothing; it looks down at
    what is in its own bowl; at the bottle; and folds both arms over the bowl."""
    out = arrive(t, 0.1, 0.4, 0.1, 2.0, 6.0) * (1 - sst(1.15, 1.35, t))
    down = window(t, 1.3, 1.5, 1.72, 1.88)
    back = window(t, 1.8, 1.98, 2.15, 2.3)
    hug = arrive(t, 2.1, 2.34, 0.12, 2.6, 7.0) * (1 - sst(2.95, 3.3, t))
    eb.press(p, 0.4 * out + 1.0 * hug)
    rot(p, "body", 19 * out - 13 * hug, 0, 6 * out * math.sin(TAU * t / 1.3) + 8 * hug)
    rot(p, "liquid", -13 * out + 9 * hug, 0, -6 * hug)
    crane(p, 1.8 * out)
    pos(p, "neck", 0, -0.9 * hug, 0)
    rot(p, "neck", 24 * out + 10 * down, 0, 0)
    rot(p, "head", -20 * out + 34 * down - 12 * back + 5 * hug, 9 * out, 24 * window(t, 0.4, 0.55, 0.75, 0.9) - 24 * window(t, 0.8, 0.95, 1.1, 1.3))
    eb.arms(p, 20 * out - 84 * hug, 16 * out - 18 * hug, 20 * out - 84 * hug, 16 * out - 18 * hug)
    eb.one_eye(p, "eye_right", 0.95 * window(t, 0.36, 0.46, 1.1, 1.2), 0.6 * back)
    eb.one_eye(p, "eye_left", 0.7 * hug, 1.0 * out + 0.6 * back)


def sniff_off(p, t):
    """Nothing it can do anything with: a long look, a sniff, another to be fair to it; it comes back upright and has gone back to
    its own affairs before it has quite finished turning away."""
    out = arrive(t, 0.12, 0.48, 0.08, 1.8, 6.0) * (1 - sst(1.3, 1.65, t))
    nose = beats(t, 0.6, 0.98)
    tilt = window(t, 0.7, 0.86, 1.1, 1.3)
    off = sst(1.45, 1.8, t) * (1 - sst(2.15, 2.6, t))
    eb.press(p, 0.5 * out)
    rot(p, "body", 13 * out - 4 * off, 0, 4 * tilt)
    rot(p, "liquid", -9 * out + 5 * off, 0, 0)
    crane(p, 1.2 * out)
    rot(p, "neck", 18 * out, 0, 0)
    rot(p, "head", -10 * out + 20 * nose, 38 * off, -18 * tilt)
    eb.arms(p, 10 * out, 8 * out + 6 * off)
    eb.eyes(p, 0.6 * nose + 0.35 * off)


def shrink_blade(p, t):
    """A blade: it is down behind its own rim before it has thought, arms over the bulb, and backs off a peg at a time without
    getting up; one eye comes over the edge."""
    down = ss(0.02, 0.14, t) * (1 - sst(2.0, 2.45, t))
    bump = settle(t, 0.14, 1.0, 4.0, 7.0) * (1 - sst(0.6, 0.7, t))
    tr = down * math.sin(TAU * t / 0.11) * (1 - 0.6 * ss(0.9, 1.7, t))
    peep = arrive(t, 1.25, 1.42, 0.1, 2.0, 6.0) * (1 - ss(1.86, 1.96, t))
    eb.press(p, 2.2 * down + 0.4 * bump, 1.0 * down)
    for i, n in enumerate(("leg_back", "leg_front_right", "leg_front_left")):
        a = 0.42 + 0.17 * i
        step(p, n, 1.3 * math.sin(math.pi * clamp((t - a) / 0.15)))
    swell(p, -0.10 * down)
    rot(p, "body", -13 * down + 0.8 * tr, 0, 1.6 * tr)
    pos(p, "body", 0, 0, 1.4 * down)
    rot(p, "liquid", 11 * down + 6 * bump, 0, 5 * tr)
    pos(p, "neck", 0, -2.0 * down + 1.3 * peep, 0)
    rot(p, "head", 13 * down - 16 * peep, 0, 2.5 * tr + 12 * peep)
    eb.arms(p, -50 * down, 66 * down - 26 * peep, -50 * down, 66 * down)
    eb.one_eye(p, "eye_right", 0.95 * down)
    eb.one_eye(p, "eye_left", 0.95 * down * (1 - peep), 0.8 * peep)


def cage_doubt(p, t):
    """A cage: it leans well away from it with one peg already off the ground, looks it over from there; then a step up to it after
    all, and its bulb nearly in between the bars; it is out again quicker."""
    away = arrive(t, 0.04, 0.28, 0.12, 2.4, 6.0) * (1 - sst(1.1, 1.4, t))
    close = arrive(t, 1.3, 1.62, 0.08, 2.0, 6.0) * (1 - ss(2.26, 2.36, t))
    out = window(t, 2.26, 2.38, 2.6, 3.0)
    look = away * math.sin(TAU * (t - 0.3) / 0.8)
    eb.press(p, 0.6 * away + 0.5 * close + 0.9 * out)
    step(p, "leg_front_left", 1.7 * window(t, 0.2, 0.34, 1.0, 1.24))
    step(p, "leg_front_right", 1.4 * math.sin(math.pi * clamp((t - 1.32) / 0.22)))
    rot(p, "body", -15 * away + 17 * close - 11 * out, 0, -9 * away)
    rot(p, "liquid", 11 * away - 12 * close + 12 * out, 0, 7 * away)
    pos(p, "body", 0, 0, 1.0 * away - 1.0 * close + 1.0 * out)
    crane(p, 1.9 * close)
    pos(p, "neck", 0, -0.9 * away - 1.2 * out, 0)
    rot(p, "neck", 20 * close, 0, 0)
    rot(p, "head", 6 * away - 14 * close + 7 * out, 14 * look + 20 * close * math.sin(TAU * (t - 1.5) / 0.9), 11 * away)
    eb.arms(p, 24 * away - 20 * out, 30 * away + 52 * out, 24 * away - 30 * close - 20 * out, 14 * away + 52 * out)
    eb.eyes(p, 0.0, 0.5 * away + 1.0 * close)


def clump_proud(p, t):
    """One of its own, in somebody's hand: it knows it at once; looks from it to under its own bowl, where they come from, and to
    it again; and draws itself up."""
    see = arrive(t, 0.06, 0.26, 0.14, 2.4, 7.0) * (1 - sst(0.75, 0.9, t))
    under = window(t, 0.82, 1.02, 1.24, 1.4)
    again = window(t, 1.32, 1.5, 1.66, 1.8)
    tall = arrive(t, 1.7, 2.0, 0.12, 2.0, 5.0) * (1 - sst(2.6, 3.0, t))
    eb.press(p, 0.3 * see - 1.1 * under - 1.9 * tall)
    rot(p, "body", 11 * see - 10 * under + 6 * again - 8 * tall, 12 * tall * math.sin(TAU * (t - 1.8) / 1.0), 0)
    rot(p, "liquid", -8 * see + 9 * under + 6 * tall, 0, -6 * tall * math.sin(TAU * (t - 1.95) / 1.0))
    crane(p, 1.6 * see + 0.9 * under + 1.2 * again + 1.5 * tall)
    rot(p, "neck", 12 * see + 32 * under + 6 * again, 0, 0)
    rot(p, "head", -9 * see + 34 * under - 10 * again - 15 * tall, 0, 12 * see - 12 * again)
    eb.arms(p, 10 * see, 14 * see + 24 * under + 44 * tall, 10 * see, 14 * see + 24 * under + 44 * tall)
    eb.eyes(p, 0.8 * window(t, 2.1, 2.2, 2.4, 2.55), 1.0 * see + 0.7 * again)


def powder_sneeze(p, t):
    """Gunpowder: it leans in for a smell of it and wishes it had not. It comes; it does not come; it does, and drives it a peg's
    breadth back."""
    out = arrive(t, 0.08, 0.34, 0.1, 2.0, 6.0) * (1 - sst(0.62, 0.8, t))
    nose = beats(t, 0.42)
    ah = 0.6 * window(t, 0.7, 0.92, 1.0, 1.14) + sst(1.2, 1.5, t) * (1 - ss(1.54, 1.6, t))
    go = window(t, 1.54, 1.6, 1.68, 1.95)
    rec = settle(t, 1.68, 1.0, 2.6, 4.5) * fade(t, 2.6)
    eb.press(p, -0.9 * ah + 1.7 * go + 0.8 * max(0.0, rec))
    swell(p, 0.10 * ah - 0.12 * go)
    rot(p, "body", 13 * out - 11 * ah + 21 * go - 5 * rec, 0, 0)
    pos(p, "body", 0, 0, 0.7 * ah + 0.8 * go)
    rot(p, "liquid", -9 * out + 10 * ah - 16 * go + 11 * rec, 0, 6 * rec)
    crane(p, 1.0 * out + 1.0 * ah)
    rot(p, "neck", 18 * out - 8 * ah + 16 * go, 0, 0)
    rot(p, "head", -8 * out + 20 * nose - 26 * ah + 40 * go + 8 * rec, 0, 7 * ah + 20 * shake(t, 1.95, 2.45, 0.14))
    eb.arms(p, 30 * go, 30 * ah + 60 * go + 10 * rec)
    eb.eyes(p, 0.8 * ah + 0.95 * go + 0.8 * window(t, 1.9, 1.95, 2.3, 2.45))


def work_glance(p, t):
    """Somebody comes up while it is at it: a look over the rim at them, both arms round the bowl: hot, or mine; and back to it."""
    up = arrive(t, 0.02, 0.2, 0.14, 2.4, 7.0) * (1 - sst(1.25, 1.6, t))
    hug = arrive(t, 0.3, 0.52, 0.1, 2.4, 7.0) * (1 - sst(1.2, 1.5, t))
    back = window(t, 1.35, 1.6, 1.8, 2.05)
    eb.press(p, -0.6 * up + 1.0 * hug + 0.6 * back)
    rot(p, "body", -5 * up - 5 * hug, 8 * hug, 6 * hug)
    rot(p, "liquid", 6 * up, 0, -6 * hug)
    crane(p, 1.3 * up)
    rot(p, "neck", 8 * back, 0, 0)
    rot(p, "head", -6 * up + 18 * back, 0, 14 * window(t, 0.6, 0.76, 1.1, 1.3))
    eb.arms(p, -72 * hug - 20 * back, 22 * up - 14 * hug, -72 * hug - 20 * back, 22 * up - 14 * hug)
    eb.eyes(p, 0.35 * hug, 0.9 * up)


def peer_up(p, t):
    """Somebody has come right up to it with nothing in their hands: it bends back to see how far up they go, bends round for a look
    behind them, smells the hand, and gives it a little push with its bulb."""
    up = arrive(t, 0.08, 0.42, 0.1, 1.9, 6.0) * (1 - sst(0.95, 1.2, t))
    side = window(t, 0.62, 0.8, 0.98, 1.16)
    low = arrive(t, 1.12, 1.36, 0.1, 2.2, 6.0) * (1 - sst(2.3, 2.65, t))
    nose = beats(t, 1.46, 1.66)
    push = window(t, 1.92, 2.02, 2.08, 2.26)
    eb.press(p, -1.0 * up + 0.4 * low - 0.4 * push)
    rot(p, "body", -11 * up + 12 * low + 7 * push, 0, 11 * side)
    rot(p, "liquid", 8 * up - 9 * low, 0, -9 * side)
    crane(p, 1.6 * up + 0.8 * low + 1.2 * push)
    rot(p, "neck", -4 * up + 17 * low, 0, 9 * side)
    rot(p, "head", -20 * up + 16 * nose - 6 * low + 12 * push, 0, 16 * side)
    eb.arms(p, 12 * up - 20 * low, 20 * up + 16 * side + 8 * low, 12 * up - 20 * low, 20 * up - 8 * side + 8 * low)
    eb.eyes(p, 0.5 * nose + 0.9 * push, 0.9 * up)


# ================================================================ by itself
def edge_peer(p, t):
    """On a brink: it puts its bulb out over it, and its own bowl begins to slide after; everything runs to the front; it throws
    itself back and sits down. It thinks about that, and has the second look with its back peg well behind it, holding on to its bowl."""
    out = sst(0.15, 0.75, t) * (1 - ss(1.62, 1.76, t))
    slide = sst(0.95, 1.5, t) * (1 - ss(1.62, 1.74, t))
    flail = window(t, 1.25, 1.4, 1.62, 1.74) * math.sin(TAU * t / 0.17)
    back = ss(1.64, 1.84, t) * (1 - sst(2.7, 3.1, t))
    sat = settle(t, 1.86, 1.0, 3.0, 5.0) * (1 - sst(2.4, 2.6, t))
    again = sst(3.15, 3.75, t) * (1 - sst(4.9, 5.4, t))
    peer = again * math.sin(TAU * (t - 3.6) / 1.2)
    eb.press(p, 0.5 * out + 1.7 * back + 0.5 * max(0.0, sat) + 1.3 * again, 0.7 * back + 0.6 * again)
    rot(p, "root", 6 * slide, 0, 0)
    step(p, "leg_back", 1.8 * slide)
    rot(p, "body", 17 * out + 16 * slide - 17 * back + 4 * sat + 9 * again, 0, 5 * flail + 4 * peer)
    pos(p, "body", 0, 0, -1.2 * out - 1.2 * slide + 1.3 * back + 0.5 * again)
    rot(p, "liquid", -10 * out - 19 * slide + 15 * back + 10 * sat - 9 * again, 0, 7 * sat)
    crane(p, 1.3 * out + 2.4 * again)
    rot(p, "neck", 24 * out + 30 * again, 0, 0)
    rot(p, "head", 20 * out - 34 * slide - 10 * back + 22 * again, 12 * peer + 14 * window(t, 2.1, 2.3, 2.5, 2.7), 14 * peer)
    eb.arms(p, 30 * out - 40 * back * (1 - again) - 74 * again, 18 * out + 40 * slide + 34 * flail - 10 * again, 30 * out - 40 * back * (1 - again) - 74 * again,
            18 * out + 40 * slide - 34 * flail - 10 * again)
    eb.eyes(p, 0.9 * window(t, 1.84, 1.9, 2.0, 2.12), 1.2 * slide + 0.7 * again)


def herb_try(p, t):
    """At something that grows: it smells along it, takes the edge of it between its bulb and its rim and tries it. It thinks. It is
    not for the pot; it gets it off its bulb with one arm, and with the other; and then has another small taste."""
    low = arrive(t, 0.12, 0.5, 0.1, 1.9, 6.0) * (1 - sst(1.5, 1.72, t))
    nose = beats(t, 0.58, 0.76)
    bite = window(t, 0.98, 1.08, 1.4, 1.5)
    tug = bite * math.sin(TAU * t / 0.14)
    think = window(t, 1.7, 1.85, 2.25, 2.4)
    work = window(t, 1.7, 1.78, 2.2, 2.3) * abs(math.sin(TAU * (t - 1.7) / 0.32))
    bad = window(t, 2.3, 2.4, 3.1, 3.3)
    wr, wl = window(t, 2.42, 2.52, 2.72, 2.84), window(t, 2.8, 2.9, 3.08, 3.22)
    more = window(t, 3.4, 3.7, 4.05, 4.4)
    eb.press(p, 1.5 * low + 0.4 * work + 1.0 * more)
    rot(p, "body", 24 * low - 5 * bite - 5 * think + 13 * more, 0, 3 * tug)
    pos(p, "body", 0, 0, -0.9 * low)
    rot(p, "liquid", -15 * low + 6 * think - 8 * more, 0, 4 * tug)
    crane(p, 1.3 * low + 0.9 * more)
    rot(p, "neck", 20 * low + 13 * more, 0, 0)
    rot(p, "head", 12 * low + 18 * nose - 14 * bite - 12 * think + 9 * work + 8 * more + 12 * beats(t, 3.86), 26 * shake(t, 2.34, 3.2, 0.2) + 14 * wr - 14 * wl, 6 * tug + 14 * think)
    eb.arms(p, 20 * low - 100 * wr, 10 * low + 64 * wr, 20 * low - 100 * wl, 10 * low + 64 * wl)
    eb.eyes(p, 0.6 * nose + 0.5 * work + 0.9 * bad)


def one_peg(p, t):
    """It tries whether it can stand on two pegs: up comes the front one; it can; it cannot; down. Again, more carefully, arms out,
    and higher; it has it, it has it, it looks up to see who is looking, and falls on its own rim."""
    a = arrive(t, 0.3, 0.55, 0.1, 2.4, 6.0) * (1 - ss(0.95, 1.05, t))
    f1 = settle(t, 1.05, 1.0, 3.2, 6.0) * (1 - sst(1.6, 1.75, t))
    b = sst(1.9, 2.4, t) * (1 - ss(3.7, 3.82, t))
    bal = b * math.sin(TAU * (t - 1.9) / (0.62)) * (1 - 0.5 * ss(2.6, 3.2, t))
    proud = window(t, 3.1, 3.3, 3.55, 3.68)
    tip = window(t, 3.6, 3.82, 4.0, 4.4)
    f2 = settle(t, 3.84, 1.0, 2.6, 4.0) * fade(t, 5.0)
    k = a + b
    # it leans back and to one side so that two pegs carry it
    rot(p, "root", 0, 0, 0)
    eb.press(p, 0.6 * window(t, 0.05, 0.2, 0.24, 0.36) + 1.2 * max(0.0, f1) + 0.6 * window(t, 1.7, 1.85, 1.92, 2.1) + 1.5 * max(0.0, f2))
    step(p, "leg_front_right", 1.8 * a + 2.6 * b)
    rot(p, "leg_front_right", -30 * a - 46 * b, 0, 10 * b)
    rot(p, "body", -5 * k + 3 * f1 + 20 * tip, 0, 9 * k + 9 * bal + 6 * f1)
    pos(p, "body", 0.7 * k, 0, 0.5 * k)
    rot(p, "liquid", 5 * k + 8 * f1 - 14 * tip + 8 * f2, 0, -8 * k - 10 * b * math.sin(TAU * (t - 2.03) / 0.62) - 8 * f1)
    rot(p, "neck", 0, 0, -6 * k - 5 * bal)
    crane(p, 1.2 * proud)
    rot(p, "head", 15 * k * (1 - proud) - 16 * proud + 22 * tip + 8 * f2, 22 * proud, -7 * k - 9 * bal)
    eb.arms(p, 0, 26 * a + 56 * b + 26 * bal + 30 * tip + 14 * f1, 0, 26 * a + 56 * b - 26 * bal + 30 * tip + 14 * f1)
    eb.eyes(p, 0.9 * window(t, 3.8, 3.86, 4.0, 4.15), 0.9 * a + 0.9 * b)


def ring_rim(p, t):
    """It knocks on its own bowl and puts its bulb down to hear it; knocks lower down; that is a better one; it knocks there again
    and keeps still until it has died away."""
    hits = ((0.45, 1, 0.8), (1.35, -1, 0.9), (2.25, -1, 1.2))
    ear = window(t, 0.6, 0.78, 1.0, 1.2) - window(t, 1.5, 1.66, 1.95, 2.1)
    long = sst(2.36, 2.6, t) * (1 - sst(3.6, 4.0, t))
    eb.press(p, 0.6 * window(t, 0.0, 0.3, 3.8, 4.2) + 0.6 * long)
    for a, s, k in hits:
        up, hit = window(t, a - 0.22, a - 0.08, a - 0.05, a), settle(t, a, 1.0, 7.0, 4.5) * k * (1 - sst(a + 1.0, a + 1.3, t))
        arm = "arm_right" if s > 0 else "arm_left"
        rot(p, arm, -20 * up, 0, s * (62 * up - 20 * window(t, a - 0.03, a, a + 0.05, a + 0.25)))
        rot(p, "body", 0, 0, 2.4 * hit * s)
        rot(p, "liquid", 3 * hit, 0, 4 * hit)
        rot(p, "head", 0, 0, 1.5 * hit)
    s = ear - long
    pos(p, "neck", -0.9 * s, -1.0 * abs(s), -0.3 * abs(s))
    rot(p, "neck", 10 * abs(s), 0, 14 * s)
    rot(p, "head", 13 * abs(s), -26 * s, 24 * s)
    rot(p, "body", 2 * abs(s), 0, 5 * s)
    eb.eyes(p, 0.7 * long, 0.5 * window(t, 1.38, 1.5, 1.7, 1.9))


def wall_rub(p, t):
    """Its back to a wall and an itch where it cannot reach: it works its bowl up and down and across against it, finds the place,
    leans in with its eyes shut, and one more."""
    on = arrive(t, 0.15, 0.5, 0.06, 2.0, 6.0) * (1 - sst(4.0, 4.4, t))
    c = TAU * t / 0.5
    slow = window(t, 0.5, 0.7, 1.7, 1.9)
    hard = window(t, 1.95, 2.1, 3.1, 3.3)
    one = window(t, 3.5, 3.62, 3.7, 3.9)
    ud = slow * math.sin(c) + hard * math.sin(TAU * t / 0.24)
    eb.press(p, 0.9 * on + 0.7 * ud - 1.0 * one, 0.4 * on)
    rot(p, "body", -11 * on - 3 * hard, 9 * slow * math.sin(c * 0.5) + 6 * hard * math.sin(TAU * t / 0.24 + 1), 6 * slow * math.cos(c * 0.5))
    pos(p, "body", 0, 0, 1.1 * on)
    rot(p, "liquid", 8 * on, 0, -6 * ud)
    rot(p, "neck", -6 * on, 0, 5 * ud)
    rot(p, "head", -9 * on - 15 * hard, 14 * slow, 12 * hard + 5 * slow * math.sin(c - 0.8))
    eb.arms(p, 20 * on, 14 * on + 14 * abs(ud), 20 * on, 14 * on + 14 * abs(ud))
    eb.eyes(p, 0.45 * slow + 0.92 * hard + 0.9 * one)


def tear_dip(p, t):
    """By a pool: there is a small thing with a bulb down there; it tilts, that one tilts. It puts a peg in to find out, has it out
    again at once, and shakes it: and again, because there is still a drop on it."""
    low = arrive(t, 0.15, 0.55, 0.08, 1.9, 6.0) * (1 - sst(1.75, 2.0, t))
    tilt = window(t, 0.75, 0.9, 1.05, 1.2) - window(t, 1.2, 1.35, 1.5, 1.68)
    dip = window(t, 2.05, 2.3, 2.42, 2.5)
    shy = settle(t, 2.46, 1.0, 2.8, 5.0) * (1 - sst(2.9, 3.1, t))
    up = window(t, 2.44, 2.56, 3.85, 4.05)
    fl = (window(t, 2.7, 2.78, 3.05, 3.15) + window(t, 3.45, 3.52, 3.72, 3.8)) * math.sin(TAU * t / 0.13)
    see = window(t, 3.1, 3.2, 3.38, 3.5)
    eb.press(p, 1.3 * low + 0.6 * dip + 0.6 * max(0.0, shy))
    n = "leg_front_left"
    rot(p, n, -40 * dip - 30 * up + 16 * fl, 0, -6 * up)
    pos(p, n, 0, 1.4 * dip * (1 - dip) + 1.9 * up, -1.0 * dip)
    rot(p, "body", 20 * low + 9 * dip - 10 * up, 0, 7 * tilt - 9 * up - 2 * fl)
    pos(p, "body", -0.6 * up, 0, 0.4 * up)
    rot(p, "liquid", -13 * low + 9 * shy + 6 * up, 0, -6 * tilt + 8 * up)
    crane(p, 1.4 * low)
    rot(p, "neck", 20 * low + 9 * dip + 14 * see, 0, 0)
    rot(p, "head", 14 * low + 8 * dip - 16 * max(0.0, shy) + 20 * see, 0, 24 * tilt + 6 * up)
    eb.arms(p, 14 * low, 10 * low + 40 * up + 14 * max(0.0, shy), 14 * low, 10 * low + 24 * up + 14 * max(0.0, shy))
    eb.eyes(p, 0.8 * abs(fl), 0.8 * low + 1.1 * max(0.0, shy))


def bowl_show(p, t):
    """Two of them: this one tips its bowl to let the other look in."""
    tip = arrive(t, 0.3, 0.62, 0.12, 1.8, 5.0) * (1 - sst(1.9, 2.15, t))
    nudge = beats(t, 1.05, 1.45, up=0.08, hold=0.04, down=0.14)
    tall = window(t, 2.2, 2.45, 2.8, 3.1)
    eb.press(p, 0.8 * window(t, 0.0, 0.16, 0.22, 0.36) - 0.8 * tip - 1.2 * tall)
    rot(p, "body", 24 * tip + 5 * nudge - 5 * tall, 0, 9 * tip)
    rot(p, "liquid", -19 * tip, 0, -7 * tip + 7 * nudge)
    rot(p, "neck", -14 * tip, 0, 6 * tip)
    rot(p, "head", -17 * tip + 8 * nudge - 9 * tall, 0, 16 * tip)
    eb.arms(p, -24 * tip, 40 * tip + 30 * tall, -24 * tip, 20 * tip + 30 * tall)
    eb.eyes(p, 0.8 * window(t, 2.5, 2.58, 2.75, 2.88), 0.4 * tip)


def bowl_look(p, t):
    """And this one looks: right in, over the rim, smells it, comes up, thinks about it, and gives it a small nod, no more."""
    out = arrive(t, 0.45, 0.8, 0.08, 1.9, 6.0) * (1 - sst(1.75, 2.0, t))
    nose = beats(t, 1.0, 1.24)
    think = window(t, 1.95, 2.15, 2.45, 2.6)
    nod = window(t, 2.5, 2.64, 2.7, 2.95)
    eb.press(p, -1.4 * out + 0.4 * nod)
    rot(p, "body", 17 * out - 4 * think + 5 * nod, 0, 0)
    rot(p, "liquid", -11 * out + 5 * think, 0, 0)
    crane(p, 2.6 * out)
    rot(p, "neck", 26 * out, 0, 0)
    rot(p, "head", 20 * out + 14 * nose - 10 * think + 22 * nod, 0, 16 * think)
    eb.arms(p, 22 * out, 18 * out, 22 * out - 60 * think, 18 * out + 10 * think)
    eb.eyes(p, 0.6 * nose + 0.4 * think, 0.8 * out)


def big_stare(p, t):
    """Beside an Ingestor: it looks up it, and up; stands on its toes, puffs up its bowl to be as round as that; holds it; cannot,
    and goes flat."""
    up = arrive(t, 0.1, 0.6, 0.06, 1.8, 6.0) * (1 - sst(1.2, 1.45, t))
    big = arrive(t, 1.4, 1.9, 0.05, 2.6, 4.0) * (1 - ss(2.75, 2.85, t))
    tr = big * ss(2.1, 2.7, t) * math.sin(TAU * t / 0.09)
    flat = settle(t, 2.85, 1.0, 2.4, 3.6) * fade(t, 4.0)
    eb.press(p, -1.0 * up - 1.5 * big + 1.5 * max(0.0, flat))
    swell(p, 0.03 * up + 0.17 * big - 0.17 * max(0.0, flat))
    scl(p, "body", 1 + 0.07 * big, 1, 1 + 0.07 * big)
    rot(p, "body", -11 * up - 4 * big + 1.4 * tr, 0, 1.6 * tr + 3 * flat)
    rot(p, "liquid", 8 * up, 0, 7 * flat)
    crane(p, 2.3 * up + 0.8 * big)
    pos(p, "neck", 0, -0.9 * max(0.0, flat), 0)
    rot(p, "head", -19 * up - 8 * big + 13 * flat, 0, 2 * tr)
    eb.arms(p, 8 * up, 16 * up + 62 * big - 10 * max(0.0, flat))
    eb.eyes(p, 0.5 * big + 0.8 * window(t, 2.84, 2.9, 3.0, 3.15), 1.0 * up)


# ---------------------------------------------------------------- standing about: variations laid over its simmer
def idle_weight(p, t):
    """It takes the weight off one peg and then another, gives the last a shake, and stands."""
    a, b, c = window(t, 1.2, 1.5, 2.0, 2.3), window(t, 2.7, 3.0, 3.4, 3.7), window(t, 4.4, 4.7, 5.6, 5.9)
    sh = c * math.sin(TAU * t / 0.16) * window(t, 4.8, 4.9, 5.4, 5.6)
    for n, k in (("leg_front_left", a), ("leg_front_right", b), ("leg_back", c)):
        step(p, n, 1.3 * k)
    rot(p, "leg_front_left", -16 * a, 0, 0)
    rot(p, "leg_front_right", -16 * b, 0, 0)
    rot(p, "leg_back", 26 * c + 14 * sh, 0, 0)
    rot(p, "body", 8 * c, 0, -8 * a + 8 * b)
    rot(p, "liquid", -7 * c, 0, 6 * a - 6 * b + 2 * sh)
    rot(p, "head", 16 * c, 30 * c, 7 * a - 7 * b)
    eb.arms(p, 0, 12 * a + 24 * c, 0, 12 * b + 24 * c)


def idle_yawn(p, t):
    """A yawn: the bulb comes up off its collar and right back, stays there, shivering, and drops shut; it blinks."""
    o = sst(1.4, 2.4, t) * (1 - ss(3.7, 3.86, t))
    clap = settle(t, 3.86, 1.0, 3.0, 5.0) * (1 - sst(4.6, 5.0, t))
    tr = window(t, 2.7, 2.9, 3.4, 3.65) * math.sin(TAU * t / 0.1)
    pos(p, "body", 0, 0.8 * o - 0.7 * max(0.0, clap), 0)
    swell(p, 0.08 * o - 0.06 * max(0.0, clap))
    rot(p, "body", -7 * o, 0, 0.8 * tr)
    rot(p, "liquid", 6 * o + 6 * clap, 0, 0)
    lid(p, 0.42 * o)
    rot(p, "head", 8 * clap, 2 * tr, 0)
    eb.arms(p, 16 * o, 48 * o + 5 * tr, 26 * o, 38 * o + 5 * tr)
    eb.eyes(p, 0.92 * o + 0.9 * window(t, 4.5, 4.58, 4.66, 4.78) + 0.9 * window(t, 4.9, 4.98, 5.04, 5.16))


def idle_speck(p, t):
    """There is a speck on its rim: it squints at it, wipes, looks; it is still there; it breathes on it and wipes again."""
    e = sst(0.8, 1.3, t) * (1 - sst(5.7, 6.4, t))
    w = window(t, 1.7, 1.85, 2.5, 2.7) + window(t, 4.3, 4.45, 5.3, 5.5)
    c = math.sin(TAU * t / 0.34)
    huff = window(t, 3.5, 3.75, 3.85, 4.15)
    rot(p, "body", 0, 0, 5 * e)
    rot(p, "neck", 12 * e, 0, 5 * e)
    rot(p, "head", 20 * e + 12 * huff, -36 * e, 12 * e - 14 * window(t, 2.8, 3.0, 3.3, 3.5))
    rot(p, "arm_right", -30 * e - 14 * w + 26 * w * c, 0, 6 * e + 12 * w)
    eb.one_eye(p, "eye_left", 0.8 * window(t, 1.3, 1.5, 1.7, 1.9) + 0.8 * window(t, 2.8, 2.95, 3.35, 3.5))
    eb.eyes(p, 0.5 * huff)


def variation(rest, fn, L=8.0):
    def f(t):
        p = rest(t, L)
        fn(p, t)
        return p
    return clip(L, f, loop=True, fps=15)


def brewer(L, fn, fps=30, clumps=False):
    return shot("end_brewer", EB, L, fn, fps=fps, drop=("clump",))


BREWER = {
    "take_sweet": (3.1, take_sweet), "take_bitter": (3.4, take_bitter), "take_fizz": (3.1, take_fizz), "take_glug": (3.3, take_glug), "take_chew": (3.9, take_chew),
    "take_gel": (3.2, take_gel), "refuse": (2.4, refuse),
    "brew_tend": (3.6, brew_tend), "brew_check": (3.0, brew_check), "brew_hiccup": (2.5, brew_hiccup), "brew_hold": (2.8, brew_hold), "brew_listen": (2.6, brew_listen),
    "brew_done": (3.7, brew_done), "give_clump": (2.4, give_clump), "give_last": (3.6, give_last),
    "want_reach": (2.9, want_reach), "want_no_more": (3.1, want_no_more), "peer_bottle": (3.4, peer_bottle), "sniff_off": (2.7, sniff_off),
    "shrink_blade": (2.5, shrink_blade), "cage_doubt": (3.1, cage_doubt), "clump_proud": (3.1, clump_proud), "powder_sneeze": (2.6, powder_sneeze),
    "work_glance": (2.2, work_glance), "peer_up": (2.8, peer_up),
    "edge_peer": (5.6, edge_peer), "herb_taste": (4.6, herb_try), "one_peg": (5.0, one_peg), "ring_rim": (4.2, ring_rim), "wall_rub": (4.5, wall_rub), "tear_dip": (4.2, tear_dip),
    "bowl_show": (3.3, bowl_show), "bowl_look": (3.2, bowl_look), "big_stare": (4.0, big_stare)}


def end_brewer():
    out = {n: brewer(L, fn) for n, (L, fn) in BREWER.items()}
    out |= {"brew_simmer": clip(4.0, brew_simmer, fps=15), "brewing": clip(6.0, brewing, fps=20), "brew_boil": clip(3.0, brew_boil, fps=30), "brew_near": clip(4.0, brew_near, fps=24)}
    out |= {"ready_look": over_ready(9.0, ready_look, 20), "ready_jog": over_ready(9.0, ready_jog, 20), "ready_sulk": over_ready(9.0, ready_sulk, 15)}
    out |= {"idle_weight": variation(eb.rest, idle_weight), "idle_yawn": variation(eb.rest, idle_yawn), "idle_speck": variation(eb.rest, idle_speck)}
    return out


# ================================================================ the Ingestor
GULP = 1.5  # Ingestor.LANDS, TakenItem: what it is fed drops into its mouth


def stand(p, front=(0.0, 0.0), back=(0.0, 0.0), toes=0.0, lifts=None):
    """Its four columns under a sac that has moved: (down, back) for the hips in front and behind, `toes` degrees up behind; lifts: legs off the ground by px."""
    for n, (x, z) in ig.LEGS.items():
        p[n], p[ig.FEET[n]] = {}, {}
        dy, dz = front if z < 0 else back
        if z < 0:
            ig.column(p, n, dy, dz)
        else:
            ig.column(p, n, dy, dz, toes)
        if lifts and lifts.get(n):
            pos(p, n, 0, lifts[n], 0)


def loose(p, x=0.0, z=0.0, arm=0.0):
    """What hangs on it, by how it was thrown: the buds, the arms."""
    rot(p, "bud_right", x, 0, z)
    rot(p, "bud_left", 0.9 * x, 0, 1.1 * z)
    for a, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, a, 0.8 * x, 0, s * arm + 0.6 * z)


def eat(p, t):
    """It is given something: all of it comes down to the hand, the lips feel for it and close on it; then up and back, throws it
    high off its lip and gets its whole mouth under it. Down it goes, one can see where it is; it stands and is full of it."""
    down = arrive(t, 0.05, 0.6, 0.06, 1.6, 6.0) * (1 - sst(0.92, 1.18, t))
    feel = window(t, 0.45, 0.55, 0.72, 0.8) * math.sin(TAU * t / 0.16)
    nip = window(t, 0.78, 0.88, 1.02, 1.12)
    back = sst(0.98, 1.24, t) * (1 - sst(1.52, 1.8, t))
    wide = window(t, 1.12, 1.28, 1.46, 1.56)
    snap = settle(t, 1.55, 1.0, 2.4, 3.0) * (1 - sst(2.6, 3.0, t))
    lump = window(t, 1.56, 1.7, 1.76, 1.95)
    sunk = window(t, 1.86, 2.04, 2.12, 2.5)
    chew = window(t, 2.35, 2.5, 3.1, 3.4) * math.sin(TAU * (t - 2.35) / 0.44)
    late = settle(t, 1.98, 1.0, 1.5, 2.2) * fade(t, 3.9, 0.6)
    stand(p, (-5.0 * down + 1.0 * back - 1.8 * sunk, -2.6 * down + 1.4 * back), (2.4 * down - 1.6 * back - 1.8 * sunk, -2.0 * down + 1.4 * back), 9 * down)
    pos(p, "body", 0, -2.6 * down - 1.8 * sunk, -4.0 * down + 2.6 * back)
    ig.sac(p, -0.03 * back - 0.05 * lump + 0.11 * sunk + 0.04 * late, 30 * down - 15 * back + 5 * snap, 3.5 * chew, -17 * down + 13 * back + 8 * late, 6 * late, 2.0 * back - 2.5 * sunk)
    pos(p, "mouth", 0, 1.5 * down + 2.4 * wide - 2.2 * lump, 0)
    scl(p, "mouth", 1 + 0.12 * lump, 1, 1 + 0.12 * lump)
    ig.lips(p, 0.34 * down * (1 - nip) - 0.16 * nip + 1.1 * wide - 0.16 * lump + 0.1 * abs(chew), 9 * feel + 11 * snap, t)
    ig.eyes(p, 0.85 * window(t, 1.54, 1.64, 1.95, 2.2) + 0.4 * window(t, 2.4, 2.6, 3.1, 3.4), 0.8 * down * (1 - nip) + 0.9 * wide)
    loose(p, 22 * down - 24 * back + 20 * late, 13 * late, 26 * back + 18 * lump - 8 * sunk)
    ig.throb(p, 25 * down - 20 * back + 80 * window(t, 1.9, 2.02, 2.12, 2.5) + 20 * late)


def grow_one(p, t):
    """What it grows has made another of itself: it stops; something gives in there, hard enough to shove it over to one side; it
    looks along its own front to see what that was, and lets some air out."""
    stiff = window(t, 0.05, 0.22, 0.46, 0.54)
    bump = settle(t, 0.5, 1.0, 1.7, 2.3) * (1 - sst(1.7, 2.1, t))
    pop = window(t, 0.48, 0.56, 0.62, 0.86)
    look = arrive(t, 0.95, 1.3, 0.08, 1.8, 6.0) * (1 - sst(1.7, 2.0, t))
    burp = window(t, 1.9, 2.0, 2.12, 2.34)
    stand(p, (-1.5 * look - 0.8 * pop, 0.0), (0.8 * look, 0.0))
    ig.sac(p, -0.05 * stiff - 0.10 * pop + 0.07 * bump - 0.04 * burp, 16 * look - 7 * burp, 10 * bump, 9 * bump - 9 * look, 13 * bump, 1.6 * stiff + 3.0 * pop)
    pos(p, "body", 0.0, 0.8 * pop - 1.0 * look, 0)
    pos(p, "culture", 0, 4.0 * pop, 0)
    ig.lips(p, -0.12 * stiff + 0.5 * burp, 8 * bump + 17 * burp, t)
    ig.eyes(p, 0.5 * burp, 0.9 * stiff + 0.8 * look)
    loose(p, -15 * stiff + 10 * bump, 18 * bump, 16 * pop)
    ig.throb(p, 90 * pop + 20 * bump)


def grown_full(p, t):
    """And that is all it holds: it widens, and widens, settles down over its legs, sways once to each side as if to hear them
    knock together, and blows out a long breath through loose lips."""
    big = sst(0.1, 0.9, t) * (1 - sst(3.0, 3.6, t))
    sway = window(t, 0.9, 1.2, 2.0, 2.3) * math.sin(TAU * (t - 0.9) / 1.35)
    late = window(t, 1.0, 1.3, 2.2, 2.6) * math.sin(TAU * (t - 1.12) / 1.35)
    out = window(t, 2.1, 2.3, 2.9, 3.2)
    stand(p, (-3.0 * big, 0.0), (-3.0 * big, 0.0))
    pos(p, "body", 0, -3.0 * big, 0)
    ig.sac(p, 0.09 * big - 0.03 * out, -4 * out, 10 * sway, 5 * out, -14 * late, 1.4 * big)
    ig.lips(p, 0.5 * out - 0.05 * big, 21 * out, t)
    pos(p, "mouth", 0, 1.8 * out, 0)
    ig.eyes(p, 0.45 * big + 0.4 * out)
    loose(p, 10 * big, 22 * late, 16 * big)
    ig.throb(p, 40 * big + 25 * late - 40 * out)


def heave(p, t):
    """Asked for what it grew: it sets its feet, and it has to be got up from the very bottom: one heave that comes to nothing, a
    second that runs up the whole of it, and it is out over the front lip; it sags after it, a good deal smaller, and looks where it went."""
    set_ = window(t, 0.0, 0.18, 1.5, 1.8)
    one = window(t, 0.2, 0.42, 0.48, 0.66)
    two = window(t, 0.7, 0.92, 0.98, 1.14)
    up1, up2 = window(t, 0.44, 0.56, 0.6, 0.76), window(t, 0.98, 1.12, 1.2, 1.36)
    out = arrive(t, 1.06, 1.26, 0.08, 2.0, 6.0) * (1 - sst(1.62, 1.95, t))
    sag = window(t, 1.5, 1.8, 2.1, 2.6)
    wob = settle(t, 1.5, 1.0, 1.6, 2.2) * fade(t, 3.2, 0.5)
    crouch = one + 1.3 * two
    stand(p, (-2.4 * crouch - 1.6 * out - 1.4 * sag, -1.0 * out), (-2.4 * crouch + 1.6 * out - 1.4 * sag, -1.0 * out), 5 * out)
    pos(p, "body", 0, -2.4 * crouch - 1.4 * sag, -2.4 * out)
    ig.sac(p, 0.10 * crouch - 0.08 * up1 - 0.13 * up2 + 0.08 * sag + 0.03 * wob, -5 * crouch + 27 * out + 5 * sag, 4 * wob, 6 * crouch - 13 * out + 8 * wob, 5 * wob, 2.0 * up1 + 4.5 * up2 - 1.5 * sag)
    pos(p, "culture", 0, 5.0 * up1 + 17.0 * up2, -5.0 * up2)
    pos(p, "mouth", 0, 1.0 * up1 + 2.4 * up2 - 1.2 * sag, 0)
    ig.lips(p, -0.14 * crouch + 0.2 * up1 + 1.1 * window(t, 1.02, 1.12, 1.34, 1.6), 15 * window(t, 1.3, 1.4, 1.6, 1.9) + 8 * wob, t)
    ig.eyes(p, 0.9 * crouch + 0.5 * window(t, 2.0, 2.2, 2.5, 2.8), 0.9 * out)
    loose(p, -10 * crouch + 24 * out + 12 * wob, 12 * wob, 24 * up1 + 36 * up2 - 14 * sag)
    ig.throb(p, 40 * crouch - 50 * sag + 60 * up2)


def reach_low(p, t):
    """It would have that: it lets its front down till its mouth is as low as it goes, feels about with its lips, this side, that side,
    all round where it must be, and stays there, open, and waits. Nothing is put in. It blows and gets up."""
    down = sst(0.1, 0.8, t) * (1 - sst(2.9, 3.6, t))
    seek = window(t, 0.75, 1.0, 1.9, 2.2) * math.sin(TAU * (t - 0.75) / 0.95)
    wait = window(t, 1.95, 2.2, 2.6, 2.75)
    blow = window(t, 2.66, 2.76, 2.95, 3.15)
    late = sst(0.3, 1.1, t) * (1 - sst(3.1, 3.8, t))
    stand(p, (-6.0 * down, -2.0 * down), (3.0 * down, -2.0 * down), 13 * down)
    pos(p, "body", 0, -2.6 * down, -4.4 * down)
    rot(p, "body", 0, 15 * seek, 0)
    ig.sac(p, 0.02 * down - 0.05 * blow, 36 * down, 5 * seek, -18 * late, -8 * seek, 0)
    pos(p, "mouth", 0, 2.6 * wait + 1.0 * abs(seek), 0)
    ig.lips(p, 0.42 * abs(seek) + 0.95 * wait * (1 - blow) + 0.5 * blow, 9 * abs(seek) + 19 * blow, t)
    ig.eyes(p, 0.0, 0.8 * down)
    loose(p, 26 * late, 9 * seek, 12 * down + 12 * wait)
    ig.throb(p, 24 * down + 50 * blow)


def hunch(p, t):
    """A blade, held at it. It does not step back. It comes down on its legs, thick as a wall, lips shut hard, lids down to a slit,
    and leans on them a little; and a breath through its lips."""
    low = arrive(t, 0.05, 0.5, 0.06, 1.8, 5.0) * (1 - sst(2.6, 3.2, t))
    lean = sst(0.7, 1.4, t) * (1 - sst(2.4, 3.0, t))
    snort = window(t, 1.7, 1.78, 1.92, 2.15)
    stand(p, (-4.4 * low - 0.8 * lean, 1.4 * low - 2.8 * lean), (-4.4 * low + 1.2 * lean, 1.4 * low - 2.4 * lean), 5 * lean)
    pos(p, "body", 0, -4.4 * low, 2.0 * low - 4.4 * lean)
    ig.sac(p, 0.10 * low - 0.05 * snort, -5 * low + 15 * lean + 5 * snort, 0.8 * low * math.sin(TAU * t / 0.12), 5 * low - 9 * lean, 0, 0)
    pos(p, "mouth", 0, -2.4 * low + 1.6 * snort, 0)
    ig.lips(p, -0.24 * low + 0.65 * snort, 18 * snort, t)
    ig.eyes(p, 0.55 * low)
    loose(p, 30 * low, 0, -22 * low + 14 * snort)
    ig.throb(p, -30 * low + 80 * snort)


def brim(p, t):
    """An empty bottle, and it has something for a bottle: its lips turn out, the brew comes up to the very brim and stands there,
    trembling, while it looks at the bottle over it; and sinks back."""
    lean = arrive(t, 0.1, 0.65, 0.06, 1.6, 6.0) * (1 - sst(2.6, 3.2, t))
    up = sst(0.55, 1.2, t) * (1 - sst(2.3, 2.9, t))
    tr = up * math.sin(TAU * t / 0.16)
    tilt = window(t, 1.3, 1.6, 1.9, 2.2)
    stand(p, (-2.6 * lean, -1.6 * lean), (1.6 * lean, -1.4 * lean), 5 * lean)
    pos(p, "body", 0, -1.2 * lean, -2.6 * lean)
    ig.sac(p, -0.05 * up, 17 * lean, 6 * tilt, -11 * lean + 1.4 * tr, 1.6 * tr - 5 * tilt, 3.6 * up)
    scl(p, "liquid", 1, 1 + 0.05 * up, 1)
    pos(p, "mouth", 0, 1.8 * up, 0)
    ig.lips(p, 0.7 * up, 4 * abs(tr), t)
    ig.eyes(p, 0.0, 0.7 * lean)
    loose(p, 14 * lean, 8 * tilt, 26 * up)
    ig.throb(p, 45 * up + 8 * tr)


def nose_off(p, t):
    """Nothing it eats, held out to it: the lips have been all over it before it knows that; they let go of it one after another,
    and it lifts its front away."""
    down = arrive(t, 0.08, 0.6, 0.06, 1.7, 6.0) * (1 - sst(1.45, 1.95, t))
    feel = window(t, 0.55, 0.68, 1.2, 1.4)
    off = window(t, 1.5, 1.8, 2.2, 2.7)
    stand(p, (-3.8 * down, -2.0 * down + 0.8 * off), (2.0 * down - 0.6 * off, -1.6 * down + 0.8 * off), 6 * down)
    pos(p, "body", 0, -1.8 * down, -3.2 * down + 1.2 * off)
    rot(p, "body", 0, -16 * off, 0)
    ig.sac(p, 0.03 * down + 0.03 * off, 26 * down - 7 * off, 4 * feel * math.sin(TAU * t / 0.6) - 5 * off, -14 * down + 9 * off, 5 * off, 0)
    ig.lips(p, 0.3 * feel + 0.14 * feel * math.sin(TAU * t / 0.3) - 0.14 * off, 12 * feel, t)
    ig.eyes(p, 0.5 * off, 0.6 * down)
    loose(p, 18 * down - 14 * off, 10 * off, 10 * down)


def edge_look(p, t):
    """On a brink: it feels for the edge with one great foot, does not find anything after it, and leans over to see; the whole brew
    of it runs to the front; that is a great deal of brew; it stays quite still; and moves back an inch at a time."""
    feel = window(t, 0.2, 0.45, 1.2, 1.4)
    paw = feel * math.sin(TAU * (t - 0.4) / 0.5)
    lean = sst(1.3, 2.1, t) * (1 - sst(3.7, 4.7, t) * 1.0)
    run = sst(1.7, 2.6, t) * (1 - sst(4.0, 5.0, t))
    slip = settle(t, 2.55, 1.0, 1.6, 3.0) * (1 - sst(3.2, 3.6, t))
    inch = beats(t, 3.8, 4.25, 4.7, up=0.1, hold=0.05, down=0.16)
    stand(p, (-3.4 * lean - 1.0 * slip, -1.8 * lean + 0.9 * feel), (3.2 * lean + 1.0 * slip, -1.8 * lean + 0.9 * feel), 12 * lean + 5 * slip, {"leg_front_left": 0.0})
    n = "leg_front_left"
    rot(p, n, -24 * feel - 9 * paw, 0, 0)
    pos(p, n, 0, 2.6 * feel + 1.0 * paw, -2.0 * feel)
    rot(p, ig.FEET[n], 15 * feel + 10 * paw, 0, 0)
    pos(p, "body", -1.0 * feel, -1.8 * lean, -3.4 * lean + 1.0 * feel + 1.0 * inch)
    ig.sac(p, 0.02 * lean + 0.03 * inch, 28 * lean + 6 * slip - 4 * feel, -5 * feel, -20 * run - 8 * slip, 4 * feel, 0)
    pos(p, "mouth", 0, 0.6 * lean, -0.8 * run)
    ig.lips(p, 0.22 * run, 9 * abs(slip), t)
    ig.eyes(p, 0.8 * window(t, 3.2, 3.3, 3.42, 3.6), 1.0 * lean)
    loose(p, 34 * run + 12 * slip, 8 * slip, 10 * feel + 26 * window(t, 2.4, 2.6, 3.6, 4.2))
    ig.throb(p, 25 * slip - 20 * lean)


def wall_lean(p, t):
    """Against a wall: it works its side along it, up and down, the wall being the only thing here that stands still for that; finds
    the place; and simply leans, with its eyes shut."""
    on = arrive(t, 0.2, 0.8, 0.06, 1.6, 5.0) * (1 - sst(5.0, 5.7, t))
    rub = window(t, 0.8, 1.1, 2.7, 3.0)
    c = TAU * (t - 0.8) / 0.95
    bliss = window(t, 2.9, 3.3, 4.7, 5.1)
    leg = window(t, 3.2, 3.5, 4.6, 4.9)
    stand(p, (-1.8 * on - 1.6 * rub * math.sin(c), -2.6 * on), (-0.6 * on - 1.6 * rub * math.sin(c), -2.6 * on), 0)
    n = "leg_back_right"
    pos(p, n, 0, 1.6 * leg, 0)
    rot(p, ig.FEET[n], 24 * leg, 0, 0)
    pos(p, "body", 0, -1.2 * on - 1.6 * rub * math.sin(c), -3.4 * on)
    rot(p, "body", 0, 13 * rub * math.sin(c * 0.5), 0)
    ig.sac(p, 0.03 * on + 0.04 * bliss, 14 * on, 8 * rub * math.cos(c * 0.5) + 5 * bliss, -7 * on, -9 * rub * math.cos(c * 0.5 - 0.6), 0)
    ig.lips(p, 0.24 * rub * abs(math.sin(c * 0.5)) + 0.28 * bliss, 7 * bliss * (0.5 + 0.5 * math.sin(TAU * t / 1.1)), t)
    ig.eyes(p, 0.5 * rub + 0.92 * bliss)
    loose(p, 10 * on, 15 * rub * math.cos(c * 0.5 - 0.9), 8 * on - 14 * bliss)
    ig.throb(p, 20 * bliss * math.sin(TAU * t / 1.1))


def pool_wash(p, t):
    """At a pool: down on its front legs with its lips in it; it draws, one sees it go in; up; it turns that round in its cheeks,
    this way and that way, thinks; and spits it out in front of itself."""
    down = sst(0.2, 0.95, t) * (1 - sst(1.95, 2.55, t))
    draw = window(t, 1.0, 1.15, 1.8, 1.95)
    sip = draw * (0.5 + 0.5 * math.sin(TAU * t / 0.3))
    swill = window(t, 2.6, 2.8, 3.7, 3.9) * math.sin(TAU * (t - 2.6) / 0.5)
    late = window(t, 2.7, 2.9, 3.8, 4.1) * math.sin(TAU * (t - 2.72) / 0.5)
    wait = window(t, 3.85, 3.98, 4.2, 4.32)
    spit = window(t, 4.3, 4.4, 4.52, 4.72)
    cheeks = sst(1.0, 1.9, t) * (1 - ss(4.3, 4.42, t))
    stand(p, (-6.2 * down - 1.4 * spit, -2.0 * down - 1.0 * spit), (3.2 * down + 0.8 * spit, -2.0 * down - 1.0 * spit), 14 * down + 4 * spit)
    pos(p, "body", 0, -2.8 * down, -4.4 * down - 2.0 * spit)
    ig.sac(p, 0.03 * down - 0.03 * cheeks + 0.06 * spit, 37 * down - 8 * wait + 19 * spit, 8 * swill, -18 * down + 6 * wait - 9 * spit, -10 * late, 0.8 * cheeks)
    scl(p, "mouth", 1 + 0.12 * cheeks + 0.05 * abs(swill), 1 - 0.05 * sip, 1 + 0.12 * cheeks + 0.05 * abs(swill))
    pos(p, "mouth", 0, 0.8 * down - 0.9 * sip, 0)
    ig.lips(p, 0.2 * down + 0.16 * sip - 0.26 * cheeks * (1 - down) + 0.75 * spit, 14 * spit, t)
    ig.eyes(p, 0.6 * draw + 0.3 * abs(swill), 0.8 * wait)
    loose(p, 26 * down + 16 * spit, 14 * late, 8 * abs(late) + 16 * spit)
    ig.throb(p, 30 * sip + 40 * spit)


def lip_bubble(p, t):
    """It has found out that its lips can hold a breath: it purses them, pushes; it gets away at one corner. It draws itself up for
    a proper one, eyes shut, and pushes, and the whole front of it swells; and it goes off in its face."""
    a = window(t, 0.35, 0.8, 1.0, 1.1)
    fail = window(t, 1.04, 1.12, 1.5, 1.75)
    draw = window(t, 1.9, 2.4, 2.5, 2.75)
    b = sst(2.55, 3.75, t) * (1 - ss(3.78, 3.83, t))
    tr = b * ss(3.0, 3.7, t) * math.sin(TAU * t / 0.1)
    bang = settle(t, 3.8, 1.0, 2.0, 2.6) * fade(t, 5.6, 0.7)
    dazed = window(t, 3.85, 3.95, 4.5, 4.7)
    stand(p, (1.0 * draw - 2.0 * b - 1.4 * max(0.0, bang), 1.0 * max(0.0, bang)), (1.0 * draw - 1.0 * b - 1.4 * max(0.0, bang), 1.0 * max(0.0, bang)), 0)
    pos(p, "body", 0, 1.0 * draw - 1.4 * b - 1.4 * max(0.0, bang), -1.6 * b + 2.2 * max(0.0, bang))
    ig.sac(p, 0.03 * a - 0.09 * draw + 0.09 * b + 0.07 * bang, 8 * a - 9 * draw + 13 * b - 12 * bang, 5 * fail + 1.0 * tr, -6 * a + 9 * bang, 7 * fail + 8 * bang, 1.8 * draw)
    scl(p, "mouth", 1 + 0.05 * a + 0.16 * b, 1 + 0.10 * a + 0.35 * b, 1 + 0.05 * a + 0.16 * b)
    ig.lips(p, -0.26 * a - 0.34 * b + 0.45 * draw + 0.9 * window(t, 3.79, 3.84, 3.95, 4.3), 20 * window(t, 3.8, 3.86, 4.1, 4.6), t)
    rot(p, "lip_right", 0, 0, -40 * fail * (0.6 + 0.4 * math.sin(TAU * t / 0.09)))
    ig.eyes(p, 0.6 * a + 0.95 * b + 0.9 * beats(t, 4.12, 4.36, up=0.05, hold=0.04, down=0.1), 1.0 * dazed + 0.6 * fail)
    loose(p, -16 * draw + 10 * b - 26 * bang, 16 * bang, 20 * draw - 18 * b + 40 * max(0.0, bang))
    ig.throb(p, 30 * a + 90 * b - 50 * bang)


def stone_rest(p, t):
    """At a big stone: it prods it with a foot; it does not move; prods it harder; well then; and puts its chin on it, and leaves it there."""
    a, b = window(t, 0.3, 0.52, 0.58, 0.76), window(t, 0.95, 1.22, 1.26, 1.4)
    k = a + 1.4 * b
    hit = settle(t, 1.28, 1.0, 2.4, 5.0) * (1 - sst(1.8, 2.0, t))
    down = sst(1.9, 2.6, t) * (1 - sst(4.9, 5.6, t))
    plop = settle(t, 2.58, 1.0, 2.0, 4.0) * (1 - sst(3.4, 3.6, t))
    breath = down * math.sin(TAU * (t - 2.6) / 1.4)
    stand(p, (-3.6 * down, -1.8 * down), (1.6 * down, -1.6 * down), 6 * down)
    n = "leg_front_right"
    pos(p, n, 0, 3.6 * k, -2.0 * k)
    rot(p, n, -17 * k, 0, 0)
    rot(p, ig.FEET[n], 12 * k, 0, 0)
    pos(p, "body", 0, -1.8 * down, -3.0 * down + 0.8 * k)
    ig.sac(p, 0.05 * down + 0.03 * breath + 0.04 * plop, -4 * k + 24 * down + 3 * plop, -6 * k, 7 * hit - 13 * down, 5 * k + 6 * hit, 0)
    pos(p, "mouth", 0, -0.8 * down, 0)
    ig.lips(p, 0.2 * down + 0.08 * breath, 8 * abs(plop) + 5 * max(0.0, -breath) , t)
    ig.eyes(p, 0.75 * down + 0.2 * window(t, 3.8, 4.0, 4.4, 4.6), 0.7 * window(t, 1.35, 1.45, 1.7, 1.9))
    loose(p, 24 * down + 10 * plop, 12 * hit, 14 * k - 16 * down)
    ig.throb(p, 26 * breath)


def bend_over(p, t):
    """There is a Brewer down there, looking up: it brings its front down over it, slowly, till they are nearly nose to nose, its eyes
    crossing on it; and breathes on it. Up again."""
    down = sst(0.4, 1.4, t) * (1 - sst(3.1, 3.9, t))
    late = sst(0.7, 1.7, t) * (1 - sst(3.4, 4.2, t))
    side = window(t, 1.4, 1.65, 1.9, 2.1) - window(t, 2.0, 2.2, 2.35, 2.5)
    blow = window(t, 2.5, 2.62, 2.85, 3.1)
    stand(p, (-6.0 * down, -2.0 * down), (3.0 * down, -2.0 * down), 13 * down)
    pos(p, "body", 0, -2.4 * down, -4.2 * down)
    ig.sac(p, 0.03 * down - 0.05 * blow, 34 * down, 8 * side, -18 * late, -8 * side, 0)
    pos(p, "mouth", 0, 1.6 * blow, 0)
    ig.lips(p, 0.6 * blow, 21 * blow, t)
    ig.eyes(p, 0.4 * blow, 0.9 * down)
    loose(p, 30 * late, 9 * side, 10 * down)
    ig.throb(p, 80 * blow - 20 * down)


def idle_belch(p, t):
    """Something comes up: it notices; keeps it down; it comes up all the same, and it looks elsewhere."""
    a = window(t, 1.2, 1.5, 1.7, 2.0)
    keep = window(t, 2.0, 2.2, 2.7, 2.85)
    out = window(t, 2.8, 2.95, 3.3, 3.6)
    off = window(t, 3.8, 4.3, 5.6, 6.4)
    ig.sac(p, -0.04 * a + 0.06 * keep - 0.08 * out, -3 * a + 5 * keep - 7 * out, 0, 5 * out, 4 * settle(t, 3.4, 1.0, 1.4, 1.6) * (1 - sst(6.0, 7.0, t)), 2.0 * a + 1.5 * out)
    rot(p, "body", 0, 15 * off, 0)
    pos(p, "mouth", 0, -1.2 * keep + 2.0 * out, 0)
    ig.lips(p, -0.25 * keep + 0.7 * out, 18 * out, t)
    ig.eyes(p, 0.35 * off, 0.8 * a + 0.9 * keep)
    loose(p, -14 * out, 0, 14 * keep + 18 * out)
    ig.throb(p, 50 * keep + 40 * out)


def idle_nod(p, t):
    """It is going to sleep on its feet: the lids come down, the front of it sinks, lower; it catches itself, wide awake; and looks round as if it had been so all along."""
    d = sst(0.8, 3.8, t) * (1 - ss(3.95, 4.1, t))
    start = window(t, 3.96, 4.08, 4.5, 5.0)
    wob = settle(t, 4.06, 1.0, 1.8, 2.0) * (1 - sst(5.6, 6.4, t))
    look = window(t, 4.8, 5.1, 5.5, 5.8) - window(t, 5.6, 5.9, 6.4, 7.0)
    for n, (x, z) in ig.LEGS.items():
        if z < 0:
            p.pop(n, None), p.pop(ig.FEET[n], None)
            ig.column(p, n, -3.0 * d, -0.8 * d)
    pos(p, "body", 0, -1.2 * d, -1.2 * d)
    ig.sac(p, 0.04 * d - 0.07 * start, 13 * d - 5 * start, 0, -8 * d + 9 * wob, 5 * wob, 1.0 * start)
    rot(p, "body", 0, 13 * look, 0)
    ig.lips(p, 0.22 * d * ss(1.8, 3.4, t), 7 * abs(wob), t)
    ig.eyes(p, 0.9 * sst(0.6, 2.6, t) * (1 - ss(3.92, 4.0, t)), 1.0 * start)
    loose(p, 16 * d - 18 * start, 12 * wob, -10 * d + 20 * start)


def idle_shuffle(p, t):
    """It stands on one foot after another, none of them being quite right, and lets itself down on all four."""
    off = {}
    order = ("leg_front_left", "leg_back_right", "leg_front_right", "leg_back_left")
    x = z = 0.0
    for i, n in enumerate(order):
        k = window(t, 1.0 + 0.95 * i, 1.35 + 0.95 * i, 1.5 + 0.95 * i, 1.75 + 0.95 * i)
        lx, lz = ig.LEGS[n]
        off[n] = k
        x += k * (1 if lx > 0 else -1)
        z += k * (1 if lz > 0 else -1)
    for n, k in off.items():
        pos(p, n, 0, 3.0 * k, 0)
        rot(p, ig.FEET[n], 16 * k, 0, 0)
    down = window(t, 5.2, 5.6, 5.9, 6.7)
    ig.sac(p, 0.05 * down, 5 * z, 7 * x, -6 * z, -8 * x, 0)
    ig.eyes(p, 0.8 * down)
    loose(p, 6 * z, -9 * x, 5)
    ig.lips(p, 0.3 * down, 10 * down, t)


CULT = 3.0


def cultivated(L, fn, fps=20):
    """A variation of the loop it grows something in."""
    def f(t):
        p = ig.cultivate(t)
        fn(p, t)
        return p
    return clip(L, f, loop=True, fps=fps)


def cult_turn(p, t):
    """It swings what it grows round in itself, wider and wider, so that it nearly goes over, and lets it run out."""
    k = window(t, 0.8, 2.4, 3.4, 5.4)
    c = TAU * t / 1.2
    ig.sac(p, 0, 7 * k * math.sin(c), 8 * k * math.cos(c), 13 * k * math.sin(c - 0.8), 14 * k * math.cos(c - 0.8), 0)
    pos(p, "body", 0, 0, 0)
    loose(p, 12 * k * math.sin(c - 1.2), 14 * k * math.cos(c - 1.2), 10 * k)
    ig.eyes(p, 0.0, 0.5 * k)


def cult_look(p, t):
    """It bends its front to see how it comes on, close, one eye to its own side; and taps it with an arm."""
    d = window(t, 0.8, 1.5, 4.0, 4.9)
    tap = beats(t, 2.3, 2.62, 3.4, up=0.08, hold=0.03, down=0.14)
    ig.sac(p, 0.03 * d, 15 * d, -9 * d, -9 * d + 5 * tap, 6 * d, 0)
    pos(p, "body", 0, -0.8 * d, -1.6 * d)
    for n, (x, z) in ig.LEGS.items():
        p.pop(n, None), p.pop(ig.FEET[n], None)
        ig.column(p, n, (-3.0 if z < 0 else 1.6) * d, -1.2 * d)
    rot(p, "arm_right", 0, 0, 30 * d - 40 * tap)
    pos(p, "culture", 0, 2.0 * tap, 0)
    ig.eyes(p, 0.0, 0.7 * d)
    scl(p, "eye_left", 1, 1 - 0.6 * d, 1)
    ig.throb(p, 40 * tap)


def cult_hum(p, t):
    """It has time: the lids half down, it treads from its left side to its right, and hums through its lips."""
    k = window(t, 0.8, 1.8, 7.0, 8.4)
    s = math.sin(TAU * t / 3.0)
    hum = k * window(t % 3.0, 0.3, 0.6, 1.9, 2.4)
    for n, (x, z) in ig.LEGS.items():
        pos(p, n, 0, 1.8 * k * max(0.0, s if x > 0 else -s) ** 2, 0)
    ig.sac(p, 0.02 * k, 0, -8 * k * s, 0, 9 * k * math.sin(TAU * t / 3.0 - 0.7), 0)
    ig.lips(p, 0.2 * hum, 9 * hum, t)
    ig.eyes(p, 0.45 * k)
    loose(p, 0, 11 * k * math.sin(TAU * t / 3.0 - 1.0), 6 * k)


def big_rest(t, L):
    return ig.breathe(t, L)


INGESTOR = {
    "eat": (3.9, eat, IG), "grow_one": (2.5, grow_one, IG), "grown_full": (3.7, grown_full, IG), "heave": (3.2, heave, IG),
    "reach_low": (3.9, reach_low, IGL), "hunch": (3.3, hunch, IGL), "brim": (3.3, brim, IGL), "nose_off": (2.8, nose_off, IGL),
    "edge_look": (5.6, edge_look, IGL), "wall_lean": (5.8, wall_lean, IGL), "pool_wash": (5.2, pool_wash, IGL), "lip_bubble": (5.6, lip_bubble, IG),
    "stone_rest": (5.8, stone_rest, IGL), "bend_over": (4.4, bend_over, IGL)}


def ingestor():
    out = {n: shot("ingestor", r, L, fn, fps=24) for n, (L, fn, r) in INGESTOR.items()}
    out |= {"cult_turn": cultivated(9.0, cult_turn), "cult_look": cultivated(9.0, cult_look), "cult_hum": cultivated(9.0, cult_hum, 15)}
    out |= {"idle_belch": variation(big_rest, idle_belch), "idle_nod": variation(big_rest, idle_nod), "idle_shuffle": variation(big_rest, idle_shuffle)}
    return out


# ================================================================ the Overfull one: it dares not do much
def full_peek(p, t):
    """It takes its palm off the cork, only a little, to see whether it will stay. It does. It comes up. Slap."""
    off = sst(1.4, 1.9, t) * (1 - ss(3.3, 3.38, t))
    creep = sst(2.3, 3.25, t) * (1 - ss(3.3, 3.38, t))
    slam = settle(t, 3.38, 1.0, 3.2, 4.0) * (1 - sst(4.6, 5.0, t))
    of.cork(p, 3.0 * creep, 9 * creep)
    rot(p, "arm_up", 0, 0, -10 * off)
    rot(p, "hand_up", 0, 0, 22 * off * (1 - creep))
    of.strain(p, 0.5 * off - 1.1 * slam)
    pos(p, "body", 0, -1.0 * max(0.0, slam), 0)
    rot(p, "head", -8 * off + 8 * slam, 0, -7 * off)
    of.slosh(p, 8 * slam, 6 * slam)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 + 0.25 * creep - 0.8 * window(t, 3.32, 3.38, 3.5, 3.65), 1)


def full_shift(p, t):
    """One peg wants easing. It eases it, very carefully, and the brew goes over that way with it; everything stops until it has come back."""
    k = window(t, 1.4, 2.0, 2.5, 3.0)
    run = sst(1.8, 2.5, t) * (1 - sst(3.2, 4.2, t))
    freeze = window(t, 3.0, 3.1, 4.0, 4.4)
    of.leg(p, "leg_l", 0.0, 1.5 * k)
    rot(p, "body", 0, 0, 7 * k + 5 * run)
    of.slosh(p, 0, -11 * run)
    rot(p, "head", 0, 0, -9 * k - 4 * run)
    rot(p, "arm_down", -16 * freeze, 0, -34 * freeze)
    of.strain(p, 0.5 * freeze)
    of.cork(p, 1.2 * run, 6 * run)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 + 0.25 * freeze, 1)


def overfull():
    def var(fn, L=8.0):
        def f(t):
            p = of.idle(t % 4.0)
            fn(p, t)
            return p
        return clip(L, f, loop=True, fps=20)
    return {"idle_peek": var(full_peek), "idle_shift": var(full_shift)}


MODELS = {"end_brewer": end_brewer, "ingestor": ingestor, "overfull": overfull}


if __name__ == "__main__":
    models = [a for a in sys.argv[1:] if a in MODELS] or list(MODELS)
    only = [a for a in sys.argv[1:] if a not in MODELS]
    for m in models:
        write(m, {n: c for n, c in MODELS[m]().items() if not only or n in only})
