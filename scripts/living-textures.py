#!/usr/bin/env python3
"""The growing biomes' moving textures (2026-12-22, Rowen: "alive").

Sway: Void Tendrils and Driftvine drift the way vanilla kelp does, as animated textures: each row of pixels slides
sideways on a slow wave that runs down the strand and joins from block to block. Frame 0 is the still art, so the script
can run again on its own output. Writes the tendril pods' glow (drawn full bright over the strand) and still copies for
the items' icons too.
Usage: python3 scripts/living-textures.py
"""
import json, math, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/endoverhaul')
BLOCK, ITEM = os.path.join(ROOT, 'textures/block'), os.path.join(ROOT, 'textures/item')
FRAMES, TICKS, SWAY = 16, 5, 1.05  # frames in a sway, ticks a frame, half the widest slide in pixels


def still(name):
    return Image.open(os.path.join(BLOCK, name + '.png')).convert('RGBA').crop((0, 0, 16, 16))


def swaying(art):
    """Every frame under the last. A row's slide goes by whole pixels, so the art stays crisp."""
    out = Image.new('RGBA', (16, 16 * FRAMES))
    for f in range(FRAMES):
        for y in range(16):
            a = 2 * math.pi * y / 16
            dx = round(SWAY * (math.sin(a - 2 * math.pi * f / FRAMES) - math.sin(a)))
            out.paste(art.crop((0, y, 16, y + 1)), (dx, 16 * f + y))
    return out


def save(name, art):
    swaying(art).save(os.path.join(BLOCK, name + '.png'))
    with open(os.path.join(BLOCK, name + '.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': TICKS}}, f)
        f.write('\n')


def glow(art):
    """Only the pods' own pale pixels: what stays bright in the dark."""
    out = Image.new('RGBA', (16, 16))
    for x in range(16):
        for y in range(16):
            p = art.getpixel((x, y))
            if p[3] and min(p[:3]) > 120:
                out.putpixel((x, y), p)
    return out


if __name__ == '__main__':
    os.makedirs(ITEM, exist_ok=True)
    art = {n: still(n) for n in ('void_tendril', 'void_tendril_pods', 'driftvine', 'driftvine_berries', 'driftvine_berries_glow', 'driftvine_tip')}
    art['void_tendril_pods_glow'] = glow(art['void_tendril_pods'])
    art['void_tendril'].save(os.path.join(ITEM, 'void_tendril.png'))
    for n, a in art.items():
        save(n, a)
    print('wrote', ', '.join(art))
