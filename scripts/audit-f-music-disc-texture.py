#!/usr/bin/env python3
"""Audit F: the End music disc "Lattice".

Usage: python3 scripts/audit-f-music-disc-texture.py <vanilla-assets-dir>
  vanilla-assets-dir: an unpacked client resources jar's assets/minecraft (for music_disc_13 to recolour)

Writes item/music_disc_lattice.png: vanilla disc 13 with its grey vinyl tinted a cold void violet and its gold label
turned End-stone pale with a violet centre, the vanilla style kept pixel for pixel.
"""
import os, sys
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'endoverhaul', 'textures', 'item')

# Vanilla disc 13's colours -> ours.
MAP = {
    (33, 33, 33): (30, 22, 40),      # rim
    (64, 64, 64): (58, 44, 78),      # vinyl
    (81, 81, 81): (86, 66, 112),     # grooves catching light
    (38, 38, 38): (40, 30, 54),      # vinyl, lower shade
    (17, 17, 17): (14, 10, 20),      # under rim
    (255, 216, 0): (226, 230, 166),  # label: End stone pale
    (255, 255, 255): (198, 128, 255), # label centre: a violet star
}


def main(van):
    src = Image.open(os.path.join(van, 'textures/item/music_disc_13.png')).convert('RGBA')
    out = Image.new('RGBA', src.size, (0, 0, 0, 0))
    sp, op = src.load(), out.load()
    for y in range(src.height):
        for x in range(src.width):
            r, g, b, a = sp[x, y]
            if a == 0:
                continue
            op[x, y] = (*MAP.get((r, g, b), (r, g, b)), a)
    os.makedirs(OUT, exist_ok=True)
    out.save(os.path.join(OUT, 'music_disc_lattice.png'))


if __name__ == '__main__':
    main(sys.argv[1])
