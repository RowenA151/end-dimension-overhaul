"""Textures for the underground track (plan Dec 21): Tearspout (animated rising tears), Abyss Moss (alive and quiet),
Weeping Stone and the Void Tears cauldron content.
Palette: abyss cyan #3FE6D2, pale #C8FFF6, navy #0E2A3A. Run from the repo root."""
import random
from PIL import Image

OUT = "src/main/resources/assets/endoverhaul/textures/block/"

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))

def spout():
    frames = 16
    img = Image.new("RGBA", (16, 16 * frames))
    rnd = random.Random(7)
    streaks = [(rnd.randrange(16), rnd.randrange(16), rnd.randint(3, 7)) for _ in range(14)]
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                t = 0.5 + 0.5 * ((x * 7 + y * 3) % 5) / 5
                img.putpixel((x, f * 16 + y), lerp((14, 42, 58, 150), (31, 122, 128, 170), t))
        for sx, sy, ln in streaks:
            for k in range(ln):
                yy = (sy - f - k) % 16
                c = lerp((200, 255, 246, 220), (63, 230, 210, 190), k / ln)
                img.putpixel((sx, f * 16 + yy), c)
    img.save(OUT + "tearspout.png")
    with open(OUT + "tearspout.png.mcmeta", "w") as fh:
        fh.write('{"animation":{"frametime":2,"interpolate":true}}\n')

def moss(name, base, hi, glow, share):
    rnd = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            r = rnd.random()
            c = lerp(base, hi, rnd.random() * 0.6)
            if r < share:
                c = glow
            img.putpixel((x, y), c + (255,))
    img.save(OUT + name + ".png")

spout()
moss("abyss_moss", (16, 56, 66), (24, 92, 96), (63, 230, 210), 0.12)
moss("abyss_moss_quiet", (28, 48, 54), (44, 70, 74), (70, 120, 116), 0.08)

def weeping_stone():
    rnd = random.Random("weeping_stone")
    img = Image.new("RGBA", (16, 16))
    streaks = {rnd.randrange(16): (rnd.randrange(4), rnd.randint(5, 12)) for _ in range(4)}
    for y in range(16):
        for x in range(16):
            c = lerp((206, 208, 160), (232, 223, 174), rnd.random() * 0.7)
            if rnd.random() < 0.08:
                c = (176, 182, 140)
            if x in streaks:
                y0, ln = streaks[x]
                if y0 <= y < y0 + ln:
                    c = lerp((63, 230, 210), (200, 255, 246), (y - y0) / ln)
            img.putpixel((x, y), c + (255,))
    img.save(OUT + "weeping_stone.png")

def tears_content():
    rnd = random.Random("void_tears_content")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = lerp((31, 122, 128), (63, 230, 210), rnd.random() * 0.5)
            img.putpixel((x, y), c + (230,))
    img.save(OUT + "void_tears_content.png")

weeping_stone()
tears_content()
