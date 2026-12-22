#!/usr/bin/env python3
"""The Wyrm's generated clips (animation pass; T10's clips moved here from grazer_wyrm_anims.py and reworked).

Usage: python3 scripts/models/wyrm.py
Kept as they are (not written here): burst, shed, fall, hurt (shed only gets its knuckles, see knuckled_kept).
Every clip below is (re)written each run.
Conventions (animation JSON): +X pitches a bone nose-down (a bone pointing back lifts its tip, a leg swings back), +Y
turns it to the creature's right, +Z lifts its right side; positions in model pixels, the head toward -z. A right cheek
frill folds back on +Y, the left on -Y.

Who it is: a lesser wingless draconic swimming through the air of the domains, sinuous and unhurried, passive until
crowded. It flies like an eel swims: one wave from the neck down to the tail tip, growing as it goes, the head held
level against it, whiskers trailing. Its small legs paddle lazily when it dawdles and fold flat when it hurries. It
lands in a ground hollow and coils down to rest, and wakes with a stretch and a shake.
"""
import copy
import math

import serpent_death
from animlib import TAU, add, base_of, bump, env, fresh, load, mul, over, sn, write

M = "wyrm"
BODY = ["body_%d" % i for i in range(1, 8)] + ["tail_tip"]
SCALES = ["back_scale_%d" % i for i in range(0, 8)]
LEGS = [("foreleg_left", "foreleg_foot_left", 0.0), ("foreleg_right", "foreleg_foot_right", 0.5),
        ("hindleg_right", "hindleg_foot_right", 0.25), ("hindleg_left", "hindleg_foot_left", 0.75)]  # a newt's diagonal gait
TUCK = {"foreleg": (58, -36), "hindleg": (68, -30)}  # legs folded back along the belly (as the old hover)


def clip(L, b, loop=True, rate=30):
    """A clip from rest of functions of t only ({bone: {channel: fn(t)}}), sampled `rate` times a second."""
    return fresh(L, {bone: {ch: (lambda f: (lambda t, _b: f(t)))(fn) for ch, fn in chans.items()} for bone, chans in b.items()},
                 loop=loop, steps=max(16, int(round(L * rate))))


def flight(L, amp, beats=1, lag=0.62, grow=0.11, vert=0.18, neck_counter=0.6, scale_flare=6.0, frill_back=0.0,
           paddle=0.0, tuck=1.0, jaw=2.0, bob=0.5, whisk=8.0, throat=0.08):
    """The swimming flight: a travelling wave from the neck to the tail tip, each segment `lag` radians behind the one
    before and `grow` larger, a little vertical wave under it, the neck and head held level against the body, the
    back scales lifting as the crest passes, whiskers trailing; the legs tucked (`tuck` 1) or paddling (`paddle` deg)."""
    w = lambda t, ph=0.0: math.sin(TAU * beats * t / L - ph)
    b = {"root": {"position": lambda t: [0, bob * w(t, 1.5), 0]}}
    for i, bone in enumerate(BODY):
        a = amp * (1 + grow * i) * (0.55 if i == 0 else 1)
        b[bone] = {"rotation": lambda t, i=i, a=a: [vert * a * w(t, lag * i + 1.6), a * w(t, lag * i), 0]}
    b["neck"] = {"rotation": lambda t: [0.3 * vert * amp * w(t, 1.0), -neck_counter * amp * w(t, -0.4), 0]}
    b["head"] = {"rotation": lambda t: [0.15 * amp * w(t, 0.6), -0.35 * amp * w(t, -0.2), 0]}
    b["jaw"] = {"rotation": lambda t: [jaw * (1 + math.sin(TAU * t / L - 0.8)), 0, 0]}
    b["throat"] = {"scale": lambda t: [1, 1 + throat * (0.5 + 0.5 * math.sin(TAU * t / L - 0.8)), 1]}
    for k, s in enumerate(SCALES):
        b[s] = {"rotation": lambda t, k=k: [scale_flare * max(0.0, w(t, lag * max(0, k - 1) + 0.9)), 0, 0]}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, frill_back + 4 * w(t, 1.2), 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -frill_back - 4 * w(t, 1.5), 0]}
    b["whisker_right"] = {"rotation": lambda t: [whisk * w(t, 1.4), 0.6 * whisk * w(t, 2.0), whisk * w(t, 0.9)]}
    b["whisker_left"] = {"rotation": lambda t: [whisk * w(t, 1.7), -0.6 * whisk * w(t, 2.3), -whisk * w(t, 1.1)]}
    for leg, foot, ph in LEGS:
        lx, fx = TUCK[leg.split("_")[0]]
        b[leg] = {"rotation": lambda t, lx=lx, ph=ph: [tuck * lx - (1 - tuck) * 10 + paddle * math.sin(TAU * (t / L - ph)), 0, 0]}
        b[foot] = {"rotation": lambda t, fx=fx, ph=ph: [tuck * fx + 0.6 * paddle * math.sin(TAU * (t / L - ph) - 1.2), 0, 0]}
    return b


# ------------------------------------------------------------------ the face
def lids(b, shut):
    """Eyes shut by shut(t) (0 open .. 1 shut); the life layer's blinks go on top."""
    for side in ("left", "right"):
        b["eye_" + side] = {"scale": lambda t: [1, 1 - 0.86 * min(1.0, max(0.0, shut(t))), 1]}
    return b


def flick(b, out, reach, jaw=None):
    """The forked tongue slid out by out(t) (0 in the mouth .. 1 out, quivering up and down), the jaw parting for it."""
    b["tongue"] = {"position": lambda t: [0, 0, -reach * out(t)],
                   "rotation": lambda t: [out(t) * (4 + 11 * math.sin(TAU * t * 7)), 0, 0]}
    f = b.get("jaw", {}).get("rotation", lambda t: [0, 0, 0])
    b["jaw"] = {"rotation": lambda t: [f(t)[0] + 7 * out(t), 0, 0]}
    return b


def tastes(*at):
    """Tongue flicks at the given times: out quickly, a quiver, back in."""
    return lambda t: sum(env(0.55, 0.2, 0.25, start=a, end=a + 0.55)(t) for a in at)


# ------------------------------------------------------------------ flight
def hover():
    """Hanging in the air: a slow wave barely moving it, legs half tucked and paddling lazily (fore and hind on the
    diagonal), the throat swelling with each breath."""
    L = 5.0
    b = flight(L, 3.0, paddle=9, tuck=0.75, scale_flare=5, jaw=1.6, bob=0.7, whisk=7, throat=0.12)
    return clip(L, flick(b, tastes(1.4, 2.05), 3.6))


def drift():
    """Dawdling along (~1.2 blocks/s): a fuller wave, two beats a clip, legs paddling."""
    L = 3.0
    return clip(L, flight(L, 6.5, paddle=12, tuck=0.6, scale_flare=7, bob=0.4, whisk=9))


def swim():
    """Swimming at speed (~4 blocks/s): a strong wave, the legs folded flat, frills laid back, whiskers streaming."""
    L = 1.6
    return clip(L, flight(L, 11.0, tuck=1.15, frill_back=10, scale_flare=4, jaw=1.0, bob=0.3, whisk=12, neck_counter=0.7))


def hunt():
    """The angry chase (~5 blocks/s): tighter and faster, head low and steady, jaw ajar, back scales raised."""
    L = 0.9
    b = flight(L, 12.5, lag=0.72, tuck=1.2, frill_back=-14, scale_flare=8, jaw=4.0, bob=0.2, whisk=13, neck_counter=0.85)
    for s in SCALES:
        f = b[s]["rotation"]
        b[s] = {"rotation": lambda t, f=f: [f(t)[0] - 18, 0, 0]}
    hf = b["head"]["rotation"]
    b["head"] = {"rotation": lambda t: [hf(t)[0] + 6, hf(t)[1] * 0.5, 0]}
    nf = b["neck"]["rotation"]
    b["neck"] = {"rotation": lambda t: [nf(t)[0] + 8, nf(t)[1], 0]}
    return clip(L, b)


def swoop():
    """Diving: nose down, body straightened into a fast shallow S, legs flat, frills and whiskers streaming."""
    L = 1.0
    b = flight(L, 7.0, lag=0.55, vert=0.1, tuck=1.2, frill_back=22, scale_flare=2, jaw=0.5, bob=0, whisk=14)
    b["root"] = {"rotation": lambda t: [22 + 1.5 * sn(L, t), 0, 2 * sn(L, t, 0.6)]}
    nf = b["neck"]["rotation"]
    b["neck"] = {"rotation": lambda t: [nf(t)[0] - 10, nf(t)[1], 0]}
    for s in SCALES:
        b[s] = {"rotation": lambda t: [-6, 0, 0]}
    return clip(L, b)


# ------------------------------------------------------------------ resting in its nook
# The curl, joint by joint (body_1 .. body_7): an even bend all round, easing off toward the tail so the thin end
# spirals out round the outside of the ring instead of into it, the tail sinking to lie on the ground.
CURL_YAW = [0, 54, 54, 52, 50, 44, 34]
CURL_PITCH = [0, 0, 0, 0, -3, -5, -6]
CURL_TIP, CURL_NECK, CURL_HEAD = (-6, 40, 0), (-12, -40, 0), (15, -30, -45)
CURL_ROOT = (-6.1, -4.3, 7.8)  # the root sunk so the belly lies on the ground, and shifted to centre the ring on the nook
CURL_LEG = 85  # legs folded back flat under the belly
CURL_SCALE = (0.8, 1, 0.82)  # back scales drawn in so they follow the ring
# Each joint's knuckle (wyrm_knuckles.py) turns back by half its segment's bend, bisecting the joint.
KNUCKLES = [(bone, bone + "_knuckle") for bone in BODY[1:] + ["neck"]]


def knuckled(b):
    """Adds the knuckle of every bent joint in b: the joint's bend halved, the other way."""
    for bone, kn in KNUCKLES:
        if bone in b and "rotation" in b[bone]:
            f = b[bone]["rotation"]
            b[kn] = {"rotation": lambda t, f=f: [-0.5 * v for v in f(t)]}
    return b


def curl_pose():
    """Asleep in its nook: the body laid round in one smooth ring on the ground (centred on the nook, each joint's
    knuckle filling the outside of its bend), the thin tail wrapped round the outside of it, the head laid on its cheek
    over the front of the coil with its horns swept back along it; back scales drawn in flat, frills, whiskers and legs
    folded flat. It breathes slowly, the tail tip twitching in its sleep."""
    L = 4.0
    b = {"root": {"position": lambda t: list(CURL_ROOT)}}
    for i, bone in enumerate(BODY[:7]):
        b[bone] = {"rotation": lambda t, i=i: [CURL_PITCH[i] + 0.8 * sn(L, t, i * 0.3), CURL_YAW[i] + 0.6 * sn(L, t, i * 0.3), 0]}
    b["tail_tip"] = {"rotation": lambda t: [CURL_TIP[0], CURL_TIP[1] + 3 * sn(L * 2, t) + 3 * bump(2.6, 0.12)(t), CURL_TIP[2]]}
    b["neck"] = {"rotation": lambda t: list(CURL_NECK)}
    b["head"] = {"rotation": lambda t: [CURL_HEAD[0] + 1.5 * sn(L, t), CURL_HEAD[1], CURL_HEAD[2]]}
    b["throat"] = {"scale": lambda t: [1, 1 + 0.1 * (0.5 + 0.5 * sn(L, t)), 1]}
    b["jaw"] = {"rotation": lambda t: [0, 0, 0]}
    for leg, foot, _ in LEGS:
        b[leg] = {"rotation": lambda t: [CURL_LEG, 0, 0]}
        b[foot] = {"rotation": lambda t: [0, 0, 0]}
    for i in range(0, 8):
        b["back_scale_%d" % i] = {"rotation": lambda t, i=i: [-8 + 1.5 * sn(L, t, i * 0.4), 0, 0], "scale": lambda t: list(CURL_SCALE)}
    b["cheek_frill_right"] = {"rotation": lambda t: [0, 24, 0]}
    b["cheek_frill_left"] = {"rotation": lambda t: [0, -24, 0]}
    b["whisker_right"] = {"rotation": lambda t: [0, 70, 0]}
    b["whisker_left"] = {"rotation": lambda t: [0, -70, 0]}
    return L, knuckled(b)


def curl():
    L, b = curl_pose()
    return clip(L, lids(b, lambda t: 1.0))


def peer():
    """Something stirred, and it is too comfortable to get up: out of the curl the neck lifts the head clear of the coil,
    eyes open, frills up, and it looks and tastes the air one way and the other before it lies back as it was."""
    L = 2.8
    _, cb = curl_pose()
    c0 = lambda bone: cb[bone]["rotation"](0.0)
    e = env(L, 0.2, 0.26)
    look = lambda t: 24 * math.sin(TAU * (t - 0.5) / 2.0) * e(t)
    to = lambda bone, up: {"rotation": lambda t: [a + (u - a) * e(t) for a, u in zip(c0(bone), up)]}
    b = {"neck": to("neck", (-62, -22, 0))}
    b["neck"]["position"] = lambda t: [0, 2.2 * e(t), 0]
    b["head"] = {"rotation": lambda t: [CURL_HEAD[0] + (50 - CURL_HEAD[0]) * e(t), CURL_HEAD[1] * (1 - e(t)) + look(t), CURL_HEAD[2] * (1 - e(t)) + 0.3 * look(t)]}
    for side in ("right", "left"):
        b["cheek_frill_" + side] = to("cheek_frill_" + side, (0, -16 if side == "right" else 16, 0))
        b["whisker_" + side] = to("whisker_" + side, (0, 10 if side == "right" else -10, 0))
    flick(b, tastes(0.75, 1.7), 3.6)
    lids(b, lambda t: 1 - 1.3 * e(t) + 0.9 * bump(1.35, 0.1)(t))
    return clip(L, knuckled(b), loop=False)


def coil():
    """Landing in its nook and coiling down (played once before curl): the legs reach down and touch first, the body
    sinks onto them, then the coil winds round from the neck back to the tail, ending exactly in curl's first frame."""
    L = 2.0
    CL, cb = curl_pose()
    hov = flight(5.0, 3.0, paddle=9, tuck=0.75, scale_flare=5, jaw=1.6, bob=0.7, whisk=7, throat=0.12)
    def ease(u):
        u = min(1.0, max(0.0, u))
        return u * u * (3 - 2 * u)
    reach = lambda t: env(L, 0.35, 0.4, start=0.0, end=1.3)(t)  # legs reaching down for the ground
    touch = bump(0.7, 0.22)  # the little sag as it lands on them
    b = {}
    bones = set(cb) | set(hov)
    for bone in bones:
        for ch in set(cb.get(bone, {})) | set(hov.get(bone, {})):
            start = hov.get(bone, {}).get(ch, (lambda t: [1, 1, 1]) if ch == "scale" else (lambda t: [0, 0, 0]))
            end = cb.get(bone, {}).get(ch, (lambda t: [1, 1, 1]) if ch == "scale" else (lambda t: [0, 0, 0]))
            if bone in BODY or bone == "neck":
                k = (BODY.index(bone) + 1) if bone in BODY else 0
                w = (lambda k: lambda t: ease((t - 0.6 - 0.07 * k) / 0.8))(k)  # winds round from the neck to the tail
            elif bone == "head":
                w = lambda t: ease((t - 0.9) / 1.0)
            else:
                w = lambda t: ease((t - 0.5) / 1.4)
            b.setdefault(bone, {})[ch] = (lambda s, e, w: lambda t: [a + (c - a) * w(t) for a, c in zip(s(t), e(0.0))])(start, end, w)
    for leg, foot, _ in LEGS:
        f = b[leg]["rotation"]
        b[leg] = {"rotation": lambda t, f=f: [f(t)[0] - 60 * reach(t), 0, 0]}
    lids(b, lambda t: ease((t - 1.3) / 0.6))
    rp = b["root"]["position"]
    b["root"]["position"] = lambda t: [rp(t)[0], rp(t)[1] - 0.8 * touch(t), rp(t)[2]]
    return clip(L, b, loop=False)


def wake():
    """Uncoiling from the curl: a long stretch out of it, a shake that runs down the body, then a push off with the legs
    up into the air (the curl's first frame at its start, rest at its end)."""
    L = 1.6
    CL, cb = curl_pose()
    c0 = lambda bone, ch="rotation": cb[bone][ch](0.0)  # the curl's first frame
    def ease(u):
        u = min(1.0, max(0.0, u))
        return u * u * (3 - 2 * u)
    out = lambda t, d=0.0: 1 - ease((t - d) / 0.9)
    shake = lambda t, d=0.0: math.exp(-max(0.0, t - 0.7 - d) * 3.5) * math.sin(TAU * (t - 0.7 - d) * 3.0) if t > 0.7 + d else 0.0
    push = bump(1.15, 0.2)
    r0 = c0("root", "position")
    b = {"root": {"position": lambda t: [r0[0] * out(t), r0[1] * out(t) + 1.2 * push(t), r0[2] * out(t)]}}
    for i, bone in enumerate(BODY[:7]):
        v = c0(bone)
        b[bone] = {"rotation": lambda t, i=i, v=v: [v[0] * out(t, 0.05 * i), v[1] * out(t, 0.05 * i) + 9 * shake(t, 0.05 * i), v[2] * out(t, 0.05 * i)]}
    tip = c0("tail_tip")
    b["tail_tip"] = {"rotation": lambda t: [tip[0] * out(t, 0.4), tip[1] * out(t, 0.4) + 14 * shake(t, 0.4), tip[2] * out(t, 0.4)]}
    nk, hd = c0("neck"), c0("head")
    b["neck"] = {"rotation": lambda t: [nk[0] * out(t) - 14 * bump(0.55, 0.3)(t), nk[1] * out(t), nk[2] * out(t)]}
    b["head"] = {"rotation": lambda t: [hd[0] * out(t), hd[1] * out(t), hd[2] * out(t) + 12 * shake(t)]}
    b["jaw"] = {"rotation": lambda t: [26 * bump(0.5, 0.3)(t), 0, 0]}
    for leg, foot, _ in LEGS:
        lx, l0 = TUCK[leg.split("_")[0]][0], c0(leg)[0]
        b[leg] = {"rotation": lambda t, lx=lx, l0=l0: [l0 * out(t, 0.2) + 25 * push(t) + lx * 0.75 * ease((t - 1.25) / 0.35), 0, 0]}
    for i in range(0, 8):
        v, sc = c0("back_scale_%d" % i), c0("back_scale_%d" % i, "scale")
        b["back_scale_%d" % i] = {"rotation": lambda t, i=i, v=v: [v[0] * out(t) - 20 * abs(shake(t, 0.05 * i)), 0, 0],
                                  "scale": lambda t, sc=sc: [1 + (x - 1) * out(t) for x in sc]}
    # Everything else the curl holds (frills, whiskers, throat) lets go with the body.
    for bone, chans in cb.items():
        for ch, f in chans.items():
            if ch not in b.get(bone, {}):
                v, rest = f(0.0), (1.0 if ch == "scale" else 0.0)
                b.setdefault(bone, {})[ch] = lambda t, v=v, rest=rest: [rest + (x - rest) * out(t) for x in v]
    lids(b, lambda t: 1 - ease((t - 0.1) / 0.25) + 0.9 * bump(0.75, 0.18)(t))  # open, then screwed shut through the yawn
    return clip(L, knuckled(b), loop=False)


# ------------------------------------------------------------------ hover idles (one-shot actions over hover)
def look_around():
    """The head swings slowly one way, holds, then the other, frills lifting; the neck takes half of it (T10)."""
    L = 3.2
    e = env(L, 0.15, 0.2)
    look = lambda t: 38 * math.sin(TAU * t / L) * e(t)
    return clip(L, flick({
        "neck": {"rotation": lambda t: [-6 * e(t), look(t) * 0.5, 0]},
        "head": {"rotation": lambda t: [-4 * e(t) + 4 * math.sin(TAU * t / L * 2) * e(t), look(t) * 0.6, 6 * math.sin(TAU * t / L) * e(t)]},
        "cheek_frill_right": {"rotation": lambda t: [0, -14 * e(t), 0]},
        "cheek_frill_left": {"rotation": lambda t: [0, 14 * e(t), 0]},
        "whisker_right": {"rotation": lambda t: [0, 8 * math.sin(TAU * t / L * 3) * e(t), 0]},
        "whisker_left": {"rotation": lambda t: [0, -8 * math.sin(TAU * t / L * 3) * e(t), 0]}}, tastes(0.75, 2.2), 3.6), loop=False)


def stretch():
    """Neck and tail pulled long, back arched, legs splayed, jaw wide in a yawn (T10), now with a shiver at the peak."""
    L = 2.6
    e = env(L, 0.35, 0.35)
    shiver = lambda t: e(t) ** 4 * math.sin(TAU * t * 6)
    b = {"neck": {"rotation": lambda t: [-18 * e(t), 0, 0], "position": lambda t: [0, 0, -1.2 * e(t)]},
         "head": {"rotation": lambda t: [-10 * e(t), 0, 2 * shiver(t)]},
         "jaw": {"rotation": lambda t: [28 * max(0.0, math.sin(math.pi * min(1.0, t / L * 1.6))) * e(t), 0, 0]},
         "throat": {"scale": lambda t: [1, 1 + 0.2 * e(t), 1]},
         "tail_tip": {"rotation": lambda t: [-10 * e(t), 3 * shiver(t), 0]}}
    for i, bone in enumerate(BODY[:7]):
        b[bone] = {"rotation": lambda t, i=i: [(-4 if i < 3 else 3) * e(t), 1.5 * shiver(t - 0.03 * i), 0]}
    for leg, side in (("foreleg_right", -1), ("foreleg_left", 1), ("hindleg_right", -1), ("hindleg_left", 1)):
        b[leg] = {"rotation": lambda t, side=side: [-40 * e(t), 0, side * 25 * e(t)]}
    return clip(L, lids(b, lambda t: e(t) ** 2), loop=False)


def preen():
    """The neck curls round to nibble along its flank and back scales, each scale lifting as it is nibbled (T10)."""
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
    return clip(L, lids(b, lambda t: 0.5 * e(t)), loop=False)


def tail_flick():
    """A quick whip down the tail (T10)."""
    L = 0.9
    e = env(L, 0.1, 0.5)
    b = {}
    for i, bone in enumerate(BODY[3:]):
        b[bone] = {"rotation": lambda t, i=i: [6 * e(t) * math.sin(TAU * t / L * 2 - i * 0.9), 26 * e(t) * math.sin(TAU * t / L * 2 - i * 0.9), 0]}
    return clip(L, b, loop=False)


def scratch():
    """A hind leg comes forward and scratches behind its cheek frill, the head tilting into it, the eyes half shut
    (it can't quite reach, so the body curls round to meet the foot)."""
    L = 2.4
    e = env(L, 0.22, 0.25)
    rasp = lambda t: e(t) * math.sin(TAU * t * 5.5)
    b = {"hindleg_right": {"rotation": lambda t: [-85 * e(t) + 8 * rasp(t), 0, -10 * e(t)]},
         "hindleg_foot_right": {"rotation": lambda t: [-20 * e(t) + 12 * rasp(t), 0, 0]},
         "neck": {"rotation": lambda t: [12 * e(t), 48 * e(t), 0]},
         "head": {"rotation": lambda t: [10 * e(t), 30 * e(t), 22 * e(t) + 3 * rasp(t)]},
         "cheek_frill_right": {"rotation": lambda t: [0, 18 * e(t) + 6 * rasp(t), 0]},
         "body_1": {"rotation": lambda t: [0, 14 * e(t), 0]},
         "body_2": {"rotation": lambda t: [0, 16 * e(t), 0]},
         "body_3": {"rotation": lambda t: [0, 18 * e(t), 0]},
         "body_4": {"rotation": lambda t: [0, 16 * e(t), 0]},
         "body_5": {"rotation": lambda t: [0, -14 * e(t), 0]}}
    return clip(L, lids(b, lambda t: 0.75 * e(t)), loop=False)


def shake():
    """A shake that starts at the head and runs down the whole body to the tail tip, scales bristling as it passes."""
    L = 1.6
    sh = lambda t, d: (math.exp(-max(0.0, t - d) * 3.2) * math.sin(TAU * (t - d) * 4.0) if t > d else 0.0) * min(1.0, max(0.0, (t - d) * 8))
    b = {"head": {"rotation": lambda t: [0, 10 * sh(t, 0.0), 22 * sh(t, 0.0)]},
         "neck": {"rotation": lambda t: [0, 14 * sh(t, 0.04), 8 * sh(t, 0.04)]},
         "jaw": {"rotation": lambda t: [6 * abs(sh(t, 0.02)), 0, 0]},
         "whisker_right": {"rotation": lambda t: [0, 0, 30 * sh(t, 0.08)]},
         "whisker_left": {"rotation": lambda t: [0, 0, 30 * sh(t, 0.1)]},
         "cheek_frill_right": {"rotation": lambda t: [0, -20 * abs(sh(t, 0.05)), 0]},
         "cheek_frill_left": {"rotation": lambda t: [0, 20 * abs(sh(t, 0.05)), 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, 9 * (1 + 0.1 * i) * sh(t, 0.08 + 0.06 * i), 5 * sh(t, 0.1 + 0.06 * i)]}
    for k, s in enumerate(SCALES):
        b[s] = {"rotation": lambda t, k=k: [-24 * abs(sh(t, 0.06 * k)), 0, 0]}
    return clip(L, lids(b, env(L, 0.08, 0.3, end=0.9)), loop=False)


# ------------------------------------------------------------------ reactions (T10, kept)
def anger():
    """A second's warning: it rears back, frills flare, back scales bristle, jaw gapes, a hiss."""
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
    for i, bone in enumerate(BODY[3:]):
        b[bone] = {"rotation": lambda t, i=i: [0, 14 * e(t) * math.sin(TAU * t / L * 4 - i * 0.8), 0]}
    return clip(L, flick(lids(b, lambda t: 0.4 * e(t)), lambda t: e(t) ** 2, 4.2), loop=False)


def bite():
    """A lunge and snap: drawn back first (anticipation), then the strike, the jaw snapping shut at full reach."""
    L = 0.6
    draw = bump(0.12, 0.12)
    strike = env(L, 0.25, 0.45, start=0.15, end=L)
    jaw = lambda t: 38 * bump(0.24, 0.12)(t) + 6 * bump(0.12, 0.1)(t)
    return clip(L, {"neck": {"rotation": lambda t: [-8 * draw(t) + 12 * strike(t), 0, 0], "position": lambda t: [0, 0, 1.2 * draw(t) - 3.2 * strike(t)]},
                    "head": {"rotation": lambda t: [-6 * draw(t) + 8 * strike(t), 0, 0]},
                    "jaw": {"rotation": lambda t: [jaw(t), 0, 0]},
                    "body_1": {"rotation": lambda t: [-3 * draw(t) + 3 * strike(t), 0, 0]}}, loop=False)


def rear():
    """Before a dive: it draws its neck back into a tight S over its body, head low and aimed, jaw gaping, frills and
    back scales standing, the body coiling behind it like a spring, quivering harder as it goes on. Held until the dive."""
    L = 2.4
    up = lambda t: math.sin(min(1.0, t / 0.4) * math.pi / 2) ** 2
    q = lambda t: up(t) * min(1.0, 0.3 + t) * math.sin(TAU * t / 0.12)
    b = {"root": {"rotation": lambda t: [-24 * up(t), 0, 0], "position": lambda t: [0, 2.0 * up(t), 3.0 * up(t)]},
         "neck": {"rotation": lambda t: [-58 * up(t), 0, 1.2 * q(t)], "position": lambda t: [0, 1.5 * up(t), 2.0 * up(t)]},
         "head": {"rotation": lambda t: [74 * up(t), 0, 1.5 * q(t)]},
         "jaw": {"rotation": lambda t: [(36 + 3 * math.sin(TAU * t / 0.3)) * up(t), 0, 0]},
         "throat": {"scale": lambda t: [1 + 0.3 * up(t), 1 + 0.3 * up(t), 1]},
         "cheek_frill_right": {"rotation": lambda t: [0, -48 * up(t), -24 * up(t)]},
         "cheek_frill_left": {"rotation": lambda t: [0, 48 * up(t), 24 * up(t)]},
         "whisker_right": {"rotation": lambda t: [-20 * up(t), 25 * up(t), 0]},
         "whisker_left": {"rotation": lambda t: [-20 * up(t), -25 * up(t), 0]}}
    for i, s in enumerate(SCALES):
        b[s] = {"rotation": lambda t, i=i: [-34 * up(t) - 2 * q(t), 0, 0]}
    for i, bone in enumerate(BODY):  # an S that tightens towards the tail
        b[bone] = {"rotation": lambda t, i=i: [9 * up(t) * (1 if i < 5 else -1.5), 30 * up(t) * math.sin(1.25 * i + 0.4) + 1.5 * q(t), 0]}
    return clip(L, flick(lids(b, lambda t: 0.4 * up(t)), lambda t: up(t) ** 2, 4.2), loop="hold")


def lunge():
    """The dive: the spring lets go, the whole body snapping out straight as an arrow behind the open jaw, legs and
    frills pressed flat, a fast ripple running down it; near the end the jaw claps shut and it bends out of the line."""
    L = 0.9
    go = env(L, 0.12, 0.3)
    clap = lambda t: 1 if t < 0.5 else max(0.0, 1 - (t - 0.5) / 0.08)
    b = {"root": {"rotation": lambda t: [6 * go(t), 0, 0], "position": lambda t: [0, 0, -3.0 * go(t)]},
         "neck": {"rotation": lambda t: [8 * go(t), 0, 0], "position": lambda t: [0, 0, -3.0 * go(t)]},
         "head": {"rotation": lambda t: [-6 * go(t), 0, 0]},
         "jaw": {"rotation": lambda t: [40 * go(t) * clap(t), 0, 0]},
         "cheek_frill_right": {"rotation": lambda t: [0, 26 * go(t), 0]},
         "cheek_frill_left": {"rotation": lambda t: [0, -26 * go(t), 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [0, 5 * go(t) * math.sin(TAU * t / 0.3 - 0.8 * i), 0]}
    return clip(L, b, loop=False)


def reel():
    """A dive that found no one: it hangs there tangled, head lolling and swaying round, jaw slack, the body slewing
    about after it in slow loose waves; then a hard shake of the head, and it has itself in hand again."""
    L = 1.4
    e = env(L, 0.12, 0.3, end=1.1)
    sh = lambda t: bump(1.05, 0.2)(t) * math.sin(TAU * t / 0.1)
    b = {"root": {"rotation": lambda t: [10 * e(t) * math.sin(TAU * t / 0.9), 0, 22 * e(t) * math.sin(TAU * t / 0.8)], "position": lambda t: [0, -2.0 * e(t), 0]},
         "neck": {"rotation": lambda t: [24 * e(t), 18 * e(t) * math.sin(TAU * t / 0.7) + 10 * sh(t), 0]},
         "head": {"rotation": lambda t: [16 * e(t), 14 * e(t) * math.sin(TAU * t / 0.7 - 0.8) + 16 * sh(t), 20 * e(t) * math.sin(TAU * t / 0.7 - 0.5)]},
         "jaw": {"rotation": lambda t: [16 * e(t), 0, 0]},
         "cheek_frill_right": {"rotation": lambda t: [0, 14 * e(t) - 20 * sh(t), 0]},
         "cheek_frill_left": {"rotation": lambda t: [0, -14 * e(t) - 20 * sh(t), 0]}}
    for i, bone in enumerate(BODY):
        b[bone] = {"rotation": lambda t, i=i: [5 * e(t) * math.sin(TAU * t / 0.9 - 0.7 * i), 17 * e(t) * math.sin(TAU * t / 0.7 - 0.9 * i), 0]}
    return clip(L, lids(b, lambda t: 0.6 * e(t)), loop=False)


def knuckled_kept(name):
    """A kept clip (not written here) with its knuckles following its own body bends, each joint's bend halved the
    other way, keyframe for keyframe: shed can play over the curl, and without this the knuckles would keep the curl's
    counter-bend against the body it straightens."""
    c = copy.deepcopy(load(M)["animations"]["animation.%s.%s" % (M, name)])
    half = lambda v: [round(-0.5 * x, 3) + 0.0 for x in v]
    def halve(kf):
        if isinstance(kf, list):
            return half(kf)
        kf = dict(kf)
        for key in ("pre", "post"):
            if isinstance(kf.get(key), dict):
                kf[key] = dict(kf[key], vector=half(kf[key]["vector"]))
            elif isinstance(kf.get(key), list):
                kf[key] = half(kf[key])
        if "vector" in kf:
            kf["vector"] = half(kf["vector"])
        return kf
    bones = c["bones"]
    for bone, kn in KNUCKLES:
        bones.pop(kn, None)
        rot = bones.get(bone, {}).get("rotation")
        if rot is not None:
            bones[kn] = {"rotation": halve(rot) if isinstance(rot, list) or "vector" in rot else {t: halve(kf) for t, kf in rot.items()}}
    return c


def death():
    """See serpent_death: a shudder, over on its side, limp. The legs fold and let go, frills and whiskers sink."""
    b, limp, shudder = serpent_death.fall(BODY, ["neck"], axis=8, flank=3.6, droop=4, curve=70)
    for leg, foot, ph in LEGS:
        b[leg] = {"rotation": lambda t, ph=ph: [20 + 34 * limp(t) + 26 * shudder(t, TAU * ph), 0, 0]}
        b[foot] = {"rotation": lambda t, ph=ph: [-10 + 34 * limp(t, 0.1) + 14 * shudder(t, TAU * ph + 1), 0, 0]}
    for side, sx in (("right", 1), ("left", -1)):
        b["cheek_frill_" + side] = {"rotation": lambda t, sx=sx: [0, sx * (-30 * abs(shudder(t, 0)) + 14 * limp(t)), 0]}
        b["whisker_" + side] = {"rotation": lambda t, sx=sx: [24 * limp(t, 0.3), 12 * shudder(t, 1), sx * 10 * shudder(t, 2)]}
    return clip(2.4, lids(b, lambda t: (t - 0.9) / 0.7), loop="hold")


def main():
    write(M, {"shed": knuckled_kept("shed"), "death": death(), "hover": hover(), "drift": drift(), "swim": swim(), "hunt": hunt(), "swoop": swoop(),
              "curl": curl(), "peer": peer(), "coil": coil(), "wake": wake(),
              "look_around": look_around(), "stretch": stretch(), "preen": preen(), "tail_flick": tail_flick(),
              "scratch": scratch(), "shake": shake(), "anger": anger(), "bite": bite(), "rear": rear(), "lunge": lunge(), "reel": reel()})


if __name__ == "__main__":
    main()
