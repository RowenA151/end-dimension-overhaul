"""Shared by the dragons' build scripts (sky_dragon.py, young_dragon.py): horns built as chains of
segments, and painted skins that take a palette. Every dragon keeps the Eyrie Dragon's bone names, so its clips and life
layer hold; the pivots and shapes are each dragon's own.

Geo pixels, front toward -z, +x the creature's left. A cube growing back from its pivot: +X raises its rear end, and
+Y * sx swings the rear outward on side sx (1 left, -1 right).
"""
import math

from mobgen import Material


def seg_box(bone, a, b, size, mat, **kw):
    """A box from point a to point b (in the y-z plane, as along the neck), its length along the segment."""
    cy, cz = (a[1] + b[1]) / 2, (a[2] + b[2]) / 2
    dy, dz = b[1] - a[1], b[2] - a[2]
    ang = math.degrees(math.atan2(dy, -dz))  # + when b is above a: the box tips nose-up
    L = math.hypot(dy, dz)
    w, h, extra = size
    o = [-w / 2, cy - h / 2, cz - (L + extra) / 2]
    return bone.cube(o, [w, h, L + extra], mat, rotation=[-ang, 0, 0], pivot=[0, cy, cz], **kw)


def ray(bone, root, length, w, mat, pitch=0.0, yaw=0.0, sx=1, h=None):
    """A box growing back from root, raised by pitch and swung outward by yaw; returns where it ends."""
    x, y, z = root
    h = w if h is None else h
    bone.cube([x - w / 2, y - h / 2, z], [w, h, length], mat, rotation=[pitch, yaw * sx, 0], pivot=[x, y, z])
    a, b = math.radians(pitch), math.radians(yaw)
    return (x + sx * math.sin(b) * math.cos(a) * length, y + math.sin(a) * length, z + math.cos(b) * math.cos(a) * length)


def horn(bone, root, segs, mat, sx=1):
    """Segments (length, width, pitch, yaw) end to end from root, each starting a little inside the last."""
    at = root
    for length, w, pitch, yaw in segs:
        end = ray(bone, at, length, w, mat, pitch, yaw, sx)
        k = 1 - min(0.45, 0.35 * w / length)
        at = tuple(p + (q - p) * k for p, q in zip(at, end))
    return at


def hide(top, belly, seed, band=0, fleck=22, band_dark=30):
    """Mottled hide with a worn rim on every face; band: every that many texels a dark band crosses the back."""
    def fn(face, x, y, w, h, rng):
        base = belly if face == "down" else top
        k = 1.07 if face == "up" else 0.92 if face in ("east", "west") else 1.0
        n = rng.uniform(-6, 6)
        m = math.sin(x * 1.7 + y * 2.3 + w) * math.cos(x * 0.9 - y * 1.3 + h)
        n += -13 if m > 0.55 else 8 if m < -0.7 else 0
        if rng.random() < 0.04:
            n += fleck
        if band and face == "up" and y % band < 2:
            n -= band_dark
        if x == 0 or y == 0 or x == w - 1 or y == h - 1:
            n -= 9
        return (base[0] * k + n, base[1] * k + n, base[2] * k + n, 255)
    return Material(top, fn=fn, seed=seed)


def scutes(col, seed):
    """A belly in cross bands."""
    def fn(face, x, y, w, h, rng):
        n = rng.uniform(-5, 5) - (13 if y % 3 == 2 else 0)
        return (*(c + n for c in col), 255)
    return Material(col, fn=fn, seed=seed)


def horny(root, tip, seed):
    """Horn and claw, growing back from the root to a paler tip, with faint growth rings."""
    def fn(face, x, y, w, h, rng):
        t = {"up": 1 - y / max(1, h - 1), "down": y / max(1, h - 1), "east": 1 - x / max(1, w - 1), "west": x / max(1, w - 1),
             "south": 1.0, "north": 0.0}[face]
        n = rng.uniform(-5, 5) - (10 if int(t * 9) % 3 == 2 else 0)
        return (*(a + (b - a) * t + n for a, b in zip(root, tip)), 255)
    return Material(root, fn=fn, seed=seed)


def skin(lead, trail, seed, scallop=0.0, vein=6):
    """A wing panel shading from its leading edge to its trailing edge, veined; scallop cuts a smooth curve that many
    texels deep into the trailing edge."""
    def fn(face, x, y, w, h, rng):
        if face not in ("up", "down"):
            return (0, 0, 0, 0) if scallop and face == "south" else (*(c - 14 for c in lead), 255)
        back = y if face == "up" else h - 1 - y
        if scallop and back < scallop * math.sin(math.pi * (x + 0.5) / w):
            return (0, 0, 0, 0)
        t = 1 - back / max(1, h - 1)
        n = rng.uniform(-4, 4) - (13 if x % vein == 0 else 0) - (8 if face == "down" else 0)
        return (*(a + (b - a) * t + n for a, b in zip(lead, trail)), 255)
    return Material(lead, fn=fn, seed=seed)


def mirror(sx):
    """X(x0, w): a cube's x origin given for the left side, mirrored for the right (sx -1)."""
    return lambda x0, w: x0 if sx > 0 else -(x0 + w)
