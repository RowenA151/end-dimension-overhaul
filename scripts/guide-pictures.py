#!/usr/bin/env python3
"""Makes the guide book's pictures (textures/gui/guide/<name>.png, 330x150: drawn at 110x50 on a page).

  python3 scripts/guide-pictures.py                  the drawn diagrams only
  python3 scripts/guide-pictures.py DIR [DIR ...]    also the photos in PHOTOS below, cropped from the screenshots
                                                     under those folders (the first folder that has the file is used)

A page shows one with "picture": "<name>" in assets/endoverhaul/guide/guide.json. Palette: docs/THEME.md."""
import math, os, random, sys
from PIL import Image, ImageDraw, ImageEnhance

OUT = 'src/main/resources/assets/endoverhaul/textures/gui/guide/'
W, H, S = 110, 50, 3
CYAN, PALE, NAVY, GOLD = (0x3F, 0xE6, 0xD2), (0xC8, 0xFF, 0xF6), (0x0E, 0x2A, 0x3A), (0xE8, 0xDF, 0xAE)
STONE, STONE_D, SLATE, VIOLET, OBSIDIAN = (222, 226, 164), (176, 180, 122), (52, 46, 70), (132, 84, 184), (34, 24, 52)

# name: (file, centre x, centre y, width; all as fractions of the shot, light)
PHOTOS = {
    'starfall': ('starfall-2026-12-22/fall-2.png', 0.60, 0.33, 0.72, 1.3),
    'getting_there': ('fight/02-arrival-which-gate.png', 0.50, 0.62, 0.95, 1.15),
    'cities': ('extra/07-end-city-wide.png', 0.62, 0.48, 0.80, 1.35),
    'guarded_vault': ('extra/09-end-city-guarded-vault.png', 0.52, 0.50, 0.70, 1.2),
    'void_altar': ('extra/10-end-city-void-altar.png', 0.50, 0.55, 0.62, 1.25),
    'threshold_keeper': ('fight/28-keeper-risen.png', 0.50, 0.66, 0.60, 1.2),
    'swingline': ('fight/31-swingline-hanging.png', 0.50, 0.55, 0.62, 1.0),
    'first_sight': ('fight/29-first-sight-gate-lines.png', 0.52, 0.42, 0.95, 1.2),
    'the_first': ('fight/36-mobs-first-roles.png', 0.525, 0.50, 0.62, 1.05),
    'dungeons': ('dungeons/02-chime-warren-run.png', 0.50, 0.52, 0.95, 1.4),
    'dungeon_themes': ('dungeons/05-lantern-crypt-run.png', 0.50, 0.55, 0.95, 1.2),
    'drowned_reliquary': ('reliquary-hallhigh.png', 0.50, 0.42, 0.95, 1.35),
    'elder_aerie': ('hanging-ribcage-outside.png', 0.52, 0.50, 0.85, 1.45),
    'strayed_halls': ('crystal-doorway.png', 0.47, 0.46, 0.72, 1.2),
    'starward_observatory': ('observatory-outside.png', 0.47, 0.52, 0.72, 1.45),
    'sky_ruins': ('sky/slipped-mooring.png', 0.64, 0.42, 0.72, 1.3),
    'domains': ('surface/26-revived-fen-from-above.png', 0.50, 0.45, 1.00, 1.2),
    'the_dragon': ('shots/sovereign-hovering.png', 0.50, 0.325, 0.42, 1.5),
    'crystal_towers': ('after/ctower-caged-ladder-foot.png', 0.55, 0.62, 0.78, 1.45),
    'biomes': ('surface/06-duskcap-forest.png', 0.55, 0.50, 0.95, 1.2),
    'elder_duskcap': ('surface/06-duskcap-forest.png', 0.68, 0.32, 0.62, 1.25),
    'waymark_arches': ('cathedral/arch.png', 0.52, 0.42, 0.80, 1.0),
    'crystal_cathedral': ('cathedral/door.png', 0.50, 0.55, 0.85, 1.25),
    'kelp_bell': ('surface/09-void-kelp-from-the-side.png', 0.35, 0.60, 0.80, 1.6),
    'waypost': ('waypost/lit-upper.png', 0.52, 0.40, 0.72, 1.3),
    'inverted_shelf': ('tour-3-crystals-upfall-far.png', 0.48, 0.36, 0.95, 1.35),  # scripts/tour.sh crystals
    'upfall_chandelier': ('tour-4-crystals-upfall-near.png', 0.45, 0.47, 0.85, 1.12),
    'upfall_cluster': ('tour-3-crystals-upfall-far.png', 0.28, 0.17, 0.42, 1.45),
    'deep_layer': ('deep/03-on-top-of-a-shoal.png', 0.50, 0.58, 0.95, 1.9),
    'hushed_shoals': ('deep/hush-top.png', 0.45, 0.62, 0.90, 1.6),
    'bone_shoals': ('bones/ribs.png', 0.5, 0.5, 0.98, 1.12),
    'hanging_waters': ('deep/waters-lake.png', 0.52, 0.58, 0.95, 1.5),
    'weeping_grotto': ('caves/12-weeping-grotto.png', 0.45, 0.60, 0.90, 1.4),
    'lantern_hollow': ('caves/03-lantern-hollow-wide.png', 0.50, 0.58, 0.90, 1.25),
    'crystal_hollow': ('caves/11-crystal-hollow.png', 0.50, 0.52, 0.90, 1.15),
    'deep_breach': ('caves/13-deep-breach-mouth.png', 0.50, 0.52, 0.80, 1.35),
    'heart_hollow': ('caves/06-heart-hollow-wide.png', 0.48, 0.55, 0.90, 1.2),
    'pulse_pod': ('caves/07-pulse-pods.png', 0.48, 0.55, 0.62, 1.35),
    'elder_perch': ('sky/01-high-roost-and-elder-perch.png', 0.44, 0.50, 0.85, 1.4),
    'sky_layer': ('shots/g2-sky-roost-all.png', 0.62, 0.55, 0.85, 1.5),
    'fixed_star': ('sky/07-the-fixed-star.png', 0.50, 0.40, 0.90, 1.2),
    'the_moult': ('moult/skyx-moult.png', 0.52, 0.45, 0.80, 1.45),
    'chain_anchor': ('shots/gal-extra-atk-spiral-breath-2.png', 0.45, 0.30, 0.60, 1.2),
}


def photo(name, dirs):
    f, cx, cy, frac, light = PHOTOS[name]
    src = next((os.path.join(d, f) for d in dirs if os.path.exists(os.path.join(d, f))), None)
    if src is None:
        print('no', f)
        return
    im = Image.open(src).convert('RGB')
    w = int(im.width * frac)
    h = w * H // W
    x, y = min(max(0, int(im.width * cx - w / 2)), im.width - w), min(max(0, int(im.height * cy - h / 2)), im.height - h)
    im = im.crop((x, y, x + w, y + h)).resize((W * S, H * S), Image.LANCZOS)
    im = ImageEnhance.Contrast(ImageEnhance.Brightness(im).enhance(light)).enhance(1.08)
    save(name, im)


def save(name, im):
    os.makedirs(OUT, exist_ok=True)
    im.convert('RGB').quantize(128, dither=Image.Dither.NONE).save(OUT + name + '.png', optimize=True)


# --- drawn diagrams, one drawn pixel to a page pixel ---------------------------------------------------------------

def canvas(top=(6, 22, 34), low=(20, 62, 74)):
    im = Image.new('RGB', (W, H))
    for y in range(H):
        for x in range(W):
            im.putpixel((x, y), tuple(int(a + (b - a) * y / H) for a, b in zip(top, low)))
    return im, ImageDraw.Draw(im)


def island(d, x, y, w, h, top=STONE, core=SLATE):
    for i in range(h):
        k = 1 - (i / h) ** 1.4
        half = max(1, int(w / 2 * k))
        c = top if i < 2 else STONE_D if i < max(3, h // 2) else core
        d.line([(x - half, y + i), (x + half, y + i)], fill=c)


def stars(d, r, n, y1):
    for _ in range(n):
        d.point((r.randrange(W), r.randrange(y1)), fill=r.choice([PALE, (120, 170, 176), GOLD]))


def arrow(d, x0, x1, y, c):
    d.line([(x0, y), (x1, y)], fill=c)
    s = 1 if x1 > x0 else -1
    for i in (1, 2):
        d.line([(x1 - i * s, y - i), (x1 - i * s, y + i)], fill=c)


def up(d, x, y):
    """An up arrow, its tip at (x, y)."""
    d.line([(x, y), (x, y + 5)], fill=PALE)
    for i in (1, 2):
        d.point([(x - i, y + i), (x + i, y + i)], fill=PALE)


def figure(d, x, y, c):
    d.rectangle([x - 1, y - 9, x + 1, y - 7], fill=c)
    d.rectangle([x - 2, y - 6, x + 2, y - 3], fill=c)
    d.rectangle([x - 1, y - 2, x - 1, y], fill=c)
    d.rectangle([x + 1, y - 2, x + 1, y], fill=c)


def marks():
    """The fight's one colour rule: cyan hurts, pale is safe, gold is a chain."""
    im, d = canvas()
    d.rectangle([0, 38, W, H], fill=STONE)
    d.rectangle([0, 38, W, 38], fill=(238, 242, 190))
    d.ellipse([4, 39, 34, 47], fill=(24, 130, 132), outline=NAVY)  # a strike on its ring
    d.ellipse([5, 40, 33, 46], outline=CYAN)
    d.polygon([(21, 2), (13, 22), (18, 22), (14, 42), (26, 17), (20, 17), (26, 2)], fill=CYAN, outline=PALE)
    d.ellipse([41, 39, 69, 47], fill=(196, 204, 150), outline=(90, 104, 96))  # the safe ring
    d.ellipse([42, 40, 68, 46], outline=(250, 255, 252))
    figure(d, 55, 43, (62, 44, 92))
    d.rectangle([96, 14, 106, 37], fill=OBSIDIAN)  # a tower's chain, to a flier
    d.rectangle([95, 12, 107, 14], fill=(70, 50, 104))
    for i in range(6):
        x, y = 94 - i * 4, 14 + i * 2
        d.rectangle([x - 2, y - 1, x + 1, y + 1], outline=GOLD if i % 2 else (206, 190, 120))
    figure(d, 74, 34, (62, 44, 92))
    d.line([(68, 25), (72, 29)], fill=(150, 110, 200))
    d.line([(80, 25), (76, 29)], fill=(150, 110, 200))
    out(im, 'marks')


def layers():
    """Welcome: the world from the sky layer down to the sea."""
    im, d = canvas((4, 12, 26), (10, 50, 62))
    r = random.Random(3)
    stars(d, r, 26, 10)
    for x, w in ((22, 12), (62, 8), (92, 14)):
        island(d, x, 5 + x % 3, w, 5, STONE, OBSIDIAN)
    for x in range(W):  # the Starveil
        d.point((x, 13 + (1 if math.sin(x * 0.3) > 0 else 0)), fill=(120, 176, 178))
        d.point((x, 14 + (1 if math.sin(x * 0.3) > 0 else 0)), fill=(70, 120, 128))
    island(d, 55, 24, 34, 11)
    for x in (45, 50, 60, 65):
        d.rectangle([x, 19, x + 1, 23], fill=OBSIDIAN)
        d.point((x, 18), fill=CYAN)
    d.rectangle([54, 22, 56, 23], fill=OBSIDIAN)
    for x, w, y in ((15, 14, 25), (32, 8, 27), (82, 10, 26), (98, 16, 24)):
        island(d, x, y, w, 6)
    for x, w in ((26, 18), (70, 14), (96, 10)):  # the deep layer
        island(d, x, 38, w, 5, (40, 120, 112), (30, 30, 46))
    for x in range(W):  # the sea
        d.line([(x, 46), (x, H - 1)], fill=(16, 96, 104) if (x // 3) % 5 else (40, 170, 164))
        d.point((x, 46), fill=CYAN if x % 7 < 4 else (24, 130, 132))
    out(im, 'layers')


def gate(d, x, y):
    d.rectangle([x - 5, y - 10, x + 5, y], fill=OBSIDIAN, outline=VIOLET)
    d.rectangle([x - 3, y - 8, x + 3, y - 2], fill=(20, 100, 110))
    d.rectangle([x - 1, y - 6, x + 1, y - 4], fill=PALE)


def gates():
    """Rift Gates: two halves, one pair, a pearl through."""
    im, d = canvas()
    stars(d, random.Random(5), 22, 20)
    island(d, 20, 32, 32, 12)
    island(d, 90, 32, 32, 12)
    gate(d, 20, 31)
    gate(d, 90, 31)
    for x in range(29, 82, 4):
        y = 25 - int(9 * math.sin((x - 29) / 52 * math.pi))
        d.rectangle([x, y, x + 1, y + 1], fill=CYAN)
    d.ellipse([52, 13, 57, 18], fill=(24, 120, 112), outline=PALE)
    out(im, 'gates')


def well_road():
    """Far travel: two First wells and the Lattice between them, under a star."""
    im, d = canvas((4, 12, 26), (8, 30, 44))
    stars(d, random.Random(9), 24, 18)
    for x in (18, 92):
        island(d, x, 24, 30, 10)
        d.rectangle([x - 5, 21, x + 5, 24], fill=SLATE)
        d.rectangle([x - 3, 21, x + 3, 22], fill=CYAN)
        for s in (-8, 8):
            d.rectangle([x + s, 17, x + s, 23], fill=PALE)
    pts = [(18, 34), (30, 43), (46, 39), (60, 45), (76, 40), (92, 34)]
    for a, b in zip(pts, pts[1:]):
        d.line([a, b], fill=(40, 150, 150))
    for p in pts[1:-1]:
        d.rectangle([p[0] - 1, p[1] - 1, p[0] + 1, p[1] + 1], fill=PALE)
    arrow(d, 50, 60, 24, GOLD)
    out(im, 'well_road')


def chest():
    """The first ender chest: the First's Relay with its fragment, the builders' copy with obsidian in its place."""
    im, d = canvas()
    for x0, last in ((14, CYAN), (66, None)):
        for i in range(3):
            for j in range(3):
                x, y = x0 + i * 11, 8 + j * 11
                d.rectangle([x, y, x + 10, y + 10], fill=(18, 44, 58), outline=(70, 120, 128))
                if (i, j) == (1, 1):
                    d.ellipse([x + 2, y + 2, x + 8, y + 8], fill=(40, 140, 110), outline=(16, 60, 56))
                    d.line([(x + 5, y + 3), (x + 5, y + 7)], fill=OBSIDIAN)
                elif (i, j) == (1, 0) and last:
                    d.polygon([(x + 5, y + 1), (x + 9, y + 5), (x + 5, y + 9), (x + 1, y + 5)], fill=CYAN, outline=PALE)
                else:
                    d.rectangle([x + 2, y + 2, x + 8, y + 8], fill=OBSIDIAN)
                    d.line([(x + 2, y + 2), (x + 8, y + 2)], fill=(104, 72, 150))
                    d.point((x + 4, y + 5), fill=(84, 54, 124))
    arrow(d, 51, 61, 24, GOLD)
    out(im, 'relay_and_chest')


def shard_crown():
    im, d = canvas()
    stars(d, random.Random(11), 18, 22)
    island(d, 55, 38, 84, 12, OBSIDIAN, (24, 18, 38))
    for x, h, lean in ((28, 15, -5), (39, 21, -3), (72, 20, 3), (83, 14, 5), (55, 29, 0)):
        for i in range(h):
            k = 1 - i / h
            cx = x + lean * i / h * 1.6
            half = 3.4 * k
            d.line([(cx - half, 38 - i), (cx + half, 38 - i)], fill=(58, 40, 88))
            d.point((cx - half, 38 - i), fill=(142, 104, 196))
    d.polygon([(55, 2), (59, 7), (55, 13), (51, 7)], fill=(150, 220, 220), outline=PALE)
    out(im, 'shard_crown')


def rookery():
    im, d = canvas((8, 30, 44), (20, 74, 80))
    d.rectangle([0, 43, W, H], fill=(112, 70, 150))
    d.rectangle([34, 42, 84, 46], fill=CYAN)
    for y in range(9, 43):
        w = 9 + (3 if y > 34 else 0) + (1 if y % 7 < 3 else 0)
        d.line([(57 - w, y), (57 + w, y)], fill=STONE)
        d.line([(57 + w - 3, y), (57 + w, y)], fill=STONE_D)
    for x0, x1, y in ((44, 55, 18), (60, 72, 24), (42, 52, 30)):
        d.rectangle([x0, y, x1, y + 1], fill=(146, 92, 190))
        d.rectangle([x0 + 2, y - 3, x0 + 7, y - 1], fill=(214, 180, 230))
        d.point((x0 + 2, y - 3), fill=OBSIDIAN)
    d.rectangle([49, 7, 65, 9], fill=CYAN)
    d.rectangle([67, 9, 69, 43], fill=(80, 226, 214))
    d.line([(68, 9), (68, 43)], fill=PALE)
    for i in range(3):
        up(d, 78, 18 + i * 8)
    out(im, 'rookery_stack')


def waymast():
    im, d = canvas()
    stars(d, random.Random(21), 16, 24)
    island(d, 55, 38, 96, 12)
    for x, c in ((22, GOLD), (55, CYAN), (88, (58, 74, 84))):
        d.rectangle([x - 1, 15, x, 37], fill=SLATE)
        d.line([(x - 1, 15), (x - 1, 37)], fill=(104, 94, 132))
        d.rectangle([x - 5, 5, x + 4, 14], outline=(104, 94, 132))
        d.rectangle([x - 3, 7, x + 2, 12], fill=c)
        if c != (58, 74, 84):
            d.rectangle([x - 2, 8, x, 10], fill=(255, 255, 250))
    out(im, 'waymast')


def gravity():
    im, d = canvas()
    d.rectangle([0, 0, W, 6], fill=STONE_D)
    d.rectangle([0, 43, W, H], fill=STONE)
    for i, c in enumerate(((232, 236, 255), (190, 160, 236), (232, 236, 255))):  # upfall: up
        d.polygon([(17 + i * 6, 7), (22 + i * 6, 7), (19 + i * 6, 14 + (4 if i == 1 else 0))], fill=c)
    for y in (24, 31, 38):
        up(d, 25, y - 4)
    d.rectangle([48, 40, 62, 43], fill=SLATE, outline=(104, 94, 132))  # lift pad
    for y in range(8, 40):
        d.line([(51, y), (59, y)], fill=(40, 130, 136) if y % 6 else CYAN)
    d.polygon([(88, 26), (95, 34), (88, 42), (81, 34)], fill=(140, 214, 214), outline=PALE)  # drift crystal
    for x, y in ((74, 14), (88, 10), (102, 16)):
        d.rectangle([x, y, x + 3, y + 1], fill=PALE)
        for k in (3, 5):
            d.point((x + 1, y + k), fill=PALE)
    out(im, 'gravity_set')


def out(im, name):
    save(name, im.resize((W * S, H * S), Image.NEAREST))


if __name__ == '__main__':
    for f in (layers, marks, gates, well_road, chest, shard_crown, rookery, waymast, gravity):
        f()
    for n in PHOTOS:
        if len(sys.argv) > 1:
            photo(n, sys.argv[1:])
