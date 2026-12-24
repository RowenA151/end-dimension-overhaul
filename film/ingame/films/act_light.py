"""Light that acts: a lamp that goes along with the traveler, goes out in a gust and wakes again blue, then a dawn and a storm, each within one shot."""
from studio import Film, LOOKS
F = Film('act_light', flair=1, at=[3392, 59, 2030], music='alone_the_long_dark', light=dict(LOOKS['low'], exposure=.9))
F.player('traveler'); F.puppet('mole', 'endoverhaul:shardmole', scale=1.2)
LAMP = dict(traveler=dict(mainhand='minecraft:lantern'))
DARK = dict(key=[150, 20], sun=[.1, .16, .3], sky=[.02, .03, .06], ground=[.01, .01, .02], fill=.2, exposure=.9, horizon=[.008, .035, .05], zenith=[.004, .008, .02])
FLAME = dict(of='traveler', at=[-.15, 1.5, 1.6], color=[3, 1.6, .62], reach=9, flicker=.25)
HOLD = dict(armR=[52, 8, 0, 0, 40])
F.shot('lamp', 6, ['traveler'], 'full', start=-35, up=5, push=.1, wear=LAMP, light=dict(DARK, lamps=[FLAME]), walk=dict(traveler=[(0, 0, -5), (6, 0, 2)]),
       act=dict(traveler=[(0, HOLD), (0, 'mood', 'worried'), (1.2, 'look', [-7, 2, 2]), (2.4, 'look', [6, 1.4, 3]), (3.6, 'look')]), title='Light that acts', text='A lamp that goes along')
SOUL = dict(of='traveler', at=[-.15, 1.5, 1.6], color=[.5, 1.7, 2.9], reach=9, flicker=.15)
F.shot('gust', 6, ['traveler'], 'medium', start=-20, up=2, push=.14, wear=LAMP, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [0, 1.6, 9])]),
       light=dict(DARK, lamps=[FLAME, SOUL], over=[(0, dict(lamp0=1, lamp1=0)), (1.4, dict(lamp0=1)), (1.5, dict(lamp0=.3)), (1.62, dict(lamp0=.9)), (1.75, dict(lamp0=0)), (2.9, dict(lamp1=0)), (3, dict(lamp1=1.4)), (3.2, dict(lamp1=.7)), (4, dict(lamp1=1))]),
       does=[(1.75, dict(do='hold', by='traveler', slot='mainhand', item='minecraft:chain')), (2.9, dict(do='hold', by='traveler', slot='mainhand', item='minecraft:soul_lantern'))],
       act=dict(traveler=[(0, HOLD), (0, 'mood', 'worried'), (1.5, dict(HOLD, torso=[10, 20, 8], armL=[70, 0, 20, 0, 80])), (1.8, 'mood', 'shocked'), (2.3, 'look', [-6, 1.5, 4]), (2.9, 'look', [-.4, .9, .8]), (3.6, 'mood', 'happy', dict(quick=.5)), (2.4, HOLD), (4.6, 'look')]))
BLUE = dict(of='mole', at=[0, 1, 0], color=[.4, 1.6, 2.8], reach=8, flicker=.05)
F.shot('two', 6, ['traveler', 'mole'], 'full', start=70, up=6, push=.12, wear=LAMP, light=dict(DARK, lamps=[FLAME, BLUE]), walk=dict(traveler=[(0, 0, -2.6), (3, 0, -.6)], mole=[(0, 0, 3.4), (3.2, 0, .9)]), aim=dict(traveler=[(0, 'mole')], mole=[(0, 'traveler')]),
       facts=dict(mole=[(-1, 'hold', 'walk'), (3.2, 'hold', 'idle_sniff')]),
       act=dict(traveler=[(0, HOLD), (0, 'mood', 'doubt'), (3, dict(HOLD, torso=[24, 0, 0], hips=[0, -3, -1], armL=[60, 6, 0, 0, 20])), (3.4, 'mood', 'happy')], mole=[(4.2, dict(bones=dict(head=[-26, 0, 14]))), (5.2, dict(bones=dict(head=[-10, 0, -14])))]))
F.shot('dawn', 6, ['traveler'], 'full', start=20, up=2, push=-.1, walk=dict(traveler=[(0, 0, 1.6)]), aim=dict(traveler=[(0, [0, 1.6, 12])]),
       light=dict(DARK, over=[(0, dict(key=[140, 4], sun=[.12, .16, .3], sky=[.02, .03, .06], fill=.12, exposure=.9, horizon=[.008, .035, .05])), (1, dict(key=[130, 5], sun=[.5, .22, .14], sky=[.04, .04, .08], fill=.15, exposure=.9, horizon=[.14, .06, .05])), (5, dict(key=[50, 30], sun=[1.6, 1.15, .8], sky=[.13, .15, .24], fill=.45, exposure=.9, horizon=[.12, .19, .2]))]),
       act=dict(traveler=[(0, 'slump'), (0, 'mood', 'tired'), (1.8, 'rest'), (1.9, 'peer', dict(quick=.5)), (3.2, 'mood', 'happy'), (4, 'cheer', dict(quick=.4))]))
FLASH = lambda t: [(t - .02, dict(exposure=.9, sun=[.1, .16, .3])), (t + .02, dict(exposure=1.25, sun=[2, 2.2, 3])), (t + .1, dict(exposure=.95, sun=[.5, .6, .9])), (t + .15, dict(exposure=1.15, sun=[1.6, 1.8, 2.6])), (t + .5, dict(exposure=.9, sun=[.1, .16, .3]))]
F.shot('storm', 4, ['traveler'], 'medium', start=-30, up=-1, push=.08, walk=dict(traveler=[(0, 0, 0)]), aim=dict(traveler=[(0, [0, 1.6, 12])]), light=dict(DARK, key=[60, 40], fill=.3, over=FLASH(.9) + FLASH(2.6)),
       act=dict(traveler=[(0, 'mood', 'worried'), (.2, 'look', [3, 6, 8]), (1.05, 'recoil', dict(quick=.12)), (1, 'mood', 'shocked'), (2.8, 'cower', dict(quick=.18))]))
