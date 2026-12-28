#!/usr/bin/env python3
"""What the Sovereign and the Ragwing strike with while they are down on open ground (dragon/DragonGround.java): `maul`, their
jaws, and `buffet`, both wings. Their tail is the older `tail_slap`. Each draws itself up first, for most of a second, so
whoever stands there sees it coming, and lies over the pose it stands in (dragon_stage.py).

Usage (repo root): python3 scripts/models/dragon_ground.py [model ...]   (replaces only these clips; after the model's own script)
Then measure its hit boxes again (docs/05, "Hit boxes").
"""
import os
import subprocess
import sys

os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")

import animlib
from dragon_stage import Stage, bump, ease, ring, strike

BITE, BEAT = 1.0, 1.1  # seconds in that the jaws shut and the wings come down: DragonGround waits as long


def make(model, E, low):
    from eyrie_sovereign_anims import FINGERS, face, frills, grip, neck, shift, spines, tail
    st = Stage(model, E.LEGS)

    def maul(p, t, u):
        """1.7 s: the neck folds back on itself with the jaws coming open, hangs there, and is thrown out at BITE, low and long."""
        a, h = bump(0.05, 0.62, 0.84, BITE - 0.01, t), strike(0.84, BITE, 1.65, t)
        shake = 1.2 * ring(0.55, 7, 2.5, t) * a
        neck(p, *(v * a for v in (-20, -20, -2, 24, 22)), y=[shake] * 5)
        neck(p, *(v * h for v in (24 - 6 * low, 25 - 4 * low, 10, -12, -20)))
        shift(p, 0, 2.5 * a - 7 * h, 7 * a - 12 * h, -5 * a + 7 * h)
        for s in ("left", "right"):
            grip(p, "fore_" + s, 0.9 * a + 0.5 * h, a)
        face(p, 38 * bump(0.2, 0.7, 0.92, BITE + 0.01, t) + 6 * ring(BITE + 0.01, 5, 9, t), bump(0.05, 0.4, 1.2, 1.6, t), -a - 0.5 * h)
        frills(p, 1.4 * a - 0.5 * h)
        spines(p, lambda i: 1.3 * a)
        p.both("wing_arm", 0, 0, -9 * a - 5 * h)
        tail(p, lambda i: (2.4 * a - 2.8 * h, 0))

    def buffet(p, t, u):
        """1.9 s: rears off its forefeet, both wings hauled up out of their folds, held there; and they come down together at BEAT."""
        a, h = bump(0.05, 0.7, 0.92, BEAT, t), strike(0.92, BEAT, 1.85, t, 0.08)
        shift(p, 0, 6 * a - 7 * h, 6 * a - 4 * h, -14 * a + 6 * h)
        for sx, s in ((1, "left"), (-1, "right")):
            p.step("fore_" + s, 2 * a, 13 * a, -4 * a, 18 * a)
            grip(p, "hind_" + s, 0.8 * a, a)
        down = ease(0.92, BEAT + 0.02, t) - ease(1.3, 1.85, t)
        p.both("wing_arm", -6 * a + 10 * h, 0, -58 * a + 34 * down)
        p.both("wing_fore", 0, -46 * a - 62 * down, -6 * a + 8 * down)
        for i, (f, _) in enumerate(FINGERS):
            p.both(f, 0, -(8 + 4 * i) * a - (10 + 7 * i) * down, -6 * a + 9 * down)
        neck(p, *(v * a for v in (-4, -4, 4, 10, 12)))
        neck(p, *(v * h for v in (10, 8, 0, -8, -8)))
        tail(p, lambda i: (2 * a - 3 * h, 0))
        face(p, 5 * a + 16 * h, 0.8 * (a + h), -(a + 0.6 * h))
        frills(p, 1.4 * (a + 0.6 * h))
        spines(p, lambda i: 1.5 * (a + 0.5 * h))

    st.clip("maul", 1.7, maul, base=E.STAND, over=E.STAND)
    st.clip("buffet", 1.9, buffet, base=E.STAND, over=E.STAND)
    animlib.write(model, st.clips)


def main():
    names = sys.argv[1:]
    if names == ["cluster_dragon"]:
        import eyrie_sovereign_anims as E
        make("cluster_dragon", E, 0)
    elif names == ["wild_dragon"]:
        import ragwing_anims as E
        make("wild_dragon", E, 1)
    else:  # the Ragwing's script makes the Sovereign's its own as it is loaded: one at a time
        for n in names or ("cluster_dragon", "wild_dragon"):
            subprocess.run([sys.executable, os.path.abspath(__file__), n], check=True)


if __name__ == "__main__":
    main()
