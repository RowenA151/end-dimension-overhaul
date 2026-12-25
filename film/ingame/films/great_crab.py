"""The Great Crab: its house is built, it moves in, and a player fights it. All it does is the game's own (boss/GreatCrab); the film only picks which act comes when. Seed 20261214."""
from studio import Film
E = 'endoverhaul:'
F = Film('great_crab', at=[3360, 58, 2046], music='boss_great_crab', light=dict(key=[215, 34], exposure=1.05, fill=.3), wait=70)
F.player('traveler', light=2)
SWORD = dict(traveler=dict(mainhand='minecraft:diamond_sword', head='minecraft:diamond_helmet', chest='minecraft:diamond_chestplate', legs='minecraft:diamond_leggings', feet='minecraft:diamond_boots'))
STILL = 'attributes:[{id:"minecraft:generic.movement_speed",base:0d},{id:"minecraft:generic.follow_range",base:0d}]'
CRAB = [('crab', E + 'great_crab', [0, 6], 180, STILL)]


def act(t, number, clip):
    return (t, dict(do='call', tag='crab', what='begin', args=[number, clip]))


X, Y, Z = 3360, 58, 2046
AT = dict(aim=dict(traveler=[(0, 'crab')]), wear=SWORD, far=16, builds=1)


def ground():
    """A level piece of the Grove, so that a camera at eye height sees them both."""
    do = lambda c: (-.85, 'execute in minecraft:the_end run ' + c)  # after the stage has noted the land it puts back, 12 blocks each way
    out = [do(f'fill {X - 12} {Y} {Z - 12} {X + 12} {Y + 11} {Z + 12} minecraft:air'), do(f'fill {X - 12} {Y - 2} {Z - 12} {X + 12} {Y - 1} {Z + 12} minecraft:end_stone')]
    for i in range(14):
        x, z = (i * 37 + 5) % 21 - 11, (i * 53 + 3) % 21 - 11
        out.append(do(f'fill {X + x} {Y - 1} {Z + z} {X + x + 1 + i % 3} {Y - 1} {Z + z + 1 + i % 2} {E}breath_moss'))
    return out


F.room('arrive', 6.6, eye=[(0, 7, 2.2, -10), (6.6, 6, 1.8, -9)], look=[(0, 0, 1.8, 2), (3, 0, 3, 4), (6.6, 0, 3.4, 5)], fov=56, cast=CRAB, walk=dict(traveler=[(0, 0, 0, -3), (2.3, 0, 0, -3), (3.2, .3, 0, -4.8)]),
       does=ground() + [act(-.05, 1, 'arrive')], title='The Great Crab', text='Build it a house, and it moves in.', **AT)
F.room('pose', 4.2, eye=[(0, -4, 1.8, -5.5), (4.2, -3, 1.7, -4.8)], look=[0, 3.2, 6], fov=58, cast=CRAB, does=ground() + [act(-.2, 99, 'pose')], walk=dict(traveler=[(0, -9, 0, -9)]), **AT)
F.room('slam', 5, eye=[(0, 8.5, 2.4, -5), (5, 8, 2.1, -4.4)], look=[0, 2.4, 3], fov=60, cast=CRAB, walk=dict(traveler=[(0, 1.5, 0, 0), (.7, 1.5, 0, -.4), (1.2, -2.6, 0, -1), (1.9, -1.8, 0, 1.2)]),
       does=ground() + [act(-.15, 2, 'slam'), (2.3, 'traveler', 'attack', 'crab', 'right'), (2.9, 'traveler', 'attack', 'crab', 'left'), (3.5, 'traveler', 'attack', 'crab', 'right')], text='Its great claw sticks in the ground. That is when to hit it.', **AT)
F.room('hurl', 2.6, eye=[(0, -3.6, 2.2, -11.6), (2.6, -3.2, 2.1, -11)], look=[0, 2.6, 4], fov=56, cast=CRAB, walk=dict(traveler=[(0, -1, 0, -7)]), does=ground() + [act(-.15, 7, 'hurl')], text='Keep away, and it throws the ground.', **AT)
F.room('dizzy', 4.5, eye=[(0, 5, 2, -5), (4.5, 4.4, 1.8, -4.4)], look=[0, 3.2, 6], fov=58, cast=CRAB, walk=dict(traveler=[(0, 9, 0, -9)]), does=ground() + [act(-.15, 10, 'dizzy')], text='After it has spun, it is dizzy.', **AT)
F.room('shell', 5, eye=[(0, 3, 1.6, -3.6), (5, 2.5, 1.5, -3.2)], look=[0, .9, .4], fov=50, far=16, builds=1, walk=dict(traveler=[(0, -1.6, 0, -1.2), (1, -1, 0, -.6)]), aim=dict(traveler=[(0, [.5, .6, .5])]), wear=SWORD,
       does=ground() + [(-.7, f'execute in minecraft:the_end run setblock {X} {Y} {Z} {E}great_shell')], title='The Great Shell', text='Near it, what you wear and carry mends itself.')
