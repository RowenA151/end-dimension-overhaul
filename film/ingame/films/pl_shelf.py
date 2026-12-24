"""The Crystal Shelf and its Crystal Cathedral: what lives there, what its crystals do, and the way through the hall and off the top (seed 20261214;
stage.py ask "cathedrals 1300 300"). All counted from the middle of the Cathedral's floor; its door faces +x."""
from studio import Film, LOOKS
F = Film('pl_shelf', at=[1319, 60, 295], music='shelf_held_in_air', light='low', wait=25)
F.player('traveler', light=7)
IN = dict(LOOKS['halls'], exposure=1.1, fill=.3)
END = 'execute in minecraft:the_end run '
# an urn drops one stack, and the Cathedral's is a Drift Crystal about one time in three (Dec 24): this one holds it.
# what falls out of the urn flies anywhere: the crystal comes to rest on the stand, where one sees it
POP = END + 'execute as @e[type=item,x=1315,y=62,z=295,distance=..4,nbt={Item:{id:"endoverhaul:drift_crystal"}}] run '
BARE = dict(traveler=dict(mainhand='minecraft:air'))
PICK = dict(traveler=dict(mainhand='minecraft:iron_pickaxe'))
OPEN = dict(fill=.45, exposure=1.1)

F.room('land', 4.5, eye=[(0, 46, 17, 28), (5, 41, 15.6, 27)], look=[(0, 0, 7, 8), (5, 0, 7.6, 7)], fov=62, title='The Crystal Shelf', text='Islands grown over with Shelf Crystal.')
F.room('mole', 4.5, at=[1330, 60, 301], eye=[(0, 2.4, 2.4, -3.4), (5, 1.8, 2.2, -2.8)], look=[(0, 0, .6, 1), (5, 0, .5, .7)], fov=55, light=dict(fill=.6, exposure=1.25), cast=[('mole', 'endoverhaul:shardmole', [0, 0], 200)], walk=dict(traveler=[(0, -.6, 8), (2.6, -.2, 2.3)]), aim=dict(traveler=[(0, 'mole')]), wear=BARE,
       title='Shardmole', text='Walk up to one and it digs in. Only its crystals show.')
F.room('leap', 4.5, preroll=.6, eye=[(0, -8.6, 3.6, -16.4), (5, -9.2, 3.5, -15.9)], look=[(0, -9.2, 3.4, -8), (5, -9.6, 3.4, -8)], fov=58, light=OPEN, cast=[('soft', 'endoverhaul:shellless_shulker', [-11.4, -8.2], 270)],
       walk=dict(traveler=[(0, -7.4, -8), (1.1, -7.4, -8), (3, -11.8, -8.4)]), aim=dict(traveler=[(0, 'soft'), (2.6, [-11, .5, -8]), (3.2, [-7.5, .6, -8])]), wear=BARE, does=[(1.1, 'traveler', 'jump', dict(gravity=.25))],
       title='Low gravity', text='Near a Drift Crystal you jump high and fall slowly. So do Shellless Shulkers.')
F.shot('mine', 3.5, ['traveler', dict(at=[-3, 0, 21], high=1, wide=1)], 'full', start=60, up=8, light=OPEN, walk=dict(traveler=[(0, -1.4, 22.2)]), aim=dict(traveler=[(0, [-3, .4, 21])]), wear=PICK,
       does=[(-1, END + 'setblock 1316 60 316 endoverhaul:shelf_crystal_cluster[facing=east]'), (.3, 'traveler', 'swing'), (.7, 'traveler', 'swing'), (1.1, 'traveler', 'swing'), (1.5, 'traveler', 'swing'), (1.7, END + 'setblock 1316 60 316 air destroy')], title='Shelf Crystal', text='Break a full cluster for one.')
F.room('door', 4.5, eye=[(0, 24, 4.6, 10.5), (5, 20.5, 4, 9)], look=[(0, 0, 11.6, 0), (5, 0, 10.4, 0)], fov=74, walk=dict(traveler=[(0, 11.4, 1), (4, 6.4, 0), (5, 5.4, 0)]), wear=BARE, title='The Crystal Cathedral', text='A hall built round one great crystal.')
F.room('hall', 4, eye=[(0, 4.5, 4.5, 1.7), (5, 4.2, 4.2, 1.9)], look=[(0, -.6, 1.1, 3.8), (5, -.9, 1.1, 3.6)], fov=75, light=IN, walk=dict(traveler=[(0, 2.3, 4.3), (1.2, 1.5, 4.2)]), aim=dict(traveler=[(0, [0, 1.2, 4]), (1.8, [-2.8, 1.6, 2.8]), (2.8, [0, 4.5, 0])]), wear=BARE,
       title='The seats', text='All of them face the crystal. It has grown over some.')
F.room('urn', 3.5, eye=[(0, -3.9, 4.6, 3), (4, -3.9, 4.3, 2.7)], look=[-4.1, 1.9, -.4], fov=66, light=IN, walk=dict(traveler=[(0, -4.8, -1.4)]), aim=dict(traveler=[(0, [-4, 2.4, 0])]), wear=BARE,
       does=[(-1, END + 'setblock 1315 62 295 endoverhaul:first_urn{item:{id:"endoverhaul:drift_crystal",count:1}}'), (1.2, 'traveler', 'swing'), (1.35, END + 'setblock 1315 62 295 air destroy'), (1.4, POP + 'tp @s 1315.5 62.2 295.5'), (1.4, POP + 'data merge entity @s {Motion:[0d,.2d,0d],PickupDelay:200s}'), (1.5, POP + 'tp @s 1315.5 62.4 295.5')], title="The First's Urn", text='Break it. A Drift Crystal may be inside.')
F.room('drop', 5.5, eye=[(0, 12, 27.4, 7), (1, 12.4, 27.2, 7.4), (1.5, 12.4, 30.2, 7.4), (1.9, 12.4, 30.9, 7.4), (2.4, 12.4, 30.0, 7.4), (2.8, 12.4, 28.1, 7.4), (3.2, 12.4, 25.3, 7.4), (3.6, 12.4, 21.76, 7.4), (4, 12.4, 17.57, 7.4), (4.4, 12.4, 12.84, 7.4), (6, 12, 12.2, 7)], look=[(0, 2, 25.6, 0), (1, 2, 25.6, 0), (1.5, 2.5, 28.6, 0), (1.9, 2.9, 29.3, 0), (2.4, 3.4, 28.4, 0), (2.8, 3.8, 26.5, 0), (3.2, 4, 23.7, 0), (3.6, 4, 20.16, 0), (4, 4, 15.97, 0), (4.4, 4, 11.24, 0), (6, 4.2, 10.8, 0)], fov=58,
       walk=dict(traveler=[(0, 2, 25, 0), (1, 2, 25, 0), (2, 3.4, 24, 0), (4.3, 4.3, 10, 0), (6, 4.3, 10, 0)]), aim=dict(traveler=[(0, [12, 26, 6]), (6, [14, 12, 8])]), wear=BARE, does=[(1, 'traveler', 'jump', dict(gravity=.25))], title='From the top', text='Steps lead up to its Drift Crystal. The way down is slow.')
