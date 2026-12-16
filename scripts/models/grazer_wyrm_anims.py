#!/usr/bin/env python3
"""T10: new GeckoLib clips for the Breath Grazer and the Wyrm, added to their existing animation files.

Usage: python3 scripts/models/grazer_wyrm_anims.py
Every existing clip is kept as it is (the game still names them); the clips below are (re)written each run. Clips are
sampled from smooth functions of time, so loops close exactly. Conventions (as the hand-made clips): +X rotation pitches
a bone nose-down, positions are in model pixels, a left wing flaps on -Z and the right on +Z.
"""
import json
import math
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul", "animations")
TAU = 2 * math.pi


def r3(v):
    return [round(x, 3) + 0.0 for x in v]


def channel(fn, length, steps):
    """Keyframes of fn(t) -> [x, y, z] at `steps` even samples over [0, length], catmull-rom between them."""
    out = {}
    for i in range(steps + 1):
        t = length * i / steps
        out["%.4f" % t if i else "0.0"] = {"post": {"vector": r3(fn(t))}, "lerp_mode": "catmullrom"}
    return out


def clip(length, bones, loop=True, steps=24):
    c = {"animation_length": length}
    if loop is True:
        c["loop"] = True
    elif loop == "hold":
        c["loop"] = "hold_on_last_frame"
    c["bones"] = {}
    for bone, chans in bones.items():
        c["bones"][bone] = {k: channel(f, length, steps) for k, f in chans.items()}
    return c


def s(period, phase=0.0):
    return lambda t: math.sin(TAU * t / period + phase)


def env(length, attack=0.15, release=0.35):
    """0 -> 1 -> 0 over a one-shot clip: rises over `attack` of it, falls over the last `release`."""
    def f(t):
        u = t / length
        if u < attack:
            return math.sin(u / attack * math.pi / 2)
        if u > 1 - release:
            return math.sin((1 - u) / release * math.pi / 2)
        return 1.0
    return f


# ------------------------------------------------------------------ Breath Grazer
def grazer():
    clips = {}
    tethers = [("tether_left_a", "tether_left_b", "sac_left", 1), ("tether_right_a", "tether_right_b", "sac_right", -1),
               ("tether_top_a", "tether_top_b", "sac_top", 0)]

    def trailing(L, amp, lag, speed=1.0):
        """The orbs on their tethers sway after the body, each a little behind the one before."""
        out = {}
        for k, (a, b, sac, side) in enumerate(tethers):
            ph = k * 0.9
            out[a] = {"rotation": lambda t, ph=ph, side=side: [amp * math.sin(TAU * t / L * speed + ph), amp * 0.6 * side * math.sin(TAU * t / L * speed + ph + 0.7), 0]}
            out[b] = {"rotation": lambda t, ph=ph: [amp * 0.8 * math.sin(TAU * t / L * speed + ph - lag), 0, amp * 0.4 * math.sin(TAU * t / L * speed + ph)]}
            out[sac] = {"scale": lambda t, ph=ph: [1 + 0.03 * math.sin(TAU * t / L * 2 + ph)] * 3}
        return out

    def wings(L, amp, base=0.0, speed=1.0):
        return {"wing_left": {"rotation": lambda t: [0, 0, -(base + amp * math.sin(TAU * t / L * speed))]},
                "wing_right": {"rotation": lambda t: [0, 0, base + amp * math.sin(TAU * t / L * speed)]},
                "wing_left_tip": {"rotation": lambda t: [0, 0, -(amp * 0.6 * math.sin(TAU * t / L * speed - 0.8))]},
                "wing_right_tip": {"rotation": lambda t: [0, 0, amp * 0.6 * math.sin(TAU * t / L * speed - 0.8)]}}

    # Idle hover: a slow, deep bob, wings sculling, orbs trailing the bob.
    L = 4.0
    b = {"body": {"position": lambda t: [0, 1.6 * math.sin(TAU * t / L), 0], "rotation": lambda t: [2.5 * math.sin(TAU * t / L + 1.2), 0, 1.0 * math.sin(TAU * t / L * 0.5)]},
         "head": {"rotation": lambda t: [-2.0 * math.sin(TAU * t / L + 1.6), 3.0 * math.sin(TAU * t / L * 0.5), 0]},
         "tail": {"rotation": lambda t: [3.0 * math.sin(TAU * t / L + 2.2), 4.0 * math.sin(TAU * t / L * 0.5 + 0.4), 0]},
         "tail_end": {"rotation": lambda t: [4.0 * math.sin(TAU * t / L + 2.8), 5.0 * math.sin(TAU * t / L * 0.5 + 0.9), 0]},
         "lid": {"rotation": lambda t: [1.5 + 1.5 * math.sin(TAU * t / L), 0, 0]}}
    b.update(wings(L, 9, base=3))
    b.update(trailing(L, 5, 0.8))
    clips["hover_bob"] = clip(L, b)

    # Flying cruise: leaned forward, steady strong wing beats, tethers streaming back.
    L = 1.2
    b = {"body": {"rotation": lambda t: [9 + 1.5 * math.sin(TAU * t / L), 0, 0], "position": lambda t: [0, 0.6 * math.sin(TAU * t / L - 0.6), 0]},
         "head": {"rotation": lambda t: [-6 - 1.0 * math.sin(TAU * t / L - 0.4), 0, 0]},
         "tail": {"rotation": lambda t: [-6 + 4 * math.sin(TAU * t / L - 1.0), 0, 0]},
         "tail_end": {"rotation": lambda t: [-4 + 6 * math.sin(TAU * t / L - 1.6), 0, 0]}}
    b.update(wings(L, 26, base=2))
    tr = trailing(L, 4, 1.0)
    for k in ("tether_left_a", "tether_right_a", "tether_top_a"):
        f = tr[k]["rotation"]
        tr[k]["rotation"] = lambda t, f=f: [f(t)[0] - 14, f(t)[1], f(t)[2]]
    b.update(tr)
    clips["cruise"] = clip(L, b)

    # Swoop dive: nose down hard, wings swept back and half folded, a shiver along the tail.
    L = 0.8
    b = {"body": {"rotation": lambda t: [34 + 2 * math.sin(TAU * t / L), 0, 1.5 * math.sin(TAU * t / L * 2)]},
         "head": {"rotation": lambda t: [-10, 0, 0]},
         "mouth": {"scale": lambda t: [1.08, 1.08, 1.12]},
         "tail": {"rotation": lambda t: [-18 + 3 * math.sin(TAU * t / L * 2), 0, 0]},
         "tail_end": {"rotation": lambda t: [-12 + 6 * math.sin(TAU * t / L * 2 - 0.8), 0, 0]},
         "wing_left": {"rotation": lambda t: [0, -28, 16 + 3 * math.sin(TAU * t / L * 2)]},
         "wing_right": {"rotation": lambda t: [0, 28, -16 - 3 * math.sin(TAU * t / L * 2)]},
         "wing_left_tip": {"rotation": lambda t: [0, 0, 22]},
         "wing_right_tip": {"rotation": lambda t: [0, 0, -22]}}
    tr = trailing(L, 3, 0.6, speed=2)
    for k in ("tether_left_a", "tether_right_a", "tether_top_a"):
        f = tr[k]["rotation"]
        tr[k]["rotation"] = lambda t, f=f: [f(t)[0] - 32, f(t)[1], f(t)[2]]
    b.update(tr)
    clips["swoop"] = clip(L, b)

    # Graze: hanging nose-down over the flower, the head dipping and the mouth working.
    L = 1.6
    b = {"body": {"rotation": lambda t: [16 + 2 * math.sin(TAU * t / L), 0, 0], "position": lambda t: [0, -1.0 + 0.5 * math.sin(TAU * t / L), 0]},
         "head": {"rotation": lambda t: [14 + 8 * max(0.0, math.sin(TAU * t / L * 2)), 2 * math.sin(TAU * t / L), 0]},
         "mouth": {"scale": lambda t: [1 + 0.22 * max(0.0, math.sin(TAU * t / L * 2))] * 2 + [1.1 + 0.3 * max(0.0, math.sin(TAU * t / L * 2))]},
         "lid": {"rotation": lambda t: [4, 0, 0]},
         "tail": {"rotation": lambda t: [-8 + 3 * math.sin(TAU * t / L), 5 * math.sin(TAU * t / L * 0.5), 0]},
         "tail_end": {"rotation": lambda t: [-6 + 4 * math.sin(TAU * t / L - 0.7), 6 * math.sin(TAU * t / L * 0.5 - 0.5), 0]}}
    b.update(wings(L, 7, base=6, speed=2))
    b.update(trailing(L, 4, 0.9))
    clips["graze"] = clip(L, b)

    # Rise: nose up, big slow downstrokes lifting it back to cruising height.
    L = 1.0
    b = {"body": {"rotation": lambda t: [-16 + 3 * math.sin(TAU * t / L), 0, 0], "position": lambda t: [0, 1.0 * math.sin(TAU * t / L - 0.5), 0]},
         "head": {"rotation": lambda t: [8, 0, 0]},
         "tail": {"rotation": lambda t: [10 + 4 * math.sin(TAU * t / L - 1.0), 0, 0]},
         "tail_end": {"rotation": lambda t: [8 + 5 * math.sin(TAU * t / L - 1.6), 0, 0]}}
    b.update(wings(L, 32, base=6))
    tr = trailing(L, 4, 1.0)
    for k in ("tether_left_a", "tether_right_a", "tether_top_a"):
        f = tr[k]["rotation"]
        tr[k]["rotation"] = lambda t, f=f: [f(t)[0] + 16, f(t)[1], f(t)[2]]
    b.update(tr)
    clips["rise"] = clip(L, b)

    # Orb-pop flinch: the whole body jerks away and shudders (root only, over the orb's own pop clip).
    L = 0.6
    e = env(L, 0.08, 0.6)
    clips["orb_flinch"] = clip(L, {"root": {"rotation": lambda t: [-10 * e(t), 0, 6 * e(t) * math.sin(TAU * t / L * 4)],
                                            "position": lambda t: [0, 1.5 * e(t), 1.0 * e(t)]}}, loop=False, steps=18)

    # Breed: a happy loop-the-loop wobble, wings fluttering, orbs swelling.
    L = 1.6
    e = env(L, 0.2, 0.3)
    b = {"body": {"rotation": lambda t: [-12 * e(t) * math.sin(TAU * t / L), 0, 10 * e(t) * math.sin(TAU * t / L * 2)],
                  "position": lambda t: [0, 2.0 * e(t) * math.sin(TAU * t / L * 0.5), 0]},
         "head": {"rotation": lambda t: [-6 * e(t), 8 * e(t) * math.sin(TAU * t / L * 2), 0]},
         "lid": {"rotation": lambda t: [-4 * e(t), 0, 0]}}
    for sac in ("sac_left", "sac_right", "sac_top"):
        b[sac] = {"scale": lambda t: [1 + 0.15 * e(t) * (0.5 + 0.5 * math.sin(TAU * t / L * 3))] * 3}
    w = wings(L, 20, speed=4)
    for k in w:
        f = w[k]["rotation"]
        w[k]["rotation"] = lambda t, f=f: [v * e(t) for v in f(t)]
    b.update(w)
    clips["breed"] = clip(L, b, loop=False, steps=32)
    return "breath_grazer", clips


# ------------------------------------------------------------------ Wyrm
def wyrm():
    clips = {}
    body = ["body_%d" % i for i in range(1, 8)]
    legs = ["foreleg_right", "foreleg_left", "hindleg_right", "hindleg_left"]

    def wave(L, amp_y, amp_x=0.0, speed=1.0, lag=0.7, grow=0.15):
        """A travelling wave down the body: each segment turns after the one before, larger toward the tail."""
        out = {}
        for i, bone in enumerate(body + ["tail_tip"]):
            a = 1 + grow * i
            out[bone] = {"rotation": lambda t, i=i, a=a: [amp_x * a * math.sin(TAU * t / L * speed - lag * i + 1.3), amp_y * a * math.sin(TAU * t / L * speed - lag * i), 0]}
        return out

    def tucked(deg):
        return {leg: {"rotation": lambda t: [deg, 0, 0]} for leg in legs}

    # Look around: the head swings slowly one way, holds, then the other, frills lifting.
    L = 3.2
    e = env(L, 0.15, 0.2)
    look = lambda t: 38 * math.sin(TAU * t / L) * e(t)
    clips["look_around"] = clip(L, {
        "neck": {"rotation": lambda t: [-6 * e(t), look(t) * 0.5, 0]},
        "head": {"rotation": lambda t: [-4 * e(t) + 4 * math.sin(TAU * t / L * 2) * e(t), look(t) * 0.6, 6 * math.sin(TAU * t / L) * e(t)]},
        "cheek_frill_right": {"rotation": lambda t: [0, -14 * e(t), 0]},
        "cheek_frill_left": {"rotation": lambda t: [0, 14 * e(t), 0]},
        "whisker_right": {"rotation": lambda t: [0, 8 * math.sin(TAU * t / L * 3) * e(t), 0]},
        "whisker_left": {"rotation": lambda t: [0, -8 * math.sin(TAU * t / L * 3) * e(t), 0]}}, loop=False, steps=32)

    # Stretch: neck and tail pulled long, back arched, legs splayed, jaw wide in a yawn.
    L = 2.6
    e = env(L, 0.35, 0.35)
    b = {"neck": {"rotation": lambda t: [-18 * e(t), 0, 0], "position": lambda t: [0, 0, -1.2 * e(t)]},
         "head": {"rotation": lambda t: [-10 * e(t), 0, 0]},
         "jaw": {"rotation": lambda t: [28 * max(0.0, math.sin(math.pi * min(1.0, t / L * 1.6))) * e(t), 0, 0]},
         "tail_tip": {"rotation": lambda t: [-10 * e(t), 0, 0]}}
    for i, bone in enumerate(body):
        b[bone] = {"rotation": lambda t, i=i: [(-4 if i < 3 else 3) * e(t), 0, 0]}
    for leg, side in (("foreleg_right", -1), ("foreleg_left", 1), ("hindleg_right", -1), ("hindleg_left", 1)):
        b[leg] = {"rotation": lambda t, side=side: [-40 * e(t), 0, side * 25 * e(t)]}
    clips["stretch"] = clip(L, b, loop=False, steps=30)

    # Preen: the neck curls round to nibble along its flank and back scales.
    L = 3.0
    e = env(L, 0.25, 0.25)
    b = {"neck": {"rotation": lambda t: [10 * e(t), 70 * e(t), 0]},
         "head": {"rotation": lambda t: [24 * e(t) + 6 * math.sin(TAU * t / L * 5) * e(t), 40 * e(t), 0]},
         "jaw": {"rotation": lambda t: [8 * max(0.0, math.sin(TAU * t / L * 5)) * e(t), 0, 0]},
         "body_1": {"rotation": lambda t: [0, 18 * e(t), 0]},
         "body_2": {"rotation": lambda t: [0, 12 * e(t), 0]},
         "body_3": {"rotation": lambda t: [0, 6 * e(t), 0]}}
    for i in range(1, 8):
        b["back_scale_%d" % i] = {"rotation": lambda t, i=i: [10 * e(t) * max(0.0, math.sin(TAU * t / L * 5 - i * 0.6)), 0, 0]}
    clips["preen"] = clip(L, b, loop=False, steps=36)

    # Tail flick: a quick whip down the tail.
    L = 0.9
    e = env(L, 0.1, 0.5)
    b = {}
    for i, bone in enumerate(body[3:] + ["tail_tip"]):
        b[bone] = {"rotation": lambda t, i=i: [6 * e(t) * math.sin(TAU * t / L * 2 - i * 0.9), 26 * e(t) * math.sin(TAU * t / L * 2 - i * 0.9), 0]}
    clips["tail_flick"] = clip(L, b, loop=False, steps=20)

    # Curl (T22d: was a flat lump with the tail fin lying on the ground): the thick body coils round in a ring, the
    # thinner tail spirals up over the coil's far side with its fin turned up on edge, and the head lies tucked on top
    # of the coil, chin down, breathing slowly.
    L = 4.0
    CURL_YAW = [0, 55, 55, 52, 46, 42, 40]
    CURL_PITCH = [0, 0, 0, 0, 10, 10, 6]
    CURL_TIP, CURL_NECK, CURL_HEAD = (16, 35, 28), (-12, -55, 0), (32, -35, 0)
    b = {"root": {"position": lambda t: [0, -2.0, 0]}}
    for i, bone in enumerate(body):
        b[bone] = {"rotation": lambda t, i=i: [CURL_PITCH[i] + 1.2 * math.sin(TAU * t / L - i * 0.3), CURL_YAW[i] + 1.0 * math.sin(TAU * t / L - i * 0.3), 0]}
    b["tail_tip"] = {"rotation": lambda t: [CURL_TIP[0], CURL_TIP[1] + 4 * math.sin(TAU * t / L * 0.5), CURL_TIP[2]]}
    b["neck"] = {"rotation": lambda t: list(CURL_NECK)}
    b["head"] = {"rotation": lambda t: [CURL_HEAD[0] + 2 * math.sin(TAU * t / L), CURL_HEAD[1], 0]}
    b["jaw"] = {"rotation": lambda t: [0, 0, 0]}
    for leg in legs:
        b[leg] = {"rotation": lambda t: [-70, 0, 0]}
    for i in range(1, 8):
        b["back_scale_%d" % i] = {"rotation": lambda t, i=i: [-6 + 4 * math.sin(TAU * t / L - i * 0.4), 0, 0]}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, 16, 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -16, 0]}
    clips["curl"] = clip(L, b)

    # Wake: uncoiling from the curl with a shake.
    L = 1.2
    e = lambda t: max(0.0, 1 - t / L)
    b = {"root": {"position": lambda t: [0, -2.0 * e(t), 0]}}
    for i, bone in enumerate(body):
        b[bone] = {"rotation": lambda t, i=i: [CURL_PITCH[i] * e(t), CURL_YAW[i] * e(t) + 10 * math.sin(TAU * t / L * 3 - i * 0.6) * (1 - e(t)) * e(t) * 4, 0]}
    b["tail_tip"] = {"rotation": lambda t: [CURL_TIP[0] * e(t), CURL_TIP[1] * e(t), CURL_TIP[2] * e(t)]}
    b["neck"] = {"rotation": lambda t: [CURL_NECK[0] * e(t), CURL_NECK[1] * e(t), 0]}
    b["head"] = {"rotation": lambda t: [CURL_HEAD[0] * e(t), CURL_HEAD[1] * e(t), 12 * math.sin(TAU * t / L * 4) * e(t)]}
    for leg in legs:
        b[leg] = {"rotation": lambda t: [-70 * e(t), 0, 0]}
    clips["wake"] = clip(L, b, loop=False, steps=24)

    # Anger: a second's warning: it rears back, frills flare, back scales bristle, jaw gapes, a hiss.
    L = 1.0
    e = env(L, 0.2, 0.2)
    b = {"neck": {"rotation": lambda t: [-28 * e(t), 0, 0], "position": lambda t: [0, 1.5 * e(t), 1.0 * e(t)]},
         "head": {"rotation": lambda t: [10 * e(t), 0, 3 * math.sin(TAU * t / L * 6) * e(t)]},
         "jaw": {"rotation": lambda t: [32 * e(t), 0, 0]},
         "throat": {"scale": lambda t: [1 + 0.25 * e(t), 1 + 0.25 * e(t), 1]},
         "cheek_frill_right": {"rotation": lambda t: [0, -40 * e(t), -20 * e(t)]},
         "cheek_frill_left": {"rotation": lambda t: [0, 40 * e(t), 20 * e(t)]},
         "body_1": {"rotation": lambda t: [-8 * e(t), 0, 0]}}
    for i in range(0, 8):
        b["back_scale_%d" % i] = {"rotation": lambda t, i=i: [-30 * e(t) - 4 * math.sin(TAU * t / L * 8 + i) * e(t), 0, 0]}
    for i, bone in enumerate(body[3:] + ["tail_tip"]):
        b[bone] = {"rotation": lambda t, i=i: [0, 14 * e(t) * math.sin(TAU * t / L * 4 - i * 0.8), 0]}
    clips["anger"] = clip(L, b, loop=False, steps=30)

    # Bite: a lunge and snap.
    L = 0.5
    e = env(L, 0.3, 0.5)
    clips["bite"] = clip(L, {"neck": {"rotation": lambda t: [12 * e(t), 0, 0], "position": lambda t: [0, 0, -3 * e(t)]},
                             "head": {"rotation": lambda t: [8 * e(t), 0, 0]},
                             "jaw": {"rotation": lambda t: [36 * math.sin(math.pi * min(1.0, t / (L * 0.6))), 0, 0]}}, loop=False, steps=16)

    # Swoop: nose down, body streamlined in a fast shallow S, legs tucked.
    L = 1.0
    b = wave(L, 8, amp_x=2, speed=1.0, lag=0.6)
    b["root"] = {"rotation": lambda t: [22, 0, 0]}
    b["neck"] = {"rotation": lambda t: [-10, 6 * math.sin(TAU * t / L + 0.6), 0]}
    b["head"] = {"rotation": lambda t: [-6, 0, 0]}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, 22, 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -22, 0]}
    b.update(tucked(-70))
    clips["swoop"] = clip(L, b)

    # Hunt: the angry chase, a tighter, faster swim with the head held low and steady.
    L = 0.9
    b = wave(L, 13, amp_x=3, speed=1.0, lag=0.75)
    b["neck"] = {"rotation": lambda t: [8, -4 * math.sin(TAU * t / L), 0]}
    b["head"] = {"rotation": lambda t: [4, 4 * math.sin(TAU * t / L), 0]}
    b["jaw"] = {"rotation": lambda t: [6 + 4 * math.sin(TAU * t / L * 2), 0, 0]}
    for i in range(0, 8):
        b["back_scale_%d" % i] = {"rotation": lambda t: [-18, 0, 0]}
    b.update(tucked(-50))
    clips["hunt"] = clip(L, b)
    return "wyrm", clips


def main():
    for model, clips in (grazer(), wyrm()):
        path = os.path.join(ROOT, model + ".animation.json")
        with open(path) as f:
            text = f.read()
        data = json.loads(text)
        tabbed = text.startswith("{\n\t")
        anims = data["animations"]
        for name, c in clips.items():
            anims["animation.%s.%s" % (model, name)] = c
        with open(path, "w") as f:
            # Kept in each file's own layout (the Grazer's is tab-indented, the Wyrm's compact).
            if tabbed:
                json.dump(data, f, indent="\t")
                f.write("\n")
            else:
                json.dump(data, f, separators=(",", ":"))
        print(model, "now has", len(anims), "clips")


if __name__ == "__main__":
    main()
