"""The End Brewers and their big cousin, for trailer.py: one more Breath Gel and a Brewer bursts out as an Ingestor; an Ingestor bends down over a Brewer; sugar in, a clump out, and off with it (seed 20261214, open ground in the Chorus Grove)."""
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
# a small one goes up to a big one, which bends down over it and breathes on it; and it makes itself as big as it can
F.room('bend', 9, eye=[(0, .9, 1.5, -5.7), (4, 1.1, 1.2, -4.9), (9, 1.1, 1.1, -4.2)], look=[(0, -.2, 1.35, 0), (4, .1, 1.1, 0), (6, .1, 1.1, 0), (9, .5, 1.05, 0)], fov=54, preroll=3,
       cast=[('big', 'endoverhaul:ingestor', [-1.5, .2], -90, SLOW[1:]), ('one', B, [1.2, .2], 90, 'PersistenceRequired:1b')], does=[(-1.6, 'one', 'meet', dict(at='big', name='bend'))])
# sugar in: it tastes it, and brews
F.room('hand', 6, eye=[(0, -2.5, 1.6, -3.1), (6, -2, 1.4, -2.6)], look=[(0, .5, .85, 0), (6, .6, .75, -.1)], fov=48, preroll=1.6, cast=[('one', B, [1.2, -.4], 62, SLOW[1:])], wear=dict(traveler=dict(mainhand='minecraft:sugar')),
       walk=dict(traveler=[(0, -.35, .4)]), aim=dict(traveler=[(0, [1.2, .7, -.4])]),
       does=[(.8, 'traveler', 'swing'), (.9, 'traveler', 'give', 'one'), (1.7, 'traveler', 'hold', dict(slot='mainhand', item='minecraft:air'))])
# and the potion out
F.room('offer', 5, eye=[(0, 1.5, 1.4, -3.4), (5, 1.3, 1.2, -2.8)], look=[(0, .5, .8, 0), (5, .5, .75, 0)], fov=48, preroll=1.6,
       cast=[('one', B, [1.2, -.4], 62, 'BrewState:2,Clumps:2,BrewTicks:0,Potion:"minecraft:swiftness"' + SLOW)], walk=dict(traveler=[(0, -.35, .4)]), aim=dict(traveler=[(0, [1.2, .7, -.4])]),
       does=[(1.2, 'traveler', 'swing'), (1.3, 'traveler', 'give', 'one')])
F.room('gulp', 5, eye=[(0, -2.7, 1.5, -2.2), (2.2, -2.5, 1.45, -2), (5, -3, 1.8, -2.6)], look=[(0, -.5, 1.15, .6), (2.2, -.5, 1.15, .6), (3.4, 2, 1, 2.6), (5, 5, 1.1, 5)], fov=50, cast=[('one', B, [1.4, 1], 120, 'NoAI:1b')],
       wear=dict(traveler=dict(mainhand='endoverhaul:potion_clump[minecraft:potion_contents={potion:"minecraft:swiftness"}]')),
       walk=dict(traveler=[(0, -.7, .6), (2.4, -.7, .6), (3.2, 1.2, 2.6), (5, 8, 9)]), aim=dict(traveler=[(0, [-2, 1.5, -3]), (2, [-2, 1.5, -3]), (2.6, [10, 1.4, 12])]), does=[(.9, 'traveler', 'use')], act=dict(traveler=[(1, 'drink'), (1.8, 'rest')]))
