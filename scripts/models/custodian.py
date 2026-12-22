#!/usr/bin/env python3
"""The Custodian (docs/19): a First its End City set rigid. Built on the First's own rig (geo/the_first.geo.json, its
role pieces left off) so the movements the two share match bone for bone, then grown over by the city:

  - purpur plates over the chest (two, hinged at their outer edges, so they swing open like doors on a violet seam),
    the back (a shulker-shell slab), both shoulders, both hips, both shins, the tabard and the crown of the head; each
    plate is a bone of its own (plate_*), so a clip can open it and the renderer can drop it as the Custodian comes
    loose (custodian/Custodian.PLATES, in the order they fall);
  - under each plate a glowing violet core (glow_*: the light that leaks out before it moves, and shows when it opens);
  - the right forearm thickened into a slab like a purpur pillar, its long fingers gone into the stone;
  - its joints sealed with the pale end-stone mortar of the city walls (elbows, knees, wrists, neck, shoulders);
  - small purpur nodules grown over it here and there, the way coral grows over a wreck, the halo shards included;
  - its head tipped to one side and set there (the head bone's rest rotation).

The First's texture is kept for the First's own cubes (its UVs too), recoloured: the dark body colder and greyer, its
plum armour gone to purpur, the bone mask to the city's mortar, and the cyan lines to a dim violet that glows a little
(custodian_glowmask.png). The new cubes are packed below it (v from 128) and painted with mobgen's materials.

Run from the repo root: python3 scripts/models/custodian.py (then python3 scripts/models/custodian_anims.py).
"""
import colorsys, copy, json, math, os, random, sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image

import mobgen
from mobgen import Material, Model, mix, clamp

ASSETS = mobgen.ASSETS
NAME = 'custodian'
FIRST_GEO = os.path.join(ASSETS, 'geo', 'the_first.geo.json')
FIRST_TEX = os.path.join(ASSETS, 'textures', 'entity', 'the_first.png')
TW, TOP = 128, 128  # the First's texture fills the top 128 rows; the new cubes go below

# ---------------------------------------------------------------- materials
PURPUR = (170, 124, 170)
PURPUR_DARK = (118, 82, 124)
PURPUR_LIGHT = (196, 156, 196)
MORTAR = (204, 200, 156)
MORTAR_DARK = (152, 146, 114)
SHELL = (139, 96, 143)
SHELL_DARK = (96, 62, 104)
CORE = (196, 118, 255)
CORE_HOT = (244, 210, 255)


def purpur_fn(cell=3, crack=0.05):
    """Purpur block: a grid of small tiles with darker grout and a lit upper-left edge on each tile."""
    def f(face, x, y, w, h, rng):
        gx, gy = x % cell, y % cell
        if gx == cell - 1 or gy == cell - 1:
            c = PURPUR_DARK
        elif gx == 0 or gy == 0:
            c = PURPUR_LIGHT
        else:
            c = PURPUR
        if rng.random() < crack:
            c = mix(c, (70, 46, 78), 0.6)
        if face not in ('up', 'down') and (x == 0 or x == w - 1 or y == h - 1) and w > 2 and h > 2:
            c = mix(c, (52, 32, 62), 0.55)  # a dark rim, so a plate reads against the purpur walls
        n = rng.uniform(-7, 7)
        k = 1.1 if face == 'up' else 0.78 if face == 'down' else 1.0
        return (c[0] * k + n, c[1] * k + n, c[2] * k + n, 255)
    return f


def pillar_fn():
    """Purpur pillar: vertical grooves down the sides, a ringed cap on the ends."""
    def f(face, x, y, w, h, rng):
        n = rng.uniform(-6, 6)
        if face in ('up', 'down'):
            d = max(abs(x - (w - 1) / 2), abs(y - (h - 1) / 2))
            c = PURPUR_DARK if int(d) % 2 == 0 and d > 0.6 else PURPUR
        else:
            c = PURPUR_DARK if x % 2 == 1 else PURPUR_LIGHT if x % 4 == 0 else PURPUR
            if y == 0 or y == h - 1:
                c = PURPUR_DARK
        return (c[0] + n, c[1] + n, c[2] + n, 255)
    return f


def mortar_fn():
    def f(face, x, y, w, h, rng):
        n = rng.uniform(-9, 9)
        c = MORTAR_DARK if rng.random() < 0.12 else MORTAR
        return (c[0] + n, c[1] + n, c[2] + n, 255)
    return f


def shell_fn():
    """Shulker shell: smooth purple with horizontal lighter bands and a dark rim."""
    def f(face, x, y, w, h, rng):
        n = rng.uniform(-5, 5)
        c = SHELL
        if face not in ('up', 'down') and y % 3 == 0:
            c = mix(SHELL, PURPUR_LIGHT, 0.35)
        if x == 0 or y == 0 or x == w - 1 or y == h - 1:
            c = mix(SHELL_DARK, (40, 24, 48), 0.4)
        return (c[0] + n, c[1] + n, c[2] + n, 255)
    return f


def core_glow(face, x, y, w, h):
    return (*CORE_HOT, 255) if (x + y) % 3 == 0 else (*CORE, 255)


M_PURPUR = Material((*PURPUR, 255), fn=purpur_fn())
M_PURPUR_BIG = Material((*PURPUR, 255), fn=purpur_fn(4, 0.08))
M_PILLAR = Material((*PURPUR, 255), fn=pillar_fn())
M_MORTAR = Material((*MORTAR, 255), fn=mortar_fn())
M_SHELL = Material((*SHELL, 255), fn=shell_fn())
M_CORE = Material((*CORE, 255), var=14, edge=0.1, glow_fn=core_glow,
                  fn=lambda face, x, y, w, h, rng: mix(CORE, CORE_HOT, 0.5 if (x + y) % 3 == 0 else 0.0) + (255,))
M_NODULE = Material((*PURPUR, 255), var=12, edge=0.3)

# Plates, in the order they fall as it comes loose (docs/19: over the ten days of decay): shins first, the crown last.
PLATES = ['plate_shin_left', 'plate_shin_right', 'plate_tabard', 'plate_hip_left', 'plate_hip_right', 'plate_back',
          'plate_shoulder_left', 'plate_shoulder_right', 'plate_chest_left', 'plate_chest_right', 'plate_head']


def build_new():
    """The city's growth over the First's frame, as a mobgen model (its own texture area, packed below the First's)."""
    m = Model(NAME, density=1.0)
    rng = random.Random(NAME)

    def plate(name, parent, pivot, cubes, core=None, core_parent=None):
        b = m.bone(name, parent, pivot)
        for o, s, mat in cubes:
            b.cube(o, s, mat)
        if core:
            g = m.bone('glow_' + name[len('plate_'):], core_parent or parent, pivot)
            for o, s in core:
                g.cube(o, s, M_CORE)
        return b

    # Chest: two plates hinged at their outer edges, a violet seam between them.
    plate('plate_chest_left', 'chest', [5.2, 38, -3.0], [
        ([0.25, 34.2, -3.7], [4.95, 8.4, 1.3], M_PURPUR_BIG),
        ([0.6, 41.0, -4.2], [4.3, 1.4, 0.7], M_PURPUR),
        ([3.6, 35.0, -4.1], [1.4, 3.0, 0.5], M_PURPUR),
    ], core=[([-4.2, 34.8, -3.05], [8.4, 7.4, 0.6])])
    plate('plate_chest_right', 'chest', [-5.2, 38, -3.0], [
        ([-5.2, 34.2, -3.7], [4.95, 8.4, 1.3], M_PURPUR_BIG),
        ([-4.9, 41.0, -4.2], [4.3, 1.4, 0.7], M_PURPUR),
        ([-5.0, 36.6, -4.1], [1.2, 2.4, 0.5], M_PURPUR),
    ])
    # Back: one broad slab of shulker shell, hinged at its top.
    plate('plate_back', 'chest', [0, 42.6, 3.4], [
        ([-4.5, 33.4, 2.7], [9.0, 9.2, 1.4], M_SHELL),
        ([-3.4, 38.0, 4.1], [2.6, 3.6, 0.8], M_PURPUR),
        ([1.2, 34.6, 4.1], [2.2, 2.4, 0.7], M_PURPUR),
    ], core=[([-4.0, 34.2, 2.45], [8.0, 8.0, 0.5])])
    # Shoulders: heavy purpur pauldrons with a spur.
    plate('plate_shoulder_left', 'upper_arm_left', [6.6, 42.2, 0], [
        ([4.9, 37.8, -2.5], [4.3, 4.8, 5.0], M_PURPUR_BIG),
        ([6.0, 42.6, -0.9], [1.8, 2.2, 1.8], M_PURPUR),
    ], core=[([5.4, 37.4, -1.6], [3.0, 0.6, 3.2])])
    plate('plate_shoulder_right', 'upper_arm_right', [-6.6, 42.2, 0], [
        ([-9.4, 37.6, -2.6], [4.6, 5.2, 5.2], M_PURPUR_BIG),
        ([-8.2, 42.8, -1.0], [2.0, 2.6, 2.0], M_PURPUR),
        ([-9.9, 39.4, -1.2], [0.8, 2.2, 2.4], M_PURPUR),
    ], core=[([-8.6, 37.2, -1.6], [3.2, 0.6, 3.2])])
    # Hips: plates down the front of each thigh, hinged at the top.
    plate('plate_hip_left', 'thigh_left', [2.7, 25, -2.0], [
        ([1.0, 16.2, -2.5], [3.4, 8.8, 1.1], M_PURPUR_BIG),
        ([3.9, 18.0, -1.8], [0.8, 5.0, 2.6], M_PURPUR),
    ], core=[([1.3, 16.8, -1.85], [2.8, 7.6, 0.4])])
    plate('plate_hip_right', 'thigh_right', [-2.7, 25, -2.0], [
        ([-4.4, 16.2, -2.5], [3.4, 8.8, 1.1], M_PURPUR_BIG),
        ([-4.7, 18.0, -1.8], [0.8, 5.0, 2.6], M_PURPUR),
    ], core=[([-4.1, 16.8, -1.85], [2.8, 7.6, 0.4])])
    # Shins: greaves of purpur.
    plate('plate_shin_left', 'shin_left', [2.65, 11.5, -2.0], [
        ([1.2, 3.4, -2.3], [2.9, 7.8, 1.1], M_PURPUR),
    ], core=[([1.7, 3.8, -1.5], [2.0, 6.8, 0.35])])
    plate('plate_shin_right', 'shin_right', [-2.65, 11.5, -2.0], [
        ([-4.1, 3.4, -2.3], [2.9, 7.8, 1.1], M_PURPUR),
    ], core=[([-3.7, 3.8, -1.5], [2.0, 6.8, 0.35])])
    # The tabard set into a shell slab.
    plate('plate_tabard', 'tabard_front', [0, 27, -3.0], [
        ([-2.9, 13.4, -3.6], [5.8, 13.2, 0.9], M_SHELL),
        ([-1.6, 11.6, -3.5], [3.2, 1.8, 0.8], M_PURPUR),
    ], core=[([-2.4, 14.0, -3.0], [4.8, 11.5, 0.3])])
    # The crown: a purpur crust over the top of the head and down its high side.
    plate('plate_head', 'head', [0, 56.0, 0], [
        ([-3.0, 55.0, -3.3], [6.0, 2.0, 6.4], M_PURPUR),
        ([2.3, 49.5, -2.9], [1.3, 5.6, 5.0], M_PURPUR),
        ([-1.5, 56.8, -1.6], [2.6, 1.4, 2.6], M_PURPUR),
    ], core=[([-2.2, 54.6, -2.4], [4.4, 0.5, 4.6])])

    # The slab arm: the right forearm thickened into a purpur pillar, the hand gone into its foot.
    slab = m.bone('slab', 'forearm_right', [-7.2, 27.5, 0])
    slab.cube([-9.9, 10.5, -2.5], [4.6, 15.0, 5.0], M_PILLAR)
    slab.cube([-10.2, 24.6, -2.8], [5.2, 1.6, 5.6], M_PURPUR)
    slab.cube([-10.2, 9.0, -2.8], [5.2, 1.6, 5.6], M_PURPUR)
    slab.cube([-10.4, 14.0, -1.2], [0.6, 6.0, 2.4], M_CORE)  # a crack down its outer face, lit

    # Mortar: every joint sealed with the city's pale mortar.
    for parent, o, s in (
            ('neck', [-1.7, 42.2, -1.7], [3.4, 1.9, 3.4]),
            ('forearm_left', [5.9, 25.6, -1.4], [2.9, 2.2, 2.9]),
            ('hand_left', [6.1, 13.1, -1.7], [2.7, 1.5, 3.3]),
            ('shin_left', [1.25, 11.7, -1.7], [3.0, 2.2, 3.2]),
            ('shin_right', [-4.25, 11.7, -1.7], [3.0, 2.2, 3.2]),
            ('foot_left', [1.4, 1.6, -1.6], [2.6, 1.0, 3.0]),
            ('foot_right', [-4.0, 1.6, -1.6], [2.6, 1.0, 3.0]),
            ('pelvis', [-4.6, 25.2, -2.6], [9.2, 1.4, 5.2]),
            ('upper_arm_left', [5.4, 27.0, -1.4], [2.6, 1.4, 2.8]),
            ('upper_arm_right', [-8.0, 27.0, -1.4], [2.6, 1.4, 2.8])):
        b = next((x for x in m.bones if x.name == 'mortar_' + parent), None) or m.bone('mortar_' + parent, parent, [0, 0, 0])
        b.cube(o, s, M_MORTAR)

    # Nodules: small purpur growths on the frame, the halo shards too.
    for parent, centre in (('upper_arm_left', [7.6, 33.0, -0.4]), ('forearm_left', [7.9, 20.0, 0.6]),
                           ('thigh_left', [3.9, 22.0, 1.2]), ('thigh_right', [-1.4, 14.5, 1.2]),
                           ('torso', [2.3, 31.0, -1.3]), ('pelvis', [-3.6, 24.4, 2.0]),
                           ('halo_1', [5.6, 57.8, 4.5]), ('halo_2', [2.8, 61.2, 4.8]), ('halo_3', [-2.4, 58.0, 4.8]),
                           ('halo_4', [-6.2, 54.8, 4.5]), ('neck', [0.9, 45.0, 1.0]), ('foot_left', [3.6, 2.2, 1.0])):
        b = next((x for x in m.bones if x.name == 'growth_' + parent), None) or m.bone('growth_' + parent, parent, [0, 0, 0])
        s = rng.uniform(1.0, 1.7)
        b.cube([centre[0] - s / 2, centre[1] - s / 2, centre[2] - s / 2], [s, s * rng.uniform(0.8, 1.4), s], M_NODULE,
               rotation=[rng.uniform(-30, 30), rng.uniform(0, 45), rng.uniform(-30, 30)], pivot=list(centre))
    return m


# ---------------------------------------------------------------- the First's texture, set and recoloured
# The First's bone mask and bone pieces become the city's aged stone: a weathered purpur-grey, darker than the purpur
# plates and far from the old cream, so the face reads as old stone set rigid (End Stone, purpur and obsidian tones).
STONE = (128, 112, 134)
STONE_DARK = (62, 52, 74)
STONE_LIGHT = (156, 140, 160)
STONE_PIT = (40, 32, 52)
SEAM = (112, 70, 160)
SEAM_GLOW = (170, 104, 236, 90)  # fainter than the cores and the old cyan lines
# the mask's face (the First's texture at 49..53, 30..38): a crack carved down its middle and one across under the eyes
MASK_SEAM = {(51, y) for y in range(31, 38)} | {(50, 34), (52, 34)}


def _hash(x, y):
    """A fixed per-texel value in 0..1 (the weathering), the same on every run."""
    v = (x * 73856093) ^ (y * 19349663) ^ 0x5bd1e995
    v = (v ^ (v >> 13)) * 0x2545F491 & 0xFFFFFFFF
    return ((v ^ (v >> 16)) & 0xFFFF) / 65535.0


def recolour(px, x=0, y=0):
    r, g, b, a = px
    if a == 0:
        return px, None
    h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
    hd = h * 360
    if s > 0.3 and 160 <= hd <= 205 and l > 0.1:  # the cyan lines: a dim violet, glowing a little
        k = min(1.0, l * 1.3)
        c = mix((92, 52, 128), (176, 112, 220), k)
        return (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255), (176, 112, 232, 150)
    if (l > 0.62 and s < 0.35) or (l > 0.35 and s < 0.4 and 20 <= hd <= 75):
        # the bone mask and bone pieces (and their shaded sides): aged stone of the city, a weathered dark purpur-grey,
        # the First's own shading kept, pitted and cracked, a faint violet seam carved down the mask's face
        t = min(1.0, max(0.0, (l - 0.35) / 0.55))
        c = mix(STONE_DARK, STONE, t)
        k = _hash(x, y)
        if k < 0.12:
            c = mix(c, STONE_PIT, 0.55)  # pits and cracks
        elif k > 0.9:
            c = mix(c, STONE_LIGHT, 0.4)  # worn high spots
        if (x, y) in MASK_SEAM:
            return (SEAM[0], SEAM[1], SEAM[2], 255), SEAM_GLOW
        n = (k - 0.5) * 10
        return (clamp(c[0] + n), clamp(c[1] + n), clamp(c[2] + n), 255), None
    if 250 <= hd <= 300 and s > 0.18 and l > 0.22:  # plum armour: gone over to purpur
        c = mix(PURPUR_DARK, PURPUR, min(1.0, (l - 0.2) / 0.3))
        return (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255), None
    # the dark body: colder, greyer, a little lighter so the set frame reads against the purpur
    grey = (r + g + b) / 3
    c = (grey * 0.55 + r * 0.45 + 10, grey * 0.6 + g * 0.4 + 6, grey * 0.5 + b * 0.5 + 16)
    return (clamp(c[0]), clamp(c[1]), clamp(c[2]), 255), None


def main():
    first = json.load(open(FIRST_GEO))
    fg = first['minecraft:geometry'][0]
    bones = [copy.deepcopy(b) for b in fg['bones'] if not b['name'].startswith('role_')]
    for b in bones:
        if b['name'] == 'head':
            b['rotation'] = [6, 0, -17]  # tipped to one side, and set there
        if b['name'] == 'hand_right':
            b['cubes'] = b['cubes'][:1]  # the long fingers are gone into the slab

    m = build_new()
    # Pack the new cubes into their own area (128 wide), painted by mobgen.
    boxes = []
    for b in m.bones:
        for c in b.cubes:
            w, h, d = m._sizes(c)
            boxes.append((c, 2 * d + 2 * w, d + h))
    placed, ok = Model._shelf(boxes, TW, 1024)
    assert ok
    for c, x, y, w, h in placed:
        c.uv = (x, y)
    nh = max(y + h for (_, x, y, w, h) in placed)
    img_new, glow_new = m._paint(TW, nh)
    new_geo = m.geo(TW, nh)['minecraft:geometry'][0]['bones']
    for b in new_geo:
        for c in b.get('cubes', []):
            for f in c['uv'].values():
                f['uv'] = [f['uv'][0], f['uv'][1] + TOP]
    th = TOP + nh
    th2 = 16
    while th2 < th:
        th2 *= 2

    src = Image.open(FIRST_TEX).convert('RGBA')
    tex = Image.new('RGBA', (TW, th2), (0, 0, 0, 0))
    glow = Image.new('RGBA', (TW, th2), (0, 0, 0, 0))
    sp, tp, gp = src.load(), tex.load(), glow.load()
    for y in range(TOP):
        for x in range(TW):
            c, gl = recolour(sp[x, y], x, y)
            tp[x, y] = c
            if gl:
                gp[x, y] = gl
    tex.paste(img_new, (0, TOP))
    if glow_new:
        glow.paste(glow_new, (0, TOP), glow_new)

    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.' + NAME, 'texture_width': TW, 'texture_height': th2,
                        'visible_bounds_width': 3, 'visible_bounds_height': 4.5, 'visible_bounds_offset': [0, 2, 0]},
        'bones': bones + new_geo}]}
    with open(os.path.join(ASSETS, 'geo', NAME + '.geo.json'), 'w') as f:
        json.dump(geo, f, indent='\t')
    tex.save(os.path.join(ASSETS, 'textures', 'entity', NAME + '.png'))
    glow.save(os.path.join(ASSETS, 'textures', 'entity', NAME + '_glowmask.png'))
    names = [b['name'] for b in bones + new_geo]
    missing = [p for p in PLATES if p not in names]
    assert not missing, missing
    print('%s: %d bones (%d new), texture %dx%d, plates %s' % (NAME, len(names), len(new_geo), TW, th2, ', '.join(PLATES)))


if __name__ == '__main__':
    main()
