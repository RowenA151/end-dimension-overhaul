"""Block textures redrawn in the 2026-12-22 texture pass, so the weakest sit level with the best and beside vanilla.
Run from the repo root: python3 scripts/block-texture-pass.py. It owns every texture it writes; the scripts that drew
them before no longer do.
"""
import json
import os
import random

import numpy as np
from PIL import Image

from texture_kit import CYAN, END_STONE, art, canvas, clumps, end_stone, mix, put, ramp, rgb, save

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/endoverhaul')
TEXTURES = os.path.join(ASSETS, 'textures')
SHELF = ['2f7f9f', '4dabc9', '7bcde2', 'b6ecf6', 'ffffff']  # the Shelf Crystal block's own ice
PEARL = ['7a5bd6', '9c7bff', 'c0a9ff', 'e2d8ff', 'ffffff']
PEARL_RIPE = ['9c7bff', 'c6b4ff', 'e0d5ff', 'f4f0ff', 'ffffff']
GOLD = ['8a7440', 'b59c5c', 'd8c68a', 'e8dfae', 'fbf6d8']
OBSIDIAN = ['000001', '06030b', '100c1c', '1c1530', '271e3d', '3b2754']


# --- crystals -------------------------------------------------------------------------------------------------------

def crystals(name, colours, rows):
    save(art(canvas(), rows, dict(zip('Odmlw', colours)), 0, 16 - len(rows)), 'block/' + name)


CLUSTER = ['.......ww.......', '......wwlm......', '......wllm..w...', '..w...wlmd.wlm..', '.wwl..wlmd.wlm..',
           '.wlm..wlmd.lmd..', '.wlmd.wlmdOlmd..', '..lmd.wlmdOlmdw.', 'w.lmdOwlmdOlmdwl', 'wlOlmOwlmdOlmOlm',
           'wlmlmOwlmdOlmOlm', '.lmOlmOlmdOlOlmd', '.lmOlmOlmdOlOlmd', '..lmOmOlmdOmlmd.', '..mdOdOmddOdmd..',
           '...OOOOOOOOOOO..']
LARGE = ['.......w........', '......wlm.......', '......wlmd......', '...w..wlmd..w...', '...wl.wlmd.wlm..',
         '...wlmwlmdOwlm..', '...wlmOlmdOlmd..', '....lmOlmdOlmd..', '....lmOlmdOlm...', '....mdOmddOmd...',
         '.....OOOOOOO....']
MEDIUM = ['.......w........', '......wlm.......', '....w.wlmd.w....', '....wlwlmdwlm...', '....lmOlmdOlm...',
          '.....mOmddOm....', '.....OOOOOOO....']
SMALL = ['.......w........', '......wlm.w.....', '.....wlmdOlm....', '.....OmdOOmO....']


def crystal_set():
    crystals('shelf_crystal_cluster', SHELF, CLUSTER)
    crystals('large_shelf_crystal_bud', SHELF, LARGE)
    crystals('medium_shelf_crystal_bud', SHELF, MEDIUM)
    crystals('small_shelf_crystal_bud', SHELF, SMALL)
    crystals('upfall_cluster', PEARL, CLUSTER)
    crystals('upfall_cluster_ripe', PEARL_RIPE, CLUSTER)


ICE = ['1d5878', '2f82a4', '4dabc9', '7bcde2', 'aee8f4', 'dcf9ff', 'ffffff']


def shelf_crystal():
    """Shelf Crystal: the crust is a floor of broken plates; stood up, long smooth faces that run on from block to block,
    dark at the foot and white at the tip. The two ends have a glow of their own (the `_glow` layers, drawn full bright)."""
    rnd = random.Random('shelf floor')
    cells = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.choice([2, 2, 3, 3, 4])) for _ in range(7)]
    owner = np.zeros((16, 16), int)
    for y in range(16):
        for x in range(16):
            d = [((x - cx + 8) % 16 - 8) ** 2 + ((y - cy + 8) % 16 - 8) ** 2 for cx, cy, _ in cells]
            owner[y, x] = int(np.argmin(d))
    im = canvas()
    for y in range(16):
        for x in range(16):
            tone, o = cells[owner[y, x]][2], owner[y, x]
            if owner[(y - 1) % 16, x] != o or owner[y, (x - 1) % 16] != o:
                tone += 1  # a plate's lit edge
            elif owner[(y + 1) % 16, x] != o or owner[y, (x + 1) % 16] != o:
                tone -= 1
            put(im, x, y, ICE[max(0, min(5, tone))])
    save(im, 'block/shelf_crystal')

    # faces of the prism across a block: (width, tone); the first column of each is its lit edge
    def tones(faces):
        out = []
        for w, t in faces:
            out += [t + 1] + [t] * (w - 2) + [t - 1]
        return out

    def streaks(seed):
        r, s = random.Random(seed), {}
        for _ in range(4):  # slanting glints inside the faces
            x, y, n = r.randrange(16), r.randrange(16), r.randrange(2, 5)
            for k in range(n):
                s[((x + k) % 16, (y - k) % 16)] = 1
        return s
    cols, glint = tones([(5, 3), (7, 4), (4, 2)]), streaks('shelf')
    for part in ('shaft', 'foot', 'tip', 'drop'):
        im, glow = canvas(), canvas()
        for y in range(16):
            for x in range(16):
                # light runs down from the point (and dark up from the foot) along each face, to a slanted end of its own
                face, at = (0, x) if x < 5 else (1, x - 5) if x < 12 else (2, x - 12)
                far = {'shaft': 99, 'foot': 15 - y, 'tip': y, 'drop': 15 - y}[part] + at * 0.7
                run = (11, 15, 8)[face]
                step = 2 if far < run * 0.4 else 1 if far < run else 0
                t = cols[x] + glint.get((x, y), 0) + (-step if part == 'foot' else step)
                c = ICE[max(0, min(6, t))]
                put(im, x, y, c)
                if part in ('tip', 'drop') and step:
                    glow.putpixel((x, y), rgb(c) + (255,))
        save(im, 'block/shelf_crystal_' + part)
        if part in ('tip', 'drop'):
            save(glow, 'block/shelf_crystal_' + part + '_glow')
    # the end seen from above: faces meeting off the middle
    im = canvas()
    for y in range(16):
        for x in range(16):
            a = (np.degrees(np.arctan2(y - 8.6, x - 6.6)) + 360) % 360
            t = [4, 3, 3, 4, 5, 5][int(a // 60)]
            edge = min(a % 60, 60 - a % 60) * np.hypot(y - 8.6, x - 6.6) < 34
            put(im, x, y, ICE[min(6, t + (1 if edge else 0))])
    save(im, 'block/shelf_crystal_end')


# --- End Stone kinds ------------------------------------------------------------------------------------------------

WET = ['8f9a78', 'a0a884', 'b0b68c', 'bec296', 'ccd0a2', 'd9dcae']


def weeping_stone():
    """Seeps: a crack in the stone, wet stone under it, and a tear running to a bright bead."""
    dry, wet = end_stone('weeping'), ramp(clumps('weeping'), WET, [6, 14, 24, 28, 20, 8])
    # three sides, so a crag of it does not repeat: two seeps, one long seep, and stone that is only damp
    sides = {'weeping_stone': ((1, 2, (0, 0, 1, 1, 0, 0), ((1, 8), (4, 4))), (8, 8, (1, 0, 0, 1, 1, 0), ((1, 3), (3, 6)))),
             'weeping_stone_long': ((6, 1, (0, 1, 1, 0, 0, 1), ((2, 11), (4, 3))),),
             'weeping_stone_damp': ((9, 9, (0, 0, 1, 1, 0, 0), ((3, 2),)),)}
    for name, seeps in sides.items():
        side = dry.copy()
        for cx, cy, crack, runs in seeps:
            for dx, dy in enumerate(crack):
                for k in range(1, 6 - abs(dx - 2)):
                    put(side, cx + dx, cy + dy + k, wet.getpixel(((cx + dx) % 16, (cy + dy + k) % 16)), True)
                put(side, cx + dx, cy + dy, '5f6a58' if dx in (1, 2, 3, 4) else '8c906a', True)
            for dx, run in runs:
                x, y = cx + dx, cy + crack[dx]
                for k in range(1, run):
                    for w in (-1, 1):
                        put(side, x + w, y + k, wet.getpixel(((x + w) % 16, (y + k) % 16)), True)
                    put(side, x, y + k, mix(CYAN[2], CYAN[4], k / run), True)
                put(side, x, y + run, CYAN[6], True)
                put(side, x, y + run + 1, CYAN[3], True)
        save(side, 'block/' + name)
    pool = ['.www..', 'wdcccw', 'wcCCcw', '.wccw.']
    for name, spots in (('weeping_stone_top', ((1, 2), (9, 9))), ('weeping_stone_bottom', ((8, 1), (2, 10)))):
        im = dry.copy()
        for ox, oy in spots:
            art(im, pool, {'w': WET[1], 'd': CYAN[2], 'c': CYAN[3], 'C': CYAN[5]}, ox, oy, True)
        if name.endswith('bottom'):
            for x, y in ((4, 4), (12, 13), (13, 7)):
                art(im, ['wCw', 'cPc', 'wcw'], {'w': WET[1], 'c': CYAN[3], 'C': CYAN[4], 'P': CYAN[6]}, x - 1, y - 1, True)
        save(im, 'block/' + name)


def suspended_end_stone():
    """End Stone round a crystal: the stone breaks off ragged at the foot and the crystal that holds it shows."""
    stone = end_stone('suspended')
    side = stone.copy()
    foot = [11, 10, 11, 12, 12, 11, 12, 13, 12, 11, 10, 10, 11, 12, 13, 12]
    for x, top in enumerate(foot):
        put(side, x, top - 1, END_STONE[0])
        put(side, x, top, '7d7a5a')
        for y in range(top + 1, 16):
            k = (x * 2 + y) % 5
            put(side, x, y, SHELF[(1, 2, 3, 2, 1)[k]] if y < 15 else SHELF[(0, 1, 2, 1, 0)[k]])
    for x, y in ((3, 4), (4, 4), (4, 5), (11, 6), (10, 6), (11, 7)):
        put(side, x, y, SHELF[3 if (x + y) % 2 else 2])
    save(side, 'block/suspended_end_stone')
    save(stone, 'block/suspended_end_stone_top')
    core = ramp(clumps('suspended core', 14, (2, 3.4), 1.2), SHELF, [10, 26, 34, 22, 8])
    rim = [3, 2, 2, 3, 4, 3, 2, 2, 3, 3, 2, 3, 4, 3, 2, 3]
    under = stone.copy()
    for y in range(16):
        for x in range(16):
            d = min(x - rim[y], 15 - x - rim[(y + 5) % 16], y - rim[(x + 9) % 16], 15 - y - rim[(x + 2) % 16])
            if d >= 0:
                put(under, x, y, '7d7a5a' if d == 0 else core.getpixel((x, y)))
    save(under, 'block/suspended_end_stone_bottom')


def scorched_end_stone():
    """Charred plates: the End Stone's own clumps burnt to soot, pale ash on their edges, a few dying embers."""
    f = clumps('scorched', 34, (1.4, 2.8))
    im = ramp(f, ['211d1b', '2f2a26', '3e3831', '50493d', '675f4b', '857c5e'], [12, 22, 26, 20, 14, 6])
    low = sorted(((f[y, x], x, y) for y in range(16) for x in range(16)))
    chosen = []
    for _, x, y in low:
        if len(chosen) == 3:
            break
        if all(abs((x - a + 8) % 16 - 8) + abs((y - b + 8) % 16 - 8) > 6 for a, b in chosen):
            chosen.append((x, y))
    for x, y in chosen:
        put(im, x, y, 'c46834')
        put(im, x + 1, y, '965432', True)
    save(im, 'block/scorched_end_stone')


def worn_end_stone():
    """Rubbed smooth: long shallow ripples along the Lith's lane instead of clumps."""
    f = clumps('worn', 26, (0.8, 1.5), 3.6, 0.0, 0.7, 0.05)
    save(ramp(f, END_STONE[1:], [6, 18, 34, 32, 10]), 'block/worn_end_stone')


def fen_ash():
    f = clumps('fen ash', 34, (1.3, 2.6), 1.4, 0.3, 0.7)
    save(ramp(f, ['7c7a78', '8c8a87', '9b9995', 'a9a7a2', 'b9b7b1', 'cbc9c3'], [6, 16, 28, 28, 16, 6]), 'block/fen_ash')


# --- growth ---------------------------------------------------------------------------------------------------------

def abyss_moss():
    """Moss cushions with lit sprigs on their crowns; quiet, the same cushions with the light gone."""
    f = clumps('abyss moss', 40, (1.2, 2.2), 1.2)
    alive = ['0c2e3a', '103d48', '155058', '1b666a', '238082']
    quiet = ['1c3038', '233c43', '2c4a50', '37595d', '45696b']
    sprigs = [(1, 1, ['.l.', 'gl.', '.dl']), (9, 2, ['ll', 'gd']), (4, 7, ['..l', 'lgd']), (12, 9, ['l.', 'gl', 'd.']), (7, 13, ['lg.', '.dl'])]
    for name, cols, key in (('abyss_moss', alive, {'l': '3fe6d2', 'g': 'c8fff6', 'd': '1f9a96'}),
                            ('abyss_moss_quiet', quiet, {'l': '5c8583', 'g': '86aaa4', 'd': '3d605f'})):
        im = ramp(f, cols, [10, 26, 32, 22, 10])
        for x, y, sprig in sprigs:
            art(im, sprig, key, x, y, True)
        for x, y in ((6, 5), (14, 6), (1, 12), (11, 15), (13, 1)):
            put(im, x, y, key['l'])
        save(im, 'block/' + name)


def tendril_mat():
    """Woven tendrils: over and under strands from the top, stacked courses from the side."""
    c = ['0b2634', '10394a', '155c68', '1f8488', '2bb0a8']
    top = canvas()
    for y in range(16):
        for x in range(16):
            over = ((x // 4) + (y // 4)) % 2 == 0
            across, along = (y % 4, x) if over else (x % 4, y)
            v = (3, 2, 2, 0)[across]
            if across < 3 and along % 4 == 0:
                v -= 1
            if across == 0 and along % 4 == 2:
                v += 1
            put(top, x, y, c[v])
    side = canvas()
    for y in range(16):
        for x in range(16):
            bend = (0, 0, 1, 1, 1, 0, 0, 0)[(x + 3 * (y // 4)) % 8]
            v = (3, 2, 1, 0)[(y - bend) % 4]
            if v == 3 and (x + 5 * (y // 4)) % 8 in (2, 3):
                v = 4
            put(side, x, y, c[v])
    for im, spots in ((top, ((2, 5), (13, 1), (8, 11))), (side, ((3, 6), (11, 2), (7, 13)))):
        for x, y in spots:
            put(im, x, y, 'c8fff6')
            put(im, x + 1, y, '3fe6d2')
            put(im, x, y + 1, '3fe6d2')
    save(top, 'block/tendril_mat_top')
    save(side, 'block/tendril_mat_side')


def domain_coral_block():
    """The living coral's own magenta, with its cyan polyps opening in pits."""
    im = ramp(clumps('domain coral', 40, (1.1, 2.1), 1.2),
              ['4a1240', '6e1d5e', '922a7c', 'b8429c', 'd866ba'], [8, 24, 36, 24, 8])
    polyp = ['.dd.', 'dcCd', 'dbcd', '.dd.']
    for x, y in ((6, 1), (14, 3), (3, 5), (11, 9), (7, 14), (0, 10)):  # polyps still shut
        art(im, ['dc', 'bd'], {'d': '4a1240', 'c': '4fd8f0', 'b': '2bb8d4'}, x, y, True)
    for x, y in ((1, 1), (8, 5), (4, 9), (12, 12)):
        art(im, polyp, {'d': '4a1240', 'c': '4fd8f0', 'C': 'c4faff', 'b': '2bb8d4'}, x, y, True)
    save(im, 'block/domain_coral_block')


def litter_blocks():
    """Packed fallen leaves: whole little leaves lying over each other, each with a lit edge and a shadow."""
    leaves = [['.hh', 'hmm', 'md.'], ['hh.', 'mmh', '.dm'], ['hhm.', '.mmd'], ['.mhh', 'dmm.'], ['h.', 'mh', 'md'], ['.h', 'hm', 'dm']]
    tones = {'chorus_litter_block': ['2b1530', '472147', '5b345b', '7c5b7c', 'a285a4', 'decbe2'],
             'stable_chorus_litter_block': ['16203a', '27405c', '3a5f7c', '5a86a0', '86b2c6', 'd2eef4'],
             'unstable_chorus_litter_block': ['12020e', '34052a', '5e0c46', '921a68', 'cf3a94', 'ff86c8']}
    for name, c in tones.items():
        rnd = random.Random('litter')
        im = ramp(clumps('litter'), c[:2], [1, 1])
        for i in range(64):
            leaf, x, y = rnd.choice(leaves), rnd.randrange(16), rnd.randrange(16)
            k = 1 if i < 24 else rnd.choice((1, 1, 2, 2))
            for dy, row in enumerate(leaf):
                for dx, ch in enumerate(row):
                    if ch != '.':
                        put(im, x + dx, y + dy + 1, c[0], True)
            art(im, leaf, {'h': c[k + 2], 'm': c[k + 1], 'd': c[k]}, x, y, True)
        for x, y in ((2, 3), (12, 1), (7, 6), (14, 9), (4, 12), (9, 14)):  # a few pale leaf tips
            put(im, x, y, c[5])
        save(im, 'block/' + name)


# --- made things ----------------------------------------------------------------------------------------------------

def bevel(im, x0, y0, x1, y1, light, mid, dark):
    """A one-pixel frame lit from the top left."""
    for x in range(x0, x1 + 1):
        put(im, x, y0, light)
        put(im, x, y1, dark)
    for y in range(y0, y1 + 1):
        put(im, x0, y, light if y < y1 else mid)
        put(im, x1, y, dark if y > y0 else mid)


def lift_pad():
    """An obsidian block with an emitter dish on top; chevrons on the sides point the way it carries you."""
    for on in (False, True):
        glow = ['3b0a78', '6a1cc0', 'a14cf0', 'd2a0ff', 'fbeaff'] if on else ['1c1530', '33284e', '5a4880', '8270a0', 'b3a6c8']
        top = ramp(clumps('lift pad'), OBSIDIAN[:4], [20, 30, 30, 20])
        bevel(top, 0, 0, 15, 15, '5b4480', '3b2754', '271e3d')
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            put(top, x, y, glow[2])
        for y in range(16):
            for x in range(16):
                d = max(abs(x - 7.5), abs(y - 7.5)) + 0.42 * min(abs(x - 7.5), abs(y - 7.5))
                if d < 2:
                    put(top, x, y, glow[4])
                elif d < 3.3:
                    put(top, x, y, glow[3])
                elif d < 4.6:
                    put(top, x, y, glow[1] if x + y > 15 else glow[2])
                elif d < 5.8:
                    put(top, x, y, OBSIDIAN[0])
                elif d < 7:
                    put(top, x, y, '4a3868' if x + y > 15 else '1c1530')
        save(top, 'block/lift_pad_top' + ('_on' if on else ''))
        side = ramp(clumps('lift pad side'), OBSIDIAN[:5], [20, 28, 26, 18, 8])
        for x in range(16):
            put(side, x, 0, '5b4480')
            put(side, x, 1, '3b2754')
            put(side, x, 14, '271e3d')
            put(side, x, 15, '100c1c')
        for i, y in enumerate((3, 7, 11)):
            for dx in range(4):
                c = glow[(4, 3, 2)[i] if on else (3, 2, 2)[i]]
                for x in (7 - dx, 8 + dx):
                    put(side, x, y + (dx + 1) // 2, c)
                    put(side, x, y + (dx + 1) // 2 + 1, glow[0])
        save(side, 'block/lift_pad_side' + ('_on' if on else ''))


def chain_anchor():
    """Dark abyss stone bound in star-gold: a carved chain on the sides, the anchor's ring round a lens on top."""
    link = ['.GGg.', 'G...g', 'G.k.g', 'g.k.g', '.gkd.', '..k..', '..k..', '.GkG.', 'G.k.g', 'g.k.g', 'g...d', '.gdd.']
    for spent in (False, True):
        g = [mix(c, '4a4a44', 0.55) for c in GOLD] if spent else GOLD
        eye = ['0a1c26', '16323c', '24474e', '35595c'] if spent else ['0e2a3a', '1c7a80', '3fe6d2', 'dffffa']
        def body(seed):
            im = ramp(clumps(seed), ['081a26', '0b2230', '0e2a3a', '143648'], [16, 34, 34, 16])
            bevel(im, 0, 0, 15, 15, g[3], g[2], g[1])
            bevel(im, 1, 1, 14, 14, '061019', '081a26', '1b4456')
            for x, y in ((0, 0), (13, 0), (0, 13), (13, 13)):
                art(im, ['Ggd', 'gmd', 'ddd'], {'G': g[4], 'g': g[3], 'm': g[2], 'd': g[0]}, x, y)
            return im
        key = {'G': g[4], 'g': g[2], 'd': g[0], 'k': g[3]}
        side = body('anchor side')
        art(side, link, key, 5, 2)
        for x, y in ((3, 5), (12, 5), (3, 10), (12, 10)):
            put(side, x, y, eye[2])
            put(side, x, y + 1, eye[1])
        save(side, 'block/chain_anchor_side' + ('_spent' if spent else ''))
        top = body('anchor top')
        for y in range(16):
            for x in range(16):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                if d < 1:
                    put(top, x, y, eye[3])
                elif d < 2.6:
                    put(top, x, y, eye[2])
                elif d < 3.4:
                    put(top, x, y, eye[1])
                elif 4.1 < d < 5.7:
                    put(top, x, y, g[3] if x + y < 13 else g[1] if x + y > 17 else g[2])
        for a in (7, 8):
            for x, y in ((a, 2), (a, 13), (2, a), (13, a)):
                put(top, x, y, g[2])
        save(top, 'block/chain_anchor_top' + ('_spent' if spent else ''))


def fixed_star():
    """A star held in a pale block: eight rays from a white heart, gold where the long rays touch the frame."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            d = (dx * dx + dy * dy) ** 0.5
            ray = min(dx, dy) < 1 and d < 7 or abs(dx - dy) < 1 and d < 5.5
            c = 'ffffff' if d < 2.4 or ray and d < 5 else 'e4fffb' if ray or d < 3.6 else 'b4f2ea' if d < 5.6 else '86dcd6'
            put(im, x, y, c)
    bevel(im, 0, 0, 15, 15, 'd4fbf5', 'a8ebe4', '5fbcba')
    for a in (7, 8):
        for x, y in ((a, 0), (a, 15), (0, a), (15, a)):
            put(im, x, y, 'f3dc8c')
        for x, y in ((a, 1), (a, 14), (1, a), (14, a)):
            put(im, x, y, 'fff6d0')
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        put(im, x, y, 'f3dc8c')
    save(im, 'block/fixed_star')


def spore_puff():
    """A puffball: ribbed skin, paler toward the crown, with raised spore warts."""
    for name, c in (('spore_puff', ['2faea4', '58d2c4', '86e8dc', 'b4f6ee', 'e2fffb']),
                    ('spore_puff_spent', ['2f5a5c', '3f6e6e', '528281', '6a9693', '85aba7'])):
        im = canvas()
        for y in range(16):
            for x in range(16):
                v = 3.2 - y * 0.16 + (0.5, 0.2, -0.4, -0.7, -0.1)[(x + (y > 7)) % 5]
                put(im, x, y, c[int(np.clip(round(v), 0, 4))])
        for x, y in ((5, 5), (9, 6), (7, 9), (4, 10), (10, 11), (6, 3), (9, 2), (2, 7), (13, 8), (7, 13)):
            put(im, x, y, c[4])
            put(im, x + 1, y, c[3])
            put(im, x, y + 1, c[0])
            put(im, x + 1, y + 1, c[0])
        save(im, 'block/' + name)


def void_tears_content():
    """Still liquid: slow long ripples, not static."""
    f = clumps('void tears', 26, (1.0, 1.8), 2.2, 0.2, 0.8, 0.05)
    im = ramp(f, ['1c7a80', '24918f', '2ba8a2', '36c6b8', '6fe8da'], [16, 32, 30, 16, 6])
    im.putalpha(230)
    save(im, 'block/void_tears_content')


def ashen_moss():
    """Dead moss: the living cushions dried to grey, with straw-dry tufts."""
    im = ramp(clumps('ashen moss', 40, (1.2, 2.2), 1.2), ['56564e', '66675d', '75766a', '848477', '95947f'], [10, 24, 32, 24, 10])
    for x, y, tuft in ((2, 3, ['.a', 'ab']), (10, 1, ['a.', 'ba']), (6, 9, ['aa', '.b']), (13, 12, ['.a', 'ba']), (1, 13, ['ab'])):
        art(im, tuft, {'a': 'aba577', 'b': '8a8562'}, x, y, True)
    save(im, 'block/ashen_moss')


# v a full vein, w a thin one sunk in the wood: no knot stands out, so a wall of it shows no rows.
VEINS = ['..v.......w.....', '..v.......v.....', '...v......v.....', '...vw....v......', '...v.w...v......', '..v...w..v....w.',
         '..v.....w.v..w..', '.v........v.w...', '.v........vw....', '..v......v......', '..v......v......', '..vw......v.....',
         '...vw.....w.....', '...v.w....w.....', '..v...w..w......', '..v......w......']


def heartvein():
    """Dark heartwood with veins running up it and thin side branches; spent, the veins have gone to ash."""
    sets = {'': (['1c1030', '271744', '331f55', '412a68'], ['8a3cb8', 'c45be0', 'eda4ff']),
            '_spent': (['232326', '2e2e32', '3a3a3e', '48484c'], ['5b5b60', '77777c', '94949a'])}
    for suffix, (wood, vein) in sets.items():
        side = ramp(clumps('heartvein', 36, (0.8, 1.6), 2.4, 1.5), wood, [20, 34, 30, 16])
        for y, row in enumerate(VEINS):
            for x, ch in enumerate(row):
                if ch == 'w':
                    put(side, x, y, vein[0])
                elif ch == 'v':
                    put(side, x, y, vein[2] if (x * 5 + y * 3) % 7 == 0 else vein[1])
                    if row[(x + 1) % 16] == '.':
                        put(side, x + 1, y, wood[0], True)
        save(side, 'block/heartvein' + suffix)
        top = canvas()
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                d = (dx * dx + dy * dy) ** 0.5 + 0.5 * np.sin(3 * np.arctan2(dy, dx) + 1)
                c = wood[3] if x in (0, 15) or y in (0, 15) else wood[1 + int(d) % 2]
                if d < 1.6:
                    c = vein[2]
                elif d < 2.6:
                    c = vein[1]
                elif d < 3.3:
                    c = vein[0]
                put(top, x, y, c)
        for x, y in ((7, 3), (6, 2), (6, 1), (11, 5), (12, 4), (13, 4), (12, 9), (13, 10), (10, 12), (10, 13), (11, 14),
                     (5, 12), (4, 13), (3, 9), (2, 9), (1, 10), (3, 5), (2, 4), (7, 4), (4, 6), (11, 9), (5, 11), (10, 11), (4, 9), (11, 6)):
            put(top, x, y, vein[1] if max(abs(x - 7.5), abs(y - 7.5)) < 5 else vein[0])
        save(top, 'block/heartvein' + suffix + '_top')


def pulse_pods():
    """Ribbed pods on the same UVs as their models: cap top left, side at the right, stalk above it."""
    c = ['0e2a3a', '155a66', '1f8c8c', '2fc0b4', '3fe6d2', 'c8fff6']
    for stage, (cap, sx, sw, sh) in enumerate(((4, 11, 4, 5), (6, 9, 6, 7), (8, 8, 8, 9))):
        im = canvas()
        for y in range(cap):
            for x in range(cap):
                d = max(abs(x - (cap - 1) / 2), abs(y - (cap - 1) / 2)) / (cap / 2)
                arm = min(abs(x - (cap - 1) / 2), abs(y - (cap - 1) / 2)) < 1
                put(im, x, y, c[min(5, (1 if d > 0.8 else 3 if d > 0.4 else 4) + (stage > 0 and arm and d < 0.8))])
        for y in range(sh):
            for x in range(sw):
                rib = x % 2 if stage else 0
                k = (3 if stage else 2) - rib - (y > sh * 0.7) + (stage == 2 and y < sh * 0.4)
                if x == sw - 1:
                    k -= 1
                if y == sh - 1:
                    k = 0
                put(im, sx + x, 4 + y, c[max(0, min(4, k))])
        if stage:
            for x in range(1, sw - 1, 2 if stage == 2 else 3):
                put(im, sx + x, 6, c[5])
                put(im, sx + x, 7, c[4])
        for x, y, k in ((13, 0, 1), (13, 1, 2), (14, 1, 0), (13, 2, 1), (14, 2, 0), (14, 3, 0), (13, 3, 1)):
            put(im, x, y, ('4a1f5c', '6e2d86', '9a4fb4')[k])
        save(im, 'block/pulse_pod_stage%d' % stage)


def well_heart():
    """The heart under a well: dark growth gathered to a lit knot on top, spilling glowing roots down the sides."""
    dark = ['071015', '0b181f', '10242d', '18343f']
    base = lambda seed: ramp(clumps(seed), dark, [26, 34, 26, 14])
    top = base('well heart top')
    knot = ['....d..d....', '..d.dccd.d..', '...dcCCcd...', '.ddcCWWCcdd.', '...cCWPCc...', '.ddcCPWCcd..', '...dcCCcddd.', '..d.dccd....', '.d...dd..d..', '......d.....']
    art(top, knot, {'d': '145058', 'c': '1f9a96', 'C': '3fe6d2', 'W': 'c8fff6', 'P': '8ff5e8'}, 2, 3)
    for x, y in ((1, 1), (13, 1), (14, 13), (2, 14), (8, 14)):
        put(top, x, y, '2bb0a8')
    save(top, 'block/well_heart_top')
    side = base('well heart side')
    roots = [6, 8, 5, 4, 7, 10, 6, 4, 5, 9, 7, 4, 6, 11, 8, 5]
    for x, n in enumerate(roots):
        for y in range(n):
            t = y / n
            put(side, x, y, mix('1f9a96', '3fe6d2', t) if y > n - 4 else mix('10242d', '1a5a62', t))
        put(side, x, n - 1, 'c8fff6' if n > 7 else '7af0e2')
    for x, y in ((3, 10), (8, 12), (15, 9), (11, 8)):
        put(side, x, y, '2bb0a8')
    save(side, 'block/well_heart_side')
    under = base('well heart under')
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 6.5:
                put(under, x, y, dark[3] if x + y < 15 else dark[2])
    for x, y in ((7, 7), (8, 8), (5, 9), (10, 5)):
        put(under, x, y, '1a5a62')
    save(under, 'block/well_heart_bottom')


def stripped_pith():
    """Peeled pith: long grain lines, like vanilla's stripped logs."""
    rnd = random.Random('stripped pith')
    c = ['c3a9c8', 'd0b9d5', 'dccae0', 'e6d8e9', 'f0e6f2']
    im = canvas()
    for x, k in enumerate((1, 2, 3, 3, 2, 3, 4, 3, 2, 1, 2, 3, 4, 3, 3, 2)):
        run, shift = 0, 0
        for y in range(16):
            if run == 0:
                run, shift = rnd.randint(3, 7), rnd.choice((-1, 0, 0, 0, 1))
            run -= 1
            put(im, x, y, c[max(0, min(4, k + shift))])
    save(im, 'block/stripped_chorus_pith')


def chorus_trapdoor():
    """A lattice of planks with a lit edge, matching the Chorus Door."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            bar = x in (7, 8) or y in (7, 8)
            if min(x, y, 15 - x, 15 - y) < 3 or bar:
                put(im, x, y, ('a08ca4', 'b8a6bc', 'a08ca4', '937e97')[(x * 3 + y) % 7 % 4])
    bevel(im, 0, 0, 15, 15, '8f7b93', '6a506c', '4f3a52')
    for ox in (3, 9):
        for oy in (3, 9):  # dark lip above and left of each hole, light below
            for i in range(-1, 5):
                put(im, ox + i, oy - 1, '6a506c')
                put(im, ox - 1, oy + i, '6a506c')
                put(im, ox + i, oy + 4, 'c9b9cc')
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        put(im, x, y, 'e8dfae')
    save(im, 'block/chorus_trapdoor')


def grove_sprout_icons():
    """The sprout icons: thicker stems with a lit side, in each sprout's colours."""
    rows = ['.......t........', '......tTt.......', '..t....m....t...', '.tTt...ms..tTt..', '..m....ms...m...', '..ms...ms...ms..',
            '..ms...ms..ms...', '...mm..ms..ms...', '....ss.msmms....', '.....ssmmss.....', '.......ms.......', '......mms.......',
            '..mm...ms.mm....', '...ssm.mmms.....', '.....ssmss......']
    for name, m, s, t, hi in (('', '7a3a9a', '4a1f62', 'b450dc', '8ff3ff'), ('stable_', '4a6a92', '24344f', '86b2c6', 'f2ffff'),
                              ('unstable_', '7a1656', '2a0a22', 'cf3a94', 'ff9fd4')):
        save(art(canvas(), rows, {'m': m, 's': s, 't': t, 'T': hi}, 0, 1), 'block/' + name + 'grove_sprout')


def duskcap():
    """The cap's flesh: soft blotches with no lit side (blocks are turned) like vanilla's mushroom blocks, so the spots laid over it stay the pattern."""
    f = clumps('duskcap', 30, (1.0, 2.2), 1.5, 0.0, 0.12, 0.12)
    save(ramp(f, ['4e3a64', '533e6a', '584270', '5d4776'], [18, 30, 36, 16]), 'block/duskcap')
    save(ramp(f, ['58348a', '603890', '683d98', '7046a2'], [18, 30, 36, 16]), 'block/duskcap_lit')
    im = canvas()
    art(im, ['.rhr.', 'rhmmr', 'hmmms', 'rmmsd', '.rsd.'], {'r': '6c5880', 'h': 'a596b2', 'm': '8c7c9c', 's': '7b6b8d', 'd': '4a3860'}, 5, 6)
    save(im, 'block/duskcap_spots_large')


def duskcap_stem():
    """A stalk's fibres, running on from block to block: broad pale strands with a few dark seams, and the pith on the cut end."""
    c = ['a398a8', 'bdb1bd', 'cdc3c9', 'd8cfd2', 'e6dfde']
    im = canvas()
    strand = [2, 3, 3, 3, 2, 2, 3, 3, 3, 1, 2, 3, 3, 2, 2, 3]
    for x in range(16):
        for y in range(16):
            put(im, x, y, c[strand[(x + (1 if 5 <= y < 11 and x in (3, 4, 9, 10) else 0)) % 16]])
    for x, y, n, i in ((1, 2, 5, 4), (12, 8, 5, 4), (4, 11, 4, 1), (14, 1, 4, 1), (7, 4, 4, 4)):
        for k in range(n):
            put(im, x, (y + k) % 16, c[i])
    save(im, 'block/duskcap_stem')
    im = canvas()
    f = clumps('duskcap pith', 24, (1.0, 1.8), 1.5, 0.0)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) + (0.6 if abs(abs(x - 7.5) - abs(y - 7.5)) < 2 else 0)
            put(im, x, y, c[1 if d > 7 else 2 if d > 5.6 else 4 if f[y, x] > 0.6 else 3])
    save(im, 'block/duskcap_stem_top')


def duskcap_sprouts():
    """The little caps' skin: the giants' purple with small pale spots, lit or dim."""
    for suffix, c, spot in (('', ['4e3a64', '584270', '654d7e'], 'a596b2'), ('_lit', ['603890', '7543ab', '8f58c6'], 'f4e2ff')):
        im = canvas()
        f = clumps('duskcap sprouts', 26, (1.0, 2.0), 1.5, 0.0)
        for y in range(16):
            for x in range(16):
                put(im, x, y, c[0 if f[y, x] < 0.3 else 2 if f[y, x] > 0.75 else 1])
        for x, y in ((2, 3), (6, 1), (10, 4), (14, 2), (4, 7), (8, 8), (12, 7), (1, 11), (6, 12), (10, 11), (14, 13), (3, 15)):
            put(im, x, y, spot)
        save(im, 'block/duskcap_sprout_cap' + suffix)


def moth_roost():
    """Papery layers wound round and round, each lipped over the one below; lit, the moths shine through them."""
    sets = {'': ['675f84', '7a7198', '9189ae', 'a69dc0', 'c0b8d4'], '_lit': ['cbb074', 'e2ce94', 'f0dfa8', 'faf0c8', 'fffbe6']}
    wave = [0, 0, 1, 1, 2, 2, 1, 1, 0, 0, 0, 1, 1, 1, 0, 0]
    tint = clumps('roost', 30, (1.0, 2.0), 2.6, 0.0)
    for suffix, c in sets.items():
        im = canvas()
        for y in range(16):
            for x in range(16):
                band, step = divmod(y + wave[(x + (y // 4) * 5) % 16], 4)
                i = [3, 2, 2, 0][step]
                if step < 3:
                    i += int(tint[y, x] > 0.8) - int(tint[y, x] < 0.22)
                elif step == 3 and tint[y, x] > 0.75:
                    i = 1
                put(im, x, y, c[i])
        save(im, 'block/moth_roost_side' + suffix)
        if suffix:  # the moths' shadows on the paper, one for each inside (round the belly, texture rows 5 to 10)
            for n, (mx, my) in enumerate(((4, 5), (9, 6), (6, 8)), 1):
                for dx, dy, dark in ((0, 0, 1), (2, 0, 1), (0, 1, 1), (1, 1, 2), (2, 1, 1), (1, 2, 2)):
                    put(im, mx + dx, my + dy, '8a6c50' if dark == 1 else '5c4038')
                save(im, 'block/moth_roost_side_lit_%d' % n)
    c = sets['']
    im = canvas()
    for y in range(16):
        for x in range(16):
            a = np.arctan2(y - 7.5, x - 7.5)
            d = np.hypot(x - 7.5, y - 7.5) + 0.45 * np.sin(3 * a + 0.6) + a / (2 * np.pi) * 2.6
            i = [3, 2, 0][int(d % 2.6 / 2.6 * 3)]
            put(im, x, y, c[min(4, i + (i == 3 and x + y < 14))])
    save(im, 'block/moth_roost_end')
    dust = clumps('roost_dust', 30, (0.8, 1.6), 1.4, 0.0)
    save(ramp(dust, ['b79fe0', 'd6c6f2', 'ebe2fb', 'fbf8ff'], [14, 26, 34, 26]), 'block/moth_roost_dust')
    moth_roost_models()


def moth_roost_models():
    """The lantern with one to three moths in it, and the Moth Dust that cakes it: a little, a lot, and full (hanging off it)."""
    import json
    at = os.path.join(ASSETS, 'models/block/moth_roost')

    def write(path, d):
        with open(path, 'w') as f:
            json.dump(d, f)
            f.write('\n')
    for n in (1, 2, 3):
        write(at + '_lit_%d.json' % n, {'parent': 'endoverhaul:block/moth_roost_lit', 'textures': {'side': 'endoverhaul:block/moth_roost_side_lit_%d' % n}})

    def lump(frm, to):
        faces = {}
        for f, (i, j) in {'up': (0, 2), 'down': (0, 2), 'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1)}.items():
            faces[f] = {'uv': [frm[i], 16 - to[j] if j == 1 else frm[j], to[i], 16 - frm[j] if j == 1 else to[j]], 'texture': '#dust'}
        return {'from': frm, 'to': to, 'faces': faces, 'neoforge_data': {'block_light': 7, 'sky_light': 0}}
    # on the belly's ledge, in corners first; then right round; then drips over the edge and a clot under the mouth
    some = [lump([2.8, 10.6, 2.8], [6, 11.5, 5]), lump([10, 10.6, 11], [13.2, 11.7, 13.2]), lump([11.2, 10.6, 3.5], [13.2, 11.3, 7]), lump([2.8, 10.6, 9], [4.6, 11.4, 12])]
    lot = [lump([2.8, 10.6, 2.8], [13.2, 11.6, 13.2]), lump([3.6, 2.8, 3.6], [12.4, 3.6, 12.4])]
    full = [lump([2.7, 10.2, 2.7], [13.3, 12.1, 13.3]), lump([3.5, 2.6, 3.5], [12.5, 4.2, 12.5]), lump([5.5, 0.2, 5.5], [10.5, 1.4, 10.5])]
    for i, h in ((3.5, 3), (6, 1.6), (8.5, 4), (11, 2.2)):
        full += [lump([i, 10.2 - h, 2.6], [i + 1.6, 10.2, 3.4]), lump([14.4 - i, 10.2 - h, 12.6], [16 - i, 10.2, 13.4]),
                 lump([2.6, 10.2 - h, 14.4 - i], [3.4, 10.2, 16 - i]), lump([12.6, 10.2 - h, i], [13.4, 10.2, i + 1.6])]
    for name, parts in (('some', some), ('lot', lot), ('full', full)):
        write(at + '_dust_%s.json' % name, {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                                           'textures': {'dust': 'endoverhaul:block/moth_roost_dust', 'particle': '#dust'}, 'elements': parts})
    parts = [{'when': {'moths': str(n)}, 'apply': {'model': 'endoverhaul:block/moth_roost' + ('_lit_%d' % n if n else '')}} for n in range(4)]
    parts += [{'when': {'dust': d}, 'apply': {'model': 'endoverhaul:block/moth_roost_dust_' + m}} for d, m in (('1|2', 'some'), ('3|4', 'lot'), ('5', 'full'))]
    write(os.path.join(ASSETS, 'blockstates/moth_roost.json'), {'multipart': parts})


def dimensional_tear():
    """A rip with nothing behind it but dark; the left lip catches the light. Tears stack, so it tiles."""
    rows = ['....qpwkkkpq....', '....qpwkkkkpq...', '.....qpwkkkkpq..', '......qpwkkkpq..', '.......pwkkkpp..', '......qpwkkkpq..',
            '.....qpwkkkkpq..', '....qpwkkkkpq...', '...qpwkkkkkpq...', '...pwkkkkkpq....', '..qpwkkkkpq.....', '..qpwkkkpq......',
            '..ppwk*kpq......', '...pwkkkkpq.....', '...qpwkkkkpq....', '....qpwkkkpq....']
    save(art(canvas(), rows, {'q': '4b2390', 'p': '9646dc', 'w': 'e0b4ff', 'k': '0c0416', '*': '3d2a78'}), 'block/dimensional_tear')


SLATE = ['16151f', '211f30', '2c2a41', '373451', '444163', '555179']  # blue-black, a little violet; brighter reads as a blue floor


def write_json(path, obj):
    with open(os.path.join(ASSETS, path + '.json'), 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def slate_top(seed):
    """The top of a sheet: broad flat flakes, each a step above the next, in the sides' own blue."""
    f = 0.75 * clumps(seed + 40, 16, (2.4, 4.2), 1.5, 0.5, 0.7, 0.05) + 0.25 * clumps(seed + 60, 40, (1.0, 1.8), 1.8, 0.5)
    f = f.flatten().argsort(kind='stable').argsort(kind='stable').reshape(16, 16) / 255.0
    return ramp(f, SLATE, [2, 10, 30, 36, 18, 4])


def slate_cut():
    """The worked slates: polished, bricks and tiles. Each brick and tile is a stone of its own tone, with no
    flecks: on a wall they made a grid of dots."""
    rnd = random.Random(7)

    def stone(im, x0, y0, x1, y1, tone):
        for y in range(y0, y1):
            for x in range(x0, x1):
                k = tone + (rnd.random() < 0.18) - (rnd.random() < 0.18)
                if y == y0 or x == x0:
                    k = tone + 2 if y == y0 and x < x1 - 1 else tone + 1
                elif y == y1 - 1 or x == x1 - 1:
                    k = tone - 1
                put(im, x, y, SLATE[max(1, min(5, k))], True)

    def blank():
        im = canvas()
        im.paste(rgb(SLATE[0]) + (255,), (0, 0, 16, 16))
        return im

    im = blank()
    stone(im, 0, 0, 15, 15, 3)
    for x, y in ((3, 9), (4, 8), (5, 7), (6, 6), (9, 12), (10, 11), (11, 10)):  # the grain, polished flat
        put(im, x, y, SLATE[4])
    save(im, 'block/polished_void_slate')
    im = blank()
    for row, tones in enumerate(((3, 2), (2, 3), (3, 3), (2, 2))):
        for col, tone in enumerate(tones):
            x = col * 8 + (4 if row % 2 else 0)
            stone(im, x, row * 4, x + 7, row * 4 + 3, tone)
    save(im, 'block/void_slate_bricks')
    im = blank()
    for i, tone in enumerate((3, 2, 2, 3)):
        stone(im, i % 2 * 8, i // 2 * 8, i % 2 * 8 + 7, i // 2 * 8 + 7, tone)
    save(im, 'block/void_slate_tiles')


def void_slate():
    """Slate in split sheets, lit along their upper edges. Three sides that differ; only one holds a violet fleck, so
    a cliff of it shows a few flecks and no grid of them."""
    for k, seed in enumerate((3, 8, 19)):
        rnd = random.Random(seed)
        f = clumps(seed, 26, (1.0, 1.7), 3.4, 0.0, 1.0, 0.10)
        # the splits: dark lines that wander a pixel up or down and break off
        for base in (3, 8, 13):
            y, gap = base + rnd.randint(-1, 1), rnd.randrange(16)
            for x in range(16):
                if x and x % rnd.choice((4, 5, 6)) == 0 and x < 12:
                    y = max(base - 1, min(base + 1, y + rnd.choice((-1, 1))))
                elif x >= 12:
                    y += (base > y) - (base < y)
                if (x - gap) % 16 > 3:
                    f[y % 16, x] = 0.02
                    f[(y + 1) % 16, x] = max(f[(y + 1) % 16, x], 0.72)
        im = ramp(f, SLATE, [12, 14, 24, 27, 17, 6])
        if k == 0:
            for x, y, c in ((10, 5, '7f66a6'), (11, 5, '644f8c'), (10, 6, '564479'), (4, 11, '644f8c')):
                put(im, x, y, c)
        name = 'void_slate' + ('_%d' % k if k else '')
        save(im, 'block/' + name)
        save(slate_top(seed), 'block/void_slate_top' + ('_%d' % k if k else ''))
        for turned in ('', '_horizontal'):
            write_json('models/block/void_slate' + turned + ('_%d' % k if k else ''), {
                'parent': 'minecraft:block/cube_column' + turned,
                'textures': {'end': 'endoverhaul:block/void_slate_top' + ('_%d' % k if k else ''), 'side': 'endoverhaul:block/' + name}})
    pick = lambda turned, **turn: [{'model': 'endoverhaul:block/void_slate' + turned + n, **turn, **w}
                                   for n, w in (('', {}), ('_1', {'weight': 2}), ('_2', {'weight': 2}))]
    write_json('blockstates/void_slate', {'variants': {
        'axis=x': pick('_horizontal', x=90, y=90), 'axis=y': pick(''), 'axis=z': pick('_horizontal', x=90)}})


def cobbled_void_slate():
    """Broken slate: separate stones, each with a lit upper left edge, a dark foot and a dark gap round it."""
    stones = [(2.5, 2, 0), (8, 1.5, 1), (13.3, 3, 0), (5, 6.5, 1), (10.5, 6.6, 0), (15.6, 8, 1), (2, 10.6, 0), (7.6, 11.4, 1), (12.7, 12, 0), (4.4, 15, 0)]
    d = np.zeros((len(stones), 16, 16))
    for i, (cx, cy, _) in enumerate(stones):
        for y in range(16):
            for x in range(16):
                wave = 0.5 * np.sin(x * np.pi / 4 + i * 2) + 0.5 * np.sin(y * np.pi / 4 + i)
                d[i, y, x] = wave * 0.7 + np.hypot((x - cx + 8) % 16 - 8, ((y - cy + 8) % 16 - 8) * 1.25)
    own, near = d.argmin(0), np.sort(d, 0)
    gap = near[1] - near[0] < 0.95
    im = canvas()
    for y in range(16):
        for x in range(16):
            i = own[y, x]
            if gap[y, x]:
                put(im, x, y, SLATE[0])
                continue
            other = lambda dx, dy: gap[(y + dy) % 16, (x + dx) % 16] or own[(y + dy) % 16, (x + dx) % 16] != i
            k = 2 + stones[i][2]
            k += 2 if other(0, -1) and other(-1, 0) else 1 if other(0, -1) or other(-1, 0) else 0
            k -= 1 if other(0, 1) or other(1, 0) else 0
            put(im, x, y, SLATE[k])
    save(im, 'block/cobbled_void_slate')


def scale_pile():
    """Dragon scales lying over one another, points down: each has a sheen on its shoulder and a dark edge."""
    scale = ['OdmmmmdO', 'OmhlmmdO', '.OmlmdO.', '..OmdO..']
    key = {'O': '0c0713', 'd': '2a1838', 'm': '432558', 'l': '6d3a86', 'h': 'b05cc0', 'x': '1b1026'}
    im = canvas()
    for y in range(16):
        for x in range(16):
            put(im, x, y, key['x'])
    for row in (3, 2, 1, 0):
        for col in (0, 1):
            dull = {'h': key['l'], 'l': '5a3070'} if (row, col) in ((0, 1), (1, 0), (2, 0), (3, 1)) else {}
            art(im, scale, key | dull, col * 8 + (4 if row % 2 else 0), row * 4, True)
            # the point reaches down over the shoulders of the row below
            put(im, col * 8 + (4 if row % 2 else 0) + 3, row * 4 + 4, key['m'], True)
            put(im, col * 8 + (4 if row % 2 else 0) + 4, row * 4 + 4, key['O'], True)
    save(im, 'block/scale_pile')


LOAM = ['4b3944', '594652', '685360', '776170', '867081']


def loam_ground(seed):
    return clumps(seed, 34, (1.1, 2.4), 1.5, -0.4, 1.0, 0.12)


def loams():
    """Chorus Loam: soft dark soil in crumbs, with chips of chorus rind in it. Pebbled Loam: the same soil round rounded
    End Stone pebbles. The world turns the tops (blockstates), so a patch of either has no grid."""
    chip = ['hl.', 'lmO', '.O.']
    twig = ['.hl', 'lmO', 'O..']
    for name, seed in (('chorus_loam_top', 31), ('chorus_loam', 46)):
        im = ramp(loam_ground(seed), LOAM, [10, 24, 34, 24, 8])
        key = {'h': 'a78aa9', 'l': '917394', 'm': '7a5d7e', 'O': LOAM[0]}
        for x, y, rows in ((2, 3, chip), (10, 1, twig), (12, 9, chip), (5, 11, twig)):
            art(im, rows, key, x, y, True)
        save(im, 'block/' + name)
    big = ['.hhl.', 'hllmO', 'lmmdO', '.ddO.']
    mid = ['.hl.', 'hmdO', '.dO.']
    flat = ['hhl.', 'mmdO', '.OO.']
    small = ['ld.', '.O.']
    stone = {'h': 'd6d5a0', 'l': 'c2bf8d', 'm': 'aba67b', 'd': '8c8566', 'O': LOAM[0]}  # End Stone, dulled by the soil on it
    for name, seed, laid in (
            ('pebbled_loam_top', 21, ((1, 1, big), (9, 0, flat), (8, 5, mid), (13, 6, small), (2, 9, flat), (10, 11, big), (6, 13, small))),
            ('pebbled_loam', 27, ((9, 1, big), (1, 3, mid), (6, 7, small), (12, 9, mid), (2, 11, big), (9, 13, flat)))):
        im = ramp(loam_ground(seed), LOAM, [14, 26, 34, 20, 6])
        for x, y, rows in laid:
            art(im, rows, stone, x, y, True)
        save(im, 'block/' + name)
    for name in ('chorus_loam', 'pebbled_loam'):
        write_json('blockstates/' + name, {'variants': {'': [
            {'model': 'endoverhaul:block/' + name, **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}})


def crack(im, points, colours):
    """A glowing crack through these pixels, brightest in its middle, with a dark lip below and right of it."""
    for x, y in points:
        for dx, dy in ((1, 0), (0, 1), (-1, 0)):
            put(im, x + dx, y + dy, SLATE[0], True)
    n = len(points)
    for i, (x, y) in enumerate(points):
        put(im, x, y, colours[max(0, len(colours) - 1 - int(abs(i - n / 2) / (n / 2) * len(colours)))], True)


def breathing_slate():
    """Void Slate that has split: the breath glows in the cracks. It lies among Void Slate, so its stone is the same."""
    glow = CYAN[2:6]
    cracks = {  # two of each, and none reaches the edge: on a cliff they stay cracks and join into no line
        'breathing_slate': ([(5, 2), (5, 3), (6, 4), (6, 5), (7, 6), (7, 7), (7, 8), (6, 9), (6, 10), (5, 11), (5, 12)],
                            [(8, 8), (9, 9), (10, 9), (11, 10)], [(5, 6), (4, 7), (3, 7)]),
        'breathing_slate_1': ([(11, 4), (10, 5), (10, 6), (9, 7), (9, 8), (9, 9), (10, 10), (10, 11), (11, 12), (11, 13)],
                              [(8, 6), (7, 5), (6, 5), (5, 4)]),
        'breathing_slate_top': ([(3, 5), (4, 5), (5, 6), (6, 7), (7, 7), (8, 8), (9, 8), (10, 9), (11, 9), (12, 10)],
                                [(8, 9), (7, 10), (7, 11), (6, 12)], [(10, 7), (10, 6), (11, 5)])}
    for name, (trunk, *forks) in cracks.items():
        rock = 'void_slate_top_1' if name.endswith('top') else 'void_slate_2' if name.endswith('1') else 'void_slate_1'
        im = Image.open(os.path.join(TEXTURES, 'block', rock + '.png')).convert('RGBA')
        for points in forks:
            crack(im, points, glow[:2])
        crack(im, trunk, glow)
        save(im, 'block/' + name)
    for n in ('', '_1'):
        write_json('models/block/breathing_slate' + n, {'parent': 'minecraft:block/cube_column', 'textures': {
            'end': 'endoverhaul:block/breathing_slate_top', 'side': 'endoverhaul:block/breathing_slate' + n}})
    write_json('blockstates/breathing_slate', {'variants': {'': [
        {'model': 'endoverhaul:block/breathing_slate' + n, **({'y': y} if y else {})} for n in ('', '_1') for y in (0, 90, 180, 270)]}})


def void_well_empty():
    """The bed of a drained well: mud dried into curling plates, still damp with what it held down in the cracks."""
    mud = ['0d2830', '1f2530', '2b323e', '38404c', '47505c']
    rnd = random.Random('dry well')
    cells = [(c * 5.3 + rnd.uniform(0, 3.4), r * 5.3 + rnd.uniform(0, 3.4)) for r in range(3) for c in range(3)]
    d = np.zeros((9, 16, 16))
    yy, xx = np.mgrid[0:16, 0:16].astype(float)
    for i, (cx, cy) in enumerate(cells):
        d[i] = np.hypot((xx - cx + 8) % 16 - 8, (yy - cy + 8) % 16 - 8)
    own, near = d.argmin(0), np.sort(d, 0)
    gap = near[1] - near[0] < 0.9
    im = canvas()
    for y in range(16):
        for x in range(16):
            if gap[y, x]:
                put(im, x, y, mud[0])
                continue
            k = 2 + (own[y, x] % 3 == 0)
            k += 1 if gap[(y - 1) % 16, x] and not gap[y, (x + 1) % 16] else 0
            k -= 1 if gap[(y + 1) % 16, x] or gap[y, (x + 1) % 16] else 0
            put(im, x, y, mud[k])
    save(im, 'block/void_well_empty')
    write_json('blockstates/void_well', {'variants': {'full=true': {'model': 'endoverhaul:block/void_well'}, 'full=false': [
        {'model': 'endoverhaul:block/void_well_empty', **({'y': y} if y else {})} for y in (0, 90, 180, 270)]}})


if __name__ == '__main__':
    crystal_set()
    shelf_crystal()
    weeping_stone()
    suspended_end_stone()
    scorched_end_stone()
    worn_end_stone()
    fen_ash()
    abyss_moss()
    tendril_mat()
    domain_coral_block()
    litter_blocks()
    lift_pad()
    chain_anchor()
    fixed_star()
    spore_puff()
    void_tears_content()
    ashen_moss()
    heartvein()
    pulse_pods()
    well_heart()
    stripped_pith()
    chorus_trapdoor()
    grove_sprout_icons()
    duskcap()
    duskcap_stem()
    duskcap_sprouts()
    moth_roost()
    dimensional_tear()
    void_slate()
    slate_cut()
    cobbled_void_slate()
    scale_pile()
    breathing_slate()
    loams()
    void_well_empty()
