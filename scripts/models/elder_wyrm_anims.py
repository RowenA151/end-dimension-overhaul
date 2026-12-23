#!/usr/bin/env python3
"""The Elder Wyrm's clips (serpent_stage.py writes the ones it shares with the Wyrm; what the spine does as it swims is
anim/motion/SerpentMotion's).

Who it is: very old, very large and in no hurry at all. Nothing it does is sudden: a look takes three seconds, a stretch five,
and whatever hangs off it is still moving when it has stopped. It nods off in the air and is embarrassed about it. It rubs its
antlers. It hums. With somebody on its back it holds its neck low, out of their sight, and keeps its shoulders still: no clip here
turns body_1 or body_2, which carry the saddle (the ones on the ground and its death do).

Usage (repo root): python3 scripts/models/elder_wyrm_anims.py   (after elder_wyrm.py)
"""
import math

from dragon_stage import Pose, bump, ease, keys, strike, wave
from serpent_stage import LEGS, SIDES, Serpent

st = Serpent("elder_wyrm", links=20, link=5.0, high=8.5, front=-12.0, necks=3, rest_neck=20)
N, FREE = st.n, 3
NONE = Pose()


def brows(p, up, sx=None):
    for s, side in SIDES:
        if sx is None or s == sx:
            p.rot("brow_" + side, -up, 0, 0.4 * up * s)
    return p


def neck(p, x=(0, 0, 0), y=(0, 0, 0), z=(0, 0, 0)):
    for i in range(3):
        p.rot("neck_%d" % (i + 1), x[i], y[i], z[i])
    return p


# ---------------------------------------------------------------- in the air
def hover(p, t, u):
    """Hanging there like something moored: legs treading very slowly, its breath going the length of its throat."""
    b = 0.5 - 0.5 * math.cos(math.tau * u * 2)
    st.tuck(p, 0.36, 13, u * 2)
    st.whiskers(p, u, 13, 2)
    st.mane(p, u, 6, 2)
    st.frills(p, 6 * wave(u * 2, 0.2))
    p.rot("jaw", 2.5 * b).scale("throat", 1, 1 + 0.15 * b, 1)
    p.pos("root", 0, 0.9 * wave(u), 0)
    neck(p, (-4 + 2 * wave(u * 2, 0.08), -2 + 1.6 * wave(u * 2, 0.16), 1.4 * wave(u * 2, 0.24)), (0, 2 * wave(u, 0.1), 2.5 * wave(u, 0.2)))
    p.rot("head", 5 - 2 * wave(u * 2, 0.32), 2.5 * wave(u, 0.3), 2.5 * wave(u, 0.15))
    st.crests(p, 5 * b)
    brows(p, 5 * wave(u, 0.4))
    st.taste(p, t, 2.6, reach=5)
    p.both("tail_fan", 0, 9 * wave(u * 2, 0.4), 8 * wave(u * 2, 0.6))


def swim(p, t, u):
    """Under way: everything that hangs off it lies out behind."""
    st.tuck(p, 1.02, 2.5, u)
    st.whiskers(p, u, 9, 1, back=38, lift=-3)
    st.mane(p, u, 6, 1, lift=20, out=-6)
    st.frills(p, -18 + 3 * wave(u))
    p.rot("jaw", 1.5 + wave(u))
    neck(p, (6, 4 + 1.5 * wave(u, 0.1), 3 + 1.5 * wave(u, 0.2))).rot("head", -10 - 1.5 * wave(u, 0.3))
    st.crests(p, -8 + 3 * wave(u, 0.3))
    brows(p, -3)
    p.both("tail_fan", 0, -8 + 8 * wave(u, 0.4), 10 * wave(u, 0.6))


def carry(p, t, u):
    """Somebody on its back: neck and antlers low, out of their sight, brows up, a glance to its side now and then."""
    neck(p, (15, 9, 4)).rot("head", -24 + 1.2 * wave(u))
    st.mane(p, u, 2, 1, lift=6, out=8)
    st.frills(p, 8)
    st.crests(p, -14)
    brows(p, 7)
    for sx, _ in SIDES:
        p.side("foreleg", sx, x=10, z=6)


# ---------------------------------------------------------------- what it does of its own accord
def look_around(p, t, u):
    k = bump(0, 0.6, 4.1, 5.0, t)
    a = 50 * keys(t, (0.3, 0), (1.25, 1), (2.0, 0.92), (3.1, -1), (3.9, -0.9), (4.9, 0))
    late = 50 * keys(t, (0.5, 0), (1.5, 1), (2.2, 0.92), (3.35, -1), (4.1, -0.9), (5.0, 0))
    neck(p, (-5 * k, -4 * k, -2 * k), (0.2 * a, 0.22 * a, 0.22 * a)).rot("head", 8 * k, 0.5 * late, 0.2 * late)
    st.frills(p, 18 * bump(1.0, 1.3, 1.9, 2.4, t) + 18 * bump(2.8, 3.1, 3.7, 4.3, t))
    brows(p, 16 * bump(1.2, 1.4, 1.9, 2.2, t), -1)
    brows(p, 16 * bump(3.1, 3.3, 3.8, 4.1, t), 1)
    st.taste(p, t, 1.6, 3.4, reach=5)
    st.lids(p, bump(2.25, 2.4, 2.5, 2.7, t))


def stretch(p, t, u):
    """From the nose to the fan, legs spread, the sail up, a yawn in the middle and a shiver at the end of it."""
    k = bump(0, 1.4, 2.8, 4.2, t)
    q = k ** 4 * math.sin(math.tau * 5.2 * t) * bump(1.5, 2.0, 2.7, 3.0, t)
    y = bump(1.0, 1.9, 2.6, 3.4, t)
    neck(p, (-12 * k, -9 * k, -5 * k)).rot("head", -12 * k, 0, 2.5 * q)
    p.rot("jaw", 38 * y).pos("tongue", 0, 0, -4 * y).rot("tongue", -16 * y).scale("throat", 1, 1 + 0.35 * y, 1)
    st.lids(p, bump(0.9, 1.6, 2.7, 3.4, t))
    for i in range(1, N + 1):
        x = bump(0.05 * i, 1.2 + 0.05 * i, 2.4 + 0.05 * i, 3.3 + 0.045 * i, t)
        if i >= FREE:
            p.rot("body_%d" % i, (-3.0 if i < 8 else 1.6) * x, 1.2 * q)
        p.rot("spine_%d" % i, 18 * x + 3 * q)
    for kind, sx, _ in LEGS:
        fore = kind == "foreleg"
        p.side(kind, sx, x=(-62 if fore else 34) * k, z=-20 * k).side(kind + "_low", sx, x=18 * k).side(kind + "_foot", sx, x=(-30 if fore else 28) * k + 5 * q)
    st.frills(p, 28 * k + 5 * q)
    st.crests(p, 26 * k)
    brows(p, 14 * k)
    st.fins(p, -22 * k + 5 * q)
    p.both("tail_fan", 0, 24 * k + 6 * q)


def preen(p, t, u):
    """Round to its own flank, nibbling down a row of scales that lift one after the other."""
    k = bump(0, 0.9, 3.9, 5.0, t)
    q = max(0, math.sin(math.tau * 2.4 * t)) * bump(0.9, 1.2, 3.6, 3.9, t)
    neck(p, (6 * k, 6 * k, 4 * k), (54 * k, 52 * k, 44 * k), (0, 4 * k, 6 * k))
    p.rot("head", 14 * k + 4 * q, 26 * k - 12 * k * keys(t, (0.9, 0), (3.8, 1)), 14 * k).rot("jaw", 13 * q)
    for i in range(FREE, 8):
        p.rot("body_%d" % i, 0, -8 * k)
    for i in range(3, 12):
        a = 0.6 + 0.3 * (i - 3)
        p.rot("spine_%d" % i, 32 * bump(a, a + 0.25, a + 0.45, a + 0.9, t))
    st.lids(p, 0.6 * k)
    st.frills(p, -16 * k)
    st.mane(p, t / 2, 2 * k, lift=-6 * k)
    st.whiskers(p, t / 2, 3 * k, back=24 * k)


def rub(p, t, u):
    """Something under the velvet itches: round to its other flank, and the antlers raked along it, eyes shut."""
    k = bump(0, 1.0, 3.8, 4.8, t)
    q = math.sin(math.tau * 1.25 * t) * bump(1.0, 1.4, 3.5, 3.9, t)
    neck(p, (2 * k, 2 * k, 2 * k + 3 * q), (-48 * k, -46 * k, -36 * k), (0, 8 * k, 12 * k + 3 * q)).rot("head", 34 * k + 9 * q, -10 * k, 24 * k + 6 * q)
    for i in range(FREE, 9):
        p.rot("body_%d" % i, 0, 7 * k, -2.5 * k - 1.2 * q)
    for i in range(3, 10):
        p.rot("spine_%d" % i, 9 * k + 9 * max(0, q))
    st.lids(p, 0.9 * k)
    p.rot("jaw", 6 * k + 4 * q)
    st.frills(p, -14 * k)
    st.mane(p, t * 1.25, 6 * k)
    st.whiskers(p, t * 0.6, 5 * k)
    p.side("hindleg", -1, x=20 * k + 10 * q).side("hindleg_foot", -1, x=14 * q)


def nod(p, t, u):
    """Its eyes close, its head sinks by stages; it starts up, and looks to see whether anybody noticed."""
    s = keys(t, (0.3, 0), (1.2, 0.35), (1.5, 0.3), (2.5, 0.75), (2.8, 0.7), (3.6, 1.0), (3.85, 1.0), (4.1, -0.45), (4.7, 0.05), (5.8, 0))
    g = 24 * keys(t, (4.3, 0), (4.65, 1), (4.95, 1), (5.3, -1), (5.55, -1), (6.0, 0))
    neck(p, (12 * s, 12 * s, 12 * s), (0, 0.2 * g, 0.2 * g)).rot("head", 22 * s, 0.5 * g, 7 * s)
    st.lids(p, 0.45 * ease(0.2, 0.7, t) * (1 - ease(3.85, 3.95, t)) + 0.6 * ease(1.0, 2.4, t) * (1 - ease(3.85, 3.95, t)))
    up = bump(3.86, 4.05, 5.0, 5.9, t)
    brows(p, 22 * up - 8 * max(0, s))
    st.frills(p, 30 * up - 16 * max(0, s))
    st.crests(p, 24 * bump(3.86, 4.08, 4.4, 5.2, t))
    for i in range(FREE, N + 1):
        a = 3.9 + 0.03 * i
        p.rot("body_%d" % i, 1.3 * max(0, s) - 3 * strike(a, a + 0.16, a + 0.9, t)).rot("spine_%d" % i, 18 * strike(a, a + 0.16, a + 0.9, t))
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=-22 * strike(3.88, 4.05, 4.8, t), z=-12 * strike(3.88, 4.05, 4.8, t))


def hum(p, t, u):
    """One long low note: throat full, whiskers and frills shivering with it, and it goes out along the sail to the tail."""
    k = bump(0, 0.9, 3.0, 4.0, t)
    q = math.sin(math.tau * 9 * t)
    neck(p, (-7 * k, -5 * k, -3 * k)).rot("head", -8 * k, 0, 3 * wave(t / 2) * k)
    p.scale("throat", 1 + 0.22 * k, 1 + 0.55 * k + 0.05 * q * k, 1).rot("jaw", 7 * k + 0.8 * q * k)
    st.lids(p, 0.9 * k)
    st.frills(p, 24 * k + 3 * q * k)
    st.whiskers(p, t * 1.5, 5 * k, back=-16 * k, lift=8 * k)
    st.mane(p, t, 3 * k, out=10 * k)
    for i in range(1, N + 1):
        a = 0.5 + 0.07 * i
        p.rot("spine_%d" % i, 26 * bump(a, a + 0.5, a + 1.1, a + 1.9, t) * (1 + 0.25 * wave(t * 1.5, 0.08 * i)))
    p.both("tail_fan", 0, 26 * bump(1.9, 2.4, 3.0, 4.0, t))


def shake(p, t, u):
    for i in range(0, N + 1):
        d = t - 0.15 - 0.055 * i
        q = math.sin(math.tau * 3.3 * d) * bump(0, 0.3, 0.8, 1.5, d)
        if i == 0:
            neck(p, z=(5 * q, 6 * q, 7 * q)).rot("head", 0, 8 * q, 14 * q)
        else:
            if i >= FREE:
                p.rot("body_%d" % i, 0, 2 * q, 5 * q)
            p.rot("spine_%d" % i, 24 * abs(q))
            if "fin_left_%d" % i in st.rig.bones:
                p.rot("fin_left_%d" % i, 0, 0, 20 * q).rot("fin_right_%d" % i, 0, 0, 20 * q)
    k = bump(0.05, 0.35, 1.1, 1.8, t)
    st.lids(p, k)
    st.mane(p, t * 3.3, 16 * k, out=12 * k)
    st.whiskers(p, t * 3.3, 14 * k)
    st.frills(p, 22 * k + 9 * math.sin(math.tau * 3.3 * t) * k)
    p.rot("jaw", 6 * k)


def tail_flick(p, t, u):
    for i in range(9, N + 1):
        a = 0.045 * (i - 9)
        p.rot("body_%d" % i, 0, 9 * (strike(a, 0.4 + a, 1.0 + a, t) - 0.8 * strike(0.55 + a, 0.9 + a, 1.6 + a, t)))
    p.rot("tail_tip", 0, 30 * (strike(0.5, 0.85, 1.4, t) - 0.8 * strike(1.0, 1.35, 2.1, t)))
    p.both("tail_fan", 0, 24 * bump(0.4, 0.8, 1.5, 2.2, t))
    k = bump(0, 0.5, 1.2, 2.0, t)
    neck(p, y=(3 * k, 4 * k, 5 * k)).rot("head", 0, 8 * k, 4 * k)


def yawn(p, t, u):
    k, late = bump(0, 1.0, 1.9, 3.0, t), bump(0.2, 1.2, 2.0, 3.0, t)
    neck(p, (-6 * k, -5 * k, -5 * k)).rot("jaw", 42 * k).rot("head", -17 * k, 0, 9 * late)
    p.pos("tongue", 0, 0, -4.4 * late).rot("tongue", -22 * late)
    st.lids(p, 1.1 * k)
    brows(p, 15 * k)
    st.frills(p, -12 * k + 26 * bump(2.0, 2.3, 2.5, 3.0, t))
    st.whiskers(p, t, 0, back=-20 * k, lift=10 * k)
    p.scale("throat", 1, 1 + 0.4 * k, 1)
    p.rot("jaw", 7 * bump(2.72, 2.8, 2.84, 2.93, t))


# ---------------------------------------------------------------- what others make it do
def eat(p, t, u):
    """Coral Dust from its rider's hand: round and back to them, lips first; chewed at length; it goes down the whole neck."""
    k = bump(0, 0.55, 0.95, 1.7, t)
    chew = max(0, math.sin(math.tau * 2.6 * t)) * bump(1.0, 1.15, 2.0, 2.2, t)
    neck(p, (-10 * k, -8 * k, 2 * k), (34 * k, 40 * k, 40 * k), (0, 6 * k, 8 * k)).rot("head", 14 * k, 34 * k, 10 * k + 5 * chew)
    p.rot("jaw", 26 * bump(0.4, 0.68, 0.76, 0.9, t) + 11 * chew).rot("lip", -12 * bump(0.4, 0.65, 0.8, 1.0, t))
    st.taste(p, t, 0.42, reach=5)
    st.lids(p, 0.8 * bump(1.1, 1.5, 2.3, 2.7, t))
    p.scale("throat", 1 + 0.3 * bump(2.05, 2.25, 2.35, 2.6, t), 1 + 0.45 * bump(2.05, 2.25, 2.35, 2.6, t), 1)
    st.frills(p, 18 * k + 14 * bump(2.2, 2.4, 2.5, 2.8, t))
    brows(p, 14 * k)
    st.whiskers(p, t, 4 * k, back=-14 * k)


def refuse(p, t, u):
    """Not here, where nothing holds it up: head away and high, a snort, a slow shake."""
    k = bump(0, 0.35, 1.3, 2.0, t)
    q = math.sin(math.tau * 1.7 * (t - 0.3)) * bump(0.3, 0.5, 1.2, 1.6, t)
    neck(p, (-10 * k, -7 * k, -3 * k), (-12 * k, -14 * k, -10 * k + 5 * q)).rot("head", 10 * k, -8 * k + 16 * q, 7 * q)
    p.rot("jaw", 9 * bump(0.25, 0.35, 0.45, 0.6, t)).scale("throat", 1, 1 + 0.4 * bump(0.1, 0.25, 0.32, 0.5, t), 1)
    st.frills(p, -26 * k)
    st.lids(p, 0.7 * k)
    brows(p, -12 * k)
    st.crests(p, 14 * k)
    st.mane(p, t * 1.7, 7 * k)


def rebuke(p, t, u):
    """Struck: it draws its neck back into itself and fills, throat like a sack, frills flat, brows down on whoever it was (1.8 s);
    then the head goes out and it blows, every whisker and frill streaming ahead of it, till it is empty (0.7 s)."""
    k, out = bump(0, 1.5, 1.72, 1.84, t), bump(1.74, 1.86, 2.4, 3.0, t)
    q = math.sin(math.tau * 11 * t) * bump(0.9, 1.6, 1.7, 1.82, t)
    neck(p, (-24 * k + 15 * out, -19 * k + 11 * out, -10 * k + 5 * out)).rot("head", 36 * k - 20 * out + 0.8 * q, 0, 0)
    p.rot("jaw", 15 * k + 34 * out).scale("throat", 1 + 0.45 * k, 1 + 1.1 * k + 0.06 * q, 1)
    p.pos("tongue", 0, 0, -2.5 * out)
    st.frills(p, -28 * k + 34 * out + 4 * math.sin(math.tau * 8 * t) * out)
    st.crests(p, 24 * k - 10 * out)
    brows(p, -16 * k - 9 * out)
    st.whiskers(p, t * 2, 6 * out, back=22 * k - 40 * out, lift=6 * k)
    st.mane(p, t * 2, 5 * out, out=16 * k)
    for i in range(1, N + 1):
        a = 0.2 + 0.05 * i
        p.rot("spine_%d" % i, 30 * bump(a, a + 0.5, 1.75 + 0.02 * i, 2.3 + 0.03 * i, t))
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=-20 * k + 14 * out, z=-14 * k).side(kind + "_foot", sx, x=-14 * k)
    p.both("tail_fan", 0, 22 * bump(1.2, 1.7, 2.0, 2.8, t))


def tame(p, t, u):
    """Taken: its head goes up and back, every frill, fin and scale of the sail opens in turn from there to the fan, and it settles with
    a long breath out."""
    k = bump(0, 0.8, 2.6, 4.0, t)
    neck(p, (-13 * k, -10 * k, -7 * k)).rot("head", -8 * k, 0, 9 * k * wave(t / 1.6))
    p.rot("jaw", 18 * bump(0.5, 0.9, 1.8, 2.5, t) + 6 * bump(3.0, 3.2, 3.4, 3.8, t))
    p.scale("throat", 1 + 0.2 * k, 1 + 0.4 * k, 1)
    st.frills(p, 40 * k + 4 * wave(t * 3) * k)
    st.crests(p, 32 * k)
    brows(p, 18 * k)
    st.lids(p, 0.85 * bump(1.2, 1.7, 2.8, 3.6, t))
    st.whiskers(p, t, 9 * k, back=-24 * k, lift=10 * k)
    st.mane(p, t, 8 * k, out=20 * k)
    for i in range(1, N + 1):
        a = 0.35 + 0.075 * i
        x = bump(a, a + 0.5, a + 1.3, a + 2.0, t)
        p.rot("spine_%d" % i, 34 * x)
        if i >= FREE:
            p.rot("body_%d" % i, 0, 5 * x * wave(t * 0.8, 0.09 * i), 3 * x * wave(t * 0.8, 0.09 * i + 0.25))
        if "fin_left_%d" % i in st.rig.bones:
            p.rot("fin_left_%d" % i, 0, 0, -26 * x).rot("fin_right_%d" % i, 0, 0, 26 * x)
    p.both("tail_fan", 0, 30 * bump(1.9, 2.4, 3.2, 4.1, t))
    for kind, sx, _ in LEGS:
        p.side(kind, sx, x=-24 * k, z=-16 * k).side(kind + "_foot", sx, x=-16 * k)


HABITS = dict(look_around=(5.0, look_around), stretch=(4.6, stretch), preen=(5.0, preen), rub=(4.8, rub), nod=(6.0, nod), hum=(4.2, hum), shake=(2.8, shake),
              tail_flick=(2.7, tail_flick), yawn=(3.0, yawn), eat=(2.9, eat), refuse=(2.0, refuse), tame=(4.4, tame), rebuke=(3.0, rebuke))


def main():
    st.clip("hover", 6.4, hover, loop=True)
    st.clip("swim", 2.4, swim, loop=True)
    st.clip("carry", 3.2, carry, loop=True, over=NONE)
    for name, (length, fn) in HABITS.items():
        st.clip(name, length, fn, over=NONE)
    st.common(floor=4.5, bend=32, layer=8.2, turns_up=1.05, neck=[(-34, -8, 0), (-66, -2, 0), (-96, 5, 0), (-124, 12, -12)], slow=1.35, size=0.8)
    st.write()


if __name__ == "__main__":
    main()
