"""Worn armor (UV of vanilla's armor sheets, 64x32) and wings, painted by face; and the parts that stand off it."""

import random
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


SC = "3443/1431/4334/3114"  # lapped scales


def scales(n, odd=0):
    r = SC.split("/")
    return "/".join(r[(i + odd) % 4] for i in range(n))


def worn(e):
    """outer sheet (helmet, chestplate, boots), inner sheet (leggings)"""
    o, i = sheet(), sheet()
    hd = [k for k in FACE["head"] if k != "top"]

    def sides(rows, y):
        paint(o, "head", "left", rows, y)
        paint(o, "head", "right", rows, y, True)

    def arms(sh, rows, y):
        for f in ("outer", "front", "back"):
            paint(sh, "arm", f, rows, y, f == "back")

    if e == "anchored":
        paint(o, "head", "top", "23443432/34344343/23444432/33455433/33455433/23444432/34344343/23433432")
        ring(o, "head", scales(4), 0)
        paint(o, "head", "front", ".w5555w./.5....5./w3e..e3w", 2)
        sides("w..14334/...31143/....3443/.....114", 4)
        paint(o, "head", "back", scales(4), 4)
        paint(o, "body", "front", "w5....5w/345..543/2345543./.243342./.34ee43./3343343./12344321/33433433/.1433411/..3443../...ww...")
        paint(o, "body", "back", "34433443/43311431/34455443/14355341/34455443/.4355341/.3455443/..355.3./..455.../...5....")
        for f in ("left", "right"):
            paint(o, "body", f, scales(9), 1)
        paint(o, "arm", "top", "3443/4554/4554/3443")
        arms(o, "5445/3443/1331/w55w/.44./.ww.", 0)
        ring(i, "body", "5555/2442/1331", 7)
        ring(i, "leg", scales(9), 0, ("outer", "front", "back"))
        paint(i, "leg", "front", ".55./5ee5/.44.", 4)
        ring(o, "leg", "w5w5/" + scales(4), 6)
        paint(o, "leg", "front", ".55./3443/w3w3", 9)
    if e == "drift":
        paint(o, "head", "top", "...uu.../..uvvu../..t55t../...44.../...43.../...33.../...t3t../....t...")
        ring(o, "head", "tuutuuvu", 2)
        paint(o, "head", "front", "t.t55t.t/..t43t../uvu44uvu/.t.32.t./t......t/3......3/3......3/t......t")
        sides("u4t...../.u4t..../t.u4t.t./...u43t./....43../....32../....t...", 1)
        paint(o, "head", "back", "...55.../..t44t../uvu44uvu/..t33t../...32.../...t2t../....t...")
        paint(o, "body", "front", "uu....uu/.4u..u4./.t4..4t./..t33t../...uu.../..u55u../.u4544u./.t3433t./..t32t../...tt...")
        paint(o, "body", "back", "u......u/4u....u4/.4u..u4./..4uu4../..t55t../..u44u../..u43u../..t33t../...32.../...t2.../...t....")
        for f in ("left", "right"):
            paint(o, "body", f, "..../..../..../ut.u/.t4t/..3./..t.", 2)
        paint(o, "arm", "top", "tuut/u54u/u43u/tuut")
        arms(o, "uvvu/t54t/.43./.43./.t2./..t.", 0)
        ring(i, "body", "tuvu/.t.t", 7)
        paint(i, "body", "front", "tuu55uut/.t.33.t.", 7)
        paint(i, "leg", "outer", "u44u/t43t/.43./.33./v3../.3t./.32./.2../.t..", 0)
        paint(i, "leg", "front", "u..3/.u4./t54t/t43t/.32./..t.", 2)
        ring(o, "leg", "tuut/.t..", 6)
        paint(o, "leg", "outer", ".43./u54u/t43t/ttt.", 8)
        paint(o, "leg", "front", ".44./u54u/t33t/tttt", 8)
        paint(o, "leg", "back", ".33./.32./tttt", 9)
    if e == "upfall":
        rows = "4.5.4..5/4.4.45.4/34434444/33434343/.3233233/..2..2.2"
        ring(o, "head", rows, 0)
        paint(o, "head", "front", "5..45..5/4.5445.4/43444434/33433433/2.2332.2", 0)
        paint(o, "head", "top", ".4.45.4./4.4..4.4/.5....5./4..55..4/5..55..4/.4....5./4.5..4.4/.4.54.4.")
        sides("2....232/.....232/......12", 5)
        paint(o, "body", "front", "5......5/4.5..5.4/4.4..4.4/34.4.434/33434333/.3334333/..23332./...232../...22.../....1...")
        paint(o, "body", "back", "4.5..5.4/4.4544.4/34445443/33444433/.3344333/.2334332/..23332./..2332../...232../...22.../....1...")
        for f in ("left", "right"):
            paint(o, "body", f, "..../.5../.4.5/44.4/3443/2332/1221", 5)
        paint(o, "arm", "top", "4545/5555/4545/5454")
        arms(o, "5454/4444/3434/3332/2.2./1...", 0)
        ring(i, "body", ".5.45.4./34434434/22322322", 6)
        paint(i, "leg", "outer", "5..5/4.54/4444/3434/3333/2323/.22./.1..", 1)
        paint(i, "leg", "front", "..5./.54./.444/3434/2332/.22.", 2)
        ring(o, "leg", "5.4./4.45/4444/3434/2333/1221", 6)
    if e == "chained":
        H = "4354/3..3/2432"  # links side by side

        def link(sh, part, y, faces=None):
            ring(sh, part, ".453.453/45.345.3/.342.342", y, faces)

        link(o, "head", 2)
        paint(o, "head", "top", "...45.../...3.3../...45.../..3.3.../...45.../...3.3../...45.../..3.3...")
        sides(".....45./.....3.3/.....45./....3.3.", 4)
        X = "45....54/343..343/.4544.4./..3553../...55.../..3543../.45..45./343..343/45....54/3......3"
        paint(o, "body", "front", X, 0)
        paint(o, "body", "back", X, 0)
        for f in ("left", "right"):
            paint(o, "body", f, "45.4/3.45/45.4/.33.", 6)
        paint(o, "arm", "top", ".45./3..4/5..3/.43.")
        arms(o, ".44./45.4/3.43/453./.3.4/4.35", 0)
        link(i, "body", 7)
        ring(i, "leg", "45.4/3.45/.33.", 2)
        ring(i, "leg", ".45./45.4/.33.", 6, ("outer", "front"))
        ring(o, "leg", "4544/3223/5445/2332", 6)
        paint(o, "leg", "front", ".45./3..3/.45.", 10)
    if e == "pinned":
        ring(o, "head", "22222222/25622652/11111111", 1)
        paint(o, "head", "front", "22222222/26622662/12222221/...22.../...65.../...22.../...6....", 1)
        paint(o, "head", "top", "...22.../...56.../...22.../22522522/22622622/...22.../...56.../...22...")
        sides("22....../56....../22....../11......", 4)
        ring(o, "body", "22222222/25622652/11111111", 1)
        ring(o, "body", "22222222/26522562/11111111", 5)
        ring(o, "body", "2222/2562/1111", 9)
        paint(o, "body", "front", "...22.../...22...", 4)
        paint(o, "body", "back", "...56.../..2662../..2662../...56...", 4)
        paint(o, "arm", "top", "2222/2662/2562/2222")
        arms(o, "2222/5665/2222/1111/5..6", 0)
        ring(i, "body", "2222/2652/1111", 7)
        ring(i, "leg", "2222/2652/1111", 1)
        paint(i, "leg", "front", "2222/2562/2652/1221", 4)
        ring(i, "leg", "2222/1111", 5, ("outer", "back"))
        ring(o, "leg", "2222/2652/1111/..../2222/6565", 6)
    if e == "rebound":
        paint(o, "head", "top", "23333332/34444443/34455443/34555443/34554443/34444443/34444433/23333332")
        ring(o, "head", "34455443/44555444/34444433/1yzyzyz1/11111111", 0)
        paint(o, "head", "front", "34455443/45554444/34444433/yzyzyzyz/1.1..1.1", 0)
        sides("......1./4...343./yz..1yz.", 5)
        paint(o, "body", "front", "33....33/443..344/yzyzyzyz/11111111/.345543./.444443./yzyzyzyz/11111111/..3443../..yzyz../..1111..")
        paint(o, "body", "back", "34455443/45554444/44444433/yzyzyzyz/11111111/.345543./.yzyzyz./.111111./..3443../..zyzy../...11...")
        for f in ("left", "right"):
            paint(o, "body", f, "3443/yzyz/1111/..../.33./1yz1", 2)
        paint(o, "arm", "top", "3443/4554/4554/3443")
        arms(o, "4554/4544/3443/yzyz/1111/.34./.yz./.11.", 0)
        ring(i, "body", "3443/yzyz/1111", 6)
        paint(i, "leg", "outer", "3443/4554/yzyz/1111/.34./.45./.yz./.11.", 0)
        paint(i, "leg", "front", ".33./3454/yzyz/1111/..../.34./.yz.", 2)
        ring(o, "leg", "3443/yzyz/1111", 6)
        ring(o, "leg", "3443/4554/yzyz", 9)
    if e == "hushed":
        rnd = random.Random(5)

        def fluff(n, w=8, seed=0):
            r = random.Random(seed)
            return "/".join("".join(r.choice("43343332") if not (k == n - 1 and r.random() < 0.5) else "." for _ in range(w)) for k in range(n))

        ring(o, "head", fluff(4, 16, 1), 0)
        paint(o, "head", "top", fluff(8, 8, 2))
        paint(o, "head", "front", "43433434/3qq33qq3/3qpqqpq3/.q....q./3......3/4......4", 0)
        sides(".....343/.....334/......43", 4)
        paint(o, "head", "back", "33433433/34333343/33344333/43333434/.433343./..4334./...43...", 1)
        paint(o, "body", "front", "44344344/34443434/43434443/.443344./.3.44.3./...33.../..3qq3../..qppq../..3qq3../...43.../...4....")
        paint(o, "body", "back", "44344344/34443434/3qq33qq3/qppqqppq/3qq33qq3/43433434/.334433./.3q33q3./.433334./..4334../...44...")
        for f in ("left", "right"):
            paint(o, "body", f, "4344/3433/4.34/.4.4", 0)
        paint(o, "arm", "top", "4344/3433/4334/3443")
        arms(o, "4344/3qq4/3pq3/4334/.43./4..4", 0)
        ring(i, "body", "4.4.4.44/34344343/43433434", 6)
        paint(i, "leg", "outer", "3434/43q3/3qpq/43q3/3434/.43./.3.4/.4..", 0)
        paint(i, "leg", "front", "4343/.34./.43./.3../.q3./.p4./.3..", 0)
        ring(o, "leg", fluff(5, 16, 7), 6)
        paint(o, "leg", "outer", ".43./3qq4/3pq3/.33.", 8)
        paint(o, "leg", "front", "4.43/.34./3qq3/.33.", 7)
    return ["".join(r) for r in o], ["".join(r) for r in i]


def wings(e, icon):
    """A wing's outside, 10 wide and 20 high with its leading edge at the right: the picture's left wing the other way round, half as high again."""
    s = blank(64, 32)
    for y in range(20):
        for x in range(10):
            s[2 + y][45 - x] = icon[2 + y * 12 // 20][x * 8 // 10]
    return ["".join(r) for r in s]
