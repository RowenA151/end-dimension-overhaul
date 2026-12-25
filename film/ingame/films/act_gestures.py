"""Every gesture and mood of acting.py, one after another, to look at after a change: draft it with fps=8."""
import acting
from studio import Film, LOOKS
F = Film('act_gestures', flair=1, at=[3388, 59, 2028], light=dict(LOOKS['low'], exposure=.9, key=[40, 30]))
F.player('traveler')
NAMES = [p for p in acting.POSES if p != 'rest']; MOODS = list(acting.MOODS)
for i in range(0, len(NAMES), 6):
    F.shot(f'poses{i // 6}', 9.6, ['traveler'], 'full', start=-25, up=4, walk=dict(traveler=[(0, 0, 0)]), pin=1,
           act=dict(traveler=[(.6 + k * 1.5, p) for k, p in enumerate(NAMES[i:i + 6])]))
for i in range(0, len(MOODS), 6):
    F.shot(f'moods{i // 6}', 9.6, ['traveler'], 'close', start=-15, up=2, walk=dict(traveler=[(0, 0, 0)]), pin=1, act=dict(traveler=[(.6 + k * 1.5, 'mood', p) for k, p in enumerate(MOODS[i:i + 6])]))
F.shot('says', 4, ['traveler'], 'close', start=-20, up=2, walk=dict(traveler=[(0, 0, 0)]), pin=1, says=dict(traveler=[(.3, 'b5_ever')]), act=dict(traveler=[(.4, 'hips'), (.2, 'mood', 'doubt')]))
F.shot('walk', 3, ['traveler'], 'full', start=80, up=3, walk=dict(traveler=[(0, 0, -3), (3, 0, 3)]), act=dict(traveler=[(1.5, 'wave')]))
F.shot('run', 2, ['traveler'], 'full', start=80, up=3, walk=dict(traveler=[(0, 0, -5), (2, 0, 6)]), act=dict(traveler=[(0, 'mood', 'worried')]))
