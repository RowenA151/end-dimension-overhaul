#!/usr/bin/env python3
"""T9 data: models, loot, recipes, tags, lang and info texts for Breath Gel, its block, the Floating potions, Grazer
Flank, Wyrm Scale, the End dyes, paper from litter and Breath Moss Carpet's glow item frame. Re-runnable."""
import json, os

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
    old += [v for v in values if v not in old]
    w(path, {'replace': False, 'values': old} if ns in ('minecraft', 'c') else {'values': old})


def recipe(name, obj):
    w(os.path.join(D, M, 'recipe', name + '.json'), obj)


def shapeless(name, ingredients, result, count=1, category='misc'):
    recipe(name, {'type': 'minecraft:crafting_shapeless', 'category': category, 'ingredients': ingredients,
                  'result': {'count': count, 'id': result}})


def item(i):
    return {'tag': i[1:]} if i.startswith('#') else {'item': i}


LANG, INFO = {}, []


def info(id_, text):
    INFO.append(id_)
    LANG['info.endoverhaul.' + id_] = text


def main():
    gen = lambda tex: {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex}}
    for n in ('breath_gel', 'grazer_flank', 'cooked_grazer_flank', 'wyrm_scale'):
        w(os.path.join(A, 'models/item', n + '.json'), gen(f'{M}:item/{n}'))
    # Breath Gel Block: slime's two-box model, translucent.
    w(os.path.join(A, 'models/block/breath_gel_block.json'), {
        'parent': 'minecraft:block/slime_block', 'render_type': 'minecraft:translucent',
        'textures': {'particle': f'{M}:block/breath_gel_block', 'texture': f'{M}:block/breath_gel_block'}})
    w(os.path.join(A, 'blockstates/breath_gel_block.json'), {'variants': {'': {'model': f'{M}:block/breath_gel_block'}}})
    w(os.path.join(A, 'models/item/breath_gel_block.json'), {'parent': f'{M}:block/breath_gel_block'})
    w(os.path.join(D, M, 'loot_table/blocks/breath_gel_block.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0.0,
        'entries': [{'type': 'minecraft:item', 'name': f'{M}:breath_gel_block'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
        'random_sequence': f'{M}:blocks/breath_gel_block'})
    recipe('breath_gel_block', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': {'item': f'{M}:breath_gel'}},
                                'pattern': ['###', '###', '###'], 'result': {'count': 1, 'id': f'{M}:breath_gel_block'}})
    shapeless('breath_gel_from_block', [{'item': f'{M}:breath_gel_block'}], f'{M}:breath_gel', 9)
    # Grazer Flank: loot, cooking like mutton.
    w(os.path.join(D, M, 'loot_table/entities/breath_grazer.json'), {'type': 'minecraft:entity', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0,
        'entries': [{'type': 'minecraft:item', 'name': f'{M}:grazer_flank', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}},
            {'function': 'minecraft:furnace_smelt', 'conditions': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                                                                    'predicate': {'flags': {'is_on_fire': True}}}]},
            {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}}]}]}],
        'random_sequence': f'{M}:entities/breath_grazer'})
    for kind, t, xp in (('smelting', 200, 0.35), ('smoking', 100, 0.35), ('campfire_cooking', 600, 0.35)):
        recipe('cooked_grazer_flank' + ('' if kind == 'smelting' else '_from_' + kind), {'type': f'minecraft:{kind}', 'category': 'food',
               'cookingtime': t, 'experience': xp, 'ingredient': {'item': f'{M}:grazer_flank'}, 'result': {'id': f'{M}:cooked_grazer_flank'}})
    tag('item', 'c', 'foods/raw_meat', [f'{M}:grazer_flank'])
    tag('item', 'c', 'foods/cooked_meat', [f'{M}:cooked_grazer_flank'])
    tag('item', 'c', 'foods', [f'{M}:grazer_flank', f'{M}:cooked_grazer_flank'])
    tag('item', 'minecraft', 'meat', [f'{M}:grazer_flank', f'{M}:cooked_grazer_flank'])
    # Wyrm Scale: wyrm loot (scales and bones), membrane and leather.
    w(os.path.join(D, M, 'loot_table/entities/wyrm.json'), {'type': 'minecraft:entity', 'pools': [
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:killed_by_player'}], 'entries': [{'type': 'minecraft:item', 'name': f'{M}:wyrm_scale',
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 2.0}},
                          {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}}]}]},
        {'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:bone',
            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 2.0}},
                          {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}}]}]}],
        'random_sequence': f'{M}:entities/wyrm'})
    shapeless('phantom_membrane_from_wyrm_scale', [{'item': f'{M}:wyrm_scale'}], 'minecraft:phantom_membrane')
    recipe('leather_from_wyrm_scales', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'#': {'item': f'{M}:wyrm_scale'}},
                                        'pattern': ['##', '##'], 'result': {'count': 1, 'id': 'minecraft:leather'}})
    # Dyes.
    for src, dye in (('breathbloom', 'magenta'), ('domain_coral_fan', 'pink'), ('driftberries', 'light_blue'), ('cobbled_void_slate', 'black')):
        shapeless(f'{dye}_dye_from_{src}', [{'item': f'{M}:{src}'}], f'minecraft:{dye}_dye')
        rj = r(os.path.join(D, M, 'recipe', f'{dye}_dye_from_{src}.json'))
        rj['group'] = f'{dye}_dye'
        if src == 'domain_coral_fan':
            # One fan alone already makes Coral Dust: the dye takes two (and gives two).
            rj['ingredients'] = [{'item': f'{M}:{src}'}, {'item': f'{M}:{src}'}]
            rj['result']['count'] = 2
        w(os.path.join(D, M, 'recipe', f'{dye}_dye_from_{src}.json'), rj)
    # Breath Moss Carpet for a Glow Ink Sac; paper from litter.
    shapeless('glow_item_frame_from_breath_moss_carpet', [{'item': 'minecraft:item_frame'}, {'item': f'{M}:breath_moss_carpet'}], 'minecraft:glow_item_frame')
    recipe('paper_from_chorus_litter', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'key': {'#': {'tag': f'{M}:chorus_litter'}},
                                        'pattern': ['###'], 'result': {'count': 3, 'id': 'minecraft:paper'}})

    L = LANG
    L['item.endoverhaul.breath_gel'] = 'Breath Gel'
    L['tooltip.endoverhaul.breath_gel'] = "A popped Grazer orb: glowing jelly of the dragon's breath, a brewing base"
    L['block.endoverhaul.breath_gel_block'] = 'Breath Gel Block'
    L['tooltip.endoverhaul.breath_gel_block'] = 'A soft, glowing pad: you never take fall damage on it, and it bounces you gently'
    L['item.endoverhaul.grazer_flank'] = 'Grazer Flank'
    L['tooltip.endoverhaul.grazer_flank'] = 'Raw meat from a Breath Grazer; cook it like mutton'
    L['item.endoverhaul.cooked_grazer_flank'] = 'Cooked Grazer Flank'
    L['tooltip.endoverhaul.cooked_grazer_flank'] = 'As filling as cooked mutton'
    L['item.endoverhaul.wyrm_scale'] = 'Wyrm Scale'
    L['tooltip.endoverhaul.wyrm_scale'] = 'Crafts into Phantom Membrane; four make leather'
    L['effect.endoverhaul.floating'] = 'Floating'
    for form, word in (('potion', 'Potion'), ('splash_potion', 'Splash Potion'), ('lingering_potion', 'Lingering Potion'), ('tipped_arrow', 'Arrow')):
        L[f'item.minecraft.{form}.effect.floating'] = f'{word} of Floating'
    L['jade.endoverhaul.brewer.swell'] = 'Breath Gel: %s/%s'
    L['tooltip.endoverhaul.wyrm_spawn_egg'] = 'Lesser wingless draconic; sheds Wyrm Scales'
    L['tooltip.endoverhaul.ingestor_spawn_egg'] = 'A Brewer grown huge on Breath Gel; right-click it with a seed and it grows more'
    info('breath_gel', "Dropped when a Breath Grazer's orb is popped (hit a Grazer that has more than one), and by a Grazer that dies with orbs left. Grazers no longer give Dragon's Breath. Brewed into an Awkward Potion it makes the Potion of Floating (redstone for longer, glowstone for stronger). Nine make a Breath Gel Block. Fed to an End Brewer in a living domain, eight grow it into an Ingestor. Grazers love it.")
    info('breath_gel_block', 'Nine Breath Gel set into a glowing jelly (light 10). Landing on it never hurts, and it bounces you back up more softly than slime; sneak to land without a bounce. Crafts back into nine gel.')
    info('grazer_flank', 'Raw meat dropped by Breath Grazers (cooked if they die burning). Cook it in a furnace, smoker or on a campfire, like mutton.')
    info('cooked_grazer_flank', "A Breath Grazer's flank, cooked: as filling as cooked mutton.")
    info('wyrm_scale', 'An iridescent scale dropped by Wyrms and shed by well-fed ones. One crafts into Phantom Membrane, an Awkward Potion steeped with one makes Slow Falling, four craft into leather, and it feeds Domain Coral like a membrane.')
    lp = os.path.join(A, 'lang/en_us.json')
    cur = r(lp)
    extra = {'breathbloom': 'It crafts into Magenta Dye.', 'domain_coral_fan': 'Two living fans craft into two Pink Dye.',
             'driftberries': 'They craft into Light Blue Dye.', 'cobbled_void_slate': 'It crafts into Black Dye.',
             'breath_moss_carpet': 'It works as a Glow Ink Sac: on a sign it makes the text glow, and with an Item Frame it crafts a Glow Item Frame.',
             'chorus_litter': 'Three of any kind in a row craft into three Paper.'}
    for k, t in extra.items():
        key = 'info.endoverhaul.' + k
        if key in cur and t not in cur[key]:
            cur[key] = cur[key].rstrip() + ' ' + t
    for k in ('item.endoverhaul.breath_bulb', 'tooltip.endoverhaul.breath_bulb', 'info.endoverhaul.breath_bulb'):
        cur.pop(k, None)
    cur.update(L)
    w(lp, cur)
    os.makedirs(os.path.join(RES, '..', '..', '..', 'build'), exist_ok=True)
    with open(os.path.join(RES, '..', '..', '..', 'build', 't9-info-ids.txt'), 'w') as f:
        f.write('\n'.join(INFO))


if __name__ == '__main__':
    main()
