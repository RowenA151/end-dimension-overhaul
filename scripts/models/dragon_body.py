"""Paint and parts for the big dragons' bodies: hide in overlapping scales, plates, membranes with veins, blades, toes and
wing fingers. A dragon is as big as a house, so it is made of many small shaped pieces that each can move
(docs/THEME.md, "The bigger the creature, the more detail"). eyrie_sovereign.py puts them together.

Geo pixels, front toward -z, +x the creature's left; sx is 1 on the left side and -1 on the right.
"""
import math
import os

from PIL import Image

from dragon_rig import mirror, ray
from mobgen import ASSETS, Material, mix, where

CYAN, PALE, GOLD = (0x3F, 0xE6, 0xD2), (0xC8, 0xFF, 0xF6), (0xE8, 0xDF, 0xAE)


def lit(col, a):
    """A glow of strength a (0..1): the glow texture is added to the skin."""
    return tuple(int(c * a) for c in col) + (255,)


def rim(col, a, back_only=False):
    def g(face, x, y, w, h):
        if x in (0, w - 1) or y in (0, h - 1):
            return lit(col, a)
        return None
    return g


# ---------------------------------------------------------------- paint
def scales(back, side, belly, seed, cell=(5, 4), depth=26, sheen=None, glow=0.0):
    """Hide in rows of overlapping scales: each has a lit crown, a dark lower rim and a slightly different tone. The colour
    runs from the back down the side to the belly, on every face alike."""
    cw, ch = cell

    def fn(face, x, y, w, h, rng):
        _, up, _ = where(face, x, y, w, h)
        base = belly if face == "down" else back if face == "up" else mix(side, back, max(0, up * 1.6 - 0.6)) if up > 0.375 else mix(belly, side, up / 0.375 * 0.75 + 0.25)
        row = y // ch
        sx = (x + (row % 2) * (cw // 2)) % cw
        sy = y % ch
        tone = ((row * 7919 + ((x + (row % 2) * (cw // 2)) // cw) * 104729 + seed * 31) % 17) / 17.0 - 0.5
        n = tone * depth * 0.5 + rng.uniform(-3, 3)
        edge = sx == 0 or sx == cw - 1
        if sy == ch - 1:
            n -= depth * (0.2 if sx == cw // 2 else 0.95 if edge else 0.6)  # a rounded tip and the shadow round it
        elif sy == ch - 2 and edge:
            n -= depth * 0.45
        elif sy == 0:
            n -= depth * 0.15 if not edge else -depth * 0.1
        elif sx == cw // 2:
            n += depth * (0.65 if sy == 1 else 0.4)  # the keel down its middle catches the light
        c = tuple(v + n for v in base)
        if sheen and sy == 1 and sx == cw // 2 and face != "down" and tone > 0.12:
            c = mix(c, sheen, 0.35)
        return (*c, 255)
    return Material(back, fn=fn, seed=seed, glow_fn=rim(CYAN, glow) if glow else None)


def mottled(mat, blotch, bands=0, k=0.55):
    """A hide with weathered blotches in another colour, and `bands`: every that many texels a darker one crosses the back."""
    def fn(face, x, y, w, h, rng):
        c = mat.fn(face, x, y, w, h, rng)
        m = math.sin(x * 0.9 + y * 0.55 + w * 1.7) + math.sin(y * 0.8 - x * 0.45 + h * 2.1)
        if m > 0.75:
            c = (*mix(c[:3], blotch, k * min(1, (m - 0.75) * 2.2)), 255)
        if bands and (y % bands < 3 if face == "up" else face in ("east", "west") and x % bands < 3 and y < h * (0.35 + 0.25 * ((x // bands) % 2))):
            c = (*(v * 0.66 for v in c[:3]), 255)
        return c
    return Material(mat.base[:3], fn=fn, seed=mat.seed, glow_fn=mat.glow_fn)


def plate(col, lip, seed, glow=0.0, col_glow=CYAN):
    """A worn plate: growth lines, a pale chipped lip at its rear or lower edge, a dark root."""
    def fn(face, x, y, w, h, rng):
        _, up, back = where(face, x, y, w, h)
        t = back if face in ("up", "down", "east", "west") else 1 - up
        n = rng.uniform(-5, 5) - (11 if int(t * max(w, h) * 0.6) % 3 == 0 else 0) - 22 * (1 - t) * 0.6
        c = mix(col, lip, max(0, t * 1.5 - 0.75))
        if rng.random() < 0.05:
            n -= 22
        k = 1.08 if face == "up" else 0.78 if face == "down" else 1.0
        return (*(v * k + n for v in c), 255)

    def g(face, x, y, w, h):
        _, _, back = where(face, x, y, w, h)
        return lit(col_glow, glow) if glow and back > 0.8 and face in ("up", "east", "west", "south") else None
    return Material(col, fn=fn, seed=seed, glow_fn=g if glow else None)


def horny(root, tip, seed, glow=0.0, rings=9):
    """Horn or claw growing back from its root (front end) to a paler, smoother tip."""
    def fn(face, x, y, w, h, rng):
        _, _, t = where(face, x, y, w, h)
        n = rng.uniform(-5, 5) - (13 if int(t * rings) % 2 == 0 else 0) * (1 - 0.6 * t)
        return (*(v + n for v in mix(root, tip, t)), 255)

    def g(face, x, y, w, h):
        _, _, t = where(face, x, y, w, h)
        return lit(GOLD, glow * t) if glow else None
    return Material(root, fn=fn, seed=seed, glow_fn=g if glow else None)


def forward_horny(root, tip, seed, glow=0.0):
    """As horny, but growing forward (claws, fangs that point ahead)."""
    m = horny(root, tip, seed)
    old = m.fn

    def fn(face, x, y, w, h, rng):
        _, _, back = where(face, x, y, w, h)
        n = rng.uniform(-5, 5)
        return (*(v + n for v in mix(tip, root, back)), 255)
    m.fn = fn
    if glow:
        m.glow_fn = lambda face, x, y, w, h: lit(GOLD, glow * (1 - where(face, x, y, w, h)[2]))
    return m


def web(lead, trail, seed, scallop=0.0, veins=5, edge_glow=0.22, tatter=0.0, span=(0.0, 1.0), holes=0):
    """A wing membrane: dark by the bone, thinner and lighter toward its trailing edge, veins branching back, fine creases
    across; `span` is the part of the way from bone to edge this piece covers; `scallop` cuts a curve that many texels deep into the trailing edge, `tatter` a few old tears,
    `holes` that many worn right through."""
    def worn(x, back, w, h):
        for k in range(holes):
            cx, cy = (seed * 53 + k * 97) % max(1, w), h * (0.25 + 0.55 * ((seed * 31 + k * 61) % 100) / 100)
            if ((x - cx) / (1.3 + (seed + k) % 2)) ** 2 + ((back - cy) / (1.8 + 1.2 * ((seed + k) % 3))) ** 2 < 1:
                return True
        return False

    def alive(face, x, y, w, h):
        back = h - 1 - y if face == "down" else y  # texels from the trailing edge
        back = y if face == "up" else h - 1 - y
        cut = scallop * math.sin(math.pi * (x + 0.5) / w) if scallop else 0
        if tatter:
            for k in range(2):
                at = (seed * 37 + k * 53) % w
                cut = max(cut, tatter * (1 - abs(x - at) / 1.6))
        return back, cut

    def fn(face, x, y, w, h, rng):
        if face not in ("up", "down"):
            return (0, 0, 0, 0) if (scallop or tatter) and face == "south" else (*(c - 14 for c in lead), 255)
        back, cut = alive(face, x, y, w, h)
        if back < cut or worn(x, back, w, h):
            return (0, 0, 0, 0)
        t = 1 - back / max(1, h - 1)
        fork = int(2.2 * math.sin(t * 5 + x // max(1, veins)) * t)
        vein = (x + fork) % max(2, veins) == 0
        n = rng.uniform(-4, 4) - (17 if vein else 0) - (9 if face == "down" else 0) + (7 if (back % 5 == 0 and not vein) else 0)
        if back < cut + 1.2 and span[1] == 1:
            n += 26
        return (*(v + n for v in mix(lead, trail, (span[0] + (span[1] - span[0]) * t) ** 1.3)), 255)

    def g(face, x, y, w, h):
        if face not in ("up", "down"):
            return None
        back, cut = alive(face, x, y, w, h)
        if back < cut or worn(x, back, w, h):
            return None
        if back < cut + 1.2 and span[1] == 1:
            return lit(CYAN, edge_glow)
        return lit(CYAN, 0.05)
    return Material(lead, fn=fn, seed=seed, glow_fn=g if edge_glow else None)


def belly(col, seed):
    """Wide belly plates seen from below and the side: one dark step every few texels."""
    def fn(face, x, y, w, h, rng):
        _, up, back = where(face, x, y, w, h)
        n = rng.uniform(-4, 4) + 14 * (up - 0.5) - (20 if face != "down" and up < 0.2 else 0)
        if face == "down" and (y % 4) == 0:
            n -= 20
        return (*(c + n for c in col), 255)
    return Material(col, fn=fn, seed=seed)


# ---------------------------------------------------------------- parts
def along(bone, a, b, size, mat, extra=2.0, roll=0.0):
    """A box from a to b in the y-z plane, `size` (width, height), reaching `extra` past the two ends together."""
    cy, cz = (a[1] + b[1]) / 2, (a[2] + b[2]) / 2
    dy, dz = b[1] - a[1], b[2] - a[2]
    ang = math.degrees(math.atan2(dy, abs(dz)))
    L = math.hypot(dy, dz) + extra
    w, h = size
    cx = (a[0] + b[0]) / 2
    s = -1 if dz < 0 else 1
    return bone.cube([cx - w / 2, cy - h / 2, cz - L / 2], [w, h, L], mat, rotation=[ang * s, 0, roll], pivot=[cx, cy, cz])


def blade(m, name, parent, at, h, lean, mats, w=2.2, studs=0.0):
    """A back spine that can lie down or stand up (turn its bone about X): three narrowing pieces sweeping back, with a
    pair of low studs beside its root."""
    root, tip = mats
    b = m.bone(name, parent, at)
    x, y, z = at
    p = (x, y - 1.0, z)
    for k, (l, ww, a) in enumerate(((h * 0.46, w, lean), (h * 0.40, w * 0.76, lean - 12), (h * 0.32, w * 0.5, lean - 26))):
        q = ray(b, p, l, ww, tip if k == 2 else root, a, 0, 1, h=ww * (2.1 - 0.35 * k))
        p = tuple(i + (j - i) * 0.86 for i, j in zip(p, q))
    if studs:
        for sx in (-1, 1):
            ray(b, (x + studs * sx, y - 1.6, z - 0.5), h * 0.36, w * 0.95, root, lean * 0.8, 16, sx, h=w * 1.1)
    return b


def toe(m, name, parent, at, yaw, sx, hide, claw, size=3.0, length=6.5):
    """A toe with two knuckles and a hooked claw, turning at its root."""
    b = m.bone(name, parent, at)
    x, y, z = at
    r = [0, -yaw * sx, 0]
    piv = [x, y, z]
    b.cube([x - size / 2, y - size * 0.55, z - length], [size, size * 1.05, length + 1.4], hide, rotation=r, pivot=piv)
    b.cube([x - size * 0.58, y - size * 0.62, z - length * 0.62], [size * 1.16, size * 1.25, 2.0], hide, rotation=r, pivot=piv)
    s, c = math.sin(math.radians(yaw)) * sx, math.cos(math.radians(yaw))
    tipx, tipz = x + s * length, z - c * length
    cl = m.bone(name + "_claw", b, (tipx, y - 0.2, tipz))
    for k, (l, w, drop, reach) in enumerate(((4.4, size * 0.62, 12, 0), (3.2, size * 0.4, 46, 3.7))):
        a = math.radians(yaw)
        px, pz = tipx + s * reach, tipz - c * reach
        cl.cube([px - w / 2, y - 0.4 - w / 2 - 0.6 * k, pz - l], [w, w * 1.15, l + 0.6], claw, rotation=[drop, -yaw * sx, 0], pivot=[px, y - 0.4 - 0.4 * k, pz])
    return b


def finger(m, name, parent, wrist, yaw, sx, segs, webs, mats, lift=0.0):
    """A wing finger from the wrist: bones run out along the wing (+x on the left) turned back by yaw, narrowing at each
    knuckle, with a strip of membrane behind it that is deeper further out, meeting the next finger's bone.
    segs: (length, thickness); webs: (from, width, depth, scallop)."""
    hide, knuckle, membrane = mats
    b = m.bone(name, parent, wrist)
    x, y, z = wrist
    r = [0, -yaw * sx, 0]
    X = mirror(sx)
    d = 0.0
    ax = abs(x)
    for i, (l, t) in enumerate(segs):
        b.cube([X(ax + d, l + 0.6), y - t / 2 + lift, z - t / 2], [l + 0.6, t, t * 1.15], hide, rotation=r, pivot=[x, y, z])
        if i:
            k = t * 1.55
            b.cube([X(ax + d - k / 2, k), y - k / 2 + lift, z - k / 2], [k, k, k], knuckle, rotation=r, pivot=[x, y, z])
        d += l
    for i, (x0, w, depth, sc) in enumerate(webs):
        b.cube([X(ax + x0, w), y - 0.3 + lift, z + 0.4], [w, 0.6, depth], membrane(i, sc), rotation=r, pivot=[x, y, z])
    return b


def write(m, glow_name=None):
    """Writes a model, its skin, and its glow (textures/entity/glow, black where nothing glows; client/GlowLayer adds it),
    the same for each age."""
    m.write()
    mask = os.path.join(ASSETS, "textures", "entity", m.name + "_glowmask.png")
    g = Image.open(mask).convert("RGBA")
    out = Image.new("RGBA", g.size, (0, 0, 0, 255))
    out.paste(g, (0, 0), g)
    folder = os.path.join(ASSETS, "textures", "entity", "glow")
    for path in (m.name, m.name + "_young", m.name + "_old"):
        if path == m.name or os.path.exists(os.path.join(folder, path + ".png")):
            out.save(os.path.join(folder, path + ".png"))
    os.remove(mask)
    print("%s: %d bones, %d cubes" % (m.name, len(m.bones), sum(len(b.cubes) for b in m.bones)))
