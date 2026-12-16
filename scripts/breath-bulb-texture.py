#!/usr/bin/env python3
"""Draws the Breath Bulb item texture (a Breath Grazer's popped orb): run from the repo root."""
from PIL import Image

# One character a pixel: . clear, o outline, d deep, m mid, l light, h highlight, t tether, T tether light.
ROWS = [
    "................",
    ".......tT.......",
    "......tT........",
    "......tt........",
    ".....oooo.......",
    "...oommmmoo.....",
    "..omlllmmmdo....",
    "..omlhhlmmddo...",
    ".omlhhlmmmmddo..",
    ".omllllmmmmddo..",
    ".ommlmmmmmdddo..",
    ".ommmmmmmddddo..",
    "..odmmmmdddddo..",
    "..oddmddddddo...",
    "...oodddddoo....",
    ".....ooooo......",
]
COLOURS = {
    ".": (0, 0, 0, 0),
    "o": (0x2A, 0x1E, 0x3A, 255),
    "d": (0x6B, 0x3F, 0xA0, 255),
    "m": (0xA8, 0x5C, 0xDC, 255),
    "l": (0xC7, 0x7D, 0xFF, 255),
    "h": (0xF0, 0xC8, 0xFF, 255),
    "t": (0x3A, 0x2A, 0x50, 255),
    "T": (0x5A, 0x44, 0x78, 255),
}

img = Image.new("RGBA", (16, 16))
for y, row in enumerate(ROWS):
    assert len(row) == 16, (y, row)
    for x, c in enumerate(row):
        img.putpixel((x, y), COLOURS[c])
img.save("src/main/resources/assets/endoverhaul/textures/item/breath_bulb.png")
