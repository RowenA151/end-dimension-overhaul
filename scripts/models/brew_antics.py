#!/usr/bin/env python3
"""What the End Brewer, the Overfull one, the Ingestor, the Puffwisp (small and giant) and the Void Mote do about a player
(alive/antic/BrewAntics, brewer/Overfull, brewer/BrewerFuss), and what a Brewer and an Ingestor do for each other. Every clip
leaves the first pose of the creature's main idle and comes back to it.

Who they are: a Brewer is a fussy, proud little cook who hopes nobody will notice it is alive; an Overfull one has one care,
its cork; an Ingestor is an elephant made of jelly; a Puffwisp has no face and talks with its sac, its heart and its
tendrils; a Mote is a light that may or may not know you.

Usage: python3 scripts/models/brew_antics.py [model ...]   (after the creatures' own scripts)
"""
import math
import sys

import end_brewer_anims as eb
import ingestor_anims as ig
import overfull_anims as of
import puffwisp_anims as pw
import void_mote as vm
from animlib import load, write
from clipends import pin
from posekit import TAU, arrive, clamp, clip, merge, pos, rot, scl, settle, ss, sst, window


def shot(model, rest, L, fn, main="idle", fps=30, ease=0.1, drop=()):
    """fn(p, t) laid over `rest`; both ends stand on the main idle's first pose. drop: bones left to the clip underneath."""
    def f(t):
        p = merge(rest)
        fn(p, t)
        return p
    idle = load(model)["animations"]["animation.%s.%s" % (model, main)]
    c = pin(clip(L, f, loop=False, fps=fps), idle, idle, ease)
    c["bones"] = {b: v for b, v in c["bones"].items() if not b.startswith(tuple(drop) or ("-",))}
    still(model, c, drop)
    return c


def still(model, c, drop):
    """What the idles move and this clip leaves at rest is held there: a splayed leg of the idle it plays over showed through."""
    for name, other in load(model)["animations"].items():
        if ".idle" not in name and ".giant_" not in name and ".drift" not in name:
            continue
        for b, chans in other["bones"].items():
            if b.startswith(tuple(drop) + ("bubble", "churn")):
                continue
            for ch in chans:
                v = [1.0] * 3 if ch == "scale" else [0.0] * 3
                c["bones"].setdefault(b, {}).setdefault(ch, {"0.0": {"post": {"vector": v}, "lerp_mode": "catmullrom"}})


def fade(t, L, last=0.35):
    return 1 - sst(L - last, L, t)


# ---------------------------------------------------------------- the End Brewer
EB = eb.but(eb.REST, eb.LEGS)


def pretend(p, t):
    """Seen by somebody: it starts up, drops where it stands, pulls its bulb in and shuts its eyes: a pot, only a pot. One eye
    opens, finds them still there, and shuts again."""
    up = window(t, 0.0, 0.09, 0.26, 0.38)
    down = sst(0.32, 0.5, t) * (1 - sst(3.3, 3.85, t))
    bump = settle(t, 0.5, 1.0, 3.4, 6.0) * (1 - sst(1.1, 1.4, t))
    peep = arrive(t, 1.75, 1.95, 0.1, 2.0, 6.0) * (1 - ss(2.5, 2.58, t))
    snap = settle(t, 2.56, 1.0, 5.0, 9.0) * (1 - sst(2.9, 3.1, t))
    rise = window(t, 3.2, 3.5, 3.6, 3.95)
    for b in ("body", "neck", "head", "arm_right", "arm_left"):  # nothing of it stirs while it is a pot
        for ch, v in p[b].items():
            p[b][ch] = [1 + (x - 1) * (1 - down) for x in v] if ch == "scale" else [x * (1 - down) for x in v]
    eb.sit(p, clamp(down + 0.12 * max(0.0, bump) * down))
    scl(p, "body", 1 - 0.07 * up + 0.10 * bump, 1 + 0.13 * up - 0.14 * bump, 1 - 0.07 * up + 0.10 * bump)
    eb.crane(p, 1.3 * up)
    pos(p, "neck", 0, -2.0 * down + 1.1 * peep - 0.5 * snap - 0.5 * bump, 0)
    rot(p, "body", -9 * up + 4 * rise, 0, 0)
    rot(p, "neck", 0, 9 * peep, 0)
    rot(p, "head", -12 * up + 5 * down + 10 * bump, 24 * peep, 13 * peep)
    rot(p, "liquid", 10 * bump, 0, 8 * settle(t, 0.55, 1.0, 2.2, 3.5) * (1 - sst(1.4, 1.7, t)))
    eb.arms(p, -14 * up + 10 * down, 62 * up - 22 * down + 20 * bump)
    shut = ss(0.36, 0.46, t) * (1 - ss(3.42, 3.55, t))
    eb.one_eye(p, "eye_right", shut, 1.1 * up)
    eb.one_eye(p, "eye_left", clamp(shut - peep), 1.1 * up + 0.9 * peep)
    pos(p, "root", 0, 1.6 * 4 * clamp(t / 0.3) * (1 - clamp(t / 0.3)), 0)


def show_bowl(p, t):
    """To somebody it knows: it gathers itself, heaves its bowl up off its pegs, tips it over for them to look in, round to one
    side and the other, the brew staying level in it, and sets it down with a clack: empty, as you see."""
    gather = window(t, 0.0, 0.22, 0.28, 0.42)
    tip = arrive(t, 0.34, 0.68, 0.14, 1.8, 5.0) * (1 - sst(1.95, 2.18, t))
    side = (sst(0.75, 1.1, t) - 2 * sst(1.2, 1.65, t) + sst(1.9, 2.15, t))
    clack = settle(t, 2.18, 1.0, 3.2, 5.0) * fade(t, 3.0)
    cock = window(t, 2.35, 2.5, 2.7, 2.95)
    eb.press(p, 1.7 * gather - 1.7 * tip + 1.1 * max(0.0, clack))
    rot(p, "body", -8 * gather + 33 * tip, 10 * side, 17 * side)
    pos(p, "body", 0, 0, 0.8 * tip)
    rot(p, "liquid", -26 * tip + 9 * clack, 0, -15 * (sst(0.85, 1.2, t) - 2 * sst(1.3, 1.75, t) + sst(2.0, 2.25, t)))
    pos(p, "neck", 0, -0.7 * gather + 0.4 * tip - 0.8 * max(0.0, clack), 0.6 * tip)
    rot(p, "neck", -20 * tip, 0, -8 * side)
    rot(p, "head", 12 * gather - 34 * tip + 13 * clack, -16 * side, -24 * side + 20 * cock)
    eb.arms(p, 24 * gather - 34 * tip, 34 * gather + 30 * tip + 26 * clack, 20 * gather - 30 * tip, 28 * gather + 34 * tip - 14 * clack)
    eb.eyes(p, window(t, 0.2, 0.26, 0.28, 0.36) + 0.9 * window(t, 2.16, 2.2, 2.26, 2.36), 0.8 * tip)


def tip_bow(p, t):
    """Bowed to, it bows back, and it is a bowl of liquid on three pegs: up on the front two, bulb to the ground, hind peg in the
    air; a moment too far; it throws itself back, claps both arms to its bowl, and stands there as if nothing had been."""
    rear = window(t, 0.0, 0.28, 0.34, 0.6)
    bow = sst(0.4, 0.86, t) * (1 - sst(1.62, 1.86, t))
    over = window(t, 1.05, 1.35, 1.55, 1.75)  # too far
    back = window(t, 1.68, 1.92, 1.98, 2.25)
    wob = settle(t, 2.1, 1.0, 2.2, 3.4) * fade(t, 3.2)
    shiver = over * math.sin(TAU * 9 * t)
    late = sst(0.55, 1.05, t) * (1 - sst(1.8, 2.05, t))
    rot(p, "root", 31 * bow + 8 * over - 11 * back - 9 * rear, 0, 1.5 * shiver)
    rot(p, "body", 13 * bow + 3 * over - 6 * back - 4 * rear + 3 * wob, 0, 8 * wob)
    for n in eb.LEGS:
        eb.leg(p, n, 0.0)
    rot(p, "leg_back", 42 * bow + 16 * over, 0, 5 * shiver)  # kicked up behind
    for n in ("leg_front_right", "leg_front_left"):  # they stand under it
        rot(p, n, -(30 * bow + 8 * over), 0, 0)
    for n, s in (("leg_front_right", 1), ("leg_front_left", -1)):
        rot(p, n, 24 * back, 0, 6 * s * back)
    rot(p, "liquid", -17 * late - 7 * over + 15 * back + 6 * wob, 0, -11 * wob)
    pos(p, "liquid", 0, 0, -0.5 * late)
    eb.crane(p, 0.9 * rear + 0.7 * bow)
    rot(p, "neck", -8 * rear + 20 * bow - 6 * back, 0, 0)
    rot(p, "head", -16 * rear + 30 * bow - 34 * over - 10 * back, 0, 6 * shiver + 10 * wob)
    flap = 20 * over * math.sin(TAU * 5 * t)
    hug = window(t, 1.86, 2.0, 2.6, 3.0)
    eb.arms(p, 58 * bow - 74 * hug, 26 * rear + 34 * bow + 40 * over + flap - 8 * hug, 58 * bow - 68 * hug, 26 * rear + 34 * bow + 40 * over - flap - 8 * hug)
    eb.eyes(p, 0.95 * window(t, 0.62, 0.74, 1.0, 1.08) + 0.95 * window(t, 2.3, 2.38, 2.5, 2.62), 0.6 * rear + 1.1 * over)
    eb.ground(p)


def beg_sniff(p, t):
    """Something that would brew: the bulb shoots out at it on a stretched neck, three short sniffs along it, then it draws back,
    drums its pegs and holds its arms out for it."""
    draw = window(t, 0.0, 0.14, 0.18, 0.32)
    out = arrive(t, 0.2, 0.42, 0.14, 2.4, 6.0) * (1 - sst(1.28, 1.5, t))
    sniff = sum(window(t, a, a + 0.07, a + 0.09, a + 0.2) for a in (0.5, 0.76, 1.02))
    drum = window(t, 1.42, 1.54, 2.2, 2.42)
    ask = window(t, 1.4, 1.62, 2.3, 2.72)
    end = settle(t, 2.4, 1.0, 2.6, 6.0) * fade(t, 2.8)
    eb.press(p, 0.8 * draw + 0.5 * out)
    for i, n in enumerate(eb.LEGS):
        u = (t / 0.27 - i / 3) % 1.0
        pos(p, n, 0, 1.9 * drum * math.sin(math.pi * u / 0.5) if u < 0.5 else 0.0, 0)
    beat = math.sin(TAU * t / 0.27)
    rot(p, "body", -9 * draw + 21 * out - 9 * ask, 0, 5 * drum * beat)
    pos(p, "body", 0, 0.4 * drum * abs(beat), -0.7 * out)
    rot(p, "liquid", -14 * out + 9 * ask + 8 * end, 0, -8 * drum * math.sin(TAU * (t - 0.07) / 0.27))
    eb.crane(p, 1.5 * out + 0.7 * ask)
    rot(p, "neck", -10 * draw + 26 * out - 6 * ask, 0, 0)
    rot(p, "head", 10 * draw - 24 * out + 26 * sniff - 14 * ask, 14 * out * math.sin(TAU * (t - 0.4) / 1.1), 12 * window(t, 1.6, 1.8, 2.3, 2.6) - 6 * drum * beat)
    eb.arms(p, 30 * out - 62 * ask, 24 * out + 26 * ask + 10 * drum * beat, 30 * out - 62 * ask, 24 * out + 26 * ask - 10 * drum * beat)
    eb.eyes(p, 0.6 * sniff, 0.9 * out + 0.9 * ask)


def look_after(p, t):
    """They are going: it gets up on the tips of its pegs, stretches its neck as far as it will go to see them off, once more,
    farther, and then all the air goes out of it."""
    dip = window(t, 0.0, 0.18, 0.22, 0.36)
    up = arrive(t, 0.26, 0.62, 0.12, 1.8, 5.0) * (1 - sst(1.72, 2.05, t))
    more = arrive(t, 1.08, 1.28, 0.2, 2.4, 6.0) * (1 - sst(1.7, 1.95, t))
    sag = sst(1.82, 2.3, t) * (1 - sst(2.75, 3.3, t))
    peer = up * math.sin(TAU * (t - 0.55) / 1.15)
    eb.press(p, 1.2 * dip - 1.9 * up - 0.8 * more + 2.0 * sag)
    eb.crane(p, 2.1 * up + 1.2 * more)
    rot(p, "body", 5 * up + 3 * more - 3 * sag, 7 * peer, 5 * peer)
    rot(p, "liquid", 9 * settle(t, 1.95, 1.0, 1.8, 3.0) * fade(t, 3.4), 0, -7 * up * math.sin(TAU * (t - 0.7) / 1.15))
    scl(p, "body", 1 - 0.04 * up + 0.07 * sag, 1 + 0.06 * up - 0.13 * sag, 1 - 0.04 * up + 0.07 * sag)
    pos(p, "neck", 0, -1.2 * sag - 0.5 * dip, -0.3 * sag)
    rot(p, "neck", 5 * up + 16 * sag, 0, 6 * sag)
    rot(p, "head", -9 * up + 34 * sag, 20 * peer, 11 * more - 11 * sag)
    eb.arms(p, 14 * up + 12 * sag, 26 * up + 22 * more - 14 * sag, 10 * up + 8 * sag, 20 * up + 34 * more - 14 * sag)
    eb.eyes(p, 0.62 * sag + 0.38 * window(t, 2.3, 2.4, 2.6, 2.8), 0.9 * up)


def offer_clump(p, t):
    """What it brewed is done and nobody has taken it: it leans right back on its hind peg to show what hangs under it, bends its
    bulb down over the rim to look at it too, and gives it a jiggle, twice."""
    gather = window(t, 0.0, 0.2, 0.26, 0.42)
    lean = arrive(t, 0.32, 0.66, 0.12, 1.8, 5.0) * (1 - sst(1.92, 2.2, t))
    jig = (window(t, 0.86, 0.94, 1.1, 1.24) + window(t, 1.36, 1.44, 1.62, 1.78)) * math.sin(TAU * t / 0.15)
    land = settle(t, 2.2, 1.0, 2.8, 5.0) * fade(t, 2.8)
    eb.press(p, 1.3 * gather - 2.2 * lean + 0.9 * max(0.0, land))
    rot(p, "body", 9 * gather - 29 * lean + 4 * land, 5 * jig, 7 * jig)
    pos(p, "body", 0, 0.8 * lean, 1.2 * lean)
    rot(p, "liquid", 20 * lean + 9 * land, 0, -8 * jig)
    eb.crane(p, 1.3 * lean)
    pos(p, "neck", 0, 0, -0.5 * lean)
    rot(p, "neck", 42 * lean, 0, 0)
    rot(p, "head", -7 * gather + 40 * lean - 34 * window(t, 1.72, 1.84, 2.1, 2.4), 0, 14 * window(t, 1.72, 1.84, 2.2, 2.6) - 5 * jig)
    eb.arms(p, 20 * lean, 18 * gather + 52 * lean + 9 * jig, 20 * lean, 18 * gather + 52 * lean - 9 * jig)
    eb.eyes(p, 0.0, 0.6 * lean)


def answer_call(p, t):
    """An Ingestor calls it over: its bulb whips up and round, it hops clear off the ground with both arms up, and leans to go."""
    up = window(t, 0.0, 0.08, 0.24, 0.36)
    a, b = 0.42, 0.72
    u = clamp((t - a) / (b - a))
    hop = 4 * u * (1 - u)
    squat = window(t, 0.26, 0.36, 0.4, 0.46)
    land = settle(t, b, 1.0, 3.2, 5.5) * fade(t, 1.4)
    pos(p, "root", 0, 4.4 * hop, 0)
    eb.press(p, 1.5 * squat + 1.1 * max(0.0, land) - 0.5 * hop)
    for n, (x, z) in eb.LEGS.items():
        rot(p, n, 7 * z * hop, 0, -6 * x * hop)
    scl(p, "body", 1 - 0.05 * hop + 0.08 * land, 1 + 0.10 * hop - 0.12 * land, 1 - 0.05 * hop + 0.08 * land)
    rot(p, "body", -5 * up + 9 * window(t, 0.95, 1.1, 1.2, 1.4), 0, 0)
    rot(p, "liquid", 12 * land, 0, 0)
    eb.crane(p, 1.7 * up)
    rot(p, "head", -8 * up - 12 * hop + 12 * land, 0, 24 * up)
    eb.arms(p, -10 * hop, 30 * up + 84 * hop + 20 * land)
    eb.eyes(p, 0.0, 1.0 * up + 0.8 * hop)


def pick_plant(p, t):
    """At something that grows: it tips down over it, takes hold with both arms and tugs, three times, each harder, comes away
    with it, throws its bulb back and drops it in."""
    tip = arrive(t, 0.08, 0.36, 0.12, 2.2, 6.0) * (1 - sst(1.42, 1.56, t))
    tug = 0.55 * window(t, 0.4, 0.5, 0.54, 0.68) + 0.8 * window(t, 0.74, 0.86, 0.9, 1.02) + 1.2 * window(t, 1.1, 1.28, 1.36, 1.5)
    toss = window(t, 1.42, 1.58, 1.7, 1.92)
    gulp = settle(t, 1.84, 1.0, 3.0, 5.0) * fade(t, 2.2, 0.25)
    eb.press(p, 1.3 * tip - 0.6 * tug - 0.8 * toss + 0.8 * max(0.0, gulp))
    rot(p, "body", 27 * tip - 17 * tug - 15 * toss + 5 * gulp, 0, 5 * tug * math.sin(TAU * 7 * t))
    pos(p, "body", 0, 0, -1.0 * tip + 1.1 * tug + 0.6 * toss)
    rot(p, "liquid", -16 * tip + 13 * tug + 12 * gulp, 0, 0)
    rot(p, "neck", 15 * tip - 12 * toss, 0, 0)
    eb.crane(p, 1.0 * toss)
    pos(p, "neck", 0, -0.8 * max(0.0, gulp), 0)
    rot(p, "head", 20 * tip + 9 * tug - 44 * toss + 16 * gulp, 0, 7 * tug * math.sin(TAU * 7 * t + 1))
    eb.arms(p, -62 * tip + 22 * tug - 30 * toss, 14 * tip + 74 * toss, -56 * tip + 26 * tug - 30 * toss, 14 * tip + 74 * toss)
    eb.eyes(p, 0.85 * clamp(tug) + 0.9 * window(t, 1.84, 1.9, 1.98, 2.08), 0.5 * tip)


def drink_up(p, t):
    """It drinks what it brewed: takes a breath, plunges its bulb down through its own collar into the bowl, gulps till the
    level drops, comes up for air and shudders from the pegs up."""
    breath = window(t, 0.0, 0.24, 0.3, 0.42)
    dive = sst(0.34, 0.5, t) * (1 - ss(1.14, 1.24, t))
    gulp = sum(window(t, a, a + 0.08, a + 0.1, a + 0.2) for a in (0.56, 0.76, 0.96))
    pop = window(t, 1.16, 1.26, 1.34, 1.52)
    low = sst(0.56, 1.12, t) * (1 - sst(1.7, 2.15, t))
    e = lambda q: window(q, 1.4, 1.48, 1.8, 2.02)
    tw = lambda d: e(t - d) * math.sin(TAU * (t - d) / 0.14)
    eb.press(p, -0.9 * breath + 1.6 * dive + 0.5 * gulp - 1.0 * pop)
    scl(p, "body", 1 - 0.05 * breath + 0.05 * dive + 0.05 * gulp - 0.05 * pop, 1 + 0.07 * breath - 0.05 * dive - 0.06 * gulp + 0.10 * pop, 1 - 0.05 * breath + 0.05 * dive + 0.05 * gulp - 0.05 * pop)
    rot(p, "body", -7 * breath + 5 * dive - 6 * pop, 15 * tw(0.0), 0)
    scl(p, "liquid", 1, 1 - 0.34 * low, 1)
    rot(p, "liquid", 6 * gulp, -10 * tw(0.05), 0)
    eb.crane(p, 1.1 * breath + 1.7 * pop)
    pos(p, "neck", 0, -3.5 * dive - 0.6 * gulp, 0)
    rot(p, "head", -20 * breath + 16 * dive + 10 * gulp - 22 * pop, 24 * tw(0.07), 11 * tw(0.05))
    pos(p, "head", 0, -1.6 * dive, 0)
    eb.arms(p, 24 * breath - 26 * dive, 44 * breath - 4 * dive + 66 * pop + 30 * e(t) + 12 * tw(0.06), 24 * breath - 26 * dive, 44 * breath - 4 * dive + 66 * pop + 30 * e(t) - 12 * tw(0.06))
    eb.eyes(p, clamp(0.95 * dive + 0.9 * e(t)), 1.0 * pop)


# ---------------------------------------------------------------- the Overfull one
OF = of.idle(0.0)


def corks(p, up, tilt=0.0):
    of.cork(p, up, tilt)


def feet(p, lifts=(0, 0, 0), fwd=0.0):
    for n, k in zip(of.LEGS, lifts):
        of.leg(p, n, fwd, k)


def full_notice(p, t):
    """Somebody is there: it goes stiff, the cork starts out from under its palm, it slaps it home once, twice, and leans well
    away, one eye on them."""
    jump = window(t, 0.0, 0.08, 0.3, 0.44)
    pop = window(t, 0.06, 0.16, 0.4, 0.46) + 0.7 * window(t, 0.62, 0.74, 0.86, 0.92)
    slam = settle(t, 0.46, 1.0, 3.4, 6.0) * (1 - sst(0.8, 0.95, t)) + settle(t, 0.92, 1.0, 3.4, 4.5) * (1 - sst(1.6, 1.9, t))
    away = arrive(t, 1.0, 1.4, 0.1, 1.6, 5.0) * (1 - sst(2.05, 2.5, t))
    feet(p, (0, 0, 0))
    corks(p, 3.4 * pop + 0.8 * away, 12 * pop)
    of.strain(p, 0.7 * jump - 1.2 * slam + 0.4 * away)
    pos(p, "body", 0, 1.0 * jump - 1.3 * max(0.0, slam), 1.6 * away)
    rot(p, "body", -6 * jump + 4 * slam - 13 * away, 14 * away, 5 * away + 5 * settle(t, 0.95, 1.0, 2.0, 3.0) * fade(t, 2.6))
    of.slosh(p, 10 * slam + 8 * away, -6 * away + 7 * settle(t, 1.0, 1.0, 2.0, 2.5) * fade(t, 2.6))
    rot(p, "head", -9 * jump + 9 * slam, -20 * away, -9 * away)
    rot(p, "arm_down", -26 * jump - 20 * away, 0, -36 * jump - 20 * away)
    rot(p, "fore_down", -14 * jump, 30 * jump - 30 * away, 0)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 + 0.2 * jump - 0.8 * clamp(1.4 * window(t, 0.44, 0.48, 0.52, 0.6) + 1.4 * window(t, 0.9, 0.94, 1.0, 1.1)) - (0.6 * away if e == "eye_right" else 0), 1)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, -14 * jump + 12 * away, 0, s * 20 * jump)


def full_bow(p, t):
    """It bows as far as it dares. The cork slides. It stops where it is, bent over, and feels for it; then up in one go, the cork
    slammed in, and it stands quite still until it is sure."""
    bow = sst(0.18, 0.78, t) * (1 - sst(1.62, 1.82, t))
    slide = sst(0.6, 1.0, t) * (1 - ss(1.78, 1.86, t))
    grope = window(t, 1.02, 1.12, 1.5, 1.62) * math.sin(TAU * (t - 1.02) / 0.26)
    slam = settle(t, 1.86, 1.0, 3.2, 3.8) * fade(t, 3.2, 0.5)
    ant = window(t, 0.0, 0.14, 0.18, 0.34)
    feet(p)
    corks(p, 3.6 * slide + 0.8 * grope * slide, 15 * slide)
    rot(p, "fore_up", 0, 0, -10 * grope)
    of.strain(p, 0.3 * bow - 1.2 * slam)
    rot(p, "body", -7 * ant + 27 * bow - 5 * window(t, 1.72, 1.84, 1.9, 2.1), 0, 7 * settle(t, 1.9, 1.0, 1.9, 3.0) * fade(t, 3.2))
    pos(p, "body", 0, -0.6 * bow - 1.4 * max(0.0, slam), 1.4 * bow)
    of.slosh(p, -18 * sst(0.35, 0.95, t) * (1 - sst(1.7, 1.95, t)) + 9 * slam, -8 * settle(t, 1.95, 1.0, 1.9, 2.6) * fade(t, 3.2))
    rot(p, "head", -6 * ant + 17 * bow - 15 * window(t, 0.95, 1.05, 1.55, 1.7) + 10 * slam, 7 * grope, 5 * grope)
    rot(p, "arm_down", 34 * bow, 0, -30 * bow - 10 * ant)
    rot(p, "fore_down", -20 * bow, 20 * bow, 0)
    wide = window(t, 0.92, 1.0, 1.6, 1.74)
    calm = window(t, 2.2, 2.4, 2.7, 2.95)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 + 0.3 * wide - 0.85 * window(t, 0.4, 0.52, 0.8, 0.92) - 0.85 * window(t, 1.82, 1.86, 1.94, 2.04) - 0.8 * calm, 1)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, -22 * bow + 14 * slam, 0, s * 9 * slam)


def full_beg(p, t):
    """The fruit that would settle it: it leans to it with its free hand stretched out and shaking, treading from peg to peg,
    the cork jumping at every step."""
    reach = arrive(t, 0.16, 0.5, 0.1, 2.0, 5.0) * (1 - sst(2.2, 2.6, t))
    tread = window(t, 0.45, 0.65, 2.0, 2.3)
    ph = TAU * t / 0.42
    a, b = max(0.0, math.sin(ph)), max(0.0, -math.sin(ph))
    feet(p, (1.8 * tread * a, 1.8 * tread * b, 0))
    ant = window(t, 0.0, 0.12, 0.15, 0.28)
    sh = reach * math.sin(TAU * 11 * t)
    hop = tread * abs(math.cos(ph))
    corks(p, 2.4 * hop * reach, 5 * tread * math.sin(ph))
    of.strain(p, 0.6 * reach - 0.4 * hop)
    rot(p, "body", -8 * ant + 14 * reach, 9 * reach, 7 * tread * math.sin(ph))
    pos(p, "body", 0, -0.5 * hop, -1.6 * reach)
    of.slosh(p, -9 * reach, -8 * tread * math.sin(ph - 0.9))
    rot(p, "head", -6 * reach, 0, -7 * tread * math.sin(ph - 0.6))
    rot(p, "arm_down", -48 * reach, 0, -16 * reach + 2 * sh)
    rot(p, "elbow", 18 * reach, 0, 0)
    rot(p, "fore_down", 14 * reach + 3 * sh, -56 * reach + 3 * sh, 0)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 + 0.25 * reach, 1)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, -12 * reach, 0, s * 4 + 9 * tread * math.sin(ph - 1.2))


def full_sigh(p, t):
    """They have gone, and it did not burst: it lifts its own cork a finger's breadth, lets it whistle out, sinks into itself as it
    goes, and presses the cork back in."""
    hold = window(t, 0.0, 0.3, 0.42, 0.6)
    let = sst(0.45, 0.6, t) * (1 - sst(1.75, 1.95, t))
    sink = sst(0.55, 1.7, t) * (1 - sst(2.1, 2.9, t))
    flut = let * math.sin(TAU * 12 * t)
    push = settle(t, 1.95, 1.0, 2.6, 5.0) * fade(t, 3.0)
    feet(p)
    corks(p, 2.4 * let + 0.4 * flut, 9 * let + 3 * flut)
    of.strain(p, 1.0 * hold - 2.3 * sink - 0.5 * push)
    pos(p, "body", 0, 0.7 * hold - 2.2 * sink, 0)
    rot(p, "body", -5 * hold + 7 * sink, 0, 3 * sink * math.sin(TAU * t / 1.1))
    of.slosh(p, -4 * sink + 7 * push, 0)
    rot(p, "head", -12 * hold + 15 * sink, 0, -8 * sink)
    rot(p, "arm_down", 12 * sink, 0, 12 * sink)
    for e in ("eye_left", "eye_right"):
        scl(p, e, 1, 1 - 0.85 * clamp(window(t, 0.5, 0.75, 2.0, 2.4)), 1)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, 8 * sink, 0, s * -7 * sink)


# ---------------------------------------------------------------- the Ingestor
IG = dict(ig.REST)
IGL = ig.but(ig.REST, ig.CORNERS)


def lean_look(p, t):
    """It has somebody in its little eyes: it draws up, then all of it comes slowly over its front legs toward them, the brew
    running after; it narrows one eye and the other, blows through its lips, and rocks back."""
    tall = window(t, 0.0, 0.28, 0.36, 0.7)
    lean = sst(0.45, 1.1, t) * (1 - sst(2.35, 2.85, t))
    late = sst(0.65, 1.4, t) * (1 - sst(2.5, 3.0, t))
    look = lean * math.sin(TAU * (t - 1.0) / 1.5)
    blow = window(t, 1.98, 2.08, 2.26, 2.45)
    back = settle(t, 2.8, 1.0, 1.5, 3.2) * fade(t, 3.8, 0.5)
    ig.sac(p, -0.10 * tall + 0.04 * lean - 0.05 * blow + 0.03 * back, -7 * tall + 24 * lean + 5 * back, 9 * look, -20 * late + 7 * back, -10 * lean * math.sin(TAU * (t - 1.25) / 1.5), 1.6 * tall)
    rot(p, "body", 0, 8 * look, 0)
    pos(p, "body", 0, -2.2 * lean, -4.5 * lean + 1.5 * tall)
    for n, (x, z) in ig.LEGS.items():
        if z < 0:
            ig.column(p, n, -4.0 * lean, -3.0 * lean)
        else:
            ig.column(p, n, 3.0 * lean, -3.0 * lean, 8 * lean)
    ig.lips(p, 0.2 * tall - 0.12 * lean + 0.7 * blow, 20 * blow, t)
    ig.eyes(p, 0.0, 1.0 * tall)
    for side, w in (("right", window(t, 1.15, 1.25, 1.5, 1.62)), ("left", window(t, 1.6, 1.7, 1.95, 2.05))):
        scl(p, "eye_" + side, 1, 1 - 0.7 * w, 1)
        pos(p, "lid_" + side, 0, -1.7 * w, 0)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 26 * late, 0, s * (24 * tall + 14 * lean))
    rot(p, "bud_right", -26 * tall + 32 * late, 0, 12 * back)
    rot(p, "bud_left", -22 * tall + 28 * late, 0, -14 * back)
    ig.throb(p, 45 * tall - 30 * lean + 90 * blow)


def kneel_low(p, t):
    """Bowed to, it kneels: a breath, then its front goes down and down until its chin is on the ground, its lips part, the brew
    comes up to the brim; eyes shut; and it heaves itself up again, all of it wobbling."""
    tall = window(t, 0.0, 0.3, 0.38, 0.62)
    down = sst(0.42, 1.12, t) ** 1.2 * (1 - sst(2.25, 2.95, t))
    bump = settle(t, 1.1, 1.0, 2.6, 5.0) * (1 - sst(1.7, 2.0, t))
    late = sst(0.75, 1.45, t) * (1 - sst(2.5, 3.1, t))
    grunt = window(t, 2.2, 2.45, 2.6, 2.9)
    wob = settle(t, 2.95, 1.0, 1.7, 2.8) * fade(t, 4.0, 0.5)
    for n, (x, z) in ig.LEGS.items():  # its front legs give under it, its back ones push
        p[n], p[ig.FEET[n]] = {}, {}
        ig.column(p, n, *((-6.2 * down - 0.7 * bump, -2.0 * down) if z < 0 else (3.2 * down, -2.0 * down, 14 * down)))
    pos(p, "body", 0, -2.6 * down - 0.8 * bump, -4.0 * down)
    ig.sac(p, -0.08 * tall + 0.05 * max(0.0, bump) + 0.05 * grunt + 0.035 * wob, -7 * tall + 34 * down + 6 * bump, 4 * grunt * math.sin(TAU * t / 0.35), -17 * late + 9 * bump + 10 * wob, 5 * wob, 1.5 * tall)
    ig.lips(p, 0.55 * window(t, 1.0, 1.35, 2.1, 2.5), 12 * bump + 9 * wob, t)
    ig.eyes(p, 0.95 * window(t, 0.7, 1.0, 2.2, 2.5), 0.8 * tall)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 36 * late, 0, s * (20 * tall + 26 * bump + 12 * wob))
    rot(p, "bud_right", -20 * tall + 40 * late + 18 * wob, 0, 16 * wob)
    rot(p, "bud_left", -16 * tall + 36 * late + 16 * wob, 0, -18 * wob)
    ig.throb(p, 40 * tall - 40 * down + 50 * bump)


def gape(p, t):
    """Something it would grow: the whole of it tips at them with its mouth thrown wide, lips shivering, one foot stamping for it;
    nothing comes; it shuts with a smack and swallows air."""
    back = window(t, 0.0, 0.24, 0.3, 0.52)
    tip = arrive(t, 0.34, 0.8, 0.08, 1.6, 5.0) * (1 - sst(2.0, 2.2, t))
    shut = ss(1.98, 2.1, t)
    smack = settle(t, 2.1, 1.0, 2.6, 3.6) * fade(t, 3.2)
    lift = window(t, 0.98, 1.1, 1.14, 1.24) + window(t, 1.42, 1.54, 1.58, 1.68)
    hit = settle(t, 1.24, 1.0, 3.4, 6.0) * (1 - sst(1.5, 1.7, t)) + settle(t, 1.68, 1.0, 3.4, 6.0) * (1 - sst(1.95, 2.15, t))
    gulp = window(t, 2.12, 2.3, 2.4, 2.75)
    for n, (x, z) in ig.LEGS.items():
        p[n], p[ig.FEET[n]] = {}, {}
        up = 4.0 * lift if n == "leg_front_right" else 0.0
        ig.column(p, n, (-2.2 if z < 0 else 2.0) * tip, (-2.4 if z < 0 else -0.5) * tip + 0.0)
        pos(p, n, 0, up, 0)
    ig.sac(p, 0.04 * back - 0.05 * tip + 0.05 * hit + 0.09 * gulp + 0.03 * smack, -9 * back + 25 * tip, -5 * lift, -15 * tip + 6 * hit + 8 * smack, 4 * hit, 2.0 * tip - 2.5 * gulp)
    pos(p, "body", 0, -1.4 * tip, -3.2 * tip + 1.6 * back)
    pos(p, "mouth", 0, 2.4 * tip * (1 - shut) - 1.6 * gulp, 0)
    ig.lips(p, 1.15 * tip * (1 - shut) - 0.2 * gulp, 8 * tip * (1 - shut) + 10 * smack, t)
    ig.eyes(p, 0.9 * gulp, 0.9 * tip * (1 - shut))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -40 * tip * (1 - shut), 0, s * (30 * tip * (1 - shut) + 18 * smack + 10 * hit))
    rot(p, "bud_right", 18 * tip + 16 * hit + 12 * smack, 0, 14 * hit)
    rot(p, "bud_left", 16 * tip + 14 * hit + 14 * smack, 0, -14 * hit)
    ig.throb(p, 50 * tip * (1 - shut) + 30 * hit - 40 * gulp)


REAR_HIT = 1.4


def rear_stamp(p, t):
    """Somebody jumping about in front of it: it considers that, rocks back off both its front feet, hangs there, and comes down
    on them with all it weighs; it runs through the whole of it, round and round, until it dies away."""
    crouch = window(t, 0.0, 0.3, 0.36, 0.55)
    rear = sst(0.42, 0.85, t) * (1 - ss(1.26, REAR_HIT, t) ** 1.6)
    hit = settle(t, REAR_HIT, 1.0, 2.1, 2.1) * fade(t, 3.6, 0.7)
    late = settle(t, REAR_HIT + 0.12, 1.0, 2.1, 1.9) * fade(t, 3.6, 0.7)
    for n, (x, z) in ig.LEGS.items():
        p[n], p[ig.FEET[n]] = {}, {}
        if z < 0:
            paw = rear * math.sin(TAU * (t - 0.6) / 0.42 + (0 if x < 0 else math.pi)) * window(t, 0.75, 0.85, 1.15, 1.3)
            pos(p, n, 0, 12.5 * rear + 1.8 * paw, -1.0 * rear)
            rot(p, n, -20 * rear, 0, 0)
            rot(p, ig.FEET[n], 34 * rear, 0, 0)
        else:
            ig.column(p, n, -2.5 * rear, 2.6 * rear - 0.8 * crouch)
    ig.sac(p, 0.09 * crouch - 0.05 * rear + 0.17 * hit, 7 * crouch - 34 * rear + 5 * hit, 3 * late, 17 * rear - 9 * late, 7 * late, 2.2 * rear + 1.5 * hit)
    pos(p, "body", 0, 3.6 * rear - 1.8 * max(0.0, hit), 3.4 * rear - 1.0 * crouch)
    ig.lips(p, 0.4 * rear, 24 * abs(late), t)
    ig.eyes(p, 0.95 * window(t, REAR_HIT - 0.04, REAR_HIT + 0.02, REAR_HIT + 0.2, REAR_HIT + 0.45), 0.9 * rear)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -24 * rear, 0, s * (44 * rear - 30 * late))
    rot(p, "bud_right", -20 * rear + 34 * late, 0, 24 * late)
    rot(p, "bud_left", -16 * rear + 30 * late, 0, -26 * late)
    ig.throb(p, 40 * rear + 80 * hit)


def turn_down(p, t):
    """Not that: it bends to what is held out, its lids come down, its lips shut on it, and the whole of it turns away, slowly,
    and a little back the other way, and it blows."""
    bend = window(t, 0.0, 0.36, 0.5, 0.8)
    lids = sst(0.42, 0.6, t) * (1 - sst(1.95, 2.3, t))
    away = sst(0.6, 1.0, t) - 1.55 * sst(1.12, 1.55, t) + 0.55 * sst(1.8, 2.25, t)
    late = sst(0.72, 1.14, t) - 1.55 * sst(1.26, 1.7, t) + 0.55 * sst(1.92, 2.35, t)
    snort = window(t, 1.55, 1.63, 1.75, 1.95)
    ig.sac(p, 0.05 * bend - 0.05 * snort, 17 * bend - 6 * lids + 6 * snort, -7 * away, -13 * bend + 5 * lids, 9 * late)
    rot(p, "body", 0, 24 * away, 0)
    pos(p, "body", 0, -1.2 * bend, -2.6 * bend + 1.0 * lids)
    pos(p, "mouth", 0, -1.4 * lids + 1.8 * snort, 0)
    ig.lips(p, -0.14 * lids + 0.6 * snort, 16 * snort, t)
    ig.eyes(p, 0.62 * lids, 0.7 * bend)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -30 * bend, 0, s * (12 * bend - 14 * lids) + 12 * late)
    rot(p, "bud_right", 14 * bend - 12 * lids, 0, 16 * late)
    rot(p, "bud_left", 12 * bend - 12 * lids, 0, 16 * late)
    ig.throb(p, 20 * bend - 20 * lids + 40 * snort)


def call_over(p, t):
    """To an empty Brewer: it sits back, lifts its mouth and flutters its lips, twice, both arms thrown up with each."""
    back = arrive(t, 0.05, 0.4, 0.1, 1.8, 5.0) * (1 - sst(1.45, 1.85, t))
    a, b = window(t, 0.36, 0.48, 0.66, 0.84), window(t, 0.96, 1.08, 1.3, 1.5)
    call = a + 1.15 * b
    draw = window(t, 0.1, 0.28, 0.3, 0.42) + window(t, 0.8, 0.92, 0.94, 1.04)
    nod = window(t, 1.5, 1.72, 1.78, 2.05)
    ig.sac(p, 0.05 * draw - 0.07 * call, -13 * back - 4 * call + 11 * nod, 0, 10 * back - 7 * call, 0, 1.6 * call)
    pos(p, "body", 0, -0.8 * back, 1.6 * back)
    pos(p, "mouth", 0, 2.0 * call - 1.0 * draw, 0)
    ig.lips(p, -0.15 * draw + 0.75 * call, 20 * call, t)
    ig.eyes(p, 0.6 * call, 0.8 * window(t, 0.0, 0.1, 0.3, 0.4) + 0.8 * nod)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -20 * call, 0, s * (62 * call - 10 * draw))
    rot(p, "bud_right", -14 * back - 24 * call + 22 * nod, 0, 0)
    rot(p, "bud_left", -12 * back - 20 * call + 20 * nod, 0, 0)
    ig.throb(p, 90 * call - 30 * draw)


# ---------------------------------------------------------------- the Puffwisp
PW = pw.rest_pose(load("puffwisp")["animations"]["animation.puffwisp.idle"])
GI = pw.seat(pw.hang(0.0))
TB = pw.tb


def bell(p, k):
    """The sac squeezed tall (k above 0) or spread flat, its crown and hem with it."""
    scl(p, "sac", 1 - 0.75 * k, 1 + k, 1 - 0.75 * k)
    pos(p, "cap", 0, 6.3 * k, 0)
    scl(p, "frill", 1 - 0.8 * k, 1, 1 - 0.8 * k)
    for b in ["frill"]:
        pos(p, b, 0, -5.6 * k, 0)


def lit(p, k):
    scl(p, "heart", 1 + k, 1 + k, 1 + k)


def ring_round(p, t):
    """Round them once to see them from every side: laid over into the turn, a stroke, a stroke and a stroke, tendrils streaming
    out behind, then upright with a shudder."""
    on = sst(0.1, 0.5, t) * (1 - sst(2.7, 3.1, t))
    u = (t - 0.35) / 0.8
    o, q, st = pw.stroke(u) if 0 < u < 3 else (0, 0, 0)
    done = settle(t, 2.95, 1.0, 2.0, 4.0) * fade(t, 3.6)
    bell(p, 0.26 * q - 0.15 * o + 0.12 * done)
    rot(p, "body", 30 * on + 10 * st, 0, -34 * on + 12 * done)
    lit(p, 0.5 * q + 0.3 * on)
    pos(p, "root", 0, 1.6 * st - 0.8 * o, 0)
    for i in range(5):
        for j in range(3):
            v = u - 0.07 * (j + 1) - 0.015 * i
            oj, qj, sj = pw.stroke(v) if 0 < v < 3 else (0, 0, 0)
            lag = sst(0.15 + 0.08 * j, 0.6 + 0.08 * j, t) * (1 - sst(2.75 + 0.1 * j, 3.2 + 0.1 * j, t))
            x, z = pw.splay(i, (30, 4, -14)[j] * oj)
            rot(p, TB(i, j), x + (20, 9, 6)[j] * lag - 6 * sj + 5 * done, 0, z + (15, 9, 6)[j] * lag)


def crown_over(p, t):
    """Bowed to, it bows with all it has: rises a little, goes over until its crown is at them and its tendrils stand up in the
    air behind it, lets its heart show, and swings back down through the upright."""
    rise = window(t, 0.0, 0.32, 0.4, 0.7)
    a = sst(0.36, 1.0, t) * (1 - sst(1.7, 2.3, t))
    back = settle(t, 2.24, 1.0, 1.25, 2.6) * fade(t, 3.4, 0.5)
    glow = window(t, 0.95, 1.15, 1.5, 1.9)
    pos(p, "root", 0, 2.6 * rise - 3.0 * a, 1.0 * rise - 1.5 * a)
    rot(p, "body", -14 * rise + 138 * a - 26 * back, 0, 0)
    bell(p, 0.13 * rise - 0.10 * a + 0.05 * glow - 0.1 * back)
    lit(p, 1.0 * glow + 0.2 * rise)
    for i in range(5):
        for j in range(3):
            d = 0.10 * (j + 1) + 0.02 * i
            al = sst(0.36 + d, 1.05 + d, t) * (1 - sst(1.7 + d, 2.35 + d, t))
            b2 = settle(t, 2.26 + d, 1.0, 1.25, 2.6) * fade(t, 3.4, 0.4)
            x, z = pw.splay(i, (18, 10, 4)[j] * al)
            # gravity: they would hang, so they bend back down over the hem
            rot(p, TB(i, j), x - (6, 12, 12)[j] * al + (30, 16, 12)[j] * (a - al) + 22 * b2, 0, z)


def reach_gel(p, t):
    """Breath Gel: every tendril swings round toward it, the near ones as far as they go, the sac panting behind them."""
    draw = window(t, 0.0, 0.18, 0.22, 0.4)
    out = arrive(t, 0.24, 0.55, 0.12, 2.0, 5.0) * (1 - sst(2.15, 2.6, t))
    pant = window(t, 0.6, 0.8, 1.9, 2.2) * math.sin(TAU * t / 0.36)
    bell(p, 0.12 * draw - 0.05 * out + 0.09 * pant)
    pos(p, "root", 0, 0.8 * draw + 0.7 * pant, 1.6 * draw - 3.4 * out)
    rot(p, "body", 12 * draw - 32 * out, 0, 7 * out * math.sin(TAU * t / 1.4))
    lit(p, 0.35 * out + 0.25 * pant)
    pos(p, "heart", 0, 0.5 * out, -1.6 * out)
    for i in range(5):
        near = (1.0, 0.85, 0.45, 0.45, 0.85)[i]
        for j in range(3):
            q = sst(0.26 + 0.05 * j + 0.03 * i, 0.6 + 0.05 * j + 0.03 * i, t) * (1 - sst(2.1 + 0.05 * j, 2.55 + 0.05 * j, t))
            stir = math.sin(TAU * (t - 0.07 * j) / 0.45 - 1.1 * i)
            rot(p, TB(i, j), -(44, 18, 14)[j] * near * q + (8, 12, 16)[j] * stir * q * near + 14 * draw, 0, (4, 7, 9)[j] * math.cos(TAU * t / 0.5 - 1.3 * i) * q)


def huff(p, t):
    """Somebody bouncing about under it: it sucks itself in small, blows up to half again its size, tendrils sticking straight out,
    holds it, holds it, and lets go in one long raspberry of a wobble."""
    small = window(t, 0.0, 0.26, 0.34, 0.46)
    big = arrive(t, 0.36, 0.56, 0.16, 2.6, 6.0) * (1 - ss(1.3, 1.5, t))
    let = settle(t, 1.46, 1.0, 2.3, 2.3) * fade(t, 2.8, 0.5)
    sh = big * math.sin(TAU * 13 * t) * ss(0.8, 1.2, t)
    g = -0.2 * small + 0.36 * big + 0.02 * sh
    scl(p, "sac", 1 + g, 1 + 0.8 * g, 1 + g)
    pos(p, "cap", 0, 6.0 * 0.8 * g, 0)
    pos(p, "frill", 0, -4.6 * 0.8 * g, 0)
    bell(p, 0.17 * let)
    pos(p, "root", 0, -2.0 * small + 2.0 * big + 2.0 * settle(t, 1.44, 1.0, 1.1, 1.8) * fade(t, 2.8, 0.5), 0)
    rot(p, "body", 0, 0, 14 * let)
    lit(p, -0.3 * small + 0.8 * big)
    for i in range(5):
        for j in range(3):
            l2 = settle(t, 1.5 + 0.06 * j + 0.02 * i, 1.0, 2.3, 2.2) * fade(t, 2.8, 0.4)
            x, z = pw.splay(i, (-22, -26, -20)[j] * small + (72, 6, 4)[j] * big + 3 * sh + 26 * l2)
            rot(p, TB(i, j), x, 0, z)


def trail_after(p, t):
    """They go: it leans after them, its tendrils stretched the way they went, one stroke that way; then it hangs back, dims, and
    everything on it sinks."""
    lean = sst(0.1, 0.55, t) * (1 - sst(1.5, 1.95, t))
    u = (t - 0.3) / 1.1
    o, q, st = pw.stroke(u) if 0 < u < 1 else (0, 0, 0)
    sag = sst(1.6, 2.2, t) * (1 - sst(2.6, 3.2, t))
    bell(p, 0.24 * q - 0.13 * o - 0.17 * sag)
    pos(p, "root", 0, 1.2 * st - 3.0 * sag, 0)
    rot(p, "body", 40 * lean - 9 * sag, 0, 6 * sag)
    lit(p, 0.35 * lean - 0.35 * sag)
    pos(p, "heart", 0, -1.6 * sag, -1.0 * lean)
    for i in range(5):
        for j in range(3):
            l = sst(0.1 + 0.08 * j, 0.6 + 0.08 * j, t) * (1 - sst(1.4 + 0.1 * j, 1.95 + 0.1 * j, t))
            near = (1.0, 0.6, 0.0, 0.0, 0.6)[i]
            x, z = pw.splay(i, -(4, 8, 10)[j] * sag + 16 * o)
            rot(p, TB(i, j), x - (74, 14, 6)[j] * near * l + 16 * (1 - near) * l + 6 * near * l * math.sin(TAU * (t - 0.08 * j) / 0.6 - i), 0, z)


def giant_reach(p, t):
    """A giant has noticed: it tilts, slowly, and lets its tendrils down and forward one after another, like a hand held out to be
    looked at; a beat of light goes down them; it takes them back."""
    lean = sst(0.3, 1.7, t) * (1 - sst(3.7, 5.2, t))
    beat = window(t, 2.0, 2.4, 2.6, 3.6)
    scl(p, "sac", 1 + 0.05 * lean + 0.05 * beat, 1 - 0.05 * lean, 1 + 0.05 * lean + 0.05 * beat)
    rot(p, "body", -30 * lean, 0, 9 * lean * math.sin(TAU * t / 5.6))
    pos(p, "root", 0, -1.2 * lean, -2.0 * lean)
    lit(p, 0.9 * beat)
    pos(p, "heart", 0, 0, -1.4 * lean)
    for i in range(5):
        near = (1.0, 0.85, 0.5, 0.5, 0.85)[i]
        for j in range(3):
            d = 0.16 * j + (0.0, 0.2, 0.45, 0.6, 0.35)[i]
            q = sst(0.4 + d, 1.7 + d, t) * (1 - sst(3.5 + d, 4.8 + d, t))
            x, z = pw.splay(i, (18, 12, -6)[j] * q + 14 * window(t, 2.3 + 0.2 * j, 2.6 + 0.2 * j, 2.7 + 0.2 * j, 3.3 + 0.2 * j))
            rot(p, TB(i, j), x - (30, 14, -14)[j] * near * q, 0, z)


def giant_lower(p, t):
    """Bowed to by something so small: the whole height of it goes over, as slowly as a tree, crown to them, and stays, and comes up."""
    a = sst(0.7, 2.4, t) * (1 - sst(3.3, 5.0, t)) - 0.12 * settle(t, 4.9, 1.0, 0.55, 1.6) * fade(t, 6.4, 1.0)
    ant = window(t, 0.0, 0.7, 0.8, 1.5)
    scl(p, "sac", 1 - 0.05 * ant + 0.05 * a, 1 + 0.06 * ant - 0.05 * a, 1 - 0.05 * ant + 0.05 * a)
    rot(p, "body", -8 * ant + 62 * a, 0, 0)
    pos(p, "root", 0, 1.4 * ant - 2.6 * a, -1.5 * a)
    lit(p, 0.8 * window(t, 2.3, 2.7, 2.9, 3.8))
    for i in range(5):
        for j in range(3):
            d = 0.28 * (j + 1) + 0.05 * i
            al = sst(0.7 + d, 2.4 + d, t) * (1 - sst(3.3 + d, 5.0 + d, t))
            rot(p, TB(i, j), -(30, 16, 10)[j] * al + (22, 16, 12)[j] * (max(a, 0.0) - al), 0, 0)


def giant_draw_up(p, t):
    """Somebody glides past: it whips its tendrils up out of their way, slow as it is, swells, and lets them fall when they are by."""
    up = arrive(t, 0.1, 0.9, 0.08, 1.0, 3.0) * (1 - sst(2.3, 3.4, t))
    scl(p, "sac", 1 + 0.09 * up, 1 - 0.04 * up, 1 + 0.09 * up)
    pos(p, "root", 0, 1.8 * up, 0)
    rot(p, "body", 0, 0, 13 * up)
    lit(p, 0.5 * up)
    for i in range(5):
        for j in range(3):
            d = 0.10 * j + 0.05 * i
            q = sst(0.1 + d, 0.9 + d, t) * (1 - sst(2.2 + d, 3.3 + d, t))
            ring = settle(t, 3.3 + d, 1.0, 0.75, 1.5) * fade(t, 5.0, 0.8)
            x, z = pw.splay(i, (78, 26, 10)[j] * q - 13 * ring)
            rot(p, TB(i, j), x, 0, z)


# ---------------------------------------------------------------- the Void Mote
VM = {b: {ch: list(f(0.0)) for ch, f in chans.items()} for b, chans in vm.drift_parts().items()}


def frames(p, open_, tilt=0.0):
    """The lattice opened out by `open_` (below 0: closed up tight on the core)."""
    k = 1 + open_
    scl(p, "lattice", k, k, k)
    rot(p, "lattice", tilt, 0, 0)
    rot(p, "lattice_inner", 0.6 * tilt, 0, tilt)


def sparks(p, out, lift=0.0, turn=0.0):
    """The sparks flung `out` times as far from the core."""
    for i, s in enumerate(vm.SPARKS):
        k = 1 + out
        scl(p, s, k, k, k)
        rot(p, s, 0, turn * (1 - 0.18 * i), 0)
        pos(p, s, 0, lift * (1 - 0.3 * i), 0)


def flare_open(p, t):
    """Somebody comes: it goes in on itself to a point, and bursts open, frames wide, sparks thrown far out; and draws them slowly
    in again."""
    small = window(t, 0.0, 0.34, 0.42, 0.52)
    burst = arrive(t, 0.44, 0.6, 0.2, 2.2, 5.0) * (1 - sst(1.2, 2.3, t))
    frames(p, -0.45 * small + 0.95 * burst, 70 * burst)
    k = 1 - 0.55 * small + 0.55 * burst
    scl(p, "core", k, k, k)
    sparks(p, -0.4 * small + 1.1 * burst, 1.5 * burst, 150 * sst(0.44, 2.3, t))
    pos(p, "root", 0, -0.8 * small + 1.0 * burst, 0)
    rot(p, "trail", 60 * burst, 0, 0)


def dim_answer(p, t):
    """Bowed to, a light can only bow one way: it sinks and goes down almost to nothing, stays so, and comes up brighter than it
    was."""
    low = sst(0.1, 0.85, t) * (1 - sst(1.5, 1.8, t))
    high = arrive(t, 1.55, 1.86, 0.2, 1.8, 4.0) * (1 - sst(2.2, 3.0, t))
    k = (1 - 0.72 * low) * (1 + 0.6 * high)
    scl(p, "core", k, k, k)
    frames(p, -0.1 * low + 0.35 * high, 88 * low - 30 * high)
    pos(p, "root", 0, -2.4 * low + 1.8 * high, 0)
    sparks(p, -0.2 * low + 0.7 * high, -1.0 * low + 1.0 * high, 0)
    rot(p, "trail", -40 * low + 50 * high, 0, 0)


def shut_tight(p, t):
    """An empty bottle: every frame of it snaps shut round the core, the sparks go in after, and it shakes."""
    shut = arrive(t, 0.1, 0.22, 0.12, 3.0, 8.0) * (1 - sst(1.9, 2.5, t))
    start = window(t, 0.0, 0.07, 0.09, 0.17)
    sh = shut * math.sin(TAU * 11 * t) * (0.4 + 0.6 * window(t, 0.2, 0.5, 1.2, 1.9))
    frames(p, 0.4 * start - 0.42 * shut, 0)
    rot(p, "lattice", 45 * shut + 6 * sh, 0, 30 * shut)
    k = 1 + 0.3 * start - 0.45 * shut
    scl(p, "core", k, k, k)
    sparks(p, 0.5 * start - 0.4 * shut)
    pos(p, "root", 0.35 * sh, 0.8 * start - 0.6 * shut, 0.5 * shut)
    rot(p, "trail", -35 * shut, 0, 20 * sh)


def unfold_near(p, t):
    """Somebody who keeps still: before their face it opens, one frame and then the other laid flat, like something put on a table,
    the sparks standing round it, the bare core turning; and folds itself up again."""
    a = sst(0.9, 1.6, t) * (1 - sst(3.2, 3.9, t))
    b = sst(1.2, 1.9, t) * (1 - sst(2.9, 3.6, t))
    beat = sum(window(t, c, c + 0.16, c + 0.2, c + 0.5) for c in (1.9, 2.5))
    scl(p, "lattice", 1 + 0.75 * a, 1 + 0.75 * a, 1 + 0.75 * a)
    rot(p, "lattice", 86 * a, 0, 0)
    rot(p, "lattice_inner", 0, 0, 90 * b)
    k = 1 + 0.2 * b + 0.45 * beat
    scl(p, "core", k, k, k)
    sparks(p, 0.7 * b + 0.25 * beat, 1.2 * b, 90 * sst(0.9, 3.9, t))
    pos(p, "root", 0, 0.8 * a, 0)
    rot(p, "trail", 30 * a, 0, 0)


def brewer(rest, L, fn, **k):
    return shot("end_brewer", rest, L, fn, drop=("clump",), **k)


CLIPS = {
    "end_brewer": lambda: {
        "pretend": brewer(EB, 4.0, pretend), "show_bowl": brewer(EB, 3.0, show_bowl), "tip_bow": brewer(EB, 3.2, tip_bow),
        "beg_sniff": brewer(EB, 2.8, beg_sniff), "look_after": brewer(EB, 3.4, look_after), "offer_clump": brewer(EB, 2.8, offer_clump),
        "answer_call": brewer(EB, 1.4, answer_call, fps=40), "pick_plant": brewer(EB, 2.2, pick_plant, fps=40), "drink_up": brewer(EB, 2.2, drink_up, fps=40)},
    "overfull": lambda: {n: shot("overfull", OF, L, fn) for n, L, fn in (
        ("full_notice", 2.6, full_notice), ("full_bow", 3.2, full_bow), ("full_beg", 2.7, full_beg), ("full_sigh", 3.0, full_sigh))},
    "ingestor": lambda: {n: shot("ingestor", r, L, fn) for n, r, L, fn in (
        ("lean_look", IGL, 3.8, lean_look), ("kneel_low", IGL, 4.0, kneel_low), ("gape", IG, 3.2, gape), ("rear_stamp", IG, 3.6, rear_stamp),
        ("turn_down", IG, 2.4, turn_down), ("call_over", IG, 2.1, call_over))},
    "puffwisp": lambda: {**{n: shot("puffwisp", PW, L, fn) for n, L, fn in (
        ("ring_round", 3.6, ring_round), ("crown_over", 3.4, crown_over), ("reach_gel", 2.7, reach_gel), ("huff", 2.8, huff), ("trail_after", 3.3, trail_after))},
        **{n: shot("puffwisp", GI, L, fn, main="giant_idle", fps=20, ease=0.3) for n, L, fn in (
            ("giant_reach", 5.6, giant_reach), ("giant_lower", 6.4, giant_lower), ("giant_draw_up", 5.0, giant_draw_up))}},
    "void_mote": lambda: {n: shot("void_mote", VM, L, fn, main="drift") for n, L, fn in (
        ("flare_open", 2.4, flare_open), ("dim_answer", 3.1, dim_answer), ("shut_tight", 2.6, shut_tight), ("unfold_near", 4.0, unfold_near))},
}


if __name__ == "__main__":
    for m in sys.argv[1:] or CLIPS:
        write(m, CLIPS[m]())
