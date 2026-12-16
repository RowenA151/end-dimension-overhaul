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

from animlib import TAU, add, base_of, bump, env, fresh, mul, over, sn, toward, write


def humanoid_look(L, e, yaw=40.0, period=None):
    """A slow look to one side and the other, eased in and out by e."""
    p = period or L
    return lambda t: [0, yaw * math.sin(TAU * t / p) * e(t), 0]


# ------------------------------------------------------------------ Threshold Keeper
def keeper():
    m = "threshold_keeper"
    idle, walk = base_of(m, "idle"), base_of(m, "walk")
    clips = {}
    L = 8.0
    e = env(L, 0.15, 0.2)
    # Scan: the visor lifts, the head sweeps the hall slowly left, then right.
    clips["idle_scan"] = over(idle, L, {
        "head": {"rotation": add(lambda t: [-4 * e(t), 48 * math.sin(TAU * t / L) * e(t), 0])},
        "chest": {"rotation": add(lambda t: [0, 14 * math.sin(TAU * t / L) * e(t), 0])},
        "visor_top": {"rotation": add(lambda t: [-12 * e(t), 0, 0])},
        "visor_bottom": {"rotation": add(lambda t: [8 * e(t), 0, 0])}})
    # Chains: it lifts its arms and lets its chains swing, flexing its hands.
    e = env(L, 0.2, 0.3)
    sw = lambda t: math.sin(TAU * t / 2.0)
    clips["idle_chains"] = over(idle, L, {
        "upper_arm_left": {"rotation": add(lambda t: [-22 * e(t), 0, -10 * e(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [-22 * e(t), 0, 10 * e(t)])},
        "forearm_left": {"rotation": add(lambda t: [-18 * e(t), 0, 0])},
        "forearm_right": {"rotation": add(lambda t: [-18 * e(t), 0, 0])},
        "hand_left": {"rotation": add(lambda t: [10 * e(t) * sw(t), 0, 0])},
        "hand_right": {"rotation": add(lambda t: [-10 * e(t) * sw(t), 0, 0])},
        "chain_1": {"rotation": add(lambda t: [22 * e(t) * sw(t), 0, 14 * e(t) * math.sin(TAU * t / 2.0 + 1)])},
        "chain_2": {"rotation": add(lambda t: [16 * e(t) * math.sin(TAU * t / 2.0 - 0.6), 0, 10 * e(t) * sw(t)])},
        "chain_3": {"rotation": add(lambda t: [12 * e(t) * math.sin(TAU * t / 2.0 - 1.2), 0, 8 * e(t) * sw(t)])},
        "head": {"rotation": add(lambda t: [12 * e(t), 0, 0])}})
    # Shift: rolls its great shoulders, settles its weight from one leg to the other, a stamp.
    e = env(L, 0.15, 0.2)
    stamp = bump(5.2, 0.35)
    clips["idle_shift"] = over(idle, L, {
        "pelvis": {"position": add(lambda t: [1.2 * math.sin(TAU * t / L) * e(t), -0.6 * stamp(t), 0]),
                   "rotation": add(lambda t: [0, 0, 4 * math.sin(TAU * t / L) * e(t)])},
        "waist": {"rotation": add(lambda t: [0, 0, -3 * math.sin(TAU * t / L) * e(t)])},
        "chest": {"rotation": add(lambda t: [4 * math.sin(TAU * t / 2.0) * e(t), 0, -2 * math.sin(TAU * t / L) * e(t)])},
        "upper_arm_left": {"rotation": add(lambda t: [8 * math.sin(TAU * t / 2.0) * e(t), 0, -4 * e(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [8 * math.sin(TAU * t / 2.0 + math.pi) * e(t), 0, 4 * e(t)])},
        "thigh_right": {"rotation": add(lambda t: [-24 * stamp(t), 0, 0])},
        "shin_right": {"rotation": add(lambda t: [26 * stamp(t), 0, 0])},
        "keystone": {"rotation": add(lambda t: [-6 * stamp(t), 0, 0])}})
    # Combat stance: crouched, arms up and out, the chains held ready; it sways as it waits.
    L = 4.0
    clips["combat_stance"] = over(idle, L, {
        "pelvis": {"position": add(lambda t: [0, -1.2, 0])},
        "thigh_left": {"rotation": add(lambda t: [-14, 0, -6])},
        "thigh_right": {"rotation": add(lambda t: [-14, 0, 6])},
        "shin_left": {"rotation": add(lambda t: [22, 0, 0])},
        "shin_right": {"rotation": add(lambda t: [22, 0, 0])},
        "foot_left": {"rotation": add(lambda t: [-8, 0, 0])},
        "foot_right": {"rotation": add(lambda t: [-8, 0, 0])},
        "chest": {"rotation": add(lambda t: [10, 6 * sn(L, t), 0])},
        "head": {"rotation": add(lambda t: [-8, -6 * sn(L, t), 0])},
        "visor_top": {"rotation": add(lambda t: [-8, 0, 0])},
        "upper_arm_left": {"rotation": add(lambda t: [-34 + 3 * sn(L / 2, t), 0, -18])},
        "upper_arm_right": {"rotation": add(lambda t: [-34 + 3 * sn(L / 2, t, 1), 0, 18])},
        "forearm_left": {"rotation": add(lambda t: [-22, 0, 0])},
        "forearm_right": {"rotation": add(lambda t: [-22, 0, 0])},
        "chain_1": {"rotation": add(lambda t: [10 * sn(L / 2, t), 0, 6 * sn(L / 2, t, 1)])},
        "chain_2": {"rotation": add(lambda t: [8 * sn(L / 2, t, -0.6), 0, 0])},
        "chain_3": {"rotation": add(lambda t: [6 * sn(L / 2, t, -1.2), 0, 0])}})
    # Stalk: the walk leaned forward, arms out, head low (it has a target).
    L = 1.6
    clips["stalk"] = over(walk, L, {
        "waist": {"rotation": add(lambda t: [8, 0, 0])},
        "chest": {"rotation": add(lambda t: [6, 0, 0])},
        "head": {"rotation": add(lambda t: [-12, 0, 0])},
        "upper_arm_left": {"rotation": add(lambda t: [-24, 0, -14])},
        "upper_arm_right": {"rotation": add(lambda t: [-24, 0, 14])},
        "forearm_left": {"rotation": add(lambda t: [-16, 0, 0])},
        "forearm_right": {"rotation": add(lambda t: [-16, 0, 0])}})
    # Run: the Bared Eye's charge, the walk twice as fast and much bigger.
    L = 0.8
    clips["run"] = over(walk, L, {
        "pelvis": {"position": add(lambda t: [0, -0.8 + 0.8 * abs(sn(L, t)), 0])},
        "waist": {"rotation": add(lambda t: [14, 0, 0])},
        "chest": {"rotation": add(lambda t: [6, 0, 0])},
        "head": {"rotation": add(lambda t: [-18, 0, 0])},
        "thigh_left": {"rotation": mul(lambda t: [1.6, 1, 1])},
        "thigh_right": {"rotation": mul(lambda t: [1.6, 1, 1])},
        "shin_left": {"rotation": mul(lambda t: [1.5, 1, 1])},
        "shin_right": {"rotation": mul(lambda t: [1.5, 1, 1])},
        "upper_arm_left": {"rotation": add(lambda t: [-10 + 20 * sn(L, t), 0, -10])},
        "upper_arm_right": {"rotation": add(lambda t: [-10 - 20 * sn(L, t), 0, 10])}}, rate=2.0)
    # Slam (1 s wind-up, the config's slamWindup): chains raised overhead in both hands, then down onto the floor.
    L = 1.6
    up = lambda t: min(1.0, t / 0.9) ** 2 if t < 1.0 else max(0.0, 1 - (t - 1.0) / 0.12)
    hit = lambda t: 0.0 if t < 1.0 else (min(1.0, (t - 1.0) / 0.12) if t < 1.12 else max(0.0, 1 - (t - 1.12) / 0.48))
    clips["slam"] = over(idle, L, {
        "pelvis": {"position": add(lambda t: [0, -2.4 * hit(t) + 0.6 * up(t), 0])},
        "waist": {"rotation": add(lambda t: [-10 * up(t) + 26 * hit(t), 0, 0])},
        "chest": {"rotation": add(lambda t: [-12 * up(t) + 18 * hit(t), 0, 0])},
        "head": {"rotation": add(lambda t: [-10 * up(t) + 6 * hit(t), 0, 0])},
        "upper_arm_left": {"rotation": add(lambda t: [-160 * up(t) - 70 * hit(t), 0, -8 * up(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [-160 * up(t) - 70 * hit(t), 0, 8 * up(t)])},
        "forearm_left": {"rotation": add(lambda t: [-20 * up(t), 0, 0])},
        "forearm_right": {"rotation": add(lambda t: [-20 * up(t), 0, 0])},
        "chain_1": {"rotation": add(lambda t: [30 * up(t) - 40 * hit(t), 0, 0])},
        "chain_2": {"rotation": add(lambda t: [20 * up(t) - 26 * hit(t), 0, 0])},
        "chain_3": {"rotation": add(lambda t: [14 * up(t) - 18 * hit(t), 0, 0])},
        "thigh_left": {"rotation": add(lambda t: [-20 * hit(t), 0, -6 * hit(t)])},
        "thigh_right": {"rotation": add(lambda t: [-20 * hit(t), 0, 6 * hit(t)])},
        "shin_left": {"rotation": add(lambda t: [30 * hit(t), 0, 0])},
        "shin_right": {"rotation": add(lambda t: [30 * hit(t), 0, 0])}}, loop=False, steps=48)
    # Glare (1.5 s, the glareWindup): braced, the visor torn wide, the head thrust at its target, trembling.
    L = 1.8
    e = env(L, 0.15, 0.2)
    clips["glare"] = over(idle, L, {
        "pelvis": {"position": add(lambda t: [0, -1.0 * e(t), 0])},
        "chest": {"rotation": add(lambda t: [8 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [-6 * e(t) + 1.5 * e(t) * sn(0.1, t), 1.5 * e(t) * sn(0.13, t), 0]),
                 "position": add(lambda t: [0, 0, -1.2 * e(t)])},
        "visor_top": {"rotation": add(lambda t: [-34 * e(t), 0, 0])},
        "visor_bottom": {"rotation": add(lambda t: [24 * e(t), 0, 0])},
        "upper_arm_left": {"rotation": add(lambda t: [10 * e(t), 0, -26 * e(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [10 * e(t), 0, 26 * e(t)])},
        "forearm_left": {"rotation": add(lambda t: [-30 * e(t), 0, 0])},
        "forearm_right": {"rotation": add(lambda t: [-30 * e(t), 0, 0])}}, loop=False, steps=40)
    # Phase shift: it convulses as its bonds break, arms thrown wide, head back.
    L = 1.2
    e = env(L, 0.15, 0.45)
    clips["phase_shift"] = over(idle, L, {
        "pelvis": {"position": add(lambda t: [0, -1.5 * e(t), 0])},
        "chest": {"rotation": add(lambda t: [-22 * e(t) + 3 * e(t) * sn(0.15, t), 0, 4 * e(t) * sn(0.2, t)])},
        "head": {"rotation": add(lambda t: [-26 * e(t), 0, 0])},
        "visor_top": {"rotation": add(lambda t: [-26 * e(t), 0, 0])},
        "visor_bottom": {"rotation": add(lambda t: [18 * e(t), 0, 0])},
        "upper_arm_left": {"rotation": add(lambda t: [-30 * e(t), 0, -70 * e(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [-30 * e(t), 0, 70 * e(t)])},
        "chain_1": {"rotation": add(lambda t: [26 * e(t) * sn(0.3, t), 0, 20 * e(t) * sn(0.3, t, 1)])},
        "chain_2": {"rotation": add(lambda t: [20 * e(t) * sn(0.3, t, -0.6), 0, 0])},
        "chain_3": {"rotation": add(lambda t: [14 * e(t) * sn(0.3, t, -1.2), 0, 0])},
        "keystone": {"rotation": add(lambda t: [14 * e(t) * sn(0.2, t), 0, 0])}}, loop=False, steps=40)
    return m, clips


# ------------------------------------------------------------------ Void Drifter
def drifter():
    m = "void_drifter"
    drift = base_of(m, "drift")
    body = ["body_1", "body_2", "body_3", "body_4", "tail_fan"]
    fins = [("fin_right_%d" % i, "fin_left_%d" % i) for i in range(1, 5)]
    fil = ["filament_%d_%s" % (i, s) for i in (1, 2, 3) for s in ("a", "b")]
    clips = {}
    L = 8.0
    # Roll: a slow lazy roll onto one side and back, fins on the high side lifting.
    e = env(L, 0.25, 0.25)
    mods = {"root": {"rotation": add(lambda t: [0, 0, 28 * math.sin(TAU * t / L) * e(t)])}}
    for i, (r, l) in enumerate(fins):
        mods[r] = {"rotation": add(lambda t: [0, 0, 10 * math.sin(TAU * t / L) * e(t)])}
        mods[l] = {"rotation": add(lambda t: [0, 0, 10 * math.sin(TAU * t / L) * e(t)])}
    clips["drift_roll"] = over(drift, L, mods)
    # Yawn: the jaw drops wide, the body curls up a little and stretches long.
    e = env(L, 0.3, 0.35, start=1.5, end=6.0)
    mods = {"jaw": {"rotation": add(lambda t: [34 * e(t), 0, 0])},
            "head": {"rotation": add(lambda t: [-12 * e(t), 0, 0])}}
    for i, b in enumerate(body):
        mods[b] = {"rotation": add(lambda t, i=i: [(4 - 2.5 * i) * e(t), 0, 0])}
    for r, l in fins:
        mods[r] = {"rotation": add(lambda t: [0, 0, 18 * e(t)])}
        mods[l] = {"rotation": add(lambda t: [0, 0, -18 * e(t)])}
    clips["drift_yawn"] = over(drift, L, mods)
    # Filaments: it fans its tail and ripples its filaments like a lure, the head turning to watch.
    e = env(L, 0.2, 0.25)
    mods = {"tail_fan": {"rotation": add(lambda t: [0, 14 * math.sin(TAU * t / 2.0) * e(t), 0]), "scale": mul(lambda t: [1 + 0.15 * e(t), 1, 1])},
            "head": {"rotation": add(lambda t: [0, 22 * math.sin(TAU * t / L) * e(t), 0])},
            "body_4": {"rotation": add(lambda t: [0, 6 * math.sin(TAU * t / 2.0 - 0.6) * e(t), 0])}}
    for k, f in enumerate(fil):
        mods[f] = {"rotation": add(lambda t, k=k: [16 * e(t) * math.sin(TAU * t / 1.0 - k * 0.7), 10 * e(t) * math.sin(TAU * t / 2.0 - k), 0])}
    clips["drift_filaments"] = over(drift, L, mods)
    # Swim: unridden at speed, a strong travelling wave down the body, fins sculling hard.
    L = 4.0 / 3
    mods = {}
    for i, b in enumerate(body):
        mods[b] = {"rotation": add(lambda t, i=i: [0, 9 * (1 + 0.2 * i) * sn(L, t, -0.8 * i), 0])}
    for i, (r, l) in enumerate(fins):
        mods[r] = {"rotation": add(lambda t, i=i: [0, 0, 22 * sn(L, t, -0.6 * i)])}
        mods[l] = {"rotation": add(lambda t, i=i: [0, 0, -22 * sn(L, t, -0.6 * i)])}
    for k, f in enumerate(fil):
        mods[f] = {"rotation": add(lambda t, k=k: [-10, 14 * sn(L, t, -1.2 - k * 0.4), 0])}
    clips["swim"] = over(drift, L, mods, rate=3.0)
    # Leap: out of the tears, arched, fins swept back and spread, filaments streaming.
    L = 1.0
    mods = {"root": {"rotation": add(lambda t: [-14 + 3 * sn(L, t), 0, 0])},
            "head": {"rotation": add(lambda t: [-10, 0, 0])},
            "jaw": {"rotation": add(lambda t: [10 + 4 * sn(L / 2, t), 0, 0])}}
    for i, b in enumerate(body[1:]):
        mods[b] = {"rotation": add(lambda t, i=i: [6 + 2 * sn(L, t, -i), 0, 0])}
    for r, l in fins:
        mods[r] = {"rotation": toward([0, 30, 24], lambda t: 1.0)}
        mods[l] = {"rotation": toward([0, -30, -24], lambda t: 1.0)}
    for k, f in enumerate(fil):
        mods[f] = {"rotation": add(lambda t, k=k: [-22 + 6 * sn(L / 2, t, -k), 0, 0])}
    clips["leap"] = over(drift, L, mods, rate=4.0)
    return m, clips


# ------------------------------------------------------------------ The First (every role shares the model)
def the_first():
    m = "the_first"
    idle, walk = base_of(m, "idle"), base_of(m, "stretch_walk")
    halos = ["halo_%d" % i for i in range(1, 5)]
    clips = {}
    L = 8.0
    # Halo: its halo turns faster and tilts while it tips its head to watch it.
    e = env(L, 0.2, 0.25)
    mods = {"halo": {"rotation": add(lambda t: [8 * e(t) * sn(L / 2, t), 90 * e(t) * sn(L, t), 0])},
            "head": {"rotation": add(lambda t: [-14 * e(t), 0, 12 * e(t) * sn(L / 2, t)])},
            "neck": {"rotation": add(lambda t: [-6 * e(t), 0, 0])}}
    for k, h in enumerate(halos):
        mods[h] = {"position": add(lambda t, k=k: [0, 0.8 * e(t) * sn(2.0, t, k), 0])}
    clips["idle_halo"] = over(idle, L, mods)
    # Sway: a long slow sway from the hips, arms trailing like weeds in water.
    e = env(L, 0.2, 0.2)
    sw = lambda t: math.sin(TAU * t / 4.0)
    clips["idle_sway"] = over(idle, L, {
        "pelvis": {"rotation": add(lambda t: [0, 0, 5 * sw(t) * e(t)])},
        "torso": {"rotation": add(lambda t: [0, 0, -3 * math.sin(TAU * t / 4.0 - 0.6) * e(t)])},
        "chest": {"rotation": add(lambda t: [0, 0, -3 * math.sin(TAU * t / 4.0 - 1.2) * e(t)])},
        "head": {"rotation": add(lambda t: [0, 0, 4 * math.sin(TAU * t / 4.0 - 1.8) * e(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [0, 0, 10 + 8 * math.sin(TAU * t / 4.0 - 1.4) * e(t) - 10 * (1 - e(t))])},
        "upper_arm_left": {"rotation": add(lambda t: [0, 0, -10 + 8 * math.sin(TAU * t / 4.0 - 1.4) * e(t) + 10 * (1 - e(t))])},
        "forearm_right": {"rotation": add(lambda t: [-6 * e(t), 0, 6 * math.sin(TAU * t / 4.0 - 2.0) * e(t)])},
        "forearm_left": {"rotation": add(lambda t: [-6 * e(t), 0, 6 * math.sin(TAU * t / 4.0 - 2.0) * e(t)])},
        "tabard_front": {"rotation": add(lambda t: [0, 0, -4 * math.sin(TAU * t / 4.0 - 1.0) * e(t)])},
        "tabard_back": {"rotation": add(lambda t: [0, 0, -4 * math.sin(TAU * t / 4.0 - 1.0) * e(t)])}})
    # Hands: it lifts its long hands and turns them over, studying them, as if surprised they are still there.
    e = env(L, 0.2, 0.25)
    turn = lambda t: math.sin(TAU * t / 2.67)
    clips["idle_hands"] = over(idle, L, {
        "upper_arm_right": {"rotation": add(lambda t: [-52 * e(t), 0, -14 * e(t)])},
        "upper_arm_left": {"rotation": add(lambda t: [-46 * e(t), 0, 14 * e(t)])},
        "forearm_right": {"rotation": add(lambda t: [-40 * e(t), 0, 0])},
        "forearm_left": {"rotation": add(lambda t: [-44 * e(t), 0, 0])},
        "hand_right": {"rotation": add(lambda t: [0, 60 * turn(t) * e(t), 0])},
        "hand_left": {"rotation": add(lambda t: [0, -60 * turn(t) * e(t), 0])},
        "head": {"rotation": add(lambda t: [22 * e(t), 6 * turn(t) * e(t), 0])},
        "neck": {"rotation": add(lambda t: [8 * e(t), 0, 0])}})
    # Stalk: the hunt for an Aberrant: the long walk, faster, low, the arms reaching ahead.
    L = 2.0
    clips["stalk"] = over(walk, L, {
        "torso": {"rotation": add(lambda t: [14, 0, 0])},
        "head": {"rotation": add(lambda t: [-16, 0, 0])},
        "upper_arm_right": {"rotation": add(lambda t: [-38, 0, -6])},
        "upper_arm_left": {"rotation": add(lambda t: [-38, 0, 6])},
        "hand_right": {"rotation": add(lambda t: [-10, 0, 0])},
        "hand_left": {"rotation": add(lambda t: [-10, 0, 0])},
        "halo": {"rotation": add(lambda t: [10, 360 * t / L, 0])}}, rate=1.3)
    return m, clips


# ------------------------------------------------------------------ Hollow
def hollow():
    m = "hollow"
    drift = base_of(m, "drift")
    clips = {}
    L = 12.0
    # Reach: one arm drifts up and out ahead, the fingers opening, toward something it can't hold.
    e = env(L, 0.3, 0.35)
    clips["drift_reach"] = over(drift, L, {
        "upper_arm_right": {"rotation": add(lambda t: [-70 * e(t), 0, -10 * e(t)])},
        "forearm_right": {"rotation": add(lambda t: [-12 * e(t), 0, 0])},
        "hand_right": {"rotation": add(lambda t: [-16 * e(t) + 4 * e(t) * sn(2.0, t), 0, 6 * e(t)])},
        "head": {"rotation": add(lambda t: [-18 * e(t), 8 * e(t), 0])},
        "neck": {"rotation": add(lambda t: [-8 * e(t), 0, 0])},
        "chest": {"rotation": add(lambda t: [0, 8 * e(t), 0])}})
    # Look back: the head turns slowly over its shoulder, the way it came.
    e = env(L, 0.3, 0.3)
    clips["drift_look"] = over(drift, L, {
        "head": {"rotation": add(lambda t: [-6 * e(t), 70 * e(t), 0])},
        "neck": {"rotation": add(lambda t: [-6 * e(t), 20 * e(t), 0])},
        "chest": {"rotation": add(lambda t: [0, 18 * e(t), 0])},
        "torso": {"rotation": add(lambda t: [0, 8 * e(t), 0])},
        "halo": {"rotation": add(lambda t: [0, 40 * e(t), 0])}})
    # Curl: it folds in on itself, knees drawn up, arms wrapped round, drifting like a seed.
    e = env(L, 0.3, 0.3)
    clips["drift_curl"] = over(drift, L, {
        "torso": {"rotation": add(lambda t: [24 * e(t), 0, 0])},
        "chest": {"rotation": add(lambda t: [12 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [20 * e(t), 0, 0])},
        "upper_arm_right": {"rotation": add(lambda t: [-40 * e(t), -30 * e(t), -20 * e(t)])},
        "upper_arm_left": {"rotation": add(lambda t: [-40 * e(t), 30 * e(t), 20 * e(t)])},
        "forearm_right": {"rotation": add(lambda t: [-60 * e(t), 0, 0])},
        "forearm_left": {"rotation": add(lambda t: [-60 * e(t), 0, 0])},
        "thigh_right": {"rotation": add(lambda t: [-50 * e(t), 0, 0])},
        "thigh_left": {"rotation": add(lambda t: [-46 * e(t), 0, 0])},
        "shin_right": {"rotation": add(lambda t: [60 * e(t), 0, 0])},
        "shin_left": {"rotation": add(lambda t: [56 * e(t), 0, 0])}})
    return m, clips


# ------------------------------------------------------------------ Peeled
def peeled():
    m = "peeled"
    idle = base_of(m, "idle")
    clips = {}
    L = 8.0
    # Pick: it scratches at the peeling skin of its forearm, the head bent to it.
    e = env(L, 0.2, 0.25)
    scr = lambda t: math.sin(TAU * t / 0.4)
    clips["idle_pick"] = over(idle, L, {
        "upper_arm_left": {"rotation": add(lambda t: [-36 * e(t), 0, 18 * e(t)])},
        "forearm_left": {"rotation": add(lambda t: [-60 * e(t), 0, 0])},
        "upper_arm_right": {"rotation": add(lambda t: [-44 * e(t), 0, -26 * e(t)])},
        "forearm_right": {"rotation": add(lambda t: [-50 * e(t), 0, 0])},
        "hand_left": {"rotation": add(lambda t: [12 * scr(t) * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [24 * e(t), 10 * e(t), 0])},
        "peel_forearm_right": {"rotation": add(lambda t: [14 * e(t) * max(0.0, scr(t)), 0, 0])}})
    # Twitch: still, then a violent twitch of the head and a shoulder, twice.
    tw = lambda t: bump(2.5, 0.12)(t) + 0.8 * bump(5.4, 0.1)(t)
    clips["idle_twitch"] = over(idle, L, {
        "head": {"rotation": add(lambda t: [8 * tw(t), 0, 26 * tw(t)])},
        "neck": {"rotation": add(lambda t: [0, 0, 10 * tw(t)])},
        "upper_arm_right": {"rotation": add(lambda t: [0, 0, 18 * tw(t)])},
        "jaw": {"rotation": add(lambda t: [14 * tw(t), 0, 0])},
        "peel_back_1": {"rotation": add(lambda t: [-18 * tw(t), 0, 0])},
        "peel_head": {"rotation": add(lambda t: [-20 * tw(t), 0, 0])}})
    # Look: a slow, too-far turn of the head, the jaw slack.
    e = env(L, 0.25, 0.25)
    clips["idle_look"] = over(idle, L, {
        "head": {"rotation": add(lambda t: [-4 * e(t), 64 * math.sin(TAU * t / L) * e(t), 8 * math.sin(TAU * t / L) * e(t)])},
        "neck": {"rotation": add(lambda t: [0, 16 * math.sin(TAU * t / L) * e(t), 0])},
        "jaw": {"rotation": add(lambda t: [10 * e(t), 0, 0])}})
    return m, clips


# ------------------------------------------------------------------ Void Mote
def mote():
    m = "void_mote"
    drift = base_of(m, "drift")
    clips = {}
    L = 6.0
    # Pulse: the core swells and dims in slow heartbeats, the lattice breathing open.
    beat = lambda t: bump(1.0, 0.25)(t % 2.0) + 0.6 * bump(1.4, 0.2)(t % 2.0)
    clips["drift_pulse"] = over(drift, L, {
        "core": {"scale": mul(lambda t: [1 + 0.25 * beat(t)] * 3)},
        "lattice": {"scale": mul(lambda t: [1 + 0.15 * beat(t)] * 3)},
        "lattice_inner": {"scale": mul(lambda t: [1 - 0.1 * beat(t)] * 3)}})
    # Spin: the lattice spins up and the sparks fly wider, then settle.
    e = env(L, 0.3, 0.4)
    clips["drift_spin"] = over(drift, L, {
        "lattice": {"rotation": add(lambda t: [0, 360 * (1 - math.cos(math.pi * t / L)), 0])},
        "lattice_inner": {"rotation": add(lambda t: [0, -360 * (1 - math.cos(math.pi * t / L)), 0])},
        "spark_1": {"position": add(lambda t: [1.2 * e(t), 0, 0])},
        "spark_2": {"position": add(lambda t: [-1.2 * e(t), 0.6 * e(t), 0])},
        "spark_3": {"position": add(lambda t: [0, -0.6 * e(t), 1.2 * e(t)])}})
    # Flutter: a quick nervous dart up and aside, the trail whipping.
    e = env(L, 0.1, 0.4, start=1.0, end=3.5)
    clips["drift_flutter"] = over(drift, L, {
        "root": {"position": add(lambda t: [1.5 * e(t) * sn(0.5, t), 1.8 * e(t), 0])},
        "trail": {"rotation": add(lambda t: [0, 0, 30 * e(t) * sn(0.5, t, -1)])},
        "core": {"scale": mul(lambda t: [1 - 0.1 * e(t)] * 3)}})
    # Follow: drawn along (on a lead or after a player): tilted into its way, the trail streaming back.
    L = 3.0
    clips["follow"] = over(drift, L, {
        "root": {"rotation": add(lambda t: [18, 0, 0])},
        "trail": {"rotation": add(lambda t: [-30, 0, 12 * sn(L / 2, t)]), "scale": mul(lambda t: [1, 1.4, 1])},
        "lattice": {"rotation": add(lambda t: [0, 360 * t / L, 0])}}, rate=2.0)
    return m, clips


# ------------------------------------------------------------------ Shellless Shulker
def shellless():
    m = "shellless_shulker"
    idle = base_of(m, "idle")
    feet = ["foot_front_right", "foot_front_left", "foot_back_right", "foot_back_left"]
    clips = {}
    L = 8.0
    # Look: rears up on its back feet and peers about, the dome turning.
    e = env(L, 0.2, 0.25)
    clips["idle_look"] = over(idle, L, {
        "body": {"rotation": add(lambda t: [-16 * e(t), 0, 0]), "position": add(lambda t: [0, 0.8 * e(t), 0])},
        "dome": {"rotation": add(lambda t: [0, 30 * math.sin(TAU * t / 4.0) * e(t), 0])},
        "foot_front_right": {"rotation": add(lambda t: [-30 * e(t), 0, 0])},
        "foot_front_left": {"rotation": add(lambda t: [-30 * e(t), 0, 0])},
        "tail": {"rotation": add(lambda t: [8 * e(t), 0, 0])}})
    # Curl: it tucks in against the cold, flattened, tail wrapped round, shivering a little.
    e = env(L, 0.25, 0.25)
    clips["idle_curl"] = over(idle, L, {
        "body": {"scale": mul(lambda t: [1 + 0.1 * e(t), 1 - 0.18 * e(t), 1 + 0.06 * e(t)]),
                 "rotation": add(lambda t: [0, 0, 1.5 * e(t) * sn(0.25, t)])},
        "dome": {"rotation": add(lambda t: [10 * e(t), 0, 0])},
        "tail": {"rotation": add(lambda t: [0, 60 * e(t), 0])},
        **{f: {"rotation": add(lambda t: [0, 0, 0]), "scale": mul(lambda t: [1, 1 - 0.4 * e(t), 1])} for f in feet}})
    # Shiver: a wet-dog shake that runs from the dome to the tail.
    e = env(L, 0.1, 0.4, start=3.0, end=5.0)
    clips["idle_shiver"] = over(idle, L, {
        "body": {"rotation": add(lambda t: [0, 14 * e(t) * sn(0.2, t), 6 * e(t) * sn(0.2, t, 1)])},
        "dome": {"rotation": add(lambda t: [0, -10 * e(t) * sn(0.2, t, 0.6), 0])},
        "tail": {"rotation": add(lambda t: [0, 30 * e(t) * sn(0.2, t, -1.2), 0])}})
    # Cling: lodged in a Lith, gripping tight, flattened against it.
    L = 4.0
    clips["cling"] = over(idle, L, {
        "body": {"scale": mul(lambda t: [1.08, 0.86, 1.08]), "rotation": add(lambda t: [6, 0, 0])},
        "dome": {"rotation": add(lambda t: [8 + 3 * sn(L / 2, t), 0, 0])},
        "tail": {"rotation": add(lambda t: [0, 0, 0])},
        "foot_front_right": {"rotation": add(lambda t: [24, 0, -20])},
        "foot_front_left": {"rotation": add(lambda t: [24, 0, 20])},
        "foot_back_right": {"rotation": add(lambda t: [-24, 0, -20])},
        "foot_back_left": {"rotation": add(lambda t: [-24, 0, 20])}})
    return m, clips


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
def brewer():
    m = "end_brewer"
    idle, walk = base_of(m, "idle"), base_of(m, "walk")
    clips = {}
    L = 8.0
    # Look: its bulb of a head lifts and turns, one way, the other.
    e = env(L, 0.2, 0.25)
    clips["idle_look"] = over(idle, L, {
        "head": {"rotation": add(lambda t: [-10 * e(t), 40 * math.sin(TAU * t / L) * e(t), 0])},
        "neck": {"rotation": add(lambda t: [-6 * e(t), 10 * math.sin(TAU * t / L) * e(t), 0])}})
    # Stir: it dips an arm into its own bowl and stirs, the liquid swirling after it.
    e = env(L, 0.2, 0.25)
    st = lambda t: math.sin(TAU * t / 1.6)
    clips["idle_stir"] = over(idle, L, {
        "arm_right": {"rotation": add(lambda t: [-20 * e(t) + 10 * st(t) * e(t), 0, -40 * e(t) + 8 * math.cos(TAU * t / 1.6) * e(t)])},
        "liquid": {"rotation": add(lambda t: [0, 180 * (1 - math.cos(math.pi * t / L)), 0])},
        "head": {"rotation": add(lambda t: [20 * e(t), 0, 0])},
        "body": {"rotation": add(lambda t: [0, 0, -3 * e(t)])}})
    # Bubble: it burbles: a rush of bubbles and a little hop of its feet.
    e = env(L, 0.15, 0.4, start=2.0, end=5.0)
    mods = {"body": {"position": add(lambda t: [0, 0.4 * e(t) * abs(sn(0.6, t)), 0])},
            "liquid": {"scale": mul(lambda t: [1, 1 + 0.08 * e(t), 1])},
            "head": {"rotation": add(lambda t: [-8 * e(t), 0, 4 * e(t) * sn(0.6, t)])}}
    for k in range(1, 5):
        mods["bubble_%d" % k] = {"scale": mul(lambda t: [1 + 0.5 * e(t)] * 3)}
    clips["idle_bubble"] = over(idle, L, mods)
    # Flee: a feral one running: the walk twice as fast, tipped forward, arms flung back.
    L = 0.6
    clips["flee"] = over(walk, L, {
        "body": {"rotation": add(lambda t: [10, 0, 0])},
        "arm_right": {"rotation": add(lambda t: [30, 0, 20])},
        "arm_left": {"rotation": add(lambda t: [30, 0, -20])},
        "head": {"rotation": add(lambda t: [-10, 0, 0])}}, rate=2.0)
    return m, clips


def ingestor():
    m = "ingestor"
    idle = base_of(m, "idle")
    clips = {}
    L = 8.0
    # Look: its lips part and the mouth tips toward something, then back.
    e = env(L, 0.2, 0.25)
    clips["idle_look"] = over(idle, L, {
        "mouth": {"rotation": add(lambda t: [8 * e(t), 0, 10 * math.sin(TAU * t / L) * e(t)])},
        "lip_front": {"rotation": add(lambda t: [-14 * e(t), 0, 0])},
        "lip_back": {"rotation": add(lambda t: [14 * e(t), 0, 0])},
        "bud_right": {"rotation": add(lambda t: [0, 0, -12 * e(t)])},
        "bud_left": {"rotation": add(lambda t: [0, 0, 12 * e(t)])}})
    # Swirl: its culture churns and the swirls race.
    e = env(L, 0.25, 0.3)
    clips["idle_swirl"] = over(idle, L, {
        "swirl_1": {"rotation": add(lambda t: [0, 360 * (1 - math.cos(math.pi * t / L)), 0])},
        "swirl_2": {"rotation": add(lambda t: [0, -360 * (1 - math.cos(math.pi * t / L)), 0])},
        "culture": {"scale": mul(lambda t: [1 + 0.12 * e(t) * sn(2.0, t)] * 3)},
        "body": {"scale": mul(lambda t: [1 + 0.02 * e(t), 1, 1 + 0.02 * e(t)])}})
    # Gulp: a slow swallow: the lips close, the body heaves, the arms lift.
    e = env(L, 0.2, 0.4, start=2.0, end=6.0)
    clips["idle_gulp"] = over(idle, L, {
        "lip_front": {"rotation": add(lambda t: [20 * e(t), 0, 0])},
        "lip_back": {"rotation": add(lambda t: [-20 * e(t), 0, 0])},
        "lip_right": {"rotation": add(lambda t: [0, 0, -20 * e(t)])},
        "lip_left": {"rotation": add(lambda t: [0, 0, 20 * e(t)])},
        "body": {"scale": mul(lambda t: [1 - 0.03 * e(t), 1 + 0.05 * e(t), 1 - 0.03 * e(t)])},
        "liquid": {"position": add(lambda t: [0, 1.5 * e(t), 0])},
        "arm_right": {"rotation": add(lambda t: [0, 0, 14 * e(t)])},
        "arm_left": {"rotation": add(lambda t: [0, 0, -14 * e(t)])}})
    return m, clips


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


# ------------------------------------------------------------------ Cluster dragon at its perch
def dragon():
    m = "cluster_dragon"
    perch = base_of(m, "perch_idle")
    necks = ["neck_1", "neck_2", "neck_3", "neck_4"]
    tails = ["tail_%d" % i for i in range(1, 9)] + ["tail_fin"]
    clips = {}
    L = 8.0
    # Breathe: deep slow breaths, the chest heaving and the heart plates lifting with each, a puff at the jaw.
    br = lambda t: 0.5 - 0.5 * math.cos(TAU * t / 4.0)
    clips["perch_breathe"] = over(perch, L, {
        "chest": {"scale": mul(lambda t: [1 + 0.05 * br(t), 1 + 0.04 * br(t), 1])},
        "body": {"position": add(lambda t: [0, 0.6 * br(t), 0])},
        "heart_plate_left": {"rotation": add(lambda t: [0, 0, -8 * br(t)])},
        "heart_plate_right": {"rotation": add(lambda t: [0, 0, 8 * br(t)])},
        "neck_1": {"rotation": add(lambda t: [-3 * br(t), 0, 0])},
        "head": {"rotation": add(lambda t: [-4 * br(t), 0, 0])},
        "jaw": {"rotation": add(lambda t: [6 * bump(3.6, 0.5)(t % 4.0), 0, 0])}})
    # Look around: the long neck swings round to one side, holds, sweeps to the other, the head cocked.
    e = env(L, 0.15, 0.2)
    look = lambda t: math.sin(TAU * t / L)
    mods = {"head": {"rotation": add(lambda t: [-6 * e(t), 24 * look(t) * e(t), 10 * look(t) * e(t)])}}
    for i, n in enumerate(necks):
        mods[n] = {"rotation": add(lambda t, i=i: [-3 * e(t), (10 + 4 * i) * look(t) * e(t), 0])}
    mods["body"] = {"rotation": add(lambda t: [0, 6 * look(t) * e(t), 0])}
    clips["perch_look"] = over(perch, L, mods)
    # Stretch wings: it lifts its wings and spreads them wide, holds, gives them a shake, folds them away.
    e = env(L, 0.3, 0.3, start=0.5, end=7.0)
    shake = lambda t: bump(4.6, 0.5)(t) * math.sin(TAU * t / 0.3)
    clips["perch_wing_stretch"] = over(perch, L, {
        "wing_arm_right": {"rotation": toward([-20, 20, 20], e)},
        "wing_fore_right": {"rotation": lambda t, b: [x + (y - x) * e(t) + (6 * shake(t) if k == 2 else 0) for k, (x, y) in enumerate(zip(b, [0, 0, -10]))]},
        "wing_tip_right": {"rotation": toward([0, 0, 12], e)},
        "wing_arm_left": {"rotation": toward([-20, -20, -20], e)},
        "wing_fore_left": {"rotation": lambda t, b: [x + (y - x) * e(t) - (6 * shake(t) if k == 2 else 0) for k, (x, y) in enumerate(zip(b, [0, 0, 10]))]},
        "wing_tip_left": {"rotation": toward([0, 0, -12], e)},
        "neck_1": {"rotation": add(lambda t: [-10 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [-8 * e(t), 0, 0])},
        "jaw": {"rotation": add(lambda t: [20 * bump(3.5, 0.8)(t), 0, 0])},
        "body": {"position": add(lambda t: [0, 1.5 * e(t), 0]), "rotation": add(lambda t: [-6 * e(t), 0, 0])}})
    # Tail sweep: a long lazy sweep of the tail across the perch and back, the fin flicking at the end.
    e = env(L, 0.15, 0.25)
    mods = {}
    for i, n in enumerate(tails):
        mods[n] = {"rotation": add(lambda t, i=i: [0, (6 + 2.2 * i) * e(t) * math.sin(TAU * t / L * 1.5 - 0.35 * i), 0])}
    mods["head"] = {"rotation": add(lambda t: [0, -10 * e(t) * math.sin(TAU * t / L * 1.5), 0])}
    clips["perch_tail_sweep"] = over(perch, L, mods)
    # Roar (at its perch, a calm one): rears up, wings half open, a long roar to the sky; then settles.
    L = 3.0
    e = env(L, 0.2, 0.35)
    clips["perch_roar"] = over(perch, L, {
        "body": {"rotation": add(lambda t: [-16 * e(t), 0, 0]), "position": add(lambda t: [0, 3 * e(t), 0])},
        "chest": {"scale": mul(lambda t: [1 + 0.06 * e(t), 1 + 0.06 * e(t), 1])},
        "neck_1": {"rotation": add(lambda t: [-14 * e(t), 0, 0])},
        "neck_2": {"rotation": add(lambda t: [-10 * e(t), 0, 0])},
        "neck_3": {"rotation": add(lambda t: [-8 * e(t), 0, 0])},
        "head": {"rotation": add(lambda t: [-22 * e(t) + 2 * e(t) * sn(0.2, t), 0, 0])},
        "jaw": {"rotation": add(lambda t: [44 * e(t), 0, 0])},
        "wing_arm_right": {"rotation": toward([-30, 40, 34], lambda t: 0.6 * e(t))},
        "wing_arm_left": {"rotation": toward([-30, -40, -34], lambda t: 0.6 * e(t))},
        "foreleg_upper_right": {"rotation": add(lambda t: [-24 * e(t), 0, 0])},
        "foreleg_upper_left": {"rotation": add(lambda t: [-24 * e(t), 0, 0])}}, loop=False, steps=48)
    return m, clips


def main():
    for gen in (keeper, drifter, the_first, hollow, peeled, mote, shellless, lith, brewer, ingestor, seam_crawler, tear_cube, dragon):
        model, clips = gen()
        write(model, clips)


if __name__ == "__main__":
    main()
