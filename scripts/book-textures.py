#!/usr/bin/env python3
"""Build book/tex.js: real 16x16 textures for the design book's icons and 3D blocks.

Mod textures come from src/main/resources/assets/endoverhaul/textures. Vanilla textures come from a
Minecraft 1.21.1 client jar's assets (pass the folder you unzipped it to, the one holding assets/minecraft).
Usage: python3 scripts/book-textures.py /path/to/unzipped-client
Icons with no entry in ICONS keep the book's hand-drawn pixel art.

Icon specs: 'm:item/x' / 'v:block/x' a texture (mod / vanilla); 'item:<ns>:<id>' what the game shows for that item
(item/generated layers flat, a block item as the inventory's isometric block, from the real model and its GUI display
transform); 'model:<ns>:block/<m>' a block model drawn the same way; ':<tintindex>=<hex>' after either tints
those faces as the game's colour handlers do; 'egg:<base>:<spots>' a spawn egg in the
colours the mod registers; 'crop:<m|v>:<path>:x,y,w,h' a face cut from an entity texture; 'potion:<hex>' a potion in
its effect colour; 'chest:<v path>' a chest's front; 'orb' the XP orb; 'map:<hex>' a filled map with its markings; 'fx:<name>' a mob effect's
icon (18 px on the pages).
Isometric icons are drawn at 16 px (TEX.icons: what ICONPIX gives the 3D scenes) and 32 px (TEX.big: the pages).
"""
import sys, os, json, math
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MOD = os.path.join(ROOT, 'src/main/resources/assets/endoverhaul/textures')
if len(sys.argv) < 2: sys.exit('usage: python3 scripts/book-textures.py /path/to/unzipped-1.21.1-client')
VAN = os.path.join(sys.argv[1], 'assets/minecraft/textures')

# icon name -> spec (see above)
ICONS = {
 'abyss-moss':'item:endoverhaul:abyss_moss', 'amethyst':'v:item/amethyst_shard', 'armadillo-scute':'v:item/armadillo_scute', 'awkward':'potion:385dc6',
 'bleached-fan':'m:block/bleached_domain_coral_fan', 'bone-meal':'v:item/bone_meal',
 'book-firstsight':'v:item/enchanted_book', 'book-homing':'v:item/enchanted_book', 'book-pinning':'v:item/enchanted_book',
 'book-voidbane':'v:item/enchanted_book', 'book-voidstep':'v:item/enchanted_book', 'breath':'v:item/dragon_breath',
 'breath-gel':'m:item/breath_gel', 'breath-moss':'item:endoverhaul:breath_moss', 'breathbloom':'m:block/breathbloom_open',
 'breathbloom-shut':'m:block/breathbloom', 'breathing-slate':'model:endoverhaul:block/breathing_slate',
 'brewer-cage':'item:endoverhaul:brewer_cage', 'broken-portal':'m:item/broken_rift_gate',
 'chain-anchor':'model:endoverhaul:block/chain_anchor', 'chain-post':'item:endoverhaul:chain_post',
 'charcoal':'v:item/charcoal', 'chart':'map:46402e', 'chorus':'v:item/chorus_fruit',
 'chorus-bale':'item:endoverhaul:chorus_bale', 'chorus-flower':'item:minecraft:chorus_flower',
 'chorus-hive':'item:endoverhaul:chorus_hive', 'chorus-litter':'m:block/chorus_litter',
 'chorus-loam':'item:endoverhaul:chorus_loam', 'chorus-pith':'item:endoverhaul:chorus_pith',
 'chorus-planks':'item:endoverhaul:chorus_planks', 'chorus-saddle':'m:item/chorus_saddle', 'clock':'v:item/clock_00',
 'coral-dust':'m:item/coral_dust', 'coral-fan':'m:block/domain_coral_fan', 'cracked-vault':'item:endoverhaul:cracked_vault',
 'crawler-sac':'item:endoverhaul:crawler_sac', 'ct-anchored':'m:item/anchored_upgrade_smithing_template',
 'ct-book':'v:item/enchanted_book', 'ct-bundle':'m:item/ender_bundle', 'ct-cage':'item:endoverhaul:brewer_cage',
 'ct-clump':'item:endoverhaul:potion_clump:1=33ebff',
 'ct-crumbled':'item:endoverhaul:crumbled_purpur', 'ct-elytra':'m:item/dragonwing_elytra',
 'ct-fragment':'m:item/architectural_fragment', 'ct-glowstone':'v:item/glowstone_dust', 'ct-potion':'potion:33ebff',
 'ct-redstone':'v:item/redstone', 'ct-sprouts':'item:endoverhaul:duskcap_sprouts', 'ct-rubble':'item:endoverhaul:fragment_rubble',
 'ct-shell':'v:item/shulker_shell', 'ct-sugar':'v:item/sugar', 'ct-xpbottle':'v:item/experience_bottle',
 'debris':'item:minecraft:ancient_debris', 'diamond':'v:item/diamond', 'draconic-compass':'m:item/draconic_compass_00',
 'dragon-egg':'item:minecraft:dragon_egg', 'dragon-head':'crop:v:entity/enderdragon/dragon:128,46,16,16',
 'dragon-heart':'item:endoverhaul:dragon_heart', 'dragon-scale':'v:item/phantom_membrane',
 'drift-crystal':'m:item/drift_crystal', 'driftberries':'m:item/driftberries', 'drifting-eye':'m:item/drifting_ender_eye',
 'echo-shard':'v:item/echo_shard', 'en-bell':'v:item/bell', 'en-compass':'v:item/compass_00', 'en-drifting':'potion:9fe3f0',
 'en-fragment':'m:item/architectural_fragment', 'en-lodestone':'item:minecraft:lodestone', 'en-weight':'potion:4e3f66',
 'end-compass':'v:item/compass_00', 'end-crystal':'v:item/end_crystal', 'end-furnace':'item:endoverhaul:end_furnace',
 'ender-chest':'chest:entity/chest/ender', 'ender-relay':'item:endoverhaul:ender_relay', 'eye':'v:item/ender_eye',
 'eyrie-vault':'item:endoverhaul:eyrie_vault', 'first-liquid':'m:item/first_liquid',
 'frame-eye':'model:minecraft:block/end_portal_frame_filled', 'froglight-grey':'item:endoverhaul:pale_void_froglight',
 'froglight-teal':'item:endoverhaul:teal_void_froglight', 'froglight-violet':'item:endoverhaul:violet_void_froglight',
 'gel-block':'item:endoverhaul:breath_gel_block', 'glass-bottle':'v:item/glass_bottle',
 'golden-chorus':'m:item/golden_chorus_fruit', 'gravity-crystal':'m:item/gravity_crystal',
 'grazer-flank':'m:item/grazer_flank', 'grove-sprout':'m:block/grove_sprout',
 'guarded-vault':'item:endoverhaul:guarded_vault', 'heartvein':'item:endoverhaul:heartvein',
 'hoard-crystal':'item:endoverhaul:hoard_crystal', 'vaulter-husk':'m:item/vaulter_husk',
 'lift-pad':'item:endoverhaul:lift_pad', 'lodestone-compass':'v:item/compass_00', 'mob-chorus-crawler':'egg:d9c2e6:9b4fd1',
 'mob-drifter':'egg:14101c:6b3fa0', 'dye-purple':'v:item/purple_dye', 'dye-white':'v:item/white_dye', 'dye-light_blue':'v:item/light_blue_dye', 'dye-red':'v:item/red_dye', 'dye-green':'v:item/green_dye', 'dye-orange':'v:item/orange_dye', 'dye-black':'v:item/black_dye', 'fx-ascent':'fx:ascent', 'fx-destabilised':'fx:destabilised', 'fx-dimensional-phase':'fx:dimensional_phase', 'fx-drifting':'fx:drifting', 'fx-floating':'fx:floating', 'fx-pinned':'fx:pinned', 'fx-spatial-anchoring':'fx:spatial_anchoring', 'fx-unstable':'fx:unstable', 'fx-weight':'fx:weight', 'ct-void-altar':'model:endoverhaul:block/void_altar:0=8a7f99', 'ct-worn-altar':'model:endoverhaul:block/void_altar:0=8a7f99', 'ct-spent-altar':'model:endoverhaul:block/void_altar:0=2b2433', 'ct-pinned':'fx:pinned', 'end-rod':'item:minecraft:end_rod', 'mob-peeled':'egg:2a2a2a:8c8c8c', 'mob-chime-crawler':'egg:d8d0e8:8e6bc8', 'void-well':'model:endoverhaul:block/void_well', 'coral':'item:endoverhaul:domain_coral', 'bleached-coral':'item:endoverhaul:bleached_domain_coral', 'coral-block':'item:endoverhaul:domain_coral_block', 'chorus-plant':'item:minecraft:chorus_plant', 'chorus-stick':'m:item/chorus_fruit_on_a_stick', 'end-cobblestone':'item:endoverhaul:end_cobblestone', 'end-stone-bricks':'item:endoverhaul:cracked_end_stone_bricks', 'potion-floating':'potion:f2a6e8', 'mob-end-brewer':'egg:9fd8ff:4b2a5e', 'mob-first':'egg:1b1f24:2fd6c8', 'mob-onlooker':'egg:e6deef:7a3fd0', 'mob-aberrant':'egg:161616:2fd6c8', 'mob-elder-wyrm':'egg:d9d2ea:7fc9c0', 'mob-lith':'egg:dcdea0:6b2fa8', 'mob-endermite':'egg:161616:6e6e6e', 'mob-grazer':'egg:2a1e3a:c77dff',
 'mob-ingestor':'egg:5a2e8c:9fd8ff', 'mob-puffwisp':'egg:c4a8ec:ffd9fb', 'mob-scutter':'egg:d9d49c:6b4f86',
 'mob-seam-crawler':'egg:b8b48a:7a3fc0', 'mob-tear-frog':'egg:141020:3cd6c2', 'mob-vaulter':'egg:a585b3:f4eeff',
 'mote':'m:item/bottled_void_mote', 'mote-light':'model:endoverhaul:block/mote_light', 'moth-dust':'m:item/moth_dust',
 'moth-roost':'item:endoverhaul:moth_roost', 'music-disc':'m:item/music_disc_lattice', 'nw-arrow':'v:item/arrow',
 'nw-bottle':'v:item/glass_bottle', 'nw-crying':'item:minecraft:crying_obsidian', 'nw-dirt':'item:minecraft:dirt',
 'nw-drifting':'potion:9fe3f0', 'nw-end-crystal':'v:item/end_crystal', 'nw-fragment':'m:item/architectural_fragment',
 'nw-glowstone':'v:item/glowstone_dust', 'nw-gunpowder':'v:item/gunpowder', 'nw-heart-sea':'v:item/heart_of_the_sea',
 'nw-horn':'v:item/goat_horn', 'nw-leaping':'potion:fdff84', 'nw-lodestone':'item:minecraft:lodestone',
 'nw-netherite':'v:item/netherite_ingot', 'nw-redstone':'v:item/redstone', 'nw-sealed':'m:item/sealed_first_liquid',
 'nw-shelf-crystal':'item:endoverhaul:shelf_crystal_cluster', 'nw-shell':'v:item/shulker_shell',
 'nw-skull':'crop:v:entity/skeleton/wither_skeleton:8,8,8,8', 'nw-slow-falling':'potion:f3cfb9',
 'nw-spider-eye':'v:item/fermented_spider_eye', 'nw-star':'v:item/nether_star', 'nw-sugar':'v:item/sugar',
 'nw-trinket':'m:item/first_trinket', 'nw-wart':'v:item/nether_wart', 'nw-weight':'potion:4e3f66',
 'nw-xp':'v:item/experience_bottle', 'overcharged':'v:item/diamond_pickaxe', 'pearl':'v:item/ender_pearl',
 'phantom-membrane':'v:item/phantom_membrane', 'voidfish':'m:item/voidfish', 'shellmeat':'m:item/shellmeat', 'pickaxe':'v:item/netherite_pickaxe', 'pinstone':'item:endoverhaul:pinstone',
 'pith-joint':'item:endoverhaul:pith_joint', 'popped-chorus':'v:item/popped_chorus_fruit',
 'portal':'item:endoverhaul:rift_gate', 'potion-anchoring':'potion:3a1466', 'potion-ascent':'potion:9fb4d8',
 'potion-leaping':'potion:fdff84', 'potion-phase':'potion:3a1466', 'potion-shifting':'potion:385dc6',
 'respawn-anchor':'item:endoverhaul:end_respawn_anchor', 'scale-pile':'item:endoverhaul:scale_pile',
 'scorched-stone':'item:endoverhaul:scorched_end_stone', 'seeped-sculk':'model:endoverhaul:block/seeped_sculk:0=c9a6f2',
 'severed-tether':'m:item/severed_tether', 'shelf-bud':'m:block/large_shelf_crystal_bud',
 'shelf-crystal':'item:endoverhaul:shelf_crystal', 'smithing':'v:item/spire_armor_trim_smithing_template',
 'spore-puff':'item:endoverhaul:spore_puff', 'spyglass':'m:item/amethyst_spyglass',
 'stabilised-chorus':'m:item/stabilised_chorus_fruit', 'string':'v:item/string', 'sugar':'v:item/sugar', 'sugar-cane':'v:item/sugar_cane',
 'suspended-stone':'item:endoverhaul:suspended_end_stone', 'sword':'v:item/netherite_sword',
 'tear-cube':'egg:2a104a:06020c', 'tearspout':'model:endoverhaul:block/tearspout',
 'tendril-mat':'item:endoverhaul:tendril_mat', 'tendril-pod':'m:item/tendril_pods', 'tether':'m:item/rift_tether',
 'tether-lead':'m:item/tether_lead', 'trial-core':'model:endoverhaul:block/trial_core',
 'trial-key':'m:item/trial_key', 'tuning-fork':'m:item/tuning_fork', 'unstable-chorus':'m:item/unstable_chorus_fruit',
 'upfall-cluster':'m:block/upfall_cluster', 'upfall-shard':'m:item/upfall_shard',
 'void-altar-spent':'model:endoverhaul:block/void_altar:0=2b2433', 'void-enchantment':'m:item/void_enchantment',
 'void-slate':'item:endoverhaul:void_slate', 'void-tears':'m:item/void_tears_bottle', 'void-tendril':'m:block/void_tendril',
 'weeping-stone':'item:endoverhaul:weeping_stone', 'wing':'m:item/dragonwing_elytra',
 'worn-end-stone':'item:endoverhaul:worn_end_stone', 'wyrm-egg':'item:endoverhaul:wyrm_egg',
 'wyrm-scale':'m:item/wyrm_scale', 'xp-altar':'item:endoverhaul:xp_altar', 'xp-bottle':'v:item/experience_bottle',
 'xp-orb':'orb',
 'potion-invisibility':'potion:f6f6f6', 'brush':'v:item/brush', 'bucket':'v:item/bucket', 'water-bucket':'v:item/water_bucket', 'lead':'v:item/lead', 'shears':'v:item/shears', 'cobweb':'v:block/cobweb',
 'bellfish-bucket':'m:item/bellfish_bucket', 'tideray-bucket':'m:item/tideray_bucket', 'reedlance-bucket':'m:item/reedlance_bucket', 'deepwisp-bucket':'m:item/deepwisp_bucket',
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

def tinted(img, hexc):
    r, g, b = int(hexc[0:2], 16), int(hexc[2:4], 16), int(hexc[4:6], 16)
    out = img.copy(); px = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            o = px[x, y]
            if o[3]: px[x, y] = (o[0]*r//255, o[1]*g//255, o[2]*b//255, o[3])
    return out

def potion(hexc):
    base = frame(Image.open(os.path.join(VAN, 'item/potion.png')))
    ov = frame(Image.open(os.path.join(VAN, 'item/potion_overlay.png')))
    return Image.alpha_composite(base, tinted(ov, hexc))

def egg(base, spots):
    a = tinted(frame(Image.open(os.path.join(VAN, 'item/spawn_egg.png'))), base)
    return Image.alpha_composite(a, tinted(frame(Image.open(os.path.join(VAN, 'item/spawn_egg_overlay.png'))), spots))

def filled_map(hexc):
    a = frame(Image.open(os.path.join(VAN, 'item/filled_map.png')))
    return Image.alpha_composite(a, tinted(frame(Image.open(os.path.join(VAN, 'item/filled_map_markings.png'))), hexc))

def crop(spec):
    k, p, box = spec.split(':')
    x, y, w, h = map(int, box.split(','))
    img = Image.open(path(k + ':' + p)).convert('RGBA').crop((x, y, x + w, y + h))
    s = max(1, 16 // max(w, h)); img = img.resize((w*s, h*s), Image.NEAREST)
    out = Image.new('RGBA', (16, 16)); out.paste(img, ((16 - w*s)//2, (16 - h*s)//2)); return out

def chest(p):
    t = Image.open(os.path.join(VAN, p + '.png')).convert('RGBA')
    out = Image.new('RGBA', (16, 16))
    out.paste(t.crop((42, 14, 56, 19)), (1, 1)); out.paste(t.crop((42, 33, 56, 43)), (1, 6))
    out.paste(t.crop((1, 1, 3, 5)), (7, 4)); return out

def orb():
    img = Image.open(os.path.join(VAN, 'entity/experience_orb.png')).convert('RGBA')
    return img.crop((0, 0, 16, 16))

# ---- models: item models resolved like the game, block items drawn as the inventory draws them ----
ASSET = {'endoverhaul': os.path.dirname(MOD), 'minecraft': os.path.dirname(VAN)}
def rl(s, ns='minecraft'):
    n, _, p = s.partition(':') if ':' in s else (ns, '', s)
    return n, p

def model_chain(s):
    """[(json, rl)] from the model up through its parents."""
    out = []
    while s and not s.startswith('builtin/'):
        ns, p = rl(s)
        with open(os.path.join(ASSET[ns], 'models', p + '.json')) as f: j = json.load(f)
        out.append((j, ns + ':' + p)); s = j.get('parent')
    return out

def texture(ref):
    ns, p = rl(ref)
    img = Image.open(os.path.join(ASSET[ns], 'textures', p + '.png')).convert('RGBA')
    w, h = img.size
    return img.crop((0, 0, w, w)) if h > w else img

UVD = {'down': lambda f, t: [f[0], 16 - t[2], t[0], 16 - f[2]], 'up': lambda f, t: [f[0], f[2], t[0], t[2]],
       'north': lambda f, t: [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]], 'south': lambda f, t: [f[0], 16 - t[1], t[0], 16 - f[1]],
       'west': lambda f, t: [f[2], 16 - t[1], t[2], 16 - f[1]], 'east': lambda f, t: [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]]}
def corners(d, f, t):  # face corners as seen from outside: top-left, top-right, bottom-right, bottom-left
    fx, fy, fz = f; tx, ty, tz = t
    return {'north': [(tx, ty, fz), (fx, ty, fz), (fx, fy, fz), (tx, fy, fz)],
            'south': [(fx, ty, tz), (tx, ty, tz), (tx, fy, tz), (fx, fy, tz)],
            'west': [(fx, ty, fz), (fx, ty, tz), (fx, fy, tz), (fx, fy, fz)],
            'east': [(tx, ty, tz), (tx, ty, fz), (tx, fy, fz), (tx, fy, tz)],
            'up': [(fx, ty, fz), (tx, ty, fz), (tx, ty, tz), (fx, ty, tz)],
            'down': [(fx, fy, tz), (tx, fy, tz), (tx, fy, fz), (fx, fy, fz)]}[d]

def rot_el(p, ro):
    if not ro: return p
    ax = 'xyz'.index(ro['axis']); a = math.radians(ro['angle']); o = ro['origin']
    v = [p[i] - o[i] for i in range(3)]
    i, j = [(1, 2), (2, 0), (0, 1)][ax]
    c, s = math.cos(a), math.sin(a)
    v[i], v[j] = v[i]*c - v[j]*s, v[i]*s + v[j]*c
    if ro.get('rescale'):
        k = 1 / math.cos(math.radians(45 if abs(ro['angle']) == 45 else 22.5))
        v[i] *= k; v[j] *= k
    return tuple(v[q] + o[q] for q in range(3))

def resolved(m):
    """(elements, textures, gui display) of a model name, or of a dict {'elements': ..., 'textures': ...}."""
    if isinstance(m, dict): return m['elements'], dict(m['textures']), None
    tex, els, gui = {}, None, None
    for j, _ in model_chain(m):
        for k, v in j.get('textures', {}).items(): tex.setdefault(k, v)
        if els is None and 'elements' in j: els = j['elements']
        if gui is None and 'gui' in j.get('display', {}): gui = j['display']['gui']
    return els or [], tex, gui

GUI_BLOCK = {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625]*3}

def iso(model_rl, size, tints=None):
    """The model as the inventory draws it: its gui display transform, orthographic, top lit, sides shaded."""
    return scene([(model_rl, (0, 0, 0), tints)], size)

def scene(parts, size, gui=None, fit=False, flip=False):
    """Draw models (each moved by an offset in model units) the way the inventory draws a block item. fit scales the
    whole picture to fill the icon; flip turns it upside down (for things that hang)."""
    S = 8; W = size*S; quads = []; cache = {}
    for m, off, tints in parts:
        els, tex, g = resolved(m)
        G = gui or g or GUI_BLOCK
        rx, ry, rz = [math.radians(a) for a in G.get('rotation', [0, 0, 0])]
        tr = G.get('translation', [0, 0, 0]); sc = G.get('scale', [1, 1, 1])
        def xf(p):  # model units -> rotated, scaled, translated (block units), as ItemTransform does: R = Rx*Ry*Rz
            x, y, z = (p[0] + off[0] - 8) / 16 * sc[0], (p[1] + off[1] - 8) / 16 * sc[1], (p[2] + off[2] - 8) / 16 * sc[2]
            if flip: y = -y
            x, y = x*math.cos(rz) - y*math.sin(rz), x*math.sin(rz) + y*math.cos(rz)
            x, z = x*math.cos(ry) + z*math.sin(ry), -x*math.sin(ry) + z*math.cos(ry)
            y, z = y*math.cos(rx) - z*math.sin(rx), y*math.sin(rx) + z*math.cos(rx)
            return x + tr[0]/16, y + tr[1]/16, z + tr[2]/16
        def res(t):
            n = 0
            while t.startswith('#') and n < 10: t = tex.get(t[1:], t); n += 1
            return None if t.startswith('#') else t
        for e in els:
            f, t, ro = e['from'], e['to'], e.get('rotation')
            for d, fc in e['faces'].items():
                ref = res(fc['texture'])
                if not ref: continue
                if ref not in cache: cache[ref] = texture(ref)
                img = cache[ref]; tw, th = img.size
                if fc.get('tintindex') is not None and tints and str(fc['tintindex']) in tints:
                    img = tinted(img, tints[str(fc['tintindex'])])
                c3 = [xf(rot_el(p, ro)) for p in corners(d, f, t)]
                if flip: c3 = [c3[3], c3[2], c3[1], c3[0]]
                ux, uy = c3[1][0]-c3[0][0], c3[1][1]-c3[0][1]; vx, vy = c3[3][0]-c3[0][0], c3[3][1]-c3[0][1]
                if ux*vy - uy*vx >= -1e-9: continue  # facing away (screen y is up here: a front face winds clockwise)
                # shade by the face's turned normal: top lit, the left side a little darker, the right side more
                n0 = [c3[1][q]-c3[0][q] for q in range(3)]; n1 = [c3[3][q]-c3[0][q] for q in range(3)]
                nx = -(n0[1]*n1[2]-n0[2]*n1[1]); ny = -(n0[2]*n1[0]-n0[0]*n1[2]); nz = -(n0[0]*n1[1]-n0[1]*n1[0])
                L = math.sqrt(nx*nx+ny*ny+nz*nz) or 1; nx, ny = nx/L, ny/L
                shade = 1.0 if e.get('shade') is False else (1.0 if ny > .45 else (.8 if nx < 0 else .6))
                u0, v0, u1, v1 = fc.get('uv') or UVD[d](f, t)
                if flip: v0, v1 = v1, v0
                r = fc.get('rotation', 0)
                nu = max(1, int(round(abs(u1 - u0) * tw / 16))); nv = max(1, int(round(abs(v1 - v0) * th / 16)))
                def at(a, b):
                    top = [c3[0][q] + (c3[1][q]-c3[0][q])*a for q in range(3)]; bot = [c3[3][q] + (c3[2][q]-c3[3][q])*a for q in range(3)]
                    return [top[q] + (bot[q]-top[q])*b for q in range(3)]
                for i in range(nu):
                    for jj in range(nv):
                        tx_ = int(min(u0, u1)*tw/16) + i; ty_ = int(min(v0, v1)*th/16) + jj
                        if not (0 <= tx_ < tw and 0 <= ty_ < th): continue
                        px = img.getpixel((tx_, ty_))
                        if px[3] < 100: continue
                        a0, a1 = i/nu, (i+1)/nu; b0, b1 = jj/nv, (jj+1)/nv
                        if u1 < u0: a0, a1 = 1-a1, 1-a0
                        if v1 < v0: b0, b1 = 1-b1, 1-b0
                        pts = [(a0, b0), (a1, b0), (a1, b1), (a0, b1)]
                        if r == 90: pts = [(1-b, a) for a, b in pts]
                        elif r == 180: pts = [(1-a, 1-b) for a, b in pts]
                        elif r == 270: pts = [(b, 1-a) for a, b in pts]
                        P = [at(a, b) for a, b in pts]
                        quads.append((sum(p[2] for p in P) / 4, [(p[0], p[1]) for p in P],
                                      (int(px[0]*shade), int(px[1]*shade), int(px[2]*shade), 255)))
    k, cx, cy = 1.0, 0.0, 0.0
    if fit and quads:
        xs = [x for q in quads for x, _ in q[1]]; ys = [y for q in quads for _, y in q[1]]
        k = (1 - 2/size) / max(max(xs) - min(xs), max(ys) - min(ys)); cx = (max(xs) + min(xs))/2; cy = (max(ys) + min(ys))/2
    quads.sort(key=lambda q: q[0])
    from PIL import ImageDraw
    big = Image.new('RGBA', (W, W)); dr = ImageDraw.Draw(big)
    for _, pts, col in quads: dr.polygon([(W/2 + (x-cx)*k*W, W/2 - (y-cy)*k*W) for x, y in pts], fill=col)
    return big.resize((size, size), Image.NEAREST)

# Biome tiles: a slab of the biome's ground with what grows or stands on it, all real blocks (End Stone is the
# ground everywhere, docs/THEME.md); n: [ground model, decoration model or None, flip]
SLAB = lambda t: {'textures': {'a': t}, 'elements': [{'from': [0, 0, 0], 'to': [16, 6, 16], 'faces': {d: {'texture': '#a'} for d in ('up', 'down', 'north', 'south', 'east', 'west')}}]}
BIOMES = {
 'wastes': [SLAB('minecraft:block/end_stone'), None], 'grove': [SLAB('minecraft:block/end_stone'), 'endoverhaul:block/grove_sprout'],
 'margin': [SLAB('minecraft:block/end_stone'), 'endoverhaul:block/void_well'], 'kelp': [SLAB('endoverhaul:block/void_slate'), 'endoverhaul:block/void_tendril'],
 'crystal': [SLAB('minecraft:block/end_stone'), 'endoverhaul:block/shelf_crystal_cluster'], 'reaches': [SLAB('minecraft:block/end_stone'), None],
 'inverted': [SLAB('minecraft:block/end_stone'), 'endoverhaul:block/upfall_cluster', 1], 'domain': [SLAB('minecraft:block/end_stone'), 'endoverhaul:block/domain_coral_fan'],
}
def biome(n, size):
    b = BIOMES[n]; parts = [(b[0], (0, 0, 0), None)]
    if b[1]: parts.append((b[1], (0, 6, 0), None))
    return scene(parts, size, GUI_BLOCK, fit=True, flip=len(b) > 2)

def item(spec, size):
    spec, _, tn = spec.partition(':') if spec.count(':') == 0 else (':'.join(spec.split(':')[:2]), '', ':'.join(spec.split(':')[2:]))
    tints = dict(t.split('=') for t in tn.split(':') if t) or None
    ns, p = rl(spec)
    ch = model_chain(ns + ':item/' + p)
    names = [n for _, n in ch]
    if any(n.endswith(('item/generated', 'item/handheld')) for n in names) or not any('elements' in j for j, _ in ch):
        tex = {}
        for j, _ in ch:
            for k, v in j.get('textures', {}).items(): tex.setdefault(k, v)
        out = Image.new('RGBA', (16, 16))
        for i in range(5):
            if 'layer%d' % i in tex: out = Image.alpha_composite(out, frame(texture(tex['layer%d' % i])))
        return out if size == 16 else out.resize((size, size), Image.NEAREST)
    return iso(ns + ':item/' + p, size, tints)

def load(spec, size=16):
    if spec.startswith('potion:'): return potion(spec[7:])
    if spec.startswith('egg:'): return egg(*spec[4:].split(':'))
    if spec.startswith('map:'): return filled_map(spec[4:])
    if spec.startswith('crop:'): return crop(spec[5:])
    if spec.startswith('chest:'): return chest(spec[6:])
    if spec.startswith('item:'): return item(spec[5:], size)
    if spec.startswith('model:'):
        parts = spec[6:].split(':')
        return iso(parts[0] + ':' + parts[1], size, dict(t.split('=') for t in parts[2:]) or None)
    if spec.startswith('fx:'): return frame(Image.open(path('m:mob_effect/' + spec[3:])))
    if spec == 'orb': return orb()
    return frame(Image.open(path(spec)))

def is3d(spec):
    if spec.startswith('model:'): return True
    if not spec.startswith('item:'): return False
    ns, p = rl(':'.join(spec[5:].split(':')[:2]))
    ch = model_chain(ns + ':item/' + p)
    return not any(n.endswith(('item/generated', 'item/handheld')) for _, n in ch) and any('elements' in j for j, _ in ch)

def pack(img):
    w = img.size[0]
    cols = {img.getpixel((x, y)) for x in range(w) for y in range(w)}
    if len(cols) > 88:
        a = img.getchannel('A'); img = img.convert('RGB').quantize(86).convert('RGBA'); img.putalpha(a)
    pal, idx = [], []
    for y in range(w):
        for x in range(w):
            p = img.getpixel((x, y))
            c = '' if p[3] < 100 else '%02x%02x%02x' % p[:3]
            if c not in pal: pal.append(c)
            idx.append(pal.index(c))
    assert len(pal) <= 90, 'palette too big: %d' % len(pal)
    return [pal, ''.join(chr(35 + i if 35 + i != 92 else 126) for i in idx)] + ([w] if w != 16 else [])

def main():
    icons, big, missing = {}, {}, []
    for n, s in sorted(ICONS.items()):
        try:
            icons[n] = pack(load(s))
            if is3d(s): big[n] = pack(load(s, 32))
            elif s.startswith('fx:'): big[n] = pack(Image.open(path('m:mob_effect/' + s[3:])).convert('RGBA'))  # 18 px, as drawn
        except FileNotFoundError as e: missing.append('%s (%s)' % (n, e.filename))
    if missing: sys.exit('missing textures: ' + ', '.join(missing))
    if len(sys.argv) > 2:  # preview sheet: python3 scripts/book-textures.py <client> sheet.png
        names = sorted(ICONS); cols = 12; sheet = Image.new('RGBA', (cols*72, ((len(names)+cols-1)//cols)*72), (40, 34, 52, 255))
        from PIL import ImageDraw
        d = ImageDraw.Draw(sheet)
        for i, n in enumerate(names):
            im = load(ICONS[n], 32) if is3d(ICONS[n]) else load(ICONS[n]).resize((32, 32), Image.NEAREST)
            x, y = (i % cols)*72, (i // cols)*72
            sheet.alpha_composite(im.resize((64, 64), Image.NEAREST), (x+4, y)); d.text((x+2, y+62), n[:13], fill=(255, 255, 255, 255))
        sheet.save(sys.argv[2])
    biomes = {n: pack(biome(n, 32)) for n in BIOMES}
    blocks = {c: pack(load(s)) + [t] for c, (s, t) in BLOCKS.items()}
    out = os.path.join(ROOT, 'book/tex.js')
    with open(out, 'w') as f:
        f.write('// Generated by scripts/book-textures.py: real mod and Minecraft textures for the icons and 3D blocks.\n')
        f.write('// Each entry: [palette (hex, "" = clear), indices as chars from code 35 ("\\\\" is written as "~"), width if not 16].\n')
        f.write('// icons: 16 px (ICONPIX, the 3D item models); big: 32 px isometric block items for the pages; biomes: BIOME tiles.\n')
        f.write('window.TEX = ' + json.dumps({'icons': icons, 'big': big, 'biomes': biomes, 'blocks': blocks}, separators=(',', ':')) + ';\n')
    print(out, len(icons), 'icons', len(big), 'big (isometric blocks, effects)', len(biomes), 'biome tiles', len(blocks), 'blocks', os.path.getsize(out), 'bytes')

if __name__ == '__main__': main()
