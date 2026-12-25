"""The Gathered: it comes up in a ring of the First, hunts by sound and is fought when it listens for nothing. All of it is the game's own (boss/TheGathered); the film picks which act
comes when. In a Hushed Shoal, seed 20261214 (`films/pl_deep.py`)."""
from studio import Film, LOOKS
from pl_deep import RING
E = 'endoverhaul:'
F = Film('the_gathered', at=RING, music='boss_the_gathered', light=dict(LOOKS['deep'], fill=.5, exposure=1.5), wait=25)
F.player('traveler', light=3)
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword', chest='minecraft:diamond_chestplate', legs='minecraft:diamond_leggings', feet='minecraft:diamond_boots'))
STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0d},{id:"minecraft:generic.follow_range",base:0d}]'
IT = [('it', E + 'the_gathered', [0, 0], 180, STILL, dict(wide=7, high=6))]
AT = dict(aim=dict(traveler=[(0, 'it')]), wear=SWORD, light=dict(haze=.006, fill=.8, exposure=2.1, key=[215, 40]), far=16, builds=1)
X, Y, Z = RING


def act(t, number, clip):
    return (t, dict(do='call', tag='it', what='begin', args=[number, clip]))


def ground(run=1, *more):
    """A level piece of the shoal, so that a camera at eye height sees them both: Void Slate with sculk in it, open above."""
    # .15: after the stage has noted the land it puts back, which is 12 blocks each way
    do = lambda c: (.15 - run, 'execute in minecraft:the_end run ' + c)
    out = [do(f'fill {X - 12} {Y} {Z - 12} {X + 12} {Y + 9} {Z + 9} minecraft:air'), do(f'fill {X - 12} {Y - 2} {Z - 12} {X + 12} {Y - 1} {Z + 9} {E}void_slate')]
    for i in range(16):
        x, z, w = (i * 37 + 5) % 23 - 11, (i * 53 + 3) % 21 - 12, 1 + i % 3
        out.append(do(f'fill {X + x} {Y - 1} {Z + z} {X + min(12, x + w)} {Y - 1} {Z + min(9, z + 1 + i % 2)} minecraft:sculk'))
    return out + [do(f'setblock {X + x} {Y + y} {Z + z} {b}') for x, y, z, b in more]


F.room('arrive', 6.4, eye=[(0, 6.8, 2, -11.6), (6.4, 6, 1.7, -11.2)], look=[(0, 0, 1.4, -2), (3.5, 0, 3, 0), (6.4, 0, 3.4, 0)], fov=66, cast=IT, walk=dict(traveler=[(0, 0, 0, -6), (2.4, 0, 0, -6), (3.6, .4, 0, -8.4)]), does=ground() + [act(-.05, 1, 'arrive')], **AT,
       title='The Gathered', text='Seven of the First, grown into one.')
F.room('grasp', 2.8, eye=[(0, -9, 2.2, -8.5), (2.8, -8.6, 2, -8.8)], look=[0, 2.4, -4], fov=70, cast=IT, walk=dict(traveler=[(0, 0, 0, -8.4), (.4, 0, 0, -8.4), (1, 3.6, 0, -8.8)]), does=ground() + [act(-.1, 2, 'grasp_r')], **AT, text='It goes for the last thing it heard.')
F.room('grope', 3.8, eye=[(0, 9, 2.6, -8), (3.8, 9.4, 2.4, -7)], look=[0, 2, -3.5], fov=70, cast=IT, walk=dict(traveler=[(0, 2.6, 0, -8.2), (3.8, 4.6, 0, -6.4)]), does=ground() + [act(-.1, 3, 'grope'), (-.5, 'traveler', 'crouch', dict(on=1))], **AT,
       text='Sneak, and it slaps at where you were.')
F.room('hush', 7.6, eye=[(0, -6, 1.7, -9.5), (7.6, -5, 1.7, -8.4)], look=[(0, 0, 2.8, -1), (7.6, 0, 2.2, -1)], fov=70, cast=IT, walk=dict(traveler=[(0, 1, 0, -6), (4.5, 1, 0, -6), (5, .6, 0, -4)]), **AT,
       does=ground() + [act(-.1, 4, 'hush')] + [(t, 'traveler', 'attack', 'it', w) for t, w in ((5.2, 'right'), (5.9, 'left'), (6.6, 'right'))], text='Keep still while it listens, and its ribs hang open.')
F.room('scream', 2.8, eye=[(0, -2, 1.5, -8), (2.8, -1.6, 1.5, -7)], look=[0, 3.4, 0], fov=66, cast=IT, walk=dict(traveler=[(0, 9, 0, -11)]), does=ground() + [act(-.1, 5, 'scream')], **AT)
F.room('rise', 4.2, eye=[(0, 8.5, 2.2, -9), (4.2, 8, 2, -9.6)], look=[(0, 0, 1.4, -4), (1.6, 0, 1.6, -4), (2.6, 0, 2.8, -4)], fov=72, cast=IT, walk=dict(traveler=[(0, 0, 0, -2), (.7, 0, 0, -2), (1.6, .5, 0, -7.4), (4.2, .5, 0, -7.8)]), wear=SWORD, light=AT['light'], far=16, builds=1,
       aim=dict(traveler=[(0, [0, 1, -14]), (1.6, [0, 1, -14]), (1.9, 'it')]), preroll=3, does=ground(3) + [act(-2.5, 7, 'sink')], text='The ground shakes where it will come up.')
F.room('death', 6.4, eye=[(0, 5.5, 1.8, -9), (6.4, 4.5, 1.5, -7.5)], look=[(0, 0, 3.2, 0), (4, 0, 1.4, 0)], fov=66, cast=IT, walk=dict(traveler=[(0, -3, 0, -6)]), **AT,
       does=ground() + [(0, 'execute in minecraft:the_end run damage @e[type=endoverhaul:the_gathered,limit=1] 9999 minecraft:generic_kill')])
F.room('heart', 4, eye=[(0, 3, 1.6, -4), (4, 2.6, 1.5, -3.6)], look=[0, .9, -.4], fov=60, light=AT['light'], far=16, builds=1, walk=dict(traveler=[(0, -1.6, 0, -1.6), (1, -1.1, 0, -1.1)]), aim=dict(traveler=[(0, [.5, .5, .5])]), wear=dict(traveler={}),
       does=ground(1.2, (0, 0, 0, E + 'gathered_heart')) + [(1.6, 'traveler', 'use', {})], title='The Gathered Heart', text='Die anywhere, and it keeps what you carried.')
