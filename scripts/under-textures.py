"""Textures for the underground track (plan Dec 21): Tearspout (animated rising tears), Abyss Moss (alive and quiet),
Weeping Stone, the Void Tears cauldron content and the Moth Roost.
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

def roost():
    paper, shade, gold = (226, 214, 236), (190, 172, 206), (232, 223, 174)
    for name, glow in (("moth_roost_side", False), ("moth_roost_side_lit", True)):
        rnd = random.Random(name)
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                c = lerp(paper, shade, rnd.random() * 0.5 + (0.3 if x in (0, 15) else 0))
                if x in (4, 11) or y in (2, 13):
                    c = gold if glow else lerp(shade, (150, 140, 160), 0.5)
                elif glow and 3 < y < 13 and 4 < x < 11:
                    c = lerp(c, (255, 248, 220), 0.5)
                img.putpixel((x, y), c + (255,))
        img.save(OUT + name + ".png")
    img = Image.new("RGBA", (16, 16))
    rnd = random.Random("moth_roost_end")
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            c = (120, 100, 140) if d < 3 else lerp((226, 214, 236), (190, 172, 206), rnd.random() * 0.5)
            if abs(d - 6) < 0.6:
                c = gold
            img.putpixel((x, y), c + (255,))
    img.save(OUT + "moth_roost_end.png")

roost()
