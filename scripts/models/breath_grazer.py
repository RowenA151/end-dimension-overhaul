#!/usr/bin/env python3
"""The Breath Grazer's generated clips (animation pass), over its hand-made Blockbench clips (v5).

Usage: python3 scripts/models/breath_grazer.py
The v5 clips (idle, idle_peek, drift, rest_drift, feed, turn_left, turn_right, startled, flee, pop_*, hurt, death) are
hand-made and kept as they are; every clip below is (re)written each run. Conventions (animation JSON, as the hand-made
clips): +X pitches a bone nose-down (so a bone pointing back lifts its tip), +Y turns it to the creature's right, +Z
rolls its right side up (a left wing rises on -Z, a right wing on +Z), positions in model pixels, the front toward -z.

Who it is: a placid, dreamy herd grazer of the breath clouds, a soft balloon of a body slung under small wings, three
orbs trailing on tethers. Nothing about it is quick except its fright. So: slow, heavy wingbeats with the downstroke
quicker than the recovery, the body heaving up a beat behind each downstroke, tethers and tail a beat behind that, and
idles that are lazy (a yawning stretch, preening an orb, lolling over on its side).
"""
import math

from animlib import TAU, add, base_of, bump, env, fresh, mul, over, sn, write
from posekit import arrive, check_loop, clip, merge, pos, rot, scl, settle, ss, sst, window

M = "breath_grazer"
TETHERS = [("tether_left_a", "tether_left_b", "sac_left"), ("tether_right_a", "tether_right_b", "sac_right"),
           ("tether_top_a", "tether_top_b", "sac_top")]


def stroke(p, down=0.42):
    """One wingbeat at phase p (cycles): +1 at the top, -1 at the bottom. The downstroke takes `down` of the cycle
    (the power stroke is quicker than the recovery); smooth at both turns."""
    p %= 1.0
    if p < down:
        return math.cos(math.pi * p / down)
    return -math.cos(math.pi * (p - down) / (1 - down))


def wings(L, amp, base=0.0, tip=0.6, sweep=0.0, beats=1, lag=0.11, skew=0.035):
    """Both wings beating `beats` times per clip: rise on +stroke (left -Z, right +Z), tips a beat behind, swept forward
    on the downstroke and back on the recovery. The right wing runs `skew` of a cycle behind and 4% weaker: never lockstep."""
    def w(side, ph, a):
        sgn = -1 if side == "left" else 1
        return {
            "wing_" + side: {"rotation": lambda t: [0, -sgn * sweep * math.sin(TAU * (beats * t / L - ph) + 0.6),
                                                    sgn * (base + a * stroke(beats * t / L - ph))]},
            "wing_%s_tip" % side: {"rotation": lambda t: [0, 0, sgn * tip * a * stroke(beats * t / L - ph - lag)]}}
    out = w("left", 0.0, amp)
    out.update(w("right", skew, amp * 0.96))
    return out


def heave(L, beats, rise, pitch, lag=0.30):
    """The body lifting a beat after each downstroke (+y), and nodding nose-down as it does."""
    return lambda t: math.sin(TAU * (beats * t / L - lag))


def tethers(L, amp, beats=1, stream=0.0, bob=0.0, lag=0.9, scale=0.03):
    """The three orbs on their tethers swing after the body, each link and each tether a little behind the last.
    `stream`: degrees the tethers lie back (negative X flattens them behind); `bob`: their pitch with each wingbeat."""
    out = {}
    for k, (a, b, sac) in enumerate(TETHERS):
        ph = 0.8 * k + 0.3
        side = (1, -1, 0)[k]
        out[a] = {"rotation": lambda t, ph=ph, side=side: [stream + bob * math.sin(TAU * beats * t / L - ph - 1.2) + amp * math.sin(TAU * t / L + ph),
                                                           amp * 0.6 * side * math.sin(TAU * t / L + ph + 0.7), 0]}
        out[b] = {"rotation": lambda t, ph=ph: [stream * 0.4 + bob * 1.3 * math.sin(TAU * beats * t / L - ph - 1.2 - lag) + amp * 0.8 * math.sin(TAU * t / L + ph - lag),
                                                0, amp * 0.4 * math.sin(TAU * t / L + ph - 0.5)]}
        out[sac] = {"scale": lambda t, ph=ph: [1 + scale * math.sin(TAU * t / L * 2 + ph)] * 3}
    return out


def tail(L, pitch0, amp, yaw=0.0, beats=1, lag=1.1):
    return {"tail": {"rotation": lambda t: [pitch0 + amp * math.sin(TAU * beats * t / L - lag), yaw * math.sin(TAU * t / L), 0]},
            "tail_end": {"rotation": lambda t: [pitch0 * 0.6 + amp * 1.5 * math.sin(TAU * beats * t / L - lag - 0.9),
                                                yaw * 1.4 * math.sin(TAU * t / L - 0.8), 0]}}


# ------------------------------------------------------------------ locomotion
def cruise():
    """Flying at speed (~3.5 blocks/s; the game scales the clip to its speed): leaned in, one strong slow beat per
    1.2 s, the body heaving up after each downstroke, the head held steady against it, tail and orbs streaming back."""
    L = 1.2
    h = heave(L, 1, 1, 1)
    b = {"body": {"rotation": lambda t: [8 + 2.0 * h(t + 0.1), 0, 0.8 * sn(2 * L, t)], "position": lambda t: [0, 0.8 * h(t), 0]},
         "head": {"rotation": lambda t: [-5 - 1.6 * h(t + 0.1) + 1.2 * sn(L, t, -2.0), 0, -0.6 * sn(2 * L, t)]},
         "mouth": {"scale": lambda t: [1.0, 1.0, 1.04 + 0.04 * sn(L, t, -1.0)]},
         "lid": {"rotation": lambda t: [2, 0, 0]}}
    b.update(wings(L, 27, base=3, tip=0.7, sweep=5))
    b.update(tail(L, -5, 4, yaw=2))
    b.update(tethers(L, 2.5, stream=-12, bob=4))
    return over_rest(L, b)


def swoop():
    """The dive on a flower: nose down hard, wings half folded and swept back, trembling in the rush of air; the tail and
    orbs stream straight out behind."""
    L = 0.8
    shiver = lambda t, ph=0.0: math.sin(TAU * t / L * 4 + ph)
    b = {"body": {"rotation": lambda t: [32 + 1.5 * sn(L, t), 0, 1.2 * sn(L, t, 0.5)]},
         "head": {"rotation": lambda t: [-12 + 1.0 * sn(L, t, -0.8), 0, 0]},
         "mouth": {"scale": lambda t: [1.08, 1.08, 1.14 + 0.03 * shiver(t)]},
         "lid": {"rotation": lambda t: [6, 0, 0]},
         "wing_left": {"rotation": lambda t: [0, -26, 16 + 2.5 * shiver(t)]},
         "wing_right": {"rotation": lambda t: [0, 27, -15 - 2.5 * shiver(t, 0.7)]},
         "wing_left_tip": {"rotation": lambda t: [0, 0, 22 + 3 * shiver(t, -1.0)]},
         "wing_right_tip": {"rotation": lambda t: [0, 0, -21 - 3 * shiver(t, -0.3)]}}
    b.update(tail(L, -16, 3, yaw=1.5, beats=2))
    b.update(tethers(L, 2, beats=2, stream=-30, bob=2))
    return over_rest(L, b)


def rise():
    """Climbing back to cruising height: nose up, big slow power strokes, the body surging up a beat after each one,
    tail and orbs hanging back below it."""
    L = 1.0
    h = heave(L, 1, 1, 1)
    b = {"body": {"rotation": lambda t: [-15 + 3 * h(t + 0.05), 0, 0], "position": lambda t: [0, 1.3 * h(t), 0]},
         "head": {"rotation": lambda t: [9 - 2 * h(t + 0.1), 0, 0]},
         "lid": {"rotation": lambda t: [0, 0, 0]}}
    b.update(wings(L, 34, base=7, tip=0.75, sweep=7))
    b.update(tail(L, 10, 5))
    b.update(tethers(L, 3, stream=12, bob=6))
    return over_rest(L, b)


def graze():
    """Hanging nose-down over the flower: the head dips and the mouth works in a slow rhythm, the wings scull small
    beats (left and right out of step) to hold it there, the tail swings to keep balance."""
    L = 1.6
    bite = lambda t: max(0.0, math.sin(TAU * t / L * 2)) ** 1.5
    b = {"body": {"rotation": lambda t: [16 + 2 * sn(L, t), 0, 1.2 * sn(L, t, 1.1)], "position": lambda t: [0, -1.0 + 0.5 * sn(L, t), 0]},
         "head": {"rotation": lambda t: [12 + 9 * bite(t), 2.5 * sn(L, t), 1.5 * sn(L, t, 0.4)]},
         "mouth": {"scale": lambda t: [1 + 0.22 * bite(t), 1 + 0.2 * bite(t), 1.1 + 0.3 * bite(t)]},
         "lid": {"rotation": lambda t: [5 + 3 * bite(t), 0, 0]}}
    b.update(wings(L, 8, base=6, tip=0.8, beats=2, skew=0.12))
    b.update(tail(L, -8, 3, yaw=5))
    b.update(tethers(L, 4, bob=1.5))
    return over_rest(L, b)


def over_rest(L, b, loop=True):
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()}, loop=loop,
                 steps=max(24, int(round(L * 30))))


# ------------------------------------------------------------------ idle variations (over the hand-made idle)
# Each is 12 s (three of the base idle's 4 s loops), its gesture over by 8.5 s: the game holds an idle pick for a slot of
# 10 s (config animation.idleSlotTicks), so a slot never ends part way through a gesture, and never starts it twice.
IDLE_LEN = 12.0
DENSE = int(IDLE_LEN * 30)  # 30 keys a second: the trembles and nibbles run at up to 7 Hz
def idle_stretch(idle):
    """A big lazy stretch and yawn: it sinks and folds its wings in (anticipation), then spreads them up and out as far as
    they go, trembling, the tail curling up, head thrown back and mouth gaping, eyes shut; lets go with a droop past rest
    and a shake that runs out along the tethers."""
    L = IDLE_LEN
    dip = bump(1.5, 0.55)
    reach = env(L, 0.10, 0.30, start=1.7, end=5.1)
    right = env(L, 0.12, 0.30, start=1.85, end=5.2)  # the right wing a beat behind
    yawn = env(L, 0.25, 0.35, start=2.4, end=4.6)
    droop = bump(5.35, 0.45)
    shake = lambda t: math.exp(-max(0.0, t - 5.5) * 2.2) * math.sin(TAU * (t - 5.5) * 3.2) if t > 5.5 else 0.0
    trem = lambda t, ph=0.0: 1.2 * math.sin(TAU * t * 7 + ph)
    return over(idle, L, {
        "body": {"position": add(lambda t: [0, -1.0 * dip(t) + 0.6 * reach(t), 0]),
                 "rotation": add(lambda t: [3 * dip(t) - 5 * reach(t), 0, 4 * shake(t)])},
        "head": {"rotation": add(lambda t: [6 * dip(t) - 16 * yawn(t), 0, 3 * yawn(t) - 3 * shake(t)])},
        "mouth": {"scale": mul(lambda t: [1 + 0.25 * yawn(t), 1 + 0.45 * yawn(t), 1 + 0.35 * yawn(t)])},
        "lid": {"rotation": add(lambda t: [10 * yawn(t), 0, 0])},
        "wing_left": {"rotation": add(lambda t: [0, 6 * dip(t) - 8 * reach(t), 10 * dip(t) - (38 + trem(t)) * reach(t) + 6 * droop(t)])},
        "wing_right": {"rotation": add(lambda t: [0, -6 * dip(t) + 8 * right(t), -10 * dip(t) + (36 + trem(t, 1.3)) * right(t) - 6 * droop(t)])},
        "wing_left_tip": {"rotation": add(lambda t: [0, 0, 6 * dip(t) - 18 * reach(t) + 5 * droop(t)])},
        "wing_right_tip": {"rotation": add(lambda t: [0, 0, -6 * dip(t) + 17 * right(t) - 5 * droop(t)])},
        "tail": {"rotation": add(lambda t: [-4 * dip(t) + 10 * reach(t), 0, 0])},
        "tail_end": {"rotation": add(lambda t: [-4 * dip(t) + 16 * reach(t) + 6 * shake(t - 0.15), 0, 0])},
        "tether_left_a": {"rotation": add(lambda t: [5 * shake(t - 0.1), 3 * reach(t), 0])},
        "tether_right_a": {"rotation": add(lambda t: [5 * shake(t - 0.2), -3 * right(t), 0])},
        "tether_top_a": {"rotation": add(lambda t: [6 * shake(t - 0.15) - 4 * reach(t), 0, 0])},
        "tether_left_b": {"rotation": add(lambda t: [7 * shake(t - 0.3), 0, 0])},
        "tether_right_b": {"rotation": add(lambda t: [7 * shake(t - 0.4), 0, 0])},
        "tether_top_b": {"rotation": add(lambda t: [8 * shake(t - 0.35), 0, 0])}}, steps=DENSE)


def idle_preen(idle):
    """Preening an orb: the head swings round and down to its left orb, which it tugs forward on its tether and nibbles
    (the orb squashing under each nip); a glance up halfway, as if it heard something, then back to work."""
    L = IDLE_LEN
    turn = env(L, 0.22, 0.25, start=0.6, end=7.0)
    nibble = lambda t: max(0.0, math.sin(TAU * t * 1.6)) ** 2 * (1 - bump(4.1, 0.6)(t))
    glance = bump(4.1, 0.55)
    return over(idle, L, {
        "body": {"rotation": add(lambda t: [2 * turn(t), 10 * turn(t), 5 * turn(t)])},
        "head": {"rotation": add(lambda t: [(16 + 5 * nibble(t)) * turn(t) - 18 * glance(t), -(34 - 10 * glance(t)) * turn(t), -10 * turn(t)])},
        "mouth": {"scale": mul(lambda t: [1 + 0.12 * nibble(t) * turn(t), 1 + 0.2 * nibble(t) * turn(t), 1 + 0.15 * nibble(t) * turn(t)])},
        "lid": {"rotation": add(lambda t: [6 * turn(t) - 8 * glance(t), 0, 0])},
        "tether_left_a": {"rotation": add(lambda t: [-6 * turn(t), 26 * turn(t), 0])},
        "tether_left_b": {"rotation": add(lambda t: [-8 * turn(t) + 3 * nibble(t) * turn(t), 14 * turn(t), 0])},
        "sac_left": {"scale": mul(lambda t: [1 + 0.06 * nibble(t) * turn(t), 1 - 0.08 * nibble(t) * turn(t), 1 + 0.06 * nibble(t) * turn(t)])},
        "wing_left": {"rotation": add(lambda t: [0, 0, 6 * turn(t)])},
        "wing_right": {"rotation": add(lambda t: [0, 0, 4 * turn(t)])},
        "tail": {"rotation": add(lambda t: [0, -8 * turn(t), 0])},
        "tail_end": {"rotation": add(lambda t: [0, -10 * turn(t), 0])}}, steps=DENSE)


def idle_loll(idle):
    """Lolling: it lets itself roll lazily over onto its right side and hangs there, the high wing sculling slowly and the
    low one hanging, its head righting itself to keep level; then it rolls back past upright and settles."""
    L = IDLE_LEN
    roll = env(L, 0.28, 0.25, start=0.5, end=6.4)
    back = bump(6.8, 0.6)  # the overshoot past upright
    scull = lambda t: math.sin(TAU * t / 1.6)
    return over(idle, L, {
        "body": {"rotation": add(lambda t: [0, 4 * roll(t), -30 * roll(t) + 6 * back(t)]),
                 "position": add(lambda t: [0, -0.8 * roll(t), 0])},
        "head": {"rotation": add(lambda t: [-4 * roll(t), -6 * roll(t), 22 * roll(t) - 4 * back(t)])},
        "lid": {"rotation": add(lambda t: [5 * roll(t), 0, 0])},
        "wing_left": {"rotation": add(lambda t: [0, 0, -10 * roll(t) * (0.6 + 0.4 * scull(t)) + 3 * back(t)])},
        "wing_left_tip": {"rotation": add(lambda t: [0, 0, -8 * roll(t) * scull(t - 0.2)])},
        "wing_right": {"rotation": add(lambda t: [0, 0, -14 * roll(t) - 3 * back(t)])},
        "wing_right_tip": {"rotation": add(lambda t: [0, 0, -10 * roll(t)])},
        "tail": {"rotation": add(lambda t: [0, 8 * roll(t), 6 * roll(t)])},
        "tail_end": {"rotation": add(lambda t: [4 * roll(t), 12 * roll(t), 0])},
        "tether_left_a": {"rotation": add(lambda t: [0, 0, 18 * roll(t) - 5 * back(t)])},
        "tether_right_a": {"rotation": add(lambda t: [0, 0, 14 * roll(t) - 4 * back(t)])},
        "tether_top_a": {"rotation": add(lambda t: [0, 0, 24 * roll(t) - 6 * back(t)])},
        "tether_top_b": {"rotation": add(lambda t: [0, 0, 8 * roll(t) - 4 * back(t - 0.2)])}}, steps=DENSE)


# ------------------------------------------------------------------ actions
def exhale():
    """A feeding Grazer breathing out a fresh cloud: a long swelling in-breath (body and orbs fill, head lifts, mouth
    shut), a held beat, then a slow heavy out-breath through the gaping mouth, head pushed forward, body sagging below
    its size before it fills back to normal."""
    L = 2.6
    inhale = env(L, 0.9, 0.1, start=0.0, end=1.15)
    out = env(L, 0.15, 0.55, start=1.05, end=2.5)
    sag = bump(2.0, 0.45)
    b = {"body": {"scale": lambda t: [1 + 0.07 * inhale(t) - 0.04 * sag(t), 1 + 0.05 * inhale(t) - 0.03 * sag(t), 1 + 0.06 * inhale(t) - 0.03 * sag(t)],
                  "rotation": lambda t: [-5 * inhale(t) + 6 * out(t), 0, 0]},
         "head": {"rotation": lambda t: [-10 * inhale(t) + 8 * out(t), 0, 0], "position": lambda t: [0, 0, -1.0 * out(t)]},
         "mouth": {"scale": lambda t: [1 - 0.15 * inhale(t) + 0.3 * out(t), 1 - 0.2 * inhale(t) + 0.5 * out(t), 1 + 0.6 * out(t)]},
         "breath_wisps": {"scale": lambda t: [1 + 1.2 * out(t)] * 3, "position": lambda t: [0, 0, -3 * out(t)]},
         "lid": {"rotation": lambda t: [-6 * inhale(t) + 7 * out(t), 0, 0]}}
    for i, sac in enumerate(("sac_left", "sac_right", "sac_top")):
        b[sac] = {"scale": lambda t, i=i: [1 + 0.1 * inhale(t - 0.08 * i) - 0.05 * sag(t)] * 3}
    return over_rest(L, b, loop=False)


def breed():
    """A happy loop-the-loop wobble, wings fluttering, orbs swelling (T10)."""
    L = 1.6
    e = env(L, 0.2, 0.3)
    b = {"body": {"rotation": lambda t: [-12 * e(t) * sn(L, t), 0, 10 * e(t) * sn(L / 2, t)],
                  "position": lambda t: [0, 2.0 * e(t) * sn(L * 2, t), 0]},
         "head": {"rotation": lambda t: [-6 * e(t), 8 * e(t) * sn(L / 2, t), 0]},
         "lid": {"rotation": lambda t: [-4 * e(t), 0, 0]}}
    for sac in ("sac_left", "sac_right", "sac_top"):
        b[sac] = {"scale": lambda t: [1 + 0.15 * e(t) * (0.5 + 0.5 * sn(L / 3, t))] * 3}
    for k, v in wings(L, 20, beats=4).items():
        f = v["rotation"]
        b[k] = {"rotation": lambda t, f=f: [x * e(t) for x in f(t)]}
    return over_rest(L, b, loop=False)


def orb_flinch():
    """Orb-pop flinch: the whole body jerks away and shudders (root only, over the orb's own pop clip) (T10)."""
    L = 0.6
    e = env(L, 0.08, 0.6)
    return over_rest(L, {"root": {"rotation": lambda t: [-10 * e(t), 0, 6 * e(t) * sn(L / 4, t)],
                                  "position": lambda t: [0, 1.5 * e(t), 1.0 * e(t)]}}, loop=False)


# ------------------------------------------------------------------ moods
# Pose functions (posekit): a one-shot is the idle's first pose plus a gesture that starts and ends at nothing. It sleeps,
# hides and plays in the air: nothing here touches the ground. Its blinks and breath are the life layer's (GrazerLife),
# so asleep it is the heavy lid that comes down over its eyes, not the eyes that close.
DL = 6.0
SACS = ("sac_left", "sac_right", "sac_top")
SIDE = {"left": 1, "right": -1, "top": 0}


def rest_pose(idle):
    out = {}
    for (bone, ch) in idle.tracks:
        out.setdefault(bone, {})[ch] = idle.at(bone, ch, 0.0)
    return out


def fins(p, up=0.0, back=0.0, tip=0.0, up_r=None, back_r=None, tip_r=None):
    """Both fins raised by `up`, swept back by `back`, their tips raised by `tip` (_r: the right one's, if not the same)."""
    r = lambda v, l: l if v is None else v
    rot(p, "wing_left", 0, -back, -up)
    rot(p, "wing_right", 0, r(back_r, back), r(up_r, up))
    rot(p, "wing_left_tip", 0, 0, -tip)
    rot(p, "wing_right_tip", 0, 0, r(tip_r, tip))


def bud(p, which, lift=0.0, yaw=0.0, roll=0.0, end=0.6, end_yaw=0.6):
    """A bud's tether lifted (+) or drooped (-), swung outward by yaw and rolled; its outer half bends by `end` of that."""
    s = SIDE[which] or 1
    rot(p, "tether_%s_a" % which, lift, -s * yaw, roll)
    rot(p, "tether_%s_b" % which, lift * end, -s * yaw * end_yaw, roll * 0.5)


def lid(p, down):
    """The heavy brow: 1 brings it right down over the eyes, below 0 lifts it."""
    rot(p, "lid", 9.6 * down if down > 0 else 7 * down, 0, 0)
    pos(p, "lid", 0, -1.1 * max(0.0, down), -1.0 * max(0.0, down))


def asleep(idle, t, L=DL):
    p = rest_pose(idle)
    b, late, later = sn(L, t), sn(L, t, -0.8), sn(L, t, -1.7)
    pos(p, "body", 0, -3.4 + 1.1 * b, 0)
    rot(p, "body", 5.5 + 1.8 * late, 0, 5 + 2.2 * sn(L, t, 0.7))
    rot(p, "head", 13 + 3.0 * late, 5, -3 + 1.5 * later)
    lid(p, 1.0)
    # fins folded back along its sides, lifting a little on each breath
    fins(p, -8 + 4 * late, 52, -14 + 5 * later, -10 + 4 * sn(L, t, -1.1), 48, -12 + 5 * sn(L, t, -2.0))
    bud(p, "left", -40 + 4 * late, 3 + 3 * later, 0, 0.30)
    bud(p, "right", -36 + 4 * later, 5 + 3 * b, 0, 0.40)
    bud(p, "top", -54 + 5 * sn(L, t, -1.3), 5 * sn(L, t, 0.4), 0, 0.45)
    for i, sac in enumerate(SACS):
        k = 0.92 + 0.04 * sn(L, t, -0.6 - 0.5 * i)
        scl(p, sac, k, k, k)
    rot(p, "tail", -11 + 2.5 * late, 7 + 4 * later, 0)
    rot(p, "tail_end", -13 + 3.5 * later, 11 + 5 * sn(L, t, -2.4), 0)
    puff = max(0.0, sn(L, t, -2.4)) ** 2
    scl(p, "mouth", 0.92 + 0.08 * puff, 0.80 + 0.20 * puff, 1.0)
    scl(p, "breath_wisps", 0.7 + 0.5 * puff, 0.7 + 0.5 * puff, 0.7 + 0.5 * puff)
    return p


def doze(idle):
    """Asleep on the air: sunk low, listing a little to one side, fins folded back, lid down, the buds hanging limp off
    its tail; a long slow breath lifts and lowers it and leaves it in a wisp."""
    return clip(DL, lambda t: asleep(idle, t), fps=12)


def blend_in(a, b, w):
    return merge(a, b, weights=[1 - w, w])


def doze_in(idle):
    """A vast yawn, one slack wingbeat, and it lets go: it sinks in a slow half swing, its fins folding, then its buds
    wilting one after another."""
    L = 2.0
    r, d = rest_pose(idle), asleep(idle, 0.0)
    buds = {b: i for i, n in enumerate(("top", "left", "right")) for b in ("tether_%s_a" % n, "tether_%s_b" % n, "sac_" + n)}

    def f(t):
        w = sst(0.75, 1.8, t)
        p = {}
        for bone in set(r) | set(d):
            wb = w
            if bone in buds:
                k = buds[bone]
                wb = arrive(t, 0.85 + 0.13 * k, 1.45 + 0.13 * k, 0.12, 1.6, 6.0) if t < 1.85 else 1.0
                wb += (1 - wb) * sst(1.6, 1.9, t)
            elif bone.startswith("wing"):
                wb = sst(0.7, 1.45, t)
            p.update(blend_in({bone: r.get(bone, {})}, {bone: d.get(bone, {})}, wb))
        yawn = window(t, 0.08, 0.5, 0.72, 1.0)
        flap = window(t, 0.05, 0.4, 0.55, 0.85)
        sway = math.sin(math.pi * ss(0.8, 2.0, t)) * math.sin(TAU * ss(0.8, 2.0, t))
        rot(p, "head", -20 * yawn, 0, 5 * yawn)
        scl(p, "mouth", 1 + 0.16 * yawn, 1 + 0.42 * yawn, 1 + 0.35 * yawn)
        lid(p, 0.7 * window(t, 0.2, 0.5, 0.75, 0.95))
        fins(p, 26 * flap, -8 * flap, 20 * window(t, 0.14, 0.5, 0.62, 0.95))
        pos(p, "body", 2.0 * sway, 1.6 * window(t, 0.2, 0.6, 0.7, 1.1), 0)
        rot(p, "body", -6 * yawn, 0, 9 * sway)
        rot(p, "tail", 8 * yawn, -8 * sway, 0)
        rot(p, "tail_end", 10 * yawn, -14 * sway, 0)
        return p
    return clip(L, f, loop="hold", fps=30)


def wake(idle):
    """It wakes with a start: buds fly up, fins snap open and beat once, hard, and it surges up past its height, then
    shakes itself from head to tail and settles."""
    L = 1.6
    r, d = rest_pose(idle), asleep(idle, 0.0)

    def f(t):
        out = 1 - sst(1.4, 1.6, t)
        p = {}
        for bone in set(r) | set(d):
            k = ss(0.0, 0.16, t) if bone == "lid" else ss(0.03, 0.32, t) if bone.startswith("wing") else sst(0.08, 0.6, t)
            p.update(blend_in({bone: d.get(bone, {})}, {bone: r.get(bone, {})}, k))
        up = window(t, 0.04, 0.26, 0.3, 0.46)
        down = window(t, 0.34, 0.5, 0.56, 0.86)
        surge = window(t, 0.4, 0.66, 0.74, 1.15)
        shake = lambda dt=0.0: window(t - dt, 0.78, 0.9, 1.05, 1.4) * math.sin(TAU * (t - dt - 0.78) / 0.22) * out
        fins(p, 42 * up - 34 * down, -6 * up + 10 * down, 14 * up - 26 * window(t, 0.4, 0.56, 0.62, 0.92),
             39 * up - 32 * down, -5 * up + 10 * down, 12 * up - 24 * window(t, 0.42, 0.58, 0.64, 0.94))
        lid(p, -0.9 * window(t, 0.04, 0.14, 0.4, 0.7))
        pos(p, "body", 0, 3.4 * surge, 0)
        rot(p, "body", -9 * surge + 3 * down, 0, 12 * shake())
        rot(p, "head", -12 * window(t, 0.02, 0.12, 0.35, 0.7), 0, -15 * shake(-0.03))
        rot(p, "tail", 0, 11 * shake(0.09), 0)
        rot(p, "tail_end", 0, 17 * shake(0.16), 0)
        pop = settle(t, 0.05, 1.0, 1.7, 3.2) * out
        for i, n in enumerate(("left", "right", "top")):
            bud(p, n, 26 * pop - 9 * surge, 0, 11 * shake(0.10 + 0.05 * i))
        return p
    return clip(L, f, loop=False, fps=40)


def perk(idle):
    """It heard something: head up, lid lifted, buds pricked up straight and fins spread and held; stock still; then it
    lets them down."""
    r = rest_pose(idle)

    def f(t):
        let = 1 - sst(0.37, 0.6, t)
        k = (ss(0.0, 0.07, t) + 0.24 * settle(t, 0.07, 1.0, 5.0, 13.0)) * let
        late = lambda d: (ss(d, d + 0.08, t) + 0.3 * settle(t, d + 0.08, 1.0, 5.0, 12.0)) * (1 - sst(0.4, 0.6, t))
        p = merge(r)
        rot(p, "head", -13 * k, 12 * k, 5 * k)
        rot(p, "body", -5 * k, 4 * k, 0)
        pos(p, "body", 0, 1.3 * k, 0)
        lid(p, -1.0 * k)
        fins(p, 24 * k, -7 * k, 18 * late(0.02), 21 * k, -6 * k, 15 * late(0.03))
        bud(p, "left", 24 * late(0.0), 5 * k, 0, 0.7)
        bud(p, "right", 21 * late(0.03), 5 * k, 0, 0.7)
        bud(p, "top", 27 * late(0.015), 0, 0, 0.7)
        rot(p, "tail", 9 * k, 0, 0)
        rot(p, "tail_end", 12 * late(0.03), 0, 0)
        return p
    return clip(0.6, f, loop=False, fps=50)


def look_up(idle):
    """Something passes high over it: it sinks back, tips its whole long self up and follows it across from its right to
    its left, rolling under it to keep it in sight, the buds trailing behind the turn; then it levels off."""
    L = 2.5
    r = rest_pose(idle)

    def f(t):
        e = arrive(t, 0.0, 0.55, 0.08, 1.5, 5.0) * (1 - sst(1.9, 2.4, t))
        tr = lambda tt: (-1 + 2 * sst(0.45, 1.75, tt)) * sst(0.1, 0.55, tt) * (1 - sst(1.9, 2.4, tt))
        fade = 1 - sst(2.3, 2.5, t)
        p = merge(r)
        pos(p, "body", 0, -2.4 * e, 1.6 * e)
        rot(p, "body", -20 * e, -13 * tr(t), 11 * tr(t))
        rot(p, "head", -19 * e, -20 * tr(t), 4 * tr(t))
        lid(p, -1.0 * e)
        scull = math.sin(TAU * t / 0.62) * e
        fins(p, 8 * e + 9 * scull, 0, 7 * math.sin(TAU * (t - 0.1) / 0.62) * e, 8 * e - 9 * scull, 0, -7 * math.sin(TAU * (t - 0.1) / 0.62) * e)
        for i, n in enumerate(("left", "right", "top")):
            d = tr(t - 0.14 - 0.05 * i) * fade
            rot(p, "tether_%s_a" % n, 13 * e, 16 * d, -8 * d)
            rot(p, "tether_%s_b" % n, 9 * e, 18 * tr(t - 0.24 - 0.05 * i) * fade, 0)
        rot(p, "tail", 11 * e, 12 * tr(t - 0.1) * fade, 0)
        rot(p, "tail_end", 13 * e, 16 * tr(t - 0.2) * fade, 0)
        return p
    return clip(L, f, loop=False, fps=24)


def cower(idle):
    """Afraid: it draws itself in and sinks, chin down and lid low, fins clamped tight to its flanks, the buds curled
    in over its back and shrunk small; it quivers all over, each part to its own beat, breathing fast."""
    r = rest_pose(idle)

    def f(t):
        sh = lambda ph=0.0: math.sin(TAU * 10 * t + ph)
        h = lambda ph=0.0: math.sin(TAU * 2 * t + ph)
        p = merge(r)
        pos(p, "body", 0.45 * sh(), -4.0 + 0.45 * h() + 0.2 * sh(1.4), 0)
        rot(p, "body", 5, 0, 1.0 * sh(0.7))
        rot(p, "head", 17 + 1.0 * h(-0.6), 1.6 * sh(2.0), 1.4 * sh(0.9))
        pos(p, "head", 0, -0.4, 1.4)
        lid(p, 0.62 + 0.05 * h())
        scl(p, "mouth", 0.8, 0.66 + 0.05 * h(-0.5), 1)
        fins(p, -24 + 2 * sh(0.4), 58, -30 + 3 * sh(1.6), -26 + 2 * sh(2.1), 56, -28 + 3 * sh(3.0))
        bud(p, "left", 112 + 1.6 * sh(1.0), -14, 0, 0.36)
        bud(p, "right", 106 + 1.6 * sh(2.3), -12, 0, 0.42)
        bud(p, "top", 122 + 1.6 * sh(0.2), 0, 0, 0.34)
        for i, sac in enumerate(SACS):
            k = 0.78 + 0.03 * h(-0.8 - 0.4 * i)
            scl(p, sac, k, k, k)
        rot(p, "tail", -15 + 1.2 * sh(1.9), 0, 0)
        rot(p, "tail_end", -24 + 1.6 * sh(2.8), 0, 0)
        return p
    return clip(1.0, f, fps=50)


def greet(idle):
    """To another of the herd: a lift of the chin, a slow deep nod down to it and a smaller one after, the lid dipping
    with it, the buds rising and swaying apart like raised hands and swinging back."""
    r = rest_pose(idle)

    def f(t):
        out = 1 - sst(1.02, 1.2, t)
        lift, nod, two = window(t, 0.0, 0.18, 0.2, 0.42), window(t, 0.2, 0.5, 0.54, 0.8), window(t, 0.74, 0.9, 0.94, 1.18)
        p = merge(r)
        rot(p, "head", -11 * lift + 25 * nod + 13 * two, 0, 6 * nod - 4 * two)
        rot(p, "body", -5 * lift + 11 * window(t, 0.24, 0.55, 0.6, 0.92) + 3 * two, 0, 0)
        pos(p, "body", 0, 0.9 * lift - 1.5 * nod, -1.5 * nod)
        lid(p, 0.8 * nod + 0.3 * two)
        fins(p, 9 * lift - 13 * nod + 11 * two, 5 * nod, 9 * lift - 11 * window(t, 0.28, 0.56, 0.62, 0.9))
        for i, n in enumerate(("left", "right", "top")):
            d = 0.05 * i
            up = window(t, 0.18 + d, 0.5 + d, 0.62 + d, 0.98 + d / 2)
            swing = math.sin(TAU * (t - 0.4 - d) / 0.62) * window(t, 0.4 + d, 0.55 + d, 0.8, 1.15)
            bud(p, n, 30 * up, 15 * up if n != "top" else 0.0, 13 * swing, 0.7)
            k = 1 + 0.10 * up
            scl(p, "sac_" + n, k, k, k)
        rot(p, "tail", 12 * nod, 6 * math.sin(TAU * (t - 0.5) / 0.6) * window(t, 0.45, 0.6, 0.85, 1.15), 0)
        rot(p, "tail_end", 12 * window(t, 0.28, 0.56, 0.62, 0.9) * out, 9 * math.sin(TAU * (t - 0.6) / 0.6) * window(t, 0.5, 0.65, 0.85, 1.16), 0)
        return p
    return clip(1.2, f, loop=False, fps=40)


def play(idle):
    """A barrel roll: it dips and leans the wrong way to wind up, throws itself right round with its fins clapped in and
    its buds flung wide on their tethers, spreads its fins to catch itself, and rocks back to level."""
    L = 2.0
    r = rest_pose(idle)
    A, B = 0.36, 1.22  # the roll

    def turn(t):
        # the wind up runs straight into the roll, and it swings a little past level before it settles
        return -20 * window(t, 0.0, 0.26, 0.28, 0.56) + 360 * sst(A - 0.08, B, t) + 15 * settle(t, B - 0.02, 1.0, 1.5, 4.2) * (1 - sst(1.75, 2.0, t))

    def f(t):
        out = 1 - sst(1.75, 2.0, t)
        a = math.radians(turn(t))
        p = merge(r)
        arc = math.sin(math.pi * ss(A - 0.05, B + 0.1, t))
        dip = window(t, 0.0, 0.24, 0.28, 0.5)
        # the root rolls about the middle of the body (10 px up), not about the ground under it
        rot(p, "root", 0, 0, math.degrees(a))
        pos(p, "root", -10 * math.sin(a), 10 - 10 * math.cos(a) + 6.5 * arc - 2.2 * dip, -2.5 * arc)
        spin = window(t, A, A + 0.24, B - 0.3, B - 0.04)
        catch = window(t, B - 0.16, B + 0.04, B + 0.14, 1.72)
        rot(p, "body", 8 * dip - 9 * spin + 7 * catch, 0, 0)
        rot(p, "head", 9 * dip - 12 * spin + 6 * catch, 0, 14 * dip - 15 * spin)
        lid(p, -0.7 * spin + 0.6 * catch)
        fins(p, 26 * dip - 26 * spin + 30 * catch, 30 * spin - 6 * catch, 14 * dip - 24 * spin + 22 * window(t, B - 0.1, B + 0.1, B + 0.18, 1.78),
             18 * dip - 24 * spin + 27 * catch, 32 * spin - 5 * catch, 10 * dip - 22 * spin + 19 * window(t, B - 0.08, B + 0.12, B + 0.2, 1.8))
        for i, n in enumerate(("left", "right", "top")):
            # flung outward, trailing the turn, then swinging on past when it stops
            w = settle(t, B - 0.06 + 0.05 * i, 1.0, 1.7, 3.2) * out
            late = window(t, A + 0.04, A + 0.3, B - 0.24, B + 0.06)
            bud(p, n, -8 * dip + 12 * late, 26 * late if n != "top" else 0.0, 14 * dip - 34 * late + 30 * w, 0.6)
            k = 1 + 0.07 * late
            scl(p, "sac_" + n, k, k, k)
        rot(p, "tail", 6 * spin, 10 * dip - 12 * spin + 12 * settle(t, B, 1.0, 1.6, 3.5) * out, 0)
        rot(p, "tail_end", 8 * spin, 14 * dip - 20 * spin + 18 * settle(t, B + 0.08, 1.0, 1.6, 3.5) * out, 0)
        scl(p, "mouth", 1 + 0.12 * spin, 1 + 0.22 * spin, 1)
        return p
    return clip(L, f, loop=False, fps=40)


# ------------------------------------------------------------------ provoked: the pack (Rowen 2026-12-22)
def pack(idle):
    """Closing up on whoever struck one of them: head low and thrust forward, brow down, buds bristling up over its back,
    quick hard wingbeats; it bobs like a boxer."""
    L = 0.8
    r = rest_pose(idle)

    def f(t):
        s, late = stroke(t / L), stroke(t / L - 0.12)
        h = sn(L, t, -1.9)
        p = merge(r)
        pos(p, "body", 0, 1.1 * h, -1.0)
        rot(p, "body", 9 + 2 * h, 0, 1.5 * sn(L, t, 0.6))
        rot(p, "head", 6 - 3 * h, 0, 0)
        pos(p, "head", 0, 0, -1.4)
        lid(p, 0.55)
        scl(p, "mouth", 1.06, 0.9 + 0.08 * h, 1.05)
        fins(p, 10 + 30 * s, 4, 20 * late, 10 + 28 * stroke(t / L - 0.04), 4, 19 * stroke(t / L - 0.16))
        bud(p, "left", 34 + 5 * sn(L, t, -2.6), 10, 0, 0.7)
        bud(p, "right", 30 + 5 * sn(L, t, -3.0), 10, 0, 0.7)
        bud(p, "top", 40 + 6 * sn(L, t, -2.8), 0, 0, 0.7)
        rot(p, "tail", 14 + 4 * sn(L, t, -2.4), 0, 0)
        rot(p, "tail_end", 16 + 6 * sn(L, t, -3.2), 0, 0)
        return p
    return clip(L, f, fps=40)


def gaping(idle, t, k, L=0.5):
    """Breathing in with everything it has (k: how far into it): mouth stretched wide, body swollen like a bellows, fins
    braced forward against its own pull, buds dragged forward over its back by the rush; it all judders."""
    sh = lambda ph=0.0: math.sin(TAU * 4 * t / L + ph)
    slow = lambda ph=0.0: sn(L, t, ph)
    p = rest_pose(idle)
    pos(p, "body", 0.25 * k * sh(), 0.6 * k + 0.3 * k * slow(), 1.6 * k)
    rot(p, "body", -5 * k, 0, 0.9 * k * sh(0.8))
    b = 1 + 0.17 * k + 0.03 * k * slow(0.4)
    scl(p, "body", b, b, 1 + 0.08 * k)
    rot(p, "head", 3 * k + 1.2 * k * sh(1.5), 0, 0)
    pos(p, "head", 0, 0, -1.8 * k)
    lid(p, -0.8 * k)
    m = 0.10 * k * sh(0.5)
    scl(p, "mouth", 1 + 0.75 * k + m, 1 + 1.15 * k - m, 1 + 0.35 * k)
    scl(p, "breath_wisps", 1 + 0.9 * k, 1 + 0.9 * k, 1 + 1.2 * k + 0.4 * k * slow())
    fins(p, 16 * k + 2.5 * k * sh(0.3), -30 * k, 14 * k + 4 * k * sh(1.1), 14 * k + 2.5 * k * sh(2.0), -28 * k, 13 * k + 4 * k * sh(2.7))
    bud(p, "left", 52 * k + 4 * k * sh(0.9), 6 * k, 0, 0.8)
    bud(p, "right", 47 * k + 4 * k * sh(2.2), 6 * k, 0, 0.8)
    bud(p, "top", 58 * k + 4 * k * sh(1.6), 0, 0, 0.8)
    for i, sac in enumerate(SACS):
        q = 1 + 0.30 * k + 0.07 * k * slow(-0.9 * i)
        scl(p, sac, q, q, q)
    rot(p, "tail", 18 * k + 2 * k * sh(2.0), 0, 0)
    rot(p, "tail_end", 24 * k + 3 * k * sh(2.9), 0, 0)
    return p


def inhale(idle):
    return clip(0.5, lambda t: gaping(idle, t, 1.0), fps=60)


def swell(idle):
    """The warning (1.4 s; the game fits it to the wind-up): it empties itself, sinking, small and hunched, mouth pinched;
    holds a beat; then rears and opens up, wider and wider, into the breath."""
    L = 1.4
    r = rest_pose(idle)

    def f(t):
        out = window(t, 0.0, 0.32, 0.5, 0.85)
        k = arrive(t, 0.55, 1.25, 0.10, 1.4, 6.0) if t < 1.38 else 1.0
        g = gaping(idle, t + 0.1, max(0.0, k))  # t + 0.1: at 1.4 s it is where the loop starts
        p = blend_in(r, g, min(1.0, ss(0.5, 0.6, t)))
        scl(p, "body", 1 - 0.13 * out, 1 - 0.15 * out, 1 - 0.05 * out)
        pos(p, "body", 0, -2.6 * out, 0.8 * out)
        rot(p, "head", 15 * out, 0, 0)
        scl(p, "mouth", 1 - 0.2 * out, 1 - 0.4 * out, 1)
        lid(p, 0.7 * out)
        fins(p, -26 * out, 22 * out, -14 * out, -24 * out, 20 * out, -13 * out)
        for i, n in enumerate(("left", "right", "top")):
            bud(p, n, -20 * out, 0, 0, 0.5)
            q = 1 - 0.2 * out
            scl(p, "sac_" + n, q, q, q)
        rot(p, "tail", -10 * out, 0, 0)
        return p
    return clip(L, f, loop="hold", fps=40)


def winded(idle):
    """Spent: it hangs low, small and slack, fins and buds drooping, panting with its mouth half open."""
    L = 0.9
    r = rest_pose(idle)

    def f(t):
        h, late = sn(L, t), sn(L, t, -0.9)
        p = merge(r)
        pos(p, "body", 0, -3.6 + 1.1 * h, 0)
        rot(p, "body", 10 + 2 * late, 0, 3 * sn(L, t, 0.5) * 0.5)
        k = 0.95 + 0.055 * h
        scl(p, "body", k, k, 1)
        rot(p, "head", 17 + 5 * late, 0, 4)
        scl(p, "mouth", 1.1 + 0.08 * h, 1.2 + 0.22 * h, 1.05)
        lid(p, 0.75 + 0.1 * late)
        fins(p, -20 + 6 * late, 14, -16 + 8 * sn(L, t, -1.7), -23 + 6 * late, 12, -18 + 8 * sn(L, t, -1.9))
        bud(p, "left", -34 + 4 * late, 0, 0, 0.4)
        bud(p, "right", -30 + 4 * late, 0, 0, 0.45)
        bud(p, "top", -42 + 5 * late, 0, 0, 0.4)
        for i, sac in enumerate(SACS):
            q = 0.86 + 0.04 * sn(L, t, -0.7 * i)
            scl(p, sac, q, q, q)
        rot(p, "tail", -14 + 4 * late, 0, 0)
        rot(p, "tail_end", -16 + 6 * sn(L, t, -1.8), 0, 0)
        return p
    return clip(L, f, fps=40)


def choke(idle):
    """Struck in mid-breath: it gags, bucking on each cough, mouth snapping, buds thrown about."""
    L = 0.6
    r = rest_pose(idle)

    def f(t):
        c = lambda d=0.0: max(0.0, math.sin(TAU * (t - d) / L)) ** 3
        p = merge(r)
        pos(p, "body", 0, -1.2 + 2.4 * c(), 2.2 * c())
        rot(p, "body", 6 - 15 * c(), 0, 7 * sn(L, t, 0.6))
        rot(p, "head", 20 * c(0.06) - 8, 9 * sn(L, t), -8 * sn(L, t, 0.9))
        s = 1 - 0.09 * c() + 0.05 * c(0.2)
        scl(p, "body", s, s, 1)
        scl(p, "mouth", 1 + 0.35 * c(0.05), 0.8 + 0.8 * c(0.05), 1)
        lid(p, 0.9 - 0.5 * c())
        fins(p, 26 * c() - 8, 10, 16 * c(0.05), 20 * c(0.03) - 10, 14, 14 * c(0.08))
        for i, n in enumerate(("left", "right", "top")):
            bud(p, n, -14 + 34 * c(0.08 + 0.03 * i), 0, 10 * sn(L, t, -1.0 - i), 0.7)
        rot(p, "tail", 16 * c(0.1) - 6, 8 * sn(L, t, -1.0), 0)
        rot(p, "tail_end", 20 * c(0.16) - 8, 12 * sn(L, t, -1.7), 0)
        return p
    return clip(L, f, fps=50)


def gulp(idle):
    """It has someone: the mouth snaps shut on them, cheeks bulging, then it spits them out, thrown back by it."""
    L = 0.9
    r = rest_pose(idle)

    def f(t):
        out = 1 - sst(0.7, 0.9, t)
        shut = window(t, 0.0, 0.05, 0.14, 0.22)
        spit = window(t, 0.16, 0.24, 0.32, 0.62)
        p = merge(r)
        rot(p, "head", 12 * shut - 16 * spit, 0, 0)
        pos(p, "head", 0, 0, 2.0 * shut - 3.4 * spit)
        scl(p, "mouth", 1 + 0.35 * shut + 0.5 * spit, 1 - 0.55 * shut + 0.8 * spit, 1 + 0.4 * spit)
        rot(p, "body", 6 * shut - 10 * spit, 0, 0)
        pos(p, "body", 0, 0, -1.5 * shut + 5.0 * window(t, 0.2, 0.32, 0.36, 0.8))
        q = 1 + 0.12 * shut - 0.10 * spit
        scl(p, "body", q, q, 1)
        lid(p, 0.9 * shut)
        fins(p, 34 * spit, -16 * spit, 20 * spit)
        for n in ("left", "right", "top"):
            bud(p, n, 30 * settle(t, 0.22, 1.0, 1.7, 4.0) * out, 0, 0, 0.7)
        return p
    return clip(L, f, loop=False, fps=50)


def rally(idle):
    """The call to the herd: head thrown up, a long bellow with the whole body shaking, buds flung wide."""
    L = 1.1
    r = rest_pose(idle)

    def f(t):
        k = window(t, 0.05, 0.28, 0.75, 1.08)
        sh = lambda ph=0.0: k * math.sin(TAU * 9 * t + ph)
        p = merge(r)
        rot(p, "body", -13 * k, 0, 1.6 * sh())
        pos(p, "body", 0, 1.8 * k, 0)
        rot(p, "head", -20 * k, 0, 2 * sh(1.0))
        scl(p, "mouth", 1 + 0.3 * k, 1 + 0.75 * k + 0.08 * sh(), 1 + 0.3 * k)
        lid(p, 0.4 * k)
        fins(p, 28 * k, -10 * k, 18 * k + 3 * sh(0.5), 26 * k, -9 * k, 17 * k + 3 * sh(1.2))
        bud(p, "left", 26 * k, 18 * k, 0, 0.7)
        bud(p, "right", 24 * k, 18 * k, 0, 0.7)
        bud(p, "top", 34 * k, 0, 0, 0.7)
        rot(p, "tail", 14 * k, 0, 0)
        rot(p, "tail_end", 18 * k, 0, 0)
        return p
    return clip(L, f, loop=False, fps=40)


def main():
    idle = base_of(M, "idle")
    clips = {
        "hover_bob": hover_bob(),
        "cruise": cruise(), "swoop": swoop(), "rise": rise(), "graze": graze(),
        "idle_stretch": idle_stretch(idle), "idle_preen": idle_preen(idle), "idle_loll": idle_loll(idle),
        "exhale": exhale(), "breed": breed(), "orb_flinch": orb_flinch(),
        "doze": doze(idle), "doze_in": doze_in(idle), "wake": wake(idle), "perk": perk(idle), "look_up": look_up(idle),
        "cower": cower(idle), "greet": greet(idle), "play": play(idle),
        "pack": pack(idle), "swell": swell(idle), "inhale": inhale(idle), "winded": winded(idle), "choke": choke(idle),
        "gulp": gulp(idle), "rally": rally(idle),
    }
    for n in ("doze", "cower", "pack", "inhale", "winded", "choke"):
        check_loop(n, clips[n])
    write(M, clips)


def hover_bob():
    """Idle hover (T10, reworked): a slow, deep bob held up by lazy sculling beats, two to each bob, the orbs and tail
    following the bob a beat late."""
    L = 4.0
    b = {"body": {"position": lambda t: [0, 1.6 * sn(L, t), 0], "rotation": lambda t: [2.5 * sn(L, t, 1.2), 0, 1.0 * sn(L * 2, t)]},
         "head": {"rotation": lambda t: [-2.0 * sn(L, t, 1.6), 3.0 * sn(L * 2, t), 0]},
         "lid": {"rotation": lambda t: [1.5 + 1.5 * sn(L, t), 0, 0]}}
    b.update(wings(L, 9, base=3, beats=2, skew=0.06))
    b.update(tail(L, 0, 3.5, yaw=4))
    b.update(tethers(L, 5))
    return over_rest(L, b)


if __name__ == "__main__":
    main()
