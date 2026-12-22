"""Pin the ends of a one-shot clip to given poses, so it leaves one clip and arrives in another without a twitch (the
mood clips: doze_in ends exactly on doze's first pose, wake on the main idle's). Any small difference at an end (IK
solved afresh, a lag still ringing) is eased out over `ease` seconds next to it."""
import math


def _keys(fr):
    return sorted((float(k), v["post"]["vector"]) for k, v in fr.items())


def first_pose(clip):
    return {(b, ch): _keys(fr)[0][1] for b, chans in clip["bones"].items() for ch, fr in chans.items()}


def pin(clip, start, end, ease=0.2):
    """clip (animlib format) with its first keys on the clip `start`'s first pose and its last on `end`'s."""
    a, z = first_pose(start), first_pose(end)
    length = clip["animation_length"]
    own = {(b, ch) for b, chans in clip["bones"].items() for ch in chans}
    grid = max((fr for chans in clip["bones"].values() for fr in chans.values()), key=len)
    for b, ch in sorted(own | set(a) | set(z)):
        rest = [1.0] * 3 if ch == "scale" else [0.0] * 3
        keys = _keys(clip["bones"].get(b, {}).get(ch) or {"0.0": {"post": {"vector": rest}}})
        if len(keys) == 1:
            keys = [(t, keys[0][1]) for t in sorted(float(k) for k in grid)]
        gaps = [[g - v for g, v in zip(goal.get((b, ch), rest), keys[i][1])] for goal, i in ((a, 0), (z, -1))]
        if ch == "rotation":
            gaps = [[(d + 180) % 360 - 180 for d in gap] for gap in gaps]
        out = {}
        for t, v in keys:
            p = math.cos(min(1.0, t / ease) * math.pi / 2) ** 2
            q = math.cos(min(1.0, (length - t) / ease) * math.pi / 2) ** 2
            out["%.4f" % t if t else "0.0"] = {"post": {"vector": [round(x + p * m + q * n, 3) for x, m, n in zip(v, *gaps)]}, "lerp_mode": "catmullrom"}
        if all(k["post"]["vector"] == out["0.0"]["post"]["vector"] for k in out.values()):
            out = {"0.0": out["0.0"]}
            if out["0.0"]["post"]["vector"] == rest:
                clip["bones"].get(b, {}).pop(ch, None)
                continue
        clip["bones"].setdefault(b, {})[ch] = out
    clip["bones"] = {b: c for b, c in clip["bones"].items() if c}
    return clip


def unwind(clip, near=60.0):
    """Takes whole turns back out as soon as a spin is over: from there the angle stands near 0, the same pose, so a clip that
    is cut short has no turns to unwind in the blend. The channels it touches become linear (sample them densely)."""
    for chans in clip["bones"].values():
        keys = _keys(chans["rotation"]) if "rotation" in chans else []
        if len(keys) < 2:
            continue
        turns = [360 * round(v / 360) for v in keys[-1][1]]
        if not any(turns):
            continue
        done = max(i for i, (_, v) in enumerate(keys) if any(w and abs(x - w) > near for x, w in zip(v, turns))) + 1
        out = {}
        for i, (t, v) in enumerate(keys):
            back = [round(x - w, 3) for x, w in zip(v, turns)]
            out["%.4f" % t if t else "0.0"] = {"post": {"vector": list(v) if i <= done else back}, "lerp_mode": "linear"}
            if i == done:
                out["%.4f" % (t + 0.0002)] = {"post": {"vector": back}, "lerp_mode": "linear"}
        chans["rotation"] = out
    return clip


def report(clips, idle="idle", names=("doze_in", "wake", "perk", "look_up", "greet", "play")):
    """Prints how far each mood clip's ends are from the pose they should meet (degrees or px, the worst channel)."""
    def last(clip):
        return {(b, ch): _keys(fr)[-1][1] for b, chans in clip["bones"].items() for ch, fr in chans.items()}
    for n in names:
        if n not in clips:
            continue
        for what, got, want in (("start", first_pose(clips[n]), first_pose(clips["doze" if n == "wake" else idle])),
                                ("end", last(clips[n]), first_pose(clips["doze" if n == "doze_in" else idle]))):
            worst = 0.0
            for k in set(got) | set(want):
                rest = [1.0] * 3 if k[1] == "scale" else [0.0] * 3
                for x, y in zip(got.get(k, rest), want.get(k, rest)):
                    d = (x - y + 180) % 360 - 180 if k[1] == "rotation" else x - y
                    worst = max(worst, abs(d))
            print("%s %s: off by at most %.3f" % (n, what, worst))
