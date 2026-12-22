"""Textures for the underground track (plan Dec 21): Tearspout (animated rising tears) and the Moth Roost.
Abyss Moss, Weeping Stone and the Void Tears cauldron content are drawn by block-texture-pass.py.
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

spout()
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
