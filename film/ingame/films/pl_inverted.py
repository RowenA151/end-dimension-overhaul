"""The Inverted Shelf, the underside of an island: step off its edge, turn over, walk the ceiling (seed 20261214). The shelf hangs round 2664 12 3095.
Places here are the world's own, by p(). The traveler has no "floor": every height is told, and flip says when the crystals' field has them head-down, where it does in the game too. Feet on a ceiling of height c are at c - 1.8 (the flat one here: 14)."""
from studio import Film, LOOKS
A = [2690, 12, 3100]
LIGHT = dict(LOOKS['low'], fill=.5, exposure=1.2)
F = Film('pl_inverted', at=A, music='inverted_upfall', light=LIGHT)
F.player('traveler', light=9)
del F.actors['traveler']['floor']
F.glider('flyer', light=7)


def p(x, y, z): return [x - A[0], y - A[1], z - A[2]]
def way(*keys): return [(k[0], *p(*k[1:])) for k in keys]
def look(*keys): return [(k[0], p(*k[1:])) for k in keys]


END = 'execute in minecraft:the_end run '
OVER = dict(traveler=[(-2.6, 6)])
PICK = dict(traveler=dict(mainhand='minecraft:iron_pickaxe'))
F.room('shelf', 5, eye=way((0, 2722, -2, 3134), (5, 2716, -2.5, 3130)), look=p(2682, 7, 3094), fov=62, cast=[('puff', 'endoverhaul:puffwisp', p(2711, 1, 3125), 120), ('puff2', 'endoverhaul:puffwisp', p(2703, -1, 3121), 60)],
       title='The Inverted Shelf', text='Ground that hangs under an island.')
F.room('step', 3.3, eye=way((0, 2751, 59.4, 3110), (2.2, 2750.8, 59, 3110.2), (3.3, 2753, 57.6, 3109.6)), look=way((0, 2743.6, 57.8, 3115.6), (2.2, 2745.4, 57, 3115.4), (2.7, 2746.4, 53, 3115.4), (3.3, 2747, 44, 3115.4)), fov=58,
       walk=dict(traveler=way((0, 2742.2, 57, 3115.5), (1.9, 2746.1, 57, 3115.5), (2.2, 2746.9, 56.4, 3115.5), (2.6, 2747.5, 53, 3115.5), (3.2, 2748, 43, 3115.5), (3.6, 2748.2, 34, 3115.5))),
       aim=dict(traveler=look((0, 2757, 57, 3115.5), (1.2, 2751, 50, 3115.5), (3.6, 2751, 30, 3115.5))), light=dict(key=[-60, 32], sun=[1, .7, .52], fill=.36, exposure=1.05), title='Step off the edge', text='Pale crystals hang below it.')
F.room('caught', 5, eye=way((0, 2757.5, 17, 3107.6), (1.2, 2756, 14, 3107.6), (2.2, 2752, 13.6, 3107.8), (3.4, 2746, 19.4, 3109), (5, 2745.4, 19.8, 3109.2)), look=way((0, 2751, 25, 3112.5), (.5, 2751, 21, 3112.5), (1.4, 2749, 13.6, 3112.8), (2.2, 2746.4, 14, 3113), (3.3, 2741.2, 23, 3113), (5, 2741, 23.4, 3113)), fov=50,
       walk=dict(traveler=way((0, 2752.4, 33, 3112.5), (.4, 2752, 26, 3112.6), (.8, 2751.2, 18.4, 3112.7), (1.2, 2750, 13, 3112.8), (1.6, 2748.4, 11, 3113), (2, 2746.6, 11.2, 3113.2), (2.5, 2743.8, 13.4, 3113.4), (2.9, 2741.8, 16.6, 3113.5), (3.2, 2740.4, 23.2, 3113.5), (5, 2740.4, 23.2, 3113.5))),
       aim=dict(traveler=look((0, 2752, 30, 3100), (3, 2743, 19, 3100), (5, 2740, 24.8, 3100))), flip=dict(traveler=[(1.6, 6)]), title='Down turns to up', text='Their field catches you and lifts you to the ceiling.')
F.room('walk', 4.5, preroll=2.6, eye=way((0, 2644.6, 11.4, 3080.4), (4.5, 2644.6, 11.2, 3087.4)), look=way((0, 2646.8, 12.5, 3074), (4.5, 2646.8, 12.5, 3082)), fov=58,
       walk=dict(traveler=way((0, 2646.5, 12.2, 3074.4), (4.5, 2646.5, 12.2, 3083.8))), aim=dict(traveler=look((0, 2646.5, 13.82, 3099))), flip=OVER, title='Walk the ceiling', text='In the field, the ceiling is your ground.')
F.room('rolled', 5, preroll=2.6, eye=way((0, 2646.4, 11.2, 3070), (5, 2645.9, 11, 3080.4)), look=way((0, 2647, 12.3, 3077), (5, 2647, 12, 3090)), fov=66, roll=[[0, 180], [5, 180]],
       walk=dict(traveler=way((0, 2646.5, 12.2, 3074.2), (5, 2646.5, 12.2, 3086))), aim=dict(traveler=look((0, 2646.5, 13.82, 3099))), flip=OVER, title='As you see it', text='Your view turns over with you.')
F.room('mine', 4.5, preroll=2.6, eye=way((0, 2645, 11.6, 3075.4), (4.5, 2645.4, 11.6, 3075.7)), look=p(2649.4, 12.1, 3076.4), fov=60, walk=dict(traveler=way((0, 2649.5, 12.2, 3077.4))), aim=dict(traveler=look((0, 2649.5, 13.82, 3070))), wear=PICK,
       flip=OVER, does=[(-1, END + 'fill 2649 10 3075 2649 13 3075 endoverhaul:upfall_crystal')] + [(t, 'traveler', 'swing') for t in (.4, .8, 1.2, 2, 2.4, 2.8)] + [(1.4, END + 'setblock 2649 10 3075 minecraft:air destroy'), (3, END + 'setblock 2649 11 3075 minecraft:air destroy')], title='Upfall Crystal', text='Mine it for Upfall Shards.')
F.room('wings', 5, eye=way((0, 2721, -11, 3116), (1.5, 2712, -9.6, 3114.6), (3, 2700, -3.6, 3110.6), (5, 2686, 4.8, 3106)), look=way((0, 2714, -9.5, 3109), (1.5, 2705, -6.5, 3107), (3, 2695, -1, 3106), (5, 2681.4, 7.8, 3103)), fov=62,
       fly=dict(flyer=way((0, 2716, -11, 3110.5), (1.5, 2707, -8, 3108.8), (3, 2696, -1.6, 3106.5), (5, 2682, 7.4, 3103))), title='On an Elytra', text='The field pulls you up, and you keep your speed.')
