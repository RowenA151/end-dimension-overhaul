"""What the End City's own do by themselves (PR 908), at the foot of a tower (seed 20261214, the land of 2026-12-24; stage.py ask "cities 2259 675 12")."""
from studio import Film, LOOKS
A = [3593, 58, -909]  # before the tower's east wall, whose two windows are at x 3590, y 59 and 60, z -911 and -908
F = Film('cityfolk', at=A, music='domain_what_sleeps', light=dict(LOOKS['low'], key=[60, 30], fill=.7, exposure=.95), gametime=40000)
F.player('traveler', light=8)
E = 'endoverhaul:'
F.shot('press', 5.5, ['keeper'], 'full', start=300, up=6, push=.1, preroll=4.2, cast=[('keeper', E + 'custodian', [-.1, -.5], 90, 'attributes:[{id:"minecraft:generic.movement_speed",base:0}]')],
       does=[(t, dict(do='call', tag='keeper', what='stopAt', args=['idle_tend', [3590, 60, -910]])) for t in (-3, -2, -1, 0, 1)],
       title='In the old city', text='The Custodian makes its round and presses the stones of its walls.')
WASTE = [1432, 58, 1438]  # open ground: near a city's walls the Stilled goes off to mend them. It is there 10 s before it tries for the first time, and must not pick up a block to mend with before that
F.shot('blink', 6.5, [dict(at=[0, 0, .3], high=3, wide=4.6)], 'full', at=WASTE, start=330, pin=1, up=5, push=.06, preroll=10.6, cast=[('stilled', E + 'stilled', [0, 0], 0, 'Domain:1L,attributes:[{id:"minecraft:generic.movement_speed",base:0}]'), ('man', 'minecraft:enderman', [2, .5], 60, 'attributes:[{id:"minecraft:generic.movement_speed",base:0}]')],
       does=[*[(-10.5, dict(do='setting', name=f'stilled.{k}', value=v)) for k, v in dict(restTicksMax=9000, restTicksMin=8000, homeRadius=2, homeHeight=1).items()], (1, dict(do='blink', tag='man', pos=[WASTE[0] - 1.5, WASTE[1] + 1, WASTE[2] + .6]))], text='An Enderman blinks. The Stilled, in its chains, tries it too, and stays.')
# it peeks by itself at whoever looks away within 18 blocks, no sooner than 5 s after it appeared (and it stirs first at whoever walks up): about half a second into the picture; the look round at 3.5 s catches it
F.shot('peek', 6, ['ward'], 'full', at=WASTE, start=30, up=6, push=.06, preroll=7.2, cast=[('ward', E + 'shellward', [0, 0], 180)], walk=dict(traveler=[(0, .4, -6.3)]),
       aim=dict(traveler=[(0, [.4, 1.6, -12]), (3, [.4, 1.6, -12]), (3.5, [0, .8, 0])]), text='Turn your back on a Shellward, and it peeks. Look round, and the lid drops.')
