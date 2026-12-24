"""What the animals of the islands do with each other and by themselves (PR 879): a wild Brewer's day, an Enderman lifts a Scutter, another strokes a Grazer."""
from studio import Film
G = [3362, 60, 2018]
F = Film('meetings', at=G, music='grove_grown_thick', light='low')
E, MAN = 'endoverhaul:', 'minecraft:enderman'
SIDE = dict(key=[70, 26])
END = 'execute in minecraft:the_end run '
BREWER = 'Feral:1b,Loose:1b'
SPROUTS = [(-2.9, END + f'execute positioned {G[0] + x} {G[1] + 1} {G[2] + z} if block ~ ~-1 ~ air run setblock ~ ~-1 ~ endoverhaul:duskcap_sprouts') for x, z in ((2, 0), (1, 1), (2, 2))]
F.shot('picks', 6.5, ['brewer'], 'full', start=120, up=8, push=.08, builds=1, preroll=1.6, follow=2, light=dict(key=[45, 35], fill=.9, exposure=1.35), cast=[('brewer', E + 'end_brewer', [-1, .8], -90, BREWER)],
       does=SPROUTS + [(-.6, dict(do='call', tag='brewer', what='brewsNow'))], title='A Brewer’s day', text='A wild Brewer picks from a plant and leaves it standing.')
F.shot('drinks', 5, ['brewer'], 'full', start=30, up=5, push=.12, light=SIDE, cast=[('brewer', E + 'end_brewer', [0, 0], 180, BREWER + ',BrewState:2,Clumps:1,BrewTicks:0,Potion:"minecraft:swiftness"')],
       does=[(.6, dict(do='call', tag='brewer', what='brewsNow'))], text='It brews one potion, carries it about, and drinks it.')
F.shot('lift', 8.5, [dict(at=[0, 0, 1], high=3.2, wide=3.6)], 'full', start=90, up=6, push=.12, preroll=3, light=SIDE, cast=[('man', MAN, [0, -.8], 0), ('scutter', E + 'scutter', [0, 1.4], 180)],
       does=[(-2.6, 'man', 'meet', dict(at='scutter', name='lift'))], title='Endermen and animals', text='It picks a Scutter up like a block, looks at it, and sets it down.')
F.shot('stroke', 7, [dict(at=[0, 0, 1.4], high=3.4, wide=5)], 'full', start=90, up=6, push=.12, preroll=3, light=SIDE, cast=[('man', MAN, [0, -1.4], 0), ('grazer', E + 'breath_grazer', [0, 2], 90)],
       does=[(-2.7, 'grazer', 'nest'), (-2.6, 'man', 'meet', dict(at='grazer', name='stroke'))], text='And it bends down to a Breath Grazer to stroke its back.')
