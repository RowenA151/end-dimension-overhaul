"""T14: the weather particles ember_mote (gold sparks with a short trail; round pale dots until Dec 24, which read as snow) and swarm_mote (a soft cool cyan-violet dot)."""
import math
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/endoverhaul/textures/particle")


def dot(core, rim, size=8):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2)
            if d > 1:
                continue
            a = max(0.0, 1 - d) ** 1.4
            t = min(1.0, d * 1.6)
            col = tuple(int(core[i] * (1 - t) + rim[i] * t) for i in range(3))
            img.putpixel((x, y), col + (int(255 * min(1.0, a * 1.6)),))
    return img


os.makedirs(OUT, exist_ok=True)
dot((255, 251, 232), (0xE8, 0xDF, 0xAE)).save(os.path.join(OUT, "star_mote.png"))

# Embers: a bright head and the trail it falls out of, a few hard pixels each (# head, + near, - far, . faint).
EMBER = {"#": (255, 250, 214, 255), "+": (246, 220, 128, 235), "-": (222, 184, 78, 170), ".": (196, 152, 58, 90)}
SPARKS = [["  . ", "  - ", " +- ", " #+ "], [" .  ", " -  ", "  + ", " +# "], ["    ", " -. ", " #+ ", "    "]]
for n, rows in enumerate(SPARKS):
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != " ":
                img.putpixel((x + 2, y + 2), EMBER[c])
    img.save(os.path.join(OUT, f"ember_mote_{n}.png"))
dot((235, 255, 255), (130, 150, 255)).save(os.path.join(OUT, "swarm_mote.png"))


def streak(rows, size=8):
    """A streak along x, soft at its tail (left) and bright at its head: `rows` gives each middle row's colour and strength."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    top = (size - len(rows)) // 2
    for i, (col, strength) in enumerate(rows):
        for x in range(size):
            img.putpixel((x, top + i), col + (int(255 * strength * min(1.0, 0.15 + x / (size - 2))),))
    return img


# The Dragon Storm on the ground: wind-blown dust (white: the ground's own colour is laid over it) and a strike's sparks.
WHITE, CORE, RIM = (255, 255, 255), (246, 238, 255), (178, 120, 255)
streak([(WHITE, 0.35), (WHITE, 0.8), (WHITE, 0.8), (WHITE, 0.35)]).save(os.path.join(OUT, "storm_dust.png"))
streak([(RIM, 0.4), (RIM, 0.9), (CORE, 1.0), (CORE, 1.0), (RIM, 0.9), (RIM, 0.4)]).save(os.path.join(OUT, "storm_spark.png"))

# The land's life changing (life/LifeCatchup): a torn flake of ash where a block dies, a violet mote (Breath Moss's colour) where it wakes.
flake = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
for y, row in enumerate(["........", "..ab....", ".abbc...", ".bbbca..", "..cbbb..", "...abca.", "....c...", "........"]):
    for x, k in enumerate(row):
        if k != ".":
            flake.putpixel((x, y), {"a": (232, 228, 238), "b": (200, 194, 210), "c": (150, 143, 164)}[k] + (255,))
flake.save(os.path.join(OUT, "life_ash.png"))
dot((255, 250, 255), (176, 112, 255)).save(os.path.join(OUT, "life_mote.png"))
