#!/usr/bin/env python3
"""The Veilwing's clips (model: veilwing.py). It has the Eyrie Sovereign's joints, so many of its moves start from that
dragon's (eyrie_sovereign_anims.py), told in its own way. It lives on the wing and hardly works at it: slow shallow beats
that run out along the arm and flick the springy tips, long glides in which only the tips, the hind wings and the tail
ribbons answer the air. On the ground it is a heron, not a lion: upright, still, the neck folded in an S, the head level;
then one quick, exact move. Its crest and the plumes of its nape say what it feels; the crest falls back when it is easy
and stands when it is not.

Usage (repo root): python3 scripts/models/veilwing.py && python3 scripts/models/veilwing_anims.py
"""
import math

import eyrie_sovereign_anims as E
from dragon_stage import Pose, Stage, bump, cycle, ease, keys, wave
from eyrie_sovereign_anims import FORE, HIND, LEGS, SIDES, breathe, face, frills, grip, neck, shift, tucked

RUFF = ["ruff_3", "ruff_2", "ruff_1"]
E.FINGERS = FINGERS = (("wing_tip", 3), ("finger_2", 13), ("finger_3", 29), ("finger_4", 58))
folded_, tail_, beat_ = E.folded, E.tail, E.beat


def spines(p, k, spread=0.0):
    """Its crest and the plumes of its nape: 1 on end, -1 flat."""
    at = k if callable(k) else lambda i: k
    for i, n in enumerate(RUFF):
        p.rot(n, (22 if at(i) > 0 else 7) * at(i + 1))
    p.rot("crest_1", 15 * at(0)).rot("crest_2", 11 * at(1)).rot("crest_3", 9 * at(2))
    return p


def vanes(p, shut=0.0, up=0.0, tip=0.0, twist=0.0):
    """The hind wings: shut 1 lies them back along the tail."""
    p.both("vane", twist, -54 * shut, -up + 6 * shut)
    p.both("vane_tip", twist * 0.6, -13 * shut, -tip)
    return p


def ribbons(p, x=0.0, y=0.0, spread=0.0):
    """Its streamers: x(k), y(k) for the four lengths of each."""
    fx, fy = (f if callable(f) else (lambda k, v=f: v) for f in (x, y))
    p.both("fin", 0, 9 * spread, 0)
    for k in range(4):
        for sx, s in SIDES:
            p.rot("streamer_%s_%d" % (s, k + 1), fx(k), fy(k) + 2.5 * spread * sx)
    return p


def stream(p, u, n=1, k=1.0, side=0.6):
    """Ribbons in the wind: a wave running out along them, the two never quite together."""
    for sx, s in SIDES:
        for i in range(4):
            ph = -0.17 * i + (0.11 if sx > 0 else 0)
            p.rot("streamer_%s_%d" % (s, i + 1), (3.5 + 3.2 * i) * k * wave(n * u + ph), (3 + 2.6 * i) * k * side * wave(n * u + ph + 0.3))
    return p


def tail(p, fn):
    """As the Sovereign's, and the streamers go on with what its last link does."""
    tail_(p, fn)
    x, y = fn(7)
    return ribbons(p, lambda k: x * (0.75 - 0.1 * k), lambda k: y * (0.75 - 0.1 * k))


def folded(p, k=1.0, arm=(0.30, -0.30, 0.91), fore=164.0, hand=164.0):
    folded_(p, k, arm, fore, hand)
    p.both("primary", 0, -5 * k, 0)
    return p


def beat(p, u, amp=1.0, fold=1.0, twist=1.0):
    """Its beat: the Sovereign's drawn out along a longer wing, with a last flick in the tip, and the hind wings after it."""
    beat_(p, u, 0.80 * amp, 0.85 * fold, twist)
    p.both("primary", 0, -7 * fold * cycle(u - 0.10, (0.14, -0.1), (0.40, 0), (0.55, 0.4), (0.74, 1), (0.90, 0.75)),
           amp * cycle(u - 0.11, (0.06, 6), (0.24, -24), (0.45, -9), (0.62, 14), (0.80, 24), (0.95, 15)))
    late = cycle(u - 0.2, (0.0, -15), (0.20, -4), (0.42, 11), (0.55, 10), (0.78, -3), (0.92, -13))
    p.both("vane", 3 * wave(u, 0.25), 0, late * amp).both("vane_tip", 0, 0, 0.9 * amp * cycle(u - 0.28, (0.0, -15), (0.20, -4), (0.42, 11), (0.55, 10), (0.78, -3), (0.92, -13)))
    return p


for name, fn in (("spines", spines), ("tail", tail), ("folded", folded), ("beat", beat)):
    setattr(E, name, fn)


# ---------------------------------------------------------------- how it stands and lies
def stand():
    p = Pose()
    folded(p)
    p.rot("body", -7)
    p.rot("chest", -5)
    neck(p, -24, -30, 16, 34, 18)
    tail(p, lambda i: ((4, 0, -2, -1, 1, 3, 4, 3)[i], 0))
    spines(p, -0.7)
    vanes(p, 1)
    ribbons(p, lambda k: (3, 2, 0, -2)[k], 0, -0.5)
    p.pos("root", 0, -1.5, 0)
    p.plant("fore_left", -1.5, 0, 2).plant("fore_right", -1.5, 0, 0).plant("hind_left", -1, 0, -3).plant("hind_right", -1, 0, -1)
    return p


def lying():
    p = E.lying()
    vanes(p, 1)
    for k in range(4):  # its tail comes round it, but the ribbons lie out straight from the end of it
        for _, s in SIDES:
            p.r["streamer_%s_%d" % (s, k + 1)] = [(-15, -8, -3, 0)[k], -5, 0]
    spines(p, -1.1)
    return p


def air():
    p = Pose(E.AIR)
    folded(p, 0)
    neck(p, 5, 3, 1, -3, -6)
    spines(p, -0.8)
    p.both("wing_arm", 0, 4, -3)
    vanes(p, 0)
    p.both("hindleg_upper", 8).both("hindfoot", 10)
    return p


E.STAND = STAND = stand()
E.LYING = LYING = lying()
E.WATCH = WATCH = E.watching()
E.AIR = AIR = air()


# ---------------------------------------------------------------- on a perch
def step(t, *pts):
    """Held, then moved all at once, as a heron moves: (time, value) pairs."""
    v = pts[-1][1]
    for a, b in pts:
        v += (b - v) * ease(a, a + 0.24, t)
    return v


def idle(p, t, u):
    """12 s: still, and level. Slow breaths; the wind in its ribbons and its crest; the head turned, exactly, and held; one
    foot drawn up and set down."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 3 * u)
    w = wave(u)
    look = step(t, (1.2, 0.8), (3.6, 0.25), (5.2, -1), (8.4, -0.4), (10.6, 0))
    cock = step(t, (1.24, 5), (3.6, 0), (5.25, -6), (8.4, 3), (10.6, 0))
    up = bump(6.2, 7.2, 8.6, 9.8, t)
    shift(p, 1.2 * w - 2.0 * up, -0.4 * abs(w) + 0.5 * b, 0.3 * wave(u, 0.2), 0.4 * wave(2 * u, 0.1), 0.7 * wave(u, 0.15), 1.0 * w - 1.0 * up)
    p.rot("hips", 0, -1.0 * wave(u, 0.1), 0.8 * w)
    breathe(p, b, 0.9)
    neck(p, *(0.9 * wave(3 * u, 0.12 + 0.05 * i) for i in range(5)), y=[3 * look, 5 * look, 8 * look, 10 * look, 18 * look], z=[0, 0, 0, 0.3 * cock, cock])
    tail(p, lambda i: (0.7 * wave(2 * u, 0.1 + 0.06 * i), (1.2 + 0.5 * i) * wave(u, 0.1 + 0.07 * i)))
    stream(p, u, 4, 0.35)
    spines(p, lambda i: 0.10 * wave(4 * u, 0.12 * i) + 0.45 * bump(5.2 + 0.05 * i, 5.5 + 0.05 * i, 6.2, 7.6, t))
    p.both("wing_arm", 0, 0, -1.3 * b).both("primary", 0, 1.2 * wave(3 * u, 0.4), 0)
    vanes(p, 0.03 * wave(2 * u), 1.6 * b)
    for sx, s in SIDES:
        p.rot("frill_" + s, 2.5 * wave(3 * u, 0.2 * sx), 2 * wave(2 * u, 0.2 * sx)).rot("barbel_" + s, 4 * wave(3 * u, 0.2 * sx - 0.12), 3 * wave(2 * u, 0.2 * sx - 0.12))
    p.plant("fore_right", 1.5 * up, 6 * up, 1.5 * up, 26 * up)
    for f, a in zip(LEGS, (0.0, 0.5, 0.3, 0.8)):
        grip(p, f, 0.10 + 0.10 * wave(u, a) + 0.7 * up * (f == "fore_right"))


def alert(p, t, u):
    """As tall as it can stand and as thin, one eye on them."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 3 * u)
    shift(p, 0.4 * wave(u), 1.5 + 0.3 * b, 0, -3)
    neck(p, -10, -2, -8, -10, 6, y=[0, 2, 3, 5, 15])
    neck(p, *(0.5 * wave(2 * u, 0.1 * i) for i in range(5)), y=[0.8 * wave(u, 0.05 * i) for i in range(5)])
    breathe(p, b, 0.7)
    spines(p, lambda i: 1.7 + 0.10 * wave(4 * u, 0.06 * i))
    stream(p, u, 3, 0.5)
    tail(p, lambda i: (-1.5, (0.2 * i) * wave(2 * u, 0.06 * i)))
    p.both("wing_arm", 0, 0, -6).both("wing_fore", 0, -8, 0)
    vanes(p, -0.25, 6)
    face(p, 0, 0, 0.6)


def warn(p, t, u):
    """Wings thrown up and half open over its back, crest on end, swaying, the beak clapping."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u)
    q = math.sin(2 * math.pi * 20 * u)
    clap = max(0, math.sin(2 * math.pi * 6 * u)) ** 3 * (0.3 + 0.7 * bump(0.1, 0.3, 0.6, 0.8, u))
    shift(p, 2.0 * wave(u), 0.6 + 0.6 * b, 1, -4, 2 * wave(u, 0.1), 2.0 * wave(u))
    p.rot("chest", -4)
    neck(p, 6, 12, 12, -4, -14, y=[4 * wave(u, 0.05 + 0.05 * i) for i in range(4)] + [-14 * wave(u, 0.15)], z=[0, 0, 0, 0, 5 * wave(u, 0.1)])
    folded(p, -0.80)
    p.both("wing_arm", -34 + 2 * wave(2 * u), 4, -46 - 4 * b)
    p.both("wing_fore", 0, 0, 16).both("wing_tip", 0, 0, -8 + 3 * wave(2 * u, 0.3))
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 3 * wave(2 * u, 0.25 + 0.03 * i), -5 + 2 * i + 0.7 * q)
    p.both("primary", 0, 0, -10 + 1.5 * q + 4 * wave(2 * u, 0.4))
    vanes(p, -0.8, 24 + 4 * wave(2 * u, 0.3), 14)
    breathe(p, b, 1.6)
    spines(p, lambda i: 2.2 + 0.12 * q)
    frills(p, 0.3)
    tail(p, lambda i: (-4 + 0.6 * i, (1.5 + 1.2 * i) * wave(u, 0.08 * i)))
    stream(p, u, 4, 1.0)
    face(p, 5 + 17 * clap, 0.8, -1)
    for f in LEGS:
        grip(p, f, 0.8, 0.8)


def walk(p, t, u):
    """A wader's walk: high feet, the head left behind and then thrown forward, twice a stride."""
    E.walk(p, t, u, 24.0, 0.62)
    bob = cycle(2 * u, (0.0, 1), (0.16, -1), (0.55, 0.4), (0.9, 1))
    neck(p, 7 * bob, 5 * bob, -4 * bob, -5 * bob, -3 * bob)
    stream(p, u, 2, 0.5)
    vanes(p, 0.05 * wave(2 * u), 1.5 * wave(2 * u, 0.2))


# ---------------------------------------------------------------- its habits, over STAND
def set_sail(p, t, u):
    """6 s: opens its wings to the wind, high over its back, lets them fill, tries them, and lays them away again."""
    k, late = bump(0.2, 1.5, 4.3, 5.6, t), bump(0.5, 1.9, 4.0, 5.2, t)
    gust = bump(1.7, 2.3, 2.6, 3.4, t) + 0.7 * bump(3.0, 3.5, 3.7, 4.4, t)
    folded(p, -0.72 * k, arm=(0.30, -0.30, 0.91), fore=164 * late / max(k, 1e-3) if k > 0.02 else 164)
    p.both("wing_arm", -6 * gust, 0, -34 * k - 6 * gust)
    p.both("wing_tip", 0, 0, -10 * gust).both("primary", 0, 0, -16 * late - 12 * gust + 2 * math.sin(2 * math.pi * 4 * t) * gust)
    vanes(p, -0.9 * late, 16 * late + 8 * gust, 8 * gust)
    spines(p, lambda i: 1.5 * late + 0.6 * gust)
    shift(p, 0, 1.2 * k - 2 * bump(0, 0.4, 0.5, 1.2, t) + 0.6 * gust, -1.0 * gust, -3 * k - 1.2 * gust)
    neck(p, 4 * k, 6 * k, 0, -4 * k, -6 * k - 4 * gust)
    p.both("web_arm", 6 * gust).both("web_arm_tip", 12 * gust).both("web_fore", 6 * gust).both("web_fore_tip", 12 * gust)
    tail(p, lambda i: (-1.6 * k - 0.8 * gust, 0))
    stream(p, t / 6, 5, 1.0 * k)
    face(p, 0, 0, 0.4 * k, 0.55 * bump(1.8, 2.4, 4.0, 4.6, t))
    for f in LEGS:
        grip(p, f, 0.7 * gust)


def nod(p, t, u):
    """2.4 s: looks a distance over: the head goes up, forward and down again, twice, its eyes never leaving it."""
    a = keys(t, (0, 0), (0.28, 1), (0.7, 1), (0.95, -0.7), (1.35, -0.7), (1.62, 0.8), (1.95, 0.8), (2.4, 0))
    neck(p, *(v * a for v in (-9, -7, 5, 7, 4)))
    spines(p, lambda i: 0.8 * bump(0.1, 0.4, 1.9, 2.4, t))
    face(p, 0, 0, 0.8 * bump(0.1, 0.3, 1.8, 2.3, t))


def comb(p, t, u):
    """5 s: brings its tail round and draws the ribbons through its beak, a length at a time."""
    k = bump(0.2, 1.4, 3.7, 4.9, t)
    g = bump(1.4, 1.7, 3.3, 3.7, t)
    n = math.sin(2 * math.pi * 3.2 * t)
    run = ease(1.5, 3.4, t) * g
    neck(p, *(v * k for v in (14, 20, -10, -22, 4 + 6 * run)), y=[v * k for v in (34, 40, 40, 24, 12 - 10 * run)], z=[0, 0, 0, 4 * k, 10 * k])
    neck(p, 0, 0, 0, 1.6 * n * g, 3 * n * g)
    p.rot("chest", 0, 8 * k)
    shift(p, -2 * k, -1.5 * k, 1 * k, 0, 6 * k, 0)
    tail(p, lambda i: ((-1.5 + 0.2 * i) * k, -(17 + 2.2 * i) * k))
    ribbons(p, lambda i: 2 * n * g, lambda i: -(4 + 2 * i) * k)
    p.side("wing_arm", -1, 0, 6 * k, -14 * k)  # the wing on that side lifts out of the way
    face(p, 5 * g + 4 * n * g, 0, 0, 0.45 * g)
    spines(p, lambda i: -0.5 * k)


def ruffle(p, t, u):
    """2.2 s: lifts every plume, shakes the air into them, lets them settle from the head back."""
    a = bump(0, 0.35, 0.9, 1.9, t)
    s = bump(0.25, 0.45, 0.9, 1.4, t) * math.sin(2 * math.pi * 7 * t)
    spines(p, lambda i: 1.9 * bump(0.05 * i, 0.35 + 0.05 * i, 0.9, 1.7 + 0.1 * i, t) + 0.3 * s)
    p.both("rib", 0, 0, -9 * a + 1.5 * s)
    p.scale("chest", 1 + 0.035 * a, 1 + 0.02 * a, 1)
    p.rot("body", 0, 0, 1.6 * s).rot("chest", 0, 0, 1.8 * s)
    neck(p, *(v * a for v in (-3, -2, 4, 6, 8)), z=[1.5 * s, 2 * s, 2.4 * s, 3 * s, 5 * s])
    p.both("wing_arm", 0, 0, -9 * a + 2 * s).both("wing_fore", 0, -8 * a, 0)
    vanes(p, -0.2 * a, 9 * a + 3 * s)
    for i in range(8):
        d = bump(0.5 + 0.06 * i, 0.7 + 0.06 * i, 1.1 + 0.05 * i, 1.6 + 0.05 * i, t) * math.sin(2 * math.pi * 6 * (t - 0.05 * i))
        p.rot("tail_%d" % (i + 1), 0, 3.5 * d, 0)
    face(p, 0, 0, 0, 0.8 * a)


# ---------------------------------------------------------------- in the air
def fly(p, t, u):
    beat(p, u)
    E.heave(p, u, 0.75)
    stream(p, u, 1, 1.0, 0.25)
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * u), 0.9)
    face(p, 0.6 + 0.6 * wave(u, 0.2))


def fly_tired(p, t, u):
    TIRED(p, t, u)
    stream(p, u, 1, 1.5, 0.6)


def hover(p, t, u):
    HOVER(p, t, u)
    vanes(p, -0.5, 10 + 14 * wave(u, 0.65), 12 * wave(u, 0.5))
    stream(p, u, 1, 1.2, 0.3)
    spines(p, lambda i: 1.2 + 0.2 * wave(u, 0.1 * i))


def glide(p, t, u):
    """12 s: level, wide and quiet. What moves are the ends of things."""
    p.both("wing_arm", 1.5, 0, -7 + 0.9 * wave(2 * u))
    p.both("wing_fore", 0, 0, 3 + 0.8 * wave(2 * u, 0.9))
    for sx, s in SIDES:
        trim = wave(3 * u, 0.0 if sx > 0 else 0.37)
        p.side("wing_tip", sx, 0.8 * trim, 0, -4 + 1.6 * trim)
        for i, (f, _) in enumerate(FINGERS[1:]):
            p.side(f, sx, 0.8 * trim, 0.8 * wave(2 * u, 0.1 * i), -3 + 1.4 * wave(3 * u, (0.0 if sx > 0 else 0.37) - 0.05 * i))
        p.side("primary", sx, 0, 0, -9 + 3.0 * wave(3 * u, (0.0 if sx > 0 else 0.37) - 0.1) + 1.3 * wave(9 * u, 0.2 * sx))
        p.side("web_arm_tip", sx, 3 + 1.4 * wave(11 * u, 0.3 * sx)).side("web_fore_tip", sx, 3 + 1.6 * wave(13 * u, 0.2 * sx))
        p.side("vane", sx, 2.5 * wave(3 * u, 0.25 * sx + 0.1), 0, -5 + 3 * wave(3 * u, 0.25 * sx))
        p.side("vane_tip", sx, 0, 0, -4 + 3 * wave(3 * u, 0.25 * sx - 0.1))
        p.rot("barbel_" + s, 3 * wave(5 * u, 0.2 * sx), 3 * wave(4 * u, 0.2 * sx))
    p.pos("root", 0, 1.3 * wave(u), 0)
    p.rot("body", 0.7 * wave(u, 0.2), 0.7 * wave(u, 0.05), 1.3 * wave(u, 0.1))
    look = keys(t, (0, 0), (2.0, 0), (3.2, 1), (5.4, 0.9), (6.6, -0.8), (9.0, -0.7), (10.4, 0), (12, 0))
    neck(p, *(0.7 * wave(u, 0.2 + 0.05 * i) for i in range(4)), 3 * abs(look), y=[2 * look, 3 * look, 5 * look, 7 * look, 11 * look], z=[0, 0, 0, 0, -1.3 * wave(u, 0.1)])
    tail(p, lambda i: (0.8 * wave(2 * u, 0.1 + 0.07 * i), (0.6 + 0.35 * i) * wave(u, 0.05 + 0.08 * i)))
    stream(p, u, 5, 0.75, 0.7)
    spines(p, lambda i: 0.10 * wave(6 * u, 0.15 * i))
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * 2 * u), 0.8)


def dive(p, t, u):
    DIVE(p, t, u)
    vanes(p, 0.75, 0, 0, 1.5 * wave(9 * u))
    p.both("primary", 0, -4, 1.5 * wave(12 * u))
    stream(p, u, 6, 0.45, 0.4)
    spines(p, -0.5)


def bank(sx):
    base = BANK(sx)

    def fn(p, t, u):
        """The Sovereign's lean; the inner hind wing drops to pull it round, the outer lifts, the ribbons swing wide."""
        base(p, t, u)
        p.side("vane", 1, -9 * sx, 0, 9 * sx).side("vane", -1, 9 * sx, 0, -9 * sx)
        p.side("primary", sx, 0, 0, -8).side("primary", -sx, 0, 0, 5)
        ribbons(p, 0, lambda k: 5 * sx)
    return fn


def wingover(p, t, u):
    """2.6 s: over on its side until one wing points at the ground, slides, and comes up out of it."""
    k = keys(t, (0, 0), (0.35, -0.08), (1.0, 0.95), (1.5, 1), (2.25, 0.02), (2.6, 0))
    pull = bump(0.7, 1.2, 1.7, 2.3, t)
    p.rot("body", -5 * pull, 0, 104 * k)
    neck(p, *(-4 * pull for _ in range(5)), y=[-3 * k] * 5, z=[0, 0, -8 * k, -16 * k, -26 * k])  # its head stays level longest
    p.both("wing_arm", 0, 0, -13 * pull).both("wing_tip", 0, 0, -7 * pull).both("primary", 0, 0, -15 * pull)
    vanes(p, 0, 12 * pull, 8 * pull)
    tail(p, lambda i: (-1.8 * pull, 1.5 * keys(t - 0.05 * i, (0, 0), (0.6, 1), (1.2, 0.2), (1.9, -1), (2.5, 0))))
    spines(p, lambda i: 0.8 * pull)


def death(p, t, u):
    """4.5 s, in the air: the blow throws its head up; a beat that comes to nothing; then it is only weight, and falls away
    on its side with its wings streaming up after it."""
    hit = bump(0, 0.14, 0.3, 0.9, t)
    try_ = bump(0.7, 1.0, 1.2, 1.7, t)
    gone = ease(1.0, 2.9, t)
    loose = gone * (1 - 0.35 * ease(3.2, 4.5, t))
    f = Pose()
    fly_tired(f, t, (t / 2.4 + 0.1) % 1)
    alive = 1 - ease(0.5, 1.5, t)
    for n, v in f.r.items():
        p.rot(n, *(x * alive for x in v))
    for n, v in f.p.items():
        p.pos(n, *(x * alive for x in v))
    p.rot("body", -9 * hit - 6 * try_ + 24 * gone, 10 * gone, 46 * gone + 3 * wave(0.45 * t) * loose)
    p.rot("chest", -6 * hit + 5 * gone).rot("hips", 8 * gone, -6 * gone, 6 * gone)
    neck(p, *(v * hit for v in (-10, -12, -10, -6, -16)))
    neck(p, *(v * gone for v in (-12, -16, -14, -6, 10)), y=[v * gone + 2 * loose * wave(0.5 * t, 0.12 * i) for i, v in enumerate((-4, -6, -8, -8, -14))], z=[0, 0, 0, 0, 12 * gone])
    tail(p, lambda i: ((4 + 0.7 * i) * ease(1.0 + 0.09 * i, 2.8 + 0.09 * i, t), (1 + 0.8 * i) * loose * wave(0.55 * t, 0.1 * i) + 3 * hit))
    for sx, late in ((1, 0.0), (-1, 0.22)):
        g = ease(1.0 + late, 2.7 + late, t)
        q = wave(0.8 * t, 0.2 * sx) * loose
        p.side("wing_arm", sx, 4 * g, 8 * g, -20 * hit + 26 * try_ - (62 if sx > 0 else 44) * g + 3 * q)
        p.side("wing_fore", sx, 0, 26 * g, 14 * try_ - 10 * g + 3 * q)
        p.side("wing_tip", sx, 0, 0, -16 * g + 4 * q)
        for i, (n, _) in enumerate(FINGERS):
            p.side(n, sx, 0, -(22 - 3 * i) * g, -(6 + 3 * i) * g + (2 + i) * wave(1.6 * t, 0.07 * i + 0.2 * sx) * loose)
        p.side("primary", sx, 0, 0, -18 * g + 6 * wave(1.6 * t, 0.35 + 0.2 * sx) * loose)
        p.side("vane", sx, 0, 0, -40 * g + 4 * q).side("vane_tip", sx, 0, 0, -22 * g + 5 * q)
        p.side("foreleg_upper", sx, (30 + 8 * sx) * g).side("foreleg_lower", sx, -34 * g).side("forefoot", sx, 26 * g)
        p.side("hindleg_upper", sx, -(26 - 9 * sx) * g).side("hindleg_lower", sx, 24 * g).side("hindfoot", sx, 20 * g)
    for l in LEGS:
        grip(p, l, 1.0 * hit - 0.4 * gone)
    stream(p, 0.5 * t, 1, 1.6 * loose, 1.0)
    spines(p, lambda i: 1.8 * hit - 0.4 * gone)
    frills(p, 1.6 * hit)
    face(p, 24 * hit + 13 * gone, 0.5 * hit, -0.6 * gone, ease(1.6, 2.6, t))


HOVER, DIVE, TIRED, BANK = E.hover, E.dive, E.fly_tired, E.bank
for name, fn in (("idle", idle), ("alert", alert), ("warn", warn), ("fly", fly), ("fly_tired", fly_tired), ("hover", hover), ("glide", glide), ("dive", dive), ("bank", bank)):
    setattr(E, name, fn)


def main():
    st = Stage("sky_dragon", LEGS, without=("heart", "spine", "pauldron"))
    E.clips(st)
    # its own, over the Sovereign's
    st.clip("walk", 2.2, walk, loop=True, base=STAND)
    st.clip("perch_idle", 12.0, idle, loop=True, base=STAND)
    st.clip("glide", 12.0, glide, loop=True, base=AIR)
    for name, length, fn in (("set_sail", 6.0, set_sail), ("nod", 2.4, nod), ("comb", 5.0, comb), ("ruffle", 2.2, ruffle)):
        st.clip(name, length, fn, base=STAND, over=STAND)
    st.clip("death", 4.5, death, base=AIR, hold=True)
    st.clip("wingover", 2.6, wingover, over=Pose())
    st.write()


if __name__ == "__main__":
    main()
