"""The End's pieces. Each is written out by hand and played by engine.py on recorded instruments.

One idea runs through all of them: five notes, the First's call (1 5 4 2 1, "D A G E D"). A biome bends it: slow piano in
the Wastes, upside down on the Inverted Shelf, on glass over the Crystal Shelf, horns where a dragon lives.
Every piece keeps to one seven-note scale, named by its shift from C major (KEY), so the short creature and item phrases
(at the end of this file), written on the white notes, can be tuned to whatever is playing and never clash.
"""
import sys, functools
from engine import *

V = lambda s, **k: functools.lru_cache(None)(lambda: Inst(s, **k))
piano, soft = V('UprightPiano.xrni'), V('VSUpright1.xrni')
harp, glock, marimba, tubular = V('Harp.xrni'), V('Glockenspiel.xrni'), V('Marimba.xrni'), V('TubularBells.xrni')
glass = V('Glass/Glass-SFZ+FLAC-20191227/Glass-20191227.sfz')
kalimba = V('Kalimba/Kalimba-SFZ-20190723/Kalimba-20190723.sfz')
violins, violas, cellos, bass = V('ViolinEnsSusVib-Quiet.xrni'), V('ViolaEnsSusVib-Quiet.xrni'), V('CelloEnsSusVib-Quiet.xrni'), V('ContrabassSusVB-Quiet.xrni')
violin, trem_v, trem_c, trem_a = V('SViolinVib-Quiet.xrni'), V('ViolinEnsTrem.xrni'), V('CelloEnsTrem.xrni'), V('ViolaEnsTrem.xrni')
flute, oboe, clarinet, bassoon = V('FluteSusNV.xrni'), V('OboeSusNV.xrni'), V('ClarinetSus.xrni'), V('BassoonSus.xrni')
horn, mute_horn, trombone, tuba = V('FHornSus.xrni'), V('FHornMute.xrni'), V('TromboneSus.xrni'), V('TubaSus.xrni')
organ, pedal = V('OrganQuiet.xrni'), V('OrganQuietPedal.xrni')
timpani = V('Timpani.xrni', roots={36: 41.47, 44: 46.79, 48: 49.49, 51: 52.43, 53: 54.6})  # the drums were not tuned to their keys
timp_roll = V('TimpaniRolls.xrni', roots={36: 41.95, 44: 46.6, 48: 49.2, 51: 52.4, 53: 54.2})
spic_c, spic_a, spic_v, spic_b = V('CelloEnsSpic.xrni'), V('ViolaEnsSpic.xrni'), V('ViolinEnsSpic.xrni'), V('ContrabassSpic.xrni')
pizz_c, pizz_b, pizz_v = V('CelloEnsPizz.xrni'), V('ContrabassPizz.xrni'), V('ViolinEnsPizz.xrni')

def strings(s, bus, notes, at, dur, gain=1.0, a=2.5, r=3.0, peak=0.5):
    """A chord on the string sections, each voice on the section it suits, swelling and falling."""
    for i, q in enumerate(notes):
        m = n(q); ins = bass if m < 43 else cellos if m < 57 else violas if m < 67 else violins
        s.play(bus, ins(), m, at + 0.12 * i, dur, 40, gain, {bass: 0.25, cellos: 0.35, violas: 0.1, violins: -0.35}[ins], a=a, r=r,
               shape=((0, 0.55), (peak, 1), (1, 0.45)))

def line(s, bus, inst, notes, at, gain=1.0, p=0.0, a=0.12, r=0.5, over=0.15, vel=50, **k):
    """A melody: (note, seconds) one after another, lightly overlapped; None rests."""
    for q, d in notes:
        if q is not None: s.play(bus, inst(), q, at, d + over, vel, gain, p, a=a, r=r, loose=0.02, shape=((0, 0.7), (0.4, 1), (1, 0.6)), **k)
        at += d
    return at

def pluck(s, bus, inst, notes, at, gain=1.0, p=0.0, vel=50, **k):
    """Struck notes left to ring: (note or chord, seconds to the next[, gain])."""
    for q, d, *g in notes:
        for i, one in enumerate(q if isinstance(q, (list, tuple)) else [q]):
            if one is not None: s.play(bus, inst(), one, at + i * 0.035, None, vel, gain * (g[0] if g else 1), p + s.rng.uniform(-0.12, 0.12), **k)
        at += d
    return at

def cloud(inst, notes, seconds, seed=1, k=9, vel=90, win=0.4, **kw):
    """A phrase slowed until it is weather: each note melts into the next over the whole length."""
    L = seconds / k; step = L / (len(notes) + 0.6); tmp = Song(L + 1, seed)
    for i, q in enumerate(notes):
        x = tmp.play('x', inst(), q, i * step, step * 1.7, vel, 1, tmp.rng.uniform(-0.7, 0.7), a=step * 0.3, r=step * 0.7, loose=0, **kw)
    x = tmp.b('x')[:int(L * SR)]; e = np.sqrt(uniform_filter1d((x ** 2).mean(1), int(step * SR), mode='nearest')); x = x * (0.1 / np.maximum(e, e.max() * 0.1))[:, None]
    return stretch(x, k, win, seed)

def lay(s, bus, x, at, gain, up=6, down=8):
    e = np.ones(len(x)); a, z = int(up * SR), int(down * SR); e[:a] = np.linspace(0, 1, a) ** 1.5; e[-z:] = np.linspace(1, 0, z) ** 1.5
    s.add(bus, x * e[:, None], at, gain)

TRACKS = {}
def track(name, key, title, **moods):
    """key: semitones from C major (or A minor, D dorian...) to this piece's scale. moods: where it plays, by weight."""
    def wrap(f): TRACKS[name] = (f, key, title, moods); return f
    return wrap

# ------------------------------------------------------------------------------------------------ the Wastes

@track('wastes_far_shore', 0, 'Far Shore', wastes=4, ribbons=1, obsidian=1, margin=1, withered=2, inverted=1)
def far_shore():
    # A lone old piano, played slowly by someone who has all the time there is. D dorian.
    s = Song(172, 11)
    lay(s, 'far', cloud(soft, ['d3', 'a3', 'e4', 'd4', 'a4'], 86, 2, 11), 0, 0.5, 10, 14)
    lay(s, 'far', cloud(soft, ['g2', 'd3', 'b3', 'a3', 'e4'], 60, 3, 11), 62, 0.45, 14, 14)
    lay(s, 'far', cloud(soft, ['d3', 'a3', 'f4', 'e4', 'c5'], 66, 4, 11), 104, 0.5, 14, 16)
    P = lambda notes, at, g=1.0: pluck(s, 'piano', soft, notes, at, g, 0.0, 100)
    P([('d4', 2.3), ('a4', 2.9), ('g4', 1.5), ('e4', 3.9), (['d3', 'd4'], 6.2)], 7)
    P([('d4', 2.1), ('a4', 2.6), ('c5', 1.7), ('b4', 2.0), ('g4', 4.4), (['a2', 'e4'], 6.0, .9)], 26)
    P([(['f3', 'a4'], 3.1), ('g4', 1.4), ('e4', 3.4), (['c3', 'g3', 'd4'], 5.6, .85)], 48)
    P([(['g2', 'd3'], 2.4, .8), ('b4', 2.6), ('a4', 1.6), ('d5', 3.8), (['e3', 'g4'], 5.4), ('e4', 2.0, .7), ('d4', 5.0, .75)], 65)
    P([(['d2', 'a2'], 1.9, .8), ('d4', 2.0), ('a4', 2.4), ('g4', 1.3), ('e5', 3.6), (['f3', 'c5'], 2.6), ('a4', 3.4), (['g3', 'b4'], 2.2), ('g4', 5.0)], 92)
    P([(['a2', 'e3'], 2.2, .8), ('c5', 2.1), ('a4', 1.7), ('e4', 5.2, .85), (['d3', 'a3'], 2.6, .8), ('a4', 3.3), ('g4', 1.8, .85), ('e4', 4.2, .7), (['d2', 'd4'], 8, .7)], 122)
    for at, q in ((16, 'a5'), (43.5, 'e6'), (60, 'd6'), (86, 'a5'), (117.5, 'b5'), (139, 'e6'), (158, 'd6')): s.play('glass', piano(), q, at, None, 30, 0.22, s.rng.uniform(-.6, .6))
    return s.mix({'piano': dict(dry=.55, wet=.5, rt=6.5, dark=2500, lp=2600, hp=55), 'far': dict(dry=.25, wet=.35, rt=7, lp=2400), 'glass': dict(dry=.1, wet=.6, rt=8, hp=500)}, -24, 3, 10)

# ------------------------------------------------------------------------------------------------ a living domain

@track('domain_what_sleeps', -2, 'What Sleeps Here', domain=4, grove=2, roost=1)
def what_sleeps():
    # Low strings breathing in and out like something very large, and the call far off on horns. C dorian.
    s = Song(186, 21)
    ch = [(['c2', 'g2', 'eb3', 'bb3'], 11), (['ab1', 'eb2', 'c3', 'g3'], 11), (['bb1', 'f2', 'd3', 'a3'], 11), (['c2', 'g2', 'd3', 'g3'], 13)]
    ch[1] = (['f1', 'c2', 'a2', 'eb3'], 11)
    at = 3
    for rnd, g in ((0, .75), (1, 1.0), (2, 1.0)):
        for i, (c, d) in enumerate(ch):
            c = c + ([] if rnd == 0 else [['d4', 'c4', 'f4', 'eb4'][i]]) + ([] if rnd < 2 else [['g4', 'a4', 'bb4', 'g4'][i]])
            strings(s, 'str', c, at, d + 1.0, g * .62, 3.2, 4.0, 0.45); at += d
    strings(s, 'str', ['c2', 'g2', 'c3', 'g3'], at, 20, .7, 4, 10, .25)
    H = lambda notes, t, g: line(s, 'horn', horn, notes, t, g, -.25, .35, 1.1, .3, 30)
    H([('c3', 2.6), ('g3', 3.0), ('f3', 1.5), ('d3', 3.6), ('c3', 5.5)], 38, .7)
    H([('c3', 2.4), ('g3', 2.6), ('bb3', 1.6), ('a3', 1.8), ('f3', 5.0)], 73, .8)
    line(s, 'horn', horn, [('g3', 2.0), ('f3', 1.4), ('eb3', 2.0), ('d3', 5.4)], 84.5, .7, .2, .35, 1.1, .3, 30)
    H([('c3', 2.4), ('g3', 2.6), ('c4', 2.0), ('bb3', 1.4), ('g3', 4.2), (None, 2), ('f3', 1.6), ('d3', 2.2), ('c3', 7)], 108, .9)
    line(s, 'vc', cellos, [('eb3', 3.2), ('d3', 2.2), ('g3', 5.6), ('f3', 2.4), ('eb3', 2.2), ('c3', 6.4)], 50, .5, .3, .6, 1.2, .4)
    line(s, 'vc', cellos, [('g3', 3.2), ('bb3', 2.4), ('a3', 5.2), ('f3', 2.2), ('g3', 2.6), ('d3', 6.0)], 134, .5, .3, .6, 1.2, .4)
    for t, q, g in ((2, 'c3', .4), (37, 'c3', .55), (60, 'g2', .4), (83, 'c3', .6), (107, 'c3', .75), (129, 'g2', .5), (150, 'c3', .5)):
        s.play('drum', timpani(), n(q) , t, None, 25, g, .1)
    for t, g in ((26, .25), (71, .35), (105, .45), (147, .25)): s.play('roll', timp_roll(), 'g2', t, 5.0, 30, g, 0, a=3.2, r=2)
    s.play('low', pedal(), 'c2', 0, 178, 40, .35, 0, a=9, r=14)
    return s.mix({'str': dict(dry=.5, wet=.45, rt=5.5, dark=2800, lp=5200), 'horn': dict(dry=.12, wet=.6, rt=8, dark=2200, lp=2600), 'vc': dict(dry=.4, wet=.5, rt=6, lp=4500),
                  'drum': dict(dry=.15, wet=.6, rt=8, dark=1500, lp=900), 'roll': dict(dry=.1, wet=.5, rt=7, lp=600), 'low': dict(dry=.6, wet=.2, lp=400)}, -23, 3, 12)

# ------------------------------------------------------------------------------------------------ the Crystal Shelf

@track('shelf_held_in_air', 2, 'Held in Air', shelf=4, halo=1, crystal_cave=2, lantern_cave=1)
def held_in_air():
    # Glass, thumb piano and small bells turning at three speeds that never quite line up. D major, resting on G.
    s = Song(168, 31); rng = s.rng
    loops = [(glass, ['a5', 'd5', 'e5', 'b5', 'f#5'], 7.3, .42, -.5, 4), (kalimba, ['d4', 'a4', 'e4', 'f#4', 'b4', 'a4'], 5.9, .55, .3, 14), (glock, ['f#6', 'd6', 'a5', 'e6'], 11.7, .2, .55, 22),
             (harp, ['g3', 'd4', 'b4', 'e4'], 9.1, .5, -.15, 34)]
    for inst, notes, gap, g, p, start in loops:
        t, i = start, 0
        while t < 142:
            q = n(notes[i % len(notes)]); s.play('bell', inst(), q, t, None, 50, g * rng.uniform(.65, 1), p, loose=.1)
            if rng.random() < .33: s.play('bell', inst(), n(notes[(i + 2) % len(notes)]), t + rng.choice([.45, .9, 1.35]), None, 40, g * .6, -p, loose=.05)
            t += gap * rng.uniform(.5, .62); i += 1
            if i % 7 == 0: t += gap * .8
    for t, c, d in ((0, ['g3', 'd4', 'a4'], 22), (20, ['b3', 'e4', 'a4'], 20), (38, ['g3', 'd4', 'f#4'], 22), (58, ['e3', 'b3', 'g4'], 20), (76, ['a3', 'e4', 'f#4', 'c#5'], 20), (94, ['g3', 'd4', 'a4', 'e5'], 24), (116, ['b3', 'f#4', 'a4'], 20), (134, ['g3', 'd4', 'a4'], 26)):
        strings(s, 'air', c, t, d, .3, 6, 7)
    for t, g in ((46, .5), (100, .6)): line(s, 'fl', flute, [('d5', 2.6), ('a5', 3.2), ('g5', 1.5), ('e5', 4.2), ('d5', 6)], t, g * .5, -.2, .4, 1.4, .25)
    lay(s, 'haze', cloud(glass, ['d5', 'a5', 'e5', 'b5', 'g5'], 150, 5, 14), 8, .32, 20, 25)
    return s.mix({'bell': dict(dry=.35, wet=.5, rt=7, dark=5000, hp=120, shimmer=.12), 'air': dict(dry=.3, wet=.5, rt=8, lp=3800), 'fl': dict(dry=.12, wet=.6, rt=8, lp=4000), 'haze': dict(dry=.2, wet=.4, rt=8, lp=5000)}, -24, 2, 12)

# ------------------------------------------------------------------------------------------------ the Void Kelp Forest

@track('kelp_slow_water', -4, 'Slow Water', kelp=4, fen=2, grotto=2, duskcap=1, shoals=1, waters=1)
def slow_water():
    # Everything sways: harp rising and sinking under a solo violin that takes long bows. F minor (Ab major).
    s = Song(170, 41); beat = 1.02
    bars = ['f2 c3 ab3 c4 g4 c4 ab3 c3', 'db2 ab2 f3 c4 eb4 c4 f3 ab2', 'eb2 bb2 g3 bb3 f4 bb3 g3 bb2', 'c2 g2 eb3 bb3 d4 bb3 eb3 g2'.replace('d4', 'eb4'),
            'f2 c3 ab3 eb4 g4 eb4 ab3 c3', 'bb1 f2 db3 ab3 c4 ab3 db3 f2', 'db2 ab2 f3 c4 g4 c4 f3 ab2', 'eb2 bb2 ab3 bb3 f4 bb3 g3 bb2']
    t = 4.0; k = 0; starts = []
    while t < 150:
        starts.append(t); bar = bars[k % 8].split(); lean = 1 + .05 * np.sin(k * .8)
        for i, q in enumerate(bar):
            if not (k < 2 and i > 4): s.play('harp', harp(), q, t + i * beat * lean * .92, None, 45, (.62 if i == 0 else .4) * (.75 + .25 * np.sin(np.pi * i / 7)), -.35 + i * .1, loose=.035)
        t += 8 * beat * lean * .92 + (.7 if k % 4 == 3 else 0); k += 1
    B = lambda i: starts[i]
    line(s, 'vn', violin, [('c5', 5.2), ('ab4', 2.6), ('g4', 7), (None, 1.5), ('f4', 2.4), ('c5', 3.4), ('bb4', 1.8), ('g4', 2.6), ('f4', 6.5)], B(4), .5, .15, .5, 1.2, .3)
    line(s, 'vn', violin, [('eb5', 4.4), ('c5', 3.2), ('db5', 2.4), ('c5', 5.4), (None, 1.4), ('ab4', 3), ('bb4', 2.2), ('c5', 7.4)], B(9), .55, .15, .5, 1.2, .3)
    line(s, 'vn', violin, [('f4', 2.4), ('c5', 3.4), ('bb4', 1.8), ('g4', 2.6), ('ab4', 3.2), ('f4', 8)], B(15), .45, .15, .5, 1.4, .3)
    for i, c in ((2, ['eb3', 'bb3', 'g4']), (4, ['f3', 'c4', 'ab4']), (6, ['db3', 'ab3', 'f4']), (8, ['f3', 'c4', 'g4']), (10, ['eb3', 'bb3', 'f4']), (12, ['f3', 'c4', 'ab4']), (14, ['db3', 'ab3', 'f4']), (16, ['f3', 'c4', 'g4'])):
        if i < len(starts): strings(s, 'str', c, B(i), 13, .3, 4.5, 6)
    lay(s, 'deep', cloud(cellos, ['f2', 'c3', 'g3', 'ab3'], 165, 6, 12), 2, .4, 14, 25)
    return s.mix({'harp': dict(dry=.45, wet=.42, rt=5, dark=3500, lp=6000), 'vn': dict(dry=.22, wet=.55, rt=6.5, lp=4800), 'str': dict(dry=.3, wet=.5, rt=7, lp=3200), 'deep': dict(dry=.35, wet=.3, lp=900)}, -23.5, 2, 13)

@track('waters_hanging', -3, 'Hanging Water', waters=6, deep=1, kelp=1)
def hanging_water():
    # Lakes with no bed and no shore: harp drops that fall upward, glass under them, and a horn from below. F# minor.
    s = Song(176, 121); drops = [['f#3', 'c#4', 'g#4', 'a4'], ['d3', 'a3', 'e4', 'f#4', 'c#5'], ['e3', 'b3', 'g#4'], ['b2', 'f#3', 'c#4', 'd4', 'a4'], ['f#3', 'c#4', 'e4', 'b4']]
    t = 5.0; i = 0
    while t < 158:
        d = drops[i % 5]; gap = .55 + .25 * np.sin(i * 1.7)
        for j, q in enumerate(d): s.play('h', harp(), q, t + j * gap * (1 - .09 * j), None, 40, .5 + .06 * j, -.4 + .2 * j, loose=.04)
        if i % 3 == 1: s.play('g', glass(), n(d[-1]) + 12, t + len(d) * gap + .4, 5, 60, .28, .3, a=1.2, r=3)
        t += 8.6 + 2.4 * np.sin(i * 2.3); i += 1
    lay(s, 'w', cloud(violas, ['f#3', 'a3', 'c#4', 'b3', 'f#3'], 168, 122, 14), 3, .22, 18, 25); lay(s, 'w', cloud(cellos, ['f#2', 'd2', 'e2', 'f#2'], 168, 123, 14), 3, .4, 14, 25)
    for at, m in ((38, [('f#3', 4), ('c#4', 5), ('b3', 2.4), ('g#3', 5), ('f#3', 8)]), (92, [('c#4', 4), ('e4', 5), ('d4', 2.4), ('a3', 9)]), (128, [('f#3', 4), ('c#4', 5), ('b3', 2.4), ('g#3', 5), ('f#3', 9)])): line(s, 'hn', horn, m, at, .34, .1, .8, 2, .4, 30)
    return s.mix({'h': dict(dry=.34, wet=.55, rt=8, dark=3600, lp=5000), 'g': dict(dry=.15, wet=.55, rt=9, lp=4200), 'w': dict(dry=.25, wet=.4, rt=8, lp=1600), 'hn': dict(dry=.05, wet=.65, rt=9, dark=2200, lp=2000)}, -25, 2, 14)

# ------------------------------------------------------------------------------------------------ the Hushed Shoals

@track('bones_still_breathing', 2, 'Still Breathing', bones=6, deep=1, withered=1)
def still_breathing():
    # A great chest that fills and empties: low strings and horn swell for eleven seconds and let go, and in each breath's gap a
    # few dry piano and kalimba notes run up the spine, tail to skull. B minor, and D for a while in the middle.
    s = Song(184, 131)
    breaths = [('b1', 'f#2', 'd3', 'b3'), ('g1', 'd2', 'b2', 'f#3'), ('a1', 'e2', 'c#3', 'a3'), ('b1', 'f#2', 'd3', 'c#4'), ('d2', 'a2', 'f#3', 'd4'), ('g1', 'd2', 'b2', 'a3'), ('e2', 'b2', 'g3', 'd4'), ('f#1', 'c#2', 'b2', 'f#3'), ('b1', 'f#2', 'd3', 'b3')]
    spine = ['b2', 'd3', 'f#3', 'a3', 'b3', 'd4', 'e4', 'f#4', 'a4']
    for i, c in enumerate(breaths):
        t = 5 + i * 18.4
        for j, q in enumerate(c):
            s.play('br', (bass if n(q) < 36 else cellos if n(q) < 57 else violas)(), q, t + .25 * j, 10.5, 40, .55, (-.25, .2, -.1, .35)[j], a=4.6, r=5, shape=((0, .15), (.55, 1), (1, .2)))
        s.play('hn', horn(), n(c[2]), t + 3.2, 5.5, 30, .22, -.35, a=2.4, r=3.5)
        if i in (2, 4, 6): s.play('hn', mute_horn(), n(c[3]) + 7, t + 5.5, 4.5, 30, .18, .45, a=2, r=3)
        # the light goes up the bones, a little quicker each time it is tried
        run = spine[: 5 + i % 5]
        for j, q in enumerate(run):
            at = t + 11.2 + j * (.62 - .02 * i)
            s.play('sp', (soft if j % 2 else kalimba)() if n(q) >= 59 else soft(), q, at, None, 60, .34 + .03 * j, -.6 + 1.2 * j / 9, loose=.03)
        if i % 3 == 2: s.play('gl', glass(), n(run[-1]) + 12 if n(run[-1]) + 12 >= 70 else 74, t + 11.4 + len(run) * .6, 6, 60, .22, .5, a=.8, r=4)
    line(s, 'fl', clarinet, [('f#4', 3.2), ('e4', 1.6), ('d4', 3.2), ('b3', 6)], 81, .3, .1, .5, 1.6, .3); line(s, 'fl', clarinet, [('a4', 3.2), ('f#4', 1.6), ('e4', 2.4), ('c#4', 2.4), ('d4', 7)], 100, .3, .1, .5, 1.6, .3)
    s.add('air', wind(182, 90, 380, 131), 0, .5)
    return s.mix({'br': dict(dry=.35, wet=.45, rt=7, lp=1500), 'hn': dict(dry=.15, wet=.6, rt=8, lp=1800), 'sp': dict(dry=.3, wet=.5, rt=6, lp=3400, hp=80), 'gl': HALL, 'fl': dict(dry=.15, wet=.55, rt=8, lp=2400), 'air': dict(dry=.4, wet=.1)}, -25.5, 1, 14)

@track('deep_hushed', 0, 'Under the Hush', hushed=4, deep=3, heart_cave=1, obsidian=1, bones=1)
def under_the_hush():
    # Hardly music: bowed dark, a cracked bell a long way down, one note answered minutes later. E phrygian.
    s = Song(176, 51)
    lay(s, 'dark', cloud(bass, ['e2', 'b1', 'f2', 'e2'], 170, 7, 16, win=.6), 0, .5, 12, 20)
    lay(s, 'mid', cloud(trem_c, ['e3', 'b3', 'f3', 'c4'], 90, 8, 14, win=.5), 36, .32, 25, 25)
    lay(s, 'mid', cloud(clarinet, ['b3', 'e4', 'c4', 'f4'], 70, 9, 12, win=.5), 100, .3, 22, 22)
    for t, q, g in ((11, 'e3', .7), (41, 'b3', .45), (70, 'e3', .7), (77, 'f3', .3), (112, 'c4', .4), (131, 'e3', .7)): s.play('bell', tubular(), q, t, None, 60, g, s.rng.uniform(-.3, .3), slow=1)
    for t, q, d in ((24, 'e2', 9), (58, 'f2', 8), (66.5, 'e2', 10), (104, 'c2', 9), (113.5, 'b1', 7), (121, 'e2', 14)): s.play('bow', bass(), q, t, d, 45, .7, .2, a=3, r=4, shape=((0, .3), (.55, 1), (1, .3)))
    line(s, 'voice', mute_horn, [('e3', 3.4), ('b3', 4.2), ('a3', 1.9), ('f3', 5.2), ('e3', 7)], 80, .45, -.4, .8, 2, .3, 30)
    line(s, 'voice', bassoon, [('b2', 4), ('c3', 2.2), ('b2', 7)], 142, .4, .45, .8, 2, .3, 30)
    for t in (18, 52, 91, 126, 151): 
        x = stretch(soft().note(n('b1') + s.rng.integers(0, 2) * 5, 3, 60)[::-1], 2, .3, int(t)); s.add('rev', x, t, .35, s.rng.uniform(-.6, .6))
    return s.mix({'dark': dict(dry=.6, wet=.4, rt=7, dark=1200, lp=700), 'mid': dict(dry=.25, wet=.5, rt=9, dark=1800, lp=1500), 'bell': dict(dry=.05, wet=.6, rt=11, dark=1600, lp=1300),
                  'bow': dict(dry=.4, wet=.4, rt=7, lp=900), 'voice': dict(dry=.08, wet=.65, rt=10, dark=1600, lp=1500), 'rev': dict(dry=.1, wet=.5, rt=9, lp=900)}, -27, 5, 16, low=28)

# ------------------------------------------------------------------------------------------------ the sky

@track('sky_unchained', 2, 'Unchained', sky=4, roost=3, halo=3, cradle=3, shoals=3)
def unchained():
    # The finale of the journey: the call opened out, the first piece with real daylight in it. D major, lydian G.
    s = Song(196, 61)
    prog = [(['d3', 'a3', 'e4', 'f#4'], 10), (['g2', 'd3', 'b3', 'f#4'], 10), (['a2', 'e3', 'b3', 'e4'], 10), (['b2', 'f#3', 'a3', 'e4'], 10)]
    top = [['a4', 'b4', 'c#5', 'd5'], ['d5', 'd5', 'e5', 'f#5'], ['a5', 'b5', 'a5', 'f#5'], ['a4', 'b4', 'e5', 'd5']]
    t = 14
    for r in range(4):
        for i, (c, d) in enumerate(prog):
            strings(s, 'str', c + [top[r][i]] + ([['e5', 'f#5', 'e5', 'a4'][i]] if r == 2 else []), t, d + 1.2, (.42, .55, .72, .45)[r], 2.8, 3.6, .55); t += d
    strings(s, 'str', ['d2', 'a2', 'd3', 'a3', 'f#4', 'a4'], t, 12, .5, 3, 8, .2)
    lay(s, 'halo', cloud(violins, ['d5', 'a5', 'e5', 'f#5'], 60, 10, 12, win=.3), 0, .4, 12, 22)
    lay(s, 'halo', cloud(violins, ['a5', 'b5', 'e5', 'd6'], 80, 11, 12, win=.3), 90, .32, 25, 30)
    call = [('d3', 2.4), ('a3', 3.0), ('g3', 1.4), ('e3', 3.2), ('d3', 5)]
    line(s, 'horn', horn, call, 34, .7, -.2, .3, 1.2, .3, 40)
    line(s, 'horn', horn, [('d3', 2.2), ('a3', 2.6), ('d4', 2.6), ('c#4', 1.3), ('a3', 4.6), (None, 1.2), ('b3', 2.2), ('a3', 1.3), ('e3', 5)], 74, .85, -.2, .3, 1.2, .3, 50)
    line(s, 'horn', horn, [('a3', 2.2), ('e4', 2.8), ('d4', 1.4), ('b3', 3.4), ('a3', 5.5)], 114, .9, -.2, .3, 1.2, .3, 60)
    line(s, 'horn', trombone, [('d3', 2.2), ('a3', 2.8), ('g3', 1.4), ('e3', 3.4), ('f#3', 6)], 114.05, .45, .25, .4, 1.2, .3, 30)
    line(s, 'fl', flute, [('f#5', 2.2), ('e5', 1.2), ('d5', 2.4), ('a5', 5.6), (None, 1.5), ('g5', 1.4), ('e5', 2), ('d5', 6)], 134.5, .42, .25, .3, 1.2, .2)
    line(s, 'vn', violin, [('d5', 2.4), ('a5', 3.0), ('g5', 1.4), ('e5', 3.2), ('d5', 8)], 160, .4, .1, .5, 2, .3)
    for r, g in ((1, .28), (2, .4), (3, .25)):  # harp climbing under each chord
        for i, up in enumerate((['d3', 'a3', 'd4', 'e4', 'f#4', 'a4', 'd5'], ['g2', 'd3', 'b3', 'd4', 'f#4', 'a4', 'b4'], ['a2', 'e3', 'a3', 'c#4', 'e4', 'a4', 'b4'], ['b2', 'f#3', 'a3', 'd4', 'e4', 'f#4', 'a4'])):
            for j, q in enumerate(up): s.play('harp', harp(), q, 14 + 40 * r + 10 * i + j * .62, None, 50, g * (1 if j else 1.3), -.4 + j * .12, loose=.03)
    for at, g in ((93.5, .4), (112, .5)): s.play('roll', timp_roll(), 'a2', at - 4, 5, 40, g, 0, a=4, r=2.5)
    return s.mix({'str': dict(dry=.45, wet=.48, rt=5.5, dark=4200, lp=7500), 'halo': dict(dry=.2, wet=.45, rt=8, dark=5000, hp=300), 'horn': dict(dry=.16, wet=.6, rt=7, dark=2800, lp=3800), 'fl': dict(dry=.2, wet=.55, rt=7),
                  'vn': dict(dry=.18, wet=.6, rt=8, lp=5500), 'harp': dict(dry=.35, wet=.45, rt=6), 'roll': dict(dry=.12, wet=.5, rt=7, lp=700)}, -22.5, 3, 12)

# ------------------------------------------------------------------------------------------------ alone
# Rowen, 2026-12-22: "in some cases a bit more End, a bit more alone". These leave most of the room empty.

@track('alone_no_one_here', 0, 'No One Here', wastes=4, ribbons=2, withered=2, margin=1, obsidian=1)
def no_one_here():
    # One note at a time, each let go completely before the next. An old tape of a piano. A minor.
    s = Song(188, 71)
    for q, t in (('a4', 6), ('e4', 14.5), ('g4', 24), ('a3', 35), ('e5', 50), ('d5', 53.4), ('a4', 58), ('e4', 71), ('c5', 87), ('b4', 90.6), ('e4', 97), ('a3', 112), ('a4', 126), ('g4', 129.2), ('e4', 134), ('d4', 141), ('a3', 152)):
        s.play('p', soft(), q, t, None, 100, 1, 0)
    for q, t in (('a3', 31), ('e4', 67), ('a3', 108), ('d4', 137)): s.add('rev', soft().note(n(q), 4, 100, r=.5)[::-1], t, .5, s.rng.uniform(-.5, .5))
    lay(s, 'void', cloud(bass, ['a1', 'e2', 'a1', 'g1', 'a1'], 180, 71, 16, win=.7), 2, .22, 20, 25); s.add('air', wind(186, seed=71), 0, .5)
    return s.mix({'p': dict(dry=.3, wet=.65, rt=9, dark=1900, lp=2100, hp=60, wow=14), 'rev': dict(dry=.1, wet=.5, rt=9, lp=1500, wow=14), 'void': dict(dry=.5, wet=.3, lp=420), 'air': dict(dry=.3, wet=.3, lp=700)}, -27, 4, 14)

@track('alone_far_from_the_portal', -3, 'Far From the Portal', wastes=2, ribbons=2, shelf=1, shoals=2, margin=1)
def far_from_the_portal():
    # The top of the piano only, very soft, with the hall answering. A major, never landing on it.
    s = Song(172, 72)
    pluck(s, 'p', soft, [('e5', 3.4), ('b5', 4.2), ('a5', 2.2), ('f#5', 9)], 7, .8, .1, 40)
    pluck(s, 'p', soft, [('e5', 3.0), ('b5', 3.8), ('c#6', 6.5), ('g#5', 10)], 32, .8, -.1, 40)
    pluck(s, 'p', soft, [('f#5', 3.2), ('e5', 11)], 62, .7, .1, 40)
    pluck(s, 'p', soft, [(['a3', 'e4'], 3.6, .7), ('b5', 4), ('a5', 2.4), ('f#5', 4), ('e5', 11)], 82, .85, 0, 40)
    pluck(s, 'p', soft, [('c#5', 4), ('b4', 4.5), ('f#5', 10)], 114, .75, .15, 40); pluck(s, 'p', soft, [('e5', 5), ('b5', 14)], 138, .6, 0, 40)
    for t, q, d in ((45, 'e5', 14), (92, 'b4', 16), (126, 'e5', 18)): s.play('v', violin(), q, t, d, 40, .28, .3, a=5, r=6)
    s.add('air', wind(170, 300, 1200, 72), 0, .35)
    return s.mix({'p': dict(dry=.22, wet=.65, rt=9.5, dark=3000, lp=3400, hp=90, shimmer=.1), 'v': dict(dry=.06, wet=.6, rt=10, lp=3000), 'air': dict(dry=.25, wet=.3, lp=1100)}, -27, 4, 13)

@track('alone_the_long_dark', 3, 'The Long Dark', wastes=1, deep=2, obsidian=2, withered=2, hushed=1, heart_cave=1)
def the_long_dark():
    # The call played backwards inside a drone; it surfaces three times and is never finished. C minor.
    s = Song(196, 73)
    lay(s, 'void', cloud(cellos, ['c2', 'g2', 'c3', 'bb2', 'g2'], 190, 73, 15, win=.7), 0, .5, 18, 24); lay(s, 'void', cloud(tuba, ['c2', 'c2', 'ab1', 'c2'], 170, 74, 15, win=.7), 12, .3, 25, 30)
    for t0, notes in ((22, ['c4', 'd4', 'f4', 'g4']), (78, ['c4', 'd4', 'f4', 'g4', 'c5']), (134, ['g3', 'bb3', 'c4'])):
        for i, q in enumerate(notes): s.add('rev', soft().note(n(q), 4.2, 100, r=.4)[::-1], t0 + i * 3.7, .85, -.4 + .22 * i); s.add('rev', cellos().note(n(q), 3.4, 40, a=.2, r=1.5)[::-1], t0 + i * 3.7 + .7, .3, .4 - .2 * i)
    for t, q in ((58, 'c2'), (118, 'ab1'), (164, 'c2')): s.play('b', piano(), q, t, None, 40, .9)
    s.add('air', wind(192, 120, 500, 73), 0, .7)
    return s.mix({'void': dict(dry=.45, wet=.4, rt=8, dark=1200, lp=520), 'rev': dict(dry=.15, wet=.6, rt=10, dark=2000, lp=2200, wow=12), 'b': dict(dry=.2, wet=.5, rt=9, lp=500), 'air': dict(dry=.4, wet=.3, lp=600)}, -26.5, 6, 18, low=30)

@track('wastes_old_light', -2, 'Old Light', wastes=3, ribbons=1, margin=1, obsidian=1)
def old_light():
    # One cello, talking to itself, with rests long enough to think it has stopped. G minor.
    s = Song(184, 74); C = lambda notes, t, g=.75: line(s, 'c', cellos, notes, t, g, .1, .35, 1.0, .35)
    C([('g2', 4.2), ('d3', 5), ('c3', 2.2), ('a2', 3.4), ('g2', 7)], 8); C([('bb2', 3), ('d3', 2.6), ('f3', 5.4), ('d3', 7)], 44)
    C([('g3', 5.4), ('f3', 2.2), ('d3', 3.4), ('c3', 2), ('d3', 8)], 74); C([('g2', 4), ('d3', 4.6), ('g3', 4), ('bb3', 6), ('a3', 2.4), ('f3', 3), ('g3', 9)], 108, .85); C([('d3', 4), ('c3', 2.4), ('a2', 3.6), ('g2', 10)], 154, .65)
    lay(s, 'halo', cloud(violas, ['d4', 'g4', 'a4', 'd4'], 170, 74, 16, win=.6), 8, .13, 30, 30); s.add('air', wind(182, seed=74), 0, .45)
    return s.mix({'c': dict(dry=.35, wet=.55, rt=7.5, dark=2600, lp=3600), 'halo': dict(dry=.15, wet=.5, rt=9, lp=2200), 'air': dict(dry=.3, wet=.3, lp=700)}, -25.5, 4, 12)

@track('wastes_long_way', 5, 'The Long Way Round', wastes=2, ribbons=2, inverted=1)
def long_way():
    # Footsteps: low harp, one step at a time, and something calling from the next island. D minor.
    s = Song(180, 75); steps = 'd2 a2 d2 a2 bb1 f2 c2 g2 d2 a2 d2 a2 g1 d2 a1 e2'.split(); t, i = 5, 0
    while t < 158:
        q = steps[i % 16]
        if not 74 < t < 88: s.play('h', harp(), q, t, None, 50, .8 if i % 2 == 0 else .55, -.1); 
        if i % 8 == 5: s.play('h', harp(), ['d4', 'f4', 'e4', 'c4'][i // 8 % 4], t + 1.15, None, 45, .35, .3)
        t += 2.35 * (1 + .05 * np.sin(i)); i += 1
    line(s, 'far', horn, [('d4', 3), ('a4', 4.4), ('g4', 1.8), ('e4', 6)], 40, .4, -.55, .6, 2, .3, 25); line(s, 'far', oboe, [('d4', 3), ('a4', 4.4), ('c5', 2), ('a4', 6)], 76, .3, .6, .6, 2, .3)
    line(s, 'far', horn, [('a3', 3), ('e4', 4), ('d4', 2), ('a3', 7)], 118, .4, -.55, .6, 2, .3, 25)
    lay(s, 'pad', cloud(violas, ['a3', 'd4', 'c4', 'e4', 'd4'], 168, 75, 14, win=.6), 6, .16, 25, 25)
    return s.mix({'h': dict(dry=.4, wet=.45, rt=6, dark=2200, lp=2600), 'far': dict(dry=.02, wet=.6, rt=10, dark=2000, lp=2200), 'pad': dict(dry=.2, wet=.45, rt=8, lp=1800)}, -25.5, 3, 14)

# ------------------------------------------------------------------------------------------------ patches of the Wastes

@track('obsidian_black_glass', 4, 'Black Glass', obsidian=4, deep=1, heart_cave=1)
def black_glass():
    # Struck low strings and a bell that sours as it dies. C# minor.
    s = Song(178, 76)
    for t, c in ((5, ['c#2', 'g#2']), (31, ['c#2', 'a2']), (58, ['f#1', 'c#2']), (84, ['g#1', 'd#2']), (110, ['c#2', 'g#2']), (138, ['a1', 'e2'])):
        s.play('p', piano(), c[0], t, None, 60, 1); s.play('p', piano(), c[1], t + .06, None, 50, .7); s.play('b', tubular(), n(c[0]) + 36, t + 3.4, None, 60, .3, .3, free=True)
        s.play('bow', bass(), c[0], t + 6, 13, 40, .5, .2, a=5, r=6)
    lay(s, 'trem', cloud(trem_a, ['g#3', 'c#4', 'b3', 'd#4', 'c#4'], 165, 76, 12, win=.35), 8, .16, 25, 30)
    for t, a, b in ((20, 'g#4', 'f#4'), (46, 'c#5', 'b4'), (72, 'g#4', 'e4'), (99, 'd#5', 'c#5'), (126, 'g#4', 'f#4'), (153, 'c#5', 'g#4')): pluck(s, 'g', glass, [(n(a) + 12, 1.9), (n(b) + 12, 4)], t, .35, s.rng.uniform(-.5, .5))
    return s.mix({'p': dict(dry=.45, wet=.5, rt=7, dark=1400, lp=1300), 'b': dict(dry=.05, wet=.5, rt=9, lp=1800), 'bow': dict(dry=.35, wet=.4, rt=7, lp=800), 'trem': dict(dry=.15, wet=.5, rt=8, lp=1900), 'g': dict(dry=.12, wet=.55, rt=8, lp=4000)}, -25, 1, 14, low=28)

@track('ribbons_narrow_land', 2, 'Narrow Land', ribbons=4, wastes=1, halo=1)
def narrow_land():
    # A single high line with a drop on either side. B minor.
    s = Song(182, 77); W = lambda notes, t, g=.5: line(s, 'v', violin, notes, t, g, -.1, .6, 1.6, .4)
    s.play('dr', cellos(), 'b2', 2, 84, 40, .4, .3, a=10, r=8); s.play('dr', cellos(), 'g2', 88, 38, 40, .4, .3, a=8, r=8); s.play('dr', cellos(), 'b2', 124, 48, 40, .4, .3, a=8, r=14)
    W([('b4', 6), ('f#5', 7), ('e5', 2.6), ('c#5', 4), ('b4', 9)], 12); W([('d5', 4), ('f#5', 3.6), ('a5', 8), ('f#5', 9)], 52); W([('g5', 5), ('f#5', 3), ('d5', 4), ('b4', 3), ('d5', 10)], 90, .55); W([('b4', 5), ('f#5', 6), ('b5', 6), ('a5', 2.6), ('f#5', 12)], 128)
    for t, q in ((8, 'b3'), (24, 'f#3'), (40, 'b3'), (48, 'd4'), (68, 'f#3'), (88, 'g3'), (104, 'd4'), (124, 'b3'), (140, 'f#3'), (158, 'b3')): s.play('h', harp(), q, t, None, 40, .45, .35)
    s.add('air', wind(180, 250, 1100, 77), 0, .6)
    return s.mix({'v': dict(dry=.12, wet=.6, rt=8.5, dark=4200, lp=4800), 'dr': dict(dry=.35, wet=.4, rt=7, lp=900), 'h': dict(dry=.25, wet=.5, rt=8, lp=2600), 'air': dict(dry=.35, wet=.3, lp=1200)}, -26, 4, 14)

@track('duskcap_under_the_caps', -2, 'Under the Caps', duskcap=4, lantern_cave=1, grove=1)
def under_the_caps():
    # Low clarinet and dull wooden notes, a little warmer than anything outside. G minor.
    s = Song(176, 78); pat = [('g2', 0), ('d3', 1.6), ('bb3', 3.2), ('a3', 5.6)], [('f2', 0), ('c3', 1.6), ('a3', 3.2), ('g3', 5.6)], [('eb2', 0), ('bb2', 1.6), ('g3', 3.2), ('f3', 5.6)], [('d2', 0), ('a2', 1.6), ('f3', 3.2), ('c4', 5.6)]
    for b in range(19):
        for q, d in pat[b % 4][:4 if b % 3 else 3]: s.play('m', marimba(), q, 5 + b * 8.2 + d, None, 40, .5, .25 - .15 * d / 5, loose=.05)
        if b % 2 == 0: s.play('pz', pizz_b(), n(pat[b % 4][0][0]), 5 + b * 8.2, None, 40, .4, .1)
    K = lambda notes, t, g=.5: line(s, 'c', clarinet, notes, t, g, -.2, .25, .9, .2, 40)
    K([('g3', 2.6), ('d4', 3.2), ('c4', 1.6), ('a3', 3), ('g3', 6)], 38); K([('bb3', 2.4), ('d4', 2), ('f4', 4), ('eb4', 1.6), ('c4', 3), ('d4', 6)], 71); K([('g4', 3), ('f4', 1.6), ('d4', 2.8), ('c4', 1.6), ('a3', 2.4), ('bb3', 2), ('g3', 7)], 112)
    for i, c in enumerate((['g3', 'bb3', 'd4'], ['f3', 'a3', 'c4'], ['eb3', 'g3', 'bb3'], ['d3', 'f3', 'c4'])): 
        for r in range(2): strings(s, 'st', c, 46 + (i * 2 + r * 8) * 8.2 - 8, 15, .22, 5, 6)
    return s.mix({'m': dict(dry=.3, wet=.5, rt=5, dark=1800, lp=1700), 'pz': dict(dry=.3, wet=.4, rt=5, lp=700), 'c': dict(dry=.22, wet=.55, rt=6, dark=2400, lp=2800), 'st': dict(dry=.2, wet=.5, rt=7, lp=1900)}, -25, 1, 12)

@track('shelf_refraction', -1, 'Refraction', shelf=3, crystal_cave=2, halo=1)
def refraction():
    # Glass alone, forwards and backwards, with long still air between. B major, no root.
    s = Song(170, 79)
    for i, (q, t) in enumerate((('f#5', 5), ('c#6', 8.6), ('a#5', 19), ('d#6', 21.8), ('g#5', 35), ('f#5', 37.4), ('c#5', 41), ('d#6', 57), ('c#6', 59.4), ('f#5', 74), ('b5', 77.2), ('a#5', 81.4), ('c#6', 98), ('g#5', 102), ('f#5', 117), ('c#6', 120.4), ('d#5', 124.6), ('f#5', 142), ('c#5', 147))):
        s.play('g', glass(), q, t, None, 50, .8, .6 * np.sin(i * 2.1)); s.add('r', glass().note(n(q) - (12 if n(q) > 82 else 0), None, 50)[::-1], t - 1.6, .35, -.6 * np.sin(i * 2.1))
        if i % 3 == 0: s.play('k', kalimba(), n(q) - 12 if n(q) - 12 <= 73 else n(q) - 24, t + 1.25, None, 40, .3)
    lay(s, 'halo', cloud(glass, ['f#5', 'c#5', 'g#5', 'd#5', 'f#5', 'a#5'], 160, 79, 13, win=.5), 4, .22, 25, 30)
    for t, q in ((28, 'f#3'), (88, 'd#3'), (132, 'b2')): s.play('lo', cellos(), q, t, 16, 40, .25, .2, a=6, r=8)
    return s.mix({'g': dict(dry=.2, wet=.65, rt=10, dark=5500, hp=200, shimmer=.15), 'r': dict(dry=.1, wet=.55, rt=9, lp=5000), 'k': dict(dry=.15, wet=.5, rt=8, lp=3000), 'halo': dict(dry=.15, wet=.4, rt=9, lp=3600), 'lo': dict(dry=.2, wet=.5, rt=8, lp=900)}, -26, 2, 14)

@track('kelp_between_the_leaves', 3, 'Between the Leaves', kelp=3, fen=1, grotto=1, shoals=1, waters=1)
def between_the_leaves():
    # Violas leaning in and out like something breathing under water, a flute that only ever says two notes. Eb major, on C.
    s = Song(176, 80); ch = [['c3', 'g3', 'eb4'], ['ab2', 'eb3', 'c4'], ['bb2', 'f3', 'd4'], ['g2', 'd3', 'bb3']]
    for i in range(14):
        c = ch[i % 4]; t = 3 + i * 11.4
        for j, q in enumerate(c): s.play('st', (cellos if n(q) < 57 else violas)(), q, t + j * .5, 10.5, 40, .42, (-.3, .3, 0)[j], a=4.2, r=5)
    for t in (24, 49, 74, 99, 124, 147): line(s, 'f', flute, [('g4', 2.8), ('f4', 5)] if t not in (74, 124) else [('bb4', 2.8), ('g4', 2.4), ('f4', 5)], t, .4, -.3, .5, 1.6, .25)
    for t in np.arange(12, 158, 7.7): s.play('h', harp(), ['g4', 'c5', 'bb4', 'eb5', 'd5'][int(t) % 5], t, None, 40, .22, .5 * np.sin(t))
    return s.mix({'st': dict(dry=.3, wet=.5, rt=7, dark=2000, lp=2200, wow=6), 'f': dict(dry=.1, wet=.6, rt=8.5, lp=2800), 'h': dict(dry=.12, wet=.55, rt=8, lp=3500)}, -25.5, 4, 14)

@track('inverted_upfall', 4, 'Upfall', inverted=5, crystal_cave=1, halo=1)
def upfall():
    # The call turned upside down (every fall is a rise), and every note arrives before it is struck. F# dorian.
    s = Song(180, 81)
    def up(notes, t, g=.8):
        for q, d in notes:
            b = piano().note(n(q), 3.2, 40, r=.3)[::-1]; s.add('r', b, t - 3.4, g * .8, s.rng.uniform(-.4, .4)); s.play('p', soft(), q, t, None, 100, g * .5); t += d
    up([('f#4', 3), ('b3', 3.6), ('c#4', 1.9), ('e4', 3), ('f#4', 7)], 10); up([('c#4', 3), ('f#3', 3.6), ('g#3', 1.9), ('b3', 3), ('c#4', 7)], 38); up([('f#4', 2.8), ('b3', 3), ('c#4', 1.8), ('e4', 2.6), ('f#4', 2), ('a4', 3), ('b4', 7)], 72)
    up([('g#4', 3), ('c#4', 3.6), ('d#4', 1.9), ('f#4', 3), ('g#4', 7)], 106); up([('f#4', 3), ('b3', 3.6), ('c#4', 1.9), ('e4', 3), ('f#4', 9)], 138)
    for i, t in enumerate(range(26, 160, 17)):  # small runs climbing into nothing
        for j, q in enumerate(['b4', 'c#5', 'e5', 'f#5', 'g#5', 'b5'][i % 2:]): s.play('h', harp(), q, t + j * .34, None, 40, .3 * (1 - j * .13), -.5 + j * .2)
    lay(s, 'pad', cloud(violins, ['f#4', 'b4', 'c#5', 'e5', 'f#5', 'g#5'], 168, 81, 13, win=.5), 4, .2, 22, 30)
    for t, q in ((2, 'f#2'), (34, 'b2'), (68, 'f#2'), (102, 'c#3'), (134, 'f#2')): s.play('lo', cellos(), q, t, 30, 40, .3, .2, a=8, r=9)
    return s.mix({'r': dict(dry=.3, wet=.45, rt=6, lp=3400), 'p': dict(dry=.2, wet=.5, rt=8, lp=3000, hp=60), 'h': dict(dry=.12, wet=.6, rt=8, lp=5000), 'pad': dict(dry=.2, wet=.45, rt=8, lp=3200), 'lo': dict(dry=.3, wet=.4, lp=800)}, -25, 3, 14)

# ------------------------------------------------------------------------------------------------ groves, fens and the First

@track('grove_grown_thick', -1, 'Grown Thick', grove=4, domain=1, duskcap=1)
def grown_thick():
    # A slow three: oboe and harp in a wood that has never been cut. C# dorian.
    s = Song(174, 82); bar = 4.5; ch = [['c#2', 'g#2', 'e3', 'b3'], ['f#2', 'c#3', 'a#3', 'e4'], ['b1', 'f#2', 'd#3', 'a#3'], ['g#1', 'd#2', 'b2', 'f#3']]
    for b in range(33):
        c = ch[b // 2 % 4]; t = 4 + b * bar
        for j, (q, d) in enumerate(zip(c, (0, 1.5, 2.25, 3))): s.play('h', harp(), q, t + d, None, 45, (.65, .35, .4, .35)[j], -.3 + j * .15)
        if b % 2 == 0 and b > 3: strings(s, 'st', [n(c[1]) + 12, n(c[2]) + 12, n(c[3])], t, bar * 2 + 1, .27, 3, 4)
    O = lambda notes, t, g=.42, ins=oboe, p=.2: line(s, 'o', ins, notes, t, g, p, .2, .8, .15)
    O([('c#4', 1.5), ('g#4', 3), ('f#4', 1.5), ('d#4', 3), ('c#4', 6)], 4 + 6 * bar); O([('e4', 1.5), ('g#4', 1.5), ('b4', 4.5), ('a#4', 1.5), ('f#4', 3), ('g#4', 6)], 4 + 10 * bar)
    O([('c#5', 3), ('b4', 1.5), ('g#4', 3), ('f#4', 1.5), ('e4', 3), ('d#4', 1.5), ('c#4', 6)], 4 + 16 * bar); O([('c#4', 1.5), ('g#4', 3), ('f#4', 1.5), ('d#4', 3), ('c#4', 6)], 4 + 22 * bar, .35, clarinet, -.25); O([('g#4', 3), ('f#4', 1.5), ('d#4', 3), ('c#4', 8)], 4 + 27 * bar)
    return s.mix({'h': dict(dry=.4, wet=.42, rt=5, dark=3000, lp=4000), 'st': dict(dry=.25, wet=.5, rt=6.5, lp=2600), 'o': dict(dry=.15, wet=.6, rt=6.5, lp=3600)}, -24.5, 2, 12)

@track('withered_what_was_here', -1, 'What Was Here', withered=5, margin=1, wastes=1)
def what_was_here():
    # Grown Thick, remembered badly: the same tune on a failing piano, with notes missing. C# dorian.
    s = Song(180, 83); P = lambda notes, t: pluck(s, 'p', soft, notes, t, .85, 0, 100)
    P([('c#4', 2.6), ('g#4', 5.4), (None, 2.6), ('d#4', 5.4), ('c#4', 8)], 8); P([('e4', 2.6), (None, 2.6), ('b4', 8), ('a#4', 2.6), (None, 5), (['c#3', 'g#3'], 7, .7)], 44)
    P([('c#5', 5.4), ('b4', 2.6), ('g#4', 5.4), (None, 3), (None, 4), ('d#4', 9)], 86); P([('c#4', 3), ('g#4', 6), ('f#4', 12)], 126); P([(['c#3'], 9, .7)], 155)
    lay(s, 'ash', cloud(oboe, ['c#4', 'g#4', 'f#4', 'd#4', 'c#4'], 172, 83, 17, win=.7), 3, .1, 25, 30); s.add('air', wind(178, seed=83), 0, .7)
    return s.mix({'p': dict(dry=.35, wet=.55, rt=8, dark=1700, lp=1900, hp=60, wow=24), 'ash': dict(dry=.12, wet=.45, rt=9, lp=1500), 'air': dict(dry=.4, wet=.3, lp=700)}, -27, 4, 14)

@track('fen_breath_on_moss', -4, 'Breath on the Moss', fen=5, grove=1, grotto=1, cradle=1)
def breath_on_moss():
    # In, and out. The softest strings there are, and a low flute between breaths. Ab major.
    s = Song(180, 84); ch = [['ab2', 'eb3', 'c4', 'g4'], ['f2', 'c3', 'ab3', 'eb4'], ['db3', 'ab3', 'f4', 'c5'], ['eb2', 'bb2', 'ab3', 'db4']]
    for i in range(12): strings(s, 'st', ch[i % 4], 3 + i * 13.4, 9.5, .5, 4.6, 5, .5)
    F = lambda notes, t, ins=flute, g=.45: line(s, 'f', ins, notes, t, g, -.15, .3, 1.2, .2)
    F([('ab4', 2.4), ('eb5', 3.4), ('db5', 1.6), ('bb4', 3), ('ab4', 6)], 36); F([('c5', 2.4), ('eb5', 2.2), ('g5', 4.6), ('f5', 1.6), ('eb5', 6)], 68); F([('ab3', 2.4), ('eb4', 3.4), ('db4', 1.6), ('bb3', 3), ('c4', 6)], 96, clarinet, .4); F([('eb5', 2.6), ('c5', 2.4), ('bb4', 1.6), ('ab4', 8)], 130)
    for t in np.arange(15, 160, 13.4): pluck(s, 'g', glass, [('c5', .9), ('eb5', .9), ('g5', 1)], t, .16, .4)
    lay(s, 'fog', cloud(violas, ['ab3', 'c4', 'eb4', 'ab3'], 170, 84, 14, win=.6), 3, .16, 20, 28)
    return s.mix({'st': dict(dry=.32, wet=.5, rt=6.5, dark=2600, lp=3000), 'f': dict(dry=.15, wet=.6, rt=7.5, lp=3400), 'g': dict(dry=.1, wet=.55, rt=8, lp=5000), 'fog': dict(dry=.2, wet=.4, lp=1500)}, -25, 3, 13)

@track('margin_they_remember', 0, 'They Remember', margin=5, withered=1)
def they_remember():
    # The First's own music: a small old organ, and their voices, which only make sense backwards. E minor.
    s = Song(186, 85)
    for t, c, d in ((3, ['e3', 'b3'], 24), (27, ['c3', 'g3', 'e4'], 18), (46, ['d3', 'a3', 'f4'], 16), (63, ['e3', 'b3', 'g4'], 24), (92, ['a2', 'e3', 'c4'], 18), (111, ['b2', 'e3', 'a3'], 18), (130, ['e3', 'b3'], 42)):
        for q in c: s.play('o', organ(), q, t, d, 50, .33, 0, a=2.5, r=5)
    def voice(notes, t, p):
        for i, (q, d) in enumerate(notes): s.add('v', cellos().note(n(q), d + .8, 50, a=.05, r=.8)[::-1], t, .7, p); s.add('v', bassoon().note(n(q), d + .6, 40, a=.05, r=.6)[::-1], t + .2, .22, -p); t += d
    voice([('e3', 2.4), ('g3', 1.6), ('a3', 3), ('e3', 4)], 32, -.4); voice([('b3', 2.6), ('a3', 1.4), ('g3', 1.8), ('e3', 4)], 50, .4); voice([('e3', 2), ('g3', 1.6), ('a3', 2), ('e4', 3.4), ('b3', 4.6)], 78, -.3); voice([('d4', 2.4), ('b3', 1.8), ('g3', 2), ('e3', 5)], 114, .4)
    for t in (22, 61, 104, 146): s.play('b', tubular(), 'e4', t, None, 60, .4)
    return s.mix({'o': dict(dry=.25, wet=.5, rt=8, dark=1800, lp=1700, wow=7), 'v': dict(dry=.12, wet=.6, rt=8.5, dark=2300, lp=2600), 'b': dict(dry=.03, wet=.55, rt=10, lp=1400)}, -26, 4, 16)

@track('domain_wingbeat', -4, 'Wingbeat', domain=4, roost=2)
def wingbeat():
    # Something vast going round and round overhead: a pulse in the basses that swells and passes. F minor.
    s = Song(184, 86); beat = 1.85; roots = ['f1', 'f1', 'db2', 'db2', 'ab1', 'ab1', 'c2', 'c2']
    for i in range(88):
        t = 4 + i * beat; g = .35 + .5 * (np.sin(i / 88 * np.pi * 5) ** 2); r = n(roots[i // 4 % 8])
        s.play('w', bass() if r >= 30 else pedal(), r if r >= 30 else r + 12, t, 1.0, 45, g, 0, a=.3, r=.7); s.play('w', cellos(), r + 12, t + .05, .9, 45, g * .7, .2, a=.3, r=.7)
    for i, c in enumerate([['f3', 'c4', 'g4'], ['db3', 'ab3', 'f4'], ['ab2', 'eb3', 'c4'], ['c3', 'g3', 'eb4']] * 3): 
        if i: strings(s, 'st', c, 4 + i * beat * 8, beat * 8 + 1, .3 + .06 * (i % 6), 5, 6)
    B = lambda notes, t, g=.6: (line(s, 'h', horn, notes, t, g, -.3, .3, 1.2, .3, 40), line(s, 'h', trombone, [(q and n(q) - 12, d) for q, d in notes], t + .03, g * .6, .3, .35, 1.2, .3, 30))
    B([('f3', 2.6), ('c4', 3.7), ('bb3', 1.85), ('g3', 3.7), ('f3', 6)], 4 + 16 * beat); B([('ab3', 2.6), ('c4', 2.8), ('eb4', 3.7), ('db4', 1.85), ('c4', 7)], 4 + 34 * beat, .7); B([('f3', 2.6), ('c4', 3.7), ('f4', 3.7), ('eb4', 1.85), ('c4', 8)], 4 + 54 * beat, .8)
    for t, g in ((60, .3), (98, .45), (136, .3)): s.play('r', timp_roll(), 'f2', t, 5, 30, g, 0, a=4, r=3)
    return s.mix({'w': dict(dry=.5, wet=.35, rt=4.5, dark=1200, lp=900), 'st': dict(dry=.35, wet=.5, rt=6.5, lp=3000), 'h': dict(dry=.1, wet=.6, rt=8, dark=2200, lp=2500), 'r': dict(dry=.1, wet=.5, rt=7, lp=500)}, -23.5, 3, 12)

# ------------------------------------------------------------------------------------------------ caves and the deep

@track('cave_inside_the_stone', 5, 'Inside the Stone', crystal_cave=4, shelf=1)
def inside_the_stone():
    # Small bells in a very large dark room. F major, resting on Bb.
    s = Song(168, 87); seq = ['f6', 'd6', 'a5', 'c6', 'e6', 'c6', 'g5', 'a5']; t = 5; i = 0
    while t < 142:
        s.play('g', glock(), seq[i % 8], t, None, 50, .5 * (1 if i % 4 == 0 else .6), .6 * np.sin(i * 1.7)); 
        if i % 4 == 0: s.play('g', harp(), n(seq[i % 8]) - 24, t, None, 45, .5, 0)
        t += [2.2, 1.1, 2.2, 6.4][i % 4] * (1 + .06 * np.sin(i)); i += 1
    for t, c in ((14, ['bb2', 'f3', 'd4']), (44, ['g2', 'd3', 'bb3']), (74, ['bb2', 'f3', 'c4']), (104, ['c3', 'g3', 'e4']), (132, ['bb2', 'f3', 'd4'])): strings(s, 'st', c, t, 20, .28, 7, 9)
    lay(s, 'h', cloud(glock, ['f5', 'c6', 'a5', 'd6'], 150, 87, 12, win=.5), 5, .12, 20, 30)
    return s.mix({'g': dict(dry=.18, wet=.65, rt=11, dark=5000, shimmer=.1), 'st': dict(dry=.2, wet=.5, rt=9, lp=1700), 'h': dict(dry=.1, wet=.4, rt=9, lp=4000)}, -26, 2, 14)

@track('cave_small_lights', -2, 'Small Lights', lantern_cave=5, duskcap=1, cradle=1)
def small_lights():
    # The gentlest piece: thumb piano, like moths round lamps, turning and settling. Bb major.
    s = Song(170, 88); A = 'bb3 f4 c5 d4 bb4 f4 | g3 d4 bb4 f4 a4 d4 | eb4 bb4 g4 c5 bb4 f4 | f3 c4 a4 g4 f4 c4'.split(' | '); t = 4
    for b in range(24):
        if b % 8 != 7:
            for i, q in enumerate(A[b % 4].split()):
                if s.rng.random() < .85: s.play('k', kalimba(), q, t + i * .95, None, 45, .55 * (1 if i == 0 else .65), .4 * np.sin(b + i), loose=.05)
        t += 6.4 if b % 4 != 3 else 7.6
    for t, notes in ((31, [('d5', 2), ('f5', 3.4), ('c5', 6)]), (84, [('bb4', 2), ('f5', 3.4), ('eb5', 1.6), ('c5', 3), ('bb4', 6)]), (124, [('d5', 2), ('f5', 3), ('g5', 2), ('f5', 6)])): line(s, 'f', flute, notes, t, .3, -.3, .3, 1.2, .2)
    for i, c in enumerate([['bb2', 'f3', 'd4'], ['g2', 'd3', 'bb3'], ['eb3', 'bb3', 'g4'], ['f2', 'c3', 'a3']] * 2): strings(s, 'st', c, 26 + i * 15, 16, .25, 5, 6)
    return s.mix({'k': dict(dry=.35, wet=.5, rt=6, dark=3500, lp=4500), 'f': dict(dry=.12, wet=.6, rt=7.5, lp=3200), 'st': dict(dry=.2, wet=.5, rt=7, lp=1900)}, -25, 1, 13)

@track('cave_slow_heart', 1, 'Slow Heart', heart_cave=5, domain=1)
def slow_heart():
    # A beat every six seconds, and everything else arranged round it. Bb minor.
    s = Song(180, 89)
    for i, t in enumerate(np.arange(5, 165, 6.1)): s.play('d', timpani(), 'bb2', t, None, 40, .8); s.play('d', timpani(), 'bb2', t + .62, None, 30, .45); 
    for i in range(10):
        c = [['bb1', 'f2', 'db3'], ['gb2', 'db3', 'bb3'], ['eb2', 'bb2', 'gb3'], ['f2', 'c3', 'ab3']][i % 4]; strings(s, 'st', c + ([['f4'], ['db4'], ['bb3'], ['c4']][i % 4] if i > 3 else []), 11 + i * 15.2, 13, .5, 5, 6)
    line(s, 'b', bassoon, [('bb2', 3), ('f3', 4.4), ('eb3', 1.8), ('c3', 3.4), ('bb2', 7)], 48, .45, -.3, .4, 1.4, .3); line(s, 'b', horn, [('f3', 3), ('bb3', 4.4), ('ab3', 1.8), ('f3', 3.4), ('gb3', 7)], 96, .5, .3, .4, 1.4, .3, 30); line(s, 'b', bassoon, [('db3', 3), ('c3', 3), ('bb2', 10)], 140, .4, -.3, .4, 1.4, .3)
    return s.mix({'d': dict(dry=.25, wet=.5, rt=6, dark=900, lp=500), 'st': dict(dry=.35, wet=.5, rt=7, lp=2000), 'b': dict(dry=.1, wet=.6, rt=8, lp=2000)}, -25, 1, 14)

@track('cave_weeping', 3, 'What the Stone Weeps', grotto=4, kelp=1, fen=1, heart_cave=1, waters=1)
def weeping():
    # Drops: single piano notes falling at no particular time, and a viola that nearly finds a tune in them. G phrygian.
    s = Song(176, 90); rng = np.random.default_rng(90); t = 4
    pool = ['g5', 'd5', 'bb4', 'c5', 'eb5', 'f5', 'g4', 'd6']
    while t < 150: q = pool[rng.integers(8)]; s.play('p', soft(), q, t, None, 100, rng.uniform(.3, .75), rng.uniform(-.6, .6)); t += rng.choice([.55, 1.7, 2.9, 4.6, 6.3])
    line(s, 'v', violas, [('g3', 3.6), ('d4', 4.4), ('c4', 2), ('bb3', 3.4), ('g3', 7)], 30, .55, .1, .6, 1.5, .4); line(s, 'v', violas, [('eb4', 3.6), ('d4', 2), ('bb3', 3), ('c4', 8)], 66, .55, .1, .6, 1.5, .4); line(s, 'v', violas, [('g3', 3.6), ('d4', 3), ('g4', 5), ('f4', 2), ('d4', 3.4), ('eb4', 3), ('d4', 9)], 102, .6, .1, .6, 1.5, .4)
    lay(s, 'pool', cloud(cellos, ['g2', 'd3', 'c3', 'eb3', 'g2'], 168, 90, 15, win=.6), 2, .25, 20, 25)
    return s.mix({'p': dict(dry=.2, wet=.6, rt=8, dark=3000, lp=3200, hp=90), 'v': dict(dry=.18, wet=.55, rt=7, lp=2600), 'pool': dict(dry=.35, wet=.35, lp=600)}, -25.5, 1, 14)

@track('deep_no_floor', -2, 'No Floor', deep=5, hushed=1, inverted=1, waters=1, bones=1)
def no_floor():
    # Always going down, never arriving: each line sinks, and the next begins a little higher. G minor.
    s = Song(186, 91)
    falls = [('bb3', 'a3', 'g3', 'f3', 'd3'), ('d4', 'c4', 'bb3', 'g3', 'f3'), ('f4', 'eb4', 'd4', 'bb3', 'a3'), ('g4', 'f4', 'd4', 'c4', 'bb3'), ('d4', 'c4', 'a3', 'g3', 'd3')]
    for i, f in enumerate(falls):
        t = 8 + i * 32
        for j, q in enumerate(f): s.play('c', [cellos, clarinet][i % 2](), q, t + j * 4.1, 5.2, 40, .5, -.4 + .2 * j, a=1.4, r=2.6)
        for j, q in enumerate(f): s.play('b', bass(), n(q) - 24 if n(q) - 24 >= 30 else n(q) - 12, t + 1.5 + j * 4.1, 5.2, 40, .4, .2, a=1.8, r=2.6)
        s.add('r', soft().note(n(f[-1]), 5, 100, r=.4)[::-1], t + 19, .6)
    lay(s, 'v', cloud(tuba, ['g1', 'd2', 'g1', 'f1'], 178, 91, 15, win=.7), 2, .4, 20, 30); s.add('air', wind(184, 80, 400, 91), 0, .8)
    return s.mix({'c': dict(dry=.12, wet=.6, rt=9.5, dark=1700, lp=1800), 'b': dict(dry=.3, wet=.45, rt=8, lp=600), 'r': dict(dry=.1, wet=.55, rt=10, lp=1500), 'v': dict(dry=.45, wet=.35, lp=400), 'air': dict(dry=.4, wet=.3, lp=450)}, -26, 4, 16, low=28)

@track('hushed_two_notes', 1, 'Two Notes', hushed=4, deep=1, withered=1, waters=1)
def two_notes():
    # A half step, very low, asked again and again; nothing answers. F phrygian.
    s = Song(180, 92)
    for i, t in enumerate((8, 34, 57, 88, 112, 143)):
        s.play('b', bass(), 'f2', t, 7, 40, .8, .1, a=2.5, r=4); s.play('b', bass(), 'gb2', t + 7.5, 9, 40, .7, .1, a=2.5, r=6)
        if i in (1, 3, 4): s.play('h', mute_horn(), 'c4', t + 13, 5, 30, .25, -.5, a=1.5, r=3); s.play('h', mute_horn(), 'db4', t + 18, 6, 30, .22, -.5, a=1.5, r=4)
        if i in (2, 5): s.play('g', tubular(), 'f4', t + 14, None, 60, .4, .4)
    lay(s, 'v', cloud(trem_c, ['f2', 'c3', 'gb2', 'f2'], 172, 92, 18, win=.8), 3, .18, 30, 35)
    return s.mix({'b': dict(dry=.35, wet=.5, rt=8, dark=1000, lp=700), 'h': dict(dry=.02, wet=.6, rt=11, lp=1500), 'g': dict(dry=.02, wet=.55, rt=12, lp=1000), 'v': dict(dry=.3, wet=.4, rt=8, lp=500)}, -28, 5, 18, low=28)

# ------------------------------------------------------------------------------------------------ the sky

@track('sky_high_roost', -4, 'High Roost', roost=5, sky=1)
def high_roost():
    # Bare rock and thunder a long way under it. Horn calls answered from another crag. C phrygian.
    s = Song(182, 93)
    A = lambda notes, t, p, g, ins=horn: line(s, 'h', ins, notes, t, g, p, .2, 1.4, .25, 60)
    for t, near, far in ((10, [('c3', 1.2), ('g3', 4.6)], [('c4', 1.2), ('g3', 5)]), (40, [('c3', 1.2), ('g3', 2.4), ('f3', 1.2), ('g3', 5)], [('eb4', 1.2), ('c4', 5)]), (84, [('ab3', 1.2), ('g3', 2.4), ('eb3', 1.6), ('f3', 5)], [('c4', 1.2), ('ab3', 5)]), (122, [('c3', 1.2), ('g3', 2.4), ('c4', 6)], [('g3', 1.2), ('eb4', 6)])): A(near, t, -.35, .75); A(far, t + 10.5, .6, .35)
    for t, c in ((22, ['c2', 'g2', 'eb3', 'g3']), (54, ['ab1', 'eb2', 'c3', 'g3']), (70, ['f2', 'c3', 'ab3', 'eb4']), (98, ['db2', 'ab2', 'f3', 'c4']), (112, ['eb2', 'bb2', 'g3', 'db4']), (136, ['c2', 'g2', 'eb3', 'c4', 'g4'])): strings(s, 'st', c, t, 15, .5, 5, 6)
    for t, g in ((4, .4), (33, .3), (66, .5), (94, .5), (132, .55), (158, .3)): s.play('r', timp_roll(), 'c3', t, 6, 30, g, .3, a=3, r=4)
    s.add('air', wind(180, 300, 1500, 93), 0, .9)
    return s.mix({'h': dict(dry=.14, wet=.6, rt=8.5, dark=2800, lp=3400), 'st': dict(dry=.35, wet=.5, rt=7, lp=3000), 'r': dict(dry=.1, wet=.55, rt=9, lp=450), 'air': dict(dry=.35, wet=.3, lp=1600)}, -24.5, 2, 14)

@track('sky_halo', 0, 'Ring', halo=5, shelf=1, sky=1)
def ring():
    # Violins so high they are almost light, going round. F lydian.
    s = Song(180, 94); loop = [['f4', 'c5', 'g5'], ['f4', 'b4', 'e5'], ['g4', 'c5', 'e5'], ['a4', 'd5', 'g5']]
    for i in range(16):
        for j, q in enumerate(loop[i % 4]): s.play('v', (trem_v if j == 2 else violins)(), q, 3 + i * 10 + j * 1.6, 9.5, 40, .3 if j < 2 else .14, .8 * np.sin(i * .8 + j * 2), a=4, r=5)
    for i, t in enumerate(np.arange(12, 158, 5)): s.play('g', [glock, glass][i % 2](), ['c6', 'g5', 'e5', 'b5', 'd5', 'a5', 'g5'][i % 7], t, None, 40, .25, np.sin(i * .9))
    line(s, 'c', cellos, [('f3', 4), ('c4', 5), ('b3', 2), ('g3', 4), ('f3', 9)], 48, .4, .1, .6, 1.6, .4); line(s, 'c', cellos, [('a3', 4), ('c4', 3), ('e4', 6), ('d4', 2), ('b3', 4), ('c4', 10)], 100, .45, .1, .6, 1.6, .4)
    return s.mix({'v': dict(dry=.2, wet=.55, rt=8, dark=5000, lp=6000), 'g': dict(dry=.1, wet=.6, rt=9, dark=5000), 'c': dict(dry=.2, wet=.55, rt=7.5, lp=2600)}, -25.5, 4, 14)

@track('sky_cradle', 5, 'Cradle', cradle=5, sky=1)
def cradle():
    # A lullaby for something with teeth. F major, in a slow six.
    s = Song(176, 95); bar = 5.4; ch = [['f2', 'c3', 'a3', 'c4', 'a3', 'c3'], ['d2', 'a2', 'f3', 'c4', 'f3', 'a2'], ['bb1', 'f2', 'd3', 'a3', 'd3', 'f2'], ['c2', 'g2', 'e3', 'g3', 'e3', 'g2']]
    for b in range(28):
        for i, q in enumerate(ch[b % 4]): s.play('h', harp(), q, 4 + b * bar + i * .9, None, 40, .55 if i == 0 else .3, -.2 + .08 * i)
    M = lambda notes, b, ins=clarinet, g=.45, p=.1: line(s, 'm', ins, notes, 4 + b * bar, g, p, .2, .9, .15, 40)
    M([('f4', 1.8), ('c5', 2.7), ('bb4', .9), ('g4', 2.7), ('f4', 6)], 4); M([('a4', 1.8), ('c5', 1.8), ('e5', 3.6), ('d5', 1.8), ('c5', 6)], 8); M([('d5', 2.7), ('c5', .9), ('a4', 2.7), ('g4', .9), ('f4', 2.7), ('g4', 6)], 13, oboe, .38, -.2); M([('f4', 1.8), ('c5', 2.7), ('bb4', .9), ('g4', 2.7), ('f4', 7)], 19); M([('a4', 1.8), ('g4', 2.7), ('f4', 8)], 23)
    for b in range(4, 26, 2): strings(s, 'st', [n(ch[b % 4][1]) + 12, n(ch[b % 4][2]) + 12], 4 + b * bar, bar * 2, .24, 3.5, 4.5)
    line(s, 'low', bassoon, [('f2', 3), ('e2', 3), ('d2', 9)], 4 + 16 * bar, .3, .5, .6, 2, .3)
    return s.mix({'h': dict(dry=.35, wet=.45, rt=5.5, dark=2600, lp=3400), 'm': dict(dry=.16, wet=.58, rt=7, lp=3000), 'st': dict(dry=.2, wet=.5, rt=7, lp=2200), 'low': dict(dry=.1, wet=.5, rt=8, lp=900)}, -25, 2, 12)

@track('sky_old_skins', 2, 'What They Leave Behind', moult=5, roost=1, cradle=1, sky=1)
def old_skins():
    # A tune that sheds: every time it comes round it has lost its last note, while the one under it grows by one. E dorian.
    s = Song(184, 97)
    old = [('b4', 2.6), ('a4', 1.3), ('f#4', 2.6), ('g4', 1.3), ('e4', 5.2)]; new = [('e3', 2.6), ('g3', 1.3), ('a3', 2.6), ('c#4', 1.3), ('b3', 6.5)]
    roots = [['e2', 'b2', 'g3'], ['a2', 'e3', 'c#4'], ['g2', 'd3', 'b3'], ['b2', 'f#3', 'd4'], ['c#3', 'g3', 'b3'], ['e2', 'b2', 'f#3']]
    for i in range(6):
        t = 10 + i * 26
        if i < 5: line(s, 'o', [clarinet, oboe][i % 2], old[:5 - i], t, .46 - .04 * i, -.3, .2, 1.6, .2, 40)
        line(s, 'n', cellos, new[:i], t + 13, .34 + .03 * i, .25, .4, 1.6, .3) if i else None
        strings(s, 'st', roots[i], t - 2, 15, .36, 5, 6); strings(s, 'st', roots[(i + 1) % 6][:2], t + 11, 15, .28, 5, 6)
        # what comes loose drifts down
        for j, q in enumerate(('e6', 'b5', 'a5', 'f#5', 'e5', 'b4')[:3 + i % 4]): s.play('k', [kalimba, glass][j % 2](), q, t + 7.5 + j * (.62 + .13 * j), None, 40, .34 - .035 * j, .7 * np.sin(i * 2 + j * .7))
    for t, g in ((3, .26), (61, .3), (113, .34), (152, .26)): s.play('r', timp_roll(), 'e3', t, 6, 30, g, .3, a=3, r=4)
    s.add('air', wind(182, 200, 1100, 97), 0, .8)
    return s.mix({'o': dict(dry=.14, wet=.6, rt=8, dark=2800, lp=3200), 'n': dict(dry=.2, wet=.55, rt=7.5, lp=2200), 'st': dict(dry=.3, wet=.5, rt=7, lp=2300), 'k': dict(dry=.1, wet=.65, rt=9, dark=4200, lp=5200), 'r': dict(dry=.1, wet=.5, rt=9, lp=420), 'air': dict(dry=.35, wet=.3, lp=1300)}, -25.5, 2, 14)

@track('sky_loose_stars', -3, 'Loose Stars', shoals=5, halo=1, sky=1, wastes=1)
def loose_stars():
    # Islets too small to stand on: piano notes scattered so far apart the tune falls between them. F# minor.
    s = Song(178, 96); call = ['f#4', 'c#5', 'b4', 'g#4', 'f#4', 'a4', 'e5', 'd5', 'b4', 'c#5']; t = 6
    for r in range(2):
        for i, q in enumerate(call): s.play('p', piano(), n(q) + (12 if (i + r) % 3 == 1 else 0), t, None, 30, .75, .7 * np.sin(i * 2.4 + r)); t += [6.5, 3.2, 8.8, 5, 11, 4.4, 7.4, 3.6, 9, 12][i] * (1 if r == 0 else .9)
    for t, q in ((22, 'f#3'), (54, 'd3'), (86, 'e3'), (116, 'b2'), (146, 'f#3')): s.play('st', cellos(), q, t, 20, 40, .33, .3, a=7, r=9); s.play('st', violins(), n(q) + 19 if (n(q) + 19 - 9) % 12 in (0, 2, 4, 5, 7, 9, 11) else n(q) + 24, t + 3, 18, 40, .16, -.4, a=7, r=9, free=True)
    line(s, 'f', flute, [('c#5', 3), ('f#5', 4), ('e5', 8)], 70, .28, -.5, .6, 2, .3); line(s, 'f', flute, [('b4', 3), ('c#5', 9)], 134, .26, .5, .6, 2, .3)
    s.add('air', wind(176, 300, 1300, 96), 0, .5)
    return s.mix({'p': dict(dry=.22, wet=.65, rt=9.5, dark=3200, lp=3600, hp=60), 'st': dict(dry=.15, wet=.5, rt=9, lp=2400), 'f': dict(dry=.05, wet=.6, rt=9, lp=3000), 'air': dict(dry=.3, wet=.3, lp=1400)}, -26.5, 3, 14)

# ------------------------------------------------------------------------------------------------ the fight

def drum(s, t, g, q='d3', p=0): s.play('dr', timpani(), q, t, None, 100, g, p, loose=.006, free=True)

@track('fight_the_chain_breaks', 0, 'The Chain Breaks', fight=3)
def chain_breaks():
    # Six quick beats, low strings digging in; the call at last played loud. D dorian.
    s = Song(150, 101); e = .222; bar = 6 * e; roots = ['d2', 'd2', 'c2', 'f2', 'd2', 'd2', 'a1', 'c2']; t0 = 1.0
    acc = [1, .45, .6, .95, .5, .7]
    for b in range(104):
        r = n(roots[b // 2 % 8]); t = t0 + b * bar; quiet = 40 <= b < 52; g = .45 if b < 8 or quiet else .8
        for i in range(6):
            if quiet and i in (1, 2, 4, 5): continue
            s.play('sp', spic_c(), r + 12, t + i * e, None, 90 if acc[i] > .8 else 50, g * acc[i], .3, loose=.008)
            if b >= 4: s.play('sp', spic_b(), r if r >= 28 else r + 12, t + i * e, None, 80, g * acc[i] * .8, .1, loose=.008)
            if b >= 16 and not quiet: s.play('sp', spic_a(), r + 24 + (0, 7, 0, 7, 0, 7)[i] if (r + 7) % 12 in Song.scale else r + 24, t + i * e, None, 70, .4 * acc[i], -.25, loose=.008)
        if b >= 8 and not quiet: drum(s, t, .8 if b % 2 == 0 else .55); drum(s, t + 3 * e, .45, 'a2')
        if b >= 24 and not quiet and b % 4 == 3: [drum(s, t + i * e, .35 + .06 * i, 'd3' if i % 2 else 'a2') for i in (3, 4, 5)]
        if quiet and b % 2 == 0: drum(s, t, .5)
    T = lambda b: t0 + b * bar; X = lambda *q: [(a, d * bar) for a, d in q]
    call = X(('d3', 1.5), ('a3', 2), ('g3', .5), ('e3', 2), ('d3', 2))
    line(s, 'br', horn, call, T(16), .8, -.3, .05, .4, .1, 100); line(s, 'br', trombone, [(n(q) - 12, d) for q, d in call], T(16), .5, .3, .05, .4, .1, 90)
    two = X(('d3', 1.5), ('a3', 1.5), ('c4', 1), ('b3', 1), ('a3', 3)); line(s, 'br', horn, two, T(28), .85, -.3, .05, .4, .1, 100); line(s, 'br', trombone, [(q, d) for q, d in two], T(28), .5, .3, .05, .4, .1, 90)
    line(s, 'hi', violins, X(('a4', 3), ('g4', 1), ('f4', 2), ('e4', 2), ('d4', 4)), T(40), .6, -.3, .4, 1, .2)
    for i, (h, l) in enumerate(((call, 52), (two, 64), (X(('a3', 1.5), ('d4', 2), ('c4', .5), ('a3', 2), ('g3', 2)), 76), (call, 88))):
        line(s, 'br', horn, h, T(l), .95, -.3, .05, .4, .1, 110); line(s, 'br', trombone, [(n(q) - 12, d) for q, d in h], T(l), .7, .3, .05, .4, .1, 100); line(s, 'hi', violins, [(n(q) + 12, d) for q, d in h], T(l), .5, -.3, .15, .5, .15)
    for b in range(8, 96, 8):
        if b != 40: strings(s, 'pad', ['d3', 'a3', 'd4', 'f4'] if b % 16 else ['c3', 'g3', 'e4'], T(b), bar * 7, .4, 1.5, 2, .7)
    drum(s, T(104), 1); s.play('sp', cellos(), 'd2', T(104), 4, 90, .8, 0, a=.05, r=3); line(s, 'br', trombone, [('d3', 3)], T(104), .7, .2, .05, 2, .1, 100)
    return s.mix({'sp': dict(dry=.75, wet=.2, rt=2.6, dark=3500), 'dr': dict(dry=.55, wet=.3, rt=3.2, dark=2000, lp=3500), 'br': dict(dry=.4, wet=.4, rt=3.5, dark=3500), 'hi': dict(dry=.35, wet=.4, rt=3.5), 'pad': dict(dry=.4, wet=.35, rt=4, lp=4000)}, -18, .3, 4)

@track('fight_stormfall', -2, 'Stormfall', fight=3)
def stormfall():
    # Slower and heavier: four great beats, brass in the clouds, strings tearing underneath. C dorian.
    s = Song(156, 102); q4 = .56; bar = 4 * q4; T = lambda b: 1 + b * bar; roots = ['c2', 'c2', 'eb2', 'bb1', 'c2', 'c2', 'f2', 'g1']
    for b in range(64):
        r = n(roots[b % 8]); lull = 28 <= b < 36; g = .5 if b < 6 or lull else .85
        for i in range(16):
            if lull and i % 4: continue
            a = (1, .35, .5, .4)[i % 4] * (1 if i in (0, 6, 12) else .8); up = (0, 0, 12, 0, 0, 0, 12, 0, 0, 12, 0, 0, 12, 0, 0, 12)[i]
            s.play('sp', spic_c(), r + 12 + (up if b >= 6 else 0), T(b) + i * q4 / 4, None, 90 if a > .7 else 50, g * a * .85, .3, loose=.007)
            if b >= 12 and i % 2 == 0 and not lull: s.play('sp', spic_v(), r + 36 if r + 36 >= 55 else r + 48, T(b) + i * q4 / 4, None, 60, .28 * a, -.4, loose=.007)
        if not lull and b >= 4:
            drum(s, T(b), .9, 'c3'); drum(s, T(b) + 1.5 * q4, .5, 'g2'); drum(s, T(b) + 3 * q4, .6, 'c3')
            if b % 4 == 3: s.play('ro', timp_roll(), 'c3', T(b) + 2 * q4, 2 * q4, 60, .5, 0, a=.8, r=.2, free=True)
        s.play('lo', bass(), r if r >= 30 else r + 12, T(b), bar, 80, .5 * g, 0, a=.05, r=.3)
    def brass(notes, b, g=.8):
        m = [(q, d * q4) for q, d in notes]; line(s, 'br', horn, m, T(b), g, -.35, .06, .5, .1, 110); line(s, 'br', trombone, m, T(b), g * .6, .35, .06, .5, .1, 100); line(s, 'br', tuba, [(n(q) - 12, d) for q, d in m], T(b), g * .45, .1, .06, .5, .1, 90)
    brass([('c3', 3), ('g3', 5), ('f3', 2), ('d3', 3), ('c3', 3)], 8); brass([('eb3', 3), ('g3', 3), ('bb3', 4), ('a3', 2), ('f3', 4)], 16); brass([('c3', 3), ('g3', 5), ('c4', 4), ('bb3', 2), ('g3', 6)], 22, .9)
    line(s, 'hi', violins, [(q, d * q4) for q, d in (('g4', 6), ('f4', 2), ('eb4', 4), ('d4', 4), ('c4', 6), ('d4', 2), ('eb4', 8))], T(28), .6, -.2, .3, .8, .2)
    for b, c in ((36, 0), (44, 1), (52, 2)):
        brass([[('c3', 3), ('g3', 5), ('f3', 2), ('d3', 3), ('c3', 3)], [('g3', 3), ('c4', 5), ('bb3', 2), ('g3', 6)], [('c3', 3), ('g3', 3), ('c4', 6), ('bb3', 2), ('a3', 2), ('g3', 8)]][c], b, 1.0)
        line(s, 'hi', trem_v, [(q, 4 * bar) for q in (('g5', 'c5'), ('eb5', 'g5'), ('g5', 'c5'))[c]], T(b), .4, -.4, .3, .8, .2)
    for b in range(4, 60, 4): strings(s, 'pad', [['c3', 'g3', 'eb4'], ['f3', 'c4', 'g4']][b // 4 % 2], T(b), bar * 4, .35, 1.2, 1.6, .6)
    drum(s, T(64), 1, 'c3'); brass([('c3', 5)], 64, .9); s.play('lo', bass(), 'c2', T(64), 3, 90, .7, 0, a=.03, r=2.5)
    return s.mix({'sp': dict(dry=.75, wet=.2, rt=2.6), 'dr': dict(dry=.55, wet=.32, rt=3.4, lp=3500), 'ro': dict(dry=.4, wet=.3, rt=3, lp=2500), 'br': dict(dry=.4, wet=.42, rt=3.8), 'hi': dict(dry=.35, wet=.42, rt=4), 'pad': dict(dry=.4, wet=.35, rt=4, lp=4000), 'lo': dict(dry=.6, wet=.2, rt=2.5, lp=1200)}, -18, .3, 4)

@track('fight_the_keeper', -1, 'What It Keeps', keeper=1)
def what_it_keeps():
    # The Threshold Keeper: a stone thing walking. Three, three and two; a bell; and the call ground down to its low notes. C# dorian.
    s = Song(152, 124); e = .3; bar = 8 * e; T = lambda b: 1 + b * bar; roots = ['c#2', 'c#2', 'b1', 'c#2', 'e2', 'c#2', 'g#1', 'b1']
    for b in range(60):
        r = n(roots[b % 8]); lull = 26 <= b < 32; g = .55 if b < 6 or lull else .9
        for i in (0, 3, 6):
            if lull and i: continue
            s.play('st', spic_b(), r if r >= 28 else r + 12, T(b) + i * e, None, 100, g * (1 if i == 0 else .7), 0, loose=.008); s.play('st', spic_c(), r + 12, T(b) + i * e, None, 100, g * (1 if i == 0 else .7), .25, loose=.008)
            s.play('bo', marimba(), r + 24, T(b) + i * e, None, 100, g * .6, -.3, loose=.006)
        if b >= 10 and not lull:
            for i in (1, 2, 4, 5, 7): s.play('st', spic_c(), r + 12, T(b) + i * e, None, 40, .3, .3, loose=.01)
        if b >= 4 and not lull: drum(s, T(b), .95, 'c#3'); drum(s, T(b) + 3 * e, .5, 'g#2'); drum(s, T(b) + 6 * e, .65, 'c#3')
        if b % 8 == 0: s.play('be', tubular(), 'c#4', T(b), None, 90, .5, .35)
        if b % 8 == 7 and not lull and b > 6: s.play('ro', timp_roll(), 'c#3', T(b), bar, 60, .5, 0, a=1.8, r=.2, free=True)
    B = lambda *q: [(a, d * e) for a, d in q]
    def low(m, b, g=.8): line(s, 'br', trombone, m, T(b), g, .2, .05, .5, .1, 110); line(s, 'br', tuba, [(n(q) - 12, d) for q, d in m], T(b), g * .5, -.1, .05, .5, .1, 100)
    call = B(('c#3', 6), ('g#3', 10), ('f#3', 3), ('d#3', 5), ('c#3', 8)); two = B(('e3', 6), ('g#3', 6), ('b3', 4), ('a#3', 6), ('f#3', 10))
    low(call, 10); low(two, 18); low(call, 32, .9); low(two, 40, .95); low(call, 48, 1)
    for b, m in ((40, two), (48, call)): line(s, 'br', horn, m, T(b), .8, -.35, .05, .5, .1, 110)
    line(s, 'hi', trem_a, B(('g#4', 16), ('f#4', 8), ('e4', 12), ('d#4', 12)), T(26), .45, -.3, .5, 1.5, .2)
    for b in range(32, 56, 8): line(s, 'hi', trem_v, B(('c#5', 32), ('d#5', 32)), T(b), .28, -.35, .8, 1.5, .2)
    drum(s, T(60), 1, 'c#3'); low([('c#3', 3.5)], 60, .9); s.play('be', tubular(), 'c#4', T(60), None, 100, .6, .3); s.play('st', cellos(), 'c#2', T(60), 3.5, 90, .7, 0, a=.03, r=2.5)
    return s.mix({'st': dict(dry=.7, wet=.28, rt=3.4), 'bo': dict(dry=.5, wet=.35, rt=3.5, lp=3000), 'dr': dict(dry=.55, wet=.35, rt=3.8, lp=3200), 'ro': dict(dry=.4, wet=.3, rt=3, lp=2500), 'be': dict(dry=.2, wet=.5, rt=6, lp=3500), 'br': dict(dry=.38, wet=.42, rt=4), 'hi': dict(dry=.3, wet=.45, rt=4.5, lp=5000)}, -18.5, .3, 4)

@track('boss_great_crab', 0, 'Too Big for the House', great_crab=1)
def too_big_for_the_house():
    # The Great Crab: a strut in five, tuba and low bones, claws that clack on the offbeat, a bassoon rather pleased with itself. D dorian.
    s = Song(144, 131); e = .235; bar = 10 * e; T = lambda b: 1 + b * bar; roots = ['d2', 'd2', 'f2', 'g2', 'd2', 'c2', 'a1', 'a1']
    beats = (0, 3, 6, 8)  # three, three, two and two: it goes sideways
    for b in range(58):
        r = n(roots[b % 8]); hush = 24 <= b < 30; g = .6 if b < 4 or hush else .95
        for k, i in enumerate(beats):
            if hush and k in (1, 3): continue
            s.play('lo', pizz_b(), r if r >= 28 else r + 12, T(b) + i * e, None, 100, g * (1, .7, .8, .6)[k], 0, loose=.007)
            s.play('bo', marimba(), r + 24 + (0, 7, 12, 7)[k], T(b) + i * e, None, 100, g * .8, -.35, loose=.008)
            if b >= 4 and not hush: line(s, 'tu', tuba, [(r + 12 if r < 33 else r, (2.2, 2.2, 1.6, 1.6)[k] * e)], T(b) + i * e, g * (.75, .5, .6, .5)[k], .15, .03, .12, .02, 110)
        if b >= 8 and not hush:
            for i in (2, 5, 7, 9): s.play('cl', pizz_v(), n('d5') if i != 9 else n('a5'), T(b) + i * e, None, 110, .42, .45, loose=.01)  # claws
        if b >= 8 and not hush: drum(s, T(b), .95, 'd3'); drum(s, T(b) + 6 * e, .6, 'a2')
        if b >= 30:
            for i in range(10): s.play('st', spic_c(), r + 12, T(b) + i * e, None, 100 if i in beats else 45, .7 if i in beats else .28, .3, loose=.009)
        if b % 8 == 7 and not hush and b > 4: s.play('ro', timp_roll(), 'a2', T(b) + 4 * e, 6 * e, 70, .55, 0, a=1.0, r=.15, free=True)
    B = lambda *q: [(a, d * e) for a, d in q]
    strut = B(('d3', 3), ('a3', 3), ('g3', 2), ('e3', 2), ('f3', 3), ('e3', 1), ('d3', 2), ('c3', 2), ('d3', 2), ('d3', 3), ('a3', 3), ('b3', 2), ('c4', 2), ('b3', 3), ('g3', 3), ('a3', 4))
    brag = B(('a3', 3), ('d4', 3), ('c4', 2), ('b3', 2), ('c4', 3), ('a3', 3), ('g3', 4), ('f3', 3), ('g3', 3), ('a3', 2), ('f3', 2), ('e3', 6), ('d3', 4))
    def low(m, b, g=.85): line(s, 'br', trombone, m, T(b), g, .25, .04, .2, .03, 115)
    def reed(m, b, g=.8): line(s, 'wo', bassoon, m, T(b), g, -.25, .03, .15, .02, 90)
    reed(strut, 4); reed(strut, 8); low(strut, 12); reed(brag, 16); low(brag, 20)
    # it stops, and looks at you: one eye, then the other
    for b, q in ((24, 'd4'), (25, 'f4'), (26, 'e4'), (27, 'g4')): line(s, 'wo', oboe if b % 2 else clarinet, [(q, 4 * e)], T(b) + 2 * e, .5, .4 if b % 2 else -.4, .04, .3, .02, 60)
    line(s, 'hi', trem_c, [('a3', 20 * e)], T(28), .7, 0, .8, .2, .05)
    low(strut, 30, 1); line(s, 'br', horn, strut, T(30), .7, -.35, .04, .25, .04, 110); low(brag, 34, 1); reed([(n(q) + 12, d) for q, d in brag], 34, .6)
    low(strut, 38, 1); line(s, 'br', horn, [(n(q) + (5 if n(q) % 12 == 11 else 7), d) for q, d in strut], T(38), .55, -.35, .04, .25, .04, 110)
    for b in range(42, 58, 4): low(brag if b % 8 == 2 else strut, b, 1); line(s, 'br', horn, brag if b % 8 == 2 else strut, T(b), .75, -.35, .04, .25, .04, 115)
    for b in range(42, 58, 2): line(s, 'hi', trem_v, B(('d5' if b % 4 else 'a5', 10), ('c5' if b % 4 else 'g5', 10)), T(b), .32, -.35, .4, .5, .1)
    drum(s, T(58), 1, 'd3'); low([('d3', 1.2)], 58, 1); s.play('tu', tuba(), 'd2', T(58), 1.2, 115, .9, 0, a=.03, r=.6); s.play('bo', marimba(), 'd4', T(58) + 1.7, None, 60, .7, -.3); s.play('bo', marimba(), 'd3', T(58) + 2.1, None, 60, .7, .3)
    return s.mix({'lo': dict(dry=.8, wet=.15, rt=2, lp=2600), 'bo': dict(dry=.7, wet=.22, rt=2.4), 'tu': dict(dry=.55, wet=.25, rt=2.6), 'cl': dict(dry=.7, wet=.2, rt=2), 'st': dict(dry=.7, wet=.2, rt=2.4), 'dr': dict(dry=.55, wet=.3, rt=3, lp=3200), 'ro': dict(dry=.4, wet=.3, rt=3, lp=2500),
                  'br': dict(dry=.45, wet=.35, rt=3.2), 'wo': dict(dry=.6, wet=.28, rt=2.8), 'hi': dict(dry=.3, wet=.4, rt=4, lp=5000)}, -18.5, .3, 3)

@track('boss_the_gathered', 0, 'Seven in the Ring', the_gathered=1)
def seven_in_the_ring():
    # The Gathered: it listens, so the music leaves holes. A heart that is not quite in time, fingers on wood, seven voices a half step apart,
    # and one low call that never finishes. E phrygian, whose second is no step at all.
    s = Song(150, 141); bar = 2.6; T = lambda b: 1.5 + b * bar; low = ['e2', 'e2', 'c2', 'e2', 'f2', 'e2', 'b1', 'e2']
    for b in range(56):
        hush = b % 14 in (11, 12); full = b >= 14 and not hush  # everything stops, and you hear yourself
        r = n(low[b % 8])
        if not hush:
            drum(s, T(b), .75 if full else .5, 'e2'); drum(s, T(b) + .42, .5 if full else .32, 'e2')
            line(s, 'cb', bass, [(r, bar * .9)], T(b), .5 if full else .34, 0, .3, .8, .1, 60)
        if full:
            hits = (0, .325, .65, 1.3, 1.625, 2.275) if b % 2 else (0, .65, .975, 1.625, 1.95)
            for k, x in enumerate(hits): s.play('st', spic_c(), r + 12, T(b) + x, None, 100 if k in (0, 3) else 62, .75 if k in (0, 3) else .42, .25, loose=.012)
            if b % 4 == 3: s.play('ro', timp_roll(), 'e2', T(b) + bar * .4, bar * .6, 70, .5, 0, a=1.2, r=.1, free=True)
        if b % 2 == 0 and not hush:
            for k in range(3 + b % 5): s.play('fi', marimba(), n('e4') + (0, 1, 7, 8, 3)[(b + k) % 5], T(b) + 1.45 + .11 * k, None, 60, .34 - .03 * k, (-.5, .5)[k % 2], loose=.03)
        if hush and b % 14 == 11:
            line(s, 'gl', trem_v, [('b5', bar * 1.9)], T(b) + .3, .17, .3, 1.6, .2, .05)
            s.play('be', tubular(), 'e4', T(b), None, 45, .3)
    # the seven, a half step apart, thicker each time
    for b, notes in ((4, 'e4 f4'), (8, 'e4 f4 b4'), (18, 'e4 f4 b4 c5'), (28, 'e4 f4 a4 b4 c5'), (32, 'b3 e4 f4 a4 b4'), (42, 'b3 c4 e4 f4 b4 c5 e5'), (46, 'b3 c4 e4 f4 g4 b4 c5')):
        strings(s, 'cl', notes.split(), T(b), bar * 3.6, .34 + .02 * len(notes), 2.2, 1.4)
    call = [('e3', 2.6), ('b3', 1.3), ('c4', 2.6), ('b3', 1.3), ('f3', 5.2)]  # and no way home
    line(s, 'tr', trombone, call, T(14), .7, .2, .2, .8, .08, 95); line(s, 'tr', trombone, call, T(28), .8, .2, .2, .8, .08, 100)
    line(s, 'hn', horn, [(q, d) for q, (_, d) in zip(('b3', 'e4', 'g4', 'e4', 'c4'), call)], T(33), .6, -.35, .2, .8, .08, 95)
    line(s, 'vc', cellos, [('e4', 1.3), ('f4', 1.3), ('e4', 2.6), ('b3', 1.3), ('c4', 1.3), ('b3', 5.2)], T(19), .6, -.15, .15, .8, .12)
    for b in (42, 47): line(s, 'tr', trombone, call, T(b), .95, .2, .1, .8, .06, 115); line(s, 'tu', tuba, [(n(q) - 12, d) for q, d in call], T(b), .8, 0, .1, .7, .05, 110); line(s, 'hn', horn, [(q, d) for q, (_, d) in zip(('f3', 'c4', 'd4', 'c4', 'g3'), call)], T(b) + 1.3, .55, -.4, .1, .9, .08, 105)
    drum(s, T(56), .9, 'e2'); s.play('be', tubular(), 'e4', T(56), None, 60, .4); line(s, 'cb', bass, [('e2', 3)], T(56), .5, 0, .1, 2, .1, 60)
    return s.mix({'dr': dict(dry=.6, wet=.35, rt=4.5, lp=900), 'cb': dict(dry=.4, wet=.35, rt=5, lp=1400), 'st': dict(dry=.6, wet=.28, rt=3, lp=4200), 'ro': dict(dry=.3, wet=.4, rt=5, lp=1600), 'fi': dict(dry=.5, wet=.4, rt=4, lp=3600), 'gl': dict(dry=.15, wet=.5, rt=7, lp=7000),
                  'be': dict(dry=.1, wet=.5, rt=9, lp=2000), 'cl': dict(dry=.25, wet=.5, rt=7, lp=3000), 'tr': dict(dry=.4, wet=.42, rt=5), 'hn': dict(dry=.2, wet=.5, rt=6, lp=2800), 'vc': dict(dry=.35, wet=.45, rt=6, lp=3000), 'tu': dict(dry=.45, wet=.35, rt=5)}, -18.5, .3, 5)

@track('boss_true_wyrm', 0, 'Eighty Blocks of Sky', true_wyrm=1)
def eighty_blocks_of_sky():
    # The True Wyrm: the one of the three that is beautiful. Twelve quick beats to a bar that never stop turning, strings that wind round
    # one another as it does, and over them horns with a tune as long as its body. A minor, and the sky opens on F and C.
    s = Song(152, 142); e = .2; bar = 12 * e; T = lambda b: 1.0 + b * bar; roots = ['a2', 'a2', 'f2', 'f2', 'c3', 'c3', 'g2', 'e2']
    for b in range(58):
        calm = 28 <= b < 34; thick = b >= 10 and not calm; r = n(roots[b % 8])
        minor = roots[b % 8] in ('a2', 'e2'); third = 3 if minor else 4
        wind_ = (0, 7, 12, 12 + third, 19, 12 + third, 12, 7, 12, 12 + third, 12, 7)  # up its back and down again
        if b % 8 == 7: wind_ = (0, 7, 12, 15, 12, 7, 0, 7, 10, 12, 10, 7)
        for i, k in enumerate(wind_):
            on = i % 3 == 0
            if not calm: s.play('st', spic_c(), r + 12 + k - (12 if k > 12 else 0), T(b) + i * e, None, 96 if on else 58, (.62 if on else .36) * (1 if thick else .7), .3, loose=.008)
            if thick and b % 2: s.play('sv', pizz_v(), r + 24 + k - (12 if k > 12 else 0), T(b) + i * e, None, 90 if on else 55, .26 if on else .16, -.35, loose=.008)
            if calm and i % 2 == 0: s.play('hp', pizz_v(), r + 24 + k - (12 if k > 12 else 0), T(b) + i * e, None, 50, .3, (-.3, .3)[i % 4 // 2], loose=.012)
        line(s, 'cb', bass, [(r - 12 if r > 40 else r, bar * .95)], T(b), .55 if thick else .35, 0, .15, .5, .06, 70)
        if thick:
            drum(s, T(b), .85, 'a2'); drum(s, T(b) + 6 * e, .55, 'e2')
            if b % 2: drum(s, T(b) + 9 * e, .4, 'a2'); drum(s, T(b) + 10 * e, .45, 'a2')
            if b % 8 == 7: s.play('ro', timp_roll(), 'e2', T(b) + 6 * e, 6 * e, 80, .6, 0, a=.9, r=.1, free=True)
    q = 3 * e
    song = [('a3', 3 * q), ('e4', 5 * q), ('d4', q), ('c4', q), ('a3', 2 * q), ('c4', 3 * q), ('g3', q), ('e4', 3 * q), ('g4', 5 * q), ('f4', q), ('d4', q), ('b3', 2 * q), ('e4', 4 * q)]  # eight bars
    rise = [('c4', 3 * q), ('d4', q), ('e4', 4 * q), ('f4', 3 * q), ('g4', q), ('a4', 4 * q), ('g4', 3 * q), ('e4', q), ('c4', 2 * q), ('d4', 2 * q), ('b3', 4 * q), ('b3', 2 * q), ('e4', 2 * q)]
    up = lambda m, k=12: [(None if a is None else n(a) + k, d) for a, d in m]
    line(s, 'hn', horn, song, T(2), .6, -.25, .15, .8, .1, 75)
    line(s, 'hn', horn, song, T(10), .85, -.25, .1, .7, .08, 95); line(s, 'tr', trombone, up(song, -12), T(10), .5, .25, .1, .6, .08, 90)
    line(s, 'hn', horn, rise, T(18), .9, -.25, .1, .7, .08, 100); line(s, 'hi', trem_v, up(song), T(18), .34, -.35, .5, .8, .2)
    # it goes by: everything thins, and one flute is out there alone
    line(s, 'fl', flute, up(song[:8]), T(28), .5, .15, .2, .9, .15); strings(s, 'pa', ['a3', 'e4', 'c5'], T(28), bar * 3, .32, 1.6, 1.6); strings(s, 'pa', ['f3', 'c4', 'a4'], T(31), bar * 1.6, .32, 1.2, 1.2); strings(s, 'pa', ['e3', 'b3', 'g4'], T(32.6), bar * 1.4, .36, .8, .5)
    for b in (34, 42, 50):
        a, c = (song, rise) if b != 42 else (rise, song)
        line(s, 'hn', horn, a, T(b), 1, -.25, .08, .7, .06, 112); line(s, 'tr', trombone, up(a, -12), T(b), .7, .25, .08, .6, .06, 108)
        line(s, 'hi', trem_v, up(c), T(b), .42, -.35, .3, .8, .15)
        for k in range(0, 8, 2): s.play('ti', tubular(), roots[k] if k != 4 else 'c3', T(b + k), None, 60, .22)
        strings(s, 'pa', ['a3', 'e4', 'a4', 'c5'], T(b), bar * 1.9, .3, .6, .8); strings(s, 'pa', ['f3', 'c4', 'a4', 'c5'], T(b + 2), bar * 1.9, .3, .5, .8); strings(s, 'pa', ['g3', 'c4', 'e4', 'g4'], T(b + 4), bar * 1.9, .3, .5, .8); strings(s, 'pa', ['g3', 'b3', 'd4', 'g4'], T(b + 6), bar * 1.8, .3, .5, .6)
    drum(s, T(58), 1, 'a2'); line(s, 'hn', horn, [('a3', 6), ], T(58), .9, -.25, .05, 3, .1, 105); line(s, 'tr', trombone, [('a2', 6)], T(58), .7, .25, .05, 3, .1, 100); strings(s, 'pa', ['a3', 'e4', 'b4', 'c5'], T(58), 5, .4, .1, 4); s.play('ti', tubular(), 'a3', T(58), None, 70, .4)
    s.add('air', wind(150, seed=142), 0, .5)
    return s.mix({'st': dict(dry=.6, wet=.3, rt=3.4, lp=4600), 'sv': dict(dry=.5, wet=.35, rt=3.6, lp=6000), 'hp': dict(dry=.4, wet=.45, rt=6, lp=5000), 'cb': dict(dry=.45, wet=.3, rt=4, lp=1500), 'dr': dict(dry=.5, wet=.35, rt=4, lp=1600), 'ro': dict(dry=.35, wet=.35, rt=4, lp=1800),
                  'hn': dict(dry=.35, wet=.5, rt=6.5, lp=4200), 'tr': dict(dry=.35, wet=.42, rt=5.5, lp=3800), 'hi': dict(dry=.25, wet=.5, rt=6, lp=6500), 'fl': dict(dry=.3, wet=.55, rt=8), 'pa': dict(dry=.25, wet=.5, rt=7, lp=3800), 'ti': dict(dry=.1, wet=.5, rt=9, lp=2600), 'air': dict(dry=.35, wet=.3, lp=800)}, -18.5, .3, 5)

@track('after_the_fall', 0, 'After the Fall', after=1)
def after_the_fall():
    # The dragon is dead and the sky is very large. One cello finishes the call; the horns take it up; nobody cheers. D dorian.
    s = Song(148, 125)
    line(s, 'vc', cellos, [('d3', 4.4), ('a3', 6), ('g3', 2.6), ('e3', 4.6), ('d3', 9)], 7, .55, .1, .6, 1.6, .3)
    for i, (c, d) in enumerate(((['d3', 'a3', 'f4'], 12), (['c3', 'g3', 'e4'], 12), (['f3', 'c4', 'a4'], 12), (['g3', 'd4', 'b4'], 13), (['a3', 'e4', 'c5'], 12), (['f3', 'c4', 'a4', 'e5'], 14), (['g2', 'd3', 'b3', 'g4'], 13), (['d3', 'a3', 'e4', 'a4'], 20))): strings(s, 'st', c, 32 + i * 12.2, d, .3 + .05 * min(i, 5), 4.5, 6)
    line(s, 'hn', horn, [('d3', 4.4), ('a3', 6), ('g3', 2.6), ('e3', 4.6), ('d3', 7)], 57, .4, -.3, .5, 1.6, .3, 40); line(s, 'hn', horn, [('a3', 4), ('d4', 6), ('c4', 2.6), ('a3', 4.6), ('b3', 9)], 92, .5, -.3, .5, 1.6, .3, 50)
    pluck(s, 'p', soft, [('d5', 3.4), ('a5', 5), ('g5', 2.4), ('e5', 4), ('d5', 9)], 119, .6, .2, 100); s.play('b', tubular(), 'd4', 1.2, None, 40, .3); s.add('air', wind(146, seed=125), 0, .7)
    return s.mix({'vc': dict(dry=.3, wet=.55, rt=8, lp=2800), 'st': dict(dry=.28, wet=.5, rt=7.5, lp=3400), 'hn': dict(dry=.1, wet=.62, rt=8, dark=2600, lp=2800), 'p': dict(dry=.25, wet=.6, rt=9, lp=2600), 'b': dict(dry=.1, wet=.5, rt=9, lp=2000), 'air': dict(dry=.4, wet=.3, lp=700)}, -24, 1, 14)

# ------------------------------------------------------------------------------------------------ creatures and items
# Short phrases on the white notes; the game shifts them to the key of the piece that is playing (or plays them alone).

PHRASES = {}
def phrase(name, title, entities=(), items=()):
    """entities, items: what brings it in (bare names are the mod's own; '#gliding' is flying on an elytra)."""
    def wrap(f): PHRASES[name] = (f, title, entities, items); return f
    return wrap

@phrase('dragon', 'A dragon', ('cluster_dragon', 'sky_dragon'), ('draconic_compass', 'dragon_scale'))
def ph_dragon():
    s = Song(17, 101); s.play('d', timpani(), 'd3', .3, None, 40, .5)
    line(s, 'h', horn, [('d3', 2.0), ('a3', 2.6), ('g3', 1.2), ('e3', 2.6), ('d3', 4)], .4, .8, -.1, .25, 1.2, .3, 60)
    line(s, 'h', trombone, [('d3', 2.0), ('d3', 2.6), ('c3', 1.2), ('a2', 2.6), ('d3', 4)], .45, .5, .2, .3, 1.2, .3, 40)
    return s.mix({'h': dict(dry=.15, wet=.6, rt=7, dark=2500, lp=3000), 'd': dict(dry=.15, wet=.5, rt=7, lp=900)}, -24, .05, 3)

@phrase('first', 'One of the First', ('the_first',), ('first_trinket', 'tuning_fork'))
def ph_first():
    # The call backwards, as their speech is: reversed cello and glass.
    s = Song(15, 102)
    for i, (q, t) in enumerate((('d4', .3), ('e4', 2.6), ('g4', 4.7), ('a4', 6.3), ('d4', 8.6))):
        s.add('r', cellos().note(n(q) - 12, 2.6, 50, a=.05, r=1.6)[::-1], t, .6, -.3 + i * .15); s.add('r', glass().note(n(q) + 12, None, 50)[::-1], t + 1.1, .3, .4 - i * .2)
    return s.mix({'r': dict(dry=.25, wet=.55, rt=7, dark=3500, lp=5000)}, -25, .05, 3)

@phrase('drifter', 'A Void Drifter', ('void_drifter',), ('void_drifter_bucket',))
def ph_drifter():
    s = Song(16, 103)
    line(s, 'v', violas, [('a3', 2.6), ('e4', 3.4), ('d4', 1.6), ('g3', 1.8), ('a3', 4)], .3, .6, .1, .8, 1.6, .5)
    line(s, 'v', flute, [(None, 3), ('e5', 1.6), ('d5', 1.2), ('b4', 1.6), ('a4', 4)], .3, .35, -.35, .4, 1.4, .3)
    return s.mix({'v': dict(dry=.2, wet=.6, rt=7, lp=3800)}, -25, .05, 3)

HALL = dict(dry=.15, wet=.6, rt=7, dark=2800, lp=3400)

@phrase('wyrm', 'A Wyrm', ('wyrm', 'elder_wyrm', 'wyrm_shadow'), ('wyrm_scale',))
def ph_wyrm():
    s = Song(15, 104); line(s, 'b', bassoon, [('a2', 1.6), ('c3', 1.0), ('b2', 1.0), ('g2', 2.6), ('a2', 4)], .3, .6, -.2, .25, 1, .3, 40); line(s, 'b', clarinet, [(None, 4), ('e4', 1.2), ('d4', 1.2), ('a3', 4)], .3, .35, .4, .3, 1.2, .2)
    return s.mix({'b': HALL}, -25, .05, 3)

@phrase('young_dragon', 'A young dragon', ('young_dragon',))
def ph_young():
    s = Song(12, 105); line(s, 'h', mute_horn, [('d4', .7), ('a4', 1.4), ('g4', .6), ('e4', 1.2), ('d4', 2.6)], .3, .5, -.1, .1, .8, .15, 40); pluck(s, 'p', harp, [('d5', .5), ('a5', .5), ('g5', 1)], 6.2, .4, .3)
    return s.mix({'h': HALL, 'p': HALL}, -25, .05, 3)

@phrase('crawler', 'A Crawler', ('chorus_crawler', 'seam_crawler', 'chime_crawler'))
def ph_crawler():
    s = Song(13, 106); t = .4
    for i, q in enumerate('e3 g3 e3 b3 a3 e3 g3 d3 e3'.split()): s.play('z', [pizz_c, spic_c][i % 2](), q, t, None, 40, .7 - .04 * i, -.5 + .12 * i); t += [.28, .28, .5, .28, .9, .28, .28, 1.1, 1][i]
    s.play('t', trem_a(), 'e4', 2.5, 5, 40, .22, .3, a=2, r=3); s.play('t', trem_a(), 'f4', 4.5, 4, 40, .18, .3, a=1.5, r=3)
    return s.mix({'z': dict(dry=.3, wet=.5, rt=5, lp=3000), 't': HALL}, -26, .05, 3)

@phrase('grazer', 'A Breath Grazer', ('breath_grazer',), ('breathbloom_on_a_stick',))
def ph_grazer():
    s = Song(14, 107); line(s, 'f', clarinet, [('g3', 1.8), ('d4', 2.2), ('c4', 1), ('g3', 4)], .3, .5, -.2, .4, 1.2, .3); line(s, 'f', flute, [(None, 3.4), ('d5', 1.4), ('b4', 1.4), ('g4', 4)], .3, .35, .3, .4, 1.4, .3)
    return s.mix({'f': HALL}, -25.5, .05, 3)

@phrase('puffwisp', 'A Puffwisp', ('puffwisp',))
def ph_puffwisp():
    s = Song(13, 108)
    for i, q in enumerate(['g4', 'c5', 'd5', 'g5']): s.play('v', violins(), q, .3 + i * 1.3, 4.5 - i * .6, 40, .3, -.5 + .33 * i, a=1.6, r=2.4)
    s.play('g', glock(), 'g5', 5.6, None, 40, .25, .3)
    return s.mix({'v': {**HALL, 'lp': 4200}, 'g': HALL}, -26, .05, 3)

@phrase('moth', 'Moths and motes', ('chorus_moth', 'void_mote'), ('moth_dust', 'bottled_void_mote'))
def ph_moth():
    s = Song(12, 109); rng = s.rng; t = .3
    for i in range(16): s.play('k', [harp, kalimba][i % 2](), ['a4', 'c5', 'e5', 'd5', 'b4', 'g4', 'a4', 'e4'][i % 8] if i % 2 == 0 else ['a4', 'c5', 'e4', 'd4'][i // 2 % 4], t, None, 40, .4 * (1 - i / 24), rng.uniform(-.7, .7)); t += rng.choice([.14, .18, .3, .7])
    return s.mix({'k': {**HALL, 'dry': .25, 'lp': 4500}}, -26, .05, 3)

@phrase('skyfish', 'Skyfish', ('skyray', 'moonfish', 'skylance', 'gloamfish', 'tideray', 'bellfish', 'deepwisp', 'reedlance'))
def ph_skyfish():
    s = Song(12, 110)
    for r in range(3): 
        for i, q in enumerate(['c5', 'd5', 'g5', 'a5', 'c6', 'd6'][:6 - r]): s.play('h', harp(), q, .3 + r * 2.3 + i * .15, None, 45, .5 - .1 * r, -.6 + .2 * i + .2 * r)
        s.play('g', glass(), ['g5', 'a5', 'd5'][r], 1.4 + r * 2.3, None, 40, .3, .4)
    return s.mix({'h': {**HALL, 'lp': 5000}, 'g': HALL}, -26, .05, 3)

@phrase('onlooker', 'Onlookers', ('onlooker',), ('amethyst_spyglass',))
def ph_onlooker():
    s = Song(13, 111); s.play('v', trem_v(), 'b4', .3, 8, 40, .3, -.4, a=3, r=3); s.play('v', trem_v(), 'e5', 2, 7, 40, .25, .4, a=3, r=3); line(s, 'f', oboe, [('b4', 2), ('a4', 1.2), ('b4', 3.6)], 3.2, .3, 0, .4, 1.4, .2)
    return s.mix({'v': HALL, 'f': HALL}, -26, .05, 3)

@phrase('lith', 'A Lith', ('lith',))
def ph_lith():
    s = Song(17, 112)
    for q, t, d in (('d2', .3, 9), ('a2', 2.4, 8), ('e3', 4.8, 6)): s.play('o', pedal() if q != 'e3' else organ(), q, t, d, 50, .5, 0, a=1.4, r=3)
    s.play('t', tuba(), 'd2', 6.4, 4, 40, .4, .2, a=1, r=2.5)
    return s.mix({'o': dict(dry=.3, wet=.5, rt=8, lp=1200), 't': HALL}, -25, .05, 3)

@phrase('unmade', 'The Hollow, the Peeled and the Aberrant', ('hollow', 'peeled', 'hushed_peeled', 'aberrant_enderman'), ('vaulter_husk',))
def ph_unmade():
    s = Song(15, 113)
    for q, t, p in (('b3', .3, -.5), ('c4', 1.4, .5), ('e4', 3.4, -.2), ('f4', 4.6, .3)): s.play('v', trem_a(), q, t, 6, 40, .3, p, a=2.2, r=3)
    for i, q in enumerate(('e4', 'd4', 'b3')): s.add('r', cellos().note(n(q), 1.8, 40, a=.05, r=1)[::-1], 3 + i * 2.1, .5, .3 - .3 * i)
    return s.mix({'v': {**HALL, 'wow': 25}, 'r': {**HALL, 'lp': 2000}}, -26, .05, 3)

@phrase('shulker', 'A Shellless Shulker', ('shellless_shulker', 'minecraft:shulker'), ('minecraft:shulker_shell',))
def ph_shulker():
    s = Song(12, 114); line(s, 'o', oboe, [('e4', 1.1), ('c4', .9), ('b3', 1.3), ('a3', 3.6)], .3, .45, .1, .2, 1.2, .1); pluck(s, 'p', soft, [('a2', 2.2), ('e3', 2)], 4.2, .5, 0, 100)
    return s.mix({'o': HALL, 'p': HALL}, -26, .05, 3)

@phrase('tear', 'Tear Frogs and Tear Cubes', ('tear_frog', 'tear_cube'), ('void_tears_bottle', 'void_tears_bucket'))
def ph_tear():
    s = Song(12, 115); pluck(s, 'm', marimba, [('d3', .5), ('a3', .9), ('g3', .35), ('d3', 1.6), ('f3', .5), ('c3', 2)], .3, .6, -.2); line(s, 'b', bassoon, [('d2', 1.2), ('f2', 2.4)], 5, .4, .3, .2, 1, .1, 40)
    return s.mix({'m': dict(dry=.25, wet=.5, rt=5, lp=2400), 'b': HALL}, -25.5, .05, 3)

@phrase('keeper', 'The Keeper and its kind', ('threshold_keeper', 'chainbound_crawler', 'shellward', 'custodian'), ('trial_key',))
def ph_keeper():
    s = Song(16, 116); s.play('d', timpani(), 'd3', .3, None, 60, .7, free=True); s.play('d', timpani(), 'a2', 3.3, None, 50, .5, free=True); s.play('b', tubular(), 'd4', .35, None, 60, .4); line(s, 't', trombone, [('d3', 3), ('f3', 2), ('e3', 1), ('d3', 4)], .4, .5, .2, .3, 1.4, .3, 40)
    return s.mix({'d': dict(dry=.2, wet=.5, rt=6, lp=1000), 'b': {**HALL, 'lp': 1500}, 't': {**HALL, 'lp': 2000}}, -24.5, .05, 3)

@phrase('prey', 'Scutters, Shardmoles and Vaulters', ('scutter', 'hushed_scutter', 'gale_scutter', 'shardmole', 'storm_shardmole', 'vaulter'))
def ph_prey():
    s = Song(10, 117); t = .3
    for q, d in (('g3', .22), ('d4', .22), ('c4', .5), ('g3', .22), ('a3', .8), ('d4', .22), ('g4', 1)): s.play('z', pizz_v(), q, t, None, 50, .5, -.3 + t * .1); t += d
    line(s, 'c', clarinet, [('g3', .8), ('a3', .5), ('d4', 2.4)], t, .35, .3, .15, .9, .1)
    return s.mix({'z': dict(dry=.3, wet=.45, rt=4.5, lp=3600), 'c': HALL}, -26, .05, 3)

@phrase('brewer', 'A Brewer or an Ingestor', ('end_brewer', 'ingestor'), ('potion_clump',))
def ph_brewer():
    s = Song(12, 118)
    for i, q in enumerate(('e5', 'b5', 'a5', 'c5', 'g5')): s.play('g', glass(), q, .3 + i * .8, None, 50, .5, .5 * (-1) ** i)
    line(s, 'b', bassoon, [('e2', 1.6), ('g2', 1), ('a2', 3)], 2.6, .4, 0, .3, 1.2, .2, 40)
    return s.mix({'g': HALL, 'b': HALL}, -26, .05, 3)

@phrase('rift', 'Rift Gates and tethers', (), ('rift_gate', 'broken_rift_gate', 'rift_tether', 'severed_tether', 'tether_lead', 'chorus_fruit_on_a_stick', 'drifting_ender_eye'))
def ph_rift():
    s = Song(13, 119)
    for i, (q, t) in enumerate((('d4', .3), ('a4', 1.8), ('g4', 3.0), ('e5', 4.4))): s.add('r', piano().note(n(q), 3, 40, r=.3)[::-1], t, .7, -.5 + .33 * i)
    s.play('p', piano(), 'd3', 7.4, None, 40, .7); s.play('p', piano(), 'e5', 7.45, None, 30, .3)
    return s.mix({'r': HALL, 'p': HALL}, -25.5, .05, 3)

@phrase('drift', 'Crystals that pull', (), ('gravity_crystal', 'upfall_shard', 'swingline'))
def ph_drift():
    s = Song(13, 120)
    for i, q in enumerate(('g4', 'a4', 'd5', 'g5', 'a5')): s.play('g', glass() if n(q) >= 70 else kalimba(), q, .3 + i * .9, None, 50, .45, -.6 + .3 * i); s.play('v', violins(), q, .3 + i * .9, 3, 40, .16, .6 - .3 * i, a=1.2, r=2)
    return s.mix({'g': {**HALL, 'lp': 5500, 'shimmer': .15}, 'v': HALL}, -26, .05, 3)

@phrase('gliding', 'Flying', (), ('#gliding',))
def ph_gliding():
    s = Song(16, 121)
    for i, (c, t) in enumerate(((['d3', 'a3', 'e4'], .3), (['g3', 'd4', 'b4'], 3.8), (['a3', 'e4', 'd5'], 7.3))): strings(s, 'v', c, t, 4.6, .45, 1.4, 2.4, .5)
    line(s, 'h', horn, [('d3', 1.6), ('a3', 2.4), ('g3', 1), ('e4', 4)], 2.4, .45, -.3, .3, 1.4, .3, 40)
    return s.mix({'v': {**HALL, 'dry': .3, 'lp': 5000}, 'h': HALL}, -24.5, .05, 3)

# ------------------------------------------------------------------------------------------------ the catalogue

BIOMES = dict(end_wastes='wastes', obsidian_wastes='obsidian', ribbons='ribbons', duskcap_forest='duskcap', crystal_shelf='shelf', void_kelp_forest='kelp', inverted_shelf='inverted',
              first_margin='margin', chorus_grove='grove', breath_fen='fen', crystal_hollow='crystal_cave', lantern_hollow='lantern_cave', heart_hollow='heart_cave', weeping_grotto='grotto',
              deep_breach='deep', deep_shelf='deep', hushed_shoals='hushed', bone_shoals='bones', hanging_waters='waters', high_roost='sky_roost', halo='sky_halo', wyrm_cradle='sky_cradle', moult='sky_moult', starward_shoals='sky_shoals')
QUIET = ['withered', 'margin', 'hushed']  # long silences between pieces
SKY = {'roost': 'sky_roost', 'halo': 'sky_halo', 'cradle': 'sky_cradle', 'moult': 'sky_moult', 'shoals': 'sky_shoals'}

def catalogue(assets):
    """Writes music.json and the music.end.* entries of sounds.json."""
    import json
    ns = lambda q: q if q[0] == '#' or ':' in q else 'endoverhaul:' + q
    moods = {}
    for t, (_, _, _, m) in TRACKS.items():
        for k, w in m.items(): moods.setdefault(SKY.get(k, k), {})[t] = w
    book = dict(biomes={'endoverhaul:' + b: m for b, m in BIOMES.items()}, quiet=QUIET, moods=dict(sorted(moods.items())), keys={t: v[1] for t, v in TRACKS.items()},
                phrases={p: dict(entities=[ns(q) for q in v[2]], items=[ns(q) for q in v[3]]) for p, v in PHRASES.items()})
    with open(f'{assets}/music.json', 'w') as f: json.dump(book, f, indent=2); f.write('\n')
    music = {'music.end.' + t: 'music/' + t for t in TRACKS} | {'music.end.phrase.' + p: 'music/phrase/' + p for p in PHRASES}
    sounds = {}
    for k, v in json.load(open(f'{assets}/sounds.json')).items():
        if k == 'music.end.silence': sounds |= {k: v} | {m: dict(sounds=[dict(name='endoverhaul:' + f, stream=True)]) for m, f in music.items()}  # all kept together after it
        elif not k.startswith('music.end.'): sounds[k] = v
    with open(f'{assets}/sounds.json', 'w') as f: json.dump(sounds, f, indent=2, ensure_ascii=False); f.write('\n')

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/endoverhaul')
if __name__ == '__main__':
    # tracks.py [name ...]: renders pieces (ph_<name> for a phrase) into the mod. --out DIR elsewhere. --catalogue: only the json.
    args = sys.argv[1:]; out = f'{ASSETS}/sounds/music'
    if '--out' in args: i = args.index('--out'); out = args[i + 1]; del args[i:i + 2]
    if '--catalogue' in args: catalogue(ASSETS); sys.exit()
    for name in args or list(TRACKS) + ['ph_' + q for q in PHRASES]:
        ph = name.startswith('ph_'); Song.scale = {(q + (0 if ph else TRACKS[name][1])) % 12 for q in (0, 2, 4, 5, 7, 9, 11)}; f = (PHRASES[name[3:]] if ph else TRACKS[name])[0]
        write(f'{out}/phrase/{name[3:]}.ogg' if ph else f'{out}/{name}.ogg', f(), 2.5); print(name, flush=True)
