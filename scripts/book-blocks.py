#!/usr/bin/env python3
"""Build book/blocks.js: real block models and textures for the design book's 3D scenes.

Every endoverhaul block, plus the vanilla blocks in VANILLA, is resolved the way the game does it: blockstate ->
model -> parent chain, with texture variables filled in. Each block becomes a list of model elements (boxes with
per-face UVs and textures), so cubes, columns, slabs, crosses, carpets and the mod's own shaped models all draw as
they do in game. Textures are the first animation frame, packed as palette + indices (see pack()).
Particle textures in PARTICLES come along for the scenes' effects.

Usage: python3 scripts/book-blocks.py /path/to/unzipped-1.21.1-client   (the folder holding assets/minecraft)
To use another vanilla block in the book, add it to VANILLA and rerun. A missing block or texture fails the run.
"""
import sys, os, json
from PIL import Image

if len(sys.argv) < 2: sys.exit('usage: python3 scripts/book-blocks.py /path/to/unzipped-1.21.1-client')
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = {'endoverhaul': os.path.join(ROOT, 'src/main/resources/assets/endoverhaul'),
          'minecraft': os.path.join(sys.argv[1], 'assets/minecraft')}

VANILLA = '''end_stone end_stone_bricks end_stone_brick_slab end_stone_brick_stairs end_stone_brick_wall purpur_block purpur_pillar
purpur_slab purpur_stairs obsidian crying_obsidian chorus_plant chorus_flower end_rod end_portal_frame dragon_egg
sculk sculk_vein sculk_catalyst sculk_sensor sculk_shrieker amethyst_block budding_amethyst amethyst_cluster large_amethyst_bud
medium_amethyst_bud small_amethyst_bud calcite tuff smooth_basalt basalt polished_basalt blackstone polished_blackstone
polished_blackstone_bricks gilded_blackstone stone stone_bricks cracked_stone_bricks mossy_stone_bricks chiseled_stone_bricks
cobblestone mossy_cobblestone deepslate cobbled_deepslate deepslate_bricks deepslate_tiles polished_deepslate bedrock
grass_block dirt coarse_dirt moss_block moss_carpet glass purple_stained_glass magenta_stained_glass light_blue_stained_glass
cyan_stained_glass white_stained_glass tinted_glass iron_bars chain lantern soul_lantern ladder lodestone respawn_anchor
lectern bookshelf chiseled_bookshelf oak_planks spruce_planks dark_oak_planks oak_log spruce_log dark_oak_log crafting_table
smithing_table enchanting_table anvil barrel beacon glowstone sea_lantern shroomlight ochre_froglight
verdant_froglight pearlescent_froglight water lava ice packed_ice blue_ice snow_block prismarine prismarine_bricks
dark_prismarine quartz_block smooth_quartz quartz_pillar purple_wool magenta_wool white_wool black_wool gray_wool
light_gray_wool cyan_wool purple_concrete black_concrete white_concrete cyan_concrete purple_terracotta
torch soul_torch
redstone_lamp redstone_block redstone_wire lever stone_button stone_pressure_plate cauldron brewing_stand hopper
gold_block iron_block diamond_block emerald_block copper_block oxidized_copper netherite_block slime_block honey_block
mud mud_bricks packed_mud sand gravel clay campfire soul_campfire candle purple_candle spawner trial_spawner vault
reinforced_deepslate scaffolding cobweb vine glow_lichen kelp_plant seagrass tall_seagrass hanging_roots spore_blossom
cave_vines_plant big_dripleaf pointed_dripstone dripstone_block flower_pot 
target bell lightning_rod observer piston sticky_piston dispenser furnace blast_furnace smoker
purpur_stairs end_stone_brick_stairs stone_brick_slab stone_brick_stairs stone_brick_wall cobblestone_wall deepslate_brick_wall
deepslate_tile_slab polished_blackstone_brick_wall polished_blackstone_slab blackstone_wall obsidian purple_carpet magenta_carpet
black_carpet white_carpet cyan_carpet light_blue_wool blue_wool pink_wool lime_wool magenta_concrete light_blue_concrete
gray_concrete light_gray_concrete blue_concrete pink_concrete white_terracotta cyan_terracotta magenta_terracotta black_terracotta
glass_pane purple_stained_glass_pane magenta_stained_glass_pane cyan_stained_glass_pane iron_door oak_door spruce_trapdoor
iron_trapdoor oak_fence spruce_fence oak_slab spruce_slab oak_stairs stripped_oak_log stripped_spruce_log birch_planks
cherry_planks warped_planks crimson_planks warped_stem warped_wart_block nether_wart_block magma_block netherrack
soul_sand soul_soil red_sandstone sandstone smooth_stone smooth_stone_slab andesite diorite granite polished_andesite
copper_bulb exposed_copper weathered_copper cut_copper waxed_copper_block hay_block bone_block mossy_stone_brick_wall
pearlescent_froglight sculk_vein sculk_catalyst tripwire_hook tripwire redstone_torch repeater comparator
note_block jukebox cartography_table fletching_table loom stonecutter grindstone composter beehive bee_nest
tall_grass short_grass fern dead_bush azalea flowering_azalea big_dripleaf_stem twisting_vines_plant weeping_vines_plant
glow_item_frame item_frame
azalea_leaves flowering_azalea_leaves ancient_debris sugar_cane
terracotta daylight_detector oak_leaves
azalea_leaves'''.split()

PARTICLES = '''portal end_rod reverse_portal dragon_breath witch effect enchant glow squid_ink sculk_soul sculk_charge
sonic_boom flash flame soul_fire_flame smoke large_smoke cloud poof explosion crit enchanted_hit 
bubble bubble_pop dripping_water falling_water ash white_ash spore_blossom_air warped_spore electric_spark
note heart angry_villager happy_villager totem_of_undying firework'''.split()
MOD_PARTICLES = ['ember_mote_0', 'swarm_mote']
BIOME_PARTICLES = ['star_mote', 'drift_mote', 'tear_drip']  # by their own particle files: what our biomes' air is full of

def jload(ns, kind, name):
    p = os.path.join(ASSETS[ns], kind, name + '.json')
    with open(p) as f: return json.load(f)

def split(rl, default='minecraft'):
    ns, _, p = rl.partition(':') if ':' in rl else (default, '', rl)
    return ns, p

def model(rl):
    """Resolve a model and its parents: (elements, textures dict, ambientocclusion)."""
    ns, p = split(rl)
    j = jload(ns, 'models', p)
    tex = dict(j.get('textures', {}))
    els = j.get('elements')
    if 'parent' in j and not j['parent'].startswith('builtin/'):
        pe, pt = model(j['parent'])
        for k, v in pt.items(): tex.setdefault(k, v)
        if els is None: els = pe
    return els, tex

def resolve(t, tex, depth=0):
    while t.startswith('#') and depth < 10: t = tex.get(t[1:], t); depth += 1
    return None if t.startswith('#') else t

def blockstate_models(ns, name):
    j = jload(ns, 'blockstates', name)
    out = []
    if 'variants' in j:
        v = j['variants']
        # the plain look: an upright, floor-standing, straight, bottom/lower, unturned variant where the state has one
        pref = ('facing=up', 'shape=straight', 'face=floor', 'attachment=floor', 'axis=y', 'half=lower', 'half=bottom',
                'type=bottom', 'age=0', 'lit=false', 'powered=false', 'open=false')
        if name == 'moth_cocoon': pref = ('facing=north', 'stage=3') # open, with the wings out
        def score(k):
            m = v[k]; m = m[0] if isinstance(m, list) else m
            return (sum(p in k.split(',') for p in pref), -bool(m.get('x') or m.get('y')))
        key = '' if '' in v else max(v, key=score)
        m = v[key]; m = m[0] if isinstance(m, list) else m
        out.append(m)
    else:
        parts = j['multipart']
        # the plain look: unconditional parts plus those that only need up/down connections (wall posts, chorus stems,
        # floor veins); the first part when there are none
        upd = lambda w: all(k in ('up', 'down') and str(v) == 'true' for k, v in w.items())
        plain = [p['apply'] for p in parts if 'when' not in p or ('OR' not in p['when'] and upd(p['when']))]
        out += plain or [parts[0]['apply']]
        out = [m[0] if isinstance(m, list) else m for m in out]
    return out

FACE_UV = {  # default uv per face from element bounds (Minecraft's FaceBakery rules)
    'down': lambda f, t: [f[0], 16 - t[2], t[0], 16 - f[2]], 'up': lambda f, t: [f[0], f[2], t[0], t[2]],
    'north': lambda f, t: [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], 'south': lambda f, t: [f[0], 16 - t[1], t[0], 16 - f[1]],
    'west': lambda f, t: [f[2], 16 - t[1], t[2], 16 - f[1]], 'east': lambda f, t: [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]}

TEX = {}

def tex_path(rl):
    ns, p = split(rl)
    return os.path.join(ASSETS[ns], 'textures', p + '.png')

def tex_key(rl):
    ns, p = split(rl)
    return ('m:' if ns == 'endoverhaul' else 'v:') + p.replace('block/', '').replace('particle/', 'p/').replace('environment/', 'env/')

def pack(img):
    img = img.convert('RGBA'); w, h = img.size
    if h > w: img = img.crop((0, 0, w, w)); h = w  # animated strip: first frame
    if w > 64: img = img.resize((64, 64), Image.NEAREST); w = h = 64
    def enc(im):
        pal, idx = [], []
        for y in range(h):
            for x in range(w):
                p = im.getpixel((x, y))
                c = '' if p[3] < 100 else ('%02x%02x%02x' % p[:3]) + ('' if p[3] > 240 else '%02x' % (p[3] & 0xf0))
                if c not in pal: pal.append(c)
                idx.append(pal.index(c))
        return pal, idx
    pal, idx = enc(img); n = 88
    while len(pal) > 90:
        a = img.getchannel('A'); q = img.convert('RGB').quantize(n).convert('RGBA'); q.putalpha(a)
        pal, idx = enc(q); n -= 8
    return [pal, ''.join(chr(35 + i if 35 + i != 92 else 126) for i in idx), w]

def use_tex(rl):
    k = tex_key(rl)
    if k not in TEX:
        with Image.open(tex_path(rl)) as im: TEX[k] = pack(im)
    return k

def r(v): return round(v, 3)

def block(ns, name, models=None):
    els_all = []
    for m in models or blockstate_models(ns, name):
        els, tex = model(m['model'])
        if not els: continue
        for e in els:
            f, t = e['from'], e['to']; faces = {}
            for d, fc in e['faces'].items():
                rt = resolve(fc['texture'], tex)
                if not rt: continue
                uv = fc.get('uv') or FACE_UV[d](f, t)
                o = {'t': use_tex(rt), 'uv': [r(x) for x in uv]}
                if fc.get('rotation'): o['r'] = fc['rotation']
                if 'tintindex' in fc: o['tint'] = 1
                faces[d[0]] = o
            el = {'f': [r(x) for x in f], 'to': [r(x) for x in t], 'fc': faces}
            if e.get('rotation'):
                ro = e['rotation']; el['rot'] = [ro['axis'], ro['angle'], [r(x) for x in ro['origin']], 1 if ro.get('rescale') else 0]
            if e.get('shade') is False: el['ns'] = 1
            if m.get('x') or m.get('y'): el['mr'] = [m.get('x', 0), m.get('y', 0)]
            els_all.append(el)
    if not els_all: raise FileNotFoundError('no model elements for %s:%s' % (ns, name))
    return els_all

TINT = {'grass_block': '91bd59', 'short_grass': '91bd59', 'tall_grass': '91bd59', 'fern': '91bd59', 'large_fern': '91bd59',
        'oak_leaves': '77ab2f', 'vine': '77ab2f', 'water': '3f76e4', 'redstone_wire': 'b41e1e', 'sugar_cane': '91bd59'}

blocks, missing = {}, []
modstates = sorted(f[:-5] for f in os.listdir(os.path.join(ASSETS['endoverhaul'], 'blockstates')) if f.endswith('.json'))
for ns, names in (('minecraft', VANILLA), ('endoverhaul', modstates)):
    for n in names:
        try:
            if n == 'water' or n == 'lava':
                k = use_tex('minecraft:block/%s_still' % n)
                els = [{'f': [0, 0, 0], 'to': [16, 14, 16], 'fc': {d: {'t': k, 'uv': [0, 0, 16, 16], 'tint': 1} for d in 'dunswe'}}]
            else: els = block(ns, n)
            b = {'e': els}
            if TINT.get(n): b['tint'] = TINT[n]
            blocks[n if ns == 'endoverhaul' or n not in modstates else 'minecraft:' + n] = b
        except (FileNotFoundError, KeyError) as e:
            # mod blocks drawn by a renderer or as a fluid (threshold_portal, void_tears) have no model: the book draws those itself
            if ns == 'endoverhaul' and 'no model elements' in str(e): print('no model, drawn by the book:', n)
            else: missing.append('%s:%s (%s)' % (ns, n, e))

# a second state of a block, under a name of its own; and the Ender Relays with the light and the eye that the game's renderer draws in them
for n, m in {'breathbloom_open': 'endoverhaul:block/breathbloom_open', 'ender_relay': 'endoverhaul:item/ender_relay', 'crafted_ender_relay': 'endoverhaul:item/crafted_ender_relay',
             'dragon_slough_1': 'endoverhaul:block/dragon_slough_1', 'slough_tatters_tip': 'endoverhaul:block/slough_tatters_tip',
             **{'steeped_end_stone_%d' % k: 'endoverhaul:block/steeped_end_stone_%d' % k for k in (2, 3, 4)},
             **{n: 'endoverhaul:block/' + n for n in ('brood_heart_dim', 'brood_heart_glow', 'brood_heart_bright', *('dust_cake_%d' % k for k in range(1, 8)), *(c + '_chorus_flower_' + k for c in ('stabilised', 'unstable') for k in ('ripe', 'charged')))},
             **{'shelf_crystal_' + p: 'endoverhaul:block/shelf_crystal_' + p for p in ('foot', 'shaft', 'tip', 'drop')}}.items(): blocks[n] = {'e': block('endoverhaul', n, [{'model': m}])}
# bones and Bone Plumes as they lie in the Bone Shoals: along x and z, growing out of a side (n e s w), drawn in, and the marrow lit and full
SHOALS = {'bone_block_x': ('minecraft:block/bone_block', 90, 90), 'bone_block_z': ('minecraft:block/bone_block', 90, 0),
          **{'marrow_bone' + k + a: ('endoverhaul:block/marrow_bone' + k, x, y) for k in ('', '_lit', '_full') for a, x, y in (('', 0, 0), ('_x', 90, 90), ('_z', 90, 0))},
          **{'bone_plume' + k + a: ('endoverhaul:block/bone_plume' + k, x, y) for k in ('', '_shut') for a, x, y in (('', 0, 0), ('_n', 90, 0), ('_e', 90, 90), ('_s', 90, 180), ('_w', 90, 270))}}
for n, (m, x, y) in SHOALS.items(): blocks[n] = {'e': block('endoverhaul', n, [{'model': m, 'x': x, 'y': y}]), **({'glow': 1} if n.startswith('marrow_bone_') and ('lit' in n or 'full' in n) or n.startswith('bone_plume') and 'shut' not in n else {})}

# a field at every step of its growth
for n in ('farmland_moist', *('wheat_stage%d' % k for k in range(8))): blocks[n] = {'e': block('minecraft', n, [{'model': 'minecraft:block/' + n}])}

particles = {}
for p in PARTICLES:
    ns_dir = os.path.join(ASSETS['minecraft'], 'particles', p + '.json')
    try:
        with open(ns_dir) as f: texs = json.load(f)['textures']
        particles[p] = [use_tex('minecraft:particle/' + split(t)[1]) for t in texs]
    except FileNotFoundError as e: missing.append('particle %s (%s)' % (p, e.filename))
for p in MOD_PARTICLES: particles[p] = [use_tex('endoverhaul:particle/' + p)]
for p in BIOME_PARTICLES:
    with open(os.path.join(ASSETS['endoverhaul'], 'particles', p + '.json')) as f: texs = json.load(f)['textures']
    particles[p] = [use_tex('%s:particle/%s' % split(t)) for t in texs]
particles['slough_flake'] = [use_tex('endoverhaul:particle/slough_flake_%d' % k) for k in range(3)]

# blocks that give off light get an emissive glow in the book (vanilla list by hand, mod list from the registry code)
GLOW_V = set('''end_rod glowstone sea_lantern shroomlight ochre_froglight verdant_froglight pearlescent_froglight lantern soul_lantern
beacon torch soul_torch redstone_lamp campfire soul_campfire lava crying_obsidian respawn_anchor sculk_catalyst amethyst_cluster
large_amethyst_bud end_portal_frame glow_lichen cave_vines_plant spore_blossom'''.split())
import re
for jf in os.listdir(os.path.join(ROOT, 'src/main/java/io/github/rowena151/endoverhaul/registry')):
    with open(os.path.join(ROOT, 'src/main/java/io/github/rowena151/endoverhaul/registry', jf)) as fh: src = fh.read()
    for st in src.split(';'):
        if 'lightLevel' in st:
            m = re.findall(r'"([a-z0-9_]+)"', st)
            if m and m[0] in blocks: blocks[m[0]]['glow'] = 1
for n in ('shelf_crystal_tip', 'shelf_crystal_drop', 'brood_heart_dim', 'brood_heart_glow', 'brood_heart_bright', 'stabilised_chorus_flower_charged', 'unstable_chorus_flower_charged'): blocks[n]['glow'] = 1
for n in GLOW_V:
    k = n if n in blocks and not n in modstates else 'minecraft:' + n
    if k in blocks: blocks[k]['glow'] = 1

env = {k: use_tex(v) for k, v in (('end_sky', 'minecraft:environment/end_sky'), ('void_star', 'endoverhaul:environment/void_star'),
                                   ('storm_puff', 'endoverhaul:environment/storm_puff'))}

biomes = {}
bdir = os.path.join(ROOT, 'src/main/resources/data/endoverhaul/worldgen/biome')
for f in sorted(os.listdir(bdir)):
    with open(os.path.join(bdir, f)) as fh: ef = json.load(fh).get('effects', {})
    biomes[f[:-5]] = {k: '#%06x' % ef[k] for k in ('sky_color', 'fog_color', 'water_color', 'water_fog_color', 'grass_color', 'foliage_color') if k in ef}
    if 'particle' in ef: biomes[f[:-5]]['particle'] = ef['particle']['options']['type'].split(':')[-1]

if missing: sys.exit('missing: ' + '; '.join(missing))
out = os.path.join(ROOT, 'book/blocks.js')
with open(out, 'w') as f:
    f.write('// Generated by scripts/book-blocks.py: real block models (elements, per-face uv + texture) and textures from\n')
    f.write('// the mod and Minecraft 1.21.1. Texture: [palette (hex or hex+alpha, "" = clear), indices from code 35 ("~" = 92), width].\n')
    f.write('window.BLK = ' + json.dumps({'blocks': blocks, 'tex': TEX, 'particles': particles, 'biomes': biomes, 'env': env}, separators=(',', ':')) + ';\n')
print(out, len(blocks), 'blocks', len(TEX), 'textures', len(particles), 'particles', os.path.getsize(out), 'bytes')
