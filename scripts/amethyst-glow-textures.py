#!/usr/bin/env python3
"""Glow layers for vanilla amethyst in the End (Rowen 2026-12-22; client/AmethystGlow draws them full-bright).

For the Amethyst Block, the three buds and the cluster: a see-through texture holding only the crystal's lightest facets
(found in vanilla's texture by lightness), in our own three lilacs, as four frames that breathe slowly.
Needs vanilla's block textures (assets/minecraft/textures/block/*amethyst*.png from the 1.21.1 client jar):
python3 scripts/amethyst-glow-textures.py <dir with the vanilla PNGs>
"""
import json
import os
import sys

from PIL import Image

VAN = sys.argv[1]
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul/textures/block')
LILAC = [(150, 108, 226), (190, 146, 244), (232, 206, 255)]  # low, mid and high facets
FRAMES = [0.72, 0.86, 1.0, 0.86]
TICKS = 16  # per frame, blended between
# texture: r + g + b from which a texel glows low, mid, high
CUTS = {'amethyst_block': (470, 520, 600), 'amethyst_cluster': (470, 560, 660), 'large_amethyst_bud': (470, 560, 660),
        'medium_amethyst_bud': (470, 560, 660), 'small_amethyst_bud': (470, 560, 660)}

for name, cuts in CUTS.items():
    src = Image.open(os.path.join(VAN, name + '.png')).convert('RGBA')
    w, h = src.size
    out = Image.new('RGBA', (w, h * len(FRAMES)))
    lit = 0
    for y in range(h):
        for x in range(w):
            r, g, b, a = src.getpixel((x, y))
            step = sum(r + g + b >= c for c in cuts)
            if not a or not step:
                continue
            lit += 1
            for f, k in enumerate(FRAMES):
                out.putpixel((x, y + f * h), tuple(round(c * k) for c in LILAC[step - 1]) + (255,))
    path = os.path.join(OUT, name + '_glow.png')
    out.save(path)
    with open(path + '.mcmeta', 'w') as f:
        json.dump({'animation': {'frametime': TICKS, 'interpolate': True}}, f, indent=2)
        f.write('\n')
    print(name, lit, 'of', w * h, 'texels glow')
