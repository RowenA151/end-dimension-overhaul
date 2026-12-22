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

CHIME_FLECK = 468  # r + g + b from which a texel of the Chime Crawler's plates glows: about one in twenty

def chime_crawler():
    """The Chime Crawler: the Seam Crawler's skin re-tinted lilac and calcite, its glow slits pale and the lightest
    flecks of its amethyst plates lit softly (Rowen 2026-12-22)."""
    ent = "src/main/resources/assets/endoverhaul/textures/entity/"
    src = Image.open(ent + "seam_crawler.png").convert("RGBA")
    out = Image.new("RGBA", src.size)
    for y in range(src.size[1]):
        for x in range(src.size[0]):
            r, g, b, a = src.getpixel((x, y))
            v = (r + g + b) / 765
            c = lerp((96, 70, 140), (226, 214, 240), v)
            out.putpixel((x, y), c + (a,))
    out.save(ent + "chime_crawler.png")
    glow = Image.open(ent + "seam_crawler_glowmask.png").convert("RGBA")
    g2 = Image.new("RGBA", glow.size)
    for y in range(glow.size[1]):
        for x in range(glow.size[0]):
            r, g, b, a = glow.getpixel((x, y))
            p = out.getpixel((x, y))
            fleck = (178, 140, 232, 255) if p[3] and sum(p[:3]) >= CHIME_FLECK else (0, 0, 0, 0)
            g2.putpixel((x, y), (200, 255, 246, a) if a else fleck)
    g2.save(ent + "chime_crawler_glowmask.png")

def chime_nest():
    rnd = random.Random("chime_nest")
    for name, egg in (("chime_nest", False), ("chime_nest_egg", True)):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                c = lerp((226, 222, 214), (200, 196, 190), rnd.random())
                if (x * 3 + y * 5) % 7 == 0:
                    c = (244, 242, 236)
                img.putpixel((x, y), c + (255,))
        eggs = [(4, 5), (10, 4), (7, 10)] + ([(11, 11)] if egg else [])
        for ex, ey in eggs:
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if abs(dx) + abs(dy) < 2:
                        img.putpixel((ex + dx, ey + dy), (184, 150, 220, 255) if (dx, dy) != (0, 0) else (214, 190, 240, 255))
        img.save(OUT + name + ".png")

chime_crawler()
chime_nest()

def breathing_slate():
    """Void Slate with cyan cracks (Deep Breach): the side and the top, cracks brighter at the top where the draft leaves."""
    rnd = random.Random("breathing_slate")
    for src, name in (("void_slate", "breathing_slate"), ("void_slate_top", "breathing_slate_top")):
        img = Image.open(OUT + src + ".png").convert("RGBA")
        x, y = rnd.randrange(16), 15 if src == "void_slate" else rnd.randrange(16)
        for _ in range(3):
            x, y = rnd.randrange(16), rnd.randrange(16)
            for k in range(rnd.randint(6, 11)):
                t = k / 10
                img.putpixel((x, y), lerp((63, 230, 210), (200, 255, 246), t) + (255,))
                x = max(0, min(15, x + rnd.choice((-1, 0, 1))))
                y = max(0, min(15, y + rnd.choice((-1, -1, 0, 1))))
        img.save(OUT + name + ".png")

breathing_slate()

def heartvein():
    """Heartvein (Heart Hollow): plum bark with violet-magenta vessels (never red); spent: grey and dark. Side and end."""
    for spent in (False, True):
        rnd = random.Random("heartvein")
        bark = ((60, 60, 66), (84, 84, 90)) if spent else ((43, 29, 63), (66, 40, 92))
        vessel = ((120, 118, 126), (150, 148, 156)) if spent else ((176, 70, 214), (232, 150, 246))
        suf = "_spent" if spent else ""
        side = Image.new("RGBA", (16, 16))
        lanes = [rnd.randrange(16) for _ in range(4)]
        for y in range(16):
            for x in range(16):
                c = lerp(bark[0], bark[1], rnd.random() * 0.8)
                for i, lx in enumerate(lanes):
                    if x == (lx + (y // 5 + i) % 2) % 16:
                        c = lerp(vessel[0], vessel[1], 0.5 + 0.5 * ((y + i * 3) % 6) / 6)
                side.putpixel((x, y), c + (255,))
        side.save(OUT + "heartvein" + suf + ".png")
        top = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                c = lerp(bark[0], bark[1], rnd.random() * 0.6)
                if 2.5 < d < 3.6 or 5.2 < d < 6.0:
                    c = lerp(vessel[0], vessel[1], rnd.random())
                if d < 1.5:
                    c = vessel[1]
                if d > 7.2:
                    c = bark[0]
                top.putpixel((x, y), c + (255,))
        top.save(OUT + "heartvein" + suf + "_top.png")

heartvein()
