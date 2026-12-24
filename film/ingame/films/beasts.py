"""Test clip for creatures without a player: one up close, one in its land, one low on the ground, one huge."""
from studio import Film
F = Film('beasts', at=[3352, 62, 2028], music='grove_grown_thick', light='low')
F.shot('eyes', 3, ['frog'], 'full', start=25, up=6, push=.2, light=dict(key=[70, 22]), cast=[('frog', 'endoverhaul:tear_frog', [0, 0], 180)])
F.shot('grazer', 4, ['grazer'], 'wide', start=60, side=-1, up=3, push=.12, fill=.4, cast=[('grazer', 'endoverhaul:breath_grazer', [0, 0], 180)], air=['grazer'])
F.shot('crawler', 3, ['crawler'], 'full', start=40, up=4, side=1, light=dict(key=[110, 18]), cast=[('crawler', 'endoverhaul:chorus_crawler', [0, 0], 180, None, dict(wide=2.4))])
F.shot('keeper', 4, ['keeper'], 'full', start=20, up=-3, push=.15, light=dict(key=[125, 30]), cast=[('keeper', 'endoverhaul:threshold_keeper', [0, 2], 180)])
