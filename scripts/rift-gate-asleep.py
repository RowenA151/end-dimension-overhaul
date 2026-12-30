#!/usr/bin/env python3
"""The sleeping Rift Gate (docs/06): the uncracked gate's textures with the lit frame gone out, one model, and the block states."""
import json, os
from PIL import Image

A = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul')
for face in ('side', 'top'):
    im = Image.open(f'{A}/textures/block/rift_gate_core_{face}_0.png').convert('RGBA')
    glow = Image.open(f'{A}/textures/block/rift_gate_core_{face}_glow.png').convert('RGBA')
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = im.getpixel((x, y))
            lit = glow.getpixel((x, y % glow.height))[3] > 0
            grey = (r * 3 + g * 5 + b * 2) / 10
            keep, dim = (0.35, 0.42) if lit else (0.6, 0.72)  # the frame goes out; the stone only loses some colour
            im.putpixel((x, y), tuple(round((grey + (c - grey) * keep) * dim) for c in (r, g, b)) + (a,))
    im.save(f'{A}/textures/block/rift_gate_core_{face}_asleep.png')
m = json.load(open(f'{A}/models/block/rift_gate_0.json'))
m['credit'] = 'End Overhaul (scripts/rift-gate-asleep.py)'
m['textures'] = {'s': 'endoverhaul:block/rift_gate_core_side_asleep', 't': 'endoverhaul:block/rift_gate_core_top_asleep',
                 'particle': 'endoverhaul:block/rift_gate_core_side_asleep'}
m['elements'] = m['elements'][:1]
json.dump(m, open(f'{A}/models/block/rift_gate_asleep.json', 'w'), indent=2)
v = {}
for c in range(4):
    v[f'asleep=false,chained=false,cracks={c}'] = {'model': f'endoverhaul:block/rift_gate_{c}'}
    v[f'chained=true,cracks={c}'] = {'model': f'endoverhaul:block/rift_gate_{c}_chained'}
v['asleep=true,chained=false'] = {'model': 'endoverhaul:block/rift_gate_asleep'}
json.dump({'variants': v}, open(f'{A}/blockstates/rift_gate.json', 'w'), indent=2)
