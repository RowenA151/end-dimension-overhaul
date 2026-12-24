"""City Undercroft, the dungeon under some End Cities: from the city to the vault (seed 20261214; stage.py ask "undercrofts 0 0 30": the fourth is
alive and has a dry dock)."""
from studio import Film, LOOKS
IN = dict(LOOKS['halls'], fill=.45, exposure=1.2)
CORE, CRACKED, VAULT = (2290, 44, 656), (2270, 44, 669), (2302, 44, 656)
F = Film('dg_undercroft', at=[2259, 57, 675], music='domain_what_sleeps', light='low')
F.player('traveler', light=9)
KIT = dict(chest='minecraft:iron_chestplate', legs='minecraft:iron_leggings', feet='minecraft:iron_boots')
SW = dict(traveler=dict(KIT, mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(KIT, mainhand='minecraft:iron_sword'))
END = 'execute in minecraft:the_end run '
NEVER = 9000000000000000000
SHELLLESS, STILLED = 'endoverhaul:shellless_shulker', 'endoverhaul:stilled'


PINNED = 'Health:40f,attributes:[{id:"minecraft:generic.max_health",base:40d},{id:"minecraft:generic.movement_speed",base:0d},{id:"minecraft:generic.flying_speed",base:0d},{id:"minecraft:generic.knockback_resistance",base:1d}]'  # stays where the blows land


def trial(before, wave, mob):
    """The core at work {before} seconds ahead of the shot, its own creatures held back, then in its {wave}th wave with {mob} (the last number of its UUID) as what is left of it."""
    at = '%d %d %d' % CORE
    return [(-before - .2, 'traveler', 'ready', CORE), (-before, 'traveler', 'touch', CORE), (.1 - before, f'{END}data merge block {at} {{wave:{wave - 1},arrivals:[],mobs:[],nextWaveAt:{NEVER}L}}'),
            (-.7, f'{END}data merge block {at} {{arrivals:[],mobs:[[I;7,7,7,{mob}]],nextWaveAt:-1L}}')]


F.room('city', 5, eye=[(0, 28, 8, -29), (5, 26, 7.6, -27)], look=[-2, 14, 0], fov=68, light={}, walk=dict(traveler=[(0, 20.4, 5, -24.4), (5, 11, 4, -18)]), aim=dict(traveler=[(0, [0, 12, 0]), (1.8, [0, 12, 0]), (3, [0, 2, -4])]), wear=SW,
       title='City Undercroft', text='Some End Cities have a dungeon under them.')
F.room('stair', 4.5, eye=[(0, 2.2, 2.9, -2.2), (4.5, 1.9, 2.6, -1.9)], look=[-.5, -.4, .4], fov=76, light=IN, walk=dict(traveler=[(0, -.5, 0, -4), (1, -1.8, 0, -2), (1.8, -2, 0, .6), (2.4, -1, 0, 1), (3.2, -1, -1, -1), (4, 1, -2, -1), (4.5, 1, -2.6, .3)]), aim=dict(traveler=[(0, [0, .6, 0]), (2.6, [-1, 0, -2])]), wear=SW,
       title='The way down', text='A lit stair winds down through the ground floor.')
F.room('work', 4.5, at=[2270, 44, 656], eye=[(0, 1.4, 2.3, -2), (4.5, .9, 2.1, -1.6)], look=[-3, .8, 1.8], fov=64, light=IN, walk=dict(traveler=[(0, -7, 0, -.4), (2, -3.4, 0, .4), (4.5, -3.2, 0, .5)]), aim=dict(traveler=[(0, [0, 1.4, 0]), (1.4, [0, 1.4, 0]), (2, [-3, .8, 3.5]), (3.4, [-3, .8, 3.5]), (4, [0, 1.2, 3.5])]), wear=SW,
       title='The yard', text='Purpur lies half cut on its trestles.')
F.room('roost', 5.5, at=[2270, 44, 666], eye=[(0, -1.7, 2.3, -1.9), (5.5, -1.3, 2.1, -1.5)], look=[1.9, 1.5, 1.3], fov=66, light=IN, walk=dict(traveler=[(0, .2, 0, -3.4), (1.4, .4, 0, 1.4), (3.5, .4, 0, 1.4), (4.2, 0, 0, .9)]), aim=dict(traveler=[(0, [0, .6, 3]), (2.8, [0, .6, 3]), (3.3, [4, 2.4, 1])]), wear=BARE,
       does=[(-1, f'{END}tp @e[type=shulker,x=2264,y=43,z=660,dx=12,dy=6,dz=12] 0 -400 0'), (-.9, f'{END}summon minecraft:shulker 2274 46 667 {{Tags:["film","sleeper"],PersistenceRequired:1b,AttachFace:5b,Color:16b}}'), (0, 'traveler', 'ready', CRACKED), (1.7, 'traveler', 'touch', CRACKED)]
            + [(2.8 + i * .2, f'{END}data merge entity @e[tag=sleeper,limit=1] {{Peek:{min(60, 20 + 20 * i)}b}}') for i in range(13)],
       title='The roost', text='It has a Cracked Vault, and a Shulker in the wall.')
F.room('dock', 5, at=CORE, eye=[(0, -9.4, 6, 8.8), (5, -7.6, 5.4, 8.4)], look=[1, 0, -1], fov=62, light=dict(IN, fill=.6, exposure=1.35), does=[(-1, 'traveler', 'ready', CORE)], walk=dict(traveler=[(0, -13, 0, 0), (5, -4.4, 0, 0)]), aim=dict(traveler=[(0, [0, 1, 0]), (1.6, [0, 1, 0]), (2.4, [3, 4, -3]), (3.6, [3, 4, -3]), (4.2, [0, 1, 0])]), wear=SW,
       title='The dry dock', text='The Trial Core waits on a half-built End Ship.')
F.room('touch', 4, at=CORE, eye=[(0, -2.6, 2.3, -3.6), (4, -2.1, 2.1, -3.2)], look=[-.2, 1, .2], light=IN, walk=dict(traveler=[(0, -3.8, 0, .9), (1.1, -1.7, 0, .5), (2.6, -1.7, 0, .5), (3.4, -2.6, 0, .9)]), aim=dict(traveler=[(0, [0, 1, 0]), (2.4, [0, 1, 0]), (2.9, [-5, 1.4, -4])]), wear=SW,
       does=[(-1, 'traveler', 'ready', CORE), (1.4, 'traveler', 'touch', CORE)], title='Touch it', text='It opens, and three waves begin.')
F.room('wave', 5.5, at=CORE, eye=[(0, -.9, 2, 2.9), (5.5, -1.3, 1.8, 2.7)], look=[-4, .7, -.7], fov=64, light=IN, cast=[('foe', SHELLLESS, [-3.2, -.2], 90, PINNED), ('two', SHELLLESS, [-3, -2.2], 90, PINNED), ('three', SHELLLESS, [-6.4, -2], 0)],
       walk=dict(traveler=[(0, -5.4, 0, .3), (.8, -4.6, 0, .2), (1.6, -5.2, 0, .5), (2.4, -4.5, 0, .2), (3.6, -4.2, 0, -.6), (5.5, -4.6, 0, -.3)]), aim=dict(traveler=[(0, 'foe'), (2.7, 'foe'), (3.2, 'two')]), wear=SW,
       does=trial(1, 1, 1) + [(.8, 'traveler', 'attack', 'foe', 'right'), (2.2, 'traveler', 'attack', 'foe', 'slam'), (3.6, 'traveler', 'attack', 'two', 'left'), (4.6, 'traveler', 'attack', 'two', 'uppercut')],
       title='Shulkers without shells', text='They leap at you from all sides. Keep moving.')
F.room('stilled', 5.5, at=CORE, eye=[(0, -4.6, 3.4, 8.4), (5.5, -4.2, 3.2, 7.8)], look=[-3.3, 1.2, 0], fov=44, light=IN, cast=[('foe', STILLED, [-2, 0], 90)],
       walk=dict(traveler=[(0, -5.2, 0, .1), (1, -4, 0, .1), (1.9, -5, 0, .3), (3, -3.8, 0, .2), (4, -5, 0, .3), (4.7, -4, 0, .2), (5.5, -4.5, 0, .2)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=trial(1, 2, 1) + [(1.1, 'traveler', 'attack', 'foe', 'wide'), (3.1, 'traveler', 'attack', 'foe', 'stab'), (4.7, 'traveler', 'attack', 'foe', 'left')],
       title='The Stilled', text='In wave two. When it lifts both fists, step back.')
F.room('fall', 5.5, at=CORE, eye=[(0, .6, 1.7, 3), (5.5, .2, 1.7, 2.8)], look=[-4, 1.9, -.6], fov=72, light=IN, preroll=6.4, cast=[('foe', 'minecraft:shulker', [-1.8, -2], 90, 'UUID:[I;7,7,7,2],attributes:[{id:"minecraft:generic.scale",base:1.35d}]')],
       walk=dict(traveler=[(0, -4, 0, 0), (2.2, -4, 0, 0), (2.9, -7, 0, .6), (5.5, -7.2, 0, .5)]), aim=dict(traveler=[(0, 'foe'), (1.4, 'foe'), (1.8, [-3.6, 6, 0]), (2.3, [-8, 1.5, .6]), (3.2, [-4, .8, 0])]), wear=SW,
       does=trial(5.6, 3, 2), title='Falling purpur', text='Crumbs trickle down first. Move before it lands.')
F.room('vault', 5.5, at=VAULT, eye=[(0, -4, 2.2, 3), (5.5, -3.2, 1.8, 2.4)], look=[-.2, .9, -.1], light=IN, walk=dict(traveler=[(0, -5.4, 0, -.8), (1.5, -1.7, 0, -.7)]), aim=dict(traveler=[(0, [0, .7, 0])]), wear=BARE,
       does=[(-1, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The Trial Vault', text='Clear three waves, and it pays every fighter once.')
F.room('dead', 4.5, at=[11262, 44, -2184], eye=[(0, 1.6, 2.4, -10), (4.5, 1, 2.1, -8.2)], look=[-.4, 1, 0], fov=66, light=dict(IN, fill=.55, exposure=1.3), cast=[('one', SHELLLESS, [-1.2, -5.4], 200), ('two', SHELLLESS, [1.3, -3.6], 120), ('three', SHELLLESS, [-.4, -2.6], 180)],
       title='Under a dead city', text='Where the dragon is dead, the rooms are cracked and webbed.')
