"""Textures for the underground track (plan Dec 21): Tearspout (animated rising tears) and the Moth Roost.
Abyss Moss, Weeping Stone and the Void Tears cauldron content are drawn by block-texture-pass.py.
Palette: abyss cyan #3FE6D2, pale #C8FFF6, navy #0E2A3A. Run from the repo root."""
import math
import random
from PIL import Image

OUT = "src/main/resources/assets/endoverhaul/textures/block/"

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))

def ramp(stops, v):
    """Colour at v (0..1) along [(at, rgba), ...]."""
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        if v <= b:
            return lerp(ca, cb, max(0.0, (v - a) / (b - a)))
    return stops[-1][1]

def spout():
    """Ribbons of light climbing a dark column, two speeds; and the crown's spray, thinning as it goes up."""
    frames, rnd = 16, random.Random(11)
    # (column, start, length, speed, brightness): speed 1 or 2 pixels a frame closes the loop
    ribbons = [(rnd.randrange(16), rnd.randrange(16), rnd.randint(5, 11), rnd.choice((1, 1, 2)), rnd.uniform(0.45, 1.0)) for _ in range(13)]
    under = [0.18 + 0.16 * math.sin(x * math.pi / 4 + 1) for x in range(16)]
    stops = [(0.0, (12, 44, 62, 150)), (0.35, (22, 116, 126, 185)), (0.7, (63, 230, 210, 225)), (1.0, (214, 255, 248, 245))]
    img = Image.new("RGBA", (16, 16 * frames))
    for f in range(frames):
        v = [[max(0.0, under[x]) for x in range(16)] for _ in range(16)]
        for sx, sy, ln, speed, b in ribbons:
            for k in range(ln):  # k 0: the bright head, going up; the tail fades behind it and has soft sides
                y, fade = (sy - f * speed + k) % 16, b * (1 - k / ln)
                v[y][sx] = max(v[y][sx], fade)
                for side in (-1, 1):
                    v[y][(sx + side) % 16] = max(v[y][(sx + side) % 16], fade * 0.55 if k > 1 else 0)
        for y in range(16):
            for x in range(16):
                img.putpixel((x, f * 16 + y), ramp(stops, v[y][x]))
    img.save(OUT + "tearspout.png")
    spray = Image.new("RGBA", (16, 16 * frames), (0, 0, 0, 0))
    jets = [(rnd.randrange(16), rnd.randrange(16), rnd.randint(2, 5), rnd.choice((1, 1, 2))) for _ in range(22)]
    for f in range(frames):
        for sx, sy, ln, speed in jets:
            for k in range(ln):
                y = (sy - f * speed + k) % 16
                if y < 2 + 5 * abs(math.sin(sx * 1.7)):  # a ragged top
                    continue
                spray.putpixel((sx, f * 16 + y), lerp((214, 255, 248, 235), (63, 230, 210, 170), k / ln))
        for x in range(16):  # foam where it leaves the column
            for y in range(16 - 2 - (x * 5 + f // 4) % 3, 16):
                spray.putpixel((x, f * 16 + y), (200, 255, 246, 220))
    spray.save(OUT + "tearspout_spray.png")
    # the crown seen from above: boiling foam, every pixel on its own slow beat (whole turns, so it loops)
    foam, beat = Image.new("RGBA", (16, 16 * frames)), [[(rnd.random(), rnd.choice((1, 2))) for _ in range(16)] for _ in range(16)]
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                near = [beat[(y + dy) % 16][(x + dx) % 16] for dx, dy in ((0, 0), (0, 0), (1, 0), (0, 1), (1, 1))]
                v = sum(0.5 + 0.5 * math.sin(2 * math.pi * (p + n * f / frames)) for p, n in near) / len(near)
                foam.putpixel((x, f * 16 + y), ramp([(0.0, (24, 120, 130, 215)), (0.45, (70, 226, 208, 235)), (0.75, (214, 255, 248, 250))], v))
    foam.save(OUT + "tearspout_foam.png")
    for name in ("tearspout", "tearspout_spray", "tearspout_foam"):
        with open(OUT + name + ".png.mcmeta", "w") as fh:
            fh.write('{"animation":{"frametime":2,"interpolate":true}}\n')

spout()
# the Moth Roost is drawn by block-texture-pass.py
