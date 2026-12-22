#!/usr/bin/env python3
"""The faces and small parts of the Wyrm and the Wyrm's shadow (2026-12-22), laid over their hand-made models with detail_kit: eyes that can shut (bones
eye_left and eye_right, squashed by the life layer's blink and by the sleeping clips), a tongue, fangs, a shaped muzzle,
brows, cheek spines and chin barbs.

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


def wyrm():
    d = Details("wyrm", 256)
    hide = flat((52, 42, 78), var=5, edge=0.12, seed=11)
    dark = flat((20, 15, 32), var=3, edge=0.0, seed=12)
    jade = flat((160, 200, 188), var=7, edge=0.22, seed=13)
    fang = flat((236, 230, 206), var=4, edge=0.0, seed=14)
    ivory = horn((196, 186, 150), (240, 234, 210), 15)
    tongue = flat((190, 94, 198), var=6, edge=0.0, seed=16)
    iris = eye((190, 255, 240), (236, 255, 250))
    d.drop("head", [(-3.5, 9.3, -21.4), (3.15, 9.3, -21.4), (-1.4, 9.6, -27.35), (0.5, 9.6, -27.35)])
    face = d.bone("face", "head", (0, 8.6, -17))
    # a tapered nose in front of the blunt muzzle, with nostrils on its slope and a pale beak plate over it
    face.cube((-1.75, 7.3, -28.2), (3.5, 2.3, 1.4), hide)
    face.cube((-1.2, 9.5, -28.0), (2.4, 0.7, 3.2), jade, rotation=(8, 0, 0), pivot=(0, 9.8, -26.4))
    face.cube((-2.35, 7.0, -26.9), (4.7, 0.5, 8.2), dark)  # the mouth line
    for side, sx in (("left", 1), ("right", -1)):
        def X(x, w):
            return x if sx > 0 else -x - w
        e = d.bone("eye_" + side, "head", (3.2 * sx, 9.8, -20.65))
        e.cube((X(3.0, 0.5), 9.05, -21.95), (0.5, 1.6, 2.6), iris)
        face.cube((X(2.4, 1.3), 10.5, -22.9), (1.3, 0.8, 3.9), hide, rotation=(14, 0, 0), pivot=(3.0 * sx, 10.9, -20.6))  # brow
        face.cube((X(0.85, 0.7), 8.5, -28.45), (0.7, 0.6, 0.4), dark)  # nostril
        face.cube((X(1.55, 0.5), 6.0, -27.6), (0.5, 1.5, 0.6), fang)
        # a forward tine on each horn and a small spike behind the frill
        face.cube((X(1.65, 0.7), 12.6, -18.2), (0.7, 0.7, 2.6), ivory, rotation=(62, 0, 0), pivot=(2.0 * sx, 12.6, -17.6))
        face.cube((X(2.7, 0.7), 10.2, -18.6), (0.7, 0.7, 2.8), ivory, rotation=(12, 28 * sx, 0), pivot=(3.0 * sx, 10.5, -18.4))
    chin = d.bone("chin", "jaw", (0, 5.6, -25))
    for x, z, h in ((-0.35, -25.8, 2.2), (-0.35, -24.4, 1.6)):
        chin.cube((x, 5.7 - h, z), (0.7, h, 0.7), jade, rotation=(26, 0, 0), pivot=(0, 5.7, z + 0.35))
    # a thin forked tongue, wholly inside the mouth until a clip slides it out (flick, in wyrm.py)
    t = d.bone("tongue", "jaw", (0, 7.0, -21))
    t.cube((-0.4, 6.85, -26.0), (0.8, 0.25, 5.0), tongue)
    for sx in (1, -1):
        t.cube((0.0 if sx > 0 else -0.4, 6.86, -27.3), (0.4, 0.22, 1.6), tongue, rotation=(0, -16 * sx, 0), pivot=(0, 7, -26.0))
    d.write()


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
    wyrm()
    wyrm_shadow()
