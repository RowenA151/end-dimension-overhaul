#!/usr/bin/env python3
"""What the creatures of the tears, the sky and the air do with themselves when nobody asks anything of them
(alive/antic/WaterPastimes), more of their idles, and their games with one another (alive/Encounters, pond/CubeCompany).
Every clip leaves the creature's main idle and comes back to it (moments.Moments).

Run after the creature's own scripts:  python3 scripts/models/water_pastimes.py [model ...]
Directions in the JSON: +X nose-down, +Y to the creature's right, +Z leans its top to its left.
"""
import math
import sys

import brew_antics as brew
import fish_moods as fish
import puffwisp_anims as pw
import skyfish_moods as sky
import void_mote as vm
from animlib import TAU, bump, write
from clipends import unwind
from moments import Moments, arc, snap
from posekit import pos, rot, scl, ss, sst, window
from tear_cube_moods import body, drips, lean, spread
from water_antics import FROG_LEGS, LITH_RIM, LR, SIDES, chain, lids, lith_glow, lith_rest, look, ring, sacs, throat


class Limbs(Moments):
    """Moments whose planted feet can be picked up: what lift() adds in a pose goes on top of the leg that stands."""
    def __init__(self, *a, **k):
        self.extra = {}
        super().__init__(*a, **k)

    def lift(self, bone, x=0.0, y=0.0, z=0.0):
        e = self.extra.setdefault(bone, [0.0, 0.0, 0.0])
        for i, v in enumerate((x, y, z)):
            e[i] += v

    def plant(self, pose, warm):
        pose = super().plant(pose, warm)
        for b, v in self.extra.items():
            r = pose.setdefault(b, {}).get("rotation", [0.0, 0.0, 0.0])
            pose[b]["rotation"] = [x + y for x, y in zip(r, v)]
        self.extra.clear()
        return pose


# ================================================================ the Tear Frog
def tongue(p, out, side=0.0, up=0.0):
    scl(p, "tongue", 1, 1, 1 + 5.5 * out)
    rot(p, "tongue", -34 * out - up * out, side * out)
    pos(p, "tongue", 0, 1.1 * out, -0.6 * out)


def frog_miss(m):
    def f(t):
        """A mote goes by. Eyes up, head after it, tongue: short. It shuffles round, waits with its throat going, tongue: short
        again. Then it goes with its whole body and lands on its chin; stays there; and swallows, as if it had been one."""
        p = {}
        on = sst(0.0, 0.35, t) * (1 - sst(4.7, 5.15, t))
        x = 0.9 * sst(0.1, 0.5, t) - 1.8 * sst(1.35, 1.95, t) + 1.5 * sst(2.75, 3.1, t) - 0.6 * sst(4.1, 4.6, t)
        draw = window(t, 0.55, 0.8, 0.84, 0.9) + 1.15 * window(t, 2.0, 2.3, 2.34, 2.4) + 1.7 * window(t, 2.95, 3.32, 3.38, 3.46)
        h1, h2 = snap(t, 0.86, 0.06, 0.1) * (1 - sst(1.02, 1.2, t)), snap(t, 2.36, 0.06, 0.1) * (1 - sst(2.52, 2.72, t))
        fly = snap(t, 3.4, 0.12, 0.05) * (1 - sst(4.12, 4.62, t))
        chin = ring(t, 3.52, 1, 3.4, 5) * (1 - ss(4.0, 4.2, t))
        gulp = bump(4.32, 0.12)(t)
        pos(p, "body", 1.0 * x, 1.0 * on - 1.3 * draw + 0.5 * (h1 + h2) - 3.1 * fly + 0.7 * chin - 0.6 * gulp, 1.7 * draw - 1.7 * (h1 + h2) - 4.6 * fly)
        rot(p, "body", -9 * on - 5 * draw + 10 * (h1 + h2) + 17 * fly - 2 * chin, 9 * x * on, -4 * x * on)
        rot(p, "head", 3 * on - 9 * (h1 + h2) - 16 * fly + 5 * chin + 8 * gulp, 26 * x * on, 9 * x * on)
        rot(p, "jaw", 30 * (snap(t, 0.83, 0.06, 0.1) * (1 - sst(1.1, 1.24, t)) + snap(t, 2.33, 0.06, 0.1) * (1 - sst(2.62, 2.76, t)))
            + 34 * snap(t, 3.37, 0.07, 0.0) * (1 - snap(t, 3.56, 0.08, 0.0)))
        o = snap(t, 0.87, 0.05, 0.05) * (1 - sst(1.0, 1.14, t)) + snap(t, 2.37, 0.05, 0.05) * (1 - sst(2.5, 2.66, t)) + 0.8 * snap(t, 3.42, 0.05, 0.0) * (1 - sst(3.5, 3.6, t))
        tongue(p, min(1.1, o), 24 if t < 1.6 else -22, 10)
        lids(p, min(1.0, gulp + window(t, 3.5, 3.56, 3.8, 3.95) + 0.8 * bump(1.3, 0.07)(t)), 0.9 * on * (1 - fly))
        beat = max(0.0, math.sin(TAU * t / 0.3)) * window(t, 1.35, 1.5, 1.9, 2.05)
        throat(p, 0.45 * beat + 0.8 * gulp)
        sacs(p, lambda u: 0.22 * ring(u, 0.9, 1, 3, 6) * (1 - ss(1.3, 1.5, u)) + 0.22 * ring(u, 2.4, 1, 3, 6) * (1 - ss(2.8, 2.95, u))
             + 0.4 * ring(u, 3.5, 1, 3.2, 4) * (1 - ss(4.3, 4.6, u)), t)
        if fly > 0:
            for s, k in SIDES:
                m.lift("arm_" + s, 0, 0, -k * 20 * fly)
        return p
    return f


def frog_brink(m):
    """At a drop: chin over it, and down, one eye and then the other. An arm goes over and feels for something to stand on, feels
    again lower; the edge lets go under it. It goes down in front with a start, holds on with everything, hauls itself back up
    onto its haunches, and looks at the edge from there."""
    def f(t):
        p = {}
        over = sst(0.1, 0.75, t) * (1 - snap(t, 3.0, 0.32, 0.0))
        x = look(t, 0.7, 1.0, 1.45, 1.9) * over
        feel = sst(1.6, 1.95, t) * (1 - snap(t, 2.98, 0.2, 0.0))
        grope = math.sin(TAU * (t - 1.9) / 0.42) * window(t, 1.9, 2.0, 2.45, 2.6)
        slip = snap(t, 2.58, 0.08, 0.25) * (1 - snap(t, 2.98, 0.24, 0.0))
        back = snap(t, 3.02, 0.26, 0.15) * (1 - sst(3.95, 4.55, t))
        quake = math.sin(TAU * t / 0.09) * window(t, 2.66, 2.72, 2.9, 3.0)
        pos(p, "body", 0.7 * x - 0.8 * feel, -1.0 * over - 1.6 * slip + 0.6 * back + 0.15 * quake, -2.0 * over - 1.9 * slip + 3.0 * back)
        rot(p, "body", 7 * over + 9 * slip - 11 * back, 3 * x + 4 * feel, 5 * feel + 6 * slip + 1.2 * quake)
        rot(p, "head", 27 * over + 5 * feel - 24 * slip - 2 * back + 13 * window(t, 3.4, 3.6, 3.75, 4.0), 19 * x + 9 * feel, -9 * x - 8 * feel)
        m.lift("arm_right", -18 * window(t, 1.55, 1.75, 1.8, 2.0) + 24 * feel + 13 * grope + 22 * slip, 0, 14 * feel - 8 * grope)
        m.lift("hand_right", 28 * feel - 22 * grope, 0, 0)
        for i, (s, k) in enumerate(SIDES):  # scrabbling
            w = math.sin(TAU * t / 0.16 + i * math.pi) * window(t, 2.66, 2.72, 3.1, 3.22)
            m.lift("foot_" + s, 13 * max(0, w))
        for i, (s, _) in enumerate(SIDES):
            pos(p, "eye_" + s, 0, 0.9 * bump(1.0 + 0.45 * i, 0.16)(t) * over + 0.9 * slip - 1.3 * bump(3.55 + 0.07 * i, 0.08)(t), 0)
        sacs(p, lambda u: 0.1 * over - 0.17 * window(u, 2.58, 2.64, 2.95, 3.05) + 0.38 * ring(u, 3.1, 1, 2.6, 3.4) * (1 - ss(4.1, 4.4, u)), t)
        throat(p, 0.3 * slip + 0.55 * max(0.0, math.sin(TAU * t / 0.34)) * window(t, 3.3, 3.45, 4.0, 4.2))
        rot(p, "jaw", 14 * window(t, 2.58, 2.66, 2.8, 3.0))
        return p
    return f


def frog_rub(m):
    """Alongside a rock (it is on the frog's right): it leans the whole length of itself on it and rubs, back and forward, short
    and then long; finds the spot, and stands there with its eyes shut and one hind foot drumming; a last long one, and a shake."""
    def f(t):
        p = {}
        on = sst(0.15, 0.6, t) * (1 - sst(3.55, 3.95, t))
        go = (math.sin(TAU * (t - 0.6) / 0.5) * window(t, 0.55, 0.75, 1.3, 1.6) * 0.6 + math.sin(TAU * (t - 1.55) / 0.72) * window(t, 1.5, 1.7, 2.1, 2.35)
              + 1.25 * window(t, 2.95, 3.2, 3.25, 3.6))
        bliss = window(t, 2.15, 2.4, 2.85, 3.05)
        drum = math.sin(TAU * t / 0.15) * window(t, 2.3, 2.42, 2.78, 2.92)
        shake = math.sin(TAU * t / 0.13) * window(t, 3.9, 4.0, 4.25, 4.5)
        pos(p, "body", -2.3 * on - 0.5 * bliss, 0.8 * on - 0.7 * abs(go) * 0.4, -2.0 * go)
        rot(p, "body", 5 * go - 5 * bliss, 5 * go, -13 * on - 5 * bliss + 8 * shake)
        rot(p, "head", -7 * on - 6 * go - 12 * bliss, -11 * on + 7 * go, -11 * on - 12 * bliss - 12 * shake)
        m.lift("foot_left", 17 * max(0.0, drum), 0, 0)
        m.lift("shin_left", -11 * max(0.0, drum), 0, 0)
        sacs(p, lambda u: 0.15 * on + 0.10 * math.sin(TAU * u / 0.5) * window(u, 0.6, 0.8, 2.1, 2.3) + 0.14 * bliss + 0.13 * math.sin(TAU * u / 0.13) * window(u, 3.95, 4.05, 4.3, 4.55), t, 0.04)
        lids(p, min(1.0, 0.45 * on + 0.6 * bliss))
        throat(p, 0.5 * bliss + 0.2 * on)
        return p
    return f


def frog_dig(m):
    """In soft ground: it treads itself in, one hind leg and then the other, wriggling lower with each, rests, finds it is not
    right, does it once more the other way; and then it is down in it to the chin, and lets out everything it had in it."""
    def f(t):
        p = {}
        deep = 0.3 * sst(0.2, 0.6, t) + 0.25 * sst(0.8, 1.2, t) - 0.3 * window(t, 1.7, 1.9, 2.0, 2.3) + 0.45 * sst(2.1, 2.75, t)
        deep *= 1 - sst(4.4, 5.0, t)
        tread = math.sin(TAU * (t - 0.2) / 0.56) * window(t, 0.2, 0.4, 1.25, 1.5) + 1.25 * math.sin(TAU * (t - 1.95) / 0.4) * window(t, 2.0, 2.1, 2.7, 2.95)
        turn = -0.6 * sst(0.3, 1.0, t) + 1.4 * sst(1.7, 2.2, t) - 0.8 * sst(4.3, 4.9, t)
        sigh = window(t, 3.2, 3.6, 3.68, 4.2)
        pos(p, "body", 1.3 * tread, -3.0 * deep + 0.4 * abs(tread) + 0.9 * sigh, 0.7 * deep)
        rot(p, "body", 3 * deep - 5 * sigh, 9 * turn + 5 * tread, 8 * tread)
        rot(p, "head", -9 * deep + 8 * window(t, 1.55, 1.75, 1.85, 2.05) + 5 * bump(4.05, 0.2)(t), -6 * tread + 11 * window(t, 1.5, 1.7, 1.85, 2.1), -6 * tread)
        scl(p, "body", 1 + 0.10 * deep + 0.04 * sigh, 1 - 0.08 * deep + 0.05 * sigh, 1 + 0.04 * deep)
        for s, k in SIDES:
            up = max(0.0, k * tread)
            m.lift("thigh_" + s, -11 * up, 0, -k * 6 * up)
            m.lift("foot_" + s, 21 * up)
        sacs(p, lambda u: 0.16 * deep + 0.36 * window(u, 3.2, 3.6, 3.68, 4.1) - 0.13 * window(u, 3.95, 4.2, 4.3, 4.6), t, 0.08)
        throat(p, 0.8 * sigh)
        lids(p, sst(2.85, 3.15, t) * (1 - sst(4.35, 4.5, t)) + 0.8 * bump(1.35, 0.07)(t))
        return p
    return f


def frog_slide(m):
    """At a wet rim: it puts one hand on the slope and it goes; the other hand after it, and that goes too; the whole front of it
    slides down on its chin with the hind feet still up on the edge. It considers this. Then it walks its hands back up, slips
    once, and gets there."""
    def f(t):
        p = {}
        down = 0.22 * snap(t, 0.55, 0.14, 0.2) + 0.78 * sst(1.15, 1.62, t) - 0.45 * sst(2.75, 3.05, t) + 0.35 * snap(t, 3.12, 0.12, 0.1) - 0.90 * sst(3.45, 4.0, t)
        bang = ring(t, 1.6, 1, 3.2, 5) * (1 - ss(2.2, 2.4, t))
        muse = window(t, 1.85, 2.0, 2.5, 2.75)
        shake = math.sin(TAU * t / 0.14) * window(t, 4.05, 4.15, 4.4, 4.7)
        pos(p, "body", 0.7 * math.sin(TAU * t / 0.5) * window(t, 2.7, 2.8, 3.9, 4.05), -3.0 * down + 0.4 * bang + 0.5 * window(t, 3.8, 3.95, 4.0, 4.3), -3.4 * down)
        rot(p, "body", 19 * down + 2 * bang, 0, 5 * window(t, 0.5, 0.62, 0.8, 1.1) + 7 * shake)
        rot(p, "head", -24 * down + 4 * bang + 8 * window(t, 0.05, 0.3, 0.4, 0.6), 17 * look(t, 1.9, 2.05, 2.3, 2.65), 9 * look(t, 1.95, 2.1, 2.35, 2.65) - 10 * shake)
        for i, (s, k) in enumerate(SIDES[::-1]):
            go = sst(0.5 + 0.6 * i, 0.68 + 0.6 * i, t) * (1 - sst(3.4 + 0.2 * i, 3.75 + 0.2 * i, t))
            step = window(t, 2.72 + 0.18 * i, 2.8 + 0.18 * i, 2.84 + 0.18 * i, 2.94 + 0.18 * i) + window(t, 3.45 + 0.2 * i, 3.54 + 0.2 * i, 3.6 + 0.2 * i, 3.72 + 0.2 * i)
            m.lift("arm_" + s, -34 * go - 20 * step, 0, -k * 17 * go)
            m.lift("hand_" + s, 14 * go + 18 * step)
        for i, (s, _) in enumerate(SIDES):
            pos(p, "eye_" + s, 0, 0.7 * muse - 1.4 * bump(2.12 + 0.2 * i, 0.08)(t), 0)
        throat(p, 0.45 * max(0.0, math.sin(TAU * t / 0.4)) * muse)
        sacs(p, lambda u: 0.32 * ring(u, 1.6, 1, 2.8, 3.8) * (1 - ss(2.4, 2.7, u)) + 0.2 * ring(u, 4.0, 1, 5, 5) * (1 - ss(4.5, 4.7, u)), t)
        lids(p, window(t, 1.5, 1.56, 1.7, 1.85))
        return p
    return f


def frog_call(m):
    """At a wall: one croak; and something in the wall croaks back. It listens, head over; fills up and gives it a bigger one;
    listens; then the biggest it has, up on all fours, and the end of it rocks it back on its seat."""
    def f(t):
        p = {}
        calls = ((0.25, 0.55, 0.7), (1.65, 2.05, 1.0), (3.05, 3.75, 1.5))
        air = lambda u: sum(a * sst(b, b + 0.22, u) * (1 - sst(c, c + 0.2, u)) for b, c, a in calls)
        hear = window(t, 0.85, 1.05, 1.3, 1.5) + window(t, 2.3, 2.5, 2.7, 2.9)
        rock = ring(t, 3.88, 1, 1.7, 3.0) * (1 - ss(4.7, 5.0, t))
        seat = window(t, 3.75, 3.95, 4.2, 4.8)
        a = air(t)
        buzz = math.sin(TAU * t / 0.07) * a * 0.12
        pos(p, "body", 0, 1.7 * a - 0.7 * hear - 1.1 * seat, -1.0 * hear + 0.6 * a + 1.7 * seat)
        rot(p, "body", -8 * a + 5 * hear - 7 * seat - 6 * rock, 0, 0)
        rot(p, "head", -1 * a + 4 * hear + 6 * seat + 4 * rock, 9 * window(t, 0.85, 1.05, 1.3, 1.5) - 10 * window(t, 2.3, 2.5, 2.7, 2.9), 20 * window(t, 0.85, 1.05, 1.3, 1.5) - 22 * window(t, 2.3, 2.5, 2.7, 2.9))
        throat(p, 0.95 * a + buzz)
        sacs(p, lambda u: 0.30 * air(u) + 0.25 * ring(u, 3.9, 1, 2.8, 3.2) * (1 - ss(4.7, 4.95, u)), t, 0.08)
        lids(p, min(1.0, 0.75 * a), 0.8 * hear)
        rot(p, "jaw", 12 * bump(3.86, 0.1)(t))
        return p
    return f


def frog_scratch(m):
    """Idle: up comes a hind foot, the head bent round to it, and it scratches itself behind the eye, stops, and has another go."""
    def f(t):
        p = {}
        on = sst(0.3, 0.8, t) * (1 - sst(2.7, 3.2, t))
        go = math.sin(TAU * t / 0.17) * (window(t, 0.85, 0.95, 1.5, 1.65) + window(t, 2.0, 2.08, 2.5, 2.65))
        pos(p, "body", 1.3 * on, 0.3 * on, 0)
        rot(p, "body", -5 * on, 9 * on, 8 * on + 1.0 * go)
        rot(p, "head", 5 * on, 13 * on, -17 * on - 2.5 * go)
        m.lift("thigh_right", -46 * on + 7 * go, 0, 13 * on)
        m.lift("shin_right", -14 * on + 13 * go)
        m.lift("foot_right", 24 * on - 10 * go)
        pos(p, "eye_right", 0, -1.4 * on, 0)
        sacs(p, lambda u: 0.09 * on + 0.05 * math.sin(TAU * u / 0.17) * on, t, 0.03)
        return p
    return f


def frog_yawn(t):
    """Idle: a yawn that begins behind, lifts its chin, opens all of it, and ends in one eye being swallowed after the other."""
    p = {}
    low = window(t, 0.0, 0.5, 0.6, 1.0)
    y = sst(0.6, 1.3, t) * (1 - sst(1.9, 2.25, t))
    pos(p, "body", 0, -0.7 * low + 1.1 * y, 0.6 * y)
    rot(p, "body", 3 * low - 9 * y, 0, 3 * y)
    rot(p, "head", 5 * low - 13 * y, 0, 6 * y + 5 * bump(2.6, 0.2)(t))
    rot(p, "jaw", 40 * y)
    scl(p, "tongue", 1, 1, 1 + 0.9 * window(t, 1.2, 1.5, 1.7, 1.95))
    rot(p, "tongue", -26 * window(t, 1.2, 1.5, 1.7, 1.95))
    for i, (s, _) in enumerate(SIDES):
        pos(p, "eye_" + s, 0, -1.4 * window(t, 0.8, 1.1, 1.9, 2.1) - 1.5 * bump(2.5 + 0.28 * i, 0.12)(t), 0)
    throat(p, 0.5 * y + 0.5 * bump(2.62, 0.15)(t))
    sacs(p, lambda u: 0.2 * sst(0.4, 1.1, u) * (1 - sst(1.9, 2.4, u)) - 0.07 * bump(2.6, 0.2)(u), t, 0.09)
    return p


def frog_watch(m):
    """Idle: something small goes over it. Only the eyes; then the head, all the way over; a hand comes off the ground, forgotten."""
    def f(t):
        p = {}
        x = -sst(0.3, 0.7, t) + 2 * sst(1.2, 2.4, t) - sst(3.1, 3.6, t)
        up = sst(0.2, 0.6, t) * (1 - sst(3.1, 3.6, t))
        held = sst(1.6, 1.95, t) * (1 - sst(2.8, 3.05, t))
        pos(p, "body", 0.7 * x, 0.6 * up, 0.5 * up)
        rot(p, "body", -6 * up, 6 * x, -3 * x)
        rot(p, "head", -9 * up, 30 * x, 10 * x)
        m.lift("arm_left", -17 * held, 0, -7 * held)
        m.lift("hand_left", 24 * held)
        lids(p, 0.9 * bump(2.6, 0.07)(t) + 0.9 * bump(3.35, 0.08)(t), 0.8 * up)
        throat(p, 0.35 * max(0.0, math.sin(TAU * t / 0.36)) * window(t, 1.3, 1.5, 2.3, 2.5))
        sacs(p, lambda u: 0.08 * up, t)
        return p
    return f


def frog_shove(m):
    """Chest to chest with another: up on its hind legs, arms over the other's shoulders, a heave (0.7 s), another (1.5 s), it
    gives a little, and heaves the third time with all of it (2.4 s), and sinks back blowing. The one that wins."""
    def f(t):
        p = {}
        up = sst(0.1, 0.45, t) * (1 - sst(2.95, 3.35, t))
        heave = sum(a * window(t, b, b + 0.14, b + 0.24, b + 0.5) for b, a in ((0.6, 0.7), (1.4, 0.9), (2.35, 1.5)))
        give = window(t, 1.85, 2.05, 2.15, 2.35)
        sway = math.sin(TAU * t / 0.9) * window(t, 0.5, 0.7, 2.3, 2.6)
        puff = max(0.0, math.sin(TAU * t / 0.42)) * window(t, 3.2, 3.3, 4.0, 4.2)
        pos(p, "body", 1.1 * sway, 3.0 * up + 0.4 * heave - 0.7 * give, 0.2 * up - 2.6 * heave + 1.8 * give)
        rot(p, "body", -30 * up + 8 * heave - 5 * give, 3 * sway, 7 * sway)
        rot(p, "head", 13 * up - 6 * heave, -4 * sway, -9 * sway)
        for s, k in SIDES:
            m.lift("arm_" + s, -42 * up + 13 * heave - 11 * sway * k, 0, -k * 9 * up)
            m.lift("hand_" + s, 30 * up)
        sacs(p, lambda u: 0.2 * up + 0.12 * heave + 0.12 * puff, t)
        throat(p, 0.5 * up + 0.7 * puff)
        lids(p, 0.7 * min(1.0, heave))
        rot(p, "jaw", 7 * give + 9 * puff)
        return p
    return f


def frog_flop(m):
    """The other one: up it goes too, is pushed, holds, pushes back (1.95 s), and at 2.45 s goes right over onto its side and
    its back, white side up, legs in the air; lies there paddling; and rolls itself back onto its feet."""
    def f(t):
        p = {}
        up = sst(0.1, 0.45, t) * (1 - snap(t, 2.45, 0.2, 0.0))
        shoved = sum(a * window(t, b + 0.04, b + 0.18, b + 0.3, b + 0.5) for b, a in ((0.6, 0.7), (1.4, 0.9)))
        push = window(t, 1.85, 2.0, 2.2, 2.4)
        sway = -math.sin(TAU * t / 0.9) * window(t, 0.5, 0.7, 2.2, 2.45)
        over = sst(2.45, 2.85, t) * (1 - sst(3.72, 4.1, t))
        land = ring(t, 2.85, 1, 3.2, 4) * (1 - ss(3.5, 3.7, t))
        kick = window(t, 2.95, 3.05, 3.5, 3.7)
        done = ring(t, 4.08, 1, 3.4, 5) * (1 - ss(4.5, 4.75, t))
        pos(p, "body", 1.1 * sway, 3.0 * up + 0.4 * push + 0.5 * done, 0.2 * up + 2.2 * shoved - 2.0 * push)
        rot(p, "body", -30 * up - 7 * shoved + 6 * push + 3 * done, 3 * sway, 7 * sway)
        rot(p, "root", 0, 14 * over, 158 * over + 7 * land)
        pos(p, "root", 0, 11.5 * over + 3.0 * arc(t, 2.45, 2.8) + 3.0 * arc(t, 3.74, 4.08), 0)
        rot(p, "head", 13 * up + 9 * shoved - 10 * over + 6 * land, -4 * sway, -9 * sway + 10 * math.sin(TAU * t / 0.5) * kick)
        for i, (s, k) in enumerate(SIDES):
            w = math.sin(TAU * t / 0.34 + i * math.pi)
            m.lift("arm_" + s, -42 * up + 11 * push + (26 * w - 12) * kick, 0, -k * (9 * up + 16 * over))
            m.lift("hand_" + s, 30 * up + 14 * w * kick)
            m.lift("thigh_" + s, 24 * over - 22 * w * kick, 0, 0)
            m.lift("shin_" + s, 16 * over + 18 * w * kick, 0, 0)
        sacs(p, lambda u: 0.2 * up - 0.2 * over + 0.2 * ring(u, 4.05, 1, 3, 4) * (1 - ss(4.5, 4.75, u)), t)
        throat(p, 0.5 * up + 0.35 * over + 0.3 * land)
        lids(p, 0.8 * window(t, 2.6, 2.75, 2.95, 3.1), 0.7 * kick)
        rot(p, "jaw", 15 * window(t, 2.45, 2.6, 2.8, 3.1))
        return p
    return f


def frog_row(k):
    """Side by side with another (k 1: it is on this one's left; the other plays the same with -1): it leans over until they touch,
    settles, its eyes go; its throat goes, and the other's answers a half beat after; it slips, and starts, and leans again."""
    def f(t):
        p = {}
        on = sst(0.2, 0.9, t) * (1 - sst(5.2, 5.8, t))
        slip = window(t, 3.0 + 0.5 * (k < 0), 3.5 + 0.5 * (k < 0), 3.55 + 0.5 * (k < 0), 3.75 + 0.5 * (k < 0))
        start = ring(t, 3.65 + 0.5 * (k < 0), 1, 3, 4) * (1 - ss(4.6, 4.9, t))
        beat = max(0.0, math.sin(TAU * (t - (0.3 if k < 0 else 0.0)) / 1.2)) ** 2 * window(t, 1.0, 1.4, 4.8, 5.2)
        pos(p, "body", k * (1.8 * on + 0.8 * slip), -1.1 * on - 0.8 * slip + 0.5 * beat + 0.6 * start, 0)
        rot(p, "body", -3 * beat, -k * 4 * on, k * (9 * on + 6 * slip) - 2 * k * start)
        rot(p, "head", 5 * on + 9 * slip - 5 * start - 4 * beat, 0, k * (9 * on + 9 * slip - 5 * start))
        throat(p, 0.9 * beat)
        sacs(p, lambda u: 0.18 * max(0.0, math.sin(TAU * (u - (0.3 if k < 0 else 0.0)) / 1.2)) ** 2 * window(u, 1.0, 1.4, 4.8, 5.2) + 0.12 * start, t, 0.08)
        lids(p, min(1.0, 0.95 * sst(1.6, 2.4, t)) * (1 - window(t, 3.6 + 0.5 * (k < 0), 3.66 + 0.5 * (k < 0), 4.1, 4.6)) * (1 - sst(5.1, 5.3, t)))
        return p
    return f


def tear_frog():
    m = Limbs("tear_frog", "idle", legs=FROG_LEGS)
    write("tear_frog", {
        "miss_lick": m.once(5.3, frog_miss(m)), "brink_peek": m.once(4.7, frog_brink(m)), "flank_rub": m.once(4.7, frog_rub(m)),
        "moss_dig": m.once(5.2, frog_dig(m)), "rim_slide": m.once(4.8, frog_slide(m)), "wall_croak": m.once(5.1, frog_call(m)),
        "idle_scratch": m.once(3.4, frog_scratch(m)), "idle_yawn": m.once(3.2, frog_yawn), "idle_watch": m.once(3.8, frog_watch(m)),
        "wrestle_shove": m.once(4.4, frog_shove(m)), "wrestle_flop": m.once(4.9, frog_flop(m)),
        "row_left": m.once(6.0, frog_row(1)), "row_right": m.once(6.0, frog_row(-1)),
    })


# ================================================================ the Tear Cube

def cube_spill(t):
    """At a lip: it oozes over it: the skin leans out, runs down over the edge, the core rolls to the front of it to see, all of
    it hangs there; too far; a start; and it hauls itself up and back in, lands behind itself, and quivers."""
    p = {}
    out = sst(0.2, 1.5, t) * (1 - snap(t, 2.75, 0.26, 0.0))
    more = window(t, 1.9, 2.3, 2.5, 2.7)
    back = window(t, 2.8, 3.0, 3.1, 3.35)
    wob = ring(t, 3.15, 1, 3.2, 3.4) * (1 - ss(4.3, 4.6, t))
    sag = math.sin(TAU * t / 0.8) * window(t, 1.3, 1.6, 2.4, 2.6)
    body(p, -0.20 * out - 0.05 * sag + 0.36 * back - 0.24 * wob, 0.5 * wob, 0.4 * sag, -1.9 * out - 0.8 * more + 1.5 * back)
    rot(p, "shell", 17 * out + 8 * more - 14 * back + 5 * wob, 0, 2.5 * sag)
    pos(p, "shell", 0, -0.9 * out - 0.7 * more, -2.3 * out - 1.1 * more + 1.2 * back)
    pos(p, "core", 0, -0.7 * out, -0.9 * out)
    scl(p, "core", *[1 + 0.25 * more + 0.2 * back] * 3)
    for d, late in (("drip_1", 0.0), ("drip_2", 0.25), ("drip_3", 0.45)):
        v = sst(0.7 + late, 1.9 + late, t) * (1 - snap(t, 2.75, 0.16, 0.0))
        scl(p, d, 1 + 0.3 * v, 1 + 2.4 * v, 1 + 0.3 * v)
    spread(p, 0.5 * more + 0.5 * wob, -0.4 * out)
    return p


def cube_squash(t):
    """Against a wall: it leans on it, flattens itself up against it, higher and thinner, till it is a pane with a core in it; stays
    stuck; one corner peels, the rest comes away with a pop, and it wobbles back to being a cube."""
    p = {}
    on = sst(0.15, 0.55, t)
    flat = sst(0.5, 1.6, t) + 0.12 * math.sin(TAU * t / 0.9) * window(t, 1.5, 1.7, 2.3, 2.5)
    off = sst(2.45, 2.8, t) * 0.35 + snap(t, 2.82, 0.12, 0.0) * 0.65
    a, f = on * (1 - off), flat * (1 - off)
    wob = ring(t, 2.92, 1, 3.4, 3.2) * (1 - ss(4.1, 4.4, t))
    peel = window(t, 2.4, 2.7, 2.8, 2.9)
    scl(p, "shell", 1 + 0.17 * f - 0.12 * wob, 1 + 0.36 * f + 0.20 * wob, 1 - 0.44 * f - 0.14 * wob)
    rot(p, "shell", 3 * a * (1 - f) - 5 * wob, 9 * peel, 6 * peel)
    pos(p, "shell", 0, 0, -1.6 * a - 0.7 * f)
    pos(p, "inner", 0.6 * math.sin(TAU * t / 0.9) * f, 1.3 * f + 0.9 * wob, -1.7 * a - 0.5 * f + 1.2 * wob)
    scl(p, "inner", 1 + 0.06 * f, 1 + 0.10 * f, 1 - 0.38 * f)
    scl(p, "core", *[1 + 0.2 * window(t, 2.8, 2.9, 3.0, 3.3)] * 3)
    drips(p, 1 + 0.3 * f, 1 + 0.9 * wob - 0.4 * f)
    spread(p, 0.7 * wob, 0.5 * f)
    return p


def cube_split(t):
    """It pulls itself in two: longer and longer from side to side, the core on one end and the motes on the other, a waist in
    the middle; nearly; it slaps together again. Once more, further, trembling: no; and it sits there rocking."""
    p = {}
    a = sst(0.2, 0.9, t) * (1 - snap(t, 1.05, 0.11, 0.0))
    b = sst(1.75, 2.75, t) * (1 - snap(t, 3.1, 0.1, 0.0))
    s = 0.7 * a + 1.1 * b
    trem = math.sin(TAU * t / 0.08) * window(t, 2.6, 2.8, 3.05, 3.12)
    w1 = ring(t, 1.13, 1, 3.6, 4.4) * (1 - ss(1.6, 1.75, t))
    w2 = ring(t, 3.18, 1, 3.0, 2.6) * (1 - ss(4.5, 4.8, t))
    wob = 0.8 * w1 + 1.2 * w2
    scl(p, "shell", 1 + 0.52 * s - 0.22 * wob + 0.02 * trem, 1 - 0.24 * s + 0.2 * wob, 1 - 0.20 * s + 0.06 * wob)
    rot(p, "shell", 0, 0, 5 * w2 + 1.5 * trem)
    pos(p, "inner", 0, -0.7 * s + 0.7 * wob, 0)
    pos(p, "core", 2.9 * s - 1.0 * wob, 0.2 * trem, 0)
    for n, late in (("mote_1", 0.0), ("mote_2", 0.1), ("mote_3", 0.2)):
        v = 0.7 * sst(0.3 + late, 0.95 + late, t) * (1 - snap(t, 1.05, 0.1, 0.0)) + 1.1 * sst(1.85 + late, 2.75, t) * (1 - snap(t, 3.1, 0.1, 0.0))
        pos(p, n, -2.6 * v, 0.3 * trem, 0)
    lean(p, 0, 7 * w2)
    drips(p, 1 + 0.4 * s, 1 - 0.3 * s + 0.8 * abs(wob))
    return p


def cube_edge(t):
    """It gets up on one edge and stands there: too far, back, there it is, very still, the core out over the other side for a
    weight; then it is lost, goes the wrong way, and comes down flat on its side of the world."""
    p = {}
    low = window(t, 0.0, 0.25, 0.3, 0.5)
    up = sst(0.3, 0.75, t) * (1 - snap(t, 3.05, 0.17, 0.0))
    sway = 11 * math.sin(TAU * (t - 0.7) / 0.85) * math.exp(-0.9 * max(0, t - 0.7)) * ss(0.7, 0.9, t) + 9 * sst(2.65, 3.05, t)
    hit = window(t, 3.18, 3.24, 3.3, 3.5)
    wob = ring(t, 3.35, 1, 3.4, 3.6) * (1 - ss(4.2, 4.5, t))
    ang = (38 + sway) * up
    lean(p, 0, ang)
    body(p, -0.26 * low + 0.07 * up - 0.36 * hit + 0.18 * wob, -0.9 * hit + 0.5 * wob, 0)
    pos(p, "core", (-2.0 + 0.05 * sway) * up, 1.0 * up, 0)
    rot(p, "shell", 0, 0, -0.10 * sway * up)
    spread(p, 0.35 * up + 0.8 * hit, 0.5 * up)
    drips(p, 1, 1 + 1.4 * up)
    return p


def cube_juggle(t):
    """The core goes up inside it like something thrown, against the skin, which gives; comes down, is caught, goes up again higher,
    out at the top so that the skin stands up over it like a finger; and the third time it is let drop, and lies at the bottom."""
    p = {}
    ups = ((0.35, 0.95, 0.7), (1.05, 1.8, 1.0), (1.95, 2.95, 1.45))
    h = sum(a * arc(t, b, c) for b, c, a in ups)
    dip = sum(window(t, b - 0.24, b - 0.04, b, b + 0.12) for b, c, a in ups)
    thud = window(t, 2.93, 2.99, 3.08, 3.35)
    wob = ring(t, 3.02, 1, 3.2, 3.6) * (1 - ss(3.9, 4.15, t))
    roll = math.sin(TAU * (t - 3.0) / 0.9) * math.exp(-1.2 * max(0.0, t - 3.0)) * ss(3.0, 3.2, t) * (1 - ss(4.0, 4.4, t))
    top = max(0.0, h - 0.65)
    body(p, -0.24 * dip + 0.10 * h + 0.42 * top - 0.34 * thud + 0.16 * wob, 0)
    pos(p, "core", 1.9 * roll, 3.1 * h - 1.0 * dip - 1.8 * window(t, 2.9, 3.0, 3.7, 4.2), 0)
    rot(p, "core", 0, 0, -80 * roll)
    scl(p, "core", 1 - 0.12 * h, 1 + 0.2 * h - 0.2 * thud, 1 - 0.12 * h)
    lean(p, 0, 4 * roll)
    spread(p, 0.5 * dip + 0.7 * thud, 0.9 * h)
    drips(p, 1 + 0.5 * thud, 1 + 0.8 * h)
    return p


def cube_sip(t):
    """At a pool's rim it lets one corner of itself in: down, and out at once, colder than it thought; again, longer; the taste of
    it goes up through it, the core and the motes swelling as it passes; it shivers all over."""
    p = {}
    dip = sst(0.2, 0.55, t) * (1 - snap(t, 0.68, 0.12, 0.0)) + 1.15 * sst(1.35, 1.75, t) * (1 - sst(2.45, 2.75, t))
    jump = window(t, 0.68, 0.8, 0.88, 1.1)
    up = lambda u, late: bump(2.15 + late, 0.2)(u) + 0.8 * bump(2.65 + late, 0.2)(u)
    shiver = math.sin(TAU * t / 0.09) * window(t, 3.05, 3.12, 3.45, 3.7)
    body(p, -0.10 * dip + 0.28 * jump + 0.16 * up(t, 0.1) + 0.03 * shiver, 0.5 * jump, 0.3 * shiver, -0.9 * dip + 1.0 * jump)
    lean(p, 17 * dip - 9 * jump, 9 * dip + 3 * shiver)
    scl(p, "drip_1", 1 + 0.5 * dip, 1 + 2.0 * dip, 1 + 0.5 * dip)
    scl(p, "core", *[1 + 0.32 * up(t, 0.08)] * 3)
    pos(p, "core", 0, 0.9 * up(t, 0.12), 0)
    spread(p, 1.0 * up(t, 0.25) + 0.3 * shiver, 0.4 * up(t, 0.25))
    return p


def cube_sniff(t):
    """Idle: a corner of it goes out this way, long and thin, and feels; is drawn in; and one the other way."""
    p = {}
    for at, k in ((0.3, 1), (2.1, -1)):
        o = sst(at, at + 0.55, t) * (1 - snap(t, at + 1.15, 0.2, 0.0))
        nod = math.sin(TAU * (t - at) / 0.3) * window(t, at + 0.5, at + 0.6, at + 1.0, at + 1.15)
        lean(p, 9 * o + 3 * nod, k * 12 * o)
        rot(p, "shell", 0, k * -13 * o, 0)
        scl(p, "shell", 1 + 0.16 * o, 1 - 0.09 * o + 0.03 * nod, 1 + 0.05 * o)
        pos(p, "core", k * 1.5 * o, 0.2 * o, -1.4 * o)
        w = ring(t, at + 1.33, 1, 3.8, 6) * (1 - ss(at + 1.65, at + 1.78, t))
        scl(p, "shell", 1 - 0.09 * w, 1 + 0.12 * w, 1 - 0.09 * w)
    return p


def cube_burp(t):
    """Idle: something in it wants up. It swells at the bottom, the bulge climbs, slowly, stops, and is out at the top with a jolt."""
    p = {}
    low = window(t, 0.3, 0.8, 1.0, 1.4)
    high = window(t, 1.1, 1.6, 1.95, 2.02)
    out = window(t, 1.98, 2.05, 2.1, 2.25)
    w = ring(t, 2.12, 1, 3.4, 3.8) * (1 - ss(2.9, 3.15, t))
    scl(p, "shell", 1 + 0.15 * low - 0.06 * high - 0.1 * w, 1 - 0.13 * low + 0.17 * high - 0.2 * out + 0.17 * w, 1 + 0.15 * low - 0.06 * high - 0.1 * w)
    pos(p, "inner", 0, -0.7 * low + 0.9 * high - 1.0 * out + 0.6 * w, 0)
    scl(p, "core", 1 + 0.2 * high, 1 - 0.12 * low + 0.1 * out, 1 + 0.2 * high)
    spread(p, 0.7 * low + 0.7 * out, -0.7 * low + 1.7 * high)
    rot(p, "shell", 0, 0, 3 * math.sin(TAU * t / 0.5) * window(t, 1.5, 1.6, 1.9, 2.0))
    return p


def cube_drip(t):
    """Idle: a drip gets away from it: it leans to follow it down, too far, catches itself, and pulls the others up short."""
    p = {}
    o = sst(0.3, 1.2, t) * (1 - snap(t, 1.75, 0.18, 0.0))
    w = ring(t, 1.9, 1, 3.0, 4.0) * (1 - ss(2.7, 2.95, t))
    lean(p, 0, 15 * o - 5 * w)
    body(p, -0.10 * o + 0.14 * w, 0.4 * w, 1.6 * o)
    scl(p, "drip_2", 1 + 0.2 * o, 1 + 2.6 * window(t, 0.2, 1.2, 1.3, 1.38), 1 + 0.2 * o)
    for d in ("drip_1", "drip_3"):
        scl(p, d, 1, 1 - 0.6 * window(t, 1.75, 1.9, 2.3, 2.7), 1)
    pos(p, "core", 1.2 * o, -0.8 * o, 0)
    return p


def cube_press(t):
    """Two of them side to side, each on the other's front: it leans in and spreads against the other's face (0.3 to 1.6 s), the
    core close up; both are stuck; they pull (1.7 s), longer, longer; and come apart at 2.5 s, each sat back by it."""
    p = {}
    lean_ = sst(0.2, 0.7, t) * (1 - sst(1.6, 2.0, t))
    pull = sst(1.65, 2.45, t) * (1 - snap(t, 2.5, 0.09, 0.0))
    back = snap(t, 2.5, 0.12, 0.0) * (1 - sst(2.85, 3.2, t))
    w = ring(t, 2.6, 1, 3.2, 3.2) * (1 - ss(3.6, 3.9, t))
    nuz = math.sin(TAU * t / 0.55) * window(t, 0.7, 0.85, 1.4, 1.6)
    trem = math.sin(TAU * t / 0.08) * window(t, 2.2, 2.35, 2.48, 2.5)
    lean(p, 10 * lean_ - 11 * pull - 12 * back + 5 * w, 4 * nuz)
    scl(p, "shell", 1 + 0.12 * lean_ - 0.11 * pull - 0.10 * w, 1 + 0.03 * lean_ - 0.13 * pull + 0.16 * w, 1 - 0.16 * lean_ + 0.40 * pull - 0.08 * w + 0.02 * trem)
    pos(p, "shell", 0, 0, -1.0 * lean_ - 1.3 * pull)
    pos(p, "core", 1.0 * nuz, 0.5 * lean_, -2.1 * lean_ - 1.5 * pull + 1.5 * back)
    scl(p, "core", *[1 + 0.2 * lean_] * 3)
    spread(p, 0.8 * back, 0.3 * lean_)
    drips(p, 1, 1 + 0.9 * abs(w))
    return p


def tear_cube():
    m = Moments("tear_cube", "idle")
    write("tear_cube", {n: m.once(length, fn, fps=40, ease=0.08) for n, length, fn in (
        ("lip_spill", 4.7, cube_spill), ("wall_squash", 4.5, cube_squash), ("apart_stretch", 4.9, cube_split), ("edge_balance", 4.6, cube_edge),
        ("core_play", 4.5, cube_juggle), ("rim_taste", 3.9, cube_sip), ("idle_sniff", 3.9, cube_sniff), ("idle_gulp", 3.2, cube_burp),
        ("idle_drip", 3.1, cube_drip), ("press_play", 4.0, cube_press))})


# ================================================================ the fish of the water and of the sky
def wag(t, period, a, b, c, d):
    """A swing that comes up between a and b and is gone by d."""
    return math.sin(TAU * (t - a) / period) * window(t, a, b, c, d)


# ---------------------------------------------------------------- the Tideray
def ride_scrape(t):
    """Over the top of a stone, belly to it: the rim takes hold all round, it shuffles itself over it, forward and back, tail
    going; lifts; is not done; once more with a twist in it; and slides off with its rim ringing."""
    p = {}
    on = sst(0.2, 0.7, t) * (1 - 0.7 * window(t, 2.05, 2.25, 2.35, 2.6)) * (1 - sst(4.0, 4.5, t))
    go = lambda u: wag(u, 0.62, 0.7, 0.85, 1.9, 2.1) + 1.2 * wag(u, 0.8, 2.6, 2.75, 3.7, 4.0)
    out = ring(t, 4.2, 1, 2.2, 4) * (1 - ss(4.75, 4.9, t))
    rot(p, "body", 7 * go(t) - 6 * out, 9 * go(t - 0.1) * ss(2.5, 2.8, t), 9 * go(t - 0.15))
    pos(p, "body", 0.8 * go(t - 0.1), -3.0 * on, -2.6 * go(t))
    fish.disc(p, lambda u: sst(0.25, 0.7, u) * (1 - 0.8 * window(u, 2.05, 2.25, 2.35, 2.6)) * (1 - sst(3.95, 4.3, u)), t, -34, 0.04)
    fish.disc(p, go, t, 20, 0.09)
    fish.disc(p, lambda u: ring(u, 4.2, 1, 2.2, 4) * (1 - ss(4.75, 4.9, u)), t, 32, 0.04)
    fish.ray_eyes(p, 0.6 * on, 12 * go(t), 0.8 * window(t, 2.9, 3.1, 3.5, 3.7))
    fish.shovels(p, 20 * on, 8 * on, 14 * go(t))
    chain(p, fish.RAY_TAIL, lambda u: go(u - 0.1), t, y=17, lag=0.08)
    chain(p, fish.RAY_TAIL, lambda u: window(u, 0.3, 0.7, 3.9, 4.4), t, x=-9)
    return p


def ride_loop(t):
    """Nose up, up, over on its back and down the other side: a whole loop, its rim laid back at the top and opened at the bottom."""
    p = {}
    dip = window(t, 0.0, 0.3, 0.36, 0.7)
    u = sst(0.35, 2.05, t)
    top = bump(1.2, 0.35)(t)
    out = ring(t, 2.0, 1, 1.5, 2.8) * (1 - ss(2.7, 2.95, t))
    rot(p, "body", 15 * dip - 360 * u - 10 * out, 0, 6 * top)
    pos(p, "body", 0, 11 * bump(1.2, 0.4)(t) - 2 * dip, 5 * bump(0.85, 0.3)(t) - 5 * bump(1.6, 0.3)(t))
    fish.disc(p, lambda q: window(q, 0.05, 0.3, 0.36, 0.55), t, 30, 0.03)
    fish.disc(p, lambda q: window(q, 0.4, 0.7, 0.85, 1.05), t, -34, 0.05)
    fish.disc(p, lambda q: window(q, 1.0, 1.2, 1.4, 1.7), t, 30, 0.05)
    fish.disc(p, lambda q: ring(q, 1.95, 1, 1.7, 2.8) * (1 - ss(2.6, 2.9, q)), t, 32, 0.05)
    fish.shovels(p, -10 * top, 14 * top)
    chain(p, fish.RAY_TAIL, lambda q: window(q, 0.5, 0.9, 1.7, 2.1), t, x=17, lag=0.09)
    chain(p, fish.RAY_TAIL, lambda q: ring(q, 2.05, 1, 1.7, 2.8) * (1 - ss(2.6, 2.85, q)), t, x=-16, lag=0.07)
    return p


def ride_sift(t):
    """Low over the bottom: three quick beats of its rim to blow the dirt off, back, and a look: nothing. A little to the side; four
    harder ones; head down into it, shovels going; something; it comes up and turns that over in its mouth, and spits."""
    p = {}
    low = sst(0.1, 0.5, t) * (1 - sst(4.4, 4.9, t))
    b = lambda u: wag(u, 0.26, 0.5, 0.58, 1.15, 1.35) + 1.35 * wag(u, 0.25, 2.2, 2.3, 3.0, 3.2)
    look1, dig = window(t, 1.4, 1.65, 1.85, 2.15), window(t, 3.1, 3.4, 3.75, 4.0)
    spit = window(t, 4.38, 4.45, 4.5, 4.7)
    chew = wag(t, 0.2, 3.95, 4.02, 4.25, 4.4)
    side = sst(1.95, 2.25, t) * (1 - sst(4.3, 4.85, t))
    rot(p, "body", 5 * low + 17 * look1 + 25 * dig - 15 * spit - 6 * window(t, 3.95, 4.05, 4.3, 4.4), -13 * side, 6 * look(t, 1.35, 1.5, 1.8, 2.1))
    pos(p, "body", 2 * side, -1.5 * low + 0.7 * b(t) - 1.2 * dig, 1.0 * look1 + 1.3 * spit)
    fish.disc(p, b, t, 38, 0.02)
    fish.disc(p, lambda u: low, t, -9)
    fish.shovels(p, 26 * look1 + 36 * dig + 9 * chew, 16 * look1, 26 * wag(t, 0.22, 3.3, 3.4, 3.7, 3.85))
    fish.ray_eyes(p, 0.8 * (look1 + dig), 24 * look(t, 1.4, 1.55, 1.8, 2.05), 0.7 * spit)
    chain(p, fish.RAY_TAIL, lambda u: window(u, 0.3, 0.8, 4.2, 4.7), t, x=-12)
    chain(p, fish.RAY_TAIL, lambda u: wag(u, 0.8, 1.4, 1.6, 4.2, 4.6), t, y=9, lag=0.1)
    return p


def ride_doze(t):
    """Asleep on the current: the rim goes slack, one side sinks, it rolls over little by little till it hangs belly up with its
    tail anyhow. It wakes; all of it starts at once; and it whips itself round, right way up, and settles its rim."""
    p = {}
    slack = sst(0.1, 1.0, t) * (1 - snap(t, 4.35, 0.1, 0.0))
    over = 0.16 * sst(0.4, 1.4, t) + 0.84 * sst(1.7, 3.6, t)
    back = snap(t, 4.4, 0.3, 0.0)
    out = ring(t, 4.68, 1, 2.1, 3.2) * (1 - ss(5.3, 5.55, t))
    start = window(t, 4.3, 4.37, 4.45, 4.7)
    rot(p, "body", 6 * slack - 9 * start, 7 * over * (1 - back), 172 * over * (1 - back) + 10 * out)
    pos(p, "body", 0, -3 * over * (1 - back) + 2 * start + 0.8 * math.sin(TAU * t / 2.2) * slack, 0)
    fish.disc(p, lambda u: sst(0.1, 1.0, u) * (1 - snap(u, 4.33, 0.1, 0.0)), t, -25, 0.05)
    fish.disc(p, lambda u: math.sin(TAU * u / 1.7) * window(u, 0.5, 1.0, 3.9, 4.2), t, 9, 0.18)
    fish.disc(p, lambda u: snap(u, 4.36, 0.08, 0.3) * (1 - sst(4.7, 5.2, u)), t, 40, 0.02)
    fish.ray_eyes(p, 1.0 * start, 0, sst(0.6, 1.2, t) * (1 - snap(t, 4.28, 0.06, 0.0)))
    chain(p, fish.RAY_TAIL, lambda u: sst(0.4, 1.6, u) * (1 - snap(u, 4.36, 0.12, 0.0)), t, x=15, y=9, lag=0.06)
    chain(p, fish.RAY_TAIL, lambda u: ring(u, 4.5, 1, 2.2, 3) * (1 - ss(5.1, 5.4, u)), t, y=24, lag=0.05)
    return p


def ride_tail(t):
    """Something blue is behind it. It turns to see: it has moved. It goes round after it, faster, once, twice; stops dead, and
    the paddle comes round and slaps it on the rim."""
    p = {}
    peek = window(t, 0.1, 0.4, 0.6, 0.85) - window(t, 0.75, 1.0, 1.1, 1.3)
    u = sst(1.2, 3.1, t)
    fast = window(t, 1.3, 1.7, 2.7, 3.05)
    slap = bump(3.3, 0.09)(t)
    out = ring(t, 3.3, 1, 2.6, 4) * (1 - ss(3.8, 4.0, t))
    rot(p, "body", -5 * fast, 24 * peek + 720 * u, 26 * fast + 9 * out)
    pos(p, "body", 0.6 * out, 1.6 * fast, 0)
    fish.disc(p, lambda q: window(q, 1.3, 1.7, 2.7, 3.05), t, 30, 0.05, "r")
    fish.disc(p, lambda q: window(q, 1.3, 1.7, 2.7, 3.05), t, -20, 0.05, "l")
    fish.disc(p, lambda q: ring(q, 3.3, 1, 2.8, 4) * (1 - ss(3.75, 3.95, q)), t, 30, 0.03)
    fish.ray_eyes(p, 0.8 * abs(peek) + 0.6 * fast, 34 * peek + 26 * fast, 0.9 * slap)
    fish.shovels(p, 0, 12 * fast)
    chain(p, fish.RAY_TAIL, lambda q: window(q, 0.15, 0.4, 0.6, 0.85) - window(q, 0.8, 1.0, 1.1, 1.3), t, y=-20, lag=0.07)
    chain(p, fish.RAY_TAIL, lambda q: window(q, 1.3, 1.7, 2.8, 3.1) - 1.4 * bump(3.3, 0.12)(q), t, y=26, lag=0.05)
    return p


def ride_ruffle(t):
    """Idle: a ripple starts at its nose on one side, goes all the way round behind and comes up the other; its tail lifts to let it by."""
    p = {}
    fish.disc(p, lambda u: bump(0.9, 0.22)(u) + 0.5 * bump(2.5, 0.2)(u), t, 42, 0.16, "l")
    for i in range(5):
        v = bump(0.9 + 0.16 * (9 - i), 0.22)(t)
        rot(p, f"disc_r{i + 1}", 0, 0, 19 * v)
        rot(p, f"edge_r{i + 1}", 0, 0, 42 * v)
    mid = bump(1.65, 0.3)(t)
    rot(p, "body", -4 * mid, 0, 9 * (bump(0.95, 0.35)(t) - bump(2.1, 0.35)(t)))
    chain(p, fish.RAY_TAIL, lambda u: bump(1.65, 0.24)(u), t, x=-15, lag=0.08)
    fish.ray_eyes(p, 0.4 * mid, 20 * (bump(0.9, 0.3)(t) - bump(2.2, 0.3)(t)))
    return p


def ride_flick(t):
    """Idle: an itch at the root of its tail: the tail goes over to one side, flicks, flicks; the shovels rub together."""
    p = {}
    over = window(t, 0.2, 0.6, 1.5, 1.9)
    f = bump(0.8, 0.09)(t) + bump(1.15, 0.09)(t)
    rot(p, "body", 0, -9 * over, -8 * over)
    chain(p, fish.RAY_TAIL, lambda u: window(u, 0.2, 0.6, 1.5, 1.9), t, y=16)
    chain(p, fish.RAY_TAIL, lambda u: bump(0.8, 0.08)(u) + bump(1.15, 0.08)(u), t, y=-24, lag=0.05)
    fish.disc(p, lambda u: window(u, 0.3, 0.6, 1.4, 1.8), t, 20, 0.06, "l")
    fish.shovels(p, 8 * wag(t, 0.24, 1.7, 1.85, 2.5, 2.7), -11 * window(t, 1.6, 1.8, 2.5, 2.8), 16 * wag(t, 0.24, 1.7, 1.85, 2.5, 2.7))
    fish.ray_eyes(p, 0.3 * over, -20 * over, bump(1.7, 0.09)(t))
    pos(p, "body", 0, 0.5 * f, 0)
    return p


def ride_lead(t):
    """The one in front: it looks round at the other under its own rim, and flirts its tail right before its nose."""
    p = {}
    look_ = window(t, 0.1, 0.5, 1.2, 1.6)
    rot(p, "body", -4 * look_, -19 * look_, -27 * look_ + 12 * wag(t, 0.9, 1.6, 1.8, 2.6, 2.9))
    pos(p, "body", 0, 1.2 * look_, 0)
    fish.disc(p, lambda u: window(u, 0.1, 0.5, 1.2, 1.6), t, 32, 0.06, "l")
    fish.disc(p, lambda u: wag(u, 0.55, 0.3, 0.6, 2.6, 2.9), t, 22, 0.08)
    fish.ray_eyes(p, 0.8 * look_, 30 * look_)
    chain(p, fish.RAY_TAIL, lambda u: wag(u, 0.36, 0.5, 0.7, 2.5, 2.8), t, y=21, x=0, lag=0.06)
    return p


def ride_nip(t):
    """The one behind: its nose goes from side to side after the paddle; a snap of its whole front at it, short; another, and its
    rim claps shut on nothing."""
    p = {}
    after = wag(t, 0.72, 0.2, 0.5, 2.4, 2.8)
    a, b = window(t, 0.85, 1.0, 1.05, 1.35), window(t, 1.95, 2.1, 2.16, 2.5)
    j = a + 1.3 * b
    rot(p, "body", -11 * window(t, 0.6, 0.8, 0.85, 1.0) - 11 * window(t, 1.7, 1.9, 1.95, 2.1) + 15 * j, 15 * after, 12 * after)
    pos(p, "body", 0, 0.8 * j, -3.4 * j)
    fish.disc(p, lambda u: window(u, 0.85, 1.0, 1.05, 1.35) + 1.3 * window(u, 1.95, 2.1, 2.16, 2.5), t, -36, 0.03)
    fish.disc(p, lambda u: window(u, 0.55, 0.8, 0.86, 0.98) + window(u, 1.65, 1.9, 1.96, 2.08), t, 28, 0.03)
    fish.shovels(p, 0, -18 * j + 14 * window(t, 0.6, 0.8, 0.9, 1.0) + 14 * window(t, 1.7, 1.9, 2.0, 2.1))
    fish.ray_eyes(p, 0.7 * window(t, 0.2, 0.5, 2.3, 2.7), -20 * after)
    chain(p, fish.RAY_TAIL, lambda u: wag(u, 0.36, 0.3, 0.5, 2.4, 2.8), t, y=12, lag=0.06)
    return p


def fishes(model, idle, *rows, fps=36):
    def make():
        m = Moments(model, idle)
        write(model, {n: unwind(m.once(length, fn, fps=fps, ease=0.1)) for n, length, fn in rows})
    return make


# ---------------------------------------------------------------- the Bellfish
def bell_bubble(t):
    """It lets go a bubble (0.5 s) and goes up after it: eyes on it, nose under it; it slips off; round; and is butted, and is gone with
    a pop (2.6 s): the fish is a hand's breadth further back at once, blinking."""
    p = {}
    puff = window(t, 0.2, 0.42, 0.5, 0.65)
    up = sst(0.6, 1.1, t) * (1 - snap(t, 2.62, 0.12, 0.0))
    x = look(t, 0.9, 1.25, 1.75, 2.4) * up
    butt = window(t, 2.3, 2.5, 2.58, 2.66)
    back = snap(t, 2.62, 0.12, 0.2) * (1 - sst(3.1, 3.6, t))
    out = ring(t, 2.66, 1, 4, 5) * (1 - ss(3.3, 3.5, t))
    rot(p, "body", 11 * puff - 34 * up - 9 * butt + 8 * back, 20 * x, -12 * x + 7 * out)
    pos(p, "body", 0, 2.5 * up, 1.2 * puff - 1.5 * up - 2.0 * butt + 4.4 * back)
    fish.brow(p, 0.05 * puff + 0.04 * out, 0.12 * puff - 0.09 * butt + 0.05 * out, 0.05 * back)
    fish.bell_eyes(p, 0.16 * up + 0.28 * back, window(t, 2.6, 2.63, 2.68, 2.78) + bump(2.98, 0.06)(t) + bump(3.2, 0.06)(t))
    scl(p, "mouth", 1 + 0.4 * puff - 0.2 * up, 1 + 0.9 * puff - 0.2 * up, 1 + 0.4 * puff)
    fish.bell_fins(p, 24 * back + 16 * wag(t, 0.26, 0.7, 0.9, 2.3, 2.5), 24 * back)
    fish.scull(p, lambda u: wag(u, 0.4, 0.6, 0.8, 2.3, 2.5), t, y=26)
    fish.scull(p, lambda u: ring(u, 2.65, 1, 2.6, 4) * (1 - ss(3.2, 3.5, u)), t, x=20)
    return p


def bell_scour(t):
    """Along a rock on its right: it lays its brow to it and pushes itself past, turns its cheek, wriggles, eyes shut with it;
    drops back, and has the brow again."""
    p = {}
    on = sst(0.15, 0.55, t) * (1 - sst(3.3, 3.75, t))
    push = 0.9 * bump(0.9, 0.28)(t) - 0.6 * bump(1.75, 0.25)(t) + 1.1 * bump(2.75, 0.32)(t)
    w = wag(t, 0.3, 1.2, 1.35, 2.0, 2.2)
    rot(p, "body", 9 * push + 3 * w, -13 * on + 9 * push, -24 * on - 7 * w)
    pos(p, "body", -2.2 * on, 0.6 * w, -3.4 * push)
    fish.brow(p, -0.05 * on * abs(push), 0.05 * on, 0.05 * push)
    fish.bell_eyes(p, 0, sst(0.5, 0.8, t) * (1 - sst(3.1, 3.3, t)))
    fish.bell_fins(p, 13 * on + 14 * w, -13 * push)
    rot(p, "crest", 16 * push, 0, 12 * on)
    fish.scull(p, lambda u: wag(u, 0.42, 0.4, 0.6, 3.0, 3.4), t, y=24)
    return p


def bell_float(t):
    """It falls asleep and its brow, which is lighter than the rest of it, goes up: tail down, further, over on its back like a cork;
    it bobs there; an eye; and it thrashes itself level, once too far."""
    p = {}
    nod = sst(0.3, 1.0, t)
    back = snap(t, 4.0, 0.32, 0.3)
    a = (-18 * nod - 42 * sst(1.2, 2.0, t) - 95 * sst(2.1, 3.0, t) - 9 * ring(t, 3.0, 1, 1.0, 1.6) * (1 - ss(3.7, 3.95, t))) * (1 - back)
    thrash = wag(t, 0.2, 3.9, 4.0, 4.5, 4.8)
    rot(p, "body", a, 7 * thrash, 11 * math.sin(TAU * t / 2.1) * window(t, 2.6, 3.0, 3.7, 3.9))
    pos(p, "body", 0, 3.0 * sst(1.2, 3.0, t) * (1 - back) + 0.9 * ring(t, 3.0, 1, 1.0, 1.6) * (1 - ss(3.7, 3.95, t)), 0)
    fish.brow(p, 0.05 * nod * (1 - back), 0.10 * nod * (1 - back))
    fish.bell_eyes(p, 0.22 * window(t, 3.72, 3.8, 4.3, 4.7), sst(0.5, 1.1, t) * (1 - sst(3.6, 3.74, t)))
    fish.bell_fins(p, 24 * sst(1.4, 2.6, t) * (1 - back) + 34 * thrash, -16 * nod * (1 - back))
    fish.scull(p, lambda u: 0.9 * sst(1.3, 2.4, u) * (1 - snap(u, 4.0, 0.2, 0.0)), t, x=24)
    fish.scull(p, lambda u: wag(u, 0.24, 3.9, 4.0, 4.6, 4.9), t, y=36)
    return p


def bell_sift(t):
    """Nose to the bottom: it takes a mouthful, comes up and works it, brow going up and down; out with it in a cloud; not that one.
    Another, a longer one; and that is better, and goes down in two swallows."""
    p = {}
    a, b = window(t, 0.15, 0.5, 0.75, 1.05), window(t, 2.1, 2.45, 2.85, 3.15)
    chew = wag(t, 0.19, 1.05, 1.12, 1.6, 1.7) + wag(t, 0.24, 3.15, 3.25, 3.7, 3.85)
    spit = window(t, 1.68, 1.74, 1.8, 2.05)
    gulp = bump(3.95, 0.09)(t) + bump(4.2, 0.09)(t)
    d = a + 1.1 * b
    rot(p, "body", 42 * d - 13 * spit - 7 * gulp + 3 * chew, 9 * wag(t, 0.3, 0.45, 0.5, 0.75, 0.85) + 9 * wag(t, 0.3, 2.4, 2.5, 2.85, 3.0), 6 * window(t, 1.1, 1.3, 1.5, 1.7))
    pos(p, "body", 0, -2.4 * d, -1.6 * d + 2.2 * spit)
    scl(p, "mouth", 1 + 0.4 * d + 0.5 * spit - 0.2 * abs(chew), 1 + 0.5 * d + 0.9 * spit + 0.3 * chew, 1 + 0.3 * spit)
    fish.brow(p, 0.04 * chew, 0.07 * chew - 0.08 * gulp, 0)
    fish.bell_eyes(p, 0.1 * d, 0.9 * gulp + 0.6 * spit)
    fish.bell_fins(p, 13 * d + 12 * wag(t, 0.28, 0.4, 0.5, 4.0, 4.3), 0)
    fish.scull(p, lambda u: wag(u, 0.36, 0.2, 0.4, 0.8, 1.1) + wag(u, 0.36, 2.2, 2.4, 2.9, 3.2), t, y=26)
    fish.scull(p, lambda u: spit, t, x=20)
    return p


def bell_loop(t):
    """Head over tail: it gathers, brow filling, and goes over forward, brow first, once; and a half more it had not meant, and back."""
    p = {}
    pre = window(t, 0.0, 0.35, 0.42, 0.65)
    a = 360 * sst(0.42, 1.3, t) + 58 * (sst(1.2, 1.6, t) - sst(1.75, 2.3, t))
    out = ring(t, 2.25, 1, 2.2, 3.6) * (1 - ss(2.7, 2.85, t))
    rot(p, "body", -21 * pre + a + 6 * out, 0, 7 * bump(1.55, 0.3)(t))
    pos(p, "body", 0, 1.6 * pre + 4.5 * bump(0.85, 0.3)(t), 1.5 * pre)
    fish.brow(p, 0.05 * pre, 0.12 * pre - 0.07 * bump(1.3, 0.14)(t) + 0.04 * out)
    fish.bell_eyes(p, 0.22 * window(t, 1.1, 1.3, 1.9, 2.3), bump(2.35, 0.08)(t))
    fish.bell_fins(p, 30 * window(t, 0.45, 0.65, 1.0, 1.3) + 26 * wag(t, 0.2, 1.4, 1.5, 2.0, 2.3), 0)
    fish.scull(p, lambda u: window(u, 0.4, 0.6, 1.1, 1.4) - 0.7 * bump(1.75, 0.2)(u), t, x=-30)
    return p


def bell_yawn(t):
    """Idle: it opens its small mouth as far as that goes, brow rising with it, fins out, and shuts it, and shuts its eyes after."""
    p = {}
    y = sst(0.3, 1.0, t) * (1 - sst(1.5, 1.8, t))
    rot(p, "body", -15 * y + 4 * bump(1.95, 0.15)(t), 0, 6 * y)
    fish.brow(p, 0.03 * y, 0.10 * y - 0.05 * bump(1.85, 0.12)(t))
    scl(p, "mouth", 1 + 0.7 * y, 1 + 1.5 * y, 1 + 0.4 * y)
    fish.bell_eyes(p, 0, 0.7 * y + 0.9 * bump(2.1, 0.13)(t))
    fish.bell_fins(p, 32 * y, -22 * y)
    fish.scull(p, lambda u: sst(0.4, 1.1, u) * (1 - sst(1.5, 2.0, u)), t, x=11, part=15)
    return p


def bell_shake(t):
    """Idle: it shudders from the brow back, and one fin does not stop with the rest."""
    p = {}
    s = lambda u: wag(u, 0.13, 0.4, 0.5, 0.85, 1.1)
    rot(p, "body", 0, 8 * s(t), 12 * s(t - 0.03))
    fish.brow(p, 0.05 * s(t - 0.05), 0.05 * abs(s(t - 0.05)))
    fish.bell_fins(p, 22 * s(t - 0.06) + 14 * window(t, 0.3, 0.45, 0.9, 1.2), 0, 1, 1)
    rot(p, "crest", 0, 0, -24 * s(t - 0.08))
    for name in ("fin_l",):
        rot(p, name, 0, 0, -24 * wag(t, 0.2, 1.1, 1.2, 1.9, 2.1))
    fish.bell_eyes(p, 0.12 * window(t, 1.2, 1.4, 2.0, 2.3), window(t, 0.35, 0.45, 0.9, 1.05), 14 * window(t, 1.3, 1.5, 2.0, 2.3))
    fish.scull(p, lambda u: s(u - 0.1), t, y=28)
    return p


def bell_lead(t):
    """The one in front: it wags its veils in the other's face, rolls to look, brow up, and is off again."""
    p = {}
    r = window(t, 0.2, 0.5, 1.1, 1.5)
    rot(p, "body", 0, 26 * r + 9 * wag(t, 0.5, 1.3, 1.5, 2.5, 2.8), 30 * r)
    pos(p, "body", 0, 0.9 * r, 0)
    fish.bell_eyes(p, 0.2 * r, bump(1.0, 0.07)(t))
    fish.brow(p, 0, 0.09 * r)
    fish.bell_fins(p, 22 * r + 13 * wag(t, 0.25, 1.4, 1.5, 2.5, 2.8), 0)
    fish.scull(p, lambda u: wag(u, 0.4, 0.2, 0.4, 2.5, 2.8), t, y=36)
    return p


def bell_nip(t):
    """The one behind: nose in the other's veils, a butt with the brow, short of it, and a better one."""
    p = {}
    j = window(t, 0.75, 0.9, 0.95, 1.25) + 1.3 * window(t, 1.9, 2.05, 2.1, 2.45)
    pre = window(t, 0.45, 0.65, 0.7, 0.88) + window(t, 1.55, 1.8, 1.86, 2.02)
    f = wag(t, 0.5, 0.1, 0.4, 2.4, 2.8)
    rot(p, "body", -15 * pre + 21 * j, 14 * f, 6 * f)
    pos(p, "body", 0, 0, 1.8 * pre - 3.3 * j)
    fish.brow(p, 0.04 * pre + 0.05 * j, 0.08 * pre - 0.08 * j)
    fish.bell_eyes(p, 0.14 * pre, 0.9 * j)
    fish.bell_fins(p, 24 * pre + 14 * wag(t, 0.24, 0.2, 0.4, 2.4, 2.8), 14 * j)
    fish.scull(p, lambda u: wag(u, 0.33, 0.1, 0.3, 2.5, 2.8), t, y=30)
    return p


# ---------------------------------------------------------------- the Deepwisp
def threads_down(p, fn, t):
    """The threads swung out by fn(u) degrees, each joint later than the one above it."""
    fish.threads(p, lambda i, j: (0.5 + 0.35 * j) * fn(t - 0.11 * j - 0.02 * i))


def wisp_comb(t):
    """It draws its threads through something that stands there, by the handful: up it goes, they trail and come away one after
    another; it lets itself down again over it, and up once more, slower."""
    p = {}
    h = lambda u: sst(0.4, 1.7, u) - sst(1.9, 2.5, u) + 1.2 * sst(2.7, 4.2, u) - 1.2 * sst(4.4, 5.2, u)
    pull = window(t, 0.5, 0.9, 1.4, 1.8) + window(t, 2.8, 3.2, 3.8, 4.3)
    pos(p, "body", 0, 5.0 * h(t), 0)
    rot(p, "body", 9 * pull, 0, 10 * pull)
    fish.wisp_bell(p, 0.7 * pull - 0.5 * window(t, 1.9, 2.1, 2.4, 2.7))
    fish.laps(p, lambda i: 16 * pull * (0.6 + 0.4 * math.sin(i)) - 24 * window(t, 1.9 + 0.03 * i, 2.1 + 0.03 * i, 2.4, 2.7))
    for i in range(5):
        late = 0.13 * i
        v = sum(window(t, a + 0.1, a + 0.4, b - 0.55 + late, b - 0.35 + late) for a, b in ((0.4, 1.8), (2.7, 4.4)))
        w = sum(ring(t, b - 0.4 + late, 1, 2.4, 4.5) * (1 - ss(b + 0.35 + late, b + 0.6 + late, t)) for b in (1.5, 4.0))
        for j in range(4):
            rot(p, f"thread_{i + 1}_{j + 1}", (13 - 5 * j) * v + (7 + 4 * j) * w, 0, (12 - 4 * j) * v)
    for i in range(4):
        for j in range(3):
            rot(p, f"arm_{i + 1}_{j + 1}", 7 * pull, 0, 6 * pull)
    scl(p, "heart", *[1 + 0.3 * pull] * 3)
    return p


def wisp_over(t):
    """It tips; goes on tipping; and hangs there with its mouth up and all its threads come down over it like hair. It opens and shuts,
    slowly, in there. Then a clench throws it over again, and they come after."""
    p = {}
    a = 14 * sst(0.2, 0.8, t) + 164 * sst(0.7, 2.2, t)
    back = sst(3.9, 4.7, t)
    pump = window(t, 2.4, 2.7, 2.8, 3.2) + 1.3 * window(t, 3.6, 3.85, 3.92, 4.3)
    rot(p, "body", 0, 30 * sst(0.7, 3.6, t) * (1 - sst(4.0, 5.2, t)), a * (1 - back) + 9 * ring(t, 4.7, 1, 1.1, 2) * (1 - ss(5.5, 5.8, t)))
    pos(p, "body", 0, 2.0 * bump(1.4, 0.5)(t) + 3.0 * bump(4.3, 0.35)(t), 0)
    fish.wisp_bell(p, 0.9 * pump)
    fish.laps(p, lambda i: 28 * pump - 20 * window(t, 1.2 + 0.05 * i, 2.0 + 0.05 * i, 3.4, 3.7))
    hang = lambda u: sst(1.3, 2.5, u) * (1 - sst(4.0, 4.6, u))
    fish.threads(p, lambda i, j: (42 if j == 0 else 52 if j == 1 else 24) * hang(t - 0.13 * j - 0.05 * i) + (4 + 3 * j) * wag(t - 0.1 * j, 1.3, 2.3, 2.7, 3.6, 4.0), arms=0.8)
    scl(p, "heart", *[1 + 0.5 * pump] * 3)
    return p


def wisp_knot(t):
    """Two of its threads have got round each other. It lifts them to see; pulls (1.1 s); no; pulls (2.1 s); shuts its rim and goes round
    the other way like a top, everything flying out; and there they are, all five."""
    p = {}
    held = sst(0.2, 0.7, t) * (1 - sst(3.0, 3.35, t))
    tug = window(t, 1.0, 1.15, 1.25, 1.5) + 1.3 * window(t, 2.0, 2.15, 2.3, 2.55)
    u = sst(2.75, 4.1, t)
    fast = window(t, 2.95, 3.3, 3.6, 4.1)
    out = ring(t, 4.05, 1, 1.4, 2.4) * (1 - ss(4.8, 5.1, t))
    rot(p, "body", 13 * held, 24 * window(t, 2.5, 2.75, 2.8, 3.0) - 720 * u - 16 * out, 15 * held - 6 * tug)
    pos(p, "body", 0, 1.0 * held + 3.0 * tug + 2.5 * fast, 0)
    fish.wisp_bell(p, 1.0 * tug + 0.35 * fast)
    fish.laps(p, lambda i: 30 * tug - 40 * fast)
    fish.threads(p, lambda i, j: (15 + 11 * j) * window(t - 0.06 * j, 2.95, 3.3, 3.6, 4.2) * (1 - 0.2 * (i % 2)))
    for i, s in ((0, 1), (1, -1)):  # the two
        for j, (x, z) in enumerate(((-26, 15), (-30, 32), (-14, 46), (10, -40))):
            rot(p, f"thread_{i + 1}_{j + 1}", x * held - 7 * tug, 0, s * (z * held - 9 * tug))
    scl(p, "heart", *[1 + 0.4 * tug + 0.2 * fast] * 3)
    return p


def wisp_cup(t):
    """A bubble comes up under it and is caught in its bell: it goes light, is lifted, tips, holds on to it with its rim, tips the other
    way; and it gets out at one side, and the bell sits down with a flop."""
    p = {}
    got = snap(t, 0.5, 0.2, 0.3) * (1 - snap(t, 3.5, 0.16, 0.0))
    s = lambda u: math.sin(TAU * (u - 0.9) / 1.5) * window(u, 0.8, 1.4, 3.0, 3.5) + 1.5 * bump(3.35, 0.2)(u)
    flop = ring(t, 3.6, 1, 1.8, 2.8) * (1 - ss(4.5, 4.8, t))
    pos(p, "body", 1.2 * s(t), 5.5 * sst(0.55, 2.9, t) * (1 - sst(3.5, 4.4, t)) + 1.2 * got, 0)
    rot(p, "body", 0, 14 * s(t - 0.2), 17 * s(t))
    fish.wisp_bell(p, -0.75 * got + 0.5 * flop)
    fish.laps(p, lambda i: 34 * sst(0.7, 1.1, t) * (1 - snap(t, 3.4, 0.14, 0.0)) - 46 * window(t, 3.36, 3.5, 3.6, 4.0) * (i in (1, 2, 3)) + 18 * flop)
    threads_down(p, lambda u: -12 * window(u, 0.6, 1.0, 3.2, 3.6) + 26 * (ring(u, 3.6, 1, 1.4, 2.4) * (1 - ss(4.4, 4.7, u))), t)
    scl(p, "heart", *[1 + 0.5 * got] * 3)
    pos(p, "heart", 0, 0.8 * got, 0)
    return p


def wisp_ripple(t):
    """Idle: its rim is counted round, lappet by lappet, twice, the second time quicker; the lamps go along."""
    p = {}
    fish.laps(p, lambda i: -52 * bump(0.7 + 0.16 * i, 0.16)(t) - 46 * bump(2.5 + 0.09 * i, 0.12)(t))
    a = TAU * (sst(0.6, 2.0, t) + sst(2.4, 3.3, t))
    on = window(t, 0.4, 0.8, 3.1, 3.7)
    rot(p, "body", 7 * math.cos(a) * on, 0, 7 * math.sin(a) * on)
    fish.threads(p, lambda i, j: (4 + 3 * j) * math.sin(a - TAU * i / 5 - 0.5 * j) * on)
    scl(p, "heart", *[1 + 0.3 * on] * 3)
    return p


def wisp_stretch(t):
    """Idle: it stretches: tall and narrow, the threads let down as long as they go, a tremble; then wide, and easy."""
    p = {}
    tall = sst(0.3, 1.3, t) * (1 - sst(2.1, 2.5, t))
    wide = window(t, 2.2, 2.7, 3.0, 3.9)
    trem = wag(t, 0.1, 1.4, 1.6, 2.0, 2.2)
    fish.wisp_bell(p, 1.1 * tall - 0.7 * wide + 0.05 * trem)
    fish.laps(p, lambda i: 34 * tall - 44 * wide + 4 * trem)
    pos(p, "body", 0, 2.2 * tall - 1.4 * wide, 0)
    for i in range(5):
        for j in range(4):
            scl(p, f"thread_{i + 1}_{j + 1}", 1, 1 + 0.07 * tall, 1)
    threads_down(p, lambda u: -9 * sst(0.3, 1.3, u) * (1 - sst(2.1, 2.5, u)) + 21 * window(u, 2.2, 2.7, 3.0, 3.9), t)
    scl(p, "heart", *[1 - 0.15 * tall + 0.4 * wide] * 3)
    return p


def wisp_lead(t):
    """Beside another: it beats, one, and waits; and lays its threads over to that side, feeling."""
    p = {}
    beat = window(t, 0.2, 0.42, 0.5, 1.0) + window(t, 2.4, 2.62, 2.7, 3.2)
    feel = lambda u: window(u, 0.8, 1.4, 2.1, 2.7)
    fish.wisp_bell(p, 1.0 * beat - 0.35 * feel(t))
    fish.laps(p, lambda i: 32 * beat - 18 * feel(t))
    pos(p, "body", 0.8 * feel(t), 2.4 * beat, 0)
    rot(p, "body", 0, 0, -11 * feel(t))
    for i in range(5):
        for j in range(4):
            rot(p, f"thread_{i + 1}_{j + 1}", 5 * math.sin(TAU * t / 0.8 + i) * feel(t), 0, (13 + 4 * j) * feel(t - 0.1 * j))
    fish.threads(p, lambda i, j: -(7 + 5 * j) * beat)
    scl(p, "heart", *[1 + 0.7 * beat] * 3)
    return p


def wisp_answer(t):
    """The other: it lights when the first has beaten (1.0 s), beats after it, and its threads go over to meet the other's."""
    p = {}
    beat = window(t, 1.0, 1.22, 1.3, 1.8) + window(t, 3.0, 3.2, 3.26, 3.6)
    feel = lambda u: window(u, 1.5, 2.0, 2.6, 3.1)
    fish.wisp_bell(p, 1.0 * beat - 0.35 * feel(t))
    fish.laps(p, lambda i: 32 * beat - 18 * feel(t))
    pos(p, "body", -0.8 * feel(t), 2.4 * beat, 0)
    rot(p, "body", 0, 0, 11 * feel(t))
    for i in range(5):
        for j in range(4):
            rot(p, f"thread_{i + 1}_{j + 1}", 5 * math.sin(TAU * t / 0.8 + i) * feel(t), 0, -(13 + 4 * j) * feel(t - 0.1 * j))
    fish.threads(p, lambda i, j: -(7 + 5 * j) * beat)
    scl(p, "heart", *[1 + 0.7 * beat + 0.4 * window(t, 0.4, 0.6, 0.8, 1.0)] * 3)
    return p


# ---------------------------------------------------------------- the Reedlance
def reed_wave(p, fn, t, y=0.0, x=0.0, lag=0.06):
    chain(p, fish.REED, fn, t, x=x, y=y, lag=lag, grow=0.15)


def reed_poke(t):
    """Nose down into the bottom, feeling with its barbel; it has something: a jab; it jumps back out of its own cloud, jaws working,
    sneezes; goes in again, deeper; and stands there on its nose, tail waving."""
    p = {}
    d = sst(0.15, 0.7, t) * (1 - 0.65 * window(t, 1.3, 1.42, 1.9, 2.3)) * (1 - sst(4.0, 4.6, t))
    jab = window(t, 1.14, 1.22, 1.26, 1.36) + window(t, 2.75, 2.85, 2.95, 3.2)
    sneeze = window(t, 1.76, 1.82, 1.86, 2.05)
    wav = lambda u: wag(u, 0.7, 2.6, 3.0, 3.8, 4.2)
    rot(p, "body", 50 * d + 12 * sst(2.7, 3.2, t) * d, 5 * wag(t, 0.4, 0.5, 0.7, 1.0, 1.15), 0)
    pos(p, "body", 0, 3.0 * d - 2.2 * jab, -1.2 * jab + 3.4 * window(t, 1.28, 1.42, 1.9, 2.3))
    rot(p, "head", 8 * d + 16 * sneeze, 14 * wag(t, 0.4, 0.5, 0.7, 1.0, 1.15), 0)
    rot(p, "barbel", 26 * wag(t, 0.22, 0.4, 0.6, 1.05, 1.15) - 20 * d)
    fish.gape(p, 0.5 * wag(t, 0.2, 1.4, 1.45, 1.65, 1.75) + 0.7 * sneeze + 0.4 * jab, 0.6 * jab)
    reed_wave(p, lambda u: sst(0.2, 0.8, u) * (1 - sst(3.9, 4.5, u)), t, x=-10)
    reed_wave(p, wav, t, y=20, lag=0.1)
    reed_wave(p, lambda u: window(u, 1.76, 1.82, 1.86, 2.05), t, x=16, lag=0.04)
    fish.leaves(p, lambda u: window(u, 1.74, 1.82, 1.9, 2.2), t, 0, 34, 0.02)
    fish.reed_fins(p, 24 * d + 16 * wag(t, 0.24, 2.6, 2.8, 3.9, 4.2), 0)
    return p


def reed_ring(t):
    """It bends round to look at its own tail; the tail goes; it goes after it, and it is a wheel, round and round, nose to fin;
    gets it, and is so surprised that it goes out straight as a stick."""
    p = {}
    bend = lambda u: 0.55 * window(u, 0.15, 0.6, 0.7, 0.95) + sst(0.95, 1.35, u) * (1 - snap(u, 3.0, 0.12, 0.0))
    u = sst(1.0, 3.05, t)
    out = ring(t, 3.05, 1, 3.0, 3.2) * (1 - ss(3.7, 3.95, t))
    rot(p, "body", 0, 30 * bend(t) + 720 * u, 12 * bend(t))
    pos(p, "body", 0, 1.5 * bend(t), 0)
    for i, y in enumerate((-42, -46, -46, -40, -26)):
        rot(p, fish.REED[i], 0, y * bend(t - 0.03 * i) + 13 * out * (-1) ** i, 0)
    rot(p, "head", 0, 26 * bend(t), 0)
    fish.gape(p, 0.75 * window(t, 2.75, 2.9, 2.96, 3.02) + 0.5 * window(t, 3.05, 3.12, 3.3, 3.6))
    fish.leaves(p, bend, t, -20, 14, 0.04)
    fish.leaves(p, lambda q: window(q, 3.0, 3.1, 3.3, 3.8), t, 0, 26, 0.02)
    fish.reed_fins(p, 24 * bend(t), 0)
    return p


def reed_rub(t):
    """Along a stem or a stone on its right: it lays itself to it from the chin back and pulls itself along, every joint of it over the
    same spot, leaves flat; turns its belly to it; and comes away shaking."""
    p = {}
    on = lambda u: sst(0.15, 0.6, u) * (1 - sst(3.4, 3.8, u))
    s = lambda u: wag(u, 0.9, 0.5, 0.8, 3.0, 3.5)
    belly = window(t, 1.9, 2.3, 2.8, 3.3)
    rot(p, "body", 4 * s(t), -13 * on(t), -30 * on(t) - 62 * belly)
    pos(p, "body", -2.0 * on(t), 0.5 * s(t), -2.6 * s(t - 0.1))
    rot(p, "head", 0, 14 * s(t), -10 * on(t))
    reed_wave(p, s, t, y=19, lag=0.13)
    fish.leaves(p, on, t, 34, 0, 0.05)
    fish.leaves(p, lambda u: wag(u, 0.12, 3.6, 3.68, 4.0, 4.25), t, 0, 22, 0.02)
    fish.reed_fins(p, -10 * on(t), 26 * on(t))
    rot(p, "barbel", 22 * s(t))
    return p


def reed_doze(t):
    """Adrift like a stick: straight, rolling slowly over on its long axis, tail lower than head; the current turns it end for end; it
    comes to, looking the wrong way, and whips round."""
    p = {}
    on = sst(0.2, 1.1, t) * (1 - snap(t, 4.2, 0.1, 0.0))
    back = snap(t, 4.25, 0.24, 0.0)
    out = ring(t, 4.48, 1, 2.2, 3.4) * (1 - ss(5.0, 5.3, t))
    rot(p, "body", -20 * on * sst(0.4, 1.8, t), 128 * sst(1.1, 4.0, t) * (1 - back) - 9 * out, 150 * sst(0.8, 3.7, t) * (1 - back))
    pos(p, "body", 0, 0.9 * math.sin(TAU * t / 2.4) * on, 0)
    start = window(t, 4.12, 4.2, 4.25, 4.45)
    rot(p, "head", -13 * start, 0, 0)
    reed_wave(p, lambda u: math.sin(TAU * u / 3.1) * sst(0.4, 1.2, u) * (1 - sst(3.8, 4.1, u)), t, y=5, x=3, lag=0.2)
    reed_wave(p, lambda u: window(u, 4.2, 4.3, 4.36, 4.5) - ring(u, 4.48, 1, 2.4, 3.6) * (1 - ss(4.95, 5.2, u)), t, y=30, lag=0.05)
    fish.leaves(p, lambda u: sst(0.4, 1.4, u) * (1 - snap(u, 4.15, 0.08, 0.0)), t, 26, 0, 0.05)
    fish.leaves(p, lambda u: window(u, 4.14, 4.22, 4.5, 4.9), t, -26, 0, 0.02)
    fish.reed_fins(p, -16 * on + 24 * start, 26 * on)
    return p


def reed_corkscrew(t):
    """It bores through the water: over and over about its own length, the roll running down it from nose to fin, twice; and glides out."""
    p = {}
    pre = window(t, 0.0, 0.3, 0.36, 0.55)
    u = sst(0.35, 1.9, t)
    out = ring(t, 1.9, 1, 1.8, 3) * (1 - ss(2.5, 2.7, t))
    rot(p, "body", 0, 0, -28 * pre + 720 * u + 12 * out)
    w = window(t, 0.4, 0.8, 1.6, 2.0)
    a = TAU * 2 * u
    for i, b in enumerate(fish.REED):
        rot(p, b, 12 * math.cos(a - 0.7 * i) * w, 12 * math.sin(a - 0.7 * i) * w, 0)
    pos(p, "body", 0, 1.0 * w, -2.0 * w)
    fish.leaves(p, lambda q: window(q, 0.4, 0.8, 1.6, 2.0), t, 26, 12, 0.03)
    fish.reed_fins(p, 13 * pre - 20 * w + 22 * max(0, out), 36 * w)
    return p


def reed_scratch(t):
    """Idle: its tail comes forward and scratches it behind the head; it holds quite still for that, but for the barbel."""
    p = {}
    b = lambda u: sst(0.2, 0.9, u) * (1 - sst(2.0, 2.6, u))
    s = wag(t, 0.17, 0.95, 1.05, 1.4, 1.5) + wag(t, 0.17, 1.65, 1.7, 1.95, 2.05)
    rot(p, "body", 0, 24 * b(t), -13 * b(t))
    for i, y in enumerate((-30, -44, -50, -52, -44)):
        rot(p, fish.REED[i], -6 * b(t), y * b(t - 0.04 * i) + (7 * s if i > 2 else 0), 0)
    rot(p, "head", 5 * b(t), -13 * b(t), 13 * b(t))
    rot(p, "barbel", 18 * wag(t, 0.3, 0.9, 1.0, 1.9, 2.1))
    fish.leaves(p, b, t, 18, 0, 0.04)
    return p


def reed_snap(t):
    """Idle: something too small to see: it follows it with its nose, and has it, and has not."""
    p = {}
    f = 0.7 * sst(0.2, 0.7, t) - 1.5 * sst(0.8, 1.3, t) + 0.8 * sst(1.9, 2.3, t)
    d = window(t, 1.25, 1.45, 1.5, 1.6)
    j = window(t, 1.52, 1.58, 1.62, 1.85)
    rot(p, "body", 0, 9 * f, 0)
    pos(p, "body", 0, 0, 1.5 * d - 2.2 * j)
    rot(p, "head", -6 * d + 5 * j, 24 * f, 7 * f)
    fish.gape(p, 0.5 * window(t, 1.46, 1.54, 1.57, 1.61) + 0.15 * abs(wag(t, 0.22, 1.7, 1.75, 2.1, 2.2)), 1.0 * j)
    reed_wave(p, lambda u: 0.7 * sst(0.2, 0.7, u) - 1.5 * sst(0.8, 1.3, u) + 0.8 * sst(1.9, 2.3, u), t, y=-11, lag=0.08)
    reed_wave(p, lambda u: window(u, 1.25, 1.45, 1.5, 1.6) - 0.6 * bump(1.68, 0.1)(u), t, y=15, lag=0.03)
    fish.leaves(p, lambda u: d, t, -20)
    return p


def reed_lead(t):
    """The one in front: all of it goes from side to side, wide, and it looks back along itself."""
    p = {}
    w = lambda u: wag(u, 0.8, 0.1, 0.5, 2.4, 2.8)
    lk = window(t, 0.7, 1.0, 1.5, 1.9)
    rot(p, "body", 0, 10 * w(t), 15 * lk)
    rot(p, "head", 0, 40 * lk, 10 * lk)
    reed_wave(p, w, t, y=25, lag=0.09)
    fish.leaves(p, lambda u: window(u, 0.6, 0.9, 1.5, 2.0), t, -28)
    fish.reed_fins(p, 18 * lk, 0)
    return p


def reed_nip(t):
    """The one behind: it draws back along its own length and lets go at the tail before it, twice."""
    p = {}
    pre = lambda u: window(u, 0.4, 0.8, 0.86, 1.0) + window(u, 1.6, 2.0, 2.06, 2.2)
    j = window(t, 0.92, 1.02, 1.08, 1.4) + 1.2 * window(t, 2.12, 2.22, 2.28, 2.6)
    pos(p, "body", 0, 0, 2.8 * pre(t) - 3.6 * j)
    rot(p, "body", 0, 24 * pre(t), 0)
    rot(p, "head", 0, -16 * pre(t), 0)
    fish.gape(p, 0.7 * j, 0.8 * j)
    for i, y in enumerate((-28, -26, 24, 32, 24)):
        rot(p, fish.REED[i], 0, y * pre(t - 0.03 * i), 0)
    reed_wave(p, lambda u: wag(u, 0.4, 0.1, 0.3, 2.5, 2.8), t, y=11)
    fish.leaves(p, pre, t, -30, 0, 0.03)
    fish.reed_fins(p, 24 * pre(t), 20 * j)
    return p


# ---------------------------------------------------------------- the Moonfish
def moon_bump(t):
    """Nose on to a rock: it swims into it, and bounces off it, round as it is, and shakes; swims into it again a little higher; and puts
    its mouth to it, and thinks; and lets itself roll off round the side of it."""
    p = {}
    hits = window(t, 0.6, 0.66, 0.72, 0.95) + 1.2 * window(t, 1.8, 1.86, 1.93, 2.2)
    go = window(t, 0.1, 0.5, 0.58, 0.64) + window(t, 1.35, 1.7, 1.78, 1.84)
    wob = ring(t, 0.7, 1, 3.2, 4) * (1 - ss(1.2, 1.35, t)) + 1.2 * ring(t, 1.9, 1, 3.2, 3.6) * (1 - ss(2.5, 2.7, t))
    put = window(t, 2.6, 2.95, 3.3, 3.6)
    roll = sst(3.45, 4.3, t)
    sky.swell(p, 0.03 * wob, 0.06 * wob, 0.16 * hits)
    rot(p, "body", 5 * go - 19 * hits + 5 * put, 13 * put, 9 * wob + 360 * roll)
    pos(p, "body", -4 * window(t, 3.5, 3.9, 4.1, 4.5), 1.2 * hits, -2.6 * go + 5.0 * hits - 2.2 * put)
    sky.eyes(p, 0.35 * hits, 0)
    for n, _ in sky.LR:
        scl(p, "eye_" + n, 1, 1 - 0.85 * (bump(1.1, 0.06)(t) + bump(2.38, 0.06)(t) + bump(3.1, 0.07)(t)), 1)
    scl(p, "mouth", 1 + 0.3 * hits - 0.2 * put, 1 + 0.5 * hits - 0.2 * put, 1 + 0.6 * put)
    sky.fins(p, 38 * hits + 24 * wag(t, 0.22, 0.1, 0.25, 0.55, 0.65) + 24 * wag(t, 0.22, 1.35, 1.5, 1.75, 1.85) + 24 * window(t, 3.5, 3.8, 4.1, 4.4), 0)
    sky.streamers(p, lambda u: ring(u, 0.68, 1, 2.2, 3) * (1 - ss(1.2, 1.35, u)) + ring(u, 1.9, 1, 2.2, 3) * (1 - ss(2.5, 2.7, u)), t, x=22, part=9)
    sky.streamers(p, lambda u: window(u, 3.5, 3.8, 4.0, 4.4), t, y=24)
    return p


def moon_doze(t):
    """The air goes out of it as it falls asleep: smaller, lower, listing to one side, with a snore that blows it up a little each time;
    lower; it starts, gulps itself full, three gulps, and is where it was."""
    p = {}
    low = sst(0.2, 2.6, t)
    snore = lambda u: bump(1.2, 0.24)(u) + bump(2.2, 0.24)(u) + bump(3.1, 0.24)(u)
    up = 0.4 * sst(3.75, 3.95, t) + 0.35 * sst(4.05, 4.25, t) + 0.25 * sst(4.35, 4.55, t)
    d = low * (1 - up)
    g = bump(3.86, 0.07)(t) + bump(4.16, 0.07)(t) + bump(4.46, 0.07)(t)
    sky.swell(p, -0.11 * d + 0.05 * snore(t) * (1 - up), 0.05 * g, -0.03 * d)
    rot(p, "body", 13 * d - 14 * g, 0, 30 * d - 5 * snore(t))
    pos(p, "body", 0, -6 * d + 0.9 * snore(t), 0)
    for n, _ in sky.LR:
        scl(p, "eye_" + n, 1, 1 - 0.88 * sst(0.4, 1.2, t) * (1 - snap(t, 3.65, 0.07, 0.0)), 1)
    sky.eyes(p, 0.3 * window(t, 3.66, 3.75, 4.0, 4.4), 0)
    scl(p, "mouth", 1 + 0.25 * snore(t) + 0.4 * g, 1 + 0.5 * snore(t) + 0.8 * g, 1)
    sky.fins(p, -26 * d + 38 * window(t, 3.65, 3.74, 3.85, 4.1) + 18 * g, 16 * d)
    sky.streamers(p, lambda u: sst(0.5, 2.6, u) * (1 - sst(3.7, 4.2, u)), t, x=-24)
    return p


def moon_catch(t):
    """A mote: up go its eyes, cross; it goes at it mouth first (1.0 s) and shuts it on nothing; turns about; there it is; a bigger one
    (2.3 s); it has it, holds quite still, and the light of it shows through its cheeks, going down."""
    p = {}
    pre = window(t, 0.5, 0.85, 0.9, 1.0) + window(t, 1.75, 2.15, 2.2, 2.3)
    j = window(t, 0.94, 1.06, 1.12, 1.4) + 1.2 * window(t, 2.24, 2.36, 2.44, 2.8)
    turn = sst(1.35, 1.75, t) * (1 - sst(3.2, 3.8, t))
    got = window(t, 2.42, 2.5, 3.1, 3.4)
    rot(p, "body", -13 * pre + 13 * j, 28 * window(t, 0.1, 0.4, 1.2, 1.5) - 44 * turn, 9 * turn)
    pos(p, "body", 0, 1.0 * pre, 2.6 * pre - 4.6 * j)
    sky.swell(p, 0.03 * pre + 0.07 * got, 0, 0.05 * j)
    sky.eyes(p, 0.25 * pre + 0.2 * got, 0)
    for n, _ in sky.LR:
        scl(p, "eye_" + n, 1, 1 - 0.85 * (window(t, 1.04, 1.08, 1.14, 1.22) + window(t, 3.0, 3.1, 3.2, 3.35)), 1)
    scl(p, "mouth", 1 + 0.6 * j - 0.25 * got, 1 + 1.1 * window(t, 0.88, 0.98, 1.02, 1.1) + 1.3 * window(t, 2.18, 2.28, 2.34, 2.42) - 0.25 * got, 1 + 0.4 * j)
    scl(p, "heart", *[1 + 0.9 * bump(2.95, 0.2)(t)] * 3)
    sky.fins(p, 24 * pre + 20 * wag(t, 0.2, 0.2, 0.4, 2.2, 2.4), -20 * j)
    sky.streamers(p, lambda u: wag(u, 0.4, 0.3, 0.5, 2.6, 3.0), t, y=18)
    return p


def moon_loop(t):
    """Over it goes backwards, fins out, slowly, like something that has no up; and stops just past it, and comes back to it."""
    p = {}
    pre = window(t, 0.0, 0.3, 0.36, 0.6)
    a = 372 * sst(0.35, 2.3, t) - 12 * sst(2.3, 2.9, t)
    mid = window(t, 0.6, 1.0, 1.9, 2.3)
    rot(p, "body", 13 * pre - a, 24 * math.sin(math.pi * sst(0.4, 2.3, t)), 0)
    pos(p, "body", 0, 5 * bump(1.3, 0.45)(t), 0)
    sky.swell(p, 0.05 * mid)
    sky.eyes(p, 0.2 * mid, 0)
    sky.fins(p, 34 * mid + 9 * math.sin(TAU * t / 0.5) * mid, 0)
    sky.streamers(p, lambda u: window(u, 0.5, 0.9, 2.0, 2.4), t, x=26)
    return p


def moon_yawn(t):
    """Idle: a yawn as round as itself, that fills it, and is let out by the back door."""
    p = {}
    y = sst(0.3, 1.1, t) * (1 - sst(1.6, 1.9, t))
    o = window(t, 1.8, 1.9, 2.0, 2.3)
    sky.swell(p, 0.09 * y - 0.05 * o, 0.04 * y, 0)
    rot(p, "body", -17 * y + 7 * o, 0, 6 * y)
    pos(p, "body", 0, 0.8 * y, -2.0 * o)
    scl(p, "mouth", 1 + 0.8 * y, 1 + 1.6 * y, 1 + 0.3 * y)
    for n, _ in sky.LR:
        scl(p, "eye_" + n, 1, 1 - 0.8 * window(t, 0.5, 0.9, 1.7, 2.0) - 0.1 * o, 1)
    sky.fins(p, 36 * y, -18 * y)
    sky.streamers(p, lambda u: window(u, 0.4, 1.0, 1.6, 1.9), t, part=20)
    sky.streamers(p, lambda u: wag(u, 0.14, 1.8, 1.85, 2.0, 2.2), t, y=24, lag=0.03)
    return p


def moon_shake(t):
    """Idle: it shudders itself round, and its skin gets there after it has."""
    p = {}
    s = lambda u: wag(u, 0.15, 0.4, 0.5, 0.9, 1.15)
    rot(p, "body", 0, 17 * s(t), 10 * s(t - 0.04))
    sky.swell(p, 0, 0.05 * s(t - 0.08), 0)
    sky.fins(p, 20 * window(t, 0.35, 0.5, 0.9, 1.3) + 14 * s(t), 0)
    sky.streamers(p, lambda u: s(u - 0.05), t, y=32, lag=0.05)
    for n, _ in sky.LR:
        scl(p, "eye_" + n, 1, 1 - 0.8 * window(t, 0.38, 0.46, 0.95, 1.1) - 0.8 * bump(1.5, 0.07)(t), 1)
    scl(p, "mouth", 1, 1 + 0.6 * bump(1.3, 0.1)(t), 1)
    return p


def moon_lead(t):
    """The one in front: rolled half over to look at what follows it, streamers going."""
    p = {}
    r = window(t, 0.15, 0.6, 1.4, 1.9)
    rot(p, "body", 0, 30 * r, 48 * r + 8 * wag(t, 0.6, 1.7, 1.9, 2.5, 2.8))
    pos(p, "body", 0, 1.2 * r, 0)
    sky.eyes(p, 0.25 * r, 0)
    sky.fins(p, 20 * r + 18 * wag(t, 0.22, 0.2, 0.5, 2.5, 2.8), 0)
    sky.streamers(p, lambda u: wag(u, 0.45, 0.2, 0.5, 2.5, 2.8), t, y=30)
    return p


def moon_nip(t):
    """The one behind: mouth out for a streamer, a nibble at it, and another, and it nearly has it."""
    p = {}
    j = window(t, 0.7, 0.86, 0.92, 1.2) + 1.2 * window(t, 1.8, 1.96, 2.04, 2.4)
    nib = wag(t, 0.16, 0.7, 0.8, 1.1, 1.25) + wag(t, 0.16, 1.8, 1.9, 2.3, 2.45)
    rot(p, "body", 7 * j, 13 * wag(t, 0.6, 0.1, 0.4, 2.4, 2.8), 8 * wag(t, 0.6, 0.2, 0.5, 2.4, 2.8))
    pos(p, "body", 0, 0, -3.8 * j)
    sky.eyes(p, 0.2 * window(t, 0.3, 0.6, 2.3, 2.7), 0)
    scl(p, "mouth", 1 + 0.2 * j, 1 + 0.5 * j + 0.5 * nib, 1 + 0.9 * j)
    sky.fins(p, 22 * wag(t, 0.2, 0.1, 0.4, 2.5, 2.8), 0)
    sky.streamers(p, lambda u: wag(u, 0.36, 0.1, 0.4, 2.5, 2.8), t, y=18)
    return p


# ---------------------------------------------------------------- the Skylance
def lance_wave(p, fn, t, y=0.0, x=0.0, lag=0.05):
    chain(p, fish.LANCE, fn, t, x=x, y=y, lag=lag)


def lance_strop(t):
    """Its bill to a rock on its right: drawn along one edge, turned over, drawn along the other, short quick ones; it holds it off to
    look; and one long one."""
    p = {}
    on = sst(0.15, 0.5, t) * (1 - window(t, 2.1, 2.3, 2.6, 2.8)) * (1 - sst(3.6, 4.0, t))
    s = wag(t, 0.46, 0.5, 0.6, 1.1, 1.3) + wag(t, 0.3, 1.3, 1.4, 1.95, 2.1) + 1.5 * (bump(2.95, 0.13)(t) - bump(3.3, 0.16)(t))
    flip = sst(1.15, 1.4, t) * (1 - sst(2.0, 2.3, t))
    lk = window(t, 2.1, 2.3, 2.6, 2.8)
    rot(p, "body", 5 * s, -17 * on + 12 * lk, 34 * on - 74 * flip)
    pos(p, "body", -1.6 * on, 0, -2.6 * s + 1.4 * lk)
    rot(p, "head", 6 * s, -9 * on + 15 * lk, 10 * lk)
    fish.sail(p, 1 - 0.55 * on + 0.15 * lk)
    lance_wave(p, lambda u: wag(u, 0.46, 0.55, 0.65, 1.2, 1.4) + wag(u, 0.3, 1.35, 1.45, 2.0, 2.2) - bump(3.0, 0.15)(u), t, y=11)
    fish.lance_fins(p, 24 * on + 16 * wag(t, 0.2, 0.4, 0.6, 3.4, 3.7), 0)
    fish.streamers(p, lambda u: wag(u, 0.4, 0.4, 0.6, 3.3, 3.7), t, y=18)
    return p


def lance_joust(t):
    """At a mote with its bill: it takes aim, lunges (0.95 s): past; round on it, aims, lunges (2.05 s): past; and swings the bill at it
    flat like a stick, and goes right round with it."""
    p = {}
    aim = lambda u: window(u, 0.3, 0.7, 0.86, 0.95) + window(u, 1.5, 1.85, 1.96, 2.05)
    j = window(t, 0.9, 1.0, 1.06, 1.35) + 1.1 * window(t, 2.0, 2.1, 2.16, 2.45)
    side = window(t, 0.1, 0.4, 1.1, 1.4) - window(t, 1.3, 1.6, 2.2, 2.5)
    wind = window(t, 2.45, 2.75, 2.8, 2.95)
    u = sst(2.8, 3.4, t)
    out = ring(t, 3.35, 1, 2.0, 3) * (1 - ss(3.95, 4.2, t))
    rot(p, "body", 3 * aim(t), 14 * side + 34 * wind - 360 * u - 12 * out, 5 * side + 24 * window(t, 2.8, 2.95, 3.2, 3.45))
    pos(p, "body", 0, 0, 2.6 * aim(t) - 5.4 * j)
    rot(p, "head", 0, 9 * side, 0)
    fish.sail(p, 1 - 0.6 * aim(t) - 0.5 * j + 0.35 * window(t, 2.9, 3.1, 3.5, 3.9))
    lance_wave(p, aim, t, y=17, lag=0.03)
    lance_wave(p, lambda q: window(q, 2.8, 2.95, 3.2, 3.4), t, y=22)
    fish.lance_fins(p, 26 * aim(t) + 34 * window(t, 2.8, 2.95, 3.3, 3.7), 28 * j)
    fish.streamers(p, lambda q: wag(q, 0.3, 0.3, 0.5, 2.4, 2.7) + 1.4 * window(q, 2.85, 3.0, 3.3, 3.6), t, y=16)
    return p


def lance_screw(t):
    """A corkscrew: sail shut, over and over, twice, and out of it with the sail cracked open."""
    p = {}
    pre = window(t, 0.0, 0.2, 0.25, 0.4)
    u = sst(0.25, 1.45, t)
    w = window(t, 0.3, 0.5, 1.15, 1.4)
    open_ = snap(t, 1.4, 0.12, 0.35) * (1 - sst(1.95, 2.35, t))
    rot(p, "body", -7 * w + 5 * open_, 0, 24 * pre - 720 * u)
    pos(p, "body", 0, 0, 1.3 * pre - 3.0 * w)
    fish.sail(p, 1 - 0.75 * window(t, 0.05, 0.3, 1.36, 1.44) + 0.4 * open_)
    lance_wave(p, lambda q: math.sin(TAU * 2 * sst(0.25, 1.45, q)) * window(q, 0.3, 0.5, 1.15, 1.4), t, y=12, x=6)
    fish.lance_fins(p, 14 * pre + 42 * open_, 44 * w)
    fish.streamers(p, lambda q: window(q, 0.4, 0.6, 1.2, 1.45), t, y=22)
    fish.streamers(p, lambda q: ring(q, 1.45, 1, 2.2, 3) * (1 - ss(2.0, 2.25, q)), t, part=26)
    return p


def lance_doze(t):
    """Head to the wind, asleep: the sail comes down by itself, fold by fold; a breath of wind takes the end of its bill and it swings like
    a weathercock, slowly, and back; the sail bangs open and it is wide awake and facing the wrong way."""
    p = {}
    down = sst(0.2, 1.5, t) * (1 - snap(t, 4.0, 0.1, 0.0))
    y = lambda u: 24 * sst(0.9, 1.8, u) - 62 * sst(2.0, 3.6, u) + 38 * snap(u, 4.05, 0.28, 0.2)
    bang = snap(t, 4.0, 0.1, 0.4) * (1 - sst(4.5, 4.95, t))
    fish.sail(p, 1 - 0.7 * down + 0.4 * bang, 9 * math.sin(TAU * t / 1.4) * down)
    rot(p, "body", 11 * down - 13 * bang, y(t), 14 * math.sin(TAU * t / 2.6) * down)
    pos(p, "body", 0, -2.0 * down + 1.2 * bang, 0)
    rot(p, "head", 8 * down, 0, 0)
    lance_wave(p, lambda u: math.sin(TAU * u / 1.9) * window(u, 0.5, 1.2, 3.7, 4.0), t, y=7, lag=0.15)
    lance_wave(p, lambda u: ring(u, 4.05, 1, 2.8, 3.6) * (1 - ss(4.7, 4.95, u)), t, y=20)
    fish.lance_fins(p, -22 * down + 36 * bang, 14 * down)
    fish.streamers(p, lambda u: sst(0.4, 1.6, u) * (1 - snap(u, 4.0, 0.12, 0.0)), t, part=-12)
    fish.streamers(p, lambda u: ring(u, 4.05, 1, 2.4, 3) * (1 - ss(4.7, 4.95, u)), t, y=20, part=16)
    return p


def lance_stretch(t):
    """Idle: bill up, tail up, the whole of it bent like a bow, sail as tall as it goes, trembling; and let go."""
    p = {}
    s = sst(0.2, 0.9, t) * (1 - snap(t, 1.6, 0.14, 0.0))
    o = ring(t, 1.7, 1, 2.6, 4.2) * (1 - ss(2.2, 2.4, t))
    tr = wag(t, 0.09, 0.9, 1.1, 1.5, 1.62)
    rot(p, "body", -8 * s + 4 * o, 0, 6 * s)
    rot(p, "head", -14 * s, 0, 0)
    fish.sail(p, 1 + 0.45 * s + 0.05 * tr - 0.2 * o)
    lance_wave(p, lambda u: sst(0.2, 0.9, u) * (1 - snap(u, 1.6, 0.14, 0.0)), t, x=-13)
    lance_wave(p, lambda u: ring(u, 1.7, 1, 2.6, 4.2) * (1 - ss(2.2, 2.4, u)), t, y=9)
    rot(p, "jaw", 20 * s)
    fish.lance_fins(p, 38 * s + 5 * tr, -20 * s)
    fish.streamers(p, lambda u: sst(0.3, 0.9, u) * (1 - snap(u, 1.6, 0.14, 0.0)), t, part=26)
    return p


def lance_flick(t):
    """Idle: the sail flicks shut, open, shut, like a fan somebody is thinking behind."""
    p = {}
    f = window(t, 0.3, 0.36, 0.55, 0.62) + window(t, 0.9, 0.96, 1.1, 1.17) + 0.8 * window(t, 1.35, 1.42, 1.8, 2.2)
    fish.sail(p, 1 - 0.68 * f + 0.25 * bump(0.72, 0.08)(t) + 0.25 * bump(1.24, 0.07)(t))
    x = window(t, 0.3, 0.6, 1.2, 1.7)
    rot(p, "body", 0, 8 * x, -13 * x)
    rot(p, "head", 0, 14 * x, 0)
    lance_wave(p, lambda u: window(u, 0.3, 0.6, 1.2, 1.7), t, y=-11)
    fish.lance_fins(p, 13 * f, 13 * f)
    fish.streamers(p, lambda u: bump(0.7, 0.12)(u) - bump(1.25, 0.12)(u), t, y=20)
    return p


def lance_lead(t):
    """The one in front: sail down, sail up, and a jink to each side."""
    p = {}
    w = lambda u: wag(u, 0.9, 0.2, 0.5, 2.3, 2.7)
    rot(p, "body", 0, 15 * w(t), 34 * w(t + 0.12))
    fish.sail(p, 1 - 0.6 * window(t, 0.1, 0.25, 0.8, 0.9) + 0.35 * window(t, 0.86, 0.96, 1.4, 1.7) - 0.6 * window(t, 1.7, 1.85, 2.3, 2.6))
    rot(p, "head", 0, 12 * w(t), 0)
    lance_wave(p, w, t, y=17, lag=0.08)
    fish.lance_fins(p, 20 * abs(w(t)))
    fish.streamers(p, lambda u: w(u - 0.1), t, y=24)
    return p


def lance_cross(t):
    """The one behind: its bill comes up beside the other's tail, knocks it aside, and once more from the other side."""
    p = {}
    a, b = window(t, 0.7, 0.85, 0.9, 1.15), window(t, 1.7, 1.85, 1.9, 2.2)
    pre = window(t, 0.35, 0.6, 0.65, 0.8) - window(t, 1.3, 1.6, 1.65, 1.8)
    x = 24 * pre - 30 * a + 30 * b
    pos(p, "body", 0, 0.6 * (a + b), -3.0 * (a + b))
    rot(p, "body", 0, 0.7 * x, 0.9 * x)
    rot(p, "head", 0, 0.7 * x, 0)
    fish.sail(p, 1 + 0.3 * (a + b) - 0.4 * abs(pre))
    lance_wave(p, lambda u: window(u, 0.35, 0.6, 0.65, 0.8) - window(u, 1.3, 1.6, 1.65, 1.8) - window(u, 0.7, 0.85, 0.9, 1.15) + window(u, 1.7, 1.85, 1.9, 2.2), t, y=-19)
    fish.lance_fins(p, 24 * (a + b), 0)
    fish.streamers(p, lambda u: wag(u, 0.35, 0.2, 0.4, 2.2, 2.5), t, y=16)
    return p


# ---------------------------------------------------------------- the Skyray
def both(p, fn, t, up, lag=0.08, sweep=0.0):
    sky.wing(p, None, up * fn(t), up * fn(t - lag), 1.15 * up * fn(t - 2 * lag), sweep * fn(t))


def ray_loop(t):
    """One deep beat, and up, and over on its back, wings held, hanging there a moment with its white side to the sky; and down out of it."""
    p = {}
    pre = window(t, 0.0, 0.3, 0.36, 0.55)
    a = 175 * sst(0.4, 1.3, t) + 185 * sst(1.55, 2.5, t)
    out = ring(t, 2.5, 1, 1.4, 2.6) * (1 - ss(3.1, 3.35, t))
    rot(p, "body", 9 * pre - a - 8 * out, 0, 8 * bump(1.45, 0.3)(t))
    pos(p, "body", 0, 12 * bump(1.42, 0.45)(t), 5 * bump(0.9, 0.3)(t) - 5 * bump(2.0, 0.3)(t))
    both(p, lambda u: window(u, 0.0, 0.3, 0.34, 0.45), t, 30)
    both(p, lambda u: window(u, 0.36, 0.55, 0.7, 1.1), t, -30)
    both(p, lambda u: window(u, 1.1, 1.4, 1.7, 2.2), t, 20)
    both(p, lambda u: ring(u, 2.4, 1, 1.5, 2.6) * (1 - ss(3.0, 3.3, u)), t, 26)
    sky.horns(p, -12 * window(t, 0.6, 0.9, 1.9, 2.3), 14 * window(t, 0.6, 0.9, 1.9, 2.3))
    sky.tail(p, lambda u: window(u, 0.6, 1.0, 2.1, 2.5), t, x=20)
    sky.tail(p, lambda u: ring(u, 2.5, 1, 1.6, 2.8) * (1 - ss(3.0, 3.25, u)), t, x=-18)
    return p


def ray_brush(t):
    """Along a cliff on its right with the tip of one wing on it: the tip bends back, trembles over the bumps; it leans harder, and the whole
    wing folds; it pushes off with it."""
    p = {}
    on = sst(0.2, 0.8, t) * (1 - sst(3.0, 3.35, t))
    hard = window(t, 1.6, 2.1, 2.7, 3.0)
    off = window(t, 2.95, 3.12, 3.2, 3.7)
    tr = lambda u: math.sin(TAU * u / 0.13) * (0.6 + 0.4 * math.sin(TAU * u / 0.71)) * window(u, 0.7, 0.9, 2.7, 3.0)
    rot(p, "body", 0, -6 * on, -19 * on - 14 * hard + 24 * off)
    pos(p, "body", -1.5 * on - 1.0 * hard + 3.4 * off, 0, 0)
    sky.wing(p, "r", -8 * on + 26 * hard - 32 * off, 13 * on + 24 * hard + 3 * tr(t) - 22 * off, 24 * on + 26 * hard + 9 * tr(t - 0.04) - 26 * off, -13 * on - 13 * hard)
    sky.wing(p, "l", 15 * on + 9 * hard - 20 * off, 10 * on, 7 * on + 3 * math.sin(TAU * t / 0.9) * on, 6 * on)
    rot(p, "head", 0, 15 * on, 9 * on)
    sky.horns(p, 0, 12 * on)
    sky.tail(p, lambda u: math.sin(TAU * u / 0.9) * window(u, 0.5, 0.9, 2.9, 3.3), t, y=12)
    return p


def ray_stall(t):
    """Up it tilts into the wind, wings wide, slower, stands on it, quite still; and there is no more wind: it slides back off it, tail
    first, wings up over its head; catches itself with a beat, and one more to be sure."""
    p = {}
    up = sst(0.2, 1.3, t) * (1 - sst(2.35, 2.75, t))
    fall = window(t, 2.0, 2.45, 2.6, 2.85)
    beat = lambda u: bump(2.85, 0.13)(u) + 0.8 * bump(3.3, 0.14)(u)
    tr = math.sin(TAU * t / 0.1) * window(t, 1.3, 1.5, 1.95, 2.1)
    rot(p, "body", -46 * up + 15 * beat(t), 0, 2 * tr + 9 * fall)
    pos(p, "body", 0, 5 * up - 7 * fall + 2.5 * beat(t), 1.5 * up + 3 * fall)
    both(p, lambda u: window(u, 0.4, 1.2, 1.9, 2.1), t, 9, sweep=1.4)
    both(p, lambda u: window(u, 2.0, 2.4, 2.6, 2.75), t, 42)
    both(p, beat, t, -38)
    sky.wing(p, None, 0, 0, 5 * tr)
    sky.horns(p, 12 * up, 20 * window(t, 2.0, 2.2, 2.8, 3.2))
    sky.tail(p, lambda u: window(u, 0.5, 1.2, 2.0, 2.3), t, x=13)
    sky.tail(p, lambda u: window(u, 2.1, 2.4, 2.7, 2.95), t, x=-24)
    return p


def ray_preen(t):
    """It brings one wing right in under its chin and runs a horn down the edge of it, root to tip; the tip gets away; again; and shakes out
    that wing by itself."""
    p = {}
    a = window(t, 0.2, 0.8, 1.6, 1.75)
    b = window(t, 1.9, 2.3, 3.0, 3.3)
    v = a + b
    run = sst(0.8, 1.6, t) * (1 - sst(1.7, 1.9, t)) + sst(2.3, 3.0, t) * (1 - sst(3.1, 3.4, t))
    sh = lambda u: wag(u, 0.15, 3.35, 3.45, 3.8, 4.05)
    rot(p, "body", 0, 13 * v, 23 * v)
    pos(p, "body", 0, 1.0 * v, 0)
    sky.wing(p, "l", -42 * v + 22 * sh(t), -44 * v + 26 * sh(t - 0.04), -34 * v + 32 * sh(t - 0.08) + 24 * bump(1.75, 0.09)(t), 20 * v)
    sky.wing(p, "r", 13 * v, 9 * v, 6 * v)
    rot(p, "head", 24 * v - 6 * run, -15 * v - 22 * run, 9 * v)
    sky.horns(p, 24 * v, -7 * v + 6 * wag(t, 0.3, 0.8, 0.9, 3.0, 3.2))
    sky.tail(p, lambda u: window(u, 0.3, 0.9, 3.0, 3.5), t, y=-13)
    return p


def ray_doze(t):
    """Asleep on a thermal: round it goes, slowly, wings up in a V; its head sinks; one wing drops; it goes over that way, too far, wakes,
    and a beat puts it right."""
    p = {}
    on = sst(0.2, 1.0, t) * (1 - snap(t, 3.7, 0.12, 0.0))
    drop = sst(2.2, 3.6, t) * (1 - snap(t, 3.75, 0.24, 0.25))
    beat = lambda u: bump(3.95, 0.13)(u)
    rot(p, "body", 9 * on, 24 * sst(0.4, 3.6, t) * (1 - sst(3.8, 4.5, t)), 13 * math.sin(TAU * t / 2.7) * on * (1 - drop) - 72 * drop)
    pos(p, "body", 0, 1.0 * math.sin(TAU * t / 2.7) * on - 3 * drop + 2.5 * beat(t), 0)
    both(p, lambda u: sst(0.3, 1.0, u) * (1 - sst(3.65, 3.8, u)), t, 19)
    sky.wing(p, "r", -24 * drop, -20 * drop, -14 * drop)
    both(p, beat, t, -36)
    rot(p, "head", 20 * on, 0, 0)
    sky.horns(p, 14 * on, -8 * on + 20 * window(t, 3.7, 3.78, 4.0, 4.3))
    sky.tail(p, lambda u: math.sin(TAU * u / 2.2) * window(u, 0.5, 1.2, 3.4, 3.7), t, x=8, y=8, lag=0.2)
    return p


def ray_stretch(t):
    """Idle: both wings go back and up behind it till they nearly meet, horns out; and come down wide."""
    p = {}
    s = lambda u: sst(0.2, 0.9, u) * (1 - sst(1.5, 1.8, u))
    d = lambda u: bump(1.95, 0.16)(u)
    both(p, s, t, 38, 0.06, sweep=-0.7)
    both(p, d, t, -22)
    rot(p, "head", -15 * s(t) + 7 * d(t), 0, 0)
    rot(p, "body", 7 * s(t) - 7 * d(t), 0, 0)
    pos(p, "body", 0, -1.5 * s(t) + 1.6 * d(t), 0)
    sky.horns(p, -14 * s(t), 20 * s(t))
    sky.tail(p, s, t, x=-14)
    return p


def ray_flick(t):
    """Idle: one wing tip will not lie: it flicks; again; it looks along the wing at it; and it lies."""
    p = {}
    f = lambda u: bump(0.4, 0.07)(u) + bump(0.75, 0.07)(u) + 0.7 * bump(1.65, 0.08)(u)
    lk = window(t, 0.85, 1.15, 1.8, 2.2)
    sky.wing(p, "r", 6 * f(t) + 8 * lk, 15 * f(t - 0.03) + 6 * lk, 40 * f(t - 0.05))
    rot(p, "head", 0, 27 * lk, 12 * lk)
    rot(p, "body", 0, 0, 9 * lk)
    sky.horns(p, 0, 11 * lk)
    sky.tail(p, lambda u: window(u, 0.9, 1.2, 1.8, 2.2), t, y=-10)
    return p


def ray_lead(t):
    """The one in front: wing over, belly to the one behind, and its tail drawn slowly under its nose."""
    p = {}
    r = window(t, 0.2, 0.7, 1.4, 1.9)
    rot(p, "body", -6 * r, -9 * r, -54 * r)
    pos(p, "body", 0, 2.0 * r, 0)
    sky.wing(p, "r", 13 * r, 12 * r, 12 * r)
    sky.wing(p, "l", 24 * r, 13 * r, 7 * r)
    both(p, lambda u: wag(u, 0.9, 1.8, 2.0, 2.6, 2.9), t, 18)
    rot(p, "head", 0, 20 * r, 24 * r)
    sky.horns(p, 0, 13 * r)
    sky.tail(p, lambda u: wag(u, 0.8, 0.4, 0.8, 2.5, 2.9), t, y=22)
    return p


def ray_nip(t):
    """The one behind: horns out for the end of that tail, a beat to catch it up, and they shut on air; and once more."""
    p = {}
    j = lambda u: window(u, 0.7, 0.9, 0.96, 1.3) + 1.1 * window(u, 1.8, 2.0, 2.08, 2.5)
    pre = lambda u: window(u, 0.35, 0.62, 0.68, 0.82) + window(u, 1.4, 1.72, 1.78, 1.92)
    pos(p, "body", 0, 1.4 * j(t), 1.5 * pre(t) - 4 * j(t))
    rot(p, "body", 9 * j(t) - 7 * pre(t), 0, 8 * wag(t, 0.9, 0.2, 0.5, 2.4, 2.8))
    both(p, pre, t, 32)
    both(p, j, t, -34)
    sky.horns(p, 7 * j(t), 26 * pre(t) - 17 * j(t))
    rot(p, "head", 8 * j(t) - 9 * pre(t), 9 * wag(t, 0.9, 0.2, 0.5, 2.4, 2.8), 0)
    sky.tail(p, lambda u: j(u), t, x=13)
    return p


# ---------------------------------------------------------------- the Gloamfish
def gloam_bait(t):
    """There is a light before it. It looks at it; it moves; it bites at it (0.95 s), and the light swings off over its head; it waits, eyes up,
    till it comes back down; bites (2.35 s); has it; the light goes out in its mouth; it lets it go rather quickly."""
    p = {}
    want = window(t, 0.1, 0.5, 2.6, 2.9)
    pre = window(t, 0.5, 0.82, 0.88, 0.98) + window(t, 1.8, 2.2, 2.28, 2.38)
    j = window(t, 0.92, 1.0, 1.05, 1.3) + 1.1 * window(t, 2.32, 2.4, 2.46, 2.7)
    got = window(t, 2.38, 2.44, 3.0, 3.06)
    off = window(t, 3.02, 3.14, 3.3, 3.8)
    sw = ring(t, 1.0, 1, 1.0, 1.2) * (1 - ss(1.9, 2.2, t))
    fish.lamp(p, 0.25 * want - 0.95 * got + 0.6 * off, 9 * wag(t, 0.8, 0.2, 0.5, 0.8, 0.95) + 34 * got - 52 * sw - 44 * off, 7 * sw, 40 * got - 46 * sw - 30 * off)
    rot(p, "body", -9 * pre + 13 * j - 11 * off - 11 * window(t, 1.2, 1.4, 1.7, 2.0), 0, 0)
    pos(p, "body", 0, 0, 1.8 * pre - 3.2 * j + 3.0 * off)
    rot(p, "head", -13 * pre - 12 * window(t, 1.15, 1.35, 1.75, 2.0) + 8 * j, 0, 7 * window(t, 2.6, 2.75, 2.9, 3.0))
    rot(p, "jaw", 30 * pre - 5 * j + 24 * off + 3 * wag(t, 0.16, 2.6, 2.65, 2.9, 2.95))
    fish.gloam_veils(p, 20 * pre + 26 * off, -13 * j)
    fish.gloam_tail(p, lambda u: wag(u, 0.4, 0.2, 0.4, 2.4, 2.8), t, y=17)
    fish.gloam_tail(p, lambda u: window(u, 3.02, 3.14, 3.3, 3.8), t, y=-26)
    return p


def gloam_search(t):
    """Up to a rock: the lamp is put to it, high, drawn down along it, into a crack; the eye after it, close; back with a start: it was
    nothing; and once more, the other side of it."""
    p = {}
    on = sst(0.1, 0.5, t) * (1 - sst(4.0, 4.5, t))
    y = 1.0 * sst(0.3, 0.7, t) - 1.9 * sst(0.9, 1.7, t) + 1.3 * sst(2.3, 2.8, t) - 0.4 * sst(3.8, 4.3, t)
    x = -0.8 * sst(0.3, 0.7, t) + 1.7 * sst(2.35, 2.9, t) - 0.9 * sst(3.8, 4.3, t)
    near = window(t, 1.6, 1.95, 2.05, 2.12) + 0.8 * window(t, 2.9, 3.3, 3.6, 3.9)
    st = window(t, 2.08, 2.16, 2.22, 2.6)
    fish.lamp(p, 0.55 * on + 0.35 * near - 0.6 * st, 32 * on - 12 * y - 44 * st, 14 * x, 24 * on - 16 * y - 20 * st)
    rot(p, "body", -13 * y * on - 9 * st, 19 * x, 8 * x)
    pos(p, "body", 1.3 * x, 1.6 * y, -1.6 * on - 2.0 * near + 3.6 * st)
    rot(p, "head", -6 * y, 10 * x, 12 * near)
    rot(p, "jaw", 9 * near + 14 * st)
    fish.gloam_veils(p, 11 * math.sin(TAU * t / 0.7) * on + 28 * st, 0)
    fish.gloam_tail(p, lambda u: wag(u, 0.7, 0.2, 0.5, 4.0, 4.4), t, y=15)
    return p


def gloam_doze(t):
    """Its light goes down as it goes off: the stalk droops, lower, the lamp comes to rest on its nose; at which it wakes, alight all at once,
    and cannot make out who did that."""
    p = {}
    o = sst(0.2, 1.8, t)
    droop = 0.6 * sst(0.4, 1.6, t) + 0.1 * ring(t, 1.6, 1, 1.2, 1.5) * (1 - ss(2.3, 2.5, t)) + 0.4 * sst(2.3, 3.2, t)
    up = snap(t, 3.3, 0.1, 0.0)
    b = window(t, 3.28, 3.36, 3.5, 4.0)
    x = look(t, 3.55, 3.75, 4.15, 4.6)
    fish.lamp(p, -0.75 * o * (1 - up) + 0.8 * b, 46 * droop * (1 - up) - 26 * b, 9 * x, 42 * droop * (1 - up) - 20 * b)
    rot(p, "body", 13 * o * (1 - up) - 9 * b, 15 * x, 9 * o * (1 - up) + 6 * x)
    pos(p, "body", 0, -2.4 * o * (1 - up) + 0.9 * math.sin(TAU * t / 1.7) * o * (1 - up), 2.4 * b)
    rot(p, "head", 9 * o * (1 - up) - 9 * b, 14 * x, 0)
    rot(p, "jaw", 7 * o * (1 - up) * (1 + math.sin(TAU * t / 1.7)) + 20 * b)
    fish.gloam_veils(p, -20 * o * (1 - up) + 32 * b, 14 * o * (1 - up))
    fish.gloam_tail(p, lambda u: math.sin(TAU * u / 2.0) * window(u, 0.4, 1.2, 3.0, 3.3) + 2.4 * window(u, 3.3, 3.38, 3.5, 3.9), t, y=9)
    return p


def gloam_whirl(t):
    """It spins about its own lamp, veils flying out into one ring, the light trailing behind it in the turn, and comes out of it a little dizzy."""
    p = {}
    pre = window(t, 0.0, 0.25, 0.3, 0.5)
    u = sst(0.3, 2.0, t)
    w = lambda q: window(q, 0.4, 0.8, 1.6, 2.0)
    d = ring(t, 2.0, 1, 1.0, 1.8) * (1 - ss(2.9, 3.2, t))
    rot(p, "body", 0, -34 * pre + 720 * u, 20 * w(t) + 13 * d)
    pos(p, "body", 0.8 * d, 1.5 * w(t), 0)
    fish.lamp(p, 0.8 * w(t), 0, -34 * w(t) + 20 * d, 0)
    rot(p, "head", 0, 0, -13 * d)
    fish.gloam_veils(p, 34 * w(t), -20 * w(t), 0.9, 9 * d)
    fish.gloam_tail(p, w, t, y=26)
    rot(p, "jaw", 12 * window(t, 2.0, 2.2, 2.6, 2.9))
    return p


def gloam_shake(t):
    """Idle: a shudder that ends in the lamp, which goes on swinging after the fish has done."""
    p = {}
    s = lambda u: wag(u, 0.15, 0.35, 0.45, 0.8, 1.05)
    rot(p, "body", 0, 9 * s(t), 9 * s(t - 0.03))
    rot(p, "head", 0, 9 * s(t + 0.03), 0)
    q = math.sin(TAU * (t - 0.7) / 0.5) * math.exp(-1.6 * max(0, t - 0.8)) * ss(0.6, 0.8, t) * (1 - ss(2.2, 2.6, t))
    fish.lamp(p, 0.25 * abs(s(t)) - 0.1 * q, 4 * q, 34 * q, 0)
    fish.gloam_veils(p, 16 * window(t, 0.3, 0.45, 0.8, 1.2) + 14 * s(t - 0.06), 0)
    fish.gloam_tail(p, lambda u: s(u - 0.05), t, y=26)
    return p


def gloam_polish(t):
    """Idle: it brings its lamp down and polishes it on its own brow, round and round, and holds it out to see: brighter."""
    p = {}
    on = sst(0.2, 0.8, t) * (1 - sst(2.0, 2.3, t))
    r = window(t, 0.8, 1.0, 1.8, 2.0)
    a = TAU * t / 0.42
    see = window(t, 2.1, 2.5, 3.1, 3.6)
    fish.lamp(p, 0.75 * see, 32 * on + 5 * math.sin(a) * r + 9 * see, 9 * math.cos(a) * r, 52 * on + 9 * math.sin(a) * r - 9 * see)
    rot(p, "head", -13 * on - 6 * see, 7 * math.cos(a) * r, 6 * math.cos(a) * r + 9 * see)
    rot(p, "body", -5 * on, 0, 5 * see)
    rot(p, "jaw", 9 * see)
    fish.gloam_veils(p, 13 * see, 0)
    fish.gloam_tail(p, lambda u: wag(u, 0.8, 0.5, 0.9, 3.0, 3.5), t, y=11)
    return p


def gloam_lead(t):
    """The one with the light held back over its shoulder: it swings it from side to side for the other to come after."""
    p = {}
    on = sst(0.1, 0.5, t) * (1 - sst(2.5, 2.9, t))
    s = wag(t, 0.95, 0.4, 0.7, 2.2, 2.7)
    fish.lamp(p, 0.75 * on, -64 * on, 34 * s, -30 * on)
    rot(p, "body", -5 * on, 10 * s, 13 * s)
    rot(p, "head", 0, 13 * s, 0)
    fish.gloam_veils(p, 11 * on + 11 * math.sin(TAU * t / 0.6) * on, 0)
    fish.gloam_tail(p, lambda u: wag(u, 0.95, 0.4, 0.7, 2.2, 2.7), t, y=20)
    return p


def gloam_nip(t):
    """The other: its own light down, its eyes on that one; it opens its mouth, closer; snaps; and again."""
    p = {}
    on = sst(0.1, 0.5, t) * (1 - sst(2.5, 2.9, t))
    j = window(t, 0.95, 1.03, 1.08, 1.4) + 1.1 * window(t, 2.0, 2.08, 2.14, 2.45)
    pre = window(t, 0.5, 0.85, 0.92, 1.0) + window(t, 1.55, 1.9, 1.97, 2.05)
    s = wag(t, 0.95, 0.4, 0.7, 2.2, 2.7)
    fish.lamp(p, -0.6 * on, -20 * on, -14 * s, -14 * on)
    rot(p, "body", -6 * pre + 9 * j, 15 * s, 0)
    pos(p, "body", 0, 0, 1.2 * pre - 3.6 * j)
    rot(p, "head", -9 * pre, 10 * s, 0)
    rot(p, "jaw", 34 * pre - 4 * j)
    fish.gloam_veils(p, 20 * pre, 26 * j)
    fish.gloam_tail(p, lambda u: wag(u, 0.4, 0.2, 0.4, 2.4, 2.8), t, y=20)
    return p


# ================================================================ the Puffwisp
def tends(p, deg):
    """deg(i, j): how far out each link of each of its five tendrils swings."""
    for i in range(5):
        for j in range(3):
            x, z = pw.splay(i, deg(i, j))
            rot(p, brew.TB(i, j), x, 0, z)


def puff_bounce(t):
    """Over something flat: it lets itself fall on it, goes flat, is thrown up; falls, is thrown up higher, turning; the third time it
    misses the beat, comes down crooked, and hangs there with its bell ringing."""
    p = {}
    hits = ((0.55, 1.0), (1.35, 1.15), (2.45, 1.3))
    h = 5.0 * window(t, 0.0, 0.25, 0.26, 0.52) - 7 * window(t, 0.45, 0.56, 0.6, 0.72) + 7 * arc(t, 0.62, 1.3) - 7 * window(t, 1.24, 1.35, 1.4, 1.52) \
        + 12 * arc(t, 1.42, 2.42) - 7 * window(t, 2.36, 2.45, 2.52, 2.9)
    sq = sum(a * window(t, b - 0.05, b + 0.02, b + 0.06, b + 0.22) for b, a in hits)
    wob = sum(a * ring(t, b + 0.08, 1, 3.2, 4) * (1 - ss(b + 0.55, b + 0.75, t)) for b, a in hits)
    late = ring(t, 2.55, 1, 1.5, 2.4) * (1 - ss(3.5, 3.8, t))
    pos(p, "root", 0, h, 0)
    rot(p, "body", 0, 200 * sst(1.45, 2.4, t) + 160 * sst(2.6, 3.7, t), 20 * window(t, 2.0, 2.4, 2.5, 2.8) + 15 * late)
    brew.bell(p, -0.34 * sq + 0.16 * wob + 0.12 * arc(t, 1.42, 2.0))
    brew.lit(p, 0.35 * sq)
    tends(p, lambda i, j: (34 + 12 * j) * sum(a * window(t - 0.03 * j, b - 0.05, b + 0.03, b + 0.1, b + 0.35) for b, a in hits)
          - 9 * window(t - 0.05 * j, 0.66, 0.85, 1.05, 1.25) - 12 * window(t - 0.05 * j, 1.46, 1.7, 1.95, 2.3) + 10 * wob)
    return p


def puff_feel(t):
    """It lets itself down on a thing until its tendrils touch; they jump away, all five; it lets them down again one at a time, they go
    over it, round it, and the whole of it leans in after them, lit."""
    p = {}
    low = 1.0 * sst(0.1, 0.6, t) - 0.75 * snap(t, 0.68, 0.12, 0.2) * (1 - sst(1.1, 1.9, t)) - 1.0 * sst(3.5, 4.1, t)
    jerk = window(t, 0.66, 0.74, 0.85, 1.3)
    on = sst(1.6, 2.2, t) * (1 - sst(3.4, 3.9, t))
    pos(p, "root", 0, -4.6 * low, -1.2 * on)
    rot(p, "body", 14 * on - 9 * jerk, 9 * math.sin(TAU * t / 1.6) * on, 8 * math.sin(TAU * t / 1.25) * on)
    brew.bell(p, 0.10 * jerk - 0.06 * on + 0.03 * math.sin(TAU * t / 0.6) * on)
    brew.lit(p, 0.4 * on + 0.3 * jerk)

    def deg(i, j):
        down = window(t, 1.4 + 0.18 * i, 1.7 + 0.18 * i, 3.3, 3.7)
        return (24 + 18 * j) * jerk - 5 * down * (1 + j) + (9 + 6 * j) * math.sin(TAU * (t / 0.7 - 0.16 * j - 0.23 * i)) * down
    tends(p, deg)
    return p


def puff_balloon(t):
    """It takes in air. And more. It is much too big, its heart quite small in it, and begins to go up; it strains; and it gets out: it goes
    round like a let go balloon, thinner and thinner, and hangs there a rag, and gives itself a shake."""
    p = {}
    big = 0.4 * sst(0.1, 0.5, t) + 0.3 * sst(0.7, 1.05, t) + 0.3 * sst(1.2, 1.6, t)
    out = sst(2.1, 3.0, t)
    s = big * (1 - out)
    tr = math.sin(TAU * t / 0.09) * window(t, 1.6, 1.8, 2.0, 2.12)
    thin = window(t, 2.6, 3.0, 3.3, 3.9)
    f = window(t, 2.1, 2.2, 2.7, 3.05)
    scl(p, "sac", 1 + 0.42 * s - 0.17 * thin + 0.02 * tr, 1 + 0.30 * s - 0.02 * thin - 0.02 * tr, 1 + 0.42 * s - 0.17 * thin + 0.02 * tr)
    pos(p, "cap", 0, 6.3 * (0.30 * s - 0.02 * thin), 0)
    scl(p, "frill", 1 + 0.2 * s + 0.5 * f - 0.15 * thin, 1, 1 + 0.2 * s + 0.5 * f - 0.15 * thin)
    pos(p, "frill", 0, -5.6 * 0.30 * s, 0)
    brew.lit(p, -0.35 * s + 0.4 * thin)
    pos(p, "root", 2.8 * math.sin(TAU * 2 * out) * f, 6 * sst(1.0, 2.1, t) * (1 - sst(2.9, 4.0, t)) + 3 * f, 2.8 * math.sin(TAU * 2 * out + 1.5) * f)
    rot(p, "body", 34 * f + 9 * wag(t, 0.22, 3.7, 3.8, 4.1, 4.4), -720 * out, 24 * f * math.cos(TAU * 2 * out))
    tends(p, lambda i, j: 26 * s * (j == 0) - 6 * s * j + (24 + 9 * j) * window(t - 0.04 * j, 2.1, 2.25, 2.7, 3.1) - 12 * window(t - 0.05 * j, 2.8, 3.1, 3.4, 3.9)
          + 10 * wag(t - 0.05 * j, 0.22, 3.7, 3.8, 4.1, 4.4))
    for i in range(5):
        pos(p, brew.TB(i, 0), 0, -5.6 * 0.30 * s, 0)
    return p


def puff_brink(t):
    """Over an edge: it hangs its tendrils down into the dark, and lets itself down after them, a little more, tipping to see under itself;
    something down there: all of it shuts; up; and it peers again from further off."""
    p = {}
    down = 0.55 * sst(0.2, 0.9, t) + 0.45 * sst(1.1, 1.8, t) - snap(t, 2.15, 0.16, 0.25) + 0.35 * window(t, 2.9, 3.4, 3.7, 4.3)
    shut = snap(t, 2.12, 0.1, 0.2) * (1 - sst(2.6, 3.0, t))
    pos(p, "root", 0, -5.5 * down + 2.5 * shut, -1.8 * down)
    rot(p, "body", 34 * down - 12 * shut, 17 * wag(t, 1.1, 1.0, 1.3, 1.9, 2.1), 9 * wag(t, 0.8, 2.9, 3.2, 3.8, 4.2))
    brew.bell(p, 0.17 * shut - 0.05 * down)
    brew.lit(p, 0.35 * down - 0.4 * shut)
    tends(p, lambda i, j: -(4 + 3 * j) * down + (3 + 4 * j) * math.sin(TAU * (t / 0.9 - 0.18 * j - 0.2 * i)) * down - (16 + 24 * j) * shut)
    return p


def puff_shake(t):
    """Idle: its frill and then its tendrils shaken out, crown to tip."""
    p = {}
    s = lambda u: wag(u, 0.17, 0.4, 0.55, 1.0, 1.3)
    rot(p, "body", 0, 22 * s(t), 6 * s(t - 0.04))
    rot(p, "cap", 0, 0, 13 * s(t - 0.06))
    brew.bell(p, 0.10 * window(t, 0.1, 0.4, 0.5, 0.9) - 0.09 * window(t, 1.0, 1.2, 1.3, 1.8))
    tends(p, lambda i, j: (13 + 6 * j) * window(t - 0.05 * j, 0.4, 0.6, 1.0, 1.4))
    for i in range(5):
        for j in range(3):
            rot(p, brew.TB(i, j), 0, 20 * s(t - 0.05 * j), 0)
    return p


def puff_hiccup(t):
    """Idle: a hiccup: it hops in the air, tendrils after it; waits; is there another? There is."""
    p = {}
    for at, a in ((0.4, 1.0), (1.7, 1.3)):
        q = window(t, at, at + 0.07, at + 0.1, at + 0.32)
        pos(p, "root", 0, 3.6 * a * window(t, at, at + 0.12, at + 0.16, at + 0.6), 0)
        w = ring(t, at + 0.14, 1, 3.4, 4.6) * (1 - ss(at + 0.7, at + 0.85, t))
        brew.bell(p, a * (0.22 * q - 0.10 * w))
        brew.lit(p, 0.5 * a * q)
        tends(p, lambda i, j: -(9 + 4 * j) * a * window(t - 0.04 * j, at, at + 0.1, at + 0.2, at + 0.5) + 6 * a * w)
    hold = window(t, 0.95, 1.2, 1.55, 1.68)
    brew.bell(p, -0.07 * hold)
    rot(p, "body", 5 * hold, 0, 9 * hold)
    return p


def puff_chase(k):
    """Two of them round one another (k 1 and -1, half a turn apart): laid over into the ring, stroke for stroke, faster; and thrown apart."""
    def f(t):
        p = {}
        on = sst(0.1, 0.6, t) * (1 - sst(3.0, 3.5, t))
        u = (t - 0.3) / 0.68 + (0.5 if k < 0 else 0)
        o, q, st = pw.stroke(u) if 0.3 < t < 3.0 else (0, 0, 0)
        off = window(t, 2.95, 3.1, 3.2, 3.8)
        rot(p, "body", 34 * on + 7 * st, 0, 20 * on - 24 * off)
        scl(p, "sac", 1 + 0.13 * o - 0.2 * q, 1 - 0.13 * o + 0.19 * q, 1 + 0.13 * o - 0.2 * q)
        scl(p, "frill", 1 + 0.24 * o - 0.28 * q, 1, 1 + 0.24 * o - 0.28 * q)
        pos(p, "root", 0, 1.5 * st + 2.5 * off, 0)
        brew.lit(p, 0.4 * q + 0.3 * off)
        for i in range(5):
            for j in range(3):
                rot(p, brew.TB(i, j), (9 + 5 * j) * on, 0, 0)
        tends(p, lambda i, j: (24 - 12 * j) * o - (8 + 3 * j) * q + (24 + 7 * j) * off)
        return p
    return f


def big(L, over):
    """A giant's long act: laid over its slow hanging (puffwisp_anims.hang)."""
    return pw.giant(L, over)


def giant_well(p, t):
    """It draws all its tendrils up under it, slowly, one ring after another, until it is a lamp with nothing hanging from it; holds that,
    its heart beating large in it; and lets them fall, and the whole ring of them swings out, and back, and out."""
    up = lambda i, j: sst(0.5 + 0.22 * j, 2.4 + 0.22 * j + 0.1 * i, t) * (1 - snap(t, 4.5 + 0.05 * j, 0.5, 0.0))
    all_ = sst(0.6, 2.8, t) * (1 - sst(4.4, 4.9, t))
    out = lambda u: math.sin(TAU * (u - 4.7) / 2.1) * math.exp(-0.7 * max(0.0, u - 4.7)) * ss(4.7, 5.0, u) * (1 - ss(7.0, 7.9, u))
    pos(p, "root", 0, 3.4 * all_ - 2.6 * window(t, 4.6, 5.1, 5.4, 7.0), 0)
    scl(p, "sac", 1 + 0.10 * all_ - 0.05 * out(t), 1 + 0.05 * all_ + 0.06 * out(t), 1 + 0.10 * all_ - 0.05 * out(t))
    beat = sum(bump(c, 0.09)(t) for c in (3.1, 3.36, 3.95, 4.21))
    scl(p, "heart", *[1 + 0.35 * all_ + 0.45 * beat] * 3)
    scl(p, "frill", 1 - 0.2 * all_ + 0.25 * max(0, out(t)), 1, 1 - 0.2 * all_ + 0.25 * max(0, out(t)))
    for i in range(5):
        for j in range(3):
            x, z = pw.splay(i, (-26, -58, -66)[j] * up(i, j) + (20, 16, 20)[j] * out(t - 0.16 * j))
            rot(p, pw.tb(i, j), x, 0, z)


def giant_over(p, t):
    """The slowest thing in the sky: it lies down on the air, crown first, further than one would think it could, tendrils sinking past it one
    after another; stays there on its side while a breath goes through it; and comes up again as slowly, everything late."""
    a = lambda u: sst(0.5, 3.4, u) * (1 - sst(4.6, 7.4, u))
    rot(p, "body", 34 * a(t), 30 * a(t), 62 * a(t))
    pos(p, "root", 3.0 * a(t), -2.4 * a(t), 0)
    b = window(t, 3.0, 3.8, 4.1, 5.0)
    scl(p, "sac", 1 + 0.13 * b, 1 - 0.08 * b, 1 + 0.13 * b)
    scl(p, "frill", 1 + 0.24 * window(t, 3.3, 4.1, 4.4, 5.3), 1, 1 + 0.24 * window(t, 3.3, 4.1, 4.4, 5.3))
    scl(p, "heart", *[1 + 0.6 * b] * 3)
    for i in range(5):
        for j in range(3):  # they hang straight down whatever it does, a while after
            v = a(t - 0.22 * j - 0.1 * i)
            rot(p, pw.tb(i, j), -(15, 9, 6)[j] * v, 0, -(28, 18, 13)[j] * v)


def puffwisp():
    m = Moments("puffwisp", "idle")
    out = {n: unwind(m.once(L, fn, fps=30, ease=0.12)) for n, L, fn in (
        ("block_bounce", 4.0, puff_bounce), ("thing_scent", 4.3, puff_feel), ("balloon_sail", 4.6, puff_balloon), ("brink_peek", 4.5, puff_brink),
        ("idle_shake", 2.2, puff_shake), ("idle_twitch", 2.8, puff_hiccup), ("round_play", 3.9, puff_chase(1)), ("round_after", 3.9, puff_chase(-1)))}
    out["giant_gather"], out["giant_lie_over"] = big(8.0, giant_well), big(8.0, giant_over)
    write("puffwisp", out)


# ================================================================ the Void Mote
def mote_juggle(t):
    """It throws one of its sparks away; watches it go, every frame turned after it; it comes back round the other side and is caught, with a
    start; the next; and all three at once, and it only gets two."""
    p = {}
    throw = (window(t, 0.4, 0.75, 0.8, 1.3), window(t, 1.6, 1.95, 2.0, 2.5), window(t, 2.9, 3.3, 3.4, 4.3))
    pull = window(t, 0.05, 0.3, 0.34, 0.42) + window(t, 1.25, 1.5, 1.54, 1.62) + window(t, 2.45, 2.8, 2.85, 2.95)
    got = bump(1.32, 0.07)(t) + bump(2.52, 0.07)(t) + bump(4.32, 0.08)(t)
    brew.frames(p, -0.3 * pull + 0.35 * sum(throw) - 0.2 * got, 34 * throw[0] - 34 * throw[1] + 70 * throw[2])
    scl(p, "core", *[1 - 0.25 * pull + 0.3 * sum(throw) + 0.5 * got] * 3)
    u = (sst(0.4, 1.3, t), sst(1.6, 2.5, t), sst(2.9, 4.3, t))
    for k, sp in enumerate(vm.SPARKS):
        far = throw[k] * (1.6 if k < 2 else 0) + (1.4 + 0.3 * k) * throw[2]
        scl(p, sp, 1 + far, 1 + far, 1 + far)
        rot(p, sp, 0, 360 * (u[k] if k < 2 else 0) + 360 * u[2], 18 * throw[2] * (k - 1))
    pos(p, "root", 1.4 * (throw[0] - throw[1]), 1.2 * got + 1.0 * throw[2], 0)
    rot(p, "trail", 34 * throw[2], 0, 30 * (throw[1] - throw[0]))
    return p


def mote_top(t):
    """It sets itself spinning like a top, faster, until its frames stand out flat and it is a ring with a light in it; slows, tips, tips further,
    goes round on its edge, and falls over; and rights itself."""
    p = {}
    u = 3 * sst(0.2, 2.6, t) + 1 * (sst(2.4, 3.7, t))
    w = window(t, 0.5, 1.3, 2.0, 2.8)
    tip = sst(2.2, 3.5, t) * (1 - sst(4.0, 4.5, t))
    a = TAU * (t - 2.2) / 0.62
    brew.frames(p, 0.55 * w, 0)
    rot(p, "lattice", 76 * w, 0, 0)
    rot(p, "lattice_inner", 0, 0, 80 * w)
    rot(p, "root", 48 * tip * math.cos(a) * (1 - ss(3.4, 3.7, t)) + 70 * tip * ss(3.4, 3.7, t), 360 * u, 48 * tip * math.sin(a) * (1 - ss(3.4, 3.7, t)))
    pos(p, "root", 0, 1.8 * w - 2.2 * tip, 0)
    scl(p, "core", *[1 + 0.4 * w - 0.3 * tip] * 3)
    brew.sparks(p, 0.8 * w - 0.2 * tip, 0.5 * w, 0)
    rot(p, "trail", 60 * w, 0, 0)
    return p


def mote_echo(t):
    """By something that shines: it beats once; waits; comes nearer to hear; beats twice, softer; opens one frame to it; and draws off, dim,
    and beats once more from there, to itself."""
    p = {}
    beats = sum(a * window(t, c, c + 0.08, c + 0.14, c + 0.45) for c, a in ((0.3, 1.0), (1.7, 0.6), (2.05, 0.7), (3.9, 0.45)))
    near = window(t, 0.8, 1.4, 2.6, 3.3)
    op = window(t, 2.3, 2.7, 2.95, 3.4)
    dim = window(t, 3.2, 3.6, 4.2, 4.6)
    pos(p, "root", 0, 0.7 * beats, -3.4 * near)
    brew.frames(p, 0.42 * beats + 0.15 * op, 24 * near)
    rot(p, "lattice", 0, 80 * op, 0)
    scl(p, "core", *[1 + 0.8 * beats - 0.35 * dim + 0.12 * near] * 3)
    brew.sparks(p, 0.6 * beats - 0.2 * dim, 0.8 * op, 40 * near)
    rot(p, "trail", -30 * near + 24 * beats, 0, 0)
    return p


def mote_doze(t):
    """Its light goes down and it sinks, frames shutting, sparks laid along it; lower; a spark falls off; it lights with a start, looks for it, and
    has it back."""
    p = {}
    low = sst(0.2, 2.4, t) * (1 - snap(t, 2.8, 0.14, 0.0))
    st = window(t, 2.78, 2.88, 3.0, 3.6)
    brew.frames(p, -0.3 * low + 0.6 * st, 60 * st)
    scl(p, "core", *[1 - 0.62 * low + 0.7 * st + 0.10 * math.sin(TAU * t / 1.1) * low] * 3)
    pos(p, "root", 0, -4.2 * low + 1.3 * st, 0)
    fall = sst(2.35, 2.8, t) * (1 - sst(3.6, 4.1, t))
    for k, sp in enumerate(vm.SPARKS):
        c = 1 - 0.42 * low + 0.6 * st
        scl(p, sp, c, c, c)
        pos(p, sp, 0, -(1.0 * low) - (6.5 * fall if k == 0 else 0), 0)
        rot(p, sp, 0, 90 * st, 0)
    rot(p, "lattice", 0, 0, 26 * look(t, 2.95, 3.15, 3.45, 3.75))
    rot(p, "trail", -30 * low + 50 * st, 0, 16 * math.sin(TAU * t / 1.6) * low)
    return p


def void_mote():
    m = Moments("void_mote", "drift")
    write("void_mote", {n: unwind(m.once(L, fn, fps=30, ease=0.12)) for n, L, fn in (
        ("spark_play", 4.9, mote_juggle), ("top_play", 4.7, mote_top), ("beat_listen", 4.8, mote_echo), ("ember_wake", 4.4, mote_doze))})


# ================================================================ the Lith
def lith_roll(m):
    def f(t):
        """It stretches: one side of it goes down, and down, till the island stands on edge and all its lights show in the cracks; every loose
        stone hangs off it; it holds that, creaking; and rolls back through level, past it, and the stones come home."""
        p = {}
        pre = window(t, 0.0, 1.0, 1.2, 2.0)
        a = lambda u: sst(1.0, 3.8, u) * (1 - sst(5.0, 7.8, u))
        over = ring(t, 7.4, 1, 0.42, 0.9) * (1 - ss(8.6, 9.8, t))
        creak = wag(t, 0.16, 4.0, 4.2, 4.8, 5.1)
        rot(p, "body", 6 * a(t), 9 * a(t), 7 * pre - 47 * a(t) + 5 * over + 0.5 * creak)
        pos(p, "body", 5 * a(t), 3 * pre + 6 * a(t), 0)
        lith_rest(p, m, lambda u: a(u) - 0.3 * window(u, 0.0, 1.0, 1.2, 2.0), t, 9, -8, 0.5)
        lith_rest(p, m, lambda u: ring(u, 7.4, 1, 0.42, 0.9) * (1 - ss(8.4, 9.4, u)), t, 3, 4, 0.5)
        lith_glow(p, 1.5 * window(t, 2.0, 3.8, 5.0, 6.8))
        return p
    return f


def lith_wind(m):
    def f(t):
        """It stops and tastes the air: the brow comes up, very slowly, over to one side; stays; the stones along its rim lift one after another
        from there round to the back as if something went by under them; over to the other side; and it has it, and settles lower than before."""
        p = {}
        up = lambda u: sst(0.5, 2.2, u) * (1 - sst(7.0, 8.8, u))
        x = look(t, 0.8, 2.6, 5.6, 8.6)
        rot(p, "body", -17 * up(t) + 7 * window(t, 7.4, 8.4, 8.8, 9.7), 20 * x, 10 * x)
        pos(p, "body", 0, 5 * up(t) - 4 * window(t, 7.4, 8.4, 8.8, 9.7), 0)
        for i, (cx, cz) in LITH_RIM.items():
            d = (math.atan2(cx, -cz) / TAU) % 1.0
            v = bump(2.8 + 1.8 * d, 0.4)(t)
            r = math.hypot(cx, cz)
            pos(p, f"chunk_{i}", 4 * cx / r * v, 9 * v, 4 * cz / r * v)
            rot(p, f"chunk_{i}", 17 * cz / r * v, 13 * v, -17 * cx / r * v)
        lith_rest(p, m, up, t, 1, -4, 0.6)
        lith_glow(p, 0.6 * up(t) + 1.0 * bump(3.7, 0.9)(t))
        return p
    return f


def lith_dust(m):
    def f(t):
        """It has had enough of what lies on it: draws itself down and together, and shakes: a rumble at first, then all of it, stones and all; stops; one
        more short one, that throws the last off; and it stands higher in the air by what it has lost."""
        p = {}
        low = window(t, 0.3, 1.4, 1.7, 2.3)
        s = lambda u: window(u, 1.6, 2.4, 3.6, 4.3) + 0.8 * window(u, 5.2, 5.5, 5.9, 6.5)
        high = window(t, 4.0, 5.0, 5.2, 5.5) * 0.5 + window(t, 5.8, 6.6, 7.0, 8.6)
        rot(p, "body", 1.6 * math.sin(TAU * t / 0.31) * s(t) + 5 * low, 4.5 * math.sin(TAU * t / 0.42) * s(t), 3.4 * math.sin(TAU * t / 0.42 + 1) * s(t))
        pos(p, "body", 0, -5 * low + 5 * high, 0)
        for i, (cx, cz) in LITH_RIM.items():
            q = t - 0.07 * (i * 3 % 7)
            v = s(q)
            r = math.hypot(cx, cz)
            pos(p, f"chunk_{i}", cx / r * (-3 * low + 6 * v), 3 * v * (1 + math.sin(TAU * q / 0.42 + i)), cz / r * (-3 * low + 6 * v))
            rot(p, f"chunk_{i}", 9 * math.sin(TAU * q / 0.42) * v, 9 * math.sin(TAU * q / 0.36) * v, 0)
        lith_rest(p, m, lambda u: math.sin(TAU * u / 0.84) * s(u), t, 0, 0, 0.3)
        lith_glow(p, -0.5 * low + 1.2 * s(t) + 0.6 * high)
        return p
    return f


def lith():
    m = Moments("lith", "swim")
    write("lith", {n: m.once(L, fn, fps=20, ease=0.15) for n, L, fn in (("edge_stretch", 9.9, lith_roll(m)), ("wind_taste", 9.9, lith_wind(m)), ("dust_shake", 8.8, lith_dust(m)))})


MODELS = {"tear_frog": tear_frog, "tear_cube": tear_cube, "puffwisp": puffwisp, "void_mote": void_mote, "lith": lith,
          "tideray": fishes("tideray", "glide", ("stone_rub", 5.0, ride_scrape), ("over_loop", 3.0, ride_loop), ("bottom_sift", 5.0, ride_sift), ("current_wake", 5.6, ride_doze),
                            ("tail_play", 4.1, ride_tail), ("glide_ruffle", 3.6, ride_ruffle), ("glide_flick", 3.0, ride_flick), ("lead_flick", 3.0, ride_lead), ("nip_play", 2.9, ride_nip)),
          "bellfish": fishes("bellfish", "glide", ("bubble_pick", 3.7, bell_bubble), ("stone_rub", 3.9, bell_scour), ("cork_wake", 5.0, bell_float), ("bottom_sift", 4.6, bell_sift),
                             ("over_play", 2.9, bell_loop), ("glide_yawn", 2.6, bell_yawn), ("glide_shake", 2.5, bell_shake), ("lead_flick", 2.9, bell_lead), ("nip_play", 2.9, bell_nip)),
          "deepwisp": fishes("deepwisp", "sink", ("stem_comb", 5.4, wisp_comb), ("over_unfurl", 5.9, wisp_over), ("knot_shake", 5.2, wisp_knot), ("bubble_stir", 4.9, wisp_cup),
                             ("sink_ripple", 3.9, wisp_ripple), ("sink_stretch", 4.1, wisp_stretch), ("beat_first", 3.4, wisp_lead), ("beat_after", 3.8, wisp_answer)),
          "reedlance": fishes("reedlance", "glide", ("bottom_poke", 4.7, reed_poke), ("ring_play", 4.1, reed_ring), ("stem_rub", 4.4, reed_rub), ("adrift_wake", 5.4, reed_doze),
                              ("screw_play", 2.8, reed_corkscrew), ("glide_scratch", 2.8, reed_scratch), ("glide_snap", 2.5, reed_snap), ("lead_flick", 2.9, reed_lead), ("nip_play", 2.9, reed_nip)),
          "moonfish": fishes("moonfish", "glide", ("rock_bump", 4.6, moon_bump), ("slack_wake", 4.9, moon_doze), ("mote_taste", 3.9, moon_catch), ("over_play", 3.0, moon_loop),
                             ("glide_yawn", 2.6, moon_yawn), ("glide_shake", 1.9, moon_shake), ("lead_flick", 2.9, moon_lead), ("nip_play", 2.9, moon_nip)),
          "skylance": fishes("skylance", "glide", ("bill_polish", 4.1, lance_strop), ("mote_joust", 4.3, lance_joust), ("screw_play", 2.5, lance_screw), ("wind_wake", 5.1, lance_doze),
                             ("glide_stretch", 2.5, lance_stretch), ("glide_flick", 2.3, lance_flick), ("lead_flick", 2.8, lance_lead), ("cross_play", 2.6, lance_cross)),
          "skyray": fishes("skyray", "glide", ("over_loop", 3.4, ray_loop), ("cliff_rub", 3.8, ray_brush), ("wind_stretch", 3.7, ray_stall), ("wing_preen", 4.2, ray_preen), ("thermal_wake", 4.7, ray_doze),
                           ("glide_stretch", 2.5, ray_stretch), ("glide_twitch", 2.4, ray_flick), ("lead_flick", 3.0, ray_lead), ("nip_play", 2.9, ray_nip)),
          "gloamfish": fishes("gloamfish", "glide", ("lamp_bite", 4.0, gloam_bait), ("rock_peek", 4.6, gloam_search), ("nod_wake", 4.8, gloam_doze), ("whirl_play", 3.3, gloam_whirl),
                              ("glide_shake", 2.7, gloam_shake), ("glide_polish", 3.8, gloam_polish), ("lead_lamp", 3.0, gloam_lead), ("nip_play", 3.0, gloam_nip))}

if __name__ == "__main__":
    for name in sys.argv[1:] or MODELS:
        MODELS[name]()
