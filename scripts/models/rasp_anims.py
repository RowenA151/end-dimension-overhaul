#!/usr/bin/env python3
"""The Rasp's clips (after rasp.py):  python3 scripts/models/rasp_anims.py

On rock, skin, a dragon or a back it lies on its own belly's plane; the game turns the whole model to the surface, so every
clip here is as on the ground. cling (breathing, a tail that wanders) with cling_bob (push-ups and the throat flag, how it
greets its own kind), cling_look, cling_lick (wipes its eye with its tongue) and cling_fan (airs its ribs); scuttle (a quick
diagonal gait, spine swinging); groom (scrapes with the file under its chin, picks, swallows); ride (flat, legs wide, its
chin over your shoulder) and ride_glide (its fans half open behind you). doze (flat, its tail round it).
One-shots: display (two show off to each other), look_up (something great goes over), leap, land, startle, eat, hurt. In the
air: glide. death: it lets go, folds and rolls over.

Legs that hold on are solved by IK, so feet stay put whatever the body does. +X nose down, +Y to its right, +Z top to its left.
"""
import math

from animcheck import Rig
from animlib import fresh, hand_over, write
from gaitlib import legs_gait, stand_legs
from posekit import TAU, clamp, merge, pose, pos, rot, scl, settle, ss, sst, wave, window

M = "rasp"
rig = Rig(M)
SIDES = (("l", 1), ("r", -1))
LEGS = [[(f"leg_{p}_{s}", [0, 1, 2]), (f"leg_{p}_{s}_foot", [0, 2])] for p, s in (("f", "l"), ("f", "r"), ("b", "l"), ("b", "r"))]
GROUND = 0.0
RIBS = 6
clips = {}


def fan(p, open_, lift=0.0, ripple=None):
    """The ribs, folded back along the flanks (0) to spread wide (1), raised `lift` degrees; ripple(i) adds to a rib's lift."""
    for s, k in SIDES:
        for i in range(RIBS):
            o = clamp(open_ * 1.25 - 0.05 * (RIBS - 1 - i))
            shut = 1 - o
            up = lift * o + (ripple(i) * o if ripple else 0)
            rot(p, f"rib_{i + 1}_{s}", 0, -k * shut * (102 - 11 * i), -k * up + k * shut * (15 + 5 * i))
            rot(p, f"rib_{i + 1}_{s}_tip", 0, -k * shut * 5, -k * up * 0.6 + k * shut * 6)


def tail(p, yaw=lambda i: 0, pitch=lambda i: 0):
    for i in range(4):
        rot(p, f"tail_{i + 1}", pitch(i), yaw(i), 0)


def flag(p, w):
    """The throat flag, swung down and forward (1) or folded up under its chin (0)."""
    rot(p, "flag", -72 * (1 - w), 0, 0)
    scl(p, "flag", 1, 0.35 + 0.65 * w, 0.5 + 0.5 * w)


def base(p, t, L, breath=2, sway=5):
    """What every clip on a surface has: breath, a wandering tail, folded fans."""
    b = math.sin(TAU * breath * t / L)
    scl(p, "body", 1 + 0.025 * b, 1 + 0.05 * b, 1)
    tail(p, lambda i: sway * math.sin(TAU * t / L - 0.7 * i), lambda i: 1.5 * math.sin(TAU * t / L + 1 - 0.6 * i))


def planted(L, P, loop=True, fps=24, taps=()):
    """A clip of pose P(t) with all four feet where they stand."""
    steps = max(12, int(round(L * fps)))
    keys = {(b, ch) for i in range(steps + 1) for b, c in P(L * i / steps).items() for ch in c}
    mods, body = {}, {}
    for b, ch in keys:
        d = (1, 1, 1) if ch == "scale" else (0, 0, 0)
        f = (lambda b, ch, d: lambda t: P(t).get(b, {}).get(ch, d))(b, ch, d)
        mods.setdefault(b, {})[ch] = (lambda f: lambda t, _b: f(t))(f)
        if b in ("root", "body", "hips"):
            body.setdefault(b, {})[ch] = f
    mods.update(stand_legs(rig, LEGS, L, body, steps, GROUND, taps))
    return fresh(L, mods, loop=loop, steps=steps)


def free(L, P, loop=True, fps=24):
    steps = max(12, int(round(L * fps)))
    keys = {(b, ch) for i in range(steps + 1) for b, c in P(L * i / steps).items() for ch in c}
    mods = {}
    for b, ch in keys:
        d = (1, 1, 1) if ch == "scale" else (0, 0, 0)
        mods.setdefault(b, {})[ch] = (lambda b, ch, d: lambda t, _b: P(t).get(b, {}).get(ch, d))(b, ch, d)
    return fresh(L, mods, loop=loop, steps=steps)


# ------------------------------------------------------------------ on a surface
def rest(t, L):
    p = pose()
    base(p, t, L)
    fan(p, 0)
    flag(p, 0)
    pos(p, "body", 0, -0.5 + 0.12 * math.sin(TAU * 2 * t / L), 0)
    return p


def cling(t):
    L = 4.0
    p = rest(t, L)
    rot(p, "head", -4 + 2 * math.sin(TAU * t / L), 6 * math.sin(TAU * t / L + 0.6), 0)
    return p


clips["cling"] = planted(4.0, cling)


def bob(t):
    L = 4.0
    p = cling(t)
    w = window(t, 0.3, 0.7, 3.1, 3.7)
    pump = max(0, math.sin(TAU * 1.4 * (t - 0.6))) * window(t, 0.6, 0.8, 2.5, 2.9)
    pos(p, "body", 0, 1.0 * w * 0.4 + 1.1 * pump, 0)
    rot(p, "body", -7 * w - 5 * pump, 0, 0)
    rot(p, "hips", 6 * w + 4 * pump, 0, 0)
    rot(p, "neck", -8 * w, 0, 0)
    rot(p, "head", 8 * w + 5 * pump, 0, 0)
    q = window(t, 0.6, 0.85, 2.7, 3.2)
    p["flag"] = {}
    flag(p, clamp(q * (0.75 + 0.25 * math.cos(TAU * 1.4 * (t - 0.6)))))
    tail(p, lambda i: 0, lambda i: -5 * w)
    return p


clips["cling_bob"] = planted(4.0, bob, loop=False)


def look(t):
    p = cling(t)
    a = window(t, 0.4, 0.55, 1.4, 1.55)       # snaps from one thing to the next, as a lizard does
    b = window(t, 1.5, 1.65, 2.5, 2.65)
    c = window(t, 2.6, 2.75, 3.3, 3.6)
    rot(p, "neck", -6 * a, -20 * a + 24 * b + 6 * c, 0)
    rot(p, "head", -6 * a - 18 * c, -30 * a + 32 * b, 14 * b - 16 * a)
    rot(p, "body", 0, -4 * a + 5 * b, 0)
    return p


clips["cling_look"] = planted(4.0, look, loop=False)


def lick(t):
    p = cling(t)
    w = window(t, 0.5, 0.8, 1.7, 2.1)
    out = window(t, 0.75, 0.95, 1.5, 1.7)
    rot(p, "head", -10 * w, 12 * w, 16 * w)
    rot(p, "jaw", 24 * out, 0, 0)
    rot(p, "tongue", -46 * out + 14 * out * math.sin(TAU * 2.2 * t), 30 * out * math.sin(TAU * 1.6 * (t - 0.7)), 0)
    pos(p, "tongue", 0, 0.5 * out, -1.6 * out)
    q = window(t, 2.3, 2.45, 2.6, 2.8)
    rot(p, "jaw", 14 * q, 0, 0)
    rot(p, "head", 10 * q, 0, 0)
    return p


clips["cling_lick"] = planted(4.0, lick, loop=False)


def air_fan(t):
    p = cling(t)
    w = window(t, 0.4, 1.1, 2.7, 3.5)
    for b in [b for b in p if b.startswith("rib_")]:
        p[b] = {}
    fan(p, 0.95 * w, 10, lambda i: 7 * math.sin(TAU * 1.5 * t - 0.8 * i))
    pos(p, "body", 0, 0.7 * w, 0)
    rot(p, "body", -4 * w, 0, 0)
    rot(p, "head", -8 * w, 0, 0)
    return p


clips["cling_fan"] = planted(4.0, air_fan, loop=False)


# ------------------------------------------------------------------ company
def display(t):
    """Two face each other: four hard push-ups with the flag snapped down on each, then a hold, reared high."""
    L = 2.4
    p = rest(t, L)
    w = window(t, 0, 0.2, 2.0, 2.4)
    pump = max(0, math.sin(TAU * 2.2 * (t - 0.2))) * window(t, 0.2, 0.3, 1.8, 2.05)
    hold = window(t, 1.75, 1.95, 2.15, 2.4)
    pos(p, "body", 0, 0.5 * w + 1.5 * pump + 1.1 * hold, 0)
    rot(p, "body", -8 * w - 7 * pump - 6 * hold, 0, 0)
    rot(p, "hips", 7 * w + 5 * pump + 4 * hold, 0, 0)
    rot(p, "neck", -10 * w, 0, 0)
    rot(p, "head", 10 * w + 5 * pump, 0, 0)
    p["flag"] = {}
    flag(p, clamp(0.45 * w + 0.6 * pump + 0.7 * hold))
    tail(p, lambda i: 9 * w * math.sin(TAU * 1.1 * t - 0.8 * i), lambda i: -6 * w)
    return p


clips["display"] = planted(2.4, display, loop=False)


def look_up(t):
    """A Veilwing goes over: it presses itself flat and follows it with its head laid on one side, one eye to the sky."""
    L = 2.2
    p = rest(t, L)
    w = window(t, 0, 0.12, 1.8, 2.2)
    pos(p, "body", 0, -0.5 * w, 0)
    rot(p, "neck", -12 * w, 16 * w * math.sin(TAU * (t - 0.4) / 3.2), 0)
    rot(p, "head", -10 * w, 0, 44 * w)
    tail(p, lambda i: 0, lambda i: 1.5 * w)
    return p


clips["look_up"] = planted(2.2, look_up, loop=False)


def drowsy(t, L):
    p = pose()
    b = math.sin(TAU * t / L)
    scl(p, "body", 1 + 0.03 * b, 1 + 0.08 * b, 1)
    fan(p, 0)
    flag(p, 0)
    pos(p, "body", 0, -1.0 + 0.1 * b, 0)
    rot(p, "neck", 8, 14, 0)
    rot(p, "head", 6, 18, 6)
    # its tail curled round beside it
    tail(p, lambda i: 20 + 3 * i + 1.5 * math.sin(TAU * t / L - 0.7 * i), lambda i: -1)
    return p


def doze(t):
    return drowsy(t, 5.0)


clips["doze"] = planted(5.0, doze)

SCUTTLE = 0.4


def scuttle(t):
    a = TAU * t / SCUTTLE
    p = pose()
    fan(p, 0)
    flag(p, 0)
    pos(p, "body", 0.5 * math.sin(a), -0.2 + 0.18 * math.sin(2 * a), 0)
    rot(p, "body", 0, 9 * math.sin(a), 3 * math.cos(a))
    rot(p, "hips", 0, -17 * math.sin(a), 0)
    rot(p, "neck", -6, -6 * math.sin(a), 0)
    rot(p, "head", 2, -4 * math.sin(a), 0)
    tail(p, lambda i: 13 * math.sin(a - 0.9 * (i + 1)), lambda i: -3)
    return p


body = {b: {ch: (lambda b, ch: lambda t: scuttle(t)[b][ch])(b, ch) for ch in scuttle(0)[b]} for b in ("body", "hips")}
gait = legs_gait(rig, SCUTTLE, LEGS, [0.0, 0.5, 0.5, 0.0], 0.55, 24, pose=body, stride=4.2, lift=1.5, ground=GROUND, spread=0.6)
mods = {b: {ch: (lambda b, ch: lambda t, _b: scuttle(t)[b][ch])(b, ch) for ch in c} for b, c in scuttle(0).items()}
mods.update(gait)
clips["scuttle"] = fresh(SCUTTLE, mods, steps=24)


def groom(t):
    """Two scrapes of the chin, a tug, and a swallow with its head up."""
    L = 3.0
    p = rest(t, L)
    down = window(t, 0.1, 0.35, 1.9, 2.15)
    rub = math.sin(TAU * 3.0 * (t - 0.3)) * window(t, 0.3, 0.45, 1.3, 1.5)
    tug = window(t, 1.5, 1.65, 1.75, 1.95)
    gulp = window(t, 2.15, 2.35, 2.6, 2.95)
    chew = max(0, math.sin(TAU * 4 * t)) * window(t, 2.0, 2.1, 2.6, 2.8)
    pos(p, "body", 0, 0.5 * down, 1.0 * rub + 0.9 * tug)
    rot(p, "body", 8 * down, 0, 0)
    rot(p, "neck", 16 * down - 14 * gulp, 0, 9 * tug)
    rot(p, "head", 12 * down - 16 * gulp, 5 * rub, 12 * tug)
    rot(p, "jaw", 20 * window(t, 1.38, 1.5, 1.56, 1.64) + 13 * chew, 0, 0)
    tail(p, lambda i: -6 * rub, lambda i: -4 * tug)
    return p


clips["groom"] = planted(3.0, groom)


def ride(t):
    L = 4.0
    p = rest(t, L)
    pos(p, "body", 0, -0.5, 0)
    rot(p, "neck", -12, 0, 0)
    rot(p, "head", 14 + 3 * math.sin(TAU * t / L), 12 * math.sin(TAU * t / L), 0)
    tail(p, lambda i: 4 * math.sin(TAU * t / L - i), lambda i: 0)
    return p


clips["ride"] = planted(4.0, ride)


def ride_glide(t):
    L = 1.2
    p = pose()
    flag(p, 0)
    fan(p, 0.7, 6, lambda i: 6 * math.sin(TAU * 2 * t / L - 0.7 * i))
    pos(p, "body", 0, -0.7, 0)
    rot(p, "neck", 4, 0, 0)
    rot(p, "head", -6, 0, 0)
    tail(p, lambda i: 5 * math.sin(TAU * t / L - 0.9 * i), lambda i: 2 * math.sin(TAU * 2 * t / L - 0.9 * i))
    return p


clips["ride_glide"] = planted(1.2, ride_glide)


# ------------------------------------------------------------------ in the air
def tucked(p, w):
    """Forelegs out along the ribs it holds, hind legs trailing."""
    for s, k in SIDES:
        rot(p, f"leg_f_{s}", 0, -k * 28 * w, -k * 6 * w)
        rot(p, f"leg_f_{s}_foot", 0, 0, k * 52 * w)
        rot(p, f"leg_b_{s}", 0, k * 0 - k * 42 * w, k * 8 * w)
        rot(p, f"leg_b_{s}_foot", 58 * w, 0, 0)


def glide(t):
    L = 1.2
    p = pose()
    flag(p, 0)
    fan(p, 1, 9, lambda i: 5 * math.sin(TAU * 2 * t / L - 0.8 * i))
    tucked(p, 1)
    pos(p, "body", 0, 0.25 * math.sin(TAU * t / L), 0)
    rot(p, "neck", -6, 0, 0)
    rot(p, "head", 2 + 2 * math.sin(TAU * t / L), 0, 0)
    tail(p, lambda i: 4 * math.sin(TAU * t / L - 0.9 * i), lambda i: -3 + 3 * math.sin(TAU * t / L - 0.8 * i))
    return p


clips["glide"] = free(1.2, glide)


def leap(t):
    """Coils, kicks off and snaps its fans open: over in half a second, into glide."""
    p = pose()
    flag(p, 0)
    coil = window(t, 0, 0.08, 0.1, 0.18)
    go = sst(0.1, 0.3, t)
    fan(p, sst(0.12, 0.36, t), 9 + 34 * window(t, 0.15, 0.28, 0.3, 0.5))
    tucked(p, go)
    pos(p, "body", 0, -1.0 * coil, 1.2 * coil)
    rot(p, "body", 6 * coil - 10 * window(t, 0.12, 0.22, 0.28, 0.5), 0, 0)
    rot(p, "neck", -6 * go, 0, 0)
    tail(p, lambda i: 0, lambda i: 14 * coil - 12 * window(t, 0.12 + 0.03 * i, 0.24 + 0.03 * i, 0.26 + 0.03 * i, 0.5) - 3 * go)
    return p


clips["leap"] = free(0.5, leap, loop=False)


def land(t):
    """Fans cupped to brake, four feet slap down at 0.12 s, the body squashes and the ribs shut."""
    p = pose()
    flag(p, 0)
    hit = 0.12
    fan(p, 1 - sst(0.14, 0.42, t), 30 * (1 - ss(0.05, 0.25, t)))
    tucked(p, 1 - ss(0, hit, t))
    sq = window(t, hit - 0.04, hit + 0.05, hit + 0.07, 0.4)
    pos(p, "body", 0, -0.5 * ss(0, hit, t) - 0.7 * sq, 0)
    rot(p, "body", -12 * (1 - ss(0, hit, t)), 0, 0)
    rot(p, "head", 12 * sq, 0, 0)
    tail(p, lambda i: 0, lambda i: 9 * sq + settle(t, hit + 0.04 * i, 7, 3, 7))
    return p


clips["land"] = free(0.6, land, loop=False)


def startle(t):
    p = pose()
    w = window(t, 0, 0.08, 0.45, 0.8)
    base(p, t, 0.8, breath=2, sway=0)
    fan(p, w, 38)
    flag(p, w)
    pos(p, "body", 0, -0.5 + 1.5 * w, 0.8 * w)
    rot(p, "body", -14 * w, 0, 0)
    rot(p, "jaw", 34 * w, 0, 0)
    rot(p, "head", -12 * w, 0, 0)
    tail(p, lambda i: 8 * w * math.sin(TAU * 5 * t - i), lambda i: -8 * w)
    return p


clips["startle"] = planted(0.8, startle, loop=False)


def eat(t):
    p = pose()
    base(p, t, 1.2, breath=1, sway=3)
    fan(p, 0)
    snap = window(t, 0.05, 0.16, 0.18, 0.3)
    chew = max(0, math.sin(TAU * 3.4 * (t - 0.3))) * window(t, 0.3, 0.35, 0.9, 1.0)
    flag(p, 0.5 * window(t, 0.8, 0.95, 1.0, 1.2))
    pos(p, "body", 0, -0.5, -0.8 * snap)
    rot(p, "neck", -10 * window(t, 0.2, 0.4, 0.9, 1.2), 0, 0)
    rot(p, "head", -6 * snap + 5 * chew, 0, 0)
    rot(p, "jaw", 32 * snap + 16 * chew, 0, 0)
    return p


clips["eat"] = planted(1.2, eat, loop=False)


def hurt(t):
    p = pose()
    w = window(t, 0, 0.06, 0.1, 0.4)
    rot(p, "body", -8 * w, 10 * w, 12 * w)
    rot(p, "head", -10 * w, -14 * w, 0)
    rot(p, "jaw", 26 * w, 0, 0)
    tail(p, lambda i: 14 * w * math.cos(1.2 * i), lambda i: -6 * w)
    return p


clips["hurt"] = free(0.4, hurt, loop=False)


def death(t):
    """It goes stiff, its fans fall shut, and it rolls over onto its back with its feet drawn in."""
    p = pose()
    flag(p, 0.6 * window(t, 0, 0.1, 0.3, 0.7))
    fan(p, 0.8 * window(t, 0, 0.1, 0.2, 0.6), 30)
    r = sst(0.15, 0.6, t)
    rot(p, "root", 0, 0, 180 * r + settle(t, 0.6, 7, 2.5, 6))
    pos(p, "root", 0, 3.3 * r + 2.6 * window(t, 0.12, 0.35, 0.36, 0.6), 0)
    for s, k in SIDES:
        for part in "fb":
            curl = ss(0.5, 0.95, t)
            rot(p, f"leg_{part}_{s}", 0, 0, -k * 34 * curl)
            rot(p, f"leg_{part}_{s}_foot", 0, 0, k * 50 * curl)
    rot(p, "head", -14 * r, 8 * r, 0)
    rot(p, "jaw", 18 * ss(0.4, 0.8, t), 0, 0)
    tail(p, lambda i: 10 * r * (1 if i % 2 else 0.4), lambda i: 6 * window(t, 0.6, 0.7, 0.75, 1.1))
    return p


clips["death"] = free(1.0, death, loop="hold")

write(M, clips)
