"""The Obsidian Wastes: Scutter, Seam Crawler, Shardmole and the First, one relation a shot (seed 20261214).
A, B, G: islands inside a living dragon's domain. K: a wide flat one outside every domain, since the First never hunt inside a living one."""
from studio import Film, LOOKS
A, B, G, K = [-84, 58, 358], [-79, 61, 386], [3277, 57, -3006], [-5892, 58, -1036]
SC, CR, MO, FI = 'endoverhaul:scutter', 'endoverhaul:seam_crawler', 'endoverhaul:shardmole', 'endoverhaul:the_first'
FED = 'Fed:6000,Digs:2,DigCooldown:6000'  # noses the ground more often
FINDS = 'Fed:6000,Digs:2'  # and turns something up
SLOW = lambda v: f'attributes:[{{id:"minecraft:generic.movement_speed",base:{v}d}}]'  # so that the chase stays in the picture
WEAK = 'Health:2f,' + SLOW(.05)  # one blow is enough
ROOM = lambda x, z, wide=7, high=2: dict(at=[x, 0, z], high=high, wide=wide)  # keeps the ground the chase will use in the picture


def bare(at):
    """The First leave sculk where they walk: takes away what an earlier shot or draft left here, and the odd flat obsidian blocks, which look like holes."""
    x, y, z = at
    box = f'{x - 14} {y - 3} {z - 14} {x + 14} {y + 4} {z + 14}'
    return [(-1.12, f'execute in minecraft:the_end run fill {box} minecraft:{a} replace minecraft:{b}') for a, b in (('end_stone', 'sculk'), ('air', 'sculk_vein'), ('end_stone', 'obsidian'), ('end_stone', 'crying_obsidian'))]


F = Film('eco_stone', at=A, music='obsidian_black_glass', light='low', wait=25)
F.player('traveler', light=6)
F.shot('land', 5, ['s1', 's2', 's3', ROOM(0, 1, 8, 4)], 'full', start=-90, up=9, push=.12, follow=0, cast=[('s1', SC, [0, 0], 150, FED), ('s2', SC, [2, 1], 200, FED), ('s3', SC, [-1, 2], 120, FED)],
       title='The Obsidian Wastes', text='Scutters live here on what they find in the ground.')
F.shot('dig', 4, ['s1'], 'full', at=B, light=dict(fill=.5, exposure=1.25), start=35, up=8, push=.15, cast=[('s1', SC, [0, 0], 180, FED), ('s2', SC, [3.5, 4], 40, FED)], does=[(.2, 's1', 'begin', dict(goal='ForageGoal'))], text='A Scutter noses the ground for its food.')
F.shot('shy', 4, ['s1', 's2', 'traveler', ROOM(0, 0, 6)], 'full', at=G, start=60, up=10, follow=0, cast=[('s1', SC, [0, 0], 0), ('s2', SC, [1.5, 1], 30), ('s3', SC, [-1.5, .6], 330)], walk=dict(traveler=[(0, 0, -5), (4, 0, 2)]), does=bare(G),
       text='Walk up to Scutters and they run.')
F.shot('feed', 4, ['s1', 'traveler'], 'full', at=B, start=60, up=8, cast=[('s1', SC, [0, 0], 0, 'Age:6000')], walk=dict(traveler=[(0, 0, -2.6), (1.4, 0, -1.5)]), aim=dict(traveler=[(0, 's1')]), wear=dict(traveler=dict(mainhand='minecraft:chorus_fruit')),
       does=[(-.9, 'traveler', 'crouch', dict(on=True)), (1.6, 'traveler', 'give', 's1')], text='Sneak up to a Scutter and give it a Chorus Fruit.')
F.shot('find', 5, ['s1', 'traveler', ROOM(.6, .2, 2.8)], 'full', at=B, start=-50, up=12, light=dict(fill=.5, exposure=1.25), follow=0, preroll=3, cast=[('s1', SC, [0, .3], 300, FINDS + ',' + SLOW(.02))], walk=dict(traveler=[(0, -.5, -1.7)]), aim=dict(traveler=[(0, [.6, .2, .6])]),
       does=[(-2.7, 'traveler', 'crouch', dict(on=True)), (-2.4, 's1', 'begin', dict(goal='ForageGoal')), (4.98, 'traveler', 'crouch', dict(on=False))], text='A fed Scutter digs things up for you.')
F.shot('stalk', 6, ['cr', 's1', ROOM(1.2, .8, 6)], 'full', at=G, start=60, up=10, follow=0, cast=[('cr', CR, [-3.5, -1], 290), ('s1', SC, [1.5, 0], 290, WEAK), ('s2', SC, [2.6, 2], 300, SLOW(.08)), ('s3', SC, [1.2, 2.6], 320, SLOW(.08))],
       does=[*bare(G), (-.3, 'cr', 'hunt', 's1')], text='A Seam Crawler takes one Scutter, then leaves the rest alone for a while.')
F.shot('ball', 5, ['cr', 's1', ROOM(.3, 1, 4.5)], 'full', at=G, start=-40, up=8, lift=.2, follow=0, cast=[('cr', CR, [-3.5, 1], 270), ('s1', SC, [1, 1], 270)], does=[*bare(G), (-.3, 'cr', 'hunt', 's1')],
       text="A Scutter that lives through a Seam Crawler's bite rolls into a ball.")
F.shot('mole', 5, ['mo', 'cr', ROOM(0, 0, 5)], 'full', at=G, start=-60, up=12, lift=.2, follow=0, cast=[('mo', MO, [2, 0], 90), ('cr', CR, [-3, 0], 270)], does=[*bare(G), (.6, 'cr', 'hunt', 'mo')],
       text='A Shardmole digs in when a Seam Crawler bites, and is left alone.')
F.shot('first', 5, ['fi', 's1', ROOM(.2, .4, 6.5, 3.6)], 'full', at=K, start=75, up=9, follow=0, cast=[('fi', FI, [0, -5], 0, 'Role:"gatherer"'), ('s1', SC, [0, 0], 0, 'Health:1f,Curl:200')], does=[*bare(K), (-.9, 'fi', 'hunt', 's1'), (-.4, 'fi', 'hunt', 's1')],
       text='The First hunt Scutters too, even one rolled into a ball.')
F.shot('search', 7, ['fi', 'mo', ROOM(.4, 0, 4, 3)], 'full', at=K, start=-120, up=8, follow=0, cast=[('fi', FI, [-4, -1], 270, 'Role:"gatherer"'), ('mo', MO, [1.5, 0], 90, SLOW(0))], does=[*bare(K), (-.8, 'fi', 'hunt', 'mo'), (0, 'fi', 'hunt', 'mo')],
       text="A Shardmole hides from the First in the ground. They search, but don't find it.")
F.shot('stare', 5, ['cr', 'traveler', ROOM(0, -.8, 5.5, 2.6)], 'full', at=A, start=60, up=8, follow=0, cast=[('cr', CR, [0, 3], 180)], walk=dict(traveler=[(0, 0, -4)]), aim=dict(traveler=[(0, 'cr'), (2.6, 'cr'), (3, [6, 1.5, -12]), (4.1, [6, 1.5, -12]), (4.5, 'cr')]), wear=dict(traveler=dict(mainhand='minecraft:iron_sword')),
       text='A Seam Crawler hunts you as well. It holds still while you look at it.')
F.shot('out', 7, ['mo', 's1', ROOM(.4, -.2, 3.6)], 'full', at=B, light=dict(fill=.5, exposure=1.25), start=30, up=9, push=.1, follow=0, cast=[('mo', MO, [0, 0], 150, 'Burrowed:1b'), ('s1', SC, [2, 1.6], 120, FED), ('s2', SC, [-3, 3.4], 30, FED)],
       text='With nobody near, the Shardmole climbs out again.')
