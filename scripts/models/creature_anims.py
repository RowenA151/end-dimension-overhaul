#!/usr/bin/env python3
"""T13a: idle variations and active states for every creature not covered by T10/T11/T12, added to their existing
animation files. Every existing clip is kept as it is (the game still names them); the clips below are (re)written each
run, so this is safe to re-run. Run it after any base model script (lith.py, ingestor.py, tear_cube.py, ...), since
those rewrite their whole animation file (mobgen now keeps clips it did not make, but a renamed base clip would not be).

Usage: python3 scripts/models/creature_anims.py

Idle variations are built *over* the creature's base idle (see animlib.over): they keep its breathing and only add a
look, a stretch, a fidget, so the controller can swap between them with a short blend. The game picks among a
creature's idles on a timer (anim/IdleCycle, config animation.idleSlotTicks).
"""
import math

from animlib import TAU, add, base_of, bump, env, fresh, mul, over, sn, write


def humanoid_look(L, e, yaw=40.0, period=None):
    """A slow look to one side and the other, eased in and out by e."""
    p = period or L
    return lambda t: [0, yaw * math.sin(TAU * t / p) * e(t), 0]


# Threshold Keeper: scripts/models/threshold_keeper_anims.py


# Void Drifter: scripts/models/void_drifter.py


# The First: scripts/models/the_first_anims.py


# Hollow: scripts/models/hollow_anims.py


# Peeled: scripts/models/peeled_anims.py


# Void Mote: scripts/models/void_mote.py


# ------------------------------------------------------------------ End Brewer and Ingestor
# End Brewer: scripts/models/end_brewer_anims.py


# Ingestor: scripts/models/ingestor_anims.py


# ------------------------------------------------------------------ Lith, Seam Crawler
# Lith: scripts/models/lith_anims.py. Seam Crawler: scripts/models/seam_crawler.py


# ------------------------------------------------------------------ Cluster Dragon
# Eyrie Sovereign (cluster_dragon): scripts/models/eyrie_sovereign_anims.py


def main():
    for gen in ():  # every creature now has its own *_anims.py (named above)
        model, clips = gen()
        write(model, clips)


if __name__ == "__main__":
    main()
