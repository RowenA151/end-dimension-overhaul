"""The Obsidian Wastes, a place film: the land, a frozen wave, a burst islet and one of the First's quarries (seed 20261214)."""
from studio import Film, LOOKS
OPEN = dict(LOOKS['low'], fill=.5, exposure=1.2)
LAND, WAVE, ISLET = [3768, 58, 2892], [3807, 44, 2875], [3907, 65, 2953]
PIT, VAULT = [3752, 76, 5368], (3746, 76, 5368)
HOARD = '3909 66 2953'
END = 'execute in minecraft:the_end run '
F = Film('pl_obsidian', at=LAND, music='obsidian_black_glass', bed='ambient/obsidian/loop', light='low')
F.player('traveler', light=7)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
CALM = dict(traveler=dict(mainhand='minecraft:iron_sword'))
PICK = dict(traveler=dict(mainhand='minecraft:iron_pickaxe'))
F.room('land', 5, eye=[(0, 11, 6, -21), (5, 8.6, 5.6, -18.4)], look=[-9, 5, 0], fov=62, light=OPEN, walk=dict(traveler=[(0, 2.6, -13.4), (4, -5, -9), (5, -6.4, -8)]), wear=SW,
       title='The Obsidian Wastes', text='Pale stone, broken by black glass.')
F.room('wave', 5, at=WAVE, eye=[(0, -7.4, 5.4, 3.4), (5, -6.2, 4.8, 2.4)], look=[3, 2.2, -2], fov=56, light=dict(OPEN, key=[35, 24]), walk=dict(traveler=[(0, 6, 1, -2), (2, 3, 0, -2.6), (3.6, .4, 0, -2.2), (4.2, -.4, 0, -1.7), (5, -.5, 0, -1.6)]), wear=SW,
       title='Frozen waves', text='Obsidian curls overhead, high enough to walk under.')
F.shot('islet', 4.5, [dict(at=[1, 3, 1], high=7, wide=10)], 'full', at=ISLET, start=0, up=20, push=.12, light=OPEN, walk=dict(traveler=[(0, -7, 5, 0), (1.5, -5, 6, 0), (2.2, -2.9, 7, 0), (2.4, -1.4, 7.9, 0), (2.6, .1, 7.6, 0), (2.85, 2, 5, 0), (3.6, 4.4, 5, .4), (5, 5.4, 4, .8)]),
       title='Burst islets', text='Small islands lie split open. Leap from half to half.')
F.room('hoard', 4.5, at=ISLET, eye=[(0, -2.5, 3.7, -3), (5, -2.1, 3.3, -2.5)], look=[1.3, 1.5, .4], fov=56, light=dict(OPEN, key=[30, 40], lamp=[.6, .42, .3], glow=.7, fill=1.3, exposure=1.35), walk=dict(traveler=[(0, -.2, 0, .5)]), aim=dict(traveler=[(0, [2, 1.4, 0])]), wear=PICK,
       does=[(-1.1, f'{END}setblock {HOARD} endoverhaul:hoard_crystal'), *[(t, 'traveler', 'swing') for t in (.6, 1, 1.4, 1.8, 2.2)], (2.4, f'{END}setblock {HOARD} minecraft:air destroy'),
             *[(2.45, f'{END}summon minecraft:experience_orb 3909.4 66.4 2953.5 {{Value:{v}s}}') for v in (7, 7, 7, 3)]],
       title='Hoard Crystals', text='They sit in the split. Mine them for XP.')
F.room('quarry', 5, at=PIT, eye=[(0, 11.5, 8.5, 6.4), (5, 9.6, 7.4, 5)], look=[0, .6, -1], fov=64, light=OPEN, walk=dict(traveler=[(0, 7, 4, 1), (3.6, 3, 0, 1), (5, 1, 0, .9)]), aim=dict(traveler=[(0, [-5, 1, 0])]), wear=SW,
       title="The First's quarry", text='A stepped pit with a stair down to the floor.')
F.room('peeled', 6, at=PIT, eye=[(0, .6, 2.4, -5.2), (6, .3, 2.2, -4.6)], look=[-.5, 1.4, 0], fov=60, light=dict(OPEN, key=[40, 40], fill=.6), cast=[('foe', 'endoverhaul:peeled', [-2.4, -.4], 270, 'Health:200f,attributes:[{id:"minecraft:generic.max_health",base:200d},{id:"minecraft:generic.knockback_resistance",base:1d}]')],
       walk=dict(traveler=[(0, 2, .2), (1, 2, .2), (1.6, -.6, 0), (2.4, .2, .2), (3.2, -.4, 0), (4.2, .6, .2), (5, 0, 0)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=[(1.7, 'traveler', 'attack', 'foe', 'stab'), (3.3, 'traveler', 'attack', 'foe', 'uppercut'), (4.9, 'traveler', 'attack', 'foe', 'right')], title='The Peeled', text='One of them guards the floor.')
F.room('vault', 5, at=list(VAULT), eye=[(0, 4.4, 2.2, -2.6), (5, 3.5, 1.9, -2)], look=[.2, .9, .2], light=dict(OPEN, key=[40, 40], lamp=[.8, .55, .4]), walk=dict(traveler=[(0, 4.4, 1.4), (1.4, 2, .9)]), aim=dict(traveler=[(0, [0, .5, 0])]), wear=CALM,
       does=[(0, 'traveler', 'ready', VAULT), (2.1, 'traveler', 'touch', VAULT)], title='A Cracked Vault', text='It opens by hand, once for each player.')
