#!/usr/bin/env python3
"""End Stone's stone path (2026-12-17): End Cobblestone and its set, End Stone stairs/slab, cracked/chiseled/mossy End Stone
Bricks, the End Furnace, and End Stone dropping End Cobblestone. Blockstates, models, loot tables, recipes and tags.
Re-runnable; overwrites its own files. Stairs and walls copy vanilla blockstates: set VANILLA_ASSETS to an unpacked
client resources jar's assets/minecraft (build/moddev/artifacts/neoforge-*-client-extra-aka-minecraft-resources.jar)."""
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



M = 'minecraft'


def mc(x):
    return f'{M}:{x}'


def shapeless(name, items, result, count=1):
    w(f'{D}/{NS}/recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building',
                                        'ingredients': [{'item': i} for i in items], 'result': {'count': count, 'id': result}})


def set_of(prefix, full, full_id, cut_from):
    """Stairs, slab and wall (wall None: no wall) of {@code full_id}: models, loot, crafting, stonecutting from each of cut_from."""
    stairs(prefix + '_stairs', full)
    slab(prefix + '_slab', full, full)
    loot(prefix + '_stairs')
    slab_loot(prefix + '_slab')
    shaped(prefix + '_stairs', ['#  ', '## ', '###'], {'#': full_id}, n(prefix + '_stairs'), 4)
    shaped(prefix + '_slab', ['###'], {'#': full_id}, n(prefix + '_slab'), 6)
    for src in cut_from:
        s = src.split(':')[1]
        cut(f'{prefix}_stairs_from_{s}_stonecutting', src, n(prefix + '_stairs'))
        cut(f'{prefix}_slab_from_{s}_stonecutting', src, n(prefix + '_slab'), 2)


def wall_of(prefix, full, full_id, cut_from):
    wall(prefix + '_wall', full)
    loot(prefix + '_wall')
    shaped(prefix + '_wall', ['###', '###'], {'#': full_id}, n(prefix + '_wall'), 6)
    for src in cut_from:
        cut(f'{prefix}_wall_from_{src.split(":")[1]}_stonecutting', src, n(prefix + '_wall'))


# Vanilla textures for End Stone's own stairs and slab: models point at minecraft:block/end_stone.
def stairs_mc(name, tex):
    t = {'bottom': tex, 'top': tex, 'side': tex}
    for suf, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        model(name + suf, f'minecraft:block/{parent}', t)
    from_vanilla(name, 'stone_brick_stairs', 'stone_brick_stairs')
    item(name)


def slab_mc(name, tex, full_model):
    t = {'bottom': tex, 'top': tex, 'side': tex}
    model(name, 'minecraft:block/slab', t)
    model(name + '_top', 'minecraft:block/slab_top', t)
    state(name, {'type=bottom': {'model': f'{NS}:block/{name}'}, 'type=top': {'model': f'{NS}:block/{name}_top'},
                 'type=double': {'model': full_model}})
    item(name)


# ---- End Stone drops End Cobblestone (Silk Touch keeps End Stone); End Cobblestone smelts back
w(f'{D}/minecraft/loot_table/blocks/end_stone.json', {'type': 'minecraft:block', 'pools': [{
    'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': 'minecraft:end_stone', 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {
            'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
        {'type': 'minecraft:item', 'name': n('end_cobblestone')}]}], 'rolls': 1.0}], 'random_sequence': 'minecraft:blocks/end_stone'})
smelt('end_stone_from_smelting_end_cobblestone', n('end_cobblestone'), mc('end_stone'))

# ---- End Stone stairs and slab (vanilla's texture)
stairs_mc('end_stone_stairs', 'minecraft:block/end_stone')
slab_mc('end_stone_slab', 'minecraft:block/end_stone', 'minecraft:block/end_stone')
loot('end_stone_stairs')
slab_loot('end_stone_slab')
shaped('end_stone_stairs', ['#  ', '## ', '###'], {'#': mc('end_stone')}, n('end_stone_stairs'), 4)
shaped('end_stone_slab', ['###'], {'#': mc('end_stone')}, n('end_stone_slab'), 6)
cut('end_stone_stairs_from_end_stone_stonecutting', mc('end_stone'), n('end_stone_stairs'))
cut('end_stone_slab_from_end_stone_stonecutting', mc('end_stone'), n('end_stone_slab'), 2)

# ---- End Cobblestone and Mossy End Cobblestone
for full in ('end_cobblestone', 'mossy_end_cobblestone'):
    cube(full)
    loot(full)
    set_of(full, full, n(full), [n(full)])
    wall_of(full, full, n(full), [n(full)])
shapeless('mossy_end_cobblestone', [n('end_cobblestone'), n('breath_moss')], n('mossy_end_cobblestone'))

# ---- End Stone Bricks: cracked, chiseled, mossy (+ its stairs, slab, wall)
for full in ('cracked_end_stone_bricks', 'chiseled_end_stone_bricks', 'mossy_end_stone_bricks'):
    cube(full)
    loot(full)
smelt('cracked_end_stone_bricks', mc('end_stone_bricks'), n('cracked_end_stone_bricks'))
shaped('chiseled_end_stone_bricks', ['#', '#'], {'#': mc('end_stone_brick_slab')}, n('chiseled_end_stone_bricks'))
for src in (mc('end_stone'), mc('end_stone_bricks')):
    cut(f'chiseled_end_stone_bricks_from_{src.split(":")[1]}_stonecutting', src, n('chiseled_end_stone_bricks'))
shapeless('mossy_end_stone_bricks', [mc('end_stone_bricks'), n('breath_moss')], n('mossy_end_stone_bricks'))
set_of('mossy_end_stone_brick', 'mossy_end_stone_bricks', n('mossy_end_stone_bricks'), [n('mossy_end_stone_bricks')])
wall_of('mossy_end_stone_brick', 'mossy_end_stone_bricks', n('mossy_end_stone_bricks'), [n('mossy_end_stone_bricks')])

# ---- End Furnace: vanilla's furnace models, our textures
model('end_furnace', 'minecraft:block/orientable', {'front': n('block/end_furnace_front'), 'side': n('block/end_furnace_side'),
                                                     'top': n('block/end_furnace_top')})
model('end_furnace_on', 'minecraft:block/orientable', {'front': n('block/end_furnace_front_on'), 'side': n('block/end_furnace_side'),
                                                        'top': n('block/end_furnace_top')})
text = open(f'{VANILLA}/blockstates/furnace.json').read().replace('minecraft:block/furnace', n('block/end_furnace'))
w(f'{A}/blockstates/end_furnace.json', json.loads(text))
item('end_furnace')
w(f'{D}/{NS}/loot_table/blocks/end_furnace.json', {'type': 'minecraft:block', 'pools': [{
    'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{
        'type': 'minecraft:item', 'name': n('end_furnace'), 'functions': [{'function': 'minecraft:copy_components', 'include': ['minecraft:custom_name'],
                                                                             'source': 'block_entity'}]}], 'rolls': 1.0}],
    'random_sequence': f'{NS}:blocks/end_furnace'})
shaped('end_furnace', ['###', '# #', '###'], {'#': n('end_cobblestone')}, n('end_furnace'))
r = json.load(open(f'{D}/{NS}/recipe/end_furnace.json'))
r['category'] = 'misc'
w(f'{D}/{NS}/recipe/end_furnace.json', r)

# ---- tags
SETS = ['end_stone', 'end_cobblestone', 'mossy_end_cobblestone', 'mossy_end_stone_brick']
stairs_ = [n(p + '_stairs') for p in SETS]
slabs_ = [n(p + '_slab') for p in SETS]
walls_ = [n(p + '_wall') for p in SETS[1:]]
for kind in ('block', 'item'):
    tag(f'minecraft/tags/{kind}/stairs', stairs_)
    tag(f'minecraft/tags/{kind}/slabs', slabs_)
    tag(f'minecraft/tags/{kind}/walls', walls_)
    tag(f'c/tags/{kind}/cobblestones', [n('end_cobblestone'), n('mossy_end_cobblestone')])
    tag(f'c/tags/{kind}/cobblestones/mossy', [n('mossy_end_cobblestone')])
tag('minecraft/tags/block/mineable/pickaxe', stairs_ + slabs_ + walls_ + [n(x) for x in (
    'end_cobblestone', 'mossy_end_cobblestone', 'cracked_end_stone_bricks', 'chiseled_end_stone_bricks', 'mossy_end_stone_bricks', 'end_furnace')])
# Stone tools, yes. Not stone_crafting_materials: that tag makes vanilla's furnace, and eight End Cobblestone make the End Furnace.
tag('minecraft/tags/item/stone_tool_materials', [n('end_cobblestone')])
tag('c/tags/item/player_workstations/furnaces', [n('end_furnace')])
print('ok')
