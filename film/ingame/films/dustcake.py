"""The Dust Cake over a small farm: it wears away from below, and what stands under it grows. In play it is half a minute a layer; here two seconds."""
from studio import Film
F = Film('dustcake', at=[3349, 62, 2032], music='grove_grown_thick', light='pale')
F.player('traveler')
AT = 'execute at @e[tag=spot,limit=1] run '
FARM = [(-1.05, dict(do='setting', name='dustCakeLayerTicks', value=40)), (-.95, AT + 'fill ~-3 ~-1 ~-3 ~3 ~-1 ~3 farmland[moisture=7]'), (-.95, AT + 'fill ~-3 ~ ~-3 ~3 ~7 ~3 air'), (-.9, AT + 'setblock ~ ~-1 ~ water'), (-.9, AT + 'fill ~-3 ~7 ~-3 ~3 ~7 ~3 light'),
        (-.9, AT + 'fill ~-2 ~4 ~ ~2 ~4 ~ endoverhaul:chorus_planks'), (-.9, AT + 'fill ~-2 ~ ~ ~-2 ~3 ~ chain'), (-.9, AT + 'fill ~2 ~ ~ ~2 ~3 ~ chain'),
        (-.7, AT + 'fill ~-3 ~ ~-3 ~3 ~ ~-1 wheat'), (-.7, AT + 'fill ~-3 ~ ~1 ~3 ~ ~3 wheat'), (-.6, AT + 'setblock ~ ~3 ~ endoverhaul:dust_cake')]
SPOT = ('spot', 'minecraft:marker', [0, 0], 0)
F.shot('farm', 14, builds=1, see=[dict(at=[0, .6, 0], high=6, wide=8)], size='full', start=25, up=12, orbit=22, push=.1, cast=[SPOT], does=FARM,
       title='Dust Cake', text='Nine Moth Dust. Hung over a farm, it sheds a layer now and then.')
F.shot('near', 6, builds=1, see=[dict(at=[0, 1.2, 0], high=4, wide=4.5)], size='full', start=5, up=-4, push=.15, cast=[SPOT], does=FARM, text='It wears away from below, and up to three plants grow with each layer.')
