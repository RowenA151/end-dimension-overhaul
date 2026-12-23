#!/usr/bin/env python3
"""The Ragwing's clips (model: ragwing.py). It has the Eyrie Sovereign's joints, so many of its moves start from that
dragon's (eyrie_sovereign_anims.py), told in its own way: it lives alone and hungry, and carries itself like a stray. It
stands low with its shoulders up and its head slung out in front, never quite still, one wing hanging; it listens, darts,
worries at its claws; cornered, it arches side-on like a cat with its mane on end. In the air it beats quicker and rides
rougher.

Usage (repo root): python3 scripts/models/ragwing.py && python3 scripts/models/ragwing_anims.py
"""
import math

import eyrie_sovereign_anims as E
from dragon_stage import Pose, Stage, bump, ease, keys, wave
from eyrie_sovereign_anims import FINGERS, LEGS, SIDES, TAIL, breathe, face, folded, frills, grip, neck, shift, tail

MANE = ["quills_n2", "quills_n1", "mane_1", "mane_2", "mane_3", "mane_4", "mane_5"]
blades = E.spines


def spines(p, k, spread=0.0):
    """Its back blades, and its mane with them: 1 on end, -1 flat; it runs from the neck back."""
    blades(p, k)
    for i, n in enumerate(MANE):
        a = k(1.0 + 0.8 * i) if callable(k) else k
        p.rot(n, (30 if a > 0 else 16) * a)
    return p


def fins(p, k, wag=0.0):
    """The two blades of its tail: 1 wide open, -1 shut."""
    p.both("fin", 0, 16 * k, 0)
    p.rot("tail_fin", 0, wag)
    return p


# ---------------------------------------------------------------- how it stands and lies
def stand():
    p = Pose()
    folded(p, 0.98, arm=(0.36, -0.36, 0.88), fore=161.0, hand=157.0)
    p.side("wing_arm", -1, 0, 0, 3).side("wing_fore", -1, 0, -4, 0)  # the right one never quite shuts
    p.rot("body", 3)
    p.rot("chest", 4)
    neck(p, 4, -14, -11, 3, 16)
    tail(p, lambda i: ((-13, -9, -4, 2, 7, 9, 8, 6)[i], 0))
    spines(p, -0.5)
    frills(p, -0.5)
    fins(p, -0.7)
    p.pos("root", 0, -6.0, 0)
    p.plant("fore_left", -2.5, 0, -2).plant("fore_right", -2.5, 0, 2.5).plant("hind_left", -1, 0, 1).plant("hind_right", -1, 0, -3)
    return p


def lying():
    p = Pose(E.LYING)
    fins(p, -1)
    spines(p, -0.2)
    p.side("wing_fore", -1, 0, -3, 0)
    return p


def air():
    p = Pose(E.AIR)
    neck(p, 3, 3, 1, -3, -4)
    fins(p, 0.1)
    p.both("hindleg_upper", 9).both("hindleg_lower", 4).both("hindfoot", 6)  # its long legs trail
    return p


E.spines = spines
E.STAND = STAND = stand()
E.LYING = LYING = lying()
E.WATCH = WATCH = E.watching()
E.AIR = AIR = air()


def quick(fn, k):
    """The same move, k times as fast."""
    return lambda p, t, u: fn(p, t * k, u)


def dart(t, period, at, pts):
    """Little sudden turns, held between: pts are (time, value) through one period."""
    t = (t - at) % period
    v = pts[-1][1]
    for a, b in pts:
        prev, v = v, b
        nxt = [c for c, _ in pts if c > a]
        if t < a:
            return prev
        if t < (nxt[0] if nxt else period):
            return prev + (b - prev) * ease(a, a + 0.16, t)
    return v


# ---------------------------------------------------------------- standing about
def idle(p, t, u):
    """8 s: quick shallow breaths, weight always creeping from foot to foot, the head darting, one ear-like frill and then
    the other, the tail blades opening and shutting."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 4 * u)
    w = wave(u)
    look = dart(t, 8, 0, [(0.4, 0), (1.5, 1), (2.3, 0.35), (4.1, -1), (5.4, -0.55), (6.6, 0)])
    tip = dart(t, 8, 0, [(0.4, 0), (1.52, 6), (2.35, -4), (4.12, -7), (6.62, 0)])
    shift(p, 2.0 * w + 0.4 * wave(3 * u), -0.9 * abs(w) + 0.5 * b, 0.9 * wave(u, 0.2), 0.8 * wave(2 * u, 0.1), 1.4 * wave(u, 0.15), 1.8 * w)
    p.rot("chest", -0.8 * b, 0, -1.0 * w)
    p.rot("hips", 0, -2.0 * wave(u, 0.1), 1.4 * w)
    breathe(p, b, 0.9)
    neck(p, *(1.8 * wave(2 * u, 0.12 + 0.06 * i) for i in range(4)), 1.5 * abs(look), y=[2 * look, 4 * look, 6 * look, 8 * look, 13 * look], z=[0, 0, 0, 0.3 * tip, tip])
    tail(p, lambda i: (1.4 * wave(2 * u, 0.1 + 0.07 * i), (2.4 + 0.9 * i) * wave(2 * u, 0.1 + 0.08 * i) * (0.6 + 0.4 * wave(u, 0.3))))
    spines(p, lambda i: 0.16 * wave(4 * u, 0.03 * i) + 0.35 * bump(1.5 + 0.04 * i, 1.65 + 0.04 * i, 1.9 + 0.04 * i, 2.5 + 0.04 * i, t))
    for sx, s in SIDES:
        k = bump(1.5, 1.6, 2.1, 2.4, t) if sx > 0 else bump(4.1, 4.2, 4.8, 5.2, t)
        p.side("frill", sx, 0, 26 * k, 0)
    fins(p, 0.9 * bump(3.0, 3.3, 3.5, 4.0, t) + 0.6 * bump(6.2, 6.4, 6.5, 6.9, t), 5 * wave(2 * u, 0.7))
    p.both("wing_arm", 0, 0, -1.8 * b)
    p.side("wing_arm", -1, 0, 0, 2.2 * wave(2 * u, 0.2)).side("wing_fore", -1, 0, -5 * bump(5.4, 5.7, 5.9, 6.5, t), 0)
    face(p, 2.5 + 2.0 * b, 0.12, 0.3 * bump(1.5, 1.6, 2.0, 2.4, t))
    p.rot("tongue", 3 * wave(4 * u, 0.4))
    for f, a in zip(LEGS, (0.0, 0.5, 0.3, 0.8)):
        grip(p, f, 0.12 + 0.2 * wave(u, a) + 0.5 * bump(6.0, 6.15, 6.3, 6.7, t) * (f == "fore_left"))


def alert(p, t, u):
    """Down on its elbows, dead level, only its eyes and its tail alive."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 3 * u)
    shift(p, 0.7 * wave(u), -7 + 0.4 * b, 3, 1)
    neck(p, 10, 14, 6, -10, -16)
    neck(p, *(0.7 * wave(2 * u, 0.1 * i) for i in range(5)), y=[1.6 * wave(u, 0.05 * i) for i in range(5)])
    breathe(p, b, 0.8)
    frills(p, 1.3 + 0.1 * wave(3 * u))
    spines(p, lambda i: 0.8 + 0.14 * wave(3 * u, 0.03 * i))
    tail(p, lambda i: (2.0, (0, 0, 1, 2, 4, 6, 9, 13)[i] * wave(3 * u, 0.06 * i)))
    fins(p, 0.8 + 0.4 * wave(3 * u, 0.6))
    p.both("wing_arm", 0, 0, -9).both("wing_fore", 0, -14, 0)
    face(p, 1, 0.35, -0.5)
    for f in LEGS:
        grip(p, f, 0.5, 0.6)


def warn(p, t, u):
    """Side-on and arched, everything on end, spitting: as big as it can make itself."""
    b = 0.5 - 0.5 * math.cos(2 * math.pi * 4 * u)
    q = math.sin(2 * math.pi * 24 * u)
    shift(p, 2 * wave(u), 5 + 0.8 * b, 2, 9, 9 + 2 * wave(u, 0.1), 3)
    p.rot("chest", 9, -7)
    p.rot("hips", 13, 5)
    neck(p, 18, 26, 16, -26, -34, y=[-5, -7, -6, -4, -3])
    neck(p, *(1.6 * wave(4 * u, 0.06 * i) for i in range(5)), y=[4 * wave(u, 0.12 + 0.05 * i) for i in range(4)] + [-8 * wave(u, 0.2)], z=[0, 0, 0, 3 * wave(2 * u), 7 * wave(2 * u, 0.05)])
    folded(p, -0.55)
    p.side("wing_arm", 1, 0, 0, -52 - 4 * b).side("wing_arm", -1, 0, 0, -30 - 4 * b)
    for i, (f, _) in enumerate(FINGERS):
        p.both(f, 0, 5 * wave(4 * u, 0.25 + 0.03 * i), -9 + 3 * i + 0.8 * q)
    breathe(p, b, 1.8)
    frills(p, 2.0 + 0.25 * wave(8 * u))
    spines(p, lambda i: 2.0 + 0.12 * q + 0.15 * wave(4 * u, 0.04 * i))
    tail(p, lambda i: (-7 + 1.4 * i, (4 + 2.2 * i) * wave(2 * u, 0.085 * i)))
    fins(p, 1.6 + 0.3 * wave(8 * u))
    face(p, 13 + 5 * b, 1, -1)
    p.rot("tongue", -7).rot("tongue_tip", 10 + 6 * wave(8 * u))
    for f in LEGS:
        grip(p, f, 0.9, 1)
    p.plant("fore_left", -1, 0, 3).plant("fore_right", -1, 0, 7).plant("hind_left", 0, 0, -8).plant("hind_right", 0, 0, -5)


def walk(p, t, u):
    """A prowl: low, long in the stride, shoulder blades rolling, the head held level on the end of it all."""
    E.walk(p, t, u, 31.0, 0.6)
    shift(p, 0, -3.5, 0, 1)
    neck(p, 6, 6, 3, -5, -9)
    neck(p, 0, 0, 0, 0, 0, y=[0, 1.5 * wave(u, 0.4), 2.5 * wave(u, 0.45), 3 * wave(u, 0.5), -5 * wave(u, 0.42)])
    for sx, s in SIDES:
        p.pos("pauldron_" + s, 0, 1.8 * wave(u, 0.4 if sx > 0 else 0.9), 0)
        p.side("wing_arm", sx, 0, 0, 2.6 * wave(u, 0.3 if sx > 0 else 0.8))
    fins(p, 0.3 * wave(2 * u), 6 * wave(u, 0.85))


# ---------------------------------------------------------------- its habits, over STAND
def listen(p, t, u):
    """2.8 s: something, under the stone. The head tips over one way, then right over the other, a frill cupped after it."""
    k = keys(t, (0, 0), (0.16, 1), (1.05, 1), (1.22, -1.25), (2.2, -1.2), (2.6, 0.1), (2.8, 0))
    on = bump(0.02, 0.2, 2.2, 2.75, t)
    neck(p, *(v * on for v in (-6, -5, 0, 4, 12)), y=[1.5 * k, 2 * k, 3 * k, 4 * k, -6 * k], z=[0, 1 * k, 2 * k, 5 * k, 24 * k])
    p.side("frill", 1, 0, 40 * bump(0.1, 0.25, 1.0, 1.2, t), 0).side("frill", -1, 0, 44 * bump(1.2, 1.36, 2.1, 2.5, t), 0)
    spines(p, lambda i: 0.8 * bump(1.22 + 0.03 * i, 1.36 + 0.03 * i, 1.7, 2.4, t))
    p.plant("fore_left", 0, 6 * on, -1 * on, 18 * on)
    grip(p, "fore_left", 0.8 * on)
    shift(p, -3 * on, 0, 1.5 * on, 0, 0, -1.6 * on)
    tail(p, lambda i: (1.5 * on, 0))
    face(p, -1.5 * on, 0, 0.8 * on)


def gnaw(p, t, u):
    """4.4 s: brings a forefoot up to its jaws and worries at a claw."""
    k = bump(0.15, 0.95, 3.3, 4.2, t)
    g = bump(0.95, 1.2, 2.9, 3.3, t)
    s, c = math.sin(2 * math.pi * 2.1 * t), math.sin(2 * math.pi * 4.2 * t)
    shift(p, 4 * k, -3 * k, 4 * k, 3 * k, 4 * k, 2 * k)
    p.plant("fore_right", -2 * k, (21 + g * s) * k, (-22 + g * c) * k, 38 * k)
    grip(p, "fore_right", -0.9 * k + 0.4 * g * s)
    neck(p, *(v * k for v in (12, 24, 30, 27, 30)), y=[v * k for v in (4, 5, 5, 4, 4)], z=[0, 0, 0, 2 * k, 8 * k])
    neck(p, 0, 0, 1.5 * g * s, 2.5 * g * s, 4 * g * c, z=[0, 0, 0, 2 * g * s, 9 * g * s])
    face(p, 9 * k + 7 * g * c, 0.9 * g, -0.4 * g, 0.35 * g)
    frills(p, -0.6 * k + 0.5 * bump(3.2, 3.4, 3.6, 4.1, t))
    tail(p, lambda i: (0, (1 + 0.8 * i) * k * wave(0.9 * t, 0.08 * i)))
    fins(p, 0.8 * g * max(0, wave(0.9 * t, 0.7)))


def bristle(p, t, u):
    """2.2 s: a shiver goes through its mane from the skull back, and out of the tail."""
    def go(at):
        x = t - at
        return bump(0, 0.24, 0.45, 1.0, x), bump(0, 0.15, 0.35, 0.7, x) * math.sin(2 * math.pi * 9 * x)
    spines(p, lambda i: 1.6 * go(0.1 + 0.05 * i)[0] + 0.2 * go(0.1 + 0.05 * i)[1])
    a, s = go(0.15)
    neck(p, *(v * a for v in (-3, -2, 3, 5, 6)), z=[1.2 * s, 1.5 * s, 1.8 * s, 2 * s, 3 * s])
    b, r = go(0.4)
    p.rot("chest", 0, 0, 1.4 * r)
    p.both("wing_arm", 0, 0, -7 * b + 2 * r).both("wing_fore", 0, -10 * b + 3 * r, 0)
    for i, n in enumerate(TAIL):
        p.rot(n, 1.5 * go(0.7 + 0.05 * i)[0], 4 * go(0.7 + 0.05 * i)[1])
    fins(p, 1.8 * go(1.15)[0] + 0.5 * go(1.15)[1])
    frills(p, 1.2 * a + 0.3 * s)
    face(p, 3 * a, 0.4 * a, squint=0.5 * a)


def look_about(p, t, u):
    """3.4 s: three quick looks, as a bird takes them."""
    a = keys(t, (0, 0), (0.18, 1), (0.95, 0.94), (1.12, -0.7), (1.8, -0.72), (1.95, -1.2), (2.8, -1.1), (3.25, 0), (3.4, 0))
    hold = bump(0.05, 0.2, 2.8, 3.3, t)
    neck(p, *(v * hold for v in (-12, -10, 0, 8, 8)), y=[v * a for v in (7, 10, 12, 13, 18)], z=[0, 0, 0, 0, -9 * a])
    shift(p, -2 * a, 1.5 * hold, 0, 0, 2 * a, 0)
    frills(p, 0.9 * hold + 0.8 * bump(1.95, 2.05, 2.3, 2.7, t))
    spines(p, lambda i: 0.6 * hold)
    tail(p, lambda i: (0, -2 * a))
    face(p, 1.5 * hold, 0, 0.5 * hold)


def snap(p, t, u):
    """0.9 s: two bites, the second further."""
    a, b = bump(0.05, 0.2, 0.22, 0.4, t), bump(0.34, 0.52, 0.55, 0.88, t)
    neck(p, *(v * a for v in (9, 5, -3, -8, -6)), y=[2 * a] * 5)
    neck(p, *(v * b for v in (17, 9, -6, -15, -10)), y=[-3 * b] * 5)
    shift(p, 0, -2 * b, -5 * b, 2 * b)
    face(p, 28 * bump(0.0, 0.12, 0.14, 0.21, t) + 36 * bump(0.28, 0.44, 0.47, 0.54, t), a + b, -(a + b))
    frills(p, 1.2 * (a + b))
    spines(p, lambda i: 0.8 * (a + b))


# ---------------------------------------------------------------- in the air
def fly(p, t, u):
    """Quicker and rougher than the Sovereign: deep strokes, the body thrown about under them, the odd one out of true."""
    E.beat(p, u, 1.08, 1.15, 1.2)
    E.heave(p, u, 1.35)
    p.rot("body", 0, 1.2 * wave(u, 0.1), 2.2 * wave(u, 0.3))
    p.side("wing_tip", -1, 0, -5 * bump(0.5, 0.7, 0.8, 0.98, u), 5 * wave(u, 0.6))
    fins(p, 0.5 * wave(u, 0.8))
    breathe(p, 0.5 - 0.5 * math.cos(2 * math.pi * u), 1.4)
    face(p, 5 + 3 * wave(u, 0.2), 0.1)
    p.rot("tongue", 4 * wave(u, 0.4))


def hover(p, t, u):
    HOVER(p, t, u)
    fins(p, 0.9 + 0.4 * wave(u, 0.3))
    neck(p, 4, 3, 0, -3, -4, y=[1.6 * wave(u, 0.1 * i) for i in range(5)])


def glide(p, t, u):
    GLIDE(p, t, u)
    for sx, s in SIDES:  # it has to work for its balance: the torn wing spills air
        p.side("wing_arm", sx, 0, 0, 1.6 * wave(3 * u, 0.2 * sx))
        p.side("web_fore_tip", sx, 5 * wave(17 * u, 0.3 * sx))
    p.rot("body", 0, 0, 1.6 * wave(3 * u, 0.1))
    neck(p, y=[0.5 * wave(2 * u, 0.1 * i) for i in range(5)], z=[0, 0, 0, -0.8 * wave(3 * u, 0.1), -1.6 * wave(3 * u, 0.1)])
    fins(p, 0.5 + 0.5 * wave(2 * u, 0.3), 4 * wave(3 * u, 0.4))


def dive(p, t, u):
    DIVE(p, t, u)
    fins(p, -0.8)
    face(p, 8, 0.5)


E.SHORT = 0.74  # it holds its tail higher, so it falls further
HOVER, GLIDE, DIVE = E.hover, E.glide, E.dive
for fn in (idle, alert, warn, look_about, snap, fly, hover, glide, dive):
    setattr(E, fn.__name__, fn)


def main():
    st = Stage("wild_dragon", LEGS, without=("heart",))
    E.clips(st)
    # its own, over the Sovereign's
    st.clip("walk", 1.5, walk, loop=True, base=STAND)
    st.clip("perch_idle", 8.0, idle, loop=True, base=STAND)
    st.clip("look_about", 3.4, look_about, base=STAND, over=STAND)
    st.clip("snap", 0.9, snap, base=STAND, over=STAND)
    for name, length, fn in (("listen", 2.8, listen), ("gnaw", 4.4, gnaw), ("bristle", 2.2, bristle)):
        st.clip(name, length, fn, base=STAND, over=STAND)
    for name, length, fn, k in (("yawn", 4.2, E.yawn, 1.25), ("sniff", 3.4, E.sniff, 1.3), ("scratch", 3.6, E.scratch, 1.2), ("shake", 1.9, E.shake, 1.15), ("shift_feet", 2.4, E.shift_feet, 1.4)):
        st.clip(name, length / k, quick(fn, k), base=STAND, over=STAND)
    st.write()


if __name__ == "__main__":
    main()
