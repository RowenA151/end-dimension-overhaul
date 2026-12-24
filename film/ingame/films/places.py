"""Test clip for places: one slow look at each, no player; stage.py find gave the coordinates (seed 20261214)."""
from studio import Film, LOOKS
F = Film('places', at=[3352, 62, 2028], light='low', bed='ambient/domain/loop')
LAND = [dict(at=[0, 4, 0], high=11, wide=16)]
F.shot('duskcap', 6, LAND, 'full', at=[3550, 80, 2184], start=180, up=12, orbit=24, push=.1)
F.shot('fen', 6, LAND, 'full', at=[3118, 58, 2324], start=0, up=12, orbit=24, push=.1)
F.shot('lantern', 6, [dict(at=[0, 2, 0], high=5, wide=7)], 'full', at=[3341, 25, 2011], start=0, up=6, orbit=20, light=dict(LOOKS['deep'], key=[125, 60]))
F.shot('spire', 6, [dict(at=[0, 12, 0], high=34, wide=30)], 'full', at=[4000, 60, 3616], start=30, up=14, orbit=20, push=.12)
F.shot('well', 6, [dict(at=[0, 3, 0], high=9, wide=14)], 'full', at=[-704, 65, -2240], start=0, up=14, orbit=24)
