"""Shared helpers for the hand-tuned texture scripts (block-texture-pass.py, item-texture-pass.py).

The look to match is vanilla's: a ramp of five or six colours, short clumps lit from the top left, and no loose
one-pixel noise. Every ground texture tiles.
"""
import os
import random

import numpy as np
from PIL import Image

ASSETS = 'src/main/resources/assets/endoverhaul/textures/'
END_STONE = ['b9b27e', 'c6bf8b', 'd2cd93', 'dcdc9e', 'e6eaab', 'f1f7b9']
CYAN = ['0e2a3a', '134c5a', '1c7a80', '2bb0a8', '3fe6d2', '9ff5ea', 'dffffa']


def rgb(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) if isinstance(c, str) else tuple(c[:3])


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def canvas(w=16, h=16):
    return Image.new('RGBA', (w, h))


def put(im, x, y, c, wrap=False):
    if wrap:
        x, y = x % im.width, y % im.height
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), rgb(c) + (255,))


def save(im, name):
    im.save(os.path.join(ASSETS, name + '.png'))


def clumps(seed, count=44, size=(1.0, 2.3), stretch=1.5, angle=-0.6, depth=1.0, grain=0.16):
    """A tiling 16x16 height field of overlapping pebbly clumps, lit from the top left. Values are ranks in 0..1."""
    rnd = random.Random(seed)
    big = np.zeros((16, 16))
    yy, xx = np.mgrid[0:16, 0:16].astype(float)
    for _ in range(count):
        cx, cy, r, a = rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(*size), angle + rnd.uniform(-0.5, 0.5)
        top = rnd.uniform(0.6, 1.0)
        dx, dy = (xx - cx + 8) % 16 - 8, (yy - cy + 8) % 16 - 8
        u = (dx * np.cos(a) + dy * np.sin(a)) / (r * stretch)
        v = (-dx * np.sin(a) + dy * np.cos(a)) / r
        big = np.maximum(big, top * np.clip(1 - (u * u + v * v), 0, 1) ** 0.5)
    light = 2 * big - np.roll(big, 1, 0) - 0.5 * np.roll(big, 1, 1) - 0.5 * np.roll(big, (1, 1), (0, 1))
    speck = np.array([[rnd.random() for _ in range(16)] for _ in range(16)])
    f = depth * light + 0.45 * big + grain * speck
    order = f.flatten().argsort(kind='stable').argsort(kind='stable').reshape(16, 16)
    return order / 255.0


def ramp(field, colours, weights):
    """Paints a rank field with a ramp (dark to light); weights are each colour's share of the pixels."""
    edges = np.cumsum(np.array(weights, float) / sum(weights))
    im = canvas(field.shape[1], field.shape[0])
    for y in range(field.shape[0]):
        for x in range(field.shape[1]):
            i = min(int(np.searchsorted(edges, field[y, x], side='left')), len(colours) - 1)
            put(im, x, y, colours[i])
    return im


def end_stone(seed):
    return ramp(clumps(seed), END_STONE, [6, 14, 24, 28, 20, 8])


def art(im, rows, key, ox=0, oy=0, wrap=False):
    """Stamps ASCII pixel art; characters missing from the key are left alone."""
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in key:
                put(im, ox + x, oy + y, key[ch], wrap)
    return im
