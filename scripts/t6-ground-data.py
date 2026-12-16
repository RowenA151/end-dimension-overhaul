#!/usr/bin/env python3
"""T6 ground blocks: blockstates, models, loot tables, recipes and tags (2026-12-16). Re-runnable; overwrites its own files."""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources')
A = os.path.join(ROOT, 'assets/endoverhaul')
D = os.path.join(ROOT, 'data')
NS = 'endoverhaul'


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(obj, indent=2) + '\n')


def state(name, variants):
    w(f'{A}/blockstates/{name}.json', {'variants': variants})


def model(name, parent, textures):
    w(f'{A}/models/block/{name}.json', {'parent': parent, 'textures': textures})


def item(name, parent=None):
    w(f'{A}/models/item/{name}.json', {'parent': parent or f'{NS}:block/{name}'})


def loot(name, drop=None, silk=None):
    entry = {'type': 'minecraft:item', 'name': f'{NS}:{drop or name}'}
    if silk:
        entry = {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'{NS}:{name}', 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {
                'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
            {'type': 'minecraft:item', 'name': f'{NS}:{silk}'}]}
    w(f'{D}/{NS}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{
        'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [entry], 'rolls': 1.0}],
        'random_sequence': f'{NS}:blocks/{name}'})


def slab_loot(name):
    w(f'{D}/{NS}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'bonus_rolls': 0.0, 'entries': [{
        'type': 'minecraft:item', 'name': f'{NS}:{name}', 'functions': [
            {'function': 'minecraft:set_count', 'count': 2.0, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property',
                                                                                         'block': f'{NS}:{name}', 'properties': {'type': 'double'}}]},
            {'function': 'minecraft:explosion_decay'}]}], 'rolls': 1.0}], 'random_sequence': f'{NS}:blocks/{name}'})


def cube(name, tex=None):
    model(name, 'minecraft:block/cube_all', {'all': f'{NS}:block/{tex or name}'})
    state(name, {'': {'model': f'{NS}:block/{name}'}})
    item(name)


def cube_bt(name, side, top):
    model(name, 'minecraft:block/cube_bottom_top', {'side': f'{NS}:block/{side}', 'top': f'{NS}:block/{top}', 'bottom': f'{NS}:block/{top}'})
    state(name, {'': {'model': f'{NS}:block/{name}'}})
    item(name)


VANILLA = os.environ.get('VANILLA_ASSETS', '/tmp/vanilla/assets/minecraft')


def from_vanilla(name, vanilla, old):
    """Vanilla's blockstate for {@code vanilla}, its model names swapped for ours."""
    text = open(f'{VANILLA}/blockstates/{vanilla}.json').read().replace(f'minecraft:block/{old}', f'{NS}:block/{name}')
    w(f'{A}/blockstates/{name}.json', json.loads(text))


def stairs(name, tex):
    t = {'bottom': f'{NS}:block/{tex}', 'top': f'{NS}:block/{tex}', 'side': f'{NS}:block/{tex}'}
    for suf, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        model(name + suf, f'minecraft:block/{parent}', t)
    from_vanilla(name, 'stone_brick_stairs', 'stone_brick_stairs')
    item(name)


def slab(name, tex, full):
    t = {'bottom': f'{NS}:block/{tex}', 'top': f'{NS}:block/{tex}', 'side': f'{NS}:block/{tex}'}
    model(name, 'minecraft:block/slab', t)
    model(name + '_top', 'minecraft:block/slab_top', t)
    state(name, {'type=bottom': {'model': f'{NS}:block/{name}'}, 'type=top': {'model': f'{NS}:block/{name}_top'},
                 'type=double': {'model': f'{NS}:block/{full}'}})
    item(name)


def wall(name, tex):
    for suf, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'), ('_side_tall', 'template_wall_side_tall')):
        model(name + suf, f'minecraft:block/{parent}', {'wall': f'{NS}:block/{tex}'})
    model(name + '_inventory', 'minecraft:block/wall_inventory', {'wall': f'{NS}:block/{tex}'})
    from_vanilla(name, 'stone_brick_wall', 'stone_brick_wall')
    item(name, f'{NS}:block/{name}_inventory')


def shaped(name, pattern, key, result, count=1, group=None):
    r = {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {k: {'item': v} for k, v in key.items()},
         'pattern': pattern, 'result': {'count': count, 'id': result}}
    if group:
        r['group'] = group
    w(f'{D}/{NS}/recipe/{name}.json', r)


def cut(name, src, result, count=1):
    w(f'{D}/{NS}/recipe/{name}.json', {'type': 'minecraft:stonecutting', 'ingredient': {'item': src}, 'result': {'id': result, 'count': count}})


def smelt(name, src, result, xp=0.1):
    w(f'{D}/{NS}/recipe/{name}.json', {'type': 'minecraft:smelting', 'category': 'blocks', 'cookingtime': 200, 'experience': xp,
                                        'ingredient': {'item': src}, 'result': {'id': result}})


def tag(path, values):
    p = f'{D}/{path}.json'
    d = json.load(open(p)) if os.path.exists(p) else {'values': []}
    for v in values:
        if v not in d['values']:
            d['values'].append(v)
    w(p, d)


def n(x):
    return f'{NS}:{x}'


# ---- soils
cube_bt('chorus_loam', 'chorus_loam', 'chorus_loam_top')
cube_bt('pebbled_loam', 'pebbled_loam', 'pebbled_loam_top')
cube_bt('crusted_end_stone', 'crusted_end_stone', 'crusted_end_stone_top')
for b in ('chorus_loam', 'pebbled_loam'):
    loot(b)
loot('crusted_end_stone')

# ---- Breath Moss (full block, animated) and its carpet
model('breath_moss', 'minecraft:block/cube_all', {'all': f'{NS}:block/breath_moss'})
model('breath_moss_carpet', 'minecraft:block/carpet', {'wool': f'{NS}:block/breath_moss'})
state('breath_moss_carpet', {'': {'model': f'{NS}:block/breath_moss_carpet'}})
item('breath_moss_carpet')
loot('breath_moss_carpet')
with open(f'{A}/textures/block/breath_moss.png.mcmeta', 'w') as f:
    f.write(json.dumps({'animation': {'interpolate': True, 'frametime': 30, 'frames': [0, 1, 2, 1]}}, indent=2) + '\n')
shaped('breath_moss_carpet', ['##'], {'#': n('breath_moss')}, n('breath_moss_carpet'), 3, 'carpet')

# ---- Void Slate
model('void_slate', 'minecraft:block/cube_column', {'end': f'{NS}:block/void_slate_top', 'side': f'{NS}:block/void_slate'})
model('void_slate_horizontal', 'minecraft:block/cube_column_horizontal', {'end': f'{NS}:block/void_slate_top', 'side': f'{NS}:block/void_slate'})
state('void_slate', {'axis=x': {'model': n('block/void_slate_horizontal'), 'x': 90, 'y': 90}, 'axis=y': {'model': n('block/void_slate')},
                     'axis=z': {'model': n('block/void_slate_horizontal'), 'x': 90}})
item('void_slate')
loot('void_slate', silk='cobbled_void_slate')
SLATE = [('cobbled_void_slate', 'cobbled_void_slate'), ('polished_void_slate', 'polished_void_slate'),
         ('void_slate_brick', 'void_slate_bricks'), ('void_slate_tile', 'void_slate_tiles')]
for prefix, full in SLATE:
    cube(full)
    loot(full)
    stairs(prefix + '_stairs', full)
    slab(prefix + '_slab', full, full)
    wall(prefix + '_wall', full)
    loot(prefix + '_stairs')
    slab_loot(prefix + '_slab')
    loot(prefix + '_wall')
    shaped(prefix + '_stairs', ['#  ', '## ', '###'], {'#': n(full)}, n(prefix + '_stairs'), 4)
    shaped(prefix + '_slab', ['###'], {'#': n(full)}, n(prefix + '_slab'), 6)
    shaped(prefix + '_wall', ['###', '###'], {'#': n(full)}, n(prefix + '_wall'), 6)
smelt('void_slate_from_smelting', n('cobbled_void_slate'), n('void_slate'))
shaped('polished_void_slate', ['##', '##'], {'#': n('cobbled_void_slate')}, n('polished_void_slate'), 4)
shaped('void_slate_bricks', ['##', '##'], {'#': n('polished_void_slate')}, n('void_slate_bricks'), 4)
shaped('void_slate_tiles', ['##', '##'], {'#': n('void_slate_bricks')}, n('void_slate_tiles'), 4)
# Stonecutter: like deepslate, each form cuts from Cobbled Void Slate and every form above it in the chain.
chain = ['cobbled_void_slate', 'polished_void_slate', 'void_slate_bricks', 'void_slate_tiles']
prefix_of = dict((full, prefix) for prefix, full in SLATE)
for i, src in enumerate(chain):
    for dst in chain[i:]:
        p = prefix_of[dst]
        if dst != src:
            cut(f'{dst}_from_{src}_stonecutting', n(src), n(dst))
        cut(f'{p}_stairs_from_{src}_stonecutting', n(src), n(p + '_stairs'))
        cut(f'{p}_slab_from_{src}_stonecutting', n(src), n(p + '_slab'), 2)
        cut(f'{p}_wall_from_{src}_stonecutting', n(src), n(p + '_wall'))

# ---- Scorched End Stone
cube('scorched_end_stone')
loot('scorched_end_stone')
cube('scorched_end_stone_bricks')
loot('scorched_end_stone_bricks')
stairs('scorched_end_stone_brick_stairs', 'scorched_end_stone_bricks')
slab('scorched_end_stone_brick_slab', 'scorched_end_stone_bricks', 'scorched_end_stone_bricks')
wall('scorched_end_stone_brick_wall', 'scorched_end_stone_bricks')
loot('scorched_end_stone_brick_stairs')
slab_loot('scorched_end_stone_brick_slab')
loot('scorched_end_stone_brick_wall')
shaped('scorched_end_stone_bricks', ['##', '##'], {'#': n('scorched_end_stone')}, n('scorched_end_stone_bricks'), 4)
for p, full in (('scorched_end_stone_brick', 'scorched_end_stone_bricks'),):
    shaped(p + '_stairs', ['#  ', '## ', '###'], {'#': n(full)}, n(p + '_stairs'), 4)
    shaped(p + '_slab', ['###'], {'#': n(full)}, n(p + '_slab'), 6)
    shaped(p + '_wall', ['###', '###'], {'#': n(full)}, n(p + '_wall'), 6)
for src in ('scorched_end_stone', 'scorched_end_stone_bricks'):
    if src != 'scorched_end_stone_bricks':
        cut(f'scorched_end_stone_bricks_from_{src}_stonecutting', n(src), n('scorched_end_stone_bricks'))
    cut(f'scorched_end_stone_brick_stairs_from_{src}_stonecutting', n(src), n('scorched_end_stone_brick_stairs'))
    cut(f'scorched_end_stone_brick_slab_from_{src}_stonecutting', n(src), n('scorched_end_stone_brick_slab'), 2)
    cut(f'scorched_end_stone_brick_wall_from_{src}_stonecutting', n(src), n('scorched_end_stone_brick_wall'))

# ---- tags
stairs_ = [n(p + '_stairs') for p, _ in SLATE] + [n('scorched_end_stone_brick_stairs')]
slabs_ = [n(p + '_slab') for p, _ in SLATE] + [n('scorched_end_stone_brick_slab')]
walls_ = [n(p + '_wall') for p, _ in SLATE] + [n('scorched_end_stone_brick_wall')]
for kind in ('block', 'item'):
    tag(f'minecraft/tags/{kind}/stairs', stairs_)
    tag(f'minecraft/tags/{kind}/slabs', slabs_)
    tag(f'minecraft/tags/{kind}/walls', walls_)
pick = [n('void_slate')] + [n(full) for _, full in SLATE] + stairs_ + slabs_ + walls_ + [n('scorched_end_stone'), n('scorched_end_stone_bricks'),
                                                                                       n('crusted_end_stone')]
tag('minecraft/tags/block/mineable/pickaxe', pick)
tag('minecraft/tags/block/mineable/shovel', [n('chorus_loam'), n('pebbled_loam')])
tag('minecraft/tags/block/mineable/hoe', [n('breath_moss'), n('breath_moss_carpet')])
tag(f'{NS}/tags/block/breath_moss_replaceable', ['minecraft:end_stone', n('chorus_loam'), n('pebbled_loam'), n('crusted_end_stone')])
tag(f'{NS}/tags/block/end_ground', ['minecraft:end_stone', n('chorus_loam'), n('pebbled_loam'), n('crusted_end_stone')])
tag('minecraft/tags/block/dragon_immune', [n('scorched_end_stone'), n('scorched_end_stone_bricks')])
tag('minecraft/tags/item/stone_crafting_materials', [n('cobbled_void_slate')])
tag('minecraft/tags/item/stone_tool_materials', [n('cobbled_void_slate')])

# ---- the island-core feature, in every End biome, last
w(f'{D}/{NS}/worldgen/configured_feature/void_slate.json', {'type': n('void_slate'), 'config': {}})
w(f'{D}/{NS}/worldgen/placed_feature/void_slate.json', {'feature': n('void_slate'), 'placement': []})
w(f'{D}/{NS}/neoforge/biome_modifier/add_void_slate.json', {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_end',
                                                            'features': n('void_slate'), 'step': 'top_layer_modification'})
print('ok')
