"""Two Knuckleboness meet under a fallen dragon's ribs: they greet and trade houses, knock as the breath goes by in the marrow, hide from a dragon overhead, and one comes to look at
somebody who keeps low. After the trailer 'knucklebone, in company' of the book, all of it done by the game's own creatures (boneshoals/CrabCompany). Seed 20261214."""
from studio import Film
E = 'endoverhaul:'
X, Y, Z = 3564, -41, 3529
_E = 'execute in minecraft:the_end run '
# a floor without steps, as wide as two need to walk round each other
CLEAR = [_E + f'forceload add {X - 8} {Z - 4} {X + 9} {Z + 8}', _E + f'fill {X - 5} {Y - 1} {Z - 2} {X + 6} {Y - 1} {Z + 6} endoverhaul:void_slate', _E + f'fill {X - 5} {Y} {Z - 2} {X + 6} {Y + 3} {Z + 6} air',
         _E + 'forceload remove all']
F = Film('hard_crabs', at=[X, Y, Z], music='deep_no_floor', light=dict(fill=.55, exposure=1.35, key=[50, 34]), asks=CLEAR, wait=20)
F.player('traveler', light=8)
F.mount('dragon', E + 'cluster_dragon', rider=None)
KEEP = [(-1.1, dict(do='setting', name=k, value=v)) for k, v in dict(meetInterval=0, curiousTicks=5, anticRate=0).items()]


def crab(tag, x, z, yaw, house, stays=False):
    """{stays}: it is too slow to stroll off before what the shot shows."""
    return (tag, E + 'knucklebone', [x, z], yaw, f'House:{house}b' + (',attributes:[{id:"minecraft:generic.movement_speed",base:0d}]' if stays else ''))


TWO = [crab('a', -1.2, 1, -60, 0, True), crab('b', 1.2, 1, 60, 2, True)]
AWAY = dict(traveler=[(0, -14, 8)])
F.room('trade', 12, eye=[(0, .3, 1.4, 5.4), (4, .2, .9, 4), (12, -.5, 1, 3.9)], look=[0, .35, 1], fov=46, walk=AWAY, cast=[crab('a', -2.6, 1, -90, 0), crab('b', 2.6, 1, 90, 2)],
       does=KEEP + [(-.3, {'do': 'call', 'tag': 'a', 'what': 'company.meetToTrade', 'with': 'b'})], title='Knucklebone', text='Two that meet greet, and may trade houses.')
F.room('knock', 5, eye=[(0, -2.4, 1.2, 4.4), (5, -1.9, 1, 4)], look=[.2, .9, .6], fov=54, light=dict(fill=.8, exposure=1.6), walk=AWAY, preroll=3, cast=TWO, does=KEEP + [(-1.2, dict(do='setting', name='drumRange', value=0)), (-1.2, dict(do='breath', tick=125))] + [(1.4, dict(do='call', tag=t, what='company.breathPasses', args=[n])) for t, n in (('a', 5), ('b', 14))],
       text="A light runs through the dragon's marrow, and they knock on their houses.")
F.room('over', 5.5, eye=[(0, -2.2, .3, 4.6), (5, -1.9, .35, 4.3)], look=[(0, .6, 1.9, 0), (2.6, .6, 1.9, 0), (3.6, .1, .8, 1)], fov=66, light=dict(fill=1, exposure=1.7), walk=AWAY, cast=TWO, fly=dict(dragon=[(-1, 50, 17, 14), (0, 34, 13, 3), (1.5, 11, 11, -14), (2.8, -12, 11, -29), (5, -50, 16, -56), (6, -68, 18, -68)]),
       does=KEEP + [(.6, dict(do='summon', type=E + 'sky_dragon', tag='dread', at=[0, 9, 1], air=1, nbt='NoAI:1b,Silent:1b,Invulnerable:1b,active_effects:[{id:"minecraft:invisibility",duration:200,show_particles:0b}]'))], text='A dragon overhead, and they are bones again.')
F.room('visit', 13, eye=[(0, .9, .8, 4.2), (7, .3, .6, 3.4), (13, .2, .55, 3.3)], look=[(0, -.5, .75, 1.4), (5, -.6, .75, 1.4), (9, -.8, .65, 1.4)], fov=50, cast=[crab('a', 1.9, 1.2, 90, 0)], walk=dict(traveler=[(0, -1.7, 1.6)]), aim=dict(traveler=[(0, 'a')]),
       does=KEEP + [(-1, 'traveler', 'crouch', dict(on=True)), (.2, {'do': 'call', 'tag': 'a', 'what': 'company.visit', 'with': 'traveler'})], text='Keep low and still, and one comes to look at you.')
