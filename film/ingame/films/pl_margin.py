"""The First Margin: the ringed land of a First well (Heart -696 65 -2232), its cairns, its beat, a causeway, an urn, and who walks there (seed 20261214)."""
from studio import Film, LOOKS
WELL, CAIRN, ROAD, URN = [-696, 65, -2232], [-643, 60, -2212], [-603, 57, -2216], [-644, 67, -2185]
FIELD, GLADE, FLAT = [-712, 64, -2176], [-680, 63, -2207], [-692, 64, -2208]  # cairns south of the well, a chorus plant, open ground
SCUTTER, MOTH, FIRST, LOST = ('endoverhaul:' + k for k in ('scutter', 'chorus_moth', 'the_first', 'aberrant_enderman'))
OPEN = dict(LOOKS['low'], fill=.5, exposure=1.2, haze=.004)
DUSK = dict(OPEN, sun=[.6, .5, .5], fill=.42, exposure=1.15, horizon=[.014, .06, .08], zenith=[.005, .01, .025])  # less sun and a darker sky, so that the beat's light shows
FED = 'Fed:6000,Digs:2,DigCooldown:6000'  # noses the ground more often
END = 'execute in minecraft:the_end run '
SW = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))


def beat(at, front, w=WELL):
    """The well's beat has run {front} blocks out at {at} seconds (first/WellPulse: 0.7 blocks a tick, one every 400 ticks)."""
    own = w[0] * 31 + w[2]; own = abs(own) % 997 * (1 if own > 0 else -1)
    return (-1, dict(do='age', ticks=round(front / .7 - (at + 1) * 20) - own, every=400))


QUIET = beat(0, 200)  # past its reach: no beat in this shot

SWEPT = [(-1.12, END + f'fill -704 60 -2220 -680 67 -2196 minecraft:{a} replace minecraft:{b}') for a, b in (('end_stone', 'sculk'), ('air', 'sculk_vein'))]  # the First leave sculk where they walk: what an earlier take left

F = Film('pl_margin', at=WELL, music='margin_they_remember', light='low')
F.player('traveler', light=6)
F.room('land', 4, eye=[(0, 22, 21, 47), (5, 20, 19, 42)], look=[0, -1, -8], fov=62, light=OPEN, walk=dict(traveler=[(0, 9, 25), (5, 6, 17)]), wear=SW, does=[QUIET, *SWEPT],
       title='First Margin', text='The stone lies in rings round a well of the First.')
F.room('cairn', 4.5, at=CAIRN, eye=[(0, 5.9, 1.7, 7.9), (5, 5.3, 1.7, 7.2)], look=[-1.4, 6.8, 0], fov=72, light=OPEN, walk=dict(traveler=[(0, 4.4, 3), (1.2, 2.8, 3.2), (2.8, 2.8, 3.2), (5, -2, 3.4)]), aim=dict(traveler=[(0, [-1, 13, 0]), (2.6, [-2, 13, 0]), (3.1, [-20, 2, 0])]), wear=SW, does=[QUIET],
       title='Way cairns', text='The arm at the top points to the well.')
F.room('beat', 4.5, at=FIELD, eye=[(0, 3, 3, 7), (5, 2.6, 2.8, 6.2)], look=[0, 1.9, -8], fov=62, light=DUSK, walk=dict(traveler=[(0, 3, 2), (1.5, 3, 2), (5, 1.5, -4.5)]), aim=dict(traveler=[(0, [10, 1, -50])]), wear=SW, does=[beat(1, 52)],
       title="The well's beat", text='Light runs out from the well, cairn by cairn. Walk against it to get there.')
F.room('road', 4, at=ROAD, eye=[(0, 13, 5, 7), (4, 10.4, 4.6, 6.4)], look=[-4, 1.6, -1], fov=62, light=OPEN, walk=dict(traveler=[(0, 8, 0), (5, -3, 0)]), wear=SW, does=[QUIET],
       title='Causeways', text='Broken roads run from well to well. Bring Ender Pearls for the gaps.')
F.room('urn', 4, at=URN, eye=[(0, -4, 2.4, -5), (5, -3.4, 2.1, -4.4)], look=[-1.3, .5, 0], light=OPEN, walk=dict(traveler=[(0, 2, -5), (1.6, -.4, -2.6)]), aim=dict(traveler=[(0, [0, .4, 0])]), wear=SW,
       does=[QUIET, (-1, END + 'kill @e[type=item,x=-644,y=67,z=-2185,distance=..12]'), (-.9, END + 'setblock -644 67 -2185 endoverhaul:first_urn{LootTable:"endoverhaul:pots/wayfarer_first_margin"}'), (2.6, 'traveler', 'swing'),
             (2.75, END + 'setblock -644 67 -2185 minecraft:air destroy'), (2.75, END + 'loot spawn -643.5 67.4 -2184.5 loot endoverhaul:pots/wayfarer_first_margin')],
       title="The First's Urns", text='They left these along the way. Break one for what it holds.')
F.room('life', 4, at=GLADE, eye=[(0, -4.4, 2.2, 5.6), (5, -3.8, 2, 5)], look=[-.3, 1.1, 0], fov=50, light=OPEN, cast=[('s1', SCUTTER, [-1.2, 2.6], 150, FED), ('s2', SCUTTER, [1, 1.6], 120, FED), ('m1', MOTH, [.2, 1.6], 100, None, dict(rise=2)), ('m2', MOTH, [1.4, .8], 60, None, dict(rise=2.6)), ('m3', MOTH, [-1, -.6], 150, None, dict(rise=3)), ('m4', MOTH, [2.4, 2.4], 280, None, dict(rise=1.8))],
       does=[QUIET, *SWEPT, (-.6, 's1', 'begin', dict(goal='ForageGoal')), (1.4, 's2', 'begin', dict(goal='ForageGoal'))], title='Small life', text='Chorus Moths and Scutters live here too.')
F.room('lost', 4.6, at=FLAT, eye=[(0, 2.4, 3, 8.2), (5, 2, 2.8, 7.4)], look=[(0, -.2, 1.3, 0), (2.5, -.2, 1.3, 0), (5, 1.4, 1.3, 0)], fov=58, light=OPEN, cast=[('foe', LOST, [-4, -1], 270, 'attributes:[{id:"minecraft:generic.movement_speed",base:0.08}]')], walk=dict(traveler=[(0, 3, 0), (1.35, 3, 0), (1.75, .8, 1.5), (2.6, 1, 1.4), (3, 1.7, 1), (3.9, 3, .2)]), aim=dict(traveler=[(0, 'foe')]), wear=SW,
       does=[QUIET, *SWEPT, (-1.1, dict(do='setting', name='shriekRadius', value=1)), (-1.1, dict(do='setting', name='firstBlinkDelay', value=9999)), (1, dict(do='setting', name='firstBlinkDelay', value=0)), (3.1, 'traveler', 'attack', 'foe', 'wide'), (4.3, 'traveler', 'attack', 'foe', 'slam')], title='Aberrant Endermen', text='They blink behind you to strike. Step aside and they are dazed.')
F.room('first', 5.4, at=FLAT, eye=[(0, 4.4, 2.9, 7.6), (6, 3.4, 2.6, 6.6)], look=[-.6, 1.6, -.6], fov=56, light=OPEN, cast=[('f1', FIRST, [-2.6, -2.6], 300, 'Role:"mourner"'), ('f2', FIRST, [-3, .6], 280), ('foe', LOST, [1, -1], 90, 'Health:12f,attributes:[{id:"minecraft:generic.movement_speed",base:0.04}]')], walk=dict(traveler=[(0, 0, 40)]),
       preroll=3.4, does=[(-3.35, dict(QUIET[1])), *SWEPT, (-3.3, dict(do='setting', name='aberrantMournTicks', value=75)), (-3.1, 'f1', 'hunt', 'foe'), (-3.1, 'f2', 'hunt', 'foe')], title='The First', text='They mourn an Aberrant Enderman, then hunt it.')
