from studio import Film
F = Film('pl_duskcap', at=[3550, 80, 2184], music='duskcap_under_the_caps', light='low')
F.player('traveler', light=6)
F.shot('forest', 5, [dict(at=[0, 4, 0], high=11, wide=16)], 'full', start=180, up=12, orbit=12)
