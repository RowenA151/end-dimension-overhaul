#!/usr/bin/env python3
"""The two meats of 2026-12-23, raw and cooked, drawn by hand: Voidfish, a side cut off a fish of the End's waters
(pale, banded flesh, with the dark skin and the tail still on), and Shellmeat, the curled tail of a Scutter with the last
plate still on. Then what splits them by family (common goods, 2026-12-23): Skyfin, a sky fish's wing; the Knucklebone
Claw; the dish of each family; the Dust Cake's block; and the tendril gone limp under a signal.

Usage: python3 scripts/creature-meat-textures.py"""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures/item')

# k skin in shade, s skin, h skin catching light, d flesh in shade, f flesh, l lit flesh, r the bands
VOIDFISH = """
..............hh
..........hh.hhs
..........hsshs.
.......dddksssk.
.....ddlllfsskkk
....dllfrfrds.kk
...dllfrffrdsk..
..dllfrffrfdsk..
..dlfrffrfffdk..
.dlfrffrffrdsk..
.dlffrffrffdk...
.dlfrffrffdsk...
.dffffrffdsk....
.dfrffffdsk.....
..dddddssk......
...kkkkkk.......
"""
# p plate lit, q plate, o edge in light, k edge in shade, d flesh in shade, f flesh, l lit flesh, r the bands
SHELLMEAT = """
................
.....oooook.....
...oolllllfkk...
..ollfrllfrffk..
..olfrffffrffdk.
.olffrfdddffrdk.
.olrrfdk.kdrrdk.
.olfffk...kffdk.
.offfdk...kfrdk.
.kdrrdk..opppqk.
.kdffdk.oppqqqk.
..kddk..kqqpqok.
...kk...kopqok..
.......kpqokk...
......kpokk.....
......kkk.......
"""
# k skin in shade, s skin, h skin in light, d flesh in shade, f flesh, l lit flesh, r the rays of the fin
SKYFIN = """
...hhh..........
.hhlllhh........
.hlfflllhh......
.hlrffrflls.....
..hfrfffrfls....
..hlfrfffrfls...
...hfrffffrfs...
...hlfrffffrfs..
....hfrfffffrsk.
....hldddrfffsk.
.....sk.kdrffsk.
.....k...kdrfsk.
..........kdfsk.
...........kdsk.
............ksk.
.............k..
"""
# o rim in light, p shell, q shell in shade, k edge, l lit, t the biting edge, d and f the flesh where it was cut off
CLAW = """
.........kkk....
...kk...kolpk...
..kolk..klppqk..
.kolpk.kolppqk..
.klppk.klppqk...
.kpptkktppqqk...
.kppttttppqk....
.kpppppppqqk....
.kqppppppqk.....
..kqppppqk......
...kqqqqk.......
....kqqkk.......
....kpplqk......
.....kqffdk.....
......kfddk.....
.......kkk......
"""
# w the stick, x its shade; the meat as above
SKEWER = """
..............ww
.............wx.
.........kkkwx..
........kllfk...
.......kllffrk..
.....kkklffrdk..
....kllfkfrdk...
...kllffrkkk....
...klffrdkk.....
.kkkkfrdk.......
kllfkkkk........
kllffrk.........
klffrdk.........
.kfrdk..........
.wkkk...........
wx..............
"""
# v popped chorus outside, u its shade, y its light; f l r the fish inside; g a green-blue heart
ROLL = """
................
................
.....kkkkk......
...kkyyvvvkk....
..kyylffrvvvk...
.kyvlfrfffrvuk..
.kyvffrggfrvuvk.
.kvvfrfggffvuvk.
.kvvrffrffdvuvuk
.kuvvffrddvuvvuk
.kkuvvvvvvuvvuuk
..kvkuuuuuvyvuk.
..kuvvyvvvvvuuk.
...kkuvvvvuuuk..
.....kkkkkkkk...
................
"""
# What sits in the wooden bowl of the Grazer Stew: its top nine rows. a b c d the broth, light to dark; the rest per dish
CLAW_BOIL = """
................
................
................
....kk....kk....
...kolk..kppk...
...kppkmmkqpk...
..kkpptmMMtqkk..
..kbqpqmMnmqbk..
..kabbaabcbaak..
"""
FISH_SOUP = """
................
................
................
.....kkk........
....kllfkk..gg..
...kllfrffk.gG..
..kklffrffdkGkk.
..kbffrffdbgbck.
..kabbaGabcbaak.
"""
COLOURS = {
    'voidfish': (VOIDFISH, dict(k='1b2140', s='2f3a66', h='5a78a8', d='8488b8', f='cdd0ea', l='f2f4fd', r='989cc9')),
    'cooked_voidfish': (VOIDFISH, dict(k='241a26', s='43323f', h='6e5560', d='a88a78', f='d9c3a4', l='f2e4c8', r='b3937a')),
    'shellmeat': (SHELLMEAT, dict(k='4a3a66', d='9c8ab8', f='d9cfe6', l='f6f2fb', r='ae97cd', p='eef0b8', q='c9c587', o='806c9c')),
    'cooked_shellmeat': (SHELLMEAT, dict(k='4a2f2c', d='99705a', f='dcb98f', l='f4dfb8', r='b98a68', p='d9cf94', q='a99b62', o='7a5546')),
    'skyfin': (SKYFIN, dict(k='23456b', s='3f7ba6', h='8fd0e8', d='a99bc9', f='e6d8ee', l='fbf4fb', r='c5a8d6')),
    'cooked_skyfin': (SKYFIN, dict(k='3a2531', s='6b4650', h='b98d84', d='b18a72', f='e4cba4', l='f7ead0', r='c19a78')),
    'knucklebone_claw': (CLAW, dict(k='3d3152', o='ffffff', l='f8f4e6', p='ddd5c8', q='a898b0', t='6f5f8c', f='f0c9dc', d='c48fb4')),
    'cooked_knucklebone_claw': (CLAW, dict(k='3f2c40', o='fffaf0', l='f6e2c0', p='d9bc94', q='a3866f', t='6d5268', f='f7ead0', d='c9ab90')),
    'shellmeat_skewer': (SKEWER, dict(k='4a2f2c', w='a07a4a', x='68492a', d='99705a', f='dcb98f', l='f4dfb8', r='b98a68')),
    'skyfin_roll': (ROLL, dict(k='2c1838', v='b98fc9', u='85609c', y='e6cdf0', f='e4cba4', l='f7ead0', r='c19a78', d='b18a72', g='6fd6e8')),
}
BOWLS = {
    'claw_boil': (CLAW_BOIL, dict(k='231a2c', o='fffaf0', l='f6e2c0', p='d9bc94', q='a3866f', t='6d5268', m='7a55b8', M='a07fe0', n='4c3480', a='8a5a86', b='74477a', c='5c3766')),
    'voidfish_soup': (FISH_SOUP, dict(k='161c2c', l='f2e4c8', f='d9c3a4', r='b3937a', d='a88a78', g='1f8f8c', G='4ff0dc', a='4c86a0', b='3b6c8c', c='2f5478')),
}


def draw(art, colours, height=16):
    rows = art.strip('\n').split('\n')
    assert len(rows) == height and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                im.putpixel((x, y), (*bytes.fromhex(colours[c]), 255))
    return im


def smoked_fillet():
    """The cooked fillet, darker and glossier from the smoke, with three Driftberries on it."""
    im = Image.open(os.path.join(OUT, 'cooked_drifter_fillet.png')).convert('RGBA')
    for y in range(16):
        for x in range(16):
            r, g, b, a = im.getpixel((x, y))
            if a:  # smoke takes the warmth out: umber and mauve, the light parts tan
                v = (r * 3 + g * 5 + b * 2) / 10 / 255
                lo, hi = (0x24, 0x1c, 0x2a), (0xe2, 0xc8, 0xa4)
                im.putpixel((x, y), (*(int(p + (q - p) * v ** 1.15) for p, q in zip(lo, hi)), a))
    for x, y in ((5, 9), (8, 6), (9, 9)):
        for dx, dy, c in ((0, 0, 'dfe8ff'), (1, 0, '9db4ff'), (0, 1, '9db4ff'), (1, 1, '4a5cc0')):
            im.putpixel((x + dx, y + dy), (*bytes.fromhex(c), 255))
    return im


def limp_tendrils():
    """A tendril with a signal on it: colour gone, hanging still and straight, its strands drawn in to the middle."""
    block = os.path.join(OUT, '..', 'block')
    for name in ('void_tendril', 'void_tendril_pods'):
        live = Image.open(os.path.join(block, name + '.png')).convert('RGBA').crop((0, 0, 16, 16))
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                r, g, b, a = live.getpixel((x, y))
                if not a:
                    continue
                v = (r + g * 2 + b) / 4
                pod = name.endswith('pods') and r > g  # the fruit keeps its colour
                im.putpixel((4 + x // 2, y), (r, g, b, a) if pod else (int(v * .62), int(v * .7), int(v * .8), a))
        im.save(os.path.join(block, name + '_limp.png'))


def dust_cake():
    """The roost's dust pressed hard: its own flecks on the top and the underside, layers with a dark seam between them on the side."""
    block = os.path.join(OUT, '..', 'block')
    dust = Image.open(os.path.join(block, 'moth_roost_dust.png')).convert('RGBA').crop((0, 0, 16, 16))
    dust.save(os.path.join(block, 'dust_cake_top.png'))
    side = dust.copy()
    for y in range(16):
        for x in range(16):
            r, g, b, a = side.getpixel((x, y))
            k = .93 if y % 2 == 0 else .74 if (x * 5 + y * 3) % 7 else .84  # a seam under each layer, broken here and there
            side.putpixel((x, y), (int(r * k), int(g * k), int(b * (k + .03)), a))
    side.save(os.path.join(block, 'dust_cake_side.png'))


if __name__ == '__main__':
    for name, (art, colours) in COLOURS.items():
        draw(art, colours).save(os.path.join(OUT, name + '.png'))
        print(name)
    stew = Image.open(os.path.join(OUT, 'grazer_stew.png')).convert('RGBA')
    for name, (art, colours) in BOWLS.items():
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        im.paste(stew.crop((0, 8, 16, 16)), (0, 8))
        for x in range(16):  # the stew's own broth, seen along the rim
            r, g, b, a = im.getpixel((x, 8))
            if b > g and a:
                im.putpixel((x, 8), (0, 0, 0, 0))
            r, g, b, a = im.getpixel((x, 9))
            if b > g and a:
                im.putpixel((x, 9), (*bytes.fromhex(colours['c']), 255))
        im.alpha_composite(draw(art, colours, 9))
        im.save(os.path.join(OUT, name + '.png'))
        print(name)
    smoked_fillet().save(os.path.join(OUT, 'smoked_fillet.png'))
    dust_cake()
    limp_tendrils()
