#!/usr/bin/env python3
"""What the Tear Frog, Tear Cube, Knucklebone, Rasp and Lith and the fish of the sky and the deep do about a player
(alive/antic/WaterAntics), and what they do at their meetings (alive/Encounters: duet, ferry, fetch, race). Each clip leaves
the creature's main idle and comes back to it (moments.Moments), big enough to read from six blocks off: it gathers the
other way first, goes past where it means to stop, holds, and lets go.

Run after the creature's own scripts, which write its file afresh:  python3 scripts/models/water_antics.py [model ...]
Directions in the JSON: +X nose-down, +Y to the creature's right, +Z leans its top to its left.
"""
import math
import sys

import fish_moods as fish
import skyfish_moods as sky
from animlib import TAU, base_of, bump, write
from clipends import unwind
from moments import Moments, arc, snap
from posekit import pos, rot, scl, settle, ss, sst, window
from tear_cube_moods import body, drips, lean, spread

SIDES = (("left", 1), ("right", -1))
LR = (("l", 1), ("r", -1))


def ring(t, t0, amp=1.0, freq=2.8, decay=4.5):
    """What is left of a move after t0, dying away."""
    return settle(t, t0, amp, freq, decay)


def look(t, a, b, c, d):
    """To its left by a..b, over to its right by c, and back to the middle by d: 1, then -1, then 0."""
    return sst(a, b, t) - 2 * sst(b + 0.25 * (c - b), c, t) + sst(c + 0.4 * (d - c), d, t)


def chain(p, bones, fn, t, x=0.0, y=0.0, z=0.0, lag=0.06, grow=0.15):
    """fn(t) running down a chain, later and larger from joint to joint."""
    for i, b in enumerate(bones):
        v = fn(t - lag * i) * (1 + grow * i)
        rot(p, b, x * v, y * v, z * v)


def still(clip, model, over):
    """Every part that the clip `over` moves and this one doesn't, held where it rests: for one played while the game has it walking."""
    for b, ch in base_of(model, over).tracks:
        rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
        clip["bones"].setdefault(b, {}).setdefault(ch, {"0.0": {"post": {"vector": rest}}})
    return clip


# ================================================================ the Tear Frog
FROG_LEGS = [[("thigh_" + s, (0, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s, _ in SIDES] \
    + [[("arm_" + s, (0, 2)), ("hand_" + s, (0, 1, 2))] for s, _ in SIDES]


def sacs(p, fn, t, lag=0.07, wide=1.0):
    """The sacs on its back swelled by fn, one after the other."""
    for i, b in enumerate(("sac_mid", "sac_left", "sac_right")):
        v = fn(t - lag * i)
        scl(p, b, 1 + wide * v, 1 + 1.25 * wide * v, 1 + wide * v)


def throat(p, v):
    scl(p, "throat", 1 + 0.45 * v, 1 + 0.8 * v, 1 + 0.7 * v)
    pos(p, "throat", 0, -0.5 * v, -0.5 * v)


def lids(p, v, up=0.0):
    """A frog shuts its eyes by drawing them down into its head."""
    for s, _ in SIDES:
        pos(p, f"eye_{s}", 0, -1.5 * v + up, 0.2 * v)


def frog_seen(t):
    """Somebody: it goes flat as a stone, eyes only; then heaves itself up on all four legs and swells, back and throat, half
    as big again, rocks over from one side to the other so that they see how big, and lets the air go."""
    p = {}
    flat = window(t, 0.0, 0.18, 0.5, 0.72)
    up = sst(0.52, 0.86, t) * (1 - sst(2.15, 2.6, t))
    over = ring(t, 0.86, 1, 2.6, 4) * (1 - ss(2.0, 2.3, t))
    x = look(t, 0.95, 1.2, 1.7, 2.2)
    air = lambda u: (0.44 * sst(0.55, 0.95, u) + 0.14 * ring(u, 0.95, 1, 2.8, 3.5)) * (1 - sst(2.1, 2.45, u)) - 0.12 * window(u, 0.0, 0.18, 0.5, 0.7)
    out = ring(t, 2.5, 1, 4, 6) * (1 - ss(2.75, 2.9, t))
    pos(p, "body", 1.2 * x, -1.9 * flat + 2.9 * up + 0.5 * over - 0.5 * out, 0.4 * flat)
    rot(p, "body", 4 * flat - 9 * up - 3 * over, 4 * x, 13 * x * up)
    rot(p, "head", -3 * flat + 9 * up, 8 * x, -9 * x * up)
    scl(p, "body", 1 + 0.10 * up + 0.05 * flat, 1 + 0.05 * up - 0.10 * flat, 1 + 0.06 * up)
    sacs(p, air, t)
    throat(p, 0.9 * up + 0.3 * over)
    lids(p, 0.15 * up, 0.7 * flat)
    rot(p, "jaw", 9 * window(t, 2.15, 2.3, 2.45, 2.7))
    return p


def frog_bow(t):
    """Its chin goes down to the ground and its eyes sink in; it stays there, its throat filling once, slow and full; then
    one eye comes up, and the other, and the rest of it."""
    p = {}
    lift = window(t, 0.0, 0.2, 0.24, 0.5)
    down = sst(0.22, 0.62, t) * (1 - sst(2.0, 2.5, t))
    fill = window(t, 0.85, 1.25, 1.45, 1.85)
    pos(p, "body", 0, 1.4 * lift - 0.9 * down + 0.35 * fill, 0.5 * down - 0.4 * lift)
    rot(p, "body", -9 * lift + 17 * down - 3 * fill, 0, 0)
    rot(p, "head", -7 * lift + 8 * down - 5 * fill, 0, 5 * window(t, 1.75, 1.95, 2.05, 2.4))
    throat(p, 0.95 * fill - 0.2 * down)
    sacs(p, lambda u: 0.30 * window(u, 0.95, 1.4, 1.5, 2.0) - 0.08 * window(u, 0.3, 0.6, 0.8, 1.1), t, 0.06)
    for (s, _), late in zip(SIDES, (0.0, 0.32)):
        pos(p, f"eye_{s}", 0, -1.7 * window(t, 0.3, 0.55, 1.62 + late, 1.8 + late) + 0.5 * bump(1.9 + late, 0.14)(t), 0)
    return p


def frog_treat(t):
    """Chorus Fruit: its eyes come up, it draws itself back on its haunches and creeps up tall, head going from side to side
    after it; out goes the tongue, short of it; and it gulps down nothing at all, eyes shut."""
    p = {}
    want = sst(0.05, 0.5, t) * (1 - sst(1.36, 1.5, t))
    x = look(t, 0.25, 0.55, 0.95, 1.25) * want
    back = window(t, 1.1, 1.34, 1.38, 1.46)
    hit = snap(t, 1.4, 0.06, 0.1) * (1 - sst(1.56, 1.76, t))
    gulp = bump(1.98, 0.13)(t) + 0.8 * bump(2.28, 0.12)(t)
    pos(p, "body", 0.8 * x, 1.5 * want - 1.0 * back + 0.3 * hit - 0.9 * gulp, 1.5 * back - 1.5 * hit + 0.5 * want)
    rot(p, "body", -13 * want - 5 * back + 14 * hit + 5 * gulp, 5 * x, 0)
    rot(p, "head", 6 * want - 7 * hit + 11 * gulp, 26 * x, 11 * x)
    rot(p, "jaw", 7 * want * (0.5 + 0.5 * math.sin(TAU * t / 0.42)) + 32 * snap(t, 1.36, 0.06, 0.1) * (1 - sst(1.66, 1.8, t)))
    out = snap(t, 1.41, 0.05, 0.05) * (1 - sst(1.54, 1.70, t))
    scl(p, "tongue", 1, 1, 1 + 5.5 * out)
    rot(p, "tongue", -44 * out, 30 * out) # to one side, or whoever stands before it sees only the tip
    pos(p, "tongue", 0, 1.1 * out, -0.6 * out)
    lids(p, min(1.0, gulp), 0.8 * want)
    throat(p, 0.7 * gulp + 0.25 * want)
    sacs(p, lambda u: 0.16 * want + 0.2 * ring(u, 1.48, 1, 3, 5) * (1 - ss(2.2, 2.5, u)), t)
    return p


def frog_jump(t):
    """You can: so can it. Down on its hocks, up, higher than itself, legs trailing; it lands all belly, the sacs come down after
    it, and it sits there as if nothing had been."""
    p = {}
    low = window(t, 0.0, 0.3, 0.36, 0.46)
    air = arc(t, 0.42, 1.02)
    hit = window(t, 0.99, 1.06, 1.12, 1.36)
    wob = ring(t, 1.12, 1, 3.6, 4.2) * (1 - ss(1.75, 1.95, t))
    pos(p, "root", 0, 15.5 * air, 0)
    pos(p, "body", 0, -1.9 * low - 2.0 * hit + 0.7 * wob, 0.5 * low)
    rot(p, "root", -15 * math.cos(math.pi * min(1, max(0, (t - 0.42) / 0.6))) * air ** 0.5 if 0.42 < t < 1.02 else 0, 0, 0)
    rot(p, "body", -8 * low + 3 * wob, 0, 0)
    rot(p, "head", -9 * low - 7 * air + 9 * hit - 5 * wob, 0, 0)
    scl(p, "body", 1 + 0.09 * hit - 0.05 * air, 1 - 0.17 * hit + 0.09 * air + 0.05 * wob, 1 + 0.07 * hit)
    sacs(p, lambda u: 0.10 * window(u, 0.0, 0.3, 0.36, 0.5) - 0.16 * window(u, 0.42, 0.55, 0.6, 0.8) + 0.26 * window(u, 0.7, 0.92, 0.98, 1.08)
         - 0.24 * window(u, 1.02, 1.1, 1.14, 1.3) + 0.2 * ring(u, 1.2, 1, 3.4, 4) * (1 - ss(1.75, 1.92, u)), t, 0.03)
    fly = window(t, 0.44, 0.54, 0.72, 0.96)
    for s, k in SIDES:
        rot(p, f"thigh_{s}", 56 * fly, 0, -k * 9 * fly)
        rot(p, f"shin_{s}", 44 * fly, 0, 0)
        rot(p, f"foot_{s}", 60 * fly, 0, 0)
        rot(p, f"arm_{s}", 26 * fly - 34 * window(t, 0.74, 0.9, 0.97, 1.04), 0, k * 12 * fly)
    lids(p, 0.8 * hit + 0.9 * bump(1.7, 0.09)(t), 0.5 * low)
    throat(p, 0.5 * hit + 0.3 * wob)
    return p


def duet_call(t):
    """Its turn: up on its arms, chin out, and its whole front goes into it: one long swell with two beats on the end, and it
    leans into the other as it stops, to hear."""
    p = {}
    in_ = window(t, 0.0, 0.22, 0.26, 0.42)
    call = sst(0.28, 0.5, t) * (1 - sst(1.42, 1.68, t))
    beat = bump(1.0, 0.1)(t) + bump(1.28, 0.1)(t)
    lean = window(t, 1.6, 1.85, 1.95, 2.2)
    pos(p, "body", 0, -1.2 * in_ + 2.5 * call - 0.5 * beat, 0.8 * in_ - 0.8 * call - 1.0 * lean)
    rot(p, "body", 5 * in_ - 19 * call + 4 * beat + 7 * lean, 0, 0)
    rot(p, "head", 8 * in_ - 3 * call + 6 * beat, 0, 14 * lean)
    throat(p, 1.15 * call + 0.35 * beat - 0.3 * in_)
    sacs(p, lambda u: 0.26 * sst(0.35, 0.65, u) * (1 - sst(1.45, 1.75, u)) + 0.13 * (bump(1.02, 0.1)(u) + bump(1.3, 0.1)(u)), t, 0.05)
    lids(p, 0.9 * call, 0.5 * lean)
    return p


def duet_listen(t):
    """The other's turn: it settles low with its head on one side, and its throat goes along without a sound, a little late; at
    the end it sits up."""
    p = {}
    on = sst(0.05, 0.4, t) * (1 - sst(1.5, 1.95, t))
    go = lambda u: 1.6 * max(0.0, math.sin(TAU * u / 0.5)) * window(u, 0.4, 0.6, 1.3, 1.5)
    pos(p, "body", 0.7 * on, -1.1 * on + 0.3 * go(t), 0)
    rot(p, "body", 3 * on, -7 * on, 6 * on)
    rot(p, "head", 2 * on - 6 * bump(1.75, 0.2)(t), -8 * on, 19 * on + 4 * go(t - 0.1))
    throat(p, 0.4 * go(t))
    sacs(p, lambda u: 0.14 * go(u - 0.15), t, 0.09)
    lids(p, 0.8 * bump(0.95, 0.1)(t), 0.5 * on)
    return p


def ferry_perch(t):
    """Up on the bone, and the bone gives: it spreads its legs, tips one way, too far the other, eyes wide; then it has it, and
    settles down as if it had always sat there."""
    p = {}
    hit = window(t, 0.0, 0.08, 0.14, 0.3)
    sway = math.sin(TAU * (t - 0.15) / 0.72) * window(t, 0.18, 0.35, 0.9, 1.45)
    sit = bump(1.72, 0.22)(t)
    pos(p, "body", 1.3 * sway, -1.6 * hit - 1.1 * sit, 0)
    rot(p, "body", 5 * sway, 0, 13 * sway)
    rot(p, "head", -6 * hit - 4 * sway, 0, -22 * sway)
    sacs(p, lambda u: 0.2 * abs(math.sin(TAU * (u - 0.2) / 0.72)) * window(u, 0.2, 0.35, 0.9, 1.4) + 0.12 * bump(1.75, 0.2)(u), t, 0.08)
    lids(p, 0.9 * sit, 0.8 * window(t, 0.1, 0.25, 1.2, 1.5))
    throat(p, 0.4 * sit)
    return p


def ferry_ride(t):
    """Carried: high on its arms, chin up like something that owns the place, swaying with each step under it, and it looks
    down over one side and over the other at the ground going by."""
    p = {}
    up = sst(0.0, 0.45, t) * (1 - sst(3.4, 3.9, t))
    x = look(t, 0.6, 1.0, 2.1, 3.1)
    step = math.sin(TAU * t / 0.62) * window(t, 0.2, 0.6, 3.2, 3.7)
    pos(p, "body", 0.4 * step, 0.3 * up + 0.3 * abs(step), 0.3 * up)
    rot(p, "body", -8 * up, 0, 5 * step + 5 * x)
    rot(p, "head", 5 * up + 13 * abs(x), 34 * x, 12 * x - 4 * step)
    sacs(p, lambda u: 0.13 * up + 0.08 * math.sin(TAU * u / 0.62), t, 0.1)
    throat(p, 0.35 * up + 0.25 * bump(1.55, 0.25)(t))
    lids(p, 0.9 * bump(1.5, 0.09)(t), 0.4 * up)
    return p


def tear_frog():
    m = Moments("tear_frog", "idle", legs=FROG_LEGS)
    write("tear_frog", {
        "seen_swell": m.once(2.9, frog_seen), "bow_sink": m.once(2.6, frog_bow), "treat_tongue": m.once(2.5, frog_treat),
        "jump_answer": hop(m, 2.0, frog_jump, 0.40, 1.03),
        "duet_call": m.once(2.25, duet_call), "duet_listen": m.once(2.0, duet_listen), "ferry_perch": m.once(2.0, ferry_perch),
        "ferry_ride": still(still(m.once(4.0, ferry_ride), "tear_frog", "walk"), "tear_frog", "hop_fast"),
    })


def hop(m, length, fn, up, down):
    """As m.once, but between `up` and `down` its feet are off the ground, and go with it."""
    legs, free = m.legs, m.once(length, fn, plant=False)
    held = m.once(length, lambda t: {b: v for b, v in fn(t).items() if b != "root" and (up > t or t > down or not b.startswith(("thigh", "shin", "foot", "arm", "hand", "leg")))})
    own = {b for leg in legs for b, _ in leg}
    out = {"loop": held.get("loop", False)} if "loop" in held else {}
    out.update({k: v for k, v in held.items() if k != "bones"})
    out["bones"] = {}
    for b in set(free["bones"]) | set(held["bones"]):
        if b not in own:
            out["bones"][b] = free["bones"].get(b, held["bones"].get(b))
            continue
        out["bones"][b] = {}
        for ch in set(free["bones"].get(b, {})) | set(held["bones"].get(b, {})):
            f, h = free["bones"].get(b, {}).get(ch), held["bones"].get(b, {}).get(ch)
            f, h = f or h, h or f
            keys = sorted(set(f) | set(h), key=float)
            at = lambda q, k: (q.get(k) or q[min(q, key=lambda z: abs(float(z) - float(k)))])["post"]["vector"]
            out["bones"][b][ch] = {k: {"post": {"vector": [round(x + ss(up - 0.04, up + 0.05, float(k)) * (1 - ss(down - 0.05, down + 0.02, float(k))) * (y - x), 3)
                                                          for x, y in zip(at(h, k), at(f, k))]}, "lerp_mode": "catmullrom"} for k in keys}
    return out


# ================================================================ the Tear Cube
def cube_seen(t):
    """It has no face: the core comes to the front of it and looks. The whole cube is drawn up tall and hung over toward them on
    its front edge, leaning round to one side and to the other, the core sliding along the skin after them; and it drops back flat."""
    p = {}
    dip = window(t, 0.0, 0.16, 0.2, 0.4)
    up = sst(0.2, 0.58, t) * (1 - snap(t, 2.06, 0.13, 0.0))
    x = look(t, 0.6, 0.9, 1.5, 2.0) * up
    core = sst(0.3, 0.66, t) * (1 - sst(2.06, 2.36, t))
    wob = ring(t, 2.18, 1, 3.6, 4.5) * (1 - ss(2.6, 2.78, t))
    body(p, -0.26 * dip + 0.42 * up - 0.24 * wob, 0.4 * wob, 1.0 * x, -0.5 * core)
    lean(p, 15 * up - 6 * dip, 15 * x)
    pos(p, "core", 0.7 * look(t - 0.1, 0.6, 0.9, 1.5, 2.0) * core, 0.8 * core, -0.3 * core)
    scl(p, "core", *[1 + 0.2 * core + 0.1 * bump(1.2, 0.12)(t)] * 3)
    spread(p, -0.35 * core + 0.6 * wob, 0.2 * core)
    drips(p, 1 - 0.2 * up, 1 + 1.6 * up)
    return p


def cube_bow(t):
    """It lets itself go: down and out over the ground like something spilt, the core sunk to the bottom of it; one slow ripple;
    then all of it runs together again and stands up, too tall, and shakes."""
    p = {}
    up0 = window(t, 0.0, 0.16, 0.2, 0.36)
    flat = sst(0.2, 0.6, t) * (1 - sst(1.5, 1.8, t))
    slow = math.sin(TAU * (t - 0.7) / 0.7) * window(t, 0.6, 0.8, 1.2, 1.5)
    wob = ring(t, 1.72, 1, 2.8, 3.6) * (1 - ss(2.3, 2.48, t))
    body(p, 0.16 * up0 - 0.60 * flat + 0.05 * slow + 0.34 * wob, 0.0)
    rot(p, "shell", 2.5 * slow, 0, 2.5 * math.cos(TAU * (t - 0.7) / 0.7) * window(t, 0.6, 0.8, 1.2, 1.5))
    pos(p, "inner", 0, 0.7 * wob, 0)
    scl(p, "core", 1 + 0.25 * flat, 1 - 0.1 * flat + 0.15 * wob, 1 + 0.25 * flat)
    drips(p, 1 + 0.5 * flat, 1 - 0.7 * flat)
    lean(p, 0, 7 * math.sin(TAU * t / 0.22) * window(t, 1.95, 2.02, 2.15, 2.35))
    return p


def cube_jump(t):
    """It answers a jump with the same: down, up long and thin, round once in the air, a splat that opens it wide, and one more
    small one off the rebound."""
    p = {}
    low = window(t, 0.0, 0.2, 0.26, 0.36)
    a, b = arc(t, 0.3, 0.92), arc(t, 1.12, 1.48)
    hit, hit2 = window(t, 0.89, 0.95, 1.0, 1.12), window(t, 1.45, 1.51, 1.54, 1.66)
    long_ = window(t, 0.28, 0.36, 0.44, 0.64) + 0.6 * window(t, 0.66, 0.8, 0.86, 0.92)
    wob = ring(t, 1.6, 1, 3.8, 5) * (1 - ss(1.9, 2.05, t))
    body(p, -0.40 * low + 0.42 * long_ - 0.50 * hit + 0.18 * b - 0.32 * hit2 + 0.17 * wob, -0.8 * window(t, 0.3, 0.38, 0.46, 0.6) + 0.9 * window(t, 0.6, 0.78, 0.9, 0.96) - 0.7 * wob)
    pos(p, "root", 0, 9 * a + 3.5 * b, 0)
    for part, late in (("shell", 0.0), ("inner", 0.12)):  # on these two, not the root: the idle has them back at once
        rot(p, part, 0, 360 * sst(0.3 + late, 0.9 + late, t), 0)
    rot(p, "root", 0, 0, 12 * b * math.cos(math.pi * (t - 1.12) / 0.36))
    scl(p, "core", *[1 + 0.25 * a + 0.2 * hit] * 3)
    spread(p, 0.9 * hit + 0.3 * a, 0.4 * a)
    drips(p, 1 + 0.9 * (hit + hit2), 1 + 2.4 * a - 0.6 * hit)
    return p


def cube_treat(t):
    """A bottle: it knows what goes in those. It starts, draws in to two thirds of itself, tilts away with its core pressed to
    the far side, and shivers there; the core steals back for a look, and is gone again; then it dares to be its own size."""
    p = {}
    start = window(t, 0.0, 0.08, 0.16, 0.3)
    small = sst(0.16, 0.42, t) * (1 - sst(2.3, 2.65, t))
    peep = window(t, 1.35, 1.6, 1.75, 1.84)
    shiver = math.sin(TAU * t / 0.085) * (window(t, 0.4, 0.5, 1.25, 1.4) + 0.8 * window(t, 1.85, 1.9, 2.15, 2.3))
    wob = ring(t, 2.6, 1, 4, 6) * (1 - ss(2.8, 2.95, t))
    body(p, 0.3 * start + 0.10 * small + 0.02 * shiver - 0.12 * wob, 0, 0.35 * shiver, 1.3 * small - 2.0 * peep)
    scl(p, "shell", 1 - 0.28 * small, 1 - 0.28 * small, 1 - 0.28 * small)
    scl(p, "inner", 1 - 0.28 * small, 1 - 0.28 * small, 1 - 0.28 * small)
    pos(p, "inner", 0, -1.2 * small, 0)
    lean(p, -7 * start - 13 * small + 9 * peep, 1.6 * shiver)
    scl(p, "core", *[1 + 0.4 * peep - 0.2 * small + 0.25 * start] * 3)
    drips(p, 1 - 0.3 * small, 1 + 0.8 * start)
    return p


def tear_cube():
    m = Moments("tear_cube", "idle")
    write("tear_cube", {n: m.once(length, fn, fps=40, ease=0.08) for n, length, fn in
                        (("seen_core", 2.8, cube_seen), ("bow_spill", 2.5, cube_bow), ("jump_answer", 2.1, cube_jump), ("treat_shiver", 3.0, cube_treat))})


# ================================================================ the Knucklebone
CRAB_LEGS = [[(f"leg_{i}_{s}", (1, 2)), (f"shin_{i}_{s}", (2,))] for i in range(3) for s, _ in LR]


def stalks(p, x=0.0, turn=0.0, out=0.0):
    for s, k in LR:
        rot(p, f"stalk_{s}", x, 0, turn + k * -out)


def house(p, y=0.0, z=0.0, x=0.0, tilt=0.0):
    pos(p, "shell", 0, y, z)
    rot(p, "shell", x, 0, tilt)


def feelers(p, fn, t, x=0.0, out=0.0, y=0.0):
    for s, k in LR:
        for i, b in enumerate((f"antenna_{s}", f"antenna_{s}_tip")):
            v = fn(t - 0.09 * i - (0.05 if k < 0 else 0))
            rot(p, b, x * v, y * v - k * out * v, 0)


def crab_seen(t):
    """Too far off to hide from yet: it drops behind its claws, then rears up with both flung out wide, the great one high and
    open, and the house sits down on its rim behind; it holds that, leaning over at them to one side and to the other,
    and snaps the claw shut on it."""
    p = {}
    low = window(t, 0.0, 0.2, 0.34, 0.54)
    up = sst(0.36, 0.66, t) * (1 - sst(2.2, 2.65, t))
    over = ring(t, 0.66, 1, 2.8, 4) * (1 - ss(1.8, 2.1, t))
    x = look(t, 0.75, 1.0, 1.55, 2.0)
    shut = snap(t, 2.02, 0.05, 0.1) + bump(1.3, 0.06)(t)
    pos(p, "body", 1.2 * x, -1.3 * low + 2.6 * up + 0.5 * over, 0.8 * low + 0.6 * up)
    rot(p, "body", 5 * low - 25 * up - 4 * over, 9 * x, 6 * x)
    house(p, -0.7 * low + 1.2 * up, 0.8 * up, 4 * low - 15 * up - 7 * ring(t, 0.74, 1, 2.2, 3) * (1 - ss(2.0, 2.3, t)), 7 * look(t - 0.12, 0.75, 1.0, 1.55, 2.0))
    rot(p, "arm_r", 8 * low - 52 * up, -22 * low + 46 * up, 0)
    rot(p, "claw_r", -26 * up, 14 * up, 0)
    rot(p, "finger_r", -52 * up * (1 - min(1.0, shut)), 0, 0)
    rot(p, "arm_l", 8 * low - 34 * up, 22 * low - 52 * up, 0)
    rot(p, "claw_l", -18 * up, -10 * up, 0)
    rot(p, "finger_l", -36 * up * (1 - bump(1.75, 0.07)(t)), 0, 0)
    stalks(p, 34 * low - 6 * up, -9 * x, 15 * up)
    feelers(p, lambda u: window(u, 0.4, 0.7, 2.0, 2.5), t, -30, 26)
    return p


def crab_bow(t):
    """Both claws are laid down flat before it, one after the other, and its front goes down between them till the house tips up
    behind and hangs over it; its eyes fold. The great claw scrapes at the ground, twice, and the house comes back with a bump."""
    p = {}
    up = window(t, 0.0, 0.2, 0.26, 0.5)
    down = sst(0.28, 0.72, t) * (1 - sst(1.95, 2.3, t))
    drag = bump(1.12, 0.14)(t) + bump(1.5, 0.14)(t)
    bang = ring(t, 2.26, 1, 3.4, 5) * (1 - ss(2.62, 2.78, t))
    pos(p, "body", 0, 1.2 * up - 1.5 * down, 0.5 * up - 0.8 * down)
    rot(p, "body", -9 * up + 15 * down, 0, 0)
    house(p, 0.5 * up + 2.8 * down + 0.4 * bang, -1.2 * down, -5 * up + 19 * down - 6 * bang)
    for (s, k), late in zip((("r", -1), ("l", 1)), (0.0, 0.14)):
        w = sst(0.2 + late, 0.62 + late, t) * (1 - sst(1.9 + late, 2.25 + late, t))
        rot(p, f"arm_{s}", -34 * window(t, 0.05 + late, 0.25 + late, 0.32 + late, 0.55 + late) - 4 * w, -k * 13 * w, 0)
        rot(p, f"claw_{s}", -9 * w, k * 9 * w, 0)
    rot(p, "arm_r", 0, 17 * drag, 0)
    rot(p, "finger_r", -24 * window(t, 0.7, 0.9, 1.7, 1.9))
    stalks(p, -8 * up + 62 * down, 0, 0)
    feelers(p, lambda u: window(u, 0.4, 0.8, 1.8, 2.3), t, 22, 20)
    return p


def crab_house(t):
    """A better house: up go both claws, wide, and it takes the measure of it, so broad; turned over, one above the other, so
    high; it feels for the way in with its feelers, and its own old house hops on its back."""
    p = {}
    on = sst(0.05, 0.42, t) * (1 - sst(2.75, 3.15, t))
    wide = window(t, 0.35, 0.68, 1.1, 1.36)
    tall = window(t, 1.2, 1.5, 1.92, 2.2)
    want = window(t, 2.1, 2.3, 2.75, 3.0)
    hop = abs(math.sin(TAU * t / 0.42)) * window(t, 2.1, 2.2, 2.7, 2.85)
    close = lambda c: bump(c, 0.09)(t)
    pos(p, "body", 0, 1.7 * on + 0.5 * hop, -1.0 * on - 0.9 * want)
    rot(p, "body", -14 * on + 9 * want, 0, 11 * tall)
    house(p, 0.6 * on + 1.7 * hop, 0, -5 * on, 5 * tall + 5 * math.sin(TAU * t / 0.84) * window(t, 2.1, 2.2, 2.7, 2.85))
    rot(p, "arm_r", -30 * on - 26 * tall, 40 * wide - 9 * close(0.98) + 12 * tall, 0)
    rot(p, "arm_l", -26 * on + 24 * tall, -44 * wide + 9 * close(0.98) - 6 * tall, 0)
    rot(p, "claw_r", 3 * on - 16 * tall + 11 * close(1.82), -34 * wide, 0)
    rot(p, "claw_l", 3 * on + 9 * tall - 9 * close(1.82), 38 * wide, 0)
    rot(p, "finger_r", -34 * on * (1 - close(2.5)), 0, 0)
    rot(p, "finger_l", -28 * on, 0, 0)
    for s, k in LR:
        rot(p, f"stalk_{s}", 16 * on, 0, -k * 17 * wide + k * 6 * tall)
        rot(p, f"palp_{s}", 26 * math.sin(TAU * t / 0.21 + k) * on, 0, 0)
    feelers(p, lambda u: math.sin(TAU * u / 0.36) * window(u, 2.1, 2.3, 2.6, 2.8), t, 24)
    feelers(p, lambda u: window(u, 1.9, 2.2, 2.7, 3.0), t, 16, -22)
    return p


def rise(p, u, fore=0.0, small=0.0):
    """Shut in (the `hidden` pose): the crab comes `fore` px toward the front of its house, its eyes let up by u."""
    pos(p, "body", 0, 0.4 * u, -fore)
    for s, k in LR:
        rot(p, f"stalk_{s}", -78 * u, 0, 0)
        scl(p, f"stalk_{s}", 1, 1 + 0.6 * u, 1)


def crab_peek(t):
    """Nothing has stirred for a while. The bone lifts its rim, a finger's breadth; two eyes come out under it, look round each on
    its own business, find somebody still there, and the bone comes down with a clack."""
    p = {}
    crack = 0.35 * sst(0.1, 0.4, t) + 0.65 * sst(0.8, 1.15, t) - snap(t, 2.62, 0.08, 0.0)
    eyes = sst(0.95, 1.35, t) * (1 - snap(t, 2.5, 0.09, 0.0))
    jolt = window(t, 2.36, 2.42, 2.5, 2.6)
    bang = ring(t, 2.7, 1, 5, 7) * (1 - ss(2.95, 3.08, t))
    house(p, 2.6 * crack + 0.5 * jolt + 0.5 * abs(bang), 0.5 * crack, -21 * crack - 3 * jolt, 4 * bang)
    rise(p, eyes, 6.4 * eyes)
    rot(p, "body", -9 * eyes, 0, 0)
    for (s, k), late in zip(LR, (0.0, 0.28)):
        x = look(t, 1.3 + late, 1.5 + late, 1.85 + late, 2.35)
        rot(p, f"stalk_{s}", -14 * jolt, 0, 30 * x)
        scl(p, f"eye_{'left' if s == 'l' else 'right'}", 1 + 0.25 * jolt, (1 + 0.25 * jolt) * (1 - 0.8 * bump(1.62 + 0.5 * late, 0.07)(t)), 1 + 0.25 * jolt)
    return p


def crab_stared(t):
    """Looked at too long, the bone loses its nerve: it gets up on the tips of its toes, runs a little way sideways, and is a bone
    again."""
    p = {}
    up = sst(0.1, 0.36, t) * (1 - snap(t, 1.62, 0.1, 0.0))
    run = window(t, 0.4, 0.5, 1.5, 1.6)
    bang = ring(t, 1.72, 1, 5, 6.5) * (1 - ss(2.05, 2.18, t))
    w = TAU * t / 0.2
    house(p, 4.6 * up + 0.7 * abs(math.sin(w)) * run + 0.5 * abs(bang), 0, 0, -7 * run + 4 * math.sin(w) * run + 5 * bang)
    pos(p, "body", 0, 0.9 * up, -2.6 * up)
    scl(p, "body", 1 + 0.25 * up, 1 + 0.25 * up, 1 + 0.25 * up)
    for i in range(3):
        for s, k in LR:
            q = w + (i % 2) * math.pi + (0 if k > 0 else math.pi)
            b = f"leg_{i}_{s}"
            scl(p, b, *[1 + 0.8 * up] * 3)
            rot(p, b, 0, 0, k * (-26 * up + 15 * math.sin(q) * run))
            rot(p, f"shin_{i}_{s}", 0, 0, k * (62 * up + 17 * math.cos(q) * run))
    for s, k in LR:
        rot(p, f"stalk_{s}", -30 * window(t, 1.2, 1.35, 1.5, 1.6), 0, 0)
    return p


def crab_knock(t):
    """Shut, it bows as a bone can: forward on its rim, and down again on the ground with a knock; and once more."""
    p = {}
    a, b = window(t, 0.05, 0.4, 0.62, 0.74), window(t, 0.92, 1.24, 1.46, 1.58)
    bang = ring(t, 0.73, 1, 5, 7) * (1 - ss(0.9, 1.0, t)) + ring(t, 1.57, 1, 5, 6) * (1 - ss(1.9, 2.08, t))
    house(p, 4.4 * (a + 0.8 * b) + 0.7 * abs(bang), -1.2 * (a + b), 24 * a + 19 * b - 5 * bang, 3 * bang)
    return p


def crab_feel(t):
    """Something has come down on its house. It gives at every knee; both eyes go right round, back and up; and the great claw is
    put up over the edge, feels about, finds it is alive, and is taken down again rather quicker."""
    p = {}
    hit = window(t, 0.0, 0.08, 0.2, 0.5)
    round_ = sst(0.3, 0.6, t) * (1 - sst(2.35, 2.75, t))
    reach = sst(0.75, 1.15, t) * (1 - snap(t, 2.12, 0.14, 0.1))
    pat = bump(1.38, 0.1)(t) + bump(1.66, 0.1)(t) + 0.8 * bump(1.94, 0.1)(t)
    wob = ring(t, 0.12, 1, 2.6, 3.4) * (1 - ss(1.2, 1.6, t))
    pos(p, "body", 0, -1.7 * hit + 1.0 * round_, 0.6 * round_)
    rot(p, "body", 3 * hit - 16 * round_, 13 * reach, -7 * reach)
    house(p, -1.5 * hit + 0.7 * round_, 0, 7 * wob, 6 * wob)
    stalks(p, -52 * round_, 0, 10 * round_)
    for s, k in LR:
        rot(p, f"stalk_{s}", 0, 0, 13 * look(t, 0.8, 1.0, 1.5, 2.2) * k)
    rot(p, "arm_r", -92 * reach + 13 * pat, 26 * reach, 0)
    rot(p, "claw_r", -58 * reach + 17 * pat, 8 * reach, 0)
    rot(p, "finger_r", -36 * reach * (1 - pat), 0, 0)
    rot(p, "arm_l", 12 * round_, -26 * round_, 0)
    feelers(p, lambda u: sst(0.35, 0.7, u) * (1 - sst(2.2, 2.6, u)), t, -52, 10)
    return p


def crab_off(t):
    """The weight goes: its house jumps up after it, it nearly goes over, and it stands and looks where that went, one claw half up."""
    p = {}
    up = window(t, 0.0, 0.1, 0.16, 0.36)
    wob = ring(t, 0.1, 1, 2.1, 2.8) * (1 - ss(1.5, 1.8, t))
    after = sst(0.4, 0.75, t) * (1 - sst(1.7, 2.15, t))
    pos(p, "body", 0, 2.4 * up + 0.8 * after, 0)
    rot(p, "body", -6 * up - 7 * after, -19 * after, 6 * wob)
    house(p, 3.4 * up + 0.4 * after, 0, -7 * up, 13 * wob)
    stalks(p, -13 * after, 27 * after)
    rot(p, "arm_l", -44 * after, -24 * after, 0)
    rot(p, "claw_l", -16 * after, 0, 0)
    rot(p, "finger_l", -32 * after * (1 - bump(1.35, 0.08)(t)), 0, 0)
    rot(p, "arm_r", 5 * after, 0, 0)
    feelers(p, lambda u: window(u, 0.4, 0.8, 1.6, 2.0), t, -16, 0, -22)
    return p


def crab_tug(t):
    """Shut, and somebody has it by the house and pulls (at 0.2, 1.0 and 1.8 s): at each the bone starts up at one side, both claw
    tips shoot out from under it and take hold of the ground, and it drags itself down flat again."""
    p = {}
    for i, at in enumerate((0.2, 1.0, 1.8)):
        k = -1 if i % 2 else 1
        pull = window(t, at, at + 0.08, at + 0.28, at + 0.42)
        bang = ring(t, at + 0.4, 1, 5, 7) * (1 - ss(at + 0.66, at + 0.78, t))
        house(p, 3.4 * pull + 0.4 * abs(bang), 0, -9 * pull, k * (13 * pull + 0.7 * math.sin(TAU * t / 0.07) * pull) + 4 * bang)
    grip = window(t, 0.22, 0.34, 2.15, 2.4)
    strain = sum(window(t, at, at + 0.08, at + 0.28, at + 0.42) for at in (0.2, 1.0, 1.8))
    pos(p, "body", 0, 0, -3.6 * grip)
    for s, k in LR:
        rot(p, f"arm_{s}", 7 * grip, k * (-42 * grip), 0)
        pos(p, f"arm_{s}", -k * 0.4 * grip, 0, -3.0 * grip + 1.1 * strain)
        rot(p, f"claw_{s}", 6 * grip, k * (-36 * grip), 0)
        rot(p, f"finger_{s}", -22 * grip * (1 - strain), 0, 0)
    return p


def crab_free(t):
    """That is enough. Out it comes, all of it, with the great claw going up as it does; three snaps under the other's nose, a step
    on with each; and it hitches its house straight."""
    p = {}
    low = window(t, 0.0, 0.1, 0.12, 0.26)
    up = sst(0.1, 0.3, t) * (1 - sst(1.65, 2.05, t))
    beats = (0.5, 0.82, 1.14)
    jab = sum(bump(b, 0.1)(t) for b in beats)
    hitch = window(t, 1.6, 1.78, 1.84, 1.98)
    pos(p, "body", 0, -1.0 * low + 2.0 * up - 0.5 * jab + 1.0 * hitch, 0.6 * up - 2.3 * jab)
    rot(p, "body", -21 * up + 13 * jab, 6 * math.sin(TAU * (t - 0.5) / 0.64) * up, 0)
    house(p, 0.8 * up + 0.8 * jab + 2.7 * hitch, 0, -10 * up + 8 * jab - 5 * hitch, 5 * math.sin(TAU * (t - 0.5) / 0.64) * up)
    rot(p, "arm_r", -52 * up + 34 * jab, 16 * up, 0)
    rot(p, "claw_r", -26 * up + 16 * jab, 0, 0)
    rot(p, "finger_r", -50 * up * (1 - jab), 0, 0)
    rot(p, "arm_l", -24 * up - 13 * jab, -34 * up, 0)
    rot(p, "finger_l", -30 * up, 0, 0)
    stalks(p, 13 * up, 0, 12 * up - 12 * jab)
    feelers(p, lambda u: sst(0.15, 0.35, u) * (1 - sst(1.5, 1.9, u)), t, -36, 16)
    return p


def knucklebone():
    out, shut = Moments("knucklebone", "idle", legs=CRAB_LEGS), Moments("knucklebone", "hidden")
    write("knucklebone", {
        "seen_rear": out.once(2.8, crab_seen), "bow_claws": out.once(2.8, crab_bow), "treat_measure": out.once(3.3, crab_house),
        "shut_peek": shut.once(3.1, crab_peek), "shut_sidle": shut.once(2.2, crab_stared), "shut_knock": shut.once(2.1, crab_knock),
        "ferry_feel": out.once(2.9, crab_feel), "ferry_off": out.once(2.2, crab_off),
        "fetch_tug": shut.once(2.7, crab_tug), "fetch_free": out.once(2.1, crab_free),
    })


# ================================================================ the Rasp
RASP_LEGS = [[(f"leg_{q}_{s}", (0, 1, 2)), (f"leg_{q}_{s}_foot", (0, 2))] for q in "fb" for s, _ in LR]
RASP_TAIL = tuple(f"tail_{i}" for i in range(1, 5))


def fans(p, m, w, lift=0.0, sides="lr"):
    """Its ribs swung out from its flanks by w(i) (0 folded, 1 wide) and raised."""
    for s, k in LR:
        if s not in sides:
            continue
        for i in range(6):
            v = w(i)
            for b, up in ((f"rib_{i + 1}_{s}", 1.0), (f"rib_{i + 1}_{s}_tip", 0.6)):
                q = m.start.get(b, {}).get("rotation", (0, 0, 0))
                rot(p, b, 0, -q[1] * v, -q[2] * v - k * up * lift * v)


def dewlap(p, m, w):
    f = m.start.get("flag", {})
    rot(p, "flag", -f.get("rotation", (0,))[0] * w)
    s = f.get("scale", (1, 1, 1))
    scl(p, "flag", *[1 + (1 / x - 1) * w for x in s])


def rasp_seen(m):
    def f(t):
        """Flat to the rock, not a scale moving; then it is up on its arms with both fans thrown wide open and shaken, twice the
        beast it was, its head laid over to see them first with one eye and then with the other; the fans shut, one and then the other."""
        p = {}
        flat = window(t, 0.0, 0.12, 0.42, 0.58)
        up = sst(0.46, 0.7, t) * (1 - sst(2.2, 2.7, t))
        x = look(t, 0.95, 1.15, 1.6, 2.1)
        shake = math.sin(TAU * t / 0.11) * window(t, 0.62, 0.7, 0.95, 1.1)
        pos(p, "body", 0, -0.9 * flat + 2.6 * up, 0)
        rot(p, "body", 2 * flat - 21 * up, 0, 0)
        rot(p, "hips", 17 * up, 0, 0)
        rot(p, "neck", 5 * flat - 10 * up, 15 * x, 0)
        rot(p, "head", 3 * flat + 13 * up, 9 * x, 36 * x)
        rot(p, "jaw", 19 * window(t, 0.55, 0.68, 0.95, 1.15))
        for (s, _), late in zip(LR, (0.0, 0.22)):
            fans(p, m, lambda i: snap(t, 0.48 + 0.014 * i, 0.12, 0.12) * (1 - sst(2.0 + late, 2.35 + late, t)), 24 + 7 * shake, s)
        dewlap(p, m, up)
        chain(p, RASP_TAIL, lambda u: sst(0.5, 0.8, u) * (1 - sst(2.1, 2.6, u)), t, x=-9, lag=0.05)
        chain(p, RASP_TAIL, lambda u: math.sin(TAU * u / 0.9) * window(u, 0.8, 1.0, 1.9, 2.4), t, y=15, lag=0.1)
        return p
    return f


def rasp_bow(m):
    def f(t):
        """Its chin goes down on the stone and its hind end up; the tail comes up over its back and stands there, curled, the tip
        trembling; it holds that, breathing; and lets the tail down along the ground again, joint after joint."""
        p = {}
        down = sst(0.1, 0.5, t) * (1 - sst(2.0, 2.45, t))
        shiver = math.sin(TAU * t / 0.1) * window(t, 0.95, 1.1, 1.6, 1.8)
        pos(p, "body", 0, 0.4 * down, 0.9 * down)
        rot(p, "body", 13 * down, 0, 0)
        rot(p, "hips", -13 * down, 0, 0)
        rot(p, "neck", 9 * down, 0, 0)
        rot(p, "head", -11 * down, 0, 0)
        for i, b in enumerate(RASP_TAIL):
            v = sst(0.15 + 0.09 * i, 0.62 + 0.11 * i, t) * (1 - sst(1.75 + 0.09 * i, 2.2 + 0.09 * i, t))
            rot(p, b, (46, 44, 40, 34)[i] * v, 6 * shiver * (i > 1), 0)
        fans(p, m, lambda i: 0.35 * window(t, 0.7, 1.1, 1.6, 2.1), 6)
        dewlap(p, m, 0.0)
        return p
    return f


def rasp_treat(m):
    def f(t):
        """Slough: its neck goes out after it as far as it will, the tongue tasting the air, once, twice, three times, the head sinking
        from side to side; and one hand is lifted and held out, and set down, and lifted again."""
        p = {}
        on = sst(0.05, 0.45, t) * (1 - sst(2.35, 2.8, t))
        x = look(t, 0.4, 0.8, 1.5, 2.2)
        lick = bump(0.62, 0.1)(t) + bump(1.12, 0.1)(t) + bump(1.42, 0.1)(t)
        paw = RASP_PAW(t)
        pos(p, "body", 0.4 * paw, 1.5 * on, -1.5 * on)
        rot(p, "body", -15 * on, 0, -5 * paw)
        rot(p, "hips", 13 * on, 0, 0)
        rot(p, "neck", -13 * on, 21 * x, 0)
        pos(p, "neck", 0, 0, -0.8 * on)
        rot(p, "head", 16 * on, 11 * x, 15 * x)
        rot(p, "jaw", 21 * lick)
        pos(p, "tongue", 0, 0, -1.6 * lick)
        scl(p, "tongue", 1, 1, 1 + 0.9 * lick)
        fans(p, m, lambda i: 0.45 * on, 9 * on)
        chain(p, RASP_TAIL, lambda u: look(u, 0.5, 0.9, 1.6, 2.3), t, y=19, lag=0.09)
        return p
    return f


RASP_PAW = lambda t: window(t, 0.75, 1.0, 1.35, 1.5) + window(t, 1.65, 1.85, 2.2, 2.4)


def rasp_friend(m):
    def f(t):
        """To the one it knows: it lies down on its side against the ground and rubs along it, chin and flank, one fan spread out for
        the warmth, looks up at them upside down, and is on its feet again."""
        p = {}
        over = sst(0.12, 0.55, t) * (1 - sst(2.35, 2.8, t))
        rub = math.sin(TAU * (t - 0.6) / 0.62) * window(t, 0.6, 0.75, 1.75, 1.95)
        gaze = window(t, 1.85, 2.05, 2.3, 2.5)
        pos(p, "root", 0.8 * over, 0.7 * over, 0.9 * rub)
        rot(p, "root", 0, 8 * rub, 82 * over)
        rot(p, "body", 0, -11 * rub, 0)
        rot(p, "hips", 0, 19 * rub, 0)
        rot(p, "neck", 0, 13 * over + 20 * rub, 0)
        rot(p, "head", -12 * over, 12 * rub, 17 * over + 58 * gaze)
        fans(p, m, lambda i: snap(t, 0.6 + 0.05 * i, 0.3, 0.05) * (1 - sst(2.2, 2.6, t)), 26, "r")
        for q, dx in (("f", 1), ("b", -1)):
            for s, k in LR:
                rot(p, f"leg_{q}_{s}", dx * 20 * over + 12 * rub * k, 0, k * 26 * over)
                rot(p, f"leg_{q}_{s}_foot", 0, 0, k * -34 * over)
        chain(p, RASP_TAIL, lambda u: math.sin(TAU * (u - 0.6) / 0.62) * window(u, 0.6, 0.8, 1.9, 2.3), t, y=22, lag=0.08)
        return p
    return f


def rasp():
    m = Moments("rasp", "cling", legs=RASP_LEGS)
    clips = {"seen_fans": m.once(2.8, rasp_seen(m)), "bow_tail": m.once(2.6, rasp_bow(m)), "treat_taste": m.once(2.9, rasp_treat(m)),
             "friend_rub": m.once(2.9, rasp_friend(m), plant=False)}
    # the hand it holds out leaves the ground
    c = clips["treat_taste"]["bones"]
    for b, amp in (("leg_f_l", (-52, 0, -26)), ("leg_f_l_foot", (0, 0, 40))):
        fr = c[b]["rotation"]
        for k in fr:
            w, v = RASP_PAW(float(k)), fr[k]["post"]["vector"]
            fr[k]["post"]["vector"] = [round(x + w * a, 3) for x, a in zip(v, amp)]
    write("rasp", clips)


# ================================================================ the Tideray
def ride_seen(t):
    """It stands up before them on its tail, all of its underside to them, and opens like a cloak: the rim thrown wide and forward;
    one slow beat runs down it from its eyes to its hem; it leans over them a moment longer, and falls away level."""
    p = {}
    dip = window(t, 0.0, 0.22, 0.28, 0.5)
    up = sst(0.26, 0.85, t) * (1 - sst(2.05, 2.6, t))
    over = ring(t, 0.85, 1, 1.5, 2.6) * (1 - ss(1.9, 2.2, t))
    rot(p, "body", 20 * dip - 74 * up - 9 * over, 0, 9 * look(t, 0.9, 1.2, 1.6, 2.1))
    pos(p, "body", 0, -2 * dip + 6 * up, 2.5 * dip - 1.0 * up)
    fish.disc(p, lambda u: window(u, 0.02, 0.22, 0.28, 0.42), t, 34, 0.02)
    fish.disc(p, lambda u: window(u, 0.4, 0.9, 1.0, 1.3), t, -30, 0.05)
    fish.disc(p, lambda u: bump(1.32, 0.24)(u) - 0.8 * bump(1.72, 0.22)(u), t, 44, 0.09)
    fish.disc(p, lambda u: ring(u, 2.45, 1, 2.2, 5) * (1 - ss(2.75, 2.85, u)), t, 22, 0.03)
    fish.ray_eyes(p, 1.0 * up, 18 * look(t, 0.9, 1.2, 1.6, 2.1))
    fish.shovels(p, -24 * up + 16 * dip, 20 * up)
    chain(p, fish.RAY_TAIL, lambda u: sst(0.4, 1.0, u) * (1 - sst(1.95, 2.4, u)), t, x=19, lag=0.06)
    chain(p, fish.RAY_TAIL, lambda u: math.sin(TAU * u / 0.8) * window(u, 0.9, 1.1, 1.8, 2.2), t, y=9, lag=0.1)
    return p


def ride_bow(t):
    """It folds down over its own nose, the rim closing round it like a hand laid on the sea floor, the tail drawn up behind in a long
    hook; it stays under that, only the paddle turning; and opens again, all at once."""
    p = {}
    up = window(t, 0.0, 0.25, 0.3, 0.55)
    down = sst(0.3, 0.95, t) * (1 - sst(1.95, 2.35, t))
    open_ = snap(t, 2.0, 0.16, 0.25) * (1 - sst(2.35, 2.7, t))
    rot(p, "body", -15 * up + 40 * down - 8 * open_, 0, 0)
    pos(p, "body", 0, 1.8 * up - 2.0 * down + 1.2 * open_, 1.0 * down)
    fish.disc(p, lambda u: window(u, 0.0, 0.25, 0.3, 0.5), t, 26, 0.03)
    fish.disc(p, lambda u: sst(0.35, 1.0, u) * (1 - sst(1.85, 2.1, u)), t, -42, 0.05)
    fish.disc(p, lambda u: snap(u, 2.0, 0.14, 0.25) * (1 - sst(2.3, 2.6, u)), t, 40, 0.03)
    fish.shovels(p, 18 * down, -5 * down)
    fish.ray_eyes(p, 0.4 * down, 0, 0.9 * sst(0.8, 1.1, t) * (1 - sst(1.8, 1.95, t)))
    for i, (b, x) in enumerate(zip(fish.RAY_TAIL, (40, 34, 32, 26))):
        rot(p, b, x * sst(0.35 + 0.07 * i, 0.95 + 0.07 * i, t) * (1 - sst(1.95 + 0.05 * i, 2.35 + 0.05 * i, t)), 0,
            (10 + 8 * i) * math.sin(TAU * t / 0.9) * window(t, 0.95, 1.2, 1.7, 1.95) * (i > 1))
    return p


def ride_still(t):
    """Somebody who keeps still is part of the reef: it lies over on its side and lays the edge of its rim against them, feeling
    along it from front to back, and once more, lighter; then rolls away."""
    p = {}
    over = sst(0.1, 0.7, t) * (1 - sst(2.55, 3.1, t))
    rot(p, "body", -8 * over, 26 * over, -44 * over)
    pos(p, "body", 1.5 * over, 1.0 * over, -1.5 * over)
    fish.disc(p, lambda u: bump(1.05, 0.28)(u) + 0.7 * bump(1.95, 0.28)(u), t, 52, 0.13, "l")
    fish.disc(p, lambda u: window(u, 0.2, 0.8, 2.5, 3.0), t, -18, 0.05, "l")
    fish.disc(p, lambda u: math.sin(TAU * u / 1.1) * window(u, 0.3, 0.8, 2.3, 2.9), t, 15, 0.1, "r")
    fish.ray_eyes(p, 0.9 * over, -34 * over, bump(1.5, 0.08)(t))
    fish.shovels(p, 0, 12 * over, 12 * math.sin(TAU * t / 0.55) * over)
    chain(p, fish.RAY_TAIL, lambda u: window(u, 0.2, 0.9, 2.4, 2.9), t, y=-13, lag=0.08)
    return p


def ride_jump(t):
    """It answers with a roll: rim shut round itself like a leaf, once about its own length, and flung open with a crack of the tail."""
    p = {}
    back = window(t, 0.0, 0.2, 0.24, 0.4)
    u = sst(0.24, 0.95, t)
    shut = lambda q: window(q, 0.26, 0.4, 0.72, 0.88)
    open_ = lambda q: ring(q, 0.92, 1, 2.0, 3.2) * (1 - ss(1.5, 1.75, q))
    rot(p, "body", -8 * window(t, 0.24, 0.45, 0.7, 1.1), 0, -26 * back + 360 * u + 12 * open_(t))
    pos(p, "body", 0, 7 * arc(t, 0.2, 1.3), -2.5 * bump(0.6, 0.35)(t))
    fish.disc(p, shut, t, -50, 0.02)
    fish.disc(p, open_, t, 34, 0.04)
    fish.shovels(p, 0, 16 * open_(t))
    chain(p, fish.RAY_TAIL, lambda q: bump(0.55, 0.25)(q) - 1.2 * bump(1.05, 0.13)(q) + 0.5 * bump(1.32, 0.13)(q), t, y=22, lag=0.05)
    return p


def ride_race(t):
    """In a race: long flat beats, twice as deep as its own swimming, body rising and falling with them, and it leans in on the turn and
    lies over to look at who is beside it."""
    p = {}
    on = window(t, 0.0, 0.3, 2.9, 3.2)
    w = lambda u: math.sin(TAU * u / 0.533)
    eye = window(t, 1.2, 1.5, 2.1, 2.4)
    rot(p, "body", 7 * w(t - 0.1) * on, 0, 15 * on + 22 * eye)
    pos(p, "body", 0, 1.7 * w(t + 0.12) * on, -1.0 * on)
    fish.disc(p, lambda u: w(u) * window(u, 0.0, 0.3, 2.85, 3.15), t, 40, 0.05)
    fish.ray_eyes(p, 0.8 * eye, 24 * eye)
    fish.shovels(p, 0, -5 * on)
    chain(p, fish.RAY_TAIL, lambda u: w(u - 0.2) * window(u, 0.1, 0.4, 2.8, 3.1), t, x=11, lag=0.07)
    return p


def tideray():
    m = Moments("tideray", "glide")
    write("tideray", {n: unwind(m.once(length, fn, fps=36, ease=0.1)) for n, length, fn in
                      (("seen_cloak", 2.9, ride_seen), ("bow_fold", 2.8, ride_bow), ("still_feel", 3.3, ride_still), ("jump_roll", 1.9, ride_jump), ("race_beat", 3.2, ride_race))})


# ================================================================ the fish: what a school does, one after another
def moon_fill(t):
    """It fills itself: a gulp, a bigger one, and it is a ball with its fins stuck out, eyes on whoever is there; it cannot hold it, and
    it goes backwards on its own breath and comes to rest wobbling."""
    p = {}
    s = 0.12 * snap(t, 0.15, 0.12, 0.3) + 0.26 * snap(t, 0.52, 0.16, 0.35)
    out = sst(1.62, 2.0, t)
    s *= 1 - out
    wob = ring(t, 1.98, 1, 3.0, 3.2) * (1 - ss(2.5, 2.75, t))
    strain = math.sin(TAU * t / 0.09) * window(t, 1.1, 1.3, 1.55, 1.66)
    sky.swell(p, s - 0.03 * wob, 0.012 * strain + 0.05 * wob, 0.10 * window(t, 0.0, 0.1, 0.14, 0.24) - 0.06 * wob)
    sky.eyes(p, 0.35 * s / 0.38, 0)
    sky.fins(p, 42 * s / 0.38 + 24 * math.sin(TAU * t / 0.12) * window(t, 1.62, 1.68, 1.9, 2.05), -10 * s / 0.38)
    rot(p, "body", 9 * s / 0.38 - 13 * window(t, 1.62, 1.74, 1.9, 2.2) + 7 * wob, 0, 2 * strain + 8 * wob)
    pos(p, "body", 0, 2.4 * s / 0.38, 6.5 * window(t, 1.6, 1.98, 2.05, 2.75))
    scl(p, "mouth", 1 - 0.4 * s / 0.38 + 0.6 * window(t, 1.6, 1.66, 1.9, 2.05), 1 - 0.4 * s / 0.38 + 0.8 * window(t, 1.6, 1.66, 1.9, 2.05), 1)
    scl(p, "heart", *[1 + 0.9 * s] * 3)
    sky.streamers(p, lambda u: snap(u, 0.5, 0.16, 0.35) * (1 - sst(1.6, 1.8, u)), t, part=26)
    sky.streamers(p, lambda u: ring(u, 1.9, 1, 2.0, 2.4) * (1 - ss(2.3, 2.5, u)), t, x=22)
    return p


def moon_eye(t):
    """It comes up as near as it dares and lays one big eye to them, then turns right about and lays the other."""
    p = {}
    x = look(t, 0.15, 0.6, 1.5, 2.5)
    near = window(t, 0.1, 0.6, 1.9, 2.4)
    hop = bump(1.12, 0.2)(t)
    rot(p, "body", 5 * near, 64 * x, 10 * x)
    pos(p, "body", 0, 1.8 * hop, -3.2 * near + 2.0 * hop)
    for (n, k), w in zip(sky.LR, (max(0, -x), max(0, x))):
        scl(p, f"eye_{n}", 1 + 0.3 * w, (1 + 0.3 * w) * (1 - 0.85 * (bump(0.9, 0.07)(t) + bump(1.75, 0.07)(t))), 1 + 0.3 * w)
    sky.fins(p, 22 * math.sin(TAU * t / 0.24) * near + 9 * near, 0)
    scl(p, "mouth", 1 - 0.3 * near, 1 - 0.3 * near, 1 + 0.4 * near)
    sky.streamers(p, lambda u: look(u, 0.15, 0.6, 1.5, 2.4), t, y=-26)
    return p


def lance_flash(t):
    """The shoal's signal: it throws itself flat on its side, sail cracked open, so that all the silver of it shows at once, shivers there,
    and slices back upright."""
    p = {}
    shut = window(t, 0.0, 0.14, 0.18, 0.28)
    over = snap(t, 0.18, 0.14, 0.5) * (1 - sst(1.05, 1.4, t))
    shiver = math.sin(TAU * t / 0.08) * window(t, 0.42, 0.5, 0.85, 1.0)
    fish.sail(p, 1 - 0.65 * shut + 0.45 * over)
    rot(p, "body", -6 * over, 13 * shut - 16 * over, -14 * shut + 82 * over + 4 * shiver)
    pos(p, "body", 0, 1.6 * over, 1.8 * shut - 2.6 * over)
    chain(p, fish.LANCE, lambda u: window(u, 0.16, 0.34, 0.9, 1.3), t, y=17, lag=0.04)
    chain(p, fish.LANCE, lambda u: math.sin(TAU * u / 0.08) * window(u, 0.42, 0.5, 0.85, 1.0), t, y=3, lag=0.02)
    fish.lance_fins(p, 46 * over, -14 * over)
    fish.streamers(p, lambda u: snap(u, 0.2, 0.14, 0.4) * (1 - sst(1.1, 1.4, u)), t, part=22)
    return p


def lance_point(t):
    """Looked at, it looks back down the length of its bill: everything folded, the bill laid on them, the whole fish drawn like an arrow,
    and quite still. Then up with the sail, and it has only passed a remark."""
    p = {}
    aim = sst(0.05, 0.45, t) * (1 - sst(1.55, 1.8, t))
    up = snap(t, 1.6, 0.12, 0.3) * (1 - sst(1.95, 2.35, t))
    fish.sail(p, 1 - 0.7 * aim + 0.4 * up)
    rot(p, "body", 8 * aim - 17 * up, 0, 6 * up)
    pos(p, "body", 0, -0.6 * aim + 1.0 * up, 4.2 * aim * (1 - 0.15 * math.sin(TAU * t / 1.2)) - 0.8 * up)
    rot(p, "head", -8 * aim - 8 * up, 0, 0)
    rot(p, "jaw", 24 * bump(1.68, 0.1)(t))
    for i, b in enumerate(fish.LANCE):
        rot(p, b, 0, (-20, 26, 26)[i] * sst(0.1 + 0.06 * i, 0.55 + 0.06 * i, t) * (1 - snap(t, 1.56 + 0.04 * i, 0.12, 0.4))
            + 2.5 * math.sin(TAU * t / 0.16 - i) * aim, 0)
    fish.lance_fins(p, -16 * aim + 34 * up, 34 * aim)
    fish.streamers(p, lambda u: sst(0.2, 0.6, u) * (1 - sst(1.5, 1.7, u)), t, part=-9)
    fish.streamers(p, lambda u: ring(u, 1.6, 1, 2.4, 3) * (1 - ss(2.1, 2.3, u)), t, y=18, part=16)
    return p


def ray_heel(t):
    """It heels over right in front of them till one wing stands straight up like a sail and the other hangs, all its pale underside
    showing; a tremble runs out to the high tip; and it sweeps down through level."""
    p = {}
    back = window(t, 0.0, 0.22, 0.28, 0.48)
    over = sst(0.24, 0.72, t) * (1 - sst(1.55, 2.0, t))
    more = ring(t, 0.7, 1, 1.8, 3) * (1 - ss(1.4, 1.6, t))
    down = bump(2.05, 0.2)(t)
    rot(p, "body", -17 * over + 9 * back, 0, -17 * back + 68 * over + 8 * more - 12 * down)
    pos(p, "body", 0, 3 * over - 1.2 * down, 0)
    trem = lambda u: 15 * math.sin(TAU * u / 0.13) * window(u, 0.95, 1.05, 1.35, 1.5)
    r = [a + b for a, b in zip((18 * over, 20 * over, 22 * over), (0, 0.5 * trem(t - 0.05), trem(t - 0.1)))]
    sky.wing(p, "r", *[v + 24 * back - 34 * down for v in r], sweep=11 * over)
    sky.wing(p, "l", -24 * over + 24 * back - 34 * down, -20 * over, -16 * over, 0)
    rot(p, "head", -13 * over, 17 * over, -26 * over)
    sky.horns(p, -13 * over, 20 * over)
    sky.tail(p, lambda u: window(u, 0.25, 0.8, 1.5, 1.9), t, y=-19)
    sky.tail(p, lambda u: bump(2.1, 0.16)(u) - bump(2.35, 0.14)(u), t, x=22)
    return p


def ray_pass(t):
    """Someone flies by: it lays its wings back and goes twice round on its own length after them, wings thrown wide at the end."""
    p = {}
    back = window(t, 0.0, 0.16, 0.22, 0.36)
    u = sst(0.2, 1.2, t)
    fold = window(t, 0.2, 0.4, 0.95, 1.12)
    wide = ring(t, 1.18, 1, 1.9, 3.0) * (1 - ss(1.75, 1.95, t))
    rot(p, "body", 5 * back - 9 * fold - 13 * max(0, wide), 0, 20 * back - 720 * u)
    pos(p, "body", 0, 2 * fold, 2.5 * back - 5 * window(t, 0.25, 0.7, 1.1, 1.9))
    sky.wing(p, None, 26 * back - 14 * fold + 30 * wide, 20 * back - 30 * fold + 26 * wide, -40 * fold + 26 * wide, -46 * fold)
    sky.horns(p, 0, -9 * fold + 20 * max(0, wide))
    sky.tail(p, lambda q: window(q, 0.3, 0.6, 1.0, 1.3), t, y=16)
    sky.tail(p, lambda q: bump(1.3, 0.15)(q) - 0.7 * bump(1.55, 0.15)(q), t, x=24)
    return p


def gloam_raise(t):
    """It swings its lamp back over its head, and then right out before it, to see what it has got here: the light comes up, twice as
    big, and it peers past it, first on one side of the stalk and then on the other, the needles just showing."""
    p = {}
    back = window(t, 0.0, 0.22, 0.28, 0.5)
    out = sst(0.28, 0.62, t) * (1 - sst(2.1, 2.55, t))
    x = look(t, 0.8, 1.05, 1.6, 2.1)
    swing = ring(t, 0.62, 1, 2.0, 3.0) * (1 - ss(1.7, 2.0, t))
    fish.lamp(p, -0.4 * back + 1.1 * out + 0.25 * bump(1.3, 0.12)(t), -38 * back + 52 * out + 10 * swing, -20 * x, -22 * back + 24 * out + 16 * swing)
    rot(p, "body", -13 * back + 8 * out, 21 * x, 13 * x)
    pos(p, "body", 1.2 * x, 0.8 * out, 1.4 * back - 2.2 * out)
    rot(p, "head", -9 * out, 9 * x, 9 * x)
    rot(p, "jaw", 17 * out + 9 * bump(1.32, 0.12)(t))
    fish.gloam_veils(p, 24 * out + 11 * math.sin(TAU * t / 0.8) * out, 13 * out, 0.9, 10 * x)
    fish.gloam_tail(p, lambda u: math.sin(TAU * u / 0.7) * window(u, 0.3, 0.6, 1.9, 2.4), t, y=17)
    return p


def gloam_dark(t):
    """Stared at, it puts out its light, shrinks back behind its own veils and is not there; the lamp comes up a spark, goes out again at
    once; and only then, by and by, is lit."""
    p = {}
    gone = snap(t, 0.08, 0.08, 0.0) * (1 - sst(2.15, 2.7, t))
    peep = window(t, 1.3, 1.36, 1.5, 1.56)
    fish.lamp(p, -0.96 * gone + 0.5 * peep, -44 * gone + 15 * peep, 0, -36 * gone)
    scl(p, "lamp", *[1 - 0.72 * gone + 0.4 * peep] * 3)
    rot(p, "body", 15 * gone, 0, 0)
    pos(p, "body", 0, -1.8 * gone, 4.6 * sst(0.1, 0.5, t) * (1 - sst(2.1, 2.8, t)))
    rot(p, "head", 11 * gone - 14 * peep, 0, 0)
    fish.gloam_veils(p, -24 * gone, 62 * sst(0.1, 0.36, t) * (1 - sst(2.0, 2.6, t)) - 20 * peep, 0.7)
    fish.gloam_tail(p, lambda u: window(u, 0.12, 0.35, 2.1, 2.6), t, y=38, lag=0.05)
    scl(p, "crest", 1, 1 - 0.5 * gone, 1)
    return p


def bell_peer(t):
    """It has an eye on each side and a brow in the way: it comes up close and puts the one to them, wide; blinks; draws off; comes round and
    puts the other; and thinks it over, its brow filling."""
    p = {}
    x = look(t, 0.15, 0.7, 1.75, 2.7)
    near = window(t, 0.15, 0.7, 0.95, 1.25) + window(t, 1.3, 1.7, 2.0, 2.5)
    rot(p, "body", 5 * near, 58 * x, 9 * x)
    pos(p, "body", 0, 0.8 * near, -3.4 * near)
    fish.bell_eyes(p, 0.2 * near, bump(0.95, 0.09)(t) + bump(2.0, 0.09)(t), 0, 0)
    fish.brow(p, 0.03 * near, 0.09 * near - 0.05 * ring(t, 2.4, 1, 3.4, 5) * (1 - ss(2.8, 2.95, t)), 0.02 * near)
    scl(p, "heart", *[1 + 0.5 * near] * 3)
    scl(p, "mouth", 1 + 0.25 * near, 1 + 0.5 * bump(2.3, 0.12)(t), 1)
    rot(p, "crest", -16 * near, 0, -13 * x)
    fish.bell_fins(p, 13 * near, -8 * near, 1 - 0.8 * math.sin(TAU * t / 0.3), 1 + 0.8 * math.sin(TAU * t / 0.3))
    fish.scull(p, lambda u: look(u, 0.15, 0.7, 1.75, 2.6), t, y=-28)
    return p


def bell_toll(t):
    """It tolls: head drawn back, brow filled till it stands up like a dome, and struck forward; the whole of it rings after that, eyes
    shut, rocking slower and slower."""
    p = {}
    back = sst(0.0, 0.5, t) * (1 - snap(t, 0.62, 0.1, 0.0))
    ring_ = ring(t, 0.68, 1, 1.9, 1.9) * (1 - ss(2.2, 2.6, t))
    fast = ring(t, 0.68, 1, 5.2, 2.4) * (1 - ss(1.9, 2.3, t))
    hit = window(t, 0.62, 0.7, 0.76, 1.1)
    rot(p, "body", -27 * back + 20 * ring_ + 16 * hit, 0, 0)
    pos(p, "body", 0, 1.5 * back, 3.4 * back - 3.4 * hit)
    fish.brow(p, 0.08 * back + 0.07 * fast, 0.17 * back - 0.10 * hit - 0.08 * fast, 0.04 * back + 0.10 * hit + 0.05 * fast)
    fish.bell_eyes(p, 0.1 * back, sst(0.56, 0.64, t) * (1 - sst(1.95, 2.15, t)))
    scl(p, "heart", *[1 + 0.4 * back + 0.9 * hit + 0.25 * abs(fast)] * 3)
    scl(p, "mouth", 1 - 0.3 * back + 0.5 * hit, 1 - 0.3 * back + 0.9 * hit, 1 + 0.2 * hit)
    rot(p, "crest", -24 * back + 26 * ring_, 0, 0)
    fish.bell_fins(p, 32 * back - 20 * hit + 18 * ring_, -18 * back + 26 * hit)
    fish.scull(p, lambda u: ring(u, 0.72, 1, 1.9, 1.9) * (1 - ss(2.0, 2.4, u)), t, x=-24, part=8)
    return p


def wisp_open(t):
    """It opens to them: it draws in small first, then every lappet lifts, one after another round the rim, till it stands wide as a flower with
    its lamps out all round and its threads spread like skirts; it hangs so; and folds up again the same way round."""
    p = {}
    shut = window(t, 0.0, 0.4, 0.5, 0.85)
    wide = lambda i: sst(0.5 + 0.09 * i, 1.0 + 0.09 * i, t) * (1 - sst(2.2 + 0.08 * i, 2.75 + 0.08 * i, t))
    all_ = sst(0.55, 1.3, t) * (1 - sst(2.3, 3.1, t))
    fish.wisp_bell(p, 0.9 * shut - 0.75 * all_)
    fish.laps(p, lambda i: 26 * shut - 62 * wide(i), lambda i: 20 * shut - 34 * wide(i))
    fish.threads(p, lambda i, j: (-5 * shut + (17 + 7 * j) * sst(0.6, 1.4, t - 0.09 * j) * (1 - sst(2.2, 2.9, t - 0.06 * j))))
    pos(p, "body", 0, 2.2 * shut - 1.6 * all_, 0)
    rot(p, "body", 9 * all_, 24 * sst(0.5, 1.9, t) * (1 - sst(2.1, 3.2, t)), 0)
    scl(p, "heart", *[1 + 0.7 * all_ + 0.3 * bump(1.75, 0.2)(t)] * 3)
    return p


def wisp_furl(t):
    """Come too close: it snatches every thread up under itself out of harm's way, the rim clapped shut on them, and hangs there small and hard;
    then lets them down one by one."""
    p = {}
    grab = snap(t, 0.12, 0.13, 0.12)
    let = lambda i: 1 - sst(1.25 + 0.17 * i, 1.75 + 0.17 * i, t)
    shut = grab * (1 - sst(1.35, 2.2, t))
    fish.wisp_bell(p, 1.0 * shut)
    fish.laps(p, lambda i: 40 * grab * (1 - sst(1.35 + 0.05 * i, 2.0 + 0.05 * i, t)))
    for i in range(5):
        for j, d in enumerate((-22, -68, -92, -74)):
            rot(p, f"thread_{i + 1}_{j + 1}", *fish.round_about(i, 5, d * snap(t, 0.12 + 0.025 * j, 0.14, 0.1) * let(i), 0.3))
    for i in range(4):
        for j, d in enumerate((-12, -46, -62)):
            rot(p, f"arm_{i + 1}_{j + 1}", *fish.round_about(i, 4, d * snap(t, 0.14 + 0.025 * j, 0.14, 0.1) * let(i), math.pi / 4))
    pos(p, "body", 0, 3.6 * snap(t, 0.1, 0.2, 0.2) * (1 - sst(1.2, 2.5, t)), 0)
    rot(p, "body", 4 * math.sin(TAU * t / 0.12) * window(t, 0.3, 0.4, 0.8, 1.0), 0, 9 * ring(t, 0.3, 1, 1.4, 2) * (1 - ss(1.6, 2.0, t)))
    scl(p, "heart", *[1 - 0.35 * shut] * 3)
    return p


def reed_draw(t):
    """It draws itself back into an S, joint by joint, its leaves standing up along it, and weighs them from there with its head going slowly from
    side to side; and lets itself out straight, long, with a shake of all its leaves."""
    p = {}
    back = lambda u: sst(0.1, 0.65, u) * (1 - sst(1.95, 2.2, u))
    x = look(t, 0.7, 1.0, 1.5, 2.0)
    out = snap(t, 2.0, 0.16, 0.2) * (1 - sst(2.35, 2.75, t))
    rot(p, "body", -24 * back(t), 38 * back(t), 0)
    pos(p, "body", 0, 1.2 * back(t), 4.2 * back(t) - 3.0 * out)
    rot(p, "head", 14 * back(t), -34 * back(t) + 26 * x, 13 * x)
    for i, y in enumerate((-46, -40, 30, 44, 34)):
        rot(p, fish.REED[i], (26, 14, -20, -24, -16)[i] * back(t - 0.04 * i), y * back(t - 0.04 * i) - 6 * out * math.sin(TAU * t / 0.3 - i), 0)
    fish.leaves(p, back, t, -40, 0, 0.05)
    fish.leaves(p, lambda u: math.sin(TAU * u / 0.11) * window(u, 2.05, 2.12, 2.4, 2.6), t, 0, 18, 0.03)
    fish.reed_fins(p, 30 * back(t) + 13 * math.sin(TAU * t / 0.25) * back(t), 0)
    fish.gape(p, 0.2 * back(t), 0.5 * out)
    rot(p, "barbel", -20 * x)
    return p


def reed_stand(t):
    """Looked at, it is a reed: nose down, tail up, leaves laid to the stem, swaying the little that a reed would; one eye comes round to see if that has done;
    then it topples slowly back into being a fish."""
    p = {}
    up = lambda u: sst(0.08, 0.7, u) * (1 - sst(2.6, 3.2, u))
    sway = lambda u: math.sin(TAU * (u - 0.7) / 1.5) * window(u, 0.7, 1.0, 2.3, 2.7)
    peek = window(t, 1.75, 1.95, 2.2, 2.4)
    rot(p, "body", 82 * up(t), 0, 0)
    rot(p, "body", 4 * sway(t), 0, 0)
    pos(p, "body", 0, 9.0 * up(t), 3.0 * up(t))
    chain(p, fish.REED, sway, t, x=4, y=2, lag=0.12, grow=0.3)
    chain(p, fish.REED, lambda u: ring(u, 0.7, 1, 1.4, 2.4) * (1 - ss(1.6, 1.9, u)), t, x=7, lag=0.05)
    rot(p, "head", -40 * peek, 24 * peek, 0)
    for s, k in LR:
        rot(p, f"eye_{s}", 0, 28 * peek, 0)
    fish.leaves(p, up, t, 36, 0, 0.03)
    fish.reed_fins(p, -22 * up(t), 46 * up(t))
    return p


def simple(model, idle, *rows):
    """A fish's few, all from its main idle."""
    def make():
        m = Moments(model, idle)
        write(model, {n: unwind(m.once(length, fn, fps=36, ease=0.1)) for n, length, fn in rows})
    return make


# ================================================================ the Lith
LITH_RIM = {1: (-31, -31), 2: (30, 26), 3: (-34, 22), 4: (33, -18), 5: (-6, 34), 6: (12, -26)}


def lith_rest(p, m, fn, t, out=0.0, up=0.0, lag=0.35):
    """The loose stones of its rim come after it, each in its own time; the tendrils of one that has them later still."""
    for i, (x, z) in LITH_RIM.items():
        v = fn(t - lag * (0.6 + 0.13 * (i * 2 % 7)))
        r = math.hypot(x, z)
        pos(p, f"chunk_{i}", x / r * out * v, up * v, z / r * out * v)
        rot(p, f"chunk_{i}", 0.5 * up * z / r * v, 0.35 * out * v, -0.5 * up * x / r * v)
    for b in m.start:
        if b.startswith("tendril_"):
            j = int(b.rsplit("_", 1)[1])
            rot(p, b, 2.2 * fn(t - 0.3 - 0.13 * j), 0, 1.6 * fn(t - 0.4 - 0.13 * j))


def lith_glow(p, v):
    for b in ("seams", "seams_side", "seams_brow", "seams_crown"):
        scl(p, b, 1 + 0.015 * v, 1 + 0.22 * v, 1 + 0.015 * v)


def lith_lean(m, k):
    """It has seen them: the whole island goes over toward their side, slowly, as if to look under its own brow, its light
    widening in the cracks; stands so; and rights itself, and its stones settle back one after another. k: 1 its left."""
    def f(t):
        p = {}
        back = window(t, 0.0, 0.5, 0.6, 1.1)
        on = lambda u: sst(0.5, 1.6, u) * (1 - sst(2.6, 3.7, u))
        over = ring(t, 1.55, 1, 0.8, 2.0) * (1 - ss(2.4, 2.9, t))
        rot(p, "body", 5 * on(t), -k * 9 * on(t), k * (-4 * back + 17 * on(t) + 2.5 * over))
        pos(p, "body", k * (-2 * back + 8 * on(t)), 3 * back - 4 * on(t), 0)
        lith_rest(p, m, lambda u: on(u) - 0.5 * back, t, 4, 6)
        lith_glow(p, on(t))
        return p
    return f


def lith_bow(m):
    def f(t):
        """The front of it goes down, ton after ton, until it shows them all of its back; dust runs off; and it comes up past level."""
        p = {}
        up = window(t, 0.0, 0.6, 0.7, 1.2)
        down = lambda u: sst(0.6, 1.7, u) * (1 - sst(2.5, 3.5, u))
        after = ring(t, 3.45, 1, 0.9, 2.6) * (1 - ss(3.8, 4.1, t))
        rot(p, "body", -6 * up + 23 * down(t) - 4 * after, 0, 0)
        pos(p, "body", 0, 4 * up - 7 * down(t) + 1.5 * after, -5 * down(t))
        lith_rest(p, m, lambda u: down(u) - 0.5 * window(u, 0.0, 0.6, 0.7, 1.2), t, 2, 8)
        lith_glow(p, -0.6 * down(t))
        return p
    return f


def lith_ruffle(m):
    def f(t):
        """Somebody right up against it: it draws all its loose stones in close, sinks under them, then opens, every stone lifting off
        its rim like a bird easing its feathers, a shudder through the whole, and they come home with a clack each."""
        p = {}
        shut = window(t, 0.0, 0.45, 0.6, 0.9)
        shudder = math.sin(TAU * t / 0.16) * window(t, 0.95, 1.1, 1.5, 1.9)
        pos(p, "body", 0, -4 * shut + 5 * window(t, 0.7, 1.1, 1.7, 2.7), 0)
        rot(p, "body", 0.8 * shudder, 1.8 * shudder, 1.4 * math.sin(TAU * t / 0.21) * window(t, 0.95, 1.1, 1.5, 1.9))
        for i, (x, z) in LITH_RIM.items():
            q = t - 0.05 * (i * 3 % 7)
            v = -0.55 * window(q, 0.0, 0.4, 0.55, 0.8) + snap(q, 0.72, 0.25, 0.3) * (1 - snap(q, 2.0 + 0.09 * i, 0.22, 0.2))
            r = math.hypot(x, z)
            pos(p, f"chunk_{i}", 11 * x / r * v, 5 * v, 11 * z / r * v)
            rot(p, f"chunk_{i}", 13 * z / r * v + 3 * shudder * v, 8 * v, -13 * x / r * v)
        lith_glow(p, 1.3 * window(t, 0.75, 1.1, 1.8, 2.6))
        return p
    return f


def lith_left(m):
    def f(t):
        """They go: it swings a little way round after them, tail first, hangs back, and turns to its own way again."""
        p = {}
        on = lambda u: sst(0.3, 1.5, u) * (1 - sst(2.3, 3.6, u))
        rot(p, "body", -8 * on(t), 24 * on(t), -7 * on(t))
        pos(p, "body", 0, 3 * on(t), 6 * on(t))
        lith_rest(p, m, on, t, 5, -4)
        lith_glow(p, 0.7 * on(t))
        return p
    return f


def lith():
    m = Moments("lith", "swim")
    write("lith", {n: m.once(length, fn, fps=20, ease=0.15) for n, length, fn in
                   (("seen_lean_l", 4.2, lith_lean(m, 1)), ("seen_lean_r", 4.2, lith_lean(m, -1)), ("bow_tip", 4.2, lith_bow(m)),
                    ("near_ruffle", 3.2, lith_ruffle(m)), ("left_after", 4.0, lith_left(m)))})


MODELS = {"tear_frog": tear_frog, "tear_cube": tear_cube, "knucklebone": knucklebone, "rasp": rasp, "tideray": tideray, "lith": lith,
          "moonfish": simple("moonfish", "glide", ("seen_fill", 2.9, moon_fill), ("near_eye", 2.6, moon_eye)),
          "skylance": simple("skylance", "glide", ("seen_flash", 1.6, lance_flash), ("stared_point", 2.5, lance_point)),
          "skyray": simple("skyray", "glide", ("seen_heel", 2.6, ray_heel), ("flyby_roll", 2.1, ray_pass)),
          "gloamfish": simple("gloamfish", "glide", ("seen_lamp", 2.7, gloam_raise), ("stared_dark", 2.9, gloam_dark)),
          "bellfish": simple("bellfish", "glide", ("near_peer", 3.0, bell_peer), ("seen_toll", 2.7, bell_toll)),
          "deepwisp": simple("deepwisp", "sink", ("seen_open", 3.5, wisp_open), ("near_furl", 2.7, wisp_furl)),
          "reedlance": simple("reedlance", "glide", ("seen_draw", 2.9, reed_draw), ("stared_reed", 3.4, reed_stand))}


if __name__ == "__main__":
    for name in sys.argv[1:] or MODELS:
        MODELS[name]()
