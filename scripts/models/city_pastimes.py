#!/usr/bin/env python3
"""What those of the cities do with themselves when nobody asks anything of them (alive/antic/CityPastimes.java), more small idles,
and what two of them do together. In irons they steal a moment and are back in their place before anybody has seen; free, they find
out, slowly, what there is to do. The Custodian has its reasons. The Shellless looks for a shell, the Shellward has one and minds it.

Run after city_antics.py:  python3 scripts/models/city_pastimes.py [yoked|wick|stilled|shellless|shellward|custodian ...]
"""
import math
import sys

import numpy as np

import shellward as sw
import yoked_anims
from animcheck import corners
from animlib import base_of, write
from city_antics import (FORE_L, FORE_R, HIND_L, HIND_R, Soft, Steps, buzz, face, gape, paws, plates, squash)
from city_moods import SIDES, chain, flame, four_legs, hang, held, lamp, lids, shut, two_legs
from custodian_anims import HALOS, PLATES, crack
from custodian_moods import jolt
from moments import REST, arc, snap
from posekit import TAU, clip, merge, pos, rot, scl, settle, ss, sst, window


def swing(t, hz, t0, a, b, c, d):
    """A to and fro of hz from t0, that comes up over a..b and is gone by d."""
    return math.sin(TAU * hz * (t - t0)) * window(t, a, b, c, d)


def pulse(t, *at, wide=0.12):
    """A short round bump at each of these moments."""
    return sum(arc(t, a - wide, a + wide) for a in at)


def breath(t, *starts, draw=1.1, hold=0.15, out=1.5):
    """Breaths that begin at these moments, 0 to 1 and back: drawn quicker than they are let go, with a rest after each."""
    return sum(sst(a, a + draw, t) * (1 - sst(a + draw + hold, a + draw + hold + out, t)) for a in starts)


def start_of(model, name):
    out = {}
    for (b, ch), tr in base_of(model, name).tracks.items():
        out.setdefault(b, {})[ch] = tr.at(0.0)
    return out


def toward(a, b, w):
    """The deltas that take pose a w of the way to pose b."""
    out = {}
    for bone in set(a) | set(b):
        for ch in ("rotation", "position"):
            u, v = a.get(bone, {}).get(ch, (0, 0, 0)), b.get(bone, {}).get(ch, (0, 0, 0))
            if any(abs(x - y) > 1e-6 for x, y in zip(u, v)):
                (rot if ch == "rotation" else pos)(out, bone, *[w * (y - x) for x, y in zip(u, v)])
    return out


def loop(m, length, fn, fps=12, **kw):
    """A main idle that starts and ends on the pose the old one started on: everything else hangs on that pose. fn is 0 at both ends."""
    return m.once(length, fn, fps=fps, loop=True, **kw)


def only(c, *drop):
    """The clip without these bones: for one that plays while the legs walk."""
    for b in [b for b in c["bones"] if b.startswith(drop)]:
        del c["bones"][b]
    return c


# ================================================================ the Yoked
class Down(Steps):
    """The Yoked's way down on its elbows (its kneel) and up again: `low(t)` of it, kept on the ground."""

    def go(self, length, fn, low, fps=30):
        kneel = start_of("yoked", "kneel")
        feet = {b: corners(self.rig.bones[b]) for b in ("hand_left", "hand_right", "foot_left", "foot_right", "forearm_left", "forearm_right", "shin_left", "shin_right")}

        def floor(p):
            m = self.mats(p)
            return min(float((m[b] @ q)[1].min()) for b, q in feet.items())
        base = floor(self.start)

        def f(t):
            d = fn(t)
            p = merge(toward(self.start, kneel, low(t)), d)
            gap = floor(merge(self.start, p)) - base
            pos(p, "root", 0, -gap, 0)
            q = merge(self.start, p)
            self.lift(q, "leash_1", "leash_2", -85.0)
            return merge(p, {"leash_1": {"rotation": [a - b for a, b in zip(q["leash_1"]["rotation"], merge(self.start, p)["leash_1"]["rotation"])]}})
        return self.once(length, f, fps=fps, plant=False)


def y_low(t):
    return (0.55 * sst(1.35, 1.85, t) + 0.45 * sst(1.8, 2.35, t)) * (1 - 0.4 * sst(4.75, 5.05, t) - 0.6 * sst(5.25, 5.7, t))


def set_down(t):
    """In irons. Is anybody there? Not there; not there either. It lets itself down until both its baskets stand on the ground, and for four
    breaths nothing hangs on it. Something has stirred: it has its load up again, crooked, and is standing there as it always stood."""
    p = {}
    look = held(t, 0.1, 0.4, 0.55, 0.8) - held(t, 0.65, 0.95, 1.15, 1.5)
    rest = held(t, 2.3, 2.9, 4.05, 4.12)
    b = breath(t, 2.35, 3.2, draw=0.35, out=0.45)
    ears = snap(t, 4.08, 0.1, 0.2) * (1 - sst(4.6, 4.9, t))
    slip = settle(t, 5.7, 1.0, 1.5, 2.2)
    calm = held(t, 5.9, 6.2, 6.5, 6.9)
    rot(p, "neck", -7 * abs(look) + 9 * rest - 20 * ears, 15 * look - 14 * ears)
    rot(p, "head", -6 * abs(look) + 8 * rest - 9 * ears, 24 * look - 22 * ears + 26 * calm, 5 * look + 6 * rest)
    rot(p, "chest", -1.6 * b, 0, 2.6 * slip)
    scl(p, "chest", 1 + 0.02 * b, 1 + 0.035 * b, 1)
    rot(p, "jaw", 8 * window(t, 2.9, 3.1, 3.3, 3.6))
    shut(p, held(t, 2.45, 2.8, 4.02, 4.08) + window(t, 6.45, 6.53, 6.56, 6.68))
    pos(p, "load", 0.5 * slip, 1.5 * arc(t, 5.3, 5.62) - 0.3 * b, 0.8 * rest)
    rot(p, "load", 0, 0, 3 * slip)
    rot(p, "yoke", 0, 0, 2 * slip)
    hang(p, t, 5.35, 20)
    return p


def muzzle_rub(t):
    """In irons, at a wall. There is a place on it where the iron sits: it lays the side of its muzzle to the stone and drags it down; again,
    with its weight behind it; the third time it catches, and it has to tear itself loose. It blows, and holds still, and it itches as before."""
    p = {}
    k = held(t, 0.15, 0.7, 3.2, 3.32)
    s1, s2, s3 = sst(0.85, 1.3, t) * (1 - sst(1.4, 1.75, t)), sst(1.75, 2.15, t) * (1 - sst(2.25, 2.6, t)), sst(2.6, 2.95, t) * (1 - sst(3.22, 3.35, t))
    s = s1 + 1.15 * s2 + 1.1 * s3
    tug = buzz(t, 7, 2.9, 3.0, 3.18, 3.28)
    free = snap(t, 3.24, 0.12, 0.25) * (1 - sst(3.55, 4.1, t))
    low = held(t, 3.9, 4.4, 4.9, 5.5)
    pos(p, "pelvis", 0.9 * s, -1.0 * k - 1.2 * s, -3.0 * k + 5.0 * free)
    rot(p, "pelvis", 0, 0, 1.5 * s)
    rot(p, "chest", 2 * k + 4 * s - 6 * free, 0, -5 * k + 4 * s)
    rot(p, "neck", -22 * k + 22 * s - 14 * free + 5 * low, 12 * k - 6 * s, 0)
    rot(p, "head", -6 * k + 12 * s - 8 * free + 9 * low, 16 * k - 26 * s + 9 * tug + 8 * low, 30 * k - 16 * s + 8 * tug)
    rot(p, "jaw", 12 * s3 + 14 * arc(t, 3.3, 3.7) + 9 * arc(t, 4.2, 4.6))
    shut(p, 0.8 * k * (1 - 0.3 * s) + held(t, 4.2, 4.4, 4.8, 5.1))
    return hang(p, t, 3.24, 22)


def muzzle_rub_feet(t):
    a, b = arc(t, 0.2, 0.55), arc(t, 3.25, 3.5) + arc(t, 5.0, 5.3)
    k = sst(0.2, 0.55, t) * (1 - sst(3.3, 3.5, t))
    return {FORE_L: (0, 2.4 * a + 2.0 * arc(t, 3.3, 3.5), -3.5 * k)}


def muzzle_reach(t):
    """In irons, before something that grows. It smells its way up it; opens its jaws, as far as the iron lets it, and pushes, and there is iron
    between. So from the side, its head laid over; so with its shoulders. It stays there with its brow against the stalk, breathing it."""
    p = {}
    sniff = held(t, 0.1, 0.6, 1.1, 1.4)
    up = sst(0.5, 1.15, t) * (1 - sst(1.2, 1.5, t))
    wh = swing(t, 4.5, 0.4, 0.4, 0.55, 1.1, 1.25)
    a = held(t, 1.35, 1.6, 1.75, 2.0)
    b = held(t, 2.1, 2.45, 2.65, 2.9)
    c = sst(2.95, 3.35, t) * (1 - sst(3.8, 4.1, t))
    sh = buzz(t, 6, 3.3, 3.5, 3.7, 3.85)
    brow = held(t, 3.95, 4.5, 5.1, 5.8)
    bump = math.exp(-((t - 1.62) / 0.05) ** 2) + math.exp(-((t - 2.47) / 0.05) ** 2)
    pos(p, "pelvis", 0, -1.2 * c - 0.8 * brow, -1.6 * (a + b) - 4.2 * c + 0.8 * bump - 1.6 * brow)
    rot(p, "chest", 3 * c + 2 * brow, 0, 5 * b + sh)
    rot(p, "neck", -16 * sniff - 26 * up - 26 * a - 18 * b - 27 * c - 8 * brow + 1.5 * wh)
    rot(p, "head", -4 * sniff - 14 * up + 2.5 * wh - 6 * a + 5 * bump + 2 * b - 4 * c + 12 * brow, -10 * b, -34 * b + 3 * sh)
    rot(p, "jaw", 22 * (a + b + c) - 9 * bump + 5 * sniff)
    shut(p, held(t, 4.2, 4.6, 5.0, 5.5) + 0.6 * bump)
    pos(p, "load", 0, 0, 0.8 * c)
    return hang(p, t, 3.85, 12)


def muzzle_reach_feet(t):
    k = sst(2.85, 3.1, t) * (1 - sst(5.3, 5.6, t))
    return {FORE_R: (0, 2.4 * (arc(t, 2.85, 3.1) + arc(t, 5.3, 5.6)), -3.5 * k)}


def brink_haul(t):
    """In irons, at an edge. Its neck comes out from under the yoke, straight out over the drop, further than one would think there is of it; it
    looks along the whole of what is over there, from one end to the other. Its chain lets it know. It takes its head in again."""
    p = {}
    k = 0.6 * sst(0.15, 0.9, t) + 0.4 * sst(1.0, 1.7, t)
    k *= 1 - sst(4.0, 4.14, t)
    way = -sst(0.7, 1.4, t) + 2 * (0.45 * sst(1.7, 2.3, t) + 0.55 * sst(2.6, 3.3, t))
    way *= 1 - sst(4.0, 4.3, t)
    jerk = snap(t, 4.02, 0.1, 0.3) * (1 - sst(4.3, 4.9, t))
    low = held(t, 4.4, 4.9, 5.2, 5.8)
    pos(p, "pelvis", -1.0 * way * k, -1.5 * k, -3.6 * k + 5.0 * jerk)
    rot(p, "chest", 2 * k - 6 * jerk, 0, 1.6 * way * k)
    rot(p, "neck", -30 * k + 12 * jerk + 5 * low, 15 * way * k)
    rot(p, "head", 8 * k + 15 * jerk + 7 * low, 19 * way * k, 5 * way * k + 8 * jerk)
    rot(p, "jaw", 9 * held(t, 1.6, 2.2, 3.2, 3.7) + 10 * arc(t, 4.0, 4.4))
    shut(p, window(t, 2.35, 2.45, 2.48, 2.62) + held(t, 4.02, 4.1, 4.25, 4.5) + held(t, 4.7, 4.95, 5.1, 5.4))
    pos(p, "load", 0, 1.2 * arc(t, 4.05, 4.35), 1.0 * k)
    return hang(p, t, 4.04, 20)


CHEWS = (3.05, 3.42, 3.8, 4.24, 4.6, 5.0, 5.55)


def free_browse(t):
    """Free, and nothing before its mouth. It takes hold of what grows there, up where it is youngest, sets its feet and pulls; its grip slips
    and its head flies back; it takes hold better. Then it stands and chews, in no hurry at all, looking at nothing."""
    p = {}
    a = held(t, 0.1, 0.55, 1.0, 1.12)
    slip = snap(t, 1.05, 0.1, 0.25) * (1 - sst(1.2, 1.5, t))
    b = held(t, 1.4, 1.75, 2.35, 2.5)
    pull = sst(0.75, 1.0, t) * (1 - sst(1.02, 1.1, t)) + 1.5 * sst(1.85, 2.3, t) * (1 - sst(2.36, 2.55, t))
    tug = buzz(t, 6, 1.95, 2.05, 2.25, 2.35)
    got = snap(t, 2.38, 0.16, 0.18) * (1 - sst(2.8, 3.3, t))
    chew = pulse(t, *CHEWS, wide=0.17)
    side = pulse(t, *CHEWS[::2], wide=0.24) - pulse(t, *CHEWS[1::2], wide=0.24)
    look = held(t, 3.2, 3.8, 5.2, 5.9)
    pos(p, "pelvis", 0, -1.6 * pull, -2.4 * (a + b) + 3.4 * pull + 1.2 * got)
    rot(p, "pelvis", -2 * pull)
    rot(p, "chest", -7 * (a + b) - 2 * pull, 0, 2 * tug)
    rot(p, "neck", -24 * a - 30 * b - 8 * slip - 14 * got + 2 * chew * look, 6 * tug + 10 * look)
    rot(p, "head", -10 * (a + b) + 8 * pull - 16 * slip + 5 * got + 2.5 * chew, 8 * tug + 9 * look, 7 * tug + 3.5 * side + 5 * slip)
    grip = held(t, 0.62, 0.74, 1.0, 1.06) + held(t, 1.78, 1.9, 2.4, 2.8)
    rot(p, "jaw", 26 * (a + b) * (1 - 0.72 * min(1.0, grip)) + 14 * chew, 0, 5 * side)
    shut(p, 0.8 * pull * (t > 1.5) + 0.55 * look + 0.45 * window(t, 4.7, 4.85, 4.95, 5.15))
    return hang(p, t, 2.4, 16)


def y_dust_low(t):
    return 0.85 * sst(1.7, 2.3, t) * (1 - sst(4.4, 5.0, t))


def free_dust(t):
    """Free, and the ground is dry. It rakes it up with a forefoot, twice; goes down on its elbows in it and shoves its face and neck through, to one
    side, to the other, and once more because it was good. It gets up with a good deal of it, and shakes, from the head back."""
    p = {}
    sniff = held(t, 0.05, 0.35, 1.4, 1.8)
    s = held(t, 2.25, 2.6, 2.75, 3.05) - held(t, 2.85, 3.25, 3.4, 3.7) + held(t, 3.5, 3.85, 3.95, 4.3)
    k = held(t, 1.9, 2.4, 4.1, 4.6)

    def w(t0, amp):
        return amp * swing(t, 3.7, t0, t0, t0 + 0.2, t0 + 0.7, t0 + 1.15)
    rot(p, "pelvis", 0, 0, 5 * s + w(5.45, 5))
    rot(p, "chest", 3 * k, 0, -8 * s + w(5.25, 6))
    rot(p, "neck", 12 * sniff + 10 * k, -20 * s + w(5.05, 12), 10 * s + w(5.05, 5))
    rot(p, "head", 10 * sniff + 10 * k, -24 * s + w(5.0, 18), -24 * s + w(5.0, 15))
    rot(p, "jaw", 8 * k + 9 * window(t, 5.0, 5.2, 5.8, 6.1))
    shut(p, held(t, 2.1, 2.35, 4.2, 4.6) + held(t, 4.95, 5.1, 6.0, 6.3))
    for i, n in enumerate(("load", "sack_1", "sack_2")):
        rot(p, n, 0, 0, w(5.4 + 0.05 * i, 5))
    rot(p, "rag", 14 * k, 0, 8 * s + w(5.6, 16))
    hang(p)
    for i, (n, sg) in enumerate(SIDES):
        rot(p, "basket_" + n, w(5.35 + 0.07 * i, 15), 0, 0.3 * sg * w(5.35, 15))
    return p


def rake(t, *at):
    """Forefoot strokes: lifted, set far out, and drawn back along the ground. (up, back)"""
    up = back = 0.0
    for a in at:
        up += 5.0 * arc(t, a, a + 0.22)
        back += -5.5 * sst(a, a + 0.2, t) * (1 - sst(a + 0.24, a + 0.42, t)) + 2.6 * sst(a + 0.26, a + 0.44, t) * (1 - sst(a + 0.46, a + 0.6, t))
    return up, back


def free_brink(t):
    """Free, at an edge. It rakes a foot over it, and grit goes down; it puts its head out after it, first one side of it and then the other, until
    the last of it is gone. It does that again. Then it blows, and nothing comes back."""
    p = {}
    after = held(t, 1.0, 1.45, 2.1, 2.55) + held(t, 3.4, 3.8, 5.5, 6.1)
    lean = held(t, 0.05, 0.35, 0.75, 1.1) + held(t, 2.5, 2.8, 3.15, 3.45)
    tilt = held(t, 1.4, 1.65, 1.95, 2.3) - held(t, 3.85, 4.15, 4.5, 4.9)
    blow = arc(t, 4.95, 5.4)
    draw = held(t, 4.55, 4.9, 4.95, 5.1)
    pos(p, "pelvis", 1.8 * lean, -0.8 * lean - 1.6 * after, 1.4 * lean - 2.2 * after)
    rot(p, "chest", -2 * lean + 7 * after - 4 * draw, 0, -4 * lean)
    rot(p, "neck", 8 * lean + 26 * after - 10 * draw + 5 * blow, 8 * tilt)
    rot(p, "head", 10 * lean + 12 * after - 6 * draw, 13 * tilt, 26 * tilt)
    rot(p, "jaw", 14 * draw + 9 * blow)
    scl(p, "chest", 1 + 0.03 * draw, 1 + 0.04 * draw, 1)
    shut(p, window(t, 2.15, 2.24, 2.27, 2.4) + 0.7 * blow)
    hang(p, t, 0.8, 12)
    return p


def free_brink_feet(t):
    up, back = rake(t, 0.35, 2.75)
    return {FORE_R: (0, up, back)}


def free_dust_rake(t):
    return rake(t, 0.35, 0.95)


def free_canter(t):
    """Free: what do these do, when nobody has hold of them? They run. Its head goes up and down with them, its baskets fly; and when they have
    stopped it stands there blowing, and shakes its head at itself. (On the move: only what is before the shoulders.)"""
    p = {}
    go = window(t, 0.05, 0.4, 3.3, 3.7)
    c = math.sin(TAU * 2.1 * t)
    toss = arc(t, 0.7, 1.3) + 0.8 * arc(t, 2.1, 2.7)
    pant = window(t, 3.7, 3.9, 4.9, 5.2)
    sh = swing(t, 3.4, 4.3, 4.3, 4.45, 4.8, 5.1)
    rot(p, "neck", (-15 + 6 * c) * go - 13 * toss + (6 + 3 * math.sin(TAU * 1.9 * t)) * pant, 10 * sh)
    rot(p, "head", (-3 - 5 * math.sin(TAU * 2.1 * (t - 0.08))) * go - 12 * toss + 5 * pant, 14 * sh, 9 * toss * (1 if t < 1.6 else -1) + 13 * sh)
    rot(p, "jaw", 12 * go + 7 * toss + (8 + 6 * math.sin(TAU * 1.9 * t)) * pant)
    for n, sg in SIDES:
        rot(p, "basket_" + n, (12 + 16 * math.sin(TAU * 2.1 * (t - 0.12 - 0.05 * sg))) * go + settle(t, 3.6, 26, 1.0, 1.3), 0, -sg * (7 + 5 * abs(c)) * go)
    for i, n in enumerate(("load", "sack_1")):
        pos(p, n, 0, 1.0 * abs(math.sin(TAU * 1.05 * (t - 0.1))) * go, 0)
    rot(p, "rag", (22 + 9 * c) * go, 0, 6 * c * go)
    rot(p, "leash_1", 20 * go)
    return p


def y_chafe(t):
    """The iron chafes. It lifts the foot it is on and rubs it up and down the other leg, and shakes it: the chain is still there."""
    p = {}
    k = held(t, 0.3, 0.9, 3.7, 4.3)
    r = swing(t, 1.7, 1.1, 1.1, 1.3, 2.3, 2.6)
    sh = swing(t, 6, 2.9, 2.9, 3.0, 3.3, 3.45)
    pos(p, "pelvis", -2.6 * k, -0.6 * k, 0.8 * k)
    rot(p, "chest", 0, 3 * k, -5 * k + 1.0 * r)
    rot(p, "neck", 4 * k, -14 * k)
    rot(p, "head", 8 * k + 2 * r, -16 * k, -7 * k + 4 * sh)
    shut(p, 0.7 * held(t, 1.2, 1.5, 2.3, 2.7) + window(t, 3.9, 4.0, 4.04, 4.2))
    return hang(p, t, 4.25, 9)


def y_chafe_feet(t):
    k = held(t, 0.35, 0.95, 3.65, 4.25)
    r = swing(t, 1.7, 1.1, 1.1, 1.3, 2.3, 2.6)
    sh = swing(t, 6, 2.9, 2.9, 3.0, 3.3, 3.45)
    return {FORE_L: (-5.5 * k * (1 - sst(2.6, 2.9, t)) + 0.5 * k + 1.2 * sh, 5.5 * k + 2.0 * r, -3.0 * k)}


def y_cud(t):
    """It goes on with something it had in its mouth: a while on this side, a while on that; one hip has let go; it stops, and has forgotten what
    it was about, and remembers."""
    p = {}
    at = (0.7, 1.1, 1.55, 1.95, 2.4, 4.3, 4.75, 5.15)
    c = pulse(t, *at, wide=0.19)
    side = pulse(t, *at[:5], wide=0.2) - pulse(t, *at[5:], wide=0.2)
    hip = held(t, 0.4, 1.4, 4.6, 5.7)
    stop = held(t, 2.6, 2.9, 3.9, 4.2)
    pos(p, "pelvis", -2.0 * hip, -0.9 * hip, 0)
    rot(p, "pelvis", 0, 0, 5 * hip)
    rot(p, "chest", 0, 0, -3.5 * hip)
    rot(p, "neck", 3 * hip - 6 * stop, 6 * hip, 0)
    rot(p, "head", 3 * hip + 2 * c - 3 * stop, 5 * hip - 15 * stop, 4 * side + 6 * stop)
    rot(p, "jaw", 13 * c + 4 * stop, 0, 6 * side)
    shut(p, 0.55 * hip * (1 - stop) + window(t, 3.4, 3.48, 3.5, 3.62))
    return hang(p, t, 1.2, 6)


def y_itch(t):
    """Something itches at its flank. It reaches round for it, and there is the basket; round the other side, and there is the other one. It
    gets a hind foot up to it instead, more or less, and stands listening whether that was it."""
    p = {}
    a, b = held(t, 0.2, 0.75, 1.05, 1.45), held(t, 1.2, 1.7, 2.0, 2.5)
    nib = swing(t, 5, 0.75, 0.75, 0.82, 0.98, 1.06) - swing(t, 5, 1.7, 1.7, 1.78, 1.94, 2.02)
    k = held(t, 2.4, 2.8, 4.3, 4.7)
    kick = swing(t, 5.5, 2.95, 2.95, 3.05, 4.0, 4.2)
    s = b - a
    still = held(t, 4.5, 4.7, 5.2, 5.7)
    pos(p, "pelvis", 1.0 * s - 2.4 * k, -0.9 * k, -1.8 * k)
    rot(p, "pelvis", 0, 0, 7 * k + 0.8 * kick)
    rot(p, "chest", 2 * (a + b), 4 * s, -3 * s - 3 * k)
    rot(p, "neck", 9 * (a + b) - 8 * k, 28 * s - 8 * k, 0)
    rot(p, "head", 5 * (a + b) + 3 * nib - 8 * k - 3 * still, 34 * s - 10 * k + 8 * still, 10 * s + 15 * k)
    rot(p, "jaw", 9 * (a + b) + 8 * k + 3 * kick)
    shut(p, held(t, 2.7, 3.0, 4.1, 4.5))
    hang(p, t, 4.6, 8)
    rot(p, "basket_left", settle(t, 0.8, 14, 1.2, 1.6), 0, settle(t, 0.8, 9, 1.2, 1.6))
    rot(p, "basket_right", settle(t, 1.75, 14, 1.2, 1.6), 0, settle(t, 1.75, -9, 1.2, 1.6))
    return p


def y_itch_feet(t):
    k = held(t, 2.45, 2.85, 4.25, 4.65)
    kick = swing(t, 5.5, 2.95, 2.95, 3.05, 4.0, 4.2)
    return {HIND_L: (1.0 * k, 9.0 * k + 1.6 * kick, -8.5 * k + 1.8 * kick)}


def free_nudge(t):
    """Free, and the small one with the lamp wants to know what it carries. It lets that shoulder down, so that the light gets in; watches it look;
    and then the big brow comes round and lifts it, hardly at all, off its feet."""
    p = {}
    k = held(t, 0.1, 0.8, 2.2, 2.7)
    you = held(t, 0.9, 1.3, 2.1, 2.5)
    dip = held(t, 2.4, 2.75, 2.8, 3.0)
    up = snap(t, 2.88, 0.14, 0.2) * (1 - sst(3.3, 4.2, t))
    pos(p, "pelvis", 2.0 * k, -2.0 * k - 1.6 * dip, -0.8 * k - 1.0 * dip - 1.4 * up)
    rot(p, "pelvis", 2 * k, 0, 7 * k)
    rot(p, "chest", 5 * k + 4 * dip - 4 * up, -4 * k, 10 * k)
    rot(p, "neck", 9 * k - 14 * you + 14 * dip - 15 * up, -15 * k)
    rot(p, "head", 4 * k - 4 * you + 16 * dip - 14 * up, -14 * k, 15 * you)
    rot(p, "jaw", 9 * arc(t, 3.0, 3.7))
    shut(p, window(t, 1.6, 1.7, 1.74, 1.86) + 0.8 * held(t, 2.8, 2.95, 3.5, 3.9))
    return hang(p, t, 2.6, 12)


def y_idle(k, L=8.0):
    """k 1: in irons, 0: free. Three breaths, no two alike, and one long shift of its weight from the left feet to the right and back; its head comes
    after all of that, late, and now and then looks at something."""
    blinks = (2.7, 5.9, 6.15) if k else (1.9, 5.2)

    def f(t):
        p = {}
        b = breath(t, 0.1, 2.75, draw=1.0, out=1.45) + 1.35 * breath(t, 5.35, draw=1.15, hold=0.1, out=1.2)
        late = breath(t - 0.25, 0.1, 2.75, draw=1.0, out=1.45) * (t < 5.5) + 1.35 * breath(t - 0.2, 5.35, draw=1.1, hold=0.1, out=1.2)
        side = held(t, 0.7, 2.0, 3.1, 4.3) - 0.9 * held(t, 3.6, 4.9, 6.2, 7.6)
        slow = held(t, 1.0, 2.5, 3.5, 4.9) - 0.9 * held(t, 4.0, 5.4, 6.4, 7.9)
        look = held(t, 1.5, 2.1, 3.4, 4.0) - held(t, 5.0, 5.5, 6.6, 7.3)
        pos(p, "pelvis", 1.3 * side, -0.35 * abs(side) + 0.35 * b, 0)
        rot(p, "pelvis", 0.6 * b, 0, -2.2 * side)
        rot(p, "chest", -1.6 * b, -1.2 * slow, 3.2 * slow)
        scl(p, "chest", 1 + 0.015 * b, 1 + 0.024 * b, 1)
        rot(p, "yoke", 0, 0, -1.6 * slow)
        rot(p, "neck", (2.4 - 0.8 * k) * late - 2.5 * abs(look), (5 - k) * look)
        rot(p, "head", 1.8 * late, (9 - 3 * k) * look, 3.5 * slow)
        rot(p, "jaw", 3 * arc(t, 6.5, 7.4))
        rot(p, "rag", 2 * late, 0, -3 * slow)
        shut(p, sum(window(t, a, a + 0.09, a + (0.2 if k else 0.12), a + (0.42 if k else 0.26)) for a in blinks))
        pos(p, "load", 0, 0.18 * late, 0)
        hang(p)
        for n, sg in SIDES:
            rot(p, "basket_" + n, 3.4 * swing(t, 0.62, 0.9, 0.9, 1.8, 6.4, 7.9), 0, 1.6 * swing(t, 0.62, 1.3 + 0.2 * sg, 1.0, 2.0, 6.2, 7.9))
        rot(p, "leash_1", 4 * swing(t, 0.62, 1.1, 0.9, 1.8, 6.4, 7.9))
        return p
    return f


def yoked():
    k, f = Down("yoked", "idle", legs=four_legs()), Down("yoked", "free_idle", legs=four_legs())
    k.leash = f.leash = True
    # the raked foot is the planted clip's; what lies down after it is the kneel's
    dust = f.go(6.8, free_dust, y_dust_low)
    strokes = f.once(6.8, free_dust, feet=lambda t: {FORE_R: (0, *free_dust_rake(t))})
    for b in ("upper_arm_right", "forearm_right", "hand_right"):
        keys, first = dust["bones"][b]["rotation"], strokes["bones"][b]["rotation"]
        for t in list(keys):
            if float(t) < 1.6 and t in first:
                keys[t] = first[t]
    write("yoked", {
        "set_down": k.go(7.0, set_down, y_low), "muzzle_rub": k.once(5.6, muzzle_rub, feet=muzzle_rub_feet),
        "muzzle_reach": k.once(5.9, muzzle_reach, feet=muzzle_reach_feet), "brink_haul": k.once(5.9, brink_haul),
        "free_browse": f.once(6.1, free_browse), "free_dust": dust, "free_brink": f.once(6.3, free_brink, feet=free_brink_feet),
        "free_canter": only(f.once(5.3, free_canter), "pelvis", "chest", "yoke", "thigh", "shin", "foot", "upper", "forearm", "hand", "root", "shackle"),
        "free_nudge": f.once(4.4, free_nudge),
        "idle_chafe": k.once(4.6, y_chafe, feet=y_chafe_feet, fps=24), "free_cud": f.once(6.0, y_cud, fps=20), "free_itch": f.once(5.9, y_itch, feet=y_itch_feet),
        "idle": loop(k, 8.0, y_idle(1)), "free_idle": loop(f, 8.0, y_idle(0))})


# ================================================================ the Stilled
def arms(p, up, elbow, in_=0.0, turn=0.0, hand=0.0, spread=0.0, sides=SIDES):
    """Both arms alike: raised before it by `up`, bent by `elbow`, the forearms turned `in_`, the shoulders `spread`."""
    for s, sg in sides:
        rot(p, "upper_arm_" + s, -up, 0, -spread * sg)
        rot(p, "forearm_" + s, -elbow, 0, in_ * sg)
        rot(p, "hand_" + s, hand, turn * sg)
    return p


def chain_ease(t):
    """In irons. It looks to see whether anybody looks. Then both hands come up under the collar and lift it, by a finger, off the place where it
    has always lain; and its head goes round in it, all the way round, slowly. A sound: hands down, and it is a thing that carries stones."""
    p = {}
    look = held(t, 0.05, 0.4, 0.6, 0.85) - held(t, 0.75, 1.05, 1.2, 1.55)
    k = sst(1.2, 1.9, t) * (1 - sst(4.75, 4.9, t))
    a = TAU * sst(2.1, 4.4, t)
    r = held(t, 2.0, 2.5, 4.0, 4.5)
    sigh = breath(t, 2.2, 3.6, draw=0.5, out=0.7)
    start = snap(t, 4.72, 0.1, 0.2) * (1 - sst(5.0, 5.3, t))
    low = held(t, 5.0, 5.35, 5.7, 6.2)
    pos(p, "pelvis", 0, -0.5 * k - 1.2 * low, 0.5 * k)
    rot(p, "torso", -5 * k + 4 * low)
    rot(p, "chest", -8 * k - 2.5 * sigh + 6 * low, 7 * look)
    rot(p, "neck", -4 * k + 5 * low + 8 * r * math.cos(a) - 8 * r, 8 * look, 9 * r * math.sin(a))
    rot(p, "head", 8 * k + 13 * r * math.cos(a) - 9 * r + 9 * low - 6 * start, 26 * look + 9 * start, 20 * r * math.sin(a))
    arms(p, 34 * k, 92 * k, 38 * k, 0, -20 * k, -4 * k)
    pos(p, "collar", 0, 1.5 * k - 0.5 * settle(t, 4.88, 1.0, 3.0, 5.0), -0.7 * k)
    rot(p, "collar", -8 * k)
    pos(p, "hod", 0, 0.7 * settle(t, 4.85, 1.0, 2.6, 4.0), 0)
    return chain(p, t, 4.8, 26)


def pane_look(t):
    """In irons, at a window. It looks over its shoulder first. It stands up as far as the hod lets it, and that is just far enough to see out; one
    great hand comes up to the pane and lies there, flat. It is all still out there. Then the hod has it down again, and the hand comes down the glass."""
    p = {}
    back = held(t, 0.1, 0.45, 0.75, 1.15)
    k = (0.6 * sst(1.0, 1.7, t) + 0.4 * sst(1.9, 2.4, t)) * (1 - 0.6 * sst(5.0, 5.2, t) - 0.4 * sst(5.4, 5.9, t))
    hand = sst(2.3, 3.0, t) * (1 - sst(5.35, 6.2, t))
    slide = sst(4.98, 5.6, t)
    way = held(t, 2.9, 3.4, 3.8, 4.3) - held(t, 4.0, 4.5, 4.8, 5.1)
    b = breath(t, 2.9, draw=0.7, hold=0.3, out=1.0)
    drop = settle(t, 5.18, 1.0, 2.6, 4.0)
    pos(p, "pelvis", 0, 0.8 * k - 0.8 * drop, -1.2 * k)
    rot(p, "torso", -13 * k + 3 * drop, 12 * back)
    rot(p, "chest", -17 * k - 2.5 * b + 4 * drop, 16 * back)
    rot(p, "neck", -9 * k, 16 * back + 5 * way)
    rot(p, "head", 29 * k + 5 * drop, 34 * back + 15 * way, 8 * back - 6 * way)
    rot(p, "jaw", 7 * b)
    rot(p, "upper_arm_left", (-86 + 42 * slide) * hand, 0, 6 * hand)
    rot(p, "forearm_left", (-10 - 14 * slide) * hand + 6 * k)
    rot(p, "hand_left", -52 * hand)
    rot(p, "upper_arm_right", 20 * k, 0, 6 * k)
    pos(p, "hod", 0, 0.9 * drop, 0)
    return chain(p, t, 5.0, 20)


def brink_lean(t):
    """In irons, on the edge. It looks down between its feet; and lets itself go forward, by inches, until there is nothing under most of it and only
    the hod behind holds it back, and hangs there, arms open. It has begun to slip. It wants to, and doesn't: arms, hod, two steps on the spot."""
    p = {}
    look = held(t, 0.1, 0.6, 1.0, 1.4)
    k = 0.45 * sst(1.0, 1.7, t) + 0.35 * sst(1.9, 2.5, t) + 0.35 * sst(2.75, 3.25, t)
    k *= 1 - sst(3.27, 3.5, t)
    arm = sst(1.3, 2.4, t) * (1 - sst(3.2, 3.4, t))
    back = snap(t, 3.34, 0.18, 0.25) * (1 - sst(3.9, 4.6, t))
    mill = swing(t, 2.6, 3.28, 3.28, 3.36, 3.8, 4.2)
    sh = buzz(t, 7, 2.6, 2.8, 3.15, 3.25)
    low = held(t, 4.3, 4.8, 5.1, 5.7)
    pos(p, "pelvis", 0, -1.0 * look - 1.4 * back - 0.8 * low, -4.4 * k + 2.6 * back)
    rot(p, "pelvis", 9 * k)
    rot(p, "torso", 5 * look + 13 * k - 12 * back + 3 * low, 0, sh)
    rot(p, "chest", 5 * look + 7 * k - 11 * back + 5 * low)
    rot(p, "neck", 9 * look - 8 * k + 4 * low)
    rot(p, "head", 24 * look - 10 * k + 8 * back + 8 * low, 0, 2 * sh)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 40 * arm - 70 * back + (30 * sg) * mill, 0, -sg * (38 * arm + 44 * back))
        rot(p, "forearm_" + s, 10 * arm - 24 * back)
        rot(p, "hand_" + s, 20 * arm)
    pos(p, "hod", 0, 1.4 * settle(t, 3.5, 1.0, 2.4, 3.6), 0)
    rot(p, "rag_front", -20 * k + 12 * back)
    return chain(p, t, 3.36, 40)


def brink_lean_feet(t):
    return {0: (0, 3.0 * arc(t, 3.5, 3.75), 0), 1: (0, 3.0 * arc(t, 3.78, 4.02), 0)}


def wall_rest(t):
    """In irons, at a wall. Two blocks of it, to be seen from behind as one at its work: both fists on the stone, its brow between them. It is asleep.
    Its knees go, and go; its brow slides down the wall with them; and it is up, and pushing at the wall, as if it had been all along."""
    p = {}
    k = sst(0.3, 1.1, t) * (1 - sst(5.3, 6.1, t))
    s = 0.4 * sst(1.6, 2.6, t) + 0.35 * sst(2.9, 3.6, t) + 0.35 * sst(3.75, 4.1, t)
    s *= 0.72 * (1 - sst(4.14, 4.36, t))
    up = snap(t, 4.18, 0.16, 0.25) * (1 - sst(4.6, 5.2, t))
    side = held(t, 4.45, 4.7, 4.9, 5.15)
    push = held(t, 4.75, 5.0, 5.2, 5.45)
    b = breath(t, 1.2, 2.5, draw=0.55, out=0.7)
    pos(p, "pelvis", 0, -1.0 * k - 5.0 * s + 0.6 * up, -2.2 * k - 1.4 * push)
    rot(p, "torso", 11 * k + 5 * s - 6 * up)
    rot(p, "chest", 9 * k + 3 * s - 9 * up - 2 * b + 4 * push)
    rot(p, "neck", 8 * k + 2 * s - 6 * up)
    rot(p, "head", 26 * k + 5 * s - 26 * up, 24 * side, 9 * s)
    for i, (n, sg) in enumerate(SIDES):
        rot(p, "upper_arm_" + n, -92 * k + 22 * s - 8 * push, 0, 11 * sg * k)
        rot(p, "forearm_" + n, -38 * k - 24 * s + 16 * push, 0, 8 * sg * k)
        rot(p, "hand_" + n, -20 * k + 10 * s)
    pos(p, "hod", 0, 0.8 * settle(t, 4.34, 1.0, 2.6, 4.0) - 0.3 * b, 0)
    rot(p, "rag_front", -12 * k)
    return chain(p, t, 4.2, 22)


def free_sift(t):
    """Free. Ground: it has only ever set stones on it. It squats and takes both hands full, brings that up before its eyes, and lets it run; it watches
    until there is nothing left, and looks at its hands, inside, outside. It takes less this time, with one, and lets go of it all at once."""
    p = {}
    down = held(t, 0.2, 0.95, 1.2, 1.75) + held(t, 3.9, 4.35, 4.5, 4.95)
    one = sst(3.8, 4.1, t)
    up = held(t, 1.25, 1.95, 3.5, 4.0)
    run = held(t, 2.2, 2.6, 3.0, 3.4)
    turn = held(t, 3.0, 3.3, 3.45, 3.75)
    last = held(t, 4.55, 5.0, 5.3, 5.55)
    fling = snap(t, 5.32, 0.14, 0.2) * (1 - sst(5.7, 6.4, t))
    pos(p, "pelvis", 0, -6.0 * down - 0.8 * up, 2.6 * down)
    rot(p, "torso", 23 * down + 3 * up - 3 * fling)
    rot(p, "chest", 21 * down + 5 * up - 6 * fling, -9 * (last + fling))
    rot(p, "neck", 8 * down + 6 * up)
    rot(p, "head", 6 * down + 13 * up + 5 * run + 8 * last - 14 * fling, 13 * (last + fling), 12 * turn)
    for s, sg in SIDES:
        w = 1.0 if s == "right" else 1 - one
        rot(p, "upper_arm_" + s, (-26 * down - 40 * up) * w, 0, (4 * down + 7 * up) * sg * w)
        rot(p, "forearm_" + s, (-14 * down - 62 * up + 6 * run) * w, 0, (6 * down + 16 * up) * sg * w)
        rot(p, "hand_" + s, (18 * down - 8 * up) * w, sg * (62 * up - 80 * run + 120 * turn) * w, 0)
    rot(p, "upper_arm_right", -62 * last - 78 * fling, 0, -18 * fling)
    rot(p, "forearm_right", -52 * last - 4 * fling)
    rot(p, "hand_right", 0, -50 * last - 90 * fling)
    rot(p, "rag_front", -30 * down)
    return p


def free_blink_hop(t):
    """Free. It remembers there was a way of being elsewhere. It draws in, eyes on the spot; and goes; and has gone straight up, and come down where it was.
    It looks at its feet. It gets lower for it, holds it longer, and goes with all it has; and is here. It looks round, in case it is there."""
    p = {}
    g = held(t, 0.15, 0.7, 0.95, 1.08) + 1.35 * held(t, 2.2, 2.9, 3.4, 3.53)
    a1, a2 = arc(t, 1.05, 1.42), arc(t, 3.5, 4.06)
    hit = snap(t, 1.41, 0.07, 0.2) * (1 - sst(1.55, 1.95, t)) + 1.3 * snap(t, 4.05, 0.07, 0.2) * (1 - sst(4.25, 4.8, t))
    feet = held(t, 1.55, 1.8, 2.05, 2.4)
    look = held(t, 4.55, 4.9, 5.1, 5.4) - held(t, 5.2, 5.6, 5.75, 6.15)
    sh = buzz(t, 9, 2.5, 2.9, 3.3, 3.45) + 0.5 * buzz(t, 9, 0.5, 0.7, 0.9, 1.0)
    pos(p, "root", 0, 4.0 * a1 + 10.5 * a2, 0)
    pos(p, "pelvis", 0, -3.6 * g - 3.2 * hit, 1.6 * g)
    rot(p, "torso", 13 * g - 7 * (a1 + a2) + 9 * hit, 6 * look)
    rot(p, "chest", 14 * g - 9 * (a1 + a2) + 9 * hit, 10 * look, 0.8 * sh)
    rot(p, "neck", -4 * g + 6 * feet)
    rot(p, "head", -12 * g + 6 * a2 + 6 * hit + 27 * feet, 30 * look, 7 * look)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 32 * g - 26 * a1 - 44 * a2 - 9 * hit, 0, sg * (5 * g - 14 * a1 - 34 * a2 - 9 * hit))
        rot(p, "forearm_" + s, -46 * g - 12 * a2)
        rot(p, "hand_" + s, -14 * g)
    for r, v in (("rag_front", -34), ("rag_back", 28)):
        rot(p, r, v * a2 + 0.4 * v * a1)
    return p


def free_blink_hop_turn(p, t):
    a = 0.4 * arc(t, 1.05, 1.42) + arc(t, 3.5, 4.06)
    for s, v in (("left", 1.0), ("right", 0.6)):
        rot(p, "thigh_" + s, -34 * v * a)
        rot(p, "shin_" + s, 52 * v * a)
        rot(p, "foot_" + s, 16 * a)
    return p


SAT = (1.55, 2.05, 7.0, 7.5)


def free_brink(t):
    """Free, on the edge. It looks over; gets a hand down behind it; and sits, with its feet over all of it, as nobody ever let it. It leans back on its
    hands. One foot swings, then the other. It looks up for a while, at nothing in particular, and down again; and then it does have to get up."""
    p = {}
    look = held(t, 0.05, 0.45, 0.7, 1.1)
    sq = sst(0.75, 1.6, t) * (1 - sst(7.35, 8.2, t))
    k = held(t, *SAT)
    thud = settle(t, 2.05, 1.0, 2.6, 5.0)
    sky = held(t, 3.6, 4.4, 5.5, 6.1)
    down = held(t, 2.4, 2.8, 3.3, 3.8) + held(t, 5.9, 6.3, 6.6, 7.0)
    b = breath(t, 4.2, draw=0.9, out=1.2)
    rise = arc(t, 7.0, 7.8)
    pos(p, "pelvis", 0, -6.0 * sq - 5.6 * k - 0.6 * thud, 1.5 * sq * (1 - k) - 1.0 * k)
    rot(p, "torso", 8 * look + 14 * sq * (1 - k) - 13 * k + 3 * thud + 8 * rise)
    rot(p, "chest", 6 * look + 8 * sq * (1 - k) - 5 * k - 3 * b)
    rot(p, "neck", 8 * look + 4 * k - 12 * sky + 6 * down)
    rot(p, "head", 22 * look + 8 * k - 27 * sky + 20 * down, 9 * held(t, 4.3, 4.9, 5.3, 5.8), 6 * sky)
    for i, (s, sg) in enumerate(SIDES):
        w = held(t, 1.0 - 0.15 * i, 1.75 - 0.15 * i, 7.3, 8.0)
        rot(p, "upper_arm_" + s, 34 * w, 0, -sg * 13 * w)
        rot(p, "forearm_" + s, 4 * w)
        rot(p, "hand_" + s, -44 * w)
    rot(p, "rag_front", -62 * k)
    rot(p, "rag_back", 40 * k)
    return p


def free_brink_turn(p, t):
    """Its legs, once it sits: thighs along the ground, shins down over the edge, and each swings in its own time."""
    k = held(t, *SAT)
    for i, (s, sg) in enumerate(SIDES):
        sw_ = 17 * swing(t, 0.62 + 0.1 * i, 2.5 + 0.5 * i, 2.5 + 0.5 * i, 3.2 + 0.4 * i, 6.0, 6.8)
        want = {"thigh_": (-83 + 0.12 * sw_, 0, -5 * sg), "shin_": (80 + sw_, 0, 0), "foot_": (12 - 0.5 * sw_, 0, 0)}
        for b, v in want.items():
            r = p[b + s]["rotation"]
            p[b + s]["rotation"] = [a + (c - a) * k for a, c in zip(r, v)]
    return p


def free_heft(t):
    """Free, before something that stands there. An Enderman picks things up. It goes round it with both hands, bends its knees, and heaves; it doesn't come.
    It gets lower and its whole back into it. It lets go, all at once, and has to take a step; and gives it a long look."""
    p = {}
    k = held(t, 0.3, 1.0, 3.75, 3.86)
    h1, h2 = held(t, 1.1, 1.5, 1.75, 2.0), held(t, 2.4, 2.95, 3.7, 3.84)
    sh = buzz(t, 7, 1.25, 1.4, 1.7, 1.85) + 1.3 * buzz(t, 7, 2.7, 3.0, 3.65, 3.82)
    off = snap(t, 3.8, 0.16, 0.2) * (1 - sst(4.3, 5.0, t))
    look = held(t, 4.5, 4.9, 5.4, 5.9)
    pos(p, "pelvis", 0, -2.6 * k - 1.0 * h1 - 2.0 * h2 - 1.0 * off, -0.6 * k + 1.6 * h1 + 3.4 * h2 + 3.6 * off)
    rot(p, "torso", 16 * k - 5 * h1 - 9 * h2 - 12 * off + 5 * look, 0, 0.6 * sh)
    rot(p, "chest", 12 * k - 6 * h1 - 10 * h2 - 12 * off, 0, 0.9 * sh)
    rot(p, "neck", 2 * k - 5 * h2)
    rot(p, "head", -6 * k - 5 * h1 - 11 * h2 + 8 * off + 6 * look, 0, 1.5 * sh + 13 * look)
    rot(p, "jaw", 10 * h2)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, -50 * k + 7 * h1 + 10 * h2 - 22 * off, 0, sg * (-5 * k - 26 * off))
        rot(p, "forearm_" + s, -16 * k - 8 * h1 - 8 * h2 - 14 * off, 0, sg * 13 * k)
        rot(p, "hand_" + s, 6 * k, 24 * sg * k)
    rot(p, "rag_front", -20 * k)
    return p


def free_heft_feet(t):
    b = sst(3.9, 4.12, t) * (1 - sst(4.9, 5.2, t))
    return {1: (0, 2.6 * (arc(t, 3.9, 4.12) + arc(t, 4.9, 5.2)), 4.0 * b)}


def s_doze(t):
    """Bowed as it is, nobody can tell when it sleeps. Its head goes, by thirds; its arms hang longer; one knee lets go and it is back, with a rattle, and
    lifts its feet, one and the other, as if it had walked."""
    p = {}
    d = 0.35 * sst(0.3, 1.4, t) + 0.35 * sst(1.8, 2.8, t) + 0.3 * sst(3.1, 3.8, t)
    k = d * (1 - sst(3.85, 4.05, t))
    j = snap(t, 3.88, 0.14, 0.25) * (1 - sst(4.3, 5.0, t))
    knee = sst(3.5, 3.85, t) * (1 - sst(3.87, 4.02, t))
    tread = swing(t, 1.4, 4.6, 4.6, 4.75, 5.3, 5.7)
    b = breath(t, 0.5, 1.9, draw=0.55, out=0.75)
    pos(p, "pelvis", 0.9 * tread, -2.0 * k - 1.6 * knee, 0)
    rot(p, "torso", 7 * k - 6 * j, 0, 5 * knee + 1.5 * tread)
    rot(p, "chest", 7 * k - 7 * j - 2 * b)
    rot(p, "neck", 9 * k - 5 * j)
    rot(p, "head", 17 * k - 11 * j, 18 * held(t, 4.1, 4.3, 4.5, 4.9), 8 * k)
    arms(p, 9 * k - 5 * j, -7 * k + 13 * j, 0, 0, 0, 5 * j)
    pos(p, "hod", 0, 0.9 * settle(t, 4.0, 1.0, 2.6, 4.0), 0)
    return chain(p, t, 3.9, 26)


def s_doze_feet(t):
    w = swing(t, 1.4, 4.6, 4.6, 4.75, 5.3, 5.7)
    return {0: (0, 2.2 * max(0.0, -w), 0), 1: (0, 2.2 * max(0.0, w), 0)}


def s_ache(t):
    """Where the hod sat. A hand goes over to that shoulder and works at it, and the shoulder goes round under it; then the arm swings loose, once, twice,
    farther than there was ever room for."""
    p = {}
    k = held(t, 0.2, 0.85, 2.6, 3.1)
    kn = swing(t, 1.9, 1.0, 1.0, 1.2, 2.3, 2.6)
    a = TAU * 1.1 * (t - 1.0)
    r = window(t, 1.0, 1.4, 2.2, 2.6)
    sw_ = math.sin(TAU * 0.95 * (t - 2.95)) * window(t, 2.95, 3.2, 4.2, 5.2)
    rot(p, "torso", 0, 5 * k + 3 * sw_, -3 * k)
    rot(p, "chest", 3 * k, 8 * k + 6 * sw_, -5 * k)
    rot(p, "neck", 4 * k, -5 * k, 8 * k)
    rot(p, "head", 6 * k + 2 * kn, -12 * k, 16 * k)
    rot(p, "upper_arm_right", -62 * k + 4 * kn, 0, -14 * k)
    rot(p, "forearm_right", -96 * k - 6 * kn, -72 * k, 0)
    rot(p, "hand_right", 20 * kn)
    rot(p, "upper_arm_left", 7 * r * math.sin(a) - 48 * sw_, 0, -6 * r + 7 * r * math.cos(a) - 5 * abs(sw_))
    rot(p, "forearm_left", -12 * max(0.0, sw_))
    pos(p, "upper_arm_left", 0, 0.8 * r * math.sin(a), 0.6 * r * math.cos(a))
    return p


def s_draught(t):
    """Wind. It lifts its face into it, by and by its arms come a little off its sides, and what is left of its cloth goes; it stands in it until it drops."""
    p = {}
    k = held(t, 0.3, 1.2, 3.9, 5.0)
    b = breath(t, 0.9, draw=1.3, hold=0.5, out=1.6)
    g = window(t, 0.2, 0.9, 3.8, 4.6)
    f = math.sin(TAU * 1.9 * t) + 0.6 * math.sin(TAU * 3.1 * t + 1)
    pos(p, "pelvis", 0, 0.2 * k, -0.9 * k)
    rot(p, "torso", -3 * k)
    rot(p, "chest", -6 * k - 5 * b, 5 * k)
    rot(p, "neck", -7 * k)
    rot(p, "head", -12 * k, 13 * k - 20 * held(t, 2.2, 2.9, 3.6, 4.4), 6 * k)
    rot(p, "jaw", 6 * b)
    for s, sg in SIDES:
        rot(p, "upper_arm_" + s, 14 * k + 1.0 * f * g, 0, -sg * (15 * k + 2 * f * g))
        rot(p, "hand_" + s, -16 * k, 30 * sg * k)
    rot(p, "rag_front", 9 * g + 5 * f * g)
    rot(p, "rag_back", 26 * g + 8 * f * g)
    return p


def free_palms(t):
    """Free, and here is another. It holds up a hand, flat, to see what the other will do; the other hand; both, wide; and then, because that went well, it
    leans in and puts them where the other has his. (The other does all of it too, a moment later.)"""
    p = {}
    a = held(t, 0.15, 0.6, 1.2, 1.55)
    b = held(t, 1.3, 1.7, 2.2, 2.5)
    w = held(t, 2.4, 2.95, 3.3, 3.7)
    k = held(t, 3.3, 3.85, 4.7, 5.4)
    tilt = held(t, 0.6, 0.85, 1.1, 1.4) - held(t, 1.75, 2.0, 2.2, 2.5)
    bow = held(t, 4.0, 4.4, 4.7, 5.2)
    pos(p, "pelvis", 0.7 * (b - a), -0.8 * k, -2.0 * k)
    rot(p, "torso", -3 * w + 6 * k)
    rot(p, "chest", -7 * w + 3 * k, 8 * (a - b))
    rot(p, "neck", 5 * bow)
    rot(p, "head", -5 * w + 16 * bow, 0, 15 * tilt)
    for n, sg, v in (("right", -1, a), ("left", 1, b)):
        rot(p, "upper_arm_" + n, -78 * v - 40 * w - 84 * k, 0, sg * (4 * v - 58 * w + 6 * k))
        rot(p, "forearm_" + n, -36 * v - 34 * w - 12 * k, 0, 0)
        rot(p, "hand_" + n, -52 * (v + 0.7 * w + 0.9 * k))
    return p


def inspected(t):
    """In irons, and the one that keeps this floor has stopped before it. It stops breathing. Its hod is hauled straight on its back, and it with it; it is
    looked at a while longer. It goes on standing like that a good while after there is any need."""
    p = {}
    k = snap(t, 0.15, 0.16, 0.12) * (1 - sst(5.2, 6.0, t))
    pull = snap(t, 2.3, 0.1, 0.2) * (1 - sst(2.6, 3.1, t)) - 0.7 * snap(t, 3.0, 0.1, 0.2) * (1 - sst(3.25, 3.7, t))
    sh = buzz(t, 8, 0.6, 1.1, 4.4, 5.2)
    out = arc(t, 5.2, 6.1)
    pos(p, "pelvis", 1.8 * pull, 0.5 * k - 0.7 * abs(pull) - 1.0 * out, 0.8 * k)
    rot(p, "torso", -7 * k + 6 * out, 0, -5 * pull)
    rot(p, "chest", -9 * k + 6 * out, 5 * pull, -6 * pull + 0.5 * sh)
    rot(p, "neck", 4 * k + 4 * out)
    rot(p, "head", 26 * k + 6 * out, 0, 7 * pull + 0.8 * sh)
    arms(p, -9 * k, -14 * k + 0.6 * sh, 0, 0, 0, -5 * k)
    pos(p, "hod", 1.2 * pull, 0.6 * abs(pull), 0)
    rot(p, "hod", 0, 0, -8 * pull)
    return chain(p, t, 2.32, 22)


def s_idle(k, L=6.0):
    """k 1: in irons, 0: free. In irons it breathes as one does under a load: in, and at once out; free, all the way in, and it stays there a little.
    Its weight goes over to one foot, stays, and comes back."""
    def f(t):
        p = {}
        if k:
            b = breath(t, 0.05, 1.95, 3.95, draw=0.75, hold=0.04, out=0.95)
            late = breath(t - 0.2, 0.05, 1.95, draw=0.75, hold=0.04, out=0.95) + breath(t - 0.15, 3.95, draw=0.75, hold=0.04, out=0.95)
        else:
            b = breath(t, 0.1, 3.0, draw=1.1, hold=0.35, out=1.15)
            late = breath(t - 0.22, 0.1, 3.0, draw=1.1, hold=0.35, out=1.15)
        side = held(t, 0.6, 1.4, 2.7, 3.5) - 0.8 * held(t, 3.3, 4.1, 4.9, 5.8)
        slow = held(t, 0.85, 1.8, 3.0, 3.9) - 0.8 * held(t, 3.6, 4.5, 5.1, 5.95)
        look = held(t, 1.2, 1.6, 2.6, 3.1) - held(t, 3.9, 4.3, 5.1, 5.6)
        pos(p, "pelvis", 1.3 * side, -0.25 * abs(side) - 0.2 * b * k, 0)
        rot(p, "torso", 0, 0, 2.2 * side)
        rot(p, "chest", (-3.6 - 0.6 * (1 - k)) * b, 3 * slow, -3.2 * slow)
        rot(p, "neck", 1.6 * late)
        rot(p, "head", 1.4 * late + 2 * k * abs(look), (8 + 5 * (1 - k)) * look, 3 * slow)
        for s, sg in SIDES:
            rot(p, "upper_arm_" + s, 2.0 * late - 2.5 * slow * sg, 0, -2.6 * b * sg)
            rot(p, "forearm_" + s, -2.2 * late)
        pos(p, "hod", 0, 0.25 * late, 0)
        rot(p, "chain_1", 3 * b, 0, 3.4 * swing(t, 0.75, 0.8, 0.8, 1.6, 4.6, 5.9))
        rot(p, "chain_2", 0, 0, 3.6 * swing(t, 0.75, 1.0, 1.0, 1.8, 4.6, 5.9))
        rot(p, "rag_front", 1.8 * late, 0, 1.6 * slow)
        rot(p, "rag_back", -1.8 * late, 0, 1.6 * slow)
        return p
    return f


def stilled():
    k, f = Steps("stilled", "idle", legs=two_legs()), Steps("stilled", "free_idle", legs=two_legs())
    k.hands = f.hands = ("left", "right")
    write("stilled", {
        "chain_ease": k.once(6.3, chain_ease), "pane_look": k.once(6.4, pane_look), "brink_lean": k.once(5.8, brink_lean, feet=brink_lean_feet),
        "wall_rest": k.once(6.3, wall_rest), "inspected": k.once(6.3, inspected),
        "free_sift": f.once(6.5, free_sift), "free_blink_hop": f.once(6.3, free_blink_hop, turn=free_blink_hop_turn, fps=36),
        "free_brink": f.once(8.3, free_brink, turn=free_brink_turn), "free_heft": f.once(6.0, free_heft, feet=free_heft_feet),
        "free_palms": f.once(5.5, free_palms),
        "idle_doze": k.once(5.8, s_doze, feet=s_doze_feet, fps=24), "free_ache": f.once(5.3, s_ache, fps=24), "free_draught": f.once(5.2, s_draught, fps=24),
        "idle": loop(k, 6.0, s_idle(1), fps=16), "free_idle": loop(f, 6.0, s_idle(0), fps=16)})


# ================================================================ the Wick
def lamp_rest(t):
    """In irons. That arm has held the lamp out since anybody can say. It looks; it lets itself down until the lamp stands on the ground by itself, and
    the pole weighs nothing. The other hand goes up and down the arm. Then it has heard something, and the lamp is up, higher than it need be."""
    p = {}
    look = held(t, 0.05, 0.35, 0.5, 0.75) - held(t, 0.6, 0.9, 1.05, 1.4)
    k = (0.6 * sst(1.1, 1.7, t) + 0.4 * sst(1.75, 2.15, t)) * (1 - sst(4.75, 4.95, t))
    rub = held(t, 2.3, 2.75, 4.2, 4.72)
    r = swing(t, 1.1, 2.75, 2.75, 2.9, 4.1, 4.3)
    ease = held(t, 2.1, 2.5, 4.6, 4.75)
    up = snap(t, 4.78, 0.16, 0.25) * (1 - sst(5.2, 5.9, t))
    ear = held(t, 4.72, 4.86, 5.2, 5.6)
    b = breath(t, 2.3, 3.4, draw=0.4, out=0.6)
    pos(p, "pelvis", 0, -5.2 * k + 0.5 * up, 2.2 * k - 0.6 * up)
    rot(p, "spine", 15 * k - 5 * up, 8 * look)
    rot(p, "chest", 14 * k - 6 * up - 2 * b, 10 * look, -5 * ease)
    rot(p, "neck", 2 * k, 12 * look)
    rot(p, "head", 3 * k + 9 * rub - 5 * ear, 30 * look - 14 * rub - 30 * ear, 6 * look - 11 * rub)
    rot(p, "upper_arm_right", -30 * k + 7 * ease - 13 * up, 0, 3 * k)
    rot(p, "forearm_right", -26 * k - 7 * ease)
    rot(p, "upper_arm_left", -48 * rub + 5 * r, 0, 18 * rub)
    rot(p, "forearm_left", -46 * rub - 11 * r, 46 * rub, 0)
    lids(p, 0.7 * held(t, 2.8, 3.2, 4.1, 4.5))
    flame(p, -0.4 * k + 0.3 * b + 0.7 * up)
    pos(p, "cap", 0, 0.6 * arc(t, 4.82, 5.02), 0)
    return lamp(p, 16 * up, 26 * settle(t, 4.85, 1.0, 1.5, 1.7), 9 * settle(t, 4.85, 1.0, 1.2, 1.7))


def lamp_lower(t):
    """In irons, at an edge. It lets the lamp down over it on the end of its arm, and leans out after it, to see how far down there is a down. It swings
    it a little: nothing comes into the light, on that side; nor on this. Something did. It has the lamp up against its bars and has stepped back."""
    p = {}
    k = (0.55 * sst(0.3, 1.0, t) + 0.45 * sst(1.2, 1.9, t)) * (1 - sst(4.35, 4.52, t))
    s = swing(t, 0.5, 1.9, 1.9, 2.4, 3.6, 4.1)
    gaze = held(t, 0.5, 1.0, 4.2, 4.4)
    fright = snap(t, 4.36, 0.14, 0.3) * (1 - sst(4.9, 5.6, t))
    sh = buzz(t, 9, 4.45, 4.55, 4.9, 5.2)
    pos(p, "pelvis", 0, -3.6 * k - 1.6 * fright, -1.0 * k + 3.0 * fright)
    rot(p, "spine", 18 * k - 6 * fright, 6 * s)
    rot(p, "chest", 17 * k - 4 * fright, 5 * s, 0.8 * sh)
    rot(p, "neck", 8 * k)
    rot(p, "head", 18 * gaze - 6 * fright, 9 * s, 12 * s)
    rot(p, "upper_arm_right", -42 * k + 18 * fright, 0, -8 * s)
    rot(p, "forearm_right", 6 * k - 40 * fright)
    rot(p, "upper_arm_left", 32 * k - 34 * fright, 0, -22 * k + 12 * fright)
    rot(p, "forearm_left", -20 * k - 62 * fright, 50 * fright, 0)
    lids(p, held(t, 4.36, 4.42, 4.5, 4.7) + 0.35 * gaze)
    flame(p, 0.5 * k - 0.9 * fright)
    return lamp(p, -34 * k + 16 * fright, 10 * settle(t, 1.95, 1.0, 0.9, 1.0) + 34 * settle(t, 4.45, 1.0, 1.4, 1.5), 22 * s)


def lamp_lower_feet(t):
    b = sst(4.42, 4.62, t) * (1 - sst(5.3, 5.6, t))
    return {1: (0, 2.2 * (arc(t, 4.42, 4.62) + arc(t, 5.3, 5.6)), 3.5 * b)}


def wall_light(t):
    """In irons, before a wall. The light on it is its own. It moves the lamp, and that goes along; up, and it goes up. Its head goes after it, all of it does,
    round, and round once more, wider; and it stands there and has forgotten what it is for, until it remembers, and holds the lamp straight."""
    p = {}
    k = held(t, 0.2, 0.9, 4.6, 5.5)
    a = TAU * (0.5 * sst(1.0, 2.0, t) + 0.5 * sst(1.7, 2.5, t) + 0.5 * sst(2.4, 3.3, t) + 0.5 * sst(3.0, 4.1, t))
    r = (0.6 + 0.4 * sst(2.2, 2.8, t)) * held(t, 0.95, 1.4, 3.8, 4.3)
    x, y = r * math.sin(a), r * (1 - math.cos(a)) / 2
    lx, ly = r * math.sin(a - 0.45), r * (1 - math.cos(a - 0.45)) / 2
    stop = held(t, 4.35, 4.5, 4.75, 5.1)
    pos(p, "pelvis", 0.9 * lx, -1.2 * k + 1.2 * ly, -1.0 * k)
    rot(p, "spine", 3 * k - 3 * ly, 8 * lx)
    rot(p, "chest", 3 * k - 5 * ly, 9 * lx)
    rot(p, "neck", -4 * k - 5 * ly, 8 * lx)
    rot(p, "head", 4 * k - 20 * ly + 9 * stop, 20 * lx, 7 * k + 7 * lx)
    rot(p, "upper_arm_right", -16 * k - 26 * y, -20 * x, 9 * x)
    rot(p, "forearm_right", -8 * k - 14 * y)
    rot(p, "upper_arm_left", -8 * k, 0, -9 * k)
    rot(p, "hand_left", -16 * k)
    lids(p, window(t, 4.4, 4.5, 4.54, 4.7))
    flame(p, 0.7 * k + 0.35 * y)
    return lamp(p, 13 * k + 14 * y, 8 * settle(t, 4.5, 1.0, 1.3, 1.5), -14 * r * math.cos(a) * k)


def free_poke(t):
    """Free, before something that grows. It goes down to it and holds the light close: what do they call you. One long finger goes out, slowly, and touches;
    it has moved, and the Wick has gone back a step with its lamp up. Nothing comes of it. So it touches it again, and leaves its hand there."""
    p = {}
    k = held(t, 0.2, 0.95, 5.2, 6.1)
    one = sst(1.2, 1.95, t) * (1 - sst(1.97, 2.08, t))
    start = snap(t, 1.98, 0.13, 0.25) * (1 - sst(2.6, 3.2, t))
    two = sst(3.2, 4.1, t) * (1 - sst(5.0, 5.7, t))
    pat = swing(t, 1.0, 4.2, 4.2, 4.4, 4.8, 5.1)
    tilt = held(t, 2.7, 3.1, 3.4, 3.8) + held(t, 4.2, 4.5, 5.0, 5.5)
    reach = one + two
    pos(p, "pelvis", 0, -4.6 * k + 1.8 * start, 0.8 * k - 1.0 * reach + 3.2 * start)
    rot(p, "spine", 19 * k - 13 * start + 3 * reach, -5 * reach)
    rot(p, "chest", 15 * k - 12 * start + 3 * reach, -7 * reach)
    rot(p, "neck", 4 * k - 4 * start)
    rot(p, "head", -4 * k - 4 * start + 5 * two, 0, 17 * tilt)
    rot(p, "upper_arm_left", -66 * reach - 44 * start + 10 * k, 0, 6 * reach - 22 * start)
    rot(p, "forearm_left", -16 * reach - 52 * start + 5 * pat, 0, 0)
    rot(p, "hand_left", -12 * reach + 15 * pat - 20 * start)
    rot(p, "upper_arm_right", -20 * k - 20 * start, 0, 14 * k)
    lids(p, held(t, 1.98, 2.04, 2.15, 2.3) + 0.4 * held(t, 4.2, 4.6, 5.0, 5.4))
    pos(p, "cap", 0, 0.8 * arc(t, 2.02, 2.24), 0)
    flame(p, 0.4 * k + 0.6 * start + 0.3 * two)
    return lamp(p, -2 * k + 22 * start, 26 * settle(t, 2.08, 1.0, 1.4, 1.5), 8 * settle(t, 2.1, 1.0, 1.2, 1.5))


def free_poke_feet(t):
    b = sst(2.0, 2.2, t) * (1 - sst(3.0, 3.35, t))
    return {0: (0, 2.0 * (arc(t, 2.0, 2.2) + arc(t, 3.0, 3.35)), 4.5 * b)}


def free_lure(t):
    """Free, at an edge. It dangles its light over it as far out as it goes, and jigs it, twice, and waits; jigs it. It leans over to see who is coming.
    No one is. It holds quite still, in case it was the noise. Then it draws the lamp up and looks at that, underneath, and at the dark again."""
    p = {}
    wind = held(t, 0.1, 0.45, 0.5, 0.75)
    k = sst(0.5, 1.0, t) * (1 - sst(4.6, 5.3, t))
    jig = pulse(t, 1.35, 1.65, 2.55, wide=0.13)
    late = pulse(t, 1.42, 1.72, 2.62, wide=0.15)
    lean = held(t, 2.8, 3.4, 4.3, 4.8)
    see = held(t, 4.9, 5.35, 5.8, 6.3)
    pos(p, "pelvis", 0, -2.0 * wind - 2.0 * k - 2.0 * lean + 0.8 * jig, 1.6 * wind - 1.0 * k - 1.0 * lean)
    rot(p, "spine", -4 * wind + 9 * k + 14 * lean + 6 * see, 9 * wind - 9 * k)
    rot(p, "chest", -4 * wind + 7 * k + 13 * lean + 5 * see, 11 * wind - 12 * k)
    rot(p, "neck", 3 * k + 6 * lean, 6 * k)
    rot(p, "head", 13 * k + 10 * lean + 5 * jig - 14 * see, 8 * k - 14 * see, 13 * held(t, 1.8, 2.1, 2.4, 2.7) - 14 * lean + 9 * see)
    rot(p, "upper_arm_right", 18 * wind - 62 * k - 15 * jig - 34 * see, 0, 2 * k)
    rot(p, "forearm_right", -14 * wind + 18 * k - 34 * see, -16 * see)
    rot(p, "upper_arm_left", 24 * k + 12 * lean, 0, -26 * k)
    rot(p, "forearm_left", -22 * k)
    lids(p, window(t, 3.7, 3.78, 3.82, 3.95) + window(t, 5.5, 5.58, 5.6, 5.72))
    flame(p, 0.5 * k + 0.5 * late)
    return lamp(p, -8 * k + 13 * jig - 10 * lean + 14 * see, 18 * settle(t, 1.0, 1.0, 1.1, 1.3) + 20 * settle(t, 2.68, 1.0, 1.1, 1.0), 9 * settle(t, 1.75, 1.0, 1.0, 1.2))


def free_swing(t):
    """Free. The lamp swings when it moves its arm. It moves its arm. Further; and further; it goes with it by now, from one foot to the other; and the lamp
    takes the last one for itself, over its head almost, and the Wick after it. It gets its feet under it, and waits for the lamp to be done."""
    p = {}
    w = 0.25 * sst(0.2, 0.7, t) + 0.35 * sst(0.9, 1.7, t) + 0.4 * sst(1.9, 2.6, t)
    w *= 1 - sst(2.95, 3.3, t)
    a = TAU * 0.92 * (t - 0.2)
    s, late = w * math.sin(a), w * math.sin(a - 0.7)
    off = snap(t, 3.0, 0.3, 0.12) * (1 - sst(3.7, 4.3, t))
    wait = held(t, 3.9, 4.2, 4.7, 5.2)
    pos(p, "pelvis", 1.8 * late - 2.4 * off, -1.0 * w - 1.4 * abs(s) - 1.8 * off, 0.8 * s + 1.0 * off)
    rot(p, "spine", 4 * w + 7 * s - 8 * off, -7 * s, 4 * late - 8 * off)
    rot(p, "chest", 6 * s - 8 * off, -10 * s, 3 * late - 9 * off)
    rot(p, "neck", 0, 5 * s)
    rot(p, "head", 5 * w - 12 * s - 12 * off + 14 * wait, 8 * s - 12 * wait, -6 * late + 14 * off)
    rot(p, "upper_arm_right", 46 * s - 104 * off, 0, 6 * w + 16 * off)
    rot(p, "forearm_right", 8 * late - 10 * off)
    rot(p, "upper_arm_left", -30 * s + 30 * off, 0, -12 * w - 52 * off)
    rot(p, "forearm_left", -12 * w - 14 * off)
    lids(p, held(t, 3.05, 3.15, 3.3, 3.5))
    pos(p, "cap", 0.5 * off, 1.2 * arc(t, 3.05, 3.45), 0)
    rot(p, "cap", 0, 0, -9 * off)
    flame(p, 0.4 * abs(s) + 0.9 * off)
    q = lamp(p, 0, 34 * late + 46 * settle(t, 3.3, 1.0, 1.05, 0.9), 12 * settle(t, 3.4, 1.0, 0.95, 1.0))
    rot(q, "pole", 0.45 * (46 * s - 104 * off))
    return q


def free_swing_feet(t):
    w = 0.7 * sst(1.6, 2.2, t) * (1 - sst(2.8, 3.0, t))
    s = math.sin(TAU * 0.92 * (t - 0.2) - 0.7)
    st = sst(3.12, 3.34, t) * (1 - sst(4.2, 4.5, t))
    return {0: (0, 2.0 * max(0.0, -s) * w, 0), 1: (-4.0 * st, 2.0 * max(0.0, s) * w + 2.6 * (arc(t, 3.12, 3.34) + arc(t, 4.2, 4.5)), 1.5 * st)}


def free_lookout(t):
    """Free, on the highest thing about. It puts the lamp up as high as it has arm, and stands on its toes behind it, a hand on its hat, and looks
    how far that goes; round, slowly, from one end of it all to the other. Then it lets the arm sink, and goes on looking without."""
    p = {}
    dip = arc(t, 0.05, 0.6)
    k = sst(0.45, 1.05, t) * (1 - sst(3.6, 4.4, t))
    toes = sst(0.9, 1.3, t) * (1 - sst(2.9, 3.1, t))
    w = -held(t, 1.0, 1.4, 1.8, 2.5) + held(t, 1.9, 2.7, 3.2, 3.9) + 0.5 * held(t, 3.9, 4.3, 4.6, 5.1)
    wob = swing(t, 1.7, 1.2, 1.2, 1.5, 2.6, 3.0)
    pos(p, "pelvis", 0.5 * wob, -2.6 * dip + 0.5 * k, 0.5 * k)
    pos(p, "root", 0, 1.3 * toes, 0)
    rot(p, "spine", 8 * dip - 4 * k, 9 * w, 1.6 * wob)
    rot(p, "chest", 7 * dip - 9 * k, 12 * w)
    rot(p, "neck", -3 * k, 10 * w)
    rot(p, "head", 4 * dip - 5 * k, 23 * w, -4 * w)
    rot(p, "upper_arm_right", 14 * dip - 122 * k, 0, 4 * k)
    rot(p, "forearm_right", 6 * k)
    rot(p, "upper_arm_left", 12 * dip - 152 * k, 0, -20 * k)
    rot(p, "forearm_left", -36 * k, 0, 26 * k)
    lids(p, 0.3 * k + window(t, 2.5, 2.58, 2.61, 2.74))
    flame(p, 1.0 * k)
    return lamp(p, 16 * k, 20 * settle(t, 1.0, 1.0, 1.1, 1.2) + 14 * settle(t, 4.3, 1.0, 1.2, 1.4), 7 * w)


def free_peer_in(t):
    """Free, by one of the big ones, free too. What has it got in its baskets? It holds the lamp to one, up on its toes, and looks in, hand on the rim, half of it
    in there; and is shoved, gently, from the side, by a head as big as itself. It rights itself, and its hat."""
    p = {}
    k = held(t, 0.15, 0.8, 2.3, 2.42)
    deep = held(t, 0.9, 1.5, 2.2, 2.36)
    hit = snap(t, 2.34, 0.14, 0.2) * (1 - sst(2.9, 3.5, t))
    askew = sst(2.38, 2.46, t) * (1 - sst(3.75, 4.0, t))
    hand = held(t, 3.2, 3.6, 3.95, 4.4)
    pos(p, "pelvis", -4.0 * hit, -0.6 * k - 2.2 * hit, -1.0 * k - 1.2 * deep + 1.6 * hit)
    rot(p, "spine", 9 * k + 7 * deep - 7 * hit, 0, 13 * hit)
    rot(p, "chest", 6 * k + 7 * deep - 7 * hit, 9 * hit, 11 * hit)
    rot(p, "neck", 4 * k)
    rot(p, "head", 6 * k + 9 * deep + 4 * hit - 5 * hand, 15 * swing(t, 0.9, 1.4, 1.4, 1.6, 2.0, 2.3) + 30 * hit, -12 * hit + 6 * hand)
    rot(p, "upper_arm_left", -54 * k - 24 * hit - 156 * hand, 0, 2 * k - 48 * hit - 24 * hand)
    rot(p, "forearm_left", -24 * k - 22 * hit - 34 * hand, 0, 22 * hand)
    rot(p, "hand_left", -20 * k)
    rot(p, "upper_arm_right", -46 * k - 34 * hit, 0, 20 * k + 26 * hit)
    lids(p, held(t, 2.34, 2.4, 2.55, 2.75))
    pos(p, "cap", 0, 1.3 * arc(t, 2.36, 2.62), 0)
    rot(p, "cap", 5 * askew, 0, -14 * askew)
    flame(p, 0.6 * k + 0.6 * hit)
    return lamp(p, 9 * k, 32 * settle(t, 2.4, 1.0, 1.3, 1.4), 20 * settle(t, 2.4, 1.0, 1.1, 1.4))


def free_peer_in_feet(t):
    st = sst(2.42, 2.62, t) * (1 - sst(3.5, 3.8, t))
    return {1: (-5.0 * st, 2.4 * (arc(t, 2.42, 2.62) + arc(t, 3.5, 3.8)), 0)}


def w_count(t):
    """In its bars there are as many as yesterday. It goes along them with a finger, one, two, three, four; starts over at the third."""
    p = {}
    k = held(t, 0.2, 0.8, 4.0, 4.7)
    stops = ((0.9, 0), (1.35, 1), (1.8, 2), (2.45, 1.2), (2.9, 2), (3.35, 3))
    x = 0.0
    for (a, v), (_, u) in zip(stops[1:], stops[:-1]):
        x += (v - u) * sst(a - 0.14, a, t)
    tap = pulse(t, *[a + 0.05 for a, _ in stops], wide=0.09)
    doubt = held(t, 1.95, 2.15, 2.3, 2.5)
    rot(p, "spine", 7 * k)
    rot(p, "chest", 5 * k, 5 * k)
    rot(p, "neck", 9 * k)
    rot(p, "head", 21 * k + 3 * tap - 8 * doubt, (9 - 7 * x) * k, 5 * k + 12 * doubt)
    rot(p, "upper_arm_left", (-24 - 2.0 * x) * k, 0, (10 + 1.5 * x) * k)
    rot(p, "forearm_left", (-66 + 5 * tap) * k, (40 + 9 * x) * k, 0)
    rot(p, "hand_left", -20 * k + 12 * tap)
    lids(p, 0.35 * k)
    flame(p, 0.18 * tap)
    return lamp(p, 0, 7 * settle(t, 0.8, 1.0, 1.3, 1.5), 0)


def w_draught(t):
    """A draught, and its flame lies over. It has both arms about its bars and its back to it before that is out; and looks down: there you are."""
    p = {}
    g = held(t, 0.3, 0.6, 1.5, 2.2)
    k = snap(t, 0.62, 0.22, 0.12) * (1 - sst(3.3, 4.1, t))
    look = held(t, 1.6, 2.0, 2.9, 3.4)
    sh = buzz(t, 8, 0.8, 1.0, 1.6, 2.0)
    pos(p, "pelvis", 0, -1.9 * k, 1.0 * k)
    rot(p, "spine", 9 * k, 15 * k, 0.8 * sh)
    rot(p, "chest", 11 * k, 17 * k)
    rot(p, "neck", 7 * k - 4 * look, -10 * k)
    rot(p, "head", 10 * k + 9 * look, -15 * k + 6 * look, 8 * k)
    rot(p, "upper_arm_left", -34 * k, 0, 12 * k)
    rot(p, "forearm_left", -66 * k, 58 * k, 0)
    rot(p, "upper_arm_right", 10 * k, 0, 6 * k)
    rot(p, "flame", 0, 0, -20 * g * (1 - 0.6 * k) + 3 * sh)
    rot(p, "flame_tip", 0, 0, -26 * g * (1 - 0.6 * k))
    rot(p, "rag_front", 0, 0, -12 * g)
    rot(p, "rag_back", 8 * g, 0, -14 * g)
    lids(p, 0.7 * held(t, 0.6, 0.75, 1.3, 1.7))
    flame(p, -0.7 * g + 0.6 * look)
    return lamp(p, 0, 9 * g * math.sin(TAU * 1.2 * t), -15 * g + 7 * settle(t, 2.0, 1.0, 1.1, 1.5))


def w_hat(t):
    """Free. It takes its hat between two fingers, lifts it, and lets it down again; further back. No. Where it was."""
    p = {}
    k = held(t, 0.15, 0.75, 3.6, 4.3)
    lift = held(t, 0.85, 1.1, 1.3, 1.5) + 0.7 * held(t, 2.4, 2.6, 2.9, 3.1)
    back = sst(1.2, 1.4, t) * (1 - sst(2.6, 2.85, t))
    think = held(t, 1.6, 1.9, 2.2, 2.45)
    rot(p, "chest", -3 * k, 0, -2 * k)
    rot(p, "neck", -4 * k)
    rot(p, "head", 4 * k - 7 * think, 14 * think, 7 * k - 15 * think)
    rot(p, "upper_arm_left", -156 * k - 5 * lift, 0, -22 * k)
    rot(p, "forearm_left", -34 * k + 5 * lift, 0, 26 * k)
    pos(p, "cap", 0, 1.8 * lift, 0.7 * back)
    rot(p, "cap", -13 * back - 4 * lift, 0, 3 * lift)
    lids(p, window(t, 1.72, 1.8, 1.83, 1.95) + window(t, 3.15, 3.23, 3.26, 3.4))
    flame(p, 0.25 * k)
    return lamp(p, 0, 8 * settle(t, 0.6, 1.0, 1.3, 1.5), 0)


def w_toes(t):
    """Free. It looks down past its cage, at the foot that had the iron on it; turns it out, turns it in; puts it down, lightly, as if it might ring."""
    p = {}
    k = held(t, 0.2, 0.8, 3.5, 4.3)
    pos(p, "pelvis", -1.3 * k, -0.5 * k, 0)
    rot(p, "spine", 10 * k, 0, -5 * k)
    rot(p, "chest", 8 * k, 0, -5 * k)
    rot(p, "neck", 8 * k)
    rot(p, "head", 21 * k, -9 * k, 11 * k + 12 * held(t, 3.0, 3.25, 3.5, 3.9))
    rot(p, "upper_arm_left", 8 * k, 0, -24 * k)
    rot(p, "forearm_left", -10 * k)
    lids(p, 0.4 * k)
    flame(p, 0.3 * k)
    return lamp(p, 0, 10 * settle(t, 0.7, 1.0, 1.2, 1.4), 6 * k)


def w_toes_feet(t):
    u = held(t, 0.7, 1.1, 2.9, 3.15)
    return {0: (1.4 * u, 2.6 * u, -3.4 * u)}


def w_toes_turn(p, t):
    w = held(t, 1.15, 1.45, 1.75, 2.0) - held(t, 1.85, 2.15, 2.5, 2.85)
    rot(p, "foot_left", 0, -34 * w, 9 * w)
    return p


def w_idle(k, L=6.0):
    """k 1: in irons, 0: free. Its breath fans its flame: as it is let go, the flame stands up. In irons it holds itself in; free, it looks about."""
    def f(t):
        p = {}
        b = breath(t, 0.1, 2.0, 4.0, draw=0.7, hold=0.05, out=1.0) if k else breath(t, 0.1, 3.0, draw=1.0, hold=0.3, out=1.2)
        late = breath(t - 0.18, 0.1, 2.0, 4.0, draw=0.7, hold=0.05, out=0.9) if k else breath(t - 0.2, 0.1, 3.0, draw=1.0, hold=0.3, out=1.2)
        side = held(t, 0.5, 1.2, 2.4, 3.2) - 0.7 * held(t, 3.4, 4.1, 4.8, 5.8)
        slow = held(t, 0.8, 1.6, 2.7, 3.6) - 0.7 * held(t, 3.7, 4.5, 5.0, 5.9)
        look = held(t, 1.3, 1.55, 2.5, 2.9) - held(t, 3.7, 4.0, 4.9, 5.3)
        fl = (0.3 * math.sin(TAU * t) + 0.22 * math.sin(TAU * 2.5 * t) + 0.15 * math.sin(TAU * 4.0 * t))
        pos(p, "pelvis", 1.0 * side, -0.3 * abs(side), 0)
        rot(p, "spine", -1.4 * b, 0, 2.2 * side)
        rot(p, "chest", -2.6 * b + 1.5 * k * abs(slow), 3 * slow, -3.0 * slow)
        rot(p, "neck", 1.3 * late, 3 * look)
        rot(p, "head", 1.2 * late + 2.5 * k * abs(look), (7 + 8 * (1 - k)) * look, 3.5 * slow + 3 * (1 - k) * look)
        rot(p, "upper_arm_left", 2.0 * late, 0, -2.6 * b)
        rot(p, "forearm_left", -2.6 * late)
        rot(p, "upper_arm_right", 1.2 * late, 0, 1.0 * b)
        lids(p, window(t, 1.22, 1.3, 1.33, 1.46) + window(t, 3.62, 3.7, 3.73, 3.86) + window(t, 5.3, 5.38, 5.41, 5.54))
        flame(p, 0.45 * (late - b) + 0.35 * fl)
        rot(p, "flame_tip", 0, 0, 7 * fl)
        rot(p, "rag_front", 1.2 * late, 0, 1.8 * slow)
        rot(p, "rag_back", -1.2 * late, 0, 1.8 * slow)
        return lamp(p, -0.8 * late, 2.6 * math.sin(TAU * t / 2.0) * window(t, 0, 1, 5, 6), 3.0 * swing(t, 0.6, 0.7, 0.7, 1.5, 4.8, 5.9))
    return f


class Lamps(Steps):
    """The Wick, that may set its lamp down: `rest(t)` of the way from where the pole points to where the lamp stands upright on the ground."""
    rest = None

    def turn_pole(self, p, t):
        w = self.rest(t)
        if w <= 0:
            return p
        lamp_ = corners(self.rig.bones["lamp_2"])
        pole, l1, l2 = (p[b]["rotation"] for b in ("pole", "lamp_1", "lamp_2"))
        was, hang_ = pole[0], l1[0]

        def low(a):
            pole[0], l1[0] = was + a, hang_ - a
            return float((self.mats(p)["lamp_2"] @ lamp_)[1].min())
        a, b = -60.0, 60.0
        for _ in range(12):
            m = (a + b) / 2
            a, b = (m, b) if low(m) > 0.05 else (a, m)
        low(w * a)
        return p


def wick():
    k, f = Steps("wick", "idle", legs=two_legs()), Steps("wick", "free_idle", legs=two_legs())
    k.hands = f.hands = ("left", "right")
    down = Lamps("wick", "idle", legs=two_legs())
    down.hands, down.rest = ("left", "right"), lambda t: held(t, 1.2, 2.1, 4.7, 4.85)
    write("wick", {
        "lamp_rest": down.once(6.0, lamp_rest, turn=down.turn_pole), "lamp_lower": k.once(5.7, lamp_lower, feet=lamp_lower_feet), "wall_light": k.once(5.6, wall_light),
        "free_poke": f.once(6.2, free_poke, feet=free_poke_feet), "free_lure": f.once(6.4, free_lure), "free_swing": f.once(5.3, free_swing, feet=free_swing_feet),
        "free_lookout": f.once(5.2, free_lookout), "free_peer_in": f.once(4.6, free_peer_in, feet=free_peer_in_feet),
        "idle_count": k.once(4.8, w_count, fps=24), "idle_draught": k.once(4.2, w_draught, fps=24),
        "free_hat": f.once(4.4, w_hat, fps=24), "free_toes": f.once(4.4, w_toes, feet=w_toes_feet, turn=w_toes_turn, fps=24),
        "idle": loop(k, 6.0, w_idle(1), fps=16), "free_idle": loop(f, 6.0, w_idle(0), fps=16)})


# ================================================================ the Shellless Shulker
def whirl(c, bone, yaw, fps=40):
    """Gives `bone` the turn yaw(t) in a clip, as far round as it goes: at each half turn the number steps back by a whole one, within a thousandth of a second."""
    n, keys, off, was = int(round(c["animation_length"] * fps)), {}, 0.0, 0.0
    for i in range(n + 1):
        t = c["animation_length"] * i / n
        a = yaw(t) + off
        if abs(a) > 180:
            d = -360.0 if a > 0 else 360.0
            keys["%.4f" % (t - 0.0005)] = {"vector": [0, round(a, 3), 0]}
            off, a = off + d, a + d
        keys["%.4f" % t if i else "0.0"] = {"vector": [0, round(a, 3), 0]}
    c["bones"].setdefault(bone, {})["rotation"] = keys
    return c


def pot_try(t):
    """Something hollow. It smells round the foot of it; gets its front feet on the rim, and looks in, and is in, as far as it goes, which is the head: its hind end
    stands in the air and kicks. It is a very good shell. It doesn't come off. It heaves, and heaves, and sits on the ground without it."""
    p = {}
    sniff = held(t, 0.05, 0.35, 0.6, 0.85)
    wag = swing(t, 3.2, 0.1, 0.1, 0.3, 0.6, 0.8)
    up = snap(t, 0.95, 0.24, 0.15) * (1 - sst(4.55, 4.62, t))
    peer = held(t, 1.25, 1.5, 1.75, 1.95)
    dive = sst(1.9, 2.15, t) * (1 - sst(4.52, 4.6, t))
    kick = math.sin(TAU * 3.6 * t) * (window(t, 2.15, 2.3, 2.7, 2.9) + 1.2 * window(t, 3.35, 3.5, 4.35, 4.5))
    still = held(t, 2.8, 3.0, 3.2, 3.35)
    heave = arc(t, 3.45, 3.75) + arc(t, 3.8, 4.1) + 1.3 * arc(t, 4.12, 4.55)
    air = arc(t, 4.54, 4.92)
    flop = snap(t, 4.9, 0.06, 0.25) * (1 - sst(5.7, 6.1, t))
    shake = swing(t, 5.0, 5.1, 5.1, 5.2, 5.4, 5.6)
    look = held(t, 5.5, 5.7, 5.95, 6.25)
    crouch = window(t, 0.72, 0.86, 0.9, 1.0)
    squash(p, -0.2 * crouch + 0.2 * up * (1 - dive) + 0.16 * heave - 0.3 * flop, 0.45)
    pos(p, "root", 0, 9.0 * up + 3.0 * dive + 5.0 * air, -5.0 * up - 3.0 * dive + 6.0 * air + 1.5 * flop)
    rot(p, "body", 6 * sniff - 24 * up * (1 - dive) + 30 * peer * (1 - dive) + 78 * dive - 16 * heave - 40 * air - 18 * flop, 7 * kick + 9 * shake + 12 * wag, 5 * kick)
    rot(p, "dome", -8 * sniff - 14 * peer - 9 * air + 10 * flop, 7 * shake, 0)
    rot(p, "tail", 22 * up - 24 * dive + 26 * air, 26 * kick + 22 * wag + 16 * shake, 0)
    face(p, 1 + 0.35 * peer + 0.4 * air - 0.6 * window(t, 4.9, 4.94, 5.05, 5.3) - 0.35 * look, 12 * peer + 14 * look, 0.4 * peer)

    def step(s, e, f):
        if e > 0:
            return (0, 1.2 * dive + 1.6 * dive * s * kick, 1.6 * dive - 1.4 * s * kick), 40 * dive + 34 * s * kick
        return (0.6 * s * flop, 1.6 * up * (1 - dive) + 0.8 * dive, -1.4 * up), -34 * up * (1 - dive) + 22 * dive
    return paws(p, step)


def wall_wedge(t):
    """A wall, and with that there is one side of a shell. It backs up against it, treading, till it can't back any further; pulls its feet in, claps its lid on: a shell.
    One eye. It is still all outside, in front. It pushes itself flatter to the stone; and gives that up too."""
    p = {}
    back = held(t, 0.2, 0.95, 4.6, 5.2)
    tread = math.sin(TAU * 3.4 * t) * (window(t, 0.2, 0.3, 0.85, 1.0) + 0.7 * window(t, 3.0, 3.1, 3.7, 3.85))
    box = sst(1.15, 1.27, t) * (1 - sst(4.15, 4.4, t))
    b = settle(t, 1.27, 1.0, 4.2, 6.0)
    peep = held(t, 1.95, 2.1, 2.75, 2.85)
    look = sst(2.2, 2.3, t) - 2 * sst(2.45, 2.55, t) + sst(2.7, 2.8, t)
    push = held(t, 2.95, 3.3, 3.75, 4.05)
    sad = held(t, 4.1, 4.4, 4.7, 5.3)
    squash(p, 0.14 * arc(t, 0.95, 1.2) - 0.2 * box - 0.08 * b - 0.1 * sad, 0.3)
    scl(p, "body", 1 + 0.08 * push, 1 + 0.12 * push, 1 - 0.16 * push)
    pos(p, "body", 0.4 * tread, -1.0 * box, 1.6 * back + 1.6 * push)
    rot(p, "body", -5 * back - 9 * push + 5 * sad, 6 * look * peep, 3 * tread)
    rot(p, "dome", -16 * arc(t, 0.95, 1.2) + 5 * box - 24 * peep + 8 * sad, 14 * look * peep + 24 * held(t, 4.45, 4.7, 4.9, 5.2), 0)
    rot(p, "tail", 40 * back, 14 * tread, 0)
    face(p, 1 - 0.95 * box * (1 - peep) + 0.3 * peep - 0.35 * sad, 10 * peep + 15 * sad, 0.4 * peep)
    return paws(p, lambda s, e, f: ((-0.9 * s * box, 0.9 * max(0.0, tread * s * e) * (1 - box) + 0.4 * box, 1.4 * back - 1.0 * e * box), 0))


def brink_ooze(t):
    """An edge. It goes flat and lets the front of itself over it, as one would pour something, and a bit more, and hangs there by its hind feet and looks at what is under
    the floor: no shell there either. There is more of it over than on. It claws, and slides, and claws; and is back, and small."""
    p = {}
    flat = held(t, 0.1, 0.6, 4.1, 4.5)
    k = (0.35 * sst(0.6, 1.1, t) + 0.35 * sst(1.35, 1.9, t) + 0.12 * sst(2.9, 3.0, t) + 0.14 * sst(3.3, 3.42, t)) * (1 - sst(3.65, 4.1, t))
    way = swing(t, 0.75, 1.9, 1.9, 2.1, 2.7, 2.95)
    claw = math.sin(TAU * 5.0 * t) * (window(t, 2.95, 3.05, 3.2, 3.3) + 1.3 * window(t, 3.4, 3.5, 3.95, 4.15))
    small = snap(t, 4.12, 0.12, 0.2) * (1 - sst(4.8, 5.4, t))
    sh = buzz(t, 9, 4.25, 4.35, 4.7, 5.0)
    scl(p, "body", 1 + 0.1 * flat - 0.08 * small + 0.02 * sh, 1 - 0.3 * flat - 0.22 * small, 1 + 0.2 * k)
    pos(p, "body", 0, -0.3 * k, -3.4 * k + 1.6 * small)
    rot(p, "body", 4 * flat + 19 * k + 3 * claw * 0.4 - 6 * small, 9 * way + 6 * claw, 3 * claw)
    rot(p, "dome", 13 * k - 7 * small, 17 * way, 10 * way)
    rot(p, "tail", -34 * k + 26 * small, 26 * claw + 12 * way, 0)
    face(p, 1 + 0.3 * k + 0.4 * window(t, 2.9, 3.0, 4.0, 4.2) - 0.5 * small, 8 * k + 14 * window(t, 2.9, 3.0, 4.6, 5.0), 0.4 * k)
    return paws(p, lambda s, e, f: ((0.7 * s * flat, -1.8 * k * (e < 0) + 0.7 * max(0.0, s * claw) * (e > 0), (-3.2 * k if e < 0 else -0.6 * k + 0.9 * s * claw)), 46 * k if e < 0 else -10 * k))


def dust_dig(t):
    """The ground, then. It digs, all four feet; and shovels what there is over its back, and goes down under it, tight, eyes shut: it can't be seen now. One eye.
    It can. It throws up more; lies flatter. It gets up and shakes off a shell that has come to nothing."""
    p = {}
    dig = math.sin(TAU * 4.4 * t) * (window(t, 0.35, 0.5, 1.2, 1.35) + 1.2 * window(t, 2.75, 2.9, 3.6, 3.75))
    w = window(t, 0.2, 0.4, 1.2, 1.4) + window(t, 2.65, 2.85, 3.6, 3.75)
    hide = held(t, 1.4, 1.6, 2.6, 2.7) + 1.25 * held(t, 3.75, 3.95, 4.5, 4.65)
    peep = held(t, 2.15, 2.3, 2.6, 2.7) + held(t, 4.25, 4.4, 4.5, 4.7)
    wr = swing(t, 2.6, 1.5, 1.5, 1.65, 1.95, 2.1) + swing(t, 2.6, 3.85, 3.85, 4.0, 4.15, 4.3)
    sk = math.sin(TAU * 6.5 * t) * window(t, 4.8, 4.9, 5.2, 5.4)
    lk = math.sin(TAU * 6.5 * t - 0.9) * window(t, 4.85, 4.95, 5.25, 5.45)
    squash(p, 0.06 * w - 0.36 * hide + 0.12 * window(t, 4.65, 4.8, 5.2, 5.5), 0.5)
    pos(p, "body", 0, 0, 0.5 * dig)
    rot(p, "body", 13 * w + 3 * dig, 6 * dig + 6 * wr + 9 * sk, 5 * wr + 15 * sk)
    rot(p, "dome", -6 * w + 5 * hide - 15 * peep, 12 * peep, 9 * lk)
    rot(p, "tail", 24 * w, 28 * dig + 30 * lk, 0)
    face(p, 1 - 0.4 * w - 0.95 * min(1.0, hide) * (1 - peep) - 0.5 * abs(sk), 6 * hide + 9 * peep, 0.3 * peep)
    return paws(p, lambda s, e, f: ((0.8 * s * hide, 1.2 * max(0.0, dig * s * e), 1.7 * dig * s * e), 30 * dig * s * e))


def tail_yaw(t):
    return 40 * sst(0.75, 0.95, t) + 320 * sst(1.0, 1.75, t) - 60 * sst(2.2, 2.4, t) - 300 * sst(2.45, 3.15, t)


def tail_chase(t):
    """There is something behind it. It looks: it has gone; there. It goes round after it, all the way round, and lands on its chin; the other way, then, quick;
    and has it. It holds on to that a while, and then it seems to be a tail."""
    p = {}
    look = held(t, 0.1, 0.3, 0.6, 0.95)
    r1, r2 = window(t, 0.8, 1.0, 1.65, 1.8), window(t, 2.25, 2.45, 3.05, 3.2)
    chin = snap(t, 1.76, 0.05, 0.25) * (1 - sst(1.95, 2.15, t))
    got = held(t, 3.15, 3.3, 3.95, 4.35)
    st = math.sin(TAU * 4.5 * t) * (r1 + r2)
    dz = swing(t, 1.6, 3.2, 3.2, 3.3, 3.7, 4.2)
    squash(p, 0.12 * (r1 + r2) - 0.3 * chin - 0.14 * got, 0.5)
    pos(p, "root", 0, 0.9 * abs(st), 0)
    rot(p, "body", 14 * chin, 26 * look + 24 * r1 - 24 * r2 - 34 * got, -11 * r1 + 11 * r2 + 5 * dz)
    rot(p, "dome", -9 * (r1 + r2) + 5 * chin, 28 * look + 18 * r1 - 18 * r2 - 24 * got, 0)
    rot(p, "tail", 8 * look, -50 * look + 48 * r1 - 48 * r2 + 66 * got + 9 * swing(t, 3.0, 0.1, 0.1, 0.2, 0.7, 0.9), 0)
    face(p, 1 + 0.3 * (look + r1 + r2) - 0.7 * chin - 0.45 * held(t, 3.6, 3.75, 3.9, 4.1), 8 * held(t, 3.6, 3.8, 4.1, 4.4), 0.3 * look)
    return paws(p, lambda s, e, f: ((0.5 * s * chin, 1.0 * max(0.0, st * s * e), 1.1 * st * s), 0))


def burrow_under(t):
    """Another one of it, sitting there; nearly a lid. It noses in under its side, treading, further; has its head under, and heaves; and is under it, as far as the eyes;
    and stays there, eyes shut. The other gets off. It lies there in the open, as before."""
    p = {}
    k = (0.5 * sst(0.2, 0.7, t) + 0.5 * sst(0.95, 1.5, t)) * (1 - sst(4.3, 4.9, t))
    tread = math.sin(TAU * 3.6 * t) * (window(t, 0.2, 0.3, 0.65, 0.8) + window(t, 0.95, 1.05, 1.5, 1.7))
    heave = arc(t, 1.55, 1.95)
    calm = held(t, 2.1, 2.4, 3.1, 3.2)
    b = breath(t, 2.1, 2.7, draw=0.25, out=0.3)
    pop = snap(t, 3.2, 0.1, 0.2) * (1 - sst(3.6, 4.1, t))
    look = held(t, 3.6, 3.8, 4.0, 4.4)
    squash(p, -0.32 * k + 0.24 * heave + 0.05 * b, 0.45)
    pos(p, "body", 0.4 * tread, 0, -4.6 * k)
    rot(p, "body", 8 * k - 9 * heave, 5 * tread, 4 * tread)
    rot(p, "dome", 5 * k - 8 * heave - 9 * pop, 26 * look, 0)
    rot(p, "tail", 0, 26 * tread + 9 * b, 0)
    face(p, 1 - 0.9 * calm + 0.4 * pop, 6 * k + 9 * look, 0.4 * pop)
    return paws(p, lambda s, e, f: ((0.5 * s * k, 0.9 * max(0.0, tread * s * e), -4.0 * k + 0.9 * tread * s * e), 0))


def hoisted(t):
    """Something is getting in under it. It looks at that, on one side; on the other; and goes up, tilted, and sits there on top with its feet hanging, since it is up; and is
    let down with a bump, and has slid off, and shakes itself."""
    p = {}
    look = held(t, 0.35, 0.55, 0.9, 1.1) - held(t, 0.95, 1.15, 1.4, 1.6)
    up = snap(t, 1.6, 0.26, 0.15) * (1 - sst(3.12, 3.26, t))
    wob = swing(t, 1.5, 1.7, 1.7, 1.9, 2.6, 3.0)
    hit = snap(t, 3.24, 0.06, 0.25) * (1 - sst(3.45, 3.8, t))
    sk = math.sin(TAU * 6.0 * t) * window(t, 3.95, 4.05, 4.35, 4.6)
    pos(p, "root", 0, 3.2 * up, 1.2 * up + 2.2 * sst(3.12, 3.26, t) * (1 - sst(4.4, 4.95, t)))
    squash(p, 0.12 * arc(t, 1.55, 1.9) - 0.08 * up - 0.34 * hit, 0.5)
    rot(p, "body", -13 * up + 5 * hit, 15 * look + 8 * sk, 12 * wob + 12 * sk)
    rot(p, "dome", 11 * abs(look) - 5 * up, 26 * look, 8 * wob)
    rot(p, "tail", 20 * up, 30 * sk + 16 * wob, 0)
    face(p, 1 + 0.25 * abs(look) + 0.35 * window(t, 1.6, 1.7, 2.0, 2.4) - 0.6 * hit - 0.4 * abs(sk), 8 * up, 0.3 * up)
    return paws(p, lambda s, e, f: ((0.6 * s * hit, -0.7 * up, 0.8 * e * up), 22 * e * up + 10 * wob * s))


def l_yawn(t):
    """It opens, right back to the hinge, and a little more; its feet spread, its tail goes stiff; shut, and it tastes that."""
    p = {}
    k = (0.5 * sst(0.2, 0.7, t) + 0.5 * sst(0.8, 1.3, t)) * (1 - sst(1.75, 1.95, t))
    sh = buzz(t, 8, 1.2, 1.35, 1.6, 1.75)
    smack = pulse(t, 2.15, 2.45, wide=0.11)
    squash(p, 0.2 * k - 0.12 * arc(t, 1.9, 2.15), 0.4)
    rot(p, "body", -11 * k, 0, 1.3 * sh)
    rot(p, "dome", -50 * k - 8 * smack, 0, 4 * k)
    rot(p, "tail", 30 * k + 3 * sh, 20 * held(t, 2.2, 2.4, 2.6, 2.9), 0)
    face(p, 1 - 0.85 * held(t, 0.6, 1.0, 1.9, 2.3) - 0.4 * smack, 4 * k)
    return paws(p, lambda s, e, f: ((0.8 * s * k, 0, 0.9 * e * k), -16 * k if e < 0 else 0))


def l_itch(t):
    """An itch where it has no skin to speak of. A hind foot goes at it, too fast to see; stops, to feel; goes at it again; it falls over the foot that was left."""
    p = {}
    k = held(t, 0.2, 0.45, 2.5, 2.62)
    s_ = math.sin(TAU * 7.5 * t) * (window(t, 0.5, 0.6, 1.1, 1.2) + window(t, 1.7, 1.8, 2.45, 2.55))
    good = held(t, 1.2, 1.35, 1.55, 1.7)
    fall = snap(t, 2.56, 0.12, 0.2) * (1 - sst(3.0, 3.5, t))
    squash(p, -0.08 * k - 0.16 * fall, 0.4)
    rot(p, "body", -5 * k, -12 * k, 15 * k + 2.4 * s_ - 28 * fall)
    rot(p, "dome", 2 * s_, -11 * k, 7 * k - 6 * fall)
    rot(p, "tail", 0, 30 * k + 11 * s_, 0)
    face(p, 1 - 0.6 * k * (1 - good) + 0.4 * fall, 5 * k + 9 * fall, 0.4 * fall)
    return paws(p, lambda s, e, f: ((0.6 * k, 2.8 * k + 1.0 * s_, -1.6 * k + 1.1 * s_), -50 * k + 22 * s_) if (s, e) == (1, 1) else ((0, 0.9 * fall * (s > 0), 0), 20 * fall * (s > 0)))


def l_sag(t):
    """Nobody is holding it together. By and by it runs out flat, over its own feet, eyes and all; notices; and draws itself up in one go, too tall."""
    p = {}
    k = (0.3 * sst(0.2, 0.9, t) + 0.35 * sst(1.2, 1.9, t) + 0.35 * sst(2.2, 2.9, t)) * (1 - sst(3.55, 3.68, t))
    pop = settle(t, 3.62, 1.0, 2.8, 3.4)
    lid = held(t, 0.8, 2.4, 3.2, 3.32)
    squash(p, -0.5 * k + 0.24 * max(0.0, pop) + 0.12 * min(0.0, pop), 0.6)
    rot(p, "body", 3 * k, 0, 4 * k)
    rot(p, "dome", 7 * k - 11 * max(0.0, pop), 0, 6 * k)
    rot(p, "tail", -22 * k + 20 * pop, 12 * k, 0)
    face(p, 1 - 0.7 * lid + 0.35 * max(0.0, pop), 9 * k, 0.4 * max(0.0, pop))
    return paws(p, lambda s, e, f: ((0.9 * s * k, 0, 0.7 * e * k), 0))


def l_idle(t):
    """It breathes with all of itself, quick and small, and now and then once large; its feet are never quite still, and its eyes are looking for something."""
    p = {}
    b = breath(t, 0.05, 0.95, 1.85, 4.3, 5.15, draw=0.3, hold=0.02, out=0.42) + 1.6 * breath(t, 2.8, draw=0.55, hold=0.12, out=0.65)
    late = breath(t - 0.1, 0.05, 0.95, 1.85, 4.3, draw=0.3, hold=0.02, out=0.42) + 1.6 * breath(t - 0.12, 2.8, draw=0.55, hold=0.12, out=0.65)
    look = held(t, 0.7, 0.85, 1.6, 1.8) - 0.8 * held(t, 1.95, 2.1, 2.5, 2.75) + 0.6 * held(t, 4.0, 4.15, 5.0, 5.3)
    side = held(t, 0.75, 1.0, 1.7, 2.1) - 0.7 * held(t, 4.0, 4.3, 5.1, 5.6)
    tap = pulse(t, 1.25, 1.42, wide=0.09)
    tw = swing(t, 2.4, 3.9, 3.9, 4.0, 4.4, 4.7) + swing(t, 2.4, 0.9, 0.9, 1.0, 1.2, 1.5)
    squash(p, 0.05 * b, 0.5)
    pos(p, "body", 0.3 * side, 0, 0)
    rot(p, "body", 0, 5 * look, 2.5 * side)
    rot(p, "dome", -2.4 * late, 9 * look, 2 * side)
    rot(p, "tail", 5 * late, 16 * tw - 6 * look, 0)
    face(p, 1 + 0.12 * abs(look) - sum(0.95 * window(t, a, a + 0.06, a + 0.08, a + 0.18) for a in (0.62, 1.86, 3.95, 5.35)), 3 * abs(look), 0.12 * late)
    return paws(p, lambda s, e, f: ((0, 0.8 * tap * (s * e < 0) * (e < 0), 0), -9 * tap * (s * e < 0) * (e < 0)))


def shellless():
    m = Soft()
    idle = m.act(6.0, l_idle, 24)
    idle["loop"] = True
    write("shellless_shulker", {
        "pot_try": m.act(6.4, pot_try), "wall_wedge": m.act(5.4, wall_wedge), "brink_ooze": m.act(5.6, brink_ooze), "dust_dig": m.act(5.7, dust_dig),
        "tail_chase": whirl(m.act(4.5, tail_chase), "root", tail_yaw), "burrow_under": m.act(5.1, burrow_under), "hoisted": m.act(5.1, hoisted),
        "idle_yawn": m.act(3.1, l_yawn, 30), "idle_itch": m.act(3.7, l_itch), "idle_sag": m.act(4.9, l_sag, 30), "idle": idle})


# ================================================================ the Shellward
def up_feet(p, k, step=0.0):
    """From sitting (0) to standing (1): the box off the floor, its feet out from under it."""
    pos(p, "body", 0, 4.9 * k, 0)
    for i, n in enumerate(sw.LEGS):
        p["_feet"][n] = dict(retract=1.0 - k, lat=0.3 * (1 - k), up=step * max(0.0, 1 if i % 2 else -1))
    return p


def rap(p, t, at, a=1.0):
    """The lid gives a knock at each of these moments."""
    k = sum(arc(t, x - 0.13, x) for x in at)
    rot(p, "lid", -15 * a * k, 0, 0)
    return k


KNOCKS = (0.8, 1.08, 2.25, 2.5, 2.75, 4.25)  # when its forefoot hits


def shell_knock(t):
    """Awake. It has put a forefoot up and knocks on its own front: one, two. It listens to it, all the way through. That corner; and it knocks there, and
    listens, and the lid goes up a crack, and it looks at the place. It will do. It knocks once more, to have it end well."""
    p = sw.shut(sw.stand({}))
    k = held(t, 0.15, 0.55, 4.5, 4.9)
    h = sum(math.exp(-((t - a) / 0.04) ** 2) for a in KNOCKS)
    draw = sum(window(t, a - 0.2, a - 0.08, a - 0.07, a) for a in KNOCKS)
    corner = held(t, 1.95, 2.15, 2.9, 3.1)
    ear = held(t, 1.2, 1.45, 1.8, 2.05) + held(t, 2.85, 3.05, 3.2, 3.4)
    peep = held(t, 3.2, 3.35, 3.9, 4.02)
    pos(p, "body", 1.1 * k, -0.7 * k - 0.4 * h, 0.9 * k)
    rot(p, "body", -5 * k + 1.8 * h, 5 * corner, 5 * k + 5 * ear)
    gape(p, 0.3 * peep, 22 * peep, 9 * peep, 1.0, 1.0)
    pos(p, "head", 0, 3.0 * peep, -1.4 * peep)
    rot(p, "head", 24 * peep, 0, 0)
    rot(p, "lid", -3.5 * h - 5 * max(0.0, settle(t, 4.02, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, 11 * settle(t, 0.84, 1.0, 1.8, 2.0) + 11 * settle(t, 2.3, 1.0, 1.8, 2.0), 7 * ear)
    p["_feet"]["fr"] = {}  # its forefoot: knocking()
    return p


def knocking(c, fps=40):
    """shell_knock's forefoot, turned joint by joint: so near the box the solver finds no way that it could keep from one moment to the next."""
    n = int(round(c["animation_length"] * fps))
    first = lambda k: k.get("vector") or k["post"]["vector"]
    rest = {b: list(first(list(c["bones"][b]["rotation"].values())[0])) for b in ("leg_fr", "shin_fr", "foot_fr")}
    out = {b: {} for b in rest}
    for i in range(n + 1):
        t = c["animation_length"] * i / n
        k = held(t, 0.15, 0.55, 4.5, 4.9)
        h = sum(math.exp(-((t - a) / 0.04) ** 2) for a in KNOCKS)
        draw = sum(window(t, a - 0.2, a - 0.08, a - 0.07, a) for a in KNOCKS)
        corner = held(t, 1.95, 2.15, 2.9, 3.1)
        for b, want in (("leg_fr", (-88 - 6 * draw, 0, -16 + 26 * corner)), ("shin_fr", (118 - 34 * draw + 14 * h, 0, 0)), ("foot_fr", (-46 + 10 * draw, 0, 0))):
            out[b]["%.4f" % t if i else "0.0"] = {"vector": [round(a + (w - a) * k, 3) for a, w in zip(rest[b], want)]}
    for b, keys in out.items():
        c["bones"][b]["rotation"] = keys
        c["bones"][b].pop("position", None)
    return c


def air_out(t):
    """Awake, and nobody about. The lid goes up; right up; and what is in there comes up after it as far as it goes, and turns its face into what air there is.
    Then it works the lid, like a bellows, three times, to have the old out; draws in; and shuts it down on the new, and the box sits down with it."""
    p = sw.shut(sw.stand({}))
    a = 0.22 * sst(0.2, 0.4, t) + 0.78 * sst(0.75, 1.25, t)
    flap = held(t, 3.15, 3.3, 3.42, 3.56) + held(t, 3.62, 3.76, 3.86, 4.0) + held(t, 4.06, 4.2, 4.28, 4.42)
    late = held(t, 3.22, 3.37, 3.49, 3.65) + held(t, 3.69, 3.83, 3.93, 4.09) + held(t, 4.13, 4.27, 4.35, 4.52)
    end = sst(4.95, 5.05, t)
    a = a * (1 - 0.55 * flap) * (1 - end)
    b = breath(t, 1.4, draw=0.7, hold=0.2, out=0.8) + breath(t, 4.45, draw=0.45, hold=0.1, out=0.3)
    way = held(t, 1.4, 1.75, 2.2, 2.6) - held(t, 2.2, 2.6, 2.9, 3.2)
    thud = settle(t, 5.04, 1.0, 3.6, 5.0)
    gape(p, 0.95 * a, 26 * way, 14 * way, 1 - 0.8 * held(t, 1.6, 1.8, 2.1, 2.3), 1.0)
    pos(p, "head", 0, (2.2 + 1.2 * b) * a, 0)
    rot(p, "head", -14 * b * a, 0, 0)
    scl(p, "soft", 1 + 0.05 * b, 1 + 0.09 * b, 1 + 0.05 * b)
    pos(p, "body", 0, 0.28 * b - 1.1 * late - 2.4 * end * (1 - sst(5.35, 5.8, t)) - 0.5 * max(0.0, thud), 0.6 * a)
    rot(p, "body", -5 * a + 5 * late + 2 * thud, 0, 1.5 * way)
    rot(p, "lid", -6 * max(0.0, settle(t, 5.05, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, 15 * settle(t, 1.2, 1.0, 1.5, 1.6) - 22 * late + 34 * settle(t, 5.04, 1.0, 1.7, 2.2) * (1 - sst(5.4, 5.95, t)))
    for n in sw.LEGS:
        p["_feet"][n] = dict(retract=0.3 * late + 0.5 * end * (1 - sst(5.35, 5.8, t)))
    return p


def box_yaw(t):
    return -26 * sst(0.7, 0.98, t) * (1 - sst(1.05, 1.15, t)) + 720 * (1 - (1 - min(1.0, max(0.0, (t - 1.05) / 2.1))) ** 2.2)


def spin_box(t):
    """Awake. It sits down on its smooth bottom, with its feet in; winds itself round; and lets go: a whole box, going round on the floor, chains out, slower and
    slower. It opens up a crack. All that is still going round. It gets up, over to one side, and over to the other, and stands wide."""
    p = sw.shut(sw.stand({}))
    sit = held(t, 0.1, 0.45, 3.65, 4.05)
    thud = settle(t, 0.42, 1.0, 3.8, 6.0) * (t < 1.0)
    sp = sst(1.05, 1.25, t) * (1 - sst(1.5, 3.1, t))
    wob = swing(t, 2.2, 2.3, 2.3, 2.7, 2.95, 3.3)
    peep = held(t, 3.2, 3.35, 3.75, 3.85)
    dz = swing(t, 0.85, 3.25, 3.25, 3.5, 4.6, 5.3)
    pos(p, "body", 1.4 * dz * (1 - sit), -4.9 * sit + 0.5 * max(0.0, thud), 0)
    rot(p, "body", 2 * wob + 1.5 * thud, 0, 3 * wob + 7 * dz * (1 - sit))
    gape(p, 0.26 * peep, 34 * math.sin(TAU * 2.6 * t) * peep, 12 * dz, 1.0, 1.0)
    pos(p, "head", 0, 3.0 * peep, -1.4 * peep)
    rot(p, "head", 20 * peep, 0, 0)
    rot(p, "lid", -5 * max(0.0, thud) - 3 * sp, 0, 0)
    sw.chains(p, 62 * sp + 9 * dz, 26 * sp)
    st = window(t, 3.95, 4.15, 4.9, 5.2)
    for i, n in enumerate(("fl", "br", "fr", "bl")):
        s = max(0.0, math.sin(TAU * 1.7 * (t - 4.0) + (0 if i < 2 else math.pi))) * st
        p["_feet"][n] = dict(retract=1.0 * sit, lat=0.3 * sit + 1.3 * (1 - sit) * held(t, 4.0, 4.3, 4.9, 5.3), up=1.4 * s)
    return p


def brink_tip(t):
    """Awake, at an edge. It bends a knee, and the other, to see over; it is all box in front. Further. The lid, which nobody holds, slides open forward, and what is in
    there looks straight down past its own front; its hind feet come off the ground. It rocks; there; back; and sits down hard, well back, shut."""
    p = sw.shut(sw.stand({}))
    k = 0.4 * sst(0.2, 0.7, t) + 0.3 * sst(0.9, 1.35, t) + 0.3 * sst(1.7, 2.2, t)
    gone = 1 - sst(3.42, 3.62, t)
    tip = (held(t, 2.2, 2.5, 3.4, 3.55) + 0.3 * swing(t, 1.5, 2.45, 2.45, 2.6, 3.2, 3.45))
    k *= gone
    a = sst(1.85, 2.15, t) * (1 - sst(3.45, 3.56, t))
    sit = sst(3.5, 3.66, t) * (1 - sst(4.4, 4.9, t))
    b = settle(t, 3.65, 1.0, 3.6, 5.0)
    sh = buzz(t, 8, 3.8, 3.9, 4.2, 4.4)
    pos(p, "body", 0.2 * sh, -2.4 * k + 1.6 * tip - 4.4 * sit + 0.7 * max(0.0, b), -2.2 * k - 0.6 * tip + 2.2 * sit)
    rot(p, "body", 19 * k + 9 * tip - 6 * window(t, 3.45, 3.6, 3.66, 3.9), 0, 3 * k * math.sin(TAU * 0.5 * t))
    gape(p, 0.34 * a, 15 * swing(t, 0.8, 2.3, 2.3, 2.5, 3.0, 3.3), 0, 1.0, 1.0)
    pos(p, "head", 0, 3.4 * a, -3.6 * a)
    rot(p, "head", 34 * a, 0, 0)
    rot(p, "lid", -7 * max(0.0, settle(t, 3.56, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, -21 * k - 9 * tip + 44 * settle(t, 3.6, 1.0, 1.7, 2.2))
    for n in sw.LEGS:
        back = 2.0 * sit
        if n in sw.FRONT:
            p["_feet"][n] = dict(retract=0.55 * k + 0.9 * sit, fwd=-back)
        else:
            p["_feet"][n] = dict(up=2.8 * max(0.0, tip), retract=0.9 * sit, fwd=-back)
    return p


def wall_buff(t):
    """Awake, along a wall. There is a rough place on its side. It leans it to the stone and goes along it, and back, the whole box, so that it grates; harder; stops, and turns
    a corner to the front, to see: no. Again, there, in small strokes. It steps off and gives itself a rattle, and the dust comes down."""
    p = sw.shut(sw.stand({}))
    k = held(t, 0.15, 0.6, 3.5, 3.85)
    see = held(t, 1.95, 2.2, 2.45, 2.7)
    r = math.sin(TAU * 1.15 * (t - 0.6)) * window(t, 0.6, 0.85, 1.7, 1.95) + 0.45 * math.sin(TAU * 2.6 * t) * window(t, 2.65, 2.85, 3.35, 3.5)
    sk = math.sin(TAU * 7 * t) * window(t, 4.0, 4.08, 4.35, 4.6)
    late = math.sin(TAU * 7 * t - 1.0) * window(t, 4.03, 4.12, 4.4, 4.7)
    pos(p, "body", 2.0 * k - 1.6 * see, -0.6 * k, 2.8 * r * k)
    rot(p, "body", 1.6 * r, -19 * see + 5 * sk, 7 * k - 5 * see + 6 * sk)
    gape(p, 0.22 * see, -20 * see, 12 * see, 1.0, 1.0)
    pos(p, "head", 0, 3.0 * see, -1.2 * see)
    rot(p, "head", 20 * see, 0, 0)
    rot(p, "lid", -5 * abs(late), 0, 0)
    sw.chains(p, -13 * r, 5 * k + 34 * late)
    for i, n in enumerate(sw.LEGS):
        p["_feet"][n] = dict(up=0.7 * abs(sk) * (i % 2))
    return p


def lid_snap(t):
    """Awake, and a small bare one is at its shell again. It lets it. Then the lid goes: snap, in front of its nose; snap; and it has sat down on its opening, and that is that."""
    p = sw.shut(sw.stand({}))
    wait = held(t, 0.1, 0.4, 1.1, 1.25)
    s1, s2 = arc(t, 1.15, 1.45), arc(t, 1.55, 1.8)
    c = math.exp(-((t - 1.46) / 0.05) ** 2) + math.exp(-((t - 1.81) / 0.05) ** 2)
    sit = sst(1.85, 2.0, t) * (1 - sst(2.9, 3.35, t))
    b = settle(t, 2.0, 1.0, 3.6, 5.0)
    peep = held(t, 2.4, 2.5, 2.75, 2.82)
    gape(p, 0.42 * s1 + 0.34 * s2 + 0.13 * peep, 0, 0, 1.0, 0.9)
    pos(p, "head", 0, 2.0 * (s1 + s2) + 2.4 * peep, -1.6 * (s1 + s2) - peep)
    rot(p, "head", 20 * (s1 + s2) + 16 * peep, 0, 0)
    pos(p, "body", 0, -1.0 * wait + 0.4 * (s1 + s2) - 0.7 * c - 4.8 * sit + 0.6 * max(0.0, b), 1.1 * wait - 2.6 * (s1 + s2) - 1.0 * c)
    rot(p, "body", -4 * wait + 11 * (s1 + s2) + 3 * c + 1.5 * b, 0, 4 * wait)
    rot(p, "lid", -5 * max(0.0, b), 0, 0)
    sw.chains(p, 30 * settle(t, 1.46, 1.0, 1.7, 2.0))
    for n in sw.LEGS:
        p["_feet"][n] = dict(retract=0.2 * wait + 0.95 * sit, lat=0.3 * sit)
    return p


def dormant_lodger(t):
    """A shut box, and something knocks on it from outside, small. It is not in. It is still not in. It moves over, all of it, by a hand's breadth, away from there; the
    knocking has moved too. So the lid goes up, just so far that somebody can see who lives here; and down."""
    p = sw.dormant_pose({})
    jump = pulse(t, 0.62, 0.9, 1.18, wide=0.08)
    a = held(t, 2.6, 2.8, 3.4, 3.5)
    sh = math.sin(TAU * 3.2 * t) * window(t, 1.55, 1.65, 2.05, 2.2)
    over = held(t, 1.55, 2.1, 3.9, 4.6)
    gape(p, 0.03 * jump + 0.3 * a, 0, 0, held(t, 2.8, 2.95, 9, 10), 0.8)
    pos(p, "head", 0, 2.0 * a, -1.4 * a)
    rot(p, "head", 22 * a, 0, 0)
    pos(p, "body", 1.8 * over, 0.35 * abs(sh) + 0.6 * arc(t, 3.95, 4.5), 0)
    rot(p, "body", 0, 5 * sh, 4 * sh)
    rot(p, "lid", -7 * max(0.0, settle(t, 3.5, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, 24 * settle(t, 3.5, 1.0, 1.7, 2.4), 9 * sh)
    return p


def d_yawn(t):
    """Awake. The lid goes up on its own, a long way, while the box sinks on its feet; the Eye squeezes shut in there; and it all comes down together, late, with the chains after it."""
    p = sw.shut(sw.stand({}))
    k = (0.35 * sst(0.2, 0.7, t) + 0.65 * sst(0.8, 1.6, t)) * (1 - sst(2.3, 2.42, t))
    sh = buzz(t, 7, 1.4, 1.6, 2.1, 2.3)
    clap = settle(t, 2.42, 1.0, 3.8, 4.5)
    gape(p, 0.72 * k, 0, 8 * k, 1 - 0.9 * held(t, 0.9, 1.4, 2.2, 2.4), 0.9)
    rot(p, "head", -9 * k, 0, 0)
    pos(p, "body", 0, 0.28 * arc(t, 0.1, 0.8) - 2.2 * k - 0.8 * max(0.0, clap), 1.0 * k)
    rot(p, "body", -8 * k + 2.5 * clap, 0, 0.8 * sh)
    rot(p, "lid", -7 * max(0.0, settle(t, 2.44, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, 9 * k + 34 * settle(t, 2.42, 1.0, 1.7, 2.0))
    for i, n in enumerate(sw.LEGS):
        p["_feet"][n] = dict(retract=0.4 * k, fwd=(1.0 if n in sw.FRONT else -0.8) * k)
    return p


def d_tap(t):
    """Awake. One forefoot taps. It has been tapping for a while before the box notices, and tips over to look at it; it stops. It straightens up. Tap."""
    p = sw.shut(sw.stand({}))
    taps = pulse(t, 0.5, 0.78, 1.06, 1.34, 1.62, 3.55, wide=0.12)
    see = held(t, 1.5, 1.9, 2.8, 3.25)
    peep = held(t, 1.95, 2.1, 2.7, 2.82)
    pos(p, "body", 0.7 * see, -0.5 * see, -0.7 * see)
    rot(p, "body", 8 * see, 0, 8 * see - 0.6 * taps)
    gape(p, 0.2 * peep, 24 * peep, 0, 1.0, 1.0)
    pos(p, "head", 0, 2.8 * peep, -1.4 * peep)
    rot(p, "head", 26 * peep, 0, 0)
    rot(p, "lid", -4 * max(0.0, settle(t, 2.82, 1.0, 4.0, 5.0)), 0, 0)
    sw.chains(p, -8 * see, 6 * see + 2 * taps)
    p["_feet"]["fl"] = dict(up=1.7 * taps, pitch=13 * taps)
    return p


def dormant_shuffle(t):
    """A shut box, that has sat on the same four feet too long. It heaves itself up by a finger's breadth, one corner, the next; treads round a little under itself; and sits. No.
    A bit back. The lid settles last."""
    p = sw.dormant_pose({})
    k = held(t, 0.5, 0.95, 2.6, 2.85) + 0.5 * held(t, 3.7, 3.9, 4.15, 4.35)
    r = math.sin(TAU * 1.35 * (t - 0.6)) * window(t, 0.6, 0.9, 2.4, 2.7)
    tw = held(t, 1.1, 2.3, 3.75, 4.25)
    b = settle(t, 2.85, 1.0, 3.8, 5.0) + 0.6 * settle(t, 4.35, 1.0, 3.8, 5.0)
    pos(p, "body", 0.8 * r, 3.0 * k + 0.5 * max(0.0, b), 0)
    rot(p, "body", 4 * arc(t, 0.5, 1.0) + 1.5 * b, 8 * tw, 6 * r)
    rot(p, "lid", -2 * abs(r) - 5 * max(0.0, b) - 7 * arc(t, 4.9, 5.15), 0, 0)
    sw.chains(p, 16 * settle(t, 2.85, 1.0, 1.7, 2.2), -9 * r)
    for i, n in enumerate(("fl", "br", "fr", "bl")):
        p["_feet"][n] = dict(retract=1.0 - 0.6 * min(1.0, k) ** 1.6, lat=0.3, up=0.9 * max(0.0, r if i < 2 else -r))
    return p


def d_idle(t):
    """Awake, on guard. What is in there breathes, and the lid with it, by a hair; the weight goes from one pair of feet to the other; it looks out of its crack that way, and this."""
    p = sw.shut(sw.stand({}))
    b = breath(t, 0.1, 2.05, 4.0, draw=0.7, hold=0.08, out=0.95)
    late = breath(t - 0.16, 0.1, 2.05, 4.0, draw=0.7, hold=0.08, out=0.85)
    side = held(t, 0.5, 1.2, 2.5, 3.2) - 0.8 * held(t, 3.3, 4.0, 4.8, 5.7)
    yaw = held(t, 1.0, 1.25, 2.3, 2.6) - held(t, 3.6, 3.85, 4.7, 5.0)
    pos(p, "body", 0.55 * side, 0.3 * b - 0.25 * abs(side), 0)
    rot(p, "body", -0.7 * b, 4.5 * yaw, 1.9 * side)
    rot(p, "lid", -2.2 * late - 3.4 * abs(yaw), 0, 0)
    sw.chains(p, 2.5 * late, 4.5 * swing(t, 0.7, 0.6, 0.6, 1.4, 4.9, 5.8) + 2 * side)
    p["_feet"]["fr"] = dict(up=0.8 * pulse(t, 2.75, wide=0.14))
    p["_feet"]["bl"] = dict(up=0.8 * pulse(t, 5.15, wide=0.14))
    return p


def ward():
    from animcheck import Rig
    sw.RIG = Rig("shellward")

    def awake(fn, length, fps=40, **kw):
        return sw.compose(length, sw.from_idle(fn, length, kw.pop("ease", 0.12)), fps=fps, loop=kw.get("loop", False))

    def shut_(fn, length, fps=30):
        return sw.compose(length, fn, loop=False, fps=fps)
    clips = {"shell_knock": awake(shell_knock, 5.0), "air_out": awake(air_out, 6.0), "spin_box": awake(spin_box, 5.4), "brink_tip": awake(brink_tip, 5.1),
             "wall_buff": awake(wall_buff, 4.8), "lid_snap": awake(lid_snap, 3.5), "dormant_lodger": shut_(dormant_lodger, 4.8),
             "idle_yawn": awake(d_yawn, 3.6, 30), "idle_tap": awake(d_tap, 3.9, 30), "dormant_shuffle": shut_(dormant_shuffle, 5.4),
             "idle": awake(d_idle, 6.0, 16, ease=0.6, loop=True)}
    for n, c in clips.items():
        print("%s: feet off by %.2f" % (n, c.pop("_ik_err")))
    whirl(clips["spin_box"], "root", box_yaw)
    knocking(clips["shell_knock"])
    write("shellward", clips)


# ================================================================ the Custodian
def floor_sound(t):
    """On its rounds. It has stood on this stone ten thousand times, and it doesn't sound as it did. It brings the slab down on it, end on; and bends its head to that, and waits
    until it has gone quiet. Again, a hand further. Yes. It stands there with that a while. It will be for the next one to mend."""
    p = {}
    lift = held(t, 0.25, 0.7, 0.85, 0.97) + held(t, 2.7, 3.1, 3.25, 3.37)
    dn = (crack(t, 0.87, 0.1) * (1 - crack(t, 2.62, 0.2)) + crack(t, 3.27, 0.1) * (1 - crack(t, 4.9, 0.2)))
    far = sst(2.6, 3.1, t) * (1 - sst(4.9, 5.3, t))
    ear = crack(t, 1.2, 0.16) * (1 - crack(t, 2.55, 0.14)) + crack(t, 3.65, 0.16) * (1 - crack(t, 4.8, 0.16))
    way = 1 - 2 * sst(2.6, 3.1, t)
    know = crack(t, 5.05, 0.12) * (1 - sst(5.9, 6.4, t))
    pos(p, "pelvis", 0, 0.5 * lift - 3.6 * dn - 1.4 * ear, 1.2 * dn)
    rot(p, "pelvis", 5 * dn)
    rot(p, "torso", -3 * lift + 9 * dn + 6 * ear, 6 * far)
    rot(p, "chest", -3 * lift + 7 * dn + 6 * ear, 6 * far)
    rot(p, "neck", 5 * ear, 9 * ear * way)
    rot(p, "head", 6 * dn + 8 * ear + 10 * know, 20 * ear * way, 25 * ear * way)
    rot(p, "halo", 7 * ear)
    rot(p, "upper_arm_right", -28 * lift - 34 * dn - 8 * far * dn, 0, 4 * dn - 9 * far)
    rot(p, "forearm_right", -34 * lift + 6 * dn)
    rot(p, "upper_arm_left", 9 * dn, 0, -12 * dn)
    rot(p, "forearm_left", -20 * dn)
    rot(p, "hand_left", -24 * ear)
    rot(p, "tabard_front", -21 * dn - 10 * ear)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 2.2 * (snap(t, 0.98 + 0.05 * i, 0.06) * (1 - sst(2.2 + 0.05 * i, 2.5 + 0.05 * i, t)) + snap(t, 3.38 + 0.05 * i, 0.06) * (1 - sst(4.4 + 0.05 * i, 4.7 + 0.05 * i, t))), 0)
    plates(p, t, 0.98, 0.35, 9.0, 1.5)
    for t0, a in ((0.97, 1.8), (1.3, 0.5), (2.6, 0.6), (3.37, 1.9), (3.75, 0.5), (4.95, 0.7), (5.15, 0.4)):
        jolt(p, t, t0, a)
    return p


def plate_press(t):
    """On its rounds, and one of its own plates stands off. It feels for that with its left hand, on the right shoulder; presses it home, and it is home; and the one on its chest springs.
    That, too. And the one on its hip. It looks down at itself, and holds on to both, and waits; and lets go, one hand's breadth; and they stay."""
    p = {}
    a = crack(t, 0.5, 0.2) * (1 - crack(t, 2.0, 0.18))
    b = crack(t, 2.15, 0.18) * (1 - crack(t, 3.4, 0.18))
    c = crack(t, 3.55, 0.18) * (1 - sst(5.6, 6.3, t))
    pr = [snap(t, x, 0.08, 0.2) * (1 - sst(x + 0.3, x + 0.55, t)) for x in (1.2, 2.75, 4.15)]
    away = crack(t, 4.95, 0.12) * (1 - sst(5.6, 6.3, t))
    pos(p, "pelvis", 0, -0.8 * (pr[0] + pr[1] + pr[2]) - 1.4 * c, 0.6 * (pr[0] + pr[1]))
    rot(p, "torso", 3 * b + 9 * c + 2 * pr[1], 6 * a, -3 * a)
    rot(p, "chest", 3 * b + 8 * c + 2 * pr[1], 7 * a, -3 * a)
    rot(p, "neck", 5 * a + 8 * b + 10 * c, 12 * a, 0)
    rot(p, "head", 9 * a + 14 * b + 14 * c - 8 * away, 24 * a - 4 * b - 10 * c, 8 * a + 9 * c)
    rot(p, "upper_arm_left", (-52 - 7 * pr[0]) * a - (38 + 7 * pr[1]) * b - (14 + 5 * pr[2]) * c, 0, 22 * a + 10 * b + (3 - 5 * away) * c)
    rot(p, "forearm_left", -92 * a - 92 * b - 34 * c, 66 * a + 62 * b + 8 * c, 0)
    rot(p, "hand_left", -16 * a - 10 * b - 20 * away)
    rot(p, "upper_arm_right", 8 * a - 26 * c, 0, 4 * a)
    rot(p, "forearm_right", -12 * a - 30 * c, 0, 0)
    loose = (("plate_shoulder_right", 0.1, 1.24, 34), ("plate_chest_right", 1.42, 2.79, 30), ("plate_hip_left", 2.98, 4.2, 30))
    for n, on, off, deg in loose:
        k = snap(t, on, 0.07, 0.35) * (1 - sst(off - 0.04, off + 0.02, t))
        rot(p, n, -deg * k + 4 * math.sin(TAU * 4 * t) * k * window(t, on, on + 0.05, on + 0.2, on + 0.7), 0, 0)
    for t0, x in ((0.12, 0.5), (0.6, 0.5), (1.24, 1.2), (1.45, 0.6), (2.79, 1.2), (3.0, 0.7), (4.2, 1.3), (5.0, 0.4)):
        jolt(p, t, t0, x)
    return p


def brink_still(t):
    """On its rounds: here they end, and once they didn't. One foot goes out over the edge, as it always went, and stays there in the air, a long time. It looks down along it. It is put
    back beside the other, exactly. Its head comes up, slowly, to where the rest of it should be."""
    p = {}
    k = (0.6 * crack(t, 0.6, 0.18) + 0.4 * crack(t, 1.05, 0.14)) * (1 - 0.5 * crack(t, 4.0, 0.16) - 0.5 * crack(t, 4.5, 0.16))
    look = crack(t, 1.7, 0.2) * (1 - crack(t, 4.75, 0.3))
    up = sst(4.9, 5.7, t) * (1 - sst(6.6, 7.4, t))
    sway = swing(t, 0.45, 1.6, 1.6, 2.2, 3.4, 4.0)
    pos(p, "pelvis", -2.0 * k + 0.5 * sway * k, -0.8 * k, 0.4 * k)
    rot(p, "pelvis", 0, 0, 1.2 * sway * k)
    rot(p, "torso", -3 * k + 9 * look - 3 * up, 0, -2 * k - 1.5 * sway * k)
    rot(p, "chest", -2 * k + 9 * look - 5 * up)
    rot(p, "neck", 11 * look - 5 * up)
    rot(p, "head", 24 * look - 13 * up, 6 * look, 8 * up)
    rot(p, "halo", 9 * look - 4 * up)
    rot(p, "upper_arm_right", 9 * k, 0, 12 * k)
    rot(p, "upper_arm_left", 9 * k, 0, -17 * k + 2 * sway * k)
    rot(p, "forearm_left", -13 * k)
    rot(p, "hand_left", -22 * k)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 2.8 * snap(t, 5.2 + 0.12 * i, 0.08) * (1 - sst(6.4 + 0.08 * i, 6.7 + 0.08 * i, t)) - 2.0 * look, 0)
    plates(p, t, 5.3, 0.6, 8.0, 6.2)
    for t0, a in ((0.76, 0.6), (1.18, 0.5), (1.9, 0.4), (4.15, 0.6), (4.64, 1.5), (4.95, 0.4)):
        jolt(p, t, t0, a)
    return p


def brink_still_feet(t):
    k = (0.6 * crack(t, 0.6, 0.18) + 0.4 * crack(t, 1.05, 0.14)) * (1 - 0.5 * crack(t, 4.0, 0.16) - 0.5 * crack(t, 4.5, 0.16))
    return {1: (0, 4.2 * k, -9.5 * k)}


def urn_set(t):
    """On its rounds. That stands out of its line. It bends to it, and lays its hand on it, and turns it by as much as nobody else would see; stands up; steps back; puts its head on its
    side. No. It bends again, and turns it back by half of that. It stands over it. So it stood."""
    p = {}
    k = (0.5 * crack(t, 0.3, 0.16) + 0.5 * crack(t, 0.75, 0.14)) * (1 - crack(t, 2.3, 0.25)) + (0.5 * crack(t, 3.75, 0.16) + 0.5 * crack(t, 4.1, 0.14)) * (1 - 0.5 * crack(t, 5.3, 0.2) - 0.5 * crack(t, 5.75, 0.2))
    turn = sst(1.35, 1.95, t) * (1 - sst(2.3, 2.7, t)) - 0.6 * sst(4.55, 5.05, t) * (1 - sst(5.3, 5.8, t))
    hand = crack(t, 0.95, 0.12) * (1 - crack(t, 2.1, 0.14)) + crack(t, 4.25, 0.1) * (1 - crack(t, 5.2, 0.14))
    judge = crack(t, 2.95, 0.12) * (1 - crack(t, 3.6, 0.14))
    back = sst(2.5, 2.8, t) * (1 - sst(3.65, 3.95, t))
    pos(p, "pelvis", 0, -4.5 * k, 4.0 * k + 3.0 * back)
    rot(p, "pelvis", 9 * k)
    rot(p, "torso", 17 * k - 4 * judge, 6 * turn)
    rot(p, "chest", 14 * k - 3 * judge, 9 * turn)
    rot(p, "neck", 4 * k)
    rot(p, "head", 6 * k + 4 * judge, 8 * turn, 24 * judge - 9 * turn)
    rot(p, "halo", -9 * k)
    rot(p, "upper_arm_right", 6 * k, 0, 9 * k)
    rot(p, "forearm_right", -24 * k)
    rot(p, "upper_arm_left", -24 * k - 52 * hand, -11 * turn, 9 * hand - 9 * turn)
    rot(p, "forearm_left", -22 * k + 14 * hand)
    rot(p, "hand_left", -26 * hand, 34 * turn)
    rot(p, "tabard_front", -52 * k)
    rot(p, "tabard_back", 6 * k)
    for t0, a in ((0.46, 0.7), (0.88, 0.8), (1.07, 0.5), (2.5, 0.7), (3.07, 0.6), (3.9, 0.7), (4.24, 0.8), (5.5, 0.8), (5.95, 0.6)):
        jolt(p, t, t0, a)
    return p


def urn_set_feet(t):
    a, b = sst(2.45, 2.7, t) * (1 - sst(3.6, 3.85, t)), sst(2.65, 2.9, t) * (1 - sst(3.75, 4.0, t))
    return {0: (0, 1.8 * (arc(t, 2.45, 2.7) + arc(t, 3.6, 3.85)), 4.5 * a), 1: (0, 1.8 * (arc(t, 2.65, 2.9) + arc(t, 3.75, 4.0)), 4.5 * b)}


def c_seize(t):
    """It was about to lift its arm. It has stopped at half of it, elbow out, and so has everything else. It works at that: a crack; none; a crack. It goes through all at once, too far; and is
    put away, with care."""
    p = {}
    k = crack(t, 0.4, 0.3)
    stuck = window(t, 0.7, 0.8, 3.3, 3.45)
    sh = buzz(t, 11, 1.3, 1.5, 1.8, 1.9) + 1.4 * buzz(t, 11, 2.4, 2.7, 3.35, 3.45)
    more = 0.15 * crack(t, 1.9, 0.06) + 0.6 * crack(t, 3.4, 0.1) - 0.1 * settle(t, 3.5, 1.0, 2.5, 3.0)
    gone = 0.4 * crack(t, 4.4, 0.16) + 0.3 * crack(t, 4.9, 0.16) + 0.3 * crack(t, 5.4, 0.2)
    a = (k + more * (t < 6.0)) * (1 - gone)
    look = crack(t, 1.0, 0.12) * (1 - crack(t, 4.0, 0.2))
    pos(p, "pelvis", 0, -0.7 * a, 0)
    rot(p, "torso", -2 * a, -5 * a, 0.3 * sh)
    rot(p, "chest", -3 * a, -7 * a, 0.5 * sh)
    rot(p, "neck", 0, -9 * look)
    rot(p, "head", 12 * look, -25 * look, 7 * look + 0.6 * sh)
    rot(p, "upper_arm_left", -42 * a + 0.8 * sh, 0, -26 * a)
    rot(p, "forearm_left", -46 * a + 1.6 * sh)
    rot(p, "hand_left", -12 * a + 2.0 * sh)
    rot(p, "plate_shoulder_left", -11 * stuck)
    for t0, x in ((0.7, 1.1), (1.96, 0.6), (3.5, 1.6), (4.55, 0.4), (5.05, 0.4), (5.6, 0.6)):
        jolt(p, t, t0, x)
    return p


def c_lull(t):
    """What drives it goes low. The crown sinks, stone by stone, and the head after it; the slab comes to rest on the floor; it is a statue, nobody would say otherwise. Then from the
    shins up its plates open and shut, one after another, and the head is where it was."""
    p = {}
    k = (0.35 * sst(0.3, 1.2, t) + 0.35 * sst(1.6, 2.5, t) + 0.3 * sst(2.9, 3.6, t)) * (1 - crack(t, 5.05, 0.16))
    pos(p, "pelvis", 0, -1.8 * k, 0.6 * k)
    rot(p, "torso", 6 * k, 0, -2 * k)
    rot(p, "chest", 8 * k, 0, -2 * k)
    rot(p, "neck", 9 * k)
    rot(p, "head", 15 * k, 0, 8 * k)
    rot(p, "halo", 9 * k)
    rot(p, "upper_arm_right", -9 * k)
    rot(p, "upper_arm_left", -9 * k)
    rot(p, "forearm_left", -5 * k)
    for i, h in enumerate(HALOS):
        dn = sst(0.5 + 0.55 * i, 1.0 + 0.55 * i, t) * (1 - crack(t, 5.1 + 0.06 * i, 0.08))
        pos(p, h, 0, -3.2 * dn, 0)
        rot(p, h, 0, 0, (6 if i % 2 else -6) * dn)
    plates(p, t, 4.4, 0.7, 13.0, 4.65)
    for t0, a in ((4.45, 0.5), (4.75, 0.5), (5.15, 1.4)):
        jolt(p, t, t0, a)
    return p


def inspect(t):
    """On its rounds, before one in irons. It looks it over, from the head down, in three; it doesn't stand straight. It takes hold of what the thing carries and sets it upright, one way, and a
    little back; looks again. Then its head goes to the next; and what it has to say is one knock of the slab."""
    p = {}
    k = crack(t, 0.25, 0.18) * (1 - crack(t, 4.6, 0.25))
    down = 0.4 * crack(t, 0.8, 0.08) + 0.35 * crack(t, 1.15, 0.08) + 0.25 * crack(t, 1.5, 0.08)
    down *= 1 - crack(t, 1.85, 0.12)
    out = crack(t, 1.95, 0.16) * (1 - crack(t, 3.35, 0.2))
    side = crack(t, 2.3, 0.1) * (1 - 1.7 * crack(t, 3.0, 0.1)) * (1 - crack(t, 3.35, 0.2))
    tilt = crack(t, 3.6, 0.1) * (1 - crack(t, 4.3, 0.12))
    way = crack(t, 4.4, 0.14) * (1 - sst(5.6, 6.2, t))
    knock_ = arc(t, 4.85, 5.2)
    pos(p, "pelvis", 0, -2.2 * k, 0.8 * k)
    rot(p, "pelvis", 3 * k)
    rot(p, "torso", 9 * k + 5 * out, -7 * out + 5 * side)
    rot(p, "chest", 7 * k + 4 * out, -9 * out + 6 * side)
    rot(p, "neck", 4 * k + 5 * down, 8 * way)
    rot(p, "head", -7 * k + 31 * down, 9 * out + 24 * way, 20 * tilt - 7 * side)
    rot(p, "halo", -4 * k + 5 * down)
    rot(p, "upper_arm_left", -88 * out, 0, -9 * side + 4 * out)
    rot(p, "forearm_left", -9 * out, 0, -10 * side)
    rot(p, "hand_left", -17 * out, 0, 0)
    rot(p, "upper_arm_right", -24 * knock_, 0, 3 * k)
    rot(p, "forearm_right", -30 * knock_)
    rot(p, "tabard_front", -14 * k)
    for i, h in enumerate(HALOS):
        pos(p, h, 0, 2.2 * snap(t, 5.2 + 0.05 * i, 0.06) * (1 - sst(5.6 + 0.05 * i, 5.9 + 0.05 * i, t)), 0)
    for t0, a in ((0.43, 0.6), (0.88, 0.4), (1.23, 0.4), (1.58, 0.4), (2.4, 1.0), (3.1, 0.7), (3.7, 0.4), (5.2, 1.7)):
        jolt(p, t, t0, a)
    return p


def custodian():
    m = Steps("custodian", "idle", legs=[[("thigh_" + s, (0, 2)), ("shin_" + s, (0,)), ("foot_" + s, (0, 1, 2))] for s in ("right", "left")])
    m.slab = True
    write("custodian", {
        "floor_sound": m.once(6.5, floor_sound, fps=36), "plate_press": m.once(6.4, plate_press, fps=36), "brink_still": m.once(7.6, brink_still, fps=30, feet=brink_still_feet),
        "urn_set": m.once(6.6, urn_set, fps=30, feet=urn_set_feet), "idle_seize": m.once(6.4, c_seize, fps=36), "idle_lull": m.once(6.4, c_lull, fps=30),
        "inspect": m.once(6.4, inspect, fps=36)})


ALL = {"yoked": yoked, "stilled": stilled, "wick": wick, "shellless": shellless, "shellward": ward, "custodian": custodian}

if __name__ == "__main__":
    for n in sys.argv[1:] or ALL:
        ALL[n]()
