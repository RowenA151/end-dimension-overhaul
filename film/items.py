#!/usr/bin/env python3
"""The items the films show, in 3D: python3 film/items.py <unzipped 1.21.1 client> <out.json>

Every model of our 3D item pack (packs/endoverhaul3d/pack) as it stands, with its textures and its own hand positions.
A vanilla thing the cast holds (VANILLA) gets the same treatment from the pack's own generator, so it matches ours. The
result holds Minecraft's textures: it stays out of the repository, beside the other downloads."""
import base64, glob, json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE); CLIENT, OUT = sys.argv[1:3]
sys.path.insert(0, f'{ROOT}/packs/endoverhaul3d/gen')
import mc, voxel  # noqa: E402
ROOTS = [f'{ROOT}/packs/endoverhaul3d/pack/assets', f'{ROOT}/src/main/resources/assets', f'{CLIENT}/assets']
VANILLA = {n: mc.DISPLAY_TOOL for n in ('netherite_sword', 'diamond_sword', 'iron_sword', 'netherite_pickaxe', 'netherite_axe')}


def texture(ref):
    ns, _, path = ref.rpartition(':')
    return next(p for p in (f'{r}/{ns or "minecraft"}/textures/{path}.png' for r in ROOTS) if os.path.exists(p))


def entry(m):
    tx = {k: v for k, v in m.get('textures', {}).items() if k != 'particle' and not v.startswith('#')}
    return {'elements': m['elements'], 'display': m.get('display', {}), 'textures': {k: 'data:image/png;base64,' + base64.b64encode(open(texture(v), 'rb').read()).decode() for k, v in tx.items()}}


items = {}
for f in sorted(glob.glob(f'{ROOTS[0]}/endoverhaul/models/item/*.json')):
    m = json.load(open(f))
    if m.get('elements'): items[os.path.basename(f)[:-5]] = entry(m)
for n, d in VANILLA.items():
    # a pixel thick at the edge, thicker where all four neighbours are filled: a blade gets a ridge down its middle
    g = voxel.alpha_grid(texture(f'minecraft:item/{n}')); full = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and g[y][x]
    ridge = [[full(x, y) and full(x-1, y) and full(x+1, y) and full(x, y-1) and full(x, y+1) for x in range(16)] for y in range(16)]
    els = voxel.extrude('layer0', g, profile='flat') + voxel.extrude('layer0', g, profile='flat', thickness=2.0, region=ridge)
    items[n] = entry(mc.model({'layer0': f'minecraft:item/{n}'}, els, display=d))
json.dump(items, open(OUT, 'w')); print(len(items), 'items')
