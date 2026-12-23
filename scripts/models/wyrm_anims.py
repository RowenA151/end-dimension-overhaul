#!/usr/bin/env python3
"""The Wyrm's clips (serpent_stage.py writes the ones it shares with the Elder Wyrm; what the spine does as it swims is
anim/motion/SerpentMotion's).

Who it is: small for a dragon, quick, unhurried until somebody is not. It dawdles with its legs trailing, tastes the air, bites
at motes, scratches behind a horn with a hind foot like a cat; crowded it puffs up and blows; struck, every scale on it stands,
and it draws its neck back into an S before it goes for you.

Usage (repo root): python3 scripts/models/wyrm_anims.py   (after wyrm.py)
"""
import math

from dragon_stage import Pose, bump, clamp, ease, keys, ring, strike, wave
from serpent_stage import LEGS, SIDES, Serpent

st = Serpent("wyrm", links=14, link=5.0, high=8.0, front=-9.0, necks=2, rest_neck=12)
N = st.n
NONE = Pose()


# ---------------------------------------------------------------- in the air
def hover(p, t, u):
    """Hanging there: its legs tread the air, its throat fills and empties, now and then it tastes what comes by."""
    b = 0.5 - 0.5 * math.cos(math.tau * u * 2)
    st.tuck(p, 0.34, 15, u * 2)
    st.whiskers(p, u, 11, 2)
    st.frills(p, 7 * wave(u * 2, 0.2))
    p.rot("jaw", 3 * b).scale("throat", 1, 1 + 0.16 * b, 1).rot("beard", 7 * wave(u * 2, 0.3), 5 * wave(u))
    p.pos("root", 0, 0.7 * wave(u), 0)
    p.rot("neck_1", -7 + 2.5 * wave(u * 2, 0.1)).rot("head", 6 - 2 * wave(u * 2, 0.25), 0, 2.5 * wave(u))
    st.crests(p, 4 * b)
    st.taste(p, t, 1.3, 1.95)
    p.both("tail_fan", 0, 8 * wave(u * 2, 0.4), 7 * wave(u * 2, 0.6))


def swim(p, t, u):
    """Under way: legs folded flat, everything loose streaming back."""
    st.tuck(p, 1.04, 2.5, u)
    st.whiskers(p, u, 8, 1, back=36, lift=-3)
    st.frills(p, -16 + 3 * wave(u))
    p.rot("jaw", 1.5 + wave(u)).rot("beard", 18 + 6 * wave(u, 0.2))
    p.rot("neck_1", 4).rot("neck_2", 3).rot("head", -6)
    st.crests(p, -6 + 3 * wave(u, 0.3))
    p.both("tail_fan", 0, -6 + 7 * wave(u, 0.4), 9 * wave(u, 0.6))


def hunt(p, t, u):
    """After somebody: head low and still, jaw ajar and trembling, frills out."""
    st.tuck(p, 0.86, 8, u)
    st.whiskers(p, u, 10, 1, back=24, lift=8)
    st.frills(p, 24 + 5 * wave(u * 2))
    p.rot("jaw", 9 + 3 * wave(u * 3)).rot("lip", -12)
    p.rot("neck_1", 13).rot("neck_2", 5).rot("head", -12 + 1.5 * wave(u))
    st.crests(p, 26 + 4 * wave(u * 2))
    p.scale_both("eye", 1, 0.8, 1)
    p.both("tail_fan", 0, 10 * wave(u, 0.3), 12 * wave(u, 0.5))


def fall(p, t, u):
    """The breath that held it up is gone: it tumbles, clawing at nothing."""
    line = [(0, 0, 0)]
    p.rot("root", 16 + 10 * wave(u), 0, 26 * wave(u, 0.2))
    for i in range(1, N + 1):
        p.rot("body_%d" % i, 5 + 6 * wave(u, i * 0.07), 7 * wave(u, i * 0.09 + 0.2))
    p.rot("neck_1", -24 + 8 * wave(u, 0.1)).rot("neck_2", -10).rot("head", -8 + 10 * wave(u, 0.3), 10 * wave(u))
    p.rot("jaw", 24 + 6 * wave(u * 2))
    st.tuck(p, 0.1, 34, u * 2)
    st.whiskers(p, u, 16, 2, lift=26)
    st.frills(p, 30)
    st.crests(p, 26 + 8 * wave(u * 2))
    st.scales(p, 18)
    st.fins(p, -26)


# ---------------------------------------------------------------- what it does of its own accord
def look_around(p, t, u):
    k = bump(0, 0.4, 2.7, 3.3, t)
    a = 44 * keys(t, (0.2, 0), (0.8, 1), (1.35, 0.92), (2.0, -1), (2.6, -0.9), (3.2, 0))
    p.rot("neck_1", -8 * k, 0.28 * a).rot("neck_2", -3 * k, 0.28 * a).rot("head", 5 * k, 0.5 * a, 0.2 * a)
    st.frills(p, 18 * bump(0.6, 0.8, 1.2, 1.5, t) + 18 * bump(1.85, 2.05, 2.4, 2.8, t))
    st.taste(p, t, 1.0, 2.2)
    p.scale_both("eye", 1, 1 - 0.88 * bump(1.5, 1.56, 1.6, 1.7, t), 1)
    for i in range(1, 5):
        p.rot("body_%d" % i, 0, -0.07 * a)


def stretch(p, t, u):
    """Long and longer, from the nose to the fan, legs spread, a yawn at the end of it and a shiver."""
    k = bump(0, 0.9, 1.7, 2.6, t)
    q = k ** 4 * math.sin(math.tau * 6.5 * t)
    p.rot("neck_1", -20 * k).rot("neck_2", -8 * k).rot("head", -12 * k, 0, 3 * q)
    p.rot("jaw", 36 * bump(0.6, 1.15, 1.6, 2.1, t)).pos("tongue", 0, 0, -3 * bump(0.8, 1.2, 1.5, 2.0, t)).rot("tongue", -16 * bump(0.8, 1.2, 1.5, 2.0, t))
    st.lids(p, bump(0.5, 1.0, 1.7, 2.1, t))
    for i in range(1, N + 1):
        x = bump(0.05 * i, 0.8 + 0.05 * i, 1.4 + 0.04 * i, 2.1 + 0.04 * i, t)
        p.rot("body_%d" % i, (-3.4 if i < 5 else 2.2) * x, 1.6 * q).rot("spine_%d" % i, 14 * x)
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=(-64 if kind == "foreleg" else 34) * k, z=-22 * k).side(kind + "_low", sx, x=20 * k).side(kind + "_foot", sx, x=(-30 if kind == "foreleg" else 30) * k + 4 * q)
    st.frills(p, 26 * k + 5 * q)
    st.crests(p, 26 * k)
    st.fins(p, -20 * k + 5 * q)


def preen(p, t, u):
    """Round to its own flank, nibbling down a row of scales that lift one after the other."""
    k = bump(0, 0.6, 2.7, 3.4, t)
    q = max(0, math.sin(math.tau * 3.1 * t)) * bump(0.6, 0.8, 2.5, 2.7, t)
    p.rot("neck_1", 10 * k, 78 * k).rot("neck_2", 6 * k, 62 * k, 10 * k).rot("head", 16 * k + 5 * q, 34 * k - 10 * k * keys(t, (0.6, 0), (2.6, 1)), 14 * k)
    p.rot("jaw", 14 * q)
    for i in range(1, 5):
        p.rot("body_%d" % i, 0, -13 * k)
    for i in range(1, 9):
        x = bump(0.45 + 0.22 * i, 0.6 + 0.22 * i, 0.75 + 0.22 * i, 1.0 + 0.22 * i, t)
        p.rot("spine_%d" % i, 34 * x)
    st.lids(p, 0.55 * k)
    st.frills(p, -14 * k)
    st.whiskers(p, t, 3 * k, back=20 * k)


def scratch(p, t, u):
    """A hind foot brought all the way up behind its horn."""
    k = bump(0, 0.5, 2.0, 2.6, t)
    q = math.sin(math.tau * 5.5 * t) * bump(0.45, 0.6, 1.9, 2.05, t)
    for i in range(1, 9):
        p.rot("body_%d" % i, -1.5 * k, -17 * k)
    p.rot("neck_1", 8 * k, 26 * k).rot("neck_2", 4 * k, 20 * k).rot("head", 12 * k, 16 * k, 26 * k + 4 * q)
    p.side("hindleg", -1, x=-112 * k + 16 * q, z=20 * k).side("hindleg_low", -1, x=20 * k - 20 * q).side("hindleg_foot", -1, x=-30 * k - 16 * q)
    st.lids(p, 0.8 * k)
    p.rot("jaw", 5 * k + 3 * q)
    p.side("frill", -1, y=16 * k + 8 * q)


def shake(p, t, u):
    for i in range(0, N + 1):
        d = t - 0.12 - 0.05 * i
        q = math.sin(math.tau * 4.6 * d) * bump(0, 0.2, 0.55, 1.0, d)
        if i == 0:
            p.rot("neck_1", 0, 0, 14 * q).rot("head", 0, 9 * q, 22 * q)
        else:
            p.rot("body_%d" % i, 0, 2.5 * q, 7 * q).rot("spine_%d" % i, 24 * abs(q))
            if i < N:
                st_f = 20 * q
                if "fin_left_%d" % i in st.rig.bones:
                    p.rot("fin_left_%d" % i, 0, 0, st_f).rot("fin_right_%d" % i, 0, 0, st_f)
    k = bump(0.05, 0.25, 0.8, 1.2, t)
    st.lids(p, k)
    st.frills(p, 22 * k + 10 * math.sin(math.tau * 4.6 * t) * k)
    p.rot("jaw", 6 * k)


def tail_flick(p, t, u):
    for i in range(6, N + 1):
        a = 0.028 * (i - 6)
        p.rot("body_%d" % i, 0, 11 * (strike(a, 0.22 + a, 0.6 + a, t) - 0.8 * strike(0.3 + a, 0.5 + a, 0.95 + a, t)))
    p.rot("tail_tip", 0, 34 * (strike(0.24, 0.45, 0.8, t) - 0.8 * strike(0.54, 0.75, 1.2, t)))
    p.both("tail_fan", 0, 22 * bump(0.2, 0.4, 0.8, 1.2, t))
    p.rot("head", 0, 10 * bump(0, 0.3, 0.7, 1.2, t))


def snap(p, t, u):
    """Something small goes by: it follows it with its eyes and nose, and shuts its jaws on it."""
    k = bump(0, 0.4, 1.15, 1.9, t)
    s = strike(0.95, 1.12, 1.6, t, 0.1)
    a = 26 * keys(t, (0, 0), (0.3, -0.6), (0.9, 1), (1.4, 0.7), (1.9, 0))
    p.rot("neck_1", -16 * k + 30 * s, 0.4 * a).rot("neck_2", -8 * k + 14 * s, 0.4 * a).rot("head", 10 * k - 26 * s, 0.5 * a)
    p.pos("neck_1", 0, 0, 1.6 * k * (1 - ease(0.9, 1.1, t)) - 2.0 * s)
    p.rot("jaw", 34 * ease(0.82, 1.04, t) * (1 - ease(1.08, 1.16, t)) + 7 * bump(1.3, 1.36, 1.4, 1.48, t) + 6 * bump(1.52, 1.58, 1.62, 1.7, t))
    st.frills(p, -16 * k + 20 * s)
    st.whiskers(p, t, 3 * k, back=22 * k)


def spiral_yawn(p, t, u):
    k = bump(0, 0.6, 1.2, 1.9, t)
    p.rot("jaw", 40 * k).rot("head", -18 * k, 0, 9 * k).rot("neck_1", -10 * k)
    p.pos("tongue", 0, 0, -3.4 * k).rot("tongue", -20 * k)
    st.lids(p, 1.1 * k)
    st.frills(p, -10 * k + 24 * bump(1.2, 1.4, 1.6, 1.9, t))
    p.scale("throat", 1, 1 + 0.35 * k, 1)


# ---------------------------------------------------------------- what others make it do
def anger(p, t, u):
    """Struck: it stops, puffs itself up from the head back until every scale on it stands, and hisses."""
    k = bump(0, 0.22, 0.95, 1.4, t)
    q = math.sin(math.tau * 11 * t) * bump(0.2, 0.35, 0.95, 1.2, t)
    p.rot("neck_1", -30 * k).rot("neck_2", -6 * k).rot("head", 22 * k, 0, 2 * q).rot("jaw", 30 * bump(0.1, 0.3, 0.95, 1.3, t) + 2 * q)
    p.rot("lip", -14 * k).pos("tongue", 0, 0, -2 * k).rot("tongue", 8 * q)
    st.frills(p, 44 * k + 5 * q)
    st.crests(p, 40 * k + 3 * q)
    st.whiskers(p, t * 3, 4 * k, back=-14 * k, lift=16 * k)
    for i in range(1, N + 1):
        x = bump(0.03 * i, 0.25 + 0.03 * i, 1.0, 1.4, t)
        p.rot("spine_%d" % i, 38 * x + 3 * q)
        p.scale("body_%d" % i, 1 + (0.05 * x if i == 1 else 0), 1 + (0.05 * x if i == 1 else 0), 1)
    st.fins(p, -24 * k + 5 * q)
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=-24 * k, z=-20 * k).side(kind + "_foot", sx, x=-20 * k)
    p.scale("throat", 1 + 0.2 * k, 1 + 0.45 * k, 1)


def rear(p, t, u):
    """Its neck drawn back into an S, jaws opening on the breath it takes, shivering with it. Held for as long as it aims."""
    q, swell = wave(u * 7), 0.5 + 0.5 * wave(u)
    p.rot("neck_1", -58 - 2 * swell).pos("neck_1", 0, 1.2, 2.6 + 0.4 * swell).rot("neck_2", 14).rot("head", 42 + 2 * swell, 0, 1.2 * q)
    for i, a in enumerate((9, 9, 5, 1, -4, -6, -6, -4)):
        p.rot("body_%d" % (i + 1), -a)
    p.rot("jaw", 38 + 3 * swell + 1.2 * q).rot("lip", -16)
    p.scale("throat", 1.3 + 0.08 * swell, 1.5 + 0.2 * swell, 1)
    st.frills(p, 40 + 3 * q)
    st.crests(p, 30 + 2 * q)
    for kind, sx, ph in LEGS:
        if kind == "foreleg":
            p.side(kind, sx, x=-60 + 3 * wave(u, ph), z=-24).side(kind + "_low", sx, x=-20).side(kind + "_foot", sx, x=-34 + 3 * wave(u * 7, ph))
    st.whiskers(p, u, 3, back=-20, lift=10)


def lunge(p, t, u):
    """Let go: the S goes straight, jaws wide and claws out ahead of it, and stays so for as long as the dive lasts: bite or reel ends it."""
    s = bump(0, 0.14, 1.25, 1.6, t)
    q = math.sin(math.tau * 9 * t) * s
    p.rot("neck_1", 14 * s).rot("neck_2", 6 * s).rot("head", -30 * s, 0, 1.5 * q).pos("neck_1", 0, 0, -3.4 * s).pos("head", 0, 0, -1.8 * s)
    p.rot("jaw", 50 * s + 2 * q).rot("lip", -16 * s).rot("tongue", -10 * s + 5 * q)
    st.frills(p, -38 * s + 4 * q)
    st.crests(p, -16 * s)
    st.whiskers(p, t, 0, back=38 * s)
    for i in range(1, N + 1):
        p.rot("body_%d" % i, 0, 6 * strike(0.02 * i, 0.12 + 0.025 * i, 0.5 + 0.03 * i, t) * (1 if i % 6 < 3 else -1))
    for kind, sx, _ in LEGS:
        if kind == "foreleg":
            p.side(kind, sx, x=-52 * s, z=-26 * s).side(kind + "_low", sx, x=-6 * s).side(kind + "_foot", sx, x=30 * s + 6 * q)
        else:
            p.side(kind, sx, x=52 * s).side(kind + "_low", sx, x=16 * s).side(kind + "_foot", sx, x=30 * s)


def bite(p, t, u):
    """It has you: the jaws clap shut, the stop runs back down it link by link, it worries what it holds from side to side and flings it off."""
    out = 1 - ease(0.8, 1.2, t)
    clap = 1 - ease(0, 0.07, t)
    w = math.sin(math.tau * 3.4 * (t - 0.12)) * bump(0.12, 0.24, 0.62, 0.86, t)
    fling = bump(0.7, 0.86, 0.94, 1.25, t)
    held = ease(0, 0.08, t) * (1 - ease(0.74, 0.86, t))
    p.pos("neck_1", 0, 0, -3.4 * clap + 2.2 * held).pos("head", 0, 0, -1.8 * clap)
    p.rot("neck_1", 14 * clap + 10 * held - 26 * fling, 15 * w).rot("neck_2", 6 * clap + 6 * held - 8 * fling, 13 * w).rot("head", -30 * clap + 8 * held - 16 * fling, 30 * w, -26 * w)
    p.rot("jaw", 50 * clap + 9 * held + 30 * bump(0.76, 0.86, 0.92, 1.1, t)).rot("lip", -16 * out * (1 - fling))
    st.lids(p, 0.7 * held)
    st.frills(p, 40 * held + 14 * abs(w) - 20 * fling)
    st.crests(p, 26 * held)
    st.whiskers(p, t, 0, back=38 * clap - 24 * held)
    for i in range(1, N + 1):
        # the front has stopped and the rest still comes: it bunches up, then the shaking runs back down it
        x = bump(0.02 * i, 0.09 + 0.02 * i, 0.12 + 0.02 * i, 0.42 + 0.02 * i, t)
        d = t - 0.03 * i
        y = math.sin(math.tau * 3.4 * (d - 0.12)) * bump(0.12, 0.24, 0.5, 0.78, d)
        p.rot("body_%d" % i, (9 if i % 4 < 2 else -9) * x, -(9 - 0.35 * i) * y, 5 * y).rot("spine_%d" % i, 26 * x)
    for kind, sx, _ in LEGS:
        if kind == "foreleg":
            p.side(kind, sx, x=-52 * clap - 44 * held + 14 * w * sx, z=-26 * clap + 8 * held).side(kind + "_low", sx, x=-6 * clap - 10 * held).side(kind + "_foot", sx, x=30 * clap + 48 * held)
        else:
            p.side(kind, sx, x=52 * clap - 26 * held).side(kind + "_low", sx, x=16 * clap).side(kind + "_foot", sx, x=30 * clap - 20 * held)
    p.both("tail_fan", 0, 0, 24 * bump(0.3, 0.45, 0.6, 1.0, t))


def reel(p, t, u):
    """It bit on nothing: its head swings about, its eyes don't agree, its tongue hangs out."""
    k = bump(0, 0.2, 1.0, 1.6, t)
    p.rot("neck_1", 12 * k + 8 * k * wave(t, 0.1), 16 * k * wave(t * 0.95)).rot("neck_2", 6 * k, 10 * k * wave(t * 0.95, 0.12)).rot("head", 10 * k, 18 * k * wave(t * 0.95, 0.2), 20 * k * wave(t * 0.95, 0.1))
    p.rot("jaw", 14 * k).pos("tongue", 0, 0, -3.6 * k).rot("tongue", 18 * k, 14 * k * wave(t * 1.6))
    p.scale("eye_left", 1, 1 - 0.7 * k, 1).scale("eye_right", 1, 1 - 0.2 * k, 1)
    st.frills(p, -20 * k)
    st.crests(p, -8 * k)
    for i in range(1, N + 1):
        p.rot("body_%d" % i, 1.2 * k if i < 6 else -0.6 * k, 6 * k * wave(t * 0.95, 0.06 * i + 0.3))
    for kind, sx, ph in LEGS:
        p.side(kind, sx, x=-30 * k + 14 * k * wave(t * 1.3, ph))


def burst(p, t, u):
    """Crowded: it draws in, swells, and blows it all at whoever is there."""
    a, s = bump(0, 0.14, 0.18, 0.32, t), strike(0.12, 0.26, 1.0, t, 0.1)
    p.rot("neck_1", -26 * a + 20 * s).rot("neck_2", -10 * a + 6 * s).rot("head", 14 * a - 14 * s).rot("jaw", 44 * bump(0.12, 0.24, 0.7, 1.05, t))
    p.scale("throat", 1 + 0.4 * a, 1 + 0.9 * a, 1)
    st.frills(p, 46 * bump(0.1, 0.24, 0.6, 1.1, t))
    st.crests(p, 34 * bump(0.1, 0.24, 0.6, 1.1, t))
    for i in range(1, N + 1):
        p.rot("spine_%d" % i, 34 * strike(0.1 + 0.02 * i, 0.26 + 0.025 * i, 0.85 + 0.03 * i, t, 0.1)).rot("body_%d" % i, 0, 5 * strike(0.14 + 0.02 * i, 0.3 + 0.025 * i, 0.9 + 0.03 * i, t) * (-1) ** (i // 3))
    st.fins(p, -26 * s)
    st.lids(p, 0.7 * s)
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=-34 * s, z=-16 * s)


def shed(p, t, u):
    """A wriggle down its length, back scales up, until the loose one comes away; then it looks after it."""
    for i in range(1, N + 1):
        x = bump(0.04 * i, 0.3 + 0.04 * i, 0.8 + 0.04 * i, 1.2 + 0.04 * i, t)
        p.rot("body_%d" % i, 0, 8 * x * math.sin(math.tau * (1.9 * t - 0.11 * i)), 5 * x * math.sin(math.tau * (1.9 * t - 0.11 * i + 0.2)))
        p.rot("spine_%d" % i, 30 * x)
    k = bump(1.2, 1.6, 2.0, 2.6, t)
    p.rot("neck_1", 16 * k, 20 * k).rot("neck_2", 8 * k, 12 * k).rot("head", 14 * k, 14 * k, 12 * k)
    st.lids(p, 0.8 * bump(0.2, 0.4, 0.9, 1.2, t))
    st.frills(p, 14 * k)


HABITS = dict(look_around=(3.3, look_around), stretch=(2.7, stretch), preen=(3.4, preen), scratch=(2.6, scratch), shake=(1.7, shake), tail_flick=(1.4, tail_flick), snap=(1.9, snap),
              yawn=(1.9, spiral_yawn), anger=(1.4, anger), lunge=(1.6, lunge), bite=(1.3, bite), reel=(1.6, reel), burst=(1.2, burst), shed=(2.7, shed))


def main():
    st.clip("hover", 4.4, hover, loop=True)
    st.clip("swim", 1.5, swim, loop=True)
    st.clip("hunt", 0.9, hunt, loop=True)
    st.clip("fall", 1.5, fall, loop=True)
    st.clip("rear", 1.2, rear, loop=True, over=NONE)
    for name, (length, fn) in HABITS.items():
        st.clip(name, length, fn, over=NONE)
    # its neck goes on round the coil, and its head lies on its own back
    st.common(floor=3.9, bend=41, layer=6.2, turns_up=1.05, neck=[(-44, -6, 0), (-88, 2, 0), (-122, 10, -14)], size=1.0)
    st.write()


if __name__ == "__main__":
    main()
