#!/usr/bin/env python3
"""What the dragons and the Wyrms do about a player, and about each other: the clips alive/antic/GreatAntics.java names. Each
lies over whatever its body is at (dragon_stage.py, serpent_stage.py), so it begins and ends at nothing.

- The Eyrie Sovereign has seen everything before: it takes its time, and never takes its eyes off you.
- The Ragwing is a stray: low, sideways, quick, and ready to be wrong about you.
- The Veilwing is a heron: held quite still, then moved all at once, and vain of its wings.
- The Eyas gets everything a little wrong, at full tilt.
- The Wyrm is curious and has no hands: it asks with its nose. The Elder Wyrm asks once, slowly.
- A Wyrm's shadow has no face to speak of: it speaks with its skirts.

Usage (repo root): python3 scripts/models/great_antics.py [model ...]   (replaces only these clips; after the model's own script)
"""
import math
import os
import subprocess
import sys

os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")

import numpy as np

import animlib
from dragon_stage import Pose, Stage, aim, bump, ease, euler, keys, strike, turn, wave

TAU = 2 * math.pi


def between(a, b, k):
    """The turn k of the way from a to b (clip-file angles), by the shortest way round."""
    m, n = turn(a), turn(b)
    d = m.T @ n
    ang = math.acos(max(-1, min(1, (np.trace(d) - 1) / 2)))
    if ang < 1e-6:
        return list(a)
    ax = np.array([d[2, 1] - d[1, 2], d[0, 2] - d[2, 0], d[1, 0] - d[0, 1]]) / (2 * math.sin(ang))
    c = np.array([[0, -ax[2], ax[1]], [ax[2], 0, -ax[0]], [-ax[1], ax[0], 0]])
    return euler(m @ (np.eye(3) + math.sin(k * ang) * c + (1 - math.cos(k * ang)) * c @ c))


def along(p, n, pitch, first=1):
    """Lays a wave on a Wyrm: pitch(i) is how far link i itself tips, whatever those before it do (+ its hind end up)."""
    was = 0.0
    for i in range(first, n + 1):
        now = pitch(i)
        p.rot("body_%d" % i, now - was)
        was = now
    return p


def standing(st, E, clips):
    for name, (length, fn) in clips.items():
        st.clip(name, length, fn, base=E.STAND, over=E.STAND)


def anywhere(st, clips):
    for name, (length, fn) in clips.items():
        st.clip(name, length, fn, over=Pose())


# ---------------------------------------------------------------- the Eyrie Sovereign
def sovereign():
    import eyrie_sovereign_anims as E
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift, spines, tail
    st = Stage("cluster_dragon", E.LEGS)

    def loom_heed(p, t, u):
        """Someone new: it draws itself up link by link until it looks down its nose at them, wings coming off its sides, every
        blade lifting one after the other down its back; holds that; and lets it all down again."""
        dip = bump(0, 0.35, 0.45, 0.9, t)
        k = keys(t, (0.3, 0), (1.25, 1.08), (1.6, 1), (2.8, 1), (3.9, 0))
        late = keys(t, (0.55, 0), (1.55, 1.1), (1.95, 1), (2.7, 1), (3.8, 0))
        shift(p, 0, 3.2 * k - 5 * dip, 4 * k - 3 * dip, -7 * k + 4 * dip)
        neck(p, *(v * k for v in (-16, -17, -4, 15, 30)))
        neck(p, *(v * dip for v in (9, 7, 3, -3, -4)))
        p.rot("head", 0, 0, 20 * bump(1.7, 2.05, 2.5, 2.9, t))
        p.both("wing_arm", 0, 0, -26 * late).both("wing_fore", 0, -34 * late, 0)
        for i, (f, _) in enumerate(E.FINGERS):
            p.both(f, 0, 13 * late, 0)
        breathe(p, bump(0.4, 1.5, 2.3, 3.2, t), 2.6)
        spines(p, lambda i: 2.0 * keys(t - 0.06 * i, (0.5, 0), (0.85, 1.15), (1.2, 1), (2.1, 1), (2.9, 0)))
        frills(p, 1.9 * late)
        tail(p, lambda i: ((3.4 - 0.5 * i) * late, (2 + 0.9 * i) * keys(t - 0.05 * i, (0.6, 0), (1.5, 1), (2.6, -0.7), (3.6, 0))))
        face(p, 5 * bump(1.0, 1.3, 1.5, 2.2, t), 0, 0.9 * k - 1.5 * bump(1.7, 2.0, 2.6, 3.1, t), 0.35 * bump(1.7, 2.0, 2.6, 3.0, t))

    def eye_peek(p, t, u):
        """Lets its head down beside them, turned right over on its side, so that one eye as big as their head is level with
        theirs. The eye narrows, opens; then the head goes back up the way it came."""
        k = keys(t, (0, 0), (0.25, -0.10), (1.25, 1.05), (1.6, 1), (3.0, 1), (4.2, 0))
        o = keys(t, (0.5, 0), (1.45, 1.05), (1.8, 1), (2.9, 1), (3.9, 0))
        shift(p, -5 * k, -10 * k, -5 * k, 8 * k, 0, -5 * k)
        neck(p, *(v * k for v in (40, 32, 8, -18, -26)), y=[v * o for v in (5, 7, 8, 8, 22)], z=[0, 0, 6 * o, 13 * o, 38 * o])
        neck(p, y=[1.5 * bump(1.7, 2.1, 2.3, 2.8, t)] * 5)
        face(p, 3 * k, 0, 0.7 * bump(2.2, 2.35, 2.8, 3.3, t) - 0.9 * bump(1.5, 1.8, 2.05, 2.25, t), 0.62 * bump(1.5, 1.8, 2.05, 2.25, t))
        frills(p, 0.5 * k + 1.0 * bump(2.2, 2.4, 2.8, 3.3, t))
        breathe(p, bump(1.2, 1.9, 2.0, 2.8, t), 2)
        p.step("fore_right", 3 * k, 0, -7 * k)
        grip(p, "fore_right", 0.7 * k)
        p.side("wing_arm", 1, 0, 0, -14 * k).side("wing_fore", 1, 0, -14 * k, 0).side("wing_arm", -1, 0, 0, -5 * k)
        tail(p, lambda i: (2.2 * k, (3 + 0.8 * i) * keys(t - 0.05 * i, (0.4, 0), (1.5, -1), (2.8, 0.6), (4.0, 0))))
        spines(p, lambda i: 0.5 * o)

    def old_greet(p, t, u):
        """Answers a bow as it would have been answered a thousand years ago: a forefoot drawn back, the breast let down over it,
        the neck folding until the brow points at them and the wings stand open behind. It does not hurry coming up."""
        k = keys(t, (0, 0), (0.3, -0.12), (1.45, 1.04), (1.9, 1), (2.9, 1), (4.3, 0))
        w = keys(t, (0.5, 0), (1.75, 1.06), (2.2, 1), (2.8, 1), (4.0, 0))
        shift(p, 0, -13 * k, 3 * k, 13 * k)
        p.step("fore_left", 0, 5 * bump(0.35, 0.65, 0.8, 1.15, t) + 4 * bump(3.1, 3.4, 3.5, 3.8, t), 13 * ease(0.35, 1.15, t) * (1 - ease(3.1, 3.8, t)), 26 * bump(0.4, 0.9, 3.0, 3.7, t))
        grip(p, "fore_left", 0.8 * k)
        grip(p, "fore_right", -0.8 * k)
        neck(p, *(v * k for v in (8, 26, 26, 22, 20)))
        p.both("wing_arm", 0, 0, -52 * w).both("wing_fore", 0, -84 * w, 0)
        for i, (f, _) in enumerate(E.FINGERS):
            p.both(f, 0, (44 - 9 * i) * w, -4 * w)
        spines(p, lambda i: 1.5 * keys(t - 0.05 * i, (0.7, 0), (1.3, 1.1), (1.6, 1), (2.6, 1), (3.3, 0)) - 0.3 * k)
        frills(p, 1.2 * w)
        face(p, 0, 0, -0.3 * k, 0.9 * bump(1.4, 1.8, 2.4, 2.8, t))
        tail(p, lambda i: ((2.0 + 0.4 * i) * w, 0))
        breathe(p, bump(0.1, 0.6, 1.0, 1.7, t) + bump(2.9, 3.6, 3.7, 4.2, t), 2)

    def outstare_snort(p, t, u):
        """Stared at, it stares: the head comes slowly out at them along a line, everything else gone quite still; then one
        snort that would put out a lantern, and it looks over them at something of more interest."""
        k = keys(t, (0, 0), (1.5, 1), (2.0, 1), (2.5, 0.2), (3.8, 0))
        sn = strike(1.75, 1.98, 2.6, t, 0.1)
        off = keys(t, (2.1, 0), (2.6, 1.05), (2.9, 1), (3.3, 1), (3.9, 0))
        neck(p, *(v * k for v in (24, 10, -10, -20, -2)))
        neck(p, *(v * bump(1.55, 1.8, 1.84, 1.96, t) for v in (-6, -5, -3, 0, -8)))
        neck(p, *(v * sn for v in (6, 4, 2, 4, 16)))
        neck(p, *(v * off for v in (-9, -8, -2, 4, 2)), y=[v * off for v in (-6, -9, -12, -14, -22)])
        shift(p, 0, -5 * k + 2 * off, -8 * k - 2 * sn, 5 * k, -2 * off)
        breathe(p, bump(1.2, 1.7, 1.76, 1.98, t), 3)
        frills(p, -0.4 * k + 2.4 * sn)
        spines(p, lambda i: -0.5 * k + 1.7 * strike(1.75 + 0.02 * i, 1.95 + 0.02 * i, 2.7 + 0.02 * i, t))
        face(p, 9 * sn, 0.8 * sn, -1.0 * k + 0.4 * off, 0.4 * bump(0.5, 1.3, 1.7, 1.8, t) + 0.35 * bump(2.6, 2.8, 3.2, 3.6, t))
        tail(p, lambda i: (0, (2 + 0.9 * i) * keys(t - 0.05 * i, (1.7, 0), (2.2, 1), (2.8, -0.6), (3.7, 0))))

    def abeam(sx):
        def fn(p, t, u):
            """In the air, beside someone who glides: it tips a wing their way, brings its head right round to look at them, and
            keeps it there a moment before it puts itself level again."""
            k = keys(t, (0, 0), (0.3, -0.12), (1.1, 1.06), (1.4, 1), (2.4, 1), (3.4, 0))
            l = keys(t, (0.15, 0), (1.0, 1.05), (1.4, 1), (2.6, 1), (3.3, 0))
            p.rot("body", 3 * k, 0, 17 * sx * k)
            p.pos("root", 0, -4 * k, 0)
            neck(p, *(v * l for v in (-8, -8, -2, 5, 10)), y=[-v * sx * l for v in (14, 20, 24, 26, 28)], z=[0, 0, 0, -5 * sx * k, -16 * sx * k])
            tail(p, lambda i: (0, 2.6 * sx * keys(t - 0.06 * i, (0.2, 0), (1.2, 1), (2.4, 0.7), (3.3, 0))))
            frills(p, 1.6 * bump(1.0, 1.25, 2.0, 2.5, t))
            spines(p, lambda i: 1.3 * bump(0.9 + 0.04 * i, 1.15 + 0.04 * i, 1.7 + 0.04 * i, 2.2 + 0.04 * i, t))
            face(p, 4 * bump(1.2, 1.4, 1.6, 2.1, t), 0, 0.7 * l, 0.5 * bump(1.7, 1.82, 1.88, 2.05, t))
        return fn

    standing(st, E, dict(loom_heed=(4.0, loom_heed), eye_peek=(4.3, eye_peek), old_greet=(4.4, old_greet), outstare_snort=(4.0, outstare_snort)))
    anywhere(st, dict(left_peek=(3.5, abeam(1)), right_peek=(3.5, abeam(-1))))
    return st


# ---------------------------------------------------------------- the Ragwing
def ragwing():
    import eyrie_sovereign_anims as E
    import ragwing_anims as R
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift, tail
    from ragwing_anims import fins, spines
    st = Stage("wild_dragon", E.LEGS, without=("heart",))

    def slink_heed(p, t, u):
        """Drops flat the moment it sees them, chin on the stone; its mane comes up by itself; then the head slides out to one
        side, and the other, for a better look, and only then does the rest of it get up."""
        d = keys(t, (0, 0), (0.12, -0.12), (0.36, 1.1), (0.55, 1), (2.3, 1), (3.1, 0))
        s = keys(t, (0.75, 0), (1.0, 1), (1.45, 1), (1.75, -1), (2.25, -1), (2.7, 0))
        shift(p, 2.5 * s, -13 * d, 4 * d, 3 * d, 0, 0)
        neck(p, *(v * d for v in (26, 16, 2, -12, -20)), y=[v * s for v in (15, 13, 4, -6, -20)], z=[0, 0, 0, 3 * s, 14 * s])
        spines(p, lambda i: 2.0 * bump(0.4 + 0.035 * i, 0.55 + 0.035 * i, 2.0, 2.9, t))
        frills(p, -0.4 * d + 1.7 * bump(1.0, 1.15, 1.4, 1.6, t) + 1.7 * bump(1.78, 1.9, 2.2, 2.5, t))
        p.both("wing_arm", 0, 0, -12 * d).both("wing_fore", 0, -16 * d, 0)
        tail(p, lambda i: (-1.5 * d, (2 + 1.5 * i) * d * wave(1.3 * t, 0.07 * i)))
        fins(p, 1.5 * d, 8 * d * wave(1.3 * t, 0.6))
        face(p, 0, 0.5 * bump(0.5, 0.7, 1.9, 2.5, t), 0.9 * d)
        for f in E.LEGS:
            grip(p, f, 0.8 * d)

    def snatch_scent(p, t, u):
        """Wants to know what they smell of and does not want to come near: the body leans away while the neck goes out at them by
        itself. Two sniffs, and it has whipped the head back as if it had been burnt. Licks its lips over what it got."""
        k = keys(t, (0, 0), (0.75, 0.7), (1.0, 0.65), (1.45, 1), (1.72, 1), (1.86, -0.35), (2.2, -0.2), (3.3, 0))
        away = bump(0, 0.8, 1.75, 2.9, t)
        q = sum(bump(a, a + 0.07, a + 0.1, a + 0.2, t) for a in (1.18, 1.44))
        shift(p, 0, -5 * away, 10 * away, 2 * away)
        neck(p, *(v * k for v in (30, 22, -6, -22, -14)))
        neck(p, 0, 0, -2 * q, -3 * q, -9 * q)
        p.rot("throat", -6 * q).scale("throat", 1 + 0.15 * q, 1 + 0.25 * q, 1)
        back = bump(1.72, 1.86, 2.3, 2.9, t)
        neck(p, y=[4 * back, 6 * back, 8 * back, 10 * back, -18 * back], z=[0, 0, 0, 0, 14 * back])
        spines(p, lambda i: 1.8 * bump(1.72 + 0.03 * i, 1.84 + 0.03 * i, 2.2, 3.0, t))
        frills(p, 0.8 * k + 1.8 * bump(1.72, 1.82, 2.2, 2.8, t))
        lick = bump(2.3, 2.42, 2.5, 2.66, t) + bump(2.66, 2.78, 2.86, 3.02, t)
        p.rot("jaw", 9 * lick).pos("tongue", 0, 1.2 * lick, -4 * lick).rot("tongue", -20 * lick)
        face(p, 5 * q, 0, 0.9 * k)
        h = bump(0.1, 0.4, 1.7, 1.95, t)
        p.step("fore_left", 0, 7 * h, -2 * h, 24 * h)
        grip(p, "fore_left", 0.9 * h)
        p.both("wing_arm", 0, 0, -9 * away - 14 * back).both("wing_fore", 0, -26 * back, 0)
        tail(p, lambda i: (2.5 * back, (1 + 0.8 * i) * away * wave(0.8 * t, 0.08 * i)))
        fins(p, 2.0 * back)

    def scrape_greet(p, t, u):
        """A bow it does not know what to do with: it drops its chin to the ground and pulls it back twice, never blinking, one
        torn wing let out along the stone beside it, and shakes the thought off."""
        a = keys(t, (0, 0), (0.28, 1.06), (0.5, 1), (0.8, 0.35), (1.1, 1.08), (1.3, 1), (2.1, 1), (2.7, 0))
        w = keys(t, (0.4, 0), (1.05, 1.08), (1.3, 1), (2.0, 1), (2.6, 0))
        shift(p, -3 * w, -9 * a, -5 * a, 9 * a, 0, -5 * w)
        neck(p, *(v * a for v in (24, 22, 12, -8, -22)), y=[2 * w, 3 * w, 3 * w, 3 * w, 5 * w])
        p.side("wing_arm", 1, 0, 0, -20 * w).side("wing_fore", 1, 0, -92 * w, 0)
        for i, (f, _) in enumerate(E.FINGERS):
            p.side(f, 1, 0, (62 - 12 * i) * w, 5 * w + 2.5 * bump(1.2, 1.4, 1.9, 2.1, t) * math.sin(TAU * 6 * t - i))
        spines(p, lambda i: -0.6 * a + 1.8 * bump(2.2 + 0.03 * i, 2.34 + 0.03 * i, 2.5 + 0.03 * i, 2.9 + 0.02 * i, t))
        frills(p, -0.6 * a + 1.4 * bump(2.2, 2.3, 2.5, 2.9, t))
        sh = bump(2.15, 2.3, 2.6, 3.0, t) * math.sin(TAU * 6 * t)
        neck(p, z=[2 * sh, 3 * sh, 4 * sh, 5 * sh, 13 * sh])
        face(p, 0, 0, 1.0 * a)
        tail(p, lambda i: (0.6 * a, -(3 + 1.3 * i) * w + 4 * sh))
        fins(p, 1.2 * w)

    def broadside_rattle(p, t, u):
        """Stared at, it shows them its side: back up like a cat's, all of its mane on end, the tail stood up behind and its
        blades rattled at them, teeth showing."""
        k = keys(t, (0, 0), (0.45, 1.08), (0.7, 1), (2.1, 1), (2.9, 0))
        r = bump(0.6, 0.8, 1.9, 2.3, t) * math.sin(TAU * 9 * t)
        shift(p, 0, 4 * k, 0, 0, -13 * k, 0)
        p.rot("chest", 9 * k, -6 * k).rot("hips", -9 * k, -5 * k)
        neck(p, *(v * k for v in (-2, 4, 6, 2, -14)), y=[v * k for v in (6, 7, 7, 6, 12)], z=[0, 0, 0, 3 * k, 9 * k])
        for f in E.FORE:
            p.step(f, 0, 0, 4 * k)
        for f in E.HIND:
            p.step(f, 0, 0, -4 * k)
        spines(p, lambda i: 2.3 * keys(t - 0.02 * i, (0.05, 0), (0.4, 1.1), (0.7, 1), (1.9, 1), (2.6, 0)) + 0.18 * r)
        tail(p, lambda i: ((13 - 0.8 * i) * k, (1.0 * i) * r * 0.5))
        fins(p, 2.4 * k + 0.7 * r, 9 * r)
        frills(p, 1.9 * k + 0.2 * r)
        p.both("wing_arm", 0, 0, -18 * k + 1.2 * r).both("wing_fore", 0, -30 * k, 0)
        face(p, 9 * k, 1.0 * k, -1.0 * k)

    def nestle_groom(p, t, u):
        """Its young one is by: the neck comes round and down over it, and it draws its chin along the small back, eyes shut."""
        k = bump(0, 1.0, 2.9, 3.9, t)
        g = bump(0.9, 1.3, 2.6, 3.0, t) * math.sin(TAU * 0.9 * t)
        shift(p, 0, -7 * k, -3 * k, 6 * k)
        neck(p, *(v * k for v in (32, 30, 14, 0, 4)), y=[2 * g, 3 * g, 4 * g, 5 * g, 7 * g], z=[0, 0, 0, 3 * k, 14 * k])
        neck(p, 0, 0, 0, 2.5 * g, 5 * g)
        face(p, 0, 0, 0.3 * k, 0.9 * bump(0.8, 1.2, 2.8, 3.3, t))
        frills(p, -0.5 * k)
        spines(p, lambda i: -0.5 * k)
        p.side("wing_arm", 1, 0, 0, -26 * k).side("wing_fore", 1, 0, -40 * k, 0)
        tail(p, lambda i: (0, (3 + i) * k * wave(0.35 * t, 0.06 * i)))

    def flinch_look(sx):
        def fn(p, t, u):
            """In the air: the head whips round at them, back, and round again, and the wing on that side gives a little."""
            l = keys(t, (0, 0), (0.18, 1.1), (0.32, 1), (0.75, 0.95), (0.92, 0.1), (1.1, 0.1), (1.28, 1.12), (1.45, 1.02), (1.95, 1), (2.5, 0))
            k = bump(0.05, 0.4, 1.9, 2.5, t)
            neck(p, *(v * k for v in (-6, -6, 0, 4, 6)), y=[-v * sx * l for v in (12, 18, 23, 26, 32)], z=[0, 0, 0, 0, 14 * sx * l])
            p.rot("body", 0, 0, -11 * sx * k)
            p.pos("root", 0, 3 * k, 0)
            p.side("wing_fore", sx, 0, 16 * k, 0).side("wing_arm", sx, 0, 0, -7 * k)
            spines(p, lambda i: 1.7 * bump(0.1 + 0.03 * i, 0.22 + 0.03 * i, 1.8, 2.4, t))
            frills(p, 1.5 * k)
            tail(p, lambda i: (0, 3 * sx * keys(t - 0.05 * i, (0.1, 0), (0.5, 1), (1.4, -0.8), (2.4, 0))))
            fins(p, 1.8 * k)
            face(p, 7 * bump(1.2, 1.3, 1.7, 2.1, t), 0.7 * bump(1.2, 1.3, 1.7, 2.1, t), 0.5 * k)
        return fn

    standing(st, E, dict(slink_heed=(3.2, slink_heed), snatch_scent=(3.4, snatch_scent), scrape_greet=(3.1, scrape_greet),
                         broadside_rattle=(3.0, broadside_rattle), nestle_groom=(4.0, nestle_groom)))
    anywhere(st, dict(left_perk=(2.6, flinch_look(1)), right_perk=(2.6, flinch_look(-1))))
    return st


# ---------------------------------------------------------------- the Veilwing
def veilwing():
    import eyrie_sovereign_anims as E
    import veilwing_anims as V
    from eyrie_sovereign_anims import breathe, face, frills, grip, neck, shift
    from veilwing_anims import folded, ribbons, spines, stream, tail, vanes
    st = Stage("sky_dragon", E.LEGS, without=("heart", "spine", "pauldron"))
    snapt = V.step

    arm0 = aim((0.30, -0.30, 0.91), (-0.25, -1.0, -0.35))  # as folded() has it

    def unfold(p, sx, k, late, out, skin=(0.0, -1.0, 0.15), fore=0.0, hand=0.0):
        """One wing (or both, sx 0) let out from its side, k of the way, until the arm lies along `out` and the skin hangs
        toward `skin` (dragon_stage.aim), the forearm and the fingers `late`; fore, hand: how much of their fold they keep."""
        to = [(b - a + 180) % 360 - 180 for a, b in zip(arm0, between(arm0, aim(out, skin), k))]
        d = Pose()
        folded(d, -1)
        for s, side in E.SIDES:
            if sx in (0, s):
                for n, v in d.r.items():
                    if n.endswith("_" + side) and not n.startswith("wing_arm"):
                        keep = fore if n.startswith("wing_fore") else hand
                        p.rot(n, *(x * late * (1 - keep) for x in v))
                for n in ("web_arm_", "web_fore_"):
                    v = d.s.get(n + side)
                    p.scale(n + side, 1, 1, 1 + ((1 / folded(Pose()).s[n + side][2]) - 1) * late)
                p.side("wing_arm", s, *to)
        return p

    def crest_perk(p, t, u):
        """Up goes the head, straight, and the crest behind it plume by plume; then it looks at them with the one eye, holds it,
        and in a single move with the other, to be sure."""
        up = keys(t, (0, 0), (0.12, -0.15), (0.42, 1.08), (0.6, 1), (2.9, 1), (3.5, 0))
        a = snapt(t, (0.75, 1), (1.75, -1), (2.75, 0))
        shift(p, 0, 2 * up, 1.5 * up, -5 * up)
        neck(p, *(v * up for v in (-6, 14, -10, -14, 8)), y=[3 * a, 5 * a, 9 * a, 12 * a, 34 * a], z=[0, 0, 0, 0, 9 * a])
        spines(p, lambda i: 2.6 * keys(t - 0.10 * i, (0.35, 0), (0.6, 1.12), (0.8, 1), (2.4, 1), (3.0, 0)))
        p.both("wing_arm", 0, 0, -7 * up).both("wing_fore", 0, -9 * up, 0)
        vanes(p, -0.4 * up, 12 * up, 4 * up)
        ribbons(p, lambda k: 5 * keys(t - 0.1 * k, (0.2, 0), (0.6, 1), (1.2, -0.3), (2.0, 0.2), (3.2, 0)), lambda k: 4 * a)
        for sx, s in E.SIDES:
            p.rot("barbel_" + s, -10 * up, 0, 0)
        l = bump(0.5, 0.9, 2.5, 3.0, t)
        p.step("fore_right", 1 * l, 8 * l, 2 * l, 30 * l)
        grip(p, "fore_right", 0.9 * l)
        shift(p, -2.5 * l, 0, 0, 0, 0, -1.2 * l)
        face(p, 0, 0, 0.9 * up, 0.8 * (bump(1.4, 1.46, 1.48, 1.58, t) + bump(2.4, 2.46, 2.48, 2.58, t)))

    def veil_peek(p, t, u):
        """Somebody comes close: one wing swings round in front of it like a curtain. For a moment there is only wing; then
        the crest, and then one eye, over the top of it."""
        k = keys(t, (0, 0), (0.2, -0.08), (0.85, 1.06), (1.1, 1), (2.9, 1), (3.9, 0))
        f = keys(t, (0.15, 0), (1.0, 1.05), (1.25, 1), (2.8, 1), (3.7, 0))
        duck = bump(0.2, 0.8, 1.35, 1.9, t)
        over = keys(t, (1.35, 0), (1.95, 1.08), (2.15, 1), (2.8, 1), (3.6, 0))
        unfold(p, 1, k, f, (-0.66, 0.24, -0.71), (0, -1, 0), 0.0, 0.0)
        shift(p, -3 * k, -3 * k, 4 * k, 0, -4 * k, -3 * k)
        neck(p, *(v * duck for v in (24, 20, 6, -14, -12)))
        neck(p, *(v * over for v in (-8, -6, 10, 14, 6)), y=[3 * over, 4 * over, 5 * over, 5 * over, 16 * over], z=[0, 0, 0, 4 * over, 20 * over])
        spines(p, lambda i: 2.4 * keys(t - 0.05 * i, (1.3, 0), (1.7, 1.1), (1.9, 1), (2.7, 1), (3.3, 0)))
        vanes(p, -0.3 * k, 8 * k)
        tail(p, lambda i: (0.5 * k, -(1.5 + 0.5 * i) * k))
        stream(p, t / 4, 4, 0.8 * k)
        face(p, 0, 0, 0.8 * over, 0.7 * bump(2.3, 2.38, 2.42, 2.56, t))

    def curtain_display(p, t, u):
        """Answers a bow with all it has: both wings let out and up until they stand over it like a gate, the neck bent into a
        hook with the beak laid on its own breast, ribbons floating; a shiver runs out to the wing tips, and they come down."""
        g = bump(0, 0.35, 0.45, 0.9, t)
        k = keys(t, (0.3, 0), (1.35, 1.06), (1.7, 1), (3.1, 1), (4.3, 0))
        f = keys(t, (0.5, 0), (1.6, 1.05), (1.95, 1), (2.9, 1), (4.0, 0))
        q = bump(1.9, 2.2, 2.7, 3.0, t)
        unfold(p, 0, k, f, (0.62, 0.78, -0.05))
        for i, (n, _) in enumerate(E.FINGERS):
            p.both(n, 0, 0, -5 * f + 2.5 * q * math.sin(TAU * 5 * t - 0.8 * i))
        p.both("primary", 0, 0, -14 * f + 4 * q * math.sin(TAU * 5 * t - 2.6))
        b = keys(t, (0.7, 0), (1.7, 1.06), (2.1, 1), (3.0, 1), (4.1, 0))
        shift(p, 0, -5 * g - 4 * b, 2 * b, -7 * k + 4 * g)
        neck(p, *(v * b for v in (-10, 12, 36, 38, 26)))
        neck(p, *(v * g for v in (8, 6, 0, -6, -4)))
        spines(p, lambda i: 2.4 * keys(t - 0.07 * i, (0.9, 0), (1.4, 1.1), (1.7, 1), (2.8, 1), (3.6, 0)))
        vanes(p, -0.95 * f, 24 * f, 10 * f)
        tail(p, lambda i: ((2.2 - 0.1 * i) * k, 0))
        ribbons(p, lambda i: -6 * f, 0, 1.6 * f)
        stream(p, t / 4.4, 4, 1.2 * f)
        face(p, 0, 0, 0, 0.9 * bump(1.5, 1.9, 2.6, 3.0, t))
        for n in E.LEGS:
            grip(p, n, 0.8 * k)

    def one_wing_unfurl(p, t, u):
        """Watched, it turns out one wing for them to see: draws the beak down the leading edge of it, looks up to find out
        whether they are still looking, and folds it away."""
        k = keys(t, (0, 0), (0.95, 1.05), (1.25, 1), (3.2, 1), (4.3, 0))
        f = keys(t, (0.2, 0), (1.2, 1.05), (1.5, 1), (3.0, 1), (4.0, 0))
        unfold(p, 1, k, 0.94 * f, (0.90, 0.36, -0.22), (0, -1, 0.35))
        run = ease(1.2, 2.4, t)
        a = bump(0.5, 1.15, 2.35, 2.6, t)
        who = bump(2.4, 2.62, 3.1, 3.7, t)
        neck(p, *(v * a for v in (10, 14, 2, -4, 18)), y=[-(16 + 4 * run) * a, -(22 + 4 * run) * a, -(26 - 6 * run) * a, -(26 - 14 * run) * a, -(22 - 20 * run) * a], z=[0, 0, 0, 0, -10 * a])
        neck(p, 0, 0, 0, 2 * a * math.sin(TAU * 3 * t), 3 * a * math.sin(TAU * 3 * t))
        neck(p, *(v * who for v in (-6, -4, 0, 4, 4)), z=[0, 0, 0, 0, -15 * who])
        shift(p, -4 * k, -1.5 * k, 0, 0, 3 * k, -4 * k)
        spines(p, lambda i: 2.2 * bump(2.4 + 0.05 * i, 2.6 + 0.05 * i, 3.1, 3.7, t) - 0.4 * a)
        face(p, 4 * a, 0, 0.8 * who, 0.4 * a)
        tail(p, lambda i: (0, 1.8 * k))
        stream(p, t / 4.4, 4, 0.6 * k)

    def slip(sx):
        def fn(p, t, u):
            """In the air, beside someone who glides: slides over on to that side until its belly is to them, ribbons flung out,
            the head staying level and looking straight at them; hangs there; and slides back."""
            k = keys(t, (0, 0), (0.35, -0.12), (1.15, 1.05), (1.45, 1), (2.1, 1), (3.1, -0.06), (3.4, 0))
            l = keys(t, (0.1, 0), (0.8, 1.05), (1.1, 1), (2.3, 1), (3.1, 0))
            p.rot("body", -4 * k, 0, 46 * sx * k)
            p.pos("root", 0, 5 * k, 0)
            neck(p, *(v * l for v in (-6, -6, 0, 4, 6)), y=[-v * sx * l for v in (10, 14, 18, 20, 18)], z=[0, 0, -6 * sx * k, -12 * sx * k, -20 * sx * k])
            p.both("wing_arm", 0, 0, -9 * k).both("wing_tip", 0, 0, -6 * k).both("primary", 0, 0, -14 * k)
            vanes(p, -0.2 * k, 10 * k, 8 * k)
            tail(p, lambda i: (-1.2 * k, 2.2 * sx * keys(t - 0.06 * i, (0.3, 0), (1.2, 1), (2.2, 0.6), (3.2, 0))))
            ribbons(p, 0, 0, 1.8 * k)
            spines(p, lambda i: 2.0 * bump(0.8 + 0.06 * i, 1.05 + 0.06 * i, 2.1, 2.8, t))
            face(p, 0, 0, 0.7 * l, 0.8 * bump(1.6, 1.68, 1.72, 1.86, t))
        return fn

    standing(st, E, dict(crest_perk=(3.6, crest_perk), veil_peek=(4.0, veil_peek), curtain_display=(4.4, curtain_display), one_wing_unfurl=(4.4, one_wing_unfurl)))
    anywhere(st, dict(left_sail=(3.5, slip(1)), right_sail=(3.5, slip(-1))))
    return st


# ---------------------------------------------------------------- the Eyas
def eyas():
    import eyrie_sovereign_anims as E
    import eyas_anims as Y
    from eyas_anims import brush, ears, spines, wag
    from eyrie_sovereign_anims import FORE, HIND, breathe, face, grip, neck, shift
    st = Y.Nestling("young_dragon", E.LEGS, without=("heart", "mace"))
    S = E.STAND.feet

    def hop(p, h, pitch=0.0):
        for leg in E.LEGS:
            p.step(leg, 0, h, 0, pitch)

    def flat_perk(p, t, u):
        """Someone! It is flat on the ground before it has thought about it, ears and all. An ear comes up. The other. Then the
        whole neck, as far as it goes, and the head tips over so far that it takes a step to stay up."""
        d = keys(t, (0, 0), (0.16, 1.1), (0.3, 1), (1.15, 1), (1.5, 0))
        up = keys(t, (1.15, 0), (1.42, 1.15), (1.6, 1), (2.7, 1), (3.2, 0))
        tip = keys(t, (1.7, 0), (1.95, 1.1), (2.1, 1), (2.6, 1), (3.0, 0))
        shift(p, -3 * tip, -13 * d + 3 * up, 5 * d, 3 * d - 7 * up, 0, -5 * tip)
        neck(p, *(v * d for v in (30, 20, 0, -14, -14)))
        neck(p, *(v * up for v in (-12, -12, -4, 8, 10)), y=[0, 0, 0, 5 * tip, 8 * tip], z=[3 * tip, 5 * tip, 8 * tip, 12 * tip, 34 * tip])
        l = keys(t, (0, 0), (0.12, -1.1), (0.62, -1.0), (0.74, 0.9), (1.15, 0.9), (1.4, 1.2), (2.7, 1.1), (3.2, 0))
        r = keys(t, (0, 0), (0.12, -1.1), (0.9, -1.0), (1.02, 0.9), (1.15, 0.9), (1.4, 1.2), (2.7, 1.1), (3.2, 0))
        ears(p, l, r, 0.7 * tip)
        spines(p, lambda i: 1.9 * bump(0.1 + 0.02 * i, 0.22 + 0.02 * i, 0.9, 1.5, t) + 1.2 * bump(1.2 + 0.02 * i, 1.4 + 0.02 * i, 2.5, 3.1, t))
        p.both("wing_arm", 0, 0, -20 * d - 8 * up).both("wing_fore", 0, -26 * d, 0)
        foot = bump(1.85, 2.0, 2.05, 2.2, t)
        p.step("fore_right", 5 * ease(1.85, 2.2, t) * (1 - ease(2.8, 3.1, t)), 6 * foot + 5 * bump(2.8, 2.95, 2.97, 3.1, t), 0, 20 * foot)
        E.tail(p, lambda i: (3 * up - 2 * d, 0))
        wag(p, lambda q: bump(2.0, 2.3, 2.7, 3.1, t) * math.sin(TAU * 3 * (t - q)))
        face(p, 0, 0, 1.0 * max(d, up), 0.4 * bump(0.1, 0.2, 0.5, 0.7, t))

    def bow_play(p, t, u):
        """Down on its elbows with its rump in the air, wings thrown open, the tail going; bounces there twice, all but takes
        off, and looks to see whether they have understood."""
        k = keys(t, (0, 0), (0.12, -0.2), (0.42, 1.1), (0.6, 1), (2.2, 1), (2.8, 0))
        b = bump(0.8, 0.9, 0.94, 1.08, t) + bump(1.14, 1.24, 1.28, 1.42, t)
        shift(p, 0, -9 * k + 5 * b, 9 * k, 19 * k - 4 * b)
        for f in FORE:
            p.step(f, 4 * k, 5 * b, -8 * k, 0)
            grip(p, f, -1.0 * k)
        neck(p, *(v * k for v in (-14, -14, -8, -2, -8)))
        o = bump(1.5, 1.7, 2.15, 2.5, t)
        neck(p, *(v * b for v in (6, 4, 0, -4, -10)), y=[0, 0, 0, 4 * o, 8 * o], z=[0, 0, 3 * o, 8 * o, 26 * o])
        p.both("wing_arm", 0, 0, (-44 - 16 * b) * k).both("wing_fore", 0, (-88 - 14 * b) * k, 0)
        for n, _ in E.FINGERS:
            p.both(n, 0, 58 * k, 0)
        E.tail(p, lambda i: ((9 - 0.8 * i) * k, 0))
        wag(p, lambda d: bump(0.3, 0.6, 2.1, 2.7, t) * math.sin(TAU * 3.2 * (t - d)), 1.4)
        ears(p, 1.1 * k - 0.9 * b, None, 0.5 * o)
        spines(p, lambda i: 0.9 * k)
        face(p, 15 * bump(0.35, 0.5, 1.4, 1.7, t), 0, 0.9 * k)

    def spring_play(p, t, u):
        """They jump: it can do that. A crouch, up on four stiff legs with its wings out, down; higher; down on its chin."""
        def air(a, b):
            v = (t - a) / (b - a)
            return 4 * v * (1 - v) if 0 < v < 1 else 0.0
        h = 15 * air(0.36, 0.78) + 25 * air(1.0, 1.58)
        c = bump(0, 0.24, 0.28, 0.38, t) + bump(0.78, 0.88, 0.92, 1.0, t)
        s = bump(1.58, 1.68, 1.85, 2.5, t)
        shift(p, 0, h - 8 * c - 11 * s, -2 * s, -7 * air(0.36, 0.78) - 9 * air(1.0, 1.58) + 4 * c + 12 * s, 0, 7 * air(1.0, 1.58))
        for leg in E.LEGS:
            p.step(leg, 2 * (h > 0) * min(1, h / 8), h, (-4 if leg in FORE else 4) * min(1, h / 12), 26 * min(1, h / 10))
        for f in FORE:
            p.step(f, 5 * s, 0, -5 * s)
        a = air(0.32, 0.82) + 1.15 * air(0.96, 1.62)
        flap = math.sin(TAU * 5 * t)
        p.both("wing_arm", 0, 0, (-52 - 22 * flap) * min(1, a)).both("wing_fore", 0, -96 * min(1, a), 0)
        for n, _ in E.FINGERS:
            p.both(n, 0, 62 * min(1, a), 0)
        neck(p, *(v * c for v in (12, 10, 4, -4, -8)))
        neck(p, *(v * min(1, a) for v in (-10, -8, -2, 4, 2)))
        who = bump(1.9, 2.05, 2.3, 2.6, t)
        neck(p, *(v * s for v in (26, 18, 0, -16, -22)), z=[0, 0, 0, 5 * who, 20 * who])
        ears(p, 0.8 * c - 1.1 * min(1, a) - 1.0 * bump(1.58, 1.66, 1.75, 1.9, t) + 1.1 * who)
        spines(p, lambda i: 1.4 * min(1, a) + 0.8 * s)
        E.tail(p, lambda i: (6 * min(1, a) - 3 * s, 0))
        brush(p, 0, 1.2 * min(1, a))
        face(p, 18 * min(1, a), 0, 0.9, 0.9 * bump(1.56, 1.62, 1.72, 1.85, t))
        wag(p, lambda d: bump(1.8, 2.0, 2.3, 2.6, t) * math.sin(TAU * 3 * (t - d)))

    def creep_scent(p, t, u):
        """Stretches its nose out at them, further, the hind feet staying where they are; sniffs, sniffs; something moves
        that was its own breath, and it is back where it began with everything on end."""
        k = keys(t, (0, 0), (0.6, 0.55), (0.8, 0.5), (1.25, 1), (1.75, 1), (1.88, -0.3), (2.3, -0.15), (2.9, 0))
        q = sum(bump(a, a + 0.06, a + 0.08, a + 0.16, t) for a in (0.95, 1.2, 1.4, 1.56))
        j = bump(1.75, 1.88, 2.1, 2.8, t)
        shift(p, 0, -6 * k - 4 * j, -10 * max(0, k) + 8 * j, 4 * k - 5 * j)
        p.step("fore_left", 0, 5 * bump(0.2, 0.4, 0.42, 0.62, t) + 9 * bump(1.76, 1.86, 1.95, 2.1, t), -9 * ease(0.2, 0.62, t) * (1 - ease(1.76, 2.0, t)), 0)
        p.step("fore_right", 0, 4 * bump(0.85, 1.0, 1.02, 1.2, t) + 9 * bump(1.76, 1.86, 1.95, 2.1, t), -7 * ease(0.85, 1.2, t) * (1 - ease(1.76, 2.0, t)), 0)
        neck(p, *(v * k for v in (32, 14, -10, -20, -10)))
        neck(p, 0, 0, -2 * q, -3 * q, -10 * q)
        neck(p, *(v * j for v in (-10, -8, 0, 6, 10)))
        ears(p, 0.9 * bump(0.1, 0.4, 1.7, 1.8, t) - 1.2 * bump(1.76, 1.84, 2.1, 2.5, t) + 0.8 * bump(2.4, 2.5, 2.7, 2.9, t))
        spines(p, lambda i: 2.2 * bump(1.75 + 0.01 * i, 1.85 + 0.01 * i, 2.2, 2.8, t))
        E.tail(p, lambda i: (-1.5 * max(0, k) + 7 * j, 0))
        brush(p, 0, 1.6 * j)
        p.both("wing_arm", 0, 0, -30 * j).both("wing_fore", 0, -44 * j, 0)
        face(p, 6 * q + 10 * j, 0, 1.0 * max(k, j))

    def left_wonder(p, t, u):
        """They are going: it takes one step after them, neck out, stops, one foot still up; the ears go down one at a time,
        and the head after them."""
        k = bump(0, 0.4, 1.2, 1.9, t)
        sad = bump(1.1, 1.9, 2.7, 3.5, t)
        shift(p, 0, 2 * k - 5 * sad, -6 * k, 3 * sad)
        neck(p, *(v * k for v in (18, 0, -12, -10, 2)))
        neck(p, *(v * sad for v in (24, 16, 6, 2, 12)), z=[0, 0, 2 * sad, 4 * sad, 12 * sad])
        f = bump(0.1, 0.35, 2.2, 2.6, t)
        p.step("fore_left", 0, 8 * f, -7 * f, 28 * f)
        grip(p, "fore_left", 0.7 * f)
        ears(p, 1.2 * bump(0, 0.2, 1.05, 1.3, t) - 1.0 * bump(1.05, 1.35, 2.8, 3.4, t), 1.2 * bump(0, 0.2, 1.5, 1.75, t) - 1.0 * bump(1.5, 1.8, 2.8, 3.4, t), 0.8 * sad)
        E.tail(p, lambda i: ((4 * k - 5 * sad) * (1 - 0.06 * i), 0))
        wag(p, lambda d: bump(0.1, 0.3, 0.9, 1.3, t) * math.sin(TAU * 2.4 * (t - d)))
        spines(p, lambda i: 0.8 * k - 0.4 * sad)
        face(p, 8 * bump(0.5, 0.62, 0.75, 1.0, t), 0, 0.9 * k - 0.6 * sad, 0.35 * sad)

    def small_greet(p, t, u):
        """To a grown one: makes itself as small as it goes, chin up under theirs, wings half out and shivering."""
        k = keys(t, (0, 0), (0.4, 1.06), (0.6, 1), (2.6, 1), (3.3, 0))
        q = bump(0.5, 0.7, 2.4, 2.9, t) * math.sin(TAU * 8 * t)
        shift(p, 0.8 * q, -12 * k, 2 * k, -4 * k, 0, 0.8 * q)
        neck(p, *(v * k for v in (-6, -14, -12, -10, -26)), z=[0, 0, 0, 0, 14 * k * wave(0.7 * t)])
        p.both("wing_arm", 0, 0, -22 * k + 5 * q).both("wing_fore", 0, -40 * k + 4 * q, 0)
        ears(p, -0.9 * k + 0.1 * q)
        face(p, 16 * bump(0.5, 0.7, 0.9, 1.1, t) + 16 * bump(1.3, 1.5, 1.7, 1.9, t), 0, 0.7 * k)
        E.tail(p, lambda i: (-2 * k, 0))
        wag(p, lambda d: 0.9 * bump(0.4, 0.7, 2.5, 3.1, t) * math.sin(TAU * 2.6 * (t - d)))
        spines(p, lambda i: -0.5 * k)

    def tumble(sx):
        def fn(p, t, u):
            """Flying beside someone: looks at them, forgets that it is flying, goes over on its side, legs everywhere, and has it back."""
            l = bump(0, 0.3, 0.95, 1.2, t)
            k = keys(t, (0.6, 0), (1.15, 1), (1.4, 1.02), (1.85, -0.35), (2.2, 0.12), (2.6, 0))
            a = bump(0.8, 1.1, 1.6, 2.2, t)
            neck(p, *(v * l for v in (-8, -8, 0, 4, 4)), y=[-v * sx * l for v in (14, 18, 22, 24, 30)], z=[0, 0, 0, 0, 18 * sx * l])
            p.rot("body", 5 * a, 0, 58 * sx * k)
            p.pos("root", 0, -11 * bump(0.8, 1.35, 1.45, 2.3, t), 0)
            Y.pedal(p, (3 * t) % 1, 1.9 * a)
            p.both("wing_arm", 0, 0, -24 * a).side("wing_fore", sx, 0, 28 * a, 0)
            E.tail(p, lambda i: (0, 4 * sx * keys(t - 0.05 * i, (0.6, 0), (1.1, 1), (1.7, -0.8), (2.5, 0))))
            ears(p, 1.0 * l - 1.0 * a + 1.0 * bump(1.9, 2.05, 2.3, 2.6, t))
            spines(p, lambda i: 1.7 * a)
            face(p, 20 * a, 0, 0.9 * max(l, a))
        return fn

    standing(st, E, dict(flat_perk=(3.3, flat_perk), bow_play=(2.9, bow_play), spring_play=(2.7, spring_play), creep_scent=(3.0, creep_scent),
                         left_wonder=(3.6, left_wonder), small_greet=(3.4, small_greet)))
    anywhere(st, dict(tumble_left_play=(2.7, tumble(1)), tumble_right_play=(2.7, tumble(-1))))
    return st


# ---------------------------------------------------------------- the Wyrm
def wyrm():
    import wyrm_anims as W
    st, N, SIDES, LEGS = W.st, W.N, W.SIDES, W.LEGS

    def link(i):
        return "body_%d" % i

    def hook_perk(p, t, u):
        """Someone new: the neck snaps back into a hook, frills out like a fan; then the head slides out at them by itself, over to
        one side, tongue going; and over to the other."""
        k = keys(t, (0, 0), (0.22, 1.12), (0.4, 1), (0.9, 1), (1.3, 0.25), (2.5, 0.2), (3.1, 0))
        a = keys(t, (0.95, 0), (1.3, 1), (1.75, 1), (2.05, -1), (2.5, -1), (3.0, 0))
        p.rot("neck_1", -40 * k, 14 * a).rot("neck_2", -16 * k, 10 * a).rot("head", 46 * k, -16 * a, 32 * a)
        for i in range(1, 5):
            p.rot(link(i), 0, -5 * a)
        along(p, N, lambda i: 26 * math.sin(min(math.pi, 0.42 * i)) * keys(t - 0.035 * i, (0, 0), (0.22, 1.1), (0.4, 1), (0.9, 0.9), (1.35, 0)))
        p.pos("root", 0, 2 * k, 3 * k)
        st.frills(p, 44 * k + 16 * abs(a))
        st.crests(p, 40 * k + 10 * abs(a))
        st.scales(p, 1, lambda v: 30 * keys(t - 0.5 * v, (0.08, 0), (0.26, 1), (0.5, 0.7), (1.1, 0)))
        st.whiskers(p, t, 5, back=-26 * bump(0.9, 1.3, 2.5, 3.0, t))
        st.taste(p, t, 1.32, 1.6, 2.1)
        st.lids(p, 0.9 * bump(0.6, 0.66, 0.7, 0.8, t))
        p.both("tail_fan", 0, 26 * k)
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=-20 * k, z=-14 * k)

    def ripple_greet(p, t, u):
        """Bows with the whole of itself: the nose goes down, and the bow runs on along it, link after link, until it has cracked
        the fan at the end."""
        d = keys(t, (0, 0), (0.2, -0.25), (0.65, 1.1), (0.9, 1), (1.5, 1), (2.2, 0))
        p.rot("neck_1", 34 * d).rot("neck_2", 10 * d).rot("head", 2 * d)
        for i in range(1, N + 1):
            a = 0.35 + 0.085 * i
            p.rot("spine_%d" % i, 30 * bump(a, a + 0.22, a + 0.4, a + 0.9, t))
        along(p, N, lambda i: (30 + 1.5 * i) * keys(t - 0.35 - 0.085 * i, (0, 0), (0.28, 1), (0.62, -1), (1.0, 0)))
        p.pos("root", 0, 3 * keys(t, (0.2, 0), (0.7, 1), (1.3, -0.6), (2.2, 0)), 0)
        p.rot("tail_tip", -30 * strike(1.75, 1.98, 2.5, t))
        p.both("tail_fan", 0, 34 * bump(1.7, 1.95, 2.3, 2.8, t))
        st.frills(p, -14 * d + 34 * bump(1.7, 1.95, 2.2, 2.7, t))
        st.crests(p, 22 * d)
        st.lids(p, bump(0.4, 0.7, 1.3, 1.6, t))
        st.whiskers(p, t, 4, back=20 * d)
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=34 * d, z=10 * d)

    def nose_taste(p, t, u):
        """Comes out at them nose first, tastes, tastes, makes a face of it, and has to sneeze: the neck goes up, and it all
        goes off, down to the tail."""
        k = keys(t, (0, 0), (0.55, 1), (1.35, 1.05), (1.7, 0))
        up = bump(1.35, 1.75, 1.85, 1.98, t)
        out = strike(1.8, 1.99, 2.7, t, 0.15)
        p.rot("neck_1", 20 * k - 26 * up + 30 * out).rot("neck_2", -6 * k - 14 * up + 14 * out).rot("head", -20 * k - 22 * up + 24 * out, 0, 10 * bump(1.0, 1.2, 1.4, 1.7, t))
        p.pos("neck_1", 0, 0, -3 * k)
        along(p, N, lambda i: math.sin(min(math.pi, 0.5 * i)) * (-8 * k + 20 * up - 24 * out))
        st.taste(p, t, 0.5, 0.78, 1.05, reach=5.5)
        st.whiskers(p, t * 1.5, 7 * k, back=-34 * k)
        st.frills(p, 14 * k - 20 * up + 46 * out)
        p.rot("jaw", 15 * up + 30 * strike(1.84, 1.98, 2.3, t))
        st.lids(p, 0.55 * bump(1.1, 1.3, 1.4, 1.6, t) + 1.0 * bump(1.6, 1.8, 2.1, 2.4, t))
        p.scale("throat", 1, 1 + 0.4 * up, 1)
        for i in range(1, N + 1):
            a = 1.88 + 0.022 * i
            p.rot("spine_%d" % i, 36 * strike(a, a + 0.12, a + 0.8, t))
            if i > 3:
                p.rot(link(i), 5 * strike(a, a + 0.12, a + 0.6, t) * (1 if i % 2 else -1))
        st.crests(p, 40 * out)
        p.pos("root", 0, 0, 5 * out)
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=-30 * out, z=-26 * out)
        p.both("tail_fan", 0, 40 * strike(2.1, 2.28, 2.8, t))

    def bob_play(p, t, u):
        """They jump; it goes up when they do, folded in a hoop, down again, and once more, higher."""
        a = keys(t, (0, 0), (0.18, -0.5), (0.5, 1), (0.85, -0.55), (1.25, 1.35), (1.7, -0.25), (2.3, 0))
        v = keys(t, (0, 0), (0.3, 1), (0.68, -1), (1.02, 1.2), (1.5, -1), (2.0, 0.2), (2.4, 0))
        p.pos("root", 0, 11 * a, 0)
        p.rot("root", -14 * v)
        p.rot("neck_1", -12 * v).rot("head", 12 * v, 0, 16 * bump(1.6, 1.85, 2.1, 2.4, t))
        along(p, N, lambda i: -46 * (i / N) ** 0.6 * keys(t - 0.035 * i, (0, 0), (0.3, 1), (0.68, -1), (1.02, 1.2), (1.5, -1), (2.0, 0.2), (2.4, 0)))
        st.frills(p, 24 * abs(v))
        st.crests(p, 20 * abs(v))
        p.rot("jaw", 12 * bump(0.2, 0.4, 1.4, 1.8, t))
        for kind, sx, ph in LEGS:
            p.side(kind, sx, x=26 * wave(1.7 * t, ph) * bump(0, 0.2, 1.7, 2.2, t), z=-16 * bump(0, 0.2, 1.7, 2.2, t))
        p.both("tail_fan", 0, 24 * abs(v))
        st.whiskers(p, t * 2, 8)

    def behind_peek(p, t, u):
        """Stared at, it puts its own back between them: bends round until its face is behind its flank, and after a moment an
        eye comes up over the scales."""
        k = keys(t, (0, 0), (0.7, 1.05), (1.0, 1), (2.6, 1), (3.5, 0))
        o = keys(t, (1.25, 0), (1.55, 1.1), (1.7, 1), (2.15, 1), (2.3, 0), (2.45, 0), (2.7, 0.8), (3.3, 0))
        for i in range(1, 8):
            p.rot(link(i), 0, -19 * k)
        p.rot("neck_1", 16 * k - 22 * o, 46 * k).rot("neck_2", 12 * k - 14 * o, 42 * k).rot("head", 8 * k + 14 * o, 26 * k, 18 * o)
        st.frills(p, -16 * k + 34 * o)
        st.crests(p, 30 * o)
        st.scales(p, 1, lambda v: 22 * k * max(0, 1 - 2 * v))
        st.lids(p, 0.5 * k * (1 - min(1, o)))
        st.tuck(p, 0.4 * k)
        for i in range(9, N + 1):
            p.rot(link(i), 0, 5 * k * wave(0.9 * t, 0.06 * i))

    def yield_greet(p, t, u):
        """To one much older: rolls half over in the air, throat turned up, neck drawn aside, and holds still."""
        k = keys(t, (0, 0), (0.7, 1.05), (1.0, 1), (2.3, 1), (3.1, 0))
        p.rot("root", 6 * k, 0, 62 * k)
        p.pos("root", 0, -7 * k, 0)
        p.rot("neck_1", 18 * k, -22 * k).rot("neck_2", 10 * k, -18 * k).rot("head", -26 * k, -8 * k, -14 * k)
        for i in range(1, N + 1):
            p.rot(link(i), 1.2 * k, (5 if i < 7 else -3) * keys(t - 0.03 * i, (0, 0), (0.8, 1), (2.3, 1), (2.8, 0)))
        st.frills(p, -18 * k)
        st.lids(p, 0.6 * k)
        st.whiskers(p, t, 3, back=26 * k)
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=30 * k, z=14 * k)

    anywhere(st, dict(hook_perk=(3.2, hook_perk), ripple_greet=(2.9, ripple_greet), nose_taste=(2.9, nose_taste), bob_play=(2.5, bob_play),
                      behind_peek=(3.6, behind_peek), yield_greet=(3.2, yield_greet)))
    return st


# ---------------------------------------------------------------- the Elder Wyrm
def elder():
    import elder_wyrm_anims as W
    from elder_wyrm_anims import brows, neck
    st, N, FREE, LEGS = W.st, W.N, W.FREE, W.LEGS

    def sail_heed(p, t, u):
        """Notices them, in its own time: one brow, then the other; the head draws back over its shoulders; and the sail goes up
        behind it, a scale at a time, all the way to the tail."""
        k = keys(t, (0.35, 0), (1.5, 1.05), (1.9, 1), (3.2, 1), (4.5, 0))
        neck(p, (-24 * k, -18 * k, -6 * k)).rot("head", 38 * k, 0, 12 * bump(2.0, 2.4, 3.0, 3.6, t))
        brows(p, 30 * bump(0, 0.25, 3.0, 3.6, t), 1)
        brows(p, 30 * bump(0.55, 0.8, 3.0, 3.6, t), -1)
        for i in range(1, N + 1):
            a = 1.0 + 0.075 * i
            p.rot("spine_%d" % i, 44 * keys(t - a, (0, 0), (0.35, 1.15), (0.6, 1), (1.1, 1), (1.9, 0)))
        along(p, N, lambda i: 22 * math.sin(math.pi * min(1, (i - FREE + 1) / 9)) * keys(t - 0.045 * i, (0.6, 0), (1.6, 1), (2.6, 0.9), (3.6, 0)), FREE)
        st.crests(p, 36 * k)
        st.frills(p, 34 * bump(0.9, 1.3, 3.0, 3.8, t))
        st.whiskers(p, t / 2, 6, back=-20 * k, lift=-10 * k)
        st.mane(p, t / 2, 4 * k, out=16 * k)
        st.fins(p, -20 * k)
        p.both("tail_fan", 0, 30 * bump(2.4, 2.9, 3.4, 4.4, t))
        p.scale("throat", 1, 1 + 0.35 * k, 1)

    def antler_greet(p, t, u):
        """Bows its antlers to them: the neck goes down like a tree, slowly and all the way, eyes shut, the mane falling forward
        over it; a long breath; and up."""
        k = keys(t, (0, 0), (0.5, -0.12), (1.9, 1.04), (2.3, 1), (3.2, 1), (4.7, 0))
        l = keys(t, (0.4, 0), (2.2, 1.1), (2.7, 1), (3.3, 1), (4.9, 0))
        neck(p, (24 * k, 10 * k, -6 * k)).rot("head", -10 * l)
        for i in range(FREE, N + 1):
            p.rot("body_%d" % i, (1.9 if i < 9 else -1.2) * keys(t - 0.05 * i, (0.3, 0), (1.9, 1), (3.0, 1), (4.0, 0)))
            p.rot("spine_%d" % i, 26 * bump(1.4 + 0.05 * i, 1.8 + 0.05 * i, 2.6 + 0.05 * i, 3.5 + 0.05 * i, t))
        st.lids(p, bump(1.0, 1.7, 3.0, 3.5, t))
        brows(p, 12 * k)
        st.frills(p, 20 * l)
        st.crests(p, 28 * k)
        st.mane(p, t / 2.5, 3 * k, lift=-22 * l, out=10 * l)
        st.whiskers(p, t / 2.5, 4, lift=-26 * l)
        for kind, sx, _ in LEGS:
            if kind == "foreleg":
                p.side(kind, sx, x=30 * k, z=8 * k).side(kind + "_low", sx, x=-22 * k)
        p.both("tail_fan", 0, 26 * bump(2.2, 2.7, 3.2, 4.4, t))
        p.scale("throat", 1, 1 + 0.4 * bump(2.4, 3.0, 3.3, 4.2, t), 1)

    def whisker_scent(p, t, u):
        """Feels them over with its whiskers, which come forward all by themselves; draws in the smell, and thinks about it with
        its head on one side and its eyes shut."""
        k = keys(t, (0, 0), (0.95, 1.03), (1.2, 1), (2.2, 1), (3.0, 0))
        q = bump(0.6, 1.0, 2.0, 2.5, t)
        neck(p, (18 * k, 8 * k, -8 * k)).rot("head", -14 * k)
        for sx, s in W.SIDES:
            for stem in ("whisker_", "barbel_"):
                for j in range(3):
                    n = stem + s + ("" if j == 0 else "_%d" % (j + 1))
                    if n in st.rig.bones:
                        p.rot(n, 9 * q * wave(0.9 * t, 0.2 * j + (0.5 if sx > 0 else 0)), (34 - 9 * j) * q * sx + 9 * q * wave(1.1 * t, 0.2 * j) * sx, 0)
        b = bump(1.5, 2.1, 2.2, 2.6, t)
        p.scale("throat", 1 + 0.15 * b, 1 + 0.55 * b, 1)
        th = keys(t, (2.4, 0), (3.1, 1), (3.9, 1), (4.7, 0))
        neck(p, (-10 * th, -8 * th, -2 * th), (5 * th, 6 * th, 7 * th), (0, 3 * th, 5 * th)).rot("head", 10 * th, 9 * th, 24 * th)
        st.lids(p, 0.5 * bump(1.4, 1.9, 2.3, 2.6, t) + 0.95 * bump(2.6, 3.1, 3.8, 4.2, t))
        brows(p, 26 * bump(3.9, 4.05, 4.3, 4.7, t))
        st.frills(p, 16 * q - 12 * th)
        st.mane(p, t / 2.4, 4 * k)
        for i in range(FREE, 10):
            p.rot("body_%d" % i, -1.2 * k, 1.5 * th)
        p.rot("jaw", 5 * q)

    def eyes_wonder(p, t, u):
        """Stared at, it goes to some trouble to look back: the head laid over right, then left, a good long time each, one eye
        shut and then the other, as if they might be nearer in one of them."""
        a = keys(t, (0.1, 0), (0.95, 1), (1.9, 0.96), (2.75, -1), (3.7, -0.96), (4.6, 0))
        k = bump(0, 0.8, 3.7, 4.7, t)
        neck(p, (6 * k, 0, -8 * k), (7 * a, 5 * a, 0), (6 * a, 9 * a, 10 * a)).rot("head", 2 * k, -10 * a, 26 * a)
        for (sx, s), (x, y) in zip(W.SIDES, ((1.1, 1.75), (2.95, 3.6))):
            shut = bump(x, x + 0.18, y, y + 0.22, t)
            p.scale("eye_" + s, 1, 1 - 0.88 * shut, 1)
            brows(p, -10 * shut, sx)
            brows(p, 26 * shut, -sx)
        st.frills(p, 14 * k)
        st.mane(p, t / 2.4, 5 * k)
        st.whiskers(p, t / 2.4, 8 * k, back=-10 * k)
        for i in range(FREE, 12):
            p.rot("body_%d" % i, 0, -1.5 * keys(t - 0.05 * i, (0.3, 0), (1.2, 1), (2.1, 0.9), (3.0, -1), (3.9, -0.9), (4.7, 0)))
        st.taste(p, t, 1.35, 3.2, reach=5)

    def spread_sail(p, t, u):
        """Someone glides by: every fin, frill and scale it has is let out to the wind like washing, and it leans on it, head
        round to see them go."""
        k = keys(t, (0, 0), (0.9, 1.08), (1.3, 1), (2.8, 1), (4.0, 0))
        for i in range(1, N + 1):
            r = keys(t - 0.045 * i, (0, 0), (0.8, 1.12), (1.2, 1), (2.2, 1), (3.0, 0))
            p.rot("spine_%d" % i, 40 * r + 5 * r * wave(1.6 * t, 0.09 * i))
            if "fin_left_%d" % i in st.rig.bones:
                p.rot("fin_left_%d" % i, 0, 0, -34 * r + 8 * r * wave(1.6 * t, 0.1 * i)).rot("fin_right_%d" % i, 0, 0, 34 * r - 8 * r * wave(1.6 * t, 0.1 * i))
        neck(p, (-14 * k, -10 * k, -4 * k), (4 * k, 4 * k, 4 * k)).rot("head", 14 * k, 5 * k, -10 * k)
        st.frills(p, 40 * k)
        st.crests(p, 40 * k)
        st.mane(p, 1.2 * t, 8 * k, lift=26 * k, out=14 * k)
        st.whiskers(p, 1.2 * t, 8 * k, back=26 * k)
        st.lids(p, 0.5 * bump(1.2, 1.8, 2.6, 3.2, t))
        p.both("tail_fan", 0, 38 * bump(0.9, 1.5, 2.8, 3.8, t))
        for kind, sx, _ in LEGS:
            p.side(kind, sx, x=(-24 if kind == "foreleg" else 16) * k, z=-24 * k)

    anywhere(st, dict(sail_heed=(4.6, sail_heed), antler_greet=(5.0, antler_greet), whisker_scent=(4.8, whisker_scent), eyes_wonder=(4.8, eyes_wonder), spread_sail=(4.1, spread_sail)))
    return st


# ---------------------------------------------------------------- a Wyrm's shadow
def shadow():
    """Its own glide goes on under each (GeckoLib plays these in place of it, so they hold all of it): beats of 2.4 s, damped by
    `still`, with the move added."""
    import wyrm_shadow as W
    from types import SimpleNamespace

    def over_glide(L, still, mods):
        b = W.fly(L, 20, beats=L / 2.4, undulate=3.0, bob=0.55, tail=7)
        out = {}
        for bone in set(b) | set(mods):
            out[bone] = {}
            for ch in set(b.get(bone, {})) | set(mods.get(bone, {})):
                f, g = b.get(bone, {}).get(ch), mods.get(bone, {}).get(ch)
                rest = 1.0 if ch == "scale" else 0.0
                out[bone][ch] = lambda t, f=f, g=g, rest=rest: [
                    (x * (1 - still(t)) if f else rest) + y for x, y in zip(f(t) if f else (0, 0, 0), g(t) if g else (0, 0, 0))]
        return W.clip(L, out, loop=False)

    def skirts(lift, ahead=lambda t, i: 0.0):
        """lift(t, i): degrees each panel stands up; ahead: how far it is swept forward."""
        m = {}
        for i in range(5):
            m["skirt_left_%d" % (i + 1)] = {"rotation": lambda t, i=i: [0, -ahead(t, i), -lift(t, i)]}
            m["skirt_right_%d" % (i + 1)] = {"rotation": lambda t, i=i: [0, ahead(t, i), lift(t, i)]}
        return m

    def flat_heed():
        """Someone below: it stops in the middle of a beat and lies on the air as flat and thin as a leaf, only its hems
        trembling, and the head turns over one way and then the other to see."""
        k = lambda t: bump(0.1, 0.45, 2.4, 3.0, t)
        a = lambda t: keys(t, (0.6, 0), (0.95, 1), (1.5, 1), (1.85, -1), (2.35, -1), (2.8, 0))
        m = skirts(lambda t, i: k(t) * (5 + 2.5 * math.sin(TAU * 5 * t - 1.2 * i)), lambda t, i: k(t) * (3 - i) * 5)
        m["root"] = {"rotation": lambda t: [-9 * k(t), 0, 12 * a(t)], "position": lambda t: [0, 1.5 * k(t), 0]}
        m["head"] = {"rotation": lambda t: [20 * k(t), 24 * a(t), -30 * a(t)]}
        m["jaw"] = {"rotation": lambda t: [9 * k(t), 0, 0]}
        m["tail_1"] = {"rotation": lambda t: [14 * k(t), -10 * a(t - 0.15), 0]}
        m["tail_2"] = {"rotation": lambda t: [20 * k(t), -18 * a(t - 0.25), 0]}
        return over_glide(3.2, k, m)

    def bell_greet():
        """A bow: it lets its skirts fall round it until it hangs in the air like a bell, head down on its breast; turns once
        a little; and they open again from the front to the back."""
        k = lambda t, d=0.0: keys(t - d, (0, 0), (0.2, -0.15), (0.95, 1.06), (1.3, 1), (2.2, 1), (3.0, 0))
        m = skirts(lambda t, i: -64 * k(t, 0.05 * i), lambda t, i: 10 * k(t, 0.05 * i))
        m["root"] = {"rotation": lambda t: [-34 * k(t), 0, 6 * k(t) * math.sin(TAU * 0.6 * t)], "position": lambda t: [0, -2.5 * k(t), 0]}
        m["head"] = {"rotation": lambda t: [74 * k(t), 0, 0]}
        for i in range(1, 5):
            m["body_%d" % (i + 1)] = {"rotation": lambda t, i=i: [-7 * k(t, 0.05 * i), 0, 0]}
        m["tail_1"] = {"rotation": lambda t: [-20 * k(t, 0.15), 10 * k(t) * math.sin(TAU * 0.6 * t - 1), 0]}
        m["tail_2"] = {"rotation": lambda t: [-26 * k(t, 0.25), 18 * k(t) * math.sin(TAU * 0.6 * t - 2), 0]}
        return over_glide(3.4, lambda t: max(0, min(1, k(t))), m)

    def over_sail():
        """Beside someone who glides: goes right over on its back, belly to the sky, slides so, and on round."""
        r = lambda t: 360 * ease(0.3, 1.25, t) * 0.5 + 180 * ease(1.55, 2.5, t)
        k = lambda t: bump(0.1, 0.5, 2.1, 2.7, t)
        m = skirts(lambda t, i: 16 * k(t) + 10 * k(t) * math.sin(TAU * 1.2 * t - 0.7 * i), lambda t, i: -6 * k(t))
        m["root"] = {"rotation": lambda t: [0, 0, r(t)], "position": lambda t: [0, 5 * k(t), 0]}
        m["head"] = {"rotation": lambda t: [-12 * k(t), 0, 22 * bump(1.0, 1.25, 1.6, 1.9, t)]}
        m["jaw"] = {"rotation": lambda t: [16 * bump(1.0, 1.2, 1.5, 1.8, t), 0, 0]}
        m["tail_1"] = {"rotation": lambda t: [0, 26 * bump(0.4, 0.8, 1.0, 1.5, t) - 20 * bump(1.6, 2.0, 2.2, 2.7, t), 0]}
        m["tail_2"] = {"rotation": lambda t: [0, 34 * bump(0.5, 0.95, 1.1, 1.6, t) - 28 * bump(1.7, 2.1, 2.3, 2.8, t), 0]}
        return over_glide(3.0, lambda t: 0.7 * k(t), m)

    def hem_shiver():
        """Looked at too long: it draws itself in, long and narrow, and the shiver that lets it out again runs from the head to
        the end of the tail."""
        k = lambda t: bump(0, 0.5, 1.2, 1.7, t)
        s = lambda t, i: 26 * bump(1.2 + 0.09 * i, 1.4 + 0.09 * i, 1.7 + 0.09 * i, 2.2 + 0.09 * i, t) * math.sin(TAU * 4.5 * (t - 0.09 * i))
        m = skirts(lambda t, i: 40 * k(t) + s(t, i), lambda t, i: -16 * k(t))
        m["root"] = {"rotation": lambda t: [10 * k(t), 0, 0.25 * s(t, 1)], "position": lambda t: [0, -2 * k(t), 0]}
        m["head"] = {"rotation": lambda t: [16 * k(t), 0, 0.8 * s(t, 0)]}
        m["tail_1"] = {"rotation": lambda t: [-14 * k(t), 0.8 * s(t, 5), 0]}
        m["tail_2"] = {"rotation": lambda t: [-18 * k(t), 1.3 * s(t, 6), 0]}
        return over_glide(2.9, k, m)

    return SimpleNamespace(clips=dict(flat_heed=flat_heed(), bell_greet=bell_greet(), over_sail=over_sail(), hem_shiver=hem_shiver()))


MODELS = dict(cluster_dragon=sovereign, wild_dragon=ragwing, sky_dragon=veilwing, young_dragon=eyas, wyrm=wyrm, elder_wyrm=elder, wyrm_shadow=shadow)


def main():
    names = sys.argv[1:]
    if len(names) == 1:
        st = MODELS[names[0]]()
        animlib.write(names[0], st.clips)
        return
    for n in names or MODELS:  # each of the other scripts makes the Sovereign's its own as it is loaded: one at a time
        subprocess.run([sys.executable, os.path.abspath(__file__), n], check=True)


if __name__ == "__main__":
    main()
