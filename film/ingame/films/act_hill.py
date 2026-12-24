"""Four people on a hill who talk: voices, mouths and gestures (acting.py), the Overworld under Rethinking Voxels with Better Clouds' clouds, and two ways to move in one picture
(Tuck by Fresh Moves, the others by Fresh Animations). Trailer 1e of film/FRIENDS-SCRIPT.md."""
from studio import Film
_W = 'execute in minecraft:overworld run '
# the trees near them go, and the high grass that would hide their legs
CLEAR = ['gamerule commandModificationBlockLimit 400000', _W + 'forceload add 140 -1920 210 -1856'] + [_W + f'fill 146 112 -1918 200 142 -1862 air replace {b}' for b in ('#minecraft:logs', '#minecraft:leaves', 'minecraft:tall_grass', 'minecraft:bee_nest')] + [_W + 'fill 166 112 -1896 180 122 -1880 air replace minecraft:short_grass', _W + 'forceload remove all']
F = Film('act_hill', at=[172, 117, -1890], music='margin_they_remember', setup=['time set 2800', 'gamerule doFireTick false', 'weather clear'], light=dict(exposure=1), asks=CLEAR)
F.player('corrie', skin='ari-deep.png'); F.player('bett', skin='sunny-deep.png'); F.player('hob', skin='zuri-wide-deep.png', slim=False, scale=1.05); F.player('tuck', skin='kai-deep.png', scale=.8, moves='fm')
OW = dict(dim='minecraft:overworld')
STAND = dict(corrie=[(0, 0, 0)], bett=[(0, 1.6, -.5)], hob=[(0, 2.4, -2.6)], tuck=[(0, -1.6, -2.2)])
AIM = dict(corrie=[(0, [0, 1.6, 12])], bett=[(0, 'corrie')], hob=[(0, 'corrie')], tuck=[(0, [-2, 1.6, 12])])
MAP = dict(corrie=dict(mainhand='minecraft:filled_map'))
F.shot('arrive', 5, ['corrie', 'bett', 'hob', 'tuck'], 'full', start=35, up=2, lift=-.45, pin=1, push=.08, **OW,
       walk=dict(corrie=[(0, 0, -7), (3.4, 0, 0)], bett=[(0, 1.6, -8.6), (4, 1.6, -.5)], hob=[(0, 2.6, -11), (5, 2.4, -2.8)], tuck=[(0, -1.8, -11), (4.6, -1.6, -2.2)]), aim=dict(corrie=[(0, [0, 1.6, 12])], bett=[(0, [1.6, 1.6, 12])], hob=[(0, [2.5, 1.6, 12])], tuck=[(0, [-1.7, 1.6, 12])]),
       wear=MAP, act=dict(corrie=[(3.9, 'peer', dict(side='L')), (3.8, 'mood', 'worried'), (4.2, 'look', [-8, 1, 10])], hob=[(0, 'mood', 'tired')], tuck=[(0, 'mood', 'happy'), (1, 'look', [-10, 3, 8]), (2.6, 'look', 'hob')], bett=[(0, 'mood', 'tired')]),
       title='Which way?', text='Voices, faces, gestures')
F.shot('which', 3.4, ['corrie', 'bett'], 'medium', start=14, up=3, push=.06, **OW, walk=STAND, aim=AIM, wear=MAP, says=dict(bett=[(.25, 'b5_which')], corrie=[(1.7, 'c5_hang')]),
       act=dict(bett=[(.3, 'open'), (.2, 'mood', 'doubt'), (1.6, 'hips'), (0, 'look', 'corrie')], corrie=[(-.5, 'peer', dict(side='L')), (0, 'mood', 'worried'), (.9, 'look', 'bett'), (1.4, 'look', [3, .5, 9]), (1.8, 'stop'), (2.7, 'think'), (2.4, 'mood', 'doubt')]))
F.shot('sold', 5, ['bett', 'corrie'], 'medium', start=-75, up=3, push=.08, **OW, walk=STAND, aim=dict(AIM, corrie=[(0, 'bett')]), wear=dict(bett=dict(mainhand='minecraft:filled_map')), says=dict(bett=[(.3, 'b5_dad')], corrie=[(2.75, 'c5_kept')]),
       act=dict(bett=[(-.5, 'offer', dict(size=1.2)), (.9, 'rant', dict(size=.8)), (2.4, 'hips'), (.1, 'mood', 'angry')], corrie=[(-.5, 'mood', 'caught'), (1, 'recoil', dict(size=.6)), (2.9, 'shrug', dict(size=1.2, quick=.2)), (4.4, 'open')]))
F.shot('ever', 3.5, ['bett'], 'close', start=-20, up=2, push=.1, **OW, walk=STAND, aim=AIM, says=dict(bett=[(.3, 'b5_ever')]), act=dict(bett=[(-.5, 'hips'), (0, 'mood', 'doubt'), (1.6, dict(arm=[-14, 44, 0, 62, 98], torso=[12, 0, 0], head=[-6, 0, 8])), (2.9, 'mood', 'angry')]))
F.shot('caught', 3.2, ['corrie'], 'close', start=25, up=2, push=.07, **OW, walk=STAND, aim=dict(AIM, corrie=[(0, 'bett')]),
       act=dict(corrie=[(-.5, 'mood', 'caught'), (.8, 'look', [-6, 2.4, 3]), (1.5, 'look', 'bett'), (1.55, 'mood', 'grin'), (1.8, 'shrug', dict(size=1.3)), (2.7, 'look', [-3, .2, 3]), (2.7, 'mood', 'sad'), (2.9, 'slump')]))
F.shot('trees', 3.4, ['tuck'], 'full', start=25, up=1, pin=1, push=.06, **OW, walk=dict(STAND, tuck=[(0, -1.6, -2.2)]), aim=dict(AIM, tuck=[(0, [6, 1.6, 12])]), says=dict(tuck=[(.35, 't5_trees')]), does=[(.7, 'tuck', 'jump'), (1.5, 'tuck', 'jump')],
       act=dict(tuck=[(0, 'mood', 'shocked'), (.4, 'point', dict(size=1.1, quick=.18)), (1.3, 'mood', 'happy'), (1.5, 'cheer', dict(quick=.2)), (2.6, 'wound_up', dict(quick=.35))]))
F.shot('no', 2.6, ['bett'], 'medium', start=-15, up=3, push=.14, **OW, walk=dict(STAND, bett=[(0, 1.6, -.5), (1.4, 1.6, -.5), (2.6, 2.6, 1.2)]), aim=dict(AIM, bett=[(0, [6, 1.6, 12])]), says=dict(bett=[(.2, 'b5_no')]),
       act=dict(bett=[(0, 'mood', 'shocked'), (.3, 'stop', dict(quick=.18)), (.9, 'mood', 'furious'), (1.15, 'grab_head', dict(quick=.2, size=1.1)), (1.9, 'fists')]))
F.shot('off', 5, ['corrie', 'hob'], 'full', start=-140, up=-4, lift=-.3, pin=1, push=-.05, **OW,
       walk=dict(tuck=[(0, -3, 0), (3.2, -17, 6)], bett=[(0, 1, .6), (.4, .6, .8), (4.4, -15, 6)], hob=[(0, 2.4, -2.6), (2.6, 2.4, -2.6), (5, -3, 1.5)], corrie=[(0, 0, 0)]), aim=dict(tuck=[(0, [-26, 1.5, 9])], bett=[(0, [-26, 1.6, 9])], hob=[(0, 'corrie'), (2.4, 'corrie'), (2.8, [-20, 1.5, 6])], corrie=[(0, [-14, 1.6, 6])]), wear=MAP,
       act=dict(tuck=[(0, 'cheer')], bett=[(0, 'mood', 'furious'), (.8, 'rant')], hob=[(.4, 'mood', 'tired'), (.9, 'shrug', dict(size=1.2)), (2.2, 'rest'), (.5, 'look', 'corrie')], corrie=[(1.2, 'look', 'hob'), (1.5, 'shrug'), (2.8, 'rest'), (3.2, 'look', [-2, 1.6, -9]), (4, 'slump')]))
