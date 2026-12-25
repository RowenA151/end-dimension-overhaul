"""Fights for trailer.py in which the traveler answers what comes at them: they raise the shield, give way, are jerked along and strike back. The places and the creatures' cues are those of the dungeons' own films;
and the slingshot, which throws whatever sits in its pouch (seed 20261214)."""
import dg_chain_forge as C, dg_wayfarer as W, hard_chimes as H, trailer_own as T
from studio import Film
F = Film('trailer_fights', at=[3372, 57, 2074], light='low', gametime=40000)
F.player('traveler', light=9)
BOTH = dict(traveler=dict(mainhand='minecraft:iron_sword', offhand='minecraft:shield'))
UP, DOWN = lambda t: (t, 'traveler', 'use', dict(off=1)), lambda t: (t, 'traveler', 'release')
START = lambda t, size=.4: [(t, 'recoil', dict(size=size, quick=.08)), (t + .35, 'rest')]  # what a body does when something hits it or lands before it
kill = lambda at, what: (-1.1, 'execute in minecraft:the_end positioned %d %d %d run kill @e[type=%s,distance=..30]' % (*at, what))

# it pounces at the shield, and gets the sword
F.room('crawler', 5, at=list(W.CORE), eye=[(0, 1.4, 2, 7.2), (5, 1, 1.7, 6.8)], look=[.9, .8, 2.6], fov=62, light=W.IN, cast=[('foe', 'endoverhaul:seam_crawler', [3, 2.6], 90)],
       walk=dict(traveler=[(0, -.6, 2.6), (1.6, -.8, 2.6), (2.3, -1.5, 3), (2.9, -1.4, 3), (3.4, -.4, 2.8), (4, -.5, 2.8), (5, -.7, 2.9)]), aim=dict(traveler=[(0, 'foe')]), wear=BOTH, act=dict(traveler=START(2)),
       does=[kill(W.CORE, 'minecraft:endermite'), kill(W.CORE, 'endoverhaul:seam_crawler'), UP(.6), DOWN(2.8), (3.2, 'traveler', 'attack', 'foe', 'right'), (4, 'traveler', 'attack', 'foe', 'uppercut')])
# the chain takes hold and drags them in; so be it
F.room('lash', 5, at=C.CORE, eye=[(0, .9, 1.7, 8.8), (5, .9, 1.6, 8.2)], look=[(0, .3, .8, 4), (1.8, .8, .8, 4)], fov=60, light=C.IN, cast=[('foe', C.CRAWLER, [3.6, 4], 90, 'LashCooldown:34,' + C.HP)],
       walk=dict(traveler=[(0, -3.4, 4), (1.2, -3.6, 4), (1.6, -.2, 4), (2.2, .9, 4), (2.9, 1.1, 4), (3.5, .4, 3.9), (5, .2, 3.9)]), aim=dict(traveler=[(0, [3.6, .8, 4])]), wear=BOTH, act=dict(traveler=[(1.2, 'wound_up', dict(size=.6, quick=.08)), (1.75, 'rest')]),
       does=[(-1.12, 'traveler', 'ready', C.CORE), (2.1, 'traveler', 'attack', 'foe', 'slam'), (2.9, 'traveler', 'attack', 'foe', 'right'), (3.8, 'traveler', 'attack', 'foe', 'left')])
# in the middle of the ring: round to whichever bites
F.room('ring', 5, at=[3507, 25, 4487], eye=[(0, 3.4, 2.6, 4.6), (5, 4.4, 2.4, 3.2)], look=[0, .7, 0], fov=56, light=H.F.light, cast=[(n, k, at, yaw, H.STAYS) for n, k, at, yaw in H.PACK], wear=BOTH, preroll=2.4,
       walk=dict(traveler=[(0, 0, 0), (.6, .2, .3), (1.4, -.3, .1), (2.4, .3, -.2), (3.4, -.2, .2), (5, 0, 0)]), aim=dict(traveler=[(0, 'd'), (1, 'd'), (1.4, 'b'), (2.4, 'b'), (2.8, 'a'), (3.8, 'a'), (4.2, 'c')]),
       does=H.says(-2.3, noticeRange=0, burstTrigger=0, **{'chime.circleRadius': 3.2}) + H.hunt(-1.8, 'a', 'b', 'c', 'd') + [(.9, 'traveler', 'attack', 'd', 'right'), (2, 'traveler', 'attack', 'b', 'wide'), (3.3, 'traveler', 'attack', 'a', 'spin')])
# away from under the dragon's breath, toward the lens
F.room('sweep', 5, at=[T.X, T.Y, T.Z], eye=T.K((0, -15, 1.3, -10), (5, -16.5, 1.4, -11)), look=T.K((0, -2, 6, 1), (2, -4, 5, 0), (5, -9, 4, -3)), fov=66, light=T.E.OPEN, preroll=2.5, walk=T.walk((0, 1, 1), (.5, 0, .4), (3.4, -11.5, -5.6), (4, -12.6, -6.4), (5, -12.8, -6.6)),
       aim=dict(traveler=[(0, 'dragon'), (.4, 'dragon'), (.7, T.P(-20, 1.4, -11)), (3.6, T.P(-20, 1.4, -11)), (4.2, 'dragon')]), wear=BOTH, **T.fight([4, 24, -34], 'BREATH_SWEEP', -1.5))

# the slingshot throws a fire charge; the Pith Slingshot takes a Scutter in its pouch and bowls somebody over with it
PITH = 'endoverhaul:pith_slingshot'
CLEAR = [(-1.1, 'execute in minecraft:the_end run fill 3364 57 2076 3386 75 2087 minecraft:air')]  # what grew on the spot goes first
F.room('fire', 4, eye=[(0, 1.6, 1.5, 10), (.9, 1.4, 1.5, 9.9), (1.5, -3, 1.7, 9.6), (4, -2.8, 1.6, 9.7)], look=[(0, -.4, 1.2, 7), (.9, -.2, 1.2, 7), (1.5, 3, .9, 6.8), (4, 3.4, .9, 6.8)], fov=58, cast=[('a', 'endoverhaul:seam_crawler', [6, 6.4], 90), ('b', 'endoverhaul:seam_crawler', [7.4, 8.2], 90)],
       walk=dict(traveler=[(0, -.6, 7), (2.6, -.6, 7), (3.4, -1.2, 7.1)]), aim=dict(traveler=[(0, 'a')]), wear=dict(traveler=dict(mainhand='endoverhaul:slingshot', offhand='minecraft:fire_charge')), does=CLEAR + [(.1, 'traveler', 'use'), (1.2, 'traveler', 'release')])
F.room('load', 3.5, eye=[(0, 2.2, 1.3, 9.6), (3.5, 2, 1.2, 9.3)], look=[(0, .1, .6, 7), (1.8, 0, .7, 7), (3.5, -.3, 1, 7.1)], fov=50, cast=[('ball', 'endoverhaul:scutter', [.9, 7], 80, 'NoAI:1b')], wear=dict(traveler=dict(mainhand=PITH)), walk=dict(traveler=[(0, -.6, 7.1)]),
       aim=dict(traveler=[(0, [.9, .3, 7]), (1.7, [.9, .3, 7]), (2.3, [8, 1.6, 10])]), does=CLEAR + [(.7, 'traveler', 'crouch', dict(on=True)), (1.3, 'traveler', 'swing'), (1.35, 'traveler', 'give', 'ball'), (1.9, 'traveler', 'crouch', dict(on=False))])
F.room('loose', 4, eye=[(0, -2.8, 1.9, 9.6), (4, -2.4, 1.7, 9.8)], look=[(0, 2.6, .9, 6.8), (4, 3.4, .8, 6.8)], fov=56, cast=[('foe', 'endoverhaul:seam_crawler', [7.5, 7], 90)], wear=dict(traveler=dict(mainhand=PITH + '[endoverhaul:slung_mob={id:"endoverhaul:scutter"}]')), walk=dict(traveler=[(0, -.6, 7.1)]),
       aim=dict(traveler=[(0, 'foe')]), does=CLEAR + [(-.2, 'foe', 'hunt', 'traveler'), (0, 'traveler', 'use'), (1, 'traveler', 'release')])
