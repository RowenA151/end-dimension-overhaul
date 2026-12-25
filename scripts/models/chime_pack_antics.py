#!/usr/bin/env python3
"""How a pack of Chime Crawlers hunts (under/ChimePack): it stops dead as a player comes on it, turns to them one after another
with its crystals up, goes round them sidling, springs back out of a bite, braces while one rings, and is thrown when the note
is broken. Built as crawler_antics.py, whose helpers these are.

    OPENBLAS_NUM_THREADS=1 python3 scripts/models/chime_pack_antics.py [clip ...]
"""
import math
import sys

from animlib import TAU, bump, write
from crawler_antics import Hunter, at, path, ring, tremble
from crawler_moods import PAIR, arc, fangs, plus, rot, snap
from posekit import ss, window

SIDLE = (.3, 8.5)  # seconds a round of the legs takes, px a foot goes in one stance


def tripod(k):
    """0 or .5: the first and last leg of a side go with the middle one of the other."""
    return .5 if k in (0, 2, 4) else 0.0


def main(names):
    h = Hunter("chime_crawler", "crystals")
    dress, m = h.dress, h.m
    want = lambda n: not names or n in names

    # Stops dead: a jolt that drops it on wide legs with its head up, then nothing moves at all but one fang.
    if want("pack_freeze"):
        def pose(t):
            jolt, down = bump(.05, .05)(t), snap(t, .05, .09, .2)
            tick = bump(1.3, .04)(t)
            return plus(at("body", (0, 1.4 * jolt - 2.1 * down, 1.6 * down), (-5 * jolt - 3 * down, 0, 0)),
                        {"head": rot(-13 * down, 0, 0), "abdomen": rot(-9 * down + 6 * jolt)}, fangs(9 * down + 14 * tick), dress(-.7 * down))

        def foot(t, k):
            out, fwd = {1: (3.0, 1.6), 2: (3.6, 0), 3: (2.6, -1.8)}[PAIR[k]]
            return path(t, (.03, .12, (out, 0, fwd)), lift=1.4)
        h.clips["pack_freeze"] = m.clip(3.0, pose, foot, loop="hold")

    # It has turned to them: it sinks, then heaves its hind body right up until the crystals stand over its head, higher
    # than it is tall, and holds them there; one shiver runs through them and rings out; it comes down slowly, facing them.
    if want("crystals_lift"):
        def pose(t):
            dip = bump(.16, .12)(t)
            w = snap(t, .26, .2, .16) * (1 - ss(1.75, 2.35, t))
            late = snap(t, .33, .22, .22) * (1 - ss(1.7, 2.25, t))
            sh = window(t, .8, .9, 1.05, 1.5) * math.sin(TAU * 12 * t)
            slow = window(t, .84, .96, 1.1, 1.6) * math.sin(TAU * 12 * t - 1.3)
            return plus(at("body", (.4 * sh, -2.4 * dip + 3.4 * w, 1.4 * dip - 1.2 * w), (-6 * dip + 19 * w, 0, 1.5 * sh)),
                        {"head": rot(5 * dip - 25 * w, 0, 0), "abdomen": rot(-12 * dip + 46 * late, 5 * slow, 5 * sh)}, fangs(-4 * dip + 22 * w), dress(-.5 * dip + 1.7 * late, 1.2 * sh))

        def foot(t, k):
            p = {1: (3.2, 0, 3.6), 2: (2.4, 0, .6), 3: (.4, 0, 1.0)}[PAIR[k]]
            a, b = .12 + .03 * ((k * 2) % 5), 1.9 + .06 * ((k * 2) % 5)
            return path(t, (a, a + .15, p), (b, b + .22, (0, 0, 0)), lift=2.0)
        h.add("crystals_lift", 2.5, pose, foot, rate=40)

    # Going round: the body leans the way it goes and its hind end trails; the head stays on whoever stands in the middle.
    for name, way in (("sidle_left", 1), ("sidle_right", -1)):
        if not want(name):
            continue
        L, S = SIDLE

        def pose(t, way=way):
            beat, two = math.sin(TAU * t / L), math.sin(2 * TAU * t / L + .6)
            return plus(at("body", (0, -1.5 + .45 * two, .4), (3, -13 * way + 2 * beat, 6 * way + 2 * beat)),
                        {"head": rot(-5, 13 * way - 2 * beat, -5 * way), "abdomen": rot(-3 + 2 * two, 12 * way + 4 * beat, 0)}, fangs(12), dress(.35, .25 * beat))

        def foot(t, k, way=way):
            u = (t / L + tripod(k)) % 1.0
            if u < .5:
                s, up = .5 - u * 2, 0.0
            else:
                w = (u - .5) * 2
                s, up = -.5 + ss(0, 1, w), 2.8 * math.sin(math.pi * w)
            reach = 1.6
            return reach + m.sides[k] * way * S * s, up, 0
        h.clips[name] = m.clip(L, pose, foot, loop=True, rate=70)
        print("%-16s a planted foot misses its place by at most %.2f px" % (name, m.miss))

    # Out again after a bite: thrown back off its forelegs, all six in the air, fangs still wide; it lands on its hind legs
    # first, skids and is down on all of them, crystals clashing.
    if want("spring_back"):
        UP, DOWN = .04, .42

        def pose(t):
            air, land = arc(t, UP, DOWN), bump(DOWN + .05, .1)(t)
            open_ = 1 - ss(.45, .72, t)
            return plus(at("body", (0, 1.5 * air - 2.6 * land, 1.0 * land), (-24 * air + 6 * land, 0, 2 * ring(t, DOWN, 8, .1))),
                        {"head": rot(15 * air + 4 * land, 0, 0), "abdomen": rot(20 * air - 9 * land)}, fangs(26 * open_ * min(1, t / .05)), dress(.9 * air - .4 * land, .9 * ring(t, DOWN, 9, .12)))

        def foot(t, k):
            a = arc(t, UP, DOWN - (.05 if PAIR[k] == 3 else 0))
            up, fwd = {1: (13, 7), 2: (6, 3), 3: (3, -1)}[PAIR[k]]
            splay = 2.6 * window(t, .3, .44, .5, .72)
            return -1.0 * a + splay, up * a, fwd * a + (2.0 if PAIR[k] == 1 else 0) * window(t, .32, .44, .5, .7)
        h.add("spring_back", .8, pose, foot, rate=50, ends=.1)

    # Another one rings: flat on wide legs, face turned under, crystals laid back, holding on to the ground and trembling with it.
    if want("brace"):
        L = 1.2

        def low(t, w):
            sh, sway = math.sin(TAU * t / .15), math.sin(TAU * t / L)
            return plus(at("body", (.35 * sh * w, (-2.7 + .25 * sway) * w, 2.2 * w), (9 * w, 0, 1.2 * sh * w)),
                        {"head": rot((13 + 2 * sway) * w, 0, 1.5 * sh * w), "abdomen": rot((-13 + 1.5 * sway) * w, 1.6 * sh * w)}, fangs(-6 * w, 30 * w), dress(-1.0 * w, .5 * sh * w), {"crystals": rot(-16 * w)})

        def legs(k):
            return {1: (4.6, 0, 3.4), 2: (5.0, 0, 0), 3: (4.0, 0, -2.6)}[PAIR[k]]
        h.clips["brace"] = m.clip(L, lambda t: low(t, 1), lambda t, k: legs(k), loop=True, rate=40)
        print("%-16s a planted foot misses its place by at most %.2f px" % ("brace", m.miss))
        # ... and how it gets down there, a beat behind the one that began to ring.
        h.clips["brace_in"] = m.clip(.3, lambda t: low(0, snap(t, .03, .16, .12) if t < .3 else 1), lambda t, k: path(t, (.02 + .02 * k, .16 + .02 * k, legs(k)), lift=2.0), loop="hold", rate=50)

    # The note breaks in it: the blow drives it over on one side, legs scrabbling, it lurches back across too far, sags with its
    # crystals hanging and clattering, shakes its head hard and is itself again.
    if want("note_broken"):
        def pose(t):
            over = snap(t, .0, .1, .2) * (1 - ss(.38, .6, t))
            back = window(t, .45, .66, .74, 1.0)
            sag = window(t, .85, 1.05, 1.25, 1.5)
            shake = window(t, 1.22, 1.3, 1.5, 1.68) * math.sin(TAU * 7 * t)
            loose = ring(t, .02, 7, .3) + .8 * ring(t, .66, 7, .25) + .5 * shake
            return plus(at("body", (5.0 * over - 3.6 * back, 1.2 * over - .8 * back - 2.6 * sag, 2.6 * over + .8 * sag), (-9 * over + 7 * sag, -13 * over + 9 * back, -24 * over + 17 * back)),
                        {"head": rot(-14 * over + 20 * sag, 28 * over - 17 * back + 24 * shake, 14 * over - 12 * back), "abdomen": rot(12 * over - 9 * sag, 20 * over - 15 * back, 8 * loose)},
                        fangs(34 * over + 9 * back, 14 * sag), dress(-.8 * max(0, min(1, over + back + sag)), 2.2 * loose))

        def foot(t, k):
            left = m.sides[k] > 0
            step = {1: 1.0, 2: 0.0, 3: -1.0}[PAIR[k]]
            a, b, c = .04 + .03 * (k % 3), .46 + .04 * (k % 3), .98 + .05 * ((k * 2) % 5)
            first = (6.0, 0, step) if left else (-3.4, 0, step)
            second = (-1.0, 0, -step) if left else (4.6, 0, 1.6 * step)
            p = path(t, (a, a + .17, first), (b, b + .18, second), (c, c + .2, (0, 0, 0)), lift=3.4)
            kick = 7.0 * window(t, .05, .14, .24, .42) * (0 if left or PAIR[k] == 2 else 1)
            return p[0], p[1] + kick, p[2]
        h.add("note_broken", 1.8, pose, foot, rate=40)

    # The others when it breaks: struck by it, they start up and back with the forelegs flung before their faces, and are gone.
    if want("pack_flinch"):
        def pose(t):
            up, down = snap(t, .0, .09, .15) * (1 - ss(.26, .42, t)), bump(.44, .1)(t)
            return plus(at("body", (0, 3.0 * up - 2.0 * down, 4.6 * up), (-21 * up + 5 * down, 6 * up, 5 * up)),
                        {"head": rot(8 * up + 6 * down, -22 * up, 0), "abdomen": rot(20 * up - 6 * down, 8 * up)}, fangs(30 * up), dress(-.8 * up, 1.6 * ring(t, .02, 9, .16)))

        def foot(t, k):
            if PAIR[k] == 1:
                w = snap(t, .02 + .03 * (k > 2), .1, .1) * (1 - ss(.3, .43, t))
                return -.5 * w, 15 * w, 4 * w
            return path(t, (.04, .16, (2.4, 0, -2.4)), (.44, .58, (0, 0, 0)), lift=2.0)
        h.add("pack_flinch", .65, pose, foot, rate=50, ends=.08)
    return h.clips


if __name__ == "__main__":
    write("chime_crawler", main(sys.argv[1:]))
