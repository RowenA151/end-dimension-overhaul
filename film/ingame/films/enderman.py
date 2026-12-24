"""The Enderman, all that is new about it in the End: it looks back first, bows, swaps blocks, takes Pinstone, throws the ground, bends under a dragon."""
from studio import Film
F = Film('enderman', at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.player('traveler')
MAN = 'minecraft:enderman'
STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0}]'
WASTES = [1476, 61, 1440]
CARRIES = 'carriedBlockState:{Name:"endoverhaul:breath_moss"}'
SIDE = dict(key=[70, 24])
F.shot('land', 4, ['man'], 'wide', start=40, at=WASTES, side=.6, push=.12, cast=[('man', MAN, [0, 0], 200), ('two', MAN, [5, 6], 120), ('three', MAN, [-6, 8], 60)], title='The Enderman', text='The End is its home. What it does there is new.')
F.shot('bow', 5.6, [dict(at=[0, 0, 2.2], high=2.9, wide=4.8)], 'full', start=80, push=.08, light=SIDE, cast=[('man', MAN, [0, 4], 180, STILL)], walk=dict(traveler=[(0, 0, 0)]),
       aim=dict(traveler=[(0, [0, .1, 1.2]), (.5, [0, .1, 1.2]), (.8, [0, 2.55, 4]), (1.5, [0, 2.55, 4]), (1.7, [0, .1, 1.2]), (5.6, [0, .1, 1.2])]), text='Stare, and it looks back. Lower your eyes, and it bows.')
F.shot('swap', 5, ['man', 'traveler'], 'full', start=60, push=.1, light=SIDE, cast=[('man', MAN, [0, 2.6], 180, CARRIES + ',' + STILL)], walk=dict(traveler=[(0, 0, -2), (1.2, 0, .5)]),
       aim=dict(traveler=[(0, [0, 1.6, 2.6])]), wear=dict(traveler=dict(mainhand='minecraft:end_stone')), does=[(1.9, 'traveler', 'give', 'man')], text='Hold out a block, and it swaps you the one it carries.')
F.shot('pin', 7.6, ['man'], 'full', start=50, push=.12, light=SIDE, cast=[('man', MAN, [0, 2.2], 180, STILL)], walk=dict(traveler=[(0, 0, .3)]),
       aim=dict(traveler=[(0, [0, 1.6, 2.2])]), wear=dict(traveler=dict(mainhand='endoverhaul:pinstone')), does=[(.6, 'traveler', 'give', 'man')], text='With Pinstone in its hands it can’t teleport. It tries three times.')
ANGRY = 'AngerTime:600,AngryAt:[I;1689653492,9650114,-1394061401,787689091]'  # at the traveler: hurt, it would teleport first
PILLAR = 'execute at @e[tag=spot,limit=1] run fill ~ ~ ~ ~ ~3 ~ minecraft:end_stone_bricks'
F.shot('tear', 7.5, builds=1, see=[dict(at=[0, 0, 5.2], high=6, wide=7.8)], size='full', start=110, up=4,  light=SIDE, cast=[('spot', 'minecraft:marker', [0, 2], 0), ('man', MAN, [0, 9], 180, ANGRY)],
       walk=dict(traveler=[(0, 0, 4, 2)]), aim=dict(traveler=[(0, [0, 1.4, 9])]),
       does=[(-.95, PILLAR)],
       text='Where it can’t reach you, it throws the ground.')
GLIDE = [(-1 + i * .05, f'execute in minecraft:the_end run tp @e[tag=drake] 1476.5 70 {1404 + i * .6:.1f} 0 0') for i in range(140)]
F.shot('cower', 6, ['man', dict(at=[0, 0, -1], high=12, wide=13)], 'full', start=50, up=-5, at=WASTES, light=dict(key=[70, 30]), cast=[('man', MAN, [0, 0], 170), ('two', MAN, [2.6, 1.6], 200), ('drake', 'endoverhaul:cluster_dragon', [0, -44], 0, None, dict(rise=8, high=5, wide=12))],
       does=GLIDE, text='When a dragon goes over, they bend low.')
