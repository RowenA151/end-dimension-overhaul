"""The End Brewers and their big cousin, for trailer.py: one more Breath Gel and a Brewer bursts out as an Ingestor; an Ingestor pours into a Brewer (seed 20261214, open ground in the Chorus Grove)."""
from studio import Film
OPEN = [3372, 57, 2074]
F = Film('trailer_brew', at=OPEN, music='grove_grown_thick', light=dict(key=[60, 30], fill=.7, exposure=1), gametime=40000)
F.player('traveler', light=5)
B = 'endoverhaul:end_brewer'
SLOW = ',PersistenceRequired:1b,attributes:[{id:"minecraft:generic.movement_speed",base:0}]'
F.room('swell', 8, eye=[(0, -2.6, 1.7, -3.6), (3.4, -2.9, 1.9, -4), (8, -3.6, 2.4, -5.2)], look=[(0, .3, .8, .2), (3, .2, 1.2, .2), (8, .2, 1.7, .3)], fov=62, preroll=2,
       cast=[('one', B, [0, 0], 120, 'BreathFed:3' + SLOW), ('two', B, [3.4, -.9], 90, 'BrewState:2,Clumps:1,BrewTicks:0,Potion:"minecraft:healing"' + SLOW), ('three', B, [3.6, 1.4], 110, 'BrewState:2,Clumps:1,BrewTicks:0,Potion:"minecraft:swiftness"' + SLOW)],
       wear=dict(traveler=dict(mainhand='endoverhaul:breath_gel')), walk=dict(traveler=[(0, -2.2, .4), (1.2, -2.2, .4), (2.4, -3.3, .9)]), aim=dict(traveler=[(0, 'one'), (3, 'one'), (4.2, [0, 2, 0])]),
       does=[(-1.5, 'traveler', 'setting', dict(name='brewer.ingestorGel', value=4)), (.5, 'traveler', 'swing'), (.6, 'traveler', 'give', 'one'), (1.4, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air'))])
F.room('pour', 7, eye=[(0, -.6, 1.9, -5.4), (7, .2, 1.6, -4.8)], look=[(0, 0, 1.2, 0), (7, .5, 1, 0)], fov=56, preroll=1.2,
       cast=[('big', 'endoverhaul:ingestor', [-1.6, .4], -90, 'Seed:{id:"minecraft:glistering_melon_slice",count:1},Stock:6' + SLOW), ('one', B, [1.2, .2], 90, SLOW[1:])],
       walk=dict(traveler=[(0, 3.2, 1.4)]), aim=dict(traveler=[(0, 'big'), (3, 'one')]))
