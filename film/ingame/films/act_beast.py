"""Overblown acting in the End: a proud traveler, a hill that breathes, and the run for it. Every move is written (acting.py); the dragon is a puppet."""
from studio import Film, LOOKS
F = Film('act_beast', flair=1, at=[3392, 59, 2030], music='domain_what_sleeps', light=dict(LOOKS['low'], key=[45, 26], fill=.5, exposure=.95))
F.player('traveler'); F.puppet('dragon', 'endoverhaul:cluster_dragon', 'NoAI:1b')
V = lambda a, b, look, dur, **k: dict(eye=[(0, *a), (dur, *b)], look=[(0, *look)], **k)  # a camera that glides from a to b
AWAY = [0, 1.6, 12]
DRAGON = [(0, 0, 2.6, -9)]  # the dragon counts its height from its chest
LOOKS_AT = dict(dragon=[(0, 'traveler')])
FLAIL = dict(arm=[150, 30, 0, 0, 40], torso=[-10, 0, 0], head=[-10, 0, 0], shake=dict(armR=[(0, 30, 5.1), (1, 22, 4.3)], armL=[(0, 30, 4.7), (1, 22, 5.3)], head=[(1, 10, 4)]))
MILL = dict(arm=[90, 40, 0, 0, 10], torso=[-26, 0, 0], hips=[0, -1.5, 3], head=[14, 0, 0], shake=dict(armR=[(0, 70, 2.2)], armL=[(0, 70, 2.5)], torso=[(0, 12, 1.6), (2, 8, 1.9)]))
F.shot('proud', 3.6, ['traveler'], 'full', start=25, up=4, push=.08, walk=dict(traveler=[(0, 0, -5), (3.6, 0, 0)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), facts=dict(dragon=[(-1, 'hold', 'rest_curled')]),
       act=dict(traveler=[(0, 'mood', 'smug'), (.3, 'proud', dict(size=1.2)), (1.6, 'wave', dict(size=.7)), (2.8, 'proud', dict(size=1.2))]), title='A quiet walk', text='Every gesture written by hand')
F.shot('huh', 3.4, ['traveler'], 'medium', start=-20, up=3, push=.1, walk=dict(traveler=[(0, 0, 0)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, AWAY)], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'rest_curled'), (1.4, 'hold', 'wake_up')]),
       act=dict(traveler=[(-.5, 'proud'), (0, 'mood', 'smug'), (.7, 'mood', 'doubt'), (.9, 'listen', dict(size=1.1)), (1.9, 'look', 'dragon'), (2.5, 'look', AWAY), (2.6, 'mood', 'happy'), (2.8, 'shrug', dict(size=1.2))]))
F.shot('double', 2.6, ['traveler'], 'full', **V([.3, 1.7, 2.3], [.25, 1.72, 1.7], [0, 1.72, 0], 2.6), walk=dict(traveler=[(0, 0, 0)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, AWAY)], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'alert')]),
       act=dict(traveler=[(0, 'mood', 'happy'), (.8, 'mood', 'calm', dict(quick=.4)), (1.25, 'mood', 'shocked', dict(quick=.08)), (1.25, dict(stretch=[1.16], shoulders=[2, 0, 0], arm=[10, 26, 0, 0, 60]), dict(quick=.12)), (1.9, 'look', 'dragon')]))
F.shot('beast', 3.2, ['traveler', 'dragon'], 'full', **V([2.2, 1.4, 5], [1.9, 1.2, 4], [.3, 2.9, -5], 3.2), walk=dict(traveler=[(0, 0, 0), (.6, 0, 0), (.9, 0, 1.2)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, 'dragon')], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'warn'), (.7, 'hold', 'perch_roar')]),
       act=dict(traveler=[(.75, 'recoil', dict(size=1.5, quick=.15)), (0, 'mood', 'shocked')]), sound=[(.8, 'endoverhaul:sounds/entity/cluster_dragon/roar1.ogg', 1)])
F.shot('nice', 3.6, ['traveler'], 'medium', start=-15, up=1, push=.06, walk=dict(traveler=[(0, 0, .8), (1, 0, .8), (3.6, 0, 2.6)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, 'dragon')], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'warn')]),
       says=dict(traveler=[(.9, 'Nice big fella. Lovely wings.')]),
       act=dict(traveler=[(0, 'mood', 'shocked'), (.7, 'mood', 'caught'), (.8, 'stop', dict(size=.9)), (2, 'wave', dict(size=.8)), (2.9, 'stop')]))
F.shot('sniff', 2.4, ['dragon'], 'full', **V([2.8, 1.5, 2.4], [2.3, 1.4, 1.6], [0, 1.3, -3.4], 2.4), walk=dict(traveler=[(0, 0, 2.6)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, 'dragon')], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'sniff')]))
F.shot('flee', 3.2, ['traveler'], 'full', eye=[(0, 1.1, 1.5, .6), (.4, 1.1, 1.5, .8), (3.2, 1.5, 2, 15.5)], look=[(0, 0, 1.7, -4), (.4, 0, 1.7, -4), (3.2, 0, 1.5, 10.5)], walk=dict(traveler=[(0, 0, -4), (.35, 0, -4), (3.2, 0, 11)], dragon=[(0, 0, 2.6, -14), (.6, 0, 2.6, -14), (3.2, 0, 2.6, -3)]), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, 'dragon'), (.3, 'dragon'), (.5, [0, 1.6, 30])], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'perch_roar'), (.8, 'hold', 'walk')]),
       act=dict(traveler=[(0, 'wound_up', dict(size=1.2)), (.5, FLAIL, dict(quick=.2)), (0, 'mood', 'shocked')]))
F.shot('brink', 3, ['traveler'], 'full', start=50, up=3, push=.08, walk=dict(traveler=[(0, 0, -3), (.7, 0, 0), (1.1, 0, .5)], dragon=[(0, 0, 2.6, -60)]), aim=dict(traveler=[(0, [0, 1.6, 20])]),
       act=dict(traveler=[(0, FLAIL), (.75, MILL, dict(quick=.15)), (0, 'mood', 'shocked'), (2.2, dict(arm=[60, 40, 0, 0, 40], hips=[0, -2, 0]), dict(quick=.4)), (2.6, 'slump')]))
F.shot('sweat', 4, ['traveler'], 'medium', start=-10, up=1, push=.08, walk=dict(traveler=[(0, 0, .5)], dragon=DRAGON), off=dict(dragon=[(-3, 9)]), aim=dict(traveler=[(0, AWAY)], **LOOKS_AT), facts=dict(dragon=[(-1, 'hold', 'rest_watch')]),
       act=dict(traveler=[(0, 'slump'), (0, 'mood', 'tired'), (.9, 'mood', 'smug'), (1, 'proud', dict(size=1.2)), (1.9, 'look', 'dragon'), (2.1, 'mood', 'shocked', dict(quick=.08)), (2.1, dict(stretch=[1.16], shoulders=[2, 0, 0], arm=[10, 26, 0, 0, 60]), dict(quick=.12)), (2.7, 'look', AWAY), (2.9, 'mood', 'shut'), (3, 'facepalm')]))
