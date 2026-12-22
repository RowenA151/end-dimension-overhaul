#!/usr/bin/env python3
"""The Eyas's clips (young_dragon.py builds the model; run that first).

Personality: a nestling. Everything is too fast, too big or slightly off: it flies in flurries of beats with its body
swinging under them, glides with a wobble it keeps catching late, and never sits still. Perched its head tilts right
over to look at things, its ears turn, its stubby tail wags; it practises its wings until they lift its front feet,
begs with its mouth wide open, and nods off sitting up and starts awake.

Usage: python3 scripts/models/young_dragon_anims.py
"""
import math

import cluster_dragon_anims as C
import wild_dragon_anims as W
from animlib import write
from posekit import TAU, check_loop, clip, pos, rot, settle, sst, window

M = "young_dragon"
PL = C.PL
REST = 44.0  # how far its ears stand out


def ears(p, t, back=0.0, right=None, flutter=0.0):
    """back 1 flat along the head .. -1 pricked forward; right (or both) for one ear on its own."""
    for side, s, v in (("right", 1, back if right is None else right), ("left", -1, back)):
        rot(p, "frill_" + side, 0, s * (0.7 * REST * v + flutter * math.sin(TAU * t / 0.1)), s * 6 * v)


def tuft(p, wag=0.0, fluff=0.0):
    rot(p, "tail_fin", 0, wag, 0)
    rot(p, "fin_right", 0, -12 * fluff, 0)
    rot(p, "fin_left", 0, 12 * fluff, 0)


def crouch(p, d):
    """Its legs are 29 px, not 40: bent to sink the body d px."""
    C.crouch(p, d * 40 / 29)
    pos(p, "body", 0, d * 11 / 29, 0)


def flurry(L, beats, amp=42.0, wobble=7.0):
    """Beats far too fast, the body swinging under them and the legs dangling half tucked."""
    def fn(t):
        p = {}
        pos(p, "root", 0, C.FLY_Y, 0)
        C.tucked(p, 0.7)
        C.neck_s(p, base=4)
        C.beat(p, 0.5 * math.pi + TAU * beats * t / L, amp, 10, sweep=12, upfold=16, flex=10, heave=2.4)
        a = TAU * t / L
        rot(p, "body", 3 * math.sin(2 * a), 4 * math.sin(a + 0.8), wobble * math.sin(a))
        rot(p, "head", -6 + 3 * math.sin(2 * a + 1), -5 * math.sin(a), -0.8 * wobble * math.sin(a - 0.5))
        for side, s in (("right", 0), ("left", 1.6)):
            rot(p, "hindleg_lower_" + side, 9 * math.sin(TAU * beats / 2 * t / L * 2 + s), 0, 0)
            rot(p, "foreleg_lower_" + side, 7 * math.sin(TAU * beats / 2 * t / L * 2 + s + 1), 0, 0)
        C.tail_wave(p, t, L, yaw=5, pitch=2)
        ears(p, t, back=0.8, flutter=3)
        tuft(p, 10 * math.sin(2 * a), 0.4)
        return p
    return fn


def glide(t):
    """A glide it has not quite learnt (8 s): it tips, catches itself late with a scramble of beats, twice, once each way."""
    L = 8.0
    p = {}
    pos(p, "root", 0, C.FLY_Y, 0)
    C.tucked(p, 0.85)
    C.neck_s(p, base=6)
    rot(p, "head", -8, 0, 0)
    C.both(p, (0, 0, 10), (0, 0, 3), (0, 0, 4))
    for c, s in ((1.0, 1), (5.0, -1)):
        tip = window(t, c, c + 1.1, c + 1.3, c + 1.8)
        roll = s * 16 * tip + s * settle(t, c + 1.7, -7, 1.3, 2.6) * (1 - sst(c + 2.4, c + 2.9, t))
        rot(p, "body", 4 * tip, 0, roll)
        rot(p, "head", -4 * tip, -s * 8 * tip, -0.9 * roll)
        g = window(t, c + 1.0, c + 1.2, c + 1.9, c + 2.3)
        if g > 0:
            C.beat(p, 0.5 * math.pi + TAU * (t - c - 1.0) / 0.3, 34, 6, upfold=12, flex=8, heave=1.6, g=g)
        pos(p, "root", 0, -4 * tip, 0)
        rot(p, "tail_1", 0, -s * 12 * tip, 0)
    a = TAU * t / L
    rot(p, "body", 0, 0, 2.5 * math.sin(4 * a))
    C.tail_wave(p, t, L / 4, yaw=3, pitch=1.5)
    ears(p, t, back=0.6)
    tuft(p, 8 * math.sin(4 * a), 0.3)
    return p


def fidget(p, t, seed, amount=1.0):
    """What every perch of its has: quick looks with the whole head tipped over, one ear at a time, a wagging tail."""
    y, x, z = W.snaps(t, PL, seed, n=6, move=0.2)
    rot(p, "head", 8 * x * amount, 26 * y * amount, 20 * z * amount)
    rot(p, "neck_4", 0, 8 * y * amount, 0)
    tw = sum(window(t, c, c + 0.06, c + 0.14, c + 0.34) for c in (1.3, 1.75, 5.2))
    tl = sum(window(t, c, c + 0.06, c + 0.14, c + 0.34) for c in (3.1, 6.4, 6.8))
    ears(p, t, back=-0.2 + 0.7 * tl, right=-0.2 + 0.7 * tw)
    wag = window(t, 2.0, 2.4, 4.2, 4.8) * amount
    for i, n in enumerate(C.TAIL):
        rot(p, n, -1.5, 5 * wag * math.sin(TAU * t / 0.5 - 0.3 * i), 0)
    tuft(p, 12 * wag * math.sin(TAU * t / 0.5 - 2.4), 0.3 * wag)


def perch(fn, seed, amount=1.0):
    return W.wrap(fn, lambda p, t: fidget(p, t, seed, amount))


def perch_practice(t):
    """Wing practice (8 s): it opens them, works up to a blur, its front feet leave the ground, it is astonished, drops."""
    p = {}
    C.perch_base(p, t, PL)
    o = window(t, 0.5, 1.2, 5.6, 6.6)
    C.folded(p, -o, -o, -o)
    g = window(t, 1.2, 2.4, 5.0, 5.6)
    C.both(p, (0, 0, 16 * o), (0, 0, 4 * o), (0, 0, 0))
    if g > 0:
        q = {}
        C.beat(q, TAU * t / 0.26, 36, 4, upfold=10, flex=8, heave=0.6, g=g)
        for n in ("wing_arm", "wing_fore", "wing_tip"):
            for s in ("_right", "_left"):
                rot(p, n + s, *q[n + s]["rotation"])
    up = window(t, 3.0, 3.6, 4.7, 5.1)
    pos(p, "body", 0, 1.5 * up, 0)
    rot(p, "body", -13 * up, 0, 3 * up * math.sin(TAU * t / 0.52))
    for s, k in (("right", 0), ("left", 1.5)):
        rot(p, "foreleg_upper_" + s, 24 * up + 7 * up * math.sin(TAU * t / 0.4 + k), 0, 0)
        rot(p, "foreleg_lower_" + s, -30 * up, 0, 0)
        rot(p, "hindleg_upper_" + s, 13 * up, 0, 0)
    rot(p, "head", 6 * up + 14 * window(t, 5.0, 5.3, 6.0, 6.8), 0, 0)
    rot(p, "jaw", 14 * up, 0, 0)
    d = 3 * window(t, 0.8, 1.6, 2.6, 3.1) + 4 * window(t, 5.0, 5.2, 5.4, 6.0)
    crouch(p, d)
    ears(p, t, back=0.9 * g - 0.8 * up, flutter=3 * g)
    tuft(p, 0, g)
    return p


def perch_beg(t):
    """Begging (8 s): neck stretched up, mouth wide, head bobbing and wings shivering at its sides; it stops, looks to
    see if that worked, and does it again."""
    p = {}
    C.perch_base(p, t, PL)
    b = window(t, 0.5, 0.9, 2.9, 3.2) + window(t, 4.6, 5.0, 6.9, 7.3)
    look = window(t, 3.2, 3.5, 4.3, 4.6)
    bob = math.sin(TAU * t / 0.4)
    C.neck_s(p, lift=20 * b + 4 * b * bob)
    rot(p, "head", -20 * b + 6 * b * bob, 24 * look, 22 * look)
    rot(p, "jaw", (30 + 8 * math.sin(TAU * t / 0.4 - 0.6)) * b, 0, 0)
    C.both(p, (0, 0, (6 + 5 * math.sin(TAU * t / 0.13)) * b), (0, 0, 0), (0, 0, 3 * b * math.sin(TAU * t / 0.13 - 1)))
    crouch(p, 3 * b)
    C.eyes(p, 0.7 * b)
    ears(p, t, back=0.5 * b - 0.7 * look)
    for i, n in enumerate(C.TAIL):
        rot(p, n, 0, 5 * b * math.sin(TAU * t / 0.4 - 0.4 * i), 0)
    tuft(p, 12 * b * bob, 0.4)
    return p


def perch_nod(t):
    """Nodding off (8 s): the lids sink, the head sinks after them, further, and it jerks awake and pretends it wasn't."""
    p = {}
    C.perch_base(p, t, PL)
    d = sst(0.6, 4.6, t) * (1 - sst(4.7, 4.95, t))
    dip = d * (1 + 0.12 * math.sin(TAU * t / 1.6))
    C.neck_s(p, base=17 * dip)
    rot(p, "head", 20 * dip, 0, 14 * dip)
    crouch(p, 3 * d)
    C.eyes(p, sst(0.4, 3.2, t) * (1 - sst(4.65, 4.75, t)))
    wake = window(t, 4.7, 4.95, 5.6, 6.6)
    rot(p, "head", -12 * wake, 0, 0)
    C.neck_s(p, lift=9 * wake)
    y = window(t, 5.2, 5.4, 5.9, 6.1) - window(t, 6.1, 6.3, 6.8, 7.2)
    rot(p, "head", 0, 30 * y, 0)
    ears(p, t, back=0.7 * d - 0.9 * wake)
    tuft(p, 0, wake)
    return p


def call(t):
    """Calling to a parent that no longer answers (2 s, over any flight): the neck stretches out and up, the mouth opens
    wide and shakes with it, the ears flat; then the head sinks and the ears come up to listen."""
    p = {}
    e = window(t, 0.0, 0.35, 1.05, 1.4)
    listen = window(t, 1.2, 1.5, 1.7, 2.0)
    C.neck_s(p, base=4, s=1 - 0.6 * e, lift=22 * e - 6 * listen)
    rot(p, "head", -8 - 16 * e + 10 * listen, 0, 14 * listen)
    rot(p, "jaw", (36 + 5 * math.sin(TAU * t / 0.16)) * window(t, 0.2, 0.4, 0.95, 1.25), 0, 0)
    ears(p, t, back=0.8 + 0.2 * e - 1.6 * listen)
    return p


def main():
    f = C.faced

    def plain(fn, back=0.6, fluff=0.0):
        def life(p, t):
            ears(p, t, back)
            tuft(p, 0, fluff)
        return W.wrap(fn, life)

    clips = {
        "fly": clip(1.6, f("fly", flurry(1.6, 4)), fps=40),
        "glide": clip(8.0, f("glide", glide), fps=24),
        "hover": clip(1.2, f("hover", W.wrap(flurry(1.2, 4, 46, 4), lambda p, t: rot(p, "body", -14))), fps=48),
        "perch_idle": clip(PL, f("perch_idle", perch(C.perch_idle, 1)), fps=16),
        "perch_breathe": clip(PL, f("perch_breathe", perch(C.perch_breathe, 2, 0.6)), fps=16),
        "perch_look": clip(PL, f("perch_look", perch(C.perch_look, 3, 0.6)), fps=16),
        "perch_wing_stretch": clip(PL, f("perch_wing_stretch", perch(C.perch_wing_stretch, 4, 0.5)), fps=16),
        "perch_scratch": clip(PL, f("perch_scratch", W.wrap(W.perch_scratch, lambda p, t: None)), fps=24),
        "perch_shake": clip(PL, f("perch_shake", W.wrap(W.perch_shake, lambda p, t: None)), fps=30),
        "perch_practice": clip(PL, f("perch_practice", perch_practice), fps=30),
        "perch_beg": clip(PL, f("perch_beg", perch_beg), fps=30),
        "perch_nod": clip(PL, f("perch_nod", perch_nod), fps=16),
        "call": clip(2.0, f("call", call), loop=False, fps=24),
        "hurt": clip(0.55, f("hurt", W.wrap(C.hurt, lambda p, t: ears(p, t, back=window(t, 0.0, 0.06, 0.3, 0.55)))), loop=False, fps=30),
        "death": clip(10.0, f("death", plain(C.death, 0.8)), loop="hold", fps=12),
    }
    for n, c in clips.items():
        if c.get("loop") is True:
            check_loop(n, c)
    write(M, clips)


if __name__ == "__main__":
    main()
