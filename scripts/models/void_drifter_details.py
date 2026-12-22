#!/usr/bin/env python3
"""The Void Drifter's finer parts, over its hand-made body (detail_kit): the large one is ten blocks long and was mostly
bare boxes. Scutes along its back edges, a row of lights down each flank, belly bars, barnacles round its knobs; feathered
gills behind the head that pump with its jaw, long feelers at the corners of its mouth, needle teeth, rays and a torn,
trailing hem on every fin, a keel comb on its head and tail, barbs on its filaments.

Nothing stands up where riders sit (body_2 and body_3 keep a clear middle). Safe to run again. Order: void_drifter_touchup.py,
this, scripts/look-textures.py's drifter(), scripts/glow-textures.py, void_drifter.py (the clips; it moves these parts too),
scripts/t17-mount-textures.py (the saddle shares the layout), scripts/etf-pack.py.

The body's bones that move: gill_<side>_1..3, feeler_<side>_a/b, hem_<side>_1..4, fan_hem_<side>, comb_head, comb_tail.
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from detail_kit import Details
from mobgen import Material, mix

R = random.Random(77)
DEEP, MID, RIM = (0x17, 0x38, 0x52), (0x23, 0x6E, 0x7C), (0x5A, 0xCB, 0xC4)


def shell(dark, light, seed):
    """Its chitin: near black violet, the edge toward the light caught pale."""
    def fn(face, x, y, w, h, rng):
        k = 0.15 + 0.35 * (face == "up") + rng.uniform(-0.08, 0.08)
        if (y == 0 or x == 0) and face != "down":
            k += 0.4
        return (*mix(dark, light, max(0.0, min(1.0, k))), 255)
    return Material(dark, fn=fn, seed=seed)


def torn(root, edge, seed, rays=3, cut=1.6, along="v"):
    """A thin membrane from its root to a ragged edge: veined, clear, brightest where it is thinnest."""
    def fn(face, x, y, w, h, rng):
        if face not in ("up", "down"):
            return (*edge, 120)
        out = (1 - (y + 0.5) / h) if face == "up" else (y + 0.5) / h  # 0 at the front of the sheet, 1 at its back
        if along == "w":
            out = (x + 0.5) / w
        across = x if along == "v" else y
        deep = 1 - cut * 0.2 * (0.5 + 0.5 * math.sin(across * 1.9 + seed * 2.3)) * (across % rays != 1)
        if out > deep:
            return (0, 0, 0, 0)
        c = mix(root, edge, out)
        a = 190 - 50 * out
        if across % rays == 1:
            c, a = mix(c, (200, 255, 246), 0.35), 225
        return (*c, int(a))
    return Material(root, fn=fn, seed=seed)


plate = [shell((30, 20, 52), (118, 96, 156), s) for s in range(3)]
violet = Material((128, 88, 168), var=9, edge=0.2, seed=5)
bone_ = Material((196, 184, 214), var=8, edge=0.15, seed=6)
light = Material((200, 255, 246), var=0, edge=0.0, seed=7)
socket = Material((18, 12, 32), var=4, edge=0.0, seed=8)
crust = Material((150, 112, 150), var=12, edge=0.3, seed=9)
hem = [torn(MID, RIM, s) for s in range(4)]
barb = Material((82, 170, 172, 215), var=12, edge=0.1, seed=12)
ray = Material((56, 124, 138), var=8, edge=0.1, seed=13)

# segment: half width of its shell, top, bottom, z from, z to, whether riders sit there
SEG = {1: (5.5, 6.5, 1.5, -9.3, -1.7, False), 2: (6.25, 6.7, 1.3, -2.3, 5.3, True), 3: (6.0, 6.5, 1.5, 4.7, 12.3, True), 4: (4.5, 6.1, 1.9, 11.7, 18.8, False)}
KNOBS = {1: [-5.5], 2: [-0.5, 3.0], 3: [7.5, 10.5], 4: [14.5]}
FIN = {1: (5.0, 11.2, -9.2, -1.8), 2: (5.75, 11.35, -2.2, 5.2), 3: (5.5, 10.5, 4.8, 12.2), 4: (4.0, 8.4, 11.8, 18.7)}  # root x, tip x, z from, z to
PIVOT = {1: (0, 4, -9), 2: (0, 4, -2), 3: (0, 4, 5), 4: (0, 4, 12)}


def build():
    d = Details("void_drifter", base_h=256)

    def at(b, p, size, mat, rot=(0, 0, 0), pivot=None):
        return b.box(p, size, mat, rotation=rot, pivot=pivot or p)

    for i, (hw, top, low, z0, z1, ridden) in SEG.items():
        b = d.bone(f"trim_{i}", f"body_{i}", PIVOT[i])
        L = z1 - z0
        for s in (1, -1):
            for k in range(4):  # scutes shingled along the edge of its back
                z = z0 + L * (k + 0.55) / 4
                at(b, (s * (hw - 0.35), top - 0.25, z), (1.9 - 0.15 * (k % 2), 0.6, L / 4 + 0.7), R.choice(plate), (-7, s * 6, s * -24))
            for k in range(3):  # and smaller ones down the flank
                z = z0 + L * (k + 0.8) / 3.6
                at(b, (s * (hw + 0.1), top - 1.7, z), (0.5, 1.5, L / 4), R.choice(plate), (0, s * -4, s * 5))
            for k in range(4):  # its lights
                z = z0 + L * (k + 0.5) / 4
                at(b, (s * (hw + 0.05), low + 0.9, z), (0.45, 1.0, 1.1), socket)
                at(b, (s * (hw + 0.2), low + 0.95, z), (0.45, 0.5 + 0.12 * (k % 2), 0.6), light)
        for k in range(3):  # belly bars
            z = z0 + L * (k + 0.6) / 3.3
            at(b, (0, low - 0.55, z), (hw * 1.35, 0.5, 1.0), bone_ if k == 1 else violet, (0, R.uniform(-3, 3), 0))
        for z in KNOBS[i]:  # barnacles round each knob
            for k in range(5):
                a, r = R.uniform(0, 6.28), R.uniform(1.7, 2.9)
                at(b, (r * math.cos(a), top - 0.05, z + 0.8 * r * math.sin(a)), (R.uniform(0.4, 1.1), R.uniform(0.3, 0.8), R.uniform(0.4, 1.1)), crust,
                   (R.uniform(-15, 15), R.uniform(0, 90), R.uniform(-15, 15)))

    # rays and hem on every fin; a hem hangs from the fin's back edge
    for i, (x0, x1, z0, z1) in FIN.items():
        for side, s in (("left", 1), ("right", -1)):
            fin = f"fin_{side}_{i}"
            b = d.bone(f"rays_{side}_{i}", fin, (s * (x0 + 0.2), 4, (z0 + z1) / 2))
            span = x1 - x0
            for k in range(4):
                z = z0 + 1.2 + (z1 - z0 - 1.8) * k / 3
                at(b, (s * (x0 + span * 0.47), 4.2, z), (span * 0.9, 0.2, 0.3), ray, (0, s * (10 - 8 * k), 0), (s * x0, 4.25, z))
            for k in range(3):  # claws of the leading edge
                at(b, (s * (x1 - 0.1), 3.95, z0 + 1.2 + 2.3 * k), (1.0, 0.45, 0.5), violet, (0, s * -28, 0))
            h = d.bone(f"hem_{side}_{i}", fin, (s * (x0 + span / 2), 3.95, z1 - 0.3))
            h.box((s * (x0 + span * 0.5), 3.95, z1 + 1.1), (span - 0.4, 0.25, 3.2), hem[i - 1])
            h.box((s * (x1 - 0.3), 3.95, z1 + 1.9), (0.5, 0.45, 4.6), violet, rotation=(0, s * 8, 0), pivot=(s * (x1 - 0.3), 3.95, z1))
            h.box((s * (x0 + span * 0.45), 3.95, z1 + 1.3), (0.4, 0.4, 3.4), ray)

    # gills: three feathers a side out of the seam behind the head
    for side, s in (("left", 1), ("right", -1)):
        for k, (y, z, up, L) in enumerate(((6.1, -8.9, 34, 6.4), (4.6, -9.2, 10, 7.4), (3.0, -8.9, -16, 5.8))):
            root = (s * 5.3, y, z)
            b = d.bone(f"gill_{side}_{k + 1}", "body_1", root, rotation=(0, s * -38, s * -up))
            b.box((s * (5.3 + L / 2), y, z), (L, 0.6, 0.6), violet)
            for j in range(5):
                x = 5.3 + L * (0.22 + 0.17 * j)
                f = 3.4 * (1 - 0.14 * j)
                at(b, (s * x, y, z + 0.2 + f / 2), (0.4, 0.3, f), barb, (0, s * 34, 0), (s * x, y, z))
                if j % 2 == 0:
                    at(b, (s * x, y + 0.2, z - 0.8), (0.35, 0.3, 1.7), barb, (0, s * -40, 0), (s * x, y, z))
            at(b, (s * (5.3 + L), y, z), (0.8, 0.8, 0.8), light)

    # the head: brow plates, a comb, temple spines, nostrils, needle teeth
    b = d.bone("trim_head", "head", (0, 4, -9))
    for s in (1, -1):
        for k in range(3):
            at(b, (s * (1.5 + 1.75 * k), 7.0 - 0.1 * k, -15.6 + 0.5 * k), (1.9, 0.6, 3.4 - 0.4 * k), plate[k], (5, s * -7 * k, s * -5))
        for k in range(3):
            at(b, (s * 5.7, 6.4 - 1.1 * k, -11.6 + 0.4 * k), (0.7, 0.7, 3.6 - 0.6 * k), bone_ if k else violet, (12 - 12 * k, s * 16, 0), (s * 5.4, 6.4 - 1.1 * k, -13))
        at(b, (s * 1.2, 5.3, -17.45), (0.8, 0.5, 0.5), socket)
        at(b, (s * 4.5, 5.7, -17.3), (2.4, 0.7, 0.9), plate[1], (0, s * 12, s * -8))
        for k in range(5):
            at(b, (s * (0.5 + 0.83 * k), 0.75, -16.35 + 0.1 * k), (0.35, 1.5 - 0.5 * (k % 2), 0.35), bone_, (-7, 0, s * -3 * k))
        at(b, (s * 5.35, 2.7, -12.3), (0.5, 1.0, 4.2), plate[2], (6, 0, 0))
    c = d.bone("comb_head", "head", (0, 6.9, -14.2))
    for k in range(4):
        h = (1.6, 2.5, 2.9, 2.2)[k]
        at(c, (0, 6.8 + h / 2, -14.4 + 1.35 * k), (0.45, h, 0.5), violet, (-24 - 6 * k, 0, 0), (0, 6.8, -14.4 + 1.35 * k))
        if k:
            at(c, (0, 6.8 + h * 0.38, -15.0 + 1.35 * k), (0.2, h * 0.7, 1.5), barb, (-24 - 6 * k, 0, 0), (0, 6.8, -14.4 + 1.35 * k))
    c = d.bone("comb_tail", "body_4", (0, 5.8, 16.4))
    for k in range(4):
        h = (2.2, 2.8, 2.4, 1.6)[k]
        at(c, (0, 5.7 + h / 2, 16.2 + 1.3 * k), (0.45, h, 0.5), violet, (-28 - 7 * k, 0, 0), (0, 5.7, 16.2 + 1.3 * k))
        if k:
            at(c, (0, 5.7 + h * 0.38, 15.6 + 1.3 * k), (0.2, h * 0.7, 1.5), barb, (-28 - 7 * k, 0, 0), (0, 5.7, 16.2 + 1.3 * k))

    # the jaw: a studded lip, and a long feeler at each corner of the mouth
    b = d.bone("trim_jaw", "jaw", (0, 2.5, -10))
    for s in (1, -1):
        for k in range(4):
            at(b, (s * 4.1, 0.9, -15.2 + 1.35 * k), (0.6, 0.9, 1.1), plate[k % 3], (0, 0, s * 9))
            at(b, (s * (0.6 + 1.0 * k), 0.75, -15.95), (0.8, 0.8, 0.4), plate[(k + 1) % 3])
        f = d.bone(f"feeler_{'left' if s > 0 else 'right'}_a", "jaw", (s * 3.9, 0.7, -15.4), rotation=(-22, s * -24, 0))
        f.box((s * 3.9, 0.7, -13.1), (0.55, 0.55, 5.0), violet)
        g = d.bone(f"feeler_{'left' if s > 0 else 'right'}_b", f, (s * 3.9, 0.7, -10.7))
        g.box((s * 3.9, 0.7, -8.0), (0.4, 0.4, 5.6), ray)
        at(g, (s * 3.9, 0.7, -5.0), (0.8, 0.8, 1.0), light)
        for k in range(3):
            at(f if k == 0 else g, (s * 4.4, 0.7, -12.4 + 2.6 * k), (1.1, 0.25, 0.4), barb, (0, s * -35, 0))

    # the tail fan's rays and its trailing hem
    b = d.bone("rays_fan", "tail_fan", (0, 4, 18))
    for s in (1, -1):
        for k in range(4):
            at(b, (s * (0.8 + 1.0 * k), 4.1, 23.2 - 0.5 * k), (0.35, 0.35, 8.4 - 0.9 * k), ray, (0, s * (5 + 6 * k), 0), (s * (0.6 + 0.5 * k), 4.1, 19))
        h = d.bone(f"fan_hem_{'left' if s > 0 else 'right'}", "tail_fan", (s * 3.4, 3.8, 24.6), rotation=(0, s * 14, 0))
        h.box((s * 3.4, 3.8, 27.6), (6.6, 0.25, 6.4), hem[1])
        h.box((s * 6.6, 3.8, 27.6), (0.4, 0.4, 7.4), violet)
        h.box((s * 1.0, 3.8, 27.6), (0.35, 0.35, 6.4), ray)
        h.box((s * 3.8, 3.9, 27.6), (0.3, 0.3, 6.8), ray)

    # barbs on its filaments
    for k, x in ((1, 1.6), (2, 0.0), (3, -1.6)):
        for part, z0, n in (("a", 22.2, 4), ("b", 29.0, 4 if k == 2 else 3)):
            b = d.bone(f"barbs_{k}_{part}", f"filament_{k}_{part}", (x, 3.4, 21 if part == "a" else 28))
            for j in range(n):
                f = 1.9 - 0.22 * j - 0.3 * (part == "b")
                for s in (1, -1):
                    at(b, (x + s * f / 2, 3.4, z0 + 1.7 * j), (f, 0.2, 0.4), barb, (0, s * -32, 0), (x, 3.4, z0 + 1.7 * j))

    # rays under the glide wings' membrane
    for side, s in (("left", 1), ("right", -1)):
        for name, x0, span, z0, L in ((f"fin_wing_{side}", 5.5, 7.0, -3.0, 7.0), (f"fin_wing_{side}_tip", 12.5, 5.0, -2.0, 5.6)):
            b = d.bone(f"rays_{name}", name, (s * x0, 3.2, z0))
            for k in range(3):
                at(b, (s * (x0 + span * 0.5), 3.4, z0 + 0.8 + 2.2 * k), (span * 0.96, 0.3, 0.35), ray, (0, s * (-4 - 8 * k), 0), (s * x0, 3.4, z0 + 0.8 + 1.6 * k))
    d.write()


if __name__ == "__main__":
    build()
