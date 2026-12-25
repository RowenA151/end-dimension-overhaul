#!/usr/bin/env python3
"""Builds the bundled ETF pack (src/main/resources/resourcepacks/etf_variants) from the mob textures.

Every creature texture gets random variants for Entity Texture Features, picked per mob (by its UUID) and, for mobs
that live in more than one biome, leaning on the biome it was first seen in:
  2 pale   bleached, a little lighter (the Shelf's and the Wastes' worn look)
  3 deep   darker and drawn a fifth of the way to the End's dusk violet (the Obsidian Wastes' and the Kelp Forest's)
  4 mottled  the same colours with soft darker and lighter blotches, so a herd isn't stamped from one mould
Mobs whose colour means something (Breath Grazer coats, Tear Frog colours, which match their drops) keep their hue:
they get the mottled variant and a dusk one (darker, same hue) instead.

Glow follows the variant:
- A mob with a GeckoLib glow layer (<name>_glowmask.png) gets glowmask variants with the same rules and weights, so
  ETF (which seeds every rule of one mob from its UUID) picks the matching glow for each body.
- Any other mob gets an ETF emissive layer (<name>_e.png, and one beside each variant) of the texture's brightest,
  most saturated pixels (eyes, veins). ETF draws _e layers itself only for vanilla models; for our GeckoLib mobs
  compat/EtfGlowLayer draws them, through ETF's own API.
Bosses (the Eyrie Sovereign, the Threshold Keeper) keep one look and only glow.

Run from the repo root: python3 scripts/etf-pack.py [--sheet out.png]   (--sheet also draws every variant on one image)
"""
import colorsys, os, random, shutil, sys
from PIL import Image, ImageDraw

SRC = 'src/main/resources/assets/endoverhaul/textures/entity/'
OUT = 'src/main/resources/resourcepacks/etf_variants/'
ENT = OUT + 'assets/endoverhaul/optifine/random/entity/'
TEX = OUT + 'assets/endoverhaul/textures/entity/'

E = 'endoverhaul:'
# texture -> (biomes leaning pale, biomes leaning deep); None: random only (one biome, or a dungeon's).
MOBS = {
    'void_drifter': ([E + 'crystal_shelf'], [E + 'void_kelp_forest', E + 'obsidian_wastes']),
    'breath_grazer': ([E + 'crystal_shelf'], [E + 'chorus_grove']),
    'wyrm': ([E + 'end_wastes'], [E + 'chorus_grove']),
    'wyrm_shadow': None,
    'elder_wyrm': ([E + 'end_wastes'], [E + 'chorus_grove']),
    'the_first': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_wellkeeper': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_mender': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_gatherer': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_wayfinder': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_mourner': ([E + 'end_wastes'], [E + 'first_margin']),
    'the_first_elder': ([E + 'end_wastes'], [E + 'first_margin']),
    'end_brewer': None,
    'overfull': None,
    'ingestor': None,
    'aberrant_enderman': ([E + 'end_wastes'], [E + 'void_kelp_forest']),
    'void_mote': ([E + 'crystal_shelf'], [E + 'void_kelp_forest', E + 'obsidian_wastes']),
    'hollow': None,
    'peeled': ([E + 'end_wastes'], [E + 'obsidian_wastes']),
    'hushed_peeled': None,
    'custodian': None,
    'stilled': None,
    'wick': None,
    'knucklebone': None,  # its three houses are its variants
    'eggshell_knucklebone': None,
    'yoked': None,
    'shellless_shulker': ([E + 'end_wastes'], [E + 'obsidian_wastes']),
    'tear_cube': ([E + 'end_wastes'], [E + 'void_kelp_forest']),
    'scutter': None,
    'hushed_scutter': None,
    'gale_scutter': None,
    'shardmole': None,
    'storm_shardmole': None,
    'chorus_moth': None,
    'chorus_crawler': ([E + 'end_wastes'], [E + 'chorus_grove']),
    'chorus_crawler_full': ([E + 'end_wastes'], [E + 'chorus_grove']),
    'chorus_crawler_nymph': ([E + 'end_wastes'], [E + 'chorus_grove']),
    'seam_crawler': None,
    'chime_crawler': None,
    'chainbound_crawler': None,
    'shellward': None,
    'lith': ([E + 'crystal_shelf', E + 'ribbons'], [E + 'obsidian_wastes', E + 'duskcap_forest']),
    'puffwisp': ([E + 'crystal_shelf'], [E + 'obsidian_wastes', E + 'duskcap_forest']),
    'onlooker': ([E + 'crystal_shelf', E + 'ribbons'], [E + 'void_kelp_forest', E + 'obsidian_wastes']),
    'skyray': None,
    'moonfish': None,
    'rasp': None,
    'skylance': None,
    'gloamfish': None,
    'tideray': None,
    'bellfish': None,
    'deepwisp': None,
    'reedlance': None,
    'vaulter': None,
    'wild_dragon': ([E + 'crystal_shelf', E + 'ribbons'], [E + 'obsidian_wastes', E + 'duskcap_forest']),
    'young_dragon': None,
    'veilwing_eyas': None,
    'sky_dragon': ([E + 'halo', E + 'wyrm_cradle'], [E + 'high_roost']),
}
# Colour is identity here (a Grazer's coat, a frog's colour and its Froglight, a Tear Cube full of water): keep the hue.
KEEP_HUE = {'breath_grazer', 'breath_grazer_lavender', 'breath_grazer_rose_gold',
            'tear_frog_violet', 'tear_frog_teal', 'tear_frog_pale', 'tear_cube_water'}
MOBS['tear_cube_water'] = MOBS['tear_cube']
for _n in ('breath_grazer_lavender', 'breath_grazer_rose_gold'):
    MOBS[_n] = MOBS['breath_grazer']
for _n in ('tear_frog_violet', 'tear_frog_teal', 'tear_frog_pale'):
    MOBS[_n] = ([E + 'crystal_shelf'], [E + 'void_kelp_forest'])
# Bosses keep a single look but still glow.
EMISSIVE_ONLY = ['threshold_keeper', 'cluster_dragon', 'great_crab', 'the_gathered', 'gathered_hand', 'true_wyrm']


def shift(im, dh, ds, dv):
    out = im.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            h = (h + dh) % 1.0
            s = min(1.0, max(0.0, s * ds))
            v = min(1.0, max(0.0, v * dv))
            r2, g2, b2 = colorsys.hsv_to_rgb(h, s, v)
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    return out


DUSK = (62, 44, 96)


def deep(im, k=0.2):
    """Darker and cooler: value down a fifth, then a fifth of the way toward the End's dusk violet (keeps End Stone
    creatures stone-like instead of turning them tan, and purple ones richer instead of blue)."""
    out = shift(im, 0.0, 1.1, 0.8)
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (round(r + (DUSK[0] - r) * k), round(g + (DUSK[1] - g) * k), round(b + (DUSK[2] - b) * k), a)
    return out


def noise(w, h, cell, seed):
    """Smooth value noise in -1..1, `cell` texels a lattice step (bilinear between seeded corners)."""
    rnd = random.Random(seed)
    gw, gh = w // cell + 2, h // cell + 2
    grid = [[rnd.uniform(-1, 1) for _ in range(gw)] for _ in range(gh)]
    out = [[0.0] * w for _ in range(h)]
    for y in range(h):
        fy, iy = (y / cell) % 1.0, y // cell
        sy = fy * fy * (3 - 2 * fy)
        for x in range(w):
            fx, ix = (x / cell) % 1.0, x // cell
            sx = fx * fx * (3 - 2 * fx)
            top = grid[iy][ix] * (1 - sx) + grid[iy][ix + 1] * sx
            bot = grid[iy + 1][ix] * (1 - sx) + grid[iy + 1][ix + 1] * sx
            out[y][x] = top * (1 - sy) + bot * sy
    return out


def mottle(im, seed, keep):
    """Soft blotches: value up and down by up to 22%, saturation a touch with it. `keep` pixels (the glow) stay put."""
    out = im.copy()
    px = out.load()
    cell = max(2, min(im.width, im.height) // 16)
    n = noise(im.width, im.height, cell, seed)
    k = keep.load() if keep is not None else None
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0 or (k is not None and k[x, y][3] > 0):
                continue
            t = n[y][x]
            t = max(-1.0, min(1.0, t * 1.6))
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            v = min(1.0, max(0.0, v * (1 + 0.22 * t)))
            s = min(1.0, max(0.0, s * (1 + 0.08 * t)))
            r2, g2, b2 = colorsys.hsv_to_rgb(h, s, v)
            px[x, y] = (round(r2 * 255), round(g2 * 255), round(b2 * 255), a)
    return out


def variants(name, base, keep):
    """The variant images 2.. for one texture, in order."""
    seed = sum(map(ord, name)) * 7919
    if name in KEEP_HUE:
        return [mottle(base, seed, keep), shift(base, 0.0, 1.05, 0.8)]
    return [shift(base, 0.0, 0.55, 1.12), deep(base), mottle(base, seed, keep)]


def glow_variant(name, glow, i):
    """Glowmask variant i (2..): coloured as the body's variant i is (a mottled body keeps its glow)."""
    if name in KEEP_HUE:
        return None if i == 2 else shift(glow, 0.0, 1.05, 0.9)
    return [shift(glow, 0.0, 0.55, 1.12), shift(glow, 0.0, 1.2, 0.95), None][i - 2]


def emissive(im):
    """The brightest saturated pixels: what reads as eyes and glow on these textures. Empty if there are none."""
    out = Image.new('RGBA', im.size, (0, 0, 0, 0))
    src, dst = im.load(), out.load()
    n = 0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = src[x, y]
            if a < 128:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if v >= 0.86 and s >= 0.35:
                dst[x, y] = (r, g, b, 255)
                n += 1
    return out if n else None


def masked(im, mask):
    if mask is None:
        return None
    out = Image.new('RGBA', im.size, (0, 0, 0, 0))
    src, m, dst = im.load(), mask.load(), out.load()
    for y in range(im.height):
        for x in range(im.width):
            if m[x, y][3] > 0:
                r, g, b, _ = src[x, y]
                dst[x, y] = (r, g, b, 255)
    return out


def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


def rules(biomes, count, slots):
    """Properties lines: `slots` maps variant position (1..count) to the texture index this file uses there."""
    lines = ['# End Overhaul mob variants for Entity Texture Features (generated by scripts/etf-pack.py)']
    rule = 1
    if biomes:
        # pale lean, then deep lean: the mob's own look half the time, the biome's variant 35%, mottled the rest
        for lean, which in ((biomes[0], 2), (biomes[1], 3)):
            if which > count:
                continue
            if count == 4:
                lines += [f'textures.{rule}={slots[0]} {slots[which - 1]} {slots[3]}', f'weights.{rule}=50 35 15']
            else:
                lines += [f'textures.{rule}={slots[0]} {slots[which - 1]}', f'weights.{rule}=60 40']
            lines += [f'biomes.{rule}={" ".join(lean)}']
            rule += 1
    rest = 100 - 40 if count == 4 else 100 - 30
    each = (100 - rest) // (count - 1)
    lines += [f'textures.{rule}=' + ' '.join(str(s) for s in slots[:count]),
              f'weights.{rule}={rest} ' + ' '.join([str(each)] * (count - 1))]
    return '\n'.join(lines) + '\n'


def main():
    sheet = sys.argv[sys.argv.index('--sheet') + 1] if '--sheet' in sys.argv else None
    shutil.rmtree(OUT + 'assets', ignore_errors=True)
    rows = []
    for name, biomes in MOBS.items():
        base = Image.open(SRC + name + '.png').convert('RGBA')
        glow_path = SRC + name + '_glowmask.png'
        glow = Image.open(glow_path).convert('RGBA') if os.path.exists(glow_path) else None
        vs = variants(name, base, glow)
        count = 1 + len(vs)
        for i, im in enumerate(vs, start=2):
            save(im, ENT + f'{name}{i}.png')
        with open(ENT + name + '.properties', 'w') as f:
            f.write(rules(biomes, count, list(range(1, count + 1))))
        glows = [glow]
        if glow is not None:
            # GeckoLib draws <name>_glowmask over the body: vary it in step (same rules, same weights).
            slots = [1]
            for i in range(2, count + 1):
                g = glow_variant(name, glow, i)
                if g is None:
                    slots.append(1)
                    glows.append(glow)
                else:
                    save(g, ENT + f'{name}_glowmask{i}.png')
                    slots.append(i)
                    glows.append(g)
            with open(ENT + name + '_glowmask.properties', 'w') as f:
                f.write(rules(biomes, count, slots))
        else:
            # The glow sits on the same pixels in every variant (found on the original), in each variant's own colours.
            mask = emissive(base)
            for i, im in enumerate([base] + vs, start=1):
                e = masked(im, mask)
                glows.append(e) if i > 1 else None
                if e is not None:
                    save(e, (TEX + name if i == 1 else ENT + f'{name}{i}') + '_e.png')
            glows[0] = masked(base, mask)
        rows.append((name, [base] + vs, glows, 'glowmask' if glow is not None else '_e'))
    for name in EMISSIVE_ONLY:
        base = Image.open(SRC + name + '.png').convert('RGBA')
        e = emissive(base)
        if e is not None:
            save(e, TEX + name + '_e.png')
        rows.append((name, [base], [e], '_e'))
    with open(OUT + 'pack.mcmeta', 'w') as f:
        f.write('{\n  "pack": {\n    "description": "End Overhaul: mob variants and glow for Entity Texture Features",\n    "pack_format": 34\n  }\n}\n')
    if sheet:
        draw_sheet(rows, sheet)


def draw_sheet(rows, path):
    """Every texture and its variants, each with its glow added on top, one mob a row, in three columns of mobs."""
    cell, label, pad, per = 128, 150, 6, 3
    cols = max(len(r[1]) for r in rows)
    block_w = label + cols * (cell + pad) + pad
    n_rows = (len(rows) + per - 1) // per
    w, h = per * block_w, 30 + n_rows * (cell + pad) + pad
    img = Image.new('RGB', (w, h), (24, 20, 30))
    d = ImageDraw.Draw(img)
    for b in range(per):
        for c, title in enumerate(['1 base', '2 pale (mottled)', '3 deep (dusk)', '4 mottled']):
            d.text((b * block_w + label + c * (cell + pad) + pad, 10), title, fill=(200, 190, 220))
    for idx, (name, ims, glows, kind) in enumerate(rows):
        bx, y = (idx // n_rows) * block_w, 30 + (idx % n_rows) * (cell + pad)
        d.text((bx + 8, y + cell // 2 - 12), name, fill=(235, 230, 245))
        d.text((bx + 8, y + cell // 2 + 2), f'glow: {kind}' if any(g is not None for g in glows) else 'no glow', fill=(150, 140, 170))
        for c, im in enumerate(ims):
            g = glows[c] if c < len(glows) else None
            t = im.copy()
            if g is not None:
                t = Image.alpha_composite(t, g)
            scale = min(cell / t.width, cell / t.height)
            t = t.resize((max(1, int(t.width * scale)), max(1, int(t.height * scale))), Image.NEAREST)
            bg = Image.new('RGBA', (cell, cell), (40, 36, 48, 255))
            bg.alpha_composite(t, ((cell - t.width) // 2, (cell - t.height) // 2))
            img.paste(bg.convert('RGB'), (bx + label + c * (cell + pad) + pad, y))
    os.makedirs(os.path.dirname(path) or '.', exist_ok=True)
    img.save(path)


if __name__ == '__main__':
    sys.exit(main())
