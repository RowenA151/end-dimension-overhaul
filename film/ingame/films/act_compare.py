"""One shot under one setting of a shader pack or another: LOOK=voxels-film and LOOK=voxels-high (station.py act_compare:voxels-film act_compare:voxels-high)."""
import os
from studio import Film, LOOKS
LOOK = os.environ.get('LOOK', 'low')
F = Film('act_compare-' + LOOK, flair=1, at=[3392, 59, 2030], light=dict(LOOKS['low'], exposure=.9), pack=LOOK if LOOK.startswith('voxels') else 'endfilm')
F.player('traveler')
LAMP = dict(traveler=dict(mainhand='minecraft:lantern'))
F.shot('compare', 4, ['traveler'], 'full', start=-40, up=7, pin=1, push=.05, wear=LAMP, walk=dict(traveler=[(0, 0, -3), (4, 0, 1)]), act=dict(traveler=[(1.6, 'wave', dict(side='L')), (3, 'rest'), (1, 'mood', 'happy')]))
