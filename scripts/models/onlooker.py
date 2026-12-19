"""The Onlooker (docs/19): one great eye about two blocks across. A pale, faintly veined eyeball that darkens toward
the back into the void-violet of a nerve; a violet iris with fine radial threads and a bright rim; a pupil that is a
hole into the void, black with a few faint stars in it; heavy dark lids of obsidian-violet chitin above and below
that narrow and widen but never close; and three thin glowing nerve threads trailing behind it, fading as they go.

Built round from thin slices along its line of sight (each an octagon: a square and a square turned 45 degrees), so
it reads round from the front, where players see it. The iris and pupil are their own stacked discs on the front, on
their own bones, so they can dilate, contract and swirl.

Clips: death (here); every other clip is scripts/models/onlooker_anims.py (run it after this script).
Run from the repo root: python3 scripts/models/onlooker.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

m = Model('onlooker', bounds=(3.0, 3.0, 1.0))

CY = 16.0   # the eye's centre, model pixels over its feet
R = 14.0    # its radius
FRONT = -10.6  # the sclera ends here; the iris stack makes the front of the dome


def sclera_fn(zc):
    """Pale eye-white with fine violet veins creeping back; darker and more violet toward the back (t: 0 front, 1 back)."""
    t = (zc - FRONT) / (R - FRONT)
    base = mix((232, 226, 240, 255), (92, 64, 132, 255), max(0.0, t - 0.35) / 0.65) if t > 0.35 else (232 - 10 * t, 226 - 12 * t, 240 - 4 * t, 255)

    def fn(face, x, y, w, h, rng):
        n = rng.uniform(-6, 6)
        col = [base[0] + n, base[1] + n, base[2] + n, 255]
        # veins: thin wandering lines, more toward the back half
        v = math.sin(x * 0.55 + y * 0.21 + zc * 0.7) * math.sin(y * 0.47 - x * 0.18 + zc)
        if abs(v) > 0.93 - 0.08 * t:
            col = list(mix(col, (150, 70, 190, 255), 0.55 + 0.3 * t))
        if rng.random() < 0.015:
            col = list(mix(col, (190, 150, 230, 255), 0.6))
        return tuple(col)
    return fn


def iris_fn(rim_dark=True):
    def fn(face, x, y, w, h, rng):
        if face != 'north':
            return (88, 40, 150, 255)
        cx, cy = (w - 1) / 2, (h - 1) / 2
        dx, dy = x - cx, y - cy
        rr = math.hypot(dx, dy) / max(1.0, min(cx, cy))
        a = math.atan2(dy, dx)
        thread = 0.5 + 0.5 * math.sin(a * 11 + rr * 3.0)
        col = mix((122, 52, 214, 255), (222, 172, 255, 255), thread * 0.8 * (1 - rr * 0.35))
        if rr > 0.86 and rim_dark:
            col = mix(col, (46, 14, 82, 255), 0.75)  # the limbal ring
        if rng.random() < 0.05:
            col = mix(col, (236, 210, 255, 255), 0.6)
        return col
    return fn


def iris_glow(face, x, y, w, h):
    if face != 'north':
        return None
    cx, cy = (w - 1) / 2, (h - 1) / 2
    rr = math.hypot(x - cx, y - cy) / max(1.0, min(cx, cy))
    if rr > 0.86:
        return None
    a = math.atan2(y - cy, x - cx)
    k = 0.5 + 0.5 * math.sin(a * 11 + rr * 3.0)
    v = int(120 + 120 * k * (1 - rr * 0.5))
    return (min(255, v + 40), int(v * 0.55), 255, 255)


def pupil_fn(face, x, y, w, h, rng):
    if rng.random() < 0.035:
        return (150, 120, 220, 255)  # a star far down the hole
    return (6 + rng.randint(0, 4), 2, 12 + rng.randint(0, 6), 255)


def pupil_glow(face, x, y, w, h):
    return None


def star_glow(face, x, y, w, h):
    # the same stars as pupil_fn cannot be read back here: a sparse fixed scatter instead
    return (170, 140, 255, 255) if (x * 7 + y * 13) % 23 == 0 else None


def lid_fn(face, x, y, w, h, rng):
    """Obsidian-violet chitin: dark, with fine lighter growth lines and a pale purpur rim on its edge."""
    n = rng.uniform(-6, 6)
    col = (104 + n, 74 + n, 132 + n, 255)
    if (x // 3 + y) % 4 == 0:
        col = mix(col, (70, 46, 98, 255), 0.45)  # fine creases across the lid
    if rng.random() < 0.03:
        col = (150, 110, 190, 255)
    return col


sclera_mats = {}
iris = Material((108, 48, 190), fn=iris_fn(), glow_fn=iris_glow)
iris_inner = Material((150, 90, 230), fn=iris_fn(False), glow_fn=iris_glow)
pupil = Material((6, 2, 14), fn=pupil_fn, glow_fn=star_glow)
glint = Material((250, 244, 255, 230), var=0, edge=0, glow=(255, 250, 255, 255))
lid = Material((104, 74, 132), fn=lid_fn)
lid_rim = Material((196, 160, 214), var=8, edge=0.1, specks=((hexc('e8d4f0'), 0.1),))
nerve = Material((150, 90, 220, 220), var=10, edge=0, glow=(190, 120, 255, 255))
nerve_tip = Material((200, 150, 255, 140), var=8, edge=0, glow=(150, 100, 230, 200))

root = m.bone('root', pivot=(0, CY, 0))
body = m.bone('body', root, pivot=(0, CY, 0))
eye = m.bone('eye', body, pivot=(0, CY, 0))

# The ball: slices along z from FRONT to the back, each an octagon on the sphere's profile.
SL = 1.8


def disc(bone, zc, r, d, mat, fine=False):
    """A round slice facing the front: a pixel-art circle of axis boxes, each a rectangle inscribed in the circle.
    Three boxes (a wide bar, a tall bar and a square) for small discs; five (two thin bars, two half bars and a
    square) for the ball itself, whose outline is the creature's silhouette."""
    parts = ((0.97, 0.26), (0.26, 0.97), (0.86, 0.52), (0.52, 0.86), (0.71, 0.71)) if fine else \
        ((0.92, 0.40), (0.40, 0.92), (0.72, 0.72))
    for (a, b) in parts:
        bone.box((0, CY, zc), (2 * r * a, 2 * r * b, d), mat)


z = FRONT
k = 0
while z < R - 0.2:
    d = min(SL, R - z)
    zc = z + d / 2
    r = max(1.5, math.sqrt(max(0.0, R * R - zc * zc)))
    disc(eye, zc, r, d, Material((230, 224, 238), fn=sclera_fn(zc), seed=k), fine=True)
    z += d
    k += 1

# The iris: a low dome of three discs on the front, then the pupil, on their own bones.
ib = m.bone('iris', eye, pivot=(0, CY, FRONT))
for (r, z0, z1, mat) in ((8.0, FRONT - 1.3, FRONT + 0.4, iris), (6.6, FRONT - 2.4, FRONT - 1.2, iris_inner), (5.0, FRONT - 3.2, FRONT - 2.3, iris_inner)):
    zc, d = (z0 + z1) / 2, z1 - z0
    disc(ib, zc, r, d, mat)
pb = m.bone('pupil', ib, pivot=(0, CY, FRONT - 3.2))
disc(pb, FRONT - 3.35, 2.6, 0.6, pupil)
gb = m.bone('glint', eye, pivot=(-2.8, CY + 2.9, FRONT - 3.5))
gb.box((-2.8, CY + 2.9, FRONT - 3.5), (1.4, 1.4, 0.2), glint)
gb.box((-1.6, CY + 1.9, FRONT - 3.5), (0.6, 0.6, 0.2), glint)

# The lids: heavy hoods of chitin over the top and bottom of the ball, hinged at its centre: a spherical cap a little
# bigger than the ball, cut off behind the middle, stepped in thin layers, with a pale rolled rim on the edge over the
# iris. At rest they leave the iris whole; they narrow and widen but never meet.
RL = R + 0.8
for name, sgn, edge in (('lid_top', 1, 7.0), ('lid_bottom', -1, 8.6)):
    lb = m.bone(name, eye, pivot=(0, CY, 0))
    dy = edge
    while dy < RL - 0.3:
        h = min(1.6, RL - dy)
        mid = dy + h / 2
        rr = math.sqrt(max(0.0, RL * RL - mid * mid))
        back = 0.5
        yc = CY + sgn * mid
        # a half-disc from above: a wide slab and a deeper narrow one round its front corners
        lb.box((0, yc, (-rr * 0.72 + back) / 2), (2 * rr * 0.93, h, rr * 0.72 + back), lid)
        if rr > 3:
            lb.box((0, yc, (-rr * 0.97 + back) / 2), (2 * rr * 0.66, h, rr * 0.97 + back), lid)
        dy += h
    rr0 = math.sqrt(RL * RL - edge * edge)
    lb.box((0, CY + sgn * (edge + 0.5), -rr0 * 0.97 + 1.3), (2 * rr0 * 0.55, 1.2, 2.4), lid_rim)
    lb.box((0, CY + sgn * (edge + 0.5), -rr0 * 0.72 + 1.3), (2 * rr0 * 0.84, 1.2, 2.4), lid_rim)

# The nerve trail: three thin threads from the back of the ball, four links each, fading and thinning as they go.
TRAILS = [(0.0, CY + 2.5), (-3.2, CY - 1.8), (3.2, CY - 1.8)]
SEG = 4.2
for i, (x, y) in enumerate(TRAILS):
    parent = eye
    zz = R - 1.0
    for j in range(4):
        b = m.bone(f'trail_{i + 1}_{j + 1}', parent, pivot=(x, y, zz))
        s = 1.4 - 0.25 * j
        b.box((x, y, zz + SEG / 2), (s, s, SEG), nerve if j < 2 else nerve_tip)
        parent, zz = b, zz + SEG


# Every clip but death: scripts/models/onlooker_anims.py.
a = m.anim('death', 1.0, loop='hold')
# It shudders, the lids flare open, the pupil swells to swallow the iris, then the whole eye falls in on the pupil.
a.rot('eye', (0, (0, 0, 0)), (0.1, (6, -4, 3)), (0.2, (-5, 5, -4)), (0.3, (4, -3, 2)), (0.45, (0, 0, 0)))
a.scale('pupil', (0, (1, 1, 1)), (0.35, (2.4, 2.4, 1)), (0.6, (2.9, 2.9, 1)), (1.0, (0.2, 0.2, 1)))
a.rot('lid_top', (0, (0, 0, 0)), (0.25, (-14, 0, 0)), (0.6, (-14, 0, 0)), (1.0, (10, 0, 0)))
a.rot('lid_bottom', (0, (0, 0, 0)), (0.25, (14, 0, 0)), (0.6, (14, 0, 0)), (1.0, (-10, 0, 0)))
a.scale('eye', (0, (1, 1, 1)), (0.55, (1.04, 1.04, 1.04)), (0.85, (0.45, 0.45, 0.45)), (1.0, (0.02, 0.02, 0.02)), lerp='linear')
a.pos('root', (0, (0, 0, 0)), (1.0, (0, -4, 0)))

m.write()
