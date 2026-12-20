#!/usr/bin/env python3
"""T7 chorus data: blockstates, models, loot, recipes, tags, lang and info texts for the chorus types, the litter
palette, Pith Joint and Driftvine. Re-runnable: it overwrites its own files and merges tag and lang entries.

Usage: python3 scripts/t7-chorus-data.py <mockups-v2-models-dir>"""
import json, os, sys

MOCK = sys.argv[1]
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources')
A = os.path.join(RES, 'assets/endoverhaul')
D = os.path.join(RES, 'data')
M = 'endoverhaul'


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def r(path):
    with open(path) as f:
        return json.load(f)


def tag(kind, ns, name, values):
    path = os.path.join(D, ns, 'tags', kind, name + '.json')
    old = r(path)['values'] if os.path.exists(path) else []
    for v in values:
        if v not in old:
            old.append(v)
    w(path, {'replace': False, 'values': old} if ns == 'minecraft' or ns == 'c' else {'values': old})


def bs(name, obj):
    w(os.path.join(A, 'blockstates', name + '.json'), obj)


def bm(name, obj):
    w(os.path.join(A, 'models/block', name + '.json'), obj)


def im(name, obj):
    w(os.path.join(A, 'models/item', name + '.json'), obj)


def drop_self(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{name}'}],
                                                  'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
            'random_sequence': f'{M}:blocks/{name}'}


def loot(name, obj):
    w(os.path.join(D, M, 'loot_table/blocks', name + '.json'), obj)


def recipe(name, obj):
    w(os.path.join(D, M, 'recipe', name + '.json'), obj)


LANG = {}
INFO = []


def lang(key, text):
    LANG[key] = text


def item_info(id_, text):
    INFO.append(id_)
    lang('info.endoverhaul.' + id_, text)


TYPES = [('', 'Chorus', 'plain', 'purple'), ('stable_', 'Stable Chorus', 'stable', 'pale cyan'), ('unstable_', 'Unstable Chorus', 'unstable', 'hot pink')]


def main():
    # --- Unstable chorus plant and flower: the stabilised set, retextured. ---
    for f in os.listdir(os.path.join(A, 'models/block')):
        if f.startswith('stabilised_chorus_plant') or f.startswith('stabilised_chorus_flower'):
            text = open(os.path.join(A, 'models/block', f)).read().replace('stabilised_chorus', 'unstable_chorus')
            with open(os.path.join(A, 'models/block', f.replace('stabilised', 'unstable')), 'w') as out:
                out.write(text)
    for n in ('stabilised_chorus_plant', 'stabilised_chorus_flower'):
        text = open(os.path.join(A, 'blockstates', n + '.json')).read().replace('stabilised_chorus', 'unstable_chorus')
        with open(os.path.join(A, 'blockstates', n.replace('stabilised', 'unstable') + '.json'), 'w') as out:
            out.write(text)
        im(n.replace('stabilised', 'unstable'), {'parent': f'{M}:block/' + n.replace('stabilised', 'unstable')})
    im('unstable_chorus_fruit', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/unstable_chorus_fruit'}})
    loot('unstable_chorus_plant', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0.0, 'entries': [{
        'type': 'minecraft:item', 'name': f'{M}:unstable_chorus_fruit', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}},
            {'function': 'minecraft:explosion_decay'}]}]}], 'random_sequence': f'{M}:blocks/unstable_chorus_plant'})
    loot('unstable_chorus_flower', drop_self('unstable_chorus_flower'))
    recipe('popped_chorus_fruit_from_unstable', {'type': 'minecraft:smelting', 'category': 'misc', 'cookingtime': 200, 'experience': 0.1,
                                                 'ingredient': {'item': f'{M}:unstable_chorus_fruit'}, 'result': {'id': 'minecraft:popped_chorus_fruit'}})
    lang('block.endoverhaul.unstable_chorus_plant', 'Unstable Chorus Plant')
    lang('tooltip.endoverhaul.unstable_chorus_plant', 'Chorus that never settled; bears Unstable Chorus Fruit')
    lang('block.endoverhaul.unstable_chorus_flower', 'Unstable Chorus Flower')
    lang('tooltip.endoverhaul.unstable_chorus_flower', 'Grows in fits and starts, and its tips blink about')
    lang('item.endoverhaul.unstable_chorus_fruit', 'Unstable Chorus Fruit')
    lang('tooltip.endoverhaul.unstable_chorus_fruit', 'Throws you three times as far as chorus fruit, anywhere, and leaves you Unstable')
    lang('effect.endoverhaul.unstable', 'Unstable')
    item_info('unstable_chorus_plant', 'Hot-pink to near-black chorus that grows at the edges of dragon domains and all through dying ones. It grows in fits and starts, and now and then a tip blinks one block sideways round its stem. Bears Unstable Chorus Fruit.')
    item_info('unstable_chorus_flower', 'The bud of Unstable Chorus. Plant it on End Stone, a Grove soil, Breath Moss or a Pith Joint. Right-click a ripe bud to pick its fruit; it ripens again.')
    item_info('unstable_chorus_fruit', 'Eaten, it throws you up to three times as far as chorus fruit in a random direction, then leaves you Unstable: the next hit you take blinks you a few blocks away instead of knocking you back. Smelts into Popped Chorus Fruit.')

    # --- Sprouts and litter per type. ---
    for prefix, label, t, colour in TYPES:
        if prefix:
            sp = prefix + 'grove_sprout'
            bs(sp, {'variants': {'': {'model': f'{M}:block/{sp}'}}})
            # The plain sprout's model (T8's 3D one: texture "0"), with this type's textures.
            bm(sp, {'parent': f'{M}:block/grove_sprout', 'textures': {'0': f'{M}:block/{sp}_3d', 'cross': f'{M}:block/{sp}', 'particle': f'{M}:block/{sp}'}})
            im(sp, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:block/{sp}'}})
            loot(sp, drop_self(sp))
            lang(f'block.endoverhaul.{sp}', f'{label.replace(" Chorus", "")} Grove Sprout')
            lang(f'tooltip.endoverhaul.{sp}', f'Bone meal: one grows {label}, a 2x2 grows a pith tree')
            lt = prefix + 'chorus_litter'
            bs(lt, {'variants': {'': [{'model': f'{M}:block/{lt}', 'y': y} for y in (0, 90, 180, 270)]}})
            base = r(os.path.join(A, 'models/block/chorus_litter.json'))
            base = json.loads(json.dumps(base).replace(f'{M}:block/chorus_litter', f'{M}:block/{lt}'))
            bm(lt, base)
            im(lt, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:block/{lt}'}})
            loot(lt, drop_self(lt))
            lang(f'block.endoverhaul.{lt}', f'{label} Litter')
            lang(f'tooltip.endoverhaul.{lt}', f'Dropped {label.lower()} husk: burns like a stick, packs into litter blocks')
        tag('item', M, 'chorus_litter/' + t, [f'{M}:{prefix}chorus_litter'])
        tag('item', M, 'chorus_litter', [f'#{M}:chorus_litter/' + t])
    lang('tooltip.endoverhaul.grove_sprout', 'Bone meal: one grows chorus, a 2x2 grows a pith tree')
    item_info('stable_grove_sprout', 'A Grove Sprout of stable chorus: a rare find on the Breath Moss of living domains. Bone meal grows one into Stabilised Chorus; four in a 2x2 grow a stable pith tree.')
    item_info('unstable_grove_sprout', 'A Grove Sprout of unstable chorus, found toward domain edges. Bone meal grows one into Unstable Chorus; four in a 2x2 grow an unstable pith tree.')
    item_info('stable_chorus_litter', 'Pale husk that lies under Stabilised Chorus and stable pith trees, dropped by broken Stabilised Chorus. Burns like a stick, composts, packs into Stable Chorus Litter Blocks and presses into a Chorus Bale.')
    item_info('unstable_chorus_litter', 'Dark pink husk that lies under Unstable Chorus and unstable pith trees, dropped by broken Unstable Chorus. Burns like a stick, composts, packs into Unstable Chorus Litter Blocks and presses into a Chorus Bale.')

    # --- The litter palette. ---
    walls, slabs, stairs, hoe, pick = [], [], [], [], []
    for prefix, label, t, colour in TYPES:
        lt, blk, br = prefix + 'chorus_litter', prefix + 'chorus_litter_block', prefix + 'chorus_litter_bricks'
        st, sl, wl = prefix + 'chorus_litter_brick_stairs', prefix + 'chorus_litter_brick_slab', prefix + 'chorus_litter_brick_wall'
        for n in (blk, br):
            bs(n, {'variants': {'': {'model': f'{M}:block/{n}'}}})
            bm(n, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/{n}'}})
            im(n, {'parent': f'{M}:block/{n}'})
        tex = f'{M}:block/{br}'
        for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
            bm(st + suffix, {'parent': f'minecraft:block/{parent}', 'textures': {'bottom': tex, 'top': tex, 'side': tex}})
        stair_states = {}
        for facing, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
            for half in ('bottom', 'top'):
                for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                    model = st + ('' if shape == 'straight' else '_inner' if shape.startswith('inner') else '_outer')
                    yy = y + (270 if shape.endswith('left') else 0) if half == 'bottom' else y + (90 if shape.endswith('right') else 0)
                    v = {'model': f'{M}:block/{model}'}
                    if half == 'top':
                        v['x'] = 180
                    if yy % 360:
                        v['y'] = yy % 360
                    if half == 'top' or yy % 360:
                        v['uvlock'] = True
                    stair_states[f'facing={facing},half={half},shape={shape}'] = v
        bs(st, {'variants': stair_states})
        im(st, {'parent': f'{M}:block/{st}'})
        bm(sl, {'parent': 'minecraft:block/slab', 'textures': {'bottom': tex, 'top': tex, 'side': tex}})
        bm(sl + '_top', {'parent': 'minecraft:block/slab_top', 'textures': {'bottom': tex, 'top': tex, 'side': tex}})
        bs(sl, {'variants': {'type=bottom': {'model': f'{M}:block/{sl}'}, 'type=top': {'model': f'{M}:block/{sl}_top'},
                             'type=double': {'model': f'{M}:block/{br}'}}})
        im(sl, {'parent': f'{M}:block/{sl}'})
        bm(wl + '_post', {'parent': 'minecraft:block/template_wall_post', 'textures': {'wall': tex}})
        bm(wl + '_side', {'parent': 'minecraft:block/template_wall_side', 'textures': {'wall': tex}})
        bm(wl + '_side_tall', {'parent': 'minecraft:block/template_wall_side_tall', 'textures': {'wall': tex}})
        bm(wl + '_inventory', {'parent': 'minecraft:block/wall_inventory', 'textures': {'wall': tex}})
        parts = [{'when': {'up': 'true'}, 'apply': {'model': f'{M}:block/{wl}_post'}}]
        for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for h, m in (('low', '_side'), ('tall', '_side_tall')):
                a = {'model': f'{M}:block/{wl}{m}', 'uvlock': True}
                if y:
                    a['y'] = y
                parts.append({'when': {d: h}, 'apply': a})
        bs(wl, {'multipart': parts})
        im(wl, {'parent': f'{M}:block/{wl}_inventory'})
        for n in (blk, br, st, wl):
            loot(n, drop_self(n))
        loot(sl, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:{sl}',
              'functions': [{'function': 'minecraft:set_count', 'count': 2.0, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property',
                             'block': f'{M}:{sl}', 'properties': {'type': 'double'}}]}, {'function': 'minecraft:explosion_decay'}]}]}],
                   'random_sequence': f'{M}:blocks/{sl}'})
        recipe(blk, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': f'{M}:{lt}'}}, 'pattern': ['##', '##'],
                     'result': {'count': 1, 'id': f'{M}:{blk}'}})
        recipe(br, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': f'{M}:{blk}'}}, 'pattern': ['##', '##'],
                    'result': {'count': 4, 'id': f'{M}:{br}'}})
        recipe(st, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': f'{M}:{br}'}},
                    'pattern': ['#  ', '## ', '###'], 'result': {'count': 4, 'id': f'{M}:{st}'}})
        recipe(sl, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': f'{M}:{br}'}}, 'pattern': ['###'],
                    'result': {'count': 6, 'id': f'{M}:{sl}'}})
        recipe(wl, {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'#': {'item': f'{M}:{br}'}}, 'pattern': ['###', '###'],
                    'result': {'count': 6, 'id': f'{M}:{wl}'}})
        for src in (blk, br):
            for out, n in ((br, 1), (st, 1), (sl, 2), (wl, 1)):
                if src == br and out == br:
                    continue
                recipe(f'{out}_from_{src}_stonecutting', {'type': 'minecraft:stonecutting', 'ingredient': {'item': f'{M}:{src}'},
                                                          'result': {'count': n, 'id': f'{M}:{out}'}})
        walls.append(f'{M}:{wl}')
        slabs.append(f'{M}:{sl}')
        stairs.append(f'{M}:{st}')
        hoe.append(f'{M}:{blk}')
        pick += [f'{M}:{br}', f'{M}:{st}', f'{M}:{sl}', f'{M}:{wl}']
        tag('item', M, 'chorus_litter/' + t, [])
        name = label + ' Litter'
        lang(f'block.endoverhaul.{blk}', f'{name} Block')
        lang(f'block.endoverhaul.{br}', f'{name} Bricks')
        lang(f'block.endoverhaul.{st}', f'{name} Brick Stairs')
        lang(f'block.endoverhaul.{sl}', f'{name} Brick Slab')
        lang(f'block.endoverhaul.{wl}', f'{name} Brick Wall')
        lang(f'tooltip.endoverhaul.{blk}', f'Packed {label.lower()} husk; four make four bricks')
        lang(f'tooltip.endoverhaul.{br}', f'Pressed {label.lower()} litter, {colour}')
        for n, kind in ((st, 'stairs'), (sl, 'slab'), (wl, 'wall')):
            lang(f'tooltip.endoverhaul.{n}', f'{label} Litter Bricks, as {kind}')
        item_info(blk, f'Four {label} Litter packed into a soft full block. Four blocks make four {name} Bricks; it also cuts into bricks and their shapes on a stonecutter.')
        item_info(br, f'Pressed {label.lower()} litter, a {colour} building brick. Makes stairs, slabs and walls by crafting or on a stonecutter.')
        for n, kind in ((st, 'Stairs'), (sl, 'Slabs'), (wl, 'Walls')):
            item_info(n, f'{kind} of {name} Bricks, crafted from the bricks or cut from them on a stonecutter.')
    tag('block', 'minecraft', 'walls', walls)
    tag('block', 'minecraft', 'slabs', slabs)
    tag('block', 'minecraft', 'stairs', stairs)
    tag('item', 'minecraft', 'walls', walls)
    tag('item', 'minecraft', 'slabs', slabs)
    tag('item', 'minecraft', 'stairs', stairs)
    tag('block', 'minecraft', 'mineable/hoe', hoe + [f'{M}:stable_chorus_litter', f'{M}:unstable_chorus_litter'])
    tag('block', 'minecraft', 'mineable/pickaxe', pick)
    tag('block', 'minecraft', 'mineable/axe', [f'{M}:pith_joint', f'{M}:unstable_chorus_plant', f'{M}:unstable_chorus_flower'])
    # The Chorus Bale takes any litter.
    bale = r(os.path.join(D, M, 'recipe/chorus_bale.json'))
    bale['key']['#'] = {'tag': f'{M}:chorus_litter'}
    w(os.path.join(D, M, 'recipe/chorus_bale.json'), bale)
    comp_path = os.path.join(D, 'neoforge/data_maps/item/compostables.json')
    comp = r(comp_path)
    for n in ('stable_chorus_litter', 'unstable_chorus_litter'):
        comp['values'][f'{M}:{n}'] = {'chance': 0.3}
    comp['values'][f'{M}:driftberries'] = {'chance': 0.3}
    for n in ('stable_grove_sprout', 'unstable_grove_sprout'):
        comp['values'][f'{M}:{n}'] = {'chance': 0.3}
    w(comp_path, comp)

    # --- Pith Joint. ---
    joint = r(os.path.join(MOCK, 'pith_joint.json'))
    joint['textures']['particle'] = '#s'
    joint = {'parent': 'minecraft:block/block', **joint}  # block/block's display: in hand and on the ground, a block's size
    bm('pith_joint', joint)
    bs('pith_joint', {'variants': {'': {'model': f'{M}:block/pith_joint'}}})
    im('pith_joint', {'parent': f'{M}:block/pith_joint'})
    loot('pith_joint', drop_self('pith_joint'))
    recipe('pith_joint', {'type': 'minecraft:crafting_shaped', 'category': 'building',
                          'key': {'P': {'item': f'{M}:chorus_pith'}, 'C': {'item': 'minecraft:chorus_fruit'}}, 'pattern': ['C', 'P'],
                          'result': {'count': 2, 'id': f'{M}:pith_joint'}})
    lang('block.endoverhaul.pith_joint', 'Pith Joint')
    lang('tooltip.endoverhaul.pith_joint', 'Where pith gives way to chorus: chorus roots on top, Driftvine hangs below')
    item_info('pith_joint', "The knot at a pith tree's branch tips where the wood narrows into chorus. Any chorus type roots on top of it, and Driftvine hangs from it. Crafted from Chorus Pith with a chorus fruit on top.")

    # --- Driftvine. ---
    for n in ('driftvine', 'driftvine_berries', 'driftvine_tip'):
        mdl = r(os.path.join(MOCK, n + '.json'))
        mdl['render_type'] = 'minecraft:cutout'
        mdl['ambientocclusion'] = False
        mdl['textures']['particle'] = '#c'
        bm(n, mdl)
    tip = r(os.path.join(MOCK, 'driftvine_tip.json'))
    tip_b = json.loads(json.dumps(r(os.path.join(MOCK, 'driftvine_berries.json'))))
    tip_b['render_type'] = 'minecraft:cutout'
    tip_b['ambientocclusion'] = False
    tip_b['textures']['c'] = f'{M}:block/driftvine_tip'
    tip_b['textures']['particle'] = '#c'
    bm('driftvine_tip_berries', tip_b)
    bs('driftvine', {'variants': {f'age={a},berries={b}': {'model': f'{M}:block/driftvine_tip' + ('_berries' if b == 'true' else '')}
                                  for a in range(26) for b in ('false', 'true')}})
    bs('driftvine_plant', {'variants': {'berries=false': {'model': f'{M}:block/driftvine'}, 'berries=true': {'model': f'{M}:block/driftvine_berries'}}})
    im('driftberries', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/driftberries'}})
    vine_loot = {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:string'}],
         'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}]},
        {'rolls': 1, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': f'{M}:driftberries'}],
         'conditions': [{'condition': 'minecraft:block_state_property', 'block': None, 'properties': {'berries': 'true'}}]}]}
    for n in ('driftvine', 'driftvine_plant'):
        lt = json.loads(json.dumps(vine_loot))
        lt['pools'][1]['conditions'][0]['block'] = f'{M}:{n}'
        lt['random_sequence'] = f'{M}:blocks/{n}'
        loot(n, lt)
    tag('block', 'minecraft', 'climbable', [f'{M}:driftvine', f'{M}:driftvine_plant'])
    tag('block', 'minecraft', 'mineable/hoe', [f'{M}:driftvine', f'{M}:driftvine_plant'])
    lang('block.endoverhaul.driftvine', 'Driftvine')
    lang('block.endoverhaul.driftvine_plant', 'Driftvine')
    lang('tooltip.endoverhaul.driftvine', 'Hangs from pith trees; climbable, and shears take string from it')
    lang('item.endoverhaul.driftberries', 'Driftberries')
    lang('tooltip.endoverhaul.driftberries', 'Eaten: a few seconds of Slow Falling. Planted under a branch: Driftvine')
    item_info('driftberries', "Pale berries of the Driftvine that hangs from pith trees' branches and joints. Pick them from a ripe segment by hand. Eaten, they restore 3 hunger and give about 6 seconds of Slow Falling; set under a branch, a joint or any solid underside they plant a new Driftvine, which grows downward and can be climbed. Shears on Driftvine give string.")

    # --- The unstable chorus in the world. ---
    w(os.path.join(D, M, 'worldgen/configured_feature/unstable_chorus.json'), {'type': f'{M}:unstable_chorus', 'config': {}})
    w(os.path.join(D, M, 'worldgen/placed_feature/unstable_chorus.json'), {'feature': f'{M}:unstable_chorus', 'placement': []})
    w(os.path.join(D, M, 'neoforge/biome_modifier/add_unstable_chorus.json'),
      {'type': 'neoforge:add_features', 'biomes': '#minecraft:is_end', 'features': f'{M}:unstable_chorus', 'step': 'vegetal_decoration'})
    # Litter from every type's broken stems.
    lm = r(os.path.join(D, M, 'loot_modifiers/chorus_litter.json'))
    terms = lm['conditions'][0]['terms']
    if not any(t.get('loot_table_id') == f'{M}:blocks/unstable_chorus_plant' for t in terms):
        terms.append({'condition': 'neoforge:loot_table_id', 'loot_table_id': f'{M}:blocks/unstable_chorus_plant'})
    w(os.path.join(D, M, 'loot_modifiers/chorus_litter.json'), lm)

    # --- Lang (merged, keeping the file's order and adding new keys at the end). ---
    lp = os.path.join(A, 'lang/en_us.json')
    cur = r(lp)
    cur.update(LANG)
    w(lp, cur)
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'build', 't7-info-ids.txt'), 'w') as f:
        f.write('\n'.join(INFO))


if __name__ == '__main__':
    main()
