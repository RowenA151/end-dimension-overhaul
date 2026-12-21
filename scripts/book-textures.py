#!/usr/bin/env python3
"""Build book/tex.js: real 16x16 textures for the design book's icons and 3D blocks.

Mod textures come from src/main/resources/assets/endoverhaul/textures. Vanilla textures come from a
Minecraft 1.21.1 client jar's assets (pass the folder you unzipped it to, the one holding assets/minecraft).
Usage: python3 scripts/book-textures.py /path/to/unzipped-client
Icons with no entry in ICONS keep the book's hand-drawn pixel art.
"""
import sys, os, json
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD = os.path.join(ROOT, 'src/main/resources/assets/endoverhaul/textures')
if len(sys.argv) < 2: sys.exit('usage: python3 scripts/book-textures.py /path/to/unzipped-1.21.1-client')
VAN = os.path.join(sys.argv[1], 'assets/minecraft/textures')

# icon name -> texture: m: mod, v: vanilla; 'potion:<hex>' tints the vanilla potion's liquid
ICONS = {
 'abyss-moss':'m:block/abyss_moss', 'amethyst':'v:item/amethyst_shard', 'awkward':'potion:385dc6',
 'bleached-fan':'m:block/bleached_domain_coral_fan', 'bone-meal':'v:item/bone_meal',
 'book-firstsight':'v:item/enchanted_book', 'book-homing':'v:item/enchanted_book', 'book-pinning':'v:item/enchanted_book',
 'book-voidbane':'v:item/enchanted_book', 'book-voidstep':'v:item/enchanted_book', 'ct-book':'v:item/enchanted_book',
 'breath':'v:item/dragon_breath', 'breath-gel':'m:item/breath_gel', 'breath-moss':'m:block/breath_moss',
 'breathbloom':'m:block/breathbloom_open', 'breathbloom-shut':'m:block/breathbloom', 'breathing-slate':'m:block/breathing_slate_top',
 'broken-portal':'m:item/broken_rift_gate', 'chain-anchor':'m:block/chain_anchor_side', 'charcoal':'v:item/charcoal',
 'chorus':'v:item/chorus_fruit', 'chorus-bale':'m:block/chorus_bale_side', 'chorus-flower':'v:block/chorus_flower',
 'chorus-hive':'m:block/chorus_hive_side_full', 'chorus-litter':'m:block/chorus_litter', 'chorus-loam':'m:block/chorus_loam_top',
 'chorus-pith':'m:block/chorus_pith', 'chorus-planks':'m:block/chorus_planks', 'chorus-saddle':'m:item/chorus_saddle',
 'coral-dust':'m:item/coral_dust', 'coral-fan':'m:block/domain_coral_fan', 'cracked-vault':'m:block/cracked_vault_front_on',
 'crawler-sac':'m:block/crawler_sac', 'ct-bundle':'m:item/ender_bundle', 'ct-cracked-shell':'m:item/cracked_shulker_shell',
 'ct-elytra':'m:item/dragonwing_elytra', 'ct-fragment':'m:item/architectural_fragment', 'ct-glowstone':'v:item/glowstone_dust',
 'ct-redstone':'v:item/redstone', 'ct-residue':'m:item/brewer_residue', 'ct-shell':'v:item/shulker_shell', 'ct-sugar':'v:item/sugar',
 'ct-xpbottle':'v:item/experience_bottle', 'ct-anchored':'m:item/anchored_upgrade_smithing_template', 'ct-crumbled':'m:block/crumbled_purpur',
 'debris':'v:block/ancient_debris_side', 'diamond':'v:item/diamond', 'draconic-compass':'m:item/draconic_compass_00',
 'dragon-egg':'v:block/dragon_egg', 'dragon-scale':'v:item/phantom_membrane', 'drift-crystal':'m:block/drift_crystal',
 'driftberries':'m:item/driftberries', 'drifting-eye':'m:item/drifting_ender_eye', 'echo-shard':'v:item/echo_shard',
 'en-bell':'v:item/bell', 'en-compass':'v:item/compass_00', 'en-drifting':'m:item/drifting_ender_eye',
 'en-fragment':'m:item/architectural_fragment', 'en-lodestone':'v:block/lodestone_side', 'end-compass':'v:item/recovery_compass_00',
 'end-crystal':'v:item/end_crystal', 'ender-relay':'m:block/ender_relay_front', 'eye':'v:item/ender_eye',
 'first-liquid':'m:item/first_liquid', 'froglight-grey':'m:block/pale_void_froglight_side', 'froglight-teal':'m:block/teal_void_froglight_side',
 'froglight-violet':'m:block/violet_void_froglight_side', 'gel-block':'m:block/breath_gel_block', 'glass-bottle':'v:item/glass_bottle',
 'golden-chorus':'m:item/golden_chorus_fruit', 'gravity-crystal':'m:item/gravity_crystal', 'grazer-flank':'m:item/grazer_flank',
 'grove-sprout':'m:block/grove_sprout', 'guarded-vault':'m:block/guarded_vault_front_on', 'heartvein':'m:block/heartvein',
 'hoard-crystal':'m:block/hoard_crystal', 'husk-segment':'m:item/husk_segment', 'lift-pad':'m:block/lift_pad_top_on',
 'lodestone-compass':'v:item/compass_00', 'mote':'m:item/bottled_void_mote', 'moth-dust':'m:item/moth_dust',
 'moth-roost':'m:block/moth_roost_side_lit', 'music-disc':'m:item/music_disc_lattice', 'nw-arrow':'v:item/arrow',
 'nw-bottle':'v:item/glass_bottle', 'nw-crying':'v:block/crying_obsidian', 'nw-dirt':'v:block/dirt', 'nw-drifting':'m:item/drifting_ender_eye',
 'nw-end-crystal':'v:item/end_crystal', 'nw-fragment':'m:item/architectural_fragment', 'nw-glowstone':'v:item/glowstone_dust',
 'nw-gunpowder':'v:item/gunpowder', 'nw-heart-sea':'v:item/heart_of_the_sea', 'nw-horn':'v:item/goat_horn', 'nw-lodestone':'v:block/lodestone_side',
 'nw-netherite':'v:item/netherite_ingot', 'nw-redstone':'v:item/redstone', 'nw-sealed':'m:item/sealed_first_liquid',
 'nw-shelf-crystal':'m:block/shelf_crystal', 'nw-shell':'v:item/shulker_shell',
 'nw-spider-eye':'v:item/fermented_spider_eye', 'nw-sugar':'v:item/sugar', 'nw-trinket':'m:item/first_trinket', 'nw-wart':'v:item/nether_wart',
 'nw-xp':'v:item/experience_bottle', 'pearl':'v:item/ender_pearl', 'phantom-membrane':'v:item/phantom_membrane',
 'pickaxe':'v:item/netherite_pickaxe', 'pinstone':'m:block/pinstone', 'pith-joint':'m:block/pith_joint', 'popped-chorus':'v:item/popped_chorus_fruit',
 'portal':'m:block/rift_gate_core_side_0', 'respawn-anchor':'v:block/respawn_anchor_side0', 'scale-pile':'m:block/scale_pile',
 'scorched-stone':'m:block/scorched_end_stone', 'seeped-sculk':'v:block/sculk', 'severed-tether':'m:item/severed_tether',
 'shelf-bud':'m:block/large_shelf_crystal_bud', 'shelf-crystal':'m:block/shelf_crystal', 'smithing':'v:block/smithing_table_front',
 'spore-puff':'m:block/spore_puff', 'spyglass':'m:item/amethyst_spyglass', 'stabilised-chorus':'m:item/stabilised_chorus_fruit',
 'string':'v:item/string', 'sugar':'v:item/sugar', 'suspended-stone':'m:block/suspended_end_stone', 'sword':'v:item/netherite_sword',
 'tearspout':'m:block/tearspout', 'tendril-mat':'m:block/tendril_mat_top', 'tendril-pod':'m:item/tendril_pods', 'tether':'m:item/rift_tether',
 'tether-lead':'m:item/tether_lead', 'trial-core':'m:block/trial_core_active_side', 'trial-key':'m:item/trial_key', 'tuning-fork':'m:item/tuning_fork',
 'unstable-chorus':'m:item/unstable_chorus_fruit', 'upfall-cluster':'m:block/upfall_cluster', 'upfall-shard':'m:item/upfall_shard',
 'void-enchantment':'m:item/void_enchantment', 'void-slate':'m:block/void_slate', 'void-tears':'m:item/void_tears_bottle',
 'void-tendril':'m:block/void_tendril', 'weeping-stone':'m:block/weeping_stone', 'wing':'m:item/dragonwing_elytra',
 'worn-end-stone':'m:block/worn_end_stone', 'wyrm-egg':'m:block/wyrm_egg_not_cracked_north', 'wyrm-scale':'m:item/wyrm_scale',
 'xp-bottle':'v:item/experience_bottle', 'xp-orb':'orb', 'potion-phase':'potion:8a5cf0', 'potion-ascent':'potion:cfe8ff',
 'potion-shifting':'potion:3fe6d2', 'potion-anchoring':'potion:6a5a7a', 'ct-potion':'potion:b77dff', 'mote-light':'m:block/mote_light_glass',
 'chain-post':'m:block/chain_post_stone',
}
# 3D block colour (the book's palette) -> [texture, tint]
BLOCKS = {
 '#d9d3a1':['v:block/end_stone','#ffffff'], '#c7c08b':['v:block/end_stone','#e6e0c8'], '#bdb68a':['v:block/end_stone','#dcd6bc'],
 '#cfc993':['v:block/end_stone','#f2efdf'], '#d6d0a8':['v:block/end_stone','#ffffff'], '#ddd6a2':['v:block/end_stone','#ffffff'],
 '#1b1426':['v:block/obsidian','#ffffff'], '#a77ba7':['v:block/purpur_block','#ffffff'], '#8f638f':['v:block/purpur_pillar','#ffffff'],
 '#5f9a45':['v:block/grass_block_top','#7fb05a'], '#7a5a3a':['v:block/dirt','#ffffff'], '#77767a':['v:block/stone_bricks','#ffffff'],
 '#5f5e63':['v:block/cracked_stone_bricks','#d8d8d8'], '#3d6b5a':['v:block/end_portal_frame_side','#ffffff'],
 '#7b4f8c':['v:block/chorus_plant','#ffffff'], '#d8b8e8':['v:block/chorus_flower','#ffffff'], '#0d3a3f':['v:block/sculk','#ffffff'],
}

def path(spec):
    k, p = spec.split(':', 1)
    return os.path.join(MOD if k == 'm' else VAN, p + '.png')

def frame(img):
    img = img.convert('RGBA')
    w, h = img.size
    if h > w: img = img.crop((0, 0, w, w))
    if img.size != (16, 16): img = img.resize((16, 16), Image.NEAREST)
    return img

def potion(hexc):
    base = frame(Image.open(os.path.join(VAN, 'item/potion.png')))
    ov = frame(Image.open(os.path.join(VAN, 'item/potion_overlay.png')))
    r, g, b = int(hexc[0:2], 16), int(hexc[2:4], 16), int(hexc[4:6], 16)
    out = base.copy()
    for y in range(16):
        for x in range(16):
            o = ov.getpixel((x, y))
            if o[3] > 0:
                out.putpixel((x, y), (o[0]*r//255, o[1]*g//255, o[2]*b//255, 255))
    return out

def orb():
    img = Image.open(os.path.join(VAN, 'entity/experience_orb.png')).convert('RGBA')
    return img.crop((0, 0, 16, 16))

def pack(img):
    cols = {img.getpixel((x, y)) for x in range(16) for y in range(16)}
    if len(cols) > 90:
        a = img.getchannel('A'); img = img.convert('RGB').quantize(88).convert('RGBA'); img.putalpha(a)
    pal, idx = [], []
    for y in range(16):
        for x in range(16):
            p = img.getpixel((x, y))
            c = '' if p[3] < 100 else '%02x%02x%02x' % p[:3]
            if c not in pal: pal.append(c)
            idx.append(pal.index(c))
    assert len(pal) <= 90, 'palette too big: %d' % len(pal)
    return [pal, ''.join(chr(35 + i if 35 + i != 92 else 126) for i in idx)]

def load(spec):
    if spec.startswith('potion:'): return potion(spec[7:])
    if spec == 'orb': return orb()
    return frame(Image.open(path(spec)))

icons, missing = {}, []
for n, s in sorted(ICONS.items()):
    try: icons[n] = pack(load(s))
    except FileNotFoundError as e: missing.append('%s (%s)' % (n, e.filename))
if missing: sys.exit('missing textures: ' + ', '.join(missing))
blocks = {c: pack(load(s)) + [t] for c, (s, t) in BLOCKS.items()}
out = os.path.join(ROOT, 'book/tex.js')
with open(out, 'w') as f:
    f.write('// Generated by scripts/book-textures.py: real 16x16 mod and Minecraft textures for icons and 3D blocks.\n')
    f.write('// Each entry: [palette (hex, "" = clear), 256 indices as chars from code 35 ("\\\\" is written as "~")].\n')
    f.write('window.TEX = ' + json.dumps({'icons': icons, 'blocks': blocks}, separators=(',', ':')) + ';\n')
print(out, len(icons), 'icons', len(blocks), 'blocks', os.path.getsize(out), 'bytes')
