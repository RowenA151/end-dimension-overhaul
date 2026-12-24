"""The Breath Fen as a place: its steps and pools, the ride up the Rookery Stack, who lives there, and what is left once the dragon is dead (seed 20261214)."""
from studio import Film
X, Y, Z = 790, 57, 640                           # the hollow under a Rookery Stack, in the domain 0 0
F = Film('pl_fen', at=[X, Y, Z], music='fen_breath_on_moss', light='low')
F.player('traveler', light=6)
F.lifted('rider', light=12)  # the same traveler, off the ground: up the tear-fall
SW = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')
SIDE = dict(key=[65, 28])  # from the side: faces and dark bodies stay readable
AIR = (-1.1, dict(do='setting', name='fenPools', value=2000))  # its motes thin, or they hang before the lens
WIDE = dict(eye=[(0, -12, 7.6, 23), (5, -11, 7, 21)], look=[-1, 4.8, -5], fov=58)  # the first and the last picture are the same view
GRAZER, FROG, CUBE = ('endoverhaul:' + k for k in ('breath_grazer', 'tear_frog', 'tear_cube'))
LEDGE = lambda high: dict(rise=high, high=1.6, wide=2.4)
BLOOM = (X - 3, Y, Z + 10)

# the land follows its dragon's death in seconds instead of days ; the Dragon Heart in the Heart Hollow under this fen would keep it alive, so that goes too
FAST = {'life.fadeDays': 0, 'heartHollow.lifeStrength': 0, 'heartHollow.fadeDays': 0, 'dieMinutes': .3, 'lifeCatchup.frontSpeed': 0, 'budgetMicros': 50000, 'blocksPerTick': 4096, 'readsPerTick': 262144, 'checksPerTick': 1024, 'sweepPerTick': 4096}


def end(command): return f'execute in minecraft:the_end run {command}'


F.room('fen', 5, **WIDE, does=[(-1.1, 'endoverhaul domain set 0 0 active'), AIR], walk=dict(traveler=[(0, -7.6, 15.2), (5, -5.4, 11)]), wear=dict(traveler=SW),
       title='Breath Fen', text='A mossy hollow that steps down to pools of Void Tears.')
F.room('ride', 5, eye=[(0, -4.1, 1.9, -2.4), (1, -4.1, 1.9, -2.6), (4.2, -4.8, 21.4, -2.8), (5, -4.6, 21.8, -2.6)], look=[(0, -2.3, 1, -7.2), (1, -1.9, 1.2, -8.4), (4.2, -1.9, 20.9, -8.4), (5, -1, 20.9, -7.4)], fov=50, light=SIDE, does=[AIR],
       walk=dict(rider=[(0, -3, 0, -5.8), (.5, -2.4, 0, -7.1), (.9, -2.05, 0, -8.1), (1.2, -2.05, .9, -8.1), (4, -2.05, 19.4, -8.1), (4.3, -1.9, 20.05, -8), (5, -.4, 20, -7.2)]), aim=dict(rider=[(0, [-2, 2, -9]), (.9, [-2, 2, -9.4]), (1.6, [-6, 9, -2]), (3.6, [-6, 21, -2]), (4.4, [2, 21.6, -5]), (5, [5, 21.6, -3])]), wear=dict(rider=SW),
       title='The Rookery Stack', text='Step into the tear-fall and it carries you to the top.')
F.room('ledges', 4.5, eye=[(0, 14, 11, 3), (4.5, 12, 12, 1)], look=[5, 12, -9], fov=50, light=SIDE, cast=[('g1', GRAZER, [8.6, -9.4], 60, None, LEDGE(9.4)), ('g2', GRAZER, [5.4, -9], 350, 'Variant:"lavender"', LEDGE(15.6)), ('g3', GRAZER, [9, -4], 200, 'Variant:"rose_gold"', LEDGE(9))],
       does=[AIR] + [(-.9, g, 'nest') for g in ('g1', 'g2', 'g3')], title='Breath Grazers', text='They nest on its mossy ledges.')
F.room('pool', 5, eye=[(0, -6.4, 5, 15.4), (5, -7.2, 4.4, 14.5)], look=[-12.6, .3, 9.4], fov=50, light=dict(key=[-35, 50]), does=[AIR],
       cast=[('a', CUBE, [-12, 10.6], 200, 'Size:1,MergeCooldown:600,DrinkCooldown:26'), ('b', CUBE, [-14, 10], 90, 'Size:0,MergeCooldown:600,DrinkCooldown:600'), ('f', FROG, [-8, 8.4], 60), ('g', FROG, [-10.5, 13.4], 160)],
       title='The tear pools', text='Tear Cubes drink here and grow. Tear Frogs sit at the rim.')
F.room('ingestor', 5, eye=[(0, 1.6, 5.4, 16.6), (5, 1.4, 5, 15.4)], look=[3, 3.4, 9.5], fov=52, light=SIDE, cast=[('i', 'endoverhaul:ingestor', [5.4, 9.4], 60, 'Seed:{id:"minecraft:phantom_membrane",count:1},Stock:6')],
       walk=dict(traveler=[(0, -.6, 3, 11), (1.3, 2.4, 3, 10.4)]), aim=dict(traveler=[(0, 'i')]), does=[AIR, (2.4, 'traveler', 'give', 'i')],
       title='The Ingestor', text='Give it a seed and it grows more. Take them by hand.')
F.room('bottle', 4, eye=[(0, -4.7, 1.9, 9.7), (4, -4.4, 1.8, 9.9)], look=[-2.6, .75, 10.3], fov=58, light=SIDE, walk=dict(traveler=[(0, -2.2, 11.7)]), aim=dict(traveler=[(0, [-5, 1.6, 9]), (.4, [-5, 1.6, 9]), (.9, [-2.8, .4, 10.2])]), wear=dict(traveler=dict(mainhand='minecraft:glass_bottle')),
       does=[AIR, (-1.1, 'block', 'forget', BLOOM), (-1, end('setblock %d %d %d endoverhaul:breathbloom[open=true]' % BLOOM)), (1.8, 'traveler', 'touch', BLOOM)], title='Breathblooms', text='A glass bottle on an open bloom fills with Dragon\'s Breath.')
F.room('dead', 6, **WIDE, preroll=13, does=[AIR] + [(-12.9, dict(do='setting', name=n, value=v)) for n, v in FAST.items()] + [(-12.7, end('setblock 762 29 638 air')), (-12.6, 'endoverhaul domain set 0 0 slain')],
       title='When the dragon dies', text='The moss greys, the pools dry, and the herds stay away.')
