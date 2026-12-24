"""The open sky: who hunts, plays with, carries and cleans whom, over the cloud sea (seed 20261214). Facts: docs/22, docs/12."""
from studio import Film
SHOAL, HALO, MOULT = [270, 340, -30], [-3422, 360, -3272], [-1309, 360, 1004]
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

F.shot('rays', 5, ['ray0'], 'full', at=SHOAL, start=22, up=-4, preroll=5, push=.1, walk=AWAY, cast=RAYS([-40, 20, 20], [40, 20, 20], SHOAL, high=3.5, wide=7),
       title='The open sky', text='Skyrays fly in one wide V, each in the path of the first.')
F.shot('moons', 4, ['moon0'], 'full', at=HALO, start=60, up=4, preroll=5, push=.15, walk=AWAY, cast=MOONS([60, 22, 0], [60, 22, 60], HALO, high=3.4, wide=5),
       title='Moonfish', text='A small fish in a bubble. They drift in round clouds.')
F.shot('chase', 5, ['wyrm'], 'full', at=HALO, start=148, up=14, preroll=1.8, walk=AWAY, follow=2,
       cast=[*MOONS([60, 22, 4], [60, 22, 60], HALO, n=16, high=5, wide=8), ('wyrm', E + 'wyrm', [60, 23, -11], 0, None, dict(wide=8, high=3))],
       does=[(t / 2, {'do': 'go', 'tag': 'wyrm', 'with': 'moon2', 'speed': 6}) for t in range(-3, 9)],
       title='Wyrm and Moonfish', text='It chases them for play and catches none.')
F.shot('hunter', 4, ['veilwing'], 'full', at=MOULT, start=35, up=4, preroll=3, walk=AWAY, cast=[dragon(MOULT, [20, 10, 70], -90, [0, 0, 70])],
       title='Veilwing', text='The hunter of this sky.')
F.shot('stoop', 5, ['ray0'], 'full', at=MOULT, start=38, up=4, side=.45, preroll=5, walk=AWAY, follow=1.5,
       cast=[*RAYS([-14, 6, 80], [70, 6, 80], MOULT, high=6, wide=12), dragon(MOULT, [-52, 20, 80], -90, wide=13, high=5)], does=[(-1.1, dict(do='call', tag='veilwing', what='goFeed'))],
       title='Veilwing and Skyrays', text='It dives through the pack in one pass.')
F.shot('carry', 5, ['veilwing'], 'full', at=HALO, start=30, up=0, preroll=3, walk=AWAY,
       cast=[dragon(HALO, [60, 24, 0], 0, [60, 0, 30], nbt='Passengers:[{id:"endoverhaul:skyray"}]', wide=11, high=5)], text='What it catches it eats on the wing.')
F.shot('glide', 5, ['flyer'], 'full', at=SHOAL, start=140, up=14, preroll=5, fill=.2, walk=AWAY, cast=RAYS([-40, 20, 20], [40, 20, 20], SHOAL, high=3.5, wide=7),
       beside=dict(flyer='ray0'), fly=dict(flyer=[(-1, -17, 1, 1.5), (0, -11, 1.2, 1.5), (5, 19, 2.5, 1.5), (6, 25, 2.8, 1.5)]),
       title='Traveler and Skyrays', text='Glide with three or more and they push you on.')
OVER = [HALO[0] + 60, HALO[1] + 22, HALO[2]]
F.shot('lift', 5, ['flyer', 'moon0'], 'full', at=OVER, start=64, up=4, preroll=5, fill=.85, walk=AWAY, cast=MOONS([0, 0, 0], [0, 0, 60], OVER, high=3.4, wide=5),
       beside=dict(flyer='moon0'), fly=dict(flyer=[(-1, 1, -4, -20), (0, .5, -3, -7), (2, .5, -1, 1), (5, .5, 5, 9), (6, .5, 7, 12)]),
       title='Traveler and Moonfish', text='Moonfish lift you.')
CRAG = [3640, 411, 3574]
F.shot('strike', 6, ['traveler'], 'full', at=CRAG, start=60, up=4, preroll=1.6, fill=.25, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, 'lance0')]),
       cast=LANCES([.6, 1.8, 6], [.6, 3, -20], CRAG), does=[(.3, 'traveler', 'attack', 'lance0', 'right'), (1, 'traveler', 'use', dict(off=1))], wear=dict(traveler=dict(offhand='minecraft:shield', chest='minecraft:iron_chestplate')),
       title='Traveler and Skylances', text='Strike one and the school strikes back, one at a time.')
SEAT = [-1343, 355, 1010]
F.room('groom', 5, [[0, 1.6, 9.6, -4.2], [5, .6, 9.2, -4.4]], [-.3, 4, 1.6], fov=42, at=SEAT, preroll=5, walk=AWAY,
       cast=[('veilwing', E + 'sky_dragon', [0, 0], 0, None, dict(wide=5, high=4)), ('rasp', E + 'rasp', [0, 6, 0], 0, None, dict(wide=3, high=2))],
       does=[(-4.5, dict(do='call', tag='veilwing', what='sitForTests')), (-4, {'do': 'call', 'tag': 'rasp', 'what': 'board', 'with': 'veilwing'})],
       title='Rasp and Veilwing', text='A Rasp scrapes the old skin off a resting Veilwing.')

