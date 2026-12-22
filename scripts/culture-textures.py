"""Bottled Culture's two item layers: the Bottle of Void Tears' glass, and a grey liquid the game tints; and the Brimming Breathbloom. python3 scripts/culture-textures.py"""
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

# The Brimming Breathbloom: the open bloom with the liquid standing in its petals, tinted like the cauldron's.
import json

MODELS = ITEMS.parent.parent / "models/block"
bloom = json.loads((MODELS / "breathbloom_open.json").read_text())
bloom["credit"] = "End Overhaul (scripts/culture-textures.py, from breathbloom_open)"
bloom["render_type"] = "minecraft:translucent"
bloom["textures"]["liquid"] = "endoverhaul:block/culture_liquid"

# A still, thick liquid, lighter than water so its tint reads in the End's dark.
liquid = Image.new("RGBA", (16, 16), (214, 214, 214, 225))
for x, y, v in [(5, 5, 255), (6, 5, 255), (5, 6, 255), (10, 6, 238), (6, 9, 192), (7, 10, 192), (9, 9, 238), (10, 10, 192), (8, 5, 238), (5, 8, 238),
                (4, 7, 238), (11, 8, 192), (8, 11, 238), (7, 4, 238), (9, 4, 192), (4, 9, 192)]:
    liquid.putpixel((x, y), (v, v, v, 225))
for x in range(16):  # the rim, seen from the side
    liquid.putpixel((x, 0), (236, 236, 236, 225))
    liquid.putpixel((x, 1), (188, 188, 188, 225))
liquid.save(ITEMS.parent / "block/culture_liquid.png")

LEVEL = 11.4  # where the tilted petals' tips stand just clear of it


def face(uv):
    return {"uv": uv, "texture": "#liquid", "tintindex": 0}


def pool(x0, z0, x1, z1, sides=False):
    """The liquid's surface over one stretch; the arms lie on their petals and need no sides."""
    faces = {"up": face([x0, z0, x1, z1])}
    if sides:
        faces |= {d: face([5, 0, 11, 1.4]) for d in ("north", "south", "east", "west")}
    return {"from": [x0, 10 if sides else LEVEL, z0], "to": [x1, LEVEL, z1], "faces": faces, "shade": False}


bloom["elements"] += [pool(5, 5, 11, 11, True), pool(6, 4.6, 10, 5), pool(6, 11, 10, 11.4), pool(4.6, 6, 5, 10), pool(11, 6, 11.4, 10)]
(MODELS / "culture_bloom.json").write_text(json.dumps(bloom, indent=2) + "\n")
