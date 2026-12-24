"""Creatures on exact marks and cues: a Shardmole knocks at a chest that is a Shellward. Both are puppets: every step, clip, eye and jaw is told by the shot, nothing is left to luck."""
from studio import Film, LOOKS
F = Film('act_cues', flair=1, at=[3392, 59, 2030], music='cave_small_lights', light=dict(LOOKS['low'], key=[48, 34], fill=.3, exposure=.75))
F.puppet('mole', 'endoverhaul:shardmole', scale=.85); F.puppet('chest', 'endoverhaul:shellward')
V = lambda a, b, look, dur, to=None: dict(eye=[(0, *a), (dur, *b)], look=[(0, *look)] + ([(dur, *to)] if to else []))  # a camera that glides from a to b
ON = dict(mole=[(0, 0, 0)], chest=[(0, 0, 2)])
AT = dict(mole=[(0, 'chest')], chest=[(0, 'mole')])
b = lambda **k: dict(bones=k)
SHUT = dict(chest=[(-1, 'hold', 'dormant')])
F.shot('up', 4, ['mole'], 'full', **V([1.9, .9, 1.4], [1.5, .9, 2.1], [0, .45, -3], 4, [0, .5, -.4]), walk=dict(mole=[(0, 0, -3), (2.2, 0, -3), (3.6, 0, -.6)], chest=[(0, 0, 2)]), aim=dict(mole=[(0, [0, .5, 8])], chest=[(0, [0, 1, 20])]),
       facts=dict(SHUT, mole=[(-1, 'hold', 'burrowed'), (.4, 'hold', 'dig_out'), (1.5, 'hold', 'idle_sniff'), (2.2, 'hold', 'run'), (3.6, 'hold', 'idle')]), title='Is anyone in?', text='Creatures on exact cues')
F.shot('knock', 4.2, ['mole', 'chest'], 'full', **V([3.2, 1, 1.2], [2.7, .9, 1.2], [0, .5, 1.1], 4.2), walk=ON | dict(mole=[(0, 0, -.6), (.6, 0, .62)]), aim=AT, facts=dict(SHUT, mole=[(-1, 'hold', 'walk'), (.6, 'hold', 'idle')]),
       act=dict(mole=[(1.3, b(body=[18, 0, 0], head=[-10, 0, 0])), (1.45, b(body=[-4, 0, 0], head=[-34, 0, 0]), dict(quick=.1)), (1.6, b(body=[-4, 0, 0], head=[24, 0, 0]), dict(quick=.06)), (1.85, b(head=[-34, 0, 0]), dict(quick=.1)), (2, b(head=[24, 0, 0]), dict(quick=.06)),
                      (2.25, b(head=[-34, 0, 0]), dict(quick=.1)), (2.4, b(head=[24, 0, 0]), dict(quick=.06)), (3, b(head=[-6, 0, 24], ear_r=[0, 0, 24], ear_l=[0, 0, 24]))],
                chest=[(1.62, b(body=[-5, 0, 0]), dict(quick=.05)), (1.74, b()), (2.02, b(body=[-5, 0, 0]), dict(quick=.05)), (2.14, b()), (2.42, b(body=[-5, 0, 0]), dict(quick=.05)), (2.54, b())]))
F.shot('peek', 3.4, ['chest'], 'medium', **V([1, 1.3, -.6], [.7, 1.25, -.2], [0, .9, 2], 3.4), walk=ON | dict(mole=[(0, 0, .5)]), aim=AT, facts=dict(mole=[(-1, 'hold', 'idle')], chest=[(-1, 'hold', 'dormant'), (.5, 'hold', 'dormant_peek')]),
       act=dict(chest=[(.8, b(lid=[-24, 0, 0]), dict(quick=.5)), (2.9, b(), dict(quick=.12))]))
F.shot('innocent', 3.2, ['mole'], 'medium', **V([1.35, .75, 1.5], [1.15, .7, 1.4], [0, .5, .8], 3.2), walk=ON | dict(mole=[(0, 0, .5)]), aim=AT, facts=dict(SHUT, mole=[(-1, 'hold', 'idle')]),
       act=dict(mole=[(.4, b(ear_l=[0, 0, 40], ear_r=[0, 0, -40]), dict(quick=.1)), (.9, b(head=[-14, 62, 0]), dict(quick=.14)), (1.6, b(head=[-24, 62, 0], jaw=[24, 0, 0])), (2, b(head=[-14, -58, 0]), dict(quick=.2)), (2.7, b(head=[6, 0, 0], jaw=[0, 0, 0]))]))
F.shot('again', 3, ['mole', 'chest'], 'full', **V([2.1, 1, -.1], [1.7, .85, .1], [0, .5, 1.2], 3), walk=ON | dict(mole=[(0, 0, .5), (1, 0, .5), (1.5, 0, .75)]), aim=AT, facts=dict(SHUT, mole=[(-1, 'hold', 'idle')]),
       act=dict(mole=[(1.2, b(head=[-40, 0, 0], body=[-14, 0, 0])), (1.5, b(head=[30, 0, 0], body=[10, 0, 0]), dict(quick=.06)), (2, b(head=[0, 0, -26], ear_r=[0, 0, -20], ear_l=[0, 0, -20]))], chest=[(1.52, b(body=[-10, 0, 0]), dict(quick=.05)), (1.7, b())]))
F.shot('boo', 3.4, ['chest', 'mole'], 'full', **V([2.6, .9, -2.2], [2.3, .8, -2.1], [-.1, .75, .4], 3.4), walk=ON | dict(mole=[(0, 0, .75), (.75, 0, .75), (1.15, 0, -.7)]), aim=AT, does=[], facts=dict(chest=[(-1, 'hold', 'dormant'), (.5, 'hold', 'open'), (1.4, 'hold', 'open_idle')], mole=[(-1, 'hold', 'idle'), (.7, 'hold', 'stagger'), (1.05, 'hold', 'idle')]),
       act=dict(chest=[(.7, b(jaw=[34, 0, 0], brow=[0, 0, 0, 0, -1, 0], lid=[-20, 0, 0], tendril_l=[-30, 0, 30], tendril_r=[-30, 0, -30]), dict(quick=.12)), (2.4, b(jaw=[8, 0, 0]))], mole=[(.75, b(ear_l=[0, 0, 60], ear_r=[0, 0, -60], jaw=[40, 0, 0], body=[-24, 0, 0]), dict(quick=.1)), (2, b(jaw=[12, 0, 0], ear_l=[0, 0, 50], ear_r=[0, 0, -50]))]))
F.shot('flight', 3.2, ['mole'], 'full', **V([2, .9, -4.6], [1.8, .9, -5.6], [0, .5, -1.4], 1.7, [0, .3, -8]), walk=dict(chest=[(0, 0, 2)], mole=[(0, 0, -.7), (.3, 0, -.7), (1.7, 0, -8)]), aim=dict(chest=[(0, 'mole')], mole=[(0, [0, .5, -20])]), facts=dict(chest=[(-1, 'hold', 'run')], mole=[(-1, 'hold', 'idle'), (.3, 'hold', 'run'), (1.7, 'hold', 'dig_in'), (3, 'hold', 'burrowed')]),
       act=dict(mole=[(0, b(jaw=[34, 0, 0], ear_l=[0, 0, 50], ear_r=[0, 0, -50])), (1.6, b())]))
F.shot('smile', 3.6, ['chest'], 'medium', **V([.6, 1.2, -.9], [.4, 1.15, -.4], [0, 1, 2], 3.6), walk=dict(chest=[(0, 0, 2)], mole=[(0, 0, -30)]), aim=dict(chest=[(0, [0, .6, -10])]), facts=dict(chest=[(-1, 'hold', 'open_idle'), (2.4, 'hold', 'close'), (3, 'hold', 'dormant')], mole=[(-1, 'hold', 'burrowed')]),
       act=dict(chest=[(.3, b(jaw=[6, 0, 0])), (.9, b(jaw=[20, 0, 0], brow=[0, 0, 12])), (1.1, b(jaw=[4, 0, 0], brow=[0, 0, 12]), dict(quick=.1)), (1.3, b(jaw=[20, 0, 0], brow=[0, 0, 12]), dict(quick=.1)), (1.5, b(jaw=[4, 0, 0], brow=[0, 0, 12]), dict(quick=.1)), (2.2, b())]))
