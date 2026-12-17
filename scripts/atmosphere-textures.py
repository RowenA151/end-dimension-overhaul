import math, random, sys
# Atmosphere textures (T4, T22d, 2026-12-17 chips): the storm's atlas (2x2 soft square cloud chips and a flat sheet chip) and the void-tear star. Usage: python3 -I scripts/atmosphere-textures.py src/main/resources/assets/endoverhaul/textures/environment
from PIL import Image
out = sys.argv[1]
# Cloud chips (2026-12-17, Rowen: layered blocky clouds, not smooth round puffs): the storm is built of many soft,
# see-through boxes, and each face of a box is one of these sprites. A 2x2 atlas of four squares, each a little
# different in how soft its edge is and how round its corners, white and a shade lighter at the top, with a faint
# mottle. The square's half-width is 1/1.04 of the sprite's, so a box's edges are crisp with a thin soft rim (Better Clouds-style fuzz).
S = 64
FILL = 1.0 / 1.04
def chip(size, fuzz, corner, seed):
    rnd = random.Random(seed)
    bumps = [(rnd.random() * 2 - 1, rnd.random() * 2 - 1, 0.12 + rnd.random() * 0.2) for _ in range(12)]
    img = Image.new("RGBA", (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            u = (x + 0.5) / size * 2 - 1
            w = (y + 0.5) / size * 2 - 1
            # a rounded square: a superellipse, the lower the power the rounder the corners
            d = (abs(u) ** corner + abs(w) ** corner) ** (1.0 / corner) / FILL
            t = max(0.0, min(1.0, (1.0 + fuzz - d) / (2 * fuzz)))
            a = t * t * (3 - 2 * t)
            mott = sum(math.exp(-((u - bx) ** 2 + (w - by) ** 2) / (br * br)) for bx, by, br in bumps)
            lum = 0.89 + 0.08 * (1 - (w + 1) / 2) + 0.02 * max(-1.0, min(1.0, mott - 0.6))
            c = int(255 * max(0.0, min(1.0, lum)))
            px[x, y] = (c, c, c, int(255 * a))
    return img
atlas = Image.new("RGBA", (S * 2, S * 2), (0, 0, 0, 0))
for v, (fuzz, corner) in enumerate(((0.035, 30.0), (0.045, 24.0), (0.05, 20.0), (0.04, 28.0))):
    atlas.paste(chip(S, fuzz, corner, 1000 + v), ((v % 2) * S, (v // 2) * S))
# The deck's top sheet is drawn as flat chips lying level: one larger soft square.
sheet = chip(128, 0.14, 6.0, 2222)
# One atlas for the storm (puffs and sheet drawn in one sorted batch): the 2x2 puffs on the left, the sheet on the right.
combined = Image.new("RGBA", (S * 4, S * 2), (0, 0, 0, 0))
combined.paste(atlas, (0, 0))
combined.paste(sheet, (S * 2, 0))
combined.save(out + "/storm_puff.png")
# A star: a soft round core with a faint four-point glint.
T = 16
star = Image.new("RGBA", (T, T))
p = star.load()
for y in range(T):
    for x in range(T):
        u = (x + 0.5) / T * 2 - 1
        w = (y + 0.5) / T * 2 - 1
        r = math.hypot(u, w)
        core = math.exp(-(r * r) * 9.0)
        glint = math.exp(-abs(u) * 10) * math.exp(-abs(w) * 2.4) + math.exp(-abs(w) * 10) * math.exp(-abs(u) * 2.4)
        a = max(0.0, min(1.0, core + 0.35 * glint))
        p[x, y] = (255, 255, 255, int(255 * a))
star.save(out + "/void_star.png")
# Smooth sampling: both are stretched over many blocks, so nearest-texel sampling would show steps.
for name in ("storm_puff", "void_star"):
    with open(out + "/" + name + ".png.mcmeta", "w") as f:
        f.write('{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n')
