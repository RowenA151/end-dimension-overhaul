"""T12: the Vaulter (the Looper, docs/19 option F): a fat chorus-husk inchworm about four blocks long. Nine husk
segments in two alternating pale chorus violets, thickest in the middle, each a barrel under a lapped back plate with a pale
rib and a side ridge; dark gripping feet under the first two and the last two; a blunt husk-hooded head with a dark face, two
slit eyes, mandibles and two short feelers; a tapered tail with a pale spike and two claspers; a broad pale plate on the
middle segment where the rider sits; an end-rod nub on every segment but the plate and the head, dark at rest.

The nubs are the charge meter: vaulter_nubs_<k>.png (k = 0..7) are emissive layers with the first k nubs lit, tail to
head; the renderer picks one from the synced charge. The eyes glow faintly on every layer.
vaulter_saddle.png (scripts/t17-mount-textures.py) paints the middle segment's plate and girth: HuskModel pins those boxes.

Usage: python3 scripts/models/vaulter.py && python3 scripts/models/vaulter_anims.py
(writes geo, first clips, textures/entity/vaulter*.png but the saddle, textures/item/husk_segment.png)
Bones: root > seg_mid (the plate) > seg_f1 > seg_f2 > seg_f3 > head (front, toward -z) and seg_mid > seg_b1 > seg_b2 >
seg_b3 > tail (back); leg_<segment> > foot_<segment>_l/r; head > lid_, mandible_, feeler_l/r > feeler_l/r_tip; tail >
clasper_l/r. +X rotation pitches a front bone nose-down; a back bone droops its far end on -X.
"""
import sys, os, math, random
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
from mobgen import Model, Material, hexc, mix, where, ASSETS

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
EYE_GLOW = (150, 88, 212, 190)
RAMP = [hexc(c) for c in ('3a2847', '4f3860', '6a4d7a', '856596', '9d7dac', 'b698c2', 'cfb7d8', 'e6d8ea')]


def z_of(i):
    return (4 - i) * SEG


class HuskModel(Model):
    """Keeps the texture boxes other layers read (the saddle overlay: the middle segment's girth and plate; the nubs) where
    they have always been, and packs everything else into the free space of the same 128x128 sheet. Cubes of one size
    with the same tag (the feet, the bellies, a left and right pair) share one box."""
    SHEET = 128

    def _pack(self):
        used = [[False] * self.SHEET for _ in range(self.SHEET)]

        def take(x, y, w, h):
            for yy in range(y, y + h):
                for xx in range(x, x + w):
                    used[yy][xx] = True
        free, shared = [], {}
        for b in self.bones:
            for c in b.cubes:
                w, h, d = self._sizes(c)
                tag = (getattr(c, 'tag', None), w, h, d)
                if tag[0] and tag in shared:
                    shared[tag].append(c)
                    continue
                shared[tag] = [c]
                if getattr(c, 'pin', None):
                    c.uv, area = c.pin
                    take(*area)
                else:
                    free.append((c, 2 * d + 2 * w, d + h))
        for c, w, h in sorted(free, key=lambda b: (-b[2], -b[1])):
            c.uv = next((x, y) for y in range(self.SHEET - h + 1) for x in range(self.SHEET - w + 1)
                        if not any(any(used[yy][x:x + w]) for yy in range(y, y + h)))
            take(*c.uv, w, h)
        for cubes in shared.values():
            for c in cubes[1:] if getattr(cubes[0], 'tag', None) else ():
                c.uv = cubes[0].uv
        return self.SHEET, self.SHEET

    def _face_rects(self, c):
        rects = super()._face_rects(c)
        rects.update(getattr(c, 'face_uv', {}))
        return rects


def tag(cube, name):
    cube.tag = name
    return cube


def tones(t):
    """The husk ramp at t (0 darkest .. 1 palest), in seven flat steps as a painted vanilla texture has."""
    return RAMP[max(0, min(len(RAMP) - 1, int(round(t * (len(RAMP) - 1)))))]


def husk(y0, y1, base, out, seed, rim=0.0, lit=0.0):
    """Painted husk for a cube from height y0 to y1 on the body: light on the back, dark under the belly, a pale lip on
    the edge that lies over the next segment (out: -1 the front edge, 1 the back edge, 0 both), a shadow where it tucks
    under its other neighbour, a growth ring, and a few sparse pores. rim and lit push the lip and the whole."""
    def fn(face, x, y, w, h, r):
        _, up, back = where(face, x, y, w, h)
        yy = y0 + (y1 - y0) * up
        t = base + lit + 0.30 * min(1.0, max(0.0, (yy - 1) / 9.0)) - 0.06
        if face == 'up':
            t += 0.10
            side = x == 0 or x == w - 1
            t -= 0.10 if side and w > 4 else 0
        elif face == 'down':
            t -= 0.30
        if face in ('east', 'west', 'up'):
            n = w if face != 'up' else h
            k = min(n - 1, int(back * n))
            lip, tuck = (k == 0, k >= n - 2) if out < 0 else (k == n - 1, k <= 1) if out > 0 else (k in (0, n - 1), False)
            if n > 3:
                t += (0.17 + rim) if lip else -0.17 if tuck else 0
                ring = 3 if out <= 0 else n - 4
                t -= 0.08 if k == ring and n > 5 else 0
        if face in ('east', 'west') and h > 2:
            t += 0.08 if y == 0 else -0.10 if y == h - 1 else 0
        if face in ('north', 'south'):
            t -= 0.06
            t -= 0.08 if x in (0, w - 1) and w > 3 else 0
        if r.random() < 0.035:
            t -= 0.12
        elif r.random() < 0.035:
            t += 0.08
        return tones(t)
    return Material(HUSK_A, fn=fn, seed=seed)


def flat(cols, seed=0):
    """A small part from a short list of colours: cols = (top, side, under[, front])."""
    top, side, under = cols[:3]
    front = cols[3] if len(cols) > 3 else side

    def fn(face, x, y, w, h, r):
        if face == 'up':
            return mix(top, side, 0.45) if (x in (0, w - 1)) and w > 2 else top
        if face == 'down':
            return under
        c = front if face == 'north' else side
        if h > 1:
            c = mix(c, top, 0.45) if y == 0 else mix(c, under, 0.55) if y == h - 1 else c
        return c
    return Material(top, fn=fn, seed=seed)


def build():
    m = HuskModel('vaulter', bounds=(5, 4, 1))
    # the segments' paint base, alternating as the two husk violets always did
    tone = lambda i: 0.46 if i % 2 == 0 else 0.36

    plate_mat = Material(PLATE, fn=lambda f, x, y, w, h, r: (
        hexc('a78fb2') if f == 'down' else
        hexc('cbb6d2') if f != 'up' and y == h - 1 else
        hexc('f4ecf6') if f == 'up' and (x in (0, w - 1) or y in (0, h - 1)) else
        hexc('d3bfd9') if f == 'up' and (y in (2, h - 3) and 1 < x < w - 2) else   # two worn rings
        hexc('cdb8d4') if r.random() < 0.05 else PLATE))
    nub = flat((hexc('6a5f74'), NUB_DARK, hexc('241d2b')))
    skin = flat((hexc('55416a'), hexc('40304f'), hexc('241a2e')))          # prolegs, mouthparts
    pad = flat((hexc('4a385c'), hexc('35273f'), hexc('1e1626'), hexc('6b5680')))
    claw = flat((hexc('cdb8d4'), hexc('a78fb2'), hexc('6e507e')))
    horn = flat((hexc('e0d0e4'), hexc('c4adc9'), hexc('8d6c9e')))

    def mask_fn(face, x, y, w, h, r):
        c = hexc('33253f')
        if face == 'north':
            if y == 0:
                c = hexc('1e1526')                              # the brow's shadow
            elif abs(x + 0.5 - w / 2) < 1 and y < h - 1:
                c = hexc('4d3b5e')                              # the ridge between the eyes
            elif y == h - 1:
                c = hexc('160f1d')                              # the mouth
            elif x in (0, w - 1):
                c = hexc('281d32')
        elif face == 'up':
            c = hexc('4d3b5e')
        elif face == 'down':
            c = hexc('160f1d')
        return c
    mask = Material(LEG, fn=mask_fn)

    def eye_fn(face, x, y, w, h, r):
        if face == 'north' or face in ('east', 'west'):
            outer = (x == 0) if face == 'north' else True
            return hexc('f3e6ff') if y == 0 and (x == w // 2) else hexc('b06ee8') if y == 0 else hexc('7a44b0')
        return hexc('5a3486')
    eye = Material(SEAM, fn=eye_fn)
    lid = flat((hexc('8d6c9e'), hexc('6e507e'), hexc('4a3358')))

    root = m.bone('root')
    bones = {}
    mid = m.bone('seg_mid', root, pivot=(0, CENTRE_Y, 0))
    bones[4] = mid
    parent = mid
    for i in range(5, 9):  # front chain
        parent = bones[i] = m.bone(NAMES[i], parent, pivot=(0, CENTRE_Y, z_of(i) + SEG / 2))
    parent = mid
    for i in range(3, -1, -1):  # back chain
        parent = bones[i] = m.bone(NAMES[i], parent, pivot=(0, CENTRE_Y, z_of(i) - SEG / 2))

    nub_cubes = []
    for i in range(9):
        b, w, h, z, t = bones[i], WIDTHS[i], HEIGHTS[i], z_of(i), tone(i)
        top = 1 + h
        out = 0 if i == 4 else -1 if i > 4 else 1      # which way the plate laps over its neighbour: away from the middle
        # each neighbour a hair lower or narrower, so no two faces of the overlap lie in one plane
        low = 1.0 + 0.12 * (i % 2)
        if i == 4:
            barrel = b.box((0, 6, z), (w, 6, 8), husk(3, 9, t, 0, i))
            barrel.pin = ((0, 2), (0, 0, 44, 18))
            p = b.box((0, top + 0.5, z), (w - 2, 1, SEG + 1), plate_mat)
            p.pin = ((0, 51), (0, 51, 40, 9))
            lip = b.box((0, top + 0.25, z), (w + 1, 0.5, 3), plate_mat)    # the plate's lip, a seat for the rider
            lip.pin = ((48, 60), (48, 60, 36, 4))
            terg = b.box((0, 10, z), (w - 2, 2, 8), husk(9, 11, t, 0, 40))
            # its sides are the top two rows of the same old side faces, so a girth painted there runs unbroken
            terg.face_uv = {'east': (0, 8, 8, 2), 'west': (22, 8, 8, 2)}
            for s in (-1, 1):   # the side ridge, parted in the middle where the girth runs
                b.box((0, 6.9, z + s * 2.9), (w + 1.6, 1.4, 1.8), husk(6.2, 7.6, t, s, 41, lit=0.22))
        elif i == 8:
            pass
        else:
            b.box((0, (3 + top - 2) / 2, z), (w, top - 5, 8), husk(3, top - 2, t, out, i))
            b.box((0, top - 1.1, z + out * 0.45), (w - 2.2, 2.2, 7.9), husk(top - 2.2, top, t, out, 10 + i, rim=0.06))
            b.box((0, top + 0.2, z + out * 2.9), (w - 5, 0.8, 2.2), husk(top, top + 0.6, t, out, 20 + i, lit=0.12))
            b.box((0, top - 4.0 + 0.1 * (i % 2), z + out * 1.0), (w + 1.6, 1.4, 4.4), husk(5, 7, t, out, 30 + i, lit=0.2))
        if i != 8:
            tag(b.box((0, (low + 3) / 2, z), (w - 3, 3 - low, 7.8), husk(1, 3, 0.3, 0, 50)), 'belly')
        if i in NUB_SEGMENTS:
            n = b.box((0, top + 1, z), (2, 2, 2), nub)
            k = NUB_SEGMENTS.index(i)
            u, v = [(8, 65), (0, 65), (116, 60), (108, 60), (84, 60), (92, 60), (100, 60)][k]
            n.pin = ((u, v), (u, v, 8, 4))
            nub_cubes.append(n)
        if i in LEGS:
            # stub, broad gripping pad, and on the end pairs two pale claws; each foot its own bone under the pair's
            lb = m.bone(f'leg_{NAMES[i]}', b, pivot=(0, 2, z))
            for sx, s in ((1, 'l'), (-1, 'r')):
                x = sx * (w / 2 - 2)
                f = m.bone(f'foot_{NAMES[i]}_{s}', lb, pivot=(x, 2.2, z))
                tag(f.box((x, 1.7, z), (2.6, 1.8, 2.8), skin), 'skin')
                tag(f.box((x + sx * 0.25, 0.45, z - 0.3), (3.2, 0.9, 3.8), pad), 'pad')
                if i in (0, 8):
                    tag(f.box((x + sx * 0.25, 0.3, z - 2.4), (2.4, 0.5, 0.7), claw), 'claw')

    # ---- the head: a husk-hooded capsule with a dark face under a heavy brow, two slit eyes, mandibles, two short feelers
    b, z, t = bones[8], z_of(8), tone(8)
    zf = z - SEG / 2                    # the front of the segment, -31.5
    b.box((0, 5.2, z), (9.6, 5.6, 7.2), husk(2.4, 8, t, -1, 8))
    b.box((0, 7.85, z + 0.7), (7.8, 2.0, 5.6), husk(7, 9, t, -1, 18, rim=0.06))
    b.box((0, 1.75, z + 0.2), (7, 1.3, 6.4), husk(1, 2.4, t - 0.12, 0, 58))
    b.box((0, 4.9, z + 0.4), (11.4, 1.4, 3.8), husk(5, 7, t, -1, 38, lit=0.2))
    b.box((0, 4.5, zf - 0.8), (7.4, 4.4, 1.8), mask)
    b.box((0, 7.3, zf - 0.5), (9.0, 1.5, 3.6), husk(8, 9.5, t, -1, 68, rim=0.08, lit=0.1), rotation=(-9, 0, 0))   # the brow
    eye_cubes = []
    for sx, s in ((1, 'l'), (-1, 'r')):
        eye_cubes.append(tag(b.box((sx * 2.75, 5.0, zf - 1.0), (2.2, 1.6, 2.2), eye), 'eye'))
        lb = m.bone(f'lid_{s}', b, pivot=(sx * 2.75, 6.2, zf - 1.0))      # half-drawn; scale Y 3.2 to shut
        tag(lb.box((sx * 2.75, 5.85, zf - 1.0), (2.5, 0.7, 2.5), lid), 'lid')
        md = m.bone(f'mandible_{s}', b, pivot=(sx * 2.4, 2.7, zf - 0.6))
        tag(md.box((sx * 2.1, 2.4, zf - 1.7), (1.7, 1.5, 2.6), skin), 'skin')
        tag(md.box((sx * 1.3, 2.3, zf - 3.1), (1.6, 0.9, 0.9), claw), 'claw')
        fb = m.bone(f'feeler_{s}', b, pivot=(sx * 3.0, 7.9, zf - 1.2), rotation=(-34, -sx * 24, 0))
        tag(fb.box((sx * 3.0, 7.9, zf - 2.7), (0.9, 0.9, 3.2), skin), 'skin')
        ft = m.bone(f'feeler_{s}_tip', fb, pivot=(sx * 3.0, 7.9, zf - 4.2), rotation=(22, 0, 0))
        tag(ft.box((sx * 3.0, 7.9, zf - 5.0), (1.3, 1.3, 1.8), horn), 'horn')

    # ---- the tail end: it tapers to a pale spike between two claspers, so it never reads as another head
    b, z, t = bones[0], z_of(0), tone(0)
    ze = z + SEG / 2                    # 31.5
    b.box((0, 4.4, ze + 1.0), (6.2, 3.0, 2.6), husk(3, 6, t, 1, 98))
    b.box((0, 5.6, ze + 2.4), (2.8, 1.4, 2.6), horn)
    for sx, s in ((1, 'l'), (-1, 'r')):
        cb = m.bone(f'clasper_{s}', b, pivot=(sx * 2.2, 3.0, ze + 0.8), rotation=(0, sx * 16, 0))
        tag(cb.box((sx * 2.2, 2.9, ze + 2.3), (1.5, 1.3, 3.4), skin), 'skin')

    anims(m)
    img = m.write()
    tw, th = img.size

    # The charge meter: one emissive layer per number of lit nubs, all transparent but the lit nubs and the eyes' glow.
    for k in range(len(nub_cubes) + 1):
        layer = Image.new('RGBA', (tw, th), (0, 0, 0, 0))
        px = layer.load()
        for c in eye_cubes:
            for face, (x0, y0, w, h) in m._face_rects(c).items():
                if face in ('north', 'east', 'west'):
                    for xx in range(w):
                        px[x0 + xx, y0] = (222, 190, 255, 230) if xx == w // 2 else EYE_GLOW
        for c in nub_cubes[:k]:
            for face, (x0, y0, w, h) in m._face_rects(c).items():
                if face != 'down':
                    for yy in range(h):
                        for xx in range(w):
                            px[x0 + xx, y0 + yy] = NUB_LIT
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
