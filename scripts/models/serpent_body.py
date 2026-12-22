"""Parts for the Wyrms: a long body in many short links, each with its own skin, plates, scales that stand up and a ribbon
fin that ripples, so that it bends like an eel and not like a train. wyrm.py and elder_wyrm.py put them together;
anim/motion/SerpentMotion bends them in the game: the body goes where its head has gone.

The spine runs back from the hips of the neck: body_1 .. body_n, then tail_tip; neck_1 .. neck_k and the head run forward.
Every link i carries spine_i (its back scales, which can stand up) and, where it has them, fin_left_i and fin_right_i.

Geo pixels, front toward -z, +x the creature's left; sx is 1 on the left side and -1 on the right.
"""
import math

from dragon_body import lit
from dragon_rig import ray
from mobgen import Material, mix, where

OVER = 1.7  # how far each link reaches forward into the one before it, so a bend never opens


def smooth(profile, u):
    """The (width, height) at u (0..1) along a list of (u, width, height)."""
    for (u0, w0, h0), (u1, w1, h1) in zip(profile, profile[1:]):
        if u <= u1:
            k = (u - u0) / (u1 - u0)
            k = k * k * (3 - 2 * k)
            return w0 + (w1 - w0) * k, h0 + (h1 - h0) * k
    return profile[-1][1:]


def ribbon(root, edge, seed, sx, glow=0.4, col=(0x3F, 0xE6, 0xD2), rays=3, cut=1.6):
    """Skin of a fin that lies out to one side (sx) of the body: dark at its root, thin and pale at its lit, waved edge,
    with rays running out through it."""
    def out(face, x, y, w, h):
        left, _, back = where(face, x, y, w, h)
        return (left if sx > 0 else 1 - left), back

    def gone(face, x, y, w, h):
        t, back = out(face, x, y, w, h)
        return (1 - t) * w < cut * abs(math.sin(math.pi * (back * h / rays + seed * 0.37))) and w > 2

    def fn(face, x, y, w, h, rng):
        if face not in ("up", "down"):
            return (0, 0, 0, 0)
        if gone(face, x, y, w, h):
            return (0, 0, 0, 0)
        t, back = out(face, x, y, w, h)
        n = rng.uniform(-4, 4) - (20 if y % rays == 0 else 0) * (1 - 0.6 * t) - (8 if face == "down" else 0)
        return (*(v + n for v in mix(root, edge, t ** 1.2)), 255)

    def g(face, x, y, w, h):
        if face not in ("up", "down") or gone(face, x, y, w, h):
            return None
        t, _ = out(face, x, y, w, h)
        return lit(col, glow * (0.12 + 0.88 * t ** 3))
    return Material(root, fn=fn, seed=seed, glow_fn=g)


def standing(root, edge, seed, glow=0.4, col=(0x3F, 0xE6, 0xD2), rays=2, cut=1.4):
    """The same for a fin that stands on edge: its free edge is the top."""
    def gone(y, x, h):
        return y < cut * abs(math.sin(math.pi * (x / rays / 1.5 + seed * 0.4))) and h > 2

    def fn(face, x, y, w, h, rng):
        if face not in ("east", "west") or gone(y, x, h):
            return (0, 0, 0, 0)
        t = 1 - y / max(1, h - 1)
        n = rng.uniform(-4, 4) - (20 if (x + y // 2) % rays == 0 else 0) * (1 - 0.6 * t)
        return (*(v + n for v in mix(root, edge, t)), 255)

    def g(face, x, y, w, h):
        if face not in ("east", "west") or gone(y, x, h):
            return None
        return lit(col, glow * (0.12 + 0.88 * (1 - y / max(1, h - 1)) ** 3))
    return Material(root, fn=fn, seed=seed, glow_fn=g)


class Look:
    """What a Wyrm is covered in."""

    def __init__(self, hide, fine, belly, plates, scales, fin, bone, sail=None):
        self.hide, self.fine, self.belly, self.plates, self.scales, self.fin, self.bone, self.sail = hide, fine, belly, plates, scales, fin, bone, sail


def link(m, i, parent, at, size, L, look, fin=0.0, scale=1.0, flank=True, sail=0.0, back=True):
    """One link of the body, growing back from `at`: a rounded trunk, belly plate, a shingled plate over its back, two
    along each flank, and its loose parts as bones of their own. sail: how high a fin of skin stands along its spine; back
    False leaves its back bare (a saddle goes there)."""
    x, y, z = at
    w, h = size
    b = m.bone("body_%d" % i, parent, at)
    b.cube([-w * 0.42, y - h / 2, z - OVER], [w * 0.84, h, L + OVER], look.hide)
    b.cube([-w / 2, y - h * 0.34, z - OVER * 0.8], [w, h * 0.66, L + OVER * 0.8], look.fine)
    b.cube([-w * 0.33, y - h / 2 - 0.55, z - 0.4], [w * 0.66, 1.1, L + 0.9], look.belly, rotation=[-5, 0, 0], pivot=[0, y - h / 2, z])
    if flank:
        for sx in (-1, 1):
            b.cube([sx * w * 0.5 - 0.35, y - h * 0.02, z + 0.2], [0.7, h * 0.36, L + 1.3], look.plates[i % 2], rotation=[0, 9 * sx, -16 * sx], pivot=[sx * w * 0.5, y + h * 0.2, z])
            b.cube([sx * w * 0.47 - 0.3, y - h * 0.36, z + 1.0], [0.6, h * 0.34, L + 0.9], look.plates[(i + 1) % 2], rotation=[0, 9 * sx, 12 * sx], pivot=[sx * w * 0.47, y - h * 0.2, z])
    s = m.bone("spine_%d" % i, b, (0, y + h / 2 - 0.3, z + 0.3))
    top = y + h / 2
    if back:
        s.cube([-w * 0.3, top - 0.5, z - 0.2], [w * 0.6, 0.9, L + 2.0], look.plates[i % 2], rotation=[9, 0, 0], pivot=[0, top, z])
        if scale > 0:
            k = scale * (0.86 + 0.28 * (i % 2))
            p = ray(s, (0, top + 0.1, z + 0.6), 4.0 * k, 1.5 * min(1, w / 5), look.scales[0], 34, 0, 1, h=2.0 * k)
            ray(s, tuple(a + (c - a) * 0.8 for a, c in zip((0, top + 0.1, z + 0.6), p)), 2.9 * k, 0.9 * min(1, w / 5), look.scales[1], 20, 0, 1, h=1.3 * k)
            if w > 4.4:
                for sx in (-1, 1):
                    ray(s, (w * 0.23 * sx, top - 0.3, z + 0.4), 3.2 * k, 0.9, look.scales[0], 24, 16, sx, h=1.2)
        if sail:
            s.cube([-0.1, top + 0.2, z - 0.2], [0.2, sail, L + 1.4], look.sail(i), rotation=[7, 0, 0], pivot=[0, top, z])
            ray(s, (0, top, z + 0.2), sail + 1.6, 0.5, look.bone, 62, 0, 1, h=0.6)
    if fin:
        for side, sx in (("left", 1), ("right", -1)):
            f = m.bone("fin_%s_%d" % (side, i), b, (sx * w * 0.48, y - h * 0.18, z))
            x0 = w * 0.48
            f.cube([x0 - 0.3 if sx > 0 else -x0 - fin + 0.3, y - h * 0.18 - 0.1, z - 0.2], [fin, 0.2, L + 0.6], look.fin(i, sx))
            f.cube([x0 - 0.3 if sx > 0 else -x0 - fin * 0.8 + 0.3, y - h * 0.18 - 0.25, z + 0.1], [fin * 0.8, 0.5, 0.6], look.bone, rotation=[0, -14 * sx, 0], pivot=[x0 * sx, y, z])
    return b


def neck_link(m, i, parent, a, b, size, look, mane=0.0):
    """One link of the neck, growing forward from a to b, with its own standing scales (crest_i) and throat plates."""
    w, h = size
    n = m.bone("neck_%d" % i, parent, a)
    L = math.hypot(b[1] - a[1], b[2] - a[2])
    pitch = math.degrees(math.atan2(b[1] - a[1], a[2] - b[2]))
    r = dict(rotation=[-pitch, 0, 0], pivot=list(a))
    x, y, z = a
    n.cube([-w * 0.42, y - h / 2, z - L - 0.8], [w * 0.84, h, L + 0.8 + OVER], look.hide, **r)
    n.cube([-w / 2, y - h * 0.34, z - L - 0.4], [w, h * 0.66, L + 0.4 + OVER], look.fine, **r)
    n.cube([-w * 0.33, y - h / 2 - 0.55, z - L - 0.2], [w * 0.66, 1.1, L + 1.2], look.belly, **r)
    c = m.bone("crest_%d" % i, n, (0, a[1] + h / 2 - 0.3, a[2] - L * 0.6))
    top = (0, a[1] + h / 2 + (b[1] - a[1]) * 0.6, a[2] - L * 0.6)
    c.cube([-w * 0.3, top[1] - 0.6, top[2] - 1], [w * 0.6, 0.9, L + 1.6], look.plates[i % 2], rotation=[9 - pitch, 0, 0], pivot=list(top))
    if mane:
        for k, (dx, l, p, yw) in enumerate(((0, 5.2, 40, 0), (0.24, 4.6, 30, 16), (-0.24, 4.6, 30, 16), (0.42, 3.9, 14, 30), (-0.42, 3.9, 14, 30))):
            sx = 1 if dx >= 0 else -1
            at = (dx * w, top[1] - 1.2 * abs(dx) * 2, top[2])
            q = ray(c, at, l * mane, 1.3, look.scales[0], p, yw, sx, h=1.5)
            ray(c, tuple(u + (v - u) * 0.82 for u, v in zip(at, q)), l * mane * 0.6, 0.8, look.scales[1], p - 14, yw, sx, h=0.9)
    return n


def feeler(m, name, parent, at, yaw, sx, segs, mats, pitch=-4):
    """A whisker in lengths that follow one another (bones name, name_2, name_3): each (length, width)."""
    p, par = at, parent
    for k, (l, w) in enumerate(segs):
        b = m.bone(name if k == 0 else "%s_%d" % (name, k + 1), par, p)
        a, c = math.radians(pitch * (1 + k * 0.8)), math.radians(yaw - 14 * k)
        b.cube([p[0] - w / 2, p[1] - w / 2, p[2]], [w, w, l + 0.3], mats[min(k, len(mats) - 1)], rotation=[pitch * (1 + k * 0.8), (yaw - 14 * k) * sx, 0], pivot=list(p))
        p = (p[0] + sx * math.sin(c) * math.cos(a) * l, p[1] + math.sin(a) * l, p[2] + math.cos(c) * math.cos(a) * l)
        par = b
