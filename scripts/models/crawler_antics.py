#!/usr/bin/env python3
"""What the Crawlers do about a player and in their meetings (alive/antic/CrawlerAntics): clips made with crawler_moods.py's
Mood, so they begin and end on the main idle's first pose and every foot stands still or is seen to step.

    OPENBLAS_NUM_THREADS=1 python3 scripts/models/crawler_antics.py [seam|chime|chainbound|chorus|moth ...] [--only clip,clip]
Directions as there: +X pitches nose-down, -Y turns to the creature's left, foot moves are (outward, up, forward) in px.
"""
import math
import sys

from animlib import TAU, bump, write
from crawler_moods import LEGS, PAIR, Mood, arc, fangs, plus, rot, snap
from posekit import ss, sst, window

ONLY = sys.argv[sys.argv.index("--only") + 1].split(",") if "--only" in sys.argv else None


def at(b, pos=(0, 0, 0), turn=(0, 0, 0)):
    return {b: {"position": list(pos), "rotation": list(turn)}}


def tremble(t, hz, *w):
    """A shiver of hz while window(t, *w) is open."""
    return window(t, *w) * math.sin(TAU * hz * t)


def ring(t, t0, hz, fade):
    """What a blow at t0 leaves swinging."""
    return math.exp(-(t - t0) / fade) * math.sin(TAU * hz * (t - t0)) if t > t0 else 0.0


def turned(m, k, deg, about=0.0):
    """Where leg k's foot goes when the creature has turned by deg to its left where it stands."""
    a = math.radians(deg)
    x, z = m.feet[k][0], m.feet[k][2] - about
    nx, nz = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
    return -m.sides[k] * (nx - x), 0.0, -(nz - z)


def path(t, *keys, lift=1.8):
    """A foot's way: [(from, to, (outward, up, forward))]; it is picked up for each step."""
    p = (0.0, 0.0, 0.0)
    for a, b, q in keys:
        w = ss(a, b, t)
        high = lift * arc(t, a, b) if q[1] < 1 and p[1] < 1 else 0
        p = tuple(x + (y - x) * w for x, y in zip(p, q))
        p = (p[0], p[1] + high, p[2])
        if t < b:
            break
    return p


class Hunter:
    """The builder of one hunting Crawler, and the part only it has."""

    def __init__(self, model, extra):
        self.extra = extra
        self.m = Mood(model, LEGS, ease=.006, keep=[("head", -1, ["fang_left", "fang_right"]), ("abdomen", 1, ["abdomen"])] + ([("chain_1", 1, [f"chain_{k}" for k in range(1, 6)])] if extra == "chain" else []))
        self.clips = {}

    def add(self, name, length, pose, foot=None, ends=.15, rate=30):
        if ONLY and name not in ONLY:
            return
        self.clips[name] = self.m.clip(length, pose, foot, ends=ends, rate=rate)
        print("%-16s a planted foot misses its place by at most %.2f px" % (name, self.m.miss))

    def dress(self, lift=0.0, shake=0.0):
        if self.extra == "spines":
            return {"spines": {"rotation": [26 * lift, 0, 9 * shake], "scale": [1, 1 + .45 * max(-.7, lift), 1]}}
        if self.extra == "crystals":
            return {"crystals": {"rotation": [8 * lift, 3 * shake, 10 * shake], "scale": [1 + .06 * lift, 1 + .16 * lift, 1 + .06 * lift]}}
        return {"plate_front": rot(-9 * lift, 0, 3 * shake), "plate_back": rot(9 * lift, 0, -3 * shake)}


def chain(lift=lambda k: 0.0, swing=lambda k: 0.0):
    return {f"chain_{k + 1}": rot(lift(k), swing(k)) for k in range(5)}


# ====================================================================== Seam Crawler
def seam():
    h = Hunter("seam_crawler", "spines")
    dress = h.dress

    # It drops flat the moment it sees you, dead still; then it goes up on its long legs, higher than one thinks it could,
    # and turns its head on one side and on the other, judging how big you are.
    def pose(t):
        flat = snap(t, .02, .09, .12) * (1 - ss(.85, 1.05, t))
        tall = .45 * snap(t, .95, .16, .15) + .55 * snap(t, 1.28, .16, .2) - ss(2.55, 2.95, t)
        tilt = snap(t, 1.5, .1, .15) * (1 - ss(1.98, 2.02, t)) - snap(t, 2.0, .11, .15) * (1 - ss(2.5, 2.8, t))
        late = snap(t, 1.56, .14, .2) * (1 - ss(2.04, 2.12, t)) - snap(t, 2.08, .14, .2) * (1 - ss(2.55, 2.85, t))
        return plus(at("body", (1.6 * late, -2.7 * flat + 6.5 * tall, 1.5 * flat - 1.2 * tall), (4 * flat - 7 * tall, 5 * late, 5 * late)),
                    {"head": rot(-8 * flat + 22 * tall, -24 * tilt, -32 * tilt), "abdomen": rot(-3 * flat + 9 * tall, 13 * late), "spinnerets": rot(12 * tall)},
                    fangs(20 * bump(1.75, .1)(t) + 20 * bump(2.28, .1)(t) + 6 * tall), dress(1.0 * tall - .9 * flat))

    def foot(t, k):
        out, fwd = {1: (3.4, 2.4), 2: (4.2, 0), 3: (3.2, -2.6)}[PAIR[k]]
        a, b = .94 + .05 * ((k * 2) % 5), 2.55 + .05 * ((k * 3) % 5)
        return path(t, (.02, .1, (out, 0, fwd)), (a, a + .2, (-3.4, 0, -.6 if PAIR[k] == 1 else .8 if PAIR[k] == 3 else 0)), (b, b + .22, (0, 0, 0)), lift=1.4)
    h.add("size_up", 3.0, pose, foot)

    # Too close: it draws back low, then goes up on its hind legs with the forelegs thrown high and wide and the fangs
    # apart, sways there, brings both down on the ground at once and springs back a length.
    SLAM, HOP = 1.62, (1.9, 2.22)

    def pose(t):
        back = window(t, 0, .2, .24, .4)
        up = snap(t, .26, .16, .16) * (1 - ss(SLAM - .1, SLAM, t))
        hit = bump(SLAM + .04, .12)(t)
        sway = math.sin(TAU * (t - .5) / .8) * window(t, .45, .6, 1.3, 1.5)
        air, land = arc(t, *HOP), bump(HOP[1] + .05, .13)(t)
        rage = tremble(t, 14, .4, .5, 1.4, 1.52)
        return plus(at("body", (1.5 * sway, -1.9 * back + 5.2 * up - 2.6 * hit + 4.5 * air - 2.2 * land - 1.3 * bump(HOP[0] - .03, .12)(t), 2.6 * back + 3.6 * up - 1.5 * hit), (5 * back - 40 * up + 9 * hit - 10 * air + 4 * land, 7 * sway, 5 * sway + 1.2 * rage)),
                    {"head": rot(-6 * back + 25 * up - 6 * hit + 8 * land, -9 * sway, 0), "abdomen": rot(-5 * back + 30 * up - 8 * hit + 12 * air, -10 * sway), "spinnerets": rot(16 * up)},
                    fangs(34 * up + 5 * rage + 14 * air - 5 * hit), dress(1.1 * up + .6 * air, .5 * rage + ring(t, SLAM, 9, .12)))

    def foot(t, k):
        hop = 5.0 * arc(t, *HOP)
        side = 1 if k < 3 else -1
        if PAIR[k] == 1:
            w = snap(t, .28 + (.04 if side < 0 else 0), .17, .15) * (1 - ss(SLAM - .1, SLAM, t))
            sway = math.sin(TAU * (t - .45) / .8 + (1.0 if side < 0 else 0)) * window(t, .45, .6, 1.3, 1.5)
            return -.5 * w, max(0, (25 + 2.6 * sway) * w) + hop, (7 + 1.5 * sway) * w
        if PAIR[k] == 2:
            step = path(t, (.22, .4, (3, 0, 1.5)), (1.7, 1.86, (0, 0, 0)))
            return step[0], step[1] + hop, step[2]
        return 1.4 * window(t, .2, .34, 1.7, 1.84), hop, 0
    h.add("rear_threat", 2.7, pose, foot, rate=40)

    # You crouched, and to it a crouch is what comes before a pounce. It crouches too, hind end up and working, and goes
    # first: straight up in the air, legs drawn in, and down flat where it stood, watching what you make of that.
    UP, DOWN = 1.35, 1.83

    def pose(t):
        low = ss(.05, .55, t) * (1 - ss(UP - .03, UP + .06, t))
        coil = bump(UP - .06, .14)(t)
        work = tremble(t, 4.5, .5, .66, 1.15, 1.28)
        air, land = arc(t, UP, DOWN), snap(t, DOWN, .06, .1) * (1 - ss(2.35, 2.75, t))
        tilt = snap(t, 2.0, .1, .2) * (1 - ss(2.4, 2.75, t))
        return plus(at("body", (1.0 * work, -1.2 * low - 1.6 * coil + 13 * air - 2.7 * land, 1.8 * low), (13 * low + 4 * coil - 14 * air + 3 * land, 6 * work, 3 * work)),
                    {"head": rot(-20 * low - 4 * air - 9 * land, -5 * work - 16 * tilt, -20 * tilt), "abdomen": rot(20 * low - 14 * coil + 16 * air - 4 * land, -13 * work), "spinnerets": rot(12 * low)},
                    fangs(9 * low + 24 * air), dress(.8 * low + .8 * air - .8 * land, .6 * work + ring(t, DOWN, 9, .12)))

    def foot(t, k):
        air = arc(t, UP, DOWN)
        p = {1: (1.2, 0, 3.2), 2: (1.6, 0, .4), 3: (-.8, 0, 1.6)}[PAIR[k]]
        q = {1: (3.2, 0, 2.2), 2: (4.0, 0, 0), 3: (3.0, 0, -2.4)}[PAIR[k]]
        a, b = .06 + .07 * ((k * 2) % 5), 2.38 + .05 * ((k * 2) % 5)
        x = path(t, (a, a + .2, p), (UP + .3, DOWN, q), (b, b + .2, (0, 0, 0)), lift=1.4)
        draw = window(t, UP + .02, UP + .2, UP + .28, DOWN)
        return x[0] - 5.0 * draw, x[1] + 15.5 * air, x[2]
    h.add("feint_crouch", 2.8, pose, foot, rate=40)

    # Looked at too long: it sinks flat and holds still, as if you had not seen it; then it is a length to one side, and
    # dead still again; then another; and then back past where it began (the game moves it). Its head never leaves you.
    DASH = ((.62, .9, 1), (1.3, 1.58, 1), (2.14, 2.5, -1.4))

    def pose(t):
        low = snap(t, .08, .14, .08) * (1 - ss(2.85, 3.2, t))
        go = sum(s * window(t, a - .05, a + .05, b - .1, b + .05) for a, b, s in DASH)
        late = sum(s * window(t, a + .02, a + .14, b - .02, b + .16) for a, b, s in DASH)
        stop = sum(s * ring(t, b, 5, .09) for _, b, s in DASH)
        before = sum(s * bump(a - .07, .07)(t) for a, _, s in DASH)
        return plus(at("body", (-2.2 * go + 1.8 * before - 1.6 * stop, -2.6 * low + 1.0 * abs(go), 1.2 * low), (4 * low, -9 * go, -13 * go + 6 * stop + 4 * before)),
                    {"head": rot(-9 * low, 16 * go, 11 * go - 6 * stop), "abdomen": rot(-3 * low + 5 * abs(go), 24 * late - 14 * stop)}, fangs(-3 * low + 8 * abs(go)), dress(-.8 * low + .5 * abs(go), stop))

    def foot(t, k):
        q = {1: (3.2, 0, 2.2), 2: (4.0, 0, 0), 3: (3.0, 0, -2.4)}[PAIR[k]]
        b0 = 2.85 + .05 * ((k * 2) % 5)
        p = path(t, (.1, .2, q), (b0, b0 + .2, (0, 0, 0)), lift=1.2)
        out, up = 0.0, 0.0
        for a, b, s in DASH:                              # two steps a dash, one three feet and then the other
            w, u = window(t, a, a + .04, b - .05, b), (t - a) / .15 + (0 if (k + k // 3) % 2 else .5)
            up += 4.2 * w * max(0, math.sin(TAU * u))
            out += 3.4 * w * -math.cos(TAU * u) * s
        return p[0] + out * (1 if k < 3 else -1), p[1] + up, p[2]
    h.add("sidle_still", 3.3, pose, foot, rate=50)

    # You have not moved for a while. It leans out and puts one long foreleg down toward you, taps, taps nearer, snatches
    # the foot back as if burnt, and holds it up before its face, fangs going, for the smell of you.
    def pose(t):
        lean = window(t, .1, .55, 1.42, 1.52)
        more = window(t, .85, 1.1, 1.42, 1.5)
        jerk = snap(t, 1.44, .09, .15) * (1 - ss(1.75, 2.1, t))
        lick = window(t, 1.95, 2.2, 2.85, 3.15)
        chew = math.sin(TAU * t / .24) * lick
        return plus(at("body", (-1.4 * lean + .8 * lick, -1.3 * lean + 1.0 * jerk, -2.4 * lean - 1.8 * more + 3.4 * jerk), (4 * lean - 12 * jerk, 5 * lean, -4 * lean + 5 * lick)),
                    {"head": rot(-6 * lean - 13 * jerk + 12 * lick + 3 * chew, 9 * lean - 14 * lick, 12 * lean + 12 * lick), "abdomen": rot(4 * lean + 13 * jerk, -7 * lean + 5 * lick)},
                    fangs(12 * jerk + (10 + 9 * math.sin(TAU * t / .24)) * lick), dress(-.3 * lean + 1.0 * jerk, ring(t, 1.5, 9, .15)))

    def foot(t, k):
        if k == 0:
            out = path(t, (.15, .5, (-1.5, 8, 9)), (.5, .62, (-1.5, 0, 9.5)), (.7, .82, (-1.5, 6, 10.5)), (.82, .92, (-1.5, 0, 11)), (.98, 1.15, (-1.5, 7, 12.5)), (1.18, 1.28, (-1.5, 0, 13)),
                       (1.4, 1.52, (0, 19, 1)), (1.9, 2.2, (-3.5, 14, 4)), (2.9, 3.2, (0, 0, 0)))
            r = window(t, 2.15, 2.25, 2.8, 2.9)
            return out[0] + 1.6 * r * math.sin(TAU * t / .48), out[1] + 1.2 * arc(t, 2.9, 3.2), out[2] + 1.0 * r * math.sin(TAU * t / .48 + 1)
        if PAIR[k] == 1:
            return 0, 2.2 * snap(t, 1.46, .1, .1) * (1 - ss(1.6, 1.72, t)), 0
        return 0, 0, 0
    h.add("probe_foot", 3.3, pose, foot)

    # A hatchling's threat: up it goes, not very high; higher, forelegs right up, and it has gone too far over, treads
    # sideways with its hind feet to stay up, and drops flat and glares.
    def pose(t):
        one = snap(t, .1, .13, .12) * (1 - ss(.45, .58, t))
        two = snap(t, .68, .16, .14) * (1 - ss(1.62, 1.74, t))
        over = ss(.86, 1.12, t) * (1 - ss(1.4, 1.66, t))
        wob = math.sin(TAU * (t - .95) / .3) * window(t, .95, 1.05, 1.4, 1.6)
        flat = snap(t, 1.72, .07, .12) * (1 - ss(2.1, 2.42, t))
        return plus(at("body", (2.4 * over - 1.0 * wob, 2.4 * one + 5.6 * two - 2.5 * flat, 1.6 * one + 3.6 * two + 1.4 * over), (-20 * one - 42 * two - 9 * over + 4 * flat, 8 * wob, -13 * over + 7 * wob)),
                    {"head": rot(10 * one + 24 * two - 8 * flat, 8 * wob, 6 * over), "abdomen": rot(12 * one + 27 * two, -10 * wob)}, fangs(18 * one + 30 * two), dress(.7 * one + two - .8 * flat, wob * .6))

    def foot(t, k):
        two = snap(t, .7, .17, .1) * (1 - ss(1.6, 1.74, t))
        if PAIR[k] == 1:
            one = snap(t, .12, .13, .1) * (1 - ss(.45, .58, t))
            wave = math.sin(TAU * t / .22 + (math.pi if k else 0)) * window(t, .95, 1.05, 1.4, 1.6)
            return 0, max(0, 11 * one + (24 + 5 * wave) * two), 4 * one + (6 + 3 * wave) * two
        if PAIR[k] == 2:
            sp = path(t, (1.68, 1.78, (3, 0, 1)), (2.15 + .04 * k, 2.35 + .02 * k, (0, 0, 0)))
            return sp[0] + 1.5 * two, sp[1] + (3.2 if k == 1 else 1) * arc(t, .95, 1.5), sp[2]
        keys = ((1.0, 1.14, (-2.0, 0, -1)), (1.22, 1.34, (-1.2, 0, -2)), (1.95, 2.1, (0, 0, 0))) if k == 2 else ((.94, 1.08, (3.0, 0, -1.6)), (1.16, 1.3, (4.0, 0, -2)), (2.0, 2.16, (0, 0, 0)))
        return path(t, *keys, lift=2.4)
    h.add("bluff", 2.5, pose, foot, rate=40)

    # ------------------------------------------------------------------ with a Knucklebone
    # One foreleg goes up slowly over the bone, raps it twice, hard, and stays on it; the head turns to listen.
    def pose(t):
        up = window(t, .05, .42, .46, .56) + .5 * bump(.72, .12)(t)
        hit = bump(.58, .08)(t) + bump(.88, .08)(t)
        ear = snap(t, .98, .13, .12) * (1 - ss(1.6, 1.9, t))
        return plus(at("body", (1.6 * up + .6 * ear, 1.6 * up - 1.0 * hit - 1.4 * ear, 1.4 * up - 2.2 * hit - 1.4 * ear), (-11 * up + 6 * hit + 3 * ear, 0, 7 * up - 4 * ear)),
                    {"head": rot(-3 * up + 9 * hit + 4 * ear, -13 * ear, 6 * up + 36 * ear), "abdomen": rot(9 * up - 5 * hit, 7 * up - 9 * ear)}, fangs(8 * up - 5 * hit + 5 * ear), dress(.5 * up - .3 * ear, .4 * ring(t, .88, 9, .1)))

    def foot(t, k):
        if k != 3:
            return 0, 0, 0
        return path(t, (.05, .42, (-3, 25, 5)), (.48, .57, (-7, 7.5, 8)), (.6, .74, (-5, 18, 6.5)), (.79, .87, (-7, 7.5, 8)), (1.6, 1.9, (0, 0, 0)))
    h.add("prod_tap", 2.0, pose, foot, rate=40)

    # Nothing answers. It gets up on its hind legs and drums on it with both, left, right, faster and faster, and stops dead.
    BEATS = (.5, .68, .84, .98, 1.1, 1.21, 1.31)

    def pose(t):
        up = snap(t, .08, .22, .12) * (1 - ss(1.95, 2.25, t))
        beat = sum(bump(b, .07)(t) for b in BEATS)
        lean = sum((1 if j % 2 == 0 else -1) * bump(b, .1)(t) for j, b in enumerate(BEATS))
        still = snap(t, 1.4, .1, .12) * (1 - ss(1.95, 2.2, t))
        return plus(at("body", (1.2 * lean, 3.6 * up - .8 * beat - 1.2 * still, 1.5 * up - 1.2 * still), (-23 * up + 4 * beat + 6 * still, 0, 6 * lean)),
                    {"head": rot(17 * up + 5 * beat - 5 * still, -4 * lean - 18 * still, -30 * still), "abdomen": rot(15 * up + 5 * sum(bump(b + .06, .08)(t) for b in BEATS), 4 * lean)}, fangs(16 * up - 8 * beat), dress(.8 * up, .7 * lean))

    def foot(t, k):
        if PAIR[k] != 1:
            return (1.2 * window(t, .1, .26, 2.0, 2.16), 1.2 * (arc(t, .1, .26) + arc(t, 2.0, 2.16)), 0) if PAIR[k] == 2 else (0, 0, 0)
        w = snap(t, .1, .2, .1) * (1 - ss(1.98, 2.25, t))
        tap = min(1, sum(bump(b, .1)(t) ** .7 for b in (BEATS[0::2] if k == 0 else BEATS[1::2])) + ss(1.36, 1.44, t) * (1 - ss(1.98, 2.1, t)))
        return -4.5 * w, max(0, (17 - 11.5 * tap) * w), (6 + 1.5 * tap) * w
    h.add("prod_drum", 2.4, pose, foot, rate=50)

    # The bone clacks. It is off the ground before it knows it, legs everywhere, lands well back, flat, and stays so.
    def pose(t):
        air = arc(t, .05, .42)
        land = snap(t, .42, .07, .12) * (1 - ss(1.2, 1.65, t))
        shiver = tremble(t, 15, .5, .56, .9, 1.2)
        return plus(at("body", (.4 * shiver, 11 * air - 2.7 * land, 1.0 * air + 1.5 * land), (-27 * air + 4 * land, 6 * air, 11 * air + 1.0 * shiver)),
                    {"head": rot(-12 * air - 8 * land, 0, 0), "abdomen": rot(24 * air - 3 * land, 1.5 * shiver)}, fangs(30 * air + 4 * land), dress(1.2 * air - .3 * land, .4 * shiver + ring(t, .42, 9, .12)))

    def foot(t, k):
        air = arc(t, .05, .42)
        q = {1: (3.4, 0, 2.4), 2: (4.2, 0, 0), 3: (3.2, 0, -2.6)}[PAIR[k]]
        b = 1.2 + .05 * ((k * 2) % 5)
        p = path(t, (.06, .4, q), (b, b + .2, (0, 0, 0)), lift=1.4)
        flail = window(t, .08, .18, .3, .42)
        return p[0] + 2.5 * flail, p[1] + (11 + (7 if k in (0, 4, 5) else 0)) * air, p[2] + (4 if PAIR[k] == 1 else 0) * flail
    h.add("prod_start", 1.75, pose, foot, rate=50)

    # ------------------------------------------------------------------ with a hatchling
    # Shows how it is done, slowly: down in front, hind end up, still; the hind end works; and a short sharp lunge of the
    # front, bite and back. It does not leave its place.
    def pose(t):
        low = ss(.1, .7, t) * (1 - ss(1.5, 1.58, t))
        work = tremble(t, 3.6, .75, .9, 1.35, 1.5)
        go = snap(t, 1.52, .1, .1) * (1 - ss(1.85, 2.25, t))
        look = ss(2.0, 2.2, t) * (1 - ss(2.45, 2.68, t))
        return plus(at("body", (1.2 * work, -2.0 * low + 1.8 * go, 3.4 * low - 8.5 * go), (15 * low - 9 * go, 7 * work, 3 * work)),
                    {"head": rot(-20 * low + 8 * go + 6 * look, -5 * work, 16 * look), "abdomen": rot(18 * low + 5 * go, -14 * work), "spinnerets": rot(10 * low)},
                    fangs(8 * low + 32 * window(t, 1.5, 1.58, 1.62, 1.7) - 5 * bump(1.76, .07)(t)), dress(.7 * low + .6 * go, .5 * work))

    def foot(t, k):
        if PAIR[k] == 1:
            return path(t, (.15 + .1 * (k > 0), .4 + .1 * (k > 0), (1, 0, 3)), (1.52, 1.64, (-1, 0, 6.5)), (1.95 + .1 * (k > 0), 2.18 + .1 * (k > 0), (0, 0, 0)), lift=3.4)
        return 0, 0, 0
    h.add("teach_show", 2.75, pose, foot, rate=40)

    # The small one tries: it looks, gets down with its hind end far too high, works it, springs (the game moves it), comes
    # down on its face with its legs out, and gets up and shakes itself.
    def pose(t):
        see = window(t, .02, .15, .4, .55)
        low = ss(.45, .8, t) * (1 - ss(1.38, 1.46, t))
        work = tremble(t, 6, .75, .88, 1.25, 1.38)
        air, flop = arc(t, 1.42, 1.8), snap(t, 1.8, .06, .1) * (1 - ss(2.2, 2.45, t))
        shake = tremble(t, 8, 2.42, 2.5, 2.7, 2.92)
        return plus(at("body", (1.6 * work + .5 * shake, -1.4 * low + 9 * air - 2.6 * flop, 1.6 * low), (21 * low - 24 * math.cos(math.pi * min(1, max(0, (t - 1.42) / .38))) * air + 9 * flop, 10 * work, 5 * work + 8 * shake)),
                    {"head": rot(-22 * low + 4 * flop - 4 * see, -10 * see, 26 * see + 9 * shake), "abdomen": rot(20 * low + 12 * air + 6 * flop, -16 * work + 8 * shake)}, fangs(8 * low + 28 * air + 12 * flop), dress(.8 * low + air - .5 * flop, work + shake))

    def foot(t, k):
        q = {1: (3.6, 0, 3.2), 2: (4.4, 0, .6), 3: (3.4, 0, -3)}[PAIR[k]]
        a, b = .5 + .05 * k, 2.12 + .05 * ((k * 2) % 5)
        p = path(t, (a, a + .16, {1: (1, 0, 2.6), 2: (1, 0, 0), 3: (-1, 0, 1)}[PAIR[k]]), (1.46, 1.8, q), (b, b + .2, (0, 0, 0)), lift=1.4)
        return p[0], p[1] + 10 * arc(t, 1.42, 1.8), p[2]
    h.add("teach_try", 3.0, pose, foot, rate=40)

    # It reaches out a foreleg and pushes the small one's feet together again, one side, then the other.
    def pose(t):
        w = window(t, .05, .35, 1.75, 2.1)
        s = window(t, .15, .4, .8, 1.0) - window(t, .95, 1.15, 1.6, 1.85)
        push = bump(.68, .16)(t) - bump(1.4, .16)(t)
        return plus(at("body", (-1.8 * s, -1.0 * w, -2.0 * w), (4 * w, 4 * s, -5 * s)), {"head": rot(8 * w, 12 * s - 6 * push, 14 * s), "abdomen": rot(4 * w, -8 * s)}, fangs(5 * w + 9 * bump(1.05, .1)(t)), dress(-.2 * w))

    def foot(t, k):
        if k == 0:
            return path(t, (.12, .4, (1, 6, 8)), (.42, .54, (1, 1.2, 9)), (.56, .74, (-5, 1.2, 9)), (.8, 1.02, (0, 0, 0)))
        if k == 3:
            return path(t, (.9, 1.12, (1, 6, 8)), (1.14, 1.26, (1, 1.2, 9)), (1.28, 1.46, (-5, 1.2, 9)), (1.56, 1.8, (0, 0, 0)))
        return 0, 0, 0
    h.add("teach_nudge", 2.2, pose, foot)
    return h.clips


# ====================================================================== Chime Crawler
def chime():
    h = Hunter("chime_crawler", "crystals")
    dress = h.dress

    # It tips up its whole hind body until the crystals stand over its head, and shakes them, in three bursts, each longer.
    BURSTS = ((.5, .82), (1.02, 1.4), (1.62, 2.2))

    def pose(t):
        w = snap(t, .1, .3, .14) * (1 - ss(2.35, 2.85, t))
        dip = bump(.1, .13)(t)
        on = sum(window(t, a, a + .06, b - .08, b) for a, b in BURSTS)
        sh, slow = on * math.sin(TAU * 11 * t), on * math.sin(TAU * 11 * t - 1.2)
        kick = sum(bump(a, .08)(t) for a, _ in BURSTS)
        return plus(at("body", (.6 * sh, 2.2 * w - 1.6 * dip + .8 * kick, 1.2 * w), (17 * w - 7 * dip, 3.5 * slow, 3 * sh)),
                    {"head": rot(-20 * w + 6 * dip, -3 * slow, 0), "abdomen": rot(40 * w - 10 * dip + 5 * kick, 9 * sh, 5 * slow)}, fangs(9 * w + 12 * kick), dress(1.2 * w, 1.1 * sh))

    def foot(t, k):
        p = {1: (2.2, 0, 1.6), 2: (1.6, 0, .4), 3: (.4, 0, .8)}[PAIR[k]]
        a, b = .08 + .05 * ((k * 2) % 5), 2.38 + .06 * ((k * 2) % 5)
        return path(t, (a, a + .18, p), (b, b + .22, (0, 0, 0)), lift=1.6)
    h.add("crystal_rattle", 3.0, pose, foot, rate=50)

    # Too close: its weight goes over to one side, one great foreleg comes up and down like a post, then the other, then
    # both; the plates jump with each.
    HITS = ((.55, 1), (1.15, -1), (1.85, 0))

    def pose(t):
        roll = window(t, .05, .36, .44, .56) - window(t, .66, .96, 1.04, 1.16)
        rear = window(t, 1.28, 1.62, 1.72, 1.86)
        hit = sum(bump(a + .04, .11)(t) * (1.5 if s == 0 else 1) for a, s in HITS)
        wob = sum(ring(t, a, 8, .13) for a, _ in HITS)
        return plus(at("body", (-3.6 * roll, 1.6 * abs(roll) + 5.0 * rear - 1.9 * hit, .8 * abs(roll) + 3.2 * rear - 1.0 * hit), (-7 * abs(roll) - 30 * rear + 7 * hit, -6 * roll, -14 * roll + 1.5 * wob)),
                    {"head": rot(3 * abs(roll) + 18 * rear + 9 * hit, 9 * roll, 9 * roll), "abdomen": rot(6 * abs(roll) + 25 * rear - 8 * hit, 9 * roll, 4 * wob)}, fangs(12 * abs(roll) + 26 * rear - 6 * hit), dress(.4 * rear - .4 * hit, .9 * wob))

    def foot(t, k):
        if PAIR[k] == 1:
            a, b = (.04, .55) if k == 0 else (.64, 1.15)
            one = window(t, a, a + .32, b - .09, b)
            both = window(t, 1.28, 1.62, 1.75, 1.85)
            return 1.2 * one + .5 * both, 13 * one + 21 * both, 3.5 * one + 5 * both
        if PAIR[k] == 2:
            a = .1 if k == 1 else .7
            w = window(t, a, a + .24, a + .34, a + .47)
            return 1.0 * w + 1.4 * window(t, 1.26, 1.4, 2.1, 2.25), 5 * w + 1.4 * (arc(t, 1.26, 1.4) + arc(t, 2.1, 2.25)), 1.2 * w
        return 0, 0, 0
    h.add("post_stamp", 2.6, pose, foot, rate=40)

    # Answers a bow in the only grand way it has: down in front until its chin is on the ground, crystals tipped forward
    # over it, and one stroke rung on them that dies away while it lies there.
    def pose(t):
        w = ss(.1, .95, t) * (1 - sst(2.6, 3.3, t))
        pre = bump(.12, .16)(t)
        hum = ring(t, 1.25, 7, .5)
        stroke = bump(1.2, .12)(t)
        return plus(at("body", (0, 1.4 * pre - .6 * w + .6 * stroke, 2.0 * w), (-6 * pre + 15 * w, 0, .8 * hum)),
                    {"head": rot(-5 * pre + 9 * w, 0, 13 * ss(1.4, 1.7, t) * w), "abdomen": rot(-7 * pre + 27 * w - 11 * stroke, 0, 3 * hum)}, fangs(-4 * w, 25 * w), dress(1.0 * w, .8 * hum))

    def foot(t, k):
        if PAIR[k] == 1:
            d = .1 if k else 0
            return path(t, (.2 + d, .5 + d, (2.6, 0, 3.2)), (.52 + d, .85 + d, (3.6, 0, 5.4)), (2.7 + d, 3.05 + d, (0, 0, 0)), lift=2.0)
        return 0, 0, 0
    h.add("low_ring", 3.4, pose, foot)

    # One that is yours, when you stand by it: it knocks on the ground, once, waits with its head on one side for you to
    # ring; knocks twice; and its own crystals answer for you.
    KNOCKS = (.45, 1.35, 1.6)

    def pose(t):
        up = window(t, .1, .32, .36, .46) + window(t, 1.0, 1.22, 1.27, 1.36) + .6 * bump(1.48, .09)(t)
        hit = sum(bump(a + .03, .08)(t) for a in KNOCKS)
        ear = snap(t, .62, .13, .14) * (1 - ss(.95, 1.1, t))
        own = window(t, 1.95, 2.15, 2.7, 3.0)
        sing = tremble(t, 9, 2.1, 2.2, 2.4, 2.75)
        return plus(at("body", (2.4 * up + .5 * ear, 2.2 * up - 1.4 * hit + 1.5 * own, 1.4 * up - 1.6 * ear), (-14 * up + 5 * hit + 7 * own, 0, 10 * up - 6 * ear)),
                    {"head": rot(-4 * up + 7 * hit - 10 * ear - 15 * own, -22 * ear, 38 * ear - 18 * own), "abdomen": rot(6 * up - 4 * hit + 20 * own, 5 * up + 5 * sing)}, fangs(6 * ear + 7 * own), dress(.3 * ear + .9 * own, .8 * sing + .3 * sum(ring(t, a, 8, .1) for a in KNOCKS)))

    def foot(t, k):
        if k != 3:
            return 0, 0, 0
        return path(t, (.08, .34, (-1, 19, 5)), (.37, .45, (-2, 0, 4)), (.98, 1.24, (-1, 19, 5)), (1.27, 1.35, (-2, 0, 4)), (1.38, 1.49, (-2, 11, 4)), (1.52, 1.6, (-2, 0, 4)), (2.75, 2.98, (0, 0, 0)))
    h.add("knock_wait", 3.1, pose, foot, rate=40)
    return h.clips


# ====================================================================== Chainbound Crawler
def chainbound():
    h = Hunter("chainbound_crawler", "chain")
    dress = h.dress
    LAID = (-7, 11, 14, 10, 1)

    # It goes for you and comes up short, as if the chain were still made fast somewhere: the collar has it by the neck,
    # its forelegs claw the air; it throws itself at it once more; then it remembers, comes down, and the chain falls slack.
    def pose(t):
        go1, go2 = ss(.18, .4, t) * (1 - ss(1.05, 1.25, t)), ss(1.32, 1.48, t) * (1 - ss(1.95, 2.25, t))
        go = go1 + go2
        yank = window(t, .4, .47, .9, 1.15) + window(t, 1.48, 1.54, 1.82, 2.05)
        jolt = ring(t, .42, 6, .13) + ring(t, 1.5, 6, .13)
        back = bump(.12, .14)(t) + bump(1.25, .12)(t)
        claw = math.sin(TAU * t / .3) * yank
        sag = ss(2.0, 2.3, t) * (1 - ss(2.55, 2.95, t))
        taut = min(1, go)
        return plus(at("body", (.7 * claw, 1.0 * go + 3.6 * yank - 1.4 * back - 1.9 * sag, 2.2 * back - 7.0 * go + 1.8 * yank + 1.6 * jolt), (4 * back + 3 * go - 27 * yank + 5 * sag, 4 * claw, 4 * claw)),
                    {"head": rot(-9 * yank + 16 * sag + 5 * jolt, -8 * claw, 10 * claw), "abdomen": rot(19 * yank - 3 * sag, -4 * claw)}, fangs(8 * go + 26 * yank), dress(.5 * yank, 1.2 * jolt),
                    chain(lambda k: (13, 5, 4, 3, 2)[k] * taut - (6 if k == 0 else 0) * yank + LAID[k] * sag + 5 * jolt * (-1) ** k, lambda k: 5 * claw * (.3 + .2 * k) * .4 + 6 * jolt * (-1) ** k))

    def foot(t, k):
        yank = window(t, .36, .48, .94, 1.12) + window(t, 1.42, 1.54, 1.86, 2.05)
        if PAIR[k] == 1:
            claw = math.sin(TAU * t / .3 + (math.pi if k else 0))
            return -1.5 * yank, max(0, (15 + 6 * claw) * yank), (8 + 4 * claw) * yank
        dig = -2.6 if PAIR[k] == 3 else -1.0
        d = .05 * (k > 2)
        return path(t, (.2 + d, .38 + d, (.8, 0, dig)), (2.2 + d, 2.42 + d, (0, 0, 0)), lift=1.6)
    h.add("chain_strain", 3.0, pose, foot, rate=40)

    # The plates come down and there is nothing left of it but stone: head under, legs drawn in. After a while the front
    # plate lifts a crack, and the green Eye looks out from under it, one way and the other.
    def pose(t):
        shut = snap(t, .1, .1, .06) * (1 - ss(2.45, 2.85, t))
        pre = bump(.07, .09)(t)
        peek = ss(1.15, 1.4, t) * (1 - ss(2.45, 2.8, t))
        eye = (-1 + 2 * snap(t, 1.82, .13, .1)) * ss(1.35, 1.5, t) * (1 - ss(2.3, 2.5, t))
        knock = ring(t, .2, 10, .09)
        return plus(at("body", (0, 1.5 * pre - 2.4 * shut + .8 * peek, 1.2 * shut), (-3 * pre + 5 * shut - 4 * peek, -2 * eye, 1.5 * knock)),
                    {"head": {"rotation": [36 * shut - 34 * peek, 27 * eye, 7 * eye], "position": [0, -.7 * shut + .7 * peek, 3.4 * shut - 2.4 * peek]}, "abdomen": rot(-1 * shut + 2 * peek, 0)}, fangs(-6 * shut, 50 * shut - 30 * peek),
                    {"plate_front": rot(9 * shut - 38 * peek - 3 * knock, 0, 0), "plate_back": rot(-3 * shut + 5 * peek + 3 * knock)}, chain(lambda k: LAID[k] * .8 * shut, lambda k: 12 * shut * (1 if k else .3)))

    def foot(t, k):
        a = .1 + .015 * k
        b = 2.42 + .05 * ((k * 2) % 5)
        return path(t, (a, a + .13, (-4.6, 0, {1: -2.4, 2: 0, 3: 1.6}[PAIR[k]])), (b, b + .22, (0, 0, 0)), lift=1.6)
    h.add("plates_shut", 3.0, pose, foot, rate=40)

    # Somebody bows, and it does as it was taught: it goes down, turns its side to them with its head away to bare the collar,
    # and swings its hind end round so that the chain lies there to be taken up. It waits, and looks: nobody takes it.
    TURN = 58
    def pose(t):
        w = ss(.15, .75, t) * (1 - ss(2.75, 3.35, t))
        away = ss(.5, .95, t) * (1 - ss(2.35, 2.7, t))
        swing = sst(.6, 1.35, t) * (1 - ss(2.8, 3.35, t))
        look = snap(t, 1.95, .14, .1) * (1 - ss(2.6, 2.9, t))
        return plus(at("body", (0, -2.0 * w, 1.0 * w), (5 * w - 2 * look, TURN * swing, 5 * w)),
                    {"head": rot(8 * w - 11 * look, -20 * away + 62 * look * away, 14 * away * (1 - look)), "abdomen": rot(-1 * w, 30 * swing)}, fangs(-6 * w, 40 * w), dress(-.2 * w),
                    chain(lambda k: LAID[k] * .85 * w, lambda k: (22, 20, 16, 12, 8)[k] * sst(.75 + .07 * k, 1.55 + .07 * k, t) * (1 - ss(2.8, 3.35, t)) - 11 * window(t, .5, .8, 1.0, 1.4)))

    def foot(t, k):
        q, g = turned(h.m, k, -TURN), turned(h.m, k, -TURN / 2)
        a, b = .42 + .07 * ((k * 2) % 5), 2.72 + .05 * ((k * 2) % 5)
        return path(t, (a, a + .2, g), (a + .38, a + .58, q), (b, b + .17, g), (b + .19, b + .36, (0, 0, 0)), lift=1.8)
    h.add("collar_yield", 3.5, pose, foot)

    # Stared at: the chain comes up over its back like a sting, link after link, shakes there, and is let fall.
    FALL = 1.75

    def pose(t):
        w = ss(.1, .5, t) * (1 - ss(FALL - .14, FALL, t))
        up = lambda k: snap(t, .16 + .06 * k, .24, .15) * (1 - ss(FALL - .16 + .02 * k, FALL + .02 * k, t))
        sh = tremble(t, 9, .75, .85, 1.35, 1.5)
        hit = bump(FALL + .05, .12)(t)
        lie = window(t, FALL - .05, FALL + .05, 1.95, 2.3)
        return plus(at("body", (.6 * sh, -1.2 * w - .7 * hit, 2.0 * w - 1.0 * hit), (9 * w - 5 * hit, 0, 2 * sh)),
                    {"head": rot(-12 * w + 7 * hit, 0, 0), "abdomen": rot(25 * w - 8 * hit, 4 * sh)}, fangs(16 * w), dress(.6 * w - .4 * hit, .5 * sh + ring(t, FALL, 9, .1)),
                    chain(lambda k: (44, 40, 38, 32, 26)[k] * up(k) + LAID[k] * lie, lambda k: 13 * tremble(t - .02 * k, 9, .75, .85, 1.35, 1.5) + 8 * ring(t, FALL, 5, .15) * (-1) ** k))
    foot = lambda t, k: path(t, (.12 + .1 * (k > 2), .34 + .1 * (k > 2), (2, 0, 2.6)), (2.0 + .1 * (k > 2), 2.22 + .1 * (k > 2), (0, 0, 0))) if PAIR[k] == 1 else (0, 0, 0)
    h.add("chain_rattle", 2.5, pose, foot, rate=50)
    return h.clips


# ====================================================================== Chorus Crawler and its nymph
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

    # Its front half goes up like a post, legs hanging, and it looks over you: leans out to one side, to the other, the
    # antennae beating the air a moment behind; then it folds down again from the top.
    def pose(t):
        up = lambda k: snap(t, .12 + .09 * (2 - k), .26, .16) * (1 - ss(2.35 + .1 * k, 2.75 + .1 * k, t))
        dip = bump(.1, .13)(t)
        side = lambda lag: (sst(.75 + lag, 1.05 + lag, t) - 2 * sst(1.4 + lag, 1.75 + lag, t) + sst(2.1 + lag, 2.4 + lag, t))
        beat = window(t, .7, .85, 2.1, 2.3)
        return plus(at("body", (0, .7 * up(2) - .5 * dip, 1.2 * up(2)), (-23 * up(2) + 3 * dip, 0, 0)), {"tail_1": rot(22 * up(2)), "fore_2": rot(-31 * up(1), 0, 15 * side(.08)), "fore_1": rot(-24 * up(0) + 6 * dip, 0, 18 * side(.04)),
                    "head": rot(46 * up(0), 12 * side(0), 24 * side(0)), "tail_3": rot(6 * up(2)), "tail_4": rot(9 * up(2))},
                    antennae(20 * up(0) - 22 * dip, 12 * up(0), 24 * beat * math.sin(TAU * t / .36), 24 * beat * math.sin(TAU * t / .36 + 2.4)), jaws(12 * bump(1.2, .1)(t) + 12 * bump(1.95, .1)(t)), feelers(14 * up(2), 8 * side(.2)))

    def hang(t, k):
        if SEG[k] > 1:
            return 0, None
        w = snap(t, .14 + .06 * (1 - SEG[k]), .24, .1) * (1 - ss(2.4 + .1 * SEG[k], 2.75 + .1 * SEG[k], t))
        s, run = m.sides[k], math.sin(TAU * t / .5 + 1.3 * SEG[k] + (2 if k >= N else 0))
        return min(1, w), [s * 14 * run, s * (-22 + 9 * run), s * (18 + 12 * run)]
    add("post_look", 3.1, pose, None, hang)

    # Come upon too suddenly: it is a ring on the ground before you have stopped, legs in, head under. Then one eye and an
    # antenna come out over the edge, and it runs itself out straight again.
    CURL, asleep = c.CURL, c.asleep

    def pose(t):
        def w(b):
            if b.startswith("eye"):
                return 0
            k = CHAIN.index(b) if b in CHAIN else 0
            late = {"antenna_left": .25, "antenna_right": .1}.get(b, 0)
            off = 1.55 if b == "antenna_left" else 2.1 if b in ("head", "antenna_right") else 2.15 + .05 * (N - k)
            return snap(t, .06 + .02 * abs(k - 2) + late, .15, .08) * (1 - ss(off, off + .42, t))
        jump = bump(.08, .1)(t)
        peek = ss(1.35, 1.6, t) * (1 - ss(2.2, 2.45, t))
        look = snap(t, 1.85, .12, .15) * (1 - ss(2.15, 2.4, t))
        shut = snap(t, .1, .08, 0) * (1 - snap(t, 1.4, .08, 0))
        return plus(c.part(asleep, w), eyes(1 - .95 * shut), at("body", (0, 1.8 * jump, 0)), {"head": rot(-30 * peek, -14 * peek - 24 * look, 10 * peek), "fore_1": rot(-15 * peek)},
                    antennae(0, 0, 14 * peek * math.sin(TAU * t / .3), 0), jaws(10 * bump(1.95, .08)(t)))
    foot = lambda t, k: (-.2 * window(t, .05, .2, 2.2, 2.5), .12 * window(t, .05, .2, 2.2, 2.5) + 1.0 * bump(.1, .1)(t) + c.scuttle(t, k, 2.15, 2.7), 0, ss(.05, .18, t) * (1 - ss(2.2, 2.62, t)))
    add("coil_up", 2.9, pose, foot, lambda t, k: c.away(k, ss(.06, .2, t) * (1 - ss(2.05 + .03 * SEG[k], 2.35 + .03 * SEG[k], t))), rate=40)

    rot_up = lambda up: plus(at("body", (0, .6 * up(2), 1.0 * up(2)), (-19 * up(2), 0, 0)), {"tail_1": rot(19 * up(2)), "fore_2": rot(-26 * up(1)), "fore_1": rot(-20 * up(0)), "head": rot(34 * up(0))})

    # Answers a bow along its whole length: its front half goes up and folds down again till the antennae lie flat on the
    # ground before it, and then a wave runs back through it, each segment lifted and set down in its turn, to the feelers,
    # which are left standing.
    def pose(t):
        up = lambda k: snap(t, .06 + .07 * (2 - k), .24, .14) * (1 - ss(.62 + .05 * (2 - k), .92 + .05 * (2 - k), t))
        low = ss(.62, .98, t) * (1 - ss(2.7, 3.2, t))
        hump = lambda k: bump(1.2 + .13 * k, .26)(t)
        tail = snap(t, 2.05, .2, .2) * (1 - ss(2.75, 3.15, t))
        lift = [3.4 * hump(k) for k in range(N)]
        # each joint's pitch from the heights of its neighbours, 2 px apart; forward of the body the joints hang the other way
        slope = [math.degrees(math.atan2(lift[k + 1] - lift[k], 2.0)) if k < 2 else math.degrees(math.atan2(lift[k] - lift[k - 1], 2.0)) if k > 2 else 0 for k in range(N)]
        p = {CHAIN[1]: rot(slope[1]), CHAIN[0]: rot(slope[0] - slope[1]), CHAIN[3]: rot(slope[3])}
        for k in (4, 5, 6):
            p[CHAIN[k]] = rot(slope[k] - slope[k - 1])
        return plus(p, at("body", (0, lift[2] - .3 * low, .5 * low)), rot_up(up), {"fore_2": rot(4 * low), "fore_1": rot(5 * low), "head": rot(5 * low)},
                    {"tail_2": rot(8 * tail), "tail_3": rot(12 * tail), "tail_4": rot(14 * tail)},
                    antennae(-36 * low + 26 * up(0), 10 * low + 20 * window(t, 1.1, 1.3, 2.2, 2.6), 0, 5 * low), jaws(-5 * low + 9 * up(0)), eyes(1 - .8 * window(t, .85, 1.0, 1.5, 1.7)), feelers(26 * tail, 16 * tail * math.sin(TAU * t / .28)))

    def foot(t, k):
        a = bump(1.2 + .13 * SEG[k], .2)(t)
        return -.4 * a, 2.6 * a, .5 * a

    def hang(t, k):
        if SEG[k] > 1:
            return 0, None
        w = snap(t, .1 + .06 * (1 - SEG[k]), .2, .1) * (1 - ss(.62 + .05 * (1 - SEG[k]), .88 + .05 * (1 - SEG[k]), t))
        s = m.sides[k]
        return min(1, w), [s * 4, s * -18, s * 16]
    add("wave_back", 3.4, pose, foot, hang, rate=40)

    # You hold chorus fruit. It sits up on its hinder half with the jaws working, and its front legs knead the air toward
    # it, all of them, in ripples; it reaches, sinks back a little, and reaches again.
    def pose(t):
        w = snap(t, .12, .3, .14) * (1 - ss(2.6, 3.0, t))
        more = window(t, .8, 1.1, 1.3, 1.6) + window(t, 1.75, 2.05, 2.3, 2.6)
        chew = math.sin(TAU * t / .2) * w
        return plus(at("body", (0, .8 * w + .5 * more, 1.3 * w - 1.6 * more), (-20 * w - 5 * more, 0, 0)), {"tail_1": rot(20 * w + 5 * more), "fore_2": rot(-23 * w - 6 * more, 5 * chew * .4), "fore_1": rot(-15 * w - 5 * more),
                    "head": rot(28 * w - 6 * more + 3 * chew, 0, 11 * window(t, 1.3, 1.45, 1.6, 1.8))}, antennae(4 * w - 28 * more, -5 * w, 10 * w * math.sin(TAU * t / .42), 10 * w * math.sin(TAU * t / .42 + 2)),
                    jaws(17 * w + 15 * chew), snake(t, .5, 3 * w, over=lambda k: 1 if k > 3 else 0), feelers(9 * w, 12 * w * math.sin(TAU * t / .3)))

    def hang(t, k):
        if SEG[k] > 1:
            return 0, None
        w = snap(t, .14 + .05 * (1 - SEG[k]), .24, .1) * (1 - ss(2.6 + .08 * SEG[k], 2.92 + .08 * SEG[k], t))
        s, run = m.sides[k], math.sin(TAU * t / .3 - 1.4 * SEG[k] + (math.pi if k >= N else 0))
        return min(1, w), [s * (12 + 24 * run), s * (6 + 12 * run), s * (-6 + 20 * run)]
    foot = lambda t, k: (0, .9 * window(t, .3, .5, 2.5, 2.7) * max(0, math.sin(TAU * t / .3 - 1.4 * SEG[k])) if SEG[k] == 2 else 0, 0)
    add("knead_air", 3.2, pose, foot, hang, rate=40)

    # A nymph beside somebody who jumps: it goes up too, each time bent the other way and all legs out, three times, each
    # higher, and the last lands it flat on its belly with everything splayed.
    JUMPS = ((.35, .68, 4.2, 1), (.85, 1.23, 6.4, -1), (1.42, 1.9, 9.5, 1))

    def pose(t):
        air = sum(arc(t, a, b) for a, b, _, _ in JUMPS)
        high = sum(h * arc(t, a, b) for a, b, h, _ in JUMPS)
        twist = sum(s * arc(t, a, b) for a, b, _, s in JUMPS)
        squat = sum(bump(a - .04, .13)(t) for a, _, _, _ in JUMPS)
        flat = snap(t, 1.9, .06, .1) * (1 - ss(2.25, 2.5, t))
        land = sum(bump(b + .04, .08)(t) for _, b, _, _ in JUMPS[:2])
        return plus(at("body", (0, high - .9 * squat - 1.3 * flat - .5 * land, 0), (6 * squat - 9 * air, 0, 20 * twist)), bend(lambda k: 19 * twist), {"head": rot(-8 * air + 7 * squat + 4 * flat, 0, 0), "tail_3": rot(9 * air), "tail_4": rot(12 * air)},
                    {f"husk_{n}": {"scale": [1 + .14 * flat + .07 * squat, 1 - .2 * flat - .1 * squat, 1]} for n in CHAIN if n != "tail_1"},
                    antennae(30 * air - 24 * squat - 24 * flat, 14 * air + 24 * flat), jaws(14 * air), eyes(1 - .85 * bump(1.97, .1)(t)), feelers(16 * air - 8 * flat, 10 * twist))

    def foot(t, k):
        return 1.0 * snap(t, 1.88, .08, .1) * (1 - ss(2.25, 2.5, t)), sum(h * arc(t, a, b) for a, b, h, _ in JUMPS), 0

    def hang(t, k):
        w = sum(window(t, a, a + .1, b - .1, b) for a, b, _, _ in JUMPS)
        s, run = m.sides[k], math.sin(TAU * t / .14 - .9 * SEG[k] + (2 if k >= N else 0))
        return w, [s * 12 * run, s * (-20 - 6 * run), s * (-24 + 10 * run)]
    add("jump_along", 2.7, pose, foot, hang, rate=40)

    # ------------------------------------------------------------------ creeping up on a moth
    # Between two steps: everything stops, belly to the ground, and only the antennae go out, first one, then the other,
    # toward it, not quite to it.
    def pose(t):
        w = snap(t, .02, .14, .06) * (1 - ss(.85, 1.08, t))
        a, b = window(t, .15, .35, .5, .7), window(t, .42, .62, .72, .92)
        return plus(at("body", (0, -.9 * w, -.4 * w), (0, 0, 0)), {"fore_2": rot(-15 * w, 7 * (b - a)), "fore_1": rot(-15 * w, 9 * (b - a)), "head": rot(22 * w, -14 * a + 14 * b, -16 * a + 16 * b), "tail_3": rot(7 * w), "tail_4": rot(9 * w)},
                    antennae(26 * w, 6 * w, -66 * a, -66 * b), jaws(9 * w), feelers(-8 * w, 0))
    foot = lambda t, k: (0, 1.8 * window(t, .02, .16, .85, 1.05), 1.4 * window(t, .02, .16, .85, 1.05)) if k == 0 else (0, 0, 0)
    add("creep_feel", 1.1, pose, foot, rate=40)

    # Near enough. It rears up, front legs open, and comes down on the place with all of them; there is nothing under it.
    # It lifts one side to look, and then its face goes up after what flew.
    def pose(t):
        rear = snap(t, .1, .17, .1) * (1 - ss(.42, .52, t))
        dip = bump(.07, .1)(t)
        grab = snap(t, .5, .06, .1) * (1 - ss(1.05, 1.3, t))
        look = window(t, .85, 1.0, 1.1, 1.25)
        gaze = ss(1.25, 1.5, t) * (1 - ss(2.45, 2.85, t))
        follow = -1 + 2 * sst(1.5, 2.3, t)
        return plus(at("body", (0, .8 * rear - .5 * dip - .9 * grab - .3 * gaze, 1.5 * rear - 2.2 * grab), (-20 * rear + 3 * grab - 5 * gaze, 0, 9 * look)), {"tail_1": rot(18 * rear - 3 * grab + 5 * gaze), "fore_2": rot(-22 * rear + 5 * grab - 19 * gaze, -7 * follow * gaze), "fore_1": rot(-18 * rear + 7 * grab - 17 * gaze, -9 * follow * gaze),
                    "head": rot(24 * rear + 12 * grab - 13 * gaze, 12 * look - 18 * follow * gaze, -20 * look + 7 * follow * gaze)},
                    antennae(30 * rear - 26 * grab - 8 * gaze + 6 * gaze * math.sin(TAU * t / .4), 12 * rear - 6 * grab, 7 * follow * gaze, -7 * follow * gaze), jaws(24 * rear - 6 * grab + 9 * gaze), feelers(12 * rear, 0))

    def foot(t, k):
        s = SEG[k]
        if s > 1:
            return 0, 0, 0
        rear = snap(t, .12, .16, .1) * (1 - ss(.42, .52, t))
        grab = ss(.42, .52, t) * (1 - ss(1.05, 1.25, t))
        look = window(t, .82, 1.0, 1.1, 1.28) * (k < N)
        gaze = window(t, 1.25, 1.5, 2.45, 2.75) * (s == 0)
        return .8 * rear - .7 * grab, (4.6 - 1.6 * s) * rear + 1.6 * look + (2.0 + .5 * math.sin(TAU * t / .5 + k)) * gaze + .8 * arc(t, 1.05, 1.25), (1.8 * rear + 2.0 * grab) * (1 - .4 * s) + .7 * gaze
    add("creep_grab", 2.9, pose, foot, rate=40)

    # ------------------------------------------------------------------ with a nymph
    # Combs it: it arches over the small one, lays both antennae down on its back and draws them along it to the tail,
    # slowly, twice, its jaws working.
    def pose(t):
        w = ss(.05, .45, t) * (1 - ss(2.75, 3.15, t))
        stroke = [window(t, a, a + .2, a + .75, a + 1.0) for a in (.45, 1.6)]
        draw = sum(sst(a + .15, a + .85, t) * (1 - ss(a + .85, a + 1.1, t)) for a in (.45, 1.6))
        down = sum(stroke)
        return plus(at("body", (0, .5 * w, .9 * w - 1.4 * draw), (-9 * w, 0, 0)), {"tail_1": rot(9 * w), "fore_2": rot(-24 * w), "fore_1": rot(-19 * w + 8 * draw), "head": rot(50 * w - 9 * draw, 6 * math.sin(TAU * t / 2.3) * w, 8 * math.sin(TAU * t / 2.3) * w)},
                    antennae(22 * w - 42 * down + 26 * draw, -5 * w, 0, -5 * down), jaws((8 + 8 * math.sin(TAU * t / .3)) * w), eyes(1 - .45 * down), feelers(6 * w, 0))
    foot = lambda t, k: (0, (1.9 + .5 * math.sin(TAU * t / .6 + k)) * window(t, .1, .4, 2.8, 3.1), .9 * window(t, .1, .4, 2.8, 3.1)) if SEG[k] == 0 else (0, 0, 0)
    add("comb", 3.2, pose, foot)

    # The small one under it: flat, eyes going shut; each stroke lifts its back in a hump that goes along under the
    # antennae to its tail; and it shakes out all along when it is let go.
    def pose(t):
        w = ss(.1, .4, t) * (1 - ss(2.7, 2.9, t))
        hump = lambda k: sum(bump(a + .15 + .12 * k, .24)(t) for a in (.45, 1.6))
        lift = [2.2 * hump(k) for k in range(N)]
        slope = [math.degrees(math.atan2(lift[k + 1] - lift[k], 2.0)) if k < 2 else math.degrees(math.atan2(lift[k] - lift[k - 1], 2.0)) if k > 2 else 0 for k in range(N)]
        p = {CHAIN[1]: rot(slope[1]), CHAIN[0]: rot(slope[0] - slope[1]), CHAIN[3]: rot(slope[3])}
        for k in (4, 5, 6):
            p[CHAIN[k]] = rot(slope[k] - slope[k - 1])
        wob = lambda k: 13 * window(t, 2.75 + .03 * k, 2.82 + .03 * k, 3.0 + .03 * k, 3.2 + .025 * k) * math.sin(TAU * t / .13 - .7 * k)
        return plus(p, at("body", (0, lift[2] - .9 * w, 0), (0, 0, .5 * wob(2))), {"head": rot(4 * w, 7 * math.sin(TAU * t / 1.15) * w, wob(0) + 8 * w)}, bend(lambda k: (1 if k % 2 else -1) * .8 * wob(k)),
                    antennae(50 * w, 18 * w, wob(-1), -wob(-1)), eyes(1 - .9 * w), feelers(10 * w, 8 * w * math.sin(TAU * t / .5) + wob(7)))
    foot = lambda t, k: (0, 1.7 * sum(bump(a + .15 + .12 * SEG[k], .18)(t) for a in (.45, 1.6)), 0)
    add("combed", 3.5, pose, foot, rate=40)
    return out


# ====================================================================== the moth it creeps up on (at rest on its perch)
def moth():
    from moments import Moments
    from animlib import base_of
    m = Moments("chorus_moth", "rest")

    # It has felt something: wings up off its back, antennae forward, still; a shiver; and half down again.
    def pose(t):
        w = snap(t, .05, .1, .15) * (1 - ss(1.05, 1.35, t))
        sh = tremble(t, 13, .35, .45, .8, 1.0)
        return {"body": {"position": [0, .8 * w, 0], "rotation": [-9 * w, 0, 1.5 * sh]}, "head": rot(-8 * w, 12 * bump(.9, .12)(t), 0), "abdomen_1": rot(7 * w),
                **{f"wing_{f}_{s}": rot(0, 0, d * ((26 if f == "f" else 18) * w + 7 * sh)) for f in "fh" for s, d in (("l", 1), ("r", -1))},
                "antenna_l": rot(-22 * w + 9 * sh), "antenna_r": rot(-16 * w - 9 * sh)}
    return {"creep_wary": m.once(1.4, pose, plant=False)} if not ONLY or "creep_wary" in ONLY else {}


if __name__ == "__main__":
    names = [a for a in sys.argv[1:] if not a.startswith("--") and not (ONLY and a == ",".join(ONLY))]
    for name, make, model in (("seam", seam, "seam_crawler"), ("chime", chime, "chime_crawler"), ("chainbound", chainbound, "chainbound_crawler"), ("chorus", chorus, "chorus_crawler"), ("moth", moth, "chorus_moth")):
        if not names or name in names:
            print(model)
            write(model, make())
