"""Shared helpers for GeckoLib clip generators (T13a): sample smooth functions into keyframes, and build new clips
*over* an existing one, so an idle variation keeps every bone of the creature's base pose and only adds its own motion.

Conventions (as the hand-made clips): degrees, +X rotation pitches a bone nose-down, positions in model pixels, the
front of a creature toward -z. A clip built over a base samples the base at (t * rate) mod its length, so a loop closes
exactly when length * rate is a whole number of base lengths; the modifiers below should be 0 (or 1 for scale) at both
ends of a loop, or use whole periods of sin().
"""
import json
import math
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "endoverhaul", "animations")
TAU = 2 * math.pi
CHANNELS = ("rotation", "position", "scale")


def r3(v):
    return [round(x, 3) + 0.0 for x in v]


def sn(period, t, phase=0.0):
    """sin over a period in seconds."""
    return math.sin(TAU * t / period + phase)


def env(length, attack=0.15, release=0.35, start=0.0, end=None):
    """0 -> 1 -> 0 between start and end (default the whole clip): rises over `attack`, falls over `release` of it."""
    end = length if end is None else end

    def f(t):
        if t <= start or t >= end:
            return 0.0
        u = (t - start) / (end - start)
        if u < attack:
            return math.sin(u / attack * math.pi / 2) ** 2
        if u > 1 - release:
            return math.sin((1 - u) / release * math.pi / 2) ** 2
        return 1.0
    return f


def bump(center, width):
    """A smooth 0..1..0 bump of half-width `width` seconds around `center`."""
    def f(t):
        d = abs(t - center) / width
        return 0.5 + 0.5 * math.cos(math.pi * d) if d < 1 else 0.0
    return f


# ---------------------------------------------------------------- reading clips
def _vec(kf):
    if isinstance(kf, list):
        return kf
    if "post" in kf:
        p = kf["post"]
        return p["vector"] if isinstance(p, dict) else p
    return kf["vector"]


class Track:
    """One bone channel of a clip, evaluated by linear interpolation between its keyframes."""

    def __init__(self, raw, default):
        if isinstance(raw, list) or (isinstance(raw, dict) and "vector" in raw and not any(k[0].isdigit() for k in raw)):
            self.keys = [(0.0, [float(x) for x in _vec(raw)])]
        else:
            self.keys = sorted((float(t), [float(x) for x in _vec(kf)]) for t, kf in raw.items())
        self.default = default

    def at(self, t):
        k = self.keys
        if t <= k[0][0]:
            return list(k[0][1])
        for (t0, v0), (t1, v1) in zip(k, k[1:]):
            if t0 <= t <= t1:
                u = 0.0 if t1 == t0 else (t - t0) / (t1 - t0)
                return [a + (b - a) * u for a, b in zip(v0, v1)]
        return list(k[-1][1])


class Base:
    """An existing clip to build over: every bone channel it animates, sampled at any time (looped)."""

    def __init__(self, clip):
        self.length = float(clip["animation_length"])
        self.tracks = {}
        for bone, chans in clip.get("bones", {}).items():
            for ch, raw in chans.items():
                if ch in CHANNELS:
                    self.tracks[(bone, ch)] = Track(raw, [1.0] * 3 if ch == "scale" else [0.0] * 3)

    def at(self, bone, ch, t):
        tr = self.tracks.get((bone, ch))
        if tr is None:
            return [1.0] * 3 if ch == "scale" else [0.0] * 3
        return tr.at(t % self.length if self.length > 0 else 0.0)


EMPTY = Base({"animation_length": 1.0, "bones": {}})


def load(model):
    with open(os.path.join(ROOT, model + ".animation.json")) as f:
        return json.load(f)


def base_of(model, name):
    return Base(load(model)["animations"]["animation.%s.%s" % (model, name)])


# ---------------------------------------------------------------- modifiers: fn(t, base_vec) -> vec
def add(fn):
    """Adds fn(t) -> [x, y, z] to the base value."""
    return lambda t, b: [x + y for x, y in zip(b, fn(t))]


def mul(fn):
    """Multiplies the base (a scale) by fn(t) -> [x, y, z]."""
    return lambda t, b: [x * y for x, y in zip(b, fn(t))]


def toward(target, w):
    """Blends the base toward a fixed `target` by weight w(t) in 0..1 (a held pose, eased in and out by w)."""
    return lambda t, b: [x + (y - x) * w(t) for x, y in zip(b, target)]


def over(base, length, mods, loop=True, rate=1.0, steps=None):
    """A clip of `length` seconds: every channel the base animates (sampled at t * rate), changed by `mods`
    ({bone: {channel: fn(t, base_vec) -> vec}}); channels only in `mods` start from rest."""
    keys = set(base.tracks) | {(b, ch) for b, chans in mods.items() for ch in chans}
    steps = steps or max(16, int(round(length * 5)))
    c = {"animation_length": round(length, 4)}
    if loop is True:
        c["loop"] = True
    elif loop == "hold":
        c["loop"] = "hold_on_last_frame"
    bones = {}
    for bone, ch in sorted(keys):
        fn = mods.get(bone, {}).get(ch)
        frames = {}
        for i in range(steps + 1):
            t = length * i / steps
            v = base.at(bone, ch, t * rate)
            if fn is not None:
                v = fn(t, v)
            frames["%.4f" % t if i else "0.0"] = {"post": {"vector": r3(v)}, "lerp_mode": "catmullrom"}
        if all(f["post"]["vector"] == frames["0.0"]["post"]["vector"] for f in frames.values()):
            frames = {"0.0": frames["0.0"]}  # a held value: one keyframe
        bones.setdefault(bone, {})[ch] = frames
    c["bones"] = bones
    return c


def fresh(length, mods, loop=True, steps=None):
    """A clip from the rest pose (no base)."""
    return over(EMPTY, length, mods, loop=loop, steps=steps)


def hand_over(clips, main="idle", ease=0.5):
    """Make every idle variation (idle_*) of `clips` begin and end on the main idle's first pose: GeckoLib starts the
    main idle from its top after one, so any difference shows as a twitch. The difference is eased out over the first
    `ease` seconds and back in over the last. Whole turns (a bone that spun right round) count as no difference."""
    start = {(b, ch): next(iter(fr.values()))["post"]["vector"] for b, chans in clips[main]["bones"].items() for ch, fr in chans.items()}
    for name, clip in clips.items():
        if not name.startswith("idle_") or name == main:
            continue
        length = clip["animation_length"]
        own = {(b, ch) for b, chans in clip["bones"].items() for ch in chans}
        for b, ch in sorted(own | set(start)):
            rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
            goal = start.get((b, ch), rest)
            fr = clip["bones"].setdefault(b, {}).get(ch) or {}
            keys = [(float(k), v["post"]["vector"]) for k, v in fr.items()] or [(0.0, rest)]
            gaps = [[g - v for g, v in zip(goal, keys[i][1])] for i in (0, -1)]
            if ch == "rotation":
                gaps = [[(d + 180) % 360 - 180 for d in gap] for gap in gaps]
            if max(abs(d) for gap in gaps for d in gap) < (0.05 if ch == "rotation" else 0.005):
                if not fr:
                    clip["bones"][b].pop(ch, None)
                continue
            if len(keys) == 1:  # held still: give the easing something to bend
                keys = [(length * i / 40, keys[0][1]) for i in range(41)]
            out = {}
            for t, v in keys:
                a = math.cos(min(1.0, t / ease) * math.pi / 2) ** 2
                z = math.cos(min(1.0, (length - t) / ease) * math.pi / 2) ** 2
                vec = [round(x + a * p + z * q, 3) for x, p, q in zip(v, *gaps)]
                out["%.4f" % t if t else "0.0"] = {"post": {"vector": vec}, "lerp_mode": "catmullrom"}
            clip["bones"][b][ch] = out
        clip["bones"] = {b: c for b, c in clip["bones"].items() if c}
    return clips


# ---------------------------------------------------------------- writing
def closing(model, name, start, end, shut=0.86):
    """A kept clip with the eyes shutting between start and end seconds (a death)."""
    c = load(model)["animations"]["animation.%s.%s" % (model, name)]
    for side in ("left", "right"):
        c["bones"]["eye_" + side] = {"scale": {"0.0": [1, 1, 1], str(start): [1, 1, 1], str(end): [1, round(1 - shut, 3), 1]}}
    return c


def fewer(keys, slack):
    """The same track with as few evenly spaced keys as stay within `slack` of it when the
    game's curve runs through them: a slow sway needs four keys a second, not fifteen."""
    times, ks = list(keys), list(keys.values())
    vs, n = [k["post"]["vector"] for k in ks], len(ks) - 1
    for step in range(n // 4, 1, -1):
        if n % step:
            continue
        at = list(range(0, n + 1, step))
        worst = 0.0
        for j in range(len(at) - 1):
            b, c = vs[at[j]], vs[at[j + 1]]
            a, d = vs[at[max(0, j - 1)]], vs[at[min(len(at) - 1, j + 2)]]
            for m in range(1, step):
                u = m / step
                for x in range(3):
                    y = 0.5 * (2 * b[x] + (c[x] - a[x]) * u + (2 * a[x] - 5 * b[x] + 4 * c[x] - d[x]) * u * u + (3 * b[x] - a[x] - 3 * c[x] + d[x]) * u ** 3)
                    worst = max(worst, abs(y - vs[at[j] + m][x]))
        if worst <= slack:
            return {times[i]: ks[i] for i in at}
    return keys


def thin(clip):
    """Drops the keys a clip can do without (see fewer): a big body costs the files and the game's memory far less. Only tracks
    of more than 11 keys a second, so a clip that is kept and written again is not worn down."""
    for tracks in clip["bones"].values():
        for ch, keys in tracks.items():
            if not isinstance(keys, dict) or len(keys) < 9 or not all(isinstance(k, dict) and k.get("lerp_mode") == "catmullrom" for k in keys.values()):
                continue
            ts = [float(t) for t in keys]
            gaps = [b - a for a, b in zip(ts, ts[1:])]
            if max(gaps) < 0.09 and max(gaps) - min(gaps) < 0.002 and all(isinstance(x, (int, float)) for k in keys.values() for x in k["post"]["vector"]):
                tracks[ch] = fewer(keys, {"rotation": 0.25, "position": 0.04, "scale": 0.004}[ch])
    return clip


def write(model, clips):
    """Adds or replaces `clips` ({short name: clip}) in the model's animation file; every other clip is kept as it is."""
    path = os.path.join(ROOT, model + ".animation.json")
    with open(path) as f:
        text = f.read()
    data = json.loads(text)
    anims = data["animations"]
    import lie_down  # it reads models through animcheck, which reads clips through here
    if "death" in clips and model in lie_down.TRUNK:
        lie_down.lie_down(model, clips["death"])
    if model in lie_down.LOOSE:
        for c in clips.values():
            lie_down.keep_up(model, c)
    for name, c in clips.items():
        anims["animation.%s.%s" % (model, name)] = c
    # One clip per line, each compact: the files stay small and a diff still shows which clips changed.
    head = {k: v for k, v in data.items() if k != "animations"}
    lines = ['  "%s": %s' % (k, json.dumps(v, separators=(",", ":"))) for k, v in head.items()]
    body = ',\n'.join('    %s: %s' % (json.dumps(k), json.dumps(v, separators=(",", ":"))) for k, v in anims.items())
    with open(path, "w") as f:
        f.write('{\n' + ''.join(l + ',\n' for l in lines) + '  "animations": {\n' + body + '\n  }\n}\n')
    print(model, "now has", len(anims), "clips (%d written)" % len(clips))
