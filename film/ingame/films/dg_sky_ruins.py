"""The two ruins of the Starward Shoals: the Torn Tower (middle 239 329 -87) and the Slipped Mooring (302 342 14); seed 20261214, `endoverhaul locate skyruin`."""
from studio import Film, LOOKS
SKY = dict(LOOKS['low'], fill=.55, exposure=1.15, haze=.004)
IN = dict(LOOKS['halls'], fill=.6, exposure=1.5, sky=[.12, .15, .2], lamp=[.9, .65, .45], saturation=.86)
TOWER, LOFT, TOP = [239, 330, -87], [239, 337, -87], [239, 344, -87]  # where one stands on its ground, middle and top floor
MOOR, WELL = [302, 343, 14], [302, 322, 14]  # on the islet, and on the piece of land at the chain's end
VAULT = (241, 344, -91)
URN = '299 322 11'
F = Film('dg_sky_ruins', at=TOWER, music='sky_loose_stars', light='low')
F.player('traveler', light=6)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
BARE = dict(traveler=dict(SW['traveler'], mainhand='minecraft:air', offhand='minecraft:air'))
# the tower's own creatures make room for the shot's
EMPTY = [(-1.1, f'execute in minecraft:the_end run tp @e[type={k},tag=!guard,tag=!wick,x=229,y=325,z=-97,dx=20,dy=30,dz=20] 0 -400 0') for k in ('minecraft:shulker', 'minecraft:shulker_bullet', 'endoverhaul:wick')]
F.room('tower', 5, eye=[(0, 18, 8, -25), (5, 15.6, 7.6, -22.6)], look=[0, 8.6, -1], fov=60, light=SKY, walk=dict(traveler=[(0, -3.4, -8.4), (5, 0, -5)]), wear=SW, does=EMPTY, title='Torn Tower', text='Part of an End City, adrift in the Starward Shoals.')
F.room('claws', 4, eye=[(0, -13, 6.6, 8.5), (4, -12.2, 6.4, 7.4)], look=[-4, 4.8, .2], fov=70, light=dict(SKY, key=[50, 34]), walk=dict(traveler=[(0, -5, 6.2), (2.6, -5.2, 4)]), aim=dict(traveler=[(0, [-4, 2, -4]), (2.2, [-4, 2, -4]), (3, [-3, 9, 0])]), wear=SW, does=EMPTY, title='Claw marks', text='Long gashes cut the wall, and the ground below is burned.')
F.room('loft', 5, at=LOFT, eye=[(0, -1.9, 2, 2.3), (5, -1.5, 1.8, 1.7)], look=[2, 1.3, -1], light=IN, walk=dict(traveler=[(0, -1.2, -1), (2, .6, -1)]), aim=dict(traveler=[(0, [2, 2, -1])]), wear=BARE, does=EMPTY, title='The middle floor', text='Moulted skins still hang here to dry.')
F.room('guard', 6, at=LOFT, eye=[(0, -2.1, 2.1, 1.6), (6, -1.9, 1.9, 1.3)], look=[1, .8, -.8], fov=72, light=IN, cast=[('guard', 'minecraft:shulker', [1, -2], 0)], preroll=2.4,
       walk=dict(traveler=[(0, 1, .9), (1.4, .9, 1.5), (2.4, 1, 0), (3.2, .9, .7), (3.6, 1, .1), (4.3, .9, .6), (4.7, 1, .1), (6, 1, .4)]), aim=dict(traveler=[(0, 'guard')]), wear=SW,
       does=EMPTY + [(2.6, 'traveler', 'attack', 'guard', 'right'), (3.7, 'traveler', 'attack', 'guard', 'stab'), (4.8, 'traveler', 'attack', 'guard', 'slam')], title='Shulkers', text='Two still guard the way up. Strike while the shell is open.')
F.room('bridge', 4, at=LOFT, eye=[(0, 8.4, 3, -9.5), (4, 11, 2.8, -9)], look=[(0, 9, 1, 0), (4, 12, 1, 0)], fov=62, light=dict(SKY, key=[50, 34]), walk=dict(traveler=[(0, 4.6, 0, 0), (1.3, 9.2, 0, 0), (1.48, 10.1, .9, 0), (1.62, 10.9, 1.15, 0), (1.78, 11.7, .8, 0), (1.95, 12.6, 0, 0), (2.5, 13.8, 0, .2)]),
       aim=dict(traveler=[(0, [15, 1.4, 0]), (2.6, [15, .5, 1])]), wear=BARE, does=EMPTY, title='The broken bridge', text="Leap the gap: one of the First's Urns stands in the next tower's foot.")
F.room('vault', 5, at=TOP, eye=[(0, -.8, 1.9, -1), (5, -.2, 1.7, -1.5)], look=[1.9, .7, -3.6], light=dict(SKY, key=[35, 50], sun=[1.05, .8, .62], exposure=1), walk=dict(traveler=[(0, 3, .4), (1.6, 2.2, -1.9)]), aim=dict(traveler=[(0, [2, .5, -4])]), wear=BARE,
       does=EMPTY + [(0, 'traveler', 'ready', VAULT), (2.2, 'traveler', 'touch', VAULT)], title='The top floor', text="The tower's Cracked Vault opens by hand, once for each player.")
F.room('wick', 6, at=TOP, eye=[(0, .4, 1.6, .8), (6, .8, 1.4, .4)], look=[2.6, .9, -2], light=dict(SKY, key=[35, 50], sun=[.95, .74, .6], exposure=1, lamp=[.5, .36, .26]), cast=[('wick', 'endoverhaul:wick', [3, -2], 60)], walk=dict(traveler=[(0, .8, -2.8), (1.3, 1.7, -2.4)]), aim=dict(traveler=[(0, 'wick')]), wear=BARE,
       does=EMPTY + [(1.8, 'traveler', 'give', 'wick')], title='A Wick', text='Sometimes one is still chained here. Open its cage by hand.')
F.room('mooring', 5, at=MOOR, eye=[(0, -28, -12, -17), (5, -25, -12.4, -16)], look=[0, -10.4, 0], fov=60, light=dict(SKY, key=[80, 30], fill=.65, exposure=1.25), walk=dict(traveler=[(0, -3, -10, 3), (5, -3, -15, 3)]), wear=BARE, title='Slipped Mooring', text='A great chain hangs under this islet, with land in its last link.')
F.room('stage', 4, at=MOOR, eye=[(0, -2.6, 2.6, -5), (4, -2, 2.4, -6)], look=[2, 1.2, -12.5], light=SKY, walk=dict(traveler=[(0, .8, -7.4), (2.6, 1.6, -11.6)]), aim=dict(traveler=[(0, [2, 1.5, -20]), (2.4, [2, 1.5, -20]), (3.2, [6, 7, -20])]), wear=BARE, title='The landing stage', text='One lamp still burns, toward the nearest fixed star.')
F.room('vine', 5, at=MOOR, eye=[(0, -9.5, -12, 8), (5, -9, -17, 7.4)], look=[(0, -2.4, -10, 2.4), (5, -2.4, -14.6, 2.4)], light=SKY, walk=dict(traveler=[(0, -3, -8, 3), (5, -3, -14.4, 3)]), aim=dict(traveler=[(0, [-1, -22, 1])]), wear=BARE, title='Down the Driftvine', text='Climb down through the shaft. It is also the way back.')
F.room('urn', 6, at=WELL, eye=[(0, -8.4, 2.1, -1.4), (6, -7.6, 1.8, -1.7)], look=[-2.2, .8, -1.7], light=SKY, walk=dict(traveler=[(0, -3, 2.4), (1.8, -3, -1.1)]), aim=dict(traveler=[(0, [-3, .5, -3])]), wear=SW,
       does=[(-1, f'execute in minecraft:the_end run kill @e[type=item,x=302,y=322,z=14,distance=..12]'), (-.9, f'execute in minecraft:the_end run setblock {URN} endoverhaul:first_urn{{LootTable:"endoverhaul:pots/slipped_mooring"}}'), (2.6, 'traveler', 'swing'), (2.75, f'execute in minecraft:the_end run setblock {URN} minecraft:air destroy'), (2.75, f'execute in minecraft:the_end run loot spawn 299.5 322.4 11.5 loot endoverhaul:pots/slipped_mooring')], title='A broken well', text="Two of the First's Urns lie beside it. Break one for what it holds.")
