"""The Chorus Grove, who lives on whom: dragon, blooms, Grazer, moth, Crawler, and the First once the dragon is dead (seed 20261214)."""
from studio import Film
X, Y, Z = 3358, 62, 2022                         # a clearing in the grove below the Eyrie of domain 0 0
F = Film('eco_grove', at=[X, Y, Z], music='grove_grown_thick', light='low')
F.player('traveler', light=5)
F.actors['sovereign'] = dict(type='endoverhaul:cluster_dragon')

MOSS = [(0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (-1, 1), (2, 0), (0, -1), (1, -1), (-2, 1), (-2, 0), (2, 1), (0, 2), (-1, -1), (3, 1), (1, 2), (-3, 1), (-2, -2), (2, -2)]
BLOOMS = [(0, 0), (-2, 1), (2, 1), (1, -1), (-1, -1), (0, 2), (3, 1), (-2, -2)]


def put(x, y, z, block): return f'execute in minecraft:the_end run setblock {X + x} {Y + y} {Z + z} {block}'
def fill(x0, y0, z0, x1, y1, z1, block): return f'execute in minecraft:the_end run fill {X + x0} {Y + y0} {Z + z0} {X + x1} {Y + y1} {Z + z1} {block}'


def bed(t, blooms=BLOOMS, late={}, plants=(), held=False, state='active'):
    """The same clearing at the start of every shot: a bed of moss with blooms, set down at {t} ({late}: some of them later) and chorus
    ({held}: something unseen over it keeps it from growing)."""
    out = [(t, f'endoverhaul domain set 0 0 {state}'), (t, fill(-5, 0, -5, 5, 4, 5, 'air')), (t, fill(-5, -1, -5, 5, -1, 5, 'end_stone'))]
    out += [(t + .05, put(x, -1, z, 'endoverhaul:breath_moss')) for x, z in MOSS]
    out += [(t + .02, 'block', 'forget', (X + x, Y, Z + z)) for x, z in blooms]
    out += [(late.get((x, z), t + .1), put(x, 0, z, 'endoverhaul:breathbloom[open=true]')) for x, z in blooms]
    for x, z, high in plants:
        out += [(t + .08, put(x, -1, z, 'end_stone'))] + [(t + .1, put(x, y, z, 'chorus_plant[down=true,up=true]')) for y in range(high)] + [(t + .1, put(x, high, z, 'chorus_flower')), (t + .09, put(x, high + 2, z, 'light[level=0]') if held else put(x, high + 2, z, 'air'))]
    return out


GRAZER, MOTH, CRAWLER, FIRST = ('endoverhaul:' + k for k in ('breath_grazer', 'chorus_moth', 'chorus_crawler', 'the_first'))
WILD = 'PersistenceRequired:0b'
up = lambda high, wide=2.4, tall=1.6: dict(rise=high, high=tall, wide=wide)

GRAZERS = [('g1', GRAZER, [-3, -9], 90, None, up(14)), ('g2', GRAZER, [-9, -2], 60, 'Variant:"rose_gold"', up(12)), ('g3', GRAZER, [-1, -3], 80, 'Variant:"lavender"', up(12))]
nest = lambda t, *who: [(t, w, 'nest') for w in who]

F.room('grove', 5, eye=[(0, 0, 19, -18), (5, -1.5, 17.5, -15.5)], look=[-6, 9, 6], cast=GRAZERS, does=bed(-1.1) + nest(-.9, 'g1', 'g2', 'g3'), title='The Chorus Grove', text='A forest that lives on its dragon.')
F.room('dragon', 5, eye=[(0, 1.5, 1.3, -6.5), (5, 1, 1.5, -5.8)], look=[0, 5, 6], light=dict(key=[70, 30], fill=.7, exposure=1.55), title='Sovereign and Breathbloom', text='The blooms stay open while the Eyrie Sovereign lives.',
       walk=dict(sovereign=[(0, 24, 9, 19), (5, -20, 7.5, 12)]), aim=dict(sovereign=[(0, [200, 0, 40])]), does=bed(-1.1))
F.shot('eat', 6, [dict(at=[0, .6, 0], high=3, wide=4)], 'full', start=30, up=12, push=.1, title='Grazer and Breathbloom', text='A Breath Grazer swoops down and eats one. The bloom shuts.',
       cast=[('grazer', GRAZER, [.5, -2.6], 0, None, up(7))], does=bed(-1.1, late={b: -.4 for b in BLOOMS[1:]}, blooms=BLOOMS[:3] + BLOOMS[5:7]) + [(-.7, 'grazer', 'begin', dict(goal='SwoopGoal'))])
F.shot('calf', 5, [dict(at=[-.6, .8, -1.2], high=2.8, wide=4.6)], 'full', start=50, up=8, push=.05, title='Grazer and calf', text='Fed, two Grazers raise a calf.',
       cast=[('g1', GRAZER, [0, -1.5], 0, 'InLove:600', up(1.4)), ('g2', GRAZER, [0, 1.5], 180, 'InLove:600,Variant:"rose_gold"', up(1.4))], does=bed(-1.1, blooms=BLOOMS[5:]) + nest(-.9, 'g1', 'g2'))
F.shot('orbs', 5, ['grazer'], 'full', fill=.42, start=60, up=6, orbit=16, title='Moth and Grazer', text='Chorus Moths circle the breath a Grazer carries.',
       cast=[('grazer', GRAZER, [0, 0], 200, None, up(1.4))] + [(f'm{i}', MOTH, [x, z], 0, None, up(2.2, 1, .6)) for i, (x, z) in enumerate([(2, 1), (-2, 1), (0, -2)])], preroll=2,
       does=bed(-1.9) + nest(-1.7, 'grazer') + [(-1.6, f'm{i}', 'meet', dict(at='grazer', name='orbs')) for i in range(3)])
F.shot('grow', 5, [dict(at=[0, .5, 0], high=2.9, wide=2.4)], 'full', start=160, up=3, push=.12, title='Moth and chorus', text='A moth rests on a chorus flower, and the flower grows.',
       cast=[('moth', MOTH, [2, 1], 100, None, up(3.2, 1, .6))], preroll=2.6, does=bed(-2.5, blooms=BLOOMS[1:3] + BLOOMS[4:5] + BLOOMS[6:], plants=[(0, 0, 1)], held=True) + [(-2.5, dict(do='setting', name='mothPollinateChance', value=0)), (-2, 'moth', 'begin', dict(goal='SettleGoal')), (2.9, put(0, 3, 0, 'air')), (2.95, dict(do='setting', name='mothPollinateChance', value=1)), (3, 'moth', 'pollinate')])
F.shot('chew', 5, [dict(at=[.3, .1, 0], high=2.2, wide=2)], 'full', start=-50, up=8, push=.1, title='Crawler and chorus', text='The Chorus Crawler chews on the plant, and it grows.',
       cast=[('crawler', CRAWLER, [1.2, .2], 90)], preroll=4, does=bed(-3.9, blooms=[BLOOMS[1], BLOOMS[7], (0, 2)], plants=[(0, 0, 1)]) + [(-3.4, 'crawler', 'begin', dict(goal='FeedGoal', pos=[X, Y, Z]))])
F.shot('creep', 5, [dict(at=[.9, .1, .2], high=3, wide=3)], 'full', start=-25, up=5, title='Crawler and moth', text='It creeps up on a resting moth, but the moth always gets away.',
       cast=[('moth', MOTH, [0, 0], 90, None, dict(rise=1.02, high=.7, wide=1.2)), ('crawler', CRAWLER, [3.2, .4], 90)], preroll=1.6,
       does=bed(-1.5, blooms=[(-2, 1), (-1, -1), (-2, -2)], plants=[(0, 0, 0)], held=True) + [(-1.3, 'moth', 'rest'), (-1.25, 'crawler', 'meet', dict(at='moth', name='creep'))])
F.room('bottle', 4, eye=[(0, 3, 1.6, .1), (4, 2.6, 1.5, .2)], look=[0, .95, .95], fov=50, light=dict(key=[60, 25]), title='Traveler and Breathbloom', text='A glass bottle takes the breath. The bloom shuts for a day.',
       walk=dict(traveler=[(0, 0, 1.7)]), aim=dict(traveler=[(0, [0, .4, 0])]), wear=dict(traveler=dict(mainhand='minecraft:glass_bottle')),
       does=bed(-1.1, blooms=BLOOMS[:2] + BLOOMS[3:5] + BLOOMS[7:]) + [(1.4, 'traveler', 'touch', (X, Y, Z))])
F.shot('shut', 5, [dict(at=[0, .1, 0], high=1.4, wide=3)], 'full', start=150, up=12, push=.12, title='When the dragon dies', text='Every bloom in its land shuts.',
       does=bed(-1.1, late={b: -.9 + i * .22 for i, b in enumerate(BLOOMS[:7])}, blooms=BLOOMS[:7]) + [(1.0, 'endoverhaul domain set 0 0 slain')])
F.shot('hunt', 6, ['first', 'grazer'], 'full', fill=.54, walk=dict(traveler=[(0, 0, -60, 0)]), start=70, up=6, title='The First and Grazer', text='Only now do the First come in to hunt.',
       cast=[('first', FIRST, [5, 0], 90, None, dict(high=2.9, wide=1)), ('grazer', GRAZER, [-2, 0], 200, WILD, up(.8))], does=bed(-1.1, state='slain') + nest(-.9, 'grazer') + [(.3, 'first', 'hunt', 'grazer')])
