"""The Knucklebone (2026-12-22): a hermit crab of the Bone Shoals that wears a piece of the fallen dragon. A slate-dark
body with bone-pale claw tips and star-gold eyes on stalks, three pairs of jointed legs, one great claw and one small,
and behind them a soft pale tail it never lets anyone see. Drawn in, nothing shows but the bone.

It wears one of three houses, each a bone of its own under `shell` (KnuckleboneRenderer shows one): shell_knuckle (a
knuckle of the dragon, a waisted knob with two heads), shell_block (a bone block) and shell_skull (a skeleton's skull). They
stand 2 px clear of the ground, which is how far it lets itself down when it hides.

Clips are written by knucklebone_anims.py (run it after this script). Run from the repo root:
python3 scripts/models/knucklebone.py && python3 scripts/models/knucklebone_anims.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Material, Model, hexc, mix

m = Model('knucklebone', bounds=(1.4, 1.2, 0.5))

SLATE = Material(hexc('3a4152'), var=7, blot=6, edge=0.28, top=1.16, bottom=0.72, specks=((hexc('566078'), 0.1),))
SLATE_D = Material(hexc('2a2f3d'), var=6, edge=0.22, top=1.1, bottom=0.75)
JOINT = Material(hexc('6f7a90'), var=6, edge=0.15)
TIP = Material(hexc('d8d2b8'), var=6, edge=0.2, top=1.05, bottom=0.8)
CLAW = Material(hexc('49526a'), var=7, blot=6, edge=0.28, top=1.18, bottom=0.75, grad=(hexc('d8d2b8'), 'front', 0.45))
SOFT = Material(hexc('b99aa8'), var=6, edge=0.18, top=1.1, bottom=0.8, stripes=(hexc('a48494'), 2, 'v'))
MOUTH = Material(hexc('1b1d28'), var=3, edge=0.0)
DARK = Material(hexc('14151d'), var=2, edge=0.0)


def eye_px(face, x, y, w, h, *_):
    return hexc('fff6cf') if y == 0 else hexc('e8c65a')


EYE = Material(hexc('f0d27a'), fn=eye_px, glow_fn=eye_px)

B0, B1, B2, B3, B4 = (hexc(c) for c in ('f0ecdc', 'e1dcc6', 'cbc4a6', 'aaa180', '7f7759'))


def bone_px(seed, pits=0.05):
    """Old bone: lit from above, grain running along it, a few pits."""
    def fn(face, x, y, w, h, rng):
        base = {'up': 0.0, 'down': 3.0}.get(face, 0.7 + 1.7 * y / max(1, h - 1))
        base += 0.6 if (x * 5 + seed * 3 + y // 3) % 7 == 0 else 0.0
        if x in (0, w - 1) or y in (0, h - 1):
            base += 0.35 if face != 'up' else -0.2
        if rng.random() < pits:
            base += 1.6
        ramp = (B0, B1, B2, B3, B4)
        i = max(0.0, min(3.999, round(base * 2) / 2))
        return mix(ramp[int(i)], ramp[int(i) + 1], i % 1)
    return Material(B1, fn=fn)


def block_px(face, x, y, w, h, rng):
    """A bone block standing on end: rings above and below, fluted down its sides."""
    if face in ('up', 'down'):
        r = min(x, y, w - 1 - x, h - 1 - y)
        c = (B3, B1, B0, B2, B1, B0)[min(r, 5)]
        return c if face == 'up' else mix(c, B4, 0.45)
    if y in (0, h - 1):
        return B2 if y == 0 else B4
    c = (B2, B0, B1, B1, B3, B0, B1, B1, B2, B0, B1, B3)[x % 12]
    return mix(c, B3, 0.45 * y / h + (0.25 if rng.random() < 0.08 else 0))


def skull_px(face, x, y, w, h, rng):
    """A skeleton's skull, its face to the front."""
    g = lambda v: (v, v, v - 4, 255)
    if face == 'north':
        sx = min(x, w - 1 - x)
        if y in (4, 5) and sx in (1, 2, 3):
            return hexc('26262b') if y == 4 or sx != 3 else hexc('3b3b42')
        if y == 6 and sx == 4:
            return hexc('55555c')
        if y == 8 and sx >= 1:
            return hexc('4a4a50') if x % 2 == 0 else g(168)
    v = {'up': 205, 'down': 105}.get(face, 196 - int(46 * y / max(1, h - 1)))
    if x in (0, w - 1) or y in (0, h - 1):
        v -= 14
    if rng.random() < 0.1:
        v -= 18
    return g(v)


root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 3.4, -1))

# ---- the front half: a shield with a ridge, a face under it
body.box((0, 4.0, -4.0), (5.6, 2.6, 5.4), SLATE)
body.box((0, 5.3, -3.6), (3.8, 0.7, 4.4), SLATE)
body.box((0, 2.7, -3.6), (4.2, 0.9, 4.2), SLATE_D)
head = m.bone('head', body, pivot=(0, 4.0, -6.4))
head.box((0, 4.1, -7.1), (4.2, 2.2, 1.6), SLATE)
head.box((0, 4.9, -8.0), (1.2, 0.5, 0.8), SLATE_D)                       # the point between its eyes
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    p = m.bone(f'palp_{s}', head, pivot=(sx * 0.8, 3.2, -7.8))
    p.box((sx * 0.8, 2.6, -8.0), (0.8, 1.7, 0.7), JOINT)                 # mouthparts, always busy
    st = m.bone(f'stalk_{s}', head, pivot=(sx * 1.3, 5.0, -7.2), rotation=(12, 0, sx * 16))
    st.box((sx * 1.3, 6.4, -7.2), (0.7, 2.8, 0.7), JOINT)
    e = m.bone('eye_left' if sx > 0 else 'eye_right', st, pivot=(sx * 1.3, 7.6, -7.2))
    e.box((sx * 1.3, 8.3, -7.2), (1.4, 1.5, 1.4), EYE)
    a = m.bone(f'antenna_{s}', head, pivot=(sx * 1.9, 4.3, -7.7), rotation=(-24, -sx * 34, 0))
    a.box((sx * 1.9, 4.3, -9.6), (0.45, 0.45, 3.8), JOINT)
    at = m.bone(f'antenna_{s}_tip', a, pivot=(sx * 1.9, 4.3, -11.5), rotation=(16, -sx * 10, 0))
    at.box((sx * 1.9, 4.3, -13.3), (0.35, 0.35, 3.6), TIP)

# ---- the soft tail, coiled into whatever it wears
tail = m.bone('tail', body, pivot=(0, 4.2, -1.4))
tail.box((0, 4.3, 0.4), (4.2, 3.0, 3.8), SOFT)
tail_2 = m.bone('tail_2', tail, pivot=(0, 4.6, 2.2), rotation=(-24, 14, 0))
tail_2.box((0, 4.6, 3.6), (3.2, 2.5, 3.2), SOFT)
tail_2.box((0.4, 4.9, 5.6), (1.8, 1.6, 1.6), SOFT)

# ---- claws: the right one great, the left one small
for sx, k in ((-1, 1.0), (1, 0.62)):
    s = 'l' if sx > 0 else 'r'
    arm = m.bone(f'arm_{s}', body, pivot=(sx * 2.4, 3.6, -5.6), rotation=(0, sx * 16, 0))
    arm.box((sx * 3.2, 3.5, -7.0), (1.5 * k + 0.3, 1.5 * k + 0.3, 3.0), SLATE_D)
    c = m.bone(f'claw_{s}', arm, pivot=(sx * 3.4, 3.4, -8.4), rotation=(0, -sx * 34, 0))
    n = 5.0 * k
    c.box((sx * 3.4, 3.3, -8.6 - n * 0.32), (3.0 * k, 3.4 * k, n * 0.7), CLAW)       # palm
    c.box((sx * 3.4 - sx * 0.7 * k, 2.5, -8.6 - n * 0.85), (1.3 * k, 1.5 * k, n * 0.6), TIP)   # the fixed finger
    f = m.bone(f'finger_{s}', c, pivot=(sx * 3.4, 4.2, -8.6 - n * 0.6))
    f.box((sx * 3.4 + sx * 0.3 * k, 4.2, -8.6 - n * 0.9), (1.4 * k, 1.3 * k, n * 0.7), TIP)

# ---- legs: out from under the shield, a knee held high, the shin down to a pale point
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    for i, z in enumerate((-4.9, -3.2, -1.5)):
        lg = m.bone(f'leg_{i}_{s}', body, pivot=(sx * 2.4, 3.2, z), rotation=(0, sx * (1 - i) * 14, 0))
        lg.box((sx * 4.2, 3.4, z), (3.8, 1.1, 1.1), SLATE)
        sh = m.bone(f'shin_{i}_{s}', lg, pivot=(sx * 5.8, 3.5, z))
        sh.box((sx * 6.0, 2.6, z), (0.95, 2.4, 0.95), SLATE_D)
        sh.box((sx * 6.05, 0.7, z), (0.6, 1.4, 0.6), TIP)

# ---- what it wears
shell = m.bone('shell', root, pivot=(0, 2, 3))


def way(house, at, size):
    """The dark way in. Drawn back into the house while the crab is shut in it, so all there is to see is bone."""
    m.bone('way_' + house.name[6:], house, pivot=at).box(at, size, DARK)


k = m.bone('shell_knuckle', shell, pivot=(0, 2, 3))
K = [bone_px(i) for i in range(6)]
k.box((0, 6.2, 3.0), (9.6, 7.4, 9.0), K[0])                 # the waist of the bone
k.box((0, 5.4, 3.0), (11.2, 5.0, 7.4), K[1])
k.box((0, 6.0, 3.2), (7.8, 6.6, 11.0), K[2])
for sx, up, r in ((1, 10.0, 8), (-1, 10.6, -8)):            # its two heads, a groove between
    kw = dict(rotation=(0, 0, -r), pivot=(sx * 3.1, up, 3.2))
    k.box((sx * 3.1, up, 3.2), (5.0, 4.6, 7.8), K[3], **kw)
    k.box((sx * 3.1, up + 0.2, 3.2), (3.8, 5.4, 6.0), K[4], **kw)
    k.box((sx * 3.1, up - 0.1, 3.2), (6.0, 3.2, 6.0), K[5], **kw)
k.box((-3.6, 3.1, 7.6), (3.4, 2.2, 3.0), K[4])              # a spur where a sinew held
way(k, (0, 4.3, -2.2), (6.8, 4.4, 0.7))
b = m.bone('shell_block', shell, pivot=(0, 2, 3))
b.box((0, 8.0, 3.4), (12, 12, 12), Material(B1, fn=block_px))
way(b, (0, 4.4, -2.55), (7, 4.6, 0.3))
sk = m.bone('shell_skull', shell, pivot=(0, 2, 3))
sk.box((0, 7.0, 3.0), (10, 10, 10), Material(hexc('b8b8b4'), fn=skull_px))
way(sk, (0, 3.1, -1.95), (6, 2.2, 0.3))

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))
m.write()
