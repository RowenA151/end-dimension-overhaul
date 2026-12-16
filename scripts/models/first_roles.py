#!/usr/bin/env python3
"""Adds each First role's own pieces to the First's model, the way villager professions dress one villager body.

Every role gets a few bones named role_<role>_<n>, hung off the body's own bones so they move with its animations;
client/TheFirstRenderer shows only the wearer's. All roles share the unused rows at the bottom of the 128x128 texture
(y >= 104): each role's pieces are painted there on that role's own texture, so the same UVs carry different art.

  Wellkeeper: a circlet with two horns and a lit gem, a wide collar, a vessel of First Liquid on its chest.
  Mender:     a brace on the right forearm with two lattice shards, an eye lens on a strap, a tool belt.
  Gatherer:   a basket of woven chorus husk on its back with gathered orbs, a strap across the chest, a hip sack.
  Wayfinder:  a scarf with a trailing end, a mote lantern hung from the left hand, a rolled chart on its back.
  Mourner:    a veil over the lower face, a cap and a shroud down its back.
  Elder:      long chin tendrils, extra crest spines, an outer ring of halo shards, a longer tabard.

Idempotent: strips any role_ bones and repaints the rows before adding them. Run from the repo root:
python3 scripts/models/first_roles.py
"""
import json, math, os, random
from PIL import Image

ASSETS = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'endoverhaul')
GEO = os.path.join(ASSETS, 'geo', 'the_first.geo.json')
TEX = os.path.join(ASSETS, 'textures', 'entity', 'the_first%s.png')
ROW0, TW, TH = 104, 128, 128
BACKGROUND = (15, 27, 36, 255)

# Materials: (base colour, noise, stripe colour or None, stripe period, lit)
DARK = ((26, 20, 44), 5, None, 0)
PLUM = ((74, 50, 104), 7, (98, 70, 132), 3)
BONE = ((220, 213, 192), 6, (190, 180, 156), 4)
CYAN = ((70, 226, 232), 10, (190, 250, 250), 3)
# Nothing of the First's is wood or leather (there are no trees or cattle in the End): baskets and sacks are woven
# chorus husk, in the Chorus Planks' own greyed purples, and straps are twisted chorus fibre.
WEAVE = ((152, 132, 157), 8, (108, 88, 113), 2)
STRAP = ((56, 40, 68), 5, None, 0)
ORB = ((176, 240, 96), 14, (236, 255, 170), 2)
VEIL = ((14, 10, 22), 3, (30, 22, 44), 2)
SHROUD = ((20, 16, 30), 4, (36, 28, 52), 5)
PALE = ((244, 240, 236), 5, (206, 200, 196), 5)
PARCH = ((206, 190, 150), 6, (160, 140, 104), 3)
TEAL = ((28, 86, 88), 6, (44, 120, 120), 3)


def c(origin, size, mat, rot=None, pivot=None):
    return {'origin': origin, 'size': size, 'mat': mat, 'rot': rot, 'pivot': pivot}


# role -> list of (parent bone, pivot, cubes)
ROLES = {
    'wellkeeper': [
        ('head', [0, 55, 0], [
            c([-3.2, 55.0, -3.7], [6.4, 1.2, 6.3], BONE),
            c([-3.5, 56.2, -0.7], [0.8, 4.2, 1.4], BONE, [0, 0, 10], [-3.1, 56.2, 0]),
            c([2.7, 56.2, -0.7], [0.8, 4.2, 1.4], BONE, [0, 0, -10], [3.1, 56.2, 0]),
            c([-0.8, 54.9, -4.2], [1.6, 1.6, 0.6], CYAN),
        ]),
        ('chest', [0, 41, 0], [
            c([-5.3, 41.3, -3.3], [10.6, 1.2, 6.6], PLUM),
            c([-0.2, 34.0, -3.6], [0.4, 3.4, 0.4], STRAP),
            c([-0.6, 33.0, -4.0], [1.2, 1.0, 1.0], BONE),
            c([-1.3, 30.0, -4.4], [2.6, 3.0, 1.8], CYAN),
        ]),
    ],
    'mender': [
        ('forearm_right', [-7.2, 18, 0], [
            c([-8.7, 15.5, -1.6], [3.0, 6.5, 3.2], DARK),
            c([-8.9, 21.0, -1.8], [3.4, 1.0, 3.6], BONE),
            c([-9.3, 11.0, -0.9], [0.6, 7.0, 0.7], CYAN),
            c([-9.3, 12.5, 0.4], [0.6, 5.5, 0.7], CYAN),
        ]),
        ('head', [0, 51, 0], [
            c([-2.9, 50.6, -3.6], [5.8, 0.7, 6.0], STRAP),
            c([-2.2, 49.9, -4.3], [1.9, 1.9, 0.6], CYAN),
        ]),
        ('pelvis', [0, 26, 0], [
            c([-4.6, 25.4, -2.8], [9.2, 1.4, 5.6], STRAP),
            c([-5.9, 22.6, -1.6], [1.5, 3.4, 3.2], WEAVE),
            c([4.4, 23.2, -1.3], [1.4, 2.8, 2.6], WEAVE),
            c([-2.6, 24.6, 2.7], [5.2, 2.2, 1.5], PARCH),
        ]),
    ],
    'gatherer': [
        ('chest', [0, 36, 3], [
            c([-3.5, 32.0, 3.2], [7.0, 8.0, 4.0], WEAVE),
            c([-3.9, 39.6, 2.9], [7.8, 1.0, 4.6], STRAP),
            c([-2.2, 40.4, 3.9], [1.8, 1.8, 1.8], ORB),
            c([0.6, 40.2, 4.9], [1.5, 1.5, 1.5], ORB),
            c([0.9, 40.5, 3.3], [1.2, 1.2, 1.2], ORB),
            c([-0.6, 33.6, -3.4], [1.2, 9.6, 0.4], STRAP, [0, 0, 38], [0, 38.4, -3.2]),
        ]),
        ('pelvis', [0, 26, 0], [
            c([4.1, 22.4, -1.7], [1.9, 3.8, 3.4], WEAVE),
            c([4.0, 25.8, -1.8], [2.1, 0.7, 3.6], STRAP),
        ]),
    ],
    'wayfinder': [
        ('chest', [0, 42, 0], [
            c([-3.7, 42.4, -3.1], [7.4, 1.9, 6.2], TEAL),
            c([1.1, 33.5, 3.3], [2.2, 9.5, 0.5], TEAL, [-6, 0, 0], [2.2, 43, 3.3]),
            c([-4.2, 35.6, 3.3], [1.7, 1.7, 5.8], PARCH, [0, 90, 20], [-3.3, 36.4, 4.2]),
        ]),
        ('hand_left', [7.4, 9, -2], [
            c([7.2, 5.8, -2.4], [0.4, 4.2, 0.4], STRAP),
            c([6.2, 5.2, -3.4], [2.4, 0.6, 2.4], DARK),
            c([6.6, 2.4, -3.0], [1.6, 2.8, 1.6], CYAN),
            c([6.2, 1.8, -3.4], [2.4, 0.6, 2.4], DARK),
        ]),
    ],
    'mourner': [
        ('head', [0, 52, 0], [
            c([-2.6, 45.2, -4.5], [5.2, 7.0, 0.4], VEIL),
            c([-3.0, 55.7, -3.8], [6.0, 0.6, 6.3], SHROUD),
            c([-3.0, 44.0, 2.3], [6.0, 12.0, 0.5], SHROUD),
        ]),
        ('chest', [0, 41, 3.3], [
            c([-4.4, 19.0, 3.3], [8.8, 22.0, 0.5], SHROUD),
            c([-4.7, 40.4, 3.0], [9.4, 1.4, 1.0], VEIL),
        ]),
    ],
    'elder': [
        ('head', [0, 47, -3], [
            c([-1.4, 39.6, -3.7], [0.7, 6.4, 0.5], PALE),
            c([-0.35, 38.0, -3.8], [0.7, 8.0, 0.5], PALE),
            c([0.7, 39.6, -3.7], [0.7, 6.4, 0.5], PALE),
            c([-0.35, 37.2, -3.85], [0.7, 0.8, 0.6], CYAN),
            c([-0.4, 56.0, 0.8], [0.8, 5.5, 1.2], PALE, [38, 0, 0], [0, 56, 1.4]),
            c([-0.4, 55.0, 1.2], [0.8, 4.0, 1.0], PALE, [62, 0, 0], [0, 55, 1.7]),
        ]),
        ('halo', [0, 56, 4.5], [
            c([-9.3, 57.4, 4.3], [1.3, 1.3, 0.4], CYAN, [0, 0, 45], [-8.65, 58.05, 4.5]),
            c([8.0, 57.4, 4.3], [1.3, 1.3, 0.4], CYAN, [0, 0, 45], [8.65, 58.05, 4.5]),
            c([-5.6, 62.0, 4.3], [1.3, 1.3, 0.4], CYAN, [0, 0, 45], [-4.95, 62.65, 4.5]),
            c([4.3, 62.0, 4.3], [1.3, 1.3, 0.4], CYAN, [0, 0, 45], [4.95, 62.65, 4.5]),
            c([-0.65, 63.6, 4.3], [1.3, 1.3, 0.4], CYAN, [0, 0, 45], [0, 64.25, 4.5]),
        ]),
        ('tabard_front', [0, 14, -2.7], [
            c([-1.9, 6.5, -2.85], [3.8, 6.5, 0.4], PALE),
            c([-1.2, 4.5, -2.9], [2.4, 2.2, 0.4], CYAN),
        ]),
    ],
}


def tex_size(s):
    return [max(1, int(math.ceil(v - 1e-6))) for v in s]


def pack(cubes):
    """Shelf-packs each cube's strip (north, south, east, west, up, down side by side) into the free rows."""
    strips = []
    for cu in cubes:
        w, h, d = tex_size(cu['size'])
        strips.append((cu, 4 * w + 2 * d, max(h, d)))
    x, y, rowh = 0, ROW0, 0
    for cu, sw, sh in sorted(strips, key=lambda s: -s[2]):
        if x + sw > TW:
            x, y, rowh = 0, y + rowh, 0
        cu['uv'] = (x, y)
        x += sw
        rowh = max(rowh, sh)
    if y + rowh > TH:
        raise SystemExit(f'role pieces need {y + rowh - ROW0} rows, only {TH - ROW0} free')


def faces(cu):
    w, h, d = tex_size(cu['size'])
    u, v = cu['uv']
    return {'north': (u, v, w, h), 'south': (u + w, v, w, h), 'east': (u + 2 * w, v, d, h),
            'west': (u + 2 * w + d, v, d, h), 'up': (u + 2 * w + 2 * d, v, w, d), 'down': (u + 3 * w + 2 * d, v, w, d)}


def geo_cube(cu):
    uv = {}
    for name, (x, y, w, h) in faces(cu).items():
        uv[name] = {'uv': [x + w, y + h], 'uv_size': [-w, -h]} if name in ('up', 'down') else {'uv': [x, y], 'uv_size': [w, h]}
    out = {'origin': cu['origin'], 'size': cu['size']}
    if cu['rot']:
        out['pivot'], out['rotation'] = cu['pivot'], cu['rot']
    out['uv'] = uv
    return out


def paint(img, role, cubes):
    px = img.load()
    for i, cu in enumerate(cubes):
        base, noise, stripe, every = cu['mat']
        rng = random.Random(f'{role}/{i}')
        for name, (x0, y0, w, h) in faces(cu).items():
            shade = {'up': 1.1, 'down': 0.72, 'east': 0.9, 'west': 0.9, 'south': 0.84}.get(name, 1.0)
            for y in range(h):
                for x in range(w):
                    col = stripe if stripe and every and (y if name not in ('up', 'down') else x) % every == every - 1 else base
                    k = shade * (0.86 if min(w, h) > 2 and (x in (0, w - 1) or y in (0, h - 1)) else 1.0)
                    n = rng.randint(-noise, noise)
                    px[x0 + x, y0 + y] = tuple(max(0, min(255, int(ch * k + n))) for ch in col) + (255,)


def main():
    doc = json.load(open(GEO))
    geom = doc['minecraft:geometry'][0]
    bones = [b for b in geom['bones'] if not b['name'].startswith('role_')]
    names = {b['name'] for b in bones}
    for role, groups in ROLES.items():
        cubes = [cu for _, _, cs in groups for cu in cs]
        pack(cubes)
        for n, (parent, pivot, cs) in enumerate(groups):
            assert parent in names, parent
            bones.append({'name': f'role_{role}_{n}', 'parent': parent, 'pivot': pivot, 'cubes': [geo_cube(cu) for cu in cs]})
        img = Image.open(TEX % ('_' + role)).convert('RGBA')
        assert img.size == (TW, TH)
        img.paste(BACKGROUND, (0, ROW0, TW, TH))
        paint(img, role, cubes)
        img.save(TEX % ('_' + role))
    geom['bones'] = bones
    with open(GEO, 'w') as f:
        json.dump(doc, f, indent='\t')
        f.write('\n')
    print('the_first: %d bones, roles %s' % (len(bones), ', '.join(ROLES)))


if __name__ == '__main__':
    main()
