#!/usr/bin/env python3
"""Nettlecombe's tune, five ways, for the friends' trailers: python3 audio/home_theme.py [green table forge hill sneak]
D major in three, on the End music's recorded instruments (scripts/music/fetch.py gets them). It ends on the First's call
(1 5 4 2 1, the five notes all the End's music is built on), so home and the far side already share a tune."""
import os, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE + '/../../scripts/music')
from tracks import *
CH = {'D':['d2','a2','f#3'], 'G':['g2','d3','b3'], 'Bm':['b2','f#3','d4'], 'A':['a2','e3','c#4'], 'F#m':['f#2','c#3','a3'], 'Em':['e2','b2','g3']}
BARS = 'D D G D Bm G A A D F#m G D Em A D D'.split()
TUNE = [('a4',1),('d5',1),('e5',1), ('f#5',2),('e5',1), ('d5',1),('b4',1),('d5',1), ('a4',3), ('b4',1),('d5',1),('e5',1), ('f#5',1.5),('e5',.5),('d5',1), ('e5',3), (None,3),
        ('a4',1),('d5',1),('e5',1), ('f#5',2),('a5',1), ('b5',1),('a5',1),('f#5',1), ('a5',2),('d5',1), ('d5',1),('a5',2), ('g5',1),('e5',2), ('d5',3), (None,3)]
up = lambda q, k: None if q is None else n(q) + 12*k
def tune(b, k=0, a=0, z=99):
    out, at = [], 0
    for q, d in TUNE:
        if a*3 <= at < z*3: out.append((up(q, k), d*b))
        at += d
    return out
def waltz(s, bus, inst, at, b, bars, gain, low=True, p=0.0, k=0):
    for i, c in enumerate(bars):
        c = CH[c]; t = at + i*3*b
        if low: s.play(bus, inst(), up(c[0], k), t, None, 55, gain, p)
        for j in (1, 2):
            for q in c[1:]: s.play(bus, inst(), up(q, k+1), t + j*b, None, 40, gain*(.5 if j == 1 else .4), p)
def green():   # an afternoon with nothing to do: thumb piano, plucked basses, a clarinet that wanders in
    b = .56; s = Song(44, 5); t = .6
    waltz(s, 'z', pizz_c, t, b, BARS[:8] + BARS[8:] + BARS[:4], .5, p=.2); pluck(s, 'k', kalimba, tune(b), t, .6, -.2, 55)
    line(s, 'c', clarinet, tune(b, -1, 8), t + 24*b, .5, .3, .1, .5); pluck(s, 'k', kalimba, tune(b, 0, 0, 4), t + 48*b, .5, -.2, 50)
    return s.mix({'z':dict(dry=.5, wet=.2, rt=2.2), 'k':dict(dry=.55, wet=.3, rt=3, lp=6500), 'c':dict(dry=.35, wet=.35, rt=3, lp=3500)}, -22, .1, 5)
def table():   # the same tune gone careful: harp and held strings, the thing on the table on glass
    b = .8; s = Song(48, 6); t = 1
    for i, c in enumerate(['Bm','Bm','G','G','Em','Em','A','A','Bm','F#m','G','D','Em','A','D','D']):
        for j, q in enumerate(CH[c]): s.play('h', harp(), up(q, 0 if j else 0), t + (i*3 + j)*b*1.0, None, 45, .42, -.2)
        if i % 2 == 0: strings(s, 's', CH[c], t + i*3*b, 6*b, .3, 1.5, 2.5)
    pluck(s, 'g', glass, [(up('d5',0),3*b),('a5',2*b),('g5',1*b),('e5',3*b),('d5',9*b)], t + 14*b, .3, .3, 60); pluck(s, 'g', glass, [('d5',1*b),('a5',2*b),('g5',1*b),('e5',2*b),('d5',9*b)], t + 36*b, .32, .3, 60)
    return s.mix({'h':dict(dry=.4, wet=.35, rt=4), 's':dict(dry=.3, wet=.45, rt=5, lp=2400), 'g':dict(dry=.15, wet=.5, rt=6, lp=5000)}, -24, .3, 6)
def forge():   # one piano, the first half of the tune, and it stops short
    b = .92; s = Song(40, 7); t = .8
    for i, c in enumerate(['D','D','G','D','Bm','G','A','A','G','D']): pluck(s, 'p', soft, [(CH[c][0], b), (CH[c][1], b), (CH[c][2], b)], t + i*3*b, .5, -.15, 60)
    pluck(s, 'p', soft, tune(b, 0, 0, 8), t + 6*b*0, .8, .1, 70); line(s, 'v', cellos, [('f#3',3*b),('d3',3*b)], t + 24*b, .5, .2, .5, 1.5)
    return s.mix({'p':dict(dry=.5, wet=.35, rt=3.5, lp=4500), 'v':dict(dry=.3, wet=.45, rt=5)}, -24, .1, 6)
def hill():   # walking out: plucked strings under, then everyone
    b = .5; s = Song(66, 8); t = .5
    waltz(s, 'z', pizz_c, t, b, BARS + BARS + ['G','A','D','D'], .5, p=.15); pluck(s, 'h', kalimba, tune(b), t, .45, -.2, 55); t2 = t + 48*b
    line(s, 'c', flute, tune(b, 0, 8), t + 24*b, .45, -.3, .1, .5)
    line(s, 'v', violins, tune(b, 0), t2, .75, -.25, .14, .6); line(s, 'v', cellos, tune(b, -1), t2, .5, .3, .14, .6); line(s, 'n', horn, [(up(CH[c][2], 0), 3*b) for c in BARS], t2, .35, .2, .2, .8)
    for i in range(0, 20, 2): strings(s, 's', CH[(BARS + ['G','A','D','D'])[i]], t2 + i*3*b, 6*b, .42, .5, 1.2)
    for i in (0, 4, 8, 12, 16, 18): s.play('d', timpani(), 'd2' if i != 16 else 'a2', t2 + i*3*b, None, 60, .4)
    line(s, 'v', violins, [('d5',1*b),('a5',2*b),('g5',1*b),('e5',2*b),('d5',9*b)], t2 + 48*b, .7, -.2, .14, 1.5); line(s, 'n', horn, [('d4',1*b),('a4',2*b),('g4',1*b),('e4',2*b),('d4',9*b)], t2 + 48*b, .5, .2, .14, 1.5)
    return s.mix({'z':dict(dry=.45, wet=.25, rt=2.5), 'h':dict(dry=.45, wet=.3, rt=3), 'c':dict(dry=.3, wet=.4, rt=4), 'v':dict(dry=.4, wet=.4, rt=4), 'n':dict(dry=.25, wet=.5, rt=5, lp=2600), 's':dict(dry=.35, wet=.4, rt=5), 'd':dict(dry=.4, wet=.4, rt=4)}, -20, .1, 6)
def sneak():   # the tune on tiptoe, in its own minor: plucked basses, a low clarinet, and two empty bars while a sandwich is in the air
    b = .5; s = Song(50, 9); t = .6; B = 'Bm Bm F#m Bm G Em F#m F#m Bm Bm G D Em G F#m F#m Bm Bm F#m Bm G - - Bm Em Bm F#m F#m Bm Em F#m Bm'.split()
    for i, c in enumerate(B):
        if c == '-': continue
        c = CH[c]; at = t + i*3*b; s.play('z', pizz_c(), c[0], at, None, 60, .62, .2)
        for j in ((2,) if i < 16 else (1, 2)): s.play('z', pizz_c(), up(c[1 + j % 2], 1), at + j*b, None, 40, .32, -.1)
    line(s, 'c', clarinet, [('b3',2*b),('d4',b),('f#4',3*b),('e4',b),('d4',b),('c#4',b),('b3',3*b)], t + 12*b, .5, .3, .1, .5); line(s, 'c', clarinet, [('g3',2*b),('b3',b),('e4',3*b),('d4',2*b),('c#4',4*b)], t + 33*b, .45, .3, .1, .6)
    pluck(s, 'k', kalimba, [('b4',b),('d5',b),('f#5',b),('e5',2*b),('d5',b),('c#5',3*b)], t + 48*b, .45, -.3, 45); line(s, 'c', clarinet, [('b3',2*b),('d4',b),('f#4',3*b),('g4',b),('f#4',b),('e4',b),('d4',3*b),('c#4',3*b),('b3',6*b)], t + 69*b, .5, .3, .1, 1)
    return s.mix({'z':dict(dry=.5, wet=.22, rt=2.2), 'k':dict(dry=.4, wet=.35, rt=3, lp=5500), 'c':dict(dry=.35, wet=.35, rt=3, lp=3000)}, -23, .1, 3)
if __name__ == '__main__':
    Song.scale = {2, 4, 6, 7, 9, 11, 1}
    for k in sys.argv[1:] or ['green', 'table', 'forge', 'hill', 'sneak']:
        x = globals()[k](); p = f'{HERE}/friends/home_{k}.mp3'
        subprocess.run(['ffmpeg', '-y', '-v', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-map_metadata', '-1', '-b:a', '160k', p], input=x.astype('f4').tobytes(), check=True); print(p, len(x)/SR)
