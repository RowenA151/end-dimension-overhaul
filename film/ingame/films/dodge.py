"""A Veilwing that hunts you rolls out of the way of arrows (PR 899)."""
from studio import Film  # its breath scorches the ground: not where another film is shot
F = Film('dodge', at=[19, 49, 262], music='sky_unchained', light='low', gametime=40000)
F.player('traveler', light=7)
DRAGON, ARMED = [('veilwing', 'endoverhaul:sky_dragon', [-14, 15, -14], 0, None, dict(wide=13, high=6))], dict(traveler=dict(mainhand='minecraft:crossbow[minecraft:charged_projectiles=[{id:"minecraft:arrow",count:1}]]'))
STAND, HUNT = dict(walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, 'veilwing')])), (-2.6, dict(do='call', tag='veilwing', what='hunt', **{'with': 'traveler'}))
def shots(*at): return [(t, dict(do='arrow', tag='veilwing', **{'with': 'traveler'})) for t in at]


F.shot('shoot', 2.4, ['traveler'], 'full', start=40, up=-4, preroll=3, push=.06, wear=ARMED, cast=DRAGON, does=[HUNT, (1, 'traveler', 'use'), *shots(1.05)], **STAND, title='Veilwing', text='You can shoot at a Veilwing that hunts you.')
F.shot('slip', 5, ['veilwing'], 'full', start=30, up=-14, preroll=3, push=.05, wear=ARMED, cast=DRAGON, does=[HUNT, *shots(.6)], **STAND, text='It sees the arrow come, and rolls out of its way.')
