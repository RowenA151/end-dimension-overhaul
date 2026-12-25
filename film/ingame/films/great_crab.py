"""The Great Crab: its house is built, it moves in, and a player fights it. All it does is the game's own (boss/GreatCrab); the film only picks which act comes when. Seed 20261214."""
from studio import Film
E = 'endoverhaul:'
F = Film('great_crab', at=[3360, 58, 2046], music='boss_great_crab', light=dict(key=[62, 30], exposure=1.1))
F.player('traveler', light=5)
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword', head='minecraft:iron_helmet', chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots'))
STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0d},{id:"minecraft:generic.follow_range",base:0d}]'
CRAB = [('crab', E + 'great_crab', [0, 6], 180, STILL)]


def act(t, number, clip):
    return (t, dict(do='call', tag='crab', what='begin', args=[number, clip]))


F.shot('arrive', 6.6, ['crab', 'traveler'], 'wide', start=25, up=6, pin=1, push=.12, cast=CRAB, walk=dict(traveler=[(0, 0, -3), (2.3, 0, -3), (3.2, .3, -4.6)]), aim=dict(traveler=[(0, 'crab')]), wear=SWORD,
       does=[act(-.05, 1, 'arrive')], title='The Great Crab', text='Build it a house, and it moves in.')
F.shot('pose', 4.2, ['crab'], 'full', start=12, up=2, push=.08, cast=CRAB, does=[act(-.2, 99, 'pose')], walk=dict(traveler=[(0, -9, -9)]))
F.shot('slam', 5, ['crab', 'traveler'], 'wide', start=-50, up=5, cast=CRAB, walk=dict(traveler=[(0, -1.5, 1), (.75, -1.5, .6), (1.25, 2.6, -.4), (1.9, 1.6, 1.6)]), aim=dict(traveler=[(0, 'crab')]), wear=SWORD,
       does=[act(-.15, 2, 'slam'), (2.3, 'traveler', 'attack', 'crab', 'right'), (2.9, 'traveler', 'attack', 'crab', 'left'), (3.5, 'traveler', 'attack', 'crab', 'right')], text='Its great claw sticks in the ground. That is when to hit it.')
F.shot('hurl', 2.4, ['crab'], 'full', start=-35, up=3, cast=CRAB, walk=dict(traveler=[(0, 0, -14)]), aim=dict(traveler=[(0, 'crab')]), wear=SWORD, does=[act(-.15, 7, 'hurl')], text='Keep away, and it throws the ground.')
F.shot('dizzy', 4.5, ['crab'], 'full', start=20, up=6, push=.1, cast=CRAB, walk=dict(traveler=[(0, -9, -9)]), does=[act(-.15, 10, 'dizzy')], text='After it has spun, it is dizzy.')
F.shot('peer', 4, ['crab', 'traveler'], 'wide', start=-65, up=2, push=.15, cast=CRAB, walk=dict(traveler=[(0, 0, 1.6)]), aim=dict(traveler=[(0, 'crab')]), wear=dict(traveler={}), does=[act(-.15, 99, 'peer')])
