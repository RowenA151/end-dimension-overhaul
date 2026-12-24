"""The Starward Observatory, the Halo's dungeon: from the ring it hangs in to its vault (seed 20261214; stage.py ask "endoverhaul locate observatory":
the one with three side rooms, x -5044 z -1084). All places count from its Trial Core."""
from studio import Film, LOOKS
CORE = (-5041, 343, -1102)
at = lambda x, y, z: (CORE[0] + x, CORE[1] + y, CORE[2] + z)
VAULT, STORE = at(8, 0, -6), at(-11, 0, -17)
SKY = dict(fill=.5, exposure=1.2)
IN = dict(LOOKS['halls'], fill=1, exposure=1.9)
F = Film('dg_observatory', at=list(CORE), music='sky_halo', light='low')
F.player('traveler', light=11)
KIT = dict(chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots')
SW = dict(traveler=dict(KIT, mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=KIT)
TOUGH = 'attributes:[{id:"minecraft:generic.max_health",base:60d},{id:"minecraft:generic.knockback_resistance",base:.7d}],Health:60f'
PICK = dict(traveler=dict(KIT, mainhand='minecraft:iron_pickaxe'))
END = 'execute in minecraft:the_end run '
NEVER = 9000000000000000000


def clear(when):
    """The core back at rest and the creatures of an earlier shot's trial gone (not the watcher in its niche)."""
    return [(when, 'traveler', 'ready', CORE)] + [(when, END + 'positioned %d %d %d run kill @e[type=endoverhaul:%s,distance=..16]' % (*CORE, k)) for k in ('shellward', 'stilled', 'shellless_shulker')]


def trial(before, wave, mob):
    """The core at work {before} seconds ahead of the shot, its own creatures held back, then in its {wave}th wave with {mob} (the last number of its UUID) as what is left of it."""
    core = '%d %d %d' % CORE
    return [(-before, 'traveler', 'touch', CORE), (.1 - before, f'{END}data merge block {core} {{wave:{wave - 1},arrivals:[],mobs:[],nextWaveAt:{NEVER}L}}'),
            (-.7, f'{END}data merge block {core} {{arrivals:[],mobs:[[I;7,7,7,{mob}]],nextWaveAt:-1L}}')]


F.room('outside', 4.5, eye=[(0, 42, 35, 35), (5, 36, 30, 30)], look=[0, 12, 0], fov=60, light=SKY, title='Starward Observatory', text='High in the sky, inside the rings of a Halo.')
F.room('under', 3, eye=[(0, 17, -19, 13), (3.5, 15.5, -17, 12)], look=[0, -10.5, 0], fov=64, light=dict(SKY, key=[50, -20], fill=1.1, exposure=2), text='A crystal plumb line hangs from its underside.')
F.room('stair', 4, eye=[(0, -7, 19.5, 2), (4.5, -8.4, 16.5, 3)], look=[(0, -5.5, 13, 17), (4.5, -11.5, 8.6, 14)], fov=64, light=SKY, walk=dict(traveler=[(0, -2.8, 16, 18.3), (1.1, -5.6, 14, 17.6), (2.8, -9.8, 11, 15.7), (4.5, -13.3, 8, 12.9)]), wear=SW,
       title='The way in', text='A stair winds down from the ring to the bowl.')
F.room('charts', 4, eye=[(0, -11.7, 2.6, -12.8), (4.5, -11.2, 2.5, -13.1)], look=[-6.4, 1.9, -16.8], fov=76, light=IN, walk=dict(traveler=[(0, -6.6, 0, -11), (1.6, -7.9, 0, -13.1), (4.5, -8, 0, -13.3)]),
       aim=dict(traveler=[(0, [-7, 1.8, -17.6]), (2.4, [-7, 1.8, -17.6]), (3, [-4.6, 1.4, -15])]), wear=BARE, title='The chart room', text='A rising count in obsidian runs along one wall.')
F.room('store', 4, eye=[(0, -7.8, 2.4, -14.2), (4.5, -8.2, 2.1, -14.5)], look=[-11, .8, -16.6], fov=70, light=IN, walk=dict(traveler=[(0, -8.6, 0, -12.2), (1.3, -10.6, 0, -15.3)]), aim=dict(traveler=[(0, [-11, .5, -17])]), wear=BARE,
       does=[(-1, 'traveler', 'ready', STORE), (1.7, 'traveler', 'touch', STORE)], text='Its Cracked Vault opens by hand, once for each player.')
F.room('watch', 4.5, eye=[(0, -14.4, 2.5, 1.4), (5, -14.9, 2.3, 1)], look=[-20, 1, -1.6], fov=72, light=IN, walk=dict(traveler=[(0, -13.4, 0, -.4), (1.8, -15.6, 0, -3.2), (5, -16.4, 0, -3.4)]), aim=dict(traveler=[(0, [-21, 2, -1])]), wear=BARE,
       cast=[('still', 'endoverhaul:stilled', [-20.6, -1], -90, 'NoAI:1b')], title='The watch', text='One of the Stilled may stand here. Leave it be, and it harms nobody.')
F.room('star', 3.5, eye=[(0, -8, 2.6, 10), (4, -8.3, 2.4, 10.5)], look=[-10.8, .6, 14.2], fov=74, light=IN, walk=dict(traveler=[(0, -7, 0, 10.8), (1.8, -8.6, 0, 13.2)]), aim=dict(traveler=[(0, [-10, .6, 13])]), wear=PICK,
       title='A fallen star', text='Some have a third room, where one fell in. Mine its Hoard Crystal for XP.')
F.room('map', 3.5, eye=[(0, -10, 6.4, 8), (4, -8.6, 5.6, 7)], look=[6, 2, -5], fov=74, light=SKY, walk=dict(traveler=[(0, 4, 0, 8), (4, 2.2, 0, 1.8)]), aim=dict(traveler=[(0, [0, 1, 0]), (1.5, [0, 1, 0]), (2.2, [6, 9, -5]), (3.4, [6, 9, -5])]), wear=SW,
       does=clear(-1), title='The star map', text='The Trial Core stands in the middle of it.')
F.room('touch', 3.5, eye=[(0, 2.6, 2.3, 3.6), (4, 2, 2.1, 3.2)], look=[-.6, 1.2, 0], light=SKY, walk=dict(traveler=[(0, -4, 0, .8), (1.1, -1.8, 0, .3), (2.8, -1.8, 0, .3), (3.6, -2.6, 0, .5)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.4, [0, 1, 0]), (2.9, [5, 2, 2])]), wear=SW,
       does=clear(-1) + [(1.4, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves begin.')
F.room('wave', 5, eye=[(0, 1.8, 2.1, 6.8), (5.5, 1.5, 1.9, 6.3)], look=[.3, .8, 2], fov=62, light=SKY, preroll=3,
       cast=[('foe', 'endoverhaul:shellless_shulker', [1.3, 2.8], 90, TOUGH), ('two', 'endoverhaul:shellless_shulker', [2.4, 1.6], 90, TOUGH), ('far', 'endoverhaul:shellless_shulker', [3.4, 3.4], 90, 'UUID:[I;7,7,7,1],' + TOUGH)],
       walk=dict(traveler=[(0, -2.6, 0, 2.6), (.7, -.3, 0, 2.9), (1.7, -.2, 0, 2.8), (2.4, -.9, 0, 2.6), (3.3, .2, 0, 2.6), (5.5, 0, 0, 2.7)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=clear(-2.95) + trial(2.9, 1, 1) + [(.8, 'traveler', 'attack', 'foe', 'right'), (1.7, 'traveler', 'attack', 'foe', 'back'), (3.4, 'traveler', 'attack', 'two', 'left'), (4.4, 'traveler', 'attack', 'two', 'uppercut')],
       title='Shellless Shulkers', text='The Stilled join them in the second wave.')
F.room('glare', 5, eye=[(0, 5.8, 3.7, 7.4), (5, 6, 3.4, 6.8)], look=[6.3, 1.5, 0], fov=64, light=SKY, cast=[('ward', 'endoverhaul:shellward', [8.6, 2], 90, 'Awake:1b,GlareCooldown:28')],
       walk=dict(traveler=[(0, 3.2, 0, 3), (.7, 4.4, 0, 2.4), (1.2, 4.4, 0, 2.4), (1.8, 4.6, 0, .2)]), aim=dict(traveler=[(0, 'ward')]), wear=SW, does=clear(-1.1), title='The last wave', text='Hide behind a sighting stone from the Shellward\'s Glare.')
F.room('fall', 4.5, eye=[(0, 4.4, 2.2, 9.4), (5, 4, 2.1, 8.8)], look=[2.2, 2.9, 2.4], fov=70, light=SKY, preroll=6.4, cast=[('foe', 'endoverhaul:shellless_shulker', [5.4, -2.6], 45, 'UUID:[I;7,7,7,2]')],
       walk=dict(traveler=[(0, 2.6, 0, 3), (2.2, 2.6, 0, 3), (3, -.2, 0, 2.4), (5, -.6, 0, 2.3)]), aim=dict(traveler=[(0, 'foe'), (1.5, 'foe'), (1.9, [2.6, 7, 4]), (2.3, [-3, 1.6, 2]), (3.2, [2.6, .8, 3])]), wear=SW,
       does=clear(-6.3) + trial(5.6, 3, 2), title='Falling crystal', text='It crumbles off the sphere above. Move before it lands.')
F.room('vault', 5, eye=[(0, 4.7, 3.7, -3.4), (5, 5.2, 3.3, -4)], look=[7.3, 1.6, -6.5], fov=68, light=SKY, walk=dict(traveler=[(0, 5.2, 2, -7), (1.2, 6.2, 1, -7)]), aim=dict(traveler=[(0, [8, .7, -6])]), wear=BARE,
       does=clear(-1.1) + [(-1, 'traveler', 'ready', VAULT), (2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Clear all three waves, and it pays every fighter once.')
