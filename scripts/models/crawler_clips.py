"""The clips every hunting Crawler has (Seam, Chime, Chainbound): one set of poses, solved for each one's own legs.

    from crawler_clips import crawler_clips
    clips = crawler_clips('seam_crawler')      # {name: clip}; add the creature's own and animlib.write them

Its legs are long and its feet stay where they land (gaitlib: numeric IK over the real model, the three segments of a
leg solved together), so a model with other leg lengths gets its own angles for the same steps. A burst is a fast
alternating tripod (L1 R2 L3 against R1 L2 R3) with the body held low and level; when it is in no hurry it stalks in a
slow wave, one leg at a time; it turns on the spot and climbs walls with the same feet. Standing about it breathes, sways and
looks round; hunting, its stillness is the point: the freeze holds dead still, broken by small, sudden moves.
Directions in the JSON: +X pitches nose-down, -Y turns a bone to the creature's left; left legs are geo +x.
"""
import math

from animlib import TAU, add, bump, env, fresh, hand_over, sn
from animcheck import Rig
from gaitlib import legs_gait, speed_bps, stand_legs

SIDES = (("left", 1), ("right", -1))
LEGS = [[(f"leg_{side}_{i}_1", [0, 2]), (f"leg_{side}_{i}_2", [2]), (f"leg_{side}_{i}_3", [])] for side, _ in SIDES for i in (1, 2, 3)]
NAMES = [f"leg_{side}_{i}" for side, _ in SIDES for i in (1, 2, 3)]
GROUND = 0.2


def li(i, side):
    return NAMES.index(f"leg_{side}_{i}")


def pose_mods(pose):
    return {b: {ch: (lambda fn: lambda t, base: list(fn(t)))(fn) for ch, fn in chans.items()} for b, chans in pose.items()}


def merge(*ms):
    out = {}
    for m in ms:
        for b, chans in (m or {}).items():
            out.setdefault(b, {}).update(chans)
    return out


def clip(length, pose, legs=None, extra=None, steps=None, loop=True):
    return fresh(length, merge(pose_mods(pose), legs, extra), loop=loop, steps=steps)


def stand_on(rig, length, pose, steps, taps=()):
    return stand_legs(rig, LEGS, length, pose, steps, GROUND, [(li(*leg), t0, d, r) for leg, t0, d, r in taps])


def jerk(t, at, width=0.05):
    """A sudden move: snaps to 1 in `width` s and eases back over three times that."""
    if t < at:
        return 0.0
    u = t - at
    return u / width if u < width else math.exp(-(u - width) / (3 * width))


def glide(a, b, t):
    """0 before a, 1 after b, eased between."""
    u = min(1.0, max(0.0, (t - a) / (b - a)))
    return u * u * (3 - 2 * u)


tripod = [0.5 * ((i + (0 if side == "left" else 1)) % 2) for side, _ in SIDES for i in (1, 2, 3)]  # each foot's phase in the alternating tripod
# (cycle seconds, share of it a foot is planted, stride px) per gait; degrees a stance for the turn
WALK, STALK, TURN, CLIMB = (0.26, 0.5, 7.0), (1.0, 0.8, 5.0), (0.34, 0.55, 13.0), (0.34, 0.55, 6.0)


def crawler_clips(model, belly_up=7.0, idle=(0.7, 0.8, 5.0, 12.0)):
    """All the shared clips for `model` (its geo must be written first). belly_up: px its body lifts as it dies on its back.
    idle: how it stands (px it rises and falls, px it sways, degrees its belly heaves, degrees it looks about)."""
    rig = Rig(model)
    stand = lambda *a, **k: stand_on(rig, *a, **k)
    clips = {}

    # ------------------------------------------------------------------ idles
    # Standing: its weight goes from side to side over planted feet as the belly heaves; it sweeps its slits one way, then
    # the other, and tests the ground with a foreleg. Big enough to read from six blocks (1-3 px); the freeze is the still one.
    L = 5.0
    bob, sway, belly, sweep = idle
    look = lambda t: glide(0.7, 0.95, t) - glide(1.9, 2.1, t) * 1.7 + glide(3.5, 3.9, t) * 0.7
    pose = {
        "body": {"position": lambda t: [sway * sn(L, t), -0.5 + bob * sn(L / 2, t), 0.3 * sway * sn(L, t, 1)],
                 "rotation": lambda t: [1.4 * bob * sn(L / 2, t, 1), 0.25 * sweep * look(t - 0.12), -1.6 * sway * sn(L, t)]},
        "abdomen": {"rotation": lambda t: [belly * sn(L / 2, t, -0.8), -0.5 * belly * sn(L, t, 0.6), 0]},
        "fang_left": {"rotation": lambda t: [0, -20 * jerk(t, 2.3, 0.04) - 14 * jerk(t, 2.6, 0.04), 0]},
        "fang_right": {"rotation": lambda t: [0, 20 * jerk(t, 2.32, 0.04) + 14 * jerk(t, 2.62, 0.04), 0]},
        "head": {"rotation": lambda t: [2 * bob * sn(L / 2, t, 2), sweep * look(t), 0]},
    }
    clips["idle"] = clip(L, pose, stand(L, pose, 80, taps=[((1, "left"), 1.2, 0.3, 2.2), ((1, "right"), 2.7, 0.3, 2.2), ((3, "left"), 4.2, 0.25, 1.4)]), steps=80)

    # Groom: it draws a foreleg through its fangs, one side then the other, then sets each foot back exactly.
    L = 4.4
    e1, e2 = env(L, 0.15, 0.25, 0.3, 2.0), env(L, 0.15, 0.25, 2.2, 3.9)
    rub = lambda t: math.sin(TAU * t / 0.32)
    pose = {
        "body": {"position": lambda t: [0, -0.2, 0.3 * (e1(t) + e2(t))], "rotation": lambda t: [-3 * (e1(t) + e2(t)), 0, 2 * e1(t) - 2 * e2(t)]},
        "head": {"rotation": lambda t: [12 * (e1(t) + e2(t)), -6 * e1(t) + 6 * e2(t), 0]},
        "fang_left": {"rotation": lambda t: [0, -14 * e1(t) * abs(rub(t)) - 6 * e2(t), 0]},
        "fang_right": {"rotation": lambda t: [0, 14 * e2(t) * abs(rub(t)) + 6 * e1(t), 0]},
    }
    legs = stand(L, pose, 110)
    for side, s, e in (("left", 1, e1), ("right", -1, e2)):
        legs[f"leg_{side}_1_1"] = {"rotation": (lambda s, e, base_fn: lambda t, b: [x * (1 - e(t)) + y * e(t) for x, y in zip(base_fn(t, b), [0, s * 30, s * -38])])(s, e, legs[f"leg_{side}_1_1"]["rotation"])}
        legs[f"leg_{side}_1_2"] = {"rotation": (lambda s, e, base_fn: lambda t, b: [x * (1 - e(t)) + y * e(t) for x, y in zip(base_fn(t, b), [0, 0, s * (70 + 10 * rub(t))])])(s, e, legs[f"leg_{side}_1_2"]["rotation"])}
        legs[f"leg_{side}_1_3"] = {"rotation": (lambda s, e, base_fn: lambda t, b: [x * (1 - e(t)) + y * e(t) for x, y in zip(base_fn(t, b), [0, 0, s * 30])])(s, e, legs[f"leg_{side}_1_3"]["rotation"])}
    clips["idle_groom"] = clip(L, pose, legs, steps=110)

    # Taste: it bows until its fangs all but brush the ground, belly up, and feels its way from side to side, patting ahead with one foreleg, then the other.
    L = 4.0
    e = env(L, 0.35, 0.4)
    sniff = lambda t: sn(L / 2, t) + 0.35 * sn(L / 4, t, 0.5)
    pose = {
        "body": {"rotation": lambda t: [8 * e(t), 7 * e(t) * sniff(t - 0.12), 0], "position": lambda t: [1.2 * e(t) * sniff(t), -0.6 * e(t), -1.0 * e(t)]},
        "head": {"rotation": lambda t: [3 * e(t) + 3 * e(t) * sn(0.5, t), 20 * e(t) * sniff(t), 0]},
        "abdomen": {"rotation": lambda t: [18 * e(t) + 3 * e(t) * sn(0.5, t, 1), -10 * e(t) * sniff(t - 0.25), 0]},
        "fang_left": {"rotation": lambda t: [0, -26 * e(t) * abs(sn(0.45, t)), 0]},
        "fang_right": {"rotation": lambda t: [0, 26 * e(t) * abs(sn(0.45, t, 0.4)), 0]},
    }
    clips["idle_taste"] = clip(L, pose, stand(L, pose, 64, taps=[((1, "left"), 1.0, 0.22, 2.2), ((1, "left"), 1.35, 0.2, 1.6), ((1, "right"), 2.2, 0.22, 2.2), ((1, "right"), 2.55, 0.2, 1.6)]), steps=64)

    # Twitch: dead still, then something crawls down its back: it drops, a shudder runs from the head to the spinnerets, foot
    # after foot is snatched up and put down, and it is still again.
    L = 4.0
    shake = lambda t, late, f=0.13: math.sin(TAU * (t - late) / f) * glide(1.7 + late, 1.8 + late, t) * (1 - glide(2.2 + late, 2.6 + late, t))
    duck = lambda t: glide(1.45, 1.65, t) - glide(2.5, 2.95, t)
    pose = {
        "body": {"position": lambda t: [0.5 * shake(t, 0.05), -0.3 - 1.1 * duck(t), 0], "rotation": lambda t: [-3 * duck(t), 4 * shake(t, 0.05), -5 * shake(t, 0.08)]},
        "head": {"rotation": lambda t: [2 * duck(t), 12 * shake(t, 0), 0]},
        "abdomen": {"rotation": lambda t: [14 * duck(t), 15 * shake(t, 0.15), 6 * shake(t, 0.18)]},
        "spinnerets": {"rotation": lambda t: [18 * duck(t), 22 * shake(t, 0.22), 0]},
    }
    clips["idle_twitch"] = clip(L, pose, stand(L, pose, 120, taps=[((n, side), 1.75 + 0.09 * k, 0.16, 1.8) for k, (n, side) in enumerate(((1, "left"), (1, "right"), (2, "left"), (2, "right"), (3, "left"), (3, "right")))]), steps=120)

    # Freeze (hunting, between bursts): crouched low, front legs drawn in ready, fangs half open; utterly still but for a
    # single fang flick and one foreleg shifting a hair.
    L = 3.0
    pose = {
        "body": {"position": lambda t: [0, -1.4, 0.3], "rotation": lambda t: [3, 0, 0]},
        "head": {"rotation": lambda t: [4, 0, 0]},
        "abdomen": {"rotation": lambda t: [-3 + 0.6 * sn(L, t), 0, 0]},
        "fang_left": {"rotation": lambda t: [0, -10 - 10 * jerk(t, 1.7, 0.03), 0]},
        "fang_right": {"rotation": lambda t: [0, 10 + 10 * jerk(t, 1.7, 0.03), 0]},
    }
    clips["freeze"] = clip(L, pose, stand(L, pose, 45, taps=[((1, "right"), 1.25, 0.12, 0.35)]), steps=45)

    # ------------------------------------------------------------------ locomotion
    # Burst: the alternating tripod, quick, the body low and level, swinging a little from tripod to tripod.
    WALK_L, WALK_DUTY, WALK_STRIDE = WALK
    L = WALK_L
    pose = {
        "body": {"position": lambda t: [0, -0.6 + 0.12 * sn(L / 2, t, -0.5), 0], "rotation": lambda t: [1, 2.5 * sn(L, t), -1.5 * sn(L, t, 0.4)]},
        "abdomen": {"rotation": lambda t: [-2 + 1.5 * sn(L / 2, t, -1.2), -4 * sn(L, t, -1.2), 0]},
        "head": {"rotation": lambda t: [-1, -2 * sn(L, t, math.pi), 0]},
        "fang_left": {"rotation": lambda t: [0, -6, 0]},
        "fang_right": {"rotation": lambda t: [0, 6, 0]},
    }
    clips["walk"] = clip(L, pose, legs_gait(rig, L, LEGS, tripod, WALK_DUTY, 24, pose=pose, stride=WALK_STRIDE, lift=2.4, ground=GROUND, spread=0.6), steps=24)

    # Stalk: the slow wave, one leg at a time back to front on each side, the body very low; it creeps.
    STALK_L, STALK_DUTY, STALK_STRIDE = STALK
    wave = []
    for side, _ in SIDES:
        for i in (1, 2, 3):
            wave.append(((3 - i) / 3 + (0.0 if side == "left" else 0.5)) % 1)
    L = STALK_L
    pose = {
        "body": {"position": lambda t: [0.15 * sn(L, t), -1.2 + 0.08 * sn(L / 3, t), 0], "rotation": lambda t: [2, 1.5 * sn(L, t), -1 * sn(L, t, 0.5)]},
        "abdomen": {"rotation": lambda t: [-2, -3 * sn(L, t, -1), 0]},
        "head": {"rotation": lambda t: [3, -2 * sn(L, t, math.pi), 0]},
    }
    clips["stalk"] = clip(L, pose, legs_gait(rig, L, LEGS, wave, STALK_DUTY, 48, pose=pose, stride=STALK_STRIDE, lift=2.0, ground=GROUND), steps=48)

    # Turning on the spot, each way, the tripod pivoting the body about its centre.
    TURN_L, TURN_DUTY, TURN_DEG = TURN
    for name, sign in (("turn_left", 1), ("turn_right", -1)):
        L = TURN_L
        pose = {"body": {"position": lambda t: [0, -0.5, 0], "rotation": lambda t, s=sign: [0, -2 * s, 1 * sn(L, t)]},
                "abdomen": {"rotation": lambda t, s=sign: [0, 5 * s, 0]}, "head": {"rotation": lambda t, s=sign: [0, -6 * s, 0]}}
        clips[name] = clip(L, pose, legs_gait(rig, L, LEGS, tripod, TURN_DUTY, 24, pose=pose, turn=TURN_DEG * sign, lift=2.0, ground=GROUND), steps=24)

    # Climb: up a wall (the root turned nose-up about its feet), the tripod reaching up the wall.
    CLIMB_L, CLIMB_DUTY, CLIMB_STRIDE = CLIMB
    L = CLIMB_L
    pose = {"body": {"position": lambda t: [0, -0.5, 0], "rotation": lambda t: [0, 0, -1.5 * sn(L, t)]},
            "abdomen": {"rotation": lambda t: [3 * sn(L / 2, t), -5 * sn(L, t, -1), 0]}, "head": {"rotation": lambda t: [-4, 2 * sn(L, t), 0]}}
    clips["climb"] = clip(L, pose, legs_gait(rig, L, LEGS, tripod, CLIMB_DUTY, 24, pose=pose, stride=CLIMB_STRIDE, lift=2.0, ground=GROUND),
                          extra={"root": {"rotation": lambda t, b: [-80, 0, 0], "position": lambda t, b: [0, 6.0, -5.0]}}, steps=24)

    # ------------------------------------------------------------------ actions
    # Leap (a drop or a pounce): it sinks (anticipation), springs with every leg flung forward, and lands spread.
    L = 0.8
    crouch = lambda t: bump(0.08, 0.09)(t)
    fly = lambda t: math.sin(math.pi * min(1, max(0, (t - 0.12) / 0.4))) if t > 0.12 else 0.0
    land = lambda t: math.exp(-((t - 0.56) / 0.06) ** 2)
    mods = {
        "body": {"position": add(lambda t: [0, -1.8 * crouch(t) + 1.5 * fly(t) - 1.2 * land(t), 1.2 * crouch(t) - 1.5 * fly(t)]),
                 "rotation": add(lambda t: [8 * crouch(t) - 16 * fly(t) + 6 * land(t), 0, 0])},
        "abdomen": {"rotation": add(lambda t: [-6 * crouch(t) + 10 * fly(t) - 6 * land(t), 0, 0])},
        "fang_left": {"rotation": add(lambda t: [0, -30 * fly(t) + 10 * land(t), 0])},
        "fang_right": {"rotation": add(lambda t: [0, 30 * fly(t) - 10 * land(t), 0])},
    }
    for side, s in SIDES:
        for i in (1, 2, 3):
            fwd = 28 if i == 1 else -18 if i == 3 else 5  # +Y on a left leg (s * Y) swings it forward
            mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, fwd=fwd: [0, s * fwd * fly(t), s * (18 * crouch(t) - 26 * fly(t) + 8 * land(t))])}
            mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s: [0, 0, s * (-22 * crouch(t) + 34 * fly(t) - 10 * land(t))])}
            mods[f"leg_{side}_{i}_3"] = {"rotation": add(lambda t, s=s: [0, 0, s * (10 * fly(t))])}
    clips["leap"] = fresh(L, mods, loop=False, steps=48)

    # Attack: it rears, forelegs up and spread (anticipation), lunges and bites, and drops back.
    L = 0.55
    rear = lambda t: math.sin(math.pi * min(1, t / 0.2)) if t < 0.2 else math.exp(-((t - 0.2) / 0.04) ** 2)
    lunge = lambda t: math.exp(-((t - 0.26) / 0.05) ** 2)
    mods = {
        "body": {"rotation": add(lambda t: [-16 * rear(t) + 10 * lunge(t), 0, 0]), "position": add(lambda t: [0, 1.2 * rear(t), 1.2 * rear(t) - 2.2 * lunge(t)])},
        "head": {"rotation": add(lambda t: [-6 * rear(t) + 12 * lunge(t), 0, 0])},
        "fang_left": {"rotation": add(lambda t: [0, -34 * rear(t) + 18 * lunge(t), 0])},
        "fang_right": {"rotation": add(lambda t: [0, 34 * rear(t) - 18 * lunge(t), 0])},
        "abdomen": {"rotation": add(lambda t: [8 * rear(t) - 6 * lunge(t), 0, 0])},
    }
    for side, s in SIDES:
        mods[f"leg_{side}_1_1"] = {"rotation": add(lambda t, s=s: [0, s * 18 * rear(t), s * (-44 * rear(t) + 30 * lunge(t))])}
        mods[f"leg_{side}_1_2"] = {"rotation": add(lambda t, s=s: [0, 0, s * (30 * rear(t) - 20 * lunge(t))])}
    clips["attack"] = fresh(L, mods, loop=False, steps=33)

    # The bite, in two halves (combat/SwingGoal): it rears with its forelegs up and spread, fangs wide, and holds there
    # trembling (relaxing by itself if no strike comes); then the lunge, its blow 0.15 s in, carried on into a skid.
    def bite(rear, lunge, extra=lambda t: 0.0):
        mods = {
            "body": {"rotation": add(lambda t: [-22 * rear(t) + 13 * lunge(t), 0, 1.2 * extra(t)]), "position": add(lambda t: [0, 2.0 * rear(t) - 0.6 * lunge(t), 2.2 * rear(t) - 4.2 * lunge(t)])},
            "head": {"rotation": add(lambda t: [-4 * rear(t) + 16 * lunge(t), 0, 0])},
            "fang_left": {"rotation": add(lambda t: [0, -40 * rear(t) + 20 * lunge(t) - 6 * abs(extra(t)), 0])},
            "fang_right": {"rotation": add(lambda t: [0, 40 * rear(t) - 20 * lunge(t) + 6 * abs(extra(t)), 0])},
            "abdomen": {"rotation": add(lambda t: [16 * rear(t) - 10 * lunge(t), 0, 0])},
        }
        for side, s in SIDES:
            mods[f"leg_{side}_1_1"] = {"rotation": add(lambda t, s=s: [0, s * (26 * rear(t) + 34 * lunge(t)), s * (-62 * rear(t) + 10 * lunge(t) + 4 * extra(t))])}
            mods[f"leg_{side}_1_2"] = {"rotation": add(lambda t, s=s: [0, 0, s * (42 * rear(t) - 22 * lunge(t))])}
            mods[f"leg_{side}_2_1"] = {"rotation": add(lambda t, s=s: [0, s * (10 * rear(t) + 10 * lunge(t)), s * 6 * rear(t)])}
            mods[f"leg_{side}_3_1"] = {"rotation": add(lambda t, s=s: [0, s * (-6 * rear(t) - 16 * lunge(t)), s * (14 * rear(t) - 8 * lunge(t))])}
        return mods
    L = 2.4
    hold = lambda t: glide(0.0, 0.22, t) * (1 - glide(1.9, 2.4, t))
    clips["bite_windup"] = fresh(L, bite(hold, lambda t: 0.0, lambda t: hold(t) * math.sin(TAU * t / 0.11)), loop=False, steps=96)
    L = 0.6
    clips["bite"] = fresh(L, bite(lambda t: 1 - glide(0.02, 0.13, t), lambda t: glide(0.04, 0.15, t) * (1 - glide(0.24, 0.6, t))), loop=False, steps=40)

    # Missed: it overruns, nose down, forelegs splayed and slipping, shakes its head and gathers its legs under it.
    L = 0.85
    down = lambda t: glide(0.0, 0.08, t) * (1 - glide(0.5, 0.85, t))
    shake = lambda t: down(t) * math.sin(TAU * t / 0.16) * (1 if t > 0.2 else 0)
    mods = {
        "body": {"rotation": add(lambda t: [15 * down(t), 0, 5 * down(t) + 3 * shake(t)]), "position": add(lambda t: [0, -2.0 * down(t), -2.6 * down(t)])},
        "head": {"rotation": add(lambda t: [10 * down(t), 14 * shake(t), 0])},
        "abdomen": {"rotation": add(lambda t: [-20 * down(t), -6 * shake(t), 0])},
        "fang_left": {"rotation": add(lambda t: [0, 8 * shake(t), 0])}, "fang_right": {"rotation": add(lambda t: [0, 8 * shake(t), 0])},
    }
    for side, s in SIDES:
        mods[f"leg_{side}_1_1"] = {"rotation": add(lambda t, s=s: [0, s * 32 * down(t), s * 18 * down(t)])}
        mods[f"leg_{side}_1_2"] = {"rotation": add(lambda t, s=s: [0, 0, s * -30 * down(t)])}
        mods[f"leg_{side}_2_1"] = {"rotation": add(lambda t, s=s: [0, s * 12 * down(t), s * 12 * down(t)])}
        mods[f"leg_{side}_3_1"] = {"rotation": add(lambda t, s=s: [0, s * -14 * down(t), s * -8 * down(t)])}
    clips["bite_miss"] = fresh(L, mods, loop=False, steps=50)

    # Spin: abdomen raised, spinnerets working, the back legs drawing silk out in turn.
    L = 2.4
    e = env(L, 0.15, 0.2)
    mods = {"abdomen": {"rotation": add(lambda t: [-26 * e(t) + 3 * sn(0.6, t) * e(t), 4 * sn(1.2, t) * e(t), 0])},
            "spinnerets": {"rotation": add(lambda t: [8 * sn(0.2, t) * e(t), 0, 22 * sn(0.4, t) * e(t)])},
            "body": {"rotation": add(lambda t: [3 * e(t), 0, 0])}}
    for side, s, ph in (("left", 1, 0), ("right", -1, math.pi)):
        mods[f"leg_{side}_3_1"] = {"rotation": add(lambda t, s=s, ph=ph: [0, s * 20 * e(t) * (0.5 + 0.5 * math.sin(TAU * t / 0.6 + ph)), -s * 14 * e(t) * (0.5 + 0.5 * math.sin(TAU * t / 0.6 + ph + 0.8))])}
        mods[f"leg_{side}_3_2"] = {"rotation": add(lambda t, s=s, ph=ph: [0, 0, s * 18 * e(t) * (0.5 + 0.5 * math.sin(TAU * t / 0.6 + ph + 1.6))])}
    clips["spin"] = fresh(L, mods, loop=False, steps=72)

    # Hurt: a flinch down and away, legs snatched in, then it shakes it off.
    L = 0.45
    f = lambda t: math.exp(-((t - 0.05) / 0.06) ** 2)
    shake = lambda t: math.sin(TAU * t / 0.09) * math.exp(-(t - 0.12) / 0.08) if t > 0.12 else 0.0
    mods = {"body": {"rotation": add(lambda t: [-7 * f(t), 0, 10 * f(t) + 3 * shake(t)]), "position": add(lambda t: [0, -1.2 * f(t), 0.6 * f(t)])},
            "abdomen": {"rotation": add(lambda t: [10 * f(t), 5 * shake(t), 0])},
            "fang_left": {"rotation": add(lambda t: [0, -20 * f(t), 0])}, "fang_right": {"rotation": add(lambda t: [0, 20 * f(t), 0])}}
    for side, s in SIDES:
        for i in (1, 2, 3):
            mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, s * 16 * f(t - 0.01 * i)])}
            mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, i=i: [0, 0, -s * 14 * f(t - 0.01 * i)])}
    clips["hurt"] = fresh(L, mods, loop=False, steps=27)

    # Death: it rears, flips onto its back, and its legs fold in over its belly one pair after another, twitching.
    L = 1.2
    flip = lambda t: 0 if t < 0.1 else 1 if t > 0.5 else (lambda u: u * u * (3 - 2 * u))((t - 0.1) / 0.4)
    mods = {"body": {"position": add(lambda t: [0, belly_up * flip(t) + 3 * math.sin(math.pi * flip(t)), 0]),
                     "rotation": add(lambda t: [-8 * bump(0.1, 0.1)(t), 0, 180 * flip(t) + 6 * bump(0.56, 0.06)(t)])},
            "fang_left": {"rotation": add(lambda t: [0, -25 * flip(t), 0])}, "fang_right": {"rotation": add(lambda t: [0, 25 * flip(t), 0])}}
    for side, s in SIDES:
        for i in (1, 2, 3):
            fold = lambda t, i=i: min(1, max(0, (t - 0.5 - 0.08 * i) / 0.25)) ** 0.7
            tw = lambda t, i=i: 8 * math.sin(TAU * t / 0.13 + i) * max(0, 1 - abs(t - 0.95) / 0.2)
            mods[f"leg_{side}_{i}_1"] = {"rotation": add(lambda t, s=s, fold=fold, tw=tw: [0, 0, s * (-20 * flip(t) - 40 * fold(t) + tw(t))])}
            mods[f"leg_{side}_{i}_2"] = {"rotation": add(lambda t, s=s, fold=fold: [0, 0, s * (60 * fold(t))])}
            mods[f"leg_{side}_{i}_3"] = {"rotation": add(lambda t, s=s, fold=fold: [0, 0, s * (30 * fold(t))])}
    clips["death"] = fresh(L, mods, loop="hold", steps=48)
    hand_over(clips)
    return clips


def check(model):
    """Prints how far each gait's planted feet slip and the speeds the Java side needs (WALK_BPS and so on)."""
    rig = Rig(model)
    feet = [leg[-1][0] for leg in LEGS]
    for name, length, duty, stride in (("walk", *WALK), ("stalk", *STALK)):
        print("%s %s: %.2f blocks/s at speed 1" % (model, name, speed_bps(length, duty, stride)))
        print("  worst slip %.2f px over a stance of %.1f px" % (rig.foot_report(name, feet, stride / (duty * length)), stride))
    print("turn: %.0f deg/s, climb: %.2f blocks/s at speed 1" % (TURN[2] / (TURN[0] * TURN[1]), speed_bps(*CLIMB)))
