#!/usr/bin/env python3
"""The Moult's textures (docs/22): Dragon Slough (three sheets), its Tatters, the Second Skin, the empty skin it leaves, and
the flakes in its air.

  python3 scripts/moult-textures.py

Shed skin is pearl, thin enough to see through, with the print of the scales that were under it: each scale's rim is the
thickest, its middle the thinnest. No cyan glow: that is breath and Stormglass.
"""
import numpy as np
from PIL import Image

from texture_kit import ASSETS, art, canvas, rgb, save

PEARL = ['7d8fa0', '9fb0bb', 'bccbd0', 'd5e0e0', 'e9f0ea', 'fbfdf4']  # the fold's shadow up to a lit rim


BIG = ['e......e', 'e......e', 'e......e', 'ed....de', '.e....e.', '.ed..de.', '..edde..', '...ee...']
SMALL = ['e..e', 'e..e', '.ee.', '....']


def scales(w, h, seed, thin=196, thick=232, scale=BIG):
    """Rows of overlapping scales, points down, tiling: a shade (0..1) and an alpha for every pixel."""
    rnd = np.random.default_rng(seed)
    n = len(scale)
    shade, alpha = np.zeros((h, w)), np.zeros((h, w))
    tone = rnd.uniform(-0.09, 0.09, (h // n + 1, w // n + 1))
    rim = lambda x, y: scale[y % n][(x + (n // 2 if (y // n) % 2 else 0)) % n]
    for y in range(h):
        for x in range(w):
            c, over = rim(x, y), rim(x, (y - 1) % h)
            shift = x + (n // 2 if (y // n) % 2 else 0)
            t = tone[y // n, shift // n % (w // n)]
            if c == 'e':
                shade[y, x], alpha[y, x] = 0.9 + (0.09 if shift % n < n // 2 else 0), thick
            elif c == 'd':
                shade[y, x], alpha[y, x] = 0.8 + t * 0.5, thin + 18
            elif over == 'e':  # the shadow under the scale that lies over this one
                shade[y, x], alpha[y, x] = 0.5, thin + 16
            else:
                shade[y, x], alpha[y, x] = 0.7 + t, thin
    return shade, alpha


def paint(shade, alpha):
    im = canvas(shade.shape[1], shade.shape[0])
    for y in range(im.height):
        for x in range(im.width):
            c = PEARL[int(np.clip(shade[y, x], 0, 0.999) * len(PEARL))]
            im.putpixel((x, y), rgb(c) + (int(np.clip(alpha[y, x], 0, 255)),))
    return im


def slough():
    for k in range(3):
        shade, alpha = scales(16, 16, 5 + k)
        if k:  # a vein, or a crease where it was folded
            for x in range(16):
                y = int(round(8 + 3.2 * np.sin((x + 5 * k) * np.pi / 8) + (1.4 if k == 2 else 0) * np.sin(x * np.pi / 4))) % 16
                shade[y, x], alpha[y, x] = 0.42, 214
                shade[(y - 1) % 16, x] = 0.9
        save(paint(shade, alpha), 'block/dragon_slough' + ('' if k == 0 else '_%d' % k))


def tatters():
    shade, alpha = scales(16, 16, 21, 205, 235)
    rnd = np.random.default_rng(4)
    # three strips, each with its own ragged edge that tiles from one block down to the next
    strips = [(1, 5), (6, 11), (12, 15)]
    ends = [10, 14, 7]
    for tip in (False, True):
        a = np.zeros((16, 16))
        s = shade.copy()
        for (x0, x1), end in zip(strips, ends):
            for y in range(16):
                l = x0 + int(round(0.5 + 0.8 * np.sin(y * np.pi / 8 + x0)))
                r = x1 + int(round(0.7 * np.sin(y * np.pi / 4 + x1)))
                for x in range(max(0, l), min(16, r)):
                    if tip and y > end - 2 * abs(x - (l + r) / 2) + rnd.integers(0, 2):
                        continue
                    a[y, x] = alpha[y, x]
                    if x in (l, r - 1):
                        s[y, x], a[y, x] = (0.9 if x == l else 0.45), 235
        save(paint(s, a), 'block/slough_tatters' + ('_tip' if tip else ''))


def second_skin():
    key = dict(zip('abcdef', PEARL)) | {'O': '4b5a6c', 'k': '26303e', 'v': '3a4656'}
    save(art(canvas(), [
        '.....OOOOO......',
        '....OeffedO.....',
        '...OefeeddcO....',
        '...OekkekkcO....',
        '...OekkekkbO....',
        '...OceeedcbO....',
        '..OOOcvvvbOOO...',
        '.OfeeOvkvOdcbO..',
        'OfeddeeOedccbbO.',
        'OedOedddcdcbObO.',
        'OdcOeddcdcbbOcO.',
        'OcO.OedcdcbO.Oa.',
        '.O..OdcOdcbO..O.',
        '....OcO.ObaO....',
        '....Ob...Oa.....',
        '.....O....O.....'], key), 'item/second_skin')


def empty_skin():
    """Laid out as a player's skin (64x64): scale-printed all over, dark where the eyes and mouth were."""
    shade, alpha = scales(64, 60, 33, 195, 235, SMALL)
    s = np.full((64, 64), 0.6)
    a = np.zeros((64, 64))
    s[:60], full = 0.7 + (shade - 0.7) * 0.55, np.full((64, 64), 220.0)
    s[60:] = s[:4]
    full[:60], full[60:] = alpha, alpha[:4]
    for x, y, w, h in ((8, 0, 16, 8), (0, 8, 32, 8), (20, 16, 16, 4), (16, 20, 24, 12), (4, 16, 8, 4), (0, 20, 16, 12), (44, 16, 8, 4), (40, 20, 16, 12),
                       (20, 48, 8, 4), (16, 52, 16, 12), (36, 48, 8, 4), (32, 52, 16, 12)):
        a[y:y + h, x:x + w] = full[y:y + h, x:x + w]
    im = paint(s, a)
    dark = {'k': '26303e', 'v': '4b5a6c'}
    for y, row in enumerate(('........', '........', '.vv..vv.', '.kk..kk.', '.kk..kk.', '...vv...', '..kkkk..', '...kk...')):
        for x, ch in enumerate(row):
            if ch in dark:
                im.putpixel((8 + x, 8 + y), rgb(dark[ch]) + (235,))
    # it split down the back, as they all do
    for y in range(20, 31):
        x = 35 + (y % 3 == 0)
        im.putpixel((x, y), (0, 0, 0, 0))
        im.putpixel((x + 1, y), (0, 0, 0, 0))
        im.putpixel((x - 1, y), rgb(PEARL[5]) + (250,))
    save(im, 'entity/empty_skin')


def flakes():
    shapes = (['.ee.....', 'effe....', '.effd...', '..ddc...'], ['..e.....', '.efd....', 'efdc....', '.dc.....'], ['eff.....', '.edd....', '...c....'])
    for k, rows in enumerate(shapes):
        save(art(canvas(8, 8), rows, dict(zip('abcdef', PEARL)), 1, 2), 'particle/slough_flake_%d' % k)


def sheet():
    """A look at them all, blocks as 3x3 walls over the End's dark: /tmp/moult-textures.png"""
    out = Image.new('RGBA', (1000, 420), (22, 16, 38, 255))
    for k, n in enumerate(('dragon_slough', 'dragon_slough_1', 'dragon_slough_2')):
        t = Image.open(ASSETS + 'block/' + n + '.png').resize((64, 64), 0)
        for i in range(9):
            out.alpha_composite(t, (4 + k * 200 + i % 3 * 64, 4 + i // 3 * 64))
    for k, n in enumerate(('block/slough_tatters', 'block/slough_tatters_tip')):
        out.alpha_composite(Image.open(ASSETS + n + '.png').resize((128, 128), 0), (620, 4 + 128 * k))
    out.alpha_composite(Image.open(ASSETS + 'item/second_skin.png').resize((192, 192), 0), (770, 4))
    out.alpha_composite(Image.open(ASSETS + 'entity/empty_skin.png').resize((192, 192), 0), (4, 210))
    for k in range(3):
        out.alpha_composite(Image.open(ASSETS + 'particle/slough_flake_%d.png' % k).resize((64, 64), 0), (770 + 70 * k, 210))
    out.save('/tmp/moult-textures.png')


if __name__ == '__main__':
    slough(), tatters(), second_skin(), empty_skin(), flakes(), sheet()
