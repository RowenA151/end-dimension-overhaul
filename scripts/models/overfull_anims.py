#!/usr/bin/env python3
"""The Overfull End Brewer's clips. It is a pressure cooker on three pegs: everything it does is about keeping the cork in.
The bulb strains and wobbles, the brew slops a beat behind it, one hand never leaves the cork and has to slap it back down.
Its pegs stay planted while they bear weight (the pegs, step and lean are end_brewer_anims.py's, on a wider stance).

The growing and the white blinking before it bursts are the renderer's (client/EndBrewerRenderer), over the "swell" clip.

Usage: python3 scripts/models/overfull_anims.py (after overfull.py)
"""
import math

from animlib import write
from end_brewer_anims import foot
from posekit import TAU, arrive, check_loop, clamp, clip, pos, rot, scl, settle, sst, window

M = "overfull"
SCALE = 0.8  # it is drawn at this size (EndBrewer.renderScale)
PEG = 5.0
LEGS = {"leg_r": (-4.5, -4.0), "leg_l": (4.5, -4.0), "leg_b": (0.0, 5.5)}  # geo x, z
LIQUID = ("liquid", "liquid_neck", "liquid_head")


def leg(p, name, fwd, lift=0.0):
    a = math.asin(clamp(fwd / PEG, -0.95, 0.95))
    rot(p, name, -math.degrees(a), 0, 0)
    pos(p, name, 0, -PEG * (1 - math.cos(a)) + lift, 0)


def strain(p, k):
    """The bulb bulging: wider, a little taller, the head riding up on it. k 0 to 1 (below 0 it is squashed)."""
    scl(p, "body", 1 + 0.06 * k, 1 + 0.05 * k, 1 + 0.06 * k)
    scl(p, "head", 1 / (1 + 0.06 * k), 1 / (1 + 0.05 * k), 1 / (1 + 0.06 * k))


def cork(p, up, tilt=0.0):
    """The cork pushed `up` px out of the lid, the hand on it riding along."""
    pos(p, "cork", 0, up, 0)
    rot(p, "cork", tilt, 0, tilt * 0.6)
    rot(p, "arm_up", 0, 0, 1.6 * up)
    rot(p, "fore_up", 0, 0, -3.2 * up)
    rot(p, "hand_up", 0, 0, 1.6 * up)


def slosh(p, x, z):
    rot(p, "liquid", x, 0, z)


def idle(t):
    """It stands and strains (4 s): the bulb heaves, once a breath the cork creeps up and is slapped down, and the slap runs
    through it as a wobble."""
    p = {}
    L = 4.0
    rock, breath = math.sin(TAU * t / L), math.sin(TAU * t / (L / 2))
    strain(p, 0.45 * breath)
    rot(p, "body", 1.2 * math.sin(TAU * t / (L / 2) + 0.7), 2.5 * math.sin(TAU * t / L - 0.5), 2.6 * rock)
    slosh(p, -2.0 * breath, -3.0 * math.sin(TAU * t / L - 0.7))
    rot(p, "head", 2.5 * math.sin(TAU * t / (L / 2) - 1.0), 7 * math.sin(TAU * t / L - 0.9), -2.6 * math.sin(TAU * t / L - 0.5))
    creep = sst(1.4, 2.7, t) * (1 - sst(2.86, 2.94, t))
    cork(p, 1.6 * creep, 5 * creep)
    slap = 0 if t < 2.94 else math.exp(-4.5 * (t - 2.94)) * math.sin(TAU * 3.2 * (t - 2.94)) * (1 - sst(3.6, 4.0, t))
    strain(p, -0.7 * slap)
    pos(p, "body", 0, -0.5 * slap, 0)
    rot(p, "head", 5 * slap, 0, 3 * slap)
    # the other hand rubs its belly
    rot(p, "fore_down", 0, 5 * math.sin(TAU * t / (L / 4)), 0)
    rot(p, "arm_down", 3 * math.sin(TAU * t / (L / 4) + 1), 0, 0)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, 4 * breath, 0, s * 3 * math.sin(TAU * t / L - 1.2))
    return p


def waddle(t, g, k):
    """The pegs in turn, the bulb thrown over the standing ones; brew, head and ties follow late."""
    p = {}
    T, duty = g["T"], g["duty"]
    phases = {"leg_b": 0.0, "leg_r": 1 / 3, "leg_l": 2 / 3}

    def lurch(tt):
        x = z = dip = 0.0
        for name, ph in phases.items():
            u = (tt / T - ph) % 1.0
            if u >= duty:
                w = math.sin(math.pi * (u - duty) / (1 - duty))
                x, z = x + LEGS[name][0] / 6 * w, z + LEGS[name][1] / 6 * w
            dip += math.exp(-(((u + 0.5) % 1.0 - 0.5) - 0.04) ** 2 / 0.004)
        return x, z, dip

    for name, ph in phases.items():
        leg(p, name, *foot(t / T - ph, g["step"], duty, g["lift"]))
    x, z, dip = lurch(t)
    rot(p, "body", k["lean"] - k["lurch"] * z, 0, k["lurch"] * x)
    pos(p, "body", 0, k["rise"] - k["dip"] * dip, 0)
    strain(p, -k["squash"] * (dip - 0.4))
    x, z, dip = lurch(t - 0.1 * T)
    slosh(p, k["slosh"] * z - 0.4 * k["lean"], -k["slosh"] * x)
    x, z, dip = lurch(t - 0.2 * T)
    rot(p, "head", -0.7 * k["lean"] + k["nod"] * dip + k["lurch"] * z, 0, -1.3 * k["lurch"] * x)
    cork(p, k["cork"] * dip, 4 * k["cork"] * x)
    rot(p, "arm_down", 0, 0, k["flap"] * x)
    rot(p, "fore_down", 0, 1.5 * k["flap"] * z, 0)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, -8 * k["dip"] * dip - k["lean"], 0, 8 * x + s * 3 * dip)
    return p


WALK = dict(T=0.72, step=5.0, duty=0.66, lift=1.8)
RUN = dict(T=0.30, step=8.6, duty=0.44, lift=3.0)
_K_WALK = dict(lean=1.5, lurch=5.0, dip=0.6, rise=0.3, squash=0.5, slosh=6, nod=4, cork=0.4, flap=8)
_K_RUN = dict(lean=11.0, lurch=5.5, dip=1.3, rise=1.4, squash=1.0, slosh=9, nod=8, cork=1.4, flap=16)


def nominal(g):
    """Blocks a second at which the planted pegs keep pace with the ground (EndBrewer.registerControllers)."""
    return g["step"] / (g["duty"] * g["T"]) / 16 * SCALE


def walk(t):
    return waddle(t, WALK, _K_WALK)


def run(t):
    return waddle(t, RUN, _K_RUN)


def swell(t):
    """About to burst (0.6 s): up on its pegs, head thrown back, trembling all over, both hands off its belly; the cork
    rattles under its palm."""
    p = {}
    L = 0.6
    a, b = math.sin(TAU * t / (L / 6)), math.sin(TAU * t / (L / 5) + 1)
    rot(p, "body", 0.9 * a, 1.6 * b, 1.4 * a)
    pos(p, "body", 0, 0.5 + 0.2 * b, 0)
    strain(p, 0.5 + 0.35 * math.sin(TAU * t / (L / 2)))
    slosh(p, 3 * b, 3 * a)
    rot(p, "head", -9 + 2 * b, 3 * a, 3 * b)
    cork(p, 1.4 + 0.7 * a, 5 * b)
    rot(p, "arm_down", -30, 0, -34 + 4 * a)
    rot(p, "fore_down", -20 + 6 * b, 50, 0)
    scl(p, "eye_left", 1.0, 1.15, 1.0)
    scl(p, "eye_right", 1.0, 1.15, 1.0)
    for s, tie in ((1, "tie_l"), (-1, "tie_r")):
        rot(p, tie, -14 + 8 * a, 0, s * 16 + 6 * b)
    return p


def overfill(t):
    """The fourth gunpowder takes (1.3 s): out of the flash it is still as small as it was, balloons past its limit, the head
    is shoved up, the cork leaps and is caught and slammed home; the slam rings through the glass."""
    p = {}
    grow = arrive(t, 0.0, 0.42, 0.35, 2.6, 4.5)
    k = grow - 1
    scl(p, "body", 1 + 0.5 * k, 1 + 0.42 * k, 1 + 0.5 * k)
    scl(p, "head", 1 / (1 + 0.5 * k) ** 0.7, 1 / (1 + 0.42 * k) ** 0.7, 1 / (1 + 0.5 * k) ** 0.7)
    pop = window(t, 0.3, 0.46, 0.6, 0.72)
    cork(p, 5.5 * pop, 14 * pop)
    slam = settle(t, 0.72, 1.0, 3.6, 5.0)
    pos(p, "body", 0, -1.3 * slam, 0)
    strain(p, -1.2 * slam)
    rot(p, "body", 0, 0, 5 * settle(t, 0.42, 1.0, 2.2, 4.0))
    rot(p, "head", -12 * pop + 9 * slam, 0, -4 * settle(t, 0.5, 1.0, 2.2, 4.0))
    slosh(p, 8 * settle(t, 0.3, 1.0, 2.6, 3.5), 8 * settle(t, 0.4, 1.0, 2.2, 3.5))
    out = window(t, 0.1, 0.4, 0.75, 1.1)
    rot(p, "arm_down", -35 * out, 0, -40 * out)
    rot(p, "fore_down", -20 * out, 40 * out, 0)
    fade = 1 - sst(1.05, 1.3, t)
    for chans in p.values():  # what still rings at the end is let go
        for ch, v in chans.items():
            chans[ch] = [1 + (x - 1) * fade for x in v] if ch == "scale" and t > 1.05 else [x * fade for x in v] if ch != "scale" else v
    return p


def jolt(t):
    """Struck (0.4 s): the blow goes round the glass and the cork nearly goes."""
    p = {}
    hit = window(t, 0.0, 0.05, 0.08, 0.4)
    ring = math.sin(TAU * t / 0.13) * hit
    strain(p, -1.4 * hit + 1.2 * ring)
    rot(p, "body", -7 * hit, 0, 5 * ring)
    slosh(p, 9 * hit, 7 * ring)
    rot(p, "head", 12 * hit, 0, -7 * ring)
    cork(p, 2.6 * hit, 8 * ring)
    return p


def main():
    clips = {
        "idle": clip(4.0, idle, fps=20),
        "walk": clip(WALK["T"], walk, fps=40),
        "run": clip(RUN["T"], run, fps=60),
        "swell": clip(0.6, swell, fps=50),
        "overfill": clip(1.3, overfill, loop=False, fps=40),
        "jolt": clip(0.4, jolt, loop=False, fps=50),
    }
    for n in ("idle", "walk", "run", "swell"):
        check_loop(n, clips[n])
    for n, g in (("walk", WALK), ("run", RUN)):
        print("  %-5s planted at %.2f b/s" % (n, nominal(g)))
    write(M, clips)


if __name__ == "__main__":
    main()
