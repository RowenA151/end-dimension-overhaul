"""The Chorus Moth (new prey 2026-12-17, remodelled 2026-12-18 for the model upgrade): a pale, fuzzy moth of the Chorus
Grove. A thick furred thorax with a collar and a crest, a three-ringed abdomen ending in a tuft, a round furred head
with glowing compound eyes, palps and a coiled proboscis, and two feathered (bipectinate) antennae in two links each.
Four wings, each in an inner and an outer part so a beat can follow through to the tip: broad dusky-violet forewings
with a pale chorus-flower eye spot, a crossband and a ragged pale fringe, rosier rounded hindwings tucked under them.
Six legs in two links (femur, tibia) that stand on the perch and grip it.

The rest pose (this file) is the landed stance with the wings spread flat: the clips (chorus_moth_anims.py) fold them.
Run from the repo root, then the clips:
  python3 scripts/models/chorus_moth.py && python3 scripts/models/chorus_moth_anims.py
"""
import sys, os, math
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, ASSETS

D = 2  # texture pixels per model pixel: fine enough for fringes, rings and the feathered antennae
NONE = (0, 0, 0, 0)


def ragged(base, share, rim_only=False):
    """Fur or fringe: some pixels left out (cut out in game), so the edge reads soft instead of boxy."""
    def fn(f, x, y, w, h, rng):
        rim = x == 0 or y == 0 or x == w - 1 or y == h - 1
        if rim_only and not rim:
            return None
        if rng.random() < share:
            return NONE
        n = rng.uniform(-14, 14)
        return (base[0] + n, base[1] + n, base[2] + n, 255)
    return fn


def eye_spot(f, x, y, w, h, rng):
    """The forewing's outer part: a pale chorus-flower eye spot ringed in violet and outlined dark, a scalloped pale
    fringe and faint veins. Centred, so it reads the same whichever way the face is mapped."""
    if f not in ('up', 'down'):
        return None
    cx, cy = (w - 1) / 2 + 0.5, (h - 1) / 2
    d = math.hypot((x - cx) / (w / 2), (y - cy) / (h / 2))
    rim = x == 0 or y == 0 or x == w - 1 or y == h - 1
    pale = f == 'down'
    if rim:
        if rng.random() < 0.3:
            return NONE  # the ragged fringe
        return (226, 214, 238, 255) if (x + y) % 2 else (196, 178, 220, 255)
    if x == 1 or y == 1 or x == w - 2 or y == h - 2:
        return (64, 40, 92, 255) if not pale else (120, 96, 150, 255)  # the dark submarginal line
    if d < 0.2:
        return (244, 232, 255, 255)
    if d < 0.36:
        return (200, 150, 236, 255)
    if d < 0.48:
        return (52, 30, 76, 255)
    if (x * 3 + y) % 9 == 0:
        return (78, 52, 112, 255) if not pale else (150, 126, 176, 255)  # veins
    return None


def crossband(f, x, y, w, h, rng):
    """The forewing's inner part: furred at the base, a pale wavy crossband across the middle."""
    if f not in ('up', 'down'):
        return None
    if x < 2 and rng.random() < 0.7:
        return (210, 200, 226, 255)  # body fur running out onto the wing
    band = w * 0.62 + math.sin(y * 0.9) * 1.2
    if abs(x - band) < 1.0:
        return (214, 190, 238, 255)
    if abs(x - band) < 2.0:
        return (60, 38, 88, 255)
    return None


def hind_fn(f, x, y, w, h, rng):
    """Hindwing: rosier, darkening toward the outer edge, with a ragged pale fringe and a small dark spot."""
    if f not in ('up', 'down'):
        return None
    rim = x == 0 or y == 0 or x == w - 1 or y == h - 1
    if rim:
        return NONE if rng.random() < 0.3 else (224, 206, 236, 255)
    cx, cy = w * 0.5, h * 0.5
    if math.hypot(x - cx, y - cy) < 1.3:
        return (70, 40, 90, 255)
    return None


def feather(f, x, y, w, h, rng):
    """An antenna's pinnae: a comb of fine barbs either side of the shaft (every other row cut out)."""
    if f not in ('up', 'down'):
        return NONE
    mid = abs(x - (w - 1) / 2) < 0.6
    if mid:
        return (112, 92, 136, 255)
    if y % 2 == 1:
        return NONE
    edge = abs(x - (w - 1) / 2) / (w / 2)
    return mix((206, 192, 224, 255), (158, 140, 184, 255), edge) if rng.random() > 0.08 else NONE


FUZZ = Material(hexc('e7dff0'), var=16, blot=6, edge=0.15, specks=((hexc('c9b6dd'), 0.2),))
FUZZ_SHELL = Material(hexc('efe8f6'), edge=0, fn=ragged(hexc('efe8f6'), 0.55))
COLLAR = Material(hexc('f6f0fb'), var=10, edge=0.1, fn=ragged(hexc('f6f0fb'), 0.3, rim_only=True))
CREST = Material(hexc('b9a6d0'), var=12, edge=0.1, fn=ragged(hexc('b9a6d0'), 0.35, rim_only=True))
ABDO = Material(hexc('ddd2ea'), var=12, blot=6, edge=0.15, specks=((hexc('bfaed6'), 0.15),))
RING = Material(hexc('8f78aa'), var=8, edge=0.1)
TUFT = Material(hexc('cbbadf'), edge=0, fn=ragged(hexc('cbbadf'), 0.4))
# Compound eyes: a dark lower rim, violet facets and one bright glint at the top front corner (the glow follows them).
EYE_ROWS = ((214, 160, 250), (186, 122, 232), (92, 52, 134))


def eye_tone(f, x, y, w, h):
    if f == 'down':
        return EYE_ROWS[2], 0
    if f == 'up':
        return EYE_ROWS[0], 150
    front = (x == w - 1) if f == 'east' else x == 0 if f == 'west' else f == 'north' and True
    if y == 0 and front:
        return (255, 246, 255), 255
    k = min(2, y * 3 // h)
    return EYE_ROWS[k], (190, 130, 0)[k]


def eye_fn(f, x, y, w, h, rng):
    return (*eye_tone(f, x, y, w, h)[0], 255)


def eye_glow(f, x, y, w, h):
    c, a = eye_tone(f, x, y, w, h)
    return (*c, a) if a else None


def face_fn(f, x, y, w, h, rng):
    """The head's fur: a dusky mask down the middle of the face with a pale brow either side; dusk underneath."""
    if f != 'north':
        return None
    mid = abs(x - (w - 1) / 2)
    n = rng.uniform(-6, 6)
    if y == 0:
        c = (244, 238, 250)
    elif mid < 1.2:
        c = (128, 108, 154) if y < h - 1 else (104, 86, 130)
    elif y == h - 1:
        c = (178, 162, 200)
    else:
        c = (236, 228, 244) if y == 1 else (214, 202, 228)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


def ruff_fn(f, x, y, w, h, rng):
    """The ruff: long pale fur hanging in points, dusky at the roots."""
    if f in ('up', 'down'):
        return None
    if y == h - 1 and x % 2:
        return NONE
    c = mix((196, 180, 216), (250, 245, 253), (y + 0.5) / h)
    n = rng.uniform(-6, 6)
    return (c[0] + n, c[1] + n, c[2] + n, 255)


EYE = Material(hexc('e6b8ff'), fn=eye_fn, glow_fn=eye_glow)
FACE = Material(hexc('e7dff0'), var=10, blot=4, edge=0.12, bottom=0.72, fn=face_fn)
RUFF = Material(hexc('efe8f6'), var=8, edge=0.0, bottom=0.75, fn=ruff_fn)
DARK = Material(hexc('4a3a5c'), var=8, edge=0.2)
LEG = Material(hexc('6c5a80'), var=8, edge=0.15, stripes=(hexc('d8cce6'), 3, 'v'))
FEATHER = Material(hexc('9b8aae'), var=0, edge=0, fn=feather)
WING_IN = Material((88, 58, 126, 255), var=8, blot=10, edge=0.0, bottom=1.25, fn=crossband)
WING_OUT = Material((96, 62, 136, 255), var=8, blot=12, edge=0.0, bottom=1.25, fn=eye_spot)
APEX = Material((70, 44, 102, 255), var=8, edge=0.0, bottom=1.3, fn=lambda f, x, y, w, h, r: NONE if (x in (0, w - 1) or y in (0, h - 1)) and r.random() < 0.35 else ((222, 206, 240, 255) if (x in (0, w - 1) or y in (0, h - 1)) else None))
HIND = Material((140, 92, 164, 255), var=8, blot=8, edge=0.0, bottom=1.2, fn=hind_fn)
HIND_OUT = Material((122, 78, 148, 255), var=8, blot=8, edge=0.0, bottom=1.2, fn=hind_fn)

m = Model('chorus_moth', density=D, bounds=(1.6, 1.0, 0.3))
root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 3.6, -0.4))
body.box((0, 3.6, -0.4), (3.2, 3.0, 3.4), FUZZ)                  # the thorax
body.box((0, 3.6, -0.4), (3.2, 3.0, 3.4), FUZZ_SHELL, inflate=0.35)  # its fur, ragged
body.box((0, 5.25, -1.5), (3.4, 0.5, 1.4), COLLAR)               # the collar behind the head
body.box((0, 5.3, 0.4), (1.8, 0.6, 1.2), CREST)                  # the dorsal crest
body.box((0, 3.0, -2.05), (3.0, 1.9, 0.7), RUFF)                 # the ruff under its chin
body.box((0, 1.96, -0.3), (2.2, 0.5, 2.4), CREST)                 # darker fur between the legs
for sx in (1, -1):
    body.box((sx * 1.75, 3.7, -0.3), (0.5, 2.0, 2.3), COLLAR)    # rounded flanks, under the wings' roots

# The abdomen: three ringed segments in a chain (it pumps, curls and trails), ending in a tuft.
a1 = m.bone('abdomen_1', body, pivot=(0, 3.6, 1.2))
a1.box((0, 3.4, 2.2), (2.8, 2.6, 2.0), ABDO)
a1.box((0, 3.4, 3.1), (3.0, 2.8, 0.3), RING)
a2 = m.bone('abdomen_2', a1, pivot=(0, 3.3, 3.2))
a2.box((0, 3.2, 4.1), (2.3, 2.2, 1.9), ABDO)
a2.box((0, 3.2, 4.95), (2.5, 2.4, 0.3), RING)
a3 = m.bone('abdomen_3', a2, pivot=(0, 3.1, 5.0))
a3.box((0, 3.05, 5.8), (1.7, 1.6, 1.7), ABDO)
a3.box((0, 3.1, 6.9), (1.2, 1.0, 0.6), TUFT)

head = m.bone('head', body, pivot=(0, 3.9, -2.0))
head.box((0, 3.8, -2.8), (2.6, 2.4, 1.6), FACE)
head.box((0, 3.1, -3.7), (1.1, 0.8, 0.5), FUZZ)  # the muzzle, the palps either side
head.box((0, 4.75, -3.55), (1.6, 0.6, 0.4), COLLAR)  # the tuft between the antennae
for sx in (1, -1):
    head.box((sx * 1.35, 3.85, -3.0), (0.8, 1.3, 1.3), EYE)
    head.box((sx * 0.8, 2.95, -3.75), (0.45, 1.0, 0.5), CREST)  # palps
# The proboscis: coiled under the head at rest, it unrolls to sip from the flower.
pr = m.bone('proboscis', head, pivot=(0, 2.9, -3.4), rotation=(100, 0, 0))
pr.box((0, 2.9, -4.1), (0.3, 0.3, 1.4), DARK)
pt = m.bone('proboscis_tip', pr, pivot=(0, 2.9, -4.8), rotation=(140, 0, 0))
pt.box((0, 2.9, -5.4), (0.25, 0.25, 1.2), DARK)

for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    # Feathered antennae, two links, swept up, forward and out.
    an = m.bone(f'antenna_{s}', head, pivot=(sx * 0.6, 4.9, -3.3), rotation=(-42, -sx * 24, 0))
    an.box((sx * 0.6, 4.9, -4.5), (0.3, 0.3, 2.4), DARK)
    an.box((sx * 0.6, 4.9, -4.6), (1.7, 0.1, 2.2), FEATHER)
    at = m.bone(f'antenna_{s}_tip', an, pivot=(sx * 0.6, 4.9, -5.7), rotation=(18, 0, 0))
    at.box((sx * 0.6, 4.9, -6.7), (0.25, 0.25, 2.0), DARK)
    at.box((sx * 0.6, 4.9, -6.6), (1.1, 0.1, 1.8), FEATHER)

    # Forewing: an inner part with the crossband, an outer part with the eye spot and a pointed apex.
    fw = m.bone(f'wing_f_{s}', body, pivot=(sx * 1.3, 4.9, -1.4))
    fw.box((sx * 3.8, 4.9, -0.5), (5.0, 0.2, 3.0), WING_IN)
    ft = m.bone(f'wing_f_{s}_tip', fw, pivot=(sx * 6.3, 4.9, -1.0))
    ft.box((sx * 8.55, 4.9, -0.2), (4.5, 0.2, 4.4), WING_OUT)
    ft.box((sx * 11.5, 4.9, -1.3), (1.6, 0.2, 2.6), APEX, rotation=(0, -sx * 14, 0))
    # Hindwing: rounded, rosier, under the forewing.
    hw = m.bone(f'wing_h_{s}', body, pivot=(sx * 1.2, 4.7, 0.4))
    hw.box((sx * 3.4, 4.7, 2.4), (4.4, 0.2, 4.8), HIND)
    ht = m.bone(f'wing_h_{s}_tip', hw, pivot=(sx * 5.6, 4.7, 1.6))
    ht.box((sx * 6.9, 4.7, 2.4), (2.6, 0.2, 3.6), HIND_OUT)

    # Six legs: femur out and a little up from the thorax's underside, tibia down to the perch.
    for i, (z, yaw) in enumerate(((-1.5, 28), (-0.5, 0), (0.6, -30))):
        lg = m.bone(f'leg_{i}_{s}', body, pivot=(sx * 0.9, 2.5, z), rotation=(0, sx * yaw, -sx * 7))
        lg.box((sx * 1.85, 2.5, z), (1.9, 0.4, 0.4), LEG)
        ft_ = m.bone(f'leg_{i}_{s}_foot', lg, pivot=(sx * 2.7, 2.5, z), rotation=(0, 0, -sx * 14))
        ft_.box((sx * 2.7, 1.1, z), (0.35, 2.8, 0.35), LEG)

# A fresh animation file: every clip comes from chorus_moth_anims.py.
apath = f'{ASSETS}/animations/chorus_moth.animation.json'
if os.path.exists(apath):
    os.remove(apath)
m.write()
