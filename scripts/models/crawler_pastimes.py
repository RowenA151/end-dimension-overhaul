#!/usr/bin/env python3
"""What the Crawlers, the Rasp and the Knucklebone do with themselves and with their own kind (alive/antic/CrawlerPastimes), and how
they stand about: longer main idles and new variations of them. Everything begins and ends on the first pose of the main idle, which
stays as it was. The hunters and the Chorus Crawler are made with crawler_moods.py's Mood, the other two with moments.Moments.

    OPENBLAS_NUM_THREADS=1 python3 scripts/models/crawler_pastimes.py [seam|chime|chainbound|chorus|rasp|crab ...] [--only clip,clip]
Run after the creatures' own scripts, which start their files afresh. Directions: +X nose-down, -Y to its left; feet (outward, up, forward) px.
"""
import math
import sys

from animlib import TAU, bump, write
from crawler_antics import ONLY, Hunter, at, chain, path, ring, tremble, turned
from crawler_moods import PAIR, arc, fangs, plus, rot, snap
from posekit import ss, sst, window


def held(t, a, b, c, d):
    """0 to 1 over a..b, held, and back over c..d, soft at all four."""
    return sst(a, b, t) * (1 - sst(c, d, t))


def spot(m, k, x, y, z):
    """Leg k's foot at x (outward from the middle), y, z of the model."""
    f = m.feet[k]
    s = m.sides[k]
    return s * f[0] + x, y - f[1], f[2] - z


def climb(t, a, b, k, rate=4.2, reach=2.6, way=1):
    """A foot going up a wall (or down, way -1) while a..b: three and three, each back along the wall as the body goes by it."""
    w = window(t, a, a + .12, b - .12, b)
    u = (t * rate + (0 if (k + k // 3) % 2 else .5)) % 1
    f = 1 - 2 * u / .6 if u < .6 else -1 + 2 * ss(.6, 1, u)
    return 0, w * 2.6 * (math.sin(math.pi * (u - .6) / .4) if u > .6 else 0), way * w * reach * f


def add3(*v):
    return tuple(sum(c) for c in zip(*v))


# ====================================================================== all three hunters: how they stand about
# How each hunter spends its main idle: [how much, from, there, until, gone] for its weight and its looks (+ to its left), and [from, until, where] for a foot
STAND = {
    "spines": dict(long=10.0, breaths=4, lean=((1, .9, 1.9, 3.7, 4.9), (-.8, 5.6, 6.7, 8.3, 9.4)), look=((1, 1.3, 1.55, 2.5, 2.75), (-.55, 2.6, 2.85, 3.4, 3.9), (-1, 6.2, 6.5, 7.9, 8.4)),
                   low=((1, 3.9, 4.7, 5.2, 6.1),), work=(.62, .84, 4.55, 7.3, 7.48), tap=(6.75, 6.95, 7.4), feet={3: (1.5, 5.0, (1.1, 0, .9)), 1: (4.3, 8.9, (.9, 0, -.8)), 5: (6.4, 9.2, (1.2, 0, .7))}),
    "crystals": dict(long=12.0, breaths=4, lean=((-1, 1.8, 3.4, 6.2, 7.6), (.6, 8.4, 9.4, 10.4, 11.4)), look=((-.7, .7, 1.1, 1.9, 2.4), (.9, 4.2, 4.7, 6.6, 7.3), (-.4, 9.0, 9.3, 9.9, 10.4)),
                     low=((.7, .2, .8, 1.6, 2.2), (1, 7.0, 8.0, 8.5, 9.4)), work=(2.9, 6.0, 6.3, 10.9), shiver=(3.5, 9.6), feet={0: (2.0, 7.4, (1.6, 0, .6)), 4: (3.1, 10.2, (1.2, 0, -.9)), 2: (8.6, 11.2, (1.3, 0, .8))}),
    "chain": dict(long=11.0, breaths=5, lean=((.9, 3.0, 3.9, 5.2, 6.0), (-1, 6.0, 6.8, 9.2, 10.4)), look=((-1, 1.0, 1.4, 1.9, 2.1), (1, 2.0, 2.35, 3.9, 4.3), (-1.1, 7.0, 7.25, 8.9, 9.4)),
                  low=((1.2, 5.0, 5.7, 6.4, 7.0),), work=(4.0, 4.2, 4.4, 8.2, 9.9), clink=(3.3, 7.05), feet={5: (2.9, 6.3, (1.4, 0, -1.2)), 3: (3.6, 9.6, (1.2, 0, 1.0)), 1: (6.7, 10.1, (1.0, 0, 1.1))}),
}


def standing(h, big, quick, itch):
    """The main idle, one that nearly falls asleep, and one with an itch. big: how far it moves; itch: the hind leg that sees to it."""
    m, dress = h.m, h.dress
    links = lambda f: chain(lambda k: 0, f) if h.extra == "chain" else {}

    # Seconds of nothing: breath that comes unevenly, weight let over to one side and held there, a foot set down afresh, a look that
    # stops half way, the hind part answering late. Each kind has its own hours for it, and one small thing of its own.
    q = STAND[h.extra]
    L = q["long"]
    all_of = lambda rows, t, late=0, slow=1: sum(r[0] * held(t, r[1] + late, r[2] + late * slow, r[3] + late, min(r[4] + 1.5 * late, L - .1)) for r in rows)

    def pose(t):
        breath = (.5 - .5 * math.cos(TAU * t * q["breaths"] / L)) * (1 + .35 * math.sin(TAU * t / L))
        side, late, see, low = all_of(q["lean"], t), all_of(q["lean"], t, .3, 1.7), all_of(q["look"], t), all_of(q["low"], t)
        work = sum(bump(c, .09)(t) for c in q["work"])
        tap = sum(bump(c, .07)(t) for c in q.get("tap", ()))
        shiver = sum(ring(t, c, 7, .3) for c in q.get("shiver", ()))
        return plus(at("body", (1.5 * big * side, -.55 * abs(side) + .55 * breath - .7 * low, .5 * low), (1.4 * low - .9 * breath, -3.0 * big * late, 2.6 * big * late + .8 * shiver)),
                    {"head": rot(-1.5 * breath + 6 * low - 3 * abs(see) + 4 * tap, -17 * see, -7 * see), "abdomen": rot(2.6 * breath * (1 + .4 * late) - 3 * low, 6 * big * late, -2 * late + 3 * shiver), "spinnerets": rot(9 * bump(.53 * L, .2)(t))},
                    fangs(9 * work), dress(.12 * breath, .25 * late + 1.1 * shiver), links(lambda k: 3.5 * all_of(q["lean"], t, .5 + .14 * k, 1.4) + 5 * sum(ring(t, c + .05 * k, 4, .25) for c in q.get("clink", ()))))

    def foot(t, k):
        if k == 0 and "tap" in q:
            c = q["tap"]
            return path(t, (c[0] - .45, c[0] - .2, (.4, 2.4, 1.6)), *[v for i in c for v in ((i, i + .04, (.4, 0, 1.6)), (i + .05, i + .14, (.4, 1.8, 1.6)))][:-1], (c[-1] + 1.3, c[-1] + 1.55, (0, 0, 0)), lift=1.2)
        r = q["feet"].get(k)
        return path(t, (r[0], r[0] + .24, r[2]), (r[1], r[1] + .26, (0, 0, 0)), lift=1.9) if r else (0, 0, 0)
    h.add("idle", L, pose, foot, rate=20)

    # Falling asleep on its feet: it sinks, a notch at a time, the head goes; it is gone; a leg gives way under it, and it is up, all
    # eyes, as if nothing had been. Then it lets its breath out.
    def pose(t):
        n = .36 * sst(.3, 1.2, t) + .3 * sst(1.6, 2.5, t) + .34 * sst(2.9, 3.8, t)
        up = snap(t, 4.5, .09, .16)
        w = n * (1 - up)
        slip = bump(4.38, .13)(t)
        wide = up * (1 - sst(5.7, 6.5, t))
        see = snap(t, 4.95, .1, .1) * (1 - ss(5.4, 5.5, t)) - snap(t, 5.42, .1, .1) * (1 - ss(5.9, 6.3, t))
        out = bump(6.75, .35)(t)
        return plus(at("body", (-1.0 * w - 2.0 * slip, -2.0 * w + 1.5 * wide - 1.2 * slip - .9 * out, .5 * w), (3 * w - 7 * wide, 0, -4 * w - 7 * slip)),
                    {"head": rot(13 * w - 11 * wide + 4 * out, -18 * see + 5 * w, 9 * w - 5 * see), "abdomen": rot(-2.5 * w + 9 * wide - 3 * out, 5 * w - 4 * see)}, fangs(-3 * w + 13 * wide * (1 - ss(4.8, 5.3, t)) + 8 * out, 22 * w),
                    dress(-.5 * w + 1.0 * wide, .8 * ring(t, 4.5, 8, .16)), links(lambda k: 9 * ring(t, 4.5 + .03 * k, 4, .22)))

    def foot(t, k):
        if k == (4 if itch == 2 else 1):
            s = sst(4.25, 4.42, t) * (1 - ss(4.5, 4.62, t))
            return 3.0 * s, 1.6 * arc(t, 4.48, 4.66), 0
        if PAIR[k] == 1:
            return path(t, (4.5 + .03 * k, 4.66 + .03 * k, (.8, 0, 1.4)), (6.2 + .1 * k, 6.45 + .1 * k, (0, 0, 0)), lift=2.2)
        return 0, 0, 0
    h.add("idle_drowse", 7.4, pose, foot)

    # An itch somewhere under the plates of its back: a hind leg comes over for it, in quick bursts, and it isn't there; it twists round
    # after it; there; and the leg stays up a moment, forgotten, before it is put down.
    s = m.sides[itch]
    BURST = ((.75, 1.35), (1.85, 2.3), (3.2, 4.35))

    def pose(t):
        w = held(t, .15, .6, 4.9, 5.5)
        turn = held(t, 2.35, 2.9, 4.4, 5.0)
        on = sum(window(t, a, a + .06, b - .06, b) for a, b in BURST)
        q = math.sin(TAU * 7 * quick * t) * on
        good = held(t, 3.3, 3.7, 4.3, 4.8)
        return plus(at("body", (-2.0 * s * w, -.5 * w + .3 * q, -.4 * w), (2 * w, 4 * s * turn, 7 * s * w + 1.0 * q)),
                    {"head": rot(5 * turn + 5 * good, -9 * s * w - 17 * s * turn, 13 * s * good), "abdomen": rot(3 * w - 5 * good, 15 * s * turn, 9 * s * w + 1.8 * q)}, fangs(4 * w + 7 * good), dress(.2 * w, .4 * q), links(lambda k: 7 * s * turn + 2 * q))

    def foot(t, k):
        if k != itch:
            return 0, 0, 0
        w = held(t, .2, .6, 5.0, 5.4)
        on = sum(window(t, a, a + .06, b - .06, b) for a, b in BURST)
        q = math.sin(TAU * 7 * quick * t + .8) * on
        turn = held(t, 2.35, 2.9, 4.4, 4.9)
        x, y, f = spot(m, k, 4.2 - 1.2 * turn, (11.4 if h.extra == 'spines' else 12.6) + .8 * turn, 6.0 - 2.0 * turn)
        return x * w, (y + 1.3 * q) * w, (f + 2.0 * q) * w
    h.add("idle_itch", 5.7, pose, foot, rate=50)


# ====================================================================== Seam Crawler
def seam():
    h = Hunter("seam_crawler", "spines")
    m, dress = h.m, h.dress
    standing(h, 1.0, 1.0, 2)

    # Something in the rock. All of it stops; one forefoot is laid on the ground to feel for it, the head goes over on that side; there
    # it is again, on the other side; and then it wasn't anything.
    def pose(t):
        w = snap(t, .2, .1, .1) * (1 - sst(5.0, 5.7, t))
        one, two = held(t, .7, 1.1, 2.7, 2.85), held(t, 2.8, 2.95, 4.5, 5.1)
        press = bump(1.5, .1)(t) + bump(2.0, .1)(t) + bump(3.5, .12)(t)
        return plus(at("body", (1.6 * one - 2.0 * two, -1.4 * w - .4 * press, -.6 * w), (3 * w, -4 * one + 9 * two, 3 * one - 4 * two)),
                    {"head": rot(5 * w, -14 * one + 20 * two, -27 * one + 30 * two), "abdomen": rot(-2 * w, 8 * one - 12 * two)}, fangs(5 * press), dress(-.7 * w + .9 * two))

    def foot(t, k):
        if k == 0:
            return path(t, (.6, .95, (-1, 5, 5)), (1.0, 1.2, (-1, 0, 6)), (1.42, 1.5, (-1, .8, 6)), (1.5, 1.56, (-1, 0, 6)), (4.9, 5.2, (0, 0, 0)))
        if k == 3:
            return path(t, (2.78, 2.98, (1.5, 6, 3)), (3.3, 3.44, (1.5, 0, 4)), (5.1, 5.4, (0, 0, 0)))
        return 0, 0, 0
    h.add("idle_hark", 5.8, pose, foot)

    # On the brink. A long foreleg goes out over the drop and feels about for something to stand on; the other one; it leans further, and
    # further; its weight goes over; a scramble, and it is back, flat, all six feet dug in. After a while the head comes out again.
    SLIP = 3.3

    def pose(t):
        out = held(t, .2, .9, SLIP + .1, SLIP + .3)
        more = sst(1.9, 3.1, t) * (1 - ss(SLIP + .16, SLIP + .34, t))
        fall = bump(SLIP + .06, .15)(t)
        back = snap(t, SLIP + .16, .16, .12) * (1 - sst(4.6, 5.5, t))
        peer = held(t, 4.7, 5.4, 6.5, 7.1)
        look = held(t, 5.4, 5.6, 5.95, 6.1) - held(t, 6.0, 6.2, 6.5, 6.9)
        grope = math.sin(TAU * t / .62) * out
        pant = math.sin(TAU * t / .3) * held(t, SLIP + .45, SLIP + .6, 4.4, 4.9)
        return plus(at("body", (.9 * grope, .6 * out - 1.8 * more - 1.8 * fall - 2.5 * back + .3 * pant - .8 * peer, -2.2 * out - 3.4 * more - 1.6 * fall + 3.4 * back - 1.6 * peer), (3 * out + 6 * more + 11 * fall - 5 * back + 3 * peer, 3 * grope, -3 * grope)),
                    {"head": rot(10 * out + 8 * more + 5 * fall - 14 * back + 20 * peer, -7 * grope - 15 * look, -5 * grope - 24 * look), "abdomen": rot(3 * out + 12 * more + 24 * fall - 5 * back, -5 * grope), "spinnerets": rot(12 * fall)},
                    fangs(4 * out + 26 * fall + 5 * pant), dress(.3 * out + 1.1 * fall - .7 * back, ring(t, SLIP + .3, 9, .15)))

    def foot(t, k):
        if PAIR[k] == 1:
            g = lambda x: (-2.5 + 2.2 * math.sin(TAU * t / .62), 9.5 + 2.0 * math.sin(TAU * t / .31 + 1), 11 + 1.5 * math.sin(TAU * t / .62 + 1.3))
            w = held(t, .5, .9, 1.4, 1.7) + held(t, 2.5, 2.8, SLIP + .16, SLIP + .3) if k == 0 else held(t, 1.55, 1.95, 2.3, 2.6)
            fl = window(t, SLIP - .04, SLIP + .04, SLIP + .16, SLIP + .28)
            p = tuple(x * min(1, w) for x in g(t))
            x = path(t, (SLIP + .2, SLIP + .36, (3.0, 0, -1.5)), (5.4 + .2 * (k > 0), 5.7 + .2 * (k > 0), (0, 0, 0)))
            return p[0] + x[0], max(0, p[1] + x[1] + 7 * fl * (1 if k else .3)), p[2] + x[2]
        q = (3.2, 0, -.6) if PAIR[k] == 2 else (1.6, 0, 1.2)
        c = SLIP + .1 + .04 * (k % 3)
        return path(t, (c, c + .15, q), (5.1 + .16 * k, 5.35 + .16 * k, (0, 0, 0)), lift=2.4)
    h.add("edge_feel", 7.4, pose, foot, rate=40)

    # Each long foreleg is drawn through the fangs, slowly, from the knee down, turned, and drawn again; the second one tastes of
    # something, and is flicked off. Then the hind pair wring each other out over its back.
    DRAW = ((.7, 1.35), (1.55, 2.15), (3.2, 3.75))

    def pose(t):
        a, b = held(t, .1, .6, 2.3, 2.6), held(t, 2.6, 3.0, 4.2, 4.5)
        d = sum(window(t, x, x + .1, y - .1, y) for x, y in DRAW)
        flick = bump(4.02, .12)(t)
        hind = held(t, 4.5, 4.95, 6.3, 6.8)
        wr = math.sin(TAU * 2.6 * t) * held(t, 4.9, 5.05, 6.1, 6.3)
        nod = sum(ss(x, y, t) * (1 - ss(y, y + .2, t)) for x, y in DRAW)
        return plus(at("body", (-1.6 * (a - b), .8 * (a + b) - 1.0 * hind, 1.6 * (a + b) - 1.6 * hind), (-13 * (a + b) - 6 * flick + 10 * hind, 0, -8 * (a - b) + 2.5 * wr)),
                    {"head": rot(11 * (a + b) + 13 * nod - 18 * flick - 8 * hind, -15 * (a - b), -11 * (a - b) + 9 * nod), "abdomen": rot(5 * (a + b) - 6 * hind + 1.5 * wr, 5 * (a - b) + 4 * wr)},
                    fangs((7 + 6 * math.sin(TAU * 4 * t)) * d + 20 * flick), dress(.2 * (a + b) - .4 * hind, .4 * wr))

    def foot(t, k):
        if PAIR[k] == 1:
            w, dr = (held(t, .15, .6, 2.25, 2.55), DRAW[:2]) if k == 0 else (held(t, 2.6, 2.95, 4.15, 4.4), DRAW[2:])
            u = sum(ss(x, y, t) * (1 - ss(y, y + .2, t)) for x, y in dr)
            x, y, f = spot(m, k, 1.6 + 1.2 * u, 7.0 - 2.2 * u, -11.5 - 3.5 * u)
            fl = bump(4.02, .12)(t) if k else 0
            return x * w + 5 * fl, max(0, y * w + 7 * fl), f * w + 3 * fl
        if PAIR[k] == 3:
            w = held(t, 4.55 + .06 * (k > 2), 4.95, 6.3, 6.7 + .06 * (k > 2))
            wr = math.sin(TAU * 2.6 * t + (0 if k < 3 else math.pi)) * held(t, 4.9, 5.05, 6.1, 6.3)
            x, y, f = spot(m, k, 1.8 + .5 * wr, 15.0 + 1.6 * wr, 9.5 + 1.2 * wr)
            return x * w, y * w, f * w
        return (1.6 * window(t, 4.5, 4.7, 6.5, 6.7), 1.2 * (arc(t, 4.5, 4.7) + arc(t, 6.5, 6.7)), 1.4 * window(t, 4.5, 4.7, 6.5, 6.7))
    h.add("foot_clean", 7.0, pose, foot, rate=40)

    # Up the wall (the game carries it): feels for it, climbs, and hangs there; the hind feet draw thread from its spinnerets and dab it
    # on the rock to one side, to the other; it tries whether that holds with its weight, and comes down backwards.
    UP, TOP, DOWN, END = 1.0, 2.2, 7.4, 8.6

    def pose(t):
        see = held(t, .05, .4, .8, 1.1)
        go = window(t, UP, UP + .15, TOP - .1, TOP + .05) + window(t, DOWN, DOWN + .15, END - .1, END)
        sw = math.sin(TAU * 2.1 * t) * go
        x = held(t, 2.7, 3.1, 3.9, 4.3) - held(t, 4.3, 4.7, 5.4, 5.8)
        dab = bump(3.45, .12)(t) + bump(3.75, .1)(t) + bump(4.98, .12)(t) + bump(5.25, .1)(t)
        test = held(t, 5.8, 6.0, 6.15, 6.25) + 1.2 * held(t, 6.4, 6.6, 6.8, 6.95)
        still = held(t, 2.3, 2.6, 7.0, 7.4)
        back = held(t, 6.95, 7.2, 8.2, 8.6)
        return plus(at("body", (.8 * sw - 2.0 * x, 1.0 * see - .5 * still - 1.0 * dab + 2.2 * test, 1.2 * see + 1.3 * test), (-9 * see + 3 * dab - 5 * test, 4 * sw + 14 * x, 5 * x)),
                    {"head": rot(-9 * see - 4 * test, -5 * sw + 9 * x - 24 * back, 12 * back), "abdomen": rot(4 * see - 9 * dab + 5 * test, -5 * sw + 26 * x), "spinnerets": rot(-24 * abs(x) - 12 * dab)}, fangs(5 * see + 10 * test), dress(.2 * still + .5 * test, .5 * ring(t, 6.2, 8, .12) + .5 * ring(t, 6.9, 8, .12)))

    def foot(t, k):
        p = add3(climb(t, UP, TOP, k), climb(t, DOWN, END, k, way=-1))
        if PAIR[k] == 1:
            w = held(t, .1 + .2 * (k > 0), .4 + .2 * (k > 0), .65 + .1 * (k > 0), .85 + .1 * (k > 0))
            return p[0] - 1.5 * w, p[1] + (8 + 2 * math.sin(TAU * t / .4)) * w, p[2] + 6 * w
        if PAIR[k] == 3:
            a, b = (2.75, 4.2) if k == 2 else (4.35, 5.75)
            w = held(t, a, a + .35, b - .3, b)
            pull = math.sin(TAU * 1.7 * (t - a)) * w
            x, y, f = spot(m, k, 3.2 + 2.2 * max(0, pull), 7.5 + 3.5 * pull, 15 + 2 * pull)
            return p[0] + x * w, max(0, p[1] + y * w), p[2] + f * w
        return p
    h.add("wall_thread", 8.8, pose, foot, rate=40)

    # A crack at the foot of the wall: in with a foreleg, a bit further, something moves in there; and now the foot won't come out. It
    # pulls; it sets its feet and pulls; it comes free all at once and sits down on its hind end, and looks at the foot.
    FREE = 4.0

    def pose(t):
        lean = held(t, .1, .6, 2.0, 2.2)
        poke = bump(.95, .13)(t) + bump(1.35, .13)(t) + 1.3 * bump(1.8, .16)(t)
        start = snap(t, 2.1, .08, .1) * (1 - ss(2.3, 2.5, t))
        pull = held(t, 2.4, 2.6, 2.85, 3.0) + 1.5 * held(t, 3.3, 3.55, FREE - .06, FREE)
        strain = tremble(t, 13, 3.45, 3.6, FREE - .08, FREE)
        off = snap(t, FREE, .12, .2) * (1 - sst(5.0, 5.7, t))
        see = held(t, 4.4, 4.7, 5.7, 6.2)
        return plus(at("body", (-1.5 * lean, -1.6 * lean + .8 * pull - 1.0 * off, -2.2 * lean - 1.1 * poke + 2.6 * pull + 4.4 * off), (5 * lean - 6 * pull - 19 * off, 4 * lean + strain, -4 * lean + .8 * strain)),
                    {"head": rot(4 * lean - 9 * start - 4 * pull + 4 * off + 14 * see, 9 * lean - 10 * see, 17 * lean * (1 - pull) - 14 * see), "abdomen": rot(3 * lean + 6 * pull + 13 * off, -5 * lean + 2 * strain)},
                    fangs(5 * poke + 16 * pull + 22 * bump(FREE + .08, .12)(t) + 5 * see), dress(.2 * lean + .5 * pull + .9 * off, .6 * strain + ring(t, FREE + .1, 9, .15)))

    def foot(t, k):
        if k == 0:
            q = path(t, (.15, .55, (-2, 8, 8)), (.85, .95, (-2, 7.4, 11)), (1.0, 1.15, (-2, 8, 8.5)), (1.25, 1.35, (-2, 7.4, 11.5)), (1.45, 1.62, (-2, 8, 9)), (1.7, 1.82, (-2.4, 7.4, 13)),
                     (FREE - .02, FREE + .12, (0, 21, 1)), (4.35, 4.7, (-4.5, 12, 4)), (5.75, 6.1, (0, 0, 0)))
            r = held(t, 4.75, 4.9, 5.5, 5.7)
            return q[0] + 1.4 * r * math.sin(TAU * t / .45), q[1], q[2] + r * math.sin(TAU * t / .45 + 1)
        if k == 3:
            q = path(t, (2.35, 2.5, (1.5, 0, 2.6)), (5.2, 5.45, (0, 0, 0)))
            return q[0], q[1] + 9 * arc(t, FREE, FREE + .4), q[2]
        c = 3.05 + .07 * (k % 3)
        return path(t, (c, c + .16, (1.6, 0, 1.6)), (5.3 + .05 * k, 5.5 + .05 * k, (0, 0, 0)))
    h.add("crack_stuck", 6.4, pose, foot, rate=40)

    # It has scraped up a puff of dust, and the dust moves. So it is stalked: down, hind end working, both forefeet clapped on it at
    # once; held there; one is lifted for a careful look under it; the other. Nothing. It wipes them.
    HIT = 2.95

    def pose(t):
        scr = bump(.35, .1)(t) + bump(.62, .1)(t)
        see = snap(t, .85, .1, .1) * (1 - ss(1.3, 1.5, t))
        low = held(t, 1.3, 1.8, HIT - .2, HIT - .1)
        work = tremble(t, 4.4, 1.9, 2.05, HIT - .4, HIT - .22)
        up = bump(HIT - .12, .13)(t)
        on = snap(t, HIT, .06, .12) * (1 - sst(5.0, 5.4, t))
        a, b = held(t, 3.55, 3.8, 4.15, 4.35), held(t, 4.3, 4.5, 4.8, 5.05)
        hm = held(t, 5.1, 5.35, 5.7, 6.1)
        return plus(at("body", (1.0 * work + 1.2 * (a - b), -1.2 * low + 3.4 * up - 1.6 * on, 1.8 * low - 3.2 * on + .8 * see), (11 * low - 24 * up + 7 * on - 5 * see - 6 * hm, 6 * work, 3 * work + 4 * (a - b))),
                    {"head": rot(-15 * low + 8 * up + 11 * on - 10 * see + 4 * scr - 6 * hm, -4 * work - 14 * (a - b) + 20 * hm, 22 * (a - b)), "abdomen": rot(16 * low + 14 * up - 2 * on, -12 * work), "spinnerets": rot(9 * low)},
                    fangs(6 * low + 24 * up - 4 * on + 7 * (a + b)), dress(.7 * low + .4 * up - .3 * on, .5 * work + ring(t, HIT, 9, .1)))

    def foot(t, k):
        if PAIR[k] == 1:
            s = 0 if k else 1
            q = path(t, (.18, .32, (-1, 1.5, 5)), (.32, .42, (-1, 0, 1)), (.46, .58, (-1, 1.5, 5)), (.58, .7, (-1, 0, 1)), (1.3, 1.6, (1, 0, 3)), (HIT - .24, HIT - .1, (-3, 16, 8)), (HIT - .09, HIT, (-6, 0, 8))) if s else \
                path(t, (1.4, 1.7, (1, 0, 3)), (HIT - .24, HIT - .1, (-3, 16, 8)), (HIT - .09, HIT, (-6, 0, 7)))
            w = held(t, 3.55, 3.75, 4.12, 4.3) if s else held(t, 4.3, 4.5, 4.8, 5.0)
            z = ss(5.3 + .2 * k / 3, 5.6 + .2 * k / 3, t)
            return q[0] * (1 - z) + 1.5 * w, (q[1] + 5.5 * w) * (1 - z) + 1.6 * arc(t, 5.3 + .2 * k / 3, 5.6 + .2 * k / 3), q[2] * (1 - z)
        return 0, 0, 0
    h.add("dust_stalk", 6.3, pose, foot, rate=40)

    # A hatchling has noticed that something is behind it: round after it, faster, once; it has gone the other way; round that way; then
    # everything goes on turning without it, and it sits down with its legs out.
    T1, T2 = (.55, 2.0), (2.6, 3.7)
    turn = lambda t: 360 * (sst(*T1, t) - sst(*T2, t))

    def pose(t):
        see = held(t, .1, .3, .45, .7) - held(t, 2.1, 2.3, 2.5, 2.7)
        run = window(t, .55, .8, 1.8, 2.0) - window(t, 2.6, 2.8, 3.5, 3.7)
        dizzy = math.sin(TAU * (t - 3.7) / .75) * window(t, 3.65, 3.85, 4.1, 5.0)
        flop = snap(t, 4.25, .09, .14) * (1 - sst(5.1, 5.6, t))
        return plus(at("body", (1.0 * run - 2.4 * dizzy, -.8 * abs(run) - 2.5 * flop, 0), (2 * flop, turn(t), -9 * run + 8 * dizzy)),
                    {"head": rot(4 * abs(run) + 5 * flop, 30 * run + 34 * see, 8 * run - 12 * dizzy), "abdomen": rot(4 * abs(run), -34 * run - 10 * see + 9 * dizzy), "spinnerets": rot(0, 0, 0)}, fangs(16 * abs(run) + 9 * flop), dress(.6 * abs(run) - .4 * flop, dizzy))

    def foot(t, k):
        P = .2                                                        # one step of each three
        u = t / P + (0 if (k + k // 3) % 2 else .5)
        n = math.floor(u)
        when = lambda j: (j - (0 if (k + k // 3) % 2 else .5) + .5) * P
        a, b = turn(when(n - 1)), turn(when(n))
        g = ss(.0, .5, u - n)
        p = turned(m, k, -(a + (b - a) * g))
        q = path(t, (4.22 + .02 * k, 4.38 + .02 * k, (4.0, 0, {1: 2.6, 2: 0, 3: -2.6}[PAIR[k]])), (5.0 + .06 * k, 5.2 + .06 * k, (0, 0, 0)))
        return p[0] + q[0], (2.2 * arc(u - n, 0, .5) if abs(b - a) > 1 else 0) + q[1], p[2] + q[2]
    h.add("tail_round", 5.7, pose, foot, rate=50)

    # ------------------------------------------------------------------ two of them, sparring: forefeet against forefeet
    # The one that began it goes up and pats at the other, left, right, left, feints low, pats again, and is pushed over backwards.
    def spar(first):
        PATS = (.95, 1.25, 1.5, 2.65, 2.9, 3.1) if first else (1.1, 1.38, 2.0, 2.2, 2.78, 3.0)
        over = 3.35 if first else 9

        def pose(t):
            low = bump(.25, .2)(t) + (held(t, 1.75, 1.95, 2.3, 2.45) if first else held(t, 1.5, 1.65, 1.8, 1.95))
            up = snap(t, .42, .2, .16) * (1 - (.75 * held(t, 1.7, 1.9, 2.35, 2.55) if first else .5 * held(t, 1.48, 1.6, 1.8, 1.95))) * (1 - ss(3.4, 3.6, t) if first else 1 - sst(3.55, 3.95, t))
            pat = sum(bump(b, .09)(t) for b in PATS)
            lean = sum((1 if j % 2 == 0 else -1) * bump(b, .12)(t) for j, b in enumerate(PATS))
            tip = snap(t, over, .2, .15) * (1 - sst(4.2, 4.8, t))
            win = 0 if first else held(t, 3.95, 4.2, 4.6, 5.0)
            return plus(at("body", (1.4 * lean, -1.0 * low + 4.6 * up - .8 * tip, 1.4 * low + 1.4 * up - 2.6 * pat * up + 4.5 * tip), (6 * low - 33 * up + 5 * pat - 17 * tip - 6 * win, -5 * lean, 5 * lean + 17 * tip)),
                        {"head": rot(-7 * low + 23 * up - 5 * pat + 9 * tip, 6 * lean, 5 * lean + 20 * win), "abdomen": rot(5 * low + 24 * up + 10 * tip, 6 * lean)}, fangs(14 * up + 9 * pat + 12 * tip), dress(.8 * up + .5 * win - .5 * tip, .5 * lean))

        def foot(t, k):
            if PAIR[k] == 1:
                i = 0 if k == 0 else 1
                up = snap(t, .44 + .05 * i, .18, .12) * (1 - (.8 * held(t, 1.72, 1.9, 2.35, 2.5) if first else 0)) * (1 - ss(3.9, 4.15, t) if first else 1 - sst(3.6, 3.95, t))
                hit = sum(bump(b, .09)(t) for b in PATS[i::2])
                fl = window(t, over, over + .15, 3.8, 4.1) * math.sin(TAU * t / .2 + 3 * i)
                return -2.5 * up, max(0, (17 + 3 * hit + 4 * fl) * up), (7 + 7 * hit) * up
            if PAIR[k] == 3:
                q = path(t, (over + .02 + .05 * (k > 2), over + .2 + .05 * (k > 2), (2.2, 0, -3.5)), (4.4 + .1 * (k > 2), 4.65 + .1 * (k > 2), (0, 0, 0)), lift=2.4)
                return q
            return path(t, (.4, .55, (2.4, 0, 1.4)), (4.3 + .1 * (k > 2), 4.55 + .1 * (k > 2), (0, 0, 0)))
        h.add("spar_open" if first else "spar_match", 5.1, pose, foot, rate=40)
    spar(True)
    spar(False)
    return h.clips

# ====================================================================== Chime Crawler: heavy behind, with crystals on its back
def chime():
    h = Hunter("chime_crawler", "crystals")
    m, dress = h.m, h.dress
    standing(h, .8, .8, 5)

    # The crystals are heavier than it thinks: a slow sway gathers in them, the body goes along, further; it stands wide, and waits for
    # them to come to rest.
    def pose(t):
        g = held(t, .1, 2.6, 3.2, 5.6)
        w = math.sin(TAU * t / 1.75) * g
        late = math.sin(TAU * (t - .22) / 1.75) * g
        halt = held(t, 3.3, 3.6, 4.6, 5.4)
        return plus(at("body", (-2.6 * w, -.6 * g - .8 * halt, .5 * halt), (2 * halt, -2 * late, 7 * w)), {"head": rot(4 * halt, 7 * w, -9 * w), "abdomen": rot(-3 * halt, 9 * late, 6 * late)}, fangs(5 * halt), dress(.25 * g, 1.3 * late))

    def foot(t, k):
        a = {1: 1.5, 4: 2.35, 0: 3.25, 3: 3.35}.get(k)
        return path(t, (a, a + .2, (2.2, 0, .4)), (5.0 + .08 * k, 5.25 + .08 * k, (0, 0, 0)), lift=2) if a else (0, 0, 0)
    h.add("idle_sway", 6.0, pose, foot)

    # It sees to its crystals: down in front, and both hind feet come up and over and stroke them, one after the other, down their
    # length; a pause, a look back at them; one more place; and they are shaken to rights.
    def pose(t):
        w = held(t, .1, .7, 5.0, 5.7)
        a = math.sin(TAU * 1.15 * t) * (held(t, .8, 1.0, 2.7, 2.9) + held(t, 3.9, 4.1, 4.8, 5.0))
        see = held(t, 2.7, 3.05, 3.6, 3.95)
        sh = tremble(t, 8, 5.55, 5.65, 5.95, 6.25)
        return plus(at("body", (1.4 * a - 1.0 * see, .4 * w, -1.8 * w), (13 * w, 14 * see, 3.5 * a + 4 * see + 2.5 * sh)),
                    {"head": rot(-9 * w + 3 * a, 34 * see - 3 * a, 16 * see), "abdomen": rot(-3 * w + 4 * abs(a), 16 * see + 6 * a, 7 * a + 4 * sh)}, fangs(5 * w), dress(.35 * w, .4 * a + 1.1 * sh))

    def foot(t, k):
        if PAIR[k] == 3:
            i = k > 2
            w = held(t, .2 + .15 * i, .75 + .15 * i, 4.85 + .1 * i, 5.3 + .1 * i)
            q = math.sin(TAU * 1.15 * t + (math.pi if i else 0)) * (held(t, .8, 1.0, 2.7, 2.9) + held(t, 3.9, 4.1, 4.8, 5.0))
            x, y, f = spot(m, k, 5.2 + .8 * q, 15.5 + 3.0 * q, 6.5 + 1.0 * q)
            return x * w, y * w, f * w
        q = {1: (1.6, 0, 1.4), 2: (2.2, 0, -2.6)}[PAIR[k]]
        c = .1 + .08 * (k % 3) + .1 * (k > 2)
        return path(t, (c, c + .2, q), (5.4 + c, 5.62 + c, (0, 0, 0)))
    h.add("crystal_wipe", 6.4, pose, foot, rate=40)

    # On the brink it knocks on the rock with one heavy foot, and lays its head over to hear how far that goes down; knocks again,
    # harder; hears something; is back from there in one start; and comes to listen all the same.
    KNOCK = (.75, 2.25, 2.55)

    def pose(t):
        up = window(t, .3, .6, .66, .76) + 1.3 * window(t, 1.85, 2.1, 2.16, 2.26) + .8 * bump(2.4, .1)(t)
        hit = sum(bump(b + .03, .09)(t) for b in KNOCK)
        ear = held(t, .95, 1.15, 1.6, 1.85) + held(t, 2.75, 2.95, 3.45, 3.52) + held(t, 4.8, 5.3, 6.3, 6.8)
        jump = snap(t, 3.5, .1, .15) * (1 - sst(4.3, 5.0, t))
        peer = held(t, 4.7, 5.2, 6.3, 6.9)
        return plus(at("body", (2.2 * up - 1.2 * ear, 1.8 * up - 1.4 * hit - 1.6 * ear + 1.2 * jump - .5 * peer, 1.0 * up - 2.0 * ear + 5.0 * jump), (-11 * up + 5 * hit + 6 * ear - 13 * jump, 5 * ear, 9 * up - 7 * ear)),
                    {"head": rot(-3 * up + 7 * hit + 12 * ear - 13 * jump, -16 * ear, 36 * ear), "abdomen": rot(6 * up - 4 * hit + 4 * ear + 11 * jump, 6 * up - 7 * ear)}, fangs(7 * ear + 20 * jump), dress(.3 * ear + .7 * jump, .5 * sum(ring(t, b, 8, .1) for b in KNOCK) + .7 * ring(t, 3.58, 7, .2)))

    def foot(t, k):
        if k == 3:
            return path(t, (.28, .58, (-1, 15, 6)), (.66, KNOCK[0], (-1, 0, 4)), (1.8, 2.08, (-1, 18, 6)), (2.16, KNOCK[1], (-1, 0, 4)), (2.3, 2.42, (-1, 10, 4)), (2.47, KNOCK[2], (-1, 0, 4)), (3.5, 3.66, (2.4, 0, -2)), (4.75, 5.0, (0, 0, 0)), lift=6)
        c = 3.5 + .03 * (k % 3)
        q = {1: (2.4, 0, -2.6), 2: (2.6, 0, -2.4), 3: (1.6, 0, -2.0)}[PAIR[k]]
        return path(t, (c, c + .16, q), (4.5 + .12 * k, 4.72 + .12 * k, (0, 0, 0)), lift=3)
    h.add("edge_knock", 7.0, pose, foot, rate=40)

    # A growing crystal (or a good stone): it feels round it with both forefeet, turns its face along it, taps it with a fang, and leans
    # its whole brow on it a while, its own crystals trembling; then once more round with the feet.
    def pose(t):
        w = held(t, .1, .7, 5.6, 6.3)
        rub = held(t, 2.2, 2.5, 4.7, 5.1)
        x = math.sin(TAU * (t - 2.3) / 1.6) * rub
        tap = bump(1.72, .08)(t) + bump(1.95, .08)(t)
        feel = math.sin(TAU * t / .55) * (held(t, .7, .9, 1.4, 1.6) + held(t, 4.9, 5.1, 5.6, 5.9))
        tr = tremble(t, 10, 2.9, 3.3, 4.1, 4.7)
        return plus(at("body", (-2.0 * x + .8 * feel, .8 * w - 1.4 * rub, -2.4 * w - 1.6 * rub - .8 * tap), (-9 * w + 10 * rub, -8 * x, 5 * x)),
                    {"head": rot(7 * w + 9 * rub + 6 * tap, -24 * x - 5 * feel, -20 * x), "abdomen": rot(8 * w - 5 * rub, 9 * x)}, fangs(5 * w + 12 * tap - 6 * rub, 20 * rub), dress(.4 * w + .3 * rub, .5 * tr))

    def foot(t, k):
        if PAIR[k] != 1:
            return (0, 0, 0)
        i = k > 2
        w = held(t, .15 + .15 * i, .6 + .15 * i, 5.6 + .15 * i, 6.0 + .15 * i)
        q = math.sin(TAU * t / .55 + (math.pi if i else 0)) * (held(t, .7, .9, 1.4, 1.6) + held(t, 4.9, 5.1, 5.6, 5.9))
        return (-2.5 + 1.5 * q) * w, max(0, (11 + 3.5 * q) * w), (7 + 1.0 * q) * w
    h.add("bud_nuzzle", 6.6, pose, foot, rate=40)

    # Up the wall (the game carries it), and there it draws itself in, legs folded, until it is one more lump of crystal on the rock;
    # stays so; one eye end comes out, looks left, right; goes in again; and it comes down.
    UP, TOP, DOWN, END = .8, 2.1, 7.2, 8.6

    def pose(t):
        go = window(t, UP, UP + .15, TOP - .1, TOP + .05) + window(t, DOWN, DOWN + .15, END - .1, END)
        sw = math.sin(TAU * 1.9 * t) * go
        shut = snap(t, 2.45, .2, .06) * (1 - sst(6.6, 7.1, t))
        peep = held(t, 4.0, 4.35, 5.6, 5.75)
        look = held(t, 4.35, 4.5, 4.9, 5.0) - held(t, 4.95, 5.1, 5.5, 5.65)
        see = held(t, .05, .35, .6, .85)
        return plus(at("body", (.7 * sw, .9 * see - 2.1 * shut, .8 * see), (-8 * see, 3 * sw, 2 * sw)),
                    {"head": {"rotation": [-9 * see + 26 * shut - 27 * peep, 24 * look - 4 * sw, 9 * look], "position": [0, -.4 * shut, 2.6 * shut - 2.4 * peep]}, "abdomen": rot(3 * shut, -5 * sw)}, fangs(-5 * shut, 34 * shut), dress(.6 * shut, .8 * ring(t, 2.6, 7, .2)))

    def foot(t, k):
        p = add3(climb(t, UP, TOP, k, 3.8), climb(t, DOWN, END, k, 3.8, way=-1))
        a, b = 2.35 + .05 * ((k * 2) % 5), 6.55 + .06 * ((k * 2) % 5)
        q = path(t, (a, a + .22, (-3.6, 0, {1: -2.2, 2: 0, 3: 1.6}[PAIR[k]])), (b, b + .24, (0, 0, 0)))
        return add3(p, q)
    h.add("wall_cluster", 8.8, pose, foot, rate=40)

    # It settles down on something that isn't quite right: down, up, a hind foot scrapes behind; half round, down again, a wriggle;
    # and it sits, and lets out its breath.
    TURN = 40

    def pose(t):
        down = held(t, .3, 1.1, 1.5, 1.8) + held(t, 3.1, 3.9, 5.6, 6.4)
        turn = TURN * sst(2.0, 3.1, t) * (1 - sst(5.6, 6.6, t))
        scr = math.sin(TAU * 3.2 * t) * held(t, 1.9, 2.05, 2.7, 2.9)
        wr = math.sin(TAU * 1.7 * t) * held(t, 3.8, 4.0, 4.8, 5.1)
        sigh = bump(5.3, .35)(t)
        return plus(at("body", (1.6 * wr + .4 * scr, -1.9 * down - .5 * sigh + 1.2 * held(t, 1.8, 2.0, 2.8, 3.1), 1.2 * down), (-3 * down + 3 * scr, turn, 5 * wr)),
                    {"head": rot(5 * down + 5 * sigh, 20 * held(t, 1.6, 1.9, 2.7, 3.0) - 5 * wr, -5 * wr), "abdomen": rot(-3 * down - 3 * scr, 13 * wr + 9 * held(t, 1.7, 1.95, 2.7, 3.0), 4 * wr)}, fangs(12 * sigh), dress(-.2 * down, .9 * wr + .4 * scr))

    def foot(t, k):
        q, g = turned(m, k, -TURN), turned(m, k, -TURN / 2)
        a, b = 2.05 + .06 * ((k * 2) % 5), 5.65 + .05 * ((k * 2) % 5)
        x = path(t, (a, a + .2, g), (a + .42, a + .62, q), (b, b + .2, g), (b + .32, b + .52, (0, 0, 0)))
        return x
    h.add("ground_settle", 6.8, pose, foot, rate=40)

    # ------------------------------------------------------------------ two: one does the other's crystals, that it can't reach itself
    def pose(t):
        w = held(t, .1, .7, 5.6, 6.3)
        q = math.sin(TAU * t / 1.1) * held(t, .9, 1.2, 5.0, 5.5) * (1 - held(t, 2.9, 3.05, 3.5, 3.7))
        pick = bump(3.1, .09)(t) + bump(3.32, .09)(t) + bump(3.52, .09)(t)
        return plus(at("body", (1.4 * q, 3.2 * w, -2.4 * w - .8 * pick), (-20 * w + 3 * pick, 5 * q, 3 * q)), {"head": rot(17 * w + 7 * pick, 8 * q, 13 * q), "abdomen": rot(16 * w, -7 * q)}, fangs(8 * w + 11 * pick), dress(.2 * w, .2 * q))

    def foot(t, k):
        if PAIR[k] != 1:
            return 0, 0, 0
        i = k > 2
        w = held(t, .15 + .12 * i, .65 + .12 * i, 5.5 + .1 * i, 5.95 + .1 * i)
        q = math.sin(TAU * t / 1.1 + (math.pi if i else 0)) * held(t, .9, 1.2, 5.0, 5.5) * (1 - held(t, 2.9, 3.05, 3.5, 3.7))
        return (-9.0 + 1.5 * q) * w, max(0, (12.6 + 3.2 * q) * w), (11.5 + 2 * q) * w
    h.add("tend_give", 6.6, pose, foot, rate=40)

    def pose(t):
        w = held(t, .3, 1.3, 5.3, 6.1)
        lean = math.sin(TAU * (t - .25) / 2.2) * held(t, 1.0, 1.6, 4.8, 5.4)
        ow = bump(3.15, .12)(t) + bump(3.55, .12)(t)
        sh = tremble(t, 8, 5.75, 5.85, 6.1, 6.4)
        return plus(at("body", (1.6 * lean + .4 * sh, -1.9 * w - .5 * ow, .8 * w), (4 * w - 4 * ow, 0, 5 * lean + 3 * sh)), {"head": rot(8 * w - 11 * ow, 6 * lean, 12 * lean), "abdomen": rot(4 * w + 4 * ow, 5 * lean, 4 * lean + 4 * sh)}, fangs(-3 * w + 15 * ow, 24 * w), dress(.5 * w, .25 * lean + sh))
    h.add("tend_get", 6.6, pose, None)
    return h.clips


# ====================================================================== Chainbound Crawler: it has been on a chain for ages
def chainbound():
    h = Hunter("chainbound_crawler", "chain")
    m, dress = h.m, h.dress
    LAID = (-7, 11, 14, 10, 1)
    standing(h, .7, .75, 5)

    # The chain has got itself in a knot: it swings its hind end one way, the other, and a wave goes down the links; it listens to them
    # come to rest.
    def pose(t):
        x = held(t, .3, .7, .95, 1.15) - held(t, 1.0, 1.3, 1.55, 1.8) + .8 * held(t, 1.65, 1.9, 2.1, 2.5)
        ear = held(t, 2.6, 2.95, 4.0, 4.6)
        ln = lambda k, u: held(u, .3, .7, .95, 1.15) - held(u, 1.0, 1.3, 1.55, 1.8) + .8 * held(u, 1.65, 1.9, 2.1, 2.5)
        return plus(at("body", (-1.5 * x, .6 * abs(x) - .6 * ear, 0), (-2 * abs(x), 8 * x, 3 * x)), {"head": rot(5 * ear, -8 * x + 26 * ear, 17 * ear), "abdomen": rot(3 * abs(x), 20 * x + 5 * ear)}, fangs(5 * ear), dress(0, .4 * x),
                    chain(lambda k: 0, lambda k: (10 + 5 * k) * ln(k, t - .09 * (k + 1))))
    foot = lambda t, k: path(t, (.35, .55, (1.2, 0, .5)), (4.4, 4.65, (0, 0, 0))) if k == 4 else (0, 0, 0)
    h.add("idle_links", 5.0, pose, foot)

    # It sets off and is stopped: the chain has caught. It leans on it. It looks round at it, one side, the other; takes a bite of slack,
    # and swings its whole hind end over: free. It takes one step to see whether that is so.
    FREE = 4.35

    def pose(t):
        go = held(t, .15, .55, 1.6, 2.0)
        jerk = ring(t, .58, 6, .14)
        strain = tremble(t, 11, .9, 1.05, 1.45, 1.6)
        look = held(t, 1.9, 2.25, 2.75, 3.0) - held(t, 2.85, 3.2, 3.6, 3.9)
        wind = held(t, 3.7, 4.05, FREE - .1, FREE)
        over = snap(t, FREE - .08, .16, .2) * (1 - sst(4.9, 5.5, t))
        proud = held(t, 5.1, 5.45, 5.9, 6.4)
        taut = max(go, .7 * abs(look))
        return plus(at("body", (-1.5 * look, -.5 * go + .7 * over + 1.0 * proud, -5.0 * go + 1.6 * jerk - 1.5 * proud), (5 * go + 3 * jerk - 4 * proud, 20 * look - 12 * wind + 16 * over, 3 * look + strain)),
                    {"head": rot(2 * go + 5 * abs(look) - 8 * proud, 40 * look - 14 * wind + 10 * over, 13 * look), "abdomen": rot(8 * go - 2 * abs(look) + 10 * over, 22 * look - 26 * wind + 26 * over + 2 * strain)}, fangs(12 * go + 5 * abs(look) + 9 * over), dress(.3 * go, .9 * jerk + .7 * ring(t, FREE, 8, .12)),
                    chain(lambda k: (-9, -7, -2, 1, 2)[k] * taut * (1 - over) + 4 * jerk * (-1) ** k + (24, 12, 4, -4, -8)[k] * bump(FREE + .1 + .05 * k, .14)(t), lambda k: -9 * look - 8 * wind + (22 + 5 * k) * ring(t, FREE + .05 * k, 2.2, .35)))

    def foot(t, k):
        a = .15 + .1 * ((k * 2) % 3)
        q = {1: (0, 0, 3.6), 2: (.8, 0, 2.6), 3: (.6, 0, 1.6)}[PAIR[k]]
        c = 1.75 + .07 * ((k * 2) % 5)
        x = path(t, (a, a + .22, q), (c, c + .22, (.6, 0, 0)), (3.75, 3.95, (1.6, 0, -.6)) if PAIR[k] != 1 else (3.75, 3.76, (.6, 0, 0)), (5.0 + .07 * k, 5.25 + .07 * k, (0, 0, 0)))
        dig = 2.2 * bump(1.15 + .12 * (k % 3), .1)(t) if PAIR[k] != 1 else 0
        return x[0], x[1] + dig, x[2]
    h.add("chain_caught", 6.7, pose, foot, rate=40)

    # With its back to the drop (the game turns it so): the chain slides over the brink, link after link, and its own weight takes it; it
    # is dragged back a step, forelegs off the ground; digs in; and hauls it up again, pull by pull.
    PULL = (2.9, 3.7, 4.4)

    def pose(t):
        slide = lambda k: sst(.5 + .16 * (4 - k), 1.2 + .16 * (4 - k), t) * (1 - sst(PULL[0] + .3 * k, PULL[2] + .15 * k, t))
        drag = snap(t, 1.75, .2, .16) * (1 - sst(PULL[0], PULL[2] + .5, t))
        feel = held(t, .55, .8, 1.5, 1.7)
        pull = sum(held(t, a - .3, a, a + .25, a + .45) for a in PULL)
        claw = math.sin(TAU * t / .28) * held(t, 1.8, 1.95, 2.3, 2.5)
        done = held(t, 5.0, 5.4, 5.9, 6.5)
        return plus(at("body", (.6 * claw, -.7 * feel + 1.6 * drag - 1.5 * pull, 5.0 * drag - 3.6 * pull + .5 * feel), (3 * feel - 15 * drag + 13 * pull, 0, 3 * claw)),
                    {"head": rot(-7 * drag + 9 * pull, 30 * feel - 24 * done, 12 * feel - 10 * done), "abdomen": rot(-3 * feel - 7 * drag + 15 * pull, 8 * feel)}, fangs(5 * feel + 15 * drag + 6 * pull), dress(-.3 * drag + .4 * pull, .8 * ring(t, 1.8, 7, .15)),
                    chain(lambda k: -(34, 26, 10, 4, 2)[k] * slide(k) + 9 * sum(ring(t, a + .05 * k, 4, .18) for a in PULL), lambda k: 7 * math.sin(TAU * t / 1.1 - .5 * k) * slide(k)))

    def foot(t, k):
        if PAIR[k] == 1:
            w = held(t, 1.72, 1.9, 2.3, 2.5)
            c = math.sin(TAU * t / .28 + (math.pi if k else 0))
            x = path(t, (2.45, 2.55, (1.6, 0, 3.0)), (5.1 + .1 * (k > 0), 5.35 + .1 * (k > 0), (0, 0, 0)))
            return x[0], x[1] + max(0, 9 + 5 * c) * w, x[2] + (4 + 2 * c) * w
        a = 1.78 + .08 * (k % 3)
        back = {2: (1.8, 0, -3), 3: (2.2, 0, -3.4)}[PAIR[k]]
        ways = [(a, a + .18, back)]
        for j, p in enumerate(PULL):
            ways.append((p + .28 + .06 * (k % 3), p + .44 + .06 * (k % 3), tuple(x * (1 - (j + 1) / 3) for x in back)))
        return path(t, *ways, lift=2.2)
    h.add("chain_haul", 6.7, pose, foot, rate=40)

    # Alongside a wall (the game stands it so, the wall at its left): it lets itself against it, plates and all, and works them along the
    # rock, up and down, harder; stops with its eyes nearly shut; once more; and stands off and shakes.
    def pose(t):
        w = held(t, .1, .8, 5.3, 5.9)
        on = held(t, .9, 1.2, 2.6, 2.8) + held(t, 3.6, 3.8, 5.0, 5.2)
        q = math.sin(TAU * t / (.62)) * on
        q2 = math.sin(TAU * t / .62 - 1.1) * on
        bliss = held(t, 2.75, 3.0, 3.4, 3.6)
        sh = tremble(t, 8, 5.75, 5.85, 6.1, 6.4)
        return plus(at("body", (4.2 * w + .4 * sh, .5 * w + 1.5 * q, 2.4 * q2), (4 * q, 2 * q2, 15 * w + 2 * q2 + 4 * sh)),
                    {"head": rot(-9 * w * on + 11 * bliss, 6 * q + 9 * bliss, -9 * w), "abdomen": rot(4 * q2, 7 * w - 6 * q, 4 * q2 + 4 * sh)}, fangs(7 * on - 4 * bliss, 26 * bliss), {"plate_front": rot(-5 * q, 0, 5 * q2), "plate_back": rot(6 * q2, 0, -6 * q)}, chain(lambda k: 3 * q2, lambda k: 7 * math.sin(TAU * t / .62 - .7 * k) * on + 7 * sh))

    def foot(t, k):
        if k < 3:
            return path(t, (.2 + .1 * k, .4 + .1 * k, (-1.6, 0, 0)), (5.4 + .1 * k, 5.6 + .1 * k, (0, 0, 0)))
        return path(t, (.15 + .1 * (k - 3), .35 + .1 * (k - 3), (-3.0, 0, 0)), (5.35 + .1 * k - .3, 5.55 + .1 * k - .3, (0, 0, 0)))
    h.add("plate_rub", 6.5, pose, foot, rate=40)

    # Both forefeet against the wall, and it pushes, as it has pushed at every wall it was kept behind: with its weight; with its brow;
    # nothing gives; the feet slide down the rock one after the other, and it stands there with its face to it.
    def pose(t):
        up = held(t, .15, .8, 3.6, 4.3)
        push = held(t, 1.0, 1.35, 1.7, 1.9) + 1.4 * held(t, 2.1, 2.5, 3.1, 3.3)
        tr = tremble(t, 12, 2.45, 2.6, 3.0, 3.2)
        sag = held(t, 3.7, 4.4, 5.5, 6.2)
        return plus(at("body", (.4 * tr, 3.0 * up - .8 * push - 1.8 * sag, -1.0 * up - 2.6 * push - 1.0 * sag), (-22 * up + 9 * push + 4 * sag, 0, 1.2 * tr)),
                    {"head": rot(3 * up + 15 * push + 12 * sag, 0, 9 * sag), "abdomen": rot(15 * up - 7 * push - 3 * sag, tr)}, fangs(5 * push - 3 * sag, 18 * sag), dress(.3 * push - .3 * sag, .3 * tr),
                    chain(lambda k: 5 * push + LAID[k] * .7 * sag, lambda k: 5 * ring(t, 3.35 + .05 * k, 2, .3)))

    def foot(t, k):
        i = k > 2
        if PAIR[k] == 1:
            q = path(t, (.15 + .15 * i, .6 + .15 * i, (-2, 17, 8.5)), (3.35 + .45 * i, 4.1 + .5 * i, (-1.5, 2, 6)), (5.5 + .2 * i, 5.8 + .2 * i, (0, 0, 0)))
            return q
        q = path(t, (1.95 + .08 * (k % 3), 2.1 + .08 * (k % 3), (1.0, 0, -2.4)), (4.6 + .1 * k, 4.85 + .1 * k, (0, 0, 0)))
        return q
    h.add("wall_push", 6.5, pose, foot, rate=40)

    # Nobody guards anything here. It stands to all the same, up on its feet, still as a post; its hind end begins to sink; the head
    # follows; a link clinks; and it is standing to again.
    def pose(t):
        to = snap(t, .15, .16, .1) * (1 - sst(6.0, 6.9, t))
        nod = (.4 * sst(1.8, 2.7, t) + .6 * sst(3.1, 4.2, t)) * (1 - snap(t, 4.5, .1, .1))
        again = snap(t, 4.5, .1, .2)
        side = held(t, 4.8, 4.95, 5.3, 5.45) - held(t, 5.4, 5.55, 5.9, 6.1)
        return plus(at("body", (-.8 * nod, 4.6 * to - 5.6 * nod * to, 0), (-5 * to + 1 * nod, 0, -5 * nod)), {"head": rot(-7 * to + 25 * nod, -22 * side, 10 * nod), "abdomen": rot(8 * to - 12 * nod, 6 * nod)}, fangs(3 * to + 11 * bump(4.55, .12)(t), 14 * nod), dress(.4 * to - .7 * nod, .7 * ring(t, 4.5, 9, .12)),
                    chain(lambda k: -4 * to * (k == 0) + 6 * ring(t, 4.45 + .03 * k, 6, .15), lambda k: 5 * ring(t, .2 + .05 * k, 3, .3) + 7 * ring(t, 4.45 + .04 * k, 4, .2)))

    def foot(t, k):
        a, b = .1 + .02 * k, 6.1 + .08 * k
        return path(t, (a, a + .14, (-2.6, 0, {1: -.6, 2: 0, 3: .9}[PAIR[k]])), (b, b + .24, (0, 0, 0)), lift=1.4)
    h.add("guard_doze", 7.2, pose, foot)

    # ------------------------------------------------------------------ two: one stands on the other's chain
    # It goes up behind it, puts a foot on the last links and forgets it there; the other goes; it is pulled along by that foot, looks
    # down at it, lifts it; looks elsewhere.
    def pose(t):
        lean = held(t, .1, .6, 2.6, 2.8)
        tug = bump(1.6, .1)(t) + bump(2.1, .1)(t) + 1.6 * bump(2.72, .13)(t)
        down = held(t, 2.9, 3.15, 3.7, 4.0)
        away = held(t, 4.0, 4.25, 5.0, 5.5)
        return plus(at("body", (1.0 * lean, -.8 * lean - .5 * tug, .8 * lean + 1.2 * tug - 1.2 * down), (-5 * lean + 6 * tug, 4 * lean, -4 * lean)), {"head": rot(3 * lean + 20 * down - 8 * away, 6 * lean - 8 * down - 36 * away, 10 * lean - 14 * down), "abdomen": rot(6 * lean - 4 * tug, -5 * lean + 9 * away)}, fangs(12 * tug + 4 * down), dress(.2 * lean, .5 * tug))

    def foot(t, k):
        if k == 0:
            q = path(t, (.15, .45, (-2, 5, 6)), (.5, .75, (-9.5, 1.4, 10.5)), (2.85, 3.1, (-3, 5, 7)), (3.8, 4.1, (0, 0, 0)))
            return q[0], q[1], q[2] + 1.6 * (bump(1.6, .1)(t) + bump(2.1, .1)(t))
        return 0, 0, 0
    h.add("tread_on", 5.8, pose, foot, rate=40)

    # The one whose chain it is, its back to the first: goes, is stopped; goes, is stopped; and puts everything into it.
    def pose(t):
        a, b, c = held(t, 1.3, 1.55, 1.7, 1.9), held(t, 1.92, 2.06, 2.2, 2.35), held(t, 2.4, 2.7, 2.78, 2.95)
        go = a + b + 1.4 * c
        off = arc(t, 2.76, 3.1)
        jerk = ring(t, 1.58, 6, .13) + ring(t, 2.1, 6, .13)
        flat = snap(t, 3.08, .08, .12) * (1 - sst(3.8, 4.3, t))
        see = held(t, 4.0, 4.35, 5.0, 5.4)
        taut = max(held(t, .7, 1.4, 2.7, 2.8), 0)
        return plus(at("body", (0, .4 * go + 4 * off - 2.4 * flat, -3.4 * go + 1.4 * jerk - 3.5 * off - 2.4 * flat), (5 * go + 5 * jerk - 6 * off + 5 * flat, 24 * see, 4 * see)),
                    {"head": rot(-3 * go - 8 * flat, 40 * see, 9 * see), "abdomen": rot(9 * go + 8 * off, 13 * see)}, fangs(10 * go + 14 * flat), dress(.5 * go - .4 * flat, .9 * jerk + ring(t, 3.1, 9, .12)),
                    chain(lambda k: (-10, -7, -2, 1, 2)[k] * taut * (1 - off) + 14 * off * (1 - .4 * k), lambda k: 6 * taut * (1 - off) + 9 * ring(t, 2.85 + .06 * k, 2.4, .35)))

    def foot(t, k):
        w = 4.4 * arc(t, 2.78, 3.1)
        out = path(t, (3.0, 3.1, (3.0, 0, {1: 2.4, 2: 0, 3: -2}[PAIR[k]])), (3.95 + .06 * k, 4.2 + .06 * k, (0, 0, 0)))
        dig = 1.8 * (bump(1.45 + .05 * (k % 3), .1)(t) + bump(2.0 + .05 * (k % 3), .08)(t)) if PAIR[k] != 1 else 0
        return out[0], out[1] + w + dig, out[2]
    h.add("tread_pulled", 5.8, pose, foot, rate=40)
    return h.clips

# ====================================================================== Chorus Crawler: seven segments that answer one after another
def chorus():
    import chorus_crawler_moods as c
    m, SEG, N, CHAIN = c.m, c.SEG, c.N, c.CHAIN
    antennae, jaws, eyes, bend, snake, feelers = c.antennae, c.jaws, c.eyes, c.bend, c.snake, c.feelers
    out = {}

    def add(name, length, pose, foot=None, hang=None, ends=.15, rate=30):
        if ONLY and name not in ONLY:
            return
        out[name] = m.clip(length, pose, foot, hang, ends=ends, rate=rate)
        print("%-16s a planted foot misses its place by at most %.2f px" % (name, m.miss))

    def heights(lift):
        """Every segment lifted by lift(k): each joint's pitch from its neighbours, 2 px apart."""
        y = [lift(k) for k in range(N)]
        a = [math.degrees(math.atan2(y[k + 1] - y[k], 2.0)) if k < 2 else math.degrees(math.atan2(y[k] - y[k - 1], 2.0)) if k > 2 else 0 for k in range(N)]
        p = {CHAIN[1]: rot(a[1]), CHAIN[0]: rot(a[0] - a[1]), CHAIN[3]: rot(a[3]), "body": {"position": [0, y[2], 0]}}
        for k in (4, 5, 6):
            p[CHAIN[k]] = rot(a[k] - a[k - 1])
        return p

    def rolled(r):
        """Every segment turned about its length by r(k), counted from the ground."""
        return {b: rot(0, 0, r(k) if k == 2 else r(k) - r(k + 1) if k < 2 else r(k) - r(k - 1)) for k, b in enumerate(CHAIN)}
    breath = lambda t, L: {f"husk_{b}": {"scale": [1 + .035 * math.sin(TAU * t / L - .5 * k) + .035 * math.sin(.5 * k), 1 + .05 * math.sin(TAU * t / L - .5 * k) + .05 * math.sin(.5 * k), 1]} for k, b in enumerate(CHAIN) if b != "tail_1"}
    paired = lambda t, c_, a, b: window(t, c_, c_ + a, c_ + b - a, c_ + b)

    # Ten seconds of nothing: a breath that goes along it from the front, the antennae each about its own business, a look that turns
    # into a bend and comes out at the tail; once its feet ripple as if to go, and it doesn't.
    L = 10.0

    def pose(t):
        see = held(t, 1.0, 1.35, 2.6, 3.0) - .7 * held(t, 5.6, 6.0, 7.6, 8.1)
        run = lambda k: held(t, 1.1 + .16 * k, 1.6 + .16 * k, 2.8 + .16 * k, 3.4 + .16 * k) - .7 * held(t, 5.7 + .15 * k, 6.2 + .15 * k, 7.6 + .15 * k, 8.2 + .15 * k)
        l = held(t, .5, .9, 1.5, 2.0) * (1 + .5 * math.sin(TAU * t / .7)) + held(t, 5.4, 5.7, 7.0, 7.5)
        r = held(t, 2.4, 2.8, 3.6, 4.1) + held(t, 6.5, 6.8, 7.7, 8.4) * (1 + .4 * math.sin(TAU * t / .55))
        up = held(t, 3.7, 4.1, 4.5, 4.9)
        return plus(heights(lambda k: .3 * bump(4.2 + .11 * k, .26)(t) + .16 * (.5 - .5 * math.cos(TAU * t / 2.5 - .5 * k)) * min(1, t, L - t)), breath(t, 2.5), bend(lambda k: 4.5 * run(k)), {"head": rot(-7 * up + 1.5 * math.sin(TAU * t / 5) , -17 * see, -9 * see), "fore_1": rot(-6 * up)},
                    antennae(0, 0, -21 * l, -21 * r), jaws(8 * sum(bump(q, .07)(t) for q in (.8, 1.0, 4.3, 8.6))), feelers(4 * held(t, 3.2, 3.8, 4.4, 5.2), 10 * run(6)))
    foot = lambda t, k: (0, 1.5 * bump(4.15 + .1 * SEG[k] + (.1 if k >= N else 0), .1)(t) + (1.3 * bump(8.3, .1)(t) if k in (2, 11) else 0), 0)
    add("idle", L, pose, foot, rate=20)

    # Its front end falls asleep first: chin down, one antenna, the other; the middle of it goes on standing a while; it goes too; then
    # its own antenna slips and it is all up again.
    def pose(t):
        gone = lambda k: sst(.4 + .5 * k, 1.8 + .5 * k, t) * (1 - snap(t, 4.9 + .035 * k, .09, .15))
        up = snap(t, 4.9, .09, .15) * (1 - sst(6.0, 6.8, t))
        slip = bump(4.8, .1)(t)
        return plus(heights(lambda k: -1.0 * gone(max(0, k - 1))), breath(t, 3.6), {"fore_2": rot(-7 * up), "fore_1": rot(-9 * up), "head": rot(11 * gone(0) + 6 * up, -20 * held(t, 5.1, 5.3, 5.7, 5.9), 7 * gone(0))},
                    antennae(18 * up, 6 * up, -30 * gone(1) - 14 * slip, -34 * gone(2)), eyes(1 - .85 * sst(1.0, 2.2, t) * (1 - snap(t, 4.9, .06, 0))), feelers(12 * up, 8 * up * math.sin(TAU * t / .3)))
    foot = lambda t, k: (0, 1.4 * bump(4.95 + .03 * SEG[k], .07)(t), 0)
    add("idle_drowse", 7.2, pose, foot)

    # An antenna is drawn through the jaws, base to tip, slowly, the head laid over to it; it springs up; then the other.
    def pose(t):
        w = held(t, .1, .6, 5.6, 6.2)
        a, b = held(t, .5, .95, 2.4, 2.48), held(t, 3.0, 3.45, 4.9, 4.98)
        pull = sst(.95, 2.4, t) * a + sst(3.45, 4.9, t) * b
        spring = 24 * ring(t, 2.44, 5, .16), 24 * ring(t, 4.94, 5, .16)
        return plus(at("body", (0, .4 * w, .5 * w), (-5 * w, 0, 0)), {"tail_1": rot(5 * w), "fore_2": rot(-13 * w), "fore_1": rot(-9 * w), "head": rot(25 * w - 14 * pull, 9 * (b - a), 22 * (b - a))}, breath(t, 3.1),
                    antennae(0, 0, -78 * a + 16 * pull * (a > 0) + spring[0], -78 * b + 16 * pull * (b > 0) + spring[1]), jaws((5 + 5 * math.sin(TAU * t / .22)) * max(a, b)), eyes(1 - .5 * max(a, b)), feelers(0, 7 * math.sin(TAU * t / 1.7) * w))
    foot = lambda t, k: (0, 0, 0) if SEG[k] else (-.8 * held(t, .3, .7, 5.3, 5.8), (2.0 + .5 * math.sin(TAU * t / .6 + k)) * held(t, .3, .7, 5.3, 5.8), 1.4 * held(t, .3, .7, 5.3, 5.8))
    add("idle_draw", 6.4, pose, foot)

    # On the brink it lets its front half down over the edge like a rope, feet running on nothing, and feels about under there. Its hinder
    # half begins to slide after; all the feet dig in; and it is hauled up again, a segment at a time, and backs off a step.
    def pose(t):
        d = lambda k: sst(.4 + .3 * k, 1.2 + .3 * k, t) * (1 - sst(5.0 + .25 * (2 - k), 5.7 + .25 * (2 - k), t))
        slide = snap(t, 3.3, .22, .2) * (1 - sst(4.3, 5.7, t))
        sw = math.sin(TAU * t / 1.5) * held(t, 1.7, 2.1, 3.1, 3.4)
        heave = sum(bump(q, .16)(t) for q in (4.45, 4.95, 5.4))
        safe = held(t, 6.0, 6.3, 6.8, 7.3)
        look = held(t, .1, .35, .5, .9)
        return plus(at("body", (0, -.3 * slide - .5 * heave, -1.6 * slide - .5 * look + 1.6 * safe), (4 * d(1) - 3 * heave, 2 * sw, 0)), {"tail_1": rot(-4 * d(1) + 3 * heave), "fore_2": rot(48 * d(1) + 6 * slide - 7 * heave - 9 * safe, 0, 7 * sw), "fore_1": rot(36 * d(0) - 5 * heave - 6 * safe, 0, 14 * sw),
                    "head": rot(7 * look - 22 * d(0) + 9 * slide + 9 * safe, 13 * sw + 22 * held(t, 6.4, 6.55, 6.8, 7.0), 16 * sw), "tail_3": rot(8 * slide), "tail_4": rot(14 * slide)}, breath(t, 2.6),
                    antennae(-12 * look - 16 * d(0) + 40 * bump(3.42, .14)(t), 14 * d(0), 22 * math.sin(TAU * t / .5) * d(0), 22 * math.sin(TAU * t / .5 + 2.2) * d(0)), jaws(16 * bump(3.45, .15)(t)), feelers(24 * slide + 6 * safe, 9 * slide * math.sin(TAU * t / .2)))

    def foot(t, k):
        s = SEG[k]
        a = 6.05 + .05 * s
        dig = 1.2 * window(t, 3.35, 3.45, 4.0, 4.2) * max(0, math.sin(TAU * t / .24 + 1.7 * s + (math.pi if k >= N else 0)))
        return .7 * held(t, 3.3, 3.5, 4.4, 5.4), dig + 1.2 * (bump(a, .09)(t) + bump(6.95 + .04 * s, .09)(t)), -1.5 * held(t, a - .1, a + .1, 6.85 + .04 * s, 7.05 + .04 * s)

    def hang(t, k):
        if SEG[k] > 1:
            return 0, None
        w = sst(.55 + .3 * SEG[k], .85 + .3 * SEG[k], t) * (1 - sst(5.35 + .25 * (1 - SEG[k]), 5.75 + .25 * (1 - SEG[k]), t))
        s, run = m.sides[k], math.sin(TAU * t / (.6 if t < 3.3 else .3) + 1.5 * SEG[k] + (2.5 if k >= N else 0))
        return w, [s * 20 * run, s * (-4 + 9 * run), s * (12 + 12 * run)]
    add("edge_dangle", 7.4, pose, foot, hang, rate=40)

    # Up against a stalk with its front half: its legs take it from both sides, one pair over the other, the antennae go up and round it;
    # it lays its cheek on it and listens to it grow, chews on nothing, and comes down backward.
    def pose(t):
        up = lambda k: sst(.3 + .16 * (2 - k), 1.0 + .16 * (2 - k), t) * (1 - sst(5.7 + .13 * k, 6.4 + .13 * k, t))
        dip = window(t, .05, .25, .3, .55)
        more = held(t, 1.7, 2.2, 5.2, 5.8)
        ear = held(t, 2.9, 3.3, 4.7, 5.1)
        side = math.sin(TAU * t / 1.4) * held(t, 1.2, 1.5, 2.5, 2.9)
        chew = math.sin(TAU * t / .24) * held(t, 3.6, 3.7, 4.4, 4.5)
        return plus(at("body", (0, 1.1 * up(2) + .7 * more - .4 * dip, .9 * up(2) + .3 * dip), (-25 * up(2) - 6 * more + 3 * dip, 0, 0)), {"tail_1": rot(24 * up(2) + 6 * more), "fore_2": rot(-31 * up(1) - 3 * more, 0, 4 * side), "fore_1": rot(-21 * up(0) + 7 * dip, 0, 8 * side),
                    "head": rot(31 * up(0) - 9 * more + 8 * dip, 9 * side + 16 * ear, 14 * side + 32 * ear)}, breath(t, 3.0),
                    antennae(-20 * up(0) - 16 * dip, -11 * up(0), 24 * side, -24 * side), jaws(7 * ear * (.4 + chew)), eyes(1 - .75 * ear), feelers(12 * up(2), 8 * math.sin(TAU * t / 1.1) * up(2)))

    def hang(t, k):
        if SEG[k] > 1:
            return 0, None
        w = sst(.55 + .12 * (1 - SEG[k]), .95 + .12 * (1 - SEG[k]), t) * (1 - sst(5.75 + .15 * SEG[k], 6.35 + .15 * SEG[k], t))
        s, go = m.sides[k], held(t, 1.0, 1.2, 2.3, 2.6) + held(t, 5.1, 5.2, 5.8, 6.1)
        run = math.sin(TAU * t / .62 + 2.0 * SEG[k] + (math.pi if k >= N else 0)) * go
        return w, [s * 13 * run, s * (-31 + 13 * run), s * (6 + 15 * max(0, run))]
    foot = lambda t, k: (.3 * held(t, .4, .8, 5.8, 6.4), 0, 0) if SEG[k] > 1 else (0, 0, 0)
    add("stalk_feel", 7.0, pose, foot, hang, rate=40)

    # Soft moss: one side goes down, and it turns over on it from front to back, all its feet in the air; works its back into it, bent
    # one way and the other; lies there a while, a foot or two still going; and turns itself up the right way from the tail.
    def pose(t):
        r = lambda k: 180 * (sst(.5 + .11 * k, 1.25 + .11 * k, t) - sst(5.3 + .11 * (N - 1 - k), 6.0 + .11 * (N - 1 - k), t))
        over = held(t, .7, 1.3, 5.6, 6.2)
        wr = lambda k: 15 * math.sin(TAU * t / .86 - .8 * k) * (held(t, 1.9, 2.2, 3.4, 3.7) + .5 * held(t, 4.5, 4.7, 5.0, 5.2))
        nose = window(t, .05, .3, .5, .8)
        sh = tremble(t, 8, 6.75, 6.85, 7.1, 7.35)
        return plus(rolled(r), at("body", (2.2 * held(t, .6, 1.4, 5.5, 6.4), 1.5 * over - .3 * nose, 0)), snake(t, .86, 13 * (held(t, 1.9, 2.2, 3.4, 3.7) + .5 * held(t, 4.5, 4.7, 5.0, 5.2)), over=lambda k: 1), {"head": rot(13 * nose - 6 * over, 9 * wr(0) / 15, 9 * sh)}, bend(lambda k: 3 * sh * (1 if k % 2 else -1)),
                    antennae(-22 * nose - 52 * over, 22 * over, 9 * math.sin(TAU * t / .5) * over, 9 * math.sin(TAU * t / .43) * over), eyes(1 - .8 * held(t, 1.9, 2.2, 5.1, 5.3)), jaws(9 * over), feelers(-10 * over, wr(6)))

    def hang(t, k):
        a = .55 + .11 * SEG[k]
        w = window(t, a, a + .25, 5.55 + .11 * (N - 1 - SEG[k]), 5.95 + .11 * (N - 1 - SEG[k]))
        s, on = m.sides[k], held(t, 1.6, 2.0, 3.5, 3.9) + .25 + .6 * held(t, 4.4, 4.6, 5.3, 5.5)
        run = math.sin(TAU * t / .5 + 1.1 * SEG[k] + (2.1 if k >= N else 0)) * on
        return w, [s * 12 * run, s * 14 * run, s * (26 + 17 * run)]
    foot = lambda t, k: (0, .8 * bump(6.7 + .04 * SEG[k], .08)(t), 0)
    add("moss_roll", 7.6, pose, foot, hang, rate=40)

    # It goes round to see what touches it behind: its own feelers. The antennae meet them; both ends start back; it comes round again, very
    # slowly, and strokes them, and they stroke it.
    def pose(t):
        w = lambda k: sst(.15 + .1 * k, 1.2 + .1 * k, t) * (1 - sst(6.0 + .08 * k, 7.0 + .08 * k, t))
        back = snap(t, 1.9, .1, .12) * (1 - sst(2.7, 3.9, t))
        q = math.sin(TAU * t / .6) * held(t, 4.1, 4.4, 5.6, 5.9)
        near = held(t, 1.1, 1.5, 1.85, 1.92) + held(t, 3.5, 4.0, 5.7, 6.2)
        return plus(bend(lambda k: (24, 27, 0, 28, 30, 30, 30)[k] * w(k) * (1 - .34 * back)), at("body", (2.4 * w(2), .5 * back - .35 * w(2), 0)), {"head": rot(5 * w(0) - 15 * back, 24 * w(0) - 14 * back + 5 * q, -12 * w(0) + 7 * q)}, breath(t, 2.8),
                    antennae(-20 * near + 32 * back, 9 * back, 11 * q, -11 * q), jaws(14 * back + 5 * near), eyes(1 - .5 * held(t, 4.4, 4.7, 5.6, 5.9)), feelers(24 * back - 5 * near, -18 * w(6) + 24 * back + 12 * q))

    def foot(t, k):
        go = held(t, .2, .5, 1.3, 1.6) + held(t, 6.0, 6.2, 7.0, 7.3) + .5 * held(t, 3.0, 3.2, 3.8, 4.0)
        u = math.sin(TAU * t / .42 + 1.6 * SEG[k] + (math.pi if k >= N else 0))
        return 0, 1.4 * max(0, u) * go + 1.1 * bump(1.95, .07)(t), .5 * u * go, sst(.15 + .1 * SEG[k], 1.2 + .1 * SEG[k], t) * (1 - sst(6.0 + .08 * SEG[k], 7.0 + .08 * SEG[k], t))
    add("tail_meet", 7.5, pose, foot, rate=40)

    # Something under the ground: the front feet shovel, left, right, faster; its nose goes in after them; the hind ones carry it on, heaving;
    # it stops with its face down there; backs out, looks at what is on its antennae and shakes it off all along.
    def pose(t):
        dig = held(t, .5, .8, 2.4, 2.6) + held(t, 3.0, 3.2, 3.9, 4.1)
        q = math.sin(TAU * t / .34) * dig
        deep = .55 * sst(.4, 1.6, t) + .45 * sst(2.8, 3.6, t)
        w = deep * (1 - sst(4.9, 5.5, t))
        out_ = held(t, 5.4, 5.7, 6.3, 6.8)
        shake = lambda k: 15 * window(t, 6.0 + .05 * k, 6.08 + .05 * k, 6.3 + .05 * k, 6.5 + .05 * k) * math.sin(TAU * t / .14 - .7 * k)
        return plus(heights(lambda k: (-.9 * w if k < 2 else 1.4 * w if k == 3 else 1.0 * w if k == 4 else 0)), at("body", (.6 * q, .3 * w, -1.7 * w + .4 * out_ + .4 * abs(q)), (0, 0, 4 * q)), {"fore_1": rot(4 * w - 9 * out_, 9 * q), "head": rot(18 * w - 6 * out_, 12 * q, 7 * q + shake(0)), "fore_2": rot(-6 * out_)}, bend(lambda k: .5 * shake(k)), breath(t, 2.6),
                    antennae(18 * w - 34 * out_, 16 * w - 14 * out_, shake(-1), -shake(-1)), jaws(5 * abs(q) + 8 * out_), eyes(1 - .6 * w), feelers(16 * w, 10 * q + shake(7)))

    def foot(t, k):
        s = SEG[k]
        if s > 1:
            e = 1.2 * bump(1.5 + .1 * s, .09)(t) + 1.2 * bump(3.1 + .1 * s, .09)(t)
            return .3 * held(t, .6, 1.2, 4.8, 5.5), e, 0
        dig = held(t, .5, .8, 2.4, 2.6) + held(t, 3.0, 3.2, 3.9, 4.1)
        u = (t / .34 + (.5 if k >= N else 0) + .25 * s) % 1
        z = 1 - 2 * u / .55 if u < .55 else -1 + 2 * (u - .55) / .45
        return dig * .4, dig * (.3 if u < .55 else 2.6 * math.sin(math.pi * (u - .55) / .45)), dig * (2.6 * z + 1.0)
    add("ground_dig", 7.1, pose, foot, rate=40)

    # A nymph has too many legs: off it goes, two of them are the same one; down on its face, its hinder half still running, up over it and
    # down flat. It looks back along itself, to see which it was, and picks them up one after another.
    def pose(t):
        go = held(t, .15, .3, .75, .85)
        face = snap(t, .85, .09, .1) * (1 - sst(2.0, 2.5, t))
        over = arc(t, .9, 1.45)
        flat = snap(t, 1.44, .06, .2) * (1 - sst(2.0, 2.6, t))
        see = held(t, 2.5, 2.9, 4.5, 5.0)
        wag = math.sin(TAU * t / .2) * go
        return plus(at("body", (.4 * wag, 2.6 * over - 1.0 * flat - .7 * face * (1 - over), -2.4 * go - 2.0 * face - .6 * over), (17 * over + 4 * face, 3 * wag + 8 * see, 5 * wag)), {"fore_2": rot(6 * face - 10 * over, 12 * see), "fore_1": rot(4 * face - 12 * over, 20 * see), "head": rot(4 * face - 11 * over - 7 * see, 34 * see, 13 * see + 12 * held(t, 3.5, 3.7, 4.2, 4.4)),
                    "tail_1": rot(14 * over), "tail_2": rot(20 * over), "tail_3": rot(20 * over), "tail_4": rot(17 * over)}, bend(lambda k: 7 * see if k > 2 else 0), snake(t, .4, 6 * go),
                    antennae(-30 * face + 24 * go, 26 * face, 14 * ring(t, .95, 6, .2), 9 * see * math.sin(TAU * t / .5)), eyes(1 - .9 * held(t, .85, .93, 1.7, 1.9)), jaws(16 * face), feelers(24 * over - 8 * flat, 12 * wag))

    def foot(t, k):
        s = SEG[k]
        go = held(t, .15, .3, .75, .85) + (.8 * held(t, .8, .85, 1.3, 1.4) if s > 2 else 0)
        u = math.sin(TAU * t / .2 + 1.5 * s + (math.pi if k >= N else 0))
        one = bump(2.8 + .19 * s + (.1 if k >= N else 0), .1)(t)
        lie = held(t, .9, 1.0, 1.9, 2.5)
        return 1.1 * lie, 1.8 * max(0, u) * go + 2.2 * one + 2.6 * arc(t, .92, 1.44) * (s > 1), 1.2 * u * go + 1.4 * lie * (s < 2)

    def hang(t, k):
        if SEG[k] < 3:
            return 0, None
        w = window(t, .92, 1.02, 1.32, 1.45)
        s, run = m.sides[k], math.sin(TAU * t / .16 + 1.4 * SEG[k] + (2 if k >= N else 0))
        return w, [s * 12 * run, s * 22 * run, s * (8 + 14 * run)]
    add("trip", 5.4, pose, foot, hang, rate=40)

    # ------------------------------------------------------------------ two grown ones measure antennae
    # Up at the front, both; the antennae whip across each other, stop crossed, push; one is pushed aside and flicked on the nose with it.
    def fence(won):
        late = 0 if won else .1

        def pose(t):
            up = lambda k: snap(t, .2 + late + .08 * (2 - k), .3, .12) * (1 - sst(4.6 + .1 * k, 5.2 + .1 * k, t))
            beat = held(t, .8 + late, .95 + late, 1.9, 2.05)
            lock = held(t, 2.0, 2.2, 2.9, 3.0)
            q = math.sin(TAU * t / .4 + (0 if won else math.pi)) * beat
            sway = math.sin(TAU * t / 1.3 + (0 if won else math.pi)) * held(t, .7, 1.0, 1.9, 2.1)
            hit = snap(t, 3.05, .07, .3) * (1 - sst(3.5, 4.0, t))
            tr = tremble(t, 11, 2.2, 2.3, 2.8, 2.95)
            fell = 0 if won else snap(t, 3.12, .1, .15) * (1 - sst(4.1, 4.9, t))
            tall = held(t, 3.6, 3.9, 4.5, 5.0) if won else 0
            return plus(at("body", (0, 1.0 * up(2) - 1.2 * fell, 1.0 * up(2) - 1.1 * lock - 1.4 * hit * won + 2.0 * fell), (-22 * up(2) + 17 * fell, 0, 3 * sway)), {"tail_1": rot(21 * up(2) - 16 * fell), "fore_2": rot(-26 * up(1) + 24 * fell - 6 * tall, 0, 6 * sway), "fore_1": rot(-20 * up(0) + 5 * lock + 15 * fell + 14 * hit * won - 6 * tall, 0, 9 * sway),
                        "head": rot(43 * up(0) - 12 * fell - 40 * fell * .6 + 6 * lock + 7 * tall, 8 * sway + 24 * fell, 12 * sway + tr * 3 + 18 * fell)},
                        antennae(12 * up(0) - 26 * lock - 50 * hit * won + 30 * fell, -9 * lock + 16 * fell, 42 * q + 6 * tr, -42 * q + 6 * tr), eyes(1 - .85 * fell), jaws(13 * lock + 13 * hit), feelers(14 * up(2) + 9 * tall, 14 * q))

        def hang(t, k):
            if SEG[k] > 1:
                return 0, None
            a = 3.12 if not won else 4.65 + .1 * SEG[k]
            w = snap(t, .25 + late + .06 * (1 - SEG[k]), .24, .1) * (1 - sst(a, a + (.12 if not won else .4), t))
            s, run = m.sides[k], math.sin(TAU * t / .4 + 1.3 * SEG[k] + (2 if k >= N else 0))
            return min(1, w), [s * 12 * run, s * (-20 + 8 * run), s * (16 + 11 * run)]
        foot = lambda t, k: (0, 1.4 * bump(3.2 + .04 * SEG[k], .08)(t) if not won and SEG[k] > 1 else 0, -.6 * held(t, 3.2, 3.4, 4.2, 4.8) if not won else 0)
        return pose, foot, hang
    add("fence_win", 5.6, *fence(True), rate=40)
    add("fence_lose", 5.6, *fence(False), rate=40)
    return out


# ====================================================================== Rasp: a flat lizard of the Moult with two fans of ribs
def rasp():
    from moments import Moments
    from posekit import pos, scl
    from posekit import rot as turn
    from water_antics import LR, RASP_LEGS, RASP_TAIL, dewlap, fans
    from water_antics import chain as run
    m = Moments("rasp", "cling", legs=RASP_LEGS)
    out = {}

    def add(name, length, fn, lift=None, plant=True):
        """lift: {leg: fn(t) -> (degrees for the leg, degrees for its foot)} laid on after the feet are set."""
        if ONLY and name not in ONLY:
            return
        q = m.once(length, fn, plant=plant)
        for leg, f in (lift or {}).items():
            for b, i in ((leg, 0), (leg + "_foot", 1)):
                keys = q["bones"][b]["rotation"]
                for k in keys:
                    v = keys[k]["post"]["vector"]
                    keys[k]["post"]["vector"] = [round(a + d, 3) for a, d in zip(v, f(float(k))[i])]
        out[name] = q
    spine = lambda p, v: (turn(p, "body", 0, v, 0), turn(p, "hips", 0, -1.7 * v, 0), turn(p, "neck", 0, 1.1 * v, 0))
    tongue = lambda p, v: (pos(p, "tongue", 0, 0, -1.6 * v), scl(p, "tongue", 1, 1, 1 + .9 * v), turn(p, "jaw", 15 * v, 0, 0))

    def cling(t):
        """Eight seconds flat on the stone: breath in the flanks, in twos; the head put a little otherwise, and left there; the end of the tail."""
        p = {}
        b = (.5 - .5 * math.cos(TAU * t / 2)) * (1 - .55 * held(t, 3.3, 3.8, 4.6, 5.0))
        see = held(t, 1.2, 1.32, 3.0, 3.12) - .7 * held(t, 5.0, 5.12, 7.0, 7.3)
        up = held(t, 3.0, 3.15, 4.8, 5.05)
        pos(p, "body", 0, .22 * b + .5 * up, 0)
        turn(p, "body", -1.2 * b - 5 * up, 3 * see, 0)
        turn(p, "hips", 5 * up, -4 * see, 0)
        turn(p, "neck", -3 * up, 13 * see, 0)
        turn(p, "head", 2 * up, 12 * see, 9 * see)
        fans(p, m, lambda i: .10 * b, 3)
        dewlap(p, m, .25 * b + .5 * window(t, 3.4, 3.6, 4.0, 4.4))
        run(p, RASP_TAIL, lambda u: held(u, 1.5, 2.2, 4.4, 5.4) - .7 * held(u, 5.4, 6.0, 6.9, 7.6), t, y=9, lag=.12)
        for i, b_ in enumerate(RASP_TAIL[2:]):
            turn(p, b_, 0, 14 * math.sin(TAU * t / .5 - i) * held(t, 2.4, 2.6, 2.9, 3.1), 0)
        return p
    add("cling", 8.0, cling)

    def stretch(t):
        """Up on its arms, back hollow, one hind leg drawn out behind it as long as it goes, toes last; and down again on the warm stone."""
        p = {}
        w, l = held(t, .2, .9, 2.8, 3.6), held(t, .9, 1.5, 2.7, 3.2)
        tr = tremble(t, 9, 1.6, 1.8, 2.4, 2.7)
        pos(p, "body", .5 * l, 1.4 * w, -.9 * w)
        turn(p, "body", -16 * w, -6 * l, .8 * tr)
        turn(p, "hips", 15 * w, 11 * l, 0)
        turn(p, "neck", -9 * w, 0, 0)
        turn(p, "head", 6 * w, 14 * l, 9 * l)
        turn(p, "jaw", 24 * window(t, 1.6, 2.0, 2.3, 2.7), 0, 0)
        fans(p, m, lambda i: .55 * l + .05 * tr, 8, "l")
        fans(p, m, lambda i: .2 * w, 4, "r")
        run(p, RASP_TAIL, lambda u: held(u, .5, 1.2, 2.7, 3.5), t, x=-6, y=-9, lag=.1)
        return p
    leg = lambda t: held(t, .8, 1.4, 2.7, 3.2)
    add("cling_stretch", 4.0, stretch, {"leg_b_l": lambda t: ((0, -34 * leg(t), 9 * leg(t)), (0, 0, 24 * leg(t) + 5 * tremble(t, 9, 1.6, 1.8, 2.4, 2.7)))})

    def lean(t):
        """The warmth comes from one side: it lets that flank down and lifts the other, one fan opened to it like a hand; after a while, the other."""
        p = {}
        x = held(t, .2, .9, 2.6, 3.1) - held(t, 2.9, 3.6, 5.2, 5.9)
        a = abs(x)
        pos(p, "body", .5 * x, .7 * a, 0)
        turn(p, "body", 0, 0, 15 * x)
        turn(p, "neck", 0, -9 * x, -7 * x)
        turn(p, "head", 5 * a, -8 * x, -6 * x)
        fans(p, m, lambda i: max(0, x) * (.85 - .05 * i) + .04 * math.sin(TAU * t / .8 - .6 * i) * a, 13, "l" )
        fans(p, m, lambda i: max(0, -x) * (.85 - .05 * i) + .04 * math.sin(TAU * t / .8 - .6 * i) * a, 13, "r")
        run(p, RASP_TAIL, lambda u: held(u, .4, 1.2, 2.6, 3.3) - held(u, 3.1, 3.9, 5.2, 6.0), t, y=-10, lag=.1)
        return p
    add("cling_warm", 6.4, lean)

    def edge(t):
        """At the brink: chin over the edge, flat; the tongue out, down there; its whole neck goes over; a pebble's worth of nothing gives under one
        hand, it is flat as paint, fans out for the wind; stays; and draws itself back, tail first, never taking its eyes off it."""
        p = {}
        on = held(t, .2, .8, 5.0, 5.8)
        over = held(t, 1.6, 2.1, 2.85, 2.95)
        flat = snap(t, 2.9, .07, .1) * (1 - sst(4.0, 4.6, t))
        x = look3(t, .8, 1.0, 1.5) + .8 * held(t, 1.9, 2.1, 2.5, 2.7)
        lick = bump(1.15, .09)(t) + bump(1.4, .09)(t) + bump(2.45, .09)(t)
        back = held(t, 4.5, 5.0, 5.4, 6.0)
        pos(p, "body", 0, .6 * on - 1.0 * flat, -1.0 * on - 1.5 * over + .7 * flat + 2.4 * back)
        turn(p, "body", 5 * on + 7 * over - 6 * flat, 0, 0)
        turn(p, "hips", -5 * on - 7 * over + 6 * flat, 0, 0)
        turn(p, "neck", 15 * on + 20 * over - 12 * flat - 12 * back, 15 * x, 0)
        turn(p, "head", 9 * on + 9 * over - 4 * flat, 11 * x, 16 * x)
        tongue(p, lick)
        fans(p, m, lambda i: snap(t, 2.9 + .012 * i, .08, .15) * (1 - sst(3.8 + .05 * i, 4.4 + .05 * i, t)), 5 + 5 * math.sin(TAU * t / .13) * held(t, 2.95, 3.0, 3.3, 3.6))
        run(p, RASP_TAIL, lambda u: over * 1.0 + held(u, 2.9, 3.0, 3.8, 4.4), t, x=11 , lag=.04)
        run(p, RASP_TAIL, lambda u: math.sin(TAU * u / .8) * held(u, 3.4, 3.7, 4.6, 5.2), t, y=11, lag=.1)
        return p
    look3 = lambda t, a, b, d: held(t, a, a + .12, b + .15, b + .27) - held(t, b + .2, b + .32, d, d + .15)
    slip = lambda t: held(t, 2.72, 2.84, 3.4, 3.8)
    add("edge_lie", 6.2, edge, {"leg_f_r": lambda t: ((20 * slip(t), 26 * slip(t), 30 * slip(t)), (0, 0, -20 * slip(t)))})

    def scratch(t):
        """Old skin that won't come off: it bends round till a hind foot reaches its jaw, and that goes, in bursts; it stops, foot in the air, eyes
        half away; again, behind the arm; then the neck along the stone, one side; and a look at what is left."""
        p = {}
        w = held(t, .2, .7, 3.6, 4.1)
        q = math.sin(TAU * t / .13) * SCR(t)
        rub = held(t, 4.1, 4.5, 5.5, 5.8)
        z = math.sin(TAU * (t - 4.4) / .55) * rub
        see = held(t, 5.9, 6.05, 6.5, 6.8)
        pos(p, "body", -.4 * w, .5 * w - .5 * rub, -.9 * z)
        turn(p, "body", 0, 13 * w + 5 * rub, -8 * w + 9 * rub)
        turn(p, "hips", 0, 14 * w, 5 * w)
        turn(p, "neck", 6 * rub, 23 * w + 8 * rub - 26 * see, 0)
        turn(p, "head", 4 * w + 8 * rub + 1.8 * q, 15 * w - 20 * see, 26 * w + 4 * q + 42 * rub - 8 * see)
        turn(p, "jaw", 9 * window(t, 2.1, 2.25, 2.5, 2.7), 0, 0)
        fans(p, m, lambda i: .22 * w, 5, "r")
        dewlap(p, m, .5 * w)
        run(p, RASP_TAIL, lambda u: held(u, .3, .9, 3.5, 4.1), t, y=16, lag=.08)
        run(p, RASP_TAIL, lambda u: math.sin(TAU * (u - 4.4) / .55) * held(u, 4.4, 4.6, 5.4, 5.8), t, y=8, lag=.07)
        return p
    SCR = lambda t: held(t, .85, .95, 1.4, 1.5) + held(t, 1.62, 1.7, 2.05, 2.15) + held(t, 2.75, 2.85, 3.4, 3.55)
    def kick(t):
        w, q = held(t, .45, .8, 3.5, 3.9), math.sin(TAU * t / .13) * SCR(t)
        return (-14 * w, 52 * w + 13 * q, 44 * w + 6 * q), (0, 24 * w, -46 * w + 9 * q)
    add("slough_scratch", 7.0, scratch, {"leg_b_l": kick})

    def snapping(t):
        """A mote goes by. One eye; its head goes after it in jerks, up, over; the whole of it draws back into its tail; it snaps, past it; shuts its
        mouth, opens it: nothing in there. It goes back to being stone."""
        p = {}
        x = -.7 * snap(t, .4, .07, .15) + 1.0 * snap(t, .9, .07, .15) + .75 * snap(t, 1.35, .07, .15) - 1.05 * sst(3.4, 3.8, t)
        on = held(t, .3, .7, 3.8, 4.5)
        y = .3 * snap(t, .4, .07, 0) + .3 * snap(t, .9, .07, 0) + .4 * snap(t, 1.35, .07, 0)
        up = y * (1 - sst(3.0, 3.6, t))
        coil = held(t, 1.7, 2.2, 2.3, 2.36)
        go = snap(t, 2.32, .08, .2) * (1 - sst(2.6, 3.0, t))
        chew = bump(3.0, .08)(t) + bump(3.25, .08)(t)
        pos(p, "body", .5 * x * go, .9 * up + 1.1 * go - .5 * coil, 1.7 * coil - 2.6 * go)
        turn(p, "body", -11 * up - 5 * go + 4 * coil, 5 * x, 0)
        turn(p, "hips", 11 * up + 5 * go - 4 * coil, -7 * x, 0)
        turn(p, "neck", -13 * up - 8 * go, 19 * x, 0)
        turn(p, "head", -7 * up + 9 * coil + 6 * chew, 15 * x, 17 * x * up + 24 * held(t, 3.35, 3.5, 3.8, 4.1))
        turn(p, "jaw", 7 * coil + 36 * window(t, 2.24, 2.34, 2.38, 2.45) + 12 * chew + 20 * window(t, 3.45, 3.6, 3.8, 4.0), 0, 0)
        fans(p, m, lambda i: .8 * go + .15 * on, 14 * go)
        run(p, RASP_TAIL, lambda u: math.sin(TAU * u / .5) * held(u, 1.6, 1.8, 2.25, 2.35), t, y=17, lag=.08)
        run(p, RASP_TAIL, lambda u: snap(u, 2.33, .1, .2) * (1 - sst(2.7, 3.2, u)), t, x=-10, lag=.03)
        return p
    add("mote_snap", 4.8, snapping)

    def own_tail(t):
        """The end of its tail twitches. It sees that. It twitches again; the head goes low, creeps round to it; a snap; it has it, and it is its own; it
        lets go, and looks the other way."""
        p = {}
        tw = math.sin(TAU * t / .2) * (held(t, .2, .3, .6, .7) + held(t, 1.4, 1.5, 1.8, 1.9) + .5 * held(t, 2.4, 2.5, 2.7, 2.8))
        r = .45 * held(t, .7, .85, 3.0, 3.1) + .55 * sst(1.9, 2.9, t) * (1 - sst(3.95, 4.7, t)) + .45 * held(t, 3.0, 3.1, 3.95, 4.7)
        r = min(1, r)
        go = snap(t, 3.05, .07, .2) * (1 - sst(3.8, 4.0, t))
        tug = bump(3.4, .09)(t) + bump(3.6, .08)(t)
        ow = snap(t, 3.72, .06, .2) * (1 - sst(4.0, 4.4, t))
        away = held(t, 4.6, 4.85, 5.6, 6.1)
        pos(p, "body", 0, -.4 * r + .8 * go + .8 * ow, 0)
        turn(p, "body", 0, 24 * r - 9 * away, 0)
        turn(p, "hips", 0, 22 * r, 0)
        turn(p, "neck", 4 * r - 8 * ow, 38 * r - 6 * tug - 21 * away, 0)
        turn(p, "head", 6 * r - 9 * ow - 5 * away, 34 * r + 5 * go - 5 * tug - 16 * away, 12 * r - 9 * away)
        turn(p, "jaw", 28 * window(t, 2.95, 3.05, 3.1, 3.16) + 8 * go + 20 * ow, 0, 0)
        for i, b in enumerate(RASP_TAIL):
            turn(p, b, -2 * go, (20, 28, 32, 34)[i] * -1 * -r * (1 - .25 * ow) + (3, 8, 18, 26)[i] * tw + 4 * tug, 0)
        fans(p, m, lambda i: .5 * ow, 9)
        return p
    add("tail_own", 6.4, own_tail)

    def taste(t):
        """It tastes the ground: here; a hand's breadth on; there it stays, and its tongue goes over it slowly, head down, tail up; it lifts its chin and
        thinks about that; licks its own eye."""
        p = {}
        a, b, c_ = held(t, .2, .5, .95, 1.15), held(t, 1.1, 1.35, 1.75, 1.95), held(t, 1.95, 2.3, 3.7, 4.1)
        lick = bump(.65, .09)(t) + bump(.88, .09)(t) + bump(1.55, .1)(t)
        long_ = max(0, math.sin(TAU * (t - 2.3) / .5)) * held(t, 2.3, 2.4, 3.6, 3.7)
        think = held(t, 4.0, 4.3, 5.0, 5.5)
        x = 1.0 * a - .9 * b + .25 * c_ + .3 * c_ * math.sin(TAU * (t - 2.3) / 1.0)
        low = a + b + 1.25 * c_
        pos(p, "body", 0, .5 * low, .3 * low - .5 * long_)
        turn(p, "body", 7 * low - 11 * think, 5 * x, 0)
        turn(p, "hips", -7 * low + 11 * think, -7 * x, 0)
        turn(p, "neck", 8 * low - 9 * think, 21 * x, 0)
        turn(p, "head", 7 * low - 5 * long_ - 5 * think, 13 * x + 14 * think, 6 * x + 17 * think)
        tongue(p, lick + long_ + 1.3 * window(t, 4.5, 4.62, 4.78, 4.9))
        turn(p, "tongue", -32 * window(t, 4.5, 4.62, 4.78, 4.9), 28 * window(t, 4.5, 4.62, 4.78, 4.9), 0)
        dewlap(p, m, .7 * think)
        fans(p, m, lambda i: .18 * c_, 5)
        run(p, RASP_TAIL, lambda u: held(u, 1.9, 2.6, 3.6, 4.2), t, x=12, lag=.06)
        run(p, RASP_TAIL, lambda u: math.sin(TAU * u / 1.1), t, y=6 * (a + b + c_ > 0) * held(t, .3, .6, 4.4, 5.0), lag=.1)
        return p
    add("stone_taste", 5.8, taste)

    def shade(t):
        """Both fans raised off its flanks, slowly, rib after rib, till it stands in the air of them; they tremble; it lets the wind lift it on its toes and
        lets one down, and the other."""
        p = {}
        o = lambda i, late=0: sst(.4 + .16 * i, 1.1 + .16 * i, t) * (1 - sst(4.3 + late + .05 * (5 - i), 4.8 + late + .05 * (5 - i), t))
        up = held(t, .6, 1.6, 4.4, 5.3)
        gust = math.sin(TAU * t / .9) * held(t, 1.9, 2.3, 3.9, 4.3)
        pos(p, "body", .4 * gust, 1.5 * up + .4 * gust, 0)
        turn(p, "body", -5 * up, 0, 6 * gust)
        turn(p, "hips", 4 * up, 0, 0)
        turn(p, "neck", -8 * up, 0, -4 * gust)
        turn(p, "head", 4 * up, 0, -4 * gust)
        for s, late in (("l", 0), ("r", .3)):
            for_ = lambda i, late=late: o(i, late)
            fans(p, m, for_, 22 + 6 * gust * (1 if s == "l" else -1) + 5 * math.sin(TAU * t / .16) * held(t, 2.3, 2.4, 2.8, 3.0), s)
        dewlap(p, m, .5 * up)
        run(p, RASP_TAIL, lambda u: math.sin(TAU * u / 1.8) * held(u, 1.0, 1.6, 4.2, 5.0), t, y=10, lag=.14)
        run(p, RASP_TAIL, lambda u: held(u, 1.0, 1.6, 4.2, 5.0), t, x=5, lag=.06)
        return p
    add("fan_air", 5.8, shade)

    # Two of them: push-ups, one after the other, as lizards do. The answer is the same thing a little late and a little lower.
    def answer(own):
        big = 1 if own else .8

        def f(t):
            p = {}
            beats = (.5, .86, 1.5) if own else (1.95, 2.3, 2.62, 3.3)
            u = sum(arc(t, b - .2, b + .24) for b in beats) * big
            see = held(t, 2.0, 2.2, 3.8, 4.2) if own else held(t, .3, .6, 1.6, 1.8)
            last = held(t, 3.6, 3.85, 4.4, 4.8)
            pos(p, "body", 0, 2.2 * u + .8 * last, 0)
            turn(p, "body", -17 * u - 7 * last, 0, 0)
            turn(p, "hips", 15 * u + 6 * last, 0, 0)
            turn(p, "neck", -5 * u - 4 * last, 0, 0)
            turn(p, "head", 11 * u, 0, (24 if own else -24) * see)
            dewlap(p, m, min(1, u + last))
            fans(p, m, lambda i: .35 * u + .6 * last, 14)
            run(p, RASP_TAIL, lambda v: math.sin(TAU * v / 1.0) * held(v, .3, .8, 4.2, 4.8), t, y=11, lag=.1)
            return p
        return f
    add("nod_first", 5.1, answer(True))
    add("nod_after", 5.1, answer(False))
    return out


# ====================================================================== Knucklebone: a crab that is particular about its house
def crab():
    from crab_company_antics import LEG_IDS, blink, eyes, soft, touch
    from moments import Moments
    from posekit import pos, scl
    from posekit import rot as turn
    from water_antics import CRAB_LEGS, LR, feelers, house
    m = Moments("knucklebone", "idle", legs=CRAB_LEGS)
    out = {}

    def add(name, length, fn, plant=True):
        if not ONLY or name in ONLY:
            out[name] = m.once(length, lambda t: soft(p) if "body" in (p := fn(t)) and "rotation" in p["body"] and "tail" not in p else p, plant=plant)
    look = lambda t, *q: sum(s * held(t, a, a + .2, b, b + .25) for s, a, b in q)
    palps = lambda p, t, w: [turn(p, f"palp_{s}", (20 * math.sin(TAU * t / .3 + (0 if k > 0 else 2))) * w, 0, 0) for s, k in LR]

    def idle(t):
        """Eight seconds at its own door: the eyes each on something else, then both on one thing; feelers; a claw put otherwise; the house let down
        on the ground for a while, and taken up."""
        p = {}
        b = .5 - .5 * math.cos(TAU * t / 2)
        sit = held(t, 3.0, 3.7, 6.2, 6.9)
        x = look(t, (1, 1.0, 2.3), (-1, 4.4, 5.8))
        pos(p, "body", .5 * x, .3 * b - .7 * sit, -.2 * x)
        turn(p, "body", -1 * b + 2 * sit, 5 * -x, 2 * x)
        house(p, .25 * b * (1 - sit) - .7 * sit, 0, 1.5 * sit, 1.4 * x + 1.2 * ring(t, 3.7, 3, .3))
        turn(p, "stalk_l", 6 * held(t, .6, .8, 2.0, 2.3), 0, 15 * held(t, .9, 1.05, 2.5, 2.7) - 12 * held(t, 4.5, 4.7, 5.7, 6.0))
        turn(p, "stalk_r", -5 * held(t, 3.2, 3.4, 4.2, 4.4), 0, 15 * held(t, 1.5, 1.65, 2.4, 2.6) - 16 * held(t, 3.2, 3.4, 5.9, 6.1))
        blink(p, (t, 2.75), (t, 6.4))
        turn(p, "arm_r", -8 * held(t, 5.0, 5.3, 6.0, 6.5) - 1.5 * b, 9 * held(t, 5.0, 5.3, 6.0, 6.5), 0)
        turn(p, "finger_r", -15 * bump(5.7, .1)(t), 0, 0)
        turn(p, "arm_l", -10 * held(t, 1.9, 2.1, 2.9, 3.2), 0, 0)
        turn(p, "finger_l", -20 * bump(2.4, .09)(t) - 20 * bump(2.65, .09)(t), 0, 0)
        feelers(p, lambda u: math.sin(TAU * u / 1.6) * min(1, u, max(0, 8 - u)), t, 10)
        palps(p, t, held(t, .4, .6, 1.1, 1.3) + held(t, 6.7, 6.9, 7.3, 7.6))
        return p
    add("idle", 8.0, idle)

    def drowse(t):
        """The house comes down first; then the eyes, one, the other; it is a skull with claws; one eye comes up to see whether anybody noticed."""
        p = {}
        w = sst(.3, 1.4, t) * (1 - sst(5.7, 6.5, t))
        l, r = sst(1.0, 2.2, t) * (1 - sst(5.6, 6.1, t)), sst(1.8, 3.0, t) * (1 - snap(t, 4.4, .16, .12))
        start = snap(t, 3.6, .08, .2) * (1 - sst(3.75, 4.1, t))
        pos(p, "body", 0, -1.3 * w + .4 * start, .8 * w)
        turn(p, "body", 5 * w, 0, 3 * w)
        house(p, -1.0 * w + .4 * start, 0, 4 * w, 4 * w + 2 * ring(t, 1.4, 3, .3))
        turn(p, "stalk_l", 44 * l, 0, -8 * l)
        turn(p, "stalk_r", 48 * r * (1 - .4 * start), 0, 8 * r + 18 * held(t, 4.7, 4.85, 5.2, 5.4) - 14 * held(t, 5.3, 5.45, 5.8, 6.1))
        scl(p, "stalk_r", 1, 1 + .35 * held(t, 4.4, 4.6, 5.8, 6.2), 1)
        turn(p, "arm_r", 6 * w, -9 * w, 0)
        turn(p, "arm_l", 6 * w, 11 * w, 0)
        feelers(p, lambda u: held(u, .8, 1.8, 4.3, 4.8), t, 24)
        return p
    add("idle_drowse", 6.8, drowse)

    def wipe(t):
        """It wipes its eyes: a feeler and the small claw, up one stalk and over; looks through it; the other; and a shake of both."""
        p = {}
        a, b = held(t, .3, .6, 1.9, 2.1), held(t, 2.5, 2.8, 4.0, 4.2)
        q = math.sin(TAU * t / .46)
        pos(p, "body", 0, -.4 * (a + b), 0)
        turn(p, "body", 3 * (a + b), -4 * a + 4 * b, 4 * a - 5 * b)
        house(p, -.2 * (a + b), 0, 0, 2 * a - 2 * b)
        turn(p, "stalk_l", 36 * a + 9 * q * a, 0, -11 * a + 6 * tremble(t, 8, 4.5, 4.6, 4.9, 5.1))
        turn(p, "stalk_r", 36 * b + 9 * q * b, 0, 11 * b + 6 * tremble(t, 8, 4.5, 4.6, 4.9, 5.1))
        turn(p, "arm_l", -34 * a + 9 * q * a - 28 * b, 24 * a + 46 * b, 0)
        turn(p, "claw_l", -26 * a - 26 * b + 10 * q * (a + b), 22 * a + 24 * b, 0)
        turn(p, "finger_l", -24 * (a + b), 0, 0)
        turn(p, "arm_r", 0, 9 * b, 0)
        palps(p, t, a + b)
        feelers(p, lambda u: held(u, .3, .7, 4.0, 4.4), t, 12, 9)
        return p
    add("idle_wipe", 5.4, wipe)

    def shrug_house(t):
        """The house doesn't sit right: a heave of it to one side, a heave to the other, a bump; it stands and feels whether it does now. Nearly. One more."""
        p = {}
        x = held(t, .5, .75, .95, 1.15) - held(t, 1.15, 1.4, 1.6, 1.8)
        hop = arc(t, 2.0, 2.3) + .7 * arc(t, 3.75, 4.0)
        low = window(t, .1, .35, .4, .6) + window(t, 1.75, 1.92, 1.96, 2.05) + window(t, 3.5, 3.68, 3.72, 3.8)
        bang = ring(t, 2.3, 5, .12) + .7 * ring(t, 4.0, 5, .1)
        feel = held(t, 2.6, 2.85, 3.3, 3.55)
        pos(p, "body", .9 * x, .9 * abs(x) - 1.1 * low + .9 * hop, -.3 * low)
        turn(p, "body", 3 * low - 3 * abs(x), 0, 6 * x)
        house(p, 1.1 * abs(x) - 1.0 * low + 2.6 * hop + .2 * abs(bang), 0, 3 * hop, 13 * x + 3 * bang)
        eyes(p, .2 * feel, 26 * feel + 4 * low, 9 * x)
        turn(p, "arm_l", 5 * abs(x), -14 * abs(x), 0)
        turn(p, "arm_r", 5 * abs(x), 14 * abs(x), 0)
        feelers(p, lambda u: held(u, .4, .6, 1.8, 2.2) + held(u, 3.6, 3.7, 4.0, 4.4), t, -12, 8)
        return p
    add("idle_house", 4.8, shrug_house)

    # What it does when it has turned to its own door: legs that walk while the body turns (nothing holds the feet here).
    def walking(p, t, go, w=1.0):
        for i, s in LEG_IDS:
            k = 1 if s == "l" else -1
            g = math.sin(TAU * t / .2) * (1 if (i + (s == "r")) % 2 else -1) * go
            turn(p, f"leg_{i}_{s}", 0, 17 * g, k * 15 * max(0, g))
            turn(p, f"shin_{i}_{s}", 0, 0, -k * 6 * max(0, g))

    SWEEP = (2.1, 2.6, 3.1, 3.45, 3.8)

    def sweep(t):
        """Cleaning day. The house is let down; it comes out of it, soft tail and all, looks about, turns round and goes at the inside with both claws:
        out it comes behind it, load after load; it looks in with one eye, and once more; turns, and backs in, and takes its house up."""
        p = {}
        away_, back = sst(.45, .95, t), sst(5.6, 6.3, t)
        face = sst(1.15, 1.8, t) - sst(4.9, 5.5, t)
        go = held(t, .45, .5, .9, 1.0) + held(t, 1.1, 1.2, 1.75, 1.85) + held(t, 4.85, 4.95, 6.2, 6.35)
        o = away_ * (1 - back)
        fl = sum(snap(t, c, .1, .2) * (1 - sst(c + .13, c + .33, t)) for c in SWEEP)
        reach = sum(window(t, c - .24, c - .1, c - .02, c + .06) for c in SWEEP)
        see = held(t, 4.05, 4.25, 4.65, 4.85)
        lift = held(t, 6.35, 6.55, 6.6, 6.75)
        set_ = window(t, .05, .25, 6.35, 6.6)
        pos(p, "body", 0, -.6 * o + .5 * fl + .8 * lift, -8.7 * o + (2.6 * reach + 1.4 * see - .9 * fl) * face)
        turn(p, "body", 10 * reach - 9 * fl - 2 * see, 180 * face, 13 * see)
        house(p, -1.9 * set_ + 1.2 * lift, 0, -3 * lift, 4 * ring(t, .26, 5, .12) + 3 * ring(t, 6.3, 5, .12) + .9 * fl)
        walking(p, t, go)
        for n, (s, k) in enumerate(LR):
            a = sum((1 if (i + n) % 2 else .45) * window(t, c - .24, c - .1, c - .02, c + .06) for i, c in enumerate(SWEEP))
            f = sum((1 if (i + n) % 2 else .45) * snap(t, c, .1, .2) * (1 - sst(c + .13, c + .33, t)) for i, c in enumerate(SWEEP))
            turn(p, f"arm_{s}", 15 * a - 30 * f, -k * 48 * f + k * 9 * a, 0)
            turn(p, f"claw_{s}", 9 * a, -k * 30 * f, 0)
            turn(p, f"finger_{s}", -22 * a, 0, 0)
        eyes(p, .35 * see, 7 * reach, 12 * see + 18 * look(t, (1, .8, 1.05), (-1, 1.0, 1.2)))
        feelers(p, lambda u: held(u, 4.0, 4.2, 4.6, 4.9), t, 20, 0)
        turn(p, "tail", -14 * o, 9 * math.sin(TAU * t / .3) * go * o, 0)
        turn(p, "tail_2", -20 * o, 12 * math.sin(TAU * t / .3 - .9) * go * o, 0)
        return p
    add("house_sweep", 7.0, sweep, plant=False)

    def air(t):
        """It airs the house: heaves the front of it up, back, till it stands on its hinder edge and the door is all sky; holds it there on its shoulders,
        shaking; fans with one claw; it slips; caught; and down with a bang. It breathes in."""
        p = {}
        low = window(t, .05, .3, .36, .6)
        up = sst(.45, 1.1, t) * (1 - sst(4.75, 4.95, t))
        slip = window(t, 3.5, 3.62, 3.7, 4.05)
        tr = tremble(t, 9, 1.0, 1.2, 3.4, 3.6) + 1.6 * tremble(t, 9, 3.6, 3.7, 4.1, 4.5)
        fan = math.sin(TAU * t / .36) * held(t, 1.5, 1.7, 3.2, 3.4)
        bang = ring(t, 4.95, 5, .13)
        sigh = held(t, 5.4, 5.8, 6.1, 6.5)
        h = up * (1 - .45 * slip)
        pos(p, "body", .1 * tr, -1.3 * low + 1.9 * h - .8 * window(t, 4.85, 4.95, 5.1, 5.4) + .6 * sigh, .7 * low + 1.7 * up)
        turn(p, "body", 5 * low - 15 * h - 4 * sigh, 0, .6 * tr)
        house(p, -.6 * low + 2.2 * h + .3 * abs(bang), 2.2 * h, 3 * low - 31 * h + 2 * bang, .8 * tr + 2 * bang)
        turn(p, "arm_r", 10 * low - 74 * h, 12 * h, 0)
        turn(p, "claw_r", -26 * h, 0, 0)
        turn(p, "arm_l", 8 * low - 30 * up - 9 * fan - 26 * slip, -20 * up + 30 * fan + 22 * slip, 0)
        turn(p, "claw_l", 0, 16 * fan, 0)
        eyes(p, .25 * h, 10 * h, 9 * look(t, (1, 1.6, 2.2), (-1, 2.4, 3.1)))
        blink(p, (t, 4.98))
        feelers(p, lambda u: held(u, .6, 1.0, 4.6, 4.9) + .4 * math.sin(TAU * u / .4) * held(u, 1.4, 1.6, 3.2, 3.4), t, -16, 14)
        return p
    add("house_air", 6.8, air)

    HEAVE = (1.35, 2.2, 3.15)

    def heave(t):
        """That would make a house. It takes the measure of it with its feelers, gets the great claw under, and heaves. Settles its feet; heaves; everything
        shakes, its own house too; the claw comes off and it sits down hard. It gives the thing a push with the small one and will not look at it."""
        p = {}
        feel = held(t, .1, .35, .9, 1.1)
        on = held(t, .9, 1.15, 3.55, 3.62)
        pull = sum((.7, .85, 1.2)[i] * held(t, c, c + .2, c + (.3, .35, .38)[i], c + (.55, .6, .45)[i]) for i, c in enumerate(HEAVE))
        tr = tremble(t, 12, 1.5, 1.6, 1.7, 1.85) + tremble(t, 12, 2.35, 2.45, 2.6, 2.75) + 1.8 * tremble(t, 12, 3.2, 3.3, 3.5, 3.6)
        sit = snap(t, 3.6, .1, .15) * (1 - sst(4.4, 4.9, t))
        push = arc(t, 5.0, 5.35)
        huff = held(t, 5.4, 5.65, 6.3, 6.8)
        pos(p, "body", .15 * tr, -.9 * on + 1.9 * pull - 1.4 * sit, -1.9 * on - .8 * feel + 1.2 * pull + 3.0 * sit - 1.5 * push)
        turn(p, "body", 8 * on - 17 * pull - 12 * sit + 4 * push, -20 * huff, .8 * tr)
        house(p, -.6 * on + 1.2 * pull - .8 * sit, 1.4 * sit - .6 * on, 4 * on - 9 * pull - 6 * sit, 1.6 * tr + 7 * ring(t, 3.68, 5, .15))
        turn(p, "arm_r", 9 * on - 30 * pull - 40 * sit, -9 * on + 14 * sit, 0)
        turn(p, "claw_r", 2 * on - 6 * pull, 0, 0)
        turn(p, "finger_r", -30 * held(t, .85, 1.05, 1.15, 1.3) - 34 * sit, 0, 0)
        turn(p, "arm_l", 7 * on - 22 * pull - 32 * sit - 14 * push, 12 * on - 20 * sit + 16 * push, 0)
        turn(p, "finger_l", -24 * sit, 0, 0)
        eyes(p, .3 * sit, -14 * on + 12 * pull, 8 * feel * math.sin(TAU * t / .7) - 22 * huff, 7 * sit)
        blink(p, (t, 3.7), (t, 4.1))
        touch(p, t, .15, .75)
        return p
    add("stone_heave", 7.1, heave)

    def rock(t):
        """On the brink the house has its own ideas: it leans out over; so does the crab, not of its own will; all legs back; it goes the other way, too far;
        out again, less; it holds quite still until that is over, and shuffles in from there."""
        p = {}
        look_ = held(t, .1, .4, .7, 1.0)
        x = snap(t, 1.0, .35, .1) * (1 - sst(1.65, 1.95, t)) - .75 * held(t, 1.75, 2.05, 2.15, 2.5) + .5 * held(t, 2.4, 2.65, 2.75, 3.1) - .2 * held(t, 3.0, 3.2, 3.3, 3.6)
        still = held(t, 3.4, 3.6, 4.4, 4.6)
        claw = math.sin(TAU * t / .2) * held(t, 1.25, 1.35, 1.7, 1.9)
        back = held(t, 4.6, 4.9, 5.6, 6.1)
        f, b = max(0, x), max(0, -x)
        pos(p, "body", 0, 1.1 * f + 1.1 * b - 1.4 * still, -2.4 * x + 2.2 * back - .6 * look_)
        turn(p, "body", 17 * x + 7 * look_ + 2 * still, 0, 1.5 * claw)
        house(p, 1.9 * f + 1.2 * b - 1.0 * still, -1.7 * f + 1.0 * b + 2.0 * back, 27 * x, 3 * claw + 5 * math.sin(TAU * t / .3) * back * held(t, 4.6, 4.7, 5.0, 5.2))
        for s, k in LR:
            turn(p, f"arm_{s}", -46 * f + 12 * b + 14 * still, -k * (30 * f + 8 * b - 16 * still) - 14 * claw, 0)
            turn(p, f"finger_{s}", -30 * f, 0, 0)
        eyes(p, .5 * f + .2 * still, 24 * f - 20 * look_ - 9 * b, 0, 9 * f)
        turn(p, "stalk_r", 0, 0, 20 * held(t, 4.0, 4.1, 4.3, 4.45))
        blink(p, (t, 3.75))
        feelers(p, lambda u: f + .8 * held(u, .1, .4, .8, 1.0) - .4 * still, t, -8, 20)
        return p
    add("edge_rock", 6.4, rock)

    def polish(t):
        """The great claw is laid before it, and the small one goes over it, down, down, down; it is turned; the other side; a breath on it; held up to be
        looked at with one eye and with the other. It shuts it, once."""
        p = {}
        on = held(t, .1, .5, 3.9, 4.2)
        rub = held(t, .6, .75, 1.9, 2.05) + held(t, 2.4, 2.55, 3.6, 3.8)
        q = math.sin(TAU * t / .42) * rub
        twist = held(t, 1.95, 2.25, 3.7, 4.0)
        up = held(t, 4.1, 4.5, 6.1, 6.6)
        shut = bump(5.75, .08)(t)
        e = look(t, (1, 4.5, 5.0), (-1, 5.1, 5.6))
        pos(p, "body", .4 * q, -.5 * on + 1.0 * up, 0)
        turn(p, "body", 5 * on - 10 * up, -5 * on, 2.5 * q)
        house(p, -.4 * on + .7 * up, 0, 2 * on - 4 * up, 1.5 * q)
        turn(p, "arm_r", -13 * on - 48 * up, -22 * on - 10 * up, 26 * twist)
        turn(p, "claw_r", -7 * on - 14 * up, 9 * on, 14 * twist)
        turn(p, "finger_r", -30 * up * (1 - shut), 0, 0)
        turn(p, "arm_l", -25 * on + 7 * q, 38 * on + 11 * q, 0)
        turn(p, "claw_l", 14 * on - 9 * q, 13 * on + 12 * q, 0)
        eyes(p, .3 * up, -17 * on + 7 * up, -7 * on + 17 * e)
        palps(p, t, on)
        feelers(p, lambda u: held(u, .4, .7, 3.8, 4.1), t, 9, 14)
        return p
    add("claw_polish", 6.8, polish)

    def moss(t):
        """Moss for the roof: it feels it over, pinches some out, and up it goes, as far over its head as an arm goes; pat, pat; not there, there; and it backs
        a little out from under to see how that looks."""
        p = {}
        feel = held(t, .1, .4, .9, 1.1)
        down = held(t, .85, 1.15, 1.5, 1.7) + held(t, 3.55, 3.8, 4.05, 4.25)
        up = held(t, 1.6, 2.0, 3.2, 3.6) + held(t, 4.15, 4.5, 5.3, 5.7)
        pat = sum(bump(c, .08)(t) for c in (2.25, 2.55, 2.8, 4.75, 5.0))
        see = held(t, 5.6, 5.95, 6.5, 6.9)
        pos(p, "body", 0, -1.0 * down + 1.9 * up - .4 * pat + .5 * see, -1.6 * down + .4 * up - 2.2 * see)
        turn(p, "body", 10 * down - 19 * up + 3 * pat - 15 * see, 6 * up, -5 * up)
        house(p, -.4 * down + .9 * up - .7 * pat, 0, 3 * down - 6 * up - 3 * pat, 3 * ring(t, 2.85, 5, .15) + 3 * ring(t, 5.05, 5, .15))
        turn(p, "arm_l", 12 * down - 112 * up + 20 * pat, 12 * down + 10 * up, 0)
        turn(p, "claw_l", 2 * down - 44 * up + 12 * pat, 18 * down, 0)
        turn(p, "finger_l", -34 * window(t, .9, 1.1, 1.3, 1.42) - 34 * window(t, 3.6, 3.75, 3.9, 4.0), 0, 0)
        turn(p, "arm_r", 9 * down + 14 * up, 14 * up, 0)
        eyes(p, .3 * up + .5 * see, 26 * up - 14 * down + 34 * see, 7 * up)
        touch(p, t, .15, .75)
        return p
    add("moss_roof", 7.2, moss)

    # Two of them, claw in claw: pull, and pull; one of them lets go.
    def tug(first):
        s_ = 1 if first else -1

        def f(t):
            p = {}
            near = held(t, .1, .5, 4.05, 4.15)
            hold_ = held(t, .75, .85, 4.05, 4.1)
            x = s_ * (.8 * held(t, 1.1, 1.35, 1.7, 1.9) - held(t, 1.85, 2.1, 2.5, 2.75) + .7 * held(t, 2.7, 2.9, 3.1, 3.3)) + held(t, 3.3, 3.6, 4.0, 4.1) * (1 if first else .8)
            tr = tremble(t, 11, 1.3, 1.4, 1.6, 1.75) + tremble(t, 11, 2.05, 2.15, 2.4, 2.6) + 1.5 * tremble(t, 11, 3.5, 3.6, 3.95, 4.08)
            sit = snap(t, 4.08, .1, .12) * (1 - sst(4.9, 5.4, t)) * (1 if first else .55)
            see = held(t, 5.0, 5.2, 5.6, 6.0)
            pos(p, "body", .1 * tr, -.6 * near - .5 * abs(x) - 1.3 * sit, -2.6 * near + 2.5 * x + 2.8 * sit)
            turn(p, "body", 5 * near - 10 * x - 16 * sit, 4 * near, 1.0 * tr)
            house(p, -.3 * near + .4 * abs(x) - .8 * sit, -.8 * near + 1.4 * x + 1.4 * sit, 2 * near - 5 * x - 7 * sit, 1.7 * tr + 8 * ring(t, 4.18, 5, .15))
            turn(p, "arm_r", -13 * near + 7 * x - 34 * sit, -22 * near + 16 * sit, 0)
            turn(p, "claw_r", 5 * near, 9 * near, 0)
            turn(p, "finger_r", -40 * held(t, .3, .55, .72, .8) - 38 * sit, 0, 0)
            turn(p, "arm_l", 6 * near - 24 * sit, -18 * near - 14 * sit, 0)
            eyes(p, .3 * sit + .3 * see, -9 * near + 12 * abs(x), (15 if first else -9) * see, 8 * sit)
            blink(p, (t, 4.2), (t, 4.55))
            feelers(p, lambda u: held(u, .3, .7, 4.0, 4.1) + 1.4 * held(u, 4.1, 4.2, 4.7, 5.0), t, -16, 14)
            return p
        return f
    add("tug_first", 6.2, tug(True))
    add("tug_other", 6.2, tug(False))
    return out





MAKE = {"seam": ("seam_crawler", lambda: seam()), "chime": ("chime_crawler", lambda: chime()), "chainbound": ("chainbound_crawler", lambda: chainbound()), "chorus": ("chorus_crawler", lambda: chorus()), "rasp": ("rasp", lambda: rasp()),
        "crab": ("knucklebone", lambda: crab())}
if __name__ == "__main__":
    names = [a for a in sys.argv[1:] if not a.startswith("--") and not (ONLY and a == ",".join(ONLY))]
    for name, (model, make) in MAKE.items():
        if not names or name in names:
            print(model)
            write(model, make())
