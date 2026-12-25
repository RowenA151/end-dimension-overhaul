"""A pack of Chime Crawlers rings a player in a Crystal Hollow: some bite while the rest go round, one hums up its burst, and a hard blow breaks the note. After the trailer
'chime-crawler' of the book, all of it done by the game's own creatures (under/ChimeCrawler). Seed 20261214."""
from studio import Film, LOOKS
CHIME = 'endoverhaul:chime_crawler'
F = Film('hard_chimes', at=[3507, 25, 4487], music='cave_small_lights', light=dict(LOOKS['deep'], fill=1, exposure=1.9, lamp=[1.1, .75, .5]))
F.player('traveler', light=8)
SW = dict(traveler=dict(mainhand='minecraft:iron_sword'))


def says(t, **values):
    return [(t, dict(do='setting', name=k, value=v)) for k, v in values.items()]


def hunt(t, *who):
    return [(t, w, 'hunt', dict(at='traveler')) for w in who]


STAYS = 'Health:40f'
PACK = [('a', CHIME, [-4.2, 1], 60), ('b', CHIME, [3.4, 1.8], 200), ('c', CHIME, [3.6, -1.6], 330), ('d', CHIME, [-1.2, -1.6], 120)]
F.room('arrive', 5, eye=[(0, 3.6, 1.1, -6.6), (5, 3.2, 1, -5.8)], look=[(0, .2, .8, 0), (5, .2, .9, 0)], fov=58, cast=PACK, wear=SW,
       does=says(-1.1, noticeRange=13, burstTrigger=0, anticRate=0), walk=dict(traveler=[(0, 1, 5.6), (2, .5, 2.4)]), aim=dict(traveler=[(0, [0, 1.2, -2]), (2.4, 'd')]), title='Chime Crawlers', text='They tend the crystals, until somebody comes.')
F.room('ring', 7, eye=[(0, 3.8, 3.6, 5), (7, 5, 3.3, 3.2)], look=[0, .5, 0], fov=58, cast=PACK, wear=SW, preroll=2.4,
       walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, 'd'), (1.8, 'd'), (2.4, 'b'), (4, 'b'), (4.6, 'a')]),
       does=says(-2.3, noticeRange=0, burstTrigger=0, **{'chime.circleRadius': 4.2}) + hunt(-1.8, 'a', 'b', 'c', 'd'), text='Two bite, the rest go round.')
F.room('note', 7, eye=[(0, 1.7, 1.1, -5.6), (3, 1.4, 1, -5), (6.4, 1.7, 1.1, -5.4)], look=[(0, -.5, .8, 0), (6.4, -.3, .8, 0)], fov=46, wear=SW, preroll=2,
       cast=[('d', CHIME, [-1.7, -.4], -90, STAYS + ',attributes:[{id:"minecraft:generic.movement_speed",base:0d}]'), ('a', CHIME, [-3.6, 3.4], 230, STAYS), ('b', CHIME, [3.6, 3], 130, STAYS)],
       walk=dict(traveler=[(0, 1.2, .3), (2.8, 1.2, .3), (3.3, -.2, 0), (4.4, -.2, 0), (5.2, 1.2, .3)]), aim=dict(traveler=[(0, 'd')]),
       does=says(-1.9, noticeRange=0, burstTrigger=0, burstWindup=80, **{'chime.burstCooldown': 600}) + says(.1, burstTrigger=3.5) + hunt(.1, 'd') + says(.9, burstTrigger=0) + [(3.4, 'traveler', 'attack', 'd', 'right'), (3.5, 'execute in minecraft:the_end run attribute @e[tag=d,limit=1] minecraft:generic.movement_speed base set 0.3')], text='One hums up a burst. A hard blow breaks the note.')
