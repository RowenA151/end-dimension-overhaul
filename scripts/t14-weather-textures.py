"""T14: the weather particles (soft glowing dots): ember_mote (pale star-gold; amber/rose until the Dec 21 polish, which read as peach stars) and swarm_mote (cool cyan-violet)."""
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
dot((255, 251, 232), (0xE8, 0xDF, 0xAE)).save(os.path.join(OUT, "ember_mote.png"))
dot((235, 255, 255), (130, 150, 255)).save(os.path.join(OUT, "swarm_mote.png"))
