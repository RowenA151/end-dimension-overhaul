"""Creatures of the deep that keep each other company (PR 885), on open ground: a Tear Frog rides a Knucklebone, a Peeled leads a blind one, a Void Mote goes round a Peeled's head."""
from studio import Film
F = Film('deepfolk', at=[1432, 58, 1438], music='deep_no_floor', light='low')
E = 'endoverhaul:'
SIDE = dict(key=[50, 34], fill=.85, exposure=1.35)
F.shot('ferry', 9, ['crab'], 'full', start=90, up=7, push=.06, preroll=3, follow=3, light=SIDE, cast=[('frog', E + 'tear_frog', [0, -4], 0, 'Brain:{memories:{"minecraft:long_jump_cooling_down":{value:2000}}}'), ('crab', E + 'knucklebone', [0, 1.5], 90, None, dict(high=1.9, wide=1.9))],
       does=[(t, 'frog', 'meet', dict(at='crab', name='ferry')) for t in (-1.8, -.9, 0)], title='Tear Frog and Knucklebone', text='A Tear Frog hops up on a Knucklebone and is carried about.')
F.shot('lead', 9, ['guide', 'blind'], 'full', start=90, pin=1, up=6, push=.06, preroll=2.5, light=SIDE, cast=[('blind', E + 'hushed_peeled', [0, -1.2], 0), ('guide', E + 'peeled', [0, 1.4], 0)],
       does=[(-2, 'blind', 'meet', dict(at='guide', name='lead'))], text='A Peeled that still sees leads a blind one, a few steps at a time.')
F.shot('mote', 7, ['peeled'], 'full', start=25, up=4, push=.12, preroll=4, light=SIDE, cast=[('peeled', E + 'peeled', [0, 0], 180), ('mote', E + 'void_mote', [.8, -.8], 0, None, dict(rise=2.4))],
       does=[(-3.6, 'peeled', 'meet', dict(at='mote', name='reach'))], text='A Void Mote circles its head, and it watches the light.')
