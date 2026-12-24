"""The Chorus Grove as a place: its trees, the geode in a trunk, growing a tree, picking fruit, a Chorus Nest and an End Brewer (seed 20261214)."""
from studio import Film
ELDER = [3113, 61, 3130]                         # the Elder Pith of a living grove; everything else stands within 90 blocks of it
TRUNK = [3073, 60, 3086]                         # a great tree with a geode in its foot
OPEN = [3082, 57, 3042]                          # level open ground among the trees
NEST = [3083, 59, 3113]                          # a wild Chorus Nest two blocks up a chorus stem, a fallen tree behind it
BUD, POT = [3097, 59, 3124], [3100, 59, 3117]    # the level ground north-west of the Elder
F = Film('pl_grove', at=ELDER, music='grove_grown_thick', light='low')
F.player('traveler', light=5)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
SOFT = dict(key=[60, 30], fill=.5, exposure=1.25)


def put(at, x, y, z, block, how=''): return f'execute in minecraft:the_end run setblock {at[0] + x} {at[1] + y} {at[2] + z} {block}{how}'
def fill(at, a, b, block): return f'execute in minecraft:the_end run fill {at[0] + a[0]} {at[1] + a[1]} {at[2] + a[2]} {at[0] + b[0]} {at[1] + b[1]} {at[2] + b[2]} {block}'


F.room('grove', 4.5, eye=[(0, 5, 19, -50), (4.5, 4, 16, -41)], look=[0, 13, 0], fov=60, light=SOFT,
       cast=[('g1', 'endoverhaul:breath_grazer', [9, -30], 80, None, dict(rise=17)), ('g2', 'endoverhaul:breath_grazer', [13, -24], 80, 'Variant:"rose_gold"', dict(rise=20))], title='The Chorus Grove', text='Tall trees with wide, flat crowns. Their wood makes planks.')
F.room('elder', 5, eye=[(0, -17, -.3, -6.4), (5, -15.8, -.4, -5.9)], look=[(0, 0, 4, 0), (1.2, 0, 5, 0), (4.2, 0, 12, 0), (5, 0, 12.4, 0)], fov=74, light=SOFT, wear=SW,
       walk=dict(traveler=[(0, -12.6, -3), (2.2, -9, -2)]), aim=dict(traveler=[(0, [0, 2, 0]), (1.6, [0, 2, 0]), (2.4, [0, 22, 0])]), does=[(-1.1, fill(BUD, (0, 0, 0), (0, 1, 0), 'air'))], title='Elder Pith', text='The biggest tree, 30 blocks high or more.')
F.room('geode', 5, at=TRUNK, eye=[(0, -2.6, 2.1, 5.9), (5, -1.8, 2, 4.9)], look=[.35, 1.6, 1], fov=60, light=SOFT, wear=dict(traveler=dict(mainhand='minecraft:iron_axe')),
       walk=dict(traveler=[(0, .9, 3.6), (1, .5, 2.7)]), aim=dict(traveler=[(0, [0, 2.2, 1]), (2.2, [0, 2.2, 1]), (2.5, [0, 1.3, 1]), (4, [0, 1.6, 0])]), title='A geode inside', text='A trunk with a thick foot hides amethyst that grows back.',
       does=[(-1, put(TRUNK, 0, y, 1, 'endoverhaul:chorus_pith')) for y in (1, 2)] + [(t, 'traveler', 'swing') for t in (1.2, 1.55, 1.9, 2.6, 2.95, 3.3)] + [(2.1, put(TRUNK, 0, 2, 1, 'air', ' destroy')), (3.5, put(TRUNK, 0, 1, 1, 'air', ' destroy'))])
F.room('grow', 6, at=OPEN, eye=[(0, -2, 1.6, -4.2), (1.7, -2.3, 1.7, -4.8), (3.4, -9, 3, -19), (6, -9.6, 3.2, -20.5)], look=[(0, .5, .7, 0), (1.7, .5, .8, 0), (3.4, 0, 8.5, 0), (6, 0, 9, 0)], fov=66, light=SOFT, wear=dict(traveler=dict(mainhand='minecraft:bone_meal')),
       walk=dict(traveler=[(0, 2.2, -.8), (1.9, 2.2, -.8), (2.8, 3.8, -3.4)]), aim=dict(traveler=[(0, [0, .3, 0]), (2, [0, .3, 0]), (3, [0, 14, 0])]), title='Grow a tree', text='Plant four Grove Sprouts in a square and use Bone Meal.',
       does=[(-1.1, fill(OPEN, (-13, 0, -13), (13, 24, 13), 'air')), (-1.05, fill(OPEN, (-1, -1, -1), (2, -1, 2), 'endoverhaul:breath_moss')), (-1, fill(OPEN, (-1, 0, -1), (0, 0, 0), 'endoverhaul:grove_sprout')),
             (-1, 'traveler', 'setting', dict(name='sproutBonemealChance', value=1)), (-1, 'traveler', 'setting', dict(name='slimShare', value=0)),
             (1.5, 'traveler', 'swing'), (1.6, 'traveler', 'touch', (OPEN[0] - 1, OPEN[1], OPEN[2] - 1))])
F.room('pick', 4, at=BUD, eye=[(0, -2.2, 1.8, 2.4), (4, -1.9, 1.7, 2)], look=[.4, 1.2, .4], fov=60, light=SOFT, walk=dict(traveler=[(0, 2.2, 1.8), (1, 1.3, 1.2)]), aim=dict(traveler=[(0, [0, 1.4, 0])]), title='Ripe chorus', text='Right-click a ripe bud: it drops fruit and ripens again.',
       does=[(-1, put(BUD, 0, 0, 0, 'endoverhaul:stabilised_chorus_plant[down=true,up=true]')), (-.95, put(BUD, 0, 1, 0, 'endoverhaul:stabilised_chorus_flower[age=5]')), (1.5, 'traveler', 'swing'), (1.6, 'traveler', 'touch', (BUD[0], BUD[1] + 1, BUD[2]))])
CRAWLER = '{entity_data:{id:"endoverhaul:chorus_crawler"},ticks_in_hive:0,min_ticks_in_hive:%d}'
F.room('nest', 5, at=NEST, eye=[(0, 4.4, 1.9, 4.2), (5, 3.6, 1.8, 3.5)], look=[-.7, 1.2, .5], fov=62, light=SOFT, wear=SW, walk=dict(traveler=[(0, -1, 5.6), (1.4, -1.7, 3.3)]), aim=dict(traveler=[(0, [0, 2, 0]), (3, [0, 2, 0]), (3.6, [1, .3, 1])]),
       title='A Chorus Nest', text='Chorus Crawlers come out when you are near.',
       does=[(-1, 'execute in minecraft:the_end run data merge block %d %d %d {crawlers:[%s]}' % (NEST[0], NEST[1] + 2, NEST[2], ','.join(CRAWLER % t for t in (42, 62, 84))))])
F.room('brewer', 5.5, at=POT, eye=[(0, -2.5, 1.7, -2.6), (5.5, -2.1, 1.6, -2.2)], look=[.1, 1, .1], fov=58, light=SOFT, cast=[('brewer', 'endoverhaul:end_brewer', [.9, -.9], 45, 'NoAI:1b')], wear=dict(traveler=dict(mainhand='minecraft:sugar')),
       walk=dict(traveler=[(0, -.7, .8)]), aim=dict(traveler=[(0, [.9, .6, -.9])]), title='An End Brewer', text='Feed it an ingredient, and it brews a potion for you.',
       does=[(-1, 'traveler', 'setting', dict(name='brewTicks', value=44)), (1, 'traveler', 'swing'), (1.1, 'traveler', 'give', 'brewer'), (1.9, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air')), (4.2, 'traveler', 'swing'), (4.3, 'traveler', 'give', 'brewer')])
