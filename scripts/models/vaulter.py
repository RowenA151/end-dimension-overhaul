"""T12: the Vaulter (the Looper, docs/19 option F): a fat chorus-husk inchworm about four blocks long. Nine husk
segments in two alternating pale chorus violets, thickest in the middle; stubby dark prolegs under the first two and the
last two; a blunt front with one short violet seam and no face; a broad pale plate on the middle segment where the rider
sits; an end-rod nub on every segment but the plate and the head, dark at rest.

The nubs are the charge meter: vaulter_nubs_<k>.png (k = 0..7) are emissive layers with the first k nubs lit, tail to
head; the renderer picks one from the synced charge. The seam glows faintly on every layer.

Usage: python3 scripts/models/vaulter.py   (writes geo, animation, textures/entity/vaulter*.png, textures/item/husk_segment.png)
Bones: root > seg_mid (the plate) > seg_f1 > seg_f2 > seg_f3 > head (front, toward -z) and seg_mid > seg_b1 > seg_b2 >
seg_b3 > tail (back). +X rotation pitches a front bone nose-down; a back bone droops its far end on -X.
"""
import sys, os, math, random
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
from mobgen import Model, Material, hexc, mix, ASSETS

SEG = 7            # segment length, model pixels
CENTRE_Y = 6       # the body's centre line
# tail (index 0, +z) .. head (index 8, -z): widths and heights, thickest in the middle
WIDTHS = [9, 10, 12, 13, 14, 13, 12, 11, 10]
HEIGHTS = [7, 8, 9, 10, 10, 10, 9, 8, 8]
NAMES = ['tail', 'seg_b3', 'seg_b2', 'seg_b1', 'seg_mid', 'seg_f1', 'seg_f2', 'seg_f3', 'head']
NUB_SEGMENTS = [0, 1, 2, 3, 5, 6, 7]  # lit tail to head
LEGS = [0, 1, 7, 8]
ARCH = 22.5        # degrees per link at full charge: four links bend 90 degrees, ends on the ground
ARCH_RISE = 21     # pixels the plate rises at full charge (7 * (sin 22.5 + sin 45 + sin 67.5 + sin 90)); Vaulter's rider seat follows

HUSK_A, HUSK_B = hexc('a585b3'), hexc('8d6c9e')
UNDER = hexc('5c4469')
BAND = hexc('6e507e')
PLATE = hexc('e0d0e4')
LEG = hexc('2b1f35')
NUB_DARK = hexc('3e3546')
SEAM = hexc('b06ee8')
NUB_LIT = (252, 248, 255, 255)
SEAM_GLOW = (176, 110, 232, 200)


def z_of(i):
    return (4 - i) * SEG


def build():
    m = Model('vaulter', bounds=(5, 4, 1))
    rng = random.Random('vaulter')

    def husk(base, seed):
        def fn(face, x, y, w, h, r):
            if face == 'down':
                return (*[c + r.uniform(-5, 5) for c in UNDER[:3]], 255)
            # growth rings across the segment and a darker rim where segments meet
            if face in ('east', 'west') and (x == 0 or x == w - 1):
                return (*[c + r.uniform(-4, 4) for c in BAND[:3]], 255)
            if face in ('up', 'east', 'west') and y >= h - 2 and face != 'up':
                return (*[c * 0.82 + r.uniform(-4, 4) for c in base[:3]], 255)
            return None
        return Material(base, var=9, blot=10, edge=0.18, top=1.1, bottom=0.7, specks=[(hexc('c9a9d4'), 0.04)], fn=fn, seed=seed)

    plate = Material(PLATE, var=6, edge=0.25, top=1.05, specks=[(hexc('c4adc9'), 0.08)])
    leg = Material(LEG, var=5, edge=0.2)
    nub = Material(NUB_DARK, var=4, edge=0.15, top=1.15)
    seam = Material(SEAM, var=6, edge=0)

    root = m.bone('root')
    bones = {}
    mid = m.bone('seg_mid', root, pivot=(0, CENTRE_Y, 0))
    bones[4] = mid
    parent = mid
    for i in range(5, 9):  # front chain
        jz = z_of(i) + SEG / 2
        parent = m.bone(NAMES[i], parent, pivot=(0, CENTRE_Y, jz))
        bones[i] = parent
    parent = mid
    for i in range(3, -1, -1):  # back chain
        jz = z_of(i) - SEG / 2
        parent = m.bone(NAMES[i], parent, pivot=(0, CENTRE_Y, jz))
        bones[i] = parent

    nub_cubes = []
    seam_cubes = []
    for i in range(9):
        b, w, h, z = bones[i], WIDTHS[i], HEIGHTS[i], z_of(i)
        length = SEG + (1 if i not in (0, 8) else 0)  # a little overlap hides the joints when bent
        b.box((0, 1 + h / 2, z), (w, h, length), husk(HUSK_A if i % 2 == 0 else HUSK_B, i))
        if i == 4:
            b.box((0, 1 + h + 0.5, z), (w - 2, 1, SEG + 1), plate)
            b.box((0, 1 + h + 0.25, z), (w + 1, 0.5, 3), plate)  # the plate's lip, a seat for the rider
        if i in NUB_SEGMENTS:
            nub_cubes.append(b.box((0, 1 + h + 1, z), (2, 2, 2), nub))
        if i in LEGS:
            lb = m.bone(f'leg_{NAMES[i]}', b, pivot=(0, 2, z))
            for sx in (-1, 1):
                lb.box((sx * (w / 2 - 2), 1, z), (2.5, 2, 3), leg)
        if i == 8:
            # the blunt front: a rounded cap and one short violet seam, no face
            b.box((0, 1 + h / 2, z - SEG / 2 - 0.75), (w - 2, h - 2, 1.5), husk(HUSK_A, 99))
            seam_cubes.append(b.box((0, 1 + h / 2 + 0.5, z - SEG / 2 - 1.55), (4, 1, 0.1), seam))
        if i == 0:
            b.box((0, 1 + h / 2, z + SEG / 2 + 0.5), (w - 3, h - 3, 1), husk(HUSK_A, 98))

    anims(m)
    img = m.write()
    tw, th = img.size

    # The charge meter: one emissive layer per number of lit nubs, all transparent but the lit nubs and the seam.
    for k in range(len(nub_cubes) + 1):
        layer = Image.new('RGBA', (tw, th), (0, 0, 0, 0))
        px = layer.load()

        def paint(c, col, faces=None):
            for face, (x0, y0, w, h) in m._face_rects(c).items():
                if face == 'down' or (faces and face not in faces):
                    continue
                for yy in range(h):
                    for xx in range(w):
                        px[x0 + xx, y0 + yy] = col
        for c in seam_cubes:
            paint(c, SEAM_GLOW)
        for c in nub_cubes[:k]:
            paint(c, NUB_LIT)
        layer.save(f'{ASSETS}/textures/entity/vaulter_nubs_{k}.png')
    print(f'vaulter: {len(nub_cubes) + 1} charge layers')


def anims(m):
    front = ['seg_f1', 'seg_f2', 'seg_f3', 'head']
    back = ['seg_b1', 'seg_b2', 'seg_b3', 'tail']
    links = front + back

    def arch(a, t, f):
        """The arch at fraction f of full charge, keyed at time t."""
        a.pos('seg_mid', (t, (0, ARCH_RISE * f, 0)))
        for b in front:
            a.rot(b, (t, (ARCH * f, 0, 0)))
        for b in back:
            a.rot(b, (t, (-ARCH * f, 0, 0)))

    # Idle: it breathes through its segments, the front end lifts and feels about now and then.
    a = m.anim('idle', 4.0)
    for k, b in enumerate(['seg_mid'] + links):
        a.wave(b, 'scale', (0.03, 0.05, 0.0), cycles=1, phase=k * 0.08, base=(1, 1, 1))
    a.rot('head', (0, (0, 0, 0)), (1.2, (0, 0, 0)), (1.6, (-14, 18, 0)), (2.3, (-10, -12, 0)), (2.8, (0, 0, 0)), (4.0, (0, 0, 0)))
    a.rot('seg_f3', (0, (0, 0, 0)), (1.2, (0, 0, 0)), (1.6, (-8, 6, 0)), (2.3, (-6, -4, 0)), (2.8, (0, 0, 0)), (4.0, (0, 0, 0)))
    a.wave('tail', 'rotation', (0, 6, 0), cycles=2)

    # Walk: the inchworm loop. The back end draws up behind a rising hump, then the front reaches out and the hump falls.
    L = 1.6
    a = m.anim('walk', L)
    n = 16
    for i in range(n + 1):
        t = L * i / n
        u = i / n
        hump = 0.5 - 0.5 * math.cos(2 * math.pi * u)
        reach = 0.5 - 0.5 * math.cos(2 * math.pi * (u - 0.18))
        a.pos('seg_mid', (t, (0, 8 * hump, 0)))
        for k, b in enumerate(back):
            a.rot(b, (t, (-15 * hump * (1.0 - 0.15 * k), 0, 0)))
        for k, b in enumerate(front):
            a.rot(b, (t, (15 * reach * (1.0 - 0.15 * k) - (6 if b == 'head' else 0) * (1 - reach), 0, 0)))
        a.pos('root', (t, (0, 0, 1.5 * math.sin(2 * math.pi * u))))
    for b in ('leg_tail', 'leg_seg_b3', 'leg_seg_f3', 'leg_head'):
        a.wave(b, 'rotation', (18, 0, 0), phase=0.25 if 'f3' in b or 'head' in b else 0.75)

    # Charge: the full arch, held. The renderer scales this pose by the synced charge every frame (it draws its back
    # end up toward its front as the nubs light), so the clip is a single pose, not a timeline.
    a = m.anim('charge', 0.1, loop='hold')
    arch(a, 0.0, 1.0)
    arch(a, 0.1, 1.0)
    a.scale('seg_mid', (0, (1.06, 0.95, 1.0)), (0.1, (1.06, 0.95, 1.0)))

    # Leap: snaps straight from the arch, stretched long, nose up.
    a = m.anim('leap', 0.6, loop='hold')
    arch(a, 0.0, 1.0)
    arch(a, 0.12, -0.15)
    arch(a, 0.3, 0.05)
    arch(a, 0.6, 0.0)
    a.rot('root', (0, (0, 0, 0)), (0.12, (-22, 0, 0)), (0.6, (-12, 0, 0)))
    for b in ['seg_mid'] + links:
        a.scale(b, (0, (1, 1, 1)), (0.12, (0.9, 0.9, 1.18)), (0.35, (0.97, 0.97, 1.05)), (0.6, (1, 1, 1)))

    # Glide down: flat and spread, ends curled up a little, a slow ripple along it like a falling leaf.
    a = m.anim('glide', 1.6)
    a.rot('root', (0, (6, 0, 0)), (1.6, (6, 0, 0)))
    for k, b in enumerate(front):
        a.wave(b, 'rotation', (5, 0, 0), phase=k * 0.15, base=(-6 if k == 3 else -2, 0, 0))
    for k, b in enumerate(back):
        a.wave(b, 'rotation', (5, 0, 0), phase=0.5 + k * 0.15, base=(6 if k == 3 else 2, 0, 0))
    for b in ['seg_mid'] + links:
        a.scale(b, (0, (1.12, 0.9, 1)), (1.6, (1.12, 0.9, 1)))
    a.wave('root', 'rotation', (0, 0, 4), base=(6, 0, 0))

    # Land: flat down, a squash that runs along it, then it settles.
    a = m.anim('land', 0.6, loop=False)
    a.pos('seg_mid', (0, (0, 0, 0)), (0.08, (0, -2, 0)), (0.3, (0, 1, 0)), (0.6, (0, 0, 0)))
    for k, b in enumerate(['seg_mid'] + links):
        d = 0.03 * (k % 4)
        a.scale(b, (0, (1, 1, 1)), (0.08 + d, (1.18, 0.75, 1.05)), (0.3 + d, (0.95, 1.06, 1)), (0.6, (1, 1, 1)))
    for b in front[2:] + back[2:]:
        sign = 1 if b in front else -1
        a.rot(b, (0, (0, 0, 0)), (0.1, (-10 * sign, 0, 0)), (0.35, (4 * sign, 0, 0)), (0.6, (0, 0, 0)))

    # Eat: the front end dips, the blunt end works at the berry.
    a = m.anim('eat', 1.2, loop=False)
    a.rot('seg_f2', (0, (0, 0, 0)), (0.2, (14, 0, 0)), (1.0, (14, 0, 0)), (1.2, (0, 0, 0)))
    a.rot('seg_f3', (0, (0, 0, 0)), (0.2, (16, 0, 0)), (1.0, (16, 0, 0)), (1.2, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (0.2, (20, 0, 0)), (1.0, (20, 0, 0)), (1.2, (0, 0, 0)))
    keys = [(0, (1, 1, 1))]
    for i in range(6):
        keys.append((0.25 + i * 0.13, (1.08, 0.9, 1.08) if i % 2 == 0 else (0.96, 1.04, 0.96)))
    keys.append((1.2, (1, 1, 1)))
    a.scale('head', *keys)

    # Refuse: stared at, it rears the front end back and turns it away.
    a = m.anim('refuse', 0.9, loop=False)
    a.rot('seg_f2', (0, (0, 0, 0)), (0.12, (-18, 0, 0)), (0.6, (-10, 25, 0)), (0.9, (0, 0, 0)))
    a.rot('seg_f3', (0, (0, 0, 0)), (0.12, (-16, 0, 0)), (0.6, (-8, 25, 0)), (0.9, (0, 0, 0)))
    a.rot('head', (0, (0, 0, 0)), (0.12, (-14, 0, 0)), (0.6, (-6, 20, 0)), (0.9, (0, 0, 0)))
    a.wave('seg_mid', 'scale', (0.04, -0.04, 0), cycles=3, base=(1, 1, 1))

    # Sit (tamed, told to stay): curled into a loose C, plate level, front end tucked toward the tail.
    a = m.anim('sit', 4.0)
    a.pos('seg_mid', (0, (0, -1, 0)), (4.0, (0, -1, 0)))
    for k, b in enumerate(front):
        a.rot(b, (0, (0, -24, 0)), (4.0, (0, -24, 0)))
    for k, b in enumerate(back):
        a.rot(b, (0, (0, -20, 0)), (4.0, (0, -20, 0)))
    a.wave('seg_mid', 'scale', (0.02, 0.04, 0), base=(1, 1, 1))
    a.wave('head', 'rotation', (4, 0, 0), base=(8, -24, 0), cycles=1)

    # Hurt: a flinch through the whole body.
    a = m.anim('hurt', 0.4, loop=False)
    for b in ['seg_mid'] + links:
        a.scale(b, (0, (1, 1, 1)), (0.08, (1.12, 0.85, 0.95)), (0.4, (1, 1, 1)))
    a.rot('head', (0, (0, 0, 0)), (0.08, (-15, 0, 0)), (0.4, (0, 0, 0)))

    # Death: it curls up tight and rolls onto its side.
    a = m.anim('death', 1.0, loop='hold')
    a.rot('root', (0, (0, 0, 0)), (0.6, (0, 0, 90)), (1.0, (0, 0, 90)))
    a.pos('root', (0, (0, 0, 0)), (0.6, (0, 5, 0)), (1.0, (0, 5, 0)))
    for b in front:
        a.rot(b, (0, (0, 0, 0)), (1.0, (28, 0, 0)))
    for b in back:
        a.rot(b, (0, (0, 0, 0)), (1.0, (-28, 0, 0)))


def husk_segment_item():
    """A curved husk plate with one dark end-rod nub on it, in the two chorus violets."""
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    r = random.Random('husk_segment')
    for y in range(16):
        for x in range(16):
            # an arched band: a ring segment centred below the image
            dx, dy = x - 7.5, y - 15.0
            d = math.hypot(dx * 0.9, dy)
            if 6.0 <= d <= 12.0 and y <= 13:
                t = (d - 6.0) / 6.0
                base = mix(HUSK_B, HUSK_A, 1 - abs(t - 0.45) * 1.6)
                if d > 11.2 or d < 6.8:
                    base = mix(base, BAND, 0.7)
                if abs(dx) > 6.5 and d > 10:
                    continue
                n = r.uniform(-8, 8)
                if (x + y) % 4 == 0 and 7.5 < d < 10.5:
                    n -= 10  # growth rings
                px[x, y] = tuple(max(0, min(255, int(c + n))) for c in base[:3]) + (255,)
    for (x, y) in ((7, 2), (8, 2), (7, 3), (8, 3)):
        px[x, y] = NUB_DARK
    px[7, 2] = hexc('5a5064')
    img.save(f'{ASSETS}/textures/item/husk_segment.png')
    print('husk_segment item texture')


if __name__ == '__main__':
    build()
    husk_segment_item()
