"""The five cave biomes, two or three shots each: what the room looks like, and what one does in it (seed 20261214; stage.py ask "caves o 3" lists them)."""
from studio import Film, LOOKS
GROTTO, CRYSTAL, LANTERN, HEART, BREACH = [4520, 24, 3427], [3878, 22, 2908], [4390, 25, 3149], [4320, 23, 6966], [4861, 57, 3964]
CAVE = dict(LOOKS['deep'], fill=.42, exposure=1.25, lamp=[1.1, .75, .5], saturation=.95)
F = Film('pl_caves', at=GROTTO, music='cave_small_lights', light=CAVE)
F.player('traveler', light=9)
F.lifted('rider', light=9)  # the same traveler, off the ground
SWORD = dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield')
END = 'execute in minecraft:the_end run '


def says(when, name, value):
    return (when, dict(do='setting', name=name, value=value))


def cube(tag, at, size, yaw=0):
    return (tag, 'endoverhaul:tear_cube', at, yaw, f'Size:{size - 1},MergeCooldown:600,DrinkCooldown:600')


# Weeping Grotto: the fall comes down the shaft into the pools
F.room('grotto', 3.5, at=GROTTO, eye=[(0, -10.5, 7, 7.5), (3.5, -9.5, 6.4, 6.6)], look=[0, 3.2, -.5], light=dict(fill=.6), cast=[cube('a', [-5, -3], 2), cube('b', [-4, 3], 1), cube('c', [4, 4], 2), ('f', 'endoverhaul:tear_frog', [-6, -1.5], 60)],
       title='Weeping Grotto', text='Void Tears fall into dark pools. Tear Cubes and Tear Frogs live here.')
F.room('fall', 3, at=GROTTO, eye=[(0, 5, 4, 5.5), (3.5, 5.5, 7, 5.5)], look=[(0, 0, 1.8, 0), (3.5, 0, 9, 0)], light=dict(fill=.6), walk=dict(rider=[(0, .62, -.4, .66), (.4, .62, 0, .66), (3.5, .62, 9.5, .66)]), aim=dict(rider=[(0, [6, 13, 8])]),
       text='Step into the fall, and it carries you up and out.')
# Crystal Hollow: touch a giant crystal, then all of them
F.room('ring', 3, at=CRYSTAL, eye=[(0, .4, 8, 7.6), (3.5, 1.1, 7.8, 7)], look=[7.6, 4.9, 4], light=dict(fill=.6), walk=dict(traveler=[(0, 5.7, 8.4), (1, 6.5, 8.2)]), aim=dict(traveler=[(0, [9, 5, 5]), (1.8, [9, 5, 5]), (2.6, [6, 11, -1])]),
       does=[says(-1.1, 'choirMurmur', 0), says(-1.1, 'choirRest', 0), (1.2, 'traveler', 'touch', (3885, 29, 2909))], title='Crystal Hollow', text='Touch a giant crystal. It rings its own note and glows.')
SLOW = 'attributes:[{id:"minecraft:generic.movement_speed",base:0.05d}]'  # they stay where they are seen until the song
ALL = [(3889, 29, 2902), (3864, 32, 2908), (3872, 27, 2916), (3882, 36, 2902), (3869, 34, 2915), (3888, 26, 2918), (3872, 30, 2912), (3885, 29, 2909)]
F.room('choir', 3.5, at=CRYSTAL, eye=[(0, -3, 7.4, -11.5), (4, -2.2, 7.2, -10.8)], look=[0, 3.6, 0], light=dict(fill=.6), walk=dict(traveler=[(0, -6, -2.4), (4, -5.7, -2)]), aim=dict(traveler=[(0, [0, 7, 0])]),
       cast=[('a', 'endoverhaul:chime_crawler', [0, -3.2], 200, SLOW), ('b', 'endoverhaul:chime_crawler', [-2, -4.4], 160, SLOW)],
       preroll=6.5, does=[says(-6, 'choirRest', 0)] + [(-5.4 + .25 * i, 'traveler', 'touch', p) for i, p in enumerate(ALL)], text='Ring most of them, and the Choir Tree sings the Chime Crawlers to sleep.')
# Lantern Hollow: moths and a light
MOTHS = [(f'm{i}', 'endoverhaul:chorus_moth', [x, y, z], 0) for i, (x, y, z) in enumerate([(-3, 2, 2), (-2, 3, 4), (0, 2.5, 5), (2, 3, 2), (1, 2, 1), (-1, 4, 1)])]
LAMP = dict(traveler=dict(mainhand='minecraft:lantern'))
PAPER = dict(lamp=[.7, .5, .36], glow=.6, bloom=.12, exposure=1.3)  # the roosts as lamps of paper, not white holes
F.room('lantern', 3, at=LANTERN, eye=[(0, 9.5, 3.4, 5.5), (3.5, 8.5, 3.2, 5)], look=[-1, 3, 0], light=PAPER, walk=dict(traveler=[(0, 2.4, 1.6), (3, 4.2, 1.8)]), wear=LAMP, cast=MOTHS, preroll=5,
       title='Lantern Hollow', text='Moth Roosts light the room. Chorus Moths come to a light in your hand.')
MARK = (4394, 25, 3159)  # the one brick in the wall that closes the niche
F.room('lead', 3.5, at=LANTERN, eye=[(0, 9.4, 3, 6), (4, 8.6, 2.6, 6.6)], look=[4.8, .9, 10], light=PAPER, walk=dict(traveler=[(0, 7, 4.5), (1.4, 6.4, 9.6)]), aim=dict(traveler=[(0, [4.5, .5, 10])]), wear=LAMP,
       cast=[(t, k, [x + 5, y - .5, z + 6], w) for t, k, (x, y, z), w in MOTHS], preroll=8,
       does=[says(-7.9, 'leadAfter', 20), (-7.9, END + 'setblock %d %d %d endoverhaul:chorus_litter_bricks' % MARK), (2, 'traveler', 'swing'), (2.1, END + 'setblock %d %d %d air destroy' % MARK)],
       text='Three of them lead you to a hidden cache in the wall.')
# Heart Hollow
F.room('heart', 3, at=HEART, eye=[(0, -12, 5, 5), (3.5, -11, 5, 4)], look=[0, 6.4, 0],
       title='Heart Hollow', text='A Dragon Heart beats in the Heart Tree and feeds the land above.')
F.room('set', 3.5, at=HEART, eye=[(0, -8.4, 6, 3), (4, -7.8, 5.9, 2.7)], look=[-.8, 4.8, 0], walk=dict(traveler=[(0, -5.6, -1.6), (1.3, -3.6, -1.1)]), aim=dict(traveler=[(0, [0, 5, 0])]), wear=dict(traveler=dict(mainhand='endoverhaul:dragon_heart')),
       does=[(-1.1, END + 'setblock 4320 28 6966 air'), (1.5, 'traveler', 'touch', (4320, 27, 6966)), (1.55, dict(do='hold', by='traveler', slot='mainhand', item='minecraft:air'))],
       text='Take the Heart and the hollow fades. Set one back to light it again.')
# Deep Breach
BREATHE = [says(-6.9, 'breathEvery', 20), says(-6.9, 'breathInTicks', 20), says(-6.9, 'breathOutTicks', 400)]
F.room('breach', 2.5, at=BREACH, eye=[(0, 15, 10, 9), (2.5, 13.6, 9.4, 8.2)], look=[0, .4, 0], light=dict(LOOKS['low'], fill=.6), walk=dict(traveler=[(0, 10, 3), (2.4, 7, 2.2)]), aim=dict(traveler=[(0, [0, -2, 0])]), wear=dict(traveler=SWORD),
       title='Deep Breach', text='A shaft goes right through the island.')
F.room('landing', 3, at=[4863, -22, 3968], eye=[(0, -7.4, 5.4, 8.4), (3.5, -6.4, 5, 7.6)], look=[1.4, 3.4, -3], light=dict(fill=.9, exposure=1.7), walk=dict(traveler=[(0, 4.6, 2.4), (2.6, 1, 3)]), aim=dict(traveler=[(0, [0, 2, 4]), (1.8, [0, 2, 4]), (2.6, [-2, 12, 2])]),
       text='You come down on a landing in the deep layer, lit by Abyss Moss.')
F.room('breath', 3, at=BREACH, eye=[(0, 7.5, 9, 4), (3.5, 8.5, 8, 5)], look=[(0, 0, -4, 0), (1, 0, -2, 0), (2.9, 0, 4.6, 0)], light=dict(LOOKS['low'], fill=.6), walk=dict(rider=[(0, 0, -11, 0), (2.5, 0, 4, 0), (3, .2, 6, .2)]), aim=dict(rider=[(0, [8, 5, 4])]), preroll=7, does=BREATHE,
       text='It breathes. Whoever is in the air is carried up and out.')
