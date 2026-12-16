import math, random, sys
# Atmosphere textures (T4, T22d): the storm's atlas (2x2 soft cloud puffs and its top sheet) and the void-tear star. Usage: python3 -I scripts/atmosphere-textures.py src/main/resources/assets/endoverhaul/textures/environment
from PIL import Image
out = sys.argv[1]
# Cloud puffs: a 2x2 atlas of four soft puffs of different shapes (T22d: they were four near-round lumps, so the storm
# read as a field of round puffs): 0 a lumpy round puff, 1 a flat-bottomed cumulus heap, 2 a long low bank, 3 a
# cauliflower of many small lobes. White, alpha soft at the edges, a little self-shading inside.
S = 64
atlas = Image.new("RGBA", (S * 2, S * 2), (0, 0, 0, 0))
for v in range(4):
    rnd = random.Random(1000 + v)
    if v == 0:
        blobs = [(0.0, 0.05, 0.55)] + [(math.cos(a) * d, math.sin(a) * d * 0.8 - 0.05, 0.28 + rnd.random() * 0.16)
                                       for a, d in ((rnd.random() * math.tau, 0.15 + rnd.random() * 0.25) for _ in range(6))]
    elif v == 1:
        blobs = [(0.0, 0.2, 0.5)] + [(-0.5 + i * 0.25 + (rnd.random() - 0.5) * 0.1, -0.1 - rnd.random() * 0.35 * (1 - abs(-0.5 + i * 0.25) * 1.2),
                                      0.22 + rnd.random() * 0.12) for i in range(5)]
    elif v == 2:
        blobs = [(-0.6 + i * 0.3 + (rnd.random() - 0.5) * 0.1, 0.1 + (rnd.random() - 0.5) * 0.15, 0.25 + rnd.random() * 0.1) for i in range(5)]
    else:
        blobs = [(0.0, 0.05, 0.42)] + [(math.cos(a) * d, math.sin(a) * d * 0.9, 0.19 + rnd.random() * 0.1)
                                       for a, d in ((rnd.random() * math.tau, 0.18 + rnd.random() * 0.28) for _ in range(14))]
    img = Image.new("RGBA", (S, S))
    px = img.load()
    for y in range(S):
        for x in range(S):
            u = (x + 0.5) / S * 2 - 1
            w = (y + 0.5) / S * 2 - 1
            dens = 0.0
            top = 0.0
            for bx, by, br in blobs:
                d2 = ((u - bx) ** 2 + (w - by) ** 2) / (br * br)
                g = math.exp(-d2 * 1.6)
                dens += g
                # lit from above: the upper part of each lump is brighter
                top += g * max(0.0, (by - w) / br + 0.6)
            r = math.hypot(u, w)
            # Soft all the way out: no rim, so heaped puffs read as one body, not a pile of discs.
            edge = max(0.0, min(1.0, (1.0 - r) / 0.5))
            edge = edge * edge * (3 - 2 * edge)
            if v == 1:
                # A flat base: the heap's underside fades out along a level line.
                edge *= max(0.0, min(1.0, (0.45 - w) / 0.2))
            a = (1.0 - math.exp(-dens * 1.1)) ** 1.8 * edge
            lum = 0.78 + 0.22 * max(0.0, min(1.0, top / max(dens, 1e-6) / 1.4))
            c = int(255 * lum)
            px[x, y] = (c, c, c, int(255 * a))
    atlas.paste(img, ((v % 2) * S, (v // 2) * S))
# The deck's top sheet (T22d): a broad flat cloud top seen from above, ragged at its edge and mottled with lumps, so
# overlapping sheets merge into one cloud deck. White; alpha carries the shape, luminance the mottling.
T2 = 128
sheet = Image.new("RGBA", (T2, T2))
sp = sheet.load()
rnd = random.Random(2222)
lobes = [(math.cos(a) * d, math.sin(a) * d, 0.18 + rnd.random() * 0.2) for a, d in ((rnd.random() * math.tau, rnd.random() * 0.55) for _ in range(40))]
bumps = [(rnd.random() * 2 - 1, rnd.random() * 2 - 1, 0.05 + rnd.random() * 0.08) for _ in range(90)]
for y in range(T2):
    for x in range(T2):
        u = (x + 0.5) / T2 * 2 - 1
        w = (y + 0.5) / T2 * 2 - 1
        dens = sum(math.exp(-((u - bx) ** 2 + (w - by) ** 2) / (br * br) * 1.4) for bx, by, br in lobes)
        r = math.hypot(u, w)
        edge = max(0.0, min(1.0, (1.0 - r) / 0.35))
        edge = edge * edge * (3 - 2 * edge)
        a = (1.0 - math.exp(-dens * 1.8)) * edge
        mott = sum(math.exp(-((u - bx) ** 2 + (w - by) ** 2) / (br * br)) for bx, by, br in bumps)
        lum = 0.86 + 0.14 * max(0.0, min(1.0, mott))
        c = int(255 * lum)
        sp[x, y] = (c, c, c, int(255 * a))
# One atlas for the storm (puffs and sheet drawn in one sorted batch): the 2x2 puffs on the left, the sheet on the right.
combined = Image.new("RGBA", (S * 4, S * 2), (0, 0, 0, 0))
combined.paste(atlas, (0, 0))
combined.paste(sheet.resize((S * 2, S * 2), Image.LANCZOS), (S * 2, 0))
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
