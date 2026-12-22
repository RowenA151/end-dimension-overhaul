"""The Rasp (the Moult's lizard, docs/22): a flat gliding lizard a block and a half long that lives on the needles and the
shed skins and scrapes loose skin off resting dragons. Slate back with a slanting groove-black band like the needles',
bone belly and jaw, a file of small teeth along its lower jaw, a citrine throat flag, and on each flank a fan of six long
ribs with skin between them, folded back along the body until it leaps.

The rest pose (this file) stands on the ground with the fans spread flat: the clips (rasp_anims.py) fold them.
Run from the repo root:  python3 scripts/models/rasp.py && python3 scripts/models/rasp_anims.py
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where, ASSETS

NONE = (0, 0, 0, 0)
SLATE, DUSK, INK, BONE, PALE, CIT, LEMON, MOSS = (hexc(h) for h in ('5a6478', '434b60', '23283a', 'cfc6ae', 'ece5cf', 'b9cc4e', 'e4ee9a', '6f8234'))


def lit(c, r, k=1.0, var=4):
    n = r.uniform(-var, var)
    return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)


def back(face, x, y, w, h, r):
    """Slate scales, dark slanting bands across the back, paling to bone low on the flanks."""
    fx, fy, fz = where(face, x, y, w, h)
    if face == 'down':
        return lit(BONE, r, 0.9 if (x + y) % 3 == 0 else 1)
    if face in ('east', 'west') and fy < 0.34:
        return lit(mix(BONE, SLATE, 0.2), r)
    band = (y if face == 'up' else x) + (abs(x - (w - 1) / 2) * 0.6 if face == 'up' else (h - y) * 0.5)
    if int(band) % 7 in (0, 1):
        return lit(INK, r)
    if int(band) % 7 == 2:
        return lit(mix(SLATE, PALE, 0.35), r)  # a pale edge behind every band
    if face == 'up' and abs(x - (w - 1) / 2) < 1 and y % 2 == 0:
        return lit(mix(SLATE, PALE, 0.5), r)   # the keel down its spine
    return lit(SLATE if (x + y) % 2 else mix(SLATE, DUSK, 0.6), r)


def face_fn(face, x, y, w, h, r):
    """The head: slate on top, a black stripe through the eye, bone lips."""
    fx, fy, fz = where(face, x, y, w, h)
    if face == 'down' or fy < 0.3:
        return lit(PALE, r)
    if face in ('east', 'west') and fy < 0.62:
        return lit(INK, r)
    if face == 'up' and (x in (0, w - 1)):
        return lit(mix(SLATE, PALE, 0.45), r)
    return lit(SLATE if (x + y) % 2 else mix(SLATE, DUSK, 0.6), r)


def eye_glow(face, x, y, w, h):
    return (*LEMON[:3], 255) if face in ('east', 'west', 'up') and not (x == w // 2 and face != 'up') else None


def eye_fn(face, x, y, w, h, r):
    if face in ('east', 'west') and x == w // 2:
        return INK  # the slit
    return LEMON if face in ('east', 'west', 'up') else CIT


def blade(front, last):
    """One rib and the skin behind it: the rib dark along its front edge, citrine skin with ink bars that make rings over the
    whole open fan, a pale scalloped rim."""
    def f(face, x, y, w, h, r):
        if face not in ('up', 'down'):
            return lit(MOSS, r)
        fx, fy, fz = where(face, x, y, w, h)
        out = fx if front > 0 else 1 - fx  # 0 at the body, 1 at the tip
        if fz < 1.0 / h + 0.01:
            return lit(mix(DUSK, BONE, out), r)
        if out > 1 - 1.2 / w:
            return NONE if (y + x) % 3 == 0 else lit(PALE, r)
        if last and fz > 1 - 1.0 / h and r.random() < 0.4:
            return NONE
        c = mix(MOSS, CIT, min(1, out * 1.6))
        if 0.44 < out < 0.56 or 0.76 < out < 0.86:
            c = INK
        elif out > 0.86:
            c = LEMON
        return lit(c, r, 1.12 if face == 'down' else 1)
    return Material(CIT, fn=f, edge=0)


def teeth(face, x, y, w, h, r):
    if face in ('up', 'down'):
        return lit(PALE, r)
    return NONE if (x % 2 and y < h - 1) else lit(PALE, r, 1.05)


def flag(face, x, y, w, h, r):
    if face not in ('east', 'west'):
        return lit(CIT, r)
    fx, fy, fz = where(face, x, y, w, h)
    if (fz > 0.85 or fy < 0.15) and r.random() < 0.3:
        return NONE
    return lit(LEMON if math.hypot(fz - 0.45, fy - 0.45) < 0.24 else CIT, r, 0.8 if x % 3 == 0 else 1)


BACK = Material(SLATE, fn=back, edge=0.0)
HEAD = Material(SLATE, fn=face_fn, edge=0.0)
EYE = Material(LEMON, fn=eye_fn, edge=0.0, glow_fn=eye_glow)
JAW = Material(PALE, var=6, edge=0.1)
TEETH = Material(PALE, fn=teeth, edge=0.0)
FLAG = Material(CIT, fn=flag, edge=0.0)
LEG = Material(SLATE, var=6, edge=0.12, stripes=(INK, 3, 'v'), bottom=1.1)
FOOT = Material(BONE, var=6, edge=0.15)
CLAW = Material(INK, var=4, edge=0.0)
TONGUE = Material(hexc('8d6fa8'), var=5, edge=0.0)

Y = 2.3
RIBS = 6


def build():
    m = Model('rasp', density=2, bounds=(1.9, 0.8, 0.2))
    root = m.bone('root', pivot=(0, 0, 0))
    body = m.bone('body', root, pivot=(0, Y, 0))
    body.box((0, Y, -1.6), (4.2, 2.2, 5.4), BACK)
    body.box((0, Y + 0.05, -1.9), (4.8, 1.4, 3.6), BACK)
    hips = m.bone('hips', body, pivot=(0, Y, 1.0))
    hips.box((0, Y, 2.6), (3.6, 2.0, 3.8), BACK)

    neck = m.bone('neck', body, pivot=(0, Y + 0.2, -4.1))
    neck.box((0, Y + 0.2, -4.7), (2.8, 1.8, 1.8), BACK)
    fl = m.bone('flag', neck, pivot=(0, Y - 0.6, -4.2))
    fl.box((0, Y - 2.2, -5.1), (0.3, 3.2, 3.0), FLAG)
    head = m.bone('head', neck, pivot=(0, Y + 0.3, -5.4))
    head.box((0, Y + 0.7, -6.9), (3.8, 1.8, 3.2), HEAD)
    head.box((0, Y + 0.45, -9.0), (2.8, 1.3, 1.4), HEAD)
    for s in (1, -1):
        head.box((s * 1.75, Y + 1.35, -7.0), (0.9, 1.2, 1.3), EYE)
        head.box((s * 1.35, Y + 1.85, -7.0), (1.3, 0.5, 1.8), BACK)       # brows
        head.box((s * 1.7, Y + 1.0, -5.3), (0.6, 0.8, 1.3), CLAW, rotation=(0, s * 18, 0))  # two small back-swept horns
    jaw = m.bone('jaw', head, pivot=(0, Y - 0.1, -5.6))
    jaw.box((0, Y - 0.55, -7.5), (3.2, 0.8, 4.2), JAW)
    jaw.box((0, Y + 0.0, -8.2), (3.3, 0.7, 3.0), TEETH, inflate=-0.05)
    jaw.box((0, Y - 1.05, -8.6), (2.0, 0.5, 1.8), TEETH)                   # the file under its chin
    tg = m.bone('tongue', jaw, pivot=(0, Y - 0.1, -7.0))
    tg.box((0, Y - 0.1, -8.0), (1.2, 0.3, 2.4), TONGUE)

    # the tail: four links, thinning, a leaf of skin at the tip to steer by
    prev, z = hips, 4.4
    for i, (wd, ln) in enumerate(((2.6, 3.4), (1.9, 3.4), (1.3, 3.4), (0.8, 3.6))):
        t = m.bone('tail_%d' % (i + 1), prev, pivot=(0, Y, z))
        t.box((0, Y, z + ln / 2), (wd, wd * 0.75, ln + 0.3), BACK)
        prev, z = t, z + ln
    prev.box((0, Y, z - 0.6), (3.0, 0.2, 3.0), blade(1, True))

    # six ribs a side; each blade overlaps the next, so the open fan has no gaps
    for s, n in ((1, 'l'), (-1, 'r')):
        for i in range(RIBS):
            pz = -3.4 + i * 1.15
            ln = (6.2, 8.2, 9.2, 9.2, 8.2, 6.4)[i]
            w = m.bone('rib_%d_%s' % (i + 1, n), body if i < 4 else hips, pivot=(s * 1.9, Y + 0.25 + i * 0.03, pz), rotation=(0, s * (26 - i * 11), 0))
            a, b = ln * 0.52, ln * 0.48
            w.box((s * (1.9 + a / 2), Y + 0.25 + i * 0.03, pz + 1.0), (a, 0.12, 2.6), blade_part(s, i, 0))
            t = m.bone('rib_%d_%s_tip' % (i + 1, n), w, pivot=(s * (1.9 + a), Y + 0.25 + i * 0.03, pz))
            t.box((s * (1.9 + a + b / 2), Y + 0.25 + i * 0.03, pz + 1.2), (b, 0.12, 3.0), blade_part(s, i, 1))

        for part, pz, own in (('f', -3.4, body), ('b', 3.4, hips)):
            leg = m.bone('leg_%s_%s' % (part, n), own, pivot=(s * 1.8, Y - 0.2, pz), rotation=(0, s * (24 if part == 'f' else -28), 0))
            leg.box((s * 3.3, Y - 0.2, pz), (3.2, 1.0, 1.1), LEG)
            low = m.bone('leg_%s_%s_foot' % (part, n), leg, pivot=(s * 4.7, Y - 0.2, pz))
            low.box((s * 4.9, 1.05, pz), (0.8, 2.1, 0.8), LEG)
            low.box((s * 5.0, 0.15, pz - 0.4), (1.5, 0.3, 1.5), FOOT)
            for k in (-1, 0, 1):
                low.box((s * (5.0 + k * 0.55), 0.12, pz - 1.6), (0.3, 0.24, 1.2), CLAW, rotation=(0, -k * s * 16, 0))
    return m


def blade_part(s, i, tip):
    """The inner or outer half of a blade, painted as one."""
    def f(face, x, y, w, h, r):
        if face not in ('up', 'down'):
            return lit(MOSS, r)
        fx, fy, fz = where(face, x, y, w, h)
        o = fx if s > 0 else 1 - fx
        out = (o * 0.52) if not tip else 0.52 + o * 0.48
        if fz < 1.0 / h:
            return lit(mix(DUSK, BONE, out), r)
        if tip and o > 1 - 1.0 / w:
            return NONE if y % 3 == 0 else lit(PALE, r)
        if i == RIBS - 1 and fz > 1 - 1.0 / h and r.random() < 0.4:
            return NONE
        c = mix(MOSS, CIT, min(1, out * 1.8))
        if 0.36 < out < 0.47 or 0.7 < out < 0.8:
            c = INK
        elif out > 0.8:
            c = LEMON
        return lit(c, r, 1.12 if face == 'down' else 1)
    return Material(CIT, fn=f, edge=0)


if __name__ == '__main__':
    p = f'{ASSETS}/animations/rasp.animation.json'
    if os.path.exists(p):
        os.remove(p)  # every clip comes from rasp_anims.py
    build().write()
