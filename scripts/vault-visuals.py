#!/usr/bin/env python3
"""Vault identities (visual pass, 2026-12-16): textures and block models for the mod's five vaults.

Each vault gets its own material, face design, front motif, lit-state glow and model silhouette, so they no longer read as
recolours of vanilla's trial vault:
  guarded_vault  Domain City, shulker-guarded: dark shulker-shell body (2026-12-18: no longer purpur, so it never reads
                 as the Top Vault at range), a clamp with a magenta seam, louvred sides, four shulker-purple corner posts
                 (chains when sealed).
  top_vault      top of a Domain City's tallest tower: purpur pillar clad in gold, an arched window under a crown, a gold
                 plinth, four gold crown finials and a tall gold spire on top (a pointed silhouette at range).
  cracked_vault  Decaying City: crumbled purpur, one crack down the shell, two louvres gone, no glow, its lid pried ajar.
  eyrie_vault    the dragon's hoard: obsidian with dragon-scale crimson, a dragon eye (shut while it waits, open and
                 violet when active), two horns on top.
  ruin_vault     Threshold Ruin, Trial Key: Void Slate bricks, a keyhole with an aqua glow, verdigris copper bands.

The lit pixels of every on/ejecting texture are also drawn as a full-bright overlay (neoforge_data block/sky light 15),
so a vault's glow colour reads in the dark. The vault cage (vanilla's template_vault) is kept in every model, so the
item a keyed vault shows still floats inside.

Usage: python3 scripts/vault-visuals.py [assets-dir]   (default src/main/resources/assets/endoverhaul)
Writes textures/block/<vault>_*.png and models/block/<vault>*.json. Do not hand-edit the generated JSON.
"""
import json
import os
import sys

from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul')
TEX = os.path.join(OUT, 'textures/block')
MOD = os.path.join(OUT, 'models/block')


def hexc(h):
    return ((h >> 16) & 255, (h >> 8) & 255, h & 255, 255)


def noise(x, y, seed):
    """A stable 0..1 hash per pixel."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


# ---------------------------------------------------------------------------------------------------------------
# Palettes. Each char of a grid is a colour; material chars (a, A, q, b, B, p) take a light per-pixel noise between
# shades. Glow chars (h dim, g mid, G bright) change with the state.
#   . transparent (a window into the cage)   # the vault's darkest outline
#   a/A/q  body material mid/light/dark      b/B/p  trim mid/light/dark      x/X  accent mid/light
# ---------------------------------------------------------------------------------------------------------------
PAL = {
    'guarded_vault': dict(
        a=[0x3E2E4C, 0x45344F, 0x372842], A=[0x5E4670, 0x56406A], q=[0x281C34, 0x22182C], b=[0x8E5E9E, 0x96669F, 0x845894],
        B=[0xB98AC4, 0xAD7EB8], p=[0x3A1E4E, 0x341A46], dark=0x120A1A, x=[0x906590], X=[0xE4CCE4],
        glow={'off': (0x4E2E52, 0x6A3A6A, 0x5E405E), 'on': (0xC02888, 0xFF4FB8, 0xFFA8DC), 'eject': (0xFF4FB8, 0xFFA8DC, 0xFFE6F6)}),
    'top_vault': dict(
        a=[0xB286B2, 0xAC7BAC, 0xBA95BA], A=[0xF0D27A, 0xE6C466], q=[0x906590, 0x86598A], b=[0xD9A42E, 0xE6B440, 0xC99628],
        B=[0xFFE38A, 0xFFD45C], p=[0x8A5A12, 0x7A4E0E], dark=0x2E1A3A, x=[0xF2B43A], X=[0xFFFBE0],
        glow={'off': (0x6A4A2A, 0x8A6A3A, 0x5A3E22), 'on': (0xE09A2A, 0xFFD45C, 0xFFF0B0), 'eject': (0xFFD45C, 0xFFF0B0, 0xFFFFF0)}),
    'cracked_vault': dict(
        a=[0x7E6A7A, 0x86707F, 0x6E5C6C], A=[0x9A8898, 0xA4949F], q=[0x54444F, 0x4A3C46], b=[0x6A665C, 0x5E5A52, 0x726E62],
        B=[0x8A8678], p=[0x403C36, 0x36322E], dark=0x1E1422, x=[0x4C3050], X=[0xC9BDA9],
        glow={'off': (0x3A2A3E, 0x4C3050, 0x2E2032), 'on': (0x3A2A3E, 0x4C3050, 0x2E2032), 'eject': (0x3A2A3E, 0x4C3050, 0x2E2032)}),
    'eyrie_vault': dict(
        a=[0x100C1C, 0x06030B, 0x1A1426], A=[0x271E3D, 0x3B2754], q=[0x000001, 0x050208], b=[0x8E1A4E, 0x9E2058, 0x7E1446],
        B=[0xD0407E, 0xC2306E], p=[0x3E0820, 0x4A0A28], dark=0x020104, x=[0xD8C8A8, 0xCCBA96], X=[0xF2E8CE],
        glow={'off': (0x4A1430, 0x6E1A40, 0x2A0A1C), 'on': (0x7A2ED0, 0xB070FF, 0xE0C4FF), 'eject': (0xB070FF, 0xE0C4FF, 0xFFF6FF)}),
    'ruin_vault': dict(
        a=[0x292941, 0x323250, 0x212135], A=[0x44446D, 0x4E4E7A], q=[0x11111F, 0x161628], b=[0x2F8A7A, 0x3A9A8A, 0x287A6C],
        B=[0x7FD6C4, 0x5EC0AE], p=[0x1F5048, 0x1A443E], dark=0x08080F, x=[0xB87A4A, 0xA86E42], X=[0xE0A070],
        glow={'off': (0x1A3A3A, 0x245050, 0x16302E), 'on': (0x1FA89C, 0x4FE6D6, 0xB8FFF6), 'eject': (0x4FE6D6, 0xB8FFF6, 0xF0FFFE)}),
}

# ---------------------------------------------------------------------------------------------------------------
# Face designs, 16 rows of 16 chars. A dict per vault: front, front_off (optional: the resting front, e.g. the Eyrie's
# shut eye), side, top, bottom. Window holes must stay within rows 3..15 of the front/sides (the cage's inner faces
# show those rows).
# ---------------------------------------------------------------------------------------------------------------
FACES = {
    'guarded_vault': dict(
        front=[
            "bbbbbbbbbbbbbbbb",
            "bBBBBBBBBBBBBBBp",
            "bB##aaaaaaaa##Bp",
            "bB..qAAAAAAq..Bp",
            "bBpp#aaaaaa#ppBp",
            "bB..qaaaaaaq..Bp",
            "bBppqqqqqqqqppBp",
            "bB..#hgGGgh#..Bp",
            "bBpp#hgGGgh#ppBp",
            "bB..qAAAAAAq..Bp",
            "bBppqaaaaaaqppBp",
            "bB..qaaaaaaq..Bp",
            "bB##qqqqqqqq##Bp",
            "bBBBBBBBBBBBBBBp",
            "bpppppppppppppppp"[:16],
            "pppppppppppppppp"],
        side=[
            "bbbbbbbbbbbbbbbb",
            "bAAAAAAAAAAAAAAp",
            "bAaaaaaaaaaaaaqp",
            "bAa#..#qq#..#aqp",
            "bAa#pp#hh#pp#aqp",
            "bAa#..#gg#..#aqp",
            "bAa#pp#gg#pp#aqp",
            "bAa#..#gg#..#aqp",
            "bAa#pp#gg#pp#aqp",
            "bAa#..#hh#..#aqp",
            "bAa#pp#qq#pp#aqp",
            "bAa#..#qq#..#aqp",
            "bAaaaaaaaaaaaaqp",
            "bAqqqqqqqqqqqqqp",
            "bppppppppppppppp",
            "pppppppppppppppp"],
        top=[
            "bbbbbbbbbbbbbbbb",
            "bBBBBBBBBBBBBBBp",
            "bBaaaaaaaaaaaaBp",
            "bBaAAAAAAAAAAqBp",
            "bBaAbbbbbbbbqqBp",
            "bBaAbBBBBBBpqqBp",
            "bBaAbBhgghBpqqBp",
            "bBaAbBgGGgBpqqBp",
            "bBaAbBgGGgBpqqBp",
            "bBaAbBhgghBpqqBp",
            "bBaAbBppppppqqBp",
            "bBaAbpppppppqqBp",
            "bBaqqqqqqqqqqqBp",
            "bBaaaaaaaaaaaaBp",
            "bBBBBBBBBBBBBBBp",
            "pppppppppppppppp"],
        bottom=None),
    'top_vault': dict(
        front=[
            "BBBBBBBBBBBBBBBB",
            "Bbbbbgbggbgbbbbp",
            "Bbbbbggggggbbbbp",
            "BbAAApBBBBpAAAbp",
            "BbAaApB..BpAaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAapB....BpaAbp",
            "BbAqpBBBBBBpqAbp",
            "BbqqqppppppqqqbB",
            "BhhhhhhhhhhhhhhB",
            "pppppppppppppppp"],
        side=[
            "BBBBBBBBBBBBBBBB",
            "BbbbbbbbbbbbbbbB",
            "BbAaAqAaAaAqAabp",
            "BbAaApBBBBpqAabp",
            "BbAaAB....BqAabp",
            "BbAaAB....BqAabp",
            "BbAaAB....BqAabp",
            "BbAaABhhhhBqAabp",
            "BbAaAB....BqAabp",
            "BbAaAB....BqAabp",
            "BbAaAB....BqAabp",
            "BbAaApBBBBpqAabp",
            "BbAaAqAaAaAqAabp",
            "BbqqqqqqqqqqqqbB",
            "BhhhhhhhhhhhhhhB",
            "pppppppppppppppp"],
        top=[
            "BBBBBBBBBBBBBBBB",
            "BbbbbbbbbbbbbbbB",
            "BbaaaaaBBaaaaabp",
            "BbaBaaaBBaaaBabp",
            "BbaaBaaBBaaBaabp",
            "BbaaaBaBBaBaaabp",
            "BbaaaaBggBaaaabp",
            "BbBBBBgGGgBBBBbp",
            "BbBBBBgGGgBBBBbp",
            "BbaaaaBggBaaaabp",
            "BbaaaBaBBaBaaabp",
            "BbaaBaaBBaaBaabp",
            "BbaBaaaBBaaaBabp",
            "BbaaaaaBBaaaaabp",
            "BbpppppppppppppB",
            "pppppppppppppppp"],
        bottom=None),
    'cracked_vault': dict(
        front=[
            "bbbbbbbbbbbbbbbb",
            "bBBBBBBBBB#BBBBp",
            "bB##aaaaaa#a##Bp",
            "bB..qAAAAA#q..Bp",
            "bBpp#aaaa#a#ppBp",
            "bB..qaaaa#aq..Bp",
            "bBppqqqq#qqqppBp",
            "bB..#qqq#qq#..Bp",
            "bBp.#qq#qqq#.pBp",
            "bB..qAA#AAAq..Bp",
            "bBppqa#aaaaqppBp",
            "bB..qa#aaaaq..Bp",
            "bB##q#qqqqqq##Bp",
            "bBBBB#BBBBBBBBBp",
            "bpppp#pppppppppp",
            "pppppppppppppppp"],
        side=[
            "bbbbbbbbbbbb#bbb",
            "bAAAAAAAAAAA#AAp",
            "bAaaaaaaaaa#aaqp",
            "bAa#..#qq#.#.aqp",
            "bAa#pp#qq#..#aqp",
            "bAa#..#qq#..#aqp",
            "bAa#p.#qq#.p#aqp",
            "bAa#..#qq#..#aqp",
            "bAa#pp#qq#pp#aqp",
            "bAa#.#.qq#..#aqp",
            "bAa#p#p#q#pp#aqp",
            "bAa#..#q##..#aqp",
            "bAaaaaa#aaaaaaqp",
            "bAqqqqqq#qqqqqqp",
            "bpppppppp#pppppp",
            "pppppppppppppppp"],
        top=[
            "bbbbbbbbbbbbbbbb",
            "bBBBBBBB#BBBBBBp",
            "bBaaaaaa#aaaaaBp",
            "bBaAAAAA#AAAAqBp",
            "bBaAbbbb#bbbaqBp",
            "bBaAbBBB#BBpaqBp",
            "bBaAbB##q#ppaqBp",
            "bB###Bq#qq#####p",
            "bBaAbB#qqqBpaqBp",
            "bBaAbBp#BBBpaqBp",
            "bBaAbBpp#pppaqBp",
            "bBaAbppp#pppaqBp",
            "bBaqqqqq#qqqqqBp",
            "bBaaaaa#aaaaaaBp",
            "bBBBBBB#BBBBBBBp",
            "ppppppp#pppppppp"],
        bottom=None),
    'eyrie_vault': dict(
        front=[
            "pbbppbbppbbppbbp",
            "bBpbbBpbbBpbbBpb",
            "bpbBpbbBpbbBpbBp",
            "aaaaaaaaaaaaaaaa",
            "qAAAqqqqqqqqAAAq",
            "qAAq##hhhh##qAAq",
            "qAq#hgg..ggh#qAq",
            "qq#hgGG..GGgh#qq",
            "qq#hgGG..GGgh#qq",
            "qAq#hgg..ggh#qAq",
            "qAAq##hhhh##qAAq",
            "qAAAqqqqqqqqAAAq",
            "aaaaaaaaaaaaaaaa",
            "pbbppbbppbbppbbp",
            "bBpbbBpbbBpbbBpb",
            "pppppppppppppppp"],
        front_off=[
            "pbbppbbppbbppbbp",
            "bBpbbBpbbBpbbBpb",
            "bpbBpbbBpbbBpbBp",
            "aaaaaaaaaaaaaaaa",
            "qAAAqqqqqqqqAAAq",
            "qAAq########qAAq",
            "qAq#bbbbbbbb#qAq",
            "qq#bBBBBBBBBb#qq",
            "qq#pppppppppp#qq",
            "qAq#hgghhggh#qAq",
            "qAAq##hhhh##qAAq",
            "qAAAqqqqqqqqAAAq",
            "aaaaaaaaaaaaaaaa",
            "pbbppbbppbbppbbp",
            "bBpbbBpbbBpbbBpb",
            "pppppppppppppppp"],
        side=None,  # eyrie_side(): breath vents
        top=[
            "pbbppbbppbbppbbp",
            "bBpbbBpbbBpbbBpb",
            "bpbBpbbBpbbBpbBp",
            "bbpAAAAAAAAAApbb",
            "pBbAqqqqqqqqAbBp",
            "bpbAq#bbbb#qAbpb",
            "bBpAqbBhhBbqApBb",
            "pbbAqbhgGhbqAbbp",
            "bbpAqbhGghbqApbb",
            "pBbAqbBhhBbqAbBp",
            "bpbAq#bbbb#qAbpb",
            "bBpAqqqqqqqqApBb",
            "pbbAAAAAAAAAAbbp",
            "bBpbbBpbbBpbbBpb",
            "bpbBpbbBpbbBpbBp",
            "pppppppppppppppp"],
        bottom=None),
    'ruin_vault': dict(
        front=[
            "xXxpaaaaaaaapxXx",
            "XxxpAAAAAAAApxxX",
            "xxpaaaaaaaaaapxx",
            "qqqqqqqqqqqqqqqq",
            "aAqaa#hhhh#aaqAa",
            "aAqa#hg..gh#aqAa",
            "qqqq#g....g#qqqq",
            "aAqa#hg..gh#aqAa",
            "aAqaa#g..g#aaqAa",
            "qqqqq#g..g#qqqqq",
            "aAqa#g....g#aqAa",
            "aAqa#hhhhhh#aqAa",
            "qqqqqqqqqqqqqqqq",
            "xxpaaaaaaaaaapxx",
            "XxxpAAAAAAAApxxX",
            "xXxpqqqqqqqqpxXx"],
        side=[
            "xXxpaaaaaaaapxXx",
            "XxxpAAAAAAAApxxX",
            "xxpaaaaaaaaaapxx",
            "qqqqqqqqqqqqqqqq",
            "aAaqaAa##aAaqaAa",
            "aaaqaa#..#aaqaaa",
            "qqqqq#.hh.#qqqqq",
            "aAaq#.h..h.#qaAa",
            "aaaq#.h..h.#qaaa",
            "qqqqq#.hh.#qqqqq",
            "aAaqaa#..#aaqaAa",
            "aaaqaAa##aAaqaaa",
            "qqqqqqqqqqqqqqqq",
            "xxpaaaaaaaaaapxx",
            "XxxpAAAAAAAApxxX",
            "xXxpqqqqqqqqpxXx"],
        top=[
            "xXxpaaabbaaapxXx",
            "XxxpAAAbbAAApxxX",
            "xxpaaaabbaaaapxx",
            "qqqqqqqbbqqqqqqq",
            "aAqaaa#bb#aaaqAa",
            "aAqaa#hbbh#aaqAa",
            "qqqq#hgbbgh#qqqq",
            "bbbbbbbGGbbbbbbb",
            "bbbbbbbGGbbbbbbb",
            "qqqq#hgbbgh#qqqq",
            "aAqaa#hbbh#aaqAa",
            "aAqaaa#bb#aaaqAa",
            "qqqqqqqbbqqqqqqq",
            "xxpaaaabbaaaapxx",
            "XxxpAAAbbAAApxxX",
            "xXxpqqqbbqqqpxXx"],
        bottom=None),
}

GLOW = 'hgG'


def eyrie_side():
    """The Eyrie Vault's sides: the scale bands and three raked breath vents, lit along their lower edge."""
    rows = list(FACES['eyrie_vault']['front'][:4])
    for r in range(4, 12):
        row = ['q'] * 16
        row[0] = row[15] = 'A'
        if 5 <= r <= 10:
            s = (r - 5) // 2
            for i in range(3):
                c = 2 + 4 * i + s
                row[c], row[c + 1], row[c + 2] = '#', '.', 'g' if r >= 7 else 'h'
        rows.append(''.join(row))
    return rows + list(FACES['eyrie_vault']['front'][12:])


def colour(pal, ch, x, y, state, seed):
    if ch == '.':
        return (0, 0, 0, 0)
    if ch == '#':
        return hexc(pal['dark'])
    if ch in GLOW:
        dim, mid, bright = pal['glow'][state]
        return hexc({'h': dim, 'g': mid, 'G': bright}[ch])
    shades = pal[ch]
    n = noise(x, y, seed + ord(ch))
    return hexc(shades[0] if len(shades) == 1 or n < 0.55 else shades[1] if n < 0.85 or len(shades) < 3 else shades[2])


def draw(vault, grid, state, seed=0):
    pal = PAL[vault]
    img = Image.new('RGBA', (16, 16))
    glow = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    assert len(grid) == 16, (vault, len(grid))
    for y, row in enumerate(grid):
        assert len(row) == 16, (vault, y, row, len(row))
        for x, ch in enumerate(row):
            c = colour(pal, ch, x, y, state, seed)
            img.putpixel((x, y), c)
            if ch in GLOW and state != 'off' and vault != 'cracked_vault':
                glow.putpixel((x, y), c)
    return img, glow


def bottom_grid(vault):
    """A plain bottom: body material with a trim rim."""
    return ["p" * 16] + ["p" + "q" * 14 + "p" for _ in range(14)] + ["p" * 16] if vault != 'ruin_vault' else \
        ["x" * 16] + ["x" + "q" * 14 + "x" for _ in range(14)] + ["x" * 16]


def has_pixels(img):
    return img.getbbox() is not None


def save(img, name):
    img.save(os.path.join(TEX, name + '.png'))


def textures(vault):
    """Writes the vault's eight state textures plus glow overlays; returns the set of glow overlays written."""
    f = dict(FACES[vault])
    if f['side'] is None:
        f['side'] = eyrie_side()
    glows = set()
    seeds = {'front': 1, 'side': 2, 'top': 3, 'bottom': 4}
    for state, suffix in (('off', 'off'), ('on', 'on'), ('eject', 'ejecting')):
        grid = f.get('front_off') if state == 'off' and f.get('front_off') else f['front']
        img, glow = draw(vault, grid, state, seeds['front'])
        save(img, vault + '_front_' + suffix)
        if has_pixels(glow):
            save(glow, vault + '_front_' + suffix + '_glow')
            glows.add('front_' + suffix)
    for state, suffix in (('off', 'off'), ('on', 'on')):
        img, glow = draw(vault, f['side'], state, seeds['side'])
        save(img, vault + '_side_' + suffix)
        if has_pixels(glow):
            save(glow, vault + '_side_' + suffix + '_glow')
            glows.add('side_' + suffix)
    img, _ = draw(vault, f['top'], 'off', seeds['top'])
    save(img, vault + '_top')
    img, glow = draw(vault, f['top'], 'eject', seeds['top'])
    save(img, vault + '_top_ejecting')
    if has_pixels(glow):
        save(glow, vault + '_top_ejecting_glow')
        glows.add('top_ejecting')
    img, _ = draw(vault, f['bottom'] or bottom_grid(vault), 'off', seeds['bottom'])
    save(img, vault + '_bottom')
    return glows


# ---------------------------------------------------------------------------------------------------------------
# Model parts. Small textures for the extra pieces: gold, a horn, a verdigris band.
# ---------------------------------------------------------------------------------------------------------------
def part_textures():
    # Top Vault gold (finials and plinth).
    g = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 41)
            c = 0xFFE38A if y in (0, 8) or x == 0 else 0x8A5A12 if y in (7, 15) or x == 15 else 0xF2B43A if n < 0.6 else 0xD9A42E
            g.putpixel((x, y), hexc(c))
    save(g, 'top_vault_gold')
    # Guarded Vault corner posts: dark shulker shell with a purple edge and dark bands, so the vault reads dark at range.
    gp = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 53)
            c = 0x1E1028 if y % 5 == 0 else 0x8E5E9E if x in (6, 9) else 0x3E2E4C if n < 0.6 else 0x45344F
            gp.putpixel((x, y), hexc(c))
    save(gp, 'guarded_vault_post')
    # Eyrie horn: bone at the tip (top rows) shading to dragon crimson and obsidian at the root.
    h = Image.new('RGBA', (16, 16))
    ramp = [0xF2E8CE, 0xD8C8A8, 0xB8A27E, 0x9E2058, 0x7E1446, 0x3E0820, 0x100C1C, 0x06030B]
    for y in range(16):
        for x in range(16):
            i = min(len(ramp) - 1, y // 2)
            c = ramp[i]
            if x % 4 == 3 and 2 <= y < 12:
                c = ramp[min(len(ramp) - 1, i + 1)]  # ridges
            h.putpixel((x, y), hexc(c))
    save(h, 'eyrie_vault_horn')
    # Ruin band: tarnished copper gone verdigris, with rivets.
    b = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 77)
            c = 0x3A9A8A if n < 0.45 else 0x2F8A7A if n < 0.75 else 0xB87A4A if n < 0.9 else 0x7FD6C4
            if y in (0, 15):
                c = 0x1F5048
            if x % 8 == 3 and y in (4, 11):
                c = 0xE0A070  # rivets
            b.putpixel((x, y), hexc(c))
    save(b, 'ruin_vault_band')


def face(tex, uv=(0, 0, 16, 16), cull=None, rot=None):
    f = {'uv': list(uv), 'texture': tex}
    if cull:
        f['cullface'] = cull
    if rot:
        f['rotation'] = rot
    return f


def box(name, frm, to, faces, rotation=None, light=False):
    e = {'name': name, 'from': list(frm), 'to': list(to), 'faces': faces}
    if rotation:
        e['rotation'] = rotation
    if light:
        e['shade'] = False
        e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return e


def cage():
    """Vanilla's template_vault: the outer cube and the inside faces seen through the windows."""
    return [
        box('cage', (0, 0, 0), (16, 16, 16), {
            'north': face('#front', cull='north'), 'east': face('#side', cull='east'), 'south': face('#side', cull='south'),
            'west': face('#side', cull='west'), 'up': face('#top', cull='up'), 'down': face('#bottom')}),
        box('cage_inverted_faces', (15.998, 3.002, 0.002), (0.002, 15.998, 15.998), {
            'north': face('#front', (16, 0, 0, 13)), 'east': face('#side', (16, 0, 0, 13)), 'south': face('#side', (16, 0, 0, 13)),
            'west': face('#side', (16, 0, 0, 13)), 'up': face('#top', (16, 0, 0, 16)), 'down': face('#bottom')}),
    ]


def glow_shell(front, side, top):
    """The full-bright overlay a hair outside the cage: only the faces with lit pixels."""
    faces = {}
    if front:
        faces['north'] = face('#front_glow', cull='north')
    if side:
        for d in ('east', 'south', 'west'):
            faces[d] = face('#side_glow', cull=d)
    if top:
        faces['up'] = face('#top_glow', cull='up')
    return [box('glow', (-0.01, -0.01, -0.01), (16.01, 16.01, 16.01), faces, light=True)] if faces else []


def all_sides(tex, w, h, cull=False):
    return {d: face(tex, (0, 0, w, h)) for d in ('north', 'east', 'south', 'west')}


def posts():
    """Guarded Vault: four purpur pillar posts at the corners, half a pixel proud, a pixel above the top."""
    out = []
    for i, (x, z) in enumerate(((0, 0), (13, 0), (0, 13), (13, 13))):
        fr, to = (x - 0.5, 0, z - 0.5), (x + 3.5, 17, z + 3.5)
        f = {d: face('#post', (6, 0, 10, 16)) for d in ('north', 'east', 'south', 'west')}
        f['up'] = face('#post_top', (6, 6, 10, 10))
        f['down'] = face('#post_top', (6, 6, 10, 10), cull='down')
        out.append(box('post', fr, to, f))
    return out


def chains():
    return [box('chain', (0, 4, -0.75), (16, 7, -0.75), {'north': face('#chain', (0, 0, 3, 16), rot=90), 'south': face('#chain', (0, 0, 3, 16), rot=90)}),
            box('chain', (0, 10, -0.75), (16, 13, -0.75), {'north': face('#chain', (0, 0, 3, 16), rot=90), 'south': face('#chain', (0, 0, 3, 16), rot=90)})]


def crown():
    """Top Vault: a gold plinth round the foot and four stepped gold finials on top."""
    out = [box('plinth', (-0.5, 0, -0.5), (16.5, 1.5, 16.5), {**{d: face('#gold', (0, 0, 16, 1.5)) for d in ('north', 'east', 'south', 'west')},
                                                               'up': face('#gold'), 'down': face('#gold', cull='down')})]
    for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):
        out.append(box('finial', (x, 16, z), (x + 3, 18, z + 3), {**{d: face('#gold', (0, 0, 3, 2)) for d in ('north', 'east', 'south', 'west')},
                                                                    'up': face('#gold', (0, 0, 3, 3))}))
        out.append(box('finial_tip', (x + 1, 18, z + 1), (x + 2, 20, z + 2), {**{d: face('#gold', (0, 0, 1, 2)) for d in ('north', 'east', 'south', 'west')},
                                                                                'up': face('#gold', (0, 0, 1, 1))}))
    # A tall gold spire at the middle of the top, stepped: it gives the Top Vault a pointed silhouette at range.
    out.append(box('spire', (6.5, 16, 6.5), (9.5, 20, 9.5), {**{d: face('#gold', (0, 0, 3, 4)) for d in ('north', 'east', 'south', 'west')}, 'up': face('#gold', (0, 0, 3, 3))}))
    out.append(box('spire_tip', (7.25, 20, 7.25), (8.75, 25, 8.75), {**{d: face('#gold', (0, 0, 1.5, 5)) for d in ('north', 'east', 'south', 'west')}, 'up': face('#gold', (0, 0, 1.5, 1.5))}))
    return out


def pried_lid():
    """Cracked Vault: the lid slab pried up at the front, hinged on the back edge, and two broken chunks on top."""
    return [
        box('lid', (1, 15.5, 1), (15, 17.5, 15), {
            'north': face('#side', (1, 0, 15, 2)), 'east': face('#side', (1, 0, 15, 2)), 'south': face('#side', (1, 0, 15, 2)),
            'west': face('#side', (1, 0, 15, 2)), 'up': face('#top', (1, 1, 15, 15)), 'down': face('#bottom', (1, 1, 15, 15))},
            rotation={'angle': 22.5, 'axis': 'x', 'origin': [8, 16, 15]}),
        box('chunk', (11, 16, 1), (14, 18, 4), {**{d: face('#side', (0, 0, 3, 2)) for d in ('north', 'east', 'south', 'west')}, 'up': face('#top', (0, 0, 3, 3))},
            rotation={'angle': 22.5, 'axis': 'y', 'origin': [12.5, 16, 2.5]}),
        box('chunk', (1, 16, 12), (3, 17, 14), {**{d: face('#side', (0, 0, 2, 1)) for d in ('north', 'east', 'south', 'west')}, 'up': face('#top', (0, 0, 2, 2))}),
    ]


def horns():
    """Eyrie Vault: two horns on the back of the top, curving outward and up, bone at the tips."""
    out = []
    for x, o in ((1, -1), (12, 1)):  # o: outward along x
        a1, a2 = -22.5 * o, -45 * o
        sides = {d: face('#horn', (0, 8, 3, 16)) for d in ('north', 'east', 'south', 'west')}
        out.append(box('horn_root', (x, 16, 9), (x + 3, 20, 12), {**sides, 'up': face('#horn', (0, 8, 3, 11))},
                       rotation={'angle': a1, 'axis': 'z', 'origin': [x + 1.5, 16, 10.5]}))
        mx = x + 0.5 + 1.5 * o
        sides2 = {d: face('#horn', (0, 3, 2, 8)) for d in ('north', 'east', 'south', 'west')}
        out.append(box('horn_mid', (mx, 19, 9.5), (mx + 2, 23, 11.5), {**sides2, 'up': face('#horn', (0, 3, 2, 5))},
                       rotation={'angle': a2, 'axis': 'z', 'origin': [mx + 1, 19, 10.5]}))
        tx = x + 1 + 4 * o
        sides3 = {d: face('#horn', (0, 0, 1, 3)) for d in ('north', 'east', 'south', 'west')}
        out.append(box('horn_tip', (tx, 21, 10), (tx + 1, 24, 11), {**sides3, 'up': face('#horn', (0, 0, 1, 1))},
                       rotation={'angle': -22.5 * o, 'axis': 'z', 'origin': [tx + 0.5, 21, 10.5]}))
    return out


def bands():
    """Ruin Vault: two verdigris copper bands round it, half a pixel proud."""
    out = []
    for y0 in (1, 13):
        out.append(box('band', (-0.5, y0, -0.5), (16.5, y0 + 2, 16.5), {
            **{d: face('#band', (0, 4, 16, 6)) for d in ('north', 'east', 'south', 'west')},
            'up': face('#band', (0, 0, 16, 16)), 'down': face('#band', (0, 0, 16, 16))}))
    # A strap over the top, front to back, matching the top texture's centre strip.
    out.append(box('strap', (6.5, 15, -0.5), (9.5, 16.5, 16.5), {'north': face('#band', (0, 4, 3, 5.5)), 'south': face('#band', (0, 4, 3, 5.5)),
                                                                   'east': face('#band', (0, 4, 16, 5.5)), 'west': face('#band', (0, 4, 16, 5.5)),
                                                                   'up': face('#band', (6, 0, 9, 16))}))
    return out


def model(name, vault, front, side, top, extra, glows, extra_tex=None):
    tex = {'particle': f'endoverhaul:block/{vault}_side_off', 'front': f'endoverhaul:block/{vault}_{front}',
           'side': f'endoverhaul:block/{vault}_{side}', 'top': f'endoverhaul:block/{vault}_{top}', 'bottom': f'endoverhaul:block/{vault}_bottom'}
    lit = [k for k in (front, side, top) if k in glows]
    for k, t in (('front_glow', front), ('side_glow', side), ('top_glow', top)):
        if t in glows:
            tex[k] = f'endoverhaul:block/{vault}_{t}_glow'
    tex.update(extra_tex or {})
    m = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': tex,
         'elements': cage() + extra + glow_shell(front in glows, side in glows, top in glows)}
    with open(os.path.join(MOD, name + '.json'), 'w') as fh:
        json.dump(m, fh, indent=2)
        fh.write('\n')
    return lit


def main():
    os.makedirs(TEX, exist_ok=True)
    part_textures()
    g = {v: textures(v) for v in FACES}
    pillar = {'post': 'endoverhaul:block/guarded_vault_post', 'post_top': 'endoverhaul:block/guarded_vault_post', 'chain': 'minecraft:block/chain'}
    gold = {'gold': 'endoverhaul:block/top_vault_gold', 'chain': 'minecraft:block/chain'}
    # Guarded and Top: sealed (resting, chained) and unsealed (lit).
    model('guarded_vault_sealed', 'guarded_vault', 'front_off', 'side_off', 'top', posts() + chains(), g['guarded_vault'], pillar)
    model('guarded_vault', 'guarded_vault', 'front_on', 'side_on', 'top', posts(), g['guarded_vault'], pillar)
    model('top_vault_sealed', 'top_vault', 'front_off', 'side_off', 'top', crown() + chains(), g['top_vault'], gold)
    model('top_vault', 'top_vault', 'front_on', 'side_on', 'top', crown(), g['top_vault'], gold)
    model('cracked_vault', 'cracked_vault', 'front_off', 'side_off', 'top', pried_lid(), g['cracked_vault'])
    # Keyed vaults: vanilla's four vault states.
    for vault, extra, et in (('eyrie_vault', horns(), {'horn': 'endoverhaul:block/eyrie_vault_horn'}),
                             ('ruin_vault', bands(), {'band': 'endoverhaul:block/ruin_vault_band'})):
        model(vault, vault, 'front_off', 'side_off', 'top', extra, g[vault], et)
        model(vault + '_active', vault, 'front_on', 'side_on', 'top', extra, g[vault], et)
        model(vault + '_unlocking', vault, 'front_ejecting', 'side_on', 'top', extra, g[vault], et)
        model(vault + '_ejecting_reward', vault, 'front_ejecting', 'side_on', 'top_ejecting', extra, g[vault], et)


if __name__ == '__main__':
    main()
