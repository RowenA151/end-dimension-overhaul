#!/usr/bin/env python3
"""The First's urn (2026-12-22): the pale End Stone urn that stands in End ruins instead of vanilla's terracotta pot,
whose orange is the Nether's colour (docs/THEME.md). Texture, model, blockstate, loot table and recipe. Re-runnable."""
import json
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources')
A, D = f'{ROOT}/assets/endoverhaul', f'{ROOT}/data/endoverhaul'


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(obj, indent=2) + '\n')


# ---- texture: one 16x16 sheet. Rows 0-1 lip, 2-3 neck, 4-15 body, from End Stone's pale yellows, a purpur glaze band
# with the First's step pattern, and one abyss cyan eye on the front (columns 6-9 of the body).
PALE = [(238, 243, 184), (226, 231, 171), (218, 222, 158), (205, 209, 146), (187, 190, 130), (160, 162, 110)]
GLAZE = [(178, 134, 178), (157, 113, 157), (128, 88, 130), (94, 62, 100)]
rng = random.Random(1222)
im = Image.new('RGBA', (16, 16))
px = im.load()
for y in range(16):
    for x in range(16):
        # lit from the upper left, darker to the foot and the right edge
        shade = 1.2 + (y - 4) * 0.16 + (x > 12) * 0.8 - (x < 3) * 0.5 + rng.uniform(-0.7, 0.7)
        if y < 2:
            shade = 0.2 + y * 1.6 + rng.uniform(-0.3, 0.3)
        elif y < 4:
            shade = 4.2 + (y - 2) * 0.6
        px[x, y] = PALE[max(0, min(5, round(shade)))] + (255,)
for x in range(16):
    px[x, 6] = GLAZE[3] + (255,)
    px[x, 11] = GLAZE[3] + (255,)
    for y in range(7, 11):  # steps, two wide, climbing and falling
        up = [3, 2, 1, 0, 0, 1, 2, 3][(x // 1) % 8]
        px[x, y] = (GLAZE[0] if (y - 7) == up else GLAZE[1] if (y - 7) > up else GLAZE[2]) + (255,)
eye = Image.new('RGBA', (16, 16))
eye.paste(im)
ex = eye.load()
for x in range(5, 11):
    for y in range(6, 12):
        ex[x, y] = GLAZE[3] + (255,)
for x, y, c in ((7, 7, 0), (8, 7, 0), (6, 8, 0), (9, 8, 0), (6, 9, 1), (9, 9, 1), (7, 10, 1), (8, 10, 1)):
    ex[x, y] = PALE[c * 2 + 1] + (255,)
for x, y, c in ((7, 8, (166, 247, 236)), (8, 8, (63, 230, 210)), (7, 9, (63, 230, 210)), (8, 9, (38, 170, 160))):
    ex[x, y] = c + (255,)
top = Image.new('RGBA', (16, 16))
tp = top.load()
for y in range(16):
    for x in range(16):
        d = max(abs(x - 7.5), abs(y - 7.5))
        c = (24, 16, 32) if d < 2 else (52, 38, 62) if d < 3 else PALE[1 if d < 4 else 4 if d < 5 else 2 if d < 6 else 3]
        if 3 <= d and rng.random() < 0.2:
            c = PALE[3]
        tp[x, y] = c + (255,)
for name, t in (('side', im), ('front', eye), ('top', top)):
    t.save(f'{A}/textures/block/first_urn_{name}.png')


# ---- model: foot, body, shoulder, neck and lip
def box(x0, y0, y1, rows, top_face=True, front=False):
    x1 = 16 - x0
    faces = {}
    for f in ('north', 'south', 'west', 'east'):
        faces[f] = {'uv': [x0, rows[0], x1, rows[1]], 'texture': '#front' if front and f == 'north' else '#side'}
    faces['up'] = {'uv': [x0, x0, x1, x1], 'texture': '#top'}
    faces['down'] = {'uv': [x0, x0, x1, x1], 'texture': '#foot'}
    return {'from': [x0, y0, x0], 'to': [x1, y1, x1], 'faces': faces}


w(f'{A}/models/block/first_urn.json', {'parent': 'minecraft:block/block', 'textures': {
    'side': 'endoverhaul:block/first_urn_side', 'front': 'endoverhaul:block/first_urn_front', 'top': 'endoverhaul:block/first_urn_top',
    'foot': 'minecraft:block/end_stone_bricks', 'particle': 'endoverhaul:block/first_urn_side'},
    'elements': [box(4, 0, 1, (14, 15)), box(3, 1, 3, (13, 15)), box(2, 3, 11, (4, 12), front=True), box(3, 11, 12, (4, 5)),
                 box(5, 12, 14, (2, 4)), box(4, 14, 16, (0, 2))]})
w(f'{A}/models/item/first_urn.json', {'parent': 'endoverhaul:block/first_urn'})
w(f'{A}/blockstates/first_urn.json', {'variants': {
    f'facing={f}': {'model': 'endoverhaul:block/first_urn', **({'y': r} if r else {})} for f, r in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})

# ---- broken by a tool it shatters into End Cobblestone, as a pot does into bricks; by hand it comes away whole
CRACKED = {'condition': 'minecraft:block_state_property', 'block': 'endoverhaul:first_urn', 'properties': {'cracked': 'true'}}
w(f'{D}/loot_table/blocks/first_urn.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{
    'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': 'endoverhaul:end_cobblestone', 'conditions': [CRACKED],
         'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}]},
        {'type': 'minecraft:item', 'name': 'endoverhaul:first_urn'}]}]}], 'random_sequence': 'endoverhaul:blocks/first_urn'})
w(f'{D}/recipe/first_urn.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': 'endoverhaul:end_cobblestone'}},
                                 'pattern': [' # ', '# #', ' # '], 'result': {'count': 1, 'id': 'endoverhaul:first_urn'}})
print('ok')
