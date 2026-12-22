#!/usr/bin/env python3
"""The Veilwing's clips (sky_dragon.py builds the model; run that first).

Personality: calm, high and unhurried, a thing that lands only because it must. In the air its long wings do as little
as they can: a beat is slow and runs out along the wing like a wave, the hand arriving long after the arm, and between
beats it hangs on still wings, trimming with its hind vanes and streamers. Its long neck floats. Perched it is upright
and aloof like a crane: it draws its neck into a tall S, opens its wings to the wind and lets them lift, and preens
along them. Angry, all that length goes stiff and it falls like a spear, wings shut to two blades.

Usage: python3 scripts/models/sky_dragon_anims.py
"""
import math

import cluster_dragon_anims as C
import wild_dragon_anims as W
from animlib import write
from posekit import TAU, check_loop, clip, pos, rot, sst, window

M = "sky_dragon"
PL = C.PL
SIDES = (("right", 1), ("left", -1))


def vanes(p, lift=0.0, sweep=0.0, roll=0.0):
    """The hind wings: lift raises both tips, sweep folds them back along the tail, roll works them against each other."""
    for side, s in SIDES:
        rot(p, "vane_" + side, 0, s * -sweep, s * (lift + s * roll))


def streamers(p, t, L, n=2, amp=8.0, rise=3.0, spread=0.0):
    """The two streamers: a slow wave each, a little out of step, the outer halves late."""
    for side, s in SIDES:
        ph = TAU * n * t / L + (0.7 if s > 0 else 0.0)
        rot(p, "fin_" + side, rise * math.sin(ph - 0.6), s * -spread + 0.5 * amp * math.sin(ph), 0)
        rot(p, "streamer_" + side, 1.6 * rise * math.sin(ph - 1.6), amp * math.sin(ph - 1.1), 0)


def barbels(p, t, L, n=3, back=0.0):
    for side, s in SIDES:
        ph = TAU * n * t / L + s
        rot(p, "frill_" + side, 6 * math.sin(ph) - 10 * back, 5 * math.sin(ph - 0.9) + s * 8 * back, 0)


def long_beat(p, ph, amp=20.0, bias=8.0, heave=3.0):
    """One slow beat running out along the wing: each joint later and freer than the last."""
    up = max(0.0, math.cos(ph))
    C.both(p, (0, -5 * math.cos(ph + 0.3), bias + amp * math.sin(ph)),
           (0, 10 * up, 0.7 * amp * math.sin(ph - 1.0)),
           (0, 14 * max(0.0, math.cos(ph - 0.7)), 0.9 * amp * math.sin(ph - 1.9)))
    h = -math.cos(ph - 0.5 * math.pi - 0.6)
    pos(p, "root", 0, heave * h, 0)
    rot(p, "body", -1.6 * h, 0, 0)
    rot(p, "neck_1", 2.6 * h, 0, 0)
    rot(p, "neck_2", 1.2 * h, 0, 0)
    rot(p, "neck_4", -1.6 * h, 0, 0)
    rot(p, "head", -1.8 * h, 0, 0)


def flying(L, beats, set_from=None, amp=20.0, scan=1.0):
    """A loop of `beats` slow beats; after set_from (a share of L) the wings hold, set and trembling."""
    T = L if set_from is None else L * set_from

    def fn(t):
        p = {}
        C.flight_base(p)
        w = 1.0
        if set_from is not None:
            w = 1 - window(t, T - 0.5, T + 0.2, L - 0.9, L)
        ph = 0.5 * math.pi + TAU * beats * min(t, T) / T
        q = {}
        long_beat(q, ph, amp * (0.25 + 0.75 * w))
        for b, ch in q.items():
            for c, v in ch.items():
                (pos if c == "position" else rot)(p, b, *v)
        tremble = (1 - w) * math.sin(TAU * round(L * 2.5) * t / L)
        C.both(p, (0, 0, 0), (0, 0, 0.4 * tremble), (0, 0, 1.2 * tremble))
        a = TAU * t / L
        rot(p, "body", 0, 0, 5 * math.sin(a))
        rot(p, "head", 5 * scan * (0.5 + 0.5 * math.sin(a + 1)), 13 * scan * math.sin(a), -4 * math.sin(a - 0.3))
        C.neck_s(p, yaw=10 * scan * math.sin(a + 0.5))
        C.tail_wave(p, t, L, yaw=3.5, pitch=1.2, lag=0.55)
        vanes(p, lift=5 + 5 * math.sin(TAU * beats * t / L - 1.4) * w, roll=4 * math.sin(a - 0.6))
        streamers(p, t, L)
        barbels(p, t, L, back=1.0)
        return p
    return fn


def soar(t):
    """Soaring a circle (12 s): no beat at all, a long roll into the turn and out, the wingtips bent up by the load."""
    L = 12.0
    p = {}
    C.flight_base(p)
    a = TAU * t / L
    roll = 17 * math.sin(a)
    rot(p, "body", 0, 0, roll)
    pos(p, "root", 0, 4 * math.sin(a + 1.4), 0)
    flex = 2 * math.sin(2 * a)
    C.wing(p, True, (0, 0, 4 + 0.3 * roll), (0, 0, 5 + flex), (0, 0, 11 + 0.3 * roll + flex))
    C.wing(p, False, (0, 0, 4 - 0.3 * roll), (0, 0, 5 + flex), (0, 0, 11 - 0.3 * roll + flex))
    C.neck_s(p, yaw=-0.8 * roll)
    rot(p, "head", 0, -0.5 * roll, -0.7 * roll)
    C.tail_wave(p, t, L / 2, yaw=4, pitch=0.8)
    for i, n in enumerate(C.TAIL):
        rot(p, n, 0, 0.05 * roll * i, 0)
    vanes(p, lift=6, roll=-0.7 * roll)
    streamers(p, t, L, n=3, spread=3)
    barbels(p, t, L, n=4, back=1.0)
    return p


def dressed(fn, L, sweep=0.0, lift=0.0, spread=0.0, n=2, back=0.4, roar=None):
    """An Eyrie Dragon's pose given what only this one has: vanes, streamers, barbels. roar (a, b, c, d) flares them."""
    def g(t):
        p = fn(t)
        k = window(t, *roar) if roar else 0.0
        vanes(p, lift=lift + 22 * k, sweep=sweep * (1 - k))
        streamers(p, t, L, n=n, amp=6, spread=spread + 12 * k)
        barbels(p, t, L, n=n, back=back * (1 - k))
        return p
    return g


def aloof(p, t, seed):
    """What its perch has: the neck held in a tall S, the head turning in slow level sweeps, never a snap."""
    C.neck_s(p, base=-8, s=1.0, lift=12)
    rot(p, "head", 27, 0, 0)
    a = TAU * t / PL
    y = math.sin(a + seed) * 0.7 + math.sin(2 * a + 2.1 * seed) * 0.3
    C.neck_s(p, yaw=16 * y)
    rot(p, "head", 2 * math.sin(2 * a + seed), 14 * y, 3 * math.sin(a + seed + 0.8))
    vanes(p, sweep=48, lift=-10 + 2 * math.sin(2 * a))
    streamers(p, t, PL, n=1, amp=5, rise=2)
    barbels(p, t, PL, n=2)


def perch(fn, seed):
    return W.wrap(fn, lambda p, t: aloof(p, t, seed))


def perch_sail(t):
    """The wind takes its wings (8 s): it half opens them, they fill and lift, it rises on its toes, nearly goes, lets
    them down again."""
    p = {}
    C.perch_base(p, t, PL)
    o = window(t, 0.8, 2.6, 5.2, 7.2)
    C.folded(p, -0.62 * o, -0.72 * o, -0.8 * o)
    gust = o * (math.sin(TAU * t / 1.6) * 0.6 + math.sin(TAU * t / 0.8 + 1) * 0.25)
    C.both(p, (-8 * o, 0, 12 * o + 5 * gust), (0, 0, 6 * gust), (0, 0, 9 * math.sin(TAU * t / 1.6 - 1.2) * o))
    pos(p, "body", 0, 1.8 * o + 0.9 * gust, 0)
    rot(p, "body", -5 * o, 0, 1.5 * gust)
    aloof(p, t, 5)
    rot(p, "head", -10 * o, 0, 0)
    vanes(p, sweep=-34 * o, lift=16 * o + 5 * gust)
    return p


def perch_preen(t):
    """It preens (8 s): the long neck folds right back along its side and the beak draws down the leading edge in three
    slow strokes, eyes half shut; the wing lifts a little to meet it."""
    p = {}
    C.perch_base(p, t, PL)
    o = window(t, 0.6, 2.0, 5.8, 7.4)
    stroke = window(t, 1.9, 2.3, 5.4, 5.9) * math.sin(TAU * t / 1.25)
    for n, x, y in zip(C.NECK, (-14, -6, 8, 12), (34, 40, 36, 24)):
        rot(p, n, x * o, (y + 3 * stroke) * o, 0)
    rot(p, "head", (24 + 9 * stroke) * o, 26 * o, 12 * o)
    rot(p, "jaw", 5 * o * (0.5 + 0.5 * math.sin(TAU * t / 0.3)) * window(t, 1.9, 2.3, 5.4, 5.9), 0, 0)
    C.wing(p, False, (-6 * o, 0, 9 * o), (0, 0, 0), (0, 0, 4 * stroke * o))
    C.eyes(p, 0.6 * o)
    vanes(p, sweep=48, lift=-10)
    streamers(p, t, PL, n=1, amp=5, rise=2)
    barbels(p, t, PL, n=2)
    return p


def sniff(t):
    """It has come down to look at someone (8 s, once): the tall neck unrolls towards them, the head hangs at their
    height, tips one way and then the other, breathes them in with the barbels reaching, and draws slowly back up."""
    p = {}
    C.perch_base(p, t, PL)
    down = sst(0.3, 2.2, t) * (1 - sst(6.2, 7.8, t))
    tall = 1 - down
    C.neck_s(p, base=-8 * tall + 17 * down, s=1 - 0.7 * down, lift=12 * tall)
    rot(p, "head", 27 * tall - 26 * down, 0, 0)
    tip = window(t, 2.2, 2.9, 3.6, 4.2) - window(t, 4.0, 4.6, 5.4, 6.2)
    rot(p, "head", 0, 7 * tip, 15 * tip)
    C.neck_s(p, yaw=6 * tip)
    breath = window(t, 2.3, 2.6, 5.7, 6.1) * max(0.0, math.sin(TAU * t / 0.8)) ** 2
    rot(p, "jaw", 5 * breath, 0, 0)
    pos(p, "head", 0, 0, -0.9 * breath)
    C.crouch(p, 5 * down, fore=1.3, hind=0.6)
    vanes(p, sweep=48, lift=-10 + 6 * down)
    streamers(p, t, PL, n=1, amp=5, rise=2)
    barbels(p, t, PL, n=2, back=-1.6 * down)
    return p


def main():
    f = C.faced
    clips = {
        "fly": clip(4.4, f("fly", flying(4.4, 2, amp=25, scan=0.6)), fps=20),
        "fly_lazy": clip(9.0, f("fly_lazy", flying(9.0, 2, set_from=0.55, amp=21)), fps=14),
        "glide": clip(10.0, f("glide", flying(10.0, 1, set_from=0.3, amp=9)), fps=12),
        "soar": clip(12.0, f("soar", soar), fps=12),
        "hover": clip(1.4, f("hover", dressed(C.hover, 1.4, lift=14, n=1)), fps=24),
        "charge": clip(1.0, f("charge", dressed(C.charge, 1.0, sweep=52, n=2, back=1.0, spread=-8)), fps=24),
        "perch_idle": clip(PL, f("perch_idle", perch(C.perch_idle, 1)), fps=12),
        "perch_breathe": clip(PL, f("perch_breathe", perch(C.perch_breathe, 2)), fps=12),
        "perch_look": clip(PL, f("perch_look", perch(C.perch_look, 3)), fps=12),
        "perch_wing_stretch": clip(PL, f("perch_wing_stretch", perch(C.perch_wing_stretch, 4)), fps=16),
        "perch_tail_sweep": clip(PL, f("perch_tail_sweep", perch(C.perch_tail_sweep, 6)), fps=12),
        "perch_sail": clip(PL, f("perch_sail", perch_sail), fps=16),
        "perch_preen": clip(PL, f("perch_preen", perch_preen), fps=20),
        "roar": clip(2.0, f("roar", dressed(C.roar, 2.0, sweep=10, roar=(0.2, 0.5, 1.4, 1.9))), loop=False, fps=24),
        "sniff": clip(PL, f("sniff", sniff), loop=False, fps=20),
        "spit": clip(0.9, f("spit", dressed(C.spit, 0.9, n=1, roar=(0.15, 0.3, 0.5, 0.8))), loop=False, fps=30),
        "land": clip(2.6, f("land", dressed(C.land, 2.6, sweep=30, lift=4, roar=(0.2, 0.7, 1.4, 2.2))), loop=False, fps=30),
        "takeoff": clip(2.2, f("takeoff", dressed(C.takeoff, 2.2, sweep=34, roar=(0.7, 1.2, 1.7, 2.2))), loop=False, fps=30),
        "rest_curled": clip(10.0, f("rest_curled", dressed(C.rest_curled, 10.0, sweep=62, lift=-14, n=1, back=0.8)), fps=10),
        "hurt": clip(0.55, f("hurt", C.hurt), loop=False, fps=30),
        "death": clip(10.0, f("death", dressed(C.death, 10.0, sweep=20, spread=8)), loop="hold", fps=12),
    }
    for n, c in clips.items():
        if c.get("loop") is True:
            check_loop(n, c)
    write(M, clips)


if __name__ == "__main__":
    main()
