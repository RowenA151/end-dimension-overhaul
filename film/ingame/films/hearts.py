"""The Brood Hearts of the sky: a Veilwing's nest and the Elder Wyrm's perch. The nests are laid first: stage.py ask "nest veilwing" and "nest elder" (they tell the places used here)."""
from studio import Film, LOOKS
F = Film('hearts', at=[-856, 363, -649], music='grove_grown_thick', light=dict(LOOKS['low'], exposure=.78))
F.player('traveler')
SIDE = dict(key=[70, 28])
PERCH = [4088, 396, 3492]
F.shot('nest', 6, [dict(at=[0, 0, 0], high=9, wide=17)], 'full', start=40, up=22, orbit=18, push=.12, title='The Veilwing’s nest', text='One island in a wide stretch of sky. A Brood Heart beats in it.')
F.shot('beat', 5, [dict(at=[4, 2.6, 0], high=1.8, wide=2)], 'full', start=80, up=16, orbit=10, push=.15, light=SIDE, text='Bright and calm: its dragon lives.')
F.shot('home', 9, [dict(at=[0, 1.5, 0], high=9, wide=14)], 'full', start=30, up=14, orbit=8, light=SIDE, cast=[('wing', 'endoverhaul:sky_dragon', [-14, -12], -50, None, dict(rise=14))],
       does=[(-.9, dict(do='land', at='wing', nest=[-856, 363, -649]))], text='It comes home here to sleep.')
# breaks the real Heart, whose home is then gone for good: film this one last, by itself, and again only in a fresh world
F.shot('break', 5, [dict(at=[4, 2.6, 0], high=2, wide=2), 'traveler'], 'full', start=100, up=10, builds=1, light=SIDE, walk=dict(traveler=[(0, 2.2, 0)]), aim=dict(traveler=[(0, [4, 2.6, 0])]), wear=dict(traveler=dict(mainhand='minecraft:diamond_pickaxe')),
       does=[(.4 + i * .3, 'traveler', 'swing') for i in range(6)] + [(2.2, 'execute in minecraft:the_end run setblock -852 366 -649 air destroy')], text='Break it, and no Veilwing comes back. If one lives, it hunts you.')
F.shot('perch', 6, [dict(at=[0, 1, 0], high=8, wide=13)], 'full', at=PERCH, start=30, up=20, orbit=18, push=.12, title='The Elder Perch', text='The Elder Wyrm of the sky lies on its own Heart.')
F.shot('elder', 6, [dict(at=[-.5, .3, .5], high=3, wide=6)], 'full', at=PERCH, start=30, up=12, orbit=8, light=SIDE, cast=[('old', 'endoverhaul:elder_wyrm', [1, -1], 140, 'Sitting:1b')], text='Kill it, and the Heart beats faster until the next one comes, in twenty days.')
