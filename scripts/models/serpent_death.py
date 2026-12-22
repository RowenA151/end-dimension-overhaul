"""The death the Wyrm and the Elder Wyrm share: a shudder runs down it, its head goes back, the wave it swims by stops
where it is, and it rolls over and lies along its side, the tail slapping down last. The game drops the body meanwhile
(DyingFall), so the clip only turns it over and lays it at the height of its own flank.

On its side a bend of the back (bone x) lies along the floor and a sideways one (bone y) stands up in the air. The old
clips curled sideways as they rolled, which left the tail hanging over the corpse.
"""
import math

TAU = 2 * math.pi


def ease(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def fall(body, necks, axis, flank, droop, curve, roll_at=0.45, roll_for=0.9):
    """{bone: {channel: fn(t)}} for the body, neck and head; the caller adds legs, fins and whiskers.

    axis: height of the spine over the model's origin at rest; flank: half the body's width, what it lies on;
    droop: degrees the back half sinks toward the floor in all (a tail is thinner than the body it hangs from);
    curve: degrees of bend along the floor, over the whole body."""
    n = len(body)
    roll = lambda t: 90 * ease((t - roll_at) / roll_for) + 7 * math.exp(-max(0.0, t - roll_at - roll_for) * 6) * math.sin(TAU * 1.6 * max(0.0, t - roll_at - roll_for))
    limp = lambda t, lag=0.0: ease((t - 0.35 - lag) / 1.0)
    shudder = lambda t, ph: math.exp(-t * 2.2) * math.sin(TAU * 3.2 * t - ph) * min(1.0, t * 8)

    def place(t):
        a = math.radians(roll(t))
        h = axis + (flank - axis) * ease((t - roll_at) / roll_for)
        return [-axis * math.sin(a), h - axis * math.cos(a), 0]

    b = {"root": {"position": place, "rotation": lambda t: [0, 0, roll(t)]}}
    for i, bone in enumerate(body):
        u = i / (n - 1)
        # an S along the floor; the tail is carried up by the roll, then falls flat after the rest
        bend = curve / n * 2.2 * math.sin(TAU * 0.8 * u + 0.5)
        lift = lambda t, u=u: ease((t - roll_at) / 0.5) * (1 - ease((t - roll_at - 0.55 - 0.35 * u) / 0.35))
        b[bone] = {"rotation": lambda t, u=u, bend=bend, lift=lift: [
            bend * limp(t, 0.25 * u) + 16 * 8 / n * shudder(t, 4 * u),
            (droop / (n / 2) if u > 0.5 else 0) * limp(t, 0.3 + 0.3 * u) - (12 * 8 / n * u) * lift(t), 0]}
    back = lambda t: ease(t / 0.3) * (1 - ease((t - 0.45) / 0.5))
    for i, bone in enumerate(necks):
        b[bone] = {"rotation": lambda t: [(-26 * back(t) + 16 * limp(t, 0.1)) / len(necks), 5 * shudder(t, 1), 0]}
    b["head"] = {"rotation": lambda t: [-16 * back(t) + 12 * limp(t, 0.15), 0, 10 * shudder(t, 2)]}
    b["jaw"] = {"rotation": lambda t: [26 * back(t) + 9 * limp(t, 0.4), 0, 0]}
    return b, limp, shudder
