"""Bottled Culture's two item layers: the Bottle of Void Tears' glass, and a grey liquid the game tints. python3 scripts/culture-textures.py"""
from pathlib import Path
from PIL import Image

ITEMS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul/textures/item"
src = Image.open(ITEMS / "void_tears_bottle.png").convert("RGBA")
glass, liquid = Image.new("RGBA", src.size), Image.new("RGBA", src.size)
# The tears' violets and the grey each becomes; everything else is glass, neck or cork.
TEARS = {(0x46, 0x14, 0x78): 235, (0x36, 0x0F, 0x5C): 205, (0x2E, 0x0D, 0x50): 190, (0x2D, 0x0D, 0x4E): 190, (0x28, 0x0B, 0x45): 180,
         (0x2A, 0x0C, 0x48): 185, (0x1B, 0x07, 0x2E): 150, (0xD6, 0xAA, 0xFF): 255}
# Stopped with chorus pith, not cork, so it never passes for a potion.
CORK = {(0xD4, 0x6D, 0x49): (0xC9, 0xA0, 0xD8, 255), (0xA9, 0x47, 0x25): (0x8A, 0x5E, 0xA0, 255), (0x97, 0x37, 0x16): (0x6A, 0x42, 0x80, 255),
        (0xCC, 0xAF, 0xA5): (0xC4, 0xB4, 0xDC, 255)}
for y in range(src.height):
    for x in range(src.width):
        p = src.getpixel((x, y))
        if not p[3]:
            continue
        v = TEARS.get(p[:3])
        p = CORK.get(p[:3], p)
        if v is None:
            glass.putpixel((x, y), p)
            continue
        if y >= 12:
            v = int(v * 0.62)  # what the culture settles into: thick at the bottom, so it reads as a culture
        liquid.putpixel((x, y), (v, v, v, 255))
glass.save(ITEMS / "bottled_culture.png")
liquid.save(ITEMS / "bottled_culture_liquid.png")
