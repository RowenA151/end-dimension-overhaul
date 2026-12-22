#!/usr/bin/env python3
"""Glow textures for the dragons and the Void Drifter (polish pass, Dec 21): what lights them in the End's dark.

The dragons' dark hide and the Drifter's see-through body were hard to make out against the End (Rowen: "make sure
things truly and genuinely look good"). Each gets a second texture, drawn over the model full-bright and added to it
(client/GlowLayer, RenderType.eyes): black where nothing glows, colour where it does. GeckoLib's own _glowmask could
not be used: it glows in the base texture's colour and cuts those texels out of the base, so a faint glow would leave
the hide see-through.

What glows is chosen from the model (geo JSON), face by face, so it lines up with the UV layout exactly:
  dragons: their eyes, in the iris's own colour round a dark slit; the heart plates (abyss cyan, pale rims); the dorsal ridge; the wing fingers and the
           membranes' trailing edges (a faint rim that shows the wing's shape against the sky); star-gold teeth and horn
           edges; a very faint rim round the body's big blocks, so the silhouette reads at fight distance.
  Void Drifter: its spots and side lines (pale cyan markings), the lure tips on its filaments, the fins' leading
           edges, and a rim round each shell segment.
Palette only (docs/THEME.md): abyss cyan #3FE6D2, pale #C8FFF6, star-gold #E8DFAE. The strength in game is config
(look.glow.*); these files hold the shape and the relative brightness.

  textures/entity/glow/<name>.png for cluster_dragon, wild_dragon, their dragon_age variants, sky_dragon, young_dragon,
  wyrm, elder_wyrm, wyrm_shadow, void_drifter; threshold_keeper_chain and threshold_keeper_eye, which only show as the
  Keeper winds up (its chain in star-gold with its runes, its Eye in cyan); custodian (only the seams of its
  slab, lit as it raises it)

Run from the repo root: python3 scripts/glow-textures.py
"""
import copy, json, math, random
from PIL import Image

ROOT = 'src/main/resources/assets/endoverhaul/'
TEX = ROOT + 'textures/entity/'
OUT = TEX + 'glow/'
CYAN = (0x3F, 0xE6, 0xD2)
PALE = (0xC8, 0xFF, 0xF6)
GOLD = (0xE8, 0xDF, 0xAE)
VIOLET = (0xC7, 0x73, 0xFF)  # as the light under a Custodian's plates
OWN = None  # an eye: glows in its own colour, its dark slit pupil left dark


def faces(cube):
    """Each face of a cube as (name, x0, y0, x1, y1) in texels, inclusive-exclusive."""
    uv = cube['uv']
    out = []
    if isinstance(uv, dict):
        for name, f in uv.items():
            u, v = f['uv']
            su, sv = f.get('uv_size', [0, 0])
            x0, x1 = sorted((u, u + su))
            y0, y1 = sorted((v, v + sv))
            out.append((name, int(math.floor(x0)), int(math.floor(y0)), int(math.ceil(x1)), int(math.ceil(y1))))
        return out
    u, v = uv
    w, h, d = (int(math.floor(s)) for s in cube['size'])
    w, h, d = max(w, 1), max(h, 1), max(d, 1)
    out.append(('up', u + d, v, u + d + w, v + d))
    out.append(('down', u + d + w, v, u + d + 2 * w, v + d))
    out.append(('east', u, v + d, u + d, v + d + h))
    out.append(('north', u + d, v + d, u + d + w, v + d + h))
    out.append(('west', u + d + w, v + d, u + 2 * d + w, v + d + h))
    out.append(('south', u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h))
    return out


class Mask:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = [[(0.0, (0, 0, 0)) for _ in range(w)] for _ in range(h)]

    def put(self, x, y, col, a):
        if 0 <= x < self.w and 0 <= y < self.h and a > self.px[y][x][0]:
            self.px[y][x] = (a, col)

    def fill(self, f, col, a):
        _, x0, y0, x1, y1 = f
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.put(x, y, col, a)

    def rim(self, f, col, a):
        """The face's outer ring of texels; a face two texels or less across is filled."""
        _, x0, y0, x1, y1 = f
        if x1 - x0 <= 2 or y1 - y0 <= 2:
            return self.fill(f, col, a)
        for x in range(x0, x1):
            self.put(x, y0, col, a)
            self.put(x, y1 - 1, col, a)
        for y in range(y0, y1):
            self.put(x0, y, col, a)
            self.put(x1 - 1, y, col, a)

    def edge(self, f, col, a, depth=7):
        """A membrane's trailing edge (its back: the first rows of an up face, the last of a down face), fading inward."""
        name, x0, y0, x1, y1 = f
        for k in range(min(depth, y1 - y0)):
            y = y0 + k if name == 'up' else y1 - 1 - k
            for x in range(x0, x1):
                self.put(x, y, col, a * (1 - k / depth) ** 1.5)

    def veil(self, f, col, a, b):
        """A membrane's inner light: a in its middle to b at its edge, with ribs as scripts/look-textures.py draws them."""
        _, x0, y0, x1, y1 = f
        for y in range(y0, y1):
            for x in range(x0, x1):
                edge = min(x - x0, x1 - 1 - x, y - y0, y1 - 1 - y)
                t = min(1.0, edge / max(1.0, min(x1 - x0, y1 - y0) / 2.0))
                rib = 0.1 if (x - x0 + (y - y0) // 3) % 3 == 1 else 0
                self.put(x, y, col, b + (a - b) * t + rib)

    def save(self, path, base):
        """Premultiplied (the layer adds it): colour times strength, black elsewhere; only where the base is drawn."""
        im = Image.new('RGBA', (self.w, self.h), (0, 0, 0, 0))
        bp = base.load()
        out = im.load()
        own = [sum(bp[x, y][:3]) for y in range(self.h) for x in range(self.w) if self.px[y][x][1] is OWN and bp[x, y][3]]
        pupil = 0.55 * max(own, default=0)  # against the eye's brightest texel: a paled hide lifts its pupils too
        for y in range(self.h):
            for x in range(self.w):
                a, c = self.px[y][x]
                if a <= 0 or bp[x, y][3] == 0:
                    continue
                if c is OWN:
                    c = bp[x, y][:3]
                    if sum(c) < pupil:
                        continue
                out[x, y] = (round(c[0] * a), round(c[1] * a), round(c[2] * a), 255)
        im.save(path)


def bones(geo):
    g = json.load(open(ROOT + 'geo/' + geo))['minecraft:geometry'][0]
    d = g['description']
    return d['texture_width'], d['texture_height'], g['bones']


def size(c):
    return sorted(c['size'])


def dragon(geo):
    w, h, bs = bones(geo)
    m = Mask(w, h)
    for b in bs:
        n = b['name']
        cubes = b.get('cubes', [])
        for i, c in enumerate(cubes):
            s = c['size']
            lo, mid, hi = size(c)
            fs = faces(c)
            main = i == 0
            if n.startswith('heart_plate'):
                for f in fs:
                    m.fill(f, CYAN, 0.42)
                    m.rim(f, PALE, 0.85)
            elif n.startswith('eye_'):
                for f in fs:
                    m.fill(f, OWN, 0.55)
            elif n in ('tongue', 'tongue_tip'):
                pass
            elif n in ('head', 'jaw') and hi <= 2.0 and c['origin'][1] < 75:
                for f in fs:  # teeth
                    m.fill(f, GOLD, 0.45)
            elif n == 'head' and c.get('rotation') and hi >= 6 and mid <= 4:
                for f in fs:  # the swept-back horns
                    m.rim(f, GOLD, 0.4)
            elif n.startswith('wing_') and main:
                for f in fs:  # the wing's bone
                    m.rim(f, CYAN, 0.42)
            elif n.startswith('wing_') and lo <= 0.45:
                for f in fs:  # the fingers through the membrane
                    m.fill(f, CYAN, 0.62)
            elif n.startswith('wing_') and lo <= 1.0 and hi >= 14:
                for f in fs:  # a membrane panel: lit from its trailing edge inward, so the panels read as one wing
                    if f[0] in ('up', 'down'):
                        m.edge(f, CYAN, 0.36)
            elif n.startswith('wing_') and mid <= 1.6 and hi >= 10:
                for f in fs:  # the trailing edge
                    m.fill(f, CYAN, 0.4)
            elif (n.startswith(('body', 'neck', 'tail', 'hips', 'chest')) and not main and c['origin'][1] >= 56
                  and hi <= 7.2 and not (lo <= 1.2 and hi >= 9)):
                for f in fs:  # the dorsal ridge
                    m.rim(f, CYAN, 0.55)
                    if f[0] == 'up':
                        m.fill(f, CYAN, 0.22)
            elif n == 'face' and mid >= 1.6 and hi >= 7 and c['origin'][1] >= 80 and c.get('rotation') \
                    or n in ('pauldrons', 'mace') and lo == mid and hi <= 11:
                for f in fs:  # the Sovereign's crown and the spikes on its shoulders and tail
                    m.rim(f, GOLD, 0.4)
            elif n == 'mace' or n == 'pauldrons':
                for f in fs:
                    m.rim(f, CYAN, 0.16)
            elif n == 'chest' and not main and lo <= 1.8 and mid >= 7.2 and hi <= 15 and c['origin'][1] >= 62 \
                    or n.startswith(('body', 'chest', 'neck', 'tail_')) and not main and lo <= 1.6 and mid <= 2 and hi >= 11 and c['origin'][1] >= 48:
                for f in fs:  # a Ragwing's quills, a Veilwing's long keel
                    m.rim(f, CYAN, 0.4)
            elif n == 'head' and lo <= 1.0 and mid >= 10:
                for f in fs:  # a Veilwing's crest
                    m.rim(f, CYAN, 0.5)
            elif n.startswith('vane_'):
                for f in fs:  # its second wings
                    if main:
                        m.rim(f, CYAN, 0.42)
                    elif f[0] in ('up', 'down'):
                        m.edge(f, CYAN, 0.36)
            elif n.startswith('streamer_'):
                for f in fs:
                    m.rim(f, CYAN, 0.55)
            elif n in ('fin_right', 'fin_left', 'tail_fin', 'frill_right', 'frill_left'):
                for f in fs:
                    m.rim(f, CYAN, 0.45)
            elif main and n.startswith(('body', 'chest', 'hips', 'neck', 'tail', 'head', 'jaw', 'fore', 'hind')):
                for f in fs:  # a faint rim on the big blocks: the silhouette
                    m.rim(f, CYAN, 0.16)
            elif n.startswith(('forefoot', 'hindfoot')) and not main:
                for f in fs:  # claws
                    m.fill(f, GOLD, 0.3)
    return m


def wyrm(geo):
    """The Wyrms and the Wyrm's shadow: their eyes, and a breath of light in the thin parts (frills, fins, whiskers, the
    lines on the shadow's skirt)."""
    w, h, bs = bones(geo)
    m = Mask(w, h)
    shadow = 'shadow' in geo
    for b in bs:
        n = b['name']
        for c in b.get('cubes', []):
            lo, mid, hi = size(c)
            for f in faces(c):
                if n.startswith('eye_'):
                    m.fill(f, OWN, 0.6)
                elif shadow and (n.startswith('skirt') and lo <= 0.16 or n == 'tail_2' and hi <= 2.0):
                    m.fill(f, CYAN, 0.45)
                elif n.startswith('whisker'):
                    m.fill(f, CYAN, 0.18)
                elif n.startswith(('cheek_frill', 'fin_', 'tail_tip')) and lo <= 0.5:
                    m.rim(f, CYAN, 0.16)
    return m


def eyes_only(geo):
    """A young dragon's glow: only its eyes (its pale hide needs no help)."""
    w, h, bs = bones(geo)
    m = Mask(w, h)
    for b in bs:
        if b['name'].startswith('eye_'):
            for c in b['cubes']:
                for f in faces(c):
                    m.fill(f, OWN, 0.6)
    return m


def starred(mask, geo):
    """A Veilwing's glow: a dragon's, a little stronger, with faint stars strewn over its wing membranes (docs/22)."""
    m = copy.deepcopy(mask)
    m.px = [[(min(1.0, a * 1.4), c) for a, c in row] for row in m.px]  # it flies far off, against a dark sky
    rnd = random.Random(447)
    for b in bones(geo)[2]:
        for c in b.get('cubes', [])[1:]:
            lo, mid, hi = size(c)
            if not (b['name'].startswith(('wing_', 'vane_')) and lo <= 1.0 and hi >= 14):
                continue
            for n, x0, y0, x1, y1 in faces(c):
                if n in ('up', 'down') and x1 - x0 > 4 and y1 - y0 > 4:
                    for _ in range((x1 - x0) * (y1 - y0) // 28):
                        m.put(rnd.randrange(x0 + 1, x1 - 1), rnd.randrange(y0 + 1, y1 - 1), PALE, rnd.choice((0.35, 0.5, 0.9)))
    return m


def membrane(bone, i, cube):
    """Whether a Void Drifter cube is a membrane: its shell segments, fins and tail fan (scripts/look-textures.py fills them)."""
    lo, mid, hi = size(cube)
    if i == 0 and (bone.startswith('body') or bone == 'head'):
        return True
    return bone.startswith('fin') and hi >= 6 and lo < 0.75 or bone == 'tail_fan' and hi >= 5


def drifter():
    w, h, bs = bones('void_drifter.geo.json')
    m = Mask(w, h)
    for b in bs:
        n = b['name']
        for i, c in enumerate(b.get('cubes', [])):
            lo, mid, hi = size(c)
            fs = faces(c)
            if hi <= 0.65 and lo >= 0.5 and n.startswith('body'):
                for f in fs:  # the spots down its back
                    m.fill(f, PALE, 1.0)
            elif lo <= 0.4 and mid <= 0.5 and hi <= 2.0 and n.startswith('body'):
                for f in fs:  # the side lines
                    m.fill(f, PALE, 0.9)
            elif n.startswith('filament') and lo >= 0.85:
                for f in fs:  # lure tips
                    m.fill(f, PALE, 1.0)
            elif n.startswith('filament'):
                for f in fs:
                    m.fill(f, CYAN, 0.45)
            elif n.startswith('fin') and lo >= 0.75 and hi >= 6:
                for f in fs:  # a fin's leading edge
                    m.fill(f, CYAN, 0.6)
            elif n.startswith('fin') and hi >= 6:
                for f in fs:  # the membrane lights from within, brighter at its rim
                    m.veil(f, CYAN, 0.17, 0.28)
                    m.rim(f, CYAN, 0.34)
            elif n.startswith('fin'):
                for f in fs:
                    m.fill(f, CYAN, 0.5)
            elif n.startswith('body') and mid <= 1.6 and hi <= 1.8 and lo >= 1.1:
                for f in fs:  # dorsal knobs
                    m.fill(f, CYAN, 0.55)
            elif i == 0 and (n.startswith('body') or n == 'head'):
                for f in fs:  # each shell segment: a lit membrane and its rim
                    m.veil(f, CYAN, 0.13, 0.22)
                    m.rim(f, CYAN, 0.32)
            elif n == 'tail_fan':
                for f in fs:
                    m.veil(f, CYAN, 0.17, 0.28)
                    m.rim(f, CYAN, 0.38)
            elif n == 'head' and hi <= 1.0:
                for f in fs:  # its little eyes and teeth
                    m.fill(f, PALE, 0.8)
    return m


def slab(geo, base):
    """The Custodian's slab: light in the dark grooves of its face, faint on the rest of it."""
    w, h, bs = bones(geo)
    m, px = Mask(w, h), base.load()
    for b in bs:
        if b['name'] != 'slab':
            continue
        for c in b['cubes']:
            for f in faces(c):
                _, x0, y0, x1, y1 = f
                lum = {(x, y): sum(px[x, y][:3]) for y in range(y0, y1) for x in range(x0, x1)}
                if not lum:
                    continue
                mid = (min(lum.values()) + max(lum.values())) / 2
                for (x, y), v in lum.items():
                    m.put(x, y, VIOLET, 0.95 if v < mid else 0.12)
    return m


def keeper(base):
    """The Threshold Keeper's two glows: the chain and keystone at its wrist, and the Eye behind its visor."""
    w, h, bs = bones('threshold_keeper.geo.json')
    chain, eye = Mask(w, h), Mask(w, h)
    px = base.load()
    for b in bs:
        for c in b.get('cubes', []):
            for f in faces(c):
                _, x0, y0, x1, y1 = f
                if b['name'].startswith('chain_'):
                    chain.fill(f, GOLD, 0.5)
                elif b['name'] == 'keystone':
                    chain.rim(f, GOLD, 0.3)
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        r, g, bl, a = px[x, y]
                        if a and g > r + 25 and g > bl:  # the Eye's own green
                            eye.put(x, y, CYAN if (x + y) % 3 else PALE, 0.9)
                        elif a and bl > 200 and bl > g + 50 and b['name'] == 'keystone':  # its runes
                            chain.put(x, y, PALE, 0.7)
    return chain, eye


def main():
    import os
    os.makedirs(OUT, exist_ok=True)
    cluster = dragon('cluster_dragon.geo.json')
    wild = dragon('wild_dragon.geo.json')
    for mask, names in ((cluster, ['cluster_dragon', 'dragon_age/cluster_dragon_young', 'dragon_age/cluster_dragon_old']),
                        (wild, ['wild_dragon', 'dragon_age/wild_dragon_young', 'dragon_age/wild_dragon_old'])):
        for name in names:
            base = Image.open(TEX + name + '.png').convert('RGBA')
            mask.save(OUT + name.split('/')[-1] + '.png', base)
    starred(dragon('sky_dragon.geo.json'), 'sky_dragon.geo.json').save(OUT + 'sky_dragon.png', Image.open(TEX + 'sky_dragon.png').convert('RGBA'))
    eyes_only('young_dragon.geo.json').save(OUT + 'young_dragon.png', Image.open(TEX + 'young_dragon.png').convert('RGBA'))
    for name in ('wyrm', 'elder_wyrm', 'wyrm_shadow'):
        wyrm(name + '.geo.json').save(OUT + name + '.png', Image.open(TEX + name + '.png').convert('RGBA'))
    base = Image.open(TEX + 'threshold_keeper.png').convert('RGBA')
    for mask, name in zip(keeper(base), ('chain', 'eye')):
        mask.save(OUT + 'threshold_keeper_' + name + '.png', base)
    drifter().save(OUT + 'void_drifter.png', Image.open(TEX + 'void_drifter.png').convert('RGBA'))
    custodian = Image.open(TEX + 'custodian.png').convert('RGBA')
    slab('custodian.geo.json', custodian).save(OUT + 'custodian.png', custodian)


if __name__ == '__main__':
    main()
