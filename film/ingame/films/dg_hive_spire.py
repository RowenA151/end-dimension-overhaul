"""Shulker Hive Spire, the Crystal Shelf's trial dungeon, from its court to its vault, and what it is where no dragon rules (seed 20261214;
stage.py ask "halls hive_spire": the first is alive, the second, a Hollow Geode, is quiet)."""
from studio import Film, LOOKS
IN = LOOKS['halls']
OUT = dict(lamp=[.5, .36, .26], glow=1.0, bloom=.2, sun=[1.2, .85, .62])
F = Film('dg_hive_spire', at=[4790, 60, 7154], music='shelf_refraction', light='low')
F.player('traveler', light=9)
KIT = dict(chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots')
SW = dict(traveler=dict(KIT, mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(KIT, mainhand='minecraft:iron_sword'))
CORE, VAULT = (4817, 41, 7136), (4827, 41, 7136)
END = 'execute in minecraft:the_end run '
NEVER = 9000000000000000000


def niche(x, y, z, face, tag):
    """A Shulker in one of the den's niches, its back to the wall ({face}: 2 north, 3 south)."""
    return -1, f'{END}summon minecraft:shulker {x} {y} {z} {{Tags:["film","{tag}"],PersistenceRequired:1b,AttachFace:{face}b,Color:16b}}'


def trial(before, wave, mob):
    """The core at work {before} seconds ahead of the shot, its own creatures held back, then in its {wave}th wave with {mob} (the last number of its UUID) as what is left of it."""
    at = '%d %d %d' % CORE
    return [(-before, 'traveler', 'touch', CORE), (.1 - before, f'{END}data merge block {at} {{wave:{wave - 1},arrivals:[],mobs:[],nextWaveAt:{NEVER}L}}'),
            (-.7, f'{END}data merge block {at} {{arrivals:[],mobs:[[I;7,7,7,{mob}]],nextWaveAt:-1L}}')]


F.room('court', 5, eye=[(0, 4.6, 5.2, 11.6), (5, 3.8, 4.5, 10)], look=[-.4, .5, -2], fov=60, light=OUT, walk=dict(traveler=[(0, -1.6, 6.6), (2.4, 0, 3), (5, 0, -2.6)]), aim=dict(traveler=[(0, [0, 1.6, -5]), (1.2, [5, 1.6, -6]), (2.4, [0, 1, -8])]), wear=SW,
       title='Shulker Hive Spire', text='On the Crystal Shelf. Look for a small purpur court with a stair.')
F.room('stair', 4, at=[4790, 45, 7132], eye=[(0, 0, 1.9, -.6), (4, 0, 1.7, -1.6)], look=[0, 4.2, 8], fov=62, light=IN, walk=dict(traveler=[(0, 0, 7, 10), (4, 0, 1, 3.4)]), aim=dict(traveler=[(0, [0, 3, -4]), (4, [.6, 1.6, -4])]), wear=SW,
       text='Fifteen blocks down, the rooms begin.')
F.room('work', 5, at=[4800, 41, 7136], eye=[(0, 3.4, 2.9, 3.4), (5, 3.1, 2.6, 2.6)], look=[-2.2, .8, -.8], fov=74, light=IN, walk=dict(traveler=[(0, 0, -4.4), (1.8, 1.3, -1.9), (5, 1.4, -1.7)]), wear=SW,
       aim=dict(traveler=[(0, [-1, 1.4, 0]), (1.6, [-1, 1.4, 0]), (2.2, [-4, 1, -2.4]), (3.4, [-4, 1, -2.4]), (4, [-4, 1, 2.4])]), title='The cutting room', text='Raw crystal on one side, cut lamps on the other.')
F.room('store', 5, at=[4817, 44, 7121], eye=[(0, 1.5, 2.1, -1.6), (5, 1, 1.9, -1.8)], look=[-1.7, .7, -2.2], light=IN, walk=dict(traveler=[(0, .2, 1.8), (1.4, -1.6, -1.2)]), aim=dict(traveler=[(0, [-2, .5, -3])]), wear=BARE,
       does=[(0, 'traveler', 'ready', (4815, 44, 7118)), (1.9, 'traveler', 'touch', (4815, 44, 7118))], title='A side room', text='Its Cracked Vault opens by hand, once for each player.')
F.room('den', 5, at=[4783, 45, 7127], eye=[(0, -1.7, 2.3, 1.1), (5, -1.4, 2.2, .8)], look=[.8, 1.6, -2.8], fov=70, light=dict(IN, fill=.5, exposure=1.25), walk=dict(traveler=[(0, 5, 0), (1.6, 2.4, -1.2), (3.2, 2.4, -1.2), (4, 2.9, -.8)]), aim=dict(traveler=[(0, [0, 1.6, -3])]), wear=SW,
       does=[niche(4783, 47, 7123, 2, 'a'), niche(4781, 45, 7123, 2, 'b'), niche(4785, 45, 7123, 2, 'c'), niche(4783, 45, 7131, 3, 'd')], title='The den', text='Every Shulker has a niche of its own.')
F.room('chamber', 4.5, at=CORE, eye=[(0, 2.6, 4.6, 9.4), (4.5, 1.8, 4, 8)], look=[-1.6, 1.2, -2], fov=72, light=IN, does=[(-1, 'traveler', 'ready', CORE)], walk=dict(traveler=[(0, -9.5, 0), (4.5, -3, .6)]), aim=dict(traveler=[(0, [0, 1, 0]), (1.4, [0, 1, 0]), (2, [1, 5, -7]), (3, [1, 5, -7]), (3.6, [0, 1, 0])]), wear=SW,
       title='The chamber', text='Raw crystal is stacked on a terrace over the Trial Core.')
F.room('touch', 4.5, at=CORE, eye=[(0, 1.9, 2.2, 4.4), (4.5, 1.5, 2, 3.8)], look=[-.7, 1, 0], light=IN, walk=dict(traveler=[(0, -4, .8), (1.2, -1.8, .3), (3, -1.8, .3), (4, -2.6, .5)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.6, [0, 1, 0]), (3.2, [5, 2, 2])]), wear=SW,
       does=[(-1, 'traveler', 'ready', CORE), (1.5, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and the waves begin.')
F.room('wave', 6, at=CORE, eye=[(0, -3.2, 2.2, 6.6), (6, -2.6, 1.9, 6.2)], look=[(0, .3, .7, 2), (6, 0, .7, 2.2)], fov=62, light=IN, preroll=3,
       cast=[('foe', 'endoverhaul:shellless_shulker', [-.4, 3.1], 90), ('two', 'endoverhaul:shellless_shulker', [1, 1.8], 90), ('box', 'minecraft:shulker', [4, 3.4], 90, 'UUID:[I;7,7,7,1]')],
       walk=dict(traveler=[(0, -2.2, 2.8), (1, -1.4, 2.9), (2, -2.1, 2.7), (3.6, -1.2, 2.3), (6, -1.8, 2.8)]), aim=dict(traveler=[(0, 'foe'), (2.8, 'foe'), (3.2, 'two')]), wear=SW,
       does=trial(2.9, 1, 1) + [(.5, 'traveler', 'attack', 'foe'), (1.8, 'traveler', 'attack', 'foe'), (3.7, 'traveler', 'attack', 'two'), (4.8, 'traveler', 'attack', 'two')],
       title='Waves of Shulkers', text='Some wear their shells, some fight without.')
F.room('fall', 5.5, at=CORE, eye=[(0, .8, 1.6, 9.6), (5.5, .2, 1.6, 9)], look=[-1.4, 2.3, 3.4], fov=68, light=IN, preroll=6.4, cast=[('foe', 'endoverhaul:shellward', [2.6, 3], 90, 'UUID:[I;7,7,7,2]')],
       walk=dict(traveler=[(0, -1, 4), (2.2, -1, 4), (3, -4, 3.4), (5.5, -4.4, 3.2)]), aim=dict(traveler=[(0, 'foe'), (1.6, 'foe'), (1.9, [-1, 6, 4]), (2.3, [-6, 1.6, 3]), (3.2, [-1, .8, 4])]), wear=SW,
       does=trial(5.6, 3, 2), title='Falling crystal', text='Crumbs trickle down first. Move before it lands.')
F.room('vault', 5.5, at=VAULT, eye=[(0, -3.3, 2, 3.2), (5.5, -2.7, 1.7, 2.6)], look=[-.4, .8, -.1], light=IN, walk=dict(traveler=[(0, -4.6, -.8), (1.4, -1.5, -.5)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=BARE,
       does=[(-1, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Clear three waves, and it pays every fighter once.')
F.room('geode', 4.5, at=[-78, 50, -1532], eye=[(0, 1, 3.9, -8.6), (4.5, .6, 3.8, -7.4)], look=[0, 1.7, -1], fov=68, light=IN, cast=[('one', 'endoverhaul:chime_crawler', [-2.3, -2.6], 150), ('two', 'endoverhaul:chime_crawler', [2.4, -1.6], 200)],
       title='Hollow Geode', text='Where no dragon rules, Chime Crawlers live here instead.')
