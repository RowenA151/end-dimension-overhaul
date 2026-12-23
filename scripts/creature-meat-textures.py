#!/usr/bin/env python3
"""The two meats of 2026-12-23, raw and cooked, drawn by hand: Voidfish, a steak cut across a skyfish or one of its water
kin (dark skin, pale flesh in rings, the backbone in the middle), and Shellmeat, the curled tail of a Scutter or a
Knucklebone with the last plate still on.

Usage: python3 scripts/creature-meat-textures.py"""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/main/resources/assets/endoverhaul/textures/item')

# k skin in shade, s skin, h skin catching light, d flesh in shade, f flesh, l lit flesh, r the rings, b bone, m marrow
VOIDFISH = """
................
.......hhhs.....
.....hhlllfss...
....hllfrffffs..
...hlfrfffrffsk.
..hllfrffrfffdk.
..hlfrffbffrfdk.
.hllfrfbmbfrfdk.
.hlffrffbffrfdk.
.hlfrfffdffrfdk.
.slfrffdkdfrddk.
.slffrfdkdffdk..
.ssffffdkkddkk..
..ssdddk.kkkk...
...kkkk.........
................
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
COLOURS = {
    'voidfish': (VOIDFISH, dict(k='1b2140', s='2f3a66', h='5a78a8', d='8488b8', f='c3c6e2', l='eceefa', r='989cc9', b='f4f0ff', m='3fe6d2')),
    'cooked_voidfish': (VOIDFISH, dict(k='241a26', s='43323f', h='6e5560', d='a88a78', f='d9c3a4', l='f2e4c8', r='b3937a', b='fbf5e4', m='8a6c5c')),
    'shellmeat': (SHELLMEAT, dict(k='4a3a66', d='9c8ab8', f='d9cfe6', l='f6f2fb', r='ae97cd', p='eef0b8', q='c9c587', o='806c9c')),
    'cooked_shellmeat': (SHELLMEAT, dict(k='4a2f2c', d='99705a', f='dcb98f', l='f4dfb8', r='b98a68', p='d9cf94', q='a99b62', o='7a5546')),
}


def draw(art, colours):
    rows = art.strip('\n').split('\n')
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                im.putpixel((x, y), (*bytes.fromhex(colours[c]), 255))
    return im


if __name__ == '__main__':
    for name, (art, colours) in COLOURS.items():
        draw(art, colours).save(os.path.join(OUT, name + '.png'))
        print(name)
