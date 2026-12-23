#!/usr/bin/env python3
"""Charged chorus: the glowing buds a crafted hive's Crawlers charge and the two fruits they give.

Usage: python3 scripts/charged-chorus.py <vanilla-assets-root>
(vanilla root = an unzipped client-extra jar's assets/minecraft). Everything is drawn over the mod's own ripe bud and
fruit textures, so run it again after those change, then packs/endoverhaul3d/gen/build.py."""
import json, os, sys
from PIL import Image

VAN = sys.argv[1]
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul')
TEX = os.path.join(A, 'textures')
# Deep, bright and core of the light in each type: abyss cyan, and unstable chorus's own hot pink.
GLOW = {'stabilised': [(24, 138, 142), (63, 230, 210), (226, 255, 250)], 'unstable': [(214, 44, 150), (255, 120, 205), (255, 232, 248)]}
# The light on a bud: its middle, four arms and what has run out along its cracks (2 core, 1 bright, 0 deep).
BUD = {}
for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
    BUD[x, y] = 2
for x, y in ((7, 6), (8, 6), (7, 9), (8, 9), (6, 7), (6, 8), (9, 7), (9, 8), (8, 5), (7, 10), (5, 8), (10, 7)):
    BUD[x, y] = 1
for x, y in ((8, 4), (9, 3), (9, 2), (10, 3), (7, 11), (6, 12), (6, 13), (5, 12), (4, 8), (3, 9), (2, 9), (3, 10), (11, 7), (12, 6), (13, 6), (12, 5)):
    BUD[x, y] = 0
# The split in the fruit's skin, and the light in it.
FRUIT = {(8, 6): 0, (8, 7): 1, (9, 8): 2, (8, 9): 2, (7, 10): 2, (8, 11): 2, (9, 12): 1, (9, 13): 0, (6, 9): 1, (5, 8): 0, (10, 10): 1, (11, 9): 1, (12, 8): 0,
         (9, 7): 0, (10, 8): 0, (9, 9): 0, (7, 9): 1, (8, 10): 1, (6, 10): 0, (7, 11): 0, (9, 11): 0, (10, 9): 0, (11, 10): 0, (7, 8): 0}


def paint(im, marks, stops):
    for (x, y), k in marks.items():
        im.putpixel((x, y), (*stops[k], 255))
    return im


def save_json(path, obj):
    with open(os.path.join(A, path), 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


template = json.load(open(os.path.join(VAN, 'models/block/template_chorus_flower.json')))
for kind, stops in GLOW.items():
    flower = f'{kind}_chorus_flower'
    paint(Image.new('RGBA', (16, 16)), BUD, stops).save(os.path.join(TEX, f'block/{flower}_charged_glow.png'))
    fruit = Image.open(os.path.join(TEX, f'item/{kind}_chorus_fruit.png')).convert('RGBA')
    paint(fruit, {p: k for p, k in FRUIT.items() if fruit.getpixel(p)[3]}, stops).save(os.path.join(TEX, f'item/charged_{kind}_chorus_fruit.png'))
    # Vanilla's flower, with the light laid a hair over its five petals' faces at full brightness.
    elements = [dict(e) for e in template['elements']]
    for e in template['elements']:
        faces = {d: {'uv': f['uv'], 'texture': '#glow'} for d, f in e['faces'].items() if f['texture'] == '#texture'}
        if faces:
            elements.append({'from': [c - 0.02 for c in e['from']], 'to': [c + 0.02 for c in e['to']], 'shade': False,
                             'neoforge_data': {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}, 'faces': faces})
    save_json(f'models/block/{flower}_charged.json', {
        'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
        'textures': {'bottom': template['textures']['bottom'], 'particle': '#texture', 'texture': f'endoverhaul:block/{flower}_ripe', 'glow': f'endoverhaul:block/{flower}_charged_glow'},
        'elements': elements})
    variants = {f'age={a},charged=false': {'model': f'endoverhaul:block/{flower}' + ('_ripe' if a == 5 else '')} for a in range(6)}
    variants['charged=true'] = {'model': f'endoverhaul:block/{flower}_charged'}
    save_json(f'blockstates/{flower}.json', {'variants': variants})
    save_json(f'models/item/charged_{kind}_chorus_fruit.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'endoverhaul:item/charged_{kind}_chorus_fruit'}})
