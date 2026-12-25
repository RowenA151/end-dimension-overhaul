"""The showcase at the end of the trailer (trailer.py): one player in each of the seven enhancements, one creature for each biome, the dragonkind of the sky, each for a panel
of a split picture (cutting.py, split=), and four who stand before the Eyrie Sovereign. Seed 20261214."""
from studio import Film, LOOKS
import enhancements as G
from eco_sky import MOONS, AWAY, dragon, habits, HALO, OVER
from trailer_own import GROVE
from pl_eyrie import CRYSTALS, LIVES, X, Z
E = 'endoverhaul:'
F = Film('trailer_hype', at=[3352, 62, 2028], light='low', gametime=40000)
F.player('traveler', light=8)
FOLK = ('traveler', 'kai', 'noor', 'efe', 'ari', 'makena', 'alex')
for who in FOLK[1:]: F.player(who, skin=f'{who}-deep.png', light=8)
F.mount('wyrm', E + 'wyrm', rider=None)
F.mount('elder', E + 'elder_wyrm', rider=None)
F.puppet('dragon', E + 'cluster_dragon', 'NoAI:1b')
BODY = dict(key=[50, 30], fill=.6, exposure=1.05, glow=.6)


def blow(t, who, move, ticks=16): return (t, dict(do='wind', by=who, move=move, ticks=ticks, lands=.5, sound='bettercombat:sword_slash'))


def armed(e, metal, held, off=None): return dict(G.suit(metal, e), mainhand=G.three(held, e), **({'offhand': G.gear(off, e)} if off else {}))


# who wears what, with what in the hand, where, and the one move they make
SUITS = dict(anchored=('traveler', 'diamond', 'diamond_sword', [3100, 59, 3117], 'one_handed_slash_horizontal_right', -20), drift=('kai', 'netherite', 'netherite_axe', [3991, 60, -1291], 'one_handed_slam', -20),
             upfall=('noor', 'diamond', 'mace', [3631, 60, 2193], 'two_handed_slam_heavy', -20), chained=('efe', 'iron', 'iron_axe', [3766, 58, 2880], 'one_handed_slash_horizontal_left', 20),
             pinned=('ari', 'netherite', 'netherite_sword', [1330, 60, 301], 'one_handed_stab', 20), rebound=('makena', 'diamond', 'diamond_sword', [3110, 58, -1190], 'one_handed_uppercut_right', -20), hushed=('alex', 'iron', 'iron_sword', [4123, -27, 3780], 'one_handed_slash_horizontal_right', -20))
for e, (who, metal, held, at, move, side) in SUITS.items():
    F.shot('suit-' + e, 7.2, [who], 'full', at=at, start=side, up=-2, orbit=-side * 1.6, pin=1, fill=.72, fov=34, light=dict(BODY, **(dict(exposure=1.5) if e == 'hushed' else {})), walk={who: [(0, 0, -1.6), (.8, 0, 0)]}, aim={who: [(0, [0, 1.6, 9])]}, wear={who: armed(e, metal, held)}, does=[blow(1.0, who, move)])

# one from each biome of the row, seen upright
def beast(name, kind, at, start, nbt=None, spot=(0, 0), yaw=180, light={}, **how):
    box = how.pop('box', None); F.shot(name, 6, ['it'], 'full', at=at, start=start, up=how.pop('up', 6), push=.12, light=dict(dict(key=[60, 30], fill=.55, exposure=1.1), **light), cast=[('it', E + kind, list(spot), yaw, nbt, *([box] if box else []))], **how)


STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0.0d}]'
beast('grazer', 'breath_grazer', [3100, 59, 3117], 12, 'Variant:"rose_gold",NoAI:1b', fill=.55)
beast('drifter', 'void_drifter', [3991, 60, -1331], 14, 'Large:1b,NoAI:1b', fill=.5, up=-4)
beast('crawler', 'chorus_crawler', [3631, 60, 2193], 35, STILL, fill=.5, up=10)
beast('mole', 'storm_shardmole', [1330, 60, 301], 30, STILL, fill=.45, up=12)
beast('crab', 'knucklebone', [4026, -39, 4088], 22, STILL, fill=.45, up=10, light=dict(exposure=1.5))
F.shot('moon', 6, ['moon0'], 'full', at=HALO, start=60, up=4, preroll=5, push=.15, fill=.45, walk=AWAY, cast=MOONS([60, 22, 0], [60, 22, 60], HALO, high=3, wide=3), does=habits(5, flee=0, moon=.04))

# two biomes as one flies into them, with nobody in the picture
PLAIN = dict(LOOKS['low'], fill=.5, exposure=1)
F.room('grove', 8.2, at=GROVE, eye=[(0, -10, 15, 17), (8.2, -6, 13.5, 9)], look=[16, -18, -29], fov=46, light=PLAIN, walk=dict(traveler=[(0, 0, 200, 0)]))
F.room('kelp', 8.2, at=[950, 74, -386], eye=[(0, 72, 4, -16), (8.2, 60, 3, -14)], look=[0, 2, 0], fov=60, light=dict(PLAIN, exposure=1.2), walk=dict(traveler=[(0, 0, 200, 0)]))

# the dragonkind of the sky
SKY = dict(LOOKS['low'], fill=.5, exposure=.95, haze=.003)
SWIM = lambda s, rise=2.2: [(t * .75 - 2, -14 + t * 4.4, rise * (1 if t % 4 < 2 else -1) * (.6 if t % 2 else 1), s * 3 * (1 if (t + 1) % 4 < 2 else -1)) for t in range(13)]
F.room('wyrm', 5, at=OVER, eye=[(0, -1, -4, 7.5), (5, 30, -3.6, 7.2)], look=[(0, -4.5, 1.8, 0), (5, 25.5, 1.8, 0)], fov=50, preroll=1.5, light=SKY, walk=AWAY, fly=dict(wyrm=SWIM(1, 1.6)))
F.room('elder', 5, at=OVER, eye=[(0, 0, 1.4, 12.5), (5, 29, 2, 12)], look=[(0, -6, 0, 0), (5, 23, 0, 0)], fov=50, preroll=1.5, light=SKY, walk=AWAY, fly=dict(elder=SWIM(-1, 1.1)))
F.shot('veil', 5, ['veilwing'], 'full', at=OVER, start=150, up=8, preroll=4, walk=AWAY, follow=2, fill=.8, light=dict(SKY, exposure=.8), cast=[dragon(OVER, [0, 0, 0], 0, [0, -10, 200], wide=9, high=4)])

# four of them, and the one they came for
SAND = [X - 2, 64, Z - 62]
CLEAR = [(-1 + i * .2, 'execute as @e[type=endoverhaul:void_mote] run tp @s ~ ~150 ~') for i in range(26)]  # they drift past the lens
STORM = dict(LOOKS['low'], fill=.55, exposure=1.05)
FOUR = dict(kai=-3.6, traveler=-1.2, noor=1.2, efe=3.6)
GEAR = dict(traveler=armed('anchored', 'diamond', 'diamond_sword', 'shield'), kai=armed('pinned', 'netherite', 'netherite_axe'), noor=armed('upfall', 'diamond', 'mace', 'shield'), efe=armed('drift', 'netherite', 'netherite_sword'))
OLD = dict(dragon=[(0, 0, 2.6, 1)])


def face(name, dur, eye, look, z, clips, does=(), **how):
    F.room(name, dur, at=SAND, eye=eye, look=look, light=STORM, cast=[(c[0], c[1], [c[2][0] + 2, c[2][1] - 4, c[2][2] + 62], *c[3:]) for c in CRYSTALS], walk=dict({w: [(t, x, zz - abs(x) * .25) for t, zz in z] for w, x in FOUR.items()}, **OLD), off=dict(dragon=[(-3, dur + 2)]),
           aim=dict({w: [(0, [x * .3, 4, 3])] for w, x in FOUR.items()}, dragon=[(0, [0, 1.6, -14])]), wear=GEAR, facts=dict(dragon=clips), does=[*LIVES, *CLEAR, *does], far=14, **how)


face('march', 3.4, [(0, -2.4, 1.5, -31), (3.4, -1.6, 1.3, -28)], [(0, 0, 3, 0), (3.4, 0, 3.3, 0)], [(0, -17.4), (3.4, -12.6)], [(-1, 'hold', 'warn')], fov=36)
face('stand', 3.4, [(0, 2.4, .7, -7.2), (3.4, 1, .6, -7.7)], [(0, .3, 1.6, -13), (3.4, .1, 1.6, -13)], [(0, -12.6), (.4, -12.2)], [(-1, 'hold', 'warn')], fov=64, does=[blow(1.5 + .16 * i, w, m) for i, (w, m) in enumerate((('traveler', 'one_handed_slash_horizontal_right'), ('noor', 'one_handed_slash_horizontal_left'), ('kai', 'one_handed_slash_horizontal_right'), ('efe', 'one_handed_slash_horizontal_left')))])
face('roar', 4, [(0, -5.4, .9, -21.5), (4, -4.6, .7, -19.6)], [(0, .6, 3.8, 0), (4, .8, 4.6, 0)], [(0, -12.2), (4, -11.8)], [(-1, 'hold', 'warn'), (.5, 'hold', 'perch_roar')], fov=48, sound=[(.7, 'endoverhaul:sounds/entity/cluster_dragon/roar1.ogg', 1)])
face('sovereign', 3.4, [(0, -6.4, 2.2, -12.4), (3.4, -3.2, 1.2, -14)], [(0, 0, 4.4, -2), (3.4, .4, 4.8, -2)], [(0, -34)], [(-1, 'hold', 'warn')], fov=56)
