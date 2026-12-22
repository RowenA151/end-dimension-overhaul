#!/usr/bin/env python3
"""Draws the art and writes the data that Map Atlases and Antique Atlas show for this mod.

  python3 scripts/map-icons.py [--sheet out.png]

- Map Atlases (Moonlight markers): one 8x8 icon a portal kind, in vanilla's map-decoration style.
- Antique Atlas: one 32x32 ink marker a portal kind (with an accent layer the portal's colour tints), a marker for each
  structure seen from the surface, and map tiles for every End biome.
Everything is drawn here from scratch. The kinds match compat/maps/PortalKind.
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources"
ASSETS, DATA = ROOT / "assets/endoverhaul", ROOT / "data/endoverhaul"

# --- Map Atlases: 8x8, black outline, flat fills -------------------------------------------------------------------

PALETTE = {
    ".": (0, 0, 0, 0), "k": (8, 6, 14, 255),
    "P": (122, 70, 178, 255), "p": (84, 48, 126, 255), "L": (190, 130, 255, 255),
    "S": (150, 160, 190, 255), "s": (92, 100, 128, 255), "g": (66, 62, 84, 255),
    "F": (214, 218, 176, 255), "f": (162, 166, 128, 255), "t": (64, 224, 200, 255), "T": (24, 150, 150, 255),
    "G": (236, 206, 116, 255), "v": (34, 24, 66, 255), "w": (255, 246, 214, 255),
    "D": (44, 88, 104, 255), "d": (26, 56, 70, 255), "c": (84, 244, 232, 255), "n": (10, 26, 44, 255),
}
ICONS = {
    "rift_gate": """
.kkkkkk.
kPPPPPPk
kPLLLLpk
kPLkkLpk
kPLkkLpk
kPLLLLpk
kPppppPk
.kkkkkk.""",
    "chained_rift_gate": """
kkkkkkkk
kSggggSk
kgSkkSgk
kgkSSkgk
kgkSSkgk
kgSkkSgk
kSggggSk
kkkkkkkk""",
    "dragon_gate": """
k......k
kk.kk.kk
kPkPPkPk
kPPPPPPk
kPGPPGPk
kpPPPPpk
.kpLLpk.
..kkkk..""",
    "threshold_portal": """
kkkkkkkk
kFFffFFk
kFtttTFk
kfttTtfk
kftTttfk
kFTtttFk
kFFffFFk
kkkkkkkk""",
    "eyrie_portal": """
..kkkk..
.kGFFGk.
kGvvvvGk
kFvwGvFk
kFvGvvFk
kGvvvvGk
.kGFFGk.
..kkkk..""",
    "cold_doorway": """
.kkkkkk.
kDDDDDdk
kDkkckdk
kDkckkdk
kDkkkkdk
kDkkckdk
kDkkkkdk
kkkkkkkk""",
    "stray_doorway": """
.kkkkkk.
kFFccFFk
kFctcTFk
kFtnntFk
kFcnnnFk
kFtnntFk
kFTtctFk
kkkkkkkk""",
    "void_well": """
..kkkk..
.kssssk.
ksncnnsk
ksnnncsk
kSssssSk
kSsSSsSk
.kSssSk.
..kkkk..""",
}
KINDS = list(ICONS)


def icon(rows):
    rows = rows.strip("\n").split("\n")
    assert len(rows) == 8 and all(len(r) == 8 for r in rows), rows
    im = Image.new("RGBA", (8, 8))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            im.putpixel((x, y), PALETTE[c])
    return im


# --- Antique Atlas markers: sepia ink on parchment ----------------------------------------------------------------

INK, DARK, MID, LIGHT, PALE = (51, 0, 0, 255), (109, 66, 52, 255), (159, 122, 97, 255), (206, 177, 139, 255), (235, 211, 166, 255)


def canvas():
    im = Image.new("RGBA", (32, 32))
    return im, ImageDraw.Draw(im)


def grey(v):
    return v, v, v, 255


def cube(d, a, chained=False):
    """The gate itself: a block seen from a corner, its dark core showing on each side."""
    d.polygon([(16, 6), (25, 10), (16, 14), (7, 10)], fill=PALE)
    d.polygon([(7, 10), (16, 14), (16, 25), (7, 21)], fill=LIGHT)
    d.polygon([(16, 14), (25, 10), (25, 21), (16, 25)], fill=MID)
    for p in ([(16, 6), (25, 10), (16, 14), (7, 10)], [(7, 10), (7, 21), (16, 25), (25, 21), (25, 10)], [(16, 14), (16, 25)]):
        d.line(p + (p[:1] if len(p) == 4 else []), fill=INK)
    # The core and the rim of light round it.
    for left in (True, False):
        for u in range(6):
            x = 9 + u if left else 23 - u
            top = 14 + u // 2
            for v in range(7):
                rim = u in (0, 5) or v in (0, 6)
                d.point((x, top + v), fill=INK if not rim else DARK if chained else PALE)
                if rim and not chained:
                    a.point((x, top + v), fill=grey(255 if left else 215))
    d.polygon([(16, 8), (20, 10), (16, 12), (12, 10)], fill=INK)
    if not chained:
        a.line([(16, 8), (20, 10), (16, 12), (12, 10), (16, 8)], fill=grey(255))


def rift_gate():
    im, d = canvas()
    ac, a = canvas()
    cube(d, a)
    return im, ac


def chained_rift_gate():
    im, d = canvas()
    ac, a = canvas()
    cube(d, a, chained=True)
    # Two chains crossed over the block, link by link, pinned past its corners.
    links = [(x, 7 + round((x - 5) * 0.86)) for x in range(5, 28)]
    for flip in (False, True):
        run = [(32 - x if flip else x, y) for x, y in links]
        for x, y in run:
            d.rectangle([x - 1, y - 1, x + 1, y + 2], fill=INK)
        for i, (x, y) in enumerate(run):
            if i % 4 == 3:
                continue
            shade = 255 if i % 4 < 2 else 190
            for yy in (y, y + 1):
                d.point((x, yy), fill=PALE)
                a.point((x, yy), fill=grey(shade - 60 * (yy - y)))
    return im, ac


def dragon_gate():
    """The dragon's head, square on: horns, heavy brow and jaw, the gate's light in its eyes."""
    im, d = canvas()
    ac, a = canvas()
    for x0, x1, tip in ((6, 9, 5), (23, 26, 27)):
        d.polygon([(x0, 9), (tip, 2), (x1, 4), (x1, 9)] if x0 < 16 else [(x1, 9), (tip, 2), (x0, 4), (x0, 9)], fill=MID, outline=INK)
    d.polygon([(5, 9), (9, 7), (23, 7), (27, 9), (27, 17), (24, 21), (8, 21), (5, 17)], fill=LIGHT, outline=INK)
    d.polygon([(23, 8), (26, 10), (26, 17), (23, 20)], fill=MID)
    d.line([(10, 8), (22, 8)], fill=PALE)
    # Ridge scales down the brow.
    for y in (5, 9, 13):
        d.polygon([(16, y - 1), (18, y + 2), (14, y + 2)], fill=PALE, outline=INK)
    for x0, x1, y0, y1 in ((7, 13, 12, 14), (25, 19, 12, 14)):
        d.polygon([(x0, y0), (x1, y1), (x1, y1 + 3), (x0, y1 + 1)], fill=INK)
    for x in (9, 10, 11, 21, 22, 23):
        y = 14 if x in (9, 10, 22, 23) else 15
        d.point((x, y), fill=PALE)
        a.point((x, y), fill=grey(255))
    # The muzzle, forward of the rest.
    d.rectangle([9, 18, 23, 29], fill=PALE, outline=INK)
    d.rectangle([21, 19, 22, 28], fill=LIGHT)
    d.rectangle([11, 20, 12, 21], fill=INK)
    d.rectangle([20, 20, 21, 21], fill=INK)
    d.line([(10, 25), (22, 25)], fill=INK)
    for x in (12, 15, 18, 21):
        d.point((x, 26), fill=INK)
    d.rectangle([10, 27, 22, 28], fill=LIGHT)
    return im, ac


def slab(d, a, cx, cy, w, depth, frames, glow):
    """A portal set in the floor: a frame seen from above at a slant, lit inside."""
    h = w // 2
    top = [(cx, cy - h), (cx + w, cy), (cx, cy + h), (cx - w, cy)]
    d.polygon([(cx - w, cy), (cx, cy + h), (cx + w, cy), (cx + w, cy + depth), (cx, cy + h + depth), (cx - w, cy + depth)], fill=MID, outline=INK)
    d.polygon([(cx - w + 1, cy + 1), (cx, cy + h), (cx, cy + h + depth - 1), (cx - w + 1, cy + depth)], fill=LIGHT)
    d.polygon(top, fill=PALE, outline=INK)
    inner = w - 5
    ih = inner // 2
    hole = [(cx, cy - ih), (cx + inner, cy), (cx, cy + ih), (cx - inner, cy)]
    d.polygon(hole, fill=DARK, outline=INK)
    for y in range(cy - ih + 1, cy + ih):
        span = inner - 2 * abs(y - cy) - 2
        for x in range(cx - span, cx + span + 1):
            v = glow(x - cx, y - cy)
            d.point((x, y), fill=PALE if v > 200 else LIGHT)
            a.point((x, y), fill=grey(v))
    d.line([(cx, cy + h), (cx, cy + h + depth)], fill=INK)
    # The eyes set round the frame.
    for i in range(frames):
        t = (i + 0.5) / frames
        for sx, sy in ((-1, 1), (1, 1), (-1, -1), (1, -1)):
            x, y = cx + sx * (w - 2.5) * (1 - t), cy + sy * (h - 1.2) * t
            d.point((round(x), round(y)), fill=INK)


def threshold_portal():
    im, d = canvas()
    ac, a = canvas()
    slab(d, a, 16, 17, 12, 4, 2, lambda x, y: 255 if (x + 3 * y) % 5 == 0 else 205)
    # Motes lifting off the light.
    for x, y, v in ((14, 9, 255), (19, 7, 220), (16, 4, 190)):
        d.point((x, y), fill=DARK)
        d.point((x, y - 1), fill=PALE)
        a.point((x, y - 1), fill=grey(v))
        a.point((x, y), fill=grey(v - 70))
    return im, ac


def eyrie_portal():
    im, d = canvas()
    ac, a = canvas()
    slab(d, a, 16, 22, 15, 3, 3, lambda x, y: 255 if abs(x) < 3 else 170)
    # The Fixed Star it opens under.
    star = [(16, 1), (18, 7), (23, 9), (18, 11), (16, 18), (14, 11), (9, 9), (14, 7)]
    d.polygon(star, fill=PALE, outline=INK)
    a.polygon([(16, 4), (17, 8), (20, 9), (17, 10), (16, 14), (15, 10), (12, 9), (15, 8)], fill=grey(255))
    return im, ac


def cold_doorway():
    im, d = canvas()
    ac, a = canvas()
    d.polygon([(7, 29), (7, 10), (11, 4), (21, 4), (25, 10), (25, 29)], fill=LIGHT, outline=INK)
    d.polygon([(22, 6), (24, 10), (24, 28), (22, 28)], fill=MID)
    d.polygon([(11, 28), (11, 12), (13, 8), (19, 8), (21, 12), (21, 28)], fill=INK)
    # Slabs of the frame.
    for y in (13, 18, 23):
        d.line([(8, y), (10, y)], fill=DARK)
        d.line([(22, y + 1), (24, y + 1)], fill=DARK)
    d.line([(16, 5), (16, 7)], fill=DARK)
    # A crack of cold light down the dark, and frost at the sill.
    crack = [(17, 9), (17, 12), (15, 14), (15, 17), (18, 20), (17, 23), (15, 25), (16, 28)]
    d.line(crack, fill=PALE)
    a.line(crack, fill=grey(255))
    for x, y in ((13, 13), (19, 15), (13, 21), (20, 25), (12, 27)):
        d.point((x, y), fill=MID)
        a.point((x, y), fill=grey(190))
    d.line([(4, 30), (28, 30)], fill=INK)
    for x in (5, 9, 12, 20, 23, 27):
        d.point((x, 29), fill=DARK)
    return im, ac


def stray_doorway():
    """A square frame of the First, a lamp in its lintel, with the air drawn into it from in front."""
    im, d = canvas()
    ac, a = canvas()
    d.rectangle([6, 5, 25, 28], fill=LIGHT, outline=INK)
    d.rectangle([22, 6, 24, 27], fill=MID)
    d.rectangle([10, 10, 21, 28], fill=INK)
    for y in (12, 17, 22):
        d.line([(7, y), (9, y)], fill=DARK)
        d.line([(22, y + 1), (24, y + 1)], fill=DARK)
    # the lamp, and the light in the doorway curling to its middle
    d.rectangle([14, 6, 17, 8], fill=PALE, outline=INK)
    a.rectangle([15, 7, 16, 7], fill=grey(255))
    for curl in ([(11, 13), (14, 11), (18, 12), (20, 16), (18, 20), (15, 20), (14, 17), (16, 16)], [(20, 23), (17, 26), (13, 25), (11, 21)]):
        d.line(curl, fill=PALE)
        a.line(curl, fill=grey(235))
    d.line([(3, 30), (28, 30)], fill=INK)
    for x, y in ((3, 24), (4, 19), (28, 21), (27, 26)):
        d.point((x, y), fill=MID)
        a.point((x, y), fill=grey(200))
    return im, ac


def void_well():
    im, d = canvas()
    ac, a = canvas()
    d.rectangle([4, 14, 28, 23], fill=LIGHT)
    d.ellipse([4, 17, 28, 29], fill=LIGHT, outline=INK)
    d.rectangle([5, 15, 27, 23], fill=LIGHT)
    d.rectangle([20, 15, 27, 23], fill=MID)
    d.polygon([(20, 23), (27, 23), (25, 26), (20, 28)], fill=MID)
    d.line([(4, 15), (4, 23)], fill=INK)
    d.line([(28, 15), (28, 23)], fill=INK)
    # Courses of stone.
    for x, y0, y1 in ((9, 20, 22), (16, 21, 23), (23, 20, 22), (12, 24, 27), (20, 24, 27)):
        d.line([(x, y0), (x, y1)], fill=DARK)
    d.arc([4, 12, 28, 24], 10, 170, fill=DARK)
    d.ellipse([4, 8, 28, 20], fill=PALE, outline=INK)
    d.ellipse([8, 10, 24, 18], fill=INK)
    a.arc([9, 11, 23, 17], 20, 160, fill=grey(255))
    d.arc([9, 11, 23, 17], 20, 160, fill=PALE)
    for x, y in ((13, 13), (18, 12), (16, 14)):
        d.point((x, y), fill=PALE)
        a.point((x, y), fill=grey(255))
    # What rises from it.
    for x, y in ((16, 7), (15, 5), (17, 3), (16, 1)):
        d.point((x, y), fill=DARK)
        a.point((x, y), fill=grey(230))
    return im, ac


def well():
    """A First well: the basin in its broken rim, a totem behind it and a cairn on either side."""
    im, d = canvas()
    d.rectangle([15, 3, 17, 15], fill=MID, outline=INK)
    d.rectangle([13, 5, 19, 7], fill=PALE, outline=INK)
    for x, y in ((5, 15), (27, 17)):
        d.rectangle([x - 3, y + 3, x + 3, y + 6], fill=MID, outline=INK)
        d.rectangle([x - 2, y, x + 2, y + 3], fill=LIGHT, outline=INK)
        d.rectangle([x - 1, y - 2, x + 1, y], fill=PALE, outline=INK)
    d.ellipse([6, 16, 26, 28], fill=LIGHT, outline=INK)
    d.ellipse([9, 18, 23, 26], fill=DARK, outline=INK)
    d.line([(13, 21), (17, 21)], fill=PALE)
    for x, y in ((8, 25), (24, 19), (20, 27)):  # stones gone from the rim
        d.point([(x, y), (x + 1, y)], fill=INK)
    return im


def spire():
    """The Eyrie's Spire: a tall crag tower, broken at the crown."""
    im, d = canvas()
    d.polygon([(12, 29), (13, 14), (11, 10), (13, 3), (15, 7), (17, 1), (19, 8), (21, 5), (20, 12), (19, 15), (21, 29)], fill=LIGHT, outline=INK)
    d.polygon([(17, 4), (18, 9), (20, 8), (19, 12), (18, 15), (20, 28), (17, 28)], fill=MID)
    d.polygon([(4, 29), (7, 21), (9, 23), (12, 29)], fill=MID, outline=INK)
    d.polygon([(21, 29), (24, 19), (26, 23), (28, 29)], fill=MID, outline=INK)
    for x, y in ((14, 13), (15, 18), (14, 23)):
        d.line([(x, y), (x + 1, y + 2)], fill=INK)
    d.line([(3, 30), (29, 30)], fill=INK)
    return im


MARKERS = {k: globals()[k] for k in KINDS}
# Structures a traveller sees standing on the islands. Hidden ones (strongholds, dungeons) stay for players to find.
STRUCTURES = {"first_well": well, "eyrie_spire": spire}


def glow(im):
    """The pale halo the atlas's own markers have, so ink never sinks into a dark tile."""
    out = Image.new("RGBA", im.size)
    for y in range(im.height):
        for x in range(im.width):
            p = im.getpixel((x, y))
            if p[3]:
                out.putpixel((x, y), p)
            elif any(0 <= x + i < im.width and 0 <= y + j < im.height and im.getpixel((x + i, y + j))[3] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x, y), (235, 211, 166, 255))
    return out


# --- Antique Atlas tiles ------------------------------------------------------------------------------------------
# A 32x48 sheet of 8x8 quarters: a lone island top left, inner corners top right, and the 32x32 block below, whose middle
# 16x16 (four quarters) fills the ground. The atlas mixes a biome's sheets tile by tile, so a drawing has to fit in one
# quarter: then none is ever cut, and leaving most quarters bare keeps the land from turning into wallpaper.

GLYPHS = {
    "chorus_grove": """
..####..
.#+-+-#.
#+-+-+-#
#.#.#..#
...##...
...#+...
...#+...
..+##+..""",
    "duskcap_forest": """
.####...
#+--+#..
######..
..#+.##.
..#+#+-#
..#+####
..#+.#+.
.+##+##+""",
    "void_kelp_forest": """
.#...#..
..#+..#.
.#+..#+.
#+..#+..
.#+..#+.
..#+..#.
.#+..#+.
+##++##+""",
    "crystal_shelf": """
...#....
..#+#...
..#-#.#.
#.#-##+#
#+#-##-#
#-#-##-#
#-#-#+-#
.#####+.""",
    "crystal_hollow": """
.######.
#+#..#+#
#.#..#.#
#......#
#..#...#
#.#-#..#
#.#-##.#
########""",
    "end_wastes": """
........
..###...
.#...##.
.......#
........
.-..--..
........
........""",
    "first_margin": """
......##
#.....++
#+.#####
#+.#+#+.
#+..+#+.
#+.#+#+.
#+.#+#+.
########""",
    "halo": """
..####..
.#+--+#.
#+-##-+#
#-#..#-#
#-#..#-#
#+-##-+#
.#+--+#.
..####..""",
    "heart_hollow": """
.##..##.
#+-##-+#
#------#
#+----+#
.#+--+#.
..#++#..
...##...
........""",
    "high_roost": """
...#....
..#+#...
..#-+#..
.#--+##.
.#-+#+-#
#--+#--#
#-++#-+#
+..+..+.""",
    "inverted_shelf": """
########
#+-#+-+#
.#-#+-#.
.#+#+-#.
..#.#-#.
....#+#.
.....#..
.....#..""",
    "lantern_hollow": """
...#....
...#....
..###...
.#+-+#..
.#-.-#..
.#+-+#..
..###...
..-.-...""",
    "obsidian_wastes": """
...##...
..#++#..
..#++#..
.##++#..
#+#++##.
#+#+++##
#+#+++##
########""",
    "ribbons": """
...##...
.##+-##.
#+-..-+#
...##...
.##+-##.
#+-..-+#
........
........""",
    "starward_shoals": """
...#....
...#....
..#+#...
##+-+##.
..#+#...
...#..-.
...#.-#-
......-.""",
    "weeping_grotto": """
########
#+#.#+#.
.#...#..
........
.#......
#-#..#..
#-#.#-#.
.#...#..""",
    "moult": """
...#....
..#+#..#
..#+##+#
#.#-#.+#
##-+-##.
#+#+#...
#+.#....
.#......""",
    "wyrm_cradle": """
...##...
..#+-#..
.#+-.-#.
.#+--+#.
##++++##
#+#++#+#
.#+##+#.
..####..""",
    "breath_fen": """
...#....
..#.#..#
...#..#.
........
.######.
#+-..-+#
#+-...-#
.######.""",
}
# The deep layer lies under everything, so it is drawn as far-off stipple with no shore of its own: the islands above it
# keep their edges, and the breaches show as rings in it.
DEEP = {
    "deep_shelf": """
........
........
...--...
........
........
........
.......-
........""",
    "bone_shoals": """
.......-
-.-.-..+
+.+.+.+.
.+++#+..
.+++#...
+.+.+.+.
-.-.-..+
.......-""",
    "hanging_waters": """
........
.+-++-..
++....+-
+...--..
--++....
....+++-
..--....
+.......""",
    "hushed_shoals": """
..+..#..
........
.#..+..+
...--...
+..--.#.
........
..#..+..
.+.....+""",
    "deep_breach": """
..----..
.-++++-.
-+....+-
-+.##.+-
-+.##.+-
-+....+-
.-++++-.
..----..""",
}
# Which quarters of the middle hold a drawing, one sheet each, with how often the atlas picks it.
LAYOUTS = [(((0, 0),), 3), (((1, 1),), 3), (((1, 0), (0, 1)), 2), ((), 3)]
SHADES = {"#": 212, "+": 140, "-": 70}


def ink(im, x, y, alpha):
    if 0 <= x < im.width and 0 <= y < im.height and im.getpixel((x, y))[3] < alpha:
        im.putpixel((x, y), (51, 0, 0, alpha))


def island(im, ox, oy, size, seed):
    """A floating island's edge: a rough lip, and crag hanging below its near side."""
    def rough(t, k):
        # Repeats every 16 pixels, so any run of quarters joins up.
        a = 2 * math.pi * t / 16
        return round(1.5 * math.sin(a + seed + k) + 0.9 * math.sin(3 * a + 2 * seed + k * 1.7))

    n = size - 1
    lip = n - 6
    corner = 4
    last = {}
    for t in range(size):
        cut = max(0, corner - t, corner - (n - t))
        for side, (x, y) in {
            "top": (t, max(1, 2 + rough(t, 0)) + cut), "low": (t, lip + max(-1, min(1, rough(t, 1))) - cut),
        }.items():
            if 1 <= t <= n - 1:
                for yy in range(min(y, last.get(side, y)), max(y, last.get(side, y)) + 1):
                    ink(im, ox + t, oy + yy, 200 if side == "low" else 175)
                last[side] = y
        # Crag: strokes of uneven length under the lip.
        if 1 < t < n - 1:
            y = lip + max(-1, min(1, rough(t, 1))) - cut
            long = [5, 2, 4, 1, 5, 3, 2, 5, 1, 4, 2, 5, 3, 1, 4, 2][t % 16]
            for j in range(1, max(1, long - cut) + 1):
                if y + j <= n:
                    ink(im, ox + t, oy + y + j, max(60, 190 - 28 * j))
    prev = {}
    for t in range(1 + corner, lip - corner + 2):
        for side, x in (("l", 1 + max(0, rough(t, 2))), ("r", n - 1 - max(0, rough(t, 3)))):
            for xx in range(min(x, prev.get(side, x)), max(x, prev.get(side, x)) + 1):
                ink(im, ox + xx, oy + t, 185)
            prev[side] = x


def glyph(im, biome, ox, oy):
    rows = {**GLYPHS, **DEEP}[biome].strip("\n").split("\n")
    assert len(rows) == 8 and all(len(r) == 8 for r in rows), (biome, [len(r) for r in rows])
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in SHADES:
                ink(im, ox + x, oy + y, SHADES[c])


def tile(biome, layout):
    im = Image.new("RGBA", (32, 48))
    if biome in DEEP:
        for x, y in ((0, 0), (16, 0), (0, 16), (16, 16), (0, 32), (16, 32)):
            for qx, qy in (layout or ((0, 1),)):
                glyph(im, biome if layout else "deep_shelf", x + 8 * qx, y + 8 * qy)
        return im
    island(im, 0, 0, 16, 1.0)
    island(im, 0, 16, 32, 1.0)
    # Inner corners: the lips and crags of the neighbours turning in.
    for x, y in ((0, 2), (1, 2), (1, 1), (1, 0), (14, 0), (14, 1), (14, 2), (15, 2)):
        ink(im, 16 + x, y, 175)
    for y in range(9, 16):
        for x in (0, 1, 2, 13, 14, 15):
            if (x + y) % 2 or x in (1, 14):
                ink(im, 16 + x, y, 200 - 14 * (y - 9) if x in (0, 1, 14, 15) else 90)
    for qx, qy in layout:
        glyph(im, biome, 8 + 8 * qx, 24 + 8 * qy)
    # Loose specks on the bare quarters.
    for i, (qx, qy) in enumerate(((0, 0), (1, 0), (0, 1), (1, 1))):
        if (qx, qy) not in layout and (i + len(layout)) % 2:
            for x, y in ((2 + i, 3), (3 + i, 3), (5, 5 - i % 2)):
                ink(im, 8 + 8 * qx + x % 8, 24 + 8 * qy + y, 70)
    return im


# --- Writing it all ------------------------------------------------------------------------------------------------

def save(im, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


def write(obj, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n")


def main():
    atlas = ASSETS / "textures/atlas"
    for k in KINDS:
        save(icon(ICONS[k]), ASSETS / f"textures/map/decorations/{k}.png")
        write({"custom_type": "endoverhaul:portal"}, DATA / f"moonlight/map_marker/{k}.json")
        base, accent = MARKERS[k]()
        save(glow(base), atlas / f"marker/portal/{k}.png")
        save(accent, atlas / f"marker/portal/{k}_accent.png")
    for s, draw in STRUCTURES.items():
        save(glow(draw()), atlas / f"marker/structure/{s}.png")
        write({"markers": f"endoverhaul:structure/{s}"}, ASSETS / f"atlas/structure/start/{s}.json")
    biomes = sorted(p.stem for p in (DATA / "worldgen/biome").glob("*.json"))
    assert biomes == sorted({**GLYPHS, **DEEP}), set(biomes) ^ set({**GLYPHS, **DEEP})
    for b in biomes:
        weights = {}
        for i, (layout, weight) in enumerate(LAYOUTS, 1):
            path = atlas / f"tile/{b}_{i}.png"
            save(tile(b, layout), path)
            weights[f"endoverhaul:{b}_{i}"] = weight
            if b not in DEEP:
                write({"antique_atlas:tiling": {"parent": "antique_atlas:base/floating_island"}}, path.with_name(path.name + ".mcmeta"))
        write({"textures": weights}, ASSETS / f"atlas/biome/{b}.json")
    if "--sheet" in sys.argv:
        sheet(sys.argv[sys.argv.index("--sheet") + 1])


def sheet(out):
    """Everything on parchment, for a look by eye: icons, markers and a small island of each biome."""
    tint = {"rift_gate": 0xBE82FF, "chained_rift_gate": 0xA6AEC6, "dragon_gate": 0xF0C860, "threshold_portal": 0x40E0C8,
            "eyrie_portal": 0xE6D28C, "cold_doorway": 0x54D8E0, "stray_doorway": 0x3FE6D2, "void_well": 0x40C8E0}
    page = Image.new("RGBA", (376, 394), (226, 205, 158, 255))
    for i, k in enumerate(KINDS):
        page.alpha_composite(icon(ICONS[k]).resize((24, 24), 0), (6 + 36 * i, 4))
        base, accent = MARKERS[k]()
        base = glow(base)
        c = tint[k]
        for y in range(32):
            for x in range(32):
                p = accent.getpixel((x, y))
                if p[3]:
                    base.putpixel((x, y), (p[0] * (c >> 16) // 255, p[1] * (c >> 8 & 255) // 255, p[2] * (c & 255) // 255, 255))
        page.alpha_composite(base, (2 + 36 * i, 34))
    for i, s in enumerate(STRUCTURES.values()):
        page.alpha_composite(glow(s()), (10 + 36 * len(KINDS) + 36 * i, 34))
    land = ["XXX.", "XXXX", ".X.X"]
    for i, b in enumerate(sorted(GLYPHS) + sorted(DEEP)):
        sheets = [tile(b, layout) for layout, _ in LAYOUTS]
        for ty in range(3):
            for tx in range(4):
                if land[ty][tx] != "X":
                    continue
                for u in (0, 1):
                    for v in (0, 1):
                        has = lambda dx, dy: 0 <= ty + dy < 3 and 0 <= tx + dx < 4 and land[ty + dy][tx + dx] == "X"
                        h, w, g = has(2 * u - 1, 0), has(0, 2 * v - 1), has(2 * u - 1, 2 * v - 1)
                        alone = not any(has(*o) for o in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                        if alone:
                            cell = u, v
                        elif h and w:
                            cell = (2 - u, 4 - v) if g else (2 + u, v)
                        elif h:
                            cell = 2 - u, 2 + v * 3
                        elif w:
                            cell = u * 3, 4 - v
                        else:
                            cell = u * 3, 2 + v * 3
                        q = sheets[(tx * 2 + ty * 3) % 4].crop((cell[0] * 8, cell[1] * 8, cell[0] * 8 + 8, cell[1] * 8 + 8))
                        page.alpha_composite(q, (2 + (i % 5) * 68 + tx * 16 + u * 8, 74 + i // 5 * 64 + ty * 16 + v * 8))
    page.resize((page.width * 4, page.height * 4), 0).convert("RGB").save(out)


if __name__ == "__main__":
    main()
