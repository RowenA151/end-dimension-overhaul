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


# ------------------------------------------------------------------ Lith
def lith():
    m = "lith"
    drift = base_of(m, "drift")
    tendrils = {1: 6, 2: 7, 3: 5, 4: 6, 5: 4}
    clips = {}
    L = 10.0
    # Roll: a long slow list to one side and back, as if a current turned it.
    e = env(L, 0.25, 0.25)
    clips["drift_roll"] = over(drift, L, {
        "root": {"rotation": add(lambda t: [4 * math.sin(TAU * t / L) * e(t), 0, 7 * math.sin(TAU * t / L) * e(t)])}})
    # Stir: its loose chunks shift and settle, the seams flexing.
    e = env(L, 0.2, 0.3)
    mods = {"seams": {"scale": mul(lambda t: [1 + 0.03 * e(t) * sn(2.5, t)] * 3)}}
    for k in range(1, 7):
        mods["chunk_%d" % k] = {"position": add(lambda t, k=k: [0, 1.2 * e(t) * max(0.0, sn(5.0, t, k * 1.1)), 0]),
                                "rotation": add(lambda t, k=k: [3 * e(t) * sn(5.0, t, k), 0, 3 * e(t) * sn(5.0, t, k + 1)])}
    clips["drift_stir"] = over(drift, L, mods)
    # Tendrils: its trailing kelp sweeps out and curls, one strand after another.
    e = env(L, 0.2, 0.3)
    mods = {}
    for s, n in tendrils.items():
        for j in range(1, n + 1):
            mods["tendril_%d_%d" % (s, j)] = {"rotation": add(lambda t, s=s, j=j: [10 * e(t) * sn(L / 2, t, -s - 0.5 * j), 0, 8 * e(t) * sn(L / 2, t, -s * 1.3 - 0.4 * j)])}
    clips["drift_tendrils"] = over(drift, L, mods)
    # Limp: hurt, it lists badly, its tendrils hanging slack, the chunks sagging.
    L = 10.0
    mods = {"root": {"rotation": add(lambda t: [6, 0, 10 + 2 * sn(L / 2, t)]), "position": add(lambda t: [0, -1.5 + 0.5 * sn(L / 2, t), 0])}}
    for k in range(1, 7):
        mods["chunk_%d" % k] = {"position": add(lambda t: [0, -0.8, 0])}
    for s, n in tendrils.items():
        for j in range(1, n + 1):
            mods["tendril_%d_%d" % (s, j)] = {"rotation": mul(lambda t: [0.3, 1, 0.3])}
    clips["limp"] = over(drift, L, mods)
    return m, clips


# ------------------------------------------------------------------ End Brewer and Ingestor
# End Brewer: scripts/models/end_brewer_anims.py


# Ingestor: scripts/models/ingestor_anims.py


# ------------------------------------------------------------------ Seam Crawler
def seam_crawler():
    m = "seam_crawler"
    idle, walk = base_of(m, "idle"), base_of(m, "walk")
    clips = {}
    L = 4.0
    # Groom: it draws a foreleg through its fangs, one then the other.
    e1, e2 = env(L, 0.2, 0.3, 0.2, 1.9), env(L, 0.2, 0.3, 2.1, 3.8)
    rub = lambda t: math.sin(TAU * t / 0.35)
    clips["idle_groom"] = over(idle, L, {
        "leg_left_1_1": {"rotation": add(lambda t: [0, 40 * e1(t), 30 * e1(t)])},
        "leg_left_1_2": {"rotation": add(lambda t: [0, 0, -40 * e1(t) + 8 * rub(t) * e1(t)])},
        "leg_right_1_1": {"rotation": add(lambda t: [0, -40 * e2(t), -30 * e2(t)])},
        "leg_right_1_2": {"rotation": add(lambda t: [0, 0, 40 * e2(t) - 8 * rub(t) * e2(t)])},
        "head": {"rotation": add(lambda t: [10 * (e1(t) + e2(t)), 0, 0])},
        "fang_left": {"rotation": add(lambda t: [0, -12 * e1(t) * abs(rub(t)), 0])},
        "fang_right": {"rotation": add(lambda t: [0, 12 * e2(t) * abs(rub(t)), 0])}})
    # Taste: it lowers its head and works its fangs at the air.
    e = env(L, 0.2, 0.3)
    clips["idle_taste"] = over(idle, L, {
        "body": {"rotation": add(lambda t: [8 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [12 * e(t), 10 * e(t) * sn(L / 2, t), 0])},
        "fang_left": {"rotation": add(lambda t: [0, -18 * e(t) * abs(sn(0.5, t)), 0])},
        "fang_right": {"rotation": add(lambda t: [0, 18 * e(t) * abs(sn(0.5, t)), 0])}})
    # Twitch: dead still, then every leg jerks once, then still again.
    tw = bump(2.0, 0.1)
    mods = {"body": {"position": add(lambda t: [0, 0.4 * tw(t), 0])},
            "abdomen": {"rotation": add(lambda t: [-8 * tw(t), 0, 0])}}
    for side, sgn in (("left", 1), ("right", -1)):
        for i in (1, 2, 3):
            mods["leg_%s_%d_1" % (side, i)] = {"rotation": add(lambda t, sgn=sgn, i=i: [0, sgn * 10 * tw(t) * (1 if i % 2 else -1), sgn * 12 * tw(t)])}
    clips["idle_twitch"] = over(idle, L, mods)
    # Climb: up a wall, the body pitched back, the legs reaching higher and faster than a walk.
    L = 0.45
    mods = {"root": {"rotation": add(lambda t: [-70, 0, 0]), "position": add(lambda t: [0, 2, 2])},
            "abdomen": {"rotation": add(lambda t: [10, 0, 0])}}
    for side in ("left", "right"):
        for i in (1, 2, 3):
            mods["leg_%s_%d_1" % (side, i)] = {"rotation": mul(lambda t: [1, 1.3, 1.3])}
    clips["climb"] = over(walk, L, mods)
    return m, clips


# ------------------------------------------------------------------ Tear Cube
def tear_cube():
    m = "tear_cube"
    idle = base_of(m, "idle")
    clips = {}
    L = 6.0
    # Wobble: the jelly shell sloshes one way and the other, the core lagging.
    e = env(L, 0.2, 0.3)
    sl = lambda t: math.sin(TAU * t / 1.5)
    clips["idle_wobble"] = over(idle, L, {
        "shell": {"scale": mul(lambda t: [1 + 0.07 * sl(t) * e(t), 1 - 0.05 * sl(t) * e(t), 1 - 0.07 * sl(t) * e(t)])},
        "inner": {"position": add(lambda t: [0.6 * math.sin(TAU * t / 1.5 - 0.8) * e(t), 0, 0])}})
    # Swirl: the motes inside race round the core, the core flaring.
    e = env(L, 0.25, 0.3)
    spin = lambda t: 360 * (1 - math.cos(math.pi * t / L))
    clips["idle_swirl"] = over(idle, L, {
        "mote_1": {"rotation": add(lambda t: [0, spin(t), 0])},
        "mote_2": {"rotation": add(lambda t: [0, -spin(t), 0])},
        "mote_3": {"rotation": add(lambda t: [0, spin(t), 0])},
        "core": {"scale": mul(lambda t: [1 + 0.25 * e(t)] * 3)}})
    # Settle: it slumps flat, puddling, then gathers itself back up.
    e = env(L, 0.35, 0.35, start=1.0, end=5.0)
    clips["idle_settle"] = over(idle, L, {
        "shell": {"scale": mul(lambda t: [1 + 0.12 * e(t), 1 - 0.2 * e(t), 1 + 0.12 * e(t)])},
        "inner": {"position": add(lambda t: [0, -1.2 * e(t), 0])},
        "drip_1": {"scale": mul(lambda t: [1 + 0.4 * e(t)] * 3)},
        "drip_2": {"scale": mul(lambda t: [1 + 0.4 * e(t)] * 3)},
        "drip_3": {"scale": mul(lambda t: [1 + 0.4 * e(t)] * 3)}})
    # Hop: in the air, stretched tall, the core lagging below its middle.
    L = 0.6
    clips["hop"] = over(idle, L, {
        "shell": {"scale": mul(lambda t: [0.86 + 0.02 * sn(L, t), 1.22 - 0.03 * sn(L, t), 0.86 + 0.02 * sn(L, t)])},
        "inner": {"position": add(lambda t: [0, -0.8, 0])},
        "drip_1": {"scale": mul(lambda t: [1, 1.6, 1])},
        "drip_2": {"scale": mul(lambda t: [1, 1.6, 1])},
        "drip_3": {"scale": mul(lambda t: [1, 1.6, 1])}}, rate=10.0)
    return m, clips


# ------------------------------------------------------------------ Cluster Dragon
# Cluster Dragon: scripts/models/cluster_dragon_anims.py


def main():
    for gen in (lith, seam_crawler, tear_cube):
        model, clips = gen()
        write(model, clips)


if __name__ == "__main__":
    main()
