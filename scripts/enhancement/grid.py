"""Small pictures written as text: a letter a pixel, '.' for none, its colour from the enhancement's own palette below."""

# each palette dark to light; letters are accents
PAL = {
    "anchored": {"1": "130b1e", "2": "2a1a40", "3": "46306c", "4": "6d4fa8", "5": "a98af0", "w": "efe6cf", "v": "b8a98c", "e": "ff6cf4"},
    "drift": {"1": "ae8420", "2": "e0a92a", "3": "ffd447", "4": "fff08c", "5": "ffffff", "t": "256d78", "u": "57b7c0", "v": "c4f7f4"},
    "upfall": {"1": "5338b8", "2": "8a6cf2", "3": "c0b0ff", "4": "ebe5ff", "5": "ffffff"},
    "chained": {"1": "10141f", "2": "2a3346", "3": "4d5d7c", "4": "8494b4", "5": "cfdaf0"},
    "pinned": {"1": "1b172c", "2": "332c4d", "3": "4d4570", "4": "6d6496", "5": "c5b8ff", "6": "ffffff"},
    "rebound": {"1": "34163f", "2": "5d2c6c", "3": "8c4994", "4": "b671b4", "5": "e0aadb", "y": "f2efa8", "z": "b9b45c"},
    "hushed": {"1": "7d6c9f", "2": "b3a4d2", "3": "dcd1f0", "4": "ffffff", "p": "3f2268", "q": "8c50c4"},
}
# Armor is seen all at once: it has the colours of the material as it lies in the hand (membrane, crystal, shard, chain, pinstone, shell, dust)
WORN = {
    "anchored": {"1": "3b2a40", "2": "6f516c", "3": "9c8a83", "4": "c3b9a1", "5": "e4e1cb"},
    "drift": {"2": "ae8420", "3": "e4ba38", "4": "fcdc5e", "5": "fffdea", "t": "4d8791", "u": "93c7ce", "v": "ffffff"},
    "upfall": {"2": "6a4bc4", "3": "9c7bff", "4": "cfc0ff", "5": "f4f0ff"},
    "chained": {"1": "1a2030", "2": "252c3d", "3": "495065", "4": "6f7891", "5": "9aa3b5"},
    "pinned": {"1": "332c47", "2": "4d4367", "3": "655a86", "4": "8a7eb0", "6": "e2d6ff"},
    "rebound": {"1": "432650", "2": "6c486b", "3": "845289", "4": "976997", "5": "ba93b9"},
    "hushed": {"3": "ad94cf", "4": "d6c9e6", "5": "f7f2fa", "p": "341e4e", "q": "7856a0"},
}
E = list(PAL)
DARKER = {"5": "4", "4": "3", "3": "2", "2": "1"}
G = {}  # what is drawn: G[kind of gear][zone][enhancement] = rows. Zone 0 is the first slot's, 1 the second's, 2 the third's.


def put(t, z, e, g):
    G.setdefault(t, {}).setdefault(z, {})[e] = g


def blank(w=16, h=16):
    return [["."] * w for _ in range(h)]


def direct(src, mirror=None):
    """'y0|row/row/...' rows start at x 0; mirror=k adds (x,y)->(k-y,k-x), a shade darker"""
    y0, rows = src.split("|")
    g = blank()
    y0 = int(y0)
    for i, r in enumerate(rows.split("/")):
        for x, c in enumerate(r):
            if c not in ". " and x < 16 and y0 + i < 16:
                g[y0 + i][x] = c
    if mirror is not None:
        for y in range(16):
            for x in range(16):
                c = g[y][x]
                X, Y = mirror - y, mirror - x
                if c != "." and x + y < mirror and 0 <= X < 16 and 0 <= Y < 16 and g[Y][X] == ".":
                    g[Y][X] = DARKER.get(c, c)
    return ["".join(r) for r in g]


def shear(src, k):
    """col 0 of row y is x=k-y"""
    y0, rows = src.split("|")
    g = blank()
    y0 = int(y0)
    for i, r in enumerate(rows.split("/")):
        y = y0 + i
        for j, c in enumerate(r):
            x = k - y + j
            if c not in ". " and 0 <= x < 16 and y < 16:
                g[y][x] = c
    return ["".join(r) for r in g]


def trans(src, dark=True):
    g = [list(r) for r in direct(src)]
    for y in range(16):
        for x in range(16):
            c = g[y][x]
            if x > y and c != "." and g[x][y] == ".":
                g[x][y] = DARKER.get(c, c) if dark else c
    return ["".join(r) for r in g]


def lr(src, w=16, h=16, dark=True):
    y0, rows = src.split("|")
    g = blank(w, h)
    y0 = int(y0)
    for i, r in enumerate(rows.split("/")):
        for x, c in enumerate(r):
            if c not in ". " and y0 + i < h:
                g[y0 + i][x] = c
                if x < w // 2 and g[y0 + i][w - 1 - x] == "." and len(r) <= w // 2:
                    g[y0 + i][w - 1 - x] = DARKER.get(c, c) if dark else c
    return ["".join(r) for r in g]


def tall(src, w, h, mir=True, dark=True):
    y0, rows = src.split("|")
    g = blank(w, h)
    y0 = int(y0)
    for i, r in enumerate(rows.split("/")):
        for x, c in enumerate(r):
            if c in ". ":
                continue
            if 0 <= x < w and y0 + i < h:
                g[y0 + i][x] = c
            if mir and x < w // 2 and len(r) <= (w + 1) // 2 and g[y0 + i][w - 1 - x] == ".":
                g[y0 + i][w - 1 - x] = DARKER.get(c, c) if dark else c
    return ["".join(r) for r in g]
