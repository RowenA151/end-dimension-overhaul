"""End Brewers in the wild, and one coming home: they run, a Chorus Fruit calms them, they hold a potion already, they sit in cages in the old cities."""
from studio import Film, LOOKS
F = Film('brewers', at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.player('traveler')
BREWER = 'endoverhaul:end_brewer'
SIDE = dict(key=[70, 26])
WILD = 'Feral:1b,BrewState:2,Clumps:2,BrewTicks:0,Potion:"minecraft:%s"'
F.shot('herd', 5, [dict(at=[0, 0, .3], high=2.2, wide=4.6)], 'full', start=-155, up=6, push=.08, light=dict(key=[-60, 38], fill=.2), cast=[('one', BREWER, [0, 0], 190, WILD % 'healing'), ('two', BREWER, [2.3, .5], 160, WILD % 'swiftness'), ('three', BREWER, [-2.3, .4], 220, 'Feral:1b')],
       title='Wild End Brewers', text='They live in groves, under duskcaps and in fens, up to three together.')
F.shot('run', 5, [dict(at=[0, 0, 1], high=3, wide=9)], size='full', start=80, up=9, light=SIDE, cast=[('one', BREWER, [0, 1], 180, WILD % 'healing'), ('two', BREWER, [1.8, 2.4], 160, WILD % 'swiftness')],
       walk=dict(traveler=[(0, 0, -7), (.4, 0, -6.6), (3.2, 0, -.5), (5, 0, 0)]), aim=dict(traveler=[(0, [0, .8, 3])]), text='Come close, and they run.')
F.shot('fruit', 5.6, ['one', 'traveler'], 'full', start=60, up=4, push=.04, light=SIDE, cast=[('one', BREWER, [0, 1.4], 180, WILD % 'healing' + ',attributes:[{id:"minecraft:generic.movement_speed",base:0}]')],
       walk=dict(traveler=[(0, 0, -1.2), (1, 0, -.2)]), aim=dict(traveler=[(0, [0, .8, 1.4])]), wear=dict(traveler=dict(mainhand='minecraft:chorus_fruit')), does=[(1.6, 'traveler', 'give', 'one')],
       text='A Chorus Fruit calms one. It shows you its bulb.')
F.shot('clump', 5, ['one', 'traveler'], 'full', start=50, up=4, push=0, light=SIDE, cast=[('one', BREWER, [0, 1.2], 180, (WILD % 'healing').replace('Feral:1b,', ''))],
       walk=dict(traveler=[(0, 0, -.5)]), aim=dict(traveler=[(0, [0, .8, 1.2])]), does=[(1.3, 'traveler', 'give', 'one')], text='Most hold a potion already. Take it with an empty hand.')
F.shot('caged', 5, builds=1, see=[dict(at=[0, .8, 0], high=2.4, wide=2.4)], size='full', at=[3346, 62, 2028], start=25, up=8, orbit=14, light=SIDE, cast=[('spot', 'minecraft:marker', [0, 0], 0), ('one', BREWER, [0, 0], 180, 'NoAI:1b', dict(rise=1.1))],
       does=[(-.95, 'execute at @e[tag=spot,limit=1] run setblock ~ ~ ~ endoverhaul:chorus_planks'), (-.9, 'execute at @e[tag=spot,limit=1] run setblock ~ ~1 ~ endoverhaul:brewer_cage')],
       text='Some still wait in cages, high in the old cities.')
