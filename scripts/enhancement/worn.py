"""Worn armor (UV of vanilla's armor sheets, 64x32) and wings, painted by face."""

from grid import *

FACE = {  # part -> face -> (u,v,w,h)
    "head": {"top": (8, 0, 8, 8), "right": (0, 8, 8, 8), "front": (8, 8, 8, 8), "left": (16, 8, 8, 8), "back": (24, 8, 8, 8)},
    "body": {"top": (20, 16, 8, 4), "right": (16, 20, 4, 12), "front": (20, 20, 8, 12), "left": (28, 20, 4, 12), "back": (32, 20, 8, 12)},
    "arm": {"top": (44, 16, 4, 4), "outer": (40, 20, 4, 12), "front": (44, 20, 4, 12), "inner": (48, 20, 4, 12), "back": (52, 20, 4, 12)},
    "leg": {"top": (4, 16, 4, 4), "outer": (0, 20, 4, 12), "front": (4, 20, 4, 12), "inner": (8, 20, 4, 12), "back": (12, 20, 4, 12)},
}


def sheet():
    return blank(64, 32)


def paint(s, part, face, rows, y0=0, flip=False):
    u, v, w, h = FACE[part][face]
    for i, r in enumerate(rows.split("/")):
        r = r.ljust(w, ".")[:w]
        if flip:
            r = r[::-1]
        for x, c in enumerate(r):
            if c not in ". " and y0 + i < h:
                s[v + y0 + i][u + x] = c


def ring(s, part, rows, y0, faces=None):
    """rows as long as the part is round, from the right/outer face on; shorter ones repeat"""
    f = [k for k in FACE[part] if k != "top"]
    for k in f:
        if faces and k not in faces:
            continue
        u, v, w, h = FACE[part][k]
        o = u - min(FACE[part][q][0] for q in f)
        for i, r in enumerate(rows.split("/")):
            for x in range(w):
                c = r[(o + x) % len(r)]
                if c not in ". " and 0 <= y0 + i < h:
                    s[v + y0 + i][u + x] = c


# One band of the material itself, on every piece at the same place: with a trim it is all there is of the look, so it has to tell which one it is.
BAND = {
    "anchored": "4553/3442/2331/.2..",
    "drift": "tuut/t54t/.32.",
    "upfall": ".5../454./3443/2322",
    "chained": "1441/5115/1331",
    "pinned": "2343/2463/1232",
    "rebound": "4543/3432/1221",
    "hushed": "44545445/455qpq54/.4.54.4.",
}
LOW = {"anchored": (0, 2), "drift": (0, 2), "upfall": (0, 3), "pinned": (1, 3), "rebound": (0, 2), "hushed": (1, 3)}  # which rows of it the boots have: they are small
# What a helmet and a chestplate without a trim have besides: a crest, and something on the breast and back. The metal stays most of what is seen (Rowen, 2026-12-24).
MORE = {
    "anchored": {"chest": "5......5/45....54/.44..44./..3333../...22...", "top": "...54.../...43.../...32.../...54.../...43.../...32..."},
    "drift": {"chest": "...uu.../..u54u../..u43u../..t32t../...tt...", "top": "......../...uu.../..u54u../..u43u../...tt..."},
    "upfall": {"chest": "...5..../...4.5../.5.445../.443434./..2332..", "top": ""},
    "chained": {"chest": "", "top": "...34.../...4.4../...3.3../...54.../...4.4../...3.3../...34..."},
    "pinned": {"chest": "..2332../..6436../..2342../..2342../..6436../..1221..", "top": "...23.../...63.../...23.../...23.../...36.../...23..."},
    "rebound": {"chest": "..3443../.345543./.234432./..1221..", "top": "......../..3443../..4554../..4443../..3332.."},
    "hushed": {"chest": "..4545../.54qq54./.5qppq4./..4qq5../...45...", "top": "...45.../..5454../...45.../...54..."},
}


def worn(e, trim):
    """outer sheet (helmet, chestplate, boots), inner sheet (leggings)"""
    o, i, band, more = sheet(), sheet(), BAND[e], MORE[e]
    over = e == "upfall"  # what grows up begins higher
    ring(o, "head", band, 1 - over)
    ring(o, "arm", band, 0, ("outer", "front", "back"))
    ring(i, "leg", band, 1 - over)
    ring(o, "leg", "/".join(band.split("/")[slice(*LOW.get(e, (0, 3)))]), 6)
    if trim:
        return o, i
    paint(o, "head", "top", more["top"])
    if more["chest"]:
        paint(o, "body", "front", more["chest"], 3)
        paint(o, "body", "back", more["chest"], 3)
    else:
        ring(o, "body", band, 4, ("front", "back"))
    return o, i


def wings(e, icon):
    """A wing's outside, 10 wide and 20 high with its leading edge at the right: the picture's left wing the other way round, half as high again."""
    s = blank(64, 32)
    for y in range(20):
        for x in range(10):
            s[2 + y][45 - x] = icon[2 + y * 12 // 20][x * 8 // 10]
    return ["".join(r) for r in s]
