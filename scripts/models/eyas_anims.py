#!/usr/bin/env python3
"""The Eyas's clips (model: eyas.py). It has the grown dragons' joints, so its flight, its landing and its sleep start from
the Eyrie Sovereign's (eyrie_sovereign_anims.py), told by a nestling: everything a little too fast, too big or late. It flies
in flurries with its legs still running under it and glides with a slip it catches a moment after it should. On the ground
it is never done: the head snaps round and tips right over to look, each ear has its own business, the brush of its tail
wags the whole of it, and its down stands on end long before it knows what it is afraid of.

Usage (repo root): python3 scripts/models/eyas.py && python3 scripts/models/eyas_anims.py
"""
import math

import eyrie_sovereign_anims as E
from dragon_stage import Pose, Stage, bump, cycle, ease, keys, ring, wave
from eyrie_sovereign_anims import FORE, HIND, LEGS, NECK, SIDES, TAIL, breathe, face, grip, neck, shift, tucked

SMALL = 0.65  # its legs and trunk, as a share of the Sovereign's: heights and strides are written for that one
DOWN = ["crest_1", "crest_2", "ruff_3", "ruff_2", "ruff_1"] + ["spine_%d" % i for i in range(1, 7)]
TAU = 2 * math.pi


class Nestling(Stage):
    def settle(self, pose):
        for v in pose.p.values():
            v[:] = [x * SMALL for x in v]
        for v in pose.feet.values():
            v[:3] = [x * SMALL for x in v[:3]]
        return super().settle(pose)


def quick(fn, k):
    return lambda p, t, u: fn(p, t * k, u)


# ---------------------------------------------------------------- parts of poses
def spines(p, k, spread=0.0):
    """All its down, from its crown to its tail: 1 on end, -1 lying flat."""
    for i, n in enumerate(DOWN):
        a = k(i) if callable(k) else k
        p.rot(n, (24 if a > 0 else 15) * a)
    return p


def ears(p, left, right=None, flop=0.0):
    """Each ear: 1 pricked, -1 flat along its head. The ends come after."""
    for (sx, s), k in zip(SIDES, (left, left if right is None else right)):
        p.rot("frill_" + s, 10 * max(0, k), (26 * k if k > 0 else 36 * k) * sx, (-22 * k if k > 0 else -16 * k) * sx)
        p.rot("frill_tip_" + s, 0, (14 * k - 20 * flop) * sx, (-8 * k + 26 * flop) * sx)
    return p


def frills(p, k):
    return ears(p, max(-1, min(1.2, k)))


def brush(p, wag=0.0, open_=0.0):
    p.rot("tail_fin", 0, wag, 0)
    p.both("fin", 0, 12 * open_, 0)
    return p


def wag(p, w, k=1.0):
    """Its tail from side to side, and its rump the other way: w -1..1, or a function of how late the link is."""
    at = w if callable(w) else lambda d: w
    p.rot("hips", 0, -4.5 * k * at(0), 3 * k * at(0))
    for i, n in enumerate(TAIL):
        p.rot(n, 0, (3 + 1.1 * i) * k * at(0.05 * i), 0)
    return brush(p, 15 * k * at(0.45))


def step(t, *pts, quickly=0.15):
    """Held, then moved all at once: (time, value) pairs."""
    v = pts[-1][1]
    for a, b in pts:
        v += (b - v) * ease(a, a + quickly, t)
    return v


for name, fn in (("spines", spines), ("frills", frills)):
    setattr(E, name, fn)


# ---------------------------------------------------------------- how it stands and lies
def stand():
    p = Pose()
    E.folded(p, arm=(0.36, -0.30, 0.89))
    p.rot("body", -3)
    neck(p, -22, -12, 4, 17, 15)
    tail_up = (-9, -6, -5, -3, 0, 3, 5, 6)
    E.tail(p, lambda i: (tail_up[i], 0))
    spines(p, -0.4)
    ears(p, 0.15)
    p.pos("root", 0, -4.5, 0)
    p.plant("fore_left", 1, 0, 0, 0, 7).plant("fore_right", 1, 0, -1.5, 0, 7).plant("hind_left", 1.5, 0, 0, 0, 9).plant("hind_right", 1.5, 0, 1.5, 0, 9)
    return p


def lying():
    p = E.lying()
    p.pos("root", 0, -4.5, 0)
    neck(p, -4, -2, 2, 4, 2, y=[-4, -6, -8, -10, -16], z=[0, 0, 0, 0, 10])
    ears(p, 0.7)  # laid back, but loose
    spines(p, 1.2)
    return p


def air():
    p = Pose(E.AIR)
    for n in [n for n in p.r if n.startswith(("spine", "frill"))]:  # the Sovereign's blades and frills
        del p.r[n]
    spines(p, 0.3)
    p.both("hindleg_upper", -14).both("hindleg_lower", 10).both("foreleg_upper", -10)  # its legs never quite put away
    ears(p, 0.35)
    return p


E.STAND = STAND = stand()
E.LYING = LYING = lying()
E.WATCH = E.watching()
E.AIR = AIR = air()


# ---------------------------------------------------------------- on its feet
def idle(p, t, u):
    """8 s of not keeping still."""
    b = 0.5 - 0.5 * math.cos(TAU * 5 * u)
    look = step(t, (0.7, 0.9), (1.8, 0.2), (2.9, -1), (4.7, -0.3), (6.5, 0.4), (7.4, 0))
    cock = step(t, (0.76, 0.9), (1.8, 0), (2.95, -0.5), (3.9, 1), (4.7, 0), (6.55, -0.8), (7.4, 0))
    nod = step(t, (0.7, -6), (1.8, 5), (2.9, -4), (4.7, 8), (6.5, -5), (7.4, 0))
    w = wave(u)
    g = bump(4.7, 5.0, 6.1, 6.6, t)
    hop = bump(6.5, 6.62, 6.66, 6.85, t)
    shift(p, 2.4 * w, 0.9 * b - 1.0 * abs(w) + 1.6 * hop, 0.8 * wave(2 * u, 0.2), 0.8 * wave(2 * u, 0.1), 1.8 * wave(u, 0.15), 2.2 * w)
    breathe(p, b, 1.5)
    neck(p, *(v * nod for v in (0.2, 0.2, 0.2, 0.3, 1.0)), y=[4 * look, 6 * look, 8 * look, 10 * look, 24 * look], z=[0, 0, 1.5 * cock, 4 * cock, 19 * cock])
    tw = lambda *at: sum(bump(a, a + 0.05, a + 0.08, a + 0.22, t) for a in at)
    ears(p, 0.5 * tw(0.72, 2.92, 6.5) - 0.8 * tw(1.4, 1.62, 5.6) + 0.12 * wave(3 * u), 0.5 * tw(0.78, 2.98, 6.56) - 0.8 * tw(3.5, 3.72, 7.0) + 0.12 * wave(3 * u, 0.4))
    wag(p, lambda d: g * math.sin(TAU * 2.6 * (t - d)) + 0.22 * wave(2 * u, -d))
    spines(p, lambda i: 0.18 * wave(5 * u, -0.05 * i) + 0.25 * hop)
    E.tail(p, lambda i: (1.2 * wave(3 * u, 0.1 + 0.06 * i), 0))
    p.both("wing_arm", 0, 0, -3 * b - 4 * hop).both("wing_fore", 0, -5 * hop, 0)
    lift = bump(2.0, 2.2, 2.35, 2.55, t)
    p.plant("fore_left", 1, 6 * lift, -2 * lift, 25 * lift, 7)
    for f, a in zip(LEGS, (0.0, 0.5, 0.3, 0.8)):
        grip(p, f, 0.10 + 0.14 * wave(2 * u, a))


def alert(p, t, u):
    """Frozen, one foot in the air, every bit of down on end, and shaking a little."""
    sh = math.sin(TAU * 48 * u)
    b = 0.5 - 0.5 * math.cos(TAU * 7 * u)
    shift(p, -1.5, -5 + 0.4 * b, 3, -5, 0, 0.3 * sh)
    neck(p, -12, -8, 0, 10, 6)
    p.rot("head", 0.4 * sh, 0, 0)
    breathe(p, b, 0.8)
    ears(p, 1.15 + 0.03 * sh, 1.15 - 0.03 * sh)
    spines(p, lambda i: 1.9 + 0.08 * sh * (1 if i % 2 else -1))
    E.tail(p, lambda i: ((13, 13, 11, 8, 4, 0, -3, -4)[i], 0))
    brush(p, 0.8 * sh, 1.2)
    p.both("wing_arm", 0, 0, -9 + 0.3 * sh).both("wing_fore", 0, -12, 0)
    p.plant("fore_right", 0, 7 + 0.3 * sh, 1, 34, 0)
    grip(p, "fore_right", 0.7)
    face(p, 0, 0, 1)


def walk(p, t, u):
    """Its feet too big for it: a waddle, the whole of it swinging."""
    WALK(p, t, u, 24.0, 0.58)
    shift(p, 2.4 * wave(u, 0.10), 1.2 * wave(2 * u, 0.05), 0, 0, 3 * wave(u, 0.3), 4 * wave(u, 0.10))
    p.rot("head", 0, 0, -5 * wave(u, 0.12))
    wag(p, lambda d: 0.8 * wave(u, 0.2 - d))
    ears(p, 0.3 * wave(2 * u, 0.2), None, 0.25 * wave(2 * u, 0.4))


def asleep(p, t, u):
    ASLEEP(p, t, u)
    q = bump(6.4, 6.5, 6.6, 6.9, t) + 0.7 * bump(2.0, 2.06, 2.1, 2.3, t)
    ears(p, 0.4 * q, -0.1 * q)
    spines(p, lambda i: 0.35 * (0.5 - 0.5 * math.cos(TAU * (2 * u - 0.02 * i))))


def land(p, t, u):
    """1.7 s: comes in too fast, takes it on its front feet, very nearly goes over on its nose, and looks round to see who saw."""
    LAND(p, t * 1.75, u)
    over = bump(0.62, 0.82, 0.9, 1.25, t)
    shift(p, 0, 3 * over, -5 * over, 15 * over)
    neck(p, *(v * over for v in (10, 6, 0, -6, -16)))
    E.tail(p, lambda i: ((9 - 0.8 * i) * over, 0))
    p.both("wing_arm", 0, 0, -22 * over).both("wing_fore", 0, -40 * over, 0)
    who = bump(1.2, 1.3, 1.45, 1.68, t)
    p.rot("head", 0, 26 * who, 10 * who)
    ears(p, 1.0 * over + 0.6 * who)
    spines(p, lambda i: 1.0 * over)


# ---------------------------------------------------------------- in the air
def pedal(p, u, k=1.0):
    """Its legs, running on nothing."""
    for (sx, s), a in zip(SIDES, (0.0, 0.5)):
        p.rot("hindleg_upper_" + s, 15 * k * wave(u, a)).rot("hindleg_lower_" + s, 17 * k * wave(u, a + 0.2)).rot("hindfoot_" + s, 13 * k * wave(u, a + 0.35))
        p.rot("foreleg_upper_" + s, 11 * k * wave(u, a + 0.55)).rot("foreleg_lower_" + s, 14 * k * wave(u, a + 0.75)).rot("forefoot_" + s, 9 * k * wave(u, a + 0.9))
    return p


def fly(p, t, u):
    E.beat(p, u, 1.12, 0.8, 1.2)
    E.heave(p, u, 1.5)
    pedal(p, u, 0.6)
    p.rot("body", 0, 1.6 * wave(u, 0.1), 2.6 * wave(u, 0.35))
    p.rot("head", 0, 0, -2.6 * wave(u, 0.42))
    ears(p, -0.25 * wave(u, 0.2), None, 0.35 * wave(u, 0.4))
    brush(p, 0, 0.5 * wave(u, 0.7))
    breathe(p, 0.5 - 0.5 * math.cos(TAU * u), 1.2)
    face(p, 4 + 3 * wave(u, 0.2))


def hover(p, t, u):
    HOVER(p, t, u)
    pedal(p, u, 1.0)
    ears(p, 0.4, None, 0.4 * wave(u, 0.3))
    brush(p, 0, 0.8)


def glide(p, t, u):
    """8 s: wings held out stiff, and twice a side slips; it notices late, scrambles, and carries on as if nothing had been."""
    GLIDE(p, t, u)
    for c, sx in ((1.2, 1), (5.2, -1)):
        tip = bump(c, c + 0.8, c + 1.0, c + 1.5, t)
        back = ring(c + 1.45, 1.5, 2.6, t)
        back *= 1 - ease(c + 2.4, c + 3.4, t)
        p.rot("body", 4 * tip, 0, sx * (21 * tip - 3.0 * back))
        p.rot("head", -5 * tip, 0, -sx * (19 * tip - 2.0 * back))
        p.pos("root", 0, -6 * tip, 0)
        g = bump(c + 0.75, c + 0.95, c + 1.6, c + 2.0, t)
        if g > 0:
            q = Pose()
            v = (t - c - 0.75) / 0.34
            E.beat(q, v % 1, 0.95, 0.8)
            pedal(q, v % 1, 1.2)
            for n, r in q.r.items():
                p.rot(n, *(x * g for x in r))
        E.tail(p, lambda i: (0, -sx * 3 * tip))
        ears(p, 0.9 * tip)
        spines(p, lambda i: 1.0 * tip)
        face(p, 9 * tip, 0, tip)
    for sx, s in SIDES:
        p.rot("frill_tip_" + s, 0, 3 * wave(17 * u, 0.3 * sx) * sx, 5 * wave(13 * u, 0.2 * sx))
    brush(p, 3 * wave(9 * u), 0.25 * wave(11 * u))


def dive(p, t, u):
    DIVE(p, t, u)
    ears(p, -0.7, None, 0.12 * wave(12 * u))
    face(p, 14)


def shake_off(p, t, u):
    """1.2 s: loses the air altogether, legs everywhere, and finds it again."""
    k = keys(t, (0, 0), (0.28, 1), (0.6, -0.5), (0.85, 0.2), (1.2, 0))
    a = bump(0, 0.2, 0.7, 1.1, t)
    p.rot("body", 8 * a, 10 * k, 34 * k)
    p.pos("root", 0, -9 * bump(0.05, 0.4, 0.5, 1.0, t), 0)
    p.both("wing_arm", 0, 0, -30 * a)
    p.rot("wing_fore_left", 0, 24 * a, 0).rot("wing_fore_right", 0, 10 * a, 0)
    pedal(p, (3 * t) % 1, 1.8 * a)
    neck(p, *(-4 * a for _ in range(5)), z=[-3 * k, -4 * k, -5 * k, -6 * k, -10 * k])
    E.tail(p, lambda i: (-3 * a, -4 * keys(t - 0.04 * i, (0, 0), (0.28, 1), (0.6, -0.5), (0.85, 0.2), (1.2, 0))))
    ears(p, 1.0 * a)
    spines(p, 1.6 * a)
    face(p, 18 * a, 0, a)


def pounce(p, t, u):
    """1.0 s, over any flight: forefeet out for it, claws spread, wings thrown up, mouth open."""
    k = bump(0, 0.16, 0.6, 0.95, t)
    p.rot("body", 10 * k)
    p.both("foreleg_upper", -62 * k).both("foreleg_lower", 66 * k).both("forefoot", -26 * k)
    p.both("hindleg_upper", 18 * k).both("hindleg_lower", -14 * k)
    for f in FORE:
        grip(p, f, -1.1 * k)
    p.both("wing_arm", 0, 0, -26 * k)
    neck(p, 6 * k, 4 * k, 0, -6 * k, -12 * k)
    E.tail(p, lambda i: (2.5 * k, 0))
    ears(p, 0.9 * k)
    face(p, 26 * k, 0, 0.6 * k)


def call(p, t, u):
    """2.2 s, over any flight: calling to one that no longer answers. The neck stretches out and up, the whole of it in the cry;
    then the head sinks, and the ears come up to listen."""
    e = bump(0.0, 0.32, 1.0, 1.4, t)
    hear = bump(1.25, 1.55, 1.8, 2.2, t)
    sh = e * math.sin(TAU * 7 * t)
    neck(p, *(v * e for v in (-16, -10, -4, -2, -16)), z=[0, 0, 0, 0, 0.8 * sh])
    neck(p, *(v * hear for v in (6, 4, 2, 2, 6)), y=[0, 0, 0, 4 * hear, 10 * hear], z=[0, 0, 0, 0, 15 * hear])
    p.rot("chest", -5 * e)
    p.rot("throat", -10 * e)
    p.scale("throat", 1 + 0.25 * e, 1 + 0.3 * e + 0.05 * sh, 1)
    face(p, 36 * bump(0.15, 0.36, 0.95, 1.3, t) + 3 * sh, 0, 0.4 * hear - 0.8 * e, 0.5 * e)
    ears(p, -1.2 * e + 0.8 * hear, -1.2 * e + 0.5 * hear)
    spines(p, lambda i: 0.9 * e)
    p.both("wing_arm", 0, 0, 5 * e)


def death(p, t, u):
    """2.6 s: a cry, and the wings fold round it as it goes down, curled as it was in the egg."""
    hit = bump(0, 0.1, 0.25, 0.7, t)
    k = ease(0.35, 1.7, t)
    f = Pose()
    fly(f, t, (t / 0.6) % 1)
    alive = 1 - ease(0.1, 0.8, t)
    for n, v in f.r.items():
        p.rot(n, *(x * alive for x in v))
    p.rot("body", -10 * hit + 20 * k, 0, 55 * k)
    neck(p, *(v * k for v in (18, 24, 26, 26, 22)), y=[v * k for v in (6, 8, 8, 6, 4)])
    neck(p, *(-12 * hit for _ in range(5)))
    E.tail(p, lambda i: (-(7 + 1.2 * i) * ease(0.4 + 0.05 * i, 1.8 + 0.05 * i, t), 0))
    E.folded(p, k)
    p.both("wing_arm", 0, 0, -22 * hit)
    p.both("hindleg_upper", -46 * k).both("hindleg_lower", 24 * k).both("foreleg_upper", -10 * k)
    ears(p, -1.0 * max(hit, k))
    spines(p, lambda i: 1.6 * hit)
    face(p, 26 * hit + 4 * k, 0, -0.6 * k, ease(0.8, 1.5, t))


# ---------------------------------------------------------------- its habits, over STAND
def practise(p, t, u):
    """6 s: works its wings up to a blur; its front feet leave the ground; it is astonished, and that is the end of it."""
    o = bump(0.3, 0.9, 4.1, 5.2, t)
    g = bump(0.9, 1.9, 3.6, 4.05, t)
    up = bump(2.2, 2.8, 3.5, 3.85, t)
    drop = bump(3.8, 3.98, 4.1, 4.7, t)
    E.folded(p, -0.92 * o, arm=(0.36, -0.30, 0.89))
    p.both("wing_arm", 0, 0, -14 * o)
    q = Pose()
    E.beat(q, (t * 3.0) % 1, 0.62, 0.7)
    for n, r in q.r.items():
        p.rot(n, *(x * g for x in r))
    sway = math.sin(TAU * 1.9 * t)
    shift(p, 2.5 * up * sway, -5 * bump(0.5, 1.2, 2.0, 2.4, t) + 5 * up - 8 * drop, 4 * up, 7 * bump(0.5, 1.2, 2.0, 2.4, t) - 24 * up + 6 * drop, 0, 4 * up * sway)
    for sx, s in SIDES:
        p.plant("fore_" + s, 1 + 2 * up, (20 + 4 * sx * sway) * up, -9 * up, 34 * up, 7)
        grip(p, "fore_" + s, 0.8 * up)
    neck(p, *(v * up for v in (10, 6, 2, 0, 8)))
    neck(p, *(v * drop for v in (12, 8, 2, -6, -10)))
    who = bump(4.4, 4.52, 5.2, 5.6, t)
    neck(p, y=[0, 0, 6 * who, 10 * who, 26 * who], z=[0, 0, 0, 0, 12 * who])
    ears(p, -0.8 * g * (1 - up) + 1.0 * up + 0.5 * who)
    spines(p, lambda i: 0.6 * g + 0.9 * drop)
    E.tail(p, lambda i: (-2 * up + 4 * drop, 2 * up * sway))
    face(p, 16 * up + 8 * drop, 0, up)
    brush(p, 0, g)


def beg(p, t, u):
    """3.6 s: up on its toes, mouth as wide as it goes, head bobbing, wings shivering; stops to see if that worked; again."""
    b = bump(0.1, 0.35, 1.4, 1.65, t) + bump(2.0, 2.25, 3.1, 3.5, t)
    look = bump(1.55, 1.7, 1.95, 2.1, t)
    bob = math.sin(TAU * 2.9 * t)
    q = math.sin(TAU * 8 * t)
    shift(p, 0, 2.5 * b + 1.2 * b * bob, -1 * b, -7 * b)
    neck(p, *(v * b for v in (-6, -6, -2, 0, -20)))
    neck(p, *(v * b * bob for v in (2, 2, 1, -1, 4)), y=[0, 0, 0, 5 * look, 14 * look], z=[0, 0, 0, 4 * look, 20 * look])
    face(p, (31 + 6 * math.sin(TAU * 2.9 * t - 0.7)) * b, 0, 0.3 * look, 0.7 * b)
    p.rot("tongue", -6 * b + 3 * b * bob)
    p.both("wing_arm", 0, 0, (-12 + 4 * q) * b).both("wing_fore", 0, -26 * b, 3 * q * b)
    ears(p, -0.7 * b + 1.0 * look)
    spines(p, lambda i: 0.5 * b)
    wag(p, lambda d: b * math.sin(TAU * 2.9 * (t - d)))


def nod_off(p, t, u):
    """5 s: the lids go, then the head, further, further; it jerks awake and looks about as if it had never been asleep."""
    d = ease(0.3, 2.9, t) * (1 - ease(3.0, 3.16, t))
    dip = d * (1 + 0.10 * math.sin(TAU * 0.7 * t))
    wake = bump(3.0, 3.14, 3.5, 4.4, t)
    neck(p, *(v * dip for v in (19, 17, 12, 4, 10)), z=[0, 0, 2 * dip, 4 * dip, 15 * dip])
    shift(p, 2 * d, -5 * d + 3 * wake, 0, 2 * d, 0, 4 * d)
    neck(p, *(v * wake for v in (-10, -7, -2, 3, 2)))
    y = bump(3.4, 3.55, 3.85, 4.0, t) - bump(3.95, 4.1, 4.4, 4.7, t)
    neck(p, y=[0, 4 * y, 6 * y, 8 * y, 20 * y])
    face(p, 5 * d, 0, 0.9 * wake, ease(0.2, 2.0, t) * (1 - ease(2.98, 3.06, t)))
    ears(p, -0.5 * d + 1.0 * wake, -0.3 * d + 1.0 * wake, 0.5 * d)
    spines(p, lambda i: 1.4 * bump(3.0 + 0.012 * i, 3.12 + 0.012 * i, 3.4, 4.0, t))


def chase_tail(p, t, u):
    """4 s: finds out that something is following it. It stalks it, snaps, misses, snaps, nearly sits down, and lets it go."""
    k = bump(0.2, 0.8, 3.0, 3.7, t)
    s1, s2 = bump(1.25, 1.36, 1.42, 1.7, t), bump(2.1, 2.2, 2.26, 2.6, t)
    away = keys(t, (0, 0), (1.2, 0), (1.38, 1), (1.9, 0.2), (2.05, 0.2), (2.24, 1.2), (2.9, 0), (4, 0))
    shift(p, 3 * k, -4 * k - 5 * s2, 0, 0, 13 * k + 4 * (s1 + s2), 5 * k + 5 * s2)
    p.rot("chest", 0, 13 * k, 0).rot("hips", 0, -16 * k, 0)
    neck(p, *(v * k for v in (12, 12, 4, -2, 2)), y=[v * k for v in (24, 28, 28, 22, 12)], z=[0, 0, 0, 0, 12 * k])
    neck(p, 5 * (s1 + s2), 4 * (s1 + s2), y=[7 * (s1 + s2)] * 5)
    E.tail(p, lambda i: (-2 * k, (-13 - 0.8 * i) * k + (4 + 1.4 * i) * away + 1.2 * i * k * math.sin(TAU * 1.6 * t - 0.4 * i) * (1 - away)))
    brush(p, 8 * k * math.sin(TAU * 1.6 * t - 3.4), 0.5 * k)
    face(p, 26 * (bump(1.1, 1.3, 1.34, 1.42, t) + bump(1.95, 2.14, 2.18, 2.26, t)), 0, 0.5 * k)
    ears(p, 0.9 * k - 1.2 * (s1 + s2))
    p.both("wing_arm", 0, 0, -16 * s2).both("wing_fore", 0, -30 * s2, 0)
    a, b = bump(0.9, 1.1, 1.2, 1.4, t), bump(1.8, 2.0, 2.05, 2.25, t)
    p.plant("fore_left", 1 + 6 * k, 6 * a, 5 * k, 18 * a, 7 + 14 * k).plant("hind_right", 1.5, 6 * b, 1.5 - 5 * ease(1.8, 2.2, t) * k, 18 * b, 9)
    spines(p, lambda i: 0.7 * (s1 + s2))


def sneeze(p, t, u):
    """1.8 s: it comes, it comes, and takes all four of its feet off the ground."""
    fill = bump(0, 0.3, 0.4, 0.62, t) * 0.6 + bump(0.3, 0.6, 0.66, 0.74, t) * 0.7
    out = bump(0.68, 0.76, 0.82, 1.15, t)
    hop = bump(0.7, 0.84, 0.86, 1.0, t)
    neck(p, *(v * fill for v in (-10, -9, -4, 2, -16)))
    neck(p, *(v * out for v in (18, 14, 6, 0, 26)))
    shift(p, 0, 7 * hop - 5 * bump(1.0, 1.08, 1.1, 1.3, t), 3 * out, -5 * fill + 6 * out)
    for leg in LEGS:
        p.plant(leg, 1, 7 * hop, STAND.feet[leg][2], 16 * hop, STAND.feet[leg][4])
        grip(p, leg, -0.8 * hop)
    face(p, 12 * fill + 24 * out, 0, 0.6 * fill, 0.9 * bump(0.35, 0.6, 0.95, 1.1, t))
    ears(p, 0.4 * fill - 1.2 * out + 1.0 * bump(1.05, 1.15, 1.4, 1.75, t), None, 0.6 * out)
    spines(p, lambda i: 1.9 * bump(0.7 + 0.01 * i, 0.8 + 0.01 * i, 1.0, 1.7, t))
    p.both("wing_arm", 0, 0, -20 * out).both("wing_fore", 0, -30 * out, 0)
    E.tail(p, lambda i: (5 * out, 0))
    brush(p, 0, 1.4 * out)
    s = bump(1.2, 1.28, 1.5, 1.6, t) * math.sin(TAU * 8 * t)
    neck(p, z=[0, 0, 0, 2 * s, 7 * s])


def wonder(p, t, u):
    """2.4 s: tips its head right over one way; that is no better; the other way."""
    a = step(t, (0.1, 1), (1.1, -1), (2.0, 0), quickly=0.24)
    neck(p, *(v * bump(0.1, 0.4, 1.9, 2.3, t) for v in (4, 4, 2, 0, -4)), y=[2 * a, 2 * a, 3 * a, 4 * a, 6 * a], z=[2 * a, 3 * a, 5 * a, 8 * a, 24 * a])
    k = bump(0.1, 0.3, 1.9, 2.3, t)
    ears(p, 0.8 * k * (0.5 + 0.5 * a), 0.8 * k * (0.5 - 0.5 * a), 0.4 * k)
    shift(p, -2 * a, 0, 0, 0, 0, -2 * a)
    face(p, 0, 0, 0.8 * k)
    brush(p, 6 * a)


def stretch(p, t, u):
    """3.4 s: like a cat: chest down and rump up, wings out behind; then forward, one hind leg left trailing."""
    a, b = bump(0.1, 0.8, 1.4, 1.9, t), bump(1.7, 2.3, 2.6, 3.3, t)
    q = math.sin(TAU * 9 * t)
    shift(p, 0, -7 * a + 1 * b, 9 * a - 8 * b, 14 * a - 5 * b, 0, 0.3 * q * a)
    p.plant("fore_left", 1, 0, -10 * a, 0, 7).plant("fore_right", 1, 0, -12 * a, 0, 7)
    p.plant("hind_left", 1.5, 3 * b, 14 * b, 40 * b, 9)
    neck(p, *(v * a for v in (-8, -12, -10, -4, -12)))
    neck(p, *(v * b for v in (8, 4, -4, -6, -4)))
    p.both("wing_arm", 0, 0, (-24 + 0.8 * q) * a).both("wing_fore", 0, -70 * a, 0)
    for n, _ in E.FINGERS:
        p.both(n, 0, 60 * a, 0)
    for f in FORE:
        grip(p, f, -0.9 * a)
    grip(p, "hind_left", 0.8 * b)
    E.tail(p, lambda i: ((6 - 0.3 * i) * a - 1.0 * b, 0))
    face(p, 24 * bump(0.5, 0.9, 1.3, 1.8, t), 0, 0, 0.8 * a)
    ears(p, -0.7 * a)
    spines(p, lambda i: 0.8 * bump(0.8 + 0.05 * i, 1.1 + 0.05 * i, 1.3 + 0.05 * i, 1.8 + 0.05 * i, t))


def wiggle(p, t, u):
    """1.0 s: before a pounce: chest on the ground, rump in the air, and the rump cannot wait."""
    k = bump(0, 0.22, 0.8, 1.0, t)
    s = math.sin(TAU * 3.6 * t)
    shift(p, 3.0 * k * s, -8 * k, 5 * k, 11 * k, 0, 0)
    p.rot("hips", 0, -6 * k * s, 7 * k * s)
    neck(p, *(v * k for v in (8, 8, -2, -12, -12)))
    E.tail(p, lambda i: ((5 - 0.5 * i) * k, (2 + 1.4 * i) * k * math.sin(TAU * 3.6 * (t - 0.03 * i))))
    ears(p, 1.0 * k)
    spines(p, lambda i: 0.5 * k)
    face(p, 0, 0, 0.8 * k)
    for f in HIND:
        grip(p, f, 0.8 * k)


def eat(p, t, u):
    """2.6 s: takes it, throws it back, gets it down in three gulps, and looks for more."""
    take = bump(0, 0.16, 0.24, 0.45, t)
    back = bump(0.3, 0.55, 1.5, 1.85, t)
    ch = back * max(0, math.sin(TAU * 3.0 * (t - 0.45)))
    neck(p, *(v * take for v in (16, 14, 6, -4, -6)))
    neck(p, *(v * back for v in (-14, -10, -4, 0, -22)))
    neck(p, *(2.5 * ch for _ in range(5)))
    face(p, 26 * bump(0, 0.1, 0.16, 0.24, t) + 22 * ch, 0, 0, 0.8 * back)
    p.scale("throat", 1 + 0.35 * bump(1.3, 1.45, 1.5, 1.75, t), 1 + 0.4 * bump(1.3, 1.45, 1.5, 1.75, t), 1)
    lick = bump(1.85, 1.95, 2.2, 2.3, t)
    p.rot("tongue", -14 * lick).pos("tongue", 0, 0, -4 * lick)
    p.rot("jaw", 9 * lick)
    look = bump(1.9, 2.05, 2.3, 2.55, t)
    p.rot("head", 8 * look, 0, 16 * look)
    ears(p, -0.6 * back + 0.9 * look)
    wag(p, lambda d: bump(0.3, 0.6, 2.1, 2.6, t) * math.sin(TAU * 3 * (t - d)))
    shift(p, 0, 1.5 * ch, 0, -3 * back)


ASLEEP, LAND, HOVER, DIVE, GLIDE = E.asleep, E.land, E.hover, E.dive, E.glide
TAKEOFF, WALK = E.takeoff, E.walk
for fn in (idle, alert, walk, asleep, fly, hover, glide, dive, shake_off):
    setattr(E, fn.__name__, fn)


def main():
    st = Nestling("young_dragon", LEGS, without=("heart", "mace"))
    E.clips(st)
    # its own, over the Sovereign's
    st.clip("perch_idle", 8.0, idle, loop=True, base=STAND)
    st.clip("alert", 4.0, alert, loop=True, base=STAND)
    st.clip("walk", 0.9, walk, loop=True, base=STAND)
    st.clip("land", 1.7, land)
    st.clip("takeoff", 2.2 / 1.9, quick(TAKEOFF, 1.9))
    st.clip("lie_down", 2.8, quick(E.lie_down, 1.5))
    st.clip("wake_up", 2.6, quick(E.wake_up, 3.4 / 2.6))
    st.clip("death", 2.6, death, base=AIR, hold=True)
    st.clip("shake_off", 1.2, shake_off, over=Pose())
    st.clip("pounce", 1.0, pounce, over=Pose())
    st.clip("call", 2.2, call, over=Pose())
    for name, length, fn in (("practise", 6.0, practise), ("beg", 3.6, beg), ("nod_off", 5.0, nod_off), ("chase_tail", 4.0, chase_tail), ("sneeze", 1.8, sneeze), ("wonder", 2.4, wonder),
                             ("stretch", 3.4, stretch), ("wiggle", 1.0, wiggle), ("eat", 2.6, eat)):
        st.clip(name, length, fn, base=STAND, over=STAND)
    for name, length, fn, k in (("scratch", 3.6, E.scratch, 1.6), ("shake", 1.9, E.shake, 1.3), ("shift_feet", 2.4, E.shift_feet, 1.8), ("yawn", 4.2, E.yawn, 1.25), ("sniff", 3.4, E.sniff, 1.5)):
        st.clip(name, length / k, quick(fn, k), base=STAND, over=STAND)
    st.write()


if __name__ == "__main__":
    main()
