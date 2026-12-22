#!/usr/bin/env python3
"""The face of the Wyrm's shadow (2026-12-22), laid over its hand-made model with detail_kit: eyes that can shut (bones
eye_left and eye_right, squashed by the life layer's blink), fangs, a shaped muzzle, brows and cheek spines.

Usage (repo root): python3 scripts/models/dragon_details.py && python3 scripts/glow-textures.py
Geo pixels, front toward -z, +x the creature's left. A cube's +X rotation tips its front down and its rear up; +Y swings
the rear of a cube on the left outward.
"""
from detail_kit import Details, eye, flat
from dragon_rig import horn as horn_chain
from mobgen import Material


def horn(root, tip, seed):
    """A spike growing back from its root (its front end) to its tip: paler toward the tip, with faint growth rings."""
    def fn(face, x, y, w, h, rng):
        t = {"up": 1 - y / max(1, h - 1), "down": y / max(1, h - 1), "east": 1 - x / max(1, w - 1), "west": x / max(1, w - 1),
             "south": 1.0, "north": 0.0}[face]
        n = rng.uniform(-6, 6) - (12 if int(t * 9) % 3 == 2 else 0)
        return tuple(a + (b - a) * t + n for a, b in zip(root, tip)) + (255,)
    return Material(root, fn=fn, seed=seed)


def wyrm_shadow():
    d = Details("wyrm_shadow", 128)
    ink = flat((34, 24, 54), var=4, edge=0.1, seed=21)
    pale = horn((86, 74, 104), (168, 158, 184), 22)
    iris = eye((150, 236, 222), (206, 255, 246), slit=(12, 8, 22))
    d.drop("head", [(-2.4, 4.4, -10.65), (1.3, 4.4, -10.65)])
    face = d.bone("face", "head", (0, 4, -6))
    face.cube((-1.3, 3.1, -14.3), (2.6, 1.5, 1.1), ink)  # a narrower nose
    for side, sx in (("left", 1), ("right", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        # eyes on the front corners, slanted, as it had them but with a pupil and a lid's worth of room
        e = d.bone("eye_" + side, "head", (2.3 * sx, 4.6, -10.2))
        e.cube((X(1.35, 1.5), 4.05, -11.0), (1.5, 1.1, 2.4), iris)
        face.cube((X(1.5, 1.6), 5.0, -11.3), (1.6, 0.6, 3.0), ink, rotation=(12, 0, 0), pivot=(2.2 * sx, 5.3, -9.6))
        face.cube((X(0.9, 0.5), 1.9, -14.0), (0.5, 1.4, 0.5), pale)  # hanging fangs
        face.cube((X(2.4, 0.6), 3.4, -7.4), (0.6, 0.5, 3.4), pale, rotation=(6, 30 * sx, 0), pivot=(2.6 * sx, 3.6, -7.2))
    d.write()


if __name__ == "__main__":
    wyrm_shadow()
