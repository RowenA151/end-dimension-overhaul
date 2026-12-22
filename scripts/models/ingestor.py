"""The Ingestor: a Brewer grown huge on dragon's breath. A heavy, translucent sac on short, thick legs, its liquid
churning with breath, a purpur band round its middle, and a wide mouth on top that opens to take things in. Its front is
its face: two heavy-lidded eyes set in purpur sockets over the band, and a shut chorus bud between them.
The liquid_* cubes are painted pale so the renderer can tint them; the culture bone is where its seed is drawn.

Every round part is an octagon of three boxes. The parts of a box's face that lie inside another box are left clear, so
the glass shows no seams through itself and no two faces share a plane; faces that are clear all over are dropped."""
import math, sys, os
sys.path.insert(0, os.path.dirname(__file__))
from mobgen import Model, Material, hexc, mix, where


class FacePacked(Model):
    """Packs each face of a cube by itself instead of a box's whole net: an octagon's hidden faces cost no texture, and
    cubes given the same `share` key (the four legs) use one picture. Keeps the sheet at 256x512."""

    def _pack(self):
        tw, th, slots, keys = 256, 512, {}, {}
        for b in self.bones:
            for c in b.cubes:
                w, h, d = self._sizes(c)
                sizes = {'up': (w, d), 'down': (w, d), 'east': (d, h), 'west': (d, h), 'north': (w, h), 'south': (w, h)}
                c.rects = {}
                for face, s in sizes.items():
                    if c.faces is None or face in c.faces:
                        key = (getattr(c, 'share', None) or id(c), face)
                        slots[key] = s
                        keys.setdefault(key, []).append((c, face))
        x = y = row = 0
        for key, (w, h) in sorted(slots.items(), key=lambda kv: (-kv[1][1], -kv[1][0])):
            if x + w > tw:
                x, y, row = 0, y + row, 0
            for c, face in keys[key]:
                c.rects[face] = (x, y, w, h)
            x, row = x + w, max(row, h)
        assert y + row <= th, 'the texture is full: %d' % (y + row)
        print('  texture used to row %d of %d' % (y + row, th))
        return tw, th

    def _face_rects(self, c):
        return c.rects


m = FacePacked('ingestor', bounds=(3.5, 4, 1.8))


# ---------------------------------------------------------------- octagons with no hidden faces
def point(c, face, x, y, w, h, out=0.0):
    """The model point under texel (x, y) of cube c's face, `out` px outside it."""
    f = where(face, x, y, w, h)
    p = [c.origin[i] + c.size[i] * f[i] for i in range(3)]
    axis, sign = {'east': (0, -1), 'west': (0, 1), 'up': (1, 1), 'down': (1, -1), 'north': (2, -1), 'south': (2, 1)}[face]
    p[axis] += sign * out
    return p


def inside(p, c, grow=0.0):
    return all(c.origin[i] - grow < p[i] < c.origin[i] + c.size[i] + grow for i in range(3))


class Solid:
    """Boxes that make up one see-through body: paint(p, face, edge) colours a texel at model point p; `edge` says it lies
    on the outline of a flat side. Whatever lies inside the body is left clear."""

    def __init__(self, paint, blockers=()):
        self.paint, self.cubes, self.blockers = paint, [], blockers

    def oct(self, bone, cy, w, h, a, b):
        """An octagon w across and h high about the model's middle; its corners step in by b, then a."""
        for i, (sx, sz) in enumerate(((w, w - 2 * a), (w - 2 * b, w - 2 * b), (w - 2 * a, w))):  # a hair lower each: where a texel straddles two, they never flicker
            self.cubes.append(bone.box((0, cy, 0), (sx, h - 0.06 * i, sz), None))

    def hidden(self, c, face, x, y, w, h):
        p = point(c, face, x, y, w, h, 0.25)
        if any(inside(p, o) for o in self.cubes if o is not c) or any(inside(p, o) for s in self.blockers for o in s.cubes):
            return True
        # the same plane as an earlier box's face: that one is drawn
        q = point(c, face, x, y, w, h, -0.25)
        return any(inside(q, o) for o in self.cubes[:self.cubes.index(c)])

    def finish(self):
        for c in self.cubes:
            w, h, d = m._sizes(c)
            sizes = {'up': (w, d), 'down': (w, d), 'east': (d, h), 'west': (d, h), 'north': (w, h), 'south': (w, h)}
            seen = {f: [[not self.hidden(c, f, x, y, *s) for x in range(s[0])] for y in range(s[1])] for f, s in sizes.items()}
            c.faces = [f for f in sizes if any(any(r) for r in seen[f])]

            def fn(face, x, y, w, h, rng, c=c, seen=seen):
                g = seen[face]
                if not g[y][x]:
                    return (0, 0, 0, 0)
                side = not (0 < x < w - 1 and g[y][x - 1] and g[y][x + 1])
                cap = not (0 < y < h - 1 and g[y - 1][x] and g[y + 1][x])
                return self.paint(point(c, face, x, y, w, h), face, side, cap, y == 0 or not g[y - 1][x], rng)
            c.mat = Material((0, 0, 0, 0), fn=fn)


GLASS, GLASS_LIGHT, GLASS_DEEP, GLASS_RIM = (196, 176, 232), (238, 230, 255), (150, 120, 200), (112, 84, 164)


def glass_paint(p, face, side, cap, top, rng):
    """Old purple glass: clearest at the middle, thicker (deeper and less clear) toward the foot of the sac, its edges
    dark, and two slanting window lights down the left of every side."""
    x, y, z = p
    low = max(0.0, min(1.0, (24 - y) / 12))
    col = mix(GLASS, GLASS_DEEP, 0.75 * low)
    a = 72 + 60 * low
    if face == 'up':
        return (*mix(GLASS, GLASS_LIGHT, 0.45), 120) if side or cap else (*GLASS, 86)
    if face == 'down':
        return (*GLASS_DEEP, 150)
    if cap and (top or y < 18):  # a lit upper edge to every step; only the foot of the sac is dark
        return (*(GLASS_LIGHT if top else GLASS_RIM), 120 if top else 185)
    if side:
        return (*GLASS_RIM, 150 if y < 36 else 95)
    s = {'north': x, 'south': -x, 'east': z, 'west': -z}[face] - (y - 30) * 0.45  # along the side, slanted
    if (6.2 < s < 9.0 or 10.6 < s < 11.8) and 18 < y < 43:
        return (*GLASS_LIGHT, 165)
    return (*col, a)


def liquid_paint(p, face, side, cap, top, rng):
    """Pale swirls, so the tint (the culture's colour) shows churning breath; darker in the depths, a bright skin on top."""
    x, y, z = p
    s = x if face in ('north', 'south') else z
    if face in ('up', 'down'):
        r, ang = math.hypot(x, z), math.atan2(z, x)
        v = 226 + 20 * math.sin(ang * 2 + r * 0.42) if face == 'up' else 130
        if side or cap:
            v += 14
    else:
        v = 168 + 3.0 * (y - 22) + 24 * math.sin(s * 0.33 + y * 0.42 + 1.6 * math.sin(s * 0.16 - y * 0.23))
        if top:
            v += 38
        elif side:
            v -= 26
    v = max(96, min(250, v))
    v = 10 * round(v / 10)  # few clean tones instead of a haze
    return (v, v, min(255, v + 6), 235)


PURPUR = [hexc(c)[:3] for c in ('5e4163', '7d5a7d', 'a77ba7', 'c49ac4', 'dcbbdc')]


def band_paint(p, face, side, cap, top, rng):
    """The purpur band: plates 6 px long with a rivet in each, light along the top, dark below."""
    x, y, z = p
    if face == 'up':
        return (*PURPUR[4 if side or cap else 3], 255)
    if face == 'down':
        return (*PURPUR[0], 255)
    s = {'north': x, 'south': -x, 'east': z, 'west': -z}[face]
    plate = int(math.floor(s + 60)) % 6
    k = 3 if y > 29 else 2 if y > 27 else 1
    if plate == 0:
        return (*PURPUR[0], 255)
    if plate == 3 and 28 < y < 29:
        return (*PURPUR[4], 255)
    return (*PURPUR[max(0, k - (1 if side and y < 29 else 0))], 255)


# ---------------------------------------------------------------- materials
STONE = [hexc(c)[:3] for c in ('6f6b48', '8f8a62', 'aba675', 'c9c58f', 'e3e0b0', 'f2efca')]


def stone_mat(kind, seed):
    """Worn end stone: light on top and along upper edges, dark below, a few pocks, and cracks where `kind` asks."""
    import random
    r = random.Random(seed)
    pocks = [(r.random(), r.random()) for _ in range(5)]

    def fn(face, x, y, w, h, rng):
        if face == 'down':
            if kind != 'sole':
                return (*STONE[1], 255)
            # the sole shows when it lies down: a worn pad, a hollow round it, a crack across the heel
            r = math.hypot((x - (w - 1) / 2) / w, (y - (h - 1) / 2) / h) * 2
            k = 3 if r < 0.5 else 1 if r < 0.68 else 2
            if (x, y) in ((4, 5), (5, 6), (8, 4), (7, 8)):
                k = 1
            return (*STONE[k if 0 < x < w - 1 and 0 < y < h - 1 else 1], 255)
        k = 3.0
        if face == 'up':
            k = 4.0 if 0 < x < w - 1 and 0 < y < h - 1 else 5.0
        else:
            v = y / max(1, h - 1)
            k = 3.9 - 1.9 * v
            if y == 0:
                k += 0.9
            if h > 2 and y == h - 1:
                k -= 0.8
            if w > 4 and (x == 0 or x == w - 1):
                k -= 0.7
        if w > 4 and h > 4:
            for u, v in pocks:
                px, py = 1 + int(u * (w - 3)), 1 + int(v * (h - 3))
                if x == px and y == py:
                    k -= 1.7
                elif x == px and y == py + 1:
                    k += 0.9  # the pock's lit lower lip
            if kind == 'crack' and face in ('north', 'west', 'east'):
                cx = w * (0.62 if face == 'north' else 0.35) + (0, 1, 1, 0, -1, -1, 0, 1)[y % 8]
                if int(cx) == x and y < h * 0.8:
                    k -= 2.0
                elif int(cx) + 1 == x and y < h * 0.8:
                    k += 0.6
        return (*STONE[max(0, min(5, int(round(k))))], 255)
    return Material((200, 197, 143), fn=fn)


def plain(cols, glow=None):
    """A small part in four tones: top, side, lower edge, underside."""
    c = [hexc(v)[:3] for v in cols]

    def fn(face, x, y, w, h, rng):
        if face == 'up':
            return (*c[0], 255)
        if face == 'down':
            return (*c[3], 255)
        return (*(c[0] if y == 0 and h > 2 else c[2] if y == h - 1 and h > 1 else c[1]), 255)
    return Material((0, 0, 0), fn=fn, glow=glow)


socket = plain(('8d6a92', '6f4f78', '553a5e', '3f2a48'))
hood = plain(('dcbbdc', 'a77ba7', '7d5a7d', '5e4163'))
claw = plain(('f2efca', 'e3e0b0', 'aba675', '8f8a62'))
bud = plain(('e0c6f5', 'b38ad6', '8a5bb0', '6b418e'))
bud_tip = plain(('f4e6ff', 'd6b4f0', 'b38ad6', '8a5bb0'))
swirl = Material((255, 255, 255, 200), var=0, edge=0)


def lip_fn(face, x, y, w, h, rng):
    """A fleshy violet lip: a light roll along its top, ribs down its sides, dark within."""
    tones = [hexc(c)[:3] for c in ('38184f', '4a2466', '5a2e7a', '7c4a9c', '9a68bd')]
    if face == 'down':
        return (*tones[0], 255)
    if face == 'up':
        return (*tones[4 if x % 4 else 3], 255)
    k = 3 if y == 0 else 1 if y == h - 1 else 2
    if (x % 4) == 0:
        k -= 1
    return (*tones[max(0, k)], 255)


lip = Material((90, 46, 122), fn=lip_fn)
lip_tip = plain(('b88ad8', '8a5bb0', '6b418e', '5a2e7a'))


def throat_glow(face, x, y, w, h):
    """The gullet: a ring of breath light round a black middle."""
    if face != 'up':
        return None
    r = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
    if r < 2.5:
        return None
    s = math.sin(math.atan2(y - (h - 1) / 2, x - (w - 1) / 2) * 3 + r * 0.7)
    a = 235 if r > 6.5 else 170 if r > 4.5 else 90
    return (150, 84, 214, a) if s < 0.45 else (196, 140, 246, a)


def throat_skin(face, x, y, w, h, rng):
    """The ring painted on the skin too: a glow is lit in the skin's own colour, so a dark skin would not show it."""
    g = throat_glow(face, x, y, w, h)
    return (26, 8, 38, 255) if g is None else (*g[:3], 255)


throat = Material(hexc('1a0826'), var=0, edge=0, fn=throat_skin, glow_fn=throat_glow)

# the eye, 5x4: an iris with a slit of a pupil and a light in the corner
EYE = ['.iii.',
       'iwpii',
       'iiphi',
       '.hhh.']
EYE_COL = {'.': (26, 8, 38), 'i': (150, 92, 214), 'h': (206, 160, 255), 'p': (26, 8, 38), 'w': (255, 250, 255)}


def eye_fn(face, x, y, w, h, rng):
    return (*(EYE_COL[EYE[y][x]] if face == 'north' else (26, 8, 38)), 255)


eye = Material((26, 8, 38), fn=eye_fn, glow_fn=lambda f, x, y, w, h: (*EYE_COL[EYE[y][x]], 235) if f == 'north' and EYE[y][x] != 'p' and EYE[y][x] != '.' else None)

# the breath bud: a chorus flower grown shut over the band, pale where its petals meet. It lights with what the sac holds
# (client/EndBrewerRenderer, brewer_glow.py) and throbs with every jolt (ingestor_anims.throb)
BLOOM = ['.ppp.',
         'pplpp',
         'plwlp',
         'pplpp',
         '.ppp.']
BLOOM_COL = {'.': (107, 65, 142), 'p': (150, 104, 194), 'l': (196, 150, 236), 'w': (244, 230, 255)}
bloom = Material((138, 91, 176), fn=lambda f, x, y, w, h, r: (*(BLOOM_COL[BLOOM[y][x]] if f == 'north' else (107, 65, 142) if f == 'down' else (150, 104, 194)), 255))
petal = plain(('d6b4f0', '8a5bb0', '6b418e', '5a2e7a'))

# ---------------------------------------------------------------- the creature
root = m.bone('root', pivot=(0, 0, 0))
# legs: four worn end stone columns, pivot at the hip: a swelling hip, a narrower shin with a plate over the knee, an
# ankle, and a broad foot (a bone of its own, so it stays flat while the leg leans) with three blunt toes and a heel
for i, (nm, x, z) in enumerate((('leg_front_right', -13, -13), ('leg_front_left', 13, -13), ('leg_back_right', -13, 13), ('leg_back_left', 13, 13))):
    lg = m.bone(nm, root, pivot=(x, 13, z))
    ft = m.bone(nm.replace('leg', 'foot'), lg, pivot=(x, 3, z))
    pair = i // 2  # the front pair and the back pair are cracked in different places
    parts = [((x, 11, z), (12, 4, 12), stone_mat('plain', 3 + pair)),
             ((x, 6.5, z), (10, 5, 10), stone_mat('crack', 11 + pair)),
             ((x, 7.5, z - 5.4), (6, 5, 1.4), stone_mat('plain', 23)),
             ((x, 3.2, z), (10.86, 1.8, 10.86), stone_mat('plain', 31)),
             ((x, 1.2, z + 0.5), (13, 2.4, 12), stone_mat('sole', 41 + pair)),
             ((x, 0.9, z + 7), (6, 1.8, 1.4), stone_mat('plain', 51))]
    for k, tx in enumerate((-4.4, 0, 4.4)):
        out = 1.0 if k == 1 else 0.4
        parts.append(((x + tx, 1.0, z - 6.4 - out / 2), (3.6, 2.0, 2.6 + out), stone_mat('plain', 61)))
        parts.append(((x + tx, 0.65, z - 8.0 - out), (2.2, 1.2, 1.2), claw))
    for k, (c, s, mat) in enumerate(parts):
        (lg if k < 3 else ft).box(c, s, mat).share = ('leg', pair if k in (0, 1, 4) else 0, 6 + (k - 6) % 2 if k >= 6 and k not in (8, 9) else k)

body = m.bone('body', root, pivot=(0, 12, 0))
glass, band, liquid = Solid(glass_paint), Solid(band_paint), Solid(liquid_paint)
glass.blockers = (band,)
glass.oct(body, 13, 26, 2, 7, 3)
glass.oct(body, 15.5, 33, 3, 8, 3)
glass.oct(body, 26.5, 38, 19, 9, 4)       # the belly, 17 to 36
glass.oct(body, 37.5, 35, 3, 9, 4)
glass.oct(body, 41, 30, 4, 8, 3)
glass.oct(body, 44.97, 24, 3.94, 6, 3)   # a hair under the mouth, so that the two never flicker
band.oct(body, 28, 41, 4, 9.5, 4)         # the purpur band
# vestigial bottle-holder arms, as on the Brewer: a stub, a cup and a hooked end
for nm, x in (('arm_right', -21), ('arm_left', 21)):
    s = -1 if x < 0 else 1
    a = m.bone(nm, body, pivot=(x, 30, 0))
    a.box((x + 2 * s, 30, 0), (5, 3, 3), socket)
    a.box((x + 5 * s, 31.5, 0), (3, 5, 5), hood)
    a.box((x + 5 * s, 34.4, 0), (2, 1, 6), socket)

liq = m.bone('liquid', body, pivot=(0, 16, 0))
liquid.oct(liq, 15.2, 25, 3, 7, 3)
liquid.oct(liq, 25.5, 34.84, 17.6, 8.5, 4)   # its corners a hair inside the glass step at 13.5
liquid.oct(liq, 36.0, 29, 3.4, 8, 3)
for i in range(3):
    s = m.bone(f'swirl_{i + 1}', liq, pivot=(0, 22 + i * 5, 0))
    r = 8 + i * 3
    s.box((r, 22 + i * 5, 0), (6, 1, 2), swirl)
    s.box((-r, 22 + i * 5, 0), (6, 1, 2), swirl)
m.bone('culture', liq, pivot=(0, 25, 0))

mouth = m.bone('mouth', body, pivot=(0, 47, 0))
mouth.box((0, 47.54, 0), (17.86, 0.92, 17.86), throat)   # just inside the glass and the lips
for nm, piv, c, sz in (('lip_front', (0, 47, -9), (0, 49, -10), (18, 4, 3)), ('lip_back', (0, 47, 9), (0, 49, 10), (18, 4, 3)),
                        ('lip_right', (-9, 47, 0), (-10, 49, 0), (3, 4, 14)), ('lip_left', (9, 47, 0), (10, 49, 0), (3, 4, 14))):
    lb = m.bone(nm, mouth, pivot=piv)
    lb.box(c, sz, lip)
    lb.box((c[0], c[1] + 2.5, c[2]), (sz[0] - 2 if sz[0] > 4 else sz[0] - 1, 1, sz[2] - 2 if sz[2] > 4 else sz[2] - 1), lip_tip)
# two chorus buds beside the mouth
for nm, x, z in (('bud_right', -11, 8), ('bud_left', 12, -7)):
    b = m.bone(nm, body, pivot=(x, 47, z))
    b.box((x, 48.5, z), (3, 3, 3), bud)
    b.box((x, 50.5, z), (2, 2, 2), bud_tip)

# its face, set into the front of the glass over the band: an eye each side (the bone squashes to blink) under a heavy hood
for nm, x in (('right', -7.5), ('left', 7.5)):
    body.box((x, 33.4, -19.3), (7, 4, 1.6), socket)
    body.box((x, 33.4, -19.2), (4.8, 6, 1.32), socket)
    e = m.bone('eye_' + nm, body, pivot=(x, 33.0, -20))
    e.box((x, 33.4, -20.2), (4.9, 3.9, 0.8), eye)
    l = m.bone('lid_' + nm, body, pivot=(x, 36, -19))
    l.box((x, 35.5, -20.1), (7.14, 2.0, 2.6), hood)
# and between them, rooted in the band, the breath bud in its cup of four petals
body.box((0, 28, -20.9), (7, 3.4, 1.4), socket)
body.box((0, 28, -20.8), (3.4, 7, 1.4), socket)
bb = m.bone('breath_bud', body, pivot=(0, 28, -21))
bb.box((0, 28, -21.9), (4.9, 4.9, 2.2), bloom)
for px, py in ((-2.5, 2.5), (2.5, 2.5), (-2.5, -2.5), (2.5, -2.5)):
    bb.box((px, 28 + py, -21.7), (1.8, 1.8, 2.0), petal)

for solid in (band, glass, liquid):
    solid.finish()

# Animations: scripts/models/ingestor_anims.py (run it after this script; mobgen keeps the clips it finds).

m.write()
