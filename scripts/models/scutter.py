"""The Scutter (new prey, 2026-12-17; model upgrade 2026-12-18): a small plated forager of the End Wastes, an isopod
the colour of End Stone with a dark violet underside, six jointed legs and two long jointed antennae.

Its back is seven overlapping tergites, each a bone with its own violet sternite and side flanges, chained from the
middle one (plate_3) toward the head and toward the tail and hinged on the back's top edge, so the chain rolls up into
a closed ball (curl_in) with the plates still overlapping. The head (cephalon) carries compound eyes
(eye_left, eye_right: bones of their own, so it can blink), mandibles and
two-jointed antennae (antenna_l > antenna_l_tip); the pleon at the back ends in a telson and two uropods. Each leg is a
femur and a shin (leg_<i>_<s> > shin_<i>_<s>, i = 0 front .. 2 back), carried on plates 1, 3 and 5, posed by IK so
the feet plant.

Clips are written by scutter_anims.py (run it after this script); this one writes the model and a rest clip, and keeps
every other clip in the file.
Run from the repo root: python3 scripts/models/scutter.py && python3 scripts/models/scutter_anims.py
"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc

m = Model('scutter', bounds=(1.2, 0.8, 0.3))

STONE = Material(hexc('d9d49c'), var=6, blot=6, edge=0.24, top=1.06, specks=((hexc('bdb47a'), 0.12), (hexc('ece7b8'), 0.05)))
STONE_B = Material(hexc('cfc991'), var=6, blot=6, edge=0.24, top=1.06, specks=((hexc('b5ad74'), 0.12),), seed=1)
RIDGE = Material(hexc('d2cb94'), var=8, edge=0.2, top=0.98, specks=((hexc('a77fd0'), 0.16),))  # amethyst flecks along the ridge
LIP = Material(hexc('8d76a6'), var=8, edge=0.1)  # an amethyst rim under each plate
FLANGE = Material(hexc('b9b17d'), var=9, edge=0.25, grad=(hexc('8a8258'), 'bottom', 0.5))
STONE_D = Material(hexc('a79f6c'), var=10, blot=6, edge=0.25, specks=((hexc('8e8758'), 0.12),))
BELLY = Material(hexc('6b4f86'), var=8, edge=0.2, stripes=(hexc('553d6e'), 2, 'v'))
BELLY_D = Material(hexc('4e3966'), var=7, edge=0.15)


def eye_px(face, x, y, w, h, *_):
    """A compound eye: a bright glint high at the front, lilac below it, deep violet along the bottom."""
    back = {'east': w - 1 - x, 'west': x, 'north': x if w < 2 else 0}.get(face, x)
    if face in ('up', 'down'):
        return hexc('8a5cc0')
    if y == h - 1 and h > 1:
        return hexc('9a68d2')
    return hexc('fff4ff') if y == 0 and back == 0 else hexc('dba8fb')


EYE = Material(hexc('e6b8ff'), fn=eye_px, glow_fn=eye_px)
LEG = Material(hexc('4a3a5c'), var=8, edge=0.2)
LEG_TIP = Material(hexc('35284a'), var=6, edge=0.15)
MANDIBLE = Material(hexc('3a2c45'), var=6, edge=0.1)

N = 7                 # tergites, plate_0 (front) .. plate_6 (back)
MID = 3
PL = 2.2              # plate spacing along z
TOP = 4.3             # the back's top edge (the hinge line)
WIDTH = [7.4, 8.3, 8.9, 9.2, 8.9, 8.3, 7.4]
LIFT = [0.25, 0.12, 0.05, 0.0, 0.05, 0.12, 0.25]   # the ends sit a little lower: a domed back
LEGS_ON = {0: 1, 1: 3, 2: 5}                     # leg index -> plate it hangs from


def zc(i):
    return (i - MID) * PL


root = m.bone('root', pivot=(0, 0, 0))
body = m.bone('body', root, pivot=(0, 3, 0))


def plate(b, i):
    """One tergite: a domed stone plate (cap and ridge on top, a darker overlapping lip behind it), side flanges that
    hang down over the legs, and a violet sternite underneath."""
    z, w, top = zc(i), WIDTH[i], TOP - LIFT[i]
    mat = STONE if i % 2 == 0 else STONE_B
    b.box((0, top - 1.0, z), (w, 1.6, 2.9), mat)                       # main plate (overlaps its neighbours)
    b.box((0, top + 0.25, z + 0.15), (w - 2.6, 0.7, 2.5), mat)         # domed cap
    b.box((0, top + 0.65, z + 0.9), (w - 4.2, 0.25, 0.8), RIDGE)       # pale ridge along the back edge
    b.box((0, top - 0.2, z + 1.35), (w - 0.8, 0.6, 0.35), LIP)         # dark lip where the next plate tucks under
    for sx in (1, -1):
        b.box((sx * (w / 2 - 0.45), top - 2.3, z + 0.1), (0.9, 1.4, 2.6), FLANGE)  # epimeron
    b.box((0, top - 2.6, z), (w - 2.4, 1.3, 2.3), BELLY)                # sternite


plates = {}
plates[MID] = m.bone(f'plate_{MID}', body, pivot=(0, TOP, 0))
plate(plates[MID], MID)
for i in range(MID - 1, -1, -1):   # front chain: each hinges on its back edge's top
    plates[i] = m.bone(f'plate_{i}', plates[i + 1], pivot=(0, TOP, zc(i) + PL / 2))
    plate(plates[i], i)
for i in range(MID + 1, N):         # back chain: each hinges on its front edge's top
    plates[i] = m.bone(f'plate_{i}', plates[i - 1], pivot=(0, TOP, zc(i) - PL / 2))
    plate(plates[i], i)

Y = lambda y: y + TOP - 5.4   # head and tail parts were laid out for a back at 5.4
# ---- head (cephalon): a broad shield, compound eyes, mandibles, two-jointed antennae
HZ = zc(0) - PL / 2   # -7.7
head = m.bone('head', plates[0], pivot=(0, TOP - 0.3, HZ))
head.box((0, Y(3.8), HZ - 1.3), (6.6, 2.2, 2.6), STONE_D)                  # shield
head.box((0, Y(5.0), HZ - 1.0), (4.6, 0.6, 2.0), STONE_D)                  # its crown
head.box((0, Y(4.2), HZ - 2.75), (7.2, 0.6, 0.5), LIP)                     # the shield's front rim
head.box((0, Y(2.6), HZ - 1.8), (4.0, 1.0, 2.0), BELLY_D)                  # mouth parts
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    e = m.bone('eye_left' if sx > 0 else 'eye_right', head, pivot=(sx * 3.1, Y(3.9), HZ - 1.6))  # squashed flat it is shut
    e.box((sx * 3.1, Y(4.0), HZ - 1.6), (0.8, 1.2, 1.4), EYE)              # compound eye on each side
    head.box((sx * 3.1, Y(4.75), HZ - 1.6), (1.0, 0.3, 1.6), STONE_D)      # brow over it
    md = m.bone(f'mandible_{s}', head, pivot=(sx * 1.0, Y(2.6), HZ - 2.6), rotation=(0, -sx * 12, 0))
    md.box((sx * 1.0, Y(2.5), HZ - 3.2), (0.8, 0.6, 1.3), MANDIBLE)
    a = m.bone(f'antenna_{s}', head, pivot=(sx * 2.0, Y(4.3), HZ - 2.6), rotation=(-22, -sx * 30, 0))
    a.box((sx * 2.0, Y(4.3), HZ - 4.4), (0.7, 0.7, 3.6), LEG)
    a.box((sx * 2.0, Y(4.3), HZ - 2.8), (1.0, 1.0, 0.8), STONE_D)          # its socket
    at = m.bone(f'antenna_{s}_tip', a, pivot=(sx * 2.0, Y(4.3), HZ - 6.2), rotation=(18, -sx * 8, 0))
    at.box((sx * 2.0, Y(4.3), HZ - 8.0), (0.5, 0.5, 3.6), LEG_TIP)

# ---- pleon (tail): a short plate, the telson, two uropods
TZ = zc(N - 1) + PL / 2   # 7.7
tail = m.bone('tail', plates[N - 1], pivot=(0, TOP - 0.3, TZ))
tail.box((0, Y(4.3), TZ + 0.9), (6.2, 1.5, 2.0), STONE)
tail.box((0, Y(5.1), TZ + 0.8), (3.8, 0.5, 1.6), RIDGE)
tail.box((0, Y(3.4), TZ + 0.8), (4.4, 1.0, 1.6), BELLY)
tail.box((0, Y(4.1), TZ + 2.4), (3.4, 1.0, 1.4), STONE_D)                  # telson
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    u = m.bone(f'uropod_{s}', tail, pivot=(sx * 1.7, Y(3.8), TZ + 1.8), rotation=(-8, sx * 22, 0))
    u.box((sx * 1.7, Y(3.8), TZ + 3.0), (0.7, 0.6, 2.4), LEG)

# ---- legs: femur out from under the flange, shin down to the ground
for sx in (1, -1):
    s = 'l' if sx > 0 else 'r'
    for i, pi in LEGS_ON.items():
        z = zc(pi) + (i - 1) * 0.5     # front legs a little forward, back legs a little back
        lg = m.bone(f'leg_{i}_{s}', plates[pi], pivot=(sx * 3.0, 1.7, z))
        lg.box((sx * 4.0, 1.7, z), (2.4, 0.8, 0.8), LEG)
        sh = m.bone(f'shin_{i}_{s}', lg, pivot=(sx * 4.9, 1.7, z))
        sh.box((sx * 5.05, 0.9, z), (0.6, 1.8, 0.6), LEG)
        sh.box((sx * 5.05, 0.25, z), (0.5, 0.5, 0.5), LEG_TIP)
        sh.box((sx * 5.2, 0.15, z - 0.4), (0.7, 0.3, 0.6), LEG_TIP)    # a gripping toe

a = m.anim('idle', 2.0)
a.rot('body', (0, (0, 0, 0)), (2.0, (0, 0, 0)))

m.write()
