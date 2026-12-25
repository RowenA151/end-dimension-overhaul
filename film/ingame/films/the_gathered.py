"""The Gathered: it comes up in a ring of the First, hunts by sound and is fought when it listens for nothing. All of it is the game's own (boss/TheGathered); the film picks which act
comes when. In a Hushed Shoal, seed 20261214 (`films/pl_deep.py`)."""
from studio import Film, LOOKS
from pl_deep import RING
E = 'endoverhaul:'
F = Film('the_gathered', at=RING, music='boss_the_gathered', light=dict(LOOKS['deep'], fill=.5, exposure=1.5), wait=25)
F.player('traveler', light=9)
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword', chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots'))
STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0d},{id:"minecraft:generic.follow_range",base:0d}]'
IT = [('it', E + 'the_gathered', [0, 0], 180, STILL, dict(wide=7, high=6))]
AT = dict(aim=dict(traveler=[(0, 'it')]), wear=SWORD)


def act(t, number, clip):
    return (t, dict(do='call', tag='it', what='begin', args=[number, clip]))


F.shot('arrive', 6.4, ['it', 'traveler'], 'wide', start=30, up=8, pin=1, push=.12, cast=IT, walk=dict(traveler=[(0, 0, -7), (2.4, 0, -7), (3.6, .4, -8.8)]), **AT, does=[act(-.05, 1, 'arrive')],
       title='The Gathered', text='Seven of the First, grown into one.')
F.shot('grasp', 2.6, ['it', 'traveler'], 'wide', start=-60, up=6, cast=IT, walk=dict(traveler=[(0, 0, -8.4), (.5, 0, -8.4), (1.05, 3.4, -8.4)]), **AT, does=[act(-.1, 2, 'grasp_r')], text='It goes for the last thing it heard.')
F.shot('grope', 3.8, ['it', 'traveler'], 'wide', start=50, up=10, cast=IT, walk=dict(traveler=[(0, 4.5, -6), (3.8, 6.2, -4.2)]), aim=AT['aim'], wear=SWORD, does=[act(-.1, 3, 'grope'), (-.5, 'traveler', 'crouch', dict(on=1))], text='Sneak, and it slaps at where you were.')
F.shot('hush', 7.6, ['it', 'traveler'], 'wide', start=25, up=4, push=.15, cast=IT, walk=dict(traveler=[(0, 0, -5.4), (4.5, 0, -5.4), (5, 0, -4)]), **AT,
       does=[act(-.1, 4, 'hush')] + [(t, 'traveler', 'attack', 'it', w) for t, w in ((5.2, 'right'), (5.9, 'left'), (6.6, 'right'))], text='Keep still while it listens, and its ribs hang open.')
F.shot('scream', 3, ['it'], 'full', start=-25, up=2, cast=IT, walk=dict(traveler=[(0, 0, -12)]), **AT, does=[act(-.1, 5, 'scream')])
F.shot('rise', 4, ['it', 'traveler'], 'wide', start=70, up=8, cast=IT, walk=dict(traveler=[(0, 0, -1.5), (.9, 0, -1.5), (1.9, .5, -7.5)]), aim=dict(traveler=[(0, [0, 1, -10]), (2, 'it')]), wear=SWORD, preroll=2.6, does=[act(-2.5, 7, 'sink')],
       text='The ground shakes where it will come up.')
F.shot('death', 6.4, ['it'], 'full', start=20, up=5, push=.1, cast=IT, walk=dict(traveler=[(0, -6, -9)]), **AT, does=[(0, 'execute in minecraft:the_end run damage @e[type=endoverhaul:the_gathered,limit=1] 9999 minecraft:generic_kill')])
F.shot('heart', 4, ['traveler'], 'wide', start=30, up=6, fill=.4, builds=1, walk=dict(traveler=[(0, 0, -11.5), (1.2, 0, -10.6)]), aim=dict(traveler=[(0, [0, .5, -9])]), wear=dict(traveler={}),
       does=[(-.5, f'execute in minecraft:the_end run setblock {RING[0]} {RING[1]} {RING[2] - 9} {E}gathered_heart'), (1.6, 'traveler', 'use', {})], title='The Gathered Heart', text='Die anywhere, and it keeps what you carried.')
