"""The open sky: who hunts, plays with, carries and cleans whom, over the cloud sea (seed 20261214). Facts: docs/22, docs/12."""
from studio import Film
SHOAL, HALO, MOULT = [270, 340, -30], [-3422, 360, -3272], [-1309, 360, 1004]
OVER = [HALO[0] + 60, HALO[1] + 22, HALO[2]]  # plain sky all round
F = Film('eco_sky', at=SHOAL, music='sky_unchained', light='low', gametime=40000)
F.player('traveler', light=7)
F.glider('flyer', light=8, wear=dict(legs='minecraft:iron_leggings', feet='minecraft:iron_boots'))
E = 'endoverhaul:'
AWAY = dict(traveler=[(0, 0, -60, 0)])  # under the clouds, but near: without a player about, wild creatures don't stay


def key(at, x, y, z):
    """A place as the game packs it into one number."""
    x, y, z = at[0] + x, at[1] + y, at[2] + z
    n = (x & 0x3FFFFFF) << 38 | (z & 0x3FFFFFF) << 12 | y & 0xFFF
    return n - (1 << 64) if n >> 63 else n


def dragon(base, at, yaw, round_=None, nbt='', wide=16, high=6):
    """A Veilwing in the air; {round_}: what it circles."""
    n = f'Island:{key(base, *(round_ or [int(v) for v in at]))}L,IslandRadius:0' + (',' + nbt if nbt else '')
    return ('veilwing', E + 'sky_dragon', at, yaw, n, dict(wide=wide, high=high))


def lead(cast, **box):
    """The first of a school stands for all of it in the picture."""
    return [(*cast[0], box), *cast[1:]]


RAYS = lambda at, to, base, n=14, **box: lead(F.school('ray', E + 'skyray', n, at, to, base), **(box or dict(high=4, wide=20)))
MOONS = lambda at, to, base, n=11, **box: lead(F.school('moon', E + 'moonfish', n, at, to, base), **(box or dict(high=5, wide=9)))
LANCES = lambda at, to, base, n=8, **box: lead(F.school('lance', E + 'skylance', n, at, to, base), **(box or dict(high=4, wide=9)))


def habits(preroll, flee=20, moon=.1, lance=.3, ray=.24, gap=1.7):
    """How near a dragon comes before a school scatters, and how fast schools swim: slower and later than in the game where a chase has to fit in one picture. Set anew in each shot."""
    return [(.05 - preroll, dict(do='setting', name=k, value=v)) for k, v in {'skyfish.fleeRange': flee, 'moonfishSpeed': moon, 'skylanceSpeed': lance, 'skyraySpeed': ray, 'skyraySpacing': gap}.items()]


F.shot('rays', 5, ['ray0'], 'full', at=OVER, start=30, up=-20, preroll=5, push=.1, walk=AWAY, cast=RAYS([0, 10, 0], [0, 10, 60], OVER, n=10, high=2.2, wide=4.2),
       title='The open sky', text='Skyrays fly in one wide V, each in the path of the first.')
F.shot('moons', 4, ['moon0'], 'full', at=HALO, start=60, up=4, preroll=5, push=.15, walk=AWAY, cast=MOONS([60, 22, 0], [60, 22, 60], HALO, high=3.4, wide=5),
       does=habits(5, flee=0), title='Moonfish', text='A small fish in a bubble. They drift in round clouds.')
FAST = 'attributes:[{id:"minecraft:generic.flying_speed",base:0.3d}]'
F.shot('chase', 5, ['wyrm'], 'full', at=OVER, start=65, up=-6, preroll=1.5, side=-.7, walk=AWAY, follow=2,
       cast=[*MOONS([0, 0, 2], [0, 0, 60], OVER, n=9, high=2.4, wide=2.4), ('wyrm', E + 'wyrm', [0, 0, -4.5], 0, FAST, dict(wide=7, high=3.5))],
       does=habits(1.5, flee=0, moon=.04) + [(3.7, dict(do='setting', name='skyfish.fleeRange', value=6))] + [(t, {'do': 'go', 'tag': 'wyrm', 'with': w, 'speed': 2}) for t, w in ((-1, 'moon0'), (.8, 'moon3'), (2, 'moon0'), (3.2, 'moon4'), (4.2, 'moon2'))],
       title='Wyrm and Moonfish', text='It chases them for play and catches none.')
F.shot('hunter', 4, ['veilwing'], 'full', at=OVER, start=35, up=-12, preroll=3, walk=AWAY, cast=[dragon(OVER, [0, 6, 0], 0, [0, -10, 30], wide=11, high=5)], does=habits(3, flee=0),
       title='Veilwing', text='The hunter of this sky.')
F.shot('stoop', 4, ['ray5', 'ray6'], 'full', at=OVER, start=40, up=-14, preroll=1.5, walk=AWAY, follow=2,
       cast=[*[(*c[:5], dict(high=2.8, wide=3.4)) for c in RAYS([0, 0, 0], [0, 0, 60], OVER, n=7)], dragon(OVER, [0, 11, -46], 0, wide=10, high=4)], does=habits(1.5, flee=0, ray=.05, gap=1.3) + [(2, dict(do='setting', name='skyfish.fleeRange', value=5)), (-1.1, dict(do='call', tag='veilwing', what='goFeed'))],
       title='Veilwing and Skyrays', text='It dives through the pack in one pass.')
F.shot('carry', 5, ['veilwing'], 'full', at=HALO, start=30, up=0, preroll=3, walk=AWAY,
       cast=[dragon(HALO, [60, 24, 0], 0, [60, 0, 30], nbt='Passengers:[{id:"endoverhaul:skyray"}]', wide=11, high=5)], text='What it catches it eats on the wing.')
F.shot('glide', 5, ['flyer'], 'full', at=OVER, start=145, up=12, preroll=5, lift=.5, fill=.32, walk=AWAY, cast=RAYS([0, 0, 0], [0, 0, 60], OVER, n=11),
       along=dict(flyer='ray0'), fly=dict(flyer=[(-1, 0, 1.6, -1.4), (0, 0, 1.6, -1.2), (5, 0, 1.3, .4), (6, 0, 1.3, .7)]), does=habits(5),
       title='Traveler and Skyrays', text='Glide with three or more and they push you on.')
F.shot('lift', 5, ['flyer', 'moon0'], 'full', at=OVER, start=64, up=4, preroll=5, fill=.85, walk=AWAY, cast=MOONS([0, 0, 0], [0, 0, 60], OVER, high=3.4, wide=5),
       beside=dict(flyer='moon0'), fly=dict(flyer=[(-1, 1, -4, -20), (0, .5, -3, -7), (2, .5, -1, 1), (5, .5, 5, 9), (6, .5, 7, 12)]),
       does=habits(5), title='Traveler and Moonfish', text='Moonfish lift you.')
CRAG = [3640, 411, 3574]
SETTINGS = {'skylance.circle': 5, 'skylance.poise': 8}  # they wait for the blow, and come soon after it
F.shot('strike', 6, ['traveler'], 'full', at=CRAG, start=60, up=-2, preroll=1.6, fill=.36, lift=-1, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [0, 1.4, 3])]), watch=dict(traveler='lance'),
       cast=F.school('lance', E + 'skylance', 7, [0, 1.3, 1.9], [.5, 2, 2.4], CRAG, radius=2), wear=dict(traveler=dict(offhand='minecraft:shield', chest='minecraft:iron_chestplate')),
       does=habits(1.6, lance=.02) + [(-1.5, dict(do='setting', name=k, value=v)) for k, v in SETTINGS.items()] + [(.7, 'traveler', 'attack', 'lance0', 'right'), (1, 'traveler', 'use', dict(off=1))],
       title='Traveler and Skylances', text='Strike one and the school strikes back, one at a time.')
SEAT = [-1343, 355, 1010]
F.shot('groom', 5, ['rasp'], 'full', at=SEAT, start=165, up=55, facing=0, air=['rasp'], preroll=5, walk=AWAY,
       cast=[('veilwing', E + 'sky_dragon', [0, 0], 0, None, dict(wide=5, high=4)), ('rasp', E + 'rasp', [0, 6, 0], 0, None, dict(wide=2.4, high=1.4))],
       does=[(-4.5, dict(do='call', tag='veilwing', what='sitForTests')), (-4, {'do': 'call', 'tag': 'rasp', 'what': 'board', 'with': 'veilwing'})],
       title='Rasp and Veilwing', text='A Rasp scrapes the old skin off a resting Veilwing.')

