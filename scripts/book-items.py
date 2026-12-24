#!/usr/bin/env python3
"""The items in the book's 3D scenes, as real models: python3 scripts/book-items.py <unzipped 1.21.1 client>

Writes book/items3d.js. An item our 3D item pack has (packs/endoverhaul3d/pack) comes from there as it stands; any other
flat item is given depth by the pack's own generator, so that a vanilla sword matches ours. Only icons that a trailer or a
scene names are written. Block items stay with book/icons.js. The names are those of ICONS in scripts/book-textures.py.
Run it again after the pack changes, or when a trailer starts to use another item."""
import base64, glob, importlib.util, io, json, os, re, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
if len(sys.argv) != 2: sys.exit(__doc__)
CLIENT = sys.argv[1]
sys.path.insert(0, f'{ROOT}/packs/endoverhaul3d/gen')
import mc, voxel  # noqa: E402
spec = importlib.util.spec_from_file_location('book_textures', f'{ROOT}/scripts/book-textures.py')
bt = importlib.util.module_from_spec(spec); spec.loader.exec_module(bt)
PACK = f'{ROOT}/packs/endoverhaul3d/pack/assets'
ROOTS = [PACK, f'{ROOT}/src/main/resources/assets', f'{CLIENT}/assets']
# held things that are no icon in the book
MORE = {'bow': 'v:item/bow', 'bow-0': 'v:item/bow_pulling_0', 'bow-1': 'v:item/bow_pulling_1', 'bow-2': 'v:item/bow_pulling_2', 'yk-bone': 'v:item/bone', 'fishing-rod': 'v:item/fishing_rod',
        'chain': 'v:item/chain', 'dragon-scale': 'm:item/dragon_scale', 'charged-stable-fruit': 'm:item/charged_stabilised_chorus_fruit', 'charged-unstable-fruit': 'm:item/charged_unstable_chorus_fruit',
        **{f + '-bucket': bt.ICONS[f + '-bucket'] for f in ('bellfish', 'deepwisp', 'reedlance', 'tideray')}}  # trailers.water.js puts these names together
DIRS = ['north', 'south', 'west', 'east', 'up', 'down']
pictures = []  # each texture once, as a data address


def picture(data):
    url = 'data:image/png;base64,' + base64.b64encode(data).decode()
    if url not in pictures: pictures.append(url)
    return pictures.index(url)


def from_pack(name):
    f = f'{PACK}/endoverhaul/models/item/{name}.json'
    m = json.load(open(f)) if os.path.exists(f) else {}
    if not m.get('elements'): return None
    tx = {}
    for k, v in m['textures'].items():
        if k == 'particle' or v.startswith('#'): continue
        ns, _, path = v.rpartition(':')
        tx[k] = picture(open(next(p for p in (f'{r}/{ns or "minecraft"}/textures/{path}.png' for r in ROOTS) if os.path.exists(p)), 'rb').read())
    return m['elements'], tx, m.get('display', {}).get('thirdperson_righthand')


def in_hand(ns, name):
    """How the game's own model of an item sits in the right hand: its display values, or those of the model it is based on."""
    ref = f'{ns}:item/{name}'
    while ref and 'builtin' not in ref:
        ns, _, path = ref.rpartition(':')
        f = next((p for p in (f'{r}/{ns or "minecraft"}/models/{path}.json' for r in ROOTS[1:]) if os.path.exists(p)), None)
        if not f: break
        m = json.load(open(f)); d = m.get('display', {}).get('thirdperson_righthand')
        if d: return {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1], **d}
        ref = m.get('parent')
    return mc.DISPLAY_ITEM['thirdperson_righthand']


def extruded(ns, name, im):
    """A pixel thick at the edge and two where all four neighbours are filled: a blade gets a ridge down its middle."""
    buf = io.BytesIO(); im.save(buf, 'PNG')
    px = im.load(); g = [[px[x, y][3] >= 16 for x in range(16)] for y in range(16)]
    full = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and g[y][x]
    ridge = [[full(x, y) and full(x-1, y) and full(x+1, y) and full(x, y-1) and full(x, y+1) for x in range(16)] for y in range(16)]
    els = voxel.extrude('t', g, profile='flat') + voxel.extrude('t', g, profile='flat', thickness=2.0, region=ridge)
    return els, {'t': picture(buf.getvalue())}, in_hand(ns, name)


def small(els, tx):
    """[from, to, {side: [texture, uv, turn]}, [origin, axis, angle, rescale]]"""
    out = []
    for e in els:
        r = e.get('rotation')
        faces = {DIRS.index(d): [tx[f['texture'][1:]], f['uv']] + ([f['rotation']] if f.get('rotation') else []) for d, f in e['faces'].items()}
        out.append([e['from'], e['to'], faces] + ([[r['origin'], r['axis'], r['angle'], int(r.get('rescale', False))]] if r else []))
    return out


src = ''.join(open(f).read() for f in sorted(glob.glob(f'{ROOT}/book/more/*.js')) + [f'{ROOT}/book/world.js'])
ICONS = {**bt.ICONS, **MORE}
used = sorted(set(re.findall(r"'([a-z0-9_-]+)'", src)) & set(ICONS) | {i for i in MORE if i.endswith('-bucket')})
items, ours = {}, 0
for icon in used:
    spec = ICONS[icon]; name = re.split('[/:]', re.sub(r':\d+=[0-9a-f]+$', '', spec))[-1]
    got = from_pack(name) if spec[:2] in ('m:', 'it') and 'minecraft:' not in spec else None
    ours += got is not None
    if not got:
        if bt.is3d(spec) or spec.split(':')[0] in ('orb', 'egg', 'chest', 'fx'): continue
        im = bt.load(spec).convert('RGBA')
        if im.size != (16, 16): continue
        got = extruded('minecraft' if spec[0] == 'v' else 'endoverhaul', name, im)
    els, tx, hand = got
    items[icon] = [small(els, tx), [hand['rotation'], hand['translation'], hand['scale'][0]] if hand else None]
out = f'{ROOT}/book/items3d.js'
with open(out, 'w') as f:
    f.write('// Generated by scripts/book-items.py: the 3D item pack\'s models for the book\'s scenes (packs/endoverhaul3d).\n')
    f.write('window.ITEMS3D = ' + json.dumps({'tex': pictures, 'items': items}, separators=(',', ':')) + ';\n')
print(out, len(items), 'items,', ours, 'from the pack,', os.path.getsize(out), 'bytes; blocks left as icons:', [i for i in used if i not in items])
