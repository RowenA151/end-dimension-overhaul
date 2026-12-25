"""Veilwings over the cloud sea: one stoops through a V of Skyrays and eats on the wing, then two fly together and one rolls over the other to take the lead. After the trailer 'sky dragon' of
the book ("skyfish on the wing, and company"), all of it done by the game's own creatures (skylife/SkyDragon). Seed 20261214."""
from studio import Film, LOOKS
from eco_sky import RAYS, AWAY, dragon, habits, OVER
F = Film('hard_veil', at=OVER, music='sky_unchained', light=dict(LOOKS['low'], exposure=.8), gametime=40000)
F.player('traveler', light=7)


def wing(tag, at, yaw, round_, **box):
    return (tag, *dragon(OVER, at, yaw, round_, **box)[1:])


# what a dragon circles lies far ahead (0, -8, 200), so that it flies on that way after its catch and not left or right by chance
PREY = [(*c[:5], dict(high=2.8, wide=3.4)) for c in RAYS([0, 0, 0], [0, 0, 60], OVER, n=9)]
FEW = habits(2, flee=0, ray=.05, gap=1.3)
F.shot('sight', 2.6, ['veil'], 'full', start=30, up=-6, side=-.5, lift=-.2, preroll=2, walk=AWAY, follow=2, cast=[*PREY, wing('veil', [0, 26, -70], 0, [0, -10, 40], wide=10, high=4)], does=FEW + [(-.3, dict(do='call', tag='veil', what='goFeed'))],
       title='Veilwing', text='It has seen something below.')
F.room('stoop', 3.6, eye=[(0, -15, 0, 11), (3.6, -14, 0, 12)], look=[(0, 0, 4.5, -6), (1.2, 0, 3, -2), (3.6, 0, 2, 6)], fov=62, preroll=3.6, walk=AWAY, cast=[*PREY, wing('veil', [0, 15, -44], 0, [0, -8, 200], wide=10, high=4)],
       does=habits(3.6, flee=0, ray=.05, gap=1.3) + [(-3.4, dict(do='setting', name='dragonFeedRange', value=96)), (-2.2, dict(do='call', tag='veil', what='goFeed'))], text='One long stoop,')
F.shot('eat', 3.5, ['veil'], 'full', start=30, up=-2, side=-.55, lift=-.35, preroll=7.6, walk=AWAY, follow=2, cast=[wing('veil', [0, 7, -26], 0, [0, -8, 200], wide=9.5, high=4), ('one', 'endoverhaul:skyray', [0, 0, 0], 0, 'PersistenceRequired:0b')],
       does=habits(7.6, flee=0, ray=.05) + [(-7.3, dict(do='call', tag='veil', what='goFeed'))], text='and it eats on the wing.')
F.shot('pair', 9, ['one', 'two'], 'full', start=150, up=6, preroll=5, walk=AWAY, follow=2, cast=[wing('one', [0, 0, 0], 0, [-40, -10, 0], wide=9, high=4), wing('two', [10, 3, -8], 0, [-40, -10, 0], wide=9, high=4)],
       does=[(-4.9, dict(do='setting', name='dragonPairTicks', value=340)), (-4.5, dict(do='call', tag='two', what='pairUp'))], text='Two may fly together a while. Half way through they change places.')
