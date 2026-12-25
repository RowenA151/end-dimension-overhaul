#!/usr/bin/env python3
"""The Shellward (2026-12-17; model and clips rebuilt 2026-12-18 to the Threshold Keeper's level): a small guard of the
Keeper's hall. The builders housed a Shellless Shulker in a box of the Keeper's stone (pale end stone, grey dressed
plates, violet seams that glow like the Keeper's own) and set it on four stubby jointed stone legs. One green Eye looks
out of the soft body when the lid lifts.

Bones (front toward -z, geo +x the creature's left):
  root > body (the box: floor, walls, corner pillars, the carved panel, the glowing seam ring under the lid)
    body > lid (hinged at the back top edge) > chain_l > chain_l2, chain_r > chain_r2 (broken binding chains)
    body > soft (the Shellless inside) > head > eye, brow, jaw; soft > tendril_l, tendril_r
    body > leg_XX > shin_XX > foot_XX for XX in fl, fr, bl, br (thigh, shin and a broad toed foot)
    body > shard (a corner of the front wall that breaks off in death), crack_front, crack_left (crack decals, hidden
    inside the walls until death moves them out)

Clips (every one written here; legs are solved by numeric IK over the real model, animcheck.Rig, so the feet stay put
whatever the box does). Base controller: dormant, settle (shutting down at its post), wake, idle, idle_peek,
idle_shift, idle_rattle, walk, run, brace (planted while it charges), death. Shell controller (lid and Shellless, over
the base): open, open_idle, close, charge, charge_hold, death. Actions: bash_windup, bash, bash_miss, fire, hurt_shut, hurt_open.
Textures: shellward.png, shellward_glowmask.png (the Eye, always lit) and shellward_seams.png (the seams, whose
brightness ShellwardRenderer drives: a faint pulse while dormant, bright while it charges).

Run from the repo root: python3 scripts/models/shellward.py
Directions in the JSON: +X pitches a forward-pointing part down (the lid, hinged at its back, opens on -X); +X swings
a hanging leg back; positions: +x toward the creature's left.
"""
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
from mobgen import ASSETS, Material, Model, hexc
from animcheck import Rig
from gaitlib import solve_path
from animlib import r3, write
from posekit import TAU, arrive, check_loop, clamp, pos, rot, scl, settle, ss, sst, window

M = "shellward"

# ---------------------------------------------------------------- palette
SEAM_DARK = (70, 30, 104, 255)
SEAM_GLOW = (196, 120, 255, 255)
EYE_GLOW = (120, 255, 190, 255)


def end_px(face, x, y, w, h, rng):
    """The Keeper's pale end stone: speckled darker, worn at the edges."""
    c = (220, 212, 156) if face == "up" else (202, 194, 140) if face != "down" else (150, 143, 102)
    n = rng.uniform(-7, 7)
    r = rng.random()
    if r < 0.09:
        n -= 34
    elif r < 0.13:
        n += 14
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 16
    return (c[0] + n, c[1] + n, c[2] + n * 0.9, 255)


def grey_px(face, x, y, w, h, rng):
    """Grey dressed stone plates, laid as bricks (the Keeper's armour plates)."""
    c = (152, 150, 152) if face == "up" else (136, 134, 138) if face != "down" else (98, 96, 100)
    n = rng.uniform(-6, 6)
    if face not in ("up", "down"):
        course = y // 3
        if y % 3 == 2 or (x + (2 if course % 2 else 0)) % 5 == 4:
            n -= 26
    elif (x + y) % 5 == 0 and rng.random() < 0.5:
        n -= 14
    if x == 0 or y == 0 or x == w - 1 or y == h - 1:
        n -= 18
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def carved(base_px, pattern, glow=SEAM_GLOW, dark=SEAM_DARK, glow2=None):
    """A stone material with lines cut into it that glow: pattern(face, x, y, w, h) -> 0 (plain), 1 (seam), 2 (the
    second glow, e.g. an eye's green)."""
    def fn(face, x, y, w, h, rng):
        k = pattern(face, x, y, w, h)
        if k == 1:
            return dark
        if k == 2:
            return (40, 110, 84, 255)
        return base_px(face, x, y, w, h, rng)

    def gfn(face, x, y, w, h):
        k = pattern(face, x, y, w, h)
        return glow if k == 1 else (glow2 or glow) if k == 2 else None
    return Material((200, 200, 200), fn=fn, glow_fn=gfn)


def side_seams(face, x, y, w, h):
    """Vertical seams down the side walls, as the Keeper's own."""
    if face in ("east", "west") and 0 < y < h - 1 and x in (2, w - 3):
        return 1
    return 0


def pillar_seam(face, x, y, w, h):
    return 1 if face in ("north", "south") and x == w // 2 and 1 <= y <= h - 3 else 0


def panel_glyph(face, x, y, w, h):
    """The Keeper's Eye cut into the front panel: an eye outline, its centre green."""
    if face != "north":
        return 0
    g = [".###.", "#.G.#", ".###."]
    if y < len(g) and x < len(g[0]):
        ch = g[y][x]
        return 1 if ch == "#" else 2 if ch == "G" else 0
    return 0


def boss_glyph(face, x, y, w, h):
    if face != "up":
        return 0
    g = [".##.", "#GG#", "#GG#", ".##."]
    ch = g[y % 4][x % 4]
    return 1 if ch == "#" else 2 if ch == "G" else 0


def lid_band(face, x, y, w, h):
    """A row of small carved notches round the lid's edge."""
    if face in ("north", "south", "east", "west") and y == 1 and x % 4 == 1:
        return 1
    return 0


def crack_px(seed):
    """A crack decal: dark branching lines, the rest transparent."""
    import random
    rr = random.Random(seed)
    lines = set()
    for _ in range(3):
        x, y = rr.randrange(2, 11), 0
        while y < 5:
            lines.add((x, y))
            if rr.random() < 0.3:
                lines.add((x + rr.choice((-1, 1)), y))
            x += rr.choice((-1, 0, 0, 1))
            y += 1

    def fn(face, x, y, w, h, rng):
        if face in ("north", "south", "east", "west") and (x, y) in lines:
            return (34, 28, 30, 255)
        return (0, 0, 0, 0)
    return Material((0, 0, 0, 0), fn=fn)


END = Material((210, 204, 150), fn=end_px)
GREY = Material((140, 140, 140), fn=grey_px)
GREY_D = Material(hexc("6f6d72"), var=8, edge=0.3, specks=((hexc("5a585e"), 0.2),))
IRON = Material(hexc("3c3f4a"), var=10, edge=0.3, specks=((hexc("5d6170"), 0.25),))
SLOT = Material(hexc("120e18"), var=2, edge=0)
SEAM = Material(SEAM_DARK, var=0, edge=0, glow=SEAM_GLOW)
FLESH = Material(hexc("e7d9a0"), var=8, blot=6, edge=0.2, specks=((hexc("cbb98a"), 0.15),))
FLESH_D = Material(hexc("b89a6e"), var=8, edge=0.2, specks=((hexc("957d49"), 0.15),))
TIP = Material(hexc("d7a3ad"), var=6, edge=0.2)
MOUTH = Material(hexc("3a1f2c"), var=4, edge=0.1)
EYE = Material(hexc("3fbf8c"), var=3, edge=0, glow=EYE_GLOW)
PUPIL = Material(hexc("0c2a20"), var=2, edge=0, glow=(30, 110, 80, 255))
CLAW = Material(hexc("2c2a30"), var=4, edge=0.1)

# ---------------------------------------------------------------- the model
HIP_Y, KNEE_Y, ANKLE_Y = 7.3, 4.3, 1.3
LEGS = {"fl": (5.0, -4.8), "fr": (-5.0, -4.8), "bl": (5.0, 4.8), "br": (-5.0, 4.8)}  # geo x, z of each leg
FRONT = ("fl", "fr")
TOE, HEEL = 3.1, 1.9  # sole ahead of / behind the ankle


def build():
    m = Model(M, bounds=(1.6, 1.6, 0.6))
    root = m.bone("root")
    body = m.bone("body", root, pivot=(0, HIP_Y, 0))
    body.box((0, 6.9, 0), (11, 0.8, 11), GREY_D)            # belly plinth
    body.box((0, 7.9, 0), (13, 1.2, 13), GREY)              # floor
    # walls (pale end stone, the sides seamed) between four grey corner pillars
    body.box((0, 9.55, -5.7), (10, 2.1, 1.4), END)          # front wall, lower course
    body.box((-1.2, 11.35, -5.7), (7.6, 1.5, 1.4), END)     # front wall, upper course (the shard is the rest)
    body.box((0, 10.3, 5.7), (10, 3.6, 1.4), END)
    side = carved(end_px, side_seams)
    for sx in (1, -1):
        body.box((sx * 5.7, 10.3, 0), (1.4, 3.6, 10), side)
    pil = carved(grey_px, pillar_seam)
    for sx in (1, -1):
        for sz in (1, -1):
            body.box((sx * 6.0, 9.65, sz * 6.0), (2.0, 5.5, 2.0), pil)
            body.box((sx * 6.0, 12.6, sz * 6.0), (2.4, 0.5, 2.4), END)   # pillar caps
            body.box((sx * 6.0, 7.0, sz * 6.0), (2.4, 0.6, 2.4), GREY_D)  # pillar feet
    body.box((0, 10.0, -6.55), (5, 2.8, 0.3), carved(grey_px, panel_glyph, glow2=EYE_GLOW))  # the Keeper's Eye
    # the seam ring: light leaking from the gap under the lid
    body.box((0, 12.25, -5.9), (10.4, 0.3, 1.0), SEAM)
    body.box((0, 12.25, 5.9), (10.4, 0.3, 1.0), SEAM)
    for sx in (1, -1):
        body.box((sx * 5.9, 12.25, 0), (1.0, 0.3, 10.4), SEAM)
        body.box((sx * 3.5, 12.3, 6.55), (2.2, 1.0, 1.0), IRON)  # hinge knuckles
        body.box((sx * 6.48, 9.0, 0), (0.3, 0.8, 9.6), IRON)     # iron band round the sides and back
    body.box((0, 9.0, 6.48), (9.6, 0.8, 0.3), IRON)
    shard = m.bone("shard", body, pivot=(2.6, 10.6, -6.4))
    shard.box((3.8, 11.35, -5.7), (2.4, 1.5, 1.4), END)
    cf = m.bone("crack_front", body, pivot=(0, 10.2, -6.0))
    cf.box((0, 10.2, -6.0), (12.4, 3.6, 0.05), crack_px("front"), faces=("north",))
    cl = m.bone("crack_left", body, pivot=(5.8, 10.2, 0))
    cl.box((5.8, 10.2, 0), (0.05, 3.6, 12.4), crack_px("left"), faces=("east", "west"))

    lid = m.bone("lid", body, pivot=(0, 12.4, 6.6))
    lid.box((0, 13.6, 0), (14, 2.4, 14), carved(end_px, lid_band))
    lid.box((0, 12.1, 0), (9.8, 0.6, 9.8), GREY_D)          # the plug that fits the box's mouth
    lid.box((0, 15.2, 0.4), (10, 0.8, 10), GREY)            # dressed tier
    lid.box((0, 15.95, 0.4), (4, 0.7, 4), carved(end_px, boss_glyph, glow2=EYE_GLOW))  # keystone boss
    lid.box((0, 13.0, -7.12), (14.2, 0.4, 0.25), IRON)
    for sx in (1, -1):
        lid.box((sx * 7.12, 13.0, 0), (0.25, 0.4, 14.2), IRON)
        lid.box((sx * 3.5, 15.65, 0.4), (0.8, 0.3, 10.2), IRON)  # straps over the tier
    lid.box((0, 12.4, -7.3), (2.4, 1.8, 0.4), IRON)          # the latch
    lid.box((0, 12.7, -7.52), (1.2, 0.4, 0.05), SLOT)        # its slot, where the Eye watches when shut
    for sx, nm in ((1, "l"), (-1, "r")):
        c1 = m.bone(f"chain_{nm}", lid, pivot=(sx * 5.6, 13.0, 7.2))
        c1.box((sx * 5.6, 12.4, 7.2), (0.5, 1.2, 0.5), IRON)
        c1.box((sx * 5.6, 11.3, 7.2), (0.5, 1.2, 1.1), IRON)
        c2 = m.bone(f"chain_{nm}2", c1, pivot=(sx * 5.6, 10.7, 7.2))
        c2.box((sx * 5.6, 10.1, 7.2), (0.5, 1.2, 0.5), IRON)
        c2.box((sx * 5.6, 9.0, 7.2), (0.5, 1.2, 1.1), IRON)
        c2.box((sx * 5.6, 8.2, 7.2), (0.9, 0.6, 0.9), IRON)  # the broken end link

    soft = m.bone("soft", body, pivot=(0, 8.5, 0.3))
    soft.box((0, 10.0, 0.3), (9.6, 3.0, 9.6), FLESH)
    soft.box((0, 11.35, 2.4), (8.0, 0.5, 4.0), FLESH_D)     # a fold of the body behind the head
    for sx, nm in ((1, "l"), (-1, "r")):
        t = m.bone(f"tendril_{nm}", soft, pivot=(sx * 3.4, 11.4, -1.4))
        t.box((sx * 3.4, 11.4, -2.6), (1.0, 0.7, 2.4), FLESH_D)
        t.box((sx * 3.4, 11.4, -4.2), (0.8, 0.6, 0.9), TIP)
    head = m.bone("head", soft, pivot=(0, 10.0, -0.6))
    head.box((0, 10.15, -0.8), (7.0, 2.6, 6.0), FLESH)
    head.box((0, 8.0, -0.3), (5.4, 2.2, 4.6), FLESH_D)      # neck: hidden in the box until it rises
    head.box((0, 8.9, -0.8), (6.0, 0.15, 5.0), MOUTH)       # inside of the mouth
    for sx in (1, -1):
        head.box((sx * 3.6, 10.0, -1.4), (0.4, 1.6, 3.0), FLESH_D)  # cheek folds
    eye = m.bone("eye", head, pivot=(0, 10.2, -3.85))
    eye.box((0, 10.2, -3.9), (3.4, 2.0, 0.2), EYE)
    eye.box((0, 10.2, -4.05), (0.8, 1.6, 0.12), PUPIL)
    brow = m.bone("brow", head, pivot=(0, 11.3, -3.8))
    brow.box((0, 11.35, -4.0), (4.4, 0.7, 0.6), FLESH_D)
    jaw = m.bone("jaw", head, pivot=(0, 8.9, 1.8))
    jaw.box((0, 8.4, -0.8), (6.8, 1.0, 5.8), FLESH)
    jaw.box((0, 8.86, -3.0), (5.6, 0.1, 1.2), MOUTH)

    for n, (gx, gz) in LEGS.items():
        sx = 1 if gx > 0 else -1
        lg = m.bone(f"leg_{n}", body, pivot=(gx, HIP_Y, gz))
        lg.box((gx, 5.8, gz), (3.0, 3.6, 3.0), GREY)
        lg.box((gx + sx * 1.0, 6.4, gz), (1.2, 1.6, 2.2), END)  # a shoulder plate on the outside
        sh = m.bone(f"shin_{n}", lg, pivot=(gx, KNEE_Y, gz))
        sh.box((gx, 2.8, gz), (2.4, 3.6, 2.4), GREY_D)
        sh.box((gx, 4.3, gz - 1.0), (2.0, 1.4, 0.8), END)        # knee cap
        ft = m.bone(f"foot_{n}", sh, pivot=(gx, ANKLE_Y, gz))
        ft.box((gx, 0.6, gz - 0.6), (3.8, 1.2, 5.0), END)
        for dx in (-1.25, 0, 1.25):
            ft.box((gx + dx, 0.45, gz - 3.4), (1.0, 0.9, 0.8), GREY)
            ft.box((gx + dx, 0.25, gz - 3.95), (0.7, 0.5, 0.3), CLAW)
        ft.box((gx, 0.5, gz + 2.1), (1.6, 0.8, 0.6), GREY)        # heel spur
    return m


def split_glow():
    """The one glowmask mobgen writes holds the Eye (green) and the seams (violet): the Eye stays in the glowmask (lit
    by GeckoLib's AutoGlowingGeoLayer), the seams go to shellward_seams.png for ShellwardRenderer's pulsing layer."""
    d = os.path.join(ASSETS, "textures", "entity")
    g = Image.open(os.path.join(d, M + "_glowmask.png")).convert("RGBA")
    eye, seams = Image.new("RGBA", g.size), Image.new("RGBA", g.size)
    pg, pe, ps = g.load(), eye.load(), seams.load()
    for y in range(g.height):
        for x in range(g.width):
            c = pg[x, y]
            if c[3] == 0:
                continue
            (pe if c[1] > c[0] else ps)[x, y] = c
    eye.save(os.path.join(d, M + "_glowmask.png"))
    seams.save(os.path.join(d, M + "_seams.png"))


# ---------------------------------------------------------------- composing clips: pose functions + leg IK
RIG = None


def local(bone, ch):
    return RIG.local(bone, ch.get("rotation", (0, 0, 0)), ch.get("position", (0, 0, 0)), ch.get("scale", (1, 1, 1)))


def leg_ik(n, par, target, retract, guess):
    """Thigh (X, Z) and shin X that put the ankle on `target` (bone space: x negated), with the thigh and shin slid up
    into the box by `retract` (0..1). Front knees point forward, back knees back."""
    gx, gz = LEGS[n]
    ankle = np.array([-gx, ANKLE_Y, gz, 1.0])
    tp, sp = (0, 3.0 * retract, 0), (0, 2.2 * retract, 0)
    front = n in FRONT

    def foot(p):
        mm = par @ RIG.local("leg_" + n, (p[0], 0, p[1]), tp) @ RIG.local("shin_" + n, (p[2], 0, 0), sp)
        return (mm @ ankle)[:3]

    best = None
    starts = [guess, [-12.0, 0.0, 24.0] if front else [12.0, 0.0, -24.0], [0.0, 0.0, 0.0]]
    for g in starts:
        p = np.array(g, dtype=float)
        for _ in range(40):
            f = foot(p)
            e = target - f
            if np.linalg.norm(e) < 1e-6:
                break
            J = np.zeros((3, 3))
            for i in range(3):
                d = np.zeros(3)
                d[i] = 0.2
                J[:, i] = (foot(p + d) - f) / 0.2
            step = np.linalg.solve(J.T @ J + 1e-6 * np.eye(3), J.T @ e)
            p = np.clip(p + np.clip(step, -12, 12), -130, 130)
        err = float(np.linalg.norm(target - foot(p)))
        if (front and p[2] < -2) or (not front and p[2] > 2):
            err += 50  # a knee bent the wrong way
        if best is None or err < best[1]:
            best = (p, err)
        if err < 0.02:
            break
    p = [float(v) for v in best[0]]
    mm = par @ RIG.local("leg_" + n, (p[0], 0, p[1]), tp) @ RIG.local("shin_" + n, (p[2], 0, 0), sp)
    return [p[0], 0.0, p[1]], [p[2], 0.0, 0.0], tp, sp, mm, list(p), best[1]


def foot_level(n, mm, pitch, guess):
    """Foot X, Z that pitch the sole by `pitch` degrees (+ toe up) and keep it level side to side (a slight pull
    toward no roll keeps the ankle from spinning where the folded leg leaves roll no say in the sole's level)."""
    gx, gz = LEGS[n]
    toe, heel = np.array([-gx, 0, gz - TOE, 1.0]), np.array([-gx, 0, gz + HEEL, 1.0])
    lf, rt = np.array([-gx - 1.8, 0, gz, 1.0]), np.array([-gx + 1.8, 0, gz, 1.0])
    want = (TOE + HEEL) * math.sin(math.radians(pitch))

    def res(p):
        mf = mm @ RIG.local("foot_" + n, (p[0], 0, p[1]))
        return np.array([(mf @ toe)[1] - (mf @ heel)[1] - want, (mf @ lf)[1] - (mf @ rt)[1], 0.012 * p[1]])

    p = np.array(guess, dtype=float)
    for _ in range(40):
        r = res(p)
        J = np.zeros((3, 2))
        for i in range(2):
            d = np.zeros(2)
            d[i] = 0.2
            J[:, i] = (res(p + d) - r) / 0.2
        step = np.clip(np.linalg.solve(J.T @ J + 1e-9 * np.eye(2), J.T @ r), -15, 15)
        p = p - step
        if np.abs(step).max() < 1e-4:
            break
    return [float(p[0]), 0.0, float(p[1])]


def solve_steps(fn, length, steps):
    """The walk's and run's legs, each solved over the whole cycle at once so no knee whips: {leg: [[thigh X, thigh Z,
    shin X] per sample]} and the worst miss of a planted foot (px)."""
    poses = [fn(length * i / steps) for i in range(steps)]
    pars = [local("root", p.get("root", {})) @ local("body", p.get("body", {})) for p in poses]
    out, worst = {}, 0.0
    for n in LEGS:
        feet = [p["_feet"][n] for p in poses]
        ankle = np.array([-LEGS[n][0], ANKLE_Y, LEGS[n][1], 1.0])

        def foot(i, v):
            tp, sp = (0, 3.0 * feet[i].get("retract", 0.0), 0), (0, 2.2 * feet[i].get("retract", 0.0), 0)
            return (pars[i] @ RIG.local("leg_" + n, (v[0], 0, v[1]), tp) @ RIG.local("shin_" + n, (v[2], 0, 0), sp) @ ankle)[:3]

        front = n in FRONT
        out[n], miss = solve_path(foot, [ankle_target(n, f) for f in feet], [-12.0, 0.0, 24.0] if front else [12.0, 0.0, -24.0],
                                  0.004, [-130, -130, 0 if front else -130], [130, 130, 130 if front else 0])
        worst = max([worst] + [m for m, f in zip(miss, feet) if f.get("up", 0.0) <= 0])
    return out, worst


def ankle_target(n, f):
    """Where a foot entry of a pose (see compose) puts the ankle, in the root frame."""
    gx, gz = LEGS[n]
    sx = 1 if gx > 0 else -1
    pitch = f.get("pitch", 0.0)
    clear = max(0.0, HEEL * math.sin(math.radians(pitch)), TOE * math.sin(math.radians(-pitch)))
    return np.array([-(gx + sx * f.get("lat", 0.0)), ANKLE_Y + f.get("up", 0.0) + clear, gz - f.get("fwd", 0.0)])


def compose(length, fn, loop=True, fps=24, steps=None, stride=False):
    """A clip of `length` s from fn(t): an additive pose (posekit dict) with an optional "_feet" entry
    {leg: dict(fwd=, up=, lat=, pitch=, retract=)} (ankle offsets from its rest spot: px forward, up, outward; sole
    pitch, toe up +; how far the leg is drawn up into the box); legs named there are solved by IK under the posed
    body. Only bones the pose names are keyed. stride: a walk or run (its legs are solved over the whole cycle)."""
    steps = steps or max(12, int(round(length * fps)))
    frames, keys, worst = [], set(), 0.0
    warm = {n: ([-6.0, 0.0, 12.0] if n in FRONT else [6.0, 0.0, -12.0]) for n in LEGS}
    if stride:
        path, worst = solve_steps(fn, length, steps)
    for i in range(steps + 1):
        t = length * i / steps
        p = fn(t)
        feet = p.pop("_feet", None)
        if feet:
            par = local("root", p.get("root", {})) @ local("body", p.get("body", {}))
            for n, f in feet.items():
                pitch = f.get("pitch", 0.0)
                if stride:
                    v, r = path[n][i % steps], f.get("retract", 0.0)
                    th, sh, tp, sp = [v[0], 0.0, v[1]], [v[2], 0.0, 0.0], (0, 3.0 * r, 0), (0, 2.2 * r, 0)
                    mm = par @ RIG.local("leg_" + n, th, tp) @ RIG.local("shin_" + n, sh, sp)
                else:
                    th, sh, tp, sp, mm, warm[n], err = leg_ik(n, par, ankle_target(n, f), f.get("retract", 0.0), warm[n])
                    worst = max(worst, err)
                bx = p.get("body", {}).get("rotation", [0, 0, 0])
                ft = foot_level(n, mm, pitch, [-(th[0] + sh[0] + bx[0]) - pitch, 0.0])
                p["leg_" + n] = {"rotation": th, "position": list(tp)}
                p["shin_" + n] = {"rotation": sh, "position": list(sp)}
                p["foot_" + n] = {"rotation": ft}
        if loop is True and i == steps:
            p = frames[0][1]  # t = length is t = 0 of the next loop (only solver noise could tell them apart)
        frames.append((t, p))
        for b, chans in p.items():
            for ch in chans:
                keys.add((b, ch))
    c = {"animation_length": round(length, 4)}
    if loop is True:
        c["loop"] = True
    elif loop == "hold":
        c["loop"] = "hold_on_last_frame"
    bones = {}
    for bone, ch in sorted(keys):
        rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
        fr = {}
        for i, (t, p) in enumerate(frames):
            fr["%.4f" % t if i else "0.0"] = {"post": {"vector": r3(p.get(bone, {}).get(ch, rest))}, "lerp_mode": "catmullrom"}
        if all(f["post"]["vector"] == fr["0.0"]["post"]["vector"] for f in fr.values()):
            fr = {"0.0": fr["0.0"]}
        bones.setdefault(bone, {})[ch] = fr
    c["bones"] = bones
    c["_ik_err"] = worst
    return c


# ---------------------------------------------------------------- shared poses
CROUCH = 0.3  # how far the box rides below full height when it stands (knees a little bent)
LOW = 5.3     # how far it sinks to sit dormant on its feet
SPLAY = 0.3   # dormant, its feet stand a little wider


def retract_for(drop):
    """How far the legs draw up into the box when it rides `drop` px below full height (so the feet still reach the
    ground: at LOW the legs are drawn all the way in)."""
    return clamp((drop - 1.2) / (LOW - 1.2))


def stand(p, crouch=CROUCH, feet=None):
    """Standing: the box at its idle height, every foot planted (feet: {leg: dict} overrides)."""
    pos(p, "body", 0, -crouch, 0)
    p["_feet"] = {n: dict((feet or {}).get(n, {})) for n in LEGS}
    return p


def shut(p):
    """Lid, Shellless and chains at rest (so base clips key them, and the shell controller can leave them)."""
    for b in ("lid", "soft", "head", "eye", "brow", "jaw", "tendril_l", "tendril_r", "chain_l", "chain_l2", "chain_r", "chain_r2"):
        rot(p, b)
    return p


def dormant_pose(p, breath=0.0):
    """Sat down on its feet, legs drawn up into the box, feet a little splayed."""
    pos(p, "body", 0, -LOW - 0.06 * breath, 0)
    p["_feet"] = {n: dict(retract=1.0, lat=SPLAY) for n in LEGS}
    shut(p)
    rot(p, "lid", -0.6 * max(0.0, breath), 0, 0)
    return p


def chains(p, swing=0.0, side=0.0, k2=1.3):
    """The binding chains: swing (+ back), side (+ to the creature's left); the lower link follows further."""
    for nm in ("l", "r"):
        rot(p, "chain_" + nm, swing, 0, side)
        rot(p, "chain_" + nm + "2", swing * (k2 - 1), 0, side * (k2 - 1))
    return p


# ---- open: the lid thrown back, the Shellless risen, its Eye out
OPEN_LID = -106.0


def open_shell(p, a=1.0, head_up=None, t=0.0, live=1.0):
    """The open pose at amount a (0 shut .. 1 open), with its idle life (a slow look and breath) scaled by live."""
    head_up = a if head_up is None else head_up
    rot(p, "lid", OPEN_LID * a, 0, 0)
    pos(p, "soft", 0, 1.6 * head_up, 0)
    pos(p, "head", 0, 4.0 * head_up, -0.5 * head_up)
    rot(p, "head", -4 * head_up, 0, 0)
    rot(p, "tendril_l", -58 * head_up, 0, 18 * head_up)
    rot(p, "tendril_r", -58 * head_up, 0, -18 * head_up)
    chains(p, 98 * a)  # the chains hang straight down again off the thrown-back lid
    if live:
        L = 3.0
        rot(p, "head", 2 * live * math.sin(TAU * t / L), 22 * live * math.sin(TAU * t / L * 1) * head_up, 6 * live * math.sin(TAU * t / L + 1))
        pos(p, "head", 0, 0.7 * live * math.sin(TAU * t / (L / 2)), 0)
        scl(p, "soft", 1 + 0.06 * live * math.sin(TAU * t / (L / 2) - 0.6), 1 + 0.12 * live * math.sin(TAU * t / (L / 2) - 0.6), 1 + 0.06 * live * math.sin(TAU * t / (L / 2) - 0.6))
        for nm, ph in (("l", 0.0), ("r", 1.7)):
            rot(p, "tendril_" + nm, 24 * live * math.sin(TAU * t / (L / 2) + ph), 16 * live * math.sin(TAU * t / L + ph), 0)
        rot(p, "jaw", 12 * live * max(0.0, math.sin(TAU * t / L - 2.0)), 0, 0)
        rot(p, "lid", 3 * live * math.sin(TAU * t / L), 0, 0)
    return p


def opening(t, t0=0.0):
    """The lid's opening from shut over ~0.9 s from t0: it strains (pressed down), flips up with an overshoot and bounce;
    the Shellless rises after it, overshooting; its Eye opens. Returns (lid amount, head amount, eye open, strain)."""
    u = t - t0
    strain = window(u, 0.0, 0.08, 0.12, 0.18)
    lid = arrive(u, 0.14, 0.42, 0.1, 2.2, 6.0) if u > 0.14 else 0.0
    head = arrive(u, 0.28, 0.62, 0.14, 1.8, 6.0) if u > 0.28 else 0.0
    eye = sst(0.5, 0.75, u)
    return lid, head, eye, strain


# ---------------------------------------------------------------- base clips
def idle(t):
    """Standing guard. The stone doesn't breathe but what is inside does: the lid lifts on each breath and light shows at
    the seam, and drops with a knock; the heavy box rolls its weight from foot to foot and turns a little to keep watch,
    the chains swinging late."""
    L = 4.0
    p = stand({})
    b = math.sin(TAU * t / L)
    breath = 0.5 - 0.5 * math.cos(TAU * t / (L / 2))
    knock = settle((t + 0.12) % (L / 2), 0.0, 1.0, 3.2, 6.0)  # the lid dropping back on its seat, once a breath
    roll = math.sin(TAU * t / L + 0.8)
    pos(p, "body", 0.7 * roll, 0.35 * breath - 0.35 + 0.12 * knock, 0)
    rot(p, "body", 0.8 * math.sin(TAU * t / (L / 2) - 0.4), 4.0 * b, 2.4 * roll)
    shut(p)
    rot(p, "lid", -5.5 * breath ** 1.5 - 0.8 * max(0.0, knock), 0, 0)
    chains(p, 6 * math.sin(TAU * t / (L / 2) - 1.0), 8.0 * math.sin(TAU * t / L))
    return p


def from_idle(fn, length, ease=0.5):
    """A variation that eases out of the main idle's first pose and back into it (GeckoLib plays the main idle from its
    start afterwards, so anything else would twitch)."""
    start, rest = idle(0.0), shut(stand({}))

    def f(t):
        p = fn(t)
        w = 1 - sst(0.0, ease, t) * (1 - sst(length - ease, length, t))
        for b in ("body", "lid", "chain_l", "chain_l2", "chain_r", "chain_r2"):
            for ch, add in (("rotation", rot), ("position", pos)):
                a, r = start.get(b, {}).get(ch), rest.get(b, {}).get(ch, [0, 0, 0])
                if a:
                    add(p, b, *[w * (x - y) for x, y in zip(a, r)])
        return p
    return f


def idle_peek(t):
    """The lid lifts a crack (a judder as it unsticks) and the Eye looks out through the gap: left, a long look right,
    back; the lid drops shut with a clunk that dips the box and jolts the chains."""
    p = stand({})
    shut(p)
    crack = arrive(t, 0.9, 1.4, 0.15, 3.0, 7.0) * (1 - sst(5.0, 5.35, t)) if t > 0.9 else 0.0
    judder = 1.2 * math.sin(TAU * t / 0.07) * window(t, 0.75, 0.8, 0.9, 1.0)
    rot(p, "lid", -15 * crack + judder, 0, 0)
    rise = sst(1.2, 1.7, t) * (1 - sst(4.8, 5.2, t))
    pos(p, "soft", 0, 0.6 * rise, 0)
    pos(p, "head", 0, 1.9 * rise, -0.3 * rise)
    look = arrive(t, 1.9, 2.4, 0.1) * 28 - arrive(t, 2.9, 3.6, 0.1) * 58 + arrive(t, 4.1, 4.5, 0.08) * 30 if t > 1.9 else 0.0
    rot(p, "head", -3 * rise, look * rise, 0)
    rot(p, "eye", 0, 0, 0)
    scl(p, "eye", 1, 0.25 + 0.75 * sst(1.5, 1.8, t) if t < 4.6 else 1 - 0.75 * sst(4.6, 4.8, t), 1)
    clunk = settle(t, 5.35, 1.0, 2.4, 5.0)
    pos(p, "body", 0, -0.5 * max(0.0, clunk) - 0.15 * crack, 0)
    rot(p, "body", 0, 0.4 * look * rise / 28, 0)
    chains(p, 10 * settle(t, 5.4, 1.0, 1.6, 2.5) + 3 * crack, 0)
    rot(p, "lid", 1.5 * max(0.0, clunk), 0, 0)
    return p


def idle_shift(t):
    """It shifts its weight off one corner and sets each foot again, back right then front right, each a small stamp
    that runs up through the box; a last settle."""
    p = shut({})
    lean = window(t, 0.4, 1.0, 4.2, 5.2)
    pos(p, "body", 0.6 * lean, -CROUCH - 0.2 * lean, 0)
    rot(p, "body", 0, 0, 1.4 * lean)
    feet = {n: {} for n in LEGS}
    for n, t0 in (("br", 1.3), ("fr", 2.6)):
        w = clamp((t - t0) / 0.55)
        up = math.sin(math.pi * w) ** 1.3 if 0 < w < 1 else 0.0
        feet[n] = dict(up=1.8 * up, fwd=0.8 * sst(0.1, 0.9, w), lat=-0.3 * up, pitch=-10 * math.sin(TAU * w) if 0 < w < 1 else 0.0)
        stamp = settle(t, t0 + 0.55, 1.0, 3.0, 6.0)
        pos(p, "body", 0, -0.35 * max(0.0, stamp), 0)
        rot(p, "lid", 1.0 * stamp, 0, 0)
    # then it draws them back under it as the weight comes off
    for n, t0 in (("br", 4.4), ("fr", 4.9)):
        w = clamp((t - t0) / 0.5)
        if w > 0:
            up = math.sin(math.pi * w) ** 1.3 if w < 1 else 0.0
            feet[n] = dict(up=1.4 * up, fwd=0.8 * (1 - sst(0.1, 0.9, w)), pitch=-8 * math.sin(TAU * w) if w < 1 else 0.0)
    p["_feet"] = feet
    chains(p, 3 * lean, -6 * lean + 4 * settle(t, 1.85, 1, 1.4, 2) + 4 * settle(t, 3.15, 1, 1.4, 2))
    return p


def idle_rattle(t):
    """The Shellless shifts inside: the lid knocks up twice from below and falls back, the box rocks with it; then a
    shudder runs through the stone and it is still."""
    p = stand({})
    shut(p)
    k1 = math.exp(-((t - 1.2) / 0.07) ** 2)
    k2 = math.exp(-((t - 1.75) / 0.06) ** 2)
    rot(p, "lid", -9 * k1 - 5 * k2 + 2.0 * settle(t, 1.3, 1.0, 4.0, 7.0) + 1.5 * settle(t, 1.82, 1.0, 4.0, 7.0), 0, 0)
    rock = settle(t, 1.2, 1.0, 1.6, 2.4) + 0.6 * settle(t, 1.75, -1.0, 1.6, 2.4)
    rot(p, "body", -0.8 * k1, 0, 2.2 * rock)
    pos(p, "body", -0.3 * rock, 0.25 * k1 + 0.15 * k2, 0)
    sh = window(t, 3.0, 3.1, 3.4, 3.6) * math.sin(TAU * t / 0.06)
    rot(p, "body", 0, 0.5 * sh, 0.6 * sh)
    chains(p, 6 * settle(t, 1.25, 1, 1.5, 2.2), 8 * rock + 3 * sh)
    return p


def dormant(t):
    """Asleep at its post: sat down on its feet, perfectly still but for a breath that lifts the lid a hair (the seams
    pulse in the renderer)."""
    L = 6.0
    return dormant_pose({}, math.sin(TAU * t / L))


def crack_open(p, a, look=0.0, eye=1.0):
    """The lid up a crack with the Eye in the gap, looking (deg, + right): a = 1 is as far as its idle's peek."""
    rot(p, "lid", -15 * a, 0, 0)
    pos(p, "soft", 0, 0.6 * a, 0)
    pos(p, "head", 0, 1.9 * a, -0.3 * a)
    rot(p, "head", -3 * a, look, 0)
    scl(p, "eye", 1, 0.2 + 0.8 * eye if a > 0.01 else 1.0, 1)
    return p


def dormant_knock(t):
    """Asleep, something in it knocks: once, a wait, twice; each lifts the lid a finger and lets it drop, and the box
    rocks on its feet."""
    p = dormant_pose({})
    for t0, a in ((1.4, 0.7), (3.9, 1.0), (4.3, 0.8)):
        hit = math.exp(-((t - t0) / 0.06) ** 2)
        after = settle(t, t0 + 0.1, a, 3.6, 5.0)
        rot(p, "lid", -8 * a * hit + 1.2 * min(0.0, -after), 0, 0)
        rot(p, "body", -0.7 * a * hit, 0, 1.3 * after * (1 if t0 < 4 else -1))
        pos(p, "body", 0, 0.22 * a * hit, 0)
        chains(p, 7 * settle(t, t0 + 0.05, a, 1.5, 2.2), 5 * after)
    return p


def dormant_peek(t):
    """Asleep but not quite, and nobody is looking: the lid creeps up and the Eye comes out into the open under it; the box gets up, without
    a sound, on four long legs, and stretches after you, one way, a foot lifted, then the other way; then it all goes back down."""
    a = 2.7 * sst(0.7, 1.7, t) * (1 - sst(5.9, 7.2, t))
    up = sst(1.6, 2.6, t) * (1 - sst(5.7, 6.9, t))
    way = -sst(2.6, 3.1, t) + 2 * sst(3.9, 4.5, t) - sst(5.3, 5.8, t)
    p = crack_open(dormant_pose({}), a, 34 * way, sst(1.0, 1.2, t) * (1 - sst(6.0, 6.4, t)))
    pos(p, "head", 0, 1.2 * up, -2.2 * up)
    rot(p, "head", 0, 0, -9 * way)
    pos(p, "body", -1.1 * way, 4.8 * up, -0.8 * up)
    rot(p, "body", 5 * up, 9 * way, 5 * way)
    chains(p, -4 * up, -7 * way)
    for n, w in (("fl", way), ("fr", -way), ("bl", 0.0), ("br", 0.0)):
        p["_feet"][n] = dict(retract=1.0 - up, lat=SPLAY, up=1.9 * max(0.0, w), fwd=1.8 * max(0.0, w), pitch=-14 * max(0.0, w))
    return p


def dormant_turn(t):
    """What sleeps in it turns over: the box leans to one side as the weight goes, hangs there, slides over to the
    other, and settles with a sigh that lifts the lid; its chains drag after."""
    p = dormant_pose({})
    lean = 2.6 * sst(0.7, 1.6, t) - 4.6 * sst(2.6, 3.3, t) + 2.0 * sst(4.6, 5.4, t)
    late = 2.6 * sst(0.9, 1.9, t) - 4.6 * sst(2.9, 3.7, t) + 2.0 * sst(4.9, 5.8, t)
    rot(p, "body", 0, 0.7 * lean, lean)
    pos(p, "body", 0, 0.05 * abs(lean) + 0.15 * settle(t, 3.3, 1.0, 2.4, 4.0), 0)
    rot(p, "lid", -2.2 * window(t, 5.2, 5.7, 5.9, 6.8) - 0.8 * max(0.0, settle(t, 3.3, 1.0, 3.0, 4.0)), 0, -0.4 * lean)
    chains(p, 0, -2.0 * (late - lean) - 0.8 * lean)
    return p


def stir(t):
    """A noise while it sleeps: the lid starts up a crack, the Eye is there at once, wide, and holds; then the lid drops
    and it is a box again."""
    a = 2.5 * (arrive(t, 0.12, 0.24, 0.2, 5.0, 9.0) if t > 0.12 else 0.0) * (1 - sst(2.0, 2.14, t))
    p = crack_open(dormant_pose({}), a, -28 * sst(0.9, 1.0, t) + 54 * sst(1.4, 1.5, t) - 26 * sst(1.85, 1.98, t), sst(0.2, 0.3, t))
    clunk = settle(t, 2.14, 1.0, 3.2, 6.0)
    pos(p, "body", 0, 1.8 * window(t, 0.1, 0.17, 0.19, 0.3) + 0.6 * max(0.0, clunk), 0)
    rot(p, "body", -5 * window(t, 0.1, 0.16, 0.24, 0.5), 0, 3 * clunk)
    chains(p, 26 * settle(t, 0.18, 1.0, 1.7, 2.6) + 24 * settle(t, 2.16, 1.0, 1.7, 3.0), 0)
    return p


def perk(t):
    """A noise: the box hops a hair off its knees and lands turned toward it, the lid clapped up a crack on the Eye,
    chains flung out; a held look, and the lid claps to."""
    p = crack_open(shut(stand({})), 2.7 * (arrive(t, 0.1, 0.2, 0.25, 5.0, 9.0) if t > 0.1 else 0.0) * (1 - sst(0.95, 1.06, t)), 0, sst(0.12, 0.2, t))
    hop, land = window(t, 0.04, 0.12, 0.14, 0.24), settle(t, 0.24, 1.0, 3.2, 7.0)
    turned = sst(0.06, 0.2, t) * (1 - sst(1.0, 1.25, t))
    pos(p, "body", 0, 2.6 * hop - 1.4 * max(0.0, land), 0)
    for f in p["_feet"].values():
        f["up"] = 2.4 * hop
    rot(p, "body", -11 * turned - 4 * land, -14 * turned, 4 * land)
    chains(p, 40 * settle(t, 0.1, 1.0, 1.6, 3.0) + 26 * settle(t, 1.06, 1.0, 1.8, 4.0), 6 * land)
    return p


def look_up(t):
    """Something goes over: it leans its box back on bent hind legs, front legs long, and lifts the lid on the Eye, which
    follows what passes from one side to the other; then it sits level and shuts."""
    back = arrive(t, 0.1, 0.6, 0.1, 1.8, 5.0) * (1 - sst(2.35, 2.8, t)) if t > 0.1 else 0.0
    a = 3.2 * sst(0.35, 0.75, t) * (1 - sst(2.25, 2.45, t))
    look = 26 * sst(0.6, 0.9, t) - 52 * sst(1.0, 2.0, t) + 26 * sst(2.1, 2.4, t)
    p = crack_open(shut(stand({})), a, look, sst(0.45, 0.65, t))
    rot(p, "head", -9 * a, 0, 0)
    rot(p, "body", -20 * back, 0.3 * look * back, 0)
    pos(p, "body", 0, -0.9 * back, 1.2 * back)
    clunk = settle(t, 2.45, 1.0, 3.0, 6.0)
    rot(p, "lid", 1.2 * max(0.0, clunk), 0, 0)
    chains(p, 20 * back + 24 * settle(t, 2.5, 1.0, 1.6, 3.0), 0)
    return p


def greet(t):
    """To its own, or the Keeper it guards: it dips on its front legs and claps its lid, once and once more, and from
    inside comes the Eye, for a moment, before it stands."""
    dip = sst(0.1, 0.4, t) * (1 - sst(1.7, 2.1, t))
    claps = sum(window(t, t0, t0 + 0.09, t0 + 0.12, t0 + 0.2) for t0 in (0.5, 0.82))
    a = 2.8 * sst(1.1, 1.3, t) * (1 - sst(1.62, 1.76, t))
    p = crack_open(shut(stand({})), a, 0, sst(1.18, 1.3, t))
    rot(p, "lid", -40 * claps, 0, 0)
    rot(p, "body", 17 * dip - 5 * claps, 0, 0)
    pos(p, "body", 0, -2.2 * dip + 0.6 * claps, -1.4 * dip)
    chains(p, -17 * dip + sum(20 * settle(t, t0, 1.0, 2.0, 4.0) for t0 in (0.7, 1.02, 1.76)), 0)
    return p


def settle_clip(t):
    """Shutting down: it sinks, each foot stepping out a little wider as the legs draw up, front pair then back; the
    last of its weight drops with a thud that jolts the lid and the chains."""
    p = shut({})
    feet = {}
    for i, n in enumerate(("fl", "fr", "bl", "br")):
        t0 = 0.15 + 0.22 * i
        w = clamp((t - t0) / 0.35)
        up = math.sin(math.pi * w) if 0 < w < 1 else 0.0
        feet[n] = dict(lat=SPLAY * sst(0.1, 0.9, w), up=1.2 * up)
    p["_feet"] = feet
    sink = 0.55 * sst(0.0, 1.0, t) + 0.45 * sst(1.15, 1.3, t)
    for f in feet.values():
        f["retract"] = retract_for(CROUCH + (LOW - CROUCH) * sink)
    thud = settle(t, 1.3, 1.0, 3.0, 6.0)
    pos(p, "body", 0, -CROUCH - (LOW - CROUCH) * sink + 0.25 * thud, 0)
    rot(p, "body", 1.2 * window(t, 0.1, 0.4, 0.5, 0.9) - 1.2 * window(t, 0.55, 0.85, 0.9, 1.25), 0, 0.8 * math.sin(TAU * t / 1.1) * (1 - sst(0.9, 1.3, t)))
    rot(p, "lid", -3 * max(0.0, thud), 0, 0)
    chains(p, 12 * settle(t, 1.32, 1.0, 1.3, 2.0), 0)
    return p


def wake(t):
    """Waking: a shudder through the stone (dust falls), the lid rattling as the thing inside stirs; the box heaves
    itself up as the legs come down out of it; each foot steps back in under it, and a last settling bob."""
    p = shut({})
    trem = sst(0.0, 0.25, t) * (1 - sst(0.6, 0.9, t))
    sh = trem * (math.sin(TAU * t / 0.055) + 0.5 * math.sin(TAU * t / 0.083 + 1))
    up = arrive(t, 0.75, 1.35, 0.12, 1.6, 5.0) if t > 0.75 else 0.0
    pos(p, "body", 0.12 * sh, -LOW + (LOW - CROUCH) * up, 0)
    rot(p, "body", -2.5 * window(t, 0.7, 0.9, 1.0, 1.3), 0.6 * sh, 0.7 * sh)
    rattle = sum(math.exp(-((t - c) / 0.04) ** 2) for c in (0.3, 0.46, 0.58))
    rot(p, "lid", -5 * rattle - 1.0 * trem * abs(sh), 0, 0)
    feet = {}
    for i, n in enumerate(("bl", "fr", "br", "fl")):
        t0 = 1.25 + 0.16 * i
        w = clamp((t - t0) / 0.3)
        lift = math.sin(math.pi * w) if 0 < w < 1 else 0.0
        feet[n] = dict(retract=retract_for(LOW - (LOW - CROUCH) * min(1.0, up)), lat=SPLAY * (1 - sst(0.0, 1.0, w)), up=1.6 * lift,
                       pitch=-10 * math.sin(TAU * w) if 0 < w < 1 else 0.0)
    p["_feet"] = feet
    bob = settle(t, 1.95, 1.0, 2.5, 5.0)
    pos(p, "body", 0, -0.3 * bob, 0)
    chains(p, 8 * trem * math.sin(TAU * t / 0.11) + 14 * settle(t, 0.85, 1.0, 1.4, 2.0), 6 * settle(t, 1.4, 1.0, 1.2, 2.0))
    return p


def brace(t):
    """Planted while it charges: sunk low and wide, the box trembling harder as the Glare builds."""
    L = 1.0
    p = shut({})
    pos(p, "body", 0, -CROUCH - 1.3, 0.4)
    sh = math.sin(TAU * t / (L / 12)) * 0.5 + math.sin(TAU * t / (L / 7)) * 0.3
    heave = math.sin(TAU * t / L)
    pos(p, "body", 0.25 * sh, 0.35 * heave, 0)
    rot(p, "body", -3.0 + 1.0 * sh, 1.5 * sh, 1.6 * sh)
    chains(p, 10 * sh, 7 * heave)
    p["_feet"] = {n: dict(lat=0.6) for n in LEGS}
    del p["lid"]  # the shell controller holds the lid open over this
    return p


# ---- locomotion
WALK = dict(T=0.5, step=6.2, stance=0.62, lift=1.6, crouch=0.8)
RUN = dict(T=0.42, step=6.2, stance=0.44, lift=1.8, crouch=1.5)
WALK_PHASE = {"bl": 0.0, "fl": 0.25, "br": 0.5, "fr": 0.75}  # lateral sequence: a heavy four-beat walk
RUN_PHASE = {"fl": 0.0, "br": 0.0, "fr": 0.5, "bl": 0.5}      # trot: diagonal pairs


def foot_cycle(u, step, stance, lift):
    """(fwd, up, pitch) of a foot over its cycle (u = 0 as it lands): planted and sliding back with the ground through
    stance, then lifted toe-first and carried forward on an eased arc, toe up again to land."""
    u %= 1.0
    if u < stance:
        return step / 2 - step * u / stance, 0.0, 0.0
    v = (u - stance) / (1 - stance)
    e = v * v * (3 - 2 * v)
    return -step / 2 + step * e, lift * math.sin(math.pi * v) ** 1.2, -14 * math.sin(TAU * v) * (1 - 0.3 * v)


def gait(g, phases, k):
    T = g["T"]

    def fn(t):
        u = t / T
        p = shut({})
        feet = {}
        lands = []
        for n, ph in phases.items():
            fwd, up, pitch = foot_cycle(u - ph, g["step"], g["stance"], g["lift"])
            feet[n] = dict(fwd=fwd, up=up, pitch=pitch)
            lands.append(ph)
        p["_feet"] = feet
        beats = sorted(set(lands))
        # a dip just after each footfall (every beat), passed late to the lid and chains
        hit = sum(math.exp(-((((u - c) + 0.5) % 1.0 - 0.5) - 0.06) ** 2 / k["w"]) for c in beats)
        hit_late = sum(math.exp(-((((u - c) + 0.5) % 1.0 - 0.5) - 0.14) ** 2 / k["w"]) for c in beats)
        sway = math.sin(TAU * u + k["sway_ph"])
        pos(p, "body", k["shift"] * sway, -g["crouch"] - k["dip"] * hit + k["bounce"] * math.sin(TAU * u * len(beats) - 1.2), 0)
        rot(p, "body", k["pitch"] * math.sin(TAU * u * 2 + 0.6) + k["lean"], k["yaw"] * math.cos(TAU * u + k["sway_ph"]), k["roll"] * sway)
        rot(p, "lid", -k["lid"] * hit_late, 0, 0)
        chains(p, k["chain"] * (-math.cos(TAU * u * len(beats) / 2 - 0.9)) + 4 * hit_late + k["lean"] * 2, 6 * k["chain"] / 10 * math.sin(TAU * u + k["sway_ph"] - 1.0))
        return p
    return fn


_K_WALK = dict(w=0.004, dip=0.75, bounce=0.2, shift=0.9, sway_ph=-0.9, pitch=1.5, lean=1.5, yaw=4.0, roll=3.8, lid=5.0, chain=16)
_K_RUN = dict(w=0.006, dip=0.7, bounce=0.4, shift=0.5, sway_ph=0.0, pitch=2.5, lean=5.0, yaw=2.5, roll=2.5, lid=10.0, chain=24)


def nominal(g):
    """Blocks a second at which the gait's planted feet keep pace with the ground."""
    return g["step"] / (g["stance"] * g["T"]) / 16.0


# ---------------------------------------------------------------- shell clips (lid, Shellless, chains)
def open_clip(t):
    """Opening (when it is held open without a Glare): the lid strains, flips up and bounces on its hinge; the
    Shellless rises after it and its Eye opens; a gasp of the jaw; the tendrils uncurl."""
    lid, head, eye, strain = opening(t)
    p = open_shell({}, lid, head, t, live=0.0)
    rot(p, "lid", 3 * strain, 0, 0)
    pos(p, "head", 0, -0.6 * strain, 0)
    scl(p, "eye", 1, 0.2 + 0.8 * eye, 1)
    rot(p, "jaw", 14 * window(t, 0.45, 0.55, 0.62, 0.8), 0, 0)
    for nm, d in (("l", 0.0), ("r", 0.06)):
        rot(p, "tendril_" + nm, 20 * settle(t, 0.55 + d, 1.0, 2.2, 4.0), 0, 0)
    chains(p, 0, 0)
    chains(p, 98 * lid + 30 * settle(t, 0.42, 1.0, 1.5, 3.0), 0)
    return p


def open_idle(t):
    p = open_shell({}, 1.0, 1.0, t)
    return p


def close_clip(t):
    """Shutting: the Shellless ducks down (tendrils first), the lid falls with gathering speed and slams, bouncing
    once; the latch and chains jump."""
    p = {}
    duck = sst(0.0, 0.25, t)
    fall = clamp((t - 0.16) / 0.24)
    lid = 1 - fall ** 2.2
    slam = settle(t, 0.4, 1.0, 4.0, 8.0)
    open_shell(p, 0.0, 0.0, t, live=0.0)
    open_shell(p, lid, 1 - duck, t, live=0.0)
    p.pop("chain_l2", None)
    rot(p, "lid", -4 * max(0.0, slam), 0, 0)
    scl(p, "eye", 1, 1 - 0.8 * sst(0.0, 0.18, t), 1)
    for nm in ("l", "r"):
        rot(p, "tendril_" + nm, 30 * sst(0.0, 0.12, t) * (1 - duck), 0, 0)
    chains(p, 0, 0)
    for nm in ("l", "r"):
        p["chain_" + nm] = {"rotation": [98 * lid + 18 * settle(t, 0.42, 1.0, 1.6, 3.0), 0, 0]}
        p["chain_" + nm + "2"] = {"rotation": [10 * settle(t, 0.46, 1.0, 1.6, 3.0), 0, 0]}
    for b in ("soft", "head", "eye", "brow", "jaw"):
        p.setdefault(b, {}).setdefault("rotation", [0.0, 0.0, 0.0])
    return p


CHARGE_L = 1.5  # glareWindup's default (30 ticks)


def build_up(t):
    """0 -> 1 over the Glare's build, after the lid is up."""
    return sst(0.55, CHARGE_L, t)


def charge(t):
    """The Glare's wind-up: the lid thrown open, the Shellless rises higher than ever and leans at its target, the
    brow drawn down; the Eye swells in pulses that come faster and faster; the whole of it trembles."""
    lid, head, eye, strain = opening(t)
    b = build_up(t)
    p = open_shell({}, lid, head, t, live=0.4 * (1 - b))
    rot(p, "lid", 3 * strain - 6 * b, 0, 0)
    pos(p, "head", 0, 1.3 * b, -1.3 * b)
    rot(p, "head", 10 * b, 0, 0)
    rot(p, "brow", 26 * b, 0, 0)
    pos(p, "brow", 0, -0.3 * b, 0)
    # pulses: the phase runs faster as it builds (2 Hz -> 9 Hz)
    ph = TAU * (2.0 * t + 3.5 * max(0.0, t - 0.55) ** 2)
    pulse = 0.5 + 0.5 * math.sin(ph)
    s = (0.2 + 0.8 * eye) * (1 + 0.28 * b + 0.12 * b * pulse)
    scl(p, "eye", 1 + 0.28 * b + 0.12 * b * pulse, s, 1)
    tr = b * b * (math.sin(TAU * t / 0.05) + 0.6 * math.sin(TAU * t / 0.08 + 1))
    rot(p, "head", 1.2 * tr, 1.0 * tr, 0.8 * tr)
    pos(p, "soft", 0, 0.5 * b, 0)
    rot(p, "jaw", 6 * b, 0, 0)
    for nm, sg in (("l", 1), ("r", -1)):
        rot(p, "tendril_" + nm, -25 * b + 6 * tr, 0, sg * 22 * b)
    chains(p, 10 * settle(t, 0.42, 1.0, 1.5, 3.0), 2 * tr)
    return p


def charge_hold(t):
    """Held at full build (if the wind-up runs past the clip): the Eye at its biggest, flickering."""
    p = charge(CHARGE_L)
    L = 0.6
    tr = math.sin(TAU * t / (L / 12)) + 0.6 * math.sin(TAU * t / (L / 7) + 1)
    rot(p, "head", 1.2 * tr, 1.0 * tr, 0.8 * tr)
    scl(p, "eye", 1 + 0.05 * math.sin(TAU * t / (L / 6)), 1 + 0.05 * math.sin(TAU * t / (L / 6)), 1)
    return p


# ---------------------------------------------------------------- actions
def fire(t):
    """The Glare let go: the Eye flares and the head is thrown back by it, the jaw wide; the box is pushed back on its
    planted feet and the lid jolts on its hinge; then the Eye shrinks, spent, and it recovers to the open pose."""
    b = 1 - sst(0.25, 0.7, t)
    p = open_shell({}, 1.0, 1.0, 0.0, live=0.0)
    kick = math.exp(-((t - 0.06) / 0.06) ** 2)
    rec = settle(t, 0.04, 1.0, 1.6, 4.0)
    pos(p, "head", 0, 1.3 * b - 0.6 * kick, -1.3 * b + 2.0 * rec)
    rot(p, "head", 10 * b - 26 * rec, 0, 0)
    rot(p, "brow", 26 * b * (1 - kick) - 10 * kick, 0, 0)
    flare = math.exp(-((t - 0.05) / 0.05) ** 2)
    spent = window(t, 0.1, 0.2, 0.35, 0.65)
    e = 1 + 0.4 * b + 0.5 * flare - 0.35 * spent
    scl(p, "eye", e, e * (1 - 0.5 * spent), 1)
    rot(p, "jaw", 30 * window(t, 0.02, 0.08, 0.2, 0.45), 0, 0)
    rot(p, "lid", -8 * rec, 0, 0)
    for nm in ("l", "r"):
        rot(p, "tendril_" + nm, 40 * rec, 0, 0)
    chains(p, 18 * settle(t, 0.08, 1.0, 1.6, 3.0), 0)
    # the box, pushed back
    push = settle(t, 0.03, 1.0, 1.2, 4.5)
    pos(p, "body", 0, -CROUCH - 0.5 * b - 0.3 * max(0.0, push), 1.2 * push)
    rot(p, "body", -3.0 * push, 0, 0)
    p["_feet"] = {n: {} for n in LEGS}
    return p


def tip(p, back, lunge, shake=0.0):
    """The box rocked back on its hind legs (back) or thrown forward over its front ones (lunge)."""
    pos(p, "body", 0, -CROUCH + 0.9 * back - 0.5 * lunge, 1.8 * back - 3.4 * lunge)
    rot(p, "body", -17 * back + 15 * lunge, 0, 1.2 * shake)
    chains(p, -20 * back + 34 * lunge, 8 * shake)
    feet = {n: {} for n in LEGS}
    for n in FRONT:
        feet[n] = dict(up=2.6 * back, fwd=-0.6 * back + 0.8 * lunge)
    for n in LEGS:
        if n not in FRONT:
            feet[n] = dict(up=0.6 * lunge, fwd=1.8 * lunge)
    p["_feet"] = feet


def bash_windup(t):
    """The shove's warning (combat/SwingGoal): it rocks back until its front feet leave the ground and hangs there, stone
    grinding; it settles again by itself if no shove comes."""
    p = {}
    w = sst(0.0, 0.3, t) * (1 - sst(1.6, 2.0, t))
    tip(p, w, 0, w * math.sin(TAU * t / 0.09))
    return p


def bash(t):
    """The shove: the whole box thrown forward, front edge first, the blow 0.15 s in; a judder of the stone, and it rocks
    back to stand."""
    p = {}
    lunge = sst(0.04, 0.15, t) * (1 - sst(0.26, 0.6, t))
    tip(p, 1 - sst(0.0, 0.11, t), lunge, math.exp(-((t - 0.17) / 0.04) ** 2) * math.sin(TAU * t / 0.04))
    rot(p, "body", 2 * settle(t, 0.5, 1.0, 1.8, 5.0), 0, 0)
    return p


def bash_miss(t):
    """Nothing to stop it: it tips on over its front feet, hind ones off the ground, teeters there, and drops back."""
    p = {}
    o = sst(0.0, 0.16, t) * (1 - sst(0.75, 0.95, t))
    teeter = window(t, 0.15, 0.3, 0.6, 0.75) * math.sin(TAU * t / 0.24)
    land = settle(t, 0.95, 1.0, 3.0, 8.0) if t > 0.95 else 0.0
    pos(p, "body", 0.6 * teeter, -CROUCH + 0.8 * o - 0.6 * land, -2.6 * o)
    rot(p, "body", 21 * o + 3 * teeter - 3 * land, 0, 7 * teeter)
    chains(p, 40 * o + 10 * teeter, 14 * teeter)
    feet = {n: {} for n in LEGS}
    for n in LEGS:
        if n not in FRONT:
            feet[n] = dict(up=2.6 * o, fwd=1.6 * o)
    p["_feet"] = feet
    return p


def hurt_shut(t):
    """Struck while shut: the stone takes it. A jolt down and aside, the lid knocking on its seat, the legs giving a
    little and pushing back."""
    p = {}
    h = math.exp(-((t - 0.04) / 0.05) ** 2)
    w = settle(t, 0.04, 1.0, 3.0, 6.0)
    pos(p, "body", 1.1 * w, -CROUCH - 1.6 * h, 0.9 * h)
    rot(p, "body", 5 * h, 5 * w, 8 * w)
    chains(p, 26 * settle(t, 0.05, 1.0, 2.0, 4.0), 18 * w)
    rot(p, "lid", -16 * math.exp(-((t - 0.08) / 0.04) ** 2) + 1.5 * settle(t, 0.12, 1.0, 4.0, 8.0), 0, 0)
    p["_feet"] = {n: {} for n in LEGS}
    return p


def hurt_open(t):
    """Struck while open: the Shellless flinches down into its box, Eye squeezed shut, tendrils snatched in; the lid
    drops a little and bounces back on its hinge; it rises again."""
    p = open_shell({}, 1.0, 1.0, 0.0, live=0.0)
    f = math.exp(-((t - 0.07) / 0.08) ** 2)
    back = sst(0.0, 0.08, t) * (1 - sst(0.18, 0.5, t))
    pos(p, "head", 0, -2.8 * back, 0.8 * back)
    rot(p, "head", 14 * back, 0, 6 * f)
    pos(p, "soft", 0, -1.0 * back, 0)
    scl(p, "eye", 1.1, 1 - 0.85 * back, 1)
    rot(p, "brow", 20 * back, 0, 0)
    for nm in ("l", "r"):
        rot(p, "tendril_" + nm, 50 * back, 0, 0)
    rot(p, "lid", 18 * f - 4 * settle(t, 0.15, 1.0, 2.5, 5.0), 0, 0)
    pos(p, "body", 0, -CROUCH - 0.5 * f, 0.3 * f)
    rot(p, "body", 1.5 * f, 0, -2 * f)
    p["_feet"] = {n: {} for n in LEGS}
    return p


DEATH_L = 1.9


def death(t):
    """Breaking: a convulsion, and cracks run through the walls; the front left leg buckles and the box lurches down
    onto that corner, the other legs giving way after it; it drops onto its belly with a thud and a corner of the wall
    falls away; the lid is thrown askew and slides off; the Shellless slumps out over the rim, its Eye closing."""
    p = {}
    conv = window(t, 0.0, 0.05, 0.25, 0.35) * math.sin(TAU * t / 0.06)
    buck = sst(0.3, 0.7, t)
    give = sst(0.6, 1.05, t)
    thud = settle(t, 1.05, 1.0, 3.0, 6.0)
    pos(p, "body", 0.6 * buck, -CROUCH - 2.0 * buck - (LOW - CROUCH - 2.0) * give + 0.3 * thud, -0.5 * buck)
    rot(p, "body", 5 * buck - 2 * give + 0.3 * conv, 1.5 * conv, 7 * buck - 3 * give + 0.4 * conv)
    feet = {}
    drop = CROUCH + 2.0 * buck + (LOW - CROUCH - 2.0) * give
    for n, t0 in (("fl", 0.3), ("fr", 0.6), ("bl", 0.68), ("br", 0.75)):
        r = sst(t0, t0 + 0.4, t)
        feet[n] = dict(retract=retract_for(drop) * (0.6 + 0.4 * r), lat=1.4 * r, fwd=0.6 * r if n in FRONT else -0.4 * r)
    p["_feet"] = feet
    # cracks appear (moved out of the walls) as it convulses
    pos(p, "crack_front", 0, 0, -0.75 * ss(0.18, 0.2, t))
    pos(p, "crack_left", 0.75 * ss(0.28, 0.3, t), 0, 0)
    # the shard falls forward off the front wall when it hits the ground
    f = sst(1.05, 1.45, t)
    rot(p, "shard", -70 * f, 0, -25 * f)
    pos(p, "shard", 1.2 * f, -10.0 * f ** 1.6 + 1.2 * math.sin(math.pi * f), -2.2 * f)
    # the lid: thrown up, twisted, slides off to the right and comes to rest leaning on the box
    a = sst(0.25, 0.5, t)
    s = sst(0.9, 1.5, t)
    rot(p, "lid", -24 * a * (1 - s) + 10 * s, 30 * s, 25 * s + 50 * sst(1.2, 1.6, t))
    pos(p, "lid", -7.5 * s, 1.5 * a - 8.0 * sst(1.2, 1.6, t), 1.0 * s)
    chains(p, 30 * a + 40 * s, -20 * s)
    # the Shellless slumps out over the front rim
    out = sst(1.2, 1.8, t)
    pos(p, "soft", 0, 1.2 * out, 0)
    pos(p, "head", 0, 2.6 * a * (1 - out) + 2.2 * out, -3.0 * out)
    rot(p, "head", 58 * out, 10 * out, -8 * out)
    rot(p, "jaw", 14 * out, 0, 0)
    scl(p, "eye", 1, 1 - 0.9 * sst(1.4, 1.75, t) + 0.25 * window(t, 0.0, 0.05, 0.3, 0.4), 1)
    rot(p, "brow", 18 * out, 0, 0)
    rot(p, "tendril_l", 70 * out, 0, -20 * out)
    rot(p, "tendril_r", 62 * out, 0, 26 * out)
    return p


# ---------------------------------------------------------------- checks
def foot_slip(clip, n, speed_px_s, samples=120):
    """A foot's slip through stance (px): its sole's centre while on the ground should drift +z at the body's speed."""
    length = clip["animation_length"]
    from animlib import Track
    tracks = {(b, ch): Track(raw, None) for b, chans in clip["bones"].items() for ch, raw in chans.items()}
    gx, gz = LEGS[n]
    pt = np.array([-gx, 0.0, gz - 0.6, 1.0])
    pts = []
    for i in range(samples + 1):
        t = length * i / samples
        mm = RIG.matrices(tracks, t)
        pts.append((t, (mm["foot_" + n] @ pt)[:3]))
    low = min(p[1] for _, p in pts)
    st = [(t, p) for t, p in pts if p[1] - low < 0.05]
    slip = 0.0
    for (t0, a), (t1, b) in zip(st, st[1:]):
        if t1 - t0 > 1.5 * length / samples:
            continue
        slip += abs((b[2] - a[2]) - speed_px_s * (t1 - t0)) + abs(b[0] - a[0])
    return low, 100 * len(st) // len(pts), slip


def main():
    global RIG
    apath = os.path.join(ASSETS, "animations", M + ".animation.json")
    if os.path.exists(apath):
        os.remove(apath)  # every clip is written below; nothing old is kept
    m = build()
    m.write()
    split_glow()
    RIG = Rig(M)
    IL = 4.0
    clips = {
        "dormant": compose(6.0, dormant, fps=6),
        "dormant_knock": compose(8.0, dormant_knock, loop=False, fps=24),
        "dormant_peek": compose(8.0, dormant_peek, loop=False, fps=16),
        "dormant_turn": compose(8.0, dormant_turn, loop=False, fps=16),
        "stir": compose(2.6, stir, loop=False, fps=40),
        "perk": compose(1.4, from_idle(perk, 1.4, 0.1), loop=False, fps=50),
        "look_up": compose(3.0, from_idle(look_up, 3.0, 0.15), loop=False, fps=30),
        "greet": compose(2.3, from_idle(greet, 2.3, 0.15), loop=False, fps=40),
        "settle": compose(1.8, settle_clip, loop="hold", fps=30),
        "wake": compose(2.3, wake, loop=False, fps=30),
        "idle": compose(IL, idle, fps=10),
        "idle_peek": compose(6.4, from_idle(idle_peek, 6.4), loop=False, fps=20),
        "idle_shift": compose(6.0, from_idle(idle_shift, 6.0), loop=False, fps=20),
        "idle_rattle": compose(5.0, from_idle(idle_rattle, 5.0), loop=False, fps=24),
        "walk": compose(WALK["T"], gait(WALK, WALK_PHASE, _K_WALK), fps=40, stride=True),
        "run": compose(RUN["T"], gait(RUN, RUN_PHASE, _K_RUN), fps=50, stride=True),
        "brace": compose(1.0, brace, fps=48),
        "open": compose(0.9, open_clip, loop="hold", fps=30),
        "open_idle": compose(3.0, open_idle, fps=12),
        "close": compose(0.7, close_clip, loop=False, fps=30),
        "charge": compose(CHARGE_L, charge, loop="hold", fps=30),
        "charge_hold": compose(0.6, charge_hold, fps=40),
        "fire": compose(0.75, fire, loop=False, fps=30),
        "bash_windup": compose(2.0, bash_windup, loop=False, fps=30),
        "bash": compose(0.7, bash, loop=False, fps=60),
        "bash_miss": compose(1.2, bash_miss, loop=False, fps=30),
        "hurt_shut": compose(0.45, hurt_shut, loop=False, fps=30),
        "hurt_open": compose(0.55, hurt_open, loop=False, fps=30),
        "death": compose(DEATH_L, death, loop="hold", fps=24),
    }
    bad = []
    for n, c in clips.items():
        err = c.pop("_ik_err")
        if err > 0.15:
            bad.append("%s: a foot misses its target by %.2f px" % (n, err))
    for n in ("idle", "walk", "run", "dormant", "open_idle", "brace"):
        check_loop(n, clips[n])
    write(M, clips)
    for n, g, ph in (("walk", WALK, WALK_PHASE), ("run", RUN, RUN_PHASE)):
        sp = nominal(g)
        print("  %-5s planted at %.2f b/s" % (n, sp))
        for leg in LEGS:
            low, share, slip = foot_slip(clips[n], leg, sp * 16)
            print("    %s low %.2f stance %d%% slip %.2f px" % (leg, low, share, slip))
    for b in bad:
        print("WARNING", b)


if __name__ == "__main__":
    main()
