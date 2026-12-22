#!/usr/bin/env python3
"""Build film/sets/blocks.js: the vanilla blocks and block states the film's sets need on top of book/blocks.js.

Same models, textures and format as the book (it reuses scripts/book-blocks.py), but a state can be asked for: SPEC maps
a film id to 'block[state]'. Ids of blocks that do not fill their cell hold one of the words in stage.js's OPEN list
(plant, slab, stairs, wall, ...), so the block behind them is still drawn. Beds and chests are entities in the game,
so their boxes are laid out here from the entity's own model and texture.

Usage: python3 film/blocks.py /path/to/unzipped-1.21.1-client
"""
import json, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__)); GEN = os.path.join(os.path.dirname(HERE), 'scripts/book-blocks.py')
with open(GEN) as f: src = f.read().split('\nblocks, missing = ')[0]
G = {'__file__': GEN, '__name__': 'book_blocks'}; exec(compile(src, GEN, 'exec'), G)

SPEC, NESW, LONG = {}, 'nesw', dict(n='north', e='east', s='south', w='west')
def each(fmt, block, state, dirs=NESW):
    for d in dirs: SPEC[fmt % d] = '%s[%s]' % (block, state % LONG[d])
for m in 'oak spruce dark_oak cobblestone mossy_cobblestone stone_brick mossy_stone_brick'.split():
    each(m + '_stairs_%s', m + '_stairs', 'facing=%s,half=bottom,shape=straight')
    each(m + '_stairs_t%s', m + '_stairs', 'facing=%s,half=top,shape=straight')
    SPEC[m + '_slab_t'] = m + '_slab[type=top]'; SPEC[m + '_slab_b'] = m + '_slab[type=bottom]'
for m, on, kind in (('oak_fence', 'true', 'fence'), ('spruce_fence', 'true', 'fence'), ('dark_oak_fence', 'true', 'fence'), ('glass_pane', 'true', 'pane'), ('iron_bars', 'true', 'pane'),
                    ('cobblestone_wall', 'low', 'wall'), ('mossy_cobblestone_wall', 'low', 'wall'), ('stone_brick_wall', 'low', 'wall')):
    for k in range(16):  # which sides connect: n 1, e 2, s 4, w 8
        off = 'none' if kind == 'wall' else 'false'; st = [LONG[d] + '=' + (on if k >> i & 1 else off) for i, d in enumerate(NESW)]
        SPEC['%s_wall_%d' % (m.replace('_wall', ''), k)] = '%s[%s]' % (m, ','.join(st + (['up=' + ('false' if k in (5, 10) else 'true')] if kind == 'wall' else [])))
for m in ('oak', 'spruce', 'dark_oak'):
    for op in ('false', 'true'):
        for h in ('lower', 'upper'): each('%s_door_%s_%s_wall_%%s' % (m, h, 'open' if op == 'true' else 'shut'), m + '_door', 'facing=%s,half=' + h + ',hinge=left,open=' + op)
        each('%s_gate_%s_wall_%%s' % (m, 'open' if op == 'true' else 'shut'), m + '_fence_gate', 'facing=%s,in_wall=false,open=' + op)
    each(m + '_shutter_wall_%s', m + '_trapdoor', 'facing=%s,half=bottom,open=true'); SPEC[m + '_trapdoor_slab'] = m + '_trapdoor[facing=north,half=bottom,open=false]'; SPEC[m + '_trapdoor_slab_t'] = m + '_trapdoor[facing=north,half=top,open=false]'
for m in ('oak_log', 'spruce_log', 'birch_log', 'dark_oak_log', 'stripped_oak_log', 'stripped_spruce_log', 'stripped_dark_oak_log', 'hay_block'):
    for a in 'xyz': SPEC[m + '_' + a] = '%s[axis=%s]' % (m, a)
for m in ('oak', 'birch', 'spruce', 'dark_oak'): SPEC[m + '_leaves'] = m + '_leaves[]'
each('wall_torch_%s', 'wall_torch', 'facing=%s'); each('ladder_%s', 'ladder', 'facing=%s'); each('lectern_%s', 'lectern', 'facing=%s,has_book=true')
each('furnace_%s', 'furnace', 'facing=%s,lit=false'); each('furnace_lit_%s', 'furnace', 'facing=%s,lit=true'); each('blast_furnace_lit_%s', 'blast_furnace', 'facing=%s,lit=true')
each('barrel_%s', 'barrel', 'facing=%s,open=false'); each('anvil_wall_%s', 'anvil', 'facing=%s'); each('grindstone_wall_%s', 'grindstone', 'face=floor,facing=%s'); each('stonecutter_slab_%s', 'stonecutter', 'facing=%s')
each('beehive_%s', 'beehive', 'facing=%s,honey_level=0'); each('bell_wall_%s', 'bell', 'attachment=floor,facing=%s'); each('campfire_plant_%s', 'campfire', 'facing=%s,lit=true'); each('loom_%s', 'loom', 'facing=%s'); each('carved_pumpkin_%s', 'carved_pumpkin', 'facing=%s')
SPEC.update({'frame_plain_slab': 'end_portal_frame[eye=false,facing=north]', 'frame_eye_slab': 'end_portal_frame[eye=true,facing=north]', 'dark_oak_slab_top_slab': 'dark_oak_slab[type=top]', 'web_plant': 'cobweb[]', 'roots_plant': 'hanging_roots[]', 'light_gray_wool': 'light_gray_wool[]', 'skull_slab': 'bone_block[axis=y]', 'cartography_table': 'cartography_table[]', 'lantern_hang': 'lantern[hanging=true]', 'bell_wall_hang': 'bell[attachment=ceiling,facing=north]', 'chain_x': 'chain[axis=x]', 'path_slab': 'dirt_path[]', 'farmland_slab': 'farmland[moisture=7]',
    'grass_plant': 'short_grass[]', 'fern_plant': 'fern[]', 'tall_grass_plant_l': 'tall_grass[half=lower]', 'tall_grass_plant_u': 'tall_grass[half=upper]', 'bush_plant': 'sweet_berry_bush[age=3]',
    'wheat_plant_7': 'wheat[age=7]', 'wheat_plant_5': 'wheat[age=5]', 'carrots_plant': 'carrots[age=7]', 'pumpkin': 'pumpkin[]', 'cauldron_wall': 'water_cauldron[level=3]', 'composter_wall': 'composter[level=6]',
    'candle_plant': 'candle[candles=3,lit=true]', 'potted_poppy_plant': 'potted_poppy[]', 'potted_cornflower_plant': 'potted_cornflower[]', 'potted_fern_plant': 'potted_fern[]', 'red_carpet': 'red_carpet[]', 'green_carpet': 'green_carpet[]', 'brown_carpet': 'brown_carpet[]', 'yellow_carpet': 'yellow_carpet[]',
    'yellow_wool': 'yellow_wool[]', 'red_wool': 'red_wool[]', 'green_wool': 'green_wool[]', 'brown_wool': 'brown_wool[]', 'oak_plate_slab': 'oak_pressure_plate[powered=false]', 'spruce_plate_slab': 'spruce_pressure_plate[powered=false]',
    'infested_cracked': 'cracked_stone_bricks[]', 'rail_x': 'rail[shape=east_west]', 'rooted_dirt': 'rooted_dirt[]', 'podzol': 'podzol[]', 'brown_mushroom_plant': 'brown_mushroom[]', 'tripwire_hook_wall_s': 'tripwire_hook[facing=south,attached=false,powered=false]', 'tripwire_hook_wall_w': 'tripwire_hook[facing=west,attached=false,powered=false]'})
for f in 'poppy dandelion cornflower oxeye_daisy azure_bluet allium'.split(): SPEC[f + '_plant'] = f + '[]'
GLOW = ('wall_torch', 'lantern_hang', 'campfire_plant', 'candle_plant')
TINT = dict(G['TINT'], birch_leaves='80a755', spruce_leaves='619961', dark_oak_leaves='77ab2f', water_cauldron='3f76e4', potted_fern='91bd59')

def picked(name, want):
    j = G['jload']('minecraft', 'blockstates', name); one = lambda m: m[0] if isinstance(m, list) else m
    if 'variants' in j:
        def ok(k): st = dict(p.split('=') for p in k.split(',') if p); return all(st.get(a, b) == b for a, b in want.items())
        return [one(next(m for k, m in j['variants'].items() if ok(k)))]
    def holds(w): return any(holds(q) for q in w['OR']) if 'OR' in w else all(holds(q) for q in w['AND']) if 'AND' in w else all(want.get(k, 'false') in str(v).split('|') for k, v in w.items())
    return [one(p['apply']) for p in j['multipart'] if 'when' not in p or holds(p['when'])]

# an entity's box laid out as its model file has it: pixel (u, v) on a 64 wide sheet, box from f of size w, h, d
def cube(tex, u, v, f, w, h, d):
    q = lambda a, b, c, e: {'t': tex, 'uv': [a/4, b/4, c/4, e/4]}; t = [f[0]+w, f[1]+h, f[2]+d]; a, b = u+d, v+d
    return {'f': f, 'to': t, 'fc': {'d': q(a, v, a+w, v+d), 'u': q(a+w, v+d, a+2*w, v), 'n': q(a+w, b+h, a, b), 's': q(a+w+d, b+h, a+2*w+d, b), 'w': q(u, b+h, u+d, b), 'e': q(a+w+d, b+h, a+w, b)}}
def turned(els, y): return [dict(e, mr=[0, y]) for e in els]
YAW = dict(s=0, w=90, n=180, e=270)

blocks = {}; use = G['use_tex']
for i, s in SPEC.items():
    name, st = re.match(r'(\w+)\[(.*)\]', s).groups(); want = dict(p.split('=') for p in st.split(',') if p); ms = picked(name, want)
    G['blockstate_models'] = lambda ns, n: ms
    b = {'e': G['block']('minecraft', name)}
    if TINT.get(name): b['tint'] = TINT[name]
    if i.startswith(GLOW): b['glow'] = 1
    blocks[i] = b
k = use('minecraft:entity/chest/normal'); chest = [cube(k, 0, 19, [1, 0, 1], 14, 10, 14), cube(k, 0, 0, [1, 9, 1], 14, 5, 14), cube(k, 0, 0, [7, 7, 15], 2, 4, 1)]
for d, y in YAW.items(): blocks['chest_wall_' + d] = {'e': turned(chest, y)}
# a bed's halves lie on their backs, so the sheet's front is the bed's top; the pillow is at the head's far end (north)
def bed(c, head):
    t = use('minecraft:entity/bed/' + c); o = 0 if head else 22; q = lambda a, b, c, e, r=0: dict({'t': t, 'uv': [a/4, b/4, c/4, e/4]}, **({'r': r} if r else {}))
    e = [{'f': [0, 3, 0], 'to': [16, 9, 16], 'fc': {'u': q(6, o+6, 22, o+22), 'd': q(28, o+6, 44, o+22), 'w': q(0, o+6, 6, o+22, 90), 'e': q(22, o+6, 28, o+22, 270)}}]
    e[0]['fc']['n' if head else 's'] = q(6, 6, 22, 0) if head else q(22, 22, 38, 28)
    z = 0 if head else 13
    return e + [cube(t, 50, 6*(i + (0 if head else 2)), [x, 0, z], 3, 3, 3) for i, x in enumerate((0, 13))]
for c in ('red', 'yellow', 'green', 'blue', 'white'):
    for d, y in dict(n=0, e=90, s=180, w=270).items():
        for h in (0, 1): blocks['bed_slab_%s_%s_%s' % (c, 'head' if h else 'foot', d)] = {'e': turned(bed(c, h), y)}
use('minecraft:map/map_background')
# the Illager banner, layered from the game's own patterns and dyes as the raid captain's is
from PIL import Image
pat = lambda n: Image.open(os.path.join(sys.argv[1], 'assets/minecraft/textures/entity/banner', n + '.png')).convert('RGBA')
flag = Image.new('RGBA', (64, 64))
for n, c in (('base', 'f9fffe'), ('rhombus', '169c9c'), ('stripe_bottom', '9d9d97'), ('stripe_center', '474f52'), ('border', '9d9d97'), ('stripe_middle', '1d1d21'), ('half_horizontal', '9d9d97'), ('circle', '9d9d97'), ('border', '1d1d21')):
    im = pat(n); rgb = [int(c[i:i+2], 16) for i in (0, 2, 4)]
    flag = Image.alpha_composite(flag, Image.merge('RGBA', [im.getchannel(k).point(lambda v, m=m: v*m//255) for k, m in zip('RGB', rgb)] + [im.getchannel('A')]))
G['TEX']['v:banner_illager'] = G['pack'](flag); fq = lambda a, b, c, d: {'t': 'v:banner_illager', 'uv': [a/4, b/4, c/4, d/4]}
sheet = {'f': [1.3, -13, 0], 'to': [14.7, 13.7, .7], 'fc': {'s': fq(1, 1, 21, 41), 'n': fq(22, 1, 42, 41), 'w': fq(0, 1, 1, 41), 'e': fq(21, 1, 22, 41), 'u': fq(1, 0, 21, 1), 'd': fq(21, 0, 41, 1)}}
for d, y in YAW.items(): blocks['illager_banner_wall_' + d] = {'e': turned([sheet], y)}
tex = G['TEX']
out = os.path.join(HERE, 'sets/blocks.js')
with open(out, 'w') as f:
    f.write('// Generated by film/blocks.py: more vanilla blocks and block states for the film sets (Minecraft 1.21.1 models and textures).\n')
    f.write('{ const B = %s;\nObject.assign(window.BLK.blocks, B.blocks); Object.assign(window.BLK.tex, B.tex); }\n' % json.dumps({'blocks': blocks, 'tex': tex}, separators=(',', ':')))
print(out, len(blocks), 'blocks', len(tex), 'textures', os.path.getsize(out), 'bytes')

# ---- the game's own structure templates the sets use, block for block: film/sets/structures.js ----
sys.path.insert(0, HERE); import nbt
TPL = {'end_city': 'base_floor second_floor_1 second_floor_2 third_floor_1 second_roof third_roof tower_base tower_piece tower_floor tower_top fat_tower_base fat_tower_middle fat_tower_top bridge_piece bridge_end ship',
       'ancient_city': 'city_center/city_center_1 structures/large_ruin_1 structures/tall_ruin_1 structures/medium_pillar_1 walls/ruined_horizontal_wall_stairs_1'}
SKIP = {'air', 'cave_air', 'structure_block', 'structure_void', 'jigsaw', 'magenta_wall_banner', 'dragon_wall_head', 'skeleton_skull', 'brewing_stand', 'redstone_wire'}
OPEN = re.compile(r'plant|carpet|slab|stairs|wall|glass|chain|lantern|ladder|vein|web|candle')  # words of stage.js's OPEN
PART = re.compile(r'fence|fire|wire|repeater|comparator|piston_head|lever|rod|shrieker|sensor|pane|bars|torch|button|plate|door|snow$|candle|campfire|lectern|shut|cauldron|head|skull')  # shapes that do not fill the cell
before, states, out_t = set(G['TEX']), {}, {}
def state_id(q):
    name, props = q['Name'].split(':')[1], {k: v for k, v in q.get('Properties', {}).items() if k != 'waterlogged'}
    if name in SKIP: return None
    if name == 'chest': return 'chest_wall_' + props['facing'][0]
    key = name + ''.join('.' + k[:2] + str(v)[:5] for k, v in sorted(props.items()))
    if PART.search(name) and not OPEN.search(name): key += '.plant'
    if key not in states:
        ms = picked(name, props); G['blockstate_models'] = lambda ns, n: ms
        states[key] = {'e': G['block']('minecraft', name)}
        if TINT.get(name): states[key]['tint'] = TINT[name]
        if name in ('end_rod', 'soul_lantern', 'lantern', 'candle', 'soul_fire', 'soul_torch', 'soul_wall_torch', 'soul_campfire', 'sculk_catalyst'): states[key]['glow'] = 1
    return key
for d, names in TPL.items():
    for n in names.split():
        t = nbt.load(os.path.join(sys.argv[1], 'data/minecraft/structure', d, n + '.nbt')); ids = [state_id(q) for q in (t.get('palette') or t['palettes'][0])]; flat = []
        for b in t['blocks']:
            if ids[b['state']]: flat += b['pos'] + [b['state']]
        out_t[n.split('/')[-1]] = {'size': t['size'], 'pal': ids, 'b': flat}
new = {k: v for k, v in G['TEX'].items() if k not in before}; out = os.path.join(HERE, 'sets/structures.js')
with open(out, 'w') as f:
    f.write('// Generated by film/blocks.py from Minecraft 1.21.1: End City and Ancient City pieces, block for block. b holds x, y, z, palette index.\n')
    f.write('{ const B = %s;\nObject.assign(window.BLK.blocks, B.blocks); Object.assign(window.BLK.tex, B.tex); window.TEMPLATES = B.t; }\n' % json.dumps({'blocks': states, 'tex': new, 't': out_t}, separators=(',', ':')))
print(out, len(states), 'states', os.path.getsize(out), 'bytes')
