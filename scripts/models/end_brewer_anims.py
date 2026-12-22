#!/usr/bin/env python3
"""The End Brewer's clips (a living brewing stand the First tend: a bowl of brew on three peg legs, a bulb head on a
neck, two stubby arms, clumps of crystallised brew hanging under it when it is ready). Every clip is written here; the
earlier stand-in clips (hand-written JSON with no script) are replaced deliberately.

Personality: a fussy, proud little cook. It waddles: three pegs stepping in turn, the bowl lurching toward each leg as
it lifts and being caught as it lands, the brew sloshing a beat behind the bowl and the bulb head bobbing a beat behind
that. Its feet are planted while they bear weight. It fusses over its brew (stirring, shaking it up, tasting), shows
off when calmed, and settles down on its pegs to simmer.

Its eyes are bones of their own (scripts/models/end_brewer_touchup.py makes them; run that first on a fresh model).

Usage: python3 scripts/models/end_brewer_anims.py
"""
import math

import numpy as np

from animcheck import Rig
from animlib import write
from posekit import TAU, arrive, check_loop, clamp, clip, merge, pos, rot, scl, settle, ss, sst, wave, window

M = "end_brewer"
PEG = 4.6  # leg pivot height over the ground (each leg is one straight peg)
LEGS = {"leg_front_right": (-2.24, -1.76), "leg_front_left": (2.24, -1.76), "leg_back": (0.0, 2.56)}  # geo x, z
CLUMPS = ("clump_1", "clump_2", "clump_3")
BUBBLES = (("bubble_1", 0.0), ("bubble_2", 0.27), ("bubble_3", 0.55), ("bubble_4", 0.78))


def leg(p, name, fwd, lift=0.0, side=0.0):
    """A peg whose foot is `fwd` px ahead of (and `side` px out from) its rest spot and `lift` px off the ground: the peg
    leans about its top and slides down its socket by what the lean raises the foot, so a grounded foot stays on the
    ground."""
    a = math.asin(clamp(fwd / PEG, -0.95, 0.95))
    b = math.asin(clamp(side / PEG, -0.95, 0.95))
    rot(p, name, -math.degrees(a), 0, math.degrees(b))
    pos(p, name, 0, -PEG * (1 - math.cos(a) * math.cos(b)) + lift, 0)


def lean_to(p, bone, dx, dz, k):
    """Tips a centred bone toward the geo direction (dx, dz) by k degrees."""
    d = math.hypot(dx, dz) or 1.0
    rot(p, bone, -k * dz / d, 0, k * dx / d)


def hide_clumps(p):
    for c in CLUMPS:
        scl(p, c, 0.01, 0.01, 0.01)


def bubbles(p, t, L, rate=1.0, height=2.6, wobble=0.3):
    """Bubbles rising through the brew and popping at the top, each on its own phase; `rate` rises per second, rounded
    so the loop closes."""
    n = max(1, round(rate * L))
    for name, ph in BUBBLES:
        u = (t / L * n + ph) % 1.0
        pos(p, name, wobble * math.sin(TAU * u * 2 + ph * 7), height * u, 0)
        s = 0.6 + 0.4 * u if u < 0.85 else (1.0 - (u - 0.85) / 0.15) * 1.0
        s = max(0.05, s)
        scl(p, name, s, s, s)


def brew(p, t, L, slosh_x=0.0, slosh_z=0.0, swell=0.0):
    """The brew in the bowl: tipped by slosh (degrees) and swelling by `swell` (a fraction)."""
    rot(p, "liquid", slosh_x, 0, slosh_z)
    scl(p, "liquid", 1 + 0.5 * swell, 1 + swell, 1 + 0.5 * swell)


def planted(p):
    for name in LEGS:
        leg(p, name, 0.0)


# ---------------------------------------------------------------- standing
IL = 8.0


def rest(t, L, bub=1.0):
    """Its simmer: the bowl rocks over from peg to peg and bounces softly on each breath of the brew, the brew tips the
    other way a beat late, the bulb bobs and peers about on its stretching neck, the arms fidget at the rim."""
    p = {}
    planted(p)
    hide_clumps(p)
    n = max(1, round(L / 4.0))  # a 4 s rhythm whatever the clip's length, so a variation takes over in step
    rock = math.sin(TAU * t * n / L)
    rock2 = math.sin(TAU * t * n / L * 2 + 0.6)
    breath = math.sin(TAU * t * n / L * 2)
    rot(p, "body", 1.8 * rock2, 3.0 * math.sin(TAU * t * n / L - 0.5), 4.2 * rock)
    pos(p, "body", 0, 0.32 * (1 + breath), 0)
    scl(p, "body", 1 - 0.018 * breath, 1 + 0.03 * breath, 1 - 0.018 * breath)
    brew(p, t, L, -3.0 * rock2, -5.0 * math.sin(TAU * t * n / L - 0.6), 0.05 * breath)
    rot(p, "neck", -2 + 3 * math.sin(TAU * t * n / L * 2 - 0.5), 0, -4.5 * math.sin(TAU * t * n / L - 0.4))
    pos(p, "neck", 0, 0.35 * math.sin(TAU * t * n / L * 2 - 0.7), 0)
    rot(p, "head", -3 + 6 * math.sin(TAU * t * n / L * 2 - 1.1), 17 * math.sin(TAU * t * n / L - 1.0), -6 * math.sin(TAU * t * n / L - 0.8))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 13 * math.sin(TAU * t * n / L * 2 + (0 if s > 0 else 1.3)), 0, s * (9 + 8 * math.sin(TAU * t * n / L * 2 + 0.4)))
    bubbles(p, t, L, bub)
    return p


def idle(t):
    return rest(t, 4.0)


def idle_look(t):
    """Something catches its interest: the neck stretches up and out, the bulb tilts like a listening bird's, a second
    look the other way with a quicker double-take, back down."""
    p = rest(t, IL)
    e = sst(0.6, 1.4, t) * (1 - sst(6.4, 7.4, t))
    pos(p, "neck", 0, 0.9 * e, -0.4 * e)
    look = arrive(t, 1.0, 1.8, 0.15) * 45 - arrive(t, 3.6, 4.1, 0.25) * 85 + arrive(t, 5.6, 6.3, 0.1) * 40
    rot(p, "head", -6 * e, look, 14 * e * math.sin(TAU * (t - 1.0) / 5.0))
    rot(p, "neck", 0, 0.3 * look, 0)
    rot(p, "body", -2 * e, 0.15 * look, 0)
    rot(p, "arm_right", 0, 0, 8 * window(t, 3.6, 3.9, 4.4, 5.0))
    return p


def idle_stir(t):
    """It stirs its own brew: the right arm reaches into the bowl and works round in circles, the brew swirling after it
    and churning up bubbles; it bends its bulb to watch; a final flick of the arm."""
    p = rest(t, IL, 2.0)  # busier bubbles while it stirs
    e = sst(0.6, 1.4, t) * (1 - sst(6.0, 6.8, t))
    c = TAU * clamp((t - 1.2) / 4.8) * 4  # four turns
    rot(p, "arm_right", -40 * e + 14 * e * math.sin(c), 0, -55 * e + 12 * e * math.cos(c))
    swirl = 50 * e * math.sin(c - 0.6)
    rot(p, "liquid", 4 * e * math.cos(c - 0.6), swirl, 4 * e * math.sin(c - 0.6))
    rot(p, "head", 22 * e, -10 * e, 6 * e)
    rot(p, "neck", 10 * e, 0, 0)
    rot(p, "body", 3 * e, 0, -4 * e)
    rot(p, "arm_left", 0, 0, -10 * e)
    flick = settle(t, 6.0, 1.0, 3.0, 5.0)
    rot(p, "arm_right", 0, 0, 20 * flick)
    return p


def idle_bubble(t):
    """A burble: the brew swells and a rush of bubbles boils up; the whole bowl squashes and hops off its pegs, its bulb
    popping up in surprise; it lands, wobbles, and settles."""
    p = rest(t, IL)
    swell = sst(1.6, 2.6, t) * (1 - sst(3.0, 3.3, t))
    squash = window(t, 2.6, 2.9, 2.95, 3.05)
    hop = math.sin(math.pi * clamp((t - 3.05) / 0.3)) if 3.05 < t < 3.35 else 0.0
    land = settle(t, 3.35, 1.0, 2.8, 4.0)
    pos(p, "root", 0, 2.0 * hop, 0)
    pos(p, "body", 0, -0.6 * squash - 0.4 * land, 0)
    scl(p, "body", 1 + 0.08 * squash + 0.05 * land, 1 - 0.1 * squash - 0.06 * land + 0.06 * hop, 1 + 0.08 * squash + 0.05 * land)
    brew(p, t, IL, 0, 0, 0.12 * swell)
    rot(p, "liquid", 6 * land, 0, 0)
    pos(p, "neck", 0, 1.0 * (hop + 0.5 * swell) - 0.5 * squash, 0)
    rot(p, "head", -14 * hop + 10 * land, 0, 8 * land)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (30 * hop + 12 * swell))
    for name, (x, z) in LEGS.items():  # the pegs dangle as it leaves the ground
        rot(p, name, 8 * hop * (1 if z > 0 else -1), 0, -6 * hop * (1 if x > 0 else -1 if x < 0 else 0))
    for name, ph in BUBBLES:
        pos(p, name, 0, 1.6 * swell * (0.5 + ph), 0)
    return p


def idle_shake(t):
    """It shakes itself like a wet dog, from the bowl out: the body twists back and forth, the brew slops a beat late,
    the bulb whips a beat later still; it ends with a shudder and a pleased little settle."""
    p = rest(t, IL)
    e = window(t, 2.0, 2.3, 3.6, 4.4)

    def tw(dt):
        tt = t - dt
        ee = window(tt, 2.0, 2.3, 3.6, 4.4)
        return ee * math.sin(TAU * tt / 0.28)
    rot(p, "body", 0, 14 * tw(0.0), 3 * tw(0.0))
    rot(p, "liquid", 0, -10 * tw(0.07), -6 * tw(0.07))
    rot(p, "neck", 0, 12 * tw(0.08), 0)
    rot(p, "head", 0, 22 * tw(0.14), 10 * tw(0.12))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, s * (25 * e + 14 * tw(0.1)))
    sh = settle(t, 4.4, 1.0, 5.0, 4.0)
    scl(p, "body", 1 + 0.03 * sh, 1 - 0.03 * sh, 1 + 0.03 * sh)
    rot(p, "head", -6 * window(t, 4.5, 4.9, 5.6, 6.4), 0, 8 * window(t, 4.5, 4.9, 5.6, 6.4))
    return p


def idle_settle(t):
    """It settles down to simmer: the pegs splay out and it sinks on them until the bowl nearly sits on the ground, the
    bulb drooping contentedly, the brew breathing slow; then it pushes itself back up with a little wobble of effort."""
    p = rest(t, IL)
    d = sst(0.8, 2.4, t) * (1 - sst(6.0, 7.0, t))
    h = 1.8 * d  # how far the bowl (and the tops of the pegs) sink
    a = math.degrees(math.acos((PEG - h) / PEG))  # the lean that keeps a sunk peg's foot on the ground
    for name, (x, z) in LEGS.items():
        dist = math.hypot(x, z)
        p[name]["rotation"] = [a * z / dist, 0, -a * x / dist]  # each foot slides straight out from under the bowl
        p[name]["position"] = [0, -h, 0]
    pos(p, "body", 0, -h, 0)
    rot(p, "head", 14 * d, 0, 6 * d)
    rot(p, "neck", 6 * d, 0, 0)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 0, 0, -s * 4 * d)
    effort = window(t, 6.0, 6.3, 6.7, 7.0)
    rot(p, "body", 0, 0, 3 * effort * math.sin(TAU * t / 0.3))
    rot(p, "head", -6 * effort, 0, 0)
    return p


# ---------------------------------------------------------------- locomotion
def foot(u, step, duty, lift):
    """One peg over a cycle (u = 0 it sets down): (fwd, lift). On the ground it slides back from +step/2 to -step/2
    (planted), then it is lifted and swung forward."""
    u %= 1.0
    if u < duty:
        return step / 2 - step * u / duty, 0.0
    v = (u - duty) / (1 - duty)
    e = v * v * (3 - 2 * v)
    return -step / 2 + step * e, lift * math.sin(math.pi * v)


def waddle(t, T, step, duty, lift, k):
    """Its waddle: the pegs step in turn (back, front right, front left), the bowl lurching toward each peg as it lifts
    and dipping as it lands, the brew and the bulb following late."""
    p = {}
    hide_clumps(p)
    phases = {"leg_back": 0.0, "leg_front_right": 1 / 3, "leg_front_left": 2 / 3}

    def lurch(tt):
        u = tt / T
        lx = lz = dip = 0.0
        for name, ph in phases.items():
            uu = (u - ph) % 1.0
            x, z = LEGS[name]
            if uu >= duty:
                w = math.sin(math.pi * (uu - duty) / (1 - duty))
                lx += x * w
                lz += z * w
            dip += math.exp(-(((uu + 0.5) % 1.0 - 0.5) - 0.04) ** 2 / 0.002)  # just after it lands
        return lx, lz, dip

    u = t / T
    for name, ph in phases.items():
        f, l = foot(u - ph, step, duty, lift)
        leg(p, name, f, l)
    lx, lz, dip = lurch(t)
    d = math.hypot(lx, lz)
    if d > 1e-6:
        lean_to(p, "body", lx, lz, k["lurch"] * d / 2.6)
    rot(p, "body", k["lean"], 0, 0)
    pos(p, "body", 0, -k["dip"] * dip + k["rise"], 0)
    # the brew sloshes the other way a beat late; the bulb nods and sways later still
    lx2, lz2, dip2 = lurch(t - 0.06 * T / 0.6)
    lx3, lz3, dip3 = lurch(t - 0.12 * T / 0.6)
    if math.hypot(lx2, lz2) > 1e-6:
        lean_to(p, "liquid", lx2, lz2, -k["slosh"] * math.hypot(lx2, lz2) / 2.6)
    if math.hypot(lx3, lz3) > 1e-6:
        lean_to(p, "head", lx3, lz3, -k["nod"] * math.hypot(lx3, lz3) / 2.6)
    rot(p, "head", -k["lean"] * 0.8 + k["bob"] * dip3, 0, 0)
    pos(p, "neck", 0, -0.25 * dip2, 0)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, k["arm_x"] * math.sin(TAU * u * 3 + (0 if s > 0 else math.pi)), 0, s * (k["arm_z"] + 6 * dip2))
    bubbles(p, t, T, k["bubbles"], wobble=0.5)
    return p


WALK = dict(T=0.66, step=4.2, duty=0.66, lift=1.8)
FLEE = dict(T=0.36, step=6.0, duty=0.5, lift=1.8)
_K_WALK = {"lurch": 10.0, "lean": 2.5, "dip": 0.6, "rise": 0.35, "slosh": 11, "nod": 11, "bob": 13, "arm_x": 18, "arm_z": 14, "bubbles": 1 / 0.66}
_K_FLEE = {"lurch": 12.0, "lean": 11.0, "dip": 0.9, "rise": 0.7, "slosh": 15, "nod": 13, "bob": 18, "arm_x": 34, "arm_z": 50, "bubbles": 2 / 0.36}


def nominal(g):
    """Blocks a second at which the planted pegs keep pace with the ground."""
    return g["step"] / (g["duty"] * g["T"]) / 16.0


def walk(t):
    return waddle(t, WALK["T"], WALK["step"], WALK["duty"], WALK["lift"], _K_WALK)


def flee(t):
    """A feral one running: the waddle at a scurry, tipped forward, arms flung up and back, the bulb pulled low."""
    p = waddle(t, FLEE["T"], FLEE["step"], FLEE["duty"], FLEE["lift"], _K_FLEE)
    rot(p, "arm_right", 30, 0, 0)
    rot(p, "arm_left", 30, 0, 0)
    pos(p, "neck", 0, -0.4, 0.3)
    return p


# ---------------------------------------------------------------- states and one-shots
def brewing(t):
    """Brewing (a 2 s loop): hard at work. The brew churns and swells in pulses, bubbles boil up fast, the bowl trembles
    on planted pegs, the arms work like a cook's over a pot and the bulb nods to the rhythm."""
    L = 2.0
    p = {}
    planted(p)
    hide_clumps(p)
    pulse = 0.5 + 0.5 * math.sin(TAU * t / (L / 2))
    trem = math.sin(TAU * t / (L / 8)) * 0.6 + math.sin(TAU * t / (L / 5) + 1) * 0.4
    rot(p, "body", 1.8 * trem, 4 * math.sin(TAU * t / L + 0.5), 5.0 * math.sin(TAU * t / L))
    pos(p, "body", 0, 0.7 * pulse, 0)
    scl(p, "body", 1.03 - 0.06 * pulse, 0.95 + 0.1 * pulse, 1.03 - 0.06 * pulse)
    brew(p, t, L, 6 * math.sin(TAU * t / (L / 2) - 0.6), 8 * math.sin(TAU * t / L - 0.6), 0.06 * pulse)
    rot(p, "liquid", 0, 20 * math.sin(TAU * t / L), 0)
    rot(p, "neck", -3, 0, 0)
    rot(p, "head", -6 + 14 * math.sin(TAU * t / (L / 2) - 1.0), 16 * math.sin(TAU * t / L - 0.4), 4 * math.sin(TAU * t / L - 0.8))
    pos(p, "head", 0, 0.3 * pulse, 0)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        ph = TAU * t / (L / 2) + (0 if s > 0 else math.pi)
        rot(p, arm, -24 + 34 * math.sin(ph), 0, s * (24 + 18 * math.cos(ph)))
    bubbles(p, t, L, 3.0, height=3.0, wobble=0.5)
    return p


def ready(t):
    """Ready (a 3 s loop): its clumps hang heavy under the bowl and it is proud of them. It stands tall, chest out, the
    bulb high and turning to show itself off, arms held out; the clumps swing gently, each on its own."""
    L = 3.0
    p = {}
    planted(p)
    sway = math.sin(TAU * t / L)
    rot(p, "body", -2 + 1.5 * math.sin(TAU * t / L * 2), 8 * math.sin(TAU * t / L - 0.3), 4.5 * sway)
    pos(p, "body", 0, 0.45 + 0.35 * math.sin(TAU * t / L * 2 - 0.4), 0)
    pos(p, "neck", 0, 0.6, 0)
    rot(p, "head", -10 + 2 * math.sin(TAU * t / L * 2), 16 * math.sin(TAU * t / L - 0.5), 6 * math.sin(TAU * t / L - 0.9))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -6 + 8 * math.sin(TAU * t / L * 2), 0, s * (28 + 11 * math.sin(TAU * t / L + s)))
    for i, c in enumerate(CLUMPS):
        rot(p, c, 13 * math.sin(TAU * t / L + i * 2.1), 0, 15 * math.sin(TAU * t / L + i * 2.1 + 1.2))
        sq = 0.05 * math.sin(TAU * t / L * 2 + i)
        scl(p, c, 1 - 0.5 * sq, 1 + sq, 1 - 0.5 * sq)
    brew(p, t, L, 0, 1.2 * math.sin(TAU * t / L - 0.6), 0.0)
    bubbles(p, t, L, 2 / 3)
    return p


def feed(t):
    """Fed an ingredient: it leans in and bows its bulb to take it, a gulp swells down the neck into the brew, the brew
    swirls and flushes up, and a delighted shiver runs out to its arms."""
    p = {}
    take = window(t, 0.0, 0.3, 0.4, 0.6)
    gulp = window(t, 0.45, 0.55, 0.6, 0.8)
    swirl = sst(0.6, 0.9, t) * (1 - sst(1.0, 1.4, t))
    shiver = settle(t, 0.85, 1.0, 7.0, 6.0)
    rot(p, "body", 6 * take - 3 * swirl, 0, 2 * shiver)
    rot(p, "neck", 18 * take, 0, 0)
    rot(p, "head", 26 * take - 8 * swirl, 0, 6 * shiver)
    scl(p, "neck", 1 + 0.2 * gulp, 1, 1 + 0.2 * gulp)
    rot(p, "liquid", 0, 60 * swirl, 0)
    scl(p, "liquid", 1, 1 + 0.08 * swirl, 1)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -10 * take, 0, s * (12 * swirl + 14 * shiver))
    return p


def take_clump(t):
    """A clump is plucked from under it: it jolts up on its pegs, the bulb whips round to look, the clump shrinks away;
    a sulky settle."""
    p = {}
    jolt = settle(t, 0.05, 1.0, 2.5, 5.0)
    rot(p, "body", -6 * jolt, 0, 4 * jolt)
    pos(p, "body", 0, 0.6 * max(0.0, jolt), 0)
    look = arrive(t, 0.1, 0.35, 0.2) * (1 - sst(0.6, 1.0, t))
    rot(p, "head", 18 * look, -30 * look, 0)
    s = max(0.01, 1 - sst(0.1, 0.5, t))
    scl(p, "clump_1", s, s, s)
    rot(p, "arm_right", -20 * look, 0, -20 * look)
    return p


def demonstrate(t):
    """Calmed, it shows off its bulb (a 1.6 s loop): a prancing step in place, each peg lifting in turn, the bulb raised
    and turned to catch the light, arms up and swaying."""
    L = 1.6
    p = {}
    hide_clumps(p)
    for name, ph in (("leg_back", 0.0), ("leg_front_right", 1 / 3), ("leg_front_left", 2 / 3)):
        uu = (t / L - ph) % 1.0
        lift = 1.6 * math.sin(math.pi * uu / 0.3) if uu < 0.3 else 0.0
        leg(p, name, 0.0, lift)
    pos(p, "body", 0, 0.3 + 0.25 * math.sin(TAU * t / L * 3), 0)
    rot(p, "body", 0, 18 * math.sin(TAU * t / L), 3 * math.sin(TAU * t / L * 3))
    pos(p, "neck", 0, 0.8, 0)
    rot(p, "head", -14, 30 * math.sin(TAU * t / L - 0.7), 10 * math.sin(TAU * t / L * 2))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -30 + 10 * math.sin(TAU * t / L * 3 + s), 0, s * 40)
    bubbles(p, t, L, 2 / 1.6)
    return p


def hurt(t):
    """Hit: the bowl jolts away and slops, the bulb snaps back and wobbles back into place. The arms are
    left alone: fleeing and brewing hold them, and this plays over both."""
    p = {}
    h = settle(t, 0.0, 1.0, 2.6, 6.0)
    hop = math.sin(math.pi * clamp(t / 0.24)) if t < 0.24 else 0.0
    squash = settle(t, 0.22, 1.0, 3.0, 9.0)
    pos(p, "root", 0, 2.2 * hop, 0)
    scl(p, "body", 1 + 0.1 * squash - 0.05 * hop, 1 - 0.16 * squash + 0.08 * hop, 1 + 0.1 * squash - 0.05 * hop)
    rot(p, "body", -16 * h, 0, 12 * h)
    rot(p, "liquid", 18 * settle(t, 0.05, 1.0, 2.6, 5.0), 0, 0)
    rot(p, "head", -34 * settle(t, 0.04, 1.0, 2.2, 5.0), 0, 18 * h)
    for c in CLUMPS:
        rot(p, c, 10 * settle(t, 0.08, 1.0, 2.5, 5.0), 0, 0)
    return p


def death(t):
    """Death (held): its pegs falter one after another, the bowl tips over onto its side, the brew spills out and
    drains away, the bubbles stop, the bulb droops to the ground."""
    p = {}
    hide_clumps(p)
    k1, k2 = sst(0.2, 0.6, t), sst(0.5, 0.9, t)
    tip = arrive(t, 0.7, 1.15, 0.08, 2.0, 6.0)
    leg(p, "leg_front_left", 0.0, 0.0)
    leg(p, "leg_front_right", 0.0, 0.0)
    leg(p, "leg_back", 0.0, 0.0)
    rot(p, "leg_front_left", -15 * k1, 0, 35 * k1)
    rot(p, "leg_back", 30 * k2, 0, 0)
    rot(p, "root", 0, 0, 78 * tip)
    pos(p, "root", -1.5 * tip, -0.8 * k1, 0)
    rot(p, "body", 4 * k1, 0, 6 * k1)
    spill = sst(1.0, 1.8, t)
    pos(p, "liquid", 0, -2.0 * spill, 0)
    scl(p, "liquid", 1 + 0.2 * spill, max(0.05, 1 - 0.9 * spill), 1 + 0.2 * spill)
    for name, _ in BUBBLES:
        scl(p, name, 0.01, 0.01, 0.01)
    rot(p, "neck", 20 * sst(0.9, 1.5, t), 0, -20 * sst(0.9, 1.5, t))
    rot(p, "head", 30 * sst(1.0, 1.7, t), 0, -10 * sst(1.0, 1.7, t))
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, 20 * k2, 0, s * -10 * k2)
    return p


# ---------------------------------------------------------------- moods
# Every one-shot is the main idle's first pose plus a gesture that starts and ends at nothing, so it hands back cleanly.
RIG = Rig(M)
REST = idle(0.0)
SIT = 3.6  # how far the bowl sinks to sit on the ground
FLAT = 74.0  # how far the pegs splay for that
DL = 4.0
CORNERS = {n: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1.0]
                        for c in RIG.bones[n]["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T for n in LEGS}


def eyes(p, shut=0.0, wide=0.0):
    for e in ("eye_right", "eye_left"):
        scl(p, e, 1 + 0.15 * wide + 0.1 * shut, (1 - 0.88 * shut) * (1 + 0.3 * wide), 1)


def splay(p, name, k):
    """A peg slid out from under the bowl by k (0 standing, 1 flat out), its lowest corner always on the ground."""
    x, z = LEGS[name]
    d, a = math.hypot(x, z), FLAT * k
    r = [a * z / d, 0, -a * x / d]
    low = (RIG.local(name, r) @ CORNERS[name])[1].min() - (RIG.local(name) @ CORNERS[name])[1].min()
    p[name] = {"rotation": r, "position": [0, -low, 0]}


def sit(p, k, legs=None):
    for n in LEGS:
        splay(p, n, k if legs is None else legs[n])
    pos(p, "body", 0, -SIT * k, 0)


def but(p, names):
    return {b: c for b, c in p.items() if b not in names}


def arms(p, x=0.0, up=0.0, xl=None, upl=None):
    """Both arms: swung back by x and lifted out to the side by `up` degrees (xl, upl: the left one's, if not the same)."""
    rot(p, "arm_right", x, 0, up)
    rot(p, "arm_left", x if xl is None else xl, 0, -(up if upl is None else upl))


def asleep(t, L=DL):
    p = {}
    hide_clumps(p)
    nod = math.sin(TAU * t / L)
    late = math.sin(TAU * t / L - 0.8)
    rot(p, "body", 2 + 1.2 * late, 0, 2.6 * math.sin(TAU * t / L - 0.3))
    pos(p, "neck", 0, -0.7 + 0.25 * late, -0.2)
    rot(p, "neck", 12 + 4 * nod, 0, 5)
    rot(p, "head", 20 + 8 * late, 8, 9 + 3 * math.sin(TAU * t / L - 1.5))
    brew(p, t, L, 2.2 * math.sin(TAU * t / L - 1.1), -3.4 * math.sin(TAU * t / L - 0.9), 0.03 * nod)
    arms(p, 6 + 4 * late, 6 + 4 * nod, 10 + 4 * nod, 3 + 4 * late)
    bubbles(p, t, L, 0.5, height=2.2, wobble=0.5)
    eyes(p, 1.0)
    return p


def doze(t):
    """Asleep: sat on the ground with its three pegs flat out round it, the bulb nodding lower on each breath and
    lifting again, the brew barely turning over, a slow bubble now and then."""
    p = asleep(t)
    sit(p, 1.0)
    return p


def doze_in(t):
    """It shuffles round a little like a hen on a nest, a peg at a time, yawns with its bulb thrown back, then its pegs
    slide out and it drops the last of the way with a bump."""
    w = sst(0.75, 1.55, t)
    p = merge(but(REST, LEGS), asleep(0.0), weights=[1 - w, w])
    k = sst(0.85, 1.32, t) ** 1.4
    sit(p, k)
    fuss = window(t, 0.0, 0.12, 0.5, 0.75)
    for i, n in enumerate(LEGS):  # treading on the spot
        u = (t / 0.33 - i / 3) % 1.0
        pos(p, n, 0, 1.3 * fuss * math.sin(math.pi * u / 0.4) if u < 0.4 else 0.0, 0)
    tread = math.sin(TAU * t / 0.33)
    yawn = window(t, 0.42, 0.7, 0.85, 1.1)
    bump = settle(t, 1.3, 1.0, 3.4, 8.0) * (1 - sst(1.5, 1.6, t))
    rot(p, "body", -5 * yawn, 16 * fuss * math.sin(TAU * t / 0.75), 6 * fuss * tread)
    scl(p, "body", 1 + 0.10 * bump, 1 + 0.05 * yawn - 0.14 * bump, 1 + 0.10 * bump)
    rot(p, "head", -30 * yawn + 14 * bump, 20 * fuss * math.sin(TAU * (t - 0.08) / 0.75), -8 * fuss * tread)
    pos(p, "neck", 0, 0.9 * yawn - 0.6 * bump, 0)
    rot(p, "liquid", 9 * bump, 0, -7 * fuss * math.sin(TAU * (t - 0.06) / 0.33))
    arms(p, -14 * yawn, 46 * yawn + 34 * bump + 8 * fuss)
    eyes(p, 0.8 * window(t, 0.45, 0.6, 0.8, 0.95))
    return p


def wake(t):
    """It starts awake with a hop off the ground, pegs snapping back under it, looks one way and the other, and shakes
    itself from the bowl up."""
    w = sst(0.0, 0.42, t)
    p = merge(but(REST, LEGS), but(asleep(0.0), ("eye_right", "eye_left")), weights=[w, 1 - w])
    k = 1 - ss(0.10, 0.34, t)
    sit(p, k)
    out = 1 - sst(1.05, 1.2, t)
    crouch = window(t, 0.0, 0.06, 0.09, 0.14)
    hop = math.sin(math.pi * clamp((t - 0.12) / 0.26))
    land = settle(t, 0.38, 1.0, 3.2, 6.0) * out
    pos(p, "root", 0, 2.6 * hop, 0)
    pos(p, "body", 0, -0.25 * crouch, 0)
    scl(p, "body", 1 - 0.05 * hop + 0.09 * land, 1 + 0.10 * hop - 0.14 * land, 1 - 0.05 * hop + 0.09 * land)
    eyes(p, 1 - ss(0.0, 0.07, t), window(t, 0.05, 0.1, 0.55, 0.75))
    eyes(p, window(t, 0.76, 0.82, 0.98, 1.06))
    look = -34 * window(t, 0.34, 0.44, 0.5, 0.58) + 34 * window(t, 0.52, 0.62, 0.68, 0.78)
    e = lambda tt: window(tt, 0.74, 0.8, 1.0, 1.18)
    tw = lambda dt: e(t - dt) * math.sin(TAU * (t - dt - 0.74) / 0.16) * out
    rot(p, "body", -8 * hop, 13 * tw(0.0), 4 * land)
    rot(p, "liquid", 10 * land, -10 * tw(0.05), 0)
    pos(p, "neck", 0, 1.1 * hop + 0.5 * window(t, 0.38, 0.46, 0.7, 0.8), 0)
    rot(p, "head", -16 * hop + 12 * land, look + 24 * tw(0.06), 12 * tw(0.04))
    arms(p, 0, 62 * hop + 26 * e(t) + 14 * tw(0.05), 0, 54 * hop + 26 * e(t) - 14 * tw(0.07))
    return p


def perk(t):
    """It heard something: the bulb shoots up on its neck and cocks over like a hen's, arms out, dead still but for the
    brew still slopping; then down again."""
    k = (ss(0.0, 0.06, t) + 0.25 * settle(t, 0.06, 1.0, 5.5, 14.0)) * (1 - sst(0.38, 0.6, t))
    late = ss(0.03, 0.1, t) * (1 - sst(0.4, 0.6, t))
    p = merge(REST)
    pos(p, "neck", 0, 1.5 * k, 0)
    rot(p, "head", -8 * k, 26 * k, 15 * late)
    rot(p, "neck", -4 * k, 6 * k, 0)
    rot(p, "body", -3 * k, 7 * k, 0)
    scl(p, "body", 1 - 0.03 * k, 1 + 0.06 * k, 1 - 0.03 * k)
    rot(p, "liquid", 9 * settle(t, 0.05, 1.0, 4.5, 7.0) * (1 - sst(0.45, 0.6, t)), 0, 0)
    arms(p, -10 * k, 34 * late, -14 * k, 26 * k)
    eyes(p, 0.0, 1.1 * k)
    return p


def look_up(t):
    """Something goes over: it squats on its pegs, tips its bulb right back and follows the thing across the sky from its
    right to its left, a double blink as it goes; then a little shrug and up again."""
    e = arrive(t, 0.0, 0.45, 0.10, 2.0, 6.0) * (1 - sst(1.95, 2.4, t))
    tr = lambda tt: (-1 + 2 * sst(0.45, 1.75, tt)) * sst(0.08, 0.45, tt) * (1 - sst(1.95, 2.4, tt))
    p = merge(but(REST, LEGS))
    sit(p, 0.36 * e)
    rot(p, "body", -11 * e, -14 * tr(t - 0.08), -3 * tr(t))
    rot(p, "neck", -16 * e, -16 * tr(t), 0)
    pos(p, "neck", 0, 0.7 * e, 0.4 * e)
    rot(p, "head", -30 * e, -26 * tr(t), 8 * tr(t))
    rot(p, "liquid", 9 * e, 0, 5 * tr(t - 0.15))
    shrug = window(t, 2.08, 2.2, 2.26, 2.46)
    arms(p, 16 * e, 14 * e + 30 * shrug, 12 * e, 22 * e + 26 * shrug)
    eyes(p, window(t, 1.0, 1.05, 1.07, 1.13) + window(t, 1.16, 1.21, 1.23, 1.3), 0.8 * e)
    return p


def cower(t):
    """Down on the ground with its bulb pulled right in and its arms flung up over it, eyes screwed shut, the whole of it
    rattling, the brew chattering out of step and two quick breaths a second."""
    p = {}
    hide_clumps(p)
    sh = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
    heave = math.sin(TAU * 2 * t)
    sit(p, 0.86)
    pos(p, "body", 0.4 * sh(), 0.16 * sh(1.2), 0)
    scl(p, "body", 1.05 + 0.012 * heave, 0.90 - 0.025 * heave, 1.05 + 0.012 * heave)
    rot(p, "body", 7, 0, 1.0 * sh(0.6))
    pos(p, "neck", 0, -1.5 + 0.12 * heave, 0.3)
    rot(p, "neck", 8, 0, 0)
    rot(p, "head", 18 + 1.5 * sh(1.7), 2.5 * sh(0.9), 2.0 * sh(2.4))
    brew(p, t, 1.0, 2.6 * sh(2.0), 2.6 * sh(3.1), 0.0)
    arms(p, -18 + 5 * sh(1.0), 104 + 4 * sh(0.3), -26 + 5 * sh(2.2), 98 + 4 * sh(2.7))
    bubbles(p, t, 1.0, 3.0, wobble=0.5)
    eyes(p, 0.9)
    return p


def greet(t):
    """To another of its kind: it draws itself up, sweeps its arms back and bows its bulb low over the rim, comes up with
    a bob and a flourish of one arm."""
    up = window(t, 0.0, 0.14, 0.18, 0.32)
    bow = window(t, 0.18, 0.40, 0.52, 0.74)
    bob = settle(t, 0.72, 1.0, 2.6, 5.0) * (1 - sst(1.0, 1.2, t))
    p = merge(but(REST, LEGS))
    sit(p, 0.22 * bow)
    rot(p, "body", -5 * up + 17 * bow - 5 * bob, 0, 0)
    pos(p, "body", 0, 0.5 * up, 0)
    rot(p, "neck", -8 * up + 20 * bow, 0, 0)
    pos(p, "neck", 0, 0.9 * up + 0.7 * window(t, 0.64, 0.78, 0.86, 1.05), 0)
    rot(p, "head", -14 * up + 34 * window(t, 0.22, 0.44, 0.54, 0.76) - 12 * bob, 0, 10 * window(t, 0.7, 0.82, 0.95, 1.18))
    rot(p, "liquid", -13 * window(t, 0.26, 0.46, 0.56, 0.8) + 10 * bob, 0, 0)
    arms(p, 44 * bow, 22 * up + 20 * bow + 76 * window(t, 0.6, 0.76, 0.86, 1.12), 40 * bow, 18 * up + 24 * bow + 16 * bob)
    eyes(p, window(t, 0.26, 0.36, 0.56, 0.66), 0.5 * up)
    return p


HOPS = ((0.22, 0.5, 2.8, -1), (0.6, 0.88, 2.8, 1), (1.06, 1.5, 5.4, 0))  # start, end, height, the side it kicks to


def play(t):
    """A jig: a hop with a peg kicked out to its right, one to its left, a deep squat, and a great leap with everything
    flung out and the brew left behind in the air; it lands in a squash and wobbles upright, pleased."""
    p = merge(but(REST, LEGS))
    out = 1 - sst(1.82, 2.0, t)
    squat = window(t, 0.0, 0.14, 0.17, 0.25) + 1.5 * window(t, 0.86, 0.98, 1.01, 1.1)
    air = kick = big = land = 0.0
    for a, b, h, side in HOPS:
        if a < t < b:
            u = (t - a) / (b - a)
            air = h * 4 * u * (1 - u)
            f = math.sin(math.pi * u)
            kick, big = side * f, (f if side == 0 else 0.0)
        land += h / 5.4 * settle(t, b, 1.0, 2.8, 5.5)
    land *= out
    # squatting and landing the pegs splay and take the weight; in the air they fly out
    k = clamp(0.24 * squat + 0.30 * max(0.0, land) + 0.5 * big)
    for n in LEGS:
        side = {"leg_front_right": -1, "leg_front_left": 1, "leg_back": 0}[n]
        splay(p, n, clamp(k + (0.62 * abs(kick) if side * kick > 0 else 0.0)))
    pos(p, "body", 0, -SIT * (0.24 * squat + 0.30 * max(0.0, land)) * 0.55, 0)
    pos(p, "root", 0, air, 0)
    rot(p, "root", 0, 0, 7 * kick)
    rot(p, "body", -5 * big, 16 * kick, 8 * kick)
    scl(p, "body", 1 + 0.05 * squat - 0.06 * big + 0.09 * land, 1 - 0.08 * squat + 0.11 * big - 0.15 * land, 1 + 0.05 * squat - 0.06 * big + 0.09 * land)
    pos(p, "liquid", 0, 0.5 * big, 0)
    rot(p, "liquid", 11 * land, 0, -10 * kick)
    pos(p, "neck", 0, 1.3 * big + 0.5 * abs(kick) - 0.7 * land - 0.4 * squat, 0)
    rot(p, "head", -20 * big + 14 * land + 8 * squat, -18 * kick, -16 * kick + 9 * settle(t, 1.55, 1.0, 2.2, 4.0) * out)
    for arm, s in (("arm_right", 1), ("arm_left", -1)):
        rot(p, arm, -16 * big, 0, s * (92 * big + 40 * abs(kick) + (46 * kick * -s) + 30 * land))
    eyes(p, 0.9 * window(t, 1.5, 1.56, 1.76, 1.88), 0.7 * big)
    return p


# ---------------------------------------------------------------- changing shape, and being poured into
SKIN = {n: np.array([[-(c["origin"][0] + c["size"][0] * i), c["origin"][1] + c["size"][1] * j, c["origin"][2] + c["size"][2] * k, 1.0]
                     for c in b["cubes"] for i in (0, 1) for j in (0, 1) for k in (0, 1)]).T
        for n, b in RIG.bones.items() if b.get("cubes") and n not in CLUMPS}
RIM = np.array([0.0, 16.2, 0.0, 1.0])  # the middle of its collar: the way in, once the bulb is tipped off it


def mats(p):
    zero, one = [0.0, 0.0, 0.0], [1.0, 1.0, 1.0]
    return RIG.matrices({}, 0, {b: (c.get("rotation", zero), c.get("position", zero), c.get("scale", one)) for b, c in p.items()})


def ground(p, air=0.0):
    """Stands the pose on the floor (its lowest corner `air` px over it)."""
    m = mats(p)
    pos(p, "root", 0, air - min((m[n] @ c)[1].min() for n, c in SKIN.items()), 0)
    return p


def press(p, h, wide=0.0):
    """Its bowl pushed h px down on its pegs, which give under it with their feet where they stood (`wide`: px further
    out)."""
    for n, (x, z) in LEGS.items():
        d = math.hypot(x, z)
        fx, fz = wide * x / d, wide * z / d
        rot(p, n, math.degrees(math.atan2(fz, PEG - h)), 0, -math.degrees(math.atan2(fx, PEG - h)))
        s = math.hypot(PEG - h, wide) / PEG
        scl(p, n, 1, s, 1)
        pos(p, n, 0, -h, 0)
    pos(p, "body", 0, -h, 0)


def crumpled(p, k):
    """Wrung up in a bundle by k: bowl squashed and twisted down onto its folded pegs, bulb pulled right in, arms tight."""
    for n in LEGS:
        x, z = LEGS[n]
        scl(p, n, 1, 1 - 0.55 * k, 1)
        pos(p, n, 0.45 * x * k, -2.5 * k, -0.45 * z * k)
        rot(p, n, -6 * z * k, 0, 5 * x * k)
    pos(p, "body", 0, -3.4 * k, 0)
    scl(p, "body", 1 + 0.02 * k, 1 - 0.30 * k, 1 + 0.02 * k)
    rot(p, "body", 4 * k, -20 * k, 6 * k)
    pos(p, "neck", 0, -1.8 * k, 0)
    rot(p, "head", 12 * k, 30 * k, -10 * k)
    scl(p, "head", 1, 1 - 0.12 * k, 1)
    arms(p, 0, -5 * k)
    scl(p, "liquid", 1 - 0.06 * k, 1 - 0.1 * k, 1 - 0.06 * k)


def fill(p, k):
    """The brew's level raised by the fraction k over the floor of the bowl."""
    scl(p, "liquid", 1, 1 + k, 1)
    pos(p, "liquid", 0, 3.2 * k, 0)


def crane(p, up):
    """The neck stretched `up` px longer, the bulb carried up on it unchanged."""
    scl(p, "neck", 1, 1 + up / 2, 1)
    scl(p, "head", 1, 1 / (1 + up / 2), 1)


def one_eye(p, e, shut, wide=0.0):
    scl(p, e, 1 + 0.15 * wide + 0.1 * shut, (1 - 0.88 * shut) * (1 + 0.3 * wide), 1)


def shrunk_out(t):
    """What an Ingestor leaves: a shivering bundle that goes pop: it shoots up tall off the ground, drops on its pegs and
    wobbles, opens one eye and then the other, stares down at its own small feet, lifting one to be sure, and shakes."""
    p = merge(but(REST, LEGS))
    out = 1 - sst(1.42, 1.6, t)
    k = 1 - ss(0.24, 0.33, t)
    crumpled(p, k + 0.22 * window(t, 0.12, 0.23, 0.24, 0.29))
    sh = (1 - ss(0.2, 0.28, t)) * math.sin(TAU * 12 * t)
    pos(p, "body", 0.25 * sh, 0, 0)
    rot(p, "body", 0, 0, 1.8 * sh)
    u = clamp((t - 0.27) / 0.30)
    hop = 4 * u * (1 - u)
    tall = window(t, 0.25, 0.34, 0.42, 0.57)
    land = settle(t, 0.56, 1.0, 3.6, 5.5) * out
    scl(p, "body", 1 - 0.17 * tall + 0.15 * land, 1 + 0.34 * tall - 0.21 * land, 1 - 0.17 * tall + 0.15 * land)
    if t >= 0.33:
        press(p, 0.9 * max(0.0, land) - 0.3 * tall)
    for n, (x, z) in LEGS.items():  # pegs flung straight in the air
        rot(p, n, -7 * z * hop * tall, 0, 7 * x * hop * tall)
    rot(p, "body", 0, 0, 11 * settle(t, 0.62, 1.0, 2.3, 3.6) * out)
    rot(p, "liquid", 9 * land, 0, -13 * settle(t, 0.68, 1.0, 2.3, 3.6) * out)
    crane(p, 1.5 * tall)
    pos(p, "neck", 0, -0.8 * max(0.0, land), 0)
    rot(p, "neck", 0, 0, -9 * settle(t, 0.69, 1.0, 2.3, 3.6) * out)
    look = window(t, 0.88, 0.98, 1.16, 1.24)
    cock = window(t, 0.66, 0.74, 0.86, 0.94)
    rot(p, "head", -7 * tall + 10 * land + 40 * look, -14 * look, 13 * cock - 12 * settle(t, 0.74, 1.0, 2.3, 4.0) * out)
    pos(p, "head", 0, 0.5 * look, -1.2 * look)
    rot(p, "body", 8 * look, 0, 0)
    pos(p, "neck", 0, 0.3 * look, -1.0 * look)
    lift = window(t, 0.96, 1.02, 1.12, 1.18)  # is that mine?
    rot(p, "leg_front_right", -26 * lift + 9 * lift * math.sin(TAU * t / 0.1), 0, 0)
    pos(p, "leg_front_right", 0, 1.1 * lift, 0)
    e = lambda tt: window(tt, 1.16, 1.22, 1.38, 1.56)
    tw = lambda d: e(t - d) * math.sin(TAU * (t - d - 1.16) / 0.13) * out
    rot(p, "body", 0, 19 * tw(0.0), 0)
    rot(p, "liquid", 0, -13 * tw(0.04), 0)
    rot(p, "head", 0, 32 * tw(0.05), 13 * tw(0.03))
    a, b = 96 * tall + 30 * abs(land), 34 * e(t) + 16 * tw(0.04)
    arms(p, -14 * tall + 16 * look, a + b, -14 * tall + 16 * look, a + 34 * e(t) - 16 * tw(0.06))
    blink = window(t, 1.17, 1.21, 1.36, 1.44)
    one_eye(p, "eye_right", clamp(1 - ss(0.62, 0.68, t) + blink), 0.9 * window(t, 0.62, 0.7, 1.1, 1.18))
    one_eye(p, "eye_left", clamp(1 - ss(0.78, 0.84, t) + blink), 0.9 * window(t, 0.78, 0.86, 1.1, 1.18))
    if t < 0.62:
        ground(p, 4.4 * hop)
    return p


PULSES = ((0.66, 1.20, 1.05), (1.08, 1.36, 1.10), (1.56, 1.54, 1.15))  # when, how wide it gets, what it falls back to


def swell_up(t):
    """The last gulp of breath takes: a hiccup, the gulp sliding down into the bowl, then three pulses, each blowing it
    up further and letting it back less, the pegs shuffled wide and shaking under the weight, eyes straining; then the bulb is
    swallowed whole."""
    p = merge(but(REST, LEGS))
    tr = lambda ph=0.0, hz=12.0: math.sin(TAU * hz * t + ph)
    hic = window(t, 0.05, 0.10, 0.14, 0.26)
    u = clamp((t - 0.07) / 0.2)
    pos(p, "root", 0, 1.9 * 4 * u * (1 - u), 0)
    scl(p, "body", 1 - 0.07 * hic, 1 + 0.13 * hic, 1 - 0.07 * hic)
    # the gulp: a lump down the neck and into the bowl
    g1, g2 = window(t, 0.32, 0.40, 0.42, 0.52), window(t, 0.44, 0.54, 0.56, 0.68)
    scl(p, "neck", 1 + 0.55 * g1, 1 + 0.10 * g1, 1 + 0.55 * g1)
    scl(p, "head", 1 / (1 + 0.40 * g1), 1, 1 / (1 + 0.40 * g1))
    scl(p, "body", 1 + 0.07 * g2, 1 - 0.06 * g2, 1 + 0.07 * g2)
    w, last, tall, hit = 1.0, 1.0, 0.0, 0.0
    for at, big, back in PULSES:
        w += (big - last) * ss(at - 0.10, at + 0.10, t) + (back - big) * ss(at + 0.14, at + 0.34, t)
        last = back
        tall += window(t, at - 0.10, at + 0.06, at + 0.14, at + 0.32) * (big - 1)
        hit += settle(t, at + 0.26, big - 1, 4.0, 7.0)
    full = ss(0.6, 1.9, t)
    w += 0.18 * hit
    shake = full * (0.5 + 0.5 * ss(1.8, 2.1, t))
    scl(p, "body", w, 1 + 0.35 * tall - 0.07 * full - 0.2 * hit, w)
    wide = 0.75 * ss(0.62, 0.74, t) + 0.75 * ss(1.04, 1.18, t) + 0.6 * ss(1.52, 1.68, t)
    press(p, 0.75 * full + 0.5 * max(0.0, hit) * 2, wide)
    for i, n in enumerate(LEGS):  # each stands wider with a quick step, and quakes
        for at, d in ((0.62, 0.12), (1.04, 0.14), (1.52, 0.16)):
            pos(p, n, 0, 0.8 * math.sin(math.pi * clamp((t - at - 0.02 * i) / d)), 0)
        rot(p, n, 2.6 * shake * tr(i * 2.1), 0, 2.2 * shake * tr(i * 1.7 + 1))
    pos(p, "body", 0.28 * shake * tr(), 0, 0.2 * shake * tr(1.4))
    rot(p, "body", -5 * hic, 0, 1.6 * shake * tr(0.7) + 5 * window(t, 1.0, 1.12, 1.2, 1.4) - 6 * window(t, 1.48, 1.62, 1.72, 1.9))
    fill(p, 0.10 * full + 0.2 * tall)
    rot(p, "liquid", 5 * hit * 4 + 2 * shake * tr(2.0), 0, 3 * shake * tr(2.9))
    # its bulb stays the size it was, thrown back by each pulse, cheeks full
    scl(p, "head", 1 / w ** 0.6, 1, 1 / w ** 0.6)
    crane(p, 1.0 * hic + 2.2 * tall)
    pos(p, "neck", 0, -0.5 * full, 0)
    rot(p, "head", -13 * hic + 16 * g1 - 34 * tall - 4 * full + 2.5 * shake * tr(1.1), 0, 3 * shake * tr(2.2))
    a = 60 * hic + 150 * tall + 34 * full
    arms(p, 0, a + 6 * shake * tr(0.4), 0, a + 6 * shake * tr(1.9))
    eyes(p, 0.95 * window(t, 0.32, 0.38, 0.5, 0.58), 1.2 * window(t, 0.05, 0.1, 0.24, 0.32))
    strain = 0.0
    for at, _, _ in PULSES:
        strain = max(strain, window(t, at - 0.10, at - 0.02, at + 0.14, at + 0.24))
    eyes(p, 0.92 * strain + 0.72 * ss(1.95, 2.1, t), 1.2 * full * (1 - strain) * (1 - ss(1.95, 2.1, t)))
    # and the bowl swallows its own bulb: hauled down in two tugs, the collar gaping round it. What is left is a mouth.
    gone = 0.35 * ss(2.04, 2.14, t) + 0.65 * ss(2.22, 2.38, t)
    pos(p, "head", 0, -4.2 * gone, 0)
    scl(p, "head", 1 - 0.45 * gone, 1 - 0.55 * gone, 1 - 0.45 * gone)
    scl(p, "neck", 1 + 0.7 * gone, 1 - 0.25 * gone, 1 + 0.7 * gone)
    return p


CATCH = (1.15, 2.3)
GULPS = (1.22, 1.46, 1.70, 1.94, 2.16)


def catch_pose(t):
    p = merge(but(REST, LEGS))
    out = 1 - sst(2.8, 3.0, t)
    start = window(t, 0.02, 0.09, 0.16, 0.28)
    see = ss(0.08, 0.2, t) * (1 - ss(0.52, 0.72, t))
    up = arrive(t, 0.52, 0.86, 0.14, 3.0, 9.0) * (1 - sst(2.34, 2.58, t))
    drink = window(t, 1.12, 1.22, 2.26, 2.36)
    # shuffling round under it, a peg at a time, onto a wider stance
    wide = 0.8 * ss(0.34, 0.8, t) * (1 - ss(2.52, 2.72, t))
    lump = [window(t, g, g + 0.07, g + 0.09, g + 0.19) for g in GULPS]
    late = [window(t, g + 0.08, g + 0.16, g + 0.18, g + 0.30) for g in GULPS]
    g1, g2 = sum(lump), sum(late)
    hic = window(t, 2.44, 2.49, 2.52, 2.62)
    bob = settle(t, 2.52, 1.0, 3.0, 5.0) * out
    press(p, -0.25 * up * (1 - drink) + 0.7 * drink + 0.55 * g2 + 0.5 * bob, wide)
    for i, n in enumerate(("leg_front_left", "leg_back", "leg_front_right")):
        for a in (0.32, 0.58):
            pos(p, n, 0, 1.3 * math.sin(math.pi * clamp((t - a - 0.075 * i) / 0.11)), 0)
        pos(p, n, 0, 0.7 * math.sin(math.pi * clamp((t - 2.54 - 0.05 * i) / 0.10)), 0)
    fuss = window(t, 0.32, 0.42, 0.7, 0.84) * math.sin(TAU * (t - 0.32) / 0.26)
    rot(p, "body", -5 * start - 6 * see + 9 * up, 7 * fuss, 6 * fuss)
    scl(p, "body", 1 - 0.05 * up + 0.10 * g2 + 0.04 * drink, 1 + 0.17 * up - 0.08 * g2, 1 - 0.05 * up + 0.10 * g2 + 0.04 * drink)
    # the bulb tips right back off its collar like the lid of a pot, and the collar stretches up and wide
    lid = arrive(t, 0.62, 0.84, 0.12, 3.5, 9.0) * (1 - ss(2.32, 2.42, t))
    s = 1 + 0.85 * up + 0.28 * g1
    scl(p, "neck", s, s, s)
    scl(p, "head", 1 / s, 1 / s, 1 / s)
    pos(p, "neck", 0, 0.4 * start + 0.3 * see + 0.5 * hic, 0)
    a = 86 * lid
    ca, sa = math.cos(math.radians(a)), math.sin(math.radians(a))
    # hinge: the back edge of the bulb's foot (2.6 px behind its middle) stays on the back of the collar
    pos(p, "head", 0, (2.6 * sa - 0.7 * lid) / s, (2.6 - 2.6 * ca + 1.1 * lid) / s)
    shake = window(t, 2.60, 2.66, 2.82, 2.95)
    tw = lambda d: window(t - d, 2.60, 2.66, 2.80, 2.93) * math.sin(TAU * (t - d - 2.6) / 0.13) * out
    rot(p, "head", -a - 14 * start - 24 * see * (1 - lid) - 20 * hic, 13 * window(t, 0.16, 0.24, 0.34, 0.44) - 9 * fuss, -7 * g1 * lid)
    rot(p, "body", 0, 13 * tw(0.0), 0)
    rot(p, "head", 0, 26 * tw(0.05), 9 * tw(0.03))
    rot(p, "liquid", 9 * bob - 5 * g2, -9 * tw(0.05) + 9 * drink * math.sin(TAU * (t - 1.15) / 0.38), 5 * g1 - 5 * fuss)
    # the brew rises
    level = sst(1.2, 2.3, t) * (1 - sst(2.5, 2.95, t))
    low = ss(0.5, 0.9, t) * (1 - sst(1.15, 1.6, t))
    fill(p, 0.34 * level - 0.24 * low + 0.05 * g2)
    # arms held up to it like a child's, pumping with each gulp
    arms(p, -34 * up, 30 * start + 14 * fuss + 100 * up - 26 * g1 + 30 * hic + 24 * shake + 12 * tw(0.04), -34 * up,
         26 * start - 14 * fuss + 94 * up - 22 * g2 + 30 * hic + 24 * shake - 12 * tw(0.06))
    eyes(p, clamp(0.85 * drink + 0.95 * window(t, 2.62, 2.67, 2.8, 2.9)), 1.1 * window(t, 0.06, 0.12, 1.05, 1.15) + 1.1 * window(t, 2.42, 2.47, 2.54, 2.6))
    return p


def rim(p):
    return (mats(p)["neck"] @ RIM)[:3]


RIM_AT = rim(catch_pose(1.13))


def catch_pour(t):
    """Poured into by an Ingestor before it: a start, a look up, a hurried shuffle; it tips its bulb back like a lid and
    stretches its collar up to the stream with both arms; it is driven down on its pegs, gulp after gulp running down
    into the bowl, eyes screwed up; the bulb claps shut on a hiccup, it shakes and settles."""
    p = catch_pose(t)
    w = window(t, CATCH[0] - 0.08, CATCH[0] - 0.02, CATCH[1] + 0.01, CATCH[1] + 0.09)
    if w:  # the bowl is driven down and rides back up under the stream; the collar stretches so that the way in stays put
        dip = -0.45 + 0.45 * math.cos(TAU * (t - 1.15) / 0.24) if t < 2.3 else 0.0
        goal = RIM_AT + [0.2 * math.sin(TAU * 7 * t), dip * 0.9, 0]
        for _ in range(4):
            m = mats(p)
            f = 1 + w * (goal[1] - rim(p)[1]) / (2.2 * np.linalg.norm(m["neck"][:3, 1]))
            scl(p, "neck", 1, f, 1)
            scl(p, "head", 1, 1 / f, 1)
            p["head"]["position"][1] /= f
            d = (goal - rim(p)) * w
            pos(p, "body", -d[0], 0, d[2])
    joined(p, window(t, 0.36, 0.5, 2.5, 2.7))
    # what stands in the open collar: a bubble bursts as the lid comes up, and is a pool of brew in the shaft, rising with
    # each gulp
    gone = window(t, 0.46, 0.56, 2.44, 2.56)
    if gone > 0:
        scl(p, "bubble_4", *[max(0.02, 1 - gone)] * 3)
    pool = ss(0.56, 0.62, t) * (1 - ss(2.40, 2.44, t))
    if pool > 0:
        m = mats(p)
        a = np.linalg.inv(m["liquid"]) @ m["neck"]
        level = 14.95 + 0.35 * ss(1.15, 1.3, t) + 0.3 * sum(window(t, g - 0.06, g + 0.02, g + 0.04, g + 0.2) for g in GULPS)
        at, size = (a @ [0, level, 0, 1])[:3], np.linalg.norm(a[:3, :3], axis=0)
        r = a[:3, :3] / size
        x, y, z = RIG.bones["bubble_4"]["pivot"]
        turn = (-math.degrees(math.atan2(r[2, 1], r[2, 2])), -math.degrees(math.asin(clamp(-r[2, 0], -1, 1))), math.degrees(math.atan2(r[1, 0], r[0, 0])))
        p["bubble_4"] = {"position": [-(at[0] + x), at[1] - y, at[2] - z], "rotation": list(turn),
                         "scale": [2.44 * size[0] * pool, 0.4 * size[1] * pool, 2.44 * size[2] * pool]}
    return p


def joined(p, w):
    """Each peg brought to its socket in the bowl, however the bowl squashes, tips and bobs: the peg gives or stretches
    over a foot that stays where it is."""
    m = mats(p)
    for n in LEGS:
        c = RIG.bones[n]["cubes"][0]
        top = np.array([-(c["origin"][0] + 0.6), 4.7, c["origin"][2] + 0.6, 1.0])  # where it stands in the bowl's foot
        gap = ((m["body"] @ (top - [0, 0.2, 0, 0]))[1] - (m[n] @ top)[1]) * w
        up = RIG.local(n, p[n].get("rotation", (0, 0, 0)))[:3, 1]
        more = gap / (up[1] * 4.7)
        s = p[n].setdefault("scale", [1.0, 1.0, 1.0])
        s[1] += more
        pos(p, n, -up[0] * PEG * more, up[1] * PEG * more, up[2] * PEG * more)


def report():
    """What the game needs to know: where the stream lands, and the silhouettes at the two swaps."""
    rig = Rig(M)
    tr = rig.clip("catch_pour")[1]
    pts = np.array([rig.matrices(tr, t)["neck"] @ RIM for t in np.linspace(*CATCH, 61)])[:, :3]
    mid = (pts.min(0) + pts.max(0)) / 2
    print("  catch_pour: opening %.3f blocks up, %.3f in front (moves %.2f px)" % (mid[1] / 16, -mid[2] / 16, np.linalg.norm(pts - mid, axis=1).max()))
    for name, t, k in (("shrunk_out", 0.0, 1.0), ("swell_up", 2.4, 1.9)):
        m = rig.matrices(rig.clip(name)[1], t)
        q = np.concatenate([(m[n] @ c)[:3].T for n, c in SKIN.items()]) * k
        print("  %s at %.1f s, drawn at %.1fx: %s px wide, tall, deep (floor %.2f)" % (name, t, k, np.round(np.ptp(q, 0), 2), q[:, 1].min()))


def main():
    clips = {
        "idle": clip(4.0, idle, fps=12),
        "idle_look": clip(IL, idle_look),
        "idle_stir": clip(IL, idle_stir),
        "idle_bubble": clip(IL, idle_bubble, fps=20),
        "idle_shake": clip(IL, idle_shake, fps=24),
        "idle_settle": clip(IL, idle_settle),
        "walk": clip(WALK["T"], walk, fps=40),
        "flee": clip(FLEE["T"], flee, fps=50),
        "brewing": clip(2.0, brewing, fps=24),
        "ready": clip(3.0, ready),
        "feed": clip(1.4, feed, loop=False, fps=30),
        "take_clump": clip(1.0, take_clump, loop=False, fps=30),
        "demonstrate": clip(1.6, demonstrate, fps=24),
        "hurt": clip(0.45, hurt, loop=False, fps=40),
        "death": clip(2.0, death, loop="hold", fps=24),
        "doze": clip(DL, doze, fps=16),
        "doze_in": clip(1.6, doze_in, loop="hold", fps=40),
        "wake": clip(1.2, wake, loop=False, fps=50),
        "perk": clip(0.6, perk, loop=False, fps=50),
        "look_up": clip(2.5, look_up, loop=False, fps=30),
        "cower": clip(1.0, cower, fps=50),
        "greet": clip(1.2, greet, loop=False, fps=40),
        "play": clip(2.0, play, loop=False, fps=50),
        "shrunk_out": clip(1.6, shrunk_out, loop=False, fps=50),
        "swell_up": clip(2.4, swell_up, loop="hold", fps=50),
        "catch_pour": clip(3.0, catch_pour, loop=False, fps=50),
    }
    for n in ("idle", "idle_look", "idle_stir", "idle_bubble", "idle_shake", "idle_settle", "walk", "flee", "brewing",
              "ready", "demonstrate", "doze", "cower"):
        check_loop(n, clips[n])
    for n, g in (("walk", WALK), ("flee", FLEE)):
        print("  %-5s planted at %.2f b/s" % (n, nominal(g)))
    write(M, clips)
    report()


if __name__ == "__main__":
    main()
