"""The Shardmole (new prey, 2026-12-17; model upgrade 2026-12-18): a low dark-violet digger of the Crystal Shelf with
big pale spade claws, a pink star of a snout and Shelf crystals grown through its back. When something comes close it
digs itself in, leaving only the crystals showing, like a little crystal cluster in the ground.

Bones: root > body (the torso: belly, shoulder hump, rump) > crystals > crystal_0..6 (each a shaft and a tip, glowing);
body > head > snout (muzzle, nose star, whisker_l/r), jaw (teeth), ear_l/r and eye_l/r (squash them to blink); body > arm_l/r
(upper arm) > claw_l/r (the spade hand, five claws); body > hind_l/r (thigh) > foot_l/r; body > tail > tail_tip.
Every limb is two bones so the feet can be planted by IK.

Clips are written by shardmole_anims.py (run it after this script); this one writes the model and a rest clip.
Run from the repo root: python3 scripts/models/shardmole.py && python3 scripts/models/shardmole_anims.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix

# ---- paint: velvet fur on one ramp, dark under the belly and light along every top edge; the shade follows the
# height on the animal, so stacked cubes read as one round body instead of as separate bricks
FUR = [hexc(c) for c in ('1e1929', '2a2338', '393049', '4a3f5e', '5f5376', '786b91')]
SKIN = [hexc(c) for c in ('463c58', '574b6b', '6e6184', '86789d', '9f91b6', '9f91b6')]


def ramp(cols, i):
    i = max(0.0, min(len(cols) - 1.001, round(i * 2) / 2))  # half steps: flat patches of colour, no noise
    return mix(cols[int(i)], cols[int(i) + 1], i % 1)


def fur(cy, h, cols=FUR, lift=0.0, strands=True):
    """Fur (or skin) for a cube centred at height cy, h tall."""
    def fn(face, x, y, w, hh, rng):
        if face == 'down':
            return ramp(cols, 0.2 + lift)
        if face == 'up':
            i = 1.45 + 2.0 * (cy + h / 2 - 1.5) / 6.5 + 0.5
            n = (y + (x * 5 + x // 2) % 4) % 4
            i += (0.5 if n == 0 else -0.5 if n == 2 else 0) if strands else 0
            if x in (0, w - 1) and w > 3:
                i += 0.5   # the light catches the shoulder line
            return ramp(cols, i + lift)
        i = 1.45 + 2.0 * (cy + h / 2 - (y + 0.5) * h / hh - 1.5) / 6.5
        n = (y + (x * 5 + x // 2) % 4) % 4   # tufts: a light root, a dark tip, staggered from column to column
        if strands:
            i += 0.5 if n == 0 else -0.5 if n == 3 else 0
        if y == 0:
            i += 1.0
        elif y == hh - 1 and hh > 2:
            i -= 0.5
        if x in (0, w - 1) and w > 3:
            i -= 0.5
        return ramp(cols, i + lift)
    return Material(cols[2], fn=fn)


def crystal(lo, hi, alpha):
    """A cut crystal: one lit edge, one dark edge, paler toward the tip; its glow has the same colours."""
    def col(face, x, y, w, h):
        t = 0.9 if face == 'up' else 0.35 if face == 'down' else 0.75 - 0.6 * y / max(1, h - 1)
        if face not in ('up', 'down') and w > 1:
            t += 0.25 if x == 0 else -0.2 if x == w - 1 else 0
        c = mix(lo, hi, max(0.0, min(1.0, t)))
        return (*c[:3], 245)
    return Material(lo, fn=lambda f, x, y, w, h, r: col(f, x, y, w, h),
                    glow_fn=lambda f, x, y, w, h: tuple(int(v) for v in col(f, x, y, w, h)[:3]) + (alpha,))


CRYS = crystal(hexc('76bccb'), hexc('cdf6fa'), 200)
CRYS_TIP = crystal(hexc('b4ecf3'), hexc('f0ffff'), 230)
CRYS_BASE = crystal(hexc('4d8a9d'), hexc('8fd0dc'), 150)
CLAW = Material(hexc('d8d2e4'), fn=lambda f, x, y, w, h, r: hexc('bdb4cd') if f == 'down' else hexc('e9e4f1') if f == 'up' else hexc('d0c9de'))
CLAW_TIP = Material(hexc('f4f1f8'), fn=lambda f, x, y, w, h, r: hexc('d6cfe2') if f == 'down' else hexc('f7f4fb'))
NOSE = Material(hexc('d58fb5'), fn=lambda f, x, y, w, h, r: hexc('eeb4d1') if f == 'up' or y == 0 else hexc('b9769d') if f == 'down' else hexc('d58fb5'))
NOSE_D = Material(hexc('8d5279'), fn=lambda f, x, y, w, h, r: hexc('8d5279'))
WHISK = Material(hexc('cfc6dc'), var=0, edge=0)
TOOTH = Material(hexc('eee8dc'), var=0, edge=0)
SOCKET = Material(hexc('17121f'), fn=lambda f, x, y, w, h, r: hexc('17121f'))
EYE = Material(hexc('d79cff'), fn=lambda f, x, y, w, h, r: hexc('d79cff') if y == 0 else hexc('a566dc'),
               glow_fn=lambda f, x, y, w, h: (215, 156, 255, 255) if y == 0 else (165, 102, 220, 255))
GLINT = Material(hexc('ffffff'), var=0, edge=0, glow=(255, 255, 255, 255))

m = Model('shardmole', bounds=(1.2, 1.0, 0.4))


def furry(bone, c, size, cols=FUR, lift=0.0, **kw):
    return bone.box(c, size, fur(c[1], size[1], cols, lift), **kw)


root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 4, 0))
# The torso, front to back: every stretch is a low wide cube crossed by a tall narrow one, so its section is round;
# broad at the shoulders, a saddle of a hump under the crystals, falling away to a narrow rump.
furry(body, (0, 4.2, -2.4), (9.2, 3.8, 4.4))                    # shoulders
furry(body, (0, 4.5, -2.2), (7.4, 6.2, 5.0))
furry(body, (0, 4.0, 1.5), (8.4, 3.6, 3.8))                     # flanks
furry(body, (0, 4.35, 1.3), (6.8, 5.8, 3.8))
furry(body, (0, 3.6, 4.0), (7.0, 3.0, 2.4))                     # rump, tier by tier
furry(body, (0, 4.0, 4.1), (5.6, 4.6, 2.4))
furry(body, (0, 3.75, 5.65), (4.4, 2.8, 1.3))
furry(body, (0, 7.65, 0.2), (5.8, 0.9, 6.6), lift=0.1)          # the hump
furry(body, (0, 8.2, -0.6), (3.8, 0.6, 4.0), lift=0.1)
furry(body, (0, 1.45, 0.2), (6.0, 1.1, 7.6), SKIN, lift=-0.4)   # belly
furry(body, (0, 4.55, -4.95), (6.7, 4.4, 1.2))                    # neck ruff
for sx in (1, -1):                                              # fur that stands off the elbow, the flank and the rump
    body.box((sx * 4.35, 2.4, -0.4), (0.5, 1.8, 1.8), fur(2.4, 1.8, lift=0.3), rotation=(0, 0, sx * 14))
    body.box((sx * 3.75, 2.6, 3.0), (0.5, 1.6, 1.6), fur(2.6, 1.6, lift=0.3), rotation=(0, 0, sx * 14))
    body.box((sx * 1.4, 5.7, 5.5), (1.4, 0.5, 1.8), fur(5.7, 0.5, lift=0.3), rotation=(-28, 0, 0))

# ---- crystals: a cluster grown through the back, each a shaft with a paler tip and a darker root
cr = m.bone('crystals', body, pivot=(0, 7.4, 0.5))
CR = [  # x, z, height, width, rx, rz
    (0.0, -0.6, 5.6, 1.8, -8, 0), (2.1, 1.6, 4.4, 1.6, 6, -20), (-2.2, 2.0, 4.0, 1.5, 10, 18), (0.6, 4.0, 3.2, 1.4, 22, -8),
    (-1.4, -2.6, 3.4, 1.4, -18, 14), (2.4, -1.8, 2.6, 1.2, -10, -26), (-2.1, 4.0, 2.2, 1.1, 24, 22)]
for i, (x, z, h, w, rx, rz) in enumerate(CR):
    c = m.bone(f'crystal_{i}', cr, pivot=(x, 7.4, z), rotation=(rx, 0, rz))
    low = 0.9 if i == 6 else 0.4 if i in (3, 5) else 0.0        # the outer roots reach down into the fur
    c.box((x, 7.4 + 0.4 - low / 2, z), (w + 0.6, 0.8 + low, w + 0.6), CRYS_BASE)
    c.box((x, 7.4 + h * 0.4, z), (w, h * 0.8, w), CRYS)
    c.box((x, 7.4 + h * 0.8 + h * 0.1, z), (w * 0.6, h * 0.2 + 0.4, w * 0.6), CRYS_TIP)
cr.box((1.2, 7.9, 2.8), (0.8, 1.1, 0.8), CRYS)                  # a few buds between them
cr.box((-0.9, 8.1, 1.1), (0.7, 0.9, 0.7), CRYS)
cr.box((0.9, 8.3, -2.8), (0.7, 0.9, 0.7), CRYS)

# ---- head: a wedge of a skull with full cheeks, ears, eyes under a brow; a snout that tapers to a pink nose star,
# whiskers; a lower jaw with teeth
head = m.bone('head', body, pivot=(0, 4.6, -4.4))
furry(head, (0, 3.85, -6.3), (6.0, 2.2, 3.6))
furry(head, (0, 4.8, -6.1), (5.0, 4.4, 3.4))
furry(head, (0, 6.95, -5.7), (3.2, 0.5, 2.2), lift=0.1)          # crown
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    furry(head, (sx * 2.85, 3.7, -6.0), (1.4, 2.4, 2.6), lift=0.2)   # cheek
    head.box((sx * 3.45, 3.2, -5.0), (0.5, 1.8, 1.4), fur(3.2, 1.8, lift=0.6), rotation=(0, sx * 24, sx * 10))  # its tuft
    e = m.bone(f'ear_{s}', head, pivot=(sx * 2.5, 6.2, -4.9), rotation=(0, 0, -sx * 18))
    e.box((sx * 2.8, 6.6, -4.9), (1.4, 1.2, 0.7), fur(6.6, 1.2, SKIN, -0.6))
    e.box((sx * 2.85, 6.5, -5.3), (0.8, 0.7, 0.2), NOSE_D)       # the ear's inside
    # the eye sits on the corner of the skull, so it is seen from the front and the side
    head.box((sx * 2.25, 5.4, -7.5), (1.4, 1.4, 1.3), SOCKET)
    lid = m.bone(f'eye_{s}', head, pivot=(sx * 2.25, 5.35, -7.8))
    lid.box((sx * 2.45, 5.35, -7.75), (1.25, 0.95, 1.25), EYE)
    lid.box((sx * 2.15, 5.6, -8.4), (0.38, 0.38, 0.1), GLINT)
    head.box((sx * 2.25, 6.2, -7.75), (2.0, 0.5, 1.8), fur(6.4, 0.5, lift=0.4), rotation=(0, 0, -sx * 4))  # brow
snout = m.bone('snout', head, pivot=(0, 3.8, -8.0))
furry(snout, (0, 4.0, -8.7), (3.8, 2.6, 1.6), SKIN, lift=-0.6)
furry(snout, (0, 3.85, -9.7), (3.0, 2.1, 1.6), SKIN)
furry(snout, (0, 5.0, -8.95), (2.0, 0.5, 2.2), lift=0.5)          # a stripe of fur down the bridge
snout.box((0, 3.7, -10.75), (1.9, 1.5, 0.7), NOSE)               # the nose star: a pad, its nostrils and six rays
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    snout.box((sx * 0.45, 3.65, -11.12), (0.4, 0.5, 0.1), NOSE_D)
    for ang, ln in ((58, 1.0), (4, 1.2), (-50, 0.9)):
        snout.box((sx * (0.85 + ln / 2), 3.7, -10.7), (ln, 0.55, 0.4), NOSE, rotation=(0, sx * 14, sx * ang), pivot=(0, 3.7, -10.7))
    w = m.bone(f'whisker_{s}', snout, pivot=(sx * 1.7, 3.3, -9.8), rotation=(0, -sx * 20, -sx * 8))
    w.box((sx * 2.9, 3.4, -9.6), (2.8, 0.2, 0.2), WHISK)
    w.box((sx * 2.6, 3.0, -9.3), (2.4, 0.2, 0.2), WHISK, rotation=(0, 0, -sx * 12))
    w.box((sx * 2.5, 3.8, -9.2), (2.0, 0.2, 0.2), WHISK, rotation=(0, 0, sx * 12))
jaw = m.bone('jaw', head, pivot=(0, 2.8, -7.2))
furry(jaw, (0, 2.4, -7.6), (3.6, 0.9, 2.2), SKIN, lift=-0.8)
furry(jaw, (0, 2.45, -9.1), (2.4, 0.7, 1.6), SKIN, lift=-0.4)
jaw.box((0, 2.95, -9.7), (1.0, 0.5, 0.3), TOOTH)

# ---- limbs: heavy arms ending in spades of five claws, short hind legs with toes, a two-bone tail
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    a = m.bone(f'arm_{s}', body, pivot=(sx * 3.8, 3.4, -3.4))
    furry(a, (sx * 4.3, 3.4, -3.35), (2.0, 2.6, 3.0), lift=0.2)   # the digger's shoulder
    furry(a, (sx * 4.6, 2.0, -3.65), (2.2, 2.0, 2.2))
    c = m.bone(f'claw_{s}', a, pivot=(sx * 4.8, 1.4, -3.8), rotation=(0, -sx * 18, 0))
    furry(c, (sx * 4.9, 1.45, -3.5), (2.8, 0.8, 1.6), lift=0.6)   # fur cuff
    furry(c, (sx * 5.1, 0.65, -4.4), (4.2, 1.1, 2.4), SKIN, lift=0.6)   # the spade palm
    furry(c, (sx * 5.1, 0.6, -5.8), (3.4, 0.8, 0.8), SKIN, lift=1.0)    # knuckles
    for k, (ln, out) in enumerate(((1.5, 24), (2.1, 11), (2.4, 0), (2.1, -11), (1.4, -24))):   # claws, inside to out
        x = sx * (5.1 + (k - 2) * 0.86)
        z = -5.7 + (0.5 if k in (0, 4) else 0.0)
        kw = dict(rotation=(0, sx * out, 0), pivot=(x, 0.5, z))
        c.box((x, 0.5, z - ln * 0.35), (0.64, 0.7, ln * 0.7), CLAW, **kw)
        c.box((x, 0.36, z - ln * 0.85), (0.44, 0.42, ln * 0.5), CLAW_TIP, **kw)
    h = m.bone(f'hind_{s}', body, pivot=(sx * 3.2, 3.2, 3.8))
    furry(h, (sx * 3.4, 2.9, 3.7), (2.0, 2.2, 2.8), lift=0.2)
    furry(h, (sx * 3.7, 1.7, 4.2), (1.7, 1.5, 1.9))
    f = m.bone(f'foot_{s}', h, pivot=(sx * 3.8, 1.3, 4.4))
    furry(f, (sx * 3.9, 0.5, 4.2), (2.0, 1.0, 2.8), SKIN, lift=0.4)
    for k in (-1, 0, 1):
        x = sx * 3.9 + k * 0.7
        f.box((x, 0.3, 2.5 + 0.2 * abs(k)), (0.5, 0.5, 1.2), CLAW, rotation=(0, -k * 12, 0))
t = m.bone('tail', body, pivot=(0, 4.4, 5.8))
furry(t, (0, 4.1, 6.65), (2.0, 1.8, 1.4), SKIN, lift=-1.0)
furry(t, (0, 4.2, 7.7), (1.4, 1.3, 1.6), SKIN)
tt = m.bone('tail_tip', t, pivot=(0, 4.1, 8.2))
furry(tt, (0, 4.05, 9.0), (1.0, 0.9, 1.6), SKIN, lift=0.3)
furry(tt, (0, 4.0, 10.1), (0.6, 0.6, 0.9), SKIN, lift=0.8)

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))

# Start the clip file afresh (shardmole_anims.py writes every clip over this), so no clip of the old rig lingers.
_anim = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'endoverhaul', 'animations', 'shardmole.animation.json')
if os.path.exists(_anim):
    os.remove(_anim)
m.write()
