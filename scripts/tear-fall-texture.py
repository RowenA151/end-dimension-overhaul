#!/usr/bin/env python3
"""Falling Void Tears (the Weep and the cascades of a Weeping Grotto): bright cyan strands running down, over darker tears.

Writes textures/block/void_tears_fall.png (32 x 32 a frame, the 16-pixel pattern twice each way, as the game reads a
fluid's running texture) and its .mcmeta. Colours are the abyss cyan of docs/THEME.md.
"""
import json
import random
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul/textures/block"
FRAMES = 16
BODY = [(28, 128, 132), (36, 156, 152), (46, 184, 174)]
STRAND = [(63, 230, 210), (134, 244, 228), (214, 255, 246)]


def main():
    r = random.Random(21)
    base = [[BODY[min(2, int(r.random() * 1.2) + (x % 5 == 1))] for x in range(16)] for _ in range(16)]
    # strands: column, where it starts, length, brightness; each falls a pixel a frame, so 16 frames come round
    strands = [(x, r.randrange(16), r.randint(4, 10), r.choice((0, 0, 1))) for x in (0, 2, 3, 5, 7, 8, 10, 12, 13, 15)]
    sheet = Image.new("RGBA", (32, 32 * FRAMES))
    for f in range(FRAMES):
        px = {(x, y): base[(y - f) % 16][x] + (212,) for x in range(16) for y in range(16)}
        for x, y0, length, tone in strands:
            for k in range(length):  # k 0: the drop at its foot, brightest
                shade = min(2, tone + (2 if k == 0 else 1 if k < 3 else 0))
                if k > length - 3 and tone == 0:
                    continue
                px[x, (y0 + f - k) % 16] = STRAND[shade] + (236,)
        for (x, y), c in px.items():
            for i in (0, 16):
                for j in (0, 16):
                    sheet.putpixel((x + i, y + j + 32 * f), c)
    sheet.save(OUT / "void_tears_fall.png")
    (OUT / "void_tears_fall.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 2}}, indent=2) + "\n")


if __name__ == "__main__":
    main()
